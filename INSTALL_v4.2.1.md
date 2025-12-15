# Installation Guide - Prayer Times v4.2.1

## 📦 APK Location
**File:** `PrayerTimes-v4.2.1-release.apk` (2.9 MB)

## ✨ What's New in This Build
- **Smaller widget sizes optimized for HyperOS**
- Next Prayer Widget: 80dp × 60dp (was 120dp × 80dp)
- All Prayers Widget: 120dp × 180dp (was 180dp × 240dp)
- Both widgets are fully resizable

## 📱 Installation Steps

### Method 1: Direct Installation on Android Device

1. **Transfer the APK** to your Android device:
   - Via USB cable
   - Via cloud storage (Google Drive, Dropbox, etc.)
   - Via messaging app (WhatsApp, Telegram, etc.)

2. **Enable Unknown Sources** (if not already enabled):
   - Go to **Settings** > **Security** or **Privacy**
   - Enable **Install from Unknown Sources** or **Install Unknown Apps**
   - Grant permission to the app you're using to install (e.g., Files, Chrome)

3. **Install the APK**:
   - Navigate to the APK file using your file manager
   - Tap on `PrayerTimes-v4.2.1-release.apk`
   - Tap **Install**
   - Wait for installation to complete
   - Tap **Open** to launch the app

### Method 2: Using ADB (for developers)

```bash
adb install -r PrayerTimes-v4.2.1-release.apk
```

## 🔐 Security Notice

You may see warnings like:
- "This app is from an unknown source"
- "Play Protect doesn't recognize this app"
- "Package appears to be invalid"

**These are normal** because this is a self-signed APK (not from Play Store). The APK is properly signed and safe to install.

### On HyperOS/MIUI:
If you get "Package appears to be invalid":
1. Tap on the APK again
2. When the error appears, wait a few seconds
3. An "Install anyway" or "Continue" button should appear
4. Tap it to proceed with installation

Alternatively:
1. Go to **Settings** > **Additional Settings** > **Developer Options**
2. Enable **USB debugging** and **Install via USB**
3. Try installing again

## 🎨 Adding Widgets

After installation:

### Next Prayer Widget
1. Long-press on your home screen
2. Tap **Widgets**
3. Find **Prayer Times**
4. Drag **Next Prayer** widget to your home screen
5. Resize as needed (starting from 80dp × 60dp)

### All Prayers Widget
1. Long-press on your home screen
2. Tap **Widgets**
3. Find **Prayer Times**
4. Drag **All Prayers** widget to your home screen
5. Resize as needed (starting from 120dp × 180dp)

## 📋 System Requirements

- **Minimum:** Android 8.0 (Oreo) - API 26
- **Target:** Android 15 - API 35
- **Recommended:** Android 12 or higher for best widget experience

## 🔧 Troubleshooting

### "App not installed" error
- Make sure you have enough storage space (at least 10 MB free)
- Uninstall any previous version first
- Restart your device and try again

### Widgets not appearing
- Make sure the app has all required permissions
- Restart your launcher (or restart device)
- Try re-adding the widget

### Widget sizes too large/small
- Long-press the widget
- Drag the resize handles to adjust size
- The widgets are fully resizable within their min/max bounds

## 📞 Support

If you encounter any issues, please check the following:
- Android version compatibility
- Available storage space
- App permissions (Location, Notifications)
- Widget placement and sizing

---

**Version:** 4.2.0 (Build 33)  
**Package:** me.thanish.prayers  
**Signed:** Yes (SHA256withRSA)  
**Build Date:** November 13, 2024

