package com.example.ott40

import com.example.data.local.Phase40OttAnalyticsEntity
import com.example.data.local.Phase40OttContentRightsEntity
import com.example.data.local.Phase40OttEpisodeEntity
import com.example.data.local.Phase40OttModerationRecordEntity
import com.example.data.local.Phase40OttMovieEntity
import com.example.data.local.Phase40OttReleaseCalendarEntity
import com.example.data.local.Phase40OttSeasonEntity
import com.example.data.local.Phase40OttSeriesEntity
import com.example.data.local.Phase40OttStreamingAssetEntity
import com.example.data.local.Phase40OttSubscriptionEntity

/**
 * Phase 40: PAABXSTREEM Domain Models, Enums, Catalogs, and Cross-Platform Client Contracts.
 */

enum class OttContentFormat(val code: String, val label: String, val defaultDurationMinutes: Int) {
    FEATURE_FILM("FEATURE_FILM", "Feature Film", 130),
    MICRO_DRAMA("MICRO_DRAMA", "Micro Drama (~10m)", 10),
    DAILY_SERIAL("DAILY_SERIAL", "Daily Serial", 22),
    WEB_SERIES("WEB_SERIES", "Web Series", 42),
    SHORT_FILM("SHORT_FILM", "Short Film", 18),
    MINI_SERIES("MINI_SERIES", "Mini-Series", 35),
    DOCUMENTARY("DOCUMENTARY", "Documentary", 55),
    ANIMATED_ENTERTAINMENT("ANIMATED_ENTERTAINMENT", "Animated Entertainment", 90),
    TRAILER_TEASER("TRAILER_TEASER", "Trailer / Teaser", 3),
    BEHIND_THE_SCENES("BEHIND_THE_SCENES", "Behind-the-Scenes", 15)
}

enum class OttReleaseMode(val code: String, val displayName: String, val description: String) {
    MANUAL(
        "MANUAL",
        "Manual Mode",
        "Owner manually approves every production handoff, schedule, and release package."
    ),
    SUPERVISED_AI(
        "SUPERVISED_AI",
        "Supervised AI Mode",
        "PaAbXstreem AI CEO prepares schedules, QA audits, and release packages; Owner signs off before publishing."
    ),
    APPROVED_AUTONOMOUS(
        "APPROVED_AUTONOMOUS",
        "Approved Autonomous Mode",
        "Automated scheduling & publishing permitted ONLY for owner-authorized rights, verified QC assets, and spending limits."
    )
}

enum class FilmPremiereStage(val index: Int, val code: String, val label: String) {
    ANNOUNCEMENT(1, "ANNOUNCEMENT", "1. Film Announcement"),
    FIRST_LOOK_POSTER(2, "FIRST_LOOK_POSTER", "2. First Look Poster"),
    CHARACTER_GLIMPSE(3, "CHARACTER_GLIMPSE", "3. Character Glimpse"),
    TEASER(4, "TEASER", "4. Teaser"),
    OFFICIAL_TRAILER(5, "OFFICIAL_TRAILER", "5. Official Trailer"),
    COUNTDOWN(6, "COUNTDOWN", "6. Premiere Countdown"),
    GLOBAL_PREMIERE(7, "GLOBAL_PREMIERE", "7. Global Premiere"),
    FULL_FILM_STREAMING(8, "FULL_FILM_STREAMING", "8. Full Film Streaming"),
    BEHIND_THE_SCENES(9, "BEHIND_THE_SCENES", "9. Behind-the-Scenes Release"),
    PROMOTIONAL_CLIPS(10, "PROMOTIONAL_CLIPS", "10. Promotional Clips");

    companion object {
        fun byIndex(index: Int): FilmPremiereStage =
            entries.find { it.index == index } ?: ANNOUNCEMENT
    }
}

enum class OttMonetizationModel(val code: String, val label: String, val billingSummary: String) {
    AVOD_FREE("AVOD_FREE", "Free with Advertising (AVOD)", "Ad-supported catalog tier (Ad network adapter not yet activated)"),
    SVOD_PREMIUM("SVOD_PREMIUM", "Premium Subscription (SVOD)", "Ad-free 4K HDR & early access (Merchant account pending)"),
    MONTHLY_MEMBERSHIP("MONTHLY_MEMBERSHIP", "Monthly Membership", "Recurring monthly pass (Razorpay/Stripe/Play Billing adapter)"),
    ANNUAL_MEMBERSHIP("ANNUAL_MEMBERSHIP", "Annual Membership", "Discounted 12-month pass with tax invoice support"),
    PPV("PPV", "Pay-Per-View (TVOD)", "48-hour rental window for select feature films"),
    DIGITAL_PREMIERE_ACCESS("DIGITAL_PREMIERE_ACCESS", "Digital Premiere Access", "Day-one global digital premiere ticket"),
    SPONSORED("SPONSORED", "Sponsored Content", "Disclosed sponsor-backed episodes & shows"),
    BRAND_PARTNERSHIP("BRAND_PARTNERSHIP", "Authorized Brand Partnerships", "Owner-signed commercial brand integrations only")
}

