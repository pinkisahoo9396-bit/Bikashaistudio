package com.example.movietransform73

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import kotlin.math.abs

/**
 * Genuine on-device video importer and movie intelligence analyzer using
 * Android MediaMetadataRetriever and MediaExtractor.
 *
 * - Copies imported videos into app-private storage without modifying the original file.
 * - Rejects path traversal and non-MP4/MOV/video inputs.
 * - Computes SHA-256 integrity hash, codec metadata, duration, dimensions, bitrate, and audio info.
 * - Detects scene cuts via real luminance/color sampling (falling back to sync-sample segmentation
 *   when frame decoding is unavailable in headless JVM/test runtimes).
 */
class MovieIntelligenceAnalyzer {

    companion object {
        private val SUPPORTED_EXTENSIONS = setOf("mp4", "mov", "m4v", "mkv", "webm", "3gp")
        private const val MAX_SAMPLE_FRAMES = 24
        private const val MAX_COPY_BYTES = 1024L * 1024L * 1024L // 1 GB safety guard
    }

    suspend fun importAndPreserveOriginal(
        context: Context,
        sourceUri: Uri,
        projectId: String
    ): Result<MovieMediaInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val resolvedName = queryDisplayName(context, sourceUri)
                ?: "movie_${System.currentTimeMillis()}.mp4"
            val sanitizedName = sanitizeFileName(resolvedName)
            val ext = sanitizedName.substringAfterLast('.', "").lowercase()
            val resolvedMime = resolver.getType(sourceUri).orEmpty()

            val mimeOk = resolvedMime.startsWith("video/") || ext in SUPPORTED_EXTENSIONS
            require(mimeOk) { "Unsupported file format ($resolvedMime / .$ext). Pick MP4, MOV, or a supported video file." }

            val originalsDir = File(context.filesDir, "movie_transformation_studio/originals/$projectId")
            originalsDir.mkdirs()
            val preservedFile = File(originalsDir, "original_$sanitizedName")

