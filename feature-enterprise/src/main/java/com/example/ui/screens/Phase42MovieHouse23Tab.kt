package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.moviehouse23.AutonomousTestingDepartmentReport
import com.example.moviehouse23.MovieHouseProductionHistoryEntry
import com.example.moviehouse23.OwnerOperatingMode
import com.example.moviehouse23.SharedMovieProjectMemory
import com.example.tier2.Tier2DeploymentStage
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Ceo42MovieHouse23Tab(
    operatingMode: OwnerOperatingMode,
    activeProject: SharedMovieProjectMemory?,
    qaReport: AutonomousTestingDepartmentReport?,
    history: List<MovieHouseProductionHistoryEntry>,
    isBusy: Boolean,
    onSelectOperatingMode: (OwnerOperatingMode) -> Unit,
    onCreateCompleteMovie: (conceptPrompt: String) -> Unit,
    onRun15TrackQa: () -> Unit,
    onResolveApprovalGate: (projectId: String, gateId: String, approved: Boolean) -> Unit = { _, _, _ -> },
    onCleanupTempStorage: () -> Unit = {}
) {
    var conceptPrompt by rememberSaveable {
        mutableStateOf("अड्या: सूर्योदय की पुकार (Adya: Call of Dawn)")
    }
    var showAll27Depts by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("mh23_root_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Master One-Click Command Card (Above-the-fold on all phone & tablet viewports)
        item(key = "mh23_master_card") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mh23_master_command_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.MovieCreation,
                            contentDescription = "Tier 2.3 Movie Production House",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Tier 2.3 • AI Movie Production House",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Supreme Director • 27 Agents • ${operatingMode.title} • ₹0.00 Cap",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = conceptPrompt,
                        onValueChange = { conceptPrompt = it },
                        label = { Text("Movie Concept / One-Click Title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mh23_concept_input")
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onCreateCompleteMovie(conceptPrompt) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("mh23_create_complete_movie_button")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "Create Complete Cinematic Movie", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("CREATE COMPLETE CINEMATIC MOVIE")
                        }
                        OutlinedButton(
                            onClick = onRun15TrackQa,
                            enabled = !isBusy,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("mh23_run_15track_qa_button")
                        ) {
                            Icon(Icons.Default.Science, contentDescription = "Run 15-Track Autonomous QA", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Run 15-Track QA (A–O)")
                        }
                    }
                }
            }
        }

        // 1B. Dedicated 3-Mode Owner Control Operating Modes Card
        item(key = "mh23_owner_modes") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mh23_owner_modes_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Owner Control Operating Mode (6 Hard Approval Locks Active)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OwnerOperatingMode.entries.forEach { mode ->
                            FilterChip(
                                selected = operatingMode == mode,
                                onClick = { onSelectOperatingMode(mode) },
                                label = { Text(mode.title) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("mh23_mode_${mode.name}")
                            )
                        }
                    }
                    Text(
                        text = operatingMode.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onCleanupTempStorage,
                        enabled = !isBusy,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("mh23_clean_storage_button")
                    ) {
                        Text("Clean Temp Cache (Preserve Completed Movies)")
                    }
                }
            }
        }

        // 2. Active Movie Production Output, Final Quality Report, Continuity & 19 Steps
        if (activeProject != null) {
            val qr = activeProject.qualityReport
            item(key = "mh23_quality_report") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mh23_quality_report_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Final Movie Quality Report",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            MovieHouseBadge("QC ${qr.qualityControlScore}/100 • ₹${String.format(Locale.US, "%.2f", qr.actualProductionCostInr)}")
                        }
                        Text("Title: ${qr.movieTitle}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("• Story: ${qr.storyCompletion}", style = MaterialTheme.typography.bodySmall)
                        Text("• Screenplay: ${qr.screenplayCompletion}", style = MaterialTheme.typography.bodySmall)
                        Text("• Character Consistency: ${qr.characterConsistency}", style = MaterialTheme.typography.bodySmall)
                        Text("• Scenes: ${qr.sceneCompletion}", style = MaterialTheme.typography.bodySmall)
                        Text("• Actual Live Images: ${qr.actualGeneratedImageCount} | Actual Live Videos: ${qr.actualGeneratedVideoCount}", style = MaterialTheme.typography.bodySmall)
                        Text("• Voice & Audio: ${qr.voiceAndAudioStatus}", style = MaterialTheme.typography.bodySmall)
                        Text("• Lip-Sync: ${qr.lipSyncStatus}", style = MaterialTheme.typography.bodySmall)
                        Text("• Editing: ${qr.editingStatus}", style = MaterialTheme.typography.bodySmall)
                        Text("• Rendering: ${qr.renderingStatus}", style = MaterialTheme.typography.bodySmall)
                        Text("• Exported MP4: ${qr.actualMp4FileLocation ?: "NONE (Zero fake MP4)"} • ${qr.mp4CodecAndResolution}", style = MaterialTheme.typography.bodySmall)
                        Text("• Playback Verification: ${qr.playbackVerification}", style = MaterialTheme.typography.bodySmall)
                        if (qr.remainingDefects.isNotEmpty()) {
                            HorizontalDivider()
                            Text(
                                text = "Remaining Honest Blockers (${qr.remainingDefects.size}):",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            qr.remainingDefects.forEach { defect ->
                                Text("• $defect", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // 3. 10-Dimension World-Class Continuity Card
            item(key = "mh23_continuity") {
                val cr = activeProject.continuityReport
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mh23_continuity_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("10-Dimension Continuity Audit", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            MovieHouseBadge("${cr.passedCount}/10 PASS")
                        }
                        Text(cr.summary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        cr.checks.forEach { chk ->
                            Text(
                                text = "${chk.checkNumber}. ${chk.dimensionName} [${chk.severity}] — ${chk.evidence}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 4. 19-Step Master Command Execution Progress
            item(key = "mh23_19steps") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mh23_19step_pipeline_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "19-Step One-Click Movie Pipeline (${activeProject.verifiedLocalArtifacts.size} Real Local Artifacts)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        activeProject.stepExecutions.forEach { exec ->
                            val sha256 = exec.outputSha256
                            val refTag = when {
                                !sha256.isNullOrBlank() -> "sha256:${sha256.take(10)}…"
                                !exec.queuedCloudJobId.isNullOrBlank() -> "queue:${exec.queuedCloudJobId}"
                                else -> exec.status.label
                            }
                            Text(
                                text = "${exec.step.stepNumber}. ${exec.step.title} [${exec.status.label}] ($refTag)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 5. 27 Specialist Production Departments (Expandable)
            item(key = "mh23_27depts") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mh23_27_departments_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "27 Specialist Production Departments (Shared Memory)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { showAll27Depts = !showAll27Depts },
                                modifier = Modifier.testTag("mh23_toggle_27depts_button")
                            ) {
                                Text(if (showAll27Depts) "Hide" else "Show 27")
                                Icon(
                                    imageVector = if (showAll27Depts) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Toggle 27 Departments"
                                )
                            }
                        }
                        Text(
                            text = "All ${activeProject.departmentAssignments.size} specialist agents synchronized on Project ID: ${activeProject.projectId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        AnimatedVisibility(visible = showAll27Depts) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                activeProject.departmentAssignments.forEach { d ->
                                    Text(
                                        text = "${d.department.number}. ${d.department.title} [${d.status.label}] — ${d.taskSummary}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Owner Approval Locks
            item(key = "mh23_owner_gates") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mh23_owner_approval_gates_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.GppGood, contentDescription = "Owner Approval Locks", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Owner Approval Gates (${activeProject.ownerApprovalGates.size} Locked)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        activeProject.ownerApprovalGates.forEach { gate ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "• [${gate.status}] ${gate.actionType.label}: ${gate.summary}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (gate.status == "OWNER_APPROVAL_REQUIRED") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onResolveApprovalGate(activeProject.projectId, gate.gateId, true) },
                                            enabled = !isBusy,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("mh23_approve_gate_${gate.gateId}")
                                        ) {
                                            Text("Approve")
                                        }
                                        OutlinedButton(
                                            onClick = { onResolveApprovalGate(activeProject.projectId, gate.gateId, false) },
                                            enabled = !isBusy,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("mh23_reject_gate_${gate.gateId}")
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
        } else {
            item(key = "mh23_empty_state") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mh23_empty_state_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Ready for One-Click Movie Production (₹0.00)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Tap 'CREATE COMPLETE CINEMATIC MOVIE' to coordinate the Supreme AI Film Director, all 27 specialist departments, the 19-step pipeline, 10-dimension continuity audit, and Final Movie Quality Report.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 7. 15-Track Autonomous World-Class Testing Department (A–O)
        if (qaReport != null) {
            item(key = "mh23_15track_qa") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mh23_15track_qa_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "15-Track QA", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("15-Track Autonomous Testing Department (A–O)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Env: ${qaReport.activeRuntimeEnvironment} • Physical Device Tested: ${if (qaReport.physicalDeviceTested) "YES" else "NO (Honest)"} • Cost: ₹0.00",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Tested: ${qaReport.testedCount} • Live: ${qaReport.liveVerifiedCount} • Setup Req: ${qaReport.ownerSetupRequiredCount} • Blocked: ${qaReport.blockedCount} • Failed: ${qaReport.failedCount}",
                            style = MaterialTheme.typography.labelSmall
                        )
                        qaReport.tracks.forEach { t ->
                            Text(
                                text = "${t.trackCode}. ${t.trackName} [${t.status.label} | ${t.environmentType.label}]",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 8. Production History
        if (history.isNotEmpty()) {
            item(key = "mh23_history") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mh23_history_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Production History (${history.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        history.take(5).forEach { h ->
                            Text(
                                text = "• ${h.title} (${h.operatingMode.title}) — QC ${h.qcScore}/100 • Local ${h.completedLocalSteps}/19 • Cost ₹0.00",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MovieHouseBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
