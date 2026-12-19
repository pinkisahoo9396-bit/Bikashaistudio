package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterListOff
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import java.util.Locale
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.EngineStatus
import com.example.model.EngineStatusInfo
import com.example.ui.EngineTelemetryLogEntry
import com.example.ui.theme.AdyaNeonOrange
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.RoyalPurple

/**
 * Resolved visual and diagnostic metadata for an [EngineStatusInfo] card.
 */
data class EngineAvailabilityMeta(
    val availabilityLabel: String,
    val healthPercent: Int,
    val accentColor: Color,
    val icon: ImageVector,
    val isAvailable: Boolean
)

/**
 * Maps an [EngineStatusInfo] to deterministic availability, health percentage, and M3 accent styling.
 */
fun EngineStatusInfo.resolveAvailabilityMeta(): EngineAvailabilityMeta {
    val baseHealth = when (status) {
        EngineStatus.COMPLETE -> 100
        EngineStatus.PARTIALLY_IMPLEMENTED -> 65
        EngineStatus.API_NOT_CONFIGURED -> 45
        EngineStatus.UI_ONLY -> 30
        EngineStatus.FAILED_TEST -> 20
        EngineStatus.NOT_IMPLEMENTED -> 0
    }
    val hasPassingTests = testStatus.contains("PASS", ignoreCase = true) ||
        testStatus.contains("VERIFIED", ignoreCase = true)
    val hasRoomStorage = dataStorageStatus.contains("Room", ignoreCase = true) ||
        dataStorageStatus.contains("Firestore", ignoreCase = true) ||
        dataStorageStatus.contains("SQLite", ignoreCase = true)
    val adjustedHealth = when (status) {
        EngineStatus.COMPLETE -> if (hasPassingTests && hasRoomStorage) 100 else 92
        EngineStatus.PARTIALLY_IMPLEMENTED -> (baseHealth + if (hasRoomStorage) 10 else 0).coerceAtMost(85)
        else -> baseHealth
    }

    return when (status) {
        EngineStatus.COMPLETE -> EngineAvailabilityMeta(
            availabilityLabel = "AVAILABLE",
            healthPercent = adjustedHealth,
            accentColor = NeonEmerald,
            icon = Icons.Default.CheckCircle,
            isAvailable = true
        )
        EngineStatus.PARTIALLY_IMPLEMENTED -> EngineAvailabilityMeta(
            availabilityLabel = "DEGRADED",
            healthPercent = adjustedHealth,
            accentColor = CinemaGold,
            icon = Icons.Default.Tune,
            isAvailable = true
        )
        EngineStatus.API_NOT_CONFIGURED -> EngineAvailabilityMeta(
            availabilityLabel = "API REQUIRED",
            healthPercent = adjustedHealth,
            accentColor = AdyaNeonOrange,
            icon = Icons.Default.CloudOff,
            isAvailable = false
        )
        EngineStatus.UI_ONLY -> EngineAvailabilityMeta(
            availabilityLabel = "UI ONLY",
            healthPercent = adjustedHealth,
            accentColor = RoyalPurple,
            icon = Icons.Default.Visibility,
            isAvailable = false
        )
        EngineStatus.FAILED_TEST -> EngineAvailabilityMeta(
            availabilityLabel = "FAILED",
            healthPercent = adjustedHealth,
            accentColor = CrimsonRed,
            icon = Icons.Default.Error,
            isAvailable = false
        )
        EngineStatus.NOT_IMPLEMENTED -> EngineAvailabilityMeta(
            availabilityLabel = "UNAVAILABLE",
            healthPercent = adjustedHealth,
            accentColor = CrimsonRed,
            icon = Icons.Default.Warning,
            isAvailable = false
        )
    }
}

fun EngineStatus.accentColor(): Color = when (this) {
    EngineStatus.COMPLETE -> NeonEmerald
    EngineStatus.PARTIALLY_IMPLEMENTED -> CinemaGold
    EngineStatus.UI_ONLY -> RoyalPurple
    EngineStatus.API_NOT_CONFIGURED -> AdyaNeonOrange
    EngineStatus.NOT_IMPLEMENTED -> CrimsonRed
    EngineStatus.FAILED_TEST -> CrimsonRed
}

