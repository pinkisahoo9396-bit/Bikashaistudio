package com.example.editor

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * 9 Standard Cinematic Timeline Tracks in Supreme Film Editor
 */
enum class TrackCategory {
    VIDEO,
    AUDIO,
    SUBTITLE
}

enum class EditorTrackType(val trackIndex: Int, val title: String, val colorHex: String, val category: TrackCategory = TrackCategory.VIDEO) {
    MAIN_VIDEO(1, "Main Video Track (A-Roll)", "#2563EB", TrackCategory.VIDEO),
    SECONDARY_VIDEO(2, "Secondary Video Track (B-Roll / Cutaways)", "#0284C7", TrackCategory.VIDEO),
    CHARACTER_DIALOGUE(3, "Character Dialogue Track", "#DB2777", TrackCategory.AUDIO),
    VOICEOVER(4, "Director / Narrator Voiceover", "#7C3AED", TrackCategory.AUDIO),
    BACKGROUND_MUSIC(5, "Background Music (Score)", "#059669", TrackCategory.AUDIO),
    SOUND_EFFECTS(6, "Sound Effects (SFX / Impacts)", "#D97706", TrackCategory.AUDIO),
    AMBIENT_AUDIO(7, "Ambient Audio / Atmos Room Tone", "#10B981", TrackCategory.AUDIO),
    VFX_OVERLAY(8, "VFX Overlay & Particles", "#8B5CF6", TrackCategory.VIDEO),
    SUBTITLE(9, "Multilingual Subtitle Track", "#FFD700", TrackCategory.SUBTITLE)
}

/**
 * TimelineTrack data model representing a timeline lane with its metadata and clip elements.
 */
data class TimelineTrack(
    val trackType: EditorTrackType,
    val name: String = trackType.title,
    val category: TrackCategory = trackType.category,
    val isMuted: Boolean = false,
    val isLocked: Boolean = false,
    val volume: Float = 1.0f,
    val clips: List<EditorTimelineClip> = emptyList()
)

/**
 * Supported Cinematic Transitions
 */
enum class CinematicTransition(val displayName: String, val description: String) {
    CUT("Direct Cut", "Instantaneous hard cut between scene keyframes"),
    FADE_IN("Fade In", "Smooth luminance rise from black into the scene"),
    FADE_OUT("Fade Out", "Gentle luminance decline into black"),
    CROSS_DISSOLVE("Cross Dissolve", "Harmonic linear opacity blending of two scenes"),
    FADE_TO_BLACK("Fade to Black", "Classical cinematic transition into deep black"),
    FADE_TO_WHITE("Fade to White", "High-exposure optical whiteout flare"),
    WIPE("Horizontal Wipe", "Dynamic directional left-to-right scene wipe"),
    DIP_TO_BLACK("Dip to Black", "Scene dips through pure black before rising into next clip"),
    ANAMORPHIC_FLARE("Anamorphic Flare", "Widescreen cyan-gold optical streak sweeping across the lens"),
    FILM_BURN("35mm Film Burn", "Organic warm amber-crimson celluloid light leak across the splice"),
    SHUTTER_FLASH("Shutter Flash", "Dual-blade mechanical camera shutter snap with gold rim flash"),
    WHIP_PAN("Whip Pan Sweep", "High-velocity horizontal camera whip with directional motion blur"),
    ZOOM_PUNCH("Zoom Punch Warp", "Dynamic dolly-in scale punch accelerating into the next shot"),
    SLIDE_PUSH("Cinema Slide Push", "Seamless frame-to-frame lateral slide push"),
    IRIS_WIPE("Iris Aperture Wipe", "Circular cinema lens iris contracting and blooming open"),
    DIAGONAL_WIPE("Diagonal Cinema Wipe", "Angled 30-degree blockbuster sweep across the frame"),
    VENETIAN_BLINDS("Venetian Blinds", "Multi-slat film-noir horizontal louver reveal"),
    CHROMATIC_GLITCH("RGB Chromatic Glitch", "High-energy RGB channel split and scanline slice")
}

/**
 * Cinematic Color Grading Preset Styles
 */
