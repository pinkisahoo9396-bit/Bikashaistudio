package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material.icons.filled.ViewTimeline
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orchestrator25.OrchestratorStepStatus
import com.example.orchestrator25.Phase25CostApprovalProposal
import com.example.orchestrator25.Phase25OrchestratorViewModel
import com.example.orchestrator25.Phase25UiState
import com.example.ui.theme.AdyaElectricRed
import com.example.ui.theme.AdyaNeonOrange
import com.example.ui.theme.AdyaQuantumPurple
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianCore
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

internal data class Phase25TabMeta(
    val index: Int,
    val label: String,
    val icon: ImageVector
)

private val Phase25Tabs = listOf(
    Phase25TabMeta(0, "Control", Icons.Default.MovieCreation),
    Phase25TabMeta(1, "20 Steps", Icons.Default.ViewTimeline),
    Phase25TabMeta(2, "AI Director", Icons.Default.TheaterComedy),
    Phase25TabMeta(3, "Scenes", Icons.Default.VideoLibrary),
    Phase25TabMeta(4, "Queue & Vault", Icons.Default.Queue),
    Phase25TabMeta(5, "Report", Icons.Default.Assessment)
)

/**
 * PHASE 25 – SUPREME ONE-CLICK FULL MOVIE PRODUCTION ORCHESTRATOR
 * Responsive Phone (ScrollableTabRow) & Tablet >= 840dp (NavigationRail) Control Center.
 */
@Composable
fun Phase25MovieOrchestratorScreen(
    projectId: String = "default_project",
    onBack: () -> Unit = {},
    onOpenAudioStudio: () -> Unit = {},
    onOpenFilmEditor: () -> Unit = {},
    onOpenCharacterStudio: () -> Unit = {},
    onOpenVideoStudio: () -> Unit = {},
    injectedViewModel: Phase25OrchestratorViewModel? = null,
    initialTabIndex: Int = 0
) {
    val context = LocalContext.current
    val viewModel = injectedViewModel ?: remember(projectId) {
        Phase25OrchestratorViewModel.createForContext(
            context = context,
            projectId = projectId,
            useWorkManager = true
        )
    }

    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by rememberSaveable { mutableIntStateOf(initialTabIndex.coerceIn(0, Phase25Tabs.lastIndex)) }

    BackHandler(onBack = onBack)

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("phase25_orchestrator_screen"),
        containerColor = DeepCharcoal,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(DeepCharcoal)
        ) {
            Phase25TopControlHeader(
                uiState = uiState,
                onBack = onBack,
                onPause = viewModel::pauseActiveJob,
                onResume = viewModel::resumeActiveJob,
                onCancel = viewModel::cancelActiveJob,
                onRefresh = viewModel::refreshReportAndVault
            )

            Phase25NotificationBanner(
                uiState = uiState,
                onDismiss = viewModel::dismissBanner
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val isTablet = maxWidth >= 840.dp
                if (isTablet) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        NavigationRail(
                            modifier = Modifier
                                .fillMaxHeight()
                                .testTag("phase25_tablet_nav_rail"),
                            containerColor = ObsidianCore,
                            contentColor = TextPrimary
                        ) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Phase25Tabs.forEach { tab ->
                                NavigationRailItem(
                                    selected = selectedTab == tab.index,
                                    onClick = { selectedTab = tab.index },
                                    modifier = Modifier.testTag("phase25_tab_${tab.index}"),
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = ObsidianCore,
                                        selectedTextColor = NeonGold,
                                        indicatorColor = NeonGold,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    )
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            Phase25TabContentHost(
                                selectedTab = selectedTab,
                                uiState = uiState,
                                viewModel = viewModel,
                                onNavigateToTab = { selectedTab = it },
                                onOpenAudioStudio = onOpenAudioStudio,
                                onOpenFilmEditor = onOpenFilmEditor,
                                onOpenCharacterStudio = onOpenCharacterStudio,
                                onOpenVideoStudio = onOpenVideoStudio
                            )
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        ScrollableTabRow(
                            selectedTabIndex = selectedTab,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("phase25_phone_tab_row"),
                            containerColor = ObsidianCore,
                            contentColor = NeonGold,
                            edgePadding = 12.dp,
                            divider = { HorizontalDivider(color = CharcoalBorder) }
                        ) {
                            Phase25Tabs.forEach { tab ->
                                Tab(
                                    selected = selectedTab == tab.index,
                                    onClick = { selectedTab = tab.index },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("phase25_tab_${tab.index}"),
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = tab.icon,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = if (selectedTab == tab.index) NeonGold else TextSecondary
                                            )
                                            Text(
                                                text = tab.label,
                                                fontSize = 12.sp,
                                                fontWeight = if (selectedTab == tab.index) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selectedTab == tab.index) NeonGold else TextSecondary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            Phase25TabContentHost(
                                selectedTab = selectedTab,
                                uiState = uiState,
                                viewModel = viewModel,
                                onNavigateToTab = { selectedTab = it },
                                onOpenAudioStudio = onOpenAudioStudio,
                                onOpenFilmEditor = onOpenFilmEditor,
                                onOpenCharacterStudio = onOpenCharacterStudio,
                                onOpenVideoStudio = onOpenVideoStudio
                            )
                        }
                    }
                }
            }
        }
    }

    val proposal = uiState.pendingCostProposal
    if (proposal != null) {
        Phase25CostApprovalDialog(
            proposal = proposal,
            onConfirm = viewModel::confirmPendingCostApproval,
            onCancel = viewModel::cancelPendingCostApproval
        )
    }
}

