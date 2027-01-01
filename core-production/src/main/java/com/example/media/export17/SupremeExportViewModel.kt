package com.example.media.export17

import android.app.Application
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import com.example.ai.providers.GenerationProviderRegistry
import com.example.data.local.CinemaAppDatabase
import com.example.media.render.VideoExportService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ViewModel for Phase 17 – Supreme Export & Render Engine.
 * Coordinates Media3 multi-scene merging, 720p/1080p/4K presets, Hindi dialogue & BGM sync,
 * rendering queue management, Android Gallery saving, storage permission status, preview playback,
 * persisted export history, and downloadable error logs.
 */
@OptIn(UnstableApi::class)
class SupremeExportViewModel(application: Application) : AndroidViewModel(application) {

    private val database = CinemaAppDatabase.getDatabase(application)
    private val providerRegistry = GenerationProviderRegistry(database.providerConfigDao(), application)
    private val externalVideoProvider = RegistryBackedExternalVideoProvider(providerRegistry)
    private val galleryExporter = AndroidGalleryMediaStoreExporter(application)
    private val composer = Media3MovieComposer(
        context = application,
        database = database,
        videoExportService = VideoExportService(application, database)
    )
    private val historyPersistence = RoomExportHistoryPersistence(database.movieExportRecordDao())

    val queueManager = SupremeExportQueueManager(
        compositionExecutor = composer,
        galleryExporter = galleryExporter,
        outputDirectoryProvider = {
            File(
                application.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: application.filesDir,
                "BikashAIStudio_Phase17"
            ).apply { mkdirs() }
        },
        historyPersistence = historyPersistence,
        externalVideoProvider = externalVideoProvider,
        mp4Validator = { file -> Media3MovieComposer.verifyGeneratedMp4File(file) }
    )

    val queueJobs: StateFlow<List<SupremeRenderJobState>> = queueManager.queueJobs
    val exportHistory: StateFlow<List<ExportHistoryEntry>> = queueManager.exportHistory
    val errorLogs: StateFlow<List<ExportErrorLogEntry>> = queueManager.errorLogs
    val galleryStatusMessage: StateFlow<String?> = queueManager.lastGalleryStatusMessage

    private val _selectedResolution = MutableStateFlow(ExportResolution.FHD_1080P)
    val selectedResolution: StateFlow<ExportResolution> = _selectedResolution.asStateFlow()

    private val _selectedFps = MutableStateFlow(24)
    val selectedFps: StateFlow<Int> = _selectedFps.asStateFlow()

    private val _sceneClips = MutableStateFlow<List<SceneVideoClip>>(emptyList())
    val sceneClips: StateFlow<List<SceneVideoClip>> = _sceneClips.asStateFlow()

    private val _hindiDialogueSync = MutableStateFlow(
        AudioSyncConfig(
            trackLabel = "No Hindi dialogue audio attached",
            languageCode = "hi-IN",
            syncOffsetMs = 0L,
            volume = 1.0f,
            enabled = true
        )
    )
    val hindiDialogueSync: StateFlow<AudioSyncConfig> = _hindiDialogueSync.asStateFlow()

    private val _bgmSync = MutableStateFlow(
        AudioSyncConfig(
            trackLabel = "No background music (BGM) attached",
            languageCode = "und",
            syncOffsetMs = 0L,
            volume = 0.35f,
            autoDucking = true,
            enabled = true
        )
    )
    val bgmSync: StateFlow<AudioSyncConfig> = _bgmSync.asStateFlow()

    private val _autoSaveToGallery = MutableStateFlow(true)
    val autoSaveToGallery: StateFlow<Boolean> = _autoSaveToGallery.asStateFlow()

    private val _storagePermissionStatus = MutableStateFlow(galleryExporter.checkStoragePermissionStatus())
    val storagePermissionStatus: StateFlow<StoragePermissionStatus> = _storagePermissionStatus.asStateFlow()

    private val _externalProviders = MutableStateFlow<List<ExternalVideoProviderDescriptor>>(emptyList())
    val externalProviders: StateFlow<List<ExternalVideoProviderDescriptor>> = _externalProviders.asStateFlow()

    private val _previewMp4Path = MutableStateFlow<String?>(null)
    val previewMp4Path: StateFlow<String?> = _previewMp4Path.asStateFlow()

    private val _previewTitle = MutableStateFlow<String>("Final Movie Preview")
    val previewTitle: StateFlow<String> = _previewTitle.asStateFlow()

    private var lastAutoPreviewedJobId: String? = null

