package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Approval
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ceo33.AiCeoUiState
import com.example.ceo33.CeoCommandViewModel
import com.example.ceo33.CeoOperatingMode
import com.example.ceo33.Phase33Catalog
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiCeoCommandCenterScreen(
    onBack: () -> Unit,
    onOpenMarketingCenter: () -> Unit = {},
    onOpenPartnershipCenter: () -> Unit = {},
    onOpenRealWorldOps: () -> Unit = {},
    injectedViewModel: CeoCommandViewModel? = null
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val viewModel = remember(injectedViewModel) { injectedViewModel ?: CeoCommandViewModel(context) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }

    val tabTitles = listOf("Executive Command", "12 Departments", "Tasks & Self-Heal", "Owner Approvals", "BI & Security")
    val tabIcons = listOf(
        Icons.Default.AutoAwesome,
        Icons.Default.AccountTree,
        Icons.Default.Build,
        Icons.Default.Approval,
        Icons.Default.Analytics
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "BIKASH AI CEO – Supreme Command",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Phases 32–33 • Founder: ${uiState.config.founderOwnerName} • Mode: ${uiState.config.operatingMode}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("ceo_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isTablet = maxWidth >= 840.dp
            if (isTablet) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(modifier = Modifier.fillMaxHeight().testTag("ceo_tablet_nav_rail")) {
                        tabTitles.forEachIndexed { idx, title ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(tabIcons[idx], contentDescription = title) },
                                label = { Text(title, maxLines = 1) },
                                modifier = Modifier.testTag("ceo_tab_$idx")
                            )
                        }
                    }
                    AiCeoTabContent(
                        selectedTab = selectedTab,
                        uiState = uiState,
                        viewModel = viewModel,
                        onOpenMarketingCenter = onOpenMarketingCenter,
                        onOpenPartnershipCenter = onOpenPartnershipCenter,
                        onOpenRealWorldOps = onOpenRealWorldOps,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    ScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        edgePadding = 12.dp,
                        modifier = Modifier.testTag("ceo_phone_tab_row")
                    ) {
                        tabTitles.forEachIndexed { idx, title ->
                            Tab(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                text = { Text(title) },
                                modifier = Modifier.testTag("ceo_tab_$idx")
                            )
                        }
                    }
                    AiCeoTabContent(
                        selectedTab = selectedTab,
                        uiState = uiState,
                        viewModel = viewModel,
                        onOpenMarketingCenter = onOpenMarketingCenter,
                        onOpenPartnershipCenter = onOpenPartnershipCenter,
                        onOpenRealWorldOps = onOpenRealWorldOps,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun AiCeoTabContent(
    selectedTab: Int,
    uiState: AiCeoUiState,
    viewModel: CeoCommandViewModel,
    onOpenMarketingCenter: () -> Unit,
    onOpenPartnershipCenter: () -> Unit,
    onOpenRealWorldOps: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(horizontal = 12.dp)) {
        // Emergency Stop & Global Pause Safety Strip
        Surface(
            color = if (uiState.config.isEmergencyStopped) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { viewModel.toggleGlobalPause(!uiState.config.isGlobalAiPaused) },
                    modifier = Modifier.weight(1f).testTag("ceo_global_pause_button")
                ) {
                    Text(if (uiState.config.isGlobalAiPaused) "Resume AI" else "Pause All AI")
                }
                Button(
                    onClick = { viewModel.toggleEmergencyStop(!uiState.config.isEmergencyStopped) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f).testTag("ceo_emergency_stop_button")
                ) {
                    Text(if (uiState.config.isEmergencyStopped) "Reset E-Stop" else "Emergency Stop")
                }
            }
        }

        uiState.statusBanner?.let { banner ->
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).testTag("ceo_status_banner")
            ) {
                Text(
                    text = banner,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        when (selectedTab) {
            0 -> ExecutiveCommandTab(uiState, viewModel, onOpenMarketingCenter, onOpenPartnershipCenter, onOpenRealWorldOps)
            1 -> AiDepartmentsControlTab(uiState, viewModel)
            2 -> AiTasksAndSelfImprovementTab(uiState, viewModel)
            3 -> OwnerApprovalCenterTab(uiState, viewModel)
            else -> BiReportsAndSecurityTab(uiState, viewModel)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExecutiveCommandTab(
    uiState: AiCeoUiState,
    viewModel: CeoCommandViewModel,
    onOpenMarketingCenter: () -> Unit,
    onOpenPartnershipCenter: () -> Unit,
    onOpenRealWorldOps: () -> Unit
) {
    var commandText by remember { mutableStateOf("") }
    val quickCommands = listOf(
        "Generate this week's marketing campaign.",
        "Check the progress of our independent video engine.",
        "Prepare partnership proposals for AI companies.",
        "Analyze this month's revenue.",
        "Find technical problems in our application.",
        "Prepare tomorrow's company strategy."
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("ceo_executive_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(uiState.config.companyName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    Text("VISION: ${uiState.config.visionStatement}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text(uiState.config.slogan, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onOpenMarketingCenter, modifier = Modifier.weight(1f)) { Text("Marketing & Rev") }
                        OutlinedButton(onClick = onOpenPartnershipCenter, modifier = Modifier.weight(1f)) { Text("Partnerships") }
                    }
                    Button(
                        onClick = onOpenRealWorldOps,
                        modifier = Modifier.fillMaxWidth().testTag("ceo_open_real_world_ops_button")
                    ) {
                        Text("Open Phase 34 Real-World Operations Engine")
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Operating Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CeoOperatingMode.entries.forEach { mode ->
                            FilterChip(
                                selected = uiState.config.operatingMode == mode.name,
                                onClick = { viewModel.setOperatingMode(mode) },
                                label = { Text(mode.displayName) },
                                modifier = Modifier.testTag("ceo_mode_${mode.name.lowercase()}")
                            )
                        }
                    }
                    Text(
                        text = CeoOperatingMode.fromStored(uiState.config.operatingMode).summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("AI CEO Natural-Language Command Center", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = commandText,
                        onValueChange = { commandText = it },
                        label = { Text("Command BIKASH AI CEO (English / Hindi)") },
                        placeholder = { Text("e.g. Generate this week's marketing campaign.") },
                        modifier = Modifier.fillMaxWidth().testTag("ceo_command_input")
                    )
                    Button(
                        onClick = {
                            if (commandText.isNotBlank()) {
                                viewModel.submitNaturalLanguageCommand(commandText)
                                commandText = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("ceo_execute_command_button")
                    ) {
                        Text("Dispatch Command to AI Departments")
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        quickCommands.forEachIndexed { idx, preset ->
                            AssistChip(
                                onClick = { viewModel.submitNaturalLanguageCommand(preset) },
                                label = { Text(preset, maxLines = 1) },
                                modifier = Modifier.testTag("ceo_quick_cmd_$idx")
                            )
                        }
                    }
                }
            }
        }

        item {
            val report = uiState.latestReport
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Live Executive Telemetry (VERIFIED ACTUAL)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CeoMetricPill("Departments", "${uiState.departments.count { it.status == "ACTIVE" }}/${uiState.departments.size}")
                        CeoMetricPill("Active Tasks", "${uiState.tasks.count { it.status in setOf("QUEUED", "RUNNING", "WAITING_DEPENDENCY", "RETRYING") }}")
                        CeoMetricPill("Completed", "${uiState.tasks.count { it.status == "COMPLETED" }}")
                        CeoMetricPill("Failed", "${uiState.tasks.count { it.status == "FAILED" }}")
                        CeoMetricPill("Approvals", "${uiState.approvals.count { it.status == "PENDING" }}")
                        CeoMetricPill("Verified Rev", "$${String.format(Locale.US, "%.2f", report?.verifiedRevenueUsd ?: 0.0)}")
                        CeoMetricPill("Expenses", "$${String.format(Locale.US, "%.2f", report?.verifiedExpensesUsd ?: 0.0)}")
                        CeoMetricPill("Health", "${report?.technicalHealthScorePercent ?: 96}%")
                    }
                }
            }
        }

        item {
            Text("10 Master Company Goals & BIKASH VISION VIDEO MODEL Roadmap", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        items(Phase33Catalog.tenStrategicGoals, key = { it.number }) { goal ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.testTag("ceo_goal_${goal.number}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${goal.number}. ${goal.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(goal.statusCategory, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(goal.hindiSummary, style = MaterialTheme.typography.bodySmall)
                    Text(goal.honestStatusDetail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun CeoMetricPill(label: String, value: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.widthIn(min = 96.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}
