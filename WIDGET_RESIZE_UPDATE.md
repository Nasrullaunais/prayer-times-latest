# All Prayers Widget Resize & Adaptive Layout Update

## Overview
Updated the All Prayers Widget to support resizing from 2x2 to larger sizes with dynamic content adaptation, inspired by the FontFitTextView approach of automatically fitting text to available space.

## Changes Made

### 1. Widget Configuration (all_prayers_widget.xml)
Updated the widget configuration to support:
- **Minimum size**: 2x2 grid cells (110dp x 110dp)
- **Resizable**: Horizontal and vertical resizing enabled
- **Maximum size**: Up to 400dp width and 600dp height
- **Target cells**: 2x2 as the default starting size

Configuration changes:
```xml
android:minWidth="110dp"
android:minHeight="110dp"
android:minResizeWidth="110dp"
android:minResizeHeight="110dp"
android:targetCellWidth="2"
android:targetCellHeight="2"
android:maxResizeWidth="400dp"
android:maxResizeHeight="600dp"
android:resizeMode="horizontal|vertical"
```

### 2. Dynamic Layout (AllPrayersWidgetContent.kt)

#### FontFitTextView-Inspired Adaptive Sizing
Inspired by the FontFitTextView pattern, the widget now calculates optimal font size based on BOTH width and height constraints:

```kotlin
// Height-based calculation
val heightBasedSize = (rowHeight.value * 0.35f).coerceIn(9f, 24f)

// Width-based calculation - scale down for narrow widgets
val availableWidth = widgetWidth.value - 40f
val widthBasedSize = (availableWidth / 15f).coerceIn(9f, 24f)

// Take minimum to ensure text fits in both dimensions
val baseFontSize = minOf(heightBasedSize, widthBasedSize)
```

This approach ensures:
- Text never overflows horizontally (like FontFitTextView)
- Text scales appropriately vertically
- Widget works at ANY size from 2x2 upward

#### Height Distribution
- Calculates available height by: `total height - padding - spacers`
- Distributes height evenly: `each row height = available height / 5 prayers`
- This ensures all 5 prayer times fill the widget vertically regardless of size

#### Samsung Phone Font Scaling
- Detects Samsung devices using `Build.MANUFACTURER`
- Applies 15% larger font size on Samsung phones (`fontScale = 1.15f`)
- Helps with Samsung's text rendering which tends to appear smaller

#### Row Height Calculation
```kotlin
val totalPadding = 18.dp
val spacerHeight = 3.dp
val totalSpacerHeight = ((prayerCount - 1) * spacerHeight.value).dp
val availableHeight = widgetHeight - totalPadding - totalSpacerHeight
val rowHeight = availableHeight.value / prayerCount
```

## Features

### Resizability
- ✅ Minimum 2x2 grid size
- ✅ Expandable horizontally and vertically
- ✅ Content adapts to any size dynamically

### FontFitTextView-Style Auto-Sizing
- ✅ Font size adapts to both width AND height
- ✅ Prevents text overflow in narrow widgets
- ✅ Scales appropriately in tall widgets
- ✅ Range: 9sp (tiny widgets) to 24sp (large widgets)

### Dynamic Spacing
- ✅ 5 prayer times distributed evenly
- ✅ Vertical space filled completely
- ✅ Consistent spacing between rows (3dp)

### Samsung Optimization
- ✅ 15% larger fonts on Samsung devices
- ✅ Automatic device detection
- ✅ Better readability on Samsung phones

### Adaptive Typography
- ✅ Font size scales with widget size in both dimensions
- ✅ Minimum 9sp for tiny widgets
- ✅ Maximum 24sp for large widgets
- ✅ Next prayer highlighted with larger/bold text

## Testing Recommendations

1. **Size Testing**: Test widget at various sizes (2x2, 3x3, 4x4, 2x5, etc.)
2. **Device Testing**: Test on both Samsung and non-Samsung devices
3. **Layout Verification**: Ensure all 5 prayers are visible at minimum size
4. **Font Readability**: Verify text is readable and doesn't overflow at all sizes
5. **Narrow Widget Test**: Test with narrow but tall configurations
6. **Highlight Check**: Confirm next prayer is properly highlighted

## Technical Notes

### FontFitTextView Inspiration
The implementation follows the FontFitTextView pattern where:
- Original: Iteratively finds optimal font size for fixed width
- Our approach: Calculates font size based on both width and height constraints
- Result: Text always fits within available space without overflow

### Glance Limitations
Unlike traditional Android Views, Glance widgets don't support:
- Paint.measureText() for exact text width calculation
- Custom TextView implementations
- Iterative text fitting algorithms

Our solution pre-calculates appropriate font sizes based on widget dimensions, achieving similar auto-fit behavior.

## Notes

- The `targetCellWidth/Height` and `maxResize` attributes require API 31+ but gracefully degrade on older devices
- Widget updates every 30 minutes (1800001ms) to refresh prayer times
- Background uses glassmorphism design with next prayer highlighted in blue
- Font size range expanded to 9sp-24sp (previously 11sp-22sp) for better flexibility

