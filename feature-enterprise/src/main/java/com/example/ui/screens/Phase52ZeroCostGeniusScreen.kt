package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.example.data.local.Phase52ZeroCostStatus as S
import com.example.ui.theme.*
import com.example.zerocost52.Phase52ZeroCostGeniusViewModel
import com.example.zerocost52.Phase52ZeroCostUiState

private data class Phase52TabSpec(
    val index: Int,
    val label: String,
    val icon: ImageVector
)

private val PHASE52_TABS = listOf(
    Phase52TabSpec(0, "Zero-Cost HQ", Icons.Default.AutoAwesome),
    Phase52TabSpec(1, "Problem Solver", Icons.Default.Psychology),
    Phase52TabSpec(2, "Free Tech & BIKASH", Icons.Default.Memory),
    Phase52TabSpec(3, "Partners & Grants", Icons.Default.Handshake),
    Phase52TabSpec(4, "Infra & Self-Dev", Icons.Default.Dns),
    Phase52TabSpec(5, "Safety & Owner", Icons.Default.VerifiedUser)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Phase52ZeroCostGeniusScreen(
    onBack: () -> Unit,
    viewModel: Phase52ZeroCostGeniusViewModel = viewModel()
) {
    BackHandler { onBack() }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = StudioBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "ZERO-COST SUPREME GENIUS",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = CinemaGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Phase 52 • BIKASH AI STUDIO & PaAbXstreem",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("phase52_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Studio Dashboard",
                            tint = CinemaGold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = StudioSurface)
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        listOf(StudioBackground, StudioSurface.copy(alpha = 0.35f), StudioBackground)
                    )
                )
        ) {
            val isWide = maxWidth >= 840.dp
            if (isWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        containerColor = StudioSurface,
                        modifier = Modifier.fillMaxHeight().testTag("phase52_tablet_nav_rail")
                    ) {
                        Spacer(Modifier.height(8.dp))
                        PHASE52_TABS.forEach { tab ->
                            NavigationRailItem(
                                selected = selectedTab == tab.index,
                                onClick = { selectedTab = tab.index },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("phase52_tab_${tab.index}"),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = StudioBackground,
                                    selectedTextColor = CinemaGold,
                                    indicatorColor = CinemaGold,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Phase52StatusBanner(state)
                        Phase52TabHost(selectedTab, state, viewModel)
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    ScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = StudioSurface,
                        contentColor = CinemaGold,
                        edgePadding = 12.dp,
                        modifier = Modifier.fillMaxWidth().testTag("phase52_phone_tabs")
                    ) {
                        PHASE52_TABS.forEach { tab ->
                            Tab(
                                selected = selectedTab == tab.index,
                                onClick = { selectedTab = tab.index },
                                text = { Text(tab.label, fontWeight = FontWeight.Bold) },
                                icon = { Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(18.dp)) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("phase52_tab_${tab.index}")
                            )
                        }
                    }
                    Phase52StatusBanner(state)
                    Phase52TabHost(selectedTab, state, viewModel)
                }
            }
        }
    }
}

