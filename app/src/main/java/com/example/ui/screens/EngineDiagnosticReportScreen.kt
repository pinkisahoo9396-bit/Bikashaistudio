package com.example.ui.screens

import java.util.Locale
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import com.example.diagnostic.EngineAuditStatus
import com.example.diagnostic.EngineDiagnosticItem
import com.example.diagnostic.EngineDiagnosticReport
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*
import androidx.compose.material.icons.automirrored.filled.ArrowForward

/**
 * EngineDiagnosticReportScreen
 *
 * Dedicated Diagnostic Report Module that iterates through the 20 required cinematic
 * engines, inspects physical implementation, UI screens, Room database DAOs, API connectivity,
 * and data persistence, and renders an interactive summary table in the UI marking missing
 * features as 'NOT IMPLEMENTED'.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EngineDiagnosticReportScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val diagnosticReport by viewModel.diagnosticReport.collectAsState()
    val isRunning by viewModel.isDiagnosticRunning.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DeepCharcoal,
        topBar = {
            TopAppBar(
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
                                "20 CINEMA ENGINES DIAGNOSTIC",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = TextPrimary
                            )
                            Text(
                                "Automated Architectural & Implementation Audit",
                                fontSize = 10.sp,
                                color = TextSecondary
                            )
                        }
                    }
                },
                actions = {
                    // Export summary to clipboard
                    IconButton(
                        onClick = {
                            diagnosticReport?.let { report ->
                                copyReportToClipboard(context, report)
                            }
                        },
                        modifier = Modifier.testTag("export_diagnostic_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Copy Report", tint = CyberCyan)
                    }

                    // Refresh / Re-run diagnostic
                    Button(
                        onClick = { viewModel.runEngineDiagnostics() },
                        enabled = !isRunning,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRunning) StudioSurfaceVariant else NeonGold,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("rerun_diagnostic_btn")
                    ) {
                        Icon(
                            if (isRunning) Icons.Default.HourglassTop else Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (isRunning) "Auditing..." else "Run Diagnostic",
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
        EngineDiagnosticReportContent(
            viewModel = viewModel,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        )
    }
}

/**
 * Reusable diagnostic summary table content composable.
 */
