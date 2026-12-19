package com.example.orchestrator25

import android.content.Context
import com.example.ai.Phase22GeminiGateway
import com.example.audio24.AudioProviderStatus
import com.example.audio24.AuthorizedLipSyncWorkerAdapter
import com.example.audio24.AuthorizedMusicProxyAdapter
import com.example.audio24.ElevenLabsVoiceProxyAdapter
import com.example.audio24.Phase24AudioProviderManager
import com.example.audio24.SecureAudioBackendGateway
import com.example.video23.GoogleVeoVideoAdapter
import com.example.video23.LumaVideoAdapter
import com.example.video23.RunwayVideoAdapter
import com.example.video23.SecureBackendConfiguration
import com.example.video23.SecureVideoBackendGateway
import com.example.video23.SeedanceVideoAdapter
import com.example.audio24.Tier2KokoroTtsAdapter
import com.example.audio24.Tier2MuseTalkLipSyncAdapter
import com.example.tier2.Tier2HybridOrchestrationCoordinator
import com.example.video23.Tier2OpenSourceVideoAdapter
import com.example.video23.VideoProviderManager
import com.example.video23.VideoProviderStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/**
 * Phase 25 Real AI Provider Router & Security Boundary.
 *
 * Strictly enforces:
 * 1. Gemini text intelligence via Firebase AI Logic (`Firebase.ai`) is completely separated from
 *    image, video, voice, music, lip-sync, and VFX providers.
 * 2. Zero invented API keys, zero invented endpoints, zero secrets in APK or logs.
 * 3. Never claims Google AI Pro includes third-party API access.
 * 4. Reports [OrchestratorStepStatus.API_NOT_CONFIGURED] whenever trusted HTTPS backend proxy
 *    or credentials are missing.
 * 5. Never invents pricing when verified provider pricing is unavailable.
 * 6. Validates uploaded reference asset URIs safely without bypassing authentication or App Check.
 */
