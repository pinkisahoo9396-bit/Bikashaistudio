package com.example.ui.screens.samyambrain

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Workspaces
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.samyambrain.ExecutionStage
import com.example.samyambrain.GeniusAgentRegistry
import com.example.samyambrain.GeniusBrainDomain
import com.example.samyambrain.OwnerApprovalCategory
import com.example.samyambrain.SamyamBrainUiState
import com.example.samyambrain.SamyamBrainViewModel
import com.example.samyambrain.SamyamConstants
import com.example.samyambrain.SamyamPrinciple

private data class SamyamNavTab(val label: String, val tag: String, val icon: ImageVector)

private val SAMYAM_TABS = listOf(
    SamyamNavTab("Samyam & CEO", "samyam_tab_overview", Icons.Default.Psychology),
    SamyamNavTab("15 Brains", "samyam_tab_brains", Icons.Default.Hub),
    SamyamNavTab("20 Agents", "samyam_tab_agents", Icons.Default.Groups),
    SamyamNavTab("Projects", "samyam_tab_projects", Icons.Default.Workspaces),
    SamyamNavTab("Research & Audit", "samyam_tab_research", Icons.Default.AccountBalance),
    SamyamNavTab("Global OTT", "samyam_tab_global_ott", Icons.Default.MovieFilter),
    SamyamNavTab("Resources", "samyam_tab_resources", Icons.Default.CloudDone)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupremeSamyamBrainScreen(
    onBack: () -> Unit,
    onOpenStudioRoute: (String) -> Unit,
    injectedViewModel: SamyamBrainViewModel? = null
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val viewModel: SamyamBrainViewModel = injectedViewModel ?: viewModel(
        factory = SamyamBrainViewModel.Factory(context)
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showTaskDialog by remember { mutableStateOf(false) }
    var showResearchDialog by remember { mutableStateOf(false) }
    var showFutureTechDialog by remember { mutableStateOf(false) }
    var showKnowledgeDialog by remember { mutableStateOf(false) }
    var showRevenueDialog by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Supreme Samyam Brain",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "15 Brains • 20 Agents • ₹0.00 Cap • Owner Authority",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("samyam_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Studio")
                    }
                },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Security, contentDescription = "Samyam Guard", tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(16.dp))
                            Text("₹0.00 CAP", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .testTag("samyam_brain_root")
        ) {
            val isExpanded = maxWidth >= 840.dp
            val bodySlot: @Composable (Modifier) -> Unit = { mod ->
                Column(modifier = mod) {
                    state.statusBanner?.let { msg ->
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).testTag("samyam_status_banner")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 10.dp)) {
                                Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
                                IconButton(onClick = { viewModel.clearBanners() }) {
                                    Icon(Icons.Default.Close, contentDescription = "Dismiss status", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    state.errorBanner?.let { err ->
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).testTag("samyam_error_banner")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 10.dp)) {
                                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
                                IconButton(onClick = { viewModel.clearBanners() }) {
                                    Icon(Icons.Default.Close, contentDescription = "Dismiss error", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    when (state.selectedTabIndex) {
                        0 -> SamyamOverviewTab(state, viewModel)
                        1 -> SamyamBrainsTab(onOpenStudioRoute)
                        2 -> SamyamAgentsTab()
                        3 -> SamyamProjectsAndQueueTab(
                            state = state,
                            onAddTask = { showTaskDialog = true },
                            onRetryTask = { viewModel.retryTask(it) },
                            onAutoRecover = { viewModel.autoRecoverStalledWork() }
                        )
                        4 -> SamyamResearchAndAuditTab(
                            state = state,
                            onAddResearch = { showResearchDialog = true },
                            onAddFutureTech = { showFutureTechDialog = true },
                            onAddKnowledge = { showKnowledgeDialog = true },
                            onRecordRevenue = { showRevenueDialog = true },
                            onExportReports = { viewModel.exportStatusReports() }
                        )
                        5 -> GlobalEntertainmentHubTab(
                            verifiedRevenueInr = state.verifiedRevenueInr,
                            onOpenStudioRoute = onOpenStudioRoute,
                            onNotify = { msg, isErr -> viewModel.notifyBanner(msg, isErr) }
                        )
                        else -> SelfResourcefulAiTab(
                            verifiedRevenueInr = state.verifiedRevenueInr,
                            onOpenStudioRoute = onOpenStudioRoute,
                            onNotify = { msg, isErr -> viewModel.notifyBanner(msg, isErr) }
                        )
                    }
                }
            }

            if (isExpanded) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(modifier = Modifier.fillMaxHeight().testTag("samyam_nav_rail")) {
                        Spacer(Modifier.height(8.dp))
                        SAMYAM_TABS.forEachIndexed { idx, tab ->
                            NavigationRailItem(
                                selected = state.selectedTabIndex == idx,
                                onClick = { viewModel.selectTab(idx) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    bodySlot(Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    ScrollableTabRow(selectedTabIndex = state.selectedTabIndex, edgePadding = 8.dp) {
                        SAMYAM_TABS.forEachIndexed { idx, tab ->
                            Tab(
                                selected = state.selectedTabIndex == idx,
                                onClick = { viewModel.selectTab(idx) },
                                text = { Text(tab.label) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                    bodySlot(Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
    }

    if (showTaskDialog) {
        EnqueueTaskDialog(
            projects = state.projects,
            onDismiss = { showTaskDialog = false },
            onSubmit = { projectId, title, agentCode -> viewModel.enqueueTask(projectId, title, agentCode) }
        )
    }

    if (showResearchDialog) {
        LogResearchDialog(
            onDismiss = { showResearchDialog = false },
            onSubmit = { d, t, s, c, dt, note -> viewModel.addResearchBrief(d, t, s, c, dt, note) }
        )
    }
    if (showFutureTechDialog) {
        FutureTechDialog(
            onDismiss = { showFutureTechDialog = false },
            onSubmit = { f, t, fe, c, r, lvl -> viewModel.addFutureTech(f, t, fe, c, r, lvl) }
        )
    }
    if (showKnowledgeDialog) {
        KnowledgeEntryDialog(
            onDismiss = { showKnowledgeDialog = false },
            onSubmit = { t, tk, d, c, o -> viewModel.addKnowledge(t, tk, d, c, o) }
        )
    }
    if (showRevenueDialog) {
        RecordRevenueDialog(
            onDismiss = { showRevenueDialog = false },
            onSubmit = { p, d, a, v, ref -> viewModel.recordRevenue(p, d, a, v, ref) }
        )
    }
}

@Composable
private fun SamyamOverviewTab(state: SamyamBrainUiState, viewModel: SamyamBrainViewModel) {
    var actionProbe by remember { mutableStateOf("") }
    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("samyam_overview_list")
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(SamyamConstants.MOTTO_HI, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(SamyamConstants.CORE_PRINCIPLE_HI, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "Stage: ${state.control.lastStageCompleted.name} (${state.control.lastStageCompleted.order}/${ExecutionStage.entries.size}) • Cycles: ${state.control.totalCyclesRun} • Cost: ₹${state.control.actualCostInr}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "Note: 'World's first' is an aspirational vision only; independent market research is required before any public claim.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.advanceCycle() }, modifier = Modifier.testTag("samyam_run_stage_button")) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "Run next stage", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Next Stage")
                        }
                        OutlinedButton(onClick = { viewModel.togglePause() }, modifier = Modifier.testTag("samyam_pause_button")) {
                            Icon(if (state.control.paused) Icons.Default.PlayArrow else Icons.Default.Pause, contentDescription = "Pause or resume", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(if (state.control.paused) "Resume" else "Pause")
                        }
                        OutlinedButton(
                            onClick = { viewModel.toggleEmergencyStop() },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.testTag("samyam_emergency_stop_button")
                        ) {
                            Icon(Icons.Default.StopCircle, contentDescription = "Emergency Stop", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(if (state.control.emergencyStopActive) "Reset" else "Stop")
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("9-Point Samyam Decision Check", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = actionProbe,
                        onValueChange = { actionProbe = it },
                        label = { Text("Action to evaluate (e.g. Deploy update / Paid GPU)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("samyam_decision_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.evaluateAction(actionProbe.ifBlank { "Run automated unit tests" }, 0.0, OwnerApprovalCategory.NONE) },
                            modifier = Modifier.testTag("samyam_eval_zero_cost_button")
                        ) { Text("Check (₹0)") }
                        OutlinedButton(
                            onClick = { viewModel.evaluateAction(actionProbe.ifBlank { "Launch paid cloud GPU" }, 500.0, OwnerApprovalCategory.CLOUD_BILLING) },
                            modifier = Modifier.testTag("samyam_eval_paid_button")
                        ) { Text("Test Paid Gate") }
                        OutlinedButton(
                            onClick = { viewModel.askSamyamAi(actionProbe.ifBlank { "Suggest a zero-cost roadmap for BIKASH AI STUDIO QA." }) },
                            enabled = !state.isAiBusy,
                            modifier = Modifier.testTag("samyam_ask_ai_button")
                        ) { Text(if (state.isAiBusy) "..." else "Ask AI") }
                    }
                    state.lastAiResponse?.let { ans ->
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().testTag("samyam_ai_response")
                        ) {
                            Text(ans, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(8.dp))
                        }
                    }
                }
            }
        }

        item { Text("7 Fundamental Samyam Principles", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
        items(SamyamPrinciple.entries) { p ->
            Card(
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("${p.name} (${p.titleHi})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(p.meaning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun SamyamBrainsTab(onOpenStudioRoute: (String) -> Unit) {
    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize().testTag("samyam_brains_list")
    ) {
        items(GeniusBrainDomain.entries) { brain ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(brain.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text(brain.focus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { onOpenStudioRoute(brain.linkedRoute) }) { Text("Open") }
                }
            }
        }
    }
}

@Composable
private fun SamyamAgentsTab() {
    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize().testTag("samyam_agents_list")
    ) {
        items(GeniusAgentRegistry.ALL_20_AGENTS, key = { it.code }) { agent ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("#${agent.number} ${agent.name} (${agent.status.name})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(agent.responsibility, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Perms: ${agent.permissions.joinToString(", ")} • Budget: ₹${agent.resourceBudgetInr}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun SamyamProjectsAndQueueTab(
    state: SamyamBrainUiState,
    onAddTask: () -> Unit,
    onRetryTask: (String) -> Unit,
    onAutoRecover: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize().testTag("samyam_projects_list")
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Isolated Projects (${state.projects.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onAutoRecover, modifier = Modifier.testTag("samyam_auto_recover_button")) {
                        Text("Auto-Recover")
                    }
                    Button(onClick = onAddTask, modifier = Modifier.testTag("samyam_add_task_button")) { Text("Add Task") }
                }
            }
        }
        state.lastRecoveryReport?.let { rec ->
            item {
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth().testTag("samyam_recovery_report_card")
                ) {
                    Text(
                        text = rec.summaryHindi,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
        items(state.projects, key = { it.projectId }) { p ->
            Card(shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(10.dp).fillMaxWidth()) {
                    Text(p.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("ID: ${p.projectId} • Limit: ₹${p.costLimitInr} • Perms: ${p.allowedPermissions.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { Text("Deduplicated Task Queue (${state.tasks.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
        items(state.tasks, key = { it.taskId }) { t ->
            Card(shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Row(
                    modifier = Modifier.padding(10.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${t.title} (${t.status.name})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("${t.projectId} • ${t.assignedAgentCode} • Retry ${t.retryCount}/${t.maxRetries}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (t.retryCount < t.maxRetries) {
                        TextButton(onClick = { onRetryTask(t.taskId) }) { Text("Retry") }
                    }
                }
            }
        }
    }
}

@Composable
private fun SamyamResearchAndAuditTab(
    state: SamyamBrainUiState,
    onAddResearch: () -> Unit,
    onAddFutureTech: () -> Unit,
    onAddKnowledge: () -> Unit,
    onRecordRevenue: () -> Unit,
    onExportReports: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize().testTag("samyam_research_list")
    ) {
        item {
            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Business & Knowledge Truth Board", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Monthly Goal: ₹10,00,000+ • Verified Revenue: ₹${state.verifiedRevenueInr} (Zero fake orders/customers)", style = MaterialTheme.typography.bodySmall)
                    Text("Model Weights Retrained: false • Knowledge Logs: ${state.knowledgeEntries.size} • Future Tech: ${state.futureTechItems.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = onAddResearch, modifier = Modifier.testTag("samyam_add_research_button")) { Text("Nat Dev") }
                        OutlinedButton(onClick = onAddFutureTech, modifier = Modifier.testTag("samyam_add_future_tech_button")) { Text("Future Tech") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = onAddKnowledge, modifier = Modifier.testTag("samyam_add_knowledge_button")) { Text("Knowledge") }
                        OutlinedButton(onClick = onRecordRevenue, modifier = Modifier.testTag("samyam_record_revenue_button")) { Text("Revenue") }
                        OutlinedButton(onClick = onExportReports, modifier = Modifier.testTag("samyam_export_status_button")) { Text("Export JSON") }
                    }
                }
            }
        }
        items(state.nationalResearch, key = { it.id }) { r ->
            Card(shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(modifier = Modifier.padding(10.dp).fillMaxWidth()) {
                    Text("[${r.classification.name}] ${r.domain}: ${r.title}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text(r.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        items(state.futureTechItems, key = { it.id }) { f ->
            Card(shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(modifier = Modifier.padding(10.dp).fillMaxWidth()) {
                    Text("[${f.evidenceLevel.name}] ${f.field}: ${f.topic}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text("${f.feasibility} • ${f.estimatedCostNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        items(state.knowledgeEntries, key = { it.entryId }) { k ->
            Card(shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(10.dp).fillMaxWidth()) {
                    Text("${k.outcome} • ${k.topic} (${k.sourceDate})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text(k.takeaway, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { Text("Samyam Audit Trail (${state.auditLogs.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
        items(state.auditLogs.take(20), key = { it.logId }) { log ->
            Card(shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(8.dp).fillMaxWidth()) {
                    Text("${log.verdict} • ${log.action} (${log.actor})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text(log.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
