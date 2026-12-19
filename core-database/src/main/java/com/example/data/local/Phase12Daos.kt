package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CreditLedgerDao {
    @Query("SELECT * FROM phase12_credit_ledger WHERE userId = :userId ORDER BY createdAt DESC LIMIT 100")
    fun observeForUser(userId: String): Flow<List<CreditLedgerEntity>>

    @Query("SELECT * FROM phase12_credit_ledger WHERE userId = :userId ORDER BY createdAt DESC LIMIT 100")
    suspend fun getForUser(userId: String): List<CreditLedgerEntity>

    @Query("SELECT * FROM phase12_credit_ledger WHERE projectId = :projectId ORDER BY createdAt DESC")
    suspend fun getForProject(projectId: String): List<CreditLedgerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: CreditLedgerEntity)

    @Query("DELETE FROM phase12_credit_ledger WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface StudioNotificationDao {
    @Query("SELECT * FROM phase12_notifications WHERE userId = :userId OR userId = 'all' ORDER BY createdAt DESC LIMIT 100")
    fun observeForUser(userId: String): Flow<List<StudioNotificationEntity>>

    @Query("SELECT * FROM phase12_notifications ORDER BY createdAt DESC LIMIT 100")
    suspend fun getAll(): List<StudioNotificationEntity>

    @Query("SELECT COUNT(*) FROM phase12_notifications WHERE (userId = :userId OR userId = 'all') AND isRead = 0")
    suspend fun getUnreadCount(userId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(notification: StudioNotificationEntity)

    @Query("UPDATE phase12_notifications SET isRead = 1 WHERE notificationId = :notificationId")
    suspend fun markRead(notificationId: String)

    @Query("UPDATE phase12_notifications SET isRead = 1 WHERE userId = :userId OR userId = 'all'")
    suspend fun markAllRead(userId: String)

    @Query("DELETE FROM phase12_notifications WHERE notificationId = :notificationId")
    suspend fun delete(notificationId: String)
}

@Dao
interface SecurityAuditLogDao {
    @Query("SELECT * FROM phase12_security_audit_logs ORDER BY createdAt DESC LIMIT 150")
    fun observeRecentLogs(): Flow<List<SecurityAuditLogEntity>>

    @Query("SELECT * FROM phase12_security_audit_logs ORDER BY createdAt DESC LIMIT 150")
    suspend fun getRecentLogs(): List<SecurityAuditLogEntity>

    @Query("SELECT * FROM phase12_security_audit_logs WHERE outcome IN ('ERROR', 'DENIED_RBAC', 'RATE_LIMITED') ORDER BY createdAt DESC LIMIT 50")
    suspend fun getRecentErrorsAndBlocks(): List<SecurityAuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: SecurityAuditLogEntity)
}

@Dao
interface AssetCatalogDao {
    @Query("SELECT * FROM phase12_asset_catalog WHERE projectId = :projectId ORDER BY updatedAt DESC")
    fun observeForProject(projectId: String): Flow<List<AssetCatalogMetadataEntity>>

    @Query("SELECT * FROM phase12_asset_catalog WHERE projectId = :projectId ORDER BY updatedAt DESC")
    suspend fun getForProject(projectId: String): List<AssetCatalogMetadataEntity>

    @Query("SELECT * FROM phase12_asset_catalog ORDER BY updatedAt DESC")
    suspend fun getAll(): List<AssetCatalogMetadataEntity>

    @Query("SELECT * FROM phase12_asset_catalog WHERE assetId = :assetId LIMIT 1")
    suspend fun getById(assetId: String): AssetCatalogMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AssetCatalogMetadataEntity)

    @Query("DELETE FROM phase12_asset_catalog WHERE assetId = :assetId")
    suspend fun deleteById(assetId: String)

    @Query("DELETE FROM phase12_asset_catalog WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}
