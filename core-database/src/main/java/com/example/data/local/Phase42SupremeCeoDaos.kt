package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface Phase42SupremeCeoStateDao {
    @Query("SELECT * FROM phase42_supreme_ceo_state WHERE configId = 'supreme_ceo_42_primary' LIMIT 1")
    fun observeState(): Flow<Phase42SupremeCeoStateEntity?>

    @Query("SELECT * FROM phase42_supreme_ceo_state WHERE configId = 'supreme_ceo_42_primary' LIMIT 1")
    suspend fun getState(): Phase42SupremeCeoStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase42SupremeCeoStateEntity)
}

@Dao
interface Phase42AutonomousWorkItemDao {
    @Query("SELECT * FROM phase42_autonomous_work_items ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Phase42AutonomousWorkItemEntity>>

    @Query("SELECT * FROM phase42_autonomous_work_items ORDER BY updatedAt DESC")
    suspend fun getAll(): List<Phase42AutonomousWorkItemEntity>

    @Query("SELECT * FROM phase42_autonomous_work_items WHERE workId = :workId LIMIT 1")
    suspend fun getById(workId: String): Phase42AutonomousWorkItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase42AutonomousWorkItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase42AutonomousWorkItemEntity>)
}

@Dao
interface Phase42Level3ApprovalDao {
    @Query("SELECT * FROM phase42_level3_approvals ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Phase42Level3ApprovalEntity>>

    @Query("SELECT * FROM phase42_level3_approvals ORDER BY createdAt DESC")
    suspend fun getAll(): List<Phase42Level3ApprovalEntity>

    @Query("SELECT * FROM phase42_level3_approvals WHERE approvalId = :approvalId LIMIT 1")
    suspend fun getById(approvalId: String): Phase42Level3ApprovalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase42Level3ApprovalEntity)
}

@Dao
interface Phase42SelfMonitorCheckDao {
    @Query("SELECT * FROM phase42_self_monitor_checks ORDER BY monitorCode ASC")
    fun observeAll(): Flow<List<Phase42SelfMonitorCheckEntity>>

    @Query("SELECT * FROM phase42_self_monitor_checks ORDER BY monitorCode ASC")
    suspend fun getAll(): List<Phase42SelfMonitorCheckEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase42SelfMonitorCheckEntity>)
}

@Dao
interface Phase42StableSnapshotDao {
    @Query("SELECT * FROM phase42_stable_snapshots ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Phase42StableSnapshotEntity>>

    @Query("SELECT * FROM phase42_stable_snapshots ORDER BY createdAt DESC")
    suspend fun getAll(): List<Phase42StableSnapshotEntity>

    @Query("SELECT * FROM phase42_stable_snapshots WHERE snapshotId = :snapshotId LIMIT 1")
    suspend fun getById(snapshotId: String): Phase42StableSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase42StableSnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase42StableSnapshotEntity>)
}

@Dao
interface Phase42CeoAuditLogDao {
    @Query("SELECT * FROM phase42_ceo_audit_logs ORDER BY createdAt DESC LIMIT 120")
    fun observeRecent(): Flow<List<Phase42CeoAuditLogEntity>>

    @Query("SELECT * FROM phase42_ceo_audit_logs ORDER BY createdAt DESC")
    suspend fun getAll(): List<Phase42CeoAuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: Phase42CeoAuditLogEntity)
}
