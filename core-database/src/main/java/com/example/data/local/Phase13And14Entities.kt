package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

// ═══════════════════════════════════════════════════════════════════════════════
// PHASE 13 ENTITIES: 4K Visual Production Studio, Style Presets, Versioning & QC
// ═══════════════════════════════════════════════════════════════════════════════

@Entity(tableName = "phase13_visual_style_presets")
data class VisualStylePresetEntity(
    @PrimaryKey val presetId: String,
    val projectId: String, // "GLOBAL" for built-in reusable presets or specific projectId
    val name: String,
    val category: String,
    val description: String,
    val lightingDirective: String,
    val colorPaletteDirective: String,
    val cameraLookDirective: String,
    val negativeDirectives: String,
    val isCustom: Boolean = false,
    val isDefault: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase13_asset_versions")
data class VisualAssetVersionEntity(
    @PrimaryKey val versionId: String,
    val assetId: String,
    val projectId: String,
    val sceneNumber: Int?,
    val versionNumber: Int,
    val parentVersionId: String?,
    val mediaType: String, // IMAGE or VIDEO
    val fileUri: String,
    val thumbnailUri: String?,
    val originalAssetUri: String,
    val providerId: String,
    val promptUsed: String,
    val nativeWidth: Int,
    val nativeHeight: Int,
    val outputWidth: Int,
    val outputHeight: Int,
    val nativeResolutionLabel: String,
    val outputResolutionLabel: String,
    val isNativeResolution: Boolean,
    val isUpscaled: Boolean,
    val upscaleMethod: String?,
    val enhancementOperationsJson: String,
    val approvalStatus: String, // PENDING, APPROVED, REJECTED, RESTORED
    val regenerationNotes: String,
    val isOriginalPreserved: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase13_visual_qc_reports")
data class VisualQualityControlEntity(
    @PrimaryKey val qcId: String,
    val projectId: String,
    val assetId: String,
    val sceneNumber: Int?,
    val overallStatus: String, // READY, WARNING, BLOCKED
    val actualWidth: Int,
    val actualHeight: Int,
    val aspectRatioActual: String,
    val durationMs: Long,
    val fileExists: Boolean,
    val isPlayableOrDecodable: Boolean,
    val checksJson: String,
    val realismSuggestionsJson: String,
    val createdAt: Long = System.currentTimeMillis()
)

// ═══════════════════════════════════════════════════════════════════════════════
// PHASE 14 ENTITIES: Supreme Character DNA & Multi-Scene Consistency System
// ═══════════════════════════════════════════════════════════════════════════════

@Entity(
    tableName = "phase14_character_profiles",
    primaryKeys = ["projectId", "characterId"]
)
data class SupremeCharacterProfileEntity(
    val projectId: String,
    val characterId: String,
    val characterName: String,
    val role: String,
    val biography: String,
    val ageAppearance: String,
    val faceDescription: String,
    val hairStyle: String,
    val hairColor: String,
    val eyeDescription: String,
    val skinAppearance: String,
    val bodyProportions: String,
    val clothing: String,
    val accessories: String,
    val distinctiveFeatures: String,
    val personality: String,
    val emotionalCharacteristics: String,
    val voiceDescription: String,
    val dialogueStyle: String,
    val relationshipsSummary: String,
    val isFaceLocked: Boolean = false,
    val isHairLocked: Boolean = false,
    val isClothingLocked: Boolean = false,
    val isAccessoriesLocked: Boolean = false,
    val isBodyLocked: Boolean = false,
    val isDistinctiveLocked: Boolean = false,
    val isVoiceLocked: Boolean = false,
    val profileVersion: Int = 1,
    val approvalStatus: String = "DRAFT", // DRAFT, APPROVED
    val updatedAt: Long = System.currentTimeMillis()
) {
    val isAnyLocked: Boolean
        get() = isFaceLocked || isHairLocked || isClothingLocked ||
            isAccessoriesLocked || isBodyLocked || isDistinctiveLocked || isVoiceLocked
}

@Entity(tableName = "phase14_character_references")
data class CharacterReferenceAssetEntity(
    @PrimaryKey val referenceId: String,
    val projectId: String,
    val characterId: String,
    val angleType: String, // FRONT_FACE, LEFT_PROFILE, RIGHT_PROFILE, THREE_QUARTER, FULL_BODY, SIDE_BODY, EXPRESSION, COSTUME, ACTION_POSE
    val label: String,
    val imageUri: String,
    val versionNumber: Int = 1,
    val isApproved: Boolean = false,
    val isLocked: Boolean = false,
    val providerNotes: String = "Supports reference-capable image/video endpoints only.",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase14_character_scene_memory")
data class CharacterSceneMemoryEntity(
    @PrimaryKey val memoryId: String,
    val projectId: String,
    val characterId: String,
    val sceneNumber: Int,
    val location: String,
    val clothing: String,
    val physicalCondition: String,
    val emotionalState: String,
    val facialExpression: String,
    val bodyPosture: String,
    val props: String,
    val injuries: String,
    val dialogueContext: String,
    val previousSceneEvents: String,
    val currentSceneObjective: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase14_costume_timeline")
data class CharacterCostumeTimelineEntity(
    @PrimaryKey val costumeId: String,
    val projectId: String,
    val characterId: String,
    val costumeName: String,
    val costumeDescription: String,
    val sceneStart: Int,
    val sceneEnd: Int,
    val isPlannedChange: Boolean = true,
    val changeJustification: String = "",
    val isApproved: Boolean = false,
    val versionNumber: Int = 1,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "phase14_character_voice_dna",
    primaryKeys = ["projectId", "characterId"]
)
data class CharacterVoiceDnaEntity(
    val projectId: String,
    val characterId: String,
    val voiceId: String,
    val voiceDescription: String,
    val language: String,
    val accent: String,
    val pitch: Float = 1.0f,
    val speakingSpeed: Float = 1.0f,
    val emotionalDelivery: String,
    val approvedVoiceRefUri: String? = null,
    val authorizedProviderId: String = "android-tts-local",
    val voiceCloningConsentGranted: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase14_character_scene_mappings")
data class CharacterSceneMappingEntity(
    @PrimaryKey val mappingId: String,
    val projectId: String,
    val sceneNumber: Int,
    val characterId: String,
    val characterName: String,
    val requiredReferenceIdsJson: String,
    val costumeId: String?,
    val emotionalState: String,
    val location: String,
    val props: String,
    val dialogueSummary: String,
    val voiceId: String?,
    val continuityRequirements: String,
    val hasMissingReferences: Boolean = false,
    val userApprovedWithoutRefs: Boolean = false,
    val generatedPrompt: String = "",
    val targetProviderId: String = "gemini-image-services",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase14_character_versions")
data class CharacterVersionHistoryEntity(
    @PrimaryKey val versionId: String,
    val projectId: String,
    val characterId: String,
    val versionNumber: Int,
    val changeType: String, // PROFILE, REFERENCE, COSTUME, VOICE, APPROVAL, RESTORE, SCENE_USAGE
    val snapshotJson: String,
    val notes: String,
    val approvalStatus: String,
    val createdByAction: String,
    val createdAt: Long = System.currentTimeMillis()
)
