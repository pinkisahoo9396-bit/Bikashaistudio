package com.example.ui.screens

import java.util.Locale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.auth.findActivity
import com.example.data.models.*
import com.example.editor.ActiveTransitionWindow
import com.example.editor.CinematicLutLibrary
import com.example.editor.CinematicTransitionLibrary
import com.example.editor.KineMasterExportPresetCatalog
import com.example.editor.TimelineTransitionJunction
import com.example.editor.TransitionEasing
import com.example.editor.TransitionPlaybackCalculator
import com.example.ui.CinemaStudioViewModel
import com.example.ui.components.CinematicColorGradingSheet
import com.example.ui.components.CinematicTransitionLibrarySheet
import com.example.ui.components.CinematicTransitionPreviewCanvas
import com.example.ui.components.ColorGradingTabContent
import com.example.ui.components.KineMasterExportPresetsSheet
import com.example.ui.components.LutPreviewFrameCanvas
import com.example.ui.components.TransitionMiniGlyphCanvas
import com.example.ui.components.filterPaletteForClip
import com.example.ui.theme.*
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdyaProStudioScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clips by viewModel.timelineClips.collectAsStateWithLifecycle()
    val canUndoTimeline by viewModel.canUndoTimeline.collectAsStateWithLifecycle()
    val canRedoTimeline by viewModel.canRedoTimeline.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val playheadMs by viewModel.playheadMs.collectAsStateWithLifecycle()
    val aspectRatio by viewModel.aspectRatio.collectAsStateWithLifecycle()
    val selectedClipId by viewModel.selectedClipId.collectAsStateWithLifecycle()
    val sensorData by viewModel.sensorData.collectAsStateWithLifecycle()
    val exportPresetsUiState by viewModel.exportPresetsUiState.collectAsStateWithLifecycle()
    val activeExportPreset by viewModel.activeExportPreset.collectAsStateWithLifecycle()
    val isSavingExportPreset by viewModel.isSavingExportPreset.collectAsStateWithLifecycle()
    val exportPresetStatusMessage by viewModel.exportPresetStatusMessage.collectAsStateWithLifecycle()
    val exportPresetErrorMessage by viewModel.exportPresetErrorMessage.collectAsStateWithLifecycle()
    val authStatusMessage by viewModel.googleSignInStatusMessage.collectAsStateWithLifecycle()
    val authErrorMessage by viewModel.googleSignInError.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()

    val effectiveExportPreset = activeExportPreset ?: KineMasterExportPresetCatalog.defaultFallbackPreset

    var showAddLayerDialog by remember { mutableStateOf(false) }
    var showExportPresetsPanel by remember { mutableStateOf(false) }
    var showInspectorSheet by remember { mutableStateOf(false) }
    var activeInspectorTab by remember { mutableStateOf("Color Grading") } // Trim, Transitions, Color Grading, Chroma, Speed, Audio
    var activeTransitionJunctionClipId by remember { mutableStateOf<String?>(null) }
    var colorGradingSheetClipId by remember { mutableStateOf<String?>(null) }
    var isComparingRawLut by remember { mutableStateOf(false) }

    val videoJunctions = remember(clips) {
        TransitionPlaybackCalculator.buildVideoJunctions(clips)
    }
    val activeTransitionWindow = remember(clips, playheadMs) {
        TransitionPlaybackCalculator.resolveActiveTransition(clips, playheadMs)
    }
    val activePlayheadVideoClip = remember(clips, playheadMs) {
        clips.firstOrNull {
            it.trackType == TrackType.VIDEO &&
                playheadMs >= it.startMs &&
                playheadMs < (it.startMs + it.durationMs)
        }
    }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "Gallery Media"
            viewModel.addClip(TrackType.VIDEO, "Imported: $name")
            Toast.makeText(context, "Media imported to timeline!", Toast.LENGTH_SHORT).show()
        } else {
            viewModel.addClip(TrackType.VIDEO, "New 4K Cinematic Scene")
        }
    }

    val selectedClip = clips.find { it.id == selectedClipId }
    val openTransitionsForSelectedOrFirst: () -> Unit = {
        val targetJunction = videoJunctions.firstOrNull { it.outgoingClip.id == selectedClipId }
            ?: videoJunctions.firstOrNull()
        val fallbackClipId = selectedClip?.takeIf { it.trackType == TrackType.VIDEO }?.id
            ?: clips.firstOrNull { it.trackType == TrackType.VIDEO }?.id
        activeTransitionJunctionClipId = targetJunction?.outgoingClip?.id ?: fallbackClipId
    }
    val openColorGradingForSelectedOrFirst: () -> Unit = {
        val targetClipId = selectedClip?.takeIf { it.trackType == TrackType.VIDEO }?.id
            ?: activePlayheadVideoClip?.id
            ?: clips.firstOrNull { it.trackType == TrackType.VIDEO }?.id
        if (targetClipId != null) {
            viewModel.selectClip(targetClipId)
            activeInspectorTab = "Color Grading"
            showInspectorSheet = true
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
    ) {
        val isExpanded = maxWidth >= 600.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Toolbar: Adya Pro Editor
            AdyaProTopBar(
                aspectRatio = aspectRatio,
                onAspectRatioChange = { viewModel.setAspectRatio(it) },
                onAutoAiEdit = { viewModel.runAdyaAutoFullMovieEdit() },
                onCommandCenterClick = { viewModel.navigateTo(com.example.ui.AppScreen.COMMAND_CENTER) },
                onExportClick = { showExportPresetsPanel = true },
                onSnapshotClick = {
                    val msg = "Frame capture requires Export Studio — no fake image was saved to Gallery."
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            )

            // One Click Mayaavi All-Rounder Auto AI Edit Banner
            AdyaMayaaviAutoEditBanner(
                onClick = { viewModel.runAdyaAutoFullMovieEdit() }
            )

            // Supreme 9-Track Timeline & Active Export Preset Quick Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = ObsidianBlack,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { viewModel.navigateTo(com.example.ui.AppScreen.TIMELINE_EDITOR) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.ViewTimeline, contentDescription = null, tint = NeonGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text(
                                    "9-TRACK TIMELINE",
                                    color = TextPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "Color • Subtitles • Multi-Track",
                                    color = TextSecondary,
                                    fontSize = 8.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = NeonGold, modifier = Modifier.size(16.dp))
                    }
                }

                // Active Export Preset Quick-Launch Pill
                Surface(
                    color = ObsidianBlack,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1.15f)
                        .clickable { showExportPresetsPanel = true }
                        .testTag("open_export_presets_panel_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.HighQuality, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = effectiveExportPreset.name,
                                    color = TextPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${effectiveExportPreset.resolution} • ${effectiveExportPreset.frameRate}fps • ${effectiveExportPreset.aspectRatio}",
                                    color = CyberCyan,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            color = CyberCyan.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.km_export_presets_bar_change),
                                color = CyberCyan,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            if (isExpanded) {
                // Landscape / Tablet 3-Column Layout
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AdyaLeftActionStrip(
                        canUndo = canUndoTimeline,
                        canRedo = canRedoTimeline,
                        onUndo = {
                            val msg = if (viewModel.undoTimelineEdit()) "Undid last timeline edit" else "Nothing to undo"
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        },
                        onRedo = {
                            val msg = if (viewModel.redoTimelineEdit()) "Redid timeline edit" else "Nothing to redo"
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        },
                        onTransitions = openTransitionsForSelectedOrFirst,
                        onColorGrading = {
                            val targetId = selectedClip?.takeIf { it.trackType == TrackType.VIDEO }?.id
                                ?: activePlayheadVideoClip?.id
                                ?: clips.firstOrNull { it.trackType == TrackType.VIDEO }?.id
                            if (targetId != null) {
                                viewModel.selectClip(targetId)
                                activeInspectorTab = "Color Grading"
                                colorGradingSheetClipId = targetId
                            }
                        },
                        onCapture = {
                            val msg = "Frame capture requires Export Studio — no fake image was saved to Gallery."
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        },
                        onProjectSettings = { showExportPresetsPanel = true }
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        VideoPreviewMonitor(
                            aspectRatio = aspectRatio,
                            isPlaying = isPlaying,
                            playheadMs = playheadMs,
                            totalMs = viewModel.getMaxDuration(),
                            selectedClip = activePlayheadVideoClip ?: selectedClip,
                            activeTransition = activeTransitionWindow,
                            sensorData = sensorData,
                            isComparingRawLut = isComparingRawLut,
                            onToggleCompareRaw = { isComparingRawLut = !isComparingRawLut },
                            onTogglePlay = { viewModel.togglePlayPause() },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        AdyaFuturisticControlWheel(
                            isPlaying = isPlaying,
                            onPlayPause = { viewModel.togglePlayPause() },
                            onMediaClick = {
                                mediaPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                            },
                            onLayerClick = { showAddLayerDialog = true },
                            onAudioClick = { viewModel.addClip(TrackType.AUDIO, "Epic Orchestral BGM") },
                            onVoiceClick = { viewModel.addClip(TrackType.VOICE, "Bikash Voice Clone Dialogue") }
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    ClipInspectorPanel(
                        selectedClip = selectedClip,
                        activeTab = activeInspectorTab,
                        isComparingRawLut = isComparingRawLut,
                        onToggleCompareRaw = { isComparingRawLut = !isComparingRawLut },
                        onTabSelect = { activeInspectorTab = it },
                        onSplit = { viewModel.splitSelectedClip() },
                        onDelete = { viewModel.deleteSelectedClip() },
                        onUpdateColorGrade = { clipId, lutId, intensity, contrast, saturation, warmth ->
                            viewModel.updateKineMasterClipColorGrade(
                                clipId = clipId,
                                lutId = lutId,
                                intensity = intensity,
                                contrastDelta = contrast,
                                saturationDelta = saturation,
                                warmthDelta = warmth
                            )
                        },
                        onApplyColorGradeAllVideo = { lutId, intensity, contrast, saturation, warmth ->
                            viewModel.applyKineMasterColorGradeToAllVideo(
                                lutId = lutId,
                                intensity = intensity,
                                contrastDelta = contrast,
                                saturationDelta = saturation,
                                warmthDelta = warmth
                            )
                            val lut = CinematicLutLibrary.byIdOrFilterName(lutId)
                            Toast.makeText(context, "Applied ${lut.name} LUT to all video tracks", Toast.LENGTH_SHORT).show()
                        },
                        onResetColorGrade = { clipId ->
                            viewModel.resetKineMasterClipColorGrade(clipId)
                            Toast.makeText(context, "Color grade reset to Rec.709 Raw", Toast.LENGTH_SHORT).show()
                        },
                        onOpenFullLutStudio = { clipId ->
                            colorGradingSheetClipId = clipId
                        },
                        onChromaToggle = { viewModel.toggleSelectedChromaKey() },
                        onVolumeChange = { viewModel.updateSelectedVolume(it) },
                        onSpeedChange = { viewModel.updateSelectedSpeed(it) },
                        onOpenTransitionsLibrary = { clipId ->
                            activeTransitionJunctionClipId = clipId
                        },
                        onQuickSelectTransition = { clipId, presetId ->
                            val preset = CinematicTransitionLibrary.byId(presetId)
                            viewModel.updateKineMasterClipTransition(
                                clipId = clipId,
                                transitionId = preset.id,
                                durationMs = preset.defaultDurationMs,
                                easing = preset.defaultEasing
                            )
                        },
                        modifier = Modifier
                            .width(220.dp)
                            .fillMaxHeight()
                    )
                }
            } else {
                // Mobile Portrait Layout - Perfectly balanced and never cramped!
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Generous Video Preview Monitor
                    VideoPreviewMonitor(
                        aspectRatio = aspectRatio,
                        isPlaying = isPlaying,
                        playheadMs = playheadMs,
                        totalMs = viewModel.getMaxDuration(),
                        selectedClip = activePlayheadVideoClip ?: selectedClip,
                        activeTransition = activeTransitionWindow,
                        sensorData = sensorData,
                        isComparingRawLut = isComparingRawLut,
                        onToggleCompareRaw = { isComparingRawLut = !isComparingRawLut },
                        onTogglePlay = { viewModel.togglePlayPause() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Mid Control Strip: Left Tools + Center Adya Futuristic Wheel + Right Clip Tools
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(StudioSurface, RoundedCornerShape(12.dp))
                            .border(1.dp, StudioCardBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Quick Undo/Redo/Snapshot
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                IconButton(
                                    onClick = {
                                        val msg = if (viewModel.undoTimelineEdit()) "Undid last timeline edit" else "Nothing to undo"
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    },
                                    enabled = canUndoTimeline,
                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("undo_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", tint = if (canUndoTimeline) TextPrimary else TextSecondary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        val msg = if (viewModel.redoTimelineEdit()) "Redid timeline edit" else "Nothing to redo"
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    },
                                    enabled = canRedoTimeline,
                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("redo_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo", tint = if (canRedoTimeline) TextPrimary else TextSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(
                                onClick = {
                                    val msg = "Frame capture requires Export Studio — no fake image was saved to Gallery."
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("capture_button")
                            ) {
                                Icon(Icons.Default.CropFree, contentDescription = "Capture Frame", tint = CinemaGold, modifier = Modifier.size(18.dp))
                            }
                        }

                        // The Iconic Adya Futuristic Control Wheel
                        AdyaFuturisticControlWheel(
                            isPlaying = isPlaying,
                            onPlayPause = { viewModel.togglePlayPause() },
                            onMediaClick = {
                                mediaPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                            },
                            onLayerClick = { showAddLayerDialog = true },
                            onAudioClick = { viewModel.addClip(TrackType.AUDIO, "Epic Orchestral BGM") },
                            onVoiceClick = { viewModel.addClip(TrackType.VOICE, "Bikash Voice Clone Dialogue") }
                        )

                        // Quick Clip Tools (Split, Transitions, Chroma, Filter)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                IconButton(
                                    onClick = {
                                        viewModel.splitSelectedClip()
                                        Toast.makeText(context, "Clip Split at Playhead", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("split_clip_button")
                                ) {
                                    Icon(Icons.Default.ContentCut, contentDescription = "Split", tint = CinemaGold, modifier = Modifier.size(18.dp))
                                }

                                IconButton(
                                    onClick = openTransitionsForSelectedOrFirst,
                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("open_transitions_library_button")
                                ) {
                                    Icon(
                                        Icons.Default.AutoAwesomeMotion,
                                        contentDescription = stringResource(R.string.transitions_library_title),
                                        tint = KineOrange,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                IconButton(
                                    onClick = {
                                        activeInspectorTab = "Chroma"
                                        showInspectorSheet = true
                                    },
                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("chroma_switch")
                                ) {
                                    Icon(Icons.Default.FilterVintage, contentDescription = "Chroma Key", tint = NeonEmerald, modifier = Modifier.size(18.dp))
                                }

                                IconButton(
                                    onClick = openColorGradingForSelectedOrFirst,
                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("open_color_grading_tab_button")
                                ) {
                                    Icon(
                                        Icons.Default.ColorLens,
                                        contentDescription = stringResource(R.string.color_grading_tab_title),
                                        tint = CyberCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Multi-Track Timeline with interactive Transition Seam Junctions
            MultiTrackTimeline(
                clips = clips,
                videoJunctions = videoJunctions,
                playheadMs = playheadMs,
                totalDurationMs = viewModel.getMaxDuration(),
                selectedClipId = selectedClipId,
                onClipSelect = {
                    viewModel.selectClip(it)
                    showInspectorSheet = true
                },
                onTransitionJunctionClick = { junction ->
                    viewModel.seekTo(junction.seamMs)
                    activeTransitionJunctionClipId = junction.outgoingClip.id
                },
                onSeek = { viewModel.seekTo(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(178.dp)
                    .background(StudioSurface)
            )
        }
    }

    if (showAddLayerDialog) {
        AddLayerModal(
            onDismiss = { showAddLayerDialog = false },
            onSelectLayer = { type, title ->
                viewModel.addClip(type, title)
                showAddLayerDialog = false
            }
        )
    }

    if (showExportPresetsPanel) {
        KineMasterExportPresetsSheet(
            uiState = exportPresetsUiState,
            activePreset = activeExportPreset,
            timelineDurationMs = viewModel.getMaxDuration(),
            isSignedIn = currentUser != null,
            isSaving = isSavingExportPreset,
            statusMessage = exportPresetStatusMessage ?: authStatusMessage,
            errorMessage = exportPresetErrorMessage ?: authErrorMessage,
            onDismiss = { showExportPresetsPanel = false },
            onLoadPreset = { preset ->
                viewModel.applyExportPreset(preset)
                viewModel.setAspectRatio(KineMasterExportPresetCatalog.toEditorAspectRatioMode(preset.aspectRatio))
                Toast.makeText(
                    context,
                    "Loaded preset: ${preset.name} (${preset.formattedSpecSummary()})",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onSavePreset = { preset, onSaved ->
                viewModel.saveExportPreset(preset, onSaved)
            },
            onSetDefaultPreset = { presetId ->
                viewModel.setDefaultExportPreset(presetId)
            },
            onDeletePreset = { presetId ->
                viewModel.deleteExportPreset(presetId)
            },
            onSeedStarterPresets = {
                viewModel.seedStarterExportPresets()
            },
            onGoogleSignIn = {
                context.findActivity()?.let { activity ->
                    viewModel.signInWithGoogle(activity)
                }
            },
            onDismissFeedback = {
                viewModel.clearExportPresetFeedback()
                viewModel.clearGoogleAuthFeedback()
            },
            onStartRender = { preset ->
                viewModel.applyExportPreset(preset)
                viewModel.setAspectRatio(KineMasterExportPresetCatalog.toEditorAspectRatioMode(preset.aspectRatio))
                showExportPresetsPanel = false
                viewModel.startVideoExport(preset.toRenderExportOptions())
                viewModel.startAiCinemaGeneration(
                    "Master ${preset.name} (${preset.width}x${preset.height} @ ${preset.frameRate}FPS • ${preset.codec})",
                    5
                )
                Toast.makeText(
                    context,
                    "Rendering started: ${preset.name}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    // Bottom Sheet for Inspector on Mobile
    if (showInspectorSheet && selectedClip != null) {
        ModalBottomSheet(
            onDismissRequest = { showInspectorSheet = false },
            containerColor = StudioSurface,
            scrimColor = Color.Black.copy(alpha = 0.6f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                ClipInspectorPanel(
                    selectedClip = selectedClip,
                    activeTab = activeInspectorTab,
                    isComparingRawLut = isComparingRawLut,
                    onToggleCompareRaw = { isComparingRawLut = !isComparingRawLut },
                    onTabSelect = { activeInspectorTab = it },
                    onSplit = {
                        viewModel.splitSelectedClip()
                        Toast.makeText(context, "Clip Split at Playhead", Toast.LENGTH_SHORT).show()
                    },
                    onDelete = {
                        viewModel.deleteSelectedClip()
                        showInspectorSheet = false
                    },
                    onUpdateColorGrade = { clipId, lutId, intensity, contrast, saturation, warmth ->
                        viewModel.updateKineMasterClipColorGrade(
                            clipId = clipId,
                            lutId = lutId,
                            intensity = intensity,
                            contrastDelta = contrast,
                            saturationDelta = saturation,
                            warmthDelta = warmth
                        )
                    },
                    onApplyColorGradeAllVideo = { lutId, intensity, contrast, saturation, warmth ->
                        viewModel.applyKineMasterColorGradeToAllVideo(
                            lutId = lutId,
                            intensity = intensity,
                            contrastDelta = contrast,
                            saturationDelta = saturation,
                            warmthDelta = warmth
                        )
                        val lut = CinematicLutLibrary.byIdOrFilterName(lutId)
                        Toast.makeText(context, "Applied ${lut.name} LUT to all video tracks", Toast.LENGTH_SHORT).show()
                    },
                    onResetColorGrade = { clipId ->
                        viewModel.resetKineMasterClipColorGrade(clipId)
                        Toast.makeText(context, "Color grade reset to Rec.709 Raw", Toast.LENGTH_SHORT).show()
                    },
                    onOpenFullLutStudio = { clipId ->
                        showInspectorSheet = false
                        colorGradingSheetClipId = clipId
                    },
                    onChromaToggle = { viewModel.toggleSelectedChromaKey() },
                    onVolumeChange = { viewModel.updateSelectedVolume(it) },
                    onSpeedChange = { viewModel.updateSelectedSpeed(it) },
                    onOpenTransitionsLibrary = { clipId ->
                        showInspectorSheet = false
                        activeTransitionJunctionClipId = clipId
                    },
                    onQuickSelectTransition = { clipId, presetId ->
                        val preset = CinematicTransitionLibrary.byId(presetId)
                        viewModel.updateKineMasterClipTransition(
                            clipId = clipId,
                            transitionId = preset.id,
                            durationMs = preset.defaultDurationMs,
                            easing = preset.defaultEasing
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Full-Width Cinematic Color Grading LUT Studio Sheet
    val gradingTargetId = colorGradingSheetClipId
    if (gradingTargetId != null) {
        val gradingClip = clips.firstOrNull { it.id == gradingTargetId }
        if (gradingClip != null) {
            CinematicColorGradingSheet(
                clipTitle = gradingClip.title,
                initialLutIdOrFilter = gradingClip.lutId.ifBlank { gradingClip.filterName },
                initialIntensity = gradingClip.lutIntensity,
                initialContrast = gradingClip.colorContrast,
                initialSaturation = gradingClip.colorSaturation,
                initialWarmth = gradingClip.colorWarmth,
                showApplyToAllVideo = clips.count { it.trackType == TrackType.VIDEO } > 1,
                onDismiss = { colorGradingSheetClipId = null },
                onApplyToClip = { lut, intensity, contrast, saturation, warmth ->
                    viewModel.updateKineMasterClipColorGrade(
                        clipId = gradingClip.id,
                        lutId = lut.id,
                        intensity = intensity,
                        contrastDelta = contrast,
                        saturationDelta = saturation,
                        warmthDelta = warmth
                    )
                    Toast.makeText(
                        context,
                        "Applied ${lut.name} (${(intensity * 100).toInt()}%)",
                        Toast.LENGTH_SHORT
                    ).show()
                    colorGradingSheetClipId = null
                },
                onApplyToAllVideo = { lut, intensity, contrast, saturation, warmth ->
                    viewModel.applyKineMasterColorGradeToAllVideo(
                        lutId = lut.id,
                        intensity = intensity,
                        contrastDelta = contrast,
                        saturationDelta = saturation,
                        warmthDelta = warmth
                    )
                    Toast.makeText(
                        context,
                        "Applied ${lut.name} LUT to all video tracks",
                        Toast.LENGTH_SHORT
                    ).show()
                    colorGradingSheetClipId = null
                }
            )
        }
    }

    // Custom Cinematic Transitions Library Bottom Sheet
    val junctionClipId = activeTransitionJunctionClipId
    if (junctionClipId != null) {
        val activeJunction = videoJunctions.firstOrNull { it.outgoingClip.id == junctionClipId }
        val outgoingClip = activeJunction?.outgoingClip ?: clips.firstOrNull { it.id == junctionClipId }
        if (outgoingClip != null) {
            val incomingClip = activeJunction?.incomingClip
            CinematicTransitionLibrarySheet(
                outgoingClipTitle = outgoingClip.title,
                incomingClipTitle = incomingClip?.title ?: "Next Scene / End Fade",
                outgoingFilterName = outgoingClip.filterName,
                incomingFilterName = incomingClip?.filterName,
                initialTransitionId = outgoingClip.transitionOutId,
                initialDurationMs = outgoingClip.transitionOutDurationMs,
                initialEasing = TransitionEasing.fromNameOrDefault(outgoingClip.transitionOutEasing),
                showApplyToAllAction = videoJunctions.size > 1,
                onDismiss = { activeTransitionJunctionClipId = null },
                onApplyTransition = { transitionId, durationMs, easing ->
                    viewModel.updateKineMasterClipTransition(
                        clipId = outgoingClip.id,
                        transitionId = transitionId,
                        durationMs = durationMs,
                        easing = easing
                    )
                    val preset = CinematicTransitionLibrary.byId(transitionId)
                    Toast.makeText(
                        context,
                        "Applied ${preset.name} (${String.format(Locale.US, "%.1fs", durationMs / 1000f)})",
                        Toast.LENGTH_SHORT
                    ).show()
                    activeTransitionJunctionClipId = null
                },
                onApplyToAllClips = { transitionId, durationMs, easing ->
                    viewModel.applyKineMasterTransitionToAll(
                        transitionId = transitionId,
                        durationMs = durationMs,
                        easing = easing
                    )
                    val preset = CinematicTransitionLibrary.byId(transitionId)
                    Toast.makeText(
                        context,
                        "Applied ${preset.name} to all clip junctions",
                        Toast.LENGTH_SHORT
                    ).show()
                    activeTransitionJunctionClipId = null
                }
            )
        }
    }
}

@Composable
private fun AdyaMayaaviAutoEditBanner(
    onClick: () -> Unit
) {
    Surface(
        color = StudioSurfaceVariant,
        shape = RoundedCornerShape(8.dp),
        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
            brush = Brush.horizontalGradient(listOf(CinemaGold, KineRed, CyberCyan))
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .clickable { onClick() }
            .testTag("one_click_auto_ai_edit_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = "ONE CLICK: ADYA FULL MOVIE AUTO AI EDIT",
                        color = TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "मायावी ऑलराउंडर • Direct Sensor Motion • Auto Cut, Beat Sync & 4K HDR",
                        color = CinemaGold,
                        fontSize = 8.sp
                    )
                }
            }
            Surface(
                color = KineRed,
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    text = "AUTO EDIT",
                    color = Color.White,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun AdyaProTopBar(
    aspectRatio: AspectRatioMode,
    onAspectRatioChange: (AspectRatioMode) -> Unit,
    onAutoAiEdit: () -> Unit,
    onCommandCenterClick: () -> Unit,
    onExportClick: () -> Unit,
    onSnapshotClick: () -> Unit
) {
    var showRatioMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(StudioSurface)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.MovieFilter,
                contentDescription = "Logo",
                tint = KineOrange,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = "ADYA PRO EDITOR",
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Advanced Intelligent Futuristic AI Video Editor",
                    color = CinemaGold,
                    fontSize = 8.sp
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            // Command Center dashboard shortcut
            IconButton(
                onClick = onCommandCenterClick,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("command_center_shortcut_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Dashboard,
                    contentDescription = "Command Center",
                    tint = CyberCyan,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            // One-Click Auto AI Edit action button
            Button(
                onClick = onAutoAiEdit,
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.height(30.dp).testTag("one_click_auto_ai_edit_button")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Auto AI", fontSize = 10.sp, fontWeight = FontWeight.Black, color = StudioBackground)
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Aspect ratio button
            Box {
                OutlinedButton(
                    onClick = { showRatioMenu = true },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(brush = Brush.horizontalGradient(listOf(KineOrange, CinemaGold))),
                    modifier = Modifier.height(30.dp).testTag("aspect_ratio_button")
                ) {
                    Icon(Icons.Default.AspectRatio, contentDescription = null, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(aspectRatio.label, fontSize = 9.sp)
                }

                DropdownMenu(
                    expanded = showRatioMenu,
                    onDismissRequest = { showRatioMenu = false }
                ) {
                    AspectRatioMode.values().forEach { mode ->
                        DropdownMenuItem(
                            text = { Text(mode.label) },
                            onClick = {
                                onAspectRatioChange(mode)
                                showRatioMenu = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            IconButton(onClick = onSnapshotClick, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
                Icon(Icons.Default.CameraAlt, contentDescription = "Capture Snapshot", tint = TextSecondary, modifier = Modifier.size(16.dp))
            }

            Spacer(modifier = Modifier.width(4.dp))

            Button(
                onClick = onExportClick,
                colors = ButtonDefaults.buttonColors(containerColor = KineRed),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.height(30.dp).testTag("export_button")
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(12.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Export", fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AdyaLeftActionStrip(
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onTransitions: () -> Unit,
    onColorGrading: () -> Unit,
    onCapture: () -> Unit,
    onProjectSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .background(StudioSurface, RoundedCornerShape(12.dp))
            .border(1.dp, StudioCardBorder, RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(
            onClick = onUndo,
            enabled = canUndo,
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("undo_button")
        ) {
            Icon(
                Icons.AutoMirrored.Filled.Undo,
                contentDescription = "Undo",
                tint = if (canUndo) TextPrimary else TextSecondary.copy(alpha = 0.45f),
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(
            onClick = onRedo,
            enabled = canRedo,
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("redo_button")
        ) {
            Icon(
                Icons.AutoMirrored.Filled.Redo,
                contentDescription = "Redo",
                tint = if (canRedo) TextPrimary else TextSecondary.copy(alpha = 0.45f),
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(onClick = onTransitions, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("open_transitions_library_button")) {
            Icon(
                Icons.Default.AutoAwesomeMotion,
                contentDescription = stringResource(R.string.transitions_library_title),
                tint = KineOrange,
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(onClick = onColorGrading, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("open_color_grading_tab_button")) {
            Icon(
                Icons.Default.ColorLens,
                contentDescription = stringResource(R.string.color_grading_tab_title),
                tint = CyberCyan,
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(onClick = onCapture, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("capture_button")) {
            Icon(Icons.Default.CropFree, contentDescription = "Capture Frame", tint = CinemaGold, modifier = Modifier.size(20.dp))
        }
        IconButton(onClick = onProjectSettings, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("settings_button")) {
            Icon(Icons.Default.Settings, contentDescription = "Settings", tint = TextSecondary, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun VideoPreviewMonitor(
    aspectRatio: AspectRatioMode,
    isPlaying: Boolean,
    playheadMs: Long,
    totalMs: Long,
    selectedClip: TimelineClip?,
    activeTransition: ActiveTransitionWindow?,
    sensorData: SensorMotionData,
    isComparingRawLut: Boolean,
    onToggleCompareRaw: () -> Unit,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedTilt by animateFloatAsState(targetValue = sensorData.pitch, label = "tilt")
    val activeLut = remember(selectedClip?.lutId, selectedClip?.filterName) {
        CinematicLutLibrary.byIdOrFilterName(selectedClip?.lutId?.ifBlank { selectedClip.filterName })
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black)
            .border(
                width = if (activeTransition != null) 1.5.dp else 1.dp,
                color = when {
                    activeTransition != null -> Color(activeTransition.preset.accentColorHex)
                    isPlaying -> KineRed
                    else -> StudioCardBorder
                },
                shape = RoundedCornerShape(10.dp)
            )
            .pointerInput(Unit) {
                detectTapGestures { onTogglePlay() }
            },
        contentAlignment = Alignment.Center
    ) {
        if (activeTransition != null) {
            CinematicTransitionPreviewCanvas(
                style = activeTransition.preset.style,
                progress = activeTransition.easedProgress,
                outgoingColors = filterPaletteForClip(
                    activeTransition.outgoingClip.lutId.ifBlank { activeTransition.outgoingClip.filterName },
                    0
                ),
                incomingColors = filterPaletteForClip(
                    activeTransition.incomingClip.lutId.ifBlank { activeTransition.incomingClip.filterName },
                    1
                ),
                sensorTilt = animatedTilt,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("monitor_active_transition_canvas")
            )
        } else {
            LutPreviewFrameCanvas(
                lut = activeLut,
                intensity = selectedClip?.lutIntensity ?: 1.0f,
                contrastDelta = selectedClip?.colorContrast ?: 0f,
                saturationDelta = selectedClip?.colorSaturation ?: 0f,
                warmthDelta = selectedClip?.colorWarmth ?: 0f,
                sensorTilt = animatedTilt,
                playheadPhase = (playheadMs % 1000L) / 1000f,
                showRawOnly = isComparingRawLut,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("monitor_lut_graded_canvas")
            )
        }

        // Top-Left Active LUT HUD Pill (Tap to toggle Raw/Graded A/B Compare)
        if (activeTransition == null) {
            val lutAccent = Color(activeLut.accentHex)
            Surface(
                color = Color.Black.copy(alpha = 0.76f),
                shape = RoundedCornerShape(5.dp),
                border = BorderStroke(
                    width = 0.8.dp,
                    color = if (isComparingRawLut) TextSecondary else lutAccent.copy(alpha = 0.75f)
                ),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clickable { onToggleCompareRaw() }
                    .testTag("monitor_lut_hud_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ColorLens,
                        contentDescription = null,
                        tint = if (isComparingRawLut) TextSecondary else lutAccent,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = if (isComparingRawLut) {
                            "RAW COMPARE (TAP FOR LUT)"
                        } else {
                            "LUT: ${activeLut.shortCode} • ${((selectedClip?.lutIntensity ?: 1f) * 100).toInt()}%"
                        },
                        color = if (isComparingRawLut) TextSecondary else lutAccent,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(8.dp)
        ) {
            if (activeTransition != null) {
                Surface(
                    color = Color.Black.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, Color(activeTransition.preset.accentColorHex)),
                    modifier = Modifier.testTag("monitor_transition_hud_badge")
                ) {
                    Text(
                        text = "${activeTransition.preset.name.uppercase()} • ${(activeTransition.rawProgress * 100).toInt()}%",
                        color = Color(activeTransition.preset.accentColorHex),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${activeTransition.outgoingClip.title.take(18)} → ${activeTransition.incomingClip.title.take(18)}",
                    color = TextPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Text(
                    text = selectedClip?.title ?: "Master Cinema Sequence",
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                if (selectedClip != null && selectedClip.trackType == TrackType.VIDEO) {
                    val outPreset = CinematicTransitionLibrary.byId(selectedClip.transitionOutId)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Out Transition: ${outPreset.name} (${String.format(Locale.US, "%.1fs", selectedClip.transitionOutDurationMs / 1000f)})",
                        color = CyberCyan,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            if (selectedClip?.isChromaKeyEnabled == true) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Chroma Key Green Screen Active (AI Alpha)",
                    color = NeonEmerald,
                    fontSize = 10.sp
                )
            }
            if (selectedClip?.textOrDialogue?.isNotEmpty() == true) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    color = Color.Black.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "\"${selectedClip.textOrDialogue}\"",
                        color = CinemaGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // Live HUD badges: Timecode & Sensor
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.75f),
                shape = RoundedCornerShape(4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(if (isPlaying) KineRed else Color.Gray, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    val sec = playheadMs / 1000
                    val ms = (playheadMs % 1000) / 10
                    val totSec = totalMs / 1000
                    Text(
                        text = String.format(Locale.US, "%02d:%02d:%02d / %02d:%02d:00", sec / 60, sec % 60, ms, totSec / 60, totSec % 60),
                        color = TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Surface(
            color = Color.Black.copy(alpha = 0.75f),
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
        ) {
            Text(
                text = "⚡ Sensor: ${sensorData.activeMotionMode}",
                color = CyberCyan,
                fontSize = 9.sp,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun AdyaFuturisticControlWheel(
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onMediaClick: () -> Unit,
    onLayerClick: () -> Unit,
    onAudioClick: () -> Unit,
    onVoiceClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(96.dp)
            .background(StudioSurfaceVariant, CircleShape)
            .border(2.dp, StudioCardBorder, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        WheelButton(
            icon = Icons.Default.Folder,
            label = "MEDIA",
            color = CinemaGold,
            onClick = onMediaClick,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 3.dp).testTag("wheel_media")
        )

        WheelButton(
            icon = Icons.Default.Mic,
            label = "VOICE",
            color = RoyalPurple,
            onClick = onVoiceClick,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp).testTag("wheel_voice")
        )

        WheelButton(
            icon = Icons.Default.Layers,
            label = "LAYER",
            color = CyberCyan,
            onClick = onLayerClick,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 3.dp).testTag("wheel_layer")
        )

        WheelButton(
            icon = Icons.Default.MusicNote,
            label = "AUDIO",
            color = NeonEmerald,
            onClick = onAudioClick,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 3.dp).testTag("wheel_audio")
        )

        Box(
            modifier = Modifier
                .size(36.dp)
                .shadow(6.dp, CircleShape)
                .background(Brush.radialGradient(listOf(KineOrange, KineRed)), CircleShape)
                .clickable { onPlayPause() }
                .testTag("wheel_play_pause"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = "Play/Pause",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun WheelButton(
    icon: ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(CircleShape)
            .clickable { onClick() }
            .padding(1.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = color, modifier = Modifier.size(14.dp))
        Text(text = label, color = TextPrimary, fontSize = 7.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ClipInspectorPanel(
    selectedClip: TimelineClip?,
    activeTab: String,
    isComparingRawLut: Boolean,
    onToggleCompareRaw: () -> Unit,
    onTabSelect: (String) -> Unit,
    onSplit: () -> Unit,
    onDelete: () -> Unit,
    onUpdateColorGrade: (clipId: String, lutId: String, intensity: Float, contrast: Float, saturation: Float, warmth: Float) -> Unit,
    onApplyColorGradeAllVideo: (lutId: String, intensity: Float, contrast: Float, saturation: Float, warmth: Float) -> Unit,
    onResetColorGrade: (clipId: String) -> Unit,
    onOpenFullLutStudio: (clipId: String) -> Unit,
    onChromaToggle: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onOpenTransitionsLibrary: (String) -> Unit,
    onQuickSelectTransition: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = StudioSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Brush.verticalGradient(listOf(StudioCardBorder, Color.Transparent)))
    ) {
        if (selectedClip == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Select a clip in timeline to edit features",
                    color = TextMuted,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Clip Tools: ${selectedClip.title}",
                        color = CinemaGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDelete, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("delete_clip_button")) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = KineRed, modifier = Modifier.size(16.dp))
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Color Grading", "Transitions", "Trim", "Chroma", "Speed", "Audio").forEach { tab ->
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { onTabSelect(tab) },
                            label = { Text(tab, fontSize = 10.sp) },
                            modifier = Modifier.testTag("inspector_tab_${tab.lowercase().replace(" ", "_")}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                when (activeTab) {
                    "Trim" -> {
                        Button(
                            onClick = onSplit,
                            colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                            modifier = Modifier.fillMaxWidth().testTag("split_clip_button_inner")
                        ) {
                            Icon(Icons.Default.ContentCut, contentDescription = null, modifier = Modifier.size(14.dp), tint = CinemaGold)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Split at Playhead", fontSize = 11.sp, color = TextPrimary)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Split separates clip into two halves for cutting or transitions.",
                            color = TextMuted,
                            fontSize = 9.sp
                        )
                    }
                    "Transitions" -> {
                        val activePreset = CinematicTransitionLibrary.byId(selectedClip.transitionOutId)
                        val accent = Color(activePreset.accentColorHex)
                        Surface(
                            color = ObsidianBlack,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TransitionMiniGlyphCanvas(
                                    style = activePreset.style,
                                    accentColor = accent,
                                    modifier = Modifier
                                        .size(width = 38.dp, height = 28.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activePreset.name,
                                        color = TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${String.format(Locale.US, "%.1fs", selectedClip.transitionOutDurationMs / 1000f)} • ${TransitionEasing.fromNameOrDefault(selectedClip.transitionOutEasing).label}",
                                        color = accent,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = { onOpenTransitionsLibrary(selectedClip.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .testTag("inspector_open_transitions_library_button")
                        ) {
                            Icon(Icons.Default.AutoAwesomeMotion, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.transitions_open_library_cta), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Quick Cinematic Cuts", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                CinematicTransitionLibrary.ID_ANAMORPHIC_FLARE,
                                CinematicTransitionLibrary.ID_FILM_BURN,
                                CinematicTransitionLibrary.ID_WHIP_PAN,
                                CinematicTransitionLibrary.ID_IRIS_WIPE,
                                CinematicTransitionLibrary.ID_CHROMATIC_GLITCH
                            ).forEach { id ->
                                val preset = CinematicTransitionLibrary.byId(id)
                                FilterChip(
                                    selected = selectedClip.transitionOutId == id,
                                    onClick = { onQuickSelectTransition(selectedClip.id, id) },
                                    label = { Text(preset.shortBadge, fontSize = 9.sp) }
                                )
                            }
                        }
                    }
                    "Color Grading" -> {
                        ColorGradingTabContent(
                            activeLutIdOrFilter = selectedClip.lutId.ifBlank { selectedClip.filterName },
                            intensity = selectedClip.lutIntensity,
                            contrastDelta = selectedClip.colorContrast,
                            saturationDelta = selectedClip.colorSaturation,
                            warmthDelta = selectedClip.colorWarmth,
                            isComparingRaw = isComparingRawLut,
                            onToggleCompareRaw = onToggleCompareRaw,
                            onSelectLut = { lut ->
                                onUpdateColorGrade(
                                    selectedClip.id,
                                    lut.id,
                                    selectedClip.lutIntensity,
                                    selectedClip.colorContrast,
                                    selectedClip.colorSaturation,
                                    selectedClip.colorWarmth
                                )
                            },
                            onUpdateGrade = { lutId, intensity, contrast, saturation, warmth ->
                                onUpdateColorGrade(selectedClip.id, lutId, intensity, contrast, saturation, warmth)
                            },
                            onApplyToAllVideo = onApplyColorGradeAllVideo,
                            onResetGrade = { onResetColorGrade(selectedClip.id) },
                            onOpenFullLutStudio = { onOpenFullLutStudio(selectedClip.id) }
                        )
                    }
                    "Chroma" -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Green Screen Key", fontSize = 10.sp, color = TextPrimary)
                            Switch(
                                checked = selectedClip.isChromaKeyEnabled,
                                onCheckedChange = { onChromaToggle() }
                            )
                        }
                        Text(
                            text = "Removes background automatically using AI Color Separation.",
                            fontSize = 9.sp,
                            color = TextMuted
                        )
                    }
                    "Speed" -> {
                        Text("Speed: ${selectedClip.speed}x", fontSize = 10.sp, color = TextPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(0.5f, 1.0f, 1.5f, 2.0f).forEach { s ->
                                OutlinedButton(
                                    onClick = { onSpeedChange(s) },
                                    modifier = Modifier.weight(1f).height(30.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("${s}x", fontSize = 9.sp)
                                }
                            }
                        }
                    }
                    "Audio" -> {
                        Text("Volume: ${(selectedClip.volume * 100).toInt()}%", fontSize = 10.sp, color = TextPrimary)
                        Slider(
                            value = selectedClip.volume,
                            onValueChange = onVolumeChange,
                            valueRange = 0f..2f
                        )
                        Text(
                            text = "Includes Audio Ducking & Bikash Voice Enhancer EQ",
                            fontSize = 8.sp,
                            color = CinemaGold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MultiTrackTimeline(
    clips: List<TimelineClip>,
    videoJunctions: List<TimelineTransitionJunction>,
    playheadMs: Long,
    totalDurationMs: Long,
    selectedClipId: String?,
    onClipSelect: (String) -> Unit,
    onTransitionJunctionClick: (TimelineTransitionJunction) -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioSurfaceVariant)
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "TIMELINE MULTI-TRACK • TAP SEAM BADGES FOR TRANSITIONS",
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = CinemaGold
            )
            Text(
                "Playhead: ${playheadMs / 1000}s / ${totalDurationMs / 1000}s",
                fontSize = 9.sp,
                color = TextSecondary
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .pointerInput(totalDurationMs) {
                    detectTapGestures { offset ->
                        val ratio = (offset.x / size.width).coerceIn(0f, 1f)
                        onSeek((ratio * totalDurationMs).toLong())
                    }
                }
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TimelineTrackRow(
                    label = "VIDEO",
                    clips = clips.filter { it.trackType == TrackType.VIDEO },
                    junctions = videoJunctions,
                    totalMs = totalDurationMs,
                    selectedClipId = selectedClipId,
                    onClipSelect = onClipSelect,
                    onTransitionJunctionClick = onTransitionJunctionClick,
                    modifier = Modifier.weight(1.25f)
                )

                TimelineTrackRow(
                    label = "LAYER",
                    clips = clips.filter { it.trackType == TrackType.OVERLAY },
                    junctions = emptyList(),
                    totalMs = totalDurationMs,
                    selectedClipId = selectedClipId,
                    onClipSelect = onClipSelect,
                    onTransitionJunctionClick = null,
                    modifier = Modifier.weight(1f)
                )

                TimelineTrackRow(
                    label = "AUDIO",
                    clips = clips.filter { it.trackType == TrackType.AUDIO },
                    junctions = emptyList(),
                    totalMs = totalDurationMs,
                    selectedClipId = selectedClipId,
                    onClipSelect = onClipSelect,
                    onTransitionJunctionClick = null,
                    modifier = Modifier.weight(1f)
                )

                TimelineTrackRow(
                    label = "VOICE",
                    clips = clips.filter { it.trackType == TrackType.VOICE || it.trackType == TrackType.SUBTITLE },
                    junctions = emptyList(),
                    totalMs = totalDurationMs,
                    selectedClipId = selectedClipId,
                    onClipSelect = onClipSelect,
                    onTransitionJunctionClick = null,
                    modifier = Modifier.weight(1f)
                )
            }

            val playheadRatio = if (totalDurationMs > 0) (playheadMs.toFloat() / totalDurationMs).coerceIn(0f, 1f) else 0f
            Canvas(modifier = Modifier.fillMaxSize()) {
                val x = size.width * playheadRatio
                drawLine(
                    color = KineRed,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 3f
                )
                drawCircle(
                    color = KineRed,
                    radius = 6f,
                    center = Offset(x, 6f)
                )
            }
        }
    }
}

@Composable
private fun TimelineTrackRow(
    label: String,
    clips: List<TimelineClip>,
    junctions: List<TimelineTransitionJunction>,
    totalMs: Long,
    selectedClipId: String?,
    onClipSelect: (String) -> Unit,
    onTransitionJunctionClick: ((TimelineTransitionJunction) -> Unit)?,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(4.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(42.dp)
                .fillMaxHeight()
                .background(StudioSurfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(label, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxHeight()) {
            val trackWidth = maxWidth
            clips.forEach { clip ->
                val startRatio = if (totalMs > 0) (clip.startMs.toFloat() / totalMs).coerceIn(0f, 1f) else 0f
                val durRatio = if (totalMs > 0) (clip.durationMs.toFloat() / totalMs).coerceIn(0.05f, 1f) else 0.2f
                val clipWidth = trackWidth * durRatio
                val startOffset = trackWidth * startRatio

                val isSelected = clip.id == selectedClipId

                Surface(
                    modifier = Modifier
                        .offset(x = startOffset)
                        .width(clipWidth)
                        .fillMaxHeight()
                        .padding(vertical = 1.dp)
                        .clickable { onClipSelect(clip.id) },
                    color = clip.color.copy(alpha = if (isSelected) 1.0f else 0.75f),
                    shape = RoundedCornerShape(3.dp),
                    border = if (isSelected) BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(Color.White, CinemaGold))) else null
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = clip.title,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }

            // KineMaster-style interactive Transition Seam Junction Badges between consecutive VIDEO clips
            if (onTransitionJunctionClick != null) {
                junctions.forEach { junction ->
                    val seamRatio = if (totalMs > 0) (junction.seamMs.toFloat() / totalMs).coerceIn(0.04f, 0.96f) else 0.5f
                    val badgeHalfWidth = 17.dp
                    val seamX = (trackWidth * seamRatio - badgeHalfWidth).coerceAtLeast(0.dp)
                    val accent = Color(junction.preset.accentColorHex)

                    Surface(
                        color = if (junction.isActiveEffect) ObsidianBlack else StudioSurfaceVariant,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(
                            width = 1.25.dp,
                            color = if (junction.isActiveEffect) accent else TextSecondary
                        ),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset(x = seamX)
                            .size(width = 34.dp, height = 22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onTransitionJunctionClick(junction) }
                            .testTag("timeline_transition_junction_${junction.outgoingClip.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (junction.isActiveEffect) junction.preset.shortBadge else "+",
                                color = if (junction.isActiveEffect) accent else TextPrimary,
                                fontSize = 7.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddLayerModal(
    onDismiss: () -> Unit,
    onSelectLayer: (TrackType, String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Adya AI Layer & VFX", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onSelectLayer(TrackType.OVERLAY, "VFX: Cinematic Sparks & Flares") },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = CinemaGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("VFX & Particle Overlays", color = TextPrimary)
                }

                Button(
                    onClick = { onSelectLayer(TrackType.SUBTITLE, "Multi-Language Subtitles (AI Synced)") },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Subtitles, contentDescription = null, tint = CyberCyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Text & Subtitles", color = TextPrimary)
                }

                Button(
                    onClick = { onSelectLayer(TrackType.VIDEO, "B-Roll Cutaway Scene") },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = TrackVideoColor)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Video / Picture-in-Picture Layer", color = TextPrimary)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextMuted) }
        }
    )
}

/**
 * Backward compatibility alias pointing to AdyaProStudioScreen
 */
@Composable
fun KineMasterStudioScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    AdyaProStudioScreen(viewModel = viewModel, modifier = modifier)
}

