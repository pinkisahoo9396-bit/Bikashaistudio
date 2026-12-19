package com.example.engines

import android.content.Context
import android.media.MediaCodecList
import com.example.security.EncryptedSecretManager
import com.google.firebase.FirebaseApp

/**
 * Runtime readiness state for a cinematic engine's underlying provider binding.
 */
enum class EngineProviderStatus(val label: String) {
    READY("READY"),
    LOCAL_FALLBACK("LOCAL_ONLY"),
    API_NOT_CONFIGURED("API_NOT_CONFIGURED")
}

/**
 * Declarative binding metadata connecting a DI-managed [CinemaEngineContract]
 * to its concrete runtime AI/hardware provider.
 */
data class EngineProviderBinding(
    val providerId: String,
    val providerName: String,
    val modelOrBackend: String,
    val requiresCloudAccess: Boolean,
    val requiresExternalProxy: Boolean
)

/**
 * Typed execution outcome reported by [CinemaEngineProviderInterface] so callers can inspect
 * whether an engine executed locally, dispatched to a configured backend, or was blocked due to
 * missing API configuration — without ever fabricating fake API responses.
 */
sealed interface ProviderExecutionOutcome {
    data object NotExecuted : ProviderExecutionOutcome
    data class Dispatched(val providerId: String, val formattedPayload: String, val detail: String) : ProviderExecutionOutcome
    data class LocalOnly(val providerId: String, val formattedPayload: String, val detail: String) : ProviderExecutionOutcome
    data class Blocked(val statusCode: String, val providerId: String, val reason: String) : ProviderExecutionOutcome
}

/**
 * Structured exception surfaced by [ErrorHandlingBackendStub] when an engine's required
 * cloud or external proxy backend is not configured. Ensures callers receive an explicit
 * error rather than fabricated AI output or simulated `delay()` behavior.
 */
class BackendNotConfiguredException(
    val engineNumber: Int,
    val providerId: String,
    val statusCode: String = EngineProviderStatus.API_NOT_CONFIGURED.label,
    message: String
) : IllegalStateException(message)

/**
 * Structured receipt returned when [CinemaBackendGateway.dispatch] succeeds against a
 * verified ready or local-fallback provider path.
 */
data class BackendDispatchReceipt(
    val engineNumber: Int,
    val providerId: String,
    val status: EngineProviderStatus,
    val formattedPayload: String,
    val diagnostic: String
)

/**
 * Structured backend integration contract injected into refactored engine adapters so real
 * remote provider clients can be plugged in without modifying engine lifecycle contracts.
 */
interface CinemaBackendGateway {
    suspend fun dispatch(
        engineNumber: Int,
        binding: EngineProviderBinding,
        formattedPayload: String,
        status: EngineProviderStatus,
        diagnostic: String
    ): Result<BackendDispatchReceipt>
}

/**
 * Default error-handling stub implementation of [CinemaBackendGateway].
 * Rejects unconfigured backends immediately with [BackendNotConfiguredException] (zero
 * simulated `delay()`, zero fabricated responses) and passes verified ready/local paths
 * through as typed [BackendDispatchReceipt] results.
 */
class ErrorHandlingBackendStub : CinemaBackendGateway {
    override suspend fun dispatch(
        engineNumber: Int,
        binding: EngineProviderBinding,
        formattedPayload: String,
        status: EngineProviderStatus,
        diagnostic: String
    ): Result<BackendDispatchReceipt> {
        if (status == EngineProviderStatus.API_NOT_CONFIGURED) {
            return Result.failure(
                BackendNotConfiguredException(
                    engineNumber = engineNumber,
                    providerId = binding.providerId,
                    statusCode = status.label,
                    message = "Engine #$engineNumber [${binding.providerName}] blocked (${status.label}): $diagnostic"
                )
            )
        }
        return Result.success(
            BackendDispatchReceipt(
                engineNumber = engineNumber,
                providerId = binding.providerId,
                status = status,
                formattedPayload = formattedPayload,
                diagnostic = diagnostic
            )
        )
    }
}

