package com.example.ecosystem

import com.example.data.local.CreditLedgerEntity
import com.example.data.local.SecurityAuditLogEntity
import com.example.diagnostic.EngineAuditStatus
import com.example.ui.AppScreen

/**
 * Module 2 honest 6-tier status classification across all 20 cinematic engines.
 */
enum class EcosystemAuditStatus(val label: String) {
    IMPLEMENTED("IMPLEMENTED"),
    PARTIALLY_IMPLEMENTED("PARTIALLY IMPLEMENTED"),
    UI_ONLY("UI ONLY"),
    API_NOT_CONFIGURED("API NOT CONFIGURED"),
    NOT_IMPLEMENTED("NOT IMPLEMENTED"),
    FAILED_TEST("FAILED TEST");

    fun toDiagnosticStatus(): EngineAuditStatus = when (this) {
        IMPLEMENTED -> EngineAuditStatus.COMPLETE
        PARTIALLY_IMPLEMENTED -> EngineAuditStatus.PARTIALLY_IMPLEMENTED
        UI_ONLY -> EngineAuditStatus.UI_ONLY
        API_NOT_CONFIGURED -> EngineAuditStatus.API_NOT_CONFIGURED
        NOT_IMPLEMENTED -> EngineAuditStatus.NOT_IMPLEMENTED
        FAILED_TEST -> EngineAuditStatus.FAILED_TEST
    }
}

/**
 * Module 1: Real-time Master Control Center metrics (100% computed from live Room/FS/Provider telemetry).
 */
data class MasterControlSnapshot(
    val totalProjects: Int = 0,
    val activeProductions: Int = 0,
    val completedProductions: Int = 0,
    val failedProductionJobs: Int = 0,
    val pendingTasks: Int = 0,
    val totalScenes: Int = 0,
    val generatedImages: Int = 0,
    val generatedVideos: Int = 0,
    val audioAssets: Int = 0,
    val renderingJobs: Int = 0,
    val configuredProviders: Int = 0,
    val totalProviders: Int = 0,
    val apiHealthSummary: String = "Checking...",
    val storageUsedBytes: Long = 0L,
    val storageFreeBytes: Long = 0L,
    val availableCredits: Int = 0,
    val usedCredits: Int = 0,
    val reservedCredits: Int = 0,
    val unreadNotifications: Int = 0,
    val scopedUserId: String = "user_default_creator",
    val timestamp: Long = System.currentTimeMillis()
) {
    val storageUsedMb: Double get() = storageUsedBytes / (1024.0 * 1024.0)
    val storageFreeMb: Double get() = storageFreeBytes / (1024.0 * 1024.0)
}

/**
 * Module 2: Unified 20-Engine Registry record.
 */
data class UnifiedEngineEntry(
    val engineNumber: Int,
    val name: String,
    val category: String,
    val status: EcosystemAuditStatus,
    val configurationStatus: String,
    val providerDependency: String,
    val lastExecutionStatus: String,
    val lastTaskExecuted: String?,
    val errorDetails: String?,
    val uiStatus: String,
    val backendStatus: String,
    val dataStorageStatus: String,
    val implementedFeatures: List<String>,
    val missingFeatures: List<String>,
    val targetScreen: AppScreen
)

/**
 * Module 3: Global AI Provider audit & runtime readiness snapshot.
 */
data class UnifiedProviderAudit(
    val providerId: String,
    val name: String,
    val mediaCategory: String,
    val verifiedStatus: String,
    val isReadyToExecute: Boolean,
    val configuredViaBackendProxy: Boolean,
    val maskedCredentialLabel: String,
    val capabilitiesSummary: String,
    val selectedModel: String,
    val requestCount: Int,
    val errorCount: Int,
    val estimatedCostLabel: String,
    val statusDetail: String,
    val lastError: String? = null,
    val lastCheckedAt: Long = System.currentTimeMillis()
)

/**
 * Module 4: 11 Production Job Categories tracked uniformly.
 */
enum class ProductionJobCategory(val label: String) {
    STORY("Story"),
    SCREENPLAY("Screenplay"),
    CHARACTER("Character"),
    IMAGE("Image"),
    VIDEO("Video"),
    VOICE("Voice"),
    MUSIC("Music"),
    SOUND("Sound"),
    VFX("VFX"),
    EDITING("Editing"),
    RENDERING("Rendering")
}

