package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoGenerationJobDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJob(job: VideoGenerationJobEntity)

    @Update
    suspend fun updateJob(job: VideoGenerationJobEntity)

    @Query("SELECT * FROM phase23_video_jobs WHERE jobId = :jobId LIMIT 1")
    suspend fun getJobById(jobId: String): VideoGenerationJobEntity?

    @Query("SELECT * FROM phase23_video_jobs WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeJobsForProject(projectId: String): Flow<List<VideoGenerationJobEntity>>

    @Query("SELECT * FROM phase23_video_jobs WHERE projectId = :projectId ORDER BY createdAt DESC")
    suspend fun getJobsForProject(projectId: String): List<VideoGenerationJobEntity>

    @Query(
        "SELECT * FROM phase23_video_jobs " +
            "WHERE projectId = :projectId AND idempotencyKey = :idempotencyKey " +
            "AND status IN ('QUEUED', 'SUBMITTED', 'PROCESSING') LIMIT 1"
    )
    suspend fun findActiveJobByIdempotencyKey(
        projectId: String,
        idempotencyKey: String
    ): VideoGenerationJobEntity?

    @Query(
        "SELECT * FROM phase23_video_jobs " +
            "WHERE projectId = :projectId AND status IN ('QUEUED', 'SUBMITTED', 'PROCESSING') " +
            "ORDER BY createdAt ASC"
    )
    suspend fun getPendingJobsForProject(projectId: String): List<VideoGenerationJobEntity>

    @Query("SELECT * FROM phase23_video_jobs WHERE projectId = :projectId AND sceneId = :sceneId ORDER BY createdAt DESC")
    suspend fun getJobsForScene(projectId: String, sceneId: String): List<VideoGenerationJobEntity>

    @Query("DELETE FROM phase23_video_jobs WHERE jobId = :jobId")
    suspend fun deleteJob(jobId: String)
}

@Dao
interface VideoAssetVaultDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAsset(asset: VideoAssetVaultEntity)

    @Update
    suspend fun updateAsset(asset: VideoAssetVaultEntity)

    @Query("SELECT * FROM phase23_video_assets WHERE assetId = :assetId LIMIT 1")
    suspend fun getAssetById(assetId: String): VideoAssetVaultEntity?

    @Query("SELECT * FROM phase23_video_assets WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeAssetsForProject(projectId: String): Flow<List<VideoAssetVaultEntity>>

    @Query("SELECT * FROM phase23_video_assets WHERE projectId = :projectId ORDER BY createdAt DESC")
    suspend fun getAssetsForProject(projectId: String): List<VideoAssetVaultEntity>

    @Query("SELECT * FROM phase23_video_assets WHERE projectId = :projectId AND sceneId = :sceneId ORDER BY versionNumber DESC, createdAt DESC")
    suspend fun getAssetsForScene(projectId: String, sceneId: String): List<VideoAssetVaultEntity>

    @Query(
        "SELECT * FROM phase23_video_assets " +
            "WHERE projectId = :projectId AND sceneId = :sceneId AND approvalStatus = 'APPROVED' " +
            "ORDER BY updatedAt DESC LIMIT 1"
    )
    suspend fun getApprovedAssetForScene(projectId: String, sceneId: String): VideoAssetVaultEntity?

    @Query("UPDATE phase23_video_assets SET title = :newTitle, updatedAt = :updatedAt WHERE assetId = :assetId")
    suspend fun renameAsset(assetId: String, newTitle: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE phase23_video_assets SET approvalStatus = :status, updatedAt = :updatedAt WHERE assetId = :assetId")
    suspend fun updateApprovalStatus(assetId: String, status: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE phase23_video_assets SET isAddedToTimeline = :added, updatedAt = :updatedAt WHERE assetId = :assetId")
    suspend fun setAddedToTimeline(assetId: String, added: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM phase23_video_assets WHERE assetId = :assetId")
    suspend fun deleteAsset(assetId: String)
}

@Dao
interface CharacterClipMappingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(mappings: List<CharacterClipMappingEntity>)

    @Query("SELECT * FROM phase23_character_clip_mappings WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeMappingsForProject(projectId: String): Flow<List<CharacterClipMappingEntity>>

    @Query("SELECT * FROM phase23_character_clip_mappings WHERE jobId = :jobId ORDER BY characterName ASC")
    suspend fun getMappingsForJob(jobId: String): List<CharacterClipMappingEntity>

    @Query("SELECT * FROM phase23_character_clip_mappings WHERE videoAssetId = :assetId ORDER BY characterName ASC")
    suspend fun getMappingsForAsset(assetId: String): List<CharacterClipMappingEntity>

    @Query("UPDATE phase23_character_clip_mappings SET videoAssetId = :assetId WHERE jobId = :jobId")
    suspend fun bindAssetToJobMappings(jobId: String, assetId: String)
}

@Dao
interface VideoBackendConfigDao {
    @Query("SELECT * FROM phase23_backend_config WHERE configId = 'DEFAULT' LIMIT 1")
    suspend fun getConfig(): VideoBackendConfigEntity?

    @Query("SELECT * FROM phase23_backend_config WHERE configId = 'DEFAULT' LIMIT 1")
    fun observeConfig(): Flow<VideoBackendConfigEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConfig(config: VideoBackendConfigEntity)
}
