package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.empire41.EmpireOperatingMode
import com.example.empire41.EmpireSubCeoRole
import com.example.empire41.OwnerAuthorityDomain
import com.example.empire41.Phase41EmpireCatalog
import com.example.empire41.Phase41EmpireOsViewModel
import com.example.empire41.Phase41EmpireUiState

/**
 * Tab 3: Honest 7-Pillar Real-World Backend, GPU, Video Storage, CDN, API, Payment & Ad Readiness Matrix
 */
@Composable
fun Phase41BackendInfraReadinessTab(
    state: Phase41EmpireUiState,
    vm: Phase41EmpireOsViewModel,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.testTag("empire41_infra_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Mandatory Technical Honesty Principle", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    Text(Phase41EmpireCatalog.TECHNICAL_HONESTY_PRINCIPLE, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        items(state.infraPillars, key = { it.pillarCode }) { pillar ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(pillar.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(
                            pillar.currentStatus,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(pillar.requirementSummary, style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Owner Action Needed: ${pillar.ownerActionNeeded}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            val domain = when (pillar.category) {
                                "PAYMENT" -> OwnerAuthorityDomain.REAL_PAYMENTS
                                "ADVERTISING", "API" -> OwnerAuthorityDomain.EXTERNAL_ACTIVITIES
                                else -> OwnerAuthorityDomain.LARGE_SPENDING
                            }
                            vm.requestOwnerGate(
                                domain = domain,
                                subCeo = EmpireSubCeoRole.TECHNOLOGY_CEO,
                                title = "Provision ${pillar.displayName}",
                                financialImpactUsd = if (domain == OwnerAuthorityDomain.LARGE_SPENDING) 500.0 else 0.0
                            )
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) { Text("Queue Owner Provisioning Gate") }
                }
            }
        }
    }
}

/**
 * Tab 4: Owner Final Authority Center (Bikash Kumar Naik)
 */
@Composable
fun Phase41OwnerFinalAuthorityTab(
    state: Phase41EmpireUiState,
    vm: Phase41EmpireOsViewModel,
    onOpenStudioRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val gov = state.governance
    LazyColumn(
        modifier = modifier.testTag("empire41_owner_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("OWNER = FINAL AUTHORITY (${gov?.ownerName ?: "Bikash Kumar Naik"})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    Text(
                        "Large spending, legal agreements, copyright clearance, real payments, and external API activities remain strictly locked under Owner authorization.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(EmpireOperatingMode.entries) { mode ->
                            FilterChip(
                                selected = gov?.empireMode == mode.code,
                                onClick = { vm.updateGovernance(mode = mode) },
                                label = { Text(mode.displayName) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onOpenStudioRoute("AI_CEO") },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text("AI CEO Center") }
                        OutlinedButton(
                            onClick = { onOpenStudioRoute("PAABXSTREEM_OTT") },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text("PaAbXstreem") }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Global Empire Safety Switches", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    EmpireSwitchRow(
                        label = "EMPIRE EMERGENCY STOP (Halts all Sub-CEOs & 10-step cycles)",
                        checked = gov?.empireEmergencyStop == true,
                        tag = "empire41_switch_emergency_stop",
                        onToggle = { vm.updateGovernance(emergencyStop = it) }
                    )
                    EmpireSwitchRow(
                        label = "Pause Autonomous 10-Step Daily Operations Loop",
                        checked = gov?.autonomousLoopPaused == true,
                        tag = "empire41_switch_pause_loop",
                        onToggle = { vm.updateGovernance(loopPaused = it) }
                    )
                    EmpireSwitchRow(
                        label = "Lock External APIs & Publishing (Safe Default ON)",
                        checked = gov?.externalActionsLocked != false,
                        tag = "empire41_switch_lock_external",
                        onToggle = { vm.updateGovernance(externalLocked = it) }
                    )
                    EmpireSwitchRow(
                        label = "Lock Financial Spending & Billing (Safe Default ON)",
                        checked = gov?.financialSpendingLocked != false,
                        tag = "empire41_switch_lock_spending",
                        onToggle = { vm.updateGovernance(spendingLocked = it) }
                    )
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Unified Empire OS Business & Health Report", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        gov?.lastUnifiedBusinessReport ?: "Tap below to generate an honest Empire report.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = { vm.generateUnifiedReport() },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("empire41_generate_report_button")
                    ) { Text("Generate Unified Empire Report") }
                }
            }
        }

        item {
            Spacer(Modifier.height(2.dp))
            Text("5 Mandatory Owner Authority Domains (Quick Queue)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                items(OwnerAuthorityDomain.entries) { domain ->
                    OutlinedButton(
                        onClick = {
                            vm.requestOwnerGate(
                                domain = domain,
                                subCeo = EmpireSubCeoRole.REVENUE_CEO,
                                title = "Review ${domain.displayTitle}",
                                financialImpactUsd = if (domain == OwnerAuthorityDomain.LARGE_SPENDING) 1000.0 else 0.0
                            )
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("empire41_queue_gate_${domain.code}")
                    ) { Text(domain.displayTitle) }
                }
            }
        }

        item {
            Text("Owner Final Authority Queue (${state.ownerGates.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(state.ownerGates, key = { it.gateId }) { gate ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "${gate.authorityDomain} • ${gate.status}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(gate.title, fontWeight = FontWeight.Bold)
                    Text(gate.justification, style = MaterialTheme.typography.bodySmall)
                    if (gate.status == "PENDING_OWNER_APPROVAL") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { vm.resolveOwnerGate(gate.gateId, approved = true) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text("Approve") }
                            OutlinedButton(
                                onClick = { vm.resolveOwnerGate(gate.gateId, approved = false) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text("Reject") }
                        }
                    } else {
                        val decisionNote = gate.ownerDecisionNote
                        if (!decisionNote.isNullOrBlank()) {
                            Text(decisionNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmpireSwitchRow(
    label: String,
    checked: Boolean,
    tag: String,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            modifier = Modifier.testTag(tag)
        )
    }
}
