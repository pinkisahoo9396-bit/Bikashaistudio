package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engines.AlertSeverity
import com.example.engines.AlertingUiState
import com.example.engines.CinemaEngineDomain
import com.example.engines.CinematicEngineType
import com.example.engines.EngineAlertThresholds
import com.example.engines.EngineController
import com.example.engines.EngineLifecycleTelemetryEvent
import com.example.engines.EnginePerformanceAlert
import com.example.engines.EnginePerformanceMetric
import com.example.engines.EngineState
import com.example.engines.EngineTelemetrySummary
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

enum class TelemetryChartFilter(val label: String) {
    BOTH("Memory & Latency"),
    MEMORY_ONLY("Heap Memory (MB)"),
    EXECUTION_ONLY("Execution Time (ms)")
}

/**
 * Aggregated per-engine telemetry snapshot computed from [EnginePerformanceMetric] entries.
 */
data class EngineTelemetrySnapshot(
    val engineNumber: Int,
    val engineName: String,
    val pipelinePhase: String,
    val domain: CinemaEngineDomain,
    val latestExecutionMs: Long,
    val averageExecutionMs: Double,
    val latestMemoryMb: Double,
    val peakMemoryMb: Double,
    val lastMemoryDeltaMb: Double,
    val sampleCount: Int,
    val currentState: EngineState,
    val lastTaskName: String?,
    val lastUpdatedMs: Long?
)

