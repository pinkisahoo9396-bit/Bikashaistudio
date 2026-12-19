package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.example.empire41.MasterIntelligencePillar
import com.example.empire41.Phase41EmpireCatalog
import com.example.empire41.Phase41EmpireOsViewModel
import com.example.empire41.Phase41EmpireUiState

private data class EmpireTabSpec(val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Phase41EmpireOsScreen(
    onBack: () -> Unit,
    onOpenStudioRoute: (String) -> Unit = {},
    injectedViewModel: Phase41EmpireOsViewModel? = null
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val vm: Phase41EmpireOsViewModel = injectedViewModel ?: viewModel(factory = Phase41EmpireOsViewModel.Factory(context))
    val state by vm.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val tabs = listOf(
        EmpireTabSpec("Empire HQ", Icons.Default.Public),
        EmpireTabSpec("8 Executive CEOs", Icons.Default.AccountTree),
        EmpireTabSpec("10-Step Loop", Icons.Default.Repeat),
        EmpireTabSpec("Backend & Infra", Icons.Default.CloudQueue),
        EmpireTabSpec("Owner Authority", Icons.Default.Shield)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.phase41_empire_os_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.phase41_empire_os_subtitle),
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
                        modifier = Modifier.testTag("empire41_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back to studio dashboard"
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
                            .testTag("empire41_tablet_nav_rail"),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ) {
                        tabs.forEachIndexed { index, spec ->
                            NavigationRailItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = { Icon(spec.icon, contentDescription = spec.label) },
                                label = { Text(spec.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("empire41_rail_tab_$index")
                            )
                        }
                    }
                    Box(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        EmpireTabRouter(
                            selectedTab = selectedTab,
                            state = state,
                            vm = vm,
                            onSwitchTab = { selectedTab = it },
                            onOpenStudioRoute = onOpenStudioRoute,
                            modifier = Modifier.widthIn(max = 980.dp).fillMaxSize()
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    ScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        edgePadding = 12.dp,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.testTag("empire41_phone_tab_row")
                    ) {
                        tabs.forEachIndexed { index, spec ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                text = { Text(spec.label, maxLines = 1) },
                                icon = { Icon(spec.icon, contentDescription = spec.label) },
                                modifier = Modifier.testTag("empire41_tab_$index")
                            )
                        }
                    }
                    EmpireTabRouter(
                        selectedTab = selectedTab,
                        state = state,
                        vm = vm,
                        onSwitchTab = { selectedTab = it },
                        onOpenStudioRoute = onOpenStudioRoute,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun EmpireTabRouter(
    selectedTab: Int,
    state: Phase41EmpireUiState,
    vm: Phase41EmpireOsViewModel,
    onSwitchTab: (Int) -> Unit,
    onOpenStudioRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    when (selectedTab) {
        0 -> EmpireHqOverviewTab(state, onSwitchTab, onOpenStudioRoute, modifier)
        1 -> Phase41ExecutiveSubCeosTab(state, vm, onOpenStudioRoute, modifier)
        2 -> Phase41AutonomousDailyLoopTab(state, vm, modifier)
        3 -> Phase41BackendInfraReadinessTab(state, vm, modifier)
        else -> Phase41OwnerFinalAuthorityTab(state, vm, onOpenStudioRoute, modifier)
    }
}

@Composable
private fun EmpireHqOverviewTab(
    state: Phase41EmpireUiState,
    onSwitchTab: (Int) -> Unit,
    onOpenStudioRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val snap = state.snapshot
    val gov = state.governance

    LazyColumn(
        modifier = modifier.testTag("empire41_hq_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Executive Hero Doctrine Card
        item {
            val heroBrush = Brush.linearGradient(
                colors = listOf(
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.surfaceContainerHigh,
                    MaterialTheme.colorScheme.tertiaryContainer
                )
            )
            Surface(
                shape = RoundedCornerShape(22.dp),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .testTag("empire41_hero_doctrine_card")
            ) {
                Column(
                    modifier = Modifier
                        .background(heroBrush)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "GLOBAL AI ENTERTAINMENT EMPIRE OS",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = gov?.empireMode ?: "SUPERVISED_EMPIRE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = "BIKASH AI STUDIO + PAABXSTREEM",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = Phase41EmpireCatalog.EMPIRE_DOCTRINE_HEADER,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Button(
                            onClick = { onSwitchTab(2) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("empire41_open_daily_loop_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Open 10-step autonomous loop")
                            Spacer(Modifier.width(6.dp))
                            Text("10-Step Daily Loop")
                        }
                        OutlinedButton(
                            onClick = { onOpenStudioRoute("PAABXSTREEM_OTT") },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("empire41_open_paabxstreem_button")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "Open PaAbXstreem OTT")
                            Spacer(Modifier.width(6.dp))
                            Text("PaAbXstreem OTT")
                        }
                    }
                }
            }
        }

        // 2. Live Status & Honesty Banner
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth().testTag("empire41_status_banner")
            ) {
                Text(
                    text = state.statusBanner,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // 3. Unified Live Cross-Engine Telemetry Strip
        item {
            Text("Unified Ecosystem Telemetry (Live Local & Firestore State)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 8.dp)
            ) {
                val cards = listOf(
                    "8 Sub-CEOs" to "${state.subCeos.size} Active",
                    "PaAbXstreem Catalog" to "${snap.ottMoviesCount} Films • ${snap.ottSeriesCount} Series",
                    "Episodes & Slots" to "${snap.ottEpisodesCount} Eps • ${snap.ottCalendarCount} Cal",
                    "Daily Cycles" to "${gov?.totalCyclesExecuted ?: 0} Executed",
                    "Owner Gates" to "${snap.pendingOwnerGatesCount} Pending",
                    "Verified Revenue" to "INR 0.00 (Live OFF)"
                )
                items(cards) { (label, value) ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier.width(178.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        // 4. BIKASH AI STUDIO — 12 Master Intelligence Pillars
        item {
            Text("BIKASH AI STUDIO — 12 Master Intelligence Domains", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(MasterIntelligencePillar.entries, key = { it.index }) { pillar ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${pillar.index}. ${pillar.title}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = pillar.responsibility,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Executive Lead: ${pillar.subCeoCode.replace("_", " ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { onOpenStudioRoute(pillar.linkedRoute) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) { Text("Open") }
                }
            }
        }
    }
}
