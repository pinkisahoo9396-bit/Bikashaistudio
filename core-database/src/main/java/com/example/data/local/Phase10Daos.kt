package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface Phase10PlanDao {
    @Query("SELECT * FROM phase10_production_plans WHERE projectId = :projectId LIMIT 1")
    fun observePlan(projectId: String): Flow<ProductionPlanEntity?>

    @Query("SELECT * FROM phase10_production_plans WHERE projectId = :projectId LIMIT 1")
    suspend fun getPlan(projectId: String): ProductionPlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlan(plan: ProductionPlanEntity)

    @Query("DELETE FROM phase10_production_plans WHERE projectId = :projectId")
    suspend fun deletePlan(projectId: String)
}

@Dao
interface ProductionTaskDao {
    @Query("SELECT * FROM phase10_production_tasks WHERE projectId = :projectId ORDER BY stageOrder ASC, sceneNumber ASC, priority DESC")
    fun observeTasksForProject(projectId: String): Flow<List<ProductionTaskEntity>>

    @Query("SELECT * FROM phase10_production_tasks WHERE projectId = :projectId ORDER BY stageOrder ASC, sceneNumber ASC, priority DESC")
    suspend fun getTasksForProject(projectId: String): List<ProductionTaskEntity>

    @Query("SELECT * FROM phase10_production_tasks WHERE taskId = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: String): ProductionTaskEntity?

    @Query("SELECT * FROM phase10_production_tasks WHERE projectId = :projectId AND payloadHash = :payloadHash AND status NOT IN ('FAILED', 'CANCELLED') LIMIT 1")
    suspend fun findActiveByPayloadHash(projectId: String, payloadHash: String): ProductionTaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: ProductionTaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tasks: List<ProductionTaskEntity>)

    @Query("DELETE FROM phase10_production_tasks WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface SceneOperationDao {
    @Query("SELECT * FROM phase10_scene_operations WHERE projectId = :projectId ORDER BY sceneNumber ASC, operationIndex ASC")
    fun observeForProject(projectId: String): Flow<List<SceneOperationStateEntity>>

    @Query("SELECT * FROM phase10_scene_operations WHERE projectId = :projectId ORDER BY sceneNumber ASC, operationIndex ASC")
    suspend fun getForProject(projectId: String): List<SceneOperationStateEntity>

    @Query("SELECT * FROM phase10_scene_operations WHERE projectId = :projectId AND sceneNumber = :sceneNumber ORDER BY operationIndex ASC")
    suspend fun getForScene(projectId: String, sceneNumber: Int): List<SceneOperationStateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOperation(operation: SceneOperationStateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(operations: List<SceneOperationStateEntity>)

    @Query("DELETE FROM phase10_scene_operations WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface SceneShotSelectionDao {
    @Query("SELECT * FROM phase10_shot_selections WHERE projectId = :projectId ORDER BY sceneNumber ASC, shotNumber ASC")
    fun observeForProject(projectId: String): Flow<List<SceneShotSelectionEntity>>

    @Query("SELECT * FROM phase10_shot_selections WHERE projectId = :projectId ORDER BY sceneNumber ASC, shotNumber ASC")
    suspend fun getForProject(projectId: String): List<SceneShotSelectionEntity>

    @Query("SELECT * FROM phase10_shot_selections WHERE projectId = :projectId AND sceneNumber = :sceneNumber ORDER BY shotNumber ASC")
    suspend fun getForScene(projectId: String, sceneNumber: Int): List<SceneShotSelectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShot(shot: SceneShotSelectionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(shots: List<SceneShotSelectionEntity>)

    @Query("DELETE FROM phase10_shot_selections WHERE projectId = :projectId AND sceneNumber = :sceneNumber")
    suspend fun deleteForScene(projectId: String, sceneNumber: Int)

    @Query("DELETE FROM phase10_shot_selections WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface CreativeApprovalDao {
    @Query("SELECT * FROM phase10_creative_approvals WHERE projectId = :projectId ORDER BY assetCategory ASC, assetKey ASC")
    fun observeForProject(projectId: String): Flow<List<CreativeAssetApprovalEntity>>

    @Query("SELECT * FROM phase10_creative_approvals WHERE projectId = :projectId")
    suspend fun getForProject(projectId: String): List<CreativeAssetApprovalEntity>

    @Query("SELECT * FROM phase10_creative_approvals WHERE projectId = :projectId AND assetCategory = :category AND assetKey = :assetKey LIMIT 1")
    suspend fun getApproval(projectId: String, category: String, assetKey: String): CreativeAssetApprovalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertApproval(approval: CreativeAssetApprovalEntity)

    @Query("DELETE FROM phase10_creative_approvals WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface ProductionReportDao {
    @Query("SELECT * FROM phase10_production_reports WHERE projectId = :projectId LIMIT 1")
    fun observeReport(projectId: String): Flow<ProductionReportEntity?>

    @Query("SELECT * FROM phase10_production_reports WHERE projectId = :projectId LIMIT 1")
    suspend fun getReport(projectId: String): ProductionReportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReport(report: ProductionReportEntity)

    @Query("DELETE FROM phase10_production_reports WHERE projectId = :projectId")
    suspend fun deleteReport(projectId: String)
}
