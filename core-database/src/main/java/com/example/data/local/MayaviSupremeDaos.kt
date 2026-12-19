package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MayaviSuperCrewDepartmentDao {
    @Query("SELECT * FROM mayavi_supercrew_departments ORDER BY crewNumber ASC")
    fun observeAll(): Flow<List<MayaviSuperCrewDepartmentEntity>>

    @Query("SELECT * FROM mayavi_supercrew_departments ORDER BY crewNumber ASC")
    suspend fun getAll(): List<MayaviSuperCrewDepartmentEntity>

    @Query("SELECT * FROM mayavi_supercrew_departments WHERE departmentCode = :code LIMIT 1")
    suspend fun getByCode(code: String): MayaviSuperCrewDepartmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<MayaviSuperCrewDepartmentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: MayaviSuperCrewDepartmentEntity)
}

@Dao
interface MayaviSuperCrewTaskDao {
    @Query("SELECT * FROM mayavi_supercrew_tasks ORDER BY updatedAt DESC LIMIT 120")
    fun observeRecent(): Flow<List<MayaviSuperCrewTaskEntity>>

    @Query("SELECT * FROM mayavi_supercrew_tasks ORDER BY createdAt ASC")
    suspend fun getAll(): List<MayaviSuperCrewTaskEntity>

    @Query("SELECT * FROM mayavi_supercrew_tasks WHERE taskId = :taskId LIMIT 1")
    suspend fun getById(taskId: String): MayaviSuperCrewTaskEntity?

    @Query("SELECT * FROM mayavi_supercrew_tasks WHERE projectId = :projectId ORDER BY createdAt ASC")
    suspend fun getByProject(projectId: String): List<MayaviSuperCrewTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: MayaviSuperCrewTaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tasks: List<MayaviSuperCrewTaskEntity>)
}

@Dao
interface MayaviSharedMemoryDao {
    @Query("SELECT * FROM mayavi_shared_memory ORDER BY updatedAt DESC LIMIT 80")
    fun observeRecent(): Flow<List<MayaviSharedMemoryEntity>>

    @Query("SELECT * FROM mayavi_shared_memory ORDER BY updatedAt DESC")
    suspend fun getAll(): List<MayaviSharedMemoryEntity>

    @Query("SELECT * FROM mayavi_shared_memory WHERE memoryKey = :key LIMIT 1")
    suspend fun getByKey(key: String): MayaviSharedMemoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: MayaviSharedMemoryEntity)
}

@Dao
interface MayaviLegacyCinemaProjectDao {
    @Query("SELECT * FROM mayavi_legacy_cinema_projects ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<MayaviLegacyCinemaProjectEntity>>

    @Query("SELECT * FROM mayavi_legacy_cinema_projects ORDER BY updatedAt DESC")
    suspend fun getAll(): List<MayaviLegacyCinemaProjectEntity>

    @Query("SELECT * FROM mayavi_legacy_cinema_projects WHERE projectCode = :code LIMIT 1")
    suspend fun getByCode(code: String): MayaviLegacyCinemaProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: MayaviLegacyCinemaProjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(projects: List<MayaviLegacyCinemaProjectEntity>)
}

@Dao
interface MayaviGpuOrchestrationJobDao {
    @Query("SELECT * FROM mayavi_gpu_orchestration_jobs ORDER BY priorityRank ASC, updatedAt DESC")
    fun observeAll(): Flow<List<MayaviGpuOrchestrationJobEntity>>

    @Query("SELECT * FROM mayavi_gpu_orchestration_jobs ORDER BY priorityRank ASC, updatedAt DESC")
    suspend fun getAll(): List<MayaviGpuOrchestrationJobEntity>

    @Query("SELECT * FROM mayavi_gpu_orchestration_jobs WHERE jobId = :jobId LIMIT 1")
    suspend fun getById(jobId: String): MayaviGpuOrchestrationJobEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(job: MayaviGpuOrchestrationJobEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(jobs: List<MayaviGpuOrchestrationJobEntity>)
}

@Dao
interface MayaviDigitalAgreementDao {
    @Query("SELECT * FROM mayavi_digital_agreements ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<MayaviDigitalAgreementEntity>>

    @Query("SELECT * FROM mayavi_digital_agreements ORDER BY updatedAt DESC")
    suspend fun getAll(): List<MayaviDigitalAgreementEntity>

    @Query("SELECT * FROM mayavi_digital_agreements WHERE agreementId = :id LIMIT 1")
    suspend fun getById(id: String): MayaviDigitalAgreementEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: MayaviDigitalAgreementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<MayaviDigitalAgreementEntity>)
}

@Dao
interface MayaviSupremeControlDao {
    @Query("SELECT * FROM mayavi_supreme_control WHERE configId = 'mayavi_supreme_primary' LIMIT 1")
    fun observePrimary(): Flow<MayaviSupremeControlEntity?>

    @Query("SELECT * FROM mayavi_supreme_control WHERE configId = 'mayavi_supreme_primary' LIMIT 1")
    suspend fun getPrimary(): MayaviSupremeControlEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(control: MayaviSupremeControlEntity)
}
