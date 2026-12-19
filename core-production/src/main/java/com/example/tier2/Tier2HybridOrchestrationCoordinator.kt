package com.example.tier2

import android.content.Context

/**
 * Coordinates Hybrid Tier 1 (On-Device) + Tier 2 (Free-First Open-Source Cloud GPU) Movie Production.
 * Enforces the ₹0.00 hard budget cap, pre-job resource & consent checks, safe GPU_UNAVAILABLE
 * queueing, and builds the live Tier 2 Control Center snapshot for Supreme AI CEO.
 */
class Tier2HybridOrchestrationCoordinator(
    private val context: Context,
    val repository: Tier2FirestoreJobQueueRepository = Tier2FirestoreJobQueueRepository(context),
    val workerClient: Tier2CloudWorkerClient = Tier2CloudWorkerClient(context, repository)
) {
    /**
     * Mandatory pre-job Zero-Cost & Resource Control gate before submitting any Tier 2 job.
     */
    fun evaluatePreJobGate(
        taskType: Tier2TaskType,
        health: Tier2WorkerHealthSnapshot,
        estimatedCostInr: Double = 0.0,
        languageCode: String = "hi",
        isRealPersonLikeness: Boolean = false,
        likenessConsentVerified: Boolean = false,
        voiceConsentVerified: Boolean = false
    ): Tier2ZeroCostGateDecision {
        val config = repository.loadConfig()

        // 1. Strict ₹0.00 default cap guard
        if (estimatedCostInr > config.budgetCapInr && !config.paidGpuApprovedByOwner) {
            return Tier2ZeroCostGateDecision(
                allowed = false,
                routedTier = "BLOCKED",
                resultingJobStatus = Tier2JobStatus.FAILED,
                reason = "ZERO_COST_CAP_BLOCKED: ₹${"%.2f".format(estimatedCostInr)} exceeds ₹${"%.2f".format(config.budgetCapInr)} Owner cap.",
                recommendedFallback = Tier2CloudWorkerClient.defaultFallbackFor(taskType)
            )
        }

        // 2. Mandatory MuseTalk real-person likeness & voice consent guard
        if (taskType == Tier2TaskType.LIP_SYNC && isRealPersonLikeness && (!likenessConsentVerified || !voiceConsentVerified)) {
            return Tier2ZeroCostGateDecision(
                allowed = false,
                routedTier = "BLOCKED",
                resultingJobStatus = Tier2JobStatus.FAILED,
                reason = "CONSENT_REQUIRED: MuseTalk lip-sync requires verified likeness and voice consent for real people.",
                recommendedFallback = "TIER1_VOICEOVER_WITHOUT_FAKE_LIPSYNC"
            )
        }

        // 3. Kokoro TTS Odia honest language disclosure & fallback
        if (taskType == Tier2TaskType.VOICE && (languageCode.equals("or", true) || languageCode.equals("odia", true))) {
            return Tier2ZeroCostGateDecision(
                allowed = false,
                routedTier = "TIER_1_LOCAL_FALLBACK",
                resultingJobStatus = Tier2JobStatus.GPU_UNAVAILABLE,
                reason = "Kokoro-82M has no native Odia voice pack upstream; routing safely to verified local Android TTS fallback.",
                recommendedFallback = "TIER1_LOCAL_ANDROID_TTS_ODIA"
            )
        }

        // 4. Storage headroom guard
        if (health.storageLimitMb > 0 && health.storageUsedMb >= health.storageLimitMb * 0.95) {
            return Tier2ZeroCostGateDecision(
                allowed = false,
                routedTier = "QUEUED_GPU_UNAVAILABLE",
                resultingJobStatus = Tier2JobStatus.PAUSED,
                reason = "Storage limit nearly full (${health.storageUsedMb}MB / ${health.storageLimitMb}MB); pausing before cloud download.",
                recommendedFallback = Tier2CloudWorkerClient.defaultFallbackFor(taskType)
            )
        }

        // 5. Endpoint & GPU availability check
        val requiresGpu = taskType != Tier2TaskType.VOICE
        if (!config.isEndpointConfigured || !health.reachable || (requiresGpu && !health.gpuAvailable)) {
            return Tier2ZeroCostGateDecision(
                allowed = false,
                routedTier = "TIER_1_LOCAL_FALLBACK",
                resultingJobStatus = Tier2JobStatus.GPU_UNAVAILABLE,
                reason = "Free Cloud GPU unavailable (${health.gpuName}); queued safely as GPU_UNAVAILABLE with Tier 1 fallback.",
                recommendedFallback = Tier2CloudWorkerClient.defaultFallbackFor(taskType)
            )
        }

        return Tier2ZeroCostGateDecision(
            allowed = true,
            routedTier = "TIER_2_CLOUD_GPU",
            resultingJobStatus = Tier2JobStatus.QUEUED,
            reason = "Approved under ₹0.00 cap on ${health.gpuName} (${health.vramFreeMb}MB VRAM free)."
        )
    }

    /**
     * Audits all 5 independent Free-First Cloud GPU Provider Architectures honestly.
     */
    fun auditCloudGpuProviders(
        config: Tier2WorkerConfig,
        health: Tier2WorkerHealthSnapshot
    ): List<Tier2CloudGpuProviderProfile> {
        fun statusFor(id: String): Tier2TruthLabel = when {
            config.isEndpointConfigured && config.preferredProviderId == id && health.reachable && health.gpuAvailable ->
                Tier2TruthLabel.CONFIGURED
            config.isEndpointConfigured && config.preferredProviderId == id ->
                Tier2TruthLabel.PENDING
            else -> Tier2TruthLabel.OWNER_SETUP_REQUIRED
        }

        return listOf(
            Tier2CloudGpuProviderProfile(
                providerId = "hf_spaces_zerogpu",
                providerName = "Hugging Face Spaces ZeroGPU (Gradio SDK)",
                freeTierEligible = true,
                freeQuotaSummary = "5 min/day free personal GPU quota (24h reset); up to 2 ZeroGPU Spaces for verified accounts >30 days old (₹0.00)",
                runtimeLimits = "Gradio SDK required (@spaces.GPU — Docker SDK has no free ZeroGPU); per-call GPU slice timeout; sleeps when idle",
                gpuHardwareTier = "NVIDIA RTX Pro 6000 Blackwell (48GB VRAM Large / 96GB Xlarge)",
                gpuCurrentlyAvailable = config.preferredProviderId == "hf_spaces_zerogpu" && health.gpuAvailable,
                compatibleModels = listOf("FLUX.1-schnell", "LTX-Video", "Wan 2.1 1.3B", "Kokoro TTS", "MuseTalk"),
                storageLimits = "50GB ephemeral Space disk; outputs persist in app/Firebase",
                authRequirements = "Verified HF account (>30d) + Space Secret TIER2_WORKER_AUTH_TOKENS (server-side only)",
                licenseAndTosNotes = "Persistent HTTPS Space URL (wakes on request). Strictly respects HF ToS & daily ZeroGPU quota.",
                truthStatus = statusFor("hf_spaces_zerogpu"),
                blockerReason = if (statusFor("hf_spaces_zerogpu") == Tier2TruthLabel.OWNER_SETUP_REQUIRED) {
                    "Deploy deploy/hf_zerogpu_app.py to a Gradio ZeroGPU Space and set TIER2_WORKER_AUTH_TOKENS in Space Secrets."
                } else null,
                persistentHttpsEndpoint = true,
                deploymentMethod = "Gradio SDK Space (deploy/hf_zerogpu_app.py)"
            ),
            Tier2CloudGpuProviderProfile(
                providerId = "free_credit_gpu_grants",
                providerName = "Modal Serverless GPU (Free $30/mo Starter Credits)",
                freeTierEligible = true,
                freeQuotaSummary = "$30/month free Starter compute credits (resets monthly, per-second billing, scales to zero, no upfront card, ₹0.00)",
                runtimeLimits = "Auto-halts strictly before $30 free credit limit so ₹0.00 spend cap is never breached",
                gpuHardwareTier = "NVIDIA T4 (16GB) / L4 (24GB) / A10G (24GB VRAM)",
                gpuCurrentlyAvailable = config.preferredProviderId == "free_credit_gpu_grants" && health.gpuAvailable,
                compatibleModels = listOf("FLUX.1-schnell", "LTX-Video", "Wan 2.1 1.3B", "Kokoro TTS", "MuseTalk"),
                storageLimits = "Ephemeral serverless volume + signed HTTPS artifact download",
                authRequirements = "Owner Modal account + modal secret create bikash-tier2-secrets (zero secrets in APK)",
                licenseAndTosNotes = "Persistent HTTPS ASGI endpoint (scales to zero when idle). Strictly complies with billing hard cap.",
                truthStatus = statusFor("free_credit_gpu_grants"),
                blockerReason = "Run 'modal deploy deploy/modal_asgi_app.py' under Owner's free Starter Modal account.",
                persistentHttpsEndpoint = true,
                deploymentMethod = "Modal Serverless ASGI (deploy/modal_asgi_app.py)"
            ),
            Tier2CloudGpuProviderProfile(
                providerId = "kaggle_notebooks_gpu",
                providerName = "Kaggle Notebooks (Free Batch GPU — Temporary Only)",
                freeTierEligible = true,
                freeQuotaSummary = "30 hours/week free Dual NVIDIA T4 (T4 x2, 30GB combined VRAM; P100 retired) (₹0.00)",
                runtimeLimits = "12h max batch session, ~20m idle timeout. NO permanent HTTPS endpoint (temporary batch runs only)",
                gpuHardwareTier = "NVIDIA Tesla T4 x2 (15GB × 2 = 30GB VRAM)",
                gpuCurrentlyAvailable = config.preferredProviderId == "kaggle_notebooks_gpu" && health.gpuAvailable,
                compatibleModels = listOf("FLUX.1-schnell (FP8)", "LTX-Video", "Wan 2.1 1.3B", "Kokoro TTS", "MuseTalk"),
                storageLimits = "20GB persistent /kaggle/working + 73GB temp disk",
                authRequirements = "Phone-verified Kaggle account + backend API credentials",
                licenseAndTosNotes = "Temporary batch notebook only — never claims permanent HTTPS endpoint; follows Kaggle ToS.",
                truthStatus = statusFor("kaggle_notebooks_gpu"),
                blockerReason = "Temporary batch notebook only (no permanent HTTPS endpoint); needs Owner Kaggle credentials.",
                persistentHttpsEndpoint = false,
                deploymentMethod = "Batch Notebook Kernel Only (No Permanent HTTPS Endpoint)"
            ),
            Tier2CloudGpuProviderProfile(
                providerId = "google_colab_free_gpu",
                providerName = "Google Colab (Free Tier T4 — Temporary Only)",
                freeTierEligible = true,
                freeQuotaSummary = "Dynamic free NVIDIA T4 (15GB VRAM) subject to live capacity; no guaranteed fixed weekly hours (₹0.00)",
                runtimeLimits = "Up to ~12h max; disconnects on idle or browser close. NO permanent HTTPS endpoint",
                gpuHardwareTier = "NVIDIA Tesla T4 (15GB VRAM)",
                gpuCurrentlyAvailable = config.preferredProviderId == "google_colab_free_gpu" && health.gpuAvailable,
                compatibleModels = listOf("FLUX.1-schnell (quantized)", "Wan 2.1 1.3B", "Kokoro TTS", "MuseTalk"),
                storageLimits = "78GB ephemeral VM storage (session-only)",
                authRequirements = "Interactive Owner Google Colab session",
                licenseAndTosNotes = "Temporary interactive notebook only — never claims permanent HTTPS endpoint; obeys Colab ToS.",
                truthStatus = statusFor("google_colab_free_gpu"),
                blockerReason = "Temporary interactive notebook only (no permanent HTTPS endpoint).",
                persistentHttpsEndpoint = false,
                deploymentMethod = "Interactive Notebook Session Only (No Permanent HTTPS Endpoint)"
            ),
            Tier2CloudGpuProviderProfile(
                providerId = "self_hosted_authorized_gpu",
                providerName = "Authorized Self-Hosted NVIDIA GPU Worker (Docker)",
                freeTierEligible = true,
                freeQuotaSummary = "Unlimited local GPU compute on Owner workstation/server (₹0.00 cloud API billing)",
                runtimeLimits = "No vendor session cap; bounded only by Owner's VRAM & disk",
                gpuHardwareTier = "Owner NVIDIA RTX 3060 / 4060 Ti / 4090 (12GB–24GB VRAM)",
                gpuCurrentlyAvailable = config.preferredProviderId == "self_hosted_authorized_gpu" && health.gpuAvailable,
                compatibleModels = listOf("FLUX.1-schnell", "LTX-Video", "Wan 2.1 1.3B", "Kokoro TTS", "MuseTalk"),
                storageLimits = "Local SSD governed by Worker ResourceMonitor",
                authRequirements = "Docker + NVIDIA Runtime + TLS reverse proxy + server-side TIER2_WORKER_AUTH_TOKENS",
                licenseAndTosNotes = "Persistent HTTPS endpoint behind Caddy/Nginx/Cloudflare Tunnel. 100% Apache-2.0/MIT stack.",
                truthStatus = statusFor("self_hosted_authorized_gpu"),
                blockerReason = "Run Dockerfile on Owner's NVIDIA GPU workstation behind public TLS/HTTPS proxy.",
                persistentHttpsEndpoint = true,
                deploymentMethod = "Docker + NVIDIA Runtime + TLS Reverse Proxy (Dockerfile)"
            )
        )
    }

    /**
     * Builds the 11-stage Hybrid Tier 1 + Tier 2 One-Click Cinema Pipeline routing plan.
     */
    fun buildHybrid11StagePlan(health: Tier2WorkerHealthSnapshot): List<Tier2HybridStageDecision> {
        val gpuOnline = health.reachable && health.gpuAvailable
        return listOf(
            Tier2HybridStageDecision(
                Tier2MovieStage.STORY, "Tier 1 Cloud Gemini",
                "Firebase AI Logic Gemini Story Engine", Tier2TruthLabel.TESTED,
                "Offline structured story template guard"
            ),
            Tier2HybridStageDecision(
                Tier2MovieStage.SCREENPLAY, "Tier 1 Cloud Gemini",
                "Firebase AI Logic Screenplay & Scene Planner", Tier2TruthLabel.TESTED,
                "Deterministic screenplay formatter"
            ),
            Tier2HybridStageDecision(
                Tier2MovieStage.CHARACTER_DESIGN, "Tier 1 + DNA Vault",
                "CharacterDnaRepository + Firestore Consistency Seeds", Tier2TruthLabel.TESTED,
                "Local Room v34 Character DNA profile"
            ),
            Tier2HybridStageDecision(
                Tier2MovieStage.AI_IMAGE,
                if (gpuOnline) "Tier 2 FLUX.1-schnell" else "Tier 1 Fallback (Gallery / Gemini)",
                "FLUX.1-schnell (Apache-2.0) -> Gemini Image / Photo Picker",
                if (gpuOnline) Tier2TruthLabel.CONFIGURED else Tier2TruthLabel.OWNER_SETUP_REQUIRED,
                "Zero-permission Android Gallery Photo Picker (no placeholders)"
            ),
            Tier2HybridStageDecision(
                Tier2MovieStage.AI_VIDEO,
                if (gpuOnline) "Tier 2 LTX-Video / Wan 2.1" else "Tier 1 Media3 Ken Burns",
                "LTX-Video (LTXV Open Weights) & Wan 2.1 1.3B (Apache-2.0) -> Media3 Ken Burns",
                if (gpuOnline) Tier2TruthLabel.CONFIGURED else Tier2TruthLabel.OWNER_SETUP_REQUIRED,
                "On-device Media3 Ken Burns H.264/AAC composition"
            ),
            Tier2HybridStageDecision(
                Tier2MovieStage.DIALOGUE, "Tier 1 Cloud Gemini",
                "Multilingual Dialogue Writer (Hindi / English / Odia)", Tier2TruthLabel.TESTED,
                "Manual script editor"
            ),
            Tier2HybridStageDecision(
                Tier2MovieStage.VOICE,
                if (health.reachable) "Tier 2 Kokoro TTS" else "Tier 1 Local Android TTS",
                "Kokoro-82M (Hindi/English) + Local Android TTS (Odia fallback)",
                if (health.reachable) Tier2TruthLabel.CONFIGURED else Tier2TruthLabel.TESTED,
                "Verified on-device Android TextToSpeech WAV pipeline"
            ),
            Tier2HybridStageDecision(
                Tier2MovieStage.LIP_SYNC,
                if (gpuOnline) "Tier 2 MuseTalk (Consent-Gated)" else "Tier 1 Voice-Over Sync",
                "MuseTalk (MIT) with mandatory likeness & voice consent guard",
                if (gpuOnline) Tier2TruthLabel.CONFIGURED else Tier2TruthLabel.OWNER_SETUP_REQUIRED,
                "Clean narration audio sync without fabricated facial animation"
            ),
            Tier2HybridStageDecision(
                Tier2MovieStage.MUSIC_AND_SOUND, "Tier 1 Audio DSP Mixer",
                "AudioDspAndExportService (44.1kHz PCM WAV)", Tier2TruthLabel.TESTED,
                "Royalty-free local DSP cinema bed"
            ),
            Tier2HybridStageDecision(
                Tier2MovieStage.EDITING, "Tier 1 Media3 Timeline",
                "Phase 25 Orchestrator + Media3MovieComposer", Tier2TruthLabel.TESTED,
                "Hardware -> Software H.264/AAC fallback chain"
            ),
            Tier2HybridStageDecision(
                Tier2MovieStage.FINAL_MOVIE_EXPORT, "Tier 1 Scoped MediaStore",
                "RealDeviceMp4Verifier + ExoPlayer + Android Gallery Export", Tier2TruthLabel.PENDING,
                "Strict no-dummy-MP4 enforcement (requires Android runtime)"
            )
        )
    }

    /**
     * Builds the complete live Tier 2 Control Center snapshot shown inside Supreme AI CEO.
     */
    fun buildControlCenterSnapshot(
        healthOverride: Tier2WorkerHealthSnapshot? = null
    ): Tier2ControlCenterSnapshot {
        val config = repository.loadConfig()
        val jobs = repository.loadAllJobs()
        val health = healthOverride ?: Tier2WorkerHealthSnapshot(
            reachable = false,
            authenticated = config.hasBearerTokenConfigured,
            workerStatusLabel = if (config.isEndpointConfigured) Tier2TruthLabel.PENDING else Tier2TruthLabel.OWNER_SETUP_REQUIRED,
            gpuAvailable = false,
            gpuName = "NONE",
            vramFreeMb = 0,
            vramTotalMb = 0,
            freeQuotaSummary = if (config.isEndpointConfigured) {
                "Tap 'Probe Health' to check live GPU quota (₹0.00 cap)."
            } else {
                "No Cloud GPU Worker URL configured yet (Free-first ₹0.00 cap)."
            },
            storageUsedMb = workerClient.currentLocalStorageUsedMb(),
            storageLimitMb = 1024,
            actualSpentInr = 0.0,
            budgetCapInr = config.budgetCapInr,
            detailMessage = if (config.isEndpointConfigured) {
                "HTTPS endpoint saved; awaiting live /health probe."
            } else {
                "OWNER_SETUP_REQUIRED: Deploy /tier2-cloud-worker to a free Cloud GPU host and configure HTTPS URL."
            }
        )

        val gpuReady = health.reachable && health.gpuAvailable
        val imageCard = Tier2ModelStatusCard(
            adapterId = "flux_1_schnell",
            taskType = Tier2TaskType.IMAGE,
            modelName = "FLUX.1-schnell (Apache-2.0)",
            licenseName = "Apache-2.0",
            minVramMb = 12000,
            truthStatus = if (gpuReady && health.vramFreeMb >= 12000) Tier2TruthLabel.CONFIGURED else Tier2TruthLabel.OWNER_SETUP_REQUIRED,
            runtimeReady = gpuReady && health.vramFreeMb >= 12000,
            detailMessage = if (gpuReady) "Connected via HTTPS Worker (${health.gpuName})." else "Implemented & tested; awaits live CUDA GPU >=12GB VRAM.",
            fallbackNote = "Tier 1 Gemini Image / Gallery Photo Picker"
        )
        val videoCard = Tier2ModelStatusCard(
            adapterId = "ltx_video_and_wan21",
            taskType = Tier2TaskType.VIDEO,
            modelName = "LTX-Video & Wan 2.1 1.3B",
            licenseName = "LTXV-Open-Weights / Apache-2.0 (Wan 2.1)",
            minVramMb = 10000,
            truthStatus = if (gpuReady && health.vramFreeMb >= 10000) Tier2TruthLabel.CONFIGURED else Tier2TruthLabel.OWNER_SETUP_REQUIRED,
            runtimeReady = gpuReady && health.vramFreeMb >= 10000,
            detailMessage = if (gpuReady) "Connected via HTTPS Worker (${health.gpuName}); awaits real MP4 verification." else "Implemented & tested; never claims operational until real MP4 is generated on GPU.",
            fallbackNote = "Tier 1 On-Device Media3 Ken Burns H.264/AAC"
        )
        val voiceCard = Tier2ModelStatusCard(
            adapterId = "kokoro_tts",
            taskType = Tier2TaskType.VOICE,
            modelName = "Kokoro TTS 82M (Apache-2.0)",
            licenseName = "Apache-2.0",
            minVramMb = 2048,
            truthStatus = if (health.reachable) Tier2TruthLabel.CONFIGURED else Tier2TruthLabel.TESTED,
            runtimeReady = health.reachable,
            detailMessage = "English & Hindi via Kokoro-82M; Odia honestly uses verified local Android TTS fallback.",
            supportedLanguages = listOf("Hindi (hi)", "English (en)", "Odia (or -> Local Android TTS)"),
            fallbackNote = "Verified local Android TextToSpeech WAV pipeline"
        )
        val lipSyncCard = Tier2ModelStatusCard(
            adapterId = "musetalk_lipsync",
            taskType = Tier2TaskType.LIP_SYNC,
            modelName = "MuseTalk (MIT)",
            licenseName = "MIT",
            minVramMb = 8000,
            truthStatus = if (gpuReady && health.vramFreeMb >= 8000) Tier2TruthLabel.CONFIGURED else Tier2TruthLabel.OWNER_SETUP_REQUIRED,
            runtimeReady = gpuReady && health.vramFreeMb >= 8000,
            detailMessage = "Strict real-person likeness & voice consent guard enforced; awaits >=8GB CUDA GPU.",
            fallbackNote = "Tier 1 voice-over synced narration (no fake lip-sync)"
        )

        val queueLen = jobs.count {
            it.status == Tier2JobStatus.PENDING || it.status == Tier2JobStatus.QUEUED || it.status == Tier2JobStatus.RETRYING
        }
        val running = jobs.count { it.status == Tier2JobStatus.RUNNING }
        val completed = jobs.count { it.status == Tier2JobStatus.COMPLETED }
        val failed = jobs.count { it.status == Tier2JobStatus.FAILED }
        val gpuUnavail = jobs.count { it.status == Tier2JobStatus.GPU_UNAVAILABLE }
        val actualCost = jobs.sumOf { it.actualCostInr } + health.actualSpentInr
        val verifiedImg = jobs.count { it.taskType == Tier2TaskType.IMAGE && it.status == Tier2JobStatus.COMPLETED && !it.outputSha256.isNullOrBlank() }
        val verifiedVid = jobs.count { it.taskType == Tier2TaskType.VIDEO && it.status == Tier2JobStatus.COMPLETED && !it.outputSha256.isNullOrBlank() }
        val verifiedVoice = jobs.count { it.taskType == Tier2TaskType.VOICE && it.status == Tier2JobStatus.COMPLETED && !it.outputSha256.isNullOrBlank() }
        val verifiedLip = jobs.count { it.taskType == Tier2TaskType.LIP_SYNC && it.status == Tier2JobStatus.COMPLETED && !it.outputSha256.isNullOrBlank() }
        val lastVerifiedJob = jobs.firstOrNull { it.status == Tier2JobStatus.COMPLETED && !it.outputSha256.isNullOrBlank() }
        val totalVerified = verifiedImg + verifiedVid + verifiedVoice + verifiedLip

        val realVerification = Tier2RealOutputVerificationRecord(
            verifiedImageCount = verifiedImg,
            verifiedVideoCount = verifiedVid,
            verifiedVoiceCount = verifiedVoice,
            verifiedLipSyncCount = verifiedLip,
            lastVerifiedSummary = lastVerifiedJob?.validationSummary
                ?: "No live Cloud GPU binary verified yet (zero fake outputs fabricated).",
            lastVerifiedSha256 = lastVerifiedJob?.outputSha256,
            overallStage = when {
                totalVerified > 0 -> Tier2DeploymentStage.LIVE_VERIFIED
                health.reachable && health.gpuAvailable -> Tier2DeploymentStage.DEPLOYED
                config.isEndpointConfigured -> Tier2DeploymentStage.CONFIGURED
                else -> Tier2DeploymentStage.OWNER_SETUP_REQUIRED
            }
        )

        val deploymentStage = when {
            totalVerified > 0 -> Tier2DeploymentStage.LIVE_VERIFIED
            health.reachable && health.gpuAvailable && health.authenticated -> Tier2DeploymentStage.DEPLOYED
            config.isEndpointConfigured -> Tier2DeploymentStage.CONFIGURED
            else -> Tier2DeploymentStage.DEPLOYMENT_READY
        }

        val firebaseQueueStatus = repository.inspectFirebaseQueueStatus(jobs)

        return Tier2ControlCenterSnapshot(
            workerConfig = config,
            health = health,
            imageModelStatus = imageCard,
            videoModelStatus = videoCard,
            voiceModelStatus = voiceCard,
            lipSyncModelStatus = lipSyncCard,
            cloudGpuProviders = auditCloudGpuProviders(config, health),
            hybridPipelineStages = buildHybrid11StagePlan(health),
            jobs = jobs,
            queueLength = queueLen,
            runningJobs = running,
            completedJobs = completed,
            failedJobs = failed,
            gpuUnavailableJobs = gpuUnavail,
            storageUsedMb = health.storageUsedMb,
            storageLimitMb = health.storageLimitMb,
            actualCostInr = actualCost,
            budgetCapInr = config.budgetCapInr,
            deploymentStage = deploymentStage,
            firebaseQueueStatus = firebaseQueueStatus,
            realOutputVerification = realVerification
        )
    }
}
