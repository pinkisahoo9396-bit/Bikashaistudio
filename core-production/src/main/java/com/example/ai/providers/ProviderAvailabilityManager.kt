package com.example.ai.providers

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.data.local.ProviderConfigDao
import com.example.util.ProviderSecretVault
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import java.io.IOException

private const val TAG = "ProviderAvailabilityMgr"

/**
 * Honest runtime availability status for every AI provider in BIKASH AI STUDIO.
 *
 * Invariant: [READY] is NEVER set unless both configuration AND a real authenticated
 * connection test have actually succeeded.
 */
enum class ProviderAvailabilityStatus(val label: String) {
    READY("READY"),
    NOT_TESTED("CONFIGURED — NOT TESTED"),
    API_NOT_CONFIGURED("API NOT CONFIGURED"),
    OFFLINE("OFFLINE"),
    CONNECTION_FAILED("CONNECTION FAILED")
}

/**
 * Canonical studio AI providers tracked by [ProviderAvailabilityManager].
 *
 * - [GEMINI] uses keyless Firebase AI Logic (Gemini Developer API) + Firebase App Check.
 * - All other providers require optional user-owned third-party API keys and default to
 *   [ProviderAvailabilityStatus.API_NOT_CONFIGURED] until explicitly enabled and verified.
 */
enum class ManagedStudioProvider(
    val providerId: String,
    val displayName: String,
    val category: String,
    val requiresThirdPartyKey: Boolean,
    val defaultModelLabel: String
) {
    GEMINI(
        providerId = "gemini-ai-logic",
        displayName = "Gemini (Firebase AI Logic)",
        category = "Text, Story, World Building & Image AI",
        requiresThirdPartyKey = false,
        defaultModelLabel = "gemini-3.8-flash (Gemini Developer API)"
    ),
    SEEDANCE(
        providerId = "seedance-video",
        displayName = "Seedance",
        category = "Video Generation",
        requiresThirdPartyKey = true,
        defaultModelLabel = "seedance-diffusion-v3"
    ),
    RUNWAY(
        providerId = "runway-gen3",
        displayName = "Runway",
        category = "Video Generation",
        requiresThirdPartyKey = true,
        defaultModelLabel = "gen3-alpha-turbo"
    ),
    LUMA(
        providerId = "luma-dream-machine",
        displayName = "Luma",
        category = "Video Generation",
        requiresThirdPartyKey = true,
        defaultModelLabel = "dream-machine-v1.5"
    ),
    MIDJOURNEY(
        providerId = "midjourney-enterprise",
        displayName = "Midjourney",
        category = "Image Generation",
        requiresThirdPartyKey = true,
        defaultModelLabel = "midjourney-v6.1"
    ),
    OPENAI_TTS(
        providerId = "openai-tts",
        displayName = "OpenAI TTS",
        category = "Voice Generation",
        requiresThirdPartyKey = true,
        defaultModelLabel = "gpt-4o-mini-tts"
    ),
    LIP_SYNC(
        providerId = "wav2lip-deploy",
        displayName = "Lip Sync",
        category = "Lip-Sync",
        requiresThirdPartyKey = true,
        defaultModelLabel = "wav2lip-gan-hd"
    ),
    MUSIC(
        providerId = "cloud-music-api",
        displayName = "Music",
        category = "Music Generation",
        requiresThirdPartyKey = true,
        defaultModelLabel = "cloud-music-stem-v4"
    ),
    SOUND_EFFECTS(
        providerId = "cloud-sfx-api",
        displayName = "Sound Effects",
        category = "Sound Effects",
        requiresThirdPartyKey = true,
        defaultModelLabel = "cloud-sfx-foley-v2"
    )
}

/**
 * Clearly separates locally implemented on-device capabilities from real cloud AI outputs
 * so beginners in No-Key Development Mode always know what runs locally vs. via cloud APIs.
 */
enum class FeatureExecutionOrigin(val badgeLabel: String) {
    LOCAL_ON_DEVICE("LOCAL ON-DEVICE (NO KEY)"),
    FIREBASE_AI_LOGIC("REAL AI (FIREBASE AI LOGIC)"),
    EXTERNAL_THIRD_PARTY_API("EXTERNAL 3P API (OPTIONAL)")
}

data class StudioFeatureCapability(
    val id: String,
    val title: String,
    val description: String,
    val origin: FeatureExecutionOrigin,
    val availableOffline: Boolean,
    val availableWithoutThirdPartyKeys: Boolean
)

