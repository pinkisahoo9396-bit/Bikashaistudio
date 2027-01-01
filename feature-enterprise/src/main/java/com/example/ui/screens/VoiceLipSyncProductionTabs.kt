package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.*
import com.example.ui.components.CinemaVideoPlayerBox
import com.example.ui.theme.*
import com.example.voice16.*
import java.io.File
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.MergeType
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay

@Composable
fun VlsActingAndVoiceGenTab(
    projectId: String,
    sceneNumber: Int,
    workspace: VoiceLipSyncWorkspaceSnapshot,
    previewPlayingUri: String?,
    onGenerateActing: (ActingEmotion, EmotionalVoiceStyle, String, String) -> Unit,
    onGenerateVoiceLine: (lineId: String, providerId: String) -> Unit,
    onToggleAudioPreview: (audioPath: String) -> Unit,
    onExportMasterWav: (fileName: String) -> Unit
) {
    var emotion by remember { mutableStateOf(ActingEmotion.DETERMINATION) }
    var voiceStyle by remember { mutableStateOf(EmotionalVoiceStyle.CONFIDENT_ANNOUNCEMENT) }
    var directionNote by remember { mutableStateOf("Hero stands firm in rain; heroine masks rising fear.") }
    var speechProviderId by remember { mutableStateOf("android-tts-local") }
    var exportName by remember { mutableStateOf("SCENE_${sceneNumber}_DIALOGUE_MASTER.wav") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VlsSectionCard(
            title = "Module 3 & 9: AI Acting Director & Emotional Voice",
            icon = Icons.Default.TheaterComedy
        ) {
            OutlinedTextField(
                value = directionNote,
                onValueChange = { directionNote = it },
                label = { Text("Scene Performance Intention") },
                colors = vlsFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Text("Acting Emotion (10 presets):", color = TextSecondary, fontSize = 11.sp)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ActingEmotion.entries.forEach { em ->
                    FilterChip(
                        selected = emotion == em,
                        onClick = { emotion = em },
                        label = { Text(em.label, fontSize = 10.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
            Text("Emotional Voice Style (9 modes):", color = TextSecondary, fontSize = 11.sp)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EmotionalVoiceStyle.entries.forEach { st ->
                    FilterChip(
                        selected = voiceStyle == st,
                        onClick = { voiceStyle = st },
                        label = { Text(st.label, fontSize = 10.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("android-tts-local", "elevenlabs-tts", "openai-tts").forEach { pid ->
                    FilterChip(
                        selected = speechProviderId == pid,
                        onClick = { speechProviderId = pid },
                        label = { Text("Provider: $pid", fontSize = 10.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
            Button(
                onClick = { onGenerateActing(emotion, voiceStyle, directionNote, speechProviderId) },
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground),
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("vls_generate_acting_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.DirectionsRun, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Generate Acting & Emotional Voice Cues", fontWeight = FontWeight.Bold)
            }

            workspace.actingDirections.filter { it.sceneNumber == sceneNumber }.forEach { dir ->
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("${dir.characterName} — ${dir.emotionTag} (${dir.emotionalVoiceStyle})", color = CinemaGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("Face & Eyes: ${dir.facialExpression} | ${dir.eyeMovement}", color = TextPrimary, fontSize = 11.sp)
                        Text("Body/Posture/Gestures: ${dir.bodyLanguage} • ${dir.posture} • ${dir.handGestures}", color = TextSecondary, fontSize = 10.sp)
                        Text("Walking & Reaction Timing: ${dir.walkingStyle} | ${dir.reactionTiming}", color = TextSecondary, fontSize = 10.sp)
                        Text(dir.descriptiveProviderCue, color = CyberCyan, fontSize = 10.sp)
                        Text(dir.preservesCharacterIdentityNote, color = NeonEmerald, fontSize = 10.sp)
                    }
                }
            }
        }

        VlsSectionCard(
            title = "Module 4: Voice Generation & Audio Preview Workspace",
            icon = Icons.Default.Mic
        ) {
            val sceneLines = workspace.dialogueLines.filter { it.sceneNumber == sceneNumber }
            if (sceneLines.isEmpty()) {
                Text("Generate dialogue lines in Tab 1 before synthesizing voices.", color = TextSecondary, fontSize = 12.sp)
            }
            sceneLines.forEach { line ->
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${line.characterName} (${line.language})", color = CinemaGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(line.audioStatus, color = CyberCyan, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Text(line.primaryText, color = TextPrimary, fontSize = 11.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onGenerateVoiceLine(line.lineId, speechProviderId) },
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("vls_synth_btn_${line.speakingOrder}")
                            ) {
                                Text("Synthesize ($speechProviderId)", fontSize = 11.sp)
                            }
                            val lineAudioUri = line.audioFileUri
                            if (!lineAudioUri.isNullOrBlank()) {
                                val isPlaying = previewPlayingUri == lineAudioUri
                                OutlinedButton(
                                    onClick = { onToggleAudioPreview(lineAudioUri) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = "Preview Audio")
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isPlaying) "Stop" else "Preview", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = StudioCardBorder)
            OutlinedTextField(
                value = exportName,
                onValueChange = { exportName = it },
                label = { Text("Master WAV Audio Export Filename") },
                colors = vlsFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onExportMasterWav(exportName) },
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = StudioBackground),
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("vls_export_wav_btn")
            ) {
                Icon(Icons.Default.AudioFile, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Export Verified Multi-Track Dialogue WAV", fontWeight = FontWeight.Bold)
            }
            workspace.lastExportResult?.let { res ->
                Text(
                    text = res.message,
                    color = if (res.success) NeonEmerald else CinemaGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun VlsTimelineAndSceneAutoTab(
    projectId: String,
    sceneNumber: Int,
    workspace: VoiceLipSyncWorkspaceSnapshot,
    onAdjustTiming: (lineId: String, startMs: Long, endMs: Long) -> Unit,
    onApproveSequence: (sceneNumber: Int) -> Unit,
    onRunAutoSceneVoice: (sceneNumber: Int, speechProviderId: String) -> Unit,
    onApproveSceneVoiceJob: (sceneNumber: Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VlsSectionCard(
            title = "Module 7: Multi-Character Separate Audio Tracks",
            icon = Icons.Default.People
        ) {
            if (workspace.conversationTracks.isEmpty()) {
                Text("No speaker tracks scheduled for Scene #$sceneNumber yet.", color = TextSecondary, fontSize = 11.sp)
            } else {
                workspace.conversationTracks.forEach { track ->
                    Text(
                        "• ${track.characterName} (${track.voiceProfileId}): ${track.linesCount} line(s) • ${track.totalSpeakingDurationMs}ms • ${track.lineAudioUris.size} stem file(s)",
                        color = TextPrimary,
                        fontSize = 11.sp
                    )
                }
            }
        }

        VlsSectionCard(
            title = "Module 8: Dialogue Timeline Editor (Scene #$sceneNumber)",
            icon = Icons.Default.ViewTimeline
        ) {
            val sceneLines = workspace.dialogueLines.filter { it.sceneNumber == sceneNumber }.sortedBy { it.speakingOrder }
            sceneLines.forEach { line ->
                var startStr by remember(line.lineId, line.startTimeMs) { mutableStateOf(line.startTimeMs.toString()) }
                var endStr by remember(line.lineId, line.endTimeMs) { mutableStateOf(line.endTimeMs.toString()) }
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "#${line.speakingOrder} ${line.characterName} -> ${line.listeningCharacterName} | ${line.approvalStatus}",
                            color = CinemaGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(line.primaryText, color = TextPrimary, fontSize = 11.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = startStr,
                                onValueChange = { startStr = it },
                                label = { Text("Start ms") },
                                singleLine = true,
                                colors = vlsFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = endStr,
                                onValueChange = { endStr = it },
                                label = { Text("End ms") },
                                singleLine = true,
                                colors = vlsFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    val s = startStr.toLongOrNull() ?: line.startTimeMs
                                    val e = endStr.toLongOrNull() ?: line.endTimeMs
                                    onAdjustTiming(line.lineId, s, e)
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text("Set", fontSize = 11.sp) }
                        }
                    }
                }
            }
            if (sceneLines.isNotEmpty()) {
                Button(
                    onClick = { onApproveSequence(sceneNumber) },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = StudioBackground),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                ) { Text("Approve Full Scene Dialogue Sequence", fontWeight = FontWeight.Bold) }
            }
            Text("Preserved Dialogue Versions: ${workspace.dialogueVersions.size}", color = TextMuted, fontSize = 10.sp)
        }

        VlsSectionCard(
            title = "Module 12: Automatic Scene Voice Production (11-Step Pipeline)",
            icon = Icons.AutoMirrored.Filled.PlaylistPlay
        ) {
            Button(
                onClick = { onRunAutoSceneVoice(sceneNumber, "android-tts-local") },
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground),
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("vls_auto_scene_voice_btn")
            ) {
                Text("Run 11-Step Scene #$sceneNumber Voice Production", fontWeight = FontWeight.Bold)
            }
            workspace.sceneJobs.forEach { job ->
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Scene #${job.sceneNumber} — ${job.overallStatus} (${job.completedStepsCount}/${job.totalStepsCount})", color = CyberCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(job.currentStep, color = TextPrimary, fontSize = 11.sp)
                        Text("Spoken=${job.spokenLinesCount} • SynthAudio=${job.synthesizedAudioCount} • LipSync=${job.lipSyncStatus} • ContinuityWarn=${job.continuityWarningsCount}", color = TextSecondary, fontSize = 10.sp)
                        if (job.statusDetail.isNotBlank()) {
                            Text(job.statusDetail, color = TextMuted, fontSize = 10.sp)
                        }
                        if (!job.sceneApproved) {
                            OutlinedButton(
                                onClick = { onApproveSceneVoiceJob(job.sceneNumber) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text("Approve Scene #${job.sceneNumber} Audio Production") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VlsLipSyncContinuityQcTab(
    projectId: String,
    sceneNumber: Int,
    workspace: VoiceLipSyncWorkspaceSnapshot,
    onRunLipSync: (lineId: String?, charId: String, videoPath: String, audioPath: String, providerId: String) -> Unit,
    onRunContinuityAndQc: () -> Unit,
    availableVideoAssets: List<GeneratedAssetEntity> = emptyList(),
    onOpenProviderSettings: () -> Unit = {},
    onMuxTrackLocal: ((lineId: String?, charId: String, videoPath: String, audioPath: String) -> Unit)? = null,
    onSaveOutputToTimeline: ((outputUri: String, durationSeconds: Int) -> Unit)? = null
) {
    val context = LocalContext.current
    val sceneLines = remember(workspace.dialogueLines, sceneNumber) {
        workspace.dialogueLines.filter { it.sceneNumber == sceneNumber }.ifEmpty { workspace.dialogueLines }
    }
    var selectedLineId by remember(sceneLines) {
        mutableStateOf(sceneLines.firstOrNull { !it.audioFileUri.isNullOrBlank() }?.lineId ?: sceneLines.firstOrNull()?.lineId)
    }
    val activeLine = remember(sceneLines, selectedLineId) {
        sceneLines.firstOrNull { it.lineId == selectedLineId } ?: sceneLines.firstOrNull()
    }
    var videoPath by remember(availableVideoAssets) {
        mutableStateOf(availableVideoAssets.firstOrNull()?.assetUri ?: "")
    }
    var audioPath by remember(activeLine?.lineId, activeLine?.audioFileUri) {
        mutableStateOf(activeLine?.audioFileUri ?: "")
    }
    var providerId by remember { mutableStateOf("sync-labs") }
    var pickerNotice by remember { mutableStateOf<String?>(null) }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val copied = copyUriToLocalCacheFile(context, uri, "ls_vid", "mp4")
            if (copied != null) {
                videoPath = copied.absolutePath
                pickerNotice = "Picked video: ${copied.name}"
            } else {
                pickerNotice = "Unable to read picked video stream."
            }
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val copied = copyUriToLocalCacheFile(context, uri, "ls_aud", "wav")
            if (copied != null) {
                audioPath = copied.absolutePath
                pickerNotice = "Picked audio: ${copied.name}"
            } else {
                pickerNotice = "Unable to read picked audio stream."
            }
        }
    }

    val visemeBreakdown = remember(activeLine?.primaryText, activeLine?.durationMs) {
        buildVisemeTimingPreview(
            text = activeLine?.primaryText.orEmpty(),
            durationMs = (activeLine?.durationMs ?: 2500L).coerceAtLeast(800L)
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VlsSectionCard(
            title = "Module 6: Dedicated Lip-Sync & Track Sync Studio",
            icon = Icons.Default.Sync,
            badge = "Strict Verification",
            badgeColor = CinemaGold
        ) {
            Text(
                "Pick generated Studio MP4s or synthesized WAV dialogue stems. Cloud neural lip deformation requires Wav2Lip / Sync Labs API credentials; On-Device MediaMuxer safely combines video + dialogue audio tracks without faking facial deformation.",
                color = TextSecondary,
                fontSize = 11.sp
            )

            // Cloud Neural Provider Selector + Configure Shortcut
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("sync-labs" to "Sync Labs", "wav2lip-deploy" to "Wav2Lip Proxy").forEach { (pid, label) ->
                    FilterChip(
                        selected = providerId == pid,
                        onClick = { providerId = pid },
                        label = { Text(label, fontSize = 10.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
                OutlinedButton(
                    onClick = onOpenProviderSettings,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("vls_configure_lipsync_btn")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "Configure Lip-Sync Provider", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Configure API", fontSize = 10.sp)
                }
            }

            // Pickers (Zero-permission Photo Picker for Video, OpenDocument for Audio)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        videoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("vls_pick_video_btn")
                ) {
                    Icon(Icons.Default.VideoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick Video", fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("vls_pick_audio_btn")
                ) {
                    Icon(Icons.Default.Audiotrack, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick Audio", fontSize = 11.sp)
                }
            }

            if (availableVideoAssets.isNotEmpty()) {
                Text("Studio Video Clips (Engine 12):", color = TextSecondary, fontSize = 10.sp)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableVideoAssets.take(6).forEach { asset ->
                        FilterChip(
                            selected = videoPath == asset.assetUri,
                            onClick = { videoPath = asset.assetUri },
                            label = { Text(asset.title.take(22), fontSize = 10.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
            }

            val synthesizedLines = sceneLines.filter { !it.audioFileUri.isNullOrBlank() }
            if (synthesizedLines.isNotEmpty()) {
                Text("Synthesized Dialogue Stems:", color = TextSecondary, fontSize = 10.sp)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    synthesizedLines.forEach { ln ->
                        FilterChip(
                            selected = selectedLineId == ln.lineId && audioPath == ln.audioFileUri,
                            onClick = {
                                selectedLineId = ln.lineId
                                audioPath = ln.audioFileUri.orEmpty()
                            },
                            label = { Text("#${ln.speakingOrder} ${ln.characterName}", fontSize = 10.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
            }

            pickerNotice?.let { note ->
                Text(note, color = CyberCyan, fontSize = 10.sp)
            }

            OutlinedTextField(
                value = videoPath,
                onValueChange = { videoPath = it },
                label = { Text("Approved Character Video Path (.mp4)") },
                colors = vlsFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("vls_lipsync_video_input")
            )
            OutlinedTextField(
                value = audioPath,
                onValueChange = { audioPath = it },
                label = { Text("Approved Dialogue Audio Path (.wav/.mp3)") },
                colors = vlsFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("vls_lipsync_audio_input")
            )

            if (visemeBreakdown.isNotEmpty()) {
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "Phoneme-to-Viseme Timing Plan (${activeLine?.characterName ?: "Speaker"})",
                            color = CyberCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(visemeBreakdown, color = TextSecondary, fontSize = 10.sp)
                    }
                }
            }

            Button(
                onClick = {
                    onRunLipSync(
                        activeLine?.lineId,
                        activeLine?.characterId ?: workspace.characters.firstOrNull()?.characterId ?: "char-hero",
                        videoPath,
                        audioPath,
                        providerId
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground),
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("vls_run_lipsync_btn")
            ) {
                Text("Validate & Submit Lip-Sync Job", fontWeight = FontWeight.Bold)
            }

            if (onMuxTrackLocal != null) {
                OutlinedButton(
                    onClick = {
                        onMuxTrackLocal(
                            activeLine?.lineId,
                            activeLine?.characterId ?: workspace.characters.firstOrNull()?.characterId ?: "char-hero",
                            videoPath,
                            audioPath
                        )
                    },
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("vls_mux_track_local_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.MergeType, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Mux Dialogue Audio Track (On-Device MP4)",
                        color = CyberCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            workspace.lipSyncJobs.forEach { job ->
                val color = when (job.jobStatus) {
                    "COMPLETED" -> NeonEmerald
                    "API_NOT_CONFIGURED" -> CinemaGold
                    else -> KineRed
                }
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("v${job.versionNumber} [${job.providerId}] -> ${job.jobStatus}", color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("Segments: ${job.speechSegmentsJson} | Offset=${job.timingOffsetMs}ms", color = TextSecondary, fontSize = 10.sp)
                        Text(job.errorOrHonestyReason, color = TextPrimary, fontSize = 10.sp)
                        val outUri = job.outputVideoUri
                        if (!outUri.isNullOrBlank()) {
                            CinemaVideoPlayerBox(
                                videoUriString = outUri,
                                modifier = Modifier.fillMaxWidth().height(170.dp)
                            )
                            if (onSaveOutputToTimeline != null) {
                                OutlinedButton(
                                    onClick = {
                                        onSaveOutputToTimeline(
                                            outUri,
                                            (job.durationMs / 1000L).toInt().coerceAtLeast(1)
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add Output MP4 to Timeline", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        VlsSectionCard(
            title = "Module 10 & 14: Audio Continuity & Quality Control",
            icon = Icons.AutoMirrored.Filled.FactCheck
        ) {
            Button(
                onClick = onRunContinuityAndQc,
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = StudioBackground),
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("vls_run_qc_btn")
            ) {
                Text("Run Audio Continuity + Full QC Audit", fontWeight = FontWeight.Bold)
            }
            workspace.latestQcReport?.let { qc ->
                val qcColor = when (qc.overallStatus) {
                    AudioQcDecisionStatus.READY -> NeonEmerald
                    AudioQcDecisionStatus.WARNING -> CinemaGold
                    AudioQcDecisionStatus.BLOCKED -> KineRed
                }
                Text(qc.summary, color = qcColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                qc.checks.forEach { c ->
                    Text("• [${c.status.label}] ${c.checkName}: ${c.detail}", color = TextPrimary, fontSize = 11.sp)
                }
                qc.blockingReasons.forEach { b ->
                    Text("BLOCKER: $b", color = KineRed, fontSize = 11.sp)
                }
            }
            workspace.continuityReport?.let { cont ->
                HorizontalDivider(color = StudioCardBorder)
                Text("Continuity Alerts (${cont.warnings.size})", color = CinemaGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                cont.warnings.forEach { w ->
                    Text("• [Sc${w.sceneNumber}/${w.category}] ${w.message}", color = TextSecondary, fontSize = 10.sp)
                }
            }
        }
    }
}

private fun copyUriToLocalCacheFile(
    context: Context,
    uri: Uri,
    prefix: String,
    defaultExt: String
): File? {
    return try {
        var displayName: String? = null
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) displayName = c.getString(idx)
            }
        }
        val ext = displayName?.substringAfterLast('.', "")?.takeIf { it.isNotBlank() && it.length <= 5 }
            ?: defaultExt
        val dir = File(context.cacheDir, "lipsync_picked").apply { mkdirs() }
        val target = File(dir, "${prefix}_${System.currentTimeMillis()}.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { out -> input.copyTo(out) }
        } ?: return null
        target.takeIf { it.exists() && it.length() > 0L }
    } catch (_: Throwable) {
        null
    }
}

private fun buildVisemeTimingPreview(text: String, durationMs: Long): String {
    val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.take(8)
    if (words.isEmpty()) return ""
    val sliceMs = (durationMs / words.size).coerceAtLeast(120L)
    return words.mapIndexed { idx, w ->
        val clean = w.lowercase().trim(',', '.', '!', '?', '।')
        val viseme = when {
            clean.startsWith("p") || clean.startsWith("b") || clean.startsWith("m") || clean.startsWith("प") || clean.startsWith("म") -> "BMP(Closed)"
            clean.startsWith("f") || clean.startsWith("v") || clean.startsWith("व") -> "FV(Dental)"
            clean.startsWith("o") || clean.startsWith("u") || clean.startsWith("ओ") || clean.startsWith("उ") -> "OU(Round)"
            else -> "AEI(Open)"
        }
        "${idx * sliceMs}ms '$w'->$viseme"
    }.joinToString(" | ")
}