/**
 * Defined provider-readiness interface implemented by all refactored DI cinema engine adapters
 * (replacing the five legacy bodiless subclasses previously in `CinemaEnginesModule.kt`).
 */
interface CinemaEngineProviderInterface : CinemaEngineContract {
    val binding: EngineProviderBinding
    val lastProviderStatus: EngineProviderStatus
    val lastProviderDiagnostic: String
    val lastExecutionOutcome: ProviderExecutionOutcome

    /** Evaluates live runtime backend/SDK/hardware readiness with zero simulated delays. */
    fun probeProviderReadiness(): Pair<EngineProviderStatus, String>

    /**
     * Structured async backend dispatch hook backed by [CinemaBackendGateway].
     * Returns `Result.failure(BackendNotConfiguredException)` when unconfigured instead of
     * simulating delays or fabricating API responses.
     */
    suspend fun dispatchToBackend(task: String): Result<BackendDispatchReceipt>
}

/**
 * Unified [CinemaEngine] interface replacing the five legacy empty/placeholder engine
 * subclasses previously in `CinemaEnginesModule.kt`.
 *
 * Exposes live provider readiness, explicit [EngineState.ApiNotConfigured] status reporting,
 * and strict error-handling stubs ([executeStrictBackendTask] throwing [NotImplementedError],
 * [dispatchToBackend] returning [Result.failure] with [BackendNotConfiguredException]) with
 * zero hard-coded `delay()` calls.
 */
interface CinemaEngine : CinemaEngineProviderInterface {
    /**
     * Evaluates runtime provider readiness and returns [EngineState.ApiNotConfigured] when the
     * required backend/API is unavailable, or the active [EngineState] otherwise.
     */
    fun evaluateBackendState(): EngineState

    /**
     * Strict backend execution hook for future remote provider integration.
     * Immediately throws [NotImplementedError] when the backend is unconfigured instead of
     * simulating delays or returning fake outputs.
     */
    suspend fun executeStrictBackendTask(task: String): BackendDispatchReceipt
}

/**
 * Base provider-aware engine adapter implementing the unified [CinemaEngine] interface and
 * replacing bodiless DI engine subclasses. Verifies actual runtime provider readiness during
 * initialization and task execution without fabricating simulated AI output or artificial
 * `delay()` loops.
 */
