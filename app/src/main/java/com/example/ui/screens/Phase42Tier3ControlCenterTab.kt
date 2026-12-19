package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ott40.OttContentFormat
import com.example.tier3.Tier2DependencyGateCheck
import com.example.tier3.Tier3ControlCenterSection
import com.example.tier3.Tier3CrewDepartmentStatus
import com.example.tier3.Tier3MovieFactoryRunResult
import com.example.tier3.Tier3OperationalReadiness
import com.example.tier3.Tier3OperationsSnapshot
import com.example.tier3.Tier3QualityEvaluationItem
import com.example.tier3.Tier3QualityReworkTicket
import com.example.tier3.Tier3SystemStatusCard
import com.example.tier3.Tier3TruthStatus
import com.example.tier3.brain.CompanyBrainCommandCenterSnapshot
import com.example.tier3.brain.ProjectOrchestrationReport
import com.example.tier3.production.Tier32CommandCenterSnapshot
import com.example.tier3.production.Tier32MovieProductionReport
import java.util.Locale

private val TIER3_FACTORY_FORMATS = listOf(
    OttContentFormat.FEATURE_FILM,
    OttContentFormat.WEB_SERIES,
    OttContentFormat.DAILY_SERIAL,
    OttContentFormat.MICRO_DRAMA,
    OttContentFormat.TRAILER_TEASER
)

/**
 * TIER 3 CONTROL CENTER TAB — Integrated directly inside the existing Supreme AI CEO dashboard.
 * Unifies all 16 requested operational domains, the mandatory 7-check Tier 2 Dependency Gate,
 * the One-Click Movie Factory, 18-Crew Multi-Agent Registry, 10-Dimension QC + Department Rework Routing,
 * PaAbXstreem OTT, Global Distribution, Zero-Cost Research, Finance Guard, and Rollback Health.
 */