@Composable
private fun Phase25TabContentHost(
    selectedTab: Int,
    uiState: Phase25UiState,
    viewModel: Phase25OrchestratorViewModel,
    onNavigateToTab: (Int) -> Unit,
    onOpenAudioStudio: () -> Unit,
    onOpenFilmEditor: () -> Unit,
    onOpenCharacterStudio: () -> Unit,
    onOpenVideoStudio: () -> Unit
) {
    when (selectedTab) {
        0 -> Phase25ControlCenterTab(
            uiState = uiState,
            viewModel = viewModel,
            onStartAndInspectWorkflow = {
                viewModel.startMovieProduction()
            },
            onOpenWorkflowTab = { onNavigateToTab(1) },
            onOpenCharacterStudio = onOpenCharacterStudio,
            onOpenVideoStudio = onOpenVideoStudio,
            onOpenAudioStudio = onOpenAudioStudio,
            onOpenFilmEditor = onOpenFilmEditor
        )
        1 -> Phase25MasterWorkflowTab(
            uiState = uiState,
            onApproveCheckpoint = viewModel::approveStepCheckpoint,
            onRetryStep = viewModel::retryStep,
            onRequestCostApproval = viewModel::openCostApprovalForStep,
            onOpenControlTab = { onNavigateToTab(0) }
        )
        2 -> Phase25AiDirectorTab(
            uiState = uiState,
            onSaveSuggestion = viewModel::saveDirectorSuggestion,
            onApproveSuggestion = viewModel::approveDirectorSuggestion,
            onApproveDirectorStep = { viewModel.approveStepCheckpoint(9) }
        )
        3 -> Phase25SceneManagerTab(
            uiState = uiState,
            onApproveScene = viewModel::approveScene,
            onRetryOrGenerateScene = viewModel::retryOrGenerateScene
        )
        4 -> Phase25QueueAndVaultTab(
            uiState = uiState,
            onSelectJob = viewModel::selectJob,
            onUpdateBackendUrl = viewModel::updateTrustedBackendUrlDraft,
            onSaveBackendUrl = viewModel::saveTrustedBackendUrl,
            onRefreshProviders = viewModel::refreshProviderRoutesAndEstimate
        )
        else -> Phase25ProductionReportTab(
            uiState = uiState,
            onRefreshReport = viewModel::refreshReportAndVault,
            onOpenFilmEditor = onOpenFilmEditor
        )
    }
}

