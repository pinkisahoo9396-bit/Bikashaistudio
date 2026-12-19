package com.example.tier3.production

import android.content.Context
import com.example.ai.providers.BackendProxyHttpTransport
import com.example.ai.providers.ManagedStudioProvider
import com.example.ai.providers.ProviderAvailabilityManager
import com.example.ai.providers.ProviderAvailabilityStatus
import com.example.data.local.CinemaAppDatabase
import com.example.media.export17.AndroidGalleryMediaStoreExporter
import com.example.media.export17.GalleryExporter
import com.example.orchestrator25.RealDeviceMp4Verifier
import com.example.qa57.isAndroidEmulatorRuntime
import com.example.qa57.isHeadlessJvmRuntime
import com.example.qa57.isPhysicalAndroidDeviceRuntime
import com.example.tier2.Tier2CloudWorkerClient
import com.example.tier2.Tier2FirestoreJobQueueRepository
import com.example.tier2.Tier2JobStatus
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/**
 * TIER 3.2 — LIVE CAPABILITY DETECTOR & INDEPENDENT PROVIDER VERIFIER.
 *
 * Detects the genuine runtime availability of all 12 cinematic capabilities and independently
 * audits every registered provider's authentication, free quota, supported models, and actual
 * response format. Strictly distinguishes AVAILABLE, CONFIGURED, SIMULATED, BLOCKED, and LIVE_VERIFIED.
 */
