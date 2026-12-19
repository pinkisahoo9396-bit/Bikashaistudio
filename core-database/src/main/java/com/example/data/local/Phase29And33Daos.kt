package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

// ======================== PHASE 29 MARKETING & REVENUE DAOS ========================

@Dao
interface MarketingPlatformAccountDao {
    @Query("SELECT * FROM phase29_platform_accounts ORDER BY displayName ASC")
    fun observeAll(): Flow<List<MarketingPlatformAccountEntity>>

    @Query("SELECT * FROM phase29_platform_accounts ORDER BY displayName ASC")
    suspend fun getAll(): List<MarketingPlatformAccountEntity>

    @Query("SELECT * FROM phase29_platform_accounts WHERE platformId = :platformId LIMIT 1")
    suspend fun getById(platformId: String): MarketingPlatformAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MarketingPlatformAccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<MarketingPlatformAccountEntity>)
}

@Dao
interface MarketingCampaignDao {
    @Query("SELECT * FROM phase29_campaigns ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<MarketingCampaignEntity>>

    @Query("SELECT * FROM phase29_campaigns ORDER BY updatedAt DESC")
    suspend fun getAll(): List<MarketingCampaignEntity>

    @Query("SELECT * FROM phase29_campaigns WHERE campaignId = :campaignId LIMIT 1")
    suspend fun getById(campaignId: String): MarketingCampaignEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MarketingCampaignEntity)
}

@Dao
interface CustomerLeadDao {
    @Query("SELECT * FROM phase29_leads ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<CustomerLeadEntity>>

    @Query("SELECT * FROM phase29_leads ORDER BY updatedAt DESC")
    suspend fun getAll(): List<CustomerLeadEntity>

    @Query("SELECT * FROM phase29_leads WHERE leadId = :leadId LIMIT 1")
    suspend fun getById(leadId: String): CustomerLeadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CustomerLeadEntity)
}

@Dao
interface MonetizationPlanDao {
    @Query("SELECT * FROM phase29_monetization_plans ORDER BY modelCode ASC")
    fun observeAll(): Flow<List<MonetizationPlanEntity>>

    @Query("SELECT * FROM phase29_monetization_plans ORDER BY modelCode ASC")
    suspend fun getAll(): List<MonetizationPlanEntity>

    @Query("SELECT * FROM phase29_monetization_plans WHERE planId = :planId LIMIT 1")
    suspend fun getById(planId: String): MonetizationPlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<MonetizationPlanEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MonetizationPlanEntity)
}

@Dao
interface VerifiedRevenueRecordDao {
    @Query("SELECT * FROM phase29_revenue_records ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<VerifiedRevenueRecordEntity>>

    @Query("SELECT * FROM phase29_revenue_records ORDER BY createdAt DESC")
    suspend fun getAll(): List<VerifiedRevenueRecordEntity>

    @Query("SELECT * FROM phase29_revenue_records WHERE externalTransactionId = :externalTxId LIMIT 1")
    suspend fun getByExternalTxId(externalTxId: String): VerifiedRevenueRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VerifiedRevenueRecordEntity)
}

@Dao
interface MarketingOwnerPolicyDao {
    @Query("SELECT * FROM phase29_owner_policy WHERE policyId = 'owner_marketing_policy_singleton' LIMIT 1")
    fun observePolicy(): Flow<MarketingOwnerPolicyEntity?>

    @Query("SELECT * FROM phase29_owner_policy WHERE policyId = 'owner_marketing_policy_singleton' LIMIT 1")
    suspend fun getPolicy(): MarketingOwnerPolicyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MarketingOwnerPolicyEntity)
}

@Dao
interface MarketingAuditLogDao {
    @Query("SELECT * FROM phase29_audit_logs ORDER BY createdAt DESC LIMIT 200")
    fun observeRecent(): Flow<List<MarketingAuditLogEntity>>

    @Query("SELECT * FROM phase29_audit_logs ORDER BY createdAt DESC LIMIT 200")
    suspend fun getRecent(): List<MarketingAuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MarketingAuditLogEntity)
}

