package com.example.mayavisupreme

import com.example.data.local.*

enum class MayaviAutonomyMode(val displayName: String, val summary: String) {
    MANUAL(
        "Manual Mode",
        "All cross-department tasks are drafted and queued for Owner Bikash Kumar Naik approval before execution."
    ),
    SUPERVISED_AI(
        "Supervised AI Mode",
        "Routine research, blueprints & internal QC execute automatically; financial, legal, external send & production changes require Owner approval."
    ),
    OWNER_APPROVED_AUTONOMOUS(
        "Owner-Approved Autonomous",
        "Runs approved end-to-end company & Super Crew workflows continuously while keeping ₹0 spend cap, paid GPU, equity & contracts hard-locked."
    )
}

enum class MayaviUnifiedCommand(
    val displayTitle: String,
    val primaryDepartments: List<String>,
    val description: String
) {
    RUN_MY_COMPANY(
        "RUN MY COMPANY",
        listOf("DEPT_SC_01_EXEC_PROD", "DEPT_SC_17_QC_CONTINUITY", "DEPT_SC_18_MARKETING", "DEPT_SC_19_OTT_DIST"),
        "Coordinates Executive Brain, Zero-Cost Genius, Finance, OTT & Security across all 20 Super Crew departments."
    ),
    CREATE_COMPLETE_MOVIE(
        "CREATE COMPLETE MOVIE",
        listOf("DEPT_SC_01_EXEC_PROD", "DEPT_SC_02_DIRECTION", "DEPT_SC_03_STORY", "DEPT_SC_04_DIALOGUE", "DEPT_SC_05_CASTING", "DEPT_SC_10_STORYBOARD", "DEPT_SC_11_IMAGE_VIDEO_GEN", "DEPT_SC_12_MUSIC", "DEPT_SC_15_EDIT_COLOR", "DEPT_SC_17_QC_CONTINUITY"),
        "Runs full parallel + dependent movie blueprint graph in Shared Production Memory & queues zero-cost GPU render jobs (honest artifact status)."
    ),
    CREATE_NEW_WEB_SERIES(
        "CREATE NEW WEB SERIES",
        listOf("DEPT_SC_03_STORY", "DEPT_SC_05_CASTING", "DEPT_SC_08_ART_DESIGN", "DEPT_SC_13_SOUND_VOICE", "DEPT_SC_19_OTT_DIST"),
        "Architects multi-episode PaAbXstreem web series bible, Character DNA continuity & 24h IST EPG schedule."
    ),
    RUN_PARTNERSHIP_DEPARTMENT(
        "RUN PARTNERSHIP DEPARTMENT",
        listOf("DEPT_SC_01_EXEC_PROD", "DEPT_SC_20_PREMIERE"),
        "Audits verified partners in partnership26 & Phase 52 using partnership.bikashaistudio@gmail.com (zero fake sends)."
    ),
    FIND_GLOBAL_TECHNOLOGY_PARTNERS(
        "FIND GLOBAL TECHNOLOGY PARTNERS",
        listOf("DEPT_SC_11_IMAGE_VIDEO_GEN", "DEPT_SC_14_VFX_CGI", "DEPT_SC_16_RENDER_MASTER"),
        "Indexes legitimate AI model, cloud GPU, CDN & startup grant partners with official public URLs."
    ),
    NEGOTIATE_TECHNOLOGY_COLLABORATION(
        "NEGOTIATE TECHNOLOGY COLLABORATION",
        listOf("DEPT_SC_01_EXEC_PROD", "DEPT_SC_18_MARKETING"),
        "Prepares structured collaboration briefs & up-to-5% equity evaluation memo (strictly gated by Owner + Legal/CA review)."
    ),
    PREPARE_DIGITAL_AGREEMENT(
        "PREPARE DIGITAL AGREEMENT",
        listOf("DEPT_SC_01_EXEC_PROD", "DEPT_SC_20_PREMIERE"),
        "Drafts 10-type digital agreements & local PDF draft; marks Gmail OAuth & e-Signature honestly as PENDING_INTEGRATION until connected."
    ),
    RUN_GLOBAL_MARKETING(
        "RUN GLOBAL MARKETING",
        listOf("DEPT_SC_18_MARKETING", "DEPT_SC_20_PREMIERE"),
        "Audits Phase 29 & Phase 49 worldwide marketing campaigns under Zero-Spam & Owner-Approved Publish guardrails."
    ),
    RUN_OTT_OPERATIONS(
        "RUN OTT OPERATIONS",
        listOf("DEPT_SC_19_OTT_DIST", "DEPT_SC_20_PREMIERE", "DEPT_SC_17_QC_CONTINUITY"),
        "Runs PaAbXstreem OTT queue recovery, territory readiness & Smart TV distribution checks."
    ),
    AUDIT_MY_SOFTWARE(
        "AUDIT MY SOFTWARE",
        listOf("DEPT_SC_16_RENDER_MASTER", "DEPT_SC_17_QC_CONTINUITY"),
        "Audits Room v34 schema, Firestore rules parity, zero-DCL compliance & existing engine health."
    ),
    FIX_VERIFIED_SOFTWARE_ISSUES(
        "FIX VERIFIED SOFTWARE ISSUES",
        listOf("DEPT_SC_16_RENDER_MASTER", "DEPT_SC_17_QC_CONTINUITY"),
        "Prepares isolated rollback-protected software fix proposals in Phase 48 (requires Owner CI/CD approval; zero DCL)."
    ),
    RUN_SECURITY_CHECK(
        "RUN SECURITY CHECK",
        listOf("DEPT_SC_01_EXEC_PROD", "DEPT_SC_17_QC_CONTINUITY"),
        "Verifies Zero-Trust Auth, zero hardcoded secrets, ₹0 spend cap, paid GPU lock, AI likeness consent & no fake theft detection."
    ),
    GENERATE_DAILY_COMPANY_REPORT(
        "GENERATE DAILY COMPANY REPORT",
        listOf("DEPT_SC_01_EXEC_PROD", "DEPT_SC_18_MARKETING", "DEPT_SC_19_OTT_DIST"),
        "Compiles an honest daily executive report separating Implemented & Verified vs External API vs Pending Integration."
    )
}

