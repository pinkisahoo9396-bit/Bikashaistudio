package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface Phase48BrainDepartmentDao {
    @Query("SELECT * FROM phase48_brain_departments ORDER BY deptCode ASC")
    fun observeAll(): Flow<List<Phase48BrainDepartmentEntity>>

    @Query("SELECT * FROM phase48_brain_departments ORDER BY deptCode ASC")
    suspend fun getAll(): List<Phase48BrainDepartmentEntity>

    @Query("SELECT * FROM phase48_brain_departments WHERE deptCode = :code LIMIT 1")
    suspend fun getByCode(code: String): Phase48BrainDepartmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase48BrainDepartmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase48BrainDepartmentEntity>)
}

@Dao
interface Phase48BikashTechEngineDao {
    @Query("SELECT * FROM phase48_bikash_tech_engines ORDER BY engineCode ASC")
    fun observeAll(): Flow<List<Phase48BikashTechEngineEntity>>

    @Query("SELECT * FROM phase48_bikash_tech_engines ORDER BY engineCode ASC")
    suspend fun getAll(): List<Phase48BikashTechEngineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase48BikashTechEngineEntity>)
}

@Dao
interface Phase48TechResearchIntelDao {
    @Query("SELECT * FROM phase48_tech_research_intel ORDER BY domainCode ASC")
    fun observeAll(): Flow<List<Phase48TechResearchIntelEntity>>

    @Query("SELECT * FROM phase48_tech_research_intel ORDER BY domainCode ASC")
    suspend fun getAll(): List<Phase48TechResearchIntelEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase48TechResearchIntelEntity>)
}

@Dao
interface Phase48SoftwareUpgradeDao {
    @Query("SELECT * FROM phase48_software_upgrades ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Phase48SoftwareUpgradeEntity>>

    @Query("SELECT * FROM phase48_software_upgrades ORDER BY updatedAt DESC")
    suspend fun getAll(): List<Phase48SoftwareUpgradeEntity>

    @Query("SELECT * FROM phase48_software_upgrades WHERE upgradeId = :id LIMIT 1")
    suspend fun getById(id: String): Phase48SoftwareUpgradeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase48SoftwareUpgradeEntity)
}

@Dao
interface Phase48DailyOperationStepDao {
    @Query("SELECT * FROM phase48_daily_operation_steps ORDER BY orderIndex ASC")
    fun observeAll(): Flow<List<Phase48DailyOperationStepEntity>>

    @Query("SELECT * FROM phase48_daily_operation_steps ORDER BY orderIndex ASC")
    suspend fun getAll(): List<Phase48DailyOperationStepEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase48DailyOperationStepEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<Phase48DailyOperationStepEntity>)
}

@Dao
interface Phase48BrainActionRunDao {
    @Query("SELECT * FROM phase48_brain_action_runs ORDER BY createdAt DESC LIMIT 80")
    fun observeRecent(): Flow<List<Phase48BrainActionRunEntity>>

    @Query("SELECT * FROM phase48_brain_action_runs ORDER BY createdAt DESC LIMIT 80")
    suspend fun getRecent(): List<Phase48BrainActionRunEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: Phase48BrainActionRunEntity)
}

@Dao
interface Phase48BrainControlDao {
    @Query("SELECT * FROM phase48_brain_control WHERE configId = 'company_brain_48_primary' LIMIT 1")
    fun observePrimary(): Flow<Phase48BrainControlEntity?>

    @Query("SELECT * FROM phase48_brain_control WHERE configId = 'company_brain_48_primary' LIMIT 1")
    suspend fun getPrimary(): Phase48BrainControlEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Phase48BrainControlEntity)
}

@Dao
interface Phase48BrainAuditLogDao {
    @Query("SELECT * FROM phase48_brain_audit_logs ORDER BY createdAt DESC LIMIT 150")
    fun observeRecent(): Flow<List<Phase48BrainAuditLogEntity>>

    @Query("SELECT * FROM phase48_brain_audit_logs ORDER BY createdAt DESC LIMIT 150")
    suspend fun getRecent(): List<Phase48BrainAuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: Phase48BrainAuditLogEntity)
}
