package com.example.ui.screens

import java.util.Locale
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.editor.*
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.components.CinematicColorGradingSheet
import com.example.ui.components.CinematicTransitionLibrarySheet
import com.example.ui.components.LutPreviewFrameCanvas
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import java.util.UUID
import kotlin.math.roundToInt
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.LastPage
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp

/**
 * TimelineEditorScreen
 *
 * Professional 9-track cinematic timeline editor in Jetpack Compose featuring:
 * - Multi-track grouping by Category (Video, Audio, Subtitles)
 * - TimelineTrack data model representation with track volume, mute, and lock controls
 * - Smooth horizontal scrolling with custom timecode ruler
 * - Interactive horizontal drag-and-drop repositioning with magnet snapping
 * - In/Out trim handles for selected clips
 * - Synchronized red cinema playhead needle with scrub gestures
 * - Real-time synchronized cinema monitor preview with burned-in subtitles
 * - Split clip at playhead, volume adjustment, transitions, and color grading
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineEditorScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activeProject by viewModel.activeProject.collectAsState()
    val rawClips by viewModel.editorTimelineClips.collectAsState()

    // Track states: Mute, Lock, Volume
    val mutedTracks = remember { mutableStateListOf<EditorTrackType>() }
    val lockedTracks = remember { mutableStateListOf<EditorTrackType>() }
    val trackVolumes = remember { mutableStateMapOf<EditorTrackType, Float>() }

    // Map raw clips into TimelineTrack data models grouped by track
    val timelineTracks = remember(rawClips, mutedTracks.toList(), lockedTracks.toList(), trackVolumes.toMap()) {
        EditorTrackType.entries.map { type ->
            TimelineTrack(
                trackType = type,
                name = type.title,
                category = type.category,
                isMuted = mutedTracks.contains(type),
                isLocked = lockedTracks.contains(type),
                volume = trackVolumes[type] ?: 1.0f,
                clips = rawClips.filter { it.trackType == type }.sortedBy { it.startOffsetMs }
            )
        }
    }

    // Timeline calculation
    val maxTimelineMs = remember(rawClips) {
        rawClips.maxOfOrNull { it.startOffsetMs + it.durationMs }?.coerceAtLeast(15000L) ?: 30000L
    }

    // Playhead state
    var currentPlayheadMs by remember { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }
    var zoomLevelPxPerSec by remember { mutableFloatStateOf(65f) } // 65 px per second
    var selectedClipId by remember { mutableStateOf<String?>(null) }
    var snapToClips by remember { mutableStateOf(true) }
    var showAddClipDialog by remember { mutableStateOf(false) }
    var transitionPickerClipId by remember { mutableStateOf<String?>(null) }
    var colorGradingClipId by remember { mutableStateOf<String?>(null) }

    // Real-time playback loop
    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            delay(41) // ~24 frames per second
            currentPlayheadMs += 41
            if (currentPlayheadMs >= maxTimelineMs) {
                currentPlayheadMs = 0L
                isPlaying = false
            }
        }
    }

    // Active video clip under playhead
    val activeVideoClip = remember(currentPlayheadMs, rawClips, mutedTracks.toList()) {
        val nonMutedClips = rawClips.filterNot { mutedTracks.contains(it.trackType) }
        nonMutedClips.firstOrNull {
            it.trackType == EditorTrackType.MAIN_VIDEO &&
            currentPlayheadMs >= it.startOffsetMs &&
            currentPlayheadMs < (it.startOffsetMs + it.durationMs)
        } ?: nonMutedClips.firstOrNull {
            (it.trackType == EditorTrackType.SECONDARY_VIDEO || it.trackType == EditorTrackType.VFX_OVERLAY) &&
            currentPlayheadMs >= it.startOffsetMs &&
            currentPlayheadMs < (it.startOffsetMs + it.durationMs)
        }
    }

    // Active subtitle under playhead
    val activeSubtitle = remember(currentPlayheadMs, rawClips, mutedTracks.toList()) {
        if (mutedTracks.contains(EditorTrackType.SUBTITLE) && mutedTracks.contains(EditorTrackType.CHARACTER_DIALOGUE)) {
            ""
        } else {
            rawClips.firstOrNull {
                (it.trackType == EditorTrackType.SUBTITLE || it.trackType == EditorTrackType.CHARACTER_DIALOGUE) &&
                !mutedTracks.contains(it.trackType) &&
                currentPlayheadMs >= it.startOffsetMs &&
                currentPlayheadMs < (it.startOffsetMs + it.durationMs)
            }?.subtitleText ?: ""
        }
    }

    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DeepCharcoal,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "SUPREME FILM EDITOR",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = TextPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                color = NeonGold.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    "9-TRACK MULTI-LANE",
                                    color = NeonGold,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            "${activeProject.title} • TC: ${formatTimecode(currentPlayheadMs)}",
                            fontSize = 11.sp,
                            color = TextSecondary,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                        modifier = Modifier.testTag("timeline_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                actions = {
                    // Magnet Snap Toggle
                    IconButton(
                        onClick = {
                            snapToClips = !snapToClips
                            Toast.makeText(context, if (snapToClips) "Magnet Snap: ON" else "Magnet Snap: OFF", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("timeline_snap_toggle")
                    ) {
                        Icon(
                            Icons.Default.FlashOn,
                            contentDescription = "Magnet Snap",
                            tint = if (snapToClips) NeonGold else TextSecondary
                        )
                    }
                    // Save Timeline Session
                    IconButton(
                        onClick = {
                            viewModel.saveTimelineSession()
                            Toast.makeText(context, "Timeline session saved to Vault!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("timeline_save_session")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = "Save Timeline", tint = NeonEmerald)
                    }
                    // Auto-Assemble Screenplay
                    IconButton(
                        onClick = { viewModel.runAutoAssembly() },
                        modifier = Modifier.testTag("timeline_auto_assemble")
                    ) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = "Auto Assemble Screenplay", tint = CyberCyan)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBlack)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // ==========================================
            // 1. CINEMA MONITOR PREVIEW (Upper Half)
            // ==========================================
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .background(ObsidianCore)
                    .padding(6.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxSize(),
                    colors = CardDefaults.cardColors(containerColor = Color.Black),
                    border = BorderStroke(1.dp, CharcoalBorder),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (activeVideoClip != null) {
                            val activeClipLut = remember(activeVideoClip.colorGradingPreset) {
                                CinematicLutLibrary.byLegacyPreset(activeVideoClip.colorGradingPreset)
                            }
                            LutPreviewFrameCanvas(
                                lut = activeClipLut,
                                intensity = 0.85f,
                                playheadPhase = (currentPlayheadMs % 1000L) / 1000f,
                                modifier = Modifier.fillMaxSize()
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Surface(
                                    color = NeonGold.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        activeVideoClip.trackType.title,
                                        color = NeonGold,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    activeVideoClip.title,
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        "Transition: ${activeVideoClip.transition.displayName}",
                                        color = CyberCyan,
                                        fontSize = 10.sp
                                    )
                                    Text("•", color = TextSecondary, fontSize = 10.sp)
                                    Text(
                                        "Grade: ${activeVideoClip.colorGradingPreset.title}",
                                        color = NeonGold,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    Icons.Default.MovieFilter,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "NO VIDEO CLIP AT PLAYHEAD",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Burned-in Subtitle Overlay (Lower Third)
                        if (activeSubtitle.isNotBlank()) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.82f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(0.5.dp, NeonGold.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 10.dp, start = 16.dp, end = 16.dp)
                            ) {
                                Text(
                                    "\"$activeSubtitle\"",
                                    color = NeonGold,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Timecode badge (Top-Right)
                        Surface(
                            color = ObsidianBlack.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(0.5.dp, NeonEmerald.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                        ) {
                            Text(
                                formatTimecode(currentPlayheadMs),
                                color = NeonEmerald,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // ==========================================
            // 2. PLAYBACK TRANSPORT & TOOL CONTROL STRIP
            // ==========================================
            Surface(
                color = ObsidianBlack,
                border = BorderStroke(1.dp, CharcoalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Transport buttons
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Rewind to 0
                        IconButton(
                            onClick = { currentPlayheadMs = 0L },
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("timeline_rewind_button")
                        ) {
                            Icon(Icons.Default.FirstPage, contentDescription = "To Start", tint = TextPrimary)
                        }

                        // Step -1 frame (41ms)
                        IconButton(
                            onClick = { currentPlayheadMs = (currentPlayheadMs - 41L).coerceAtLeast(0L) },
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("timeline_step_back_button")
                        ) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = "-1 Frame", tint = TextSecondary)
                        }

                        // Play / Pause
                        FilledIconButton(
                            onClick = { isPlaying = !isPlaying },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = if (isPlaying) CrimsonRed else NeonGold,
                                contentColor = Color.Black
                            ),
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("timeline_play_pause_button")
                        ) {
                            Icon(
                                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // Step +1 frame (41ms)
                        IconButton(
                            onClick = { currentPlayheadMs = (currentPlayheadMs + 41L).coerceAtMost(maxTimelineMs) },
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("timeline_step_forward_button")
                        ) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "+1 Frame", tint = TextSecondary)
                        }

                        // Forward to End
                        IconButton(
                            onClick = { currentPlayheadMs = maxTimelineMs },
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("timeline_forward_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.LastPage, contentDescription = "To End", tint = TextPrimary)
                        }
                    }

                    // Split clip at Playhead
                    IconButton(
                        onClick = {
                            selectedClipId?.let { clipId ->
                                viewModel.splitTimelineClip(clipId, currentPlayheadMs)
                                Toast.makeText(context, "Clip split at ${formatTimecode(currentPlayheadMs)}", Toast.LENGTH_SHORT).show()
                            } ?: Toast.makeText(context, "Select a clip to split first", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("timeline_split_button")
                    ) {
                        Icon(Icons.Default.ContentCut, contentDescription = "Split Clip", tint = CyberCyan)
                    }

                    // Add Clip Button
                    IconButton(
                        onClick = { showAddClipDialog = true },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("timeline_add_clip_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Clip", tint = NeonGold)
                    }

                    // Zoom Controls
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { zoomLevelPxPerSec = (zoomLevelPxPerSec * 0.8f).coerceAtLeast(25f) },
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.ZoomOut, contentDescription = "Zoom Out", tint = TextSecondary, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            "${zoomLevelPxPerSec.toInt()}px/s",
                            color = TextSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        IconButton(
                            onClick = { zoomLevelPxPerSec = (zoomLevelPxPerSec * 1.25f).coerceAtMost(160f) },
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.ZoomIn, contentDescription = "Zoom In", tint = TextSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // ==========================================
            // 3. ASSOCIATED MULTI-TRACK COMPONENT
            // ==========================================
            TimelineMultiTrackComponent(
                tracks = timelineTracks,
                totalTimelineMs = maxTimelineMs,
                zoomLevelPxPerSec = zoomLevelPxPerSec,
                currentPlayheadMs = currentPlayheadMs,
                selectedClipId = selectedClipId,
                snapToClips = snapToClips,
                onSelectClip = { selectedClipId = it },
                onClipOffsetChanged = { clipId, newOffsetMs, durationMs ->
                    viewModel.updateClipTrim(clipId, newOffsetMs, durationMs)
                },
                onPlayheadSeek = { currentPlayheadMs = it },
                onToggleMuteTrack = { trackType ->
                    if (mutedTracks.contains(trackType)) {
                        mutedTracks.remove(trackType)
                    } else {
                        mutedTracks.add(trackType)
                    }
                },
                onToggleLockTrack = { trackType ->
                    if (lockedTracks.contains(trackType)) {
                        lockedTracks.remove(trackType)
                    } else {
                        lockedTracks.add(trackType)
                    }
                },
                onVolumeChangeTrack = { trackType, vol ->
                    trackVolumes[trackType] = vol
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            // ==========================================
            // 4. SELECTED CLIP INSPECTOR PANEL (Bottom)
            // ==========================================
            val currentSelectedClip = remember(selectedClipId, rawClips) {
                rawClips.find { it.clipId == selectedClipId }
            }

            AnimatedVisibility(visible = currentSelectedClip != null) {
                if (currentSelectedClip != null) {
                    SelectedClipInspector(
                        clip = currentSelectedClip,
                        onClose = { selectedClipId = null },
                        onDelete = {
                            viewModel.deleteTimelineClip(currentSelectedClip.clipId)
                            selectedClipId = null
                            Toast.makeText(context, "Clip deleted", Toast.LENGTH_SHORT).show()
                        },
                        onVolumeChange = { vol ->
                            viewModel.updateClipVolume(currentSelectedClip.clipId, vol)
                        },
                        onTransitionChange = { trans ->
                            viewModel.updateClipTransition(currentSelectedClip.clipId, trans)
                        },
                        onOpenTransitionLibrary = {
                            transitionPickerClipId = currentSelectedClip.clipId
                        },
                        onColorGradeChange = { grade ->
                            viewModel.updateClipColorGrade(currentSelectedClip.clipId, grade)
                        },
                        onOpenColorGradingSheet = {
                            colorGradingClipId = currentSelectedClip.clipId
                        },
                        onDurationChange = { dur ->
                            viewModel.updateClipTrim(currentSelectedClip.clipId, currentSelectedClip.startOffsetMs, dur)
                        }
                    )
                }
            }
        }
    }

    // Custom Cinematic Transitions Library Sheet for 9-Track Timeline Clips
    val pickerClip = remember(transitionPickerClipId, rawClips) {
        rawClips.find { it.clipId == transitionPickerClipId }
    }
    if (pickerClip != null) {
        val currentPreset = CinematicTransitionLibrary.byLegacyTransition(pickerClip.transition)
        val sameTrackClips = rawClips.filter { it.trackType == pickerClip.trackType }.sortedBy { it.startOffsetMs }
        val nextClip = sameTrackClips.firstOrNull { it.startOffsetMs >= pickerClip.startOffsetMs + pickerClip.durationMs }
        CinematicTransitionLibrarySheet(
            outgoingClipTitle = pickerClip.title,
            incomingClipTitle = nextClip?.title ?: "Next Timeline Cut",
            initialTransitionId = currentPreset.id,
            initialDurationMs = currentPreset.defaultDurationMs,
            initialEasing = currentPreset.defaultEasing,
            showApplyToAllAction = sameTrackClips.size > 1,
            onDismiss = { transitionPickerClipId = null },
            onApplyTransition = { transitionId, _, _ ->
                val chosen = CinematicTransitionLibrary.byId(transitionId)
                viewModel.updateClipTransition(pickerClip.clipId, chosen.legacyTransition)
                Toast.makeText(context, "Applied ${chosen.name} to ${pickerClip.title}", Toast.LENGTH_SHORT).show()
                transitionPickerClipId = null
            },
            onApplyToAllClips = { transitionId, _, _ ->
                val chosen = CinematicTransitionLibrary.byId(transitionId)
                sameTrackClips.forEach { clip ->
                    viewModel.updateClipTransition(clip.clipId, chosen.legacyTransition)
                }
                Toast.makeText(context, "Applied ${chosen.name} to ${sameTrackClips.size} clips", Toast.LENGTH_SHORT).show()
                transitionPickerClipId = null
            }
        )
    }

    // Cinematic Color Grading LUT Studio Sheet for 9-Track Timeline Clips
    val gradingPickerClip = remember(colorGradingClipId, rawClips) {
        rawClips.find { it.clipId == colorGradingClipId }
    }
    if (gradingPickerClip != null) {
        val initialLut = CinematicLutLibrary.byLegacyPreset(gradingPickerClip.colorGradingPreset)
        val sameTrackVideoClips = rawClips.filter { it.trackType.category == TrackCategory.VIDEO }
        CinematicColorGradingSheet(
            clipTitle = gradingPickerClip.title,
            initialLutIdOrFilter = initialLut.id,
            showApplyToAllVideo = sameTrackVideoClips.size > 1,
            onDismiss = { colorGradingClipId = null },
            onApplyToClip = { lut, _, _, _, _ ->
                viewModel.updateClipColorGrade(gradingPickerClip.clipId, lut.legacyPreset)
                Toast.makeText(context, "Applied ${lut.name} LUT to ${gradingPickerClip.title}", Toast.LENGTH_SHORT).show()
                colorGradingClipId = null
            },
            onApplyToAllVideo = { lut, _, _, _, _ ->
                sameTrackVideoClips.forEach { clip ->
                    viewModel.updateClipColorGrade(clip.clipId, lut.legacyPreset)
                }
                Toast.makeText(context, "Applied ${lut.name} LUT to ${sameTrackVideoClips.size} video clips", Toast.LENGTH_SHORT).show()
                colorGradingClipId = null
            }
        )
    }

    // Add Clip Dialog
    if (showAddClipDialog) {
        AddClipModalDialog(
            onDismiss = { showAddClipDialog = false },
            onAddClip = { trackType, title, durationMs, subtitle ->
                val newClip = EditorTimelineClip(
                    clipId = UUID.randomUUID().toString(),
                    projectId = activeProject.id,
                    trackType = trackType,
                    title = title,
                    filePath = "",
                    startOffsetMs = currentPlayheadMs,
                    durationMs = durationMs,
                    subtitleText = subtitle
                )
                viewModel.addTimelineClip(newClip)
                showAddClipDialog = false
                Toast.makeText(context, "Clip added to ${trackType.title}", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

// ==========================================
// ASSOCIATED TIMELINE MULTI-TRACK COMPONENT
// ==========================================
/**
 * Associated UI component that renders multiple horizontal tracks for video, audio,
 * and subtitles in the TimelineEditorScreen.
 */
