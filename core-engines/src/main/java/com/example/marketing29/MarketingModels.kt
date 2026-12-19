package com.example.marketing29

import com.example.data.local.MarketingPlatformAccountEntity
import com.example.data.local.MonetizationPlanEntity

enum class MarketingPlatformId(
    val id: String,
    val displayName: String,
    val category: String,
    val officialApiDocsUrl: String,
    val defaultDailyLimit: Int,
    val policySummary: String
) {
    YOUTUBE(
        id = "youtube",
        displayName = "YouTube",
        category = "SOCIAL_VIDEO",
        officialApiDocsUrl = "https://developers.google.com/youtube/v3",
        defaultDailyLimit = 4,
        policySummary = "YouTube Data API v3 OAuth 2.0 required; quota-limited uploads; zero spam or synthetic engagement."
    ),
    FACEBOOK(
        id = "facebook",
        displayName = "Facebook",
        category = "SOCIAL_FEED",
        officialApiDocsUrl = "https://developers.facebook.com/docs/graph-api",
        defaultDailyLimit = 6,
        policySummary = "Meta Graph API Page OAuth required; complies with Meta Community Standards and rate limits."
    ),
    INSTAGRAM(
        id = "instagram",
        displayName = "Instagram",
        category = "SOCIAL_VIDEO",
        officialApiDocsUrl = "https://developers.facebook.com/docs/instagram-platform",
        defaultDailyLimit = 5,
        policySummary = "Instagram Graph API Business/Creator OAuth required; respects Reels & media publishing caps."
    ),
    TIKTOK(
        id = "tiktok",
        displayName = "TikTok",
        category = "SOCIAL_VIDEO",
        officialApiDocsUrl = "https://developers.tiktok.com/doc/content-posting-api-get-started",
        defaultDailyLimit = 5,
        policySummary = "TikTok Content Posting API OAuth required; audited app approval required for public publishing."
    ),
    X(
        id = "x_twitter",
        displayName = "X",
        category = "SOCIAL_FEED",
        officialApiDocsUrl = "https://developer.x.com/en/docs/x-api",
        defaultDailyLimit = 8,
        policySummary = "X API v2 OAuth 2.0 PKCE required; adheres strictly to automation and anti-spam rules."
    ),
    LINKEDIN(
        id = "linkedin",
        displayName = "LinkedIn",
        category = "SOCIAL_FEED",
        officialApiDocsUrl = "https://learn.microsoft.com/en-us/linkedin/marketing/",
        defaultDailyLimit = 4,
        policySummary = "LinkedIn Marketing API OAuth required; B2B organization posting permissions verified server-side."
    ),
    GOOGLE_ADS(
        id = "google_ads",
        displayName = "Google Ads",
        category = "PAID_ADS",
        officialApiDocsUrl = "https://developers.google.com/google-ads/api/docs/start",
        defaultDailyLimit = 3,
        policySummary = "Google Ads API developer token + OAuth required; explicit owner spend approval mandatory."
    ),
    META_ADS(
        id = "meta_ads",
        displayName = "Meta Ads",
        category = "PAID_ADS",
        officialApiDocsUrl = "https://developers.facebook.com/docs/marketing-apis",
        defaultDailyLimit = 3,
        policySummary = "Meta Marketing API Ad Account OAuth required; explicit owner spend approval mandatory."
    );

    companion object {
        fun fromId(id: String): MarketingPlatformId =
            entries.firstOrNull { it.id == id } ?: YOUTUBE
    }
}

enum class PlatformAuthStatus(val displayLabel: String) {
    NOT_CONNECTED("Not Connected (OAuth Required)"),
    OAUTH_PENDING("OAuth Authorization Pending"),
    AUTHORIZED_CONNECTED("Authorized Connected"),
    REVOKED("Access Revoked");

    companion object {
        fun fromStored(raw: String): PlatformAuthStatus =
            entries.firstOrNull { it.name == raw } ?: NOT_CONNECTED
    }
}

enum class AdCreativeFormat(val displayName: String) {
    CINEMATIC_PROMO_VIDEO("Cinematic Promo Video"),
    PRODUCT_DEMO("Product Demonstration Video"),
    SHORT_REEL("Short-Form Promotional Reel"),
    ADVERTISING_POSTER("Professional Advertising Poster"),
    BRAND_CAMPAIGN("Global Brand Campaign"),
    LAUNCH_CAMPAIGN("Product Launch Campaign");

    companion object {
        fun fromStored(raw: String): AdCreativeFormat =
            entries.firstOrNull { it.name == raw } ?: CINEMATIC_PROMO_VIDEO
    }
}

