package me.thanish.prayers.routes.home.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.thanish.prayers.R
import me.thanish.prayers.domain.PrayerTime
import me.thanish.prayers.domain.PrayerTimeCity
import me.thanish.prayers.domain.PrayerTimeMethod
import me.thanish.prayers.domain.PrayerTimeTable
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * Initial page date is the earliest date you can view.
 */
val INITIAL_PAGE_DATE: LocalDate = LocalDate.of(2025, 1, 1)

/**
 * Maximum page date is the latest date you can view.
 */
val MAXIMUM_PAGE_DATE: LocalDate = LocalDate.of(2026, 12, 31)

@Composable
fun MainRouteContent(
    method: PrayerTimeMethod,
    city: PrayerTimeCity,
    initialDate: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val initialPage = ChronoUnit.DAYS.between(INITIAL_PAGE_DATE, initialDate).toInt()
    val maximumPage = ChronoUnit.DAYS.between(INITIAL_PAGE_DATE, MAXIMUM_PAGE_DATE).toInt()

    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { maximumPage + 1 }
    )
    val coroutineScope = rememberCoroutineScope()
    val todayPage = remember { ChronoUnit.DAYS.between(INITIAL_PAGE_DATE, PrayerTimeTable.getDisplayDate()).toInt() }
    val isNotToday = pagerState.currentPage != todayPage
    var showDatePicker by remember { mutableStateOf(false) }

    // Sync external date change with pager
    LaunchedEffect(initialDate) {
        val targetPage = ChronoUnit.DAYS.between(INITIAL_PAGE_DATE, initialDate).toInt()
        if (pagerState.currentPage != targetPage) {
            pagerState.scrollToPage(targetPage)
        }
    }

    val currentOnDateChange by rememberUpdatedState(onDateChange)
    val currentInitialDate by rememberUpdatedState(initialDate)

    // Sync pager scroll with external date change callback
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .collect { page ->
                val date = INITIAL_PAGE_DATE.plusDays(page.toLong())
                if (date != currentInitialDate) {
                    currentOnDateChange(date)
                }
            }
    }

    Column(modifier = modifier) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { page ->
            val selectedPage = page
            PrayerTimesPage(method, city, selectedPage)
        }

        // "Go to Today" Button
        AnimatedVisibility(
            visible = isNotToday,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val goToTodayText = stringResource(id = R.string.route_home_name) // Placeholder
                TextButton(
                    onClick = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(todayPage)
                        }
                    }
                ) {
                    Text("Go to Today")
                }
            }
        }

        // Date Header Section
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(pagerState.currentPage - 1)
                    }
                },
                enabled = pagerState.currentPage > 0
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Day")
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Use pagerState.currentPage directly instead of scrolledPage which was removed
                val currentDate = INITIAL_PAGE_DATE.plusDays(pagerState.currentPage.toLong())
                val dateFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")
                val dateText = currentDate.format(dateFormatter)

                Text(
                    text = dateText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { showDatePicker = true }
                )

                Text(
                    text = stringResource(R.string.route_home_name), // Using string resource for subtitle/hijri if available
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                    }
                },
                enabled = pagerState.currentPage < maximumPage
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Day")
            }
        }
    }

    if (showDatePicker) {
        val currentDate = INITIAL_PAGE_DATE.plusDays(pagerState.currentPage.toLong())
        DatePickerDialog(
            initialDate = currentDate,
            onDateSelected = { date ->
                showDatePicker = false
                val page = ChronoUnit.DAYS.between(INITIAL_PAGE_DATE, date).toInt()
                coroutineScope.launch {
                    pagerState.animateScrollToPage(page)
                }
            },
            onDismiss = { showDatePicker = false }
        )
    }
}

