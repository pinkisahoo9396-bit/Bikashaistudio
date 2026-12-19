package com.example.tier2

/**
 * Mandatory 8 lifecycle statuses for Tier 2 Cloud AI Worker jobs.
 */
enum class Tier2JobStatus(val label: String) {
    PENDING("PENDING"),
    QUEUED("QUEUED"),
    RUNNING("RUNNING"),
    COMPLETED("COMPLETED"),
    FAILED("FAILED"),
    PAUSED("PAUSED"),
    RETRYING("RETRYING"),
    GPU_UNAVAILABLE("GPU_UNAVAILABLE");

    companion object {
        fun fromWire(value: String?): Tier2JobStatus =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: PENDING
    }
}

/**
 * Exact 8 truthful status labels required in the Tier 2 Control Center inside Supreme AI CEO.
 */
enum class Tier2TruthLabel(val label: String) {
    IMPLEMENTED("IMPLEMENTED"),
    CONFIGURED("CONFIGURED"),
    TESTED("TESTED"),
    LIVE_VERIFIED("LIVE VERIFIED"),
    SIMULATED("SIMULATED"),
    PENDING("PENDING"),
    BLOCKED("BLOCKED"),
    OWNER_SETUP_REQUIRED("OWNER_SETUP_REQUIRED");

    companion object {
        fun fromWire(value: String?): Tier2TruthLabel {
            val normalized = value?.trim().orEmpty()
            return entries.firstOrNull {
                it.label.equals(normalized, ignoreCase = true) || it.name.equals(normalized, ignoreCase = true)
            } ?: OWNER_SETUP_REQUIRED
        }
    }
}

/**
 * Exact 8 Tier 2.1 deployment & live verification lifecycle labels.
 */
enum class Tier2DeploymentStage(val label: String) {
    CODE_IMPLEMENTED("CODE IMPLEMENTED"),
    DEPLOYMENT_READY("DEPLOYMENT READY"),
    DEPLOYED("DEPLOYED"),
    CONFIGURED("CONFIGURED"),
    TESTED("TESTED"),
    LIVE_VERIFIED("LIVE VERIFIED"),
    BLOCKED("BLOCKED"),
    OWNER_SETUP_REQUIRED("OWNER_SETUP_REQUIRED")
}

enum class Tier2TaskType(val wireValue: String, val displayLabel: String) {
    IMAGE("IMAGE", "AI Image (FLUX.1-schnell)"),
    VIDEO("VIDEO", "AI Video (LTX-Video / Wan 2.1)"),
    VOICE("VOICE", "AI Voice (Kokoro TTS)"),
    LIP_SYNC("LIP_SYNC", "AI Lip-Sync (MuseTalk)");

    companion object {
        fun fromWire(value: String?): Tier2TaskType =
            entries.firstOrNull { it.wireValue.equals(value?.trim(), ignoreCase = true) } ?: IMAGE
    }
}

/**
 * Full 11-stage Hybrid Tier 1 + Tier 2 One-Click Cinema Pipeline.
 */
enum class Tier2MovieStage(val order: Int, val label: String) {
    STORY(1, "STORY"),
    SCREENPLAY(2, "SCREENPLAY"),
    CHARACTER_DESIGN(3, "CHARACTER DESIGN"),
    AI_IMAGE(4, "AI IMAGE"),
    AI_VIDEO(5, "AI VIDEO"),
    DIALOGUE(6, "DIALOGUE"),
    VOICE(7, "VOICE"),
    LIP_SYNC(8, "LIP-SYNC"),
    MUSIC_AND_SOUND(9, "MUSIC & SOUND"),
    EDITING(10, "EDITING"),
    FINAL_MOVIE_EXPORT(11, "FINAL MOVIE EXPORT")
}

data class Tier2WorkerConfig(
    val workerBaseUrl: String = "",
    val hasBearerTokenConfigured: Boolean = false,
    val preferredProviderId: String = "hf_spaces_zerogpu",
    val budgetCapInr: Double = 0.0,
    val paidGpuApprovedByOwner: Boolean = false
) {
    val isEndpointConfigured: Boolean get() = workerBaseUrl.isNotBlank()
}

data class Tier2CloudGpuProviderProfile(
    val providerId: String,
    val providerName: String,
    val freeTierEligible: Boolean,
    val freeQuotaSummary: String,
    val runtimeLimits: String,
    val gpuHardwareTier: String,
    val gpuCurrentlyAvailable: Boolean,
    val compatibleModels: List<String>,
    val storageLimits: String,
    val authRequirements: String,
    val licenseAndTosNotes: String,
    val truthStatus: Tier2TruthLabel,
    val estimatedCostInr: Double = 0.0,
    val blockerReason: String? = null,
    val persistentHttpsEndpoint: Boolean = false,
    val deploymentMethod: String = ""
)

