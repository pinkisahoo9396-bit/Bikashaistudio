package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface VisualStylePresetDao {
    @Query("SELECT * FROM phase13_visual_style_presets WHERE projectId = 'GLOBAL' OR projectId = :projectId ORDER BY isDefault DESC, name ASC")
    fun observePresetsForProject(projectId: String): Flow<List<VisualStylePresetEntity>>

    @Query("SELECT * FROM phase13_visual_style_presets WHERE projectId = 'GLOBAL' OR projectId = :projectId ORDER BY isDefault DESC, name ASC")
    suspend fun getPresetsForProject(projectId: String): List<VisualStylePresetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreset(preset: VisualStylePresetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(presets: List<VisualStylePresetEntity>)

    @Query("DELETE FROM phase13_visual_style_presets WHERE presetId = :presetId AND isDefault = 0")
    suspend fun deleteCustomPreset(presetId: String)
}

@Dao
interface VisualAssetVersionDao {
    @Query("SELECT * FROM phase13_asset_versions ORDER BY createdAt DESC")
    fun observeAllVersions(): Flow<List<VisualAssetVersionEntity>>

    @Query("SELECT * FROM phase13_asset_versions WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeVersionsForProject(projectId: String): Flow<List<VisualAssetVersionEntity>>

    @Query("SELECT * FROM phase13_asset_versions WHERE projectId = :projectId ORDER BY createdAt DESC")
    suspend fun getVersionsForProject(projectId: String): List<VisualAssetVersionEntity>

    @Query("SELECT * FROM phase13_asset_versions WHERE assetId = :assetId ORDER BY versionNumber DESC")
    suspend fun getVersionsForAsset(assetId: String): List<VisualAssetVersionEntity>

    @Query("SELECT * FROM phase13_asset_versions WHERE versionId = :versionId LIMIT 1")
    suspend fun getVersionById(versionId: String): VisualAssetVersionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVersion(version: VisualAssetVersionEntity)

    @Query("UPDATE phase13_asset_versions SET approvalStatus = :status WHERE versionId = :versionId")
    suspend fun updateApprovalStatus(versionId: String, status: String)
}

@Dao
interface VisualQualityControlDao {
    @Query("SELECT * FROM phase13_visual_qc_reports WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeQcForProject(projectId: String): Flow<List<VisualQualityControlEntity>>

    @Query("SELECT * FROM phase13_visual_qc_reports WHERE projectId = :projectId ORDER BY createdAt DESC")
    suspend fun getQcForProject(projectId: String): List<VisualQualityControlEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQc(qc: VisualQualityControlEntity)
}

@Dao
interface SupremeCharacterProfileDao {
    @Query("SELECT * FROM phase14_character_profiles WHERE projectId = :projectId ORDER BY characterName ASC")
    fun observeProfiles(projectId: String): Flow<List<SupremeCharacterProfileEntity>>

    @Query("SELECT * FROM phase14_character_profiles WHERE projectId = :projectId ORDER BY characterName ASC")
    suspend fun getProfiles(projectId: String): List<SupremeCharacterProfileEntity>

    @Query("SELECT * FROM phase14_character_profiles WHERE projectId = :projectId AND characterId = :characterId LIMIT 1")
    suspend fun getProfile(projectId: String, characterId: String): SupremeCharacterProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: SupremeCharacterProfileEntity)

    @Query("DELETE FROM phase14_character_profiles WHERE projectId = :projectId AND characterId = :characterId")
    suspend fun deleteProfile(projectId: String, characterId: String)
}

@Dao
interface CharacterReferenceAssetDao {
    @Query("SELECT * FROM phase14_character_references WHERE projectId = :projectId ORDER BY characterId ASC, angleType ASC, versionNumber DESC")
    fun observeReferencesForProject(projectId: String): Flow<List<CharacterReferenceAssetEntity>>

    @Query("SELECT * FROM phase14_character_references WHERE projectId = :projectId ORDER BY characterId ASC, angleType ASC, versionNumber DESC")
    suspend fun getReferencesForProject(projectId: String): List<CharacterReferenceAssetEntity>

    @Query("SELECT * FROM phase14_character_references WHERE projectId = :projectId AND characterId = :characterId ORDER BY angleType ASC, versionNumber DESC")
    suspend fun getReferencesForCharacter(projectId: String, characterId: String): List<CharacterReferenceAssetEntity>

    @Query("SELECT * FROM phase14_character_references WHERE referenceId = :referenceId LIMIT 1")
    suspend fun getReferenceById(referenceId: String): CharacterReferenceAssetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReference(ref: CharacterReferenceAssetEntity)

    @Query("DELETE FROM phase14_character_references WHERE referenceId = :referenceId")
    suspend fun deleteReference(referenceId: String)
}

@Dao
interface CharacterSceneMemoryDao {
    @Query("SELECT * FROM phase14_character_scene_memory WHERE projectId = :projectId ORDER BY sceneNumber ASC, characterId ASC")
    fun observeMemoriesForProject(projectId: String): Flow<List<CharacterSceneMemoryEntity>>

    @Query("SELECT * FROM phase14_character_scene_memory WHERE projectId = :projectId ORDER BY sceneNumber ASC, characterId ASC")
    suspend fun getMemoriesForProject(projectId: String): List<CharacterSceneMemoryEntity>

    @Query("SELECT * FROM phase14_character_scene_memory WHERE projectId = :projectId AND characterId = :characterId ORDER BY sceneNumber ASC")
    suspend fun getMemoriesForCharacter(projectId: String, characterId: String): List<CharacterSceneMemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMemory(memory: CharacterSceneMemoryEntity)
}

@Dao
interface CharacterCostumeTimelineDao {
    @Query("SELECT * FROM phase14_costume_timeline WHERE projectId = :projectId ORDER BY characterId ASC, sceneStart ASC")
    fun observeCostumesForProject(projectId: String): Flow<List<CharacterCostumeTimelineEntity>>

    @Query("SELECT * FROM phase14_costume_timeline WHERE projectId = :projectId ORDER BY characterId ASC, sceneStart ASC")
    suspend fun getCostumesForProject(projectId: String): List<CharacterCostumeTimelineEntity>

    @Query("SELECT * FROM phase14_costume_timeline WHERE projectId = :projectId AND characterId = :characterId ORDER BY sceneStart ASC")
    suspend fun getCostumesForCharacter(projectId: String, characterId: String): List<CharacterCostumeTimelineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCostume(costume: CharacterCostumeTimelineEntity)

    @Query("DELETE FROM phase14_costume_timeline WHERE costumeId = :costumeId")
    suspend fun deleteCostume(costumeId: String)
}

@Dao
interface CharacterVoiceDnaDao {
    @Query("SELECT * FROM phase14_character_voice_dna WHERE projectId = :projectId ORDER BY characterId ASC")
    fun observeVoicesForProject(projectId: String): Flow<List<CharacterVoiceDnaEntity>>

    @Query("SELECT * FROM phase14_character_voice_dna WHERE projectId = :projectId ORDER BY characterId ASC")
    suspend fun getVoicesForProject(projectId: String): List<CharacterVoiceDnaEntity>

    @Query("SELECT * FROM phase14_character_voice_dna WHERE projectId = :projectId AND characterId = :characterId LIMIT 1")
    suspend fun getVoiceForCharacter(projectId: String, characterId: String): CharacterVoiceDnaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVoice(voice: CharacterVoiceDnaEntity)
}

@Dao
interface CharacterSceneMappingDao {
    @Query("SELECT * FROM phase14_character_scene_mappings WHERE projectId = :projectId ORDER BY sceneNumber ASC, characterName ASC")
    fun observeMappingsForProject(projectId: String): Flow<List<CharacterSceneMappingEntity>>

    @Query("SELECT * FROM phase14_character_scene_mappings WHERE projectId = :projectId ORDER BY sceneNumber ASC, characterName ASC")
    suspend fun getMappingsForProject(projectId: String): List<CharacterSceneMappingEntity>

    @Query("SELECT * FROM phase14_character_scene_mappings WHERE projectId = :projectId AND sceneNumber = :sceneNumber ORDER BY characterName ASC")
    suspend fun getMappingsForScene(projectId: String, sceneNumber: Int): List<CharacterSceneMappingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMapping(mapping: CharacterSceneMappingEntity)
}

@Dao
interface CharacterVersionHistoryDao {
    @Query("SELECT * FROM phase14_character_versions WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeVersionsForProject(projectId: String): Flow<List<CharacterVersionHistoryEntity>>

    @Query("SELECT * FROM phase14_character_versions WHERE projectId = :projectId AND characterId = :characterId ORDER BY versionNumber DESC, createdAt DESC")
    suspend fun getVersionsForCharacter(projectId: String, characterId: String): List<CharacterVersionHistoryEntity>

    @Query("SELECT * FROM phase14_character_versions WHERE versionId = :versionId LIMIT 1")
    suspend fun getVersionById(versionId: String): CharacterVersionHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVersion(version: CharacterVersionHistoryEntity)
}
