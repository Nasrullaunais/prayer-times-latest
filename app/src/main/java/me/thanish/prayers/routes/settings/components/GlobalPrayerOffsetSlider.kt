package me.thanish.prayers.routes.settings.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.thanish.prayers.R
import me.thanish.prayers.domain.GlobalPrayerOffset

@Composable
fun GlobalPrayerOffsetSlider(
    offset: GlobalPrayerOffset,
    onOffsetChange: (GlobalPrayerOffset) -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier.padding(top = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.route_settings_notify_timing),
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = offset.getLabel(context),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = offset.offset.toFloat(),
            onValueChange = { onOffsetChange(GlobalPrayerOffset(it.toInt())) },
            valueRange = GlobalPrayerOffset.MIN_OFFSET.toFloat()..GlobalPrayerOffset.MAX_OFFSET.toFloat(),
            steps = 0
        )
        // Helper text
        Text(
            text = when {
                offset.offset < 0 -> stringResource(R.string.route_settings_notify_before, -offset.offset)
                offset.offset > 0 -> stringResource(R.string.route_settings_notify_after, offset.offset)
                else -> stringResource(R.string.route_settings_notify_at_time)
            },
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}
