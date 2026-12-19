package com.example.director

import android.content.Context
import android.media.MediaCodecList
import android.media.MediaFormat
import android.net.Uri
import com.example.ai.ApiUsageTracker
import com.example.ai.CinemaGeminiAiService
import com.example.ai.agents.QualityControlStatus
import com.example.data.local.*
import com.example.editor.ContinuityAuditManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Modules 8, 9 & 14:
 * - Production Quality Control Engine (Module 8)
 * - AI Script Doctor & Director Review (Module 9)
 * - Final Movie Production Report Generator (Module 14)
 */
class ProductionQualityControlAndScriptDoctor(
    private val context: Context,
    private val database: CinemaAppDatabase,
    private val geminiService: CinemaGeminiAiService,
    private val continuityAuditManager: ContinuityAuditManager,
    private val providerRouter: IntelligentProviderRouter
) {

    /**
     * Module 8: Comprehensive Scene-level and Movie-level Quality Control Engine.
     */
    suspend fun runQualityControlAudit(
        projectId: String,
        exportResolution: String = "1080p",
        exportCodec: String = "H.264"
    ): ComprehensiveQcReport = withContext(Dispatchers.IO) {
        val planEntity = database.phase10PlanDao().getPlan(projectId)
        val scenes = database.screenplayDao().getScenesDirect(projectId).sortedBy { it.sceneNumber }
        val characters = database.characterDnaDao().getCharactersDirect(projectId)
        val assets = database.generatedAssetDao().getAssetsByProject(projectId).first()
        val timelineClips = database.editorTimelineDao().getClipsForProject(projectId)
            .sortedBy { it.startOffsetMs }
        val tasks = database.productionTaskDao().getTasksForProject(projectId)
        val continuity = continuityAuditManager.auditProjectContinuity(projectId)

        val passed = mutableListOf<String>()
        val findings = mutableListOf<QualityControlFinding>()

        // 1. Missing scenes & scene order check
        if (scenes.isEmpty()) {
            findings.add(
                QualityControlFinding(
                    category = "MISSING_SCENES",
                    severity = QualityControlStatus.BLOCKED,
                    description = "No screenplay scenes exist for project '$projectId'.",
                    recommendedFix = "Generate or author screenplay scenes before assembling timeline or exporting."
                )
            )
        } else {
            passed.add("Screenplay contains ${scenes.size} scene(s).")
            val plannedScenesCount = planEntity?.totalScenes ?: scenes.size
            if (scenes.size < plannedScenesCount) {
                findings.add(
                    QualityControlFinding(
                        category = "MISSING_SCENES",
                        severity = QualityControlStatus.WARNING,
                        description = "Production Plan specifies $plannedScenesCount scene(s), but only ${scenes.size} are in screenplay DB.",
                        recommendedFix = "Generate remaining ${plannedScenesCount - scenes.size} scene(s) via Scene Director."
                    )
                )
            }
            val expectedNumbers = (1..scenes.size).toList()
            val actualNumbers = scenes.map { it.sceneNumber }
            if (actualNumbers != expectedNumbers) {
                findings.add(
                    QualityControlFinding(
                        category = "SCENE_ORDER",
                        severity = QualityControlStatus.WARNING,
                        description = "Scene numbering sequence has gaps/duplicates: $actualNumbers (expected $expectedNumbers).",
                        recommendedFix = "Renumber scenes sequentially (1..${scenes.size}) in Screenplay Editor."
                    )
                )
            } else {
                passed.add("Scene numbering order verified sequential (1..${scenes.size}).")
            }
        }

        // 2. Missing or unplayable media assets check
        val playableLocalVideoCount = timelineClips.count { clip ->
            clip.trackType.name == "MAIN_VIDEO" && isLocalPlayableMedia(clip.filePath)
        } + assets.count { it.mediaType == "VIDEO" && isLocalPlayableMedia(it.assetUri) }

        if (assets.isEmpty() && timelineClips.isEmpty()) {
            findings.add(
                QualityControlFinding(
                    category = "MISSING_MEDIA_ASSETS",
                    severity = QualityControlStatus.BLOCKED,
                    description = "No generated/imported video or image media assets exist for this project.",
                    recommendedFix = "Import local MP4/images in Film Editor or complete Image/Video generation tasks."
                )
            )
        } else {
            // Check each scene has visual coverage
            scenes.forEach { scene ->
                val hasSceneMedia = assets.any { it.sceneNumber == scene.sceneNumber }
                if (!hasSceneMedia) {
                    findings.add(
                        QualityControlFinding(
                            category = "MISSING_MEDIA_ASSETS",
                            sceneNumber = scene.sceneNumber,
                            severity = QualityControlStatus.WARNING,
                            description = "Scene #${scene.sceneNumber} ('${scene.sceneTitle}') has no linked visual asset.",
                            recommendedFix = "Generate or import visual media for Scene #${scene.sceneNumber}."
                        )
                    )
                }
            }
            // Detect fake/dummy files or virtual placeholders
            val dummyAssets = assets.filter { isKnownDummyOrUnplayablePath(it.assetUri) }
            if (dummyAssets.isNotEmpty()) {
                findings.add(
                    QualityControlFinding(
                        category = "RENDERING_ERRORS",
                        severity = QualityControlStatus.WARNING,
                        description = "${dummyAssets.size} asset(s) reference missing, poster-only (.png), or virtual URIs rather than decoded MP4 frames.",
                        recommendedFix = "Replace virtual/poster placeholders with real imported MP4 footage or hardware-encoded clips before cinema release."
                    )
                )
            } else if (playableLocalVideoCount > 0) {
                passed.add("Verified $playableLocalVideoCount local media file(s) present on disk.")
            }
        }

        // 3. Character consistency warnings
        if (characters.isEmpty()) {
            findings.add(
                QualityControlFinding(
                    category = "CHARACTER_CONSISTENCY",
                    severity = QualityControlStatus.WARNING,
                    description = "Zero Character DNA profiles defined; cross-scene identity consistency cannot be supervised.",
                    recommendedFix = "Create Character DNA entries with facial, wardrobe, and reference image metadata."
                )
            )
        } else {
            val missingRefs = characters.filter { it.referenceImageUri.isNullOrBlank() }
            if (missingRefs.isNotEmpty()) {
                findings.add(
                    QualityControlFinding(
                        category = "CHARACTER_CONSISTENCY",
                        severity = QualityControlStatus.WARNING,
                        description = "${missingRefs.size} character(s) (${missingRefs.joinToString { it.name }}) lack reference image URIs.",
                        recommendedFix = "Attach reference portrait images to strengthen visual consistency."
                    )
                )
            } else {
                passed.add("All ${characters.size} Character DNA profiles have reference URIs and traits.")
            }
        }

        continuity.warnings.filter { it.severity == "CRITICAL" }.forEach { cw ->
            findings.add(
                QualityControlFinding(
                    category = "CHARACTER_CONSISTENCY",
                    sceneNumber = cw.sceneNumber,
                    severity = QualityControlStatus.BLOCKED,
                    description = cw.description,
                    recommendedFix = "Fix continuity error in Scene #${cw.sceneNumber}."
                )
            )
        }

        // 4. Timeline gaps, video duration, & audio synchronization
        val mainVideoClips = timelineClips.filter { it.trackType.name == "MAIN_VIDEO" }
        val audioClips = timelineClips.filter {
            it.trackType.name.contains("AUDIO") || it.trackType.name.contains("DIALOGUE") || it.trackType.name.contains("MUSIC")
        }
        if (mainVideoClips.isEmpty()) {
            findings.add(
                QualityControlFinding(
                    category = "VIDEO_DURATION",
                    severity = QualityControlStatus.BLOCKED,
                    description = "Main video timeline track has 0 clips assembled (0ms total video duration).",
                    recommendedFix = "Run Timeline Assembly or import at least one video clip into the Film Editor."
                )
            )
        } else {
            val totalDurationMs = mainVideoClips.maxOf { it.startOffsetMs + it.durationMs }
            if (totalDurationMs < 1000L) {
                findings.add(
                    QualityControlFinding(
                        category = "VIDEO_DURATION",
                        severity = QualityControlStatus.BLOCKED,
                        description = "Total timeline duration (${totalDurationMs}ms) is below 1 second minimum.",
                        recommendedFix = "Extend clip duration or add scenes to the main timeline."
                    )
                )
            } else {
                passed.add("Timeline duration verified: ${totalDurationMs / 1000}s across ${mainVideoClips.size} video clip(s).")
            }

            // Detect gaps > 100ms between consecutive main track clips
            var prevEnd = mainVideoClips.first().startOffsetMs + mainVideoClips.first().durationMs
            for (i in 1 until mainVideoClips.size) {
                val clip = mainVideoClips[i]
                if (clip.startOffsetMs - prevEnd > 100L) {
                    findings.add(
                        QualityControlFinding(
                            category = "TIMELINE_GAPS",
                            severity = QualityControlStatus.WARNING,
                            description = "Timeline gap of ${clip.startOffsetMs - prevEnd}ms detected before clip '${clip.title}'.",
                            recommendedFix = "Snap clip '${clip.title}' start offset to ${prevEnd}ms to remove black frames."
                        )
                    )
                }
                prevEnd = maxOf(prevEnd, clip.startOffsetMs + clip.durationMs)
            }

            // Audio sync check against video end
            if (audioClips.isEmpty()) {
                findings.add(
                    QualityControlFinding(
                        category = "AUDIO_SYNC",
                        severity = QualityControlStatus.WARNING,
                        description = "No dialogue or music audio clips attached to timeline; export will be silent.",
                        recommendedFix = "Attach voice dialogue or background score track in Film Editor."
                    )
                )
            } else {
                val maxAudioEnd = audioClips.maxOf { it.startOffsetMs + it.durationMs }
                if (maxAudioEnd > totalDurationMs + 2000L) {
                    findings.add(
                        QualityControlFinding(
                            category = "AUDIO_SYNC",
                            severity = QualityControlStatus.WARNING,
                            description = "Audio track extends ${(maxAudioEnd - totalDurationMs) / 1000}s beyond final video frame.",
                            recommendedFix = "Trim audio track tail to match video duration (${totalDurationMs / 1000}s)."
                        )
                    )
                } else {
                    passed.add("Audio/Video sync bounds within +/-2s tolerance.")
                }
            }
        }

        // 5. Export settings & MediaCodec renderer capability verification
        val validResolutions = setOf("720p", "1080p", "4K", "4K UHD", "1080p Cinema Master", "4K UHD Master")
        if (validResolutions.none { exportResolution.contains(it, ignoreCase = true) }) {
            findings.add(
                QualityControlFinding(
                    category = "UNSUPPORTED_EXPORT_SETTINGS",
                    severity = QualityControlStatus.BLOCKED,
                    description = "Export resolution '$exportResolution' is unsupported.",
                    recommendedFix = "Switch preset to 1080p or 4K."
                )
            )
        }
        if (exportCodec.contains("AV1", ignoreCase = true) && !hasCodecMime("video/av01")) {
            findings.add(
                QualityControlFinding(
                    category = "UNSUPPORTED_EXPORT_SETTINGS",
                    severity = QualityControlStatus.BLOCKED,
                    description = "Selected codec '$exportCodec' has no hardware/software MediaCodec encoder on this device.",
                    recommendedFix = "Select H.264 (AVC) in Export Presets."
                )
            )
        } else if (!hasCodecMime(MediaFormat.MIMETYPE_VIDEO_AVC)) {
            findings.add(
                QualityControlFinding(
                    category = "RENDERING_ERRORS",
                    severity = QualityControlStatus.BLOCKED,
                    description = "No MediaCodec H.264/AVC video encoder detected in current runtime (Robolectric/JVM or unsupported chipset).",
                    recommendedFix = "Run final MP4 hardware encode on a physical Android device with AVC MediaCodec support."
                )
            )
        } else {
            passed.add("H.264 MediaCodec encoder detected on device.")
        }

        val failedTasks = tasks.filter { it.status == ProductionTaskStatus.FAILED.name }
        if (failedTasks.isNotEmpty()) {
            findings.add(
                QualityControlFinding(
                    category = "RENDERING_ERRORS",
                    severity = QualityControlStatus.BLOCKED,
                    description = "${failedTasks.size} production task(s) remain in FAILED state: ${failedTasks.joinToString { it.title }}",
                    recommendedFix = "Inspect failed tasks in Production Control Center and resolve or retry."
                )
            )
        }

        val hasBlocked = findings.any { it.severity == QualityControlStatus.BLOCKED }
        val hasWarning = findings.any { it.severity == QualityControlStatus.WARNING }
        val status = when {
            hasBlocked -> QualityControlStatus.BLOCKED
            hasWarning -> QualityControlStatus.WARNING
            else -> QualityControlStatus.READY
        }

        val readiness = when (status) {
            QualityControlStatus.READY -> 100
            QualityControlStatus.WARNING -> (90 - (findings.count { it.severity == QualityControlStatus.WARNING } * 5)).coerceIn(60, 95)
            QualityControlStatus.BLOCKED -> (55 - (findings.count { it.severity == QualityControlStatus.BLOCKED } * 10)).coerceIn(10, 55)
        }

        ComprehensiveQcReport(
            projectId = projectId,
            overallStatus = status,
            readinessPercent = readiness,
            passedChecks = passed,
            findings = findings,
            canExportPlayableMp4 = !hasBlocked
        )
    }

    /**
     * Module 9: AI Script Doctor & Director Review.
     * Audits real DB story/scenes/characters via Gemini when available, or deterministic structural
     * analysis without faking AI scores or overwriting approved assets.
     */
    suspend fun runScriptDoctorReview(projectId: String): ComprehensiveScriptDoctorReport =
        withContext(Dispatchers.IO) {
            val story = database.storyIntelligenceDao().getStory(projectId)
            val scenes = database.screenplayDao().getScenesDirect(projectId).sortedBy { it.sceneNumber }
            val characters = database.characterDnaDao().getCharactersDirect(projectId)

            val route = providerRouter.evaluateRouting(
                IntelligentProviderRouter.TaskRequirements(
                    taskCategory = "STORY_TEXT",
                    requestedProviderId = "gemini-ai-logic"
                )
            )

            // Deterministic structural metrics built from real DB records (zero fake hardcoded 92%!)
            val hasThreeActs = story != null &&
                story.beginning.isNotBlank() && story.middle.isNotBlank() && story.climax.isNotBlank()
            val scenesWithoutDialogue = scenes.filter { it.dialoguesJson.isBlank() || it.dialoguesJson == "[]" }
            val shortActionScenes = scenes.filter { it.actionDescription.length < 40 }
            val plotHoles = mutableListOf<String>()
            if (scenes.isEmpty()) plotHoles.add("Zero screenplay scenes exist; narrative progression cannot be verified.")
            if (story == null) plotHoles.add("Story Intelligence acts (Beginning/Middle/Climax/Ending) are missing.")
            if (characters.isEmpty()) plotHoles.add("No Character DNA motivation profiles defined.")
            if (scenes.size >= 2 && scenes.all { it.location == scenes.first().location }) {
                plotHoles.add("All scenes share a single location ('${scenes.first().location}'); consider visual set variety.")
            }

            val suggestions = mutableListOf<ScriptDoctorSuggestion>()
            if (scenesWithoutDialogue.isNotEmpty()) {
                val target = scenesWithoutDialogue.first()
                suggestions.add(
                    ScriptDoctorSuggestion(
                        suggestionId = "sug-${UUID.randomUUID().toString().take(8)}",
                        dimension = "DIALOGUE",
                        targetSceneNumber = target.sceneNumber,
                        issueSummary = "Scene #${target.sceneNumber} ('${target.sceneTitle}') contains no spoken dialogue.",
                        proposedRevision = "Add subtext-driven character exchange advancing emotional stakes before '${target.sceneTransition}'."
                    )
                )
            }
            if (shortActionScenes.isNotEmpty()) {
                val target = shortActionScenes.first()
                suggestions.add(
                    ScriptDoctorSuggestion(
                        suggestionId = "sug-${UUID.randomUUID().toString().take(8)}",
                        dimension = "SCENE_PACING",
                        targetSceneNumber = target.sceneNumber,
                        issueSummary = "Scene #${target.sceneNumber} action block is sparse (${target.actionDescription.length} chars).",
                        proposedRevision = "Expand sensory blocking, ambient sound cues, and clear visual dramatic turning point."
                    )
                )
            }
            if (!hasThreeActs) {
                suggestions.add(
                    ScriptDoctorSuggestion(
                        suggestionId = "sug-${UUID.randomUUID().toString().take(8)}",
                        dimension = "STRUCTURE",
                        targetSceneNumber = null,
                        issueSummary = "Complete 3-act story arc (Beginning, Middle, Climax, Ending) is incomplete.",
                        proposedRevision = "Author distinct Act I hook, Act II midpoint reversal, Act III climax, and thematic resolution."
                    )
                )
            }

            // Optionally attempt live Gemini story polish analysis ONLY if Firebase AI Logic is verified initialized
            var aiSource = "DETERMINISTIC_STRUCTURAL_AUDIT (Gemini AI Unavailable / Offline)"
            var isAiConnected = false
            var structureSummary = if (hasThreeActs) {
                "3-Act structure verified in DB (${scenes.size} scenes mapped across Act progression)."
            } else {
                "Story structure incomplete: missing one or more act summaries in Story Intelligence DB."
            }
            var dialogueSummary = if (scenes.isEmpty()) {
                "No scenes available to audit dialogue."
            } else {
                "${scenes.size - scenesWithoutDialogue.size}/${scenes.size} scene(s) contain scripted dialogue."
            }

            if (route.isAllowedToExecute && scenes.isNotEmpty()) {
                val aiCritique = geminiService.generateHindiCinematicDialogue(
                    characterName = "SCRIPT_DOCTOR",
                    sceneContext = "Audit ${scenes.size} scenes for '${story?.movieTitle ?: projectId}': ${scenes.joinToString(" | ") { "S${it.sceneNumber}:${it.sceneTitle}" }}",
                    emotion = "Critical Editorial Review"
                )
                if (aiCritique.isSuccess) {
                    isAiConnected = true
                    aiSource = "GEMINI_AI_LOGIC (gemini-3.8-flash)"
                    aiCritique.getOrNull()?.let { result ->
                        structureSummary = "$structureSummary AI note: ${result.dialogueEnglishSub}"
                    }
                }
            }

            ComprehensiveScriptDoctorReport(
                projectId = projectId,
                analysisSource = aiSource,
                isAiConnected = isAiConnected,
                structureNotes = structureSummary,
                characterDevelopmentNotes = if (characters.isEmpty()) "No Character DNA motivations found." else "Audited ${characters.size} character(s): ${characters.joinToString { "${it.name} (${it.personality.take(45)})" }}",
                dialogueQualityNotes = dialogueSummary,
                scenePacingNotes = "${scenes.size} scene(s) audited; ${shortActionScenes.size} sparse action block(s) flagged.",
                emotionalProgressionNotes = scenes.joinToString(" -> ") { "S${it.sceneNumber}:${it.emotionalDirection.ifBlank { "Unspecified" }}" }.ifBlank { "No emotional beats logged." },
                actionContinuityNotes = if (scenes.size > 1) "Checked ${scenes.size} transitions across ${scenes.map { it.location }.distinct().size} distinct locations." else "Need >= 2 scenes for cross-scene action continuity comparison.",
                plotHoleAlerts = plotHoles,
                climaxAssessment = story?.climax?.ifBlank { "Climax beat not yet defined." } ?: "No climax record in Story Intelligence DB.",
                endingAssessment = story?.ending?.ifBlank { "Ending resolution not yet defined." } ?: "No ending record in Story Intelligence DB.",
                suggestions = suggestions
            )
        }

    /**
     * Module 14: Final Movie Production Report Generator.
     */
    suspend fun generateFinalProductionReport(projectId: String): FinalMovieProductionReport =
        withContext(Dispatchers.IO) {
            val plan = database.phase10PlanDao().getPlan(projectId)
            val project = database.movieProjectDao().getProjectById(projectId)
            val scenes = database.screenplayDao().getScenesDirect(projectId)
            val sceneOps = database.sceneOperationDao().getForProject(projectId)
            val assets = database.generatedAssetDao().getAssetsByProject(projectId).first()
            val characters = database.characterDnaDao().getCharactersDirect(projectId)
            val tasks = database.productionTaskDao().getTasksForProject(projectId)
            val timeline = database.editorTimelineDao().getClipsForProject(projectId)
            val qc = runQualityControlAudit(projectId)
            val usage = ApiUsageTracker.getInstance().getSummary()

            val failedTasks = tasks.filter { it.status == ProductionTaskStatus.FAILED.name }
            val completedTasks = tasks.count { it.status == ProductionTaskStatus.COMPLETED.name }
            val approvedScenes = sceneOps.count {
                it.operationIndex == SceneOperationType.SCENE_APPROVAL.index && it.isApproved
            }
            val exportsDir = File(context.filesDir, "exports")
            val mp4Files = exportsDir.listFiles { f -> f.extension.equals("mp4", ignoreCase = true) }?.toList().orEmpty()
            val validMp4 = mp4Files.filter { isPlayableMp4HeaderPresent(it) }

            val report = FinalMovieProductionReport(
                projectId = projectId,
                movieTitle = plan?.movieTitle ?: project?.title ?: projectId,
                productionSummary = "Project '$projectId': $completedTasks/${tasks.size} DAG task(s) completed, status=${plan?.status ?: "UNPLANNED"}, QC=${qc.overallStatus.name} (${qc.readinessPercent}%).",
                sceneCompletionReport = "${scenes.size} screenplay scene(s), $approvedScenes explicitly approved, ${sceneOps.count { it.status == "COMPLETED" }}/${sceneOps.size} scene operations completed.",
                assetReport = "${assets.size} generated asset(s) (${assets.count { it.mediaType == "IMAGE" }} images, ${assets.count { it.mediaType == "VIDEO" }} video references); ${timeline.size} timeline clip(s).",
                characterConsistencyReport = "${characters.size} Character DNA profile(s); ${characters.count { !it.referenceImageUri.isNullOrBlank() }} with reference images. Cross-shot pixel identity cannot be guaranteed unless provider supports biometric face lock.",
                audioReport = "Audio/Dialogue/Music timeline clips: ${timeline.count { it.trackType.name.contains("AUDIO") || it.trackType.name.contains("DIALOGUE") || it.trackType.name.contains("MUSIC") }} track entries.",
                videoReport = "Video timeline clips: ${timeline.count { it.trackType.name == "MAIN_VIDEO" }} clip(s); export codec status: ${if (hasCodecMime(MediaFormat.MIMETYPE_VIDEO_AVC)) "H.264 AVC Available" else "H.264 MediaCodec Unavailable in current runtime"}.",
                failedTaskReport = if (failedTasks.isEmpty()) "0 unresolved failed tasks." else "${failedTasks.size} failed task(s): " + failedTasks.joinToString("; ") { "${it.title}: ${it.errorMessage}" },
                costReport = "Planned Estimate: ${if (plan?.pricingDisclosed == true) "$${String.format("%.2f", plan.estimatedCostUsd)} USD" else "Pricing unavailable for one or more providers"} | Session Tracked API Spend: $${String.format("%.4f", usage.totalCostUsd)} USD.",
                renderingReport = "Playable MP4 check: ${validMp4.size} verified MP4 container(s) found out of ${mp4Files.size} file(s) in exports/.",
                finalExportInfo = if (validMp4.isNotEmpty()) {
                    "Verified MP4 ready: ${validMp4.last().absolutePath} (${validMp4.last().length()} bytes)"
                } else {
                    "NO PLAYABLE MP4 EXPORTED YET (${qc.findings.firstOrNull { it.severity == QualityControlStatus.BLOCKED }?.description ?: "Run hardware Film Editor export on device"})."
                },
                overallQcStatus = qc.overallStatus
            )

            val json = JSONObject().apply {
                put("projectId", report.projectId)
                put("movieTitle", report.movieTitle)
                put("productionSummary", report.productionSummary)
                put("sceneCompletionReport", report.sceneCompletionReport)
                put("assetReport", report.assetReport)
                put("characterConsistencyReport", report.characterConsistencyReport)
                put("audioReport", report.audioReport)
                put("videoReport", report.videoReport)
                put("failedTaskReport", report.failedTaskReport)
                put("costReport", report.costReport)
                put("renderingReport", report.renderingReport)
                put("finalExportInfo", report.finalExportInfo)
                put("overallQcStatus", report.overallQcStatus.name)
            }.toString()

            database.productionReportDao().upsertReport(
                ProductionReportEntity(
                    projectId = projectId,
                    reportJson = json,
                    overallQcStatus = report.overallQcStatus.name
                )
            )
            report
        }

    private fun isLocalPlayableMedia(uriString: String): Boolean {
        if (uriString.isBlank() || uriString.startsWith("virtual://") || uriString.startsWith("content://com.example.provider")) {
            return false
        }
        return if (uriString.startsWith("file://") || uriString.startsWith("/")) {
            val path = uriString.removePrefix("file://")
            val file = File(path)
            file.exists() && file.length() > 128 && !uriString.endsWith("_poster.png")
        } else {
            uriString.startsWith("content://")
        }
    }

    private fun isKnownDummyOrUnplayablePath(uriString: String): Boolean {
        if (uriString.startsWith("virtual://") || uriString.startsWith("content://com.example.provider")) return true
        if (uriString.endsWith("_poster.png")) return true
        if (uriString.startsWith("file://") || uriString.startsWith("/")) {
            val file = File(uriString.removePrefix("file://"))
            if (!file.exists() || file.length() <= 128L) return true
        }
        return false
    }

    private fun isPlayableMp4HeaderPresent(file: File): Boolean {
        if (!file.exists() || file.length() < 64L) return false
        return try {
            val header = file.inputStream().use { stream ->
                val buf = ByteArray(minOf(64, file.length().toInt()))
                stream.read(buf)
                String(buf, Charsets.ISO_8859_1)
            }
            // Genuine ISO BMFF/MP4 contains 'ftyp' box atom, unlike dummy text/0x55 buffers
            header.contains("ftyp")
        } catch (_: Throwable) {
            false
        }
    }

    private fun hasCodecMime(mime: String): Boolean {
        return try {
            MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.any { info ->
                info.isEncoder && info.supportedTypes.any { it.equals(mime, ignoreCase = true) }
            }
        } catch (_: Throwable) {
            false
        }
    }
}
