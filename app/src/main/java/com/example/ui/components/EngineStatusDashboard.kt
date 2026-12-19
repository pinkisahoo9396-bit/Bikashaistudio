package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.engines.EngineController
import com.example.model.CinemaEnginesStatusSummary
import com.example.model.EngineStatus
import com.example.model.EngineStatusInfo
import com.example.ui.EngineStatusViewModel
import com.example.ui.EngineTelemetryLogEntry
import com.example.ui.EngineTelemetryViewModel
import com.example.ui.theme.AdyaNeonOrange
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import com.example.ui.theme.RoyalPurple

/**
 * EngineStatusDashboard
 *
 * Stateful Jetpack Compose dashboard connected directly to [EngineStatusViewModel]
 * and [EngineTelemetryViewModel] to display live state, health score, execution latency,
 * active uptime, detailed last-10 log entries, and API/storage availability of all 20
 * independent engines in the ADYA Supreme Cinema Engine.
 */
@Composable
fun EngineStatusDashboard(
    viewModel: EngineStatusViewModel = viewModel(),
    telemetryViewModel: EngineTelemetryViewModel = viewModel(),
    engineController: EngineController? = null,
    projectId: String = "proj-mayaavi-01",
    onOpenEngine: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val effectiveController = engineController ?: viewModel.getEngineController()
    LaunchedEffect(engineController, effectiveController) {
        if (engineController != null) {
            viewModel.attachEngineController(engineController)
        }
        telemetryViewModel.attachEngineController(effectiveController)
    }

    val engineStates by viewModel.engineStates.collectAsStateWithLifecycle()
    val statusSummary by viewModel.statusSummary.collectAsStateWithLifecycle()
    val isAuditing by viewModel.isAuditing.collectAsStateWithLifecycle()
    val isProbingTelemetry by viewModel.isProbingTelemetry.collectAsStateWithLifecycle()
    val selectedStatusFilter by viewModel.selectedStatusFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val expandedEngineNumber by viewModel.expandedEngineNumber.collectAsStateWithLifecycle()
    val engineLogsMap by telemetryViewModel.engineLogsMap.collectAsStateWithLifecycle()
    val expandedLogEngines by telemetryViewModel.expandedLogEngines.collectAsStateWithLifecycle()

    val filteredEngines = remember(engineStates, selectedStatusFilter, searchQuery) {
        viewModel.getFilteredEngineStates()
    }

    EngineStatusDashboardContent(
        allEngines = engineStates,
        filteredEngines = filteredEngines,
        summary = statusSummary,
        isAuditing = isAuditing,
        isProbingTelemetry = isProbingTelemetry,
        selectedStatusFilter = selectedStatusFilter,
        searchQuery = searchQuery,
        expandedEngineNumber = expandedEngineNumber,
        engineLogsMap = engineLogsMap,
        expandedLogEngines = expandedLogEngines,
        onRefreshAudit = {
            viewModel.runAudit(projectId)
            telemetryViewModel.refreshAllEngineLogs()
        },
        onProbeTelemetry = { viewModel.probeEngineTelemetry() },
        onSelectStatusFilter = { viewModel.setEngineStatusFilter(it) },
        onSearchQueryChange = { viewModel.setSearchQuery(it) },
        onToggleExpand = { viewModel.toggleExpand(it) },
        onToggleDetailedLogs = { telemetryViewModel.toggleDetailedLogs(it) },
        onRefreshEngineLogs = { telemetryViewModel.refreshEngineLogs(it) },
        onResetFilters = {
            if (selectedStatusFilter != null) {
                viewModel.setEngineStatusFilter(selectedStatusFilter)
            }
            viewModel.setSearchQuery("")
        },
        onOpenEngine = onOpenEngine,
        modifier = modifier
    )
}

/**
 * Stateless presentation layer for [EngineStatusDashboard], adapting cleanly across
 * Compact (1 column), Medium (2 columns), and Expanded (3 columns) window widths.
 */
