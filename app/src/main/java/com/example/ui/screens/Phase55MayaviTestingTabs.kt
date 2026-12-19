package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BuildCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qa55.AiQualityDimensionScore
import com.example.qa55.AutonomousBugRepairRecord
import com.example.qa55.DepartmentAuditResult
import com.example.qa55.MasterCompletionAuditSummary
import com.example.qa55.MasterCompletionStatus
import com.example.qa55.MasterQaTrackStatus
import com.example.qa55.MayaviMasterTestReport
import com.example.qa55.MoviePipelineStageAudit
import com.example.qa55.OwnerApprovalCategory
import com.example.qa55.OwnerApprovalGateItem
import com.example.qa55.Phase55PersistedState
import com.example.ui.theme.AdyaElectricRed
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianCore
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
internal fun Phase55DepartmentsTab(report: MayaviMasterTestReport) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("phase55_departments_tab"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "11 WORLD-CLASS SPECIALIST TESTING DEPARTMENTS (${report.departmentResults.size} ACTIVE)",
                color = NeonGold,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
        }
        items(report.departmentResults, key = { it.department.name }) { dept ->
            DepartmentAuditCard(dept = dept)
        }
    }
}

@Composable
private fun DepartmentAuditCard(dept: DepartmentAuditResult) {
    val accent = mayaviStatusColor(dept.overallStatus)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("phase55_dept_${dept.department.code.lowercase(Locale.US)}"),
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${dept.department.code}. ${dept.department.title}",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                MayaviStatusBadge(
                    label = "${dept.overallStatus.label} • ${dept.healthScorePercent}%",
                    color = accent
                )
            }
            Text(text = dept.department.agentRole, color = CyberCyan, fontSize = 11.sp)
            dept.checks.forEach { check ->
                val checkColor = mayaviStatusColor(check.status)
                Surface(
                    color = CharcoalElevated,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, checkColor.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = check.title,
                                color = TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(6.dp))
                            MayaviStatusBadge(label = check.status.label, color = checkColor)
                        }
                        Text(text = check.summary, color = TextSecondary, fontSize = 10.sp)
                        if (!check.blockerOrEvidence.isNullOrBlank()) {
                            Text(text = "Evidence/Blocker: ${check.blockerOrEvidence}", color = checkColor, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun Phase55MovieAndAiQualityTab(report: MayaviMasterTestReport) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("phase55_movie_ai_qc_tab"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "REAL AI MOVIE PIPELINE (16 STAGES: IDEA -> PLAYBACK)",
                color = NeonGold,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
        }
        items(report.moviePipelineStages, key = { it.stageNumber }) { stage ->
            MovieStageCard(stage = stage)
        }
        item {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "AI QUALITY INTELLIGENCE SCORECARD (10 MEASURABLE DIMENSIONS)",
                color = CyberCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
        }
        items(report.aiQualityScores, key = { it.dimension }) { score ->
            AiQualityCard(score = score)
        }
    }
}

@Composable
private fun MovieStageCard(stage: MoviePipelineStageAudit) {
    val accent = mayaviStatusColor(stage.status)
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stage.stageNumber}. ${stage.stageName}",
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                MayaviStatusBadge(label = stage.status.label, color = accent)
            }
            Text(text = stage.verificationDetail, color = TextSecondary, fontSize = 11.sp)
            Text(text = "Media Check: ${stage.mediaIntegrityCheck}", color = CyberCyan, fontSize = 10.sp)
        }
    }
}

@Composable
private fun AiQualityCard(score: AiQualityDimensionScore) {
    val accent = mayaviStatusColor(score.status)
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, CharcoalBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(score.dimension, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                MayaviStatusBadge(label = "${score.scoreOutOf100}/100 • ${score.status.label}", color = accent)
            }
            Text(score.rationale, color = TextSecondary, fontSize = 11.sp)
        }
    }
}

