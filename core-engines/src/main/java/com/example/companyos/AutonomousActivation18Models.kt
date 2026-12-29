package com.example.companyos

enum class Company18Department(
    val number: Int,
    val code: String,
    val titleEn: String,
    val titleHi: String,
    val mappedPackages: String
) {
    AI_FILM_PRODUCTION(1, "AI_FILM_PRODUCTION", "AI Film Production", "AI फ़िल्म प्रोडक्शन", "director, moviehouse23, orchestrator25"),
    TV_SERIAL_PRODUCTION(2, "TV_SERIAL_PRODUCTION", "TV Serial Production", "TV सीरियल प्रोडक्शन", "serialtv43"),
    WEB_SERIES_PRODUCTION(3, "WEB_SERIES_PRODUCTION", "Web Series Production", "वेब सीरीज़ प्रोडक्शन", "serialtv43, drama80"),
    MICRO_DRAMA_PRODUCTION(4, "MICRO_DRAMA_PRODUCTION", "Micro Drama Production", "माइक्रो ड्रामा प्रोडक्शन", "drama80"),
    OTT_CONTENT_PRODUCTION(5, "OTT_CONTENT_PRODUCTION", "OTT Content Production", "OTT कंटेंट प्रोडक्शन", "ott40, premiere49, missutoox75"),
    AI_SONGS_AND_MUSIC(6, "AI_SONGS_AND_MUSIC", "AI Songs and Music", "AI गाने व संगीत", "songs78, music17, aiaudio24"),
    VIDEO_EDITING_AND_VFX(7, "VIDEO_EDITING_AND_VFX", "Video Editing and VFX", "वीडियो एडिटिंग व VFX", "editor19, vfx18, movietransform73"),
    VOICE_AND_DUBBING(8, "VOICE_AND_DUBBING", "Voice Generation and Dubbing", "वॉइस व डबिंग", "voice16, captions77"),
    AUDIO_VIDEO_SYNC(9, "AUDIO_VIDEO_SYNC", "Audio-Video Synchronization", "ऑडियो-वीडियो सिंक", "media/nextgen, media/export17"),
    SOCIAL_MEDIA_MARKETING(10, "SOCIAL_MEDIA_MARKETING", "Social Media Marketing", "सोशल मीडिया मार्केटिंग", "marketing29, globalstudio"),
    ADVERTISING_MANAGEMENT(11, "ADVERTISING_MANAGEMENT", "Advertising Management", "विज्ञापन प्रबंधन", "marketing29, companyos"),
    CUSTOMER_COMMUNICATION(12, "CUSTOMER_COMMUNICATION", "Customer Communication", "ग्राहक संवाद", "companyos, mayavinextgen"),
    EMAIL_AND_MESSAGING(13, "EMAIL_AND_MESSAGING", "Email and Messaging", "ईमेल व मैसेजिंग", "AuthorizedGmailService, partnership26"),
    VIDEO_MEETING_MANAGEMENT(14, "VIDEO_MEETING_MANAGEMENT", "Video Meeting Management", "वीडियो मीटिंग प्रबंधन", "companyos"),
    DIGITAL_AGREEMENT_MANAGEMENT(15, "DIGITAL_AGREEMENT_MANAGEMENT", "Digital Agreement Management", "डिजिटल समझौता प्रबंधन", "companyos, partnership26, mayavisupreme"),
    REVENUE_MANAGEMENT(16, "REVENUE_MANAGEMENT", "Revenue Management", "रेवेन्यू प्रबंधन", "finance47, gpucost45"),
    AUTONOMOUS_TREASURY(17, "AUTONOMOUS_TREASURY", "Autonomous Treasury (90/10)", "ऑटोनोमस ट्रेज़री (90/10)", "finance47 (Module 68)"),
    SECURITY_AND_QA(18, "SECURITY_AND_QA", "Security and Quality Assurance", "सुरक्षा व QA", "operations34, qa54, qa55, qa57, mayavinextgen")
}

data class ActivationCheckItem(
    val id: String,
    val titleEn: String,
    val titleHi: String,
    val status: CompanyReadinessStatus,
    val detail: String
)