data class Tier2ModelStatusCard(
    val adapterId: String,
    val taskType: Tier2TaskType,
    val modelName: String,
    val licenseName: String,
    val minVramMb: Int,
    val truthStatus: Tier2TruthLabel,
    val runtimeReady: Boolean,
    val detailMessage: String,
    val supportedLanguages: List<String> = emptyList(),
    val fallbackNote: String? = null
)

data class Tier2CloudJobRecord(
    val jobId: String,
    val projectId: String,
    val userId: String,
    val taskType: Tier2TaskType,
    val modelId: String,
    val promptSummary: String,
    val status: Tier2JobStatus = Tier2JobStatus.PENDING,
    val providerId: String = "hf_spaces_zerogpu",
    val attempts: Int = 0,
    val maxAttempts: Int = 3,
    val localOutputPath: String? = null,
    val outputMimeType: String? = null,
    val outputSizeBytes: Long = 0L,
    val outputSha256: String? = null,
    val validationSummary: String? = null,
    val fallbackRecommendation: String? = null,
    val errorMessage: String? = null,
    val estimatedCostInr: Double = 0.0,
    val actualCostInr: Double = 0.0,
    val firestoreSynced: Boolean = false,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

data class Tier2WorkerHealthSnapshot(
    val reachable: Boolean,
    val authenticated: Boolean,
    val workerStatusLabel: Tier2TruthLabel,
    val gpuAvailable: Boolean,
    val gpuName: String,
    val vramFreeMb: Int,
    val vramTotalMb: Int,
    val freeQuotaSummary: String,
    val storageUsedMb: Double,
    val storageLimitMb: Int,
    val actualSpentInr: Double,
    val budgetCapInr: Double,
    val detailMessage: String,
    val checkedAtEpochMs: Long = System.currentTimeMillis()
)

data class Tier2ZeroCostGateDecision(
    val allowed: Boolean,
    val routedTier: String, // "TIER_2_CLOUD_GPU" or "TIER_1_LOCAL_FALLBACK" or "QUEUED_GPU_UNAVAILABLE" or "BLOCKED"
    val resultingJobStatus: Tier2JobStatus,
    val reason: String,
    val recommendedFallback: String? = null
)

data class Tier2HybridStageDecision(
    val stage: Tier2MovieStage,
    val selectedTier: String,
    val providerSummary: String,
    val truthStatus: Tier2TruthLabel,
    val fallbackStrategy: String
)

data class Tier2FirebaseQueueStatus(
    val firebaseInitialized: Boolean,
    val googleSignInActive: Boolean,
    val databaseIdSummary: String,
    val syncedJobsCount: Int,
    val localPendingSyncCount: Int,
    val statusLabel: Tier2DeploymentStage,
    val detailMessage: String
)

data class Tier2RealOutputVerificationRecord(
    val verifiedImageCount: Int = 0,
    val verifiedVideoCount: Int = 0,
    val verifiedVoiceCount: Int = 0,
    val verifiedLipSyncCount: Int = 0,
    val lastVerifiedSummary: String = "No live GPU media output verified yet (zero fake outputs created).",
    val lastVerifiedSha256: String? = null,
    val overallStage: Tier2DeploymentStage = Tier2DeploymentStage.OWNER_SETUP_REQUIRED
) {
    val hasAnyLiveVerifiedOutput: Boolean
        get() = (verifiedImageCount + verifiedVideoCount + verifiedVoiceCount + verifiedLipSyncCount) > 0
}

data class Tier2ControlCenterSnapshot(
    val workerConfig: Tier2WorkerConfig,
    val health: Tier2WorkerHealthSnapshot,
    val imageModelStatus: Tier2ModelStatusCard,
    val videoModelStatus: Tier2ModelStatusCard,
    val voiceModelStatus: Tier2ModelStatusCard,
    val lipSyncModelStatus: Tier2ModelStatusCard,
    val cloudGpuProviders: List<Tier2CloudGpuProviderProfile>,
    val hybridPipelineStages: List<Tier2HybridStageDecision>,
    val jobs: List<Tier2CloudJobRecord>,
    val queueLength: Int,
    val runningJobs: Int,
    val completedJobs: Int,
    val failedJobs: Int,
    val gpuUnavailableJobs: Int,
    val storageUsedMb: Double,
    val storageLimitMb: Int,
    val actualCostInr: Double,
    val budgetCapInr: Double,
    val deploymentStage: Tier2DeploymentStage = Tier2DeploymentStage.DEPLOYMENT_READY,
    val firebaseQueueStatus: Tier2FirebaseQueueStatus = Tier2FirebaseQueueStatus(
        firebaseInitialized = false,
        googleSignInActive = false,
        databaseIdSummary = "ai-studio-android-bikashai-6062c703-d56a-4c1c-854d-b3915fea174a",
        syncedJobsCount = 0,
        localPendingSyncCount = 0,
        statusLabel = Tier2DeploymentStage.OWNER_SETUP_REQUIRED,
        detailMessage = "Sign in with Google to sync Tier 2 jobs to owner-scoped Firestore queue."
    ),
    val realOutputVerification: Tier2RealOutputVerificationRecord = Tier2RealOutputVerificationRecord()
)