abstract class ProviderBackedCinemaEngine(
    engineNumber: Int,
    engineName: String,
    category: String,
    override val binding: EngineProviderBinding,
    protected val appContext: Context? = null,
    protected val secretManager: EncryptedSecretManager? = null,
    protected val backendGateway: CinemaBackendGateway = ErrorHandlingBackendStub()
) : StandardCinemaEngine(engineNumber, engineName, category), CinemaEngine {

    @Volatile
    override var lastProviderStatus: EngineProviderStatus = EngineProviderStatus.API_NOT_CONFIGURED
        protected set

    @Volatile
    override var lastProviderDiagnostic: String = "Not initialized"
        protected set

    @Volatile
    override var lastExecutionOutcome: ProviderExecutionOutcome = ProviderExecutionOutcome.NotExecuted
        protected set

    protected abstract fun evaluateProviderReadiness(): Pair<EngineProviderStatus, String>

    protected abstract fun formatDomainTaskPayload(task: String): String

    override fun probeProviderReadiness(): Pair<EngineProviderStatus, String> {
        val probed = evaluateProviderReadiness()
        lastProviderStatus = probed.first
        lastProviderDiagnostic = probed.second
        return probed
    }

    override fun onInitialize() {
        super.onInitialize()
        val (status, diagnostic) = probeProviderReadiness()
        logInfo(
            "Provider binding [${binding.providerId} -> ${binding.modelOrBackend}] status=${status.label}: $diagnostic"
        )
    }

    override fun onExecuteTask(task: String): String {
        val sanitizedTask = task.trim()
        require(sanitizedTask.isNotEmpty()) {
            "Task payload for $engineName cannot be blank"
        }
        if (initializedAtEpochMs == 0L) {
            onInitialize()
        }
        val (status, diagnostic) = probeProviderReadiness()
        tasksProcessedCount += 1
        val formattedTask = formatDomainTaskPayload(sanitizedTask)
        return when (status) {
            EngineProviderStatus.READY -> {
                lastExecutionOutcome = ProviderExecutionOutcome.Dispatched(
                    providerId = binding.providerId,
                    formattedPayload = formattedTask,
                    detail = diagnostic
                )
                "$engineName [${binding.providerName} | READY] queued '$formattedTask' ($diagnostic)"
            }
            EngineProviderStatus.LOCAL_FALLBACK -> {
                lastExecutionOutcome = ProviderExecutionOutcome.LocalOnly(
                    providerId = binding.providerId,
                    formattedPayload = formattedTask,
                    detail = diagnostic
                )
                "$engineName [${binding.providerName} | LOCAL_ONLY] executed local pass for '$formattedTask' ($diagnostic)"
            }
            EngineProviderStatus.API_NOT_CONFIGURED -> {
                lastExecutionOutcome = ProviderExecutionOutcome.Blocked(
                    statusCode = EngineProviderStatus.API_NOT_CONFIGURED.label,
                    providerId = binding.providerId,
                    reason = diagnostic
                )
                "$engineName [${binding.providerName} | API_NOT_CONFIGURED] blocked '$formattedTask' — $diagnostic (no fake API response generated)"
            }
        }
    }

    override suspend fun dispatchToBackend(task: String): Result<BackendDispatchReceipt> {
        val sanitizedTask = task.trim()
        if (sanitizedTask.isEmpty()) {
            return Result.failure(
                IllegalArgumentException("Task payload for $engineName cannot be blank")
            )
        }
        if (initializedAtEpochMs == 0L) {
            onInitialize()
        }
        val (status, diagnostic) = probeProviderReadiness()
        val formattedTask = formatDomainTaskPayload(sanitizedTask)
        val result = backendGateway.dispatch(
            engineNumber = engineNumber,
            binding = binding,
            formattedPayload = formattedTask,
            status = status,
            diagnostic = diagnostic
        )
        result.fold(
            onSuccess = { receipt ->
                lastExecutionOutcome = if (receipt.status == EngineProviderStatus.READY) {
                    ProviderExecutionOutcome.Dispatched(
                        providerId = receipt.providerId,
                        formattedPayload = receipt.formattedPayload,
                        detail = receipt.diagnostic
                    )
                } else {
                    ProviderExecutionOutcome.LocalOnly(
                        providerId = receipt.providerId,
                        formattedPayload = receipt.formattedPayload,
                        detail = receipt.diagnostic
                    )
                }
            },
            onFailure = { error ->
                val code = (error as? BackendNotConfiguredException)?.statusCode
                    ?: EngineProviderStatus.API_NOT_CONFIGURED.label
                lastExecutionOutcome = ProviderExecutionOutcome.Blocked(
                    statusCode = code,
                    providerId = binding.providerId,
                    reason = error.message ?: diagnostic
                )
            }
        )
        return result
    }

    override fun evaluateBackendState(): EngineState {
        val (status, diagnostic) = probeProviderReadiness()
        return if (status == EngineProviderStatus.API_NOT_CONFIGURED) {
            lastExecutionOutcome = ProviderExecutionOutcome.Blocked(
                statusCode = EngineProviderStatus.API_NOT_CONFIGURED.label,
                providerId = binding.providerId,
                reason = diagnostic
            )
            EngineState.ApiNotConfigured(
                providerId = binding.providerId,
                reason = diagnostic
            )
        } else {
            getStatus()
        }
    }

    override suspend fun executeStrictBackendTask(task: String): BackendDispatchReceipt {
        val result = dispatchToBackend(task)
        return result.getOrElse { error ->
            if (error is BackendNotConfiguredException) {
                throw NotImplementedError(
                    "Backend integration for Engine #$engineNumber [$engineName / ${error.providerId}] is not configured (${error.statusCode}): ${error.message}"
                )
            }
            throw error
        }
    }

    protected fun isFirebaseAppInitialized(): Boolean {
        val ctx = appContext ?: return false
        return try {
            FirebaseApp.getApps(ctx).isNotEmpty()
        } catch (_: Throwable) {
            false
        }
    }

    protected fun hasAnyExternalProxyCredential(providerIds: List<String>): Boolean {
        val manager = secretManager ?: return false
        return providerIds.any { id ->
            try {
                manager.hasSecret(EncryptedSecretManager.providerSecretKeyName(id))
            } catch (_: Throwable) {
                false
            }
        }
    }

    protected fun hasConfiguredTier2CloudWorker(): Boolean {
        val ctx = appContext ?: return false
        return try {
            com.example.tier2.Tier2FirestoreJobQueueRepository(ctx).loadConfig().isEndpointConfigured
        } catch (_: Throwable) {
            false
        }
    }

    protected fun hasHardwareVideoEncoder(): Boolean {
        return try {
            val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            list.codecInfos.any { info ->
                info.isEncoder && info.supportedTypes.any { it.equals("video/avc", ignoreCase = true) }
            }
        } catch (_: Throwable) {
            false
        }
    }
}

