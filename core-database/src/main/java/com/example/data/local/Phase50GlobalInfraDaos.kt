package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface Phase50ResourceIntelDao {
    @Query("SELECT * FROM phase50_resource_intel ORDER BY isLimitedTrial ASC, categoryCode ASC")
    fun observeAll(): Flow<List<Phase50ResourceIntelEntity>>

    @Query("SELECT * FROM phase50_resource_intel ORDER BY isLimitedTrial ASC, categoryCode ASC")
    suspend fun getAll(): List<Phase50ResourceIntelEntity>

    @Query("SELECT * FROM phase50_resource_intel WHERE providerCode = :code LIMIT 1")
    suspend fun getByCode(code: String): Phase50ResourceIntelEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase50ResourceIntelEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase50ResourceIntelEntity>)
}

@Dao
interface Phase50StorageAdapterDao {
    @Query("SELECT * FROM phase50_storage_adapters ORDER BY estimatedMonthlyCostInr ASC")
    fun observeAll(): Flow<List<Phase50StorageAdapterEntity>>

    @Query("SELECT * FROM phase50_storage_adapters ORDER BY estimatedMonthlyCostInr ASC")
    suspend fun getAll(): List<Phase50StorageAdapterEntity>

    @Query("SELECT * FROM phase50_storage_adapters WHERE adapterCode = :code LIMIT 1")
    suspend fun getByCode(code: String): Phase50StorageAdapterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase50StorageAdapterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase50StorageAdapterEntity>)
}

@Dao
interface Phase50CdnAdapterDao {
    @Query("SELECT * FROM phase50_cdn_adapters ORDER BY recommendedPrimary DESC, estimatedMonthlyCostInr ASC")
    fun observeAll(): Flow<List<Phase50CdnAdapterEntity>>

    @Query("SELECT * FROM phase50_cdn_adapters ORDER BY recommendedPrimary DESC, estimatedMonthlyCostInr ASC")
    suspend fun getAll(): List<Phase50CdnAdapterEntity>

    @Query("SELECT * FROM phase50_cdn_adapters WHERE cdnCode = :code LIMIT 1")
    suspend fun getByCode(code: String): Phase50CdnAdapterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase50CdnAdapterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase50CdnAdapterEntity>)
}

@Dao
interface Phase50TranscodingJobDao {
    @Query("SELECT * FROM phase50_transcoding_jobs ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Phase50TranscodingJobEntity>>

    @Query("SELECT * FROM phase50_transcoding_jobs ORDER BY updatedAt DESC")
    suspend fun getAll(): List<Phase50TranscodingJobEntity>

    @Query("SELECT * FROM phase50_transcoding_jobs WHERE jobId = :id LIMIT 1")
    suspend fun getById(id: String): Phase50TranscodingJobEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase50TranscodingJobEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase50TranscodingJobEntity>)
}

@Dao
interface Phase50SmartTvBuildDao {
    @Query("SELECT * FROM phase50_smart_tv_builds ORDER BY platformCode ASC")
    fun observeAll(): Flow<List<Phase50SmartTvBuildEntity>>

    @Query("SELECT * FROM phase50_smart_tv_builds ORDER BY platformCode ASC")
    suspend fun getAll(): List<Phase50SmartTvBuildEntity>

    @Query("SELECT * FROM phase50_smart_tv_builds WHERE platformCode = :code LIMIT 1")
    suspend fun getByCode(code: String): Phase50SmartTvBuildEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase50SmartTvBuildEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase50SmartTvBuildEntity>)
}

@Dao
interface Phase50RightsPartnerDao {
    @Query("SELECT * FROM phase50_rights_partners ORDER BY partnerCategory ASC")
    fun observeAll(): Flow<List<Phase50RightsPartnerEntity>>

    @Query("SELECT * FROM phase50_rights_partners ORDER BY partnerCategory ASC")
    suspend fun getAll(): List<Phase50RightsPartnerEntity>

    @Query("SELECT * FROM phase50_rights_partners WHERE partnerCode = :code LIMIT 1")
    suspend fun getByCode(code: String): Phase50RightsPartnerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase50RightsPartnerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase50RightsPartnerEntity>)
}

@Dao
interface Phase50TechModuleDao {
    @Query("SELECT * FROM phase50_tech_modules ORDER BY moduleCode ASC")
    fun observeAll(): Flow<List<Phase50TechModuleEntity>>

    @Query("SELECT * FROM phase50_tech_modules ORDER BY moduleCode ASC")
    suspend fun getAll(): List<Phase50TechModuleEntity>

    @Query("SELECT * FROM phase50_tech_modules WHERE moduleCode = :code LIMIT 1")
    suspend fun getByCode(code: String): Phase50TechModuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase50TechModuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase50TechModuleEntity>)
}

@Dao
interface Phase50CostControlDao {
    @Query("SELECT * FROM phase50_cost_controls ORDER BY currentPriorityLevel ASC, costLayerCode ASC")
    fun observeAll(): Flow<List<Phase50CostControlEntity>>

    @Query("SELECT * FROM phase50_cost_controls ORDER BY currentPriorityLevel ASC, costLayerCode ASC")
    suspend fun getAll(): List<Phase50CostControlEntity>

    @Query("SELECT * FROM phase50_cost_controls WHERE costLayerCode = :code LIMIT 1")
    suspend fun getByCode(code: String): Phase50CostControlEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase50CostControlEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase50CostControlEntity>)
}

@Dao
interface Phase50InfraApprovalGateDao {
    @Query("SELECT * FROM phase50_infra_approval_gates ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Phase50InfraApprovalGateEntity>>

    @Query("SELECT * FROM phase50_infra_approval_gates ORDER BY createdAt DESC")
    suspend fun getAll(): List<Phase50InfraApprovalGateEntity>

    @Query("SELECT * FROM phase50_infra_approval_gates WHERE gateId = :id LIMIT 1")
    suspend fun getById(id: String): Phase50InfraApprovalGateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase50InfraApprovalGateEntity)
}

@Dao
interface Phase50InfraControlDao {
    @Query("SELECT * FROM phase50_infra_control WHERE configId = 'global_infra_50_primary' LIMIT 1")
    fun observePrimary(): Flow<Phase50InfraControlEntity?>

    @Query("SELECT * FROM phase50_infra_control WHERE configId = 'global_infra_50_primary' LIMIT 1")
    suspend fun getPrimary(): Phase50InfraControlEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase50InfraControlEntity)
}

@Dao
interface Phase50InfraAuditLogDao {
    @Query("SELECT * FROM phase50_infra_audit_logs ORDER BY createdAt DESC LIMIT 200")
    fun observeRecent(): Flow<List<Phase50InfraAuditLogEntity>>

    @Query("SELECT * FROM phase50_infra_audit_logs ORDER BY createdAt DESC LIMIT 200")
    suspend fun getRecent(): List<Phase50InfraAuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: Phase50InfraAuditLogEntity)
}
