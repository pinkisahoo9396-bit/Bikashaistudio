package com.example.media.export17

import java.util.UUID

/**
 * Supported MP4 export resolution tiers for the Phase 17 Supreme Export & Render Engine.
 */
enum class ExportResolution(
    val width: Int,
    val height: Int,
    val defaultBitrateBps: Int,
    val displayLabel: String,
    val shortLabel: String,
    val codecProfileHint: String
) {
    HD_720P(
        width = 1280,
        height = 720,
        defaultBitrateBps = 6_000_000,
        displayLabel = "720p HD (1280×720)",
        shortLabel = "720p",
        codecProfileHint = "H.264 High • 6 Mbps • Fast Render"
    ),
    FHD_1080P(
        width = 1920,
        height = 1080,
        defaultBitrateBps = 12_000_000,
        displayLabel = "1080p Full HD (1920×1080)",
        shortLabel = "1080p",
        codecProfileHint = "H.264 Cinema Master • 12 Mbps"
    ),
    UHD_4K(
        width = 3840,
        height = 2160,
        defaultBitrateBps = 35_000_000,
        displayLabel = "4K Ultra HD (3840×2160)",
        shortLabel = "4K",
        codecProfileHint = "H.264/HEVC Mastering • 35 Mbps"
    );

    companion object {
        fun fromLabel(raw: String?): ExportResolution {
            val normalized = raw?.uppercase().orEmpty()
            return when {
                normalized.contains("4K") || normalized.contains("2160") || normalized.contains("3840") -> UHD_4K
                normalized.contains("720") -> HD_720P
                else -> FHD_1080P
            }
        }
    }
}

/**
 * Individual scene video clip participating in multi-scene MP4 merging.
 */
data class SceneVideoClip(
    val clipId: String = UUID.randomUUID().toString(),
    val sceneNumber: Int,
    val title: String,
    val sourceUriOrPath: String,
    val durationMs: Long = 0L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long? = null,
    val isFromProjectScene: Boolean = false
)

/**
 * Synchronization configuration for Hindi dialogue or Background Music (BGM) tracks.
 */
data class AudioSyncConfig(
    val trackUriOrPath: String? = null,
    val trackLabel: String = "",
    val languageCode: String = "hi-IN",
    val syncOffsetMs: Long = 0L,
    val volume: Float = 1.0f,
    val autoDucking: Boolean = false,
    val enabled: Boolean = true
) {
    val hasSource: Boolean
        get() = enabled && !trackUriOrPath.isNullOrBlank()
}

/**
 * Lifecycle state of an export job in the Phase 17 rendering queue.
 * COMPLETED is strictly guarded and only emitted after real MP4 verification on disk.
 */
enum class SupremeExportStatus {
    QUEUED,
    PREPARING,
    MERGING_SCENES,
    SYNCING_AUDIO,
    ENCODING_MP4,
    VERIFYING_MP4,
    SAVING_TO_GALLERY,
    COMPLETED,
    FAILED,
    CANCELLED;

    val isTerminal: Boolean
        get() = this == COMPLETED || this == FAILED || this == CANCELLED

    val isActive: Boolean
        get() = this == PREPARING ||
            this == MERGING_SCENES ||
            this == SYNCING_AUDIO ||
            this == ENCODING_MP4 ||
            this == VERIFYING_MP4 ||
            this == SAVING_TO_GALLERY
}

/**
 * Complete specification for a single movie export job.
 */
