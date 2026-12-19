package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface Phase24VoiceProfileDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: CharacterVoiceProfileEntity)

    @Query("SELECT * FROM phase24_voice_profiles WHERE projectId = :projectId ORDER BY characterName ASC")
    fun observeProfiles(projectId: String): Flow<List<CharacterVoiceProfileEntity>>

    @Query("SELECT * FROM phase24_voice_profiles WHERE projectId = :projectId ORDER BY characterName ASC")
    suspend fun getProfiles(projectId: String): List<CharacterVoiceProfileEntity>

    @Query("SELECT * FROM phase24_voice_profiles WHERE profileId = :profileId LIMIT 1")
    suspend fun getProfileById(profileId: String): CharacterVoiceProfileEntity?

    @Query("SELECT * FROM phase24_voice_profiles WHERE projectId = :projectId AND characterId = :characterId LIMIT 1")
    suspend fun getProfileForCharacter(projectId: String, characterId: String): CharacterVoiceProfileEntity?

    @Query("DELETE FROM phase24_voice_profiles WHERE profileId = :profileId")
    suspend fun deleteProfile(profileId: String)
}

@Dao
interface Phase24VoiceProfileVersionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVersion(version: VoiceProfileVersionEntity)

    @Query("SELECT * FROM phase24_voice_profile_versions WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeVersionsForProject(projectId: String): Flow<List<VoiceProfileVersionEntity>>

    @Query("SELECT * FROM phase24_voice_profile_versions WHERE profileId = :profileId ORDER BY versionNumber DESC, createdAt DESC")
    suspend fun getVersionsForProfile(profileId: String): List<VoiceProfileVersionEntity>
}

@Dao
interface Phase24DialogueMappingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMapping(mapping: CharacterDialogueMappingEntity)

    @Query("SELECT * FROM phase24_dialogue_mappings WHERE projectId = :projectId ORDER BY sceneNumber ASC, speakingOrder ASC, startOffsetMs ASC")
    fun observeMappings(projectId: String): Flow<List<CharacterDialogueMappingEntity>>

    @Query("SELECT * FROM phase24_dialogue_mappings WHERE projectId = :projectId ORDER BY sceneNumber ASC, speakingOrder ASC, startOffsetMs ASC")
    suspend fun getMappings(projectId: String): List<CharacterDialogueMappingEntity>

    @Query("SELECT * FROM phase24_dialogue_mappings WHERE projectId = :projectId AND sceneNumber = :sceneNumber ORDER BY speakingOrder ASC, startOffsetMs ASC")
    suspend fun getMappingsForScene(projectId: String, sceneNumber: Int): List<CharacterDialogueMappingEntity>

    @Query("SELECT * FROM phase24_dialogue_mappings WHERE mappingId = :mappingId LIMIT 1")
    suspend fun getMappingById(mappingId: String): CharacterDialogueMappingEntity?

    @Query("DELETE FROM phase24_dialogue_mappings WHERE mappingId = :mappingId")
    suspend fun deleteMapping(mappingId: String)
}

@Dao
interface Phase24MusicPlanDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlan(plan: SceneMusicPlanEntity)

    @Query("SELECT * FROM phase24_music_plans WHERE projectId = :projectId ORDER BY sceneNumber ASC, updatedAt DESC")
    fun observePlans(projectId: String): Flow<List<SceneMusicPlanEntity>>

    @Query("SELECT * FROM phase24_music_plans WHERE projectId = :projectId ORDER BY sceneNumber ASC, updatedAt DESC")
    suspend fun getPlans(projectId: String): List<SceneMusicPlanEntity>

    @Query("SELECT * FROM phase24_music_plans WHERE planId = :planId LIMIT 1")
    suspend fun getPlanById(planId: String): SceneMusicPlanEntity?

    @Query("DELETE FROM phase24_music_plans WHERE planId = :planId")
    suspend fun deletePlan(planId: String)
}

