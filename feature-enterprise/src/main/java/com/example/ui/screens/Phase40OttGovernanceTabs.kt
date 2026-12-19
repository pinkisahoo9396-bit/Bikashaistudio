package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.marketing29.MarketingPlatformId
import com.example.ott40.PaAbXstreemCatalog
import com.example.ott40.PaAbXstreemOttViewModel
import com.example.ott40.Phase40OttUiState

/**
 * Tab 4: Autonomous Revenue & Monetization Engine + Global Marketing Engine (Zero Revenue Guarantees).
 */
@Composable
fun Phase40MonetizationAndMarketingTab(
    state: Phase40OttUiState,
    vm: PaAbXstreemOttViewModel,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.testTag("ott40_monetization_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Honest Monetization & Billing Disclosure", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Verified Actual OTT Revenue: INR 0.00. No guaranteed income. Real payment collection stays strictly DISABLED until verified Razorpay / Google Play Billing / Stripe merchant accounts and explicit Owner (Bikash Kumar Naik) approval exist.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item {
            Text("8 OTT Monetization Models & Draft Plan Catalog", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(state.subscriptions, key = { it.planId }) { plan ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${plan.planName} (${plan.currencyCode} ${plan.priceDisplayAmount})", fontWeight = FontWeight.Bold)
                    Text("Model: ${plan.monetizationModel} • Gateway: ${plan.gatewayAdapter} • Status: ${plan.status}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text("Tax/Invoice: ${plan.taxAndInvoiceSupport}", style = MaterialTheme.typography.bodySmall)
                    Text("Refund Policy: ${plan.refundPolicySummary}", style = MaterialTheme.typography.bodySmall)
                    Text(plan.revenueGuaranteeNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            Text("Modular Payment Gateway Adapters (Owner Approval Required)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(PaAbXstreemCatalog.PAYMENT_GATEWAY_ADAPTERS, key = { it.gatewayId }) { gw ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(gw.displayName, fontWeight = FontWeight.Bold)
                    Text("Regions: ${gw.supportedRegions} • Status: ${gw.status}", style = MaterialTheme.typography.bodySmall)
                    Text("Requirement: ${gw.liveActivationRequirement}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(
                        onClick = { vm.requestPaymentActivation(gw.gatewayId) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) { Text("Queue Owner Activation Approval") }
                }
            }
        }

        item {
            Text("Authorized Global Marketing Channels (No Spam / OAuth Required)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(PaAbXstreemCatalog.MARKETING_CHANNELS, key = { it.channelId }) { ch ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${ch.displayName} [${ch.authorizationStatus}]", fontWeight = FontWeight.Bold)
                    Text("Formats: ${ch.supportedFormats}", style = MaterialTheme.typography.bodySmall)
                    Text(ch.complianceNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Prepare Authorized Trailer Promotion Draft", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Button(
                        onClick = {
                            vm.createMarketingDraft(
                                contentTitle = state.movies.firstOrNull()?.title ?: "Konark Horizon",
                                platform = MarketingPlatformId.YOUTUBE,
                                budgetUsd = 100.0
                            )
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ott40_create_campaign_button")
                    ) { Text("Create YouTube Trailer Campaign Draft ($100 Cap Check)") }
                }
            }
        }
    }
}

/**
 * Tab 5: Global Streaming Infrastructure Architecture & Honest Cost / Connection Readiness.
 */
@Composable
fun Phase40StreamingInfraTab(
    state: Phase40OttUiState,
    modifier: Modifier = Modifier,
    onVerifyBackendStreaming: () -> Unit = {}
) {
    LazyColumn(
        modifier = modifier.testTag("ott40_infra_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Infrastructure Honesty & Cost Transparency", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    Text(
                        "Firebase Firestore + Auth power OTT metadata, watchlists, release calendars, and governance. " +
                            "Firebase alone does NOT provide AI GPU video rendering, multi-bitrate transcoding, DRM licensing, or global video CDN streaming. " +
                            "Each external layer below is honestly marked until provisioned by Owner.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("HLS/DASH Packager & Signed Playback Token Check", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Runs real Tier 2 worker packaging (/v1/ott/package-hls + /v1/ott/playback-token) for verified-rights titles. Reports OWNER_SETUP_REQUIRED until TIER2_WORKER_URL is configured.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = onVerifyBackendStreaming,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("ott40_verify_hls_backend_button")
                    ) {
                        Text("Verify Backend HLS/DASH & Token")
                    }
                }
            }
        }
        items(state.streamingInfra, key = { it.assetId }) { layer ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(layer.adapterName, fontWeight = FontWeight.Bold)
                    Text(
                        "Status: ${layer.readinessStatus} • Health: ${layer.healthStatus} • Est. Cost: ${layer.estimatedMonthlyCostUsd}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("Spec: ${layer.protocolSpec}", style = MaterialTheme.typography.bodySmall)
                    Text(layer.honestyNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/**
 * Tab 6: PAABXSTREEM OTT AI CEO & Owner Control Center (Supervised by BIKASH AI STUDIO AI CEO).
 */
@Composable
fun Phase40OttAiCeoOwnerTab(
    state: Phase40OttUiState,
    vm: PaAbXstreemOttViewModel,
    onOpenStudioRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val gov = state.governance
    LazyColumn(
        modifier = modifier.testTag("ott40_owner_ceo_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("PAABXSTREEM OTT AI CEO — Owner Command Hierarchy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    Text(
                        "Owner: ${gov?.ownerName ?: "Bikash Kumar Naik"} -> BIKASH AI STUDIO AI CEO -> PaAbXstreem OTT AI CEO",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "Release Mode: ${gov?.releaseMode ?: "SUPERVISED_AI"} • Ad Cap: $${gov?.monthlyAdSpendLimitUsd ?: 250.0}/mo • Infra Cap: $${gov?.monthlyInfraSpendLimitUsd ?: 0.0}/mo",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(
                        onClick = { onOpenStudioRoute("AI_CEO") },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) { Text("Open Main BIKASH AI STUDIO CEO Center") }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Owner Kill Switches & Safety Controls", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OwnerSwitchRow(
                        label = "EMERGENCY STOP (Halts all production, releases & ads)",
                        checked = gov?.emergencyStopActive == true,
                        tag = "ott40_switch_emergency_stop",
                        onToggle = { vm.updateOwnerControls(emergencyStop = it) }
                    )
                    OwnerSwitchRow(
                        label = "Pause All OTT Publishing",
                        checked = gov?.publishingPaused == true,
                        tag = "ott40_switch_pause_publishing",
                        onToggle = { vm.updateOwnerControls(pausePublishing = it) }
                    )
                    OwnerSwitchRow(
                        label = "Pause All Marketing & Advertising",
                        checked = gov?.advertisingPaused == true,
                        tag = "ott40_switch_pause_ads",
                        onToggle = { vm.updateOwnerControls(pauseAdvertising = it) }
                    )
                    OwnerSwitchRow(
                        label = "Pause All Payments & Billing (Safe Default ON)",
                        checked = gov?.paymentsPaused != false,
                        tag = "ott40_switch_pause_payments",
                        onToggle = { vm.updateOwnerControls(pausePayments = it) }
                    )
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Daily OTT AI CEO Business & Health Report", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        gov?.lastDailyBusinessReport ?: "Tap below to generate an honest daily report.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = { vm.generateDailyReport() },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ott40_generate_report_button")
                    ) { Text("Generate Daily Business Report") }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text("Immutable OTT Governance Audit Logs (${state.auditLogs.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(state.auditLogs.take(25), key = { it.auditId }) { log ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("[${log.severity}] ${log.actionCategory} • ${log.actor}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Text(log.summary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun OwnerSwitchRow(
    label: String,
    checked: Boolean,
    tag: String,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            modifier = Modifier.testTag(tag)
        )
    }
}