@Composable
fun Ceo42Tier3ControlCenterTab(
    snapshot: Tier3OperationsSnapshot?,
    lastFactoryRun: Tier3MovieFactoryRunResult?,
    isBusy: Boolean,
    onRefreshTier3: () -> Unit,
    onRunMovieFactory: (concept: String, format: OttContentFormat, languageCode: String) -> Unit,
    onSelectCeoTab: (Int) -> Unit,
    onOpenRoute: (String) -> Unit,
    companyBrain31: CompanyBrainCommandCenterSnapshot? = null,
    companyBrain31LastReport: ProjectOrchestrationReport? = null,
    onRefreshCompanyBrain31: () -> Unit = {},
    onOrchestrateCompanyBrain31: (title: String, objective: String) -> Unit = { _, _ -> },
    onResolveBrain31TaskApproval: (taskId: String, approved: Boolean) -> Unit = { _, _ -> },
    tier32Snapshot: Tier32CommandCenterSnapshot? = null,
    tier32LastReport: Tier32MovieProductionReport? = null,
    onDetectTier32Capabilities: () -> Unit = {},
    onLaunchTier32Production: (concept: String, format: OttContentFormat, languageCode: String) -> Unit = { _, _, _ -> },
    onLaunchTier32FullFactory: (com.example.tier3.production.OneClickMovieBrief) -> Unit = {},
    tier321AcceptanceReport: com.example.tier3.production.Tier321FirstFilmAcceptanceReport? = null,
    onRunTier321Acceptance: () -> Unit = {},
    onResolveTier32OwnerReview: (approved: Boolean, rightsVerified: Boolean) -> Unit = { _, _ -> },
    entertainmentIndustrySnapshot: com.example.supremeceo42.SupremeEntertainmentIndustrySnapshot? = null,
    onRefreshEntertainmentIndustry: () -> Unit = {},
    onLaunchCharacterToMovie: (com.example.supremeceo42.CharacterToMovieRequest) -> Unit = {},
    onRunDaily0600AmSchedule: () -> Unit = {},
    onPackageOttStreaming: (String) -> Unit = {}
) {
    var conceptInput by rememberSaveable { mutableStateOf("अड्या: सूर्योदय की पुकार (Adya: Call of Dawn)") }
    var selectedFormatIndex by rememberSaveable { mutableStateOf(0) }
    var selectedSectionId by rememberSaveable { mutableStateOf(Tier3ControlCenterSection.COMPANY_OVERVIEW.id) }
    val selectedFormat = TIER3_FACTORY_FORMATS[selectedFormatIndex.coerceIn(0, TIER3_FACTORY_FORMATS.lastIndex)]

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ceo42_tier3_control_center"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. HERO CARD + MANDATORY TIER 2 DEPENDENCY GATE BANNER
        item(key = "t3_hero") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tier3_hero_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MovieFilter,
                                contentDescription = "Tier 3 Autonomous Cinema Operations",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "TIER 3 • Supreme Cinema OS",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        val gateLive = snapshot?.operationalReadiness == Tier3OperationalReadiness.LIVE_OPERATIONAL
                        Surface(
                            color = if (gateLive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (gateLive) "LIVE OPERATIONAL" else "TIER 2 GATE BLOCKED",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (gateLive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (snapshot != null) {
                        Text(
                            text = snapshot.operationalReadiness.summaryHindi,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val pct = String.format(Locale.US, "%.1f%%", snapshot.verifiedCompletionPercent)
                        Text(
                            text = "Verified Tier 3 Completion: $pct • Tier 2 Gate: ${snapshot.dependencyGate.livePassedCount}/7 Live • Budget: ₹${String.format(Locale.US, "%.2f", snapshot.financeResource.actualSpendInr)} / ₹${String.format(Locale.US, "%.2f", snapshot.financeResource.budgetLimitInr)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        LinearProgressIndicator(
                            progress = { (snapshot.verifiedCompletionPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = snapshot.completionFormulaExplanation,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Env: ${snapshot.runtimeEnvironment} • Room Projects: ${snapshot.roomMovieProjectsCount} • Char DNA: ${snapshot.roomCharacterDnaCount} • Pending Owner Approvals: ${snapshot.pendingOwnerApprovalsCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Tap Refresh to load unified Tier 3 operations telemetry across all 12 systems.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    OutlinedButton(
                        onClick = onRefreshTier3,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("tier3_refresh_snapshot_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh Tier 3 Unified Operations",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Refresh Tier 3 Unified Snapshot & Dependency Gate")
                    }
                }
            }
        }

        // 2. ALL 16 TIER 3 CONTROL CENTER DOMAIN CHIPS (Unified Navigation + Focus — Zero Fake Buttons)
        item(key = "t3_16_domains") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Unified 16-Domain Control Strip",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("tier3_16_sections_strip")
                ) {
                    items(Tier3ControlCenterSection.entries, key = { it.id }) { section ->
                        FilterChip(
                            selected = selectedSectionId == section.id,
                            onClick = {
                                selectedSectionId = section.id
                                section.mappedRoute?.let { onOpenRoute(it) }
                                section.mappedCeoTabIndex?.let { tabIdx ->
                                    if (section == Tier3ControlCenterSection.OWNER_APPROVAL_CENTER ||
                                        section == Tier3ControlCenterSection.BLOCKER_MANAGEMENT ||
                                        section == Tier3ControlCenterSection.MEDIA_GENERATION
                                    ) {
                                        onSelectCeoTab(tabIdx)
                                    }
                                }
                            },
                            label = { Text(section.shortTitle, maxLines = 1) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("tier3_section_chip_${section.id}")
                        )
                    }
                }
            }
        }

        // 3. ONE-CLICK MOVIE FACTORY (REAL ROOM + 18-CREW + 10-DIM QC + PAABXSTREEM OTT DRAFT)
        item(key = "t3_factory") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tier3_movie_factory_card"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "One-Click Movie Factory (Room + 18-Crew + 10-Dim QC + PaAbXstreem)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    OutlinedTextField(
                        value = conceptInput,
                        onValueChange = { conceptInput = it },
                        label = { Text("Film / Series / Micro-Drama Concept") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tier3_factory_concept_input")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TIER3_FACTORY_FORMATS.indices.toList(), key = { TIER3_FACTORY_FORMATS[it].code }) { idx ->
                            val fmt = TIER3_FACTORY_FORMATS[idx]
                            FilterChip(
                                selected = selectedFormatIndex == idx,
                                onClick = { selectedFormatIndex = idx },
                                label = { Text(fmt.label, maxLines = 1) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("tier3_format_${fmt.code}")
                            )
                        }
                    }
                    Button(
                        onClick = { onRunMovieFactory(conceptInput, selectedFormat, "hi") },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("tier3_launch_movie_factory_button")
                    ) {
                        Text("Run One-Click Movie Factory (₹0.00 Safe Pipeline)")
                    }
                    lastFactoryRun?.let { run ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tier3_factory_last_result")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Last Run: ${run.title} (${run.format.label}) • Cost: ₹${String.format(Locale.US, "%.2f", run.actualCostInr)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Room Story=${run.roomStoryPersisted} • Char DNA=${run.roomCharacterDnaCount} • Shots=${run.roomStoryboardShotsCount} • QC Rework Tickets=${run.reworkTickets.size} • OTT Draft=${run.ottCatalogMovieId ?: "N/A"} (Owner Lock=${run.ottPublicReleaseBlockedPendingOwner})",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3B. TIER 3.1 — CENTRAL AI COMPANY BRAIN COMMAND CENTER (ALL 11 CONTROLS)
        item(key = "t31_company_brain") {
            Ceo42CompanyBrain31Panel(
                snapshot = companyBrain31,
                lastOrchestrationReport = companyBrain31LastReport,
                projectConcept = conceptInput,
                isBusy = isBusy,
                onRefreshBrain = onRefreshCompanyBrain31,
                onOrchestrateProject = onOrchestrateCompanyBrain31,
                onResolveTaskApproval = onResolveBrain31TaskApproval
            )
        }

        // 3C. TIER 3.2 — SUPREME ONE-CLICK MOVIE PRODUCTION & LIVE CAPABILITY ORCHESTRATOR
        item(key = "t32_live_movie_orchestrator") {
            Ceo42Tier32MovieOrchestratorPanel(
                snapshot = tier32Snapshot,
                lastReport = tier32LastReport,
                acceptanceReport321 = tier321AcceptanceReport,
                projectConcept = conceptInput,
                selectedFormat = selectedFormat,
                isBusy = isBusy,
                onDetectCapabilities = onDetectTier32Capabilities,
                onLaunchOneClickFactory = onLaunchTier32FullFactory,
                onRunTier321Acceptance = onRunTier321Acceptance,
                onResolveOwnerReview = onResolveTier32OwnerReview
            )
        }

        // 3D. MODULES 17 TO 30 — GLOBAL AUTONOMOUS ENTERTAINMENT INDUSTRY COMMAND PANEL
        item(key = "m17_30_global_entertainment") {
            Module17To30CommandPanel(
                snapshot = entertainmentIndustrySnapshot,
                isBusy = isBusy,
                onRefreshIndustry = onRefreshEntertainmentIndustry,
                onLaunchCharacterToMovie = onLaunchCharacterToMovie,
                onRunDaily0600AmSchedule = onRunDaily0600AmSchedule,
                onPackageOttStreaming = onPackageOttStreaming
            )
        }

        if (snapshot != null) {
            // 4. TIER 2 DEPENDENCY GATE (7 MANDATORY CHECKS)
            item(key = "t3_gate_hdr") {
                Text(
                    text = "Tier 2 Dependency Gate (${snapshot.dependencyGate.livePassedCount}/7 Live Ready)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items(snapshot.dependencyGate.checks, key = { it.id }) { check ->
                Tier2GateCard(check)
            }

            // 5. 10-DIMENSION SUPREME CINEMA QC & AUTO-ROUTED REWORK TICKETS
            item(key = "t3_qc_hdr") {
                Text(
                    text = "Supreme Cinema QC (10 Dimensions • ${snapshot.activeReworkTickets.size} Auto-Routed Rework Tickets)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items(snapshot.qualityEvaluations, key = { "qc_${it.dimension.number}" }) { qc ->
                Tier3QcCard(qc)
            }
            if (snapshot.activeReworkTickets.isNotEmpty()) {
                items(snapshot.activeReworkTickets, key = { it.ticketId }) { ticket ->
                    Tier3ReworkTicketCard(ticket)
                }
            }

            // 6. PAABXSTREEM OTT, GLOBAL DISTRIBUTION, RESEARCH, FINANCE & SELF-IMPROVEMENT CARDS
            item(key = "t3_ops_summaries") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OpsSummaryCard(
                        tag = "tier3_ott_summary_card",
                        icon = Icons.Default.Public,
                        title = "PaAbXstreem OTT & Global Distribution",
                        lines = listOf(
                            "OTT Catalog: ${snapshot.ottSummary.catalogMoviesCount} Movies • ${snapshot.ottSummary.catalogSeriesCount} Series • ${snapshot.ottSummary.scheduledReleasesCount} Scheduled",
                            "Formats: ${snapshot.ottSummary.supportedFormats.joinToString(", ")}",
                            "Rights Gate: ${snapshot.ottSummary.rightsVerifiedCount} Verified / ${snapshot.ottSummary.rightsPendingOwnerCount} Pending Owner • ${snapshot.ottSummary.publicReleaseGateStatus}",
                            "Global Territories: ${snapshot.globalDistribution.territoriesConfiguredCount} Configured (${snapshot.globalDistribution.liveTerritoriesCount} Live) • ${snapshot.globalDistribution.languagesTrackedCount} Language Tracks • ${snapshot.globalDistribution.bigScreenProfilesCount} Platform Profiles"
                        )
                    )
                    OpsSummaryCard(
                        tag = "tier3_research_finance_card",
                        icon = Icons.Default.AccountBalance,
                        title = "Autonomous Tech Research & ₹0.00 Finance Control",
                        lines = listOf(
                            "Open Models: ${snapshot.techResearch.openSourceModelsTracked.joinToString(" • ")}",
                            "Free Compute & Grants: ${snapshot.techResearch.freeTechResourcesInDb} Free Tech Items • ${snapshot.techResearch.grantTracksInDb} Grants • ${snapshot.techResearch.partnershipTracksInDb} Partnerships",
                            "Budget Cap: ₹${String.format(Locale.US, "%.2f", snapshot.financeResource.budgetLimitInr)} • Actual Spend: ₹${String.format(Locale.US, "%.2f", snapshot.financeResource.actualSpendInr)} • Paid Blocked: ${snapshot.financeResource.paidServicesBlockedWithoutOwner}"
                        )
                    )
                    OpsSummaryCard(
                        tag = "tier3_self_improvement_card",
                        icon = Icons.Default.HealthAndSafety,
                        title = "Self-Improvement, Rollback & Continuous QA",
                        lines = listOf(
                            "Active Baseline: ${snapshot.selfImprovement.latestStableVersionTag} • Rollback Snapshots: ${snapshot.selfImprovement.stableRollbackSnapshotsCount}",
                            "Self-Monitors: ${snapshot.selfImprovement.activeSelfMonitorsCount} • Tracked Improvements: ${snapshot.selfImprovement.selfDevImprovementsTrackedCount} • Test Weakening Blocked: ${snapshot.selfImprovement.testWeakeningBlocked}",
                            "Blockers Tracked: ${snapshot.blockerSnapshot.activeBlockerCount} Active / ${snapshot.blockerSnapshot.resolvedCount} Resolved"
                        )
                    )
                }
            }

            // 7. 12 MAJOR SYSTEMS REUSE & STATUS MATRIX
            item(key = "t3_12_systems_hdr") {
                Text(
                    text = "Tier 3 — 12 Major Systems Integration Matrix",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items(snapshot.twelveSystems, key = { "sys_${it.systemNumber}" }) { sys ->
                Tier3SystemCard(sys)
            }

            // 8. 18 SPECIALIST MULTI-AGENT CREW DEPARTMENTS
            item(key = "t3_18_crew_hdr") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Groups, contentDescription = "18 Specialist Crew Departments", modifier = Modifier.size(18.dp))
                    Text(
                        text = "Supreme Multi-Agent Crew (${snapshot.eighteenCrewDepartments.size} Departments)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            items(snapshot.eighteenCrewDepartments, key = { "crew_${it.department.number}" }) { crew ->
                Tier3CrewCard(crew)
            }
        }
    }
}

@Composable
private fun Tier2GateCard(check: Tier2DependencyGateCheck) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tier3_gate_check_${check.checkNumber}"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${check.checkNumber}. ${check.name}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(check.status)
            }
            Text("Evidence: ${check.evidence}", style = MaterialTheme.typography.bodySmall)
            if (!check.isLiveReady) {
                Text(
                    text = check.blockerDetail,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
        }
    }
}

@Composable
private fun Tier3QcCard(qc: Tier3QualityEvaluationItem) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tier3_qc_dim_${qc.dimension.number}"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${qc.dimension.number}. ${qc.dimension.title} (${qc.scoreOutOf100}/100)",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(qc.status)
            }
            Text(qc.evidence, style = MaterialTheme.typography.bodySmall)
            qc.reworkRoutedToDepartment?.let { dept ->
                Text(
                    text = "Rework Routed -> ${dept.title}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun Tier3ReworkTicketCard(ticket: Tier3QualityReworkTicket) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tier3_rework_${ticket.ticketId}"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Warning, contentDescription = "QC Rework Routed", tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(16.dp))
                Text(
                    text = "Rework Ticket -> ${ticket.assignedDepartment.title} (${ticket.failedDimension.title})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            Text(ticket.correctiveAction, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
        }
    }
}

@Composable
private fun OpsSummaryCard(
    tag: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    lines: List<String>
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            lines.forEach { line ->
                Text("• $line", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun Tier3SystemCard(sys: Tier3SystemStatusCard) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tier3_system_${sys.systemNumber}"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${sys.systemNumber}. ${sys.systemName}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(sys.truthStatus)
            }
            Text("Reused: ${sys.reusedExistingModules}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text(sys.liveMetricSummary, style = MaterialTheme.typography.bodySmall)
            Text("Gap/Next: ${sys.remainingGapOrBlocker}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Tier3CrewCard(crew: Tier3CrewDepartmentStatus) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tier3_crew_${crew.department.number}"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${crew.department.number}. ${crew.department.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(crew.status)
            }
            Text(crew.activeTaskSummary, style = MaterialTheme.typography.bodySmall)
            if (crew.pendingReworkCount > 0) {
                Text(
                    text = "Pending QC Rework Tasks: ${crew.pendingReworkCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun StatusPill(status: Tier3TruthStatus) {
    val bg = when (status) {
        Tier3TruthStatus.LIVE_VERIFIED -> MaterialTheme.colorScheme.primaryContainer
        Tier3TruthStatus.UNIT_TESTED, Tier3TruthStatus.CONFIGURED -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val fg = when (status) {
        Tier3TruthStatus.LIVE_VERIFIED -> MaterialTheme.colorScheme.onPrimaryContainer
        Tier3TruthStatus.UNIT_TESTED, Tier3TruthStatus.CONFIGURED -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onTertiaryContainer
    }
    Surface(color = bg, shape = RoundedCornerShape(6.dp)) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
