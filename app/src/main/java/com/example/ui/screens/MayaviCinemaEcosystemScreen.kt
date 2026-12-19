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
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ceo33.CeoOperatingMode
import com.example.mayavi35.Mayavi35UiState
import com.example.mayavi35.Mayavi35ViewModel
import com.example.mayavi35.MayaviAgentDivision
import com.example.mayavi35.MayaviLanguageOption
import com.example.mayavi35.MayaviProductionType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MayaviCinemaEcosystemScreen(
    onBack: () -> Unit,
    onOpenSelfEvolving: () -> Unit = {},
    onOpenStudioRoute: (String) -> Unit = {},
    injectedViewModel: Mayavi35ViewModel? = null
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val viewModel = remember(injectedViewModel) { injectedViewModel ?: Mayavi35ViewModel(context) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }

    val tabTitles = listOf("1-Click Studio", "46 AI Agents", "18-Stage Pipeline", "Video SW & BVM")
    val tabIcons = listOf(
        Icons.Default.MovieCreation,
        Icons.Default.AutoAwesome,
        Icons.Default.AccountTree,
        Icons.Default.Science
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.phase35_mayavi_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Phase 35 • 46 Cinema Agents • 18-Stage Movie Ecosystem • Owner: ${uiState.config.founderOwnerName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("mayavi35_back_button")) {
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
                    NavigationRail(modifier = Modifier.fillMaxHeight().testTag("mayavi35_tablet_nav_rail")) {
                        tabTitles.forEachIndexed { idx, title ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(tabIcons[idx], contentDescription = title) },
                                label = { Text(title, maxLines = 1) },
                                modifier = Modifier.testTag("mayavi35_tab_$idx")
                            )
                        }
                    }
                    Mayavi35Body(
                        selectedTab = selectedTab,
                        uiState = uiState,
                        viewModel = viewModel,
                        onOpenSelfEvolving = onOpenSelfEvolving,
                        onOpenStudioRoute = onOpenStudioRoute,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    ScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        edgePadding = 12.dp,
                        modifier = Modifier.testTag("mayavi35_phone_tab_row")
                    ) {
                        tabTitles.forEachIndexed { idx, title ->
                            Tab(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                text = { Text(title) },
                                modifier = Modifier.testTag("mayavi35_tab_$idx")
                            )
                        }
                    }
                    Mayavi35Body(
                        selectedTab = selectedTab,
                        uiState = uiState,
                        viewModel = viewModel,
                        onOpenSelfEvolving = onOpenSelfEvolving,
                        onOpenStudioRoute = onOpenStudioRoute,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun Mayavi35Body(
    selectedTab: Int,
    uiState: Mayavi35UiState,
    viewModel: Mayavi35ViewModel,
    onOpenSelfEvolving: () -> Unit,
    onOpenStudioRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(horizontal = 12.dp)) {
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
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("mayavi35_pause_button")
                ) {
                    Text(if (uiState.config.isGlobalAiPaused) "Resume AI" else "Pause AI", maxLines = 1)
                }
                Button(
                    onClick = { viewModel.toggleEmergencyStop(!uiState.config.isEmergencyStopped) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("mayavi35_estop_button")
                ) {
                    Text(if (uiState.config.isEmergencyStopped) "Reset E-Stop" else "E-Stop", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenSelfEvolving,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("mayavi35_open_evolve36_button")
                ) {
                    Text("Self-Evolve", maxLines = 1)
                }
            }
        }

        if (uiState.isBusy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp))
        }

        uiState.statusBanner?.let { banner ->
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).testTag("mayavi35_status_banner")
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
            0 -> MayaviOneClickStudioTab(uiState, viewModel)
            1 -> Mayavi46AgentsDirectoryTab(uiState)
            2 -> MayaviPipelineCollaborationTab(uiState, viewModel)
            else -> MayaviVideoSoftwareAndBvmTab(uiState, viewModel, onOpenStudioRoute)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MayaviOneClickStudioTab(
    uiState: Mayavi35UiState,
    viewModel: Mayavi35ViewModel
) {
    var movieTitle by remember { mutableStateOf("MAYAAVI: ECHOES OF KONARK") }
    var storyIdea by remember { mutableStateOf("A young architect in Odisha uncovers an ancient celestial time-lens and protects it across Mumbai and Puri.") }
    var selectedType by remember { mutableStateOf(MayaviProductionType.BOLLYWOOD_FILM) }
    var selectedLanguage by remember { mutableStateOf(MayaviLanguageOption.HINDI) }
    var selectedMode by remember { mutableStateOf(CeoOperatingMode.SUPERVISED) }
    var heroName by remember { mutableStateOf("Aarav Sen") }
    var costumeTheme by remember { mutableStateOf("Handloom Heritage Jacket + Modern Cinematics") }
    var requestPaidGpu by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("mayavi35_one_click_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("SUPREME MAYAVI CINEMA INTELLIGENCE", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    Text(
                        text = "BUILD OUR OWN SOFTWARE. BUILD OUR OWN AI. CREATE OUR OWN CINEMA TECHNOLOGY.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "18-stage One-Click workflow coordinated by BIKASH AI CEO & 46 specialized agents. Local creative/planning/QC stages run in real time; GPU media stages pause honestly without inventing fake video/audio.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Create Unified 18-Stage Production", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = movieTitle,
                        onValueChange = { movieTitle = it },
                        label = { Text("Production Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("mayavi35_title_input")
                    )
                    OutlinedTextField(
                        value = storyIdea,
                        onValueChange = { storyIdea = it },
                        label = { Text("Creative Idea / Story Concept") },
                        modifier = Modifier.fillMaxWidth().testTag("mayavi35_idea_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = heroName,
                            onValueChange = { heroName = it },
                            label = { Text("Lead Character DNA") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("mayavi35_hero_input")
                        )
                        OutlinedTextField(
                            value = costumeTheme,
                            onValueChange = { costumeTheme = it },
                            label = { Text("Costume Identity") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("mayavi35_costume_input")
                        )
                    }

                    Text("Production Format (10 Supported Types)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MayaviProductionType.entries.forEach { type ->
                            FilterChip(
                                selected = selectedType == type,
                                onClick = { selectedType = type },
                                label = { Text(type.displayName) },
                                modifier = Modifier.testTag("mayavi35_type_${type.name.lowercase()}")
                            )
                        }
                    }

                    Text("Language (Hindi, English, Odia + Extensible)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MayaviLanguageOption.entries.forEach { lang ->
                            FilterChip(
                                selected = selectedLanguage == lang,
                                onClick = { selectedLanguage = lang },
                                label = { Text(lang.displayName) },
                                modifier = Modifier.testTag("mayavi35_lang_${lang.code}")
                            )
                        }
                    }

                    Text("Autonomous Production Mode", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CeoOperatingMode.entries.forEach { mode ->
                            FilterChip(
                                selected = selectedMode == mode,
                                onClick = { selectedMode = mode },
                                label = { Text(mode.displayName) },
                                modifier = Modifier.testTag("mayavi35_mode_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = requestPaidGpu,
                            onCheckedChange = { requestPaidGpu = it },
                            modifier = Modifier.testTag("mayavi35_paid_gpu_checkbox")
                        )
                        Text(
                            text = "Request Paid Cloud GPU Render (Mandatory Owner Approval)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.launchOneClickMovie(
                                title = movieTitle,
                                ideaPrompt = storyIdea,
                                productionType = selectedType,
                                language = selectedLanguage,
                                mode = selectedMode,
                                leadCharacterName = heroName,
                                costumeTheme = costumeTheme,
                                requestPaidGpu = requestPaidGpu
                            )
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("mayavi35_launch_movie_button")
                    ) {
                        Text("Launch 18-Stage One-Click Movie Production")
                    }
                }
            }
        }

        item {
            Text("Active Mayavi Productions (${uiState.sessions.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }

        items(uiState.sessions, key = { it.sessionId }) { session ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.testTag("mayavi35_session_${session.sessionId}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(session.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(session.exportStatus, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "${session.productionType} • ${session.languageDisplayName} • Mode: ${session.operatingMode} • Stages: ${session.completedStagesCount}/${session.totalStagesCount} • QC: ${session.qcScorePercent}%",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(session.characterConsistencyHonestyNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.advanceSession(session.sessionId, allowSimulatedMediaPlaceholders = false) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("mayavi35_advance_real_${session.sessionId}")
                        ) {
                            Text("Run Local Stages", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { viewModel.advanceSession(session.sessionId, allowSimulatedMediaPlaceholders = true) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("mayavi35_advance_dry_${session.sessionId}")
                        ) {
                            Text("Dry-Run Full 18", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Mayavi46AgentsDirectoryTab(uiState: Mayavi35UiState) {
    var selectedDiv by remember { mutableStateOf<String?>(null) }
    val filtered = if (selectedDiv == null) uiState.agents else uiState.agents.filter { it.divisionCode == selectedDiv }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("mayavi35_agents_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                text = "Supreme Cinema Agent Ecosystem (${uiState.agents.size} Specialized Agents • 6 Divisions)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FilterChip(
                    selected = selectedDiv == null,
                    onClick = { selectedDiv = null },
                    label = { Text("All (${uiState.agents.size})") },
                    modifier = Modifier.testTag("mayavi35_div_all")
                )
                MayaviAgentDivision.entries.forEach { div ->
                    FilterChip(
                        selected = selectedDiv == div.code,
                        onClick = { selectedDiv = div.code },
                        label = { Text("${div.code}. ${div.displayName}") },
                        modifier = Modifier.testTag("mayavi35_div_${div.code}")
                    )
                }
            }
        }

        items(filtered, key = { it.agentId }) { agent ->
            Card(modifier = Modifier.testTag("mayavi35_agent_${agent.agentId}")) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${agent.divisionCode} • ${agent.agentName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(agent.readinessTier, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(agent.responsibilitySummary, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "Engine: ${agent.linkedEngineNumber?.let { "#$it" } ?: "Core"} • Done: ${agent.tasksCompletedCount} • Revisions: ${agent.revisionsRequestedCount} • Conflicts: ${agent.conflictsDetectedCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
