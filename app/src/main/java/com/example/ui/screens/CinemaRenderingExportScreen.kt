package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.media.export17.ExportResolution
import com.example.media.export17.SupremeExportStatus
import com.example.media.export17.SupremeExportViewModel
import com.example.media.render.ExportState
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.components.export17.AudioAndBgmSyncCard
import com.example.ui.components.export17.ExportErrorLogsCard
import com.example.ui.components.export17.ExportHistoryCard
import com.example.ui.components.export17.ExternalVideoProviderBannerCard
import com.example.ui.components.export17.Media3MoviePreviewPlayer
import com.example.ui.components.export17.MultiSceneMergerCard
import com.example.ui.components.export17.RenderQueueManagerCard
import com.example.ui.components.export17.ResolutionTierSelectorCard
import com.example.ui.components.export17.StoragePermissionAndGalleryCard
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StudioSurfaceVariant
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ENGINE 20 / PHASE 17: SUPREME EXPORT & RENDER ENGINE STUDIO
 *
 * Upgraded professional cinematic export interface built on Android Media3 Transformer,
 * Media3 ExoPlayer, Hardware MediaCodec, and Scoped MediaStore Gallery integration.
 * Preserves existing navigation, ViewModel bindings, and all 20 Production Engines.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CinemaRenderingExportScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier,
    exportViewModel: SupremeExportViewModel = viewModel()
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val legacyExportState by viewModel.videoExportState.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val screenplayScenes by viewModel.currentScreenplayScenes.collectAsStateWithLifecycle()
    val storyboardShots by viewModel.currentStoryboardShots.collectAsStateWithLifecycle()
    val activeExportPreset by viewModel.activeExportPreset.collectAsStateWithLifecycle()

    val selectedResolution by exportViewModel.selectedResolution.collectAsStateWithLifecycle()
    val selectedFps by exportViewModel.selectedFps.collectAsStateWithLifecycle()
    val sceneClips by exportViewModel.sceneClips.collectAsStateWithLifecycle()
    val hindiDialogueSync by exportViewModel.hindiDialogueSync.collectAsStateWithLifecycle()
    val bgmSync by exportViewModel.bgmSync.collectAsStateWithLifecycle()
    val autoSaveToGallery by exportViewModel.autoSaveToGallery.collectAsStateWithLifecycle()
    val storagePermissionStatus by exportViewModel.storagePermissionStatus.collectAsStateWithLifecycle()
    val queueJobs by exportViewModel.queueJobs.collectAsStateWithLifecycle()
    val exportHistory by exportViewModel.exportHistory.collectAsStateWithLifecycle()
    val errorLogs by exportViewModel.errorLogs.collectAsStateWithLifecycle()
    val externalProviders by exportViewModel.externalProviders.collectAsStateWithLifecycle()
    val previewMp4Path by exportViewModel.previewMp4Path.collectAsStateWithLifecycle()
    val previewTitle by exportViewModel.previewTitle.collectAsStateWithLifecycle()
    val galleryStatusMessage by exportViewModel.galleryStatusMessage.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var includeTitleCard by remember { mutableStateOf(true) }
    var includeCensorCertificate by remember { mutableStateOf(true) }
    var includeSubtitles by remember { mutableStateOf(true) }
    var includeCredits by remember { mutableStateOf(true) }

    val projectId = activeProject?.id ?: "default_project"
    val projectTitle = activeProject?.title ?: "Master Film Project"

    LaunchedEffect(projectId) {
        exportViewModel.loadProjectContext(projectId)
    }

    LaunchedEffect(activeExportPreset) {
        activeExportPreset?.let { preset ->
            exportViewModel.selectResolution(ExportResolution.fromLabel(preset.resolution))
            exportViewModel.selectFps(preset.frameRate)
            includeTitleCard = preset.includeTitleCard
            includeSubtitles = preset.includeSubtitles
        }
    }

    // Zero-permission Android Photo Picker for multi-scene video merging (Play Policy compliant)
    val sceneClipPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            exportViewModel.addSceneVideoUri(uri)
            coroutineScope.launch { snackbarHostState.showSnackbar("Scene video clip added to merger timeline.") }
        }
    }

    // SAF OpenDocument picker for Hindi dialogue audio
    val hindiAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
                // Non-persistable URI still works for immediate session export
            }
            exportViewModel.attachHindiDialogueUri(uri)
            coroutineScope.launch { snackbarHostState.showSnackbar("Hindi dialogue audio attached.") }
        }
    }

    // SAF OpenDocument picker for Background Music (BGM)
    val bgmAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
                // Non-persistable URI still works for immediate session export
            }
            exportViewModel.attachBgmUri(uri)
            coroutineScope.launch { snackbarHostState.showSnackbar("Background music (BGM) track attached.") }
        }
    }

    // SAF CreateDocument for downloading diagnostic error logs
    val downloadLogLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(exportViewModel.generateErrorLogText().toByteArray(Charsets.UTF_8))
                }
                coroutineScope.launch { snackbarHostState.showSnackbar("Error log downloaded successfully.") }
            } catch (e: Exception) {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Failed saving log: ${e.localizedMessage ?: "I/O error"}")
                }
            }
        }
    }

    // Legacy runtime WRITE_EXTERNAL_STORAGE launcher strictly for Android 7-9 (API 24-28)
    val legacyStoragePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        exportViewModel.refreshStoragePermissionStatus()
        coroutineScope.launch {
            snackbarHostState.showSnackbar(
                if (granted) "Storage permission granted for Gallery exports."
                else "Storage permission denied. Exports will still save inside app storage."
            )
        }
    }

    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    val activeQueueCount = queueJobs.count { it.status.isActive || it.status == SupremeExportStatus.QUEUED }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DeepCharcoal,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "SUPREME EXPORT & RENDER",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = TextPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    color = NeonGold.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = "MEDIA3 • MP4",
                                        color = NeonGold,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Engine 20 • 720p / 1080p / 4K Mastering & Audio Sync",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                            modifier = Modifier.testTag("render_screen_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Dashboard",
                                tint = TextPrimary
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                viewModel.resetVideoExportState()
                                exportViewModel.refreshStoragePermissionStatus()
                                exportViewModel.refreshExternalProviders()
                            },
                            modifier = Modifier.testTag("render_screen_reset_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh status", tint = TextSecondary)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBlack)
                )

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = ObsidianBlack,
                    contentColor = NeonGold,
                    indicator = { tabPositions ->
                        if (selectedTab < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                color = NeonGold
                            )
                        }
                    }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Export Studio", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("export_tab_studio")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Text(
                                text = if (activeQueueCount > 0) "Queue ($activeQueueCount)" else "Queue & Preview",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        modifier = Modifier.testTag("export_tab_queue")
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = {
                            Text(
                                text = if (errorLogs.isNotEmpty()) "History (${errorLogs.size} Err)" else "History & Logs",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        modifier = Modifier.testTag("export_tab_history")
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }

            when (selectedTab) {
                0 -> {
                    // PROJECT SUMMARY BANNER
                    item {
                        ProjectExportBannerCard(
                            projectTitle = projectTitle,
                            genre = activeProject?.genre ?: "CINEMA",
                            sceneCount = screenplayScenes.size,
                            shotCount = storyboardShots.size,
                            clipCount = sceneClips.size
                        )
                    }

                    // 1. RESOLUTION TIER SELECTOR (720p / 1080p / 4K)
                    item {
                        ResolutionTierSelectorCard(
                            selectedResolution = selectedResolution,
                            selectedFps = selectedFps,
                            onSelectResolution = exportViewModel::selectResolution,
                            onSelectFps = exportViewModel::selectFps
                        )
                    }

                    // 2. MULTI-SCENE VIDEO MERGER (Photo Picker)
                    item {
                        MultiSceneMergerCard(
                            sceneClips = sceneClips,
                            projectSceneCount = screenplayScenes.size,
                            onAddSceneClipClick = {
                                sceneClipPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            onMoveClipUp = exportViewModel::moveSceneClipUp,
                            onRemoveClip = exportViewModel::removeSceneClip
                        )
                    }

                    // 3. HINDI DIALOGUE & BGM SYNCHRONIZATION
                    item {
                        AudioAndBgmSyncCard(
                            hindiDialogue = hindiDialogueSync,
                            bgmSync = bgmSync,
                            onPickHindiDialogue = { hindiAudioPicker.launch(arrayOf("audio/*")) },
                            onClearHindiDialogue = exportViewModel::clearHindiDialogueTrack,
                            onHindiEnabledChange = { exportViewModel.updateHindiDialogueSync(enabled = it) },
                            onHindiVolumeChange = { exportViewModel.updateHindiDialogueSync(volume = it) },
                            onHindiOffsetChange = { exportViewModel.updateHindiDialogueSync(offsetMs = it) },
                            onPickBgm = { bgmAudioPicker.launch(arrayOf("audio/*")) },
                            onClearBgm = exportViewModel::clearBgmTrack,
                            onBgmEnabledChange = { exportViewModel.updateBgmSync(enabled = it) },
                            onBgmVolumeChange = { exportViewModel.updateBgmSync(volume = it) },
                            onBgmOffsetChange = { exportViewModel.updateBgmSync(offsetMs = it) },
                            onBgmDuckingChange = { exportViewModel.updateBgmSync(autoDucking = it) }
                        )
                    }

                    // 4. CINEMATIC OVERLAYS CARD
                    item {
                        CinematicSequenceOverlaysCard(
                            includeTitleCard = includeTitleCard,
                            includeCensorCard = includeCensorCertificate,
                            includeSubtitles = includeSubtitles,
                            includeCredits = includeCredits,
                            onTitleChange = { includeTitleCard = it },
                            onCensorChange = { includeCensorCertificate = it },
                            onSubtitlesChange = { includeSubtitles = it },
                            onCreditsChange = { includeCredits = it }
                        )
                    }

                    // 5. ANDROID STORAGE PERMISSIONS & GALLERY AUTO-SAVE
                    item {
                        StoragePermissionAndGalleryCard(
                            permissionStatus = storagePermissionStatus,
                            autoSaveToGallery = autoSaveToGallery,
                            galleryStatusMessage = galleryStatusMessage,
                            onAutoSaveChange = exportViewModel::setAutoSaveToGallery,
                            onRequestStoragePermission = {
                                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                                    legacyStoragePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                                } else {
                                    exportViewModel.refreshStoragePermissionStatus()
                                }
                            }
                        )
                    }

                    // 6. PRIMARY ENQUEUE & EXPORT MP4 BUTTON
                    item {
                        Button(
                            onClick = {
                                exportViewModel.enqueueMovieExport(
                                    projectId = projectId,
                                    projectTitle = projectTitle,
                                    includeTitleCard = includeTitleCard,
                                    includeCensorCard = includeCensorCertificate,
                                    includeSubtitles = includeSubtitles,
                                    includeCredits = includeCredits
                                )
                                selectedTab = 1
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Movie export queued (${selectedResolution.shortLabel} MP4).")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonGold,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("start_video_export_button")
                        ) {
                            Icon(Icons.Default.MovieFilter, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "ENQUEUE ${selectedResolution.shortLabel} MP4 EXPORT",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                1 -> {
                    // FINAL MOVIE PREVIEW PLAYER (Media3 ExoPlayer)
                    item {
                        val effectivePreviewPath = previewMp4Path
                            ?: (legacyExportState as? ExportState.Completed)?.outputFile?.absolutePath
                        Media3MoviePreviewPlayer(
                            mp4PathOrUri = effectivePreviewPath,
                            movieTitle = previewTitle
                        )
                    }

                    // RENDERING QUEUE MANAGEMENT & LIVE PROGRESS
                    item {
                        RenderQueueManagerCard(
                            queueJobs = queueJobs,
                            onCancelJob = { jobId ->
                                exportViewModel.cancelExportJob(jobId)
                                coroutineScope.launch { snackbarHostState.showSnackbar("Export job cancelled.") }
                            },
                            onRetryJob = { jobId ->
                                exportViewModel.retryExportJob(jobId)
                                coroutineScope.launch { snackbarHostState.showSnackbar("Export job re-queued for retry.") }
                            },
                            onMoveJobUp = exportViewModel::moveQueuedJobUp,
                            onRemoveJob = exportViewModel::removeJobFromQueue,
                            onPreviewJob = { job ->
                                exportViewModel.selectPreviewMp4(job.outputFilePath, job.request.outputFileName)
                            },
                            onSaveToGallery = { jobId ->
                                exportViewModel.saveJobToGallery(jobId)
                            }
                        )
                    }
                }

                2 -> {
                    // EXPORT HISTORY
                    item {
                        ExportHistoryCard(
                            historyEntries = exportHistory,
                            onPreviewEntry = { entry ->
                                exportViewModel.selectPreviewMp4(entry.outputFilePath, entry.outputFileName)
                                selectedTab = 1
                            },
                            onSaveEntryToGallery = { entry ->
                                exportViewModel.saveJobToGallery(entry.exportId)
                            },
                            onShareEntry = { entry ->
                                val path = entry.outputFilePath
                                if (!path.isNullOrBlank()) {
                                    val file = File(path)
                                    if (file.exists() && file.length() > 0L) {
                                        try {
                                            val uri = FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.fileprovider",
                                                file
                                            )
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "video/mp4"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Share Exported MP4"))
                                        } catch (e: Exception) {
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar("Share failed: ${e.localizedMessage ?: "Unable to share file"}")
                                            }
                                        }
                                    }
                                }
                            }
                        )
                    }

                    // DOWNLOAD & EXPORT ERROR LOGS
                    item {
                        ExportErrorLogsCard(
                            errorLogs = errorLogs,
                            onDownloadLogFile = {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                                downloadLogLauncher.launch("bikash_export_errors_$stamp.log")
                            },
                            onShareLogFile = {
                                try {
                                    val logFile = exportViewModel.exportErrorLogToCacheFile()
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        logFile
                                    )
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        putExtra(Intent.EXTRA_SUBJECT, "Bikash AI Studio Export Error Logs")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share Export Error Log"))
                                } catch (e: Exception) {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Unable to share error log: ${e.localizedMessage}")
                                    }
                                }
                            },
                            onCopyLogs = {
                                clipboardManager.setText(AnnotatedString(exportViewModel.generateErrorLogText()))
                                coroutineScope.launch { snackbarHostState.showSnackbar("Error logs copied to clipboard.") }
                            },
                            onClearLogs = {
                                exportViewModel.clearErrorLogs()
                                coroutineScope.launch { snackbarHostState.showSnackbar("Error logs cleared.") }
                            }
                        )
                    }

                    // EXTERNAL VIDEO GENERATION PROVIDER INTEGRATION STATUS
                    item {
                        ExternalVideoProviderBannerCard(providers = externalProviders)
                    }
                }
            }

            item { Spacer(Modifier.height(28.dp)) }
        }
    }
}

