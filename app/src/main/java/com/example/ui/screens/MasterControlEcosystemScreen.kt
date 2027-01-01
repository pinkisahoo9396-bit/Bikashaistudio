package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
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
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*

private val MASTER_CONTROL_TABS = listOf(
    "Overview",
    "Phases 1–21",
    "20 Engines",
    "Providers & Jobs",
    "Projects & Assets",
    "20-Step Pipeline",
    "Credits, Alerts & Health"
)

@Composable
fun MasterControlEcosystemScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    LaunchedEffect(Unit) {
        viewModel.refreshMasterControlEcosystem()
    }

    val activeProjectId by viewModel.currentProjectId.collectAsStateWithLifecycle()
    val snapshot by viewModel.masterControlSnapshot.collectAsStateWithLifecycle()
    val engines by viewModel.unified20Engines.collectAsStateWithLifecycle()
    val providers by viewModel.unifiedProviders.collectAsStateWithLifecycle()
    val jobs by viewModel.unifiedJobs.collectAsStateWithLifecycle()
    val assets by viewModel.masterAssets.collectAsStateWithLifecycle()
    val projects by viewModel.isolatedProjects.collectAsStateWithLifecycle()
    val creditSummary by viewModel.creditUsageSummary.collectAsStateWithLifecycle()
    val workflowStages by viewModel.master20StepWorkflow.collectAsStateWithLifecycle()
    val diagnostics by viewModel.systemHealthDiagnostics.collectAsStateWithLifecycle()
    val notifications by viewModel.studioNotifications.collectAsStateWithLifecycle()
    val auditLogs by viewModel.securityAuditLogs.collectAsStateWithLifecycle()
    val feedback by viewModel.phase12Feedback.collectAsStateWithLifecycle()
    val isBusy by viewModel.isPhase12Busy.collectAsStateWithLifecycle()
    val phase1To21Report by viewModel.phase1To21Report.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .testTag("master_control_ecosystem_screen")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                IconButton(
                                    onClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("mc_back_btn")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to Dashboard",
                                        tint = TextPrimary
                                    )
                                }
                                Column {
                                    Text(
                                        text = stringResource(R.string.master_control_title),
                                        color = TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = stringResource(R.string.master_control_subtitle),
                                        color = NeonGold,
                                        fontSize = 10.sp
                                    )
                                }
                            }

                            if (isBusy) {
                                CircularProgressIndicator(
                                    color = CyberCyan,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                IconButton(
                                    onClick = { viewModel.refreshMasterControlEcosystem() },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("mc_refresh_btn")
                                ) {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = "Refresh Master Control Ecosystem",
                                        tint = CyberCyan
                                    )
                                }
                            }
                        }

                        feedback?.let { msg ->
                            Surface(
                                color = CyberCyan.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(0.5.dp, CyberCyan.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth().testTag("mc_feedback_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = msg,
                                        color = TextPrimary,
                                        fontSize = 10.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { viewModel.clearPhase12Feedback() },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Dismiss Feedback",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MASTER_CONTROL_TABS.forEachIndexed { index, label ->
                                val selected = selectedTab == index
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedTab = index },
                                    label = {
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("mc_tab_$index")
                                )
                            }
                        }
                    }
                }
            }

            item {
                when (selectedTab) {
                    0 -> MasterControlOverviewTab(
                        snapshot = snapshot,
                        activeProjectId = activeProjectId,
                        onNavigate = { viewModel.navigateTo(it) },
                        onRefresh = { viewModel.refreshMasterControlEcosystem() }
                    )
                    1 -> Phase1To21AuditTab(
                        report = phase1To21Report,
                        onRefresh = { viewModel.refreshPhase1To21Audit() },
                        onOpenPhase = { viewModel.navigateTo(it) }
                    )
                    2 -> Unified20EnginesTab(
                        engines = engines,
                        onExecutePing = { viewModel.executeEngineTaskFromMasterControl(it) },
                        onOpenEngineWorkspace = { viewModel.navigateTo(it) }
                    )
                    3 -> ProvidersAndJobsTab(
                        providers = providers,
                        jobs = jobs,
                        onTestProvider = { viewModel.testProviderConnectionPhase12(it) },
                        onOpenProviderConfig = { viewModel.navigateTo(AppScreen.PROVIDER_CONFIGURATION) },
                        onPauseJob = { viewModel.pauseUnifiedJob(it) },
                        onResumeJob = { viewModel.resumeUnifiedJob(it) },
                        onRetryJob = { viewModel.retryUnifiedJob(it) },
                        onCancelJob = { viewModel.cancelUnifiedJob(it) }
                    )
                    4 -> AssetsAndProjectsTab(
                        projects = projects,
                        activeProjectId = activeProjectId,
                        assets = assets,
                        onSwitchProject = { viewModel.switchActiveProjectPhase12(it) },
                        onCreateIsolatedProject = { t, g, l, d, s ->
                            viewModel.createIsolatedMovieProject(t, g, l, d, s, switchActive = true)
                        },
                        onExportProjectJson = { viewModel.exportActiveProjectJsonData() },
                        onOpenVault = { viewModel.navigateTo(AppScreen.GENERATED_ASSETS_GALLERY) }
                    )
                    5 -> Master20StepWorkflowTab(
                        stages = workflowStages,
                        onNavigateStage = { viewModel.navigateTo(it) }
                    )
                    else -> CreditsNotificationsSecurityTab(
                        creditSummary = creditSummary,
                        notifications = notifications,
                        diagnostics = diagnostics,
                        auditLogs = auditLogs,
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}
