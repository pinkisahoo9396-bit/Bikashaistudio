package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SceneRevisionHistoryDao {
    @Query("SELECT * FROM phase11_scene_revisions WHERE projectId = :projectId ORDER BY sceneNumber ASC, versionNumber DESC, createdAt DESC")
    fun observeForProject(projectId: String): Flow<List<SceneRevisionHistoryEntity>>

    @Query("SELECT * FROM phase11_scene_revisions WHERE projectId = :projectId ORDER BY sceneNumber ASC, versionNumber DESC, createdAt DESC")
    suspend fun getForProject(projectId: String): List<SceneRevisionHistoryEntity>

    @Query("SELECT * FROM phase11_scene_revisions WHERE projectId = :projectId AND sceneNumber = :sceneNumber ORDER BY versionNumber DESC")
    suspend fun getForScene(projectId: String, sceneNumber: Int): List<SceneRevisionHistoryEntity>

    @Query("SELECT * FROM phase11_scene_revisions WHERE revisionId = :revisionId LIMIT 1")
    suspend fun getById(revisionId: String): SceneRevisionHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRevision(revision: SceneRevisionHistoryEntity)

    @Query("DELETE FROM phase11_scene_revisions WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface CinematicPromptStudioDao {
    @Query("SELECT * FROM phase11_prompt_studio WHERE projectId = :projectId ORDER BY updatedAt DESC")
    fun observeForProject(projectId: String): Flow<List<CinematicPromptTemplateEntity>>

    @Query("SELECT * FROM phase11_prompt_studio WHERE projectId = :projectId ORDER BY updatedAt DESC")
    suspend fun getForProject(projectId: String): List<CinematicPromptTemplateEntity>

    @Query("SELECT * FROM phase11_prompt_studio WHERE promptId = :promptId LIMIT 1")
    suspend fun getById(promptId: String): CinematicPromptTemplateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrompt(prompt: CinematicPromptTemplateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(prompts: List<CinematicPromptTemplateEntity>)

    @Query("DELETE FROM phase11_prompt_studio WHERE promptId = :promptId")
    suspend fun deletePrompt(promptId: String)
}

@Dao
interface ContinuityResolutionDao {
    @Query("SELECT * FROM phase11_continuity_resolutions WHERE projectId = :projectId ORDER BY sceneNumber ASC, updatedAt DESC")
    fun observeForProject(projectId: String): Flow<List<ContinuityAlertResolutionEntity>>

    @Query("SELECT * FROM phase11_continuity_resolutions WHERE projectId = :projectId")
    suspend fun getForProject(projectId: String): List<ContinuityAlertResolutionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertResolution(resolution: ContinuityAlertResolutionEntity)

    @Query("DELETE FROM phase11_continuity_resolutions WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface CreativeDecisionDao {
    @Query("SELECT * FROM phase11_creative_decisions WHERE projectId = :projectId ORDER BY updatedAt DESC")
    fun observeForProject(projectId: String): Flow<List<CreativeSuggestionDecisionEntity>>

    @Query("SELECT * FROM phase11_creative_decisions WHERE projectId = :projectId")
    suspend fun getForProject(projectId: String): List<CreativeSuggestionDecisionEntity>

    @Query("SELECT * FROM phase11_creative_decisions WHERE projectId = :projectId AND decisionId = :decisionId LIMIT 1")
    suspend fun getById(projectId: String, decisionId: String): CreativeSuggestionDecisionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDecision(decision: CreativeSuggestionDecisionEntity)
}
