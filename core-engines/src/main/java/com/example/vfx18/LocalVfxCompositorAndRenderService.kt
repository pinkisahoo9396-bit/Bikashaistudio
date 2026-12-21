package com.example.vfx18

import android.content.Context
import android.graphics.*
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import com.example.data.local.VfxCompositeLayerEntity
import com.example.data.local.VfxTimelineItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import kotlin.math.*
import kotlin.random.Random

data class VfxPixelQcMetrics(
    val compositeExists: Boolean,
    val width: Int,
    val height: Int,
    val blankFrameDetected: Boolean,
    val clippingBoundaryWarning: Boolean,
    val colorMismatchDelta: Float,
    val meanLuma: Float
)

/**
 * Genuine on-device Android Canvas/Bitmap/ColorMatrix/MediaCodec compositor.
 * - Produces real alpha-transparent VFX overlay PNGs and multi-layer composited previews.
 * - Supports pixel-level green/blue Chroma Keying, Feather Masking, Blend Modes, and Color Correction.
 * - Uses hardware/software MediaCodec AVC + MediaMuxer for real H.264 MP4 frame encoding when supported.
 * - Never fakes motion tracking, rotoscoping, or unsupported cloud formats.
 */
class LocalVfxCompositorAndRenderService(private val context: Context) {

    fun getVfxAssetDir(): File = File(context.filesDir, "adya_vfx_assets").apply { mkdirs() }
    fun getVfxRenderDir(): File = File(context.filesDir, "adya_vfx_renders").apply { mkdirs() }

    fun isAvcEncoderAvailable(): Boolean {
        return try {
            val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            list.codecInfos.any { info ->
                info.isEncoder && info.supportedTypes.any { it.equals(MediaFormat.MIMETYPE_VIDEO_AVC, true) }
            }
        } catch (_: Throwable) {
            false
        }
    }

    fun getSupportedCapabilities(): List<VfxRenderFormatCapability> {
        val avcReady = isAvcEncoderAvailable()
        return listOf(
            VfxRenderFormatCapability(
                id = "local-png-1080p",
                label = "1080p PNG Composite Still",
                resolution = "1920x1080",
                fps = 1,
                format = "PNG_COMPOSITE",
                isLocallySupported = true,
                notes = "Always supported on-device via Android Canvas/Bitmap compositor."
            ),
            VfxRenderFormatCapability(
                id = "local-mp4-720p-24",
                label = "720p H.264 MP4 Sequence (24fps)",
                resolution = "1280x720",
                fps = 24,
                format = "MP4_AVC",
                isLocallySupported = avcReady,
                notes = if (avcReady) "MediaCodec video/avc encoder detected." else "MediaCodec video/avc unavailable in this runtime; use PNG composite or configure Cloud Render."
            ),
            VfxRenderFormatCapability(
                id = "local-mp4-1080p-30",
                label = "1080p H.264 MP4 Sequence (30fps)",
                resolution = "1920x1080",
                fps = 30,
                format = "MP4_AVC",
                isLocallySupported = avcReady,
                notes = if (avcReady) "MediaCodec video/avc encoder detected." else "MediaCodec video/avc unavailable in this runtime."
            ),
            VfxRenderFormatCapability(
                id = "cloud-4k-exr",
                label = "4K UHD OpenEXR / ProRes VFX Pass",
                resolution = "3840x2160",
                fps = 60,
                format = "CLOUD_RENDER",
                isLocallySupported = false,
                notes = "Requires external Cloud Render Farm / FFmpeg / Blender worker backend."
            )
        )
    }