            var totalBytes = 0L
            resolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(preservedFile).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        require(totalBytes <= MAX_COPY_BYTES) {
                            "Video exceeds 1 GB local import limit. Trim or split into scenes before importing."
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: error("Unable to open selected video stream.")

            require(preservedFile.exists() && preservedFile.length() > 0L) {
                "Imported movie file is empty."
            }

            inspectLocalFile(
                file = preservedFile,
                sourceUriString = sourceUri.toString(),
                displayName = sanitizedName,
                mimeType = resolvedMime.ifBlank { guessMime(ext) }
            )
        }
    }

    suspend fun inspectLocalFile(
        file: File,
        sourceUriString: String = file.toURI().toString(),
        displayName: String = file.name,
        mimeType: String = guessMime(file.extension.lowercase())
    ): MovieMediaInfo = withContext(Dispatchers.IO) {
        require(file.exists() && file.length() > 0L) { "Movie file does not exist or is empty: ${file.name}" }

        val sha256 = computeSha256(file)
        var durationMs = 0L
        var width = 0
        var height = 0
        var rotation = 0
        var bitrate = 0L
        var videoCodec = "unknown"
        var audioCodec = "none"
        var sampleRate = 0
        var channels = 0
        var hasVideo = false
        var hasAudio = false

        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(file.absolutePath)
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val trackMime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (trackMime.startsWith("video/") && !hasVideo) {
                    hasVideo = true
                    videoCodec = trackMime
                    width = format.getIntOrDefault(MediaFormat.KEY_WIDTH, 0)
                    height = format.getIntOrDefault(MediaFormat.KEY_HEIGHT, 0)
                    val trackDurUs = format.getLongOrDefault(MediaFormat.KEY_DURATION, 0L)
                    if (trackDurUs > 0L) durationMs = maxOf(durationMs, trackDurUs / 1000L)
                } else if (trackMime.startsWith("audio/") && !hasAudio) {
                    hasAudio = true
                    audioCodec = trackMime
                    sampleRate = format.getIntOrDefault(MediaFormat.KEY_SAMPLE_RATE, 0)
                    channels = format.getIntOrDefault(MediaFormat.KEY_CHANNEL_COUNT, 0)
                    val trackDurUs = format.getLongOrDefault(MediaFormat.KEY_DURATION, 0L)
                    if (trackDurUs > 0L) durationMs = maxOf(durationMs, trackDurUs / 1000L)
                }
            }
        } catch (_: Throwable) {
            // Fall back to MP4 container header inspection on runtimes without native MediaExtractor.
        } finally {
            runCatching { extractor.release() }
        }

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: durationMs
            width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: width
            height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: height
            rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull() ?: rotation
            bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                ?.toLongOrNull() ?: bitrate
            if (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes") {
                hasVideo = true
            }
            if (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes") {
                hasAudio = true
            }
        } catch (_: Throwable) {
            // Continue with extractor / container fallback metadata.
        } finally {
            runCatching { retriever.release() }
        }

        // Pure-JVM MP4 container verification fallback (useful in Robolectric unit tests).
        val mp4ContainerValid = hasMp4FtypBox(file)
        if (!hasVideo && mp4ContainerValid) {
            hasVideo = true
            if (videoCodec == "unknown") videoCodec = "video/mp4 (ISO-BMFF detected)"
        }
        if (durationMs <= 0L && mp4ContainerValid) {
            durationMs = parseMp4MvhdDurationMs(file)
        }
        if (bitrate <= 0L && durationMs > 0L) {
            bitrate = (file.length() * 8L * 1000L) / durationMs
        }

        MovieMediaInfo(
            sourceUri = sourceUriString,
            originalCopyPath = file.absolutePath,
            fileName = displayName,
            mimeType = mimeType,
            fileSizeBytes = file.length(),
            sha256 = sha256,
            durationMs = durationMs,
            width = width,
            height = height,
            rotationDegrees = rotation,
            bitrateBps = bitrate,
            videoCodec = videoCodec,
            audioCodec = audioCodec,
            audioSampleRateHz = sampleRate,
            audioChannelCount = channels,
            hasVideoTrack = hasVideo,
            hasAudioTrack = hasAudio
        )
    }

    suspend fun analyzeScenes(mediaInfo: MovieMediaInfo): List<DetectedScene> = withContext(Dispatchers.IO) {
        val file = File(mediaInfo.originalCopyPath)
        val totalMs = mediaInfo.durationMs.coerceAtLeast(1000L)
        if (!file.exists()) return@withContext emptyList()

        // 1. Try real frame luminance-delta scene cut detection via MediaMetadataRetriever.
        val frameBased = runCatching { detectScenesViaFrames(file, totalMs) }.getOrDefault(emptyList())
        if (frameBased.isNotEmpty()) return@withContext frameBased

        // 2. Fall back to MediaExtractor sync-sample keyframe segmentation when frames are unavailable.
        val keyframeBased = runCatching { detectScenesViaSyncSamples(file, totalMs) }.getOrDefault(emptyList())
        if (keyframeBased.isNotEmpty()) return@withContext keyframeBased

        // 3. Honest fallback: container time-window segmentation clearly tagged as time-segmented.
        segmentByDuration(totalMs)
    }

    /**
     * Extracts the original audio track into a standalone `.m4a` file using zero-transcode
     * Android [MediaExtractor] + [android.media.MediaMuxer] stream copy. Original movie stays untouched.
     */
    suspend fun extractAudioTrackToM4a(
        context: Context,
        mediaInfo: MovieMediaInfo,
        projectId: String
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val source = File(mediaInfo.originalCopyPath)
            require(source.exists() && source.length() > 0L) { "Source movie missing." }
            require(mediaInfo.hasAudioTrack) { "Imported movie contains no audio track to extract." }

            val outDir = File(context.filesDir, "movie_transformation_studio/extracted_audio/$projectId").apply {
                mkdirs()
            }
            val outFile = File(outDir, "original_audio_${System.currentTimeMillis()}.m4a")
            val extractor = MediaExtractor()
            var muxer: android.media.MediaMuxer? = null
            try {
                extractor.setDataSource(source.absolutePath)
                var audioTrackIndex = -1
                var audioFormat: MediaFormat? = null
                for (i in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(i)
                    val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                    if (mime.startsWith("audio/")) {
                        audioTrackIndex = i
                        audioFormat = format
                        break
                    }
                }
                require(audioTrackIndex >= 0 && audioFormat != null) {
                    "No selectable audio track found in movie container."
                }
                extractor.selectTrack(audioTrackIndex)
                muxer = android.media.MediaMuxer(
                    outFile.absolutePath,
                    android.media.MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
                )
                val dstTrack = muxer.addTrack(audioFormat)
                muxer.start()

                val buffer = java.nio.ByteBuffer.allocate(256 * 1024)
                val info = android.media.MediaCodec.BufferInfo()
                while (true) {
                    info.offset = 0
                    info.size = extractor.readSampleData(buffer, 0)
                    if (info.size < 0) break
                    info.presentationTimeUs = extractor.sampleTime.coerceAtLeast(0L)
                    info.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                        android.media.MediaCodec.BUFFER_FLAG_SYNC_FRAME
                    } else 0
                    muxer.writeSampleData(dstTrack, buffer, info)
                    if (!extractor.advance()) break
                }
            } finally {
                runCatching { muxer?.stop() }
                runCatching { muxer?.release() }
                runCatching { extractor.release() }
            }
            require(outFile.exists() && outFile.length() > 0L) { "Extracted audio file is empty." }
            outFile
        }
    }

    private fun detectScenesViaFrames(file: File, totalMs: Long): List<DetectedScene> {
        val retriever = MediaMetadataRetriever()
        val samples = mutableListOf<Triple<Long, Float, IntArray>>()
        try {
            retriever.setDataSource(file.absolutePath)
            val count = (totalMs / 2500L).toInt().coerceIn(4, MAX_SAMPLE_FRAMES)
            val stepMs = totalMs / count
            for (i in 0 until count) {
                val tsMs = (i * stepMs).coerceAtMost(totalMs - 1)
                val frame = retriever.getFrameAtTime(tsMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: continue
                val (luma, rgbAvg) = computeLuminanceAndRgb(frame)
                samples += Triple(tsMs, luma, rgbAvg)
                frame.recycle()
            }
        } finally {
            runCatching { retriever.release() }
        }

        if (samples.size < 2) return emptyList()

        val cuts = mutableListOf(0L)
        for (i in 1 until samples.size) {
            val prev = samples[i - 1]
            val curr = samples[i]
            val lumaDelta = abs(curr.second - prev.second)
            val rgbDelta = (
                abs(curr.third[0] - prev.third[0]) +
                    abs(curr.third[1] - prev.third[1]) +
                    abs(curr.third[2] - prev.third[2])
                ) / (3f * 255f)
            if ((lumaDelta > 0.16f || rgbDelta > 0.18f) && curr.first - cuts.last() >= 2000L) {
                cuts += curr.first
            }
        }

        return cuts.mapIndexed { idx, start ->
            val end = if (idx < cuts.lastIndex) cuts[idx + 1] else totalMs
            val midTs = (start + end) / 2
            val nearest = samples.minByOrNull { abs(it.first - midTs) }
            val luma = nearest?.second ?: 0.5f
            val lighting = when {
                luma < 0.25f -> "Low-key / Night"
                luma < 0.55f -> "Balanced / Dramatic"
                else -> "High-key / Daylight"
            }
            DetectedScene(
                sceneNumber = idx + 1,
                title = "Scene ${idx + 1}",
                startMs = start,
                endMs = end,
                confidenceScore = 0.84f,
                detectionMethod = "FRAME_LUMA_HISTOGRAM",
                lightingSummary = lighting,
                averageLuminance = luma
            )
        }
    }

    private fun detectScenesViaSyncSamples(file: File, totalMs: Long): List<DetectedScene> {
        val extractor = MediaExtractor()
        val syncTimestampsMs = mutableListOf<Long>()
        try {
            extractor.setDataSource(file.absolutePath)
            var videoTrack = -1
            for (i in 0 until extractor.trackCount) {
                val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("video/")) {
                    videoTrack = i
                    break
                }
            }
            if (videoTrack < 0) return emptyList()
            extractor.selectTrack(videoTrack)
            var safetyCounter = 0
            while (safetyCounter < 2000) {
                safetyCounter++
                val flags = extractor.sampleFlags
                val tsUs = extractor.sampleTime
                if (tsUs < 0L) break
                if ((flags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    val tsMs = tsUs / 1000L
                    if (syncTimestampsMs.isEmpty() || tsMs - syncTimestampsMs.last() >= 3500L) {
                        syncTimestampsMs += tsMs
                    }
                }
                if (!extractor.advance()) break
            }
        } finally {
            runCatching { extractor.release() }
        }

        if (syncTimestampsMs.isEmpty()) return emptyList()
        if (syncTimestampsMs.first() > 0L) syncTimestampsMs.add(0, 0L)
        val limited = syncTimestampsMs.take(12)
        return limited.mapIndexed { idx, start ->
            val end = if (idx < limited.lastIndex) limited[idx + 1] else totalMs
            DetectedScene(
                sceneNumber = idx + 1,
                title = "Scene ${idx + 1}",
                startMs = start,
                endMs = end.coerceAtLeast(start + 1L),
                confidenceScore = 0.65f,
                detectionMethod = "MEDIA_EXTRACTOR_KEYFRAME",
                lightingSummary = "Pending device frame decode"
            )
        }
    }

    private fun segmentByDuration(totalMs: Long): List<DetectedScene> {
        val targetSegments = when {
            totalMs <= 12_000L -> 2
            totalMs <= 45_000L -> 4
            else -> 6
        }
        val segmentLen = (totalMs / targetSegments).coerceAtLeast(1000L)
        return (0 until targetSegments).map { idx ->
            val start = idx * segmentLen
            val end = if (idx == targetSegments - 1) totalMs else (start + segmentLen).coerceAtMost(totalMs)
            DetectedScene(
                sceneNumber = idx + 1,
                title = "Scene ${idx + 1}",
                startMs = start,
                endMs = end,
                confidenceScore = 0.40f,
                detectionMethod = "TIME_WINDOW_FALLBACK",
                lightingSummary = "Run on Android device for frame analysis"
            )
        }
    }

    private fun computeLuminanceAndRgb(bitmap: Bitmap): Pair<Float, IntArray> {
        val scaled = Bitmap.createScaledBitmap(bitmap, 16, 16, true)
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        val total = 16 * 16
        for (y in 0 until 16) {
            for (x in 0 until 16) {
                val p = scaled.getPixel(x, y)
                rSum += (p shr 16) and 0xFF
                gSum += (p shr 8) and 0xFF
                bSum += p and 0xFF
            }
        }
        if (scaled !== bitmap) scaled.recycle()
        val r = (rSum / total).toInt()
        val g = (gSum / total).toInt()
        val b = (bSum / total).toInt()
        val luma = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
        return luma to intArrayOf(r, g, b)
    }

    fun hasMp4FtypBox(file: File): Boolean {
        if (!file.exists() || file.length() < 12L) return false
        return runCatching {
            FileInputStream(file).use { fis ->
                val header = ByteArray(12)
                val read = fis.read(header)
                read >= 8 &&
                    header[4] == 'f'.code.toByte() &&
                    header[5] == 't'.code.toByte() &&
                    header[6] == 'y'.code.toByte() &&
                    header[7] == 'p'.code.toByte()
            }
        }.getOrDefault(false)
    }

    /**
     * Reads MP4 `mvhd` atom duration directly when native MediaMetadataRetriever is unavailable.
     */
    fun parseMp4MvhdDurationMs(file: File): Long {
        if (!file.exists() || file.length() < 32L) return 0L
        return runCatching {
            val bytes = FileInputStream(file).use { fis ->
                val limit = minOf(file.length(), 2L * 1024L * 1024L).toInt()
                val buf = ByteArray(limit)
                val read = fis.read(buf)
                if (read > 0) buf.copyOf(read) else ByteArray(0)
            }
            val needle = byteArrayOf('m'.code.toByte(), 'v'.code.toByte(), 'h'.code.toByte(), 'd'.code.toByte())
            var idx = indexOf(bytes, needle, 0)
            while (idx >= 0 && idx + 24 < bytes.size) {
                val version = bytes[idx + 4].toInt() and 0xFF
                if (version == 0 && idx + 24 <= bytes.size) {
                    val timescale = readUInt32(bytes, idx + 16)
                    val duration = readUInt32(bytes, idx + 20)
                    if (timescale > 0L) return@runCatching (duration * 1000L) / timescale
                } else if (version == 1 && idx + 36 <= bytes.size) {
                    val timescale = readUInt32(bytes, idx + 24)
                    val duration = readUInt64(bytes, idx + 28)
                    if (timescale > 0L && duration > 0L) return@runCatching (duration * 1000L) / timescale
                }
                idx = indexOf(bytes, needle, idx + 4)
            }
            0L
        }.getOrDefault(0L)
    }

    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    private fun sanitizeFileName(raw: String): String {
        val stripped = raw.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .replace(Regex("\\.{2,}"), "_")
            .trim('_')
        return stripped.ifBlank { "movie_${System.currentTimeMillis()}.mp4" }
    }

    private fun guessMime(ext: String): String = when (ext) {
        "mov" -> "video/quicktime"
        "mkv" -> "video/x-matroska"
        "webm" -> "video/webm"
        "3gp" -> "video/3gpp"
        else -> "video/mp4"
    }

    private fun indexOf(haystack: ByteArray, needle: ByteArray, startIndex: Int): Int {
        outer@ for (i in startIndex..(haystack.size - needle.size)) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return i
        }
        return -1
    }

    private fun readUInt32(bytes: ByteArray, offset: Int): Long {
        return ((bytes[offset].toLong() and 0xFF) shl 24) or
            ((bytes[offset + 1].toLong() and 0xFF) shl 16) or
            ((bytes[offset + 2].toLong() and 0xFF) shl 8) or
            (bytes[offset + 3].toLong() and 0xFF)
    }

    private fun readUInt64(bytes: ByteArray, offset: Int): Long {
        return (readUInt32(bytes, offset) shl 32) or readUInt32(bytes, offset + 4)
    }

    private fun MediaFormat.getIntOrDefault(key: String, defaultValue: Int): Int =
        if (containsKey(key)) getInteger(key) else defaultValue

    private fun MediaFormat.getLongOrDefault(key: String, defaultValue: Long): Long =
        if (containsKey(key)) getLong(key) else defaultValue
}
