package com.example.editor

import com.example.data.firestore.CinematicAspectRatio
import com.example.data.firestore.ExportCodec
import com.example.data.firestore.ExportFrameRate
import com.example.data.firestore.ExportResolution
import com.example.data.firestore.FirestoreExportPreset
import com.example.data.firestore.computeExportDimensions
import com.example.data.models.AspectRatioMode
import java.util.Locale

/**
 * Filter categories for the KineMaster Pro Export Presets panel.
 */
enum class ExportPresetCategory(val label: String) {
    ALL("All"),
    CINEMA_4K("4K Cinema"),
    STUDIO_1080P("1080p HD"),
    SOCIAL_MEDIA("Social Media")
}

/**
 * Curated built-in rendering preset descriptor for rapid loading or customization
 * inside the KineMaster Pro Video Editor.
 */
data class KineMasterBuiltInPreset(
    val preset: FirestoreExportPreset,
    val category: ExportPresetCategory,
    val platformBadge: String,
    val tagline: String,
    val accentColorHex: Long
)

/**
 * Catalog and pure calculation utilities for KineMaster Pro Export Presets.
 *
 * Every built-in preset and normalized custom draft strictly aligns with the
 * Cloud Firestore security rules for `/users/{userId}/export_presets/{presetId}`.
 */
object KineMasterExportPresetCatalog {

    val colorProfiles: List<String> = listOf(
        "ACEScg 10-bit Rec.2020",
        "Rec.709 Studio Standard",
        "Dolby Vision 10-bit HDR",
        "HDR10 Rec.2020",
        "sRGB Social Vibrance"
    )

