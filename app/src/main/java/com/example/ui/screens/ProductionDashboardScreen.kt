package com.example.ui.screens

import java.util.Locale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.ProductionWorkflowStep
import com.example.model.WorkflowStepStatus
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.ProductionViewModel
import com.example.ui.theme.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew

/**
 * ProductionDashboardScreen
 *
 * Executive Hollywood Studio Production Dashboard:
 * Visualizes project workflow progress across all 20 cinematic engines with:
 * - Real-time status badges for each completed, pending, in-progress, or failed/blocked step
 * - Master progress bar (0-100%) and stage execution telemetry
 * - Hand-off verification summaries between adjacent engines
 * - Filter pills (All, Completed, In Progress, Pending, Failed/Blocked)
 * - Scene Review & Approval gatekeeper (Approve/Reject scenes for downstream assembly)
 * - One-click autonomous 20-stage pipeline orchestrator
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductionDashboardScreen(
    modifier: Modifier = Modifier,
    productionViewModel: ProductionViewModel = viewModel(),
    cinemaStudioViewModel: CinemaStudioViewModel? = null,
    onNavigateBack: (() -> Unit)? = null,
    onNavigateToEngine: ((Int) -> Unit)? = null
) {
    val context = LocalContext.current
    val activeProject by productionViewModel.activeProject.collectAsStateWithLifecycle()
    val workflowSteps by productionViewModel.workflowSteps.collectAsStateWithLifecycle()
    val overallProgress by productionViewModel.overallProgress.collectAsStateWithLifecycle()
    val isExecuting by productionViewModel.isExecuting.collectAsStateWithLifecycle()
    val statusMessage by productionViewModel.currentStatusMessage.collectAsStateWithLifecycle()
    val activeStepNumber by productionViewModel.activeStepNumber.collectAsStateWithLifecycle()
    val selectedFilter by productionViewModel.selectedStatusFilter.collectAsStateWithLifecycle()
    val searchQuery by productionViewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedStepDetail by productionViewModel.selectedStepDetail.collectAsStateWithLifecycle()
    val approvedScenes by productionViewModel.approvedScenes.collectAsStateWithLifecycle()
    val totalScenesCount by productionViewModel.totalScenesCount.collectAsStateWithLifecycle()
    val estimatedCost by productionViewModel.estimatedCostUsd.collectAsStateWithLifecycle()

    val filteredSteps = remember(workflowSteps, selectedFilter, searchQuery) {
        productionViewModel.getFilteredSteps()
    }

    BackHandler {
        if (onNavigateBack != null) {
            onNavigateBack()
        } else if (cinemaStudioViewModel != null) {
            cinemaStudioViewModel.navigateTo(AppScreen.DASHBOARD)
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("production_dashboard_screen"),
        containerColor = DeepCharcoal,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "PRODUCTION DASHBOARD",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (isExecuting) CyberCyan.copy(alpha = 0.2f) else NeonEmerald.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, if (isExecuting) CyberCyan else NeonEmerald)
                            ) {
                                Text(
                                    text = if (isExecuting) "EXECUTING" else if (overallProgress == 100) "COMPLETED" else "READY",
                                    color = if (isExecuting) CyberCyan else if (overallProgress == 100) NeonEmerald else NeonGold,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "20 Cinema Engines Autonomous Pipeline Tracker",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (onNavigateBack != null) {
                                onNavigateBack()
                            } else if (cinemaStudioViewModel != null) {
                                cinemaStudioViewModel.navigateTo(AppScreen.DASHBOARD)
                            }
                        },
                        modifier = Modifier.testTag("back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Dashboard",
                            tint = NeonGold
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            productionViewModel.resetPipeline()
                            Toast.makeText(context, "Production Pipeline Reset", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("reset_pipeline_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = "Reset Pipeline",
                            tint = TextSecondary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ObsidianBlack
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            // Section 1: Executive Master Header Card
            item {
                ExecutiveMasterHeader(
                    projectTitle = activeProject?.title ?: "MAYAAVI: THE ULTRA CINEMA",
                    genre = activeProject?.genre ?: "Sci-Fi",
                    durationMinutes = activeProject?.durationMinutes ?: 154,
                    visualStyle = activeProject?.visualStyle ?: "IMAX 70mm",
                    progressPercent = overallProgress,
                    statusMessage = statusMessage,
                    isExecuting = isExecuting,
                    activeStep = activeStepNumber,
                    estimatedCost = estimatedCost,
                    onExecutePipeline = {
                        productionViewModel.startProductionPipeline()
                        Toast.makeText(context, "Starting 20-Engine Sequential Pipeline...", Toast.LENGTH_SHORT).show()
                    },
                    onPausePipeline = {
                        productionViewModel.pauseOrCancelPipeline()
                    }
                )
            }

            // Section 2: KPI Metrics Strip
            item {
                ProductionKpiStrip(
                    completedCount = productionViewModel.completedStepsCount,
                    inProgressCount = productionViewModel.inProgressStepsCount,
                    pendingCount = productionViewModel.pendingStepsCount,
                    failedCount = productionViewModel.failedOrBlockedStepsCount,
                    totalSteps = 20
                )
            }

            // Section 3: Scene Review & Approval Gatekeeper (PART 7 Requirement)
            item {
                SceneApprovalGatekeeper(
                    totalScenes = totalScenesCount,
                    approvedScenes = approvedScenes,
                    onApproveScene = { sceneNum ->
                        productionViewModel.approveScene(sceneNum)
                        Toast.makeText(context, "Scene #$sceneNum Approved for Assembly", Toast.LENGTH_SHORT).show()
                    },
                    onRejectScene = { sceneNum ->
                        productionViewModel.rejectScene(sceneNum)
                        Toast.makeText(context, "Scene #$sceneNum Flagged for Regeneration", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            // Section 4: Filter Pills & Search
            item {
                FilterAndSearchStrip(
                    selectedFilter = selectedFilter,
                    searchQuery = searchQuery,
                    completedCount = productionViewModel.completedStepsCount,
                    inProgressCount = productionViewModel.inProgressStepsCount,
                    pendingCount = productionViewModel.pendingStepsCount,
                    failedCount = productionViewModel.failedOrBlockedStepsCount,
                    onSelectFilter = { filter -> productionViewModel.setStatusFilter(filter) },
                    onQueryChange = { query -> productionViewModel.setSearchQuery(query) }
                )
            }

            // Section 5: Step List Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "20-STAGE CINEMATIC TIMELINE (${filteredSteps.size}/20)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = NeonGold
                    )
                    Text(
                        text = "Tap step for artifact hand-off",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Section 6: 20 Workflow Steps
            items(filteredSteps, key = { it.stepNumber }) { step ->
                ProductionStepCard(
                    step = step,
                    isActive = step.stepNumber == activeStepNumber,
                    onClick = {
                        productionViewModel.selectStepDetail(step)
                    },
                    onRetry = {
                        productionViewModel.retryStep(step.stepNumber)
                    },
                    onNavigateEngine = {
                        if (onNavigateToEngine != null) {
                            onNavigateToEngine(step.engineNumber)
                        } else if (cinemaStudioViewModel != null) {
                            cinemaStudioViewModel.navigateToEngine(step.engineNumber)
                        }
                    }
                )
            }

            // Bottom Spacing
            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Step Detail Inspector Dialog
    selectedStepDetail?.let { step ->
        StepDetailInspectorDialog(
            step = step,
            onDismiss = { productionViewModel.selectStepDetail(null) },
            onRetry = {
                productionViewModel.retryStep(step.stepNumber)
                productionViewModel.selectStepDetail(null)
            },
            onCopySummary = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("Step Output", step.outputSummary.ifBlank { step.details })
                clipboard.setPrimaryClip(clip)
                Toast.makeText(context, "Output Summary copied to clipboard", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

// ==========================================
// COMPONENT 1: EXECUTIVE MASTER HEADER
// ==========================================
@Composable
private fun ExecutiveMasterHeader(
    projectTitle: String,
    genre: String,
    durationMinutes: Int,
    visualStyle: String,
    progressPercent: Int,
    statusMessage: String,
    isExecuting: Boolean,
    activeStep: Int?,
    estimatedCost: Double,
    onExecutePipeline: () -> Unit,
    onPausePipeline: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Project Metadata Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = projectTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$genre • $durationMinutes min • $visualStyle",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = DeepCharcoal,
                    border = BorderStroke(1.dp, CharcoalBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "COMPUTE COST",
                            fontSize = 9.sp,
                            color = TextSecondary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$${String.format(Locale.US, "%.3f", estimatedCost)}",
                            fontSize = 12.sp,
                            color = NeonGold,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Master Progress Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "OVERALL PIPELINE COMPLETION",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$progressPercent%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = if (progressPercent == 100) NeonEmerald else NeonGold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { progressPercent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = if (progressPercent == 100) NeonEmerald else NeonGold,
                trackColor = CharcoalElevated
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Current Status Message
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isExecuting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = CyberCyan
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                } else {
                    Icon(
                        imageVector = if (progressPercent == 100) Icons.Default.CheckCircle else Icons.Default.Info,
                        contentDescription = null,
                        tint = if (progressPercent == 100) NeonEmerald else NeonGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = if (activeStep != null) "Stage $activeStep/20: $statusMessage" else statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isExecuting) CyberCyan else TextPrimary,
                    maxLines = 2
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (isExecuting) onPausePipeline() else onExecutePipeline()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("run_pipeline_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isExecuting) CrimsonRed else NeonGold,
                        contentColor = if (isExecuting) Color.White else DeepCharcoal
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = if (isExecuting) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isExecuting) "PAUSE PIPELINE" else if (progressPercent == 100) "RE-RUN PIPELINE" else "EXECUTE 20 ENGINES",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

// ==========================================
// COMPONENT 2: KPI METRICS STRIP
// ==========================================
@Composable
private fun ProductionKpiStrip(
    completedCount: Int,
    inProgressCount: Int,
    pendingCount: Int,
    failedCount: Int,
    totalSteps: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        KpiBadgeCard(
            modifier = Modifier.weight(1f),
            label = "COMPLETED",
            value = "$completedCount/$totalSteps",
            accentColor = NeonEmerald,
            icon = Icons.Default.CheckCircle
        )
        KpiBadgeCard(
            modifier = Modifier.weight(1f),
            label = "IN PROGRESS",
            value = "$inProgressCount",
            accentColor = CyberCyan,
            icon = Icons.Default.Sync
        )
        KpiBadgeCard(
            modifier = Modifier.weight(1f),
            label = "PENDING",
            value = "$pendingCount",
            accentColor = TextSecondary,
            icon = Icons.Default.HourglassEmpty
        )
        KpiBadgeCard(
            modifier = Modifier.weight(1f),
            label = "BLOCKED/FAIL",
            value = "$failedCount",
            accentColor = if (failedCount > 0) NeonAmber else CharcoalBorder,
            icon = Icons.Default.Warning
        )
    }
}

@Composable
private fun KpiBadgeCard(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = ObsidianBlack,
        border = BorderStroke(1.dp, CharcoalBorder)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = label,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                color = accentColor
            )
        }
    }
}

// ==========================================
// COMPONENT 3: SCENE REVIEW & APPROVAL GATEKEEPER
// ==========================================
@Composable
private fun SceneApprovalGatekeeper(
    totalScenes: Int,
    approvedScenes: Set<Int>,
    onApproveScene: (Int) -> Unit,
    onRejectScene: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(1.dp, CharcoalBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.MovieFilter,
                        contentDescription = null,
                        tint = NeonGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "SCENE REVIEW & GATEKEEPER",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = NeonEmerald.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, NeonEmerald)
                ) {
                    Text(
                        text = "${approvedScenes.size}/$totalScenes APPROVED",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonEmerald,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Authorize generated scenes before final 9-track editing timeline assembly:",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (sceneNum in 1..totalScenes) {
                    val isApproved = approvedScenes.contains(sceneNum)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isApproved) NeonEmerald.copy(alpha = 0.15f) else CharcoalElevated,
                        border = BorderStroke(
                            1.dp,
                            if (isApproved) NeonEmerald else CharcoalBorder
                        ),
                        modifier = Modifier.clickable {
                            if (isApproved) onRejectScene(sceneNum) else onApproveScene(sceneNum)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isApproved) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (isApproved) NeonEmerald else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Scene #$sceneNum",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isApproved) TextPrimary else TextSecondary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isApproved) "PASS" else "PENDING",
                                fontSize = 9.sp,
                                color = if (isApproved) NeonEmerald else NeonAmber
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// COMPONENT 4: FILTER AND SEARCH STRIP
// ==========================================
@Composable
private fun FilterAndSearchStrip(
    selectedFilter: WorkflowStepStatus?,
    searchQuery: String,
    completedCount: Int,
    inProgressCount: Int,
    pendingCount: Int,
    failedCount: Int,
    onSelectFilter: (WorkflowStepStatus?) -> Unit,
    onQueryChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Search Input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_field"),
            placeholder = {
                Text(
                    text = "Search engines, artifacts, or steps...",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = ObsidianBlack,
                unfocusedContainerColor = ObsidianBlack,
                focusedBorderColor = NeonGold,
                unfocusedBorderColor = CharcoalBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            shape = RoundedCornerShape(8.dp),
            singleLine = true
        )

        // Filter Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterPill(
                label = "ALL (20)",
                isSelected = selectedFilter == null,
                onClick = { onSelectFilter(null) },
                testTag = "filter_all"
            )
            FilterPill(
                label = "COMPLETED ($completedCount)",
                isSelected = selectedFilter == WorkflowStepStatus.COMPLETED,
                accentColor = NeonEmerald,
                onClick = { onSelectFilter(WorkflowStepStatus.COMPLETED) },
                testTag = "filter_completed"
            )
            FilterPill(
                label = "IN PROGRESS ($inProgressCount)",
                isSelected = selectedFilter == WorkflowStepStatus.IN_PROGRESS,
                accentColor = CyberCyan,
                onClick = { onSelectFilter(WorkflowStepStatus.IN_PROGRESS) },
                testTag = "filter_in_progress"
            )
            FilterPill(
                label = "PENDING ($pendingCount)",
                isSelected = selectedFilter == WorkflowStepStatus.PENDING,
                accentColor = TextSecondary,
                onClick = { onSelectFilter(WorkflowStepStatus.PENDING) },
                testTag = "filter_pending"
            )
            FilterPill(
                label = "BLOCKED / FAILED ($failedCount)",
                isSelected = selectedFilter == WorkflowStepStatus.FAILED,
                accentColor = NeonAmber,
                onClick = { onSelectFilter(WorkflowStepStatus.FAILED) },
                testTag = "filter_failed"
            )
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    isSelected: Boolean,
    accentColor: Color = NeonGold,
    onClick: () -> Unit,
    testTag: String = ""
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) accentColor.copy(alpha = 0.2f) else ObsidianBlack,
        border = BorderStroke(
            1.dp,
            if (isSelected) accentColor else CharcoalBorder
        ),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) accentColor else TextSecondary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

// ==========================================
// COMPONENT 5: PRODUCTION STEP CARD
// ==========================================
@Composable
private fun ProductionStepCard(
    step: ProductionWorkflowStep,
    isActive: Boolean,
    onClick: () -> Unit,
    onRetry: () -> Unit,
    onNavigateEngine: () -> Unit
) {
    val statusColor = when (step.status) {
        WorkflowStepStatus.COMPLETED -> NeonEmerald
        WorkflowStepStatus.IN_PROGRESS -> CyberCyan
        WorkflowStepStatus.PENDING -> TextSecondary
        WorkflowStepStatus.FAILED -> CrimsonRed
        WorkflowStepStatus.BLOCKED_API_REQUIRED -> NeonAmber
        WorkflowStepStatus.SKIPPED -> TextMuted
    }

    val statusIcon = when (step.status) {
        WorkflowStepStatus.COMPLETED -> Icons.Default.CheckCircle
        WorkflowStepStatus.IN_PROGRESS -> Icons.Default.Sync
        WorkflowStepStatus.PENDING -> Icons.Default.HourglassEmpty
        WorkflowStepStatus.FAILED -> Icons.Default.Error
        WorkflowStepStatus.BLOCKED_API_REQUIRED -> Icons.Default.Key
        WorkflowStepStatus.SKIPPED -> Icons.Default.SkipNext
    }

    val statusText = when (step.status) {
        WorkflowStepStatus.COMPLETED -> "COMPLETED"
        WorkflowStepStatus.IN_PROGRESS -> "IN PROGRESS"
        WorkflowStepStatus.PENDING -> "PENDING"
        WorkflowStepStatus.FAILED -> "FAILED"
        WorkflowStepStatus.BLOCKED_API_REQUIRED -> "BLOCKED / API REQUIRED"
        WorkflowStepStatus.SKIPPED -> "SKIPPED"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("step_card_${step.stepNumber}"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(
            1.dp,
            if (isActive) CyberCyan else CharcoalBorder
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Step Number, Title, Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Step Number Badge
                Surface(
                    shape = CircleShape,
                    color = DeepCharcoal,
                    border = BorderStroke(1.dp, if (isActive) CyberCyan else statusColor),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = String.format(Locale.US, "%02d", step.stepNumber),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isActive) CyberCyan else statusColor
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Step Title & Engine Name
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Engine ${step.engineNumber}: ${step.engineName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonGold,
                        fontSize = 11.sp
                    )
                }

                // Status Badge
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = statusColor.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, statusColor)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = statusText,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Details / Description
            Text(
                text = step.details,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                lineHeight = 16.sp
            )

            // Output Hand-Off Summary if available
            if (step.outputSummary.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = DeepCharcoal,
                    border = BorderStroke(1.dp, CharcoalBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.DataObject,
                            contentDescription = null,
                            tint = if (step.status == WorkflowStepStatus.BLOCKED_API_REQUIRED) NeonAmber else CyberCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = step.outputSummary,
                            fontSize = 11.sp,
                            color = if (step.status == WorkflowStepStatus.BLOCKED_API_REQUIRED) NeonAmber else TextPrimary,
                            maxLines = 2
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step.status == WorkflowStepStatus.FAILED || step.status == WorkflowStepStatus.BLOCKED_API_REQUIRED) {
                    TextButton(
                        onClick = onRetry,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = NeonAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Retry Step",
                            fontSize = 11.sp,
                            color = NeonAmber
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }

                TextButton(
                    onClick = onNavigateEngine,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        tint = NeonGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Open Engine",
                        fontSize = 11.sp,
                        color = NeonGold
                    )
                }
            }
        }
    }
}

// ==========================================
// COMPONENT 6: STEP DETAIL INSPECTOR DIALOG
// ==========================================
@Composable
private fun StepDetailInspectorDialog(
    step: ProductionWorkflowStep,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onCopySummary: () -> Unit
) {
    val statusColor = when (step.status) {
        WorkflowStepStatus.COMPLETED -> NeonEmerald
        WorkflowStepStatus.IN_PROGRESS -> CyberCyan
        WorkflowStepStatus.PENDING -> TextSecondary
        WorkflowStepStatus.FAILED -> CrimsonRed
        WorkflowStepStatus.BLOCKED_API_REQUIRED -> NeonAmber
        WorkflowStepStatus.SKIPPED -> TextMuted
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = "STEP ${String.format(Locale.US, "%02d", step.stepNumber)}: ${step.title}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = TextPrimary
                )
                Text(
                    text = "Engine ${step.engineNumber}: ${step.engineName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonGold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Status Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "EXECUTION STATUS",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = statusColor.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, statusColor)
                    ) {
                        Text(
                            text = step.status.name,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // Specification / Details
                Column {
                    Text(
                        text = "STAGE SPECIFICATION",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = step.details,
                        fontSize = 12.sp,
                        color = TextPrimary,
                        lineHeight = 16.sp
                    )
                }

                // Output Hand-Off
                Column {
                    Text(
                        text = "ARTIFACT HAND-OFF SUMMARY",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = DeepCharcoal,
                        border = BorderStroke(1.dp, CharcoalBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (step.outputSummary.isNotBlank()) step.outputSummary else "Pending execution hand-off.",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = if (step.outputSummary.isNotBlank()) CyberCyan else TextSecondary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (step.status == WorkflowStepStatus.BLOCKED_API_REQUIRED) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = NeonAmber.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, NeonAmber),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Key,
                                contentDescription = null,
                                tint = NeonAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Zero-Mock Policy: External provider credentials must be configured in Provider Configuration screen.",
                                fontSize = 10.sp,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onCopySummary,
                colors = ButtonDefaults.buttonColors(containerColor = CharcoalElevated)
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = TextPrimary
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Copy Hand-off", fontSize = 11.sp, color = TextPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = NeonGold)
            }
        },
        containerColor = ObsidianBlack,
        shape = RoundedCornerShape(12.dp)
    )
}