/**
 * EngineTelemetryDashboardScreen
 *
 * Native Jetpack Compose telemetry dashboard visualizing real-time performance metrics
 * captured in EngineTelemetry.kt across all 20 cinematic engines:
 * - Real-time JVM/ART heap memory usage area/line chart + per-engine memory bar breakdown
 * - Per-engine execution latency bar chart with average threshold indicator
 * - Interactive engine selection inspector, phase filters, and lifecycle transition stream
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EngineTelemetryDashboardScreen(
    engineController: EngineController,
    modifier: Modifier = Modifier,
    viewModel: CinemaStudioViewModel? = null,
    onNavigateBack: (() -> Unit)? = null,
    onNavigateToEngine: ((Int) -> Unit)? = null
) {
    val scope = rememberCoroutineScope()
    val summary by engineController.telemetrySummaryFlow.collectAsState()
    val metrics by engineController.telemetryMetricsFlow.collectAsState()
    val lifecycleEvents by engineController.telemetryLifecycleEventsFlow.collectAsState()
    val isPipelineRunning by engineController.isPipelineRunning.collectAsState()
    val pipelineProgress by engineController.pipelineProgressPercent.collectAsState()
    val ecosystemSummary by engineController.studioStateFlow.collectAsState()
    val alertUiState by engineController.alertUiState.collectAsState()

    var chartFilter by remember { mutableStateOf(TelemetryChartFilter.BOTH) }
    var selectedPhase by remember { mutableStateOf("All") }
    var selectedEngineNumber by remember { mutableStateOf<Int?>(null) }

    val phases = remember { listOf("All", "Pre-Production", "Production", "Post-Production", "Mastering", "System") }

    val engineSnapshots = remember(metrics, ecosystemSummary, selectedPhase) {
        buildEngineSnapshots(engineController, metrics)
            .filter { selectedPhase == "All" || it.pipelinePhase.equals(selectedPhase, ignoreCase = true) }
    }

    val selectedSnapshot = remember(engineSnapshots, selectedEngineNumber) {
        engineSnapshots.find { it.engineNumber == selectedEngineNumber }
            ?: engineSnapshots.maxByOrNull { it.latestExecutionMs }
    }

    val triggerSweep: () -> Unit = {
        if (viewModel != null) {
            viewModel.runEngineTelemetrySweep()
        } else {
            scope.launch(Dispatchers.Default) {
                engineController.initializeEngine()
                engineController.startPipeline("telemetry_realtime_benchmark")
            }
        }
    }

    val triggerSingleBenchmark: (Int) -> Unit = { engineNum ->
        if (viewModel != null) {
            viewModel.runSingleEngineTelemetryBenchmark(engineNum)
        } else {
            scope.launch(Dispatchers.Default) {
                engineController.executeEngineTask(engineNum, "benchmark_engine_$engineNum")
            }
        }
    }

    BackHandler {
        when {
            onNavigateBack != null -> onNavigateBack()
            viewModel != null -> viewModel.navigateTo(AppScreen.DASHBOARD)
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("engine_telemetry_dashboard_screen"),
        containerColor = DeepCharcoal,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "ENGINE TELEMETRY",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = TextPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isPipelineRunning) CyberCyan.copy(alpha = 0.18f) else NeonEmerald.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, if (isPipelineRunning) CyberCyan else NeonEmerald)
                            ) {
                                Text(
                                    text = if (isPipelineRunning) "STREAMING $pipelineProgress%" else "LIVE TELEMETRY",
                                    color = if (isPipelineRunning) CyberCyan else NeonEmerald,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Real-time heap memory & execution latency (20 Engines)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            when {
                                onNavigateBack != null -> onNavigateBack()
                                viewModel != null -> viewModel.navigateTo(AppScreen.DASHBOARD)
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("telemetry_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Studio Dashboard",
                            tint = NeonGold
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = triggerSweep,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("telemetry_run_sweep_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Run 20-Engine Sweep",
                            tint = NeonEmerald
                        )
                    }
                    IconButton(
                        onClick = {
                            if (viewModel != null) viewModel.clearEngineTelemetry()
                            else {
                                engineController.clearTelemetry()
                                engineController.alertingSystem.clearAlerts()
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("telemetry_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Clear Telemetry",
                            tint = TextSecondary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBlack)
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val isWideLayout = maxWidth >= 760.dp

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1040.dp)
                    .testTag("telemetry_lazy_column"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 0. Live Visual Threshold Notification Banner (AlertingSystem)
                item {
                    AnimatedVisibility(visible = alertUiState.latestBannerAlert != null) {
                        alertUiState.latestBannerAlert?.let { bannerAlert ->
                            TelemetryAlertBannerCard(
                                alert = bannerAlert,
                                unacknowledgedCount = alertUiState.unacknowledgedCount,
                                onAcknowledge = {
                                    if (viewModel != null) viewModel.acknowledgeEngineAlert(bannerAlert.id)
                                    else engineController.alertingSystem.acknowledgeAlert(bannerAlert.id)
                                },
                                onDismiss = {
                                    if (viewModel != null) viewModel.dismissEngineAlertBanner()
                                    else engineController.alertingSystem.dismissBannerAlert()
                                }
                            )
                        }
                    }
                }

                // 1. Summary KPI Tiles
                item {
                    TelemetryKpiSummaryGrid(
                        summary = summary,
                        controllerState = ecosystemSummary.controllerState,
                        alertUiState = alertUiState,
                        isWideLayout = isWideLayout
                    )
                }

                // 2. Interactive Controls (Benchmark Actions + Chart Filter + Phase Filter)
                item {
                    TelemetryControlDeck(
                        isPipelineRunning = isPipelineRunning,
                        controllerState = ecosystemSummary.controllerState,
                        chartFilter = chartFilter,
                        selectedPhase = selectedPhase,
                        phases = phases,
                        onRunSweep = triggerSweep,
                        onPause = {
                            if (viewModel != null) viewModel.pauseTelemetryPipeline()
                            else engineController.pausePipeline()
                        },
                        onResume = {
                            if (viewModel != null) viewModel.resumeTelemetryPipeline()
                            else engineController.resumePipeline()
                        },
                        onStop = {
                            if (viewModel != null) viewModel.stopTelemetryPipeline()
                            else engineController.stopPipeline()
                        },
                        onSelectChartFilter = { chartFilter = it },
                        onSelectPhase = { selectedPhase = it }
                    )
                }

                // 2b. AlertingSystem Threshold Monitor & Active Alerts Deck
                item {
                    AlertingMonitorSection(
                        alertUiState = alertUiState,
                        onApplyThresholds = { memMb, latencyMs, critMemMb, critLatMs ->
                            if (viewModel != null) {
                                viewModel.updateEngineAlertThresholds(
                                    memoryThresholdMb = memMb,
                                    latencyThresholdMs = latencyMs,
                                    criticalMemoryThresholdMb = critMemMb,
                                    criticalLatencyThresholdMs = critLatMs
                                )
                            } else {
                                engineController.alertingSystem.updateThresholds(
                                    memoryThresholdMb = memMb,
                                    latencyThresholdMs = latencyMs,
                                    criticalMemoryThresholdMb = critMemMb,
                                    criticalLatencyThresholdMs = critLatMs
                                )
                            }
                        },
                        onToggleMonitoring = { enabled ->
                            if (viewModel != null) viewModel.toggleAlertMonitoring(enabled)
                            else engineController.alertingSystem.setMonitoringEnabled(enabled)
                        },
                        onAcknowledgeAlert = { id ->
                            if (viewModel != null) viewModel.acknowledgeEngineAlert(id)
                            else engineController.alertingSystem.acknowledgeAlert(id)
                        },
                        onAcknowledgeAll = {
                            if (viewModel != null) viewModel.acknowledgeAllEngineAlerts()
                            else engineController.alertingSystem.acknowledgeAllAlerts()
                        },
                        onClearAlerts = {
                            if (viewModel != null) viewModel.clearEngineAlerts()
                            else engineController.alertingSystem.clearAlerts()
                        },
                        onInspectEngine = { selectedEngineNumber = it }
                    )
                }

                // 3. Empty State when no metrics recorded yet
                if (metrics.isEmpty()) {
                    item {
                        EmptyTelemetryCard(onRunSweep = triggerSweep)
                    }
                } else {
                    // 4. Native Compose Telemetry Visualizations (Side-by-side on wide screens)
                    if (isWideLayout && chartFilter == TelemetryChartFilter.BOTH) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                MemoryUsageTelemetryCard(
                                    metrics = metrics,
                                    snapshots = engineSnapshots,
                                    summary = summary,
                                    thresholds = alertUiState.thresholds,
                                    breachedEngines = alertUiState.breachedEngineNumbers,
                                    selectedEngineNumber = selectedSnapshot?.engineNumber,
                                    onSelectEngine = { selectedEngineNumber = it },
                                    modifier = Modifier.weight(1f)
                                )
                                ExecutionTimeTelemetryCard(
                                    snapshots = engineSnapshots,
                                    summary = summary,
                                    thresholds = alertUiState.thresholds,
                                    breachedEngines = alertUiState.breachedEngineNumbers,
                                    selectedEngineNumber = selectedSnapshot?.engineNumber,
                                    onSelectEngine = { selectedEngineNumber = it },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        if (chartFilter == TelemetryChartFilter.BOTH || chartFilter == TelemetryChartFilter.MEMORY_ONLY) {
                            item {
                                MemoryUsageTelemetryCard(
                                    metrics = metrics,
                                    snapshots = engineSnapshots,
                                    summary = summary,
                                    thresholds = alertUiState.thresholds,
                                    breachedEngines = alertUiState.breachedEngineNumbers,
                                    selectedEngineNumber = selectedSnapshot?.engineNumber,
                                    onSelectEngine = { selectedEngineNumber = it }
                                )
                            }
                        }

                        if (chartFilter == TelemetryChartFilter.BOTH || chartFilter == TelemetryChartFilter.EXECUTION_ONLY) {
                            item {
                                ExecutionTimeTelemetryCard(
                                    snapshots = engineSnapshots,
                                    summary = summary,
                                    thresholds = alertUiState.thresholds,
                                    breachedEngines = alertUiState.breachedEngineNumbers,
                                    selectedEngineNumber = selectedSnapshot?.engineNumber,
                                    onSelectEngine = { selectedEngineNumber = it }
                                )
                            }
                        }
                    }
                }

                // 5. Selected Engine Inspector
                selectedSnapshot?.let { snapshot ->
                    item {
                        SelectedEngineInspectorCard(
                            snapshot = snapshot,
                            onBenchmarkEngine = { triggerSingleBenchmark(snapshot.engineNumber) },
                            onOpenEngineWorkspace = onNavigateToEngine?.let { nav ->
                                { nav(snapshot.engineNumber) }
                            } ?: viewModel?.let { vm ->
                                { vm.navigateToEngine(snapshot.engineNumber) }
                            }
                        )
                    }
                }

                // 6. Per-Engine Telemetry Breakdown Cards
                item {
                    Text(
                        text = "PER-ENGINE METRIC MATRIX (${engineSnapshots.size})",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }

                items(engineSnapshots, key = { it.engineNumber }) { snapshot ->
                    EngineTelemetryRowCard(
                        snapshot = snapshot,
                        isSelected = selectedSnapshot?.engineNumber == snapshot.engineNumber,
                        hasActiveAlert = snapshot.engineNumber in alertUiState.breachedEngineNumbers,
                        onSelect = { selectedEngineNumber = snapshot.engineNumber },
                        onBenchmark = { triggerSingleBenchmark(snapshot.engineNumber) }
                    )
                }

                // 7. Recent Lifecycle Events Feed
                item {
                    LifecycleEventStreamCard(events = lifecycleEvents.takeLast(8).reversed())
                }
            }
        }
    }
}

@Composable
private fun TelemetryKpiSummaryGrid(
    summary: EngineTelemetrySummary,
    controllerState: EngineState,
    alertUiState: AlertingUiState,
    isWideLayout: Boolean
) {
    val slowestLabel = summary.slowestEngineNumber?.let { "#$it" } ?: "--"
    val alertAccent = when {
        alertUiState.criticalCount > 0 -> AdyaElectricRed
        alertUiState.unacknowledgedCount > 0 -> AdyaNeonOrange
        else -> NeonEmerald
    }
    val tiles = listOf(
        TelemetryKpiData(
            title = "CURRENT HEAP",
            value = "${formatMb(summary.currentHeapMemoryMb)} MB",
            subtitle = "Limit: ${formatMb(alertUiState.thresholds.memoryThresholdMb)} MB",
            accent = CyberCyan,
            icon = Icons.Default.Memory,
            tag = "kpi_heap_memory"
        ),
        TelemetryKpiData(
            title = "AVG EXECUTION",
            value = "${String.format(Locale.US, "%.1f", summary.averageExecutionTimeMs)} ms",
            subtitle = "Limit: ${alertUiState.thresholds.latencyThresholdMs} ms",
            accent = NeonGold,
            icon = Icons.Default.Speed,
            tag = "kpi_avg_execution"
        ),
        TelemetryKpiData(
            title = "THRESHOLD ALERTS",
            value = "${alertUiState.unacknowledgedCount}",
            subtitle = if (alertUiState.unacknowledgedCount > 0) {
                "${alertUiState.criticalCount} critical • ${alertUiState.warningCount} warn"
            } else {
                "Slowest $slowestLabel (${summary.slowestExecutionTimeMs}ms)"
            },
            accent = alertAccent,
            icon = Icons.Default.WarningAmber,
            tag = "kpi_slowest_engine"
        ),
        TelemetryKpiData(
            title = "MONITORED CORES",
            value = "${summary.activeMonitoredEngines}/20",
            subtitle = "${summary.totalTasksRecorded} tasks • ${controllerState.stateLabel}",
            accent = NeonEmerald,
            icon = Icons.Default.Hub,
            tag = "kpi_monitored_engines"
        )
    )

    if (isWideLayout) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            tiles.forEach { data ->
                TelemetryKpiTile(data = data, modifier = Modifier.weight(1f))
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetryKpiTile(data = tiles[0], modifier = Modifier.weight(1f))
                TelemetryKpiTile(data = tiles[1], modifier = Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetryKpiTile(data = tiles[2], modifier = Modifier.weight(1f))
                TelemetryKpiTile(data = tiles[3], modifier = Modifier.weight(1f))
            }
        }
    }
}

private data class TelemetryKpiData(
    val title: String,
    val value: String,
    val subtitle: String,
    val accent: Color,
    val icon: ImageVector,
    val tag: String
)

@Composable
private fun TelemetryKpiTile(
    data: TelemetryKpiData,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.testTag(data.tag),
        shape = RoundedCornerShape(12.dp),
        color = ObsidianBlack,
        border = BorderStroke(1.dp, CharcoalBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = data.title,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )
                Icon(
                    imageVector = data.icon,
                    contentDescription = null,
                    tint = data.accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = data.value,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                color = data.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = data.subtitle,
                fontSize = 10.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TelemetryControlDeck(
    isPipelineRunning: Boolean,
    controllerState: EngineState,
    chartFilter: TelemetryChartFilter,
    selectedPhase: String,
    phases: List<String>,
    onRunSweep: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onSelectChartFilter: (TelemetryChartFilter) -> Unit,
    onSelectPhase: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianBlack,
        border = BorderStroke(1.dp, CharcoalBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onRunSweep,
                    enabled = !isPipelineRunning,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGold),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("telemetry_run_sweep_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = DeepCharcoal,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPipelineRunning) "Benchmarking..." else "Run 20-Engine Sweep",
                        color = DeepCharcoal,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = if (controllerState is EngineState.Paused) onResume else onPause,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("telemetry_pause_resume_button")
                ) {
                    Icon(
                        imageVector = if (controllerState is EngineState.Paused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = null,
                        tint = CyberCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (controllerState is EngineState.Paused) "Resume" else "Pause",
                        color = CyberCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OutlinedButton(
                    onClick = onStop,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, AdyaElectricRed.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("telemetry_stop_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Stop,
                        contentDescription = null,
                        tint = AdyaElectricRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Stop",
                        color = AdyaElectricRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Chart filter row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetryChartFilter.values().forEach { filter ->
                    val selected = filter == chartFilter
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectChartFilter(filter) },
                        label = { Text(filter.label, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyberCyan.copy(alpha = 0.18f),
                            selectedLabelColor = CyberCyan,
                            containerColor = CharcoalElevated,
                            labelColor = TextSecondary
                        ),
                        border = BorderStroke(1.dp, if (selected) CyberCyan else CharcoalBorder),
                        modifier = Modifier.testTag("chart_filter_${filter.name.lowercase()}")
                    )
                }
            }

            // Pipeline Phase filter row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                phases.forEach { phase ->
                    val isSelected = selectedPhase == phase
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) NeonGold.copy(alpha = 0.18f) else DeepCharcoal,
                        border = BorderStroke(1.dp, if (isSelected) NeonGold else CharcoalBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectPhase(phase) }
                            .testTag("phase_filter_${phase.lowercase()}")
                    ) {
                        Text(
                            text = phase,
                            color = if (isSelected) NeonGold else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyTelemetryCard(onRunSweep: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("telemetry_empty_state"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(1.dp, CharcoalBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = CyberCyan.copy(alpha = 0.14f),
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Timeline,
                        contentDescription = null,
                        tint = CyberCyan,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Text(
                text = "No Telemetry Metrics Recorded Yet",
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Tap Run 20-Engine Sweep to execute all 20 cinema engines and stream live heap memory (MB) and execution time (ms) charts.",
                color = TextSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onRunSweep,
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("empty_state_run_sweep_button")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = DeepCharcoal)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Run 20-Engine Benchmark", color = DeepCharcoal, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Chart 1: Real-Time Memory Usage Area/Line Timeline + Per-Engine Memory Bar Chart
 */
