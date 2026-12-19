package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Room DAO providing reactive observation and full CRUD persistence for Engine 07
 * World Building records isolated by [projectId].
 */
@Dao
interface WorldBuildingDao {

    @Query("SELECT * FROM project_world_building ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<WorldBuildingEntity>>

    @Query("SELECT * FROM project_world_building WHERE projectId = :projectId LIMIT 1")
    fun observeByProjectId(projectId: String): Flow<WorldBuildingEntity?>

    @Query("SELECT * FROM project_world_building WHERE projectId = :projectId LIMIT 1")
    suspend fun getByProjectId(projectId: String): WorldBuildingEntity?

    @Query("SELECT * FROM project_world_building ORDER BY updatedAt DESC")
    suspend fun getAll(): List<WorldBuildingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WorldBuildingEntity)

    @Update
    suspend fun update(entity: WorldBuildingEntity): Int

    @Query("DELETE FROM project_world_building WHERE projectId = :projectId")
    suspend fun deleteByProjectId(projectId: String): Int

    @Delete
    suspend fun delete(entity: WorldBuildingEntity): Int
}
