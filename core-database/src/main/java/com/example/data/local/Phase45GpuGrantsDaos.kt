package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface Phase45GpuOpportunityDao {
    @Query("SELECT * FROM phase45_gpu_opportunities ORDER BY zeroCostTier ASC, eligibilityScorePercent DESC")
    fun observeAll(): Flow<List<Phase45GpuOpportunityEntity>>

    @Query("SELECT * FROM phase45_gpu_opportunities ORDER BY zeroCostTier ASC, eligibilityScorePercent DESC")
    suspend fun getAll(): List<Phase45GpuOpportunityEntity>

    @Query("SELECT * FROM phase45_gpu_opportunities WHERE opportunityId = :id LIMIT 1")
    suspend fun getById(id: String): Phase45GpuOpportunityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase45GpuOpportunityEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase45GpuOpportunityEntity>)
}

@Dao
interface Phase45ApplicationDraftDao {
    @Query("SELECT * FROM phase45_application_drafts ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Phase45ApplicationDraftEntity>>

    @Query("SELECT * FROM phase45_application_drafts ORDER BY updatedAt DESC")
    suspend fun getAll(): List<Phase45ApplicationDraftEntity>

    @Query("SELECT * FROM phase45_application_drafts WHERE opportunityId = :opportunityId")
    suspend fun getForOpportunity(opportunityId: String): List<Phase45ApplicationDraftEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase45ApplicationDraftEntity)
}

@Dao
interface Phase45GpuComputeJobDao {
    @Query("SELECT * FROM phase45_gpu_compute_jobs ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Phase45GpuComputeJobEntity>>

    @Query("SELECT * FROM phase45_gpu_compute_jobs ORDER BY updatedAt DESC")
    suspend fun getAll(): List<Phase45GpuComputeJobEntity>

    @Query("SELECT * FROM phase45_gpu_compute_jobs WHERE jobId = :jobId LIMIT 1")
    suspend fun getById(jobId: String): Phase45GpuComputeJobEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase45GpuComputeJobEntity)
}

@Dao
interface Phase45ZeroCostControlDao {
    @Query("SELECT * FROM phase45_zero_cost_control WHERE configId = 'gpu_cost_45_primary' LIMIT 1")
    fun observePrimary(): Flow<Phase45ZeroCostControlEntity?>

    @Query("SELECT * FROM phase45_zero_cost_control WHERE configId = 'gpu_cost_45_primary' LIMIT 1")
    suspend fun getPrimary(): Phase45ZeroCostControlEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase45ZeroCostControlEntity)
}

@Dao
interface Phase45AuditLogDao {
    @Query("SELECT * FROM phase45_audit_logs ORDER BY createdAt DESC LIMIT 120")
    fun observeRecent(): Flow<List<Phase45AuditLogEntity>>

    @Query("SELECT * FROM phase45_audit_logs ORDER BY createdAt DESC LIMIT 120")
    suspend fun getRecent(): List<Phase45AuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: Phase45AuditLogEntity)
}
