package me.thanish.prayers.routes.compass.components

import android.hardware.SensorManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotateRad
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.thanish.prayers.R
import kotlin.math.PI
import kotlin.math.abs

private const val TAG = "QiblaCompass"

/**
 * A line in 2D space.
 */
data class Line(val p0: Offset, val p1: Offset, val len: Float)

/**
 * Size of the dashes in the compass.
 */
const val DASH_WIDTH = 4f

/**
 * Tolerance in degrees for haptic feedback trigger (±1 degree).
 */
const val QIBLA_ALIGNMENT_TOLERANCE = 1.0

/**
 * A compass that shows the direction to north and the qibla.
 * Features:
 * - Displays current heading direction
 * - Provides haptic feedback when aligned with Qibla (±0.5 degrees)
 * - More responsive rotation animation
 * - Visual feedback when aligned
 */
@Composable
fun QiblaCompass(qibla: Float, heading: Float, priority: Int) {
    val context = LocalContext.current
    val vibrator = remember { context.getSystemService(Vibrator::class.java) }
    val textMeasurer = rememberTextMeasurer()
    val linesColor = MaterialTheme.colorScheme.outlineVariant

    val priorityText = getPriorityText(priority)
    val priorityColor = getPriorityColor(priority)
    val priorityStyle =
        TextStyle(fontSize = 12.sp, textAlign = TextAlign.Center, color = priorityColor)
    val priorityLayout = remember(priorityText, priorityStyle) {
        textMeasurer.measure(priorityText, priorityStyle)
    }

    val textStyle = TextStyle(fontSize = 16.sp, textAlign = TextAlign.Center, color = linesColor)
    val textContent = stringResource(R.string.route_compass_north)
    val textLayout = remember(textContent, textStyle) {
        textMeasurer.measure(textContent, textStyle)
    }

    // Animate the heading for a smoother rotation (slightly slower for stability)
    val animatedHeading by animatedRotation(heading, durationMillis = 150)

    // Calculate current direction in degrees
    val currentDegrees = Math.toDegrees(normalizeAngle(heading).toDouble()).toFloat()
    val directionText = getDirectionText(currentDegrees)

    // Animate direction text changes
    val animatedDirectionText by animateDirectionText(directionText)

    val directionStyle = TextStyle(
        fontSize = 24.sp,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurface
    )
    val directionLayout = remember(animatedDirectionText, directionStyle) {
        textMeasurer.measure(animatedDirectionText, directionStyle)
    }

    // Calculate degrees display
    val degreesText = "${currentDegrees.toInt()}°"
    val degreesStyle = TextStyle(
        fontSize = 18.sp,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    val degreesLayout = remember(degreesText, degreesStyle) {
        textMeasurer.measure(degreesText, degreesStyle)
    }

    // Calculate Qibla direction display
    val qiblaDegrees = Math.toDegrees(normalizeAngle(qibla).toDouble()).toFloat()
    val qiblaDegreesText = "Qibla: ${qiblaDegrees.toInt()}°"
    val qiblaDegreesStyle = TextStyle(
        fontSize = 16.sp,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.primary
    )
    val qiblaDegreesLayout = remember(qiblaDegreesText, qiblaDegreesStyle) {
        textMeasurer.measure(qiblaDegreesText, qiblaDegreesStyle)
    }

    // Check if aligned with Qibla and provide haptic feedback
    val isAligned = isAlignedWithQibla(currentDegrees, qiblaDegrees)
    var wasAligned by remember { mutableStateOf(false) }

    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned) {
            // Trigger haptic feedback when entering alignment
            triggerHapticFeedback(vibrator)

            // Log alignment event
            val qiblaDegrees = Math.toDegrees(normalizeAngle(qibla).toDouble()).toFloat()
            Log.d(TAG, "🎯 ALIGNED WITH QIBLA!")
            Log.d(TAG, "Current Heading: ${currentDegrees.toInt()}°")
            Log.d(TAG, "Qibla Direction: ${qiblaDegrees.toInt()}°")
        }
        wasAligned = isAligned
    }

    // Log compass state once when qibla is first received
    var hasLoggedInitial by remember { mutableStateOf(false) }
    LaunchedEffect(qibla) {
        if (!hasLoggedInitial && qibla != 0f) {
            hasLoggedInitial = true
            val qiblaDegrees = Math.toDegrees(normalizeAngle(qibla).toDouble()).toFloat()
            Log.d(TAG, "════════════════════════════════")
            Log.d(TAG, "Qibla set in compass: ${qiblaDegrees.toInt()}° (${qibla} rad)")
            Log.d(TAG, "════════════════════════════════")
        }
    }

    // Animate arrow size and glow when aligned
    val targetStrokeWidth = if (isAligned) 8f else 3f
    val animatedStrokeWidth by animateFloatAsState(
        targetValue = targetStrokeWidth,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "arrow_stroke"
    )

    val targetArrowHeadSize = if (isAligned) 40f else 32f
    val animatedArrowHeadSize by animateFloatAsState(
        targetValue = targetArrowHeadSize,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "arrow_head_size"
    )

    val targetArrowHeadWidth = if (isAligned) 25f else 20f
    val animatedArrowHeadWidth by animateFloatAsState(
        targetValue = targetArrowHeadWidth,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "arrow_head_width"
    )

    val targetGlowAlpha = if (isAligned) 0.4f else 0f
    val animatedGlowAlpha by animateFloatAsState(
        targetValue = targetGlowAlpha,
        animationSpec = tween(durationMillis = 300),
        label = "glow_alpha"
    )

    val targetGlowSize = if (isAligned) 16f else 0f
    val animatedGlowSize by animateFloatAsState(
        targetValue = targetGlowSize,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "glow_size"
    )

    // Smooth color transition
    val qiblaColor = if (isAligned) {
        Color(0xFF00FF00) // Bright green when aligned
    } else {
        priorityColor
    }

    // Get Ka'aba background color before Canvas
    val kaabaSurfaceColor = MaterialTheme.colorScheme.surface

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(64.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(x = size.width / 2f, y = size.height / 2f)
            val radius = size.minDimension / 2f
            val offset = -(Math.PI / 2f).toFloat()

            rotateRad(radians = -animatedHeading, pivot = center) {
                val segmentSize = (radius * 2f * Math.PI / 60f - DASH_WIDTH).toFloat()
                val pathEffect = PathEffect.dashPathEffect(floatArrayOf(DASH_WIDTH, segmentSize))

                // draw segment lines
                drawCircle(
                    radius = radius,
                    color = linesColor,
                    style = Stroke(width = 16.dp.toPx(), pathEffect = pathEffect)
                )

                // draw north letter
                drawText(
                    textMeasurer = textMeasurer,
                    text = textContent,
                    style = textStyle,
                    topLeft = Offset(
                        x = center.x - textLayout.size.width / 2f,
                        y = center.y - textLayout.size.height / 2f - radius - 60f
                    )
                )
            }

            // Draw Qibla arrow (corrected rotation)
            // Arrow points right (East/90°), so subtract π/2 to align with North
            val qiblaArrowRotation = qibla - animatedHeading - (PI / 2).toFloat()
            rotateRad(radians = qiblaArrowRotation, pivot = center) {
                // draw qibla line
                val qiblaLine = Line(
                    p0 = center,
                    p1 = Offset(x = center.x + radius + 16, y = center.y),
                    len = radius
                )

                val strokeWidthPx = animatedStrokeWidth.dp.toPx()

                // Draw outer glow layers when aligned (multiple layers for smooth glow)
                if (animatedGlowAlpha > 0.01f) {
                    // Outer glow layer
                    drawLine(
                        color = qiblaColor.copy(alpha = animatedGlowAlpha * 0.2f),
                        start = qiblaLine.p0,
                        end = qiblaLine.p1,
                        cap = StrokeCap.Round,
                        strokeWidth = strokeWidthPx + animatedGlowSize.dp.toPx() + 8.dp.toPx()
                    )
                    // Middle glow layer
                    drawLine(
                        color = qiblaColor.copy(alpha = animatedGlowAlpha * 0.4f),
                        start = qiblaLine.p0,
                        end = qiblaLine.p1,
                        cap = StrokeCap.Round,
                        strokeWidth = strokeWidthPx + animatedGlowSize.dp.toPx()
                    )
                    // Inner glow layer
                    drawLine(
                        color = qiblaColor.copy(alpha = animatedGlowAlpha * 0.6f),
                        start = qiblaLine.p0,
                        end = qiblaLine.p1,
                        cap = StrokeCap.Round,
                        strokeWidth = strokeWidthPx + (animatedGlowSize / 2f).dp.toPx()
                    )
                }

                // Main arrow line with rounded cap for polish
                drawLine(
                    color = qiblaColor,
                    start = qiblaLine.p0,
                    end = qiblaLine.p1,
                    cap = StrokeCap.Round,
                    strokeWidth = strokeWidthPx
                )

                // Arrow head with glow
                if (animatedGlowAlpha > 0.01f) {
                    // Glow for arrow head - top part
                    drawLine(
                        color = qiblaColor.copy(alpha = animatedGlowAlpha * 0.5f),
                        start = qiblaLine.p1,
                        end = qiblaLine.p1.plus(Offset(-animatedArrowHeadSize, animatedArrowHeadWidth)),
                        cap = StrokeCap.Round,
                        strokeWidth = strokeWidthPx + animatedGlowSize.dp.toPx()
                    )
                    // Glow for arrow head - bottom part
                    drawLine(
                        color = qiblaColor.copy(alpha = animatedGlowAlpha * 0.5f),
                        start = qiblaLine.p1,
                        end = qiblaLine.p1.plus(Offset(-animatedArrowHeadSize, -animatedArrowHeadWidth)),
                        cap = StrokeCap.Round,
                        strokeWidth = strokeWidthPx + animatedGlowSize.dp.toPx()
                    )
                }

                // Arrow head - top part
                drawLine(
                    color = qiblaColor,
                    start = qiblaLine.p1,
                    end = qiblaLine.p1.plus(Offset(-animatedArrowHeadSize, animatedArrowHeadWidth)),
                    cap = StrokeCap.Round,
                    strokeWidth = strokeWidthPx
                )
                // Arrow head - bottom part
                drawLine(
                    color = qiblaColor,
                    start = qiblaLine.p1,
                    end = qiblaLine.p1.plus(Offset(-animatedArrowHeadSize, -animatedArrowHeadWidth)),
                    cap = StrokeCap.Round,
                    strokeWidth = strokeWidthPx
                )

                // Ka'aba symbol - elegant cube design
                val kaabaSize = 36f
                val kaabaOffset = qiblaLine.p1.plus(Offset(24f, -kaabaSize / 2f))
                val kaabaBorderWidth = 2.5f

                // Outer glow when aligned
                if (animatedGlowAlpha > 0.01f) {
                    drawRect(
                        color = qiblaColor.copy(alpha = animatedGlowAlpha * 0.3f),
                        topLeft = kaabaOffset.plus(Offset(-4f, -4f)),
                        size = Size(kaabaSize + 8f, kaabaSize + 8f),
                        style = Stroke(width = 6f)
                    )
                }

                // Main cube - filled with surface color for visibility
                drawRect(
                    color = kaabaSurfaceColor,
                    topLeft = kaabaOffset,
                    size = Size(kaabaSize, kaabaSize)
                )

                // Cube border - primary color for contrast
                drawRect(
                    color = qiblaColor,
                    topLeft = kaabaOffset,
                    size = Size(kaabaSize, kaabaSize),
                    style = Stroke(width = kaabaBorderWidth)
                )

                // Golden door stripe - elegant detail
                val doorWidth = 3f
                val doorHeight = kaabaSize * 0.6f
                val doorOffset = kaabaOffset.plus(
                    Offset(kaabaSize / 2f - doorWidth / 2f, kaabaSize * 0.2f)
                )
                drawRect(
                    color = Color(0xFFFFD700), // Gold color
                    topLeft = doorOffset,
                    size = Size(doorWidth, doorHeight)
                )

                // Decorative corner accents
                val accentLength = 8f
                val accentWidth = 2f

                // Top-left accent
                drawLine(
                    color = Color(0xFFFFD700),
                    start = kaabaOffset,
                    end = kaabaOffset.plus(Offset(accentLength, 0f)),
                    strokeWidth = accentWidth,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFFFD700),
                    start = kaabaOffset,
                    end = kaabaOffset.plus(Offset(0f, accentLength)),
                    strokeWidth = accentWidth,
                    cap = StrokeCap.Round
                )

                // Top-right accent
                drawLine(
                    color = Color(0xFFFFD700),
                    start = kaabaOffset.plus(Offset(kaabaSize, 0f)),
                    end = kaabaOffset.plus(Offset(kaabaSize - accentLength, 0f)),
                    strokeWidth = accentWidth,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFFFD700),
                    start = kaabaOffset.plus(Offset(kaabaSize, 0f)),
                    end = kaabaOffset.plus(Offset(kaabaSize, accentLength)),
                    strokeWidth = accentWidth,
                    cap = StrokeCap.Round
                )

                // Bottom-left accent
                drawLine(
                    color = Color(0xFFFFD700),
                    start = kaabaOffset.plus(Offset(0f, kaabaSize)),
                    end = kaabaOffset.plus(Offset(accentLength, kaabaSize)),
                    strokeWidth = accentWidth,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFFFD700),
                    start = kaabaOffset.plus(Offset(0f, kaabaSize)),
                    end = kaabaOffset.plus(Offset(0f, kaabaSize - accentLength)),
                    strokeWidth = accentWidth,
                    cap = StrokeCap.Round
                )

                // Bottom-right accent
                drawLine(
                    color = Color(0xFFFFD700),
                    start = kaabaOffset.plus(Offset(kaabaSize, kaabaSize)),
                    end = kaabaOffset.plus(Offset(kaabaSize - accentLength, kaabaSize)),
                    strokeWidth = accentWidth,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFFFD700),
                    start = kaabaOffset.plus(Offset(kaabaSize, kaabaSize)),
                    end = kaabaOffset.plus(Offset(kaabaSize, kaabaSize - accentLength)),
                    strokeWidth = accentWidth,
                    cap = StrokeCap.Round
                )
            }

            // Draw current direction text at the top
            drawText(
                textMeasurer = textMeasurer,
                text = directionText,
                style = directionStyle,
                topLeft = Offset(
                    x = center.x - directionLayout.size.width / 2f,
                    y = 40f
                )
            )

            // Draw degrees below direction
            drawText(
                textMeasurer = textMeasurer,
                text = degreesText,
                style = degreesStyle,
                topLeft = Offset(
                    x = center.x - degreesLayout.size.width / 2f,
                    y = 40f + directionLayout.size.height + 8f
                )
            )

            // Draw Qibla direction degrees below compass
            val qiblaDegreeY = (center.y - qiblaDegreesLayout.size.height / 2f + radius + 120f)
                .coerceIn(0f, size.height - qiblaDegreesLayout.size.height)
            drawText(
                textMeasurer = textMeasurer,
                text = qiblaDegreesText,
                style = qiblaDegreesStyle,
                topLeft = Offset(
                    x = center.x - qiblaDegreesLayout.size.width / 2f,
                    y = qiblaDegreeY
                )
            )

            // Draw precision text at the bottom
            val priorityY = (center.y - priorityLayout.size.height / 2f + radius + 160f)
                .coerceIn(0f, size.height - priorityLayout.size.height)
            drawText(
                textMeasurer = textMeasurer,
                text = priorityText,
                style = priorityStyle,
                topLeft = Offset(
                    x = center.x - priorityLayout.size.width / 2f,
                    y = priorityY
                )
            )
        }
    }
}

