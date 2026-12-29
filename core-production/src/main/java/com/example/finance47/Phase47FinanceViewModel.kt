package com.example.finance47

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.M68ExpansionProposalEntity
import com.example.data.local.M68ProcurementOrderEntity
import com.example.data.local.M68TreasuryAuditEntity
import com.example.data.local.M68TreasuryMandateEntity
import com.example.data.local.Phase47BankSettlementProfileEntity
import com.example.data.local.Phase47FinanceApprovalGateEntity
import com.example.data.local.Phase47FinanceAuditLogEntity
import com.example.data.local.Phase47FinanceControlEntity
import com.example.data.local.Phase47FinancialLedgerEntity
import com.example.data.local.Phase47PaymentGatewayEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class Phase47FinanceUiState(
    val control: Phase47FinanceControlEntity = Phase47FinanceControlEntity(),
    val bankProfile: Phase47BankSettlementProfileEntity = Phase47BankSettlementProfileEntity(),
    val gateways: List<Phase47PaymentGatewayEntity> = emptyList(),
    val ledger: List<Phase47FinancialLedgerEntity> = emptyList(),
    val approvalGates: List<Phase47FinanceApprovalGateEntity> = emptyList(),
    val auditLogs: List<Phase47FinanceAuditLogEntity> = emptyList(),
    val mandate: M68TreasuryMandateEntity = M68TreasuryMandateEntity(),
    val treasurySnapshot: Module68TreasurySnapshot? = null,
    val procurements: List<M68ProcurementOrderEntity> = emptyList(),
    val expansionProposals: List<M68ExpansionProposalEntity> = emptyList(),
    val treasuryAuditLogs: List<M68TreasuryAuditEntity> = emptyList(),
    val selectedReportPeriod: M68ReportPeriod = M68ReportPeriod.MONTHLY,
    val latestTreasuryReportText: String = "",
    val statusBanner: String = "Verified Actual Revenue: INR 0.00 • Bank & Live Gateways: NOT CONNECTED",
    val isBusy: Boolean = false
)

