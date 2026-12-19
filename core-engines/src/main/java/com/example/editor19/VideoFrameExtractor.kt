package com.example.editor19

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Extracted video or still frame metadata returned by [VideoFrameExtractor].
 */
data class ExtractedVideoFrame(
    val bitmap: Bitmap,
    val sourceUri: Uri,
    val isVideo: Boolean,
    val durationMs: Long,
    val timestampMs: Long,
    val sourceLabel: String
)

/**
 * Zero-permission media frame loader built for Android Photo Picker (`PickVisualMedia`) URIs
 * and local studio project files. Uses [MediaMetadataRetriever] for video frames and
 * downscaled [BitmapFactory] decoding for image frames.
 */
object VideoFrameExtractor {

    suspend fun extractFrameFromUri(
        context: Context,
        uri: Uri,
        timestampMs: Long = 0L,
        maxDimensionPx: Int = 1280
    ): Result<ExtractedVideoFrame> = withContext(Dispatchers.IO) {
        try {
            val mimeType = context.contentResolver.getType(uri).orEmpty().lowercase()
            val pathLower = uri.toString().lowercase()
            val isVideo = mimeType.startsWith("video/") ||
                pathLower.endsWith(".mp4") ||
                pathLower.endsWith(".mov") ||
                pathLower.endsWith(".mkv") ||
                pathLower.endsWith(".webm")

            if (isVideo) {
                extractVideoFrameInternal(context, uri, timestampMs, maxDimensionPx)
            } else {
                extractImageFrameInternal(context, uri, maxDimensionPx)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun extractFrameFromLocalPath(
        path: String,
        timestampMs: Long = 0L,
        maxDimensionPx: Int = 1280
    ): Result<ExtractedVideoFrame> = withContext(Dispatchers.IO) {
        try {
            val file = File(path)
            if (!file.exists()) {
                return@withContext Result.failure(IllegalArgumentException("Studio asset file not found: $path"))
            }
            val lower = file.name.lowercase()
            val isVideo = lower.endsWith(".mp4") || lower.endsWith(".mov") || lower.endsWith(".mkv") || lower.endsWith(".webm")
            if (isVideo) {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(file.absolutePath)
                    val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                    val clampedTs = if (durationMs > 0L) timestampMs.coerceIn(0L, durationMs) else 0L
                    val raw = retriever.getFrameAtTime(
                        clampedTs * 1000L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                    ) ?: throw IllegalStateException("Could not decode a frame from this video.")
                    val scaled = scaleDownIfNeeded(raw, maxDimensionPx)
                    if (scaled !== raw) raw.recycle()
                    Result.success(
                        ExtractedVideoFrame(
                            bitmap = scaled,
                            sourceUri = Uri.fromFile(file),
                            isVideo = true,
                            durationMs = durationMs,
                            timestampMs = clampedTs,
                            sourceLabel = file.name
                        )
                    )
                } finally {
                    runCatching { retriever.release() }
                }
            } else {
                val decoded = decodeSampledFile(file.absolutePath, maxDimensionPx)
                    ?: throw IllegalStateException("Could not decode image file: ${file.name}")
                Result.success(
                    ExtractedVideoFrame(
                        bitmap = decoded,
                        sourceUri = Uri.fromFile(file),
                        isVideo = false,
                        durationMs = 0L,
                        timestampMs = 0L,
                        sourceLabel = file.name
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun extractVideoFrameInternal(
        context: Context,
        uri: Uri,
        timestampMs: Long,
        maxDimensionPx: Int
    ): Result<ExtractedVideoFrame> {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
            val clampedTs = if (durationMs > 0L) timestampMs.coerceIn(0L, durationMs) else 0L
            val rawFrame = retriever.getFrameAtTime(
                clampedTs * 1000L,
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC
            ) ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: throw IllegalStateException("Unable to extract a video frame from the selected media.")

            val scaled = scaleDownIfNeeded(rawFrame, maxDimensionPx)
            if (scaled !== rawFrame) rawFrame.recycle()

            Result.success(
                ExtractedVideoFrame(
                    bitmap = scaled,
                    sourceUri = uri,
                    isVideo = true,
                    durationMs = durationMs,
                    timestampMs = clampedTs,
                    sourceLabel = uri.lastPathSegment?.substringAfterLast('/') ?: "Selected Video"
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun extractImageFrameInternal(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int
    ): Result<ExtractedVideoFrame> {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimensionPx)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: throw IllegalStateException("Unable to decode image frame from selected media.")

            val scaled = scaleDownIfNeeded(decoded, maxDimensionPx)
            if (scaled !== decoded) decoded.recycle()

            Result.success(
                ExtractedVideoFrame(
                    bitmap = scaled,
                    sourceUri = uri,
                    isVideo = false,
                    durationMs = 0L,
                    timestampMs = 0L,
                    sourceLabel = uri.lastPathSegment?.substringAfterLast('/') ?: "Selected Frame"
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun decodeSampledFile(path: String, maxDimensionPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimensionPx)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(path, opts) ?: return null
        val scaled = scaleDownIfNeeded(decoded, maxDimensionPx)
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        var w = width
        var h = height
        while (max(w, h) > maxDim * 2) {
            sample *= 2
            w /= 2
            h /= 2
        }
        return sample.coerceAtLeast(1)
    }

    private fun scaleDownIfNeeded(source: Bitmap, maxDim: Int): Bitmap {
        val longest = max(source.width, source.height)
        if (longest <= maxDim || longest <= 0) return source
        val scale = maxDim.toFloat() / longest.toFloat()
        val targetW = (source.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (source.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }
}