// ======================== PHASE 32 & 33 AI CEO DAOS ========================

@Dao
interface AiCompanyDepartmentDao {
    @Query("SELECT * FROM phase33_departments ORDER BY code ASC")
    fun observeAll(): Flow<List<AiCompanyDepartmentEntity>>

    @Query("SELECT * FROM phase33_departments ORDER BY code ASC")
    suspend fun getAll(): List<AiCompanyDepartmentEntity>

    @Query("SELECT * FROM phase33_departments WHERE departmentId = :departmentId LIMIT 1")
    suspend fun getById(departmentId: String): AiCompanyDepartmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<AiCompanyDepartmentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AiCompanyDepartmentEntity)
}

@Dao
interface AiCeoTaskDao {
    @Query("SELECT * FROM phase33_tasks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<AiCeoTaskEntity>>

    @Query("SELECT * FROM phase33_tasks ORDER BY createdAt DESC")
    suspend fun getAll(): List<AiCeoTaskEntity>

    @Query("SELECT * FROM phase33_tasks WHERE taskId = :taskId LIMIT 1")
    suspend fun getById(taskId: String): AiCeoTaskEntity?

    @Query("SELECT * FROM phase33_tasks WHERE dedupKey = :dedupKey AND status IN ('QUEUED', 'RUNNING', 'WAITING_DEPENDENCY', 'AWAITING_OWNER_APPROVAL', 'RETRYING') LIMIT 1")
    suspend fun findActiveByDedupKey(dedupKey: String): AiCeoTaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AiCeoTaskEntity)
}

@Dao
interface AiOwnerApprovalDao {
    @Query("SELECT * FROM phase33_approvals ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<AiOwnerApprovalEntity>>

    @Query("SELECT * FROM phase33_approvals ORDER BY createdAt DESC")
    suspend fun getAll(): List<AiOwnerApprovalEntity>

    @Query("SELECT * FROM phase33_approvals WHERE approvalId = :approvalId LIMIT 1")
    suspend fun getById(approvalId: String): AiOwnerApprovalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AiOwnerApprovalEntity)
}

@Dao
interface AiAgentMessageDao {
    @Query("SELECT * FROM phase33_agent_messages ORDER BY createdAt DESC LIMIT 200")
    fun observeRecent(): Flow<List<AiAgentMessageEntity>>

    @Query("SELECT * FROM phase33_agent_messages ORDER BY createdAt DESC LIMIT 200")
    suspend fun getRecent(): List<AiAgentMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: AiAgentMessageEntity)
}

@Dao
interface AiSoftwareImprovementDao {
    @Query("SELECT * FROM phase33_software_improvements ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<AiSoftwareImprovementEntity>>

    @Query("SELECT * FROM phase33_software_improvements ORDER BY updatedAt DESC")
    suspend fun getAll(): List<AiSoftwareImprovementEntity>

    @Query("SELECT * FROM phase33_software_improvements WHERE proposalId = :proposalId LIMIT 1")
    suspend fun getById(proposalId: String): AiSoftwareImprovementEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AiSoftwareImprovementEntity)
}

@Dao
interface AiCeoCompanyConfigDao {
    @Query("SELECT * FROM phase33_company_config WHERE configId = 'bikash_ai_ceo_config_singleton' LIMIT 1")
    fun observeConfig(): Flow<AiCeoCompanyConfigEntity?>

    @Query("SELECT * FROM phase33_company_config WHERE configId = 'bikash_ai_ceo_config_singleton' LIMIT 1")
    suspend fun getConfig(): AiCeoCompanyConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AiCeoCompanyConfigEntity)
}

@Dao
interface AiCeoAuditLogDao {
    @Query("SELECT * FROM phase33_audit_logs ORDER BY createdAt DESC LIMIT 250")
    fun observeRecent(): Flow<List<AiCeoAuditLogEntity>>

    @Query("SELECT * FROM phase33_audit_logs ORDER BY createdAt DESC LIMIT 250")
    suspend fun getRecent(): List<AiCeoAuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: AiCeoAuditLogEntity)
}
