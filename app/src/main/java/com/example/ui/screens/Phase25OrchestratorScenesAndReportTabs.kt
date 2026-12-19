package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.Phase25SceneMatrixEntity
import com.example.orchestrator25.OrchestratorStepStatus
import com.example.orchestrator25.Phase25UiState
import com.example.ui.components.export17.Media3MoviePreviewPlayer
import com.example.ui.theme.AdyaElectricRed
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CinemaGold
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

/**
 * Tab 3: Scene-by-Scene Video Production Manager.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Phase25SceneManagerTab(
    uiState: Phase25UiState,
    onApproveScene: (Int) -> Unit,
    onRetryOrGenerateScene: (Int) -> Unit
) {
    var previewScene by remember { mutableStateOf<Phase25SceneMatrixEntity?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("phase25_scene_manager_tab"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Phase25SectionCard(
                title = "Scene-by-Scene Production Manager",
                subtitle = "Generate, preview, approve, or retry individual scenes. A complete movie is never claimed until all required scenes and final MP4 rendering succeed."
            ) {
                val report = uiState.productionReport
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricBadge("Total", "${uiState.scenes.size}", CyberCyan, Modifier.weight(1f))
                    MetricBadge("Done", "${report?.completedScenes ?: 0}", NeonEmerald, Modifier.weight(1f))
                    MetricBadge("Blocked", "${report?.blockedScenes ?: 0}", NeonAmber, Modifier.weight(1f))
                    MetricBadge("Failed", "${report?.failedScenes ?: 0}", AdyaElectricRed, Modifier.weight(1f))
                }
            }
        }

        if (uiState.scenes.isEmpty()) {
            item {
                Surface(
                    color = ObsidianBlack,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CharcoalBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Scene matrix populates automatically once Step 7 (Scene Breakdown) processes your screenplay.",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(uiState.scenes, key = { it.sceneMatrixId }) { scene ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase25_scene_card_${scene.sceneNumber}"),
                    colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (scene.isApproved) NeonEmerald else CharcoalBorder
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "SCENE ${scene.sceneNumber} • ${scene.sceneTitle}",
                                color = NeonGold,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Phase25StatusBadge(status = OrchestratorStepStatus.fromStored(scene.finalSceneStatus))
                        }

                        if (scene.sceneDescription.isNotBlank()) {
                            Text(
                                text = scene.sceneDescription,
                                color = TextPrimary,
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            text = "Characters: ${scene.characterListCsv.ifBlank { "Unassigned" }}",
                            color = CyberCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (scene.dialogueSummary.isNotBlank()) {
                            Text(
                                text = "Dialogue: ${scene.dialogueSummary}",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Camera: ${scene.cameraDirection}",
                            color = TextMuted,
                            fontSize = 11.sp
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Phase25RawStatusChip("Image", scene.imageStatus)
                            Phase25RawStatusChip("Video", scene.videoStatus)
                            Phase25RawStatusChip("Voice", scene.voiceStatus)
                            Phase25RawStatusChip("Music", scene.musicStatus)
                            Phase25RawStatusChip("VFX", scene.vfxStatus)
                            Phase25RawStatusChip("Final", scene.finalSceneStatus)
                        }

                        val sceneError = scene.lastError
                        if (!sceneError.isNullOrBlank()) {
                            Text(
                                text = sceneError,
                                color = NeonAmber,
                                fontSize = 11.sp
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onRetryOrGenerateScene(scene.sceneNumber) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("phase25_scene_retry_${scene.sceneNumber}"),
                                contentPadding = PaddingValues(horizontal = 6.dp),
                                border = BorderStroke(1.dp, CyberCyan)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp), tint = CyberCyan)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Generate", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { previewScene = scene },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("phase25_scene_preview_${scene.sceneNumber}"),
                                contentPadding = PaddingValues(horizontal = 6.dp),
                                border = BorderStroke(1.dp, CharcoalBorder)
                            ) {
                                Icon(Icons.Default.Preview, contentDescription = null, modifier = Modifier.size(15.dp), tint = TextPrimary)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Preview", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { onApproveScene(scene.sceneNumber) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("phase25_scene_approve_${scene.sceneNumber}"),
                                contentPadding = PaddingValues(horizontal = 6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (scene.isApproved) NeonEmerald else NeonGold,
                                    contentColor = ObsidianCore
                                )
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (scene.isApproved) "Approved" else "Approve", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    val sceneToPreview = previewScene
    if (sceneToPreview != null) {
        AlertDialog(
            onDismissRequest = { previewScene = null },
            containerColor = ObsidianBlack,
            title = {
                Text(
                    text = "Scene ${sceneToPreview.sceneNumber} Preview — ${sceneToPreview.sceneTitle}",
                    color = NeonGold,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Description: ${sceneToPreview.sceneDescription}", color = TextPrimary, fontSize = 12.sp)
                    Text("Characters: ${sceneToPreview.characterListCsv.ifBlank { "Unassigned" }}", color = CyberCyan, fontSize = 12.sp)
                    Text("Camera: ${sceneToPreview.cameraDirection}", color = TextSecondary, fontSize = 12.sp)
                    Text("Dialogue: ${sceneToPreview.dialogueSummary.ifBlank { "Pending dialogue" }}", color = TextSecondary, fontSize = 12.sp)
                    HorizontalDivider(color = CharcoalBorder)
                    Text(
                        text = "Linked Video Asset: ${sceneToPreview.linkedVideoAssetId ?: "Not generated (API NOT CONFIGURED)"}",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "Linked Audio Clips: ${sceneToPreview.linkedAudioClipIdsCsv.ifBlank { "Not generated (API NOT CONFIGURED)" }}",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { previewScene = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Close", color = NeonGold, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

/**
 * Tab 4: Job Queue, Provider Routing Security, Asset Vault & History Log.
 */