    init {
        refreshExternalProviders()
        refreshStoragePermissionStatus()
        // Automatically select each newly completed verified MP4 export for preview playback
        viewModelScope.launch {
            queueManager.queueJobs.collect { jobs ->
                val newestCompleted = jobs.lastOrNull {
                    it.status == SupremeExportStatus.COMPLETED &&
                        it.verifiedRealMp4 &&
                        !it.outputFilePath.isNullOrBlank()
                }
                if (newestCompleted != null && newestCompleted.request.jobId != lastAutoPreviewedJobId) {
                    lastAutoPreviewedJobId = newestCompleted.request.jobId
                    _previewMp4Path.value = newestCompleted.outputFilePath
                    _previewTitle.value = newestCompleted.request.outputFileName
                }
            }
        }
    }

    fun loadProjectContext(projectId: String) {
        viewModelScope.launch {
            queueManager.loadHistoryForProject(projectId)
            // Populate any verified local MP4 generated assets from this project
            val assets = try {
                database.generatedAssetDao().getAssetsByProject(projectId).first()
            } catch (_: Exception) {
                emptyList()
            }
            val verifiedVideoClips = assets
                .filter { it.mediaType.equals("VIDEO", ignoreCase = true) && it.assetUri.isNotBlank() }
                .mapIndexedNotNull { idx, asset ->
                    val rawUri = asset.assetUri.trim()
                    val isAccessible = rawUri.startsWith("content://", ignoreCase = true) ||
                        File(rawUri.removePrefix("file://")).let { it.exists() && it.length() > 0L }
                    if (isAccessible) {
                        val sceneNum = asset.sceneNumber?.takeIf { it > 0 } ?: (idx + 1)
                        SceneVideoClip(
                            clipId = asset.assetId,
                            sceneNumber = sceneNum,
                            title = asset.title.ifBlank { "Project Scene $sceneNum" },
                            sourceUriOrPath = rawUri,
                            durationMs = (asset.durationSeconds ?: 0) * 1000L,
                            isFromProjectScene = true
                        )
                    } else null
                }

            if (verifiedVideoClips.isNotEmpty() && _sceneClips.value.isEmpty()) {
                _sceneClips.value = verifiedVideoClips
            }

            // Also check for any existing verified completed MP4 in export history to preload Preview
            val latestCompleted = exportHistory.value.firstOrNull { entry ->
                val outPath = entry.outputFilePath
                entry.verifiedRealMp4 &&
                    !outPath.isNullOrBlank() &&
                    File(outPath).let { it.exists() && it.length() > 0L }
            }
            if (latestCompleted != null && _previewMp4Path.value == null) {
                _previewMp4Path.value = latestCompleted.outputFilePath
                _previewTitle.value = latestCompleted.outputFileName
            }
        }
    }

    fun selectResolution(resolution: ExportResolution) {
        _selectedResolution.value = resolution
    }

    fun selectFps(fps: Int) {
        _selectedFps.value = fps.coerceIn(24, 60)
    }

    fun setAutoSaveToGallery(enabled: Boolean) {
        _autoSaveToGallery.value = enabled
    }

    fun addSceneVideoUri(uri: Uri) {
        val displayName = resolveDisplayName(uri) ?: "Scene Clip ${_sceneClips.value.size + 1}.mp4"
        _sceneClips.update { list ->
            list + SceneVideoClip(
                sceneNumber = list.size + 1,
                title = displayName,
                sourceUriOrPath = uri.toString(),
                isFromProjectScene = false
            )
        }
    }

    fun moveSceneClipUp(clipId: String) {
        _sceneClips.update { list ->
            val idx = list.indexOfFirst { it.clipId == clipId }
            if (idx <= 0) return@update list
            list.toMutableList().apply {
                val item = removeAt(idx)
                add(idx - 1, item)
            }.mapIndexed { i, clip -> clip.copy(sceneNumber = i + 1) }
        }
    }

    fun removeSceneClip(clipId: String) {
        _sceneClips.update { list ->
            list.filterNot { it.clipId == clipId }
                .mapIndexed { i, clip -> clip.copy(sceneNumber = i + 1) }
        }
    }

    fun attachHindiDialogueUri(uri: Uri) {
        val label = resolveDisplayName(uri) ?: "Hindi_Dialogue_Track.wav"
        _hindiDialogueSync.update {
            it.copy(
                trackUriOrPath = uri.toString(),
                trackLabel = label,
                enabled = true
            )
        }
    }

