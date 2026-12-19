package com.example.orchestrator25

import android.content.Context
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.StatFs
import com.example.media.export17.Media3MovieComposer
import com.example.util.AppCheckDiagnostics
import com.google.firebase.FirebaseApp
import java.io.File
import java.util.Locale
import kotlin.math.abs

/**
 * Snapshot of real Android device encoding, storage, OS, & Firebase AI Logic capabilities.
 * Never fabricates availability when running on a headless JVM without codecs or FirebaseApp.
 */
data class DeviceMediaCapabilitySnapshot(
    val h264EncoderName: String?,
    val h264IsHardware: Boolean,
    val aacEncoderName: String?,
    val firebaseAppInitialized: Boolean,
    val appCheckProviderInstalled: Boolean,
    val appCheckMode: String,
    val appCheckError: String?,
    val deviceModel: String = "Unknown Android Device",
    val androidOsVersion: String = "Unknown OS",
    val h264HardwareEncoderName: String? = if (h264IsHardware) h264EncoderName else null,
    val h264SoftwareEncoderName: String? = if (!h264IsHardware) h264EncoderName else null,
    val firebaseProjectId: String? = null,
    val imageProviderStatus: String = "Unavailable",
    val availableStorageBytes: Long = -1L,
    val availableStorageLabel: String = "Unavailable"
) {
    val hasH264Encoder: Boolean get() = !h264EncoderName.isNullOrBlank()
    val hasH264HardwareEncoder: Boolean get() = !h264HardwareEncoderName.isNullOrBlank()
    val hasH264SoftwareEncoder: Boolean get() = !h264SoftwareEncoderName.isNullOrBlank()
    val hasAacEncoder: Boolean get() = !aacEncoderName.isNullOrBlank()

    fun summaryLine(): String {
        val h264Label = when {
            hasH264HardwareEncoder && hasH264SoftwareEncoder ->
                "H.264 HW ($h264HardwareEncoderName) + SW ($h264SoftwareEncoderName)"
            hasH264HardwareEncoder -> "H.264 HW ($h264HardwareEncoderName)"
            hasH264SoftwareEncoder -> "H.264 SW ($h264SoftwareEncoderName)"
            else -> "H.264 UNAVAILABLE"
        }
        val aacLabel = aacEncoderName?.let { "AAC ($it)" } ?: "AAC UNAVAILABLE"
        val fbLabel = if (firebaseAppInitialized) {
            if (appCheckProviderInstalled) "Firebase+AppCheck OK ($appCheckMode)"
            else "Firebase OK / AppCheck pending (${appCheckError ?: appCheckMode})"
        } else {
            "FirebaseApp NOT INITIALIZED"
        }
        return "$deviceModel • $androidOsVersion • $h264Label • $aacLabel • $fbLabel • Storage: $availableStorageLabel"
    }
}

/**
 * Truthful on-device inspection of a generated MP4 file using Android MediaExtractor
 * and MediaMetadataRetriever (tracks, codecs, real duration, and A/V sync drift).
 */
data class Mp4MediaVerificationReport(
    val containerValid: Boolean,
    val containerError: String? = null,
    val fileSizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val hasH264VideoTrack: Boolean = false,
    val videoCodecMime: String? = null,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val videoDurationMs: Long = 0L,
    val hasAacAudioTrack: Boolean = false,
    val audioCodecMime: String? = null,
    val audioDurationMs: Long = 0L,
    val avSyncDriftMs: Long? = null,
    val avSyncVerified: Boolean = false,
    val inspectionDetail: String = ""
)

object RealDeviceMp4Verifier {

    /**
     * Resolves either a raw filesystem path or a `file://` URI into a local [File].
     * Prevents false missing-file failures when adapters return `Uri.fromFile(...).toString()`.
     */
    fun resolveLocalFile(uriOrPath: String): File {
        val trimmed = uriOrPath.trim()
        if (trimmed.startsWith("file://", ignoreCase = true)) {
            val parsedPath = runCatching { Uri.parse(trimmed).path }.getOrNull()
            if (!parsedPath.isNullOrBlank()) {
                return File(parsedPath)
            }
        }
        return File(trimmed)
    }

