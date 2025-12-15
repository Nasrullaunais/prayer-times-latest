# Fajr Notification Offset Enhancement

## Summary
Enhanced the Advanced Notification Settings to provide a broader adjustment range for Fajr prayer notifications and added clearer user guidance.

## Changes Made

### 1. PrayerNotificationOffsets.kt
- **Added Fajr-specific offset constants:**
  - `FAJR_MIN_OFFSET = -30` (30 minutes after prayer time)
  - `FAJR_MAX_OFFSET = +30` (30 minutes before prayer time)
  
- **Maintained existing offset constants for other prayers:**
  - `MIN_OFFSET = -10` (10 minutes after prayer time)
  - `MAX_OFFSET = +10` (10 minutes before prayer time)

- **Added helper functions:**
  - `getMinOffset(type: PrayerTimeType)` - Returns appropriate min offset based on prayer type
  - `getMaxOffset(type: PrayerTimeType)` - Returns appropriate max offset based on prayer type

### 2. AdvancedNotificationSettings.kt
- **Updated PrayerOffsetSlider:**
  - Now uses dynamic min/max ranges based on prayer type
  - Fajr slider ranges from -30 to +30 minutes
  - Other prayers range from -10 to +10 minutes

- **Enhanced user guidance:**
  - Added clear explanation in the Advanced Settings header:
    - "• Positive (+): Notify before prayer time"
    - "• Negative (−): Notify after prayer time"
  - This helps users understand how the offset adjustments work

## User Experience

### Before
- All prayers had the same ±10 minute adjustment range
- No clear explanation of how positive/negative values worked

### After
- **Fajr prayer:** ±30 minute adjustment range (e.g., for those who wake up earlier or need more time to prepare)
- **Other prayers:** ±10 minute adjustment range (maintained for consistency)
- **Clear guidance:** Users can see exactly what positive and negative values mean
  - Positive values: Get notified BEFORE the prayer time (e.g., +15 means 15 minutes before)
  - Negative values: Get notified AFTER the prayer time (e.g., -5 means 5 minutes after)

## Technical Details

The changes are backward compatible:
- Existing user settings are preserved
- Default value remains 0 (notify at exact prayer time)
- Settings are stored in DataStore preferences per prayer type
- The slider automatically calculates the correct number of steps based on the range

## Testing Recommendations

1. Open Settings → Enable Notifications → Expand Advanced Settings
2. Verify Fajr slider shows range from -30 to +30 minutes
3. Verify other prayer sliders show range from -10 to +10 minutes
4. Verify the description text is visible and clear
5. Test setting various offsets and confirm notifications trigger at the correct time

