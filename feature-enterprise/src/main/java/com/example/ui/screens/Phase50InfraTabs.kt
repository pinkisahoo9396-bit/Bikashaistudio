package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.infra50.Phase50GlobalInfraUiState
import com.example.infra50.Phase50GlobalInfraViewModel
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun Phase50FreeResourcesTab(
    state: Phase50GlobalInfraUiState,
    viewModel: Phase50GlobalInfraViewModel
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("phase50_resources_list")
    ) {
        item {
            Text(
                text = "Global Resource Intelligence Database (${state.resources.size} Categories)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = CinemaGold
            )
            Text(
                text = "Strict Honesty Policy: Limited free trials are explicitly flagged and NEVER listed as permanent free infrastructure.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        items(state.resources, key = { it.resourceId }) { res ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(
                    1.dp,
                    if (res.isLimitedTrial) CinemaGold.copy(alpha = 0.55f) else CyberCyan.copy(alpha = 0.35f)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("phase50_resource_${res.providerCode}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${res.providerName} • ${res.categoryCode.replace("_", " ")}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        HonestStatusPill(res.honestStatus)
                    }
                    Text(res.programTitle, style = MaterialTheme.typography.labelMedium, color = CyberCyan)
                    Text(
                        text = if (res.isLimitedTrial) "TRIAL WARNING: ${res.durationLabel}" else "TIER: ${res.durationLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (res.isLimitedTrial) Color(0xFFFFC168) else NeonEmerald
                    )
                    Text("Free Quota: ${res.actualFreeQuota}", style = MaterialTheme.typography.bodySmall, color = Color.White)
                    Text("Limits: ${res.usageLimitsNote}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text("Account: ${res.accountConnectionStatus} • App Status: ${res.applicationStatus}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text("Exit Plan: ${res.exitMigrationPlan}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = { viewModel.prepareGrantApplication(res.providerCode) },
                        border = BorderStroke(1.dp, CinemaGold),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("phase50_grant_btn_${res.providerCode}")
                    ) {
                        Text("Prepare Honest Grant Application", color = CinemaGold, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun Phase50StorageAndCdnTab(
    state: Phase50GlobalInfraUiState,
    viewModel: Phase50GlobalInfraViewModel
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("phase50_storage_cdn_list")
    ) {
        item {
            Text(
                text = "BIKASH STORAGE ENGINE — Provider-Independent Adapters (${state.storageAdapters.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = CinemaGold
            )
            Text(
                text = "Copyrighted/confidential masters are strictly blocked from third-party upload without explicit Owner authorization.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        items(state.storageAdapters, key = { it.adapterId }) { adapter ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("phase50_storage_${adapter.adapterCode}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(adapter.providerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                        HonestStatusPill(adapter.honestStatus)
                    }
                    Text("${adapter.protocolStandard} • Quota: ${adapter.freeQuotaSummary}", style = MaterialTheme.typography.bodySmall, color = CyberCyan)
                    Text("Connected: ${if (adapter.accountConnected) "YES" else "NOT CONNECTED"} • Copyright Upload Auth: ${if (adapter.copyrightUploadAuthorized) "AUTHORIZED" else "LOCKED"}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text("DR Plan: ${adapter.backupDrPlanSummary}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    OutlinedButton(
                        onClick = { viewModel.testStorageUploadGuard(adapter.adapterCode) },
                        border = BorderStroke(1.dp, CinemaGold),
                        modifier = Modifier.padding(top = 4.dp).heightIn(min = 48.dp).testTag("phase50_upload_guard_${adapter.adapterCode}")
                    ) {
                        Text("Test Copyright Upload Guard", color = CinemaGold, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "BIKASH GLOBAL DELIVERY ENGINE — Multi-CDN Adapters (${state.cdnAdapters.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = CinemaGold
            )
        }

        items(state.cdnAdapters, key = { it.cdnId }) { cdn ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, if (cdn.recommendedPrimary) NeonEmerald else CinemaGold.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("phase50_cdn_${cdn.cdnCode}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (cdn.recommendedPrimary) "${cdn.providerName} (PRIMARY)" else cdn.providerName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        HonestStatusPill(cdn.honestStatus)
                    }
                    Text("Free Tier: ${cdn.freeTierSummary}", style = MaterialTheme.typography.bodySmall, color = CyberCyan)
                    Text("Limits & ToS: ${cdn.usageLimitNote}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text("Geo Delivery: ${cdn.geoDeliveryStrategy}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun Phase50TranscodeAndTvTab(
    state: Phase50GlobalInfraUiState,
    viewModel: Phase50GlobalInfraViewModel
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("phase50_transcode_tv_list")
    ) {
        item {
            Text(
                text = "BIKASH VISION TRANSCODING ENGINE (${state.transcodingJobs.size} Jobs)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = CinemaGold
            )
            Text(
                text = "4K/HDR Honesty Gate: Strictly refuses 4K/HDR claims unless source, pipeline, and playback ALL verify support.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        items(state.transcodingJobs, key = { it.jobId }) { job ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("phase50_transcode_${job.jobId}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(job.assetTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                        HonestStatusPill(job.honestStatus)
                    }
                    Text("Source: ${job.sourceResolution} • Codecs: ${job.targetCodecsCsv}", style = MaterialTheme.typography.bodySmall, color = CyberCyan)
                    Text("ABR: ${job.abrLadderSummary}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text("License Audit: ${job.openSourceToolingNote}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text("4K/HDR Claimed: ${if (job.claimed4kHdrOutput) "VERIFIED" else "NO (HONESTY GATE)"} • Status: ${job.queueStatus}", style = MaterialTheme.typography.labelSmall, color = NeonEmerald)
                    OutlinedButton(
                        onClick = { viewModel.test4kHdrGate(job.jobId) },
                        border = BorderStroke(1.dp, CinemaGold),
                        modifier = Modifier.padding(top = 4.dp).heightIn(min = 48.dp).testTag("phase50_4k_gate_${job.jobId}")
                    ) {
                        Text("Test 4K/HDR Honesty Gate", color = CinemaGold, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Smart TV App Development Dept — PaAbXstreem (${state.smartTvBuilds.size} Platforms)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = CinemaGold
            )
        }

        items(state.smartTvBuilds, key = { it.buildId }) { tv ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("phase50_tv_${tv.platformCode}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(tv.platformName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                        HonestStatusPill(tv.honestStatus)
                    }
                    Text("Build Status: ${tv.buildPackageStatus} • Published: ${if (tv.publishedToStore) "YES" else "NO"}", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                    Text("Remaining: ${tv.remainingRequirements}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    OutlinedButton(
                        onClick = { viewModel.testSmartTvPublishGate(tv.platformCode) },
                        border = BorderStroke(1.dp, CyberCyan),
                        modifier = Modifier.padding(top = 4.dp).heightIn(min = 48.dp).testTag("phase50_tv_publish_${tv.platformCode}")
                    ) {
                        Text("Test Store Publish Gate", color = CyberCyan, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun Phase50RightsAndCostTab(
    state: Phase50GlobalInfraUiState,
    viewModel: Phase50GlobalInfraViewModel
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("phase50_rights_cost_list")
    ) {
        item {
            Text(
                text = "Zero-Cost-First 4-Level Cost Controller (${state.costControls.size} Layers)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = CinemaGold
            )
            Text(
                text = "Priority: L1 Free/Existing -> L2 Grants/Credits -> L3 Open-Source Low-Cost -> L4 Owner-Approved Paid.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        items(state.costControls, key = { it.costId }) { cost ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("phase50_cost_${cost.costLayerCode}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${cost.displayName} (Level ${cost.currentPriorityLevel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                        HonestStatusPill(cost.honestStatus)
                    }
                    Text(
                        text = String.format(Locale.US, "Verified Spend: INR %.2f / Limit: INR %.2f", cost.verifiedActualSpendInr, cost.ownerMonthlyLimitInr),
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonEmerald
                    )
                    Text("Strategy: ${cost.providerRecommendation}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    OutlinedButton(
                        onClick = { viewModel.testPaidPurchaseGuard(cost.costLayerCode) },
                        border = BorderStroke(1.dp, CinemaGold),
                        modifier = Modifier.padding(top = 4.dp).heightIn(min = 48.dp).testTag("phase50_cost_guard_${cost.costLayerCode}")
                    ) {
                        Text("Test Level-4 Paid Purchase Guard", color = CinemaGold, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Global Distribution Rights & Partnerships (${state.rightsPartners.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = CinemaGold
            )
        }

        items(state.rightsPartners, key = { it.partnerId }) { partner ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("phase50_partner_${partner.partnerCode}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(partner.partnerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                        HonestStatusPill(partner.honestStatus)
                    }
                    Text("Contact: ${partner.officialContactChannel} • Territory: ${partner.territoryCoverage}", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                    Text("Rev Share: ${partner.revenueShareComparison}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text("Risk/Benefit: ${partner.riskAndBenefitAnalysis}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    OutlinedButton(
                        onClick = { viewModel.preparePartnerProposal(partner.partnerCode) },
                        border = BorderStroke(1.dp, CyberCyan),
                        modifier = Modifier.padding(top = 4.dp).heightIn(min = 48.dp).testTag("phase50_partner_btn_${partner.partnerCode}")
                    ) {
                        Text("Prepare Proposal (Owner Lock)", color = CyberCyan, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun Phase50OwnerControlTab(
    state: Phase50GlobalInfraUiState,
    viewModel: Phase50GlobalInfraViewModel
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().testTag("phase50_owner_control_list")
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (state.control.emergencyShutdownActive) Color(0xFF421212) else StudioSurface
                ),
                border = BorderStroke(1.5.dp, Color(0xFFFF6B6B)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(14.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "EMERGENCY INFRASTRUCTURE SHUTDOWN",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFF9A9A)
                        )
                        Text(
                            text = "Owner Bikash Kumar Naik Kill Switch: immediately halts 14-step infra engine, background workers & automated actions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = state.control.emergencyShutdownActive,
                        onCheckedChange = { viewModel.toggleEmergencyShutdown(it) },
                        modifier = Modifier.testTag("phase50_emergency_shutdown_switch")
                    )
                }
            }
        }

        item {
            Text(
                text = "Owner Approval Gates (${state.approvalGates.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = CinemaGold
            )
        }

        if (state.approvalGates.isEmpty()) {
            item {
                Text(
                    text = "No pending Owner approval gates yet. Trigger a paid purchase, store publish, or upload guard to test gate creation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        } else {
            items(state.approvalGates, key = { it.gateId }) { gate ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = StudioSurface),
                    border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("phase50_gate_${gate.gateId}")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(gate.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                            HonestStatusPill(gate.status)
                        }
                        Text(gate.hindiExplanation, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        if (gate.status == "OWNER_APPROVAL_REQUIRED") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.resolveGate(gate.gateId, approve = true) },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = StudioBackground),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("phase50_gate_approve_${gate.gateId}")
                                ) {
                                    Text("Approve", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.resolveGate(gate.gateId, approve = false) },
                                    border = BorderStroke(1.dp, Color(0xFFFF7A7A)),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("phase50_gate_reject_${gate.gateId}")
                                ) {
                                    Text("Reject", color = Color(0xFFFF7A7A))
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Immutable Infrastructure & Security Audit Log (${state.auditLogs.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = CyberCyan
            )
        }

        items(state.auditLogs.take(25), key = { it.auditId }) { log ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(
                    1.dp,
                    when (log.severity) {
                        "CRITICAL" -> Color(0xFFFF6B6B)
                        "WARNING" -> CinemaGold
                        else -> CyberCyan.copy(alpha = 0.25f)
                    }
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("${log.category} • ${log.actor} • ${log.severity}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = CinemaGold)
                    Text(log.summary, style = MaterialTheme.typography.bodySmall, color = Color.White)
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
