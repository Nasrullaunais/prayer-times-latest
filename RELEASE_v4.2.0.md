# Prayer Times LK - Version 4.2.0 Release

## 📦 Release Information

**Version**: 4.2.0  
**Version Code**: 33  
**Release Date**: November 13, 2025  
**File Size**: 2.8 MB  
**Target SDK**: Android 35 (Android 14+)  
**Minimum SDK**: Android 26 (Android 8.0 Oreo)

**APK File**: `PrayerTimes-v4.2.0-release.apk`

---

## ✨ What's New in 4.2.0

### 🎨 Material 3 Expressive Design
- Complete redesign with Material Design 3 principles
- Vibrant, expressive color system
- Clear visual hierarchy for prayer times
- Next prayer prominently highlighted with **primaryContainer** color
- Current prayer distinguished with **secondaryContainer** color
- Beautiful rounded corners (24-28dp) throughout the app
- Proper elevation and depth with tonal surfaces

### 🔔 Improved Notifications
- **Clearer notification content**: "It's time for Asr Prayer at 3:45 PM"
- **Elegant progress bar countdown** in expanded notification view
- Automatic progress updates every 30 seconds
- Visual countdown combined with chronometer timer
- Better Material Design notification styling
- High priority for visibility

### 📱 Widget Improvements
- **All Prayers Widget**: Resized from 3×4 to **2×3** for better fit
- **Larger fonts** in both widgets for improved readability
  - All Prayers Widget: 16sp/17sp (was 14sp/15sp)
  - Next Prayer Widget: 16sp label, 22sp time (was 14sp/18sp)
- Clearer highlighting of next prayer
- Better contrast and Material 3 colors

### ⚙️ Settings Enhancements
- **Rounder dropdown menus** (20dp corners) for city and method selection
- Smoother, more modern appearance
- Consistent with overall Material 3 design

### 🌐 Localization
- Updated translations for Sinhala (සිංහල)
- Updated translations for Tamil (தமிழ்)
- All new strings properly translated

---

## 🎯 Key Features

### Prayer Times
✅ Accurate prayer times for all Sri Lankan cities and districts  
✅ ACJU methodology support  
✅ Old method (Colombo) support  
✅ Hijri calendar with adjustable offset  
✅ Horizontal pager for date navigation  
✅ Material 3 expressive design with clear visual hierarchy

### Notifications
✅ Smart notifications before Iqamah time  
✅ Customizable notification offset (5-30 minutes)  
✅ Prayer-specific offset customization  
✅ Progress bar countdown (NEW!)  
✅ Automatic expiration at Iqamah time  
✅ Non-intrusive 30-second update interval

### Widgets
✅ Next Prayer Widget (1×1) - Shows upcoming prayer  
✅ All Prayers Widget (2×3) - Shows all 6 prayer times  
✅ Auto-updates every 15 minutes  
✅ Next prayer highlighting  
✅ Larger, more readable fonts

### Qibla Compass
✅ Accurate direction to Mecca  
✅ Offline functionality  
✅ Real-time compass calibration  
✅ Location-based calculation

### Design
✅ Material Design 3 (Material You)  
✅ Dynamic color support (Android 12+)  
✅ Dark mode with proper theming  
✅ Edge-to-edge display  
✅ Smooth animations and transitions  
✅ Glassmorphic bottom navigation bar

---

## 🔧 Technical Improvements

### Android 12+ Optimizations
- ✅ Proper handling of exact alarm permissions
- ✅ Notification runtime permissions
- ✅ Dynamic color system (Material You)
- ✅ Improved widget sizing with targetCellWidth/Height
- ✅ Background work optimizations with WorkManager
- ✅ Better notification channel management

### Performance
- ✅ Minified and shrunk resources (ProGuard/R8)
- ✅ Optimized APK size (2.8 MB)
- ✅ Efficient notification updates (30s intervals)
- ✅ Proper cleanup and auto-cancellation
- ✅ Battery-efficient background work

### Code Quality
- ✅ Clean architecture with separation of concerns
- ✅ Material 3 Compose components
- ✅ Proper error handling
- ✅ Type-safe navigation
- ✅ Modular component structure
- ✅ Well-documented code

---

## 📱 Installation

### Method 1: Direct APK Installation

1. Download `PrayerTimes-v4.2.0-release.apk`
2. Tap to install
3. If you see **Play Protect warning**:
   - Tap "More details"
   - Tap "Install anyway"
4. Grant permissions when prompted
5. Done!

**See**: [INSTALLATION-GUIDE.md](INSTALLATION-GUIDE.md) for detailed instructions

### Method 2: Google Play Store (Recommended)
*Coming soon* - No Play Protect warnings, automatic updates

---

## ⚠️ Important Notes

### Play Protect Warning
You will see a Google Play Protect warning when installing this APK because:
- The app is not on Google Play Store (yet)
- It's signed with our own certificate (not Google's)

**This is safe to bypass** - the app is open source and contains no malicious code.

**See**: [PLAY_PROTECT_WARNING_SOLUTIONS.md](PLAY_PROTECT_WARNING_SOLUTIONS.md) for details

### Permissions Required

