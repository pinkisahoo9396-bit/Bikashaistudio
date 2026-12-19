package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qa57.Phase57BugDiagnosisRecord
import com.example.qa57.Phase57DashboardDomainCard
import com.example.qa57.Phase57DeviceLabProfile
import com.example.qa57.Phase57HonestStatus
import com.example.qa57.Phase57SupremeQaSnapshot
import com.example.ui.theme.AdyaElectricRed
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * PHASE 57 — SUPREME AI QA CONTROL CENTER TAB.
 * Integrated directly into the existing Supreme Mayavi QA Dashboard (zero duplicate screens).
 * Displays all 17 mandatory verification domains with runtime environment, ISO timestamp,
 * logs, evidence, 10-profile Android Device Lab, 30s QA MP4/ExoPlayer/Gallery status,
 * Tier 2 Cloud GPU audit, Autonomous Bug Doctor, Latest APK, and Latest Test Report.
 */
@Composable
internal fun Phase57CloudLabControlCenterTab(
    snapshot: Phase57SupremeQaSnapshot?,
    isRunning: Boolean,
    onRunPhase57Lab: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("phase57_cloud_lab_tab"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Header + Action Button
        item(key = "p57_hero") {
            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.65f)),
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                modifier = Modifier.testTag("phase57_hero_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    ObsidianBlack,
                                    CharcoalElevated.copy(alpha = 0.92f),
                                    ObsidianBlack
                                )
                            )
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PHASE 57 • CLOUD ANDROID LAB & QA CONTROL CENTER",
                                color = CyberCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Autonomous 10-Device Lab • Real 30s QA MP4 • ExoPlayer • Gallery • Tier 2 GPU • Safe Bug Doctor",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        MayaviStatusBadge("₹0.00 CAP", NeonEmerald)
                    }

                    if (snapshot != null) {
                        Text(
                            text = "Run ${snapshot.runId} • Env: ${snapshot.runtimeEnvironment} • UTC: ${snapshot.generatedAtIso} • Physical Device Tested: ${snapshot.physicalDeviceActuallyTested}",
                            color = TextMuted,
                            fontSize = 10.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MayaviKpiTile("PASS", "${snapshot.passCount}", NeonEmerald)
                            MayaviKpiTile("LIVE", "${snapshot.liveVerifiedCount}", CyberCyan)
                            MayaviKpiTile("FAIL", "${snapshot.failCount}", if (snapshot.failCount > 0) AdyaElectricRed else NeonEmerald)
                            MayaviKpiTile("BLOCKED", "${snapshot.blockedCount + snapshot.pendingCount}", NeonAmber)
                            MayaviKpiTile("SETUP", "${snapshot.ownerSetupCount}", NeonGold)
                        }
                    }

                    Button(
                        onClick = onRunPhase57Lab,
                        enabled = !isRunning,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("phase57_run_cloud_lab_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberCyan,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Run Phase 57 Cloud Android Lab Audit",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isRunning) "RUNNING PHASE 57 AUTONOMOUS QA LAB..." else "RUN PHASE 57 CLOUD LAB & QA MP4 AUDIT",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        if (snapshot == null) {
            item(key = "p57_empty") {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CharcoalBorder),
                    colors = CardDefaults.cardColors(containerColor = CharcoalElevated)
                ) {
                    Text(
                        text = "Tap 'RUN PHASE 57 CLOUD LAB & QA MP4 AUDIT' to execute the 10-device lab, isolated 30s QA MP4/ExoPlayer/Gallery checks, Tier 2 GPU health probe, and Bug Doctor.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
            return@LazyColumn
        }

        // Latest APK Artifact Card
        item(key = "p57_apk") {
            Card(
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.45f)),
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                modifier = Modifier.testTag("phase57_latest_apk_card")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CloudDone, contentDescription = null, tint = NeonGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("LATEST APK ARTIFACT & CI PIPELINE", color = NeonGold, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        MayaviStatusBadge(snapshot.apkArtifact.debugApkStatus.label, phase57StatusColor(snapshot.apkArtifact.debugApkStatus))
                    }
                    Text(
                        text = "App ID: ${snapshot.apkArtifact.applicationId} • v${snapshot.apkArtifact.versionName} (${snapshot.apkArtifact.versionCode}) • Artifact: ${snapshot.apkArtifact.artifactName}",
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Release APK: ${snapshot.apkArtifact.releaseApkStatus.label} — ${snapshot.apkArtifact.releaseSigningNote}",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                    Text(
                        text = "Continuous CI: ${snapshot.apkArtifact.ciWorkflowFile}",
                        color = CyberCyan,
                        fontSize = 10.sp
                    )
                }
            }
        }

        // 12 Core Subsystem Verification Cards (each with Environment, Timestamp, Logs & Evidence)
        item(key = "p57_domains_header") {
            SectionTitleRow(Icons.Default.VerifiedUser, "12 SUBSYSTEM VERIFICATION TRACKS (LIVE EVIDENCE)", NeonEmerald)
        }
        items(snapshot.domainCards, key = { it.id }) { card ->
            Phase57DomainStatusCard(card)
        }

        // 10-Profile Autonomous Android Device Lab Matrix
        item(key = "p57_devices_header") {
            SectionTitleRow(Icons.Default.Devices, "10-PROFILE AUTONOMOUS ANDROID DEVICE LAB", CyberCyan)
        }
        items(snapshot.deviceLabProfiles, key = { it.profileId }) { profile ->
            Phase57DeviceProfileCard(profile)
        }

        // Failed / Pending / Fixed Summary Card
        item(key = "p57_triage_summary") {
            Card(
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CharcoalBorder),
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                modifier = Modifier.testTag("phase57_triage_summary_card")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("FAILED, PENDING/BLOCKED & VERIFIED FIXED LEDGER", color = NeonGold, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = "Failed Tests (${snapshot.failedItems.size}): ${if (snapshot.failedItems.isEmpty()) "None" else snapshot.failedItems.joinToString(" | ")}",
                        color = if (snapshot.failedItems.isEmpty()) NeonEmerald else AdyaElectricRed,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "Pending / Blocked / Owner Setup (${snapshot.pendingOrBlockedItems.size}):",
                        color = NeonAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    snapshot.pendingOrBlockedItems.forEach { item ->
                        Text("• $item", color = TextSecondary, fontSize = 10.sp)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Verified Fixed Bugs (${snapshot.verifiedFixedBugs.size}):",
                        color = NeonEmerald,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    snapshot.verifiedFixedBugs.forEach { fix ->
                        Text("✓ $fix", color = TextPrimary, fontSize = 10.sp)
                    }
                }
            }
        }

        // Autonomous Bug Doctor & Safe Repair Proposals
        item(key = "p57_bug_doctor_header") {
            SectionTitleRow(Icons.Default.BugReport, "AUTONOMOUS BUG DOCTOR & SAFE REPAIR GOVERNANCE", NeonAmber)
        }
        items(snapshot.bugDiagnoses, key = { it.bugId }) { diag ->
            Phase57BugDiagnosisCard(diag)
        }

        // Latest Executive Test Report
        item(key = "p57_latest_report") {
            Card(
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.4f)),
                colors = CardDefaults.cardColors(containerColor = CharcoalElevated),
                modifier = Modifier.testTag("phase57_latest_report_card")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.MovieCreation, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("LATEST PHASE 57 EXECUTIVE TEST REPORT", color = CyberCyan, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Text(
                        text = snapshot.latestReportSummaryText,
                        color = TextPrimary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitleRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, accent: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(title, color = accent, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun Phase57DomainStatusCard(card: Phase57DashboardDomainCard) {
    val accent = phase57StatusColor(card.status)
    Card(
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        modifier = Modifier.testTag(card.id)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = card.title,
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                MayaviStatusBadge(card.status.label, accent)
            }
            Text(card.summary, color = TextSecondary, fontSize = 11.sp)
            Text("Evidence: ${card.evidence}", color = TextPrimary.copy(alpha = 0.88f), fontSize = 10.sp)
            Text("Env: ${card.testEnvironment} • UTC: ${card.timestampIso}", color = TextMuted, fontSize = 9.sp)
            if (card.logLines.isNotEmpty()) {
                Surface(
                    color = CharcoalElevated,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = card.logLines.joinToString("\n"),
                        color = CyberCyan.copy(alpha = 0.85f),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun Phase57DeviceProfileCard(profile: Phase57DeviceLabProfile) {
    val accent = phase57StatusColor(profile.status)
    Surface(
        color = CharcoalElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(profile.profileId)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(profile.displayName, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                MayaviStatusBadge(profile.status.label, accent)
            }
            Text(
                text = "API ${profile.apiLevel} • ${profile.resolutionPx} (${profile.densityDpi}dpi ${profile.densityBucket}) • ${profile.orientation} • RAM ${profile.ramMb}MB",
                color = CyberCyan,
                fontSize = 10.sp
            )
            Text(profile.evidence, color = TextSecondary, fontSize = 10.sp)
            Text("Target: ${profile.executionTarget} • UTC: ${profile.timestampIso}", color = TextMuted, fontSize = 9.sp)
        }
    }
}

@Composable
private fun Phase57BugDiagnosisCard(record: Phase57BugDiagnosisRecord) {
    val accent = when (record.status) {
        "VERIFIED_FIXED" -> NeonEmerald
        "BLOCKED_OWNER_APPROVAL" -> NeonGold
        "REJECTED_UNSAFE" -> AdyaElectricRed
        else -> NeonAmber
    }
    Card(
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${record.bugId} • ${record.domain}", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                MayaviStatusBadge(record.status, accent)
            }
            Text("Root Cause: ${record.rootCause}", color = TextSecondary, fontSize = 10.sp)
            Text("Isolated Fix: ${record.isolatedRepairProposal}", color = TextPrimary, fontSize = 10.sp)
            Text("Regression Gate: ${record.regressionSuiteRequired}", color = CyberCyan, fontSize = 9.sp)
            if (record.requiresOwnerApproval) {
                Text("Owner Approval Lock: ${record.ownerApprovalGateType}", color = NeonGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

internal fun phase57StatusColor(status: Phase57HonestStatus): Color = when (status) {
    Phase57HonestStatus.PASS, Phase57HonestStatus.LIVE_VERIFIED -> NeonEmerald
    Phase57HonestStatus.FAIL -> AdyaElectricRed
    Phase57HonestStatus.BLOCKED -> NeonAmber
    Phase57HonestStatus.PENDING -> NeonGold
    Phase57HonestStatus.OWNER_SETUP_REQUIRED -> NeonGold
    Phase57HonestStatus.SIMULATED -> CyberCyan
}
