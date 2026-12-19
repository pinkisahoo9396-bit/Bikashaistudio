package com.example.editor19

import com.example.data.local.*
import com.example.editor.CinematicTransition
import com.example.editor.ColorGradingPreset
import com.example.editor.EditorTimelineClip
import com.example.editor.EditorTrackType
import kotlin.math.roundToLong

/**
 * Phase 19 Domain Models — Supreme Automatic Film Editor, AI Director Editing,
 * Cinematic Transitions, Color Grading, Subtitles, Movie Versions, 16-Step Assembly,
 * Honest Rendering & Export Center.
 */

enum class Phase19Transition(
    val displayName: String,
    val description: String,
    val defaultDurationMs: Long,
    val supportedByCanvasRenderer: Boolean = true
) {
    CUT("Cut", "Instantaneous hard cut between scenes", 0L),
    FADE_IN("Fade In", "Smooth luminance rise from black into scene", 700L),
    FADE_OUT("Fade Out", "Smooth luminance fade into black", 700L),
    CROSS_DISSOLVE("Cross Dissolve", "Linear alpha cross-blend across adjoining shots", 800L),
    MATCH_CUT("Match Cut", "Geometry/motion aligned scale-dissolve between matched compositions", 650L),
    WIPE("Wipe", "Directional horizontal split wipe reveal", 600L),
    DIP_TO_BLACK("Dip to Black", "Dip smoothly to pure black before emerging into next scene", 900L),
    ACTION_WHIP_PAN("Action Whip Pan", "High-velocity horizontal push cut for action beats", 350L),
    ACTION_IMPACT_CUT("Action Impact Cut", "Brief bright impact flash frame bridge for kinetic edits", 280L);

    fun toLegacyTransition(): CinematicTransition = when (this) {
        CUT -> CinematicTransition.CUT
        FADE_IN -> CinematicTransition.FADE_IN
        FADE_OUT -> CinematicTransition.FADE_OUT
        CROSS_DISSOLVE -> CinematicTransition.CROSS_DISSOLVE
        MATCH_CUT -> CinematicTransition.CROSS_DISSOLVE
        WIPE -> CinematicTransition.WIPE
        DIP_TO_BLACK -> CinematicTransition.DIP_TO_BLACK
        ACTION_WHIP_PAN -> CinematicTransition.WIPE
        ACTION_IMPACT_CUT -> CinematicTransition.FADE_TO_WHITE
    }

    companion object {
        fun fromString(raw: String?): Phase19Transition =
            entries.find { it.name.equals(raw, ignoreCase = true) || it.displayName.equals(raw, ignoreCase = true) }
                ?: CROSS_DISSOLVE
    }
}

