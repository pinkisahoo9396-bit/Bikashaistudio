package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.finance47.M68ProcurementCategory
import com.example.finance47.Phase47FinanceUiState
import com.example.finance47.Phase47FinanceViewModel
import com.example.ui.theme.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.Send

@Composable
fun Phase47FinanceScreen(
    onBack: () -> Unit,
    onOpenRoute: (String) -> Unit = {},
    viewModel: Phase47FinanceViewModel = viewModel(),
    initialTab: Int = 0
) {
    BackHandler { onBack() }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(Phase47FinanceViewModel.consumeRequestedInitialTab(initialTab)) }
    val tabs = listOf("Dashboard", "Gateways & Bank", "Ledger & Tax", "Approvals & Safety", "Treasury M68")

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground)
            .testTag("phase47_finance_screen")
    ) {
        val isWide = maxWidth >= 700.dp
        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = StudioSurface,
                    modifier = Modifier.testTag("phase47_navigation_rail")
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("phase47_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CinemaGold)
                    }
                    tabs.forEachIndexed { idx, label ->
                        NavigationRailItem(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            icon = {
                                Icon(
                                    when (idx) {
                                        0 -> Icons.Default.AccountBalanceWallet
                                        1 -> Icons.Default.AccountBalance
                                        2 -> Icons.AutoMirrored.Filled.ReceiptLong
                                        3 -> Icons.Default.VerifiedUser
                                        else -> Icons.Default.Savings
                                    },
                                    contentDescription = label
                                )
                            },
                            label = { Text(label, fontSize = 10.sp) },
                            modifier = Modifier.testTag("phase47_rail_tab_$idx")
                        )
                    }
                }
                Phase47FinanceContent(
                    state = state,
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it },
                    showTopTabs = false,
                    onBack = onBack,
                    viewModel = viewModel,
                    onOpenRoute = onOpenRoute,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Phase47FinanceContent(
                state = state,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                showTopTabs = true,
                onBack = onBack,
                viewModel = viewModel,
                onOpenRoute = onOpenRoute,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun Phase47FinanceContent(
    state: Phase47FinanceUiState,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    showTopTabs: Boolean,
    onBack: () -> Unit,
    viewModel: Phase47FinanceViewModel,
    onOpenRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = listOf("Dashboard", "Gateways & Bank", "Ledger & Tax", "Approvals & Safety", "Treasury M68")
    var selectedM68Category by remember { mutableStateOf(M68ProcurementCategory.GPU_COMPUTING) }
    var m68ProcurementTitle by remember { mutableStateOf("ZeroGPU Compute Worker Slot") }
    Column(modifier = modifier.fillMaxSize()) {
        Surface(color = StudioSurface, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .background(Brush.horizontalGradient(listOf(StudioSurface, Color(0xFF1F1A12))))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (showTopTabs) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.size(48.dp).testTag("phase47_back_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CinemaGold)
                            }
                        }
                        Column {
                            Text("PHASES 46–47 • SUPREME AI FINANCE CEO", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("Finance, Payments & Bank Settlement", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    AssistChip(
                        onClick = { viewModel.dispatchDailyReportToAiCeo() },
                        label = { Text("Brief AI CEO", fontSize = 11.sp) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("phase47_brief_ceo_btn")
                    )
                }
                Text(state.statusBanner, color = NeonEmerald, fontSize = 11.sp, modifier = Modifier.testTag("phase47_status_banner"))
            }
        }

        if (showTopTabs) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = StudioSurface,
                contentColor = CinemaGold,
                edgePadding = 8.dp
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { onSelectTab(idx) },
                        text = { Text(label, fontSize = 12.sp) },
                        modifier = Modifier.testTag("phase47_tab_$idx")
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp).testTag("phase47_lazy_list"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = StudioSurface),
                            border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("HONEST REVENUE & CASH POSITION (BIKASH AI STUDIO + PaAbXstreem)", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Verified Actual Revenue:", color = TextSecondary, fontSize = 12.sp)
                                    Text("INR ${"%.2f".format(state.control.verifiedActualRevenueInr)}", color = NeonEmerald, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Verified Actual Expenses:", color = TextSecondary, fontSize = 12.sp)
                                    Text("INR ${"%.2f".format(state.control.verifiedActualExpensesInr)}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Sandbox Test Collected (Non-Real):", color = TextSecondary, fontSize = 12.sp)
                                    Text("INR ${"%.2f".format(state.control.sandboxTestCollectedInr)}", color = CyberCyan, fontSize = 12.sp)
                                }
                                Text("Available Cash Balance: ${state.bankProfile.availableCashBalanceLabel}", color = KineOrange, fontSize = 11.sp)
                                Text(state.control.lastDailyFinanceReport, color = TextSecondary, fontSize = 11.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { viewModel.runRazorpaySandboxTest() },
                                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("phase47_run_sandbox_btn")
                                    ) {
                                        Text("Run Razorpay Sandbox", fontSize = 11.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { onOpenRoute("AI_COMPANY_BRAIN") },
                                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Text("AI Company Brain", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = StudioSurface),
                            border = BorderStroke(1.dp, StudioCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("AI CEO FINANCIAL COMMUNICATION", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(state.control.lastAiCeoDispatchSummary, color = TextPrimary, fontSize = 12.sp)
                                Text(state.control.taxDisclaimer, color = TextMuted, fontSize = 10.sp)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Module 68 Treasury: ${state.mandate.budgetMode} • Reserves INR ${"%.2f".format(state.treasurySnapshot?.totalReservedFundsInr ?: 0.0)}",
                                        color = CinemaGold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(
                                        onClick = { onSelectTab(4) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("phase47_open_m68_btn")
                                    ) {
                                        Text("Open Treasury M68", fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = StudioSurface),
                            border = BorderStroke(1.dp, KineOrange.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("OWNER BANK SETTLEMENT PROFILE (${state.bankProfile.bankVerificationStatus})", color = KineOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("Account Holder: ${state.bankProfile.accountHolderName} (${state.bankProfile.accountType})", color = TextPrimary, fontSize = 12.sp)
                                Text("KYC Status: ${state.bankProfile.kycStatus} • Settlement Cycle: ${state.bankProfile.settlementCycleLabel}", color = TextSecondary, fontSize = 11.sp)
                                Text(
                                    "SECURITY GUARANTEE: BIKASH AI STUDIO NEVER asks for or stores bank passwords, UPI PINs, OTPs, debit card PINs, or netbanking logins. Connect bank accounts ONLY via the official payment provider onboarding dashboard.",
                                    color = NeonEmerald,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    items(state.gateways, key = { it.gatewayId }) { gw ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = StudioSurface),
                            border = BorderStroke(1.dp, StudioCardBorder),
                            modifier = Modifier.fillMaxWidth().testTag("phase47_gw_${gw.gatewayId}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${gw.providerName} (${gw.regionScope})", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(gw.honestStatus, color = CyberCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                Text("Mode: ${gw.mode} • KYC: ${gw.merchantKycStatus} • Individual Savings Supported: ${gw.supportsIndividualSavingsOnboarding}", color = TextSecondary, fontSize = 11.sp)
                                Text("Settlement: ${gw.settlementCycleLabel}", color = TextMuted, fontSize = 10.sp)
                                Text(gw.notes, color = TextSecondary, fontSize = 11.sp)
                            }
                        }
                    }
                }
                2 -> {
                    item {
                        Text("ACCOUNTING LEDGER (INCOME / EXPENSE / REFUND / SETTLEMENT / TAX PREP)", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    if (state.ledger.isEmpty()) {
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = StudioSurface), modifier = Modifier.fillMaxWidth()) {
                                Text("No ledger entries yet. Run Razorpay Sandbox on the Dashboard tab to verify webhook & settlement reconciliation.", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(14.dp))
                            }
                        }
                    } else {
                        items(state.ledger, key = { it.entryId }) { item ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                                border = BorderStroke(1.dp, StudioCardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${item.ledgerType} • ${item.invoiceNumber}", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        Text("INR ${"%.2f".format(item.grossAmountInr)}", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                    Text("Channel: ${item.revenueOrExpenseChannel} • Gateway: ${item.gatewayId} • Status: ${item.settlementStatus}", color = TextSecondary, fontSize = 11.sp)
                                    Text("Fee: INR ${"%.2f".format(item.gatewayFeeInr)} • Net: INR ${"%.2f".format(item.netAmountInr)} • Sandbox: ${item.isSandboxOrSimulated}", color = TextMuted, fontSize = 10.sp)
                                    if (item.settlementStatus == "PENDING_SETTLEMENT") {
                                        OutlinedButton(
                                            onClick = { viewModel.reconcileSettlement(item.entryId) },
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Text("Reconcile Sandbox Settlement", fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = StudioSurface),
                            border = BorderStroke(1.dp, KineRed.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("OWNER FINANCIAL SAFETY CONTROLS (BIKASH KUMAR NAIK)", color = CinemaGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("Monthly Budget Limit: INR ${"%.2f".format(state.control.monthlyBudgetLimitInr)}", color = TextPrimary, fontSize = 12.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { viewModel.updateBudgetCap(0.0) }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                                        Text("INR 0 (Zero-Cost)", fontSize = 11.sp)
                                    }
                                    OutlinedButton(onClick = { viewModel.updateBudgetCap(5000.0) }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                                        Text("INR 5,000 Cap", fontSize = 11.sp)
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("EMERGENCY PAYMENT STOP", color = KineRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Switch(
                                        checked = state.control.emergencyPaymentStopActive,
                                        onCheckedChange = { viewModel.toggleEmergencyPaymentStop(it) },
                                        modifier = Modifier.testTag("phase47_emergency_stop_switch")
                                    )
                                }
                            }
                        }
                    }
                    items(state.approvalGates, key = { it.gateId }) { gate ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = StudioSurface),
                            border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${gate.actionCategory} • ${gate.status}", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(gate.title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(gate.hindiExplanation, color = TextSecondary, fontSize = 11.sp)
                                if (gate.status == "OWNER_APPROVAL_REQUIRED") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { viewModel.resolveGate(gate.gateId, true) }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                                            Text("Approve", fontSize = 11.sp)
                                        }
                                        OutlinedButton(onClick = { viewModel.resolveGate(gate.gateId, false) }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                                            Text("Reject", fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    module68TreasuryTabItems(
                        state = state,
                        viewModel = viewModel,
                        selectedCategory = selectedM68Category,
                        onSelectCategory = { selectedM68Category = it },
                        procurementTitle = m68ProcurementTitle,
                        onProcurementTitleChange = { m68ProcurementTitle = it }
                    )
                }
            }
        }
    }
}
