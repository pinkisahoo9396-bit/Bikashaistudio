package com.example.globalstudio

/**
 * Supreme Autonomous Self-Resourceful AI System domain models.
 * Grounded in verified public free-tier documentation (no fabricated account access,
 * no unauthorized resource usage, strict ZERO_COST_CAP = ₹0.00).
 */
object SelfResourceConstants {
    const val STORE_DIR_NAME = "self_resourceful_ai"
    const val STATUS_FILE_NAME = "SELF_RESOURCEFUL_AI_STATUS.json"
    const val ZERO_COST_CAP_INR = 0.0
    const val PRIORITY_ROADMAP_HI =
        "प्राथमिकता: 1) Resource Discovery व Execution Engine → 2) Mission 69 MP4 Android पर चलाना → 3) Gallery Export → 4) PaAbXstreem रिलीज़ तैयारी।"
    const val SAFETY_BOUNDARY_HI =
        "AI केवल अधिकृत मुफ्त संसाधनों का उपयोग करता है। किसी बाहरी कंपनी का अकाउंट, कार्ड, भुगतान या GPU बिना मालिक की अनुमति के उपयोग नहीं होगा।"
}

enum class ResourceCategory(val label: String) {
    FREE_GPU("Free GPU"),
    FREE_AI_INFERENCE("AI Inference"),
    OPEN_SOURCE_VIDEO_MODEL("Video Models"),
    FREE_CLOUD_COMPUTE("Cloud Compute"),
    FREE_STORAGE("Storage"),
    FREE_ANDROID_EMULATOR("Android Emulator"),
    FREE_CI_CD("CI/CD"),
    FREE_TESTING_SERVICE("Testing"),
    OPEN_SOURCE_EDITING_RENDER("Editing & Render"),
    FREE_VOICE_SUBTITLE("Voice & Subtitles")
}

enum class SelfResourceAccessStatus(val label: String) {
    AVAILABLE_ON_DEVICE("ON-DEVICE READY"),
    DOCUMENTED_FREE_TIER_OWNER_AUTH_REQUIRED("FREE TIER • OWNER AUTH"),
    BEST_EFFORT_LIMITED_QUOTA("BEST-EFFORT QUOTA"),
    CARD_REQUIRED_BLOCKED_BY_ZERO_CAP("CARD REQUIRED • BLOCKED")
}

data class FreeResourceEntry(
    val id: String,
    val name: String,
    val category: ResourceCategory,
    val quotaSummary: String,
    val limitations: String,
    val accessStatus: SelfResourceAccessStatus,
    val fallbackResourceId: String? = null,
    val requiresPaymentCard: Boolean = false,
    val verifiedLiveAccess: Boolean = false,
    val documentationUrl: String
)

data class SelfResourcefulRole(
    val id: String,
    val title: String,
    val responsibilityHi: String,
    val linkedRoute: String
)

enum class CheckpointJobStatus {
    QUEUED,
    RUNNING,
    CHECKPOINT_SAVED,
    SWITCHED_TO_FALLBACK,
    COMPLETED,
    BLOCKED_NO_FREE_RESOURCE
}

data class ResourceJobCheckpoint(
    val jobId: String,
    val title: String,
    val resourceId: String,
    val totalChunks: Int,
    val completedChunks: Int,
    val status: CheckpointJobStatus,
    val lastError: String? = null,
    val recoveryAttempts: Int = 0,
    val updatedAtMs: Long = System.currentTimeMillis()
)