enum class Phase19ColorPreset(
    val title: String,
    val description: String,
    val exposure: Float,
    val contrast: Float,
    val highlights: Float,
    val shadows: Float,
    val saturation: Float,
    val temperature: Float,
    val tint: Float,
    val whiteBalanceKelvin: Int
) {
    HOLLYWOOD_ACTION(
        title = "Hollywood Action",
        description = "High-contrast teal-amber punch with crisp highlights",
        exposure = 0.08f, contrast = 1.28f, highlights = 1.12f, shadows = 0.88f,
        saturation = 1.12f, temperature = 0.14f, tint = -0.05f, whiteBalanceKelvin = 6800
    ),
    DARK_THRILLER(
        title = "Dark Thriller",
        description = "Cool obsidian shadows and restrained steel saturation",
        exposure = -0.18f, contrast = 1.38f, highlights = 0.92f, shadows = 0.78f,
        saturation = 0.72f, temperature = -0.28f, tint = -0.08f, whiteBalanceKelvin = 4900
    ),
    HORROR(
        title = "Horror",
        description = "Deep crushed blacks with eerie emerald-cyan shadow cast",
        exposure = -0.26f, contrast = 1.44f, highlights = 0.86f, shadows = 0.72f,
        saturation = 0.65f, temperature = -0.22f, tint = -0.30f, whiteBalanceKelvin = 4600
    ),
    ROMANTIC_CINEMA(
        title = "Romantic Cinema",
        description = "Warm golden diffusion, lifted shadows and gentle glow",
        exposure = 0.14f, contrast = 1.04f, highlights = 1.10f, shadows = 1.16f,
        saturation = 1.18f, temperature = 0.34f, tint = 0.12f, whiteBalanceKelvin = 7600
    ),
    HISTORICAL_EPIC(
        title = "Historical Epic",
        description = "Rich sepia-gold film stock depth with sculpted midtones",
        exposure = 0.04f, contrast = 1.22f, highlights = 1.06f, shadows = 0.92f,
        saturation = 0.94f, temperature = 0.24f, tint = 0.06f, whiteBalanceKelvin = 7200
    ),
    FANTASY(
        title = "Fantasy",
        description = "Luminous magenta-violet rims with heightened jewel saturation",
        exposure = 0.10f, contrast = 1.20f, highlights = 1.18f, shadows = 1.05f,
        saturation = 1.35f, temperature = 0.05f, tint = 0.26f, whiteBalanceKelvin = 6600
    ),
    DOCUMENTARY(
        title = "Documentary",
        description = "True-to-life balanced tonal curve with faithful skin tones",
        exposure = 0.0f, contrast = 1.06f, highlights = 1.0f, shadows = 1.0f,
        saturation = 1.0f, temperature = 0.02f, tint = 0.0f, whiteBalanceKelvin = 6500
    ),
    NATURAL_REALISM(
        title = "Natural Realism",
        description = "Neutral Rec.709 optical fidelity with zero stylized tint",
        exposure = 0.0f, contrast = 1.0f, highlights = 1.0f, shadows = 1.0f,
        saturation = 1.0f, temperature = 0.0f, tint = 0.0f, whiteBalanceKelvin = 6500
    );

    fun toLegacyPreset(): ColorGradingPreset = when (this) {
        HOLLYWOOD_ACTION -> ColorGradingPreset.ACTION_FILM
        DARK_THRILLER -> ColorGradingPreset.DARK_THRILLER
        HORROR -> ColorGradingPreset.HORROR_FILM
        ROMANTIC_CINEMA -> ColorGradingPreset.ROMANTIC_FILM
        HISTORICAL_EPIC -> ColorGradingPreset.WARM_BOLLYWOOD
        FANTASY -> ColorGradingPreset.FANTASY_FILM
        DOCUMENTARY -> ColorGradingPreset.DOCUMENTARY
        NATURAL_REALISM -> ColorGradingPreset.DOCUMENTARY
    }

    fun toEntity(projectId: String, sceneNumber: Int = 0): EditColorGradeEntity = EditColorGradeEntity(
        gradeId = "grade-$projectId-s$sceneNumber",
        projectId = projectId,
        sceneNumber = sceneNumber,
        presetCode = name,
        exposure = exposure,
        contrast = contrast,
        highlights = highlights,
        shadows = shadows,
        saturation = saturation,
        temperature = temperature,
        tint = tint,
        whiteBalanceKelvin = whiteBalanceKelvin
    )

    companion object {
        fun fromCode(raw: String?): Phase19ColorPreset =
            entries.find { it.name.equals(raw, true) || it.title.equals(raw, true) }
                ?: HOLLYWOOD_ACTION
    }
}

enum class MovieEditVersionType(val displayName: String) {
    DRAFT_EDIT("Draft Edit"),
    DIRECTORS_CUT("Director's Cut"),
    FINAL_CUT("Final Cut"),
    ALTERNATE_CUT("Alternate Cut");

    companion object {
        fun fromCode(raw: String?): MovieEditVersionType =
            entries.find { it.name.equals(raw, true) || it.displayName.equals(raw, true) } ?: DRAFT_EDIT
    }
}

enum class SubtitleLanguageOption(val label: String, val isoCode: String) {
    HINDI("Hindi", "hi"),
    ENGLISH("English", "en"),
    ODIA("Odia", "or");

    companion object {
        fun fromString(raw: String?): SubtitleLanguageOption =
            entries.find { it.label.equals(raw, true) || it.isoCode.equals(raw, true) } ?: HINDI
    }
}

enum class SubtitlePositionOption(val label: String) {
    BOTTOM("Bottom Lower-Third"),
    CENTER("Center Slate"),
    TOP("Top Over-Shot")
}

