package com.example.tier3.production

/**
 * PART 6 — Per-stage verification ledger entry across all 20 production pipeline stages.
 */
data class Tier321StageAcceptanceRow(
    val stageId: String,
    val stepNumber: Int,
    val stageTitle: String,
    val taskId: String,
    val inputReferences: List<String>,
    val outputReferences: List<String>,
    val actualExecutionStatus: String,
    val providerUsed: String,
    val retryCount: Int,
    val validationResult: String
)

/**
 * TIER 3.2.1 — FIRST REAL CINEMATIC FILM END-TO-END ACCEPTANCE REPORT.
 *
 * Enforces strict honesty & Final Acceptance Rule:
 * [genuineCinematicAcceptancePassed] is TRUE only when real GPU image inference, real generated
 * cinematic video (no slideshow/fake video), real H.264/AAC MP4 container validation, real
 * ExoPlayer playback, and real Scoped Gallery export ALL succeed at ₹0.00.
 */
data class Tier321FirstFilmAcceptanceReport(
    val acceptanceId: String,
    val projectId: String,
    val projectTitle: String,
    val generatedAtIso: String,
    val runtimeEnvironment: String,
    val deviceModel: String,
    val androidApiLevel: Int,
    val isRealAndroidDeviceOrEmulator: Boolean,
    val gpuDeploymentStatus: FactoryTruthStatus,
    val gpuDeploymentDetail: String,
    val imageInferenceStatus: FactoryTruthStatus,
    val imageOutputPath: String?,
    val imageSha256: String?,
    val imageSizeBytes: Long,
    val imageDetail: String,
    val videoGenerationStatus: FactoryTruthStatus,
    val videoOutputPath: String?,
    val videoSha256: String?,
    val videoSizeBytes: Long,
    val videoTargetDurationSeconds: Int,
    val videoDetail: String,
    val mp4RenderStatus: FactoryTruthStatus,
    val mp4FilePath: String?,
    val mp4SizeBytes: Long,
    val mp4Sha256: String?,
    val h264Validated: Boolean,
    val aacValidated: Boolean,
    val mp4ContainerValid: Boolean,
    val avSyncVerified: Boolean,
    val exoPlayerPlaybackVerified: Boolean,
    val exoPlayerEvidence: String,
    val galleryExportVerified: Boolean,
    val galleryContentUri: String?,
    val galleryEvidence: String,
    val characterContinuityScorePercent: Double,
    val characterVisualRefVerified: Boolean,
    val characterContinuitySummary: String,
    val stageLedger: List<Tier321StageAcceptanceRow>,
    val actualCostInr: Double,
    val budgetCapInr: Double,
    val verifiedCompletionPercent: Double,
    val genuineCinematicAcceptancePassed: Boolean,
    val evidenceJsonPath: String?,
    val summaryEnglish: String,
    val summaryHindi: String
)
