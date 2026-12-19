package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Phase 24: Character voice profile persisted per project + character, reusable across all movie scenes.
 */
@Entity(tableName = "phase24_voice_profiles")
data class CharacterVoiceProfileEntity(
    @PrimaryKey val profileId: String,
    val projectId: String,
    val characterId: String,
    val characterName: String,
    val archetype: String, // HERO, HEROINE, VILLAIN, SUPPORTING
    val language: String, // HINDI, ENGLISH, ODIA
    val defaultEmotion: String, // HAPPY, SAD, ANGRY, FEAR, ROMANTIC, SERIOUS, POWERFUL
    val pitch: Float,
    val speakingSpeed: Float,
    val timbreDescription: String,
    val preferredProviderId: String,
    val providerVoiceId: String,
    val isApproved: Boolean,
    val currentVersion: Int,
    val voiceCloningConsentGranted: Boolean,
    val voiceCloningOwnerName: String,
    val voiceCloningConsentStatement: String,
    val voiceCloningAuthorizedProviderId: String?,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Version history snapshots whenever a character voice profile is created, edited, or approved.
 */
@Entity(tableName = "phase24_voice_profile_versions")
data class VoiceProfileVersionEntity(
    @PrimaryKey val versionId: String,
    val profileId: String,
    val projectId: String,
    val characterId: String,
    val versionNumber: Int,
    val archetype: String,
    val language: String,
    val defaultEmotion: String,
    val pitch: Float,
    val speakingSpeed: Float,
    val timbreDescription: String,
    val preferredProviderId: String,
    val isApprovedSnapshot: Boolean,
    val changeNote: String,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Character-to-dialogue mapping connecting a movie scene, character, voice profile version, and real audio asset.
 */
@Entity(tableName = "phase24_dialogue_mappings")
data class CharacterDialogueMappingEntity(
    @PrimaryKey val mappingId: String,
    val projectId: String,
    val sceneNumber: Int,
    val speakingOrder: Int,
    val characterId: String,
    val characterName: String,
    val voiceProfileId: String,
    val voiceProfileVersion: Int,
    val language: String, // HINDI, ENGLISH, ODIA
    val emotion: String, // HAPPY..POWERFUL
    val dialogueText: String,
    val deliveryNotes: String,
    val startOffsetMs: Long,
    val durationMs: Long,
    val audioFilePath: String?,
    val audioProviderId: String?,
    val audioStatus: String, // NO_AUDIO_YET, LOCAL_TTS_READY, IMPORTED_VERIFIED, CLOUD_VERIFIED, API_NOT_CONFIGURED, FAILED
    val isApproved: Boolean,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Scene-based background music plan with duration, intensity, and honest generation status.
 */
@Entity(tableName = "phase24_music_plans")
data class SceneMusicPlanEntity(
    @PrimaryKey val planId: String,
    val projectId: String,
    val sceneNumber: Int,
    val title: String,
    val category: String, // ACTION, SUSPENSE, HORROR, ROMANCE, EMOTIONAL, COMEDY, THRILLER, PATRIOTIC
    val durationSeconds: Int,
    val intensity: Float, // 0.0..1.0
    val tempoBpm: Int,
    val moodPrompt: String,
    val instrumentationNotes: String,
    val providerId: String,
    val status: String, // PLANNED_LOCAL, API_NOT_CONFIGURED, IMPORTED_VERIFIED, GENERATED_VERIFIED, FAILED
    val audioFilePath: String?,
    val licenseAttribution: String,
    val isApproved: Boolean,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Character musical themes and recurring musical motifs across scenes.
 */
@Entity(tableName = "phase24_character_motifs")
data class CharacterMusicalMotifEntity(
    @PrimaryKey val motifId: String,
    val projectId: String,
    val characterId: String,
    val characterName: String,
    val themeTitle: String,
    val category: String,
    val leadInstrument: String,
    val keySignature: String,
    val recurringScenesCsv: String,
    val motifNotes: String,
    val referenceAudioPath: String?,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Sound design SFX and scene ambience placements (supports licensed audio asset import).
 */
@Entity(tableName = "phase24_sound_cues")
data class SoundDesignCueEntity(
    @PrimaryKey val cueId: String,
    val projectId: String,
    val sceneNumber: Int,
    val category: String, // FOOTSTEPS..ENVIRONMENT
    val title: String,
    val isAmbience: Boolean,
    val placementStartMs: Long,
    val durationMs: Long,
    val volume: Float,
    val isMuted: Boolean,
    val importedAudioPath: String?,
    val licenseAttribution: String,
    val verifiedAudioFormat: String?,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Lip-Sync synchronization session linking character dialogue, real voice audio, and scene video.
 */
@Entity(tableName = "phase24_lipsync_sessions")
data class LipSyncSessionEntity(
    @PrimaryKey val sessionId: String,
    val projectId: String,
    val sceneNumber: Int,
    val characterId: String,
    val characterName: String,
    val dialogueMappingId: String?,
    val voiceAudioPath: String?,
    val sceneVideoPath: String?,
    val linkedVideoAssetId: String?,
    val dialogueStartMs: Long,
    val dialogueDurationMs: Long,
    val avOffsetMs: Long,
    val providerId: String,
    val providerJobId: String?,
    val status: String, // LipSyncStatus enum name
    val outputVideoPath: String?,
    val statusDetail: String,
    val userApprovedPaid: Boolean,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Multi-track Audio Timeline clips across all 5 Phase 24 tracks:
 * DIALOGUE, BACKGROUND_MUSIC, SOUND_EFFECTS, AMBIENT_SOUND, LIP_SYNC_TIMING.
 */
@Entity(tableName = "phase24_audio_timeline_clips")
data class Phase24AudioTimelineClipEntity(
    @PrimaryKey val clipId: String,
    val projectId: String,
    val sceneNumber: Int,
    val trackType: String, // AudioTrackType enum name
    val title: String,
    val sourceAudioPath: String?,
    val linkedEntityId: String?,
    val linkedVideoAssetId: String?,
    val startOffsetMs: Long,
    val durationMs: Long,
    val trimStartMs: Long,
    val trimEndMs: Long,
    val volume: Float,
    val isMuted: Boolean,
    val videoSyncOffsetMs: Long,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Persistent job tracker for paid/cloud audio & lip-sync requests with explicit user cost approval.
 */
@Entity(tableName = "phase24_audio_jobs")
data class Phase24AudioJobEntity(
    @PrimaryKey val jobId: String,
    val projectId: String,
    val sceneNumber: Int,
    val jobType: String, // Phase24AudioJobType
    val providerId: String,
    val targetEntityId: String,
    val providerJobId: String?,
    val userApprovedPaid: Boolean,
    val estimatedCostUsd: Double?,
    val status: String, // Phase24JobStatus
    val outputFilePath: String?,
    val statusMessage: String,
    val errorMessage: String?,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
