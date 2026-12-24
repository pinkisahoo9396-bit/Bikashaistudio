package com.example.globalstudio

/**
 * Next-Generation Autonomous Global AI Entertainment & OTT Platform domain models.
 * Strictly additive: preserves Modules 1–69, Room DB v40, PaAbXstreem, MISS U TOO X,
 * Firebase gen-lang-client-0423243904, and ₹0.00 cost cap.
 */
object GlobalStudioConstants {
    const val STORE_DIR_NAME = "global_entertainment_hub"
    const val HARD_COST_CAP_INR = 0.0
    const val MONTHLY_REVENUE_TARGET_INR = 1_000_000.0
    const val DIVISION_PAABXSTREEM = "PAABXSTREEM_MAIN_OTT"
    const val DIVISION_MISS_U_TOO_X = "MISS_U_TOO_X_ISOLATED_18PLUS"
    const val IT_ACT_67A_NOTICE_HI =
        "भारत में IT Act की धारा 67A sexually explicit सामग्री पर दंड लगाती है। A-rating किसी प्रतिबंधित सामग्री को वैध नहीं बनाती — इसलिए XXX/Porn निर्माण से पहले विशेषज्ञ कानूनी समीक्षा अनिवार्य है।"
    const val REALITY_RESOURCE_NOTICE_HI =
        "₹0 में Unlimited Global Streaming या अनलिमिटेड AI GPU संभव नहीं है। सिस्टम मुफ्त सीमा (HF ZeroGPU 5 min/day, Colab/Kaggle best-effort, FTL Spark) के भीतर ही चलेगा और खर्च से पहले मालिक की अनुमति लेगा।"
}

enum class HonestCapabilityStatus(val label: String) {
    IMPLEMENTED_ON_DEVICE("ON-DEVICE READY"),
    CONFIGURED_ROUTE("CONFIGURED"),
    FREE_GPU_REQUIRED("FREE GPU REQUIRED"),
    OWNER_SETUP_REQUIRED("OWNER SETUP REQUIRED"),
    LEGAL_REVIEW_REQUIRED("LEGAL REVIEW REQUIRED")
}

/** All 10 AI Film & Entertainment Production Departments mapped to existing routes. */
enum class ProductionDepartment(
    val title: String,
    val titleHi: String,
    val scope: String,
    val linkedRoute: String,
    val targetDivision: String,
    val requiresAdultConsentGate: Boolean,
    val requiresLegalReviewForDistribution: Boolean,
    val defaultStatus: HonestCapabilityStatus
) {
    CINEMA_STUDIO(
        "Cinema Studio", "सिनेमा स्टूडियो", "Full feature film production (Story → MP4)",
        "SCRIPT_TO_CINEMA", GlobalStudioConstants.DIVISION_PAABXSTREEM, false, false,
        HonestCapabilityStatus.CONFIGURED_ROUTE
    ),
    SERIAL_STUDIO(
        "Serial Studio", "सीरियल स्टूडियो", "Daily & weekly episodic television serials",
        "STORY_STUDIO", GlobalStudioConstants.DIVISION_PAABXSTREEM, false, false,
        HonestCapabilityStatus.CONFIGURED_ROUTE
    ),
    MICRO_DRAMA_STUDIO(
        "Micro Drama Studio", "माइक्रो ड्रामा स्टूडियो", "Short vertical episodic stories",
        "STORY_STUDIO", GlobalStudioConstants.DIVISION_PAABXSTREEM, false, false,
        HonestCapabilityStatus.CONFIGURED_ROUTE
    ),
    WEB_SERIES_STUDIO(
        "Web Series Studio", "वेब सीरीज स्टूडियो", "Multi-season full web series production",
        "MOVIE_TRANSFORMATION_STUDIO", GlobalStudioConstants.DIVISION_PAABXSTREEM, false, false,
        HonestCapabilityStatus.CONFIGURED_ROUTE
    ),
    OTT_STUDIO(
        "OTT Studio", "OTT स्टूडियो", "PaAbXstreem OTT Originals & premieres",
        "PAABXSTREEM_OTT", GlobalStudioConstants.DIVISION_PAABXSTREEM, false, false,
        HonestCapabilityStatus.OWNER_SETUP_REQUIRED
    ),
    UNCUT_SERIES_STUDIO(
        "Uncut Series Studio", "अनकट सीरीज स्टूडियो", "Lawfully permitted uncut series only (non-explicit)",
        "MISS_U_TOO_X_OTT", GlobalStudioConstants.DIVISION_MISS_U_TOO_X, true, true,
        HonestCapabilityStatus.LEGAL_REVIEW_REQUIRED
    ),
    ADULT_18PLUS_STUDIO(
        "18+ Studio", "18+ स्टूडियो", "Lawful, consensual, non-explicit 18+ content only (IT Act 67A compliant)",
        "MISS_U_TOO_X_OTT", GlobalStudioConstants.DIVISION_MISS_U_TOO_X, true, true,
        HonestCapabilityStatus.LEGAL_REVIEW_REQUIRED
    ),
    DOCUMENTARY_STUDIO(
        "Documentary Studio", "डॉक्यूमेंट्री स्टूडियो", "Fact-based real-event documentary research & scripting",
        "SCRIPT_TO_CINEMA", GlobalStudioConstants.DIVISION_PAABXSTREEM, false, false,
        HonestCapabilityStatus.CONFIGURED_ROUTE
    ),
    ANIMATION_STUDIO(
        "Animation Studio", "एनिमेशन स्टूडियो", "2D & 3D character and scene animation",
        "MOVIE_TRANSFORMATION_STUDIO", GlobalStudioConstants.DIVISION_PAABXSTREEM, false, false,
        HonestCapabilityStatus.FREE_GPU_REQUIRED
    ),
    INTERNATIONAL_STUDIO(
        "International Studio", "अंतरराष्ट्रीय स्टूडियो", "Multilingual global production (Hindi, English, Odia+)",
        "SUPREME_AI_CEO", GlobalStudioConstants.DIVISION_PAABXSTREEM, false, false,
        HonestCapabilityStatus.OWNER_SETUP_REQUIRED
    )
}

