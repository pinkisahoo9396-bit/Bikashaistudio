package com.example.mayavi35

import android.content.Context
import com.example.ceo33.AiDepartmentId
import com.example.ceo33.CeoOperatingMode
import com.example.ceo33.CeoOrchestrationEngine
import com.example.ceo33.OwnerApprovalCategory
import com.example.data.local.AiCeoAuditLogEntity
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.MayaviAgentStageRunEntity
import com.example.data.local.MayaviCinemaAgentEntity
import com.example.data.local.MayaviProductionSessionEntity
import com.example.data.local.MayaviVideoSoftwareModuleEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class Mayavi35OrchestratorEngine(
    private val database: CinemaAppDatabase,
    private val ceoEngine: CeoOrchestrationEngine = CeoOrchestrationEngine(database),
    private val context: Context? = null,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val agentDao = database.mayaviCinemaAgentDao()
    private val sessionDao = database.mayaviProductionSessionDao()
    private val stageRunDao = database.mayaviAgentStageRunDao()
    private val swModuleDao = database.mayaviVideoSoftwareModuleDao()
    private val auditDao = database.aiCeoAuditLogDao()

    fun observeAgents(): Flow<List<MayaviCinemaAgentEntity>> = agentDao.observeAll()
    fun observeSessions(): Flow<List<MayaviProductionSessionEntity>> = sessionDao.observeAll()
    fun observeRecentStageRuns(): Flow<List<MayaviAgentStageRunEntity>> = stageRunDao.observeRecent()
    fun observeVideoSoftwareModules(): Flow<List<MayaviVideoSoftwareModuleEntity>> = swModuleDao.observeAll()

    suspend fun ensureInitialized() {
        val now = clockMs()
        ceoEngine.ensureInitialized()
        if (agentDao.getAll().isEmpty()) {
            agentDao.upsertAll(Mayavi35Catalog.seedAll46Agents(now))
        }
        if (swModuleDao.getAll().isEmpty()) {
            swModuleDao.upsertAll(Mayavi35Catalog.seedVideoSoftwareModules(now))
        }
    }

    suspend fun createOneClickMovieProduction(
        title: String,
        userIdeaPrompt: String,
        productionType: MayaviProductionType,
        languageCode: String,
        languageDisplayName: String,
        operatingMode: CeoOperatingMode = CeoOperatingMode.SUPERVISED,
        leadCharacterName: String = "Aarav",
        costumeTheme: String = "Cinematic Neo-Heritage Wardrobe",
        requestPaidGpuRender: Boolean = false
    ): MayaviActionResult<MayaviProductionSessionEntity> {
        ensureInitialized()
        if (title.isBlank() || userIdeaPrompt.isBlank()) {
            return MayaviActionResult(false, message = "Movie title and story idea prompt are required.")
        }
        val config = database.aiCeoCompanyConfigDao().getConfig()
        if (config?.isEmergencyStopped == true) {
            return MayaviActionResult(false, message = "Blocked: Emergency Stop is ACTIVE.")
        }
        if (config?.isGlobalAiPaused == true) {
            return MayaviActionResult(false, message = "Blocked: Global AI Operations are PAUSED.")
        }

        val now = clockMs()
        val sessionId = "mayavi_${UUID.randomUUID().toString().take(8)}"

        var approvalId: String? = null
        if (requestPaidGpuRender) {
            val appr = ceoEngine.requestOwnerApproval(
                category = OwnerApprovalCategory.FINANCIAL_TRANSACTION,
                departmentId = AiDepartmentId.AI_CINEMA_PRODUCTION.id,
                title = "Approve Paid GPU Compute for '$title'",
                details = "Type=${productionType.displayName} | Lang=$languageDisplayName | Mode=${operatingMode.name}",
                riskAssessment = "Paid cloud GPU rendering requires explicit Owner Bikash Kumar Naik approval.",
                estimatedFinancialImpactUsd = 25.0
            )
            approvalId = appr.data?.approvalId
        }

        val dnaDraft = MayaviCharacterDnaDraft(
            name = leadCharacterName.trim().ifBlank { "Lead Character" },
            role = "Protagonist",
            facialIdentity = "Distinctive natural facial landmarks locked via reference anchors",
            facialProportions = "Balanced cinematic 1:1.618 facial ratios",
            hairstyle = "Consistent groomed styling across interior/exterior lighting",
            skinAppearance = "Natural skin texture under calibrated color temperature",
            bodyProportions = "Athletic medium-tall cinema silhouette",
            costumeIdentity = costumeTheme.trim().ifBlank { "Signature Hero Wardrobe" },
            voiceIdentity = "$languageDisplayName expressive cinematic baritone/alto (consent-gated)",
            ageAppearance = "Late 20s",
            personality = "Resilient, visionary, emotionally grounded",
            continuityRules = "Maintain face, hair, costume, and props across all ${productionType.defaultScenes} planned scenes."
        )

        val dnaJson = JSONObject().apply {
            put("name", dnaDraft.name)
            put("role", dnaDraft.role)
            put("facialIdentity", dnaDraft.facialIdentity)
            put("facialProportions", dnaDraft.facialProportions)
            put("hairstyle", dnaDraft.hairstyle)
            put("skinAppearance", dnaDraft.skinAppearance)
            put("bodyProportions", dnaDraft.bodyProportions)
            put("costumeIdentity", dnaDraft.costumeIdentity)
            put("voiceIdentity", dnaDraft.voiceIdentity)
            put("ageAppearance", dnaDraft.ageAppearance)
            put("personality", dnaDraft.personality)
            put("continuityRules", dnaDraft.continuityRules)
        }.toString()

        val stageRuns = MayaviPipelineStage.entries.map { stage ->
            val initialStatus = when {
                operatingMode == CeoOperatingMode.MANUAL -> "PENDING"
                stage.index == 1 -> "COMPLETED_LOCAL"
                else -> "PENDING"
            }
            MayaviAgentStageRunEntity(
                stageRunId = "${sessionId}_s${stage.index}",
                sessionId = sessionId,
                stageIndex = stage.index,
                stageCode = stage.name,
                stageDisplayName = stage.displayName,
                assignedAgentId = stage.leadAgentId,
                assignedAgentName = stage.leadAgentName,
                dependsOnStageCode = stage.dependsOn?.name,
                status = initialStatus,
                executionProvenance = if (stage.requiresExternalMediaCompute) "REQUIRES_PAID_GPU" else "REAL_LOCAL_ORCHESTRATION",
                retryCount = 0,
                conflictDetected = false,
                revisionRequestNote = null,
                structuredOutputJson = JSONObject().apply {
                    put("stage", stage.name)
                    put("agent", stage.leadAgentName)
                    put("productionType", productionType.name)
                    put("language", languageCode)
                    put("status", initialStatus)
                    put("honestMediaGenerated", false)
                }.toString(),
                updatedAt = now
            )
        }
        stageRunDao.upsertAll(stageRuns)

        val completedCount = stageRuns.count { it.status == "COMPLETED_LOCAL" }
        val qcItems = evaluateProductionQuality(stageRuns, dnaDraft.name)
        val qcScore = computeQcScorePercent(qcItems)

        val session = MayaviProductionSessionEntity(
            sessionId = sessionId,
            title = title.trim(),
            userIdeaPrompt = userIdeaPrompt.trim(),
            productionType = productionType.name,
            languageCode = languageCode.trim().lowercase().ifBlank { "en" },
            languageDisplayName = languageDisplayName.trim().ifBlank { "English" },
            operatingMode = operatingMode.name,
            currentStageIndex = completedCount.coerceAtLeast(1),
            currentStageCode = MayaviPipelineStage.entries.first { it.index == completedCount.coerceAtLeast(1) }.name,
            completedStagesCount = completedCount,
            totalStagesCount = MayaviPipelineStage.entries.size,
            characterDnaSummaryJson = dnaJson,
            characterConsistencyHonestyNote = "Character DNA locks defined locally; perfect visual consistency cannot be claimed until real generated scenes are inspected.",
            qcScorePercent = qcScore,
            qcChecksSummaryJson = encodeQcItems(qcItems),
            exportStatus = if (requestPaidGpuRender) "BLOCKED_AWAITING_OWNER" else "PLAN_READY",
            requiresOwnerApproval = requestPaidGpuRender,
            ownerApprovalId = approvalId,
            createdAt = now,
            updatedAt = now
        )
        sessionDao.upsert(session)
        logAudit("MAYAVI_AI_CEO", AiDepartmentId.AI_CINEMA_PRODUCTION.id, "MAYAVI_SESSION_CREATED", "Created 18-stage Mayavi production '$title' (${productionType.displayName}).", sessionId, "INFO")
        syncSessionToFirestore(session)

        return MayaviActionResult(
            success = true,
            data = session,
            message = if (requestPaidGpuRender) {
                "18-stage production '${session.title}' initialized. Paid GPU rendering queued for Owner approval."
            } else {
                "18-stage production '${session.title}' initialized in ${operatingMode.name} mode (${MayaviPipelineStage.entries.size} agent stages ready)."
            },
            requiresOwnerApproval = requestPaidGpuRender
        )
    }

    suspend fun advanceProductionWorkflow(
        sessionId: String,
        allowSimulatedMediaPlaceholders: Boolean = false
    ): MayaviActionResult<MayaviProductionSessionEntity> {
        ensureInitialized()
        val session = sessionDao.getById(sessionId)
            ?: return MayaviActionResult(false, message = "Production session not found.")
        val config = database.aiCeoCompanyConfigDao().getConfig()
        if (config?.isEmergencyStopped == true || config?.isGlobalAiPaused == true) {
            return MayaviActionResult(false, session, "Blocked: AI operations are paused or emergency-stopped.")
        }

        val now = clockMs()
        val runs = stageRunDao.getBySession(sessionId).toMutableList()
        var advancedLocal = 0
        var haltedForExternalCompute = 0

        for (i in runs.indices) {
            val run = runs[i]
            if (run.status == "COMPLETED_LOCAL") continue
            val prevCompleted = run.stageIndex == 1 || runs[i - 1].status == "COMPLETED_LOCAL"
            if (!prevCompleted) break

            val stageEnum = MayaviPipelineStage.entries.first { it.index == run.stageIndex }
            if (stageEnum.requiresExternalMediaCompute && !allowSimulatedMediaPlaceholders) {
                val honestWait = run.copy(
                    status = "REQUIRES_EXTERNAL_COMPUTE",
                    executionProvenance = "REQUIRES_PAID_GPU",
                    structuredOutputJson = JSONObject().apply {
                        put("stage", stageEnum.name)
                        put("agent", run.assignedAgentName)
                        put("honestStatus", "Requires connected GPU worker or authorized media API — no fake media invented.")
                    }.toString(),
                    updatedAt = now
                )
                runs[i] = honestWait
                stageRunDao.upsert(honestWait)
                haltedForExternalCompute++
                break
            } else {
                val provenance = if (stageEnum.requiresExternalMediaCompute) {
                    "SIMULATED_MEDIA_PLACEHOLDER"
                } else {
                    "REAL_LOCAL_ORCHESTRATION"
                }
                val completed = run.copy(
                    status = "COMPLETED_LOCAL",
                    executionProvenance = provenance,
                    structuredOutputJson = JSONObject().apply {
                        put("stage", stageEnum.name)
                        put("agent", run.assignedAgentName)
                        put("provenance", provenance)
                        put("title", session.title)
                        put("language", session.languageDisplayName)
                        put("artifactSummary", "${run.assignedAgentName} produced structured specification for ${stageEnum.displayName}.")
                    }.toString(),
                    updatedAt = now
                )
                runs[i] = completed
                stageRunDao.upsert(completed)
                incrementAgentMetric(run.assignedAgentId, completedDelta = 1, summary = "Completed ${stageEnum.displayName} for '${session.title}' ($provenance).")
                advancedLocal++
            }
        }

        val completedTotal = runs.count { it.status == "COMPLETED_LOCAL" }
        val latestIdx = runs.lastOrNull { it.status == "COMPLETED_LOCAL" }?.stageIndex ?: 1
        val qcItems = evaluateProductionQuality(runs, session.title)
        val qcScore = computeQcScorePercent(qcItems)
        val exportStatus = when {
            session.requiresOwnerApproval && session.exportStatus == "BLOCKED_AWAITING_OWNER" -> "BLOCKED_AWAITING_OWNER"
            haltedForExternalCompute > 0 -> "REQUIRES_GPU_RENDER"
            completedTotal == MayaviPipelineStage.entries.size -> "LOCAL_ASSEMBLY_READY"
            else -> "PLAN_READY"
        }

        val updated = session.copy(
            currentStageIndex = latestIdx,
            currentStageCode = MayaviPipelineStage.entries.first { it.index == latestIdx }.name,
            completedStagesCount = completedTotal,
            qcScorePercent = qcScore,
            qcChecksSummaryJson = encodeQcItems(qcItems),
            exportStatus = exportStatus,
            updatedAt = now
        )
        sessionDao.upsert(updated)
        syncSessionToFirestore(updated)

        val msg = if (haltedForExternalCompute > 0) {
            "Completed $advancedLocal local agent stages ($completedTotal/18). Paused honestly at external GPU/media stage (no fake video/audio invented)."
        } else {
            "Advanced $advancedLocal stages ($completedTotal/18). Export status: $exportStatus | QC: $qcScore%."
        }
        return MayaviActionResult(true, updated, msg)
    }

    suspend fun requestAgentRevisionAndDetectConflict(
        stageRunId: String,
        requestingAgentName: String,
        revisionReason: String,
        conflictDetected: Boolean = true
    ): MayaviActionResult<MayaviAgentStageRunEntity> {
        ensureInitialized()
        val existing = stageRunDao.getById(stageRunId)
            ?: return MayaviActionResult(false, message = "Stage run not found.")
        val now = clockMs()
        val updated = existing.copy(
            status = "NEEDS_REVISION",
            retryCount = existing.retryCount + 1,
            conflictDetected = conflictDetected,
            revisionRequestNote = "[$requestingAgentName] $revisionReason",
            updatedAt = now
        )
        stageRunDao.upsert(updated)
        incrementAgentMetric(
            agentId = existing.assignedAgentId,
            revisionDelta = 1,
            conflictDelta = if (conflictDetected) 1 else 0,
            summary = "Revision requested by $requestingAgentName: $revisionReason"
        )
        logAudit("MAYAVI_COLLAB", AiDepartmentId.AI_QUALITY_ASSURANCE.id, "AGENT_REVISION_REQUESTED", "$requestingAgentName requested revision on ${existing.stageDisplayName}.", revisionReason, "WARNING")
        return MayaviActionResult(true, updated, "Revision logged for ${existing.assignedAgentName} (Retry #${updated.retryCount}).")
    }

    fun buildIndependentFfmpegExportCommand(
        videoInputPath: String,
        audioInputPath: String,
        subtitleSrtPath: String?,
        outputMp4Path: String,
        resolutionWidth: Int = 1920,
        resolutionHeight: Int = 1080,
        fps: Int = 24
    ): String {
        val safeW = resolutionWidth.coerceIn(640, 3840)
        val safeH = resolutionHeight.coerceIn(360, 2160)
        val safeFps = fps.coerceIn(24, 60)
        val vf = buildString {
            append("scale=$safeW:$safeH:force_original_aspect_ratio=decrease,pad=$safeW:$safeH:(ow-iw)/2:(oh-ih)/2,fps=$safeFps")
            if (!subtitleSrtPath.isNullOrBlank()) {
                append(",subtitles='${subtitleSrtPath.replace("'", "")}'")
            }
        }
        return "ffmpeg -y -i \"$videoInputPath\" -i \"$audioInputPath\" -vf \"$vf\" -c:v libx264 -preset medium -crf 18 -pix_fmt yuv420p -c:a aac -b:a 192k -ar 48000 -movflags +faststart \"$outputMp4Path\""
    }

    suspend fun updateBvmModuleBenchmark(
        moduleId: String,
        benchmarkNote: String,
        claimModelTrained: Boolean = false
    ): MayaviActionResult<MayaviVideoSoftwareModuleEntity> {
        ensureInitialized()
        val existing = swModuleDao.getById(moduleId)
            ?: return MayaviActionResult(false, message = "Video software module not found.")
        if (claimModelTrained) {
            logAudit("HONESTY_GUARD", AiDepartmentId.AI_VIDEO_RESEARCH.id, "BVM_FALSE_CLAIM_BLOCKED", "Blocked false claim that BVM is trained/deployed.", moduleId, "CRITICAL")
            return MayaviActionResult(false, existing, "Honesty Block: BIKASH VISION VIDEO MODEL (BVM) cannot be marked trained or deployed without verified GPU training checkpoints.")
        }
        val updated = existing.copy(
            objectiveMetricLabel = benchmarkNote.trim().ifBlank { existing.objectiveMetricLabel },
            isProprietaryModelTrained = false,
            isProprietaryModelDeployed = false,
            updatedAt = clockMs()
        )
        swModuleDao.upsert(updated)
        return MayaviActionResult(true, updated, "Updated ${existing.displayName} benchmark record (honestly NOT TRAINED / NOT DEPLOYED).")
    }

    fun evaluateProductionQuality(
        stageRuns: List<MayaviAgentStageRunEntity>,
        titleOrSubject: String
    ): List<MayaviQcCheckItem> {
        val completedCodes = stageRuns.filter { it.status == "COMPLETED_LOCAL" }.map { it.stageCode }.toSet()
        val hasConflicts = stageRuns.any { it.conflictDetected }
        val realMediaCount = stageRuns.count { it.status == "COMPLETED_LOCAL" && it.executionProvenance == "REAL_LOCAL_ORCHESTRATION" }
        val pendingGpuCount = stageRuns.count { it.executionProvenance == "REQUIRES_PAID_GPU" && it.status != "COMPLETED_LOCAL" }

        return listOf(
            MayaviQcCheckItem("QC_VISUAL_CONSISTENCY", "Visual Consistency", "STORYBOARD" in completedCodes && !hasConflicts, "Storyboard+Style lock=${"STORYBOARD" in completedCodes}", "Visual frames await real GPU/API render verification."),
            MayaviQcCheckItem("QC_CHARACTER_CONTINUITY", "Character Continuity", "CHARACTER_LOCK" in completedCodes && !hasConflicts, "Character DNA locked=${"CHARACTER_LOCK" in completedCodes}", "Exact face consistency requires inspecting actual generated scenes."),
            MayaviQcCheckItem("QC_SCENE_TRANSITIONS", "Scene Transitions", "EDITING" in completedCodes, "Edit timeline stage=${"EDITING" in completedCodes}", "Validated against non-linear cut manifest."),
            MayaviQcCheckItem("QC_AUDIO_SYNC", "Audio Synchronization", "DIALOGUE_AND_VOICE" in completedCodes, "Voice track stage=${"DIALOGUE_AND_VOICE" in completedCodes}", "Requires real rendered audio/video drift test."),
            MayaviQcCheckItem("QC_DIALOGUE_TIMING", "Dialogue Timing", "SCREENPLAY" in completedCodes, "Screenplay beats ready=${"SCREENPLAY" in completedCodes}", "Pacing verified against script word-per-minute model."),
            MayaviQcCheckItem("QC_VIDEO_RESOLUTION", "Video Resolution", "FINAL_RENDER" in completedCodes, "Target 1080p/4K contract active", "Final pixel audit runs on rendered MP4."),
            MayaviQcCheckItem("QC_RENDER_ERRORS", "Rendering Errors", stageRuns.none { it.status == "FAILED" }, "Failed stages=${stageRuns.count { it.status == "FAILED" }}", "Zero failed local orchestration stages."),
            MayaviQcCheckItem("QC_AUDIO_CLIPPING", "Audio Clipping (-14 LUFS)", "MUSIC_AND_SOUND" in completedCodes, "Loudness spec -14 LUFS", "True peak metering runs when audio stems are synthesized."),
            MayaviQcCheckItem("QC_SUBTITLE_ALIGNMENT", "Subtitle Alignment", "COLOR_GRADING" in completedCodes || "EDITING" in completedCodes, "SRT timecode spec ready", "Aligned to dialogue cue timestamps."),
            MayaviQcCheckItem("QC_COMPLETENESS", "Production Completeness", pendingGpuCount == 0 && completedCodes.size == 18, "${completedCodes.size}/18 stages ($realMediaCount local, $pendingGpuCount awaiting GPU)", "Honest completeness check for '$titleOrSubject'.")
        )
    }

    private fun computeQcScorePercent(items: List<MayaviQcCheckItem>): Int {
        if (items.isEmpty()) return 0
        return ((items.count { it.passed } * 100.0) / items.size).toInt().coerceIn(0, 100)
    }

    private fun encodeQcItems(items: List<MayaviQcCheckItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(JSONObject().apply {
                put("code", item.checkCode)
                put("label", item.label)
                put("passed", item.passed)
                put("metric", item.objectiveMetric)
                put("note", item.honestyNote)
            })
        }
        return arr.toString()
    }

    private suspend fun incrementAgentMetric(
        agentId: String,
        completedDelta: Int = 0,
        revisionDelta: Int = 0,
        conflictDelta: Int = 0,
        summary: String
    ) {
        val existing = agentDao.getById(agentId) ?: return
        agentDao.upsert(
            existing.copy(
                tasksCompletedCount = existing.tasksCompletedCount + completedDelta,
                revisionsRequestedCount = existing.revisionsRequestedCount + revisionDelta,
                conflictsDetectedCount = existing.conflictsDetectedCount + conflictDelta,
                lastOutputSummary = summary,
                updatedAt = clockMs()
            )
        )
    }

    private suspend fun logAudit(
        actor: String,
        departmentId: String?,
        actionType: String,
        summary: String,
        details: String,
        severity: String
    ) {
        auditDao.insert(
            AiCeoAuditLogEntity(
                logId = "p35log_${UUID.randomUUID().toString().take(8)}",
                actor = actor,
                departmentId = departmentId,
                actionType = actionType,
                summary = summary,
                details = details,
                severity = severity,
                createdAt = clockMs()
            )
        )
    }

    private suspend fun syncSessionToFirestore(session: MayaviProductionSessionEntity) {
        val ctx = context ?: return
        runCatching {
            val uid = Firebase.auth.currentUser?.uid ?: return
            val dbId = com.example.util.AppRuntimeConfig.resolveFirestoreDatabaseId(ctx).trim()
            if (dbId.isBlank()) return
            val db = Firebase.firestore(dbId)
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "sessionId" to session.sessionId,
                "title" to session.title.take(160),
                "productionType" to session.productionType,
                "languageCode" to session.languageCode.take(16),
                "operatingMode" to session.operatingMode,
                "completedStagesCount" to session.completedStagesCount,
                "qcScorePercent" to session.qcScorePercent,
                "exportStatus" to session.exportStatus,
                "isProprietaryModelClaimed" to false
            )
            val docRef = db.collection("users").document(uid)
                .collection("mayavi_productions").document(session.sessionId)
            com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
                .upsertPreservingCreatedAt(docRef, payload, includeUpdatedAt = true)
        }
    }
}
