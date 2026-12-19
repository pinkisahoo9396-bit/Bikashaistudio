package com.example.editor19

import android.graphics.*
import com.example.data.local.EditColorGradeEntity
import com.example.data.local.SubtitleCueEntity
import kotlin.math.pow

/**
 * ColorGradingAndTransitionProcessor
 *
 * Non-decorative on-device image processing kernel driving BOTH:
 * 1. Live Compose visual preview of timeline scenes, color grading sliders, transitions, and subtitles.
 * 2. MediaCodec MP4 export frames so what you preview matches what is encoded.
 *
 * Honestly notes that on-device pipeline uses Android ColorMatrix + Canvas tonal blending
 * (3D .cube OpenGL shaders are external/unconfigured unless enabled cleanly).
 */
object ColorGradingAndTransitionProcessor {

    fun buildColorMatrix(grade: EditColorGradeEntity): ColorMatrix {
        val matrix = ColorMatrix()

        // 1. Saturation
        matrix.setSaturation(grade.saturation.coerceIn(0f, 2f))

        // 2. Exposure multiplier (2^exposure) + Contrast + Shadows/Highlights lift
        val exposureScale = 2.0f.pow(grade.exposure.coerceIn(-2f, 2f))
        val c = (grade.contrast.coerceIn(0.5f, 2.0f) * exposureScale).coerceIn(0.25f, 3.2f)
        val shadowLift = (grade.shadows - 1.0f) * 32f
        val highlightGain = (grade.highlights - 1.0f) * 0.18f
        val effectiveContrast = (c + highlightGain).coerceIn(0.3f, 3.4f)
        val translate = 128f * (1f - effectiveContrast) + shadowLift

        // 3. Temperature (warm red/blue shift) + Kelvin offset + Green-Magenta Tint
        val kelvinNorm = ((grade.whiteBalanceKelvin - 6500) / 3000f).coerceIn(-0.6f, 0.6f)
        val temp = (grade.temperature + kelvinNorm * 0.5f).coerceIn(-1.2f, 1.2f)
        val tint = grade.tint.coerceIn(-1f, 1f)

        val rGain = (1f + temp * 0.24f + tint * 0.12f).coerceIn(0.5f, 1.6f)
        val gGain = (1f - tint * 0.22f).coerceIn(0.5f, 1.6f)
        val bGain = (1f - temp * 0.26f + tint * 0.12f).coerceIn(0.5f, 1.6f)

        val toneAndWb = ColorMatrix(
            floatArrayOf(
                effectiveContrast * rGain, 0f, 0f, 0f, translate,
                0f, effectiveContrast * gGain, 0f, 0f, translate,
                0f, 0f, effectiveContrast * bGain, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        matrix.postConcat(toneAndWb)
        return matrix
    }

    fun applyColorGradeToBitmap(source: Bitmap, grade: EditColorGradeEntity): Bitmap {
        val w = source.width
        val h = source.height
        val count = w * h
        val pixels = IntArray(count)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        val m = buildColorMatrix(grade).array
        val m0 = m[0]; val m1 = m[1]; val m2 = m[2]; val m3 = m[3]; val m4 = m[4]
        val m5 = m[5]; val m6 = m[6]; val m7 = m[7]; val m8 = m[8]; val m9 = m[9]
        val m10 = m[10]; val m11 = m[11]; val m12 = m[12]; val m13 = m[13]; val m14 = m[14]
        val m15 = m[15]; val m16 = m[16]; val m17 = m[17]; val m18 = m[18]; val m19 = m[19]

        for (i in 0 until count) {
            val argb = pixels[i]
            val a = (argb ushr 24) and 0xFF
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            val nr = (m0 * r + m1 * g + m2 * b + m3 * a + m4).toInt().coerceIn(0, 255)
            val ng = (m5 * r + m6 * g + m7 * b + m8 * a + m9).toInt().coerceIn(0, 255)
            val nb = (m10 * r + m11 * g + m12 * b + m13 * a + m14).toInt().coerceIn(0, 255)
            val na = (m15 * r + m16 * g + m17 * b + m18 * a + m19).toInt().coerceIn(0, 255)
            pixels[i] = (na shl 24) or (nr shl 16) or (ng shl 8) or nb
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    /**
     * Renders a blended transition frame between [fromBitmap] and [toBitmap] at [progress] in 0f..1f.
     */
    fun renderTransitionFrame(
        fromBitmap: Bitmap?,
        toBitmap: Bitmap,
        transition: Phase19Transition,
        progress: Float,
        width: Int,
        height: Int
    ): Bitmap {
        val p = progress.coerceIn(0f, 1f)
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.BLACK)

        val scaledTo = ensureScaled(toBitmap, width, height)
        val scaledFrom = fromBitmap?.let { ensureScaled(it, width, height) }

        when (transition) {
            Phase19Transition.CUT -> {
                canvas.drawBitmap(scaledTo, 0f, 0f, null)
            }
            Phase19Transition.FADE_IN -> {
                blendBitmapsLinear(out, null, scaledTo, 0f, p)
            }
            Phase19Transition.FADE_OUT -> {
                blendBitmapsLinear(out, scaledFrom ?: scaledTo, null, 1f - p, 0f)
            }
            Phase19Transition.CROSS_DISSOLVE -> {
                if (scaledFrom != null) {
                    blendBitmapsLinear(out, scaledFrom, scaledTo, 1f - p, p)
                } else {
                    blendBitmapsLinear(out, null, scaledTo, 0f, p)
                }
            }
            Phase19Transition.MATCH_CUT -> {
                val fromLayer = scaledFrom?.let { src ->
                    Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bmp ->
                        val c = Canvas(bmp)
                        c.drawColor(Color.BLACK)
                        val sOut = 1f + p * 0.08f
                        c.scale(sOut, sOut, width / 2f, height / 2f)
                        c.drawBitmap(src, 0f, 0f, null)
                    }
                }
                val toLayer = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bmp ->
                    val c = Canvas(bmp)
                    c.drawColor(Color.BLACK)
                    val sIn = 1.08f - p * 0.08f
                    c.scale(sIn, sIn, width / 2f, height / 2f)
                    c.drawBitmap(scaledTo, 0f, 0f, null)
                }
                blendBitmapsLinear(out, fromLayer, toLayer, if (fromLayer != null) 1f - p else 0f, p)
            }
            Phase19Transition.WIPE -> {
                if (scaledFrom != null) canvas.drawBitmap(scaledFrom, 0f, 0f, null)
                val splitX = (width * p).toInt().coerceIn(0, width)
                if (splitX > 0) {
                    val srcRect = Rect(0, 0, splitX, height)
                    val dstRect = Rect(0, 0, splitX, height)
                    canvas.drawBitmap(scaledTo, srcRect, dstRect, null)
                    canvas.drawLine(
                        splitX.toFloat(), 0f, splitX.toFloat(), height.toFloat(),
                        Paint().apply { color = Color.parseColor("#FFD700"); strokeWidth = 3f }
                    )
                }
            }
            Phase19Transition.DIP_TO_BLACK -> {
                if (p < 0.5f) {
                    val weight = (1f - p * 2f).coerceIn(0f, 1f)
                    blendBitmapsLinear(out, scaledFrom ?: scaledTo, null, weight, 0f)
                } else {
                    val weight = ((p - 0.5f) * 2f).coerceIn(0f, 1f)
                    blendBitmapsLinear(out, null, scaledTo, 0f, weight)
                }
            }
            Phase19Transition.ACTION_WHIP_PAN -> {
                val shift = (width * (1f - p))
                if (scaledFrom != null) {
                    canvas.drawBitmap(scaledFrom, -width * p, 0f, null)
                }
                canvas.drawBitmap(scaledTo, shift, 0f, null)
            }
            Phase19Transition.ACTION_IMPACT_CUT -> {
                canvas.drawBitmap(scaledTo, 0f, 0f, null)
                val flashAlpha = ((1f - kotlin.math.abs(p - 0.25f) * 4f).coerceIn(0f, 1f) * 180).toInt()
                if (flashAlpha > 0) {
                    canvas.drawColor(Color.argb(flashAlpha, 255, 245, 220))
                }
            }
        }
        return out
    }

    private fun blendBitmapsLinear(
        out: Bitmap,
        fromBmp: Bitmap?,
        toBmp: Bitmap?,
        fromWeight: Float,
        toWeight: Float
    ) {
        val w = out.width
        val h = out.height
        val count = w * h
        val fw = fromWeight.coerceIn(0f, 1f)
        val tw = toWeight.coerceIn(0f, 1f)
        val fromPx = if (fromBmp != null && fw > 0f) {
            IntArray(count).also { fromBmp.getPixels(it, 0, w, 0, 0, w, h) }
        } else null
        val toPx = if (toBmp != null && tw > 0f) {
            IntArray(count).also { toBmp.getPixels(it, 0, w, 0, 0, w, h) }
        } else null
        val dst = IntArray(count)
        for (i in 0 until count) {
            val c1 = fromPx?.get(i) ?: 0
            val c2 = toPx?.get(i) ?: 0
            val r = (((c1 ushr 16) and 0xFF) * fw + ((c2 ushr 16) and 0xFF) * tw).toInt().coerceIn(0, 255)
            val g = (((c1 ushr 8) and 0xFF) * fw + ((c2 ushr 8) and 0xFF) * tw).toInt().coerceIn(0, 255)
            val b = ((c1 and 0xFF) * fw + (c2 and 0xFF) * tw).toInt().coerceIn(0, 255)
            dst[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        out.setPixels(dst, 0, w, 0, 0, w, h)
    }

    fun drawSubtitleCue(canvas: Canvas, cue: SubtitleCueEntity, width: Int, height: Int) {
        if (cue.text.isBlank() || !cue.isBurnInEnabled) return
        val bgColor = runCatching { Color.parseColor(cue.bgColorHex) }.getOrDefault(Color.BLACK)
        val txtColor = runCatching { Color.parseColor(cue.textColorHex) }.getOrDefault(Color.parseColor("#FFD700"))
        val alphaBg = (cue.bgOpacity.coerceIn(0f, 1f) * 255).toInt()

        val boxHeight = height * 0.14f
        val topY = when (cue.position.uppercase()) {
            "TOP" -> height * 0.06f
            "CENTER" -> (height - boxHeight) * 0.5f
            else -> height * 0.80f
        }
        val bgPaint = Paint().apply {
            color = Color.argb(alphaBg, Color.red(bgColor), Color.green(bgColor), Color.blue(bgColor))
        }
        canvas.drawRoundRect(
            RectF(width * 0.06f, topY, width * 0.94f, topY + boxHeight),
            12f,
            12f,
            bgPaint
        )

        val typeface = when (cue.fontFamily.lowercase()) {
            "serif" -> Typeface.SERIF
            "monospace", "mono" -> Typeface.MONOSPACE
            else -> Typeface.DEFAULT_BOLD
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = txtColor
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
            textSize = (width * (cue.fontSizeSp.coerceIn(12, 32) / 680f)).coerceIn(16f, 44f)
        }
        val display = if (cue.speakerName.isNotBlank()) "${cue.speakerName}: ${cue.text}" else cue.text
        canvas.drawText(display.take(78), width / 2f, topY + boxHeight * 0.63f, textPaint)
    }

    private fun ensureScaled(bmp: Bitmap, width: Int, height: Int): Bitmap {
        return if (bmp.width == width && bmp.height == height) bmp
        else Bitmap.createScaledBitmap(bmp, width, height, true)
    }
}
