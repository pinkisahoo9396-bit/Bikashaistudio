package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.qa55.LiveHealthAlert
import com.example.qa55.MasterQaCommand
import com.example.qa55.MayaviMasterTestReport
import com.example.qa55.MayaviTestStatus
import com.example.qa55.Phase55MayaviTestingViewModel
import com.example.qa55.Phase55SupremeTestingCeoEngine
import com.example.ui.theme.AdyaElectricRed
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianCore
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

/**
 * PHASE 55 — SUPREME MAYAVI AUTONOMOUS WORLD-CLASS TESTING, LIVE MONITORING,
 * QUALITY ASSURANCE, SELF-DIAGNOSIS & SELF-REPAIR ECOSYSTEM.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Phase55MayaviTestingScreen(
    onBack: () -> Unit,
    onOpenMovieOrchestrator: () -> Unit = {},
    onOpenMultiDeviceQa54: () -> Unit = {},
    onOpenAiCeo: () -> Unit = {},
    viewModel: Phase55MayaviTestingViewModel = viewModel()
) {
    BackHandler(onBack = onBack)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val report = uiState.report

    Scaffold(
        containerColor = ObsidianCore,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "SUPREME MAYAVI TESTING CEO",
                            color = NeonGold,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Phase 55 • 11 QA Departments • Live Monitor • Safe Self-Repair (₹0 Cap)",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("phase55_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Studio Dashboard",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.executeMasterPhrase() },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("phase55_refresh_all_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Re-run Supreme Auto Test Everything",
                            tint = CyberCyan
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBlack)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 980.dp)
                    .testTag("phase55_supreme_testing_dashboard")
            ) {
                val tabs = listOf(
                    "Command & Health",
                    "11 Departments (A–K)",
                    "16-Stage Movie & AI QC",
                    "Repair, History & Schedule",
                    "Owner Gate & Report",
                    "Phase 57 Cloud Lab"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabs.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = uiState.selectedTabIndex == idx,
                            onClick = { viewModel.selectTab(idx) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("phase55_tab_$idx"),
                            label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonGold.copy(alpha = 0.22f),
                                selectedLabelColor = NeonGold,
                                containerColor = CharcoalElevated,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }

                if (report == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Supreme AI Testing CEO initializing 11 specialist departments...",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    when (uiState.selectedTabIndex) {
                        0 -> Phase55CommandAndLiveHealthTab(
                            report = report,
                            isRunning = uiState.isRunning,
                            statusBanner = uiState.statusBanner,
                            onRunMasterPhrase = { viewModel.executeMasterPhrase() },
                            onExecuteCommand = { viewModel.executeMasterCommand(it) },
                            onOpenMovieOrchestrator = onOpenMovieOrchestrator,
                            onOpenMultiDeviceQa54 = onOpenMultiDeviceQa54,
                            onOpenAiCeo = onOpenAiCeo
                        )
                        1 -> Phase55DepartmentsTab(report = report)
                        2 -> Phase55MovieAndAiQualityTab(report = report)
                        3 -> Phase55RepairHistoryScheduleTab(
                            report = report,
                            persisted = uiState.persistedState,
                            onToggleTrigger = { id, enabled -> viewModel.toggleSchedulerTrigger(id, enabled) }
                        )
                        4 -> Phase55OwnerGateAndMasterReportTab(
                            report = report,
                            persisted = uiState.persistedState,
                            masterCompletion = uiState.masterCompletion,
                            onOwnerDecision = { cat, approved -> viewModel.updateOwnerApprovalGate(cat, approved) }
                        )
                        else -> Phase57CloudLabControlCenterTab(
                            snapshot = uiState.phase57Snapshot,
                            isRunning = uiState.isRunning,
                            onRunPhase57Lab = { viewModel.runPhase57CloudLab() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Phase55CommandAndLiveHealthTab(
    report: MayaviMasterTestReport,
    isRunning: Boolean,
    statusBanner: String?,
    onRunMasterPhrase: () -> Unit,
    onExecuteCommand: (MasterQaCommand) -> Unit,
    onOpenMovieOrchestrator: () -> Unit,
    onOpenMultiDeviceQa54: () -> Unit,
    onOpenAiCeo: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("phase55_command_health_tab"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Master Command Hero Card with atmospheric gradient
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.65f)),
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    ObsidianBlack,
                                    CharcoalElevated.copy(alpha = 0.9f),
                                    ObsidianBlack
                                )
                            )
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "Supreme AI Testing CEO",
                                tint = NeonGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "PERMANENT QUALITY AUTHORITY • OWNER: BIKASH KUMAR NAIK",
                                color = NeonGold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.7.sp
                            )
                        }
                        MayaviStatusBadge(
                            label = "${report.overallHealthScore}% HEALTH",
                            color = if (report.failedCount == 0) NeonEmerald else AdyaElectricRed
                        )
                    }

                    Text(
                        text = Phase55SupremeTestingCeoEngine.MASTER_COMMAND_PHRASE,
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    // Live Totals Row (all 8 mandatory statuses + ₹0 cost)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MayaviKpiTile("TOTAL", report.totalExecuted.toString(), CyberCyan)
                        MayaviKpiTile("PASS", report.passedCount.toString(), NeonEmerald)
                        MayaviKpiTile("LIVE VER.", report.liveVerifiedCount.toString(), NeonEmerald)
                        MayaviKpiTile("FAIL", report.failedCount.toString(), AdyaElectricRed)
                        MayaviKpiTile("BLOCKED", report.blockedCount.toString(), NeonAmber)
                        MayaviKpiTile("PENDING", report.pendingCount.toString(), NeonGold)
                        MayaviKpiTile("NOT SUPP.", report.notSupportedCount.toString(), TextMuted)
                        MayaviKpiTile("COST", "₹${String.format(Locale.US, "%.2f", report.actualCostInr)}", CyberCyan)
                    }

                    Button(
                        onClick = onRunMasterPhrase,
                        enabled = !isRunning,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("phase55_master_auto_test_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonGold,
                            contentColor = ObsidianCore
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Execute Supreme Auto Test Everything",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isRunning) "SUPREME AI TESTING CEO RUNNING..." else "SUPREME AUTO TEST – SCAN, TEST, REPAIR & VERIFY EVERYTHING",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!statusBanner.isNullOrBlank()) {
                        Text(text = statusBanner, color = CyberCyan, fontSize = 11.sp)
                    }
                }
            }
        }

        // Live Monitoring Subsystem Health Grid
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CharcoalBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "LIVE MONITORING & SUBSYSTEM HEALTH",
                        color = CyberCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                    SubsystemStatusRow("Build & 20 Engines", report.buildHealthStatus, "Firebase & Live", report.firebaseHealthStatus)
                    SubsystemStatusRow("AI Models & APIs", report.apiHealthStatus, "Movie Pipeline", report.movieProductionHealthStatus)
                    SubsystemStatusRow("PaAbXstreem OTT", report.ottStreamingHealthStatus, "Security Audit", report.securityHealthStatus)
                    SubsystemStatusRow("Performance & I/O", report.performanceHealthStatus, "GPU Workers", report.gpuWorkerHealthStatus)
                    val perf = report.performanceTelemetry
                    Text(
                        text = "Resources: Heap ${perf.heapUsedMb}/${perf.heapMaxMb} MB • ${perf.cpuCores} CPU core(s) • Storage I/O ${perf.syntheticStorageIoMs}ms • Queue ${perf.syntheticConcurrentQueueMs}ms • Free ${perf.freeStorageLabel}",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // All 11 Master Autonomous Testing Buttons (A through K)
        item {
            Text(
                text = "MASTER AUTONOMOUS TESTING COMMANDS (A – K)",
                color = NeonGold,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
        }
        items(MasterQaCommand.entries, key = { it.name }) { cmd ->
            OutlinedButton(
                onClick = { onExecuteCommand(cmd) },
                enabled = !isRunning,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("phase55_cmd_${cmd.code.lowercase(Locale.US)}"),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (cmd == MasterQaCommand.TEST_EVERYTHING) NeonGold else CharcoalBorder)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${cmd.code}. ${cmd.buttonLabel}",
                            color = if (cmd == MasterQaCommand.TEST_EVERYTHING) NeonGold else TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = cmd.description,
                            color = TextSecondary,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Run ${cmd.buttonLabel}",
                        tint = CyberCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Live Alerts Feed
        item {
            Text(
                text = "LIVE MONITORING ALERTS (${report.liveAlerts.size})",
                color = NeonAmber,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
        }
        items(report.liveAlerts.take(6), key = { it.id }) { alert ->
            LiveAlertCard(alert = alert)
        }

        // Cross-navigation shortcuts
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenMovieOrchestrator,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("phase55_open_movie_test_button"),
                    border = BorderStroke(1.dp, NeonGold)
                ) {
                    Icon(Icons.Default.MovieCreation, contentDescription = null, tint = NeonGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("30s Movie", color = NeonGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onOpenMultiDeviceQa54,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("phase55_open_device_farm_button"),
                    border = BorderStroke(1.dp, CyberCyan)
                ) {
                    Icon(Icons.Default.Devices, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Device Farm", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onOpenAiCeo,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("phase55_open_ai_ceo_button"),
                    border = BorderStroke(1.dp, NeonEmerald)
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("AI CEO", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SubsystemStatusRow(
    leftLabel: String,
    leftStatus: MayaviTestStatus,
    rightLabel: String,
    rightStatus: MayaviTestStatus
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SubsystemChip(leftLabel, leftStatus, Modifier.weight(1f))
        SubsystemChip(rightLabel, rightStatus, Modifier.weight(1f))
    }
}

@Composable
private fun SubsystemChip(label: String, status: MayaviTestStatus, modifier: Modifier) {
    val accent = mayaviStatusColor(status)
    Surface(
        modifier = modifier,
        color = CharcoalElevated,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(label, color = TextSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(status.label, color = accent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun LiveAlertCard(alert: LiveHealthAlert) {
    val accent = when (alert.severity) {
        "CRITICAL" -> AdyaElectricRed
        "WARNING" -> NeonAmber
        else -> NeonEmerald
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(alert.title, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(alert.message, color = TextSecondary, fontSize = 11.sp)
            }
        }
    }
}

@Composable
internal fun MayaviKpiTile(label: String, value: String, color: Color) {
    Surface(
        color = CharcoalElevated,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, color = color, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            Text(label, color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun MayaviStatusBadge(label: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.6f))
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

internal fun mayaviStatusColor(status: MayaviTestStatus): Color = when (status) {
    MayaviTestStatus.PASS, MayaviTestStatus.LIVE_VERIFIED -> NeonEmerald
    MayaviTestStatus.FAIL -> AdyaElectricRed
    MayaviTestStatus.BLOCKED -> NeonAmber
    MayaviTestStatus.PENDING -> NeonGold
    MayaviTestStatus.SIMULATED -> CyberCyan
    MayaviTestStatus.SKIPPED, MayaviTestStatus.NOT_SUPPORTED -> TextMuted
}
