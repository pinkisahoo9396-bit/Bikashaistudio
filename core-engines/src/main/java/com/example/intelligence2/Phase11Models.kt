package com.example.intelligence2

import com.example.director.VerifiedProviderStatus

/**
 * Module 1: Advanced AI Film Director Intelligence per scene.
 */
data class DirectorSceneRecommendation(
    val sceneNumber: Int,
    val sceneTitle: String,
    val structuralActRole: String, // OPENING_HOOK, RISING_ACTION, MIDPOINT_TURN, CLIMAX_PEAK, RESOLUTION
    val genreCinematicLanguage: String,
    val thematicCore: String,
    val emotionalDirection: String,
    val characterMotivations: String,
    val sceneObjective: String,
    val audienceExpectation: String,
    val visualStorytellingNotes: String,
    val narrativeTensionScore: Int, // 1..10 measurable tension ramp
    val dramaticProgressionNote: String,
    val cinematicAtmosphere: String,
    val directorAdvice: String,
    val analysisSource: String,
    val isAiGenerated: Boolean,
    val decisionStatus: String = "SUGGESTED" // SUGGESTED, ACCEPTED, REJECTED, LOCKED
)

/**
 * Module 2: Story Intelligence 2.0 (non-destructive creative suggestions).
 */
data class StorySuggestionOption(
    val suggestionId: String,
    val focusArea: String, // OPENING_SEQUENCE, PLOT_TWIST, CHARACTER_ARC, SUSPENSE, ACTION_PROGRESSION, CLIMAX, ENDING, PLOT_HOLE_FIX, PACING
    val title: String,
    val rationale: String,
    val proposedStoryBeat: String,
    val status: String = "SUGGESTED" // SUGGESTED, ACCEPTED, REJECTED, LOCKED
)

data class StoryIntelligence2Report(
    val projectId: String,
    val movieTitle: String,
    val analysisSource: String,
    val isAiConnected: Boolean,
    val conceptStrengthSummary: String,
    val originalPlotHook: String,
    val openingSequenceAudit: String,
    val characterArcsAnalysis: String,
    val suspenseAndMysteryNotes: String,
    val actionAndAdventureNotes: String,
    val climaxConstructionNotes: String,
    val endingResonanceNotes: String,
    val detectedPlotHoles: List<String>,
    val pacingMetricsSummary: String,
    val suggestions: List<StorySuggestionOption>,
    val generatedAt: Long = System.currentTimeMillis()
)

/**
 * Module 3: Hollywood-Level Cinematic Shot Intelligence (all 10 camera setups).
 */
enum class HollywoodCameraMovement(val label: String, val defaultFps: Int) {
    DRONE("Aerial Drone Sweep", 24),
    TRACKING("Dynamic Tracking Follow", 24),
    CRANE("Sweeping Crane Reveal", 24),
    DOLLY("Precision Dolly Push-In", 24),
    HANDHELD("Intimate Handheld Verite", 24),
    STEADICAM("Continuous Steadicam Glide", 24),
    SLOW_MOTION("High-Speed Slow Motion", 120),
    CINEMATIC_CLOSE_UP("Anamorphic Close-Up", 24),
    WIDE_ESTABLISHING("IMAX Wide Establishing", 24),
    POV("Subjective First-Person POV", 24)
}

data class HollywoodShotRecommendation(
    val shotId: String,
    val sceneNumber: Int,
    val shotNumber: Int,
    val cameraMovementStyle: HollywoodCameraMovement,
    val cameraAngle: String,
    val lensCharacteristics: String,
    val shotSize: String,
    val cameraDistance: String,
    val depthOfField: String,
    val lightingDirection: String,
    val compositionRule: String,
    val focusTransition: String,
    val recommendedFps: Int,
    val cinematicMotionNote: String,
    val isEditable: Boolean = true,
    val status: String = "SUGGESTED", // SUGGESTED, EDITED, ACCEPTED, REJECTED, LOCKED
    val isLocked: Boolean = false
)

/**
 * Module 4: Character Performance Direction.
 */
data class CharacterPerformanceDirection(
    val directionId: String,
    val sceneNumber: Int,
    val characterName: String,
    val emotionalState: String,
    val facialExpressionCue: String,
    val bodyLanguageBlocking: String,
    val dialogueDeliveryCue: String,
    val movementTrajectory: String,
    val reactionCue: String,
    val sceneObjective: String,
    val relationshipDynamic: String,
    val imagePromptDirective: String,
    val videoMotionDirective: String,
    val voiceDirectionCue: String,
    val usesReferenceImage: Boolean,
    val referenceImageUri: String?,
    val consistencyDisclosure: String
)

/**
 * Module 5: Intelligent Scene Regeneration & Version History.
 */