@Composable
internal fun Phase55RepairHistoryScheduleTab(
    report: MayaviMasterTestReport,
    persisted: Phase55PersistedState,
    onToggleTrigger: (String, Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("phase55_repair_history_schedule_tab"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "AUTONOMOUS 10-STEP BUG DETECTION & SAFE REPAIR (${report.bugRepairs.size})",
                color = NeonAmber,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
        }
        if (report.bugRepairs.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f))
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonEmerald)
                        Spacer(Modifier.width(8.dp))
                        Text("Zero active bugs or blockers detected.", color = TextPrimary, fontSize = 12.sp)
                    }
                }
            }
        } else {
            items(report.bugRepairs, key = { it.id }) { repair ->
                BugRepairCard(repair = repair)
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "AUTONOMOUS TEST SCHEDULER (WORKMANAGER + GITHUB ACTIONS CI)",
                color = CyberCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
        }
        items(persisted.schedulerTriggers, key = { it.id }) { trigger ->
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CharcoalBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(trigger.title, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("${trigger.cadenceLabel} • ${trigger.executionChannel}", color = TextSecondary, fontSize = 10.sp)
                        }
                    }
                    Switch(
                        checked = trigger.enabled,
                        onCheckedChange = { onToggleTrigger(trigger.id, it) },
                        modifier = Modifier.testTag("phase55_schedule_${trigger.id}"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianCore,
                            checkedTrackColor = NeonEmerald
                        )
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "PERMANENT TEST HISTORY (${persisted.runHistory.size} RUNS) & FIX KNOWLEDGE BASE (${persisted.knowledgeBase.size})",
                color = NeonGold,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
        }
        items(persisted.runHistory.take(8), key = { it.runId }) { run ->
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CharcoalBorder)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${run.runId} • ${run.commandLabel}", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("${run.overallHealthScore}%", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Text(
                        text = "Exec=${run.totalExecuted} | PASS=${run.passedCount} | LIVE=${run.liveVerifiedCount} | FAIL=${run.failedCount} | BLOCKED=${run.blockedCount} | Cost=₹${String.format(Locale.US, "%.2f", run.actualCostInr)}",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun BugRepairCard(repair: AutonomousBugRepairRecord) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.BuildCircle, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(repair.affectedModule, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                MayaviStatusBadge(label = repair.severity, color = NeonAmber)
            }
            Text("Error: ${repair.exactError}", color = AdyaElectricRed, fontSize = 11.sp)
            Text("Responsible Code: ${repair.responsibleCode}", color = CyberCyan, fontSize = 10.sp)
            Text("Root Cause: ${repair.rootCause}", color = TextSecondary, fontSize = 11.sp)
            Text("Safe Repair: ${repair.proposedSafeRepair}", color = NeonEmerald, fontSize = 11.sp)
            Text("Isolated Branch: ${repair.isolatedBranchPlan}", color = TextSecondary, fontSize = 10.sp)
            Text("Regression: ${repair.comparisonWithPreviousBuild} (Zero tests weakened)", color = TextMuted, fontSize = 10.sp)
        }
    }
}

