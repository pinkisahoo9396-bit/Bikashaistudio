package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio24.*
import com.example.ui.theme.*
import java.io.File

@Composable
fun Phase24LipSyncTab(
    state: Phase24UiState,
    viewModel: Phase24AudioViewModel,
    onOpenVideoEngine: () -> Unit
) {
    val lipSyncProvider = state.providerStatuses.firstOrNull {
        it.providerId == AuthorizedLipSyncWorkerAdapter.PROVIDER_ID
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
            .testTag("phase24_lipsync_list"),
        contentPadding = PaddingValues(bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Phase24SectionCard(
                title = "LIP-SYNC STUDIO (HONEST PREVIEW VS RENDER)",
                subtitle = "Align character dialogue audio with scene video. UI timing alignment is PREVIEW TIMING ONLY and never claims completed lip-sync without an authorized backend worker."
            ) {
                Surface(
                    color = CharcoalElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (lipSyncProvider?.status == AudioProviderStatus.READY) NeonEmerald else CinemaGold
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("phase24_lipsync_provider_status_card")
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Lip-Sync Worker Status: ${lipSyncProvider?.status?.displayLabel ?: "API NOT CONFIGURED"}",
                            color = if (lipSyncProvider?.status == AudioProviderStatus.READY) NeonEmerald else CinemaGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Text(
                            text = lipSyncProvider?.statusDetail ?: "Configure a trusted HTTPS Lip-Sync worker backend to process facial lip-sync video.",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                Text("Select Dialogue Line", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                if (state.dialogueMappings.isEmpty()) {
                    Text("No dialogue mappings yet. Add a dialogue line in the Voice tab first.", color = TextSecondary, fontSize = 11.sp)
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.dialogueMappings.forEach { dlg ->
                            FilterChip(
                                selected = state.lipSyncSelectedDialogueId == dlg.mappingId,
                                onClick = { viewModel.selectLipSyncDialogue(dlg.mappingId) },
                                label = { Text("S${dlg.sceneNumber} ${dlg.characterName}", fontSize = 11.sp) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }
                }

                Text("Select Scene Video (Phase 23 Video Vault)", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                if (state.projectVideoAssets.isEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("No scene videos in Phase 23 Vault yet.", color = TextSecondary, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        OutlinedButton(
                            onClick = onOpenVideoEngine,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Open Video Engine", fontSize = 11.sp)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.projectVideoAssets.forEach { vid ->
                            FilterChip(
                                selected = state.lipSyncSelectedVideoAssetId == vid.assetId,
                                onClick = { viewModel.selectLipSyncVideoAsset(vid.assetId) },
                                label = { Text(vid.title.take(20), fontSize = 11.sp) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }
                }

                Text("Dialogue Start: ${state.lipSyncStartMsDraft}ms • A/V Sync Offset: ${state.lipSyncAvOffsetMsDraft}ms", color = CyberCyan, fontSize = 11.sp)
                Slider(
                    value = state.lipSyncStartMsDraft.toFloat(),
                    onValueChange = { viewModel.updateLipSyncStartMs(it.toLong()) },
                    valueRange = 0f..30_000f
                )
                Slider(
                    value = state.lipSyncAvOffsetMsDraft.toFloat(),
                    onValueChange = { viewModel.updateLipSyncAvOffsetMs(it.toLong()) },
                    valueRange = -500f..500f
                )

                Button(
                    onClick = { viewModel.createLipSyncTimingSession() },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("phase24_create_lipsync_session_button")
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null, tint = DeepCharcoal, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Lip-Sync Timing Preview", color = DeepCharcoal, fontWeight = FontWeight.Bold)
                }
            }
        }

        items(state.lipSyncSessions, key = { it.sessionId }) { session ->
            val status = LipSyncStatus.fromStored(session.status)
            val statusColor = when (status) {
                LipSyncStatus.COMPLETED_VERIFIED -> NeonEmerald
                LipSyncStatus.FAILED -> CrimsonRed
                else -> CinemaGold
            }
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().testTag("phase24_lipsync_session_card")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("S${session.sceneNumber} • ${session.characterName}", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(status.displayLabel, color = statusColor, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }
                    Text(
                        text = "Start: ${session.dialogueStartMs}ms • Duration: ${session.dialogueDurationMs}ms • A/V Offset: ${session.avOffsetMs}ms",
                        color = CyberCyan,
                        fontSize = 11.sp
                    )
                    Text(session.statusDetail, color = TextSecondary, fontSize = 11.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.nudgeLipSyncSessionOffset(session.sessionId, session.dialogueStartMs, session.avOffsetMs - 50L) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("-50ms", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = { viewModel.nudgeLipSyncSessionOffset(session.sessionId, session.dialogueStartMs, session.avOffsetMs + 50L) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("+50ms", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.addItemToAudioTimeline(
                                    trackType = AudioTrackType.LIP_SYNC_TIMING,
                                    title = "LipSync: ${session.characterName} (${session.avOffsetMs}ms)",
                                    sourceAudioPath = session.voiceAudioPath,
                                    linkedEntityId = session.sessionId,
                                    startOffsetMs = session.dialogueStartMs,
                                    durationMs = session.dialogueDurationMs
                                )
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("+ Sync Track", fontSize = 11.sp)
                        }
                        Button(
                            onClick = {
                                viewModel.requestPaidCloudJob(
                                    jobType = Phase24AudioJobType.LIP_SYNC_PROCESSING,
                                    providerId = AuthorizedLipSyncWorkerAdapter.PROVIDER_ID,
                                    targetEntityId = session.sessionId
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Run Lip-Sync Worker", color = DeepCharcoal, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Phase24AudioTimelineTab(
    state: Phase24UiState,
    viewModel: Phase24AudioViewModel
) {
    val sceneClips = state.timelineClips.filter { it.sceneNumber == state.selectedSceneNumber }
    val hasExportableWav = sceneClips.any {
        val audioPath = it.sourceAudioPath
        !it.isMuted &&
            AudioTrackType.fromStored(it.trackType) != AudioTrackType.LIP_SYNC_TIMING &&
            !audioPath.isNullOrBlank() &&
            File(audioPath).exists() &&
            AudioContainerValidator.inspectFile(File(audioPath)).formatLabel == "WAV"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
            .testTag("phase24_timeline_list"),
        contentPadding = PaddingValues(bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Phase24SectionCard(
                title = "5-TRACK CINEMA AUDIO TIMELINE — SCENE ${state.selectedSceneNumber}",
                subtitle = "Dialogue • Background Music • Sound Effects • Ambient Sound • Lip-Sync Timing. Edit timing, trim, volume, mute, and video sync offset."
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AudioTrackType.entries.forEach { track ->
                        OutlinedButton(
                            onClick = {
                                viewModel.addItemToAudioTimeline(
                                    trackType = track,
                                    title = "S${state.selectedSceneNumber} ${track.displayName} Slot",
                                    sourceAudioPath = null
                                )
                            },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("phase24_add_track_${track.name.lowercase()}")
                        ) {
                            Text("+ ${track.displayName.removeSuffix(" Track")}", fontSize = 11.sp)
                        }
                    }
                }

                Button(
                    onClick = { viewModel.exportTimelineMasterWav() },
                    enabled = hasExportableWav,
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("phase24_export_timeline_wav_button")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, tint = DeepCharcoal, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (hasExportableWav) "Export Verified Stereo WAV Mix" else "Export Disabled (No Real WAV Clips Yet)",
                        color = DeepCharcoal,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        AudioTrackType.entries.forEach { track ->
            val clipsForTrack = sceneClips.filter { AudioTrackType.fromStored(it.trackType) == track }
            item(key = "track_header_${track.name}") {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth().testTag("phase24_track_section_${track.name.lowercase()}")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${track.trackOrder + 1}. ${track.displayName.uppercase()} (${clipsForTrack.size})",
                            color = CinemaGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
                        )
                        if (clipsForTrack.isEmpty()) {
                            Text("No clips placed on this track for Scene ${state.selectedSceneNumber}.", color = TextSecondary, fontSize = 11.sp)
                        } else {
                            clipsForTrack.forEach { clip ->
                                val clipAudioPath = clip.sourceAudioPath
                                val hasRealFile = !clipAudioPath.isNullOrBlank() && File(clipAudioPath).exists()
                                Surface(
                                    color = StudioSurfaceVariant,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(clip.title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                            Text(
                                                text = if (clip.isMuted) "MUTED" else if (hasRealFile) "REAL AUDIO" else "TIMING SLOT",
                                                color = if (clip.isMuted) CrimsonRed else if (hasRealFile) NeonEmerald else CinemaGold,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = "Start: ${clip.startOffsetMs}ms • Trim: ${clip.trimStartMs}..${clip.trimEndMs}ms • Vol: ${(clip.volume * 100).toInt()}% • Video Sync: ${clip.videoSyncOffsetMs}ms",
                                            color = CyberCyan,
                                            fontSize = 10.sp
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { viewModel.updateTimelineClip(clip.clipId, startOffsetMs = clip.startOffsetMs + 500L) },
                                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                            ) { Text("+500ms", fontSize = 10.sp) }
                                            OutlinedButton(
                                                onClick = { viewModel.updateTimelineClip(clip.clipId, trimEndMs = (clip.trimEndMs - 250L).coerceAtLeast(clip.trimStartMs + 250L)) },
                                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                            ) { Text("Trim -250ms", fontSize = 10.sp) }
                                            OutlinedButton(
                                                onClick = { viewModel.updateTimelineClip(clip.clipId, volume = if (clip.volume > 0.6f) 0.5f else 1.0f) },
                                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                            ) { Text("Vol ${if (clip.volume > 0.6f) "50%" else "100%"}", fontSize = 10.sp) }
                                            OutlinedButton(
                                                onClick = { viewModel.updateTimelineClip(clip.clipId, isMuted = !clip.isMuted) },
                                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                            ) { Text(if (clip.isMuted) "Unmute" else "Mute", fontSize = 10.sp) }
                                            OutlinedButton(
                                                onClick = { viewModel.deleteTimelineClip(clip.clipId) },
                                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                            ) { Text("Remove", color = CrimsonRed, fontSize = 10.sp) }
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

@Composable
fun Phase24WorkflowAndApiTab(
    state: Phase24UiState,
    viewModel: Phase24AudioViewModel,
    onOpenVideoEngine: () -> Unit,
    onOpenFilmEditor: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
            .testTag("phase24_workflow_list"),
        contentPadding = PaddingValues(bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Movie Workflow Integration
        item {
            Phase24SectionCard(
                title = "MOVIE WORKFLOW AUDIO PRODUCTION PLANS",
                subtitle = "Connects Approved Screenplay, Scene Breakdown, Character DNA, Dialogue, Video Studio, Film Editor & Cinema Rendering Engine."
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.prepareAudioPlansFromMovieWorkflow() },
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("phase24_prepare_workflow_plans_button")
                    ) {
                        Text("Prepare Scene Audio Plans", color = DeepCharcoal, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = onOpenVideoEngine,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) { Text("Video Engine", fontSize = 11.sp) }
                    OutlinedButton(
                        onClick = onOpenFilmEditor,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) { Text("Post-Prod / Render", fontSize = 11.sp) }
                }

                state.sceneAudioPlans.forEach { plan ->
                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Scene ${plan.sceneNumber}: ${plan.sceneTitle} (${plan.screenplayLocation})",
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(plan.readinessSummary, color = CyberCyan, fontSize = 10.sp)
                            Text(
                                text = "Video: ${plan.linkedVideoTitle ?: "Unlinked"} • Timeline Clips: ${plan.timelineClipCount} • Editor Linked: ${if (plan.editorLinked) "Yes" else "No"}",
                                color = TextSecondary,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }

        // Honest Provider Configuration & Zero-Secrets Security
        item {
            Phase24SectionCard(
                title = "HONEST PROVIDER CONFIGURATION & SECURITY",
                subtitle = "Zero third-party API keys are stored inside the APK. Google AI Pro membership does NOT automatically provide third-party API access."
            ) {
                OutlinedTextField(
                    value = state.backendUrlDraft,
                    onValueChange = viewModel::updateBackendUrlDraft,
                    label = { Text("Trusted HTTPS Backend Proxy URL (Optional)") },
                    placeholder = { Text("https://api.your-studio-backend.com") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase24_backend_url_input")
                )
                Button(
                    onClick = { viewModel.saveBackendConfig() },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("phase24_save_backend_url_button")
                ) {
                    Text("Save Trusted HTTPS Backend URL", color = DeepCharcoal, fontWeight = FontWeight.Bold)
                }

                state.providerStatuses.forEach { report ->
                    val statusColor = when (report.status) {
                        AudioProviderStatus.READY -> NeonEmerald
                        AudioProviderStatus.API_NOT_CONFIGURED -> CinemaGold
                        else -> CrimsonRed
                    }
                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("phase24_provider_card_${report.providerId}")
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(report.displayName, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(report.status.displayLabel, color = statusColor, fontWeight = FontWeight.Black, fontSize = 10.sp)
                            }
                            Text(report.statusDetail, color = TextSecondary, fontSize = 10.sp)
                            Text(report.officialDocumentationNote, color = CyberCyan.copy(alpha = 0.85f), fontSize = 10.sp)
                        }
                    }
                }
            }
        }

        // Persistent Cloud Audio Jobs Tracker
        if (state.audioJobs.isNotEmpty()) {
            item {
                Phase24SectionCard(
                    title = "CLOUD AUDIO & LIP-SYNC JOB TRACKER (${state.audioJobs.size})",
                    subtitle = "Tracks paid job approvals, remote provider status, and errors honestly."
                ) {
                    state.audioJobs.forEach { job ->
                        Surface(
                            color = StudioSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${job.jobType} • ${job.providerId}", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    Text(job.status, color = CinemaGold, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                }
                                Text(job.errorMessage ?: job.statusMessage, color = TextSecondary, fontSize = 10.sp)
                                if (!job.providerJobId.isNullOrBlank() && job.status in setOf(Phase24JobStatus.QUEUED.name, Phase24JobStatus.PROCESSING.name)) {
                                    OutlinedButton(
                                        onClick = { viewModel.pollAudioJob(job.jobId) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Text("Poll Job Status", fontSize = 11.sp)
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
