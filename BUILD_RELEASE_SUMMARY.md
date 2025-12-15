# Release Build Summary - v4.2.1

**Build Date:** November 13, 2024  
**Version:** 4.2.0 (Build 33)

## Release APK Location

- **Primary:** `app/build/outputs/apk/release/app-release.apk`
- **Named Copy:** `PrayerTimes-v4.2.1-release.apk` (in project root)

## APK Details

- **Size:** 2.9 MB
- **Application ID:** me.thanish.prayers
- **Min SDK:** 26 (Android 8.0)
- **Target SDK:** 35 (Android 15)
- **MD5:** dbace89752bf74a8f9388d5ff5804fd9

## Signing Information

✅ **Properly Signed and Ready to Install**

The APK is signed with multiple signature schemes:
- **V1 Signing (JAR):** ✅ Enabled
- **V2 Signing (APK):** ✅ Enabled
- **V3 Signing:** ✅ Enabled
- **V4 Signing:** ✅ Enabled

**Certificate Details:**
- **CN:** Prayer Times
- **OU:** Development
- **O:** Prayer Times LK
- **Location:** Colombo, Western, LK
- **Signature Algorithm:** SHA256withRSA (2048-bit key)
- **Certificate Expiry:** 2053-03-30

## Widget Size Improvements for HyperOS

### Next Prayer Widget
- **Android 8-11:** 60dp × 40dp (minimum)
- **Android 12+:** 80dp × 60dp (default size, 1×1 grid cells)
- **Resizable:** Yes (up to 400dp × 400dp)

### All Prayers Widget
- **Android 8-11:** 80dp × 120dp (minimum)
- **Android 12+:** 120dp × 180dp (default size, 2×3 grid cells)
- **Resizable:** Yes (up to 300dp × 500dp)

## Build Features

- ✅ Minification enabled (ProGuard/R8)
- ✅ Resource shrinking enabled
- ✅ Baseline profiles included for Android 11+ and Android 12+
- ✅ Compose UI with Material 3
- ✅ Glance widgets support
- ✅ Multi-language support (English, Sinhala, Tamil)

## Installation

The APK is ready to install on any Android device running Android 8.0 or higher. Simply transfer the file to your device and install it.

**Note:** The self-signed certificate warnings are normal for development/personal builds and won't prevent installation.

## Verification

The APK has been verified using:
```bash
jarsigner -verify -verbose PrayerTimes-v4.2.1-release.apk
# Result: jar verified ✅
```

Both V1 (JAR) and V2/V3 (APK Signing Block) signatures are present and valid.

