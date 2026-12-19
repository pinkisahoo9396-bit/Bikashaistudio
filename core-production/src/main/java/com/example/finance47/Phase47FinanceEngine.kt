package com.example.finance47

import android.content.Context
import com.example.data.local.AiCeoAuditLogEntity
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.Phase47BankSettlementProfileEntity
import com.example.data.local.Phase47FinanceApprovalGateEntity
import com.example.data.local.Phase47FinanceAuditLogEntity
import com.example.data.local.Phase47FinanceControlEntity
import com.example.data.local.Phase47FinancialLedgerEntity
import com.example.data.local.Phase47PaymentGatewayEntity
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/**
 * Phases 46 & 47 Unified Supreme AI Finance CEO, Payment Collection,
 * Bank Settlement Status & Business Accounting Engine.
 */
class Phase47FinanceEngine(
    private val db: CinemaAppDatabase,
    context: Context? = null
) {
    private val gatewayDao = db.phase47PaymentGatewayDao()
    private val bankDao = db.phase47BankSettlementProfileDao()
    private val ledgerDao = db.phase47FinancialLedgerDao()
    private val gateDao = db.phase47FinanceApprovalGateDao()
    private val controlDao = db.phase47FinanceControlDao()
    private val auditDao = db.phase47FinanceAuditLogDao()
    private val centralCeoAuditDao = db.aiCeoAuditLogDao()
    private val firestoreSync = Finance47FirestoreSync(context)

    fun observeGateways(): Flow<List<Phase47PaymentGatewayEntity>> = gatewayDao.observeAll()
    fun observeBankProfile(): Flow<Phase47BankSettlementProfileEntity?> = bankDao.observePrimary()
    fun observeLedger(): Flow<List<Phase47FinancialLedgerEntity>> = ledgerDao.observeAll()
    fun observeApprovalGates(): Flow<List<Phase47FinanceApprovalGateEntity>> = gateDao.observeAll()
    fun observeControl(): Flow<Phase47FinanceControlEntity?> = controlDao.observePrimary()
    fun observeAuditLogs(): Flow<List<Phase47FinanceAuditLogEntity>> = auditDao.observeRecent()

    suspend fun ensureInitialized(): Phase47FinanceControlEntity {
        val now = System.currentTimeMillis()
        if (bankDao.getPrimary() == null) {
            bankDao.upsert(Phase47BankSettlementProfileEntity(updatedAt = now))
        }
        if (gatewayDao.getAll().isEmpty()) {
            val defaults = buildInitialGateways(now)
            gatewayDao.upsertAll(defaults)
        }
        if (controlDao.getPrimary() == null) {
            val initial = Phase47FinanceControlEntity(
                configId = PRIMARY_CONFIG_ID,
                monthlyBudgetLimitInr = 0.0,
                largeRefundApprovalThresholdInr = 500.0,
                nonEssentialSpendingPaused = true,
                emergencyPaymentStopActive = false,
                verifiedActualRevenueInr = 0.0,
                verifiedActualExpensesInr = 0.0,
                projectedMonthlyRevenueInr = 0.0,
                sandboxTestCollectedInr = 0.0,
                sandboxTestSettledInr = 0.0,
                lastDailyFinanceReport = "Verified Revenue: INR 0.00 | Verified Expenses: INR 0.00 | Bank: BANK_NOT_CONNECTED | Gateways: PAYMENT_GATEWAY_NOT_CONNECTED (Sandbox adapters ready).",
                lastAiCeoDispatchSummary = "Ready to dispatch Finance CEO brief to central BIKASH AI CEO.",
                updatedAt = now
            )
            controlDao.upsert(initial)
            firestoreSync.syncControl(initial)
            audit(
                actor = "AI_FINANCE_CEO",
                category = "AI_CEO_COMMS",
                summary = "Initialized Phases 46-47 Finance CEO Engine. Verified Revenue: INR 0.00. Bank & Production Gateways honestly marked NOT CONNECTED.",
                severity = "INFO"
            )
        }
        return controlDao.getPrimary()!!
    }

    /**
     * Processes a cryptographically verified SANDBOX payment webhook (Razorpay / Cashfree / etc.).
     * Never processes real customer money in sandbox; enforces replay protection, duplicate idempotency,
     * fraud checks, gateway fee accounting, and invoice generation.
     */
    suspend fun processSandboxPaymentWebhook(
        gatewayId: String,
        idempotencyKey: String,
        revenueChannel: String,
        grossAmountInr: Double,
        rawPayload: String,
        timestampSeconds: Long,
        providedSignature: String,
        ephemeralSandboxSecret: String,
        isPaymentFailed: Boolean = false,
        nowSeconds: Long = System.currentTimeMillis() / 1000L
    ): Result<Phase47FinancialLedgerEntity> {
        val control = ensureInitialized()
        if (control.emergencyPaymentStopActive) {
            return Result.failure(IllegalStateException("EMERGENCY PAYMENT STOP active. All payment processing halted."))
        }
        if (grossAmountInr <= 0.0) {
            return Result.failure(IllegalArgumentException("Payment amount must be positive."))
        }
        if (idempotencyKey.isBlank()) {
            return Result.failure(IllegalArgumentException("Idempotency key is required to prevent duplicate payments."))
        }

        // 1. Cryptographic signature & replay window check + banking secret blocker
        Phase47PaymentSecurityGuard.verifySandboxWebhookSignature(
            gatewayId = gatewayId,
            rawPayload = rawPayload,
            timestampSeconds = timestampSeconds,
            providedSignature = providedSignature,
            ephemeralTestSecret = ephemeralSandboxSecret,
            nowSeconds = nowSeconds
        ).onFailure { err ->
            audit("WEBHOOK_GUARD", "WEBHOOK_SECURITY", "Rejected webhook ($gatewayId / $idempotencyKey): ${err.message}", "CRITICAL")
            return Result.failure(err)
        }

        // 2. Duplicate webhook / duplicate payment protection
        val existing = ledgerDao.getByIdempotencyKey(idempotencyKey)
        if (existing != null) {
            audit(
                actor = "WEBHOOK_GUARD",
                category = "WEBHOOK_SECURITY",
                summary = "Duplicate webhook blocked (idempotencyKey=$idempotencyKey already recorded as ${existing.entryId}).",
                severity = "WARNING"
            )
            return Result.failure(IllegalStateException("Duplicate webhook ignored: idempotencyKey=$idempotencyKey already processed."))
        }

        // 3. Fraud anomaly flag check (e.g., unusually high single OTT ticket > INR 50,000)
        val fraudFlagged = grossAmountInr > 50_000.0
        val gatewayFeeInr = if (isPaymentFailed) 0.0 else ((grossAmountInr * 0.02) * 100.0).toInt() / 100.0
        val netAmountInr = if (isPaymentFailed) 0.0 else ((grossAmountInr - gatewayFeeInr) * 100.0).toInt() / 100.0
        val now = System.currentTimeMillis()
        val invoiceNo = "INV-SBX-${now.toString().takeLast(6)}-${UUID.randomUUID().toString().take(4).uppercase()}"

        val entry = Phase47FinancialLedgerEntity(
            entryId = "led47_${UUID.randomUUID().toString().take(8)}",
            idempotencyKey = idempotencyKey,
            ledgerType = if (isPaymentFailed) "FAILED_PAYMENT" else "INCOME",
            revenueOrExpenseChannel = revenueChannel,
            gatewayId = gatewayId,
            grossAmountInr = grossAmountInr,
            gatewayFeeInr = gatewayFeeInr,
            netAmountInr = netAmountInr,
            currencyCode = "INR",
            invoiceNumber = invoiceNo,
            settlementStatus = if (isPaymentFailed) "NOT_APPLICABLE" else "PENDING_SETTLEMENT",
            isSandboxOrSimulated = true,
            isVerifiedActual = false, // Sandbox tests NEVER inflate Verified Actual Revenue!
            fraudFlagged = fraudFlagged,
            taxComplianceNote = "SANDBOX TEST RECORD — Indian GST/Invoice template prepared (not a live tax filing).",
            description = if (isPaymentFailed) {
                "Sandbox failed payment captured via $gatewayId ($revenueChannel)."
            } else {
                "Sandbox payment verified via $gatewayId HMAC webhook ($revenueChannel). Pending provider T+2 settlement."
            },
            createdAt = now
        )
        ledgerDao.insertStrict(entry)
        firestoreSync.syncLedgerEntry(entry)

        // Mark gateway as SANDBOX_VERIFIED (never LIVE_AND_VERIFIED from sandbox!)
        gatewayDao.getById(gatewayId)?.let { gw ->
            if (gw.honestStatus == "PAYMENT_GATEWAY_NOT_CONNECTED" || gw.honestStatus == "CONFIGURATION_REQUIRED") {
                val updatedGw = gw.copy(
                    honestStatus = "SANDBOX_VERIFIED",
                    webhookEndpointConfigured = true,
                    updatedAt = now
                )
                gatewayDao.upsert(updatedGw)
                firestoreSync.syncGateway(updatedGw)
            }
        }

        recalculateControlAndDailyReport(now)
        audit(
            actor = "AI_FINANCE_CEO",
            category = "PAYMENT_SANDBOX",
            summary = "Processed ${entry.ledgerType} via $gatewayId (INR ${"%.2f".format(grossAmountInr)}, invoice $invoiceNo, fraudFlagged=$fraudFlagged). Verified Actual Revenue remains INR 0.00.",
            severity = if (fraudFlagged || isPaymentFailed) "WARNING" else "INFO"
        )
        return Result.success(entry)
    }

    /**
     * Reconciles a pending sandbox payment into SETTLED_SANDBOX (never claims real bank credit).
     */
    suspend fun reconcileSandboxSettlement(entryId: String): Result<Phase47FinancialLedgerEntity> {
        ensureInitialized()
        val entry = ledgerDao.getById(entryId)
            ?: return Result.failure(IllegalArgumentException("Ledger entry not found: $entryId"))
        if (entry.ledgerType != "INCOME") {
            return Result.failure(IllegalStateException("Only INCOME entries can be settled."))
        }
        val settled = entry.copy(settlementStatus = "SETTLED_SANDBOX")
        ledgerDao.upsert(settled)
        val now = System.currentTimeMillis()
        recalculateControlAndDailyReport(now)
        audit(
            actor = "AI_FINANCE_CEO",
            category = "SETTLEMENT",
            summary = "Reconciled sandbox settlement for ${entry.invoiceNumber} (Net INR ${"%.2f".format(entry.netAmountInr)}). Real bank account remains BANK_NOT_CONNECTED.",
            severity = "INFO"
        )
        return Result.success(settled)
    }

    /**
     * Processes refund requests. Any refund >= largeRefundApprovalThresholdInr is automatically queued for Owner Approval!
     */
    suspend fun requestRefund(
        originalEntryId: String,
        refundAmountInr: Double,
        reason: String
    ): Result<String> {
        val control = ensureInitialized()
        if (control.emergencyPaymentStopActive) {
            return Result.failure(IllegalStateException("Emergency Payment Stop active. Refunds paused."))
        }
        Phase47PaymentSecurityGuard.requireNoBankingCredentials(reason).onFailure { return Result.failure(it) }
        val original = ledgerDao.getById(originalEntryId)
            ?: return Result.failure(IllegalArgumentException("Original payment entry not found: $originalEntryId"))
        if (refundAmountInr <= 0.0 || refundAmountInr > original.grossAmountInr) {
            return Result.failure(IllegalArgumentException("Refund amount must be between 0.01 and ${original.grossAmountInr}."))
        }

        if (refundAmountInr >= control.largeRefundApprovalThresholdInr) {
            val gate = requestOwnerFinancialApproval(
                actionCategory = "LARGE_REFUND",
                title = "Large Refund Approval: INR ${"%.2f".format(refundAmountInr)} (${original.invoiceNumber})",
                hindiExplanation = "INR ${"%.2f".format(refundAmountInr)} का बड़ा रिफंड मालिक Bikash Kumar Naik की अनुमति के बिना प्रोसेस नहीं किया जाएगा।",
                amountInr = refundAmountInr,
                requestedBy = "AI_FINANCE_CEO"
            )
            return Result.success("OWNER_APPROVAL_REQUIRED:${gate.gateId}")
        }

        val now = System.currentTimeMillis()
        val refundEntry = Phase47FinancialLedgerEntity(
            entryId = "ref47_${UUID.randomUUID().toString().take(8)}",
            idempotencyKey = "refund_${original.entryId}_${now}",
            ledgerType = "REFUND",
            revenueOrExpenseChannel = original.revenueOrExpenseChannel,
            gatewayId = original.gatewayId,
            grossAmountInr = refundAmountInr,
            gatewayFeeInr = 0.0,
            netAmountInr = refundAmountInr,
            currencyCode = "INR",
            invoiceNumber = "CN-${original.invoiceNumber}",
            settlementStatus = "REFUNDED",
            isSandboxOrSimulated = original.isSandboxOrSimulated,
            isVerifiedActual = false,
            fraudFlagged = false,
            taxComplianceNote = "Credit note prepared for accounting reconciliation.",
            description = "Routine small refund (${reason.take(120)}) for ${original.invoiceNumber}.",
            createdAt = now
        )
        ledgerDao.insertStrict(refundEntry)
        recalculateControlAndDailyReport(now)
        audit("AI_FINANCE_CEO", "PAYMENT_SANDBOX", "Issued routine sandbox refund ${refundEntry.invoiceNumber} (INR ${"%.2f".format(refundAmountInr)}).", "INFO")
        return Result.success("REFUNDED:${refundEntry.entryId}")
    }

    /**
     * Updates Owner personal savings / merchant bank settlement onboarding status safely.
     * STRICTLY REJECTS any banking password, OTP, UPI PIN, debit card PIN, or CVV!
     */
    suspend fun updateBankOnboardingMetadata(
        maskedAccountHint: String,
        linkedGatewayId: String,
        accountType: String = "PERSONAL_SAVINGS_INDIVIDUAL"
    ): Result<Phase47BankSettlementProfileEntity> {
        ensureInitialized()
        Phase47PaymentSecurityGuard.requireNoBankingCredentials(maskedAccountHint, linkedGatewayId, accountType)
            .onFailure { err ->
                audit("BANK_SECURITY_GUARD", "WEBHOOK_SECURITY", "Blocked prohibited credential in bank onboarding metadata.", "CRITICAL")
                return Result.failure(err)
            }

        // Require explicit owner approval gate for settlement bank changes
        val gate = requestOwnerFinancialApproval(
            actionCategory = "SETTLEMENT_BANK_CHANGE",
            title = "Change Settlement Bank Profile ($accountType • $linkedGatewayId)",
            hindiExplanation = "बैंक सेटलमेंट खाते में बदलाव केवल आधिकारिक पेमेंट गेटवे डैशबोर्ड और मालिक Bikash Kumar Naik की पुष्टि से ही होगा। ऐप कभी पासवर्ड/PIN/OTP नहीं माँगता।",
            amountInr = 0.0,
            requestedBy = "AI_FINANCE_CEO"
        )
        val current = bankDao.getPrimary() ?: Phase47BankSettlementProfileEntity()
        val updated = current.copy(
            accountType = accountType,
            maskedAccountHint = maskedAccountHint.take(24),
            linkedGatewayId = linkedGatewayId,
            bankVerificationStatus = "ONBOARDING_PENDING",
            kycStatus = "PENDING_PROVIDER_KYC",
            availableCashBalanceLabel = "NOT AVAILABLE (Awaiting official provider KYC & Owner Approval ${gate.gateId})",
            updatedAt = System.currentTimeMillis()
        )
        bankDao.upsert(updated)
        return Result.success(updated)
    }

    /**
     * Records a planned expense or blocks/queues it for Owner Approval when budget cap is reached or action is restricted.
     */
    suspend fun evaluateExpenseOrPurchase(
        category: String,
        title: String,
        amountInr: Double,
        isEssential: Boolean = false
    ): Result<String> {
        val control = ensureInitialized()
        if (control.emergencyPaymentStopActive) {
            return Result.failure(IllegalStateException("Emergency Payment Stop active. Expense blocked."))
        }
        val restrictedCategories = setOf(
            "VENDOR_PAYMENT", "BANK_TRANSFER", "NEW_BENEFICIARY", "LOAN",
            "INVESTMENT", "FINANCIAL_COMMITMENT", "PAID_CLOUD_GPU_PURCHASE"
        )
        if (category in restrictedCategories || amountInr > control.monthlyBudgetLimitInr || (!isEssential && control.nonEssentialSpendingPaused)) {
            val gate = requestOwnerFinancialApproval(
                actionCategory = if (category in restrictedCategories) category else "FINANCIAL_COMMITMENT",
                title = title,
                hindiExplanation = "INR ${"%.2f".format(amountInr)} का खर्च ($category) बजट सीमा या सुरक्षा नियम के कारण रुका है — मालिक की अनुमति जरूरी है।",
                amountInr = amountInr,
                requestedBy = "AI_FINANCE_CEO"
            )
            return Result.success("OWNER_APPROVAL_REQUIRED:${gate.gateId}")
        }
        val now = System.currentTimeMillis()
        val entry = Phase47FinancialLedgerEntity(
            entryId = "exp47_${UUID.randomUUID().toString().take(8)}",
            idempotencyKey = "exp_${UUID.randomUUID().toString().take(10)}",
            ledgerType = "EXPENSE",
            revenueOrExpenseChannel = category,
            gatewayId = "internal_budget",
            grossAmountInr = amountInr,
            gatewayFeeInr = 0.0,
            netAmountInr = amountInr,
            currencyCode = "INR",
            invoiceNumber = "EXP-${now.toString().takeLast(6)}",
            settlementStatus = "NOT_APPLICABLE",
            isSandboxOrSimulated = true,
            isVerifiedActual = false,
            fraudFlagged = false,
            taxComplianceNote = "Planned internal expense record (non-disbursed).",
            description = title,
            createdAt = now
        )
        ledgerDao.insertStrict(entry)
        recalculateControlAndDailyReport(now)
        return Result.success("RECORDED:${entry.entryId}")
    }

    suspend fun requestOwnerFinancialApproval(
        actionCategory: String,
        title: String,
        hindiExplanation: String,
        amountInr: Double,
        requestedBy: String
    ): Phase47FinanceApprovalGateEntity {
        val gate = Phase47FinanceApprovalGateEntity(
            gateId = "fingate47_${UUID.randomUUID().toString().take(8)}",
            actionCategory = actionCategory,
            title = title,
            hindiExplanation = hindiExplanation,
            amountInr = amountInr.coerceAtLeast(0.0),
            requestedBy = requestedBy,
            status = "OWNER_APPROVAL_REQUIRED",
            ownerNote = null,
            createdAt = System.currentTimeMillis(),
            resolvedAt = null
        )
        gateDao.upsert(gate)
        audit(
            actor = requestedBy,
            category = "OWNER_APPROVAL",
            summary = "Queued Owner Approval Gate [${gate.actionCategory}]: ${gate.title} (INR ${"%.2f".format(gate.amountInr)}).",
            severity = "WARNING"
        )
        return gate
    }

    suspend fun resolveApprovalGate(gateId: String, approve: Boolean, ownerNote: String): Result<Phase47FinanceApprovalGateEntity> {
        ensureInitialized()
        Phase47PaymentSecurityGuard.requireNoBankingCredentials(ownerNote).onFailure { return Result.failure(it) }
        val gate = gateDao.getById(gateId)
            ?: return Result.failure(IllegalArgumentException("Approval gate not found: $gateId"))
        val resolved = gate.copy(
            status = if (approve) "APPROVED_BY_OWNER" else "REJECTED_BY_OWNER",
            ownerNote = ownerNote.take(300),
            resolvedAt = System.currentTimeMillis()
        )
        gateDao.upsert(resolved)
        audit(
            actor = "OWNER_BIKASH_NAIK",
            category = "OWNER_APPROVAL",
            summary = "Owner ${if (approve) "APPROVED" else "REJECTED"} [${gate.actionCategory}] ${gate.title}.",
            severity = "INFO"
        )
        return Result.success(resolved)
    }

    suspend fun setMonthlyBudgetLimit(limitInr: Double): Phase47FinanceControlEntity {
        val current = ensureInitialized()
        val updated = current.copy(
            monthlyBudgetLimitInr = limitInr.coerceAtLeast(0.0),
            updatedAt = System.currentTimeMillis()
        )
        controlDao.upsert(updated)
        firestoreSync.syncControl(updated)
        audit("OWNER_BIKASH_NAIK", "BUDGET_GUARD", "Updated Monthly Budget Limit to INR ${"%.2f".format(updated.monthlyBudgetLimitInr)}.", "INFO")
        return updated
    }

    suspend fun setEmergencyPaymentStop(active: Boolean): Phase47FinanceControlEntity {
        val current = ensureInitialized()
        val updated = current.copy(
            emergencyPaymentStopActive = active,
            nonEssentialSpendingPaused = if (active) true else current.nonEssentialSpendingPaused,
            updatedAt = System.currentTimeMillis()
        )
        controlDao.upsert(updated)
        firestoreSync.syncControl(updated)
        audit(
            actor = "OWNER_BIKASH_NAIK",
            category = "BUDGET_GUARD",
            summary = if (active) "EMERGENCY PAYMENT STOP activated by Owner Bikash Kumar Naik." else "Emergency Payment Stop lifted by Owner.",
            severity = if (active) "CRITICAL" else "INFO"
        )
        return updated
    }

    /**
     * Generates a transparent Daily Financial Report + Monthly P&L and dispatches it to central BIKASH AI CEO!
     */
    suspend fun generateDailyReportAndDispatchToAiCeo(): String {
        val now = System.currentTimeMillis()
        val control = recalculateControlAndDailyReport(now)
        val dispatchMsg = "Finance CEO Brief -> Central BIKASH AI CEO: Verified Revenue=INR ${"%.2f".format(control.verifiedActualRevenueInr)}, " +
            "Verified Expenses=INR ${"%.2f".format(control.verifiedActualExpensesInr)}, " +
            "Sandbox Collected=INR ${"%.2f".format(control.sandboxTestCollectedInr)}, " +
            "Pending Approvals=${gateDao.getAll().count { it.status == "OWNER_APPROVAL_REQUIRED" }}."

        val updated = control.copy(lastAiCeoDispatchSummary = dispatchMsg, updatedAt = now)
        controlDao.upsert(updated)
        firestoreSync.syncControl(updated)

        // Dispatch directly into central Phase 33 AI CEO audit trail
        centralCeoAuditDao.insert(
            AiCeoAuditLogEntity(
                logId = "ceofin_${UUID.randomUUID().toString().take(8)}",
                actor = "AI_FINANCE_CEO_PHASE47",
                departmentId = "dept_ai_finance",
                actionType = "REPORT_GENERATED",
                summary = "Daily Financial Brief Dispatched to Central AI CEO",
                details = dispatchMsg,
                severity = "INFO",
                createdAt = now
            )
        )
        audit("AI_FINANCE_CEO", "AI_CEO_COMMS", dispatchMsg, "INFO")
        return updated.lastDailyFinanceReport
    }

    private suspend fun recalculateControlAndDailyReport(now: Long): Phase47FinanceControlEntity {
        val current = controlDao.getPrimary() ?: Phase47FinanceControlEntity()
        val bank = bankDao.getPrimary() ?: Phase47BankSettlementProfileEntity()
        val entries = ledgerDao.getAll()
        val gates = gateDao.getAll()

        val verifiedRev = entries.filter { it.ledgerType == "INCOME" && it.isVerifiedActual }.sumOf { it.grossAmountInr }
        val verifiedExp = entries.filter { it.ledgerType == "EXPENSE" && it.isVerifiedActual }.sumOf { it.grossAmountInr }
        val sandboxCollected = entries.filter { it.ledgerType == "INCOME" && it.isSandboxOrSimulated }.sumOf { it.grossAmountInr }
        val sandboxSettled = entries.filter { it.settlementStatus == "SETTLED_SANDBOX" }.sumOf { it.netAmountInr }
        val refundsTotal = entries.filter { it.ledgerType == "REFUND" }.sumOf { it.grossAmountInr }
        val failedCount = entries.count { it.ledgerType == "FAILED_PAYMENT" }
        val pendingGates = gates.count { it.status == "OWNER_APPROVAL_REQUIRED" }

        val report = buildString {
            appendLine("BIKASH AI STUDIO & PaAbXstreem — Daily Financial Report")
            appendLine("Verified Actual Revenue: INR ${"%.2f".format(verifiedRev)} | Verified Actual Expenses: INR ${"%.2f".format(verifiedExp)}")
            appendLine("Net Verified P&L: INR ${"%.2f".format(verifiedRev - verifiedExp)} | Available Cash Balance: ${bank.availableCashBalanceLabel}")
            appendLine("Sandbox Test Collected (Non-Real): INR ${"%.2f".format(sandboxCollected)} | Sandbox Settled: INR ${"%.2f".format(sandboxSettled)}")
            appendLine("Refunds: INR ${"%.2f".format(refundsTotal)} | Failed Payments: $failedCount | Pending Owner Approvals: $pendingGates")
            append("Bank Status: ${bank.bankVerificationStatus} | KYC: ${bank.kycStatus} | Tax Filing: NOT AUTOMATED (Prep records only)")
        }

        val updated = current.copy(
            verifiedActualRevenueInr = verifiedRev,
            verifiedActualExpensesInr = verifiedExp,
            sandboxTestCollectedInr = sandboxCollected,
            sandboxTestSettledInr = sandboxSettled,
            lastDailyFinanceReport = report,
            updatedAt = now
        )
        controlDao.upsert(updated)
        firestoreSync.syncControl(updated)
        return updated
    }

    private suspend fun audit(actor: String, category: String, summary: String, severity: String) {
        val log = Phase47FinanceAuditLogEntity(
            auditId = "aud47_${UUID.randomUUID().toString().take(8)}",
            actor = actor,
            category = category,
            summary = summary,
            severity = severity,
            createdAt = System.currentTimeMillis()
        )
        auditDao.insert(log)
        firestoreSync.syncAuditLog(log)
    }

    private fun buildInitialGateways(now: Long): List<Phase47PaymentGatewayEntity> = listOf(
        Phase47PaymentGatewayEntity(
            gatewayId = "razorpay",
            providerName = "Razorpay India",
            regionScope = "INDIA",
            supportsIndividualSavingsOnboarding = true,
            mode = "SANDBOX",
            honestStatus = "PAYMENT_GATEWAY_NOT_CONNECTED",
            merchantKycStatus = "NOT_STARTED",
            settlementCycleLabel = "T+2 business days (provider scheduled settlement)",
            webhookEndpointConfigured = false,
            duplicateWebhookProtectionEnabled = true,
            productionApprovedByOwner = false,
            supportsSubscriptions = true,
            supportsPpvAndRentals = true,
            notes = "HMAC-SHA256 webhook verifier ready for sandbox. Production requires official Razorpay merchant KYC, server-side secret storage & Owner approval.",
            updatedAt = now
        ),
        Phase47PaymentGatewayEntity(
            gatewayId = "cashfree",
            providerName = "Cashfree Payments",
            regionScope = "INDIA",
            supportsIndividualSavingsOnboarding = true,
            mode = "SANDBOX",
            honestStatus = "PAYMENT_GATEWAY_NOT_CONNECTED",
            merchantKycStatus = "NOT_STARTED",
            settlementCycleLabel = "T+2 business days (provider scheduled settlement)",
            webhookEndpointConfigured = false,
            duplicateWebhookProtectionEnabled = true,
            productionApprovedByOwner = false,
            supportsSubscriptions = true,
            supportsPpvAndRentals = true,
            notes = "Base64 HMAC-SHA256 webhook verifier ready for sandbox. Production requires official Cashfree onboarding, KYC & Owner approval.",
            updatedAt = now
        ),
        Phase47PaymentGatewayEntity(
            gatewayId = "indian_upi_gateway",
            providerName = "Authorized Indian Payment Gateway Adapter",
            regionScope = "INDIA",
            supportsIndividualSavingsOnboarding = true,
            mode = "SANDBOX",
            honestStatus = "CONFIGURATION_REQUIRED",
            merchantKycStatus = "NOT_STARTED",
            settlementCycleLabel = "Provider scheduled cycle (T+1 to T+3 business days)",
            webhookEndpointConfigured = false,
            duplicateWebhookProtectionEnabled = true,
            productionApprovedByOwner = false,
            supportsSubscriptions = true,
            supportsPpvAndRentals = true,
            notes = "Modular adapter for additional RBI-authorized Indian payment aggregators.",
            updatedAt = now
        ),
        Phase47PaymentGatewayEntity(
            gatewayId = "international_provider",
            providerName = "International Payment Provider (Stripe / Play Billing)",
            regionScope = "GLOBAL",
            supportsIndividualSavingsOnboarding = false,
            mode = "SANDBOX",
            honestStatus = "CONFIGURATION_REQUIRED",
            merchantKycStatus = "NOT_STARTED",
            settlementCycleLabel = "Provider international payout schedule (T+3 to T+7 business days)",
            webhookEndpointConfigured = false,
            duplicateWebhookProtectionEnabled = true,
            productionApprovedByOwner = false,
            supportsSubscriptions = true,
            supportsPpvAndRentals = true,
            notes = "Available only where legally supported after business entity & export compliance onboarding.",
            updatedAt = now
        )
    )

    companion object {
        const val PRIMARY_CONFIG_ID = "finance_ceo_47_primary"
    }
}
