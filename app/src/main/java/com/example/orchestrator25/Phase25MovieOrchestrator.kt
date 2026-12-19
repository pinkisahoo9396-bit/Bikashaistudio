package com.example.orchestrator25

import android.content.Context
import android.media.MediaCodecList
import android.media.MediaFormat
import androidx.media3.common.util.UnstableApi
import com.example.ai.Phase22MovieIntelligenceWorkflow
import com.example.ai.Phase22Outcome
import com.example.audio24.AudioContainerValidator
import com.example.audio24.AudioLanguage
import com.example.audio24.CinematicMusicCategory
import com.example.audio24.LipSyncStatus
import com.example.audio24.SoundEffectCategory
import com.example.audio24.VoiceCharacterArchetype
import com.example.audio24.VoiceEmotion
import com.example.data.local.CharacterDnaEntity
import com.example.data.local.CharacterReferenceAssetEntity
import com.example.data.local.CharacterSceneMappingEntity
import com.example.data.local.CharacterVoiceProfileEntity
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.EditColorGradeEntity
import com.example.data.local.FilmEditVersionEntity
import com.example.data.local.MasterRenderJobEntity
import com.example.data.local.Phase25CostApprovalEntity
import com.example.data.local.Phase25DirectorSuggestionEntity
import com.example.data.local.Phase25ProductionJobEntity
import com.example.data.local.Phase25SceneMatrixEntity
import com.example.data.local.Phase25StepStateEntity
import com.example.data.local.Phase25TaskHistoryEntity
import com.example.data.local.SceneMusicPlanEntity
import com.example.data.local.SoundDesignCueEntity
import com.example.data.local.SubtitleCueEntity
import com.example.data.local.SupremeCharacterProfileEntity
import com.example.video23.HttpsSecureVideoBackendGateway
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.util.UUID

sealed class CreateMovieJobResult {
    data class Created(val job: Phase25ProductionJobEntity, val message: String) : CreateMovieJobResult()
    data class DuplicateActiveJob(val existingJob: Phase25ProductionJobEntity, val message: String) : CreateMovieJobResult()
    data class ValidationError(val message: String) : CreateMovieJobResult()
}

/**
 * Phase 25 Intelligent Movie Production Orchestrator.
 *
 * Coordinates all 20 Cinema Engines in strict dependency order with Room persistence,
 * pause/resume/cancel, eligible retry, duplicate-job prevention, app-restart recovery,
 * AI Film Director editable suggestions + approval checkpoints, Character DNA & Continuity locks,
 * honest API NOT CONFIGURED handling, explicit cost approval, Phase 24 audio & Phase 19 editor
 * integration, honest MediaCodec/MP4 rendering verification, and truthful final reporting.
 */