**Essential**:
- 🔔 **Notifications** - For prayer time alerts
- ⏰ **Exact Alarms** - For precise prayer notifications
- 📶 **Boot Completed** - To restore alarms after restart

**Optional**:
- 📍 **Location** - Only for Qibla compass (not stored/shared)

---

## 🆕 Upgrade Notes

### From 4.1.0 to 4.2.0
- ✅ Settings and preferences are preserved
- ✅ Notification schedules are maintained
- ✅ Widgets will update automatically
- ⚠️ You may need to re-grant notification permission (Android 13+)
- ⚠️ Widgets may need to be re-added for new 2×3 size

### Clean Install Recommended If:
- Experiencing any issues
- Coming from very old version (< 4.0)
- Widgets not updating properly

---

## 🐛 Bug Fixes

- Fixed notification content format
- Improved widget layout on different screen sizes
- Better handling of system theme changes
- Fixed dropdown menu appearance
- Improved dark mode color contrasts
- Better Material 3 component theming

---

## 📊 Compatibility

### Supported Android Versions
- ✅ Android 8.0 (Oreo) - Minimum
- ✅ Android 9.0 (Pie)
- ✅ Android 10
- ✅ Android 11
- ✅ Android 12 - Full Material You support
- ✅ Android 13 - Runtime notification permissions
- ✅ Android 14 - Latest features
- ✅ Android 15 - Tested and optimized

### Supported Devices
- ✅ Phones (all screen sizes)
- ✅ Tablets (responsive layouts)
- ✅ Foldables (adaptive UI)

### Supported Languages
- 🇬🇧 English
- 🇱🇰 Sinhala (සිංහල)
- 🇱🇰 Tamil (தமிழ்)

---

## 📄 Files Included

```
PrayerTimes-v4.2.0-release.apk          - Main APK file (2.8 MB)
INSTALLATION-GUIDE.md                   - Installation instructions
PLAY_PROTECT_WARNING_SOLUTIONS.md       - How to handle Play Protect
MATERIAL3_EXPRESSIVE_DESIGN.md          - Design system documentation
WIDGET_NOTIFICATION_UPDATES.md          - Widget & notification details
RELEASE_v4.2.0.md                       - This file
```

---

## 🔐 Security & Privacy

### What This App Does
- ✅ Calculates prayer times locally on your device
- ✅ Schedules exact alarms for notifications
- ✅ Updates widgets periodically
- ✅ Calculates Qibla direction using your location

### What This App Does NOT Do
- ❌ NO internet connection required (except optional location)
- ❌ NO data collection or analytics
- ❌ NO ads or tracking
- ❌ NO personal information stored
- ❌ NO data sent to servers
- ❌ NO background location tracking

### Open Source
- 📖 Full source code available on GitHub
- 🔍 Anyone can review and audit the code
- 🤝 Community-driven development
- 📜 MIT License - Free and open

---

## 🚀 Future Plans

### Short Term (Next Release)
- Publish to Google Play Store
- Add more customization options
- Improve widget themes
- Additional calculation methods

### Long Term
- F-Droid repository submission
- More language support
- Islamic calendar integration
- Tasbih counter feature
- Prayer history tracking

---

## 🤝 Contributing

This is an open-source project. We welcome:
- 🐛 Bug reports
- 💡 Feature suggestions
- 🔧 Code contributions
- 🌐 Translation improvements
- 📖 Documentation updates

**GitHub**: [Your Repository URL]

---

## 📝 Changelog

### Version 4.2.0 (November 13, 2025)
- ✨ Complete Material 3 expressive design implementation
- ✨ Improved notifications with progress countdown
- ✨ Widget size change (2×3) and font size improvements
- ✨ Rounder dropdown menus in settings
- 🐛 Various bug fixes and improvements
- 🌐 Updated translations

### Version 4.1.0
- Material 3 initial implementation
- Glassmorphism design (later replaced)
- Improved notification system
- Widget improvements

---

## 📞 Support

- **Issues**: [GitHub Issues](https://github.com/YOUR_REPO/issues)
- **Discussions**: [GitHub Discussions](https://github.com/YOUR_REPO/discussions)
- **Website**: https://prayertime.lk
- **Email**: support@prayertime.lk

---

## 🙏 Credits

**Developed by**: Thanish  
**For**: Sri Lankan Muslim Community  
**License**: MIT License  
**Calculation Method**: ACJU (All Ceylon Jamiyyathul Ulama)

---

## 📜 License

MIT License - See [LICENSE](LICENSE) file for details

You are free to:
- ✅ Use the app
- ✅ Study the source code
- ✅ Modify and distribute
- ✅ Use commercially

---

## ✅ Verification

**APK Signature**: prayers-release-key.jks  
**Package Name**: me.thanish.prayers  
**Version Code**: 33  
**Version Name**: 4.2.0  
**Build Type**: Release  
**Minified**: Yes  
**Shrunk Resources**: Yes  

**SHA-256 Fingerprint**:
```
Run: keytool -printcert -jarfile PrayerTimes-v4.2.0-release.apk
```

---

**Jazakallah Khair for using Prayer Times LK! 🤲**

**May this app help you in your daily prayers.**

