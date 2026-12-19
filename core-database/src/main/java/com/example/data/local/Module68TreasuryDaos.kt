package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface Module68TreasuryDao {

    @Query("SELECT * FROM phase68_treasury_mandates WHERE mandateId = 'm68_mandate_primary' LIMIT 1")
    fun observePrimaryMandate(): Flow<M68TreasuryMandateEntity?>

    @Query("SELECT * FROM phase68_treasury_mandates WHERE mandateId = 'm68_mandate_primary' LIMIT 1")
    suspend fun getPrimaryMandate(): M68TreasuryMandateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMandate(entity: M68TreasuryMandateEntity)

    @Query("SELECT * FROM phase68_procurement_orders ORDER BY createdAt DESC")
    fun observeProcurements(): Flow<List<M68ProcurementOrderEntity>>

    @Query("SELECT * FROM phase68_procurement_orders ORDER BY createdAt DESC")
    suspend fun getProcurements(): List<M68ProcurementOrderEntity>

    @Query("SELECT * FROM phase68_procurement_orders WHERE procurementId = :id LIMIT 1")
    suspend fun getProcurementById(id: String): M68ProcurementOrderEntity?

    @Query("SELECT * FROM phase68_procurement_orders WHERE idempotencyKey = :key LIMIT 1")
    suspend fun getProcurementByIdempotencyKey(key: String): M68ProcurementOrderEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProcurementStrict(entity: M68ProcurementOrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProcurement(entity: M68ProcurementOrderEntity)

    @Query("SELECT * FROM phase68_expansion_proposals ORDER BY necessityScore DESC, areaCode ASC")
    fun observeExpansionProposals(): Flow<List<M68ExpansionProposalEntity>>

    @Query("SELECT * FROM phase68_expansion_proposals ORDER BY necessityScore DESC, areaCode ASC")
    suspend fun getExpansionProposals(): List<M68ExpansionProposalEntity>

    @Query("SELECT * FROM phase68_expansion_proposals WHERE areaCode = :areaCode LIMIT 1")
    suspend fun getExpansionByArea(areaCode: String): M68ExpansionProposalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpansionProposal(entity: M68ExpansionProposalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpansionProposals(entities: List<M68ExpansionProposalEntity>)

    @Query("SELECT * FROM phase68_treasury_audit_logs ORDER BY createdAt DESC LIMIT 200")
    fun observeAuditLogs(): Flow<List<M68TreasuryAuditEntity>>

    @Query("SELECT * FROM phase68_treasury_audit_logs ORDER BY createdAt DESC LIMIT 200")
    suspend fun getAuditLogs(): List<M68TreasuryAuditEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(entity: M68TreasuryAuditEntity)
}
