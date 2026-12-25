package com.example.ui.screens.samyambrain

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.globalstudio.FreeResourceEntry
import com.example.globalstudio.ResourceCategory
import com.example.globalstudio.ResourceJobCheckpoint
import com.example.globalstudio.SelfResourceAccessStatus
import com.example.globalstudio.SelfResourceConstants
import com.example.globalstudio.SelfResourcefulRepository
import com.example.globalstudio.SelfResourcefulResourceCatalog
import com.example.globalstudio.SelfResourcefulRoleRegistry

@Composable
fun SelfResourcefulAiTab(
    verifiedRevenueInr: Double,
    onOpenStudioRoute: (String) -> Unit,
    onNotify: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val repo = remember(context) { SelfResourcefulRepository(context.applicationContext) }
    var jobs by remember { mutableStateOf(repo.loadJobs()) }
    var selectedFilter by remember { mutableStateOf<ResourceCategory?>(null) }
    var showCreateJob by remember { mutableStateOf(false) }

    val filteredResources = remember(selectedFilter) {
        if (selectedFilter == null) SelfResourcefulResourceCatalog.ALL_RESOURCES
        else SelfResourcefulResourceCatalog.ALL_RESOURCES.filter { it.category == selectedFilter }
    }

    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("self_resourceful_list")
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.CloudDone, contentDescription = "Self-Resourceful AI Engine", tint = MaterialTheme.colorScheme.primary)
                        Text("Self-Resourceful AI Engine", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Text(SelfResourceConstants.PRIORITY_ROADMAP_HI, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Default.Security, contentDescription = "Owner protection", tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(16.dp))
                            Text(SelfResourceConstants.SAFETY_BOUNDARY_HI, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { showCreateJob = true },
                            modifier = Modifier.weight(1f).testTag("sr_new_job_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "New chunked job", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Chunked Job")
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching { repo.exportStatusReport(verifiedRevenueInr = verifiedRevenueInr, actualExpensesInr = 0.0) }
                                    .onSuccess { f -> onNotify("Exported ${f.name} (app-private, ₹0.00).", false) }
                                    .onFailure { e -> onNotify(e.message ?: "Export failed.", true) }
                            },
                            modifier = Modifier.weight(1f).testTag("sr_export_status_btn")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = "Export status JSON", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Export JSON")
                        }
                    }
                }
            }
        }

        if (jobs.isNotEmpty()) {
            item { Text("Checkpointed Jobs & Recovery (${jobs.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
            items(jobs, key = { it.jobId }) { job ->
                CheckpointJobCard(
                    job = job,
                    onNextChunk = {
                        repo.advanceJob(job.jobId)
                            .onSuccess { u ->
                                jobs = repo.loadJobs()
                                onNotify("${u.title}: ${u.completedChunks}/${u.totalChunks} (${u.status.name})", false)
                            }
                            .onFailure { e -> onNotify(e.message ?: "Unable to advance job.", true) }
                    },
                    onFallback = {
                        repo.recoverWithFallback(job.jobId, "Quota exhausted / unavailable")
                            .onSuccess { u ->
                                jobs = repo.loadJobs()
                                onNotify(u.lastError ?: "Fallback evaluated.", u.lastError?.contains("No verified") == true)
                            }
                    },
                    onDelete = {
                        repo.deleteJob(job.jobId)
                        jobs = repo.loadJobs()
                        onNotify("Removed job '${job.title}'.", false)
                    }
                )
            }
        }

        item { Text("Verified Free-Tier Resource Discovery (${filteredResources.size}/${SelfResourcefulResourceCatalog.ALL_RESOURCES.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(selected = selectedFilter == null, onClick = { selectedFilter = null }, label = { Text("All") })
                }
                items(ResourceCategory.entries) { cat ->
                    FilterChip(selected = selectedFilter == cat, onClick = { selectedFilter = cat }, label = { Text(cat.label, maxLines = 1) })
                }
            }
        }
        items(filteredResources, key = { it.id }) { res ->
            ResourceCard(res)
        }

        item { Text("11 Autonomous AI Responsibilities", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
        items(SelfResourcefulRoleRegistry.ALL_11_ROLES, key = { it.id }) { role ->
            Card(shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Row(
                    modifier = Modifier.padding(10.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(role.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text(role.responsibilityHi, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { onOpenStudioRoute(role.linkedRoute) }) { Text("Open") }
                }
            }
        }
    }

    if (showCreateJob) {
        CreateChunkedJobDialog(
            onDismiss = { showCreateJob = false },
            onCreate = { title, resourceId, chunks ->
                val result = repo.createChunkedJob(title, resourceId, chunks)
                result.onSuccess { created ->
                    jobs = repo.loadJobs()
                    val msg = created.lastError ?: "Queued '${created.title}' (${created.totalChunks} chunks)."
                    onNotify(msg, created.lastError != null)
                }
                result.exceptionOrNull()?.message
            }
        )
    }
}

@Composable
private fun ResourceCard(res: FreeResourceEntry) {
    val isBlocked = res.accessStatus == SelfResourceAccessStatus.CARD_REQUIRED_BLOCKED_BY_ZERO_CAP
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isBlocked) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                "${res.name} • ${res.accessStatus.label}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = if (isBlocked) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
            )
            Text("Quota: ${res.quotaSummary}", style = MaterialTheme.typography.labelSmall)
            Text("Limit: ${res.limitations}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CheckpointJobCard(
    job: ResourceJobCheckpoint,
    onNextChunk: () -> Unit,
    onFallback: () -> Unit,
    onDelete: () -> Unit
) {
    val resName = SelfResourcefulResourceCatalog.byId(job.resourceId)?.name ?: job.resourceId
    val progress = job.completedChunks.toFloat() / job.totalChunks.coerceAtLeast(1).toFloat()
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${job.title} (${job.status.name})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete job", modifier = Modifier.size(20.dp))
                }
            }
            Text("$resName • ${job.completedChunks}/${job.totalChunks} chunks • Recoveries: ${job.recoveryAttempts}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            job.lastError?.let { err ->
                Text(err, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onNextChunk) { Text("Run Chunk") }
                TextButton(onClick = onFallback) { Text("Fail → Fallback") }
            }
        }
    }
}