enum class SceneImprovementGoal(val label: String, val directive: String) {
    MORE_REALISTIC_VISUALS("More Realistic Visuals", "Natural skin subsurface scattering, optically accurate anamorphic lens physics, organic film grain"),
    BETTER_CINEMATOGRAPHY("Better Cinematography", "Motivated three-point volumetric key light, foreground depth framing, deliberate rack focus"),
    STRONGER_EMOTIONAL_IMPACT("Stronger Emotional Impact", "Tighter reaction beats, vulnerable pauses, micro-expressions before spoken lines"),
    IMPROVED_EXPRESSION("Improved Character Expression", "Nuanced ocular intensity, subtle jaw tension, natural brow micro-movements"),
    BETTER_LIGHTING("Better Lighting", "High-contrast chiaroscuro sculpting with soft practical bounce light"),
    MORE_DRAMATIC_CAMERA("More Dramatic Camera Movement", "Measured orbital dolly push-in transitioning into low-angle hero hold"),
    IMPROVED_ACTION("Improved Action Choreography", "Clear spatial geography, readable kinetic impact beats, whip-pan anticipation"),
    BETTER_CONTINUITY("Better Visual Continuity", "Strict alignment of wardrobe, props, injury state, and lighting warmth from prior scene"),
    IMPROVED_DIALOGUE("Improved Dialogue Delivery", "Tighter rhythmic subtext, natural overlapping pacing, deliberate vocal modulation")
}

data class SceneRegenerationProposal(
    val revisionId: String,
    val projectId: String,
    val sceneNumber: Int,
    val versionNumber: Int,
    val goal: SceneImprovementGoal,
    val existingSceneSummary: String,
    val preservedCharacterRefs: List<String>,
    val preservedLocationRef: String,
    val previousAction: String,
    val previousEmotionalDirection: String,
    val previousPrompt: String,
    val proposedAction: String,
    val proposedEmotionalDirection: String,
    val proposedPrompt: String,
    val requiresApprovalBeforeCost: Boolean = true,
    val aiSource: String,
    val status: String
)

/**
 * Module 6: Honest Multi-Model AI Collaboration (all 16 requested specialists).
 */
enum class CollaborationAgentRole(val roleTitle: String, val responsibility: String) {
    AI_DIRECTOR("AI Director", "Leads genre language, thematic coherence, tension curve, and final creative sign-off."),
    STORY_WRITER("Story Writer", "Architects logline, three-act beats, plot hooks, climax, and plot-hole immunity."),
    SCREENPLAY_WRITER("Screenplay Writer", "Formats sluglines, physical action choreography, and scene transitions."),
    DIALOGUE_SPECIALIST("Dialogue Specialist", "Crafts character-authentic Hindi, English & Odia subtext and spoken rhythm."),
    CHARACTER_DIRECTOR("Character Director", "Directs facial expression, body language, objectives, and relational subtext."),
    CINEMATOGRAPHY_DIRECTOR("Cinematography Director", "Specifies lens focal lengths, camera movement, DoF, composition, and FPS."),
    STORYBOARD_ARTIST("Storyboard Artist", "Translates screenplay beats into framed shot lists and visual prompts."),
    VISUAL_DESIGN_SPECIALIST("Visual Design Specialist", "Controls production palette, atmosphere, lighting contrast, and textures."),
    VIDEO_PRODUCTION_SPECIALIST("Video Production Specialist", "Routes video synthesis only through verified configured video backends."),
    VOICE_DIRECTOR("Voice Director", "Provides speech modulation cues and validates local/cloud TTS backend availability."),
    MUSIC_DIRECTOR("Music Director", "Specifies adaptive score mood cues and checks audio track attachment."),
    SOUND_DESIGNER("Sound Designer", "Plans ambience, foley markers, and timeline SFX tracks."),
    VFX_SUPERVISOR("VFX Supervisor", "Defines compositing effects prompts without fabricating unrendered VFX streams."),
    CONTINUITY_SUPERVISOR("Continuity Supervisor", "Tracks 12 consecutive-scene continuity dimensions across characters, wardrobe & props."),
    FILM_EDITOR("Film Editor", "Audits timeline ordering, transition cuts, gaps, and multi-track synchronization."),
    QUALITY_CONTROL_SUPERVISOR("Quality Control Supervisor", "Enforces factual checks separating automated measurements from AI critique.")
}

enum class AgentExecutionBacking(val label: String) {
    LIVE_GEMINI_AI("LIVE CLOUD AI (Firebase AI Logic gemini-3.8-flash)"),
    LOCAL_ENGINE_VERIFIED("LOCAL DETERMINISTIC ENGINE (On-Device Room/Logic)"),
    NOT_CONFIGURED("NOT CONFIGURED (External Cloud Backend Missing)")
}

