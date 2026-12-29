package com.example.finance47

import android.content.Context
import com.example.data.local.AiCeoAuditLogEntity
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.M68ExpansionProposalEntity
import com.example.data.local.M68ProcurementOrderEntity
import com.example.data.local.M68TreasuryAuditEntity
import com.example.data.local.M68TreasuryMandateEntity
import com.example.data.local.Phase47FinanceAuditLogEntity
import com.example.data.local.Phase47FinanceControlEntity
import com.example.data.local.Phase47FinancialLedgerEntity
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import kotlin.math.roundToLong

/**
 * Module 68: SUPREME AUTONOMOUS AI TREASURY & BUSINESS FINANCIAL MANAGEMENT ENGINE.
 *
 * Extends Phases 46-47 Finance Engine without replacing existing data or tables:
 * - Default Zero-Cost Cap (INR 0.00 spendable) until verified payment account + verified settled revenue exist.
 * - Real-time Tax, Refund/Chargeback, and Emergency Reserve protection.
 * - 12-Category Autonomous Business Procurement with vendor scoring, duplicate detection, and cost-spike checks.
 * - Hard blocks against personal spend, unauthorized transfers, prohibited goods, transaction hiding,
 *   OTP/MFA/PIN/CVV bypass, unapproved loans/debt, and unapproved equity/binding legal contracts.
 * - 10-Area Strategic Business Expansion evaluator (including lawful 18+ compliance check for MISS U TOO X).
 */