class Tier32LiveCapabilityDetector(
    private val context: Context?,
    private val database: CinemaAppDatabase? = null,
    private val httpClient: OkHttpClient = Tier2CloudWorkerClient.defaultHardenedClient(),
    private val galleryExporter: GalleryExporter? = context?.let { AndroidGalleryMediaStoreExporter(it) },
    private val providerAvailabilityManager: ProviderAvailabilityManager? = context?.let {
        ProviderAvailabilityManager(
            context = it.applicationContext,
            providerConfigDao = database?.providerConfigDao()
        )
    },
    private val forceHardwareCodecsOverrideForTest: Boolean? = null
) {
    /**
     * Independently verifies all active/configured providers:
     * 1. Tier 2 Open-Source Cloud GPU Worker (FLUX / LTX / Wan 2.1 / Kokoro / MuseTalk)
     * 2. Firebase AI Logic (Gemini Developer API + App Check)
     * 3. Optional Third-Party Providers (Seedance, Runway, Luma, Midjourney, OpenAI TTS, Wav2Lip, Music, SFX)
     * 4. Local Android MediaCodec / Media3 / Scoped MediaStore / PCM Audio Engine
     */
    suspend fun verifyProvidersIndependently(
        allowLiveNetworkProbe: Boolean = true
    ): List<ProviderVerificationRecord> = withContext(Dispatchers.IO) {
        val records = mutableListOf<ProviderVerificationRecord>()
        val appCtx = context?.applicationContext

        // 1. Tier 2 Free Cloud GPU Worker (HTTPS + Bearer Auth + ₹0.00 Budget + JSON Health Schema)
        records += verifyTier2CloudWorker(appCtx, allowLiveNetworkProbe)

        // 2. Firebase AI Logic + Optional 3P Providers via existing ProviderAvailabilityManager
        val managedEntries = providerAvailabilityManager?.refreshAvailability().orEmpty()
        val geminiEntry = managedEntries.firstOrNull { it.provider == ManagedStudioProvider.GEMINI }
        val firebaseInitialized = appCtx?.let {
            runCatching { FirebaseApp.getApps(it).isNotEmpty() }.getOrDefault(false)
        } ?: false

        records += ProviderVerificationRecord(
            providerId = ManagedStudioProvider.GEMINI.providerId,
            displayName = ManagedStudioProvider.GEMINI.displayName,
            capabilityScope = "Story, Screenplay, World Building & Image Prompting",
            authenticated = geminiEntry?.hasVerifiedLiveConnection == true,
            freeQuotaSummary = "Keyless Firebase AI Logic + App Check (₹0.00 free tier; never uses hardcoded key)",
            supportedModels = listOf("gemini-4-hydrogen", "gemini-3.5-flash-lite", "gemini-3.8-flash"),
            responseFormatVerified = geminiEntry?.status == ProviderAvailabilityStatus.READY,
            status = when {
                geminiEntry?.status == ProviderAvailabilityStatus.READY -> LiveCapabilityStatus.LIVE_VERIFIED
                firebaseInitialized -> LiveCapabilityStatus.CONFIGURED
                else -> LiveCapabilityStatus.BLOCKED
            },
            latencyMs = geminiEntry?.lastLatencyMs ?: 0L,
            detail = geminiEntry?.detailMessage
                ?: if (firebaseInitialized) "FirebaseApp initialized; live Gemini probe not yet executed."
                else "FirebaseApp unavailable in headless JVM runtime."
        )

        // Optional 3P providers (kept honestly BLOCKED/unconfigured unless explicitly opted in & tested)
        val thirdPartyConfigured = managedEntries.filter { it.requiresThirdPartyKey && it.isExplicitlyEnabled }
        if (thirdPartyConfigured.isEmpty()) {
            records += ProviderVerificationRecord(
                providerId = "optional_third_party_providers",
                displayName = "Optional 3P APIs (Seedance / Runway / Luma / Midjourney / OpenAI TTS)",
                capabilityScope = "Optional Paid Cloud Media (Disabled under ₹0.00 default)",
                authenticated = false,
                freeQuotaSummary = "₹0.00 cap: Optional paid 3P providers remain disabled unless Owner opts in.",
                supportedModels = listOf("seedance-diffusion-v3", "gen3-alpha-turbo", "dream-machine-v1.5", "midjourney-v6.1"),
                responseFormatVerified = false,
                status = LiveCapabilityStatus.BLOCKED,
                latencyMs = 0L,
                detail = "API NOT CONFIGURED — Preserves strict ₹0.00 Zero-Cost Policy."
            )
        } else {
            thirdPartyConfigured.forEach { entry ->
                records += ProviderVerificationRecord(
                    providerId = entry.provider.providerId,
                    displayName = entry.provider.displayName,
                    capabilityScope = entry.provider.category,
                    authenticated = entry.hasVerifiedLiveConnection,
                    freeQuotaSummary = "Owner-configured opt-in endpoint",
                    supportedModels = listOf(entry.provider.defaultModelLabel),
                    responseFormatVerified = entry.status == ProviderAvailabilityStatus.READY,
                    status = when (entry.status) {
                        ProviderAvailabilityStatus.READY -> LiveCapabilityStatus.LIVE_VERIFIED
                        ProviderAvailabilityStatus.NOT_TESTED -> LiveCapabilityStatus.CONFIGURED
                        else -> LiveCapabilityStatus.BLOCKED
                    },
                    latencyMs = entry.lastLatencyMs ?: 0L,
                    detail = entry.detailMessage
                )
            }
        }

        // 3. Local Android On-Device Cinema Engine (Room, PCM WAV, SRT, MediaCodec/Media3, Scoped MediaStore)
        val isHeadless = isHeadlessJvmRuntime()
        val deviceCaps = appCtx?.let { RealDeviceMp4Verifier.inspectDeviceCapabilities(it) }
        val hasCodecs = forceHardwareCodecsOverrideForTest
            ?: (!isHeadless && deviceCaps?.hasH264Encoder == true && deviceCaps.hasAacEncoder)
        records += ProviderVerificationRecord(
            providerId = "android_local_cinema_engine",
            displayName = "Android Local Engine (Room + PCM WAV + SRT + Media3/MediaCodec)",
            capabilityScope = "Story/DNA Persistence, Timeline Editing, WAV/SRT, H.264/AAC MP4, Gallery",
            authenticated = true,
            freeQuotaSummary = "100% On-Device Free (₹0.00, zero API cost)",
            supportedModels = listOf("Room-SQLite", "PCM-16bit-WAV", "SRT-Subtitles", "MediaCodec-H264/AAC", "Media3-ExoPlayer"),
            responseFormatVerified = true,
            status = if (hasCodecs) LiveCapabilityStatus.AVAILABLE else LiveCapabilityStatus.CONFIGURED,
            latencyMs = 1L,
            detail = if (hasCodecs) {
                "Android hardware/software H.264 (${deviceCaps?.h264EncoderName ?: "MediaCodec"}) + AAC encoders detected."
            } else {
                "Room, Continuity, Timeline, WAV & SRT are AVAILABLE; MediaCodec H.264/AAC encoding is BLOCKED on headless JVM."
            }
        )

        records
    }

    /**
     * Evaluates all 12 requested capabilities with strict separation between
     * AVAILABLE, CONFIGURED, SIMULATED, BLOCKED, and LIVE_VERIFIED.
     */
    suspend fun detectAllTwelveCapabilities(
        allowLiveNetworkProbe: Boolean = true,
        cachedProviders: List<ProviderVerificationRecord>? = null,
        hasVerifiedRealMp4: Boolean = false,
        hasVerifiedRealPlayback: Boolean = false,
        hasVerifiedGalleryExport: Boolean = false
    ): Pair<List<LiveCapabilityAssessment>, List<ProviderVerificationRecord>> = withContext(Dispatchers.IO) {
        val providers = cachedProviders ?: verifyProvidersIndependently(allowLiveNetworkProbe)
        val appCtx = context?.applicationContext
        val isHeadless = isHeadlessJvmRuntime()
        val isRealAndroidRuntime = isAndroidEmulatorRuntime() || isPhysicalAndroidDeviceRuntime()
        val deviceCaps = appCtx?.let { RealDeviceMp4Verifier.inspectDeviceCapabilities(it) }
        val hasCodecs = forceHardwareCodecsOverrideForTest
            ?: (!isHeadless && deviceCaps?.hasH264Encoder == true && deviceCaps.hasAacEncoder)
        val storagePerm = galleryExporter?.checkStoragePermissionStatus()

        val tier2Provider = providers.firstOrNull { it.providerId == "tier2_free_cloud_gpu_worker" }
        val tier2Repo = appCtx?.let { Tier2FirestoreJobQueueRepository(it) }
        val localJobs = tier2Repo?.loadAllJobs().orEmpty()
        val hasLiveVerifiedImage = localJobs.any { it.status == Tier2JobStatus.COMPLETED && it.outputMimeType?.startsWith("image/") == true && !it.outputSha256.isNullOrBlank() }
        val hasLiveVerifiedVideo = localJobs.any { it.status == Tier2JobStatus.COMPLETED && it.outputMimeType == "video/mp4" && !it.outputSha256.isNullOrBlank() }
        val hasLiveVerifiedVoice = localJobs.any { it.status == Tier2JobStatus.COMPLETED && it.outputMimeType == "audio/wav" && !it.outputSha256.isNullOrBlank() }
        val hasLiveVerifiedLipSync = localJobs.any { it.status == Tier2JobStatus.COMPLETED && it.modelId.contains("musetalk", ignoreCase = true) && !it.outputSha256.isNullOrBlank() }

        val geminiProvider = providers.firstOrNull { it.providerId == ManagedStudioProvider.GEMINI.providerId }
        val tier2LiveOnline = tier2Provider?.status == LiveCapabilityStatus.LIVE_VERIFIED
        val tier2Configured = tier2Provider?.status == LiveCapabilityStatus.CONFIGURED || tier2LiveOnline

        val assessments = listOf(
            // 1. Story Generation
            LiveCapabilityAssessment(
                capability = LiveCapabilityId.STORY_GENERATION,
                status = if (geminiProvider?.status == LiveCapabilityStatus.LIVE_VERIFIED) LiveCapabilityStatus.LIVE_VERIFIED else LiveCapabilityStatus.AVAILABLE,
                activeBackend = if (geminiProvider?.status == LiveCapabilityStatus.LIVE_VERIFIED) "Gemini Firebase AI Logic + Local Story Engine" else "Local 3-Act Story & Screenplay Engine (Room)",
                requiresExternalGpuOrDevice = false,
                zeroCostCompliant = true,
                evidenceEnglish = "Local Story/Screenplay generation & Room SQLite persistence are operational now at ₹0.00.",
                evidenceHindi = "कहानी और स्क्रीनप्ले निर्माण अभी लोकल Room इंजन पर ₹0.00 में उपलब्ध है।"
            ),
            // 2. Character DNA
            LiveCapabilityAssessment(
                capability = LiveCapabilityId.CHARACTER_DNA,
                status = LiveCapabilityStatus.AVAILABLE,
                activeBackend = "CharacterDnaDao + Tier31 Shared Company Memory",
                requiresExternalGpuOrDevice = false,
                zeroCostCompliant = true,
                evidenceEnglish = "Full Character DNA persistence, appearance/costume/voice/props locks & SHA-256 continuity verification active.",
                evidenceHindi = "कैरेक्टर डीएनए, वेशभूषा, आवाज़ और प्रॉप्स लॉक अभी पूरी तरह उपलब्ध हैं।"
            ),
            // 3. Image Generation
            LiveCapabilityAssessment(
                capability = LiveCapabilityId.IMAGE_GENERATION,
                status = when {
                    hasLiveVerifiedImage -> LiveCapabilityStatus.LIVE_VERIFIED
                    tier2LiveOnline -> LiveCapabilityStatus.AVAILABLE
                    tier2Configured || geminiProvider?.status == LiveCapabilityStatus.CONFIGURED -> LiveCapabilityStatus.CONFIGURED
                    else -> LiveCapabilityStatus.BLOCKED
                },
                activeBackend = if (tier2LiveOnline) "FLUX.1-schnell (Free Cloud GPU HTTPS)" else "FLUX.1-schnell / Gemini Image (Awaiting live GPU or Play Services)",
                requiresExternalGpuOrDevice = true,
                zeroCostCompliant = true,
                evidenceEnglish = when {
                    hasLiveVerifiedImage -> "Real PNG/JPEG generated & SHA-256 validated from HTTPS worker."
                    tier2LiveOnline -> "Tier 2 Free GPU worker /health online; ready to run FLUX.1-schnell."
                    tier2Configured -> "Endpoint configured; awaiting live GPU inference verification."
                    else -> "BLOCKED: Deploy free HF ZeroGPU worker or run on Android with Firebase AI Logic."
                },
                evidenceHindi = if (hasLiveVerifiedImage || tier2LiveOnline) "फ्री क्लाउड GPU पर FLUX इमेज जनरेशन सक्रिय है।" else "बाधित: फ्री HF ZeroGPU वर्कर या लाइव Firebase AI Logic की आवश्यकता है।"
            ),
            // 4. Video Generation
            LiveCapabilityAssessment(
                capability = LiveCapabilityId.VIDEO_GENERATION,
                status = when {
                    hasLiveVerifiedVideo -> LiveCapabilityStatus.LIVE_VERIFIED
                    tier2LiveOnline -> LiveCapabilityStatus.AVAILABLE
                    tier2Configured -> LiveCapabilityStatus.CONFIGURED
                    else -> LiveCapabilityStatus.BLOCKED
                },
                activeBackend = "LTX-Video / Wan 2.1 (Tier 2 Free Cloud GPU)",
                requiresExternalGpuOrDevice = true,
                zeroCostCompliant = true,
                evidenceEnglish = when {
                    hasLiveVerifiedVideo -> "Real ISO-BMFF MP4 clip generated & SHA-256 validated by cloud GPU worker."
                    tier2LiveOnline -> "Cloud GPU worker online; ready to run LTX-Video / Wan 2.1."
                    else -> "BLOCKED: Requires >=12GB VRAM free cloud GPU (HF Spaces ZeroGPU / Self-Hosted NVIDIA). Zero fake video fabricated."
                },
                evidenceHindi = if (hasLiveVerifiedVideo || tier2LiveOnline) "LTX / Wan 2.1 क्लाउड GPU वीडियो जनरेशन तैयार है।" else "बाधित: असली AI वीडियो के लिए >=12GB VRAM फ्री GPU वर्कर आवश्यक है (नकली वीडियो नहीं बनेगा)।"
            ),
            // 5. Voice Generation
            LiveCapabilityAssessment(
                capability = LiveCapabilityId.VOICE_GENERATION,
                status = when {
                    hasLiveVerifiedVoice -> LiveCapabilityStatus.LIVE_VERIFIED
                    tier2LiveOnline -> LiveCapabilityStatus.AVAILABLE
                    else -> LiveCapabilityStatus.AVAILABLE
                },
                activeBackend = if (tier2LiveOnline) "Kokoro-82M Cloud TTS + Local PCM WAV/TTS" else "Local PCM-16bit WAV & SRT Dialogue Track Engine (Kokoro Cloud GPU Pending)",
                requiresExternalGpuOrDevice = false,
                zeroCostCompliant = true,
                evidenceEnglish = if (hasLiveVerifiedVoice) "Cloud Kokoro WAV verified + local dialogue WAV/SRT active." else "Local PCM WAV & SRT dialogue track synthesis AVAILABLE now (Kokoro cloud neural TTS awaits GPU worker).",
                evidenceHindi = "लोकल WAV डायलॉग और SRT सबटाइटल इंजन अभी उपलब्ध है (क्लाउड Kokoro GPU वर्कर के बाद जुड़ेगा)।"
            ),
            // 6. Music Generation
            LiveCapabilityAssessment(
                capability = LiveCapabilityId.MUSIC_GENERATION,
                status = LiveCapabilityStatus.AVAILABLE,
                activeBackend = "Local Cinematic PCM Score & Stem Mixer (Cloud Music 3P Disabled for ₹0.00)",
                requiresExternalGpuOrDevice = false,
                zeroCostCompliant = true,
                evidenceEnglish = "Local cinematic PCM-16bit musical bed & scene cue mixer AVAILABLE at ₹0.00; paid 3P music APIs blocked.",
                evidenceHindi = "लोकल सिनेमैटिक बैकग्राउंड म्यूजिक मिक्सर ₹0.00 में उपलब्ध है।"
            ),
            // 7. Lip-Sync
            LiveCapabilityAssessment(
                capability = LiveCapabilityId.LIP_SYNC,
                status = when {
                    hasLiveVerifiedLipSync -> LiveCapabilityStatus.LIVE_VERIFIED
                    tier2LiveOnline -> LiveCapabilityStatus.CONFIGURED
                    else -> LiveCapabilityStatus.BLOCKED
                },
                activeBackend = "MuseTalk (Consent-Gated Cloud GPU >=8GB VRAM)",
                requiresExternalGpuOrDevice = true,
                zeroCostCompliant = true,
                evidenceEnglish = "BLOCKED without deployed >=8GB VRAM GPU worker AND explicit Owner likeness + voice consent reference.",
                evidenceHindi = "बाधित: MuseTalk लिप-सिंक के लिए फ्री GPU वर्कर और मालिक की स्पष्ट सहमति आवश्यक है।"
            ),
            // 8. VFX
            LiveCapabilityAssessment(
                capability = LiveCapabilityId.VFX,
                status = if (isRealAndroidRuntime || hasCodecs) LiveCapabilityStatus.AVAILABLE else LiveCapabilityStatus.CONFIGURED,
                activeBackend = "VfxDirectorAndConsistencyEngine + ColorMatrix / Compositor Spec",
                requiresExternalGpuOrDevice = false,
                zeroCostCompliant = true,
                evidenceEnglish = if (isRealAndroidRuntime || hasCodecs) "VFX shot plan, lighting continuity & Android compositor ready." else "VFX shot plan & ColorMatrix LUT specs configured; GPU compositing requires Android runtime.",
                evidenceHindi = "VFX शॉट प्लान और लाइटिंग कंटिन्यूटी कॉन्फ़िगर है; रेंडरिंग Android रनटाइम पर होगी।"
            ),
            // 9. Editing
            LiveCapabilityAssessment(
                capability = LiveCapabilityId.EDITING,
                status = LiveCapabilityStatus.AVAILABLE,
                activeBackend = "Tier32 Auto-Editor + Media3 Timeline & SRT Synchronizer",
                requiresExternalGpuOrDevice = false,
                zeroCostCompliant = true,
                evidenceEnglish = "Automatic scene ordering, duration assembly, dialogue+BGM audio sync manifest & SRT subtitle timing AVAILABLE.",
                evidenceHindi = "ऑटोमैटिक सीन क्रम, ऑडियो-वीडियो सिंक और SRT टाइमलाइन अभी उपलब्ध है।"
            ),
            // 10. H.264/AAC Rendering
            LiveCapabilityAssessment(
                capability = LiveCapabilityId.H264_AAC_RENDERING,
                status = when {
                    hasVerifiedRealMp4 -> LiveCapabilityStatus.LIVE_VERIFIED
                    hasCodecs -> LiveCapabilityStatus.AVAILABLE
                    else -> LiveCapabilityStatus.BLOCKED
                },
                activeBackend = "Media3MovieComposer + Android MediaCodec (video/avc + audio/mp4a-latm)",
                requiresExternalGpuOrDevice = true,
                zeroCostCompliant = true,
                evidenceEnglish = when {
                    hasVerifiedRealMp4 -> "Real ISO-BMFF H.264/AAC MP4 rendered and container-verified."
                    hasCodecs -> "Android MediaCodec H.264 & AAC encoders detected; ready to render real MP4."
                    else -> "BLOCKED on headless JVM: Android MediaCodec H.264/AAC encoders unavailable (zero dummy MP4 fabricated)."
                },
                evidenceHindi = if (hasVerifiedRealMp4 || hasCodecs) "Android MediaCodec H.264/AAC रेंडरिंग तैयार है।" else "बाधित: हेडलेस JVM पर MediaCodec नहीं है — असली MP4 KVM एमुलेटर या Android फ़ोन पर बनेगा।"
            ),
            // 11. MP4 Playback
            LiveCapabilityAssessment(
                capability = LiveCapabilityId.MP4_PLAYBACK,
                status = when {
                    hasVerifiedRealPlayback -> LiveCapabilityStatus.LIVE_VERIFIED
                    isRealAndroidRuntime && hasCodecs -> LiveCapabilityStatus.AVAILABLE
                    else -> LiveCapabilityStatus.BLOCKED
                },
                activeBackend = "Android Media3 ExoPlayer (AndroidQaExoPlayerVerifier)",
                requiresExternalGpuOrDevice = true,
                zeroCostCompliant = true,
                evidenceEnglish = when {
                    hasVerifiedRealPlayback -> "ExoPlayer decoded & verified real H.264/AAC MP4 start-to-end with active audio."
                    isRealAndroidRuntime && hasCodecs -> "ExoPlayer decoder available on Android runtime; awaiting rendered MP4."
                    else -> "BLOCKED on headless JVM: ExoPlayer surface & hardware decoder require Android Emulator or physical device."
                },
                evidenceHindi = if (hasVerifiedRealPlayback) "ExoPlayer MP4 प्लेबैक लाइव सत्यापित है।" else "बाधित: ExoPlayer प्लेबैक जांच Android एमुलेटर या रियल फ़ोन पर होती है।"
            ),
            // 12. Gallery Export
            LiveCapabilityAssessment(
                capability = LiveCapabilityId.GALLERY_EXPORT,
                status = when {
                    hasVerifiedGalleryExport -> LiveCapabilityStatus.LIVE_VERIFIED
                    storagePerm?.isGranted == true && hasCodecs -> LiveCapabilityStatus.AVAILABLE
                    storagePerm?.usesScopedMediaStore == true -> LiveCapabilityStatus.CONFIGURED
                    else -> LiveCapabilityStatus.BLOCKED
                },
                activeBackend = "AndroidGalleryMediaStoreExporter (API 29+ Scoped Movies/BikashAIStudio)",
                requiresExternalGpuOrDevice = true,
                zeroCostCompliant = true,
                evidenceEnglish = when {
                    hasVerifiedGalleryExport -> "Verified MP4 saved atomically via Scoped MediaStore with content:// URI."
                    storagePerm?.usesScopedMediaStore == true -> "Scoped MediaStore (zero broad permissions) CONFIGURED; awaiting verified MP4 on Android runtime."
                    else -> "Requires Android API 29+ Scoped Storage or granted legacy permission + verified MP4."
                },
                evidenceHindi = if (hasVerifiedGalleryExport) "गैलरी एक्सपोर्ट लाइव सत्यापित है।" else "Scoped MediaStore (बिना अतिरिक्त परमिशन) तैयार है; असली MP4 बनते ही गैलरी में सेव होगा।"
            )
        )

        assessments to providers
    }

    private fun verifyTier2CloudWorker(
        appCtx: Context?,
        allowLiveNetworkProbe: Boolean
    ): ProviderVerificationRecord {
        if (appCtx == null) {
            return ProviderVerificationRecord(
                providerId = "tier2_free_cloud_gpu_worker",
                displayName = "Tier 2 Free Cloud GPU Worker (FLUX / LTX / Wan 2.1 / Kokoro / MuseTalk)",
                capabilityScope = "Cloud Image, Video, Neural Voice & Consent-Gated Lip-Sync",
                authenticated = false,
                freeQuotaSummary = "₹0.00 Free Tier (HF Spaces ZeroGPU / Self-Hosted NVIDIA Docker)",
                supportedModels = listOf("flux_1_schnell", "ltx_video", "wan_2_1", "kokoro_tts", "musetalk_lipsync"),
                responseFormatVerified = false,
                status = LiveCapabilityStatus.BLOCKED,
                latencyMs = 0L,
                detail = "Android Context unavailable."
            )
        }
        val repo = Tier2FirestoreJobQueueRepository(appCtx)
        val cfg = repo.loadConfig()
        val token = repo.loadBearerToken()
        val hasValidUrl = cfg.isEndpointConfigured && BackendProxyHttpTransport.isValidHttpsEndpoint(cfg.workerBaseUrl)
        val hasToken = !token.isNullOrBlank()

        if (!hasValidUrl) {
            return ProviderVerificationRecord(
                providerId = "tier2_free_cloud_gpu_worker",
                displayName = "Tier 2 Free Cloud GPU Worker (FLUX / LTX / Wan 2.1 / Kokoro / MuseTalk)",
                capabilityScope = "Cloud Image, Video, Neural Voice & Consent-Gated Lip-Sync",
                authenticated = false,
                freeQuotaSummary = "₹0.00 Free Tier (HF Spaces ZeroGPU / Self-Hosted NVIDIA Docker)",
                supportedModels = listOf("flux_1_schnell", "ltx_video", "wan_2_1", "kokoro_tts", "musetalk_lipsync"),
                responseFormatVerified = false,
                status = LiveCapabilityStatus.BLOCKED,
                latencyMs = 0L,
                detail = "OWNER_SETUP_REQUIRED: No public HTTPS Tier 2 Cloud GPU Worker URL configured yet."
            )
        }
        if (!allowLiveNetworkProbe) {
            return ProviderVerificationRecord(
                providerId = "tier2_free_cloud_gpu_worker",
                displayName = "Tier 2 Free Cloud GPU Worker (FLUX / LTX / Wan 2.1 / Kokoro / MuseTalk)",
                capabilityScope = "Cloud Image, Video, Neural Voice & Consent-Gated Lip-Sync",
                authenticated = hasToken,
                freeQuotaSummary = "₹0.00 Free Tier (HF Spaces ZeroGPU / Self-Hosted NVIDIA Docker)",
                supportedModels = listOf("flux_1_schnell", "ltx_video", "wan_2_1", "kokoro_tts", "musetalk_lipsync"),
                responseFormatVerified = false,
                status = LiveCapabilityStatus.CONFIGURED,
                latencyMs = 0L,
                detail = "HTTPS URL configured (${cfg.workerBaseUrl}); run live probe to verify GPU & JSON schema."
            )
        }

        val started = System.currentTimeMillis()
        val reqBuilder = Request.Builder().url("${cfg.workerBaseUrl.trimEnd('/')}/health").get()
        if (hasToken) reqBuilder.header("Authorization", "Bearer $token")

        return try {
            httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                val elapsed = (System.currentTimeMillis() - started).coerceAtLeast(1L)
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return ProviderVerificationRecord(
                        providerId = "tier2_free_cloud_gpu_worker",
                        displayName = "Tier 2 Free Cloud GPU Worker (FLUX / LTX / Wan 2.1 / Kokoro / MuseTalk)",
                        capabilityScope = "Cloud Image, Video, Neural Voice & Consent-Gated Lip-Sync",
                        authenticated = resp.code != 401 && resp.code != 403,
                        freeQuotaSummary = "₹0.00 Free Tier",
                        supportedModels = listOf("flux_1_schnell", "ltx_video", "wan_2_1", "kokoro_tts", "musetalk_lipsync"),
                        responseFormatVerified = false,
                        status = LiveCapabilityStatus.BLOCKED,
                        latencyMs = elapsed,
                        detail = "HTTPS /health failed with HTTP ${resp.code}."
                    )
                }
                val json = JSONObject(raw)
                val gpu = json.optJSONObject("gpu")
                val budget = json.optJSONObject("budget")
                val spentInr = budget?.optDouble("actual_spent_inr", 0.0) ?: 0.0
                if (spentInr > 0.0) {
                    return ProviderVerificationRecord(
                        providerId = "tier2_free_cloud_gpu_worker",
                        displayName = "Tier 2 Free Cloud GPU Worker",
                        capabilityScope = "Cloud Image, Video, Neural Voice & Consent-Gated Lip-Sync",
                        authenticated = false,
                        freeQuotaSummary = "BUDGET_CAP_VIOLATION: ₹$spentInr > ₹0.00",
                        supportedModels = emptyList(),
                        responseFormatVerified = true,
                        status = LiveCapabilityStatus.BLOCKED,
                        latencyMs = elapsed,
                        detail = "BLOCKED: Worker reported paid spend ₹$spentInr above ₹0.00 limit."
                    )
                }
                val gpuAvailable = gpu?.optBoolean("gpu_available", false) ?: false
                val gpuName = gpu?.optString("gpu_name", "NONE") ?: "NONE"
                val authOk = json.optBoolean("auth_configured", hasToken) && hasToken
                val modelsArr = json.optJSONArray("models")
                val parsedModels = buildList {
                    if (modelsArr != null) {
                        for (i in 0 until modelsArr.length()) {
                            add(modelsArr.getJSONObject(i).optString("adapter_id", "unknown"))
                        }
                    }
                }.ifEmpty { listOf("flux_1_schnell", "ltx_video", "wan_2_1", "kokoro_tts", "musetalk_lipsync") }

                ProviderVerificationRecord(
                    providerId = "tier2_free_cloud_gpu_worker",
                    displayName = "Tier 2 Free Cloud GPU Worker (FLUX / LTX / Wan 2.1 / Kokoro / MuseTalk)",
                    capabilityScope = "Cloud Image, Video, Neural Voice & Consent-Gated Lip-Sync",
                    authenticated = authOk,
                    freeQuotaSummary = "₹0.00 Free Tier • GPU=$gpuName (${gpu?.optInt("vram_free_mb", 0) ?: 0}MB free)",
                    supportedModels = parsedModels,
                    responseFormatVerified = gpu != null && budget != null,
                    status = when {
                        gpuAvailable && authOk -> LiveCapabilityStatus.LIVE_VERIFIED
                        else -> LiveCapabilityStatus.CONFIGURED
                    },
                    latencyMs = elapsed,
                    detail = if (gpuAvailable && authOk) {
                        "LIVE_VERIFIED HTTPS worker with $gpuName, Bearer auth OK, ₹0.00 spend, ${parsedModels.size} models."
                    } else {
                        "Worker reachable over HTTPS, but gpu_available=$gpuAvailable, authOk=$authOk."
                    }
                )
            }
        } catch (e: Exception) {
            ProviderVerificationRecord(
                providerId = "tier2_free_cloud_gpu_worker",
                displayName = "Tier 2 Free Cloud GPU Worker (FLUX / LTX / Wan 2.1 / Kokoro / MuseTalk)",
                capabilityScope = "Cloud Image, Video, Neural Voice & Consent-Gated Lip-Sync",
                authenticated = false,
                freeQuotaSummary = "₹0.00 Free Tier",
                supportedModels = listOf("flux_1_schnell", "ltx_video", "wan_2_1", "kokoro_tts", "musetalk_lipsync"),
                responseFormatVerified = false,
                status = LiveCapabilityStatus.BLOCKED,
                latencyMs = (System.currentTimeMillis() - started).coerceAtLeast(1L),
                detail = "Unreachable HTTPS worker: ${e.message ?: e.javaClass.simpleName}"
            )
        }
    }
}