/** Complete 14-step Automatic Film Production Pipeline. */
enum class FilmPipelineStage(
    val step: Int,
    val title: String,
    val requiresExternalCompute: Boolean = false,
    val requiresOwnerOrDeviceGate: Boolean = false
) {
    CONCEPT_STORY(1, "Story & Concept"),
    SCREENPLAY_DIALOGUE(2, "Screenplay & Dialogue"),
    CHARACTER_LOCATION_DESIGN(3, "Character & Location Design"),
    AI_ACTORS_ANIMATION(4, "AI Actors & Character Animation", requiresExternalCompute = true),
    CAMERA_MOTION_PROCESSING(5, "Camera & Motion Processing"),
    VOICE_MUSIC_GENERATION(6, "Voice & Music Generation", requiresExternalCompute = true),
    SCENE_VIDEO_GENERATION(7, "Scene-by-Scene Video Generation", requiresExternalCompute = true),
    AUTOMATIC_EDITING(8, "Automatic Editing"),
    VFX_SOUND_MIXING(9, "VFX & Sound Mixing"),
    MULTILINGUAL_DUBBING(10, "Multilingual Dubbing", requiresExternalCompute = true),
    SUBTITLE_GENERATION(11, "Subtitle Generation"),
    MP4_RENDERING(12, "MP4 Rendering"),
    QUALITY_VERIFICATION(13, "Quality Verification", requiresOwnerOrDeviceGate = true),
    OTT_RELEASE_PREP(14, "OTT Release Preparation", requiresOwnerOrDeviceGate = true)
}

data class MotionActingCapability(
    val id: String,
    val name: String,
    val status: HonestCapabilityStatus,
    val detail: String
)

