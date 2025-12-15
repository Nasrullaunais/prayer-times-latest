# Notification Repeat Fix

## Issue
The countdown notification was repeating (alerting) many times during the countdown progress updates.

## Root Cause
The notification system was updating the notification progress every 30 seconds through `NotificationUpdateWorker`. Each update was triggering the notification alert (sound/vibration) again because the notifications didn't have the `setOnlyAlertOnce(true)` flag set.

## Solution
Added `.setOnlyAlertOnce(true)` to both notification builders:

### Files Modified
1. **NotificationWorker.kt** - Added `setOnlyAlertOnce(true)` to the initial notification builder
2. **NotificationUpdateWorker.kt** - Added `setOnlyAlertOnce(true)` to the progress update notification builder

### What `setOnlyAlertOnce(true)` Does
This flag ensures that the notification only alerts the user (sound, vibration, etc.) the first time it's posted. Subsequent updates to the notification (like progress updates) will update the visual content without re-alerting the user.

## Benefits
- Notifications will only alert once when first shown
- Progress updates will continue to work silently in the background
- Better user experience with no repetitive notifications
- Countdown timer continues to update every 30 seconds without disturbing the user

## Testing
1. Build the project: `./gradlew assembleDebug`
2. Install the app
3. Wait for a prayer notification
4. Observe that the notification only alerts once, but the countdown continues to update silently

## Technical Details
- The notification updates every 30 seconds to show countdown progress
- The countdown shows time remaining until 10 minutes after the prayer time (Iqamah)
- The notification auto-dismisses after 30 minutes
- With this fix, only the first notification will alert; all subsequent progress updates will be silent