@Composable
fun TimelineMultiTrackComponent(
    tracks: List<TimelineTrack>,
    totalTimelineMs: Long,
    zoomLevelPxPerSec: Float,
    currentPlayheadMs: Long,
    selectedClipId: String?,
    snapToClips: Boolean,
    onSelectClip: (String?) -> Unit,
    onClipOffsetChanged: (clipId: String, newOffsetMs: Long, durationMs: Long) -> Unit,
    onPlayheadSeek: (Long) -> Unit,
    onToggleMuteTrack: (EditorTrackType) -> Unit,
    onToggleLockTrack: (EditorTrackType) -> Unit,
    onVolumeChangeTrack: (EditorTrackType, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val timelineScrollState = rememberScrollState()
    val timelineWidthDp = remember(totalTimelineMs, zoomLevelPxPerSec) {
        ((totalTimelineMs / 1000f) * zoomLevelPxPerSec).coerceAtLeast(900f).dp
    }

    // Group tracks by category
    val videoTracks = remember(tracks) { tracks.filter { it.category == TrackCategory.VIDEO } }
    val audioTracks = remember(tracks) { tracks.filter { it.category == TrackCategory.AUDIO } }
    val subtitleTracks = remember(tracks) { tracks.filter { it.category == TrackCategory.SUBTITLE } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DeepCharcoal)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .horizontalScroll(timelineScrollState)
        ) {
            // Left Track Control Headers (Fixed width)
            Column(
                modifier = Modifier
                    .width(155.dp)
                    .fillMaxHeight()
                    .background(ObsidianBlack)
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                // Time Ruler Header Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .background(StudioSurfaceVariant),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        "9 CINEMA TRACKS",
                        color = NeonGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                // Render Section: Video Tracks
                TrackCategoryHeader(title = "VIDEO LANES", icon = Icons.Default.MovieCreation, color = Color(0xFF2563EB))
                videoTracks.forEach { track ->
                    TimelineTrackHeader(
                        track = track,
                        onToggleMute = { onToggleMuteTrack(track.trackType) },
                        onToggleLock = { onToggleLockTrack(track.trackType) }
                    )
                }

                // Render Section: Audio Tracks
                TrackCategoryHeader(title = "AUDIO LANES", icon = Icons.Default.MusicNote, color = Color(0xFF059669))
                audioTracks.forEach { track ->
                    TimelineTrackHeader(
                        track = track,
                        onToggleMute = { onToggleMuteTrack(track.trackType) },
                        onToggleLock = { onToggleLockTrack(track.trackType) }
                    )
                }

                // Render Section: Subtitle Tracks
                TrackCategoryHeader(title = "SUBTITLE LANES", icon = Icons.Default.Subtitles, color = Color(0xFFFFD700))
                subtitleTracks.forEach { track ->
                    TimelineTrackHeader(
                        track = track,
                        onToggleMute = { onToggleMuteTrack(track.trackType) },
                        onToggleLock = { onToggleLockTrack(track.trackType) }
                    )
                }
            }

            // Right Timeline Canvas with horizontal tracks & playhead
            Box(
                modifier = Modifier
                    .width(timelineWidthDp)
                    .fillMaxHeight()
                    .pointerInput(totalTimelineMs, zoomLevelPxPerSec) {
                        detectTapGestures { offset ->
                            val clickedSec = offset.x / zoomLevelPxPerSec
                            val newPlayhead = ((clickedSec * 1000L).toLong()).coerceIn(0L, totalTimelineMs)
                            onPlayheadSeek(newPlayhead)
                        }
                    }
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    // Time Ruler
                    TimelineRuler(
                        totalDurationMs = totalTimelineMs,
                        zoomLevelPxPerSec = zoomLevelPxPerSec,
                        height = 28.dp
                    )

                    // Video lanes divider
                    Spacer(Modifier.height(18.dp))
                    videoTracks.forEach { track ->
                        TimelineTrackLane(
                            track = track,
                            zoomLevelPxPerSec = zoomLevelPxPerSec,
                            selectedClipId = selectedClipId,
                            snapToClips = snapToClips,
                            playheadMs = currentPlayheadMs,
                            onSelectClip = onSelectClip,
                            onClipOffsetChanged = onClipOffsetChanged
                        )
                    }

                    // Audio lanes divider
                    Spacer(Modifier.height(18.dp))
                    audioTracks.forEach { track ->
                        TimelineTrackLane(
                            track = track,
                            zoomLevelPxPerSec = zoomLevelPxPerSec,
                            selectedClipId = selectedClipId,
                            snapToClips = snapToClips,
                            playheadMs = currentPlayheadMs,
                            onSelectClip = onSelectClip,
                            onClipOffsetChanged = onClipOffsetChanged
                        )
                    }

                    // Subtitle lanes divider
                    Spacer(Modifier.height(18.dp))
                    subtitleTracks.forEach { track ->
                        TimelineTrackLane(
                            track = track,
                            zoomLevelPxPerSec = zoomLevelPxPerSec,
                            selectedClipId = selectedClipId,
                            snapToClips = snapToClips,
                            playheadMs = currentPlayheadMs,
                            onSelectClip = onSelectClip,
                            onClipOffsetChanged = onClipOffsetChanged
                        )
                    }
                }

                // ==========================================
                // RED CINEMA PLAYHEAD NEEDLE
                // ==========================================
                val playheadX = ((currentPlayheadMs / 1000f) * zoomLevelPxPerSec)
                Box(
                    modifier = Modifier
                        .offset { IntOffset(playheadX.roundToInt(), 0) }
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(CrimsonRed)
                        .pointerInput(totalTimelineMs, zoomLevelPxPerSec) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val deltaMs = ((dragAmount.x / zoomLevelPxPerSec) * 1000f).toLong()
                                onPlayheadSeek((currentPlayheadMs + deltaMs).coerceIn(0L, totalTimelineMs))
                            }
                        }
                ) {
                    // Playhead top needle cap
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .align(Alignment.TopCenter)
                            .offset(x = (-6).dp)
                            .clip(CircleShape)
                            .background(CrimsonRed)
                    )
                }
            }
        }
    }
}

