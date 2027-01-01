package com.example.ui.screens

import java.util.Locale
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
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
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.ApiUsageLogEntry
import com.example.ai.ApiUsageSummary
import com.example.ui.ApiDashboardViewModel
import com.example.ui.AppScreen
import com.example.ui.BarChartItem
import com.example.ui.CinemaStudioViewModel
import com.example.ui.MetricType
import com.example.ui.ViewMode
import com.example.ui.theme.*
import kotlin.math.max
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send

/**
 * ApiDashboardScreen
 *
 * Real-time API Telemetry & Cost Dashboard:
 * Visualizes data from ApiUsageTracker displaying:
 * - Real-time API request counts
 * - Total and average latency (ms)
 * - Estimated compute and token costs ($ USD)
 * - Interactive multi-metric Bar Chart with selectable bars and tooltips
 * - Detailed service breakdown cards and live request telemetry logs
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiDashboardScreen(
    modifier: Modifier = Modifier,
    dashboardViewModel: ApiDashboardViewModel = viewModel(),
    cinemaStudioViewModel: CinemaStudioViewModel? = null,
    onNavigateBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val summary by dashboardViewModel.usageSummary.collectAsState()
    val recentLogs by dashboardViewModel.recentLogs.collectAsState()
    val selectedMetric by dashboardViewModel.selectedMetricTab.collectAsState()
    val selectedViewMode by dashboardViewModel.selectedViewMode.collectAsState()
    val selectedBarItem by dashboardViewModel.selectedBarItem.collectAsState()

    val chartItems = remember(summary, selectedMetric, selectedViewMode) {
        dashboardViewModel.getBarChartItems()
    }

    BackHandler {
        if (onNavigateBack != null) {
            onNavigateBack()
        } else if (cinemaStudioViewModel != null) {
            cinemaStudioViewModel.navigateTo(AppScreen.DASHBOARD)
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("api_dashboard_screen"),
        containerColor = DeepCharcoal,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "API TELEMETRY & USAGE",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = NeonEmerald.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, NeonEmerald)
                            ) {
                                Text(
                                    text = "LIVE",
                                    color = NeonEmerald,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Gemini AI Logic, Veo, Seedance & 20 Engines Telemetry",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (onNavigateBack != null) {
                                onNavigateBack()
                            } else if (cinemaStudioViewModel != null) {
                                cinemaStudioViewModel.navigateTo(AppScreen.DASHBOARD)
                            }
                        },
                        modifier = Modifier.testTag("back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = NeonGold
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val report = dashboardViewModel.exportReport()
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("API Telemetry Report", report))
                            Toast.makeText(context, "Telemetry Report copied to clipboard", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("copy_report_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Export Report",
                            tint = NeonGold
                        )
                    }
                    IconButton(
                        onClick = {
                            Toast.makeText(context, "Running live Gemini health probe...", Toast.LENGTH_SHORT).show()
                            dashboardViewModel.runLiveGeminiHealthProbe { resultMsg ->
                                Toast.makeText(context, resultMsg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.testTag("run_live_probe_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Run Live Gemini Probe",
                            tint = CyberCyan
                        )
                    }
                    IconButton(
                        onClick = {
                            dashboardViewModel.resetStats()
                            Toast.makeText(context, "Telemetry stats reset", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("reset_stats_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = "Reset Stats",
                            tint = TextSecondary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ObsidianBlack
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            // Section 1: Executive KPI Strip (Requests, Latency, Cost, Tokens)
            item {
                ApiTelemetryKpiGrid(summary = summary)
            }

            // Section 2: Metric Toggle & View Grouping Selector
            item {
                MetricControlsBar(
                    selectedMetric = selectedMetric,
                    selectedViewMode = selectedViewMode,
                    onSelectMetric = { dashboardViewModel.setMetricTab(it) },
                    onSelectViewMode = { dashboardViewModel.setViewMode(it) }
                )
            }

            // Section 3: Interactive Bar Chart Card
            item {
                BarChartCard(
                    items = chartItems,
                    selectedMetric = selectedMetric,
                    selectedItem = selectedBarItem,
                    onSelectItem = { dashboardViewModel.selectBarItem(it) }
                )
            }

            // Section 4: Service Breakdown Section
            item {
                Text(
                    text = "INTEGRATED SERVICES BREAKDOWN",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = NeonGold
                )
            }

            item {
                ServiceBreakdownGrid(
                    services = summary.serviceBreakdown,
                    totalRequests = summary.totalRequests,
                    totalCost = summary.totalCostUsd
                )
            }

            // Section 5: Real-Time Request Stream Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "REAL-TIME REQUEST STREAM (${recentLogs.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Live Telemetry",
                        style = MaterialTheme.typography.bodySmall,
                        color = CyberCyan
                    )
                }
            }

            // Section 6: Request Stream Entries
            if (recentLogs.isEmpty()) {
                item {
                    EmptyLogCard(
                        onRunLiveProbe = {
                            Toast.makeText(context, "Running live Gemini health probe...", Toast.LENGTH_SHORT).show()
                            dashboardViewModel.runLiveGeminiHealthProbe { resultMsg ->
                                Toast.makeText(context, resultMsg, Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
            } else {
                items(recentLogs, key = { it.id }) { logEntry ->
                    RequestLogItemCard(entry = logEntry)
                }
            }

            // Bottom Spacing
            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

// ==========================================
// COMPONENT 1: KPI TELEMETRY GRID
// ==========================================
@Composable
private fun ApiTelemetryKpiGrid(summary: ApiUsageSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KpiMetricTile(
                modifier = Modifier.weight(1f),
                title = "TOTAL REQUESTS",
                value = "${summary.totalRequests}",
                subText = "${summary.successfulRequests} pass • ${summary.failedRequests} fail",
                accentColor = CyberCyan,
                icon = Icons.AutoMirrored.Filled.Send
            )
            KpiMetricTile(
                modifier = Modifier.weight(1f),
                title = "TOTAL LATENCY",
                value = "${summary.totalLatencyMs} ms",
                subText = "Avg: ${summary.avgLatencyMs} ms/call",
                accentColor = NeonGold,
                icon = Icons.Default.Speed
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KpiMetricTile(
                modifier = Modifier.weight(1f),
                title = "ESTIMATED COSTS",
                value = "$${String.format(Locale.US, "%.4f", summary.totalCostUsd)}",
                subText = "Zero-cloud HW accelerated",
                accentColor = NeonEmerald,
                icon = Icons.Default.AttachMoney
            )
            KpiMetricTile(
                modifier = Modifier.weight(1f),
                title = "TOKEN VOLUME",
                value = "${summary.totalPromptTokens + summary.totalCompletionTokens}",
                subText = "${summary.totalPromptTokens} prompt / ${summary.totalCompletionTokens} comp",
                accentColor = RoyalPurple,
                icon = Icons.Default.DataObject
            )
        }
    }
}

@Composable
private fun KpiMetricTile(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    subText: String,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = ObsidianBlack,
        border = BorderStroke(1.dp, CharcoalBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                color = accentColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subText,
                fontSize = 10.sp,
                color = TextSecondary,
                maxLines = 1
            )
        }
    }
}

// ==========================================
// COMPONENT 2: METRIC CONTROLS BAR
// ==========================================
@Composable
private fun MetricControlsBar(
    selectedMetric: MetricType,
    selectedViewMode: ViewMode,
    onSelectMetric: (MetricType) -> Unit,
    onSelectViewMode: (ViewMode) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Metric Switcher Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricTabPill(
                label = "REQUEST COUNTS",
                isSelected = selectedMetric == MetricType.REQUEST_COUNTS,
                accentColor = CyberCyan,
                icon = Icons.Default.BarChart,
                onClick = { onSelectMetric(MetricType.REQUEST_COUNTS) },
                testTag = "metric_tab_requests"
            )
            MetricTabPill(
                label = "TOTAL LATENCY (ms)",
                isSelected = selectedMetric == MetricType.LATENCY_MS,
                accentColor = NeonGold,
                icon = Icons.Default.Timer,
                onClick = { onSelectMetric(MetricType.LATENCY_MS) },
                testTag = "metric_tab_latency"
            )
            MetricTabPill(
                label = "ESTIMATED COSTS ($)",
                isSelected = selectedMetric == MetricType.COST_USD,
                accentColor = NeonEmerald,
                icon = Icons.Default.AttachMoney,
                onClick = { onSelectMetric(MetricType.COST_USD) },
                testTag = "metric_tab_costs"
            )
        }

        // View Mode Toggle (By Service vs By Engine Stage)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "BAR CHART TELEMETRY",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = TextSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ViewModeChip(
                    label = "Services",
                    isSelected = selectedViewMode == ViewMode.BY_SERVICE,
                    onClick = { onSelectViewMode(ViewMode.BY_SERVICE) }
                )
                ViewModeChip(
                    label = "20 Engines",
                    isSelected = selectedViewMode == ViewMode.BY_ENGINE,
                    onClick = { onSelectViewMode(ViewMode.BY_ENGINE) }
                )
            }
        }
    }
}

@Composable
private fun MetricTabPill(
    label: String,
    isSelected: Boolean,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String = ""
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isSelected) accentColor.copy(alpha = 0.2f) else ObsidianBlack,
        border = BorderStroke(1.dp, if (isSelected) accentColor else CharcoalBorder),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) accentColor else TextSecondary,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) accentColor else TextSecondary
            )
        }
    }
}

@Composable
private fun ViewModeChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) NeonGold.copy(alpha = 0.2f) else DeepCharcoal,
        border = BorderStroke(1.dp, if (isSelected) NeonGold else CharcoalBorder),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) NeonGold else TextSecondary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

// ==========================================
// COMPONENT 3: INTERACTIVE BAR CHART CARD
// ==========================================
@Composable
private fun BarChartCard(
    items: List<BarChartItem>,
    selectedMetric: MetricType,
    selectedItem: BarChartItem?,
    onSelectItem: (BarChartItem) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bar_chart_card"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(1.dp, CharcoalBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "REAL-TIME ${selectedMetric.title.uppercase()}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Black,
                        color = TextPrimary
                    )
                    Text(
                        text = "Tap a bar to inspect telemetry metrics",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = DeepCharcoal,
                    border = BorderStroke(1.dp, CharcoalBorder)
                ) {
                    Text(
                        text = "${items.size} ITEMS",
                        fontSize = 10.sp,
                        color = NeonGold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No telemetry data available", color = TextSecondary)
                }
            } else {
                // Bar Chart Visual Canvas Component
                BarChartCanvas(
                    items = items,
                    selectedItem = selectedItem,
                    onSelectItem = onSelectItem
                )
            }

            // Detailed Selected Bar Tooltip Card
            selectedItem?.let { item ->
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = DeepCharcoal,
                    border = BorderStroke(1.dp, Color(item.colorHex)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.subLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = item.secondaryValue,
                                fontSize = 10.sp,
                                color = TextSecondary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = item.formattedValue,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(item.colorHex)
                            )
                            Text(
                                text = selectedMetric.title,
                                fontSize = 9.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Custom Canvas Bar Chart implementation with smooth animations, grid lines, and labels.
 */