/**
 * Provider adapter for Engines #1-#3 (Director, Story, Screenplay) backed by Firebase AI Logic (Gemini 3.8 Flash).
 */
class ScriptingCinemaEngineAdapter(
    type: CinematicEngineType,
    appContext: Context? = null,
    secretManager: EncryptedSecretManager? = null,
    backendGateway: CinemaBackendGateway = ErrorHandlingBackendStub()
) : ProviderBackedCinemaEngine(
    engineNumber = type.engineNumber,
    engineName = type.title,
    category = type.category,
    binding = EngineProviderBinding(
        providerId = "firebase-ai-gemini-text",
        providerName = "Firebase AI Logic (Gemini 3.8 Flash)",
        modelOrBackend = "gemini-3.8-flash",
        requiresCloudAccess = true,
        requiresExternalProxy = false
    ),
    appContext = appContext,
    secretManager = secretManager,
    backendGateway = backendGateway
), ScriptingEngineContract {

    override fun evaluateProviderReadiness(): Pair<EngineProviderStatus, String> {
        return when {
            isFirebaseAppInitialized() ->
                EngineProviderStatus.READY to "Firebase AI Logic initialized for gemini-3.8-flash."
            hasAnyExternalProxyCredential(listOf("custom-llm-proxy")) ->
                EngineProviderStatus.READY to "Encrypted custom LLM HTTPS proxy credential configured."
            else ->
                EngineProviderStatus.API_NOT_CONFIGURED to "FirebaseApp unavailable in current runtime; cloud Gemini text generation requires initialized Firebase AI Logic or custom LLM proxy."
        }
    }

    override fun formatDomainTaskPayload(task: String): String =
        formatNarrativeTask(sceneIndex = tasksProcessedCount + 1, directive = task)
}

/**
 * Provider adapter for Character DNA, World Building, Storyboard, and Continuity engines
 * backed by Room + Firestore + Gemini 3.8 Flash.
 */
