package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.editor.CinematicLutLibrary
import com.example.editor.CustomTransitionStyle
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Resolves a rich studio preview color palette for a timeline clip's active LUT or filter name so
 * outgoing and incoming clips remain visually distinct during live transition previews.
 */
fun filterPaletteForClip(filterName: String?, fallbackIndex: Int = 0): List<Color> {
    if (!filterName.isNullOrBlank()) {
        val lut = CinematicLutLibrary.byIdOrFilterName(filterName)
        if (lut.id != CinematicLutLibrary.ID_REC709_NATURAL ||
            filterName.contains("709", ignoreCase = true) ||
            filterName.contains("Natural", ignoreCase = true)
        ) {
            return listOf(Color(lut.highlightHex), Color(lut.midtoneHex), Color(lut.shadowHex))
        }
    }
    return if (fallbackIndex % 2 == 0) {
        listOf(Color(0xFF2563EB), Color(0xFF1E293B), Color(0xFF090D16))
    } else {
        listOf(Color(0xFFD97706), Color(0xFF4C1D95), Color(0xFF0D0A1A))
    }
}

/**
 * Real-time GPU-accelerated Compose Canvas renderer that blends Scene A (outgoing)
 * into Scene B (incoming) using any of the 14 custom cinematic transition styles.
 */
