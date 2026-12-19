package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

// ═══════════════════════════════════════════════════════════════════════════════
// PHASE 17 ENTITIES: Supreme AI Music Composer, Sound Design & Cinematic Audio
// ═══════════════════════════════════════════════════════════════════════════════

@Entity(tableName = "phase17_audio_assets")
data class AudioCompositionAssetEntity(
    @PrimaryKey val assetId: String,
    val projectId: String,
    val sceneNumber: Int? = null,
    val characterId: String? = null,
    val category: String, // GENERATED_MUSIC, BGM_SCORE, CHARACTER_THEME, SFX, ENVIRONMENTAL_AUDIO, ACTION_SFX, FOLEY, DIALOGUE_AUDIO, FINAL_MIX
    val subCategory: String, // e.g., Romantic, Hero Introduction, Punch, Forest Ambience, Slow-Mo Impact
    val title: String,
    val promptOrDescription: String,
    val genre: String = "Action Drama",
    val atmosphere: String = "Dramatic",
    val language: String = "Hindi",
    val culturalInfluence: String = "Indian Cinematic Orchestral",
    val instruments: String = "Strings, Bansuri, Taiko, Sub Bass",
    val tempoBpm: Int = 110,
    val intensityLevel: Float = 0.75f,
    val durationMs: Long = 6000L,
    val format: String = "WAV", // WAV, M4A, AAC, MP3
    val filePath: String? = null,
    val fileSizeBytes: Long = 0L,
    val providerId: String = "local-dsp-synth",
    val providerStatus: String = "LOCAL_PCM_SYNTH", // LOCAL_PCM_SYNTH, LOCAL_AAC_ENCODED, USER_IMPORTED, API_NOT_CONFIGURED, FAILED
    val licenseType: String = "ORIGINAL_PROCEDURAL_ROYALTY_FREE", // ORIGINAL_PROCEDURAL_ROYALTY_FREE, USER_LICENSED, CLOUD_COMMERCIAL_PENDING
    val licenseNotes: String = "Original on-device DSP composition; safe for film timelines without third-party sample claims.",
    val versionNumber: Int = 1,
    val parentVersionId: String? = null,
    val isApproved: Boolean = false,
    val isOriginalPreserved: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "phase17_character_audio_identities",
    primaryKeys = ["projectId", "characterId"]
)
data class CharacterAudioIdentityEntity(
    val projectId: String,
    val characterId: String,
    val characterName: String,
    val characterRole: String, // HERO, HEROINE, VILLAIN, SUPPORTING
    val motifSignature: String,
    val scaleAndInstruments: String,
    val themeMusicAssetId: String? = null,
    val entranceSoundAssetId: String? = null,
    val transitionSoundAssetId: String? = null,
    val defaultIntensity: Float = 0.8f,
    val linkedSceneNumbersJson: String = "[]",
    val linkedVoiceProfileId: String? = null,
    val continuityAcrossScenes: Boolean = true,
    val isApproved: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase17_audio_timeline_clips")
data class AudioTimelineClipEntity(
    @PrimaryKey val clipId: String,
    val projectId: String,
    val sceneNumber: Int? = null,
    val trackType: String, // DIALOGUE, CHARACTER_VOICES, BACKGROUND_MUSIC, SOUND_EFFECTS, ENVIRONMENTAL_AMBIENCE, FOLEY, CINEMATIC_TRANSITIONS, NARRATION
    val assetId: String? = null,
    val title: String,
    val filePath: String? = null,
    val language: String = "Hindi",
    val startOffsetMs: Long = 0L,
    val durationMs: Long = 4000L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 4000L,
    val volume: Float = 0.85f, // 0.0f .. 1.5f
    val pan: Float = 0.0f, // -1.0f (L) .. +1.0f (R)
    val fadeInMs: Long = 200L,
    val fadeOutMs: Long = 350L,
    val isLooping: Boolean = false,
    val isMuted: Boolean = false,
    val isSolo: Boolean = false,
    val eqLowDb: Float = 0f,
    val eqMidDb: Float = 0f,
    val eqHighDb: Float = 0f,
    val compressionRatio: Float = 1.5f,
    val reverbMix: Float = 0.1f,
    val noiseReductionAmount: Float = 0.0f,
    val transitionStyle: String = "CROSSFADE",
    val versionNumber: Int = 1,
    val isApproved: Boolean = false,
    val syncedVideoOffsetMs: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase17_audio_timeline_versions")
data class AudioTimelineVersionEntity(
    @PrimaryKey val versionId: String,
    val projectId: String,
    val sceneNumber: Int? = null,
    val versionNumber: Int,
    val snapshotLabel: String,
    val clipsSnapshotJson: String,
    val mixParametersJson: String,
    val mixedOutputAssetId: String? = null,
    val mixedOutputPath: String? = null,
    val measuredLoudnessLufs: Double = -18.0,
    val measuredPeakAmplitude: Double = 0.5,
    val clippingDetected: Boolean = false,
    val isApproved: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "phase17_scene_audio_plans",
    primaryKeys = ["projectId", "sceneNumber"]
)
data class SceneAudioDirectorPlanEntity(
    val projectId: String,
    val sceneNumber: Int,
    val emotionalAtmosphere: String,
    val characterActionsSummary: String,
    val environmentMatch: String,
    val dialogueSectionsCount: Int,
    val recommendedBgm: String,
    val recommendedSfxJson: String,
    val recommendedAmbience: String,
    val recommendedTransition: String,
    val placementPlanSummary: String,
    val completedStepsCount: Int = 0, // 0..12
    val totalStepsCount: Int = 12,
    val approvalStatus: String = "PENDING_APPROVAL", // PENDING_APPROVAL, APPROVED, PRESERVED_EXISTING, BLOCKED
    val videoSyncStatus: String = "AWAITING_VIDEO_SYNC", // SYNCED_WITH_VIDEO, AWAITING_VIDEO_SYNC, MISMATCH_WARNING
    val language: String = "Hindi",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase17_audio_provider_statuses")
data class AudioProviderStatusRecordEntity(
    @PrimaryKey val providerId: String,
    val displayName: String,
    val category: String, // AI_MUSIC, AI_SFX, TTS_VOICE, AUDIO_ENHANCE, AUDIO_PROCESSING
    val capabilitiesJson: String,
    val connectionStatus: String, // LOCAL_READY, CONNECTED_VERIFIED, UNCONFIGURED, CLIENT_KEY_UNVERIFIED, CONNECTION_FAILED
    val configStatus: String,
    val lastTestedAt: Long? = null,
    val lastTestResult: String = "Not tested yet",
    val lastErrorMessage: String? = null,
    val licensingRestrictionNote: String = "",
    val requiresPaidApproval: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase17_audio_exports")
data class AudioMixExportRecordEntity(
    @PrimaryKey val exportId: String,
    val projectId: String,
    val sceneNumber: Int? = null,
    val exportScope: String, // INDIVIDUAL_TRACK, SCENE_AUDIO, MOVIE_SOUNDTRACK, FINAL_MIXED_AUDIO
    val requestedFormat: String, // WAV, M4A, AAC, MP3
    val actualFormat: String,
    val outputFileName: String,
    val outputFilePath: String? = null,
    val fileSizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val progressPercent: Int = 0,
    val exportStatus: String, // PENDING, PROCESSING, COMPLETED, UNSUPPORTED_FORMAT, BLOCKED, FAILED
    val qcStatus: String = "WARNING", // READY, WARNING, BLOCKED
    val statusDetail: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