object SelfResourcefulRoleRegistry {
    val ALL_11_ROLES: List<SelfResourcefulRole> = listOf(
        SelfResourcefulRole("sr_01", "AI Resource Manager", "मुफ्त GPU, Cloud और Compute संसाधन खोजना", "GPU_GRANTS_CENTER"),
        SelfResourcefulRole("sr_02", "Genius Software Engineer", "कोडिंग, विकास और बग सुधार", "SUPREME_SAMYAM_BRAIN"),
        SelfResourcefulRole("sr_03", "AI Research Brain", "नई तकनीक और समाधान खोजना", "SELF_EVOLVING_AI"),
        SelfResourcefulRole("sr_04", "AI Film Director", "फिल्म और सीरियल बनाना", "SCRIPT_TO_CINEMA"),
        SelfResourcefulRole("sr_05", "AI Motion Studio", "Motion Detection और Character Animation", "MOVIE_TRANSFORMATION_STUDIO"),
        SelfResourcefulRole("sr_06", "AI Production Manager", "Editing, Sound, VFX और Rendering", "POST_PRODUCTION"),
        SelfResourcefulRole("sr_07", "AI OTT Manager", "PaAbXstreem पर रिलीज की तैयारी", "PAABXSTREEM_OTT"),
        SelfResourcefulRole("sr_08", "AI Marketing CEO", "प्रचार और ग्राहक खोजना", "MARKETING_REVENUE_CENTER"),
        SelfResourcefulRole("sr_09", "AI Finance Manager", "कमाई और खर्च का हिसाब", "FINANCE_CEO_CENTER"),
        SelfResourcefulRole("sr_10", "AI Recovery Engineer", "तकनीकी समस्याएँ पहचानना और सुधारना", "SUPREME_SAMYAM_BRAIN"),
        SelfResourcefulRole("sr_11", "AI Testing Manager", "Emulator और Cloud Device Testing", "AUTONOMOUS_QA_CENTER")
    )
}

/**
 * Real free-tier & open-source catalog grounded in official 2026 documentation.
 * NOTE: verifiedLiveAccess stays false for external cloud accounts until Owner signs in/authorizes.
 */
