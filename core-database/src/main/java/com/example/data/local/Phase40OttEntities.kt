package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * PHASE 40: PAABXSTREEM – GLOBAL AUTONOMOUS AI OTT STREAMING & ENTERTAINMENT NETWORK
 * 15 Room Entities persisted in CinemaAppDatabase (v25) covering all 14 OTT data domains
 * plus Governance & Immutable Audit Logs.
 */

@Entity(tableName = "phase40_ott_movies")
data class Phase40OttMovieEntity(
    @PrimaryKey val movieId: String,
    val linkedProductionId: String?,
    val title: String,
    val logline: String,
    val formatType: String, // FEATURE_FILM, SHORT_FILM, DOCUMENTARY, ANIMATED_ENTERTAINMENT, TRAILER_TEASER, BEHIND_THE_SCENES
    val styleCategory: String, // HOLLYWOOD, BOLLYWOOD, REGIONAL, ORIGINAL
    val genre: String,
    val primaryLanguageCode: String,
    val durationMinutes: Int,
    val ageRating: String, // U, UA_7, UA_13, UA_16, A
    val premiereStageIndex: Int, // 1..10 Film Premiere Engine stage
    val premiereStageLabel: String,
    val productionStatus: String, // PLANNED, IN_PRODUCTION, QC_PENDING, QC_PASSED, QC_FAILED, PUBLISHED_LOCAL_CATALOG
    val isFeaturedBanner: Boolean,
    val isTrending: Boolean,
    val isLatestRelease: Boolean,
    val isUpcomingPremiere: Boolean,
    val monetizationModel: String, // AVOD_FREE, SVOD_PREMIUM, MONTHLY_MEMBERSHIP, ANNUAL_MEMBERSHIP, PPV, DIGITAL_PREMIERE_ACCESS, SPONSORED, BRAND_PARTNERSHIP
    val releaseTimestampMs: Long,
    val videoAssetVerified: Boolean,
    val audioSyncedVerified: Boolean,
    val subtitlesVerified: Boolean,
    val metadataVerified: Boolean,
    val rightsVerified: Boolean,
    val liveStreamAvailable: Boolean, // Strictly false until real CDN/HLS backend is verified
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "phase40_ott_series")
data class Phase40OttSeriesEntity(
    @PrimaryKey val seriesId: String,
    val linkedProductionId: String?,
    val title: String,
    val premise: String,
    val seriesFormat: String, // MICRO_DRAMA, DAILY_SERIAL, WEB_SERIES, MINI_SERIES
    val styleCategory: String, // HOLLYWOOD, BOLLYWOOD, REGIONAL, ORIGINAL
    val genre: String,
    val primaryLanguageCode: String,
    val defaultEpisodeMinutes: Int, // Micro Drama default = 10
    val plannedEpisodesCount: Int,
    val ageRating: String,
    val releaseTimezone: String, // Default: "Asia/Kolkata"
    val dailyReleaseTimeLocal: String, // e.g., "20:00"
    val regionalScheduleNote: String,
    val holidaySchedulePolicy: String,
    val isTrending: Boolean,
    val productionStatus: String, // PLANNED, IN_PRODUCTION, QC_PENDING, PUBLISHED_LOCAL_CATALOG, PAUSED
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "phase40_ott_seasons")
data class Phase40OttSeasonEntity(
    @PrimaryKey val seasonId: String,
    val seriesId: String,
    val seasonNumber: Int,
    val arcTitle: String,
    val storyArcSummary: String,
    val episodeCountPlanned: Int,
    val status: String, // PLANNED, IN_PRODUCTION, COMPLETED_LOCAL
    val updatedAt: Long
)

@Entity(tableName = "phase40_ott_episodes")
data class Phase40OttEpisodeEntity(
    @PrimaryKey val episodeId: String,
    val seriesId: String,
    val seasonId: String,
    val episodeNumber: Int,
    val title: String,
    val synopsis: String,
    val cliffhangerHook: String,
    val recapSummary: String,
    val nextEpisodePreview: String,
    val durationMinutes: Int,
    val characterConsistencyAnchor: String,
    val scheduledReleaseEpochMs: Long,
    val releaseTimezone: String,
    val productionStatus: String, // SCRIPT_READY, RENDERING_PENDING_GPU, QC_PASSED, QC_FAILED, PUBLISHED_LOCAL_CATALOG, DELAYED
    val videoFileVerified: Boolean,
    val audioSyncedVerified: Boolean,
    val subtitlesVerified: Boolean,
    val qcPassed: Boolean,
    val rightsVerified: Boolean,
    val delayReason: String?,
    val updatedAt: Long
)

