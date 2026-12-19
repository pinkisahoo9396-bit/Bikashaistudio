package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.Phase50TechModuleEntity
import com.example.infra50.Phase50GlobalInfraUiState
import com.example.infra50.Phase50GlobalInfraViewModel
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun Phase50GlobalInfraScreen(
    onBack: () -> Unit,
    onNavigateModule: (String) -> Unit = {},
    viewModel: Phase50GlobalInfraViewModel = viewModel()
) {
    BackHandler { onBack() }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }

    val tabs = remember {
        listOf(
            InfraTabSpec("14-Step HQ", Icons.Default.Dns, "phase50_tab_0"),
            InfraTabSpec("Free & Grants", Icons.Default.CloudQueue, "phase50_tab_1"),
            InfraTabSpec("Storage & CDN", Icons.Default.Storage, "phase50_tab_2"),
            InfraTabSpec("Transcode & TV", Icons.Default.Tv, "phase50_tab_3"),
            InfraTabSpec("Rights & Cost", Icons.Default.AccountBalanceWallet, "phase50_tab_4"),
            InfraTabSpec("Owner Control", Icons.Default.Security, "phase50_tab_5")
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("phase50_global_infra_screen")
    ) {
        val isExpanded = maxWidth >= 700.dp

        if (isExpanded) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = StudioSurface,
                    modifier = Modifier.fillMaxHeight().testTag("phase50_tablet_nav_rail")
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp).testTag("phase50_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CinemaGold)
                    }
                    Spacer(Modifier.height(8.dp))
                    tabs.forEachIndexed { idx, tab ->
                        NavigationRailItem(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = StudioBackground,
                                selectedTextColor = CinemaGold,
                                indicatorColor = CinemaGold,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Phase50HeaderBar(
                        state = state,
                        showBackButton = false,
                        onBack = onBack,
                        onNavigateModule = onNavigateModule
                    )
                    Spacer(Modifier.height(10.dp))
                    Phase50TabContent(selectedTab = selectedTab, state = state, viewModel = viewModel)
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Phase50HeaderBar(
                    state = state,
                    showBackButton = true,
                    onBack = onBack,
                    onNavigateModule = onNavigateModule
                )
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = StudioSurface,
                    contentColor = CinemaGold,
                    edgePadding = 12.dp,
                    modifier = Modifier.testTag("phase50_phone_tabs")
                ) {
                    tabs.forEachIndexed { idx, tab ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(tab.label, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal) },
                            icon = { Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(18.dp)) },
                            selectedContentColor = CinemaGold,
                            unselectedContentColor = TextSecondary,
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Phase50TabContent(selectedTab = selectedTab, state = state, viewModel = viewModel)
                }
            }
        }
    }
}

private data class InfraTabSpec(
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
private fun Phase50HeaderBar(
    state: Phase50GlobalInfraUiState,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onNavigateModule: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF161322), Color(0xFF1E1A2E), Color(0xFF13222A))
                )
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (showBackButton) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp).testTag("phase50_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CinemaGold)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "GLOBAL INFRASTRUCTURE & TECH ENGINE",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = CinemaGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Phase 50 • ${state.control.companyName} • ${state.control.ottPlatformName} • Zero-Cost-First",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyberCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (state.control.emergencyShutdownActive) Color(0xFF5A1616) else Color(0xFF103828),
                border = BorderStroke(
                    1.dp,
                    if (state.control.emergencyShutdownActive) Color(0xFFFF6B6B) else NeonEmerald
                )
            ) {
                Text(
                    text = if (state.control.emergencyShutdownActive) "SHUTDOWN" else "ZERO-COST",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (state.control.emergencyShutdownActive) Color(0xFFFFB4B4) else NeonEmerald,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth().testTag("phase50_status_banner")
        ) {
            Text(
                text = state.statusBanner,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            InfraCrossNavChip("AI Brain", "phase50_nav_brain") { onNavigateModule("AI_COMPANY_BRAIN") }
            InfraCrossNavChip("Global Premiere", "phase50_nav_premiere") { onNavigateModule("GLOBAL_PREMIERE") }
            InfraCrossNavChip("Finance CEO", "phase50_nav_finance") { onNavigateModule("FINANCE_CEO") }
            InfraCrossNavChip("GPU Grants", "phase50_nav_gpu") { onNavigateModule("GPU_GRANTS") }
        }
    }
}

@Composable
private fun InfraCrossNavChip(label: String, tag: String, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White) },
        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.5f)),
        colors = AssistChipDefaults.assistChipColors(containerColor = StudioSurface),
        modifier = Modifier.testTag(tag)
    )
}

@Composable
private fun Phase50TabContent(
    selectedTab: Int,
    state: Phase50GlobalInfraUiState,
    viewModel: Phase50GlobalInfraViewModel
) {
    when (selectedTab) {
        0 -> Phase50HqOverviewTab(state, viewModel)
        1 -> Phase50FreeResourcesTab(state, viewModel)
        2 -> Phase50StorageAndCdnTab(state, viewModel)
        3 -> Phase50TranscodeAndTvTab(state, viewModel)
        4 -> Phase50RightsAndCostTab(state, viewModel)
        5 -> Phase50OwnerControlTab(state, viewModel)
    }
}

