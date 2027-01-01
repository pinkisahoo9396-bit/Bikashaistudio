package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.brain48.OneClickBrainAction
import com.example.brain48.Phase48CompanyBrainUiState
import com.example.brain48.Phase48CompanyBrainViewModel
import com.example.ui.theme.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack

@Composable
fun Phase48CompanyBrainScreen(
    onBack: () -> Unit,
    onOpenRoute: (String) -> Unit = {},
    viewModel: Phase48CompanyBrainViewModel = viewModel()
) {
    BackHandler { onBack() }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "One-Click HQ", "Daily A–L", "16 Depts", "Tech & Research", "Self-Dev & Safety",
        "MAYAVI Crew", "Legacy & GPU", "Agreements"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground)
            .testTag("phase48_company_brain_screen")
    ) {
        val isWide = maxWidth >= 700.dp
        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = StudioSurface,
                    modifier = Modifier.testTag("phase48_navigation_rail")
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("phase48_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CinemaGold)
                    }
                    tabs.forEachIndexed { idx, label ->
                        NavigationRailItem(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            icon = {
                                Icon(
                                    when (idx) {
                                        0 -> Icons.Default.AutoAwesome
                                        1 -> Icons.Default.Checklist
                                        2 -> Icons.Default.Hub
                                        3 -> Icons.Default.Memory
                                        4 -> Icons.Default.Security
                                        5 -> Icons.Default.MovieFilter
                                        6 -> Icons.Default.FamilyRestroom
                                        else -> Icons.Default.Gavel
                                    },
                                    contentDescription = label
                                )
                            },
                            label = { Text(label, fontSize = 9.sp) },
                            modifier = Modifier.testTag("phase48_rail_tab_$idx")
                        )
                    }
                }
                Phase48BrainBody(
                    state = state,
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it },
                    showTopTabs = false,
                    onBack = onBack,
                    onOpenRoute = onOpenRoute,
                    viewModel = viewModel,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Phase48BrainBody(
                state = state,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                showTopTabs = true,
                onBack = onBack,
                onOpenRoute = onOpenRoute,
                viewModel = viewModel,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun Phase48BrainBody(
    state: Phase48CompanyBrainUiState,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    showTopTabs: Boolean,
    onBack: () -> Unit,
    onOpenRoute: (String) -> Unit,
    viewModel: Phase48CompanyBrainViewModel,
    modifier: Modifier = Modifier
) {
    val tabs = listOf(
        "One-Click HQ", "Daily A–L", "16 Depts", "Tech & Research", "Self-Dev & Safety",
        "MAYAVI Crew", "Legacy & GPU", "Agreements"
    )
    Column(modifier = modifier.fillMaxSize()) {
        Surface(color = StudioSurface, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .background(Brush.horizontalGradient(listOf(Color(0xFF1A1426), StudioSurface, Color(0xFF11232A))))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (showTopTabs) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.size(48.dp).testTag("phase48_back_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CinemaGold)
                            }
                        }
                        Column {
                            Text("MAYAVI SUPREME INTELLIGENCE • PHASE 48 COMPANY BRAIN", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("One-in-All Autonomous AI Film & Company OS", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    Surface(
                        color = if (state.control.emergencyStopActive) KineRed.copy(alpha = 0.25f) else NeonEmerald.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (state.control.emergencyStopActive) "STOPPED" else "HEALTH ${state.control.companyHealthScorePercent}%",
                            color = if (state.control.emergencyStopActive) KineRed else NeonEmerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(state.statusBanner, color = CyberCyan, fontSize = 11.sp, modifier = Modifier.testTag("phase48_status_banner"))
            }
        }

        if (showTopTabs) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = StudioSurface,
                contentColor = CinemaGold,
                edgePadding = 8.dp
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { onSelectTab(idx) },
                        text = { Text(label, fontSize = 12.sp) },
                        modifier = Modifier.testTag("phase48_tab_$idx")
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = StudioSurface),
                            border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("SUPREME AI CEO OPERATIONAL MEMORY", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(state.control.operationalMemorySummary, color = TextPrimary, fontSize = 12.sp)
                                Text(state.control.lastDailyCompanyReport, color = TextSecondary, fontSize = 11.sp)
                                if (state.control.emergencyStopActive) {
                                    Button(
                                        onClick = { viewModel.clearEmergencyStop() },
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("phase48_clear_estop_btn")
                                    ) {
                                        Text("Owner Clear Global Emergency Stop", color = Color.Black, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Text("10 ONE-CLICK AUTONOMOUS COMMAND CENTER ACTIONS", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    items(OneClickBrainAction.entries.toList(), key = { it.name }) { action ->
                        val isStop = action == OneClickBrainAction.EMERGENCY_STOP
                        Card(
                            colors = CardDefaults.cardColors(containerColor = if (isStop) Color(0xFF2B1214) else StudioSurface),
                            border = BorderStroke(1.dp, if (isStop) KineRed else StudioCardBorder),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = action.title,
                                        color = if (isStop) KineRed else TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(action.connectedEngines, color = TextMuted, fontSize = 10.sp)
                                }
                                Button(
                                    onClick = { viewModel.triggerOneClick(action) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isStop) KineRed else CinemaGold
                                    ),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("phase48_action_${action.name}")
                                ) {
                                    Text(if (isStop) "STOP" else "RUN", color = if (isStop) Color.White else Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                    if (state.actionRuns.isNotEmpty()) {
                        item {
                            Text("LIVE EXECUTION LOGS (${state.actionRuns.size})", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        items(state.actionRuns.take(10), key = { it.runId }) { run ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                                border = BorderStroke(1.dp, StudioCardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("${run.actionTitle} • ${run.status}", color = CyberCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text(run.resultSummary, color = TextSecondary, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
                1 -> phase48DailyStepsTab(state)
                2 -> phase48DepartmentsTab(state, onOpenRoute)
                3 -> phase48TechAndResearchTab(state)
                4 -> phase48SelfDevAndSafetyTab(state, viewModel)
                5 -> mayaviSuperCrewTab(state, onOpenRoute, viewModel)
                6 -> mayaviLegacyAndGpuTab(state, onOpenRoute, viewModel)
                else -> mayaviAgreementsTab(state, onOpenRoute, viewModel)
            }
        }
    }
}
