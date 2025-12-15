# Font Size Increase - Prayer Times v4.2.0

**Date:** November 13, 2025  
**Version:** 4.2.0  
**Build Type:** Release APK (Signed)

## Changes Summary

### Widget Font Size Increases (10% Larger)

All widget fonts have been increased by 10% throughout the application for better readability.

---

## 1. All Prayers Widget

### Previous Font Scaling:
- **Normal devices:** 1.0x (100%)
- **Samsung devices:** 1.15x (115%)

### New Font Scaling:
- **Normal devices:** 1.1x (110%) - **10% increase**
- **Samsung devices:** 1.265x (126.5%) - **10% increase**

### Formula:
```kotlin
// Previous
val fontScale = if (isSamsung) 1.15f else 1.0f

// New (10% increase applied)
val fontScale = if (isSamsung) 1.265f else 1.1f
```

### Effect on Dynamic Font Sizing:
The All Prayers Widget uses adaptive sizing based on widget dimensions:
- **Base calculation:** Font size = min(widthBased, heightBased)
- **Range:** 9sp - 24sp (before scaling)
- **After 10% increase:**
  - Normal devices: 9.9sp - 26.4sp
  - Samsung devices: 11.4sp - 30.4sp

---

## 2. Next Prayer Widget

### Previous Font Sizes:
- **Prayer name:** 16sp
- **Prayer time:** 22sp

### New Font Sizes (10% increase):
- **Prayer name:** 17.6sp (+1.6sp)
- **Prayer time:** 24.2sp (+2.2sp)

### Code Changes:
```kotlin
// Previous
fontSize = 16.sp  // Prayer name
fontSize = 22.sp  // Prayer time

// New
fontSize = 17.6.sp  // Prayer name
fontSize = 24.2.sp  // Prayer time
```

---

## Files Modified

### 1. AllPrayersWidgetContent.kt
```diff
- val fontScale = if (isSamsung) 1.15f else 1.0f
+ val fontScale = if (isSamsung) 1.265f else 1.1f
```

### 2. WidgetContent.kt (Next Prayer Widget)
```diff
- fontSize = 16.sp,  // Prayer name
+ fontSize = 17.6.sp,

- fontSize = 22.sp,  // Prayer time
+ fontSize = 24.2.sp,
```

---

## Build Information

### Release APK Details:
- **File:** `PrayerTimes-v4.2.0-larger-fonts-release.apk`
- **Size:** 2.9 MB
- **Location:** `/home/nasrulla/All Files/Projects/prayer-time-lk-main/apps/android/`
- **Signing:** Signed with release key
- **ProGuard:** Enabled (minified & optimized)

### Build Command:
```bash
./gradlew clean assembleRelease
```

### Build Status:
✅ **BUILD SUCCESSFUL** in 21s  
✅ 50 tasks executed  
✅ Signed with release keystore  
✅ Minified and optimized

---

## Font Size Comparison Table

| Widget | Element | Previous | New | Increase |
|--------|---------|----------|-----|----------|
| **All Prayers** | Base scale (normal) | 1.0x | 1.1x | +10% |
| **All Prayers** | Base scale (Samsung) | 1.15x | 1.265x | +10% |
| **All Prayers** | Min size (normal) | 9sp | 9.9sp | +0.9sp |
| **All Prayers** | Max size (normal) | 24sp | 26.4sp | +2.4sp |
| **All Prayers** | Min size (Samsung) | 10.35sp | 11.4sp | +1.05sp |
| **All Prayers** | Max size (Samsung) | 27.6sp | 30.4sp | +2.8sp |
| **Next Prayer** | Prayer name | 16sp | 17.6sp | +1.6sp |
| **Next Prayer** | Prayer time | 22sp | 24.2sp | +2.2sp |

---

## Testing Recommendations

### All Prayers Widget:
1. Test at 2x2 minimum size - verify text is still readable
2. Test at 4x4 medium size - verify font looks larger
3. Test at 5x5 large size - verify text doesn't become too large
4. Test on Samsung devices - verify extra scaling works
5. Verify all 5 prayers fit without overflow

### Next Prayer Widget:
1. Verify prayer name is more readable at 17.6sp
2. Verify prayer time is prominent at 24.2sp
3. Check centering and alignment still looks good
4. Test on different screen densities

---

## Installation

1. Uninstall previous version (optional, recommended for clean install)
2. Install the new APK:
   ```bash
   adb install PrayerTimes-v4.2.0-larger-fonts-release.apk
   ```
3. Or transfer to device and install manually

---

## Notes

- The 10% increase applies universally to all widget fonts
- Samsung devices get an additional benefit (15% on top of the base 10%)
- Dynamic sizing in All Prayers Widget scales proportionally
- Next Prayer Widget uses fixed sizes (now 10% larger)
- All changes maintain the responsive design and adaptive behavior
- No changes to app functionality - only font sizes increased

---

## Rollback Instructions

If you need to revert to previous font sizes:

### AllPrayersWidgetContent.kt:
```kotlin
val fontScale = if (isSamsung) 1.15f else 1.0f
```

### WidgetContent.kt:
```kotlin
fontSize = 16.sp,  // Prayer name
fontSize = 22.sp,  // Prayer time
```

Then rebuild with:
```bash
./gradlew clean assembleRelease
```

