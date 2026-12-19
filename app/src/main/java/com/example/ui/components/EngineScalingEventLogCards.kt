package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterListOff
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engines.EngineScalingDelta
import com.example.engines.RenderQueuePriority
import com.example.engines.ScalingDecisionEvent
import com.example.engines.ScalingTier
import com.example.ui.EngineLogSeverity
import com.example.ui.EngineTelemetryLogEntry
import com.example.ui.theme.AdyaNeonOrange
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import com.example.ui.theme.ObsidianBlack
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Expandable timeline card rendering a single [ScalingDecisionEvent] (priority shift or
 * resource reallocation) along with per-engine deltas and correlated telemetry logs from
 * [com.example.ui.EngineTelemetryViewModel].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ScalingDecisionEventCard(
    event: ScalingDecisionEvent,
    correlatedTelemetryLogs: List<EngineTelemetryLogEntry>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val priorityColor = event.renderQueuePriority.accentColor()
    val railColor = when {
        event.suspendedEngineNumbers.isNotEmpty() -> CrimsonRed
        event.isPriorityShift -> priorityColor
        else -> CyberCyan
    }
    val loadPercent = (event.compositeLoadScore * 100.0).roundToInt().coerceIn(0, 100)

    Surface(
        color = colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (isExpanded || event.isPriorityShift) 1.25.dp else 0.85.dp,
            color = if (isExpanded) railColor else railColor.copy(alpha = 0.45f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Toggle scaling event details",
                        onClick = onToggleExpand
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Top Row: Badge (Priority Shift / Reallocation) + Timestamp + Expand Chevron
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(18.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(railColor)
                        )
                        Surface(
                            color = railColor.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(5.dp),
                            border = BorderStroke(0.75.dp, railColor.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (event.isPriorityShift) {
                                        Icons.AutoMirrored.Filled.TrendingUp
                                    } else {
                                        Icons.Default.SwapVert
                                    },
                                    contentDescription = null,
                                    tint = railColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (event.isPriorityShift) {
                                        stringResource(R.string.engine_scaling_event_log_priority_shift_badge)
                                    } else {
                                        stringResource(R.string.engine_scaling_event_log_rebalance_badge)
                                    },
                                    color = railColor,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }

                        if (event.eventId > 0L) {
                            Text(
                                text = "#${event.eventId}",
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = formatScalingTimestamp(event.timestampMs),
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) {
                                stringResource(R.string.engine_scaling_event_log_collapse_desc)
                            } else {
                                stringResource(R.string.engine_scaling_event_log_expand_desc)
                            },
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Priority Shift Visualizer (From -> To) or Active Priority Label
                if (event.isPriorityShift && event.previousPriority != null) {
                    val prevAccent = event.previousPriority.accentColor()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("scaling_priority_shift_pill_${event.eventId}")
                    ) {
                        PriorityTagChip(label = event.previousPriority.shortChipLabel(), accent = prevAccent)
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = NeonGold,
                            modifier = Modifier.size(14.dp)
                        )
                        PriorityTagChip(label = event.renderQueuePriority.shortChipLabel(), accent = priorityColor)
                    }
                } else {
                    PriorityTagChip(label = event.renderQueuePriority.displayLabel, accent = priorityColor)
                }

                // Event Summary Line
                Text(
                    text = event.summary,
                    color = colorScheme.onSurface,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 15.sp,
                    maxLines = if (isExpanded) 6 else 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Compact Resource & Engine Impact Chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ImpactMetricBadge(
                        text = "LOAD $loadPercent%",
                        accent = if (loadPercent >= 80) CrimsonRed else CyberCyan
                    )
                    if (event.totalAllocatedMemoryMb > 0) {
                        ImpactMetricBadge(
                            text = "${event.totalAllocatedMemoryMb} MB",
                            accent = CinemaGold
                        )
                    }
                    if (event.totalAllocatedThreads > 0) {
                        ImpactMetricBadge(
                            text = "${event.totalAllocatedThreads} THREADS",
                            accent = NeonGold
                        )
                    }
                    if (event.boostedEngineNumbers.isNotEmpty()) {
                        ImpactMetricBadge(
                            text = "BOOST ${formatEngineNumberList(event.boostedEngineNumbers)}",
                            accent = NeonEmerald
                        )
                    }
                    if (event.throttledEngineNumbers.isNotEmpty()) {
                        ImpactMetricBadge(
                            text = "THROTTLE ${formatEngineNumberList(event.throttledEngineNumbers)}",
                            accent = AdyaNeonOrange
                        )
                    }
                    if (event.suspendedEngineNumbers.isNotEmpty()) {
                        ImpactMetricBadge(
                            text = "SUSPEND ${formatEngineNumberList(event.suspendedEngineNumbers)}",
                            accent = CrimsonRed
                        )
                    }
                }
            }

            // Expandable Drawer: Per-Engine Resource Deltas + Correlated EngineTelemetryViewModel Logs
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
            ) {
                Surface(
                    color = ObsidianBlack,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.75.dp, railColor.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                        .testTag("scaling_event_details_${event.eventId}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (event.engineDeltas.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.engine_scaling_event_log_deltas_heading),
                                color = NeonGold,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.6.sp
                            )
                            event.engineDeltas.take(8).forEachIndexed { idx, delta ->
                                EngineDeltaRow(delta = delta)
                                if (idx < minOf(event.engineDeltas.size, 8) - 1) {
                                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.25f))
                                }
                            }
                            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.45f))
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Terminal,
                                contentDescription = null,
                                tint = CyberCyan,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = stringResource(R.string.engine_scaling_event_log_correlated_telemetry_heading),
                                color = CyberCyan,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.6.sp
                            )
                        }

                        if (correlatedTelemetryLogs.isEmpty()) {
                            Text(
                                text = stringResource(R.string.engine_scaling_event_log_no_correlated_telemetry),
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 10.sp
                            )
                        } else {
                            correlatedTelemetryLogs.forEachIndexed { idx, logEntry ->
                                CorrelatedTelemetryLogRow(entry = logEntry)
                                if (idx < correlatedTelemetryLogs.lastIndex) {
                                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.25f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EngineDeltaRow(delta: EngineScalingDelta) {
    val colorScheme = MaterialTheme.colorScheme
    val tierColor = delta.newTier.accentColor()
    val threadDeltaStr = formatSignedDelta(delta.threadDelta, "T")
    val memDeltaStr = formatSignedDelta(delta.memoryDeltaMb, "MB")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "E${delta.engineNumber.toString().padStart(2, '0')} ${delta.engineName}",
                color = colorScheme.onSurface,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val transitionText = if (delta.previousTier != null && delta.previousTier != delta.newTier) {
                "${delta.previousTier.name} -> ${delta.newTier.name}"
            } else {
                delta.newTier.name
            }
            Text(
                text = transitionText,
                color = tierColor,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${delta.newThreads}T ($threadDeltaStr)",
                color = CyberCyan,
                fontSize = 9.5.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${delta.newMemoryMb}MB ($memDeltaStr)",
                color = CinemaGold,
                fontSize = 9.5.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
internal fun ScalingTelemetryLogCard(
    entry: EngineTelemetryLogEntry,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val severityColor = entry.severity.scalingAccentColor(colorScheme.onSurfaceVariant)
    Surface(
        color = ObsidianBlack,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.75.dp, severityColor.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth()
    ) {
        CorrelatedTelemetryLogRow(
            entry = entry,
            modifier = Modifier.padding(10.dp)
        )
    }
}

@Composable
private fun CorrelatedTelemetryLogRow(
    entry: EngineTelemetryLogEntry,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val severityColor = entry.severity.scalingAccentColor(colorScheme.onSurfaceVariant)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = entry.severity.badge,
                color = severityColor,
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(severityColor.copy(alpha = 0.16f))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            )
            Text(
                text = "E${entry.engineNumber.toString().padStart(2, '0')} • ${entry.source}",
                color = colorScheme.onSurfaceVariant,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = formatScalingTimestamp(entry.timestampMs),
                color = colorScheme.onSurfaceVariant,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
            )
        }
        Text(
            text = entry.message,
            color = colorScheme.onSurface,
            fontSize = 10.5.sp,
            fontFamily = FontFamily.Monospace,
            lineHeight = 14.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun ScalingEmptyStateCard() {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("engine_scaling_log_empty")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.FilterListOff,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = stringResource(R.string.engine_scaling_event_log_empty_title),
                color = colorScheme.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.engine_scaling_event_log_empty_tip),
                color = colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
private fun PriorityTagChip(label: String, accent: Color) {
    Surface(
        color = accent.copy(alpha = 0.16f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.55f))
    ) {
        Text(
            text = label,
            color = accent,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun ImpactMetricBadge(text: String, accent: Color) {
    Surface(
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(5.dp),
        border = BorderStroke(0.5.dp, accent.copy(alpha = 0.35f))
    ) {
        Text(
            text = text,
            color = accent,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

internal fun RenderQueuePriority.accentColor(): Color = when (this) {
    RenderQueuePriority.IDLE -> NeonEmerald
    RenderQueuePriority.NORMAL -> CyberCyan
    RenderQueuePriority.HIGH -> CinemaGold
    RenderQueuePriority.CRITICAL_4K_EXPORT -> AdyaNeonOrange
    RenderQueuePriority.EMERGENCY_MASTERING -> CrimsonRed
}

internal fun RenderQueuePriority.shortChipLabel(): String = when (this) {
    RenderQueuePriority.IDLE -> "IDLE"
    RenderQueuePriority.NORMAL -> "NORMAL"
    RenderQueuePriority.HIGH -> "HIGH"
    RenderQueuePriority.CRITICAL_4K_EXPORT -> "4K EXPORT"
    RenderQueuePriority.EMERGENCY_MASTERING -> "EMERGENCY"
}

private fun ScalingTier.accentColor(): Color = when (this) {
    ScalingTier.BOOSTED -> NeonEmerald
    ScalingTier.NORMAL -> CyberCyan
    ScalingTier.THROTTLED -> AdyaNeonOrange
    ScalingTier.SUSPENDED -> CrimsonRed
}

private fun EngineLogSeverity.scalingAccentColor(fallback: Color): Color = when (this) {
    EngineLogSeverity.ERROR -> CrimsonRed
    EngineLogSeverity.SCALING -> NeonGold
    EngineLogSeverity.METRIC -> CyberCyan
    EngineLogSeverity.LIFECYCLE -> NeonEmerald
    EngineLogSeverity.INFO -> CinemaGold
    EngineLogSeverity.DEBUG -> fallback
}

private fun formatEngineNumberList(engineNumbers: List<Int>): String {
    if (engineNumbers.size <= 4) {
        return engineNumbers.joinToString(",") { "#$it" }
    }
    val head = engineNumbers.take(3).joinToString(",") { "#$it" }
    return "$head +${engineNumbers.size - 3}"
}

private fun formatSignedDelta(delta: Int, unit: String): String = when {
    delta > 0 -> "+$delta$unit"
    delta < 0 -> "$delta$unit"
    else -> "0$unit"
}

private fun formatScalingTimestamp(timestampMs: Long): String {
    if (timestampMs <= 0L) return "--:--:--"
    return SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date(timestampMs))
}
