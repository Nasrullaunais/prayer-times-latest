package me.thanish.prayers.routes.home.components

import androidx.compose.foundation.background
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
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
val MAXIMUM_PAGE_DATE: LocalDate = LocalDate.of(2025, 12, 31)

@Composable
fun MainRouteContent(
    method: PrayerTimeMethod,
    city: PrayerTimeCity,
    initialDate: LocalDate,
    onDateChange: (LocalDate) -> Unit = {}
) {
    val initialPage = ChronoUnit.DAYS.between(INITIAL_PAGE_DATE, initialDate).toInt()
    val maximumPage = ChronoUnit.DAYS.between(INITIAL_PAGE_DATE, MAXIMUM_PAGE_DATE).toInt()
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { maximumPage })
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(pagerState.currentPage) {
        val scrolledPage = INITIAL_PAGE_DATE.plusDays(pagerState.currentPage.toLong())
        onDateChange(scrolledPage)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        HorizontalPager(state = pagerState) { page ->
            val date = INITIAL_PAGE_DATE.plusDays(page.toLong())
            val times = PrayerTimeTable.forDate(LocalContext.current, method, city, date)
            val prayerList = times.toList()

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

        // Navigation arrows at the bottom
        Spacer(modifier = Modifier.height(24.dp))
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.padding(bottom = 16.dp)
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
                    modifier = Modifier.padding(horizontal = 8.dp)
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
    }
}

@Composable
fun PrayerTimeCard(
    prayerTime: PrayerTime,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isCurrentPrayer = prayerTime.isCurrentPrayer()
    val isNextPrayer = prayerTime.isNextPrayer(context)

    val cardColors = when {
        isCurrentPrayer -> CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
            contentColor = MaterialTheme.colorScheme.onSurface
        )
        isNextPrayer -> CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f),
            contentColor = MaterialTheme.colorScheme.onSurface
        )
        else -> CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    val textColor = when {
        isCurrentPrayer -> MaterialTheme.colorScheme.primary
        isNextPrayer -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = cardColors,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isCurrentPrayer || isNextPrayer) 4.dp else 1.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 32.dp, horizontal = 12.dp)
        ) {
            Text(
                text = prayerTime.type.getLabel(context),
                style = TextStyle(
                    fontSize = 14.sp,
                    fontWeight = if (isCurrentPrayer || isNextPrayer) FontWeight.SemiBold else FontWeight.Medium,
                    letterSpacing = 0.5.sp,
                    color = textColor.copy(alpha = 0.9f)
                ),
                textAlign = TextAlign.Center
            )

            Text(
                text = formatTime12Hour(prayerTime),
                style = TextStyle(
                    fontSize = 26.sp,
                    fontWeight = if (isCurrentPrayer) FontWeight.Bold else FontWeight.SemiBold,
                    letterSpacing = 0.sp,
                    color = textColor
                ),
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
