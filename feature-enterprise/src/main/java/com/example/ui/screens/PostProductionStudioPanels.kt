package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.*
import com.example.editor.EditorTimelineClip
import com.example.editor.EditorTrackType
import com.example.editor19.*
import com.example.ui.theme.*
import kotlin.math.roundToInt

/**
 * Reusable Phase 19 Studio Panels shared across Phone & Tablet responsive layouts.
 */

@Composable
fun MoviePreviewMonitorCard(
    previewBitmap: Bitmap?,
    playheadMs: Long,
    totalDurationMs: Long,
    isPlaying: Boolean,
    grade: EditColorGradeEntity,
    onTogglePlay: () -> Unit,
    onSeekMs: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianBlack,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color(0xFF060608), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = "Live Graded Movie Preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text("No Frame Loaded", color = TextSecondary, fontSize = 12.sp)
                }
                Surface(
                    color = ObsidianBlack.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                ) {
                    Text(
                        "${formatPhase19Timecode(playheadMs)} / ${formatPhase19Timecode(totalDurationMs)}",
                        color = NeonEmerald,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Surface(
                    color = ObsidianBlack.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                ) {
                    Text(
                        "GRADE: ${Phase19ColorPreset.fromCode(grade.presetCode).title}",
                        color = CyberCyan,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilledIconButton(
                    onClick = onTogglePlay,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (isPlaying) CrimsonRed else NeonGold,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier.size(48.dp).testTag("p19_preview_play_btn")
                ) {
                    Icon(
                        if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause Preview" else "Play Preview"
                    )
                }
                val safeMax = totalDurationMs.coerceAtLeast(1000L).toFloat()
                Slider(
                    value = playheadMs.toFloat().coerceIn(0f, safeMax),
                    onValueChange = { onSeekMs(it.toLong()) },
                    valueRange = 0f..safeMax,
                    modifier = Modifier.weight(1f).testTag("p19_preview_scrub_slider")
                )
            }
        }
    }
}

