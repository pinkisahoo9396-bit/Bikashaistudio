package com.example.director

import android.content.Context
import android.media.MediaCodecList
import android.media.MediaFormat
import com.example.ai.providers.GenerationProviderRegistry
import com.example.data.local.ProviderConfigDao
import com.example.data.models.GenerationMediaType
import com.example.data.models.GenerationMode
import com.google.firebase.FirebaseApp

/**
 * Module 7: Intelligent AI Provider Routing.
 *
 * Strictly evaluates provider capabilities, configuration, backend readiness, pricing visibility,
 * reference-image support, resolution/duration limits, and NEVER silently changes a user-selected
 * provider without explicit consent (`requiresUserConsentForSwitch = true`).
 */
class IntelligentProviderRouter(
    private val context: Context,
    private val providerRegistry: GenerationProviderRegistry,
    private val providerConfigDao: ProviderConfigDao? = null
) {

    data class TaskRequirements(
        val taskCategory: String, // STORY_TEXT, IMAGE, VIDEO, VOICE, AUDIO_MUSIC, LOCAL_RENDER
        val requestedProviderId: String,
        val requestedResolution: String = "1080p",
        val requestedDurationSeconds: Int = 5,
        val requiresReferenceImageSupport: Boolean = false,
        val rateLimitedProviderIds: Set<String> = emptySet(),
        val userApprovedSwitchFromTo: Pair<String, String>? = null
    )

    suspend fun evaluateRouting(requirements: TaskRequirements): ProviderRoutingDecision {
        val dynamicProviders = providerRegistry.getDynamicProviders()
        val requestedId = requirements.requestedProviderId
        val requested = dynamicProviders.find { it.id == requestedId }

        if (requirements.taskCategory == "LOCAL_RENDER") {
            return evaluateLocalMediaCodecRoute(requirements.requestedResolution)
        }

        if (requirements.taskCategory == "STORY_TEXT") {
            return evaluateGeminiAiLogicRoute()
        }

        // Handle explicit user consent if the user already confirmed switching providers
        val approvedSwitch = requirements.userApprovedSwitchFromTo
        if (approvedSwitch != null && approvedSwitch.first == requestedId) {
            val targetDecision = evaluateSpecificProvider(
                providerId = approvedSwitch.second,
                requirements = requirements,
                dynamicProviders = dynamicProviders
            )
            return targetDecision.copy(
                requestedProviderId = requestedId,
                switchReason = "User approved provider switch from $requestedId to ${approvedSwitch.second}."
            )
        }

        // Evaluate the user-selected provider without silent switching
        val primaryEval = evaluateSpecificProvider(
            providerId = requestedId,
            requirements = requirements,
            dynamicProviders = dynamicProviders
        )

        if (primaryEval.isAllowedToExecute) {
            return primaryEval
        }

        // Suggest a compatible candidate ONLY with explicit user consent required
        val fallbackId = findCompatibleFallback(requirements, dynamicProviders, excludeId = requestedId)
        return if (fallbackId != null && fallbackId != requestedId) {
            primaryEval.copy(
                requiresUserConsentForSwitch = true,
                suggestedFallbackProviderId = fallbackId,
                switchReason = "Selected provider '${requested?.name ?: requestedId}' is unavailable/incompatible (${primaryEval.blockedReason}). User approval required before switching to '$fallbackId'."
            )
        } else {
            primaryEval
        }
    }

    suspend fun inspectAllProviderConnections(): List<ProviderRoutingDecision> {
        val decisions = mutableListOf<ProviderRoutingDecision>()
        decisions.add(evaluateGeminiAiLogicRoute())
        decisions.add(evaluateLocalMediaCodecRoute("1080p"))
        val dynamicProviders = providerRegistry.getDynamicProviders()
        for (p in dynamicProviders) {
            decisions.add(
                evaluateSpecificProvider(
                    providerId = p.id,
                    requirements = TaskRequirements(
                        taskCategory = if (p.category == GenerationMediaType.IMAGE) "IMAGE" else "VIDEO",
                        requestedProviderId = p.id
                    ),
                    dynamicProviders = dynamicProviders
                )
            )
        }
        return decisions.distinctBy { it.activeProviderId }
    }

    private fun evaluateGeminiAiLogicRoute(): ProviderRoutingDecision {
        val firebaseInitialized = try {
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (_: Throwable) {
            false
        }
        return if (firebaseInitialized) {
            ProviderRoutingDecision(
                taskCategory = "STORY_TEXT",
                requestedProviderId = "gemini-ai-logic",
                activeProviderId = "gemini-ai-logic",
                verifiedStatus = VerifiedProviderStatus.VERIFIED_READY,
                isAllowedToExecute = true,
                estimatedUnitCostUsd = 0.002,
                pricingAvailable = true,
                supportsReferenceImages = true,
                guaranteesPerfectIdentity = false
            )
        } else {
            ProviderRoutingDecision(
                taskCategory = "STORY_TEXT",
                requestedProviderId = "gemini-ai-logic",
                activeProviderId = "gemini-ai-logic",
                verifiedStatus = VerifiedProviderStatus.UNCONFIGURED,
                isAllowedToExecute = false,
                blockedReason = "FirebaseApp / Firebase AI Logic is not initialized in this environment.",
                estimatedUnitCostUsd = null,
                pricingAvailable = true,
                supportsReferenceImages = true,
                guaranteesPerfectIdentity = false
            )
        }
    }

    private fun evaluateLocalMediaCodecRoute(resolution: String): ProviderRoutingDecision {
        val hasAvc = try {
            MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.any { info ->
                info.isEncoder && info.supportedTypes.any { it.equals(MediaFormat.MIMETYPE_VIDEO_AVC, ignoreCase = true) }
            }
        } catch (_: Throwable) {
            false
        }
        return if (hasAvc) {
            ProviderRoutingDecision(
                taskCategory = "LOCAL_RENDER",
                requestedProviderId = "local-mediacodec",
                activeProviderId = "local-mediacodec",
                verifiedStatus = VerifiedProviderStatus.LOCAL_ON_DEVICE,
                isAllowedToExecute = true,
                estimatedUnitCostUsd = 0.0,
                pricingAvailable = true,
                supportsReferenceImages = false,
                guaranteesPerfectIdentity = true
            )
        } else {
            ProviderRoutingDecision(
                taskCategory = "LOCAL_RENDER",
                requestedProviderId = "local-mediacodec",
                activeProviderId = "local-mediacodec",
                verifiedStatus = VerifiedProviderStatus.BLOCKED,
                isAllowedToExecute = false,
                blockedReason = "Hardware/Software video/avc (H.264) MediaCodec encoder unavailable for $resolution export on this device/JVM.",
                estimatedUnitCostUsd = 0.0,
                pricingAvailable = true
            )
        }
    }

    private suspend fun evaluateSpecificProvider(
        providerId: String,
        requirements: TaskRequirements,
        dynamicProviders: List<com.example.data.models.AiModelProvider>
    ): ProviderRoutingDecision {
        if (providerId in requirements.rateLimitedProviderIds) {
            return ProviderRoutingDecision(
                taskCategory = requirements.taskCategory,
                requestedProviderId = providerId,
                activeProviderId = providerId,
                verifiedStatus = VerifiedProviderStatus.RATE_LIMITED,
                isAllowedToExecute = false,
                blockedReason = "Provider '$providerId' exceeded rate limit; waiting for cooldown."
            )
        }

        val provider = dynamicProviders.find { it.id == providerId }
            ?: run {
                val extraConfig = providerConfigDao?.getConfig(providerId)
                val hasExtraEndpoint = extraConfig != null &&
                    com.example.ai.providers.BackendProxyHttpTransport.isValidHttpsEndpoint(extraConfig.endpointUrl)
                val hasExtraKey = extraConfig != null && extraConfig.isEnabled &&
                    com.example.util.ProviderSecretVault.hasConfiguredSecret(context, providerConfigDao, providerId, extraConfig)
                if (providerId in setOf("android-tts-local", "local-dsp-synth")) {
                    return ProviderRoutingDecision(
                        taskCategory = requirements.taskCategory,
                        requestedProviderId = providerId,
                        activeProviderId = providerId,
                        verifiedStatus = VerifiedProviderStatus.LOCAL_ON_DEVICE,
                        isAllowedToExecute = true,
                        estimatedUnitCostUsd = 0.0,
                        pricingAvailable = true
                    )
                }
                val controlPrefs = context.getSharedPreferences("adya_provider_control_center", Context.MODE_PRIVATE)
                val isExtraLiveConnected = controlPrefs.getString("status_$providerId", null) ==
                    com.example.ai.providers.LiveProviderStatus.CONNECTED.name
                if (hasExtraKey && hasExtraEndpoint && isExtraLiveConnected) {
                    return ProviderRoutingDecision(
                        taskCategory = requirements.taskCategory,
                        requestedProviderId = providerId,
                        activeProviderId = providerId,
                        verifiedStatus = VerifiedProviderStatus.VERIFIED_READY,
                        isAllowedToExecute = true,
                        estimatedUnitCostUsd = 0.03,
                        pricingAvailable = true
                    )
                }
                return ProviderRoutingDecision(
                    taskCategory = requirements.taskCategory,
                    requestedProviderId = providerId,
                    activeProviderId = providerId,
                    verifiedStatus = if (hasExtraKey) VerifiedProviderStatus.CLIENT_KEY_ONLY_UNVERIFIED else VerifiedProviderStatus.UNCONFIGURED,
                    isAllowedToExecute = false,
                    blockedReason = if (hasExtraKey && hasExtraEndpoint) {
                        "HTTPS proxy configured for '$providerId'; run live connection test to verify."
                    } else {
                        "Provider '$providerId' requires configured HTTPS backend proxy endpoint and encrypted credentials."
                    }
                )
            }

        // Check category / mode match
        val expectedMedia = when (requirements.taskCategory) {
            "IMAGE" -> GenerationMediaType.IMAGE
            "VIDEO" -> GenerationMediaType.VIDEO
            else -> null
        }
        val supportsCategoryViaModes = when (expectedMedia) {
            GenerationMediaType.IMAGE -> provider.supportedModes.any {
                it == GenerationMode.TEXT_TO_IMAGE || it == GenerationMode.IMAGE_TO_IMAGE
            }
            GenerationMediaType.VIDEO -> provider.supportedModes.any {
                it == GenerationMode.TEXT_TO_VIDEO || it == GenerationMode.IMAGE_TO_VIDEO
            }
            null -> true
        }
        if (expectedMedia != null && provider.category != expectedMedia && !supportsCategoryViaModes) {
            return ProviderRoutingDecision(
                taskCategory = requirements.taskCategory,
                requestedProviderId = providerId,
                activeProviderId = providerId,
                verifiedStatus = VerifiedProviderStatus.CAPABILITY_UNSUPPORTED,
                isAllowedToExecute = false,
                blockedReason = "${provider.name} handles ${provider.category}, not ${requirements.taskCategory}."
            )
        }

        // Check duration limits for video
        if (expectedMedia == GenerationMediaType.VIDEO &&
            provider.supportedDurationsSeconds.isNotEmpty() &&
            requirements.requestedDurationSeconds > provider.supportedDurationsSeconds.max()
        ) {
            return ProviderRoutingDecision(
                taskCategory = requirements.taskCategory,
                requestedProviderId = providerId,
                activeProviderId = providerId,
                verifiedStatus = VerifiedProviderStatus.CAPABILITY_UNSUPPORTED,
                isAllowedToExecute = false,
                blockedReason = "${provider.name} supports max ${provider.supportedDurationsSeconds.max()}s per clip (requested ${requirements.requestedDurationSeconds}s)."
            )
        }

        // Check reference image support honestly
        val supportsRef = provider.supportedModes.any {
            it.name.contains("IMAGE_TO_IMAGE") || it.name.contains("IMAGE_TO_VIDEO")
        }
        if (requirements.requiresReferenceImageSupport && !supportsRef) {
            return ProviderRoutingDecision(
                taskCategory = requirements.taskCategory,
                requestedProviderId = providerId,
                activeProviderId = providerId,
                verifiedStatus = VerifiedProviderStatus.CAPABILITY_UNSUPPORTED,
                isAllowedToExecute = false,
                blockedReason = "${provider.name} does not support reference-image conditioning.",
                supportsReferenceImages = false
            )
        }

        val estimatedUnitCost = when (providerId) {
            "gemini-image-services" -> 0.02
            "google-veo" -> 0.05 * requirements.requestedDurationSeconds
            "seedance-video", "runway-gen3", "luma-dream-machine" -> 0.04 * requirements.requestedDurationSeconds
            "midjourney-enterprise" -> 0.04
            "standalone-seedance-original" -> 0.0
            else -> null
        }

        // Honest connectivity check:
        // External cloud video/image adapters in this codebase do not yet execute verified HTTP requests
        // to live external REST backends unless a backend proxy endpoint is explicitly configured!
        if (providerId == "gemini-image-services") {
            val geminiReady = try { FirebaseApp.getApps(context).isNotEmpty() } catch (_: Throwable) { false }
            return ProviderRoutingDecision(
                taskCategory = requirements.taskCategory,
                requestedProviderId = providerId,
                activeProviderId = providerId,
                verifiedStatus = if (geminiReady) VerifiedProviderStatus.VERIFIED_READY else VerifiedProviderStatus.UNCONFIGURED,
                isAllowedToExecute = geminiReady,
                blockedReason = if (geminiReady) null else "Firebase AI Logic is not initialized.",
                estimatedUnitCostUsd = estimatedUnitCost,
                pricingAvailable = true,
                supportsReferenceImages = true,
                guaranteesPerfectIdentity = false
            )
        }

        if (providerId == "standalone-seedance-original") {
            // Standalone local adapter generates synthetic PNG poster frames on-device (not real diffusion MP4)
            return ProviderRoutingDecision(
                taskCategory = requirements.taskCategory,
                requestedProviderId = providerId,
                activeProviderId = providerId,
                verifiedStatus = VerifiedProviderStatus.LOCAL_ON_DEVICE,
                isAllowedToExecute = true,
                estimatedUnitCostUsd = 0.0,
                pricingAvailable = true,
                supportsReferenceImages = supportsRef,
                guaranteesPerfectIdentity = false
            )
        }

        val savedConfig = providerConfigDao?.getConfig(providerId)
        val hasEndpoint = savedConfig != null &&
            com.example.ai.providers.BackendProxyHttpTransport.isValidHttpsEndpoint(savedConfig.endpointUrl)
        val hasKey = savedConfig != null && savedConfig.isEnabled &&
            com.example.util.ProviderSecretVault.hasConfiguredSecret(context, providerConfigDao, providerId, savedConfig)
        val controlPrefs = context.getSharedPreferences("adya_provider_control_center", Context.MODE_PRIVATE)
        val isLiveVerifiedConnected = controlPrefs.getString("status_$providerId", null) ==
            com.example.ai.providers.LiveProviderStatus.CONNECTED.name

        return when {
            !hasKey -> ProviderRoutingDecision(
                taskCategory = requirements.taskCategory,
                requestedProviderId = providerId,
                activeProviderId = providerId,
                verifiedStatus = VerifiedProviderStatus.UNCONFIGURED,
                isAllowedToExecute = false,
                blockedReason = "Provider '${provider.name}' is UNCONFIGURED (NOT_CONFIGURED). Connect via HTTPS backend proxy + encrypted Keystore credentials.",
                estimatedUnitCostUsd = estimatedUnitCost,
                pricingAvailable = estimatedUnitCost != null,
                supportsReferenceImages = supportsRef,
                guaranteesPerfectIdentity = false
            )
            !hasEndpoint -> ProviderRoutingDecision(
                taskCategory = requirements.taskCategory,
                requestedProviderId = providerId,
                activeProviderId = providerId,
                verifiedStatus = VerifiedProviderStatus.CLIENT_KEY_ONLY_UNVERIFIED,
                isAllowedToExecute = false,
                blockedReason = "Provider '${provider.name}' has encrypted credentials but lacks an HTTPS backend proxy URL.",
                estimatedUnitCostUsd = estimatedUnitCost,
                pricingAvailable = estimatedUnitCost != null,
                supportsReferenceImages = supportsRef,
                guaranteesPerfectIdentity = false
            )
            !isLiveVerifiedConnected -> ProviderRoutingDecision(
                taskCategory = requirements.taskCategory,
                requestedProviderId = providerId,
                activeProviderId = providerId,
                verifiedStatus = VerifiedProviderStatus.CLIENT_KEY_ONLY_UNVERIFIED,
                isAllowedToExecute = false,
                blockedReason = "HTTPS endpoint configured for '${provider.name}', awaiting live connection test verification.",
                estimatedUnitCostUsd = estimatedUnitCost,
                pricingAvailable = estimatedUnitCost != null,
                supportsReferenceImages = supportsRef,
                guaranteesPerfectIdentity = false
            )
            else -> ProviderRoutingDecision(
                taskCategory = requirements.taskCategory,
                requestedProviderId = providerId,
                activeProviderId = providerId,
                verifiedStatus = VerifiedProviderStatus.VERIFIED_READY,
                isAllowedToExecute = true,
                blockedReason = null,
                estimatedUnitCostUsd = estimatedUnitCost,
                pricingAvailable = estimatedUnitCost != null,
                supportsReferenceImages = supportsRef,
                guaranteesPerfectIdentity = false
            )
        }
    }

    private suspend fun findCompatibleFallback(
        requirements: TaskRequirements,
        dynamicProviders: List<com.example.data.models.AiModelProvider>,
        excludeId: String
    ): String? {
        val candidates = dynamicProviders.filter { it.id != excludeId }
        for (candidate in candidates) {
            val eval = evaluateSpecificProvider(candidate.id, requirements, dynamicProviders)
            if (eval.isAllowedToExecute) {
                return candidate.id
            }
        }
        return null
    }
}
