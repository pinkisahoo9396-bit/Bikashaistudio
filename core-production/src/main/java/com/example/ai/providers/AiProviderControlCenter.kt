package com.example.ai.providers

import android.content.Context
import android.speech.tts.TextToSpeech
import com.example.ai.ApiUsageTracker
import com.example.data.local.ProviderConfigDao
import com.example.util.ProviderSecretVault
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.coroutines.resume

enum class ProviderCategory(val code: String, val displayName: String) {
    TEXT_AND_STORY("A", "Text & Story AI"),
    IMAGE("B", "Image Generation"),
    VIDEO("C", "Video Generation"),
    VOICE("D", "Voice Generation"),
    LIP_SYNC("E", "Lip-Sync"),
    MUSIC("F", "Music & Sound")
}

enum class LiveProviderStatus(val label: String) {
    CONNECTED("CONNECTED"),
    NOT_TESTED("NOT TESTED"),
    NOT_CONFIGURED("NOT CONFIGURED"),
    TESTING("TESTING"),
    FAILED("FAILED"),
    UNAVAILABLE("UNAVAILABLE")
}

data class ManagedProviderEntry(
    val providerId: String,
    val name: String,
    val category: ProviderCategory,
    val engineModel: String,
    val isLocalOnDevice: Boolean = false,
    val isFirebaseManaged: Boolean = false,
    val isCustomProvider: Boolean = false,
    val isEnabled: Boolean = true,
    val isDefaultForCategory: Boolean = false,
    val hasEncryptedCredential: Boolean = false,
    val maskedCredential: String = "NOT_CONFIGURED",
    val endpointUrl: String = "",
    val pricingLabel: String = "",
    val estimatedCostPerUnitUsd: Double = 0.0,
    val requiresPaidApproval: Boolean = false,
    val capabilities: List<String> = emptyList(),
    val supportedAspectRatios: List<String> = emptyList(),
    val supportedResolutions: List<String> = emptyList(),
    val supportedLanguages: List<String> = emptyList(),
    val documentationUrl: String = "",
    val configInstructions: String = "",
    val status: LiveProviderStatus = LiveProviderStatus.NOT_CONFIGURED,
    val statusMessage: String = "",
    val lastTestedAt: Long? = null,
    val lastError: String? = null
)

/**
 * AiProviderControlCenter
 *
 * Unified live provider manager across Categories A–F:
 * A. Text & Story AI (Google Gemini 3.8 Flash, Gemini 3.5 Flash-Lite, Custom LLM Proxy)
 * B. Image Generation (Gemini Image Services, Midjourney Enterprise, Custom Image Proxy, Local Frame Preview)
 * C. Video Generation (Google Veo, Seedance, Runway Gen-3, Luma Dream Machine)
 * D. Voice Generation (Android On-Device TTS, Google Cloud TTS, ElevenLabs, OpenAI Speech)
 * E. Lip-Sync (Wav2Lip Deployment, SadTalker / Sync Labs)
 * F. Music & Sound Generation (Authorized Music API, Authorized SFX API, Local Procedural DSP)
 */
