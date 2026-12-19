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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.evolve36.Evolve36UiState
import com.example.evolve36.Evolve36ViewModel
import com.example.evolve36.UpgradePipelineStage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelfEvolvingIntelligenceScreen(
    onBack: () -> Unit,
    onOpenMayaviEcosystem: () -> Unit = {},
    injectedViewModel: Evolve36ViewModel? = null
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val viewModel = remember(injectedViewModel) { injectedViewModel ?: Evolve36ViewModel(context) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }

    val tabTitles = listOf("Dev Command", "Upgrades (12)", "Tech Radar", "Repair & Rollback")
    val tabIcons = listOf(
        Icons.Default.AutoAwesome,
        Icons.Default.Build,
        Icons.Default.Radar,
        Icons.Default.Tune
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.phase36_evolve_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Phase 36 • Self-Audit, Tech Radar & Controlled Upgrades • Owner: ${uiState.config.founderOwnerName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("evolve36_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.phase34_cd_back))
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
                    NavigationRail(modifier = Modifier.fillMaxHeight().testTag("evolve36_tablet_nav_rail")) {
                        tabTitles.forEachIndexed { idx, title ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(tabIcons[idx], contentDescription = title) },
                                label = { Text(title, maxLines = 1) },
                                modifier = Modifier.testTag("evolve36_tab_$idx")
                            )
                        }
                    }
                    Evolve36Body(
                        selectedTab = selectedTab,
                        uiState = uiState,
                        viewModel = viewModel,
                        onOpenMayaviEcosystem = onOpenMayaviEcosystem,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    ScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        edgePadding = 12.dp,
                        modifier = Modifier.testTag("evolve36_phone_tab_row")
                    ) {
                        tabTitles.forEachIndexed { idx, title ->
                            Tab(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                text = { Text(title) },
                                modifier = Modifier.testTag("evolve36_tab_$idx")
                            )
                        }
                    }
                    Evolve36Body(
                        selectedTab = selectedTab,
                        uiState = uiState,
                        viewModel = viewModel,
                        onOpenMayaviEcosystem = onOpenMayaviEcosystem,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun Evolve36Body(
    selectedTab: Int,
    uiState: Evolve36UiState,
    viewModel: Evolve36ViewModel,
    onOpenMayaviEcosystem: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(horizontal = 12.dp)) {
        if (uiState.isBusy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
        }

        uiState.statusBanner?.let { banner ->
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).testTag("evolve36_status_banner")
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
            0 -> EvolveDevCommandTab(uiState, viewModel, onOpenMayaviEcosystem)
            1 -> EvolveFeatureUpgradeTab(uiState, viewModel)
            2 -> EvolveTechRadarTab(uiState)
            else -> EvolveRepairAndRollbackTab(uiState, viewModel)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EvolveDevCommandTab(
    uiState: Evolve36UiState,
    viewModel: Evolve36ViewModel,
    onOpenMayaviEcosystem: () -> Unit
) {
    var commandText by remember { mutableStateOf("") }
    val latestAudit = uiState.audits.firstOrNull()
    val presetCommands = listOf(
        "Analyze the entire BIKASH AI STUDIO application.",
        "Find missing cinema production capabilities.",
        "Research the latest video generation technologies.",
        "Develop a new character consistency feature.",
        "Optimize the video rendering engine.",
        "Run a complete software health audit.",
        "Prepare the next software upgrade."
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("evolve36_command_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("BIKASH AI CEO – Self-Evolving Development Center", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    Text("BUILD. LEARN. TEST. IMPROVE. EVOLVE.", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CeoMetricPill("Intelligence", "${latestAudit?.systemIntelligenceScore ?: 84}/100")
                        CeoMetricPill("SW Health", "${latestAudit?.softwareHealthScore ?: 96}/100")
                        CeoMetricPill("Radar Techs", "${uiState.techRadar.size}")
                        CeoMetricPill("Proposals", "${uiState.proposals.size}")
                        CeoMetricPill("Pending Appr", "${uiState.approvals.count { it.status == "PENDING" }}")
                        CeoMetricPill("Tests Pass", "${latestAudit?.testsPassedCount ?: 523}")
                    }
                    Text(
                        text = latestAudit?.honestyBoundaryNote
                            ?: "Bounded Self-Evolving Intelligence: zero silent code replacement, zero Dynamic Code Loading, mandatory Owner approval for production releases.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.runSelfAudit() },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("evolve36_run_audit_button")
                        ) {
                            Text("Run 12-Dim Audit", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenMayaviEcosystem,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("evolve36_open_mayavi_button")
                        ) {
                            Text("Mayavi Studio", maxLines = 1)
                        }
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Natural-Language Software Evolution Commands", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = commandText,
                        onValueChange = { commandText = it },
                        label = { Text("Command AI Software Development Dept") },
                        placeholder = { Text("e.g. Run a complete software health audit.") },
                        modifier = Modifier.fillMaxWidth().testTag("evolve36_cmd_input")
                    )
                    Button(
                        onClick = {
                            if (commandText.isNotBlank()) {
                                viewModel.runCommand(commandText)
                                commandText = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("evolve36_run_cmd_button")
                    ) {
                        Text("Execute Evolution Command")
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        presetCommands.forEachIndexed { idx, cmd ->
                            AssistChip(
                                onClick = { viewModel.runCommand(cmd) },
                                label = { Text(cmd, maxLines = 1) },
                                modifier = Modifier.testTag("evolve36_quick_cmd_$idx")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EvolveFeatureUpgradeTab(
    uiState: Evolve36UiState,
    viewModel: Evolve36ViewModel
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var purpose by remember { mutableStateOf("Improve autonomous cinema workflow speed & reliability.") }
    var rollback by remember { mutableStateOf("Disable feature flag and restore Room backup snapshot.") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("evolve36_upgrades_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Create Autonomous Feature Proposal (12-Stage Pipeline)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Feature Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("evolve36_prop_title_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Technical Description") },
                        modifier = Modifier.fillMaxWidth().testTag("evolve36_prop_desc_input")
                    )
                    OutlinedTextField(
                        value = rollback,
                        onValueChange = { rollback = it },
                        label = { Text("Mandatory Rollback Plan") },
                        modifier = Modifier.fillMaxWidth().testTag("evolve36_prop_rollback_input")
                    )
                    Button(
                        onClick = {
                            viewModel.createProposal(title, description, purpose, rollback)
                            title = ""
                            description = ""
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("evolve36_create_proposal_button")
                    ) {
                        Text("Create Isolated Feature Proposal")
                    }
                }
            }
        }

        items(uiState.proposals, key = { it.featureId }) { prop ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.testTag("evolve36_proposal_${prop.featureId}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(prop.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(prop.pipelineStage, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    Text("ID: ${prop.featureId} • Branch: ${prop.isolatedBranchName} • ${prop.permissionLevel}", style = MaterialTheme.typography.labelSmall)
                    Text(prop.description, style = MaterialTheme.typography.bodySmall)
                    Text("Flag: ${prop.featureFlagKey} (enabled=${prop.featureFlagEnabled}) • Rollback: ${prop.rollbackPlan}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (prop.pipelineStage == UpgradePipelineStage.OWNER_APPROVAL.name) {
                            Button(
                                onClick = { viewModel.decideProposalApproval(prop.featureId, approved = true) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("evolve36_approve_${prop.featureId}")
                            ) {
                                Text("Owner Approve", maxLines = 1)
                            }
                        } else if (prop.pipelineStage != UpgradePipelineStage.ROLLED_BACK.name && prop.pipelineStage != UpgradePipelineStage.HEALTH_MONITORING.name) {
                            Button(
                                onClick = { viewModel.advanceProposal(prop.featureId) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("evolve36_advance_${prop.featureId}")
                            ) {
                                Text("Advance Stage", maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = { viewModel.rollbackProposal(prop.featureId) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("evolve36_rollback_${prop.featureId}")
                        ) {
                            Text("Rollback", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
