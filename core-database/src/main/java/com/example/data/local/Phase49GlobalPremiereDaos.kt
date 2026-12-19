package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface Phase49MoviePremierePlanDao {
    @Query("SELECT * FROM phase49_movie_premiere_plans ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Phase49MoviePremierePlanEntity>>

    @Query("SELECT * FROM phase49_movie_premiere_plans ORDER BY updatedAt DESC")
    suspend fun getAll(): List<Phase49MoviePremierePlanEntity>

    @Query("SELECT * FROM phase49_movie_premiere_plans WHERE premiereId = :id LIMIT 1")
    suspend fun getById(id: String): Phase49MoviePremierePlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase49MoviePremierePlanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase49MoviePremierePlanEntity>)
}

@Dao
interface Phase49TerritoryReleaseDao {
    @Query("SELECT * FROM phase49_territory_releases ORDER BY territoryId ASC")
    fun observeAll(): Flow<List<Phase49TerritoryReleaseEntity>>

    @Query("SELECT * FROM phase49_territory_releases ORDER BY territoryId ASC")
    suspend fun getAll(): List<Phase49TerritoryReleaseEntity>

    @Query("SELECT * FROM phase49_territory_releases WHERE territoryCode = :code LIMIT 1")
    suspend fun getByCode(code: String): Phase49TerritoryReleaseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase49TerritoryReleaseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase49TerritoryReleaseEntity>)
}

@Dao
interface Phase49BigScreenInfraDao {
    @Query("SELECT * FROM phase49_bigscreen_infra ORDER BY componentId ASC")
    fun observeAll(): Flow<List<Phase49BigScreenInfraEntity>>

    @Query("SELECT * FROM phase49_bigscreen_infra ORDER BY componentId ASC")
    suspend fun getAll(): List<Phase49BigScreenInfraEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase49BigScreenInfraEntity>)
}

@Dao
interface Phase49PremiereEventDao {
    @Query("SELECT * FROM phase49_premiere_events ORDER BY eventId ASC")
    fun observeAll(): Flow<List<Phase49PremiereEventEntity>>

    @Query("SELECT * FROM phase49_premiere_events ORDER BY eventId ASC")
    suspend fun getAll(): List<Phase49PremiereEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase49PremiereEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase49PremiereEventEntity>)
}

@Dao
interface Phase49MarketingCampaignDao {
    @Query("SELECT * FROM phase49_marketing_campaigns ORDER BY campaignId ASC")
    fun observeAll(): Flow<List<Phase49MarketingCampaignEntity>>

    @Query("SELECT * FROM phase49_marketing_campaigns ORDER BY campaignId ASC")
    suspend fun getAll(): List<Phase49MarketingCampaignEntity>

    @Query("SELECT * FROM phase49_marketing_campaigns WHERE campaignId = :id LIMIT 1")
    suspend fun getById(id: String): Phase49MarketingCampaignEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase49MarketingCampaignEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase49MarketingCampaignEntity>)
}

@Dao
interface Phase49AudienceIntelDao {
    @Query("SELECT * FROM phase49_audience_intel ORDER BY intelId ASC")
    fun observeAll(): Flow<List<Phase49AudienceIntelEntity>>

    @Query("SELECT * FROM phase49_audience_intel ORDER BY intelId ASC")
    suspend fun getAll(): List<Phase49AudienceIntelEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase49AudienceIntelEntity>)
}

@Dao
interface Phase49DistributionPartnerDao {
    @Query("SELECT * FROM phase49_distribution_partners ORDER BY partnerId ASC")
    fun observeAll(): Flow<List<Phase49DistributionPartnerEntity>>

    @Query("SELECT * FROM phase49_distribution_partners ORDER BY partnerId ASC")
    suspend fun getAll(): List<Phase49DistributionPartnerEntity>

    @Query("SELECT * FROM phase49_distribution_partners WHERE partnerId = :id LIMIT 1")
    suspend fun getById(id: String): Phase49DistributionPartnerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase49DistributionPartnerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase49DistributionPartnerEntity>)
}

@Dao
interface Phase49PremiereApprovalGateDao {
    @Query("SELECT * FROM phase49_premiere_approval_gates ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Phase49PremiereApprovalGateEntity>>

    @Query("SELECT * FROM phase49_premiere_approval_gates ORDER BY createdAt DESC")
    suspend fun getAll(): List<Phase49PremiereApprovalGateEntity>

    @Query("SELECT * FROM phase49_premiere_approval_gates WHERE gateId = :gateId LIMIT 1")
    suspend fun getById(gateId: String): Phase49PremiereApprovalGateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase49PremiereApprovalGateEntity)
}

@Dao
interface Phase49PremiereControlDao {
    @Query("SELECT * FROM phase49_premiere_control WHERE configId = 'global_premiere_49_primary' LIMIT 1")
    fun observePrimary(): Flow<Phase49PremiereControlEntity?>

    @Query("SELECT * FROM phase49_premiere_control WHERE configId = 'global_premiere_49_primary' LIMIT 1")
    suspend fun getPrimary(): Phase49PremiereControlEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase49PremiereControlEntity)
}

@Dao
interface Phase49PremiereAuditLogDao {
    @Query("SELECT * FROM phase49_premiere_audit_logs ORDER BY createdAt DESC LIMIT 120")
    fun observeRecent(): Flow<List<Phase49PremiereAuditLogEntity>>

    @Query("SELECT * FROM phase49_premiere_audit_logs ORDER BY createdAt DESC LIMIT 120")
    suspend fun getRecent(): List<Phase49PremiereAuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: Phase49PremiereAuditLogEntity)
}