class CharacterWorldCinemaEngineAdapter(
    type: CinematicEngineType,
    appContext: Context? = null,
    secretManager: EncryptedSecretManager? = null,
    backendGateway: CinemaBackendGateway = ErrorHandlingBackendStub()
) : ProviderBackedCinemaEngine(
    engineNumber = type.engineNumber,
    engineName = type.title,
    category = type.category,
    binding = EngineProviderBinding(
        providerId = "room-firestore-gemini-world",
        providerName = "Room DB + Firestore + Gemini 3.8 Flash",
        modelOrBackend = "gemini-3.8-flash + CinemaAppDatabase",
        requiresCloudAccess = true,
        requiresExternalProxy = false
    ),
    appContext = appContext,
    secretManager = secretManager,
    backendGateway = backendGateway
), CharacterWorldEngineContract {

    override fun evaluateProviderReadiness(): Pair<EngineProviderStatus, String> {
        return if (isFirebaseAppInitialized()) {
            EngineProviderStatus.READY to "Room local persistence and Firebase AI/Firestore sync ready."
        } else {
            EngineProviderStatus.LOCAL_FALLBACK to "Room local persistence available; cloud Gemini/Firestore sync requires active Firebase initialization."
        }
    }

    override fun formatDomainTaskPayload(task: String): String =
        buildAnchorTask(entityId = "engine_$engineNumber", specification = task)
}

/**
 * Provider adapter for Cinematography, Image Diffusion, and Video Motion engines.
 * Distinguishes live Firebase AI Logic image generation from unconfigured external video proxies.
 */
class MotionVisualCinemaEngineAdapter(
    private val type: CinematicEngineType,
    appContext: Context? = null,
    secretManager: EncryptedSecretManager? = null,
    backendGateway: CinemaBackendGateway = ErrorHandlingBackendStub()
) : ProviderBackedCinemaEngine(
    engineNumber = type.engineNumber,
    engineName = type.title,
    category = type.category,
    binding = when (type) {
        CinematicEngineType.CINEMATOGRAPHY -> EngineProviderBinding(
            providerId = "android-sensor-motion-gemini-grade",
            providerName = "Android SensorManager + Gemini Color Grade",
            modelOrBackend = "SensorManager + gemini-3.8-flash",
            requiresCloudAccess = false,
            requiresExternalProxy = false
        )
        CinematicEngineType.IMAGE_DIFFUSION -> EngineProviderBinding(
            providerId = "gemini-image-services",
            providerName = "Firebase AI Logic (Gemini Image) + Tier 2 FLUX.1-schnell",
            modelOrBackend = "gemini-nano-banana-2.1 | flux_1_schnell",
            requiresCloudAccess = true,
            requiresExternalProxy = false
        )
        else -> EngineProviderBinding(
            providerId = "external-video-proxy",
            providerName = "Tier 2 Open-Source GPU (LTX-Video / Wan 2.1) & Video Proxies",
            modelOrBackend = "https-backend-proxy | tier2-zerogpu",
            requiresCloudAccess = true,
            requiresExternalProxy = true
        )
    },
    appContext = appContext,
    secretManager = secretManager,
    backendGateway = backendGateway
), MotionAndVisualEngineContract {

    override fun evaluateProviderReadiness(): Pair<EngineProviderStatus, String> {
        return when (type) {
            CinematicEngineType.CINEMATOGRAPHY -> {
                if (isFirebaseAppInitialized()) {
                    EngineProviderStatus.READY to "Android SensorManager and Gemini Color Grade ready."
                } else {
                    EngineProviderStatus.LOCAL_FALLBACK to "On-device SensorManager active; cloud Gemini color grading requires Firebase."
                }
            }
            CinematicEngineType.IMAGE_DIFFUSION -> {
                when {
                    isFirebaseAppInitialized() ->
                        EngineProviderStatus.READY to "Firebase AI Logic ready for gemini-nano-banana-2.1 image synthesis."
                    hasConfiguredTier2CloudWorker() ->
                        EngineProviderStatus.READY to "Tier 2 HTTPS Cloud GPU Worker configured for FLUX.1-schnell image synthesis."
                    hasAnyExternalProxyCredential(listOf("midjourney-enterprise", "custom-image-proxy")) ->
                        EngineProviderStatus.READY to "Encrypted external image diffusion HTTPS proxy configured."
                    else ->
                        EngineProviderStatus.API_NOT_CONFIGURED to "Firebase AI Logic and Tier 2 Cloud GPU Worker unavailable; cloud image generation blocked."
                }
            }
            else -> {
                val hasTier2 = hasConfiguredTier2CloudWorker()
                val hasVideoProxy = hasAnyExternalProxyCredential(
                    listOf("google-veo", "seedance-video", "runway-gen3", "luma-dream-machine")
                )
                when {
                    hasTier2 ->
                        EngineProviderStatus.READY to "Tier 2 HTTPS Cloud GPU Worker configured for LTX-Video / Wan 2.1 synthesis."
                    hasVideoProxy ->
                        EngineProviderStatus.READY to "Encrypted video provider credential detected; proxy endpoint verification required at request time."
                    else ->
                        EngineProviderStatus.API_NOT_CONFIGURED to "API_NOT_CONFIGURED: Configure free Tier 2 Cloud GPU Worker (LTX-Video/Wan 2.1) or external video proxy credentials."
                }
            }
        }
    }

    override fun formatDomainTaskPayload(task: String): String =
        buildMotionTask(fps = 24, prompt = task)
}