enum class RenderResolutionSpec(
    val label: String,
    val width: Int,
    val height: Int,
    val defaultBitrateBps: Int
) {
    RES_720P("720p", 1280, 720, 5_000_000),
    RES_1080P("1080p", 1920, 1080, 10_000_000),
    RES_4K("4K", 3840, 2160, 28_000_000);

    fun estimateSizeBytes(durationMs: Long, includeAudio: Boolean = true): Long {
        val sec = (durationMs.coerceAtLeast(1000L) / 1000.0)
        val audioBps = if (includeAudio) 192_000L else 0L
        return (((defaultBitrateBps + audioBps) / 8.0) * sec).roundToLong().coerceAtLeast(32_768L)
    }

    companion object {
        fun fromLabel(raw: String?): RenderResolutionSpec = when {
            raw.orEmpty().contains("4K", true) || raw.orEmpty().contains("2160", true) -> RES_4K
            raw.orEmpty().contains("720", true) -> RES_720P
            else -> RES_1080P
        }
    }
}

data class RenderCapabilityInspection(
    val hasAvcEncoder: Boolean,
    val avcEncoderName: String,
    val supports720pHardware: Boolean,
    val supports1080pHardware: Boolean,
    val supports4kHardware: Boolean,
    val hasAacEncoder: Boolean,
    val hasFfmpegNativeEngine: Boolean = false,
    val hasCloudRenderBackend: Boolean = false,
    val hasCloudAsrService: Boolean = false,
    val hasHardwareLutShader: Boolean = false,
    val maxSourceWidth: Int = 0,
    val maxSourceHeight: Int = 0,
    val maxSourceLabel: String = "No verified source media yet",
    val maxSupportedRenderLabel: String = "Inspecting...",
    val honestCapabilityNotes: List<String> = emptyList()
)

data class OrganizedAssetEntry(
    val assetId: String,
    val projectId: String,
    val sceneNumber: Int,
    val shotNumber: Int,
    val characterName: String,
    val assetType: String, // VIDEO, IMAGE, DIALOGUE, MUSIC, SFX, VFX
    val generationVersion: Int,
    val title: String,
    val filePath: String,
    val isPresentOnDisk: Boolean,
    val width: Int = 0,
    val height: Int = 0,
    val durationMs: Long = 0L,
    val isApproved: Boolean = false
)

data class OrganizedProjectAssets(
    val projectId: String,
    val entries: List<OrganizedAssetEntry> = emptyList(),
    val assetsByScene: Map<Int, List<OrganizedAssetEntry>> = emptyMap(),
    val incompleteScenes: List<Int> = emptyList(),
    val missingClipDescriptions: List<String> = emptyList(),
    val totalVideoAssets: Int = 0,
    val totalImageAssets: Int = 0,
    val totalDialogueAssets: Int = 0,
    val totalMusicSfxAssets: Int = 0,
    val totalVfxAssets: Int = 0
)

data class AudioSyncStatusReport(
    val projectId: String,
    val totalDialogueClips: Int = 0,
    val totalMusicSfxClips: Int = 0,
    val outOfSyncWarnings: List<String> = emptyList(),
    val missingAudioScenes: List<Int> = emptyList(),
    val duckingApplied: Boolean = false,
    val lastMixedWavPath: String? = null,
    val summary: String = "Audio sync not analyzed yet."
)

data class ContinuityAuditCheck(
    val checkNumber: Int,
    val dimension: String,
    val status: String, // PASS, WARNING, ISSUE
    val detail: String,
    val sceneNumbers: List<Int> = emptyList()
)

data class ContinuitySuggestedFix(
    val fixId: String,
    val dimension: String,
    val title: String,
    val description: String,
    val actionCode: String, // REORDER_SCENES, FILL_GAP, ADD_TRANSITION, GENERATE_MISSING_SUBTITLE, FLAG_RETAKE
    val targetSceneNumber: Int = 1
)

data class MovieVersionDiffSummary(
    val leftVersionLabel: String,
    val rightVersionLabel: String,
    val clipsOnlyInLeft: Int,
    val clipsOnlyInRight: Int,
    val durationDeltaMs: Long,
    val notes: String
)

