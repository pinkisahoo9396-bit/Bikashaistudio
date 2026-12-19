package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ceo33.AiCeoUiState
import com.example.ceo33.CeoCommandViewModel
import com.example.ceo33.OwnerApprovalCategory
import java.util.Locale

@Composable
fun AiDepartmentsControlTab(
    uiState: AiCeoUiState,
    viewModel: CeoCommandViewModel
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("ceo_departments_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("12 Specialized AI Departments (A–L) — Permission Locked to Routine Operations", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        items(uiState.departments, key = { it.departmentId }) { dept ->
            Card(modifier = Modifier.testTag("ceo_dept_card_${dept.code}")) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${dept.code}. ${dept.departmentName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${dept.status} • ${dept.healthScorePercent}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Text("Agent: ${dept.assignedAgentName} • Maturity: ${dept.implementationMaturity}", style = MaterialTheme.typography.labelSmall)
                    Text(dept.missionSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Active: ${dept.activeTasksCount} • Done: ${dept.completedTasksCount} • Failed: ${dept.failedTasksCount} • Boundary: ${dept.permissionBoundary}", style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.toggleDepartmentPause(dept.departmentId) },
                            modifier = Modifier.testTag("ceo_pause_dept_${dept.code}")
                        ) {
                            Text(if (dept.status == "PAUSED") "Resume Dept" else "Pause Dept")
                        }
                        Button(
                            onClick = {
                                viewModel.dispatchDepartmentTask(
                                    departmentId = dept.departmentId,
                                    title = "Routine ${dept.departmentName} Status Check",
                                    instruction = "Run permitted routine audit for ${dept.departmentName}."
                                )
                            },
                            modifier = Modifier.testTag("ceo_run_dept_${dept.code}")
                        ) {
                            Text("Assign Task")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiTasksAndSelfImprovementTab(
    uiState: AiCeoUiState,
    viewModel: CeoCommandViewModel
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("ceo_tasks_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { viewModel.runQueueNow() },
                    modifier = Modifier.weight(1f).testTag("ceo_process_queue_button")
                ) {
                    Text("Process Task Queue")
                }
                OutlinedButton(
                    onClick = {
                        viewModel.createSelfImprovementProposal(
                            moduleName = "cinema-orchestrator",
                            issue = "Routine latency & telemetry check",
                            fix = "Add structured retry jitter and diagnostics report in isolated branch"
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("ceo_create_improvement_button")
                ) {
                    Text("Propose Code Fix")
                }
            }
        }

        item {
            Text("Orchestrated Tasks (${uiState.tasks.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        items(uiState.tasks, key = { it.taskId }) { task ->
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(task.title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(task.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Text("Dept: ${task.departmentId} • Priority: ${task.priority} • Retries: ${task.retryCount}/${task.maxRetries}", style = MaterialTheme.typography.labelSmall)
                    task.resultSummary?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    task.errorMessage?.let { Text("Error: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                }
            }
        }

        item {
            HorizontalDivider()
            Text("Phase 32 Software Self-Improvement Proposals (${uiState.softwareImprovements.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        items(uiState.softwareImprovements, key = { it.proposalId }) { prop ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("${prop.targetModule} • Branch: ${prop.isolatedBranchName}", fontWeight = FontWeight.Bold)
                    Text("Status: ${prop.status} • Tests: ${prop.automatedTestStatus} • Owner Deploy Approved: ${prop.ownerApprovedForProduction}", style = MaterialTheme.typography.labelSmall)
                    Text(prop.implementationReport, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            HorizontalDivider()
            Text("Secure Internal Agent Communication (${uiState.agentMessages.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        items(uiState.agentMessages.take(20), key = { it.messageId }) { msg ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("${msg.fromDepartmentId} → ${msg.toDepartmentId} [${msg.messageType}]", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text("${msg.subject}: ${msg.payloadSummary}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun OwnerApprovalCenterTab(
    uiState: AiCeoUiState,
    viewModel: CeoCommandViewModel
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("ceo_approvals_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Owner Approval Center — Bikash Kumar Naik", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Mandatory explicit approval for financial transactions, ad spend above limits, share issuance, legal agreements, contracts, production deployments, ownership changes, and sensitive permissions.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        if (uiState.approvals.isEmpty()) {
            item {
                Card {
                    Text(
                        text = "No pending or historical owner approvals yet. Sensitive actions automatically route here.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(uiState.approvals, key = { it.approvalId }) { appr ->
                val catLabel = OwnerApprovalCategory.fromStored(appr.category).displayName
                Card(modifier = Modifier.testTag("ceo_approval_card_${appr.approvalId}")) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(appr.title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text("${appr.status} (${appr.riskLevel})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Text("Category: $catLabel • Requested by: ${appr.requestedByAgentName}", style = MaterialTheme.typography.labelSmall)
                        Text("Risk: ${appr.riskAssessment}", style = MaterialTheme.typography.bodySmall)
                        if (appr.status == "PENDING") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.decideApproval(appr.approvalId, approved = true) },
                                    modifier = Modifier.testTag("ceo_approve_btn_${appr.approvalId}")
                                ) {
                                    Text("Approve")
                                }
                                OutlinedButton(
                                    onClick = { viewModel.decideApproval(appr.approvalId, approved = false) },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.testTag("ceo_reject_btn_${appr.approvalId}")
                                ) {
                                    Text("Reject")
                                }
                            }
                        } else {
                            Text("Decided by ${appr.decidedBy ?: "Owner"}: ${appr.ownerDecisionNote.orEmpty()}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BiReportsAndSecurityTab(
    uiState: AiCeoUiState,
    viewModel: CeoCommandViewModel
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("ceo_bi_security_tab"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Business Intelligence (Actual vs Estimate vs Forecast)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.generateReport("DAILY") }, modifier = Modifier.weight(1f).testTag("ceo_daily_report_button")) {
                            Text("Daily Report")
                        }
                        OutlinedButton(onClick = { viewModel.generateReport("MONTHLY") }, modifier = Modifier.weight(1f).testTag("ceo_monthly_report_button")) {
                            Text("Monthly Report")
                        }
                    }
                    uiState.latestReport?.let { rep ->
                        Text("[VERIFIED ACTUAL] Revenue: $${String.format(Locale.US, "%.2f", rep.verifiedRevenueUsd)} • Expenses: $${String.format(Locale.US, "%.2f", rep.verifiedExpensesUsd)} • Net P&L: $${String.format(Locale.US, "%.2f", rep.verifiedNetProfitLossUsd)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("[ESTIMATE] Open Lead Pipeline: $${String.format(Locale.US, "%.2f", rep.estimatedPipelineValueUsd)}", style = MaterialTheme.typography.bodySmall)
                        Text("[FORECAST] Next-Period Goal: $${String.format(Locale.US, "%.2f", rep.forecastMonthlyTargetUsd)} (target only)", style = MaterialTheme.typography.bodySmall)
                        Text(rep.executiveSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Firebase Cloud Sync & Zero-Trust RBAC", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(uiState.firestoreSyncSummary.lastSyncMessage, style = MaterialTheme.typography.bodySmall)
                    Text("Collections: departments, agents, tasks, task_logs, approvals, business_reports, performance_metrics, company_settings", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        item {
            Text("Immutable Security & Activity Audit Log (${uiState.auditLogs.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        items(uiState.auditLogs, key = { it.logId }) { log ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("[${log.severity}] ${log.actionType} • ${log.actor}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(log.summary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
