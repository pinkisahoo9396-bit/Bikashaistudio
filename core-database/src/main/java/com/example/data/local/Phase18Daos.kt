package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface VfxAssetDao {
    @Query("SELECT * FROM phase18_vfx_assets WHERE projectId = :projectId ORDER BY isFavorite DESC, createdAt DESC")
    fun observeForProject(projectId: String): Flow<List<VfxAssetEntity>>

    @Query("SELECT * FROM phase18_vfx_assets WHERE projectId = :projectId ORDER BY isFavorite DESC, createdAt DESC")
    suspend fun getForProject(projectId: String): List<VfxAssetEntity>

    @Query("SELECT * FROM phase18_vfx_assets WHERE assetId = :assetId LIMIT 1")
    suspend fun getById(assetId: String): VfxAssetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VfxAssetEntity)

    @Query("DELETE FROM phase18_vfx_assets WHERE assetId = :assetId")
    suspend fun deleteById(assetId: String)

    @Query("DELETE FROM phase18_vfx_assets WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface Cgi3dAssetDao {
    @Query("SELECT * FROM phase18_cgi_assets WHERE projectId = :projectId ORDER BY sceneNumber ASC, updatedAt DESC")
    suspend fun getForProject(projectId: String): List<Cgi3dAssetEntity>

    @Query("SELECT * FROM phase18_cgi_assets WHERE cgiId = :cgiId LIMIT 1")
    suspend fun getById(cgiId: String): Cgi3dAssetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: Cgi3dAssetEntity)

    @Query("DELETE FROM phase18_cgi_assets WHERE cgiId = :cgiId")
    suspend fun deleteById(cgiId: String)

    @Query("DELETE FROM phase18_cgi_assets WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface VfxCompositeLayerDao {
    @Query("SELECT * FROM phase18_vfx_layers WHERE projectId = :projectId AND sceneNumber = :sceneNumber ORDER BY zOrder ASC, updatedAt ASC")
    suspend fun getForScene(projectId: String, sceneNumber: Int): List<VfxCompositeLayerEntity>

    @Query("SELECT * FROM phase18_vfx_layers WHERE projectId = :projectId ORDER BY sceneNumber ASC, zOrder ASC")
    suspend fun getForProject(projectId: String): List<VfxCompositeLayerEntity>

    @Query("SELECT * FROM phase18_vfx_layers WHERE layerId = :layerId LIMIT 1")
    suspend fun getById(layerId: String): VfxCompositeLayerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VfxCompositeLayerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<VfxCompositeLayerEntity>)

    @Query("DELETE FROM phase18_vfx_layers WHERE layerId = :layerId")
    suspend fun deleteById(layerId: String)

    @Query("DELETE FROM phase18_vfx_layers WHERE projectId = :projectId AND sceneNumber = :sceneNumber")
    suspend fun deleteForScene(projectId: String, sceneNumber: Int)
}

@Dao
interface VfxTimelineItemDao {
    @Query("SELECT * FROM phase18_vfx_timeline_items WHERE projectId = :projectId ORDER BY sceneNumber ASC, layerIndex ASC, startTimeMs ASC")
    suspend fun getForProject(projectId: String): List<VfxTimelineItemEntity>

    @Query("SELECT * FROM phase18_vfx_timeline_items WHERE projectId = :projectId AND sceneNumber = :sceneNumber ORDER BY layerIndex ASC, startTimeMs ASC")
    suspend fun getForScene(projectId: String, sceneNumber: Int): List<VfxTimelineItemEntity>

    @Query("SELECT * FROM phase18_vfx_timeline_items WHERE itemId = :itemId LIMIT 1")
    suspend fun getById(itemId: String): VfxTimelineItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VfxTimelineItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<VfxTimelineItemEntity>)

    @Query("DELETE FROM phase18_vfx_timeline_items WHERE itemId = :itemId")
    suspend fun deleteById(itemId: String)

    @Query("DELETE FROM phase18_vfx_timeline_items WHERE projectId = :projectId AND sceneNumber = :sceneNumber")
    suspend fun deleteForScene(projectId: String, sceneNumber: Int)
}

@Dao
interface VfxTimelineVersionDao {
    @Query("SELECT * FROM phase18_vfx_versions WHERE projectId = :projectId AND sceneNumber = :sceneNumber ORDER BY versionNumber DESC")
    suspend fun getForScene(projectId: String, sceneNumber: Int): List<VfxTimelineVersionEntity>

    @Query("SELECT * FROM phase18_vfx_versions WHERE projectId = :projectId ORDER BY createdAt DESC")
    suspend fun getForProject(projectId: String): List<VfxTimelineVersionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VfxTimelineVersionEntity)

    @Query("DELETE FROM phase18_vfx_versions WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface SceneVfxRecommendationDao {
    @Query("SELECT * FROM phase18_scene_vfx_recommendations WHERE projectId = :projectId AND sceneNumber = :sceneNumber ORDER BY createdAt DESC")
    suspend fun getForScene(projectId: String, sceneNumber: Int): List<SceneVfxRecommendationEntity>

    @Query("SELECT * FROM phase18_scene_vfx_recommendations WHERE projectId = :projectId ORDER BY sceneNumber ASC, createdAt DESC")
    suspend fun getForProject(projectId: String): List<SceneVfxRecommendationEntity>

    @Query("SELECT * FROM phase18_scene_vfx_recommendations WHERE recId = :recId LIMIT 1")
    suspend fun getById(recId: String): SceneVfxRecommendationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SceneVfxRecommendationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<SceneVfxRecommendationEntity>)

    @Query("DELETE FROM phase18_scene_vfx_recommendations WHERE projectId = :projectId AND sceneNumber = :sceneNumber")
    suspend fun deleteForScene(projectId: String, sceneNumber: Int)
}

@Dao
interface VfxRenderJobDao {
    @Query("SELECT * FROM phase18_vfx_render_jobs WHERE projectId = :projectId ORDER BY createdAt DESC")
    suspend fun getForProject(projectId: String): List<VfxRenderJobEntity>

    @Query("SELECT * FROM phase18_vfx_render_jobs WHERE jobId = :jobId LIMIT 1")
    suspend fun getById(jobId: String): VfxRenderJobEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VfxRenderJobEntity)

    @Query("DELETE FROM phase18_vfx_render_jobs WHERE jobId = :jobId")
    suspend fun deleteById(jobId: String)
}

@Dao
interface VfxQcReportDao {
    @Query("SELECT * FROM phase18_vfx_qc_reports WHERE projectId = :projectId ORDER BY createdAt DESC")
    suspend fun getForProject(projectId: String): List<VfxQcReportEntity>

    @Query("SELECT * FROM phase18_vfx_qc_reports WHERE projectId = :projectId AND sceneNumber = :sceneNumber ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestForScene(projectId: String, sceneNumber: Int): VfxQcReportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VfxQcReportEntity)
}

@Dao
interface VfxProviderStatusDao {
    @Query("SELECT * FROM phase18_vfx_providers ORDER BY providerId ASC")
    suspend fun getAll(): List<VfxProviderStatusEntity>

    @Query("SELECT * FROM phase18_vfx_providers WHERE providerId = :providerId LIMIT 1")
    suspend fun getById(providerId: String): VfxProviderStatusEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VfxProviderStatusEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<VfxProviderStatusEntity>)
}
