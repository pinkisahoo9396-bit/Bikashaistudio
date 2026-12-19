package com.example.character14

import com.example.data.local.*

enum class ReferenceAngleType(val id: String, val label: String) {
    FRONT_FACE("FRONT_FACE", "Front Face"),
    LEFT_PROFILE("LEFT_PROFILE", "Left Side Profile"),
    RIGHT_PROFILE("RIGHT_PROFILE", "Right Side Profile"),
    THREE_QUARTER("THREE_QUARTER", "3/4 View"),
    FULL_BODY("FULL_BODY", "Full Body"),
    SIDE_BODY("SIDE_BODY", "Side Body"),
    EXPRESSION("EXPRESSION", "Expression Reference"),
    COSTUME("COSTUME", "Costume Reference"),
    ACTION_POSE("ACTION_POSE", "Action Pose Reference")
}

enum class EmotionalPerformanceState(val label: String, val facialCue: String, val postureCue: String) {
    HAPPY("Happy", "Soft lifted cheeks, genuine eye crinkles, relaxed brow", "Open upright shoulders, buoyant weight shift"),
    SAD("Sad", "Slightly lowered gaze, tense lower lip, heavy eyelids", "Dropped shoulders, inward protective posture"),
    ANGRY("Angry", "Furrowed brow, clenched jaw, narrowed focused eyes", "Forward-leaning squared shoulders, rigid stance"),
    FEAR("Fear", "Widened eyes, raised inner brows, parted tense lips", "Recoiled torso, guarded hands near chest"),
    LOVE("Love", "Warm softened gaze, gentle half-smile, dilated eye light", "Leaning calmly toward partner, relaxed open hands"),
    DETERMINED("Determined", "Set jaw, steady locked gaze, level brow", "Grounded athletic stance, forward chin alignment"),
    SURPRISED("Surprised", "Elevated brows, widened iris visibility, sudden inhale", "Suspended mid-step recoil, alert head tilt"),
    CALM("Calm", "Neutral relaxed brow, steady breathing cadence, composed eyes", "Balanced centered posture, unhurried stillness")
}

data class CharacterLockStateUpdate(
    val lockFace: Boolean? = null,
    val lockHair: Boolean? = null,
    val lockClothing: Boolean? = null,
    val lockAccessories: Boolean? = null,
    val lockBody: Boolean? = null,
    val lockDistinctive: Boolean? = null,
    val lockVoice: Boolean? = null
)

data class ConsistencyDriftWarning(
    val sceneNumber: Int,
    val characterId: String,
    val characterName: String,
    val category: String, // FACE, HAIR, CLOTHING, INJURIES, PROPS, LIGHTING, COSTUME_SHIFT, VISUAL_DRIFT, MISSING_REF
    val severity: String, // CRITICAL, WARNING, INFO
    val description: String,
    val recommendation: String
)

data class CharacterConsistencyAuditResult(
    val projectId: String,
    val charactersAudited: Int,
    val scenesAudited: Int,
    val pixelSimilarityNote: String,
    val warnings: List<ConsistencyDriftWarning>,
    val passedChecks: List<String>,
    val disclaimer: String = "Automated checks verify metadata continuity and optional pixel histogram similarity. Generative AI video/image models cannot guarantee 100% geometric identity lock across shots."
)

data class CharacterPromptPack(
    val characterId: String,
    val characterName: String,
    val targetProviderId: String,
    val providerSupportsReferences: Boolean,
    val attachedReferenceUris: List<String>,
    val compiledConsistencyPrompt: String,
    val warnings: List<String>
)

data class VoiceConsentValidationResult(
    val isAllowed: Boolean,
    val providerId: String,
    val reason: String,
    val requiresExplicitConsent: Boolean,
    val requiresExternalApiConfig: Boolean
)

data class CharacterDashboardSummary(
    val projectId: String,
    val totalCharacters: Int,
    val lockedCharacters: Int,
    val approvedCharacters: Int,
    val totalReferenceImages: Int,
    val approvedReferenceImages: Int,
    val charactersMissingReferences: List<String>,
    val activeCostumeCount: Int,
    val mappedSceneLinksCount: Int,
    val consistencyWarningsCount: Int,
    val recentCharacterUpdates: List<String>
)
