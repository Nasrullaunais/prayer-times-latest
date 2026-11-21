> **Outdated.** This describes an older Prayer Grid design. See [PRAYER_GRID_WIDGET.md](PRAYER_GRID_WIDGET.md).

# Root Cause Analysis: Prayer Grid Widget Countdown Not Updating

## Problem Statement
The Iqamah countdown timer in the Prayer Grid widget was not updating in real-time. Updates were occurring every 1-5 minutes instead of every second, causing a stuttering, unreliable countdown experience.

## Investigation Summary

### Initial Hypothesis
The alarm scheduling was using 5-second intervals which were too infrequent and being delayed by Android's battery optimizations.

### Actual Root Cause
After deeper investigation, the issue was **multi-layered**:

#### Layer 1: Alarm Scheduling (FIXED)
- ✅ Original interval was 5 seconds - changed to 1 second
- ✅ Missing API level checks for `setExactAndAllowWhileIdle`
- ✅ No fallback handling for SecurityException

#### Layer 2: Widget State Management (ROOT CAUSE - FIXED)
**This was the primary bottleneck preventing real-time updates.**

The `PrayerGridStore` DataStore implementation had a **60-second delay** in its data flow:

```kotlin
// OLD CODE - The real problem
private val interval: Long = 60_000 // Update every minute
override val data: Flow<PrayerTimeTable>
    get() {
        return flow {
            while (true) {
                // ... emit data ...
                delay(interval)  // ⚠️ 60 SECOND DELAY!
            }
        }
    }
```

**How this caused the problem:**
1. Alarms fire every 1 second ✓
2. `PrayerGridWidget().update()` is called ✓
3. Widget calls `provideGlance()` → `provideContent()` ✓
4. Composable reads `currentState<PrayerTimeTable>()` ✓
5. **BUT**: The DataStore flow only emits new data every 60 seconds ✗
6. Without new data emission, Glance doesn't trigger recomposition ✗
7. The countdown calculation using `Instant.now()` never runs ✗

**The Fix:**
```kotlin
// NEW CODE - Emit immediately on every collection
override val data: Flow<PrayerTimeTable>
    get() {
        return flow {
            // Emit immediately without delay or loop
            // Each time Glance collects from this flow, we compute fresh prayer times
            val prayerTable = PrayerTimeTable.forDate(...)
            emit(prayerTable)  // ✓ Immediate emission
        }
    }
```

## Technical Details

### Why the DataStore Pattern Caused Issues

Glance widgets use a state-based architecture:
1. Widget state is managed through `GlanceStateDefinition<T>`
2. State comes from a `DataStore<T>` 
3. The DataStore's `data` Flow provides the state
4. **Glance only recomposes when the Flow emits a new value**

Even though:
- Prayer times don't change during the day
- The countdown calculation uses `Instant.now()` (current time)
- We're calling `update()` every second

**Glance won't recompose if the DataStore Flow doesn't emit.**

### The Solution Architecture

```
┌─────────────────────────────────────────────────────────────┐
│ 1. AlarmManager fires every 1 second during countdown       │
│    (PrayerGridWidgetAlarmReceiver)                          │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│ 2. Calls PrayerGridWidget().update(context, glanceId)       │
│    (updateWidgetAsync function)                             │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│ 3. Glance calls provideGlance() → provideContent()          │
│    (PrayerGridWidget class)                                 │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│ 4. Reads currentState<PrayerTimeTable>()                    │
│    Glance collects from PrayerGridStore.data Flow           │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│ 5. PrayerGridStore emits IMMEDIATELY (no delay)             │
│    Fresh PrayerTimeTable with current prayer times          │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│ 6. Composable recomposes with new state                     │
│    Calls Instant.now() to get current time                  │
│    Recalculates countdown: remaining = endTime - now        │
│    Updates UI with fresh countdown value                    │
└─────────────────────────────────────────────────────────────┘
```

## Files Modified

### Critical Changes