@Entity(tableName = "phase40_ott_languages")
data class Phase40OttLanguageVersionEntity(
    @PrimaryKey val langVersionId: String,
    val contentId: String,
    val contentType: String, // MOVIE, SERIES, EPISODE
    val languageCode: String, // hi, en, or, bn, ta, te, ml, kn, mr, es, fr, ar, ja, ko, or custom modular code
    val languageName: String,
    val nativeLabel: String,
    val translationStatus: String, // NOT_STARTED, DRAFTED, VERIFIED
    val dubbingStatus: String, // NOT_STARTED, AWAITING_VOICE_BACKEND, VERIFIED
    val lipSyncStatus: String, // NOT_STARTED, AWAITING_GPU_BACKEND, VERIFIED
    val subtitleStatus: String, // NOT_STARTED, DRAFTED, VERIFIED
    val audioAssetExists: Boolean,
    val subtitleAssetExists: Boolean,
    val qcPassed: Boolean,
    val completionStatus: String, // PENDING_ASSETS, SUBTITLES_ONLY_VERIFIED, COMPLETED_VERIFIED
    val localizedTitle: String,
    val regionalReleaseRegionsCsv: String,
    val updatedAt: Long
)

@Entity(tableName = "phase40_ott_release_calendar")
data class Phase40OttReleaseCalendarEntity(
    @PrimaryKey val calendarId: String,
    val calendarType: String, // FILM_PREMIERE_CALENDAR, DAILY_SERIAL_CALENDAR, MICRO_DRAMA_CALENDAR, WEB_SERIES_CALENDAR
    val contentId: String,
    val contentTitle: String,
    val milestoneLabel: String,
    val scheduledEpochMs: Long,
    val timezoneId: String, // Default: "Asia/Kolkata"
    val localReleaseTime: String,
    val regionScope: String,
    val holidayAdjusted: Boolean,
    val status: String, // SCHEDULED, DELAYED, EMERGENCY_RESCHEDULED, RELEASED_LOCAL, PAUSED
    val releaseMode: String, // MANUAL, SUPERVISED_AI, APPROVED_AUTONOMOUS
    val ownerApproved: Boolean,
    val rescheduleNote: String?,
    val updatedAt: Long
)

@Entity(tableName = "phase40_ott_subscriptions")
data class Phase40OttSubscriptionEntity(
    @PrimaryKey val planId: String,
    val planName: String,
    val monetizationModel: String, // AVOD_FREE, SVOD_PREMIUM, MONTHLY_MEMBERSHIP, ANNUAL_MEMBERSHIP, PPV, DIGITAL_PREMIERE_ACCESS, SPONSORED, BRAND_PARTNERSHIP
    val gatewayAdapter: String, // RAZORPAY, GOOGLE_PLAY_BILLING, STRIPE, AD_NETWORK_PENDING
    val currencyCode: String,
    val priceDisplayAmount: Double,
    val billingCycle: String, // FREE, MONTHLY, ANNUAL, ONE_TIME_PPV, SPONSORED
    val taxAndInvoiceSupport: String,
    val refundPolicySummary: String,
    val status: String, // DRAFT_CATALOG, OWNER_APPROVAL_REQUIRED, NOT_ACTIVATED_PENDING_MERCHANT
    val liveBillingEnabled: Boolean, // Strictly false until verified merchant + Owner approval
    val revenueGuaranteeNote: String,
    val updatedAt: Long
)

@Entity(tableName = "phase40_ott_watchlists")
data class Phase40OttWatchlistEntity(
    @PrimaryKey val watchlistId: String,
    val contentId: String,
    val contentType: String, // MOVIE, SERIES, EPISODE
    val contentTitle: String,
    val languageCode: String,
    val notifyNewEpisodes: Boolean,
    val addedAt: Long
)

@Entity(tableName = "phase40_ott_viewing_history")
data class Phase40OttViewingHistoryEntity(
    @PrimaryKey val historyId: String,
    val contentId: String,
    val episodeId: String?,
    val contentType: String, // MOVIE, EPISODE
    val contentTitle: String,
    val genre: String,
    val languageCode: String,
    val watchedSeconds: Int,
    val totalSeconds: Int,
    val completionPercent: Int,
    val selectedAudioLang: String,
    val selectedSubtitleLang: String,
    val selectedQualityLabel: String, // Auto, 1080p, 4K HDR Target
    val playbackMode: String, // MOBILE, TABLET, BIG_SCREEN_TV, PROJECTOR_CINEMA
    val lastWatchedAt: Long
)