@Composable
private fun Phase52StatusBanner(state: Phase52ZeroCostUiState) {
    if (state.statusBanner.isNotBlank()) {
        Surface(
            color = StudioSurface,
            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .testTag("phase52_status_banner")
        ) {
            Text(
                text = state.statusBanner,
                style = MaterialTheme.typography.bodySmall,
                color = CyberCyan,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun Phase52TabHost(
    selectedTab: Int,
    state: Phase52ZeroCostUiState,
    viewModel: Phase52ZeroCostGeniusViewModel
) {
    when (selectedTab) {
        0 -> Phase52ZeroCostHqTab(state, viewModel)
        1 -> Phase52ProblemSolverTab(state, viewModel)
        2 -> Phase52FreeTechAndEnginesTab(state)
        3 -> Phase52PartnersAndGrantsTab(state, viewModel)
        4 -> Phase52InfraAndSelfDevTab(state, viewModel)
        5 -> Phase52SafetyAndOwnerTab(state, viewModel)
    }
}

@Composable
private fun Phase52ZeroCostHqTab(
    state: Phase52ZeroCostUiState,
    viewModel: Phase52ZeroCostGeniusViewModel
) {
    val ctrl = state.control
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().testTag("phase52_hq_list")
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.5.dp, CinemaGold),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "MAXIMUM CAPABILITY • MINIMUM EXPENSE • ZERO UNAUTHORIZED SPENDING",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = CinemaGold
                    )
                    Text(
                        text = "NEVER WASTE MONEY • NEVER VIOLATE THE LAW • NEVER STOP RESEARCHING • ALWAYS FIND THE BEST LEGAL SOLUTION",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    // Section 12: Separate display of Actual Cost, Estimated Cost & Available Free Quota
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Phase52KpiChip(
                            label = "ACTUAL COST",
                            value = "INR ${"%.2f".format(ctrl?.actualVerifiedCostInr ?: 0.0)}",
                            accent = NeonEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        Phase52KpiChip(
                            label = "EST. MONTHLY",
                            value = "INR ${"%.2f".format(ctrl?.estimatedMonthlyCostInr ?: 0.0)}",
                            accent = CyberCyan,
                            modifier = Modifier.weight(1f)
                        )
                        Phase52KpiChip(
                            label = "1-CLICK RUNS",
                            value = "${ctrl?.totalOneClickRuns ?: 0}",
                            accent = CinemaGold,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Surface(
                        color = StudioBackground,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "AVAILABLE FREE QUOTA (VERIFIED)",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonEmerald,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = ctrl?.availableFreeQuotaSummary
                                    ?: "Loading free quota inventory...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Button(
                        onClick = { viewModel.runOneClickZeroCostCompanyMode() },
                        enabled = !state.isBusy && ctrl?.emergencyShutdownActive != true,
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("phase52_one_click_zerocost_btn")
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = "Activate One-Click Zero-Cost Autonomous Company Mode")
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "ONE CLICK ZERO-COST AUTONOMOUS COMPANY MODE",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    if (!ctrl?.lastOneClickSummary.isNullOrBlank()) {
                        Surface(
                            color = StudioBackground,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().testTag("phase52_one_click_report_box")
                        ) {
                            Text(
                                text = ctrl?.lastOneClickSummary.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        if (state.taskHistory.isNotEmpty()) {
            item {
                Text(
                    text = "13-STEP ONE-CLICK TASK HISTORY (DEDUPLICATED MEMORY)",
                    style = MaterialTheme.typography.labelLarge,
                    color = CyberCyan,
                    fontWeight = FontWeight.Bold
                )
            }
            items(state.taskHistory.take(13), key = { it.taskId }) { task ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = StudioSurface),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Step ${task.stepNumber}: ${task.stepTitle}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = CinemaGold,
                                modifier = Modifier.weight(1f)
                            )
                            Phase52StatusPill(S.LIVE_AND_VERIFIED)
                        }
                        Text(
                            text = task.executionResult,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "15 CONNECTED COMPANY DEPARTMENTS (AUTONOMOUS ZERO-COST COORDINATION)",
                style = MaterialTheme.typography.labelLarge,
                color = CinemaGold,
                fontWeight = FontWeight.Bold
            )
        }

        items(state.departments, key = { it.deptCode }) { dept ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = dept.departmentName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Phase52StatusPill(dept.honestStatus)
                    }
                    Text(dept.zeroCostMandate, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text(
                        text = "Free Stack: ${dept.activeFreeStackSummary}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberCyan
                    )
                    Text(
                        text = "Actual Cost: INR ${"%.2f".format(dept.actualCostInr)} • Est. Avoided Paid Spend: INR ${"%.0f".format(dept.estimatedSavingsInr)}/mo",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonEmerald
                    )
                }
            }
        }
    }
}

@Composable
fun Phase52KpiChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = StudioBackground,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun Phase52StatusPill(status: String) {
    val color = when (status) {
        S.LIVE_AND_VERIFIED, S.FREE_AND_VERIFIED -> NeonEmerald
        S.OPEN_SOURCE_SELF_HOSTED -> CyberCyan
        S.FREE_WITH_LIMITATIONS, S.GRANT_APPLICATION_PREPARED -> CinemaGold
        S.WAITING_FOR_APPROVAL -> NeonGold
        S.PAID_SERVICE_REQUIRED, S.NOT_AVAILABLE -> MaterialTheme.colorScheme.error
        else -> TextSecondary
    }
    Surface(
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = status.replace("_", " "),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
