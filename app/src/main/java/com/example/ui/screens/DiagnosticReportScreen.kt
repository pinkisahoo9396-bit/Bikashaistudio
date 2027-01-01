package com.example.ui.screens

import java.util.Locale
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.diagnostic.EngineAuditStatus
import com.example.diagnostic.EngineDiagnosticItem
import com.example.diagnostic.EngineDiagnosticReport
import com.example.engines.EngineScalingManager
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.EngineStatusViewModel
import com.example.ui.EngineTelemetryViewModel
import com.example.ui.components.CoverageDashboard
import com.example.ui.components.EngineStatusDashboard
import com.example.ui.components.ReadmeCoverageCard
import com.example.ui.theme.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward

/**
 * DiagnosticReportScreen
 *
 * Implements the 20 Cinematic Engines Status & Audit Dashboard.
 * Embeds [EngineStatusDashboard] backed by [EngineStatusViewModel] for real-time state,
 * health, and availability across all 20 independent engines, alongside the full audit table.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticReportScreen(
    modifier: Modifier = Modifier,
    engineStatusViewModel: EngineStatusViewModel = viewModel(),
    engineTelemetryViewModel: EngineTelemetryViewModel = viewModel(),
    cinemaStudioViewModel: CinemaStudioViewModel? = null,
    engineScalingManager: EngineScalingManager? = null,
    onNavigateBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val diagnosticReport by engineStatusViewModel.diagnosticReport.collectAsState()
    val isAuditing by engineStatusViewModel.isAuditing.collectAsState()
    val selectedFilter by engineStatusViewModel.selectedFilter.collectAsState()
    val searchQuery by engineStatusViewModel.searchQuery.collectAsState()
    val expandedEngineNumber by engineStatusViewModel.expandedEngineNumber.collectAsState()
    var activeTab by remember { mutableStateOf(0) } // 0 = Status Dashboard, 1 = Scaling Log, 2 = Audit Table, 3 = README & Coverage

    val effectiveController = cinemaStudioViewModel?.engineController ?: engineStatusViewModel.getEngineController()
    val resolvedScalingManager = remember(engineScalingManager, effectiveController) {
        engineScalingManager ?: EngineScalingManager(
            registry = effectiveController.registry,
            telemetryLogger = effectiveController.telemetryLogger
        )
    }

    LaunchedEffect(effectiveController, resolvedScalingManager) {
        engineTelemetryViewModel.attachEngineController(effectiveController)
        engineTelemetryViewModel.attachScalingManager(resolvedScalingManager)
    }

    val filteredEngines = remember(diagnosticReport, selectedFilter, searchQuery) {
        engineStatusViewModel.getFilteredEngines()
    }

    BackHandler {
        if (onNavigateBack != null) {
            onNavigateBack()
        } else if (cinemaStudioViewModel != null) {
            cinemaStudioViewModel.navigateTo(AppScreen.DASHBOARD)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DeepCharcoal,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (onNavigateBack != null) {
                                onNavigateBack()
                            } else if (cinemaStudioViewModel != null) {
                                cinemaStudioViewModel.navigateTo(AppScreen.DASHBOARD)
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Analytics,
                            contentDescription = null,
                            tint = NeonGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                "20 CINEMA ENGINES STATUS",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = TextPrimary
                            )
                            Text(
                                "State, Health & Availability Dashboard",
                                fontSize = 10.sp,
                                color = TextSecondary
                            )
                        }
                    }
                },
                actions = {
                    // Export to clipboard
                    IconButton(
                        onClick = {
                            diagnosticReport?.let { report ->
                                copyAuditToClipboard(context, report)
                            }
                        },
                        modifier = Modifier.testTag("export_audit_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Export Report", tint = CyberCyan)
                    }

                    // Re-run Audit button
                    Button(
                        onClick = { engineStatusViewModel.runAudit() },
                        enabled = !isAuditing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isAuditing) StudioSurfaceVariant else NeonGold,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("rerun_audit_btn")
                    ) {
                        Icon(
                            if (isAuditing) Icons.Default.HourglassTop else Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (isAuditing) "Auditing..." else "Run Audit",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBlack)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianBlack)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = if (activeTab == 0) NeonGold.copy(alpha = 0.2f) else StudioSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (activeTab == 0) NeonGold else CharcoalBorder),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { activeTab = 0 }
                        .testTag("diagnostic_tab_status_dashboard")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                        Text(
                            text = "Status Dashboard",
                            color = if (activeTab == 0) NeonGold else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Surface(
                    color = if (activeTab == 1) AdyaNeonOrange.copy(alpha = 0.2f) else StudioSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (activeTab == 1) AdyaNeonOrange else CharcoalBorder),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { activeTab = 1 }
                        .testTag("diagnostic_tab_scaling_log")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                        Text(
                            text = "Scaling Log",
                            color = if (activeTab == 1) AdyaNeonOrange else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Surface(
                    color = if (activeTab == 2) CyberCyan.copy(alpha = 0.2f) else StudioSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (activeTab == 2) CyberCyan else CharcoalBorder),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { activeTab = 2 }
                        .testTag("diagnostic_tab_audit_table")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                        Text(
                            text = "Audit",
                            color = if (activeTab == 2) CyberCyan else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Surface(
                    color = if (activeTab == 3) NeonEmerald.copy(alpha = 0.2f) else StudioSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (activeTab == 3) NeonEmerald else CharcoalBorder),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { activeTab = 3 }
                        .testTag("diagnostic_tab_readme")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                        Text(
                            text = "Coverage",
                            color = if (activeTab == 3) NeonEmerald else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (activeTab == 0) {
                EngineStatusDashboard(
                    viewModel = engineStatusViewModel,
                    telemetryViewModel = engineTelemetryViewModel,
                    engineController = cinemaStudioViewModel?.engineController,
                    projectId = cinemaStudioViewModel?.currentProjectId?.collectAsState()?.value ?: "proj-mayaavi-01",
                    onOpenEngine = cinemaStudioViewModel?.let { studioVm ->
                        { engineNumber -> studioVm.navigateToEngine(engineNumber) }
                    },
                    modifier = Modifier.weight(1f)
                )
            } else if (activeTab == 1) {
                resolvedScalingManager.EngineScalingEventLog(
                    telemetryViewModel = engineTelemetryViewModel,
                    modifier = Modifier.weight(1f)
                )
            } else if (activeTab == 3) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CoverageDashboard(
                        onOpenDiagnostics = { activeTab = 0 },
                        onOpenTelemetry = cinemaStudioViewModel?.let { studioVm ->
                            { studioVm.navigateTo(AppScreen.ENGINE_TELEMETRY) }
                        }
                    )
                    ReadmeCoverageCard(
                        initiallyExpanded = false,
                        onOpenDiagnostics = null,
                        onOpenTelemetry = null
                    )
                }
            } else {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }

            // 1. AUDIT KPI OVERVIEW HEADER
            item {
                diagnosticReport?.let { report ->
                    AuditOverviewHeader(
                        report = report,
                        selectedFilter = selectedFilter,
                        onFilterSelect = { engineStatusViewModel.setFilter(it) }
                    )
                } ?: run {
                    Surface(
                        color = ObsidianBlack,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = NeonGold)
                            Spacer(Modifier.width(12.dp))
                            Text("Initializing 20-engine architectural audit...", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }

            // 2. SEARCH & FILTER CONTROLS
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { engineStatusViewModel.setSearchQuery(it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("audit_search_input"),
                        placeholder = { Text("Filter by engine, API, storage, or feature...", fontSize = 12.sp, color = TextMuted) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { engineStatusViewModel.setSearchQuery("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear", tint = TextMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = StudioSurface,
                            unfocusedContainerColor = StudioSurface,
                            focusedBorderColor = NeonGold,
                            unfocusedBorderColor = CharcoalBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(8.dp)
                    )

                    // Status filter pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusFilterPill(
                            label = "ALL (20)",
                            isSelected = selectedFilter == null,
                            color = NeonGold,
                            onClick = { engineStatusViewModel.setFilter(null) }
                        )
                        StatusFilterPill(
                            label = "COMPLETE (${diagnosticReport?.completeCount ?: 0})",
                            isSelected = selectedFilter == EngineAuditStatus.COMPLETE,
                            color = NeonEmerald,
                            onClick = { engineStatusViewModel.setFilter(EngineAuditStatus.COMPLETE) }
                        )
                        StatusFilterPill(
                            label = "PARTIAL (${diagnosticReport?.partiallyImplementedCount ?: 0})",
                            isSelected = selectedFilter == EngineAuditStatus.PARTIALLY_IMPLEMENTED,
                            color = CinemaGold,
                            onClick = { engineStatusViewModel.setFilter(EngineAuditStatus.PARTIALLY_IMPLEMENTED) }
                        )
                        StatusFilterPill(
                            label = "API NEEDED (${diagnosticReport?.apiNotConfiguredCount ?: 0})",
                            isSelected = selectedFilter == EngineAuditStatus.API_NOT_CONFIGURED,
                            color = AdyaNeonOrange,
                            onClick = { engineStatusViewModel.setFilter(EngineAuditStatus.API_NOT_CONFIGURED) }
                        )
                        StatusFilterPill(
                            label = "NOT IMPLEMENTED (${diagnosticReport?.notImplementedCount ?: 0})",
                            isSelected = selectedFilter == EngineAuditStatus.NOT_IMPLEMENTED,
                            color = CrimsonRed,
                            onClick = { engineStatusViewModel.setFilter(EngineAuditStatus.NOT_IMPLEMENTED) }
                        )
                    }
                }
            }

            // 3. TABLE COLUMN HEADERS
            item {
                Surface(
                    color = ObsidianCore,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CharcoalBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("#", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(32.dp))
                        Text("ENGINE & STATUS", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("API / STORAGE", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(130.dp))
                        Text("DETAILS", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(50.dp))
                    }
                }
            }

            // 4. SCROLLABLE UI LIST ITERATING THROUGH THE 20 ENGINES
            if (filteredEngines.isEmpty()) {
                item {
                    Surface(
                        color = StudioSurface,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.FilterListOff, contentDescription = null, tint = TextMuted, modifier = Modifier.size(32.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("No cinematic engines match your search query.", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            } else {
                items(filteredEngines, key = { it.engineNumber }) { engineItem ->
                    val isExpanded = expandedEngineNumber == engineItem.engineNumber
                    EngineAuditListItemCard(
                        item = engineItem,
                        isExpanded = isExpanded,
                        onToggleExpand = { engineStatusViewModel.toggleExpand(engineItem.engineNumber) },
                        onNavigateToEngine = {
                            if (cinemaStudioViewModel != null) {
                                if (engineItem.targetScreen != null) {
                                    cinemaStudioViewModel.navigateTo(engineItem.targetScreen)
                                } else {
                                    cinemaStudioViewModel.navigateToEngine(engineItem.engineNumber)
                                }
                            }
                        }
                    )
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
            }
        }
    }
}

/**
 * Individual scrollable list card displaying implementation status, API connectivity, and storage.
 */
