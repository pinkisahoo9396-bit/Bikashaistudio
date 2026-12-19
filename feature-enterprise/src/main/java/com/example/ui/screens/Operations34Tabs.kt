package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.operations34.Operations34UiState
import com.example.operations34.Operations34ViewModel
import java.util.Locale

@Composable
fun PaymentGatewayIntegrationTab(
    uiState: Operations34UiState,
    viewModel: Operations34ViewModel
) {
    val endpointUrls = remember { mutableStateMapOf<String, String>() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ops34_payments_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Payment & Revenue Integration Architecture",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Supports Razorpay, Stripe, and Google Play Billing via server-side HTTPS verification, HMAC-SHA256 webhooks, and duplicate payment protection. Zero secret keys are accepted in Android code. Live billing requires explicit Owner approval.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        items(uiState.paymentGateways, key = { it.gatewayId }) { gw ->
            val currentUrl = endpointUrls[gw.gatewayId] ?: gw.backendVerifyEndpointUrl
            Card(modifier = Modifier.testTag("ops34_payment_card_${gw.gatewayId}")) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(gw.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = gw.connectionStatus,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (gw.liveBillingEnabledByOwner) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text("Currencies: ${gw.supportedCurrenciesCsv} • Webhook: ${gw.webhookAlgorithm}", style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = "Owner Live Billing: ${if (gw.liveBillingEnabledByOwner) "ENABLED" else "LOCKED (Approval Required)"} • Duplicate Guard: ${if (gw.duplicatePaymentProtectionEnabled) "ON" else "OFF"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "Verified Tx: ${gw.verifiedTransactionsCount} • Active Subs: ${gw.activeSubscriptionsCount} • Refunds: ${gw.verifiedRefundsCount}",
                        style = MaterialTheme.typography.bodySmall
                    )

                    OutlinedTextField(
                        value = currentUrl,
                        onValueChange = { endpointUrls[gw.gatewayId] = it },
                        label = { Text("HTTPS Backend Verification Endpoint") },
                        placeholder = { Text("https://api.yourdomain.com/billing/${gw.gatewayId}/verify") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ops34_payment_url_${gw.gatewayId}")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { viewModel.configurePaymentBackend(gw.gatewayId, currentUrl) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("ops34_payment_save_${gw.gatewayId}")
                        ) {
                            Text("Verify Backend", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { viewModel.requestLiveBilling(gw.gatewayId) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("ops34_payment_request_live_${gw.gatewayId}")
                        ) {
                            Text("Request Live", maxLines = 1)
                        }
                    }

                    if (gw.liveBillingApprovalId != null && !gw.liveBillingEnabledByOwner) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { viewModel.decideLiveBilling(gw.gatewayId, approved = true) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ops34_payment_approve_live_${gw.gatewayId}")
                            ) {
                                Text("Owner Approve Live", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { viewModel.decideLiveBilling(gw.gatewayId, approved = false) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ops34_payment_reject_live_${gw.gatewayId}")
                            ) {
                                Text("Reject Live", maxLines = 1)
                            }
                        }
                    }

                    gw.lastErrorSummary?.let { err ->
                        Text(
                            text = "Note: $err",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BikashVisionModelRoadmapTab(
    uiState: Operations34UiState,
    viewModel: Operations34ViewModel
) {
    var gpuEndpointUrl by remember { mutableStateOf("") }
    var expTitle by remember { mutableStateOf("") }
    var expSpec by remember { mutableStateOf("") }
    var expLicense by remember { mutableStateOf("Apache-2.0 open-weight baseline + licensed dataset only") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ops34_vision_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "BIKASH VISION VIDEO MODEL – Research Roadmap",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = uiState.biSnapshot.visionModelHonestStatus,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tracks open-weight evaluation, GPU cluster health, licensed datasets, training experiments, benchmarks, and inference API architecture. Training a proprietary video foundation model requires paid multi-GPU compute.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("GPU Cluster Health Probe (External Paid GPU Required)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = gpuEndpointUrl,
                        onValueChange = { gpuEndpointUrl = it },
                        label = { Text("HTTPS GPU Cluster Health Endpoint") },
                        placeholder = { Text("https://gpu.yourdomain.com/health") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ops34_gpu_endpoint_input")
                    )
                    Button(
                        onClick = { viewModel.probeVisionGpuCluster(gpuEndpointUrl) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("ops34_probe_gpu_button")
                    ) {
                        Text("Probe GPU Infrastructure")
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Log Research Experiment / Benchmark Spec", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = expTitle,
                        onValueChange = { expTitle = it },
                        label = { Text("Experiment Title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ops34_exp_title_input")
                    )
                    OutlinedTextField(
                        value = expSpec,
                        onValueChange = { expSpec = it },
                        label = { Text("Technical Specification / Hypothesis") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ops34_exp_spec_input")
                    )
                    OutlinedTextField(
                        value = expLicense,
                        onValueChange = { expLicense = it },
                        label = { Text("Dataset & Model License Provenance") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ops34_exp_license_input")
                    )
                    Button(
                        onClick = {
                            viewModel.logVisionExperiment(expTitle, expSpec, expLicense)
                            expTitle = ""
                            expSpec = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("ops34_log_exp_button")
                    ) {
                        Text("Record Research Experiment")
                    }
                }
            }
        }

        items(uiState.visionModelRecords, key = { it.recordId }) { rec ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.testTag("ops34_vision_card_${rec.recordId}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(rec.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(rec.readinessStatus, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(rec.technicalSpecSummary, style = MaterialTheme.typography.bodySmall)
                    Text("Metric: ${rec.metricScoreLabel}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    Text("Compliance: ${rec.licenseOrComplianceNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "Trained: ${rec.isProprietaryModelTrained} • Deployed: ${rec.isProprietaryModelDeployed}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RealTimeBiAndGovernanceTab(
    uiState: Operations34UiState,
    viewModel: Operations34ViewModel
) {
    val bi = uiState.biSnapshot
    val pendingApprovals = uiState.approvals.filter { it.status == "PENDING" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ops34_bi_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "Real-Time Business Intelligence",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(
                    onClick = { viewModel.refreshBiSnapshot() },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("ops34_refresh_bi_button")
                ) {
                    Text("Refresh BI")
                }
            }
        }

        // 1. ACTUAL (Verified Ledger & Runtime Telemetry Only)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.testTag("ops34_bi_actual_card")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ACTUAL (Verified Data Only)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CeoMetricPill("Actual Rev", "$${String.format(Locale.US, "%.2f", bi.actualRevenueUsd)}")
                        CeoMetricPill("Verified Exp", "$${String.format(Locale.US, "%.2f", bi.actualVerifiedExpensesUsd)}")
                        CeoMetricPill("Net Profit", "$${String.format(Locale.US, "%.2f", bi.actualNetProfitUsd)}")
                        CeoMetricPill("Customers", "${bi.actualCustomerCount}")
                        CeoMetricPill("Active Subs", "${bi.actualActiveSubscriptions}")
                        CeoMetricPill("Social OAuth", "${bi.actualConnectedSocialAccounts}/6")
                        CeoMetricPill("Live Pay GW", "${bi.actualLivePaymentGateways}/3")
                        CeoMetricPill("Published Ads", "${bi.actualPublishedCampaigns}")
                        CeoMetricPill("Real Runs OK", "${bi.actualRealExecutionsSucceeded}")
                        CeoMetricPill("Sim Runs", "${bi.actualSimulatedRunsCount}")
                        CeoMetricPill("Pending Appr", "${bi.pendingOwnerApprovalsCount}")
                    }
                    Text("Infra: ${bi.infrastructureStatusLabel}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // 2. ESTIMATE (Clearly Separated)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.testTag("ops34_bi_estimate_card")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ESTIMATE (Pipeline & Capacity — NOT Actual)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CeoMetricPill("Open Pipeline", "$${String.format(Locale.US, "%.2f", bi.estimateOpenPipelineUsd)}")
                        CeoMetricPill("Est Cloud GPU/mo", "$${String.format(Locale.US, "%.2f", bi.estimateMonthlyCloudInferenceCostUsd)}")
                    }
                }
            }
        }

        // 3. FORECAST (Clearly Separated)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.testTag("ops34_bi_forecast_card")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("FORECAST (Targets & Projections — NOT Actual)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CeoMetricPill("Next-Mo Goal", "$${String.format(Locale.US, "%.2f", bi.forecastNextMonthRevenueGoalUsd)}")
                        CeoMetricPill("Qtr Cust Goal", "${bi.forecastQuarterlyCustomerTarget}")
                    }
                }
            }
        }

        // 4. Pending Owner Approvals Queue
        item {
            Text(
                text = "Pending Owner Approvals (${pendingApprovals.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        if (pendingApprovals.isEmpty()) {
            item {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                    Text(
                        text = "No pending approvals. Sensitive financial, legal, billing, public commitment, and destructive DB requests appear here for Bikash Kumar Naik's decision.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
        items(pendingApprovals, key = { it.approvalId }) { appr ->
            Card(modifier = Modifier.testTag("ops34_approval_card_${appr.approvalId}")) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${appr.category}: ${appr.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Department: ${appr.requestedByDepartmentId} • Est Financial Impact: $${String.format(Locale.US, "%.2f", appr.estimatedFinancialImpactUsd)}", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.decideOwnerApproval(appr.approvalId, approved = true) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("ops34_approve_${appr.approvalId}")
                        ) {
                            Text("Approve")
                        }
                        OutlinedButton(
                            onClick = { viewModel.decideOwnerApproval(appr.approvalId, approved = false) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("ops34_reject_${appr.approvalId}")
                        ) {
                            Text("Reject")
                        }
                    }
                }
            }
        }

        // 5. Department Productivity Matrix
        item {
            Text(
                text = "AI Department Productivity (${bi.departmentProductivity.size} Departments)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        items(bi.departmentProductivity, key = { it.departmentId }) { dept ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(dept.departmentName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "Real OK: ${dept.realExecutionsSucceeded} • Sim: ${dept.simulatedRunsCount} • Failed: ${dept.failedRunsCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${dept.status} • ${dept.healthScorePercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