data class SupremeExportRequest(
    val jobId: String = "exp17-${UUID.randomUUID().toString().take(8)}",
    val projectId: String,
    val projectTitle: String,
    val outputFileName: String,
    val resolution: ExportResolution = ExportResolution.FHD_1080P,
    val fps: Int = 24,
    val bitrateBps: Int = resolution.defaultBitrateBps,
    val sceneClips: List<SceneVideoClip> = emptyList(),
    val hindiDialogueSync: AudioSyncConfig = AudioSyncConfig(
        trackLabel = "Hindi Dialogue Track",
        languageCode = "hi-IN",
        volume = 1.0f,
        enabled = true
    ),
    val bgmSync: AudioSyncConfig = AudioSyncConfig(
        trackLabel = "Background Music (BGM)",
        languageCode = "und",
        volume = 0.35f,
        autoDucking = true,
        enabled = true
    ),
    val includeTitleCard: Boolean = true,
    val includeCensorCard: Boolean = true,
    val includeSubtitles: Boolean = true,
    val includeCredits: Boolean = true,
    val autoSaveToGallery: Boolean = false,
    val externalVideoProviderId: String? = null
)

/**
 * Live state of a queued, active, completed, failed, or cancelled export job.
 */
data class SupremeRenderJobState(
    val request: SupremeExportRequest,
    val status: SupremeExportStatus = SupremeExportStatus.QUEUED,
    val progressPercent: Int = 0,
    val stageMessage: String = "Waiting in render queue...",
    val outputFilePath: String? = null,
    val outputFileSizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val verifiedRealMp4: Boolean = false,
    val galleryUri: String? = null,
    val gallerySaved: Boolean = false,
    val engineUsed: String = "Media3 / MediaCodec",
    val errorCode: String? = null,
    val errorMessage: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val startedAtMs: Long? = null,
    val completedAtMs: Long? = null,
    val retryCount: Int = 0
)

/**
 * Structured error log entry recorded for diagnostics and downloadable error reports.
 */
data class ExportErrorLogEntry(
    val logId: String = "err-${UUID.randomUUID().toString().take(8)}",
    val timestampMs: Long = System.currentTimeMillis(),
    val jobId: String,
    val projectTitle: String,
    val resolutionLabel: String,
    val stage: String,
    val errorCode: String,
    val message: String,
    val technicalDetails: String? = null
)

/**
 * Persisted export history entry synchronized with Room (MovieExportRecordEntity).
 */
data class ExportHistoryEntry(
    val exportId: String,
    val projectId: String,
    val projectTitle: String,
    val outputFileName: String,
    val outputFilePath: String?,
    val resolutionLabel: String,
    val fps: Int,
    val status: String,
    val fileSizeBytes: Long,
    val verifiedRealMp4: Boolean,
    val durationMs: Long,
    val galleryUri: String? = null,
    val errorMessage: String? = null,
    val createdAtMs: Long
)

/**
 * Android storage permission readiness summary (API 29+ Scoped Storage vs API 24-28 legacy write).
 */
data class StoragePermissionStatus(
    val sdkInt: Int,
    val usesScopedMediaStore: Boolean,
    val isLegacyPermissionRequired: Boolean,
    val isGranted: Boolean,
    val statusTitle: String,
    val statusDetail: String
)

/**
 * Result of saving a verified MP4 file to the Android Gallery (Movies/BikashAIStudio).
 */
sealed interface GallerySaveResult {
    data class Saved(
        val contentUri: String,
        val displayName: String,
        val relativeLocation: String
    ) : GallerySaveResult

    data class PermissionRequired(
        val message: String
    ) : GallerySaveResult

    data class Failed(
        val errorCode: String,
        val message: String
    ) : GallerySaveResult
}

/**
 * Honest result of reopening an exported Gallery URI/file, verifying byte integrity/ISO-BMFF
 * headers, and preparing it for replay verification.
 */
sealed interface GalleryReopenResult {
    data class Verified(
        val contentUri: String,
        val byteSize: Long,
        val sha256Hex: String,
        val hasFtypAndMoov: Boolean,
        val verifiedCopyFile: java.io.File? = null,
        val detail: String
    ) : GalleryReopenResult

    data class Blocked(
        val contentUri: String,
        val reason: String
    ) : GalleryReopenResult

    data class Failed(
        val contentUri: String,
        val errorCode: String,
        val reason: String
    ) : GalleryReopenResult
}