@Composable
private fun CreateChunkedJobDialog(
    onDismiss: () -> Unit,
    onCreate: (title: String, resourceId: String, chunks: Int) -> String?
) {
    var title by remember { mutableStateOf("") }
    var selectedResId by remember { mutableStateOf("res_hf_zerogpu") }
    var chunksText by remember { mutableStateOf("4") }
    var inlineError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Checkpointed Free-Tier Job") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; inlineError = null },
                    label = { Text("Job Title (e.g. M69 Subtitle Batch)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("sr_job_title_input")
                )
                OutlinedTextField(chunksText, { chunksText = it.filter(Char::isDigit) }, label = { Text("Chunks (1–50)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Select Resource (card-required auto-routes to safe fallback)", style = MaterialTheme.typography.labelSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SelfResourcefulResourceCatalog.ALL_RESOURCES, key = { it.id }) { r ->
                        FilterChip(
                            selected = selectedResId == r.id,
                            onClick = { selectedResId = r.id },
                            label = {
                                val shortName = r.name.substringBefore(" (")
                                Text(if (r.requiresPaymentCard) "$shortName (Card)" else shortName, maxLines = 1)
                            }
                        )
                    }
                }
                inlineError?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chunks = chunksText.toIntOrNull()?.coerceIn(1, 50) ?: 4
                    val err = onCreate(title, selectedResId, chunks)
                    if (err == null) onDismiss() else inlineError = err
                },
                modifier = Modifier.testTag("sr_job_confirm_btn")
            ) { Text("Queue (₹0.00)") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