    fun isSoftwareCodecName(codecName: String): Boolean {
        val lower = codecName.lowercase(Locale.ROOT)
        return lower.startsWith("omx.google.") ||
            lower.startsWith("c2.android.") ||
            lower.contains(".sw.") ||
            lower.contains("software")
    }

    fun formatStorageBytes(bytes: Long): String {
        if (bytes < 0L) return "Unavailable"
        val gb = bytes / (1024.0 * 1024.0 * 1024.0)
        return if (gb >= 1.0) {
            String.format(Locale.US, "%.2f GB free", gb)
        } else {
            val mb = bytes / (1024.0 * 1024.0)
            String.format(Locale.US, "%.1f MB free", mb)
        }
    }

    fun inspectDeviceCapabilities(
        context: Context,
        approvedGalleryImagesCount: Int = 0
    ): DeviceMediaCapabilitySnapshot {
        var h264HwName: String? = null
        var h264SwName: String? = null
        var aacName: String? = null

        runCatching {
            val allCodecs = MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos
            val h264Encoders = allCodecs.filter { info ->
                info.isEncoder && info.supportedTypes.any { it.equals("video/avc", ignoreCase = true) }
            }
            for (info in h264Encoders) {
                val isSw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    runCatching { info.isSoftwareOnly }.getOrDefault(isSoftwareCodecName(info.name))
                } else {
                    isSoftwareCodecName(info.name)
                }
                if (isSw) {
                    if (h264SwName == null) h264SwName = info.name
                } else {
                    if (h264HwName == null) h264HwName = info.name
                }
            }

            val bestAac = allCodecs.firstOrNull { info ->
                info.isEncoder && info.supportedTypes.any { it.equals("audio/mp4a-latm", ignoreCase = true) }
            }
            aacName = bestAac?.name
        }

        val bestH264Name = h264HwName ?: h264SwName
        val bestH264IsHw = h264HwName != null

        val firebaseApps = runCatching { FirebaseApp.getApps(context) }.getOrDefault(emptyList())
        val firebaseInitialized = firebaseApps.isNotEmpty()
        val firebaseProjectId = runCatching { firebaseApps.firstOrNull()?.options?.projectId }.getOrNull()
        val appCheck = AppCheckDiagnostics.snapshot()

        val manufacturer = Build.MANUFACTURER?.trim().orEmpty()
        val model = Build.MODEL?.trim().orEmpty()
        val deviceModel = when {
            manufacturer.isNotBlank() && model.isNotBlank() -> {
                if (model.startsWith(manufacturer, ignoreCase = true)) model else "$manufacturer $model"
            }
            model.isNotBlank() -> model
            else -> "Unknown Android Device"
        }
        val release = Build.VERSION.RELEASE?.trim().takeIf { !it.isNullOrBlank() } ?: "Unknown"
        val androidOsVersion = "Android $release (API ${Build.VERSION.SDK_INT})"

        val availableBytes = runCatching {
            val stat = StatFs(context.filesDir.absolutePath)
            stat.availableBytes
        }.getOrDefault(-1L)

        val imageProviderStatus = buildString {
            if (firebaseInitialized) {
                append("Firebase AI Logic (gemini-nano-banana-2.1) configured")
                if (!appCheck.providerInstalled) {
                    append(" • App Check pending")
                }
            } else {
                append("Firebase Image AI unavailable")
            }
            append(
                if (approvedGalleryImagesCount > 0) {
                    " • Gallery Fallback Ready ($approvedGalleryImagesCount image(s))"
                } else {
                    " • Gallery Fallback: 0 selected"
                }
            )
        }