enum class BigScreenTarget(
    val code: String,
    val displayName: String,
    val readinessStatus: String,
    val capabilitiesNote: String
) {
    ANDROID_TV(
        "ANDROID_TV",
        "Android TV / Leanback",
        "ARCHITECTURE_READY",
        "D-pad focus navigation, 16:9 hero banner & shared Firestore/REST OTT contract ready; TV APK packaging pending."
    ),
    GOOGLE_TV(
        "GOOGLE_TV",
        "Google TV",
        "ARCHITECTURE_READY",
        "Watch Next catalog schema & unified account model ready; Play TV certification pending."
    ),
    SMART_TV(
        "SMART_TV",
        "Smart TV (Tizen / webOS)",
        "PLANNED_MODULAR_API",
        "Connects via shared backend REST/GraphQL OTT contract; native TV client apps not yet built."
    ),
    WEB_BIG_SCREEN(
        "WEB_BIG_SCREEN",
        "Web Big-Screen Player",
        "PLANNED_MODULAR_API",
        "HLS/DASH adaptive web player contract defined; web frontend deployment pending."
    ),
    PROJECTOR_CINEMA(
        "PROJECTOR_CINEMA",
        "Projector Cinema Playback",
        "LOCAL_PLAYER_READY",
        "High-contrast cinema UI, 2.39:1 aspect ratio lock, subtitle & audio selector ready on Android Media3."
    ),
    DIGITAL_MOVIE_HALL(
        "DIGITAL_MOVIE_HALL",
        "PaAbXstreem Digital Movie Hall (Future)",
        "CONCEPT_NOT_AVAILABLE",
        "Physical cinema-hall distribution is NOT available until real theatre partnerships, agreements & DCI/KDM technical integrations exist."
    )
}

data class OttLanguageSpec(
    val code: String,
    val name: String,
    val nativeLabel: String,
    val defaultRegionsCsv: String
)

data class OttProductionDepartmentLink(
    val roleNumber: Int,
    val roleTitle: String,
    val linkedStudioRouteKey: String,
    val responsibility: String
)

data class RecommendationShelf(
    val shelfId: String,
    val title: String,
    val subtitle: String,
    val items: List<OttCatalogSummaryItem>
)

data class OttCatalogSummaryItem(
    val contentId: String,
    val contentType: String, // MOVIE, SERIES
    val title: String,
    val subtitle: String,
    val genre: String,
    val styleCategory: String,
    val languageCode: String,
    val formatLabel: String,
    val ageRating: String,
    val statusBadge: String,
    val matchScore: Int
)

interface OttPlatformClientContract {
    val clientPlatformId: String
    suspend fun fetchCatalogMovies(): List<Phase40OttMovieEntity>
    suspend fun fetchCatalogSeries(): List<Phase40OttSeriesEntity>
    suspend fun fetchReleaseCalendar(): List<Phase40OttReleaseCalendarEntity>
    suspend fun fetchStreamingInfrastructureStatus(): List<Phase40OttStreamingAssetEntity>
}

interface OttLanguageAdapter {
    val languageSpec: OttLanguageSpec
    fun buildMetadataScaffold(contentTitle: String): String
}

class StandardOttLanguageAdapter(override val languageSpec: OttLanguageSpec) : OttLanguageAdapter {
    override fun buildMetadataScaffold(contentTitle: String): String =
        "$contentTitle [${languageSpec.name} / ${languageSpec.nativeLabel} — Localization Scaffold]"
}

data class OttPaymentGatewayAdapterSpec(
    val gatewayId: String,
    val displayName: String,
    val supportedRegions: String,
    val supportedModels: String,
    val status: String,
    val liveActivationRequirement: String
)

data class OttMarketingChannelSpec(
    val channelId: String,
    val displayName: String,
    val supportedFormats: String,
    val authorizationStatus: String,
    val complianceNote: String
)

object PaAbXstreemCatalog {

    const val HONESTY_CHARTER =
        "PAABXSTREEM OTT Architecture Active (Local Catalog, Scheduling, QC & Governance). " +
            "Live global HLS/DASH video streaming, cloud CDN, transcoding, GPU video generation, and real payment processing " +
            "are NOT CONNECTED until backend hosting, CDN, merchant accounts, and Owner (Bikash Kumar Naik) approval are completed."

    val INITIAL_14_LANGUAGES: List<OttLanguageSpec> = listOf(
        OttLanguageSpec("hi", "Hindi", "हिन्दी", "IN,NP,AE,US,GB"),
        OttLanguageSpec("en", "English", "English", "GLOBAL"),
        OttLanguageSpec("or", "Odia", "ଓଡ଼ିଆ", "IN,GLOBAL"),
        OttLanguageSpec("bn", "Bengali", "বাংলা", "IN,BD,GLOBAL"),
        OttLanguageSpec("ta", "Tamil", "தமிழ்", "IN,SG,MY,LK,GLOBAL"),
        OttLanguageSpec("te", "Telugu", "తెలుగు", "IN,US,GLOBAL"),
        OttLanguageSpec("ml", "Malayalam", "മലയാളം", "IN,AE,GLOBAL"),
        OttLanguageSpec("kn", "Kannada", "ಕನ್ನಡ", "IN,GLOBAL"),
        OttLanguageSpec("mr", "Marathi", "मराठी", "IN,GLOBAL"),
        OttLanguageSpec("es", "Spanish", "Español", "ES,MX,LATAM,US"),
        OttLanguageSpec("fr", "French", "Français", "FR,CA,BE,CH,AF"),
        OttLanguageSpec("ar", "Arabic", "العربية", "AE,SA,EG,MENA"),
        OttLanguageSpec("ja", "Japanese", "日本語", "JP,GLOBAL"),
        OttLanguageSpec("ko", "Korean", "한국어", "KR,GLOBAL")
    )