class Module68TreasuryEngine(
    private val db: CinemaAppDatabase,
    context: Context? = null,
    private val phase47Engine: Phase47FinanceEngine = Phase47FinanceEngine(db, context),
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val treasuryDao = db.module68TreasuryDao()
    private val ledgerDao = db.phase47FinancialLedgerDao()
    private val controlDao = db.phase47FinanceControlDao()
    private val centralCeoAuditDao = db.aiCeoAuditLogDao()
    private val firestoreSync = Finance47FirestoreSync(context)

    fun observeMandate(): Flow<M68TreasuryMandateEntity?> = treasuryDao.observePrimaryMandate()
    fun observeProcurements(): Flow<List<M68ProcurementOrderEntity>> = treasuryDao.observeProcurements()
    fun observeExpansionProposals(): Flow<List<M68ExpansionProposalEntity>> = treasuryDao.observeExpansionProposals()
    fun observeTreasuryAuditLogs(): Flow<List<M68TreasuryAuditEntity>> = treasuryDao.observeAuditLogs()

    suspend fun ensureInitialized(): M68TreasuryMandateEntity {
        phase47Engine.ensureInitialized()
        val now = clockMs()
        if (treasuryDao.getPrimaryMandate() == null) {
            val initial = M68TreasuryMandateEntity(
                mandateId = PRIMARY_MANDATE_ID,
                budgetMode = "ZERO_COST_CAP",
                mandateActive = false,
                emergencySpendingSuspended = false,
                ownerVerifiedPaymentAccountConfigured = false,
                verifiedPaymentAccountLabel = "NOT_CONFIGURED",
                paymentProviderAutoAuthSupported = false,
                maxSingleTransactionInr = 0.0,
                dailySpendingLimitInr = 0.0,
                monthlySpendingLimitInr = 0.0,
                updatedAt = now
            )
            treasuryDao.upsertMandate(initial)
            firestoreSync.syncTreasuryMandate(initial)
            audit(
                actor = "SUPREME_AI_TREASURY",
                category = "MANDATE_CHANGE",
                amountInr = 0.0,
                summary = "Initialized Module 68 Autonomous Treasury in ZERO_COST_CAP mode (INR 0.00 spendable until verified account + settled revenue).",
                severity = "INFO"
            )
        }
        if (treasuryDao.getExpansionProposals().isEmpty()) {
            evaluateBusinessExpansionOpportunitiesInternal(now, writeAudit = false)
        }
        return treasuryDao.getPrimaryMandate()!!
    }

    suspend fun computeTreasurySnapshot(): Module68TreasurySnapshot {
        val mandate = ensureInitialized()
        val ledger = ledgerDao.getAll()
        val procurements = treasuryDao.getProcurements()
        return Module68BudgetCalculator.computeSnapshot(
            mandate = mandate,
            ledgerEntries = ledger,
            procurements = procurements,
            nowMs = clockMs()
        )
    }

    /**
     * Records verified real company revenue (OTT Subscription, Advertising, Licensing, Distribution, Other Legitimate Income)
     * backed by cryptographic provider signature + settlement confirmation. Never accepts sandbox payloads or banking secrets.
     */
    suspend fun recordVerifiedProductionRevenue(
        gatewayId: String,
        idempotencyKey: String,
        revenueChannel: M68RevenueChannel,
        grossAmountInr: Double,
        gatewayFeeInr: Double,
        rawWebhookPayload: String,
        timestampSeconds: Long,
        providedSignature: String,
        serverWebhookSecret: String,
        settlementRef: String,
        settledConfirmed: Boolean = true,
        nowSeconds: Long = clockMs() / 1000L
    ): Result<Phase47FinancialLedgerEntity> {
        ensureInitialized()
        if (grossAmountInr <= 0.0) {
            return Result.failure(IllegalArgumentException("Revenue amount must be positive."))
        }
        if (gatewayFeeInr < 0.0 || gatewayFeeInr >= grossAmountInr) {
            return Result.failure(IllegalArgumentException("Gateway fee must be non-negative and less than gross revenue."))
        }
        if (idempotencyKey.isBlank() || settlementRef.isBlank()) {
            return Result.failure(IllegalArgumentException("Idempotency key and provider settlement reference are required."))
        }
        Phase47PaymentSecurityGuard.requireNoBankingCredentials(rawWebhookPayload, settlementRef)
            .onFailure { err ->
                audit("TREASURY_GUARD", "GOVERNANCE_BLOCK", grossAmountInr, "Blocked credential leak in revenue webhook: ${err.message}", "CRITICAL")
                return Result.failure(err)
            }
        Phase47PaymentSecurityGuard.verifySandboxWebhookSignature(
            gatewayId = gatewayId,
            rawPayload = rawWebhookPayload,
            timestampSeconds = timestampSeconds,
            providedSignature = providedSignature,
            ephemeralTestSecret = serverWebhookSecret,
            nowSeconds = nowSeconds
        ).onFailure { err ->
            audit("WEBHOOK_GUARD", "GOVERNANCE_BLOCK", grossAmountInr, "Rejected unverified revenue webhook ($gatewayId): ${err.message}", "CRITICAL")
            return Result.failure(err)
        }
        if (ledgerDao.getByIdempotencyKey(idempotencyKey) != null) {
            return Result.failure(IllegalStateException("Duplicate revenue idempotencyKey=$idempotencyKey blocked."))
        }

        val now = clockMs()
        val netInr = ((grossAmountInr - gatewayFeeInr) * 100.0).roundToLong() / 100.0
        val entry = Phase47FinancialLedgerEntity(
            entryId = "rev68_${UUID.randomUUID().toString().take(8)}",
            idempotencyKey = idempotencyKey,
            ledgerType = revenueChannel.let { "INCOME" },
            revenueOrExpenseChannel = revenueChannel.code,
            gatewayId = gatewayId,
            grossAmountInr = grossAmountInr,
            gatewayFeeInr = gatewayFeeInr,
            netAmountInr = netInr,
            currencyCode = "INR",
            invoiceNumber = settlementRef.take(40),
            settlementStatus = if (settledConfirmed) "SETTLED_VERIFIED" else "PENDING_SETTLEMENT",
            isSandboxOrSimulated = false,
            isVerifiedActual = true,
            fraudFlagged = grossAmountInr > 1_000_000.0,
            taxComplianceNote = "Verified ${revenueChannel.displayName} receipt (${settlementRef.take(40)}). GST reserve allocated.",
            description = "Verified ${revenueChannel.displayName} via $gatewayId (Settlement ref: ${settlementRef.take(40)}).",
            createdAt = now
        )
        ledgerDao.insertStrict(entry)
        firestoreSync.syncLedgerEntry(entry)
        syncPhase47ControlMetrics(now)
        evaluateBusinessExpansionOpportunitiesInternal(now, writeAudit = false)

        audit(
            actor = "SUPREME_AI_TREASURY",
            category = "REVENUE_RECONCILED",
            amountInr = grossAmountInr,
            summary = "Reconciled verified ${revenueChannel.displayName} INR ${fmt(grossAmountInr)} (Net INR ${fmt(netInr)}, ref ${settlementRef.take(24)}).",
            severity = "INFO"
        )
        return Result.success(entry)
    }

    /**
     * Safely registers the Owner's verified business payment account hint (never stores passwords/OTPs/PINs/CVVs).
     */
    suspend fun configureOwnerPaymentAccount(
        verifiedAccountLabel: String,
        providerAutoAuthSupported: Boolean
    ): Result<M68TreasuryMandateEntity> {
        val current = ensureInitialized()
        if (verifiedAccountLabel.isBlank()) {
            return Result.failure(IllegalArgumentException("Verified account label is required."))
        }
        Phase47PaymentSecurityGuard.requireNoBankingCredentials(verifiedAccountLabel)
            .onFailure { err ->
                audit("TREASURY_GUARD", "GOVERNANCE_BLOCK", 0.0, "Blocked credential storage in payment account config.", "CRITICAL")
                return Result.failure(err)
            }
        val now = clockMs()
        val updated = current.copy(
            ownerVerifiedPaymentAccountConfigured = true,
            verifiedPaymentAccountLabel = verifiedAccountLabel.trim().take(60),
            paymentProviderAutoAuthSupported = providerAutoAuthSupported,
            updatedAt = now
        )
        treasuryDao.upsertMandate(updated)
        firestoreSync.syncTreasuryMandate(updated)
        audit(
            actor = "OWNER_BIKASH_NAIK",
            category = "MANDATE_CHANGE",
            amountInr = 0.0,
            summary = "Saved payment account label '${updated.verifiedPaymentAccountLabel}' (Auto-Auth supported=$providerAutoAuthSupported; live bank API NOT connected, realBankTransferEnabled=false).",
            severity = "INFO"
        )
        return Result.success(updated)
    }

    /**
     * Records a verified company liability (e.g. accrued tax payable, vendor invoice obligation)
     * deducted BEFORE the 90% Owner / 10% Studio Wallet split. Reuses Phase47FinancialLedgerEntity (no DB schema change).
     */
    suspend fun recordVerifiedLiability(
        idempotencyKey: String,
        liabilityLabel: String,
        amountInr: Double,
        referenceDoc: String
    ): Result<Phase47FinancialLedgerEntity> {
        ensureInitialized()
        if (idempotencyKey.isBlank() || liabilityLabel.isBlank() || referenceDoc.isBlank()) {
            return Result.failure(IllegalArgumentException("Idempotency key, liability label, and reference doc are required."))
        }
        if (amountInr <= 0.0) {
            return Result.failure(IllegalArgumentException("Liability amount must be strictly positive."))
        }
        Phase47PaymentSecurityGuard.requireNoBankingCredentials(liabilityLabel, referenceDoc)
            .onFailure { err ->
                audit("TREASURY_GUARD", "GOVERNANCE_BLOCK", amountInr, "Blocked credential leak in liability record: ${err.message}", "CRITICAL")
                return Result.failure(err)
            }
        if (ledgerDao.getByIdempotencyKey(idempotencyKey) != null) {
            return Result.failure(IllegalStateException("Duplicate liability idempotencyKey=$idempotencyKey blocked."))
        }
        val now = clockMs()
        val entry = Phase47FinancialLedgerEntity(
            entryId = "liab68_${UUID.randomUUID().toString().take(8)}",
            idempotencyKey = idempotencyKey,
            ledgerType = "LIABILITY",
            revenueOrExpenseChannel = "VERIFIED_LIABILITY",
            gatewayId = "internal_ledger",
            grossAmountInr = ((amountInr * 100.0).roundToLong()) / 100.0,
            gatewayFeeInr = 0.0,
            netAmountInr = ((amountInr * 100.0).roundToLong()) / 100.0,
            currencyCode = "INR",
            invoiceNumber = referenceDoc.take(40),
            settlementStatus = "SETTLED_VERIFIED",
            isSandboxOrSimulated = false,
            isVerifiedActual = true,
            fraudFlagged = false,
            taxComplianceNote = "Pre-split liability deducted before 90/10 Owner/Studio allocation.",
            description = liabilityLabel.trim().take(200),
            createdAt = now
        )
        ledgerDao.insertStrict(entry)
        firestoreSync.syncLedgerEntry(entry)
        syncPhase47ControlMetrics(now)
        audit(
            actor = "SUPREME_AI_TREASURY",
            category = "LIABILITY_RECORDED",
            amountInr = entry.grossAmountInr,
            summary = "Recorded verified liability '${entry.description}' INR ${fmt(entry.grossAmountInr)} (deducted before 90/10 split).",
            severity = "INFO"
        )
        return Result.success(entry)
    }

    /**
     * Queues an Owner-authorized bank payout request against ONLY the Owner's 90% available balance.
     * NEVER executes a real bank transfer automatically (live banking integration is NOT configured).
     */
    suspend fun requestOwnerBankPayout(
        amountInr: Double,
        destinationAccountLabel: String,
        reason: String
    ): Result<String> {
        ensureInitialized()
        if (amountInr <= 0.0) {
            return Result.failure(IllegalArgumentException("Payout amount must be strictly positive."))
        }
        if (destinationAccountLabel.isBlank() || reason.isBlank()) {
            return Result.failure(IllegalArgumentException("Destination account label and reason are required."))
        }
        Phase47PaymentSecurityGuard.requireNoBankingCredentials(destinationAccountLabel, reason)
            .onFailure { err ->
                audit("TREASURY_GUARD", "GOVERNANCE_BLOCK", amountInr, "Blocked credential/OTP leak in Owner payout request.", "CRITICAL")
                return Result.failure(err)
            }
        val snap = computeTreasurySnapshot()
        if (amountInr > snap.ownerAvailableBalanceInr) {
            audit(
                actor = "TREASURY_GUARD",
                category = "GOVERNANCE_BLOCK",
                amountInr = amountInr,
                summary = "Blocked Owner payout request INR ${fmt(amountInr)}: exceeds verified Owner 90% available balance INR ${fmt(snap.ownerAvailableBalanceInr)} (pending/sandbox excluded).",
                severity = "WARNING"
            )
            return Result.failure(IllegalStateException("Requested payout INR ${fmt(amountInr)} exceeds verified Owner 90% available balance INR ${fmt(snap.ownerAvailableBalanceInr)}."))
        }
        val gate = phase47Engine.requestOwnerFinancialApproval(
            actionCategory = "OWNER_PAYOUT",
            title = "Owner 90% Bank Payout Request: INR ${fmt(amountInr)}",
            hindiExplanation = "मालिक का 90% बैंक पेआउट अनुरोध (${destinationAccountLabel.take(40)}): INR ${fmt(amountInr)} | कारण: ${reason.take(120)} | नोट: लाइव बैंक API अभी कनेक्ट नहीं है — वास्तविक ट्रांसफ़र केवल Owner की अनुमति व अधिकृत बैंकिंग सेटअप के बाद ही संभव होगा।",
            amountInr = amountInr,
            requestedBy = "SUPREME_AI_TREASURY"
        )
        audit(
            actor = "TREASURY_GUARD",
            category = "OWNER_PAYOUT_REQUESTED",
            amountInr = amountInr,
            summary = "Queued OWNER_APPROVAL_REQUIRED gate ${gate.gateId} for Owner 90% payout INR ${fmt(amountInr)} -> '${destinationAccountLabel.take(40)}'. NO real bank transfer executed (status=${snap.bankingIntegrationStatus}).",
            severity = "WARNING"
        )
        return Result.success(gate.gateId)
    }

    /**
     * Queues an Owner-authorization gate for any financial/bank account modification.
     * Prevents AI or unauthorized actors from altering payout destinations.
     */
    suspend fun requestFinancialAccountChange(
        newAccountLabel: String,
        reason: String
    ): Result<String> {
        ensureInitialized()
        if (newAccountLabel.isBlank() || reason.isBlank()) {
            return Result.failure(IllegalArgumentException("New account label and reason are required."))
        }
        Phase47PaymentSecurityGuard.requireNoBankingCredentials(newAccountLabel, reason)
            .onFailure { err ->
                audit("TREASURY_GUARD", "GOVERNANCE_BLOCK", 0.0, "Blocked credential/OTP leak in account change request.", "CRITICAL")
                return Result.failure(err)
            }
        val gate = phase47Engine.requestOwnerFinancialApproval(
            actionCategory = "BANK_ACCOUNT_CHANGE",
            title = "Financial Account Change Request: ${newAccountLabel.take(40)}",
            hindiExplanation = "बैंक/पेआउट खाता बदलने के लिए Owner Bikash Kumar Naik की स्पष्ट अनुमति अनिवार्य है। नया लेबल: ${newAccountLabel.take(40)} | कारण: ${reason.take(120)} (OTP/PIN/Password संग्रहीत नहीं किया जाता)।",
            amountInr = 0.0,
            requestedBy = "SUPREME_AI_TREASURY"
        )
        audit(
            actor = "TREASURY_GUARD",
            category = "ACCOUNT_CHANGE_REQUESTED",
            amountInr = 0.0,
            summary = "Queued OWNER_APPROVAL_REQUIRED gate ${gate.gateId} for financial account change to '${newAccountLabel.take(40)}'. Current account unchanged until Owner approves.",
            severity = "CRITICAL"
        )
        return Result.success(gate.gateId)
    }

    /**
     * Prepares an honest budget recommendation for one of the 8 approved Studio Wallet purposes,
     * strictly bounded by the 10% Studio Operating Wallet (never borrows from Owner's 90% share).
     */
    suspend fun buildStudioWalletBudgetRecommendation(
        purpose: M68StudioWalletPurpose,
        proposedAmountInr: Double,
        justification: String
    ): M68StudioWalletBudgetRecommendation {
        val snap = computeTreasurySnapshot()
        val available = snap.studioWalletAvailableBalanceInr
        val status: String
        val reason: String
        when {
            proposedAmountInr <= 0.0 -> {
                status = "REJECTED_INVALID_AMOUNT"
                reason = "Proposed budget must be strictly positive."
            }
            available <= 0.0 || proposedAmountInr > available -> {
                status = "DEFERRED_INSUFFICIENT_STUDIO_WALLET"
                reason = "Studio 10% Operating Wallet available INR ${fmt(available)} is insufficient for INR ${fmt(proposedAmountInr)}. Owner 90% share cannot be spent by Studio."
            }
            !snap.mandateActive || snap.emergencySuspended -> {
                status = "OWNER_APPROVAL_REQUIRED"
                reason = "Within 10% Studio Wallet (INR ${fmt(available)}), but mandate is inactive or suspended. Requires Owner approval."
            }
            else -> {
                status = "RECOMMENDED_WITHIN_STUDIO_WALLET"
                reason = "Eligible within 10% Studio Operating Wallet (INR ${fmt(available)} available; Owner 90% share remains untouched)."
            }
        }
        return M68StudioWalletBudgetRecommendation(
            purpose = purpose,
            proposedAmountInr = proposedAmountInr.coerceAtLeast(0.0),
            studioWalletAvailableInr = available,
            status = status,
            reason = reason,
            justification = justification.trim().take(240)
        )
    }

    /**
     * Transitions from ZERO_COST_CAP -> REVENUE_BASED_ACTIVE ONLY when verified payment account
     * and positive verified settled revenue exist. Never invents cash from sandbox or pending tests.
     */
    suspend fun activateRevenueBasedBudget(
        maxSingleTransactionInr: Double,
        dailySpendingLimitInr: Double,
        monthlySpendingLimitInr: Double,
        approvedMerchantsCsv: String? = null,
        approvedCategoriesCsv: String? = null,
        taxReservePercent: Double? = null,
        refundReservePercent: Double? = null,
        emergencyReservePercent: Double? = null,
        minEmergencyReserveFloorInr: Double? = null
    ): Result<M68TreasuryMandateEntity> {
        val current = ensureInitialized()
        if (!current.ownerVerifiedPaymentAccountConfigured) {
            audit("TREASURY_GUARD", "GOVERNANCE_BLOCK", 0.0, "Blocked Revenue-Based Budget activation: verified business payment account not configured.", "WARNING")
            return Result.failure(IllegalStateException("Configure Owner verified business payment account before activating Revenue-Based Budget."))
        }
        val snapshot = computeTreasurySnapshot()
        if (snapshot.settledNetRevenueInr <= 0.0 || snapshot.studioWallet10PercentInr <= 0.0) {
            audit("TREASURY_GUARD", "GOVERNANCE_BLOCK", 0.0, "Blocked Revenue-Based Budget activation: settled verified net revenue is INR 0.00 (pending/sandbox receipts do not qualify).", "WARNING")
            return Result.failure(IllegalStateException("Zero settled verified revenue: Revenue-Based Budget activates only after settled real revenue funds the 10% Studio Wallet."))
        }
        if (maxSingleTransactionInr <= 0.0 || dailySpendingLimitInr < maxSingleTransactionInr || monthlySpendingLimitInr < dailySpendingLimitInr) {
            return Result.failure(IllegalArgumentException("Mandate limits must satisfy 0 < single <= daily <= monthly."))
        }
        Phase47PaymentSecurityGuard.requireNoBankingCredentials(
            approvedMerchantsCsv.orEmpty(),
            approvedCategoriesCsv.orEmpty()
        ).onFailure { return Result.failure(it) }

        val now = clockMs()
        val updated = current.copy(
            budgetMode = "REVENUE_BASED_ACTIVE",
            mandateActive = true,
            emergencySpendingSuspended = false,
            maxSingleTransactionInr = maxSingleTransactionInr,
            dailySpendingLimitInr = dailySpendingLimitInr,
            monthlySpendingLimitInr = monthlySpendingLimitInr,
            taxReservePercent = (taxReservePercent ?: current.taxReservePercent).coerceIn(0.0, 60.0),
            refundReservePercent = (refundReservePercent ?: current.refundReservePercent).coerceIn(0.0, 30.0),
            emergencyReservePercent = (emergencyReservePercent ?: current.emergencyReservePercent).coerceIn(0.0, 50.0),
            minEmergencyReserveFloorInr = (minEmergencyReserveFloorInr ?: current.minEmergencyReserveFloorInr).coerceAtLeast(0.0),
            approvedMerchantsCsv = approvedMerchantsCsv?.takeIf { it.isNotBlank() } ?: current.approvedMerchantsCsv,
            approvedCategoriesCsv = approvedCategoriesCsv?.takeIf { it.isNotBlank() } ?: current.approvedCategoriesCsv,
            revokedAtEpochMs = null,
            updatedAt = now
        )
        treasuryDao.upsertMandate(updated)
        firestoreSync.syncTreasuryMandate(updated)
        phase47Engine.setMonthlyBudgetLimit(monthlySpendingLimitInr)
        evaluateBusinessExpansionOpportunitiesInternal(now, writeAudit = false)

        audit(
            actor = "OWNER_BIKASH_NAIK",
            category = "MANDATE_CHANGE",
            amountInr = monthlySpendingLimitInr,
            summary = "Activated REVENUE_BASED_ACTIVE budget (Single INR ${fmt(maxSingleTransactionInr)}, Daily INR ${fmt(dailySpendingLimitInr)}, Monthly INR ${fmt(monthlySpendingLimitInr)}).",
            severity = "INFO"
        )
        return Result.success(updated)
    }

    suspend fun revokeOwnerMandate(reason: String = "Owner invoked immediate mandate revocation"): M68TreasuryMandateEntity {
        val current = ensureInitialized()
        val now = clockMs()
        val updated = current.copy(
            budgetMode = "ZERO_COST_CAP",
            mandateActive = false,
            revokedAtEpochMs = now,
            updatedAt = now
        )
        treasuryDao.upsertMandate(updated)
        firestoreSync.syncTreasuryMandate(updated)
        phase47Engine.setMonthlyBudgetLimit(0.0)
        audit(
            actor = "OWNER_BIKASH_NAIK",
            category = "MANDATE_CHANGE",
            amountInr = 0.0,
            summary = "MANDATE REVOKED: Reverted to ZERO_COST_CAP (INR 0.00 spendable). Reason: ${reason.take(200)}",
            severity = "CRITICAL"
        )
        return updated
    }

    suspend fun setEmergencySpendingSuspended(suspended: Boolean, reason: String = ""): M68TreasuryMandateEntity {
        val current = ensureInitialized()
        val now = clockMs()
        val updated = current.copy(
            emergencySpendingSuspended = suspended,
            updatedAt = now
        )
        treasuryDao.upsertMandate(updated)
        firestoreSync.syncTreasuryMandate(updated)
        phase47Engine.setEmergencyPaymentStop(suspended)
        audit(
            actor = "OWNER_BIKASH_NAIK",
            category = "MANDATE_CHANGE",
            amountInr = 0.0,
            summary = if (suspended) {
                "EMERGENCY SPENDING SUSPENSION activated. ${reason.take(150)}"
            } else {
                "Emergency Spending Suspension cleared by Owner."
            },
            severity = if (suspended) "CRITICAL" else "INFO"
        )
        return updated
    }

    suspend fun toggleMerchantAuthorization(vendorId: String, allow: Boolean): Result<M68TreasuryMandateEntity> {
        val current = ensureInitialized()
        val cleanId = vendorId.trim().lowercase()
        if (cleanId.isBlank()) {
            return Result.failure(IllegalArgumentException("Vendor ID cannot be blank."))
        }
        Phase47PaymentSecurityGuard.requireNoBankingCredentials(cleanId).onFailure { return Result.failure(it) }
        val merchants = current.approvedMerchantsCsv.split(",")
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toMutableSet()
        if (allow) merchants.add(cleanId) else merchants.remove(cleanId)
        val updated = current.copy(
            approvedMerchantsCsv = merchants.sorted().joinToString(","),
            updatedAt = clockMs()
        )
        treasuryDao.upsertMandate(updated)
        firestoreSync.syncTreasuryMandate(updated)
        audit(
            actor = "OWNER_BIKASH_NAIK",
            category = "MANDATE_CHANGE",
            amountInr = 0.0,
            summary = "${if (allow) "Authorized" else "Revoked"} approved vendor '$cleanId'.",
            severity = if (allow) "INFO" else "WARNING"
        )
        return Result.success(updated)
    }

    /**
     * Evaluates candidate vendor quotes, enforces financial governance prohibitions & reserve protection,
     * and auto-executes ONLY when provider auto-auth + limits + reserves + invoice + confirmation pass.
     */
    suspend fun evaluateAndExecuteProcurement(
        idempotencyKey: String,
        title: String,
        category: M68ProcurementCategory,
        quotes: List<VendorQuoteOption>,
        quantity: Int = 1,
        invoiceRef: String = "",
        invoiceVerified: Boolean = false,
        paymentProviderId: String = "",
        paymentConfirmationRef: String = "",
        explicitIntentFlags: Set<String> = emptySet()
    ): Result<M68ProcurementOrderEntity> {
        val mandate = ensureInitialized()
        if (idempotencyKey.isBlank() || title.isBlank()) {
            return Result.failure(IllegalArgumentException("Idempotency key and procurement title are required."))
        }
        if (quantity <= 0) {
            return Result.failure(IllegalArgumentException("Quantity must be positive."))
        }
        treasuryDao.getProcurementByIdempotencyKey(idempotencyKey)?.let { existing ->
            return Result.failure(IllegalStateException("Duplicate procurement idempotencyKey=$idempotencyKey (${existing.procurementId})."))
        }

        val now = clockMs()
        val existingOrders = treasuryDao.getProcurements()
        val comparison = Module68VendorComparator.compareQuotes(
            categoryCode = category.code,
            title = title,
            quotes = quotes,
            existingProcurements = existingOrders,
            nowMs = now
        ).getOrElse { return Result.failure(it) }

        val bestQuote = comparison.bestOption.quote
        val totalAmount = ((bestQuote.priceInr * quantity) * 100.0).roundToLong() / 100.0
        val snapshot = computeTreasurySnapshot()

        val dayCutoff = now - M68ReportPeriod.DAILY.windowMillis
        val monthCutoff = now - M68ReportPeriod.MONTHLY.windowMillis
        val executed = existingOrders.filter { it.executionStatus == "EXECUTED_AUTONOMOUSLY" }
        val spentToday = executed.filter { (it.executedAt ?: it.createdAt) >= dayCutoff }
            .sumOf { (it.totalAmountInr - it.refundAmountInr).coerceAtLeast(0.0) }
        val spentMonth = executed.filter { (it.executedAt ?: it.createdAt) >= monthCutoff }
            .sumOf { (it.totalAmountInr - it.refundAmountInr).coerceAtLeast(0.0) }
        val historicalAvg = executed
            .filter { it.categoryCode == category.code }
            .takeIf { it.isNotEmpty() }
            ?.map { it.totalAmountInr }
            ?.average()

        val eval = Module68GovernanceGuard.evaluateProcurement(
            mandate = mandate,
            availableSpendableBalanceInr = snapshot.availableSpendableBalanceInr,
            spentTodayInr = spentToday,
            spentMonthInr = spentMonth,
            categoryCode = category.code,
            title = title,
            vendorId = bestQuote.vendorId,
            vendorName = bestQuote.vendorName,
            amountInr = totalAmount,
            licensingClear = bestQuote.licensingClear,
            invoiceRef = invoiceRef,
            invoiceVerified = invoiceVerified,
            paymentProviderId = paymentProviderId,
            paymentConfirmationRef = paymentConfirmationRef,
            duplicateSuspected = comparison.duplicateServiceSuspected,
            historicalCategoryAvgInr = historicalAvg,
            explicitIntentFlags = explicitIntentFlags
        )

        var ownerGateId: String? = null
        val executionStatus = when (eval.outcome) {
            GovernanceOutcome.ALLOW_AUTONOMOUS -> "EXECUTED_AUTONOMOUSLY"
            GovernanceOutcome.REQUIRE_OWNER_APPROVAL -> {
                val gate = phase47Engine.requestOwnerFinancialApproval(
                    actionCategory = eval.ownerTriggerCategory,
                    title = "Procurement Approval: $title (${bestQuote.vendorName})",
                    hindiExplanation = "${eval.reason} | विक्रेता: ${bestQuote.vendorName} | राशि: INR ${fmt(totalAmount)}",
                    amountInr = totalAmount,
                    requestedBy = "SUPREME_AI_TREASURY"
                )
                ownerGateId = gate.gateId
                "OWNER_APPROVAL_REQUIRED"
            }
            GovernanceOutcome.HARD_BLOCK_POLICY_VIOLATION -> "BLOCKED_POLICY_VIOLATION"
            GovernanceOutcome.BLOCK_INSUFFICIENT_FUNDS -> "BLOCKED_INSUFFICIENT_FUNDS"
            GovernanceOutcome.BLOCK_EMERGENCY_SUSPENDED -> "EMERGENCY_SUSPENDED"
        }

        val order = M68ProcurementOrderEntity(
            procurementId = "proc68_${UUID.randomUUID().toString().take(8)}",
            idempotencyKey = idempotencyKey,
            title = title.trim().take(140),
            categoryCode = category.code,
            selectedVendorId = bestQuote.vendorId,
            selectedVendorName = bestQuote.vendorName,
            vendorComparisonJson = comparison.comparisonJson,
            unitPriceInr = bestQuote.priceInr,
            quantity = quantity,
            totalAmountInr = totalAmount,
            expectedValueScore = comparison.bestOption.weightedScore,
            isDuplicateServiceSuspected = comparison.duplicateServiceSuspected,
            suspiciousFlagged = eval.suspiciousFlagged,
            suspiciousReason = eval.suspiciousReason.ifBlank { comparison.duplicateReason },
            invoiceRef = invoiceRef.take(80),
            invoiceVerified = invoiceVerified,
            paymentProviderId = paymentProviderId.take(60),
            paymentConfirmationRef = paymentConfirmationRef.take(80),
            refundStatus = "NONE",
            refundAmountInr = 0.0,
            executionStatus = executionStatus,
            governanceDecisionReason = eval.reason,
            ownerGateId = ownerGateId,
            createdAt = now,
            executedAt = if (executionStatus == "EXECUTED_AUTONOMOUSLY") now else null
        )

        treasuryDao.insertProcurementStrict(order)
        firestoreSync.syncTreasuryProcurement(order)

        if (executionStatus == "EXECUTED_AUTONOMOUSLY") {
            val ledgerEntry = Phase47FinancialLedgerEntity(
                entryId = "lexp68_${UUID.randomUUID().toString().take(8)}",
                idempotencyKey = "m68_proc_${order.procurementId}",
                ledgerType = "EXPENSE",
                revenueOrExpenseChannel = category.code,
                gatewayId = paymentProviderId.ifBlank { "treasury_autonomous" },
                grossAmountInr = totalAmount,
                gatewayFeeInr = 0.0,
                netAmountInr = totalAmount,
                currencyCode = "INR",
                invoiceNumber = invoiceRef,
                settlementStatus = "SETTLED_VERIFIED",
                isSandboxOrSimulated = false,
                isVerifiedActual = true,
                fraudFlagged = eval.suspiciousFlagged,
                taxComplianceNote = "Verified business procurement invoice $invoiceRef (${bestQuote.vendorName}).",
                description = "Autonomous procurement: ${order.title} (${bestQuote.vendorName}, pay ref $paymentConfirmationRef).",
                createdAt = now
            )
            ledgerDao.insertStrict(ledgerEntry)
            firestoreSync.syncLedgerEntry(ledgerEntry)
            syncPhase47ControlMetrics(now)
            evaluateBusinessExpansionOpportunitiesInternal(now, writeAudit = false)
        }

        audit(
            actor = if (executionStatus == "EXECUTED_AUTONOMOUSLY") "SUPREME_AI_TREASURY" else "TREASURY_GUARD",
            category = if (executionStatus == "EXECUTED_AUTONOMOUSLY") "PROCUREMENT" else "GOVERNANCE_BLOCK",
            amountInr = totalAmount,
            summary = "Procurement '${order.title}' -> $executionStatus (Vendor: ${order.selectedVendorName}, INR ${fmt(totalAmount)}). ${eval.reason}",
            severity = when (executionStatus) {
                "EXECUTED_AUTONOMOUSLY" -> "INFO"
                "BLOCKED_POLICY_VIOLATION", "EMERGENCY_SUSPENDED" -> "CRITICAL"
                else -> "WARNING"
            }
        )
        return Result.success(order)
    }

    suspend fun trackProcurementRefund(
        procurementId: String,
        refundAmountInr: Double,
        refundConfirmationRef: String,
        reason: String
    ): Result<M68ProcurementOrderEntity> {
        ensureInitialized()
        val order = treasuryDao.getProcurementById(procurementId)
            ?: return Result.failure(IllegalArgumentException("Procurement order not found: $procurementId"))
        if (order.executionStatus != "EXECUTED_AUTONOMOUSLY") {
            return Result.failure(IllegalStateException("Only executed procurements can be refunded."))
        }
        val maxRefundable = (order.totalAmountInr - order.refundAmountInr).coerceAtLeast(0.0)
        if (refundAmountInr <= 0.0 || refundAmountInr > maxRefundable) {
            return Result.failure(IllegalArgumentException("Refund must be between 0.01 and INR ${fmt(maxRefundable)}."))
        }
        Phase47PaymentSecurityGuard.requireNoBankingCredentials(refundConfirmationRef, reason)
            .onFailure { return Result.failure(it) }

        val now = clockMs()
        val updated = order.copy(
            refundStatus = "REFUNDED",
            refundAmountInr = ((order.refundAmountInr + refundAmountInr) * 100.0).roundToLong() / 100.0
        )
        treasuryDao.upsertProcurement(updated)
        firestoreSync.syncTreasuryProcurement(updated)
        audit(
            actor = "SUPREME_AI_TREASURY",
            category = "PROCUREMENT",
            amountInr = refundAmountInr,
            summary = "Tracked vendor refund INR ${fmt(refundAmountInr)} for '${order.title}' (Ref: ${refundConfirmationRef.take(40)}).",
            severity = "INFO"
        )
        syncPhase47ControlMetrics(now)
        return Result.success(updated)
    }

    /**
     * Evaluates all 10 strategic business expansion areas against eligible surplus, necessity, expected benefit,
     * risk, and explicit lawful 18+ compliance checks for MISS U TOO X.
     */
    suspend fun evaluateBusinessExpansionOpportunities(
        missUTooX18PlusLawfulVerified: Boolean = true
    ): List<M68ExpansionProposalEntity> {
        ensureInitialized()
        return evaluateBusinessExpansionOpportunitiesInternal(
            now = clockMs(),
            writeAudit = true,
            missUTooX18PlusLawfulVerified = missUTooX18PlusLawfulVerified
        )
    }

    /**
     * Records verified actual revenue attributed to an expansion area to compute honest measured ROI%
     * (never fabricates ROI when measured revenue is zero).
     */
    suspend fun recordExpansionMeasuredReturn(
        area: M68ExpansionArea,
        measuredRevenueInr: Double
    ): Result<M68ExpansionProposalEntity> {
        ensureInitialized()
        if (measuredRevenueInr < 0.0) {
            return Result.failure(IllegalArgumentException("Measured revenue cannot be negative."))
        }
        val proposal = treasuryDao.getExpansionByArea(area.code)
            ?: return Result.failure(IllegalStateException("Proposal not found for ${area.code}"))
        val roiPercent = if (proposal.proposedInvestmentInr > 0.0 && measuredRevenueInr > 0.0) {
            (((measuredRevenueInr - proposal.proposedInvestmentInr) / proposal.proposedInvestmentInr) * 100.0 * 10.0).roundToLong() / 10.0
        } else {
            null
        }
        val updated = proposal.copy(
            measuredActualRevenueInr = measuredRevenueInr,
            measuredActualRoiPercent = roiPercent,
            updatedAt = clockMs()
        )
        treasuryDao.upsertExpansionProposal(updated)
        firestoreSync.syncTreasuryExpansion(updated)
        audit(
            actor = "SUPREME_AI_TREASURY",
            category = "EXPANSION",
            amountInr = measuredRevenueInr,
            summary = "Updated measured revenue for ${area.displayName}: INR ${fmt(measuredRevenueInr)} (ROI=${roiPercent?.let { "$it%" } ?: "N/A"}).",
            severity = "INFO"
        )
        return Result.success(updated)
    }

    suspend fun generateFinancialReport(period: M68ReportPeriod): String {
        val snap = computeTreasurySnapshot()
        val breakdown = when (period) {
            M68ReportPeriod.DAILY -> snap.dailyReport
            M68ReportPeriod.WEEKLY -> snap.weeklyReport
            M68ReportPeriod.MONTHLY -> snap.monthlyReport
        }
        val now = clockMs()
        val report = buildString {
            appendLine("BIKASH AI STUDIO — ${period.label} Treasury Report (${snap.budgetMode})")
            appendLine("Gross Verified Revenue: INR ${fmt(breakdown.grossVerifiedRevenueInr)} | Gateway Fees: INR ${fmt(snap.gatewayFeesInr)} | Net Verified Revenue: INR ${fmt(breakdown.netVerifiedRevenueInr)}")
            appendLine("Pre-Split Deductions -> Refunds: INR ${fmt(snap.refundsIssuedInr)} | Liabilities: INR ${fmt(snap.liabilitiesInr)} | Tax Reserve: INR ${fmt(snap.taxReserveInr)} | Refund Reserve: INR ${fmt(snap.refundReserveInr)}")
            appendLine("Net Distributable Revenue: INR ${fmt(snap.netDistributableRevenueInr)}")
            appendLine("90% Owner Share: INR ${fmt(snap.ownerShare90PercentInr)} | Owner Paid Out: INR ${fmt(snap.ownerPaidOutInr)} | Owner Available Balance: INR ${fmt(snap.ownerAvailableBalanceInr)}")
            appendLine("10% Studio Operating Wallet: INR ${fmt(snap.studioWallet10PercentInr)} | Operating Expenses: INR ${fmt(breakdown.operatingExpensesInr)} | Studio Emergency Buffer: INR ${fmt(snap.emergencyReserveInr)} | Studio Wallet Available: INR ${fmt(snap.studioWalletAvailableBalanceInr)}")
            appendLine("Available Spendable Balance (Capped to 10% Studio Wallet): INR ${fmt(snap.availableSpendableBalanceInr)} | Eligible Growth Surplus: INR ${fmt(snap.eligibleReinvestmentSurplusInr)}")
            appendLine("Period Profit: INR ${fmt(breakdown.profitInr)} | Pending/Unsettled Excluded: INR ${fmt(snap.pendingSettlementExcludedInr)} | Sandbox Test Excluded: INR ${fmt(breakdown.sandboxExcludedRevenueInr)} | Suspicious Alerts: ${snap.suspiciousFlaggedCount}")
            append("Real Banking Integration: ${snap.bankingIntegrationStatus} (realBankTransferEnabled=${snap.realBankTransferEnabled})")
        }
        audit(
            actor = "SUPREME_AI_TREASURY",
            category = "FINANCIAL_REPORT",
            amountInr = breakdown.netVerifiedRevenueInr,
            summary = "${period.label} 90/10 report generated. Net Distributable INR ${fmt(snap.netDistributableRevenueInr)}, Owner 90% INR ${fmt(snap.ownerShare90PercentInr)}, Studio 10% INR ${fmt(snap.studioWallet10PercentInr)}.",
            severity = "INFO"
        )
        centralCeoAuditDao.insert(
            AiCeoAuditLogEntity(
                logId = "ceotrs68_${UUID.randomUUID().toString().take(8)}",
                actor = "SUPREME_AI_TREASURY_M68",
                departmentId = "dept_ai_finance",
                actionType = "REPORT_GENERATED",
                summary = "${period.label} Treasury P&L Report Dispatched",
                details = report,
                severity = "INFO",
                createdAt = now
            )
        )
        return report
    }

    private suspend fun evaluateBusinessExpansionOpportunitiesInternal(
        now: Long,
        writeAudit: Boolean,
        missUTooX18PlusLawfulVerified: Boolean = true
    ): List<M68ExpansionProposalEntity> {
        val mandate = treasuryDao.getPrimaryMandate() ?: M68TreasuryMandateEntity(updatedAt = now)
        val snap = Module68BudgetCalculator.computeSnapshot(
            mandate = mandate,
            ledgerEntries = ledgerDao.getAll(),
            procurements = treasuryDao.getProcurements(),
            nowMs = now
        )
        val existingByArea = treasuryDao.getExpansionProposals().associateBy { it.areaCode }
        val proposals = M68ExpansionArea.entries.map { area ->
            val prev = existingByArea[area.code]
            val proposedInvestment = defaultProposedInvestmentInr(area)
            val estimatedAnnual = (proposedInvestment * 1.45).roundToLong().toDouble()
            val lawful = if (area.requiresAdultComplianceCheck) missUTooX18PlusLawfulVerified else true
            val affordable = snap.mandateActive &&
                !snap.emergencySuspended &&
                snap.eligibleReinvestmentSurplusInr >= proposedInvestment
            val status = when {
                !lawful -> "REJECTED"
                !affordable -> "DEFERRED_INSUFFICIENT_FUNDS"
                area.requiresAdultComplianceCheck || proposedInvestment > mandate.maxSingleTransactionInr -> "OWNER_APPROVAL_REQUIRED"
                else -> "RECOMMENDED_WITHIN_SURPLUS"
            }
            M68ExpansionProposalEntity(
                proposalId = prev?.proposalId ?: "exp68_${area.code.lowercase()}",
                areaCode = area.code,
                title = area.displayName,
                rationale = expansionRationale(area),
                proposedInvestmentInr = proposedInvestment,
                necessityScore = area.defaultNecessityScore,
                affordabilityPassed = affordable,
                expectedBenefitSummary = "Projected infrastructure/distribution lift (Measured actual revenue reported separately; zero fabricated ROI).",
                estimatedAnnualReturnInr = estimatedAnnual,
                measuredActualRevenueInr = prev?.measuredActualRevenueInr ?: 0.0,
                measuredActualRoiPercent = prev?.measuredActualRoiPercent,
                riskLevel = area.defaultRiskLevel,
                lawfulness18PlusVerified = lawful,
                decisionStatus = status,
                updatedAt = now
            )
        }
        treasuryDao.upsertExpansionProposals(proposals)
        proposals.forEach { firestoreSync.syncTreasuryExpansion(it) }
        if (writeAudit) {
            audit(
                actor = "SUPREME_AI_TREASURY",
                category = "EXPANSION",
                amountInr = snap.eligibleReinvestmentSurplusInr,
                summary = "Evaluated all 10 strategic expansion areas against surplus INR ${fmt(snap.eligibleReinvestmentSurplusInr)}. Recommended=${proposals.count { it.decisionStatus == "RECOMMENDED_WITHIN_SURPLUS" }}.",
                severity = "INFO"
            )
        }
        return proposals
    }

    private suspend fun syncPhase47ControlMetrics(now: Long) {
        val current = controlDao.getPrimary() ?: Phase47FinanceControlEntity()
        val snap = Module68BudgetCalculator.computeSnapshot(
            mandate = treasuryDao.getPrimaryMandate() ?: M68TreasuryMandateEntity(updatedAt = now),
            ledgerEntries = ledgerDao.getAll(),
            procurements = treasuryDao.getProcurements(),
            nowMs = now
        )
        val updated = current.copy(
            verifiedActualRevenueInr = snap.verifiedTotalRevenueInr,
            verifiedActualExpensesInr = snap.operatingExpensesInr,
            updatedAt = now
        )
        controlDao.upsert(updated)
        firestoreSync.syncControl(updated)
    }

    private suspend fun audit(actor: String, category: String, amountInr: Double, summary: String, severity: String) {
        val log = M68TreasuryAuditEntity(
            auditId = "taud68_${UUID.randomUUID().toString().take(8)}",
            actor = actor,
            eventCategory = category,
            amountInr = amountInr.coerceAtLeast(0.0),
            summary = summary,
            severity = severity,
            createdAt = clockMs()
        )
        treasuryDao.insertAuditLog(log)
        firestoreSync.syncTreasuryAuditLog(log)

        // Bridge concise critical/high-visibility events to Phase 47 finance audit log too
        db.phase47FinanceAuditLogDao().insert(
            Phase47FinanceAuditLogEntity(
                auditId = "aud47_${log.auditId}",
                actor = actor,
                category = if (category == "GOVERNANCE_BLOCK") "BUDGET_GUARD" else "AI_CEO_COMMS",
                summary = summary.take(900),
                severity = severity,
                createdAt = log.createdAt
            )
        )
    }

    private fun defaultProposedInvestmentInr(area: M68ExpansionArea): Double = when (area) {
        M68ExpansionArea.GPU_INFRASTRUCTURE -> 4_000.0
        M68ExpansionArea.AI_VIDEO_GENERATION -> 3_000.0
        M68ExpansionArea.AI_MOVIE_PRODUCTION -> 2_500.0
        M68ExpansionArea.PAABXSTREEM -> 2_000.0
        M68ExpansionArea.GLOBAL_OTT_DISTRIBUTION -> 3_500.0
        M68ExpansionArea.MISS_U_TOO_X_18_PLUS -> 2_500.0
        M68ExpansionArea.MUSIC_PRODUCTION -> 1_500.0
        M68ExpansionArea.GLOBAL_MARKETING -> 2_000.0
        M68ExpansionArea.SOFTWARE_DEVELOPMENT -> 1_800.0
        M68ExpansionArea.TECHNOLOGY_PARTNERSHIPS -> 1_500.0
    }

    private fun expansionRationale(area: M68ExpansionArea): String = when (area) {
        M68ExpansionArea.AI_MOVIE_PRODUCTION -> "Expand scene orchestration, character continuity, and multilingual voice rendering capacity."
        M68ExpansionArea.GLOBAL_OTT_DISTRIBUTION -> "Scale HLS/DASH ABR packaging, multi-region edge caching, and localized catalog indexing."
        M68ExpansionArea.PAABXSTREEM -> "Strengthen PaAbXstreem playback reliability, adaptive bitrate tiers, and subscription retention."
        M68ExpansionArea.MISS_U_TOO_X_18_PLUS -> "Strictly isolated, lawful 18+ consensual glamour/romance division gated by age verification and Owner approval."
        M68ExpansionArea.AI_VIDEO_GENERATION -> "Dedicated inference slots for Flux/LTX-Video/Wan adapters to boost scene quality."
        M68ExpansionArea.GPU_INFRASTRUCTURE -> "Right-sized cloud GPU workers with auto-shutdown and cost-spike protection."
        M68ExpansionArea.MUSIC_PRODUCTION -> "Expand soundtrack synthesis, stems mastering, and regional audio mixes."
        M68ExpansionArea.GLOBAL_MARKETING -> "Data-verified release campaigns after organic attribution and ROI verification."
        M68ExpansionArea.SOFTWARE_DEVELOPMENT -> "Automated CI/testing hardware, static analysis, and rendering pipeline speedups."
        M68ExpansionArea.TECHNOLOGY_PARTNERSHIPS -> "Authorized cloud grant onboarding, CDN alliances, and content distribution agreements."
    }

    private fun fmt(v: Double): String = "%.2f".format(v)

    companion object {
        const val PRIMARY_MANDATE_ID = "m68_mandate_primary"
    }
}
