package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

// ═══════════════════════════════════════════════════════════════════════════════
// PHASE 16 ENTITIES: Supreme AI Acting, Dialogue, Voice & Lip-Sync Engine
// ═══════════════════════════════════════════════════════════════════════════════

@Entity(tableName = "phase16_dialogue_lines")
data class DialogueLineItemEntity(
    @PrimaryKey val lineId: String,
    val projectId: String,
    val sceneNumber: Int,
    val speakingOrder: Int,
    val characterId: String,
    val characterName: String,
    val voiceProfileId: String,
    val language: String, // Hindi, English, Odia
    val primaryText: String,
    val hindiText: String,
    val englishText: String,
    val odiaText: String,
    val deliveryStyle: String,
    val emotionalState: String,
    val emotionalIntensity: Float = 0.7f,
    val listeningCharacterName: String = "",
    val reactionShotNote: String = "",
    val startTimeMs: Long = 0L,
    val endTimeMs: Long = 3500L,
    val durationMs: Long = 3500L,
    val audioCueId: String? = null,
    val audioFileUri: String? = null,
    val audioProviderId: String = "android-tts-local",
    val audioStatus: String = "PENDING", // PENDING, LOCAL_TTS_SYNTHESIZED, USER_IMPORTED, API_NOT_CONFIGURED, FAILED
    val pronunciationHints: String = "",
    val speakingSpeed: Float = 1.0f,
    val pitch: Float = 1.0f,
    val versionNumber: Int = 1,
    val approvalStatus: String = "DRAFT", // DRAFT, APPROVED, NEEDS_REVISION
    val aiSource: String = "Dialogue Director",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase16_dialogue_versions")
data class DialogueLineVersionEntity(
    @PrimaryKey val versionId: String,
    val lineId: String,
    val projectId: String,
    val sceneNumber: Int,
    val versionNumber: Int,
    val characterName: String,
    val language: String,
    val textSnapshot: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val audioFileUri: String?,
    val changeReason: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "phase16_acting_directions",
    primaryKeys = ["projectId", "sceneNumber", "characterId"]
)
data class ActingDirectionEntity(
    val projectId: String,
    val sceneNumber: Int,
    val characterId: String,
    val characterName: String,
    val emotionTag: String, // HAPPINESS, ANGER, SADNESS, FEAR, SURPRISE, CONFIDENCE, LOVE, SUSPENSE, DETERMINATION, EMOTIONAL_BREAKDOWN
    val emotionalIntensity: Float,
    val facialExpression: String,
    val eyeMovement: String,
    val bodyLanguage: String,
    val posture: String,
    val handGestures: String,
    val walkingStyle: String,
    val reactionTiming: String,
    val dialogueDelivery: String,
    val sceneSpecificDirection: String,
    val emotionalVoiceStyle: String, // QUIET_EMOTIONAL, ANGRY_SHOUTING, WHISPERING, CRYING, ROMANTIC, FEARFUL, CONFIDENT_ANNOUNCEMENT, ACTION_DIALOGUE, DRAMATIC_REACTION
    val descriptiveProviderCue: String,
    val preservesCharacterIdentityNote: String,
    val isApproved: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase16_voice_consents")
data class VoiceConsentRecordEntity(
    @PrimaryKey val consentId: String,
    val projectId: String,
    val characterId: String,
    val voiceOwnerName: String,
    val consentStatement: String,
    val explicitPermissionGranted: Boolean,
    val authorizedSampleUri: String,
    val sampleSourceType: String, // AUDIO_SAMPLE_ONLY (image URIs strictly rejected)
    val providerId: String,
    val policyComplianceNote: String,
    val isRevokedOrDeleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase16_lipsync_jobs")
data class LipSyncJobVersionEntity(
    @PrimaryKey val jobId: String,
    val projectId: String,
    val sceneNumber: Int,
    val lineId: String?,
    val characterId: String,
    val inputVideoUri: String,
    val inputAudioUri: String,
    val characterRefUri: String?,
    val language: String,
    val timingOffsetMs: Long,
    val durationMs: Long,
    val providerId: String,
    val jobStatus: String, // PENDING, VIDEO_AUDIO_VALIDATED, API_NOT_CONFIGURED, BLOCKED, FAILED, COMPLETED
    val speechSegmentsJson: String,
    val facialPreservationNotes: String,
    val outputVideoUri: String? = null,
    val versionNumber: Int = 1,
    val parentVersionId: String? = null,
    val errorOrHonestyReason: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "phase16_scene_voice_jobs",
    primaryKeys = ["projectId", "sceneNumber"]
)
data class SceneVoiceProductionJobEntity(
    val projectId: String,
    val sceneNumber: Int,
    val currentStep: String,
    val completedStepsCount: Int,
    val totalStepsCount: Int = 11,
    val overallStatus: String, // PENDING, RUNNING, AWAITING_APPROVAL, COMPLETED, API_NOT_CONFIGURED, BLOCKED, FAILED
    val spokenLinesCount: Int = 0,
    val synthesizedAudioCount: Int = 0,
    val continuityWarningsCount: Int = 0,
    val lipSyncStatus: String = "PENDING",
    val sceneApproved: Boolean = false,
    val statusDetail: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase16_audio_qc_reports")
data class AudioQcReportEntity(
    @PrimaryKey val qcId: String,
    val projectId: String,
    val sceneNumber: Int?,
    val overallStatus: String, // READY, WARNING, BLOCKED
    val checksJson: String,
    val warningsJson: String,
    val blockingReasonsJson: String,
    val summary: String,
    val createdAt: Long = System.currentTimeMillis()
)
