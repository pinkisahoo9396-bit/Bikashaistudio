package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.finance47.M68ProcurementCategory
import com.example.finance47.M68ReportPeriod
import com.example.finance47.M68StudioWalletPurpose
import com.example.finance47.Phase47FinanceUiState
import com.example.finance47.Phase47FinanceViewModel
import com.example.finance47.VendorQuoteOption
import com.example.ui.theme.*

fun LazyListScope.module68TreasuryTabItems(
    state: Phase47FinanceUiState,
    viewModel: Phase47FinanceViewModel,
    selectedCategory: M68ProcurementCategory,
    onSelectCategory: (M68ProcurementCategory) -> Unit,
    procurementTitle: String,
    onProcurementTitleChange: (String) -> Unit
) {
    val snap = state.treasurySnapshot
    val mandate = state.mandate

    item {
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("m68_treasury_overview_card")
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(com.example.feature.enterprise.R.string.m68_treasury_title),
                        color = CinemaGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        mandate.budgetMode,
                        color = if (mandate.budgetMode == "REVENUE_BASED_ACTIVE") NeonEmerald else KineOrange,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.testTag("m68_budget_mode_badge")
                    )
                }

                KpiRow("Total Verified Revenue", "INR ${"%.2f".format(snap?.verifiedTotalRevenueInr ?: 0.0)}", NeonEmerald)
                KpiRow("Available Spendable Balance", "INR ${"%.2f".format(snap?.availableSpendableBalanceInr ?: 0.0)}", CyberCyan)
                KpiRow("Operating Expenses", "INR ${"%.2f".format(snap?.operatingExpensesInr ?: 0.0)}", TextPrimary)
                KpiRow(
                    "Reserved Funds (Tax/Refund/Emergency)",
                    "INR ${"%.2f".format(snap?.totalReservedFundsInr ?: 0.0)}",
                    KineOrange
                )
                KpiRow("Emergency Reserve", "INR ${"%.2f".format(snap?.emergencyReserveInr ?: 0.0)}", TextSecondary)
                KpiRow(
                    "Monthly Budget (Used / Cap)",
                    "INR ${"%.2f".format(snap?.monthlyBudgetUsedInr ?: 0.0)} / INR ${"%.2f".format(mandate.monthlySpendingLimitInr)}",
                    TextPrimary
                )
                KpiRow("Pending Payments", "INR ${"%.2f".format(snap?.pendingPaymentsInr ?: 0.0)}", TextSecondary)
                KpiRow("Net Profit (Verified)", "INR ${"%.2f".format(snap?.netProfitInr ?: 0.0)}", NeonEmerald)
                KpiRow(
                    "AI Growth Reinvestment Surplus",
                    "INR ${"%.2f".format(snap?.eligibleReinvestmentSurplusInr ?: 0.0)}",
                    CinemaGold
                )

                Text(
                    "Single Tx Cap: INR ${"%.2f".format(mandate.maxSingleTransactionInr)} • Daily Cap: INR ${"%.2f".format(mandate.dailySpendingLimitInr)} • Suspicious Alerts: ${snap?.suspiciousFlaggedCount ?: 0}",
                    color = TextMuted,
                    fontSize = 10.sp
                )
            }
        }
    }

    // 90% Owner Revenue / 10% AI Studio Operating Fund Allocation Card
    item {
        val realBankLive = snap?.realBankTransferEnabled == true
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.55f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("m68_split_90_10_card")
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(com.example.feature.enterprise.R.string.m68_split_title),
                        color = NeonEmerald,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (mandate.ownerVerifiedPaymentAccountConfigured && !realBankLive) {
                            stringResource(com.example.feature.enterprise.R.string.m68_banking_label_only)
                        } else {
                            stringResource(com.example.feature.enterprise.R.string.m68_banking_not_configured)
                        },
                        color = KineOrange,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.testTag("m68_banking_status_badge")
                    )
                }

                KpiRow("Net Settled Revenue (After Fees)", "INR ${"%.2f".format(snap?.settledNetRevenueInr ?: 0.0)}", TextPrimary)
                KpiRow(
                    "Pre-Split Deductions (Refund/Tax/Liab)",
                    "INR ${"%.2f".format((snap?.refundsIssuedInr ?: 0.0) + (snap?.taxReserveInr ?: 0.0) + (snap?.refundReserveInr ?: 0.0) + (snap?.liabilitiesInr ?: 0.0))}",
                    KineOrange
                )
                KpiRow("Net Distributable Revenue", "INR ${"%.2f".format(snap?.netDistributableRevenueInr ?: 0.0)}", CinemaGold)
                HorizontalDivider(color = StudioCardBorder, thickness = 1.dp)
                KpiRow("Owner 90% Share (Protected)", "INR ${"%.2f".format(snap?.ownerShare90PercentInr ?: 0.0)}", NeonEmerald)
                KpiRow("Owner Paid Out / Available", "INR ${"%.2f".format(snap?.ownerPaidOutInr ?: 0.0)} / INR ${"%.2f".format(snap?.ownerAvailableBalanceInr ?: 0.0)}", NeonEmerald)
                KpiRow("Studio 10% Operating Wallet", "INR ${"%.2f".format(snap?.studioWallet10PercentInr ?: 0.0)}", CyberCyan)
                KpiRow("Studio Wallet Available (Spend Cap)", "INR ${"%.2f".format(snap?.studioWalletAvailableBalanceInr ?: 0.0)}", CyberCyan)
                KpiRow("Pending / Unsettled Excluded", "INR ${"%.2f".format(snap?.pendingSettlementExcludedInr ?: 0.0)}", TextMuted)

                Text(
                    stringResource(com.example.feature.enterprise.R.string.m68_studio_purposes_title),
                    color = CinemaGold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(M68StudioWalletPurpose.entries) { purpose ->
                        AssistChip(
                            onClick = { onSelectCategory(purpose.procurementCategory) },
                            label = { Text(purpose.displayName, fontSize = 10.sp) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("m68_purpose_${purpose.code.lowercase()}")
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            viewModel.requestOwnerPayoutApproval(
                                amountInr = snap?.ownerAvailableBalanceInr ?: 0.0,
                                destinationAccountLabel = mandate.verifiedPaymentAccountLabel,
                                reason = "Owner 90% revenue distribution request"
                            )
                        },
                        enabled = (snap?.ownerAvailableBalanceInr ?: 0.0) > 0.0,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("m68_request_owner_payout_btn")
                    ) {
                        Text(stringResource(com.example.feature.enterprise.R.string.m68_request_owner_payout), fontSize = 10.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.requestBankAccountChangeApproval(
                                newAccountLabel = mandate.verifiedPaymentAccountLabel,
                                reason = "Owner verification required before changing payout destination"
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("m68_request_account_change_btn")
                    ) {
                        Text(stringResource(com.example.feature.enterprise.R.string.m68_request_account_change), fontSize = 10.sp)
                    }
                }
            }
        }
    }

    // Daily / Weekly / Monthly Financial Reports
    item {
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth().testTag("m68_reports_card")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("AUTONOMOUS FINANCIAL REPORTS (GROSS / NET / EXPENSE / PROFIT)", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    M68ReportPeriod.entries.forEach { period ->
                        val selected = state.selectedReportPeriod == period
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectReportPeriod(period) },
                            label = { Text(period.label, fontSize = 10.sp) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("m68_period_${period.code.lowercase()}")
                        )
                    }
                }
                val breakdown = when (state.selectedReportPeriod) {
                    M68ReportPeriod.DAILY -> snap?.dailyReport
                    M68ReportPeriod.WEEKLY -> snap?.weeklyReport
                    M68ReportPeriod.MONTHLY -> snap?.monthlyReport
                }
                if (breakdown != null) {
                    Text(
                        "${breakdown.period.label}: Gross INR ${"%.2f".format(breakdown.grossVerifiedRevenueInr)} • " +
                            "Net INR ${"%.2f".format(breakdown.netVerifiedRevenueInr)} • " +
                            "Expenses INR ${"%.2f".format(breakdown.operatingExpensesInr)} • " +
                            "Profit INR ${"%.2f".format(breakdown.profitInr)} (Sandbox Excluded: INR ${"%.2f".format(breakdown.sandboxExcludedRevenueInr)})",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
                if (state.latestTreasuryReportText.isNotBlank()) {
                    Text(state.latestTreasuryReportText, color = TextMuted, fontSize = 10.sp)
                }
            }
        }
    }

    // Owner Mandate & Governance Controls
    item {
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, KineRed.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("m68_mandate_controls_card")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("OWNER TREASURY MANDATE & SAFETY GOVERNANCE (BIKASH KUMAR NAIK)", color = KineOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Payment Account: ${mandate.verifiedPaymentAccountLabel} • Auto-Auth Supported: ${mandate.paymentProviderAutoAuthSupported}",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Emergency Spending Suspension", color = KineRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Switch(
                        checked = mandate.emergencySpendingSuspended,
                        onCheckedChange = { viewModel.toggleEmergencyPaymentStop(it) },
                        modifier = Modifier.testTag("m68_emergency_suspend_switch")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewModel.attemptActivateRevenueBudget(1500.0, 3000.0, 15000.0) },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("m68_activate_budget_btn")
                    ) {
                        Text("Activate Revenue Budget", fontSize = 10.sp)
                    }
                    OutlinedButton(
                        onClick = { viewModel.revokeTreasuryMandate() },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("m68_revoke_mandate_btn")
                    ) {
                        Text("Revoke Mandate", fontSize = 10.sp)
                    }
                }
                val merchants = listOf("huggingface_pro", "cloudflare_r2", "google_cloud_india", "aws_india")
                val activeMerchants = mandate.approvedMerchantsCsv.split(",").map { it.trim().lowercase() }.toSet()
                Text("Approved Merchants (Tap to Authorize/Revoke):", color = TextMuted, fontSize = 10.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(merchants) { vendorId ->
                        val enabled = vendorId in activeMerchants
                        FilterChip(
                            selected = enabled,
                            onClick = { viewModel.toggleMerchantAuthorization(vendorId, !enabled) },
                            label = { Text(vendorId, fontSize = 10.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
            }
        }
    }

    // Autonomous Procurement Evaluator (12 Categories)
    item {
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth().testTag("m68_procurement_builder_card")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("AUTONOMOUS BUSINESS PROCUREMENT (12 CATEGORIES + VENDOR SCORING)", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(M68ProcurementCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { onSelectCategory(cat) },
                            label = { Text(cat.displayName, fontSize = 10.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = procurementTitle,
                    onValueChange = onProcurementTitleChange,
                    label = { Text("Resource / Service Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("m68_procurement_title_input")
                )
                Button(
                    onClick = {
                        viewModel.submitProcurementEvaluation(
                            title = procurementTitle.ifBlank { "${selectedCategory.displayName} Allocation" },
                            category = selectedCategory,
                            quotes = listOf(
                                VendorQuoteOption("huggingface_pro", "Hugging Face Pro", 799.0, 92, true, 94, 90),
                                VendorQuoteOption("aws_india", "AWS Mumbai", 1250.0, 90, true, 95, 86),
                                VendorQuoteOption("google_cloud_india", "Google Cloud India", 1100.0, 93, true, 96, 89)
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("m68_procure_eval_btn")
                ) {
                    Text("Compare Vendors & Check Governance", fontSize = 11.sp)
                }
            }
        }
    }

    if (state.procurements.isNotEmpty()) {
        item {
            Text("PROCUREMENT & REFUND HISTORY", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        items(state.procurements.take(10), key = { it.procurementId }) { order ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(order.title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("INR ${"%.2f".format(order.totalAmountInr)}", color = CinemaGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Text("${order.categoryCode} • Vendor: ${order.selectedVendorName} • ${order.executionStatus}", color = CyberCyan, fontSize = 10.sp)
                    Text(order.governanceDecisionReason, color = TextSecondary, fontSize = 10.sp)
                    if (order.suspiciousFlagged || order.isDuplicateServiceSuspected) {
                        Text("Alert: ${order.suspiciousReason}", color = KineRed, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    // 10 Strategic Business Expansion Areas & Measured ROI
    item {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("AI RECOMMENDED INVESTMENTS & 10 EXPANSION AREAS", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            OutlinedButton(
                onClick = { viewModel.runExpansionAssessment() },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("m68_eval_expansions_btn")
            ) {
                Text("Re-Evaluate", fontSize = 10.sp)
            }
        }
    }

    items(state.expansionProposals, key = { it.proposalId }) { prop ->
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth().testTag("m68_exp_${prop.areaCode.lowercase()}")
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(prop.title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(
                        prop.decisionStatus,
                        color = if (prop.decisionStatus == "RECOMMENDED_WITHIN_SURPLUS") NeonEmerald else KineOrange,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    "Need: ${prop.necessityScore}/100 • Investment: INR ${"%.2f".format(prop.proposedInvestmentInr)} • Risk: ${prop.riskLevel} • " +
                        "Measured ROI: ${prop.measuredActualRoiPercent?.let { "${"%.1f".format(it)}%" } ?: "N/A (0 verified revenue)"}",
                    color = CyberCyan,
                    fontSize = 10.sp
                )
                Text(prop.rationale, color = TextSecondary, fontSize = 10.sp)
            }
        }
    }

    if (state.treasuryAuditLogs.isNotEmpty()) {
        item {
            Text("IMMUTABLE TREASURY AUDIT LOGS", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        items(state.treasuryAuditLogs.take(8), key = { it.auditId }) { log ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${log.eventCategory} • ${log.severity} • INR ${"%.2f".format(log.amountInr)}", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(log.summary, color = TextSecondary, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun KpiRow(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = TextSecondary, fontSize = 11.sp)
        Text(value, color = valueColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