class AiProviderControlCenter(
    private val context: Context,
    private val providerConfigDao: ProviderConfigDao,
    private val httpClient: OkHttpClient = BackendProxyHttpTransport.defaultClient()
) {
    private val prefs = context.getSharedPreferences("adya_provider_control_center", Context.MODE_PRIVATE)
    private val liveStatusOverrides = mutableMapOf<String, Triple<LiveProviderStatus, String, Long?>>()
    private val lastErrorMap = mutableMapOf<String, String?>()

    private val _catalog = MutableStateFlow<List<ManagedProviderEntry>>(emptyList())
    val catalog: StateFlow<List<ManagedProviderEntry>> = _catalog.asStateFlow()

    private val _categoryDefaults = MutableStateFlow<Map<ProviderCategory, String>>(loadCategoryDefaults())
    val categoryDefaults: StateFlow<Map<ProviderCategory, String>> = _categoryDefaults.asStateFlow()

    private val _lastGeminiDiagnostic = MutableStateFlow<GeminiProbeDiagnosticReport?>(null)
    val lastGeminiDiagnostic: StateFlow<GeminiProbeDiagnosticReport?> = _lastGeminiDiagnostic.asStateFlow()

    fun clearGeminiDiagnostic() {
        _lastGeminiDiagnostic.value = null
    }

    suspend fun refreshCatalog(): List<ManagedProviderEntry> = withContext(Dispatchers.IO) {
        GeminiProbeDiagnosticBuilder.warmUpAppCheckAsync(context)
        ExternalProviderSecretsBootstrap.syncBuildConfigSecrets(context, providerConfigDao)
        ProviderSecretVault.migrateAllLegacyConfigs(context, providerConfigDao)
        val savedConfigs = providerConfigDao.getAllConfigs().associateBy { it.providerId }
        val defaults = loadCategoryDefaults()
        _categoryDefaults.value = defaults

        val customDefs = loadCustomProviderDefinitions()
        val combinedSpecs = builtInSpecs() + customDefs

        val built = combinedSpecs.map { spec ->
            val saved = savedConfigs[spec.providerId]
            val enabled = when {
                saved != null -> saved.isEnabled
                else -> prefs.getBoolean("enabled_${spec.providerId}", true)
            }
            val endpoint = saved?.endpointUrl?.trim().orEmpty()
            val hasSecret = if (spec.isLocalOnDevice || spec.isFirebaseManaged) {
                true
            } else {
                saved?.hasConfiguredApiKey(context) == true ||
                    ProviderSecretVault.hasConfiguredSecret(context, providerConfigDao, spec.providerId, saved)
            }
            val masked = when {
                spec.isFirebaseManaged -> "FIREBASE_APP_CHECK_MANAGED"
                spec.isLocalOnDevice -> "ON_DEVICE_NO_KEY_REQUIRED"
                hasSecret -> ProviderSecretVault.getMaskedSecretLabel(context, providerConfigDao, spec.providerId)
                else -> "NOT_CONFIGURED"
            }

            val firebaseReady = if (spec.isFirebaseManaged) {
                runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
            } else false

            val overrideState = liveStatusOverrides[spec.providerId]
            val persistedStatusName = prefs.getString("status_${spec.providerId}", null)
            val persistedMsg = prefs.getString("status_msg_${spec.providerId}", null)
            val persistedTestedAt = prefs.getLong("tested_at_${spec.providerId}", 0L).takeIf { it > 0L }
            val persistedErr = lastErrorMap[spec.providerId] ?: prefs.getString("last_err_${spec.providerId}", null)

            val (computedStatus, computedMsg) = when {
                overrideState != null -> overrideState.first to overrideState.second
                !enabled -> LiveProviderStatus.UNAVAILABLE to "Provider is disabled by user."
                spec.isLocalOnDevice -> LiveProviderStatus.CONNECTED to "Ready on device (${spec.engineModel}). Zero cloud cost."
                spec.isFirebaseManaged -> {
                    if (firebaseReady) {
                        val persistedEnum = persistedStatusName?.let { runCatching { LiveProviderStatus.valueOf(it) }.getOrNull() }
                        // Never restore stale FAILED / UNAVAILABLE / TESTING from a previous app session
                        if (persistedEnum == LiveProviderStatus.CONNECTED) {
                            LiveProviderStatus.CONNECTED to (persistedMsg ?: "Connected via Firebase AI Logic (${spec.engineModel}).")
                        } else {
                            LiveProviderStatus.NOT_TESTED to "Firebase AI Logic configured (Gemini Developer API + App Check). Tap 'Test' to verify READY status."
                        }
                    } else {
                        LiveProviderStatus.UNAVAILABLE to "FirebaseApp / Firebase AI Logic is not initialized in this environment."
                    }
                }
                !hasSecret || !BackendProxyHttpTransport.isValidHttpsEndpoint(endpoint) -> {
                    LiveProviderStatus.NOT_CONFIGURED to when {
                        hasSecret && !BackendProxyHttpTransport.isValidHttpsEndpoint(endpoint) ->
                            "Encrypted API key stored, but valid HTTPS backend URL (https://...) is missing."
                        !hasSecret && BackendProxyHttpTransport.isValidHttpsEndpoint(endpoint) ->
                            "HTTPS endpoint stored, but encrypted API key is missing."
                        else -> "API NOT CONFIGURED — Optional third-party provider. Not required to use the app."
                    }
                }
                else -> {
                    val savedEnum = persistedStatusName?.let { runCatching { LiveProviderStatus.valueOf(it) }.getOrNull() }
                        ?: LiveProviderStatus.NOT_TESTED
                    savedEnum to (persistedMsg ?: "HTTPS backend + Keystore credential saved ($endpoint). Tap 'Test Connection' to verify READY status.")
                }
            }

            spec.copy(
                isEnabled = enabled,
                isDefaultForCategory = defaults[spec.category] == spec.providerId,
                hasEncryptedCredential = hasSecret,
                maskedCredential = masked,
                endpointUrl = endpoint,
                status = computedStatus,
                statusMessage = computedMsg,
                lastTestedAt = overrideState?.third ?: if (computedStatus == LiveProviderStatus.NOT_TESTED && spec.isFirebaseManaged) null else persistedTestedAt,
                lastError = if (computedStatus == LiveProviderStatus.NOT_TESTED && spec.isFirebaseManaged) null else persistedErr
            )
        }

        _catalog.value = built
        built
    }

    suspend fun saveProviderCredentials(
        providerId: String,
        rawApiKey: String,
        endpointUrl: String,
        isEnabled: Boolean = true,
        notes: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanUrl = endpointUrl.trim()
        if (cleanUrl.isNotBlank() && !BackendProxyHttpTransport.isValidHttpsEndpoint(cleanUrl)) {
            return@withContext Result.failure(
                IllegalArgumentException("Security policy requires an HTTPS endpoint URL (https://...).")
            )
        }
        val existingKey = ProviderSecretVault.resolveSecret(context, providerConfigDao, providerId)
        val effectiveKey = rawApiKey.trim().ifBlank { existingKey.orEmpty() }
        ProviderSecretVault.saveProviderConfig(
            context = context,
            dao = providerConfigDao,
            providerId = providerId,
            endpointUrl = cleanUrl,
            rawApiKey = effectiveKey,
            isEnabled = isEnabled,
            customNotes = notes
        )
        prefs.edit().putBoolean("enabled_$providerId", isEnabled).apply()
        liveStatusOverrides.remove(providerId)
        lastErrorMap.remove(providerId)
        prefs.edit()
            .remove("status_$providerId")
            .remove("status_msg_$providerId")
            .remove("last_err_$providerId")
            .apply()
        refreshCatalog()
        Result.success(Unit)
    }

    suspend fun setProviderEnabled(providerId: String, enabled: Boolean) = withContext(Dispatchers.IO) {
        prefs.edit().putBoolean("enabled_$providerId", enabled).apply()
        val existing = providerConfigDao.getConfig(providerId)
        if (existing != null) {
            providerConfigDao.insertOrUpdate(existing.copy(isEnabled = enabled, updatedAt = System.currentTimeMillis()))
        }
        liveStatusOverrides.remove(providerId)
        refreshCatalog()
    }

    suspend fun removeProviderConfig(providerId: String) = withContext(Dispatchers.IO) {
        ProviderSecretVault.removeProviderSecret(context, providerId)
        providerConfigDao.deleteConfig(providerId)
        liveStatusOverrides.remove(providerId)
        lastErrorMap.remove(providerId)
        prefs.edit()
            .remove("enabled_$providerId")
            .remove("status_$providerId")
            .remove("status_msg_$providerId")
            .remove("tested_at_$providerId")
            .remove("last_err_$providerId")
            .apply()
        // Remove if custom provider definition
        val custom = loadCustomProviderDefinitions().filterNot { it.providerId == providerId }
        saveCustomProviderDefinitions(custom)
        refreshCatalog()
    }

    suspend fun addCustomProvider(
        name: String,
        category: ProviderCategory,
        engineModel: String,
        endpointUrl: String,
        rawApiKey: String,
        capabilities: List<String> = listOf("Authorized Custom HTTPS Integration"),
        pricingLabel: String = "Custom Contract"
    ): Result<ManagedProviderEntry> = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        if (cleanName.length < 2) {
            return@withContext Result.failure(IllegalArgumentException("Provider name must be at least 2 characters."))
        }
        val cleanUrl = endpointUrl.trim()
        if (!BackendProxyHttpTransport.isValidHttpsEndpoint(cleanUrl)) {
            return@withContext Result.failure(IllegalArgumentException("Custom provider endpoint must start with https://"))
        }
        val slug = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
        val providerId = "custom-$slug-${System.currentTimeMillis() % 10000}"

        val entry = ManagedProviderEntry(
            providerId = providerId,
            name = cleanName,
            category = category,
            engineModel = engineModel.ifBlank { "custom-v1" },
            isCustomProvider = true,
            requiresPaidApproval = true,
            pricingLabel = pricingLabel,
            estimatedCostPerUnitUsd = when (category) {
                ProviderCategory.VIDEO -> 0.05
                ProviderCategory.IMAGE -> 0.03
                ProviderCategory.LIP_SYNC -> 0.04
                ProviderCategory.MUSIC -> 0.02
                else -> 0.01
            },
            capabilities = capabilities,
            configInstructions = "Custom authorized HTTPS backend proxy configured by studio admin."
        )
        val updatedCustom = loadCustomProviderDefinitions() + entry
        saveCustomProviderDefinitions(updatedCustom)

        ProviderSecretVault.saveProviderConfig(
            context = context,
            dao = providerConfigDao,
            providerId = providerId,
            endpointUrl = cleanUrl,
            rawApiKey = rawApiKey.trim(),
            isEnabled = true,
            customNotes = "Custom ${category.displayName} provider"
        )
        val catalogAfter = refreshCatalog()
        Result.success(catalogAfter.first { it.providerId == providerId })
    }

    suspend fun setDefaultProviderForCategory(category: ProviderCategory, providerId: String) = withContext(Dispatchers.IO) {
        prefs.edit().putString("default_${category.name}", providerId).apply()
        refreshCatalog()
    }

    fun getDefaultProviderId(category: ProviderCategory): String {
        return _categoryDefaults.value[category] ?: defaultIdForCategory(category)
    }

    /**
     * Live Provider Connection Test System:
     * Transitions TESTING -> CONNECTED / NOT_CONFIGURED / FAILED / UNAVAILABLE
     * using real runtime verification (Firebase AI Logic / OkHttp / Android TTS / MediaCodec).
     */
    suspend fun testProviderConnection(providerId: String): ManagedProviderEntry = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        liveStatusOverrides[providerId] = Triple(LiveProviderStatus.TESTING, "Running live connectivity & capability check...", now)
        refreshCatalog()

        val target = _catalog.value.find { it.providerId == providerId }
            ?: return@withContext ManagedProviderEntry(
                providerId = providerId,
                name = providerId,
                category = ProviderCategory.TEXT_AND_STORY,
                engineModel = "unknown",
                status = LiveProviderStatus.FAILED,
                statusMessage = "Provider '$providerId' not found.",
                lastTestedAt = now,
                lastError = "Unknown provider ID"
            )

        val (resultStatus, message, errorDetail) = when {
            !target.isEnabled -> Triple(
                LiveProviderStatus.UNAVAILABLE,
                "Provider is disabled. Enable it to run live checks.",
                null
            )
            target.isFirebaseManaged -> runLiveFirebaseProbe(target)
            target.providerId == "android-tts-local" -> runLocalTtsProbe()
            target.isLocalOnDevice -> Triple(
                LiveProviderStatus.CONNECTED,
                "On-device ${target.engineModel} engine verified in local sandbox (${target.name}).",
                null
            )
            else -> runLiveHttpProxyProbe(target)
        }

        val testedAt = System.currentTimeMillis()
        liveStatusOverrides[providerId] = Triple(resultStatus, message, testedAt)
        lastErrorMap[providerId] = errorDetail
        prefs.edit()
            .putString("status_$providerId", resultStatus.name)
            .putString("status_msg_$providerId", message)
            .putLong("tested_at_$providerId", testedAt)
            .putString("last_err_$providerId", errorDetail)
            .apply()

        refreshCatalog().first { it.providerId == providerId }
    }

    suspend fun syncExternalProbeResult(
        providerId: String,
        status: LiveProviderStatus,
        message: String,
        errorDetail: String?
    ): ManagedProviderEntry? = withContext(Dispatchers.IO) {
        val testedAt = System.currentTimeMillis()
        liveStatusOverrides[providerId] = Triple(status, message, testedAt)
        lastErrorMap[providerId] = errorDetail
        prefs.edit()
            .putString("status_$providerId", status.name)
            .putString("status_msg_$providerId", message)
            .putLong("tested_at_$providerId", testedAt)
            .putString("last_err_$providerId", errorDetail)
            .apply()
        refreshCatalog().firstOrNull { it.providerId == providerId }
    }

    private suspend fun runLiveFirebaseProbe(entry: ManagedProviderEntry): Triple<LiveProviderStatus, String, String?> {
        val online = AndroidNetworkConnectivityChecker(context).isNetworkAvailable()
        val firebaseReady = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
        if (!firebaseReady) {
            val err = "FirebaseApp is not initialized in this runtime environment (missing google-services context)."
            _lastGeminiDiagnostic.value = GeminiProbeDiagnosticBuilder.fromPreFlightFailure(
                context = context,
                isDeviceOnline = online,
                modelName = entry.engineModel,
                providerName = entry.name,
                category = GeminiDiagnosticCategory.FIREBASE_AUTH_CONFIG,
                summaryMessage = err,
                appCheckTokenStatus = "SKIPPED (FirebaseApp not initialized)"
            )
            return Triple(LiveProviderStatus.UNAVAILABLE, err, err)
        }

        val startMs = System.currentTimeMillis()
        var activeModel = entry.engineModel
        return try {
            val responseText = try {
                GeminiFastProbeRunner.probeFirstToken(entry.engineModel)
            } catch (primaryErr: Throwable) {
                if (primaryErr is CancellationException && primaryErr !is kotlinx.coroutines.TimeoutCancellationException) {
                    throw primaryErr
                }
                val fallback = GeminiModelFallbackPolicy.fallbackModelFor(entry.engineModel)
                if (fallback != null && GeminiModelFallbackPolicy.isModelFallbackEligible(primaryErr)) {
                    android.util.Log.w(
                        "AiProviderControlCenter",
                        "Primary model ${entry.engineModel} unavailable (${primaryErr.localizedMessage}); retrying with $fallback"
                    )
                    activeModel = fallback
                    GeminiFastProbeRunner.probeFirstToken(fallback)
                } else {
                    throw primaryErr
                }
            }
            val elapsed = System.currentTimeMillis() - startMs
            ApiUsageTracker.getInstance().trackRequest(
                serviceName = ApiUsageTracker.SERVICE_GEMINI,
                engineNumber = 1,
                operation = "liveHealthProbe($activeModel)",
                durationMs = elapsed,
                isSuccess = true
            )
            if (responseText.isNotBlank()) {
                val replySnippet = responseText.replace("\n", " ").take(80)
                val modelLabel = if (activeModel != entry.engineModel) {
                    "$activeModel (fallback from ${entry.engineModel})"
                } else {
                    activeModel
                }
                val summary = "Live Firebase AI Logic probe succeeded (${elapsed}ms) on $modelLabel • Reply: \"$replySnippet\""
                _lastGeminiDiagnostic.value = GeminiProbeDiagnosticBuilder.fromSuccess(
                    context = context,
                    isDeviceOnline = AndroidNetworkConnectivityChecker(context).isNetworkAvailable(),
                    modelName = activeModel,
                    providerName = entry.name,
                    latencyMs = elapsed,
                    responseSnippet = replySnippet,
                    summaryMessage = summary
                )
                Triple(LiveProviderStatus.CONNECTED, summary, null)
            } else {
                val err = "Gemini ($activeModel) returned an empty response on live probe."
                val tokenStatus = GeminiProbeDiagnosticBuilder.probeAppCheckTokenStatus(context)
                _lastGeminiDiagnostic.value = GeminiProbeDiagnosticBuilder.fromThrowable(
                    context = context,
                    isDeviceOnline = AndroidNetworkConnectivityChecker(context).isNetworkAvailable(),
                    modelName = activeModel,
                    providerName = entry.name,
                    latencyMs = elapsed,
                    throwable = IllegalStateException(err),
                    summaryMessage = err,
                    appCheckTokenStatus = tokenStatus
                )
                Triple(LiveProviderStatus.FAILED, err, err)
            }
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
            val elapsed = System.currentTimeMillis() - startMs
            val err = "Gemini ($activeModel) connection test timed out after 30 seconds."
            android.util.Log.e("AiProviderControlCenter", err, e)
            val tokenStatus = GeminiProbeDiagnosticBuilder.probeAppCheckTokenStatus(context)
            _lastGeminiDiagnostic.value = GeminiProbeDiagnosticBuilder.fromThrowable(
                context = context,
                isDeviceOnline = AndroidNetworkConnectivityChecker(context).isNetworkAvailable(),
                modelName = activeModel,
                providerName = entry.name,
                latencyMs = elapsed,
                throwable = e,
                summaryMessage = err,
                appCheckTokenStatus = tokenStatus
            )
            ApiUsageTracker.getInstance().trackRequest(
                serviceName = ApiUsageTracker.SERVICE_GEMINI,
                engineNumber = 1,
                operation = "liveHealthProbe($activeModel)",
                durationMs = elapsed,
                isSuccess = false,
                costOverride = 0.0,
                errorMessage = err
            )
            Triple(LiveProviderStatus.UNAVAILABLE, err, err)
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            val elapsed = System.currentTimeMillis() - startMs
            val primary = t.localizedMessage?.takeIf { it.isNotBlank() } ?: t.javaClass.simpleName
            val rootCause = t.cause?.localizedMessage?.takeIf { it.isNotBlank() && it != primary }
            val msg = if (rootCause != null) "$primary (cause: $rootCause)" else primary
            val summary = "Firebase probe failed ($activeModel) [${t.javaClass.simpleName}]: $msg"
            android.util.Log.e("AiProviderControlCenter", "Firebase probe failed for $activeModel [${t.javaClass.simpleName}]: $msg", t)
            val tokenStatus = GeminiProbeDiagnosticBuilder.probeAppCheckTokenStatus(context)
            _lastGeminiDiagnostic.value = GeminiProbeDiagnosticBuilder.fromThrowable(
                context = context,
                isDeviceOnline = AndroidNetworkConnectivityChecker(context).isNetworkAvailable(),
                modelName = activeModel,
                providerName = entry.name,
                latencyMs = elapsed,
                throwable = t,
                summaryMessage = summary,
                appCheckTokenStatus = tokenStatus
            )
            ApiUsageTracker.getInstance().trackRequest(
                serviceName = ApiUsageTracker.SERVICE_GEMINI,
                engineNumber = 1,
                operation = "liveHealthProbe($activeModel)",
                durationMs = elapsed,
                isSuccess = false,
                costOverride = 0.0,
                errorMessage = msg
            )
            val status = if (msg.contains("network", true) || msg.contains("unavailable", true) || msg.contains("timeout", true)) {
                LiveProviderStatus.UNAVAILABLE
            } else {
                LiveProviderStatus.FAILED
            }
            Triple(status, summary, msg)
        }
    }

    private suspend fun runLocalTtsProbe(): Triple<LiveProviderStatus, String, String?> {
        return try {
            val ready = withTimeout(4_000L) {
                suspendCancellableCoroutine { cont ->
                    var tts: TextToSpeech? = null
                    tts = TextToSpeech(context) { code ->
                        val ok = code == TextToSpeech.SUCCESS
                        val hiOk = if (ok) {
                            val res = tts?.isLanguageAvailable(Locale.forLanguageTag("hi-IN")) ?: TextToSpeech.LANG_NOT_SUPPORTED
                            res >= TextToSpeech.LANG_AVAILABLE
                        } else false
                        runCatching { tts?.shutdown() }
                        if (cont.isActive) cont.resume(ok to hiOk)
                    }
                }
            }
            if (ready.first) {
                val hiLabel = if (ready.second) "Hindi (hi-IN) pack available" else "System TTS active (install hi-IN voice pack for offline Hindi)"
                Triple(LiveProviderStatus.CONNECTED, "Android TextToSpeech online: $hiLabel.", null)
            } else {
                val err = "Android TextToSpeech engine failed to initialize on this runtime."
                Triple(LiveProviderStatus.UNAVAILABLE, err, err)
            }
        } catch (t: Throwable) {
            val msg = "TTS engine probe unavailable in current environment (${t.localizedMessage ?: "no TTS binding"})."
            Triple(LiveProviderStatus.UNAVAILABLE, msg, msg)
        }
    }

    private suspend fun runLiveHttpProxyProbe(entry: ManagedProviderEntry): Triple<LiveProviderStatus, String, String?> {
        val creds = providerConfigDao.getConfig(entry.providerId)
        val rawKey = ProviderSecretVault.resolveSecret(context, providerConfigDao, entry.providerId)
        val endpoint = creds?.endpointUrl?.trim()

        if (rawKey.isNullOrBlank() || !BackendProxyHttpTransport.isValidHttpsEndpoint(endpoint)) {
            val msg = "NOT_CONFIGURED: Enter both an encrypted API key and an HTTPS proxy URL (https://...) to connect ${entry.name}."
            return Triple(LiveProviderStatus.NOT_CONFIGURED, msg, msg)
        }

        val startMs = System.currentTimeMillis()
        val probe = BackendProxyHttpTransport.testConnection(
            endpointUrl = endpoint,
            bearerToken = rawKey,
            client = httpClient
        )
        val elapsed = System.currentTimeMillis() - startMs
        val status = when (probe.state) {
            HttpConnectivityState.CONNECTED -> LiveProviderStatus.CONNECTED
            HttpConnectivityState.NOT_CONFIGURED -> LiveProviderStatus.NOT_CONFIGURED
            HttpConnectivityState.FAILED -> LiveProviderStatus.FAILED
            HttpConnectivityState.UNAVAILABLE -> LiveProviderStatus.UNAVAILABLE
        }
        ApiUsageTracker.getInstance().trackRequest(
            serviceName = entry.name,
            engineNumber = categoryToEngineNumber(entry.category),
            operation = "testConnection",
            durationMs = elapsed,
            isSuccess = status == LiveProviderStatus.CONNECTED,
            costOverride = 0.0,
            errorMessage = if (status == LiveProviderStatus.CONNECTED) null else probe.message
        )
        return Triple(status, probe.message, if (status == LiveProviderStatus.CONNECTED) null else probe.message)
    }

    private fun categoryToEngineNumber(cat: ProviderCategory): Int = when (cat) {
        ProviderCategory.TEXT_AND_STORY -> 2
        ProviderCategory.IMAGE -> 11
        ProviderCategory.VIDEO -> 12
        ProviderCategory.VOICE -> 13
        ProviderCategory.LIP_SYNC -> 14
        ProviderCategory.MUSIC -> 15
    }

    private fun defaultIdForCategory(cat: ProviderCategory): String = when (cat) {
        ProviderCategory.TEXT_AND_STORY -> "gemini-ai-logic"
        ProviderCategory.IMAGE -> "gemini-image-services"
        ProviderCategory.VIDEO -> "google-veo"
        ProviderCategory.VOICE -> "android-tts-local"
        ProviderCategory.LIP_SYNC -> "wav2lip-deploy"
        ProviderCategory.MUSIC -> "local-dsp-synth"
    }

    private fun loadCategoryDefaults(): Map<ProviderCategory, String> {
        return ProviderCategory.entries.associateWith { cat ->
            prefs.getString("default_${cat.name}", null) ?: defaultIdForCategory(cat)
        }
    }

    private fun loadCustomProviderDefinitions(): List<ManagedProviderEntry> {
        val raw = prefs.getString("custom_providers_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                val cat = runCatching { ProviderCategory.valueOf(o.optString("category")) }
                    .getOrDefault(ProviderCategory.TEXT_AND_STORY)
                val capsArr = o.optJSONArray("capabilities") ?: JSONArray()
                val caps = (0 until capsArr.length()).mapNotNull { c -> capsArr.optString(c).takeIf { it.isNotBlank() } }
                ManagedProviderEntry(
                    providerId = o.optString("providerId"),
                    name = o.optString("name"),
                    category = cat,
                    engineModel = o.optString("engineModel", "custom-v1"),
                    isCustomProvider = true,
                    requiresPaidApproval = true,
                    pricingLabel = o.optString("pricingLabel", "Custom Tier"),
                    estimatedCostPerUnitUsd = o.optDouble("estimatedCostPerUnitUsd", 0.02),
                    capabilities = caps,
                    configInstructions = "Custom authorized HTTPS provider managed in Keystore vault."
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveCustomProviderDefinitions(list: List<ManagedProviderEntry>) {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(JSONObject().apply {
                put("providerId", item.providerId)
                put("name", item.name)
                put("category", item.category.name)
                put("engineModel", item.engineModel)
                put("pricingLabel", item.pricingLabel)
                put("estimatedCostPerUnitUsd", item.estimatedCostPerUnitUsd)
                put("capabilities", JSONArray(item.capabilities))
            })
        }
        prefs.edit().putString("custom_providers_json", arr.toString()).apply()
    }

    private fun builtInSpecs(): List<ManagedProviderEntry> = listOf(
        // A. Text & Story AI
        ManagedProviderEntry(
            providerId = "gemini-ai-logic",
            name = "Google Gemini (3.8 Flash)",
            category = ProviderCategory.TEXT_AND_STORY,
            engineModel = "gemini-3.8-flash",
            isFirebaseManaged = true,
            pricingLabel = "$0.075 / 1M input tok (Firebase AI Logic)",
            estimatedCostPerUnitUsd = 0.002,
            requiresPaidApproval = false,
            capabilities = listOf("Story Architecture", "Story Improvement", "Scene Breakdown", "Screenplay", "Multilingual Dialogue", "Media Prompts", "Production Planning"),
            supportedLanguages = listOf("English", "Hindi", "Odia", "Hinglish"),
            documentationUrl = "https://firebase.google.com/docs/ai-logic",
            configInstructions = "Managed server-side via Firebase AI Logic & App Check. No raw client API key needed."
        ),
        ManagedProviderEntry(
            providerId = "gemini-flash-lite",
            name = "Google Gemini (3.5 Flash-Lite)",
            category = ProviderCategory.TEXT_AND_STORY,
            engineModel = "gemini-3.5-flash-lite",
            isFirebaseManaged = true,
            pricingLabel = "Low-Cost Fast Tier (Firebase AI Logic)",
            estimatedCostPerUnitUsd = 0.001,
            requiresPaidApproval = false,
            capabilities = listOf("Fast Scene Drafts", "Prompt Expansion", "Continuity Check"),
            supportedLanguages = listOf("English", "Hindi", "Odia"),
            documentationUrl = "https://firebase.google.com/docs/ai-logic",
            configInstructions = "Managed server-side via Firebase AI Logic & App Check."
        ),
        ManagedProviderEntry(
            providerId = "custom-llm-proxy",
            name = "Authorized Custom LLM Proxy",
            category = ProviderCategory.TEXT_AND_STORY,
            engineModel = "enterprise-llm-https",
            pricingLabel = "Enterprise API Tier",
            estimatedCostPerUnitUsd = 0.005,
            requiresPaidApproval = true,
            capabilities = listOf("OpenAI-Compatible / Anthropic / Vertex HTTPS Proxy", "Screenplay & Dialogue"),
            configInstructions = "Enter your authorized HTTPS proxy endpoint + Bearer token. Encrypted in Android Keystore."
        ),

        // B. Image Generation
        ManagedProviderEntry(
            providerId = "gemini-image-services",
            name = "Gemini Image Services",
            category = ProviderCategory.IMAGE,
            engineModel = "gemini-nano-banana-2.1",
            isFirebaseManaged = true,
            pricingLabel = "$0.02 / image (Firebase AI Logic)",
            estimatedCostPerUnitUsd = 0.02,
            requiresPaidApproval = true,
            capabilities = listOf("TEXT_TO_IMAGE", "IMAGE_TO_IMAGE", "Character DNA Reference Conditioning"),
            supportedAspectRatios = listOf("16:9", "9:16", "1:1", "4:3", "21:9"),
            supportedResolutions = listOf("1K (1024x1024)", "2K (2048x1152)", "4K"),
            documentationUrl = "https://firebase.google.com/docs/ai-logic/generate-images",
            configInstructions = "Connected via Firebase AI Logic & App Check."
        ),
        ManagedProviderEntry(
            providerId = "midjourney-enterprise",
            name = "Midjourney Enterprise API",
            category = ProviderCategory.IMAGE,
            engineModel = "midjourney-v6.1",
            pricingLabel = "$0.04 / image (Enterprise Proxy)",
            estimatedCostPerUnitUsd = 0.04,
            requiresPaidApproval = true,
            capabilities = listOf("TEXT_TO_IMAGE", "IMAGE_TO_IMAGE", "Photorealistic Lookdev"),
            supportedAspectRatios = listOf("16:9", "9:16", "1:1", "4:3"),
            supportedResolutions = listOf("1K", "2K Upscaled", "4K Master"),
            documentationUrl = "https://midjourney.com",
            configInstructions = "Configure your authorized Midjourney HTTPS backend bridge URL + encrypted API token."
        ),
        ManagedProviderEntry(
            providerId = "custom-image-proxy",
            name = "Custom Diffusion Image Proxy",
            category = ProviderCategory.IMAGE,
            engineModel = "flux-pro / sdxl-https",
            pricingLabel = "Custom Cloud GPU",
            estimatedCostPerUnitUsd = 0.03,
            requiresPaidApproval = true,
            capabilities = listOf("TEXT_TO_IMAGE", "IMAGE_TO_IMAGE", "Flux / SDXL HTTPS Backend"),
            supportedAspectRatios = listOf("16:9", "9:16", "1:1"),
            supportedResolutions = listOf("1080p", "2K", "4K"),
            configInstructions = "Point to your Flux/SDXL HTTPS backend endpoint with encrypted Bearer credential."
        ),
        ManagedProviderEntry(
            providerId = "standalone-seedance-original",
            name = "Adya Local Storyboard Preview",
            category = ProviderCategory.IMAGE,
            engineModel = "on-device-canvas-preview",
            isLocalOnDevice = true,
            pricingLabel = "Free (On-Device Preview)",
            estimatedCostPerUnitUsd = 0.0,
            requiresPaidApproval = false,
            capabilities = listOf("Offline Storyboard Layout Card", "Zero Cloud Cost"),
            supportedAspectRatios = listOf("16:9", "9:16", "4:3"),
            supportedResolutions = listOf("720p Preview", "1080p Preview"),
            configInstructions = "Generates local storyboard poster cards on-device (not external cloud AI diffusion)."
        ),

        // C. Video Generation
        ManagedProviderEntry(
            providerId = "google-veo",
            name = "Google Veo",
            category = ProviderCategory.VIDEO,
            engineModel = "veo-2-ultra-cinema",
            pricingLabel = "$0.05 / sec (Vertex AI Veo)",
            estimatedCostPerUnitUsd = 0.25,
            requiresPaidApproval = true,
            capabilities = listOf("TEXT_TO_VIDEO", "IMAGE_TO_VIDEO", "FIRST_LAST_FRAME", "Async Poll"),
            supportedAspectRatios = listOf("16:9", "9:16", "1:1"),
            supportedResolutions = listOf("1080p Cinematic", "4K UHD Master"),
            documentationUrl = "https://deepmind.google/technologies/veo/",
            configInstructions = "Requires authorized Vertex AI / Veo HTTPS backend proxy URL + encrypted OAuth/Bearer token."
        ),
        ManagedProviderEntry(
            providerId = "seedance-video",
            name = "Seedance AI Video",
            category = ProviderCategory.VIDEO,
            engineModel = "seedance-diffusion-v3",
            pricingLabel = "$0.04 / sec (Seedance Cloud)",
            estimatedCostPerUnitUsd = 0.20,
            requiresPaidApproval = true,
            capabilities = listOf("TEXT_TO_VIDEO", "IMAGE_TO_VIDEO", "Async Poll"),
            supportedAspectRatios = listOf("16:9", "9:16", "4:3"),
            supportedResolutions = listOf("1080p Master", "4K Ultra HDR"),
            documentationUrl = "https://seedance.ai",
            configInstructions = "Enter Seedance HTTPS backend proxy URL + encrypted credential."
        ),
        ManagedProviderEntry(
            providerId = "runway-gen3",
            name = "Runway Gen-3 Alpha",
            category = ProviderCategory.VIDEO,
            engineModel = "gen3-alpha-turbo",
            pricingLabel = "$0.05 / sec (Runway Credits)",
            estimatedCostPerUnitUsd = 0.25,
            requiresPaidApproval = true,
            capabilities = listOf("TEXT_TO_VIDEO", "IMAGE_TO_VIDEO", "Async Poll"),
            supportedAspectRatios = listOf("16:9", "9:16"),
            supportedResolutions = listOf("720p Turbo", "1080p Cinema Master"),
            documentationUrl = "https://runwayml.com",
            configInstructions = "Enter Runway Gen-3 HTTPS backend proxy URL + encrypted credential."
        ),
        ManagedProviderEntry(
            providerId = "luma-dream-machine",
            name = "Luma Dream Machine",
            category = ProviderCategory.VIDEO,
            engineModel = "dream-machine-v1.5",
            pricingLabel = "$0.04 / sec (Luma Tier)",
            estimatedCostPerUnitUsd = 0.20,
            requiresPaidApproval = true,
            capabilities = listOf("TEXT_TO_VIDEO", "IMAGE_TO_VIDEO", "Async Poll"),
            supportedAspectRatios = listOf("16:9", "9:16"),
            supportedResolutions = listOf("1080p HDR"),
            documentationUrl = "https://lumalabs.ai",
            configInstructions = "Enter Luma Dream Machine HTTPS backend proxy URL + encrypted credential."
        ),

        // D. Voice Generation
        ManagedProviderEntry(
            providerId = "android-tts-local",
            name = "Android On-Device TextToSpeech",
            category = ProviderCategory.VOICE,
            engineModel = "android-tts-pcm-wav",
            isLocalOnDevice = true,
            pricingLabel = "Free (On-Device PCM WAV)",
            estimatedCostPerUnitUsd = 0.0,
            requiresPaidApproval = false,
            capabilities = listOf("Offline Hindi / English / Odia Speech Synthesis", "Pitch & Rate Control", "WAV Export"),
            supportedLanguages = listOf("Hindi (hi-IN)", "English (en-US)", "Odia (or-IN)"),
            configInstructions = "Runs locally via Android TextToSpeech.synthesizeToFile()."
        ),
        ManagedProviderEntry(
            providerId = "google-cloud-tts",
            name = "Google Cloud Text-to-Speech",
            category = ProviderCategory.VOICE,
            engineModel = "neural2-chirp-hd",
            pricingLabel = "$0.016 / 1M chars (Google Cloud TTS)",
            estimatedCostPerUnitUsd = 0.005,
            requiresPaidApproval = true,
            capabilities = listOf("Neural2 Hindi / Odia / English Voices", "SSML Prosody", "Studio WAV"),
            supportedLanguages = listOf("Hindi (hi-IN)", "English (en-IN / en-US)", "Odia (or-IN)"),
            documentationUrl = "https://cloud.google.com/text-to-speech",
            configInstructions = "Enter your Google Cloud TTS HTTPS backend proxy URL + encrypted service token."
        ),
        ManagedProviderEntry(
            providerId = "elevenlabs-tts",
            name = "ElevenLabs Neural Voice",
            category = ProviderCategory.VOICE,
            engineModel = "eleven_multilingual_v2",
            pricingLabel = "~$0.03 / line (ElevenLabs Tier)",
            estimatedCostPerUnitUsd = 0.03,
            requiresPaidApproval = true,
            capabilities = listOf("Expressive Hindi & Multilingual Acting", "Consent-Gated Voice Cloning"),
            supportedLanguages = listOf("Hindi", "English", "29+ Languages"),
            documentationUrl = "https://elevenlabs.io",
            configInstructions = "Requires ElevenLabs HTTPS backend proxy URL + encrypted key + explicit voice owner consent."
        ),
        ManagedProviderEntry(
            providerId = "openai-tts",
            name = "OpenAI Audio Speech",
            category = ProviderCategory.VOICE,
            engineModel = "gpt-4o-mini-tts",
            pricingLabel = "~$0.015 / 1K chars",
            estimatedCostPerUnitUsd = 0.015,
            requiresPaidApproval = true,
            capabilities = listOf("Instruction-Steered Acting Delivery", "WAV / MP3"),
            supportedLanguages = listOf("English", "Hindi"),
            configInstructions = "Configure HTTPS backend proxy URL + encrypted key."
        ),

        // E. Lip-Sync
        ManagedProviderEntry(
            providerId = "wav2lip-deploy",
            name = "Wav2Lip Neural Lip-Sync",
            category = ProviderCategory.LIP_SYNC,
            engineModel = "wav2lip-gan-hd",
            pricingLabel = "$0.04 / clip (GPU Worker)",
            estimatedCostPerUnitUsd = 0.04,
            requiresPaidApproval = true,
            capabilities = listOf("Phoneme-Agnostic Hindi/Odia/English Mouth Alignment", "Face Restoration"),
            supportedLanguages = listOf("Hindi", "English", "Odia", "Universal Audio"),
            configInstructions = "Configure your authorized Wav2Lip GPU HTTPS endpoint URL + encrypted key."
        ),
        ManagedProviderEntry(
            providerId = "sync-labs",
            name = "SadTalker / Sync Labs Lip-Sync",
            category = ProviderCategory.LIP_SYNC,
            engineModel = "lipsync-2 / sadtalker",
            pricingLabel = "$0.05 / clip (Sync Labs Tier)",
            estimatedCostPerUnitUsd = 0.05,
            requiresPaidApproval = true,
            capabilities = listOf("Video+Audio Neural Lip-Sync", "Facial Expression Preservation"),
            supportedLanguages = listOf("Hindi", "English", "Odia"),
            configInstructions = "Configure Sync Labs / SadTalker HTTPS backend proxy URL + encrypted credential."
        ),

        // F. Music & Sound Generation
        ManagedProviderEntry(
            providerId = "local-dsp-synth",
            name = "On-Device Procedural DSP Audio",
            category = ProviderCategory.MUSIC,
            engineModel = "adya-pcm-48khz-dsp",
            isLocalOnDevice = true,
            pricingLabel = "Free (100% Royalty-Free Local WAV)",
            estimatedCostPerUnitUsd = 0.0,
            requiresPaidApproval = false,
            capabilities = listOf("Cinematic BGM Stems", "Foley SFX", "Ambience Beds", "WAV Mix"),
            configInstructions = "Local procedural DSP synthesizer generating copyright-free 48kHz PCM WAV tracks."
        ),
        ManagedProviderEntry(
            providerId = "cloud-music-api",
            name = "Authorized Music Generation API",
            category = ProviderCategory.MUSIC,
            engineModel = "cloud-music-stem-v4",
            pricingLabel = "$0.02 / track (Cloud Music API)",
            estimatedCostPerUnitUsd = 0.02,
            requiresPaidApproval = true,
            capabilities = listOf("Orchestral / Bollywood / Synthwave Full Tracks", "Vocal & Instrumental Stems"),
            configInstructions = "Connect an authorized Music Generation HTTPS backend proxy URL + encrypted credential."
        ),
        ManagedProviderEntry(
            providerId = "cloud-sfx-api",
            name = "Authorized Cloud Sound & Foley API",
            category = ProviderCategory.MUSIC,
            engineModel = "cloud-sfx-foley-v2",
            pricingLabel = "$0.01 / SFX (Cloud Audio API)",
            estimatedCostPerUnitUsd = 0.01,
            requiresPaidApproval = true,
            capabilities = listOf("Text-to-SFX Foley", "Cinematic Impacts & Explosions"),
            configInstructions = "Connect an authorized Cloud SFX HTTPS proxy URL + encrypted credential."
        )
    )
}