enum class CampaignStatus(val displayLabel: String) {
    DRAFT("Draft"),
    PENDING_OWNER_APPROVAL("Pending Owner Approval"),
    SCHEDULED("Scheduled (Local)"),
    PUBLISHED_CONFIRMED("Published (Platform Confirmed)"),
    PAUSED("Paused"),
    STOPPED("Stopped"),
    API_NOT_CONFIGURED("API Not Configured");

    companion object {
        fun fromStored(raw: String): CampaignStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class CustomerSegment(val displayName: String) {
    INDIE_FILMMAKER("Independent Filmmakers"),
    CREATOR_PRO("YouTube & Reel Creators"),
    STUDIO_AGENCY("Production Studios & Agencies"),
    ENTERPRISE_MEDIA("Global Enterprise Media")
}

enum class LeadStage(val displayLabel: String) {
    NEW("New Inquiry"),
    CONTACTED("Permitted Follow-Up Sent"),
    QUALIFIED("Qualified Lead"),
    DEMO_SCHEDULED("Product Demo Scheduled"),
    CONVERTED("Paying Customer"),
    OPTED_OUT("Opted Out (Blocked)")
}

enum class DataProvenance(val displayLabel: String) {
    VERIFIED_ACTUAL("VERIFIED ACTUAL"),
    ESTIMATE("ESTIMATE"),
    FORECAST("FORECAST"),
    NOT_PUBLISHED("NOT PUBLISHED")
}

data class InternationalMarketConfig(
    val countryCode: String,
    val countryName: String,
    val currency: String,
    val primaryLanguages: List<String>,
    val priceMultiplier: Double
)

object Phase29Catalog {
    val internationalMarkets = listOf(
        InternationalMarketConfig("IN", "India", "INR", listOf("Hindi", "English", "Odia"), 0.55),
        InternationalMarketConfig("US", "United States", "USD", listOf("English", "Spanish"), 1.0),
        InternationalMarketConfig("GB", "United Kingdom", "GBP", listOf("English"), 1.0),
        InternationalMarketConfig("DE", "European Union", "EUR", listOf("English", "German", "French"), 0.95),
        InternationalMarketConfig("AE", "UAE & MENA", "AED", listOf("English", "Arabic"), 1.0),
        InternationalMarketConfig("JP", "Japan", "JPY", listOf("Japanese", "English"), 1.0)
    )

    fun seedPlatformAccounts(nowMs: Long): List<MarketingPlatformAccountEntity> =
        MarketingPlatformId.entries.map { platform ->
            MarketingPlatformAccountEntity(
                platformId = platform.id,
                displayName = platform.displayName,
                platformCategory = platform.category,
                authorizationStatus = PlatformAuthStatus.NOT_CONNECTED.name,
                accountHandle = "Not authorized",
                officialApiDocsUrl = platform.officialApiDocsUrl,
                dailyPublishLimit = platform.defaultDailyLimit,
                publishedTodayCount = 0,
                policySummary = platform.policySummary,
                lastVerifiedAtMs = null,
                updatedAt = nowMs
            )
        }

    fun seedMonetizationPlans(nowMs: Long): List<MonetizationPlanEntity> = listOf(
        MonetizationPlanEntity(
            planId = "plan_model_a_subscriptions",
            modelCode = "A",
            modelName = "Monthly & Yearly Studio Subscriptions",
            billingCycle = "MONTHLY",
            priceUsd = 29.0,
            priceInr = 1499.0,
            priceEur = 27.0,
            maxApprovedDiscountPercent = 15.0,
            description = "Recurring creator & studio membership with cloud project sync and 20-engine workspace access.",
            isActive = true,
            updatedAt = nowMs
        ),
        MonetizationPlanEntity(
            planId = "plan_model_b_premium_movie",
            modelCode = "B",
            modelName = "Premium AI Movie Generation Plans",
            billingCycle = "MONTHLY",
            priceUsd = 99.0,
            priceInr = 4999.0,
            priceEur = 92.0,
            maxApprovedDiscountPercent = 10.0,
            description = "High-priority One-Click Movie Orchestrator allocation with multi-language voice, music, and VFX tools.",
            isActive = true,
            updatedAt = nowMs
        ),
        MonetizationPlanEntity(
            planId = "plan_model_c_pay_per_video",
            modelCode = "C",
            modelName = "Pay-Per-Video Generation",
            billingCycle = "PAY_PER_USE",
            priceUsd = 9.0,
            priceInr = 499.0,
            priceEur = 8.5,
            maxApprovedDiscountPercent = 10.0,
            description = "On-demand metered generation per rendered video clip or cinematic trailer without recurring lock-in.",
            isActive = true,
            updatedAt = nowMs
        ),
        MonetizationPlanEntity(
            planId = "plan_model_d_pro_filmmaking",
            modelCode = "D",
            modelName = "Professional Filmmaking Packages",
            billingCycle = "YEARLY",
            priceUsd = 599.0,
            priceInr = 29999.0,
            priceEur = 549.0,
            maxApprovedDiscountPercent = 12.0,
            description = "Full feature-film production toolkit including Character DNA lock, 4K export presets, and post-production studio.",
            isActive = true,
            updatedAt = nowMs
        ),
        MonetizationPlanEntity(
            planId = "plan_model_e_enterprise",
            modelCode = "E",
            modelName = "Enterprise Studio Licensing",
            billingCycle = "CONTRACT",
            priceUsd = 2499.0,
            priceInr = 149999.0,
            priceEur = 2299.0,
            maxApprovedDiscountPercent = 10.0,
            description = "Multi-seat enterprise licensing with dedicated security policies, SLA, and custom deployment controls.",
            isActive = true,
            updatedAt = nowMs
        ),
        MonetizationPlanEntity(
            planId = "plan_model_f_api_usage",
            modelCode = "F",
            modelName = "Authorized API Access & Usage-Based Pricing",
            billingCycle = "PAY_PER_USE",
            priceUsd = 49.0,
            priceInr = 2499.0,
            priceEur = 45.0,
            maxApprovedDiscountPercent = 10.0,
            description = "Metered B2B developer API access to ADYA SUPREME CINEMA ENGINE orchestration endpoints.",
            isActive = true,
            updatedAt = nowMs
        ),
        MonetizationPlanEntity(
            planId = "plan_model_g_affiliate",
            modelCode = "G",
            modelName = "Affiliate Creator Partnerships",
            billingCycle = "COMMISSION",
            priceUsd = 0.0,
            priceInr = 0.0,
            priceEur = 0.0,
            maxApprovedDiscountPercent = 10.0,
            description = "Verified referral attribution program with transparent commission settlement upon verified paid subscriptions.",
            isActive = true,
            updatedAt = nowMs
        ),
        MonetizationPlanEntity(
            planId = "plan_model_h_b2b_tech",
            modelCode = "H",
            modelName = "B2B Technology Partnerships",
            billingCycle = "CONTRACT",
            priceUsd = 0.0,
            priceInr = 0.0,
            priceEur = 0.0,
            maxApprovedDiscountPercent = 0.0,
            description = "Strategic AI provider revenue-sharing and co-marketing partnerships coordinated with Phase 26–27 Partnership Center.",
            isActive = true,
            updatedAt = nowMs
        ),
        MonetizationPlanEntity(
            planId = "plan_model_i_commercial_prod",
            modelCode = "I",
            modelName = "Commercial AI Production Services",
            billingCycle = "CONTRACT",
            priceUsd = 1499.0,
            priceInr = 79999.0,
            priceEur = 1399.0,
            maxApprovedDiscountPercent = 10.0,
            description = "Bespoke brand commercials, film trailers, and multilingual global ad production delivered by BIKASH AI STUDIO.",
            isActive = true,
            updatedAt = nowMs
        )
    )
}

data class VerifiedRevenueDashboardMetrics(
    val verifiedTotalRevenueUsd: Double = 0.0,
    val verifiedMrrUsd: Double = 0.0,
    val verifiedNewCustomers: Int = 0,
    val verifiedSubscriptionConversions: Int = 0,
    val verifiedRefundsUsd: Double = 0.0,
    val verifiedOperatingCostsUsd: Double = 0.0,
    val verifiedApiCostsUsd: Double = 0.0,
    val verifiedAdExpensesUsd: Double = 0.0,
    val verifiedNetRevenueUsd: Double = 0.0,
    val verifiedRevenueByPlatform: Map<String, Double> = emptyMap(),
    val verifiedCustomerAcquisitionCostUsd: Double? = null,
    val verifiedRoas: Double? = null,
    val verifiedConversionRatePercent: Double = 0.0,
    val verifiedAverageLtvUsd: Double? = null,
    val monthlyBudgetLimitUsd: Double = 500.0,
    val budgetUsedPercent: Double = 0.0,
    val isBudgetAlertTriggered: Boolean = false,
    val isBudgetExhausted: Boolean = false,
    val bestPerformingCampaignTitle: String? = null,
    val dataProvenanceLabel: String = DataProvenance.VERIFIED_ACTUAL.displayLabel
)

data class CampaignOptimizationRecommendation(
    val title: String,
    val rationale: String,
    val basedOnVerifiedData: Boolean,
    val requiresOwnerApproval: Boolean
)
