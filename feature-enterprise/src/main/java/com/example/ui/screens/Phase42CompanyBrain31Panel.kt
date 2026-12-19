package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import com.example.tier3.brain.CompanyBrainCommandCenterSnapshot
import com.example.tier3.brain.ProjectOrchestrationReport
import java.util.Locale

/**
 * TIER 3.1 — AI COMPANY BRAIN COMMAND CENTER (All 11 Mandatory Control Panels).
 * Embedded cleanly inside the existing Supreme AI CEO dashboard (Tab 8 — Tier 3 Cinema OS)
 * so there is zero duplicate AI CEO screen and zero disruption to existing tabs.
 */
@Composable
fun Ceo42CompanyBrain31Panel(
    snapshot: CompanyBrainCommandCenterSnapshot?,
    lastOrchestrationReport: ProjectOrchestrationReport?,
    projectConcept: String,
    isBusy: Boolean,
    onRefreshBrain: () -> Unit,
    onOrchestrateProject: (title: String, objective: String) -> Unit,
    onResolveTaskApproval: (taskId: String, approved: Boolean) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("brain31_command_center_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header + Panel 1: Company Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = "Tier 3.1 AI Company Brain",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "TIER 3.1 • AI Company Brain Command Center",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "14 DEPTS • ₹0.00",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Action Buttons (Orchestrate End-to-End Brain Workflow + Refresh)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val title = projectConcept.ifBlank { "Adya: Dawn of Tomorrow" }
                        onOrchestrateProject(
                            title,
                            "Autonomous 14-department orchestration for '$title' under strict ₹0.00 budget & Owner approval gates."
                        )
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("brain31_orchestrate_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Hub,
                        contentDescription = "Orchestrate Company Brain Workflow",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Orchestrate Brain Workflow")
                }
                OutlinedButton(
                    onClick = onRefreshBrain,
                    enabled = !isBusy,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("brain31_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh Company Brain",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            lastOrchestrationReport?.let { report ->
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("brain31_last_orchestration_report")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Latest Brain Run: ${report.projectTitle} (₹${String.format(Locale.US, "%.2f", report.actualCostInr)})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = report.summaryEnglish,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (snapshot == null) {
                Text(
                    text = "Tap Orchestrate or Refresh to load all 11 AI Company Brain Command Center panels.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                // Panel 1: Company Status + Panel 7: Production Progress + Panel 9: Resource Usage + Panel 11: System Health
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("brain31_company_status_panel")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "1. Company Status & 7. Production Progress (${snapshot.productionProgressPercent}%)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = snapshot.companyStatusSummary,
                            style = MaterialTheme.typography.bodySmall
                        )
                        LinearProgressIndicator(
                            progress = { (snapshot.productionProgressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "3. Active Projects (${snapshot.activeProjectIds.size}): ${if (snapshot.activeProjectIds.isEmpty()) "None yet" else snapshot.activeProjectIds.take(3).joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "8. Quality & Knowledge Graph: ${snapshot.qualityReportsCount} QC Reports • ${snapshot.memoryEntriesCount} Shared Memory • ${snapshot.knowledgeGraphNodesCount} Graph Nodes / ${snapshot.knowledgeGraphEdgesCount} Edges",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "9. Resource Usage: ₹${String.format(Locale.US, "%.2f", snapshot.actualSpendInr)} / ₹${String.format(Locale.US, "%.2f", snapshot.budgetCapInr)} Cap • 11. System Health: ${snapshot.systemHealthScorePercent}% (${snapshot.rollbackSnapshotsCount} Rollback Snapshots, ${snapshot.recentRecoveries.size} Error Recoveries)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Panel 2: Department Status (All 14 Connected Departments)
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("brain31_dept_status_section")
                ) {
                    Text(
                        text = "2. Department Status (${snapshot.departmentStatuses.size}/14 Connected)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(snapshot.departmentStatuses, key = { it.department.code }) { dept ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = dept.department.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = dept.statusLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Tasks: ${dept.completedTasks}/${dept.totalTasks} • Blk: ${dept.blockedOrApprovalTasks} • Msg: ${dept.messagesSent}/${dept.messagesReceived}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Panel 4: Task Queue + Panel 5: Blocked Tasks
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("brain31_task_queue_section")
                ) {
                    Text(
                        text = "4. Task Queue (${snapshot.allTasks.size}) & 5. Blocked Tasks (${snapshot.blockedTasks.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (snapshot.allTasks.isEmpty()) {
                        Text(
                            text = "No orchestrated tasks yet. Tap 'Orchestrate Brain Workflow' to run full department coordination.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        snapshot.allTasks.take(6).forEach { task ->
                            Surface(
                                color = if (task.status == "BLOCKED") {
                                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("brain31_task_${task.taskId}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "[P${task.priority}] ${task.title}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = task.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = "${task.responsibleDepartment} • ${task.assignedAgent} • Retries ${task.retryCount}/${task.maxRetries}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    task.lastErrorMessage?.takeIf { it.isNotBlank() }?.let { err ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Block,
                                                contentDescription = "Blocked task reason",
                                                modifier = Modifier.size(14.dp),
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                            Text(
                                                text = err,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Panel 6: Agent Performance
                if (snapshot.agentPerformance.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("brain31_agent_perf_section")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountTree,
                                    contentDescription = "Agent Performance Metrics",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "6. Agent Performance (${snapshot.agentPerformance.size} Active Agents)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            snapshot.agentPerformance.take(4).forEach { perf ->
                                Text(
                                    text = "• ${perf.agentName}: ${perf.successRatePercent}% (${perf.completedCount} done, ${perf.failedCount} blocked/failed, ${perf.totalRetriesUsed} retries)",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }

                // Panel 10: Owner Approvals (Zero-Bypass Interactive Gate)
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("brain31_owner_approvals_section")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = "Owner Approval Gates",
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "10. Owner Approvals (${snapshot.needsOwnerApprovalTasks.size} Task Gates • ${snapshot.pendingOwnerApprovalsTotal} Total Pending)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        if (snapshot.needsOwnerApprovalTasks.isEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "No pending task approvals",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = "No task approval gates pending. Paid spend & public OTT releases stay strictly locked.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        } else {
                            snapshot.needsOwnerApprovalTasks.take(3).forEach { gatedTask ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "${gatedTask.title} (${gatedTask.responsibleDepartment} • ₹${String.format(Locale.US, "%.2f", gatedTask.estimatedCostInr)})",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onResolveTaskApproval(gatedTask.taskId, true) },
                                            enabled = !isBusy,
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("brain31_approve_task_${gatedTask.taskId}")
                                        ) {
                                            Text("Approve")
                                        }
                                        OutlinedButton(
                                            onClick = { onResolveTaskApproval(gatedTask.taskId, false) },
                                            enabled = !isBusy,
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("brain31_reject_task_${gatedTask.taskId}")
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
    }
}