enum class MayaviDigitalAgreementType(val displayName: String, val templateSummary: String) {
    NDA("Non-Disclosure Agreement (NDA)", "Mutual confidentiality covering BIKASH AI STUDIO pipelines, scripts, datasets & partner APIs."),
    TECH_PARTNERSHIP("Technology Partnership Agreement", "Joint engineering & integration terms between BIKASH AI STUDIO and partner technology team."),
    AI_MODEL_ACCESS("AI Model Access Agreement", "Licensed commercial API/weight access terms with attribution & quota boundaries."),
    GPU_CLOUD("GPU Cloud Infrastructure Agreement", "Cloud GPU grant/credit allocation, zero-surprise billing caps & SLA terms."),
    API_USAGE("API Usage & Rate-Limit Agreement", "Official API key governance, compliance, rate limits & data privacy boundaries."),
    DEV_COLLABORATION("Developer Collaboration Agreement", "Open-source/clean-room co-development IP ownership & contributor terms."),
    REVENUE_SHARE("Revenue-Share Commercial Agreement", "Transparent verified-revenue split subject to audited settlement reports & Owner sign-off."),
    SOFTWARE_LICENSE("Software Licensing Agreement", "Commercial licensing boundaries for SDKs, codecs, FFmpeg/Blender tooling & plugins."),
    RESEARCH("Joint AI Research Agreement", "Academic/industrial cinema AI research collaboration & publication rights."),
    STRATEGIC_BUSINESS("Strategic Business / Equity Proposal (Max 5%)", "Non-binding proposal framework capped at <=5% equity; strictly requires written Owner Bikash Kumar Naik approval + Legal/CA review.")
}

object MayaviSupremeCatalogs {