data class ProviderAvailabilityEntry(
    val provider: ManagedStudioProvider,
    val status: ProviderAvailabilityStatus,
    val isFirebaseManaged: Boolean,
    val requiresThirdPartyKey: Boolean,
    val isExplicitlyEnabled: Boolean,
    val hasVerifiedLiveConnection: Boolean,
    val detailMessage: String,
    val lastTestedAtEpochMs: Long? = null,
    val lastLatencyMs: Long? = null,
    val lastError: String? = null
)

data class NoKeyModeSummary(
    val noKeyDevelopmentActive: Boolean,
    val firebaseConfigured: Boolean,
    val geminiVerifiedReady: Boolean,
    val configuredThirdPartyCount: Int,
    val localFeaturesCount: Int,
    val isDeviceOnline: Boolean
)

sealed interface ProviderProbeOutcome {
    val diagnostic: GeminiProbeDiagnosticReport?
        get() = null

    data class VerifiedReady(
        val latencyMs: Long,
        val detail: String,
        override val diagnostic: GeminiProbeDiagnosticReport? = null
    ) : ProviderProbeOutcome

    data class ApiNotConfigured(
        val reason: String,
        override val diagnostic: GeminiProbeDiagnosticReport? = null
    ) : ProviderProbeOutcome

    data class Offline(
        val reason: String,
        override val diagnostic: GeminiProbeDiagnosticReport? = null
    ) : ProviderProbeOutcome

    data class Failed(
        val error: String,
        val latencyMs: Long = 0L,
        override val diagnostic: GeminiProbeDiagnosticReport? = null
    ) : ProviderProbeOutcome
}

interface NetworkConnectivityChecker {
    fun isNetworkAvailable(): Boolean
}

class AndroidNetworkConnectivityChecker(
    private val context: Context
) : NetworkConnectivityChecker {
    override fun isNetworkAvailable(): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val activeNetwork = cm.activeNetwork ?: return false
            val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return false
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Throwable) {
            false
        }
    }
}

interface GeminiLiveConnectionProber {
    fun isFirebaseConfigured(): Boolean
    suspend fun testLiveAuthenticatedConnection(): ProviderProbeOutcome
}

/**
 * Official Firebase AI Logic prober using `Firebase.ai.generativeModel(...)`
 * authenticated via Firebase App Check — zero client-side Gemini API keys required.
 */