@Composable
private fun EngineAuditListItemCard(
    item: EngineDiagnosticItem,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onNavigateToEngine: () -> Unit
) {
    val statusColor = when (item.implementationStatus) {
        EngineAuditStatus.COMPLETE -> NeonEmerald
        EngineAuditStatus.PARTIALLY_IMPLEMENTED -> CinemaGold
        EngineAuditStatus.UI_ONLY -> CyberCyan
        EngineAuditStatus.API_NOT_CONFIGURED -> AdyaNeonOrange
        EngineAuditStatus.NOT_IMPLEMENTED -> CrimsonRed
        EngineAuditStatus.FAILED_TEST -> CrimsonRed
    }

    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (isExpanded) statusColor.copy(alpha = 0.6f) else CharcoalBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Main Summary Row in the scrollable list
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Engine Number Badge (01 to 20)
                Surface(
                    color = ObsidianBlack,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, CharcoalBorder),
                    modifier = Modifier.width(32.dp).height(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = String.format(Locale.US, "%02d", item.engineNumber),
                            color = statusColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Spacer(Modifier.width(10.dp))

                // Engine Name, Category, and Implementation Status
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = item.name,
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(6.dp))
                        // Status badge
                        Surface(
                            color = statusColor.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(3.dp),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = item.implementationStatus.label,
                                color = statusColor,
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.category,
                        color = TextSecondary,
                        fontSize = 9.sp
                    )
                }

                Spacer(Modifier.width(8.dp))

                // Mini API & Storage badges
                Column(
                    modifier = Modifier.width(130.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // API Connectivity Indicator
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (item.apiStatus.contains("NOT CONFIGURED")) Icons.Default.KeyOff else Icons.Default.CloudDone,
                            contentDescription = null,
                            tint = if (item.apiStatus.contains("NOT CONFIGURED")) AdyaNeonOrange else NeonEmerald,
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (item.apiStatus.contains("NOT CONFIGURED")) "API Needed" else "API Online",
                            color = if (item.apiStatus.contains("NOT CONFIGURED")) AdyaNeonOrange else NeonEmerald,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }

                    // Data Storage Indicator
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Storage,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (item.dataStorageStatus.contains("Room")) "Room DB" else "Persisted",
                            color = CyberCyan,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }

                Spacer(Modifier.width(4.dp))

                // Expand / Collapse Chevron
                IconButton(
                    onClick = onToggleExpand,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Toggle Details",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Expanded Detailed Breakdown
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianBlack.copy(alpha = 0.6f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = CharcoalBorder)

                    // 1. Core Subsystems Detail
                    Text("ARCHITECTURAL SUBSYSTEMS:", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SubsystemStatusRow(
                            icon = Icons.Default.Tv,
                            title = "UI Layer",
                            value = item.uiStatus,
                            isOk = item.uiStatus.startsWith("COMPLETE")
                        )
                        SubsystemStatusRow(
                            icon = Icons.Default.Storage,
                            title = "Data Storage",
                            value = item.dataStorageStatus,
                            isOk = item.dataStorageStatus.startsWith("PERSISTED")
                        )
                        SubsystemStatusRow(
                            icon = Icons.Default.CloudQueue,
                            title = "API Connectivity",
                            value = item.apiStatus,
                            isOk = !item.apiStatus.contains("NOT CONFIGURED")
                        )
                        SubsystemStatusRow(
                            icon = Icons.Default.Verified,
                            title = "Quality Tests",
                            value = item.testStatus,
                            isOk = item.testStatus.startsWith("PASSED")
                        )
                    }

                    // 2. CRITICAL: MISSING FUNCTIONALITY (MARKED AS NOT IMPLEMENTED)
                    if (item.missingFeatures.isNotEmpty()) {
                        Text(
                            "MISSING FUNCTIONALITY (MARKED AS 'NOT IMPLEMENTED'):",
                            color = CrimsonRed,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            item.missingFeatures.forEach { missingFeature ->
                                Surface(
                                    color = CrimsonRed.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = null,
                                            tint = CrimsonRed,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = missingFeature,
                                            color = CrimsonRed,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Implemented Features
                    if (item.implementedFeatures.isNotEmpty()) {
                        Text("ACTIVE IMPLEMENTED CAPABILITIES:", color = NeonEmerald, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            item.implementedFeatures.forEach { feature ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(11.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(feature, color = TextSecondary, fontSize = 9.sp)
                                }
                            }
                        }
                    }

                    // 4. Action Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = onNavigateToEngine,
                            colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("Launch Engine Studio", color = NeonGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = NeonGold, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubsystemStatusRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String,
    isOk: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isOk) NeonEmerald else AdyaNeonOrange,
            modifier = Modifier.size(12.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "$title: ",
            color = TextPrimary,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            color = if (isOk) TextSecondary else AdyaNeonOrange,
            fontSize = 9.5.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun AuditOverviewHeader(
    report: EngineDiagnosticReport,
    selectedFilter: EngineAuditStatus?,
    onFilterSelect: (EngineAuditStatus?) -> Unit
) {
    Surface(
        color = ObsidianBlack,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CharcoalBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("CINEMA ENGINE ARCHITECTURE AUDIT", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${report.overallHealthPercent}% Production Operational",
                        color = if (report.overallHealthPercent >= 80) NeonEmerald else CinemaGold,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Surface(
                    color = NeonGold.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.4f))
                ) {
                    Text(
                        "20 OF 20 ENGINES SCANNED",
                        color = NeonGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // 4 Status summary buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryMetricCard(
                    label = "COMPLETE",
                    count = report.completeCount,
                    accentColor = NeonEmerald,
                    isSelected = selectedFilter == EngineAuditStatus.COMPLETE,
                    modifier = Modifier.weight(1f),
                    onClick = { onFilterSelect(if (selectedFilter == EngineAuditStatus.COMPLETE) null else EngineAuditStatus.COMPLETE) }
                )
                SummaryMetricCard(
                    label = "PARTIAL",
                    count = report.partiallyImplementedCount,
                    accentColor = CinemaGold,
                    isSelected = selectedFilter == EngineAuditStatus.PARTIALLY_IMPLEMENTED,
                    modifier = Modifier.weight(1f),
                    onClick = { onFilterSelect(if (selectedFilter == EngineAuditStatus.PARTIALLY_IMPLEMENTED) null else EngineAuditStatus.PARTIALLY_IMPLEMENTED) }
                )
                SummaryMetricCard(
                    label = "API NEEDED",
                    count = report.apiNotConfiguredCount,
                    accentColor = AdyaNeonOrange,
                    isSelected = selectedFilter == EngineAuditStatus.API_NOT_CONFIGURED,
                    modifier = Modifier.weight(1f),
                    onClick = { onFilterSelect(if (selectedFilter == EngineAuditStatus.API_NOT_CONFIGURED) null else EngineAuditStatus.API_NOT_CONFIGURED) }
                )
                SummaryMetricCard(
                    label = "NOT IMPL",
                    count = report.notImplementedCount,
                    accentColor = CrimsonRed,
                    isSelected = selectedFilter == EngineAuditStatus.NOT_IMPLEMENTED,
                    modifier = Modifier.weight(1f),
                    onClick = { onFilterSelect(if (selectedFilter == EngineAuditStatus.NOT_IMPLEMENTED) null else EngineAuditStatus.NOT_IMPLEMENTED) }
                )
            }
        }
    }
}

@Composable
private fun SummaryMetricCard(
    label: String,
    count: Int,
    accentColor: Color,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = if (isSelected) accentColor.copy(alpha = 0.2f) else StudioSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (isSelected) accentColor else CharcoalBorder),
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                color = accentColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = label,
                color = TextSecondary,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun StatusFilterPill(
    label: String,
    isSelected: Boolean,
    color: Color,
    onClick: () -> Unit
) {
    Surface(
        color = if (isSelected) color.copy(alpha = 0.2f) else StudioSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (isSelected) color else CharcoalBorder),
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (isSelected) color else TextSecondary,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

private fun copyAuditToClipboard(context: Context, report: EngineDiagnosticReport) {
    val sb = StringBuilder()
    sb.append("# 20 CINEMA ENGINES AUDIT DASHBOARD REPORT\n")
    sb.append("Timestamp: ${java.util.Date(report.timestamp)}\n")
    sb.append("Health: ${report.overallHealthPercent}% | Complete: ${report.completeCount}/20 | Partial: ${report.partiallyImplementedCount} | API Needed: ${report.apiNotConfiguredCount}\n\n")
    sb.append("| # | Engine Name | Category | Implementation Status | API Connectivity | Data Storage | Missing Features |\n")
    sb.append("|---|---|---|---|---|---|---|\n")

    report.engineItems.forEach { item ->
        val missingStr = if (item.missingFeatures.isEmpty()) "None" else item.missingFeatures.joinToString("; ")
        sb.append("| ${String.format(Locale.US, "%02d", item.engineNumber)} | ${item.name} | ${item.category} | ${item.implementationStatus.label} | ${item.apiStatus} | ${item.dataStorageStatus} | $missingStr |\n")
    }

    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("Engine Audit Report", sb.toString())
    clipboard.setPrimaryClip(clip)

    Toast.makeText(context, "Audit report copied to clipboard!", Toast.LENGTH_SHORT).show()
}