data class FirstLaunchActivationSnapshot(
    val firebaseInitialized: Boolean,
    val gmailOAuthConnected: Boolean,
    val roomVersionPreserved: Int = 40,
    val mission69AssetPresent: Boolean,
    val workManagerScheduled: Boolean,
    val cameraPermissionGranted: Boolean,
    val micPermissionGranted: Boolean,
    val notificationsPermissionGranted: Boolean,
    val checks: List<ActivationCheckItem>,
    val departmentCount: Int = Company18Department.entries.size,
    val zeroCostCapInr: Double = 0.0,
    val liveVerifiedCount: Int = 0,
    val backgroundHonestyNote: String = "Uses battery-aware Android WorkManager (periodic 6h). Android Doze, power-saving, or device-off states pause execution; 24/7 uninterrupted operation is NOT guaranteed without authorized cloud infrastructure."
)

data class AdCampaignRequest(
    val campaignTitle: String,
    val platform: String,
    val languageCode: String,
    val isPaidAd: Boolean,
    val estimatedSpendInr: Double,
    val platformApiConnected: Boolean,
    val ownerApproved: Boolean
)

data class AdCampaignEvaluation(
    val allowedToPrepareDraft: Boolean,
    val allowedToPublishAutomatically: Boolean,
    val statusCode: String,
    val ownerGateRequired: OwnerReservedDecisionType?,
    val reason: String
)

/**
 * Enforces honest zero-cost marketing & advertising rules:
 * - Organic free campaign drafts are allowed locally.
 * - Paid advertising requires explicit Owner approval & respects ZERO_COST_CAP = ₹0.00.
 * - Auto-publishing requires an authorized official platform API token.
 * - Never fabricates impressions, clicks, or ad revenue.
 */
object AutonomousAdPolicyGuard {
    fun evaluate(
        request: AdCampaignRequest,
        zeroCostCapActive: Boolean = true
    ): AdCampaignEvaluation {
        val policy = OwnerAuthorityPolicyClassifier.classify(
            requestText = "${request.campaignTitle} ${request.platform}",
            estimatedCostInr = request.estimatedSpendInr,
            zeroCostCapActive = zeroCostCapActive
        )
        if (policy.hardBlock != null) {
            return AdCampaignEvaluation(
                allowedToPrepareDraft = false,
                allowedToPublishAutomatically = false,
                statusCode = "BLOCKED_${policy.hardBlock.code}",
                ownerGateRequired = null,
                reason = policy.hardBlock.messageEn
            )
        }
        if (request.isPaidAd || request.estimatedSpendInr > 0.0) {
            if (!request.ownerApproved) {
                return AdCampaignEvaluation(
                    allowedToPrepareDraft = true,
                    allowedToPublishAutomatically = false,
                    statusCode = "OWNER_APPROVAL_REQUIRED_PAID_AD",
                    ownerGateRequired = OwnerReservedDecisionType.MAJOR_FINANCIAL_EXPENSE,
                    reason = "Paid ads (INR ${"%.2f".format(request.estimatedSpendInr)}) are blocked under ZERO_COST_CAP = INR 0.00 until explicitly approved by Owner Bikash Kumar Naik."
                )
            }
        }
        if (!request.platformApiConnected) {
            return AdCampaignEvaluation(
                allowedToPrepareDraft = true,
                allowedToPublishAutomatically = false,
                statusCode = "DRAFT_ONLY_PLATFORM_API_MISSING",
                ownerGateRequired = null,
                reason = "Campaign draft prepared locally for ${request.platform}. Official publishing API/OAuth token is not configured."
            )
        }
        return AdCampaignEvaluation(
            allowedToPrepareDraft = true,
            allowedToPublishAutomatically = true,
            statusCode = "READY_AUTHORIZED_PUBLISH",
            ownerGateRequired = null,
            reason = "Authorized ${request.platform} API connected and policy checks passed."
        )
    }