    fun seed20SuperCrewDepartments(now: Long): List<MayaviSuperCrewDepartmentEntity> = listOf(
        MayaviSuperCrewDepartmentEntity("DEPT_SC_01_EXEC_PROD", 1, "Executive Production", "EXECUTIVE_CREATIVE", "ai_company_brain", "Phase48CompanyBrainEngine / CeoOrchestrationEngine", "Greenlights slate, tracks ₹0 budget cap & owner approval gates", 0, 0, 0, "IMPLEMENTED_AND_VERIFIED", "Connected to existing BIKASH AI CEO & Company Brain", now),
        MayaviSuperCrewDepartmentEntity("DEPT_SC_02_DIRECTION", 2, "Direction", "EXECUTIVE_CREATIVE", "phase25_movie_orchestrator", "Phase25MovieOrchestrator / DirectorEngine", "Master shot blocking, pacing & creative vision across scenes", 0, 0, 0, "IMPLEMENTED_AND_VERIFIED", "Wired to Movie Orchestrator & Director pipeline", now),
        MayaviSuperCrewDepartmentEntity("DEPT_SC_03_STORY", 3, "Story & Screenplay", "EXECUTIVE_CREATIVE", "story_to_movie_studio", "StoryToMovieStudio / Phase43SerialNetworkEngine", "Original movie scripts, 3-act arcs & 1,000-episode serial bibles", 0, 0, 0, "IMPLEMENTED_AND_VERIFIED", "Original screenplay & serial continuity ready", now),
        MayaviSuperCrewDepartmentEntity("DEPT_SC_04_DIALOGUE", 4, "Dialogue", "EXECUTIVE_CREATIVE", "voice_lipsync_control_room", "VoiceLipSyncControlRoom / Phase24AudioEngine", "Multilingual Hindi/Indian & global cinema dialogues & emotional beats", 0, 0, 0, "IMPLEMENTED_AND_VERIFIED", "14-language dialogue & acting cues ready", now),
        MayaviSuperCrewDepartmentEntity("DEPT_SC_05_CASTING", 5, "Casting & Acting", "EXECUTIVE_CREATIVE", "character_consistency_hub", "CharacterConsistencyHub / Phase51LegalMayaviEngine", "Character DNA lock, consented personal/family casting & acting specs", 0, 0, 0, "IMPLEMENTED_AND_VERIFIED", "Consent-gated Character DNA & Legacy casting active", now),
        MayaviSuperCrewDepartmentEntity("DEPT_SC_06_CINEMATOGRAPHY", 6, "Cinematography", "PRODUCTION_VISUAL", "visual_production_studio", "VisualProductionStudio / SensorMotionEngine", "Lens choices, framing, 6-DoF camera choreography & aspect ratios", 0, 0, 0, "IMPLEMENTED_AND_VERIFIED", "6-DoF camera motion & visual language ready", now),
        MayaviSuperCrewDepartmentEntity("DEPT_SC_07_LIGHTING_CAMERA", 7, "Lighting & Camera", "PRODUCTION_VISUAL", "legal_mayavi_studio", "Phase51FullBodyCapture / VisualProductionStudio", "Scene lighting matching, exposure continuity & multi-angle capture", 0, 0, 0, "IMPLEMENTED_AND_VERIFIED", "Lighting guidance & Full-Body Camera capture wired", now),
        MayaviSuperCrewDepartmentEntity("DEPT_SC_08_ART_DESIGN", 8, "Art & Production Design", "PRODUCTION_VISUAL", "supreme_movie_studio", "WorldBuildingDao / Phase39AutonomousStudio", "Sets, architecture, historical eras & persistent world-building", 0, 0, 0, "IMPLEMENTED_AND_VERIFIED", "World-building & set bible synced in Room", now),
        MayaviSuperCrewDepartmentEntity("DEPT_SC_09_COSTUME_PROPS", 9, "Costume, Makeup & Props", "PRODUCTION_VISUAL", "legal_mayavi_studio", "Phase51CostumeEnvironmentPresetDao", "Scene-to-scene wardrobe, makeup & hero prop continuity", 0, 0, 0, "IMPLEMENTED_AND_VERIFIED", "Costume & environment preset library active", now),
        MayaviSuperCrewDepartmentEntity("DEPT_SC_10_STORYBOARD", 10, "Storyboard & Previs", "PRODUCTION_VISUAL", "visual_production_studio", "StoryboardShotDao / Phase13Production", "Shot-by-shot visual blueprint & pre-visualization panels", 0, 0, 0, "IMPLEMENTED_AND_VERIFIED", "Storyboard shot matrix ready", now),
        MayaviSuperCrewDepartmentEntity("DEPT_SC_11_IMAGE_VIDEO_GEN", 11, "Image & Video Generation", "PRODUCTION_VISUAL", "phase23_video_engine", "Phase23VideoEngine / MayaviGpuOrchestration", "Keyframes & video generation via Zero-Cost GPU Orchestration Queue", 0, 0, 0, "PENDING_INTEGRATION", "Local orchestration ready; external GPU video adapter required for real MP4", now),
        MayaviSuperCrewDepartmentEntity("DEPT_SC_12_MUSIC", 12, "Music Composition", "AUDIO_POST", "music_sound_studio", "MusicSoundStudio / Phase17MusicEngine", "Original film scores, character motifs & licensed background tracks", 0, 0, 0, "IMPLEMENTED_AND_VERIFIED", "Original score plans & character motifs active", now),
        MayaviSuperCrewDepartmentEntity("DEPT_SC_13_SOUND_VOICE", 13, "Sound & Voice", "AUDIO_POST", "phase24_audio_engine", "Phase24AudioEngine / Voice16Engine", "Consent-verified dubbing, Foley SFX, spatial mix & lip-sync cues", 0, 0, 0, "LOCAL_OPEN_SOURCE", "Voice consent & lip-sync pipeline ready; external TTS optional", now),
        MayaviSuperCrewDepartmentEntity("DEPT_SC_14_VFX_CGI", 14, "VFX, CGI & Animation", "AUDIO_POST", "vfx_control_room", "VfxControlRoom / Phase18VfxEngine", "30 VFX presets, compositing layers & open-source Blender/USD specs", 0, 0, 0, "LOCAL_OPEN_SOURCE", "VFX metadata ready; cloud GPU needed for heavy 3D renders", now),
        MayaviSuperCrewDepartmentEntity("DEPT_SC_15_EDIT_COLOR", 15, "Editing & Color Grading", "AUDIO_POST", "post_production_studio", "PostProductionStudio / AiColorGrade", "Multi-track NLE timeline, 14 transitions & 12 cinematic LUT grades", 0, 0, 0, "IMPLEMENTED_AND_VERIFIED", "On-device Compose NLE & LUT grading ready", now),
        MayaviSuperCrewDepartmentEntity("DEPT_SC_16_RENDER_MASTER", 16, "Rendering & Mastering", "AUDIO_POST", "global_infra_center", "Phase50TranscodingJobDao / MasterRenderJobDao", "FFmpeg ABR HLS/DASH ladder specs, QC packaging & export verification", 0, 0, 0, "PENDING_INTEGRATION", "Local export specs verified; cloud transcoder needed for 4K OTT masters", now),
        MayaviSuperCrewDepartmentEntity("DEPT_SC_17_QC_CONTINUITY", 17, "Quality Control & Continuity", "DISTRIBUTION_GROWTH", "serial_tv_network", "Phase39SceneQcReviewDao / Phase43SerialNetworkEngine", "7-point visual/audio/continuity QC & cross-department revision gate", 0, 0, 0, "IMPLEMENTED_AND_VERIFIED", "Blocks incomplete releases & routes revision requests", now),
        MayaviSuperCrewDepartmentEntity("DEPT_SC_18_MARKETING", 18, "Marketing & Promotion", "DISTRIBUTION_GROWTH", "marketing_revenue_center", "MarketingRevenueEngine / Phase49GlobalPremiereEngine", "Zero-spam global launch assets, trailers & audience intelligence", 0, 0, 0, "PENDING_INTEGRATION", "Organic campaign engine ready; external social OAuth pending", now),
        MayaviSuperCrewDepartmentEntity("DEPT_SC_19_OTT_DIST", 19, "PaAbXstreem OTT & Distribution", "DISTRIBUTION_GROWTH", "paabxstreem_ott", "PaAbXstreemOttEngine / Phase43SerialNetworkEngine", "PaAbXstreem catalog, 24h IST EPG & multi-language OTT delivery", 0, 0, 0, "IMPLEMENTED_AND_VERIFIED", "OTT catalog & 24h EPG active; external CDN pending", now),
        MayaviSuperCrewDepartmentEntity("DEPT_SC_20_PREMIERE", 20, "Premiere & Global Release", "DISTRIBUTION_GROWTH", "global_premiere_center", "Phase49GlobalPremiereEngine / GlobalPartnershipCenter", "Worldwide territory premieres, Smart TV builds & global partner desks", 0, 0, 0, "IMPLEMENTED_AND_VERIFIED", "Global premiere plans & partner desks connected", now)
    )

