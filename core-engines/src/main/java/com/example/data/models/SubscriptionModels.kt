package com.example.data.models

/**
 * SubscriptionTier
 * Defines the 4 official product tiers for BIKASH AI STUDIO - ADYA SUPREME CINEMA ENGINE
 */
enum class SubscriptionTier(
    val tierId: String,
    val title: String,
    val monthlyPriceUsd: Double,
    val annualPriceUsd: Double,
    val monthlyCredits: Int,
    val maxProjects: Int,
    val maxResolution: String,
    val badgeColorHex: String,
    val priorityQueue: Boolean,
    val watermarkFree: Boolean,
    val commercialLicense: Boolean
) {
    FREE(
        tierId = "tier_free",
        title = "FREE PLAN",
        monthlyPriceUsd = 0.0,
        annualPriceUsd = 0.0,
        monthlyCredits = 100,
        maxProjects = 3,
        maxResolution = "720p HD",
        badgeColorHex = "#718096",
        priorityQueue = false,
        watermarkFree = false,
        commercialLicense = false
    ),
    CREATOR(
        tierId = "tier_creator",
        title = "CREATOR PLAN",
        monthlyPriceUsd = 19.99,
        annualPriceUsd = 199.99,
        monthlyCredits = 1500,
        maxProjects = 15,
        maxResolution = "1080p Full HD",
        badgeColorHex = "#00F0FF",
        priorityQueue = false,
        watermarkFree = true,
        commercialLicense = true
    ),
    PROFESSIONAL(
        tierId = "tier_pro",
        title = "PROFESSIONAL PLAN",
        monthlyPriceUsd = 49.99,
        annualPriceUsd = 499.99,
        monthlyCredits = 5000,
        maxProjects = 50,
        maxResolution = "4K UHD Cinema",
        badgeColorHex = "#FFD700",
        priorityQueue = true,
        watermarkFree = true,
        commercialLicense = true
    ),
    STUDIO(
        tierId = "tier_studio",
        title = "STUDIO ENTERPRISE",
        monthlyPriceUsd = 149.99,
        annualPriceUsd = 1499.99,
        monthlyCredits = 20000,
        maxProjects = 500,
        maxResolution = "8K Master Dolby Vision",
        badgeColorHex = "#00FF66",
        priorityQueue = true,
        watermarkFree = true,
        commercialLicense = true
    );

    companion object {
        fun fromId(id: String?): SubscriptionTier {
            return values().find { it.tierId.equals(id, ignoreCase = true) } ?: FREE
        }
    }
}

enum class BillingPeriod {
    MONTHLY,
    ANNUAL
}

enum class SubscriptionStatus {
    ACTIVE,
    TRIALING,
    PAST_DUE,
    CANCELED,
    EXPIRED,
    INACTIVE
}

data class UserSubscriptionDetails(
    val userId: String,
    val tier: SubscriptionTier = SubscriptionTier.FREE,
    val status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
    val billingPeriod: BillingPeriod = BillingPeriod.MONTHLY,
    val autoRenew: Boolean = true,
    val currentPeriodStartEpochMs: Long = System.currentTimeMillis(),
    val currentPeriodEndEpochMs: Long = System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000,
    val paymentProvider: String = "Google Play Billing (Sandbox Ready)",
    val lastTransactionId: String? = null
)

enum class CreditTransactionType {
    MONTHLY_TIER_GRANT,
    PURCHASED_CREDITS,
    AI_SCRIPT_GENERATION,
    AI_IMAGE_GENERATION,
    AI_VIDEO_GENERATION,
    VOICE_SYNTHESIS,
    RENDER_EXPORT_4K,
    FAILED_JOB_REFUND,
    ADMIN_MANUAL_ADJUSTMENT
}

data class CreditTransaction(
    val transactionId: String,
    val timestamp: Long = System.currentTimeMillis(),
    val amount: Int, // positive for grants/refunds, negative for deductions
    val balanceAfter: Int,
    val type: CreditTransactionType,
    val description: String,
    val relatedJobOrEngineId: String? = null
)

data class CreditAccount(
    val userId: String,
    val balance: Int = 100,
    val totalEarnedOrPurchased: Int = 100,
    val totalDeducted: Int = 0,
    val totalRefunded: Int = 0,
    val recentTransactions: List<CreditTransaction> = emptyList()
)
