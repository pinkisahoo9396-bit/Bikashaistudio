package com.example.qa57

/**
 * Mandatory 7 honest verification status categories for Phase 57.
 * Strict rule: Never convert PENDING, BLOCKED, OWNER_SETUP_REQUIRED, or SIMULATED into PASS.
 */
enum class Phase57HonestStatus(val label: String) {
    PASS("PASS"),
    FAIL("FAIL"),
    PENDING("PENDING"),
    BLOCKED("BLOCKED"),
    OWNER_SETUP_REQUIRED("OWNER_SETUP_REQUIRED"),
    SIMULATED("SIMULATED"),
    LIVE_VERIFIED("LIVE_VERIFIED")
}

/**
 * The 10 automated Android Device Lab profiles covering phones, tablets, orientations,
 * split-screen multi-window, low-memory, screen densities, and API levels.
 */
data class Phase57DeviceLabProfile(
    val profileId: String,
    val displayName: String,
    val formFactor: String, // PHONE, TABLET, SPLIT_SCREEN, LOW_MEMORY
    val apiLevel: Int,
    val resolutionPx: String,
    val densityDpi: Int,
    val densityBucket: String,
    val orientation: String,
    val ramMb: Int,
    val splitScreenMode: Boolean,
    val executionTarget: String, // ROBOLECTRIC_JVM, GITHUB_ACTIONS_KVM_EMULATOR, FIREBASE_TEST_LAB_FREE
    val status: Phase57HonestStatus,
    val testEnvironment: String,
    val timestampIso: String,
    val evidence: String,
    val logExcerpt: String
)

/**
 * Isolated QA 30-second MP4 generation, ExoPlayer playback & Scoped Gallery export verification result.
 * Always tagged as a separate QA test project so user movie projects remain untouched.
 */
data class Phase57QaMediaPipelineReport(
    val qaProjectId: String,
    val qaOutputLabel: String,
    val mp4GenerationStatus: Phase57HonestStatus,
    val exoPlayerPlaybackStatus: Phase57HonestStatus,
    val galleryExportStatus: Phase57HonestStatus,
    val h264VideoStreamVerified: Boolean,
    val aacAudioStreamVerified: Boolean,
    val avSyncVerified: Boolean,
    val validIsoBmffContainer: Boolean,
    val dummyMp4Fabricated: Boolean,
    val actualFilePath: String?,
    val actualFileSizeBytes: Long,
    val actualDurationSeconds: Double,
    val sha256Checksum: String?,
    val exoPlayerControlsVerified: List<String>,
    val galleryDestinationFolder: String,
    val galleryContentUri: String?,
    val testEnvironment: String,
    val timestampIso: String,
    val evidence: String,
    val logs: List<String>
)

/**
 * Tier 2 Cloud GPU Live Testing Audit covering FLUX, LTX-Video, Wan 2.1, Kokoro TTS,
 * MuseTalk, SHA-256 verification, retry/failure handling, Firestore queue sync, and worker health.
 */
data class Phase57Tier2GpuTestResult(
    val overallStatus: Phase57HonestStatus,
    val workerHealthStatus: Phase57HonestStatus,
    val endpointConfigured: Boolean,
    val bearerTokenConfigured: Boolean,
    val httpsAndSsrfValidated: Boolean,
    val imageFluxStatus: Phase57HonestStatus,
    val videoLtxWanStatus: Phase57HonestStatus,
    val voiceKokoroStatus: Phase57HonestStatus,
    val lipSyncMuseTalkStatus: Phase57HonestStatus,
    val sha256BinaryValidationStatus: Phase57HonestStatus,
    val retryAndFailureHandlingStatus: Phase57HonestStatus,
    val firestoreQueueSyncStatus: Phase57HonestStatus,
    val testEnvironment: String,
    val timestampIso: String,
    val evidence: String,
    val logs: List<String>
)

/**
 * Autonomous Bug Detection, Stack-Trace Diagnosis & Safe Isolated Repair Plan.
 */
data class Phase57BugDiagnosisRecord(
    val bugId: String,
    val severity: String, // P0_CRITICAL, P1_HIGH, P2_MEDIUM, P3_INFO
    val domain: String,
    val stackTraceOrSignal: String,
    val rootCause: String,
    val isolatedRepairProposal: String,
    val targetedTestSuite: String,
    val regressionSuiteRequired: String,
    val safeToAutoApply: Boolean,
    val rejectedReasonIfUnsafe: String?,
    val requiresOwnerApproval: Boolean,
    val ownerApprovalGateType: String?, // DESTRUCTIVE_DB_MIGRATION, PRODUCTION_DEPLOYMENT, SECURITY_RULES_CHANGE, PAID_SERVICE
    val status: String // DIAGNOSED, VERIFIED_FIXED, BLOCKED_OWNER_APPROVAL, REJECTED_UNSAFE
)

/**
 * Standardized status card for each of the 17 mandatory Supreme AI QA Control Center panels.
 * Every result carries its exact test environment, ISO timestamp, logs, and concrete evidence.
 */
data class Phase57DashboardDomainCard(
    val id: String,
    val title: String,
    val category: String,
    val status: Phase57HonestStatus,
    val summary: String,
    val testEnvironment: String,
    val timestampIso: String,
    val evidence: String,
    val logLines: List<String>
)

/**
 * Latest APK build artifact metadata (debug + release signing readiness).
 */
data class Phase57ApkArtifactSummary(
    val applicationId: String,
    val versionName: String,
    val versionCode: Int,
    val debugApkStatus: Phase57HonestStatus,
    val releaseApkStatus: Phase57HonestStatus,
    val releaseSigningNote: String,
    val ciWorkflowFile: String,
    val artifactName: String
)

/**
 * Master Phase 57 Supreme Autonomous QA Control Center Snapshot.
 */
data class Phase57SupremeQaSnapshot(
    val runId: String,
    val generatedAtIso: String,
    val runtimeEnvironment: String,
    val physicalDeviceActuallyTested: Boolean,
    val actualCostInr: Double,
    val budgetCapInr: Double,
    val apkArtifact: Phase57ApkArtifactSummary,
    val deviceLabProfiles: List<Phase57DeviceLabProfile>,
    val qaMediaPipeline: Phase57QaMediaPipelineReport,
    val tier2GpuAudit: Phase57Tier2GpuTestResult,
    val domainCards: List<Phase57DashboardDomainCard>,
    val bugDiagnoses: List<Phase57BugDiagnosisRecord>,
    val failedItems: List<String>,
    val pendingOrBlockedItems: List<String>,
    val verifiedFixedBugs: List<String>,
    val latestReportSummaryText: String
) {
    val passCount: Int get() = domainCards.count { it.status == Phase57HonestStatus.PASS }
    val liveVerifiedCount: Int get() = domainCards.count { it.status == Phase57HonestStatus.LIVE_VERIFIED }
    val failCount: Int get() = domainCards.count { it.status == Phase57HonestStatus.FAIL }
    val pendingCount: Int get() = domainCards.count { it.status == Phase57HonestStatus.PENDING }
    val blockedCount: Int get() = domainCards.count { it.status == Phase57HonestStatus.BLOCKED }
    val ownerSetupCount: Int get() = domainCards.count { it.status == Phase57HonestStatus.OWNER_SETUP_REQUIRED }
    val simulatedCount: Int get() = domainCards.count { it.status == Phase57HonestStatus.SIMULATED }
}