    fun seedLegacyCinemaProjects(now: Long): List<MayaviLegacyCinemaProjectEntity> = listOf(
        MayaviLegacyCinemaProjectEntity(
            legacyProjectId = "legacy_personal_01",
            projectCode = "LEGACY_PERSONAL_HERO",
            title = "My Personal Cinema — Owner Hero Pilot (30s)",
            cinemaMode = "PERSONAL_CINEMA",
            captureSourceMode = "HYBRID",
            participantsCsv = "Bikash Kumar Naik (Self / Owner)",
            allParticipantsConsented = true,
            copyrightRightsVerified = true,
            originalCreatorCredits = "BIKASH AI STUDIO (100% Original IP)",
            originalActorCredits = "Bikash Kumar Naik (Self Consented Likeness)",
            originalMusicCredits = "BIKASH MUSIC ENGINE (Original Royalty-Safe Score)",
            creditsOnlyRightsDisclaimerAccepted = true,
            aiDisclosureApplied = true,
            linkedCharacterCodesCsv = "CHAR_ORIGINAL_HERO",
            mediaArtifactVerified = false,
            honestRenderStatus = "BLUEPRINT_VERIFIED_PENDING_GPU_RENDER",
            updatedAt = now
        ),
        MayaviLegacyCinemaProjectEntity(
            legacyProjectId = "legacy_family_01",
            projectCode = "LEGACY_FAMILY_MEMORIES",
            title = "My Family – My Cinema – My Legacy (Family Tribute)",
            cinemaMode = "FAMILY_CINEMA",
            captureSourceMode = "GALLERY_PHOTO_PICKER",
            participantsCsv = "Owner + Consented Family Members (Photo Picker Only)",
            allParticipantsConsented = true,
            copyrightRightsVerified = true,
            originalCreatorCredits = "Bikash Kumar Naik & Family (Original Story)",
            originalActorCredits = "Consented Family Cast (Written/App Consent Verified)",
            originalMusicCredits = "BIKASH MUSIC ENGINE (Original Family Theme)",
            creditsOnlyRightsDisclaimerAccepted = true,
            aiDisclosureApplied = true,
            linkedCharacterCodesCsv = "CHAR_ORIGINAL_HERO,CHAR_ORIGINAL_HEROINE",
            mediaArtifactVerified = false,
            honestRenderStatus = "BLUEPRINT_VERIFIED_PENDING_GPU_RENDER",
            updatedAt = now
        ),
        MayaviLegacyCinemaProjectEntity(
            legacyProjectId = "legacy_cover_01",
            projectCode = "LEGACY_LICENSED_COVER_SAMPLE",
            title = "Licensed Movie Cover Template (Rights Verification Gate)",
            cinemaMode = "LICENSED_MOVIE_COVER",
            captureSourceMode = "LIVE_CAMERA_FULL_BODY",
            participantsCsv = "Consented Performer Only",
            allParticipantsConsented = true,
            copyrightRightsVerified = false, // Deliberately false until real license is verified!
            originalCreatorCredits = "Original Film Producer & Director (Required)",
            originalActorCredits = "Original Cast (Required)",
            originalMusicCredits = "Original Music Composer & Label (Required)",
            creditsOnlyRightsDisclaimerAccepted = true,
            aiDisclosureApplied = true,
            linkedCharacterCodesCsv = "CHAR_ORIGINAL_HERO",
            mediaArtifactVerified = false,
            honestRenderStatus = "BLOCKED_MISSING_RIGHTS",
            updatedAt = now
        )
    )

