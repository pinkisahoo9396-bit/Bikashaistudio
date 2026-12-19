package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Phase 29: Supported marketing & advertising platform connection state.
 * Never stores OAuth client secrets, access tokens, or raw API keys locally.
 */
@Entity(tableName = "phase29_platform_accounts")
data class MarketingPlatformAccountEntity(
    @PrimaryKey val platformId: String,
    val displayName: String,
    val platformCategory: String, // SOCIAL_VIDEO, SOCIAL_FEED, PAID_ADS
    val authorizationStatus: String, // NOT_CONNECTED, OAUTH_PENDING, AUTHORIZED_CONNECTED, REVOKED
    val accountHandle: String,
    val officialApiDocsUrl: String,
    val dailyPublishLimit: Int,
    val publishedTodayCount: Int,
    val policySummary: String,
    val lastVerifiedAtMs: Long?,
    val updatedAt: Long
)

/**
 * Phase 29: Promotional ad campaign & AI creative schedule record.
 */
@Entity(tableName = "phase29_campaigns")
data class MarketingCampaignEntity(
    @PrimaryKey val campaignId: String,
    val title: String,
    val platformId: String,
    val adFormat: String, // CINEMATIC_PROMO_VIDEO, PRODUCT_DEMO, SHORT_REEL, ADVERTISING_POSTER, BRAND_CAMPAIGN, LAUNCH_CAMPAIGN
    val language: String, // Hindi, English, Odia, Spanish, Arabic, etc.
    val targetCountry: String,
    val targetCurrency: String,
    val targetAudienceSegment: String,
    val creativeHeadline: String,
    val creativeCopy: String,
    val callToActionUrl: String,
    val plannedBudgetUsd: Double,
    val verifiedSpendUsd: Double,
    val discountPercentOffered: Double,
    val status: String, // DRAFT, PENDING_OWNER_APPROVAL, SCHEDULED, PUBLISHED_CONFIRMED, PAUSED, STOPPED, API_NOT_CONFIGURED
    val requiresOwnerApproval: Boolean,
    val ownerApproved: Boolean,
    val scheduledAtMs: Long,
    val publishedExternalPostId: String?,
    val impressionsVerified: Long,
    val clicksVerified: Long,
    val conversionsVerified: Int,
    val verifiedRevenueAttributedUsd: Double,
    val dataProvenance: String, // VERIFIED_ACTUAL, ESTIMATE, NOT_PUBLISHED
    val createdAt: Long,
    val updatedAt: Long
)

/**
 * Phase 29: Consent-based CRM lead record for autonomous customer acquisition.
 */
@Entity(tableName = "phase29_leads")
data class CustomerLeadEntity(
    @PrimaryKey val leadId: String,
    val fullName: String,
    val contactChannel: String, // email or business inquiry handle
    val companyOrRole: String,
    val segment: String, // INDIE_FILMMAKER, STUDIO_AGENCY, CREATOR_PRO, ENTERPRISE_MEDIA
    val country: String,
    val preferredLanguage: String,
    val sourcePlatformId: String,
    val sourceCampaignId: String?,
    val consentGranted: Boolean,
    val consentRecordedAtMs: Long?,
    val optedOut: Boolean,
    val stage: String, // NEW, CONTACTED, QUALIFIED, DEMO_SCHEDULED, CONVERTED, OPTED_OUT
    val followUpCount: Int,
    val estimatedLtvUsd: Double,
    val verifiedPaidUsd: Double,
    val notes: String,
    val createdAt: Long,
    val updatedAt: Long
)

/**
 * Phase 29: Monetization model (A-I) & international pricing catalog.
 */
@Entity(tableName = "phase29_monetization_plans")
data class MonetizationPlanEntity(
    @PrimaryKey val planId: String,
    val modelCode: String, // A..I
    val modelName: String,
    val billingCycle: String, // MONTHLY, YEARLY, PAY_PER_USE, CONTRACT, COMMISSION
    val priceUsd: Double,
    val priceInr: Double,
    val priceEur: Double,
    val maxApprovedDiscountPercent: Double,
    val description: String,
    val isActive: Boolean,
    val updatedAt: Long
)

/**
 * Phase 29: Verified payment, invoice, refund, and operating/ad/API expense ledger.
 * Strictly forbids raw card numbers, CVV, or payment secrets.
 */
@Entity(tableName = "phase29_revenue_records")
data class VerifiedRevenueRecordEntity(
    @PrimaryKey val recordId: String,
    val recordType: String, // REVENUE_SUBSCRIPTION, REVENUE_PAY_PER_VIDEO, REVENUE_PACKAGE, REVENUE_ENTERPRISE, REVENUE_API_USAGE, REVENUE_AFFILIATE, REVENUE_B2B, REVENUE_PRODUCTION, REFUND, EXPENSE_API, EXPENSE_ADS, EXPENSE_OPERATING
    val monetizationModelCode: String, // A..I or EXPENSE
    val platformId: String,
    val campaignId: String?,
    val leadId: String?,
    val customerLabel: String,
    val grossAmountUsd: Double,
    val taxAmountUsd: Double,
    val netAmountUsd: Double,
    val currency: String,
    val invoiceNumber: String,
    val paymentProvider: String, // STRIPE_BACKEND, RAZORPAY_BACKEND, GOOGLE_PLAY_BILLING, MANUAL_EXPENSE
    val externalTransactionId: String,
    val verificationStatus: String, // WEBHOOK_HMAC_VERIFIED, OWNER_VERIFIED_EXPENSE, PENDING_VERIFICATION, REJECTED_INVALID_SIGNATURE
    val isRecurringMonthly: Boolean,
    val isNewCustomer: Boolean,
    val createdAt: Long
)

/**
 * Phase 29: Owner financial control policy (Owner: Bikash Kumar Naik).
 */
@Entity(tableName = "phase29_owner_policy")
data class MarketingOwnerPolicyEntity(
    @PrimaryKey val policyId: String = "owner_marketing_policy_singleton",
    val ownerName: String = "Bikash Kumar Naik",
    val monthlyAdBudgetLimitUsd: Double = 500.0,
    val spendingAlertThresholdPercent: Int = 80,
    val maxAutoDiscountPercent: Double = 10.0,
    val campaignsPaused: Boolean = false,
    val campaignsStopped: Boolean = false,
    val trustedMarketingBackendUrl: String = "",
    val trustedBillingBackendUrl: String = "",
    val requireOwnerApprovalForAllAdSpend: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Phase 29: Immutable audit log for marketing, budget, and payment events.
 */
@Entity(tableName = "phase29_audit_logs")
data class MarketingAuditLogEntity(
    @PrimaryKey val logId: String,
    val actor: String,
    val category: String, // CAMPAIGN, BUDGET, LEAD_CRM, PAYMENT_WEBHOOK, OWNER_CONTROL, SECURITY
    val action: String,
    val summary: String,
    val severity: String, // INFO, WARNING, CRITICAL
    val createdAt: Long
)
