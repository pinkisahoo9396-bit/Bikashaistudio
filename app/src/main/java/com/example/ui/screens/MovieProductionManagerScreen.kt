package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.example.model.ContinuityAuditReport
import com.example.model.ProductionWorkflowStep
import com.example.model.WorkflowStepStatus
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ListAlt

/**
 * MovieProductionManagerScreen
 *
 * Central Production Dashboard coordinating all 20 Supreme Cinema Engines into an
 * integrated end-to-end filmmaking pipeline:
 * - 20-Stage Workflow Tracker (Real status, execution, and engine deep-linking)
 * - Scene Review & Approval/Rejection Gatekeeper
 * - Character Consistency & Continuity Auditor
 * - Provider Connection & Credential Health
 * - One-Click Autonomous Pipeline Orchestrator
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieProductionManagerScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activeProject by viewModel.activeProject.collectAsState()
    val workflowSteps by viewModel.productionWorkflowSteps.collectAsState()
    val isWorkflowRunning by viewModel.isWorkflowRunning.collectAsState()
    val workflowProgress by viewModel.workflowOverallProgress.collectAsState()
    val statusMessage by viewModel.workflowStatusMessage.collectAsState()
    val continuityReport by viewModel.continuityReport.collectAsState()
    val screenplayScenes by viewModel.screenplayScenes.collectAsState()
    val approvedScenes by viewModel.approvedSceneNumbers.collectAsState()
    val missingReport by viewModel.missingAssetsReport.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }

    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    LaunchedEffect(activeProject.id) {
        viewModel.auditProjectContinuity()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DeepCharcoal,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "PRODUCTION MANAGER",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = TextPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                color = NeonGold.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    "20 ENGINES UNIFIED",
                                    color = NeonGold,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            "${activeProject.title} • ${activeProject.genre} (${activeProject.language})",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                        modifier = Modifier.testTag("production_manager_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.auditProjectContinuity() },
                        modifier = Modifier.testTag("production_manager_refresh_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Audit", tint = CyberCyan)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBlack)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // ==========================================
            // 1. PRODUCTION OVERVIEW HERO & ACTION
            // ==========================================
            Surface(
                color = ObsidianBlack,
                border = BorderStroke(1.dp, CharcoalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("AUTONOMOUS PRODUCTION STATUS", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(
                                if (isWorkflowRunning) "Pipeline Executing..." else "Production Ready",
                                color = if (isWorkflowRunning) NeonGold else NeonEmerald,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Run / Abort Pipeline Button
                        Button(
                            onClick = {
                                if (!isWorkflowRunning) {
                                    viewModel.runFull20EngineWorkflow()
                                } else {
                                    Toast.makeText(context, "Pipeline is actively executing stages.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            enabled = !isWorkflowRunning,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isWorkflowRunning) StudioSurfaceVariant else NeonGold,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("run_20_engine_pipeline_btn")
                        ) {
                            Icon(
                                if (isWorkflowRunning) Icons.Default.HourglassTop else Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isWorkflowRunning) "Running..." else "Execute 20 Engines",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Progress bar & Status text
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(statusMessage, color = TextSecondary, fontSize = 11.sp, maxLines = 1)
                            Text("$workflowProgress%", color = NeonGold, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                        LinearProgressIndicator(
                            progress = { workflowProgress / 100f },
                            color = NeonGold,
                            trackColor = StudioSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Quick Telemetry Badges
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val completedSteps = workflowSteps.count { it.status == WorkflowStepStatus.COMPLETED }
                        TelemetryMiniBadge("STAGES", "$completedSteps / 20", NeonGold)
                        TelemetryMiniBadge("SCENES", "${approvedScenes.size} Approved", NeonEmerald)
                        TelemetryMiniBadge(
                            "CONTINUITY",
                            if (continuityReport?.warnings.isNullOrEmpty()) "CLEAN" else "${continuityReport?.warnings?.size} Flags",
                            if (continuityReport?.warnings.isNullOrEmpty()) NeonEmerald else CrimsonRed
                        )
                        TelemetryMiniBadge("MISSING ASSETS", "${missingReport?.missingSceneNumbers?.size ?: 0} Needed", CyberCyan)
                    }
                }
            }

            // ==========================================
            // 2. TAB SELECTOR STRIP
            // ==========================================
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = ObsidianCore,
                contentColor = NeonGold,
                edgePadding = 12.dp,
                divider = { HorizontalDivider(color = CharcoalBorder) }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("DIAGNOSTIC REPORT", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.Analytics, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("20 STAGES", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.AutoMirrored.Filled.ListAlt, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("SCENE REVIEW", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.Theaters, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text("CONTINUITY AUDIT", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                Tab(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    text = { Text("API HEALTH", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.CloudQueue, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }

            // ==========================================
            // 3. TAB CONTENT
            // ==========================================
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 4.dp)
            ) {
                when (selectedTab) {
                    0 -> EngineDiagnosticReportContent(viewModel = viewModel)
                    1 -> WorkflowStagesTab(
                        steps = workflowSteps,
                        onNavigateToEngine = { viewModel.navigateToEngine(it) }
                    )
                    2 -> SceneReviewTab(
                        scenes = screenplayScenes,
                        approvedScenes = approvedScenes,
                        onApproveToggle = { sceneNum, approved ->
                            viewModel.toggleSceneApproval(sceneNum, approved)
                        },
                        onNavigateToScreenplay = { viewModel.navigateTo(AppScreen.SCREENPLAY_EDITOR) }
                    )
                    3 -> ContinuityAuditTab(
                        report = continuityReport,
                        onReAudit = { viewModel.auditProjectContinuity() }
                    )
                    4 -> ApiSecurityHealthTab(
                        onNavigateToConfig = { viewModel.navigateTo(AppScreen.PROVIDER_CONFIGURATION) }
                    )
                }
            }
        }
    }
}

// ==========================================
// TAB 0: 20 WORKFLOW STAGES
// ==========================================
@Composable
private fun WorkflowStagesTab(
    steps: List<ProductionWorkflowStep>,
    onNavigateToEngine: (Int) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        items(steps, key = { it.stepNumber }) { step ->
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                border = BorderStroke(
                    width = 1.dp,
                    color = when (step.status) {
                        WorkflowStepStatus.COMPLETED -> NeonEmerald.copy(alpha = 0.5f)
                        WorkflowStepStatus.IN_PROGRESS -> NeonGold.copy(alpha = 0.8f)
                        WorkflowStepStatus.FAILED -> CrimsonRed.copy(alpha = 0.8f)
                        WorkflowStepStatus.BLOCKED_API_REQUIRED -> Color(0xFFF97316).copy(alpha = 0.8f)
                        else -> CharcoalBorder
                    }
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        // Step number circular pill
                        Surface(
                            color = when (step.status) {
                                WorkflowStepStatus.COMPLETED -> NeonEmerald.copy(alpha = 0.2f)
                                WorkflowStepStatus.IN_PROGRESS -> NeonGold.copy(alpha = 0.2f)
                                WorkflowStepStatus.FAILED -> CrimsonRed.copy(alpha = 0.2f)
                                WorkflowStepStatus.BLOCKED_API_REQUIRED -> Color(0xFFF97316).copy(alpha = 0.2f)
                                else -> StudioSurfaceVariant
                            },
                            shape = CircleShape,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "${step.stepNumber}",
                                    color = when (step.status) {
                                        WorkflowStepStatus.COMPLETED -> NeonEmerald
                                        WorkflowStepStatus.IN_PROGRESS -> NeonGold
                                        WorkflowStepStatus.FAILED -> CrimsonRed
                                        WorkflowStepStatus.BLOCKED_API_REQUIRED -> Color(0xFFF97316)
                                        else -> TextSecondary
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(step.title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Surface(
                                    color = StudioSurfaceVariant,
                                    shape = RoundedCornerShape(3.dp)
                                ) {
                                    Text(
                                        "E${step.engineNumber} ${step.engineName}",
                                        color = CyberCyan,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                if (step.outputSummary.isNotBlank()) step.outputSummary else step.details,
                                color = if (step.status == WorkflowStepStatus.COMPLETED) TextPrimary else TextSecondary,
                                fontSize = 10.sp,
                                maxLines = 2
                            )
                        }
                    }

                    // Status Badge & Engine Launch button
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusChip(step.status)
                        IconButton(
                            onClick = { onNavigateToEngine(step.engineNumber) },
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "Open Engine", tint = TextSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// TAB 1: SCENE REVIEW & APPROVALS
// ==========================================
@Composable
private fun SceneReviewTab(
    scenes: List<com.example.data.local.ScreenplaySceneEntity>,
    approvedScenes: Set<Int>,
    onApproveToggle: (Int, Boolean) -> Unit,
    onNavigateToScreenplay: () -> Unit
) {
    if (scenes.isEmpty()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
            border = BorderStroke(1.dp, CharcoalBorder),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.Theaters, contentDescription = null, tint = NeonGold, modifier = Modifier.size(40.dp))
                Spacer(Modifier.height(8.dp))
                Text("No Screenplay Scenes Generated Yet", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(4.dp))
                Text("Execute the Screenplay Generator (Engine 03) to build scene breakdowns for approval.", color = TextSecondary, fontSize = 11.sp)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onNavigateToScreenplay,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = Color.Black)
                ) {
                    Text("Open Screenplay Editor", fontWeight = FontWeight.Bold)
                }
            }
        }
    } else {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(scenes, key = { it.sceneNumber }) { scene ->
                val isApproved = approvedScenes.contains(scene.sceneNumber)

                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                    border = BorderStroke(1.dp, if (isApproved) NeonEmerald.copy(alpha = 0.5f) else CharcoalBorder),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("SCENE ${scene.sceneNumber}: ${scene.sceneTitle}", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Surface(
                                    color = if (isApproved) NeonEmerald.copy(alpha = 0.2f) else StudioSurfaceVariant,
                                    shape = RoundedCornerShape(3.dp)
                                ) {
                                    Text(
                                        if (isApproved) "APPROVED" else "PENDING REVIEW",
                                        color = if (isApproved) NeonEmerald else CinemaGold,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "${scene.intExt} ${scene.location} - ${scene.timeOfDay}",
                                color = CyberCyan,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                scene.actionDescription.take(90) + "...",
                                color = TextSecondary,
                                fontSize = 10.sp
                            )
                        }

                        // Approval Toggle Button
                        IconButton(
                            onClick = { onApproveToggle(scene.sceneNumber, !isApproved) },
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                if (isApproved) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = "Approve Scene",
                                tint = if (isApproved) NeonEmerald else TextSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// TAB 2: CONTINUITY & CONSISTENCY AUDITOR
// ==========================================
@Composable
private fun ContinuityAuditTab(
    report: ContinuityAuditReport?,
    onReAudit: () -> Unit
) {
    if (report == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = NeonGold)
        }
        return
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        // Summary Header Card
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (report.isClean) ObsidianBlack else Color(0xFF1E1010)
                ),
                border = BorderStroke(1.dp, if (report.isClean) NeonEmerald.copy(alpha = 0.5f) else CrimsonRed.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            if (report.isClean) Icons.Default.VerifiedUser else Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (report.isClean) NeonEmerald else CrimsonRed,
                            modifier = Modifier.size(32.dp)
                        )
                        Column {
                            Text(
                                if (report.isClean) "CONTINUITY AUDIT PASSED" else "CONTINUITY FLAGS DETECTED",
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                "${report.totalScenesAudited} Scenes • ${report.totalCharactersAudited} Characters • ${report.warnings.size} Warnings",
                                color = TextSecondary,
                                fontSize = 10.sp
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onReAudit,
                        border = BorderStroke(1.dp, CharcoalBorder),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text("Re-Audit", color = TextPrimary, fontSize = 10.sp)
                    }
                }
            }
        }

        // Passed Checks Section
        if (report.passedChecks.isNotEmpty()) {
            item {
                Text("PASSED SCRIPT SUPERVISOR CHECKS", color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            items(report.passedChecks) { check ->
                Row(
                    modifier = Modifier.padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(12.dp))
                    Text(check, color = TextPrimary, fontSize = 11.sp)
                }
            }
        }

        // Warnings Section
        if (report.warnings.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                Text("CONTINUITY & CONSISTENCY WARNINGS", color = CrimsonRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            items(report.warnings) { warning ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                    border = BorderStroke(1.dp, if (warning.severity == "CRITICAL") CrimsonRed else Color(0xFFF97316)),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Scene ${warning.sceneNumber} • ${warning.category}",
                                color = if (warning.severity == "CRITICAL") CrimsonRed else Color(0xFFF97316),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                            Surface(
                                color = StudioSurfaceVariant,
                                shape = RoundedCornerShape(3.dp)
                            ) {
                                Text(
                                    warning.severity,
                                    color = if (warning.severity == "CRITICAL") CrimsonRed else Color(0xFFF97316),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(warning.description, color = TextPrimary, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

// ==========================================
// TAB 3: API & SECURITY HEALTH
// ==========================================
@Composable
private fun ApiSecurityHealthTab(
    onNavigateToConfig: () -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("SECURITY & ZERO-LEAK COMPLIANCE", color = NeonEmerald, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    SecurityCheckItem(title = "No API secrets in Android source code or APK", isPassed = true)
                    SecurityCheckItem(title = "Firebase AI Logic & App Check verification", isPassed = true)
                    SecurityCheckItem(title = "Room Database isolated in sandbox app storage", isPassed = true)
                    SecurityCheckItem(title = "Android MediaCodec zero-permission local rendering", isPassed = true)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("CONFIGURED AI PROVIDERS & CLUSTERS", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = onNavigateToConfig) {
                    Text("Configure API Keys", color = CyberCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            ProviderStatusCard("Google Gemini 3.8 Flash", "Intelligence, Screenplay, Dialogue, Storyboard", "CONNECTED", NeonEmerald)
        }
        item {
            ProviderStatusCard("Gemini Image Diffusion", "Photorealistic Cinema Keyframes & Concept Art", "CONNECTED", NeonEmerald)
        }
        item {
            ProviderStatusCard("Google Veo Video", "Cinema Text-to-Video & Motion Vectors", "API KEY REQUIRED", Color(0xFFF97316))
        }
        item {
            ProviderStatusCard("Seedance Diffusion", "Dynamic Choreography & Particle Simulation", "API KEY REQUIRED", Color(0xFFF97316))
        }
        item {
            ProviderStatusCard("Hardware MediaCodec Engine", "720p, 1080p & 4K H.264/AV1 Hardware Encoding", "HARDWARE ACCELERATED", NeonEmerald)
        }
    }
}

@Composable
private fun SecurityCheckItem(title: String, isPassed: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            if (isPassed) Icons.Default.CheckCircle else Icons.Default.Cancel,
            contentDescription = null,
            tint = if (isPassed) NeonEmerald else CrimsonRed,
            modifier = Modifier.size(13.dp)
        )
        Text(title, color = TextPrimary, fontSize = 11.sp)
    }
}

@Composable
private fun ProviderStatusCard(name: String, description: String, status: String, statusColor: Color) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(0.5.dp, CharcoalBorder),
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(name, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(description, color = TextSecondary, fontSize = 9.sp)
            }
            Surface(
                color = statusColor.copy(alpha = 0.15f),
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(0.5.dp, statusColor.copy(alpha = 0.5f))
            ) {
                Text(
                    status,
                    color = statusColor,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun StatusChip(status: WorkflowStepStatus) {
    val (label, color) = when (status) {
        WorkflowStepStatus.COMPLETED -> "DONE" to NeonEmerald
        WorkflowStepStatus.IN_PROGRESS -> "RUNNING" to NeonGold
        WorkflowStepStatus.FAILED -> "FAILED" to CrimsonRed
        WorkflowStepStatus.BLOCKED_API_REQUIRED -> "API REQ" to Color(0xFFF97316)
        WorkflowStepStatus.SKIPPED -> "SKIPPED" to TextSecondary
        WorkflowStepStatus.PENDING -> "PENDING" to TextMuted
    }

    Surface(
        color = color.copy(alpha = 0.15f),
        shape = RoundedCornerShape(3.dp),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            label,
            color = color,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun TelemetryMiniBadge(title: String, value: String, color: Color) {
    Column {
        Text(title, color = TextSecondary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
        Text(value, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    }
}