/**
 * Checks if the current heading is aligned with Qibla within tolerance.
 */
fun isAlignedWithQibla(currentDegrees: Float, qiblaDegrees: Float): Boolean {
    val diff = shortestAngleDifference(currentDegrees, qiblaDegrees)
    return abs(diff) <= QIBLA_ALIGNMENT_TOLERANCE
}

/**
 * Calculates the shortest angle difference between two angles in degrees.
 * Handles wrap-around at 0/360 degrees.
 */
fun shortestAngleDifference(angle1: Float, angle2: Float): Float {
    var diff = angle2 - angle1
    while (diff > 180f) diff -= 360f
    while (diff < -180f) diff += 360f
    return diff
}

/**
 * Gets the compass direction text (N, NE, E, SE, S, SW, W, NW) based on degrees.
 */
fun getDirectionText(degrees: Float): String {
    val normalizedDegrees = (degrees + 360f) % 360f

    return when {
        normalizedDegrees >= 337.5f || normalizedDegrees < 22.5f -> "N"
        normalizedDegrees >= 22.5f && normalizedDegrees < 67.5f -> "NE"
        normalizedDegrees >= 67.5f && normalizedDegrees < 112.5f -> "E"
        normalizedDegrees >= 112.5f && normalizedDegrees < 157.5f -> "SE"
        normalizedDegrees >= 157.5f && normalizedDegrees < 202.5f -> "S"
        normalizedDegrees >= 202.5f && normalizedDegrees < 247.5f -> "SW"
        normalizedDegrees >= 247.5f && normalizedDegrees < 292.5f -> "W"
        normalizedDegrees >= 292.5f && normalizedDegrees < 337.5f -> "NW"
        else -> "N"
    }
}