class Phase25ProviderRouter(
    private val context: Context,
    private val geminiGateway: Phase22GeminiGateway,
    private val videoProviderManager: VideoProviderManager,
    private val videoBackendGateway: SecureVideoBackendGateway,
    private val audioProviderManager: Phase24AudioProviderManager,
    private val audioBackendGateway: SecureAudioBackendGateway
) {

    fun updateTrustedBackendConfig(config: SecureBackendConfiguration): String? {
        if (config.backendBaseUrl.isNotBlank()) {
            val validationError = videoBackendGateway.validateBackendUrl(config.backendBaseUrl)
            if (validationError != null) return validationError
        }
        // Never allow disabling Firebase Auth or App Check on a configured remote backend
        val enforced = config.copy(
            requireFirebaseAuth = true,
            requireAppCheck = true
        )
        videoBackendGateway.updateConfig(enforced)
        audioBackendGateway.updateConfig(enforced)
        return null
    }

    fun configureTrustedBackendUrl(rawUrl: String): Result<String> {
        val clean = rawUrl.trim()
        val error = updateTrustedBackendConfig(
            currentBackendConfig().copy(backendBaseUrl = clean)
        )
        return if (error != null) {
            Result.failure(IllegalArgumentException(error))
        } else {
            Result.success(clean)
        }
    }

    fun getConfiguredTrustedBackendUrl(): String = currentBackendConfig().backendBaseUrl

    fun currentBackendConfig(): SecureBackendConfiguration = videoBackendGateway.currentConfig()

    fun isTrustedBackendConfigured(): Boolean =
        videoBackendGateway.isBackendConfigured() && audioBackendGateway.isBackendConfigured()

    /**
     * Validates an uploaded or picked reference image URI (Photo Picker `content://` or app-private file).
     * Rejects cleartext HTTP, javascript:, path traversal, and non-existent local files.
     */
    fun validateReferenceAssetUri(rawUri: String?): String? {
        val clean = rawUri?.trim().orEmpty()
        if (clean.isEmpty()) return null
        if (clean.contains("..")) return "Reference URI rejected: path traversal is not allowed."
        return when {
            clean.startsWith("content://", ignoreCase = true) -> null
            clean.startsWith("https://", ignoreCase = true) -> {
                videoBackendGateway.validateBackendUrl(clean)
            }
            clean.startsWith("file://", ignoreCase = true) -> {
                val path = clean.removePrefix("file://")
                val file = File(path).canonicalFile
                val appRoot = context.filesDir.canonicalFile.path
                val cacheRoot = context.cacheDir.canonicalFile.path
                if (!file.path.startsWith(appRoot) && !file.path.startsWith(cacheRoot)) {
                    "Local file reference must stay inside app-private storage or use Android Photo Picker."
                } else if (!file.exists()) {
                    "Referenced local file does not exist on disk."
                } else {
                    null
                }
            }
            else -> "Unsupported reference URI scheme. Use Android Photo Picker (content://) or HTTPS."
        }
    }

    /**
     * Evaluates honest real-time status for all potential Phase 25 providers without fabricating readiness.
     */
    suspend fun evaluateAllProviders(): List<Phase25ProviderRouteReport> = withContext(Dispatchers.IO) {
        val reports = mutableListOf<Phase25ProviderRouteReport>()

        // 1. Google Gemini / Firebase AI Logic (TEXT INTELLIGENCE ONLY — separated from image/video/audio/lip-sync)
        val firebaseReady = geminiGateway.isFirebaseConfigured()
        reports += Phase25ProviderRouteReport(
            providerId = "firebase-ai-gemini-text",
            displayName = "Google Gemini (Firebase AI Logic — Text Only)",
            capabilityDomain = ProductionCapabilityDomain.GEMINI_TEXT,
            status = if (firebaseReady) OrchestratorStepStatus.READY else OrchestratorStepStatus.API_NOT_CONFIGURED,
            requiresTrustedBackend = false,
            requiresPaidApproval = false,
            isVerifiedPricingAvailable = false,
            verifiedEstimatedCostUsd = null,
            pricingDisclosure = "Uses Firebase AI Logic with App Check attestation (no third-party API key). Text intelligence only; does NOT include third-party video/voice/lip-sync APIs or Google AI Pro third-party access.",
            detailMessage = if (firebaseReady) {
                "Firebase AI Logic configured for Story, Screenplay, Dialogue, World Building & AI Director text intelligence."
            } else {
                "API NOT CONFIGURED: FirebaseApp / Firebase AI Logic is not initialized in this runtime."
            }
        )

        // 2. Image Generation (requires trusted backend image provider credentials)
        val backendReady = isTrustedBackendConfigured()
        reports += Phase25ProviderRouteReport(
            providerId = "trusted-backend-image-provider",
            displayName = "Authorized AI Image Provider (Backend Proxy)",
            capabilityDomain = ProductionCapabilityDomain.IMAGE_GENERATION,
            status = if (backendReady) OrchestratorStepStatus.WAITING_FOR_APPROVAL else OrchestratorStepStatus.API_NOT_CONFIGURED,
            requiresTrustedBackend = true,
            requiresPaidApproval = true,
            isVerifiedPricingAvailable = false,
            verifiedEstimatedCostUsd = null,
            pricingDisclosure = "Verified pricing unavailable until your trusted backend image provider returns live billing rates.",
            detailMessage = if (backendReady) {
                "Trusted HTTPS backend configured. Requires explicit user cost approval before generating paid keyframes."
            } else {
                "API NOT CONFIGURED: No trusted HTTPS image generation backend or provider credentials configured."
            }
        )

        // 3. Video Providers: Google Veo, Seedance, Runway, Luma (reuse Phase 23 VideoProviderManager)
        val videoAdapters = listOf(
            GoogleVeoVideoAdapter.PROVIDER_ID,
            SeedanceVideoAdapter.PROVIDER_ID,
            RunwayVideoAdapter.PROVIDER_ID,
            LumaVideoAdapter.PROVIDER_ID
        )
        for (providerId in videoAdapters) {
            val adapter = videoProviderManager.getAdapter(providerId) ?: continue
            val health = videoProviderManager.checkProviderAvailability(providerId)
            val mappedStatus = when (health.status) {
                VideoProviderStatus.READY -> OrchestratorStepStatus.WAITING_FOR_APPROVAL
                VideoProviderStatus.API_NOT_CONFIGURED -> OrchestratorStepStatus.API_NOT_CONFIGURED
                VideoProviderStatus.AUTHENTICATION_REQUIRED -> OrchestratorStepStatus.BLOCKED
                VideoProviderStatus.FAILED,
                VideoProviderStatus.QUOTA_EXCEEDED,
                VideoProviderStatus.TEMPORARILY_UNAVAILABLE -> OrchestratorStepStatus.FAILED
                else -> OrchestratorStepStatus.API_NOT_CONFIGURED
            }
            val defaultModel = adapter.models.firstOrNull()
            val perSec = defaultModel?.reliablePricePerSecondUsd
            val verifiedEst = if (perSec != null && perSec > 0.0) perSec * 5.0 else null
            reports += Phase25ProviderRouteReport(
                providerId = adapter.providerId,
                displayName = adapter.displayName,
                capabilityDomain = ProductionCapabilityDomain.VIDEO_GENERATION,
                status = mappedStatus,
                requiresTrustedBackend = true,
                requiresPaidApproval = true,
                isVerifiedPricingAvailable = verifiedEst != null,
                verifiedEstimatedCostUsd = verifiedEst,
                pricingDisclosure = if (verifiedEst != null && defaultModel != null) {
                    "Verified reference rate: ${defaultModel.displayName} ($${String.format(Locale.US, "%.2f", perSec)}/sec)."
                } else {
                    "Verified pricing unavailable; check official provider billing before approval."
                },
                detailMessage = if (mappedStatus == OrchestratorStepStatus.API_NOT_CONFIGURED) {
                    "API NOT CONFIGURED: ${health.detailMessage} (Google AI Pro does NOT include third-party API access.)"
                } else {
                    health.detailMessage
                }
            )
        }

        // 4. Audio Providers: Voice, Music, Lip-Sync (reuse Phase 24 Phase24AudioProviderManager)
        val audioProviders = listOf(
            Triple(ElevenLabsVoiceProxyAdapter.PROVIDER_ID, ProductionCapabilityDomain.VOICE_SYNTHESIS, "Authorized Voice Synthesis Proxy"),
            Triple(AuthorizedMusicProxyAdapter.PROVIDER_ID, ProductionCapabilityDomain.MUSIC_COMPOSITION, "Authorized Music Composition Proxy"),
            Triple(AuthorizedLipSyncWorkerAdapter.PROVIDER_ID, ProductionCapabilityDomain.LIP_SYNC, "Authorized Lip-Sync Worker Proxy")
        )
        for ((providerId, domain, fallbackName) in audioProviders) {
            val adapter = audioProviderManager.getAdapter(providerId)
            val health = adapter?.checkAvailability(audioBackendGateway)
            val mappedStatus = when (health?.status) {
                AudioProviderStatus.READY -> OrchestratorStepStatus.WAITING_FOR_APPROVAL
                AudioProviderStatus.AUTHENTICATION_REQUIRED -> OrchestratorStepStatus.BLOCKED
                AudioProviderStatus.QUOTA_EXCEEDED,
                AudioProviderStatus.TEMPORARILY_UNAVAILABLE,
                AudioProviderStatus.FAILED -> OrchestratorStepStatus.FAILED
                else -> OrchestratorStepStatus.API_NOT_CONFIGURED
            }
            reports += Phase25ProviderRouteReport(
                providerId = providerId,
                displayName = adapter?.displayName ?: fallbackName,
                capabilityDomain = domain,
                status = mappedStatus,
                requiresTrustedBackend = true,
                requiresPaidApproval = true,
                isVerifiedPricingAvailable = false,
                verifiedEstimatedCostUsd = null,
                pricingDisclosure = "Verified pricing unavailable without live provider quote. Explicit user confirmation is required before paid calls.",
                detailMessage = health?.statusDetail
                    ?: "API NOT CONFIGURED: Trusted HTTPS audio/lip-sync backend proxy is not configured. Planning, editing, and licensed audio import remain available."
            )
        }

        // 5. VFX Cloud Processing
        reports += Phase25ProviderRouteReport(
            providerId = "trusted-backend-vfx-worker",
            displayName = "Authorized VFX / CGI Cloud Worker",
            capabilityDomain = ProductionCapabilityDomain.VFX_PROCESSING,
            status = if (backendReady) OrchestratorStepStatus.WAITING_FOR_APPROVAL else OrchestratorStepStatus.API_NOT_CONFIGURED,
            requiresTrustedBackend = true,
            requiresPaidApproval = true,
            isVerifiedPricingAvailable = false,
            verifiedEstimatedCostUsd = null,
            pricingDisclosure = "Verified pricing unavailable until VFX backend worker returns a live quote.",
            detailMessage = if (backendReady) {
                "Trusted HTTPS backend configured. Requires explicit cost approval before cloud VFX rendering."
            } else {
                "API NOT CONFIGURED: No cloud VFX worker configured. Local VFX planning remains editable."
            }
        )

        // 6. Tier 2 Real Free-First Open-Source Cloud AI Worker (FLUX.1-schnell, LTX-Video, Wan 2.1, Kokoro TTS, MuseTalk)
        val tier2Snap = Tier2HybridOrchestrationCoordinator(context).buildControlCenterSnapshot()
        val tier2Configured = tier2Snap.workerConfig.isEndpointConfigured
        val tier2Status = if (tier2Configured) OrchestratorStepStatus.READY else OrchestratorStepStatus.API_NOT_CONFIGURED
        reports += listOf(
            Phase25ProviderRouteReport(
                providerId = "tier2-flux-1-schnell",
                displayName = "Tier 2 Open-Source Image: FLUX.1-schnell (Apache-2.0)",
                capabilityDomain = ProductionCapabilityDomain.IMAGE_GENERATION,
                status = tier2Status,
                requiresTrustedBackend = true,
                requiresPaidApproval = false,
                isVerifiedPricingAvailable = true,
                verifiedEstimatedCostUsd = 0.0,
                pricingDisclosure = "₹0.00 / $0.00 free-first open-source Cloud GPU worker (falls back to Tier 1 Gemini / Gallery Photo Picker when GPU unavailable).",
                detailMessage = tier2Snap.imageModelStatus.detailMessage
            ),
            Phase25ProviderRouteReport(
                providerId = Tier2OpenSourceVideoAdapter.PROVIDER_ID,
                displayName = "Tier 2 Open-Source Video: LTX-Video & Wan 2.1 1.3B (Apache-2.0)",
                capabilityDomain = ProductionCapabilityDomain.VIDEO_GENERATION,
                status = tier2Status,
                requiresTrustedBackend = true,
                requiresPaidApproval = false,
                isVerifiedPricingAvailable = true,
                verifiedEstimatedCostUsd = 0.0,
                pricingDisclosure = "₹0.00 / $0.00 free-first open-source Cloud GPU worker (falls back to Tier 1 Media3 Ken Burns when GPU unavailable).",
                detailMessage = tier2Snap.videoModelStatus.detailMessage
            ),
            Phase25ProviderRouteReport(
                providerId = Tier2KokoroTtsAdapter.PROVIDER_ID,
                displayName = "Tier 2 Open-Source Voice: Kokoro TTS 82M (Apache-2.0)",
                capabilityDomain = ProductionCapabilityDomain.VOICE_SYNTHESIS,
                status = tier2Status,
                requiresTrustedBackend = true,
                requiresPaidApproval = false,
                isVerifiedPricingAvailable = true,
                verifiedEstimatedCostUsd = 0.0,
                pricingDisclosure = "₹0.00 / $0.00 open-source Hindi/English TTS; Odia safely uses verified local Android TTS fallback.",
                detailMessage = tier2Snap.voiceModelStatus.detailMessage
            ),
            Phase25ProviderRouteReport(
                providerId = Tier2MuseTalkLipSyncAdapter.PROVIDER_ID,
                displayName = "Tier 2 Open-Source Lip-Sync: MuseTalk (MIT, Consent-Gated)",
                capabilityDomain = ProductionCapabilityDomain.LIP_SYNC,
                status = tier2Status,
                requiresTrustedBackend = true,
                requiresPaidApproval = false,
                isVerifiedPricingAvailable = true,
                verifiedEstimatedCostUsd = 0.0,
                pricingDisclosure = "₹0.00 / $0.00 MIT open-source lip-sync with mandatory real-person likeness & voice consent guard.",
                detailMessage = tier2Snap.lipSyncModelStatus.detailMessage
            )
        )

        reports
    }

    /**
     * Evaluates a single step's provider availability & verified pricing honesty.
     */
    suspend fun evaluateStepProvider(
        spec: MasterWorkflowStepSpec,
        preferredVideoProviderId: String = GoogleVeoVideoAdapter.PROVIDER_ID
    ): Phase25ProviderRouteReport {
        val all = evaluateAllProviders()
        val lookupId = when (spec.capabilityDomain) {
            ProductionCapabilityDomain.VIDEO_GENERATION -> preferredVideoProviderId
            else -> spec.defaultProviderId
        }
        return all.firstOrNull { it.providerId == lookupId }
            ?: all.firstOrNull { it.capabilityDomain == spec.capabilityDomain }
            ?: Phase25ProviderRouteReport(
                providerId = spec.defaultProviderId,
                displayName = spec.title,
                capabilityDomain = spec.capabilityDomain,
                status = if (spec.isPaidExternalProvider) {
                    OrchestratorStepStatus.API_NOT_CONFIGURED
                } else {
                    OrchestratorStepStatus.READY
                },
                requiresTrustedBackend = spec.isPaidExternalProvider,
                requiresPaidApproval = spec.isPaidExternalProvider,
                isVerifiedPricingAvailable = false,
                verifiedEstimatedCostUsd = null,
                pricingDisclosure = if (spec.isPaidExternalProvider) {
                    "Verified pricing unavailable."
                } else {
                    "Local on-device studio step (no external paid API charge)."
                },
                detailMessage = if (spec.isPaidExternalProvider) {
                    "API NOT CONFIGURED: External provider requires a trusted HTTPS backend and credentials."
                } else {
                    "Local engine ready."
                }
            )
    }

    /**
     * Builds an honest verified estimated cost disclosure for the Control Center.
     * NEVER invents a dollar estimate when verified pricing is unavailable.
     */
    fun buildHonestProjectCostEstimate(
        preferredVideoProviderId: String,
        targetDurationMinutes: Int
    ): Pair<Double?, String> {
        if (preferredVideoProviderId == Tier1FreeCinemaProviders.VIDEO_FREE_KEN_BURNS) {
            return 0.0 to "Tier 1 Free On-Device Mode ($0.00): Uses Firebase AI Logic free quota (Gemini story/screenplay/TTS) + Android TextToSpeech fallback + local PCM16 WAV DSP music/SFX + Ken Burns / Media3 H.264 rendering. Zero paid cloud APIs are called."
        }
        if (preferredVideoProviderId == Tier2OpenSourceVideoAdapter.PROVIDER_ID) {
            return 0.0 to "Tier 2 Free-First Open-Source Cloud GPU Mode (₹0.00 / $0.00): FLUX.1-schnell, LTX-Video, Wan 2.1 1.3B, Kokoro TTS & MuseTalk on Owner's authorized free GPU worker with safe Tier 1 on-device fallback."
        }
        val adapter = videoProviderManager.getAdapter(preferredVideoProviderId)
        val model = adapter?.models?.firstOrNull()
        val perSecondUsd: Double? = model?.reliablePricePerSecondUsd
        return if (perSecondUsd != null && perSecondUsd > 0.0 && model != null) {
            val totalSeconds = (targetDurationMinutes.coerceIn(1, 180) * 60)
            val est: Double = perSecondUsd * totalSeconds
            est to "Verified video model reference rate only (${model.displayName}: $${String.format(Locale.US, "%.2f", perSecondUsd)}/sec). Image, voice, music, lip-sync & VFX charges require live provider quotes and explicit approval."
        } else {
            null to "Verified pricing unavailable: No third-party provider billing API is connected. No paid service will run without explicit user confirmation."
        }
    }
}