@Composable
private fun BarChartCanvas(
    items: List<BarChartItem>,
    selectedItem: BarChartItem?,
    onSelectItem: (BarChartItem) -> Unit
) {
    val maxValue = remember(items) {
        max(items.maxOfOrNull { it.value } ?: 1.0, 1.0)
    }

    val animatedProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 600),
        label = "bar_anim"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .testTag("bar_chart_canvas")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val canvasWidth = size.width
                val canvasHeight = size.height
                val bottomPadding = 24.dp.toPx()
                val topPadding = 16.dp.toPx()
                val chartHeight = canvasHeight - bottomPadding - topPadding

                // Draw Horizontal Background Grid Lines (25%, 50%, 75%, 100%)
                val gridColor = Color(0xFF242424)
                for (step in 1..4) {
                    val y = topPadding + chartHeight * (1f - (step * 0.25f))
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(canvasWidth, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Draw Base Line
                drawLine(
                    color = Color(0xFF333333),
                    start = Offset(0f, canvasHeight - bottomPadding),
                    end = Offset(canvasWidth, canvasHeight - bottomPadding),
                    strokeWidth = 2.dp.toPx()
                )

                val itemCount = items.size
                if (itemCount > 0) {
                    val totalBarSpace = canvasWidth / itemCount
                    val barWidth = (totalBarSpace * 0.6f).coerceIn(12.dp.toPx(), 40.dp.toPx())

                    items.forEachIndexed { index, item ->
                        val centerX = totalBarSpace * index + (totalBarSpace / 2f)
                        val normalizedHeight = (item.value / maxValue).toFloat().coerceIn(0.04f, 1f)
                        val barHeight = chartHeight * normalizedHeight * animatedProgress
                        val barTop = (canvasHeight - bottomPadding) - barHeight
                        val barLeft = centerX - (barWidth / 2f)

                        val barColor = Color(item.colorHex)
                        val isSelected = selectedItem?.label == item.label

                        // Draw Bar with rounded top
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    barColor,
                                    barColor.copy(alpha = if (isSelected) 0.9f else 0.5f)
                                ),
                                startY = barTop,
                                endY = canvasHeight - bottomPadding
                            ),
                            topLeft = Offset(barLeft, barTop),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )

                        // Outline for selected bar
                        if (isSelected) {
                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(barLeft - 1.dp.toPx(), barTop - 1.dp.toPx()),
                                size = Size(barWidth + 2.dp.toPx(), barHeight + 2.dp.toPx()),
                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                            )
                        }
                    }
                }
            }
        }

        // Horizontal row of clickable labels aligned with each bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            items.forEach { item ->
                val isSelected = selectedItem?.label == item.label
                Text(
                    text = item.label,
                    fontSize = 9.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) Color(item.colorHex) else TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .clickable { onSelectItem(item) }
                        .padding(horizontal = 2.dp, vertical = 4.dp)
                )
            }
        }
    }
}

