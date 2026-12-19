package com.example.production13

import android.content.Context
import com.example.ai.providers.GenerationJobManager
import com.example.ai.providers.GenerationProviderRegistry
import com.example.character14.SupremeCharacterConsistencyEngine
import com.example.data.local.*
import com.example.data.models.GenerationMediaType
import com.example.data.models.GenerationMode
import com.example.director.IntelligentProviderRouter
import com.example.director.VerifiedProviderStatus
import com.example.editor.ContinuityAuditManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * SupremeVisualProductionManager (Phase 13)
 *
 * Orchestrates Visual Production Studio requests, Cinematography & Style Presets,
 * Provider Capability Honesty, Continuity & Character DNA integration, Multi-Scene Clip Planning,
 * Version Control & Regeneration, and Automated Visual QC.
 */
class SupremeVisualProductionManager(
    private val context: Context,
    private val database: CinemaAppDatabase,
    private val providerRegistry: GenerationProviderRegistry,
    private val providerRouter: IntelligentProviderRouter,
    private val jobManager: GenerationJobManager,
    private val continuityAuditManager: ContinuityAuditManager,
    private val characterEngine: SupremeCharacterConsistencyEngine,
    val realismAndEnhancementEngine: VisualRealismAndEnhancementEngine
) {
    private val presetDao = database.visualStylePresetDao()
    private val versionDao = database.visualAssetVersionDao()
    private val screenplayDao = database.screenplayDao()
    private val assetDao = database.generatedAssetDao()

    companion object {
        private val RESTRICTED_STYLE_KEYWORDS = listOf(
            "in the style of ",
            "exact copy of ",
            "copyrighted footage",
            "rip movie frame",
            "living artist "
        )

        val BUILT_IN_STYLE_PRESETS = listOf(
            VisualStylePresetEntity(
                presetId = "preset-photorealistic-cinema",
                projectId = "GLOBAL",
                name = "Photorealistic Cinema",
                category = "Realism",
                description = "35mm anamorphic film realism with natural skin pores, organic grain, and motivated practical light.",
                lightingDirective = "Motivated practical key light, natural shadow roll-off, authentic skin reflectance",
                colorPaletteDirective = "Filmic Kodachrome neutral contrast, balanced skin tones, subtle cyan shadows",
                cameraLookDirective = "35mm spherical/anamorphic prime, shallow depth of field, subtle optical halation",
                negativeDirectives = "plastic skin, waxy airbrushing, cartoon outlines, oversaturated neon HDR",
                isCustom = false,
                isDefault = true
            ),
            VisualStylePresetEntity(
                presetId = "preset-hollywood-action",
                projectId = "GLOBAL",
                name = "Hollywood Action",
                category = "Action",
                description = "High-energy teal-and-amber blockbuster aesthetic with dynamic camera motion and crisp specular steel.",
                lightingDirective = "Hard rim light, high-contrast directional key, atmospheric smoke and sparks",
                colorPaletteDirective = "Cool slate-teal shadows paired with warm amber tungsten highlights",
                cameraLookDirective = "Steadicam kinetic framing, 24mm wide anamorphic, crisp shutter motion",
                negativeDirectives = "flat lighting, static webcam perspective, washed-out blacks",
                isCustom = false,
                isDefault = true
            ),
            VisualStylePresetEntity(
                presetId = "preset-historical-epic",
                projectId = "GLOBAL",
                name = "Historical Epic",
                category = "Period",
                description = "Grand period architecture, hand-woven wardrobe textures, torchlight and natural sunbeams.",
                lightingDirective = "Warm flickering firelight, natural window shafts, dusty sunbeams",
                colorPaletteDirective = "Earthy bronze, aged gold, deep indigo, parchment ivory",
                cameraLookDirective = "Large-format 65mm sweeping compositions, steady majestic crane movements",
                negativeDirectives = "modern signage, synthetic neon plastics, futuristic armor",
                isCustom = false,
                isDefault = true
            ),
            VisualStylePresetEntity(
                presetId = "preset-dark-fantasy",
                projectId = "GLOBAL",
                name = "Dark Fantasy",
                category = "Fantasy",
                description = "Moody gothic atmosphere with mist-wrapped stone silhouettes and arcane rim highlights.",
                lightingDirective = "Moonlit mist, brooding low-key shadow density, cold silver edge rim",
                colorPaletteDirective = "Obsidian charcoal, muted emerald fog, tarnished silver",
                cameraLookDirective = "Low-angle creeping dolly, atmospheric depth layering",
                negativeDirectives = "cheerful flat daylight, candy-colored pop lighting",
                isCustom = false,
                isDefault = true
            ),
            VisualStylePresetEntity(
                presetId = "preset-supernatural-thriller",
                projectId = "GLOBAL",
                name = "Supernatural Thriller",
                category = "Thriller",
                description = "Tension-driven chiaroscuro framing with eerie practical fluorescents and heavy rain reflections.",
                lightingDirective = "Overcast volumetric fog, stark overhead practicals, wet pavement bounce",
                colorPaletteDirective = "Desaturated steel blue, sickly sodium vapor amber, deep ink shadows",
                cameraLookDirective = "Tight close-ups, slow unsettling push-in, subtle handheld tension",
                negativeDirectives = "bright sitcom lighting, comedic exaggeration",
                isCustom = false,
                isDefault = true
            ),
            VisualStylePresetEntity(
                presetId = "preset-romantic-drama",
                projectId = "GLOBAL",
                name = "Romantic Drama",
                category = "Drama",
                description = "Luminous golden hour softness, intimate shallow focus, and warm organic skin glow.",
                lightingDirective = "Soft golden hour backlight, gentle bounce fill, warm catchlights in eyes",
                colorPaletteDirective = "Warm peach, soft rose amber, gentle pastel sky",
                cameraLookDirective = "85mm portrait prime lens, creamy bokeh, gentle orbit tracking",
                negativeDirectives = "harsh overhead shadows, cold clinical green tint",
                isCustom = false,
                isDefault = true
            ),
            VisualStylePresetEntity(
                presetId = "preset-bollywood-cinema",
                projectId = "GLOBAL",
                name = "Bollywood Cinema",
                category = "Indian Cinema",
                description = "Vibrant festive grandeur, rich silk textures, expressive dramatic lighting, and opulent set depth.",
                lightingDirective = "Warm celebratory key light, shimmering golden backlight, festive lanterns",
                colorPaletteDirective = "Royal crimson, saffron gold, emerald velvet, deep night indigo",
                cameraLookDirective = "Sweeping jib crane reveals, crisp medium close-ups, rich foreground framing",
                negativeDirectives = "muddy desaturated gray mud, flat amateur exposure",
                isCustom = false,
                isDefault = true
            ),
            VisualStylePresetEntity(
                presetId = "preset-documentary-realism",
                projectId = "GLOBAL",
                name = "Documentary Realism",
                category = "Documentary",
                description = "Unpolished authentic available-light realism with naturalistic handheld observation.",
                lightingDirective = "Unmodified available ambient light, realistic mixed practicals",
                colorPaletteDirective = "True-to-life neutral color science, restrained saturation",
                cameraLookDirective = "Shoulder-mounted handheld 35mm, candid observational framing",
                negativeDirectives = "theatrical fog flares, overly manicured glamour retouching",
                isCustom = false,
                isDefault = true
            ),
            VisualStylePresetEntity(
                presetId = "preset-science-fiction",
                projectId = "GLOBAL",
                name = "Science Fiction",
                category = "Sci-Fi",
                description = "Precision architectural symmetry, clean volumetric holographic lighting, and sleek metallic textures.",
                lightingDirective = "Volumetric cool cyan panel light, crisp anodized specular reflections",
                colorPaletteDirective = "Deep space navy, ice cyan, brushed titanium, amber warning accents",
                cameraLookDirective = "Wide symmetrical 2.39:1 framing, ultra-smooth mechanical dolly",
                negativeDirectives = "medieval stone clutter, soft low-contrast haze",
                isCustom = false,
                isDefault = true
            ),
            VisualStylePresetEntity(
                presetId = "preset-mythological-epic",
                projectId = "GLOBAL",
                name = "Mythological Epic",
                category = "Mythology",
                description = "Sacred golden dawn atmosphere, temple sandstone architecture, cosmic dust motes, and heroic low angles.",
                lightingDirective = "Divine radiant sunrise backlight, dramatic volumetric temple rays",
                colorPaletteDirective = "Burnished temple gold, deep vermilion, twilight sapphire, sandstone ochre",
                cameraLookDirective = "Heroic low-angle wide frames, majestic slow-motion cloth movement",
                negativeDirectives = "modern urban skyline, casual contemporary streetwear",
                isCustom = false,
                isDefault = true
            )
        )
    }

    /**
     * Module 5: Seed default 10 cinema presets and handle custom preset CRUD safely.
     */
    suspend fun ensureDefaultPresetsSeeded(projectId: String): List<VisualStylePresetEntity> = withContext(Dispatchers.IO) {
        val existing = presetDao.getPresetsForProject(projectId)
        val existingIds = existing.map { it.presetId }.toSet()
        val missing = BUILT_IN_STYLE_PRESETS.filter { it.presetId !in existingIds }
        if (missing.isNotEmpty()) {
            presetDao.upsertAll(missing)
        }
        presetDao.getPresetsForProject(projectId)
    }

    suspend fun saveCustomStylePreset(
        projectId: String,
        name: String,
        category: String,
        description: String,
        lightingDirective: String,
        colorPaletteDirective: String,
        cameraLookDirective: String,
        negativeDirectives: String,
        existingPresetId: String? = null
    ): Result<VisualStylePresetEntity> = withContext(Dispatchers.IO) {
        val combined = "$name $description $lightingDirective $cameraLookDirective".lowercase()
        if (RESTRICTED_STYLE_KEYWORDS.any { combined.contains(it) }) {
            return@withContext Result.failure(
                IllegalArgumentException("Style preset rejected: cannot imitate a living artist's signature style or reproduce copyrighted movie footage.")
            )
        }
        if (name.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Style preset name cannot be empty."))
        }
        val entity = VisualStylePresetEntity(
            presetId = existingPresetId ?: "preset-custom-${UUID.randomUUID().toString().take(8)}",
            projectId = projectId,
            name = name.trim(),
            category = category.ifBlank { "Custom" },
            description = description.trim(),
            lightingDirective = lightingDirective.trim(),
            colorPaletteDirective = colorPaletteDirective.trim(),
            cameraLookDirective = cameraLookDirective.trim(),
            negativeDirectives = negativeDirectives.trim(),
            isCustom = true,
            isDefault = false,
            updatedAt = System.currentTimeMillis()
        )
        presetDao.upsertPreset(entity)
        Result.success(entity)
    }

    suspend fun deleteCustomPreset(presetId: String) = withContext(Dispatchers.IO) {
        presetDao.deleteCustomPreset(presetId)
    }

    /**
     * Module 7: Inspect honest Provider Visual Capabilities (no fake 4K/duration promises).
     */
    suspend fun inspectAllProviderVisualCapabilities(): List<ProviderVisualCapabilities> = withContext(Dispatchers.IO) {
        val providers = providerRegistry.getDynamicProviders()
        val decisions = providerRouter.inspectAllProviderConnections().associateBy { it.activeProviderId }

        providers.map { p ->
            val decision = decisions[p.id]
            val verifiedStatus = decision?.verifiedStatus ?: VerifiedProviderStatus.UNCONFIGURED
            val supportsRef = p.supportedModes.any {
                it == GenerationMode.IMAGE_TO_IMAGE || it == GenerationMode.IMAGE_TO_VIDEO
            }
            val maxNative = when (p.id) {
                "gemini-image-services" -> "Up to 4K when returned by model; local preview fallback is 1280x720/1024x1024"
                "standalone-seedance-original" -> "720p Local Storyboard Preview / 1080p MediaCodec Export (Not Native 4K)"
                "google-veo", "seedance-video", "midjourney-enterprise" -> "Up to 4K via documented API once HTTPS backend is configured"
                else -> p.supportedResolutions.lastOrNull() ?: "1080p"
            }
            val pricing = decision?.estimatedUnitCostUsd?.let { cost ->
                if (cost <= 0.0) "Free (Local On-Device)" else "$${"%.3f".format(cost)} est. per unit (User approval required)"
            } ?: p.pricingPerUnit

            val limitation = when (verifiedStatus) {
                VerifiedProviderStatus.VERIFIED_READY -> "Ready via Firebase AI Logic; falls back to clearly labeled local preview if model returns no ImagePart."
                VerifiedProviderStatus.LOCAL_ON_DEVICE -> "On-device storyboard preview + MediaCodec assembly only (not neural cloud diffusion)."
                VerifiedProviderStatus.UNCONFIGURED -> "Not configured: requires secure backend API proxy & credentials."
                VerifiedProviderStatus.CLIENT_KEY_ONLY_UNVERIFIED -> "External cloud HTTP transport unverified in client; configure HTTPS backend proxy."
                else -> decision?.blockedReason ?: "Unavailable."
            }

            ProviderVisualCapabilities(
                providerId = p.id,
                providerName = p.name,
                mediaType = p.category,
                supportedModes = p.supportedModes,
                supportedAspectRatios = p.supportedAspectRatios,
                supportedResolutions = p.supportedResolutions,
                supportedDurationsSeconds = p.supportedDurationsSeconds,
                supportsReferenceImages = supportsRef,
                maxNativeResolutionLabel = maxNative,
                verifiedStatus = verifiedStatus,
                pricingNotice = pricing,
                limitationNote = limitation
            )
        }
    }

    /**
     * Module 6: Scene Visual Continuity Check connecting ContinuityAuditManager + Phase 14 Character Memory.
     */
    suspend fun inspectSceneVisualContinuity(
        projectId: String,
        sceneNumber: Int
    ): VisualContinuityInspection = withContext(Dispatchers.IO) {
        val audit = continuityAuditManager.auditProjectContinuity(projectId)
        val scenes = screenplayDao.getScenesDirect(projectId).sortedBy { it.sceneNumber }
        val targetScene = scenes.find { it.sceneNumber == sceneNumber }
        val prevScene = scenes.filter { it.sceneNumber < sceneNumber }.maxByOrNull { it.sceneNumber }

        val warnings = mutableListOf<String>()
        val suggestions = mutableListOf<String>()

        audit.warnings.filter { it.sceneNumber == sceneNumber }.forEach { w ->
            warnings += "[${w.category}] ${w.description}"
        }

        if (targetScene != null && prevScene != null) {
            if (prevScene.location == targetScene.location &&
                prevScene.timeOfDay != targetScene.timeOfDay &&
                targetScene.sceneTransition.contains("CUT", ignoreCase = true)
            ) {
                suggestions += "Time-of-day shifted at '${targetScene.location}' (${prevScene.timeOfDay} -> ${targetScene.timeOfDay}); ensure lighting preset matches."
            }
        }

        val charAudit = characterEngine.runMultiSceneConsistencyAudit(projectId)
        charAudit.warnings.filter { it.sceneNumber == sceneNumber }.forEach { cw ->
            warnings += "[${cw.category}:${cw.characterName}] ${cw.description}"
            suggestions += cw.recommendation
        }

        VisualContinuityInspection(
            sceneNumber = sceneNumber,
            checkedDimensions = listOf(
                "Character appearance",
                "Clothing",
                "Location",
                "Weather",
                "Lighting",
                "Time of day",
                "Props",
                "Character position",
                "Scene chronology"
            ),
            warnings = warnings.distinct(),
            suggestions = suggestions.distinct().ifEmpty {
                listOf("Scene $sceneNumber continuity parameters aligned with screenplay & Character DNA.")
            },
            isAligned = warnings.isEmpty()
        )
    }

    /**
     * Module 9: Multi-Scene Long-Form Clip Planner.
     * Splits requested total movie/scene duration strictly into provider-supported clip lengths.
     */
    suspend fun planLongFormMovieClips(
        projectId: String,
        providerId: String,
        requestedTotalDurationSeconds: Int,
        defaultShot: CameraShotType = CameraShotType.WIDE,
        defaultMove: CameraMovementType = CameraMovementType.DOLLY_IN,
        defaultLighting: LightingPresetType = LightingPresetType.GOLDEN_HOUR
    ): MultiSceneClipPlan = withContext(Dispatchers.IO) {
        val provider = providerRegistry.getAdapter(providerId).provider
        val maxClipDur = provider.supportedDurationsSeconds.filter { it <= 60 }.maxOrNull() ?: 10
        val scenes = screenplayDao.getScenesDirect(projectId).sortedBy { it.sceneNumber }

        val clipCount = ((requestedTotalDurationSeconds + maxClipDur - 1) / maxClipDur).coerceAtLeast(1)
        val clips = (0 until clipCount).map { idx ->
            val remaining = requestedTotalDurationSeconds - (idx * maxClipDur)
            val clipDur = remaining.coerceIn(1, maxClipDur)
            val scene = if (scenes.isNotEmpty()) scenes[idx % scenes.size] else null
            ClipPlanItem(
                clipIndex = idx + 1,
                sceneNumber = scene?.sceneNumber ?: (idx + 1),
                durationSeconds = clipDur,
                cameraShot = defaultShot,
                cameraMovement = defaultMove,
                lighting = defaultLighting,
                promptSummary = scene?.let { "${it.sceneTitle}: ${it.actionDescription.take(90)}" }
                    ?: "Cinematic beat #${idx + 1} (${clipDur}s)"
            )
        }

        val warning = if (requestedTotalDurationSeconds > maxClipDur) {
            "${provider.name} supports up to ${maxClipDur}s per generated clip. Split ${requestedTotalDurationSeconds}s into ${clips.size} sequential clip(s) for timeline assembly."
        } else {
            "Single ${requestedTotalDurationSeconds}s clip fits within ${provider.name} clip duration limits (${maxClipDur}s max)."
        }

        MultiSceneClipPlan(
            projectId = projectId,
            providerId = providerId,
            requestedTotalDurationSeconds = requestedTotalDurationSeconds,
            maxClipDurationSupportedSeconds = maxClipDur,
            clips = clips,
            warningMessage = warning
        )
    }

    /**
     * Module 1, 3, 4, 7, 10: Execute visual generation cleanly via existing GenerationJobManager
     * + Version Control tracking + Honest Resolution verification.
     */
    suspend fun executeVisualProduction(
        request: VisualProductionRequest
    ): Result<VisualAssetVersionEntity> = withContext(Dispatchers.IO) {
        if (request.prompt.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Visual prompt cannot be blank."))
        }

        val mediaType = when (request.mode) {
            GenerationMode.TEXT_TO_IMAGE, GenerationMode.IMAGE_TO_IMAGE -> GenerationMediaType.IMAGE
            else -> GenerationMediaType.VIDEO
        }

        val routing = providerRouter.evaluateRouting(
            IntelligentProviderRouter.TaskRequirements(
                taskCategory = if (mediaType == GenerationMediaType.IMAGE) "IMAGE" else "VIDEO",
                requestedProviderId = request.providerId,
                requestedResolution = request.requestedResolution.id,
                requestedDurationSeconds = request.durationSeconds,
                requiresReferenceImageSupport = request.characterReferenceUri != null ||
                    request.environmentReferenceUri != null ||
                    request.sceneReferenceUri != null
            )
        )

        if (!routing.isAllowedToExecute) {
            return@withContext Result.failure(
                IllegalStateException(
                    routing.blockedReason ?: "Selected provider '${request.providerId}' is not ready (${routing.verifiedStatus})."
                )
            )
        }

        if ((routing.estimatedUnitCostUsd ?: 0.0) > 0.0 && !request.userConfirmedPaidOperation) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Paid/quota operation requires explicit user approval before calling ${request.providerId} (est. $${"%.3f".format(routing.estimatedUnitCostUsd)})."
                )
            )
        }

        // Integrate Phase 14 Character DNA & Reference support check
        var characterSummaryText: String? = null
        var characterNameText: String? = null
        var effectiveCharRefUri: String? = request.characterReferenceUri
        val consistencyNotes = mutableListOf<String>()

        val requestedCharacterId = request.characterId
        if (!requestedCharacterId.isNullOrBlank()) {
            val pack = characterEngine.buildConsistencyPromptPack(
                projectId = request.projectId,
                characterId = requestedCharacterId,
                sceneNumber = request.sceneNumber,
                targetProviderId = request.providerId
            )
            characterNameText = pack.characterName
            characterSummaryText = pack.compiledConsistencyPrompt
            consistencyNotes += pack.warnings
            if (pack.attachedReferenceUris.isEmpty() && effectiveCharRefUri.isNullOrBlank() && !request.userConfirmedWithoutCharacterRefs) {
                return@withContext Result.failure(
                    IllegalStateException(
                        "Character '${pack.characterName}' has no approved reference image attached for '${request.providerId}'. Add a reference image or set userConfirmedWithoutCharacterRefs=true."
                    )
                )
            }
            if (effectiveCharRefUri.isNullOrBlank() && pack.providerSupportsReferences) {
                effectiveCharRefUri = pack.attachedReferenceUris.firstOrNull()
            }
            if (!pack.providerSupportsReferences && !effectiveCharRefUri.isNullOrBlank()) {
                effectiveCharRefUri = null // Never pass ref images to providers that do not support them!
                consistencyNotes += "Reference URI withheld because provider does not support reference image conditioning."
            }
        }

        // Resolve Style Preset
        val preset = request.stylePresetId?.let { id ->
            presetDao.getPresetsForProject(request.projectId).find { it.presetId == id }
        }
        val styleLabel = preset?.name ?: "Photorealistic Cinema"
        val cinematographyDirective = buildString {
            append("${request.cameraShot.label} (${request.cameraShot.promptToken}); ")
            append("Motion: ${request.cameraMovement.label} (${request.cameraMovement.promptToken}); ")
            append("Lighting: ${request.lighting.label} (${request.lighting.promptToken})")
            if (preset != null) {
                append("; Look: ${preset.colorPaletteDirective}; ${preset.lightingDirective}")
            }
        }

        val combinedNegatives = listOfNotNull(
            request.negativePrompt?.takeIf { it.isNotBlank() },
            preset?.negativeDirectives?.takeIf { it.isNotBlank() }
        ).joinToString(", ").takeIf { it.isNotBlank() }

        val fullPrompt = buildString {
            append(request.prompt.trim())
            if (!request.environmentReferenceUri.isNullOrBlank()) {
                append("\n[Environment Reference Attached: ${request.environmentReferenceUri}]")
            }
            if (!request.sceneReferenceUri.isNullOrBlank()) {
                append("\n[Scene Reference Attached: ${request.sceneReferenceUri}]")
            }
            if (!characterSummaryText.isNullOrBlank()) {
                append("\n$characterSummaryText")
            }
        }

        val adapter = providerRegistry.getAdapter(request.providerId)
        val genResult = if (mediaType == GenerationMediaType.IMAGE) {
            val effectiveRef = effectiveCharRefUri ?: request.environmentReferenceUri ?: request.sceneReferenceUri
            val imgReq = com.example.data.models.ImageGenerationRequest(
                projectId = request.projectId,
                sceneId = request.sceneNumber?.let { "scene-$it" },
                prompt = fullPrompt,
                negativePrompt = combinedNegatives,
                referenceImageUri = if (request.mode == GenerationMode.IMAGE_TO_IMAGE || routing.supportsReferenceImages) effectiveRef else null,
                characterId = request.characterId,
                characterName = characterNameText,
                characterVisualSummary = characterSummaryText,
                aspectRatio = request.aspectRatio,
                resolution = request.requestedResolution.id,
                visualStyle = styleLabel,
                lightingAndCamera = cinematographyDirective
            )
            adapter.generateImage(context, imgReq)
        } else {
            val firstFrame = if (request.mode == GenerationMode.IMAGE_TO_VIDEO) {
                effectiveCharRefUri ?: request.sceneReferenceUri ?: request.environmentReferenceUri
            } else null
            val vidReq = com.example.data.models.VideoGenerationRequest(
                projectId = request.projectId,
                sceneId = request.sceneNumber?.let { "scene-$it" },
                prompt = fullPrompt,
                firstFrameUri = firstFrame,
                characterId = request.characterId,
                characterName = characterNameText,
                characterVisualSummary = characterSummaryText,
                cameraMovement = "${request.cameraShot.label} • ${request.cameraMovement.label}",
                motionDescription = request.cameraMovement.promptToken,
                lightingAndAtmosphere = cinematographyDirective,
                durationSeconds = request.durationSeconds,
                aspectRatio = request.aspectRatio,
                resolution = request.requestedResolution.id
            )
            adapter.generateVideo(context, vidReq)
        }

        return@withContext when (genResult) {
            is com.example.data.models.ProviderGenerationResult.Success -> {
                val inspected = realismAndEnhancementEngine.inspectAssetFile(genResult.assetUri, mediaType)
                val isNativeMatchingRequest = inspected.width >= request.requestedResolution.targetWidth &&
                    inspected.height >= request.requestedResolution.targetHeight
                val actualLabel = "${inspected.width}x${inspected.height}" +
                    if (request.requestedResolution == ProductionResolutionOption.RES_4K && !isNativeMatchingRequest) {
                        " (Actual Output — NOT Native 4K)"
                    } else ""

                val assetId = "p13-${mediaType.name.lowercase()}-${UUID.randomUUID().toString().take(8)}"
                assetDao.insertAsset(
                    GeneratedAssetEntity(
                        assetId = assetId,
                        projectId = request.projectId,
                        sceneId = request.sceneNumber?.let { "scene-$it" },
                        sceneNumber = request.sceneNumber,
                        shotNumber = null,
                        title = "${request.cameraShot.label} • $styleLabel",
                        mediaType = mediaType.name,
                        assetUri = genResult.assetUri,
                        thumbnailUri = genResult.thumbnailUri ?: genResult.assetUri,
                        providerName = adapter.provider.name,
                        prompt = fullPrompt,
                        aspectRatio = request.aspectRatio,
                        resolution = actualLabel,
                        durationSeconds = genResult.durationSeconds,
                        createdAt = System.currentTimeMillis(),
                        isApproved = false,
                        fileSizeBytes = 0L
                    )
                )

                val version = VisualAssetVersionEntity(
                    versionId = "ver-${UUID.randomUUID().toString().take(8)}",
                    assetId = assetId,
                    projectId = request.projectId,
                    sceneNumber = request.sceneNumber,
                    versionNumber = 1,
                    parentVersionId = null,
                    mediaType = mediaType.name,
                    fileUri = genResult.assetUri,
                    thumbnailUri = genResult.thumbnailUri ?: genResult.assetUri,
                    originalAssetUri = genResult.assetUri,
                    providerId = request.providerId,
                    promptUsed = fullPrompt,
                    nativeWidth = inspected.width,
                    nativeHeight = inspected.height,
                    outputWidth = inspected.width,
                    outputHeight = inspected.height,
                    nativeResolutionLabel = "${inspected.width}x${inspected.height}",
                    outputResolutionLabel = actualLabel,
                    isNativeResolution = isNativeMatchingRequest,
                    isUpscaled = false,
                    upscaleMethod = null,
                    enhancementOperationsJson = "Original Render",
                    approvalStatus = "PENDING",
                    regenerationNotes = (listOf(genResult.details) + consistencyNotes).joinToString(" | ")
                )
                versionDao.upsertVersion(version)
                Result.success(version)
            }
            is com.example.data.models.ProviderGenerationResult.Error -> {
                Result.failure(IllegalStateException(genResult.errorMessage))
            }
            is com.example.data.models.ProviderGenerationResult.AsyncQueued -> {
                Result.failure(IllegalStateException(genResult.message))
            }
        }
    }

    /**
     * Module 10: Version Control & Regeneration Protection.
     * Prevents accidental overwrite of APPROVED assets unless `confirmOverwriteApproved = true`.
     */
    suspend fun approveAssetVersion(versionId: String): Result<VisualAssetVersionEntity> = withContext(Dispatchers.IO) {
        val ver = versionDao.getVersionById(versionId)
            ?: return@withContext Result.failure(IllegalArgumentException("Asset version not found."))
        val updated = ver.copy(approvalStatus = "APPROVED")
        versionDao.upsertVersion(updated)
        assetDao.setAssetApproved(ver.assetId, true)
        Result.success(updated)
    }

    suspend fun rejectAssetVersion(
        versionId: String,
        rejectionReason: String
    ): Result<VisualAssetVersionEntity> = withContext(Dispatchers.IO) {
        val ver = versionDao.getVersionById(versionId)
            ?: return@withContext Result.failure(IllegalArgumentException("Asset version not found."))
        val updated = ver.copy(
            approvalStatus = "REJECTED",
            regenerationNotes = "${ver.regenerationNotes} | Rejected: $rejectionReason"
        )
        versionDao.upsertVersion(updated)
        assetDao.setAssetApproved(ver.assetId, false)
        Result.success(updated)
    }

    suspend fun regenerateSceneAsset(
        previousVersion: VisualAssetVersionEntity,
        newRequest: VisualProductionRequest,
        regenerationNotes: String,
        confirmOverwriteApproved: Boolean = false
    ): Result<VisualAssetVersionEntity> = withContext(Dispatchers.IO) {
        if (previousVersion.approvalStatus == "APPROVED" && !confirmOverwriteApproved) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Version v${previousVersion.versionNumber} is APPROVED. Explicit confirmation (confirmOverwriteApproved=true) is required to supersede an approved asset."
                )
            )
        }
        val freshResult = executeVisualProduction(newRequest)
        freshResult.map { created ->
            val allForAsset = versionDao.getVersionsForAsset(previousVersion.assetId)
            val nextNum = (allForAsset.maxOfOrNull { it.versionNumber } ?: previousVersion.versionNumber) + 1
            val linked = created.copy(
                assetId = previousVersion.assetId,
                versionNumber = nextNum,
                parentVersionId = previousVersion.versionId,
                originalAssetUri = previousVersion.originalAssetUri,
                regenerationNotes = regenerationNotes.ifBlank { "Regenerated take v$nextNum" }
            )
            versionDao.upsertVersion(linked)
            linked
        }
    }

    suspend fun restorePreviousVersion(
        targetVersionId: String,
        confirmOverwriteApproved: Boolean = false
    ): Result<VisualAssetVersionEntity> = withContext(Dispatchers.IO) {
        val target = versionDao.getVersionById(targetVersionId)
            ?: return@withContext Result.failure(IllegalArgumentException("Target version not found."))
        val allVersions = versionDao.getVersionsForAsset(target.assetId)
        val currentlyApproved = allVersions.any { it.approvalStatus == "APPROVED" && it.versionId != targetVersionId }
        if (currentlyApproved && !confirmOverwriteApproved) {
            return@withContext Result.failure(
                IllegalStateException("Another version is currently APPROVED. Confirm overwrite before restoring v${target.versionNumber}.")
            )
        }
        val nextNum = (allVersions.maxOfOrNull { it.versionNumber } ?: target.versionNumber) + 1
        val restored = target.copy(
            versionId = "ver-${UUID.randomUUID().toString().take(8)}",
            versionNumber = nextNum,
            parentVersionId = target.versionId,
            approvalStatus = "RESTORED",
            regenerationNotes = "Restored from v${target.versionNumber} (${target.regenerationNotes})",
            createdAt = System.currentTimeMillis()
        )
        versionDao.upsertVersion(restored)
        Result.success(restored)
    }
}
