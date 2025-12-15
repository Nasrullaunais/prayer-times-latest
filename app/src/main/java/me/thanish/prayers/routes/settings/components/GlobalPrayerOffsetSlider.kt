package me.thanish.prayers.routes.settings.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.thanish.prayers.domain.GlobalPrayerOffset

@Composable
fun GlobalPrayerOffsetSlider(
    offset: GlobalPrayerOffset,
    onOffsetChange: (GlobalPrayerOffset) -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier.padding(top = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Notify before/after prayer time",
                fontSize = 16.sp,
                textAlign = TextAlign.Left,
                modifier = Modifier.weight(2f)
            )
            Text(
                text = offset.getLabel(context),
                fontSize = 12.sp,
                textAlign = TextAlign.Right,
            )
        }
        Slider(
            value = offset.offset.toFloat(),
            onValueChange = { onOffsetChange(GlobalPrayerOffset(it.toInt())) },
            valueRange = GlobalPrayerOffset.MIN_OFFSET.toFloat()..GlobalPrayerOffset.MAX_OFFSET.toFloat(),
            steps = 0  // Remove dots from slider
        )
        // Helper text
        Text(
            text = when {
                offset.offset < 0 -> "You'll be notified ${-offset.offset} minutes before each prayer time"
                offset.offset > 0 -> "You'll be notified ${offset.offset} minutes after each prayer time"
                else -> "You'll be notified at each prayer time"
            },
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