// ==========================================
// COMPONENT 4: SERVICE BREAKDOWN GRID
// ==========================================
@Composable
private fun ServiceBreakdownGrid(
    services: Map<String, com.example.ai.ServiceUsageStats>,
    totalRequests: Int,
    totalCost: Double
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        services.entries.forEach { (serviceName, stats) ->
            val reqPercent = if (totalRequests > 0) (stats.totalRequests.toFloat() / totalRequests) else 0f
            val costPercent = if (totalCost > 0) (stats.totalCostUsd / totalCost).toFloat() else 0f

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = ObsidianBlack,
                border = BorderStroke(1.dp, CharcoalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = serviceName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "$${String.format(Locale.US, "%.4f", stats.totalCostUsd)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = NeonEmerald
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${stats.totalRequests} calls (${stats.successCount} ok, ${stats.failedCount} fail)",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                        Text(
                            text = "Avg: ${stats.avgLatencyMs} ms (Tot: ${stats.totalDurationMs} ms)",
                            fontSize = 11.sp,
                            color = NeonGold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LinearProgressIndicator(
                        progress = { reqPercent.coerceIn(0.02f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = CyberCyan,
                        trackColor = CharcoalElevated
                    )
                }
            }
        }
    }
}

// ==========================================
// COMPONENT 5: REAL-TIME REQUEST STREAM ITEMS
// ==========================================
@Composable
private fun RequestLogItemCard(entry: ApiUsageLogEntry) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = ObsidianBlack,
        border = BorderStroke(1.dp, CharcoalBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Status Icon
            Icon(
                imageVector = if (entry.isSuccess) Icons.Default.CheckCircle else Icons.Default.Error,
                contentDescription = null,
                tint = if (entry.isSuccess) NeonEmerald else CrimsonRed,
                modifier = Modifier.size(16.dp)
            )

            Spacer(modifier = Modifier.width(10.dp))

            // Details Column
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.operation,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "E${entry.engineNumber}",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonGold
                    )
                }
                Text(
                    text = "${entry.serviceName} • ${entry.durationMs}ms",
                    fontSize = 10.sp,
                    color = TextSecondary
                )
                val entryErr = entry.errorMessage
                if (entryErr != null) {
                    Text(
                        text = entryErr,
                        fontSize = 9.sp,
                        color = CrimsonRed,
                        maxLines = 1
                    )
                }
            }

            // Cost Badge
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$${String.format(Locale.US, "%.4f", entry.estimatedCostUsd)}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (entry.estimatedCostUsd > 0.0) NeonEmerald else TextSecondary
                )
                if (entry.promptTokens > 0 || entry.completionTokens > 0) {
                    Text(
                        text = "${entry.promptTokens + entry.completionTokens} tok",
                        fontSize = 9.sp,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyLogCard(onRunLiveProbe: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(1.dp, CharcoalBorder)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Analytics,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "No Live Requests Logged Yet",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Execute production pipeline stages or run a live Firebase AI Logic probe to log real metrics.",
                fontSize = 11.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onRunLiveProbe,
                modifier = Modifier.testTag("empty_card_live_probe_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = DeepCharcoal)
            ) {
                Text("Run Live Gemini Probe", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