/**
 * Provider adapter for Voice, Lip-Sync, Music, and Sound Design engines.
 * Separates working on-device TTS/DSP from unconfigured cloud Voice/Lip-Sync/Music APIs.
 */
class AudioCinemaEngineAdapter(
    private val type: CinematicEngineType,
    appContext: Context? = null,
    secretManager: EncryptedSecretManager? = null,
    backendGateway: CinemaBackendGateway = ErrorHandlingBackendStub()
) : ProviderBackedCinemaEngine(
    engineNumber = type.engineNumber,
    engineName = type.title,
    category = type.category,
    binding = when (type) {
        CinematicEngineType.LIP_SYNC -> EngineProviderBinding(
            providerId = "external-lipsync-proxy",
            providerName = "Cloud Lip-Sync Backend (Tier 2 MuseTalk / Wav2Lip / SyncLabs)",
            modelOrBackend = "https-lipsync-proxy | musetalk",
            requiresCloudAccess = true,
            requiresExternalProxy = true
        )
        CinematicEngineType.VOICE_SYNTHESIS -> EngineProviderBinding(
            providerId = "android-tts-and-cloud-voice",
            providerName = "Android Local TTS + Tier 2 Kokoro / Cloud Voice Proxy",
            modelOrBackend = "android.speech.tts.TextToSpeech | kokoro_tts",
            requiresCloudAccess = false,
            requiresExternalProxy = false
        )
        else -> EngineProviderBinding(
            providerId = "local-audio-dsp-synth",
            providerName = "On-Device PCM/WAV DSP Synth + Cloud Audio Proxy",
            modelOrBackend = "AudioDspAndExportService",
            requiresCloudAccess = false,
            requiresExternalProxy = false
        )
    },
    appContext = appContext,
    secretManager = secretManager,
    backendGateway = backendGateway
), AudioEngineContract {

    override fun evaluateProviderReadiness(): Pair<EngineProviderStatus, String> {
        return when (type) {
            CinematicEngineType.LIP_SYNC -> {
                val hasTier2 = hasConfiguredTier2CloudWorker()
                val configured = hasAnyExternalProxyCredential(
                    listOf("wav2lip-deploy", "sync-labs", "lipsync-api", "synclabs", "wav2lip")
                )
                when {
                    hasTier2 ->
                        EngineProviderStatus.READY to "Tier 2 HTTPS Cloud GPU Worker configured for MuseTalk neural lip-sync (consent required)."
                    configured ->
                        EngineProviderStatus.READY to "Encrypted cloud lip-sync proxy credential found."
                    else ->
                        EngineProviderStatus.API_NOT_CONFIGURED to "API_NOT_CONFIGURED: Neural lip-sync requires configured Tier 2 MuseTalk or authorized cloud backend; local audio-track muxing only."
                }
            }
            CinematicEngineType.VOICE_SYNTHESIS -> {
                val hasTier2 = hasConfiguredTier2CloudWorker()
                val hasCloudVoice = hasAnyExternalProxyCredential(
                    listOf("elevenlabs-tts", "google-cloud-tts", "openai-tts")
                )
                when {
                    hasTier2 ->
                        EngineProviderStatus.READY to "Tier 2 Kokoro-82M neural TTS configured alongside local Android TextToSpeech (Hindi/English/Odia)."
                    hasCloudVoice ->
                        EngineProviderStatus.READY to "Encrypted cloud neural voice proxy configured alongside local Android TextToSpeech."
                    else ->
                        EngineProviderStatus.LOCAL_FALLBACK to "Local Android TextToSpeech active (Hindi/Odia/English); cloud neural voice cloning unconfigured."
                }
            }
            CinematicEngineType.MUSIC_SCORE -> {
                val hasCloudMusic = hasAnyExternalProxyCredential(listOf("cloud-music-api"))
                if (hasCloudMusic) {
                    EngineProviderStatus.READY to "Encrypted cloud music proxy configured alongside on-device DSP synthesizer."
                } else {
                    EngineProviderStatus.LOCAL_FALLBACK to "On-device DSP audio synthesis active; cloud Suno/Udio music proxy unconfigured."
                }
            }
            else -> {
                val hasCloudSfx = hasAnyExternalProxyCredential(listOf("cloud-sfx-api", "elevenlabs-sfx"))
                if (hasCloudSfx) {
                    EngineProviderStatus.READY to "Encrypted cloud SFX proxy configured alongside on-device procedural Foley synth."
                } else {
                    EngineProviderStatus.LOCAL_FALLBACK to "On-device DSP audio synthesis active; cloud Suno/Udio/ElevenLabs SFX proxies unconfigured."
                }
            }
        }
    }

    override fun formatDomainTaskPayload(task: String): String =
        buildAudioStemTask(sampleRateHz = 48000, cue = task)
}

