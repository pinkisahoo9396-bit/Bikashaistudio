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
import com.example.gpucost45.Phase45GpuGrantsUiState
import com.example.gpucost45.Phase45GpuGrantsViewModel
import com.example.ui.theme.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack

@Composable
fun Phase45GpuGrantsScreen(
    onBack: () -> Unit,
    onOpenRoute: (String) -> Unit = {},
    viewModel: Phase45GpuGrantsViewModel = viewModel()
) {
    BackHandler { onBack() }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Discovery", "Applications", "GPU Jobs", "Owner Control")

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground)
            .testTag("phase45_gpu_grants_screen")
    ) {
        val isWide = maxWidth >= 700.dp
        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = StudioSurface,
                    modifier = Modifier.testTag("phase45_navigation_rail")
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("phase45_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CinemaGold)
                    }
                    tabs.forEachIndexed { idx, label ->
                        NavigationRailItem(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            icon = {
                                Icon(
                                    when (idx) {
                                        0 -> Icons.Default.Memory
                                        1 -> Icons.Default.Description
                                        2 -> Icons.Default.Build
                                        else -> Icons.Default.Security
                                    },
                                    contentDescription = label
                                )
                            },
                            label = { Text(label, fontSize = 10.sp) },
                            modifier = Modifier.testTag("phase45_rail_tab_$idx")
                        )
                    }
                }
                Phase45ContentBody(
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
            Phase45ContentBody(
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
private fun Phase45ContentBody(
    state: Phase45GpuGrantsUiState,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    showTopTabs: Boolean,
    onBack: () -> Unit,
    viewModel: Phase45GpuGrantsViewModel,
    onOpenRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = listOf("Discovery", "Applications", "GPU Jobs", "Owner Control")
    Column(modifier = modifier.fillMaxSize()) {
        // Header Banner
        Surface(
            color = StudioSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(Brush.horizontalGradient(listOf(StudioSurface, Color(0xFF14212B))))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (showTopTabs) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.size(48.dp).testTag("phase45_back_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CinemaGold)
                            }
                        }
                        Column {
                            Text(
                                text = "PHASE 45 • FREE GPU & CLOUD GRANTS",
                                color = CyberCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Zero-Cost Infrastructure Engine",
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    AssistChip(
                        onClick = { viewModel.runEligibilitySweep() },
                        label = { Text("Verify Eligibility", fontSize = 11.sp) },
                        leadingIcon = { Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("phase45_verify_eligibility_btn")
                    )
                }
                Text(
                    text = state.statusBanner,
                    color = NeonEmerald,
                    fontSize = 11.sp,
                    modifier = Modifier.testTag("phase45_status_banner")
                )
            }
        }

        if (showTopTabs) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = StudioSurface,
                contentColor = CyberCyan,
                edgePadding = 8.dp
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { onSelectTab(idx) },
                        text = { Text(title, fontSize = 12.sp) },
                        modifier = Modifier.testTag("phase45_tab_$idx")
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        GpuZeroCostMetricsCard(state)
                    }
                    items(state.opportunities, key = { it.opportunityId }) { op ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = StudioSurface),
                            border = BorderStroke(1.dp, if (op.isEligibilityVerified) NeonEmerald.copy(alpha = 0.5f) else StudioCardBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("phase45_opp_${op.opportunityId}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Tier ${op.zeroCostTier} • ${op.providerName}",
                                        color = CinemaGold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        color = if (op.isEligibilityVerified) NeonEmerald.copy(alpha = 0.18f) else CyberCyan.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = op.honestStatus,
                                            color = if (op.isEligibilityVerified) NeonEmerald else CyberCyan,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(op.programTitle, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text("GPU: ${op.gpuHardwareSummary}", color = TextSecondary, fontSize = 11.sp)
                                Text("Eligibility (${op.eligibilityScorePercent}%): ${op.mvpWebsiteEmailCheckSummary}", color = TextSecondary, fontSize = 11.sp)
                                Text("Restrictions: ${op.restrictionsSummary}", color = TextMuted, fontSize = 10.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { viewModel.prepareDraft(op.opportunityId) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("phase45_prepare_${op.opportunityId}")
                                    ) {
                                        Text("Prepare Draft", fontSize = 11.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.markSubmitted(op.opportunityId) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("phase45_submit_${op.opportunityId}")
                                    ) {
                                        Text("Mark Submitted", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    item {
                        Text(
                            text = "TRUTHFUL APPLICATION DRAFTS (partnership.bikashaistudio@gmail.com)",
                            color = CinemaGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (state.drafts.isEmpty()) {
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = StudioSurface), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("No drafts prepared yet.", color = TextPrimary, fontWeight = FontWeight.Bold)
                                    Text("Tap 'Prepare Draft' on any GPU grant or cloud credit program in the Discovery tab.", color = TextSecondary, fontSize = 12.sp)
                                }
                            }
                        }
                    } else {
                        items(state.drafts, key = { it.draftId }) { draft ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                                border = BorderStroke(1.dp, StudioCardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${draft.documentType} • ${draft.status}", color = CyberCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text(draft.subjectLine, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text(draft.bodyContent.take(360) + "...", color = TextSecondary, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
                2 -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = StudioSurface),
                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("PAABXSTREEM COMPUTE SCHEDULER (ZERO-COST FIRST)", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    "Connects approved compute to AI Serial Production, Micro Drama, Film Rendering, Voice & Dubbing, Video Editing, and QC. Temporary notebooks are strictly blocked from 24/7 streaming servers.",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            viewModel.scheduleWorkload(
                                                title = "PaAbXstreem 10-Min Serial Batch Render",
                                                workloadType = "AI_SERIAL_PRODUCTION",
                                                opportunityId = "opp45_colab_free",
                                                estimatedCostInr = 0.0
                                            )
                                        },
                                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("phase45_schedule_zero_cost_btn")
                                    ) {
                                        Text("Queue Free Batch", fontSize = 11.sp)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.scheduleWorkload(
                                                title = "Test 24x7 Notebook Guard",
                                                workloadType = "STREAMING_24X7_SERVER",
                                                opportunityId = "opp45_colab_free",
                                                estimatedCostInr = 0.0
                                            )
                                        },
                                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("phase45_test_24x7_guard_btn")
                                    ) {
                                        Text("Test 24/7 Guard", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                    items(state.jobs, key = { it.jobId }) { job ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = StudioSurface),
                            border = BorderStroke(1.dp, if (job.status.startsWith("BLOCKED")) KineRed else NeonEmerald.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${job.workloadType} • ${job.status}", color = if (job.status.startsWith("BLOCKED")) KineRed else NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(job.title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(job.compatibilityNote, color = TextSecondary, fontSize = 11.sp)
                            }
                        }
                    }
                }
                else -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = StudioSurface),
                            border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("OWNER CONTROL • BIKASH KUMAR NAIK", color = CinemaGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(state.control.lastHonestReportSummary, color = TextPrimary, fontSize = 12.sp)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Lock Paid GPU Activation (Zero-Cost First)", color = TextPrimary, fontSize = 12.sp)
                                    Switch(
                                        checked = state.control.paidGpuActivationLocked,
                                        onCheckedChange = { viewModel.togglePaidGpuLock(it) },
                                        modifier = Modifier.testTag("phase45_paid_lock_switch")
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("EMERGENCY STOP (Halt All GPU Ops)", color = KineRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Switch(
                                        checked = state.control.emergencyStopActive,
                                        onCheckedChange = { viewModel.toggleEmergencyStop(it) },
                                        modifier = Modifier.testTag("phase45_emergency_stop_switch")
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onOpenRoute("FINANCE_CEO") },
                                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Text("Finance CEO", fontSize = 11.sp)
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
                    items(state.auditLogs.take(20), key = { it.auditId }) { log ->
                        Text(
                            text = "[${log.severity}] ${log.category}: ${log.summary}",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GpuZeroCostMetricsCard(state: Phase45GpuGrantsUiState) {
    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("ZERO-COST INFRASTRUCTURE SUMMARY", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Programs Found: ${state.opportunities.size}", color = TextPrimary, fontSize = 12.sp)
                Text("Eligible: ${state.opportunities.count { it.isEligibilityVerified }}", color = NeonEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Approved Credits: $${"%.2f".format(state.control.verifiedApprovedCreditsUsd)}", color = CyberCyan, fontSize = 12.sp)
                Text("Monthly Infra Cost: INR ${"%.2f".format(state.control.verifiedMonthlyInfraCostInr)}", color = TextPrimary, fontSize = 12.sp)
            }
            Text(
                text = "Connected Live GPUs: ${state.control.verifiedFreeGpuConnectedCount} (NOT CONNECTED until external account approved)",
                color = TextMuted,
                fontSize = 10.sp
            )
        }
    }
}
