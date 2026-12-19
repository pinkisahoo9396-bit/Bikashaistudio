package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface Phase25ProductionJobDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJob(job: Phase25ProductionJobEntity)

    @Query("SELECT * FROM phase25_production_jobs WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeJobsForProject(projectId: String): Flow<List<Phase25ProductionJobEntity>>

    @Query("SELECT * FROM phase25_production_jobs ORDER BY updatedAt DESC")
    fun observeAllJobs(): Flow<List<Phase25ProductionJobEntity>>

    @Query("SELECT * FROM phase25_production_jobs WHERE jobId = :jobId LIMIT 1")
    suspend fun getJobById(jobId: String): Phase25ProductionJobEntity?

    @Query("SELECT * FROM phase25_production_jobs WHERE projectId = :projectId ORDER BY updatedAt DESC")
    suspend fun getJobsForProject(projectId: String): List<Phase25ProductionJobEntity>

    @Query(
        "SELECT * FROM phase25_production_jobs WHERE idempotencyKey = :idempotencyKey " +
            "AND isCancelled = 0 AND overallStatus NOT IN ('COMPLETED', 'FAILED') LIMIT 1"
    )
    suspend fun findActiveJobByIdempotencyKey(idempotencyKey: String): Phase25ProductionJobEntity?

    @Query(
        "SELECT * FROM phase25_production_jobs WHERE isCancelled = 0 " +
            "AND overallStatus IN ('RUNNING', 'READY', 'WAITING_FOR_APPROVAL') ORDER BY updatedAt DESC"
    )
    suspend fun getUnfinishedJobs(): List<Phase25ProductionJobEntity>
}

@Dao
interface Phase25StepStateDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStep(step: Phase25StepStateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSteps(steps: List<Phase25StepStateEntity>)

    @Query("SELECT * FROM phase25_step_states WHERE jobId = :jobId ORDER BY stepNumber ASC")
    fun observeStepsForJob(jobId: String): Flow<List<Phase25StepStateEntity>>

    @Query("SELECT * FROM phase25_step_states WHERE jobId = :jobId ORDER BY stepNumber ASC")
    suspend fun getStepsForJob(jobId: String): List<Phase25StepStateEntity>

    @Query("SELECT * FROM phase25_step_states WHERE jobId = :jobId AND stepNumber = :stepNumber LIMIT 1")
    suspend fun getStep(jobId: String, stepNumber: Int): Phase25StepStateEntity?

    @Query("SELECT * FROM phase25_step_states WHERE status = 'RUNNING'")
    suspend fun getAllRunningSteps(): List<Phase25StepStateEntity>
}

@Dao
interface Phase25SceneMatrixDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScene(scene: Phase25SceneMatrixEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScenes(scenes: List<Phase25SceneMatrixEntity>)

    @Query("SELECT * FROM phase25_scene_matrix WHERE jobId = :jobId ORDER BY sceneNumber ASC")
    fun observeScenesForJob(jobId: String): Flow<List<Phase25SceneMatrixEntity>>

    @Query("SELECT * FROM phase25_scene_matrix WHERE jobId = :jobId ORDER BY sceneNumber ASC")
    suspend fun getScenesForJob(jobId: String): List<Phase25SceneMatrixEntity>

    @Query("SELECT * FROM phase25_scene_matrix WHERE jobId = :jobId AND sceneNumber = :sceneNumber LIMIT 1")
    suspend fun getScene(jobId: String, sceneNumber: Int): Phase25SceneMatrixEntity?
}

@Dao
interface Phase25TaskHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: Phase25TaskHistoryEntity)

    @Query("SELECT * FROM phase25_task_history WHERE jobId = :jobId ORDER BY createdAt DESC LIMIT 120")
    fun observeHistoryForJob(jobId: String): Flow<List<Phase25TaskHistoryEntity>>

    @Query("SELECT * FROM phase25_task_history WHERE jobId = :jobId ORDER BY createdAt DESC")
    suspend fun getHistoryForJob(jobId: String): List<Phase25TaskHistoryEntity>
}

@Dao
interface Phase25CostApprovalDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertApproval(approval: Phase25CostApprovalEntity)

    @Query("SELECT * FROM phase25_cost_approvals WHERE jobId = :jobId ORDER BY createdAt DESC")
    fun observeApprovalsForJob(jobId: String): Flow<List<Phase25CostApprovalEntity>>

    @Query("SELECT * FROM phase25_cost_approvals WHERE jobId = :jobId ORDER BY createdAt DESC")
    suspend fun getApprovalsForJob(jobId: String): List<Phase25CostApprovalEntity>

    @Query("SELECT * FROM phase25_cost_approvals WHERE approvalId = :approvalId LIMIT 1")
    suspend fun getApprovalById(approvalId: String): Phase25CostApprovalEntity?
}

@Dao
interface Phase25DirectorSuggestionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSuggestion(suggestion: Phase25DirectorSuggestionEntity)

    @Query("SELECT * FROM phase25_director_suggestions WHERE jobId = :jobId ORDER BY sceneNumber ASC")
    fun observeSuggestionsForJob(jobId: String): Flow<List<Phase25DirectorSuggestionEntity>>

    @Query("SELECT * FROM phase25_director_suggestions WHERE jobId = :jobId ORDER BY sceneNumber ASC")
    suspend fun getSuggestionsForJob(jobId: String): List<Phase25DirectorSuggestionEntity>

    @Query("SELECT * FROM phase25_director_suggestions WHERE suggestionId = :suggestionId LIMIT 1")
    suspend fun getSuggestionById(suggestionId: String): Phase25DirectorSuggestionEntity?
}
