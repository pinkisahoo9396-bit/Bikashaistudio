package com.example.character14

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.ai.providers.GenerationProviderRegistry
import com.example.data.local.*
import com.example.director.IntelligentProviderRouter
import com.example.director.VerifiedProviderStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.abs

/**
 * SupremeCharacterConsistencyEngine (Phase 14)
 *
 * Implements all 12 core Character DNA, Multi-Angle Reference Vault, Field Locks,
 * Scene Memory, Automated Consistency Verification, Costume Timeline, Emotion Memory,
 * Voice DNA Consent/Provider Validation, Scene Mapping Gate, Provider-Aware Prompt Pack,
 * Character Version Control, and Live Consistency Dashboard.
 */
class SupremeCharacterConsistencyEngine(
    private val context: Context,
    private val database: CinemaAppDatabase,
    private val providerRegistry: GenerationProviderRegistry,
    private val providerRouter: IntelligentProviderRouter
) {
    private val profileDao = database.supremeCharacterProfileDao()
    private val legacyCharacterDao = database.characterDnaDao()
    private val referenceDao = database.characterReferenceAssetDao()
    private val memoryDao = database.characterSceneMemoryDao()
    private val costumeDao = database.characterCostumeTimelineDao()
    private val voiceDao = database.characterVoiceDnaDao()
    private val mappingDao = database.characterSceneMappingDao()
    private val versionDao = database.characterVersionHistoryDao()
    private val screenplayDao = database.screenplayDao()

    /**
     * Hydrate Phase 14 SupremeCharacterProfileEntity rows from any existing Phase 2 CharacterDnaEntity
     * records so user data from Phases 1-12 is automatically preserved.
     */
    suspend fun syncFromLegacyCharacterDna(projectId: String): List<SupremeCharacterProfileEntity> = withContext(Dispatchers.IO) {
        val legacyList = legacyCharacterDao.getCharactersDirect(projectId)
        val existingMap = profileDao.getProfiles(projectId).associateBy { it.characterId }.toMutableMap()

        for (legacy in legacyList) {
            if (!existingMap.containsKey(legacy.characterId)) {
                val created = SupremeCharacterProfileEntity(
                    projectId = projectId,
                    characterId = legacy.characterId,
                    characterName = legacy.name,
                    role = "Principal Cast",
                    biography = legacy.personality,
                    ageAppearance = legacy.ageDescription,
                    faceDescription = legacy.facialAppearance,
                    hairStyle = legacy.hairstyle,
                    hairColor = "Natural dark brown/black",
                    eyeDescription = "Expressive cinematic eyes",
                    skinAppearance = "Natural skin texture with realistic pores",
                    bodyProportions = legacy.bodyAppearance,
                    clothing = legacy.clothing,
                    accessories = "",
                    distinctiveFeatures = "",
                    personality = legacy.personality,
                    emotionalCharacteristics = "Determined, emotionally nuanced",
                    voiceDescription = legacy.voiceDescription,
                    dialogueStyle = "Naturalistic cinematic delivery",
                    relationshipsSummary = "",
                    approvalStatus = "DRAFT"
                )
                profileDao.upsertProfile(created)
                existingMap[legacy.characterId] = created

                val legacyRefUri = legacy.referenceImageUri
                if (!legacyRefUri.isNullOrBlank()) {
                    referenceDao.upsertReference(
                        CharacterReferenceAssetEntity(
                            referenceId = "ref-legacy-${legacy.characterId}",
                            projectId = projectId,
                            characterId = legacy.characterId,
                            angleType = ReferenceAngleType.FRONT_FACE.id,
                            label = "Imported Character DNA Reference",
                            imageUri = legacyRefUri,
                            versionNumber = 1,
                            isApproved = false,
                            isLocked = false
                        )
                    )
                }
            }
        }
        profileDao.getProfiles(projectId)
    }

    /**
     * Module 1 & Module 3: Create or update character profile with strict field-level Lock protection.
     */
    suspend fun saveOrUpdateProfile(
        profile: SupremeCharacterProfileEntity,
        actionLabel: String = "Updated Character DNA",
        explicitUnlockOverride: Boolean = false
    ): Result<SupremeCharacterProfileEntity> = withContext(Dispatchers.IO) {
        if (profile.characterName.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Character name cannot be blank."))
        }

        val existing = profileDao.getProfile(profile.projectId, profile.characterId)
        if (existing != null && !explicitUnlockOverride) {
            val violations = mutableListOf<String>()
            if (existing.isFaceLocked && (existing.faceDescription != profile.faceDescription || existing.eyeDescription != profile.eyeDescription || existing.skinAppearance != profile.skinAppearance)) {
                violations += "Face/Eyes/Skin"
            }
            if (existing.isHairLocked && (existing.hairStyle != profile.hairStyle || existing.hairColor != profile.hairColor)) {
                violations += "Hair"
            }
            if (existing.isClothingLocked && existing.clothing != profile.clothing) {
                violations += "Clothing"
            }
            if (existing.isAccessoriesLocked && existing.accessories != profile.accessories) {
                violations += "Accessories"
            }
            if (existing.isBodyLocked && (existing.bodyProportions != profile.bodyProportions || existing.ageAppearance != profile.ageAppearance)) {
                violations += "Body/Age"
            }
            if (existing.isDistinctiveLocked && existing.distinctiveFeatures != profile.distinctiveFeatures) {
                violations += "Distinctive Features"
            }
            if (existing.isVoiceLocked && (existing.voiceDescription != profile.voiceDescription || existing.dialogueStyle != profile.dialogueStyle)) {
                violations += "Voice/Dialogue"
            }
            if (violations.isNotEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException("Locked attributes cannot be modified without unlocking first: ${violations.joinToString(", ")}.")
                )
            }
        }

        val nextVersion = if (existing != null) existing.profileVersion + 1 else profile.profileVersion.coerceAtLeast(1)
        val saved = profile.copy(
            profileVersion = nextVersion,
            updatedAt = System.currentTimeMillis()
        )
        profileDao.upsertProfile(saved)

        // Bi-directional sync back to Phase 2 CharacterDnaEntity
        val primaryRef = referenceDao.getReferencesForCharacter(saved.projectId, saved.characterId)
            .firstOrNull { it.isApproved }?.imageUri
            ?: referenceDao.getReferencesForCharacter(saved.projectId, saved.characterId).firstOrNull()?.imageUri
        legacyCharacterDao.insertCharacter(
            CharacterDnaEntity(
                projectId = saved.projectId,
                characterId = saved.characterId,
                name = saved.characterName,
                ageDescription = saved.ageAppearance,
                facialAppearance = "${saved.faceDescription}; Eyes: ${saved.eyeDescription}; Skin: ${saved.skinAppearance}",
                hairstyle = "${saved.hairStyle} (${saved.hairColor})",
                clothing = saved.clothing,
                bodyAppearance = saved.bodyProportions,
                personality = saved.personality,
                voiceDescription = saved.voiceDescription,
                referenceImageUri = primaryRef,
                consistencyDisclaimer = "AI models apply Character DNA traits and supported references; 100% pixel identity lock is not guaranteed."
            )
        )

        recordVersionSnapshot(
            profile = saved,
            changeType = if (existing == null) "PROFILE_CREATE" else "PROFILE",
            notes = actionLabel
        )
        Result.success(saved)
    }

    /**
     * Module 3: Granular Character Lock toggles & Character Approval.
     */
    suspend fun updateLocks(
        projectId: String,
        characterId: String,
        lockUpdate: CharacterLockStateUpdate,
        approveProfile: Boolean? = null
    ): Result<SupremeCharacterProfileEntity> = withContext(Dispatchers.IO) {
        val existing = profileDao.getProfile(projectId, characterId)
            ?: return@withContext Result.failure(IllegalArgumentException("Character not found: $characterId"))

        val updated = existing.copy(
            isFaceLocked = lockUpdate.lockFace ?: existing.isFaceLocked,
            isHairLocked = lockUpdate.lockHair ?: existing.isHairLocked,
            isClothingLocked = lockUpdate.lockClothing ?: existing.isClothingLocked,
            isAccessoriesLocked = lockUpdate.lockAccessories ?: existing.isAccessoriesLocked,
            isBodyLocked = lockUpdate.lockBody ?: existing.isBodyLocked,
            isDistinctiveLocked = lockUpdate.lockDistinctive ?: existing.isDistinctiveLocked,
            isVoiceLocked = lockUpdate.lockVoice ?: existing.isVoiceLocked,
            approvalStatus = when (approveProfile) {
                true -> "APPROVED"
                false -> "DRAFT"
                null -> existing.approvalStatus
            },
            profileVersion = existing.profileVersion + 1,
            updatedAt = System.currentTimeMillis()
        )
        profileDao.upsertProfile(updated)
        recordVersionSnapshot(
            profile = updated,
            changeType = if (approveProfile == true) "APPROVAL" else "LOCK_UPDATE",
            notes = "Updated lock states (face=${updated.isFaceLocked}, clothing=${updated.isClothingLocked}, status=${updated.approvalStatus})"
        )
        Result.success(updated)
    }

    /**
     * Module 2: Add/Upload Multi-Angle Reference Image & Approve / Lock / Delete protection.
     */
    suspend fun addCharacterReference(
        projectId: String,
        characterId: String,
        angleType: ReferenceAngleType,
        imageUri: String,
        label: String = angleType.label,
        approveImmediately: Boolean = false,
        lockImmediately: Boolean = false
    ): Result<CharacterReferenceAssetEntity> = withContext(Dispatchers.IO) {
        if (imageUri.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Reference image URI is required."))
        }
        val existingForAngle = referenceDao.getReferencesForCharacter(projectId, characterId)
            .filter { it.angleType == angleType.id }
        val nextVer = (existingForAngle.maxOfOrNull { it.versionNumber } ?: 0) + 1

        val entity = CharacterReferenceAssetEntity(
            referenceId = "ref-${UUID.randomUUID().toString().take(8)}",
            projectId = projectId,
            characterId = characterId,
            angleType = angleType.id,
            label = label,
            imageUri = imageUri,
            versionNumber = nextVer,
            isApproved = approveImmediately,
            isLocked = lockImmediately,
            providerNotes = "Passed only to providers with documented reference-image support."
        )
        referenceDao.upsertReference(entity)

        profileDao.getProfile(projectId, characterId)?.let { prof ->
            recordVersionSnapshot(prof, "REFERENCE", "Added ${angleType.label} reference v$nextVer (approved=$approveImmediately)")
        }
        Result.success(entity)
    }

    suspend fun setReferenceApprovalAndLock(
        referenceId: String,
        isApproved: Boolean,
        isLocked: Boolean
    ): Result<CharacterReferenceAssetEntity> = withContext(Dispatchers.IO) {
        val existing = referenceDao.getReferenceById(referenceId)
            ?: return@withContext Result.failure(IllegalArgumentException("Reference not found."))
        val updated = existing.copy(isApproved = isApproved, isLocked = isLocked)
        referenceDao.upsertReference(updated)
        profileDao.getProfile(updated.projectId, updated.characterId)?.let { prof ->
            recordVersionSnapshot(prof, "APPROVAL", "Reference ${updated.angleType} v${updated.versionNumber} -> approved=$isApproved, locked=$isLocked")
        }
        Result.success(updated)
    }

    suspend fun deleteReferenceGuarded(
        referenceId: String,
        confirmDeleteApproved: Boolean = false
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val existing = referenceDao.getReferenceById(referenceId)
            ?: return@withContext Result.failure(IllegalArgumentException("Reference not found."))
        if ((existing.isApproved || existing.isLocked) && !confirmDeleteApproved) {
            return@withContext Result.failure(
                IllegalStateException("Approved or locked character reference '${existing.label}' cannot be deleted without explicit confirmation.")
            )
        }
        referenceDao.deleteReference(referenceId)
        Result.success(Unit)
    }

    /**
     * Module 4 & Module 7: Character Scene Memory & Emotional Continuity.
     * Automatically chains `previousSceneEvents` from prior scene memory when absent.
     */
    suspend fun recordCharacterSceneMemory(
        projectId: String,
        characterId: String,
        sceneNumber: Int,
        location: String,
        clothing: String,
        physicalCondition: String,
        emotionalState: EmotionalPerformanceState,
        facialExpression: String = emotionalState.facialCue,
        bodyPosture: String = emotionalState.postureCue,
        props: String = "",
        injuries: String = "None",
        dialogueContext: String = "",
        previousSceneEvents: String? = null,
        currentSceneObjective: String = ""
    ): Result<CharacterSceneMemoryEntity> = withContext(Dispatchers.IO) {
        val priors = memoryDao.getMemoriesForCharacter(projectId, characterId)
            .filter { it.sceneNumber < sceneNumber }
            .sortedBy { it.sceneNumber }
        val autoPriorSummary = priors.lastOrNull()?.let { prev ->
            "Scene ${prev.sceneNumber} (${prev.location}): emotion=${prev.emotionalState}, clothing='${prev.clothing}', injuries='${prev.injuries}'"
        } ?: "Opening appearance in screenplay."

        val entity = CharacterSceneMemoryEntity(
            memoryId = "mem-$projectId-$characterId-s$sceneNumber",
            projectId = projectId,
            characterId = characterId,
            sceneNumber = sceneNumber,
            location = location,
            clothing = clothing,
            physicalCondition = physicalCondition,
            emotionalState = emotionalState.name,
            facialExpression = facialExpression,
            bodyPosture = bodyPosture,
            props = props,
            injuries = injuries,
            dialogueContext = dialogueContext,
            previousSceneEvents = previousSceneEvents?.takeIf { it.isNotBlank() } ?: autoPriorSummary,
            currentSceneObjective = currentSceneObjective
        )
        memoryDao.upsertMemory(entity)

        profileDao.getProfile(projectId, characterId)?.let { prof ->
            recordVersionSnapshot(prof, "SCENE_USAGE", "Recorded Scene $sceneNumber memory (emotion=${emotionalState.label}, location=$location)")
        }
        Result.success(entity)
    }

    /**
     * Module 6: Costume & Appearance Timeline.
     */
    suspend fun upsertCostumeTimeline(
        projectId: String,
        characterId: String,
        costumeName: String,
        costumeDescription: String,
        sceneStart: Int,
        sceneEnd: Int,
        isPlannedChange: Boolean = true,
        changeJustification: String = "",
        approveCostume: Boolean = true
    ): Result<CharacterCostumeTimelineEntity> = withContext(Dispatchers.IO) {
        if (sceneEnd < sceneStart) {
            return@withContext Result.failure(IllegalArgumentException("sceneEnd ($sceneEnd) cannot be before sceneStart ($sceneStart)."))
        }
        val existingProfile = profileDao.getProfile(projectId, characterId)
        if (existingProfile?.isClothingLocked == true && !isPlannedChange) {
            return@withContext Result.failure(
                IllegalStateException("Character clothing is LOCKED. Mark as a planned costume change with justification or unlock clothing first.")
            )
        }
        val existingCostumes = costumeDao.getCostumesForCharacter(projectId, characterId)
        val versionNum = (existingCostumes.maxOfOrNull { it.versionNumber } ?: 0) + 1
        val entity = CharacterCostumeTimelineEntity(
            costumeId = "costume-${UUID.randomUUID().toString().take(8)}",
            projectId = projectId,
            characterId = characterId,
            costumeName = costumeName,
            costumeDescription = costumeDescription,
            sceneStart = sceneStart,
            sceneEnd = sceneEnd,
            isPlannedChange = isPlannedChange,
            changeJustification = changeJustification,
            isApproved = approveCostume,
            versionNumber = versionNum
        )
        costumeDao.upsertCostume(entity)
        existingProfile?.let {
            recordVersionSnapshot(it, "COSTUME", "Added costume '$costumeName' for scenes $sceneStart..$sceneEnd")
        }
        Result.success(entity)
    }

    /**
     * Module 8: Character Voice DNA + Authorized Provider & Voice Cloning Consent Validation.
     */
    suspend fun saveVoiceDna(
        voice: CharacterVoiceDnaEntity
    ): Result<CharacterVoiceDnaEntity> = withContext(Dispatchers.IO) {
        val validation = validateVoiceProviderAndConsent(voice)
        if (!validation.isAllowed && voice.approvedVoiceRefUri != null) {
            return@withContext Result.failure(IllegalStateException(validation.reason))
        }
        voiceDao.upsertVoice(voice)
        profileDao.getProfile(voice.projectId, voice.characterId)?.let { prof ->
            recordVersionSnapshot(prof, "VOICE", "Updated Voice DNA (${voice.voiceId}, provider=${voice.authorizedProviderId})")
        }
        Result.success(voice)
    }

    fun validateVoiceProviderAndConsent(voice: CharacterVoiceDnaEntity): VoiceConsentValidationResult {
        val isLocalTts = voice.authorizedProviderId.equals("android-tts-local", ignoreCase = true)
        val requiresCloning = !voice.approvedVoiceRefUri.isNullOrBlank()
        if (requiresCloning && !voice.voiceCloningConsentGranted) {
            return VoiceConsentValidationResult(
                isAllowed = false,
                providerId = voice.authorizedProviderId,
                reason = "Voice cloning reference provided without explicit speaker consent (voiceCloningConsentGranted=false). Explicit consent is mandatory.",
                requiresExplicitConsent = true,
                requiresExternalApiConfig = false
            )
        }
        if (!isLocalTts) {
            return VoiceConsentValidationResult(
                isAllowed = false,
                providerId = voice.authorizedProviderId,
                reason = "External voice provider '${voice.authorizedProviderId}' has no configured cloud API credential/backend proxy in this client. Use 'android-tts-local' or configure backend voice API.",
                requiresExplicitConsent = false,
                requiresExternalApiConfig = true
            )
        }
        return VoiceConsentValidationResult(
            isAllowed = true,
            providerId = voice.authorizedProviderId,
            reason = "Authorized on-device Android TTS engine with pitch=${voice.pitch}, speed=${voice.speakingSpeed}.",
            requiresExplicitConsent = false,
            requiresExternalApiConfig = false
        )
    }

    /**
     * Module 9: Character-to-Scene Mapping with Missing-Reference Gate.
     */
    suspend fun mapCharacterToScene(
        projectId: String,
        sceneNumber: Int,
        characterId: String,
        props: String,
        dialogueSummary: String,
        emotionalState: EmotionalPerformanceState,
        location: String,
        targetProviderId: String = "gemini-image-services",
        userApprovedWithoutRefs: Boolean = false
    ): Result<CharacterSceneMappingEntity> = withContext(Dispatchers.IO) {
        val profile = profileDao.getProfile(projectId, characterId)
            ?: return@withContext Result.failure(IllegalArgumentException("Character profile '$characterId' does not exist."))

        val refs = referenceDao.getReferencesForCharacter(projectId, characterId)
        val missingRefs = refs.isEmpty()
        if (missingRefs && !userApprovedWithoutRefs) {
            return@withContext Result.failure(
                IllegalStateException("Character '${profile.characterName}' has no reference images. Add a reference image or explicitly confirm generation without references (userApprovedWithoutRefs=true).")
            )
        }

        val activeCostume = costumeDao.getCostumesForCharacter(projectId, characterId)
            .filter { sceneNumber in it.sceneStart..it.sceneEnd }
            .maxByOrNull { it.versionNumber }

        val voice = voiceDao.getVoiceForCharacter(projectId, characterId)

        val promptPack = buildConsistencyPromptPack(
            projectId = projectId,
            characterId = characterId,
            sceneNumber = sceneNumber,
            targetProviderId = targetProviderId,
            emotionalOverride = emotionalState
        )

        val mapping = CharacterSceneMappingEntity(
            mappingId = "map-$projectId-s$sceneNumber-$characterId",
            projectId = projectId,
            sceneNumber = sceneNumber,
            characterId = characterId,
            characterName = profile.characterName,
            requiredReferenceIdsJson = refs.joinToString(",") { it.referenceId },
            costumeId = activeCostume?.costumeId,
            emotionalState = emotionalState.name,
            location = location,
            props = props,
            dialogueSummary = dialogueSummary,
            voiceId = voice?.voiceId,
            continuityRequirements = buildString {
                append("Face: ${profile.faceDescription}; Hair: ${profile.hairStyle} (${profile.hairColor}); ")
                append("Wardrobe: ${activeCostume?.costumeDescription ?: profile.clothing}; ")
                if (profile.distinctiveFeatures.isNotBlank()) append("Marks: ${profile.distinctiveFeatures}; ")
                if (props.isNotBlank()) append("Props: $props")
            },
            hasMissingReferences = missingRefs,
            userApprovedWithoutRefs = userApprovedWithoutRefs,
            generatedPrompt = promptPack.compiledConsistencyPrompt,
            targetProviderId = targetProviderId
        )
        mappingDao.upsertMapping(mapping)
        Result.success(mapping)
    }

    /**
     * Module 10: Provider-Aware Consistency Prompt Generator.
     * Attaches reference image URIs ONLY when the selected provider documents reference-image support.
     */
    suspend fun buildConsistencyPromptPack(
        projectId: String,
        characterId: String,
        sceneNumber: Int?,
        targetProviderId: String,
        emotionalOverride: EmotionalPerformanceState? = null
    ): CharacterPromptPack = withContext(Dispatchers.IO) {
        val profile = profileDao.getProfile(projectId, characterId)
        if (profile == null) {
            return@withContext CharacterPromptPack(
                characterId = characterId,
                characterName = "Unknown",
                targetProviderId = targetProviderId,
                providerSupportsReferences = false,
                attachedReferenceUris = emptyList(),
                compiledConsistencyPrompt = "",
                warnings = listOf("Character DNA profile '$characterId' not found.")
            )
        }

        val refs = referenceDao.getReferencesForCharacter(projectId, characterId)
        val approvedRefs = refs.filter { it.isApproved }.ifEmpty { refs }
        val activeCostume = if (sceneNumber != null) {
            costumeDao.getCostumesForCharacter(projectId, characterId)
                .filter { sceneNumber in it.sceneStart..it.sceneEnd }
                .maxByOrNull { it.versionNumber }
        } else null
        val sceneMem = if (sceneNumber != null) {
            memoryDao.getMemoriesForCharacter(projectId, characterId).find { it.sceneNumber == sceneNumber }
        } else null

        val routing = providerRouter.evaluateRouting(
            IntelligentProviderRouter.TaskRequirements(
                taskCategory = if (providerRegistry.getAdapter(targetProviderId).provider.category.name == "IMAGE") "IMAGE" else "VIDEO",
                requestedProviderId = targetProviderId,
                requiresReferenceImageSupport = true
            )
        )
        val provider = providerRegistry.getAdapter(targetProviderId).provider
        val supportsRefs = provider.supportedModes.any {
            it.name.contains("IMAGE_TO_IMAGE") || it.name.contains("IMAGE_TO_VIDEO")
        }

        val warnings = mutableListOf<String>()
        if (approvedRefs.isEmpty()) {
            warnings += "No reference image available for '${profile.characterName}'; relying on textual DNA only."
        } else if (refs.none { it.isApproved }) {
            warnings += "Character '${profile.characterName}' references are still DRAFT (not yet locked/approved)."
        }
        if (!supportsRefs && approvedRefs.isNotEmpty()) {
            warnings += "Provider '${provider.name}' does not support image reference conditioning; reference URIs omitted."
        }
        if (!routing.isAllowedToExecute && routing.verifiedStatus != VerifiedProviderStatus.LOCAL_ON_DEVICE) {
            warnings += routing.blockedReason ?: "Provider '${provider.name}' is not verified ready."
        }

        val attachedUris = if (supportsRefs) approvedRefs.map { it.imageUri }.take(3) else emptyList()

        val prompt = buildString {
            append("[CHARACTER DNA LOCK: ${profile.characterName} (${profile.role})]\n")
            append("Age/Build: ${profile.ageAppearance}, ${profile.bodyProportions}.\n")
            append("Face/Eyes/Skin: ${profile.faceDescription}; Eyes: ${profile.eyeDescription}; Skin: ${profile.skinAppearance}.\n")
            append("Hair: ${profile.hairStyle}, ${profile.hairColor}.\n")
            if (profile.distinctiveFeatures.isNotBlank()) {
                append("Distinctive Features (DO NOT ALTER): ${profile.distinctiveFeatures}.\n")
            }
            val outfitText = activeCostume?.let { "${it.costumeName}: ${it.costumeDescription}" } ?: profile.clothing
            append("Scene Costume: $outfitText. Accessories: ${profile.accessories.ifBlank { "None" }}.\n")
            val emotion = emotionalOverride ?: sceneMem?.emotionalState?.let { runCatching { EmotionalPerformanceState.valueOf(it) }.getOrNull() }
            if (emotion != null) {
                append("Performance Emotion (${emotion.label}): ${emotion.facialCue}; ${emotion.postureCue}.\n")
            }
            if (sceneMem != null) {
                append("Scene Continuity State (Scene ${sceneMem.sceneNumber}): Location=${sceneMem.location}, Injuries=${sceneMem.injuries}, Props=${sceneMem.props}.\n")
            }
        }.trim()

        CharacterPromptPack(
            characterId = characterId,
            characterName = profile.characterName,
            targetProviderId = targetProviderId,
            providerSupportsReferences = supportsRefs,
            attachedReferenceUris = attachedUris,
            compiledConsistencyPrompt = prompt,
            warnings = warnings
        )
    }

    /**
     * Module 5: Automated Multi-Scene Character Consistency Checker.
     * Audits planned costume ranges, scene memories, injuries/props continuity, missing refs,
     * and compares pixel luminance/color distributions when reference & generated images both exist.
     */
    suspend fun runMultiSceneConsistencyAudit(
        projectId: String,
        generatedFrameUriByScene: Map<Int, String> = emptyMap()
    ): CharacterConsistencyAuditResult = withContext(Dispatchers.IO) {
        val profiles = syncFromLegacyCharacterDna(projectId)
        val scenes = screenplayDao.getScenesDirect(projectId).sortedBy { it.sceneNumber }
        val warnings = mutableListOf<ConsistencyDriftWarning>()
        val passedChecks = mutableListOf<String>()
        var pixelComparisonsDone = 0
        val pixelNotes = mutableListOf<String>()

        for (profile in profiles) {
            val refs = referenceDao.getReferencesForCharacter(projectId, profile.characterId)
            val memories = memoryDao.getMemoriesForCharacter(projectId, profile.characterId).sortedBy { it.sceneNumber }
            val costumes = costumeDao.getCostumesForCharacter(projectId, profile.characterId).sortedBy { it.sceneStart }

            if (refs.isEmpty()) {
                warnings += ConsistencyDriftWarning(
                    sceneNumber = scenes.firstOrNull()?.sceneNumber ?: 1,
                    characterId = profile.characterId,
                    characterName = profile.characterName,
                    category = "MISSING_REF",
                    severity = "WARNING",
                    description = "Character '${profile.characterName}' has 0 reference images in vault.",
                    recommendation = "Upload or generate at least Front Face & 3/4 View references and lock them."
                )
            } else {
                passedChecks += "${profile.characterName}: ${refs.size} multi-angle reference(s) available (${refs.count { it.isApproved }} approved)."
            }

            if (profile.faceDescription.isBlank() || profile.hairStyle.isBlank()) {
                warnings += ConsistencyDriftWarning(
                    sceneNumber = 1,
                    characterId = profile.characterId,
                    characterName = profile.characterName,
                    category = "FACE",
                    severity = "WARNING",
                    description = "'${profile.characterName}' lacks complete face/hair descriptors.",
                    recommendation = "Fill out face geometry, eye detail, and hairstyle then enable Face/Hair lock."
                )
            }

            // Check scene-to-scene costume, injury, and emotion jumps
            var previousMem: CharacterSceneMemoryEntity? = null
            for (mem in memories) {
                val plannedCostume = costumes.find { mem.sceneNumber in it.sceneStart..it.sceneEnd }
                if (plannedCostume != null &&
                    !mem.clothing.contains(plannedCostume.costumeName, ignoreCase = true) &&
                    !plannedCostume.costumeDescription.contains(mem.clothing, ignoreCase = true) &&
                    mem.clothing.isNotBlank()
                ) {
                    warnings += ConsistencyDriftWarning(
                        sceneNumber = mem.sceneNumber,
                        characterId = profile.characterId,
                        characterName = profile.characterName,
                        category = "COSTUME_SHIFT",
                        severity = "CRITICAL",
                        description = "Scene ${mem.sceneNumber} memory clothing '${mem.clothing}' conflicts with planned costume '${plannedCostume.costumeName}' (scenes ${plannedCostume.sceneStart}-${plannedCostume.sceneEnd}).",
                        recommendation = "Align scene clothing to '${plannedCostume.costumeName}' or add a justified Costume Timeline change."
                    )
                }

                if (previousMem != null) {
                    val sameLocation = previousMem.location.equals(mem.location, ignoreCase = true)
                    val isDifferentOutfit = !previousMem.clothing.equals(mem.clothing, ignoreCase = true)
                    val coveredByPlannedCostume = plannedCostume != null &&
                        !(previousMem.sceneNumber in plannedCostume.sceneStart..plannedCostume.sceneEnd) &&
                        plannedCostume.isPlannedChange

                    if (isDifferentOutfit && !coveredByPlannedCostume) {
                        warnings += ConsistencyDriftWarning(
                            sceneNumber = mem.sceneNumber,
                            characterId = profile.characterId,
                            characterName = profile.characterName,
                            category = "CLOTHING",
                            severity = "WARNING",
                            description = "Unplanned outfit change for '${profile.characterName}' between Scene ${previousMem.sceneNumber} ('${previousMem.clothing}') and Scene ${mem.sceneNumber} ('${mem.clothing}').",
                            recommendation = "Restore consistent outfit or register a planned Costume Timeline entry with justification."
                        )
                    }

                    if (!previousMem.injuries.equals("None", ignoreCase = true) &&
                        previousMem.injuries.isNotBlank() &&
                        mem.injuries.equals("None", ignoreCase = true) &&
                        sameLocation
                    ) {
                        warnings += ConsistencyDriftWarning(
                            sceneNumber = mem.sceneNumber,
                            characterId = profile.characterId,
                            characterName = profile.characterName,
                            category = "INJURIES",
                            severity = "WARNING",
                            description = "Injury '${previousMem.injuries}' from Scene ${previousMem.sceneNumber} vanished in consecutive Scene ${mem.sceneNumber} at '${mem.location}'.",
                            recommendation = "Carry forward injury continuity or document time jump."
                        )
                    }
                }
                previousMem = mem

                // Compare pixel RGB histogram similarity if reference bitmap and scene frame bitmap both exist
                val refUri = refs.firstOrNull { it.isApproved }?.imageUri ?: refs.firstOrNull()?.imageUri
                val genUri = generatedFrameUriByScene[mem.sceneNumber]
                if (!refUri.isNullOrBlank() && !genUri.isNullOrBlank()) {
                    val sim = compareImageColorProfile(refUri, genUri)
                    if (sim != null) {
                        pixelComparisonsDone++
                        val simPct = (sim * 100).toInt()
                        pixelNotes += "Scene ${mem.sceneNumber} (${profile.characterName}): color-tone overlap $simPct%"
                        if (sim < 0.45f) {
                            warnings += ConsistencyDriftWarning(
                                sceneNumber = mem.sceneNumber,
                                characterId = profile.characterId,
                                characterName = profile.characterName,
                                category = "VISUAL_DRIFT",
                                severity = "WARNING",
                                description = "Low tonal/palette alignment ($simPct%) between approved character reference and Scene ${mem.sceneNumber} generated frame.",
                                recommendation = "Regenerate Scene ${mem.sceneNumber} with Character Reference attachment and matching lighting preset."
                            )
                        }
                    }
                }
            }

            if (memories.isNotEmpty() && warnings.none { it.characterId == profile.characterId && it.severity == "CRITICAL" }) {
                passedChecks += "${profile.characterName}: audited ${memories.size} connected scene memory entries cleanly."
            }
        }

        // Verify scene mappings for any missing references
        val mappings = mappingDao.getMappingsForProject(projectId)
        for (m in mappings) {
            if (m.hasMissingReferences && !m.userApprovedWithoutRefs) {
                warnings += ConsistencyDriftWarning(
                    sceneNumber = m.sceneNumber,
                    characterId = m.characterId,
                    characterName = m.characterName,
                    category = "MISSING_REF",
                    severity = "CRITICAL",
                    description = "Scene ${m.sceneNumber} mapping for '${m.characterName}' lacks character references and has no user override approval.",
                    recommendation = "Attach character references or approve exception before scene rendering."
                )
            }
        }

        val pixelSummary = if (pixelComparisonsDone > 0) {
            "Compared $pixelComparisonsDone reference-vs-frame pair(s): ${pixelNotes.joinToString("; ")}"
        } else {
            "No generated scene frames paired with reference images for pixel histogram comparison yet; structural metadata audit complete."
        }

        CharacterConsistencyAuditResult(
            projectId = projectId,
            charactersAudited = profiles.size,
            scenesAudited = scenes.size,
            pixelSimilarityNote = pixelSummary,
            warnings = warnings,
            passedChecks = passedChecks
        )
    }

    /**
     * Module 11: Restore character profile snapshot from CharacterVersionHistoryEntity.
     */
    suspend fun restoreCharacterVersion(versionId: String): Result<SupremeCharacterProfileEntity> = withContext(Dispatchers.IO) {
        val ver = versionDao.getVersionById(versionId)
            ?: return@withContext Result.failure(IllegalArgumentException("Character version snapshot '$versionId' not found."))
        val current = profileDao.getProfile(ver.projectId, ver.characterId)
            ?: return@withContext Result.failure(IllegalArgumentException("Current character profile not found."))

        val fields = ver.snapshotJson.split("|~|").associate { pair ->
            val idx = pair.indexOf('=')
            if (idx > 0) pair.substring(0, idx) to pair.substring(idx + 1) else "" to ""
        }
        val restored = current.copy(
            characterName = fields["name"] ?: current.characterName,
            role = fields["role"] ?: current.role,
            faceDescription = fields["face"] ?: current.faceDescription,
            hairStyle = fields["hairStyle"] ?: current.hairStyle,
            hairColor = fields["hairColor"] ?: current.hairColor,
            clothing = fields["clothing"] ?: current.clothing,
            accessories = fields["accessories"] ?: current.accessories,
            distinctiveFeatures = fields["distinctive"] ?: current.distinctiveFeatures,
            voiceDescription = fields["voice"] ?: current.voiceDescription,
            profileVersion = current.profileVersion + 1,
            updatedAt = System.currentTimeMillis()
        )
        profileDao.upsertProfile(restored)
        recordVersionSnapshot(restored, "RESTORE", "Restored snapshot from v${ver.versionNumber} (${ver.createdByAction})")
        Result.success(restored)
    }

    /**
     * Module 12: Live Consistency Dashboard Telemetry.
     */
    suspend fun getDashboardSummary(projectId: String): CharacterDashboardSummary = withContext(Dispatchers.IO) {
        val profiles = syncFromLegacyCharacterDna(projectId)
        val refs = referenceDao.getReferencesForProject(projectId)
        val costumes = costumeDao.getCostumesForProject(projectId)
        val mappings = mappingDao.getMappingsForProject(projectId)
        val audit = runMultiSceneConsistencyAudit(projectId)

        val missingCharNames = profiles.filter { p ->
            refs.none { it.characterId == p.characterId }
        }.map { it.characterName }

        val recentVersions = profiles.flatMap { p ->
            versionDao.getVersionsForCharacter(projectId, p.characterId).take(2)
        }.sortedByDescending { it.createdAt }.take(6)

        CharacterDashboardSummary(
            projectId = projectId,
            totalCharacters = profiles.size,
            lockedCharacters = profiles.count { it.isAnyLocked },
            approvedCharacters = profiles.count { it.approvalStatus == "APPROVED" },
            totalReferenceImages = refs.size,
            approvedReferenceImages = refs.count { it.isApproved },
            charactersMissingReferences = missingCharNames,
            activeCostumeCount = costumes.size,
            mappedSceneLinksCount = mappings.size,
            consistencyWarningsCount = audit.warnings.size,
            recentCharacterUpdates = recentVersions.map { v ->
                "v${v.versionNumber} [${v.changeType}] ${v.notes}"
            }
        )
    }

    private suspend fun recordVersionSnapshot(
        profile: SupremeCharacterProfileEntity,
        changeType: String,
        notes: String
    ) {
        val snapshot = listOf(
            "name=${profile.characterName}",
            "role=${profile.role}",
            "face=${profile.faceDescription}",
            "hairStyle=${profile.hairStyle}",
            "hairColor=${profile.hairColor}",
            "clothing=${profile.clothing}",
            "accessories=${profile.accessories}",
            "distinctive=${profile.distinctiveFeatures}",
            "voice=${profile.voiceDescription}"
        ).joinToString("|~|")

        versionDao.upsertVersion(
            CharacterVersionHistoryEntity(
                versionId = "cver-${UUID.randomUUID().toString().take(8)}",
                projectId = profile.projectId,
                characterId = profile.characterId,
                versionNumber = profile.profileVersion,
                changeType = changeType,
                snapshotJson = snapshot,
                notes = notes,
                approvalStatus = profile.approvalStatus,
                createdByAction = changeType
            )
        )
    }

    private fun compareImageColorProfile(uriA: String, uriB: String): Float? {
        val bmpA = decodeSmallBitmap(uriA) ?: return null
        val bmpB = decodeSmallBitmap(uriB) ?: return null
        val histA = quantizedColorHistogram(bmpA)
        val histB = quantizedColorHistogram(bmpB)
        var intersection = 0f
        for (i in histA.indices) {
            intersection += minOf(histA[i], histB[i])
        }
        return intersection.coerceIn(0f, 1f)
    }

    private fun decodeSmallBitmap(uriString: String): Bitmap? {
        return try {
            val uri = Uri.parse(uriString)
            val path = if (uri.scheme == "file") uri.path else uriString
            val file = path?.let { File(it) } ?: return null
            if (!file.exists()) return null
            val raw = BitmapFactory.decodeFile(file.absolutePath) ?: return null
            Bitmap.createScaledBitmap(raw, 48, 48, true)
        } catch (_: Throwable) {
            null
        }
    }

    private fun quantizedColorHistogram(bitmap: Bitmap): FloatArray {
        val bins = FloatArray(64)
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        for (c in pixels) {
            val rBin = ((c shr 16) and 0xFF) / 64
            val gBin = ((c shr 8) and 0xFF) / 64
            val bBin = (c and 0xFF) / 64
            bins[rBin * 16 + gBin * 4 + bBin] += 1f
        }
        val total = pixels.size.coerceAtLeast(1).toFloat()
        for (i in bins.indices) {
            bins[i] /= total
        }
        return bins
    }
}