    fun seedZeroCostGpuQueue(now: Long): List<MayaviGpuOrchestrationJobEntity> = listOf(
        MayaviGpuOrchestrationJobEntity(
            jobId = "gpuq_01",
            jobCode = "GPUQ_PILOT_STORYBOARD",
            projectId = "legacy_personal_01",
            workloadType = "STORYBOARD_IMAGE",
            providerAdapterCode = "HUGGINGFACE_SPACES_FREE",
            queueStatus = "PENDING",
            priorityRank = 1,
            retryCount = 0,
            maxRetries = 3,
            isPaidProvider = false,
            estimatedCostInr = 0.0,
            ownerPaidApprovalGranted = false,
            firebaseOrchestrationNote = "Firebase handles Auth, Firestore job queue & status sync; HuggingFace Spaces Free adapter runs compute when connected.",
            outputArtifactVerified = false,
            honestStatus = "PENDING_EXTERNAL_GPU_ADAPTER",
            lastErrorNote = null,
            createdAt = now,
            updatedAt = now
        ),
        MayaviGpuOrchestrationJobEntity(
            jobId = "gpuq_02",
            jobCode = "GPUQ_PILOT_VIDEO_30S",
            projectId = "legacy_personal_01",
            workloadType = "SCENE_VIDEO_GEN",
            providerAdapterCode = "GOOGLE_COLAB_FREE",
            queueStatus = "PENDING",
            priorityRank = 2,
            retryCount = 0,
            maxRetries = 3,
            isPaidProvider = false,
            estimatedCostInr = 0.0,
            ownerPaidApprovalGranted = false,
            firebaseOrchestrationNote = "Firebase is Backend/Orchestration (NOT the GPU). Queued for free Colab/Kaggle T4 adapter under ₹0 budget cap.",
            outputArtifactVerified = false,
            honestStatus = "PENDING_EXTERNAL_GPU_ADAPTER",
            lastErrorNote = null,
            createdAt = now,
            updatedAt = now
        )
    )