object MotionActingCapabilityMatrix {
    val ALL_10_CAPABILITIES: List<MotionActingCapability> = listOf(
        MotionActingCapability("mc_01", "Camera-based motion detection", HonestCapabilityStatus.IMPLEMENTED_ON_DEVICE, "CameraX 1.5.0 acting capture ready in M73–74 Studio."),
        MotionActingCapability("mc_02", "Body pose estimation", HonestCapabilityStatus.FREE_GPU_REQUIRED, "Basic tracking hooks wired; full skeleton model needs Colab/device."),
        MotionActingCapability("mc_03", "Facial expression tracking", HonestCapabilityStatus.IMPLEMENTED_ON_DEVICE, "On-device Android FaceDetector integrated in M73–74."),
        MotionActingCapability("mc_04", "Hand gesture recognition", HonestCapabilityStatus.FREE_GPU_REQUIRED, "Requires external hand-landmark model / GPU runtime."),
        MotionActingCapability("mc_05", "Walking & body movement capture", HonestCapabilityStatus.IMPLEMENTED_ON_DEVICE, "Smartphone camera motion capture records reference video clips."),
        MotionActingCapability("mc_06", "Character movement generation", HonestCapabilityStatus.FREE_GPU_REQUIRED, "Dispatched via Colab T4 / HF ZeroGPU (5 min/day) bundle."),
        MotionActingCapability("mc_07", "AI character animation", HonestCapabilityStatus.FREE_GPU_REQUIRED, "Motion detection alone cannot generate films; requires GPU diffusion."),
        MotionActingCapability("mc_08", "Lip-sync & voice synchronization", HonestCapabilityStatus.FREE_GPU_REQUIRED, "AAC voice recorded on-device; neural lip-sync needs GPU worker."),
        MotionActingCapability("mc_09", "Camera movement & cinematic scenes", HonestCapabilityStatus.CONFIGURED_ROUTE, "Scene planning & camera cues via Firebase AI Logic."),
        MotionActingCapability("mc_10", "Character consistency across scenes", HonestCapabilityStatus.CONFIGURED_ROUTE, "Reference photo DNA profiles stored with consent tracking.")
    )
}

enum class ExecutiveBrainRole(val title: String, val linkedDomain: String) {
    SUPREME_AI_CEO("Supreme AI CEO", "Central coordination & ₹0.00 guard"),
    GENIUS_SOFTWARE_ENGINEER("Genius Software Engineer", "Architecture, bugs & automated tests"),
    AI_FILM_DIRECTOR("AI Film Director", "Story, cinematography & scene continuity"),
    AI_PRODUCTION_MANAGER("AI Production Manager", "14-stage pipeline & department scheduling"),
    AI_MOTION_CAPTURE_ENGINEER("AI Motion Capture Engineer", "CameraX, face/body/pose pipeline"),
    AI_EDITOR("AI Editor", "Media3 editing, subtitles & MP4 render"),
    AI_MARKETING_DIRECTOR("AI Marketing Director", "Verified promotion & launch readiness"),
    AI_OTT_OPERATIONS_MANAGER("AI OTT Operations Manager", "PaAbXstreem & isolated MISS U TOO X ops"),
    AI_FINANCE_MANAGER("AI Finance Manager", "Verified revenue ledger & ₹0.00 cost cap"),
    AI_LEGAL_COMPLIANCE_MANAGER("AI Legal Compliance Manager", "IT Act 67A, DPDP 2023 & consent gates"),
    AI_SECURITY_MANAGER("AI Security Manager", "App Check, OAuth, no hardcoded secrets")
}

enum class RevenueStreamType(val label: String, val requiresOwnerSetup: Boolean = true) {
    OTT_MEMBERSHIP("OTT Membership"),
    FILM_RENTAL("Film Rental (TVOD)"),
    PREMIUM_SUBSCRIPTIONS("Premium Subscriptions (SVOD)"),
    INTERNATIONAL_LICENSING("International Content Licensing"),
    FILM_PRODUCTION_SERVICES("Film Production Services"),
    CREATOR_PARTNERSHIPS("Creator Partnerships"),
    LEGAL_ADVERTISING("Legal Advertising"),
    ORIGINAL_CONTENT_DISTRIBUTION("Original Content Distribution")
}

data class AutonomousProductionOrder(
    val orderId: String,
    val title: String,
    val department: ProductionDepartment,
    val primaryLanguage: String,
    val targetLanguages: List<String> = listOf("hi", "en", "or"),
    val currentStage: FilmPipelineStage = FilmPipelineStage.CONCEPT_STORY,
    val targetDivision: String = department.targetDivision,
    val consentAttestationId: String = "",
    val adultVerifiedOnly: Boolean = false,
    val legalReviewCompleted: Boolean = false,
    val estimatedCostInr: Double = 0.0,
    val blockedReason: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)