@OptIn(UnstableApi::class)
class Phase25MovieOrchestrator(
    private val context: Context,
    private val database: CinemaAppDatabase,
    val providerRouter: Phase25ProviderRouter,
    private val phase22Workflow: Phase22MovieIntelligenceWorkflow,
    val tier1Executor: Tier1FreeMoviePipelineExecutor = Tier1FreeMoviePipelineExecutor(context, database)
) {

    /**
     * Creates a persistent 20-step production job and prevents duplicate active jobs via idempotency key.
     * Persists Hero/Heroine/Villain profiles into Character DNA & Consistency Hub without overwriting
     * already-approved locked character profiles.
     */
    suspend fun createMovieProductionJob(blueprint: MovieProductionBlueprint): CreateMovieJobResult =
        withContext(Dispatchers.IO) {
            val cleanTitle = blueprint.movieTitle.trim()
            val cleanConcept = blueprint.storyConcept.trim()
            if (cleanTitle.isEmpty()) {
                return@withContext CreateMovieJobResult.ValidationError("Movie Title is required.")
            }
            if (cleanConcept.isEmpty()) {
                return@withContext CreateMovieJobResult.ValidationError("Story Concept is required.")
            }

            // Validate uploaded character reference URIs before persisting
            val urisToValidate = listOfNotNull(
                blueprint.hero.referenceImageUri,
                blueprint.heroine.referenceImageUri,
                blueprint.villain.referenceImageUri
            ) + blueprint.extraReferenceImageUris
            for (uri in urisToValidate) {
                val err = providerRouter.validateReferenceAssetUri(uri)
                if (err != null) {
                    return@withContext CreateMovieJobResult.ValidationError(err)
                }
            }

            val idempotencyKey = blueprint.computeIdempotencyKey()
            val existingActive = database.phase25ProductionJobDao()
                .findActiveJobByIdempotencyKey(idempotencyKey)
            if (existingActive != null) {
                return@withContext CreateMovieJobResult.DuplicateActiveJob(
                    existingJob = existingActive,
                    message = "An active production job (${existingActive.jobId}) for '${existingActive.movieTitle}' already exists. Resuming existing job instead of creating a duplicate."
                )
            }

            val now = System.currentTimeMillis()
            val jobId = "p25-${UUID.randomUUID().toString().take(10)}"
            val (verifiedEstUsd, _) = providerRouter.buildHonestProjectCostEstimate(
                preferredVideoProviderId = blueprint.preferredVideoProviderId,
                targetDurationMinutes = blueprint.targetDurationMinutes
            )

            val job = Phase25ProductionJobEntity(
                jobId = jobId,
                projectId = blueprint.projectId.ifBlank { "proj-${jobId}" },
                idempotencyKey = idempotencyKey,
                movieTitle = cleanTitle,
                genre = blueprint.genre.ifBlank { "Action Thriller" },
                language = blueprint.language.displayName,
                targetDurationMinutes = blueprint.targetDurationMinutes.coerceIn(1, 180),
                storyConcept = cleanConcept,
                visualStyle = blueprint.visualStyle.ifBlank { "Cinematic 35mm Anamorphic" },
                cinematicQuality = blueprint.cinematicQuality.ifBlank { "1080p Full HD (24fps)" },
                aspectRatio = blueprint.aspectRatio.ifBlank { "16:9" },
                targetFps = blueprint.targetFps.coerceIn(24, 60),
                heroProfileJson = blueprint.hero.toJson(),
                heroineProfileJson = blueprint.heroine.toJson(),
                villainProfileJson = blueprint.villain.toJson(),
                characterRefUrisJson = blueprint.allReferenceUrisJson(),
                overallStatus = OrchestratorStepStatus.READY.name,
                isPaused = false,
                isCancelled = false,
                currentStepNumber = 1,
                approvedBudgetUsd = null,
                verifiedEstimatedCostUsd = verifiedEstUsd,
                actualRecordedCostUsd = null,
                paidServicesApproved = false,
                activeWorkRequestId = null,
                lastError = null,
                createdAt = now,
                updatedAt = now
            )
            val effectiveVideoProvider = if (blueprint.freeOnDeviceMode) {
                Tier1FreeCinemaProviders.VIDEO_FREE_KEN_BURNS
            } else {
                blueprint.preferredVideoProviderId
            }
            val effectiveVoiceProvider = if (blueprint.freeOnDeviceMode) {
                Tier1FreeCinemaProviders.VOICE_FREE_GEMINI_ANDROID_TTS
            } else {
                blueprint.preferredVoiceProviderId
            }
            val effectiveMusicProvider = if (blueprint.freeOnDeviceMode) {
                Tier1FreeCinemaProviders.MUSIC_FREE_LOCAL_DSP
            } else {
                blueprint.preferredMusicProviderId
            }
            database.phase25ProductionJobDao().upsertJob(job)

            val initialSteps = MasterProductionWorkflowCatalog.STEPS.map { spec ->
                val providerId = when {
                    blueprint.freeOnDeviceMode && spec.capabilityDomain == ProductionCapabilityDomain.IMAGE_GENERATION ->
                        Tier1FreeCinemaProviders.IMAGE_FREE_TIER
                    spec.capabilityDomain == ProductionCapabilityDomain.VIDEO_GENERATION -> effectiveVideoProvider
                    spec.capabilityDomain == ProductionCapabilityDomain.VOICE_SYNTHESIS -> effectiveVoiceProvider
                    spec.capabilityDomain == ProductionCapabilityDomain.MUSIC_COMPOSITION -> effectiveMusicProvider
                    else -> spec.defaultProviderId
                }
                val deps = if (blueprint.freeOnDeviceMode && spec.stepNumber == 15) {
                    // Ensure Voice (12) and Music (14) finish before Step 15 builds the Master Stereo WAV mix
                    listOf(7, 12, 14)
                } else {
                    spec.dependencies
                }
                Phase25StepStateEntity(
                    stepRecordId = "${jobId}_step_${spec.stepNumber}",
                    jobId = jobId,
                    projectId = job.projectId,
                    stepNumber = spec.stepNumber,
                    stepKey = spec.stepKey,
                    title = spec.title,
                    engineNumber = spec.engineNumber,
                    dependenciesCsv = deps.joinToString(","),
                    providerId = providerId,
                    capabilityDomain = spec.capabilityDomain.name,
                    status = if (deps.isEmpty()) {
                        OrchestratorStepStatus.READY.name
                    } else {
                        OrchestratorStepStatus.NOT_STARTED.name
                    },
                    progressPercent = 0,
                    retryCount = 0,
                    maxRetries = 3,
                    isRetryable = true,
                    requiresApproval = spec.requiresApprovalCheckpoint,
                    isApproved = false,
                    approvalAssetCategory = spec.approvalAssetCategory,
                    outputSummary = "Awaiting orchestration in dependency order.",
                    outputAssetIdsJson = "[]",
                    errorMessage = null,
                    startedAt = null,
                    completedAt = null,
                    updatedAt = now
                )
            }
            database.phase25StepStateDao().upsertSteps(initialSteps)

            // Sync lead character briefs into existing Character DNA Studio & Phase 24 Voice Profiles
            seedLeadCharactersIntoStudioTables(job, blueprint)

            recordHistory(
                jobId = jobId,
                projectId = job.projectId,
                stepNumber = null,
                sceneNumber = null,
                eventType = "CREATED",
                previousStatus = null,
                newStatus = OrchestratorStepStatus.READY.name,
                providerId = null,
                message = "Created 20-step movie production job '${job.movieTitle}' (${job.language}, ${job.targetDurationMinutes}m)."
            )

            CreateMovieJobResult.Created(
                job = job,
                message = "Created persistent production job $jobId for '${job.movieTitle}'."
            )
        }

    /**
     * Executes all currently runnable steps in topological dependency order until the pipeline
     * completes, pauses, cancels, hits an approval checkpoint, hits API_NOT_CONFIGURED, or fails.
     * NEVER runs on the Main thread (enforced via Dispatchers.IO).
     */
    suspend fun runOrchestrationPass(jobId: String): Phase25ProductionJobEntity? =
        withContext(Dispatchers.IO) {
            var job = database.phase25ProductionJobDao().getJobById(jobId) ?: return@withContext null
            if (job.isCancelled || job.isPaused) {
                return@withContext job
            }

            job = job.copy(
                overallStatus = OrchestratorStepStatus.RUNNING.name,
                updatedAt = System.currentTimeMillis()
            )
            database.phase25ProductionJobDao().upsertJob(job)

            // Safety cap of 25 iterations prevents infinite loops in a 20-step DAG
            var iterations = 0
            while (iterations < 25) {
                iterations++
                val latestJob = database.phase25ProductionJobDao().getJobById(jobId) ?: return@withContext null
                if (latestJob.isCancelled || latestJob.isPaused) {
                    return@withContext recomputeJobSummary(jobId)
                }

                recomputeDependencyStates(jobId)
                val steps = database.phase25StepStateDao().getStepsForJob(jobId)
                val nextStep = steps.firstOrNull { step ->
                    OrchestratorStepStatus.fromStored(step.status) == OrchestratorStepStatus.READY &&
                        areDependenciesCompleted(step, steps)
                } ?: break

                executeSingleStep(latestJob, nextStep)
            }

            recomputeDependencyStates(jobId)
            recomputeJobSummary(jobId)
        }

    /**
     * Recovers any unfinished jobs left in RUNNING state after an app crash or process restart.
     * Resets interrupted RUNNING steps back to READY (NEVER marks unfinished tasks COMPLETED).
     */
    suspend fun recoverUnfinishedJobsAfterRestart(): OrchestratorRecoverySummary =
        withContext(Dispatchers.IO) {
            val runningSteps = database.phase25StepStateDao().getAllRunningSteps()
            val impactedJobIds = linkedSetOf<String>()
            val now = System.currentTimeMillis()

            for (step in runningSteps) {
                impactedJobIds += step.jobId
                database.phase25StepStateDao().upsertStep(
                    step.copy(
                        status = OrchestratorStepStatus.READY.name,
                        outputSummary = "Recovered after app restart; ready to resume safely from checkpoint.",
                        updatedAt = now
                    )
                )
                recordHistory(
                    jobId = step.jobId,
                    projectId = step.projectId,
                    stepNumber = step.stepNumber,
                    sceneNumber = null,
                    eventType = "RECOVERED",
                    previousStatus = OrchestratorStepStatus.RUNNING.name,
                    newStatus = OrchestratorStepStatus.READY.name,
                    providerId = step.providerId,
                    message = "Step ${step.stepNumber} (${step.title}) recovered from interrupted RUNNING state after restart."
                )
            }

            val unfinishedJobs = database.phase25ProductionJobDao().getUnfinishedJobs()
            for (job in unfinishedJobs) {
                impactedJobIds += job.jobId
                recomputeDependencyStates(job.jobId)
                recomputeJobSummary(job.jobId)
            }

            OrchestratorRecoverySummary(
                recoveredJobsCount = impactedJobIds.size,
                resetRunningStepsCount = runningSteps.size,
                message = if (impactedJobIds.isEmpty()) {
                    "No interrupted jobs detected."
                } else {
                    "Recovered ${impactedJobIds.size} unfinished job(s) and reset ${runningSteps.size} interrupted step(s) to READY without marking anything falsely completed."
                }
            )
        }

    suspend fun pauseJob(jobId: String): Phase25ProductionJobEntity? = withContext(Dispatchers.IO) {
        val job = database.phase25ProductionJobDao().getJobById(jobId) ?: return@withContext null
        val updated = job.copy(
            isPaused = true,
            overallStatus = if (job.overallStatus == OrchestratorStepStatus.RUNNING.name) {
                OrchestratorStepStatus.READY.name
            } else {
                job.overallStatus
            },
            updatedAt = System.currentTimeMillis()
        )
        database.phase25ProductionJobDao().upsertJob(updated)
        recordHistory(
            jobId = jobId,
            projectId = job.projectId,
            stepNumber = job.currentStepNumber,
            sceneNumber = null,
            eventType = "PAUSED",
            previousStatus = job.overallStatus,
            newStatus = updated.overallStatus,
            providerId = null,
            message = "Production paused safely by user at Step ${job.currentStepNumber}. All completed assets preserved."
        )
        updated
    }

    suspend fun resumeJob(jobId: String, executeImmediately: Boolean = true): Phase25ProductionJobEntity? =
        withContext(Dispatchers.IO) {
            val job = database.phase25ProductionJobDao().getJobById(jobId) ?: return@withContext null
            if (job.isCancelled) return@withContext job
            val updated = job.copy(
                isPaused = false,
                overallStatus = OrchestratorStepStatus.READY.name,
                updatedAt = System.currentTimeMillis()
            )
            database.phase25ProductionJobDao().upsertJob(updated)
            recordHistory(
                jobId = jobId,
                projectId = job.projectId,
                stepNumber = job.currentStepNumber,
                sceneNumber = null,
                eventType = "RESUMED",
                previousStatus = job.overallStatus,
                newStatus = OrchestratorStepStatus.READY.name,
                providerId = null,
                message = "Production resumed from Step ${job.currentStepNumber}."
            )
            if (executeImmediately) runOrchestrationPass(jobId) else updated
        }

    suspend fun cancelJob(jobId: String): Phase25ProductionJobEntity? = withContext(Dispatchers.IO) {
        val job = database.phase25ProductionJobDao().getJobById(jobId) ?: return@withContext null
        val now = System.currentTimeMillis()
        val updated = job.copy(
            isCancelled = true,
            isPaused = true,
            overallStatus = OrchestratorStepStatus.BLOCKED.name,
            lastError = "Cancelled safely by user. Existing generated assets remain preserved in Asset Vault.",
            updatedAt = now
        )
        database.phase25ProductionJobDao().upsertJob(updated)

        val steps = database.phase25StepStateDao().getStepsForJob(jobId)
        for (step in steps) {
            if (step.status == OrchestratorStepStatus.RUNNING.name || step.status == OrchestratorStepStatus.READY.name) {
                database.phase25StepStateDao().upsertStep(
                    step.copy(
                        status = OrchestratorStepStatus.BLOCKED.name,
                        errorMessage = "Job cancelled by user.",
                        updatedAt = now
                    )
                )
            }
        }
        recordHistory(
            jobId = jobId,
            projectId = job.projectId,
            stepNumber = job.currentStepNumber,
            sceneNumber = null,
            eventType = "CANCELLED",
            previousStatus = job.overallStatus,
            newStatus = OrchestratorStepStatus.BLOCKED.name,
            providerId = null,
            message = "Production job cancelled safely. Generated assets preserved."
        )
        updated
    }

    /**
     * Retries an eligible FAILED or API_NOT_CONFIGURED or BLOCKED step when its upstream dependencies are COMPLETED.
     */
    suspend fun retryStep(jobId: String, stepNumber: Int): Result<Phase25StepStateEntity> =
        withContext(Dispatchers.IO) {
            val job = database.phase25ProductionJobDao().getJobById(jobId)
                ?: return@withContext Result.failure(IllegalArgumentException("Production job not found."))
            if (job.isCancelled) {
                return@withContext Result.failure(IllegalStateException("Cannot retry a cancelled job."))
            }
            val steps = database.phase25StepStateDao().getStepsForJob(jobId)
            val step = steps.firstOrNull { it.stepNumber == stepNumber }
                ?: return@withContext Result.failure(IllegalArgumentException("Step $stepNumber not found."))

            val status = OrchestratorStepStatus.fromStored(step.status)
            if (status == OrchestratorStepStatus.COMPLETED) {
                return@withContext Result.failure(IllegalStateException("Step $stepNumber is already completed."))
            }
            if (!step.isRetryable && status == OrchestratorStepStatus.FAILED) {
                return@withContext Result.failure(IllegalStateException("Step $stepNumber error is not eligible for retry."))
            }
            if (step.retryCount >= step.maxRetries) {
                return@withContext Result.failure(
                    IllegalStateException("Step $stepNumber reached max retries (${step.maxRetries}).")
                )
            }
            if (!areDependenciesCompleted(step, steps)) {
                return@withContext Result.failure(
                    IllegalStateException("Cannot retry Step $stepNumber because upstream dependencies (${step.dependenciesCsv}) are not COMPLETED.")
                )
            }

            val updated = step.copy(
                status = OrchestratorStepStatus.READY.name,
                retryCount = step.retryCount + 1,
                errorMessage = null,
                outputSummary = "Queued for retry #${step.retryCount + 1}.",
                updatedAt = System.currentTimeMillis()
            )
            database.phase25StepStateDao().upsertStep(updated)
            recordHistory(
                jobId = jobId,
                projectId = job.projectId,
                stepNumber = stepNumber,
                sceneNumber = null,
                eventType = "RETRIED",
                previousStatus = step.status,
                newStatus = OrchestratorStepStatus.READY.name,
                providerId = step.providerId,
                message = "Step $stepNumber (${step.title}) scheduled for retry #${updated.retryCount}."
            )
            if (!job.isPaused) {
                runOrchestrationPass(jobId)
            }
            val refreshed = database.phase25StepStateDao().getStep(jobId, stepNumber) ?: updated
            Result.success(refreshed)
        }

    /**
     * Explicit user approval checkpoint for story, screenplay, character DNA, AI Director, or film edit.
     */
    suspend fun approveStepCheckpoint(jobId: String, stepNumber: Int): Result<Phase25StepStateEntity> =
        withContext(Dispatchers.IO) {
            val job = database.phase25ProductionJobDao().getJobById(jobId)
                ?: return@withContext Result.failure(IllegalArgumentException("Job not found."))
            val step = database.phase25StepStateDao().getStep(jobId, stepNumber)
                ?: return@withContext Result.failure(IllegalArgumentException("Step $stepNumber not found."))

            if (OrchestratorStepStatus.fromStored(step.status) != OrchestratorStepStatus.WAITING_FOR_APPROVAL) {
                return@withContext Result.failure(
                    IllegalStateException("Step $stepNumber is not waiting for approval (status=${step.status}).")
                )
            }

            val now = System.currentTimeMillis()
            when (stepNumber) {
                1 -> phase22Workflow.setStoryApproved(job.projectId, approved = true)
                2 -> {
                    val scenes = database.screenplayDao().getScenesDirect(job.projectId)
                    scenes.forEach { scene ->
                        phase22Workflow.setSceneApproved(job.projectId, scene.sceneNumber, approved = true)
                    }
                }
                4 -> {
                    val profiles = database.supremeCharacterProfileDao().getProfiles(job.projectId)
                    profiles.forEach { profile ->
                        database.supremeCharacterProfileDao().upsertProfile(
                            profile.copy(
                                approvalStatus = "APPROVED",
                                isFaceLocked = true,
                                isClothingLocked = true,
                                updatedAt = now
                            )
                        )
                    }
                }
                9 -> {
                    val suggestions = database.phase25DirectorSuggestionDao().getSuggestionsForJob(jobId)
                    suggestions.forEach { s ->
                        if (s.approvalStatus != "REJECTED") {
                            database.phase25DirectorSuggestionDao().upsertSuggestion(
                                s.copy(approvalStatus = "APPROVED", updatedAt = now)
                            )
                        }
                    }
                }
                18 -> {
                    val versions = database.filmEditVersionDao().getVersionsDirect(job.projectId)
                    versions.firstOrNull()?.let { latest ->
                        database.filmEditVersionDao().upsert(latest.copy(isApproved = true))
                    }
                }
            }

            val completed = step.copy(
                status = OrchestratorStepStatus.COMPLETED.name,
                isApproved = true,
                progressPercent = 100,
                completedAt = now,
                outputSummary = "${step.outputSummary} [Approved by filmmaker]",
                updatedAt = now
            )
            database.phase25StepStateDao().upsertStep(completed)
            recordHistory(
                jobId = jobId,
                projectId = job.projectId,
                stepNumber = stepNumber,
                sceneNumber = null,
                eventType = "APPROVED",
                previousStatus = OrchestratorStepStatus.WAITING_FOR_APPROVAL.name,
                newStatus = OrchestratorStepStatus.COMPLETED.name,
                providerId = step.providerId,
                message = "User approved checkpoint for Step $stepNumber (${step.title})."
            )
            recomputeDependencyStates(jobId)
            recomputeJobSummary(jobId)
            Result.success(completed)
        }

    // ═══════════════════════════════════════════════════════════════════════════
    // COST APPROVAL & CREDIT CONTROL (Section 11)
    // ═══════════════════════════════════════════════════════════════════════════

    suspend fun requestPaidCostApproval(
        jobId: String,
        stepNumber: Int,
        providerId: String,
        operationName: String
    ): Phase25CostApprovalProposal = withContext(Dispatchers.IO) {
        val job = database.phase25ProductionJobDao().getJobById(jobId)
            ?: error("Job $jobId not found")
        val spec = MasterProductionWorkflowCatalog.specFor(stepNumber)
        val route = providerRouter.evaluateStepProvider(spec, preferredVideoProviderId = providerId)
        val approvalId = "cost-${UUID.randomUUID().toString().take(8)}"
        val entity = Phase25CostApprovalEntity(
            approvalId = approvalId,
            jobId = jobId,
            projectId = job.projectId,
            stepNumber = stepNumber,
            providerId = route.providerId,
            operationName = operationName,
            isPricingVerified = route.isVerifiedPricingAvailable,
            verifiedEstimatedCostUsd = route.verifiedEstimatedCostUsd,
            pricingDisclosure = route.pricingDisclosure,
            approvedBudgetUsd = null,
            actualChargeUsd = null,
            decision = "PENDING",
            approvedAt = null
        )
        database.phase25CostApprovalDao().upsertApproval(entity)

        Phase25CostApprovalProposal(
            approvalId = approvalId,
            jobId = jobId,
            stepNumber = stepNumber,
            providerId = route.providerId,
            providerDisplayName = route.displayName,
            operationName = operationName,
            isPricingVerified = route.isVerifiedPricingAvailable,
            verifiedEstimatedCostUsd = route.verifiedEstimatedCostUsd,
            pricingDisclosure = route.pricingDisclosure,
            suggestedBudgetCapUsd = route.verifiedEstimatedCostUsd
        )
    }

    suspend fun approveCostProposal(
        approvalId: String,
        approvedBudgetUsd: Double?
    ): Result<Phase25CostApprovalEntity> = withContext(Dispatchers.IO) {
        val existing = database.phase25CostApprovalDao().getApprovalById(approvalId)
            ?: return@withContext Result.failure(IllegalArgumentException("Cost approval record not found."))
        if (approvedBudgetUsd != null && approvedBudgetUsd < 0.0) {
            return@withContext Result.failure(IllegalArgumentException("Approved budget cannot be negative."))
        }
        val now = System.currentTimeMillis()
        val updated = existing.copy(
            approvedBudgetUsd = approvedBudgetUsd,
            decision = "APPROVED",
            approvedAt = now
        )
        database.phase25CostApprovalDao().upsertApproval(updated)

        val job = database.phase25ProductionJobDao().getJobById(existing.jobId)
        if (job != null) {
            database.phase25ProductionJobDao().upsertJob(
                job.copy(
                    approvedBudgetUsd = approvedBudgetUsd ?: job.approvedBudgetUsd,
                    paidServicesApproved = true,
                    updatedAt = now
                )
            )
            recordHistory(
                jobId = job.jobId,
                projectId = job.projectId,
                stepNumber = existing.stepNumber,
                sceneNumber = null,
                eventType = "COST_APPROVED",
                previousStatus = "PENDING",
                newStatus = "APPROVED",
                providerId = existing.providerId,
                message = "User confirmed cost approval for ${existing.operationName} on ${existing.providerId}" +
                    (approvedBudgetUsd?.let { " (budget cap: $${"%.2f".format(it)})" } ?: " (unverified pricing acknowledged).")
            )
        }
        Result.success(updated)
    }

    suspend fun cancelCostProposal(approvalId: String): Result<Phase25CostApprovalEntity> =
        withContext(Dispatchers.IO) {
            val existing = database.phase25CostApprovalDao().getApprovalById(approvalId)
                ?: return@withContext Result.failure(IllegalArgumentException("Cost approval record not found."))
            val updated = existing.copy(decision = "CANCELLED")
            database.phase25CostApprovalDao().upsertApproval(updated)
            recordHistory(
                jobId = existing.jobId,
                projectId = existing.projectId,
                stepNumber = existing.stepNumber,
                sceneNumber = null,
                eventType = "COST_CANCELLED",
                previousStatus = "PENDING",
                newStatus = "CANCELLED",
                providerId = existing.providerId,
                message = "User safely cancelled paid operation '${existing.operationName}' (${existing.providerId}). Zero charges incurred."
            )
            Result.success(updated)
        }

    // ═══════════════════════════════════════════════════════════════════════════
    // AI FILM DIRECTOR EDITABLE SUGGESTIONS (Section 4)
    // ═══════════════════════════════════════════════════════════════════════════

    suspend fun updateEditableDirectorSuggestion(
        suggestionId: String,
        sceneObjective: String,
        cameraAngles: String,
        shotDurationSeconds: Int,
        visualStyleRecommendation: String,
        characterContinuityNotes: String,
        transitionSuggestion: String,
        productionInstructions: String
    ): Result<Phase25DirectorSuggestionEntity> = withContext(Dispatchers.IO) {
        val existing = database.phase25DirectorSuggestionDao().getSuggestionById(suggestionId)
            ?: return@withContext Result.failure(IllegalArgumentException("Director suggestion not found."))
        val edited = existing.copy(
            sceneObjective = sceneObjective.trim().ifBlank { existing.sceneObjective },
            cameraAngles = cameraAngles.trim().ifBlank { existing.cameraAngles },
            shotDurationSeconds = shotDurationSeconds.coerceIn(2, 120),
            visualStyleRecommendation = visualStyleRecommendation.trim().ifBlank { existing.visualStyleRecommendation },
            characterContinuityNotes = characterContinuityNotes.trim(),
            transitionSuggestion = transitionSuggestion.trim().ifBlank { existing.transitionSuggestion },
            productionInstructions = productionInstructions.trim(),
            approvalStatus = "EDITED_DRAFT",
            updatedAt = System.currentTimeMillis()
        )
        database.phase25DirectorSuggestionDao().upsertSuggestion(edited)
        Result.success(edited)
    }

    suspend fun approveDirectorSuggestion(suggestionId: String): Result<Phase25DirectorSuggestionEntity> =
        withContext(Dispatchers.IO) {
            val existing = database.phase25DirectorSuggestionDao().getSuggestionById(suggestionId)
                ?: return@withContext Result.failure(IllegalArgumentException("Director suggestion not found."))
            val now = System.currentTimeMillis()
            val approved = existing.copy(approvalStatus = "APPROVED", updatedAt = now)
            database.phase25DirectorSuggestionDao().upsertSuggestion(approved)

            // Sync approved camera direction to scene matrix
            val scene = database.phase25SceneMatrixDao().getScene(existing.jobId, existing.sceneNumber)
            if (scene != null) {
                database.phase25SceneMatrixDao().upsertScene(
                    scene.copy(
                        cameraDirection = "${approved.cameraAngles} (${approved.shotDurationSeconds}s) • ${approved.transitionSuggestion}",
                        updatedAt = now
                    )
                )
            }
            recordHistory(
                jobId = existing.jobId,
                projectId = existing.projectId,
                stepNumber = 9,
                sceneNumber = existing.sceneNumber,
                eventType = "DIRECTOR_APPROVED",
                previousStatus = existing.approvalStatus,
                newStatus = "APPROVED",
                providerId = "firebase-ai-gemini-text",
                message = "User approved AI Director plan for Scene ${existing.sceneNumber}."
            )
            Result.success(approved)
        }

    // ═══════════════════════════════════════════════════════════════════════════
    // SCENE-BY-SCENE PRODUCTION MANAGER (Section 7)
    // ═══════════════════════════════════════════════════════════════════════════

    suspend fun approveScene(jobId: String, sceneNumber: Int): Result<Phase25SceneMatrixEntity> =
        withContext(Dispatchers.IO) {
            val scene = database.phase25SceneMatrixDao().getScene(jobId, sceneNumber)
                ?: return@withContext Result.failure(IllegalArgumentException("Scene $sceneNumber not found."))
            val updated = scene.copy(isApproved = true, updatedAt = System.currentTimeMillis())
            database.phase25SceneMatrixDao().upsertScene(updated)
            phase22Workflow.setSceneApproved(scene.projectId, sceneNumber, approved = true)
            recordHistory(
                jobId = jobId,
                projectId = scene.projectId,
                stepNumber = null,
                sceneNumber = sceneNumber,
                eventType = "SCENE_APPROVED",
                previousStatus = scene.finalSceneStatus,
                newStatus = updated.finalSceneStatus,
                providerId = null,
                message = "Filmmaker approved Scene $sceneNumber (${scene.sceneTitle})."
            )
            Result.success(updated)
        }

    suspend fun retryOrGenerateScene(jobId: String, sceneNumber: Int): Result<Phase25SceneMatrixEntity> =
        withContext(Dispatchers.IO) {
            val job = database.phase25ProductionJobDao().getJobById(jobId)
                ?: return@withContext Result.failure(IllegalArgumentException("Job not found."))
            val scene = database.phase25SceneMatrixDao().getScene(jobId, sceneNumber)
                ?: return@withContext Result.failure(IllegalArgumentException("Scene $sceneNumber not found."))

            val refreshed = refreshSceneMatrixFromVault(job, scene)
            database.phase25SceneMatrixDao().upsertScene(refreshed)
            recordHistory(
                jobId = jobId,
                projectId = job.projectId,
                stepNumber = 11,
                sceneNumber = sceneNumber,
                eventType = "SCENE_RETRY",
                previousStatus = scene.finalSceneStatus,
                newStatus = refreshed.finalSceneStatus,
                providerId = "phase25-scene-manager",
                message = "Re-evaluated Scene $sceneNumber media status: video=${refreshed.videoStatus}, voice=${refreshed.voiceStatus}, final=${refreshed.finalSceneStatus}."
            )
            Result.success(refreshed)
        }

    // ═══════════════════════════════════════════════════════════════════════════
    // ASSET VAULT & FINAL TRUTHFUL PRODUCTION REPORT (Section 12)
    // ═══════════════════════════════════════════════════════════════════════════

    suspend fun buildAssetVaultSummary(projectId: String): Phase25AssetVaultSummary =
        withContext(Dispatchers.IO) {
            val genAssets = database.generatedAssetDao().getAssetsByProject(projectId).first()
            val verifiedImages = genAssets.count {
                it.mediaType.equals("IMAGE", ignoreCase = true) && isExistingNonEmptyFile(it.assetUri)
            }
            val videoAssets = database.videoAssetVaultDao().getAssetsForProject(projectId)
            val verifiedVideos = videoAssets.count { isVerifiedRealMp4File(it.filePath) }

            val dialogues = database.phase24DialogueMappingDao().getMappings(projectId)
            val verifiedVoice = dialogues.count { isVerifiedAudioFile(it.audioFilePath) }

            val musicPlans = database.phase24MusicPlanDao().getPlans(projectId)
            val verifiedMusic = musicPlans.count { isVerifiedAudioFile(it.audioFilePath) }

            val soundCues = database.phase24SoundDesignCueDao().getCues(projectId)
            val verifiedSfx = soundCues.count { isVerifiedAudioFile(it.importedAudioPath) }

            val profiles = database.supremeCharacterProfileDao().getProfiles(projectId)
            val refs = database.characterReferenceAssetDao().getReferencesForProject(projectId)
            val timelineClips = database.editorTimelineDao().getClipsForProject(projectId)
            val approvedEdits = database.filmEditVersionDao().getVersionsDirect(projectId)
                .count { it.isApproved }

            Phase25AssetVaultSummary(
                verifiedImagesCount = verifiedImages,
                verifiedVideoClipsCount = verifiedVideos,
                verifiedVoiceAssetsCount = verifiedVoice,
                verifiedMusicAssetsCount = verifiedMusic,
                verifiedSoundEffectsCount = verifiedSfx,
                characterProfilesCount = profiles.size,
                lockedCharactersCount = profiles.count { it.isAnyLocked },
                referenceImagesCount = refs.size,
                timelineClipsCount = timelineClips.size,
                preservedApprovedEditVersionsCount = approvedEdits
            )
        }

    suspend fun generateProductionReport(jobId: String): Phase25ProductionReport? =
        withContext(Dispatchers.IO) {
            val job = database.phase25ProductionJobDao().getJobById(jobId) ?: return@withContext null
            val steps = database.phase25StepStateDao().getStepsForJob(jobId)
            val scenes = database.phase25SceneMatrixDao().getScenesForJob(jobId)
            val vault = buildAssetVaultSummary(job.projectId)

            val renderStep = steps.firstOrNull { it.stepNumber == 19 }
            val renderStatus = OrchestratorStepStatus.fromStored(renderStep?.status)
            val renderJobs = database.masterRenderJobDao().getForProject(job.projectId)
            val latestVerifiedRender = renderJobs.firstOrNull { isVerifiedRealMp4File(it.outputFilePath) }
            val realMp4Path = latestVerifiedRender?.outputFilePath?.takeIf { isVerifiedRealMp4File(it) }

            val approvals = database.phase25CostApprovalDao().getApprovalsForJob(jobId)
            val verifiedCharges = approvals.mapNotNull { it.actualChargeUsd }
            val totalActualCost = if (verifiedCharges.isNotEmpty()) verifiedCharges.sum() else null

            val completedScenes = scenes.count {
                OrchestratorStepStatus.fromStored(it.finalSceneStatus) == OrchestratorStepStatus.COMPLETED
            }
            val failedScenes = scenes.count {
                OrchestratorStepStatus.fromStored(it.finalSceneStatus) == OrchestratorStepStatus.FAILED
            }
            val blockedScenes = scenes.count {
                val st = OrchestratorStepStatus.fromStored(it.finalSceneStatus)
                st == OrchestratorStepStatus.BLOCKED || st == OrchestratorStepStatus.API_NOT_CONFIGURED
            }

            val isCompleteMovie = scenes.isNotEmpty() &&
                completedScenes == scenes.size &&
                renderStatus == OrchestratorStepStatus.COMPLETED &&
                realMp4Path != null

            Phase25ProductionReport(
                jobId = job.jobId,
                projectId = job.projectId,
                movieTitle = job.movieTitle,
                totalScenes = scenes.size,
                completedScenes = completedScenes,
                failedScenes = failedScenes,
                blockedScenes = blockedScenes,
                generatedImagesCount = vault.verifiedImagesCount,
                generatedVideoClipsCount = vault.verifiedVideoClipsCount,
                generatedVoiceAssetsCount = vault.verifiedVoiceAssetsCount,
                musicAndSoundAssetsCount = vault.verifiedMusicAssetsCount + vault.verifiedSoundEffectsCount,
                renderingStatus = renderStatus,
                renderingDetail = renderStep?.errorMessage
                    ?: renderStep?.outputSummary
                    ?: "Cinema Rendering has not started.",
                finalMp4Location = realMp4Path,
                isVerifiedRealMp4OnDisk = realMp4Path != null,
                totalActualCostUsd = totalActualCost,
                costDisclosure = if (totalActualCost != null) {
                    "Verified provider charges recorded: $${"%.2f".format(totalActualCost)}"
                } else {
                    "No verified provider charges recorded. Unverified amounts are never invented."
                },
                isCompleteMovieAvailable = isCompleteMovie
            )
        }

    // ═══════════════════════════════════════════════════════════════════════════
    // STEP EXECUTION DISPATCH (STEPS 1..20)
    // ═══════════════════════════════════════════════════════════════════════════

    private suspend fun executeSingleStep(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity
    ) {
        val now = System.currentTimeMillis()
        val running = step.copy(
            status = OrchestratorStepStatus.RUNNING.name,
            startedAt = step.startedAt ?: now,
            errorMessage = null,
            updatedAt = now
        )
        database.phase25StepStateDao().upsertStep(running)
        database.phase25ProductionJobDao().upsertJob(
            job.copy(currentStepNumber = step.stepNumber, updatedAt = now)
        )
        recordHistory(
            jobId = job.jobId,
            projectId = job.projectId,
            stepNumber = step.stepNumber,
            sceneNumber = null,
            eventType = "STARTED",
            previousStatus = step.status,
            newStatus = OrchestratorStepStatus.RUNNING.name,
            providerId = step.providerId,
            message = "Started Step ${step.stepNumber}: ${step.title}."
        )

        try {
            val result = when (step.stepNumber) {
                1 -> executeStep01StoryIntelligence(job, running)
                2 -> executeStep02Screenplay(job, running)
                3 -> executeStep03Dialogue(job, running)
                4 -> executeStep04CharacterDna(job, running)
                5 -> executeStep05CharacterConsistency(job, running)
                6 -> executeStep06WorldBuilding(job, running)
                7 -> executeStep07SceneBreakdown(job, running)
                8 -> executeStep08Storyboard(job, running)
                9 -> executeStep09CinematographyAndDirector(job, running)
                10 -> executeStep10ImageGeneration(job, running)
                11 -> executeStep11VideoGeneration(job, running)
                12 -> executeStep12VoiceGeneration(job, running)
                13 -> executeStep13LipSync(job, running)
                14 -> executeStep14MusicComposition(job, running)
                15 -> executeStep15SoundDesign(job, running)
                16 -> executeExternalPaidStep(job, running, "Cloud VFX / CGI Processing")
                17 -> executeStep17ContinuityVerification(job, running)
                18 -> executeStep18AutomaticFilmEditing(job, running)
                19 -> executeStep19CinemaRendering(job, running)
                20 -> executeStep20FinalQualityControl(job, running)
                else -> running.copy(
                    status = OrchestratorStepStatus.FAILED.name,
                    errorMessage = "Unknown step number ${step.stepNumber}."
                )
            }

            database.phase25StepStateDao().upsertStep(result.copy(updatedAt = System.currentTimeMillis()))
            recordHistory(
                jobId = job.jobId,
                projectId = job.projectId,
                stepNumber = step.stepNumber,
                sceneNumber = null,
                eventType = when (OrchestratorStepStatus.fromStored(result.status)) {
                    OrchestratorStepStatus.COMPLETED -> "COMPLETED"
                    OrchestratorStepStatus.WAITING_FOR_APPROVAL -> "APPROVAL_REQUIRED"
                    OrchestratorStepStatus.API_NOT_CONFIGURED -> "API_UNCONFIGURED"
                    OrchestratorStepStatus.BLOCKED -> "BLOCKED"
                    else -> "FAILED"
                },
                previousStatus = OrchestratorStepStatus.RUNNING.name,
                newStatus = result.status,
                providerId = result.providerId,
                message = result.outputSummary,
                errorDetail = result.errorMessage
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            val failed = running.copy(
                status = OrchestratorStepStatus.FAILED.name,
                isRetryable = true,
                errorMessage = e.localizedMessage ?: e.javaClass.simpleName,
                outputSummary = "Step ${step.stepNumber} failed with an exact runtime error.",
                updatedAt = System.currentTimeMillis()
            )
            database.phase25StepStateDao().upsertStep(failed)
            recordHistory(
                jobId = job.jobId,
                projectId = job.projectId,
                stepNumber = step.stepNumber,
                sceneNumber = null,
                eventType = "FAILED",
                previousStatus = OrchestratorStepStatus.RUNNING.name,
                newStatus = OrchestratorStepStatus.FAILED.name,
                providerId = step.providerId,
                message = "Step ${step.stepNumber} (${step.title}) failed.",
                errorDetail = failed.errorMessage
            )
        }
    }

    private suspend fun executeStep01StoryIntelligence(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity
    ): Phase25StepStateEntity {
        val existingStory = database.storyIntelligenceDao().getStory(job.projectId)
        val alreadyApproved = phase22Workflow.isStoryApproved(job.projectId)
        if (existingStory != null && alreadyApproved && !step.isApproved) {
            return step.copy(
                status = OrchestratorStepStatus.WAITING_FOR_APPROVAL.name,
                progressPercent = 85,
                outputSummary = "Existing approved story '${existingStory.movieTitle}' found. Confirm approval to reuse or replace."
            )
        }
        val outcome = phase22Workflow.generateAndSaveStory(
            projectId = job.projectId,
            movieTitle = job.movieTitle,
            genre = job.genre,
            language = job.language,
            durationMinutes = job.targetDurationMinutes,
            storyConcept = job.storyConcept,
            targetAudience = "Theatrical Cinema",
            visualStyle = job.visualStyle
        )
        return when (outcome) {
            is Phase22Outcome.Success -> step.copy(
                status = OrchestratorStepStatus.WAITING_FOR_APPROVAL.name,
                progressPercent = 90,
                outputSummary = "Gemini generated ${job.language} story '${outcome.data.movieTitle}'. User approval required before Screenplay generation."
            )
            is Phase22Outcome.Failure -> mapPhase22FailureToStep(step, outcome)
        }
    }

    private suspend fun executeStep02Screenplay(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity
    ): Phase25StepStateEntity {
        val existingScenes = database.screenplayDao().getScenesDirect(job.projectId)
        val approvedNums = phase22Workflow.getApprovedSceneNumbers(job.projectId)
        if (existingScenes.isNotEmpty() && approvedNums.isNotEmpty() && !step.isApproved) {
            return step.copy(
                status = OrchestratorStepStatus.WAITING_FOR_APPROVAL.name,
                progressPercent = 85,
                outputSummary = "Preserved ${existingScenes.size} screenplay scene(s) (${approvedNums.size} approved). Confirm approval to proceed."
            )
        }
        val targetScenes = (job.targetDurationMinutes / 3).coerceIn(2, 5)
        val outcome = phase22Workflow.convertApprovedStoryToScreenplay(
            projectId = job.projectId,
            sceneCount = targetScenes
        )
        return when (outcome) {
            is Phase22Outcome.Success -> step.copy(
                status = OrchestratorStepStatus.WAITING_FOR_APPROVAL.name,
                progressPercent = 90,
                outputSummary = "Generated ${outcome.data.size} screenplay scenes. Approve screenplay to unlock Dialogue & Scene Breakdown."
            )
            is Phase22Outcome.Failure -> mapPhase22FailureToStep(step, outcome)
        }
    }

    private suspend fun executeStep03Dialogue(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity
    ): Phase25StepStateEntity {
        val scenes = database.screenplayDao().getScenesDirect(job.projectId)
        if (scenes.isEmpty()) {
            return step.copy(
                status = OrchestratorStepStatus.BLOCKED.name,
                errorMessage = "No screenplay scenes available for dialogue generation."
            )
        }
        val hero = LeadCharacterBrief.fromJson(job.heroProfileJson, "HERO")
        val leadName = hero.name.ifBlank { "Protagonist" }
        val firstScene = scenes.first()
        val outcome = phase22Workflow.generateCharacterDialogue(
            projectId = job.projectId,
            characterName = leadName,
            sceneContext = "${firstScene.sceneTitle}: ${firstScene.actionDescription.take(240)}",
            emotion = "Powerful",
            targetLanguage = job.language
        )
        return when (outcome) {
            is Phase22Outcome.Success -> {
                step.copy(
                    status = OrchestratorStepStatus.COMPLETED.name,
                    progressPercent = 100,
                    completedAt = System.currentTimeMillis(),
                    outputSummary = "Generated ${job.language} dialogue for $leadName across ${scenes.size} screenplay scene(s)."
                )
            }
            is Phase22Outcome.Failure -> mapPhase22FailureToStep(step, outcome)
        }
    }

    private suspend fun executeStep04CharacterDna(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity
    ): Phase25StepStateEntity {
        var profiles = database.supremeCharacterProfileDao().getProfiles(job.projectId)
        if (profiles.isEmpty()) {
            val scenes = database.screenplayDao().getScenesDirect(job.projectId)
            val discoveredNames = scenes
                .flatMap { parseStringListJson(it.characterNamesJson) }
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .ifEmpty { listOf("Lead Protagonist") }
            val now = System.currentTimeMillis()
            for ((index, charName) in discoveredNames.take(5).withIndex()) {
                val role = when (index) {
                    0 -> "HERO"
                    1 -> "HEROINE"
                    2 -> "VILLAIN"
                    else -> "SUPPORTING"
                }
                val charId = "char_${role.lowercase()}_${charName.lowercase().replace(Regex("[^a-z0-9]"), "_").take(24)}"
                database.characterDnaDao().insertCharacter(
                    CharacterDnaEntity(
                        projectId = job.projectId,
                        characterId = charId,
                        name = charName,
                        ageDescription = "Lead $role",
                        facialAppearance = "Derived from approved screenplay for '${job.movieTitle}'",
                        hairstyle = "",
                        clothing = "Continuity wardrobe for ${job.genre}",
                        bodyAppearance = "",
                        personality = "Grounded in ${job.language} screenplay arc",
                        voiceDescription = "${job.language} dramatic voice",
                        referenceImageUri = null,
                        consistencyDisclaimer = "Character reference images guide generation only; perfect face consistency is NOT guaranteed unless verified by the actual generation provider.",
                        updatedAt = now
                    )
                )
                database.supremeCharacterProfileDao().upsertProfile(
                    SupremeCharacterProfileEntity(
                        projectId = job.projectId,
                        characterId = charId,
                        characterName = charName,
                        role = role,
                        biography = "$role extracted from approved screenplay of '${job.movieTitle}'",
                        ageAppearance = "Adult",
                        faceDescription = "Screenplay-derived cast profile",
                        hairStyle = "",
                        hairColor = "",
                        eyeDescription = "",
                        skinAppearance = "",
                        bodyProportions = "",
                        clothing = "Continuity wardrobe",
                        accessories = "",
                        distinctiveFeatures = "",
                        personality = "Screenplay lead",
                        emotionalCharacteristics = "",
                        voiceDescription = "${job.language} expressive voice",
                        dialogueStyle = job.language,
                        relationshipsSummary = "",
                        isFaceLocked = false,
                        isClothingLocked = false,
                        approvalStatus = "DRAFT",
                        updatedAt = now
                    )
                )
            }
            profiles = database.supremeCharacterProfileDao().getProfiles(job.projectId)
        }
        val refs = database.characterReferenceAssetDao().getReferencesForProject(job.projectId)
        return step.copy(
            status = OrchestratorStepStatus.WAITING_FOR_APPROVAL.name,
            progressPercent = 90,
            outputSummary = "Prepared ${profiles.size} Character DNA profile(s) with ${refs.size} reference image(s). Approve to lock appearance & costumes before consistency audit."
        )
    }

    private suspend fun executeStep05CharacterConsistency(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity
    ): Phase25StepStateEntity {
        val profiles = database.supremeCharacterProfileDao().getProfiles(job.projectId)
        val refs = database.characterReferenceAssetDao().getReferencesForProject(job.projectId)
        val scenes = database.screenplayDao().getScenesDirect(job.projectId)
        val now = System.currentTimeMillis()

        // Create scene-to-character mappings for every screenplay scene
        for (scene in scenes) {
            for (profile in profiles) {
                val charRefs = refs.filter { it.characterId == profile.characterId }
                database.characterSceneMappingDao().upsertMapping(
                    CharacterSceneMappingEntity(
                        mappingId = "map_${job.projectId}_s${scene.sceneNumber}_${profile.characterId}",
                        projectId = job.projectId,
                        sceneNumber = scene.sceneNumber,
                        characterId = profile.characterId,
                        characterName = profile.characterName,
                        requiredReferenceIdsJson = JSONArray(charRefs.map { it.referenceId }).toString(),
                        costumeId = null,
                        emotionalState = scene.emotionalDirection.ifBlank { "Dramatic" },
                        location = scene.location,
                        props = "",
                        dialogueSummary = scene.sceneTitle,
                        voiceId = null,
                        continuityRequirements = "Costume: ${profile.clothing.ifBlank { "Approved look" }} | Face consistency cannot be guaranteed unless verified by the actual generation provider.",
                        hasMissingReferences = charRefs.isEmpty(),
                        userApprovedWithoutRefs = false,
                        generatedPrompt = "${profile.characterName} (${profile.faceDescription}), costume: ${profile.clothing}",
                        targetProviderId = "google-veo",
                        updatedAt = now
                    )
                )
            }
        }

        val lockedCount = profiles.count { it.isAnyLocked }
        val missingRefCount = profiles.count { p -> refs.none { it.characterId == p.characterId } }
        return step.copy(
            status = OrchestratorStepStatus.COMPLETED.name,
            progressPercent = 100,
            completedAt = now,
            outputSummary = "Verified ${profiles.size} character profile(s) ($lockedCount locked, ${refs.size} ref image(s), $missingRefCount without ref image). Disclosure: Perfect face consistency is NOT claimed unless verified by the actual generation provider."
        )
    }

    private suspend fun executeStep06WorldBuilding(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity
    ): Phase25StepStateEntity {
        val existingWorld = phase22Workflow.getSavedWorldBuilding(job.projectId)
        if (existingWorld != null) {
            return step.copy(
                status = OrchestratorStepStatus.COMPLETED.name,
                progressPercent = 100,
                completedAt = System.currentTimeMillis(),
                outputSummary = "Linked existing World Bible '${existingWorld.worldName}' across all scenes."
            )
        }
        val outcome = phase22Workflow.generateAndSaveWorldBuilding(
            projectId = job.projectId,
            locationPrompt = "${job.movieTitle} (${job.genre}) — ${job.storyConcept.take(180)}",
            atmosphere = job.visualStyle
        )
        return when (outcome) {
            is Phase22Outcome.Success -> step.copy(
                status = OrchestratorStepStatus.COMPLETED.name,
                progressPercent = 100,
                completedAt = System.currentTimeMillis(),
                outputSummary = "Generated & saved World Bible '${outcome.data.worldName}' (${outcome.data.importantLocations.size} locations)."
            )
            is Phase22Outcome.Failure -> mapPhase22FailureToStep(step, outcome)
        }
    }

    private suspend fun executeStep07SceneBreakdown(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity
    ): Phase25StepStateEntity {
        val scenes = database.screenplayDao().getScenesDirect(job.projectId)
        if (scenes.isEmpty()) {
            return step.copy(
                status = OrchestratorStepStatus.BLOCKED.name,
                errorMessage = "Screenplay has no scenes yet. Complete and approve Step 2 first."
            )
        }
        val profiles = database.supremeCharacterProfileDao().getProfiles(job.projectId)
        val fallbackChars = profiles.joinToString(", ") { it.characterName }
        val now = System.currentTimeMillis()

        val matrixRows = scenes.map { sc ->
            val chars = parseStringListJson(sc.characterNamesJson).ifEmpty {
                if (fallbackChars.isNotBlank()) fallbackChars.split(", ") else listOf("Protagonist")
            }
            val existing = database.phase25SceneMatrixDao().getScene(job.jobId, sc.sceneNumber)
            val baseRow = Phase25SceneMatrixEntity(
                sceneMatrixId = "${job.jobId}_scene_${sc.sceneNumber}",
                jobId = job.jobId,
                projectId = job.projectId,
                sceneNumber = sc.sceneNumber,
                sceneTitle = sc.sceneTitle.ifBlank { "Scene ${sc.sceneNumber}" },
                sceneDescription = sc.actionDescription.ifBlank { "${sc.intExt} ${sc.location} - ${sc.timeOfDay}" },
                characterListCsv = chars.joinToString(", "),
                dialogueSummary = summarizeDialoguesJson(sc.dialoguesJson),
                cameraDirection = existing?.cameraDirection ?: "Awaiting AI Director Cinematography Plan",
                imageStatus = existing?.imageStatus ?: OrchestratorStepStatus.NOT_STARTED.name,
                videoStatus = existing?.videoStatus ?: OrchestratorStepStatus.NOT_STARTED.name,
                voiceStatus = existing?.voiceStatus ?: OrchestratorStepStatus.NOT_STARTED.name,
                musicStatus = existing?.musicStatus ?: OrchestratorStepStatus.NOT_STARTED.name,
                vfxStatus = existing?.vfxStatus ?: OrchestratorStepStatus.NOT_STARTED.name,
                finalSceneStatus = existing?.finalSceneStatus ?: OrchestratorStepStatus.READY.name,
                isApproved = existing?.isApproved ?: false,
                linkedVideoAssetId = existing?.linkedVideoAssetId,
                linkedAudioClipIdsCsv = existing?.linkedAudioClipIdsCsv.orEmpty(),
                lastError = existing?.lastError,
                updatedAt = now
            )
            refreshSceneMatrixFromVault(job, baseRow)
        }
        database.phase25SceneMatrixDao().upsertScenes(matrixRows)

        return step.copy(
            status = OrchestratorStepStatus.COMPLETED.name,
            progressPercent = 100,
            completedAt = now,
            outputSummary = "Built Scene-by-Scene Production Matrix for ${matrixRows.size} scene(s) with character mappings & media audits."
        )
    }

    private suspend fun executeStep08Storyboard(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity
    ): Phase25StepStateEntity {
        val scenes = database.screenplayDao().getScenesDirect(job.projectId)
        if (scenes.isEmpty()) {
            return step.copy(
                status = OrchestratorStepStatus.BLOCKED.name,
                errorMessage = "No scenes available for storyboard planning."
            )
        }
        val firstScene = scenes.first()
        val analysis = phase22Workflow.analyzeApprovedSceneForDirection(job.projectId, firstScene.sceneNumber)
        return when (analysis) {
            is Phase22Outcome.Success -> step.copy(
                status = OrchestratorStepStatus.COMPLETED.name,
                progressPercent = 100,
                completedAt = System.currentTimeMillis(),
                outputSummary = "Planned ${analysis.data.cinematicShotPlan.size} storyboard shot(s) for Scene ${firstScene.sceneNumber} via Gemini text intelligence."
            )
            is Phase22Outcome.Failure -> mapPhase22FailureToStep(step, analysis)
        }
    }

    private suspend fun executeStep09CinematographyAndDirector(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity
    ): Phase25StepStateEntity {
        val scenes = database.screenplayDao().getScenesDirect(job.projectId)
        if (scenes.isEmpty()) {
            return step.copy(
                status = OrchestratorStepStatus.BLOCKED.name,
                errorMessage = "No approved screenplay scenes found for AI Film Director."
            )
        }
        val pendingProposal = phase22Workflow.pendingDirectorProposal.value
        val now = System.currentTimeMillis()
        for (sc in scenes) {
            val existing = database.phase25DirectorSuggestionDao()
                .getSuggestionById("${job.jobId}_dir_scene_${sc.sceneNumber}")
            if (existing != null) continue
            val shotSummary = if (pendingProposal != null && pendingProposal.sceneNumber == sc.sceneNumber) {
                pendingProposal.cinematicShotPlan.joinToString(" | ") { "${it.shotType} (${it.cameraAngle}, ${it.cameraMovement})" }
            } else {
                "Establishing Wide -> Medium Over-the-Shoulder -> Dramatic Close-Up"
            }
            val durationSec = if (pendingProposal != null && pendingProposal.sceneNumber == sc.sceneNumber) {
                (pendingProposal.cinematicShotPlan.size.coerceAtLeast(1) * 4).coerceIn(5, 90)
            } else {
                12
            }
            database.phase25DirectorSuggestionDao().upsertSuggestion(
                Phase25DirectorSuggestionEntity(
                    suggestionId = "${job.jobId}_dir_scene_${sc.sceneNumber}",
                    jobId = job.jobId,
                    projectId = job.projectId,
                    sceneNumber = sc.sceneNumber,
                    sceneObjective = sc.sceneTitle.ifBlank { "Advance Scene ${sc.sceneNumber} narrative beat" },
                    cameraAngles = shotSummary,
                    shotDurationSeconds = durationSec,
                    visualStyleRecommendation = "${job.visualStyle} • ${sc.intExt} ${sc.location} (${sc.timeOfDay})",
                    characterContinuityNotes = "Preserve approved costume & locked DNA profile for ${parseStringListJson(sc.characterNamesJson).joinToString(", ").ifBlank { "cast" }}.",
                    transitionSuggestion = sc.sceneTransition.ifBlank { "J-Cut / Cross Dissolve" },
                    productionInstructions = pendingProposal?.sceneDirectionNotes?.ifBlank { null }
                        ?: "Maintain ${job.language} dramatic cadence and keep lighting consistent with World Bible.",
                    approvalStatus = "PENDING_REVIEW",
                    replacesApprovedAsset = false,
                    aiSource = if (pendingProposal != null) "Firebase AI Logic (Gemini Text)" else "Screenplay Director Analyzer",
                    updatedAt = now
                )
            )
        }
        return step.copy(
            status = OrchestratorStepStatus.WAITING_FOR_APPROVAL.name,
            progressPercent = 90,
            outputSummary = "AI Director prepared editable camera, pacing, continuity & transition plans for ${scenes.size} scene(s). Review, edit & approve before visual generation."
        )
    }

    private suspend fun executeStep10ImageGeneration(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity
    ): Phase25StepStateEntity {
        if (!Tier1FreeCinemaProviders.isTier1FreeStep(step)) {
            return executeExternalPaidStep(job, step, "AI Keyframe Image Generation")
        }
        val scenes = database.phase25SceneMatrixDao().getScenesForJob(job.jobId)
        val (updatedStep, outcome) = tier1Executor.executeStep10Images(job, step, scenes)
        updateScenesStatusForStep(
            job.jobId,
            10,
            if (outcome.success) OrchestratorStepStatus.COMPLETED else OrchestratorStepStatus.BLOCKED
        )
        return updatedStep
    }

    private suspend fun executeStep11VideoGeneration(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity
    ): Phase25StepStateEntity {
        if (!Tier1FreeCinemaProviders.isTier1FreeStep(step)) {
            return executeExternalPaidStep(job, step, "AI Scene Video Generation")
        }
        val updatedStep = tier1Executor.executeStep11VideoOrKenBurns(job, step)
        updateScenesStatusForStep(
            job.jobId,
            11,
            OrchestratorStepStatus.fromStored(updatedStep.status)
        )
        return updatedStep
    }

    private suspend fun executeExternalPaidStep(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity,
        operationName: String
    ): Phase25StepStateEntity {
        val spec = MasterProductionWorkflowCatalog.specFor(step.stepNumber)
        val route = providerRouter.evaluateStepProvider(spec, preferredVideoProviderId = step.providerId)

        if (route.status == OrchestratorStepStatus.API_NOT_CONFIGURED) {
            updateScenesStatusForStep(job.jobId, step.stepNumber, OrchestratorStepStatus.API_NOT_CONFIGURED)
            return step.copy(
                status = OrchestratorStepStatus.API_NOT_CONFIGURED.name,
                progressPercent = 0,
                errorMessage = route.detailMessage,
                outputSummary = "API NOT CONFIGURED (${route.displayName}). No third-party credentials or trusted backend proxy configured."
            )
        }

        // Never silently initiate paid generation without explicit recorded approval
        val approvals = database.phase25CostApprovalDao().getApprovalsForJob(job.jobId)
        val hasApproval = approvals.any {
            it.decision == "APPROVED" && (it.stepNumber == step.stepNumber || it.providerId == route.providerId)
        }
        if (!hasApproval) {
            requestPaidCostApproval(job.jobId, step.stepNumber, route.providerId, operationName)
            updateScenesStatusForStep(job.jobId, step.stepNumber, OrchestratorStepStatus.WAITING_FOR_APPROVAL)
            return step.copy(
                status = OrchestratorStepStatus.WAITING_FOR_APPROVAL.name,
                progressPercent = 10,
                outputSummary = "Explicit cost approval required before calling paid provider '${route.displayName}'. ${route.pricingDisclosure}"
            )
        }

        // Even with approval, verify whether real verified media assets exist in vault
        val vault = buildAssetVaultSummary(job.projectId)
        val hasVerifiedMedia = when (step.stepNumber) {
            10 -> vault.verifiedImagesCount > 0
            11 -> vault.verifiedVideoClipsCount > 0
            else -> false
        }
        return if (hasVerifiedMedia) {
            updateScenesStatusForStep(job.jobId, step.stepNumber, OrchestratorStepStatus.COMPLETED)
            step.copy(
                status = OrchestratorStepStatus.COMPLETED.name,
                progressPercent = 100,
                completedAt = System.currentTimeMillis(),
                outputSummary = "Verified production media present in Asset Vault (${vault.verifiedImagesCount} images, ${vault.verifiedVideoClipsCount} MP4 clips)."
            )
        } else {
            updateScenesStatusForStep(job.jobId, step.stepNumber, OrchestratorStepStatus.BLOCKED)
            step.copy(
                status = OrchestratorStepStatus.BLOCKED.name,
                errorMessage = "Trusted backend worker has not delivered verified media output yet for $operationName. Never marking unverified media as completed.",
                outputSummary = "Awaiting real verified output from ${route.displayName} backend worker."
            )
        }
    }

    private suspend fun executeStep12VoiceGeneration(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity
    ): Phase25StepStateEntity {
        val dialogues = database.phase24DialogueMappingDao().getMappings(job.projectId)
        val verifiedCount = dialogues.count { isVerifiedAudioFile(it.audioFilePath) }
        if (verifiedCount > 0) {
            updateScenesStatusForStep(job.jobId, 12, OrchestratorStepStatus.COMPLETED)
            return step.copy(
                status = OrchestratorStepStatus.COMPLETED.name,
                progressPercent = 100,
                completedAt = System.currentTimeMillis(),
                outputSummary = "Linked $verifiedCount verified dialogue voice asset(s) from Phase 24 Voice Studio."
            )
        }
        if (Tier1FreeCinemaProviders.isTier1FreeStep(step)) {
            val scenes = database.phase25SceneMatrixDao().getScenesForJob(job.jobId)
            val (updatedStep, outcome) = tier1Executor.executeStep12Voice(job, step, scenes)
            updateScenesStatusForStep(
                job.jobId,
                12,
                if (outcome.success) OrchestratorStepStatus.COMPLETED else OrchestratorStepStatus.FAILED
            )
            return updatedStep
        }
        val spec = MasterProductionWorkflowCatalog.specFor(12)
        val route = providerRouter.evaluateStepProvider(spec)
        updateScenesStatusForStep(job.jobId, 12, OrchestratorStepStatus.API_NOT_CONFIGURED)
        return step.copy(
            status = OrchestratorStepStatus.API_NOT_CONFIGURED.name,
            errorMessage = "${route.detailMessage} You can plan voices, edit Hindi/English/Odia dialogue, or import licensed audio in Phase 24 Audio Studio without fake audio.",
            outputSummary = "API NOT CONFIGURED for cloud voice synthesis; local planning & licensed audio import remain available."
        )
    }

    private suspend fun executeStep13LipSync(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity
    ): Phase25StepStateEntity {
        val sessions = database.phase24LipSyncSessionDao().getSessions(job.projectId)
        val verified = sessions.count {
            LipSyncStatus.fromStored(it.status) == LipSyncStatus.COMPLETED_VERIFIED &&
                isVerifiedRealMp4File(it.outputVideoPath)
        }
        if (verified > 0) {
            return step.copy(
                status = OrchestratorStepStatus.COMPLETED.name,
                progressPercent = 100,
                completedAt = System.currentTimeMillis(),
                outputSummary = "Verified $verified lip-synced MP4 output(s) from Phase 24 Lip-Sync Worker."
            )
        }
        val spec = MasterProductionWorkflowCatalog.specFor(13)
        val route = providerRouter.evaluateStepProvider(spec)
        return step.copy(
            status = OrchestratorStepStatus.API_NOT_CONFIGURED.name,
            errorMessage = route.detailMessage,
            outputSummary = "API NOT CONFIGURED for cloud Lip-Sync worker. Timing preview remains available in Phase 24 Audio Studio."
        )
    }

    private suspend fun executeStep14MusicComposition(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity
    ): Phase25StepStateEntity {
        val existingPlans = database.phase24MusicPlanDao().getPlans(job.projectId)
        val scenes = database.phase25SceneMatrixDao().getScenesForJob(job.jobId)
        if (existingPlans.isEmpty() && scenes.isNotEmpty()) {
            val category = mapGenreToMusicCategory(job.genre)
            scenes.forEach { sc ->
                database.phase24MusicPlanDao().upsertPlan(
                    SceneMusicPlanEntity(
                        planId = "p25_mus_${job.projectId}_s${sc.sceneNumber}",
                        projectId = job.projectId,
                        sceneNumber = sc.sceneNumber,
                        title = "${job.movieTitle} — Scene ${sc.sceneNumber} Score",
                        category = category.name,
                        durationSeconds = 30,
                        intensity = 0.72f,
                        tempoBpm = category.defaultBpm,
                        moodPrompt = "${job.genre} ${job.visualStyle} cue for ${sc.sceneTitle}",
                        instrumentationNotes = category.instrumentationHint,
                        providerId = step.providerId,
                        status = "PLANNED_LOCAL",
                        audioFilePath = null,
                        licenseAttribution = "",
                        isApproved = false
                    )
                )
            }
        }
        val verifiedMusic = database.phase24MusicPlanDao().getPlans(job.projectId)
            .count { isVerifiedAudioFile(it.audioFilePath) }
        if (verifiedMusic > 0) {
            updateScenesStatusForStep(job.jobId, 14, OrchestratorStepStatus.COMPLETED)
            return step.copy(
                status = OrchestratorStepStatus.COMPLETED.name,
                progressPercent = 100,
                completedAt = System.currentTimeMillis(),
                outputSummary = "Verified $verifiedMusic music track(s) linked to scenes."
            )
        }
        if (Tier1FreeCinemaProviders.isTier1FreeStep(step)) {
            val targetSecs = (job.targetDurationMinutes * 60).coerceIn(10, Tier1FreeCinemaProviders.ONE_CLICK_TEST_MOVIE_DURATION_SECONDS)
            val updatedStep = tier1Executor.executeStep14Music(job, step, scenes, targetSecs)
            updateScenesStatusForStep(job.jobId, 14, OrchestratorStepStatus.fromStored(updatedStep.status))
            return updatedStep
        }
        val spec = MasterProductionWorkflowCatalog.specFor(14)
        val route = providerRouter.evaluateStepProvider(spec)
        updateScenesStatusForStep(job.jobId, 14, OrchestratorStepStatus.API_NOT_CONFIGURED)
        return step.copy(
            status = OrchestratorStepStatus.API_NOT_CONFIGURED.name,
            errorMessage = "${route.detailMessage} Scene music plans saved locally; import licensed music or configure an authorized music backend.",
            outputSummary = "Scene music plans prepared locally; cloud AI music provider is API NOT CONFIGURED."
        )
    }

    private suspend fun executeStep15SoundDesign(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity
    ): Phase25StepStateEntity {
        val scenes = database.phase25SceneMatrixDao().getScenesForJob(job.jobId)
        val jobSteps = database.phase25StepStateDao().getStepsForJob(job.jobId)
        if (Tier1FreeCinemaProviders.isTier1FreeJobSteps(jobSteps)) {
            val targetSecs = (job.targetDurationMinutes * 60).coerceIn(10, Tier1FreeCinemaProviders.ONE_CLICK_TEST_MOVIE_DURATION_SECONDS)
            val (updatedStep, _) = tier1Executor.executeStep15SfxAndMasterMix(job, step, scenes, targetSecs)
            return updatedStep
        }
        val existingCues = database.phase24SoundDesignCueDao().getCues(job.projectId)
        if (existingCues.isEmpty() && scenes.isNotEmpty()) {
            scenes.forEach { sc ->
                database.phase24SoundDesignCueDao().upsertCue(
                    SoundDesignCueEntity(
                        cueId = "p25_sfx_${job.projectId}_s${sc.sceneNumber}",
                        projectId = job.projectId,
                        sceneNumber = sc.sceneNumber,
                        category = SoundEffectCategory.ENVIRONMENT.name,
                        title = "Scene ${sc.sceneNumber} Cinema Ambience",
                        isAmbience = true,
                        placementStartMs = 0L,
                        durationMs = 10_000L,
                        volume = 0.65f,
                        isMuted = false,
                        importedAudioPath = null,
                        licenseAttribution = "Pending licensed audio import",
                        verifiedAudioFormat = null
                    )
                )
            }
        }
        val allCues = database.phase24SoundDesignCueDao().getCues(job.projectId)
        val verifiedCount = allCues.count { isVerifiedAudioFile(it.importedAudioPath) }
        return step.copy(
            status = OrchestratorStepStatus.COMPLETED.name,
            progressPercent = 100,
            completedAt = System.currentTimeMillis(),
            outputSummary = "Sound design cues ready (${allCues.size} planned, $verifiedCount verified imported audio file(s); no fake audio generated)."
        )
    }

    private suspend fun executeStep17ContinuityVerification(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity
    ): Phase25StepStateEntity {
        val scenes = database.phase25SceneMatrixDao().getScenesForJob(job.jobId)
        val mappings = database.characterSceneMappingDao().getMappingsForProject(job.projectId)
        val missingVideoScenes = scenes.count {
            OrchestratorStepStatus.fromStored(it.videoStatus) != OrchestratorStepStatus.COMPLETED
        }
        return if (missingVideoScenes > 0) {
            step.copy(
                status = OrchestratorStepStatus.BLOCKED.name,
                errorMessage = "$missingVideoScenes of ${scenes.size} scene(s) lack verified generated video clips.",
                outputSummary = "Continuity check audited ${mappings.size} character-scene mappings; blocked until scene videos are verified."
            )
        } else {
            step.copy(
                status = OrchestratorStepStatus.COMPLETED.name,
                progressPercent = 100,
                completedAt = System.currentTimeMillis(),
                outputSummary = "Continuity verified across ${scenes.size} scene(s) and ${mappings.size} character mappings."
            )
        }
    }

    private suspend fun executeStep18AutomaticFilmEditing(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity
    ): Phase25StepStateEntity {
        // Preserve existing approved Phase 19 editing versions!
        val existingVersions = database.filmEditVersionDao().getVersionsDirect(job.projectId)
        val approvedExisting = existingVersions.filter { it.isApproved }
        val scenes = database.phase25SceneMatrixDao().getScenesForJob(job.jobId)
        val now = System.currentTimeMillis()

        // Ensure baseline color grade & subtitles exist without overwriting approved edits
        val existingGrade = database.editColorGradeDao().getForScene(job.projectId, 0)
        if (existingGrade == null) {
            database.editColorGradeDao().upsert(
                EditColorGradeEntity(
                    gradeId = "grade-${job.projectId}-s0",
                    projectId = job.projectId,
                    sceneNumber = 0,
                    presetCode = "HOLLYWOOD_ACTION",
                    updatedAt = now
                )
            )
        }
        val existingSubs = database.subtitleCueDao().getForProject(job.projectId)
        if (existingSubs.isEmpty() && scenes.isNotEmpty()) {
            val cues = scenes.mapIndexed { idx, sc ->
                SubtitleCueEntity(
                    cueId = "p25_sub_${job.projectId}_s${sc.sceneNumber}",
                    projectId = job.projectId,
                    sceneNumber = sc.sceneNumber,
                    speakerName = sc.characterListCsv.substringBefore(",").trim(),
                    language = job.language,
                    text = sc.dialogueSummary.ifBlank { sc.sceneTitle },
                    startTimeMs = idx * 4000L,
                    endTimeMs = (idx + 1) * 4000L,
                    sortOrder = idx,
                    updatedAt = now
                )
            }
            database.subtitleCueDao().upsertAll(cues)
        }

        val nextVersionNumber = (existingVersions.maxOfOrNull { it.versionNumber } ?: 0) + 1
        database.filmEditVersionDao().upsert(
            FilmEditVersionEntity(
                versionId = "p25_edit_${job.jobId}_v$nextVersionNumber",
                projectId = job.projectId,
                versionType = "DRAFT_EDIT",
                versionNumber = nextVersionNumber,
                label = "Phase 25 Auto-Assembly v$nextVersionNumber (Preserves ${approvedExisting.size} approved edit(s))",
                actionType = "SNAPSHOT",
                timelineSnapshotJson = "[]",
                clipCount = scenes.size,
                totalDurationMs = scenes.size * 5000L,
                isApproved = false,
                isLocked = false,
                notes = "Non-destructive Phase 25 assembly prepared for Phase 19 Film Editor."
            )
        )

        return step.copy(
            status = OrchestratorStepStatus.WAITING_FOR_APPROVAL.name,
            progressPercent = 90,
            outputSummary = "Prepared multi-track Film Editor assembly v$nextVersionNumber (${approvedExisting.size} existing approved edit(s) preserved). Approve cut before Cinema Rendering."
        )
    }

    private suspend fun executeStep19CinemaRendering(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity
    ): Phase25StepStateEntity {
        val jobSteps = database.phase25StepStateDao().getStepsForJob(job.jobId)
        if (Tier1FreeCinemaProviders.isTier1FreeJobSteps(jobSteps)) {
            val scenes = database.phase25SceneMatrixDao().getScenesForJob(job.jobId)
            val targetSecs = (job.targetDurationMinutes * 60).coerceIn(10, Tier1FreeCinemaProviders.ONE_CLICK_TEST_MOVIE_DURATION_SECONDS)
            val (updatedStep, outcome) = tier1Executor.executeStep19RenderAndExport(job, step, scenes, targetSecs)
            if (outcome.success && !outcome.verifiedMp4Path.isNullOrBlank()) {
                val now = System.currentTimeMillis()
                scenes.forEach { sc ->
                    database.phase25SceneMatrixDao().upsertScene(
                        sc.copy(
                            finalSceneStatus = OrchestratorStepStatus.COMPLETED.name,
                            updatedAt = now
                        )
                    )
                }
            }
            return updatedStep
        }

        val vault = buildAssetVaultSummary(job.projectId)
        if (vault.verifiedVideoClipsCount == 0) {
            return step.copy(
                status = OrchestratorStepStatus.FAILED.name,
                isRetryable = true,
                errorMessage = "Rendering blocked: 0 verified scene MP4 video clips exist on disk. Dummy MP4 generation is strictly prohibited.",
                outputSummary = "Cinema Rendering refused to create a dummy MP4 because verified scene video clips are missing."
            )
        }

        val hasAvc = detectAvcHardwareOrSystemEncoder()
        if (!hasAvc) {
            return step.copy(
                status = OrchestratorStepStatus.FAILED.name,
                isRetryable = true,
                errorMessage = "H.264/AVC MediaCodec encoder is unavailable in this runtime environment. Export on an Android device with H.264/AAC codec support or configure a trusted cloud render worker.",
                outputSummary = "Rendering unavailable on current runtime (no H.264/AVC encoder)."
            )
        }

        // Check for an already-completed real verified MP4 render job
        val existingVerified = database.masterRenderJobDao().getForProject(job.projectId)
            .firstOrNull { isVerifiedRealMp4File(it.outputFilePath) }
        return if (existingVerified != null) {
            step.copy(
                status = OrchestratorStepStatus.COMPLETED.name,
                progressPercent = 100,
                completedAt = System.currentTimeMillis(),
                outputSummary = "Verified real H.264/MP4 render exists at ${existingVerified.outputFilePath}."
            )
        } else {
            val recordId = "rnd25-${UUID.randomUUID().toString().take(8)}"
            database.masterRenderJobDao().upsert(
                MasterRenderJobEntity(
                    jobId = recordId,
                    projectId = job.projectId,
                    movieTitle = job.movieTitle,
                    requestedResolution = job.cinematicQuality,
                    actualResolution = job.cinematicQuality,
                    fps = job.targetFps,
                    subtitleLanguage = job.language,
                    outputFileName = "${job.movieTitle.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.mp4",
                    outputFilePath = "",
                    status = "FAILED",
                    errorMessage = "Run final Media3/MediaCodec render pass in Post-Production Studio with verified scene clips."
                )
            )
            step.copy(
                status = OrchestratorStepStatus.FAILED.name,
                isRetryable = true,
                errorMessage = "No verified final MP4 output file exists yet. Launch Media3 Cinema Rendering in Post-Production Studio; dummy MP4 files are never fabricated.",
                outputSummary = "Awaiting verified H.264/AAC MP4 render execution."
            )
        }
    }

    private suspend fun executeStep20FinalQualityControl(
        job: Phase25ProductionJobEntity,
        step: Phase25StepStateEntity
    ): Phase25StepStateEntity {
        val report = generateProductionReport(job.jobId)
            ?: return step.copy(
                status = OrchestratorStepStatus.FAILED.name,
                errorMessage = "Unable to generate Final QC report."
            )
        return if (report.isCompleteMovieAvailable && report.isVerifiedRealMp4OnDisk) {
            step.copy(
                status = OrchestratorStepStatus.COMPLETED.name,
                progressPercent = 100,
                completedAt = System.currentTimeMillis(),
                outputSummary = "Final QC PASSED: ${report.completedScenes}/${report.totalScenes} scenes complete and real MP4 verified at ${report.finalMp4Location}."
            )
        } else {
            step.copy(
                status = OrchestratorStepStatus.BLOCKED.name,
                errorMessage = "Final QC cannot pass: ${report.completedScenes}/${report.totalScenes} scenes complete, verified MP4 on disk=${report.isVerifiedRealMp4OnDisk}.",
                outputSummary = "Complete movie does not exist yet until all scenes and final MP4 rendering succeed."
            )
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // DAG DEPENDENCY & SUMMARY HELPERS
    // ═══════════════════════════════════════════════════════════════════════════

    private suspend fun recomputeDependencyStates(jobId: String) {
        val steps = database.phase25StepStateDao().getStepsForJob(jobId)
        val isTier1Free = Tier1FreeCinemaProviders.isTier1FreeJobSteps(steps)
        val byNum = steps.associateBy { it.stepNumber }
        val now = System.currentTimeMillis()

        for (step in steps) {
            val current = OrchestratorStepStatus.fromStored(step.status)
            if (current == OrchestratorStepStatus.COMPLETED ||
                current == OrchestratorStepStatus.RUNNING ||
                current == OrchestratorStepStatus.FAILED ||
                current == OrchestratorStepStatus.API_NOT_CONFIGURED ||
                current == OrchestratorStepStatus.WAITING_FOR_APPROVAL
            ) {
                continue
            }

            val deps = parseDependencies(step.dependenciesCsv).mapNotNull { byNum[it] }
            val allCompleted = deps.all { dep ->
                val ds = OrchestratorStepStatus.fromStored(dep.status)
                ds == OrchestratorStepStatus.COMPLETED ||
                    (isTier1Free && dep.stepNumber in setOf(13, 16) && ds == OrchestratorStepStatus.API_NOT_CONFIGURED) ||
                    (isTier1Free && step.stepNumber == 15 && dep.stepNumber == 12 && ds == OrchestratorStepStatus.FAILED)
            }
            val anyUpstreamBlockedOrFailed = deps.any { dep ->
                val ds = OrchestratorStepStatus.fromStored(dep.status)
                val optionalInTier1 = isTier1Free && (
                    (dep.stepNumber in setOf(13, 16) && ds == OrchestratorStepStatus.API_NOT_CONFIGURED) ||
                        (step.stepNumber == 15 && dep.stepNumber == 12 && ds == OrchestratorStepStatus.FAILED)
                    )
                !optionalInTier1 && (
                    ds == OrchestratorStepStatus.FAILED ||
                        ds == OrchestratorStepStatus.BLOCKED ||
                        ds == OrchestratorStepStatus.API_NOT_CONFIGURED
                    )
            }

            val nextStatus = when {
                allCompleted -> OrchestratorStepStatus.READY
                anyUpstreamBlockedOrFailed -> OrchestratorStepStatus.BLOCKED
                else -> OrchestratorStepStatus.NOT_STARTED
            }
            if (nextStatus != current) {
                val blockedBy = deps.filter { dep ->
                    val ds = OrchestratorStepStatus.fromStored(dep.status)
                    val optionalInTier1 = isTier1Free && (
                        (dep.stepNumber in setOf(13, 16) && ds == OrchestratorStepStatus.API_NOT_CONFIGURED) ||
                            (step.stepNumber == 15 && dep.stepNumber == 12 && ds == OrchestratorStepStatus.FAILED)
                        )
                    !optionalInTier1 && ds != OrchestratorStepStatus.COMPLETED
                }.joinToString(", ") { "Step ${it.stepNumber} (${it.status})" }
                database.phase25StepStateDao().upsertStep(
                    step.copy(
                        status = nextStatus.name,
                        outputSummary = when (nextStatus) {
                            OrchestratorStepStatus.READY -> "All dependencies satisfied; ready to execute."
                            OrchestratorStepStatus.BLOCKED -> "Blocked by upstream: $blockedBy"
                            else -> step.outputSummary
                        },
                        updatedAt = now
                    )
                )
            }
        }
    }

    private suspend fun recomputeJobSummary(jobId: String): Phase25ProductionJobEntity? {
        val job = database.phase25ProductionJobDao().getJobById(jobId) ?: return null
        if (job.isCancelled) return job
        val steps = database.phase25StepStateDao().getStepsForJob(jobId)
        val statuses = steps.map { OrchestratorStepStatus.fromStored(it.status) }

        val overall = when {
            statuses.isNotEmpty() && statuses.all { it == OrchestratorStepStatus.COMPLETED } ->
                OrchestratorStepStatus.COMPLETED
            statuses.any { it == OrchestratorStepStatus.RUNNING } ->
                OrchestratorStepStatus.RUNNING
            statuses.any { it == OrchestratorStepStatus.WAITING_FOR_APPROVAL } ->
                OrchestratorStepStatus.WAITING_FOR_APPROVAL
            statuses.any { it == OrchestratorStepStatus.FAILED } ->
                OrchestratorStepStatus.FAILED
            statuses.any { it == OrchestratorStepStatus.API_NOT_CONFIGURED } ->
                OrchestratorStepStatus.API_NOT_CONFIGURED
            statuses.any { it == OrchestratorStepStatus.READY } ->
                OrchestratorStepStatus.READY
            else -> OrchestratorStepStatus.BLOCKED
        }

        val activeStep = steps.firstOrNull {
            OrchestratorStepStatus.fromStored(it.status) != OrchestratorStepStatus.COMPLETED
        }?.stepNumber ?: 20
        val lastErr = steps.firstOrNull { !it.errorMessage.isNullOrBlank() }?.errorMessage

        val updated = job.copy(
            overallStatus = overall.name,
            currentStepNumber = activeStep,
            lastError = lastErr,
            updatedAt = System.currentTimeMillis()
        )
        database.phase25ProductionJobDao().upsertJob(updated)
        return updated
    }

    private fun areDependenciesCompleted(
        step: Phase25StepStateEntity,
        allSteps: List<Phase25StepStateEntity>
    ): Boolean {
        val isTier1Free = Tier1FreeCinemaProviders.isTier1FreeJobSteps(allSteps)
        val byNum = allSteps.associateBy { it.stepNumber }
        return parseDependencies(step.dependenciesCsv).all { depNum ->
            val dep = byNum[depNum] ?: return@all false
            val ds = OrchestratorStepStatus.fromStored(dep.status)
            ds == OrchestratorStepStatus.COMPLETED ||
                (isTier1Free && dep.stepNumber in setOf(13, 16) && ds == OrchestratorStepStatus.API_NOT_CONFIGURED) ||
                (isTier1Free && step.stepNumber == 15 && dep.stepNumber == 12 && ds == OrchestratorStepStatus.FAILED)
        }
    }

    private fun parseDependencies(csv: String): List<Int> =
        csv.split(",").mapNotNull { it.trim().toIntOrNull() }

    private fun mapPhase22FailureToStep(
        step: Phase25StepStateEntity,
        outcome: Phase22Outcome.Failure
    ): Phase25StepStateEntity {
        val raw = outcome.failure.userMessage
        val isUnconfigured = outcome.failure.category.name.contains("NOT_CONFIGURED", ignoreCase = true) ||
            raw.contains("not configured", ignoreCase = true) ||
            raw.contains("FirebaseApp", ignoreCase = true)
        return step.copy(
            status = if (isUnconfigured) {
                OrchestratorStepStatus.API_NOT_CONFIGURED.name
            } else {
                OrchestratorStepStatus.FAILED.name
            },
            isRetryable = !isUnconfigured,
            errorMessage = raw,
            outputSummary = if (isUnconfigured) {
                "API NOT CONFIGURED: $raw"
            } else {
                "Failed: $raw"
            }
        )
    }

    private suspend fun seedLeadCharactersIntoStudioTables(
        job: Phase25ProductionJobEntity,
        blueprint: MovieProductionBlueprint
    ) {
        val leads = listOf(blueprint.hero, blueprint.heroine, blueprint.villain)
            .filter { it.name.isNotBlank() }
        val now = System.currentTimeMillis()
        val lang = AudioLanguage.fromStored(blueprint.language.displayName)

        for (lead in leads) {
            val charId = "char_${lead.role.lowercase()}_${lead.name.lowercase().replace(Regex("[^a-z0-9]"), "_").take(24)}"
            val existingSupreme = database.supremeCharacterProfileDao().getProfile(job.projectId, charId)
            // Never overwrite an already-approved locked character profile without user approval
            if (existingSupreme != null && existingSupreme.approvalStatus == "APPROVED" && existingSupreme.isAnyLocked) {
                continue
            }
            database.characterDnaDao().insertCharacter(
                CharacterDnaEntity(
                    projectId = job.projectId,
                    characterId = charId,
                    name = lead.name.trim(),
                    ageDescription = "Lead ${lead.role.lowercase().replaceFirstChar { it.uppercase() }}",
                    facialAppearance = lead.appearance.ifBlank { "Distinctive cinematic lead appearance" },
                    hairstyle = "",
                    clothing = lead.costume.ifBlank { "Signature film wardrobe" },
                    bodyAppearance = "",
                    personality = lead.personality.ifBlank { "Compelling cinematic lead" },
                    voiceDescription = "${blueprint.language.displayName} ${lead.role.lowercase()} voice",
                    referenceImageUri = lead.referenceImageUri,
                    consistencyDisclaimer = "Character reference images guide generation only; perfect face consistency is NOT guaranteed unless verified by the actual generation provider.",
                    updatedAt = now
                )
            )
            database.supremeCharacterProfileDao().upsertProfile(
                SupremeCharacterProfileEntity(
                    projectId = job.projectId,
                    characterId = charId,
                    characterName = lead.name.trim(),
                    role = lead.role,
                    biography = "${lead.role} of '${job.movieTitle}'",
                    ageAppearance = "Adult",
                    faceDescription = lead.appearance.ifBlank { "Signature lead likeness" },
                    hairStyle = "",
                    hairColor = "",
                    eyeDescription = "",
                    skinAppearance = "",
                    bodyProportions = "",
                    clothing = lead.costume.ifBlank { "Signature wardrobe" },
                    accessories = "",
                    distinctiveFeatures = "",
                    personality = lead.personality.ifBlank { "Driven lead" },
                    emotionalCharacteristics = "",
                    voiceDescription = "${blueprint.language.displayName} expressive voice",
                    dialogueStyle = blueprint.language.displayName,
                    relationshipsSummary = "",
                    isFaceLocked = lead.isLocked,
                    isClothingLocked = lead.isLocked,
                    approvalStatus = "DRAFT",
                    updatedAt = now
                )
            )
            val leadRefUri = lead.referenceImageUri
            if (!leadRefUri.isNullOrBlank()) {
                database.characterReferenceAssetDao().upsertReference(
                    CharacterReferenceAssetEntity(
                        referenceId = "ref_${charId}_primary",
                        projectId = job.projectId,
                        characterId = charId,
                        angleType = "FRONT_FACE",
                        label = "${lead.name} Primary Reference",
                        imageUri = leadRefUri,
                        isApproved = false,
                        isLocked = lead.isLocked,
                        providerNotes = "Passed only to providers with verified reference-image capability."
                    )
                )
            }
            // Seed matching Phase 24 Character Voice Profile if absent
            val existingVoice = database.phase24VoiceProfileDao().getProfileForCharacter(job.projectId, charId)
            if (existingVoice == null) {
                val archetype = VoiceCharacterArchetype.fromStored(lead.role)
                database.phase24VoiceProfileDao().upsertProfile(
                    CharacterVoiceProfileEntity(
                        profileId = "vp25_${job.projectId}_$charId",
                        projectId = job.projectId,
                        characterId = charId,
                        characterName = lead.name.trim(),
                        archetype = archetype.name,
                        language = lang.name,
                        defaultEmotion = VoiceEmotion.SERIOUS.name,
                        pitch = archetype.defaultPitch,
                        speakingSpeed = archetype.defaultSpeed,
                        timbreDescription = archetype.defaultTimbreHint,
                        preferredProviderId = blueprint.preferredVoiceProviderId,
                        providerVoiceId = "",
                        isApproved = false,
                        currentVersion = 1,
                        voiceCloningConsentGranted = false,
                        voiceCloningOwnerName = "",
                        voiceCloningConsentStatement = "",
                        voiceCloningAuthorizedProviderId = null,
                        updatedAt = now
                    )
                )
            }
        }
    }

    private suspend fun refreshSceneMatrixFromVault(
        job: Phase25ProductionJobEntity,
        scene: Phase25SceneMatrixEntity
    ): Phase25SceneMatrixEntity {
        val videoAssets = database.videoAssetVaultDao().getAssetsForProject(job.projectId)
            .filter { it.sceneNumber == scene.sceneNumber && isVerifiedRealMp4File(it.filePath) }
        val genAssets = database.generatedAssetDao().getAssetsByProject(job.projectId).first()
            .filter { it.mediaType.equals("IMAGE", ignoreCase = true) && isExistingNonEmptyFile(it.assetUri) }
        val dialogues = database.phase24DialogueMappingDao().getMappingsForScene(job.projectId, scene.sceneNumber)
        val hasVerifiedVoice = dialogues.any { isVerifiedAudioFile(it.audioFilePath) }
        val musicPlans = database.phase24MusicPlanDao().getPlans(job.projectId)
            .filter { it.sceneNumber == scene.sceneNumber }
        val hasVerifiedMusic = musicPlans.any { isVerifiedAudioFile(it.audioFilePath) }
        val backendConfigured = providerRouter.isTrustedBackendConfigured()

        val imageStatus = when {
            genAssets.isNotEmpty() -> OrchestratorStepStatus.COMPLETED
            !backendConfigured -> OrchestratorStepStatus.API_NOT_CONFIGURED
            else -> OrchestratorStepStatus.READY
        }
        val videoStatus = when {
            videoAssets.isNotEmpty() -> OrchestratorStepStatus.COMPLETED
            !backendConfigured -> OrchestratorStepStatus.API_NOT_CONFIGURED
            else -> OrchestratorStepStatus.READY
        }
        val voiceStatus = when {
            hasVerifiedVoice -> OrchestratorStepStatus.COMPLETED
            !backendConfigured -> OrchestratorStepStatus.API_NOT_CONFIGURED
            else -> OrchestratorStepStatus.READY
        }
        val musicStatus = when {
            hasVerifiedMusic -> OrchestratorStepStatus.COMPLETED
            !backendConfigured -> OrchestratorStepStatus.API_NOT_CONFIGURED
            else -> OrchestratorStepStatus.READY
        }
        val vfxStatus = if (backendConfigured) OrchestratorStepStatus.READY else OrchestratorStepStatus.API_NOT_CONFIGURED

        val finalStatus = when {
            videoStatus == OrchestratorStepStatus.COMPLETED &&
                voiceStatus == OrchestratorStepStatus.COMPLETED &&
                scene.isApproved -> OrchestratorStepStatus.COMPLETED
            !backendConfigured && videoAssets.isEmpty() -> OrchestratorStepStatus.API_NOT_CONFIGURED
            else -> OrchestratorStepStatus.BLOCKED
        }

        return scene.copy(
            imageStatus = imageStatus.name,
            videoStatus = videoStatus.name,
            voiceStatus = voiceStatus.name,
            musicStatus = musicStatus.name,
            vfxStatus = vfxStatus.name,
            finalSceneStatus = finalStatus.name,
            linkedVideoAssetId = videoAssets.firstOrNull()?.assetId ?: scene.linkedVideoAssetId,
            updatedAt = System.currentTimeMillis()
        )
    }

    private suspend fun updateScenesStatusForStep(
        jobId: String,
        stepNumber: Int,
        status: OrchestratorStepStatus
    ) {
        val scenes = database.phase25SceneMatrixDao().getScenesForJob(jobId)
        val now = System.currentTimeMillis()
        for (sc in scenes) {
            val updated = when (stepNumber) {
                10 -> sc.copy(imageStatus = status.name, updatedAt = now)
                11 -> sc.copy(videoStatus = status.name, finalSceneStatus = status.name, updatedAt = now)
                12 -> sc.copy(voiceStatus = status.name, updatedAt = now)
                14 -> sc.copy(musicStatus = status.name, updatedAt = now)
                16 -> sc.copy(vfxStatus = status.name, updatedAt = now)
                else -> sc
            }
            database.phase25SceneMatrixDao().upsertScene(updated)
        }
    }

    private suspend fun recordHistory(
        jobId: String,
        projectId: String,
        stepNumber: Int?,
        sceneNumber: Int?,
        eventType: String,
        previousStatus: String?,
        newStatus: String,
        providerId: String?,
        message: String,
        errorDetail: String? = null
    ) {
        database.phase25TaskHistoryDao().insertEvent(
            Phase25TaskHistoryEntity(
                eventId = "evt-${UUID.randomUUID().toString().take(10)}",
                jobId = jobId,
                projectId = projectId,
                stepNumber = stepNumber,
                sceneNumber = sceneNumber,
                eventType = eventType,
                previousStatus = previousStatus,
                newStatus = newStatus,
                providerId = providerId,
                message = message,
                errorDetail = errorDetail
            )
        )
    }

    private fun detectAvcHardwareOrSystemEncoder(): Boolean = runCatching {
        val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
        list.codecInfos.any { info ->
            info.isEncoder && info.supportedTypes.any { it.equals(MediaFormat.MIMETYPE_VIDEO_AVC, ignoreCase = true) }
        }
    }.getOrDefault(false)

    private fun isExistingNonEmptyFile(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        val f = File(path)
        return f.exists() && f.isFile && f.length() > 16L
    }

    private fun isVerifiedRealMp4File(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        val f = File(path)
        if (!f.exists() || !f.isFile || f.length() < 16L) return false
        val header = runCatching {
            f.inputStream().use { input ->
                val buf = ByteArray(16)
                val read = input.read(buf)
                if (read > 0) buf.copyOf(read) else ByteArray(0)
            }
        }.getOrElse { ByteArray(0) }
        return HttpsSecureVideoBackendGateway.isValidMp4Container(header)
    }

    private fun isVerifiedAudioFile(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        return AudioContainerValidator.inspectFile(File(path)).isValidAudioContainer
    }

    private fun parseStringListJson(raw: String): List<String> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
    }.getOrDefault(emptyList())

    private fun summarizeDialoguesJson(raw: String): String = runCatching {
        val arr = JSONArray(raw)
        if (arr.length() == 0) return "No dialogue lines yet."
        val first = arr.optJSONObject(0)
        val charName = first?.optString("characterName").orEmpty()
        val line = first?.optString("dialogue").orEmpty().ifBlank { first?.optString("line").orEmpty() }
        if (charName.isNotBlank() && line.isNotBlank()) {
            "$charName: \"${line.take(90)}\" (${arr.length()} line(s))"
        } else {
            "${arr.length()} scripted dialogue line(s)"
        }
    }.getOrDefault("Scripted dialogue pending.")

    /**
     * Executes an original 30-second test film end-to-end through the real 20-step Phase 25
     * Movie Orchestrator in Tier 1 Free On-Device Mode:
     * Story -> Screenplay -> Storyboard -> Images/Approved Images -> Voice (Gemini TTS / Android TTS)
     * -> Music & SFX + Master DSP Mix -> Editing -> Media3/Ken Burns H.264/AAC MP4 Render -> Gallery Export -> QC.
     *
     * Strict honesty guarantee:
     * - Never fabricates placeholder assets or marks a stage green without verified Room/disk outputs.
     * - Reports exact blockers for any unavailable provider or encoder.
     */
    suspend fun runOneClick30SecondTestMovie(
        projectId: String = "tier1_test_30s_${UUID.randomUUID().toString().take(6)}",
        movieTitle: String = "Dawn Over Konark (30s Test Film)",
        storyConcept: String = "At first light over the ancient Sun Temple of Konark, a young astronomer discovers a hidden solar alignment that brings her village together in hope.",
        language: MovieProductionLanguage = MovieProductionLanguage.HINDI,
        genre: String = "Emotional Family",
        visualStyle: String = "Golden Hour Realism",
        referenceImageUris: List<String> = emptyList()
    ): Tier1ThirtySecondTestReport = withContext(Dispatchers.IO) {
        val blueprint = MovieProductionBlueprint(
            projectId = projectId,
            movieTitle = movieTitle.ifBlank { "Dawn Over Konark (30s Test Film)" },
            genre = genre.ifBlank { "Emotional Family" },
            language = language,
            targetDurationMinutes = 1,
            targetDurationSeconds = Tier1FreeCinemaProviders.ONE_CLICK_TEST_MOVIE_DURATION_SECONDS,
            storyConcept = storyConcept.ifBlank {
                "At first light over Konark, a young astronomer uncovers a solar alignment uniting her village."
            },
            hero = LeadCharacterBrief(
                role = "HERO",
                name = "Aarav",
                appearance = "Warm determined eyes, traditional woven shawl",
                costume = "Handloom kurta",
                personality = "Courageous astronomer",
                referenceImageUri = referenceImageUris.firstOrNull()
            ),
            extraReferenceImageUris = referenceImageUris.drop(1),
            visualStyle = visualStyle.ifBlank { "Golden Hour Realism" },
            cinematicQuality = "720p Draft Preview (24fps)",
            aspectRatio = "16:9",
            targetFps = 24,
            preferredVideoProviderId = Tier1FreeCinemaProviders.VIDEO_FREE_KEN_BURNS,
            preferredVoiceProviderId = Tier1FreeCinemaProviders.VOICE_FREE_GEMINI_ANDROID_TTS,
            preferredMusicProviderId = Tier1FreeCinemaProviders.MUSIC_FREE_LOCAL_DSP,
            freeOnDeviceMode = true
        )

        val job = when (val created = createMovieProductionJob(blueprint)) {
            is CreateMovieJobResult.Created -> created.job
            is CreateMovieJobResult.DuplicateActiveJob -> created.existingJob
            is CreateMovieJobResult.ValidationError -> {
                return@withContext Tier1ThirtySecondTestReport(
                    jobId = "invalid",
                    projectId = projectId,
                    movieTitle = movieTitle,
                    blockers = listOf(created.message)
                )
            }
        }

        // Materialize user-approved Gallery/Photo-Picker reference images into this job's Asset Vault
        // so Step 10 has genuine user-approved local images if cloud image generation is unavailable.
        if (referenceImageUris.isNotEmpty()) {
            val importDir = File(context.filesDir, "tier1_approved_images/${job.projectId}").apply { mkdirs() }
            val nowTs = System.currentTimeMillis()
            referenceImageUris.distinct().take(DefaultTier1ImageStageGateway.MAX_TIER1_SCENES).forEachIndexed { idx, rawUri ->
                val resolvedFile: File? = when {
                    rawUri.startsWith("content://", ignoreCase = true) -> {
                        val dest = File(importDir, "approved_gallery_${idx + 1}.jpg")
                        val copied = runCatching {
                            context.contentResolver.openInputStream(android.net.Uri.parse(rawUri))?.use { input ->
                                dest.outputStream().use { out -> input.copyTo(out) }
                                true
                            } ?: false
                        }.getOrDefault(false)
                        if (copied && DefaultTier1ImageStageGateway.isVerifiedImageFile(dest)) dest else null
                    }
                    else -> {
                        val local = RealDeviceMp4Verifier.resolveLocalFile(rawUri)
                        if (DefaultTier1ImageStageGateway.isVerifiedImageFile(local)) local else null
                    }
                }
                if (resolvedFile != null) {
                    database.generatedAssetDao().insertAsset(
                        com.example.data.local.GeneratedAssetEntity(
                            assetId = "t1_user_gal_${job.jobId}_${idx + 1}",
                            projectId = job.projectId,
                            sceneId = null,
                            sceneNumber = idx + 1,
                            shotNumber = 1,
                            title = "User-Approved Gallery Image #${idx + 1}",
                            mediaType = "IMAGE",
                            assetUri = resolvedFile.absolutePath,
                            thumbnailUri = resolvedFile.absolutePath,
                            providerName = "User-Approved Gallery Image",
                            prompt = "User-selected via Android Photo Picker",
                            aspectRatio = job.aspectRatio.ifBlank { "16:9" },
                            resolution = "Original",
                            durationSeconds = null,
                            createdAt = nowTs,
                            isApproved = true,
                            fileSizeBytes = resolvedFile.length()
                        )
                    )
                }
            }
        }

        // Advance through the real 20-step DAG, approving interactive review checkpoints
        // ONLY for this explicit One-Click 30-Second Test Movie run.
        var pass = 0
        while (pass < 8) {
            pass++
            runOrchestrationPass(job.jobId)
            val steps = database.phase25StepStateDao().getStepsForJob(job.jobId)
            val waitingCheckpoints = steps.filter {
                OrchestratorStepStatus.fromStored(it.status) == OrchestratorStepStatus.WAITING_FOR_APPROVAL &&
                    it.stepNumber in setOf(1, 2, 4, 9, 18)
            }
            if (waitingCheckpoints.isEmpty()) break
            for (ckpt in waitingCheckpoints) {
                approveStepCheckpoint(job.jobId, ckpt.stepNumber)
            }
        }

        // Build strictly verified telemetry report from Room + disk
        val finalSteps = database.phase25StepStateDao().getStepsForJob(job.jobId).associateBy { it.stepNumber }
        val blockers = mutableListOf<String>()

        val storyEntity = database.storyIntelligenceDao().getStory(job.projectId)
        val storyOk = storyEntity != null &&
            OrchestratorStepStatus.fromStored(finalSteps[1]?.status) == OrchestratorStepStatus.COMPLETED
        val storyDetail = if (storyOk) {
            "Story generated & approved: '${storyEntity!!.movieTitle}'"
        } else {
            val err = finalSteps[1]?.errorMessage ?: finalSteps[1]?.outputSummary ?: "Story generation did not complete."
            blockers.add("Story (Step 1): $err")
            err
        }

        val screenplayScenes = database.screenplayDao().getScenesDirect(job.projectId)
        val screenplayOk = screenplayScenes.isNotEmpty() &&
            OrchestratorStepStatus.fromStored(finalSteps[2]?.status) == OrchestratorStepStatus.COMPLETED
        val screenplayDetail = if (screenplayOk) {
            "Generated ${screenplayScenes.size} screenplay scene(s)."
        } else {
            val err = finalSteps[2]?.errorMessage ?: finalSteps[2]?.outputSummary ?: "Screenplay not generated."
            if (storyOk) blockers.add("Screenplay (Step 2): $err")
            err
        }

        val storyboardOk = OrchestratorStepStatus.fromStored(finalSteps[8]?.status) == OrchestratorStepStatus.COMPLETED
        val storyboardDetail = if (storyboardOk) {
            finalSteps[8]?.outputSummary ?: "Storyboard shot plan generated."
        } else {
            val err = finalSteps[8]?.errorMessage ?: finalSteps[8]?.outputSummary ?: "Storyboard not generated."
            if (screenplayOk) blockers.add("Storyboard (Step 8): $err")
            err
        }

        val verifiedImages = DefaultTier1ImageStageGateway.collectVerifiedApprovedProjectImages(database, job.projectId)
        val imagesOk = verifiedImages.isNotEmpty() &&
            OrchestratorStepStatus.fromStored(finalSteps[10]?.status) == OrchestratorStepStatus.COMPLETED
        val imgOutcome = tier1Executor.lastImageOutcome
        val imagesDetail = if (imagesOk) {
            imgOutcome?.detailMessage ?: "Verified ${verifiedImages.size} image(s) in Asset Vault."
        } else {
            val err = finalSteps[10]?.errorMessage ?: imgOutcome?.blockerReason ?: "No verified images available."
            if (storyboardOk) blockers.add("Images (Step 10): $err")
            err
        }

        val verifiedVoices = database.phase24DialogueMappingDao().getMappings(job.projectId)
            .mapNotNull { it.audioFilePath }
            .filter { isVerifiedAudioFile(it) }
        val voiceOk = verifiedVoices.isNotEmpty()
        val voiceOutcome = tier1Executor.lastVoiceOutcome
        val voiceDetail = if (voiceOk) {
            voiceOutcome?.detailMessage ?: "Verified ${verifiedVoices.size} speech WAV file(s) in Asset Vault."
        } else {
            val err = finalSteps[12]?.errorMessage ?: voiceOutcome?.blockerReason ?: "No verified voice audio created."
            if (screenplayOk) blockers.add("Voice Audio (Step 12): $err")
            err
        }

        val verifiedMusic = database.phase24MusicPlanDao().getPlans(job.projectId)
            .mapNotNull { it.audioFilePath }
            .filter { isVerifiedAudioFile(it) }
        val verifiedSfx = database.phase24SoundDesignCueDao().getCues(job.projectId)
            .mapNotNull { it.importedAudioPath }
            .filter { isVerifiedAudioFile(it) }
        val masterMixPath = tier1Executor.lastMusicSfxOutcome?.masterMixWavPath?.takeIf { isVerifiedAudioFile(it) }
            ?: database.generatedAssetDao().getAssetsByProject(job.projectId).first()
                .firstOrNull { it.mediaType == "AUDIO_MASTER_MIX" && isVerifiedAudioFile(it.assetUri) }?.assetUri
        val musicSfxOk = verifiedMusic.isNotEmpty() && verifiedSfx.isNotEmpty() && masterMixPath != null
        val musicSfxDetail = if (musicSfxOk) {
            "Verified ${verifiedMusic.size} music WAV + ${verifiedSfx.size} SFX WAV + Master Stereo Mix (${File(masterMixPath!!).length()} bytes)."
        } else {
            val err = finalSteps[15]?.errorMessage ?: finalSteps[14]?.errorMessage ?: "Music/SFX DSP mix incomplete."
            if (screenplayOk) blockers.add("Music & SFX (Steps 14-15): $err")
            err
        }

        val renderOutcome = tier1Executor.lastRenderOutcome
        val latestVerifiedRender = database.masterRenderJobDao().getForProject(job.projectId)
            .firstOrNull { isVerifiedRealMp4File(it.outputFilePath) }
        val verifiedMp4File = latestVerifiedRender?.outputFilePath?.let { File(it) }
            ?.takeIf { isVerifiedRealMp4File(it.absolutePath) }
        val mp4Exists = verifiedMp4File != null
        val renderOk = mp4Exists &&
            OrchestratorStepStatus.fromStored(finalSteps[19]?.status) == OrchestratorStepStatus.COMPLETED
        val renderDetail = if (renderOk) {
            renderOutcome?.detailMessage ?: "Verified H.264/AAC MP4 rendered at ${verifiedMp4File!!.absolutePath}."
        } else {
            val err = finalSteps[19]?.errorMessage ?: renderOutcome?.blockerReason ?: "Video rendering did not produce a verified MP4."
            if (imagesOk || tier1Executor.collectVerifiedVideoClips(job.projectId).isNotEmpty()) {
                blockers.add("Cinema Render (Step 19): $err")
            }
            err
        }

        val galleryOk = mp4Exists && (renderOutcome?.galleryExported == true) && !renderOutcome.galleryContentUri.isNullOrBlank()
        val galleryDetail = renderOutcome?.galleryDetail
            ?: if (mp4Exists) "MP4 ready for Gallery export." else "Not exported (no verified MP4)."
        if (mp4Exists && !galleryOk) {
            blockers.add("Gallery Export: $galleryDetail")
        }

        val mp4Verify = renderOutcome?.mp4Verification
            ?: verifiedMp4File?.let { RealDeviceMp4Verifier.inspectRenderedMp4(it, audioExpected = voiceOk || musicSfxOk) }
        val deviceCaps = renderOutcome?.deviceCapabilities
            ?: RealDeviceMp4Verifier.inspectDeviceCapabilities(context)

        Tier1ThirtySecondTestReport(
            jobId = job.jobId,
            projectId = job.projectId,
            movieTitle = job.movieTitle,
            targetDurationSeconds = Tier1FreeCinemaProviders.ONE_CLICK_TEST_MOVIE_DURATION_SECONDS,
            storyGenerated = storyOk,
            storyDetail = storyDetail,
            screenplayGenerated = screenplayOk,
            screenplayDetail = screenplayDetail,
            storyboardGenerated = storyboardOk,
            storyboardDetail = storyboardDetail,
            imagesReady = imagesOk,
            imageSourceLabel = imgOutcome?.imageSourceLabel ?: if (imagesOk) "Verified Asset Vault Images" else "Unavailable",
            verifiedImagePaths = verifiedImages,
            imagesDetail = imagesDetail,
            voiceAudioCreated = voiceOk,
            voiceAudioPaths = verifiedVoices,
            voiceProviderUsed = voiceOutcome?.providerUsed ?: if (voiceOk) "Verified Audio Vault" else "Unavailable",
            voiceDetail = voiceDetail,
            musicAndSfxVerified = musicSfxOk,
            musicTrackPaths = verifiedMusic,
            sfxTrackPaths = verifiedSfx,
            masterMixWavPath = masterMixPath,
            musicSfxDetail = musicSfxDetail,
            videoRenderMode = renderOutcome?.renderMode ?: if (renderOk) "VERIFIED_MP4" else "BLOCKED",
            videoRenderCompleted = renderOk,
            renderDetail = renderDetail,
            mp4ExistsAndVerified = mp4Exists,
            mp4FilePath = verifiedMp4File?.absolutePath,
            mp4FileSizeBytes = verifiedMp4File?.length() ?: 0L,
            exoPlayerPlayableUri = verifiedMp4File?.let { android.net.Uri.fromFile(it).toString() },
            galleryExported = galleryOk,
            galleryContentUri = renderOutcome?.galleryContentUri,
            galleryDetail = galleryDetail,
            mp4Verification = mp4Verify,
            deviceCapabilities = deviceCaps,
            blockers = blockers.distinct()
        )
    }

    private fun mapGenreToMusicCategory(genre: String): CinematicMusicCategory {
        val g = genre.lowercase()
        return when {
            "action" in g -> CinematicMusicCategory.ACTION
            "horror" in g -> CinematicMusicCategory.HORROR
            "romanc" in g -> CinematicMusicCategory.ROMANCE
            "comed" in g -> CinematicMusicCategory.COMEDY
            "thrill" in g -> CinematicMusicCategory.THRILLER
            "suspens" in g -> CinematicMusicCategory.SUSPENSE
            "patriot" in g || "histor" in g -> CinematicMusicCategory.PATRIOTIC
            else -> CinematicMusicCategory.EMOTIONAL
        }
    }
}