@Composable
private fun MemoryUsageTelemetryCard(
    metrics: List<EnginePerformanceMetric>,
    snapshots: List<EngineTelemetrySnapshot>,
    summary: EngineTelemetrySummary,
    thresholds: EngineAlertThresholds,
    breachedEngines: Set<Int>,
    selectedEngineNumber: Int?,
    onSelectEngine: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val timelineSamples = remember(metrics) { metrics.takeLast(24) }
    val peakHeap = remember(timelineSamples, summary) {
        max(
            max(summary.peakHeapMemoryMb, timelineSamples.maxOfOrNull { it.memoryUsedMb } ?: 1.0),
            1.0
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("memory_telemetry_chart_card"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(1.dp, CharcoalBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "REAL-TIME HEAP MEMORY USAGE (MB)",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Live ART/JVM heap curve + per-engine footprint",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CyberCyan.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "Peak ${formatMb(peakHeap)} MB",
                        color = CyberCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Area/Line Timeline Chart
            val lineProgress by animateFloatAsState(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 550),
                label = "heap_line_anim"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .background(DeepCharcoal, RoundedCornerShape(10.dp))
                    .padding(10.dp)
                    .testTag("memory_telemetry_chart_canvas")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val topPad = 12.dp.toPx()
                    val bottomPad = 12.dp.toPx()
                    val plotH = (h - topPad - bottomPad).coerceAtLeast(1f)

                    // Horizontal reference grid lines
                    val gridEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    for (step in 0..3) {
                        val y = topPad + plotH * (step / 3f)
                        drawLine(
                            color = CharcoalBorder,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = gridEffect
                        )
                    }

                    if (timelineSamples.isNotEmpty()) {
                        val stepX = if (timelineSamples.size > 1) w / (timelineSamples.size - 1) else w / 2f
                        val points = timelineSamples.mapIndexed { idx, sample ->
                            val x = if (timelineSamples.size == 1) w / 2f else idx * stepX
                            val ratio = (sample.memoryUsedMb / peakHeap).toFloat().coerceIn(0f, 1f)
                            val y = topPad + plotH * (1f - ratio * lineProgress)
                            Offset(x, y)
                        }

                        if (points.size >= 2) {
                            val linePath = Path().apply {
                                moveTo(points.first().x, points.first().y)
                                for (i in 1 until points.size) {
                                    val prev = points[i - 1]
                                    val curr = points[i]
                                    val midX = (prev.x + curr.x) / 2f
                                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                                }
                            }
                            val fillPath = Path().apply {
                                addPath(linePath)
                                lineTo(points.last().x, topPad + plotH)
                                lineTo(points.first().x, topPad + plotH)
                                close()
                            }

                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        CyberCyan.copy(alpha = 0.36f),
                                        CyberCyan.copy(alpha = 0.02f)
                                    ),
                                    startY = topPad,
                                    endY = topPad + plotH
                                )
                            )
                            drawPath(
                                path = linePath,
                                color = CyberCyan,
                                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        points.forEachIndexed { idx, pt ->
                            val sample = timelineSamples[idx]
                            val isSelectedNode = sample.engineNumber == selectedEngineNumber
                            drawCircle(
                                color = if (isSelectedNode) NeonGold else CyberCyan,
                                radius = if (isSelectedNode) 5.dp.toPx() else 3.dp.toPx(),
                                center = pt
                            )
                        }
                    }
                }
            }

            // Per-Engine Memory Bars (scrollable across filtered engines)
            val maxEngineMem = remember(snapshots) {
                max(snapshots.maxOfOrNull { it.latestMemoryMb } ?: 1.0, 1.0)
            }
            Text(
                text = "PER-ENGINE MEMORY FOOTPRINT (TAP ENGINE TO INSPECT)",
                color = TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                snapshots.forEach { item ->
                    val isSelected = item.engineNumber == selectedEngineNumber
                    val isBreached = item.engineNumber in breachedEngines ||
                        (item.sampleCount > 0 && item.latestMemoryMb > thresholds.memoryThresholdMb)
                    val barColor = when {
                        isBreached -> AdyaElectricRed
                        item.lastMemoryDeltaMb > 1.5 -> AdyaNeonOrange
                        item.sampleCount == 0 -> CharcoalBorder
                        else -> CyberCyan
                    }
                    val fraction = if (item.sampleCount == 0) 0.08f
                    else (item.latestMemoryMb / maxEngineMem).toFloat().coerceIn(0.12f, 1f)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) CharcoalElevated else Color.Transparent)
                            .clickable { onSelectEngine(item.engineNumber) }
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                            .testTag("memory_bar_engine_${item.engineNumber}")
                    ) {
                        Text(
                            text = if (item.sampleCount > 0) formatMb(item.latestMemoryMb) else "--",
                            color = if (isSelected) NeonGold else TextSecondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height(72.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(fraction)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(barColor, barColor.copy(alpha = 0.45f))
                                        )
                                    )
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "E${item.engineNumber.toString().padStart(2, '0')}",
                            color = if (isSelected) NeonGold else TextPrimary,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Black else FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Chart 2: Execution Time per Engine (ms) Bar Chart with Average Threshold Line
 */
@Composable
private fun ExecutionTimeTelemetryCard(
    snapshots: List<EngineTelemetrySnapshot>,
    summary: EngineTelemetrySummary,
    thresholds: EngineAlertThresholds,
    breachedEngines: Set<Int>,
    selectedEngineNumber: Int?,
    onSelectEngine: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val maxDurationMs = remember(snapshots, thresholds) {
        max(snapshots.maxOfOrNull { it.latestExecutionMs } ?: 1L, 1L).toFloat()
    }
    val barProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 550),
        label = "exec_time_anim"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("execution_time_chart_card"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(1.dp, CharcoalBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "EXECUTION TIME PER ENGINE (ms)",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Avg ${String.format(Locale.US, "%.1f", summary.averageExecutionTimeMs)}ms • Alert limit ${thresholds.latencyThresholdMs}ms",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = NeonGold.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "Max ${maxDurationMs.toLong()} ms",
                        color = NeonGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Average line + Canvas overview across filtered engines
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .background(DeepCharcoal, RoundedCornerShape(10.dp))
                    .padding(10.dp)
                    .testTag("execution_time_chart_canvas")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val bottomPad = 14.dp.toPx()
                    val topPad = 10.dp.toPx()
                    val chartH = (h - bottomPad - topPad).coerceAtLeast(1f)

                    // Grid lines
                    for (step in 0..3) {
                        val y = topPad + chartH * (step / 3f)
                        drawLine(
                            color = CharcoalBorder,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    // Average threshold line
                    if (summary.averageExecutionTimeMs > 0.0 && maxDurationMs > 0f) {
                        val avgRatio = (summary.averageExecutionTimeMs / maxDurationMs).toFloat().coerceIn(0f, 1f)
                        val avgY = topPad + chartH * (1f - avgRatio)
                        drawLine(
                            color = NeonGold,
                            start = Offset(0f, avgY),
                            end = Offset(w, avgY),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    }

                    // Latency threshold alert line if within visible chart scale
                    if (thresholds.latencyThresholdMs <= maxDurationMs && maxDurationMs > 0f) {
                        val limitRatio = (thresholds.latencyThresholdMs / maxDurationMs).coerceIn(0f, 1f)
                        val limitY = topPad + chartH * (1f - limitRatio)
                        drawLine(
                            color = AdyaElectricRed,
                            start = Offset(0f, limitY),
                            end = Offset(w, limitY),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        )
                    }

                    // Bars
                    val count = snapshots.size.coerceAtLeast(1)
                    val slotW = w / count
                    val barW = (slotW * 0.62f).coerceIn(6.dp.toPx(), 26.dp.toPx())

                    snapshots.forEachIndexed { idx, item ->
                        val ratio = if (item.sampleCount == 0) 0.04f
                        else (item.latestExecutionMs.toFloat() / maxDurationMs).coerceIn(0.08f, 1f)
                        val barH = chartH * ratio * barProgress
                        val left = idx * slotW + (slotW - barW) / 2f
                        val top = topPad + chartH - barH

                        val isBreached = item.engineNumber in breachedEngines ||
                            (item.sampleCount > 0 && item.latestExecutionMs > thresholds.latencyThresholdMs)
                        val barColor = when {
                            item.sampleCount == 0 -> CharcoalBorder
                            isBreached -> AdyaElectricRed
                            item.engineNumber == summary.slowestEngineNumber -> AdyaNeonOrange
                            item.latestExecutionMs <= summary.averageExecutionTimeMs -> NeonEmerald
                            else -> NeonGold
                        }

                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(barColor, barColor.copy(alpha = 0.55f)),
                                startY = top,
                                endY = topPad + chartH
                            ),
                            topLeft = Offset(left, top),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )

                        if (item.engineNumber == selectedEngineNumber) {
                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(left - 1.dp.toPx(), top - 1.dp.toPx()),
                                size = Size(barW + 2.dp.toPx(), barH + 2.dp.toPx()),
                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                                style = Stroke(width = 1.5.dp.toPx())
                            )
                        }
                    }
                }
            }

            // Legend + interactive clickable engine selectors
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChartLegendItem(color = NeonEmerald, label = "Fast <= Avg")
                ChartLegendItem(color = NeonGold, label = "Nominal")
                ChartLegendItem(color = AdyaNeonOrange, label = "Slowest Peak")
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                snapshots.forEach { item ->
                    val isSelected = item.engineNumber == selectedEngineNumber
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) NeonGold.copy(alpha = 0.18f) else DeepCharcoal,
                        border = BorderStroke(1.dp, if (isSelected) NeonGold else CharcoalBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectEngine(item.engineNumber) }
                            .testTag("latency_pill_engine_${item.engineNumber}")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "E${item.engineNumber.toString().padStart(2, '0')}",
                                color = if (isSelected) NeonGold else TextPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (item.sampleCount > 0) "${item.latestExecutionMs}ms" else "--",
                                color = TextSecondary,
                                fontSize = 9.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(text = label, color = TextSecondary, fontSize = 10.sp)
    }
}

