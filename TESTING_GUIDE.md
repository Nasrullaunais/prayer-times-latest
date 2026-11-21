> **Outdated.** This describes an older Prayer Grid design. See [PRAYER_GRID_WIDGET.md](PRAYER_GRID_WIDGET.md).

# Quick Test Guide for PrayerGrid Widget Rework

## Important Note
**The widget now automatically detects time changes!** When you manually change your phone's time, the widget will:
1. Automatically reschedule all alarms for the new time
2. Immediately update to show the correct state
3. Start countdowns at the appropriate prayer times

This means manual time testing should work seamlessly.

## Prerequisites
- Device with the app installed
- ADB access enabled (optional for advanced testing)
- Root access (optional, for ADB time manipulation)

## Test 1: Manual Time Change Test (RECOMMENDED)
This is the easiest way to test without ADB:

1. Add the PrayerGrid widget to home screen
2. Open the Prayer Times app and check the next prayer time (e.g., Dhohr at 12:10 PM)
3. Go to Settings → Date & Time
4. Disable "Automatic date & time"
5. Set time to 1 minute before prayer (e.g., 12:09)
6. Return to home screen
7. **Widget should immediately update**
8. Watch the countdown:
   - At 12:10:00 → Green pill appears: "Dhohr 10:00"
   - Countdown updates every second
   - At 12:15:00 → Orange pill: "Dhohr 5:00"
   - At 12:18:00 → Red pill: "Dhohr 2:00"
   - At 12:20:00 → Normal state: "Next: Asr"

9. Re-enable "Automatic date & time" when done

## Test 2: Visual Verification (Natural Time)
1. Add the PrayerGrid widget to home screen
2. Wait for a prayer time to occur naturally
3. Observe:
   - Green pill appears at prayer time with countdown
   - Orange pill at 5:00 remaining
   - Red pill at 2:00 remaining
   - Normal state returns at 0:00

## Test 3: Fast Time Test with ADB (Requires Root)
```bash
# Get upcoming prayer time from the app
# Example: If Dhohr is at 12:10 PM

# Set time to 12:09 (1 minute before)
adb shell su 0 toybox date 021712092026

# Watch the widget:
# - At 12:10:00 → Green with "10:00"
# - Every second it should count down
# - At 12:15:00 → Orange with "5:00"
# - At 12:18:00 → Red with "2:00"
# - At 12:20:00 → Normal state "Next: Asr"
```

## Test 4: Verify Countdown Updates with Logs
```bash
# Enable verbose logging
adb shell setprop log.tag.PrayerGridAlarm VERBOSE

# Watch real-time logs
adb logcat -s PrayerGridAlarm:V

# Expected output during countdown:
# - "Entered countdown period - started repeating alarm"
# - Widget updates every second
# - "Countdown period ended - cancelled repeating alarm" at end

# When manually changing time, you should see:
# - "Time/Timezone changed - rescheduling all alarms and updating widget"
```

## Test 5: Check Scheduled Alarms
```bash
# List all prayer-related alarms
adb shell dumpsys alarm | grep -A 5 PrayerGrid

# Should show:
# - Multiple exact alarms at prayer times
# - One repeating alarm during active countdown (if currently in countdown)
```

## Test 6: Battery Impact Check
```bash
# Reset battery stats
adb shell dumpsys batterystats --reset

# Wait 1 hour (include one prayer countdown period)

# Check wake locks
adb shell dumpsys batterystats | grep -A 20 "prayers"

# Expected: Minimal wake time, mostly during 10-minute countdown periods
```

## Test 7: Widget Click Test
1. Click on the widget
2. Should open the main app
3. Widget should update after returning to home screen

## Test 8: Settings Change Test
1. Open app settings
2. Change city or method
3. Widget should immediately update
4. New alarms should be scheduled for new prayer times

## Test 9: Overnight Test
1. Leave widget on home screen overnight
2. Check in the morning
3. Widget should show correct times for new day
4. All countdowns should have worked correctly

## Success Criteria
✅ Countdown starts exactly at prayer time  
✅ Colors transition at 5:00 and 2:00 remaining  
✅ Seconds count down smoothly  
✅ Widget returns to normal at 0:00  
✅ Next prayer is correctly highlighted  
✅ No battery drain between countdowns  
✅ Updates work after app is killed  
✅ Survives device restart  

## Common Issues

### Issue: Widget not updating after manual time change
**Solution**: This should now work automatically. If it doesn't:
1. Check logcat for "Time/Timezone changed" message
2. Verify the receiver is registered in manifest
3. Try removing and re-adding the widget

### Issue: Countdown not starting
**Solution**: Check battery optimization
```bash
adb shell dumpsys deviceidle whitelist +me.thanish.prayers
```

### Issue: Updates lag or skip seconds
**Solution**: This is normal on some devices due to power saving. The overall timing should still be accurate.

### Issue: Wrong prayer highlighted
**Solution**: Check if device time is correct and timezone is set properly.

### Issue: Widget doesn't update after reboot
**Solution**: Open the app once after reboot to reinitialize alarms.

## Debug Commands

### Force widget update
```bash
adb shell am broadcast -a me.thanish.prayers.UPDATE_PRAYER_GRID_WIDGET -n me.thanish.prayers/.widget.prayergrid.PrayerGridWidgetAlarmReceiver
```

### Check WorkManager jobs
```bash
adb shell dumpsys jobscheduler | grep -A 10 prayers
```

### View all alarms
```bash
adb shell dumpsys alarm > alarms.txt
grep -A 5 "PrayerGrid" alarms.txt
```

### Monitor widget updates
```bash
adb logcat | grep -E "(PrayerGrid|Glance)"
```