    fun clearHindiDialogueTrack() {
        _hindiDialogueSync.update {
            it.copy(
                trackUriOrPath = null,
                trackLabel = "No Hindi dialogue audio attached"
            )
        }
    }

    fun updateHindiDialogueSync(
        enabled: Boolean = _hindiDialogueSync.value.enabled,
        volume: Float = _hindiDialogueSync.value.volume,
        offsetMs: Long = _hindiDialogueSync.value.syncOffsetMs
    ) {
        _hindiDialogueSync.update {
            it.copy(
                enabled = enabled,
                volume = volume.coerceIn(0f, 1.5f),
                syncOffsetMs = offsetMs.coerceIn(-5000L, 5000L)
            )
        }
    }

    fun attachBgmUri(uri: Uri) {
        val label = resolveDisplayName(uri) ?: "Background_Music_Score.mp3"
        _bgmSync.update {
            it.copy(
                trackUriOrPath = uri.toString(),
                trackLabel = label,
                enabled = true
            )
        }
    }

    fun clearBgmTrack() {
        _bgmSync.update {
            it.copy(
                trackUriOrPath = null,
                trackLabel = "No background music (BGM) attached"
            )
        }
    }

    fun updateBgmSync(
        enabled: Boolean = _bgmSync.value.enabled,
        volume: Float = _bgmSync.value.volume,
        offsetMs: Long = _bgmSync.value.syncOffsetMs,
        autoDucking: Boolean = _bgmSync.value.autoDucking
    ) {
        _bgmSync.update {
            it.copy(
                enabled = enabled,
                volume = volume.coerceIn(0f, 1.5f),
                syncOffsetMs = offsetMs.coerceIn(-5000L, 5000L),
                autoDucking = autoDucking
            )
        }
    }

    fun refreshStoragePermissionStatus() {
        _storagePermissionStatus.value = galleryExporter.checkStoragePermissionStatus()
    }

    fun refreshExternalProviders() {
        viewModelScope.launch {
            _externalProviders.value = externalVideoProvider.inspectAvailableProviders()
        }
    }

    fun enqueueMovieExport(
        projectId: String,
        projectTitle: String,
        includeTitleCard: Boolean = true,
        includeCensorCard: Boolean = true,
        includeSubtitles: Boolean = true,
        includeCredits: Boolean = true
    ): SupremeRenderJobState {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safeTitle = projectTitle.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "Bikash_Film" }
        val resolution = _selectedResolution.value
        val fileName = "${safeTitle}_${resolution.shortLabel}_$stamp.mp4"

        val request = SupremeExportRequest(
            projectId = projectId,
            projectTitle = projectTitle,
            outputFileName = fileName,
            resolution = resolution,
            fps = _selectedFps.value,
            bitrateBps = resolution.defaultBitrateBps,
            sceneClips = _sceneClips.value,
            hindiDialogueSync = _hindiDialogueSync.value,
            bgmSync = _bgmSync.value,
            includeTitleCard = includeTitleCard,
            includeCensorCard = includeCensorCard,
            includeSubtitles = includeSubtitles,
            includeCredits = includeCredits,
            autoSaveToGallery = _autoSaveToGallery.value
        )
        return queueManager.enqueueExport(request)
    }

    fun cancelExportJob(jobId: String) = queueManager.cancelJob(jobId)

    fun retryExportJob(jobId: String) {
        queueManager.retryJob(jobId)
    }

    fun moveQueuedJobUp(jobId: String) = queueManager.moveQueuedJobUp(jobId)

    fun removeJobFromQueue(jobId: String) = queueManager.removeJobFromQueue(jobId)

    fun saveJobToGallery(jobId: String) {
        viewModelScope.launch {
            queueManager.saveExportToGallery(jobId)
            refreshStoragePermissionStatus()
        }
    }

    fun selectPreviewMp4(filePath: String?, title: String) {
        if (!filePath.isNullOrBlank()) {
            _previewMp4Path.value = filePath
            _previewTitle.value = title
        }
    }

    fun generateErrorLogText(): String = queueManager.generateErrorLogReport()

    fun exportErrorLogToCacheFile(): File {
        val logDir = File(getApplication<Application>().cacheDir, "export_logs")
        return queueManager.writeErrorLogFile(logDir)
    }

    fun clearErrorLogs() = queueManager.clearErrorLogs()

    private fun resolveDisplayName(uri: Uri): String? {
        return try {
            getApplication<Application>().contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        } catch (_: Exception) {
            uri.lastPathSegment
        }
    }

    override fun onCleared() {
        queueManager.shutdown()
        super.onCleared()
    }
}
