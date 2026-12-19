package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.EngineStatusInfo
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.NeonEmerald

/**
 * Threshold constants governing the visual 'Health Alert' indicator across the 20 cinema engines.
 */
const val HEALTH_ALERT_MIN_UPTIME_PERCENT = 99.9
const val HEALTH_ALERT_MAX_LATENCY_MS = 500L

/**
 * Evaluated SLA health alert state for a single engine.
 */
data class EngineHealthAlertState(
    val isAlert: Boolean,
    val isUptimeBreached: Boolean,
    val isLatencyBreached: Boolean,
    val indicatorColor: Color,
    val statusBadge: String,
    val detailText: String
)

/**
 * Evaluates whether an engine triggers a visual Health Alert (red) or remains healthy (green).
 *
 * Triggers RED alert when:
 * - Engine uptime drops strictly below 99.9% (`uptimePercent < 99.9`), OR
 * - Engine latency strictly exceeds 500ms (`latencyMs > 500L` or `averageLatencyMs > 500.0`).
 */
fun EngineStatusInfo.evaluateHealthAlert(): EngineHealthAlertState {
    val isUptimeBreached = uptimePercent != null && uptimePercent < HEALTH_ALERT_MIN_UPTIME_PERCENT
    val isLatencyBreached = (latencyMs != null && latencyMs > HEALTH_ALERT_MAX_LATENCY_MS) ||
        (latencyMs == null && averageLatencyMs != null && averageLatencyMs > HEALTH_ALERT_MAX_LATENCY_MS.toDouble())
    val isAlert = isUptimeBreached || isLatencyBreached

    val detailText = when {
        isUptimeBreached && isLatencyBreached -> {
            val pct = formatEngineUptimePercent(uptimePercent) ?: "< 99.9%"
            val lat = latencyMs?.let { formatEngineLatency(it) } ?: formatEngineAverageLatency(averageLatencyMs)
            "Uptime $pct (< 99.9%) • Latency $lat (> 500ms)"
        }
        isUptimeBreached -> {
            val pct = formatEngineUptimePercent(uptimePercent) ?: "< 99.9%"
            "Uptime $pct below 99.9% threshold"
        }
        isLatencyBreached -> {
            val lat = latencyMs?.let { formatEngineLatency(it) } ?: formatEngineAverageLatency(averageLatencyMs)
            "Latency $lat exceeds 500ms threshold"
        }
        else -> "Nominal (≥ 99.9% uptime • ≤ 500ms latency)"
    }

    return EngineHealthAlertState(
        isAlert = isAlert,
        isUptimeBreached = isUptimeBreached,
        isLatencyBreached = isLatencyBreached,
        indicatorColor = if (isAlert) CrimsonRed else NeonEmerald,
        statusBadge = if (isAlert) "ALERT" else "HEALTHY",
        detailText = detailText
    )
}

/**
 * Per-engine visual 'Health Alert' indicator embedded in each [EngineStatusCard].
 * Smoothly transitions from green ([NeonEmerald]) to red ([CrimsonRed]) when uptime < 99.9%
 * or latency > 500ms.
 */
@Composable
fun EngineHealthAlertIndicator(
    engine: EngineStatusInfo,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val alertState = engine.evaluateHealthAlert()
    val animatedColor by animateColorAsState(
        targetValue = alertState.indicatorColor,
        animationSpec = tween(durationMillis = 240),
        label = "engine_health_alert_color_${engine.engineNumber}"
    )
    val stateWord = if (alertState.isAlert) "RED ALERT" else "GREEN HEALTHY"

    Surface(
        color = animatedColor.copy(alpha = if (alertState.isAlert) 0.16f else 0.10f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(
            width = if (alertState.isAlert) 1.dp else 0.75.dp,
            color = animatedColor.copy(alpha = if (alertState.isAlert) 0.7f else 0.4f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "Engine ${engine.engineNumber} Health Alert: $stateWord — ${alertState.detailText}"
            }
            .testTag("engine_health_alert_indicator_${engine.engineNumber}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(animatedColor.copy(alpha = 0.22f))
                    .testTag("engine_health_alert_dot_${engine.engineNumber}")
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(animatedColor)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (alertState.isAlert) Icons.Default.Warning else Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = animatedColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = stringResource(R.string.engine_status_dashboard_health_alert_title),
                        color = animatedColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp
                    )
                }
                Text(
                    text = alertState.detailText,
                    color = if (alertState.isAlert) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                color = animatedColor.copy(alpha = 0.22f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(0.75.dp, animatedColor.copy(alpha = 0.6f))
            ) {
                Text(
                    text = alertState.statusBadge,
                    color = animatedColor,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

/**
 * System-wide visual 'Health Alert' indicator in the dashboard header banner,
 * transitioning from green ([NeonEmerald]) to red ([CrimsonRed]) whenever any
 * of the 20 engines breaches uptime < 99.9% or latency > 500ms.
 */
@Composable
fun SystemHealthAlertIndicator(
    allEngines: List<EngineStatusInfo>,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val alertedEngines = allEngines.filter { it.evaluateHealthAlert().isAlert }
    val hasAlert = alertedEngines.isNotEmpty()
    val targetColor = if (hasAlert) CrimsonRed else NeonEmerald
    val animatedColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 240),
        label = "system_health_alert_color"
    )
    val summaryDetail = if (hasAlert) {
        val engineIds = alertedEngines.take(4).joinToString(", ") { "#${it.engineNumber.toString().padStart(2, '0')}" }
        val suffix = if (alertedEngines.size > 4) " +${alertedEngines.size - 4}" else ""
        "${alertedEngines.size} engine${if (alertedEngines.size == 1) "" else "s"} breached ($engineIds$suffix)"
    } else {
        stringResource(R.string.engine_status_dashboard_health_alert_all_nominal)
    }
    val stateWord = if (hasAlert) "RED ALERT" else "GREEN HEALTHY"

    Surface(
        color = animatedColor.copy(alpha = if (hasAlert) 0.16f else 0.10f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = if (hasAlert) 1.dp else 0.75.dp,
            color = animatedColor.copy(alpha = if (hasAlert) 0.7f else 0.4f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "System Health Alert: $stateWord — $summaryDetail"
            }
            .testTag("engine_status_system_health_alert")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(animatedColor.copy(alpha = 0.22f))
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(animatedColor)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = stringResource(R.string.engine_status_dashboard_health_alert_title),
                    color = animatedColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.7.sp
                )
                Text(
                    text = summaryDetail,
                    color = if (hasAlert) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                color = animatedColor.copy(alpha = 0.22f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(0.75.dp, animatedColor.copy(alpha = 0.6f))
            ) {
                Text(
                    text = if (hasAlert) "ALERT (${alertedEngines.size})" else "HEALTHY",
                    color = animatedColor,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }
    }
}
