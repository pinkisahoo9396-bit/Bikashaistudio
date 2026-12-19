package com.example.media.export17

import com.example.data.local.MovieExportRecordDao
import com.example.data.local.MovieExportRecordEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Persistence abstraction for Phase 17 export history so records survive app restarts via Room
 * while remaining trivially testable in pure JVM unit tests.
 */
interface ExportHistoryPersistence {
    suspend fun loadHistoryForProject(projectId: String): List<ExportHistoryEntry>
    suspend fun saveHistoryEntry(entry: ExportHistoryEntry)
}

/**
 * Room-backed implementation reusing the existing [MovieExportRecordDao] (`phase15_movie_exports`)
 * to preserve database schema stability with zero disruptive migrations.
 */
class RoomExportHistoryPersistence(
    private val dao: MovieExportRecordDao
) : ExportHistoryPersistence {

    override suspend fun loadHistoryForProject(projectId: String): List<ExportHistoryEntry> {
        return dao.getExportsDirect(projectId).map { entity ->
            val persistedGalleryUri = extractGalleryUri(entity.colorGradingPreset)
            ExportHistoryEntry(
                exportId = entity.exportId,
                projectId = entity.projectId,
                projectTitle = entity.outputFileName.substringBeforeLast('.'),
                outputFileName = entity.outputFileName,
                outputFilePath = entity.outputFilePath,
                resolutionLabel = entity.actualResolution.ifBlank { entity.requestedResolution },
                fps = entity.fps,
                status = entity.exportStatus,
                fileSizeBytes = entity.fileSizeBytes,
                verifiedRealMp4 = entity.verifiedRealMp4,
                durationMs = entity.durationMs,
                galleryUri = persistedGalleryUri,
                errorMessage = entity.blockerOrFailureReason,
                createdAtMs = entity.createdAt
            )
        }
    }

    override suspend fun saveHistoryEntry(entry: ExportHistoryEntry) {
        val presetMetadata = if (!entry.galleryUri.isNullOrBlank()) {
            "$BASE_PRESET_TAG$GALLERY_URI_PREFIX${entry.galleryUri}"
        } else {
            BASE_PRESET_TAG
        }
        dao.upsertExport(
            MovieExportRecordEntity(
                exportId = entry.exportId,
                projectId = entry.projectId,
                outputFileName = entry.outputFileName,
                outputFilePath = entry.outputFilePath,
                requestedResolution = entry.resolutionLabel,
                actualResolution = entry.resolutionLabel,
                fps = entry.fps,
                aspectRatio = "16:9",
                colorGradingPreset = presetMetadata,
                includeSubtitles = true,
                exportStatus = entry.status,
                progressPercent = if (entry.status == SupremeExportStatus.COMPLETED.name) 100 else 0,
                fileSizeBytes = entry.fileSizeBytes,
                verifiedRealMp4 = entry.verifiedRealMp4,
                durationMs = entry.durationMs,
                qcStatus = if (entry.verifiedRealMp4) "READY" else "BLOCKED",
                blockerOrFailureReason = entry.errorMessage,
                createdAt = entry.createdAtMs,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    companion object {
        private const val BASE_PRESET_TAG = "CINEMA_MASTER"
        private const val GALLERY_URI_PREFIX = "|gallery="

        fun extractGalleryUri(presetField: String?): String? {
            if (presetField.isNullOrBlank()) return null
            val idx = presetField.indexOf(GALLERY_URI_PREFIX)
            if (idx < 0) return null
            return presetField.substring(idx + GALLERY_URI_PREFIX.length).takeIf { it.isNotBlank() }
        }
    }
}

/**
 * Background rendering queue manager for Phase 17 – Supreme Export & Render Engine.
 *
 * Responsibilities:
 * - FIFO background render queue management (enqueue, reorder, cancel active/queued, retry failed/cancelled).
 * - Strict anti-simulation verification: ONLY transitions a job to [SupremeExportStatus.COMPLETED]
 *   after verifying the output MP4 file genuinely exists on disk and has > 0 bytes.
 * - Optional automatic or on-demand saving of verified MP4 exports to the Android Gallery.
 * - Export history tracking persisted via [ExportHistoryPersistence].
 * - Structured error log collection + downloadable diagnostic report export.
 */
class SupremeExportQueueManager(
    private val compositionExecutor: MovieCompositionExecutor,
    private val galleryExporter: GalleryExporter,
    private val outputDirectoryProvider: () -> File,
    private val historyPersistence: ExportHistoryPersistence? = null,
    private val externalVideoProvider: ExternalVideoGenerationProvider? = null,
    private val mp4Validator: (File) -> String? = { file ->
        if (!file.exists() || file.length() <= 0L) {
            "Verified MP4 file is missing or 0 bytes at ${file.absolutePath}."
        } else {
            null
        }
    },
    dispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val scope = CoroutineScope(dispatcher + SupervisorJob())
    private val workerMutex = Mutex()
    private var activeExecutionJob: Job? = null
    private var activeRunningJobId: String? = null
    private var queueProcessorJob: Job? = null

    private val _queueJobs = MutableStateFlow<List<SupremeRenderJobState>>(emptyList())
    val queueJobs: StateFlow<List<SupremeRenderJobState>> = _queueJobs.asStateFlow()

    private val _exportHistory = MutableStateFlow<List<ExportHistoryEntry>>(emptyList())
    val exportHistory: StateFlow<List<ExportHistoryEntry>> = _exportHistory.asStateFlow()

    private val _errorLogs = MutableStateFlow<List<ExportErrorLogEntry>>(emptyList())
    val errorLogs: StateFlow<List<ExportErrorLogEntry>> = _errorLogs.asStateFlow()

    private val _lastGalleryStatusMessage = MutableStateFlow<String?>(null)
    val lastGalleryStatusMessage: StateFlow<String?> = _lastGalleryStatusMessage.asStateFlow()

    suspend fun loadHistoryForProject(projectId: String) {
        val persisted = historyPersistence?.loadHistoryForProject(projectId).orEmpty()
        _exportHistory.value = persisted
    }

    /**
     * Enqueues a new movie export job into the FIFO background rendering queue.
     */
    fun enqueueExport(request: SupremeExportRequest): SupremeRenderJobState {
        val jobState = SupremeRenderJobState(
            request = request,
            status = SupremeExportStatus.QUEUED,
            progressPercent = 0,
            stageMessage = "Queued (${request.resolution.displayLabel}, ${request.fps} fps)"
        )
        _queueJobs.update { current -> current + jobState }
        triggerQueueProcessing()
        return jobState
    }

    /**
     * Cancels a queued job immediately, or aborts the currently rendering job.
     */
    fun cancelJob(jobId: String) {
        val existing = _queueJobs.value.find { it.request.jobId == jobId } ?: return
        if (existing.status.isTerminal) return

        if (activeRunningJobId == jobId) {
            activeExecutionJob?.cancel(CancellationException("Cancelled by user"))
        }

        updateJob(jobId) {
            it.copy(
                status = SupremeExportStatus.CANCELLED,
                stageMessage = "Render cancelled by user.",
                completedAtMs = System.currentTimeMillis(),
                errorCode = "USER_CANCELLED",
                errorMessage = "Export job was cancelled before completion."
            )
        }
        recordHistoryFromJob(jobId)
    }

    /**
     * Retries a FAILED or CANCELLED export job with incremented retry counter.
     */
    fun retryJob(jobId: String): SupremeRenderJobState? {
        val target = _queueJobs.value.find { it.request.jobId == jobId } ?: return null
        if (target.status != SupremeExportStatus.FAILED && target.status != SupremeExportStatus.CANCELLED) {
            return null
        }

        val updated = target.copy(
            status = SupremeExportStatus.QUEUED,
            progressPercent = 0,
            stageMessage = "Re-queued for retry #${target.retryCount + 1}...",
            errorCode = null,
            errorMessage = null,
            completedAtMs = null,
            verifiedRealMp4 = false,
            retryCount = target.retryCount + 1
        )
        _queueJobs.update { list -> list.map { if (it.request.jobId == jobId) updated else it } }
        triggerQueueProcessing()
        return updated
    }

    /**
     * Moves a QUEUED job one slot earlier in the queue.
     */
    fun moveQueuedJobUp(jobId: String) {
        _queueJobs.update { list ->
            val index = list.indexOfFirst { it.request.jobId == jobId }
            if (index <= 0) return@update list
            val target = list[index]
            val previous = list[index - 1]
            if (target.status != SupremeExportStatus.QUEUED || previous.status != SupremeExportStatus.QUEUED) {
                return@update list
            }
            list.toMutableList().apply {
                this[index - 1] = target
                this[index] = previous
            }
        }
    }

    /**
     * Removes a non-active job (QUEUED, COMPLETED, FAILED, or CANCELLED) from the queue list.
     */
    fun removeJobFromQueue(jobId: String) {
        _queueJobs.update { list ->
            list.filterNot { it.request.jobId == jobId && !it.status.isActive }
        }
    }

    /**
     * Saves a verified completed MP4 export to the Android Gallery via MediaStore.
     */
    suspend fun saveExportToGallery(jobId: String): GallerySaveResult {
        val job = _queueJobs.value.find { it.request.jobId == jobId }
        val filePath = job?.outputFilePath
            ?: _exportHistory.value.find { it.exportId == jobId }?.outputFilePath
        val displayName = job?.request?.outputFileName
            ?: _exportHistory.value.find { it.exportId == jobId }?.outputFileName
            ?: "Bikash_Cinema_Master.mp4"

        if (filePath.isNullOrBlank()) {
            val fail = GallerySaveResult.Failed(
                errorCode = "NO_VERIFIED_MP4_PATH",
                message = "No completed MP4 file path found for job $jobId."
            )
            appendErrorLog(
                jobId = jobId,
                projectTitle = job?.request?.projectTitle ?: displayName,
                resolutionLabel = job?.request?.resolution?.displayLabel ?: "Unknown",
                stage = "SAVING_TO_GALLERY",
                errorCode = fail.errorCode,
                message = fail.message
            )
            _lastGalleryStatusMessage.value = fail.message
            return fail
        }

        val mp4File = File(filePath)
        val result = galleryExporter.saveMp4ToGallery(mp4File, displayName)
        when (result) {
            is GallerySaveResult.Saved -> {
                _lastGalleryStatusMessage.value = "Saved to Android Gallery: ${result.relativeLocation}"
                if (job != null) {
                    updateJob(jobId) {
                        it.copy(
                            galleryUri = result.contentUri,
                            gallerySaved = true,
                            stageMessage = "Saved to Android Gallery (${result.relativeLocation})"
                        )
                    }
                }
                _exportHistory.update { history ->
                    history.map { entry ->
                        if (entry.exportId == jobId) entry.copy(galleryUri = result.contentUri) else entry
                    }
                }
                val updatedHistoryEntry = _exportHistory.value.find { it.exportId == jobId }
                if (updatedHistoryEntry != null) {
                    try {
                        historyPersistence?.saveHistoryEntry(updatedHistoryEntry)
                    } catch (_: Exception) {
                        // Keep in-memory gallery URI updated even if DB write fails
                    }
                }
            }
            is GallerySaveResult.PermissionRequired -> {
                _lastGalleryStatusMessage.value = result.message
                appendErrorLog(
                    jobId = jobId,
                    projectTitle = job?.request?.projectTitle ?: displayName,
                    resolutionLabel = job?.request?.resolution?.displayLabel ?: "Unknown",
                    stage = "STORAGE_PERMISSION",
                    errorCode = "STORAGE_PERMISSION_REQUIRED",
                    message = result.message
                )
            }
            is GallerySaveResult.Failed -> {
                _lastGalleryStatusMessage.value = result.message
                appendErrorLog(
                    jobId = jobId,
                    projectTitle = job?.request?.projectTitle ?: displayName,
                    resolutionLabel = job?.request?.resolution?.displayLabel ?: "Unknown",
                    stage = "SAVING_TO_GALLERY",
                    errorCode = result.errorCode,
                    message = result.message
                )
            }
        }
        return result
    }

    fun clearErrorLogs() {
        _errorLogs.value = emptyList()
    }

    /**
     * Generates a structured plain-text diagnostic report suitable for downloading,
     * saving via Android Storage Access Framework, or sharing.
     */
    fun generateErrorLogReport(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("====================================================")
        sb.appendLine("BIKASH AI STUDIO - PHASE 17 EXPORT & RENDER ERROR LOGS")
        sb.appendLine("Generated: ${formatter.format(Date())}")
        sb.appendLine("Total Error Entries: ${_errorLogs.value.size}")
        sb.appendLine("====================================================")
        if (_errorLogs.value.isEmpty()) {
            sb.appendLine("No export or rendering errors recorded in this session.")
        } else {
            _errorLogs.value.forEachIndexed { idx, entry ->
                sb.appendLine()
                sb.appendLine("[#${idx + 1}] ${formatter.format(Date(entry.timestampMs))}")
                sb.appendLine("Job ID     : ${entry.jobId}")
                sb.appendLine("Project    : ${entry.projectTitle}")
                sb.appendLine("Resolution : ${entry.resolutionLabel}")
                sb.appendLine("Stage      : ${entry.stage}")
                sb.appendLine("Error Code : ${entry.errorCode}")
                sb.appendLine("Message    : ${entry.message}")
                if (!entry.technicalDetails.isNullOrBlank()) {
                    sb.appendLine("Details    : ${entry.technicalDetails}")
                }
            }
        }
        return sb.toString()
    }

    /**
     * Writes the current diagnostic error log report to a local `.log` file for sharing/download.
     */
    fun writeErrorLogFile(directory: File): File {
        directory.mkdirs()
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outFile = File(directory, "bikash_export_error_log_$stamp.log")
        outFile.writeText(generateErrorLogReport(), Charsets.UTF_8)
        return outFile
    }

    fun shutdown() {
        activeExecutionJob?.cancel()
        queueProcessorJob?.cancel()
        scope.cancel()
    }

    private fun triggerQueueProcessing() {
        queueProcessorJob = scope.launch {
            workerMutex.withLock {
                while (true) {
                    val nextJob = _queueJobs.value.firstOrNull { it.status == SupremeExportStatus.QUEUED }
                        ?: break
                    processSingleJob(nextJob)
                }
            }
        }
    }

    private suspend fun processSingleJob(jobState: SupremeRenderJobState) {
        val jobId = jobState.request.jobId
        val attemptNumber = jobState.retryCount
        val req = jobState.request

        activeRunningJobId = jobId
        updateJob(jobId) {
            it.copy(
                status = SupremeExportStatus.PREPARING,
                progressPercent = 0,
                startedAtMs = System.currentTimeMillis(),
                stageMessage = "Initializing Phase 17 export pipeline (${req.resolution.displayLabel})..."
            )
        }

        // If external cloud video provider was explicitly requested, inspect honesty gate first
        val externalProviderId = req.externalVideoProviderId
        if (!externalProviderId.isNullOrBlank() && externalVideoProvider != null) {
            val cloudResult = externalVideoProvider.requestCloudVideoGeneration(
                ExternalVideoGenerationRequest(
                    jobId = jobId,
                    providerId = externalProviderId,
                    projectTitle = req.projectTitle,
                    promptSummary = "Movie export ${req.resolution.displayLabel}",
                    resolution = req.resolution,
                    fps = req.fps,
                    sceneCount = req.sceneClips.size
                )
            )
            when (cloudResult) {
                is ExternalVideoGenerationResult.NotConfigured -> {
                    markJobFailed(
                        jobId = jobId,
                        stage = "EXTERNAL_VIDEO_PROVIDER",
                        errorCode = "API_NOT_CONFIGURED",
                        message = cloudResult.reason
                    )
                    activeRunningJobId = null
                    return
                }
                is ExternalVideoGenerationResult.Failed -> {
                    markJobFailed(
                        jobId = jobId,
                        stage = "EXTERNAL_VIDEO_PROVIDER",
                        errorCode = cloudResult.errorCode,
                        message = cloudResult.reason
                    )
                    activeRunningJobId = null
                    return
                }
                is ExternalVideoGenerationResult.Completed -> {
                    // Proceed to local verification below if a local MP4 was downloaded
                }
            }
        }

        val executionJob = scope.launch {
            try {
                val result = compositionExecutor.executeExport(
                    request = req,
                    outputDirectory = outputDirectoryProvider(),
                    onProgress = { progressUpdate ->
                        updateJob(jobId) { current ->
                            if (current.status == SupremeExportStatus.CANCELLED) current
                            else current.copy(
                                status = progressUpdate.status,
                                progressPercent = progressUpdate.progressPercent.coerceIn(0, 99),
                                stageMessage = progressUpdate.stageMessage
                            )
                        }
                    }
                )

                when (result) {
                    is CompositionExecutionResult.Cancelled -> {
                        updateJob(jobId) {
                            it.copy(
                                status = SupremeExportStatus.CANCELLED,
                                stageMessage = result.reason,
                                completedAtMs = System.currentTimeMillis(),
                                errorCode = "USER_CANCELLED",
                                errorMessage = result.reason
                            )
                        }
                        recordHistoryFromJob(jobId)
                    }

                    is CompositionExecutionResult.Failure -> {
                        markJobFailed(
                            jobId = jobId,
                            stage = _queueJobs.value.find { it.request.jobId == jobId }?.status?.name ?: "ENCODING_MP4",
                            errorCode = result.errorCode,
                            message = result.message,
                            technicalDetails = result.technicalDetails
                        )
                    }

                    is CompositionExecutionResult.Success -> {
                        // CRITICAL ANTI-SIMULATION GUARD:
                        // Independently verify the MP4 file exists and is non-empty before EVER marking COMPLETED.
                        updateJob(jobId) {
                            it.copy(
                                status = SupremeExportStatus.VERIFYING_MP4,
                                progressPercent = 99,
                                stageMessage = "Verifying generated MP4 container integrity..."
                            )
                        }

                        val validationFailure = mp4Validator(result.outputFile)
                        if (validationFailure != null || !result.outputFile.exists() || result.outputFile.length() <= 0L) {
                            markJobFailed(
                                jobId = jobId,
                                stage = "VERIFYING_MP4",
                                errorCode = "MP4_INTEGRITY_FAILED",
                                message = validationFailure ?: "MP4 file verification failed: file is missing or 0 bytes.",
                                technicalDetails = "Expected file: ${result.outputFile.absolutePath}"
                            )
                            return@launch
                        }

                        var galleryUri: String? = null
                        var gallerySaved = false
                        var finalStageMessage = "Verified MP4 ready (${formatSizeMb(result.outputFile.length())})"

                        if (req.autoSaveToGallery) {
                            updateJob(jobId) {
                                it.copy(
                                    status = SupremeExportStatus.SAVING_TO_GALLERY,
                                    progressPercent = 99,
                                    stageMessage = "Saving verified MP4 to Android Gallery..."
                                )
                            }
                            when (val galleryRes = galleryExporter.saveMp4ToGallery(result.outputFile, req.outputFileName)) {
                                is GallerySaveResult.Saved -> {
                                    galleryUri = galleryRes.contentUri
                                    gallerySaved = true
                                    finalStageMessage = "Completed & saved to Android Gallery (${galleryRes.relativeLocation})"
                                    _lastGalleryStatusMessage.value = finalStageMessage
                                }
                                is GallerySaveResult.PermissionRequired -> {
                                    finalStageMessage = "MP4 completed locally (Gallery save paused: storage permission required)"
                                    _lastGalleryStatusMessage.value = galleryRes.message
                                    appendErrorLog(
                                        jobId = jobId,
                                        projectTitle = req.projectTitle,
                                        resolutionLabel = req.resolution.displayLabel,
                                        stage = "SAVING_TO_GALLERY",
                                        errorCode = "STORAGE_PERMISSION_REQUIRED",
                                        message = galleryRes.message
                                    )
                                }
                                is GallerySaveResult.Failed -> {
                                    finalStageMessage = "MP4 completed locally (Gallery save failed: ${galleryRes.message})"
                                    _lastGalleryStatusMessage.value = galleryRes.message
                                    appendErrorLog(
                                        jobId = jobId,
                                        projectTitle = req.projectTitle,
                                        resolutionLabel = req.resolution.displayLabel,
                                        stage = "SAVING_TO_GALLERY",
                                        errorCode = galleryRes.errorCode,
                                        message = galleryRes.message
                                    )
                                }
                            }
                        }

                        updateJob(jobId) {
                            it.copy(
                                status = SupremeExportStatus.COMPLETED,
                                progressPercent = 100,
                                stageMessage = finalStageMessage,
                                outputFilePath = result.outputFile.absolutePath,
                                outputFileSizeBytes = result.outputFile.length(),
                                durationMs = result.durationMs,
                                verifiedRealMp4 = true,
                                galleryUri = galleryUri,
                                gallerySaved = gallerySaved,
                                engineUsed = result.engineUsed,
                                errorCode = null,
                                errorMessage = null,
                                completedAtMs = System.currentTimeMillis()
                            )
                        }
                        recordHistoryFromJob(jobId)
                    }
                }
            } catch (_: CancellationException) {
                val stillSameAttempt = _queueJobs.value.find { it.request.jobId == jobId }?.retryCount == attemptNumber
                if (stillSameAttempt) {
                    updateJob(jobId) {
                        if (it.retryCount != attemptNumber) it
                        else it.copy(
                            status = SupremeExportStatus.CANCELLED,
                            stageMessage = "Render cancelled by user.",
                            completedAtMs = System.currentTimeMillis(),
                            errorCode = "USER_CANCELLED",
                            errorMessage = "Export job was cancelled before completion."
                        )
                    }
                    recordHistoryFromJob(jobId)
                }
            } catch (t: Throwable) {
                markJobFailed(
                    jobId = jobId,
                    stage = "PIPELINE_EXCEPTION",
                    errorCode = t::class.java.simpleName.uppercase(Locale.US),
                    message = t.localizedMessage ?: "Unexpected rendering error occurred.",
                    technicalDetails = t.stackTraceToString().take(800)
                )
            }
        }

        activeExecutionJob = executionJob
        executionJob.join()
        activeExecutionJob = null
        activeRunningJobId = null
    }

    private fun markJobFailed(
        jobId: String,
        stage: String,
        errorCode: String,
        message: String,
        technicalDetails: String? = null
    ) {
        val currentJob = _queueJobs.value.find { it.request.jobId == jobId }
        updateJob(jobId) {
            it.copy(
                status = SupremeExportStatus.FAILED,
                verifiedRealMp4 = false,
                stageMessage = "Failed: $message",
                errorCode = errorCode,
                errorMessage = message,
                completedAtMs = System.currentTimeMillis()
            )
        }
        appendErrorLog(
            jobId = jobId,
            projectTitle = currentJob?.request?.projectTitle ?: "Unknown Project",
            resolutionLabel = currentJob?.request?.resolution?.displayLabel ?: "Unknown",
            stage = stage,
            errorCode = errorCode,
            message = message,
            technicalDetails = technicalDetails
        )
        recordHistoryFromJob(jobId)
    }

    private fun appendErrorLog(
        jobId: String,
        projectTitle: String,
        resolutionLabel: String,
        stage: String,
        errorCode: String,
        message: String,
        technicalDetails: String? = null
    ) {
        val entry = ExportErrorLogEntry(
            jobId = jobId,
            projectTitle = projectTitle,
            resolutionLabel = resolutionLabel,
            stage = stage,
            errorCode = errorCode,
            message = message,
            technicalDetails = technicalDetails
        )
        _errorLogs.update { listOf(entry) + it }
    }

    private fun recordHistoryFromJob(jobId: String) {
        val job = _queueJobs.value.find { it.request.jobId == jobId } ?: return
        val historyItem = ExportHistoryEntry(
            exportId = job.request.jobId,
            projectId = job.request.projectId,
            projectTitle = job.request.projectTitle,
            outputFileName = job.request.outputFileName,
            outputFilePath = job.outputFilePath,
            resolutionLabel = job.request.resolution.displayLabel,
            fps = job.request.fps,
            status = job.status.name,
            fileSizeBytes = job.outputFileSizeBytes,
            verifiedRealMp4 = job.verifiedRealMp4,
            durationMs = job.durationMs,
            galleryUri = job.galleryUri,
            errorMessage = job.errorMessage,
            createdAtMs = job.completedAtMs ?: System.currentTimeMillis()
        )
        _exportHistory.update { existing ->
            listOf(historyItem) + existing.filterNot { it.exportId == historyItem.exportId }
        }
        scope.launch {
            try {
                historyPersistence?.saveHistoryEntry(historyItem)
            } catch (_: Exception) {
                // Keep in-memory history intact even if local DB write fails
            }
        }
    }

    private fun updateJob(jobId: String, transform: (SupremeRenderJobState) -> SupremeRenderJobState) {
        _queueJobs.update { list ->
            list.map { if (it.request.jobId == jobId) transform(it) else it }
        }
    }

    private fun formatSizeMb(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.2f MB", mb)
    }
}