    val GLOBAL_18_PLUS_LANGUAGES: List<OttLanguageSpec> = INITIAL_14_LANGUAGES + listOf(
        OttLanguageSpec("pa", "Punjabi", "ਪੰਜਾਬੀ", "IN,CA,GB,US"),
        OttLanguageSpec("gu", "Gujarati", "ગુજરાતી", "IN,US,GB,GLOBAL"),
        OttLanguageSpec("de", "German", "Deutsch", "DE,AT,CH"),
        OttLanguageSpec("pt", "Portuguese", "Português", "BR,PT,GLOBAL")
    )

    val COORDINATED_17_PRODUCTION_DEPARTMENTS: List<OttProductionDepartmentLink> = listOf(
        OttProductionDepartmentLink(1, "AI Story Writer", "STORY", "Develops original film, serial & micro-drama stories"),
        OttProductionDepartmentLink(2, "Screenplay Director", "STORY", "Structures acts, episodes & pacing for OTT retention"),
        OttProductionDepartmentLink(3, "Dialogue Writer", "STORY", "Writes culturally authentic multilingual dialogues"),
        OttProductionDepartmentLink(4, "Character Designer", "CHARACTER_DNA", "Creates cast profiles, looks & wardrobe specs"),
        OttProductionDepartmentLink(5, "Character Consistency Engine", "CHARACTER_DNA", "Locks 9-attribute visual identity across episodes"),
        OttProductionDepartmentLink(6, "AI Acting Director", "AUDIO", "Directs emotional delivery, posture & expressions"),
        OttProductionDepartmentLink(7, "Cinematography Director", "CINEMATOGRAPHY", "Plans camera angles, lighting & 2.39:1 / 16:9 framing"),
        OttProductionDepartmentLink(8, "Scene Generation Engine", "STORYBOARD", "Breaks episodes into storyboarded shots & scenes"),
        OttProductionDepartmentLink(9, "Video Generation Engine", "VIDEO", "Routes verified shots to authorized GPU/API adapters"),
        OttProductionDepartmentLink(10, "Music Composer", "AUDIO", "Composes original title tracks, BGM & character motifs"),
        OttProductionDepartmentLink(11, "Voice & Dubbing Engine", "AUDIO", "Manages consent-verified voices & 14-language dubbing"),
        OttProductionDepartmentLink(12, "Sound Design Engine", "AUDIO", "Designs foley, ambience & cinema spatial audio mixes"),
        OttProductionDepartmentLink(13, "VFX Department", "VFX", "Plans CGI, rotoscoping & visual effects compositing"),
        OttProductionDepartmentLink(14, "Editing Department", "EDITOR", "Assembles multi-track timelines, recaps & trailers"),
        OttProductionDepartmentLink(15, "Rendering Department", "RENDER", "Validates Media3/FFmpeg encodes & master outputs"),
        OttProductionDepartmentLink(16, "Quality Assurance Department", "SUPREME_FILM", "Executes mandatory 8-point QC before OTT handoff"),
        OttProductionDepartmentLink(17, "OTT Distribution Department", "PAABXSTREEM", "Packages metadata, rights, subtitles & release calendars")
    )

    val PAYMENT_GATEWAY_ADAPTERS: List<OttPaymentGatewayAdapterSpec> = listOf(
        OttPaymentGatewayAdapterSpec(
            gatewayId = "razorpay",
            displayName = "Razorpay (India & Global UPI/Cards)",
            supportedRegions = "India (INR) & International Cards",
            supportedModels = "Monthly/Annual Subscriptions, PPV, Digital Premiere",
            status = "NOT_ACTIVATED_PENDING_MERCHANT_AND_OWNER",
            liveActivationRequirement = "Verified Razorpay Merchant KYC + Backend Webhook Secret + Owner Approval"
        ),
        OttPaymentGatewayAdapterSpec(
            gatewayId = "google_play_billing",
            displayName = "Google Play Billing (Android Digital OTT)",
            supportedRegions = "Global Play Store Markets",
            supportedModels = "In-App OTT Subscriptions & Digital Premiere Access",
            status = "NOT_ACTIVATED_PENDING_MERCHANT_AND_OWNER",
            liveActivationRequirement = "Play Console Merchant Verification + Real-Time Developer Notifications + Owner Approval"
        ),
        OttPaymentGatewayAdapterSpec(
            gatewayId = "stripe",
            displayName = "Stripe Global Billing",
            supportedRegions = "Global Web & Smart TV Subscriptions",
            supportedModels = "Multi-currency SVOD, PPV, Tax Invoices & Refunds",
            status = "NOT_ACTIVATED_PENDING_MERCHANT_AND_OWNER",
            liveActivationRequirement = "Verified Stripe Business Account + Backend Secret Key + Owner Approval"
        )
    )