    val builtInPresets: List<KineMasterBuiltInPreset> = listOf(
        KineMasterBuiltInPreset(
            preset = FirestoreExportPreset(
                id = "km_4k_uhd_cinema_24p",
                presetId = "km_4k_uhd_cinema_24p",
                name = "4K UHD Cinema Master",
                resolution = ExportResolution.UHD_4K.key,
                frameRate = ExportFrameRate.FPS_24.fps,
                aspectRatio = CinematicAspectRatio.WIDESCREEN_16_9.ratioKey,
                width = 3840,
                height = 2160,
                bitrateMbps = 45,
                codec = ExportCodec.H265_HEVC.id,
                colorProfile = "ACEScg 10-bit Rec.2020",
                includeSubtitles = true,
                includeTitleCard = true,
                isDefault = false
            ),
            category = ExportPresetCategory.CINEMA_4K,
            platformBadge = "4K UHD",
            tagline = "Full-frame 3840×2160 cinema master with 24fps film cadence",
            accentColorHex = 0xFFFFD700
        ),
        KineMasterBuiltInPreset(
            preset = FirestoreExportPreset(
                id = "km_4k_anamorphic_scope_24p",
                presetId = "km_4k_anamorphic_scope_24p",
                name = "4K Anamorphic Scope",
                resolution = ExportResolution.UHD_4K.key,
                frameRate = ExportFrameRate.FPS_24.fps,
                aspectRatio = CinematicAspectRatio.SCOPE_239.ratioKey,
                width = 3840,
                height = 1606,
                bitrateMbps = 50,
                codec = ExportCodec.H265_HEVC.id,
                colorProfile = "ACEScg 10-bit Rec.2020",
                includeSubtitles = true,
                includeTitleCard = true,
                isDefault = false
            ),
            category = ExportPresetCategory.CINEMA_4K,
            platformBadge = "2.39:1 SCOPE",
            tagline = "Panavision widescreen theatrical master for festival projection",
            accentColorHex = 0xFFFF8C00
        ),
        KineMasterBuiltInPreset(
            preset = FirestoreExportPreset(
                id = "km_1080p_studio_broadcast_30p",
                presetId = "km_1080p_studio_broadcast_30p",
                name = "1080p Studio Broadcast",
                resolution = ExportResolution.FULL_HD_1080P.key,
                frameRate = ExportFrameRate.FPS_30.fps,
                aspectRatio = CinematicAspectRatio.WIDESCREEN_16_9.ratioKey,
                width = 1920,
                height = 1080,
                bitrateMbps = 15,
                codec = ExportCodec.H264_AVC.id,
                colorProfile = "Rec.709 Studio Standard",
                includeSubtitles = true,
                includeTitleCard = true,
                isDefault = false
            ),
            category = ExportPresetCategory.STUDIO_1080P,
            platformBadge = "1080p FHD",
            tagline = "Universal H.264 Full HD compatible with every player & OTT platform",
            accentColorHex = 0xFF38BDF8
        ),
        KineMasterBuiltInPreset(
            preset = FirestoreExportPreset(
                id = "km_1080p_smooth_action_60p",
                presetId = "km_1080p_smooth_action_60p",
                name = "1080p Smooth 60fps Action",
                resolution = ExportResolution.FULL_HD_1080P.key,
                frameRate = ExportFrameRate.FPS_60.fps,
                aspectRatio = CinematicAspectRatio.WIDESCREEN_16_9.ratioKey,
                width = 1920,
                height = 1080,
                bitrateMbps = 22,
                codec = ExportCodec.H264_AVC.id,
                colorProfile = "Rec.709 Studio Standard",
                includeSubtitles = false,
                includeTitleCard = true,
                isDefault = false
            ),
            category = ExportPresetCategory.STUDIO_1080P,
            platformBadge = "1080p 60FPS",
            tagline = "Fluid high-frame-rate HD render ideal for sports, vlogs & action clips",
            accentColorHex = 0xFF10B981
        ),
        KineMasterBuiltInPreset(
            preset = FirestoreExportPreset(
                id = "km_social_reels_tiktok_9_16",
                presetId = "km_social_reels_tiktok_9_16",
                name = "Instagram Reels & TikTok",
                resolution = ExportResolution.FULL_HD_1080P.key,
                frameRate = ExportFrameRate.FPS_60.fps,
                aspectRatio = CinematicAspectRatio.VERTICAL_9_16.ratioKey,
                width = 1080,
                height = 1920,
                bitrateMbps = 18,
                codec = ExportCodec.H264_AVC.id,
                colorProfile = "sRGB Social Vibrance",
                includeSubtitles = true,
                includeTitleCard = false,
                isDefault = false
            ),
            category = ExportPresetCategory.SOCIAL_MEDIA,
            platformBadge = "REELS / TIKTOK",
            tagline = "Crisp 9:16 vertical 1080×1920 @ 60fps tuned for zero-compression uploads",
            accentColorHex = 0xFFEC4899
        ),
        KineMasterBuiltInPreset(
            preset = FirestoreExportPreset(
                id = "km_social_youtube_4k_60p",
                presetId = "km_social_youtube_4k_60p",
                name = "YouTube 4K 60fps HDR",
                resolution = ExportResolution.UHD_4K.key,
                frameRate = ExportFrameRate.FPS_60.fps,
                aspectRatio = CinematicAspectRatio.WIDESCREEN_16_9.ratioKey,
                width = 3840,
                height = 2160,
                bitrateMbps = 60,
                codec = ExportCodec.AV1_10BIT.id,
                colorProfile = "HDR10 Rec.2020",
                includeSubtitles = true,
                includeTitleCard = true,
                isDefault = false
            ),
            category = ExportPresetCategory.SOCIAL_MEDIA,
            platformBadge = "YOUTUBE 4K",
            tagline = "High-bitrate 4K60 AV1 HDR master triggering YouTube's highest bitrate tier",
            accentColorHex = 0xFFE50914
        ),
        KineMasterBuiltInPreset(
            preset = FirestoreExportPreset(
                id = "km_social_shorts_4k_vertical",
                presetId = "km_social_shorts_4k_vertical",
                name = "YouTube Shorts 4K Vertical",
                resolution = ExportResolution.UHD_4K.key,
                frameRate = ExportFrameRate.FPS_60.fps,
                aspectRatio = CinematicAspectRatio.VERTICAL_9_16.ratioKey,
                width = 2160,
                height = 3840,
                bitrateMbps = 35,
                codec = ExportCodec.H265_HEVC.id,
                colorProfile = "sRGB Social Vibrance",
                includeSubtitles = true,
                includeTitleCard = false,
                isDefault = false
            ),
            category = ExportPresetCategory.SOCIAL_MEDIA,
            platformBadge = "SHORTS 4K",
            tagline = "Ultra-sharp 2160×3840 portrait render for vertical cinema trailers",
            accentColorHex = 0xFF00E5FF
        )
    )

    val defaultFallbackPreset: FirestoreExportPreset = builtInPresets.first().preset