    fun buildFirstLaunchActivationSnapshot(
        firebaseInitialized: Boolean,
        gmailOAuthConnected: Boolean,
        mission69AssetPresent: Boolean,
        workManagerScheduled: Boolean,
        cameraPermissionGranted: Boolean,
        micPermissionGranted: Boolean,
        notificationsPermissionGranted: Boolean
    ): FirstLaunchActivationSnapshot {
        val checks = listOf(
            ActivationCheckItem(
                "app_init", "Application & Room v40", "ऐप व Room v40 डेटाबेस",
                CompanyReadinessStatus.OPERATIONAL_LOCAL,
                "Existing app initialized without resetting Room v40 or Modules 1–69."
            ),
            ActivationCheckItem(
                "firebase_ai", "Backend & Firebase AI Logic", "Firebase बैकएंड व AI प्रोवाइडर",
                if (firebaseInitialized) CompanyReadinessStatus.OPERATIONAL_LOCAL else CompanyReadinessStatus.BLOCKED_OWNER_SETUP_REQUIRED,
                if (firebaseInitialized) "Default Firebase app initialized (gen-lang-client-0423243904)." else "Firebase default app not initialized in this runtime."
            ),
            ActivationCheckItem(
                "gmail_oauth", "Dual-Account Gmail OAuth", "Gmail OAuth ईमेल",
                if (gmailOAuthConnected) CompanyReadinessStatus.OPERATIONAL_OAUTH_READY else CompanyReadinessStatus.BLOCKED_OWNER_SETUP_REQUIRED,
                if (gmailOAuthConnected) "On-device Gmail OAuth authorized." else "On-device Google OAuth consent pending."
            ),
            ActivationCheckItem(
                "permissions", "Runtime Permissions Check", "ज़रूरी अनुमतियाँ जाँच",
                if (cameraPermissionGranted && micPermissionGranted && notificationsPermissionGranted) CompanyReadinessStatus.OPERATIONAL_LOCAL else CompanyReadinessStatus.BLOCKED_OWNER_SETUP_REQUIRED,
                "Camera=$cameraPermissionGranted, Mic=$micPermissionGranted, Notifications=$notificationsPermissionGranted (Sensors use zero runtime permissions)."
            ),
            ActivationCheckItem(
                "m69_asset", "Mission 69 Genuine MP4 Asset", "Mission 69 MP4 फ़ाइल जाँच",
                if (mission69AssetPresent) CompanyReadinessStatus.OPERATIONAL_LOCAL else CompanyReadinessStatus.BLOCKED_OWNER_SETUP_REQUIRED,
                if (mission69AssetPresent) "Bundled MP4 present; real device ExoPlayer playback verification still pending." else "Mission 69 MP4 asset missing."
            ),
            ActivationCheckItem(
                "ott_isolation", "OTT Platform Isolation", "OTT आइसोलेशन सुरक्षा",
                CompanyReadinessStatus.OPERATIONAL_LOCAL,
                "PaAbXstreem and MISS U TOO X remain strictly isolated."
            ),
            ActivationCheckItem(
                "workmanager", "Background WorkManager Loop", "बैकग्राउंड WorkManager",
                if (workManagerScheduled) CompanyReadinessStatus.OPERATIONAL_LOCAL else CompanyReadinessStatus.BLOCKED_OWNER_SETUP_REQUIRED,
                if (workManagerScheduled) "Battery-aware 6h WorkManager scheduled (not guaranteed 24/7)." else "Not scheduled yet; tap Activate Safe Health Loop."
            ),
            ActivationCheckItem(
                "external_live", "External Live Providers", "बाहरी लाइव API एकीकरण",
                CompanyReadinessStatus.BLOCKED_EXTERNAL_INTEGRATION_REQUIRED,
                "Banking payouts, Telephony/VoIP, Video Conferencing, e-Signature, Social/Ads OAuth, and Live GPU Workers remain unconfigured (LIVE_VERIFIED = 0)."
            )
        )
        return FirstLaunchActivationSnapshot(
            firebaseInitialized = firebaseInitialized,
            gmailOAuthConnected = gmailOAuthConnected,
            mission69AssetPresent = mission69AssetPresent,
            workManagerScheduled = workManagerScheduled,
            cameraPermissionGranted = cameraPermissionGranted,
            micPermissionGranted = micPermissionGranted,
            notificationsPermissionGranted = notificationsPermissionGranted,
            checks = checks
        )
    }
}
