package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface Phase38AiTechProfileDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase38AiTechProfileEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase38AiTechProfileEntity)

    @Query("SELECT * FROM phase38_ai_tech_profiles ORDER BY profileId ASC")
    fun observeAll(): Flow<List<Phase38AiTechProfileEntity>>

    @Query("SELECT * FROM phase38_ai_tech_profiles ORDER BY profileId ASC")
    suspend fun getAll(): List<Phase38AiTechProfileEntity>
}

@Dao
interface Phase38CapabilityBenchmarkDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase38CapabilityBenchmarkEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase38CapabilityBenchmarkEntity)

    @Query("SELECT * FROM phase38_capability_benchmarks ORDER BY domainId ASC")
    fun observeAll(): Flow<List<Phase38CapabilityBenchmarkEntity>>

    @Query("SELECT * FROM phase38_capability_benchmarks ORDER BY domainId ASC")
    suspend fun getAll(): List<Phase38CapabilityBenchmarkEntity>
}

@Dao
interface Phase38CleanRoomProjectDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase38CleanRoomProjectEntity)

    @Query("SELECT * FROM phase38_clean_room_projects ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Phase38CleanRoomProjectEntity>>

    @Query("SELECT * FROM phase38_clean_room_projects WHERE projectId = :projectId LIMIT 1")
    suspend fun getById(projectId: String): Phase38CleanRoomProjectEntity?

    @Query("SELECT * FROM phase38_clean_room_projects ORDER BY updatedAt DESC")
    suspend fun getAll(): List<Phase38CleanRoomProjectEntity>
}

@Dao
interface Phase38EthicalSecurityFindingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase38EthicalSecurityFindingEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase38EthicalSecurityFindingEntity)

    @Query("SELECT * FROM phase38_ethical_security_findings ORDER BY createdAt DESC LIMIT 50")
    fun observeRecent(): Flow<List<Phase38EthicalSecurityFindingEntity>>

    @Query("SELECT * FROM phase38_ethical_security_findings ORDER BY createdAt DESC")
    suspend fun getAll(): List<Phase38EthicalSecurityFindingEntity>
}

@Dao
interface Phase38OpenModelDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase38OpenModelEntity>)

    @Query("SELECT * FROM phase38_open_models ORDER BY categoryCode ASC, modelName ASC")
    fun observeAll(): Flow<List<Phase38OpenModelEntity>>

    @Query("SELECT * FROM phase38_open_models ORDER BY categoryCode ASC, modelName ASC")
    suspend fun getAll(): List<Phase38OpenModelEntity>
}

@Dao
interface Phase38ProprietaryLabDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase38ProprietaryLabEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase38ProprietaryLabEntity)

    @Query("SELECT * FROM phase38_proprietary_labs ORDER BY labId ASC")
    fun observeAll(): Flow<List<Phase38ProprietaryLabEntity>>

    @Query("SELECT * FROM phase38_proprietary_labs WHERE labId = :labId LIMIT 1")
    suspend fun getById(labId: String): Phase38ProprietaryLabEntity?

    @Query("SELECT * FROM phase38_proprietary_labs ORDER BY labId ASC")
    suspend fun getAll(): List<Phase38ProprietaryLabEntity>
}

@Dao
interface Phase38EvolutionCycleDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase38EvolutionCycleEntity)

    @Query("SELECT * FROM phase38_evolution_cycles ORDER BY createdAt DESC LIMIT 30")
    fun observeRecent(): Flow<List<Phase38EvolutionCycleEntity>>

    @Query("SELECT * FROM phase38_evolution_cycles ORDER BY createdAt DESC")
    suspend fun getAll(): List<Phase38EvolutionCycleEntity>
}
