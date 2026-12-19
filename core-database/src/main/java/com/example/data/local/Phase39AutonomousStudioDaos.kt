package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface Phase39StudioDepartmentDao {
    @Query("SELECT * FROM phase39_studio_departments ORDER BY divisionCode ASC, roleId ASC")
    fun observeAll(): Flow<List<Phase39StudioDepartmentEntity>>

    @Query("SELECT * FROM phase39_studio_departments ORDER BY divisionCode ASC, roleId ASC")
    suspend fun getAll(): List<Phase39StudioDepartmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase39StudioDepartmentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase39StudioDepartmentEntity)
}

@Dao
interface Phase39MovieProductionDao {
    @Query("SELECT * FROM phase39_movie_productions ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Phase39MovieProductionEntity>>

    @Query("SELECT * FROM phase39_movie_productions WHERE productionId = :productionId LIMIT 1")
    suspend fun getById(productionId: String): Phase39MovieProductionEntity?

    @Query("SELECT * FROM phase39_movie_productions ORDER BY updatedAt DESC")
    suspend fun getAll(): List<Phase39MovieProductionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase39MovieProductionEntity)
}

@Dao
interface Phase39CharacterContinuityDao {
    @Query("SELECT * FROM phase39_character_continuity ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Phase39CharacterContinuityEntity>>

    @Query("SELECT * FROM phase39_character_continuity WHERE productionId = :productionId ORDER BY characterRecordId ASC")
    suspend fun getByProduction(productionId: String): List<Phase39CharacterContinuityEntity>

    @Query("SELECT * FROM phase39_character_continuity WHERE characterRecordId = :id LIMIT 1")
    suspend fun getById(id: String): Phase39CharacterContinuityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase39CharacterContinuityEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase39CharacterContinuityEntity)
}

@Dao
interface Phase39SceneQcReviewDao {
    @Query("SELECT * FROM phase39_scene_qc_reviews ORDER BY productionId DESC, sceneNumber ASC")
    fun observeAll(): Flow<List<Phase39SceneQcReviewEntity>>

    @Query("SELECT * FROM phase39_scene_qc_reviews WHERE productionId = :productionId ORDER BY sceneNumber ASC")
    suspend fun getByProduction(productionId: String): List<Phase39SceneQcReviewEntity>

    @Query("SELECT * FROM phase39_scene_qc_reviews WHERE qcReviewId = :id LIMIT 1")
    suspend fun getById(id: String): Phase39SceneQcReviewEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase39SceneQcReviewEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase39SceneQcReviewEntity)
}

@Dao
interface Phase39VideoPipelineStageDao {
    @Query("SELECT * FROM phase39_video_pipeline_stages ORDER BY orderIndex ASC")
    fun observeAll(): Flow<List<Phase39VideoPipelineStageEntity>>

    @Query("SELECT * FROM phase39_video_pipeline_stages ORDER BY orderIndex ASC")
    suspend fun getAll(): List<Phase39VideoPipelineStageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase39VideoPipelineStageEntity>)
}

@Dao
interface Phase39OwnerAuthorityActionDao {
    @Query("SELECT * FROM phase39_owner_authority_actions ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Phase39OwnerAuthorityActionEntity>>

    @Query("SELECT * FROM phase39_owner_authority_actions WHERE actionId = :id LIMIT 1")
    suspend fun getById(id: String): Phase39OwnerAuthorityActionEntity?

    @Query("SELECT * FROM phase39_owner_authority_actions ORDER BY createdAt DESC")
    suspend fun getAll(): List<Phase39OwnerAuthorityActionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase39OwnerAuthorityActionEntity)
}