/**
 * Triggers haptic feedback.
 */
fun triggerHapticFeedback(vibrator: Vibrator?) {
    if (vibrator?.hasVibrator() == true) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Use VibrationEffect for API 26+
            vibrator.vibrate(
                VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else {
            // Fallback for older API levels
            @Suppress("DEPRECATION")
            vibrator.vibrate(50)
        }
    }
}

/**
 * Returns text for the accuracy of data returned by sensors.
 */
@Composable
fun getPriorityText(priority: Int): String {
    return when (priority) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> {
            stringResource(R.string.route_compass_priority_high)
        }

        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> {
            stringResource(R.string.route_compass_priority_medium)
        }

        SensorManager.SENSOR_STATUS_ACCURACY_LOW -> {
            stringResource(R.string.route_compass_priority_low)
        }

        SensorManager.SENSOR_STATUS_UNRELIABLE -> {
            stringResource(R.string.route_compass_priority_unreliable)
        }

        else -> {
            stringResource(R.string.route_compass_priority_error)
        }
    }
}

/**
 * Returns color for the accuracy of data returned by sensors.
 */
@Composable
fun getPriorityColor(priority: Int): Color {
    return when (priority) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> {
            MaterialTheme.colorScheme.primary
        }

        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> {
            MaterialTheme.colorScheme.primary
        }

        SensorManager.SENSOR_STATUS_ACCURACY_LOW -> {
            MaterialTheme.colorScheme.outlineVariant
        }

        SensorManager.SENSOR_STATUS_UNRELIABLE -> {
            MaterialTheme.colorScheme.outlineVariant
        }

        else -> {
            MaterialTheme.colorScheme.error
        }
    }
}