@Composable
internal fun Phase25QueueAndVaultTab(
    uiState: Phase25UiState,
    onSelectJob: (String) -> Unit,
    onUpdateBackendUrl: (String) -> Unit,
    onSaveBackendUrl: () -> Unit,
    onRefreshProviders: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("phase25_queue_vault_tab"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Phase25SectionCard(
                title = "Real AI Provider Routing & Security",
                subtitle = "No secrets in APK. Third-party video, image, voice, music & lip-sync providers require a trusted HTTPS backend with server-side credentials. Google AI Pro does NOT include third-party API access."
            ) {
                OutlinedTextField(
                    value = uiState.trustedBackendUrlDraft,
                    onValueChange = onUpdateBackendUrl,
                    label = { Text("Trusted HTTPS Backend URL (Optional)") },
                    placeholder = { Text("https://api.your-studio-backend.example") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase25_backend_url_input"),
                    colors = phase25TextFieldColors()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onSaveBackendUrl,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("phase25_save_backend_url_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = ObsidianCore)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save HTTPS Endpoint", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onRefreshProviders,
                        modifier = Modifier.heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, CyberCyan)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Re-check providers", tint = CyberCyan)
                    }
                }

                uiState.providerRoutes.forEach { route ->
                    Surface(
                        color = CharcoalElevated,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CharcoalBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${route.capabilityDomain.displayLabel} • ${route.displayName}",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Phase25StatusBadge(status = route.status)
                            }
                            Text(
                                text = route.detailMessage,
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        val vault = uiState.assetVault
        if (vault != null) {
            item {
                Phase25SectionCard(
                    title = "Verified Asset Vault",
                    subtitle = "Counts reflect persisted Room records & verified on-disk files only — zero fabricated placeholders."
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricBadge("Chars", "${vault.characterProfilesCount}", NeonEmerald, Modifier.weight(1f))
                        MetricBadge("Locked", "${vault.lockedCharactersCount}", CinemaGold, Modifier.weight(1f))
                        MetricBadge("Refs", "${vault.referenceImagesCount}", CyberCyan, Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricBadge("Videos", "${vault.verifiedVideoClipsCount}", NeonAmber, Modifier.weight(1f))
                        MetricBadge("Voice", "${vault.verifiedVoiceAssetsCount}", NeonAmber, Modifier.weight(1f))
                        MetricBadge("Music", "${vault.verifiedMusicAssetsCount}", NeonAmber, Modifier.weight(1f))
                    }
                    Text(
                        text = "Approved Edit Versions Preserved: ${vault.preservedApprovedEditVersionsCount} • Timeline Clips: ${vault.timelineClipsCount} • SFX: ${vault.verifiedSoundEffectsCount}",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }

        if (uiState.jobs.isNotEmpty()) {
            item {
                Phase25SectionCard(
                    title = "Persistent Production Job Queue (${uiState.jobs.size})",
                    subtitle = "Tap any job to switch telemetry. Duplicate active jobs are prevented automatically."
                ) {
                    uiState.jobs.forEach { job ->
                        val isSelected = job.jobId == uiState.selectedJobId
                        Surface(
                            onClick = { onSelectJob(job.jobId) },
                            color = if (isSelected) CharcoalElevated else ObsidianCore,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (isSelected) NeonGold else CharcoalBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = job.movieTitle,
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${job.jobId} • ${job.language} • ${job.targetDurationMinutes}m",
                                        color = TextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                                Phase25StatusBadge(status = OrchestratorStepStatus.fromStored(job.overallStatus))
                            }
                        }
                    }
                }
            }
        }

        item {
            Phase25SectionCard(
                title = "Task History & Error Diagnostics (${uiState.history.size})",
                subtitle = "Chronological immutable audit log persisted in Room."
            ) {
                if (uiState.history.isEmpty()) {
                    Text("No orchestration history logged yet.", color = TextSecondary, fontSize = 12.sp)
                } else {
                    uiState.history.take(30).forEach { entry ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${entry.eventType}${entry.stepNumber?.let { " • Step $it" } ?: ""}",
                                    color = NeonGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = entry.newStatus,
                                    color = CyberCyan,
                                    fontSize = 10.sp
                                )
                            }
                            Text(
                                text = entry.message,
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                            HorizontalDivider(color = CharcoalBorder, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tab 5: Truthful Final Production Report.
 */
@Composable
internal fun Phase25ProductionReportTab(
    uiState: Phase25UiState,
    onRefreshReport: () -> Unit,
    onOpenFilmEditor: () -> Unit
) {
    val report = uiState.productionReport

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("phase25_report_tab"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (report == null) {
            item {
                Phase25SectionCard(
                    title = "Final Production Report",
                    subtitle = "Start a movie production job in Control Center to generate a live truthful production report."
                ) {
                    Text(
                        text = "No production job selected.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            item {
                Phase25SectionCard(
                    title = "Final Production Report — ${report.movieTitle}",
                    subtitle = "Job ${report.jobId} • Verified telemetry only. No fake MP4s, no invented costs."
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (report.isCompleteMovieAvailable) "COMPLETE MOVIE VERIFIED" else "MOVIE INCOMPLETE / IN PROGRESS",
                            color = if (report.isCompleteMovieAvailable) NeonEmerald else NeonAmber,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.testTag("phase25_report_completion_badge")
                        )
                        Phase25StatusBadge(status = report.renderingStatus)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricBadge("Total Scenes", "${report.totalScenes}", CyberCyan, Modifier.weight(1f))
                        MetricBadge("Completed", "${report.completedScenes}", NeonEmerald, Modifier.weight(1f))
                        MetricBadge("Failed", "${report.failedScenes}", AdyaElectricRed, Modifier.weight(1f))
                        MetricBadge("Blocked", "${report.blockedScenes}", NeonAmber, Modifier.weight(1f))
                    }

                    HorizontalDivider(color = CharcoalBorder)
                    ReportLine("Generated Images (Verified)", "${report.generatedImagesCount}")
                    ReportLine("Generated Videos (Verified)", "${report.generatedVideoClipsCount}")
                    ReportLine("Generated Voice Tracks (Verified)", "${report.generatedVoiceAssetsCount}")
                    ReportLine("Music & Sound Assets (Verified)", "${report.musicAndSoundAssetsCount}")
                    ReportLine("Rendering Status", "${report.renderingStatus.displayLabel} — ${report.renderingDetail}")
                    val finalMp4Loc = report.finalMp4Location
                    ReportLine(
                        "Final MP4 File Location",
                        if (report.isVerifiedRealMp4OnDisk && !finalMp4Loc.isNullOrBlank()) {
                            finalMp4Loc
                        } else {
                            "Not available (no real verified H.264/AAC MP4 rendered on disk)"
                        }
                    )
                    ReportLine(
                        "Total Actual Cost",
                        report.totalActualCostUsd?.let { String.format(Locale.US, "$%.2f USD (verified)", it) }
                            ?: "Not recorded (no verified provider billing charge)"
                    )

                    Surface(
                        color = CharcoalElevated,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CharcoalBorder)
                    ) {
                        Text(
                            text = report.costDisclosure,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    if (report.isVerifiedRealMp4OnDisk && !report.finalMp4Location.isNullOrBlank()) {
                        Media3MoviePreviewPlayer(
                            mp4PathOrUri = report.finalMp4Location,
                            movieTitle = report.movieTitle
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRefreshReport,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("phase25_refresh_report_button"),
                            border = BorderStroke(1.dp, CyberCyan)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = CyberCyan)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Refresh Report", color = CyberCyan, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onOpenFilmEditor,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = ObsidianCore)
                        ) {
                            Icon(Icons.Default.Movie, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Film Editor", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Phase25SectionCard(
                    title = "Cost Approvals & Billing Audit (${uiState.costApprovals.size})",
                    subtitle = "Explicit filmmaker budget approvals & cancellations."
                ) {
                    if (uiState.costApprovals.isEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Zero paid provider operations approved or charged.",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    } else {
                        uiState.costApprovals.forEach { approval ->
                            Surface(
                                color = CharcoalElevated,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, CharcoalBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "${approval.providerId} • ${approval.operationName} (${approval.decision})",
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Approved Budget: ${approval.approvedBudgetUsd?.let { "$%.2f".format(Locale.US, it) } ?: "None"} • Actual Charge: ${approval.actualChargeUsd?.let { "$%.2f".format(Locale.US, it) } ?: "None"}",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricBadge(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = CharcoalElevated,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, color = accent, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            Text(text = label, color = TextSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ReportLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.weight(0.45f)
        )
        Text(
            text = value,
            color = TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(0.55f)
        )
    }
}
