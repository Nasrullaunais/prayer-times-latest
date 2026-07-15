package me.thanish.prayers.routes.settings.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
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
import androidx.compose.runtime.LaunchedEffect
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
import kotlinx.coroutines.delay
import me.thanish.prayers.domain.PrayerNotificationOffsets
import me.thanish.prayers.domain.PrayerTimeType

@Composable
fun PrayerOffsetSlider(
    prayerType: PrayerTimeType,
    offset: Int,
    onOffsetChange: (Int) -> Unit,
    globalOffset: Int
) {
    val context = LocalContext.current
    val minOffset = PrayerNotificationOffsets.getMinOffset(prayerType)
    val maxOffset = PrayerNotificationOffsets.getMaxOffset(prayerType)

    // Calculate total offset (global + prayer-specific)
    val totalOffset = globalOffset + offset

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
            valueRange = minOffset.toFloat()..maxOffset.toFloat(),
            steps = 0  // Remove dots from slider
        )
        // Helper text showing when notification will come
        Text(
            text = formatNotificationInfo(prayerType.getLabel(context), totalOffset),
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
fun AdvancedNotificationSettings(
    enabled: Boolean,
    offsets: PrayerNotificationOffsets,
    onOffsetChange: (PrayerTimeType, Int) -> Unit,
    globalOffset: Int
) {
    var isExpanded by remember { mutableStateOf(false) }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }

    LaunchedEffect(isExpanded) {
        if (isExpanded) {
            // Wait briefly for expand animation so the scroll feels natural.
            delay(120)
            bringIntoViewRequester.bringIntoView()
        }
    }

    AnimatedVisibility(visible = enabled) {
        Column(
            modifier = Modifier.padding(top = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(bringIntoViewRequester)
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
                                text = "Advanced",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Set different timing for each prayer",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                            Text(
                                text = "- = before prayer, + = after prayer",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                modifier = Modifier.padding(top = 4.dp),
                                lineHeight = 14.sp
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
                                onOffsetChange = { onOffsetChange(PrayerTimeType.fajr, it) },
                                globalOffset = globalOffset
                            )
                            PrayerOffsetSlider(
                                prayerType = PrayerTimeType.dhohr,
                                offset = offsets.dhohr,
                                onOffsetChange = { onOffsetChange(PrayerTimeType.dhohr, it) },
                                globalOffset = globalOffset
                            )
                            PrayerOffsetSlider(
                                prayerType = PrayerTimeType.asr,
                                offset = offsets.asr,
                                onOffsetChange = { onOffsetChange(PrayerTimeType.asr, it) },
                                globalOffset = globalOffset
                            )
                            PrayerOffsetSlider(
                                prayerType = PrayerTimeType.maghrib,
                                offset = offsets.maghrib,
                                onOffsetChange = { onOffsetChange(PrayerTimeType.maghrib, it) },
                                globalOffset = globalOffset
                            )
                            PrayerOffsetSlider(
                                prayerType = PrayerTimeType.isha,
                                offset = offsets.isha,
                                onOffsetChange = { onOffsetChange(PrayerTimeType.isha, it) },
                                globalOffset = globalOffset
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

private fun formatNotificationInfo(prayerName: String, offset: Int): String {
    return when {
        offset < 0 -> "${-offset} min before $prayerName"
        offset > 0 -> "$offset min after $prayerName"
        else -> "At $prayerName time"
    }
}
