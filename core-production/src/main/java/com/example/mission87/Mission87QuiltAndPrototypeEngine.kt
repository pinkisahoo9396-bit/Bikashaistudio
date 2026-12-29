package com.example.mission87

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

data class QuiltPrototypeArtifact(
    val filePath: String,
    val widthPx: Int,
    val heightPx: Int,
    val sha256: String,
    val viewCount: Int,
    val label: String = "SOFTWARE_PROTOTYPE_NOT_TRUE_HOLOGRAM"
)

/**
 * Generates real, SHA-256-verifiable stereoscopic / multiview Quilt R&D prototype PNGs
 * using mathematical horizontal parallax offsets from [GlassesFree3dMathEngine].
 *
 * Strictly honest:
 * - Never presents geometric depth-parallax tiles as photorealistic AI human renders.
 * - Never claims an ordinary 2D Android screen displays true naked-eye holographic 3D.
 */
object Mission87QuiltAndPrototypeEngine {

    fun computeSha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun computeFileSha256Hex(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                md.update(buf, 0, read)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * Zero-permission SHA-256 hashing of a user-selected authorized media URI
     * (e.g., returned by Android Photo Picker `ActivityResultContracts.PickVisualMedia`).
     */
    fun computeUriSha256Hex(context: Context, uri: Uri): Result<String> = runCatching {
        val md = MessageDigest.getInstance("SHA-256")
        var totalRead = 0L
        context.contentResolver.openInputStream(uri)?.use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                totalRead += read
                md.update(buf, 0, read)
            }
        } ?: error("Cannot read selected media stream.")
        require(totalRead > 0L) { "Selected file is empty (0 bytes)." }
        md.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * Renders a real 2x2 (or C x R) multiview depth-parallax calibration Quilt PNG to app cache.
     */
    fun generateQuiltPrototypePng(
        outputFile: File,
        plan: MultiviewFrustumPlan,
        tileWidthPx: Int = 240,
        tileHeightPx: Int = 180
    ): Result<QuiltPrototypeArtifact> = runCatching {
        val tw = tileWidthPx.coerceIn(120, 640)
        val th = tileHeightPx.coerceIn(90, 480)
        val fullW = tw * plan.quiltColumns
        val fullH = th * plan.quiltRows

        val bitmap = Bitmap.createBitmap(fullW, fullH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.rgb(10, 14, 24))

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(68, 128, 196)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val bgLayerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(28, 52, 92)
            style = Paint.Style.FILL
        }
        val midLayerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(42, 168, 196)
            style = Paint.Style.FILL
        }
        val fgLayerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 198, 66)
            style = Paint.Style.FILL
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 14f
        }

        plan.views.forEach { view ->
            val left = view.tileCol * tw
            val top = view.tileRow * th
            val cx = left + tw / 2f
            val cy = top + th / 2f

            // Disparity shifts inversely proportional to simulated depth layer
            val shiftNorm = (view.horizontalOffsetMm / plan.ipdMm).toFloat()
            val bgShift = shiftNorm * -6f
            val midShift = shiftNorm * 8f
            val fgShift = shiftNorm * 22f

            canvas.drawRect(left.toFloat(), top.toFloat(), (left + tw).toFloat(), (top + th).toFloat(), borderPaint)
            canvas.drawCircle(cx + bgShift, cy, th * 0.34f, bgLayerPaint)
            canvas.drawRect(
                cx + midShift - tw * 0.16f,
                cy - th * 0.16f,
                cx + midShift + tw * 0.16f,
                cy + th * 0.16f,
                midLayerPaint
            )
            canvas.drawCircle(cx + fgShift, cy, th * 0.10f, fgLayerPaint)
            canvas.drawText("V${view.viewIndex} (${view.parallaxAngleDeg}°)", left + 8f, top + 20f, labelPaint)
        }

        outputFile.parentFile?.mkdirs()
        FileOutputStream(outputFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        bitmap.recycle()

        val hash = computeFileSha256Hex(outputFile)
        QuiltPrototypeArtifact(
            filePath = outputFile.absolutePath,
            widthPx = fullW,
            heightPx = fullH,
            sha256 = hash,
            viewCount = plan.totalViews
        )
    }
}
