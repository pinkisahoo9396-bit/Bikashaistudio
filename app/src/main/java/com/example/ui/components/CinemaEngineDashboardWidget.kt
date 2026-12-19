package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ecosystem.CinemaEngineRegistry
import com.example.ecosystem.CinemaEngineRegistryEntry
import com.example.ecosystem.EngineImplementationStatus
import com.example.ui.AppScreen
import com.example.ui.theme.*
import java.util.Locale

/**
 * Compact, interactive Dashboard visualizer for the 20-engine [CinemaEngineRegistry].
 * Displays a proportional status bar, IMPLEMENTED / UI_ONLY / NOT_IMPLEMENTED / API_NOT_CONFIGURED
 * breakdown chips, an interactive 20-tile status matrix, and an expandable inspector card.
 */
@Composable
fun CinemaEngineRegistryDashboardWidget(
    entries: List<CinemaEngineRegistryEntry>,
    onOpenEngineWorkspace: (AppScreen) -> Unit,
    onOpenFullRegistry: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedStatus by remember { mutableStateOf<EngineImplementationStatus?>(null) }
    var selectedEngineNumber by rememberSaveable { mutableStateOf<Int?>(entries.firstOrNull()?.engineNumber) }

    val readinessPercent = remember(entries) { CinemaEngineRegistry.computeReadinessPercent(entries) }
    val statusCounts = remember(entries) { CinemaEngineRegistry.statusCounts(entries) }
    val visibleEntries = remember(entries, selectedStatus) {
        if (selectedStatus == null) entries else entries.filter { it.status == selectedStatus }
    }
    val inspectedEntry = remember(visibleEntries, entries, selectedEngineNumber) {
        visibleEntries.find { it.engineNumber == selectedEngineNumber }
            ?: visibleEntries.firstOrNull()
            ?: entries.firstOrNull()
    }

    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(listOf(NeonGold.copy(alpha = 0.55f), CyberCyan.copy(alpha = 0.45f)))
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_cinema_registry_widget")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row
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
                        imageVector = Icons.Default.Verified,
                        contentDescription = "Cinema Engine Registry",
                        tint = NeonGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "CINEMA ENGINE REGISTRY • 20 ENGINES",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp
                        )
                        Text(
                            text = "$readinessPercent% System Readiness • Tap any tile to inspect",
                            color = CyberCyan,
                            fontSize = 10.sp
                        )
                    }
                }

                TextButton(
                    onClick = onOpenFullRegistry,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("dashboard_registry_full_btn")
                ) {
                    Text("Full View", color = NeonGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Proportional Segmented Readiness Canvas Bar
            if (entries.isNotEmpty()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .testTag("dashboard_registry_progress_bar")
                ) {
                    val total = entries.size.toFloat().coerceAtLeast(1f)
                    val gapPx = 2.dp.toPx()
                    val availableWidth = (size.width - gapPx * (entries.size - 1)).coerceAtLeast(1f)
                    val segmentWidth = availableWidth / total
                    var xOffset = 0f
                    entries.forEach { entry ->
                        drawRoundRect(
                            color = implementationStatusColor(entry.status),
                            topLeft = Offset(xOffset, 0f),
                            size = Size(segmentWidth, size.height),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        )
                        xOffset += segmentWidth + gapPx
                    }
                }
            }

            // Status Filter Chips (IMPLEMENTED, PARTIALLY_IMPLEMENTED, UI_ONLY, API_NOT_CONFIGURED, NOT_IMPLEMENTED, FAILED_TEST)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedStatus == null,
                    onClick = { selectedStatus = null },
                    label = { Text("ALL (${entries.size})", fontSize = 10.sp) },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("dashboard_registry_chip_all")
                )
                EngineImplementationStatus.entries.forEach { status ->
                    val count = statusCounts[status] ?: 0
                    val accent = implementationStatusColor(status)
                    FilterChip(
                        selected = selectedStatus == status,
                        onClick = { selectedStatus = if (selectedStatus == status) null else status },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                        },
                        label = { Text("${status.name} ($count)", fontSize = 9.sp) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("dashboard_registry_chip_${status.name.lowercase(Locale.ROOT)}")
                    )
                }
            }

            // Compact 4-column interactive 20-Engine Matrix
            if (visibleEntries.isEmpty()) {
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_registry_empty")
                ) {
                    Text(
                        text = "No engines currently in ${selectedStatus?.name ?: "selected"} state.",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    visibleEntries.chunked(4).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowItems.forEach { item ->
                                val isSelected = inspectedEntry?.engineNumber == item.engineNumber
                                val accent = implementationStatusColor(item.status)
                                Surface(
                                    color = if (isSelected) accent.copy(alpha = 0.16f) else StudioSurfaceVariant,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.2.dp else 0.5.dp,
                                        color = if (isSelected) accent else StudioCardBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { selectedEngineNumber = item.engineNumber }
                                        .testTag("dashboard_registry_tile_${item.engineNumber}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = String.format(Locale.US, "%02d", item.engineNumber),
                                                color = accent,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(accent)
                                            )
                                        }
                                        Text(
                                            text = item.name,
                                            color = TextPrimary,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.status.displayLabel,
                                            color = accent,
                                            fontSize = 8.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            repeat(4 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Inspected Engine Detail Card
            AnimatedVisibility(
                visible = inspectedEntry != null,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
            ) {
                inspectedEntry?.let { entry ->
                    val accent = implementationStatusColor(entry.status)
                    Surface(
                        color = ObsidianCore,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_registry_inspector")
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
                                Text(
                                    text = "#${entry.engineNumber} ${entry.name}",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = accent.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "${entry.status.name} • ${entry.status.displayLabel}",
                                        color = accent,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Text(
                                text = entry.configurationDetail,
                                color = TextSecondary,
                                fontSize = 10.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${entry.pipelinePhase} • ${entry.providerDependency}",
                                    color = TextMuted,
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                OutlinedButton(
                                    onClick = { onOpenEngineWorkspace(entry.targetScreen) },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("dashboard_registry_open_selected_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = "Open Engine Studio",
                                        tint = CyberCyan,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Open Studio", color = CyberCyan, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