// ==========================================
// TRACK CATEGORY HEADER
// ==========================================
@Composable
private fun TrackCategoryHeader(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color
) {
    Surface(
        color = StudioSurfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier
            .fillMaxWidth()
            .height(18.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(10.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                title,
                color = color,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
        }
    }
}

// ==========================================
// TRACK HEADER VIEW (Controls Column)
// ==========================================
@Composable
private fun TimelineTrackHeader(
    track: TimelineTrack,
    onToggleMute: () -> Unit,
    onToggleLock: () -> Unit
) {
    val trackColor = remember(track.trackType) {
        Color(android.graphics.Color.parseColor(track.trackType.colorHex))
    }

    Surface(
        color = if (track.isMuted) ObsidianCore else StudioSurfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(0.5.dp, if (track.isLocked) NeonGold.copy(alpha = 0.5f) else CharcoalBorder),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (track.isMuted) TextMuted else trackColor)
                )
                Spacer(Modifier.width(6.dp))
                Column {
                    Text(
                        track.name.take(11),
                        color = if (track.isMuted) TextMuted else TextPrimary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        "T${track.trackType.trackIndex}",
                        color = trackColor,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Mute & Lock icon buttons
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        if (track.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Mute",
                        tint = if (track.isMuted) CrimsonRed else TextSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                }

                IconButton(
                    onClick = onToggleLock,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        if (track.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = "Lock",
                        tint = if (track.isLocked) NeonGold else TextSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

// ==========================================
// TRACK LANE (Clips rendering with Drag-and-Drop)
// ==========================================
@Composable
private fun TimelineTrackLane(
    track: TimelineTrack,
    zoomLevelPxPerSec: Float,
    selectedClipId: String?,
    snapToClips: Boolean,
    playheadMs: Long,
    onSelectClip: (String?) -> Unit,
    onClipOffsetChanged: (clipId: String, newOffsetMs: Long, durationMs: Long) -> Unit
) {
    val trackColor = remember(track.trackType) {
        Color(android.graphics.Color.parseColor(track.trackType.colorHex))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(if (track.isMuted) ObsidianCore else ObsidianBlack.copy(alpha = 0.65f))
            .padding(vertical = 2.dp)
    ) {
        // Track divider line
        HorizontalDivider(color = CharcoalBorder.copy(alpha = 0.5f), modifier = Modifier.align(Alignment.BottomCenter))

        // Clips in this lane
        track.clips.forEach { clip ->
            val startX = (clip.startOffsetMs / 1000f) * zoomLevelPxPerSec
            val widthPx = ((clip.durationMs / 1000f) * zoomLevelPxPerSec).coerceAtLeast(36f)
            val isSelected = selectedClipId == clip.clipId

            var dragOffsetX by remember { mutableFloatStateOf(0f) }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        track.isMuted -> trackColor.copy(alpha = 0.25f)
                        isSelected -> trackColor.copy(alpha = 0.95f)
                        else -> trackColor.copy(alpha = 0.72f)
                    }
                ),
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = when {
                        isSelected -> NeonGold
                        track.isLocked -> NeonGold.copy(alpha = 0.5f)
                        else -> trackColor
                    }
                ),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .offset { IntOffset((startX + dragOffsetX).roundToInt(), 3) }
                    .width(widthPx.dp)
                    .height(42.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onSelectClip(clip.clipId) }
                    .then(
                        if (!track.isLocked) {
                            Modifier.pointerInput(clip.clipId, zoomLevelPxPerSec, snapToClips) {
                                detectDragGestures(
                                    onDragEnd = {
                                        val deltaMs = ((dragOffsetX / zoomLevelPxPerSec) * 1000f).toLong()
                                        var newOffset = (clip.startOffsetMs + deltaMs).coerceAtLeast(0L)

                                        // Snapping calculation
                                        if (snapToClips) {
                                            // Snap to playhead
                                            if (kotlin.math.abs(newOffset - playheadMs) < 400L) {
                                                newOffset = playheadMs
                                            }
                                            // Snap to 0
                                            if (newOffset < 400L) {
                                                newOffset = 0L
                                            }
                                        }

                                        onClipOffsetChanged(clip.clipId, newOffset, clip.durationMs)
                                        dragOffsetX = 0f
                                    },
                                    onDragCancel = { dragOffsetX = 0f }
                                ) { change, dragAmount ->
                                    change.consume()
                                    dragOffsetX += dragAmount.x
                                }
                            }
                        } else Modifier
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                clip.title,
                                color = if (track.isMuted) TextMuted else Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (track.isLocked) {
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Default.Lock, contentDescription = null, tint = NeonGold, modifier = Modifier.size(9.dp))
                            }
                        }
                        Text(
                            "${String.format(Locale.US, "%.1f", clip.durationMs / 1000f)}s • ${clip.transition.displayName}",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// TIMELINE RULER
// ==========================================
@Composable
private fun TimelineRuler(
    totalDurationMs: Long,
    zoomLevelPxPerSec: Float,
    height: androidx.compose.ui.unit.Dp
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .background(StudioSurfaceVariant)
    ) {
        val totalSeconds = (totalDurationMs / 1000).toInt() + 1
        for (sec in 0..totalSeconds) {
            val x = sec * zoomLevelPxPerSec
            val isMajorTick = sec % 5 == 0

            drawLine(
                color = if (isMajorTick) Color(0xFFFFD700) else Color(0xFF64748B),
                start = Offset(x, if (isMajorTick) 4f else size.height - 10f),
                end = Offset(x, size.height),
                strokeWidth = if (isMajorTick) 2f else 1f
            )
        }
    }
}

// ==========================================
// SELECTED CLIP INSPECTOR PANEL
// ==========================================
@Composable
private fun SelectedClipInspector(
    clip: EditorTimelineClip,
    onClose: () -> Unit,
    onDelete: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onTransitionChange: (CinematicTransition) -> Unit,
    onOpenTransitionLibrary: () -> Unit,
    onColorGradeChange: (ColorGradingPreset) -> Unit,
    onOpenColorGradingSheet: () -> Unit,
    onDurationChange: (Long) -> Unit
) {
    Surface(
        color = ObsidianBlack,
        border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(clip.title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(
                        "${clip.trackType.title} • In: ${clip.startOffsetMs / 1000f}s • Dur: ${clip.durationMs / 1000f}s",
                        color = TextSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onDelete, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CrimsonRed)
                    }
                    IconButton(onClick = onClose, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = CharcoalBorder)
            Spacer(Modifier.height(6.dp))

            // Duration and Transitions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Duration presets
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Duration:", color = TextSecondary, fontSize = 10.sp)
                    Spacer(Modifier.width(4.dp))
                    listOf(2000L to "2s", 3500L to "3.5s", 5000L to "5s", 8000L to "8s").forEach { (ms, lbl) ->
                        FilterChip(
                            selected = clip.durationMs == ms,
                            onClick = { onDurationChange(ms) },
                            label = { Text(lbl, fontSize = 9.sp) },
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                    }
                }

                // Open Custom Cinematic Transitions Library
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onOpenTransitionLibrary() }
                        .testTag("timeline_open_transitions_library_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesomeMotion,
                            contentDescription = "Open Transitions Library",
                            tint = CyberCyan,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            "Transition: ${clip.transition.displayName}",
                            color = CyberCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // Cinematic Color Grading LUT Studio launcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Color Grading LUT:", color = TextSecondary, fontSize = 10.sp)
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onOpenColorGradingSheet() }
                        .testTag("timeline_open_color_grading_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ColorLens,
                            contentDescription = "Open Color Grading LUT Studio",
                            tint = NeonGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            clip.colorGradingPreset.title,
                            color = NeonGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// ADD CLIP MODAL DIALOG
// ==========================================
@Composable
private fun AddClipModalDialog(
    onDismiss: () -> Unit,
    onAddClip: (EditorTrackType, String, Long, String) -> Unit
) {
    var selectedTrack by remember { mutableStateOf(EditorTrackType.MAIN_VIDEO) }
    var title by remember { mutableStateOf("Cinematic Scene Cut") }
    var durationSec by remember { mutableFloatStateOf(4f) }
    var subtitleText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Clip to Timeline", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Track Lane:", color = TextSecondary, fontSize = 11.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(EditorTrackType.entries) { track ->
                        FilterChip(
                            selected = selectedTrack == track,
                            onClick = { selectedTrack = track },
                            label = { Text("T${track.trackIndex} ${track.title.take(10)}", fontSize = 9.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Clip Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Duration: ${durationSec.toInt()}s", color = TextSecondary, fontSize = 11.sp)
                Slider(
                    value = durationSec,
                    onValueChange = { durationSec = it },
                    valueRange = 1f..30f,
                    steps = 28
                )

                if (selectedTrack == EditorTrackType.CHARACTER_DIALOGUE || selectedTrack == EditorTrackType.SUBTITLE) {
                    OutlinedTextField(
                        value = subtitleText,
                        onValueChange = { subtitleText = it },
                        label = { Text("Dialogue / Subtitle Text") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAddClip(selectedTrack, title, (durationSec * 1000).toLong(), subtitleText) },
                colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = Color.Black)
            ) {
                Text("Add Clip", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
        containerColor = ObsidianBlack,
        shape = RoundedCornerShape(12.dp)
    )
}

private fun formatTimecode(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val frames = ((ms % 1000) / (1000 / 24)).toInt() // 24 fps
    return String.format(Locale.US, "%02d:%02d:%02d", minutes, seconds, frames)
}
