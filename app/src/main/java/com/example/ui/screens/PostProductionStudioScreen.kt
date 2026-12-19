package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.data.local.*
import com.example.editor19.*
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import java.io.File

/**
 * Callback interface separating UI presentation cleanly for both runtime ViewModel
 * and Phone/Tablet Robolectric UI testing.
 */
data class PostProductionStudioCallbacks(
    val onBack: () -> Unit = {},
    val onOpenCanvasTimeline: () -> Unit = {},
    val onAssembleTimeline: () -> Unit = {},
    val onMoveClipDelta: (String, Long) -> Unit = { _, _ -> },
    val onTrimClipDuration: (String, Long) -> Unit = { _, _ -> },
    val onSplitClipAtPlayhead: (String, Long) -> Unit = { _, _ -> },
    val onDuplicateClip: (String) -> Unit = {},
    val onDeleteClip: (String) -> Unit = {},
    val onToggleApproveClip: (String, Boolean) -> Unit = { _, _ -> },
    val onSetTransition: (String, Phase19Transition, Long) -> Unit = { _, _, _ -> },
    val onReorderSwapUp: (String) -> Unit = {},
    val onStartAssembly: (Phase19ColorPreset, SubtitleLanguageOption, RenderResolutionSpec, Int) -> Unit = { _, _, _, _ -> },
    val onApproveAssemblyAndRender: (String, RenderResolutionSpec, Int, Boolean) -> Unit = { _, _, _, _ -> },
    val onGenerateDirectorRecs: () -> Unit = {},
    val onRespondSuggestion: (String, String) -> Unit = { _, _ -> },
    val onRunContinuityAudit: () -> Unit = {},
    val onApplyContinuityFix: (ContinuitySuggestedFix) -> Unit = {},
    val onApplyColorPreset: (Phase19ColorPreset) -> Unit = {},
    val onUpdateColorGrade: (EditColorGradeEntity) -> Unit = {},
    val onOpenAiColorGrade: () -> Unit = {},
    val onSyncAudioAndDuck: () -> Unit = {},
    val onGenerateSubtitles: (SubtitleLanguageOption, SubtitlePositionOption, String) -> Unit = { _, _, _ -> },
    val onExportSrt: () -> Unit = {},
    val onSaveVersion: (MovieEditVersionType, String) -> Unit = { _, _ -> },
    val onUndo: () -> Unit = {},
    val onRedo: () -> Unit = {},
    val onRestoreVersion: (String) -> Unit = {},
    val onApproveVersion: (String) -> Unit = {},
    val onExecuteRecovery: (String) -> Unit = {},
    val onRefreshMedia: () -> Unit = {},
    val onRenderMovie: (RenderResolutionSpec, Int, String, SubtitleLanguageOption, Boolean, Boolean, String) -> Unit = { _, _, _, _, _, _, _ -> },
    val onRetryRender: (String, Boolean) -> Unit = { _, _ -> },
    val onSaveToSharedMovies: (MasterRenderJobEntity) -> Unit = {},
    val onShareExport: (MasterRenderJobEntity) -> Unit = {}
)

