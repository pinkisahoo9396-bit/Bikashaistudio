package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface Phase52ProblemCaseDao {
    @Query("SELECT * FROM phase52_problem_cases ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Phase52ProblemCaseEntity>>

    @Query("SELECT * FROM phase52_problem_cases ORDER BY updatedAt DESC")
    suspend fun getAll(): List<Phase52ProblemCaseEntity>

    @Query("SELECT * FROM phase52_problem_cases WHERE problemCode = :code LIMIT 1")
    suspend fun getByCode(code: String): Phase52ProblemCaseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase52ProblemCaseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase52ProblemCaseEntity>)
}

@Dao
interface Phase52FreeTechResourceDao {
    @Query("SELECT * FROM phase52_free_tech_resources ORDER BY domainCategory ASC, resourceName ASC")
    fun observeAll(): Flow<List<Phase52FreeTechResourceEntity>>

    @Query("SELECT * FROM phase52_free_tech_resources ORDER BY domainCategory ASC")
    suspend fun getAll(): List<Phase52FreeTechResourceEntity>

    @Query("SELECT * FROM phase52_free_tech_resources WHERE resourceCode = :code LIMIT 1")
    suspend fun getByCode(code: String): Phase52FreeTechResourceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase52FreeTechResourceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase52FreeTechResourceEntity>)
}

@Dao
interface Phase52BikashFreeEngineDao {
    @Query("SELECT * FROM phase52_bikash_free_engines ORDER BY engineCode ASC")
    fun observeAll(): Flow<List<Phase52BikashFreeEngineEntity>>

    @Query("SELECT * FROM phase52_bikash_free_engines ORDER BY engineCode ASC")
    suspend fun getAll(): List<Phase52BikashFreeEngineEntity>

    @Query("SELECT * FROM phase52_bikash_free_engines WHERE engineCode = :code LIMIT 1")
    suspend fun getByCode(code: String): Phase52BikashFreeEngineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase52BikashFreeEngineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase52BikashFreeEngineEntity>)
}

@Dao
interface Phase52GlobalPartnershipDao {
    @Query("SELECT * FROM phase52_global_partnerships ORDER BY category ASC, organizationName ASC")
    fun observeAll(): Flow<List<Phase52GlobalPartnershipEntity>>

    @Query("SELECT * FROM phase52_global_partnerships ORDER BY category ASC")
    suspend fun getAll(): List<Phase52GlobalPartnershipEntity>

    @Query("SELECT * FROM phase52_global_partnerships WHERE partnerCode = :code LIMIT 1")
    suspend fun getByCode(code: String): Phase52GlobalPartnershipEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase52GlobalPartnershipEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase52GlobalPartnershipEntity>)
}

@Dao
interface Phase52GrantApplicationDao {
    @Query("SELECT * FROM phase52_grant_applications ORDER BY programCategory ASC")
    fun observeAll(): Flow<List<Phase52GrantApplicationEntity>>

    @Query("SELECT * FROM phase52_grant_applications ORDER BY programCategory ASC")
    suspend fun getAll(): List<Phase52GrantApplicationEntity>

    @Query("SELECT * FROM phase52_grant_applications WHERE applicationCode = :code LIMIT 1")
    suspend fun getByCode(code: String): Phase52GrantApplicationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase52GrantApplicationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase52GrantApplicationEntity>)
}

@Dao
interface Phase52InfraLevelPlanDao {
    @Query("SELECT * FROM phase52_infra_level_plans ORDER BY levelNumber ASC")
    fun observeAll(): Flow<List<Phase52InfraLevelPlanEntity>>

    @Query("SELECT * FROM phase52_infra_level_plans ORDER BY levelNumber ASC")
    suspend fun getAll(): List<Phase52InfraLevelPlanEntity>

    @Query("SELECT * FROM phase52_infra_level_plans WHERE levelNumber = :level LIMIT 1")
    suspend fun getByLevel(level: Int): Phase52InfraLevelPlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase52InfraLevelPlanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase52InfraLevelPlanEntity>)
}

@Dao
interface Phase52SelfDevImprovementDao {
    @Query("SELECT * FROM phase52_self_dev_improvements ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Phase52SelfDevImprovementEntity>>

    @Query("SELECT * FROM phase52_self_dev_improvements ORDER BY updatedAt DESC")
    suspend fun getAll(): List<Phase52SelfDevImprovementEntity>

    @Query("SELECT * FROM phase52_self_dev_improvements WHERE improvementCode = :code LIMIT 1")
    suspend fun getByCode(code: String): Phase52SelfDevImprovementEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase52SelfDevImprovementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase52SelfDevImprovementEntity>)
}

@Dao
interface Phase52DepartmentCoordDao {
    @Query("SELECT * FROM phase52_department_coords ORDER BY deptCode ASC")
    fun observeAll(): Flow<List<Phase52DepartmentCoordEntity>>

    @Query("SELECT * FROM phase52_department_coords ORDER BY deptCode ASC")
    suspend fun getAll(): List<Phase52DepartmentCoordEntity>

    @Query("SELECT * FROM phase52_department_coords WHERE deptCode = :code LIMIT 1")
    suspend fun getByCode(code: String): Phase52DepartmentCoordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase52DepartmentCoordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase52DepartmentCoordEntity>)
}

@Dao
interface Phase52TaskHistoryDao {
    @Query("SELECT * FROM phase52_task_history ORDER BY createdAt DESC, stepNumber ASC LIMIT 60")
    fun observeRecent(): Flow<List<Phase52TaskHistoryEntity>>

    @Query("SELECT * FROM phase52_task_history ORDER BY createdAt DESC LIMIT 100")
    suspend fun getRecent(): List<Phase52TaskHistoryEntity>

    @Query("SELECT * FROM phase52_task_history WHERE taskFingerprint = :fingerprint LIMIT 1")
    suspend fun findByFingerprint(fingerprint: String): Phase52TaskHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<Phase52TaskHistoryEntity>)
}

@Dao
interface Phase52ApprovalGateDao {
    @Query("SELECT * FROM phase52_approval_gates ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Phase52ApprovalGateEntity>>

    @Query("SELECT * FROM phase52_approval_gates ORDER BY updatedAt DESC")
    suspend fun getAll(): List<Phase52ApprovalGateEntity>

    @Query("SELECT * FROM phase52_approval_gates WHERE gateId = :gateId LIMIT 1")
    suspend fun getById(gateId: String): Phase52ApprovalGateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase52ApprovalGateEntity)
}

@Dao
interface Phase52ZeroCostGeniusControlDao {
    @Query("SELECT * FROM phase52_zerocost_genius_control LIMIT 1")
    fun observePrimary(): Flow<Phase52ZeroCostGeniusControlEntity?>

    @Query("SELECT * FROM phase52_zerocost_genius_control LIMIT 1")
    suspend fun getPrimary(): Phase52ZeroCostGeniusControlEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase52ZeroCostGeniusControlEntity)
}

@Dao
interface Phase52AuditLogDao {
    @Query("SELECT * FROM phase52_audit_logs ORDER BY createdAt DESC LIMIT 80")
    fun observeRecent(): Flow<List<Phase52AuditLogEntity>>

    @Query("SELECT * FROM phase52_audit_logs ORDER BY createdAt DESC LIMIT 80")
    suspend fun getRecent(): List<Phase52AuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: Phase52AuditLogEntity)
}
