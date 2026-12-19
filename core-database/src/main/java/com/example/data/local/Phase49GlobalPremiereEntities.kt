package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Phase 49 (Sections 1 & 8): Global Movie Premiere Plan & 11-Stage Automatic OTT Release Pipeline.
 * STRICT HONESTY RULE: liveVerified MUST NEVER be true unless actual video files,
 * streaming manifests (HLS/DASH), storage, rights, and playback have all been verified.
 */
@Entity(
    tableName = "phase49_movie_premiere_plans",
    indices = [Index(value = ["contentId"], unique = true)]
)
data class Phase49MoviePremierePlanEntity(
    @PrimaryKey val premiereId: String,
    val contentId: String,
    val movieTitle: String,
    val contentType: String, // FEATURE_FILM, DAILY_SERIAL, MICRO_DRAMA
    val genre: String,
    val primaryLanguageCode: String,
    val qualityScorePercent: Int,
    val productionCompleted: Boolean,
    val rightsVerified: Boolean,
    val masterExportVerified: Boolean,
    val transcodingHlsDashVerified: Boolean,
    val subtitlesAndDubbingVerified: Boolean,
    val storageAndCdnConfigured: Boolean,
    val playbackVerified: Boolean,
    val liveVerified: Boolean,
    val currentPipelineStageIndex: Int, // 1..11
    val currentPipelineStageLabel: String,
    val targetTerritoriesCsv: String,
    val recommendedReleaseDateIst: String,
    val promoKitGeneratedCount: Int, // 0..10 (Poster, Teaser, Trailer, Char Intro, BTS, Clips, Social, Countdown, Announcement, Engagement)
    val promoKitSummary: String,
    val ownerRightsApproved: Boolean,
    val honestStatus: String, // IMPLEMENTED, TESTED, SIMULATED, CONFIGURATION_REQUIRED, OWNER_APPROVAL_REQUIRED, LIVE_AND_VERIFIED, FAILED
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 49 (Section 2 & 9): Worldwide OTT Territory Release Manager & Regional Monetization Plan.
 * STRICT RIGHTS RULE: Never distribute in territories where rightsVerified == false.
 */
@Entity(
    tableName = "phase49_territory_releases",
    indices = [Index(value = ["territoryCode"], unique = true)]
)
data class Phase49TerritoryReleaseEntity(
    @PrimaryKey val territoryId: String,
    val territoryCode: String, // IN, US, UK, CA, AU, EU, ME, SEA, AF, GL
    val territoryName: String,
    val timezoneId: String,
    val primaryLanguagesCsv: String,
    val subtitleLanguagesCsv: String,
    val dubbingLanguagesCsv: String,
    val regionalAgeRating: String, // U/A 13+, PG-13, 12A, M, 16+, etc.
    val licensingStatus: String, // ORIGINAL_RIGHTS_DRAFT, RIGHTS_VERIFIED_OWNER, EXTERNAL_LICENSE_REQUIRED, RESTRICTED
    val rightsVerified: Boolean,
    val distributionAllowed: Boolean,
    val scheduledReleaseWindowLocal: String,
    val currencyCode: String,
    val suggestedSvodMonthlyPrice: Double,
    val suggestedPpvRentalPrice: Double,
    val honestStatus: String,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 49 (Sections 3 & 13): Big-Screen Smart TV Experience & Scalable Technical Infrastructure Matrix.
 */
@Entity(tableName = "phase49_bigscreen_infra")
data class Phase49BigScreenInfraEntity(
    @PrimaryKey val componentId: String,
    val category: String, // BIG_SCREEN_APP, STREAMING_INFRA, SECURITY_DRM
    val platformOrLayerName: String, // Android TV, Google TV, Smart TV (Tizen/webOS), Fire TV, Streaming Devices, Web Big-Screen, Video Storage, Transcoding, HLS/DASH, CDN, DRM, Analytics, Traffic Mgmt, Backup/DR
    val supports4kPresentation: Boolean,
    val supportsRemoteDpadNav: Boolean,
    val supportsMultilingualAudioSubtitles: Boolean,
    val honestStatus: String, // IMPLEMENTED, TESTED, SIMULATED, CONFIGURATION_REQUIRED, OWNER_APPROVAL_REQUIRED, LIVE_AND_VERIFIED, FAILED
    val externalDependencyNote: String,
    val budgetGuardNote: String,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 49 (Section 4): Global Premiere Event Manager (World, India, Regional, Digital, Special, Trailer Launch, Countdown, Notifications).
 */
@Entity(tableName = "phase49_premiere_events")
data class Phase49PremiereEventEntity(
    @PrimaryKey val eventId: String,
    val premiereId: String,
    val eventType: String, // WORLD_PREMIERE, INDIA_PREMIERE, REGIONAL_PREMIERE, DIGITAL_PREMIERE, SPECIAL_AUDIENCE, TRAILER_LAUNCH, COUNTDOWN_EVENT, PREMIERE_NOTIFICATION
    val eventTitle: String,
    val territoryScope: String,
    val timezoneId: String,
    val scheduledDateTimeLabel: String,
    val liveStreamingInfraConfigured: Boolean,
    val honestStatus: String,
    val notes: String,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 49 (Sections 5, 6 & 10): Autonomous Global Marketing CEO & AI Promotion Scheduler.
 * Paid ads strictly require ownerBudgetApproved == true. External publishing requires connected authorized API.
 */
@Entity(tableName = "phase49_marketing_campaigns")
data class Phase49MarketingCampaignEntity(
    @PrimaryKey val campaignId: String,
    val premiereId: String,
    val channelCode: String, // YOUTUBE, INSTAGRAM, FACEBOOK, TIKTOK, GOOGLE_ADS, SEO, OFFICIAL_WEBSITE, EMAIL, CREATOR_COLLAB, INTERNATIONAL_DEV
    val channelDisplayName: String,
    val assetTypesCsv: String, // Poster, Teaser, Trailer, Character Intro, BTS, Short Clips, Posts, Countdown, Announcement, Engagement
    val timezoneId: String, // Default Asia/Kolkata + regional zones
    val scheduledWindowLabel: String,
    val isPaidAdvertising: Boolean,
    val proposedBudgetInr: Double,
    val ownerBudgetApproved: Boolean,
    val apiAccountConnected: Boolean,
    val talentMusicPermissionsVerified: Boolean,
    val honestStatus: String,
    val contentPlanSummary: String,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 49 (Section 7): Global Audience Intelligence — strictly real available data, ZERO fabricated metrics.
 */
@Entity(tableName = "phase49_audience_intel")
data class Phase49AudienceIntelEntity(
    @PrimaryKey val intelId: String,
    val territoryCode: String,
    val topLanguagesNote: String,
    val topGenresNote: String,
    val dataProvenance: String, // REAL_LOCAL_CATALOG_ONLY, NO_LIVE_TELEMETRY_YET
    val verifiedTrailerViews: Long,
    val verifiedRetentionPercent: Double?,
    val verifiedSubscriptionConversionPercent: Double?,
    val strategicRecommendation: String,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 49 (Section 11): Global Distribution Partnership Agent.
 * NEVER signs contracts or grants distribution rights without Owner Approval.
 */
@Entity(tableName = "phase49_distribution_partners")
data class Phase49DistributionPartnerEntity(
    @PrimaryKey val partnerId: String,
    val partnerCategory: String, // OTT_DISTRIBUTION, SMART_TV_ECOSYSTEM, FILM_DISTRIBUTOR, AD_NETWORK, CONTENT_LICENSING, INTERNATIONAL_ENTERTAINMENT
    val partnerName: String,
    val contactEmailUsed: String, // partnership.bikashaistudio@gmail.com
    val proposalPrepared: Boolean,
    val proposalSummary: String,
    val responseStatus: String, // RESEARCHED, PROPOSAL_PREPARED, AWAITING_OWNER_APPROVAL, OUTREACH_PENDING_MANUAL_SEND, CONTRACT_LOCKED_OWNER
    val contractSignedByOwner: Boolean,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 49 (Sections 1, 5, 9, 11, 14): Explicit Owner Approval Gates for Rights, Commercial Commitments, Paid Ads & Contracts.
 */
@Entity(tableName = "phase49_premiere_approval_gates")
data class Phase49PremiereApprovalGateEntity(
    @PrimaryKey val gateId: String,
    val category: String, // FILM_RIGHTS_RELEASE, COMMERCIAL_AGREEMENT, PAID_AD_BUDGET, DISTRIBUTION_CONTRACT, EXTERNAL_API_PUBLISH, BIG_SCREEN_INFRA_SPEND
    val title: String,
    val hindiExplanation: String,
    val estimatedCostInr: Double,
    val requestedBy: String,
    val status: String, // OWNER_APPROVAL_REQUIRED, APPROVED_BY_OWNER, REJECTED_BY_OWNER
    val ownerDecisionNote: String?,
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null
)

/**
 * Phase 49 (Sections 12 & 14): Singleton Global Premiere, Big-Screen Experience & Emergency Release Suspension Control.
 */
@Entity(tableName = "phase49_premiere_control")
data class Phase49PremiereControlEntity(
    @PrimaryKey val configId: String = "global_premiere_49_primary",
    val companyName: String = "BIKASH AI STUDIO",
    val ottPlatformName: String = "PaAbXstreem",
    val ownerName: String = "Bikash Kumar Naik",
    val officialContactEmail: String = "partnership.bikashaistudio@gmail.com",
    val defaultTimezone: String = "Asia/Kolkata",
    val activeViewerProfileName: String = "Bikash (Owner Cinema)",
    val selectedAudioLanguage: String = "Hindi (Original)",
    val selectedSubtitleLanguage: String = "English",
    val watchlistCount: Int = 0,
    val emergencyReleaseSuspensionActive: Boolean = false,
    val verifiedActualPremiereRevenueInr: Double = 0.0,
    val projectedPremiereRevenueInr: Double = 0.0,
    val totalOneClickPremiereRuns: Int = 0,
    val lastOneClick12StepReport: String = "",
    val lastDailyMarketingReport: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 49 (Section 14): Immutable Global Premiere & Rights Compliance Audit Log.
 */
@Entity(tableName = "phase49_premiere_audit_logs")
data class Phase49PremiereAuditLogEntity(
    @PrimaryKey val auditId: String,
    val actor: String,
    val category: String, // PREMIERE_PLAN, RIGHTS_GUARD, PIPELINE, MARKETING, BIG_SCREEN, PARTNER, OWNER_APPROVAL, EMERGENCY_SUSPENSION
    val summary: String,
    val severity: String, // INFO, WARNING, CRITICAL
    val createdAt: Long = System.currentTimeMillis()
)