/**
 * Provider adapter for VFX, Color Grading, Film Assembly, and Hardware Cinema Rendering engines.
 */
class RenderingCinemaEngineAdapter(
    private val type: CinematicEngineType,
    appContext: Context? = null,
    secretManager: EncryptedSecretManager? = null,
    backendGateway: CinemaBackendGateway = ErrorHandlingBackendStub()
) : ProviderBackedCinemaEngine(
    engineNumber = type.engineNumber,
    engineName = type.title,
    category = type.category,
    binding = EngineProviderBinding(
        providerId = "android-mediacodec-compositor",
        providerName = "Android MediaCodec H.264/AAC & Canvas VFX Compositor",
        modelOrBackend = "MediaCodec + MediaMuxer + Canvas",
        requiresCloudAccess = false,
        requiresExternalProxy = false
    ),
    appContext = appContext,
    secretManager = secretManager,
    backendGateway = backendGateway
), RenderingEngineContract {

    override fun evaluateProviderReadiness(): Pair<EngineProviderStatus, String> {
        return when (type) {
            CinematicEngineType.CINEMA_RENDERING -> {
                if (hasHardwareVideoEncoder()) {
                    EngineProviderStatus.READY to "Hardware H.264/AAC MediaCodec encoder available."
                } else {
                    EngineProviderStatus.LOCAL_FALLBACK to "Hardware H.264 encoder unavailable in current JVM/device environment; software/preview fallback only."
                }
            }
            CinematicEngineType.COLOR_GRADING -> {
                if (isFirebaseAppInitialized()) {
                    EngineProviderStatus.READY to "Gemini 3.8 Flash Color Grade + on-device ColorMatrix ready."
                } else {
                    EngineProviderStatus.LOCAL_FALLBACK to "On-device ColorMatrix presets ready; cloud Gemini frame analysis requires Firebase."
                }
            }
            else -> {
                EngineProviderStatus.LOCAL_FALLBACK to "On-device Room timeline and Canvas VFX compositor active; cloud 3D/4K render farm unconfigured."
            }
        }
    }

    override fun formatDomainTaskPayload(task: String): String =
        buildRenderPassTask(resolution = "1080p", preset = task)
}
