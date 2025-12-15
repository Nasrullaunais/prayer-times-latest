# Widget Font Size Fix for One UI 7

## Issue
Widget font sizes were too small on One UI 7 devices, making it difficult to read prayer times.

## Changes Made

### 1. Next Prayer Widget (`WidgetContent.kt`)
- **Prayer Type Label**: Increased from `17.6sp` to `26sp` (+48% increase)
- **Prayer Time**: Increased from `24.2sp` to `36sp` (+49% increase)

### 2. All Prayers Widget (`AllPrayersWidgetContent.kt`)
- **Samsung Font Scale**: Increased from `1.265f` to `1.6f` (+26.5% boost for One UI 7)
- **General Font Scale**: Increased from `1.1f` to `1.25f` (+13.6% boost for non-Samsung devices)
- **Height-based Font Calculation**: Increased multiplier from `0.45f` to `0.52f`
- **Font Size Range**: Increased minimum from `11f` to `16f` and maximum from `28f` to `36f`
- **Row Height**: Increased by changing divisor from `0.85f` to `0.60f` (~42% taller rows)
- **Row Spacing**: Added `6.dp` spacing between prayer rows
- **Row Padding**: Increased vertical padding from `4.dp` to `6.dp`
- **Responsive Layout**: Widget now hides prayer names when width < 150dp, showing only prayer times for narrow widgets

## Impact
- All widget text will be significantly larger (~48% increase) and much more readable on One UI 7 devices
- Samsung devices get an additional boost (60% scale) to account for One UI 7's display characteristics
- All prayers widget now has ~42% taller rows for significantly better readability
- Added 6dp spacing between rows for better visual separation
- Increased internal row padding for more breathing room
- Non-Samsung devices also benefit from increased base font sizes (25% boost)
- Dynamic font sizing still ensures text fits within widget bounds
- Minimum font size raised to 16sp to ensure readability on all devices
- **Responsive layout**: When widget is horizontally shrunk (< 150dp width), prayer names are hidden and only prayer times are shown in the center, allowing the widget to fit in narrow spaces while maintaining readability

## Testing Recommendations
1. Test on Samsung devices with One UI 7
2. Verify widget readability at different widget sizes
3. Check both "Next Prayer" and "All Prayers" widgets
5. Test narrow widget mode (< 150dp width) to verify prayer names are hidden and only times are shown
4. Ensure text doesn't overflow on smaller widget sizes

## Files Modified
- `/app/src/main/java/me/thanish/prayers/widget/nextprayer/WidgetContent.kt`
- `/app/src/main/java/me/thanish/prayers/widget/allprayers/AllPrayersWidgetContent.kt`

---
*Date: November 13, 2025*

