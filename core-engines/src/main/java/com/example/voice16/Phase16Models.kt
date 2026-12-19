package com.example.voice16

import com.example.data.local.*
import com.example.director.VerifiedProviderStatus

enum class ActingEmotion(val label: String, val suggestedPitchDelta: Float, val suggestedRateDelta: Float) {
    HAPPINESS("Happiness", 1.08f, 1.05f),
    ANGER("Anger", 0.94f, 1.12f),
    SADNESS("Sadness", 0.90f, 0.86f),
    FEAR("Fear", 1.12f, 1.15f),
    SURPRISE("Surprise", 1.14f, 1.08f),
    CONFIDENCE("Confidence", 0.96f, 0.98f),
    LOVE("Love", 1.02f, 0.90f),
    SUSPENSE("Suspense", 0.92f, 0.88f),
    DETERMINATION("Determination", 0.95f, 1.00f),
    EMOTIONAL_BREAKDOWN("Emotional Breakdown", 0.98f, 0.82f)
}

enum class EmotionalVoiceStyle(
    val label: String,
    val deliveryDescriptor: String,
    val pitchFactor: Float,
    val speedFactor: Float
) {
    QUIET_EMOTIONAL("Quiet Emotional Dialogue", "Soft breath support, intimate low projection, slight vocal tremble.", 0.95f, 0.86f),
    ANGRY_SHOUTING("Angry Shouting", "High chest resonance, sharp plosives, forceful clipped endings.", 1.04f, 1.14f),
    WHISPERING("Whispering", "Airy close-mic delivery, minimal vocal cord rumble, urgent secrecy.", 0.98f, 0.90f),
    CRYING("Crying", "Fractured breath cadence, trembling pitch contour, swallowed syllables.", 1.06f, 0.80f),
    ROMANTIC("Romantic Conversation", "Warm timbre, gentle legato phrasing, relaxed cadence.", 0.99f, 0.91f),
    FEARFUL("Fearful Speech", "Tight throat resonance, accelerated uneven pacing, caught breaths.", 1.12f, 1.16f),
    CONFIDENT_ANNOUNCEMENT("Confident Announcement", "Grounded bass stability, clear articulation, deliberate pauses.", 0.94f, 0.97f),
    ACTION_DIALOGUE("Action Dialogue", "Urgent elevated stamina, punchy short sentences over ambient commotion.", 1.02f, 1.15f),
    DRAMATIC_REACTION("Dramatic Reaction", "Sudden intake of breath, crisp stressed operative word, reflective beat.", 1.03f, 0.95f)
}

enum class AudioQcDecisionStatus(val label: String) {
    READY("READY"),
    WARNING("WARNING"),
    BLOCKED("BLOCKED")
}

data class SpeechProviderCapability(
    val providerId: String,
    val displayName: String,
    val category: String, // SPEECH_TTS, VOICE_CLONING, LIP_SYNC
    val isLocalOnDevice: Boolean,
    val isCloudApiConfigured: Boolean,
    val status: VerifiedProviderStatus,
    val supportedLanguages: List<String>,
    val supportedVoiceIds: List<String>,
    val supportsPitchControl: Boolean,
    val supportsSpeedControl: Boolean,
    val supportsDedicatedEmotionParam: Boolean,
    val requiresPaidApproval: Boolean,
    val documentationSummary: String,
    val honestyNote: String
)

data class CharacterVoiceProfileExtended(
    val baseVoiceDna: CharacterVoiceDnaEntity,
    val tone: String = "Warm Dramatic",
    val voiceTexture: String = "Natural Clear Timbre",
    val emotionalRange: String = "Restrained to Intense",
    val pronunciationNotes: String = ""
)

data class DialogueGenerationRequest(
    val projectId: String,
    val sceneNumber: Int,
    val sceneSituation: String,
    val genre: String,
    val language: String, // Hindi, English, Odia
    val regionalPreference: String = "Standard Literary & Conversational",
    val deliveryStyle: String = "Natural Cinematic",
    val emotion: ActingEmotion = ActingEmotion.DETERMINATION,
    val characterIds: List<String> = emptyList(),
    val storyContext: String = ""
)

data class DialogueMultilingualAdaptationResult(
    val lineId: String,
    val sourceLanguage: String,
    val targetLanguage: String,
    val literalTranslation: String,
    val culturalAdaptation: String,
    val aiSource: String,
    val requiresUserApprovalBeforeReplace: Boolean = true
)

data class AudioFileInspection(
    val fileUri: String?,
    val exists: Boolean,
    val formatLabel: String,
    val isSupportedFormat: Boolean,
    val isValidAudioHeader: Boolean,
    val fileSizeBytes: Long,
    val durationMs: Long,
    val sampleRateHz: Int,
    val rmsAmplitude: Double,
    val peakAmplitude: Double,
    val isSilent: Boolean,
    val isClipping: Boolean,
    val issueSummary: String?
)

data class AudioContinuityWarningItem(
    val sceneNumber: Int,
    val lineId: String?,
    val category: String, // VOICE_CONSISTENCY, LANGUAGE, OWNERSHIP, TIMING, MISSING_DIALOGUE, DUPLICATE_DIALOGUE, VOLUME_JUMP, GAP, OVERLAP, TRANSITION
    val severity: String, // WARNING, CRITICAL, INFO
    val message: String
)

data class AudioContinuityReport(
    val projectId: String,
    val passedChecks: List<String>,
    val warnings: List<AudioContinuityWarningItem>,
    val isClean: Boolean
)

data class AudioQcCheckRow(
    val checkName: String,
    val status: AudioQcDecisionStatus,
    val detail: String
)

data class AudioQualityControlReport(
    val qcId: String,
    val projectId: String,
    val sceneNumber: Int?,
    val overallStatus: AudioQcDecisionStatus,
    val checks: List<AudioQcCheckRow>,
    val warnings: List<String>,
    val blockingReasons: List<String>,
    val summary: String
)

data class MultiCharacterConversationTrack(
    val sceneNumber: Int,
    val characterId: String,
    val characterName: String,
    val voiceProfileId: String,
    val linesCount: Int,
    val totalSpeakingDurationMs: Long,
    val lineAudioUris: List<String>
)

data class AudioExportResult(
    val success: Boolean,
    val outputFilePath: String?,
    val fileSizeBytes: Long,
    val durationMs: Long,
    val exportedTracksCount: Int,
    val message: String
)

data class VoiceLipSyncWorkspaceSnapshot(
    val projectId: String = "proj-p16",
    val selectedSceneNumber: Int = 1,
    val paidGenerationApproved: Boolean = false,
    val providerCapabilities: List<SpeechProviderCapability> = emptyList(),
    val characters: List<SupremeCharacterProfileEntity> = emptyList(),
    val voiceProfiles: List<CharacterVoiceDnaEntity> = emptyList(),
    val dialogueLines: List<DialogueLineItemEntity> = emptyList(),
    val dialogueVersions: List<DialogueLineVersionEntity> = emptyList(),
    val actingDirections: List<ActingDirectionEntity> = emptyList(),
    val voiceConsents: List<VoiceConsentRecordEntity> = emptyList(),
    val lipSyncJobs: List<LipSyncJobVersionEntity> = emptyList(),
    val sceneJobs: List<SceneVoiceProductionJobEntity> = emptyList(),
    val continuityReport: AudioContinuityReport? = null,
    val latestQcReport: AudioQualityControlReport? = null,
    val conversationTracks: List<MultiCharacterConversationTrack> = emptyList(),
    val lastExportResult: AudioExportResult? = null
)