@Composable
private fun ProjectExportBannerCard(
    projectTitle: String,
    genre: String,
    sceneCount: Int,
    shotCount: Int,
    clipCount: Int
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Movie, contentDescription = null, tint = NeonGold, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = projectTitle,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
                Surface(
                    color = NeonEmerald.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = genre,
                        color = NeonEmerald,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Timeline ready: $sceneCount screenplay scene(s), $shotCount storyboard shot(s), $clipCount attached MP4 clip(s). Only verified non-empty MP4 outputs are marked COMPLETED.",
                color = TextSecondary,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun CinematicSequenceOverlaysCard(
    includeTitleCard: Boolean,
    includeCensorCard: Boolean,
    includeSubtitles: Boolean,
    includeCredits: Boolean,
    onTitleChange: (Boolean) -> Unit,
    onCensorChange: (Boolean) -> Unit,
    onSubtitlesChange: (Boolean) -> Unit,
    onCreditsChange: (Boolean) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(1.dp, CharcoalBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "CINEMA MASTERING OVERLAYS",
                color = CyberCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp
            )
            Spacer(Modifier.height(8.dp))
            OverlayToggleRow("Studio Opening Title Card", includeTitleCard, onTitleChange)
            OverlayToggleRow("CBFC Censor Certificate Card", includeCensorCard, onCensorChange)
            OverlayToggleRow("Hindi / Dialogue Subtitles", includeSubtitles, onSubtitlesChange)
            OverlayToggleRow("Director & Cast End Credits", includeCredits, onCreditsChange)
        }
    }
}

@Composable
private fun OverlayToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = TextPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = NeonGold,
                checkedTrackColor = NeonGold.copy(alpha = 0.3f),
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = StudioSurfaceVariant
            )
        )
    }
}
