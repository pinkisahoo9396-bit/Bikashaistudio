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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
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
import com.example.data.local.Phase38AiTechProfileEntity
import com.example.data.local.Phase38CapabilityBenchmarkEntity
import com.example.mayavi38.Mayavi38UiState
import com.example.mayavi38.Mayavi38ViewModel

private data class Mayavi38TabSpec(val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MayaviDigitalIntelScreen(
    onBack: () -> Unit,
    onOpenAiCeo: () -> Unit = {},
    onOpenSelfEvolve: () -> Unit = {},
    onOpenMayaviCinema: () -> Unit = {},
    injectedViewModel: Mayavi38ViewModel? = null
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val vm: Mayavi38ViewModel = injectedViewModel ?: viewModel(
        factory = Mayavi38ViewModel.Factory(context)
    )
    val state by vm.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val tabs = listOf(
        Mayavi38TabSpec("AI Radar", Icons.Default.Public),
        Mayavi38TabSpec("Clean-Room Lab", Icons.Default.Build),
        Mayavi38TabSpec("Security", Icons.Default.Security),
        Mayavi38TabSpec("Open Models", Icons.Default.Hub),
        Mayavi38TabSpec("Bikash Lab", Icons.Default.Biotech),
        Mayavi38TabSpec("Approvals", Icons.Default.VerifiedUser)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.phase38_mayavi_intel_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Global AI Research • Ethical Security • Clean-Room Innovation",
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
                        modifier = Modifier.testTag("mayavi38_back_button")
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
                            .testTag("mayavi38_tablet_nav_rail"),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ) {
                        tabs.forEachIndexed { index, spec ->
                            NavigationRailItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = { Icon(spec.icon, contentDescription = spec.label) },
                                label = { Text(spec.label, maxLines = 1) },
                                modifier = Modifier.testTag("mayavi38_rail_tab_$index")
                            )
                        }
                    }
                    Mayavi38ContentPane(
                        selectedTab = selectedTab,
                        state = state,
                        vm = vm,
                        onOpenAiCeo = onOpenAiCeo,
                        onOpenSelfEvolve = onOpenSelfEvolve,
                        onOpenMayaviCinema = onOpenMayaviCinema,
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
                        modifier = Modifier.testTag("mayavi38_phone_tab_row")
                    ) {
                        tabs.forEachIndexed { index, spec ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                text = { Text(spec.label, maxLines = 1) },
                                icon = { Icon(spec.icon, contentDescription = spec.label) },
                                modifier = Modifier.testTag("mayavi38_tab_$index")
                            )
                        }
                    }
                    Mayavi38ContentPane(
                        selectedTab = selectedTab,
                        state = state,
                        vm = vm,
                        onOpenAiCeo = onOpenAiCeo,
                        onOpenSelfEvolve = onOpenSelfEvolve,
                        onOpenMayaviCinema = onOpenMayaviCinema,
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
private fun Mayavi38ContentPane(
    selectedTab: Int,
    state: Mayavi38UiState,
    vm: Mayavi38ViewModel,
    onOpenAiCeo: () -> Unit,
    onOpenSelfEvolve: () -> Unit,
    onOpenMayaviCinema: () -> Unit,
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
                .widthIn(max = 960.dp)
                .testTag("mayavi38_status_banner")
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
            0 -> Mayavi38RadarAndAnalyzerTab(
                techProfiles = state.techProfiles,
                benchmarks = state.benchmarks,
                openModelCount = state.openModels.size,
                cleanRoomCount = state.cleanRoomProjects.size,
                onOpenAiCeo = onOpenAiCeo,
                onOpenSelfEvolve = onOpenSelfEvolve,
                onOpenMayaviCinema = onOpenMayaviCinema
            )
            1 -> Mayavi38CleanRoomAndEvolutionTab(
                projects = state.cleanRoomProjects,
                evolutionCycles = state.evolutionCycles,
                onLaunchCleanRoom = { domain, title, url, reqs ->
                    vm.launchCleanRoomProject(domain, title, url, reqs)
                },
                onAdvanceStep = { vm.advanceCleanRoomStep(it) },
                onRunEvolution = { vm.runEvolutionCycle(it) }
            )
            2 -> Mayavi38EthicalSecurityTab(
                findings = state.securityFindings,
                lastInspectionNote = state.lastSecurityInspectionNote,
                onRunFullAudit = { vm.runFullSecurityAudit() },
                onInspectPayload = { vm.inspectSecurityPayload(it) }
            )
            3 -> Mayavi38OpenModelsTab(
                openModels = state.openModels,
                selectedCategory = state.selectedOpenModelCategory,
                onSelectCategory = { vm.selectOpenModelCategory(it) }
            )
            4 -> Mayavi38ProprietaryLabsTab(
                labs = state.proprietaryLabs,
                onLogExperiment = { labId, note -> vm.logLabExperiment(labId, note) }
            )
            5 -> Mayavi38TestingAndApprovalsTab(
                state = state,
                onDecideApproval = { id, approved -> vm.decideOwnerApproval(id, approved) }
            )
        }
    }
}

@Composable
private fun Mayavi38RadarAndAnalyzerTab(
    techProfiles: List<Phase38AiTechProfileEntity>,
    benchmarks: List<Phase38CapabilityBenchmarkEntity>,
    openModelCount: Int,
    cleanRoomCount: Int,
    onOpenAiCeo: () -> Unit,
    onOpenSelfEvolve: () -> Unit,
    onOpenMayaviCinema: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 960.dp)
            .testTag("mayavi38_radar_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "AI Research Laboratory — Supreme Command Overview",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Global AI Ecosystems Tracked: ${techProfiles.size} • Capability Domains: ${benchmarks.size} • Open Models: $openModelCount • Clean-Room Projects: $cleanRoomCount",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(
                            onClick = onOpenAiCeo,
                            label = { Text("AI CEO") },
                            modifier = Modifier.testTag("mayavi38_shortcut_ceo")
                        )
                        AssistChip(
                            onClick = onOpenSelfEvolve,
                            label = { Text("Self-Evolve") },
                            modifier = Modifier.testTag("mayavi38_shortcut_evolve")
                        )
                        AssistChip(
                            onClick = onOpenMayaviCinema,
                            label = { Text("Mayavi Cinema") },
                            modifier = Modifier.testTag("mayavi38_shortcut_cinema")
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Competitor Capability Analyzer (${benchmarks.size} Domains)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(benchmarks, key = { it.domainId }) { b ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = b.domainDisplayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Bikash Readiness: ${b.bikashReadinessScore}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { b.bikashReadinessScore / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Public Reference Leaders: ${b.publicReferenceLeaders}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Current Studio Capability: ${b.bikashCurrentCapability}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Gap & Clean-Room Target: ${b.cleanRoomOpportunity}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        text = "Source: ${b.evidenceSourceUrl} (${b.verificationProvenance})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Text(
                text = "Global AI Technology Radar (${techProfiles.size} Ecosystems)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        items(techProfiles, key = { it.profileId }) { profile ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "${profile.organizationName} — ${profile.technologyName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Status: ${profile.researchStatus} • ${profile.officialPublicDocUrl}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Public Capabilities: ${profile.publicCapabilitiesSummary}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Architecture: ${profile.architectureDescription}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Integration: ${profile.integrationRequirements}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
