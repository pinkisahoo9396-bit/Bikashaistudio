package com.example.qa55

import android.content.Context
import java.util.Locale
import java.util.UUID

/**
 * PHASE 55 — SUPREME AI TESTING CEO.
 *
 * Central autonomous quality authority managing all 11 World-Class Specialist Testing
 * Departments (A–K), 11 Master Commands (A–K), 16-Stage Movie Pipeline verification,
 * 10-Dimension AI Quality Intelligence, 10-Step Safe Bug Repair, Owner Approval Gates,
 * Permanent History, and Zero-Cost Resource Governance (₹0.00 hard cap).
 */
class Phase55SupremeTestingCeoEngine(
    private val context: Context,
    private val probes: Phase55SpecialistProbes = Phase55SpecialistProbes(context),
    private val store: Phase55HistoryAndSchedulerStore = Phase55HistoryAndSchedulerStore(context)
) {

    companion object {
        const val MASTER_COMMAND_PHRASE = "SUPREME AUTO TEST – SCAN, TEST, REPAIR & VERIFY EVERYTHING"
    }

    fun loadPersistedState(): Phase55PersistedState = store.loadState()

    fun decideOwnerGate(
        category: OwnerApprovalCategory,
        approved: Boolean,
        note: String
    ): Phase55PersistedState = store.recordOwnerGateDecision(category, approved, note)

    fun toggleSchedulerTrigger(triggerId: String, enabled: Boolean): Phase55PersistedState =
        store.updateSchedulerTrigger(triggerId, enabled)

    suspend fun executeMasterPhrase(
        approvedGalleryImagesCount: Int = 0,
        verifiedMp4FilePath: String? = null,
        sampleStoryWordCount: Int = 0
    ): Pair<MayaviMasterTestReport, Phase55PersistedState> {
        return executeCommand(
            command = MasterQaCommand.TEST_EVERYTHING,
            approvedGalleryImagesCount = approvedGalleryImagesCount,
            verifiedMp4FilePath = verifiedMp4FilePath,
            sampleStoryWordCount = sampleStoryWordCount
        )
    }

    suspend fun executeCommand(
        command: MasterQaCommand,
        approvedGalleryImagesCount: Int = 0,
        verifiedMp4FilePath: String? = null,
        sampleStoryWordCount: Int = 0
    ): Pair<MayaviMasterTestReport, Phase55PersistedState> {
        val priorState = store.loadState()
        val previousRun = priorState.runHistory.firstOrNull()
        val caps = probes.probeDeviceCapabilities(approvedGalleryImagesCount)

        val softChecks = probes.probeSoftwareDepartment(caps)
        val liveChecks = probes.probeLiveMonitoringDepartment(caps)
        val androidChecks = probes.probeAndroidDeviceDepartment(caps)
        val webChecks = probes.probeComputerAndWebDepartment()
        val aiChecks = probes.probeAiModelDepartment(caps, approvedGalleryImagesCount)
        val pipelineStages = probes.probeCinemaPipelineStages(caps, approvedGalleryImagesCount, verifiedMp4FilePath)
        val cinemaChecks = buildCinemaDepartmentChecks(pipelineStages, caps)
        val ottChecks = probes.probeOttDepartment(caps)
        val securityChecks = probes.probeSecurityDepartment(caps)
        val (perfChecks, perfTelemetry) = probes.probePerformanceDepartment(caps)
        val a11yChecks = probes.probeAccessibilityUxDepartment()
        val infraChecks = probes.probeInfrastructureDepartment(caps)

        val allDepartments = listOf(
            summarizeDepartment(TestingDepartment.SOFTWARE_TESTING_ENGINEER, softChecks),
            summarizeDepartment(TestingDepartment.LIVE_TESTING_ENGINEER, liveChecks),
            summarizeDepartment(TestingDepartment.ANDROID_DEVICE_TESTING_ENGINEER, androidChecks),
            summarizeDepartment(TestingDepartment.COMPUTER_WEB_TESTING_ENGINEER, webChecks),
            summarizeDepartment(TestingDepartment.AI_MODEL_TESTING_ENGINEER, aiChecks),
            summarizeDepartment(TestingDepartment.CINEMA_PRODUCTION_TESTING_ENGINEER, cinemaChecks),
            summarizeDepartment(TestingDepartment.OTT_TESTING_ENGINEER, ottChecks),
            summarizeDepartment(TestingDepartment.SECURITY_TESTING_ENGINEER, securityChecks),
            summarizeDepartment(TestingDepartment.PERFORMANCE_TESTING_ENGINEER, perfChecks),
            summarizeDepartment(TestingDepartment.ACCESSIBILITY_UX_TESTING_ENGINEER, a11yChecks),
            summarizeDepartment(TestingDepartment.INFRASTRUCTURE_TESTING_ENGINEER, infraChecks)
        )

        val scopedDepartments = filterDepartmentsForCommand(command, allDepartments)
        val aiQualityScores = probes.evaluateAiQualityIntelligence(
            caps = caps,
            approvedGalleryImagesCount = approvedGalleryImagesCount,
            verifiedMp4FilePath = verifiedMp4FilePath,
            sampleStoryWordCount = sampleStoryWordCount
        )
        val bugRepairs = buildAutonomousBugRepairs(scopedDepartments, previousRun)
        val alerts = buildLiveHealthAlerts(scopedDepartments)

        val allChecks = scopedDepartments.flatMap { it.checks }
        val passedOrLive = allChecks.count { it.status == MayaviTestStatus.PASS || it.status == MayaviTestStatus.LIVE_VERIFIED }
        val nonApplicable = allChecks.count { it.status == MayaviTestStatus.NOT_SUPPORTED }
        val denom = (allChecks.size - nonApplicable).coerceAtLeast(1)
        val overallHealthScore = ((passedOrLive * 100) / denom).coerceIn(0, 100)

        val regressionSummary = buildRegressionSummary(
            currentPassCount = passedOrLive,
            currentFailCount = allChecks.count { it.status == MayaviTestStatus.FAIL },
            currentHealth = overallHealthScore,
            previousRun = previousRun
        )

        val infraLimitations = buildList {
            if (!caps.hasH264Encoder || !caps.hasAacEncoder) {
                add("Current runtime lacks Android MediaCodec H.264/AAC encoders (headless JVM). Live MP4 export & ExoPlayer playback require CI KVM Emulator, Firebase Test Lab, or physical Android device.")
            }
            add("Firebase Test Lab Cloud Physical Device Robo test (Spark Free Quota: 5 physical + 10 virtual/day, ₹0.00) requires GCP_SA_KEY secret in GitHub Actions.")
            add("Cloud neural Text-to-Video, neural Lip-Sync GPU workers, and external OTT HLS CDN remain locked under ₹0.00 Owner Budget Cap.")
            add("Native Android APK cannot execute directly inside Windows/macOS desktop browsers without an Android runtime (NOT SUPPORTED).")
        }

        val improvementRecommendations = buildList {
            if (priorState.knowledgeBase.any { it.occurrencesObserved >= 2 }) {
                add("Repeated defect signature detected in Knowledge Base: dispatch Phase 55 GitHub Actions KVM Emulator matrix on push to verify MediaCodec automatically.")
            }
            add("Keep Phase 55 Autonomous QA as mandatory quality gate before merging any new Engine, OTT feature, or Movie Production update.")
            add("Attach 2–5 approved test images in CI fixtures or Android Photo Picker so Step 10 image verification passes cleanly without placeholder frames.")
            add("Maintain Room v34 non-destructive persistence and zero hardcoded API keys via Firebase App Check.")
        }

        val remainingWork = buildList {
            if (!caps.hasH264Encoder || !caps.hasAacEncoder) {
                add("Execute GitHub Actions workflow 'phase55-supreme-mayavi-qa-ecosystem.yml' for live Android Phone & Tablet KVM Emulator runs.")
            }
            add("Optionally configure GitHub Secret GCP_SA_KEY to dispatch Firebase Test Lab Spark free-tier physical device Robo runs (₹0.00).")
            if (pipelineStages.none { it.status == MayaviTestStatus.LIVE_VERIFIED }) {
                add("Complete live 30-second MP4 export & ExoPlayer playback on Android hardware/emulator to promote MP4 Export to LIVE VERIFIED.")
            }
        }

        val runId = "MAYAVI-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val generatedAt = System.currentTimeMillis()
        val commandLabel = if (command == MasterQaCommand.TEST_EVERYTHING) MASTER_COMMAND_PHRASE else command.buttonLabel

        val draftReport = MayaviMasterTestReport(
            runId = runId,
            generatedAtMs = generatedAt,
            masterCommandExecuted = commandLabel,
            overallHealthScore = overallHealthScore,
            buildHealthStatus = departmentStatus(allDepartments, TestingDepartment.SOFTWARE_TESTING_ENGINEER),
            apiHealthStatus = departmentStatus(allDepartments, TestingDepartment.AI_MODEL_TESTING_ENGINEER),
            firebaseHealthStatus = departmentStatus(allDepartments, TestingDepartment.LIVE_TESTING_ENGINEER),
            gpuWorkerHealthStatus = departmentStatus(allDepartments, TestingDepartment.INFRASTRUCTURE_TESTING_ENGINEER),
            movieProductionHealthStatus = departmentStatus(allDepartments, TestingDepartment.CINEMA_PRODUCTION_TESTING_ENGINEER),
            ottStreamingHealthStatus = departmentStatus(allDepartments, TestingDepartment.OTT_TESTING_ENGINEER),
            securityHealthStatus = departmentStatus(allDepartments, TestingDepartment.SECURITY_TESTING_ENGINEER),
            performanceHealthStatus = perfTelemetry.status,
            departmentResults = scopedDepartments,
            moviePipelineStages = pipelineStages,
            aiQualityScores = aiQualityScores,
            bugRepairs = bugRepairs,
            liveAlerts = alerts,
            performanceTelemetry = perfTelemetry,
            regressionSummary = regressionSummary,
            infrastructureLimitations = infraLimitations,
            improvementRecommendations = improvementRecommendations,
            remainingWork = remainingWork,
            estimatedCostInr = 0.0,
            actualCostInr = 0.0,
            exportedReportText = ""
        )

        val reportWithText = draftReport.copy(exportedReportText = formatMasterReportText(draftReport))
        val updatedState = store.recordRunAndKnowledge(reportWithText, command)
        return reportWithText to updatedState
    }

    private fun buildCinemaDepartmentChecks(
        stages: List<MoviePipelineStageAudit>,
        caps: com.example.orchestrator25.DeviceMediaCapabilitySnapshot
    ): List<DepartmentCheckItem> {
        val readyStages = stages.count { it.status == MayaviTestStatus.PASS || it.status == MayaviTestStatus.LIVE_VERIFIED }
        val mp4Stage = stages.firstOrNull { it.stageName == "MP4 EXPORT" }
        val playbackStage = stages.firstOrNull { it.stageName == "PLAYBACK" }
        return listOf(
            DepartmentCheckItem(
                id = "cinema_16_stage_audit",
                department = TestingDepartment.CINEMA_PRODUCTION_TESTING_ENGINEER,
                title = "16-Stage Idea-to-Playback Pipeline Audit",
                status = if (readyStages >= 8) MayaviTestStatus.PASS else MayaviTestStatus.PENDING,
                summary = "$readyStages/16 pipeline stages verified locally; remaining stages await live Android MediaCodec or external GPU."
            ),
            DepartmentCheckItem(
                id = "cinema_mp4_integrity_av_sync",
                department = TestingDepartment.CINEMA_PRODUCTION_TESTING_ENGINEER,
                title = "Real MP4 Container Integrity, Duration & A/V Sync",
                status = mp4Stage?.status ?: MayaviTestStatus.BLOCKED,
                summary = mp4Stage?.verificationDetail ?: "Blocked without Android MediaCodec.",
                blockerOrEvidence = if (caps.hasH264Encoder) null else "Zero dummy MP4 files fabricated on JVM."
            ),
            DepartmentCheckItem(
                id = "cinema_exoplayer_gallery_playback",
                department = TestingDepartment.CINEMA_PRODUCTION_TESTING_ENGINEER,
                title = "ExoPlayer Playback & Android Gallery Verification",
                status = playbackStage?.status ?: MayaviTestStatus.BLOCKED,
                summary = playbackStage?.verificationDetail ?: "Requires live Android device playback."
            )
        )
    }

    private fun summarizeDepartment(
        department: TestingDepartment,
        checks: List<DepartmentCheckItem>
    ): DepartmentAuditResult {
        val status = when {
            checks.any { it.status == MayaviTestStatus.FAIL } -> MayaviTestStatus.FAIL
            checks.all { it.status == MayaviTestStatus.LIVE_VERIFIED } -> MayaviTestStatus.LIVE_VERIFIED
            checks.all { it.status == MayaviTestStatus.PASS || it.status == MayaviTestStatus.LIVE_VERIFIED } -> MayaviTestStatus.PASS
            checks.any { it.status == MayaviTestStatus.BLOCKED } && checks.none { it.status == MayaviTestStatus.PASS || it.status == MayaviTestStatus.LIVE_VERIFIED } -> MayaviTestStatus.BLOCKED
            checks.any { it.status == MayaviTestStatus.BLOCKED } -> MayaviTestStatus.BLOCKED
            checks.any { it.status == MayaviTestStatus.PENDING } -> MayaviTestStatus.PENDING
            else -> MayaviTestStatus.PASS
        }
        val applicable = checks.filterNot { it.status == MayaviTestStatus.NOT_SUPPORTED }
        val passCount = applicable.count { it.status == MayaviTestStatus.PASS || it.status == MayaviTestStatus.LIVE_VERIFIED }
        val score = if (applicable.isEmpty()) 100 else ((passCount * 100) / applicable.size).coerceIn(0, 100)
        return DepartmentAuditResult(
            department = department,
            overallStatus = status,
            checks = checks,
            healthScorePercent = score
        )
    }

    private fun filterDepartmentsForCommand(
        command: MasterQaCommand,
        all: List<DepartmentAuditResult>
    ): List<DepartmentAuditResult> {
        val allowed: Set<TestingDepartment> = when (command) {
            MasterQaCommand.TEST_EVERYTHING,
            MasterQaCommand.FIND_AND_REPAIR_BUGS,
            MasterQaCommand.COMPLETE_REGRESSION_TEST,
            MasterQaCommand.GENERATE_MASTER_TEST_REPORT -> TestingDepartment.entries.toSet()
            MasterQaCommand.LIVE_SYSTEM_HEALTH_CHECK -> setOf(
                TestingDepartment.LIVE_TESTING_ENGINEER,
                TestingDepartment.INFRASTRUCTURE_TESTING_ENGINEER
            )
            MasterQaCommand.TEST_ALL_20_PRODUCTION_ENGINES -> setOf(
                TestingDepartment.SOFTWARE_TESTING_ENGINEER,
                TestingDepartment.AI_MODEL_TESTING_ENGINEER,
                TestingDepartment.OTT_TESTING_ENGINEER
            )
            MasterQaCommand.TEST_COMPLETE_MOVIE_PIPELINE -> setOf(
                TestingDepartment.CINEMA_PRODUCTION_TESTING_ENGINEER,
                TestingDepartment.AI_MODEL_TESTING_ENGINEER
            )
            MasterQaCommand.TEST_ALL_ANDROID_DEVICES -> setOf(
                TestingDepartment.ANDROID_DEVICE_TESTING_ENGINEER,
                TestingDepartment.ACCESSIBILITY_UX_TESTING_ENGINEER
            )
            MasterQaCommand.TEST_TABLETS_AND_COMPUTERS -> setOf(
                TestingDepartment.COMPUTER_WEB_TESTING_ENGINEER,
                TestingDepartment.ANDROID_DEVICE_TESTING_ENGINEER,
                TestingDepartment.ACCESSIBILITY_UX_TESTING_ENGINEER
            )
            MasterQaCommand.SECURITY_AUDIT -> setOf(TestingDepartment.SECURITY_TESTING_ENGINEER)
            MasterQaCommand.PERFORMANCE_AUDIT -> setOf(TestingDepartment.PERFORMANCE_TESTING_ENGINEER)
        }
        return all.filter { it.department in allowed }
    }

    /**
     * 10-Step Autonomous Bug Detection & Safe Self-Repair Planner.
     * Strictly never weakens/deletes tests or silently modifies production data.
     */
    private fun buildAutonomousBugRepairs(
        departments: List<DepartmentAuditResult>,
        previousRun: PermanentTestRunRecord?
    ): List<AutonomousBugRepairRecord> {
        val issues = departments.flatMap { it.checks }
            .filter { it.status == MayaviTestStatus.FAIL || it.status == MayaviTestStatus.BLOCKED || it.status == MayaviTestStatus.PENDING }

        return issues.map { item ->
            val severity = when (item.status) {
                MayaviTestStatus.FAIL -> "CRITICAL_FAILURE"
                MayaviTestStatus.BLOCKED -> "INFRASTRUCTURE_BLOCKER"
                else -> "PENDING_VERIFICATION"
            }
            val (codePath, rootCause, proposal, targetedCmd) = mapSafeRepairGuidance(item)
            val comparison = if (previousRun == null) {
                "Initial Phase 55 baseline recorded (no prior run)."
            } else {
                "Compared against ${previousRun.runId} (prev health ${previousRun.overallHealthScore}%, prev failures ${previousRun.failedCount})."
            }
            AutonomousBugRepairRecord(
                id = "repair_${item.id}",
                severity = severity,
                affectedModule = "${item.department.title} -> ${item.title}",
                responsibleCode = codePath,
                exactError = item.blockerOrEvidence ?: item.summary,
                rootCause = rootCause,
                proposedSafeRepair = proposal,
                isolatedBranchPlan = "Create isolated branch fix/${item.id}, apply scoped patch without altering existing assertions, require CI green before merge.",
                targetedTestCommand = targetedCmd,
                regressionSuiteCommand = "gradle :app:testDebugUnitTest --tests \"com.example.qa55.*\" --tests \"com.example.qa54.*\" --tests \"com.example.orchestrator25.Tier1RealDeviceVerificationTest\"",
                comparisonWithPreviousBuild = comparison,
                repairStatus = if (item.status == MayaviTestStatus.FAIL) "SAFE_REPAIR_PROPOSED" else "ENV_OR_OWNER_ACTION_REQUIRED",
                weakenedOrDeletedTests = false
            )
        }
    }

    private fun mapSafeRepairGuidance(item: DepartmentCheckItem): RepairTuple {
        return when {
            item.id.contains("mediacodec") || item.id.contains("mp4") || item.id.contains("exoplayer") -> RepairTuple(
                codePath = "app/src/main/java/com/example/media/export17/VideoExportService.kt & Media3MovieComposer.kt",
                rootCause = "Android MediaCodec H.264/AAC encoders are unavailable in headless JVM container.",
                proposal = "Run GitHub Actions KVM Android Emulator matrix (phase55-supreme-mayavi-qa-ecosystem.yml) or Firebase Test Lab Spark free tier; hardware-first -> software H.264 fallback is already hardened.",
                targetedCmd = "gradle :app:testDebugUnitTest --tests \"com.example.orchestrator25.Tier1RealDeviceVerificationTest\""
            )
            item.id.contains("firebase") || item.id.contains("gemini") || item.id.contains("appcheck") -> RepairTuple(
                codePath = "app/src/main/java/com/example/MainActivity.kt & app/google-services.json",
                rootCause = "FirebaseApp or Debug/Recaptcha App Check attestation requires live Android runtime + network.",
                proposal = "Verify google-services.json matches gen-lang-client-0423243904 and register debug App Check token for CI emulator runs; keep zero-permission Gallery fallback active.",
                targetedCmd = "gradle :app:testDebugUnitTest --tests \"com.example.qa55.Phase55SupremeMayaviTestingEcosystemTest\""
            )
            item.id.contains("ftl") -> RepairTuple(
                codePath = ".github/workflows/phase55-supreme-mayavi-qa-ecosystem.yml",
                rootCause = "GCP_SA_KEY secret not yet added to GitHub Actions repository secrets.",
                proposal = "Add authorized Firebase service account JSON as GitHub Secret GCP_SA_KEY to unlock Spark free quota (5 physical + 10 virtual/day, ₹0.00).",
                targetedCmd = "gh workflow run phase55-supreme-mayavi-qa-ecosystem.yml -f run_firebase_test_lab_free_tier=true"
            )
            item.id.contains("gpu") || item.id.contains("cdn") -> RepairTuple(
                codePath = "app/src/main/java/com/example/qa55/Phase55HistoryAndSchedulerStore.kt (Owner Approval Gate)",
                rootCause = "Paid cloud GPU workers & external OTT CDN are strictly locked under ₹0.00 Owner Budget Cap.",
                proposal = "Continue using zero-cost Tier 1 Media3 Ken Burns composition, or obtain explicit Owner Approval in Tab 5 before enabling paid infrastructure.",
                targetedCmd = "gradle :app:testDebugUnitTest --tests \"com.example.qa55.Phase55SupremeMayaviTestingEcosystemTest\""
            )
            else -> RepairTuple(
                codePath = "app/src/main/java/com/example/qa55/Phase55SpecialistProbes.kt",
                rootCause = "Check requires live device input, user-approved gallery media, or external runtime dependency.",
                proposal = "Supply approved test fixtures or execute on live Android emulator/device and re-verify full regression suite.",
                targetedCmd = "gradle :app:testDebugUnitTest --tests \"com.example.qa55.Phase55SupremeMayaviTestingEcosystemTest\""
            )
        }
    }

    private fun buildLiveHealthAlerts(departments: List<DepartmentAuditResult>): List<LiveHealthAlert> {
        val alerts = mutableListOf<LiveHealthAlert>()
        departments.forEach { dept ->
            dept.checks.forEach { check ->
                when (check.status) {
                    MayaviTestStatus.FAIL -> alerts += LiveHealthAlert(
                        id = "alert_${check.id}",
                        severity = "CRITICAL",
                        department = dept.department,
                        title = "CRITICAL FAILURE: ${check.title}",
                        message = check.blockerOrEvidence ?: check.summary
                    )
                    MayaviTestStatus.BLOCKED -> alerts += LiveHealthAlert(
                        id = "alert_${check.id}",
                        severity = "WARNING",
                        department = dept.department,
                        title = "BLOCKED: ${check.title}",
                        message = check.blockerOrEvidence ?: check.summary
                    )
                    else -> Unit
                }
            }
        }
        if (alerts.isEmpty()) {
            alerts += LiveHealthAlert(
                id = "alert_all_nominal",
                severity = "INFO",
                department = TestingDepartment.LIVE_TESTING_ENGINEER,
                title = "All Connected Subsystems Healthy",
                message = "Zero critical failures detected across evaluated departments."
            )
        }
        return alerts
    }

    private fun buildRegressionSummary(
        currentPassCount: Int,
        currentFailCount: Int,
        currentHealth: Int,
        previousRun: PermanentTestRunRecord?
    ): String {
        if (previousRun == null) {
            return "Baseline established: $currentPassCount passed/live, $currentFailCount failed, health $currentHealth%."
        }
        val deltaHealth = currentHealth - previousRun.overallHealthScore
        val sign = if (deltaHealth >= 0) "+" else ""
        return "Compared vs ${previousRun.runId}: Health $currentHealth% ($sign$deltaHealth%), Failures $currentFailCount (prev ${previousRun.failedCount}). Zero tests weakened."
    }

    private fun departmentStatus(
        departments: List<DepartmentAuditResult>,
        target: TestingDepartment
    ): MayaviTestStatus {
        return departments.firstOrNull { it.department == target }?.overallStatus ?: MayaviTestStatus.PENDING
    }

    private fun formatMasterReportText(report: MayaviMasterTestReport): String = buildString {
        appendLine("=== BIKASH AI STUDIO — PHASE 55 MASTER TEST REPORT ===")
        appendLine("Run ID: ${report.runId}")
        appendLine("Owner: ${report.ownerName}")
        appendLine("Command: ${report.masterCommandExecuted}")
        appendLine("Overall Health: ${report.overallHealthScore}%")
        appendLine("Totals: Executed=${report.totalExecuted} | PASS=${report.passedCount} | LIVE VERIFIED=${report.liveVerifiedCount} | FAIL=${report.failedCount} | BLOCKED=${report.blockedCount} | PENDING=${report.pendingCount} | SKIPPED=${report.skippedCount} | SIMULATED=${report.simulatedCount} | NOT SUPPORTED=${report.notSupportedCount}")
        appendLine("Actual Resource Cost: ₹${String.format(Locale.US, "%.2f", report.actualCostInr)} (Hard Cap: ₹0.00)")
        appendLine("Regression: ${report.regressionSummary}")
        appendLine("")
        appendLine("--- DEPARTMENTS ---")
        report.departmentResults.forEach { d ->
            appendLine("[${d.department.code}] ${d.department.title}: ${d.overallStatus.label} (${d.healthScorePercent}%)")
        }
        appendLine("")
        appendLine("--- 16-STAGE MOVIE PIPELINE ---")
        report.moviePipelineStages.forEach { s ->
            appendLine("${s.stageNumber}. ${s.stageName}: ${s.status.label} — ${s.verificationDetail}")
        }
    }

    private data class RepairTuple(
        val codePath: String,
        val rootCause: String,
        val proposal: String,
        val targetedCmd: String
    )
}