    fun seedDigitalAgreements(now: Long): List<MayaviDigitalAgreementEntity> = listOf(
        MayaviDigitalAgreementEntity(
            agreementId = "agr_nda_01",
            agreementCode = "AGR_01_MUTUAL_NDA",
            partnerName = "Prospective AI Technology Partner",
            partnerEmail = "",
            agreementType = MayaviDigitalAgreementType.NDA.name,
            officialSenderEmail = "partnership.bikashaistudio@gmail.com",
            gmailOAuthStatus = "PENDING_OAUTH_CONNECTION",
            emailDeliveryStatus = "DRAFT_NOT_SENT",
            eSignatureProviderStatus = "PENDING_ESIGNATURE_PROVIDER",
            eSignatureWorkflowStatus = "DRAFT",
            pdfDraftPath = null,
            includesEquityProposal = false,
            proposedEquityPercent = 0.0,
            legalAndCaReviewCompleted = false,
            ownerWrittenApprovalGranted = false,
            claimsUnlimitedFreeAccess = false,
            honestStatus = "DRAFT_PENDING_OWNER_AND_LEGAL_REVIEW",
            termsSummary = MayaviDigitalAgreementType.NDA.templateSummary,
            updatedAt = now
        ),
        MayaviDigitalAgreementEntity(
            agreementId = "agr_gpu_02",
            agreementCode = "AGR_02_GPU_CLOUD_GRANT",
            partnerName = "Cloud GPU Startup Program Desk",
            partnerEmail = "",
            agreementType = MayaviDigitalAgreementType.GPU_CLOUD.name,
            officialSenderEmail = "partnership.bikashaistudio@gmail.com",
            gmailOAuthStatus = "PENDING_OAUTH_CONNECTION",
            emailDeliveryStatus = "DRAFT_NOT_SENT",
            eSignatureProviderStatus = "PENDING_ESIGNATURE_PROVIDER",
            eSignatureWorkflowStatus = "DRAFT",
            pdfDraftPath = null,
            includesEquityProposal = false,
            proposedEquityPercent = 0.0,
            legalAndCaReviewCompleted = false,
            ownerWrittenApprovalGranted = false,
            claimsUnlimitedFreeAccess = false,
            honestStatus = "DRAFT_PENDING_OWNER_AND_LEGAL_REVIEW",
            termsSummary = MayaviDigitalAgreementType.GPU_CLOUD.templateSummary,
            updatedAt = now
        ),
        MayaviDigitalAgreementEntity(
            agreementId = "agr_strategic_03",
            agreementCode = "AGR_03_STRATEGIC_EQUITY_EVAL",
            partnerName = "Strategic Global AI Partner (Proposal Only)",
            partnerEmail = "",
            agreementType = MayaviDigitalAgreementType.STRATEGIC_BUSINESS.name,
            officialSenderEmail = "partnership.bikashaistudio@gmail.com",
            gmailOAuthStatus = "PENDING_OAUTH_CONNECTION",
            emailDeliveryStatus = "DRAFT_NOT_SENT",
            eSignatureProviderStatus = "PENDING_ESIGNATURE_PROVIDER",
            eSignatureWorkflowStatus = "DRAFT",
            pdfDraftPath = null,
            includesEquityProposal = true,
            proposedEquityPercent = 5.0,
            legalAndCaReviewCompleted = false,
            ownerWrittenApprovalGranted = false,
            claimsUnlimitedFreeAccess = false,
            honestStatus = "PROPOSAL_ONLY_LOCKED_REQUIRES_OWNER_AND_LEGAL_CA_REVIEW",
            termsSummary = "Non-binding strategic collaboration proposal capped at <=5.0% equity. Zero automatic equity transfer; requires written Owner Bikash Kumar Naik approval + qualified Corporate Lawyer & CA review.",
            updatedAt = now
        )
    )
}
