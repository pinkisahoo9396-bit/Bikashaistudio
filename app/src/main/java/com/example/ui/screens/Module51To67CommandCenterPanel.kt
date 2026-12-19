package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.supremeceo42.M65CommandCenterTile
import com.example.supremeceo42.M65EntertainmentCommandCenterSnapshot
import com.example.tier3.selfdev.RealityStatus

@Composable
fun Module51To67CommandCenterPanel(
    snapshot: M65EntertainmentCommandCenterSnapshot?,
    isBusy: Boolean,
    onRun25StepMoviePipeline: () -> Unit,
    onRun7StepSongProduction: () -> Unit,
    onRunZeroBugAndReleaseAudit: () -> Unit,
    onRefreshCommandCenter: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("m65_command_center_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("m65_cmd_header_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Module 51–67 • Supreme AI Entertainment Command Center",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = snapshot?.overallStatusSummary
                            ?: "Initializing Supreme Cinema Brain, 25-Step Movie Pipeline, Music Dept, PaAbXstreem, 18 Languages & Part 66 QA...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onRun25StepMoviePipeline,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("m65_cmd_run_movie_button")
                        ) {
                            Text("25-Step Movie", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onRun7StepSongProduction,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("m65_cmd_run_song_button")
                        ) {
                            Text("Song Studio", maxLines = 1)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onRunZeroBugAndReleaseAudit,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("m65_cmd_run_zero_bug_button")
                        ) {
                            Text("Part 66 Audit", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onRefreshCommandCenter,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("m65_cmd_refresh_button")
                        ) {
                            Text("Refresh M65", maxLines = 1)
                        }
                    }
                }
            }
        }

        if (snapshot != null) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("m65_cmd_release_summary_card"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "M52/64 Release State & M63 Resource Guard",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        val rel = snapshot.releaseAcceptance
                        Text(
                            text = "M64 Release: ${rel?.currentState?.code ?: "STORY_READY"} (${rel?.passedChecksCount ?: 0}/12 checks) — ${rel?.blockerReason ?: "Run 25-step pipeline to evaluate."}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        val res = snapshot.resourceEstimate
                        if (res != null) {
                            Text(
                                text = "M63 Estimate: ~${res.estimatedGpuHours}h GPU | VRAM ${res.availableVramMb}/${res.requiredVramMb} MB | Storage ${res.requiredStorageMb} MB | Fallback: ${res.fallbackModelOrRoute}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val style = snapshot.styleQualityReport
                        if (style != null) {
                            Text(
                                text = "M53 Style: ${style.styleFamily.displayName} • ${style.genre.displayName} • Hollywood Claim Permitted=${style.hollywoodLevelClaimPermitted}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(snapshot.tiles, key = { it.code }) { tile ->
                M65TileCard(tile = tile)
            }
        }
    }
}

@Composable
private fun M65TileCard(tile: M65CommandCenterTile) {
    val badgeColor = when (tile.status) {
        RealityStatus.LIVE_VERIFIED, RealityStatus.AUTOMATED_TEST_PASSED -> MaterialTheme.colorScheme.primaryContainer
        RealityStatus.IMPLEMENTED, RealityStatus.CONFIGURED, RealityStatus.IN_PROGRESS -> MaterialTheme.colorScheme.secondaryContainer
        RealityStatus.OWNER_SETUP_REQUIRED -> MaterialTheme.colorScheme.tertiaryContainer
        RealityStatus.BLOCKED, RealityStatus.FAILED -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("m65_tile_${tile.number}"),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tile.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = badgeColor,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = tile.status.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = tile.metricLine,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = tile.detailLine,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