data class UnifiedProductionJob(
    val jobId: String,
    val sourceTable: String, // GENERATION_JOB | PRODUCTION_TASK | RENDER_PIPELINE
    val category: ProductionJobCategory,
    val projectId: String,
    val title: String,
    val providerId: String,
    val status: String,
    val progressPercent: Int,
    val canPause: Boolean,
    val canResume: Boolean,
    val canRetry: Boolean,
    val canCancel: Boolean,
    val payloadHash: String,
    val errorMessage: String? = null,
    val outputUri: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Module 5: Master Asset Library 13 Required Categories.
 */
enum class MasterAssetCategory(val label: String) {
    CHARACTER_REFERENCE("Character Reference"),
    CHARACTER_PORTRAIT("Character Portrait"),
    LOCATION_CONCEPT("Location Concept"),
    BACKGROUND_IMAGE("Background Image"),
    STORYBOARD_FRAME("Storyboard Frame"),
    GENERATED_IMAGE("Generated Image"),
    GENERATED_VIDEO("Generated Video Clip"),
    DIALOGUE_AUDIO("Dialogue Audio"),
    VOICE_PROFILE("Voice Profile"),
    MUSIC_TRACK("Music Track"),
    SOUND_EFFECT("Sound Effect"),
    VFX_ASSET("VFX Asset"),
    FINAL_MOVIE_EXPORT("Final Movie Export")
}

data class MasterAssetItem(
    val assetId: String,
    val projectId: String,
    val category: MasterAssetCategory,
    val title: String,
    val uri: String,
    val thumbnailUri: String? = null,
    val providerName: String,
    val resolution: String,
    val isApproved: Boolean,
    val fileSizeBytes: Long,
    val versionNumber: Int = 1,
    val versionSummary: String = "v1",
    val sourceTable: String = "generated_assets",
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Module 6: Strict Per-Project Isolation Summary.
 */
data class ProjectIsolationSummary(
    val projectId: String,
    val title: String,
    val genre: String,
    val language: String,
    val durationMinutes: Int,
    val hasStory: Boolean,
    val scenesCount: Int,
    val charactersCount: Int,
    val storyboardShotsCount: Int,
    val assetsCount: Int,
    val jobsCount: Int,
    val timelineClipsCount: Int,
    val exportCount: Int,
    val completionPercent: Int,
    val status: String,
    val lastUpdatedTimestamp: Long
)

/**
 * Module 8: Transparent User Credit & Usage Summary.
 */
data class CreditUsageSummary(
    val userId: String,
    val availableCredits: Int,
    val spendableCredits: Int,
    val usedCredits: Int,
    val reservedCredits: Int,
    val refundedCredits: Int,
    val tierTitle: String,
    val billingBackendConfigured: Boolean,
    val billingDisclosure: String,
    val perProjectSpend: Map<String, Int>,
    val recentEntries: List<CreditLedgerEntity>
)

/**
 * Module 9: RBAC-protected Admin Console Telemetry (zero hardcoded numbers).
 */
data class AdminTelemetrySummary(
    val isAuthorizedAdmin: Boolean,
    val activeUserId: String,
    val activeUserEmail: String?,
    val localProjectsCount: Int,
    val syncedProjectsCount: Int,
    val runningJobsCount: Int,
    val failedJobsCount: Int,
    val completedJobsCount: Int,
    val calculatedFailureRatePercent: Double,
    val storageUsedBytes: Long,
    val storageFreeBytes: Long,
    val providersReadyCount: Int,
    val totalProvidersCount: Int,
    val recentAuditErrors: List<SecurityAuditLogEntity>,
    val multiTenantBackendDisclosure: String
)

/**
 * Module 12: 20-Step Connected Movie Production Workflow State.
 */
enum class PipelineStageReadiness(val label: String) {
    COMPLETED("COMPLETED"),
    READY("READY"),
    MISSING_DEPENDENCIES("MISSING DEPENDENCIES"),
    BLOCKED("BLOCKED")
}

data class MasterPipelineStage(
    val stepNumber: Int,
    val title: String,
    val engineNumber: Int,
    val readiness: PipelineStageReadiness,
    val detail: String,
    val missingDependencies: List<String> = emptyList(),
    val blockedReasons: List<String> = emptyList(),
    val targetScreen: AppScreen
)

/**
 * Module 14: Live System Health & Diagnostics Check Results.
 */
data class HealthCheckItem(
    val subsystem: String,
    val status: String, // HEALTHY | DEGRADED | UNCONFIGURED | FAILED
    val isHealthy: Boolean,
    val detail: String,
    val checkedAt: Long = System.currentTimeMillis()
)

data class SystemHealthDiagnosticsReport(
    val checks: List<HealthCheckItem>,
    val activeErrors: List<String>,
    val lastTestAuditSummary: String,
    val allCriticalHealthy: Boolean,
    val checkedAt: Long = System.currentTimeMillis()
)
