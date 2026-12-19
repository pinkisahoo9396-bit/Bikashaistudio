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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.Phase38CleanRoomProjectEntity
import com.example.data.local.Phase38EvolutionCycleEntity
import com.example.data.local.Phase38ProprietaryLabEntity
import com.example.mayavi38.Mayavi38UiState

@Composable
fun Mayavi38CleanRoomAndEvolutionTab(
    projects: List<Phase38CleanRoomProjectEntity>,
    evolutionCycles: List<Phase38EvolutionCycleEntity>,
    onLaunchCleanRoom: (domainCode: String, title: String, docUrl: String, requirements: String) -> Unit,
    onAdvanceStep: (String) -> Unit,
    onRunEvolution: (String) -> Unit
) {
    var titleInput by rememberSaveable { mutableStateOf("Independent Animatic Shot Composer") }
    var docUrlInput by rememberSaveable { mutableStateOf("https://huggingface.co/docs/diffusers") }
    var reqInput by rememberSaveable { mutableStateOf("Original shot composition engine with deterministic camera framing and zero proprietary code.") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 960.dp)
            .testTag("mayavi38_cleanroom_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "8-Step Clean-Room Innovation & Autonomous Development Lab",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Studies public docs -> Independent architecture -> Original Kotlin module -> Automated tests -> Benchmarks -> Mandatory Owner Approval.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("Clean-Room Feature Title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mayavi38_cleanroom_title_input")
                    )
                    OutlinedTextField(
                        value = docUrlInput,
                        onValueChange = { docUrlInput = it },
                        label = { Text("Public Documentation Reference (HTTPS)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mayavi38_cleanroom_url_input")
                    )
                    OutlinedTextField(
                        value = reqInput,
                        onValueChange = { reqInput = it },
                        label = { Text("Independent Functional Requirements") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mayavi38_cleanroom_req_input")
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onLaunchCleanRoom("CINEMATIC_EDITING", titleInput, docUrlInput, reqInput)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mayavi38_launch_cleanroom_button")
                    ) {
                        Text("Launch Clean-Room")
                    }
                    OutlinedButton(
                        onClick = { onRunEvolution("VIDEO_GENERATION") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mayavi38_run_evolution_button")
                    ) {
                        Text("Run Self-Evolution")
                    }
                }
            }
        }

        items(projects, key = { it.projectId }) { p ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${p.title} (${p.completedStepsCount}/8)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    LinearProgressIndicator(
                        progress = { p.completedStepsCount / 8f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Current Step: ${p.currentStepLabel} • Status: ${p.status}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Clean-Room Guard: Proprietary Code Copied=${p.copiesProprietaryCode} • DCL=${p.dynamicCodeLoadingUsed} • Patents/Licenses Respected=${p.respectsPatentsAndLicenses}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "AI CEO Task: ${p.ceoTaskId ?: "Pending"} • Dev Lab Proposal: ${p.evolveProposalId ?: "Pending"}",
                        style = MaterialTheme.typography.labelSmall
                    )
                    if (p.completedStepsCount < 8) {
                        OutlinedButton(
                            onClick = { onAdvanceStep(p.projectId) },
                            modifier = Modifier.testTag("mayavi38_advance_cleanroom_${p.projectId}")
                        ) {
                            Text("Advance to Step ${p.completedStepsCount + 1}/8")
                        }
                    }
                }
            }
        }

        if (evolutionCycles.isNotEmpty()) {
            item {
                Text(
                    text = "Intelligent Self-Evolution Cycles (${evolutionCycles.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(evolutionCycles, key = { it.cycleId }) { c ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "${c.proposedFeatureTitle} (${c.focusDomain})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(text = "Gap: ${c.missingCapabilityIdentified}", style = MaterialTheme.typography.bodySmall)
                        Text(text = "Plan: ${c.developmentPlanSummary}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "Verification: ${c.testVerificationResult} • Owner Approval Required: ${c.requiresOwnerApprovalForProd}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Mayavi38ProprietaryLabsTab(
    labs: List<Phase38ProprietaryLabEntity>,
    onLogExperiment: (labId: String, note: String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 960.dp)
            .testTag("mayavi38_labs_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "BIKASH PROPRIETARY TECHNOLOGY LAB — Strict Honesty Status",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "All 5 proprietary neural foundation models are NOT TRAINED / NOT DEPLOYED until licensed datasets and dedicated multi-GPU clusters are provisioned. Only the Kotlin Cinema Agent Framework runs locally.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        items(labs, key = { it.labId }) { lab ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                    Text(text = "Stage: ${lab.researchStage} • Logged Experiments: ${lab.experimentsLoggedCount}", style = MaterialTheme.typography.bodySmall)
                    Text(text = "Dataset & Licensing: ${lab.datasetStrategyAndLicensing}", style = MaterialTheme.typography.bodySmall)
                    Text(text = "GPU Requirement: ${lab.gpuClusterRequirement}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Text(text = "Benchmark Target: ${lab.latestBenchmarkNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(
                        onClick = {
                            onLogExperiment(
                                lab.labId,
                                "Updated clean-room benchmark specification & dataset licensing checklist."
                            )
                        },
                        modifier = Modifier.testTag("mayavi38_log_exp_${lab.labId}")
                    ) {
                        Text("Log Research Note")
                    }
                }
            }
        }
    }
}

@Composable
fun Mayavi38TestingAndApprovalsTab(
    state: Mayavi38UiState,
    onDecideApproval: (String, Boolean) -> Unit
) {
    val pendingCount = state.ownerApprovals.count { it.status == "PENDING" }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 960.dp)
            .testTag("mayavi38_approvals_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Automated Testing Center & Owner Approval Center",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pending Owner Approvals: $pendingCount • Security Audit Records: ${state.securityFindings.size} • Clean-Room Candidates: ${state.cleanRoomProjects.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Governance Rule: No clean-room module, self-evolution upgrade, or paid GPU action can enter production without explicit approval from Bikash Kumar Naik.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (state.ownerApprovals.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Text(
                        text = "No pending Owner approvals yet. Advance a Clean-Room project to Step 8 or run a Self-Evolution cycle to queue an approval.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(state.ownerApprovals, key = { it.approvalId }) { appr ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${appr.title} [${appr.status}]",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Category: ${appr.category} • Risk: ${appr.riskLevel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Text(text = appr.details, style = MaterialTheme.typography.bodySmall)
                        if (appr.status == "PENDING") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onDecideApproval(appr.approvalId, true) },
                                    modifier = Modifier.testTag("mayavi38_approve_${appr.approvalId}")
                                ) {
                                    Text("Approve")
                                }
                                OutlinedButton(
                                    onClick = { onDecideApproval(appr.approvalId, false) },
                                    modifier = Modifier.testTag("mayavi38_reject_${appr.approvalId}")
                                ) {
                                    Text("Reject")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