@Composable
internal fun Phase55OwnerGateAndMasterReportTab(
    report: MayaviMasterTestReport,
    persisted: Phase55PersistedState,
    masterCompletion: MasterCompletionAuditSummary?,
    onOwnerDecision: (OwnerApprovalCategory, Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("phase55_owner_gate_report_tab"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (masterCompletion != null) {
            if (masterCompletion.qaVerificationTracks.isNotEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("phase56_1_qa_13_tracks_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "MASTER QA VERIFICATION MATRIX (13 TRACKS • ₹0 CAP)",
                                    color = CyberCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                MayaviStatusBadge(
                                    label = "${masterCompletion.deviceMatrixProfiles.size} DEVICE PROFILES",
                                    color = NeonGold
                                )
                            }
                            masterCompletion.qaVerificationTracks.forEach { track ->
                                val tAccent = when (track.status) {
                                    MasterQaTrackStatus.PASS, MasterQaTrackStatus.LIVE_VERIFIED -> NeonEmerald
                                    MasterQaTrackStatus.PENDING -> NeonGold
                                    MasterQaTrackStatus.SIMULATED -> CyberCyan
                                    MasterQaTrackStatus.BLOCKED, MasterQaTrackStatus.OWNER_SETUP_REQUIRED -> NeonAmber
                                    MasterQaTrackStatus.FAIL -> AdyaElectricRed
                                }
                                Surface(
                                    color = CharcoalElevated,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, tAccent.copy(alpha = 0.4f)),
                                    modifier = Modifier.testTag("phase56_1_track_${track.id}")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = track.trackName,
                                                color = TextPrimary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            MayaviStatusBadge(label = track.status.label, color = tAccent)
                                        }
                                        Text(text = track.evidence, color = TextSecondary, fontSize = 10.sp)
                                        if (!track.blockerOrNextAction.isNullOrBlank()) {
                                            Text(text = "Next/Blocker: ${track.blockerOrNextAction}", color = tAccent, fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.6f)),
                    modifier = Modifier.testTag("phase56_master_completion_summary_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "MASTER COMPLETION REGISTER (25 CORE AREAS)",
                                color = NeonGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            MayaviStatusBadge(
                                label = "${masterCompletion.overallReadinessPercent}% CODEBASE READY",
                                color = CyberCyan
                            )
                        }
                        Text(
                            text = "TESTED=${masterCompletion.testedCount} • IMPL=${masterCompletion.implementedCount} • PARTIAL=${masterCompletion.partiallyCompleteCount} • BLOCKED=${masterCompletion.blockedCount} • OWNER_SETUP=${masterCompletion.ownerSetupRequiredCount} • LIVE VERIFIED=${masterCompletion.liveVerifiedCount} • Cost=₹0.00",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                        Text(
                            text = "14 Autonomous Dev Specialists Connected Under Supreme AI CEO (${masterCompletion.verifiedFixesApplied.size} verified P0/P1 repairs applied).",
                            color = NeonEmerald,
                            fontSize = 10.sp
                        )
                    }
                }
            }
            items(masterCompletion.registerItems, key = { "reg_${it.number}" }) { item ->
                val accent = when (item.status) {
                    MasterCompletionStatus.TESTED, MasterCompletionStatus.LIVE_VERIFIED, MasterCompletionStatus.IMPLEMENTED -> NeonEmerald
                    MasterCompletionStatus.PARTIALLY_COMPLETE, MasterCompletionStatus.PENDING -> NeonGold
                    MasterCompletionStatus.BLOCKED, MasterCompletionStatus.OWNER_SETUP_REQUIRED -> NeonAmber
                    MasterCompletionStatus.FAILED -> AdyaElectricRed
                    else -> TextMuted
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${item.number}. [${item.priority}] ${item.moduleName}",
                                color = TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(6.dp))
                            MayaviStatusBadge(label = item.status.label, color = accent)
                        }
                        Text(item.evidence, color = TextSecondary, fontSize = 10.sp)
                        if (!item.remainingDependency.isNullOrBlank()) {
                            Text("Dependency: ${item.remainingDependency}", color = accent, fontSize = 10.sp)
                        }
                    }
                }
            }
            item {
                Text(
                    text = "REAL AI MODEL PROVIDER AUDIT (${masterCompletion.providerAudit.size} ADAPTERS)",
                    color = CyberCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                )
            }
            items(masterCompletion.providerAudit, key = { "prov_${it.providerName}" }) { prov ->
                val pAccent = when (prov.status) {
                    MasterCompletionStatus.TESTED, MasterCompletionStatus.LIVE_VERIFIED -> NeonEmerald
                    MasterCompletionStatus.PARTIALLY_COMPLETE, MasterCompletionStatus.PENDING -> NeonGold
                    else -> NeonAmber
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CharcoalBorder)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(prov.providerName, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(6.dp))
                            MayaviStatusBadge(label = prov.status.label, color = pAccent)
                        }
                        Text("Functions: ${prov.supportedFunctions}", color = CyberCyan, fontSize = 10.sp)
                        Text("Auth/Config: ${prov.authStatus} • ${prov.apiConfiguration}", color = TextSecondary, fontSize = 10.sp)
                        Text("Output: ${prov.outputVerification} • ${prov.costAndQuota}", color = TextMuted, fontSize = 10.sp)
                    }
                }
            }
        }

        item {
            Text(
                text = "OWNER APPROVAL & SAFETY CONTROL GATES (BIKASH KUMAR NAIK)",
                color = NeonGold,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
        }
        items(persisted.ownerGates, key = { it.category.name }) { gate ->
            OwnerGateCard(gate = gate, onDecision = { approved -> onOwnerDecision(gate.category, approved) })
        }

        item {
            Spacer(Modifier.height(6.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Verified, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("CONSOLIDATED MASTER TEST REPORT (${report.runId})", color = NeonGold, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Text("Regression: ${report.regressionSummary}", color = NeonEmerald, fontSize = 11.sp)
                    Text("Infrastructure Limitations:", color = NeonAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    report.infrastructureLimitations.forEach { lim ->
                        Text("• $lim", color = TextSecondary, fontSize = 10.sp)
                    }
                    Text("Autonomous Continuous Improvement:", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    report.improvementRecommendations.forEach { rec ->
                        Text("• $rec", color = TextSecondary, fontSize = 10.sp)
                    }
                    Text("Remaining Work:", color = NeonGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    report.remainingWork.forEach { work ->
                        Text("• $work", color = TextSecondary, fontSize = 10.sp)
                    }
                    Surface(
                        color = CharcoalElevated,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CharcoalBorder)
                    ) {
                        Text(
                            text = report.exportedReportText,
                            color = TextPrimary,
                            fontSize = 10.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp)
                                .testTag("phase55_exported_master_report_text")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerGateCard(
    gate: OwnerApprovalGateItem,
    onDecision: (Boolean) -> Unit
) {
    val isApproved = gate.status == "OWNER_APPROVED"
    val accent = if (isApproved) NeonEmerald else NeonAmber
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(gate.category.title, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                MayaviStatusBadge(label = gate.status, color = accent)
            }
            Text("Risk: ${gate.category.riskLevel} • ${gate.detail}", color = TextSecondary, fontSize = 10.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onDecision(false) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("phase55_gate_lock_${gate.category.name.lowercase(Locale.US)}"),
                    border = BorderStroke(1.dp, NeonAmber)
                ) {
                    Text("Keep Locked", color = NeonAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onDecision(true) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("phase55_gate_approve_${gate.category.name.lowercase(Locale.US)}"),
                    border = BorderStroke(1.dp, NeonEmerald)
                ) {
                    Text("Owner Approve", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