@Composable
fun CinematicTransitionPreviewCanvas(
    style: CustomTransitionStyle,
    progress: Float,
    outgoingColors: List<Color>,
    incomingColors: List<Color>,
    sensorTilt: Float = 0f,
    modifier: Modifier = Modifier
) {
    val p = progress.coerceIn(0f, 1f)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        when (style) {
            CustomTransitionStyle.HARD_CUT -> {
                if (p < 0.5f) {
                    drawSceneBackdrop(outgoingColors, alpha = 1f, tilt = sensorTilt, accentSign = 1f)
                } else {
                    drawSceneBackdrop(incomingColors, alpha = 1f, tilt = sensorTilt, accentSign = -1f)
                }
            }

            CustomTransitionStyle.CROSS_DISSOLVE -> {
                drawSceneBackdrop(outgoingColors, alpha = 1f - p, tilt = sensorTilt, accentSign = 1f)
                drawSceneBackdrop(incomingColors, alpha = p, tilt = sensorTilt, accentSign = -1f)
            }

            CustomTransitionStyle.DIP_TO_BLACK -> {
                drawRect(Color.Black)
                if (p < 0.5f) {
                    val outAlpha = (1f - p * 2f).coerceIn(0f, 1f)
                    drawSceneBackdrop(outgoingColors, alpha = outAlpha, tilt = sensorTilt, accentSign = 1f)
                } else {
                    val inAlpha = ((p - 0.5f) * 2f).coerceIn(0f, 1f)
                    drawSceneBackdrop(incomingColors, alpha = inAlpha, tilt = sensorTilt, accentSign = -1f)
                }
            }

            CustomTransitionStyle.DIP_TO_WHITE -> {
                if (p < 0.5f) {
                    drawSceneBackdrop(outgoingColors, alpha = 1f, tilt = sensorTilt, accentSign = 1f)
                    val whiteAlpha = (p * 2f).coerceIn(0f, 1f)
                    drawRect(Color.White.copy(alpha = whiteAlpha))
                } else {
                    drawSceneBackdrop(incomingColors, alpha = 1f, tilt = sensorTilt, accentSign = -1f)
                    val whiteAlpha = (1f - (p - 0.5f) * 2f).coerceIn(0f, 1f)
                    drawRect(Color.White.copy(alpha = whiteAlpha))
                }
            }

            CustomTransitionStyle.ANAMORPHIC_FLARE -> {
                val blend = ((p - 0.2f) / 0.6f).coerceIn(0f, 1f)
                drawSceneBackdrop(outgoingColors, alpha = 1f - blend, tilt = sensorTilt, accentSign = 1f)
                drawSceneBackdrop(incomingColors, alpha = blend, tilt = sensorTilt, accentSign = -1f)

                val flareIntensity = sin(p * PI).toFloat().coerceIn(0f, 1f)
                val flareX = w * p
                val bandHeight = h * (0.06f + 0.14f * flareIntensity)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF00E5FF).copy(alpha = 0.65f * flareIntensity),
                            Color.White.copy(alpha = 0.92f * flareIntensity),
                            Color(0xFFFFD700).copy(alpha = 0.55f * flareIntensity),
                            Color.Transparent
                        ),
                        startY = (h * 0.5f) - bandHeight,
                        endY = (h * 0.5f) + bandHeight
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.95f * flareIntensity),
                            Color(0xFF00E5FF).copy(alpha = 0.45f * flareIntensity),
                            Color.Transparent
                        ),
                        center = Offset(flareX, h * 0.5f),
                        radius = w * 0.45f
                    ),
                    radius = w * 0.45f,
                    center = Offset(flareX, h * 0.5f)
                )
            }

            CustomTransitionStyle.FILM_BURN -> {
                val blend = ((p - 0.25f) / 0.5f).coerceIn(0f, 1f)
                drawSceneBackdrop(outgoingColors, alpha = 1f - blend, tilt = sensorTilt, accentSign = 1f)
                drawSceneBackdrop(incomingColors, alpha = blend, tilt = sensorTilt, accentSign = -1f)

                val burnPeak = sin(p * PI).toFloat().coerceIn(0f, 1f)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFF3C4).copy(alpha = 0.95f * burnPeak),
                            Color(0xFFFF6B35).copy(alpha = 0.85f * burnPeak),
                            Color(0xFFDC2626).copy(alpha = 0.55f * burnPeak),
                            Color.Transparent
                        ),
                        center = Offset(w * (0.2f + 0.6f * p), h * (0.35f + 0.25f * burnPeak)),
                        radius = hypot(w, h) * (0.35f + 0.45f * burnPeak)
                    ),
                    blendMode = BlendMode.Screen
                )
            }

            CustomTransitionStyle.SHUTTER_FLASH -> {
                val isSecondHalf = p >= 0.5f
                if (!isSecondHalf) {
                    drawSceneBackdrop(outgoingColors, alpha = 1f, tilt = sensorTilt, accentSign = 1f)
                } else {
                    drawSceneBackdrop(incomingColors, alpha = 1f, tilt = sensorTilt, accentSign = -1f)
                }
                val closure = sin(p * PI).toFloat().coerceIn(0f, 1f)
                val bladeH = (h * 0.52f) * closure
                drawRect(Color(0xFF05070B), topLeft = Offset.Zero, size = Size(w, bladeH))
                drawRect(Color(0xFF05070B), topLeft = Offset(0f, h - bladeH), size = Size(w, bladeH))
                if (closure > 0.72f) {
                    val flashAlpha = ((closure - 0.72f) / 0.28f).coerceIn(0f, 1f)
                    drawLine(
                        color = Color(0xFFFFD700).copy(alpha = flashAlpha),
                        start = Offset(0f, h * 0.5f),
                        end = Offset(w, h * 0.5f),
                        strokeWidth = 6f
                    )
                }
            }

            CustomTransitionStyle.WHIP_PAN -> {
                val offsetX = -w * p
                withTransform({ translate(left = offsetX) }) {
                    drawSceneBackdrop(outgoingColors, alpha = 1f, tilt = sensorTilt, accentSign = 1f)
                }
                withTransform({ translate(left = offsetX + w) }) {
                    drawSceneBackdrop(incomingColors, alpha = 1f, tilt = sensorTilt, accentSign = -1f)
                }
                val blurIntensity = sin(p * PI).toFloat().coerceIn(0f, 1f)
                val streakCount = 14
                for (i in 0 until streakCount) {
                    val y = (h / streakCount) * (i + 0.5f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.26f * blurIntensity),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 3f + (i % 3) * 2f
                    )
                }
            }

            CustomTransitionStyle.ZOOM_PUNCH -> {
                if (p < 0.5f) {
                    val scale = 1f + (p * 1.4f)
                    withTransform({ scale(scaleX = scale, scaleY = scale, pivot = center) }) {
                        drawSceneBackdrop(outgoingColors, alpha = 1f, tilt = sensorTilt, accentSign = 1f)
                    }
                } else {
                    val scale = 1.7f - ((p - 0.5f) * 1.4f)
                    withTransform({ scale(scaleX = scale, scaleY = scale, pivot = center) }) {
                        drawSceneBackdrop(incomingColors, alpha = 1f, tilt = sensorTilt, accentSign = -1f)
                    }
                }
                val flash = sin(p * PI).toFloat().coerceIn(0f, 1f)
                drawCircle(
                    color = Color(0xFFA855F7).copy(alpha = 0.22f * flash),
                    radius = w * 0.55f * (1f - 0.35f * flash),
                    center = center
                )
            }

            CustomTransitionStyle.SLIDE_PUSH -> {
                val slideX = w * (1f - p)
                drawSceneBackdrop(outgoingColors, alpha = 1f, tilt = sensorTilt, accentSign = 1f)
                clipRect(left = slideX, top = 0f, right = w, bottom = h) {
                    withTransform({ translate(left = slideX - w * 0.15f * (1f - p)) }) {
                        drawSceneBackdrop(incomingColors, alpha = 1f, tilt = sensorTilt, accentSign = -1f)
                    }
                }
                drawLine(
                    color = Color(0xFF10B981).copy(alpha = 0.85f),
                    start = Offset(slideX, 0f),
                    end = Offset(slideX, h),
                    strokeWidth = 4f
                )
            }

            CustomTransitionStyle.IRIS_WIPE -> {
                val maxRadius = hypot(w * 0.5f, h * 0.5f)
                drawSceneBackdrop(outgoingColors, alpha = 1f, tilt = sensorTilt, accentSign = 1f)
                val irisRadius = maxRadius * p
                val irisPath = Path().apply {
                    addOval(
                        Rect(
                            left = center.x - irisRadius,
                            top = center.y - irisRadius,
                            right = center.x + irisRadius,
                            bottom = center.y + irisRadius
                        )
                    )
                }
                clipPath(irisPath) {
                    drawSceneBackdrop(incomingColors, alpha = 1f, tilt = sensorTilt, accentSign = -1f)
                }
                drawCircle(
                    color = Color(0xFFFFD700).copy(alpha = 0.7f * sin(p * PI).toFloat().coerceIn(0f, 1f)),
                    radius = irisRadius,
                    center = center,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
                )
            }

            CustomTransitionStyle.DIAGONAL_WIPE -> {
                drawSceneBackdrop(outgoingColors, alpha = 1f, tilt = sensorTilt, accentSign = 1f)
                val slant = w * 0.32f
                val sweepX = (w + slant) * p
                val wipePath = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(sweepX, 0f)
                    lineTo(sweepX - slant, h)
                    lineTo(0f, h)
                    close()
                }
                clipPath(wipePath) {
                    drawSceneBackdrop(incomingColors, alpha = 1f, tilt = sensorTilt, accentSign = -1f)
                }
                drawLine(
                    color = Color(0xFF06B6D4).copy(alpha = 0.8f),
                    start = Offset(sweepX, 0f),
                    end = Offset(sweepX - slant, h),
                    strokeWidth = 4f
                )
            }

            CustomTransitionStyle.VENETIAN_BLINDS -> {
                drawSceneBackdrop(outgoingColors, alpha = 1f, tilt = sensorTilt, accentSign = 1f)
                val slats = 7
                val slatHeight = h / slats
                for (i in 0 until slats) {
                    val topY = i * slatHeight
                    val revealH = slatHeight * p
                    clipRect(left = 0f, top = topY, right = w, bottom = topY + revealH) {
                        drawSceneBackdrop(incomingColors, alpha = 1f, tilt = sensorTilt, accentSign = -1f)
                    }
                }
            }

            CustomTransitionStyle.CHROMATIC_GLITCH -> {
                val baseColors = if (p < 0.5f) outgoingColors else incomingColors
                drawSceneBackdrop(baseColors, alpha = 1f, tilt = sensorTilt, accentSign = if (p < 0.5f) 1f else -1f)
                val glitchIntensity = sin(p * PI).toFloat().coerceIn(0f, 1f)
                val sliceCount = 8
                val sliceH = h / sliceCount
                for (i in 0 until sliceCount) {
                    val shift = ((if (i % 2 == 0) 1f else -1f) * w * 0.14f * glitchIntensity)
                    val sliceTop = i * sliceH
                    val rgbTint = when (i % 3) {
                        0 -> Color(0xFFFF0055).copy(alpha = 0.38f * glitchIntensity)
                        1 -> Color(0xFF00F0FF).copy(alpha = 0.38f * glitchIntensity)
                        else -> Color(0xFF39FF14).copy(alpha = 0.25f * glitchIntensity)
                    }
                    drawRect(
                        color = rgbTint,
                        topLeft = Offset(shift, sliceTop),
                        size = Size(w, sliceH * 0.72f)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawSceneBackdrop(
    colors: List<Color>,
    alpha: Float,
    tilt: Float,
    accentSign: Float
) {
    if (alpha <= 0.005f) return
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.radialGradient(
            colors = colors.map { it.copy(alpha = it.alpha * alpha) },
            center = Offset(w * (0.5f + accentSign * 0.14f) + tilt * 2f, h * 0.45f),
            radius = hypot(w, h) * 0.72f
        )
    )
    // Subtle cinema framing horizon lines to give spatial motion cues
    drawLine(
        color = Color.White.copy(alpha = 0.10f * alpha),
        start = Offset(w * 0.08f, h * 0.5f),
        end = Offset(w * 0.92f, h * 0.5f),
        strokeWidth = 1.5f
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.12f * alpha),
        radius = minOf(w, h) * 0.24f,
        center = Offset(w * (0.5f + accentSign * 0.16f), h * 0.5f),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
    )
}

/**
 * Bespoke mini-glyph Canvas icon illustrating each transition's exact optical/motion geometry
 * inside the Transitions Library preset grid.
 */
@Composable
fun TransitionMiniGlyphCanvas(
    style: CustomTransitionStyle,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val muted = Color.White.copy(alpha = 0.22f)

        // Base two-frame clip background
        drawRect(color = Color(0xFF151926), topLeft = Offset.Zero, size = Size(w * 0.5f, h))
        drawRect(color = Color(0xFF23293F), topLeft = Offset(w * 0.5f, 0f), size = Size(w * 0.5f, h))

        when (style) {
            CustomTransitionStyle.HARD_CUT -> {
                drawLine(accentColor, Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), strokeWidth = 4f)
            }
            CustomTransitionStyle.CROSS_DISSOLVE -> {
                drawRect(
                    brush = Brush.horizontalGradient(listOf(Color.Transparent, accentColor.copy(alpha = 0.75f), Color.Transparent))
                )
            }
            CustomTransitionStyle.DIP_TO_BLACK -> {
                drawRect(
                    brush = Brush.horizontalGradient(listOf(Color.Transparent, Color.Black, Color.Transparent))
                )
                drawLine(muted, Offset(w * 0.5f, 4f), Offset(w * 0.5f, h - 4f), strokeWidth = 2f)
            }
            CustomTransitionStyle.DIP_TO_WHITE -> {
                drawRect(
                    brush = Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.9f), Color.Transparent))
                )
            }
            CustomTransitionStyle.ANAMORPHIC_FLARE -> {
                drawLine(accentColor, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = 5f)
                drawCircle(Color.White, radius = h * 0.18f, center = center)
            }
            CustomTransitionStyle.FILM_BURN -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFFFF3C4), accentColor, Color.Transparent)),
                    radius = h * 0.65f,
                    center = Offset(w * 0.55f, h * 0.45f)
                )
            }
            CustomTransitionStyle.SHUTTER_FLASH -> {
                drawRect(Color.Black, Offset.Zero, Size(w, h * 0.26f))
                drawRect(Color.Black, Offset(0f, h * 0.74f), Size(w, h * 0.26f))
                drawLine(accentColor, Offset(4f, h * 0.5f), Offset(w - 4f, h * 0.5f), strokeWidth = 3f)
            }
            CustomTransitionStyle.WHIP_PAN -> {
                listOf(0.25f, 0.5f, 0.75f).forEach { yRatio ->
                    drawLine(accentColor, Offset(w * 0.15f, h * yRatio), Offset(w * 0.85f, h * yRatio), strokeWidth = 3f)
                }
            }
            CustomTransitionStyle.ZOOM_PUNCH -> {
                drawCircle(accentColor, radius = h * 0.38f, center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(2.5f))
                drawCircle(accentColor.copy(alpha = 0.6f), radius = h * 0.18f, center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
            }
            CustomTransitionStyle.SLIDE_PUSH -> {
                drawRect(accentColor.copy(alpha = 0.45f), Offset(w * 0.5f, 0f), Size(w * 0.5f, h))
                drawLine(accentColor, Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), strokeWidth = 4f)
            }
            CustomTransitionStyle.IRIS_WIPE -> {
                drawCircle(accentColor.copy(alpha = 0.35f), radius = h * 0.36f, center = center)
                drawCircle(accentColor, radius = h * 0.36f, center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(3f))
            }
            CustomTransitionStyle.DIAGONAL_WIPE -> {
                val p = Path().apply {
                    moveTo(w * 0.68f, 0f)
                    lineTo(w, 0f)
                    lineTo(w, h)
                    lineTo(w * 0.32f, h)
                    close()
                }
                drawPath(p, color = accentColor.copy(alpha = 0.4f))
                drawLine(accentColor, Offset(w * 0.68f, 0f), Offset(w * 0.32f, h), strokeWidth = 3.5f)
            }
            CustomTransitionStyle.VENETIAN_BLINDS -> {
                for (i in 0 until 4) {
                    val y = (h / 4f) * i + 3f
                    drawRect(accentColor.copy(alpha = 0.65f), Offset(0f, y), Size(w, h * 0.12f))
                }
            }
            CustomTransitionStyle.CHROMATIC_GLITCH -> {
                drawRect(Color(0xFFFF0055).copy(alpha = 0.7f), Offset(w * 0.18f, h * 0.2f), Size(w * 0.6f, h * 0.16f))
                drawRect(Color(0xFF00F0FF).copy(alpha = 0.7f), Offset(w * 0.28f, h * 0.45f), Size(w * 0.58f, h * 0.16f))
                drawRect(accentColor.copy(alpha = 0.7f), Offset(w * 0.12f, h * 0.7f), Size(w * 0.55f, h * 0.14f))
            }
        }
    }
}