object SelfResourcefulResourceCatalog {
    val ALL_RESOURCES: List<FreeResourceEntry> = listOf(
        FreeResourceEntry(
            id = "res_hf_zerogpu",
            name = "Hugging Face ZeroGPU (Gradio SDK)",
            category = ResourceCategory.FREE_GPU,
            quotaSummary = "5 min/day free account (2 min unauth); rolling 24h reset; max 2 free Spaces",
            limitations = "Requires Gradio 4+ SDK and @spaces.GPU; billed on reserved max duration (default 60s).",
            accessStatus = SelfResourceAccessStatus.DOCUMENTED_FREE_TIER_OWNER_AUTH_REQUIRED,
            fallbackResourceId = "res_kaggle_t4",
            documentationUrl = "https://huggingface.co/docs/hub/spaces-zerogpu"
        ),
        FreeResourceEntry(
            id = "res_kaggle_t4",
            name = "Kaggle Notebooks (GPU T4 x2)",
            category = ResourceCategory.FREE_GPU,
            quotaSummary = "30 hours/week free GPU (phone-verified); resets Sat 00:00 UTC",
            limitations = "12h max session; 60m idle timeout; interactive/batch only, not 24/7 API host.",
            accessStatus = SelfResourceAccessStatus.DOCUMENTED_FREE_TIER_OWNER_AUTH_REQUIRED,
            fallbackResourceId = "res_colab_t4",
            documentationUrl = "https://www.kaggle.com/docs/notebooks"
        ),
        FreeResourceEntry(
            id = "res_colab_t4",
            name = "Google Colab Free Tier (T4)",
            category = ResourceCategory.FREE_GPU,
            quotaSummary = "Intermittent free NVIDIA T4 (~15 GB VRAM); max 12h session",
            limitations = "Dynamic cooldowns & aggressive idle disconnects; no uptime guarantee.",
            accessStatus = SelfResourceAccessStatus.BEST_EFFORT_LIMITED_QUOTA,
            fallbackResourceId = null,
            documentationUrl = "https://research.google.com/colaboratory/faq.html"
        ),
        FreeResourceEntry(
            id = "res_firebase_ai_logic",
            name = "Firebase AI Logic (Gemini)",
            category = ResourceCategory.FREE_AI_INFERENCE,
            quotaSummary = "Configured in app without hardcoded API keys; protected by App Check",
            limitations = "Requires live Google Sign-In/network & Firebase project quota.",
            accessStatus = SelfResourceAccessStatus.DOCUMENTED_FREE_TIER_OWNER_AUTH_REQUIRED,
            documentationUrl = "https://firebase.google.com/docs/ai-logic"
        ),
        FreeResourceEntry(
            id = "res_wan21_13b",
            name = "Wan2.1 T2V-1.3B (Apache 2.0)",
            category = ResourceCategory.OPEN_SOURCE_VIDEO_MODEL,
            quotaSummary = "Open-source video model (~8–16 GB VRAM); fits free T4 with offload",
            limitations = "480p/720p short clips; 14B variant needs 40–80 GB VRAM (paid/enterprise).",
            accessStatus = SelfResourceAccessStatus.BEST_EFFORT_LIMITED_QUOTA,
            fallbackResourceId = "res_ltx_video",
            documentationUrl = "https://github.com/Wan-Video/Wan2.1"
        ),
        FreeResourceEntry(
            id = "res_ltx_video",
            name = "LTX-Video (Open-Weights)",
            category = ResourceCategory.OPEN_SOURCE_VIDEO_MODEL,
            quotaSummary = "Fast inference (~8–16 GB VRAM base); runs on T4 / Colab / Kaggle",
            limitations = "Higher resolutions need 24–32 GB+ VRAM.",
            accessStatus = SelfResourceAccessStatus.BEST_EFFORT_LIMITED_QUOTA,
            fallbackResourceId = "res_cogvideox_5b",
            documentationUrl = "https://github.com/Lightricks/LTX-Video"
        ),
        FreeResourceEntry(
            id = "res_cogvideox_5b",
            name = "CogVideoX-5B (Apache 2.0)",
            category = ResourceCategory.OPEN_SOURCE_VIDEO_MODEL,
            quotaSummary = "Prompt-faithful video model (~16 GB VRAM with 8-bit quantization)",
            limitations = "Slower per clip than LTX-Video; requires GPU offload on 15 GB T4.",
            accessStatus = SelfResourceAccessStatus.BEST_EFFORT_LIMITED_QUOTA,
            documentationUrl = "https://github.com/THUDM/CogVideoX"
        ),
        FreeResourceEntry(
            id = "res_gh_actions",
            name = "GitHub Actions CI/CD",
            category = ResourceCategory.FREE_CI_CD,
            quotaSummary = "Public repo: unlimited free Linux; Private: 2,000 min/mo ($12 allowance)",
            limitations = "No GPU runners on free tier; blocked at quota if no card added.",
            accessStatus = SelfResourceAccessStatus.DOCUMENTED_FREE_TIER_OWNER_AUTH_REQUIRED,
            documentationUrl = "https://docs.github.com/en/billing/managing-billing-for-github-actions"
        ),
        FreeResourceEntry(
            id = "res_firebase_firestore",
            name = "Firebase Firestore (Spark Plan)",
            category = ResourceCategory.FREE_CLOUD_COMPUTE,
            quotaSummary = "1 GiB stored, 50k reads/day, 20k writes/day, 10 GiB/mo egress",
            limitations = "1 free DB/project; backups/PITR require paid Blaze plan.",
            accessStatus = SelfResourceAccessStatus.DOCUMENTED_FREE_TIER_OWNER_AUTH_REQUIRED,
            documentationUrl = "https://firebase.google.com/docs/firestore/quotas"
        ),
        FreeResourceEntry(
            id = "res_firebase_storage",
            name = "Firebase Cloud Storage (Spark)",
            category = ResourceCategory.FREE_STORAGE,
            quotaSummary = "5 GB storage, 100 GB/mo egress, 5k uploads/mo (US regions only)",
            limitations = "Only us-central1/us-west1/us-east1 qualify for no-card free tier.",
            accessStatus = SelfResourceAccessStatus.DOCUMENTED_FREE_TIER_OWNER_AUTH_REQUIRED,
            fallbackResourceId = "res_local_app_storage",
            documentationUrl = "https://firebase.google.com/docs/storage/pricing"
        ),
        FreeResourceEntry(
            id = "res_cloudflare_r2",
            name = "Cloudflare R2 Object Storage",
            category = ResourceCategory.FREE_STORAGE,
            quotaSummary = "10 GB Standard/mo, 1M writes, 10M reads, ₹0 egress fee",
            limitations = "Requires payment card on file — BLOCKED until Owner approves.",
            accessStatus = SelfResourceAccessStatus.CARD_REQUIRED_BLOCKED_BY_ZERO_CAP,
            fallbackResourceId = "res_firebase_storage",
            requiresPaymentCard = true,
            documentationUrl = "https://developers.cloudflare.com/r2/pricing/"
        ),
        FreeResourceEntry(
            id = "res_local_app_storage",
            name = "On-Device App Storage & MediaStore",
            category = ResourceCategory.FREE_STORAGE,
            quotaSummary = "Available locally on Android device with zero cloud cost",
            limitations = "Device capacity only; not global OTT CDN streaming.",
            accessStatus = SelfResourceAccessStatus.AVAILABLE_ON_DEVICE,
            verifiedLiveAccess = true,
            documentationUrl = "https://developer.android.com/training/data-storage"
        ),
        FreeResourceEntry(
            id = "res_aistudio_emulator",
            name = "AI Studio Streaming Emulator",
            category = ResourceCategory.FREE_ANDROID_EMULATOR,
            quotaSummary = "Browser-based preview available to Owner in AI Studio UI",
            limitations = "No agent ADB bridge or headless screenshot access from build container.",
            accessStatus = SelfResourceAccessStatus.DOCUMENTED_FREE_TIER_OWNER_AUTH_REQUIRED,
            fallbackResourceId = "res_ftl_spark",
            documentationUrl = "https://developer.android.com/studio/run/emulator"
        ),
        FreeResourceEntry(
            id = "res_ftl_spark",
            name = "Firebase Test Lab (Spark Plan)",
            category = ResourceCategory.FREE_TESTING_SERVICE,
            quotaSummary = "15 runs/day: 10 virtual (60m/day) + 5 physical (30m/day)",
            limitations = "Requires Owner gcloud/Firebase authorization; daily cap resets UTC.",
            accessStatus = SelfResourceAccessStatus.DOCUMENTED_FREE_TIER_OWNER_AUTH_REQUIRED,
            documentationUrl = "https://firebase.google.com/docs/test-lab"
        ),
        FreeResourceEntry(
            id = "res_ffmpeg_media3",
            name = "FFmpeg + Android Media3 (Editing/MP4)",
            category = ResourceCategory.OPEN_SOURCE_EDITING_RENDER,
            quotaSummary = "Unlimited local editing, muxing, subtitle burn & playback (₹0)",
            limitations = "Uses device/CI CPU; complex VFX still slow without GPU.",
            accessStatus = SelfResourceAccessStatus.AVAILABLE_ON_DEVICE,
            verifiedLiveAccess = true,
            documentationUrl = "https://developer.android.com/media/media3"
        ),
        FreeResourceEntry(
            id = "res_kokoro_whisper",
            name = "Kokoro-82M / Piper TTS + Faster-Whisper",
            category = ResourceCategory.FREE_VOICE_SUBTITLE,
            quotaSummary = "Open-source Hindi/English TTS & fast SRT subtitles (Apache/MIT)",
            limitations = "Odia voice packs need manual validation; runs in Colab/Kaggle/local PC.",
            accessStatus = SelfResourceAccessStatus.BEST_EFFORT_LIMITED_QUOTA,
            documentationUrl = "https://github.com/SYSTRAN/faster-whisper"
        )
    )

    fun byId(id: String?): FreeResourceEntry? = ALL_RESOURCES.firstOrNull { it.id == id }
}
