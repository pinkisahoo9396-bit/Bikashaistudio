package com.example.marketing29

import com.example.data.local.CinemaAppDatabase
import com.example.data.local.CustomerLeadEntity
import com.example.data.local.MarketingAuditLogEntity
import com.example.data.local.MarketingCampaignEntity
import com.example.data.local.MarketingOwnerPolicyEntity
import com.example.data.local.MarketingPlatformAccountEntity
import com.example.data.local.MonetizationPlanEntity
import com.example.data.local.VerifiedRevenueRecordEntity
import kotlinx.coroutines.flow.Flow
import java.util.Locale
import java.util.UUID

data class Phase29ActionResult<T>(
    val success: Boolean,
    val data: T? = null,
    val message: String,
    val requiresOwnerApproval: Boolean = false
)

/**
 * Phase 29: Autonomous Global Marketing, Customer Acquisition & Revenue Generation Engine.
 *
 * Honesty & Financial Governance Invariants:
 * - Never marks any social/ad platform as connected without verified OAuth authorization.
 * - Never marks any ad/post as published without platform confirmation.
 * - Never reports simulated or unverified revenue as real revenue.
 * - Mandatory Owner (Bikash Kumar Naik) approval before spending ad money, exceeding monthly
 *   ad budgets, offering discounts above approved policy limits, or changing financial policy.
 * - Strictly blocks raw card numbers/CVV and unconsented/opted-out lead outreach.
 */
