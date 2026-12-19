package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface Phase41EmpireSubCeoDao {
    @Query("SELECT * FROM phase41_empire_executive_ceos ORDER BY subCeoCode ASC")
    fun observeAll(): Flow<List<Phase41EmpireSubCeoEntity>>

    @Query("SELECT * FROM phase41_empire_executive_ceos ORDER BY subCeoCode ASC")
    suspend fun getAll(): List<Phase41EmpireSubCeoEntity>

    @Query("SELECT * FROM phase41_empire_executive_ceos WHERE subCeoCode = :code LIMIT 1")
    suspend fun getByCode(code: String): Phase41EmpireSubCeoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase41EmpireSubCeoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase41EmpireSubCeoEntity>)
}

@Dao
interface Phase41EmpireDailyCycleDao {
    @Query("SELECT * FROM phase41_empire_daily_cycles ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Phase41EmpireDailyCycleEntity>>

    @Query("SELECT * FROM phase41_empire_daily_cycles ORDER BY createdAt DESC")
    suspend fun getAll(): List<Phase41EmpireDailyCycleEntity>

    @Query("SELECT * FROM phase41_empire_daily_cycles WHERE cycleId = :cycleId LIMIT 1")
    suspend fun getById(cycleId: String): Phase41EmpireDailyCycleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase41EmpireDailyCycleEntity)
}

@Dao
interface Phase41EmpireDailyStepDao {
    @Query("SELECT * FROM phase41_empire_daily_steps ORDER BY updatedAt DESC, stepNumber ASC")
    fun observeAll(): Flow<List<Phase41EmpireDailyStepEntity>>

    @Query("SELECT * FROM phase41_empire_daily_steps WHERE cycleId = :cycleId ORDER BY stepNumber ASC")
    suspend fun getForCycle(cycleId: String): List<Phase41EmpireDailyStepEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase41EmpireDailyStepEntity>)
}

@Dao
interface Phase41EmpireInfraReadinessDao {
    @Query("SELECT * FROM phase41_empire_infra_readiness ORDER BY pillarCode ASC")
    fun observeAll(): Flow<List<Phase41EmpireInfraReadinessEntity>>

    @Query("SELECT * FROM phase41_empire_infra_readiness ORDER BY pillarCode ASC")
    suspend fun getAll(): List<Phase41EmpireInfraReadinessEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase41EmpireInfraReadinessEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase41EmpireInfraReadinessEntity>)
}

@Dao
interface Phase41EmpireGovernanceDao {
    @Query("SELECT * FROM phase41_empire_governance_state WHERE configId = 'empire41_primary_governance' LIMIT 1")
    fun observeConfig(): Flow<Phase41EmpireGovernanceEntity?>

    @Query("SELECT * FROM phase41_empire_governance_state WHERE configId = 'empire41_primary_governance' LIMIT 1")
    suspend fun getConfig(): Phase41EmpireGovernanceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase41EmpireGovernanceEntity)
}

@Dao
interface Phase41EmpireOwnerGateDao {
    @Query("SELECT * FROM phase41_empire_owner_gates ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Phase41EmpireOwnerGateEntity>>

    @Query("SELECT * FROM phase41_empire_owner_gates ORDER BY createdAt DESC")
    suspend fun getAll(): List<Phase41EmpireOwnerGateEntity>

    @Query("SELECT * FROM phase41_empire_owner_gates WHERE gateId = :gateId LIMIT 1")
    suspend fun getById(gateId: String): Phase41EmpireOwnerGateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase41EmpireOwnerGateEntity)
}