@Composable
private fun Phase50HqOverviewTab(
    state: Phase50GlobalInfraUiState,
    viewModel: Phase50GlobalInfraViewModel
) {
    val completedStepsCount = remember(state.control.completed14StepCodesCsv) {
        state.control.completed14StepCodesCsv.split(",").count { it.isNotBlank() }
    }
    val pendingGatesCount = remember(state.approvalGates) {
        state.approvalGates.count { it.status == "OWNER_APPROVAL_REQUIRED" }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().testTag("phase50_hq_list")
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1730)),
                border = BorderStroke(1.5.dp, CinemaGold),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "SUPREME AUTONOMOUS GLOBAL OTT INFRASTRUCTURE",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = CinemaGold
                    )
                    Text(
                        text = "Zero-Cost-First 14-Step Autonomous Engine • Firebase used strictly for Auth/Metadata/Control (NEVER cinema video storage, transcoding, or CDN). Owner: ${state.control.ownerName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Button(
                        onClick = { viewModel.runOneClickGlobalInfra() },
                        enabled = !state.isBusy && !state.control.emergencyShutdownActive,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CinemaGold,
                            contentColor = StudioBackground
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("phase50_one_click_infra_btn")
                    ) {
                        Icon(Icons.Default.RocketLaunch, contentDescription = "Run 14-Step Command")
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (state.isBusy) "RUNNING 14-STEP INFRA ENGINE..." else "ONE CLICK BUILD & MANAGE GLOBAL OTT INFRASTRUCTURE",
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.runSafeHealthCheck() },
                            enabled = !state.control.emergencyShutdownActive,
                            border = BorderStroke(1.dp, CyberCyan),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("phase50_safe_health_btn")
                        ) {
                            Text("Safe Health Check", color = CyberCyan, style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = { viewModel.createRollbackSnapshot() },
                            border = BorderStroke(1.dp, NeonEmerald),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("phase50_snapshot_btn")
                        ) {
                            Text("Backup Snapshot", color = NeonEmerald, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                InfraKpiCard(
                    title = "Verified Infra Spend",
                    value = String.format(Locale.US, "INR %.2f", state.control.verifiedActualInfraSpendInr),
                    subtitle = String.format(Locale.US, "Limit: INR %.2f", state.control.globalMonthlyInfraLimitInr),
                    accent = NeonEmerald,
                    modifier = Modifier.weight(1f)
                )
                InfraKpiCard(
                    title = "14-Step Memory",
                    value = "$completedStepsCount / 14 Steps",
                    subtitle = "Runs: ${state.control.totalOneClickInfraRuns} • Gates: $pendingGatesCount",
                    accent = CyberCyan,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (state.control.last14StepInfraReport.isNotBlank()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = StudioSurface),
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("phase50_last_report_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Latest 14-Step CEO Dispatch Report",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = CyberCyan
                        )
                        Text(
                            text = state.control.last14StepInfraReport,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White
                        )
                        Text(
                            text = "Snapshot: ${state.control.lastRollbackSnapshotTag} • Safe Auto-Recoveries: ${state.control.safeAutoRecoveriesCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "8 Original BIKASH AI STUDIO Independent Infrastructure Engines (${state.techModules.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = CinemaGold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(state.techModules, key = { it.moduleId }) { mod ->
            TechModuleCard(mod)
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun InfraKpiCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Color.White)
        }
    }
}

@Composable
private fun TechModuleCard(mod: Phase50TechModuleEntity) {
    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.25f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().testTag("phase50_tech_module_${mod.moduleCode}")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = mod.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                HonestStatusPill(mod.honestStatus)
            }
            Text(mod.capabilitySummary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Text(
                text = "Clean-Room Original: ${if (mod.cleanRoomOriginal) "YES" else "NO"} • Licenses: ${mod.openSourceLicensesAndAttribution}",
                style = MaterialTheme.typography.labelSmall,
                color = CyberCyan
            )
            Text(
                text = "Security: ${mod.dependencySecurityStatus}",
                style = MaterialTheme.typography.labelSmall,
                color = NeonEmerald
            )
        }
    }
}

@Composable
fun HonestStatusPill(status: String) {
    val (bg, fg) = when (status) {
        "IMPLEMENTED_AND_TESTED", "LIVE_AND_VERIFIED" -> Color(0xFF103828) to NeonEmerald
        "FREE_TIER_AVAILABLE", "GRANT_APPLICATION_PREPARED" -> Color(0xFF122C38) to CyberCyan
        "OWNER_APPROVAL_REQUIRED", "CONFIGURATION_REQUIRED" -> Color(0xFF3A2A10) to CinemaGold
        "FAILED" -> Color(0xFF4A1515) to Color(0xFFFF8A8A)
        else -> Color(0xFF282438) to Color(0xFFD6CEFF)
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.6f))
    ) {
        Text(
            text = status.replace("_", " "),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
        )
    }
}
