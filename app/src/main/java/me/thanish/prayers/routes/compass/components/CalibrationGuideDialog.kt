package me.thanish.prayers.routes.compass.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import me.thanish.prayers.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CalibrationGuideDialog(
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header with close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Calibrate Compass",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Animated illustration
                AnimatedFigure8Illustration(
                    modifier = Modifier
                        .size(200.dp)
                        .padding(16.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Instructions
                Text(
                    text = "Move your phone in a figure-8 pattern",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Hold your phone and move it smoothly in a figure-8 motion (infinity symbol ∞) to calibrate the magnetic sensor.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Tips
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Tips:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CalibrationTip("Move away from metal objects and electronics")
                        Spacer(modifier = Modifier.height(4.dp))
                        CalibrationTip("Complete 3-4 figure-8 motions")
                        Spacer(modifier = Modifier.height(4.dp))
                        CalibrationTip("Move smoothly, not too fast")
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Got it button
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Got it",
                        modifier = Modifier.padding(vertical = 4.dp),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun CalibrationTip(text: String) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "•",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

@Composable
private fun AnimatedFigure8Illustration(modifier: Modifier = Modifier) {
    // Infinite animation for the moving dot
    val infiniteTransition = rememberInfiniteTransition(label = "figure8")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "progress"
    )

    // Phone rotation animation
    val phoneRotation by infiniteTransition.animateFloat(
        initialValue = -15f,
        targetValue = 15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rotation"
    )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerX = size.width / 2
            val centerY = size.height / 2
            val radiusX = size.width * 0.35f
            val radiusY = size.height * 0.2f

            // Draw figure-8 path (lemniscate of Bernoulli)
            val path = Path()
            var firstPoint = true
            for (i in 0..360 step 2) {
                val t = i * PI / 180.0
                val scale = 1.0 / (1.0 + sin(t) * sin(t))
                val x = centerX + (radiusX * scale * cos(t)).toFloat()
                val y = centerY + (radiusY * scale * sin(t) * cos(t)).toFloat()

                if (firstPoint) {
                    path.moveTo(x, y)
                    firstPoint = false
                } else {
                    path.lineTo(x, y)
                }
            }
            path.close()

            // Draw the figure-8 trail
            drawPath(
                path = path,
                color = Color(0xFF6750A4).copy(alpha = 0.3f),
                style = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            )

            // Calculate current position on figure-8
            val t = progress * 2 * PI
            val scale = 1.0 / (1.0 + sin(t) * sin(t))
            val dotX = centerX + (radiusX * scale * cos(t)).toFloat()
            val dotY = centerY + (radiusY * scale * sin(t) * cos(t)).toFloat()

            // Draw moving dot with glow effect
            drawCircle(
                color = Color(0xFF6750A4).copy(alpha = 0.3f),
                radius = 14.dp.toPx(),
                center = Offset(dotX, dotY)
            )
            drawCircle(
                color = Color(0xFF6750A4),
                radius = 8.dp.toPx(),
                center = Offset(dotX, dotY)
            )

            // Draw simplified phone representation at the dot position
            rotate(degrees = phoneRotation, pivot = Offset(dotX, dotY)) {
                // Phone body
                drawRoundRect(
                    color = Color(0xFF424242),
                    topLeft = Offset(dotX - 10.dp.toPx(), dotY - 16.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(20.dp.toPx(), 32.dp.toPx()),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx())
                )
                // Phone screen
                drawRoundRect(
                    color = Color(0xFF90CAF9),
                    topLeft = Offset(dotX - 8.dp.toPx(), dotY - 14.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(16.dp.toPx(), 24.dp.toPx()),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx())
                )
            }
        }
    }
}