1. **PrayerGridStore.kt** (ROOT CAUSE FIX)
   - Removed 60-second delay from data flow
   - Flow now emits immediately on every collection
   - Enables real-time recomposition

2. **PrayerGridWidgetAlarmReceiver.kt** (IMPROVED)
   - Changed countdown interval from 5s to 1s
   - Added API level checks for alarm scheduling
   - Added fallback handling for SecurityException
   - Enhanced logging for debugging

3. **PrayerGridWidgetContent.kt** (ENHANCED)
   - Added logging to track recomposition
   - Added logging for countdown calculations
   - No functional changes (countdown logic was already correct)

### Supporting Changes

4. **CountdownUpdateWorker.kt**
   - Added deprecation notice (no longer actively used)

5. **PrayerGridWidgetAlarmReceiver.kt - updateWidgetAsync()**
   - Enhanced logging to track update timing
   - Better error handling

## Testing & Verification

### How to Verify the Fix

1. **Enable logging:**
   ```bash
   adb logcat -s PrayerGridAlarm:D PrayerGridContent:D PrayerGridStore:D
   ```

2. **Check for these log patterns:**
   ```
   PrayerGridAlarm: Scheduled countdown alarm in 1 second at [timestamp]
   PrayerGridAlarm: Starting widget update at [timestamp]
   PrayerGridStore: Emitting prayer table at [timestamp]
   PrayerGridContent: PrayerGridWidgetContent recomposing at time: [timestamp]
   PrayerGridContent: Countdown active for [prayer]: M:SS remaining (COLOR)
   ```

3. **Verify countdown updates every second:**
   - Watch the widget during Iqamah period
   - Countdown should decrement smoothly: 9:59, 9:58, 9:57...
   - No stuttering or long gaps

4. **Check color transitions:**
   - 10:00 - 5:01: Green background
   - 5:00 - 2:01: Orange background  
   - 2:00 - 0:00: Red background

### Performance Impact

**Before:**
- DataStore flow delay: 60 seconds
- Widget updates: Every 60+ seconds during countdown
- Result: Stuttering countdown, missed transitions

**After:**
- DataStore flow delay: 0 seconds (immediate)
- Widget updates: Every 1 second during countdown
- Alarm overhead: ~50 minutes/day (5 prayers × 10 minutes each)
- Battery impact: Minimal - only during active countdown periods
- Result: Smooth, real-time countdown

## Lessons Learned

1. **State Management in Glance is Critical**
   - Glance widgets only recompose when state changes
   - DataStore Flow emissions trigger recomposition
   - Even if composables read `Instant.now()`, they won't recalculate without recomposition

2. **Alarm Scheduling is Not Enough**
   - You can call `update()` as often as you want
   - But if the state source doesn't emit, nothing happens
   - The entire data flow chain must support your update frequency

3. **Debugging Strategy**
   - Add logging at EVERY layer of the architecture
   - Track: Alarms → Update calls → State emissions → Recompositions → Calculations
   - This revealed the 60-second bottleneck

## Future Considerations

1. **Battery Optimization**
   - Current: 1-second updates for 50 minutes/day
   - Consider: User preference for update frequency (1s, 2s, 5s)
   - Consider: Battery-aware mode that adjusts frequency

2. **State Caching**
   - Currently: No caching, fresh emission on every update
   - Benefit: Real-time updates work perfectly
   - Tradeoff: Slight CPU overhead (minimal impact)

3. **Alternative Architectures**
   - Could use `LaunchedEffect` with delay in composable (Glance may not support)
   - Could use `rememberUpdatedState` (Glance may not support)
   - Current approach is the most reliable for Glance widgets

## Conclusion

The countdown timer issue was caused by a **data flow bottleneck** in the `PrayerGridStore`, not just alarm scheduling. By removing the 60-second delay from the DataStore flow emission, we enabled true real-time updates. Combined with 1-second alarm scheduling, the countdown now updates smoothly without stutter.

The fix required understanding Glance's state-based recomposition model and ensuring every layer of the data flow supports second-by-second updates.

