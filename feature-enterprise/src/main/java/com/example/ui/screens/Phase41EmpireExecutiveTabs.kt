package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.empire41.EmpireSubCeoRole
import com.example.empire41.Phase41EmpireOsViewModel
import com.example.empire41.Phase41EmpireUiState
import com.example.ott40.OttContentFormat

/**
 * Tab 1: 8 Executive Sub-CEOs & Directive Dispatch Console
 */
@Composable
fun Phase41ExecutiveSubCeosTab(
    state: Phase41EmpireUiState,
    vm: Phase41EmpireOsViewModel,
    onOpenStudioRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSubCeoCode by rememberSaveable { mutableStateOf(EmpireSubCeoRole.PRODUCTION_CEO.code) }
    var directiveTitle by rememberSaveable { mutableStateOf("Develop Original Sci-Fi Micro Drama Slate") }
    var directiveDetails by rememberSaveable { mutableStateOf("Prepare 10-minute episode story arcs with Character DNA lock for PaAbXstreem.") }
    var spendText by rememberSaveable { mutableStateOf("0") }
    var touchesExternal by rememberSaveable { mutableStateOf(false) }

    val selectedRole = EmpireSubCeoRole.entries.find { it.code == selectedSubCeoCode } ?: EmpireSubCeoRole.PRODUCTION_CEO

    LazyColumn(
        modifier = modifier.testTag("empire41_subceos_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("BIKASH AI CEO -> Executive Directive Console", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(EmpireSubCeoRole.entries) { role ->
                            FilterChip(
                                selected = role.code == selectedSubCeoCode,
                                onClick = { selectedSubCeoCode = role.code },
                                label = { Text(role.displayTitle) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = directiveTitle,
                        onValueChange = { directiveTitle = it },
                        label = { Text("Executive Directive Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("empire41_directive_title_input")
                    )
                    OutlinedTextField(
                        value = directiveDetails,
                        onValueChange = { directiveDetails = it },
                        label = { Text("Operational Instructions") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = spendText,
                            onValueChange = { spendText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Proposed Spend (USD)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("External API", style = MaterialTheme.typography.labelMedium)
                            Switch(
                                checked = touchesExternal,
                                onCheckedChange = { touchesExternal = it },
                                modifier = Modifier.testTag("empire41_directive_external_switch")
                            )
                        }
                    }
                    Button(
                        onClick = {
                            vm.dispatchDirective(
                                role = selectedRole,
                                title = directiveTitle,
                                details = directiveDetails,
                                proposedSpendUsd = spendText.toDoubleOrNull() ?: 0.0,
                                touchesExternalApi = touchesExternal
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("empire41_dispatch_directive_button")
                    ) {
                        Text("Dispatch to ${selectedRole.displayTitle}")
                    }
                }
            }
        }

        item {
            Text("8 Autonomous Executive Sub-CEOs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(state.subCeos, key = { it.subCeoCode }) { ceo ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(ceo.displayTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "${ceo.operationalStatus} • Tasks: ${ceo.delegatedTasksCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(ceo.domainMandate, style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Latest: ${ceo.lastDirectiveSummary}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { onOpenStudioRoute(ceo.linkedStudioRoute) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) { Text("Open ${ceo.displayTitle} Workspace") }
                }
            }
        }
    }
}

/**
 * Tab 2: 10-Step Autonomous Daily Operations Loop
 */
@Composable
fun Phase41AutonomousDailyLoopTab(
    state: Phase41EmpireUiState,
    vm: Phase41EmpireOsViewModel,
    modifier: Modifier = Modifier
) {
    var storyTheme by rememberSaveable { mutableStateOf("Surya Nagari: Rise of the AI Age") }
    var genre by rememberSaveable { mutableStateOf("Sci-Fi Epic") }
    var langCode by rememberSaveable { mutableStateOf("hi") }
    var selectedFormatCode by rememberSaveable { mutableStateOf(OttContentFormat.MICRO_DRAMA.code) }

    val selectedFormat = OttContentFormat.entries.find { it.code == selectedFormatCode } ?: OttContentFormat.MICRO_DRAMA
    val latestCycle = state.dailyCycles.firstOrNull()
    val latestSteps = if (latestCycle != null) {
        state.dailySteps.filter { it.cycleId == latestCycle.cycleId }.sortedBy { it.stepNumber }
    } else emptyList()

    LazyColumn(
        modifier = modifier.testTag("empire41_daily_loop_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("10-Step Autonomous Daily Operations Engine", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    Text(
                        "Executes Story -> Production -> Quality CEO -> Calendar -> PaAbXstreem Gate -> Marketing Draft -> Viewer Signals -> Honest Business Report -> Infra Scan -> Dev Lab Proposal.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = storyTheme,
                        onValueChange = { storyTheme = it },
                        label = { Text("Original Story / Daily Cycle Theme") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("empire41_cycle_theme_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = genre,
                            onValueChange = { genre = it },
                            label = { Text("Genre") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = langCode,
                            onValueChange = { langCode = it },
                            label = { Text("Lang") },
                            singleLine = true,
                            modifier = Modifier.weight(0.6f)
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(
                            listOf(
                                OttContentFormat.MICRO_DRAMA,
                                OttContentFormat.DAILY_SERIAL,
                                OttContentFormat.FEATURE_FILM,
                                OttContentFormat.WEB_SERIES
                            )
                        ) { fmt ->
                            FilterChip(
                                selected = fmt.code == selectedFormatCode,
                                onClick = { selectedFormatCode = fmt.code },
                                label = { Text(fmt.label) }
                            )
                        }
                    }
                    Button(
                        onClick = { vm.runAutonomousDailyCycle(storyTheme, selectedFormat, langCode, genre) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("empire41_run_daily_cycle_button")
                    ) {
                        Text("Run 10-Step Autonomous Daily Operations Cycle")
                    }
                }
            }
        }

        if (latestCycle != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Latest Cycle: ${latestCycle.cycleTitle}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Local Steps: ${latestCycle.stepsCompletedLocal}/10 • Quality/Owner/Infra Gated: ${latestCycle.stepsBlockedOwnerOrExternal}/10",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(latestCycle.executiveSummary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            items(latestSteps, key = { it.stepRecordId }) { step ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Step ${step.stepNumber}/10: ${step.stepTitle}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${step.assignedSubCeoCode.replace("_", " ")} • ${step.executionStatus}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(step.outputSummary, style = MaterialTheme.typography.bodySmall)
                        Text(
                            step.honestyNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
