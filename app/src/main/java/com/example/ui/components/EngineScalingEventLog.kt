package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.engines.ClusterScalingSnapshot
import com.example.engines.EngineScalingManager
import com.example.engines.RenderQueuePriority
import com.example.engines.ScalingDecisionEvent
import com.example.ui.EngineLogSeverity
import com.example.ui.EngineTelemetryLogEntry
import com.example.ui.EngineTelemetryViewModel
import com.example.ui.ScalingEventLogFilter
import com.example.ui.theme.AdyaNeonOrange
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import kotlin.math.roundToInt

/**
 * EngineScalingEventLog
 *
 * Stateful Jetpack Compose telemetry console visualizing live resource reallocation events,
 * render queue priority shifts, per-engine resource deltas, and correlated per-engine
 * telemetry logs retrieved via [EngineTelemetryViewModel].
 */
@Composable
fun EngineScalingEventLog(
    scalingManager: EngineScalingManager,
    telemetryViewModel: EngineTelemetryViewModel = viewModel(),
    modifier: Modifier = Modifier,
    onTriggerPriorityShift: ((RenderQueuePriority) -> Unit)? = null
) {
    LaunchedEffect(scalingManager, telemetryViewModel) {
        telemetryViewModel.attachScalingManager(scalingManager)
    }

    val snapshot by scalingManager.scalingSnapshot.collectAsStateWithLifecycle()
    val scalingEvents by telemetryViewModel.scalingEvents.collectAsStateWithLifecycle()
    val unifiedTelemetryLogs by telemetryViewModel.scalingLogEntries.collectAsStateWithLifecycle()
    val engineLogsMap by telemetryViewModel.engineLogsMap.collectAsStateWithLifecycle()

    var selectedFilter by rememberSaveable { mutableStateOf(ScalingEventLogFilter.ALL) }
    var expandedEventId by rememberSaveable { mutableStateOf<Long?>(null) }

    val effectiveEvents = remember(scalingEvents, snapshot.rebalanceCount) {
        if (scalingEvents.isNotEmpty()) {
            scalingEvents
        } else {
            scalingManager.getScalingHistory().asReversed()
        }
    }

    EngineScalingEventLogContent(
        snapshot = snapshot,
        scalingEvents = effectiveEvents,
        telemetryLogs = unifiedTelemetryLogs,
        engineLogsMap = engineLogsMap,
        selectedFilter = selectedFilter,
        expandedEventId = expandedEventId,
        onSelectFilter = { selectedFilter = it },
        onToggleExpandEvent = { eventId ->
            expandedEventId = if (expandedEventId == eventId) null else eventId
        },
        onTriggerPriorityShift = { priority ->
            if (onTriggerPriorityShift != null) {
                onTriggerPriorityShift(priority)
            } else {
                scalingManager.setRenderQueuePriority(priority)
            }
            telemetryViewModel.refreshScalingAndTelemetryLogs()
        },
        onRefreshLogs = {
            scalingManager.rebalance()
            telemetryViewModel.refreshScalingAndTelemetryLogs()
        },
        modifier = modifier
    )
}

/**
 * Stateless presentation layer for [EngineScalingEventLog].
 */