    suspend fun synthesizeVfxOverlayPng(
        preset: VfxEffectPreset,
        width: Int = 960,
        height: Int = 540,
        seed: Int = preset.code.hashCode()
    ): File = withContext(Dispatchers.IO) {
        val outFile = File(getVfxAssetDir(), "fx_${preset.code.lowercase()}_${System.currentTimeMillis()}.png")
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        val rng = Random(seed)
        val primaryColor = parseHexSafe(preset.defaultPaletteHex, Color.CYAN)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        when (preset.code) {
            "ENV_RAIN", "ENV_WIND" -> {
                paint.strokeCap = Paint.Cap.ROUND
                repeat(95) {
                    val x = rng.nextFloat() * width
                    val y = rng.nextFloat() * height
                    val len = if (preset.code == "ENV_RAIN") 28f + rng.nextFloat() * 48f else 70f + rng.nextFloat() * 90f
                    val dx = if (preset.code == "ENV_RAIN") len * 0.25f else len
                    val dy = if (preset.code == "ENV_RAIN") len else len * 0.12f
                    paint.strokeWidth = if (preset.code == "ENV_RAIN") 2.2f else 3.5f
                    paint.color = Color.argb(110 + rng.nextInt(100), Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor))
                    canvas.drawLine(x, y, x + dx, y + dy, paint)
                }
            }
            "ENV_SNOW", "ENV_ATMOS_PARTICLES" -> {
                repeat(80) {
                    val x = rng.nextFloat() * width
                    val y = rng.nextFloat() * height
                    val r = 2.5f + rng.nextFloat() * 9f
                    paint.shader = RadialGradient(x, y, r, primaryColor, Color.TRANSPARENT, Shader.TileMode.CLAMP)
                    paint.alpha = 140 + rng.nextInt(100)
                    canvas.drawCircle(x, y, r, paint)
                }
                paint.shader = null
            }
            "ENV_FOG", "ENV_SMOKE", "ENV_DUST_STORM" -> {
                repeat(16) { idx ->
                    val cx = width * (0.1f + 0.8f * rng.nextFloat())
                    val cy = height * (0.35f + 0.55f * rng.nextFloat())
                    val rad = width * (0.18f + rng.nextFloat() * 0.22f)
                    val col = Color.argb(75 + (idx % 3) * 20, Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor))
                    paint.shader = RadialGradient(cx, cy, rad, col, Color.TRANSPARENT, Shader.TileMode.CLAMP)
                    canvas.drawCircle(cx, cy, rad, paint)
                }
                paint.shader = null
            }
            "ACT_EXPLOSION", "ACT_FIRE", "ACT_CINEMATIC_IMPACT", "ACT_SPARKS" -> {
                val cx = width * 0.5f
                val cy = height * 0.52f
                val maxR = min(width, height) * 0.42f
                paint.shader = RadialGradient(
                    cx, cy, maxR,
                    intArrayOf(Color.WHITE, Color.YELLOW, primaryColor, Color.argb(0, 255, 60, 0)),
                    floatArrayOf(0f, 0.25f, 0.62f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(cx, cy, maxR, paint)
                paint.shader = null
                paint.strokeCap = Paint.Cap.ROUND
                repeat(52) {
                    val angle = rng.nextDouble() * Math.PI * 2
                    val startD = maxR * (0.25f + rng.nextFloat() * 0.4f)
                    val endD = startD + 30f + rng.nextFloat() * 85f
                    paint.strokeWidth = 2.5f + rng.nextFloat() * 2.5f
                    paint.color = Color.argb(210, 255, 220, 110)
                    canvas.drawLine(
                        (cx + cos(angle) * startD).toFloat(),
                        (cy + sin(angle) * startD).toFloat(),
                        (cx + cos(angle) * endD).toFloat(),
                        (cy + sin(angle) * endD).toFloat(),
                        paint
                    )
                }
            }
            "ACT_SHOCKWAVE", "FAN_PORTAL", "FAN_MAGICAL_SHIELD" -> {
                val cx = width * 0.5f
                val cy = height * 0.5f
                val rad = min(width, height) * 0.34f
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 18f
                paint.shader = RadialGradient(cx, cy, rad * 1.25f, Color.TRANSPARENT, primaryColor, Shader.TileMode.CLAMP)
                canvas.drawCircle(cx, cy, rad, paint)
                paint.shader = null
                paint.strokeWidth = 5f
                paint.color = Color.argb(220, 255, 255, 255)
                canvas.drawCircle(cx, cy, rad * 0.85f, paint)
                paint.style = Paint.Style.FILL
            }
            "FAN_LIGHTNING", "FAN_ENERGY_BEAM", "SCI_LASER", "SCI_ENERGY_WEAPON" -> {
                paint.style = Paint.Style.STROKE
                paint.strokeCap = Paint.Cap.ROUND
                paint.strokeJoin = Paint.Join.ROUND
                val glowPaint = Paint(paint).apply {
                    strokeWidth = 20f
                    color = Color.argb(120, Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor))
                }
                val corePaint = Paint(paint).apply {
                    strokeWidth = 5f
                    color = Color.WHITE
                }
                val path = Path()
                if (preset.code == "FAN_LIGHTNING") {
                    var px = width * 0.35f
                    var py = 0f
                    path.moveTo(px, py)
                    while (py < height) {
                        py += height / 8f
                        px += (rng.nextFloat() - 0.5f) * 90f
                        path.lineTo(px, py)
                    }
                } else {
                    path.moveTo(width * 0.06f, height * 0.5f)
                    path.lineTo(width * 0.94f, height * 0.5f)
                }
                canvas.drawPath(path, glowPaint)
                canvas.drawPath(path, corePaint)
            }
            else -> { // Hologram / Aura / Sci-Fi / Ground cracks / Water splash / Debris
                val cx = width * 0.5f
                val cy = height * 0.5f
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3f
                paint.color = Color.argb(195, Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor))
                repeat(4) { ring ->
                    canvas.drawCircle(cx, cy, 45f + ring * 38f, paint)
                }
                for (y in 20 until height step 24) {
                    paint.alpha = 65
                    canvas.drawLine(0f, y.toFloat(), width.toFloat(), y.toFloat(), paint)
                }
                paint.style = Paint.Style.FILL
                paint.textSize = 24f
                paint.color = Color.WHITE
                canvas.drawText(preset.title.uppercase(), 28f, height - 30f, paint)
            }
        }

        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        bitmap.recycle()
        outFile
    }

    suspend fun synthesizeCgiTurnaroundCardPng(
        title: String,
        assetType: CgiAssetType,
        paletteHex: String,
        lightingRig: String
    ): File = withContext(Dispatchers.IO) {
        val outFile = File(getVfxAssetDir(), "cgi_${assetType.name.lowercase()}_${System.currentTimeMillis()}.png")
        val w = 768
        val h = 432
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(16, 20, 30))
        val accent = parseHexSafe(paletteHex.substringBefore(","), Color.CYAN)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Perspective studio wireframe grid
        p.color = Color.argb(55, Color.red(accent), Color.green(accent), Color.blue(accent))
        p.strokeWidth = 1.5f
        for (i in 0..12) {
            val x = (w / 12f) * i
            c.drawLine(x, h * 0.55f, w * 0.5f + (x - w * 0.5f) * 0.55f, h * 0.25f, p)
        }
        for (j in 0..6) {
            val y = h * 0.55f + (h * 0.45f / 6f) * j
            c.drawLine(0f, y, w.toFloat(), y, p)
        }
        // Center volumetric silhouette sphere + rim light
        p.shader = RadialGradient(w * 0.45f, h * 0.42f, 120f, accent, Color.rgb(24, 30, 44), Shader.TileMode.CLAMP)
        c.drawCircle(w * 0.5f, h * 0.46f, 105f, p)
        p.shader = null
        p.color = Color.WHITE
        p.textSize = 26f
        p.typeface = Typeface.DEFAULT_BOLD
        c.drawText("CGI 2.5D LIGHTING CARD: ${title.take(28)}", 24f, 44f, p)
        p.textSize = 18f
        p.color = accent
        c.drawText("${assetType.displayName} • $lightingRig", 24f, h - 26f, p)

        FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
        bmp.recycle()
        outFile
    }

    suspend fun importUserCustomAssetFromUri(uri: Uri): Result<File> = withContext(Dispatchers.IO) {
        try {
            val outFile = File(getVfxAssetDir(), "user_vfx_${System.currentTimeMillis()}.png")
            context.contentResolver.openInputStream(uri)?.use { input ->
                val bmp = BitmapFactory.decodeStream(input)
                    ?: return@withContext Result.failure(IllegalArgumentException("Selected media could not be decoded as an image."))
                FileOutputStream(outFile).use { fos ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
                }
                bmp.recycle()
                Result.success(outFile)
            } ?: Result.failure(IllegalStateException("Unable to open selected Photo Picker media stream."))
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    /**
     * Composes all visible VFX layers + active Timeline items at [timeMs] onto a real Bitmap.
     */
    fun composeSceneFrameBitmap(
        layers: List<VfxCompositeLayerEntity>,
        timelineItems: List<VfxTimelineItemEntity>,
        width: Int = 960,
        height: Int = 540,
        timeMs: Long = 1000L,
        backgroundPlatePath: String? = null
    ): Bitmap {
        val outBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outBitmap)
        canvas.drawColor(Color.rgb(12, 14, 22))

        // Base cinematic studio plate if no external video frame provided
        val basePlate = backgroundPlatePath?.takeIf { it.isNotBlank() && File(it).exists() }?.let {
            decodeScaledBitmap(it, width, height)
        }
        if (basePlate != null) {
            canvas.drawBitmap(basePlate, null, RectF(0f, 0f, width.toFloat(), height.toFloat()), null)
            basePlate.recycle()
        } else {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, height.toFloat(),
                    intArrayOf(Color.rgb(18, 24, 38), Color.rgb(34, 24, 42), Color.rgb(12, 14, 20)),
                    null, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
        }

        // Draw explicit compositor layers ordered by zOrder
        layers.filter { it.isVisible }.sortedBy { it.zOrder }.forEach { layer ->
            val srcBmp = layer.sourcePath.takeIf { it.isNotBlank() && File(it).exists() }
                ?.let { decodeScaledBitmap(it, width, height) }
                ?: createSyntheticLayerProxy(layer, width, height)

            var processed = srcBmp
            if (layer.chromaKeyEnabled) {
                val keyed = applyChromaKeyCutout(processed, layer.chromaKeyColorHex, layer.chromaKeyTolerance)
                if (processed !== keyed) processed.recycle()
                processed = keyed
            }
            if (layer.maskShape != "NONE") {
                val masked = applyMaskShape(processed, layer.maskShape, layer.maskFeather)
                if (processed !== masked) processed.recycle()
                processed = masked
            }

            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = (layer.opacity.coerceIn(0f, 1f) * 255).toInt()
                colorFilter = ColorMatrixColorFilter(
                    buildColorCorrectionMatrix(
                        exposure = layer.exposureAdjust,
                        contrast = layer.contrastAdjust,
                        saturation = layer.saturationAdjust,
                        temperature = layer.tempAdjust
                    )
                )
                xfermode = when (layer.blendMode) {
                    "ADD_SCREEN" -> PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                    "MULTIPLY" -> PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
                    else -> PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
                }
            }

            canvas.save()
            val cx = width * 0.5f + layer.offsetXNorm * width * 0.45f
            val cy = height * 0.5f + layer.offsetYNorm * height * 0.45f
            canvas.translate(cx, cy)
            canvas.rotate(layer.rotationDeg)
            val s = layer.scale.coerceIn(0.15f, 3.5f)
            canvas.scale(s, s)
            canvas.translate(-width * 0.5f, -height * 0.5f)
            canvas.drawBitmap(processed, null, RectF(0f, 0f, width.toFloat(), height.toFloat()), paint)
            canvas.restore()
            processed.recycle()
        }

        // Overlay active VFX timeline effects interpolated by keyframes at timeMs
        timelineItems
            .filter { timeMs in it.startTimeMs..it.endTimeMs }
            .sortedBy { it.layerIndex }
            .forEach { item ->
                val bmp = item.filePath.takeIf { it.isNotBlank() && File(it).exists() }
                    ?.let { decodeScaledBitmap(it, width, height) }
                    ?: return@forEach
                val span = (item.endTimeMs - item.startTimeMs).coerceAtLeast(1L)
                val t = ((timeMs - item.startTimeMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                val kf = VfxTimelineKeyframe.fromCompactJson(item.keyframesJson)
                val interpOpacity = lerp(kf.startOpacity, kf.endOpacity, t)
                val interpScale = lerp(kf.startScale, kf.endScale, t)
                val interpX = lerp(kf.startPosX, kf.endPosX, t)
                val interpY = lerp(kf.startPosY, kf.endPosY, t)
                val interpRot = lerp(kf.startRotation, kf.endRotation, t)

                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    alpha = (interpOpacity.coerceIn(0f, 1f) * 255).toInt()
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                }
                canvas.save()
                canvas.translate(width * 0.5f + interpX * width * 0.4f, height * 0.5f + interpY * height * 0.4f)
                canvas.rotate(interpRot)
                canvas.scale(interpScale, interpScale)
                canvas.translate(-width * 0.5f, -height * 0.5f)
                canvas.drawBitmap(bmp, null, RectF(0f, 0f, width.toFloat(), height.toFloat()), p)
                canvas.restore()
                bmp.recycle()
            }

        return outBitmap
    }

    suspend fun renderCompositePng(
        layers: List<VfxCompositeLayerEntity>,
        timelineItems: List<VfxTimelineItemEntity>,
        outputFileName: String,
        timeMs: Long = 1200L,
        width: Int = 1280,
        height: Int = 720
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val outFile = File(getVfxRenderDir(), "$outputFileName.png")
            val bmp = composeSceneFrameBitmap(layers, timelineItems, width, height, timeMs)
            FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
            bmp.recycle()
            Result.success(outFile)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    /**
     * Real H.264 MP4 multi-frame sequence render using MediaCodec(video/avc) + MediaMuxer.
     * Never writes fake bytes; fails honestly if AVC encoder is missing or fails to start.
     */
    suspend fun renderCompositeMp4IfSupported(
        layers: List<VfxCompositeLayerEntity>,
        timelineItems: List<VfxTimelineItemEntity>,
        outputFileName: String,
        width: Int = 1280,
        height: Int = 720,
        fps: Int = 24,
        durationMs: Long = 2000L,
        onProgress: suspend (Int) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!isAvcEncoderAvailable()) {
            return@withContext Result.failure(
                IllegalStateException("MediaCodec video/avc encoder is not available in this runtime. Render PNG composite or configure Cloud Render.")
            )
        }
        val outFile = File(getVfxRenderDir(), "$outputFileName.mp4")
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var wroteSample = false
        try {
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
                setInteger(MediaFormat.KEY_BIT_RATE, width * height * 4)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()
            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val totalFrames = ((durationMs * fps) / 1000L).toInt().coerceIn(8, 72)
            val bufferInfo = MediaCodec.BufferInfo()
            var trackIndex = -1
            val yuvBuffer = ByteArray(width * height * 3 / 2)

            for (frameIdx in 0..totalFrames) {
                currentCoroutineContext().ensureActive()
                val isEos = frameIdx == totalFrames
                val inIndex = encoder.dequeueInputBuffer(10_000)
                if (inIndex >= 0) {
                    val inBuf: ByteBuffer? = encoder.getInputBuffer(inIndex)
                    val ptsUs = (frameIdx * 1_000_000L) / fps
                    if (isEos) {
                        encoder.queueInputBuffer(inIndex, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    } else if (inBuf != null) {
                        val tMs = (frameIdx * 1000L) / fps
                        val bmp = composeSceneFrameBitmap(layers, timelineItems, width, height, tMs)
                        encodeBitmapToI420(bmp, width, height, yuvBuffer)
                        bmp.recycle()
                        inBuf.clear()
                        val putLen = min(inBuf.capacity(), yuvBuffer.size)
                        inBuf.put(yuvBuffer, 0, putLen)
                        encoder.queueInputBuffer(inIndex, 0, putLen, ptsUs, 0)
                    }
                }
                var outIndex = encoder.dequeueOutputBuffer(bufferInfo, 10_000)
                while (outIndex >= 0 || outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        if (!muxerStarted) {
                            trackIndex = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    } else if (outIndex >= 0) {
                        val encodedData = encoder.getOutputBuffer(outIndex)
                        if (encodedData != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 &&
                            bufferInfo.size > 0 && muxerStarted && trackIndex >= 0
                        ) {
                            encodedData.position(bufferInfo.offset)
                            encodedData.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                            wroteSample = true
                        }
                        encoder.releaseOutputBuffer(outIndex, false)
                    }
                    outIndex = encoder.dequeueOutputBuffer(bufferInfo, 0)
                }
                onProgress(((frameIdx.toFloat() / totalFrames) * 95f).toInt().coerceIn(5, 95))
            }
            if (!muxerStarted || !outFile.exists() || outFile.length() < 64L) {
                return@withContext Result.failure(IllegalStateException("MediaCodec completed without producing valid MP4 track frames."))
            }
            onProgress(100)
            Result.success(outFile)
        } catch (t: Throwable) {
            outFile.delete()
            Result.failure(t)
        } finally {
            try { encoder?.stop() } catch (_: Throwable) {}
            try { encoder?.release() } catch (_: Throwable) {}
            try { if (muxerStarted && wroteSample) muxer?.stop() } catch (_: Throwable) {}
            try { muxer?.release() } catch (_: Throwable) {}
        }
    }

    fun analyzeCompositedQualityPixels(
        compositeFile: File?,
        overlayAssetFile: File?
    ): VfxPixelQcMetrics {
        if (compositeFile == null || !compositeFile.exists()) {
            return VfxPixelQcMetrics(false, 0, 0, true, false, 0f, 0f)
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
        val bmp = BitmapFactory.decodeFile(compositeFile.absolutePath, opts)
            ?: return VfxPixelQcMetrics(false, 0, 0, true, false, 0f, 0f)
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        bmp.recycle()

        var sumLuma = 0.0
        var sumR = 0.0
        var sumB = 0.0
        var sharpBorderDiffs = 0
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = Color.red(c)
            val g = Color.green(c)
            val b = Color.blue(c)
            val luma = 0.299 * r + 0.587 * g + 0.114 * b
            sumLuma += luma
            sumR += r
            sumB += b
            if (i > 0 && abs(Color.red(pixels[i - 1]) - r) > 120) {
                sharpBorderDiffs++
            }
        }
        val n = pixels.size.coerceAtLeast(1)
        val meanLuma = (sumLuma / n).toFloat()
        val compWarmth = ((sumR - sumB) / n).toFloat()
        val blankFrame = meanLuma < 4.5f
        val boundaryWarning = sharpBorderDiffs.toFloat() / n > 0.14f

        var mismatch = 0f
        if (overlayAssetFile != null && overlayAssetFile.exists()) {
            val ov = BitmapFactory.decodeFile(overlayAssetFile.absolutePath, opts)
            if (ov != null) {
                val op = IntArray(ov.width * ov.height)
                ov.getPixels(op, 0, ov.width, 0, 0, ov.width, ov.height)
                ov.recycle()
                var ovR = 0.0
                var ovB = 0.0
                var alphaCnt = 0
                op.forEach { px ->
                    if (Color.alpha(px) > 40) {
                        ovR += Color.red(px)
                        ovB += Color.blue(px)
                        alphaCnt++
                    }
                }
                if (alphaCnt > 0) {
                    val ovWarmth = ((ovR - ovB) / alphaCnt).toFloat()
                    mismatch = abs(compWarmth - ovWarmth)
                }
            }
        }

        return VfxPixelQcMetrics(
            compositeExists = true,
            width = w * 4,
            height = h * 4,
            blankFrameDetected = blankFrame,
            clippingBoundaryWarning = boundaryWarning,
            colorMismatchDelta = mismatch,
            meanLuma = meanLuma
        )
    }

    private fun applyChromaKeyCutout(src: Bitmap, keyHex: String, tolerance: Float): Bitmap {
        val target = parseHexSafe(keyHex, Color.GREEN)
        val tr = Color.red(target)
        val tg = Color.green(target)
        val tb = Color.blue(target)
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val maxDist = (tolerance.coerceIn(0.05f, 0.8f) * 441.67f)
        for (i in pixels.indices) {
            val c = pixels[i]
            val a = Color.alpha(c)
            if (a == 0) continue
            val r = Color.red(c)
            val g = Color.green(c)
            val b = Color.blue(c)
            val dist = sqrt(((r - tr) * (r - tr) + (g - tg) * (g - tg) + (b - tb) * (b - tb)).toDouble()).toFloat()
            if (dist < maxDist) {
                val factor = ((dist / maxDist) * 255f).toInt().coerceIn(0, 255)
                val newA = (a * factor) / 255
                // Basic green/blue spill suppression
                val cleanG = if (tg > tr && tg > tb) min(g, max(r, b)) else g
                pixels[i] = Color.argb(newA, r, cleanG, b)
            }
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
            it.setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }

    private fun applyMaskShape(src: Bitmap, maskShape: String, feather: Float): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val w = src.width.toFloat()
        val h = src.height.toFloat()
        if (maskShape == "RADIAL_VIGNETTE") {
            val rad = max(w, h) * 0.48f
            val stopInner = (1f - feather.coerceIn(0.05f, 0.9f)).coerceIn(0.05f, 0.95f)
            maskPaint.shader = RadialGradient(
                w * 0.5f, h * 0.5f, rad,
                intArrayOf(Color.WHITE, Color.TRANSPARENT),
                floatArrayOf(stopInner, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(w * 0.5f, h * 0.5f, rad, maskPaint)
        } else {
            val padX = w * 0.1f * feather.coerceIn(0f, 1f)
            val padY = h * 0.1f * feather.coerceIn(0f, 1f)
            maskPaint.color = Color.WHITE
            canvas.drawRoundRect(RectF(padX, padY, w - padX, h - padY), 24f, 24f, maskPaint)
        }
        val transferPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        }
        canvas.drawBitmap(src, 0f, 0f, transferPaint)
        return out
    }

    private fun buildColorCorrectionMatrix(
        exposure: Float,
        contrast: Float,
        saturation: Float,
        temperature: Float
    ): ColorMatrix {
        val cm = ColorMatrix()
        cm.setSaturation(saturation.coerceIn(0f, 2f))
        val c = contrast.coerceIn(0.4f, 2.2f)
        val offset = exposure.coerceIn(-1f, 1f) * 80f + (1f - c) * 128f
        val tempR = 1f + temperature.coerceIn(-0.6f, 0.6f) * 0.25f
        val tempB = 1f - temperature.coerceIn(-0.6f, 0.6f) * 0.25f
        val adjust = ColorMatrix(
            floatArrayOf(
                c * tempR, 0f, 0f, 0f, offset,
                0f, c, 0f, 0f, offset,
                0f, 0f, c * tempB, 0f, offset,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.postConcat(adjust)
        return cm
    }

    private fun createSyntheticLayerProxy(layer: VfxCompositeLayerEntity, width: Int, height: Int): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        if (layer.chromaKeyEnabled) {
            // Draw subject silhouette on green/blue key background to demonstrate real chroma key cutout
            canvas.drawColor(parseHexSafe(layer.chromaKeyColorHex, Color.GREEN))
            paint.color = Color.rgb(220, 195, 165)
            canvas.drawCircle(width * 0.5f, height * 0.4f, min(width, height) * 0.12f, paint)
            canvas.drawRoundRect(
                RectF(width * 0.42f, height * 0.52f, width * 0.58f, height * 0.85f),
                20f, 20f, paint
            )
        } else {
            paint.shader = RadialGradient(
                width * 0.5f, height * 0.5f, min(width, height) * 0.35f,
                Color.argb(180, 0, 229, 255), Color.TRANSPARENT, Shader.TileMode.CLAMP
            )
            canvas.drawCircle(width * 0.5f, height * 0.5f, min(width, height) * 0.35f, paint)
        }
        return bmp
    }

    private fun decodeScaledBitmap(path: String, reqW: Int, reqH: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > reqW * 2 && bounds.outHeight / sample > reqH * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(path, opts)
    }

    private fun encodeBitmapToI420(bitmap: Bitmap, width: Int, height: Int, outYuv: ByteArray) {
        val argb = IntArray(width * height)
        bitmap.getPixels(argb, 0, width, 0, 0, width, height)
        var yIdx = 0
        var uIdx = width * height
        var vIdx = uIdx + (width * height) / 4
        for (j in 0 until height) {
            for (i in 0 until width) {
                val px = argb[j * width + i]
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                outYuv[yIdx++] = y.coerceIn(0, 255).toByte()
                if ((j and 1) == 0 && (i and 1) == 0 && vIdx < outYuv.size) {
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    outYuv[uIdx++] = u.coerceIn(0, 255).toByte()
                    outYuv[vIdx++] = v.coerceIn(0, 255).toByte()
                }
            }
        }
    }

    private fun parseHexSafe(hex: String, fallback: Int): Int {
        return try {
            Color.parseColor(hex.trim())
        } catch (_: Throwable) {
            fallback
        }
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}