enum class ColorGradingPreset(val title: String, val description: String, val warmTint: Float, val contrastBoost: Float) {
    HOLLYWOOD_CINEMATIC("Hollywood Cinematic", "Teal & Orange high-contrast Nolan aesthetic", 0.1f, 1.25f),
    DARK_THRILLER("Dark Thriller", "Desaturated cold obsidian shadow palette", -0.2f, 1.35f),
    ACTION_FILM("Action Film", "Punchy saturated highlights with deep blacks", 0.05f, 1.3f),
    ROMANTIC_FILM("Romantic Film", "Warm golden amber diffusion with soft bloom", 0.3f, 1.05f),
    HORROR_FILM("Horror Film", "Cold sickly green-tinted high grain shadows", -0.15f, 1.4f),
    FANTASY_FILM("Fantasy Film", "Vibrant chromatic saturation with mystical magenta rims", 0.15f, 1.2f),
    DOCUMENTARY("Documentary", "Natural Rec.709 color fidelity with true neutral skin tones", 0.0f, 1.0f),
    WARM_BOLLYWOOD("Warm Bollywood", "Lush vibrant golds, saturated reds, and rich warm skin tones", 0.35f, 1.2f),
    COOL_BLUE_CINEMA("Cool Blue Cinema", "Moody anamorphic neon blue cyberpunk tones", -0.3f, 1.25f)
}

/**
 * Color grading adjustments applied to a clip or whole movie.
 */
data class ColorGradingSettings(
    val preset: ColorGradingPreset = ColorGradingPreset.HOLLYWOOD_CINEMATIC,
    val exposure: Float = 0.0f,      // -2.0 to +2.0
    val contrast: Float = 1.0f,      // 0.5 to 2.0
    val saturation: Float = 1.0f,    // 0.0 to 2.0
    val temperature: Float = 0.0f,   // -1.0 (Cold) to +1.0 (Warm)
    val tint: Float = 0.0f,          // -1.0 (Green) to +1.0 (Magenta)
    val highlights: Float = 1.0f,    // 0.5 to 1.5
    val shadows: Float = 1.0f,       // 0.5 to 1.5
    val gamma: Float = 1.0f          // 0.5 to 1.5
)

/**
 * Individual Timeline Clip placed on one of the 9 tracks.
 */
@Entity(tableName = "editor_timeline_clips")
data class EditorTimelineClip(
    @PrimaryKey val clipId: String = UUID.randomUUID().toString(),
    val projectId: String,
    val trackType: EditorTrackType,
    val title: String,
    val filePath: String,
    val startOffsetMs: Long,
    val durationMs: Long,
    val volume: Float = 1.0f,
    val transition: CinematicTransition = CinematicTransition.CROSS_DISSOLVE,
    val sceneNumber: Int? = null,
    val shotNumber: Int? = null,
    val subtitleText: String = "",
    val colorGradingPreset: ColorGradingPreset = ColorGradingPreset.HOLLYWOOD_CINEMATIC,
    val sortOrder: Int = 0
)

/**
 * Project Missing Assets Audit Report
 */
data class MissingAssetsReport(
    val projectId: String,
    val totalScenes: Int,
    val completedScenesCount: Int,
    val missingSceneNumbers: List<Int>,
    val missingAssetTypes: Map<Int, List<String>>, // SceneNumber -> listOf("Video", "Dialogue", "Music")
    val isReadyForAssembly: Boolean,
    val generatedClipsCount: Int,
    val audioClipsCount: Int
)

/**
 * Assembly generation option switches
 */
data class AutoAssemblyOptions(
    val includeTitleCard: Boolean = true,
    val includeCensorCertificate: Boolean = true,
    val includeSubtitles: Boolean = true,
    val defaultTransition: CinematicTransition = CinematicTransition.CROSS_DISSOLVE,
    val colorGradingPreset: ColorGradingPreset = ColorGradingPreset.HOLLYWOOD_CINEMATIC,
    val audioMasteringPreset: String = "Dolby Cinema 5.1 Dynamic Limiter (-14 LUFS)"
)