    val MARKETING_CHANNELS: List<OttMarketingChannelSpec> = listOf(
        OttMarketingChannelSpec("youtube", "YouTube Trailers & Shorts", "Official Trailers, Teasers, Episode Clips", "OAUTH_NOT_CONNECTED", "Official YouTube Data API OAuth + Owner sign-off required"),
        OttMarketingChannelSpec("instagram", "Instagram Reels & Posters", "First-Look Posters, Micro-Drama 60s Reels", "OAUTH_NOT_CONNECTED", "Official Meta Graph API OAuth + Owner spend cap required"),
        OttMarketingChannelSpec("facebook", "Facebook Watch & Premieres", "Daily Serial Promos, Countdown Announcements", "OAUTH_NOT_CONNECTED", "Official Meta Marketing API + policy compliance required"),
        OttMarketingChannelSpec("tiktok", "TikTok Global Trailers", "Vertical Micro-Drama Hooks & Multilingual Teasers", "OAUTH_NOT_CONNECTED", "Official TikTok Content Posting API + regional compliance required")
    )

    fun seedStreamingInfrastructure(now: Long): List<Phase40OttStreamingAssetEntity> = listOf(
        Phase40OttStreamingAssetEntity(
            assetId = "infra_local_media3",
            contentId = "PLATFORM_GLOBAL",
            componentLayer = "LOCAL_MEDIA3_PREVIEW",
            adapterName = "Android Jetpack Media3 Local Preview Player",
            protocolSpec = "Local MP4 / HLS / WebVTT playback on Android devices",
            readinessStatus = "LOCAL_MEDIA3_READY",
            externalConfigRequired = false,
            estimatedMonthlyCostUsd = "$0/mo (On-device)",
            healthStatus = "LOCAL_OK",
            honestyNote = "Local Android playback & cinema controls work on-device; does not provide global cloud CDN streaming.",
            updatedAt = now
        ),
        Phase40OttStreamingAssetEntity(
            assetId = "infra_cloud_storage",
            contentId = "PLATFORM_GLOBAL",
            componentLayer = "SECURE_STORAGE",
            adapterName = "Cloud Video Master Object Storage (GCS / S3 / R2)",
            protocolSpec = "Signed URLs + Encrypted Master Video Vault",
            readinessStatus = "REQUIRES_PAID_INFRA",
            externalConfigRequired = true,
            estimatedMonthlyCostUsd = "$20-$500+/mo based on TB stored",
            healthStatus = "EXTERNAL_UNCONFIGURED",
            honestyNote = "NOT CONNECTED. Firebase Firestore stores OTT metadata only; master video blobs require dedicated Cloud Object Storage.",
            updatedAt = now
        ),
        Phase40OttStreamingAssetEntity(
            assetId = "infra_transcoder",
            contentId = "PLATFORM_GLOBAL",
            componentLayer = "TRANSCODER",
            adapterName = "Cloud Adaptive Bitrate Transcoding Pipeline",
            protocolSpec = "Multi-ladder 360p/720p/1080p/4K HDR H.264/HEVC/AV1",
            readinessStatus = "REQUIRES_PAID_INFRA",
            externalConfigRequired = true,
            estimatedMonthlyCostUsd = "$50-$1,500+/mo based on render minutes",
            healthStatus = "EXTERNAL_UNCONFIGURED",
            honestyNote = "NOT CONNECTED. Requires Google Cloud Transcoder API, AWS MediaConvert, or Mux backend.",
            updatedAt = now
        ),
        Phase40OttStreamingAssetEntity(
            assetId = "infra_abr_hls_dash",
            contentId = "PLATFORM_GLOBAL",
            componentLayer = "ABR_HLS_DASH",
            adapterName = "HLS (.m3u8) & MPEG-DASH (.mpd) Packager",
            protocolSpec = "CMAF segmented ABR manifests with multi-audio & VTT",
            readinessStatus = "ARCHITECTURE_READY_NOT_CONNECTED",
            externalConfigRequired = true,
            estimatedMonthlyCostUsd = "Included with Cloud Transcoder/Mux",
            healthStatus = "EXTERNAL_UNCONFIGURED",
            honestyNote = "NOT CONNECTED. Manifest schemas defined; live streaming awaits external packager.",
            updatedAt = now
        ),
        Phase40OttStreamingAssetEntity(
            assetId = "infra_global_cdn",
            contentId = "PLATFORM_GLOBAL",
            componentLayer = "CDN_DELIVERY",
            adapterName = "Global Edge CDN (Cloudflare / Cloud CDN / Fastly)",
            protocolSpec = "Global edge caching + signed playback cookies",
            readinessStatus = "REQUIRES_PAID_INFRA",
            externalConfigRequired = true,
            estimatedMonthlyCostUsd = "$50-$2,000+/mo based on viewer egress TB",
            healthStatus = "EXTERNAL_UNCONFIGURED",
            honestyNote = "NOT CONNECTED. Firebase alone does NOT provide global OTT video CDN streaming.",
            updatedAt = now
        ),
        Phase40OttStreamingAssetEntity(
            assetId = "infra_playback_auth",
            contentId = "PLATFORM_GLOBAL",
            componentLayer = "PLAYBACK_AUTH",
            adapterName = "Signed Playback Token & Entitlement Verifier",
            protocolSpec = "Short-lived JWT/HMAC playback tokens bound to Firebase Auth UID",
            readinessStatus = "ARCHITECTURE_READY_NOT_CONNECTED",
            externalConfigRequired = true,
            estimatedMonthlyCostUsd = "Backend Cloud Run/Functions usage",
            healthStatus = "EXTERNAL_UNCONFIGURED",
            honestyNote = "NOT CONNECTED. Requires backend token-minting service after payment & rights verification.",
            updatedAt = now
        ),
        Phase40OttStreamingAssetEntity(
            assetId = "infra_drm",
            contentId = "PLATFORM_GLOBAL",
            componentLayer = "DRM_WIDEVINE",
            adapterName = "Widevine / FairPlay / PlayReady DRM Adapter",
            protocolSpec = "CENC Multi-DRM License Server Interface",
            readinessStatus = "REQUIRES_PAID_INFRA",
            externalConfigRequired = true,
            estimatedMonthlyCostUsd = "$250-$1,000+/mo DRM license provider",
            healthStatus = "EXTERNAL_UNCONFIGURED",
            honestyNote = "NOT CONNECTED. Requires commercial multi-DRM vendor contract.",
            updatedAt = now
        ),
        Phase40OttStreamingAssetEntity(
            assetId = "infra_subtitle_audio",
            contentId = "PLATFORM_GLOBAL",
            componentLayer = "SUBTITLE_VTT",
            adapterName = "Multi-Language WebVTT & Audio Track Manifest Manager",
            protocolSpec = "14+ language tracks (hi, en, or, bn, ta, te, ml, kn, mr, es, fr, ar, ja, ko)",
            readinessStatus = "ARCHITECTURE_READY_NOT_CONNECTED",
            externalConfigRequired = true,
            estimatedMonthlyCostUsd = "Storage + voice dubbing API usage",
            healthStatus = "EXTERNAL_UNCONFIGURED",
            honestyNote = "Metadata & QC honesty guard active locally; actual dubbed tracks require voice backend + Cloud Storage.",
            updatedAt = now
        ),
        Phase40OttStreamingAssetEntity(
            assetId = "infra_telemetry_backup",
            contentId = "PLATFORM_GLOBAL",
            componentLayer = "HEALTH_MONITOR",
            adapterName = "Streaming Telemetry, SLA Health & Disaster Backup",
            protocolSpec = "Rebuffer/startup latency probes + multi-region catalog backup",
            readinessStatus = "ARCHITECTURE_READY_NOT_CONNECTED",
            externalConfigRequired = true,
            estimatedMonthlyCostUsd = "$30-$300+/mo observability & backup",
            healthStatus = "EXTERNAL_UNCONFIGURED",
            honestyNote = "Local Room/Firestore health logs active; global CDN QoS telemetry awaits live streaming infrastructure.",
            updatedAt = now
        )
    )

