package com.example.tier3.setup

import com.example.qa57.Phase57HonestStatus
import com.example.tier2.Tier2TaskType

/**
 * TIER 3.1.1 — AUTONOMOUS OWNER SETUP ASSISTANT, FREE GPU ACTIVATION & ANDROID CLOUD LAB MODELS.
 * Enforces strict ₹0.00 budget cap, zero secret-in-chat policy, and honest distinction between
 * JVM unit tests, KVM Android Emulators, Physical Android Devices, and Live GPU inference.
 */
enum class OwnerSetupTrackId(val code: String, val titleEnglish: String, val titleHindi: String) {
    FREE_CLOUD_GPU(
        "FREE_CLOUD_GPU",
        "Free Cloud GPU Worker (FLUX / LTX / Wan 2.1 / Kokoro / MuseTalk)",
        "फ्री क्लाउड GPU वर्कर सेटअप (₹0.00)"
    ),
    GITHUB_KVM_EMULATOR_LAB(
        "GITHUB_KVM_EMULATOR_LAB",
        "GitHub Actions KVM Android Emulator Lab (8 Profiles + 30s MP4)",
        "गिटहब क्लाउड एंड्रॉइड एमुलेटर लैब (₹0.00)"
    ),
    FIREBASE_TEST_LAB_PHYSICAL(
        "FIREBASE_TEST_LAB_PHYSICAL",
        "Firebase Test Lab Physical Device (Spark Free 5 Runs/Day)",
        "फायरबेस टेस्ट लैब रियल एंड्रॉइड फ़ोन टेस्टिंग (₹0.00)"
    ),
    LIVE_FIREBASE_GOOGLE_SIGNIN(
        "LIVE_FIREBASE_GOOGLE_SIGNIN",
        "Live Google Sign-In & Real-Time Firestore Sync",
        "लाइव गूगल साइन-इन और फायरस्टोर सिंक"
    ),
    MEDIACODEC_EXOPLAYER_GALLERY(
        "MEDIACODEC_EXOPLAYER_GALLERY",
        "Real MediaCodec H.264/AAC MP4, ExoPlayer & Scoped Gallery",
        "असली MP4 रेंडरिंग, ExoPlayer और गैलरी सेव सत्यापन"
    )
}

enum class FreeGpuEligibilityTier(val label: String) {
    ZERO_CARD_PERMANENT_HTTPS("NO_CARD_FREE_HTTPS"),
    ZERO_CLOUD_BILLING_SELF_HOSTED("ZERO_BILLING_SELF_HOSTED"),
    NO_CARD_TEMPORARY_NOTEBOOK("NO_CARD_BATCH_NOTEBOOK_ONLY"),
    CONDITIONAL_REQUIRES_CARD_ON_FILE("CONDITIONAL_CARD_REQUIRED")
}

data class FreeGpuServiceOption(
    val id: String,
    val name: String,
    val eligibilityTier: FreeGpuEligibilityTier,
    val requiresCreditCard: Boolean,
    val permanentHttpsSupported: Boolean,
    val freeQuotaSummary: String,
    val hardwareSpec: String,
    val limitationsSummary: String,
    val preparedDeploymentFile: String,
    val hindiSteps: List<String>,
    val recommendedForZeroRupee: Boolean
)

data class ModelAvailabilityItem(
    val modelId: String,
    val displayName: String,
    val taskType: Tier2TaskType,
    val minVramMb: Int,
    val licenseName: String,
    val consentRequired: Boolean,
    val runtimeReady: Boolean,
    val realInferenceVerified: Boolean,
    val honestStatus: Phase57HonestStatus,
    val detailEnglish: String,
    val detailHindi: String
)

data class AndroidCloudLabTrackStatus(
    val trackId: String,
    val environmentType: String, // EMULATOR_KVM or PHYSICAL_DEVICE_FTL
    val title: String,
    val workflowFile: String,
    val coversApkInstall: Boolean,
    val coversGoogleSignIn: Boolean,
    val coversFirestoreSync: Boolean,
    val coversMediaCodecMp4: Boolean,
    val coversExoPlayerPlayback: Boolean,
    val coversGalleryExport: Boolean,
    val secretRequired: String,
    val currentStatus: Phase57HonestStatus,
    val hindiActionStep: String
)

data class SetupChecklistItem(
    val id: String,
    val track: OwnerSetupTrackId,
    val labelEnglish: String,
    val labelHindi: String,
    val configured: Boolean,
    val liveVerified: Boolean,
    val status: Phase57HonestStatus,
    val evidence: String
)

data class AutomatedBlockerResolutionItem(
    val blockerId: String,
    val title: String,
    val technicalCause: String,
    val preparedFiles: List<String>,
    val safeAutoStepsCompleted: List<String>,
    val exactOwnerActionEnglish: String,
    val exactOwnerActionHindi: String,
    val autoVerificationRule: String,
    val currentStatus: Phase57HonestStatus
)

data class LiveGpuInferenceVerificationResult(
    val verified: Boolean,
    val modelId: String,
    val taskType: Tier2TaskType,
    val honestStatus: Phase57HonestStatus,
    val outputMimeType: String?,
    val outputSizeBytes: Long,
    val outputSha256: String?,
    val actualCostInr: Double,
    val messageEnglish: String,
    val messageHindi: String
)

data class OwnerSetupAssistantSnapshot(
    val generatedAtIso: String,
    val runtimeEnvironment: String,
    val isAndroidEmulator: Boolean,
    val isPhysicalAndroidDevice: Boolean,
    val budgetCapInr: Double,
    val actualCostInr: Double,
    val paidBillingBlocked: Boolean,
    val neverAskSecretsInChatEnforced: Boolean,
    val workerEndpointConfigured: Boolean,
    val bearerTokenStoredInVault: Boolean,
    val workerHealthReachable: Boolean,
    val workerGpuDetected: Boolean,
    val workerGpuName: String,
    val workerVramFreeMb: Int,
    val liveGpuInferenceVerified: Boolean,
    val emulatorVerificationPassed: Boolean,
    val physicalDeviceVerificationPassed: Boolean,
    val freeGpuOptions: List<FreeGpuServiceOption>,
    val modelAvailability: List<ModelAvailabilityItem>,
    val androidCloudLabTracks: List<AndroidCloudLabTrackStatus>,
    val setupChecklist: List<SetupChecklistItem>,
    val automatedBlockers: List<AutomatedBlockerResolutionItem>,
    val preparedDeploymentFiles: List<String>,
    val simpleHindiStepByStepGuide: List<String>,
    val summaryEnglish: String,
    val summaryHindi: String
) {
    val configuredChecklistCount: Int get() = setupChecklist.count { it.configured }
    val liveVerifiedChecklistCount: Int get() = setupChecklist.count { it.liveVerified }
    val activeOwnerActionsCount: Int
        get() = automatedBlockers.count {
            it.currentStatus != Phase57HonestStatus.PASS && it.currentStatus != Phase57HonestStatus.LIVE_VERIFIED
        }
}
