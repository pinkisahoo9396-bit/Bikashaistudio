package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.brain48.Phase48CompanyBrainUiState
import com.example.brain48.Phase48CompanyBrainViewModel
import com.example.ui.theme.*

fun LazyListScope.phase48DailyStepsTab(state: Phase48CompanyBrainUiState) {
    val completed = state.dailySteps.count { it.taskBucket == "COMPLETED" }
    val pending = state.dailySteps.count { it.taskBucket == "PENDING" }
    val failed = state.dailySteps.count { it.taskBucket == "FAILED" }
    val approvalReq = state.dailySteps.count { it.taskBucket == "APPROVAL_REQUIRED" }

    item {
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("12-STEP DAILY COMPANY OPERATIONS (A → L)", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Completed: $completed | Pending: $pending | Failed: $failed | Approval Required: $approvalReq",
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
    items(state.dailySteps, key = { it.stepKey }) { step ->
        val badgeColor = when (step.taskBucket) {
            "COMPLETED" -> NeonEmerald
            "APPROVAL_REQUIRED" -> CinemaGold
            "FAILED" -> KineRed
            else -> CyberCyan
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, StudioCardBorder),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(step.stepTitle, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(step.taskBucket, color = badgeColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Text("${step.permissionLevel} • ${step.honestStatus}", color = CinemaGold, fontSize = 10.sp)
                Text(step.resultDetail, color = TextSecondary, fontSize = 11.sp)
            }
        }
    }
}

fun LazyListScope.phase48DepartmentsTab(
    state: Phase48CompanyBrainUiState,
    onOpenRoute: (String) -> Unit
) {
    item {
        Text("16 CONNECTED AUTONOMOUS AI DEPARTMENTS", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
    items(state.departments, key = { it.deptCode }) { dept ->
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth().testTag("phase48_dept_${dept.deptCode}")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(dept.displayName, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("${dept.honestStatus} (${dept.healthPercent}%)", color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Text(dept.responsibilitiesSummary, color = TextSecondary, fontSize = 11.sp)
                Text("Permission: ${dept.permissionLevel} • Target: ${dept.measurableTarget}", color = TextMuted, fontSize = 10.sp)
                Text("Last Activity: ${dept.lastTaskSummary}", color = CyberCyan, fontSize = 11.sp)
                OutlinedButton(
                    onClick = { onOpenRoute(dept.linkedStudioRoute) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Open Department Workspace", fontSize = 11.sp)
                }
            }
        }
    }
}

fun LazyListScope.phase48TechAndResearchTab(state: Phase48CompanyBrainUiState) {
    item {
        Text("11 INDEPENDENT BIKASH TECHNOLOGY ENGINES (CLEAN-ROOM)", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
    items(state.techEngines, key = { it.engineCode }) { eng ->
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(eng.displayName, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(eng.honestStatus, color = CyberCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Text(eng.moduleCapabilitySummary, color = TextSecondary, fontSize = 11.sp)
                Text("License: ${eng.licenseAndDatasetRecord} • Infra: ${eng.externalInfraRequirement}", color = TextMuted, fontSize = 10.sp)
            }
        }
    }
    item {
        Spacer(modifier = Modifier.height(6.dp))
        Text("12 GLOBAL AI TECHNOLOGY INTELLIGENCE DOMAINS (LAWFUL PUBLIC SOURCES)", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
    items(state.researchIntel, key = { it.domainCode }) { res ->
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(res.domainTitle, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(res.honestStatus, color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Text("Comparison: ${res.capabilityComparison}", color = TextSecondary, fontSize = 11.sp)
                Text("Infra & Cost: ${res.infraAndCostProfile} • License: ${res.licenseAndSecurityNote}", color = TextMuted, fontSize = 10.sp)
            }
        }
    }
}

fun LazyListScope.phase48SelfDevAndSafetyTab(
    state: Phase48CompanyBrainUiState,
    viewModel: Phase48CompanyBrainViewModel
) {
    item {
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("3-LEVEL PERMISSION & SAFETY ARCHITECTURE", color = CinemaGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("• LEVEL 1 – AUTONOMOUS: Permitted routine research, health checks, testing & reversible reports.", color = NeonEmerald, fontSize = 11.sp)
                Text("• LEVEL 2 – CONTROLLED EXECUTION: Prepares & tests changes within budget/policy limits.", color = CyberCyan, fontSize = 11.sp)
                Text("• LEVEL 3 – OWNER APPROVAL: Mandatory Bikash Kumar Naik sign-off for financial transfers, paid GPU/subscriptions, legal agreements, ownership, external accounts, prod deploys & deletions.", color = KineOrange, fontSize = 11.sp)
                Text(state.control.selfModHonestyNote, color = TextSecondary, fontSize = 11.sp)
            }
        }
    }
    item {
        Text("SAFE SELF-DEVELOPING UPGRADE PROPOSALS (ZERO DCL)", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
    if (state.upgrades.isEmpty()) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = StudioSurface), modifier = Modifier.fillMaxWidth()) {
                Text("No upgrade proposals yet. Run 'ONE CLICK FULL SYSTEM DEVELOPMENT' on the One-Click HQ tab.", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(14.dp))
            }
        }
    } else {
        items(state.upgrades, key = { it.upgradeId }) { upg ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${upg.stageCode} • Rollback: ${upg.rollbackPointTag}", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(upg.title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("Target: ${upg.targetModule} • DCL Used: ${upg.dynamicCodeLoadingUsed}", color = TextSecondary, fontSize = 11.sp)
                    Text(upg.testVerificationNote, color = TextMuted, fontSize = 10.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (upg.stageCode == "OWNER_APPROVAL_REQUIRED") {
                            Button(onClick = { viewModel.resolveUpgrade(upg.upgradeId, true) }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                                Text("Approve CI/CD", fontSize = 11.sp)
                            }
                            OutlinedButton(onClick = { viewModel.resolveUpgrade(upg.upgradeId, false) }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                                Text("Reject", fontSize = 11.sp)
                            }
                        }
                        OutlinedButton(onClick = { viewModel.rollbackUpgrade(upg.upgradeId) }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                            Text("Rollback", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}