class Phase47FinanceViewModel @JvmOverloads constructor(
    application: Application,
    engineOverride: Phase47FinanceEngine? = null,
    treasuryOverride: Module68TreasuryEngine? = null
) : AndroidViewModel(application) {

    private val db = CinemaAppDatabase.getDatabase(application)
    private val engine = engineOverride ?: Phase47FinanceEngine(db, application)
    private val treasuryEngine = treasuryOverride ?: Module68TreasuryEngine(db, application, engine)

    private val statusBanner = MutableStateFlow("Verified Actual Revenue: INR 0.00 • Sandbox Verification Ready")
    private val isBusy = MutableStateFlow(false)
    private val selectedReportPeriod = MutableStateFlow(M68ReportPeriod.MONTHLY)
    private val latestTreasuryReportText = MutableStateFlow("")

    private val coreFlow = combine(
        engine.observeControl(),
        engine.observeBankProfile(),
        engine.observeGateways(),
        engine.observeLedger(),
        engine.observeApprovalGates(),
        engine.observeAuditLogs()
    ) { arr -> arr }

    private val treasuryFlow = combine(
        treasuryEngine.observeMandate(),
        treasuryEngine.observeProcurements(),
        treasuryEngine.observeExpansionProposals(),
        treasuryEngine.observeTreasuryAuditLogs(),
        selectedReportPeriod,
        latestTreasuryReportText
    ) { arr -> arr }

    val uiState: StateFlow<Phase47FinanceUiState> = combine(
        coreFlow,
        treasuryFlow,
        statusBanner,
        isBusy
    ) { coreArr, tArr, banner, busy ->
        @Suppress("UNCHECKED_CAST")
        val ledger = coreArr[3] as List<Phase47FinancialLedgerEntity>
        @Suppress("UNCHECKED_CAST")
        val procurements = tArr[1] as List<M68ProcurementOrderEntity>
        val mandate = (tArr[0] as M68TreasuryMandateEntity?) ?: M68TreasuryMandateEntity()
        val snap = Module68BudgetCalculator.computeSnapshot(
            mandate = mandate,
            ledgerEntries = ledger,
            procurements = procurements,
            nowMs = System.currentTimeMillis()
        )
        @Suppress("UNCHECKED_CAST")
        Phase47FinanceUiState(
            control = (coreArr[0] as Phase47FinanceControlEntity?) ?: Phase47FinanceControlEntity(),
            bankProfile = (coreArr[1] as Phase47BankSettlementProfileEntity?) ?: Phase47BankSettlementProfileEntity(),
            gateways = coreArr[2] as List<Phase47PaymentGatewayEntity>,
            ledger = ledger,
            approvalGates = coreArr[4] as List<Phase47FinanceApprovalGateEntity>,
            auditLogs = coreArr[5] as List<Phase47FinanceAuditLogEntity>,
            mandate = mandate,
            treasurySnapshot = snap,
            procurements = procurements,
            expansionProposals = tArr[2] as List<M68ExpansionProposalEntity>,
            treasuryAuditLogs = tArr[3] as List<M68TreasuryAuditEntity>,
            selectedReportPeriod = tArr[4] as M68ReportPeriod,
            latestTreasuryReportText = tArr[5] as String,
            statusBanner = banner,
            isBusy = busy
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Phase47FinanceUiState())

    init {
        viewModelScope.launch {
            engine.ensureInitialized()
            treasuryEngine.ensureInitialized()
        }
    }

    fun runRazorpaySandboxTest() {
        viewModelScope.launch {
            isBusy.value = true
            val nowSec = System.currentTimeMillis() / 1000L
            val idem = "sbx_rzp_${UUID.randomUUID().toString().take(8)}"
            val payload = """{"event":"payment.captured","sandbox":true,"id":"$idem","amount_inr":199.0}"""
            val ephemeralTestSecret = "ephemeral_sandbox_verify_only_${nowSec}"
            val sig = Phase47PaymentSecurityGuard.computeRazorpaySignatureHex(payload, ephemeralTestSecret)
            val res = engine.processSandboxPaymentWebhook(
                gatewayId = "razorpay",
                idempotencyKey = idem,
                revenueChannel = "MONTHLY_SUBSCRIPTION",
                grossAmountInr = 199.0,
                rawPayload = payload,
                timestampSeconds = nowSec,
                providedSignature = sig,
                ephemeralSandboxSecret = ephemeralTestSecret,
                nowSeconds = nowSec
            )
            statusBanner.value = res.fold(
                onSuccess = { "SANDBOX VERIFIED: Razorpay webhook ${it.invoiceNumber} recorded (INR 199.00 non-real). Verified Revenue remains INR 0.00." },
                onFailure = { "Sandbox test blocked: ${it.message}" }
            )
            isBusy.value = false
        }
    }

    fun reconcileSettlement(entryId: String) {
        viewModelScope.launch {
            val res = engine.reconcileSandboxSettlement(entryId)
            statusBanner.value = res.fold(
                onSuccess = { "Sandbox settlement reconciled for ${it.invoiceNumber} (T+2 simulation)." },
                onFailure = { "Reconcile error: ${it.message}" }
            )
        }
    }

    fun dispatchDailyReportToAiCeo() {
        viewModelScope.launch {
            isBusy.value = true
            engine.generateDailyReportAndDispatchToAiCeo()
            statusBanner.value = "Daily Financial Report generated & dispatched to Central BIKASH AI CEO."
            isBusy.value = false
        }
    }

    fun resolveGate(gateId: String, approve: Boolean) {
        viewModelScope.launch {
            val res = engine.resolveApprovalGate(gateId, approve, if (approve) "Approved by Bikash Kumar Naik" else "Rejected by Bikash Kumar Naik")
            statusBanner.value = res.fold(
                onSuccess = { "Gate ${it.actionCategory} marked ${it.status}." },
                onFailure = { "Decision failed: ${it.message}" }
            )
        }
    }

    fun toggleEmergencyPaymentStop(active: Boolean) {
        viewModelScope.launch {
            treasuryEngine.setEmergencySpendingSuspended(active, if (active) "Owner toggled Emergency Payment Stop" else "")
            statusBanner.value = if (active) "EMERGENCY PAYMENT STOP ACTIVE — All payment/expense flows halted." else "Emergency Payment Stop cleared."
        }
    }

    fun updateBudgetCap(limitInr: Double) {
        viewModelScope.launch {
            engine.setMonthlyBudgetLimit(limitInr)
            statusBanner.value = "Monthly Budget Limit set to INR ${"%.2f".format(limitInr)}."
        }
    }

    // ==================== MODULE 68 TREASURY ACTIONS ====================

    fun selectReportPeriod(period: M68ReportPeriod) {
        selectedReportPeriod.value = period
        viewModelScope.launch {
            val text = treasuryEngine.generateFinancialReport(period)
            latestTreasuryReportText.value = text
            statusBanner.value = "${period.label} Treasury Report updated."
        }
    }

    fun runExpansionAssessment() {
        viewModelScope.launch {
            isBusy.value = true
            val list = treasuryEngine.evaluateBusinessExpansionOpportunities()
            val recommended = list.count { it.decisionStatus == "RECOMMENDED_WITHIN_SURPLUS" }
            statusBanner.value = "Evaluated ${list.size} expansion areas ($recommended recommended within eligible surplus)."
            isBusy.value = false
        }
    }

    fun attemptActivateRevenueBudget(
        maxSingleInr: Double,
        dailyLimitInr: Double,
        monthlyLimitInr: Double
    ) {
        viewModelScope.launch {
            isBusy.value = true
            val res = treasuryEngine.activateRevenueBasedBudget(
                maxSingleTransactionInr = maxSingleInr,
                dailySpendingLimitInr = dailyLimitInr,
                monthlySpendingLimitInr = monthlyLimitInr
            )
            statusBanner.value = res.fold(
                onSuccess = { "Revenue-Based Business Budget ACTIVE (Monthly Cap INR ${"%.2f".format(it.monthlySpendingLimitInr)})." },
                onFailure = { "Kept ZERO_COST_CAP: ${it.message}" }
            )
            isBusy.value = false
        }
    }

    fun revokeTreasuryMandate() {
        viewModelScope.launch {
            treasuryEngine.revokeOwnerMandate("Owner invoked one-tap Mandate Revocation from Treasury Dashboard")
            statusBanner.value = "TREASURY MANDATE REVOKED — Reverted to ZERO_COST_CAP (INR 0.00 spendable)."
        }
    }

    fun toggleMerchantAuthorization(vendorId: String, allow: Boolean) {
        viewModelScope.launch {
            val res = treasuryEngine.toggleMerchantAuthorization(vendorId, allow)
            statusBanner.value = res.fold(
                onSuccess = { "${if (allow) "Authorized" else "Revoked"} vendor '$vendorId'." },
                onFailure = { "Vendor update blocked: ${it.message}" }
            )
        }
    }

    fun requestOwnerPayoutApproval(amountInr: Double, destinationAccountLabel: String, reason: String) {
        viewModelScope.launch {
            isBusy.value = true
            val res = treasuryEngine.requestOwnerBankPayout(
                amountInr = amountInr,
                destinationAccountLabel = destinationAccountLabel,
                reason = reason
            )
            statusBanner.value = res.fold(
                onSuccess = { gateId ->
                    "OWNER APPROVAL QUEUED ($gateId): Payout INR ${"%.2f".format(amountInr)} awaiting Owner authorization. No live bank transfer executed."
                },
                onFailure = { "Payout request blocked: ${it.message}" }
            )
            isBusy.value = false
        }
    }

    fun requestBankAccountChangeApproval(newAccountLabel: String, reason: String) {
        viewModelScope.launch {
            isBusy.value = true
            val res = treasuryEngine.requestFinancialAccountChange(
                newAccountLabel = newAccountLabel,
                reason = reason
            )
            statusBanner.value = res.fold(
                onSuccess = { gateId ->
                    "OWNER APPROVAL QUEUED ($gateId): Financial account change awaiting Owner authorization. Current settings unchanged."
                },
                onFailure = { "Account change blocked: ${it.message}" }
            )
            isBusy.value = false
        }
    }

    fun submitProcurementEvaluation(
        title: String,
        category: M68ProcurementCategory,
        quotes: List<VendorQuoteOption>,
        invoiceRef: String = "",
        invoiceVerified: Boolean = false
    ) {
        viewModelScope.launch {
            isBusy.value = true
            val idem = "proc_ui_${UUID.randomUUID().toString().take(8)}"
            val res = treasuryEngine.evaluateAndExecuteProcurement(
                idempotencyKey = idem,
                title = title,
                category = category,
                quotes = quotes,
                quantity = 1,
                invoiceRef = invoiceRef,
                invoiceVerified = invoiceVerified
            )
            statusBanner.value = res.fold(
                onSuccess = { "${it.executionStatus}: ${it.selectedVendorName} — ${it.governanceDecisionReason}" },
                onFailure = { "Procurement check failed: ${it.message}" }
            )
            isBusy.value = false
        }
    }

    companion object {
        @Volatile
        private var pendingInitialTab: Int? = null

        fun requestInitialTab(tabIndex: Int) {
            pendingInitialTab = tabIndex.coerceIn(0, 4)
        }

        fun consumeRequestedInitialTab(fallback: Int = 0): Int {
            val requested = pendingInitialTab
            pendingInitialTab = null
            return requested?.coerceIn(0, 4) ?: fallback.coerceIn(0, 4)
        }
    }
}
