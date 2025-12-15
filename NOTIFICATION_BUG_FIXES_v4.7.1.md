# Notification Bug Fixes - v4.7.1

## Overview
This update fixes two critical notification system bugs that were causing inconsistent behavior.

## Bugs Fixed

### Bug #1: Countdown Going Negative Forever
**Problem:** Notifications would sometimes not dismiss after the 10-minute countdown ended, causing the countdown to go negative and continue displaying indefinitely.

**Root Cause:** The notification timeout was set to 30 minutes, but the countdown was only 10 minutes. After the countdown reached zero at Iqamah time (10 minutes after Adhan), the chronometer would continue counting down into negative numbers, and the notification would remain visible for another 20 minutes.

**Solution:** Changed the auto-dismiss timeout from 30 minutes to 10 minutes (same as countdown duration). Now the notification automatically dismisses exactly when the countdown reaches zero.

**Code Changes:**
```kotlin
// Before: Auto-dismiss after 30 minutes total
val dismissTime = prayerTime.getEpochMilli() + (30 * 60 * 1000L)

// After: Auto-dismiss after 10 minutes when countdown reaches zero
val dismissTime = iqamahTime  // Same as countdown end time
```

**File:** `NotificationWorker.kt` line ~55

---

### Bug #2: Duplicate Notifications When Changing Settings
**Problem:** When changing the prayer calculation method or city, two notifications would appear for the same prayer - one from the old settings and one from the new settings.

**Root Cause:** When settings changed, the system would schedule new notifications for the new method/city, but the old scheduled alarms were never cancelled. Both the old and new alarms would trigger, causing duplicate notifications.

**Solution:** Implemented a comprehensive cancellation system:

1. **Added `cancelAll()` function** to cancel all scheduled alarms and active notifications before rescheduling
2. **Cancel all method/city combinations** to catch alarms from previous settings
3. **Added validation checks** in `doNotify()` to verify method and city match current settings before showing notification

**Code Changes:**

1. New `cancelAll()` function in `NotificationWorker.kt`:
```kotlin
fun cancelAll(context: Context) {
    // Cancel all scheduled alarms for all method/city combinations
    // Clear all active notifications
}
```

2. Modified `SchedulerWorker.schedule()` to cancel before rescheduling:
```kotlin
fun schedule(context: Context, method: PrayerTimeMethod, city: PrayerTimeCity) {
    // Cancel all existing scheduled alarms first
    NotificationWorker.cancelAll(context)
    
    // Schedule new notifications
    PrayerTime.getNext(context, method, city, PRAYERS_TO_SCHEDULE)
        .filter { t -> t.type.shouldNotify() }
        .forEach { t -> NotificationWorker.schedule(context, t) }
}
```

3. Added validation in `doNotify()`:
```kotlin
private fun doNotify(context: Context, prayerTime: PrayerTime) {
    // Validate method matches
    if (PrayerTimeMethod.get(context) != prayerTime.method) {
        Log.i(TAG, "Notifications are for a different method")
        return
    }
    
    // Validate city matches  
    if (PrayerTimeCity.get(context) != prayerTime.city) {
        Log.i(TAG, "Notifications are for a different city")
        return
    }
    
    // Continue with notification...
}
```

---

## Technical Details

### How the Fix Works

**Preventing Countdown from Going Negative:**
- The `setTimeoutAfter()` notification parameter now matches the countdown duration
- Notification expires exactly when chronometer reaches zero
- No more negative countdown display

**Preventing Duplicate Notifications:**
- When user changes method or city in settings, `SchedulerWorker.schedule()` is called
- Before scheduling new notifications, `cancelAll()` is invoked
- `cancelAll()` iterates through all possible method/city combinations (4 methods × 7 cities = 28 combinations)
- For each combination, it cancels the next 20 scheduled prayer notifications
- All active notifications are also cleared
- New notifications are then scheduled with fresh prayer times

**Defense in Depth:**
- Even if an old alarm somehow triggers, the validation checks in `doNotify()` will prevent it from showing
- This provides double protection against duplicate notifications

### Files Modified

1. **NotificationWorker.kt**
   - Fixed notification timeout duration (Bug #1)
   - Added `cancelAll()` function (Bug #2)
   - Added method/city validation in `doNotify()` (Bug #2)

2. **SchedulerWorker.kt**
   - Added `cancelAll()` call before scheduling (Bug #2)

### Testing Recommendations

1. **Test Bug #1 Fix:**
   - Schedule a test notification with 1-2 minute delay
   - Verify countdown shows correctly
   - Verify notification auto-dismisses when countdown reaches zero
   - Verify countdown never goes negative

2. **Test Bug #2 Fix:**
   - Set prayer method to "Karachi"
   - Wait for next prayer notification to be scheduled
   - Change method to "MWL" 
   - Verify only ONE notification appears at prayer time
   - Repeat test by changing city instead of method

3. **Integration Test:**
   - Install app fresh
   - Enable notifications
   - Change method 2-3 times
   - Change city 2-3 times
   - Verify no duplicate notifications appear over next few days

---

## Impact

**User Experience Improvements:**
- Notifications now behave predictably and dismiss on time
- No more confusing negative countdown displays
- No more duplicate notifications when changing settings
- Cleaner, more reliable notification system

**Performance:**
- Minimal impact - cancellation runs only when settings change
- More efficient alarm management (no orphaned alarms)

---

## Version
- **Version:** 4.7.1
- **Date:** November 28, 2025
- **Type:** Bug Fix Release

## Related Files
- `app/src/main/java/me/thanish/prayers/worker/NotificationWorker.kt`
- `app/src/main/java/me/thanish/prayers/worker/SchedulerWorker.kt`

