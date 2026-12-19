package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mayavi35.Mayavi35UiState
import com.example.mayavi35.Mayavi35ViewModel

@Composable
fun MayaviPipelineCollaborationTab(
    uiState: Mayavi35UiState,
    viewModel: Mayavi35ViewModel
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("mayavi35_pipeline_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Autonomous Multi-Agent Collaboration & Dependency Ledger", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Shows machine-readable agent handoffs across all 18 stages, dependency tracking, revision requests, and conflict flags. Agents never fabricate completed GPU renders.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        if (uiState.stageRuns.isEmpty()) {
            item {
                Card {
                    Text(
                        text = "Launch an 18-stage production in Tab 1 to inspect per-agent handoffs, dependencies, and revision requests here.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        items(uiState.stageRuns, key = { it.stageRunId }) { run ->
            Card(modifier = Modifier.testTag("mayavi35_stage_${run.stageRunId}")) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${run.stageIndex}. ${run.stageDisplayName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(run.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    Text("Agent: ${run.assignedAgentName} • Provenance: ${run.executionProvenance}", style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = "Depends on: ${run.dependsOnStageCode ?: "ROOT"} • Retries: ${run.retryCount} • Conflict: ${run.conflictDetected}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    run.revisionRequestNote?.let { rev ->
                        Text("Revision: $rev", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    OutlinedButton(
                        onClick = { viewModel.requestStageRevision(run.stageRunId, "Quality Director requested continuity polish") },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("mayavi35_revise_${run.stageRunId}")
                    ) {
                        Text("Request Revision / Flag Conflict")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MayaviVideoSoftwareAndBvmTab(
    uiState: Mayavi35UiState,
    viewModel: Mayavi35ViewModel,
    onOpenStudioRoute: (String) -> Unit
) {
    val studioShortcuts = listOf(
        "STORY" to "Story Studio",
        "CHARACTER_DNA" to "Character DNA",
        "STORYBOARD" to "Storyboard",
        "VIDEO" to "Video Studio",
        "AUDIO" to "Music & Voice",
        "VFX" to "VFX Studio",
        "EDITOR" to "Film Editor",
        "EXPORT" to "Render & Export"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("mayavi35_video_sw_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Independent Video Software & BIKASH VISION VIDEO MODEL (BVM)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "HONEST STATUS: BVM IS RESEARCH & ARCHITECTURE ONLY (NOT TRAINED / NOT DEPLOYED). Zero mandatory commercial video API lock-in.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Connected Futuristic Studio Workspaces", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        studioShortcuts.forEach { (key, label) ->
                            AssistChip(
                                onClick = { onOpenStudioRoute(key) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("mayavi35_studio_link_${key.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        items(uiState.videoSoftwareModules, key = { it.moduleId }) { mod ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.testTag("mayavi35_sw_${mod.moduleId}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${mod.moduleCode} • ${mod.displayName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(mod.implementationStatus, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(mod.architectureSummary, style = MaterialTheme.typography.bodySmall)
                    Text("Metric: ${mod.objectiveMetricLabel}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "Commercial API Lock-In: ${mod.requiresCommercialApi} • BVM Trained: ${mod.isProprietaryModelTrained} • Deployed: ${mod.isProprietaryModelDeployed}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    if (mod.category == "BVM_ROADMAP") {
                        OutlinedButton(
                            onClick = { viewModel.updateBvmBenchmark(mod.moduleId, "Architecture spec verified locally — awaiting paid GPU") },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("mayavi35_bvm_verify_${mod.moduleId}")
                        ) {
                            Text("Log Honest Spec Check")
                        }
                    }
                }
            }
        }
    }
}
