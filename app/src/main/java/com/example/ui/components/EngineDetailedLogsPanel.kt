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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.ui.EngineLogSeverity
import com.example.ui.EngineTelemetryLogEntry
import com.example.ui.EngineTelemetryViewModel
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBlack
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.layout.defaultMinSize

/**
 * Expandable 'Detailed Logs' panel embedded inside each [EngineStatusCard],
 * displaying the last 10 log entries retrieved via [EngineTelemetryViewModel].
 */
@Composable
fun EngineDetailedLogsSection(
    engineNumber: Int,
    logs: List<EngineTelemetryLogEntry>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onRefreshLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val cappedLogs = logs.take(EngineTelemetryViewModel.MAX_DETAILED_LOG_ENTRIES)
    val hasErrors = cappedLogs.any { it.severity == EngineLogSeverity.ERROR }
    val headerAccent = when {
        hasErrors -> CrimsonRed
        cappedLogs.isNotEmpty() -> CyberCyan
        else -> colorScheme.onSurfaceVariant
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            color = if (isExpanded) headerAccent.copy(alpha = 0.14f) else colorScheme.surfaceVariant.copy(alpha = 0.55f),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(
                width = if (isExpanded) 1.dp else 0.75.dp,
                color = if (isExpanded) headerAccent.copy(alpha = 0.55f) else colorScheme.outlineVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(
                    role = Role.Button,
                    onClickLabel = "Toggle Detailed Logs for Engine $engineNumber",
                    onClick = onToggleExpand
                )
                .testTag("engine_detailed_logs_toggle_$engineNumber")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Terminal,
                        contentDescription = null,
                        tint = headerAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(R.string.engine_status_dashboard_detailed_logs_title),
                        color = colorScheme.onSurface,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = headerAccent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "${cappedLogs.size}/${EngineTelemetryViewModel.MAX_DETAILED_LOG_ENTRIES}",
                            color = headerAccent,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) {
                            stringResource(R.string.engine_status_dashboard_detailed_logs_collapse_desc)
                        } else {
                            stringResource(R.string.engine_status_dashboard_detailed_logs_expand_desc)
                        },
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
        ) {
            Surface(
                color = ObsidianBlack,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.75.dp, headerAccent.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("engine_detailed_logs_panel_$engineNumber")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(
                                R.string.engine_status_dashboard_detailed_logs_header,
                                cappedLogs.size,
                                EngineTelemetryViewModel.MAX_DETAILED_LOG_ENTRIES
                            ),
                            color = CyberCyan,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp
                        )
                        IconButton(
                            onClick = onRefreshLogs,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("engine_detailed_logs_refresh_$engineNumber")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.engine_status_dashboard_detailed_logs_refresh_desc),
                                tint = CyberCyan,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.5f))

                    if (cappedLogs.isEmpty()) {
                        Text(
                            text = stringResource(R.string.engine_status_dashboard_detailed_logs_empty),
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            modifier = Modifier
                                .padding(vertical = 6.dp)
                                .testTag("engine_detailed_logs_empty_$engineNumber")
                        )
                    } else {
                        cappedLogs.forEachIndexed { index, entry ->
                            EngineDetailedLogRow(
                                entry = entry,
                                modifier = Modifier.testTag("engine_detailed_log_entry_${engineNumber}_$index")
                            )
                            if (index < cappedLogs.lastIndex) {
                                HorizontalDivider(
                                    color = colorScheme.outlineVariant.copy(alpha = 0.25f)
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
private fun EngineDetailedLogRow(
    entry: EngineTelemetryLogEntry,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val severityColor = entry.severity.accentColor(colorScheme.onSurfaceVariant)
    val timestampLabel = formatLogTimestamp(entry.timestampMs)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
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
                text = entry.source,
                color = colorScheme.onSurfaceVariant,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = timestampLabel,
                color = colorScheme.onSurfaceVariant,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
            )
        }
        Text(
            text = entry.message,
            color = colorScheme.onSurface,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            lineHeight = 14.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun EngineLogSeverity.accentColor(fallback: Color): Color = when (this) {
    EngineLogSeverity.ERROR -> CrimsonRed
    EngineLogSeverity.METRIC -> CyberCyan
    EngineLogSeverity.LIFECYCLE -> NeonEmerald
    EngineLogSeverity.SCALING -> CinemaGold
    EngineLogSeverity.INFO -> CinemaGold
    EngineLogSeverity.DEBUG -> fallback
}

private fun formatLogTimestamp(timestampMs: Long): String {
    if (timestampMs <= 0L) return "--:--:--"
    return SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date(timestampMs))
}