class FirebaseAiLogicGeminiProber(
    private val context: Context,
    private val modelName: String = "gemini-3.8-flash",
    private val connectivityChecker: NetworkConnectivityChecker = AndroidNetworkConnectivityChecker(context),
    private val firebaseAppProvider: () -> FirebaseApp? = {
        try {
            FirebaseApp.getApps(context).firstOrNull()
        } catch (_: Throwable) {
            null
        }
    }
) : GeminiLiveConnectionProber {

    override fun isFirebaseConfigured(): Boolean {
        return try {
            firebaseAppProvider() != null
        } catch (_: Throwable) {
            false
        }
    }

    override suspend fun testLiveAuthenticatedConnection(): ProviderProbeOutcome = withContext(Dispatchers.IO) {
        val online = connectivityChecker.isNetworkAvailable()
        if (!isFirebaseConfigured()) {
            val reason = "FirebaseApp is not initialized. Ensure app/google-services.json is present and configureAppCheck(this, intent) runs in MainActivity.onCreate()."
            return@withContext ProviderProbeOutcome.ApiNotConfigured(
                reason = reason,
                diagnostic = GeminiProbeDiagnosticBuilder.fromPreFlightFailure(
                    context = context,
                    isDeviceOnline = online,
                    modelName = modelName,
                    providerName = ManagedStudioProvider.GEMINI.displayName,
                    category = GeminiDiagnosticCategory.FIREBASE_AUTH_CONFIG,
                    summaryMessage = reason,
                    appCheckTokenStatus = "SKIPPED (FirebaseApp not initialized)"
                )
            )
        }
        if (!online) {
            val reason = "Device is offline. Local No-Key Development features remain available; reconnect to test Gemini via Firebase AI Logic."
            return@withContext ProviderProbeOutcome.Offline(
                reason = reason,
                diagnostic = GeminiProbeDiagnosticBuilder.fromPreFlightFailure(
                    context = context,
                    isDeviceOnline = false,
                    modelName = modelName,
                    providerName = ManagedStudioProvider.GEMINI.displayName,
                    category = GeminiDiagnosticCategory.NETWORK,
                    summaryMessage = reason
                )
            )
        }
        val started = System.currentTimeMillis()
        var activeModel = modelName
        try {
            val text = try {
                GeminiFastProbeRunner.probeFirstToken(modelName)
            } catch (primaryErr: Exception) {
                if (primaryErr is CancellationException && primaryErr !is TimeoutCancellationException) {
                    throw primaryErr
                }
                val fallbackModel = GeminiModelFallbackPolicy.fallbackModelFor(modelName)
                if (fallbackModel != null && GeminiModelFallbackPolicy.isModelFallbackEligible(primaryErr)) {
                    Log.w(TAG, "Primary model $modelName unavailable (${primaryErr.localizedMessage}); probing $fallbackModel")
                    activeModel = fallbackModel
                    GeminiFastProbeRunner.probeFirstToken(fallbackModel)
                } else {
                    throw primaryErr
                }
            }
            val elapsed = (System.currentTimeMillis() - started).coerceAtLeast(1L)
            if (text.isNotBlank()) {
                val replySnippet = text.replace("\n", " ").take(80)
                val fallbackSuffix = if (activeModel != modelName) " (auto-fallback from $modelName)" else ""
                val detail = "Authenticated Firebase AI Logic ($activeModel$fallbackSuffix) responded in ${elapsed}ms • Reply: \"$replySnippet\""
                ProviderProbeOutcome.VerifiedReady(
                    latencyMs = elapsed,
                    detail = detail,
                    diagnostic = GeminiProbeDiagnosticBuilder.fromSuccess(
                        context = context,
                        isDeviceOnline = true,
                        modelName = activeModel,
                        providerName = ManagedStudioProvider.GEMINI.displayName,
                        latencyMs = elapsed,
                        responseSnippet = replySnippet,
                        summaryMessage = detail,
                        appCheckTokenStatus = "OK (verified via live Gemini call)"
                    )
                )
            } else {
                val tokenStatus = GeminiProbeDiagnosticBuilder.probeAppCheckTokenStatus(context)
                val err = "Gemini ($activeModel) returned an empty response body."
                ProviderProbeOutcome.Failed(
                    error = err,
                    latencyMs = elapsed,
                    diagnostic = GeminiProbeDiagnosticBuilder.fromThrowable(
                        context = context,
                        isDeviceOnline = true,
                        modelName = activeModel,
                        providerName = ManagedStudioProvider.GEMINI.displayName,
                        latencyMs = elapsed,
                        throwable = IllegalStateException(err),
                        summaryMessage = err,
                        appCheckTokenStatus = tokenStatus
                    )
                )
            }
        } catch (e: TimeoutCancellationException) {
            val elapsed = System.currentTimeMillis() - started
            val tokenStatus = GeminiProbeDiagnosticBuilder.probeAppCheckTokenStatus(context)
            val err = "Gemini ($activeModel) connection test timed out after 30 seconds."
            Log.e(TAG, "Gemini Firebase AI Logic connection test timed out", e)
            ProviderProbeOutcome.Failed(
                error = err,
                latencyMs = elapsed,
                diagnostic = GeminiProbeDiagnosticBuilder.fromThrowable(
                    context = context,
                    isDeviceOnline = connectivityChecker.isNetworkAvailable(),
                    modelName = activeModel,
                    providerName = ManagedStudioProvider.GEMINI.displayName,
                    latencyMs = elapsed,
                    throwable = e,
                    summaryMessage = err,
                    appCheckTokenStatus = tokenStatus
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            val elapsed = System.currentTimeMillis() - started
            val tokenStatus = GeminiProbeDiagnosticBuilder.probeAppCheckTokenStatus(context)
            val err = "Network unreachable while contacting Firebase AI Logic: ${e.localizedMessage ?: e.javaClass.simpleName}"
            Log.e(TAG, "Gemini Firebase AI Logic network error", e)
            ProviderProbeOutcome.Offline(
                reason = err,
                diagnostic = GeminiProbeDiagnosticBuilder.fromThrowable(
                    context = context,
                    isDeviceOnline = connectivityChecker.isNetworkAvailable(),
                    modelName = activeModel,
                    providerName = ManagedStudioProvider.GEMINI.displayName,
                    latencyMs = elapsed,
                    throwable = e,
                    summaryMessage = err,
                    appCheckTokenStatus = tokenStatus
                )
            )
        } catch (e: Exception) {
            val elapsed = System.currentTimeMillis() - started
            val tokenStatus = GeminiProbeDiagnosticBuilder.probeAppCheckTokenStatus(context)
            val primary = e.localizedMessage?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
            val rootCause = e.cause?.localizedMessage?.takeIf { it.isNotBlank() && it != primary }
            val msg = if (rootCause != null) "$primary (cause: $rootCause)" else primary
            Log.e(TAG, "Gemini Firebase AI Logic connection test failed (${e.javaClass.simpleName}): $msg", e)
            val errSummary = if (msg.contains("Unable to resolve host", ignoreCase = true) ||
                msg.contains("offline", ignoreCase = true) ||
                msg.contains("network", ignoreCase = true)
            ) {
                "Network unavailable: $msg"
            } else {
                "Firebase AI Logic ($activeModel) error [${e.javaClass.simpleName}]: $msg"
            }
            val diagnosticReport = GeminiProbeDiagnosticBuilder.fromThrowable(
                context = context,
                isDeviceOnline = connectivityChecker.isNetworkAvailable(),
                modelName = activeModel,
                providerName = ManagedStudioProvider.GEMINI.displayName,
                latencyMs = elapsed,
                throwable = e,
                summaryMessage = errSummary,
                appCheckTokenStatus = tokenStatus
            )
            if (msg.contains("Unable to resolve host", ignoreCase = true) ||
                msg.contains("offline", ignoreCase = true) ||
                msg.contains("network", ignoreCase = true)
            ) {
                ProviderProbeOutcome.Offline(reason = errSummary, diagnostic = diagnosticReport)
            } else {
                ProviderProbeOutcome.Failed(
                    error = errSummary,
                    latencyMs = elapsed,
                    diagnostic = diagnosticReport
                )
            }
        }
    }
}

interface ThirdPartyHttpsProber {
    suspend fun testConnection(endpointUrl: String, bearerToken: String): ProviderProbeOutcome
}

class OkHttpThirdPartyHttpsProber(
    private val httpClient: OkHttpClient = BackendProxyHttpTransport.defaultClient()
) : ThirdPartyHttpsProber {
    override suspend fun testConnection(
        endpointUrl: String,
        bearerToken: String
    ): ProviderProbeOutcome {
        val result = BackendProxyHttpTransport.testConnection(
            endpointUrl = endpointUrl,
            bearerToken = bearerToken,
            client = httpClient
        )
        return when (result.state) {
            HttpConnectivityState.CONNECTED -> ProviderProbeOutcome.VerifiedReady(
                latencyMs = result.latencyMs,
                detail = result.message
            )
            HttpConnectivityState.NOT_CONFIGURED -> ProviderProbeOutcome.ApiNotConfigured(result.message)
            HttpConnectivityState.UNAVAILABLE -> {
                if (result.message.contains("Network unreachable", ignoreCase = true) ||
                    result.message.contains("timed out", ignoreCase = true)
                ) {
                    ProviderProbeOutcome.Offline(result.message)
                } else {
                    ProviderProbeOutcome.Failed(result.message, result.latencyMs)
                }
            }
            HttpConnectivityState.FAILED -> ProviderProbeOutcome.Failed(result.message, result.latencyMs)
        }
    }
}

/**
 * ProviderAvailabilityManager
 *
 * Canonical, zero-fabrication provider availability and No-Key Development Mode coordinator:
 * - Enforces that NO provider is ever marked [ProviderAvailabilityStatus.READY] without a real
 *   successful connection test.
 * - Keeps all 8 optional third-party providers honestly at [ProviderAvailabilityStatus.API_NOT_CONFIGURED]
 *   unless explicitly opted in, configured in Android Keystore, and verified via a live HTTPS test.
 * - Keeps Firebase configuration completely separate from third-party credentials.
 * - Clearly separates Local On-Device features (100% functional without keys or internet) from
 *   real cloud AI outputs.
 */
class ProviderAvailabilityManager(
    private val context: Context,
    private val providerConfigDao: ProviderConfigDao? = null,
    private val connectivityChecker: NetworkConnectivityChecker = AndroidNetworkConnectivityChecker(context),
    private val geminiProber: GeminiLiveConnectionProber = FirebaseAiLogicGeminiProber(
        context = context,
        connectivityChecker = connectivityChecker
    ),
    private val thirdPartyProber: ThirdPartyHttpsProber = OkHttpThirdPartyHttpsProber()
) {
    private val verifiedLiveResults = mutableMapOf<ManagedStudioProvider, ProviderProbeOutcome>()
    private val lastTestedTimestamps = mutableMapOf<ManagedStudioProvider, Long>()

    private val _availability = MutableStateFlow<List<ProviderAvailabilityEntry>>(emptyList())
    val availability: StateFlow<List<ProviderAvailabilityEntry>> = _availability.asStateFlow()

    private val _noKeySummary = MutableStateFlow(
        NoKeyModeSummary(
            noKeyDevelopmentActive = true,
            firebaseConfigured = false,
            geminiVerifiedReady = false,
            configuredThirdPartyCount = 0,
            localFeaturesCount = noKeyDevelopmentCapabilities().count {
                it.origin == FeatureExecutionOrigin.LOCAL_ON_DEVICE
            },
            isDeviceOnline = false
        )
    )
    val noKeySummary: StateFlow<NoKeyModeSummary> = _noKeySummary.asStateFlow()

    private val _lastGeminiDiagnostic = MutableStateFlow<GeminiProbeDiagnosticReport?>(null)
    val lastGeminiDiagnostic: StateFlow<GeminiProbeDiagnosticReport?> = _lastGeminiDiagnostic.asStateFlow()

    fun clearGeminiDiagnostic() {
        _lastGeminiDiagnostic.value = null
    }

    /**
     * Refreshes availability across all 9 canonical studio providers.
     * Never upgrades any provider to [ProviderAvailabilityStatus.READY] without a real verified probe.
     */
    suspend fun refreshAvailability(): List<ProviderAvailabilityEntry> = withContext(Dispatchers.IO) {
        val online = connectivityChecker.isNetworkAvailable()
        val firebaseConfigured = geminiProber.isFirebaseConfigured()
        val savedConfigs = try {
            providerConfigDao?.getAllConfigs()?.associateBy { it.providerId }.orEmpty()
        } catch (_: Exception) {
            emptyMap()
        }

        val entries = ManagedStudioProvider.entries.map { provider ->
            val lastOutcome = verifiedLiveResults[provider]
            val testedAt = lastTestedTimestamps[provider]

            if (provider == ManagedStudioProvider.GEMINI) {
                buildGeminiEntry(
                    firebaseConfigured = firebaseConfigured,
                    isOnline = online,
                    lastOutcome = lastOutcome,
                    testedAt = testedAt
                )
            } else {
                val cfg = savedConfigs[provider.providerId]
                val hasKey = cfg != null && ProviderSecretVault.hasConfiguredSecret(
                    context = context,
                    dao = providerConfigDao,
                    providerId = provider.providerId,
                    preloadedConfig = cfg
                )
                val hasHttpsEndpoint = cfg != null &&
                    ExternalProviderSecretsBootstrap.isUsableHttpsEndpoint(cfg.endpointUrl)
                val isExplicitlyEnabled = cfg != null && cfg.isEnabled && hasKey && hasHttpsEndpoint

                buildThirdPartyEntry(
                    provider = provider,
                    isExplicitlyEnabled = isExplicitlyEnabled,
                    endpointUrl = cfg?.endpointUrl.orEmpty(),
                    lastOutcome = lastOutcome,
                    testedAt = testedAt
                )
            }
        }

        _availability.value = entries
        _noKeySummary.value = NoKeyModeSummary(
            noKeyDevelopmentActive = true,
            firebaseConfigured = firebaseConfigured,
            geminiVerifiedReady = entries.firstOrNull { it.provider == ManagedStudioProvider.GEMINI }
                ?.status == ProviderAvailabilityStatus.READY,
            configuredThirdPartyCount = entries.count {
                it.requiresThirdPartyKey && it.isExplicitlyEnabled
            },
            localFeaturesCount = noKeyDevelopmentCapabilities().count {
                it.origin == FeatureExecutionOrigin.LOCAL_ON_DEVICE
            },
            isDeviceOnline = online
        )
        entries
    }

    /**
     * Executes a REAL live connection test for [provider].
     * This is the ONLY path that can promote a provider to [ProviderAvailabilityStatus.READY].
     */
    suspend fun testProviderConnection(provider: ManagedStudioProvider): ProviderAvailabilityEntry =
        withContext(Dispatchers.IO) {
            val outcome: ProviderProbeOutcome = if (provider == ManagedStudioProvider.GEMINI) {
                geminiProber.testLiveAuthenticatedConnection()
            } else {
                val cfg = try {
                    providerConfigDao?.getConfig(provider.providerId)
                } catch (_: Exception) {
                    null
                }
                val secret = ProviderSecretVault.resolveSecret(context, providerConfigDao, provider.providerId)
                val endpoint = cfg?.endpointUrl?.trim().orEmpty()
                val enabled = cfg?.isEnabled == true

                when {
                    !enabled || secret.isNullOrBlank() ||
                        ExternalProviderSecretsBootstrap.isPlaceholderOrBlank(secret) ||
                        !ExternalProviderSecretsBootstrap.isUsableHttpsEndpoint(endpoint) -> {
                        ProviderProbeOutcome.ApiNotConfigured(
                            "${provider.displayName}: API NOT CONFIGURED. Optional third-party credentials are only requested if you explicitly enable this provider."
                        )
                    }
                    !connectivityChecker.isNetworkAvailable() -> {
                        ProviderProbeOutcome.Offline(
                            "Device is offline. Cannot reach ${provider.displayName} endpoint ($endpoint)."
                        )
                    }
                    else -> thirdPartyProber.testConnection(endpointUrl = endpoint, bearerToken = secret)
                }
            }

            verifiedLiveResults[provider] = outcome
            lastTestedTimestamps[provider] = System.currentTimeMillis()
            if (provider == ManagedStudioProvider.GEMINI) {
                _lastGeminiDiagnostic.value = outcome.diagnostic
            }
            refreshAvailability().first { it.provider == provider }
        }

    /**
     * Records a live probe outcome executed through [AiProviderControlCenter] so both
     * availability views stay synchronized without firing duplicate network calls.
     */
    suspend fun syncExternalProbeOutcome(
        provider: ManagedStudioProvider,
        outcome: ProviderProbeOutcome
    ): ProviderAvailabilityEntry = withContext(Dispatchers.IO) {
        verifiedLiveResults[provider] = outcome
        lastTestedTimestamps[provider] = System.currentTimeMillis()
        if (provider == ManagedStudioProvider.GEMINI && outcome.diagnostic != null) {
            _lastGeminiDiagnostic.value = outcome.diagnostic
        }
        refreshAvailability().first { it.provider == provider }
    }

    /**
     * Invalidates any cached live verification for [provider] (e.g., after credential changes or removal).
     */
    suspend fun invalidateVerification(provider: ManagedStudioProvider) {
        verifiedLiveResults.remove(provider)
        lastTestedTimestamps.remove(provider)
        refreshAvailability()
    }

    fun getStatus(provider: ManagedStudioProvider): ProviderAvailabilityStatus {
        return _availability.value.firstOrNull { it.provider == provider }?.status
            ?: ProviderAvailabilityStatus.API_NOT_CONFIGURED
    }

    fun isProviderReady(provider: ManagedStudioProvider): Boolean =
        getStatus(provider) == ProviderAvailabilityStatus.READY

    /**
     * Complete catalog of No-Key Development Mode studio capabilities, explicitly marking
     * what runs locally on-device vs. real Firebase AI Logic vs. optional third-party cloud APIs.
     */
    fun noKeyDevelopmentCapabilities(): List<StudioFeatureCapability> = listOf(
        StudioFeatureCapability(
            id = "story_architecture",
            title = "Story Generation Architecture",
            description = "Local 3-Act story outline, logline, themes & structure editor with optional Gemini AI enhancement.",
            origin = FeatureExecutionOrigin.LOCAL_ON_DEVICE,
            availableOffline = true,
            availableWithoutThirdPartyKeys = true
        ),
        StudioFeatureCapability(
            id = "screenplay_editor",
            title = "Screenplay Editor",
            description = "Full local sluglines, dialogue editing, scene revisions, diffing & Room persistence.",
            origin = FeatureExecutionOrigin.LOCAL_ON_DEVICE,
            availableOffline = true,
            availableWithoutThirdPartyKeys = true
        ),
        StudioFeatureCapability(
            id = "character_profiles",
            title = "Character Profiles (Character DNA)",
            description = "Local appearance, wardrobe, voice archetype & character metadata saved in Room SQLite.",
            origin = FeatureExecutionOrigin.LOCAL_ON_DEVICE,
            availableOffline = true,
            availableWithoutThirdPartyKeys = true
        ),
        StudioFeatureCapability(
            id = "character_consistency_structures",
            title = "Character Consistency Data Structures",
            description = "Local cross-scene identity locks, reference anchors & 12-dimension continuity audit.",
            origin = FeatureExecutionOrigin.LOCAL_ON_DEVICE,
            availableOffline = true,
            availableWithoutThirdPartyKeys = true
        ),
        StudioFeatureCapability(
            id = "world_building_ui",
            title = "World Building Interface",
            description = "All 9 World Lore domains editable & persisted in Room locally; optional Gemini AI synthesis when online.",
            origin = FeatureExecutionOrigin.LOCAL_ON_DEVICE,
            availableOffline = true,
            availableWithoutThirdPartyKeys = true
        ),
        StudioFeatureCapability(
            id = "storyboard_editor",
            title = "Storyboard Editor",
            description = "Local shot framing, camera angle notes, keyframe cards & Room storage.",
            origin = FeatureExecutionOrigin.LOCAL_ON_DEVICE,
            availableOffline = true,
            availableWithoutThirdPartyKeys = true
        ),
        StudioFeatureCapability(
            id = "scene_management",
            title = "Scene Management",
            description = "Local scene ordering, approval checkpoints & production workflow persistence.",
            origin = FeatureExecutionOrigin.LOCAL_ON_DEVICE,
            availableOffline = true,
            availableWithoutThirdPartyKeys = true
        ),
        StudioFeatureCapability(
            id = "project_persistence",
            title = "Project Persistence",
            description = "Offline-first Room SQLite project vault with optional Google Sign-In Firestore sync.",
            origin = FeatureExecutionOrigin.LOCAL_ON_DEVICE,
            availableOffline = true,
            availableWithoutThirdPartyKeys = true
        ),
        StudioFeatureCapability(
            id = "timeline_editing_ui",
            title = "Timeline & Editing UI",
            description = "Local 9-track timeline, trim/split/reorder, ColorMatrix preview & SRT subtitles.",
            origin = FeatureExecutionOrigin.LOCAL_ON_DEVICE,
            availableOffline = true,
            availableWithoutThirdPartyKeys = true
        ),
        StudioFeatureCapability(
            id = "gemini_firebase_ai_logic",
            title = "Gemini AI Generation (Text, World Lore & Image)",
            description = "Real cloud AI via Firebase AI Logic (Gemini Developer API) + App Check. Zero separate API key needed.",
            origin = FeatureExecutionOrigin.FIREBASE_AI_LOGIC,
            availableOffline = false,
            availableWithoutThirdPartyKeys = true
        ),
        StudioFeatureCapability(
            id = "third_party_video_audio",
            title = "External Video, Lip-Sync, Cloud Voice, Music & SFX",
            description = "Optional paid third-party APIs (Seedance, Runway, Luma, Midjourney, OpenAI TTS, Wav2Lip, Music, SFX). Remain API NOT CONFIGURED unless explicitly enabled.",
            origin = FeatureExecutionOrigin.EXTERNAL_THIRD_PARTY_API,
            availableOffline = false,
            availableWithoutThirdPartyKeys = false
        )
    )

    private fun buildGeminiEntry(
        firebaseConfigured: Boolean,
        isOnline: Boolean,
        lastOutcome: ProviderProbeOutcome?,
        testedAt: Long?
    ): ProviderAvailabilityEntry {
        if (!firebaseConfigured) {
            return ProviderAvailabilityEntry(
                provider = ManagedStudioProvider.GEMINI,
                status = ProviderAvailabilityStatus.API_NOT_CONFIGURED,
                isFirebaseManaged = true,
                requiresThirdPartyKey = false,
                isExplicitlyEnabled = true,
                hasVerifiedLiveConnection = false,
                detailMessage = "FirebaseApp is not initialized in this runtime. Configure Firebase to enable Gemini AI.",
                lastTestedAtEpochMs = testedAt
            )
        }
        return when (lastOutcome) {
            is ProviderProbeOutcome.VerifiedReady -> ProviderAvailabilityEntry(
                provider = ManagedStudioProvider.GEMINI,
                status = ProviderAvailabilityStatus.READY,
                isFirebaseManaged = true,
                requiresThirdPartyKey = false,
                isExplicitlyEnabled = true,
                hasVerifiedLiveConnection = true,
                detailMessage = lastOutcome.detail,
                lastTestedAtEpochMs = testedAt,
                lastLatencyMs = lastOutcome.latencyMs
            )
            is ProviderProbeOutcome.Offline -> ProviderAvailabilityEntry(
                provider = ManagedStudioProvider.GEMINI,
                status = ProviderAvailabilityStatus.OFFLINE,
                isFirebaseManaged = true,
                requiresThirdPartyKey = false,
                isExplicitlyEnabled = true,
                hasVerifiedLiveConnection = false,
                detailMessage = lastOutcome.reason,
                lastTestedAtEpochMs = testedAt,
                lastError = lastOutcome.reason
            )
            is ProviderProbeOutcome.Failed -> ProviderAvailabilityEntry(
                provider = ManagedStudioProvider.GEMINI,
                status = ProviderAvailabilityStatus.CONNECTION_FAILED,
                isFirebaseManaged = true,
                requiresThirdPartyKey = false,
                isExplicitlyEnabled = true,
                hasVerifiedLiveConnection = false,
                detailMessage = lastOutcome.error,
                lastTestedAtEpochMs = testedAt,
                lastLatencyMs = lastOutcome.latencyMs,
                lastError = lastOutcome.error
            )
            is ProviderProbeOutcome.ApiNotConfigured -> ProviderAvailabilityEntry(
                provider = ManagedStudioProvider.GEMINI,
                status = ProviderAvailabilityStatus.API_NOT_CONFIGURED,
                isFirebaseManaged = true,
                requiresThirdPartyKey = false,
                isExplicitlyEnabled = true,
                hasVerifiedLiveConnection = false,
                detailMessage = lastOutcome.reason,
                lastTestedAtEpochMs = testedAt,
                lastError = lastOutcome.reason
            )
            null -> {
                val status = if (!isOnline) {
                    ProviderAvailabilityStatus.OFFLINE
                } else {
                    ProviderAvailabilityStatus.NOT_TESTED
                }
                val detail = if (!isOnline) {
                    "Firebase AI Logic configured, but device is currently offline. Local No-Key features remain active."
                } else {
                    "Firebase AI Logic configured (Gemini Developer API, App Check). Run live connection test to verify READY status."
                }
                ProviderAvailabilityEntry(
                    provider = ManagedStudioProvider.GEMINI,
                    status = status,
                    isFirebaseManaged = true,
                    requiresThirdPartyKey = false,
                    isExplicitlyEnabled = true,
                    hasVerifiedLiveConnection = false,
                    detailMessage = detail,
                    lastTestedAtEpochMs = null
                )
            }
        }
    }

    private fun buildThirdPartyEntry(
        provider: ManagedStudioProvider,
        isExplicitlyEnabled: Boolean,
        endpointUrl: String,
        lastOutcome: ProviderProbeOutcome?,
        testedAt: Long?
    ): ProviderAvailabilityEntry {
        if (!isExplicitlyEnabled) {
            return ProviderAvailabilityEntry(
                provider = provider,
                status = ProviderAvailabilityStatus.API_NOT_CONFIGURED,
                isFirebaseManaged = false,
                requiresThirdPartyKey = true,
                isExplicitlyEnabled = false,
                hasVerifiedLiveConnection = false,
                detailMessage = "API NOT CONFIGURED — Optional third-party provider. Not required for No-Key Development Mode.",
                lastTestedAtEpochMs = testedAt
            )
        }
        return when (lastOutcome) {
            is ProviderProbeOutcome.VerifiedReady -> ProviderAvailabilityEntry(
                provider = provider,
                status = ProviderAvailabilityStatus.READY,
                isFirebaseManaged = false,
                requiresThirdPartyKey = true,
                isExplicitlyEnabled = true,
                hasVerifiedLiveConnection = true,
                detailMessage = lastOutcome.detail,
                lastTestedAtEpochMs = testedAt,
                lastLatencyMs = lastOutcome.latencyMs
            )
            is ProviderProbeOutcome.Offline -> ProviderAvailabilityEntry(
                provider = provider,
                status = ProviderAvailabilityStatus.OFFLINE,
                isFirebaseManaged = false,
                requiresThirdPartyKey = true,
                isExplicitlyEnabled = true,
                hasVerifiedLiveConnection = false,
                detailMessage = lastOutcome.reason,
                lastTestedAtEpochMs = testedAt,
                lastError = lastOutcome.reason
            )
            is ProviderProbeOutcome.Failed -> ProviderAvailabilityEntry(
                provider = provider,
                status = ProviderAvailabilityStatus.CONNECTION_FAILED,
                isFirebaseManaged = false,
                requiresThirdPartyKey = true,
                isExplicitlyEnabled = true,
                hasVerifiedLiveConnection = false,
                detailMessage = lastOutcome.error,
                lastTestedAtEpochMs = testedAt,
                lastLatencyMs = lastOutcome.latencyMs,
                lastError = lastOutcome.error
            )
            is ProviderProbeOutcome.ApiNotConfigured, null -> ProviderAvailabilityEntry(
                provider = provider,
                status = ProviderAvailabilityStatus.NOT_TESTED,
                isFirebaseManaged = false,
                requiresThirdPartyKey = true,
                isExplicitlyEnabled = true,
                hasVerifiedLiveConnection = false,
                detailMessage = "Opt-in Keystore credentials saved ($endpointUrl). Run live connection test to verify READY status.",
                lastTestedAtEpochMs = testedAt
            )
        }
    }
}