    fun seedStarterMonetizationCatalog(now: Long): List<Phase40OttSubscriptionEntity> = listOf(
        Phase40OttSubscriptionEntity(
            planId = "plan_avod_free",
            planName = "PaAbXstreem Free (AVOD)",
            monetizationModel = OttMonetizationModel.AVOD_FREE.code,
            gatewayAdapter = "AD_NETWORK_PENDING",
            currencyCode = "INR",
            priceDisplayAmount = 0.0,
            billingCycle = "FREE",
            taxAndInvoiceSupport = "N/A (Free Ad-Supported Tier)",
            refundPolicySummary = "No charge to viewer",
            status = "DRAFT_CATALOG",
            liveBillingEnabled = false,
            revenueGuaranteeNote = "Draft plan only. Ad network integration not yet activated; zero revenue guaranteed.",
            updatedAt = now
        ),
        Phase40OttSubscriptionEntity(
            planId = "plan_svod_monthly",
            planName = "PaAbXstreem Premium Monthly (SVOD)",
            monetizationModel = OttMonetizationModel.MONTHLY_MEMBERSHIP.code,
            gatewayAdapter = "RAZORPAY",
            currencyCode = "INR",
            priceDisplayAmount = 199.0,
            billingCycle = "MONTHLY",
            taxAndInvoiceSupport = "GST Invoice + Automated Receipt Schema Ready",
            refundPolicySummary = "Pro-rated / 7-day compliance refund policy (Pending legal sign-off)",
            status = "OWNER_APPROVAL_REQUIRED",
            liveBillingEnabled = false,
            revenueGuaranteeNote = "NOT ACTIVATED. Requires verified merchant KYC, backend webhook keys & Owner approval.",
            updatedAt = now
        ),
        Phase40OttSubscriptionEntity(
            planId = "plan_svod_annual",
            planName = "PaAbXstreem Cinema Annual Pass",
            monetizationModel = OttMonetizationModel.ANNUAL_MEMBERSHIP.code,
            gatewayAdapter = "GOOGLE_PLAY_BILLING",
            currencyCode = "INR",
            priceDisplayAmount = 1499.0,
            billingCycle = "ANNUAL",
            taxAndInvoiceSupport = "Play Console Tax & GST Receipt Compliance",
            refundPolicySummary = "Google Play Refund & Cancellation Policy",
            status = "OWNER_APPROVAL_REQUIRED",
            liveBillingEnabled = false,
            revenueGuaranteeNote = "NOT ACTIVATED. Requires Play Console merchant setup & Owner approval.",
            updatedAt = now
        ),
        Phase40OttSubscriptionEntity(
            planId = "plan_digital_premiere",
            planName = "Global Digital Premiere Access (TVOD / PPV)",
            monetizationModel = OttMonetizationModel.DIGITAL_PREMIERE_ACCESS.code,
            gatewayAdapter = "STRIPE",
            currencyCode = "USD",
            priceDisplayAmount = 4.99,
            billingCycle = "ONE_TIME_PPV",
            taxAndInvoiceSupport = "Global VAT / GST Tax Invoice Adapter",
            refundPolicySummary = "Refundable prior to playback start",
            status = "OWNER_APPROVAL_REQUIRED",
            liveBillingEnabled = false,
            revenueGuaranteeNote = "NOT ACTIVATED. Real payments remain disabled until Stripe merchant account & Owner approval.",
            updatedAt = now
        )
    )

