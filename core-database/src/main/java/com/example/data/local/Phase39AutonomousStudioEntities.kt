package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "phase39_studio_departments")
data class Phase39StudioDepartmentEntity(
    @PrimaryKey val roleId: String,
    val divisionCode: String,
    val divisionName: String,
    val roleTitle: String,
    val responsibilitySummary: String,
    val styleSpecialization: String,
    val linkedStudioRouteKey: String,
    val status: String,
    val tasksCompletedCount: Int,
    val qualityScorePercent: Int,
    val updatedAt: Long
)

@Entity(tableName = "phase39_movie_productions")
data class Phase39MovieProductionEntity(
    @PrimaryKey val productionId: String,
    val movieTitle: String,
    val movieIdea: String,
    val genre: String,
    val language: String,
    val targetDurationMinutes: Int,
    val visualStyle: String,
    val targetAudience: String,
    val characterReferencesSummary: String,
    val preferredQuality: String,
    val studioStyle: String,
    val operatingMode: String,
    val currentStageIndex: Int,
    val totalStagesCount: Int,
    val currentStageLabel: String,
    val storySynopsis: String,
    val screenplayOutline: String,
    val costumesAndLocationsPlan: String,
    val storyboardAndScenePlan: String,
    val dialogueAndVoicePlan: String,
    val musicAndVfxPlan: String,
    val editingTimelinePlan: String,
    val projectMemoryLog: String,
    val videoBackendStatus: String,
    val liveExternalVideoGenerated: Boolean,
    val realMp4Exported: Boolean,
    val linkedCeoTaskId: String?,
    val status: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "phase39_character_continuity")
data class Phase39CharacterContinuityEntity(
    @PrimaryKey val characterRecordId: String,
    val productionId: String,
    val characterName: String,
    val roleArchetype: String,
    val faceReferencesSummary: String,
    val facialFeatures: String,
    val hairstyle: String,
    val clothingSpec: String,
    val bodyProportions: String,
    val voiceIdentity: String,
    val personalityTraits: String,
    val ageAppearance: String,
    val characterRelationships: String,
    val referenceConditioningSupported: Boolean,
    val continuityErrorsCount: Int,
    val continuityReportNote: String,
    val correctionRequested: Boolean,
    val isIdentityLocked: Boolean,
    val updatedAt: Long
)

@Entity(tableName = "phase39_scene_qc_reviews")
data class Phase39SceneQcReviewEntity(
    @PrimaryKey val qcReviewId: String,
    val productionId: String,
    val sceneNumber: Int,
    val sceneTitle: String,
    val qcExecuted: Boolean,
    val characterConsistencyPassed: Boolean,
    val visualDefectsPassed: Boolean,
    val sceneContinuityPassed: Boolean,
    val audioQualityPassed: Boolean,
    val dialogueSyncPassed: Boolean,
    val lightingConsistencyPassed: Boolean,
    val renderingDefectsPassed: Boolean,
    val storyContinuityPassed: Boolean,
    val qcScorePercent: Int,
    val approvalStatus: String,
    val revisionProposal: String,
    val updatedAt: Long
)

@Entity(tableName = "phase39_video_pipeline_stages")
data class Phase39VideoPipelineStageEntity(
    @PrimaryKey val stageId: String,
    val orderIndex: Int,
    val componentName: String,
    val layerCategory: String,
    val operationalReadiness: String,
    val licenseAndComplianceNote: String,
    val gpuOrApiRequirement: String,
    val honestyStatusDetail: String,
    val updatedAt: Long
)

@Entity(tableName = "phase39_owner_authority_actions")
data class Phase39OwnerAuthorityActionEntity(
    @PrimaryKey val actionId: String,
    val productionId: String?,
    val gateCode: String,
    val gateDisplayName: String,
    val requestedByAgent: String,
    val actionTitle: String,
    val impactSummary: String,
    val estimatedCostLabel: String,
    val linkedCeoApprovalId: String?,
    val status: String,
    val executedAfterApproval: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)
