package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Room DAO for persisting and reactively observing per-project movie production data,
 * including screenplay script content, sensor motion configuration, and color grade presets.
 */
@Dao
interface MovieProductionDataDao {

    @Query("SELECT * FROM movie_production_data ORDER BY updatedAt DESC")
    fun observeAllProductionData(): Flow<List<MovieProductionDataEntity>>

    @Query("SELECT * FROM movie_production_data WHERE projectId = :projectId LIMIT 1")
    fun observeByProjectId(projectId: String): Flow<MovieProductionDataEntity?>

    @Query("SELECT * FROM movie_production_data WHERE projectId = :projectId LIMIT 1")
    suspend fun getByProjectId(projectId: String): MovieProductionDataEntity?

    @Query("SELECT * FROM movie_production_data ORDER BY updatedAt DESC")
    suspend fun getAllProductionData(): List<MovieProductionDataEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(data: MovieProductionDataEntity)

    @Update
    suspend fun update(data: MovieProductionDataEntity)

    @Query(
        """
        UPDATE movie_production_data
        SET scriptTitle = :scriptTitle,
            scriptContent = :scriptContent,
            scriptWordCount = :scriptWordCount,
            updatedAt = :updatedAt
        WHERE projectId = :projectId
        """
    )
    suspend fun updateScriptContent(
        projectId: String,
        scriptTitle: String,
        scriptContent: String,
        scriptWordCount: Int,
        updatedAt: Long = System.currentTimeMillis()
    ): Int

    @Query(
        """
        UPDATE movie_production_data
        SET scriptBreakdownJson = :scriptBreakdownJson,
            updatedAt = :updatedAt
        WHERE projectId = :projectId
        """
    )
    suspend fun updateScriptBreakdown(
        projectId: String,
        scriptBreakdownJson: String,
        updatedAt: Long = System.currentTimeMillis()
    ): Int

    @Query(
        """
        UPDATE movie_production_data
        SET sensorMotionConfigJson = :sensorMotionConfigJson,
            sensorMotionDirective = :sensorMotionDirective,
            sensorMotionMode = :sensorMotionMode,
            updatedAt = :updatedAt
        WHERE projectId = :projectId
        """
    )
    suspend fun updateSensorMotionConfig(
        projectId: String,
        sensorMotionConfigJson: String,
        sensorMotionDirective: String,
        sensorMotionMode: String,
        updatedAt: Long = System.currentTimeMillis()
    ): Int

    @Query(
        """
        UPDATE movie_production_data
        SET activeColorGradePresetName = :activeColorGradePresetName,
            activeColorGradeGenre = :activeColorGradeGenre,
            activeColorGradeJson = :activeColorGradeJson,
            savedColorGradePresetsJson = :savedColorGradePresetsJson,
            updatedAt = :updatedAt
        WHERE projectId = :projectId
        """
    )
    suspend fun updateColorGradePresets(
        projectId: String,
        activeColorGradePresetName: String,
        activeColorGradeGenre: String,
        activeColorGradeJson: String,
        savedColorGradePresetsJson: String,
        updatedAt: Long = System.currentTimeMillis()
    ): Int

    @Query("DELETE FROM movie_production_data WHERE projectId = :projectId")
    suspend fun deleteByProjectId(projectId: String)

    @Delete
    suspend fun delete(data: MovieProductionDataEntity)
}
