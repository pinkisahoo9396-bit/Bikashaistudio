package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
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
import com.example.data.local.Phase38ProprietaryLabEntity
import com.example.data.local.Phase39OwnerAuthorityActionEntity
import com.example.data.local.Phase39VideoPipelineStageEntity
import com.example.studio39.OwnerAuthorityGate39

@Composable
fun Phase39VideoPipelineAndLabTab(
    stages: List<Phase39VideoPipelineStageEntity>,
    onTriggerSelfEvolve: (String) -> Unit,
    onOpenResearchLab: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 980.dp)
            .testTag("studio39_pipeline_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Autonomous Video Pipeline (10 Components) & Self-Evolving Studio",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Transparent operational split: Local Orchestration + Editing/Rendering software is active on Android; live Video/Audio synthesis awaits connected GPU workers or authorized API keys.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onTriggerSelfEvolve("VIDEO_GENERATION") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("studio39_self_evolve_button")
                        ) {
                            Text("Trigger Self-Evolution")
                        }
                        OutlinedButton(
                            onClick = onOpenResearchLab,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("studio39_open_research_lab_button")
                        ) {
                            Text("Open AI Research Lab")
                        }
                    }
                }
            }
        }

        items(stages, key = { it.stageId }) { st ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "${st.orderIndex}. ${st.componentName} [${st.operationalReadiness}]",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Layer: ${st.layerCategory} • ${st.honestyStatusDetail}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (st.operationalReadiness.contains("EXTERNAL")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                    Text(text = "GPU / API: ${st.gpuOrApiRequirement}", style = MaterialTheme.typography.bodySmall)
                    Text(text = "License & Compliance: ${st.licenseAndComplianceNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun Phase39RoadmapAndAuthorityTab(
    labs: List<Phase38ProprietaryLabEntity>,
    actions: List<Phase39OwnerAuthorityActionEntity>,
    onRequestGate: (OwnerAuthorityGate39, String, String, String) -> Unit,
    onDecideGate: (String, Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 980.dp)
            .testTag("studio39_authority_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Security & Owner Authority Center (8 Mandatory Gates)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        text = "Bikash Kumar Naik approval is strictly required for Paid APIs, GPU Spend, Purchases, Public Film Publishing, Commercial Licensing, Legal Agreements, Production Deployment, and Destructive Operations.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(OwnerAuthorityGate39.entries) { gate ->
                            OutlinedButton(
                                onClick = {
                                    onRequestGate(
                                        gate,
                                        "Verify ${gate.displayName} Request",
                                        gate.defaultImpact,
                                        "Pending Owner Verification"
                                    )
                                },
                                modifier = Modifier.testTag("studio39_gate_btn_${gate.code}")
                            ) {
                                Text(gate.displayName)
                            }
                        }
                    }
                }
            }
        }

        if (actions.isNotEmpty()) {
            item {
                Text(
                    text = "Owner Governance Queue (${actions.size} Requests)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items(actions, key = { it.actionId }) { act ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${act.actionTitle} [${act.status}]",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Gate: ${act.gateDisplayName} • Requested by: ${act.requestedByAgent} • Cost: ${act.estimatedCostLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(text = act.impactSummary, style = MaterialTheme.typography.bodySmall)
                        if (act.status == "PENDING_OWNER_APPROVAL") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onDecideGate(act.actionId, true) },
                                    modifier = Modifier.testTag("studio39_approve_gate_${act.actionId}")
                                ) {
                                    Text("Approve")
                                }
                                OutlinedButton(
                                    onClick = { onDecideGate(act.actionId, false) },
                                    modifier = Modifier.testTag("studio39_reject_gate_${act.actionId}")
                                ) {
                                    Text("Reject")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Independent Technology Roadmap (6 Programs — Honest Training Status)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        items(labs, key = { it.labId }) { lab ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = lab.programName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = lab.honestyStatusBanner,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(text = "Datasets: ${lab.datasetStrategyAndLicensing}", style = MaterialTheme.typography.bodySmall)
                    Text(text = "GPU Requirement: ${lab.gpuClusterRequirement}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