@Composable
fun EngineDiagnosticReportContent(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val diagnosticReport by viewModel.diagnosticReport.collectAsState()
    val isRunning by viewModel.isDiagnosticRunning.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf<EngineAuditStatus?>(null) }
    var expandedEngineNumber by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) {
        if (diagnosticReport == null) {
            viewModel.runEngineDiagnostics()
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
            item { Spacer(Modifier.height(4.dp)) }

            // 1. HIGH-LEVEL KPI METRICS BANNER
            item {
                diagnosticReport?.let { report ->
                    DiagnosticSummaryCards(
                        report = report,
                        selectedFilter = selectedFilter,
                        onFilterSelect = { selectedFilter = it }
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
                            Text("Auditing all 20 cinema engines across database, UI, and APIs...", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }

            // 2. SEARCH & FILTER ROW
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Search field
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("diagnostic_search_input"),
                        placeholder = { Text("Search by engine name, category, or feature...", fontSize = 12.sp, color = TextMuted) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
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

                    // Quick filter chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterPill(
                            label = "ALL (20)",
                            isSelected = selectedFilter == null,
                            color = NeonGold,
                            onClick = { selectedFilter = null }
                        )
                        FilterPill(
                            label = "COMPLETE (${diagnosticReport?.completeCount ?: 0})",
                            isSelected = selectedFilter == EngineAuditStatus.COMPLETE,
                            color = NeonEmerald,
                            onClick = { selectedFilter = EngineAuditStatus.COMPLETE }
                        )
                        FilterPill(
                            label = "PARTIAL (${diagnosticReport?.partiallyImplementedCount ?: 0})",
                            isSelected = selectedFilter == EngineAuditStatus.PARTIALLY_IMPLEMENTED,
                            color = CinemaGold,
                            onClick = { selectedFilter = EngineAuditStatus.PARTIALLY_IMPLEMENTED }
                        )
                        FilterPill(
                            label = "API NEEDED (${diagnosticReport?.apiNotConfiguredCount ?: 0})",
                            isSelected = selectedFilter == EngineAuditStatus.API_NOT_CONFIGURED,
                            color = AdyaNeonOrange,
                            onClick = { selectedFilter = EngineAuditStatus.API_NOT_CONFIGURED }
                        )
                        FilterPill(
                            label = "NOT IMPLEMENTED (${diagnosticReport?.notImplementedCount ?: 0})",
                            isSelected = selectedFilter == EngineAuditStatus.NOT_IMPLEMENTED,
                            color = CrimsonRed,
                            onClick = { selectedFilter = EngineAuditStatus.NOT_IMPLEMENTED }
                        )
                    }
                }
            }

            // 3. TABLE HEADER ROW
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
                        Text("#", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp))
                        Text("ENGINE & CATEGORY", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("STATUS", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(130.dp))
                        Text("ACTION", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(60.dp))
                    }
                }
            }

            // 4. SUMMARY TABLE ROWS (ALL 20 ENGINES)
            val filteredItems = (diagnosticReport?.engineItems ?: emptyList()).filter { item ->
                val matchesFilter = selectedFilter == null || item.implementationStatus == selectedFilter
                val matchesSearch = searchQuery.isBlank() ||
                    item.name.contains(searchQuery, ignoreCase = true) ||
                    item.category.contains(searchQuery, ignoreCase = true) ||
                    item.missingFeatures.any { it.contains(searchQuery, ignoreCase = true) } ||
                    item.implementedFeatures.any { it.contains(searchQuery, ignoreCase = true) }
                matchesFilter && matchesSearch
            }

            if (filteredItems.isEmpty()) {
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
                            Text("No cinematic engines match your selected filter.", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            } else {
                items(filteredItems, key = { it.engineNumber }) { engineItem ->
                    val isExpanded = expandedEngineNumber == engineItem.engineNumber
                    EngineDiagnosticRowCard(
                        item = engineItem,
                        isExpanded = isExpanded,
                        onToggleExpand = {
                            expandedEngineNumber = if (isExpanded) null else engineItem.engineNumber
                        },
                        onNavigate = { target ->
                            if (target != null) {
                                viewModel.navigateTo(target)
                            } else {
                                viewModel.navigateToEngine(engineItem.engineNumber)
                            }
                        }
                    )
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

/**
 * Metric cards summarizing counts of complete, partial, missing, and unconfigured engines.
 */
@Composable
private fun DiagnosticSummaryCards(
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
                    Text("ENGINE ARCHITECTURE HEALTH", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${report.overallHealthPercent}% Production Ready",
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
                        "20 / 20 ENGINES AUDITED",
                        color = NeonGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // 4 Mini Status Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusMiniCard(
                    label = "COMPLETE",
                    count = report.completeCount,
                    accentColor = NeonEmerald,
                    isSelected = selectedFilter == EngineAuditStatus.COMPLETE,
                    modifier = Modifier.weight(1f),
                    onClick = { onFilterSelect(if (selectedFilter == EngineAuditStatus.COMPLETE) null else EngineAuditStatus.COMPLETE) }
                )
                StatusMiniCard(
                    label = "PARTIAL",
                    count = report.partiallyImplementedCount,
                    accentColor = CinemaGold,
                    isSelected = selectedFilter == EngineAuditStatus.PARTIALLY_IMPLEMENTED,
                    modifier = Modifier.weight(1f),
                    onClick = { onFilterSelect(if (selectedFilter == EngineAuditStatus.PARTIALLY_IMPLEMENTED) null else EngineAuditStatus.PARTIALLY_IMPLEMENTED) }
                )
                StatusMiniCard(
                    label = "AUTH NEEDED",
                    count = report.apiNotConfiguredCount,
                    accentColor = AdyaNeonOrange,
                    isSelected = selectedFilter == EngineAuditStatus.API_NOT_CONFIGURED,
                    modifier = Modifier.weight(1f),
                    onClick = { onFilterSelect(if (selectedFilter == EngineAuditStatus.API_NOT_CONFIGURED) null else EngineAuditStatus.API_NOT_CONFIGURED) }
                )
                StatusMiniCard(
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
private fun StatusMiniCard(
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

/**
 * Individual Table Row Card rendering engine diagnostic data.
 */
@Composable
private fun EngineDiagnosticRowCard(
    item: EngineDiagnosticItem,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onNavigate: (AppScreen?) -> Unit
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
            // Main Summary Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Engine Number Badge
                Surface(
                    color = ObsidianBlack,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, CharcoalBorder),
                    modifier = Modifier.width(28.dp).height(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = String.format(Locale.US, "%02d", item.engineNumber),
                            color = statusColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                // Engine Name & Category
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = item.category,
                        color = TextSecondary,
                        fontSize = 9.sp
                    )
                }

                Spacer(Modifier.width(6.dp))

                // Implementation Status Badge
                Surface(
                    color = statusColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f)),
                    modifier = Modifier.width(130.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = when (item.implementationStatus) {
                                EngineAuditStatus.COMPLETE -> Icons.Default.CheckCircle
                                EngineAuditStatus.PARTIALLY_IMPLEMENTED -> Icons.Default.Tune
                                EngineAuditStatus.API_NOT_CONFIGURED -> Icons.Default.Key
                                EngineAuditStatus.NOT_IMPLEMENTED -> Icons.Default.Cancel
                                else -> Icons.Default.Info
                            },
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = item.implementationStatus.label,
                            color = statusColor,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                Spacer(Modifier.width(6.dp))

                // Action / Expand Chevron
                IconButton(
                    onClick = onToggleExpand,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Expand details",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Expanded Architectural Detail Section
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianBlack.copy(alpha = 0.6f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = CharcoalBorder)

                    // 1. Subsystem Verification Checklist
                    Text("SUBSYSTEM VERIFICATION:", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SubsystemCheckRow("UI Layer", item.uiStatus, item.uiStatus.startsWith("COMPLETE"))
                        SubsystemCheckRow("Database / DAO", item.backendStatus, item.backendStatus.startsWith("COMPLETE"))
                        SubsystemCheckRow("API Connectivity", item.apiStatus, !item.apiStatus.contains("NOT CONFIGURED"))
                        SubsystemCheckRow("Data Persistence", item.dataStorageStatus, item.dataStorageStatus.startsWith("PERSISTED"))
                        SubsystemCheckRow("Quality Tests", item.testStatus, item.testStatus.startsWith("PASSED"))
                    }

                    // 2. CRITICAL: MISSING FEATURES SECTION (MARKED AS NOT IMPLEMENTED)
                    if (item.missingFeatures.isNotEmpty()) {
                        Text(
                            "MISSING FUNCTIONALITY (MARKED AS NOT IMPLEMENTED):",
                            color = CrimsonRed,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            item.missingFeatures.forEach { missingFeature ->
                                Surface(
                                    color = CrimsonRed.copy(alpha = 0.10f),
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.35f)),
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

                    // 3. Implemented Capabilities
                    if (item.implementedFeatures.isNotEmpty()) {
                        Text("ACTIVE CAPABILITIES:", color = NeonEmerald, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            item.implementedFeatures.forEach { feat ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(11.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(feat, color = TextSecondary, fontSize = 9.sp)
                                }
                            }
                        }
                    }

                    // 4. Direct Action Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = { onNavigate(item.targetScreen) },
                            colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("Open Engine Studio", color = NeonGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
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
private fun SubsystemCheckRow(title: String, detail: String, isOk: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isOk) Icons.Default.CheckCircle else Icons.Default.Warning,
            contentDescription = null,
            tint = if (isOk) NeonEmerald else AdyaNeonOrange,
            modifier = Modifier.size(11.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "$title: ",
            color = TextPrimary,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = detail,
            color = if (isOk) TextSecondary else AdyaNeonOrange,
            fontSize = 9.5.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun FilterPill(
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

/**
 * Copies a formatted Markdown audit table of all 20 engines to the system clipboard.
 */
private fun copyReportToClipboard(context: Context, report: EngineDiagnosticReport) {
    val sb = StringBuilder()
    sb.append("# BIKASH AI STUDIO - 20 ENGINES DIAGNOSTIC REPORT\n")
    sb.append("Generated: ${java.util.Date(report.timestamp)}\n")
    sb.append("Overall Health: ${report.overallHealthPercent}% | Complete: ${report.completeCount}/20 | Partial: ${report.partiallyImplementedCount} | API Needed: ${report.apiNotConfiguredCount}\n\n")
    sb.append("| # | Engine Name | Category | Status | Missing Features |\n")
    sb.append("|---|---|---|---|---|\n")

    report.engineItems.forEach { item ->
        val missingStr = if (item.missingFeatures.isEmpty()) "None" else item.missingFeatures.joinToString("; ")
        sb.append("| ${String.format(Locale.US, "%02d", item.engineNumber)} | ${item.name} | ${item.category} | ${item.implementationStatus.label} | $missingStr |\n")
    }

    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("Engine Diagnostic Report", sb.toString())
    clipboard.setPrimaryClip(clip)

    Toast.makeText(context, "Diagnostic report copied to clipboard!", Toast.LENGTH_SHORT).show()
}
