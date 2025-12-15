# Prayer Times v4.3.0 - Release Notes

**Release Date:** November 13, 2025  
**Build Status:** ✅ Successful  
**APK Size:** 2.9 MB  
**APK Location:** `PrayerTimes-v4.3.0-release.apk`

---

## 🎉 Major Features in This Release

### 1. Completely Redesigned Notification System
We've completely overhauled the notification system to make it simpler, more intuitive, and more powerful!

#### Global Prayer Offset Slider
- **New Feature:** Set a single time offset that applies to ALL prayers
- Range: -10 to +10 minutes
- Simple concept: Negative = before prayer time, Positive = after prayer time
- Example: Set -5 to get notifications 5 minutes before every prayer

#### Enhanced Advanced Settings
- **Fajr Prayer:** Now has ±30 minute adjustment range (perfect for early risers!)
- **Other Prayers:** ±10 minute adjustment range
- **Smart Display:** Shows the total notification time (global + prayer-specific)
- **Smooth Sliders:** Removed distracting dots for better UX
- **Clear Descriptions:** 
  - "Notification will come X min before [Prayer] time"
  - Takes into account both global and prayer-specific offsets

#### Improved Notification Behavior
- **Countdown Timer:** Shows countdown until 10 minutes after prayer time
- **Auto-Dismiss:** Notifications automatically disappear 30 minutes after prayer time
- **Smart Calculation:** Total time = Prayer time + Global offset + Prayer-specific offset

### 2. Widget Improvements
- Fixed vertical centering of prayer times in All Prayers Widget
- Prayer rows now properly fill the entire widget height
- Increased font sizes for better readability (multiplier: 0.45f, max: 28sp)
- Rows dynamically adjust based on widget size
- Smooth, polished appearance

---

## 📋 What Changed

### New Files Added
1. `GlobalPrayerOffset.kt` - New domain class for global prayer offset
2. `GlobalPrayerOffsetSlider.kt` - UI component for the global offset slider
3. `NOTIFICATION_SYSTEM_REDESIGN.md` - Complete technical documentation

### Files Modified
1. **Settings & UI:**
   - `SettingsRoute.kt` - Integrated global offset system
   - `AdvancedNotificationSettings.kt` - Enhanced per-prayer adjustments with total time display
   - `PrayerNotificationOffsets.kt` - Added Fajr-specific extended range (±30 mins)

2. **Notification System:**
   - `NotificationWorker.kt` - New offset calculation and countdown logic
   - `NotificationUpdateWorker.kt` - Updated for new countdown/dismiss times

3. **Widgets:**
   - `AllPrayersWidgetContent.kt` - Fixed vertical centering and dynamic sizing

---

## 🔧 Technical Details

### Notification Time Calculation
```
Final Notification Time = Prayer Time + Global Offset + Prayer-Specific Offset

Example 1:
- Fajr prayer at 5:00 AM
- Global offset: -5 minutes (notify 5 min before all prayers)
- Fajr-specific offset: -10 minutes (additional adjustment for Fajr)
- Result: Notification at 4:45 AM (15 minutes before Fajr)

Example 2:
- Maghrib prayer at 6:15 PM
- Global offset: 0 minutes (notify at prayer time)
- Maghrib-specific offset: +3 minutes (notify a bit after)
- Result: Notification at 6:18 PM (3 minutes after Maghrib)
```

### Countdown & Auto-Dismiss Logic
- **Countdown Period:** From notification time until 10 minutes after prayer time
- **Total Duration:** Notification stays for up to 30 minutes after prayer time
- **Progress Bar:** Fills from 0-100% during the 10-minute countdown period

---

## 🎯 User Benefits

✅ **Simpler to Understand** - No more confusing "iqamah" or "minutes before iqamah" concepts  
✅ **More Flexible** - Fajr gets broader range (±30 mins) for those who wake up early  
✅ **Better Visibility** - Clear display of when notifications will actually appear  
✅ **Smoother Experience** - Removed slider dots for more polished feel  
✅ **Smart Notifications** - Countdown shows until 10 min after prayer, auto-dismiss at 30 min  
✅ **Better Widgets** - Properly centered and sized prayer times  

---

## 📦 Installation

### For New Users:
1. Download `PrayerTimes-v4.3.0-release.apk`
2. Enable "Install from Unknown Sources" in Android settings
3. Install the APK
4. Grant notification and alarm permissions
5. Configure your city and notification preferences

### For Existing Users (Upgrading):
1. Your existing settings will be preserved
2. The old "minutes before iqamah" toggle still exists for enable/disable
3. New global offset defaults to 0 (notify at prayer time)
4. Per-prayer offsets default to 0
5. Simply install over your existing app

---

## ⚙️ Settings Guide

### Basic Setup:
1. **Enable Notifications:** Toggle on in Settings
2. **Set Global Offset:** Use the main slider to set when you want notifications for ALL prayers
   - Move left (negative) to get notified BEFORE prayer times
   - Move right (positive) to get notified AFTER prayer times
   - Leave at 0 to get notified AT prayer times

### Advanced Setup (Optional):
1. Open "Advanced Settings" section
2. Fine-tune each prayer individually:
   - **Fajr:** ±30 minute range (e.g., -20 for 20 min before Fajr + global offset)
   - **Other Prayers:** ±10 minute range
3. The description shows the TOTAL time taking both offsets into account

---

## 🐛 Known Issues

- Minor warning about string formatting in resources (cosmetic, doesn't affect functionality)
- No functional bugs detected

---

## 🔜 Future Enhancements

- Per-city time adjustments
- Custom notification sounds
- Notification history
- Snooze functionality
- Vibration pattern customization

---

## 📞 Support

If you encounter any issues:
1. Check Settings → Notifications are enabled
2. Verify your city is correctly selected
3. Grant all required permissions (Notifications, Alarms)
4. Try adjusting the global offset slider
5. Report bugs via the feedback button in Settings

---

## 👨‍💻 Developer Notes

### Build Information:
- **Gradle Build:** Successful (50 tasks executed)
- **Build Time:** 22 seconds
- **Signing:** Release signed
- **ProGuard:** Enabled
- **Target SDK:** Latest

### Testing Checklist:
- ✅ Notification offset calculations
- ✅ Global offset slider functionality
- ✅ Advanced settings per-prayer adjustments
- ✅ Total offset display accuracy
- ✅ Widget vertical centering
- ✅ Widget dynamic sizing
- ✅ Countdown timer behavior
- ✅ Auto-dismiss functionality

---

**Congratulations on the new release! 🎊**

This version represents a major improvement in user experience and notification flexibility. The simplified notification system makes it much easier for users to get prayer time reminders exactly when they need them.