@Composable
fun EngineScalingEventLogContent(
    snapshot: ClusterScalingSnapshot,
    scalingEvents: List<ScalingDecisionEvent>,
    telemetryLogs: List<EngineTelemetryLogEntry>,
    engineLogsMap: Map<Int, List<EngineTelemetryLogEntry>>,
    selectedFilter: ScalingEventLogFilter,
    expandedEventId: Long?,
    onSelectFilter: (ScalingEventLogFilter) -> Unit,
    onToggleExpandEvent: (Long) -> Unit,
    onTriggerPriorityShift: (RenderQueuePriority) -> Unit,
    onRefreshLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme

    val filteredEvents = remember(scalingEvents, selectedFilter) {
        when (selectedFilter) {
            ScalingEventLogFilter.ALL -> scalingEvents
            ScalingEventLogFilter.PRIORITY_SHIFTS -> scalingEvents.filter { it.isPriorityShift }
            ScalingEventLogFilter.RESOURCE_REALLOCATIONS -> scalingEvents.filter { !it.isPriorityShift }
            ScalingEventLogFilter.TELEMETRY_LOGS -> emptyList()
        }
    }

    val filteredTelemetryOnlyLogs = remember(telemetryLogs, selectedFilter) {
        when (selectedFilter) {
            ScalingEventLogFilter.TELEMETRY_LOGS -> telemetryLogs.filter { it.severity != EngineLogSeverity.SCALING }
            ScalingEventLogFilter.ALL -> telemetryLogs.filter { it.severity != EngineLogSeverity.SCALING }.take(12)
            else -> emptyList()
        }
    }

    val priorityShiftCount = remember(scalingEvents) { scalingEvents.count { it.isPriorityShift } }
    val rebalanceOnlyCount = remember(scalingEvents) { scalingEvents.count { !it.isPriorityShift } }
    val nonScalingTelemetryCount = remember(telemetryLogs) {
        telemetryLogs.count { it.severity != EngineLogSeverity.SCALING }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .testTag("engine_scaling_event_log"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp)
                .testTag("engine_scaling_event_log_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Live Cluster Scaling Command Header & Resource Strip
            item(key = "scaling_header") {
                ScalingClusterSummaryBanner(
                    snapshot = snapshot,
                    eventCount = scalingEvents.size,
                    priorityShiftCount = priorityShiftCount,
                    onTriggerPriorityShift = onTriggerPriorityShift,
                    onRefreshLogs = onRefreshLogs
                )
            }

            // 2. Event Stream Filter Chips
            item(key = "scaling_filters") {
                ScalingFilterBar(
                    selectedFilter = selectedFilter,
                    allCount = scalingEvents.size + nonScalingTelemetryCount,
                    priorityShiftCount = priorityShiftCount,
                    reallocationCount = rebalanceOnlyCount,
                    telemetryCount = nonScalingTelemetryCount,
                    onSelectFilter = onSelectFilter
                )
            }

            // 3. Reallocation & Priority Shift Events
            if (filteredEvents.isNotEmpty()) {
                itemsIndexed(
                    items = filteredEvents,
                    key = { idx, event -> "scaling_evt_${event.eventId}_${event.timestampMs}_$idx" }
                ) { index, event ->
                    val impactedEngines = remember(event) {
                        (event.boostedEngineNumbers + event.suspendedEngineNumbers + event.throttledEngineNumbers)
                            .distinct()
                    }
                    val correlatedLogs = remember(impactedEngines, engineLogsMap) {
                        impactedEngines
                            .flatMap { engineNum -> engineLogsMap[engineNum].orEmpty() }
                            .sortedByDescending { it.timestampMs }
                            .take(EngineTelemetryViewModel.MAX_CORRELATED_LOGS_PER_EVENT)
                    }
                    val stableId = if (event.eventId > 0L) event.eventId else event.timestampMs + index

                    ScalingDecisionEventCard(
                        event = event,
                        correlatedTelemetryLogs = correlatedLogs,
                        isExpanded = expandedEventId == stableId,
                        onToggleExpand = { onToggleExpandEvent(stableId) },
                        modifier = Modifier.testTag("scaling_event_card_$index")
                    )
                }
            }

            // 4. Unified EngineTelemetryViewModel Logs Section
            if (filteredTelemetryOnlyLogs.isNotEmpty()) {
                item(key = "telemetry_section_header") {
                    Text(
                        text = stringResource(R.string.engine_scaling_event_log_correlated_telemetry_heading),
                        color = CyberCyan,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                itemsIndexed(
                    items = filteredTelemetryOnlyLogs,
                    key = { idx, entry -> "telemetry_row_${entry.id}_$idx" }
                ) { index, entry ->
                    ScalingTelemetryLogCard(
                        entry = entry,
                        modifier = Modifier.testTag("scaling_telemetry_log_row_$index")
                    )
                }
            }

            // 5. Empty State when filter produces no events or logs
            if (filteredEvents.isEmpty() && filteredTelemetryOnlyLogs.isEmpty()) {
                item(key = "scaling_empty_state") {
                    ScalingEmptyStateCard()
                }
            }
        }
    }
}

@Composable
private fun ScalingClusterSummaryBanner(
    snapshot: ClusterScalingSnapshot,
    eventCount: Int,
    priorityShiftCount: Int,
    onTriggerPriorityShift: (RenderQueuePriority) -> Unit,
    onRefreshLogs: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val priorityAccent = snapshot.renderQueuePriority.accentColor()
    val loadPercent = (snapshot.systemLoad.compositeLoadScore * 100.0).roundToInt().coerceIn(0, 100)
    val loadColor = when {
        loadPercent >= 85 -> CrimsonRed
        loadPercent >= 70 -> AdyaNeonOrange
        loadPercent >= 45 -> CinemaGold
        else -> NeonEmerald
    }

    Surface(
        color = colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(priorityAccent.copy(alpha = 0.65f), CyberCyan.copy(alpha = 0.45f))
            )
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("engine_scaling_event_log_header")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = NeonGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.engine_scaling_event_log_kicker),
                            color = NeonGold,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        )
                    }
                    Text(
                        text = stringResource(R.string.engine_scaling_event_log_title),
                        color = colorScheme.onSurface,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "$eventCount Events • $priorityShiftCount Priority Shifts • ${stringResource(R.string.engine_scaling_event_log_subtitle)}",
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }

                IconButton(
                    onClick = onRefreshLogs,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("engine_scaling_log_refresh_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.engine_scaling_event_log_refresh_desc),
                        tint = CyberCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Current Active Priority Pill + Tier Distribution Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = priorityAccent.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, priorityAccent.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("engine_scaling_current_priority_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(priorityAccent)
                        )
                        Text(
                            text = snapshot.renderQueuePriority.displayLabel,
                            color = priorityAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                TierCountChip(label = "BOOST", count = snapshot.boostedCount, accent = NeonEmerald)
                TierCountChip(label = "THROT", count = snapshot.throttledCount, accent = AdyaNeonOrange)
                TierCountChip(label = "SUSP", count = snapshot.suspendedCount, accent = CrimsonRed)
            }

            // Live Cluster Load Bar
            val trackColor = colorScheme.surfaceVariant
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            ) {
                drawRoundRect(
                    color = trackColor,
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                val fillWidth = (size.width * (loadPercent / 100f)).coerceIn(0f, size.width)
                drawRoundRect(
                    color = loadColor,
                    topLeft = Offset.Zero,
                    size = Size(fillWidth, size.height),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
            }

            // Resource KPI Strip (Load %, Memory MB, Threads)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("engine_scaling_resource_strip"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ResourceMetricPill(
                    icon = Icons.Default.Speed,
                    label = stringResource(R.string.engine_scaling_event_log_load_label),
                    value = "$loadPercent%",
                    accent = loadColor,
                    modifier = Modifier.weight(1f)
                )
                ResourceMetricPill(
                    icon = Icons.Default.Memory,
                    label = stringResource(R.string.engine_scaling_event_log_memory_label),
                    value = "${snapshot.totalAllocatedMemoryMb} MB",
                    accent = CyberCyan,
                    modifier = Modifier.weight(1f)
                )
                ResourceMetricPill(
                    icon = Icons.Default.Tune,
                    label = stringResource(R.string.engine_scaling_event_log_threads_label),
                    value = "${snapshot.totalAllocatedThreads}T",
                    accent = NeonGold,
                    modifier = Modifier.weight(1f)
                )
            }

            // Quick Priority Shift Trigger Pills
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.engine_scaling_event_log_priority_controls_label),
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RenderQueuePriority.entries.forEach { priority ->
                        val isActive = snapshot.renderQueuePriority == priority
                        val accent = priority.accentColor()
                        Surface(
                            color = if (isActive) accent.copy(alpha = 0.24f) else colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (isActive) accent else colorScheme.outline),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .semantics {
                                    contentDescription = "Set render queue priority to ${priority.displayLabel}"
                                }
                                .clickable(role = Role.Button) { onTriggerPriorityShift(priority) }
                                .testTag("scaling_priority_pill_${priority.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = priority.shortChipLabel(),
                                    color = if (isActive) accent else colorScheme.onSurface,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = if (isActive) FontWeight.Black else FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScalingFilterBar(
    selectedFilter: ScalingEventLogFilter,
    allCount: Int,
    priorityShiftCount: Int,
    reallocationCount: Int,
    telemetryCount: Int,
    onSelectFilter: (ScalingEventLogFilter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ScalingFilterChip(
            label = "${stringResource(R.string.engine_scaling_event_log_filter_all)} ($allCount)",
            selected = selectedFilter == ScalingEventLogFilter.ALL,
            accent = NeonGold,
            onClick = { onSelectFilter(ScalingEventLogFilter.ALL) },
            testTag = "scaling_log_filter_all"
        )
        ScalingFilterChip(
            label = "${stringResource(R.string.engine_scaling_event_log_filter_priority)} ($priorityShiftCount)",
            selected = selectedFilter == ScalingEventLogFilter.PRIORITY_SHIFTS,
            accent = AdyaNeonOrange,
            onClick = { onSelectFilter(ScalingEventLogFilter.PRIORITY_SHIFTS) },
            testTag = "scaling_log_filter_priority_shifts"
        )
        ScalingFilterChip(
            label = "${stringResource(R.string.engine_scaling_event_log_filter_reallocations)} ($reallocationCount)",
            selected = selectedFilter == ScalingEventLogFilter.RESOURCE_REALLOCATIONS,
            accent = NeonEmerald,
            onClick = { onSelectFilter(ScalingEventLogFilter.RESOURCE_REALLOCATIONS) },
            testTag = "scaling_log_filter_reallocations"
        )
        ScalingFilterChip(
            label = "${stringResource(R.string.engine_scaling_event_log_filter_telemetry)} ($telemetryCount)",
            selected = selectedFilter == ScalingEventLogFilter.TELEMETRY_LOGS,
            accent = CyberCyan,
            onClick = { onSelectFilter(ScalingEventLogFilter.TELEMETRY_LOGS) },
            testTag = "scaling_log_filter_telemetry"
        )
    }
}

@Composable
private fun ScalingFilterChip(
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

@Composable
private fun ResourceMetricPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = accent.copy(alpha = 0.10f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Column {
                Text(
                    text = label,
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp
                )
                Text(
                    text = value,
                    color = accent,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
private fun TierCountChip(
    label: String,
    count: Int,
    accent: Color
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                color = accent,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black
            )
            Text(
                text = label,
                color = colorScheme.onSurfaceVariant,
                fontSize = 7.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