@Composable
fun EngineStatusDashboardContent(
    allEngines: List<EngineStatusInfo>,
    filteredEngines: List<EngineStatusInfo>,
    summary: CinemaEnginesStatusSummary?,
    isAuditing: Boolean,
    isProbingTelemetry: Boolean = false,
    selectedStatusFilter: EngineStatus?,
    searchQuery: String,
    expandedEngineNumber: Int?,
    engineLogsMap: Map<Int, List<EngineTelemetryLogEntry>> = emptyMap(),
    expandedLogEngines: Set<Int> = emptySet(),
    onRefreshAudit: () -> Unit,
    onProbeTelemetry: () -> Unit = {},
    onSelectStatusFilter: (EngineStatus?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleExpand: (Int) -> Unit,
    onToggleDetailedLogs: (Int) -> Unit = {},
    onRefreshEngineLogs: (Int) -> Unit = {},
    onResetFilters: () -> Unit,
    onOpenEngine: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .testTag("engine_status_dashboard")
    ) {
        val columns = when {
            maxWidth >= 900.dp -> 3
            maxWidth >= 600.dp -> 2
            else -> 1
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier
                .fillMaxSize()
                .testTag("engine_status_grid"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. System Health & Availability Command Banner
            item(key = "health_header", span = { GridItemSpan(maxLineSpan) }) {
                EngineSystemHealthBanner(
                    allEngines = allEngines,
                    summary = summary,
                    isAuditing = isAuditing,
                    isProbingTelemetry = isProbingTelemetry,
                    onRefreshAudit = onRefreshAudit,
                    onProbeTelemetry = onProbeTelemetry
                )
            }

            // 2. Compact 20-Engine Availability Matrix
            if (allEngines.isNotEmpty()) {
                item(key = "availability_matrix", span = { GridItemSpan(maxLineSpan) }) {
                    EngineAvailabilityMatrix(
                        engines = allEngines,
                        expandedEngineNumber = expandedEngineNumber,
                        onSelectEngineTile = onToggleExpand
                    )
                }
            }

            // 3. Search & Availability Filter Bar
            item(key = "filter_controls", span = { GridItemSpan(maxLineSpan) }) {
                EngineStatusFilterControls(
                    allEngines = allEngines,
                    selectedStatusFilter = selectedStatusFilter,
                    searchQuery = searchQuery,
                    onSelectStatusFilter = onSelectStatusFilter,
                    onSearchQueryChange = onSearchQueryChange
                )
            }

            // 4. Engine Cards / Loading / Empty State
            when {
                allEngines.isEmpty() && isAuditing -> {
                    item(key = "loading_state", span = { GridItemSpan(maxLineSpan) }) {
                        EngineStatusLoadingCard()
                    }
                }
                filteredEngines.isEmpty() -> {
                    item(key = "empty_state", span = { GridItemSpan(maxLineSpan) }) {
                        EngineStatusEmptyCard(onResetFilters = onResetFilters)
                    }
                }
                else -> {
                    items(
                        items = filteredEngines,
                        key = { it.engineNumber }
                    ) { engine ->
                        EngineStatusCard(
                            engine = engine,
                            isExpanded = expandedEngineNumber == engine.engineNumber,
                            onToggleExpand = { onToggleExpand(engine.engineNumber) },
                            detailedLogs = engineLogsMap[engine.engineNumber].orEmpty(),
                            isDetailedLogsExpanded = engine.engineNumber in expandedLogEngines,
                            onToggleDetailedLogs = { onToggleDetailedLogs(engine.engineNumber) },
                            onRefreshLogs = { onRefreshEngineLogs(engine.engineNumber) },
                            onOpenEngine = onOpenEngine
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EngineSystemHealthBanner(
    allEngines: List<EngineStatusInfo>,
    summary: CinemaEnginesStatusSummary?,
    isAuditing: Boolean,
    isProbingTelemetry: Boolean,
    onRefreshAudit: () -> Unit,
    onProbeTelemetry: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val totalEngines = summary?.totalEngines ?: allEngines.size.coerceAtLeast(20)
    val healthPercent = summary?.healthPercent ?: 0
    val availableCount = (summary?.completeCount ?: allEngines.count { it.status == EngineStatus.COMPLETE }) +
        (summary?.partiallyImplementedCount ?: allEngines.count { it.status == EngineStatus.PARTIALLY_IMPLEMENTED })
    val runningCount = allEngines.count { it.isRunning }

    val gaugeColor = when {
        healthPercent >= 80 -> NeonEmerald
        healthPercent >= 55 -> NeonGold
        healthPercent >= 35 -> AdyaNeonOrange
        else -> CrimsonRed
    }
    val animatedSweep by animateFloatAsState(
        targetValue = (healthPercent / 100f).coerceIn(0f, 1f) * 270f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "system_health_sweep"
    )

    Surface(
        color = colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(NeonGold.copy(alpha = 0.55f), CyberCyan.copy(alpha = 0.45f))
            )
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("engine_status_health_banner")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Radial Health Arc Gauge
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(76.dp)
                        .testTag("engine_status_health_gauge")
                ) {
                    val trackColor = colorScheme.surfaceVariant
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 7.dp.toPx()
                        val inset = strokePx / 2f
                        val arcSize = Size(size.width - strokePx, size.height - strokePx)
                        val topLeft = Offset(inset, inset)
                        drawArc(
                            color = trackColor,
                            startAngle = 135f,
                            sweepAngle = 270f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = gaugeColor,
                            startAngle = 135f,
                            sweepAngle = animatedSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$healthPercent%",
                            color = gaugeColor,
                            fontSize = 18.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = stringResource(R.string.engine_status_dashboard_health_label),
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = NeonGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.engine_status_dashboard_kicker),
                            color = NeonGold,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        )
                    }
                    Text(
                        text = stringResource(R.string.engine_status_dashboard_title),
                        color = colorScheme.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "$availableCount/$totalEngines Engines Operational • " +
                            if (runningCount > 0) "$runningCount Running Live" else stringResource(R.string.engine_status_dashboard_subtitle),
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }

            // Segmented Availability Bar across all 20 engines
            if (summary != null && summary.totalEngines > 0) {
                val trackColor = colorScheme.surfaceVariant
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                ) {
                    drawRoundRect(
                        color = trackColor,
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    val segments = listOf(
                        summary.completeCount to NeonEmerald,
                        summary.partiallyImplementedCount to CinemaGold,
                        summary.apiNotConfiguredCount to AdyaNeonOrange,
                        summary.uiOnlyCount to RoyalPurple,
                        (summary.notImplementedCount + summary.failedTestCount) to CrimsonRed
                    )
                    var startX = 0f
                    segments.forEach { (count, segColor) ->
                        if (count > 0) {
                            val segWidth = (count.toFloat() / summary.totalEngines.toFloat()) * size.width
                            drawRect(
                                color = segColor,
                                topLeft = Offset(startX, 0f),
                                size = Size(segWidth, size.height)
                            )
                            startX += segWidth
                        }
                    }
                }
            }

            // KPI Summary Strip + Refresh Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HealthKpiPill(
                    label = "READY",
                    value = "${summary?.completeCount ?: 0}",
                    accent = NeonEmerald,
                    modifier = Modifier.weight(1f)
                )
                HealthKpiPill(
                    label = "PARTIAL",
                    value = "${summary?.partiallyImplementedCount ?: 0}",
                    accent = CinemaGold,
                    modifier = Modifier.weight(1f)
                )
                HealthKpiPill(
                    label = "API REQ",
                    value = "${summary?.apiNotConfiguredCount ?: 0}",
                    accent = AdyaNeonOrange,
                    modifier = Modifier.weight(1f)
                )
                HealthKpiPill(
                    label = "ACTIVE",
                    value = "$runningCount",
                    accent = CyberCyan,
                    modifier = Modifier.weight(1f)
                )
            }

            // Live System Telemetry Rollup (Avg Latency & Active Uptime across 20 engines)
            val measuredAvgLatency = summary?.averageLatencyMs
                ?: allEngines.mapNotNull { it.averageLatencyMs ?: it.latencyMs?.toDouble() }
                    .takeIf { it.isNotEmpty() }
                    ?.average()
            val activeUptimeCount = summary?.activeUptimeEngines
                ?: allEngines.count { it.initializedAtEpochMs != null && it.uptimePercent != null }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("engine_status_telemetry_summary"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = CyberCyan.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.75.dp, CyberCyan.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("engine_status_avg_latency_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.engine_status_dashboard_avg_latency_label),
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = formatEngineAverageLatency(measuredAvgLatency),
                                color = CyberCyan,
                                fontSize = 13.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                Surface(
                    color = NeonEmerald.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.75.dp, NeonEmerald.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("engine_status_uptime_summary_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = NeonEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.engine_status_dashboard_active_uptime_label),
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "$activeUptimeCount/$totalEngines Active",
                                color = NeonEmerald,
                                fontSize = 13.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }

            // System-wide Health Alert Indicator (Green nominal -> Red when uptime < 99.9% or latency > 500ms)
            SystemHealthAlertIndicator(allEngines = allEngines)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onRefreshAudit,
                    enabled = !isAuditing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("engine_status_refresh_btn")
                ) {
                    Icon(
                        imageVector = if (isAuditing) Icons.Default.HourglassTop else Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isAuditing) {
                            stringResource(R.string.engine_status_dashboard_auditing)
                        } else {
                            stringResource(R.string.engine_status_dashboard_refresh)
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                OutlinedButton(
                    onClick = onProbeTelemetry,
                    enabled = !isProbingTelemetry,
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberCyan),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("engine_status_probe_telemetry_btn")
                ) {
                    Icon(
                        imageVector = if (isProbingTelemetry) Icons.Default.HourglassTop else Icons.Default.Speed,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isProbingTelemetry) {
                            stringResource(R.string.engine_status_dashboard_probing)
                        } else {
                            stringResource(R.string.engine_status_dashboard_probe_telemetry)
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun HealthKpiPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                color = accent,
                fontSize = 15.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black
            )
            Text(
                text = label,
                color = colorScheme.onSurfaceVariant,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp
            )
        }
    }
}

@Composable
private fun EngineAvailabilityMatrix(
    engines: List<EngineStatusInfo>,
    expandedEngineNumber: Int?,
    onSelectEngineTile: (Int) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("engine_status_matrix")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.engine_status_dashboard_matrix_title),
                    color = colorScheme.onSurface,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp
                )
                Text(
                    text = stringResource(R.string.engine_status_dashboard_matrix_hint),
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 10.sp
                )
            }

            // 4 rows x 5 columns for all 20 independent engines
            val rows = remember(engines) { engines.chunked(5) }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rows.forEach { rowEngines ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowEngines.forEach { engine ->
                            val healthAlert = engine.evaluateHealthAlert()
                            val accent = if (healthAlert.isAlert) CrimsonRed else engine.status.accentColor()
                            val isSelected = expandedEngineNumber == engine.engineNumber
                            Surface(
                                color = if (isSelected) accent.copy(alpha = 0.28f) else accent.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    width = if (isSelected || engine.isRunning || healthAlert.isAlert) 1.5.dp else 0.75.dp,
                                    color = when {
                                        healthAlert.isAlert -> CrimsonRed
                                        engine.isRunning -> CyberCyan
                                        else -> accent.copy(alpha = 0.6f)
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .semantics {
                                        val alertNote = if (healthAlert.isAlert) " - HEALTH ALERT" else ""
                                        contentDescription = "Engine ${engine.engineNumber} ${engine.name}: ${engine.status.displayName}$alertNote"
                                    }
                                    .clickable(role = Role.Button) { onSelectEngineTile(engine.engineNumber) }
                                    .testTag("engine_matrix_tile_${engine.engineNumber}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = engine.engineNumber.toString().padStart(2, '0'),
                                            color = accent,
                                            fontSize = 12.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Black
                                        )
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 3.dp)
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        healthAlert.isAlert -> CrimsonRed
                                                        engine.isRunning -> CyberCyan
                                                        else -> NeonEmerald
                                                    }
                                                )
                                        )
                                    }
                                }
                            }
                        }
                        repeat((5 - rowEngines.size).coerceAtLeast(0)) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EngineStatusFilterControls(
    allEngines: List<EngineStatusInfo>,
    selectedStatusFilter: EngineStatus?,
    searchQuery: String,
    onSelectStatusFilter: (EngineStatus?) -> Unit,
    onSearchQueryChange: (String) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                Text(
                    text = stringResource(R.string.engine_status_dashboard_search_placeholder),
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier.testTag("engine_status_clear_search_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = stringResource(R.string.engine_status_dashboard_clear_search_desc),
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colorScheme.primary,
                unfocusedBorderColor = colorScheme.outline,
                focusedTextColor = colorScheme.onSurface,
                unfocusedTextColor = colorScheme.onSurface,
                cursorColor = colorScheme.primary
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("engine_status_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusFilterChipItem(
                label = "${stringResource(R.string.engine_status_dashboard_filter_all)} (${allEngines.size})",
                selected = selectedStatusFilter == null,
                accent = NeonGold,
                onClick = {
                    if (selectedStatusFilter != null) {
                        onSelectStatusFilter(selectedStatusFilter)
                    }
                },
                testTag = "engine_status_filter_all"
            )

            EngineStatus.entries.forEach { status ->
                val count = allEngines.count { it.status == status }
                StatusFilterChipItem(
                    label = "${status.displayName} ($count)",
                    selected = selectedStatusFilter == status,
                    accent = status.accentColor(),
                    onClick = { onSelectStatusFilter(status) },
                    testTag = "engine_status_filter_${status.name.lowercase()}"
                )
            }
        }
    }
}

@Composable
private fun StatusFilterChipItem(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = if (selected) accent.copy(alpha = 0.22f) else colorScheme.surfaceVariant,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (selected) accent else colorScheme.outline),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                color = if (selected) accent else colorScheme.onSurface,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Black else FontWeight.Medium
            )
        }
    }
}
