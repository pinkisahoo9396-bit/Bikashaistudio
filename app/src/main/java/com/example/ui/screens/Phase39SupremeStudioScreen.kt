package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.local.Phase39MovieProductionEntity
import com.example.studio39.Phase39MovieRequest
import com.example.studio39.Phase39UiState
import com.example.studio39.Phase39ViewModel
import com.example.studio39.StudioOperatingMode
import com.example.studio39.UnifiedStudioModuleCard
import androidx.compose.material.icons.automirrored.filled.FactCheck

private data class Phase39TabSpec(val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Phase39SupremeStudioScreen(
    onBack: () -> Unit,
    onOpenStudioRoute: (String) -> Unit = {},
    injectedViewModel: Phase39ViewModel? = null
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val vm: Phase39ViewModel = injectedViewModel ?: viewModel(factory = Phase39ViewModel.Factory(context))
    val state by vm.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val tabs = listOf(
        Phase39TabSpec("15 Studios", Icons.Default.Dashboard),
        Phase39TabSpec("1-Click Film", Icons.Default.MovieCreation),
        Phase39TabSpec("8 Divisions", Icons.Default.Groups),
        Phase39TabSpec("DNA & QC", Icons.AutoMirrored.Filled.FactCheck),
        Phase39TabSpec("Pipeline & Lab", Icons.Default.AutoAwesome),
        Phase39TabSpec("Owner Gates", Icons.Default.VerifiedUser)
    )

    val handleModuleNavigation: (String) -> Unit = { key ->
        when (key) {
            "ONE_CLICK_39" -> selectedTab = 1
            "QC_39" -> selectedTab = 3
            "APPROVALS_39" -> selectedTab = 5
            else -> onOpenStudioRoute(key)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.phase39_supreme_studio_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Digital Hollywood + Bollywood • Powered by BIKASH AI CEO",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("studio39_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isExpanded = maxWidth >= 840.dp
            if (isExpanded) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .testTag("studio39_tablet_nav_rail"),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ) {
                        tabs.forEachIndexed { index, spec ->
                            NavigationRailItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = { Icon(spec.icon, contentDescription = spec.label) },
                                label = { Text(spec.label, maxLines = 1) },
                                modifier = Modifier.testTag("studio39_rail_tab_$index")
                            )
                        }
                    }
                    Phase39ContentPane(
                        selectedTab = selectedTab,
                        state = state,
                        vm = vm,
                        onOpenModule = handleModuleNavigation,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    ScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        edgePadding = 12.dp,
                        modifier = Modifier.testTag("studio39_phone_tab_row")
                    ) {
                        tabs.forEachIndexed { index, spec ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                text = { Text(spec.label, maxLines = 1) },
                                icon = { Icon(spec.icon, contentDescription = spec.label) },
                                modifier = Modifier.testTag("studio39_tab_$index")
                            )
                        }
                    }
                    Phase39ContentPane(
                        selectedTab = selectedTab,
                        state = state,
                        vm = vm,
                        onOpenModule = handleModuleNavigation,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun Phase39ContentPane(
    selectedTab: Int,
    state: Phase39UiState,
    vm: Phase39ViewModel,
    onOpenModule: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 980.dp)
                .testTag("studio39_status_banner")
        ) {
            Text(
                text = state.statusBanner,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(10.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

        when (selectedTab) {
            0 -> Phase39UnifiedStudioHubTab(
                modules = state.studioModules,
                departmentsCount = state.departments.size,
                productionsCount = state.productions.size,
                pendingOwnerGatesCount = state.authorityActions.count { it.status == "PENDING_OWNER_APPROVAL" },
                onOpenModule = onOpenModule
            )
            1 -> Phase39OneClickMovieTab(
                productions = state.productions,
                onLaunchMovie = { vm.launchOneClickMovie(it) },
                onSetMode = { id, mode -> vm.setOperatingMode(id, mode) },
                onAdvanceStage = { vm.advanceProductionStage(it) }
            )
            2 -> Phase39DepartmentsTab(
                departments = state.departments,
                selectedDivision = state.selectedDivisionFilter,
                onSelectDivision = { vm.selectDivisionFilter(it) },
                onOpenRoute = onOpenModule
            )
            3 -> Phase39CharacterAndQcTab(
                characters = state.characters,
                sceneQcs = state.sceneQcReviews,
                onAuditCharacter = { id, faceRef -> vm.auditCharacter(id, faceRef) },
                onRunQcPass = { id -> vm.runSceneQc(id) },
                onApproveScene = { id -> vm.approveScene(id) }
            )
            4 -> Phase39VideoPipelineAndLabTab(
                stages = state.videoPipelineStages,
                onTriggerSelfEvolve = { vm.triggerSelfEvolvingUpgrade(it) },
                onOpenResearchLab = { onOpenModule("RESEARCH_LAB") }
            )
            5 -> Phase39RoadmapAndAuthorityTab(
                labs = state.technologyRoadmapLabs,
                actions = state.authorityActions,
                onRequestGate = { gate, title, impact, cost -> vm.requestOwnerGate(gate, title, impact, cost) },
                onDecideGate = { id, approved -> vm.decideOwnerGate(id, approved) }
            )
        }
    }
}

@Composable
private fun Phase39UnifiedStudioHubTab(
    modules: List<UnifiedStudioModuleCard>,
    departmentsCount: Int,
    productionsCount: Int,
    pendingOwnerGatesCount: Int,
    onOpenModule: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 980.dp)
            .testTag("studio39_hub_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "BIKASH AI STUDIO — Supreme Autonomous Cinema Control",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "15 Integrated Studios • 8 Divisions ($departmentsCount AI Roles) • Active Movies: $productionsCount • Pending Owner Gates: $pendingOwnerGatesCount",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Architecture Pillar Check: (1) AI Agents & AI CEO Orchestration [ACTIVE], (2) Video/Audio GPU Models [PENDING EXTERNAL GPU/API], (3) Editing/Rendering Software [ACTIVE LOCALLY].",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        items(modules, key = { it.moduleNumber }) { mod ->
            Card(
                onClick = { onOpenModule(mod.routeKey) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio39_module_${mod.moduleNumber}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${mod.moduleNumber}. ${mod.title}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = mod.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = mod.statusBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Phase39OneClickMovieTab(
    productions: List<Phase39MovieProductionEntity>,
    onLaunchMovie: (Phase39MovieRequest) -> Unit,
    onSetMode: (String, StudioOperatingMode) -> Unit,
    onAdvanceStage: (String) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("Surya Putra: Dawn of Tomorrow") }
    var idea by rememberSaveable { mutableStateOf("An Indian aerospace engineer uncovers an ancient temple energy map and unites global allies in a grand Bollywood-Hollywood sci-fi musical thriller.") }
    var genre by rememberSaveable { mutableStateOf("Sci-Fi Action Musical Thriller") }
    var language by rememberSaveable { mutableStateOf("Hindi / English / Odia") }
    var duration by rememberSaveable { mutableStateOf("120") }
    var visualStyle by rememberSaveable { mutableStateOf("IMAX 2.39:1 Anamorphic Theatrical") }
    var audience by rememberSaveable { mutableStateOf("Global Family & Theatrical Audience") }
    var charRefs by rememberSaveable { mutableStateOf("Hero Aarav + Heroine Meera + Antagonist Vikram (Front/Side Portraits Pending)") }
    var quality by rememberSaveable { mutableStateOf("4K 24fps Dolby Atmos Master Target") }
    var selectedStyle by rememberSaveable { mutableStateOf("BOLLYWOOD_HOLLYWOOD_HYBRID") }
    var selectedMode by rememberSaveable { mutableStateOf(StudioOperatingMode.SUPERVISED.code) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 980.dp)
            .testTag("studio39_one_click_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "One-Click Full Movie Production (15-Stage Pipeline)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Enter your movie idea and BIKASH AI CEO coordinates Story, Screenplay, Character DNA, Costumes, Locations, Storyboard, Dialogue, Music, VFX, Editing & 8-Point QC.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Movie Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("studio39_movie_title_input")
                    )
                    OutlinedTextField(
                        value = idea,
                        onValueChange = { idea = it },
                        label = { Text("Movie Idea") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("studio39_movie_idea_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = genre,
                            onValueChange = { genre = it },
                            label = { Text("Genre") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = language,
                            onValueChange = { language = it },
                            label = { Text("Language") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = duration,
                            onValueChange = { duration = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Duration (Min)") },
                            singleLine = true,
                            modifier = Modifier.weight(0.5f)
                        )
                        OutlinedTextField(
                            value = visualStyle,
                            onValueChange = { visualStyle = it },
                            label = { Text("Visual Style") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = audience,
                        onValueChange = { audience = it },
                        label = { Text("Target Audience") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = charRefs,
                        onValueChange = { charRefs = it },
                        label = { Text("Character References") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = quality,
                        onValueChange = { quality = it },
                        label = { Text("Preferred Production Quality") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Cinema Style:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("BOLLYWOOD_HOLLYWOOD_HYBRID", "HOLLYWOOD_CINEMA", "BOLLYWOOD_CINEMA")) { styleOpt ->
                            FilterChip(
                                selected = selectedStyle == styleOpt,
                                onClick = { selectedStyle = styleOpt },
                                label = { Text(styleOpt.replace('_', ' ')) },
                                modifier = Modifier.testTag("studio39_style_$styleOpt")
                            )
                        }
                    }

                    Text("Self-Operating Mode:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StudioOperatingMode.entries) { mode ->
                            FilterChip(
                                selected = selectedMode == mode.code,
                                onClick = { selectedMode = mode.code },
                                label = { Text(mode.displayName) },
                                modifier = Modifier.testTag("studio39_mode_${mode.code}")
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Button(
                        onClick = {
                            onLaunchMovie(
                                Phase39MovieRequest(
                                    movieTitle = title,
                                    movieIdea = idea,
                                    genre = genre,
                                    language = language,
                                    targetDurationMinutes = duration.toIntOrNull() ?: 120,
                                    visualStyle = visualStyle,
                                    targetAudience = audience,
                                    characterReferencesSummary = charRefs,
                                    preferredQuality = quality,
                                    studioStyle = selectedStyle,
                                    operatingMode = StudioOperatingMode.entries.first { it.code == selectedMode }
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio39_launch_movie_button")
                    ) {
                        Text("Launch One-Click Full Movie Production")
                    }
                }
            }
        }

        items(productions, key = { it.productionId }) { p ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "${p.movieTitle} (${p.currentStageIndex}/${p.totalStagesCount})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    LinearProgressIndicator(
                        progress = { p.currentStageIndex.toFloat() / p.totalStagesCount.coerceAtLeast(1) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Stage: ${p.currentStageLabel} • Mode: ${p.operatingMode} • Style: ${p.studioStyle}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(text = "Story: ${p.storySynopsis}", style = MaterialTheme.typography.bodySmall)
                    Text(text = "Costumes & Locations: ${p.costumesAndLocationsPlan}", style = MaterialTheme.typography.bodySmall)
                    Text(text = "Storyboard & Timeline: ${p.storyboardAndScenePlan}", style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "Real Video / MP4 Status: ${p.videoBackendStatus} | Live Video=${p.liveExternalVideoGenerated} | Real MP4=${p.realMp4Exported}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onAdvanceStage(p.productionId) },
                            modifier = Modifier.testTag("studio39_advance_${p.productionId}")
                        ) {
                            Text("Advance Next Stage")
                        }
                        OutlinedButton(
                            onClick = {
                                val nextMode = when (p.operatingMode) {
                                    StudioOperatingMode.MANUAL.code -> StudioOperatingMode.SUPERVISED
                                    StudioOperatingMode.SUPERVISED.code -> StudioOperatingMode.AUTONOMOUS
                                    else -> StudioOperatingMode.MANUAL
                                }
                                onSetMode(p.productionId, nextMode)
                            },
                            modifier = Modifier.testTag("studio39_cycle_mode_${p.productionId}")
                        ) {
                            Text("Switch Mode")
                        }
                    }
                }
            }
        }
    }
}
