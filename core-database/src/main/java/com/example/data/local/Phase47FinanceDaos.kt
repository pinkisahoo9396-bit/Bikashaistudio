package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface Phase47PaymentGatewayDao {
    @Query("SELECT * FROM phase47_payment_gateways ORDER BY gatewayId ASC")
    fun observeAll(): Flow<List<Phase47PaymentGatewayEntity>>

    @Query("SELECT * FROM phase47_payment_gateways ORDER BY gatewayId ASC")
    suspend fun getAll(): List<Phase47PaymentGatewayEntity>

    @Query("SELECT * FROM phase47_payment_gateways WHERE gatewayId = :id LIMIT 1")
    suspend fun getById(id: String): Phase47PaymentGatewayEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase47PaymentGatewayEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase47PaymentGatewayEntity>)
}

@Dao
interface Phase47BankSettlementProfileDao {
    @Query("SELECT * FROM phase47_bank_settlement_profile WHERE profileId = 'owner_bank_47_primary' LIMIT 1")
    fun observePrimary(): Flow<Phase47BankSettlementProfileEntity?>

    @Query("SELECT * FROM phase47_bank_settlement_profile WHERE profileId = 'owner_bank_47_primary' LIMIT 1")
    suspend fun getPrimary(): Phase47BankSettlementProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase47BankSettlementProfileEntity)
}

@Dao
interface Phase47FinancialLedgerDao {
    @Query("SELECT * FROM phase47_financial_ledger ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Phase47FinancialLedgerEntity>>

    @Query("SELECT * FROM phase47_financial_ledger ORDER BY createdAt DESC")
    suspend fun getAll(): List<Phase47FinancialLedgerEntity>

    @Query("SELECT * FROM phase47_financial_ledger WHERE idempotencyKey = :key LIMIT 1")
    suspend fun getByIdempotencyKey(key: String): Phase47FinancialLedgerEntity?

    @Query("SELECT * FROM phase47_financial_ledger WHERE entryId = :entryId LIMIT 1")
    suspend fun getById(entryId: String): Phase47FinancialLedgerEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStrict(entity: Phase47FinancialLedgerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase47FinancialLedgerEntity)
}

@Dao
interface Phase47FinanceApprovalGateDao {
    @Query("SELECT * FROM phase47_finance_approval_gates ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Phase47FinanceApprovalGateEntity>>

    @Query("SELECT * FROM phase47_finance_approval_gates ORDER BY createdAt DESC")
    suspend fun getAll(): List<Phase47FinanceApprovalGateEntity>

    @Query("SELECT * FROM phase47_finance_approval_gates WHERE gateId = :gateId LIMIT 1")
    suspend fun getById(gateId: String): Phase47FinanceApprovalGateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase47FinanceApprovalGateEntity)
}

@Dao
interface Phase47FinanceControlDao {
    @Query("SELECT * FROM phase47_finance_control WHERE configId = 'finance_ceo_47_primary' LIMIT 1")
    fun observePrimary(): Flow<Phase47FinanceControlEntity?>

    @Query("SELECT * FROM phase47_finance_control WHERE configId = 'finance_ceo_47_primary' LIMIT 1")
    suspend fun getPrimary(): Phase47FinanceControlEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase47FinanceControlEntity)
}

@Dao
interface Phase47FinanceAuditLogDao {
    @Query("SELECT * FROM phase47_finance_audit_logs ORDER BY createdAt DESC LIMIT 150")
    fun observeRecent(): Flow<List<Phase47FinanceAuditLogEntity>>

    @Query("SELECT * FROM phase47_finance_audit_logs ORDER BY createdAt DESC LIMIT 150")
    suspend fun getRecent(): List<Phase47FinanceAuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: Phase47FinanceAuditLogEntity)
}