@Composable
fun Phase19TimelinePanel(
    snapshot: PostProductionStudioSnapshot,
    selectedClipId: String?,
    playheadMs: Long,
    onSelectClip: (String?) -> Unit,
    onAssembleTimeline: () -> Unit,
    onMoveClipDelta: (String, Long) -> Unit,
    onTrimClipDuration: (String, Long) -> Unit,
    onSplitClipAtPlayhead: (String) -> Unit,
    onDuplicateClip: (String) -> Unit,
    onDeleteClip: (String) -> Unit,
    onToggleApproveClip: (String, Boolean) -> Unit,
    onSetTransition: (String, Phase19Transition, Long) -> Unit,
    onReorderSwapUp: (String) -> Unit
) {
    val selectedClip = snapshot.timelineClips.find { it.clipId == selectedClipId }
    val selectedMeta = selectedClip?.let { snapshot.clipMetadata[it.clipId] }

    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("p19_tab0_list")
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAssembleTimeline,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = Color.Black),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("p19_assemble_timeline_btn")
                ) {
                    Icon(Icons.Default.AutoAwesomeMotion, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Auto-Assemble Scenes", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        if (snapshot.recoveryAlerts.isNotEmpty()) {
            item {
                val missingCount = snapshot.organizedAssets.incompleteScenes.size
                Surface(
                    color = AdyaNeonOrange.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, AdyaNeonOrange.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "${snapshot.recoveryAlerts.size} recovery notice(s) • $missingCount incomplete scene(s) detected. Check Media tab.",
                        color = AdyaNeonOrange,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }

        if (selectedClip != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(selectedClip.title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(
                                    "${selectedClip.trackType.title} • Start ${selectedClip.startOffsetMs}ms • Dur ${selectedClip.durationMs}ms",
                                    color = TextSecondary,
                                    fontSize = 10.sp
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Lock Edit", color = NeonGold, fontSize = 10.sp)
                                Switch(
                                    checked = selectedMeta?.isUserApproved == true,
                                    onCheckedChange = { onToggleApproveClip(selectedClip.clipId, it) },
                                    modifier = Modifier.testTag("p19_lock_clip_switch")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onMoveClipDelta(selectedClip.clipId, -500L) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("p19_nudge_left_btn")
                            ) { Text("-0.5s Move", fontSize = 11.sp) }
                            OutlinedButton(
                                onClick = { onMoveClipDelta(selectedClip.clipId, +500L) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("p19_nudge_right_btn")
                            ) { Text("+0.5s Move", fontSize = 11.sp) }
                            OutlinedButton(
                                onClick = { onTrimClipDuration(selectedClip.clipId, (selectedClip.durationMs - 500L).coerceAtLeast(500L)) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("p19_trim_shorter_btn")
                            ) { Text("-0.5s Trim", fontSize = 11.sp) }
                            OutlinedButton(
                                onClick = { onTrimClipDuration(selectedClip.clipId, selectedClip.durationMs + 500L) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("p19_trim_longer_btn")
                            ) { Text("+0.5s Trim", fontSize = 11.sp) }
                            OutlinedButton(
                                onClick = { onSplitClipAtPlayhead(selectedClip.clipId) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("p19_split_btn")
                            ) { Text("Split", fontSize = 11.sp) }
                            OutlinedButton(
                                onClick = { onDuplicateClip(selectedClip.clipId) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("p19_duplicate_btn")
                            ) { Text("Duplicate", fontSize = 11.sp) }
                            if (selectedClip.trackType == EditorTrackType.MAIN_VIDEO) {
                                OutlinedButton(
                                    onClick = { onReorderSwapUp(selectedClip.clipId) },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("p19_reorder_up_btn")
                                ) { Text("Move Earlier", fontSize = 11.sp) }
                            }
                            OutlinedButton(
                                onClick = { onDeleteClip(selectedClip.clipId); onSelectClip(null) },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonRed),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("p19_delete_clip_btn")
                            ) { Text("Delete", fontSize = 11.sp) }
                        }

                        if (selectedClip.trackType == EditorTrackType.MAIN_VIDEO) {
                            Text("Transition & Duration:", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Phase19Transition.entries.forEach { tr ->
                                    val active = Phase19Transition.fromString(selectedMeta?.transitionType ?: selectedClip.transition.name) == tr
                                    FilterChip(
                                        selected = active,
                                        onClick = { onSetTransition(selectedClip.clipId, tr, tr.defaultDurationMs) },
                                        label = { Text(tr.displayName, fontSize = 10.sp) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Group clips cleanly by multi-track lanes
        EditorTrackType.entries.forEach { track ->
            val trackClips = snapshot.timelineClips.filter { it.trackType == track }.sortedBy { it.startOffsetMs }
            if (trackClips.isNotEmpty() || track == EditorTrackType.MAIN_VIDEO) {
                item(key = "hdr-${track.name}") {
                    Text(
                        "T${track.trackIndex} • ${track.title.uppercase()} (${trackClips.size})",
                        color = CyberCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                if (trackClips.isEmpty()) {
                    item(key = "empty-${track.name}") {
                        Text(
                            "No clips on ${track.title} yet. Tap Auto-Assemble Scenes.",
                            color = TextMuted,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                } else {
                    items(trackClips, key = { it.clipId }) { clip ->
                        val meta = snapshot.clipMetadata[clip.clipId]
                        val isSelected = clip.clipId == selectedClipId
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) StudioSurfaceVariant else ObsidianBlack
                            ),
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isSelected -> NeonGold
                                    meta?.isUserApproved == true -> NeonEmerald
                                    meta?.isMissingSource == true -> CrimsonRed
                                    else -> CharcoalBorder
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectClip(clip.clipId) }
                                .testTag("p19_clip_${clip.clipId}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(clip.title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                        if (meta?.isUserApproved == true) {
                                            Icon(Icons.Default.Lock, contentDescription = "User Approved Locked", tint = NeonEmerald, modifier = Modifier.size(13.dp))
                                        }
                                        if (meta?.isMissingSource == true) {
                                            Text("NO FILE", color = CrimsonRed, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Text(
                                        "In: ${clip.startOffsetMs / 1000f}s • Dur: ${clip.durationMs / 1000f}s • ${Phase19Transition.fromString(meta?.transitionType ?: clip.transition.name).displayName}",
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                Text("Edit", color = NeonGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Phase19OneClickAssemblyPanel(
    snapshot: PostProductionStudioSnapshot,
    isBusy: Boolean,
    onStartAssembly: (Phase19ColorPreset, SubtitleLanguageOption, RenderResolutionSpec, Int) -> Unit,
    onApproveAndRender: (RenderResolutionSpec, Int, Boolean) -> Unit
) {
    var chosenPreset by remember { mutableStateOf(Phase19ColorPreset.fromCode(snapshot.activeColorGrade.presetCode)) }
    var chosenLang by remember { mutableStateOf(SubtitleLanguageOption.HINDI) }
    var chosenRes by remember { mutableStateOf(RenderResolutionSpec.RES_1080P) }
    var chosenFps by remember { mutableIntStateOf(24) }
    var burnSubs by remember { mutableStateOf(true) }

    val job = snapshot.latestAssemblyJob

    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("p19_tab1_list")
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ONE-CLICK MOVIE ASSEMBLY (16-STEP PIPELINE)", color = NeonGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(
                        "Collects Screenplay, Visuals, Voices, Music/SFX, VFX -> Builds Timeline & Preview -> Requires User Approval (Step 14) -> Renders Master MP4.",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )

                    Text("Subtitle Language:", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SubtitleLanguageOption.entries.forEach { lang ->
                            FilterChip(
                                selected = chosenLang == lang,
                                onClick = { chosenLang = lang },
                                label = { Text(lang.label, fontSize = 11.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    Text("Target Resolution & FPS:", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        RenderResolutionSpec.entries.forEach { r ->
                            FilterChip(
                                selected = chosenRes == r,
                                onClick = { chosenRes = r },
                                label = { Text(r.label, fontSize = 11.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                        listOf(24, 30, 60).forEach { f ->
                            FilterChip(
                                selected = chosenFps == f,
                                onClick = { chosenFps = f },
                                label = { Text("${f}fps", fontSize = 11.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    Button(
                        onClick = { onStartAssembly(chosenPreset, chosenLang, chosenRes, chosenFps) },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("p19_start_one_click_btn")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (job == null) "Start 16-Step Movie Assembly" else "Re-Run 16-Step Movie Assembly",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (job?.status == "AWAITING_USER_APPROVAL") {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = NeonEmerald.copy(alpha = 0.14f)),
                    border = BorderStroke(1.5.dp, NeonEmerald),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "STEP 13-14 APPROVAL GATE • PREVIEW READY",
                            color = NeonEmerald,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Text(
                            "Inspect the live Preview Player, Color Grade & Continuity checks before authorizing Step 15–16 final MP4 export.",
                            color = TextPrimary,
                            fontSize = 11.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = burnSubs, onCheckedChange = { burnSubs = it })
                            Text("Burn subtitles + export .SRT sidecar", color = TextPrimary, fontSize = 11.sp)
                        }
                        Button(
                            onClick = { onApproveAndRender(chosenRes, chosenFps, burnSubs) },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = Color.Black),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("p19_approve_final_render_btn")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Approve Preview & Execute Final Render", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (job != null) {
            item {
                Text(
                    "Status: ${job.status} • Step ${job.currentStepNumber}/${job.totalSteps} (${job.currentStepLabel})",
                    color = CyberCyan,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                if (job.errorMessage.isNotBlank()) {
                    Text(job.errorMessage, color = AdyaNeonOrange, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }

        items(snapshot.assemblySteps, key = { it.stepNumber }) { step ->
            val badgeColor = when (step.status) {
                "COMPLETED" -> NeonEmerald
                "AWAITING_APPROVAL" -> NeonGold
                "BLOCKED", "FAILED" -> CrimsonRed
                "RUNNING" -> CyberCyan
                else -> TextMuted
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                border = BorderStroke(0.8.dp, badgeColor.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${step.stepNumber}. ${step.title}", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        if (step.detail.isNotBlank()) {
                            Text(step.detail, color = TextSecondary, fontSize = 10.sp)
                        }
                    }
                    Text(step.status, color = badgeColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun Phase19DirectorAndContinuityPanel(
    snapshot: PostProductionStudioSnapshot,
    onGenerateDirectorRecs: () -> Unit,
    onRespondSuggestion: (String, String) -> Unit,
    onRunContinuityAudit: () -> Unit,
    onApplyFix: (ContinuitySuggestedFix) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onGenerateDirectorRecs,
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("p19_ai_director_analyze_btn")
                ) {
                    Text("AI Director Analysis", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                Button(
                    onClick = onRunContinuityAudit,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = Color.Black),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("p19_continuity_audit_btn")
                ) {
                    Text("9-Check Continuity", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }

        val latestReport = snapshot.latestContinuityReport
        if (latestReport != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                    border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("AI STORY CONTINUITY EDITOR", color = NeonGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(latestReport.summary, color = TextPrimary, fontSize = 11.sp)
                        snapshot.continuityChecks.forEach { chk ->
                            val cCol = when (chk.status) {
                                "PASS" -> NeonEmerald
                                "WARNING" -> AdyaNeonOrange
                                else -> CrimsonRed
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${chk.checkNumber}. ${chk.dimension}", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Text(chk.status, color = cCol, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(chk.detail, color = TextSecondary, fontSize = 10.sp)
                        }
                        if (snapshot.continuityFixes.isNotEmpty()) {
                            HorizontalDivider(color = CharcoalBorder, modifier = Modifier.padding(vertical = 4.dp))
                            Text("Suggested Fixes:", color = CyberCyan, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            snapshot.continuityFixes.forEach { fix ->
                                OutlinedButton(
                                    onClick = { onApplyFix(fix) },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text("Fix: ${fix.title}", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                "AI DIRECTOR EDIT RECOMMENDATIONS (${snapshot.directorSuggestions.size})",
                color = CyberCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

        items(snapshot.directorSuggestions, key = { it.suggestionId }) { rec ->
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                border = BorderStroke(1.dp, CharcoalBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(rec.title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Text(rec.status, color = NeonGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(rec.rationale, color = TextSecondary, fontSize = 11.sp)
                    if (rec.status == "PENDING") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onRespondSuggestion(rec.suggestionId, "APPROVED") },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = Color.Black),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Approve Cut", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            OutlinedButton(
                                onClick = { onRespondSuggestion(rec.suggestionId, "REJECTED") },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Reject", fontSize = 11.sp) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Phase19ColorGradingPanel(
    activeGrade: EditColorGradeEntity,
    onApplyPreset: (Phase19ColorPreset) -> Unit,
    onUpdateGrade: (EditColorGradeEntity) -> Unit,
    onOpenAiColorGrade: () -> Unit = {}
) {
    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("p19_tab3_list")
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.65f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "AI CINEMATIC COLOR GRADE (GEMINI VISION)",
                        color = CyberCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Analyze any video frame with Gemini Vision to get DP lighting diagnostics and genre-inspired color grading presets.",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Button(
                        onClick = onOpenAiColorGrade,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberCyan,
                            contentColor = Color.Black
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("p19_open_ai_color_grade_btn")
                    ) {
                        Text("Launch AI Frame Color Grader", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Text("8 PROFESSIONAL COLOR GRADING PRESETS", color = NeonGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Phase19ColorPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = activeGrade.presetCode.equals(preset.name, true),
                        onClick = { onApplyPreset(preset) },
                        label = { Text(preset.title, fontSize = 11.sp) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("p19_grade_preset_${preset.name}")
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                border = BorderStroke(1.dp, CharcoalBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GradeSliderRow("Exposure", activeGrade.exposure, -2f..2f) { onUpdateGrade(activeGrade.copy(exposure = it)) }
                    GradeSliderRow("Contrast", activeGrade.contrast, 0.5f..2f) { onUpdateGrade(activeGrade.copy(contrast = it)) }
                    GradeSliderRow("Highlights", activeGrade.highlights, 0.5f..1.5f) { onUpdateGrade(activeGrade.copy(highlights = it)) }
                    GradeSliderRow("Shadows", activeGrade.shadows, 0.5f..1.5f) { onUpdateGrade(activeGrade.copy(shadows = it)) }
                    GradeSliderRow("Saturation", activeGrade.saturation, 0f..2f) { onUpdateGrade(activeGrade.copy(saturation = it)) }
                    GradeSliderRow("Temperature", activeGrade.temperature, -1f..1f) { onUpdateGrade(activeGrade.copy(temperature = it)) }
                    GradeSliderRow("Tint (Green/Mag)", activeGrade.tint, -1f..1f) { onUpdateGrade(activeGrade.copy(tint = it)) }
                    GradeSliderRow("White Balance (${activeGrade.whiteBalanceKelvin}K)", activeGrade.whiteBalanceKelvin.toFloat(), 2500f..9500f) {
                        onUpdateGrade(activeGrade.copy(whiteBalanceKelvin = it.roundToInt()))
                    }
                    HorizontalDivider(color = CharcoalBorder)
                    Text(
                        "LUT Status: ${activeGrade.lutEngineStatus} (Real ColorMatrix & tonal curve applied on Preview + MP4 frames; 3D .cube OpenGL GPU shader requires external renderer).",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun GradeSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = TextPrimary, fontSize = 11.sp)
            Text(String.format("%.2f", value), color = CyberCyan, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}

@Composable
fun Phase19AudioAndSubtitlesPanel(
    snapshot: PostProductionStudioSnapshot,
    onSyncAudioAndDuck: () -> Unit,
    onGenerateSubtitles: (SubtitleLanguageOption, SubtitlePositionOption, String) -> Unit,
    onExportSrt: () -> Unit,
    lastSrtPath: String?
) {
    var lang by remember { mutableStateOf(SubtitleLanguageOption.HINDI) }
    var pos by remember { mutableStateOf(SubtitlePositionOption.BOTTOM) }
    var font by remember { mutableStateOf("Sans") }

    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("AUDIO-VIDEO SYNC & MUSIC DUCKING", color = NeonEmerald, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(snapshot.audioSyncReport.summary, color = TextPrimary, fontSize = 11.sp)
                    if (snapshot.audioSyncReport.outOfSyncWarnings.isNotEmpty()) {
                        snapshot.audioSyncReport.outOfSyncWarnings.forEach { w ->
                            Text("• $w", color = AdyaNeonOrange, fontSize = 10.sp)
                        }
                    }
                    Button(
                        onClick = onSyncAudioAndDuck,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("p19_sync_audio_duck_btn")
                    ) {
                        Text("Sync Dialogue + Mix Ducked WAV", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("AUTOMATIC SUBTITLE ENGINE (HINDI / ENGLISH / ODIA)", color = NeonGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(
                        "Cloud Speech-to-Text ASR: API Not Configured — accurately timing cues from Screenplay & Phase 16 Multilingual Dialogue.",
                        color = CyberCyan,
                        fontSize = 10.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SubtitleLanguageOption.entries.forEach { l ->
                            FilterChip(
                                selected = lang == l,
                                onClick = { lang = l },
                                label = { Text(l.label, fontSize = 11.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        SubtitlePositionOption.entries.forEach { p ->
                            FilterChip(
                                selected = pos == p,
                                onClick = { pos = p },
                                label = { Text(p.name, fontSize = 10.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                        listOf("Sans", "Serif", "Mono").forEach { f ->
                            FilterChip(
                                selected = font == f,
                                onClick = { font = f },
                                label = { Text(f, fontSize = 10.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onGenerateSubtitles(lang, pos, font) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = Color.Black),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("p19_gen_subtitles_btn")
                        ) { Text("Generate Subtitles", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                        OutlinedButton(
                            onClick = onExportSrt,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("p19_export_srt_btn")
                        ) { Text("Export .SRT", fontSize = 11.sp) }
                    }
                    if (!lastSrtPath.isNullOrBlank()) {
                        Text("SRT Saved: ${lastSrtPath.substringAfterLast('/')}", color = NeonEmerald, fontSize = 10.sp)
                    }
                }
            }
        }

        items(snapshot.subtitleCues, key = { it.cueId }) { cue ->
            Card(colors = CardDefaults.cardColors(containerColor = ObsidianBlack), border = BorderStroke(0.5.dp, CharcoalBorder)) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        "Scene ${cue.sceneNumber} (${cue.language}) • ${cue.startTimeMs}ms -> ${cue.endTimeMs}ms • ${cue.position}",
                        color = CyberCyan,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text("${cue.speakerName}: ${cue.text}", color = TextPrimary, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun Phase19VersionsAndMediaPanel(
    snapshot: PostProductionStudioSnapshot,
    onSaveVersion: (MovieEditVersionType, String) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onRestoreVersion: (String) -> Unit,
    onApproveVersion: (String) -> Unit,
    onExecuteRecovery: (String) -> Unit,
    onRefreshMedia: () -> Unit
) {
    var selectedType by remember { mutableStateOf(MovieEditVersionType.DIRECTORS_CUT) }
    var diffSummary by remember { mutableStateOf<MovieVersionDiffSummary?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (snapshot.recoveryAlerts.isNotEmpty()) {
            item {
                Text("ERROR RECOVERY & MISSING CLIP DETECTION", color = AdyaNeonOrange, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            items(snapshot.recoveryAlerts, key = { it.alertId }) { alert ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                    border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(alert.title, color = CrimsonRed, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text(alert.detail, color = TextSecondary, fontSize = 10.sp)
                        }
                        OutlinedButton(
                            onClick = { onExecuteRecovery(alert.actionCode) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(alert.recoveryActionLabel, fontSize = 10.sp) }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("MOVIE VERSION MANAGEMENT & UNDO/REDO", color = NeonGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        MovieEditVersionType.entries.forEach { t ->
                            FilterChip(
                                selected = selectedType == t,
                                onClick = { selectedType = t },
                                label = { Text(t.displayName, fontSize = 10.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onSaveVersion(selectedType, "${selectedType.displayName} Snapshot") },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = Color.Black),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("p19_save_version_btn")
                        ) { Text("Save Version", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                        OutlinedButton(
                            onClick = onUndo,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("p19_undo_btn")
                        ) { Text("Undo", fontSize = 11.sp) }
                        OutlinedButton(
                            onClick = onRedo,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("p19_redo_btn")
                        ) { Text("Redo", fontSize = 11.sp) }
                    }
                }
            }
        }

        if (snapshot.editVersions.size >= 2) {
            item {
                val v1 = snapshot.editVersions[0]
                val v2 = snapshot.editVersions[1]
                OutlinedButton(
                    onClick = {
                        val lIds = v1.clipCount
                        val rIds = v2.clipCount
                        diffSummary = MovieVersionDiffSummary(
                            "v${v1.versionNumber} (${v1.label})",
                            "v${v2.versionNumber} (${v2.label})",
                            (lIds - rIds).coerceAtLeast(0),
                            (rIds - lIds).coerceAtLeast(0),
                            v1.totalDurationMs - v2.totalDurationMs,
                            "${v1.clipCount} vs ${v2.clipCount} clips"
                        )
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Compare Latest 2 Versions (v${v1.versionNumber} vs v${v2.versionNumber})", fontSize = 11.sp)
                }
                diffSummary?.let { d ->
                    Text("${d.leftVersionLabel} <-> ${d.rightVersionLabel}: ${d.notes}", color = CyberCyan, fontSize = 10.sp)
                }
            }
        }

        items(snapshot.editVersions, key = { it.versionId }) { ver ->
            Card(colors = CardDefaults.cardColors(containerColor = ObsidianBlack), border = BorderStroke(0.8.dp, CharcoalBorder)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "v${ver.versionNumber} • ${ver.label} (${ver.versionType})${if (ver.isLocked) " [LOCKED]" else ""}",
                            color = if (ver.isUndone) TextMuted else TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                        Text("${ver.clipCount} clips • ${ver.totalDurationMs}ms • ${ver.actionType}", color = TextSecondary, fontSize = 10.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(onClick = { onRestoreVersion(ver.versionId) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Restore", fontSize = 10.sp)
                        }
                        if (!ver.isLocked) {
                            OutlinedButton(onClick = { onApproveVersion(ver.versionId) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Lock", fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("ORGANIZED MEDIA LIBRARY (${snapshot.organizedAssets.entries.size})", color = CyberCyan, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                TextButton(onClick = onRefreshMedia) { Text("Refresh", fontSize = 11.sp) }
            }
        }

        items(snapshot.organizedAssets.entries, key = { "${it.assetId}-${it.assetType}" }) { asset ->
            Card(colors = CardDefaults.cardColors(containerColor = ObsidianBlack), border = BorderStroke(0.5.dp, CharcoalBorder)) {
                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sc${asset.sceneNumber}.Sh${asset.shotNumber} • ${asset.title}", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text("${asset.assetType} • v${asset.generationVersion} • ${asset.characterName}", color = TextSecondary, fontSize = 10.sp)
                    }
                    Text(
                        if (asset.isPresentOnDisk) "ON DISK" else "MISSING",
                        color = if (asset.isPresentOnDisk) NeonEmerald else CrimsonRed,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun Phase19ExportCenterPanel(
    snapshot: PostProductionStudioSnapshot,
    isBusy: Boolean,
    onRenderMovie: (RenderResolutionSpec, Int, String, SubtitleLanguageOption, Boolean, Boolean, String) -> Unit,
    onRetryRender: (String, Boolean) -> Unit,
    onSaveToSharedMovies: (MasterRenderJobEntity) -> Unit,
    onShareExport: (MasterRenderJobEntity) -> Unit
) {
    var res by remember { mutableStateOf(RenderResolutionSpec.RES_1080P) }
    var fps by remember { mutableIntStateOf(24) }
    var audioQ by remember { mutableStateOf("AAC_192K") }
    var subLang by remember { mutableStateOf(SubtitleLanguageOption.HINDI) }
    var burnSubs by remember { mutableStateOf(true) }
    var exportSrt by remember { mutableStateOf(true) }
    var dest by remember { mutableStateOf("APP_PRIVATE") }

    val estMb = res.estimateSizeBytes(snapshot.totalTimelineDurationMs.coerceAtLeast(3000L), true) / (1024f * 1024f)

    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("p19_tab6_list")
    ) {
        snapshot.renderCapabilities?.let { caps ->
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                    border = BorderStroke(1.dp, if (caps.hasAvcEncoder) NeonEmerald.copy(alpha = 0.6f) else AdyaNeonOrange.copy(alpha = 0.7f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("HARDWARE & PIPELINE CAPABILITIES", color = CyberCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("Max Verified Output: ${caps.maxSupportedRenderLabel} • Source Max: ${caps.maxSourceLabel}", color = TextPrimary, fontSize = 11.sp)
                        caps.honestCapabilityNotes.forEach { note ->
                            Text("• $note", color = TextSecondary, fontSize = 10.sp)
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = ObsidianBlack), border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.6f))) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("SUPREME RENDERING ENGINE & EXPORT CENTER", color = NeonGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        RenderResolutionSpec.entries.forEach { r ->
                            FilterChip(selected = res == r, onClick = { res = r }, label = { Text(r.label, fontSize = 11.sp) }, modifier = Modifier.heightIn(min = 48.dp))
                        }
                        listOf(24, 30, 60).forEach { f ->
                            FilterChip(selected = fps == f, onClick = { fps = f }, label = { Text("${f}fps", fontSize = 11.sp) }, modifier = Modifier.heightIn(min = 48.dp))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf("APP_PRIVATE" to "App Storage", "SHARED_MOVIES" to "Shared Movies", "CLOUD_WORKER" to "Cloud Render").forEach { (code, label) ->
                            FilterChip(selected = dest == code, onClick = { dest = code }, label = { Text(label, fontSize = 10.sp) }, modifier = Modifier.heightIn(min = 48.dp))
                        }
                    }
                    Text(
                        "Runtime: ${snapshot.totalTimelineDurationMs / 1000f}s • Estimated MP4 Size: ${String.format("%.2f MB", estMb)}",
                        color = CyberCyan,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Button(
                        onClick = { onRenderMovie(res, fps, audioQ, subLang, burnSubs, exportSrt, dest) },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("p19_execute_render_btn")
                    ) {
                        Icon(Icons.Default.MovieFilter, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Render Final MP4 (${res.label} @ ${fps}fps)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Text("EXPORT HISTORY (${snapshot.renderJobs.size})", color = CyberCyan, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }

        items(snapshot.renderJobs, key = { it.jobId }) { job ->
            val stCol = when (job.status) {
                "COMPLETED" -> NeonEmerald
                "BLOCKED", "FAILED" -> CrimsonRed
                else -> CyberCyan
            }
            Card(colors = CardDefaults.cardColors(containerColor = ObsidianBlack), border = BorderStroke(1.dp, stCol.copy(alpha = 0.6f))) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(job.outputFileName, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Text(job.status, color = stCol, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "${job.actualResolution} • ${job.fps}fps • ${job.durationMs / 1000f}s • ${if (job.actualFileSizeBytes > 0) "${job.actualFileSizeBytes / 1024} KB" else "Est ${job.estimatedSizeBytes / 1024} KB"}",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                    if (job.errorMessage.isNotBlank()) {
                        Text(job.errorMessage, color = AdyaNeonOrange, fontSize = 10.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (job.status == "COMPLETED" && job.verifiedRealMp4) {
                            OutlinedButton(onClick = { onSaveToSharedMovies(job) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Save to Movies", fontSize = 10.sp)
                            }
                            OutlinedButton(onClick = { onShareExport(job) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Share MP4", fontSize = 10.sp)
                            }
                        } else if (job.status == "FAILED" || job.status == "BLOCKED") {
                            OutlinedButton(onClick = { onRetryRender(job.jobId, true) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Retry at 720p", fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

fun formatPhase19Timecode(ms: Long): String {
    val totalSec = ms.coerceAtLeast(0L) / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val frames = ((ms % 1000L) / 41L).toInt()
    return String.format("%02d:%02d:%02d", mins, secs, frames)
}