@Composable
private fun Phase25TopControlHeader(
    uiState: Phase25UiState,
    onBack: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onRefresh: () -> Unit
) {
    val activeJob = uiState.activeJob
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ObsidianBlack,
        border = BorderStroke(1.dp, CharcoalBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("phase25_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Studio",
                        tint = TextPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PHASE 25 • ONE-CLICK MOVIE ORCHESTRATOR",
                        color = NeonGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = activeJob?.movieTitle?.ifBlank { "Supreme 20-Engine Control Center" }
                            ?: "Supreme 20-Engine Control Center",
                        color = TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("phase25_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh production telemetry",
                        tint = CyberCyan
                    )
                }
            }

            if (activeJob != null) {
                val jobStatus = OrchestratorStepStatus.fromStored(activeJob.overallStatus)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Phase25StatusBadge(status = jobStatus)
                        Text(
                            text = "${uiState.completedStepsCount}/20 Steps • ${activeJob.language}",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = activeJob.jobId,
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }

                LinearProgressIndicator(
                    progress = { uiState.overallProgressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = CinemaGold,
                    trackColor = CharcoalElevated
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPause,
                        enabled = !activeJob.isPaused && !activeJob.isCancelled && !uiState.isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("phase25_pause_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, NeonAmber)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Pause,
                            contentDescription = "Pause movie production",
                            modifier = Modifier.size(16.dp),
                            tint = NeonAmber
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pause", color = NeonAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onResume,
                        enabled = !activeJob.isCancelled && !uiState.isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("phase25_resume_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, NeonEmerald)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Resume movie production",
                            modifier = Modifier.size(16.dp),
                            tint = NeonEmerald
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Resume", color = NeonEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onCancel,
                        enabled = !activeJob.isCancelled && !uiState.isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("phase25_cancel_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, AdyaElectricRed)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cancel,
                            contentDescription = "Cancel movie production safely",
                            modifier = Modifier.size(16.dp),
                            tint = AdyaElectricRed
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Cancel", color = AdyaElectricRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun Phase25NotificationBanner(
    uiState: Phase25UiState,
    onDismiss: () -> Unit
) {
    val err = uiState.errorMessage
    val msg = uiState.statusMessage
    if (err == null && msg == null) return

    val isError = err != null
    val accent = if (isError) AdyaElectricRed else CyberCyan
    val text = err ?: msg.orEmpty()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(if (isError) "phase25_error_banner" else "phase25_status_banner"),
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                color = TextPrimary,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss notification",
                    tint = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun Phase25CostApprovalDialog(
    proposal: Phase25CostApprovalProposal,
    onConfirm: (Double?, String) -> Unit,
    onCancel: () -> Unit
) {
    var budgetText by remember(proposal.approvalId) {
        mutableStateOf(proposal.verifiedEstimatedCostUsd?.toString() ?: "")
    }
    var userNote by remember(proposal.approvalId) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onCancel,
        modifier = Modifier.testTag("phase25_cost_approval_dialog"),
        containerColor = ObsidianBlack,
        title = {
            Text(
                text = "Cost Approval & Credit Control",
                color = NeonGold,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Provider: ${proposal.providerDisplayName}",
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
                Text(
                    text = "Operation: ${proposal.operationName}",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
                Surface(
                    color = CharcoalElevated,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = proposal.pricingDisclosure,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it },
                    label = { Text("Approved Budget Cap (USD, optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase25_cost_budget_input"),
                    colors = phase25TextFieldColors()
                )
                OutlinedTextField(
                    value = userNote,
                    onValueChange = { userNote = it },
                    label = { Text("Approval Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = phase25TextFieldColors()
                )
                Text(
                    text = "Paid cloud services never run automatically. Cancel safely if you do not want to approve paid charges.",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedBudget = budgetText.trim().toDoubleOrNull()
                    onConfirm(parsedBudget, userNote.trim())
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("phase25_confirm_cost_approval_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonGold,
                    contentColor = ObsidianCore
                )
            ) {
                Text("Approve Budget", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCancel,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("phase25_cancel_cost_approval_button")
            ) {
                Text("Cancel Safely", color = AdyaElectricRed, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
internal fun Phase25StatusBadge(
    status: OrchestratorStepStatus,
    modifier: Modifier = Modifier
) {
    val accent = statusAccentColor(status)
    Surface(
        modifier = modifier,
        color = accent.copy(alpha = 0.16f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.7f))
    ) {
        Text(
            text = status.displayLabel,
            color = accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            maxLines = 1
        )
    }
}

@Composable
internal fun Phase25RawStatusChip(
    label: String,
    rawStatus: String,
    modifier: Modifier = Modifier
) {
    val parsed = OrchestratorStepStatus.fromStored(rawStatus)
    val accent = statusAccentColor(parsed)
    Surface(
        modifier = modifier,
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
    ) {
        Text(
            text = "$label: ${parsed.displayLabel}",
            color = accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

internal fun statusAccentColor(status: OrchestratorStepStatus): Color = when (status) {
    OrchestratorStepStatus.NOT_STARTED -> TextMuted
    OrchestratorStepStatus.READY -> CyberCyan
    OrchestratorStepStatus.RUNNING -> NeonGold
    OrchestratorStepStatus.COMPLETED -> NeonEmerald
    OrchestratorStepStatus.FAILED -> AdyaElectricRed
    OrchestratorStepStatus.BLOCKED -> AdyaNeonOrange
    OrchestratorStepStatus.API_NOT_CONFIGURED -> NeonAmber
    OrchestratorStepStatus.WAITING_FOR_APPROVAL -> AdyaQuantumPurple
}

@Composable
internal fun Phase25SectionCard(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CharcoalBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = NeonGold,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
            content()
        }
    }
}

@Composable
internal fun phase25TextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NeonGold,
    unfocusedBorderColor = CharcoalBorder,
    focusedLabelColor = NeonGold,
    unfocusedLabelColor = TextSecondary,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = NeonGold,
    focusedContainerColor = CharcoalElevated,
    unfocusedContainerColor = CharcoalElevated
)