/**
 * Formats an engine's latest execution latency in milliseconds or seconds.
 */
fun formatEngineLatency(latencyMs: Long?): String {
    if (latencyMs == null) return "—"
    return if (latencyMs >= 1000L) {
        String.format(Locale.US, "%.2f s", latencyMs / 1000.0)
    } else {
        "${latencyMs} ms"
    }
}

/**
 * Formats an engine's average execution latency across recorded telemetry runs.
 */
fun formatEngineAverageLatency(averageLatencyMs: Double?): String {
    if (averageLatencyMs == null) return "—"
    return if (averageLatencyMs >= 1000.0) {
        String.format(Locale.US, "%.2f s", averageLatencyMs / 1000.0)
    } else {
        String.format(Locale.US, "%.1f ms", averageLatencyMs)
    }
}

/**
 * Formats an engine's active elapsed uptime duration from milliseconds.
 */
fun formatEngineUptime(
    uptimeMs: Long,
    initializedAtEpochMs: Long?,
    standbyLabel: String = "Standby"
): String {
    if (initializedAtEpochMs == null && uptimeMs <= 0L) return standbyLabel
    val totalSeconds = (uptimeMs / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return when {
        hours > 0L -> "${hours}h ${minutes}m"
        minutes > 0L -> "${minutes}m ${seconds.toString().padStart(2, '0')}s"
        else -> "${totalSeconds}s"
    }
}

/**
 * Formats an engine's operational uptime percentage when telemetry has been recorded.
 */
fun formatEngineUptimePercent(uptimePercent: Double?): String? {
    if (uptimePercent == null) return null
    return String.format(Locale.US, "%.1f%%", uptimePercent.coerceIn(0.0, 100.0))
}

/**
 * Individual card representing one of the 20 independent engines in [EngineStatusDashboard].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EngineStatusCard(
    engine: EngineStatusInfo,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    detailedLogs: List<EngineTelemetryLogEntry> = emptyList(),
    isDetailedLogsExpanded: Boolean = false,
    onToggleDetailedLogs: () -> Unit = {},
    onRefreshLogs: () -> Unit = {},
    onOpenEngine: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val meta = engine.resolveAvailabilityMeta()
    val healthAlert = engine.evaluateHealthAlert()
    val animatedHealth by animateFloatAsState(
        targetValue = (meta.healthPercent / 100f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "engine_health_${engine.engineNumber}"
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(
            width = if (engine.isRunning || isExpanded || healthAlert.isAlert) 1.25.dp else 1.dp,
            color = when {
                healthAlert.isAlert -> CrimsonRed.copy(alpha = 0.8f)
                engine.isRunning -> CyberCyan.copy(alpha = 0.75f)
                isExpanded -> meta.accentColor.copy(alpha = 0.65f)
                else -> colorScheme.outline
            }
        ),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isExpanded) 4.dp else 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                role = Role.Button,
                onClickLabel = "Toggle diagnostics for Engine ${engine.engineNumber}",
                onClick = onToggleExpand
            )
            .testTag("engine_status_card_${engine.engineNumber}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row: Engine # + Name + Availability pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = meta.accentColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, meta.accentColor.copy(alpha = 0.45f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = engine.engineNumber.toString().padStart(2, '0'),
                            color = meta.accentColor,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = engine.name,
                        color = colorScheme.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = engine.category,
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        color = meta.accentColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(0.75.dp, meta.accentColor.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("engine_availability_badge_${engine.engineNumber}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = meta.icon,
                                contentDescription = null,
                                tint = meta.accentColor,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = meta.availabilityLabel,
                                color = meta.accentColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.4.sp
                            )
                        }
                    }

                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse engine details" else "Expand engine details",
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Health score bar & implementation status line
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = engine.status.displayName,
                        color = meta.accentColor,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${stringResource(R.string.engine_status_dashboard_health_label)} ${meta.healthPercent}%",
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("engine_health_text_${engine.engineNumber}")
                    )
                }
                LinearProgressIndicator(
                    progress = { animatedHealth },
                    color = meta.accentColor,
                    trackColor = colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }

            // Visual Health Alert Indicator (Green nominal -> Red when uptime < 99.9% or latency > 500ms)
            EngineHealthAlertIndicator(engine = engine)

            // Live Latency & Uptime Telemetry Strip queried from EngineTelemetry
            EngineTelemetryMetricsStrip(engine = engine)

            // Live runtime execution indicator (when running or recently executed)
            if (engine.isRunning || engine.progress > 0f || engine.executionLog.isNotBlank()) {
                Surface(
                    color = CyberCyan.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.75.dp, CyberCyan.copy(alpha = 0.40f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("engine_runtime_banner_${engine.engineNumber}")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (engine.isRunning) CyberCyan else NeonEmerald)
                                )
                                Text(
                                    text = if (engine.isRunning) {
                                        stringResource(R.string.engine_status_dashboard_running_label)
                                    } else {
                                        "LAST EXECUTION"
                                    },
                                    color = if (engine.isRunning) CyberCyan else NeonEmerald,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.5.sp
                                )
                            }
                            Text(
                                text = "${(engine.progress.coerceIn(0f, 1f) * 100).toInt()}%",
                                color = colorScheme.onSurface,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (engine.progress > 0f || engine.isRunning) {
                            LinearProgressIndicator(
                                progress = { engine.progress.coerceIn(0f, 1f) },
                                color = if (engine.isRunning) CyberCyan else NeonEmerald,
                                trackColor = colorScheme.surfaceVariant,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                        }
                        if (engine.executionLog.isNotBlank()) {
                            Text(
                                text = engine.executionLog,
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 11.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Compact subsystem telemetry pills (API / Storage / Tests)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EngineSubsystemChip(
                    icon = Icons.Default.Memory,
                    label = engine.apiStatus,
                    tint = if (engine.apiStatus.contains("NOT CONFIGURED", ignoreCase = true) ||
                        engine.apiStatus.contains("UNCONFIGURED", ignoreCase = true)
                    ) AdyaNeonOrange else CyberCyan
                )
                EngineSubsystemChip(
                    icon = Icons.Default.Storage,
                    label = engine.dataStorageStatus,
                    tint = NeonEmerald
                )
            }

            // Expandable 'Detailed Logs' panel showing last 10 telemetry & execution log entries
            EngineDetailedLogsSection(
                engineNumber = engine.engineNumber,
                logs = detailedLogs,
                isExpanded = isDetailedLogsExpanded,
                onToggleExpand = onToggleDetailedLogs,
                onRefreshLogs = onRefreshLogs
            )

            // Expandable deep diagnostics panel
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("engine_expanded_details_${engine.engineNumber}"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = colorScheme.outlineVariant)

                    EngineDetailRow(icon = Icons.Default.Build, label = "Backend", value = engine.backendStatus)
                    EngineDetailRow(icon = Icons.Default.Visibility, label = "UI Layer", value = engine.uiStatus)
                    EngineDetailRow(icon = Icons.Default.Science, label = "Verification", value = engine.testStatus)
                    EngineDetailRow(
                        icon = Icons.Default.Speed,
                        label = "Telemetry",
                        value = buildString {
                            append("Latency ")
                            append(formatEngineLatency(engine.latencyMs))
                            if (engine.telemetrySampleCount > 0) {
                                append(" (avg ")
                                append(formatEngineAverageLatency(engine.averageLatencyMs))
                                append(", ")
                                append(engine.telemetrySampleCount)
                                append(if (engine.telemetrySampleCount == 1) " run)" else " runs)")
                            }
                            append(" • Uptime ")
                            append(formatEngineUptime(engine.uptimeMs, engine.initializedAtEpochMs))
                            formatEngineUptimePercent(engine.uptimePercent)?.let { pct ->
                                append(" (")
                                append(pct)
                                append(")")
                            }
                        }
                    )

                    if (engine.implementedFeatures.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.engine_status_dashboard_implemented_heading),
                            color = NeonEmerald,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp
                        )
                        engine.implementedFeatures.take(4).forEach { feature ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = null,
                                    tint = NeonEmerald,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(12.dp)
                                )
                                Text(
                                    text = feature,
                                    color = colorScheme.onSurface,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }

                    if (engine.missingFeatures.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.engine_status_dashboard_missing_heading),
                            color = NeonAmber,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp
                        )
                        engine.missingFeatures.take(4).forEach { gap ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = NeonAmber,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(12.dp)
                                )
                                Text(
                                    text = gap,
                                    color = colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }

                    if (onOpenEngine != null) {
                        Button(
                            onClick = { onOpenEngine(engine.engineNumber) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colorScheme.primary,
                                contentColor = colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("engine_status_open_btn_${engine.engineNumber}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.engine_status_dashboard_open_engine),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EngineTelemetryMetricsStrip(
    engine: EngineStatusInfo,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val standbyText = stringResource(R.string.engine_status_dashboard_standby)
    val noRunsText = stringResource(R.string.engine_status_dashboard_no_runs)

    val latencyValue = formatEngineLatency(engine.latencyMs)
    val latencyAccent = when {
        engine.latencyMs == null -> colorScheme.onSurfaceVariant
        engine.latencyMs > HEALTH_ALERT_MAX_LATENCY_MS -> CrimsonRed
        engine.latencyMs <= 250L -> NeonEmerald
        else -> CinemaGold
    }
    val latencySubLabel = when {
        engine.telemetrySampleCount > 1 -> "avg ${formatEngineAverageLatency(engine.averageLatencyMs)}"
        engine.telemetrySampleCount == 1 -> "1 run"
        else -> noRunsText
    }

    val uptimeValue = formatEngineUptime(engine.uptimeMs, engine.initializedAtEpochMs, standbyText)
    val uptimePercentText = formatEngineUptimePercent(engine.uptimePercent)
    val uptimeAccent = when {
        engine.initializedAtEpochMs == null && engine.uptimeMs <= 0L -> colorScheme.onSurfaceVariant
        (engine.uptimePercent ?: 100.0) < HEALTH_ALERT_MIN_UPTIME_PERCENT -> CrimsonRed
        else -> NeonEmerald
    }
    val uptimeSubLabel = if (uptimePercentText != null) "$uptimePercentText avail" else "Idle"

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("engine_telemetry_row_${engine.engineNumber}"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        EngineTelemetryMetricTile(
            icon = Icons.Default.Speed,
            label = stringResource(R.string.engine_status_dashboard_latency_label),
            value = latencyValue,
            subLabel = latencySubLabel,
            accent = latencyAccent,
            modifier = Modifier
                .weight(1f)
                .testTag("engine_latency_metric_${engine.engineNumber}")
        )
        EngineTelemetryMetricTile(
            icon = Icons.Default.Schedule,
            label = stringResource(R.string.engine_status_dashboard_uptime_label),
            value = uptimeValue,
            subLabel = uptimeSubLabel,
            accent = uptimeAccent,
            modifier = Modifier
                .weight(1f)
                .testTag("engine_uptime_metric_${engine.engineNumber}")
        )
    }
}

@Composable
private fun EngineTelemetryMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    subLabel: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = label,
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = value,
                    color = accent,
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subLabel,
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EngineSubsystemChip(
    icon: ImageVector,
    label: String,
    tint: Color
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = colorScheme.surfaceVariant,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.75.dp, tint.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = label,
                color = colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EngineDetailRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(14.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label.uppercase(),
                color = colorScheme.onSurfaceVariant,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
            Text(
                text = value,
                color = colorScheme.onSurface,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
internal fun EngineStatusLoadingCard(modifier: Modifier = Modifier) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("engine_status_loading")
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CircularProgressIndicator(
                color = colorScheme.primary,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = stringResource(R.string.engine_status_dashboard_loading),
                color = colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
internal fun EngineStatusEmptyCard(
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("engine_status_empty_state")
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.FilterListOff,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = stringResource(R.string.engine_status_dashboard_empty_title),
                color = colorScheme.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.engine_status_dashboard_empty_tip),
                color = colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
            TextButton(
                onClick = onResetFilters,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("engine_status_reset_filters_btn")
            ) {
                Text(
                    text = stringResource(R.string.engine_status_dashboard_reset_filters),
                    color = colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
