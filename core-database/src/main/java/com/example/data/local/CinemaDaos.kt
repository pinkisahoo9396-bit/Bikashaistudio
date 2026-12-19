package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface EngineProjectDao {

    @Query("SELECT * FROM engine_project_states WHERE projectId = :projectId ORDER BY engineNumber ASC")
    fun observeAllEngineStates(projectId: String): Flow<List<EngineProjectStateEntity>>

    @Query("SELECT * FROM engine_project_states WHERE projectId = :projectId AND engineNumber = :engineNumber LIMIT 1")
    fun observeEngineState(projectId: String, engineNumber: Int): Flow<EngineProjectStateEntity?>

    @Query("SELECT * FROM engine_project_states WHERE projectId = :projectId AND engineNumber = :engineNumber LIMIT 1")
    suspend fun getEngineStateDirect(projectId: String, engineNumber: Int): EngineProjectStateEntity?

    @Query("SELECT * FROM engine_project_states WHERE projectId = :projectId")
    suspend fun getAllEngineStatesDirect(projectId: String): List<EngineProjectStateEntity>

    @Query("SELECT * FROM engine_project_states WHERE isSyncedToFirestore = 0")
    suspend fun getUnsyncedEngineStates(): List<EngineProjectStateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(state: EngineProjectStateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(states: List<EngineProjectStateEntity>)

    @Query("UPDATE engine_project_states SET isSyncedToFirestore = 1, lastUpdatedTimestamp = :timestamp WHERE projectId = :projectId AND engineNumber = :engineNumber")
    suspend fun markAsSynced(projectId: String, engineNumber: Int, timestamp: Long)

    @Query("DELETE FROM engine_project_states WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface MovieProjectDao {

    @Query("SELECT * FROM movie_projects ORDER BY lastUpdatedTimestamp DESC")
    fun observeAllProjects(): Flow<List<MovieProjectEntity>>

    @Query("SELECT * FROM movie_projects WHERE projectId = :projectId LIMIT 1")
    fun observeProject(projectId: String): Flow<MovieProjectEntity?>

    @Query("SELECT * FROM movie_projects WHERE projectId = :projectId LIMIT 1")
    suspend fun getProjectById(projectId: String): MovieProjectEntity?

    @Query("SELECT * FROM movie_projects WHERE isSyncedToFirestore = 0")
    suspend fun getUnsyncedProjects(): List<MovieProjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(project: MovieProjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(projects: List<MovieProjectEntity>)

    @Query("UPDATE movie_projects SET isSyncedToFirestore = 1 WHERE projectId = :projectId")
    suspend fun markAsSynced(projectId: String)

    @Query("DELETE FROM movie_projects WHERE projectId = :projectId")
    suspend fun deleteProject(projectId: String)
}