@Composable
fun PostProductionStudioScreen(
    viewModel: CinemaStudioViewModel,
    initialTab: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snapshot by viewModel.phase19Workspace.collectAsState()
    val feedback by viewModel.phase19Feedback.collectAsState()
    val isBusy by viewModel.isPhase19Busy.collectAsState()
    val lastSrtPath by viewModel.phase19LastSrtPath.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.refreshPhase19Workspace()
    }

    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    val callbacks = remember(viewModel, context) {
        PostProductionStudioCallbacks(
            onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
            onOpenCanvasTimeline = { viewModel.navigateTo(AppScreen.TIMELINE_EDITOR) },
            onAssembleTimeline = { viewModel.assemblePhase19Timeline() },
            onMoveClipDelta = { id, delta -> viewModel.movePhase19ClipDelta(id, delta) },
            onTrimClipDuration = { id, dur -> viewModel.trimPhase19Clip(id, dur) },
            onSplitClipAtPlayhead = { id, atMs -> viewModel.splitPhase19Clip(id, atMs) },
            onDuplicateClip = { id -> viewModel.duplicatePhase19Clip(id) },
            onDeleteClip = { id -> viewModel.deletePhase19Clip(id) },
            onToggleApproveClip = { id, approved -> viewModel.togglePhase19ClipApproval(id, approved) },
            onSetTransition = { id, tr, dur -> viewModel.setPhase19ClipTransition(id, tr, dur) },
            onReorderSwapUp = { id -> viewModel.movePhase19VideoClipEarlier(id) },
            onStartAssembly = { p, l, r, f -> viewModel.startPhase19OneClickAssembly(p, l, r, f) },
            onApproveAssemblyAndRender = { jId, r, f, burn -> viewModel.approvePhase19AssemblyAndRender(jId, r, f, burn) },
            onGenerateDirectorRecs = { viewModel.generatePhase19DirectorSuggestions() },
            onRespondSuggestion = { id, dec -> viewModel.respondPhase19DirectorSuggestion(id, dec) },
            onRunContinuityAudit = { viewModel.runPhase19ContinuityAudit() },
            onApplyContinuityFix = { fix -> viewModel.applyPhase19ContinuityFix(fix) },
            onApplyColorPreset = { preset -> viewModel.applyPhase19ColorPreset(preset) },
            onUpdateColorGrade = { grade -> viewModel.updatePhase19ColorGrade(grade) },
            onOpenAiColorGrade = { viewModel.navigateTo(AppScreen.AI_COLOR_GRADE) },
            onSyncAudioAndDuck = { viewModel.syncPhase19AudioAndDuck() },
            onGenerateSubtitles = { l, pos, font -> viewModel.generatePhase19Subtitles(l, pos, font) },
            onExportSrt = { viewModel.exportPhase19Srt() },
            onSaveVersion = { t, lbl -> viewModel.savePhase19Version(t, lbl) },
            onUndo = { viewModel.undoPhase19Edit() },
            onRedo = { viewModel.redoPhase19Edit() },
            onRestoreVersion = { vId -> viewModel.restorePhase19Version(vId) },
            onApproveVersion = { vId -> viewModel.approvePhase19Version(vId) },
            onExecuteRecovery = { code -> viewModel.executePhase19RecoveryAction(code) },
            onRefreshMedia = { viewModel.refreshPhase19Workspace() },
            onRenderMovie = { r, f, aq, sl, b, s, d -> viewModel.executePhase19Render(r, f, aq, sl, b, s, d) },
            onRetryRender = { jId, low -> viewModel.retryPhase19Render(jId, low) },
            onSaveToSharedMovies = { job -> viewModel.savePhase19ExportToSharedMovies(job) },
            onShareExport = { job ->
                val f = File(job.outputFilePath)
                if (f.exists()) {
                    runCatching {
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "video/mp4"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Master Film"))
                    }
                }
            }
        )
    }

    PostProductionStudioContent(
        snapshot = snapshot,
        feedback = feedback,
        isBusy = isBusy,
        lastSrtPath = lastSrtPath,
        initialTab = initialTab,
        renderPreviewBitmap = { playhead ->
            viewModel.phase19TimelineEngine.renderLivePreviewFrameBitmap(
                clips = snapshot.timelineClips,
                metaMap = snapshot.clipMetadata,
                grade = snapshot.activeColorGrade,
                cues = snapshot.subtitleCues,
                playheadMs = playhead,
                width = 480,
                height = 270
            )
        },
        callbacks = callbacks,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostProductionStudioContent(
    snapshot: PostProductionStudioSnapshot,
    feedback: String? = null,
    isBusy: Boolean = false,
    lastSrtPath: String? = null,
    initialTab: Int = 0,
    renderPreviewBitmap: ((Long) -> Bitmap)? = null,
    callbacks: PostProductionStudioCallbacks = PostProductionStudioCallbacks(),
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 6)) }
    var selectedClipId by remember { mutableStateOf<String?>(null) }
    var playheadMs by remember { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }

    val totalDurationMs = remember(snapshot.timelineClips, snapshot.totalTimelineDurationMs) {
        snapshot.totalTimelineDurationMs.coerceAtLeast(
            snapshot.timelineClips.maxOfOrNull { it.startOffsetMs + it.durationMs } ?: 4000L
        )
    }

    LaunchedEffect(isPlaying, totalDurationMs) {
        while (isPlaying) {
            delay(80L)
            playheadMs = if (playheadMs + 80L >= totalDurationMs) {
                isPlaying = false
                0L
            } else {
                playheadMs + 80L
            }
        }
    }

    val previewBitmap = remember(
        playheadMs,
        snapshot.timelineClips,
        snapshot.activeColorGrade,
        snapshot.subtitleCues
    ) {
        renderPreviewBitmap?.invoke(playheadMs)
    }

    val tabTitles = listOf(
        "Timeline",
        "1-Click Movie",
        "AI Director",
        "Color Grade",
        "Audio & Subs",
        "Versions & Media",
        "Export Center"
    )

    Scaffold(
        modifier = modifier.fillMaxSize().testTag("p19_post_production_studio"),
        containerColor = DeepCharcoal,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "SUPREME FILM EDITOR & POST-PRODUCTION",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${snapshot.timelineClips.size} Clips • ${snapshot.editVersions.size} Cuts • ${snapshot.renderJobs.count { it.verifiedRealMp4 }} Verified MP4",
                            color = CyberCyan,
                            fontSize = 10.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = callbacks.onBack,
                        modifier = Modifier.size(48.dp).testTag("p19_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                actions = {
                    IconButton(
                        onClick = callbacks.onOpenCanvasTimeline,
                        modifier = Modifier.size(48.dp).testTag("p19_open_canvas_btn")
                    ) {
                        Icon(Icons.Default.ViewTimeline, contentDescription = "Open Multi-Track Canvas", tint = NeonGold)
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
            if (!feedback.isNullOrBlank()) {
                Surface(
                    color = StudioSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        feedback,
                        color = NeonGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp).testTag("p19_feedback_banner")
                    )
                }
            }

            if (isBusy) {
                LinearProgressIndicator(
                    color = NeonGold,
                    trackColor = ObsidianBlack,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val isTabletLandscape = maxWidth >= 720.dp

                if (isTabletLandscape) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        // Left Tablet Pane: Live Preview Monitor + Transport + Summary
                        Column(
                            modifier = Modifier
                                .weight(0.42f)
                                .fillMaxHeight()
                                .background(ObsidianBlack.copy(alpha = 0.7f))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MoviePreviewMonitorCard(
                                previewBitmap = previewBitmap,
                                playheadMs = playheadMs,
                                totalDurationMs = totalDurationMs,
                                isPlaying = isPlaying,
                                grade = snapshot.activeColorGrade,
                                onTogglePlay = { isPlaying = !isPlaying },
                                onSeekMs = { playheadMs = it }
                            )
                            Text(
                                "TABLET STUDIO WORKSPACE ACTIVE",
                                color = NeonEmerald,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("p19_tablet_pane_badge")
                            )
                        }

                        // Right Tablet Pane: Tabs + Workspace
                        Column(modifier = Modifier.weight(0.58f).fillMaxHeight()) {
                            ScrollableTabRow(
                                selectedTabIndex = selectedTab,
                                containerColor = ObsidianBlack,
                                contentColor = NeonGold,
                                edgePadding = 8.dp
                            ) {
                                tabTitles.forEachIndexed { idx, title ->
                                    Tab(
                                        selected = selectedTab == idx,
                                        onClick = { selectedTab = idx },
                                        text = { Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("p19_tab_$idx")
                                    )
                                }
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                Phase19SelectedTabBody(
                                    selectedTab = selectedTab,
                                    snapshot = snapshot,
                                    selectedClipId = selectedClipId,
                                    playheadMs = playheadMs,
                                    isBusy = isBusy,
                                    lastSrtPath = lastSrtPath,
                                    onSelectClip = { selectedClipId = it },
                                    callbacks = callbacks
                                )
                            }
                        }
                    }
                } else {
                    // Phone Compact Layout: Stacked Preview Monitor + Scrollable Tabs + Active Workspace
                    Column(modifier = Modifier.fillMaxSize()) {
                        MoviePreviewMonitorCard(
                            previewBitmap = previewBitmap,
                            playheadMs = playheadMs,
                            totalDurationMs = totalDurationMs,
                            isPlaying = isPlaying,
                            grade = snapshot.activeColorGrade,
                            onTogglePlay = { isPlaying = !isPlaying },
                            onSeekMs = { playheadMs = it },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )

                        ScrollableTabRow(
                            selectedTabIndex = selectedTab,
                            containerColor = ObsidianBlack,
                            contentColor = NeonGold,
                            edgePadding = 8.dp
                        ) {
                            tabTitles.forEachIndexed { idx, title ->
                                Tab(
                                    selected = selectedTab == idx,
                                    onClick = { selectedTab = idx },
                                    text = { Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("p19_tab_$idx")
                                )
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            Phase19SelectedTabBody(
                                selectedTab = selectedTab,
                                snapshot = snapshot,
                                selectedClipId = selectedClipId,
                                playheadMs = playheadMs,
                                isBusy = isBusy,
                                lastSrtPath = lastSrtPath,
                                onSelectClip = { selectedClipId = it },
                                callbacks = callbacks
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Phase19SelectedTabBody(
    selectedTab: Int,
    snapshot: PostProductionStudioSnapshot,
    selectedClipId: String?,
    playheadMs: Long,
    isBusy: Boolean,
    lastSrtPath: String?,
    onSelectClip: (String?) -> Unit,
    callbacks: PostProductionStudioCallbacks
) {
    when (selectedTab) {
        0 -> Phase19TimelinePanel(
            snapshot = snapshot,
            selectedClipId = selectedClipId,
            playheadMs = playheadMs,
            onSelectClip = onSelectClip,
            onAssembleTimeline = callbacks.onAssembleTimeline,
            onMoveClipDelta = callbacks.onMoveClipDelta,
            onTrimClipDuration = callbacks.onTrimClipDuration,
            onSplitClipAtPlayhead = { id -> callbacks.onSplitClipAtPlayhead(id, playheadMs) },
            onDuplicateClip = callbacks.onDuplicateClip,
            onDeleteClip = callbacks.onDeleteClip,
            onToggleApproveClip = callbacks.onToggleApproveClip,
            onSetTransition = callbacks.onSetTransition,
            onReorderSwapUp = callbacks.onReorderSwapUp
        )
        1 -> Phase19OneClickAssemblyPanel(
            snapshot = snapshot,
            isBusy = isBusy,
            onStartAssembly = callbacks.onStartAssembly,
            onApproveAndRender = { r, f, burn ->
                val jId = snapshot.latestAssemblyJob?.jobId ?: return@Phase19OneClickAssemblyPanel
                callbacks.onApproveAssemblyAndRender(jId, r, f, burn)
            }
        )
        2 -> Phase19DirectorAndContinuityPanel(
            snapshot = snapshot,
            onGenerateDirectorRecs = callbacks.onGenerateDirectorRecs,
            onRespondSuggestion = callbacks.onRespondSuggestion,
            onRunContinuityAudit = callbacks.onRunContinuityAudit,
            onApplyFix = callbacks.onApplyContinuityFix
        )
        3 -> Phase19ColorGradingPanel(
            activeGrade = snapshot.activeColorGrade,
            onApplyPreset = callbacks.onApplyColorPreset,
            onUpdateGrade = callbacks.onUpdateColorGrade,
            onOpenAiColorGrade = callbacks.onOpenAiColorGrade
        )
        4 -> Phase19AudioAndSubtitlesPanel(
            snapshot = snapshot,
            onSyncAudioAndDuck = callbacks.onSyncAudioAndDuck,
            onGenerateSubtitles = callbacks.onGenerateSubtitles,
            onExportSrt = callbacks.onExportSrt,
            lastSrtPath = lastSrtPath
        )
        5 -> Phase19VersionsAndMediaPanel(
            snapshot = snapshot,
            onSaveVersion = callbacks.onSaveVersion,
            onUndo = callbacks.onUndo,
            onRedo = callbacks.onRedo,
            onRestoreVersion = callbacks.onRestoreVersion,
            onApproveVersion = callbacks.onApproveVersion,
            onExecuteRecovery = callbacks.onExecuteRecovery,
            onRefreshMedia = callbacks.onRefreshMedia
        )
        else -> Phase19ExportCenterPanel(
            snapshot = snapshot,
            isBusy = isBusy,
            onRenderMovie = callbacks.onRenderMovie,
            onRetryRender = callbacks.onRetryRender,
            onSaveToSharedMovies = callbacks.onSaveToSharedMovies,
            onShareExport = callbacks.onShareExport
        )
    }
}