    fun filterBuiltIn(
        category: ExportPresetCategory = ExportPresetCategory.ALL,
        query: String = ""
    ): List<KineMasterBuiltInPreset> {
        val trimmed = query.trim()
        return builtInPresets.filter { item ->
            val matchesCat = category == ExportPresetCategory.ALL || item.category == category
            val matchesQuery = trimmed.isEmpty() ||
                item.preset.name.contains(trimmed, ignoreCase = true) ||
                item.platformBadge.contains(trimmed, ignoreCase = true) ||
                item.tagline.contains(trimmed, ignoreCase = true) ||
                item.preset.resolution.contains(trimmed, ignoreCase = true) ||
                item.preset.aspectRatio.contains(trimmed, ignoreCase = true) ||
                item.preset.codec.contains(trimmed, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }

    fun classifySavedPreset(preset: FirestoreExportPreset): ExportPresetCategory {
        val nameLower = preset.name.lowercase(Locale.US)
        val isSocialKeyword = listOf("reel", "tiktok", "short", "youtube", "social", "insta", "story")
            .any { nameLower.contains(it) }
        return when {
            preset.aspectRatio == CinematicAspectRatio.VERTICAL_9_16.ratioKey || isSocialKeyword ->
                ExportPresetCategory.SOCIAL_MEDIA
            preset.resolution.equals(ExportResolution.UHD_4K.key, ignoreCase = true) ->
                ExportPresetCategory.CINEMA_4K
            else -> ExportPresetCategory.STUDIO_1080P
        }
    }

    fun filterSaved(
        presets: List<FirestoreExportPreset>,
        category: ExportPresetCategory = ExportPresetCategory.ALL,
        query: String = ""
    ): List<FirestoreExportPreset> {
        val trimmed = query.trim()
        return presets.filter { preset ->
            val matchesCat = category == ExportPresetCategory.ALL || classifySavedPreset(preset) == category
            val matchesQuery = trimmed.isEmpty() ||
                preset.name.contains(trimmed, ignoreCase = true) ||
                preset.resolution.contains(trimmed, ignoreCase = true) ||
                preset.aspectRatio.contains(trimmed, ignoreCase = true) ||
                preset.codec.contains(trimmed, ignoreCase = true) ||
                preset.colorProfile.contains(trimmed, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }

    /**
     * Maps a Firestore export preset aspect ratio key to the KineMaster Pro preview monitor's [AspectRatioMode].
     */
    fun toEditorAspectRatioMode(aspectRatioKey: String?): AspectRatioMode = when (aspectRatioKey) {
        CinematicAspectRatio.VERTICAL_9_16.ratioKey -> AspectRatioMode.SHORTS_9_16
        CinematicAspectRatio.SCOPE_239.ratioKey -> AspectRatioMode.ANAMORPHIC_21_9
        else -> AspectRatioMode.CINEMATIC_16_9
    }

    /**
     * Estimates rendered MP4 file size in megabytes (MB) for [bitrateMbps] over [durationMs].
     */
    fun estimateFileSizeMb(
        bitrateMbps: Int,
        durationMs: Long,
        audioBitrateKbps: Int = 320
    ): Double {
        if (durationMs <= 0L) return 0.0
        val seconds = durationMs / 1000.0
        val clampedVideoMbps = bitrateMbps.coerceIn(4, 150).toDouble()
        val totalMbps = clampedVideoMbps + (audioBitrateKbps / 1000.0)
        return (totalMbps * seconds) / 8.0
    }

    fun formatEstimatedSize(sizeMb: Double): String {
        val safeMb = sizeMb.coerceAtLeast(0.0)
        return if (safeMb >= 1024.0) {
            String.format(Locale.US, "%.2f GB", safeMb / 1024.0)
        } else {
            String.format(Locale.US, "%.1f MB", safeMb)
        }
    }

    /**
     * Builds a normalized, Firestore-rule-compliant [FirestoreExportPreset] from editor form state.
     */
    fun buildNormalizedDraft(
        existingId: String = "",
        name: String,
        resolution: ExportResolution,
        frameRate: ExportFrameRate,
        aspectRatio: CinematicAspectRatio,
        bitrateMbps: Int,
        codec: ExportCodec,
        colorProfile: String,
        includeSubtitles: Boolean,
        includeTitleCard: Boolean,
        isDefault: Boolean
    ): FirestoreExportPreset {
        val (computedW, computedH) = computeExportDimensions(resolution, aspectRatio)
        val clampedBitrate = bitrateMbps.coerceIn(4, 150)
        val normalizedName = name.trim().ifBlank {
            "${resolution.key} ${aspectRatio.ratioKey} ${frameRate.fps}fps"
        }.take(80)
        val normalizedProfile = colorProfile.trim().ifBlank {
            colorProfiles.first()
        }.take(60)

        return FirestoreExportPreset(
            id = existingId,
            presetId = existingId,
            name = normalizedName,
            resolution = resolution.key,
            frameRate = frameRate.fps,
            aspectRatio = aspectRatio.ratioKey,
            width = computedW,
            height = computedH,
            bitrateMbps = clampedBitrate,
            codec = codec.id,
            colorProfile = normalizedProfile,
            includeSubtitles = includeSubtitles,
            includeTitleCard = includeTitleCard,
            isDefault = isDefault
        )
    }
}