        return DeviceMediaCapabilitySnapshot(
            h264EncoderName = bestH264Name,
            h264IsHardware = bestH264IsHw,
            aacEncoderName = aacName,
            firebaseAppInitialized = firebaseInitialized,
            appCheckProviderInstalled = appCheck.providerInstalled,
            appCheckMode = appCheck.providerMode,
            appCheckError = appCheck.initError,
            deviceModel = deviceModel,
            androidOsVersion = androidOsVersion,
            h264HardwareEncoderName = h264HwName,
            h264SoftwareEncoderName = h264SwName,
            firebaseProjectId = firebaseProjectId,
            imageProviderStatus = imageProviderStatus,
            availableStorageBytes = availableBytes,
            availableStorageLabel = formatStorageBytes(availableBytes)
        )
    }

    /**
     * Inspects a rendered MP4 on disk for ISO-BMFF validity, H.264 video track, AAC audio track,
     * actual duration, and audio-video synchronization drift.
     */
    fun inspectRenderedMp4(
        mp4File: File,
        audioExpected: Boolean = true
    ): Mp4MediaVerificationReport {
        val containerErr = Media3MovieComposer.verifyGeneratedMp4File(mp4File)
        if (containerErr != null) {
            return Mp4MediaVerificationReport(
                containerValid = false,
                containerError = containerErr,
                fileSizeBytes = if (mp4File.exists()) mp4File.length() else 0L,
                inspectionDetail = "Container check failed: $containerErr"
            )
        }

        var hasH264 = false
        var videoMime: String? = null
        var width = 0
        var height = 0
        var videoDurMs = 0L
        var hasAac = false
        var audioMime: String? = null
        var audioDurMs = 0L
        var retrieverDurMs = 0L

        val extractor = MediaExtractor()
        runCatching {
            extractor.setDataSource(mp4File.absolutePath)
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                val durUs = if (fmt.containsKey(MediaFormat.KEY_DURATION)) {
                    runCatching { fmt.getLong(MediaFormat.KEY_DURATION) }.getOrDefault(0L)
                } else 0L
                val durMs = durUs / 1000L
                when {
                    mime.startsWith("video/", ignoreCase = true) -> {
                        videoMime = mime
                        hasH264 = mime.equals("video/avc", ignoreCase = true)
                        width = if (fmt.containsKey(MediaFormat.KEY_WIDTH)) fmt.getInteger(MediaFormat.KEY_WIDTH) else 0
                        height = if (fmt.containsKey(MediaFormat.KEY_HEIGHT)) fmt.getInteger(MediaFormat.KEY_HEIGHT) else 0
                        videoDurMs = durMs
                    }
                    mime.startsWith("audio/", ignoreCase = true) -> {
                        audioMime = mime
                        hasAac = mime.equals("audio/mp4a-latm", ignoreCase = true)
                        audioDurMs = durMs
                    }
                }
            }
        }
        runCatching { extractor.release() }

        val retriever = MediaMetadataRetriever()
        runCatching {
            retriever.setDataSource(mp4File.absolutePath)
            retrieverDurMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            if (width == 0) {
                width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    ?.toIntOrNull() ?: 0
            }
            if (height == 0) {
                height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    ?.toIntOrNull() ?: 0
            }
        }
        runCatching { retriever.release() }

        val effectiveDurationMs = maxOf(retrieverDurMs, videoDurMs, audioDurMs)
        val driftMs: Long? = if (videoDurMs > 0L && audioDurMs > 0L) abs(videoDurMs - audioDurMs) else null
        val avSyncOk = when {
            !audioExpected -> hasH264 && effectiveDurationMs > 0L
            driftMs != null -> driftMs <= 2_000L
            else -> false
        }

        val detail = buildString {
            append("MP4 ${mp4File.length()} bytes")
            if (effectiveDurationMs > 0L) append(" • Duration=${"%.1f".format(Locale.US, effectiveDurationMs / 1000.0)}s")
            append(" • Video=${videoMime ?: "uninspected"}")
            if (width > 0 && height > 0) append(" (${width}x$height)")
            append(" • Audio=${audioMime ?: "none"}")
            if (driftMs != null) append(" • A/V Drift=${driftMs}ms")
        }

        return Mp4MediaVerificationReport(
            containerValid = true,
            fileSizeBytes = mp4File.length(),
            durationMs = effectiveDurationMs,
            hasH264VideoTrack = hasH264,
            videoCodecMime = videoMime,
            videoWidth = width,
            videoHeight = height,
            videoDurationMs = videoDurMs,
            hasAacAudioTrack = hasAac,
            audioCodecMime = audioMime,
            audioDurationMs = audioDurMs,
            avSyncDriftMs = driftMs,
            avSyncVerified = avSyncOk,
            inspectionDetail = detail
        )
    }
}
