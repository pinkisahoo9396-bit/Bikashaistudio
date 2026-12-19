package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.Phase52ZeroCostStatus as S
import com.example.ui.theme.*
import com.example.zerocost52.Phase52ZeroCostGeniusViewModel
import com.example.zerocost52.Phase52ZeroCostUiState

/**
 * Tab 1: 12-Step BIKASH Supreme Problem Solver + Paid Service Alternative Intelligence.
 */
@Composable
fun Phase52ProblemSolverTab(
    state: Phase52ZeroCostUiState,
    viewModel: Phase52ZeroCostGeniusViewModel
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().testTag("phase52_problem_solver_list")
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, CyberCyan),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "PAID SERVICE ALTERNATIVE INTELLIGENCE",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = CyberCyan
                    )
                    Text(
                        text = "Compares legal free alternatives, open-source self-hosting, startup credits & CPU vs GPU trade-offs. Never bypasses paywalls or calls limited trials unlimited.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        Button(
                            onClick = { viewModel.queryPaidAlternatives("video gpu rendering") },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("phase52_alt_query_gpu_btn")
                        ) { Text("GPU & Video Free Alt") }
                        OutlinedButton(
                            onClick = { viewModel.queryPaidAlternatives("storage cdn transcoding") },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("phase52_alt_query_cdn_btn")
                        ) { Text("OTT & CDN Free Alt") }
                        OutlinedButton(
                            onClick = { viewModel.queryPaidAlternatives("voice music lipsync") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Voice & Music Alt") }
                    }
                    if (state.latestAlternativeIntelReport.isNotBlank()) {
                        Surface(
                            color = StudioBackground,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().testTag("phase52_alt_intel_box")
                        ) {
                            Text(
                                text = state.latestAlternativeIntelReport,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "BIKASH SUPREME PROBLEM SOLVER (12-STEP KNOWLEDGE BASE)",
                style = MaterialTheme.typography.labelLarge,
                color = CinemaGold,
                fontWeight = FontWeight.Bold
            )
        }

        items(state.problems, key = { it.problemId }) { prob ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = prob.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Phase52StatusPill(prob.honestStatus)
                    }
                    Text("Step ${prob.currentStepIndex}/12 • Root Cause: ${prob.rootCauseAnalysis}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text("Free Alternatives: ${prob.freeAlternativesSummary}", style = MaterialTheme.typography.bodySmall, color = CyberCyan)
                    Text("Design: ${prob.independentSolutionDesign}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    if (prob.failedApproachesCsv.isNotBlank()) {
                        Text(
                            text = "Blocked Failed Approach (No Repeat): ${prob.failedApproachesCsv}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Button(
                        onClick = { viewModel.solveProblemCase(prob.problemCode) },
                        enabled = !state.isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("phase52_solve_${prob.problemCode.lowercase()}_btn")
                    ) {
                        Icon(Icons.Default.Psychology, contentDescription = "Run 12-Step Solver")
                        Spacer(Modifier.width(6.dp))
                        Text("Run 12-Step Zero-Cost Solver", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Tab 2: 19 Free Technology Discovery Domains + 10 Original BIKASH Free Open-Source Engines.
 */
@Composable
fun Phase52FreeTechAndEnginesTab(state: Phase52ZeroCostUiState) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().testTag("phase52_freetech_engines_list")
    ) {
        item {
            Text(
                text = "10 INDEPENDENT BIKASH FREE OPEN-SOURCE ENGINES",
                style = MaterialTheme.typography.labelLarge,
                color = CinemaGold,
                fontWeight = FontWeight.Bold
            )
        }
        items(state.bikashFreeEngines, key = { it.engineId }) { eng ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(eng.engineName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = CinemaGold, modifier = Modifier.weight(1f))
                        Phase52StatusPill(eng.honestStatus)
                    }
                    Text(eng.missionSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    Text("License: ${eng.dependencyLicenses} • Commercial: ${if (eng.commercialUsePermitted) "YES" else "RESTRICTED"}", style = MaterialTheme.typography.labelSmall, color = NeonEmerald)
                    Text("Compute Truth: ${eng.computeRequirementNote}", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                    Text("Limits: ${eng.technicalLimitations}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
        }

        item {
            Text(
                text = "19 FREE TECHNOLOGY DISCOVERY DOMAINS (REALISTIC QUOTAS & LICENSES)",
                style = MaterialTheme.typography.labelLarge,
                color = CyberCyan,
                fontWeight = FontWeight.Bold
            )
        }
        items(state.freeTechResources, key = { it.resourceId }) { res ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${res.domainCategory}: ${res.resourceName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Phase52StatusPill(res.honestStatus)
                    }
                    Text("Quota: ${res.actualQuotaDetails}", style = MaterialTheme.typography.bodySmall, color = NeonEmerald)
                    Text("License: ${res.licenseType} • Commercial: ${if (res.commercialUsePermitted) "YES" else "VERIFY"} • Expiry: ${res.expiryOrTrialWindow}", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                    Text("Limits: ${res.technicalLimitations}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
        }
    }
}

/**
 * Tab 3: 10 Global Partnership Tracks + 9 Free Resource / Grant Applications.
 */
@Composable
fun Phase52PartnersAndGrantsTab(
    state: Phase52ZeroCostUiState,
    viewModel: Phase52ZeroCostGeniusViewModel
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().testTag("phase52_partners_grants_list")
    ) {
        item {
            Text(
                text = "10 AUTONOMOUS GLOBAL PARTNERSHIP TRACKS (ZERO FABRICATED DEALS)",
                style = MaterialTheme.typography.labelLarge,
                color = CinemaGold,
                fontWeight = FontWeight.Bold
            )
        }
        items(state.partnerships, key = { it.partnerId }) { partner ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${partner.organizationName} (${partner.category})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Phase52StatusPill(partner.honestStatus)
                    }
                    Text("Program: ${partner.officialProgramName}", style = MaterialTheme.typography.bodySmall, color = CinemaGold)
                    Text("Benefits: ${partner.potentialCreditsAndBenefits}", style = MaterialTheme.typography.bodySmall, color = NeonEmerald)
                    Text("Eligibility: ${partner.eligibilityRequirements}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text("Sender: ${partner.senderEmail} • Tracking: ${partner.responseTrackingStatus}", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                    OutlinedButton(
                        onClick = { viewModel.preparePartnerOutreach(partner.partnerCode) },
                        enabled = !state.isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("phase52_partner_${partner.partnerCode.lowercase()}_btn")
                    ) {
                        Icon(Icons.Default.Email, contentDescription = "Prepare Partnership Dossier", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Prepare Truthful 10-Step Dossier (Owner Gate)")
                    }
                }
            }
        }

        item {
            Text(
                text = "9 FREE RESOURCE & GRANT APPLICATION TRACKS (VERIFIED FACTS ONLY)",
                style = MaterialTheme.typography.labelLarge,
                color = CyberCyan,
                fontWeight = FontWeight.Bold
            )
        }
        items(state.grantApplications, key = { it.applicationId }) { grant ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(grant.programName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Phase52StatusPill(grant.honestStatus)
                    }
                    Text("Benefits: ${grant.benefitsSummary}", style = MaterialTheme.typography.bodySmall, color = NeonEmerald)
                    Text("Awarded: $${"%.2f".format(grant.creditsAwardedUsd)} • Used: $${"%.2f".format(grant.creditsUsedUsd)} • Remaining: $${"%.2f".format(grant.remainingCreditsUsd)}", style = MaterialTheme.typography.labelSmall, color = CinemaGold)
                    Text("Verified Facts: ${grant.verifiedCompanyFactsUsed}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    OutlinedButton(
                        onClick = { viewModel.prepareGrantPackage(grant.applicationCode) },
                        enabled = !state.isBusy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("Verify & Queue Grant Application")
                    }
                }
            }
        }
    }
}

/**
 * Tab 4: 6-Level Zero-Cost Infrastructure Architecture + Isolated Zero-DCL Self-Developing AI System.
 */
@Composable
fun Phase52InfraAndSelfDevTab(
    state: Phase52ZeroCostUiState,
    viewModel: Phase52ZeroCostGeniusViewModel
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().testTag("phase52_infra_selfdev_list")
    ) {
        item {
            Text(
                text = "6-LEVEL ZERO-COST INFRASTRUCTURE PRIORITY LADDER",
                style = MaterialTheme.typography.labelLarge,
                color = CinemaGold,
                fontWeight = FontWeight.Bold
            )
        }
        items(state.infraLevels, key = { it.planId }) { lvl ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, if (lvl.workloadsAutoPaused) MaterialTheme.colorScheme.error else NeonEmerald.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(lvl.levelTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Phase52StatusPill(lvl.honestStatus)
                    }
                    Text(lvl.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text(
                        text = "Usage: ${lvl.currentUsagePercent}% (Auto-Pause @ ${lvl.autoPauseThresholdPercent}%) • Auto-Paused: ${lvl.workloadsAutoPaused}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (lvl.workloadsAutoPaused) MaterialTheme.colorScheme.error else CyberCyan
                    )
                    Text(
                        text = "Actual: INR ${"%.2f".format(lvl.actualVerifiedCostInr)} • Est.: INR ${"%.2f".format(lvl.estimatedMonthlyCostInr)} • Quota: ${lvl.availableFreeQuota}",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonEmerald
                    )
                    if (lvl.levelNumber == 2) {
                        OutlinedButton(
                            onClick = { viewModel.triggerAutoPauseCheck(2, 85) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("phase52_test_autopause_btn")
                        ) {
                            Text("Test Auto-Pause Guard (Simulate 85% Free Quota)")
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "SELF-DEVELOPING AI SYSTEM (ISOLATED TEST • ROLLBACK • ZERO DCL)",
                style = MaterialTheme.typography.labelLarge,
                color = CyberCyan,
                fontWeight = FontWeight.Bold
            )
        }
        items(state.selfDevImprovements, key = { it.improvementId }) { imp ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("[${imp.auditCategory}] ${imp.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Phase52StatusPill(imp.honestStatus)
                    }
                    Text("Finding: ${imp.technicalFinding}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text("Isolated Fix: ${imp.proposedIsolatedFix}", style = MaterialTheme.typography.bodySmall, color = CyberCyan)
                    Text("Rollback Snapshot: ${imp.rollbackSnapshotTag} • Zero DCL: ${!imp.usesDynamicCodeLoading}", style = MaterialTheme.typography.labelSmall, color = NeonEmerald)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.verifySelfDevFix(imp.improvementCode) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Verify Isolated") }
                        OutlinedButton(
                            onClick = { viewModel.rollbackSelfDevFix(imp.improvementCode) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Rollback") }
                    }
                }
            }
        }
    }
}

/**
 * Tab 5: Financial Protection, Owner Bikash Kumar Naik Controls, Approval Gates & Audit Ledger.
 */
@Composable
fun Phase52SafetyAndOwnerTab(
    state: Phase52ZeroCostUiState,
    viewModel: Phase52ZeroCostGeniusViewModel
) {
    val ctrl = state.control
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().testTag("phase52_safety_owner_list")
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "FINANCIAL PROTECTION & OWNER CONTROL (BIKASH KUMAR NAIK)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = CinemaGold
                    )
                    Text(
                        text = "Hard-Locked Protections: Zero Independent Paid Subscriptions • Zero Unauthorized GPU Rentals • Zero Unauthorized Accounts • Zero Payment Bypasses • Zero Hidden Costs • Zero Fabricated Credits.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Emergency Zero-Cost Shutdown", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                            Text("Halts all Phase 52 autonomous discovery, outreach & optimization immediately.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = ctrl?.emergencyShutdownActive == true,
                            onCheckedChange = { viewModel.setEmergencyShutdown(it) },
                            modifier = Modifier.testTag("phase52_emergency_shutdown_switch")
                        )
                    }
                    Button(
                        onClick = { viewModel.testFinancialProtectionGuard() },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = StudioBackground),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("phase52_financial_guard_btn")
                    ) {
                        Icon(Icons.Default.Security, contentDescription = "Verify Financial Protection Guard")
                        Spacer(Modifier.width(6.dp))
                        Text("Verify Unauthorized GPU Spend Block", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Text(
                text = "OWNER APPROVAL GATES (${state.approvalGates.size})",
                style = MaterialTheme.typography.labelLarge,
                color = CinemaGold,
                fontWeight = FontWeight.Bold
            )
        }
        items(state.approvalGates, key = { it.gateId }) { gate ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(gate.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Phase52StatusPill(gate.status)
                    }
                    Text(gate.reasonAndRiskSummary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text("Actual Cost: INR ${"%.2f".format(gate.actualCostInr)} • Est. Cost: INR ${"%.2f".format(gate.estimatedCostInr)}", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                    if (gate.status == S.WAITING_FOR_APPROVAL) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.resolveApprovalGate(gate.gateId, true) },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = StudioBackground),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Owner Approve") }
                            OutlinedButton(
                                onClick = { viewModel.resolveApprovalGate(gate.gateId, false) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Reject") }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "RECENT ZERO-COST AUDIT LEDGER (${state.auditLogs.size})",
                style = MaterialTheme.typography.labelLarge,
                color = CyberCyan,
                fontWeight = FontWeight.Bold
            )
        }
        items(state.auditLogs.take(15), key = { it.auditId }) { log ->
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("[${log.severity}] ${log.actor} • ${log.category}", style = MaterialTheme.typography.labelSmall, color = CinemaGold, fontWeight = FontWeight.Bold)
                    Text(log.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
