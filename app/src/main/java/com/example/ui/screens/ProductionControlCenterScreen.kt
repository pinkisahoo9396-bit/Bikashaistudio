package com.example.ui.screens

import java.util.Locale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.director.VerifiedProviderStatus
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*

private val CONTROL_CENTER_TABS = listOf(
    "Control Center",
    "Planner & Locks",
    "Scene & Shots",
    "DAG Queue",
    "Script Dr & QC",
    "Final Report"
)

@Composable
fun ProductionControlCenterScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    LaunchedEffect(Unit) {
        viewModel.refreshPhase10ControlCenter()
    }

    val plan by viewModel.phase10Plan.collectAsStateWithLifecycle()
    val snapshot by viewModel.phase10Snapshot.collectAsStateWithLifecycle()
    val tasks by viewModel.phase10Tasks.collectAsStateWithLifecycle()
    val sceneOps by viewModel.phase10SceneOps.collectAsStateWithLifecycle()
    val shots by viewModel.phase10Shots.collectAsStateWithLifecycle()
    val approvals by viewModel.phase10Approvals.collectAsStateWithLifecycle()
    val qcReport by viewModel.phase10QcReport.collectAsStateWithLifecycle()
    val scriptDoctor by viewModel.phase10ScriptDoctor.collectAsStateWithLifecycle()
    val finalReport by viewModel.phase10FinalReport.collectAsStateWithLifecycle()
    val worldAudit by viewModel.phase10WorldAudit.collectAsStateWithLifecycle()
    val feedback by viewModel.phase10ActionFeedback.collectAsStateWithLifecycle()
    val isBusy by viewModel.isPhase10Busy.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showOneClickConfirmDialog by remember { mutableStateOf(false) }
    var requireCheckpoints by remember { mutableStateOf(true) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .testTag("production_control_center_screen")
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Header Bar + One-Click Launch
            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IconButton(
                                    onClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("p10_back_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Dashboard", tint = TextPrimary)
                                }
                                Column {
                                    Text(
                                        text = stringResource(R.string.production_control_center_title),
                                        color = TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = stringResource(R.string.production_control_center_subtitle),
                                        color = CinemaGold,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            IconButton(
                                onClick = { viewModel.refreshPhase10ControlCenter() },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("p10_refresh_btn")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh Production Status", tint = CyberCyan)
                            }
                        }

                        // Central Module 13 One-Click Movie Production Button
                        Button(
                            onClick = { showOneClickConfirmDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("p10_one_click_movie_btn")
                        ) {
                            Icon(Icons.Default.AutoAwesomeMotion, contentDescription = null, tint = StudioBackground)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.production_one_click_cta),
                                color = StudioBackground,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        OutlinedButton(
                            onClick = { viewModel.navigateTo(AppScreen.CREATIVE_CONTROL_ROOM) },
                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("p10_open_creative_control_room_btn")
                        ) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = CyberCyan)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Open Director's Creative Control Room (Intelligence 2.0)",
                                color = CyberCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        feedback?.let { msg ->
                            Surface(
                                color = CyberCyan.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(0.5.dp, CyberCyan.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(msg, color = TextPrimary, fontSize = 10.sp, modifier = Modifier.weight(1f))
                                    IconButton(
                                        onClick = { viewModel.clearPhase10Feedback() },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Dismiss Message", tint = TextSecondary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Tab Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CONTROL_CENTER_TABS.forEachIndexed { index, title ->
                        FilterChip(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            label = { Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("p10_tab_$index")
                        )
                    }
                }
            }

            // Tab Content
            item {
                when (selectedTab) {
                    0 -> ControlCenterOverviewTab(viewModel = viewModel, snapshot = snapshot)
                    1 -> PlannerAndLocksTab(viewModel = viewModel, plan = plan, approvals = approvals, isBusy = isBusy)
                    2 -> SceneAndShotDirectorTab(viewModel = viewModel, sceneOps = sceneOps, shots = shots, worldAudit = worldAudit)
                    3 -> DagQueueAndRecoveryTab(viewModel = viewModel, tasks = tasks)
                    4 -> ScriptDoctorAndQcTab(viewModel = viewModel, qcReport = qcReport, scriptDoctor = scriptDoctor, isBusy = isBusy)
                    5 -> FinalReportTab(viewModel = viewModel, report = finalReport, isBusy = isBusy)
                }
            }
        }
    }

    if (showOneClickConfirmDialog) {
        val scenesCount = plan?.workloadEstimate?.totalScenes ?: 3
        val imagesCount = plan?.workloadEstimate?.totalImageAssets ?: 6
        val videosCount = plan?.workloadEstimate?.totalVideoClips ?: 3
        val costText = plan?.workloadEstimate?.estimatedCostUsd?.let {
            "Estimated $${String.format(Locale.US, "%.2f", it)} USD"
        } ?: "Provider pricing unavailable until remote billing endpoint is linked"

        AlertDialog(
            onDismissRequest = { showOneClickConfirmDialog = false },
            title = { Text(stringResource(R.string.production_one_click_confirm_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "This will start a persistent, resumable 21-step Room DAG pipeline covering story, screenplay, Character DNA, shot lists, provider verification, timeline assembly, QC, and MP4 readiness.",
                        fontSize = 12.sp
                    )
                    Text(
                        "Expected Workload: $scenesCount scene(s) • $imagesCount images • $videosCount video clip(s).",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Cost Estimate: $costText", fontSize = 11.sp, color = CinemaGold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Pause at review checkpoints", fontSize = 11.sp)
                        Switch(checked = requireCheckpoints, onCheckedChange = { requireCheckpoints = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showOneClickConfirmDialog = false
                        viewModel.launchOneClickAutonomousProduction(requireCheckpoints = requireCheckpoints)
                        selectedTab = 3
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("p10_confirm_one_click_btn")
                ) { Text("Start DAG Production") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showOneClickConfirmDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ControlCenterOverviewTab(
    viewModel: CinemaStudioViewModel,
    snapshot: com.example.director.ProductionControlSnapshot?
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Module 11 Telemetry Grid
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("CURRENT MOVIE: ${snapshot?.movieTitle ?: "Loading..."}", color = CinemaGold, fontSize = 12.sp, fontWeight = FontWeight.Black)
                Text("Stage: ${snapshot?.productionStage ?: "Idle"}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                LinearProgressIndicator(
                    progress = { (snapshot?.renderingProgressPercent ?: 0) / 100f },
                    color = CinemaGold,
                    trackColor = StudioSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().height(6.dp)
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ControlMetricTile("Scenes", "${snapshot?.completedScenes ?: 0}/${snapshot?.totalScenes ?: 0}", NeonEmerald, Modifier.weight(1f))
                    ControlMetricTile("Pending", "${snapshot?.pendingScenes ?: 0}", CyberCyan, Modifier.weight(1f))
                    ControlMetricTile("Failed Jobs", "${snapshot?.failedJobsCount ?: 0}", if ((snapshot?.failedJobsCount ?: 0) > 0) CrimsonRed else NeonEmerald, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ControlMetricTile("DAG Done", "${snapshot?.completedTasksCount ?: 0}/${snapshot?.totalTasksCount ?: 0}", CinemaGold, Modifier.weight(1f))
                    ControlMetricTile("Continuity Warn", "${snapshot?.continuityWarningsCount ?: 0}", AdyaNeonOrange, Modifier.weight(1f))
                    ControlMetricTile("API Spend", "$${String.format(Locale.US, "%.4f", snapshot?.recordedApiSpendUsd ?: 0.0)}", CyberCyan, Modifier.weight(1f))
                }

                Text("Export Status: ${snapshot?.finalExportStatus ?: "Not Verified"}", color = TextSecondary, fontSize = 11.sp)

                // Pause / Resume / Cancel Controls
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.pausePhase10Production() },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("p10_pause_btn")
                    ) { Text("Pause", fontSize = 11.sp) }
                    Button(
                        onClick = { viewModel.resumePhase10Production() },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("p10_resume_btn")
                    ) { Text("Resume", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = { viewModel.cancelPhase10Production() },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("p10_cancel_btn")
                    ) { Text("Cancel", color = CrimsonRed, fontSize = 11.sp) }
                }
            }
        }

        // Module 7 Honest AI Provider Connectivity Matrix
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("MODULE 7: HONEST PROVIDER CONNECTIVITY", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Black)
                Text(snapshot?.apiConnectionHonestSummary ?: "Inspecting endpoints...", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                snapshot?.activeProvidersSummary?.forEach { decision ->
                    val statusColor = when (decision.verifiedStatus) {
                        VerifiedProviderStatus.VERIFIED_READY -> NeonEmerald
                        VerifiedProviderStatus.LOCAL_ON_DEVICE -> CyberCyan
                        VerifiedProviderStatus.UNCONFIGURED, VerifiedProviderStatus.CLIENT_KEY_ONLY_UNVERIFIED -> AdyaNeonOrange
                        else -> CrimsonRed
                    }
                    Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(decision.activeProviderId, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(decision.verifiedStatus.label, color = statusColor, fontSize = 10.sp, fontWeight = FontWeight.Black)
                            }
                            decision.blockedReason?.let { Text(it, color = TextSecondary, fontSize = 9.sp) }
                            decision.estimatedUnitCostUsd?.let { cost ->
                                Text("Est unit cost: $${String.format(Locale.US, "%.3f", cost)} • Ref img: ${decision.supportsReferenceImages}", color = TextMuted, fontSize = 9.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlMetricTile(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Surface(
        color = StudioSurfaceVariant,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.5.dp, StudioCardBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = TextSecondary, fontSize = 9.sp)
            Text(value, color = color, fontSize = 12.sp, fontWeight = FontWeight.Black)
        }
    }
}