@Entity(tableName = "phase40_ott_streaming_assets")
data class Phase40OttStreamingAssetEntity(
    @PrimaryKey val assetId: String,
    val contentId: String,
    val componentLayer: String, // SECURE_STORAGE, TRANSCODER, ABR_HLS_DASH, CDN_DELIVERY, PLAYBACK_AUTH, DRM_WIDEVINE, SUBTITLE_VTT, AUDIO_TRACKS, TELEMETRY, HEALTH_MONITOR, BACKUP_RECOVERY, BIG_SCREEN_CLIENT
    val adapterName: String,
    val protocolSpec: String,
    val readinessStatus: String, // ARCHITECTURE_READY_NOT_CONNECTED, LOCAL_MEDIA3_READY, REQUIRES_PAID_INFRA
    val externalConfigRequired: Boolean,
    val estimatedMonthlyCostUsd: String,
    val healthStatus: String, // LOCAL_OK, EXTERNAL_UNCONFIGURED, DEGRADED
    val honestyNote: String,
    val updatedAt: Long
)

@Entity(tableName = "phase40_ott_content_rights")
data class Phase40OttContentRightsEntity(
    @PrimaryKey val rightsId: String,
    val contentId: String,
    val contentTitle: String,
    val rightsHolderName: String,
    val originalContentDeclared: Boolean,
    val copyrightVerified: Boolean,
    val musicAndVoiceLicensesVerified: Boolean,
    val allowedRegionsCsv: String,
    val restrictedRegionsCsv: String,
    val ageRating: String,
    val ownerSignedOff: Boolean,
    val status: String, // PENDING_VERIFICATION, VERIFIED_ORIGINAL, BLOCKED_COPYRIGHT_RISK
    val updatedAt: Long
)

@Entity(tableName = "phase40_ott_moderation_records")
data class Phase40OttModerationRecordEntity(
    @PrimaryKey val moderationId: String,
    val contentId: String,
    val contentTitle: String,
    val ageRatingAssigned: String,
    val violenceAndLanguageCheck: String, // PASSED, FLAGGED, PENDING
    val copyrightSafetyCheck: String, // PASSED, FLAGGED, PENDING
    val regionalComplianceCheck: String, // PASSED, FLAGGED, PENDING
    val decisionStatus: String, // PENDING_REVIEW, APPROVED_FOR_OTT, REJECTED_POLICY_VIOLATION
    val reviewerActor: String,
    val notes: String,
    val updatedAt: Long
)

@Entity(tableName = "phase40_ott_analytics")
data class Phase40OttAnalyticsEntity(
    @PrimaryKey val metricId: String,
    val metricCategory: String, // AUDIENCE, COMPLETION, CAMPAIGN, REVENUE, STREAMING_HEALTH
    val metricKey: String,
    val metricLabel: String,
    val metricValue: Double,
    val dataProvenance: String, // LOCAL_APP_EVENT, NOT_CONNECTED_EXTERNAL, VERIFIED_ACTUAL
    val regionCode: String,
    val updatedAt: Long
)

@Entity(tableName = "phase40_ott_governance_state")
data class Phase40OttGovernanceStateEntity(
    @PrimaryKey val configId: String = "paabxstreem_primary_governance",
    val ottCeoName: String = "PaAbXstreem AI CEO (Supervised by BIKASH AI STUDIO AI CEO)",
    val ownerName: String = "Bikash Kumar Naik",
    val releaseMode: String = "SUPERVISED_AI", // MANUAL, SUPERVISED_AI, APPROVED_AUTONOMOUS
    val emergencyStopActive: Boolean = false,
    val publishingPaused: Boolean = false,
    val advertisingPaused: Boolean = false,
    val paymentsPaused: Boolean = true, // Safe default: payments paused until merchant & owner sign-off
    val monthlyAdSpendLimitUsd: Double = 250.0,
    val monthlyInfraSpendLimitUsd: Double = 0.0,
    val privacyAnalyticsConsentGranted: Boolean = false,
    val personalizedRecsEnabled: Boolean = true,
    val defaultTimezone: String = "Asia/Kolkata",
    val preferredLanguageCode: String = "hi",
    val selectedInterestsCsv: String = "Sci-Fi,Drama,Thriller,Micro Drama",
    val recentSearchQueriesCsv: String = "",
    val lastDailyBusinessReport: String = "PaAbXstreem OTT AI CEO initialized. Awaiting verified streaming storage, CDN, and payment merchant configuration.",
    val updatedAt: Long
)

@Entity(tableName = "phase40_ott_audit_logs")
data class Phase40OttAuditLogEntity(
    @PrimaryKey val auditId: String,
    val actor: String, // PAABXSTREEM_OTT_CEO, BIKASH_AI_CEO, OWNER_BIKASH_NAIK, RELEASE_MANAGER
    val actionCategory: String, // PRODUCTION, RELEASE, GOVERNANCE, RIGHTS, MONETIZATION, MARKETING, PRIVACY
    val summary: String,
    val targetContentId: String?,
    val severity: String, // INFO, WARNING, CRITICAL
    val createdAt: Long
)