    fun seedStarterMovies(now: Long): List<Phase40OttMovieEntity> = listOf(
        Phase40OttMovieEntity(
            movieId = "ott_mov_konark_horizon",
            linkedProductionId = null,
            title = "Konark Horizon: Rise of the Sun Forge",
            logline = "An original mythological sci-fi spectacle crafted by Bikash AI Studio for global PaAbXstreem premiere.",
            formatType = OttContentFormat.FEATURE_FILM.code,
            styleCategory = "BOLLYWOOD",
            genre = "Sci-Fi Mythological Action",
            primaryLanguageCode = "hi",
            durationMinutes = 138,
            ageRating = "UA_13",
            premiereStageIndex = 3,
            premiereStageLabel = FilmPremiereStage.CHARACTER_GLIMPSE.label,
            productionStatus = "IN_PRODUCTION",
            isFeaturedBanner = true,
            isTrending = true,
            isLatestRelease = false,
            isUpcomingPremiere = true,
            monetizationModel = OttMonetizationModel.DIGITAL_PREMIERE_ACCESS.code,
            releaseTimestampMs = now + 21L * 86_400_000L,
            videoAssetVerified = false,
            audioSyncedVerified = false,
            subtitlesVerified = false,
            metadataVerified = true,
            rightsVerified = false,
            liveStreamAvailable = false,
            createdAt = now,
            updatedAt = now
        ),
        Phase40OttMovieEntity(
            movieId = "ott_mov_starlight_protocol",
            linkedProductionId = null,
            title = "Starlight Protocol",
            logline = "A deep-space rescue crew races an artificial nebula in this Hollywood-style original cinema production.",
            formatType = OttContentFormat.FEATURE_FILM.code,
            styleCategory = "HOLLYWOOD",
            genre = "Sci-Fi Thriller",
            primaryLanguageCode = "en",
            durationMinutes = 124,
            ageRating = "UA_13",
            premiereStageIndex = 2,
            premiereStageLabel = FilmPremiereStage.FIRST_LOOK_POSTER.label,
            productionStatus = "QC_PENDING",
            isFeaturedBanner = false,
            isTrending = true,
            isLatestRelease = true,
            isUpcomingPremiere = true,
            monetizationModel = OttMonetizationModel.SVOD_PREMIUM.code,
            releaseTimestampMs = now + 35L * 86_400_000L,
            videoAssetVerified = false,
            audioSyncedVerified = false,
            subtitlesVerified = false,
            metadataVerified = true,
            rightsVerified = false,
            liveStreamAvailable = false,
            createdAt = now,
            updatedAt = now
        ),
        Phase40OttMovieEntity(
            movieId = "ott_mov_chilika_dawn",
            linkedProductionId = null,
            title = "Chilika Dawn (ଚିଲିକା ସକାଳ)",
            logline = "A heartwarming Odia regional musical drama celebrating coastal resilience and family bonds.",
            formatType = OttContentFormat.FEATURE_FILM.code,
            styleCategory = "REGIONAL",
            genre = "Musical Family Drama",
            primaryLanguageCode = "or",
            durationMinutes = 116,
            ageRating = "U",
            premiereStageIndex = 1,
            premiereStageLabel = FilmPremiereStage.ANNOUNCEMENT.label,
            productionStatus = "PLANNED",
            isFeaturedBanner = false,
            isTrending = false,
            isLatestRelease = false,
            isUpcomingPremiere = true,
            monetizationModel = OttMonetizationModel.AVOD_FREE.code,
            releaseTimestampMs = now + 45L * 86_400_000L,
            videoAssetVerified = false,
            audioSyncedVerified = false,
            subtitlesVerified = false,
            metadataVerified = true,
            rightsVerified = false,
            liveStreamAvailable = false,
            createdAt = now,
            updatedAt = now
        )
    )

