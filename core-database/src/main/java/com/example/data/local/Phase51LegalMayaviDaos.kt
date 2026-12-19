package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface Phase51LegalKnowledgeDao {
    @Query("SELECT * FROM phase51_legal_knowledge ORDER BY domainCategory ASC")
    fun observeAll(): Flow<List<Phase51LegalKnowledgeEntity>>

    @Query("SELECT * FROM phase51_legal_knowledge ORDER BY domainCategory ASC")
    suspend fun getAll(): List<Phase51LegalKnowledgeEntity>

    @Query("SELECT * FROM phase51_legal_knowledge WHERE topicCode = :topicCode LIMIT 1")
    suspend fun getByTopicCode(topicCode: String): Phase51LegalKnowledgeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase51LegalKnowledgeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase51LegalKnowledgeEntity)
}

@Dao
interface Phase51CharacterDnaDao {
    @Query("SELECT * FROM phase51_character_dna WHERE revokedOrDeleted = 0 ORDER BY updatedAt DESC")
    fun observeActive(): Flow<List<Phase51CharacterDnaEntity>>

    @Query("SELECT * FROM phase51_character_dna ORDER BY updatedAt DESC")
    suspend fun getAll(): List<Phase51CharacterDnaEntity>

    @Query("SELECT * FROM phase51_character_dna WHERE characterId = :characterId LIMIT 1")
    suspend fun getById(characterId: String): Phase51CharacterDnaEntity?

    @Query("SELECT * FROM phase51_character_dna WHERE characterCode = :code LIMIT 1")
    suspend fun getByCode(code: String): Phase51CharacterDnaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase51CharacterDnaEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase51CharacterDnaEntity)
}

@Dao
interface Phase51FullBodyCaptureDao {
    @Query("SELECT * FROM phase51_full_body_captures ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Phase51FullBodyCaptureEntity>>

    @Query("SELECT * FROM phase51_full_body_captures ORDER BY createdAt DESC")
    suspend fun getAll(): List<Phase51FullBodyCaptureEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase51FullBodyCaptureEntity)
}

@Dao
interface Phase51TransformationProjectDao {
    @Query("SELECT * FROM phase51_transformation_projects ORDER BY is30SecondPilotTest DESC, updatedAt DESC")
    fun observeAll(): Flow<List<Phase51TransformationProjectEntity>>

    @Query("SELECT * FROM phase51_transformation_projects ORDER BY is30SecondPilotTest DESC, updatedAt DESC")
    suspend fun getAll(): List<Phase51TransformationProjectEntity>

    @Query("SELECT * FROM phase51_transformation_projects WHERE projectCode = :code LIMIT 1")
    suspend fun getByCode(code: String): Phase51TransformationProjectEntity?

    @Query("SELECT * FROM phase51_transformation_projects WHERE projectId = :id LIMIT 1")
    suspend fun getById(id: String): Phase51TransformationProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase51TransformationProjectEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase51TransformationProjectEntity)
}

@Dao
interface Phase51SceneTransformDao {
    @Query("SELECT * FROM phase51_scene_transforms ORDER BY sceneNumber ASC")
    fun observeAll(): Flow<List<Phase51SceneTransformEntity>>

    @Query("SELECT * FROM phase51_scene_transforms WHERE projectId = :projectId ORDER BY sceneNumber ASC")
    suspend fun getByProject(projectId: String): List<Phase51SceneTransformEntity>

    @Query("SELECT * FROM phase51_scene_transforms WHERE sceneTransformId = :id LIMIT 1")
    suspend fun getById(id: String): Phase51SceneTransformEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase51SceneTransformEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase51SceneTransformEntity)
}

@Dao
interface Phase51CostumeEnvironmentPresetDao {
    @Query("SELECT * FROM phase51_costume_env_presets ORDER BY presetType ASC, displayName ASC")
    fun observeAll(): Flow<List<Phase51CostumeEnvironmentPresetEntity>>

    @Query("SELECT * FROM phase51_costume_env_presets ORDER BY presetType ASC, displayName ASC")
    suspend fun getAll(): List<Phase51CostumeEnvironmentPresetEntity>