@Composable
private fun SelectedEngineInspectorCard(
    snapshot: EngineTelemetrySnapshot,
    onBenchmarkEngine: () -> Unit,
    onOpenEngineWorkspace: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CharcoalElevated,
        border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("selected_engine_inspector_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ENGINE #${snapshot.engineNumber} • ${snapshot.engineName.uppercase()}",
                        color = NeonGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${snapshot.pipelinePhase} • ${snapshot.domain.displayName}",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
                EngineStateBadge(state = snapshot.currentState)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                InspectorStat("LAST DURATION", "${snapshot.latestExecutionMs} ms", NeonGold)
                InspectorStat("AVG DURATION", "${String.format(Locale.US, "%.1f", snapshot.averageExecutionMs)} ms", NeonEmerald)
                InspectorStat("HEAP MEMORY", "${formatMb(snapshot.latestMemoryMb)} MB", CyberCyan)
                InspectorStat(
                    "MEM DELTA",
                    "${if (snapshot.lastMemoryDeltaMb >= 0) "+" else ""}${formatMb(snapshot.lastMemoryDeltaMb)} MB",
                    if (snapshot.lastMemoryDeltaMb > 1.0) AdyaNeonOrange else TextPrimary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onBenchmarkEngine,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CyberCyan),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("inspector_benchmark_button")
                ) {
                    Icon(Icons.Default.Speed, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Benchmark Engine", color = CyberCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                if (onOpenEngineWorkspace != null) {
                    Button(
                        onClick = onOpenEngineWorkspace,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonGold),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("inspector_open_engine_button")
                    ) {
                        Text("Open Studio", color = DeepCharcoal, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun InspectorStat(label: String, value: String, color: Color) {
    Column {
        Text(text = label, color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(text = value, color = color, fontSize = 13.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun EngineTelemetryRowCard(
    snapshot: EngineTelemetrySnapshot,
    isSelected: Boolean,
    hasActiveAlert: Boolean,
    onSelect: () -> Unit,
    onBenchmark: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ObsidianBlack,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                hasActiveAlert -> AdyaElectricRed
                isSelected -> CyberCyan
                else -> CharcoalBorder
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onSelect)
            .testTag("engine_telemetry_row_${snapshot.engineNumber}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isSelected) CyberCyan.copy(alpha = 0.2f) else CharcoalElevated,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = snapshot.engineNumber.toString().padStart(2, '0'),
                        color = if (isSelected) CyberCyan else NeonGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = snapshot.engineName,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${snapshot.pipelinePhase} • ${snapshot.sampleCount} runs" +
                        (snapshot.lastTaskName?.let { " • $it" } ?: ""),
                    color = TextSecondary,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (snapshot.sampleCount > 0) "${snapshot.latestExecutionMs} ms" else "Idle",
                    color = NeonGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (snapshot.sampleCount > 0) "${formatMb(snapshot.latestMemoryMb)} MB" else "-- MB",
                    color = CyberCyan,
                    fontSize = 10.sp
                )
            }

            IconButton(
                onClick = onBenchmark,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("row_benchmark_${snapshot.engineNumber}")
            ) {
                Icon(
                    imageVector = Icons.Default.PlayCircleOutline,
                    contentDescription = "Run Engine #${snapshot.engineNumber}",
                    tint = NeonEmerald
                )
            }
        }
    }
}

@Composable
private fun LifecycleEventStreamCard(events: List<EngineLifecycleTelemetryEvent>) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianBlack,
        border = BorderStroke(1.dp, CharcoalBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lifecycle_event_stream_card")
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
                    text = "LIFECYCLE TRANSITION LOG",
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "${events.size} RECENT",
                    color = TextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (events.isEmpty()) {
                Text(
                    text = "No lifecycle state transitions logged yet.",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            } else {
                val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
                events.forEach { event ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "[${timeFormat.format(Date(event.timestamp))}] #${event.engineNumber} ${event.message}",
                            color = TextSecondary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        EngineStateBadge(state = event.state)
                    }
                }
            }
        }
    }
}

@Composable
private fun EngineStateBadge(state: EngineState) {
    val badgeColor = when (state) {
        is EngineState.COMPLETED, is EngineState.IDLE, is EngineState.Initialized -> NeonEmerald
        is EngineState.RUNNING, is EngineState.Running, is EngineState.INITIALIZING -> CyberCyan
        is EngineState.Paused -> NeonAmber
        is EngineState.ApiNotConfigured -> NeonAmber
        is EngineState.ERROR, is EngineState.Error -> AdyaElectricRed
        is EngineState.Stopped -> TextSecondary
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = badgeColor.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.6f))
    ) {
        Text(
            text = state.stateLabel,
            color = badgeColor,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

private fun buildEngineSnapshots(
    engineController: EngineController,
    metrics: List<EnginePerformanceMetric>
): List<EngineTelemetrySnapshot> {
    val grouped = metrics.groupBy { it.engineNumber }
    val healthByNumber = engineController.getHealthSnapshots().associateBy { it.engineNumber }

    return CinematicEngineType.values().map { type ->
        val num = type.engineNumber
        val engineMetrics = grouped[num].orEmpty()
        val latest = engineMetrics.lastOrNull()
        val avgExec = if (engineMetrics.isNotEmpty()) {
            engineMetrics.map { it.executionTimeMs }.average()
        } else {
            0.0
        }
        val peakMem = engineMetrics.maxOfOrNull { it.memoryUsedMb } ?: 0.0
        val currentState = healthByNumber[num]?.state ?: engineController.getEngineStatus(num)

        EngineTelemetrySnapshot(
            engineNumber = num,
            engineName = type.title,
            pipelinePhase = type.pipelinePhase,
            domain = CinemaEngineDomain.forEngineNumber(num),
            latestExecutionMs = latest?.executionTimeMs ?: 0L,
            averageExecutionMs = avgExec,
            latestMemoryMb = latest?.memoryUsedMb ?: 0.0,
            peakMemoryMb = peakMem,
            lastMemoryDeltaMb = latest?.memoryDeltaMb ?: 0.0,
            sampleCount = engineMetrics.size,
            currentState = currentState,
            lastTaskName = latest?.taskName ?: healthByNumber[num]?.lastTaskExecuted,
            lastUpdatedMs = latest?.timestamp
        )
    }
}

@Composable
private fun TelemetryAlertBannerCard(
    alert: EnginePerformanceAlert,
    unacknowledgedCount: Int,
    onAcknowledge: () -> Unit,
    onDismiss: () -> Unit
) {
    val isCritical = alert.severity == AlertSeverity.CRITICAL
    val accent = if (isCritical) AdyaElectricRed else AdyaNeonOrange
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.5.dp, accent),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("telemetry_alert_banner")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = "Threshold Alert Notification",
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "${alert.severity.label} ALERT • ENGINE #${alert.engineNumber}",
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accent.copy(alpha = 0.22f)
                ) {
                    Text(
                        text = "$unacknowledgedCount ACTIVE",
                        color = accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = alert.message,
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAcknowledge,
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("telemetry_alert_ack_button")
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Acknowledge", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, TextSecondary),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("telemetry_alert_dismiss_button")
                ) {
                    Text("Dismiss", color = TextPrimary, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun AlertingMonitorSection(
    alertUiState: AlertingUiState,
    onApplyThresholds: (memMb: Double, latencyMs: Long, critMemMb: Double, critLatMs: Long) -> Unit,
    onToggleMonitoring: (Boolean) -> Unit,
    onAcknowledgeAlert: (String) -> Unit,
    onAcknowledgeAll: () -> Unit,
    onClearAlerts: () -> Unit,
    onInspectEngine: (Int) -> Unit
) {
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianBlack,
        border = BorderStroke(
            width = 1.dp,
            color = if (alertUiState.unacknowledgedCount > 0) AdyaNeonOrange.copy(alpha = 0.7f) else CharcoalBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("alert_thresholds_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "THRESHOLD ALERTING SYSTEM",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Memory limit ${formatMb(alertUiState.thresholds.memoryThresholdMb)} MB • Latency limit ${alertUiState.thresholds.latencyThresholdMs} ms",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (alertUiState.isMonitoringActive) "ARMED" else "MUTED",
                        color = if (alertUiState.isMonitoringActive) NeonEmerald else TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Switch(
                        checked = alertUiState.isMonitoringActive,
                        onCheckedChange = onToggleMonitoring,
                        modifier = Modifier.testTag("alert_monitoring_switch")
                    )
                }
            }

            // Threshold Presets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onApplyThresholds(16.0, 5L, 64.0, 25L) },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, AdyaNeonOrange.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("alert_preset_strict")
                ) {
                    Text("Strict (16MB / 5ms)", color = AdyaNeonOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onApplyThresholds(256.0, 100L, 512.0, 500L) },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("alert_preset_studio")
                ) {
                    Text("Studio (256MB / 100ms)", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onApplyThresholds(512.0, 500L, 1024.0, 1500L) },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("alert_preset_heavy")
                ) {
                    Text("Heavy Render (512MB / 500ms)", color = NeonGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Active Alert List
            if (alertUiState.activeAlerts.isEmpty()) {
                Text(
                    text = "All 20 cinematic engines are operating within configured memory and latency thresholds.",
                    color = NeonEmerald,
                    fontSize = 11.sp,
                    modifier = Modifier.testTag("no_active_alerts_text")
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RECENT BREACH ALERTS (${alertUiState.activeAlerts.size})",
                        color = AdyaNeonOrange,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = onAcknowledgeAll,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("alerts_ack_all_button")
                        ) {
                            Text("Ack All", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        TextButton(
                            onClick = onClearAlerts,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("alerts_clear_all_button")
                        ) {
                            Text("Clear", color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("active_alerts_list"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    alertUiState.activeAlerts.take(5).forEach { alert ->
                        val severityColor = if (alert.severity == AlertSeverity.CRITICAL) {
                            AdyaElectricRed
                        } else {
                            AdyaNeonOrange
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CharcoalElevated,
                            border = BorderStroke(
                                1.dp,
                                if (alert.isAcknowledged) CharcoalBorder else severityColor.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onInspectEngine(alert.engineNumber) }
                                .testTag("alert_item_${alert.engineNumber}_${alert.metricType.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (alert.severity == AlertSeverity.CRITICAL) {
                                        Icons.Default.ErrorOutline
                                    } else {
                                        Icons.Default.WarningAmber
                                    },
                                    contentDescription = alert.severity.label,
                                    tint = if (alert.isAcknowledged) TextSecondary else severityColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "#${alert.engineNumber} ${alert.engineName} • ${alert.metricType.label}",
                                        color = if (alert.isAcknowledged) TextSecondary else TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "[${timeFormat.format(Date(alert.timestamp))}] ${alert.measuredValue}${alert.unit} > ${alert.thresholdValue}${alert.unit} (${alert.taskName})",
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (!alert.isAcknowledged) {
                                    IconButton(
                                        onClick = { onAcknowledgeAlert(alert.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircleOutline,
                                            contentDescription = "Acknowledge alert",
                                            tint = NeonEmerald
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatMb(value: Double): String = String.format(Locale.US, "%.2f", value)
