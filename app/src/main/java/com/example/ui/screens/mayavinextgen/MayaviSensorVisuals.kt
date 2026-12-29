package com.example.ui.screens.mayavinextgen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mayavinextgen.LiveSensorTelemetry
import com.example.mayavinextgen.SensorSuiteCapabilities
import kotlin.math.cos
import kotlin.math.sin

/**
 * Responsive Canvas oscilloscope rendering live linear acceleration delta (m/s²)
 * alongside the armed Anti-Theft threshold line.
 */
@Composable
fun MotionWaveformCanvas(
    samples: List<Float>,
    thresholdMs2: Float,
    isArmed: Boolean,
    isAlertActive: Boolean,
    modifier: Modifier = Modifier
) {
    val lineColor = when {
        isAlertActive -> MaterialTheme.colorScheme.error
        isArmed -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val bgColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val thresholdColor = MaterialTheme.colorScheme.error.copy(alpha = if (isArmed) 0.85f else 0.35f)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, lineColor.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .testTag("mayavi_motion_waveform")
            .semantics { contentDescription = "Live motion acceleration waveform graph" }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            val w = size.width
            val h = size.height
            val maxScale = maxOf(10f, thresholdMs2 * 1.6f)

            // Horizontal radar grid
            for (step in 0..3) {
                val y = h * (step / 3f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f
                )
            }

            // Threshold dashed line
            val thresholdY = (h - (thresholdMs2 / maxScale).coerceIn(0f, 1f) * h)
            drawLine(
                color = thresholdColor,
                start = Offset(0f, thresholdY),
                end = Offset(w, thresholdY),
                strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
            )

            if (samples.size < 2) {
                val baselineY = h - 4f
                drawLine(
                    color = lineColor.copy(alpha = 0.55f),
                    start = Offset(0f, baselineY),
                    end = Offset(w, baselineY),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
                return@Canvas
            }

            val path = Path()
            val fillPath = Path()
            val dx = w / (samples.size - 1).coerceAtLeast(1)
            samples.forEachIndexed { idx, value ->
                val x = idx * dx
                val y = h - (value / maxScale).coerceIn(0f, 1f) * h
                if (idx == 0) {
                    path.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    path.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(w, h)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.32f), lineColor.copy(alpha = 0.02f))
                )
            )
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Dual compact futuristic radar showing real-time device tilt horizon and compass heading.
 */
@Composable
fun TiltHorizonAndCompassRow(
    telemetry: LiveSensorTelemetry,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.tertiary
    val ringColor = MaterialTheme.colorScheme.outlineVariant
    val bg = MaterialTheme.colorScheme.surfaceContainerLowest

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Tilt horizon radar
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = bg,
            border = BorderStroke(1.dp, ringColor),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.size(48.dp)) {
                    Canvas(
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = "Device tilt horizon indicator" }
                    ) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = size.minDimension / 2f - 2f
                        drawCircle(color = ringColor, radius = radius, style = Stroke(2f))
                        val pitchOffsetY = (telemetry.pitchDeg.coerceIn(-45f, 45f) / 45f) * (radius * 0.55f)
                        rotate(degrees = telemetry.rollDeg.coerceIn(-60f, 60f), pivot = center) {
                            drawLine(
                                color = accent,
                                start = Offset(center.x - radius * 0.78f, center.y + pitchOffsetY),
                                end = Offset(center.x + radius * 0.78f, center.y + pitchOffsetY),
                                strokeWidth = 3.5f,
                                cap = StrokeCap.Round
                            )
                        }
                        drawCircle(color = secondary, radius = 3.5f, center = center)
                    }
                }
                Column {
                    Text("Tilt / कोण", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "P ${"%.0f".format(telemetry.pitchDeg)}° • R ${"%.0f".format(telemetry.rollDeg)}°",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Rot ${telemetry.displayRotationDegrees}°",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Compass needle radar
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = bg,
            border = BorderStroke(1.dp, ringColor),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.size(48.dp)) {
                    Canvas(
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = "Device compass heading indicator" }
                    ) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = size.minDimension / 2f - 2f
                        drawCircle(color = ringColor, radius = radius, style = Stroke(2f))
                        val heading = telemetry.compassHeadingDeg ?: 0f
                        val rad = Math.toRadians((heading - 90f).toDouble())
                        val tip = Offset(
                            center.x + (cos(rad) * radius * 0.75f).toFloat(),
                            center.y + (sin(rad) * radius * 0.75f).toFloat()
                        )
                        drawLine(
                            color = if (telemetry.compassHeadingDeg != null) secondary else ringColor,
                            start = center,
                            end = tip,
                            strokeWidth = 3.5f,
                            cap = StrokeCap.Round
                        )
                        drawCircle(color = accent, radius = 3.5f, center = center)
                    }
                }
                Column {
                    Text("Compass / दिशा", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        telemetry.compassHeadingDeg?.let { "${it.toInt()}°" } ?: "N/A",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        telemetry.ambientLux?.let { "${it.toInt()} lux" } ?: "Light N/A",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SensorCapabilityBadgeRow(
    capabilities: SensorSuiteCapabilities,
    modifier: Modifier = Modifier
) {
    val entries = listOf(
        "Accel" to capabilities.hasAccelerometer,
        "Gyro" to capabilities.hasGyroscope,
        "RotVec" to capabilities.hasRotationVector,
        "Mag" to capabilities.hasMagnetometer,
        "Light" to capabilities.hasLightSensor,
        "Prox" to capabilities.hasProximitySensor,
        "Gravity" to capabilities.hasGravitySensor
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        entries.forEach { (label, present) ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (present) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                }
            ) {
                Text(
                    text = if (present) "$label ✓" else "$label N/A",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (present) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun MayaviGlassKpiTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
