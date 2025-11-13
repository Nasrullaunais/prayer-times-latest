package me.thanish.prayers.routes.settings.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.thanish.prayers.domain.PrayerNotificationOffsets
import me.thanish.prayers.domain.PrayerTimeType

@Composable
fun PrayerOffsetSlider(
    prayerType: PrayerTimeType,
    offset: Int,
    onOffsetChange: (Int) -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = prayerType.getLabel(context),
                fontSize = 14.sp,
                textAlign = TextAlign.Left,
                modifier = Modifier.weight(2f)
            )
            Text(
                text = formatOffset(offset),
                fontSize = 14.sp,
                textAlign = TextAlign.Right,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Slider(
            value = offset.toFloat(),
            onValueChange = { onOffsetChange(it.toInt()) },
            valueRange = PrayerNotificationOffsets.MIN_OFFSET.toFloat()..PrayerNotificationOffsets.MAX_OFFSET.toFloat(),
            steps = (PrayerNotificationOffsets.MAX_OFFSET - PrayerNotificationOffsets.MIN_OFFSET - 1)
        )
    }
}

@Composable
fun AdvancedNotificationSettings(
    enabled: Boolean,
    offsets: PrayerNotificationOffsets,
    onOffsetChange: (PrayerTimeType, Int) -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }

    AnimatedVisibility(visible = enabled) {
        Column(
            modifier = Modifier.padding(top = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    // Header - clickable to expand/collapse
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isExpanded = !isExpanded }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Advanced Settings",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Adjust notification time for each prayer",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = if (isExpanded) "Collapse" else "Expand",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Expandable content
                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                        ) {
                            PrayerOffsetSlider(
                                prayerType = PrayerTimeType.fajr,
                                offset = offsets.fajr,
                                onOffsetChange = { onOffsetChange(PrayerTimeType.fajr, it) }
                            )
                            PrayerOffsetSlider(
                                prayerType = PrayerTimeType.dhohr,
                                offset = offsets.dhohr,
                                onOffsetChange = { onOffsetChange(PrayerTimeType.dhohr, it) }
                            )
                            PrayerOffsetSlider(
                                prayerType = PrayerTimeType.asr,
                                offset = offsets.asr,
                                onOffsetChange = { onOffsetChange(PrayerTimeType.asr, it) }
                            )
                            PrayerOffsetSlider(
                                prayerType = PrayerTimeType.maghrib,
                                offset = offsets.maghrib,
                                onOffsetChange = { onOffsetChange(PrayerTimeType.maghrib, it) }
                            )
                            PrayerOffsetSlider(
                                prayerType = PrayerTimeType.isha,
                                offset = offsets.isha,
                                onOffsetChange = { onOffsetChange(PrayerTimeType.isha, it) }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatOffset(offset: Int): String {
    return when {
        offset > 0 -> "+$offset min"
        offset < 0 -> "$offset min"
        else -> "±0 min"
    }
}

