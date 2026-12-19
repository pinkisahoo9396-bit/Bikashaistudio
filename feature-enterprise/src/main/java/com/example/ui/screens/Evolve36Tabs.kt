package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.evolve36.DevPermissionLevel
import com.example.evolve36.Evolve36UiState
import com.example.evolve36.Evolve36ViewModel
import com.example.evolve36.OptimizationTargetArea

@Composable
fun EvolveTechRadarTab(uiState: Evolve36UiState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("evolve36_radar_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Continuous Learning & AI Technology Radar (${uiState.techRadar.size} Domains)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Evaluates Quality, Performance, Cost, Commercial Licensing, Security, Compatibility, and Integration Difficulty from official technical references. Zero invented findings.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        items(uiState.techRadar, key = { it.radarId }) { item ->
            Card(modifier = Modifier.testTag("evolve36_radar_${item.radarId}")) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.technologyName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(item.measurableValueRecommendation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "Q:${item.qualityScore}/10 • Perf:${item.performanceScore}/10 • Cost:${item.costEfficiencyScore}/10 • Sec:${item.securityScore}/10 • Android:${item.androidCompatibilityScore}/10 • Diff:${item.integrationDifficulty}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text("License: ${item.commercialLicenseStatus} • Source: ${item.officialSourceReference}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(item.evaluationSummary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun EvolveRepairAndRollbackTab(
    uiState: Evolve36UiState,
    viewModel: Evolve36ViewModel
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("evolve36_repair_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Autonomous Development Permission Levels (1–3)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    DevPermissionLevel.entries.forEach { lvl ->
                        Text("${lvl.displayName}: ${lvl.summary}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("7-Step Self-Repair & Optimization Runner", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Captures bottleneck -> root cause -> proposed fix -> isolated test verification -> comparison -> report -> Owner approval. Failed tests are never hidden.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = {
                            viewModel.runSelfRepair(
                                area = OptimizationTargetArea.VIDEO_RENDER,
                                errorSummary = "Frame-buffer memory spike detected in 4K timeline scrubber",
                                proposedFix = "Apply bounded 64MB LRU frame pool and hardware MediaCodec decode"
                            )
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("evolve36_run_repair_button")
                    ) {
                        Text("Run 7-Step Self-Repair Proposal")
                    }
                }
            }
        }

        items(uiState.optimizationsAndRepairs, key = { it.recordId }) { rec ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.testTag("evolve36_opt_${rec.recordId}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${rec.recordType} • ${rec.targetArea}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(rec.isolatedTestResult, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    Text("Issue: ${rec.capturedErrorOrBottleneck}", style = MaterialTheme.typography.bodySmall)
                    Text("Fix: ${rec.proposedFixSummary}", style = MaterialTheme.typography.bodySmall)
                    Text("Before: ${rec.beforeMetricLabel} -> After: ${rec.afterMetricLabel}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    Text("Step ${rec.repairStepIndex}/7 • Status: ${rec.status}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
