package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PartnerCompanyDao {
    @Query("SELECT * FROM phase26_partner_companies ORDER BY category ASC, companyName ASC")
    fun observeAllPartners(): Flow<List<PartnerCompanyEntity>>

    @Query("SELECT * FROM phase26_partner_companies ORDER BY category ASC, companyName ASC")
    suspend fun getAllPartners(): List<PartnerCompanyEntity>

    @Query("SELECT * FROM phase26_partner_companies WHERE partnerId = :partnerId LIMIT 1")
    suspend fun getPartnerById(partnerId: String): PartnerCompanyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPartner(partner: PartnerCompanyEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPartnersIfAbsent(partners: List<PartnerCompanyEntity>)
}

@Dao
interface PartnershipProposalDao {
    @Query("SELECT * FROM phase26_proposals ORDER BY updatedAt DESC")
    fun observeAllProposals(): Flow<List<PartnershipProposalEntity>>

    @Query("SELECT * FROM phase26_proposals ORDER BY updatedAt DESC")
    suspend fun getAllProposals(): List<PartnershipProposalEntity>

    @Query("SELECT * FROM phase26_proposals WHERE partnerId = :partnerId ORDER BY versionNumber DESC")
    suspend fun getProposalsForPartner(partnerId: String): List<PartnershipProposalEntity>

    @Query("SELECT * FROM phase26_proposals WHERE proposalId = :proposalId LIMIT 1")
    suspend fun getProposalById(proposalId: String): PartnershipProposalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProposal(proposal: PartnershipProposalEntity)
}

@Dao
interface PartnershipAgreementDao {
    @Query("SELECT * FROM phase26_agreements ORDER BY updatedAt DESC")
    fun observeAllAgreements(): Flow<List<PartnershipAgreementEntity>>

    @Query("SELECT * FROM phase26_agreements ORDER BY updatedAt DESC")
    suspend fun getAllAgreements(): List<PartnershipAgreementEntity>

    @Query("SELECT * FROM phase26_agreements WHERE partnerId = :partnerId ORDER BY versionNumber DESC")
    suspend fun getAgreementsForPartner(partnerId: String): List<PartnershipAgreementEntity>

    @Query("SELECT * FROM phase26_agreements WHERE agreementId = :agreementId LIMIT 1")
    suspend fun getAgreementById(agreementId: String): PartnershipAgreementEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAgreement(agreement: PartnershipAgreementEntity)
}

@Dao
interface PartnershipEmailMessageDao {
    @Query("SELECT * FROM phase26_email_messages ORDER BY createdAt DESC")
    fun observeAllMessages(): Flow<List<PartnershipEmailMessageEntity>>

    @Query("SELECT * FROM phase26_email_messages ORDER BY createdAt DESC")
    suspend fun getAllMessages(): List<PartnershipEmailMessageEntity>

    @Query("SELECT * FROM phase26_email_messages WHERE partnerId = :partnerId ORDER BY createdAt DESC")
    suspend fun getMessagesForPartner(partnerId: String): List<PartnershipEmailMessageEntity>

    @Query("SELECT * FROM phase26_email_messages WHERE messageId = :messageId LIMIT 1")
    suspend fun getMessageById(messageId: String): PartnershipEmailMessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: PartnershipEmailMessageEntity)
}

@Dao
interface PartnershipFollowUpDao {
    @Query("SELECT * FROM phase26_follow_ups ORDER BY scheduledAtMs ASC")
    fun observeAllFollowUps(): Flow<List<PartnershipFollowUpEntity>>

    @Query("SELECT * FROM phase26_follow_ups ORDER BY scheduledAtMs ASC")
    suspend fun getAllFollowUps(): List<PartnershipFollowUpEntity>

    @Query("SELECT * FROM phase26_follow_ups WHERE partnerId = :partnerId ORDER BY sequenceNumber ASC")
    suspend fun getFollowUpsForPartner(partnerId: String): List<PartnershipFollowUpEntity>

    @Query("SELECT * FROM phase26_follow_ups WHERE status = 'SCHEDULED' AND scheduledAtMs <= :nowMs ORDER BY scheduledAtMs ASC")
    suspend fun getDueScheduledFollowUps(nowMs: Long): List<PartnershipFollowUpEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFollowUp(followUp: PartnershipFollowUpEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFollowUps(followUps: List<PartnershipFollowUpEntity>)
}

@Dao
interface PartnershipAgentConfigDao {
    @Query("SELECT * FROM phase26_agent_config WHERE configId = 'singleton_agent_config' LIMIT 1")
    fun observeConfig(): Flow<PartnershipAgentConfigEntity?>

    @Query("SELECT * FROM phase26_agent_config WHERE configId = 'singleton_agent_config' LIMIT 1")
    suspend fun getConfig(): PartnershipAgentConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConfig(config: PartnershipAgentConfigEntity)
}

@Dao
interface PartnershipAuditLogDao {
    @Query("SELECT * FROM phase26_audit_logs ORDER BY createdAt DESC LIMIT 200")
    fun observeRecentLogs(): Flow<List<PartnershipAuditLogEntity>>

    @Query("SELECT * FROM phase26_audit_logs ORDER BY createdAt DESC LIMIT 200")
    suspend fun getRecentLogs(): List<PartnershipAuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: PartnershipAuditLogEntity)
}
