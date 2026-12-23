package com.example.ui.screens.samyambrain

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.samyambrain.GeniusAgentRegistry
import com.example.samyambrain.ManagedProjectScope
import com.example.samyambrain.ResearchConfidence

@Composable
fun FutureTechDialog(
    onDismiss: () -> Unit,
    onSubmit: (field: String, topic: String, feasibility: String, costNote: String, roadmap: String, level: ResearchConfidence) -> Unit
) {
    var field by remember { mutableStateOf("Artificial Intelligence") }
    var topic by remember { mutableStateOf("") }
    var feasibility by remember { mutableStateOf("Prototype Feasible") }
    var costNote by remember { mutableStateOf("₹0.00 open-source local") }
    var roadmap by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Future Tech Research") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(field, { field = it }, label = { Text("Field (AI/Robotics/Space/Quantum/Climate)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(topic, { topic = it }, label = { Text("Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("samyam_ft_topic_input"))
                OutlinedTextField(feasibility, { feasibility = it }, label = { Text("Feasibility") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(costNote, { costNote = it }, label = { Text("Estimated Cost Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(roadmap, { roadmap = it }, label = { Text("Practical Roadmap (no hype)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(field, topic, feasibility, costNote, roadmap, ResearchConfidence.ESTIMATE)
                    onDismiss()
                },
                modifier = Modifier.testTag("samyam_ft_save_button")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun KnowledgeEntryDialog(
    onDismiss: () -> Unit,
    onSubmit: (topic: String, takeaway: String, sourceDate: String, confidence: ResearchConfidence, outcome: String) -> Unit
) {
    var topic by remember { mutableStateOf("") }
    var takeaway by remember { mutableStateOf("") }
    var sourceDate by remember { mutableStateOf("2026-12-23") }
    var outcome by remember { mutableStateOf("SUCCESS") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Knowledge / Experiment Log") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Logs project knowledge only — never claims model weights were retrained.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(topic, { topic = it }, label = { Text("Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(takeaway, { takeaway = it }, label = { Text("Lesson / Takeaway") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(sourceDate, { sourceDate = it }, label = { Text("Source Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(outcome, { outcome = it }, label = { Text("Outcome (SUCCESS/FAILURE/REFERENCE)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onSubmit(topic, takeaway, sourceDate, ResearchConfidence.VERIFIED_FACT, outcome)
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun RecordRevenueDialog(
    onDismiss: () -> Unit,
    onSubmit: (projectId: String, description: String, amountInr: Double, verified: Boolean, verificationRef: String) -> Unit
) {
    var projectId by remember { mutableStateOf("proj_cinema_core") }
    var desc by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var verified by remember { mutableStateOf(false) }
    var ref by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Revenue Entry (Verified Only)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Only entries with actual payment verification refs count toward the ₹10,00,000+ goal.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(projectId, { projectId = it }, label = { Text("Project ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(desc, { desc = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(amount, { amount = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Amount (INR)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = verified, onCheckedChange = { verified = it })
                    Text("Payment actually verified", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(ref, { ref = it }, label = { Text("Payment Verification Ref") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onSubmit(projectId, desc, amount.toDoubleOrNull() ?: 0.0, verified, ref)
                onDismiss()
            }) { Text("Record") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun EnqueueTaskDialog(
    projects: List<ManagedProjectScope>,
    onDismiss: () -> Unit,
    onSubmit: (projectId: String, title: String, agentCode: String) -> Unit
) {
    var selectedProjectId by remember { mutableStateOf(projects.firstOrNull()?.projectId ?: "proj_cinema_core") }
    var selectedAgentCode by remember { mutableStateOf(GeniusAgentRegistry.ALL_20_AGENTS.getOrNull(2)?.code ?: "AG_03_SWE") }
    var taskTitle by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enqueue Isolated Project Task") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Project Scope", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(projects, key = { it.projectId }) { p ->
                        FilterChip(
                            selected = selectedProjectId == p.projectId,
                            onClick = { selectedProjectId = p.projectId },
                            label = { Text(p.projectId.removePrefix("proj_"), maxLines = 1) }
                        )
                    }
                }
                Text("Assign Agent", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GeniusAgentRegistry.ALL_20_AGENTS, key = { it.code }) { ag ->
                        FilterChip(
                            selected = selectedAgentCode == ag.code,
                            onClick = { selectedAgentCode = ag.code },
                            label = { Text(ag.code, maxLines = 1) }
                        )
                    }
                }
                OutlinedTextField(
                    taskTitle,
                    { taskTitle = it },
                    label = { Text("Task Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("samyam_task_title_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(selectedProjectId, taskTitle, selectedAgentCode)
                    onDismiss()
                },
                modifier = Modifier.testTag("samyam_task_confirm_button")
            ) { Text("Queue Task") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun LogResearchDialog(
    onDismiss: () -> Unit,
    onSubmit: (domain: String, title: String, summary: String, confidence: ResearchConfidence, sourceDate: String, sourceNote: String) -> Unit
) {
    var domain by remember { mutableStateOf("Education") }
    var title by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var sourceNote by remember { mutableStateOf("") }
    var confidence by remember { mutableStateOf(ResearchConfidence.ESTIMATE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Responsible Research Brief") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Evidence Classification", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ResearchConfidence.entries) { c ->
                        FilterChip(
                            selected = confidence == c,
                            onClick = { confidence = c },
                            label = { Text(c.name) }
                        )
                    }
                }
                OutlinedTextField(domain, { domain = it }, label = { Text("Domain (Education/Health/Agri/etc.)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(summary, { summary = it }, label = { Text("Summary") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(sourceNote, { sourceNote = it }, label = { Text("Source Reference Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onSubmit(domain, title, summary, confidence, "2026-12-23", sourceNote.ifBlank { "Owner-provided public reference" })
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