@Dao
interface Phase24CharacterMotifDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMotif(motif: CharacterMusicalMotifEntity)

    @Query("SELECT * FROM phase24_character_motifs WHERE projectId = :projectId ORDER BY characterName ASC, themeTitle ASC")
    fun observeMotifs(projectId: String): Flow<List<CharacterMusicalMotifEntity>>

    @Query("SELECT * FROM phase24_character_motifs WHERE projectId = :projectId ORDER BY characterName ASC, themeTitle ASC")
    suspend fun getMotifs(projectId: String): List<CharacterMusicalMotifEntity>

    @Query("DELETE FROM phase24_character_motifs WHERE motifId = :motifId")
    suspend fun deleteMotif(motifId: String)
}

@Dao
interface Phase24SoundDesignCueDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCue(cue: SoundDesignCueEntity)

    @Query("SELECT * FROM phase24_sound_cues WHERE projectId = :projectId ORDER BY sceneNumber ASC, placementStartMs ASC")
    fun observeCues(projectId: String): Flow<List<SoundDesignCueEntity>>

    @Query("SELECT * FROM phase24_sound_cues WHERE projectId = :projectId ORDER BY sceneNumber ASC, placementStartMs ASC")
    suspend fun getCues(projectId: String): List<SoundDesignCueEntity>

    @Query("SELECT * FROM phase24_sound_cues WHERE cueId = :cueId LIMIT 1")
    suspend fun getCueById(cueId: String): SoundDesignCueEntity?

    @Query("DELETE FROM phase24_sound_cues WHERE cueId = :cueId")
    suspend fun deleteCue(cueId: String)
}

@Dao
interface Phase24LipSyncSessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: LipSyncSessionEntity)

    @Query("SELECT * FROM phase24_lipsync_sessions WHERE projectId = :projectId ORDER BY sceneNumber ASC, updatedAt DESC")
    fun observeSessions(projectId: String): Flow<List<LipSyncSessionEntity>>

    @Query("SELECT * FROM phase24_lipsync_sessions WHERE projectId = :projectId ORDER BY sceneNumber ASC, updatedAt DESC")
    suspend fun getSessions(projectId: String): List<LipSyncSessionEntity>

    @Query("SELECT * FROM phase24_lipsync_sessions WHERE sessionId = :sessionId LIMIT 1")
    suspend fun getSessionById(sessionId: String): LipSyncSessionEntity?

    @Query("DELETE FROM phase24_lipsync_sessions WHERE sessionId = :sessionId")
    suspend fun deleteSession(sessionId: String)
}

@Dao
interface Phase24AudioTimelineClipDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClip(clip: Phase24AudioTimelineClipEntity)

    @Query("SELECT * FROM phase24_audio_timeline_clips WHERE projectId = :projectId ORDER BY sceneNumber ASC, trackType ASC, startOffsetMs ASC")
    fun observeClips(projectId: String): Flow<List<Phase24AudioTimelineClipEntity>>

    @Query("SELECT * FROM phase24_audio_timeline_clips WHERE projectId = :projectId ORDER BY sceneNumber ASC, trackType ASC, startOffsetMs ASC")
    suspend fun getClips(projectId: String): List<Phase24AudioTimelineClipEntity>

    @Query("SELECT * FROM phase24_audio_timeline_clips WHERE clipId = :clipId LIMIT 1")
    suspend fun getClipById(clipId: String): Phase24AudioTimelineClipEntity?

    @Query("DELETE FROM phase24_audio_timeline_clips WHERE clipId = :clipId")
    suspend fun deleteClip(clipId: String)
}

@Dao
interface Phase24AudioJobDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJob(job: Phase24AudioJobEntity)

    @Query("SELECT * FROM phase24_audio_jobs WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeJobs(projectId: String): Flow<List<Phase24AudioJobEntity>>

    @Query("SELECT * FROM phase24_audio_jobs WHERE projectId = :projectId ORDER BY createdAt DESC")
    suspend fun getJobs(projectId: String): List<Phase24AudioJobEntity>

    @Query("SELECT * FROM phase24_audio_jobs WHERE jobId = :jobId LIMIT 1")
    suspend fun getJobById(jobId: String): Phase24AudioJobEntity?
}
