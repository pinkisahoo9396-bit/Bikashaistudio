package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GenerationJobDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJob(job: GenerationJobEntity)

    @Update
    suspend fun updateJob(job: GenerationJobEntity)

    @Query("SELECT * FROM generation_jobs WHERE jobId = :jobId LIMIT 1")
    suspend fun getJobById(jobId: String): GenerationJobEntity?

    @Query("SELECT * FROM generation_jobs WHERE projectId = :projectId ORDER BY submittedTimestamp DESC")
    fun getJobsByProject(projectId: String): Flow<List<GenerationJobEntity>>

    @Query("SELECT * FROM generation_jobs WHERE projectId = :projectId AND status IN ('QUEUED', 'SUBMITTED', 'PROCESSING') ORDER BY submittedTimestamp DESC")
    fun getActiveJobsFlow(projectId: String): Flow<List<GenerationJobEntity>>

    @Query("SELECT * FROM generation_jobs WHERE projectId = :projectId ORDER BY submittedTimestamp DESC LIMIT 50")
    fun getRecentHistoryFlow(projectId: String): Flow<List<GenerationJobEntity>>

    @Query("DELETE FROM generation_jobs WHERE jobId = :jobId")
    suspend fun deleteJob(jobId: String)

    @Query("DELETE FROM generation_jobs WHERE projectId = :projectId AND status IN ('COMPLETED', 'CANCELLED', 'FAILED')")
    suspend fun clearCompletedJobs(projectId: String)
}

@Dao
interface GeneratedAssetDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAsset(asset: GeneratedAssetEntity)

    @Update
    suspend fun updateAsset(asset: GeneratedAssetEntity)

    @Query("SELECT * FROM generated_assets WHERE assetId = :assetId LIMIT 1")
    suspend fun getAssetById(assetId: String): GeneratedAssetEntity?

    @Query("SELECT * FROM generated_assets ORDER BY createdAt DESC")
    fun observeAllAssets(): Flow<List<GeneratedAssetEntity>>

    @Query("SELECT * FROM generated_assets WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun getAssetsByProject(projectId: String): Flow<List<GeneratedAssetEntity>>

    @Query("SELECT * FROM generated_assets WHERE projectId = :projectId AND sceneId = :sceneId ORDER BY createdAt DESC")
    fun getAssetsByScene(projectId: String, sceneId: String): Flow<List<GeneratedAssetEntity>>

    @Query("SELECT * FROM generated_assets WHERE projectId = :projectId AND isApproved = 1 ORDER BY createdAt DESC")
    fun getApprovedAssetsByProject(projectId: String): Flow<List<GeneratedAssetEntity>>

    @Query("UPDATE generated_assets SET isApproved = :approved WHERE assetId = :assetId")
    suspend fun setAssetApproved(assetId: String, approved: Boolean)

    @Query("DELETE FROM generated_assets WHERE assetId = :assetId")
    suspend fun deleteAsset(assetId: String)
}

@Dao
interface ProviderConfigDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(config: ProviderConfigEntity)

    @Query("SELECT * FROM provider_configs WHERE providerId = :providerId LIMIT 1")
    suspend fun getConfig(providerId: String): ProviderConfigEntity?

    @Query("SELECT * FROM provider_configs")
    fun getAllConfigsFlow(): Flow<List<ProviderConfigEntity>>

    @Query("SELECT * FROM provider_configs")
    suspend fun getAllConfigs(): List<ProviderConfigEntity>

    @Query("DELETE FROM provider_configs WHERE providerId = :providerId")
    suspend fun deleteConfig(providerId: String)
}
