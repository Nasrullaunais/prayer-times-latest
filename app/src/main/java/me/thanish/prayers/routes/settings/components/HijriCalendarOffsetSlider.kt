package me.thanish.prayers.routes.settings.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.thanish.prayers.R
import me.thanish.prayers.domain.HijriCalendarOffset

@Composable
fun HijriCalendarOffsetSlider(
    offset: HijriCalendarOffset,
    onOffsetChange: (HijriCalendarOffset) -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier.padding(top = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.route_settings_hijri_calendar_offset_days),
                fontSize = 16.sp,
                textAlign = TextAlign.Left,
                modifier = Modifier.weight(2f)
            )
            Text(
                text = offset.getLabel(context),
                fontSize = 16.sp,
                textAlign = TextAlign.Right,
            )
        }
        Slider(
            value = offset.offset.toFloat(),
            onValueChange = { onOffsetChange(HijriCalendarOffset(kotlin.math.round(it).toInt())) },
            valueRange = HijriCalendarOffset.MIN_OFFSET.toFloat()..HijriCalendarOffset.MAX_OFFSET.toFloat(),
            steps = (HijriCalendarOffset.MAX_OFFSET - HijriCalendarOffset.MIN_OFFSET - 1)
        )
    }
}
