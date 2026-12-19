package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DialogueLineItemDao {
    @Query("SELECT * FROM phase16_dialogue_lines WHERE projectId = :projectId ORDER BY sceneNumber ASC, speakingOrder ASC, startTimeMs ASC")
    fun observeLinesForProject(projectId: String): Flow<List<DialogueLineItemEntity>>

    @Query("SELECT * FROM phase16_dialogue_lines WHERE projectId = :projectId ORDER BY sceneNumber ASC, speakingOrder ASC, startTimeMs ASC")
    suspend fun getLinesForProject(projectId: String): List<DialogueLineItemEntity>

    @Query("SELECT * FROM phase16_dialogue_lines WHERE projectId = :projectId AND sceneNumber = :sceneNumber ORDER BY speakingOrder ASC, startTimeMs ASC")
    suspend fun getLinesForScene(projectId: String, sceneNumber: Int): List<DialogueLineItemEntity>

    @Query("SELECT * FROM phase16_dialogue_lines WHERE lineId = :lineId LIMIT 1")
    suspend fun getLineById(lineId: String): DialogueLineItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLine(line: DialogueLineItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(lines: List<DialogueLineItemEntity>)

    @Query("DELETE FROM phase16_dialogue_lines WHERE lineId = :lineId")
    suspend fun deleteLine(lineId: String)

    @Query("DELETE FROM phase16_dialogue_lines WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface DialogueLineVersionDao {
    @Query("SELECT * FROM phase16_dialogue_versions WHERE projectId = :projectId ORDER BY createdAt DESC")
    suspend fun getVersionsForProject(projectId: String): List<DialogueLineVersionEntity>

    @Query("SELECT * FROM phase16_dialogue_versions WHERE lineId = :lineId ORDER BY versionNumber DESC")
    suspend fun getVersionsForLine(lineId: String): List<DialogueLineVersionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVersion(version: DialogueLineVersionEntity)
}

@Dao
interface ActingDirectionDao {
    @Query("SELECT * FROM phase16_acting_directions WHERE projectId = :projectId ORDER BY sceneNumber ASC, characterName ASC")
    fun observeDirectionsForProject(projectId: String): Flow<List<ActingDirectionEntity>>

    @Query("SELECT * FROM phase16_acting_directions WHERE projectId = :projectId ORDER BY sceneNumber ASC, characterName ASC")
    suspend fun getDirectionsForProject(projectId: String): List<ActingDirectionEntity>

    @Query("SELECT * FROM phase16_acting_directions WHERE projectId = :projectId AND sceneNumber = :sceneNumber ORDER BY characterName ASC")
    suspend fun getDirectionsForScene(projectId: String, sceneNumber: Int): List<ActingDirectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDirection(direction: ActingDirectionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(directions: List<ActingDirectionEntity>)
}

@Dao
interface VoiceConsentRecordDao {
    @Query("SELECT * FROM phase16_voice_consents WHERE projectId = :projectId ORDER BY updatedAt DESC")
    fun observeConsentsForProject(projectId: String): Flow<List<VoiceConsentRecordEntity>>

    @Query("SELECT * FROM phase16_voice_consents WHERE projectId = :projectId ORDER BY updatedAt DESC")
    suspend fun getConsentsForProject(projectId: String): List<VoiceConsentRecordEntity>

    @Query("SELECT * FROM phase16_voice_consents WHERE projectId = :projectId AND characterId = :characterId AND isRevokedOrDeleted = 0 ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getActiveConsentForCharacter(projectId: String, characterId: String): VoiceConsentRecordEntity?

    @Query("SELECT * FROM phase16_voice_consents WHERE consentId = :consentId LIMIT 1")
    suspend fun getConsentById(consentId: String): VoiceConsentRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConsent(consent: VoiceConsentRecordEntity)

    @Query("DELETE FROM phase16_voice_consents WHERE consentId = :consentId")
    suspend fun deleteConsent(consentId: String)
}

@Dao
interface LipSyncJobVersionDao {
    @Query("SELECT * FROM phase16_lipsync_jobs WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeJobsForProject(projectId: String): Flow<List<LipSyncJobVersionEntity>>

    @Query("SELECT * FROM phase16_lipsync_jobs WHERE projectId = :projectId ORDER BY createdAt DESC")
    suspend fun getJobsForProject(projectId: String): List<LipSyncJobVersionEntity>

    @Query("SELECT * FROM phase16_lipsync_jobs WHERE projectId = :projectId AND sceneNumber = :sceneNumber ORDER BY versionNumber DESC, createdAt DESC")
    suspend fun getJobsForScene(projectId: String, sceneNumber: Int): List<LipSyncJobVersionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJob(job: LipSyncJobVersionEntity)
}

@Dao
interface SceneVoiceProductionJobDao {
    @Query("SELECT * FROM phase16_scene_voice_jobs WHERE projectId = :projectId ORDER BY sceneNumber ASC")
    fun observeSceneJobs(projectId: String): Flow<List<SceneVoiceProductionJobEntity>>

    @Query("SELECT * FROM phase16_scene_voice_jobs WHERE projectId = :projectId ORDER BY sceneNumber ASC")
    suspend fun getSceneJobs(projectId: String): List<SceneVoiceProductionJobEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSceneJob(job: SceneVoiceProductionJobEntity)
}

@Dao
interface AudioQcReportDao {
    @Query("SELECT * FROM phase16_audio_qc_reports WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeReportsForProject(projectId: String): Flow<List<AudioQcReportEntity>>

    @Query("SELECT * FROM phase16_audio_qc_reports WHERE projectId = :projectId ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestReport(projectId: String): AudioQcReportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReport(report: AudioQcReportEntity)
}