data class CollaborativeAgentResult(
    val role: CollaborationAgentRole,
    val backing: AgentExecutionBacking,
    val providerId: String,
    val outputSummary: String,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Module 7: Cinematic Quality Analyzer (Strictly separating measurable metrics vs subjective critique).
 */
data class QualityDimensionEvaluation(
    val dimensionName: String,
    val isMeasurable: Boolean,
    val numericScoreOutOf100: Int?, // null when asset is absent or purely subjective unmeasured
    val evaluationBasis: String, // e.g., "MEASURED_MEDIA_CHECK" or "SUBJECTIVE_AI_AUDIT" or "UNAVAILABLE"
    val summary: String,
    val improvementSuggestion: String
)

data class CinematicQualityAnalysisReport(
    val projectId: String,
    val sceneNumber: Int?,
    val overallMeasurableScore: Int, // Derived strictly from measurable DB/media facts
    val analysisSource: String,
    val dimensions: List<QualityDimensionEvaluation>,
    val strengths: List<String>,
    val weaknesses: List<String>,
    val improvementSuggestions: List<String>,
    val criticalWarnings: List<String>
)

/**
 * Module 8: Intelligent Production Optimizer.
 */
data class ProductionOptimizationReport(
    val projectId: String,
    val recommendedSceneOrder: List<Int>,
    val locationBatchGroups: Map<String, List<Int>>,
    val reusableCharacters: List<String>,
    val reusableLocations: List<String>,
    val duplicateAssetsDetected: Int,
    val preferredProviderCompatibilityNote: String,
    val outputSettingsCheck: String,
    val optimizationRecommendations: List<String>,
    val configuredPricingSummary: String,
    val requiresUserApprovalToApply: Boolean = true
)

/**
 * Module 9: 12-Dimension Consecutive-Scene Continuity Tracking.
 */
enum class ContinuityDimension(val label: String) {
    APPEARANCE("Character Appearance"),
    CLOTHING("Clothing & Wardrobe"),
    HAIRSTYLE("Hairstyle"),
    ACCESSORIES("Accessories"),
    CHARACTER_POSITION("Character Spatial Position"),
    LOCATION("Location Consistency"),
    TIME_OF_DAY("Time of Day"),
    WEATHER("Weather & Atmosphere"),
    PROPS("Props & Objects"),
    INJURIES("Injuries & Physical State"),
    CHRONOLOGY("Scene Chronology"),
    DIALOGUE_REFERENCE("Dialogue References")
}

data class ContinuityTrackingFinding(
    val warningKey: String,
    val fromSceneNumber: Int,
    val toSceneNumber: Int,
    val dimension: ContinuityDimension,
    val severity: String, // INFO, WARNING, CRITICAL
    val description: String,
    val recommendedFix: String,
    val userDecision: String = "PENDING" // PENDING, APPROVED, DISMISSED
)

/**
 * Module 10: Centralized Multi-Language Cinematic Prompt Studio.
 */
enum class PromptCategory(val label: String, val requiredCapabilityTag: String) {
    IMAGE_GENERATION("AI Image Generation", "IMAGE"),
    TEXT_TO_VIDEO("Text-to-Video", "VIDEO"),
    IMAGE_TO_VIDEO("Image-to-Video", "IMAGE_TO_VIDEO"),
    CHARACTER_REFERENCE("Character Reference", "IMAGE"),
    ENVIRONMENT("Environment Design", "IMAGE"),
    CAMERA_MOVEMENT("Camera Movement", "VIDEO"),
    LIGHTING("Lighting Design", "IMAGE"),
    ACTION_CHOREOGRAPHY("Action Choreography", "VIDEO"),
    FACIAL_EXPRESSION("Facial Expression", "IMAGE"),
    VOICE_GENERATION("Voice Generation", "VOICE"),
    SOUND_EFFECTS("Sound Effects", "AUDIO_SFX"),
    MUSIC_GENERATION("Music Generation", "AUDIO_MUSIC")
}

enum class PromptLanguage(val displayName: String) {
    ENGLISH("English"),
    HINDI("Hindi"),
    ODIA("Odia")
}

/**
 * Module 12: Advanced Movie Review Engine (strictly truthful about missing final MP4).
 */
data class AdvancedMovieReviewReport(
    val projectId: String,
    val movieTitle: String,
    val hasVerifiedRenderedMp4: Boolean,
    val analyzedAssetCount: Int,
    val reviewScopeDisclosure: String,
    val analysisSource: String,
    val storyCoherence: String,
    val characterDevelopment: String,
    val sceneTransitions: String,
    val emotionalProgression: String,
    val visualConsistency: String,
    val audioBalance: String,
    val dialogueClarity: String,
    val pacing: String,
    val climax: String,
    val ending: String,
    val directorVerdict: String,
    val status: String = "REVIEWED"
)
