package me.thanish.prayers.routes.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    onDateChange: (LocalDate) -> Unit = {}
) {
    val context = LocalContext.current
    val initialPage = ChronoUnit.DAYS.between(INITIAL_PAGE_DATE, initialDate).toInt()
    val maximumPage = ChronoUnit.DAYS.between(INITIAL_PAGE_DATE, MAXIMUM_PAGE_DATE).toInt()
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { maximumPage }
    )
    val coroutineScope = rememberCoroutineScope()
    val todayPage = ChronoUnit.DAYS.between(INITIAL_PAGE_DATE, LocalDate.now()).toInt()
    val isNotToday = pagerState.currentPage != todayPage
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage) {
        val scrolledPage = INITIAL_PAGE_DATE.plusDays(pagerState.currentPage.toLong())
        onDateChange(scrolledPage)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        // Method display
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer,
            tonalElevation = 1.dp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = stringResource(R.string.route_home_method_label, method.getLabel(context)),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // HorizontalPager with optimized performance
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 0,  // Only compose current page for maximum performance
            key = { it }  // Use page index as key for better recycling
        ) { page ->
            PrayerTimesPage(method, city, page)
        }

        // Navigation and controls at the bottom
        Spacer(modifier = Modifier.height(16.dp))

        // Navigation pill - always in consistent position
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 2.dp
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                IconButton(
                    onClick = {
                        coroutineScope.launch {
                            if (pagerState.currentPage > 0) {
                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                            }
                        }
                    },
                    enabled = pagerState.currentPage > 0
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous day",
                        tint = if (pagerState.currentPage > 0)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    )
                }

                Text(
                    text = "Swipe to change day",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .clickable { showDatePicker = true }
                )

                IconButton(
                    onClick = {
                        coroutineScope.launch {
                            if (pagerState.currentPage < maximumPage - 1) {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    },
                    enabled = pagerState.currentPage < maximumPage - 1
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next day",
                        tint = if (pagerState.currentPage < maximumPage - 1)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    )
                }
            }
        }

        // Go to Today button area with fixed height - appears below navigation pill
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isNotToday) 64.dp else 0.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isNotToday) {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(todayPage)
                        }
                    },
                    modifier = Modifier.padding(top = 12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.DateRange,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(text = stringResource(R.string.route_home_go_to_today))
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    // Date picker dialog
    if (showDatePicker) {
        DatePickerDialog(
            initialDate = INITIAL_PAGE_DATE.plusDays(pagerState.currentPage.toLong()),
            onDateSelected = { selectedDate ->
                val selectedPage = ChronoUnit.DAYS.between(INITIAL_PAGE_DATE, selectedDate).toInt()
                coroutineScope.launch {
                    pagerState.animateScrollToPage(selectedPage.coerceIn(0, maximumPage - 1))
                }
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }
}

/**
 * Extracted composable for each page to improve performance and reduce recomposition
 */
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

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        // Row 1: Fajr and Shuruk
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            PrayerTimeCard(prayerList[0], modifier = Modifier.weight(1f))
            PrayerTimeCard(prayerList[1], modifier = Modifier.weight(1f))
        }

        // Row 2: Dhohr and Asr
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            PrayerTimeCard(prayerList[2], modifier = Modifier.weight(1f))
            PrayerTimeCard(prayerList[3], modifier = Modifier.weight(1f))
        }

        // Row 3: Maghrib and Isha
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            PrayerTimeCard(prayerList[4], modifier = Modifier.weight(1f))
            PrayerTimeCard(prayerList[5], modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun PrayerTimeCard(
    prayerTime: PrayerTime,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Remember these calculations to avoid recomputing on every recomposition
    val isCurrentPrayer = remember(prayerTime) { prayerTime.isCurrentPrayer() }
    val isNextPrayer = remember(prayerTime, context) { prayerTime.isNextPrayer(context) }
    val prayerLabel = remember(prayerTime, context) { prayerTime.type.getLabel(context) }
    val timeText = remember(prayerTime) { formatTime12Hour(prayerTime) }

    // Material 3 expressive colors - vibrant and clear
    val containerColor = when {
        isNextPrayer -> MaterialTheme.colorScheme.primaryContainer
        isCurrentPrayer -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }

    val textColor = when {
        isNextPrayer -> MaterialTheme.colorScheme.onPrimaryContainer
        isCurrentPrayer -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    val elevation = when {
        isNextPrayer -> 6.dp
        isCurrentPrayer -> 2.dp
        else -> 0.dp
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
                .fillMaxWidth()
                .padding(vertical = 32.dp, horizontal = 16.dp)
        ) {
            Text(
                text = prayerLabel,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = if (isNextPrayer) FontWeight.Bold else FontWeight.Medium,
                letterSpacing = 0.5.sp,
                color = textColor.copy(alpha = 0.9f),
                textAlign = TextAlign.Center
            )

            Text(
                text = timeText,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = if (isNextPrayer) FontWeight.Bold else FontWeight.SemiBold,
                color = textColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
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

/**
 * Date picker dialog for selecting a specific date
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerDialog(
    initialDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    // Convert LocalDate to epoch milliseconds for DatePicker
    val initialDateMillis = initialDate.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()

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
                            .atZone(java.time.ZoneId.systemDefault())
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
fun FadingHorizontalDivider() {
    Box(
        modifier = Modifier
            .width(320.dp)
            .height(1.dp)
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0f),
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0f)
                    )
                )
            )
    )
}
