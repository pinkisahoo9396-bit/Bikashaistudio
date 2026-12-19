package com.example.ai.agents

import com.example.data.models.*

/**
 * ProductionPlan
 * Structured master output formulated by Module 1: Supreme AI Film Director.
 */
data class ProductionPlan(
    val projectId: String,
    val movieTitle: String,
    val genre: String,
    val language: String,
    val targetDurationMinutes: Int,
    val targetAudience: String,
    val visualStyle: String,
    val preferredVideoProvider: String,
    val outputQuality: String,

    // Director Formulation
    val movieConcept: String,
    val logline: String,
    val synopsis: String,
    val mainStoryArc: String,
    val characterList: List<PlannedCharacterSummary>,
    val worldLocationsPlan: List<PlannedLocationSummary>,
    val sceneBreakdown: List<PlannedSceneSummary>,
    val screenplayPlan: ScreenplayStrategyPlan,
    val storyboardPlan: StoryboardStrategyPlan,
    val productionRequirements: List<String>,
    val estimatedWorkload: EstimatedProductionWorkload,
    val timestamp: Long = System.currentTimeMillis()
)

data class PlannedCharacterSummary(
    val characterId: String,
    val name: String,
    val roleType: String, // "PROTAGONIST", "ANTAGONIST", "DEUTERAGONIST", "SUPPORTING"
    val visualArchetype: String,
    val voiceProfile: String,
    val keyConflictArc: String
)

data class PlannedLocationSummary(
    val locationId: String,
    val name: String,
    val architecturalAtmosphere: String,
    val timeOfDay: String,
    val lightingMood: String
)

data class PlannedSceneSummary(
    val sceneNumber: Int,
    val title: String,
    val locationName: String,
    val dramaticGoal: String,
    val estimatedSeconds: Int,
    val charactersPresent: List<String>,
    var isApproved: Boolean = false,
    var isLocked: Boolean = false
)

data class ScreenplayStrategyPlan(
    val structuralActs: Int = 3,
    val pacingPointers: List<String>,
    val dialogueTone: String,
    val emotionalProgressionMap: String
)

data class StoryboardStrategyPlan(
    val targetFramingRatio: String = "2.39:1 CinemaScope",
    val primaryLensChoice: String = "35mm Anamorphic Prime",
    val cameraMovementStyle: String = "Fluid Nolan Steadicam & Heroic Push-Ins"
)

data class EstimatedProductionWorkload(
    val sceneCount: Int,
    val keyframeImagesCount: Int,
    val videoGenerationsCount: Int,
    val audioClipsCount: Int,
    val estimatedProcessingMinutes: Int,
    val estimatedCreditCost: Int,
    val pricingDisclosures: String
)

/**
 * AgentRole
 * The 18 coordinated agents in Module 2: Multi-Agent Cinema Intelligence.
 */
enum class AgentRole(val title: String, val responsibility: String) {
    SUPREME_DIRECTOR("Supreme Director Agent", "Directs visual tone, thematic pacing, and production approval."),
    STORY_WRITER("Story Writer Agent", "Develops narrative architecture, loglines, and 3-act beats."),
    SCREENPLAY("Screenplay Agent", "Drafts scene descriptions, sluglines, and dramatic actions."),
    DIALOGUE_WRITER("Dialogue Writer Agent", "Writes culturally authentic Hindi/English dialogue and punchlines."),
    CHARACTER_DESIGNER("Character Designer Agent", "Formulates 512-point biometric topology and wardrobe styling."),
    CONTINUITY_SUPERVISOR("Continuity Supervisor Agent", "Audits wardrobe, facial anchors, prop locations across scenes."),
    WORLD_BUILDING("World Building Agent", "Designs architectural geometry, lighting physics, and atmospheric moods."),
    STORYBOARD_DIRECTOR("Storyboard Director Agent", "Frames camera angles, shot types, and visual rhythm."),
    CINEMATOGRAPHY("Cinematography Agent", "Calculates focal lengths, T-stops, lighting ratios, and color grading."),
    IMAGE_GENERATION("Image Generation Agent", "Renders photorealistic 8K keyframe stills via diffusion models."),
    VIDEO_GENERATION("Video Generation Agent", "Synthesizes 24fps motion video clips via Veo or Standalone Diffusion."),
    VOICE_DIRECTOR("Voice Director Agent", "Performs vocal synthesis, tone inflection, and multi-track speech."),
    MUSIC_DIRECTOR("Music Director Agent", "Composes adaptive 4-stem orchestral and synthesized background scores."),
    SOUND_DESIGNER("Sound Designer Agent", "Synthesizes foley impacts, room tone, and environmental acoustics."),
    VFX_SUPERVISOR("VFX Supervisor Agent", "Directs particle simulations, laser energy, and optical flares."),
    FILM_EDITOR("Film Editor Agent", "Arranges multi-track timeline clips, J/L cuts, and scene transitions."),
    RENDERING_MANAGER("Rendering Manager Agent", "Oversees hardware MediaCodec 4K/8K H.264/H.265 video export."),
    QUALITY_CONTROL("Quality Control Agent", "Performs final delivery audit before cinema master release.")
}

data class AgentExecutionLog(
    val agentRole: AgentRole,
    val status: String, // "IDLE", "RUNNING", "PASSED", "WARNING", "FAILED"
    val outputSummary: String,
    val executionMs: Long = 0L,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * SmartCinematographyShot
 * Output of Module 5: Smart Cinematography Director.
 */
data class SmartCinematographyShot(
    val sceneNumber: Int,
    val shotNumber: Int,
    val shotSize: String, // Extreme Wide Shot, Wide Shot, Medium Shot, Close-Up, Extreme Close-Up, etc.
    val cameraAngle: String, // Eye Level, Low Angle, High Angle, Dutch Angle, Aerial POV
    val cameraMovement: String, // Static, Slow Pan, Dolly Push-In, Tracking Shot, Crane Arc
    val lensSuggestion: String, // e.g. "35mm Anamorphic T1.5", "50mm Prime", "85mm Portrait"
    val subjectFraming: String,
    val lightingDesign: String,
    val colorPaletteHex: List<String>,
    val depthOfField: String,
    val visualMood: String,
    val motionDirection: String
)

/**
 * ScriptDoctorReport
 * Output of Module 10: AI Script Doctor.
 */
data class ScriptDoctorReport(
    val overallPacingScore: Int, // 1 to 100
    val emotionalImpactScore: Int,
    val dialogueSharpnessScore: Int,
    val storyPacingCritique: String,
    val weakScenesIdentified: List<String>,
    val characterMotivationCritique: String,
    val plotHoleAlerts: List<String>,
    val climaxStrengthAssessment: String,
    val suggestions: List<String>,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * QualityControlStatus
 * Output of Module 11: Quality Control Engine.
 */
enum class QualityControlStatus {
    READY,
    WARNING,
    BLOCKED
}

data class QualityControlReport(
    val status: QualityControlStatus,
    val readinessScorePercent: Int,
    val passedVerifications: List<String>,
    val warnings: List<String>,
    val blockers: List<String>,
    val canProceedToExport: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)
