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
import androidx.compose.runtime.setValue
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
    onDateChange: (LocalDate) -> Unit = {},
    modifier: Modifier = Modifier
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
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier.fillMaxWidth()
    ) {
        // Method display - just the method name, clickable to show toast
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer,
            tonalElevation = 3.dp,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clickable {
                    Toast
                        .makeText(
                            context,
                            "Method can be changed in Settings",
                            Toast.LENGTH_SHORT
                        )
                        .show()
                }
        ) {
            Text(
                text = method.getLabel(context),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // HorizontalPager with optimized performance - fills remaining space
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 0,
                key = { it }
            ) { page ->
                PrayerTimesPage(method, city, page)
            }
        }

        // Navigation and controls at the bottom
        Spacer(modifier = Modifier.height(8.dp))

        // Navigation pill with current date display
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            tonalElevation = 3.dp,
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
                            MaterialTheme.colorScheme.onSecondaryContainer
                        else
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    )
                }

                // Display current date in format "Jan 25 2026"
                val currentDate = remember(pagerState.currentPage) {
                    INITIAL_PAGE_DATE.plusDays(pagerState.currentPage.toLong())
                }
                val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM d yyyy") }
                val dateText = remember(currentDate) { currentDate.format(dateFormatter) }

                Text(
                    text = dateText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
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
                            MaterialTheme.colorScheme.onSecondaryContainer
                        else
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    )
                }
            }
        }

        // Go to Today button area with fixed height - always reserve space
        val goToTodayText = stringResource(R.string.route_home_go_to_today)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = isNotToday,
                enter = fadeIn(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                ) + expandVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                ) + scaleIn(
                    initialScale = 0.8f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                ),
                exit = fadeOut(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ) + shrinkVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ) + scaleOut(
                    targetScale = 0.8f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            ) {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(todayPage)
                        }
                    },
                    modifier = Modifier.padding(top = 8.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.DateRange,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = goToTodayText,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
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

    // Animate cards with staggered entrance
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(page) {
        visible = false
        delay(50)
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
            delay = 50,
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
            delay = 100,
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
            delay(delay)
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
