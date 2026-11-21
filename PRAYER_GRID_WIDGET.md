# Prayer Grid widget: how it stays correct

This is the current guide to the Prayer Grid widget. The older notes in this folder
(`PRAYER_GRID_WIDGET_REWORK.md`, `FINAL_ARCHITECTURE.md`, and others) describe designs that
were replaced.

Every rule below comes from a real bug that reached a phone. Read this before changing anything
in `widget/prayergrid/`, the alarm code, or the notification icon.

## How it works

1. `PrayerGridState.at(...)` works out what the widget shows at a given moment, and
   `refreshAt`: the next moment the display changes. That's a prayer starting, an iqamah
   countdown ending, the Hijri date changing at sunset, the switch to tomorrow's times, or
   midnight. It's plain Kotlin with unit tests in `PrayerGridStateTest`.
2. Each redraw (`PrayerGridWidget.provideGlance`) sets **one** alarm for `refreshAt`. When it
   goes off, `PrayerGridWidgetAlarmReceiver` redraws the widget, and that redraw sets the next
   alarm.
3. The iqamah countdown is an Android `Chronometer`. The home screen app ticks it, so the
   countdown costs no battery. But it **can't stop at zero**: if the redraw at the countdown's
   end doesn't happen, it keeps counting into negative numbers.
4. Backup refreshes: the home screen's 30-minute update (`updatePeriodMillis`), clock, time zone
   and language changes, and opening the app (`MainActivity` calls `requestRefresh`).

## Rules that must not be broken

### 1. The refresh alarm must be an "alarm clock" (`setAlarmClock`)

When a phone limits an app's battery use ("Restricted"; many phone makers turn this on by
themselves) and the app isn't running, Android holds back every other alarm type.

Tested on an Android 15 emulator, battery Restricted, app process killed:

| Alarm type | Result |
| --- | --- |
| `setExact(RTC)` | Held back until the restriction was lifted. The countdown showed `Asr −00:12`. |
| `setExactAndAllowWhileIdle(RTC_WAKEUP)` | Held back too. |
| `setAlarmClock` | Went off on time. |

The cost: an alarm icon shows in the status bar, and the lock screen's "next alarm" can show a
widget change time. The adhan notifications already use alarm clocks, so we accepted this.

### 2. Xiaomi phones need "Autostart" turned on

On Xiaomi, Redmi and POCO phones, Autostart is off by default. With it off, Xiaomi blocks **every**
alarm (even alarm clocks) from starting the app once it has been closed, for example after the
user swipes it away from recent apps. The phone's log shows:

```
ProcessStarter: proc frequent died! proc = me.thanish.prayers
```

No code can get around this. The app shows an Autostart card in Settings (`AutostartSettings.kt`,
Xiaomi only) that opens Xiaomi's Autostart screen. This also affects adhan notifications, not
just the widget.

Tested on a Xiaomi 2510ERA8BG (HyperOS 3, Android 16):
- **Autostart off:** the countdown went negative at 3:29:59 PM and stayed there until the app was opened.
- **Autostart on:** the app was closed (once by swiping it away, once by the phone freeing memory),
  and the alarm still started it and switched the widget on time at 5:52:00 and 6:01:59 PM.

### 3. Always set a view's look, even when it's "off"

Xiaomi's home screen reuses the widget's old views when it updates. Anything the new layout
doesn't set keeps its old value. When the "next prayer" pill was drawn only on the highlighted
time, the old pill stayed behind Dhuhr after the highlight moved, leaving two highlighted times.

So `PrayerCell` always sets a background: the pill colour, or transparent. Do the same for any
look that changes between redraws. Don't leave out a modifier to mean "off". The emulator's
home screen draws widgets from scratch, so it **won't** show this bug; test pill moves on a
Xiaomi phone.

### 4. Use `PrayerGridWidget.refreshAll`, not plain `update()`

Glance keeps a "session" open for about 45 seconds after each redraw, and during that time it
ignores `update()` calls. `refreshAll` also bumps the `refreshes` counter, which open sessions
watch, so the widget always redraws.

### 5. Boundaries must agree with the alarm

Every rule in `PrayerGridState` compares with `now >= boundary`, so the state and its alarm
always agree. The countdown ends one second early (`ACTIVE_END_MARGIN`), so it never shows
`-00:00` at the boundary itself.

### 6. Widget picker preview: only allowed views

`widget_preview_prayer_grid.xml` is drawn by the widget picker, and the picker only allows certain
views. A plain `<View>` there causes "Can't load widget".

### 7. Notification icons must be one colour

Android draws a notification's small icon as a single-colour shape. The full-colour app icon
shows up as a blob. Use `R.drawable.ic_notification` (the logo's three men, with outlines cut out).

## How to test

- Unit tests: `./gradlew :app:testDebugUnitTest`.
- **Changing the clock doesn't test the alarms.** A clock change makes the widget redraw by
  itself. To test an alarm, set the clock a minute before a prayer, wait for the redraw,
  **then** close the app process, and wait for the prayer time:
  ```bash
  adb shell am stop-app me.thanish.prayers   # Android 14+, keeps alarms
  ```
  Don't use `am force-stop`: it cancels the app's alarms, which no real user action does.
- Test the battery restriction on an emulator:
  ```bash
  adb shell cmd appops set me.thanish.prayers RUN_ANY_IN_BACKGROUND ignore   # restrict
  adb shell cmd appops set me.thanish.prayers RUN_ANY_IN_BACKGROUND allow    # undo
  ```
- Check Xiaomi Autostart (`10008` is Xiaomi's private number for it):
  ```bash
  adb shell cmd appops get me.thanish.prayers 10008   # "allow" means on
  ```
- See the next widget alarm: `adb shell dumpsys alarm | grep -A3 UPDATE_PRAYER_GRID`.
- Check that an alarm actually started the app: look for
  `Start proc ... for broadcast {...PrayerGridWidgetAlarmReceiver}` in `adb logcat`.