/**
 * Animates the rotation of an angle handling wrap around.
 * Made more responsive with shorter duration.
 */
@Composable
fun animatedRotation(newValue: Float, durationMillis: Int = 150): State<Float> {
    // Normalize the input angle to [0, 2π]
    val normalized = normalizeAngle(newValue)

    // Track the previous normalized value
    var previous by remember { mutableFloatStateOf(normalized) }

    // Calculate the shortest path to the new angle
    val diff = normalized - previous
    val shortestDiff = when {
        diff > PI -> diff - (2 * PI).toFloat()
        diff < -PI -> diff + (2 * PI).toFloat()
        else -> diff
    }

    // Target is previous + shortest difference
    val target = previous + shortestDiff

    // Animate to the target
    val animatedValue = animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = durationMillis),
        label = "animated_rotation",
        finishedListener = {
            // Update previous to the normalized new value when animation completes
            previous = normalized
        }
    )

    return animatedValue
}

/**
 * Animates direction text changes with a crossfade effect.
 */
@Composable
fun animateDirectionText(newText: String): State<String> {
    var currentText by remember { mutableStateOf(newText) }
    var displayText by remember { mutableStateOf(newText) }

    LaunchedEffect(newText) {
        if (newText != currentText) {
            // Small delay for smooth transition
            kotlinx.coroutines.delay(100)
            displayText = newText
            currentText = newText
        }
    }

    return remember { mutableStateOf(displayText) }
}