data class AssemblyStepItem(
    val stepNumber: Int,
    val title: String,
    val status: String, // PENDING, RUNNING, COMPLETED, AWAITING_APPROVAL, BLOCKED, FAILED, SKIPPED
    val detail: String = ""
)

data class EditorRecoveryAlert(
    val alertId: String,
    val severity: String, // BLOCKED, WARNING
    val category: String, // MISSING_VIDEO, MISSING_AUDIO, UNSUPPORTED_FORMAT, RENDER_FAILED, STORAGE_ERROR, INVALID_TIMELINE_REF, NETWORK_BACKEND
    val title: String,
    val detail: String,
    val recoveryActionLabel: String,
    val actionCode: String // AUDIT_ASSETS, REMOVE_INVALID_REFS, RETRY_RENDER_720P, SWITCH_APP_STORAGE, CONFIGURE_PROVIDER
)

data class PostProductionStudioSnapshot(
    val projectId: String = "proj-mayaavi-01",
    val timelineClips: List<EditorTimelineClip> = emptyList(),
    val clipMetadata: Map<String, Phase19ClipMetadataEntity> = emptyMap(),
    val organizedAssets: OrganizedProjectAssets = OrganizedProjectAssets("proj-mayaavi-01"),
    val editVersions: List<FilmEditVersionEntity> = emptyList(),
    val activeColorGrade: EditColorGradeEntity = Phase19ColorPreset.HOLLYWOOD_ACTION.toEntity("proj-mayaavi-01", 0),
    val subtitleCues: List<SubtitleCueEntity> = emptyList(),
    val directorSuggestions: List<DirectorEditSuggestionEntity> = emptyList(),
    val latestContinuityReport: StoryContinuityReportEntity? = null,
    val continuityChecks: List<ContinuityAuditCheck> = emptyList(),
    val continuityFixes: List<ContinuitySuggestedFix> = emptyList(),
    val audioSyncReport: AudioSyncStatusReport = AudioSyncStatusReport("proj-mayaavi-01"),
    val latestAssemblyJob: OneClickAssemblyJobEntity? = null,
    val assemblySteps: List<AssemblyStepItem> = defaultSixteenAssemblySteps(),
    val renderJobs: List<MasterRenderJobEntity> = emptyList(),
    val renderCapabilities: RenderCapabilityInspection? = null,
    val recoveryAlerts: List<EditorRecoveryAlert> = emptyList(),
    val totalTimelineDurationMs: Long = 0L,
    val hasApprovedLockedEdits: Boolean = false
)

fun defaultSixteenAssemblySteps(): List<AssemblyStepItem> = listOf(
    AssemblyStepItem(1, "Read approved screenplay & scene breakdown", "PENDING"),
    AssemblyStepItem(2, "Collect generated video clips & scene visuals", "PENDING"),
    AssemblyStepItem(3, "Collect dialogue & character voice assets", "PENDING"),
    AssemblyStepItem(4, "Collect music, ambience & sound effects", "PENDING"),
    AssemblyStepItem(5, "Collect VFX & CGI rendered layers", "PENDING"),
    AssemblyStepItem(6, "Arrange & order scenes sequentially", "PENDING"),
    AssemblyStepItem(7, "Apply AI Director transitions & pacing", "PENDING"),
    AssemblyStepItem(8, "Synchronize audio tracks & apply music ducking", "PENDING"),
    AssemblyStepItem(9, "Apply color grading preset & white balance", "PENDING"),
    AssemblyStepItem(10, "Generate & align multilingual subtitles + SRT", "PENDING"),
    AssemblyStepItem(11, "Add opening title card & closing credits", "PENDING"),
    AssemblyStepItem(12, "Run AI Story Continuity & QC verification", "PENDING"),
    AssemblyStepItem(13, "Build final movie preview & frame inspection", "PENDING"),
    AssemblyStepItem(14, "Require user approval before final render", "PENDING"),
    AssemblyStepItem(15, "Execute Supreme Rendering Engine MP4 export", "PENDING"),
    AssemblyStepItem(16, "Save completed MP4 to Project & Export Center", "PENDING")
)
