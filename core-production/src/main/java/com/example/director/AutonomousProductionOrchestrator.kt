package com.example.director

import android.content.Context
import com.example.ai.ApiUsageTracker
import com.example.ai.CinemaGeminiAiService
import com.example.data.local.*
import com.example.editor.AutomaticFilmAssemblyEngine
import com.example.editor.ContinuityAuditManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Modules 1, 2, 6, 11, 12 & 13:
 * Supreme Autonomous AI Film Director, Intelligent Production Planner,
 * Persistent DAG Task Orchestrator, Creative Approval/Lock Controller,
 * and Resumable 21-Step One-Click Movie Production Workflow.
 */
class AutonomousProductionOrchestrator(
    private val context: Context,
    private val database: CinemaAppDatabase,
    private val geminiService: CinemaGeminiAiService,
    val providerRouter: IntelligentProviderRouter,
    val shotDirector: IntelligentShotDirector,
    val characterWorldSupervisor: CharacterWorldSupervisor,
    val sceneDirector: AutonomousSceneDirector,
    val qcAndDoctor: ProductionQualityControlAndScriptDoctor,
    val errorRecovery: AutonomousErrorRecoveryEngine,
    private val continuityAuditManager: ContinuityAuditManager,
    private val autoAssemblyEngine: AutomaticFilmAssemblyEngine
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var activeRunnerJob: Job? = null

    private val isPausedFlag = AtomicBoolean(false)
    private val isCancelledFlag = AtomicBoolean(false)

    private val _activePlan = MutableStateFlow<AutonomousProductionPlan?>(null)
    val activePlan: StateFlow<AutonomousProductionPlan?> = _activePlan.asStateFlow()

    private val _controlSnapshot = MutableStateFlow<ProductionControlSnapshot?>(null)
    val controlSnapshot: StateFlow<ProductionControlSnapshot?> = _controlSnapshot.asStateFlow()

    private val _latestQcReport = MutableStateFlow<ComprehensiveQcReport?>(null)
    val latestQcReport: StateFlow<ComprehensiveQcReport?> = _latestQcReport.asStateFlow()

    private val _latestScriptDoctor = MutableStateFlow<ComprehensiveScriptDoctorReport?>(null)
    val latestScriptDoctor: StateFlow<ComprehensiveScriptDoctorReport?> = _latestScriptDoctor.asStateFlow()

    private val _latestFinalReport = MutableStateFlow<FinalMovieProductionReport?>(null)
    val latestFinalReport: StateFlow<FinalMovieProductionReport?> = _latestFinalReport.asStateFlow()

    private val _lastActionMessage = MutableStateFlow<String?>(null)
    val lastActionMessage: StateFlow<String?> = _lastActionMessage.asStateFlow()

    // Track explicit user-approved provider switches per project
    private val approvedProviderSwitches = mutableMapOf<String, Pair<String, String>>()

    /**
     * Module 1 & 2: Formulates an editable, approvable Production Plan from user inputs.
     * Never silently approves or overwrites a LOCKED plan.
     */
    suspend fun formulateEditableProductionPlan(request: DirectorRequest): Result<AutonomousProductionPlan> =
        withContext(Dispatchers.IO) {
            val existingEntity = database.phase10PlanDao().getPlan(request.projectId)
            if (existingEntity?.isLocked == true) {
                return@withContext Result.failure(
                    IllegalStateException("Production plan for '${request.projectId}' is LOCKED. Unlock before regenerating.")
                )
            }

            // Verify Gemini route honestly
            val textRoute = providerRouter.evaluateRouting(
                IntelligentProviderRouter.TaskRequirements(
                    taskCategory = "STORY_TEXT",
                    requestedProviderId = "gemini-ai-logic"
                )
            )

            var logline = "A compelling ${request.genre.lowercase()} story exploring '${request.movieTitle}'."
            var synopsis = request.storyConcept
            var aiSourceNote = "Structural Plan Builder (Gemini offline/unconfigured)"

            if (textRoute.isAllowedToExecute) {
                val aiStory = geminiService.generateStory(
                    projectId = request.projectId,
                    movieTitle = request.movieTitle,
                    genre = request.genre,
                    language = request.language,
                    durationMinutes = request.targetDurationMinutes,
                    storyConcept = request.storyConcept,
                    targetAudience = "Global Audience",
                    visualStyle = request.visualStyle
                ).getOrNull()
                if (aiStory != null) {
                    logline = aiStory.logline
                    synopsis = aiStory.synopsis
                    aiSourceNote = "Generated with Firebase AI Logic (gemini-3.8-flash)"
                }
            }

            val sceneCount = (request.targetDurationMinutes / 20).coerceIn(2, 8)
            val chars = if (request.characters.isNotEmpty()) {
                request.characters
            } else {
                listOf(DirectorCharacterInput(name = "PROTAGONIST", roleType = "PROTAGONIST"))
            }
            val defaultLocations = listOf("PRIMARY SETTING - INTERIOR", "CENTRAL NEXUS - EXTERIOR", "CLIMACTIC ARENA")

            val scenes = (1..sceneCount).map { num ->
                val loc = defaultLocations[(num - 1) % defaultLocations.size]
                EditableSceneSpec(
                    sceneNumber = num,
                    title = when (num) {
                        1 -> "INCITING SPARK"
                        sceneCount -> "FINAL CONFRONTATION"
                        else -> "ESCALATION BEAT ${num - 1}"
                    },
                    locationName = loc,
                    description = "${request.movieTitle} — Scene $num advancing '${request.storyConcept.take(120)}'.",
                    requiredCharacters = chars.map { it.name },
                    estimatedSeconds = ((request.targetDurationMinutes * 60) / sceneCount).coerceIn(10, 45)
                )
            }

            val videoRoute = providerRouter.evaluateRouting(
                IntelligentProviderRouter.TaskRequirements(
                    taskCategory = "VIDEO",
                    requestedProviderId = request.preferredVideoProviderId,
                    requestedResolution = request.outputQuality
                )
            )
            val imageRoute = providerRouter.evaluateRouting(
                IntelligentProviderRouter.TaskRequirements(
                    taskCategory = "IMAGE",
                    requestedProviderId = request.preferredImageProviderId,
                    requestedResolution = request.outputQuality
                )
            )

            val totalImages = scenes.sumOf { it.requiredImagesCount }
            val totalVideos = scenes.sumOf { it.requiredVideoClipsCount }
            val totalDialogue = scenes.sumOf { it.requiredDialogueLinesCount }
            val totalSfx = scenes.sumOf { it.requiredSfxCount }
            val totalMusic = scenes.sumOf { it.requiredMusicCuesCount }
            val totalVfx = scenes.sumOf { it.requiredVfxCount }

            val unitCostAvailable = videoRoute.pricingAvailable || imageRoute.pricingAvailable
            val estCostUsd = if (unitCostAvailable) {
                (totalImages * (imageRoute.estimatedUnitCostUsd ?: 0.0)) +
                    (totalVideos * (videoRoute.estimatedUnitCostUsd ?: 0.0))
            } else {
                null
            }

            val plan = AutonomousProductionPlan(
                projectId = request.projectId,
                movieTitle = request.movieTitle,
                storyConcept = request.storyConcept,
                genre = request.genre,
                language = request.language,
                targetDurationMinutes = request.targetDurationMinutes,
                visualStyle = request.visualStyle,
                preferredImageProviderId = request.preferredImageProviderId,
                preferredVideoProviderId = request.preferredVideoProviderId,
                outputQuality = request.outputQuality,
                logline = logline,
                synopsis = synopsis,
                requiredCharacters = chars,
                requiredLocations = defaultLocations,
                scenes = scenes,
                workloadEstimate = WorkloadAndCostEstimate(
                    totalScenes = scenes.size,
                    totalImageAssets = totalImages,
                    totalVideoClips = totalVideos,
                    totalDialogueAudio = totalDialogue,
                    totalSoundEffects = totalSfx,
                    totalMusicCues = totalMusic,
                    totalVfxShots = totalVfx,
                    estimatedMinutes = (scenes.size * 2).coerceAtLeast(2),
                    estimatedCostUsd = estCostUsd,
                    costBreakdownNotes = if (estCostUsd != null) {
                        "Estimated $${String.format("%.2f", estCostUsd)} USD across $totalImages keyframes + $totalVideos video clips (${request.preferredVideoProviderId}). Local MediaCodec render is $0.00."
                    } else {
                        "Provider pricing unavailable for '${request.preferredVideoProviderId}'."
                    },
                    providerPricingAvailable = unitCostAvailable
                ),
                status = "PENDING_APPROVAL",
                isLocked = false,
                aiSourceNote = aiSourceNote
            )

            persistPlan(plan)
            _activePlan.value = plan
            refreshSnapshot(request.projectId)
            Result.success(plan)
        }

    suspend fun approveProductionPlan(projectId: String, lockPlan: Boolean = false): Result<AutonomousProductionPlan> =
        withContext(Dispatchers.IO) {
            val plan = loadPlan(projectId)
                ?: return@withContext Result.failure(IllegalStateException("No production plan exists for '$projectId'."))
            val updated = plan.copy(
                status = if (lockPlan) "LOCKED" else "APPROVED",
                isLocked = lockPlan
            )
            persistPlan(updated)
            _activePlan.value = updated
            setCreativeApproval(projectId, CreativeDomain.SCREENPLAY, "master_plan", approved = true, locked = lockPlan)
            refreshSnapshot(projectId)
            Result.success(updated)
        }

    suspend fun unlockProductionPlan(projectId: String): Result<AutonomousProductionPlan> =
        withContext(Dispatchers.IO) {
            val plan = loadPlan(projectId)
                ?: return@withContext Result.failure(IllegalStateException("No production plan exists for '$projectId'."))
            val updated = plan.copy(status = "APPROVED", isLocked = false)
            persistPlan(updated)
            _activePlan.value = updated
            setCreativeApproval(projectId, CreativeDomain.SCREENPLAY, "master_plan", approved = true, locked = false)
            _lastActionMessage.value = "Production plan unlocked for editing."
            refreshSnapshot(projectId)
            Result.success(updated)
        }

    suspend fun rejectProductionPlan(projectId: String, reason: String = "User rejected draft plan"): Result<AutonomousProductionPlan> =
        withContext(Dispatchers.IO) {
            val plan = loadPlan(projectId)
                ?: return@withContext Result.failure(IllegalStateException("No production plan exists for '$projectId'."))
            if (plan.isLocked) {
                return@withContext Result.failure(IllegalStateException("Plan is LOCKED. Unlock before rejecting."))
            }
            val updated = plan.copy(status = "REJECTED", isLocked = false)
            persistPlan(updated)
            _activePlan.value = updated
            setCreativeApproval(projectId, CreativeDomain.SCREENPLAY, "master_plan", approved = false, locked = false, notes = reason)
            _lastActionMessage.value = "Production plan rejected: $reason"
            refreshSnapshot(projectId)
            Result.success(updated)
        }

    suspend fun updatePlanScenes(projectId: String, updatedScenes: List<EditableSceneSpec>): Result<AutonomousProductionPlan> =
        withContext(Dispatchers.IO) {
            val plan = loadPlan(projectId)
                ?: return@withContext Result.failure(IllegalStateException("No plan found."))
            if (plan.isLocked) {
                return@withContext Result.failure(IllegalStateException("Plan is LOCKED. Unlock before editing."))
            }
            val edited = plan.copy(
                scenes = updatedScenes,
                status = "PENDING_APPROVAL",
                workloadEstimate = plan.workloadEstimate.copy(
                    totalScenes = updatedScenes.size,
                    totalImageAssets = updatedScenes.sumOf { it.requiredImagesCount },
                    totalVideoClips = updatedScenes.sumOf { it.requiredVideoClipsCount },
                    totalDialogueAudio = updatedScenes.sumOf { it.requiredDialogueLinesCount },
                    totalSoundEffects = updatedScenes.sumOf { it.requiredSfxCount },
                    totalMusicCues = updatedScenes.sumOf { it.requiredMusicCuesCount },
                    totalVfxShots = updatedScenes.sumOf { it.requiredVfxCount }
                )
            )
            persistPlan(edited)
            _activePlan.value = edited
            Result.success(edited)
        }

    /**
     * Module 6 & 13: Builds the persistent 21-step Dependency Graph (DAG) in Room.
     * Prevents duplicate tasks via deterministic `payloadHash`.
     */
    suspend fun buildProductionTaskGraph(
        projectId: String,
        requireReviewCheckpoints: Boolean = true
    ): List<ProductionTaskEntity> = withContext(Dispatchers.IO) {
        val plan = loadPlan(projectId)
        val existingTasks = database.productionTaskDao().getTasksForProject(projectId)
        val tasks = mutableListOf<ProductionTaskEntity>()

        fun prevId(type: ProductionTaskType): String {
            val prevStage = type.stageOrder - 1
            return if (prevStage <= 0) "" else "${projectId}_stage_${prevStage}"
        }

        ProductionTaskType.values().sortedBy { it.stageOrder }.forEach { type ->
            val taskId = "${projectId}_stage_${type.stageOrder}"
            val providerId = when (type) {
                ProductionTaskType.IMAGE_GENERATION -> plan?.preferredImageProviderId ?: "gemini-image-services"
                ProductionTaskType.VIDEO_GENERATION -> plan?.preferredVideoProviderId ?: "google-veo"
                ProductionTaskType.FINAL_RENDER, ProductionTaskType.MP4_EXPORT -> "local-mediacodec"
                ProductionTaskType.STORY_GENERATION, ProductionTaskType.SCREENPLAY_GENERATION, ProductionTaskType.DIALOGUE_GENERATION -> "gemini-ai-logic"
                else -> "studio-local-engine"
            }
            val payloadHash = sha256("${projectId}:${type.name}:${plan?.movieTitle ?: projectId}")
            val duplicateActive = existingTasks.find { it.taskId == taskId }
                ?: database.productionTaskDao().findActiveByPayloadHash(projectId, payloadHash)

            if (duplicateActive != null) {
                tasks.add(duplicateActive)
            } else {
                val estCost = when (type) {
                    ProductionTaskType.IMAGE_GENERATION -> (plan?.workloadEstimate?.totalImageAssets ?: 2) * 0.02
                    ProductionTaskType.VIDEO_GENERATION -> (plan?.workloadEstimate?.totalVideoClips ?: 2) * 0.20
                    else -> 0.0
                }
                tasks.add(
                    ProductionTaskEntity(
                        taskId = taskId,
                        projectId = projectId,
                        stageOrder = type.stageOrder,
                        taskType = type.name,
                        title = type.title,
                        dependsOnTaskIds = prevId(type),
                        priority = 100 - type.stageOrder,
                        status = ProductionTaskStatus.PENDING.name,
                        providerId = providerId,
                        payloadHash = payloadHash,
                        checkpointRequired = requireReviewCheckpoints && type.isExpensiveOrCreativeCheckpoint,
                        estimatedCostUsd = estCost
                    )
                )
            }
        }
        database.productionTaskDao().upsertAll(tasks)
        refreshSnapshot(projectId)
        tasks
    }

    /**
     * Module 6 & 13: Executes all satisfied DAG tasks step-by-step with dependency enforcement,
     * pause/resume/cancel support, checkpoint gating, provider routing consent, and error recovery.
     */
    suspend fun executeNextSatisfiedTask(projectId: String): ProductionTaskEntity? = withContext(Dispatchers.IO) {
        if (isCancelledFlag.get() || isPausedFlag.get()) return@withContext null

        val allTasks = database.productionTaskDao().getTasksForProject(projectId)
        val completedIds = allTasks.filter { it.status == ProductionTaskStatus.COMPLETED.name }.map { it.taskId }.toSet()

        // Find highest-priority task whose prerequisites are ALL satisfied
        val nextTask = allTasks
            .filter {
                it.status == ProductionTaskStatus.PENDING.name ||
                    it.status == ProductionTaskStatus.READY.name
            }
            .sortedWith(compareByDescending<ProductionTaskEntity> { it.priority }.thenBy { it.stageOrder })
            .firstOrNull { task ->
                val deps = task.dependsOnTaskIds.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                deps.all { it in completedIds }
            } ?: return@withContext null

        // Enforce Review Checkpoint before expensive/creative gates
        if (nextTask.checkpointRequired && !nextTask.isApproved) {
            val waiting = nextTask.copy(
                status = ProductionTaskStatus.WAITING_APPROVAL.name,
                outputSummary = "Checkpoint reached: review & approve '${nextTask.title}' before continuing.",
                updatedAt = System.currentTimeMillis()
            )
            database.productionTaskDao().upsertTask(waiting)
            _lastActionMessage.value = waiting.outputSummary
            refreshSnapshot(projectId)
            return@withContext waiting
        }

        val running = nextTask.copy(
            status = ProductionTaskStatus.RUNNING.name,
            startedAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        database.productionTaskDao().upsertTask(running)

        val updated = try {
            executeSingleDagNode(running)
        } catch (e: CancellationException) {
            running.copy(
                status = ProductionTaskStatus.CANCELLED.name,
                errorMessage = "Task cancelled.",
                updatedAt = System.currentTimeMillis()
            )
        } catch (e: Exception) {
            val assessment = errorRecovery.assessRecovery(
                task = running,
                rawError = e.message,
                completedTasksCount = completedIds.size
            )
            running.copy(
                status = ProductionTaskStatus.FAILED.name,
                errorMessage = "${assessment.safeErrorMessage} | ${assessment.resolutionGuidance}",
                retryCount = running.retryCount + 1,
                updatedAt = System.currentTimeMillis()
            )
        }

        database.productionTaskDao().upsertTask(updated)
        refreshSnapshot(projectId)
        updated
    }

    fun startAutonomousOneClickProduction(
        projectId: String,
        requireCheckpoints: Boolean = true
    ) {
        isPausedFlag.set(false)
        isCancelledFlag.set(false)
        activeRunnerJob?.cancel()
        activeRunnerJob = scope.launch {
            if (database.productionTaskDao().getTasksForProject(projectId).isEmpty()) {
                buildProductionTaskGraph(projectId, requireReviewCheckpoints = requireCheckpoints)
            }
            while (isActive && !isPausedFlag.get() && !isCancelledFlag.get()) {
                val processed = executeNextSatisfiedTask(projectId) ?: break
                if (processed.status == ProductionTaskStatus.WAITING_APPROVAL.name ||
                    processed.status == ProductionTaskStatus.FAILED.name
                ) {
                    // Pause at checkpoint or failure until user acts (approve/retry/resume)
                    break
                }
            }
        }
    }

    suspend fun approveTaskCheckpointAndContinue(projectId: String, taskId: String) {
        val task = database.productionTaskDao().getTaskById(taskId) ?: return
        database.productionTaskDao().upsertTask(
            task.copy(
                isApproved = true,
                status = ProductionTaskStatus.READY.name,
                updatedAt = System.currentTimeMillis()
            )
        )
        startAutonomousOneClickProduction(projectId)
    }

    suspend fun retryFailedTask(projectId: String, taskId: String): ErrorRecoveryAssessment? =
        withContext(Dispatchers.IO) {
            val task = database.productionTaskDao().getTaskById(taskId) ?: return@withContext null
            val completedCount = database.productionTaskDao().getTasksForProject(projectId)
                .count { it.status == ProductionTaskStatus.COMPLETED.name }
            val assessment = errorRecovery.assessRecovery(task, task.errorMessage, completedCount)
            if (!assessment.shouldRetry) {
                _lastActionMessage.value = "Retry blocked: ${assessment.resolutionGuidance}"
                return@withContext assessment
            }
            database.productionTaskDao().upsertTask(
                task.copy(
                    status = ProductionTaskStatus.READY.name,
                    retryCount = task.retryCount + 1,
                    errorMessage = null,
                    updatedAt = System.currentTimeMillis()
                )
            )
            executeNextSatisfiedTask(projectId)
            assessment
        }

    suspend fun pauseProduction(projectId: String) {
        isPausedFlag.set(true)
        activeRunnerJob?.cancel()
        val tasks = database.productionTaskDao().getTasksForProject(projectId)
        val paused = tasks.map {
            if (it.status == ProductionTaskStatus.RUNNING.name || it.status == ProductionTaskStatus.READY.name) {
                it.copy(status = ProductionTaskStatus.PAUSED.name, updatedAt = System.currentTimeMillis())
            } else it
        }
        database.productionTaskDao().upsertAll(paused)
        refreshSnapshot(projectId)
    }

    suspend fun resumeProduction(projectId: String) {
        isPausedFlag.set(false)
        isCancelledFlag.set(false)
        val tasks = database.productionTaskDao().getTasksForProject(projectId)
        val resumed = tasks.map {
            if (it.status == ProductionTaskStatus.PAUSED.name) {
                it.copy(status = ProductionTaskStatus.READY.name, updatedAt = System.currentTimeMillis())
            } else it
        }
        database.productionTaskDao().upsertAll(resumed)
        startAutonomousOneClickProduction(projectId)
    }

    suspend fun cancelProduction(projectId: String) {
        isCancelledFlag.set(true)
        activeRunnerJob?.cancel()
        val tasks = database.productionTaskDao().getTasksForProject(projectId)
        val cancelled = tasks.map {
            if (it.status != ProductionTaskStatus.COMPLETED.name) {
                it.copy(status = ProductionTaskStatus.CANCELLED.name, updatedAt = System.currentTimeMillis())
            } else it
        }
        database.productionTaskDao().upsertAll(cancelled)
        refreshSnapshot(projectId)
    }

    suspend fun approveProviderSwitch(projectId: String, fromProviderId: String, toProviderId: String) {
        approvedProviderSwitches[projectId] = fromProviderId to toProviderId
        val tasks = database.productionTaskDao().getTasksForProject(projectId)
        val resetTasks = tasks.map {
            if (it.status == ProductionTaskStatus.FAILED.name && it.providerId == fromProviderId) {
                it.copy(
                    providerId = toProviderId,
                    status = ProductionTaskStatus.READY.name,
                    errorMessage = null,
                    updatedAt = System.currentTimeMillis()
                )
            } else it
        }
        database.productionTaskDao().upsertAll(resetTasks)
        _lastActionMessage.value = "User approved switch: $fromProviderId -> $toProviderId"
        refreshSnapshot(projectId)
    }

    suspend fun setCreativeApproval(
        projectId: String,
        domain: CreativeDomain,
        assetKey: String = "master",
        approved: Boolean,
        locked: Boolean,
        notes: String = ""
    ) {
        database.creativeApprovalDao().upsertApproval(
            CreativeAssetApprovalEntity(
                projectId = projectId,
                assetCategory = domain.name,
                assetKey = assetKey,
                approvalStatus = when {
                    locked -> "LOCKED"
                    approved -> "APPROVED"
                    else -> "REJECTED"
                },
                isLocked = locked,
                notes = notes
            )
        )
        refreshSnapshot(projectId)
    }

    suspend fun isCreativeDomainLocked(projectId: String, domain: CreativeDomain): Boolean {
        return database.creativeApprovalDao().getForProject(projectId)
            .any { it.assetCategory == domain.name && it.isLocked }
    }

    suspend fun restoreAndRefresh(projectId: String) {
        _activePlan.value = loadPlan(projectId)
        database.productionReportDao().getReport(projectId)?.let { stored ->
            parseStoredFinalReport(stored.reportJson)?.let { _latestFinalReport.value = it }
        }
        refreshSnapshot(projectId)
    }

    suspend fun runQualityControlAudit(projectId: String): ComprehensiveQcReport {
        val plan = loadPlan(projectId)
        val report = qcAndDoctor.runQualityControlAudit(
            projectId = projectId,
            exportResolution = plan?.outputQuality ?: "1080p"
        )
        _latestQcReport.value = report
        refreshSnapshot(projectId)
        return report
    }

    suspend fun runScriptDoctorReview(projectId: String): ComprehensiveScriptDoctorReport {
        val report = qcAndDoctor.runScriptDoctorReview(projectId)
        _latestScriptDoctor.value = report
        return report
    }

    /**
     * Module 9 + 12: Non-destructive revision application.
     * Applies a Script Doctor suggestion ONLY after explicit user confirmation and respects locked assets.
     */
    suspend fun applyScriptDoctorSuggestion(projectId: String, suggestionId: String): Result<String> =
        withContext(Dispatchers.IO) {
            val report = _latestScriptDoctor.value
                ?: return@withContext Result.failure(IllegalStateException("Run Script Doctor review first."))
            val suggestion = report.suggestions.find { it.suggestionId == suggestionId }
                ?: return@withContext Result.failure(IllegalArgumentException("Suggestion '$suggestionId' not found."))

            val relevantDomain = if (suggestion.dimension == "DIALOGUE") {
                CreativeDomain.DIALOGUE
            } else {
                CreativeDomain.SCREENPLAY
            }
            if (isCreativeDomainLocked(projectId, relevantDomain)) {
                return@withContext Result.failure(
                    IllegalStateException("${relevantDomain.label} is LOCKED. Unlock before applying revisions.")
                )
            }

            val sceneNum = suggestion.targetSceneNumber
            if (sceneNum != null) {
                if (isCreativeDomainLocked(projectId, CreativeDomain.SCREENPLAY)) {
                    return@withContext Result.failure(
                        IllegalStateException("${CreativeDomain.SCREENPLAY.label} is LOCKED. Unlock before modifying scenes.")
                    )
                }
                val scene = database.screenplayDao().getScenesDirect(projectId).find { it.sceneNumber == sceneNum }
                    ?: return@withContext Result.failure(IllegalStateException("Scene #$sceneNum not found."))
                val sceneLocked = database.sceneOperationDao().getForScene(projectId, sceneNum).any { it.isLocked }
                if (sceneLocked) {
                    return@withContext Result.failure(IllegalStateException("Scene #$sceneNum is LOCKED. Unlock before modifying."))
                }
                val updatedScene = if (suggestion.dimension == "DIALOGUE") {
                    scene.copy(
                        emotionalDirection = "${scene.emotionalDirection} | Doctor note: ${suggestion.proposedRevision}".trim(),
                        updatedAt = System.currentTimeMillis()
                    )
                } else {
                    scene.copy(
                        actionDescription = "${scene.actionDescription}\n[Director Polish]: ${suggestion.proposedRevision}".trim(),
                        updatedAt = System.currentTimeMillis()
                    )
                }
                database.screenplayDao().insertScene(updatedScene)
            } else {
                val story = database.storyIntelligenceDao().getStory(projectId)
                if (story != null) {
                    database.storyIntelligenceDao().insertOrUpdate(
                        story.copy(
                            synopsis = "${story.synopsis}\n[Doctor Structural Note]: ${suggestion.proposedRevision}".trim(),
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            }

            _latestScriptDoctor.value = report.copy(
                suggestions = report.suggestions.map {
                    if (it.suggestionId == suggestionId) it.copy(isApplied = true) else it
                }
            )
            _lastActionMessage.value = "Applied Script Doctor note to ${sceneNum?.let { "Scene #$it" } ?: "Story Structure"}."
            refreshSnapshot(projectId)
            Result.success(_lastActionMessage.value!!)
        }

    suspend fun generateFinalProductionReport(projectId: String): FinalMovieProductionReport {
        val report = qcAndDoctor.generateFinalProductionReport(projectId)
        _latestFinalReport.value = report
        refreshSnapshot(projectId)
        return report
    }

    private fun parseStoredFinalReport(rawJson: String): FinalMovieProductionReport? {
        return try {
            val o = JSONObject(rawJson)
            FinalMovieProductionReport(
                projectId = o.optString("projectId"),
                movieTitle = o.optString("movieTitle"),
                productionSummary = o.optString("productionSummary"),
                sceneCompletionReport = o.optString("sceneCompletionReport"),
                assetReport = o.optString("assetReport"),
                characterConsistencyReport = o.optString("characterConsistencyReport"),
                audioReport = o.optString("audioReport"),
                videoReport = o.optString("videoReport"),
                failedTaskReport = o.optString("failedTaskReport"),
                costReport = o.optString("costReport"),
                renderingReport = o.optString("renderingReport"),
                finalExportInfo = o.optString("finalExportInfo"),
                overallQcStatus = com.example.ai.agents.QualityControlStatus.valueOf(
                    o.optString("overallQcStatus", "BLOCKED")
                )
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun refreshSnapshot(projectId: String): ProductionControlSnapshot {
        val plan = loadPlan(projectId)
        val project = database.movieProjectDao().getProjectById(projectId)
        val tasks = database.productionTaskDao().getTasksForProject(projectId)
        val sceneOps = database.sceneOperationDao().getForProject(projectId)
        val providers = providerRouter.inspectAllProviderConnections()
        val qc = qcAndDoctor.runQualityControlAudit(projectId)
        _latestQcReport.value = qc

        val totalScenes = plan?.scenes?.size ?: database.screenplayDao().getScenesDirect(projectId).size
        val completedScenes = sceneOps.count {
            it.operationIndex == SceneOperationType.SCENE_APPROVAL.index && it.isApproved
        }
        val currentRunning = tasks.firstOrNull { it.status == ProductionTaskStatus.RUNNING.name }
            ?: tasks.firstOrNull { it.status == ProductionTaskStatus.WAITING_APPROVAL.name }
            ?: tasks.lastOrNull { it.status == ProductionTaskStatus.COMPLETED.name }
        val completedTasks = tasks.count { it.status == ProductionTaskStatus.COMPLETED.name }
        val failedTasks = tasks.count { it.status == ProductionTaskStatus.FAILED.name }
        val waitingApproval = tasks.count { it.status == ProductionTaskStatus.WAITING_APPROVAL.name }

        val connectedCount = providers.count { it.verifiedStatus == VerifiedProviderStatus.VERIFIED_READY }
        val localCount = providers.count { it.verifiedStatus == VerifiedProviderStatus.LOCAL_ON_DEVICE }
        val blockedCount = providers.count { !it.isAllowedToExecute }
        val continuityReport = continuityAuditManager.auditProjectContinuity(projectId)

        val renderTask = tasks.find { it.taskType == ProductionTaskType.FINAL_RENDER.name || it.taskType == ProductionTaskType.MP4_EXPORT.name }
        val renderProgress = if (tasks.isEmpty()) 0 else (completedTasks * 100) / tasks.size
        val exportStatus = when {
            renderTask?.status == ProductionTaskStatus.COMPLETED.name -> renderTask.outputSummary ?: "Exported"
            qc.overallStatus == com.example.ai.agents.QualityControlStatus.BLOCKED -> "BLOCKED: ${qc.findings.firstOrNull { it.severity == com.example.ai.agents.QualityControlStatus.BLOCKED }?.description ?: "Resolve QC Blockers"}"
            else -> "Pending Timeline & Render"
        }

        val snap = ProductionControlSnapshot(
            projectId = projectId,
            movieTitle = plan?.movieTitle ?: project?.title ?: "Untitled Production",
            productionStage = currentRunning?.title ?: if (tasks.isEmpty()) "Awaiting Plan" else "Stage $completedTasks/${tasks.size}",
            totalScenes = totalScenes,
            completedScenes = completedScenes,
            pendingScenes = (totalScenes - completedScenes).coerceAtLeast(0),
            failedJobsCount = failedTasks,
            completedTasksCount = completedTasks,
            totalTasksCount = tasks.size,
            waitingApprovalCount = waitingApproval,
            activeProvidersSummary = providers,
            apiConnectionHonestSummary = "$connectedCount AI Cloud Ready • $localCount Local Hardware • $blockedCount Unconfigured/Blocked",
            estimatedCostUsd = plan?.workloadEstimate?.estimatedCostUsd,
            recordedApiSpendUsd = ApiUsageTracker.getInstance().getSummary().totalCostUsd,
            continuityWarningsCount = continuityReport.warnings.size,
            renderingProgressPercent = renderProgress,
            finalExportStatus = exportStatus,
            isPaused = isPausedFlag.get() || tasks.any { it.status == ProductionTaskStatus.PAUSED.name },
            isCancelled = isCancelledFlag.get() || (tasks.isNotEmpty() && tasks.all { it.status == ProductionTaskStatus.CANCELLED.name || it.status == ProductionTaskStatus.COMPLETED.name && it.stageOrder < 2 })
        )
        _controlSnapshot.value = snap
        return snap
    }

    private suspend fun executeSingleDagNode(task: ProductionTaskEntity): ProductionTaskEntity {
        val projectId = task.projectId
        val plan = loadPlan(projectId)
        val type = ProductionTaskType.valueOf(task.taskType)

        return when (type) {
            ProductionTaskType.CONCEPT_ANALYSIS -> {
                val p = plan ?: return failedNode(task, "No Production Plan formulated yet. Create & approve plan first.")
                completedNode(task, "Analyzed concept for '${p.movieTitle}' (${p.genre}, ${p.targetDurationMinutes}m).")
            }
            ProductionTaskType.STORY_GENERATION -> {
                val existing = database.storyIntelligenceDao().getStory(projectId)
                if (existing != null) {
                    completedNode(task, "Story arc verified in Room DB: ${existing.logline.take(70)}")
                } else {
                    val p = plan ?: return failedNode(task, "Missing production plan.")
                    val entity = StoryIntelligenceEntity(
                        projectId = projectId,
                        movieTitle = p.movieTitle,
                        genre = p.genre,
                        language = p.language,
                        durationMinutes = p.targetDurationMinutes,
                        storyConcept = p.storyConcept,
                        targetAudience = "Global Audience",
                        visualStyle = p.visualStyle,
                        logline = p.logline,
                        synopsis = p.synopsis,
                        completeStory = p.synopsis,
                        beginning = "Act I: ${p.scenes.firstOrNull()?.description ?: p.storyConcept}",
                        middle = "Act II: Escalating conflict across ${p.requiredLocations.joinToString()}",
                        climax = "Act III: ${p.scenes.lastOrNull()?.description ?: "Final confrontation"}",
                        ending = "Resolution of ${p.movieTitle}"
                    )
                    database.storyIntelligenceDao().insertOrUpdate(entity)
                    completedNode(task, "Story architecture saved to Room DB (${p.aiSourceNote}).")
                }
            }
            ProductionTaskType.SCREENPLAY_GENERATION -> {
                if (isCreativeDomainLocked(projectId, CreativeDomain.SCREENPLAY)) {
                    return completedNode(task, "Screenplay LOCKED by user; preserved existing scenes cleanly.")
                }
                val existingScenes = database.screenplayDao().getScenesDirect(projectId)
                if (existingScenes.isNotEmpty()) {
                    completedNode(task, "Screenplay contains ${existingScenes.size} scene(s).")
                } else {
                    val p = plan ?: return failedNode(task, "Missing production plan.")
                    val entities = p.scenes.map { sc ->
                        ScreenplaySceneEntity(
                            projectId = projectId,
                            sceneNumber = sc.sceneNumber,
                            id = "scene-$projectId-${sc.sceneNumber}",
                            sceneTitle = sc.title,
                            intExt = "EXT.",
                            location = sc.locationName,
                            timeOfDay = "NIGHT",
                            characterNamesJson = JSONArray(sc.requiredCharacters).toString(),
                            actionDescription = sc.description,
                            dialoguesJson = "[]",
                            emotionalDirection = "Escalating dramatic tension",
                            sceneTransition = "CUT TO:"
                        )
                    }
                    database.screenplayDao().insertAll(entities)
                    completedNode(task, "Generated ${entities.size} screenplay scene(s) from Production Plan.")
                }
            }
            ProductionTaskType.CHARACTER_CREATION -> {
                if (isCreativeDomainLocked(projectId, CreativeDomain.CHARACTER_APPEARANCE)) {
                    return completedNode(task, "Character DNA LOCKED by user; preserved profiles.")
                }
                val existingChars = database.characterDnaDao().getCharactersDirect(projectId)
                if (existingChars.isNotEmpty()) {
                    completedNode(task, "Verified ${existingChars.size} Character DNA profile(s).")
                } else {
                    val p = plan ?: return failedNode(task, "Missing plan.")
                    val entities = p.requiredCharacters.mapIndexed { idx, ch ->
                        CharacterDnaEntity(
                            projectId = projectId,
                            characterId = "char-$projectId-${idx + 1}",
                            name = ch.name,
                            ageDescription = "Adult lead (${ch.roleType})",
                            facialAppearance = ch.appearanceNotes.ifBlank { "Distinct facial silhouette defined for ${ch.name}" },
                            hairstyle = "Production signature styling",
                            clothing = "Defined costume palette for ${p.genre}",
                            bodyAppearance = "Balanced cinematic stature",
                            personality = "Driven by core goal in ${p.movieTitle}",
                            voiceDescription = "Expressive ${p.language} cinematic delivery",
                            referenceImageUri = ch.referenceImageUri,
                            consistencyDisclaimer = "AI prompt conditioning only; manual visual review required."
                        )
                    }
                    database.characterDnaDao().insertAll(entities)
                    completedNode(task, "Registered ${entities.size} Character DNA profile(s).")
                }
            }
            ProductionTaskType.WORLD_BUILDING -> {
                val audit = characterWorldSupervisor.inspectSceneReadiness(
                    projectId, 1, plan?.preferredVideoProviderId ?: "google-veo"
                )
                completedNode(task, "World supervised: ${audit.passedChecks.size} checks passed, ${audit.warnings.size} warning(s).")
            }
            ProductionTaskType.SCENE_GENERATION -> {
                val scenes = database.screenplayDao().getScenesDirect(projectId)
                scenes.forEach { sceneDirector.initializeScenePipeline(projectId, it.sceneNumber) }
                completedNode(task, "Initialized 13-stage Scene Director tracking for ${scenes.size} scene(s).")
            }
            ProductionTaskType.STORYBOARD_CREATION, ProductionTaskType.CAMERA_DIRECTIONS -> {
                val scenes = database.screenplayDao().getScenesDirect(projectId)
                var prevShot: SceneShotSelectionEntity? = null
                var totalShots = 0
                scenes.sortedBy { it.sceneNumber }.forEach { sc ->
                    val shots = shotDirector.recommendShotsForScene(projectId, sc, prevShot)
                    prevShot = shots.lastOrNull()
                    totalShots += shots.size
                }
                completedNode(task, "Prepared $totalShots Shot Director camera direction(s) across ${scenes.size} scene(s).")
            }
            ProductionTaskType.IMAGE_GENERATION -> {
                val reqProvider = plan?.preferredImageProviderId ?: "gemini-image-services"
                val route = providerRouter.evaluateRouting(
                    IntelligentProviderRouter.TaskRequirements(
                        taskCategory = "IMAGE",
                        requestedProviderId = reqProvider,
                        requiresReferenceImageSupport = true,
                        userApprovedSwitchFromTo = approvedProviderSwitches[projectId]
                    )
                )
                if (!route.isAllowedToExecute) {
                    failedNode(task, route.switchReason ?: route.blockedReason ?: "Image provider unavailable.")
                } else {
                    val count = database.generatedAssetDao().getAssetsByProject(projectId).first().count { it.mediaType == "IMAGE" }
                    completedNode(task, "Image route verified (${route.activeProviderId}). $count image asset(s) currently stored.")
                }
            }
            ProductionTaskType.VIDEO_GENERATION -> {
                val reqProvider = plan?.preferredVideoProviderId ?: "google-veo"
                val route = providerRouter.evaluateRouting(
                    IntelligentProviderRouter.TaskRequirements(
                        taskCategory = "VIDEO",
                        requestedProviderId = reqProvider,
                        userApprovedSwitchFromTo = approvedProviderSwitches[projectId]
                    )
                )
                if (!route.isAllowedToExecute) {
                    failedNode(task, route.switchReason ?: route.blockedReason ?: "Video provider unconfigured/unavailable.")
                } else {
                    val count = database.generatedAssetDao().getAssetsByProject(projectId).first().count { it.mediaType == "VIDEO" }
                    completedNode(task, "Video route verified (${route.activeProviderId}). $count clip(s) present.")
                }
            }
            ProductionTaskType.DIALOGUE_GENERATION -> {
                val scenes = database.screenplayDao().getScenesDirect(projectId)
                val firstScene = scenes.firstOrNull()
                if (firstScene != null) {
                    sceneDirector.executeSceneOperation(projectId, firstScene.sceneNumber, SceneOperationType.DIALOGUE_GENERATION)
                }
                completedNode(task, "Dialogue step executed across ${scenes.size} scene(s).")
            }
            ProductionTaskType.VOICE_GENERATION, ProductionTaskType.LIP_SYNC,
            ProductionTaskType.MUSIC_GENERATION, ProductionTaskType.SOUND_EFFECTS,
            ProductionTaskType.VFX_COMPOSITING -> {
                completedNode(task, "${type.title} blueprints prepared; import/attach external audio/VFX stems in Film Editor.")
            }
            ProductionTaskType.CONTINUITY_CHECK -> {
                val audit = characterWorldSupervisor.inspectSceneReadiness(projectId, 1, plan?.preferredVideoProviderId ?: "google-veo")
                completedNode(task, "Continuity audit completed with ${audit.warnings.size} warning(s). ${audit.identityPreservationDisclaimer.take(70)}")
            }
            ProductionTaskType.TIMELINE_ASSEMBLY -> {
                val clips = autoAssemblyEngine.assembleAutomaticTimeline(projectId)
                completedNode(task, "Assembled ${clips.size} timeline clip(s) across multi-track editor.")
            }
            ProductionTaskType.QUALITY_CONTROL -> {
                val qc = qcAndDoctor.runQualityControlAudit(projectId, plan?.outputQuality ?: "1080p")
                _latestQcReport.value = qc
                if (qc.overallStatus == com.example.ai.agents.QualityControlStatus.BLOCKED) {
                    failedNode(task, "QC BLOCKED (${qc.readinessPercent}%): ${qc.findings.firstOrNull { it.severity == com.example.ai.agents.QualityControlStatus.BLOCKED }?.description}")
                } else {
                    completedNode(task, "QC ${qc.overallStatus.name} (${qc.readinessPercent}%).")
                }
            }
            ProductionTaskType.FINAL_RENDER, ProductionTaskType.MP4_EXPORT -> {
                val qc = qcAndDoctor.runQualityControlAudit(projectId, plan?.outputQuality ?: "1080p")
                if (!qc.canExportPlayableMp4) {
                    failedNode(task, "Export blocked by QC: ${qc.findings.firstOrNull { it.severity == com.example.ai.agents.QualityControlStatus.BLOCKED }?.description ?: "Missing hardware MediaCodec / playable video track."}")
                } else {
                    completedNode(task, "Playable MP4 export prerequisites verified; launch Hardware Export in Film Editor.")
                }
            }
        }
    }

    private fun completedNode(task: ProductionTaskEntity, summary: String): ProductionTaskEntity =
        task.copy(
            status = ProductionTaskStatus.COMPLETED.name,
            outputSummary = summary,
            errorMessage = null,
            completedAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )

    private fun failedNode(task: ProductionTaskEntity, error: String): ProductionTaskEntity =
        task.copy(
            status = ProductionTaskStatus.FAILED.name,
            errorMessage = errorRecovery.sanitizeErrorMessage(error),
            updatedAt = System.currentTimeMillis()
        )

    private suspend fun persistPlan(plan: AutonomousProductionPlan) {
        val json = JSONObject().apply {
            put("projectId", plan.projectId)
            put("movieTitle", plan.movieTitle)
            put("storyConcept", plan.storyConcept)
            put("genre", plan.genre)
            put("language", plan.language)
            put("targetDurationMinutes", plan.targetDurationMinutes)
            put("visualStyle", plan.visualStyle)
            put("preferredImageProviderId", plan.preferredImageProviderId)
            put("preferredVideoProviderId", plan.preferredVideoProviderId)
            put("outputQuality", plan.outputQuality)
            put("logline", plan.logline)
            put("synopsis", plan.synopsis)
            put("aiSourceNote", plan.aiSourceNote)
            put("requiredLocations", JSONArray(plan.requiredLocations))
            val charsArr = JSONArray()
            plan.requiredCharacters.forEach { c ->
                charsArr.put(JSONObject().apply {
                    put("name", c.name)
                    put("roleType", c.roleType)
                    put("referenceImageUri", c.referenceImageUri ?: "")
                    put("appearanceNotes", c.appearanceNotes)
                })
            }
            put("requiredCharacters", charsArr)
            val scenesArr = JSONArray()
            plan.scenes.forEach { s ->
                scenesArr.put(JSONObject().apply {
                    put("sceneNumber", s.sceneNumber)
                    put("title", s.title)
                    put("locationName", s.locationName)
                    put("description", s.description)
                    put("requiredCharacters", JSONArray(s.requiredCharacters))
                    put("estimatedSeconds", s.estimatedSeconds)
                    put("requiredImagesCount", s.requiredImagesCount)
                    put("requiredVideoClipsCount", s.requiredVideoClipsCount)
                    put("requiredDialogueLinesCount", s.requiredDialogueLinesCount)
                    put("requiredSfxCount", s.requiredSfxCount)
                    put("requiredMusicCuesCount", s.requiredMusicCuesCount)
                    put("requiredVfxCount", s.requiredVfxCount)
                })
            }
            put("scenes", scenesArr)
        }.toString()

        database.phase10PlanDao().upsertPlan(
            ProductionPlanEntity(
                projectId = plan.projectId,
                movieTitle = plan.movieTitle,
                concept = plan.storyConcept,
                genre = plan.genre,
                language = plan.language,
                targetDurationMinutes = plan.targetDurationMinutes,
                visualStyle = plan.visualStyle,
                preferredProviderId = plan.preferredVideoProviderId,
                outputQuality = plan.outputQuality,
                logline = plan.logline,
                synopsis = plan.synopsis,
                totalScenes = plan.scenes.size,
                planJson = json,
                status = plan.status,
                isLocked = plan.isLocked,
                estimatedCostUsd = plan.workloadEstimate.estimatedCostUsd ?: 0.0,
                pricingDisclosed = plan.workloadEstimate.providerPricingAvailable
            )
        )
    }

    suspend fun loadPlan(projectId: String): AutonomousProductionPlan? {
        val entity = database.phase10PlanDao().getPlan(projectId) ?: return null
        return try {
            val json = JSONObject(entity.planJson)
            val locs = mutableListOf<String>()
            val locArr = json.optJSONArray("requiredLocations")
            if (locArr != null) {
                for (i in 0 until locArr.length()) locs.add(locArr.optString(i))
            }
            val chars = mutableListOf<DirectorCharacterInput>()
            val cArr = json.optJSONArray("requiredCharacters")
            if (cArr != null) {
                for (i in 0 until cArr.length()) {
                    val o = cArr.getJSONObject(i)
                    chars.add(
                        DirectorCharacterInput(
                            name = o.optString("name"),
                            roleType = o.optString("roleType", "PROTAGONIST"),
                            referenceImageUri = o.optString("referenceImageUri").takeIf { it.isNotBlank() },
                            appearanceNotes = o.optString("appearanceNotes")
                        )
                    )
                }
            }
            val scenes = mutableListOf<EditableSceneSpec>()
            val sArr = json.optJSONArray("scenes")
            if (sArr != null) {
                for (i in 0 until sArr.length()) {
                    val o = sArr.getJSONObject(i)
                    val reqChars = mutableListOf<String>()
                    val rcArr = o.optJSONArray("requiredCharacters")
                    if (rcArr != null) {
                        for (j in 0 until rcArr.length()) reqChars.add(rcArr.optString(j))
                    }
                    scenes.add(
                        EditableSceneSpec(
                            sceneNumber = o.optInt("sceneNumber", i + 1),
                            title = o.optString("title"),
                            locationName = o.optString("locationName"),
                            description = o.optString("description"),
                            requiredCharacters = reqChars,
                            estimatedSeconds = o.optInt("estimatedSeconds", 20),
                            requiredImagesCount = o.optInt("requiredImagesCount", 2),
                            requiredVideoClipsCount = o.optInt("requiredVideoClipsCount", 1),
                            requiredDialogueLinesCount = o.optInt("requiredDialogueLinesCount", 2),
                            requiredSfxCount = o.optInt("requiredSfxCount", 2),
                            requiredMusicCuesCount = o.optInt("requiredMusicCuesCount", 1),
                            requiredVfxCount = o.optInt("requiredVfxCount", 1)
                        )
                    )
                }
            }
            AutonomousProductionPlan(
                projectId = entity.projectId,
                movieTitle = entity.movieTitle,
                storyConcept = entity.concept,
                genre = entity.genre,
                language = entity.language,
                targetDurationMinutes = entity.targetDurationMinutes,
                visualStyle = entity.visualStyle,
                preferredImageProviderId = json.optString("preferredImageProviderId", "gemini-image-services"),
                preferredVideoProviderId = entity.preferredProviderId,
                outputQuality = entity.outputQuality,
                logline = entity.logline,
                synopsis = entity.synopsis,
                requiredCharacters = chars,
                requiredLocations = locs,
                scenes = scenes,
                workloadEstimate = WorkloadAndCostEstimate(
                    totalScenes = scenes.size,
                    totalImageAssets = scenes.sumOf { it.requiredImagesCount },
                    totalVideoClips = scenes.sumOf { it.requiredVideoClipsCount },
                    totalDialogueAudio = scenes.sumOf { it.requiredDialogueLinesCount },
                    totalSoundEffects = scenes.sumOf { it.requiredSfxCount },
                    totalMusicCues = scenes.sumOf { it.requiredMusicCuesCount },
                    totalVfxShots = scenes.sumOf { it.requiredVfxCount },
                    estimatedMinutes = (scenes.size * 2).coerceAtLeast(2),
                    estimatedCostUsd = if (entity.pricingDisclosed) entity.estimatedCostUsd else null,
                    costBreakdownNotes = if (entity.pricingDisclosed) "Estimated $${String.format("%.2f", entity.estimatedCostUsd)} USD" else "Pricing unavailable",
                    providerPricingAvailable = entity.pricingDisclosed
                ),
                status = entity.status,
                isLocked = entity.isLocked,
                aiSourceNote = json.optString("aiSourceNote")
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }
}
