package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.BuildCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.qa54.AutonomousQaDashboardReport
import com.example.qa54.Phase54AutonomousQaViewModel
import com.example.qa54.QaExecutionLayer
import com.example.qa54.QaFailureDiagnosis
import com.example.qa54.QaMatrixCheckItem
import com.example.qa54.QaTestStatus
import com.example.qa54.ZeroCostQaResourceQuota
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

/**
 * Phase 54.3 — Supreme Autonomous Multi-Device Testing & Master QA Dashboard.
 * Displays strictly truthful PASS / FAIL / PENDING / BLOCKED / NOT SUPPORTED results
 * across Cloud JVM, Android Emulator, Cloud Physical Devices (Firebase Test Lab),
 * Tablets/Foldables, Desktop/Computer, and the 30-Second Movie Pipeline.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Phase54AutonomousQaScreen(
    onBack: () -> Unit,
    onOpenMovieOrchestrator: () -> Unit = {},
    onOpenAiCeo: () -> Unit = {},
    viewModel: Phase54AutonomousQaViewModel = viewModel()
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
                            text = "AUTONOMOUS QA & DEVICE FARM",
                            color = NeonGold,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Phase 54.3 • Multi-Device Matrix & Zero-Cost Governance (₹0 Cap)",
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
                            .testTag("phase54_qa_back_button")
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
                        onClick = { viewModel.runAutonomousDiagnosticSweep() },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("phase54_qa_refresh_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Re-run Autonomous QA Sweep",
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
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 900.dp)
                    .testTag("phase54_master_qa_dashboard")
            ) {
                // Tab bar
                val tabs = listOf("Overview & Sweep", "Multi-Device Matrix", "Failure Repair & ₹0 Quotas")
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
                                .testTag("phase54_qa_tab_$idx"),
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
                            text = "Initializing Phase 54.3 Autonomous QA diagnostics...",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    when (uiState.selectedTabIndex) {
                        0 -> Phase54OverviewTab(
                            report = report,
                            isRunning = uiState.isRunningSweep,
                            statusMessage = uiState.lastActionMessage,
                            onRunSweep = { viewModel.runAutonomousDiagnosticSweep() },
                            onOpenMovieOrchestrator = onOpenMovieOrchestrator,
                            onOpenAiCeo = onOpenAiCeo
                        )
                        1 -> Phase54DeviceMatrixTab(report = report)
                        else -> Phase54RepairAndQuotasTab(report = report)
                    }
                }
            }
        }
    }
}

@Composable
private fun Phase54OverviewTab(
    report: AutonomousQaDashboardReport,
    isRunning: Boolean,
    statusMessage: String?,
    onRunSweep: () -> Unit,
    onOpenMovieOrchestrator: () -> Unit,
    onOpenAiCeo: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("phase54_overview_tab"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (report.isLiveAndroidDeviceWithMediaCodec) NeonEmerald.copy(alpha = 0.6f)
                    else NeonAmber.copy(alpha = 0.6f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FINAL ACCEPTANCE STATUS",
                            color = NeonGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                        QaStatusPill(
                            label = report.finalAcceptanceStatus,
                            color = if (report.isLiveAndroidDeviceWithMediaCodec) NeonEmerald else NeonAmber
                        )
                    }
                    Text(
                        text = report.finalAcceptanceDetail,
                        color = TextPrimary,
                        fontSize = 12.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QaStatBadge("PASS", report.passCount.toString(), NeonEmerald)
                        QaStatBadge("FAIL", report.failCount.toString(), AdyaElectricRed)
                        QaStatBadge("PENDING", report.pendingCount.toString(), NeonGold)
                        QaStatBadge("BLOCKED", report.blockedCount.toString(), NeonAmber)
                        QaStatBadge("NOT SUPP.", report.notSupportedCount.toString(), TextMuted)
                        QaStatBadge("SPENT", "₹0.00", CyberCyan)
                    }

                    Button(
                        onClick = onRunSweep,
                        enabled = !isRunning,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("phase54_run_autonomous_sweep_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonEmerald,
                            contentColor = ObsidianCore
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Run Autonomous Multi-Device Sweep",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isRunning) "RUNNING AUTONOMOUS SWEEP..." else "RUN AUTONOMOUS DIAGNOSTIC SWEEP",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    if (!statusMessage.isNullOrBlank()) {
                        Text(text = statusMessage, color = CyberCyan, fontSize = 11.sp)
                    }
                }
            }
        }

        item {
            val caps = report.deviceCapabilities
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CharcoalBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Devices,
                            contentDescription = "Active Runtime Telemetry",
                            tint = CyberCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Active Runtime & Hardware Telemetry",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    QaKeyValueRow("Device Model", caps.deviceModel)
                    QaKeyValueRow("Android OS", caps.androidOsVersion)
                    QaKeyValueRow("H.264 HW Encoder", caps.h264HardwareEncoderName ?: "Unavailable")
                    QaKeyValueRow("H.264 SW Encoder", caps.h264SoftwareEncoderName ?: "Unavailable")
                    QaKeyValueRow("AAC Encoder", caps.aacEncoderName ?: "Unavailable")
                    QaKeyValueRow("Firebase", if (caps.firebaseAppInitialized) "Connected (${caps.firebaseProjectId ?: "default"})" else "Not Initialized")
                    QaKeyValueRow("App Check", if (caps.appCheckProviderInstalled) "Installed (${caps.appCheckMode})" else "Pending (${caps.appCheckError ?: caps.appCheckMode})")
                    QaKeyValueRow("Storage Free", caps.availableStorageLabel)
                    QaKeyValueRow("Registered Engines", "${report.total20EnginesRegistered} / 20 Production Engines")
                }
            }
        }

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
                        .testTag("phase54_open_phase25_button"),
                    border = BorderStroke(1.dp, NeonGold)
                ) {
                    Icon(Icons.Default.MovieCreation, contentDescription = null, tint = NeonGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("30s Movie Test", color = NeonGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onOpenAiCeo,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("phase54_open_ai_ceo_button"),
                    border = BorderStroke(1.dp, CyberCyan)
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Supreme AI CEO", color = CyberCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun Phase54DeviceMatrixTab(report: AutonomousQaDashboardReport) {
    val grouped = QaExecutionLayer.entries.map { layer ->
        layer to report.matrixItems.filter { it.layer == layer }
    }.filter { it.second.isNotEmpty() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("phase54_matrix_tab"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        grouped.forEach { (layer, items) ->
            item(key = "header_${layer.name}") {
                Text(
                    text = layer.displayTitle.uppercase(),
                    color = NeonGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(items, key = { it.id }) { check ->
                QaMatrixCard(check = check)
            }
        }
    }
}

@Composable
private fun QaMatrixCard(check: QaMatrixCheckItem) {
    val accent = qaStatusColor(check.status)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("phase54_matrix_item_${check.id}"),
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = check.title,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                QaStatusPill(label = check.status.label, color = accent)
            }
            Text(
                text = "${check.deviceProfile} • ${check.apiLevel} • Cost: ₹${"%.2f".format(check.costInr)}",
                color = CyberCyan,
                fontSize = 11.sp
            )
            Text(
                text = check.detail,
                color = TextSecondary,
                fontSize = 11.sp
            )
            if (!check.blockerOrError.isNullOrBlank()) {
                Surface(
                    color = accent.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "Blocker/Detail: ${check.blockerOrError}",
                        color = TextPrimary,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun Phase54RepairAndQuotasTab(report: AutonomousQaDashboardReport) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("phase54_repair_quotas_tab"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "AUTONOMOUS FAILURE CLASSIFICATION & SAFE REPAIR",
                color = NeonGold,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
        }
        if (report.failureDiagnoses.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonEmerald)
                        Spacer(Modifier.width(8.dp))
                        Text("No active failures or blockers classified.", color = TextPrimary, fontSize = 12.sp)
                    }
                }
            }
        } else {
            items(report.failureDiagnoses, key = { it.id }) { diag ->
                QaFailureDiagnosisCard(diag = diag)
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "ZERO-COST RESOURCE & FREE QUOTA LEDGER (₹0.00 HARD CAP)",
                color = NeonEmerald,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
        }
        items(report.resourceQuotas, key = { it.resourceName }) { quota ->
            QaQuotaCard(quota = quota)
        }
    }
}

@Composable
private fun QaFailureDiagnosisCard(diag: QaFailureDiagnosis) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.BuildCircle, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(diag.affectedModule, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                QaStatusPill(label = diag.severity, color = NeonAmber)
            }
            Text("Error: ${diag.exactError}", color = AdyaElectricRed, fontSize = 11.sp)
            Text("Root Cause: ${diag.rootCause}", color = TextSecondary, fontSize = 11.sp)
            Text("Safe Repair: ${diag.safeRepairProposal}", color = NeonEmerald, fontSize = 11.sp)
            Text("Regression Suite: ${diag.regressionScope}", color = CyberCyan, fontSize = 10.sp)
        }
    }
}

@Composable
private fun QaQuotaCard(quota: ZeroCostQaResourceQuota) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CharcoalBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(quota.resourceName, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                QaStatusPill(label = quota.statusLabel, color = NeonEmerald)
            }
            Text("Free Quota: ${quota.freeTierQuota}", color = CyberCyan, fontSize = 11.sp)
            Text("Usage: ${quota.currentUsage}", color = TextSecondary, fontSize = 11.sp)
        }
    }
}

@Composable
private fun QaStatBadge(label: String, value: String, color: Color) {
    Surface(
        color = CharcoalElevated,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, color = color, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            Text(label, color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun QaStatusPill(label: String, color: Color) {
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

@Composable
private fun QaKeyValueRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "$label:",
            color = TextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = value,
            color = TextPrimary,
            fontSize = 11.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun qaStatusColor(status: QaTestStatus): Color = when (status) {
    QaTestStatus.PASS -> NeonEmerald
    QaTestStatus.FAIL -> AdyaElectricRed
    QaTestStatus.PENDING -> NeonGold
    QaTestStatus.BLOCKED -> NeonAmber
    QaTestStatus.NOT_SUPPORTED -> TextMuted
}