    @Query("SELECT * FROM phase51_costume_env_presets WHERE presetCode = :code LIMIT 1")
    suspend fun getByCode(code: String): Phase51CostumeEnvironmentPresetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase51CostumeEnvironmentPresetEntity>)
}

@Dao
interface Phase51StorySoundTransformDao {
    @Query("SELECT * FROM phase51_story_sound_transforms ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Phase51StorySoundTransformEntity>>

    @Query("SELECT * FROM phase51_story_sound_transforms WHERE projectId = :projectId ORDER BY updatedAt DESC")
    suspend fun getByProject(projectId: String): List<Phase51StorySoundTransformEntity>

    @Query("SELECT * FROM phase51_story_sound_transforms WHERE soundTransformId = :id LIMIT 1")
    suspend fun getById(id: String): Phase51StorySoundTransformEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase51StorySoundTransformEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase51StorySoundTransformEntity)
}

@Dao
interface Phase51GooglePartnershipDao {
    @Query("SELECT * FROM phase51_google_partnerships ORDER BY includesProposed10PercentShare DESC, programTitle ASC")
    fun observeAll(): Flow<List<Phase51GooglePartnershipEntity>>

    @Query("SELECT * FROM phase51_google_partnerships ORDER BY programTitle ASC")
    suspend fun getAll(): List<Phase51GooglePartnershipEntity>

    @Query("SELECT * FROM phase51_google_partnerships WHERE programCode = :code LIMIT 1")
    suspend fun getByCode(code: String): Phase51GooglePartnershipEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase51GooglePartnershipEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase51GooglePartnershipEntity)
}

@Dao
interface Phase51PlayComplianceDao {
    @Query("SELECT * FROM phase51_play_compliance ORDER BY policyCode ASC")
    fun observeAll(): Flow<List<Phase51PlayComplianceEntity>>

    @Query("SELECT * FROM phase51_play_compliance ORDER BY policyCode ASC")
    suspend fun getAll(): List<Phase51PlayComplianceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase51PlayComplianceEntity>)
}

@Dao
interface Phase51AiModelProviderDao {
    @Query("SELECT * FROM phase51_ai_model_providers ORDER BY pipelineCode ASC")
    fun observeAll(): Flow<List<Phase51AiModelProviderEntity>>

    @Query("SELECT * FROM phase51_ai_model_providers ORDER BY pipelineCode ASC")
    suspend fun getAll(): List<Phase51AiModelProviderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<Phase51AiModelProviderEntity>)
}

@Dao
interface Phase51ApprovalGateDao {
    @Query("SELECT * FROM phase51_approval_gates ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Phase51ApprovalGateEntity>>

    @Query("SELECT * FROM phase51_approval_gates ORDER BY createdAt DESC")
    suspend fun getAll(): List<Phase51ApprovalGateEntity>

    @Query("SELECT * FROM phase51_approval_gates WHERE gateId = :gateId LIMIT 1")
    suspend fun getById(gateId: String): Phase51ApprovalGateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: Phase51ApprovalGateEntity)
}

@Dao
interface Phase51LegalMayaviControlDao {
    @Query("SELECT * FROM phase51_legal_mayavi_control WHERE configId = 'legal_mayavi_51_primary' LIMIT 1")
    fun observePrimary(): Flow<Phase51LegalMayaviControlEntity?>

    @Query("SELECT * FROM phase51_legal_mayavi_control WHERE configId = 'legal_mayavi_51_primary' LIMIT 1")
    suspend fun getPrimary(): Phase51LegalMayaviControlEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(control: Phase51LegalMayaviControlEntity)
}

@Dao
interface Phase51AuditLogDao {
    @Query("SELECT * FROM phase51_audit_logs ORDER BY createdAt DESC LIMIT 120")
    fun observeRecent(): Flow<List<Phase51AuditLogEntity>>

    @Query("SELECT * FROM phase51_audit_logs ORDER BY createdAt DESC")
    suspend fun getAll(): List<Phase51AuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: Phase51AuditLogEntity)
}