    fun seedStarterSeries(now: Long): Triple<List<Phase40OttSeriesEntity>, List<Phase40OttSeasonEntity>, List<Phase40OttEpisodeEntity>> {
        val series = listOf(
            Phase40OttSeriesEntity(
                seriesId = "ott_ser_midnight_10",
                linkedProductionId = null,
                title = "Midnight Express 10",
                premise = "A high-intensity 10-minute Micro Drama thriller where every stop reveals a shocking cliffhanger.",
                seriesFormat = OttContentFormat.MICRO_DRAMA.code,
                styleCategory = "ORIGINAL",
                genre = "Crime Thriller",
                primaryLanguageCode = "hi",
                defaultEpisodeMinutes = 10,
                plannedEpisodesCount = 12,
                ageRating = "UA_13",
                releaseTimezone = "Asia/Kolkata",
                dailyReleaseTimeLocal = "21:00",
                regionalScheduleNote = "Simultaneous India & Global Subtitles",
                holidaySchedulePolicy = "Double-episode weekend cliffhanger drop",
                isTrending = true,
                productionStatus = "IN_PRODUCTION",
                createdAt = now,
                updatedAt = now
            ),
            Phase40OttSeriesEntity(
                seriesId = "ott_ser_surya_bhawan",
                linkedProductionId = null,
                title = "Surya Bhawan: Daily Chronicles",
                premise = "An autonomous daily family serial blending emotional arcs, recaps, and festival specials.",
                seriesFormat = OttContentFormat.DAILY_SERIAL.code,
                styleCategory = "BOLLYWOOD",
                genre = "Family Drama",
                primaryLanguageCode = "hi",
                defaultEpisodeMinutes = 22,
                plannedEpisodesCount = 50,
                ageRating = "U",
                releaseTimezone = "Asia/Kolkata",
                dailyReleaseTimeLocal = "20:00",
                regionalScheduleNote = "Mon-Sat 20:00 Asia/Kolkata + Odia/Bengali/Tamil dubs",
                holidaySchedulePolicy = "Festival Special episodes with Owner approval",
                isTrending = true,
                productionStatus = "IN_PRODUCTION",
                createdAt = now,
                updatedAt = now
            ),
            Phase40OttSeriesEntity(
                seriesId = "ott_ser_neo_bharat",
                linkedProductionId = null,
                title = "Neo-Bharat 2099",
                premise = "Flagship PaAbXstreem Original sci-fi web series following autonomous city guardians.",
                seriesFormat = OttContentFormat.WEB_SERIES.code,
                styleCategory = "HOLLYWOOD",
                genre = "Cyberpunk Sci-Fi",
                primaryLanguageCode = "en",
                defaultEpisodeMinutes = 44,
                plannedEpisodesCount = 8,
                ageRating = "UA_16",
                releaseTimezone = "Asia/Kolkata",
                dailyReleaseTimeLocal = "19:30",
                regionalScheduleNote = "Weekly Friday Global Drop",
                holidaySchedulePolicy = "Standard global schedule",
                isTrending = true,
                productionStatus = "PLANNED",
                createdAt = now,
                updatedAt = now
            )
        )
        val seasons = listOf(
            Phase40OttSeasonEntity("sea_midnight_1", "ott_ser_midnight_10", 1, "Season 1: Platform Zero", "12 fast-paced 10-minute episodes.", 12, "IN_PRODUCTION", now),
            Phase40OttSeasonEntity("sea_surya_1", "ott_ser_surya_bhawan", 1, "Season 1: The Inheritance", "50 daily episodes scheduled at 20:00 IST.", 50, "IN_PRODUCTION", now)
        )
        val episodes = listOf(
            Phase40OttEpisodeEntity(
                episodeId = "ep_midnight_s1e1",
                seriesId = "ott_ser_midnight_10",
                seasonId = "sea_midnight_1",
                episodeNumber = 1,
                title = "Ep 1: The Locked Compartment",
                synopsis = "Inspector Aarav boards the 23:50 express seconds before the doors seal.",
                cliffhangerHook = "A voice message arrives from a passenger listed as missing for 5 years.",
                recapSummary = "Series premiere — no prior recap.",
                nextEpisodePreview = "Next in Ep 2: The Conductor's Secret Ledger.",
                durationMinutes = 10,
                characterConsistencyAnchor = "DNA_AARAV_LOCKED_V1",
                scheduledReleaseEpochMs = now + 2L * 86_400_000L,
                releaseTimezone = "Asia/Kolkata",
                productionStatus = "RENDERING_PENDING_GPU",
                videoFileVerified = false,
                audioSyncedVerified = false,
                subtitlesVerified = false,
                qcPassed = false,
                rightsVerified = false,
                delayReason = null,
                updatedAt = now
            ),
            Phase40OttEpisodeEntity(
                episodeId = "ep_surya_s1e1",
                seriesId = "ott_ser_surya_bhawan",
                seasonId = "sea_surya_1",
                episodeNumber = 1,
                title = "Ep 1: Lamps of Dawn",
                synopsis = "The Surya family prepares for the ancestral home's 100th anniversary.",
                cliffhangerHook = "An unexpected legal notice challenges the family trust.",
                recapSummary = "Daily serial premiere.",
                nextEpisodePreview = "Next in Ep 2: Meera discovers the hidden deed.",
                durationMinutes = 22,
                characterConsistencyAnchor = "DNA_MEERA_SURYA_V1",
                scheduledReleaseEpochMs = now + 86_400_000L,
                releaseTimezone = "Asia/Kolkata",
                productionStatus = "RENDERING_PENDING_GPU",
                videoFileVerified = false,
                audioSyncedVerified = false,
                subtitlesVerified = false,
                qcPassed = false,
                rightsVerified = false,
                delayReason = null,
                updatedAt = now
            )
        )
        return Triple(series, seasons, episodes)
    }

