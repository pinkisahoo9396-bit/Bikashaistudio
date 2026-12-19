package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.SensorMotionData
import com.example.sensors.SensorMotionKeyframe
import com.example.sensors.SensorMotionMode
import com.example.ui.theme.AdyaElectricRed
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Director's 6-DoF Cinema Viewfinder & Artificial Horizon Monitor.
 * Renders real-time pitch/roll/yaw framing shifts, anamorphic crop guides,
 * rule-of-thirds reticles, and recording tally using DrawScope size dynamically.
 */
@Composable
fun SensorMotionViewfinderMonitor(
    telemetry: SensorMotionData,
    mode: SensorMotionMode,
    isRecording: Boolean,
    isSimPlaying: Boolean,
    recordingDurationMs: Long,
    targetFps: Int,
    sceneNumber: Int,
    modifier: Modifier = Modifier
) {
    val accentColor = when {
        isRecording -> AdyaElectricRed
        mode == SensorMotionMode.HANDHELD_SIMULATION -> CinemaGold
        telemetry.isStabilized -> NeonEmerald
        else -> CyberCyan
    }

    Surface(
        color = ObsidianBlack,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .height(176.dp)
            .testTag("sensor_motion_viewfinder")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w * 0.5f
                val cy = h * 0.5f

                // Ambient cinema monitor vignette gradient
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF171D2A), ObsidianBlack),
                        center = Offset(cx, cy),
                        radius = maxOf(w, h) * 0.7f
                    )
                )

                // Rule of thirds cinema grid
                val gridColor = Color.White.copy(alpha = 0.08f)
                drawLine(gridColor, Offset(w / 3f, 0f), Offset(w / 3f, h), strokeWidth = 1f)
                drawLine(gridColor, Offset(2f * w / 3f, 0f), Offset(2f * w / 3f, h), strokeWidth = 1f)
                drawLine(gridColor, Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = 1f)
                drawLine(gridColor, Offset(0f, 2f * h / 3f), Offset(w, 2f * h / 3f), strokeWidth = 1f)

                // Shifting virtual camera viewport driven by pitch/yaw/roll
                val shiftX = (telemetry.yaw / 60f).coerceIn(-1f, 1f) * (w * 0.14f)
                val shiftY = (-telemetry.pitch / 60f).coerceIn(-1f, 1f) * (h * 0.16f)
                val frameCenter = Offset(cx + shiftX, cy + shiftY)
                val frameW = w * 0.66f
                val frameH = h * 0.54f

                rotate(degrees = telemetry.roll.coerceIn(-35f, 35f), pivot = frameCenter) {
                    // Anamorphic 2.39:1 live framing box
                    drawRoundRect(
                        color = accentColor.copy(alpha = 0.10f),
                        topLeft = Offset(frameCenter.x - frameW / 2f, frameCenter.y - frameH / 2f),
                        size = Size(frameW, frameH),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    drawRoundRect(
                        color = accentColor.copy(alpha = 0.85f),
                        topLeft = Offset(frameCenter.x - frameW / 2f, frameCenter.y - frameH / 2f),
                        size = Size(frameW, frameH),
                        cornerRadius = CornerRadius(6f, 6f),
                        style = Stroke(width = 2.2f)
                    )

                    // Artificial horizon line inside the frame
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    drawLine(
                        color = CyberCyan.copy(alpha = 0.7f),
                        start = Offset(frameCenter.x - frameW * 0.42f, frameCenter.y),
                        end = Offset(frameCenter.x + frameW * 0.42f, frameCenter.y),
                        strokeWidth = 1.6f,
                        pathEffect = dashEffect
                    )

                    // Center optical crosshair
                    drawCircle(
                        color = CinemaGold,
                        radius = 5f,
                        center = frameCenter,
                        style = Stroke(width = 2f)
                    )
                    drawLine(
                        color = CinemaGold,
                        start = Offset(frameCenter.x - 14f, frameCenter.y),
                        end = Offset(frameCenter.x - 7f, frameCenter.y),
                        strokeWidth = 2f
                    )
                    drawLine(
                        color = CinemaGold,
                        start = Offset(frameCenter.x + 7f, frameCenter.y),
                        end = Offset(frameCenter.x + 14f, frameCenter.y),
                        strokeWidth = 2f
                    )
                }

                // Fixed monitor corner brackets
                val pad = 12f
                val arm = 14f
                val bracketColor = Color.White.copy(alpha = 0.4f)
                // Top-left
                drawLine(bracketColor, Offset(pad, pad), Offset(pad + arm, pad), 2f)
                drawLine(bracketColor, Offset(pad, pad), Offset(pad, pad + arm), 2f)
                // Top-right
                drawLine(bracketColor, Offset(w - pad - arm, pad), Offset(w - pad, pad), 2f)
                drawLine(bracketColor, Offset(w - pad, pad), Offset(w - pad, pad + arm), 2f)
                // Bottom-left
                drawLine(bracketColor, Offset(pad, h - pad), Offset(pad + arm, h - pad), 2f)
                drawLine(bracketColor, Offset(pad, h - pad - arm), Offset(pad, h - pad), 2f)
                // Bottom-right
                drawLine(bracketColor, Offset(w - pad - arm, h - pad), Offset(w - pad, h - pad), 2f)
                drawLine(bracketColor, Offset(w - pad, h - pad - arm), Offset(w - pad, h - pad), 2f)
            }

            // Top HUD Overlay
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = accentColor.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                        val statusText = when {
                            isRecording -> "REC ${"%.1f".format(recordingDurationMs / 1000f)}s"
                            mode == SensorMotionMode.HANDHELD_SIMULATION ->
                                if (isSimPlaying) "SIMULATION LIVE" else "SIMULATION PAUSED"
                            else -> "LIVE SENSOR"
                        }
                        Text(
                            text = statusText,
                            color = accentColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Text(
                    text = "SC#$sceneNumber • ${targetFps}FPS • 2.39:1",
                    color = TextSecondary,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            // Bottom HUD Readout Overlay
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .align(Alignment.BottomCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "P ${"%+.1f".format(telemetry.pitch)}°  R ${"%+.1f".format(telemetry.roll)}°  Y ${"%+.1f".format(telemetry.yaw)}°",
                    color = CyberCyan,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = telemetry.activeMotionMode,
                    color = TextPrimary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Multi-axis keyframe oscilloscope plotting recorded Pitch (Cinema Gold) and Roll (Cyber Cyan) curves.
 */
@Composable
fun SensorMotionCurveGraph(
    keyframes: List<SensorMotionKeyframe>,
    durationMs: Long,
    modifier: Modifier = Modifier
) {
    Surface(
        color = StudioBackground,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, CharcoalBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("sensor_motion_curve_graph")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MOTION KEYFRAME CURVE (${keyframes.size} FRAMES • ${"%.1f".format(durationMs / 1000f)}s)",
                    color = CinemaGold,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("— PITCH", color = CinemaGold, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    Text("— ROLL", color = CyberCyan, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    Text("— YAW", color = NeonEmerald, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (keyframes.size < 2) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Record hardware camera movement or capture a handheld simulation pass to visualize 3-axis curves.",
                        color = TextMuted,
                        fontSize = 10.sp
                    )
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val midY = h / 2f

                    // Zero reference line
                    drawLine(
                        color = Color.White.copy(alpha = 0.14f),
                        start = Offset(0f, midY),
                        end = Offset(w, midY),
                        strokeWidth = 1f
                    )

                    fun drawCurve(color: Color, maxRange: Float, selector: (SensorMotionKeyframe) -> Float) {
                        val path = Path()
                        keyframes.forEachIndexed { idx, frame ->
                            val x = (idx.toFloat() / (keyframes.lastIndex).coerceAtLeast(1)) * w
                            val norm = (selector(frame) / maxRange).coerceIn(-1f, 1f)
                            val y = midY - norm * (h * 0.42f)
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(
                            path = path,
                            color = color,
                            style = Stroke(width = 2.4f, cap = StrokeCap.Round)
                        )
                    }

                    drawCurve(NeonEmerald.copy(alpha = 0.7f), 60f) { it.yawDeg }
                    drawCurve(CyberCyan, 45f) { it.rollDeg }
                    drawCurve(CinemaGold, 45f) { it.pitchDeg }
                }
            }
        }
    }
}