class MarketingRevenueEngine(
    private val database: CinemaAppDatabase,
    private val platformGateway: MarketingPlatformGateway = HttpsMarketingPlatformGateway(),
    private val billingGateway: PaymentBillingGateway = HttpsPaymentBillingGateway(),
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val platformDao = database.marketingPlatformAccountDao()
    private val campaignDao = database.marketingCampaignDao()
    private val leadDao = database.customerLeadDao()
    private val planDao = database.monetizationPlanDao()
    private val revenueDao = database.verifiedRevenueRecordDao()
    private val policyDao = database.marketingOwnerPolicyDao()
    private val auditDao = database.marketingAuditLogDao()

    fun observePlatforms(): Flow<List<MarketingPlatformAccountEntity>> = platformDao.observeAll()
    fun observeCampaigns(): Flow<List<MarketingCampaignEntity>> = campaignDao.observeAll()
    fun observeLeads(): Flow<List<CustomerLeadEntity>> = leadDao.observeAll()
    fun observePlans(): Flow<List<MonetizationPlanEntity>> = planDao.observeAll()
    fun observeRevenueRecords(): Flow<List<VerifiedRevenueRecordEntity>> = revenueDao.observeAll()
    fun observeOwnerPolicy(): Flow<MarketingOwnerPolicyEntity?> = policyDao.observePolicy()
    fun observeAuditLogs(): Flow<List<MarketingAuditLogEntity>> = auditDao.observeRecent()

    suspend fun ensureInitialized() {
        val now = clockMs()
        if (platformDao.getAll().isEmpty()) {
            platformDao.upsertAll(Phase29Catalog.seedPlatformAccounts(now))
        }
        if (planDao.getAll().isEmpty()) {
            planDao.upsertAll(Phase29Catalog.seedMonetizationPlans(now))
        }
        if (policyDao.getPolicy() == null) {
            policyDao.upsert(MarketingOwnerPolicyEntity(updatedAt = now))
            logAudit(
                actor = "SYSTEM",
                category = "OWNER_CONTROL",
                action = "INITIALIZE_PHASE29",
                summary = "Initialized 8 marketing platforms (all Not Connected), 9 monetization models (A-I), and Owner policy for Bikash Kumar Naik.",
                severity = "INFO"
            )
        }
    }

    // ---------------- 1. PLATFORM OAUTH AUTHORIZATION STATE ----------------

    suspend fun recordVerifiedPlatformOAuth(
        platformId: String,
        accountHandle: String,
        serverOAuthConfirmed: Boolean
    ): Phase29ActionResult<MarketingPlatformAccountEntity> {
        ensureInitialized()
        val platform = platformDao.getById(platformId)
            ?: return Phase29ActionResult(false, message = "Unknown platform: $platformId")
        val policy = policyDao.getPolicy() ?: MarketingOwnerPolicyEntity()
        if (!serverOAuthConfirmed || policy.trustedMarketingBackendUrl.isBlank()) {
            logAudit(
                actor = "MARKETING_AGENT",
                category = "SECURITY",
                action = "OAUTH_NOT_CONFIRMED",
                summary = "Blocked unverified connection attempt for ${platform.displayName}; OAuth backend authorization required.",
                severity = "WARNING"
            )
            return Phase29ActionResult(
                success = false,
                data = platform,
                message = "${platform.displayName} remains NOT CONNECTED until official OAuth authorization is confirmed via your HTTPS backend."
            )
        }
        if (MarketingSecurityValidator.containsRawSecret(accountHandle)) {
            return Phase29ActionResult(false, message = "Account handle must not contain raw tokens or secrets.")
        }
        val updated = platform.copy(
            authorizationStatus = PlatformAuthStatus.AUTHORIZED_CONNECTED.name,
            accountHandle = accountHandle.trim().ifBlank { "@bikashaistudio" },
            lastVerifiedAtMs = clockMs(),
            updatedAt = clockMs()
        )
        platformDao.upsert(updated)
        logAudit("OWNER", "OWNER_CONTROL", "PLATFORM_OAUTH_CONNECTED", "Verified OAuth connection recorded for ${platform.displayName} (${updated.accountHandle}).", "INFO")
        return Phase29ActionResult(true, updated, "${platform.displayName} authorized via OAuth.")
    }

    suspend fun revokePlatformAuthorization(platformId: String): Phase29ActionResult<MarketingPlatformAccountEntity> {
        val platform = platformDao.getById(platformId)
            ?: return Phase29ActionResult(false, message = "Unknown platform: $platformId")
        val updated = platform.copy(
            authorizationStatus = PlatformAuthStatus.REVOKED.name,
            accountHandle = "Access Revoked",
            updatedAt = clockMs()
        )
        platformDao.upsert(updated)
        logAudit("OWNER", "OWNER_CONTROL", "PLATFORM_OAUTH_REVOKED", "Owner revoked publishing access for ${platform.displayName}.", "WARNING")
        return Phase29ActionResult(true, updated, "Revoked authorization for ${platform.displayName}.")
    }

    // ---------------- 2. AI ADVERTISEMENT CREATOR & CAMPAIGN SCHEDULER ----------------

    suspend fun createAiAdCampaign(
        title: String,
        platformId: String,
        adFormat: AdCreativeFormat,
        language: String,
        targetCountry: String,
        targetCurrency: String,
        audienceSegment: CustomerSegment,
        plannedBudgetUsd: Double,
        discountPercentOffered: Double = 0.0,
        scheduledAtMs: Long = clockMs() + 3_600_000L
    ): Phase29ActionResult<MarketingCampaignEntity> {
        ensureInitialized()
        if (title.isBlank()) return Phase29ActionResult(false, message = "Campaign title is required.")
        if (plannedBudgetUsd < 0.0) return Phase29ActionResult(false, message = "Budget cannot be negative.")
        if (discountPercentOffered < 0.0 || discountPercentOffered > 90.0) {
            return Phase29ActionResult(false, message = "Discount percentage must be between 0% and 90%.")
        }
        val policy = policyDao.getPolicy() ?: MarketingOwnerPolicyEntity()
        if (policy.campaignsStopped) {
            return Phase29ActionResult(false, message = "All marketing campaigns are STOPPED by Owner Emergency Control.")
        }

        val platform = MarketingPlatformId.fromId(platformId)
        val currentAdSpend = computeVerifiedMetrics().verifiedAdExpensesUsd
        val exceedsMonthlyCap = plannedBudgetUsd > 0.0 && (currentAdSpend + plannedBudgetUsd) > policy.monthlyAdBudgetLimitUsd
        val exceedsDiscountLimit = discountPercentOffered > policy.maxAutoDiscountPercent
        val requiresApproval = (plannedBudgetUsd > 0.0 && policy.requireOwnerApprovalForAllAdSpend) ||
            exceedsMonthlyCap || exceedsDiscountLimit

        val (headline, copy) = generateLocalizedAdCreative(
            title = title.trim(),
            platform = platform,
            adFormat = adFormat,
            language = language,
            targetCountry = targetCountry,
            audienceSegment = audienceSegment,
            discountPercent = discountPercentOffered
        )

        val now = clockMs()
        val campaign = MarketingCampaignEntity(
            campaignId = "camp_${UUID.randomUUID().toString().take(8)}",
            title = title.trim(),
            platformId = platform.id,
            adFormat = adFormat.name,
            language = language.ifBlank { "English" },
            targetCountry = targetCountry.ifBlank { "Global" },
            targetCurrency = targetCurrency.ifBlank { "USD" },
            targetAudienceSegment = audienceSegment.name,
            creativeHeadline = headline,
            creativeCopy = copy,
            callToActionUrl = "https://bikashaistudio.com/cinema-engine",
            plannedBudgetUsd = plannedBudgetUsd,
            verifiedSpendUsd = 0.0,
            discountPercentOffered = discountPercentOffered,
            status = if (requiresApproval) CampaignStatus.PENDING_OWNER_APPROVAL.name else CampaignStatus.SCHEDULED.name,
            requiresOwnerApproval = requiresApproval,
            ownerApproved = !requiresApproval,
            scheduledAtMs = scheduledAtMs,
            publishedExternalPostId = null,
            impressionsVerified = 0L,
            clicksVerified = 0L,
            conversionsVerified = 0,
            verifiedRevenueAttributedUsd = 0.0,
            dataProvenance = DataProvenance.NOT_PUBLISHED.name,
            createdAt = now,
            updatedAt = now
        )
        campaignDao.upsert(campaign)

        val approvalReasons = buildList {
            if (plannedBudgetUsd > 0.0) add("Paid ad spend ($${String.format(Locale.US, "%.2f", plannedBudgetUsd)})")
            if (exceedsMonthlyCap) add("Exceeds monthly budget limit ($${String.format(Locale.US, "%.2f", policy.monthlyAdBudgetLimitUsd)})")
            if (exceedsDiscountLimit) add("Discount ${discountPercentOffered}% exceeds ${policy.maxAutoDiscountPercent}% limit")
        }
        logAudit(
            actor = "AI_MARKETING_AGENT",
            category = if (requiresApproval) "BUDGET" else "CAMPAIGN",
            action = "CREATE_CAMPAIGN",
            summary = if (requiresApproval) {
                "Created '${campaign.title}' for ${platform.displayName} — HELD for Owner approval (${approvalReasons.joinToString("; ")})."
            } else {
                "Scheduled organic campaign '${campaign.title}' (${adFormat.displayName}, $language) for ${platform.displayName}."
            },
            severity = if (exceedsMonthlyCap) "WARNING" else "INFO"
        )
        return Phase29ActionResult(
            success = true,
            data = campaign,
            message = if (requiresApproval) {
                "Campaign saved and held for Bikash Kumar Naik's approval: ${approvalReasons.joinToString(", ")}."
            } else {
                "AI ad campaign created and scheduled locally for ${platform.displayName}."
            },
            requiresOwnerApproval = requiresApproval
        )
    }

    suspend fun approveCampaignByOwner(campaignId: String, allowBudgetOverride: Boolean = false): Phase29ActionResult<MarketingCampaignEntity> {
        ensureInitialized()
        val campaign = campaignDao.getById(campaignId)
            ?: return Phase29ActionResult(false, message = "Campaign not found.")
        val policy = policyDao.getPolicy() ?: MarketingOwnerPolicyEntity()
        val currentAdSpend = computeVerifiedMetrics().verifiedAdExpensesUsd
        if (!allowBudgetOverride && campaign.plannedBudgetUsd > 0.0 && (currentAdSpend + campaign.plannedBudgetUsd) > policy.monthlyAdBudgetLimitUsd) {
            logAudit(
                actor = "OWNER",
                category = "BUDGET",
                action = "BUDGET_CAP_BLOCK",
                summary = "Approval blocked for '${campaign.title}': exceeds monthly ad budget cap ($${policy.monthlyAdBudgetLimitUsd}). Increase limit first.",
                severity = "WARNING"
            )
            return Phase29ActionResult(
                success = false,
                data = campaign,
                message = "Planned spend ($${campaign.plannedBudgetUsd}) exceeds remaining monthly ad budget ($${String.format(Locale.US, "%.2f", (policy.monthlyAdBudgetLimitUsd - currentAdSpend).coerceAtLeast(0.0))}). Increase budget limit first."
            )
        }
        val updated = campaign.copy(
            ownerApproved = true,
            status = CampaignStatus.SCHEDULED.name,
            updatedAt = clockMs()
        )
        campaignDao.upsert(updated)
        logAudit("Bikash Kumar Naik", "OWNER_CONTROL", "APPROVE_CAMPAIGN", "Owner approved campaign '${campaign.title}' ($${campaign.plannedBudgetUsd}).", "INFO")
        return Phase29ActionResult(true, updated, "Campaign approved by Owner and ready to publish when OAuth backend is connected.")
    }

    suspend fun publishScheduledCampaign(campaignId: String): Phase29ActionResult<MarketingCampaignEntity> {
        ensureInitialized()
        val campaign = campaignDao.getById(campaignId)
            ?: return Phase29ActionResult(false, message = "Campaign not found.")
        val policy = policyDao.getPolicy() ?: MarketingOwnerPolicyEntity()
        if (policy.campaignsStopped || policy.campaignsPaused) {
            return Phase29ActionResult(false, campaign, "Campaign publishing blocked: marketing campaigns are currently ${if (policy.campaignsStopped) "STOPPED" else "PAUSED"}.")
        }
        if (campaign.requiresOwnerApproval && !campaign.ownerApproved) {
            return Phase29ActionResult(false, campaign, "Owner approval is mandatory before publishing '${campaign.title}'.", requiresOwnerApproval = true)
        }
        val platform = platformDao.getById(campaign.platformId)
            ?: return Phase29ActionResult(false, campaign, "Platform record missing.")
        if (platform.authorizationStatus != PlatformAuthStatus.AUTHORIZED_CONNECTED.name) {
            val honest = campaign.copy(status = CampaignStatus.API_NOT_CONFIGURED.name, updatedAt = clockMs())
            campaignDao.upsert(honest)
            return Phase29ActionResult(
                success = false,
                data = honest,
                message = "Cannot publish: ${platform.displayName} is NOT CONNECTED via OAuth. Never claiming unauthorized publication."
            )
        }
        if (platform.publishedTodayCount >= platform.dailyPublishLimit) {
            return Phase29ActionResult(false, campaign, "Daily publishing policy cap (${platform.dailyPublishLimit}/day) reached for ${platform.displayName}.")
        }
        val currentAdSpend = computeVerifiedMetrics().verifiedAdExpensesUsd
        if (campaign.plannedBudgetUsd > 0.0 && (currentAdSpend + campaign.plannedBudgetUsd) > policy.monthlyAdBudgetLimitUsd) {
            return Phase29ActionResult(false, campaign, "Publishing blocked: monthly ad budget limit ($${policy.monthlyAdBudgetLimitUsd}) would be exceeded.")
        }

        val gatewayResult = platformGateway.publishCampaign(
            backendUrl = policy.trustedMarketingBackendUrl,
            platformId = platform.platformId,
            campaignTitle = campaign.title,
            creativeHeadline = campaign.creativeHeadline,
            creativeCopy = campaign.creativeCopy,
            plannedBudgetUsd = campaign.plannedBudgetUsd
        )

        val updated = if (gatewayResult.confirmed && !gatewayResult.externalPostId.isNullOrBlank()) {
            platformDao.upsert(platform.copy(publishedTodayCount = platform.publishedTodayCount + 1, updatedAt = clockMs()))
            campaign.copy(
                status = CampaignStatus.PUBLISHED_CONFIRMED.name,
                publishedExternalPostId = gatewayResult.externalPostId,
                dataProvenance = DataProvenance.VERIFIED_ACTUAL.name,
                updatedAt = clockMs()
            )
        } else {
            campaign.copy(
                status = CampaignStatus.API_NOT_CONFIGURED.name,
                updatedAt = clockMs()
            )
        }
        campaignDao.upsert(updated)
        logAudit(
            actor = "AI_MARKETING_AGENT",
            category = "CAMPAIGN",
            action = if (gatewayResult.confirmed) "CAMPAIGN_PUBLISHED_CONFIRMED" else "CAMPAIGN_PUBLISH_BLOCKED",
            summary = "${platform.displayName} publish attempt for '${campaign.title}': ${gatewayResult.message}",
            severity = if (gatewayResult.confirmed) "INFO" else "WARNING"
        )
        return Phase29ActionResult(gatewayResult.confirmed, updated, gatewayResult.message)
    }

    // ---------------- 3. CONSENT-BASED CUSTOMER ACQUISITION CRM ----------------

    suspend fun captureCustomerLead(
        fullName: String,
        contactChannel: String,
        companyOrRole: String,
        segment: CustomerSegment,
        country: String,
        preferredLanguage: String,
        sourcePlatformId: String,
        consentGranted: Boolean,
        sourceCampaignId: String? = null,
        notes: String = ""
    ): Phase29ActionResult<CustomerLeadEntity> {
        ensureInitialized()
        if (fullName.isBlank() || contactChannel.isBlank()) {
            return Phase29ActionResult(false, message = "Lead name and inquiry contact channel are required.")
        }
        if (MarketingSecurityValidator.containsRawPaymentCardData("$contactChannel $notes") ||
            MarketingSecurityValidator.containsRawSecret("$contactChannel $notes")
        ) {
            return Phase29ActionResult(false, message = "Rejected: sensitive payment card data or API keys cannot be stored in CRM leads.")
        }
        val now = clockMs()
        val lead = CustomerLeadEntity(
            leadId = "lead_${UUID.randomUUID().toString().take(8)}",
            fullName = fullName.trim(),
            contactChannel = contactChannel.trim(),
            companyOrRole = companyOrRole.trim().ifBlank { "Independent Creator" },
            segment = segment.name,
            country = country.trim().ifBlank { "India" },
            preferredLanguage = preferredLanguage.trim().ifBlank { "English" },
            sourcePlatformId = sourcePlatformId,
            sourceCampaignId = sourceCampaignId,
            consentGranted = consentGranted,
            consentRecordedAtMs = if (consentGranted) now else null,
            optedOut = false,
            stage = LeadStage.NEW.name,
            followUpCount = 0,
            estimatedLtvUsd = when (segment) {
                CustomerSegment.ENTERPRISE_MEDIA -> 2499.0
                CustomerSegment.STUDIO_AGENCY -> 599.0
                CustomerSegment.CREATOR_PRO -> 198.0
                CustomerSegment.INDIE_FILMMAKER -> 116.0
            },
            verifiedPaidUsd = 0.0,
            notes = notes.trim(),
            createdAt = now,
            updatedAt = now
        )
        leadDao.upsert(lead)
        logAudit("AI_SALES_AGENT", "LEAD_CRM", "LEAD_CAPTURED", "Captured inquiry from ${lead.fullName} (${lead.country}, consent=${lead.consentGranted}).", "INFO")
        return Phase29ActionResult(true, lead, "Lead captured in CRM (consent granted: $consentGranted).")
    }

    suspend fun sendPermittedLeadFollowUp(leadId: String): Phase29ActionResult<CustomerLeadEntity> {
        val lead = leadDao.getById(leadId) ?: return Phase29ActionResult(false, message = "Lead not found.")
        if (lead.optedOut || lead.stage == LeadStage.OPTED_OUT.name) {
            return Phase29ActionResult(false, lead, "Follow-up blocked: ${lead.fullName} has opted out.")
        }
        if (!lead.consentGranted) {
            logAudit("AI_SALES_AGENT", "LEAD_CRM", "FOLLOWUP_BLOCKED_NO_CONSENT", "Blocked follow-up to ${lead.fullName}: explicit consent not recorded.", "WARNING")
            return Phase29ActionResult(false, lead, "Follow-up blocked: explicit customer consent is required before sending marketing communications.")
        }
        val nextStage = if (lead.stage == LeadStage.NEW.name) LeadStage.CONTACTED.name else lead.stage
        val updated = lead.copy(
            stage = nextStage,
            followUpCount = lead.followUpCount + 1,
            updatedAt = clockMs()
        )
        leadDao.upsert(updated)
        logAudit("AI_SALES_AGENT", "LEAD_CRM", "LEAD_FOLLOWUP_LOGGED", "Permitted follow-up #${updated.followUpCount} prepared for ${lead.fullName}.", "INFO")
        return Phase29ActionResult(true, updated, "Permitted follow-up prepared for ${lead.fullName}.")
    }

    suspend fun optOutLead(leadId: String): Phase29ActionResult<CustomerLeadEntity> {
        val lead = leadDao.getById(leadId) ?: return Phase29ActionResult(false, message = "Lead not found.")
        val updated = lead.copy(optedOut = true, stage = LeadStage.OPTED_OUT.name, updatedAt = clockMs())
        leadDao.upsert(updated)
        logAudit("OWNER", "LEAD_CRM", "LEAD_OPTED_OUT", "${lead.fullName} marked OPTED_OUT; future outreach permanently blocked.", "INFO")
        return Phase29ActionResult(true, updated, "${lead.fullName} opted out cleanly.")
    }

    // ---------------- 4. PAYMENT WEBHOOK VERIFICATION, INVOICES & REVENUE LEDGER ----------------

    suspend fun requestSecureCheckoutSession(
        planId: String,
        currency: String,
        customerLabel: String
    ): CheckoutSessionResult {
        ensureInitialized()
        if (MarketingSecurityValidator.containsRawPaymentCardData(customerLabel)) {
            return CheckoutSessionResult(false, "FAILED", message = "Rejected: raw payment card data is strictly prohibited.")
        }
        val policy = policyDao.getPolicy() ?: MarketingOwnerPolicyEntity()
        return billingGateway.createCheckoutSession(
            billingBackendUrl = policy.trustedBillingBackendUrl,
            planId = planId,
            currency = currency,
            customerLabel = customerLabel
        )
    }

    /**
     * Records verified revenue ONLY after cryptographic HMAC-SHA256 webhook verification passes.
     * Prevents duplicate transaction processing and strictly rejects raw card data.
     */
    suspend fun processVerifiedPaymentWebhook(
        rawPayloadJson: String,
        timestampSeconds: Long,
        signatureHex: String,
        webhookSecret: String,
        externalTransactionId: String,
        monetizationModelCode: String,
        platformId: String,
        customerLabel: String,
        grossAmountUsd: Double,
        taxAmountUsd: Double,
        currency: String,
        paymentProvider: String,
        isRecurringMonthly: Boolean,
        isNewCustomer: Boolean,
        campaignId: String? = null,
        leadId: String? = null
    ): Phase29ActionResult<VerifiedRevenueRecordEntity> {
        ensureInitialized()
        if (grossAmountUsd <= 0.0 || taxAmountUsd < 0.0 || taxAmountUsd > grossAmountUsd) {
            return Phase29ActionResult(false, message = "Invalid payment gross or tax amount.")
        }
        if (MarketingSecurityValidator.containsRawPaymentCardData("$rawPayloadJson $customerLabel $externalTransactionId")) {
            logAudit("SECURITY", "SECURITY", "RAW_CARD_BLOCKED", "Blocked payment payload containing raw payment card details.", "CRITICAL")
            return Phase29ActionResult(false, message = "Rejected: raw payment card numbers or CVV are strictly forbidden.")
        }
        val verify = PaymentWebhookVerifier.verifyWebhookSignature(
            payload = rawPayloadJson,
            timestampSeconds = timestampSeconds,
            providedSignatureHex = signatureHex,
            webhookSecret = webhookSecret,
            nowSeconds = clockMs() / 1000L
        )
        if (verify.isFailure) {
            logAudit(
                actor = "PAYMENT_WEBHOOK",
                category = "PAYMENT_WEBHOOK",
                action = "WEBHOOK_SIGNATURE_REJECTED",
                summary = "Rejected unverified payment webhook ($externalTransactionId): ${verify.exceptionOrNull()?.message}",
                severity = "CRITICAL"
            )
            return Phase29ActionResult(false, message = verify.exceptionOrNull()?.message ?: "Payment webhook verification failed.")
        }

        val existing = revenueDao.getByExternalTxId(externalTransactionId)
        if (existing != null) {
            return Phase29ActionResult(true, existing, "Webhook transaction $externalTransactionId already verified (idempotent).")
        }

        val recordType = when (monetizationModelCode.uppercase(Locale.US)) {
            "A", "B" -> "REVENUE_SUBSCRIPTION"
            "C" -> "REVENUE_PAY_PER_VIDEO"
            "D" -> "REVENUE_PACKAGE"
            "E" -> "REVENUE_ENTERPRISE"
            "F" -> "REVENUE_API_USAGE"
            "G" -> "REVENUE_AFFILIATE"
            "H" -> "REVENUE_B2B"
            else -> "REVENUE_PRODUCTION"
        }
        val now = clockMs()
        val netUsd = (grossAmountUsd - taxAmountUsd).coerceAtLeast(0.0)
        val record = VerifiedRevenueRecordEntity(
            recordId = "rev_${UUID.randomUUID().toString().take(8)}",
            recordType = recordType,
            monetizationModelCode = monetizationModelCode.uppercase(Locale.US),
            platformId = platformId,
            campaignId = campaignId,
            leadId = leadId,
            customerLabel = customerLabel.trim().ifBlank { "Verified Customer" },
            grossAmountUsd = grossAmountUsd,
            taxAmountUsd = taxAmountUsd,
            netAmountUsd = netUsd,
            currency = currency.uppercase(Locale.US),
            invoiceNumber = "INV-BAS-${now / 1000L}-${externalTransactionId.takeLast(4).uppercase(Locale.US)}",
            paymentProvider = paymentProvider,
            externalTransactionId = externalTransactionId,
            verificationStatus = "WEBHOOK_HMAC_VERIFIED",
            isRecurringMonthly = isRecurringMonthly,
            isNewCustomer = isNewCustomer,
            createdAt = now
        )
        revenueDao.upsert(record)

        if (!leadId.isNullOrBlank()) {
            leadDao.getById(leadId)?.let { lead ->
                leadDao.upsert(
                    lead.copy(
                        stage = LeadStage.CONVERTED.name,
                        verifiedPaidUsd = lead.verifiedPaidUsd + grossAmountUsd,
                        updatedAt = now
                    )
                )
            }
        }
        if (!campaignId.isNullOrBlank()) {
            campaignDao.getById(campaignId)?.let { camp ->
                campaignDao.upsert(
                    camp.copy(
                        conversionsVerified = camp.conversionsVerified + 1,
                        verifiedRevenueAttributedUsd = camp.verifiedRevenueAttributedUsd + grossAmountUsd,
                        updatedAt = now
                    )
                )
            }
        }

        logAudit(
            actor = "PAYMENT_WEBHOOK",
            category = "PAYMENT_WEBHOOK",
            action = "PAYMENT_VERIFIED",
            summary = "HMAC-verified payment $${String.format(Locale.US, "%.2f", grossAmountUsd)} (${record.invoiceNumber}) via $paymentProvider.",
            severity = "INFO"
        )
        return Phase29ActionResult(true, record, "Payment verified via HMAC webhook. Invoice ${record.invoiceNumber} issued.")
    }

    suspend fun recordVerifiedRefundOrExpense(
        recordType: String, // REFUND, EXPENSE_API, EXPENSE_ADS, EXPENSE_OPERATING
        platformId: String,
        amountUsd: Double,
        description: String,
        externalRef: String,
        campaignId: String? = null
    ): Phase29ActionResult<VerifiedRevenueRecordEntity> {
        ensureInitialized()
        if (amountUsd <= 0.0) return Phase29ActionResult(false, message = "Amount must be positive.")
        if (recordType !in setOf("REFUND", "EXPENSE_API", "EXPENSE_ADS", "EXPENSE_OPERATING")) {
            return Phase29ActionResult(false, message = "Unsupported expense/refund type: $recordType")
        }
        val policy = policyDao.getPolicy() ?: MarketingOwnerPolicyEntity()
        val now = clockMs()
        val record = VerifiedRevenueRecordEntity(
            recordId = "led_${UUID.randomUUID().toString().take(8)}",
            recordType = recordType,
            monetizationModelCode = if (recordType == "REFUND") "REFUND" else "EXPENSE",
            platformId = platformId,
            campaignId = campaignId,
            leadId = null,
            customerLabel = description.trim().ifBlank { recordType },
            grossAmountUsd = amountUsd,
            taxAmountUsd = 0.0,
            netAmountUsd = amountUsd,
            currency = "USD",
            invoiceNumber = "EXP-BAS-${now / 1000L}",
            paymentProvider = "OWNER_VERIFIED_LEDGER",
            externalTransactionId = externalRef.ifBlank { "exp_$now" },
            verificationStatus = "OWNER_VERIFIED_EXPENSE",
            isRecurringMonthly = false,
            isNewCustomer = false,
            createdAt = now
        )
        revenueDao.upsert(record)
        if (recordType == "EXPENSE_ADS" && !campaignId.isNullOrBlank()) {
            campaignDao.getById(campaignId)?.let { camp ->
                campaignDao.upsert(camp.copy(verifiedSpendUsd = camp.verifiedSpendUsd + amountUsd, updatedAt = now))
            }
        }
        val metrics = computeVerifiedMetrics()
        if (recordType == "EXPENSE_ADS" && metrics.isBudgetAlertTriggered) {
            logAudit(
                actor = "BUDGET_GUARD",
                category = "BUDGET",
                action = "SPENDING_ALERT_TRIGGERED",
                summary = "Ad spend reached ${String.format(Locale.US, "%.1f", metrics.budgetUsedPercent)}% of $${policy.monthlyAdBudgetLimitUsd} monthly cap.",
                severity = "WARNING"
            )
        }
        return Phase29ActionResult(true, record, "Recorded $recordType ($${String.format(Locale.US, "%.2f", amountUsd)}).")
    }

    // ---------------- 5. OWNER POLICY & EMERGENCY CONTROLS ----------------

    suspend fun updateOwnerPolicy(
        monthlyAdBudgetLimitUsd: Double? = null,
        spendingAlertThresholdPercent: Int? = null,
        maxAutoDiscountPercent: Double? = null,
        campaignsPaused: Boolean? = null,
        campaignsStopped: Boolean? = null,
        trustedMarketingBackendUrl: String? = null,
        trustedBillingBackendUrl: String? = null
    ): Phase29ActionResult<MarketingOwnerPolicyEntity> {
        ensureInitialized()
        val current = policyDao.getPolicy() ?: MarketingOwnerPolicyEntity()
        if (monthlyAdBudgetLimitUsd != null && monthlyAdBudgetLimitUsd < 0.0) {
            return Phase29ActionResult(false, message = "Monthly budget cap cannot be negative.")
        }
        if (!trustedMarketingBackendUrl.isNullOrBlank()) {
            val check = MarketingSecurityValidator.validateHttpsBackendUrl(trustedMarketingBackendUrl)
            if (check.isFailure) return Phase29ActionResult(false, message = check.exceptionOrNull()?.message ?: "Invalid marketing backend URL.")
        }
        if (!trustedBillingBackendUrl.isNullOrBlank()) {
            val check = MarketingSecurityValidator.validateHttpsBackendUrl(trustedBillingBackendUrl)
            if (check.isFailure) return Phase29ActionResult(false, message = check.exceptionOrNull()?.message ?: "Invalid billing backend URL.")
        }
        val updated = current.copy(
            monthlyAdBudgetLimitUsd = monthlyAdBudgetLimitUsd ?: current.monthlyAdBudgetLimitUsd,
            spendingAlertThresholdPercent = (spendingAlertThresholdPercent ?: current.spendingAlertThresholdPercent).coerceIn(10, 100),
            maxAutoDiscountPercent = (maxAutoDiscountPercent ?: current.maxAutoDiscountPercent).coerceIn(0.0, 50.0),
            campaignsPaused = campaignsPaused ?: current.campaignsPaused,
            campaignsStopped = campaignsStopped ?: current.campaignsStopped,
            trustedMarketingBackendUrl = trustedMarketingBackendUrl?.trim() ?: current.trustedMarketingBackendUrl,
            trustedBillingBackendUrl = trustedBillingBackendUrl?.trim() ?: current.trustedBillingBackendUrl,
            updatedAt = clockMs()
        )
        policyDao.upsert(updated)
        logAudit(
            actor = "Bikash Kumar Naik",
            category = "OWNER_CONTROL",
            action = "POLICY_UPDATED",
            summary = "Updated budget cap=$${updated.monthlyAdBudgetLimitUsd}, alert=${updated.spendingAlertThresholdPercent}%, paused=${updated.campaignsPaused}, stopped=${updated.campaignsStopped}.",
            severity = if (updated.campaignsStopped) "CRITICAL" else "INFO"
        )
        return Phase29ActionResult(true, updated, "Owner marketing & financial controls updated.")
    }

    // ---------------- 6. VERIFIED REVENUE DASHBOARD & INTELLIGENT OPTIMIZER ----------------

    suspend fun computeVerifiedMetrics(): VerifiedRevenueDashboardMetrics {
        ensureInitialized()
        val records = revenueDao.getAll()
        val leads = leadDao.getAll()
        val campaigns = campaignDao.getAll()
        val policy = policyDao.getPolicy() ?: MarketingOwnerPolicyEntity()
        return computeVerifiedMetricsFrom(records, leads, campaigns, policy)
    }

    fun computeVerifiedMetricsFrom(
        records: List<VerifiedRevenueRecordEntity>,
        leads: List<CustomerLeadEntity>,
        campaigns: List<MarketingCampaignEntity>,
        policy: MarketingOwnerPolicyEntity
    ): VerifiedRevenueDashboardMetrics {
        val verifiedRevenueRows = records.filter {
            it.recordType.startsWith("REVENUE_") && it.verificationStatus == "WEBHOOK_HMAC_VERIFIED"
        }
        val totalRevenue = verifiedRevenueRows.sumOf { it.grossAmountUsd }
        val mrr = verifiedRevenueRows.filter { it.isRecurringMonthly }.sumOf { it.grossAmountUsd }
        val newCustomers = verifiedRevenueRows.count { it.isNewCustomer }
        val subConversions = verifiedRevenueRows.count { it.recordType == "REVENUE_SUBSCRIPTION" }

        val refunds = records.filter { it.recordType == "REFUND" }.sumOf { it.grossAmountUsd }
        val apiCosts = records.filter { it.recordType == "EXPENSE_API" }.sumOf { it.grossAmountUsd }
        val adExpenses = records.filter { it.recordType == "EXPENSE_ADS" }.sumOf { it.grossAmountUsd }
        val operatingCosts = records.filter { it.recordType == "EXPENSE_OPERATING" }.sumOf { it.grossAmountUsd }
        val netRevenue = totalRevenue - refunds - apiCosts - adExpenses - operatingCosts

        val revenueByPlatform = verifiedRevenueRows
            .groupBy { MarketingPlatformId.fromId(it.platformId).displayName }
            .mapValues { (_, list) -> list.sumOf { it.grossAmountUsd } }

        val cac = if (newCustomers > 0 && adExpenses > 0.0) adExpenses / newCustomers else null
        val roas = if (adExpenses > 0.0) totalRevenue / adExpenses else null
        val convertedLeads = leads.count { it.stage == LeadStage.CONVERTED.name }
        val conversionRate = if (leads.isNotEmpty()) (convertedLeads.toDouble() / leads.size) * 100.0 else 0.0
        val avgLtv = if (newCustomers > 0) totalRevenue / newCustomers else null

        val budgetUsedPct = if (policy.monthlyAdBudgetLimitUsd > 0.0) {
            (adExpenses / policy.monthlyAdBudgetLimitUsd) * 100.0
        } else 0.0
        val bestCampaign = campaigns
            .filter { it.verifiedRevenueAttributedUsd > 0.0 || it.conversionsVerified > 0 }
            .maxByOrNull { it.verifiedRevenueAttributedUsd }
            ?.title

        return VerifiedRevenueDashboardMetrics(
            verifiedTotalRevenueUsd = totalRevenue,
            verifiedMrrUsd = mrr,
            verifiedNewCustomers = newCustomers,
            verifiedSubscriptionConversions = subConversions,
            verifiedRefundsUsd = refunds,
            verifiedOperatingCostsUsd = operatingCosts,
            verifiedApiCostsUsd = apiCosts,
            verifiedAdExpensesUsd = adExpenses,
            verifiedNetRevenueUsd = netRevenue,
            verifiedRevenueByPlatform = revenueByPlatform,
            verifiedCustomerAcquisitionCostUsd = cac,
            verifiedRoas = roas,
            verifiedConversionRatePercent = conversionRate,
            verifiedAverageLtvUsd = avgLtv,
            monthlyBudgetLimitUsd = policy.monthlyAdBudgetLimitUsd,
            budgetUsedPercent = budgetUsedPct,
            isBudgetAlertTriggered = budgetUsedPct >= policy.spendingAlertThresholdPercent,
            isBudgetExhausted = policy.monthlyAdBudgetLimitUsd > 0.0 && adExpenses >= policy.monthlyAdBudgetLimitUsd,
            bestPerformingCampaignTitle = bestCampaign,
            dataProvenanceLabel = DataProvenance.VERIFIED_ACTUAL.displayLabel
        )
    }

    fun generateOptimizationRecommendations(
        metrics: VerifiedRevenueDashboardMetrics,
        platforms: List<MarketingPlatformAccountEntity>,
        campaigns: List<MarketingCampaignEntity>
    ): List<CampaignOptimizationRecommendation> {
        val recs = mutableListOf<CampaignOptimizationRecommendation>()
        val connectedCount = platforms.count { it.authorizationStatus == PlatformAuthStatus.AUTHORIZED_CONNECTED.name }
        if (connectedCount == 0) {
            recs += CampaignOptimizationRecommendation(
                title = "Connect Authorized OAuth Social & Ad Accounts",
                rationale = "0 of ${platforms.size} platforms are currently authorized. Configure your HTTPS OAuth backend to enable verified publishing and live telemetry.",
                basedOnVerifiedData = true,
                requiresOwnerApproval = true
            )
        }
        if (metrics.isBudgetAlertTriggered) {
            recs += CampaignOptimizationRecommendation(
                title = "Monthly Ad Budget Alert (${String.format(Locale.US, "%.0f", metrics.budgetUsedPercent)}% Used)",
                rationale = "Verified ad expenses ($${String.format(Locale.US, "%.2f", metrics.verifiedAdExpensesUsd)}) reached your alert threshold. Pause underperforming paid ads or request owner budget review.",
                basedOnVerifiedData = true,
                requiresOwnerApproval = true
            )
        }
        if (metrics.verifiedRoas != null) {
            val roasLabel = String.format(Locale.US, "%.2fx", metrics.verifiedRoas)
            recs += CampaignOptimizationRecommendation(
                title = if (metrics.verifiedRoas >= 2.0) "Scale Verified Winning Channel (ROAS $roasLabel)" else "Optimize Ad Creative & Targeting (ROAS $roasLabel)",
                rationale = "Based on verified payment webhooks ($${String.format(Locale.US, "%.2f", metrics.verifiedTotalRevenueUsd)}) vs verified ad spend ($${String.format(Locale.US, "%.2f", metrics.verifiedAdExpensesUsd)}). Budget changes require owner approval.",
                basedOnVerifiedData = true,
                requiresOwnerApproval = true
            )
        }
        val pendingApprovals = campaigns.count { it.status == CampaignStatus.PENDING_OWNER_APPROVAL.name }
        if (pendingApprovals > 0) {
            recs += CampaignOptimizationRecommendation(
                title = "$pendingApprovals Campaign(s) Awaiting Owner Approval",
                rationale = "Review pending paid or discounted campaigns before scheduling publication.",
                basedOnVerifiedData = true,
                requiresOwnerApproval = true
            )
        }
        if (recs.isEmpty()) {
            recs += CampaignOptimizationRecommendation(
                title = "Prepare Bilingual Hindi + English Product Demo Reels",
                rationale = "Organic demos for ADYA SUPREME CINEMA ENGINE have $0 ad spend risk and build consented CRM leads across India and global markets.",
                basedOnVerifiedData = false,
                requiresOwnerApproval = false
            )
        }
        return recs
    }

    private fun generateLocalizedAdCreative(
        title: String,
        platform: MarketingPlatformId,
        adFormat: AdCreativeFormat,
        language: String,
        targetCountry: String,
        audienceSegment: CustomerSegment,
        discountPercent: Double
    ): Pair<String, String> {
        val offer = if (discountPercent > 0.0) " (Proposed ${discountPercent.toInt()}% launch offer — subject to owner approval)" else ""
        return when {
            language.equals("Hindi", ignoreCase = true) -> {
                "BIKASH AI STUDIO: $title — अपनी कहानी को 4K सिनेमा में बदलें" to
                    "ADYA SUPREME CINEMA ENGINE के 20 AI मॉड्यूल से स्क्रिप्ट से पूरी फिल्म बनाएं। ${adFormat.displayName} (${platform.displayName}, $targetCountry)$offer"
            }
            language.equals("Odia", ignoreCase = true) -> {
                "BIKASH AI STUDIO: $title — ଆପଣଙ୍କ କାହାଣୀରୁ ସିନେମା ତିଆରି କରନ୍ତୁ" to
                    "ADYA SUPREME CINEMA ENGINE ର 20 AI ଇଞ୍ଜିନ୍ ସହିତ ପ୍ରଫେସନାଲ୍ ଫିଲ୍ମ ପ୍ରଡକ୍ସନ୍। ${adFormat.displayName} (${platform.displayName})$offer"
            }
            else -> {
                "BIKASH AI STUDIO — $title (${adFormat.displayName})" to
                    "Built for ${audienceSegment.displayName} in $targetCountry: Turn concepts into structured screenplays, Character DNA, audio, VFX, and cinema masters with ADYA SUPREME CINEMA ENGINE on ${platform.displayName}$offer."
            }
        }
    }

    private suspend fun logAudit(actor: String, category: String, action: String, summary: String, severity: String) {
        auditDao.insert(
            MarketingAuditLogEntity(
                logId = "maud_${UUID.randomUUID().toString().take(8)}",
                actor = actor,
                category = category,
                action = action,
                summary = summary,
                severity = severity,
                createdAt = clockMs()
            )
        )
    }
}