    fun seedStarterRightsAndModeration(now: Long): Pair<List<Phase40OttContentRightsEntity>, List<Phase40OttModerationRecordEntity>> {
        val rights = listOf(
            Phase40OttContentRightsEntity(
                rightsId = "rgt_ott_mov_konark_horizon",
                contentId = "ott_mov_konark_horizon",
                contentTitle = "Konark Horizon: Rise of the Sun Forge",
                rightsHolderName = "Bikash AI Studio (Bikash Kumar Naik)",
                originalContentDeclared = true,
                copyrightVerified = false,
                musicAndVoiceLicensesVerified = false,
                allowedRegionsCsv = "GLOBAL",
                restrictedRegionsCsv = "",
                ageRating = "UA_13",
                ownerSignedOff = false,
                status = "PENDING_VERIFICATION",
                updatedAt = now
            ),
            Phase40OttContentRightsEntity(
                rightsId = "rgt_ott_ser_midnight_10",
                contentId = "ott_ser_midnight_10",
                contentTitle = "Midnight Express 10",
                rightsHolderName = "Bikash AI Studio (Bikash Kumar Naik)",
                originalContentDeclared = true,
                copyrightVerified = false,
                musicAndVoiceLicensesVerified = false,
                allowedRegionsCsv = "IN,US,GB,AE,SG",
                restrictedRegionsCsv = "",
                ageRating = "UA_13",
                ownerSignedOff = false,
                status = "PENDING_VERIFICATION",
                updatedAt = now
            )
        )
        val moderation = listOf(
            Phase40OttModerationRecordEntity(
                moderationId = "mod_ott_mov_konark_horizon",
                contentId = "ott_mov_konark_horizon",
                contentTitle = "Konark Horizon: Rise of the Sun Forge",
                ageRatingAssigned = "UA_13",
                violenceAndLanguageCheck = "PENDING",
                copyrightSafetyCheck = "PENDING",
                regionalComplianceCheck = "PENDING",
                decisionStatus = "PENDING_REVIEW",
                reviewerActor = "PAABXSTREEM_COMPLIANCE_AGENT",
                notes = "Awaiting Owner copyright & voice/music clearance before premiere.",
                updatedAt = now
            ),
            Phase40OttModerationRecordEntity(
                moderationId = "mod_ott_ser_midnight_10",
                contentId = "ott_ser_midnight_10",
                contentTitle = "Midnight Express 10",
                ageRatingAssigned = "UA_13",
                violenceAndLanguageCheck = "PENDING",
                copyrightSafetyCheck = "PENDING",
                regionalComplianceCheck = "PENDING",
                decisionStatus = "PENDING_REVIEW",
                reviewerActor = "PAABXSTREEM_COMPLIANCE_AGENT",
                notes = "Pending rights clearance & episode QC before release.",
                updatedAt = now
            )
        )
        return Pair(rights, moderation)
    }

    fun seedStarterCalendar(now: Long): List<Phase40OttReleaseCalendarEntity> = listOf(
        Phase40OttReleaseCalendarEntity(
            calendarId = "cal_film_ott_mov_konark_horizon",
            calendarType = "FILM_PREMIERE_CALENDAR",
            contentId = "ott_mov_konark_horizon",
            contentTitle = "Konark Horizon: Rise of the Sun Forge",
            milestoneLabel = FilmPremiereStage.CHARACTER_GLIMPSE.label,
            scheduledEpochMs = now + 21L * 86_400_000L,
            timezoneId = "Asia/Kolkata",
            localReleaseTime = "20:00",
            regionScope = "GLOBAL",
            holidayAdjusted = false,
            status = "SCHEDULED",
            releaseMode = OttReleaseMode.SUPERVISED_AI.code,
            ownerApproved = false,
            rescheduleNote = null,
            updatedAt = now
        ),
        Phase40OttReleaseCalendarEntity(
            calendarId = "cal_ep_surya_s1e1",
            calendarType = "DAILY_SERIAL_CALENDAR",
            contentId = "ep_surya_s1e1",
            contentTitle = "Surya Bhawan — Ep 1: Lamps of Dawn",
            milestoneLabel = "Daily Episode Broadcast (Mon-Sat)",
            scheduledEpochMs = now + 86_400_000L,
            timezoneId = "Asia/Kolkata",
            localReleaseTime = "20:00",
            regionScope = "IN,GLOBAL",
            holidayAdjusted = false,
            status = "SCHEDULED",
            releaseMode = OttReleaseMode.SUPERVISED_AI.code,
            ownerApproved = false,
            rescheduleNote = null,
            updatedAt = now
        ),
        Phase40OttReleaseCalendarEntity(
            calendarId = "cal_ep_midnight_s1e1",
            calendarType = "MICRO_DRAMA_CALENDAR",
            contentId = "ep_midnight_s1e1",
            contentTitle = "Midnight Express 10 — Ep 1 (10m)",
            milestoneLabel = "Micro Drama Premiere Drop",
            scheduledEpochMs = now + 2L * 86_400_000L,
            timezoneId = "Asia/Kolkata",
            localReleaseTime = "21:00",
            regionScope = "GLOBAL",
            holidayAdjusted = false,
            status = "SCHEDULED",
            releaseMode = OttReleaseMode.SUPERVISED_AI.code,
            ownerApproved = false,
            rescheduleNote = null,
            updatedAt = now
        )
    )

    fun seedStarterAnalytics(now: Long): List<Phase40OttAnalyticsEntity> = listOf(
        Phase40OttAnalyticsEntity("anl_verified_revenue", "REVENUE", "verified_ott_revenue_inr", "Verified Actual OTT Revenue (INR)", 0.0, "VERIFIED_ACTUAL", "GLOBAL", now),
        Phase40OttAnalyticsEntity("anl_live_cdn_streams", "STREAMING_HEALTH", "live_cdn_streams", "Live Global CDN Streams", 0.0, "NOT_CONNECTED_EXTERNAL", "GLOBAL", now),
        Phase40OttAnalyticsEntity("anl_paying_subscribers", "AUDIENCE", "verified_paying_subscribers", "Verified Paying Subscribers", 0.0, "VERIFIED_ACTUAL", "GLOBAL", now)
    )
}