@Composable
private fun PrayerTimesPage(
    method: PrayerTimeMethod,
    city: PrayerTimeCity,
    page: Int
) {
    val context = LocalContext.current
    val date = remember(page) { INITIAL_PAGE_DATE.plusDays(page.toLong()) }
    val times = remember(method, city, date) {
        PrayerTimeTable.forDate(context, method, city, date)
    }
    val prayerList = remember(times) { times.toList() }

    // Animate cards with staggered entrance
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(page) {
        // Optimized: Immediately set visible to true without initial delay
        visible = true
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
    ) {
        // Row 1: Fajr and Shuruk
        AnimatedRow(
            visible = visible,
            delay = 0,
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PrayerTimeCard(prayerList[0], modifier = Modifier.weight(1f).fillMaxHeight())
                PrayerTimeCard(prayerList[1], modifier = Modifier.weight(1f).fillMaxHeight())
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Row 2: Dhohr and Asr
        AnimatedRow(
            visible = visible,
            delay = 15, // Optimized delay
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PrayerTimeCard(prayerList[2], modifier = Modifier.weight(1f).fillMaxHeight())
                PrayerTimeCard(prayerList[3], modifier = Modifier.weight(1f).fillMaxHeight())
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Row 3: Maghrib and Isha
        AnimatedRow(
            visible = visible,
            delay = 30, // Optimized delay
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PrayerTimeCard(prayerList[4], modifier = Modifier.weight(1f).fillMaxHeight())
                PrayerTimeCard(prayerList[5], modifier = Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}

@Composable
private fun AnimatedRow(
    visible: Boolean,
    delay: Long,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var actuallyVisible by remember { mutableStateOf(false) }

    LaunchedEffect(visible) {
        if (visible) {
            // Optimized: Only delay if necessary
            if (delay > 0) delay(delay)
            actuallyVisible = true
        } else {
            actuallyVisible = false
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (actuallyVisible) 1f else 0.85f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "scale"
    )

    val alpha by animateFloatAsState(
        targetValue = if (actuallyVisible) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "alpha"
    )

    Box(
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            this.alpha = alpha
        }
    ) {
        content()
    }
}

@Composable
fun PrayerTimeCard(
    prayerTime: PrayerTime,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val isCurrentPrayer = remember(prayerTime) { prayerTime.isCurrentPrayer() }
    val isNextPrayer = remember(prayerTime, context) { prayerTime.isNextPrayer(context) }
    val prayerLabel = remember(prayerTime, context) { prayerTime.type.getLabel(context) }
    val timeText = remember(prayerTime) { formatTime12Hour(prayerTime) }

    // Vibrant Material 3 expressive colors
    val containerColor = when {
        isNextPrayer -> MaterialTheme.colorScheme.primary
        isCurrentPrayer -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }

    val textColor = when {
        isNextPrayer -> MaterialTheme.colorScheme.onPrimary
        isCurrentPrayer -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    val elevation = when {
        isNextPrayer -> 12.dp
        isCurrentPrayer -> 4.dp
        else -> 1.dp
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = elevation
        )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 16.dp, horizontal = 12.dp)
        ) {
            Text(
                text = prayerLabel,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = if (isNextPrayer) FontWeight.ExtraBold else FontWeight.Medium,
                letterSpacing = 0.3.sp,
                color = textColor,
                textAlign = TextAlign.Center
            )

            Text(
                text = timeText,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = if (isNextPrayer) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = textColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

/**
 * Format time in 12-hour format with AM/PM
 */
fun formatTime12Hour(prayerTime: PrayerTime): String {
    val formatter = DateTimeFormatter.ofPattern("h:mm a")
    return prayerTime.time.toLocalTime().format(formatter)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerDialog(
    initialDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val initialDateMillis = initialDate.atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialDateMillis
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val selectedDate = java.time.Instant.ofEpochMilli(millis)
                            .atZone(java.time.ZoneOffset.UTC)
                            .toLocalDate()
                        onDateSelected(selectedDate)
                    }
                }
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

@Composable
fun FadingHorizontalDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0f),
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0f)
                    )
                )
            )
    )
}
