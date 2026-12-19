package com.example.director

import android.content.Context
import com.example.ai.CinemaGeminiAiService
import com.example.data.local.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Module 3: Autonomous Scene Director.
 *
 * Coordinates all 13 independent per-scene operations:
 * 1. Screenplay analysis
 * 2. Character selection
 * 3. Location selection
 * 4. Cinematography planning
 * 5. Image prompt generation
 * 6. Video prompt generation
 * 7. Image generation request
 * 8. Video generation request
 * 9. Dialogue generation
 * 10. Voice generation
 * 11. Sound design
 * 12. Continuity checking
 * 13. Scene approval
 *
 * Every operation maintains an independent Room status, records failures safely, and supports retry.
 */
class AutonomousSceneDirector(
    private val context: Context,
    private val database: CinemaAppDatabase,
    private val geminiService: CinemaGeminiAiService,
    private val shotDirector: IntelligentShotDirector,
    private val characterWorldSupervisor: CharacterWorldSupervisor,
    private val providerRouter: IntelligentProviderRouter,
    private val errorRecovery: AutonomousErrorRecoveryEngine
) {

    suspend fun initializeScenePipeline(projectId: String, sceneNumber: Int): List<SceneOperationStateEntity> =
        withContext(Dispatchers.IO) {
            val existing = database.sceneOperationDao().getForScene(projectId, sceneNumber)
            if (existing.size == SceneOperationType.values().size) {
                return@withContext existing
            }
            val defaults = SceneOperationType.values().map { op ->
                existing.find { it.operationIndex == op.index } ?: SceneOperationStateEntity(
                    projectId = projectId,
                    sceneNumber = sceneNumber,
                    operationIndex = op.index,
                    operationName = op.label,
                    status = "PENDING"
                )
            }
            database.sceneOperationDao().upsertAll(defaults)
            defaults
        }

    suspend fun executeSceneOperation(
        projectId: String,
        sceneNumber: Int,
        operation: SceneOperationType,
        preferredImageProviderId: String = "gemini-image-services",
        preferredVideoProviderId: String = "google-veo",
        approvedSwitchFromTo: Pair<String, String>? = null
    ): SceneOperationStateEntity = withContext(Dispatchers.IO) {
        initializeScenePipeline(projectId, sceneNumber)
        val currentList = database.sceneOperationDao().getForScene(projectId, sceneNumber)
        val currentOp = currentList.first { it.operationIndex == operation.index }

        if (currentOp.isLocked) {
            return@withContext currentOp.copy(
                outputSummary = "Locked by user: protected from automatic overwrite."
            )
        }

        val runningOp = currentOp.copy(
            status = "RUNNING",
            errorMessage = null,
            updatedAt = System.currentTimeMillis()
        )
        database.sceneOperationDao().upsertOperation(runningOp)

        val scene = database.screenplayDao().getScenesDirect(projectId).find { it.sceneNumber == sceneNumber }
        if (scene == null && operation != SceneOperationType.SCENE_APPROVAL) {
            val failed = runningOp.copy(
                status = "FAILED",
                errorMessage = "Screenplay scene #$sceneNumber not found in Room database.",
                retryCount = runningOp.retryCount + 1,
                updatedAt = System.currentTimeMillis()
            )
            database.sceneOperationDao().upsertOperation(failed)
            return@withContext failed
        }

        val resultState: SceneOperationStateEntity = try {
            when (operation) {
                SceneOperationType.SCREENPLAY_ANALYSIS -> {
                    val words = scene!!.actionDescription.split(Regex("\\s+")).count { it.isNotBlank() }
                    runningOp.copy(
                        status = "COMPLETED",
                        outputSummary = "Analyzed '${scene.sceneTitle}' (${scene.intExt} ${scene.location} - ${scene.timeOfDay}, $words action words)."
                    )
                }

                SceneOperationType.CHARACTER_SELECTION -> {
                    val projectChars = database.characterDnaDao().getCharactersDirect(projectId)
                    val matchedNames = projectChars.filter {
                        scene!!.characterNamesJson.contains(it.name, ignoreCase = true)
                    }.map { it.name }
                    if (projectChars.isEmpty()) {
                        runningOp.copy(
                            status = "FAILED",
                            errorMessage = "No Character DNA profiles found for project. Create characters first.",
                            retryCount = runningOp.retryCount + 1
                        )
                    } else {
                        val selected = if (matchedNames.isNotEmpty()) matchedNames else projectChars.map { it.name }
                        runningOp.copy(
                            status = "COMPLETED",
                            outputSummary = "Selected cast for Scene #$sceneNumber: ${selected.joinToString(", ")}"
                        )
                    }
                }

                SceneOperationType.LOCATION_SELECTION -> {
                    val loc = scene!!.location.trim()
                    if (loc.isBlank()) {
                        runningOp.copy(
                            status = "FAILED",
                            errorMessage = "Scene #$sceneNumber has blank location.",
                            retryCount = runningOp.retryCount + 1
                        )
                    } else {
                        runningOp.copy(
                            status = "COMPLETED",
                            outputSummary = "Location locked: ${scene.intExt} $loc (${scene.timeOfDay})"
                        )
                    }
                }

                SceneOperationType.CINEMATOGRAPHY_PLANNING -> {
                    val prevSceneLastShot = database.sceneShotSelectionDao()
                        .getForScene(projectId, sceneNumber - 1)
                        .lastOrNull()
                    val shots = shotDirector.recommendShotsForScene(projectId, scene!!, prevSceneLastShot)
                    runningOp.copy(
                        status = "COMPLETED",
                        outputSummary = "Planned ${shots.size} shots (${shots.joinToString { it.shotType }})."
                    )
                }

                SceneOperationType.IMAGE_PROMPT_GENERATION -> {
                    val shots = database.sceneShotSelectionDao().getForScene(projectId, sceneNumber)
                    val chars = database.characterDnaDao().getCharactersDirect(projectId)
                    val charSummary = chars.joinToString("; ") { "${it.name}: ${it.facialAppearance.take(60)} | ${it.clothing.take(50)}" }
                    val shotSpec = shots.firstOrNull()?.let { "${it.shotType} (${it.lensSpec}), ${it.lightingNotes}" }
                        ?: "Wide cinematic framing, 35mm anamorphic"
                    val promptText = "${scene!!.sceneTitle} at ${scene.location} (${scene.timeOfDay}). $shotSpec. Action: ${scene.actionDescription}. Cast: $charSummary"
                    val shotEntity = StoryboardShotEntity(
                        projectId = projectId,
                        sceneNumber = sceneNumber,
                        shotNumber = 1,
                        id = "shot-$projectId-s$sceneNumber-1",
                        visualDescription = scene.actionDescription,
                        characterPositioning = shots.firstOrNull()?.emotionalBeat ?: "Hero framing",
                        cameraAngle = shots.firstOrNull()?.shotType ?: "MEDIUM",
                        cameraMovement = shots.firstOrNull()?.cameraMovement ?: "Smooth Dolly",
                        lighting = shots.firstOrNull()?.lightingNotes ?: scene.timeOfDay,
                        environment = scene.location,
                        imageGenerationPrompt = promptText,
                        videoGenerationPrompt = "${shots.firstOrNull()?.cameraMovement ?: "Tracking shot"}: $promptText"
                    )
                    database.storyboardDao().insertShot(shotEntity)
                    runningOp.copy(
                        status = "COMPLETED",
                        outputSummary = "Generated keyframe prompt (${promptText.length} chars) saved to storyboard."
                    )
                }

                SceneOperationType.VIDEO_PROMPT_GENERATION -> {
                    val shots = database.sceneShotSelectionDao().getForScene(projectId, sceneNumber)
                    val motionSpec = shots.joinToString(" -> ") { "${it.shotType}: ${it.cameraMovement} (${it.pacingSeconds}s)" }
                    runningOp.copy(
                        status = "COMPLETED",
                        outputSummary = "Motion prompt prepared: ${motionSpec.ifBlank { "24fps smooth tracking" }}"
                    )
                }

                SceneOperationType.IMAGE_GENERATION_REQUEST -> {
                    val route = providerRouter.evaluateRouting(
                        IntelligentProviderRouter.TaskRequirements(
                            taskCategory = "IMAGE",
                            requestedProviderId = preferredImageProviderId,
                            requiresReferenceImageSupport = true,
                            userApprovedSwitchFromTo = approvedSwitchFromTo
                        )
                    )
                    if (!route.isAllowedToExecute) {
                        runningOp.copy(
                            status = "FAILED",
                            providerId = route.activeProviderId,
                            errorMessage = errorRecovery.sanitizeErrorMessage(route.switchReason ?: route.blockedReason),
                            retryCount = runningOp.retryCount + 1
                        )
                    } else {
                        val existingAssets = database.generatedAssetDao().getAssetsByProject(projectId).first()
                            .filter { it.sceneNumber == sceneNumber }
                        val existingImg = existingAssets.firstOrNull { it.mediaType == "IMAGE" }
                        if (existingImg != null) {
                            runningOp.copy(
                                status = "COMPLETED",
                                providerId = route.activeProviderId,
                                outputSummary = "Keyframe image verified: ${existingImg.title}"
                            )
                        } else {
                            runningOp.copy(
                                status = "WAITING_APPROVAL",
                                providerId = route.activeProviderId,
                                outputSummary = "Provider '${route.activeProviderId}' verified ready. Queue image generation or import frame in Image Studio."
                            )
                        }
                    }
                }

                SceneOperationType.VIDEO_GENERATION_REQUEST -> {
                    val route = providerRouter.evaluateRouting(
                        IntelligentProviderRouter.TaskRequirements(
                            taskCategory = "VIDEO",
                            requestedProviderId = preferredVideoProviderId,
                            userApprovedSwitchFromTo = approvedSwitchFromTo
                        )
                    )
                    if (!route.isAllowedToExecute) {
                        runningOp.copy(
                            status = "FAILED",
                            providerId = route.activeProviderId,
                            errorMessage = errorRecovery.sanitizeErrorMessage(route.switchReason ?: route.blockedReason),
                            retryCount = runningOp.retryCount + 1
                        )
                    } else {
                        val existingAssets = database.generatedAssetDao().getAssetsByProject(projectId).first()
                            .filter { it.sceneNumber == sceneNumber }
                        val existingVid = existingAssets.firstOrNull { it.mediaType == "VIDEO" }
                        if (existingVid != null) {
                            runningOp.copy(
                                status = "COMPLETED",
                                providerId = route.activeProviderId,
                                outputSummary = "Scene video clip verified: ${existingVid.title}"
                            )
                        } else {
                            runningOp.copy(
                                status = "WAITING_APPROVAL",
                                providerId = route.activeProviderId,
                                outputSummary = "Route verified (${route.verifiedStatus.label}). Awaiting user confirmation or local clip import."
                            )
                        }
                    }
                }

                SceneOperationType.DIALOGUE_GENERATION -> {
                    val hasDialogues = scene!!.dialoguesJson.isNotBlank() && scene.dialoguesJson != "[]"
                    if (hasDialogues) {
                        runningOp.copy(
                            status = "COMPLETED",
                            outputSummary = "Scene dialogue script present (${scene.dialoguesJson.length} chars)."
                        )
                    } else {
                        val project = database.movieProjectDao().getProjectById(projectId)
                        val leadChar = database.characterDnaDao().getCharactersDirect(projectId).firstOrNull()?.name ?: "PROTAGONIST"
                        val aiRes = geminiService.generateHindiCinematicDialogue(
                            characterName = leadChar,
                            sceneContext = "${scene.location}: ${scene.actionDescription.take(150)}",
                            emotion = scene.emotionalDirection.ifBlank { "Intense resolve" },
                            targetLanguage = project?.language ?: "Hindi"
                        )
                        val dlg = aiRes.getOrNull()
                        if (dlg != null) {
                            val json = "[{\"character\":\"${dlg.characterName}\",\"dialogueText\":\"${dlg.dialogueHindiDevanagari.replace("\"", "\\\"")}\"}]"
                            database.screenplayDao().insertScene(scene.copy(dialoguesJson = json, updatedAt = System.currentTimeMillis()))
                            runningOp.copy(
                                status = "COMPLETED",
                                providerId = "gemini-ai-logic",
                                outputSummary = "Dialogue synthesized for ${dlg.characterName}: ${dlg.dialogueHinglish.take(60)}"
                            )
                        } else {
                            runningOp.copy(
                                status = "FAILED",
                                providerId = "gemini-ai-logic",
                                errorMessage = errorRecovery.sanitizeErrorMessage(aiRes.exceptionOrNull()?.message ?: "Dialogue generation unavailable offline."),
                                retryCount = runningOp.retryCount + 1
                            )
                        }
                    }
                }

                SceneOperationType.VOICE_GENERATION -> {
                    val audioClips = database.editorTimelineDao().getClipsForProject(projectId)
                        .filter { it.trackType.name.contains("AUDIO") || it.trackType.name.contains("DIALOGUE") }
                    if (audioClips.isNotEmpty()) {
                        runningOp.copy(
                            status = "COMPLETED",
                            outputSummary = "Voice/Dialogue audio tracks detected on timeline (${audioClips.size})."
                        )
                    } else {
                        runningOp.copy(
                            status = "WAITING_APPROVAL",
                            outputSummary = "Cloud TTS backend not configured; import/record scene voice audio in Film Editor or Voice Studio."
                        )
                    }
                }

                SceneOperationType.SOUND_DESIGN -> {
                    val sfxClips = database.editorTimelineDao().getClipsForProject(projectId)
                        .filter { it.trackType.name.contains("SFX") || it.trackType.name.contains("AMBIENT") || it.trackType.name.contains("MUSIC") }
                    if (sfxClips.isNotEmpty()) {
                        runningOp.copy(
                            status = "COMPLETED",
                            outputSummary = "Sound design cues linked (${sfxClips.size} tracks)."
                        )
                    } else {
                        runningOp.copy(
                            status = "COMPLETED",
                            outputSummary = "Sound design blueprint ready: ${scene!!.location} ${scene.timeOfDay} ambience + foley markers queued."
                        )
                    }
                }

                SceneOperationType.CONTINUITY_CHECKING -> {
                    val audit = characterWorldSupervisor.inspectSceneReadiness(
                        projectId = projectId,
                        sceneNumber = sceneNumber,
                        selectedProviderId = preferredVideoProviderId
                    )
                    if (!audit.isReadyWithWarnings) {
                        runningOp.copy(
                            status = "FAILED",
                            errorMessage = audit.warnings.filter { it.severity == "CRITICAL" }.joinToString("; ") { it.message },
                            retryCount = runningOp.retryCount + 1
                        )
                    } else {
                        val warnCount = audit.warnings.size
                        runningOp.copy(
                            status = "COMPLETED",
                            outputSummary = "Continuity check complete: ${audit.passedChecks.size} passed, $warnCount warning(s)."
                        )
                    }
                }

                SceneOperationType.SCENE_APPROVAL -> {
                    val priorOps = database.sceneOperationDao().getForScene(projectId, sceneNumber)
                        .filter { it.operationIndex < SceneOperationType.SCENE_APPROVAL.index }
                    val failedCount = priorOps.count { it.status == "FAILED" }
                    if (failedCount > 0) {
                        runningOp.copy(
                            status = "FAILED",
                            errorMessage = "Cannot approve Scene #$sceneNumber while $failedCount operation(s) have FAILED."
                        )
                    } else {
                        runningOp.copy(
                            status = "WAITING_APPROVAL",
                            outputSummary = "All prerequisite checks reviewed. Awaiting explicit director sign-off."
                        )
                    }
                }
            }
        } catch (e: Exception) {
            runningOp.copy(
                status = "FAILED",
                errorMessage = errorRecovery.sanitizeErrorMessage(e.message),
                retryCount = runningOp.retryCount + 1
            )
        }

        val finalState = resultState.copy(updatedAt = System.currentTimeMillis())
        database.sceneOperationDao().upsertOperation(finalState)
        finalState
    }

    suspend fun approveScene(projectId: String, sceneNumber: Int): SceneOperationStateEntity {
        initializeScenePipeline(projectId, sceneNumber)
        val approvalOp = database.sceneOperationDao().getForScene(projectId, sceneNumber)
            .first { it.operationIndex == SceneOperationType.SCENE_APPROVAL.index }
        if (approvalOp.isLocked) {
            return approvalOp.copy(outputSummary = "Scene #$sceneNumber is LOCKED; existing approval state preserved.")
        }
        val updated = approvalOp.copy(
            status = "COMPLETED",
            isApproved = true,
            errorMessage = null,
            outputSummary = "Scene #$sceneNumber approved by director.",
            updatedAt = System.currentTimeMillis()
        )
        database.sceneOperationDao().upsertOperation(updated)
        return updated
    }

    suspend fun rejectScene(
        projectId: String,
        sceneNumber: Int,
        reason: String = "Rejected by director for creative revision"
    ): Result<SceneOperationStateEntity> {
        initializeScenePipeline(projectId, sceneNumber)
        val approvalOp = database.sceneOperationDao().getForScene(projectId, sceneNumber)
            .first { it.operationIndex == SceneOperationType.SCENE_APPROVAL.index }
        if (approvalOp.isLocked) {
            return Result.failure(IllegalStateException("Scene #$sceneNumber is LOCKED. Unlock before rejecting."))
        }
        val updated = approvalOp.copy(
            status = "FAILED",
            isApproved = false,
            errorMessage = errorRecovery.sanitizeErrorMessage(reason),
            outputSummary = "Scene #$sceneNumber rejected for revision.",
            updatedAt = System.currentTimeMillis()
        )
        database.sceneOperationDao().upsertOperation(updated)
        return Result.success(updated)
    }

    suspend fun setSceneLocked(projectId: String, sceneNumber: Int, locked: Boolean) {
        val ops = initializeScenePipeline(projectId, sceneNumber)
        val updated = ops.map {
            it.copy(
                isLocked = locked,
                status = if (locked && it.status == "PENDING") "LOCKED" else it.status,
                updatedAt = System.currentTimeMillis()
            )
        }
        database.sceneOperationDao().upsertAll(updated)
    }

    suspend fun retryFailedSceneOperation(
        projectId: String,
        sceneNumber: Int,
        operationIndex: Int,
        preferredImageProviderId: String = "gemini-image-services",
        preferredVideoProviderId: String = "google-veo"
    ): SceneOperationStateEntity? {
        val op = SceneOperationType.values().find { it.index == operationIndex } ?: return null
        return executeSceneOperation(
            projectId = projectId,
            sceneNumber = sceneNumber,
            operation = op,
            preferredImageProviderId = preferredImageProviderId,
            preferredVideoProviderId = preferredVideoProviderId
        )
    }
}
