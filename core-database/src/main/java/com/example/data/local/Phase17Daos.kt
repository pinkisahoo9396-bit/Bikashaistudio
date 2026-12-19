package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AudioCompositionAssetDao {
    @Query("SELECT * FROM phase17_audio_assets WHERE projectId = :projectId ORDER BY updatedAt DESC")
    fun observeAssetsForProject(projectId: String): Flow<List<AudioCompositionAssetEntity>>

    @Query("SELECT * FROM phase17_audio_assets WHERE projectId = :projectId ORDER BY updatedAt DESC")
    suspend fun getAssetsForProject(projectId: String): List<AudioCompositionAssetEntity>

    @Query("SELECT * FROM phase17_audio_assets WHERE assetId = :assetId LIMIT 1")
    suspend fun getById(assetId: String): AudioCompositionAssetEntity?

    @Query("SELECT * FROM phase17_audio_assets WHERE projectId = :projectId AND sceneNumber = :sceneNumber ORDER BY updatedAt DESC")
    suspend fun getAssetsForScene(projectId: String, sceneNumber: Int): List<AudioCompositionAssetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAsset(entity: AudioCompositionAssetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<AudioCompositionAssetEntity>)

    @Query("DELETE FROM phase17_audio_assets WHERE assetId = :assetId")
    suspend fun deleteById(assetId: String)

    @Query("DELETE FROM phase17_audio_assets WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface CharacterAudioIdentityDao {
    @Query("SELECT * FROM phase17_character_audio_identities WHERE projectId = :projectId ORDER BY characterName ASC")
    suspend fun getIdentitiesForProject(projectId: String): List<CharacterAudioIdentityEntity>

    @Query("SELECT * FROM phase17_character_audio_identities WHERE projectId = :projectId AND characterId = :characterId LIMIT 1")
    suspend fun getIdentity(projectId: String, characterId: String): CharacterAudioIdentityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIdentity(entity: CharacterAudioIdentityEntity)

    @Query("DELETE FROM phase17_character_audio_identities WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface AudioTimelineClipDao {
    @Query("SELECT * FROM phase17_audio_timeline_clips WHERE projectId = :projectId ORDER BY startOffsetMs ASC, trackType ASC")
    suspend fun getClipsForProject(projectId: String): List<AudioTimelineClipEntity>

    @Query("SELECT * FROM phase17_audio_timeline_clips WHERE projectId = :projectId AND sceneNumber = :sceneNumber ORDER BY startOffsetMs ASC")
    suspend fun getClipsForScene(projectId: String, sceneNumber: Int): List<AudioTimelineClipEntity>

    @Query("SELECT * FROM phase17_audio_timeline_clips WHERE clipId = :clipId LIMIT 1")
    suspend fun getClipById(clipId: String): AudioTimelineClipEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClip(entity: AudioTimelineClipEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<AudioTimelineClipEntity>)

    @Query("DELETE FROM phase17_audio_timeline_clips WHERE clipId = :clipId")
    suspend fun deleteClip(clipId: String)

    @Query("DELETE FROM phase17_audio_timeline_clips WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface AudioTimelineVersionDao {
    @Query("SELECT * FROM phase17_audio_timeline_versions WHERE projectId = :projectId ORDER BY versionNumber DESC")
    suspend fun getVersionsForProject(projectId: String): List<AudioTimelineVersionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVersion(entity: AudioTimelineVersionEntity)

    @Query("DELETE FROM phase17_audio_timeline_versions WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface SceneAudioDirectorPlanDao {
    @Query("SELECT * FROM phase17_scene_audio_plans WHERE projectId = :projectId ORDER BY sceneNumber ASC")
    suspend fun getPlansForProject(projectId: String): List<SceneAudioDirectorPlanEntity>

    @Query("SELECT * FROM phase17_scene_audio_plans WHERE projectId = :projectId AND sceneNumber = :sceneNumber LIMIT 1")
    suspend fun getPlan(projectId: String, sceneNumber: Int): SceneAudioDirectorPlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlan(entity: SceneAudioDirectorPlanEntity)

    @Query("DELETE FROM phase17_scene_audio_plans WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface AudioProviderStatusRecordDao {
    @Query("SELECT * FROM phase17_audio_provider_statuses ORDER BY providerId ASC")
    suspend fun getAllStatuses(): List<AudioProviderStatusRecordEntity>

    @Query("SELECT * FROM phase17_audio_provider_statuses WHERE providerId = :providerId LIMIT 1")
    suspend fun getStatus(providerId: String): AudioProviderStatusRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStatus(entity: AudioProviderStatusRecordEntity)
}

@Dao
interface AudioMixExportRecordDao {
    @Query("SELECT * FROM phase17_audio_exports WHERE projectId = :projectId ORDER BY createdAt DESC")
    suspend fun getExportsForProject(projectId: String): List<AudioMixExportRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExport(entity: AudioMixExportRecordEntity)

    @Query("DELETE FROM phase17_audio_exports WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}
