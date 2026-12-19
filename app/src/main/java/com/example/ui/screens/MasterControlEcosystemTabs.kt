package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.local.SecurityAuditLogEntity
import com.example.data.local.StudioNotificationEntity
import com.example.ecosystem.*
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.components.CoverageDashboard
import com.example.ui.components.ReadmeCoverageCard
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun MasterControlOverviewTab(
    snapshot: MasterControlSnapshot,
    activeProjectId: String,
    onNavigate: (AppScreen) -> Unit,
    onRefresh: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("mc_overview_summary_card")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LIVE PRODUCTION TELEMETRY",
                            color = NeonGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp
                        )
                        Text(
                            text = "Active Workspace: $activeProjectId • Scoped User: ${snapshot.scopedUserId}",
                            color = TextSecondary,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onRefresh,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("mc_overview_refresh_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Metrics", tint = CyberCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sync", color = CyberCyan, fontSize = 11.sp)
                    }
                }

                // 14 Required Metrics computed from live DB/Storage/Provider state
                val metrics = listOf(
                    Triple("Projects", "${snapshot.totalProjects}", NeonGold),
                    Triple("Active Prod.", "${snapshot.activeProductions}", CyberCyan),
                    Triple("Completed", "${snapshot.completedProductions}", NeonEmerald),
                    Triple("Failed Jobs", "${snapshot.failedProductionJobs}", if (snapshot.failedProductionJobs > 0) AdyaElectricRed else NeonEmerald),
                    Triple("Pending Tasks", "${snapshot.pendingTasks}", AdyaNeonOrange),
                    Triple("Total Scenes", "${snapshot.totalScenes}", TextPrimary),
                    Triple("Images", "${snapshot.generatedImages}", CyberCyan),
                    Triple("Videos", "${snapshot.generatedVideos}", NeonGold),
                    Triple("Audio Assets", "${snapshot.audioAssets}", NeonEmerald),
                    Triple("Render Jobs", "${snapshot.renderingJobs}", AdyaQuantumPurple),
                    Triple("Providers", "${snapshot.configuredProviders}/${snapshot.totalProviders}", NeonGold),
                    Triple("Credits Avail.", "${snapshot.availableCredits}", NeonEmerald),
                    Triple("Credits Used", "${snapshot.usedCredits}", AdyaNeonOrange),
                    Triple("Storage Used", String.format(Locale.US, "%.2f MB", snapshot.storageUsedMb), CyberCyan)
                )

                metrics.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { (label, value, color) ->
                            Surface(
                                color = StudioSurfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(0.5.dp, StudioCardBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(label, color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    Text(value, color = color, fontSize = 14.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Surface(
                    color = StudioBackground,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.5.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("API Connection Health: ${snapshot.apiHealthSummary}", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Reserved Credits: ${snapshot.reservedCredits} | Free Storage: ${String.format(Locale.US, "%.1f MB", snapshot.storageFreeMb)} | Unread Alerts: ${snapshot.unreadNotifications}",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        // CoverageDashboard with cinema-engine-coverage.svg + View Full Report link
        CoverageDashboard(
            onOpenDiagnostics = { onNavigate(AppScreen.DIAGNOSTIC_REPORT) },
            onOpenTelemetry = { onNavigate(AppScreen.ENGINE_TELEMETRY) }
        )

        // Dynamic README & JaCoCo Line Coverage Badge
        ReadmeCoverageCard(
            onOpenDiagnostics = null,
            onOpenTelemetry = null
        )

        // Quick navigation into dedicated Phase 7-11 studios
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SUBSYSTEM CONSOLES", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Black)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onNavigate(AppScreen.PRODUCTION_CONTROL_CENTER) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonGold),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("mc_nav_director_btn")
                    ) {
                        Text("Director Center", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { onNavigate(AppScreen.CREATIVE_CONTROL_ROOM) },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("mc_nav_creative_btn")
                    ) {
                        Text("Creative 2.0", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onNavigate(AppScreen.USER_DASHBOARD) },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("mc_nav_user_btn")
                    ) {
                        Text("Account & Export", color = TextPrimary, fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = { onNavigate(AppScreen.ADMIN_DASHBOARD) },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("mc_nav_admin_btn")
                    ) {
                        Text("Admin RBAC", color = NeonGold, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun Phase1To21AuditTab(
    report: Phase1To21AuditReport?,
    onRefresh: () -> Unit,
    onOpenPhase: (AppScreen) -> Unit
) {
    var filterMode by remember { mutableStateOf("ALL") }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.testTag("phase_1_to_21_audit_tab")
    ) {
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PHASE 21 • PHASES 1–21 LIVE AUDIT",
                            color = NeonEmerald,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = if (report != null) {
                                "${report.completeCount + report.optional3pCount}/21 Phases Operational (${report.completionPercent}%)"
                            } else {
                                "Evaluating Phases 1 through 21..."
                            },
                            color = TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    OutlinedButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("phase_audit_refresh_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Phase Audit", tint = CyberCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Verify", color = CyberCyan, fontSize = 11.sp)
                    }
                }

                if (report != null) {
                    LinearProgressIndicator(
                        progress = { report.completionPercent / 100f },
                        color = NeonEmerald,
                        trackColor = StudioSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val filters = listOf(
                            "ALL" to "All (${report.phases.size})",
                            "COMPLETE" to "Core Ready (${report.completeCount})",
                            "OPTIONAL" to "3P Optional (${report.optional3pCount})",
                            "SETUP" to "Setup (${report.needsSetupCount})"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            filters.forEach { (key, label) ->
                                FilterChip(
                                    selected = filterMode == key,
                                    onClick = { filterMode = key },
                                    label = { Text(label, fontSize = 10.sp) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        val visiblePhases = remember(report, filterMode) {
            val all = report?.phases.orEmpty()
            when (filterMode) {
                "COMPLETE" -> all.filter { it.status == PhaseReadinessStatus.COMPLETE }
                "OPTIONAL" -> all.filter { it.status == PhaseReadinessStatus.COMPLETE_WITH_OPTIONAL_3P }
                "SETUP" -> all.filter { it.status == PhaseReadinessStatus.NEEDS_SETUP }
                else -> all
            }
        }

        visiblePhases.forEach { item ->
            val badgeColor = when (item.status) {
                PhaseReadinessStatus.COMPLETE -> NeonEmerald
                PhaseReadinessStatus.COMPLETE_WITH_OPTIONAL_3P -> CyberCyan
                PhaseReadinessStatus.NEEDS_SETUP -> AdyaNeonOrange
            }
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.8.dp, badgeColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("phase_card_${item.phaseNumber}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.title,
                            color = TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = badgeColor.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = item.status.label,
                                color = badgeColor,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = item.moduleSummary,
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.liveDetail,
                            color = NeonGold,
                            fontSize = 9.sp,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { onOpenPhase(item.targetScreen) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("phase_open_${item.phaseNumber}")
                        ) {
                            Text("Open", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Unified20EnginesTab(
    engines: List<UnifiedEngineEntry>,
    onExecutePing: (Int) -> Unit,
    onOpenEngineWorkspace: (AppScreen) -> Unit
) {
    val registryEntries = remember(engines) {
        CinemaEngineRegistry.resolveWithLiveTelemetry(engines)
    }

    com.example.ui.components.CinemaEngineRegistryPanel(
        entries = registryEntries,
        onExecutePing = onExecutePing,
        onOpenEngineWorkspace = onOpenEngineWorkspace
    )
}

@Composable
fun ProvidersAndJobsTab(
    providers: List<UnifiedProviderAudit>,
    jobs: List<UnifiedProductionJob>,
    onTestProvider: (String) -> Unit,
    onOpenProviderConfig: () -> Unit,
    onPauseJob: (String) -> Unit,
    onResumeJob: (String) -> Unit,
    onRetryJob: (String) -> Unit,
    onCancelJob: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("GLOBAL AI PROVIDER MANAGER", color = NeonGold, fontSize = 12.sp, fontWeight = FontWeight.Black)
            TextButton(
                onClick = onOpenProviderConfig,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("mc_open_provider_cfg_btn")
            ) {
                Text("Configure Proxies", color = CyberCyan, fontSize = 11.sp)
            }
        }

        providers.forEach { p ->
            val color = if (p.isReadyToExecute) NeonEmerald else AdyaNeonOrange
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth().testTag("mc_provider_card_${p.providerId}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${p.name} (${p.mediaCategory})", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("Model: ${p.selectedModel} | Key: ${p.maskedCredentialLabel}", color = TextSecondary, fontSize = 10.sp)
                        }
                        Text(p.verifiedStatus, color = color, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                    Text(p.capabilitiesSummary, color = CyberCyan, fontSize = 9.sp)
                    Text(p.statusDetail, color = TextSecondary, fontSize = 10.sp)
                    Text(
                        text = "Requests: ${p.requestCount} | Errors: ${p.errorCount} | Cost: ${p.estimatedCostLabel}",
                        color = TextMuted,
                        fontSize = 9.sp
                    )
                    Button(
                        onClick = { onTestProvider(p.providerId) },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("mc_test_provider_${p.providerId}")
                    ) {
                        Text("Verify Real Connection", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        HorizontalDivider(color = StudioCardBorder)
        Text(
            text = "GLOBAL PRODUCTION JOB QUEUE (${jobs.size} across 11 categories)",
            color = NeonGold,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black
        )

        if (jobs.isEmpty()) {
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No production jobs queued yet. Jobs across Story, Screenplay, Image, Video, Voice, Music, Sound, VFX, Editing, and Rendering appear here.",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            jobs.forEach { job ->
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth().testTag("mc_job_card_${job.jobId}")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("[${job.category.label}] ${job.title}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("Project: ${job.projectId} • Source: ${job.sourceTable}", color = TextSecondary, fontSize = 9.sp)
                            }
                            Text(
                                text = "${job.status} (${job.progressPercent}%)",
                                color = if (job.status == "FAILED") AdyaElectricRed else if (job.status == "COMPLETED") NeonEmerald else NeonGold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Text("Duplicate Guard Hash: ${job.payloadHash}", color = TextMuted, fontSize = 9.sp)
                        job.errorMessage?.let { err ->
                            Text("Failure Recovery Info: $err", color = AdyaElectricRed, fontSize = 10.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (job.canPause) {
                                OutlinedButton(
                                    onClick = { onPauseJob(job.jobId) },
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text("Pause", fontSize = 10.sp)
                                }
                            }
                            if (job.canResume) {
                                OutlinedButton(
                                    onClick = { onResumeJob(job.jobId) },
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text("Resume", fontSize = 10.sp, color = NeonEmerald)
                                }
                            }
                            if (job.canRetry) {
                                OutlinedButton(
                                    onClick = { onRetryJob(job.jobId) },
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text("Retry", fontSize = 10.sp, color = NeonGold)
                                }
                            }
                            if (job.canCancel) {
                                OutlinedButton(
                                    onClick = { onCancelJob(job.jobId) },
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text("Cancel", fontSize = 10.sp, color = AdyaElectricRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AssetsAndProjectsTab(
    projects: List<ProjectIsolationSummary>,
    activeProjectId: String,
    assets: List<MasterAssetItem>,
    onSwitchProject: (String) -> Unit,
    onCreateIsolatedProject: (title: String, genre: String, language: String, duration: Int, style: String) -> Unit,
    onExportProjectJson: () -> Unit,
    onOpenVault: () -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("ISOLATED MOVIE PROJECTS (${projects.size})", color = NeonGold, fontSize = 12.sp, fontWeight = FontWeight.Black)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onExportProjectJson,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("mc_export_json_btn")
                ) {
                    Text("JSON Export", color = CyberCyan, fontSize = 10.sp)
                }
                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGold),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("mc_new_isolated_project_btn")
                ) {
                    Text("+ New Movie", color = StudioBackground, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        projects.forEach { proj ->
            val isActive = proj.projectId == activeProjectId
            Surface(
                color = if (isActive) StudioSurfaceVariant else StudioSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(if (isActive) 1.5.dp else 1.dp, if (isActive) NeonGold else StudioCardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSwitchProject(proj.projectId) }
                    .testTag("mc_project_card_${proj.projectId}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(proj.title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Black)
                        Text(
                            text = if (isActive) "ACTIVE" else proj.status,
                            color = if (isActive) NeonGold else CyberCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text("${proj.genre} • ${proj.language} • ${proj.durationMinutes} min • ${proj.projectId}", color = TextSecondary, fontSize = 10.sp)
                    Text(
                        text = "Scenes: ${proj.scenesCount} | Chars: ${proj.charactersCount} | Shots: ${proj.storyboardShotsCount} | Assets: ${proj.assetsCount} | Timeline: ${proj.timelineClipsCount} | Exports: ${proj.exportCount}",
                        color = CyberCyan,
                        fontSize = 9.sp
                    )
                }
            }
        }

        HorizontalDivider(color = StudioCardBorder)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("MASTER ASSET LIBRARY (13 CATEGORIES • ${assets.size})", color = NeonGold, fontSize = 12.sp, fontWeight = FontWeight.Black)
            TextButton(
                onClick = onOpenVault,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("mc_open_asset_vault_btn")
            ) {
                Text("Full Vault", color = CyberCyan, fontSize = 11.sp)
            }
        }

        val categoryCounts = remember(assets) {
            MasterAssetCategory.entries.map { cat -> cat to assets.count { it.category == cat } }
        }
        categoryCounts.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                pair.forEach { (cat, count) ->
                    Surface(
                        color = StudioSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(0.5.dp, StudioCardBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(cat.label, color = TextSecondary, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text("$count", color = if (count > 0) NeonEmerald else TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var genre by remember { mutableStateOf("Sci-Fi Thriller") }
        var language by remember { mutableStateOf("Hindi + English") }
        var style by remember { mutableStateOf("Anamorphic 70mm IMAX") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Isolated Movie Project", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Movie Title") }, singleLine = true)
                    OutlinedTextField(value = genre, onValueChange = { genre = it }, label = { Text("Genre") }, singleLine = true)
                    OutlinedTextField(value = language, onValueChange = { language = it }, label = { Text("Language") }, singleLine = true)
                    OutlinedTextField(value = style, onValueChange = { style = it }, label = { Text("Visual Style") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onCreateIsolatedProject(title.trim(), genre.trim(), language.trim(), 90, style.trim())
                            showCreateDialog = false
                        }
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCreateDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun Master20StepWorkflowTab(
    stages: List<MasterPipelineStage>,
    onNavigateStage: (AppScreen) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val doneCount = stages.count { it.readiness == PipelineStageReadiness.COMPLETED }
        Text(
            text = "MASTER 20-STEP PRODUCTION PIPELINE ($doneCount / ${stages.size} COMPLETED)",
            color = NeonGold,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black
        )
        stages.forEach { st ->
            val color = when (st.readiness) {
                PipelineStageReadiness.COMPLETED -> NeonEmerald
                PipelineStageReadiness.READY -> CyberCyan
                PipelineStageReadiness.MISSING_DEPENDENCIES -> AdyaNeonOrange
                PipelineStageReadiness.BLOCKED -> AdyaElectricRed
            }
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth().testTag("mc_workflow_step_${st.stepNumber}")
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${st.stepNumber}. ${st.title} (Engine #${st.engineNumber})",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(st.readiness.label, color = color, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                    Text(st.detail, color = TextSecondary, fontSize = 10.sp)
                    if (st.missingDependencies.isNotEmpty()) {
                        Text("Missing: ${st.missingDependencies.joinToString(", ")}", color = AdyaNeonOrange, fontSize = 9.sp)
                    }
                    if (st.blockedReasons.isNotEmpty()) {
                        Text("Blocked: ${st.blockedReasons.joinToString(", ")}", color = AdyaElectricRed, fontSize = 9.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(
                            onClick = { onNavigateStage(st.targetScreen) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Open Stage", color = CyberCyan, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreditsNotificationsSecurityTab(
    creditSummary: CreditUsageSummary?,
    notifications: List<StudioNotificationEntity>,
    diagnostics: SystemHealthDiagnosticsReport?,
    auditLogs: List<SecurityAuditLogEntity>,
    viewModel: CinemaStudioViewModel
) {
    val context = LocalContext.current
    var showConfirmSpendDialog by remember { mutableStateOf(false) }
    var notifPermissionGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    android.content.pm.PackageManager.PERMISSION_GRANTED
            } else true
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> notifPermissionGranted = granted }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Module 8: Credit Usage & Explicit Confirmation Gate
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("mc_credits_card")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("CREDITS & USAGE MANAGEMENT", color = NeonGold, fontSize = 12.sp, fontWeight = FontWeight.Black)
                if (creditSummary != null) {
                    Text(
                        text = "Balance: ${creditSummary.availableCredits} | Spendable: ${creditSummary.spendableCredits} | Reserved: ${creditSummary.reservedCredits} | Used: ${creditSummary.usedCredits} | Refunded: ${creditSummary.refundedCredits}",
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(creditSummary.billingDisclosure, color = AdyaNeonOrange, fontSize = 9.sp)
                    if (creditSummary.perProjectSpend.isNotEmpty()) {
                        Text(
                            text = "Per-Project Spend: " + creditSummary.perProjectSpend.entries.joinToString { "${it.key}=${it.value}" },
                            color = CyberCyan,
                            fontSize = 9.sp
                        )
                    }
                }
                Button(
                    onClick = { showConfirmSpendDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("mc_reserve_credit_btn")
                ) {
                    Text("Reserve 5 Credits (Requires Confirmation)", color = NeonGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Module 10: Notification Hub & POST_NOTIFICATIONS Permission Flow
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth().testTag("mc_notifications_card")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("NOTIFICATIONS (${notifications.size})", color = CyberCyan, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    TextButton(
                        onClick = { viewModel.markAllNotificationsReadPhase12() },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("mc_mark_all_read_btn")
                    ) {
                        Text("Mark All Read", color = NeonEmerald, fontSize = 10.sp)
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifPermissionGranted) {
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        colors = ButtonDefaults.buttonColors(containerColor = AdyaNeonOrange),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("mc_request_notif_perm_btn")
                    ) {
                        Text("Grant System Notification Permission", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (notifications.isEmpty()) {
                    Text("No alerts logged yet.", color = TextSecondary, fontSize = 10.sp)
                } else {
                    notifications.take(8).forEach { n ->
                        Text(
                            text = "[${n.triggerType}] ${n.title}: ${n.message}${if (n.isRead) "" else " (NEW)"}",
                            color = if (n.severity == "CRITICAL") AdyaElectricRed else TextPrimary,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        // Module 14: Live System Health & Diagnostics
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth().testTag("mc_health_card")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("SYSTEM HEALTH & DIAGNOSTICS", color = NeonGold, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    OutlinedButton(
                        onClick = { viewModel.runLiveSystemDiagnosticsPhase12() },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("mc_run_diagnostics_btn")
                    ) {
                        Text("Run Checks", color = CyberCyan, fontSize = 10.sp)
                    }
                }
                diagnostics?.checks?.forEach { check ->
                    val statusColor = when (check.status) {
                        "HEALTHY" -> NeonEmerald
                        "UNCONFIGURED", "DEGRADED" -> AdyaNeonOrange
                        else -> AdyaElectricRed
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(check.subsystem, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(check.detail, color = TextSecondary, fontSize = 9.sp)
                        }
                        Text(check.status, color = statusColor, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }

        // Module 11: Security Audit Log (Secrets Redacted)
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth().testTag("mc_security_audit_card")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("SECURITY & RELIABILITY AUDIT LOG (${auditLogs.size})", color = CyberCyan, fontSize = 12.sp, fontWeight = FontWeight.Black)
                if (auditLogs.isEmpty()) {
                    Text("No security events recorded yet.", color = TextSecondary, fontSize = 10.sp)
                } else {
                    auditLogs.take(10).forEach { log ->
                        Text(
                            text = "[${log.outcome}] ${log.action} (${log.actorRole}): ${log.sanitizedDetail}",
                            color = if (log.outcome.contains("DENIED") || log.outcome == "ERROR") AdyaElectricRed else TextSecondary,
                            fontSize = 9.sp
                        )
                    }
                }
            }
        }
    }

    if (showConfirmSpendDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmSpendDialog = false },
            title = { Text("Approve Credit Reservation", fontWeight = FontWeight.Bold) },
            text = {
                Text("Confirm reserving 5 credits for a paid production operation in project ${viewModel.currentProjectId.value}? You can release unused credits if the job fails.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.reserveAndConfirmCreditsForOperation(
                            amount = 5,
                            operationLabel = "Master Control Verified Reservation",
                            jobId = "mc_op_${System.currentTimeMillis()}",
                            userConfirmed = true
                        )
                        showConfirmSpendDialog = false
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Approve & Reserve")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirmSpendDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
