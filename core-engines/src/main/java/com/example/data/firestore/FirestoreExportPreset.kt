package com.example.data.firestore

import com.example.media.render.RenderExportOptions
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.roundToInt

/**
 * Target master export resolution tiers supported by the Cinema Export Presets configurator.
 */
enum class ExportResolution(
    val key: String,
    val label: String,
    val baseWidth: Int,
    val baseHeight: Int,
    val badge: String
) {
    UHD_4K(
        key = "4K",
        label = "4K UHD Cinema",
        baseWidth = 3840,
        baseHeight = 2160,
        badge = "3840p UHD"
    ),
    FULL_HD_1080P(
        key = "1080p",
        label = "1080p Studio HD",
        baseWidth = 1920,
        baseHeight = 1080,
        badge = "1080p FHD"
    );

    companion object {
        fun fromKey(key: String?): ExportResolution =
            entries.find { it.key.equals(key, ignoreCase = true) } ?: UHD_4K
    }
}

/**
 * Target cinema and broadcast frame rate presets.
 */
enum class ExportFrameRate(
    val fps: Int,
    val label: String,
    val description: String
) {
    FPS_24(24, "24 fps", "True Cinema 35mm Cadence"),
    FPS_30(30, "30 fps", "Broadcast & OTT Standard"),
    FPS_60(60, "60 fps", "High Frame Rate Action");

    companion object {
        fun fromFps(fps: Int): ExportFrameRate =
            entries.find { it.fps == fps } ?: FPS_24
    }
}

/**
 * Cinematic aspect ratio framing options with geometry descriptors.
 */
enum class CinematicAspectRatio(
    val ratioKey: String,
    val label: String,
    val decimalRatio: Float,
    val description: String
) {
    SCOPE_239(
        ratioKey = "2.39:1",
        label = "2.39:1 Anamorphic",
        decimalRatio = 2.39f,
        description = "Panavision Widescreen Theatrical Scope"
    ),
    FLAT_185(
        ratioKey = "1.85:1",
        label = "1.85:1 Cinema Flat",
        decimalRatio = 1.85f,
        description = "DCI Academy Flat Theatrical"
    ),
    WIDESCREEN_16_9(
        ratioKey = "16:9",
        label = "16:9 Widescreen",
        decimalRatio = 16f / 9f,
        description = "Full Frame UHD & Streaming Master"
    ),
    IMAX_190(
        ratioKey = "1.90:1",
        label = "1.90:1 IMAX",
        decimalRatio = 1.90f,
        description = "Expanded Digital IMAX Container"
    ),
    VERTICAL_9_16(
        ratioKey = "9:16",
        label = "9:16 Vertical",
        decimalRatio = 9f / 16f,
        description = "Portrait Reels & Trailer Cut"
    );

    companion object {
        fun fromKey(key: String?): CinematicAspectRatio =
            entries.find { it.ratioKey == key } ?: SCOPE_239
    }
}

/**
 * Supported encoding codecs validated by Firestore security rules.
 */
enum class ExportCodec(val id: String, val label: String, val mimeType: String) {
    H265_HEVC("H.265 (HEVC)", "H.265 (HEVC)", "video/hevc"),
    H264_AVC("H.264", "H.264 (AVC)", "video/avc"),
    AV1_10BIT("AV1 10-bit", "AV1 10-bit HDR", "video/av01");

    companion object {
        fun fromId(id: String?): ExportCodec =
            entries.find { it.id == id } ?: H265_HEVC
    }
}

/**
 * Computes macroblock-aligned even pixel dimensions for a given [resolution] and [aspectRatio].
 */
fun computeExportDimensions(
    resolution: ExportResolution,
    aspectRatio: CinematicAspectRatio
): Pair<Int, Int> {
    if (aspectRatio == CinematicAspectRatio.VERTICAL_9_16) {
        return resolution.baseHeight to resolution.baseWidth
    }
    val width = resolution.baseWidth
    val rawHeight = (width / aspectRatio.decimalRatio).roundToInt()
    val alignedHeight = ((rawHeight / 2) * 2).coerceIn(480, 4096)
    return width to alignedHeight
}

/**
 * Suggests an appropriate studio bitrate (Mbps) based on resolution and frame rate.
 */
fun recommendedBitrateMbps(resolution: ExportResolution, frameRate: ExportFrameRate): Int {
    val base = if (resolution == ExportResolution.UHD_4K) 35 else 12
    val fpsMultiplier = when (frameRate) {
        ExportFrameRate.FPS_24 -> 1.0f
        ExportFrameRate.FPS_30 -> 1.25f
        ExportFrameRate.FPS_60 -> 1.8f
    }
    return (base * fpsMultiplier).roundToInt().coerceIn(4, 150)
}

/**
 * Cloud Firestore document model for cinema export presets under:
 * /users/{userId}/export_presets/{presetId}
 */
@IgnoreExtraProperties
data class FirestoreExportPreset(
    @DocumentId val id: String = "",
    val userId: String = "",
    val presetId: String = "",
    val name: String = "",
    val resolution: String = ExportResolution.UHD_4K.key,
    val frameRate: Int = ExportFrameRate.FPS_24.fps,
    val aspectRatio: String = CinematicAspectRatio.SCOPE_239.ratioKey,
    val width: Int = 3840,
    val height: Int = 1606,
    val bitrateMbps: Int = 35,
    val codec: String = ExportCodec.H265_HEVC.id,
    val colorProfile: String = "ACEScg 10-bit Rec.2020",
    val includeSubtitles: Boolean = true,
    val includeTitleCard: Boolean = true,
    val isDefault: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toRenderExportOptions(): RenderExportOptions {
        val selectedCodec = ExportCodec.fromId(codec)
        return RenderExportOptions(
            width = width.coerceIn(640, 4096),
            height = height.coerceIn(480, 4096),
            fps = frameRate,
            bitRate = bitrateMbps * 1_000_000,
            includeTitleCard = includeTitleCard,
            includeCensorCard = true,
            includeSubtitles = includeSubtitles,
            includeCredits = true,
            videoCodecMime = selectedCodec.mimeType
        )
    }

    fun formattedSpecSummary(): String =
        "$resolution • ${width}×${height} • ${frameRate}fps • $aspectRatio"
}
