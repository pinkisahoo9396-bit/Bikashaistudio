package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
import com.example.data.local.AudioTimelineClipEntity
import com.example.music17.*
import com.example.ui.theme.*
import com.example.voice16.AudioQcDecisionStatus

@Composable
fun MssTimelineAndDirectorTab(
    sceneNumber: Int,
    workspace: MusicSoundWorkspaceSnapshot,
    onRunSceneDirector: (Int, Boolean) -> Unit,
    onSyncPhase16Dialogues: () -> Unit,
    onUpdateClipMix: (String, Float?, Float?, Boolean?, Boolean?, Boolean?, Long?, Long?, Float?, Float?, Float?, Float?, Float?, Float?) -> Unit,
    onTrimClip: (String, Long, Long) -> Unit,
    onSplitClip: (String, Long) -> Unit,
    onMoveClip: (String, Long) -> Unit,
    onDeleteClip: (String) -> Unit
) {
    var selectedTrack by remember { mutableStateOf<Phase17AudioTrack?>(null) }
    var approveOverwrite by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Module 9: 12-Step Automatic Scene Audio Director
        Surface(color = StudioSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, StudioCardBorder)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Module 9: 12-Step Automatic Scene Audio Director", color = CinemaGold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Analyzes scene emotion, location, time of day, actions & dialogues without overwriting approved audio unless confirmed.", color = TextSecondary, fontSize = 11.sp)

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Approve Asset Generation & Placement", color = TextPrimary, fontSize = 12.sp)
                    Switch(checked = approveOverwrite, onCheckedChange = { approveOverwrite = it })
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onRunSceneDirector(sceneNumber, approveOverwrite) },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("mss_run_scene_director_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = StudioBackground)
                    ) {
                        Text(if (approveOverwrite) "Execute 12/12 Scene Audio" else "Analyze & Propose Plan", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onSyncPhase16Dialogues,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Sync Dialogue", fontSize = 11.sp)
                    }
                }

                workspace.scenePlans.find { it.sceneNumber == sceneNumber }?.let { plan ->
                    Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(10.dp)) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Status: ${plan.approvalStatus} • Video Sync: ${plan.videoSyncStatus} (${plan.completedStepsCount}/12)", color = NeonEmerald, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text("Env: ${plan.environmentMatch} | BGM: ${plan.recommendedBgm}", color = TextPrimary, fontSize = 11.sp)
                            Text(plan.placementPlanSummary, color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // Module 7: Multi-Track Audio Timeline Editor (8 Tracks)
        Surface(color = StudioSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, StudioCardBorder)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Module 7: 8-Track Audio Timeline Editor (${workspace.timelineClips.size} clips)", color = CyberCyan, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedTrack == null,
                        onClick = { selectedTrack = null },
                        label = { Text("All 8 Tracks", fontSize = 11.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                    Phase17AudioTrack.entries.forEach { t ->
                        FilterChip(
                            selected = selectedTrack == t,
                            onClick = { selectedTrack = t },
                            label = { Text(t.label, fontSize = 11.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }

                val shown = workspace.timelineClips.filter { selectedTrack == null || it.trackType == selectedTrack?.name }
                if (shown.isEmpty()) {
                    Text("No clips on selected track yet.", color = TextMuted, fontSize = 12.sp)
                } else {
                    shown.forEach { clip ->
                        TimelineClipCard(
                            clip = clip,
                            onToggleMute = { onUpdateClipMix(clip.clipId, null, null, null, !clip.isMuted, null, null, null, null, null, null, null, null, null) },
                            onToggleSolo = { onUpdateClipMix(clip.clipId, null, null, null, null, !clip.isSolo, null, null, null, null, null, null, null, null) },
                            onToggleLoop = { onUpdateClipMix(clip.clipId, null, null, !clip.isLooping, null, null, null, null, null, null, null, null, null, null) },
                            onSplitMid = { onSplitClip(clip.clipId, clip.durationMs / 2) },
                            onTrimShort = { onTrimClip(clip.clipId, 0L, (clip.durationMs - 500L).coerceAtLeast(500L)) },
                            onNudgeRight = { onMoveClip(clip.clipId, clip.startOffsetMs + 500L) },
                            onDelete = { onDeleteClip(clip.clipId) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineClipCard(
    clip: AudioTimelineClipEntity,
    onToggleMute: () -> Unit,
    onToggleSolo: () -> Unit,
    onToggleLoop: () -> Unit,
    onSplitMid: () -> Unit,
    onTrimShort: () -> Unit,
    onNudgeRight: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, StudioCardBorder)) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(clip.title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Text(clip.trackType, color = CinemaGold, fontSize = 10.sp)
            }
            Text("@${clip.startOffsetMs}ms • dur=${clip.durationMs}ms • Vol=${(clip.volume * 100).toInt()}% • Loop=${clip.isLooping}", color = TextSecondary, fontSize = 10.sp)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = clip.isMuted, onClick = onToggleMute, label = { Text("Mute", fontSize = 10.sp) }, modifier = Modifier.defaultMinSize(minHeight = 48.dp))
                FilterChip(selected = clip.isSolo, onClick = onToggleSolo, label = { Text("Solo", fontSize = 10.sp) }, modifier = Modifier.defaultMinSize(minHeight = 48.dp))
                FilterChip(selected = clip.isLooping, onClick = onToggleLoop, label = { Text("Loop", fontSize = 10.sp) }, modifier = Modifier.defaultMinSize(minHeight = 48.dp))
                OutlinedButton(onClick = onNudgeRight, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("+0.5s", fontSize = 10.sp) }
                OutlinedButton(onClick = onSplitMid, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Split", fontSize = 10.sp) }
                OutlinedButton(onClick = onTrimShort, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Trim", fontSize = 10.sp) }
                IconButton(onClick = onDelete, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove Clip", tint = KineRed)
                }
            }
        }
    }
}

@Composable
fun MssMixingAndQcTab(
    sceneNumber: Int,
    workspace: MusicSoundWorkspaceSnapshot,
    onUpdateClipMix: (String, Float?, Float?, Boolean?, Boolean?, Boolean?, Long?, Long?, Float?, Float?, Float?, Float?, Float?, Float?) -> Unit,
    onSaveApprovedMix: (String) -> Unit,
    onRunAudioQc: () -> Unit
) {
    val firstClip = workspace.timelineClips.firstOrNull()
    var vol by remember(firstClip?.clipId) { mutableFloatStateOf(firstClip?.volume ?: 0.85f) }
    var pan by remember(firstClip?.clipId) { mutableFloatStateOf(firstClip?.pan ?: 0f) }
    var eqLow by remember(firstClip?.clipId) { mutableFloatStateOf(firstClip?.eqLowDb ?: 0f) }
    var reverb by remember(firstClip?.clipId) { mutableFloatStateOf(firstClip?.reverbMix ?: 0.1f) }
    var comp by remember(firstClip?.clipId) { mutableFloatStateOf(firstClip?.compressionRatio ?: 1.6f) }
    var mixLabel by remember { mutableStateOf("Cinema Stereo Master Mix") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Module 8: Supreme Non-Destructive Audio Mixing Engine
        Surface(color = StudioSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, StudioCardBorder)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Module 8: Non-Destructive Audio Mixing Console", color = NeonEmerald, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Original unmixed WAV assets stay preserved. Every mix saves a new stereo WAV + version snapshot.", color = TextSecondary, fontSize = 11.sp)

                if (firstClip != null) {
                    Text("Target Clip: ${firstClip.title}", color = CyberCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("Volume: ${(vol * 100).toInt()}% • Stereo Pan: ${"%.2f".format(pan)}", color = TextPrimary, fontSize = 11.sp)
                    Slider(value = vol, onValueChange = { vol = it }, valueRange = 0f..1.4f)
                    Slider(value = pan, onValueChange = { pan = it }, valueRange = -1f..1f)
                    Text("EQ Low: ${"%.1f".format(eqLow)} dB • Compressor: ${"%.1f".format(comp)}:1 • Reverb: ${(reverb * 100).toInt()}%", color = TextPrimary, fontSize = 11.sp)
                    Slider(value = eqLow, onValueChange = { eqLow = it }, valueRange = -9f..9f)
                    Slider(value = reverb, onValueChange = { reverb = it }, valueRange = 0f..0.7f)

                    OutlinedButton(
                        onClick = { onUpdateClipMix(firstClip.clipId, vol, pan, null, null, null, null, null, eqLow, null, null, comp, reverb, 0.15f) },
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Apply DSP Bus Settings to Clip")
                    }
                }

                OutlinedTextField(value = mixLabel, onValueChange = { mixLabel = it }, label = { Text("Approved Mix Version Label") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = { onSaveApprovedMix(mixLabel) },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("mss_save_mix_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = StudioBackground)
                ) {
                    Text("Render & Save Mix Version (LUFS + Clipping Check)", fontWeight = FontWeight.Bold)
                }

                workspace.timelineVersions.firstOrNull()?.let { latest ->
                    Text(
                        "Latest Mix v${latest.versionNumber}: ${"%.1f".format(latest.measuredLoudnessLufs)} LUFS • Peak=${"%.2f".format(latest.measuredPeakAmplitude)} • Clipping=${latest.clippingDetected}",
                        color = CinemaGold,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Module 11: Audio Quality Control
        Surface(color = StudioSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, StudioCardBorder)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Module 11: Audio Quality Control", color = CinemaGold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Button(onClick = onRunAudioQc, modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("mss_run_qc_btn")) {
                        Text("Run QC Audit")
                    }
                }
                workspace.latestQcReport?.let { qc ->
                    val statusTint = when (qc.overallStatus) {
                        AudioQcDecisionStatus.READY -> NeonEmerald
                        AudioQcDecisionStatus.WARNING -> AdyaNeonOrange
                        AudioQcDecisionStatus.BLOCKED -> KineRed
                    }
                    Text(qc.summary, color = statusTint, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    qc.checks.forEach { chk ->
                        Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(8.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(chk.checkName, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                                    Text(
                                        if (chk.isAutomatedMeasurement) "AUTOMATED [${chk.status.label}]" else "AI SUBJECTIVE [${chk.status.label}]",
                                        color = if (chk.isAutomatedMeasurement) CyberCyan else CinemaGold,
                                        fontSize = 10.sp
                                    )
                                }
                                Text(chk.detail, color = TextSecondary, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MssLibraryExportProviderTab(
    workspace: MusicSoundWorkspaceSnapshot,
    playingPath: String?,
    onTogglePreview: (String) -> Unit,
    onDeleteAssetConfirmed: (String) -> Unit,
    onExportAudio: (String, String, String) -> Unit,
    onTestProvider: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("ALL") }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }
    var exportScope by remember { mutableStateOf("FINAL_MIXED_AUDIO") }
    var exportFormat by remember { mutableStateOf("WAV") }
    var exportName by remember { mutableStateOf("ADYA_SOUNDTRACK_MASTER") }

    pendingDeleteId?.let { targetId ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text("Confirm Audio Deletion") },
            text = { Text("Permanently remove this audio asset and its local file? Original unmixed stems from other versions stay untouched.") },
            confirmButton = {
                Button(onClick = { onDeleteAssetConfirmed(targetId); pendingDeleteId = null }) { Text("Delete") }
            },
            dismissButton = {
                OutlinedButton(onClick = { pendingDeleteId = null }) { Text("Cancel") }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Module 14: Cinematic Audio Export
        Surface(color = StudioSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, StudioCardBorder)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Module 14: Cinematic Audio Export (WAV / M4A AAC / Honest MP3)", color = CyberCyan, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("FINAL_MIXED_AUDIO", "SCENE_AUDIO", "MOVIE_SOUNDTRACK", "INDIVIDUAL_TRACK").forEach { sc ->
                        FilterChip(selected = exportScope == sc, onClick = { exportScope = sc }, label = { Text(sc, fontSize = 10.sp) }, modifier = Modifier.defaultMinSize(minHeight = 48.dp))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("WAV", "M4A", "MP3").forEach { fmt ->
                        FilterChip(selected = exportFormat == fmt, onClick = { exportFormat = fmt }, label = { Text(fmt, fontSize = 11.sp) }, modifier = Modifier.defaultMinSize(minHeight = 48.dp))
                    }
                }
                OutlinedTextField(value = exportName, onValueChange = { exportName = it }, label = { Text("Output File Name") }, modifier = Modifier.fillMaxWidth())
                if (workspace.exportProgressPercent in 1..99) {
                    LinearProgressIndicator(progress = { workspace.exportProgressPercent / 100f }, modifier = Modifier.fillMaxWidth())
                }
                Button(
                    onClick = { onExportAudio(exportScope, exportFormat, exportName) },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("mss_export_audio_btn")
                ) {
                    Text("Export $exportScope ($exportFormat)")
                }
                workspace.exportRecords.firstOrNull()?.let { exp ->
                    Text("${exp.exportStatus} [${exp.actualFormat}]: ${exp.statusDetail}", color = if (exp.exportStatus == "COMPLETED") NeonEmerald else AdyaNeonOrange, fontSize = 11.sp)
                }
            }
        }

        // Module 13: Centralized Music & Sound Library
        Surface(color = StudioSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, StudioCardBorder)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Module 13: Centralized Music & Sound Library", color = CinemaGold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = searchQuery, onValueChange = { searchQuery = it }, label = { Text("Search music, SFX, instruments...") }, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ALL", "GENERATED_MUSIC", "BGM_SCORE", "SFX", "ENVIRONMENTAL_AUDIO", "FINAL_MIX").forEach { cat ->
                        FilterChip(selected = categoryFilter == cat, onClick = { categoryFilter = cat }, label = { Text(cat, fontSize = 10.sp) }, modifier = Modifier.defaultMinSize(minHeight = 48.dp))
                    }
                }
                val filtered = workspace.assets.filter {
                    (categoryFilter == "ALL" || it.category == categoryFilter) &&
                        (searchQuery.isBlank() || it.title.contains(searchQuery, true) || it.subCategory.contains(searchQuery, true))
                }
                filtered.take(8).forEach { asset ->
                    Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${asset.title} (${asset.format} v${asset.versionNumber})", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Text("${asset.category} • ${asset.durationMs}ms", color = TextMuted, fontSize = 10.sp)
                            }
                            IconButton(onClick = { asset.filePath?.let(onTogglePreview) }, enabled = asset.filePath != null, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
                                Icon(if (playingPath == asset.filePath && playingPath != null) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = "Play Asset", tint = CyberCyan)
                            }
                            IconButton(onClick = { pendingDeleteId = asset.assetId }, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Asset", tint = KineRed)
                            }
                        }
                    }
                }
            }
        }

        // Module 15: Audio Provider Manager
        Surface(color = StudioSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, StudioCardBorder)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Module 15: Audio Provider Manager & Real Test", color = NeonEmerald, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                workspace.providerStatuses.forEach { p ->
                    Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.displayName, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("${p.connectionStatus} | ${p.lastTestResult}", color = if (p.connectionStatus == "LOCAL_READY" || p.connectionStatus == "CONNECTED_VERIFIED") NeonEmerald else AdyaNeonOrange, fontSize = 10.sp)
                                Text(p.licensingRestrictionNote, color = TextMuted, fontSize = 10.sp)
                            }
                            OutlinedButton(onClick = { onTestProvider(p.providerId) }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                                Text("Test", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
