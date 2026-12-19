package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MovieAutomationWorkflowDao {
    @Query("SELECT * FROM phase15_movie_workflows ORDER BY updatedAt DESC")
    fun observeAllWorkflows(): Flow<List<MovieAutomationWorkflowEntity>>

    @Query("SELECT * FROM phase15_movie_workflows ORDER BY updatedAt DESC")
    suspend fun getAllWorkflowsDirect(): List<MovieAutomationWorkflowEntity>

    @Query("SELECT * FROM phase15_movie_workflows WHERE projectId = :projectId LIMIT 1")
    fun observeWorkflow(projectId: String): Flow<MovieAutomationWorkflowEntity?>

    @Query("SELECT * FROM phase15_movie_workflows WHERE projectId = :projectId LIMIT 1")
    suspend fun getWorkflowDirect(projectId: String): MovieAutomationWorkflowEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkflow(entity: MovieAutomationWorkflowEntity)

    @Query("DELETE FROM phase15_movie_workflows WHERE projectId = :projectId")
    suspend fun deleteWorkflow(projectId: String)
}

@Dao
interface StoryVersionHistoryDao {
    @Query("SELECT * FROM phase15_story_versions WHERE projectId = :projectId ORDER BY versionNumber DESC")
    fun observeVersionsForProject(projectId: String): Flow<List<StoryVersionHistoryEntity>>

    @Query("SELECT * FROM phase15_story_versions WHERE projectId = :projectId ORDER BY versionNumber DESC")
    suspend fun getVersionsForProjectDirect(projectId: String): List<StoryVersionHistoryEntity>

    @Query("SELECT * FROM phase15_story_versions WHERE projectId = :projectId AND isApproved = 1 ORDER BY versionNumber DESC LIMIT 1")
    suspend fun getLatestApproved(projectId: String): StoryVersionHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVersion(entity: StoryVersionHistoryEntity)

    @Query("DELETE FROM phase15_story_versions WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface ScreenplayVersionSnapshotDao {
    @Query("SELECT * FROM phase15_screenplay_versions WHERE projectId = :projectId ORDER BY versionNumber DESC")
    fun observeSnapshots(projectId: String): Flow<List<ScreenplayVersionSnapshotEntity>>

    @Query("SELECT * FROM phase15_screenplay_versions WHERE projectId = :projectId ORDER BY versionNumber DESC")
    suspend fun getSnapshotsDirect(projectId: String): List<ScreenplayVersionSnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshot(entity: ScreenplayVersionSnapshotEntity)

    @Query("DELETE FROM phase15_screenplay_versions WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface SceneProductionBreakdownDao {
    @Query("SELECT * FROM phase15_scene_breakdowns WHERE projectId = :projectId ORDER BY sceneNumber ASC")
    fun observeBreakdowns(projectId: String): Flow<List<SceneProductionBreakdownEntity>>

    @Query("SELECT * FROM phase15_scene_breakdowns WHERE projectId = :projectId ORDER BY sceneNumber ASC")
    suspend fun getBreakdownsDirect(projectId: String): List<SceneProductionBreakdownEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBreakdown(entity: SceneProductionBreakdownEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<SceneProductionBreakdownEntity>)

    @Query("DELETE FROM phase15_scene_breakdowns WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface SceneProductionJobMatrixDao {
    @Query("SELECT * FROM phase15_scene_job_matrix WHERE projectId = :projectId ORDER BY sceneNumber ASC, stepNumber ASC")
    fun observeMatrix(projectId: String): Flow<List<SceneProductionJobMatrixEntity>>

    @Query("SELECT * FROM phase15_scene_job_matrix WHERE projectId = :projectId ORDER BY sceneNumber ASC, stepNumber ASC")
    suspend fun getMatrixDirect(projectId: String): List<SceneProductionJobMatrixEntity>

    @Query("SELECT * FROM phase15_scene_job_matrix WHERE projectId = :projectId AND payloadHash = :payloadHash AND status = 'COMPLETED' LIMIT 1")
    suspend fun findCompletedByHash(projectId: String, payloadHash: String): SceneProductionJobMatrixEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJob(entity: SceneProductionJobMatrixEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<SceneProductionJobMatrixEntity>)

    @Query("DELETE FROM phase15_scene_job_matrix WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface AudioProductionCueDao {
    @Query("SELECT * FROM phase15_audio_cues WHERE projectId = :projectId ORDER BY sceneNumber ASC, startOffsetMs ASC")
    fun observeCues(projectId: String): Flow<List<AudioProductionCueEntity>>

    @Query("SELECT * FROM phase15_audio_cues WHERE projectId = :projectId ORDER BY sceneNumber ASC, startOffsetMs ASC")
    suspend fun getCuesDirect(projectId: String): List<AudioProductionCueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCue(entity: AudioProductionCueEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<AudioProductionCueEntity>)

    @Query("DELETE FROM phase15_audio_cues WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface MovieExportRecordDao {
    @Query("SELECT * FROM phase15_movie_exports WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeExports(projectId: String): Flow<List<MovieExportRecordEntity>>

    @Query("SELECT * FROM phase15_movie_exports WHERE projectId = :projectId ORDER BY createdAt DESC")
    suspend fun getExportsDirect(projectId: String): List<MovieExportRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExport(entity: MovieExportRecordEntity)

    @Query("DELETE FROM phase15_movie_exports WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}
