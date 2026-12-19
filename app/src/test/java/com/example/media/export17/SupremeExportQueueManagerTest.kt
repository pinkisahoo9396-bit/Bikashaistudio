package com.example.media.export17

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalCoroutinesApi::class)
class SupremeExportQueueManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var outputDir: File
    private val managersToClose = mutableListOf<SupremeExportQueueManager>()

    @Before
    fun setUp() {
        outputDir = tempFolder.newFolder("phase17_exports")
    }

    @After
    fun tearDown() {
        managersToClose.forEach { it.shutdown() }
        managersToClose.clear()
    }

    private fun createValidMp4File(dir: File, fileName: String): File {
        val file = File(dir, fileName)
        // Valid ISO-BMFF 'ftyp' (24 bytes) + 'mdat' (2056 bytes) + 'moov' (16 bytes) container
        val ftypBox = byteArrayOf(
            0x00, 0x00, 0x00, 0x18,
            'f'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(), 'p'.code.toByte(),
            'm'.code.toByte(), 'p'.code.toByte(), '4'.code.toByte(), '2'.code.toByte(),
            0x00, 0x00, 0x00, 0x00,
            'm'.code.toByte(), 'p'.code.toByte(), '4'.code.toByte(), '2'.code.toByte(),
            'i'.code.toByte(), 's'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte()
        )
        val mdatPayload = ByteArray(2048) { 0x11 }
        val mdatSize = mdatPayload.size + 8
        val mdatHeader = byteArrayOf(
            ((mdatSize ushr 24) and 0xFF).toByte(),
            ((mdatSize ushr 16) and 0xFF).toByte(),
            ((mdatSize ushr 8) and 0xFF).toByte(),
            (mdatSize and 0xFF).toByte(),
            'm'.code.toByte(), 'd'.code.toByte(), 'a'.code.toByte(), 't'.code.toByte()
        )
        val moovBox = byteArrayOf(
            0x00, 0x00, 0x00, 0x10,
            'm'.code.toByte(), 'o'.code.toByte(), 'o'.code.toByte(), 'v'.code.toByte(),
            0x00, 0x00, 0x00, 0x08,
            'm'.code.toByte(), 'v'.code.toByte(), 'h'.code.toByte(), 'd'.code.toByte()
        )
        file.writeBytes(ftypBox + mdatHeader + mdatPayload + moovBox)
        return file
    }

    private fun fakeGalleryExporter(
        granted: Boolean = true
    ): GalleryExporter = object : GalleryExporter {
        override fun checkStoragePermissionStatus(): StoragePermissionStatus {
            return StoragePermissionStatus(
                sdkInt = if (granted) 34 else 28,
                usesScopedMediaStore = granted,
                isLegacyPermissionRequired = !granted,
                isGranted = granted,
                statusTitle = if (granted) "Scoped MediaStore Ready" else "Permission Required",
                statusDetail = "Test status"
            )
        }

        override suspend fun saveMp4ToGallery(sourceMp4File: File, displayName: String): GallerySaveResult {
            if (!granted) {
                return GallerySaveResult.PermissionRequired("WRITE_EXTERNAL_STORAGE required on API 28")
            }
            if (!sourceMp4File.exists() || sourceMp4File.length() <= 0L) {
                return GallerySaveResult.Failed("EMPTY_FILE", "File does not exist")
            }
            return GallerySaveResult.Saved(
                contentUri = "content://media/external/video/media/901",
                displayName = displayName,
                relativeLocation = "Movies/BikashAIStudio/$displayName"
            )
        }
    }

    @Test
    fun exportResolutions_support720p_1080p_and4K_withAccurateDimensions() {
        assertEquals(1280, ExportResolution.HD_720P.width)
        assertEquals(720, ExportResolution.HD_720P.height)
        assertEquals(1920, ExportResolution.FHD_1080P.width)
        assertEquals(1080, ExportResolution.FHD_1080P.height)
        assertEquals(3840, ExportResolution.UHD_4K.width)
        assertEquals(2160, ExportResolution.UHD_4K.height)

        assertEquals(ExportResolution.HD_720P, ExportResolution.fromLabel("720p HD"))
        assertEquals(ExportResolution.FHD_1080P, ExportResolution.fromLabel("1080p Full HD"))
        assertEquals(ExportResolution.UHD_4K, ExportResolution.fromLabel("4K Ultra HD"))
    }

    @Test
    fun syncedGainAudioProcessor_computesExactOffsetFramesAndBgmDucking() {
        assertEquals(24_000L, SyncedGainAudioProcessor.computeOffsetFrames(48_000, 500L))
        assertEquals(-12_000L, SyncedGainAudioProcessor.computeOffsetFrames(48_000, -250L))
        assertEquals(0L, SyncedGainAudioProcessor.computeOffsetFrames(48_000, 0L))

        val bgm = AudioSyncConfig(volume = 0.8f, autoDucking = true, enabled = true)
        val ducked = SyncedGainAudioProcessor.computeEffectiveBgmGain(bgm, hasHindiDialogue = true)
        val unducked = SyncedGainAudioProcessor.computeEffectiveBgmGain(bgm, hasHindiDialogue = false)
        assertTrue("BGM should duck when Hindi dialogue is active", ducked < unducked)
        assertEquals(0.8f, unducked, 0.001f)
    }

    @Test
    fun mp4IntegrityVerifier_rejectsMissingEmptyAndNonMp4Files_andAcceptsFtypMp4() {
        val missing = File(outputDir, "missing.mp4")
        assertNotNull(Media3MovieComposer.verifyGeneratedMp4File(missing))

        val empty = File(outputDir, "empty.mp4").apply { createNewFile() }
        assertNotNull(Media3MovieComposer.verifyGeneratedMp4File(empty))

        val fakeText = File(outputDir, "fake.mp4").apply { writeText("NOT A REAL MP4 VIDEO FILE") }
        val nonMp4Err = Media3MovieComposer.verifyGeneratedMp4File(fakeText)
        assertNotNull(nonMp4Err)
        assertTrue(nonMp4Err!!.contains("ftyp"))

        val validMp4 = createValidMp4File(outputDir, "real_master.mp4")
        assertEquals(null, Media3MovieComposer.verifyGeneratedMp4File(validMp4))
    }

    @Test
    fun queueManager_strictAntiFakeRule_refusesCompletedWhenOutputFileIsMissingOrEmpty() = runBlocking {
        val fakeBadExecutor = object : MovieCompositionExecutor {
            override suspend fun executeExport(
                request: SupremeExportRequest,
                outputDirectory: File,
                onProgress: (CompositionProgressUpdate) -> Unit
            ): CompositionExecutionResult {
                // Attempt to return Success with an empty 0-byte file
                val emptyFile = File(outputDirectory, "zero_byte.mp4").apply { writeBytes(ByteArray(0)) }
                return CompositionExecutionResult.Success(
                    outputFile = emptyFile,
                    fileSizeBytes = 0L,
                    durationMs = 0L,
                    engineUsed = "TestExecutor"
                )
            }
        }

        val manager = SupremeExportQueueManager(
            compositionExecutor = fakeBadExecutor,
            galleryExporter = fakeGalleryExporter(),
            outputDirectoryProvider = { outputDir },
            mp4Validator = { file -> Media3MovieComposer.verifyGeneratedMp4File(file) }
        ).also { managersToClose.add(it) }

        val job = manager.enqueueExport(
            SupremeExportRequest(
                projectId = "proj-1",
                projectTitle = "Mayaavi",
                outputFileName = "zero_byte.mp4",
                resolution = ExportResolution.FHD_1080P
            )
        )

        waitUntilTerminal(manager, job.request.jobId)

        val finalState = manager.queueJobs.value.first { it.request.jobId == job.request.jobId }
        assertEquals(SupremeExportStatus.FAILED, finalState.status)
        assertFalse(finalState.verifiedRealMp4)
        assertEquals("MP4_INTEGRITY_FAILED", finalState.errorCode)
        assertTrue(manager.errorLogs.value.isNotEmpty())
    }

    @Test
    fun queueManager_completesVerifiedMp4_savesToGallery_andPersistsHistory() = runBlocking {
        val persistedEntries = CopyOnWriteArrayList<ExportHistoryEntry>()
        val capturedRequest = CompletableDeferred<SupremeExportRequest>()

        val persistence = object : ExportHistoryPersistence {
            override suspend fun loadHistoryForProject(projectId: String): List<ExportHistoryEntry> =
                persistedEntries.filter { it.projectId == projectId }

            override suspend fun saveHistoryEntry(entry: ExportHistoryEntry) {
                persistedEntries.add(entry)
            }
        }

        val realFileExecutor = object : MovieCompositionExecutor {
            override suspend fun executeExport(
                request: SupremeExportRequest,
                outputDirectory: File,
                onProgress: (CompositionProgressUpdate) -> Unit
            ): CompositionExecutionResult {
                capturedRequest.complete(request)
                onProgress(CompositionProgressUpdate(SupremeExportStatus.MERGING_SCENES, 35, "Merging 2 scenes"))
                onProgress(CompositionProgressUpdate(SupremeExportStatus.SYNCING_AUDIO, 70, "Syncing Hindi & BGM"))
                val validFile = createValidMp4File(outputDirectory, request.outputFileName)
                return CompositionExecutionResult.Success(
                    outputFile = validFile,
                    fileSizeBytes = validFile.length(),
                    durationMs = 12_000L,
                    engineUsed = "Media3 Transformer (4K)"
                )
            }
        }

        val manager = SupremeExportQueueManager(
            compositionExecutor = realFileExecutor,
            galleryExporter = fakeGalleryExporter(granted = true),
            outputDirectoryProvider = { outputDir },
            historyPersistence = persistence,
            mp4Validator = { file -> Media3MovieComposer.verifyGeneratedMp4File(file) }
        ).also { managersToClose.add(it) }

        val request = SupremeExportRequest(
            projectId = "proj-mayaavi",
            projectTitle = "Mayaavi Ep 1",
            outputFileName = "Mayaavi_4K.mp4",
            resolution = ExportResolution.UHD_4K,
            fps = 30,
            sceneClips = listOf(
                SceneVideoClip(sceneNumber = 1, title = "Scene 1", sourceUriOrPath = "/tmp/s1.mp4"),
                SceneVideoClip(sceneNumber = 2, title = "Scene 2", sourceUriOrPath = "/tmp/s2.mp4")
            ),
            hindiDialogueSync = AudioSyncConfig(
                trackUriOrPath = "/tmp/hindi_dialogue.wav",
                trackLabel = "Hindi_Dialogue.wav",
                languageCode = "hi-IN",
                syncOffsetMs = 250L,
                volume = 1.1f,
                enabled = true
            ),
            bgmSync = AudioSyncConfig(
                trackUriOrPath = "/tmp/bgm_score.mp3",
                trackLabel = "Epic_Score.mp3",
                syncOffsetMs = 0L,
                volume = 0.4f,
                autoDucking = true,
                enabled = true
            ),
            autoSaveToGallery = true
        )

        val enqueued = manager.enqueueExport(request)
        waitUntilTerminal(manager, enqueued.request.jobId)

        val completed = manager.queueJobs.value.first { it.request.jobId == enqueued.request.jobId }
        assertEquals(SupremeExportStatus.COMPLETED, completed.status)
        assertEquals(100, completed.progressPercent)
        assertTrue(completed.verifiedRealMp4)
        assertTrue(completed.gallerySaved)
        assertEquals("content://media/external/video/media/901", completed.galleryUri)
        assertTrue(completed.outputFileSizeBytes > 0L)

        val receivedReq = capturedRequest.await()
        assertEquals(2, receivedReq.sceneClips.size)
        assertEquals(250L, receivedReq.hindiDialogueSync.syncOffsetMs)
        assertEquals("hi-IN", receivedReq.hindiDialogueSync.languageCode)
        assertTrue(receivedReq.bgmSync.autoDucking)

        // Wait briefly for async history persistence
        withTimeout(2000L) {
            while (persistedEntries.isEmpty()) delay(20L)
        }
        assertEquals(1, persistedEntries.size)
        assertEquals("COMPLETED", persistedEntries.first().status)
    }

    @Test
    fun queueManager_supportsCancelRunningJob_andRetryToCompletion() = runBlocking {
        val attempts = AtomicInteger(0)
        val startedFirstAttempt = CompletableDeferred<Unit>()

        val cancellableExecutor = object : MovieCompositionExecutor {
            override suspend fun executeExport(
                request: SupremeExportRequest,
                outputDirectory: File,
                onProgress: (CompositionProgressUpdate) -> Unit
            ): CompositionExecutionResult {
                val attempt = attempts.incrementAndGet()
                if (attempt == 1) {
                    onProgress(CompositionProgressUpdate(SupremeExportStatus.ENCODING_MP4, 25, "Encoding frame 25"))
                    startedFirstAttempt.complete(Unit)
                    delay(10_000L) // Will be cancelled by test
                }
                val file = createValidMp4File(outputDirectory, request.outputFileName)
                return CompositionExecutionResult.Success(
                    outputFile = file,
                    fileSizeBytes = file.length(),
                    durationMs = 5_000L,
                    engineUsed = "Media3 Transformer"
                )
            }
        }

        val manager = SupremeExportQueueManager(
            compositionExecutor = cancellableExecutor,
            galleryExporter = fakeGalleryExporter(),
            outputDirectoryProvider = { outputDir },
            mp4Validator = { file -> Media3MovieComposer.verifyGeneratedMp4File(file) }
        ).also { managersToClose.add(it) }

        val job = manager.enqueueExport(
            SupremeExportRequest(
                projectId = "proj-cancel",
                projectTitle = "Cancel Retry Film",
                outputFileName = "cancel_retry.mp4",
                resolution = ExportResolution.HD_720P
            )
        )

        withTimeout(3000L) { startedFirstAttempt.await() }
        manager.cancelJob(job.request.jobId)
        waitUntilTerminal(manager, job.request.jobId)

        val cancelledState = manager.queueJobs.value.first { it.request.jobId == job.request.jobId }
        assertEquals(SupremeExportStatus.CANCELLED, cancelledState.status)
        assertFalse(cancelledState.verifiedRealMp4)

        // Now retry the cancelled job and verify it succeeds
        val retried = manager.retryJob(job.request.jobId)
        assertNotNull(retried)
        assertEquals(1, retried!!.retryCount)

        waitUntilTerminal(manager, job.request.jobId)
        val completedState = manager.queueJobs.value.first { it.request.jobId == job.request.jobId }
        assertEquals(SupremeExportStatus.COMPLETED, completedState.status)
        assertTrue(completedState.verifiedRealMp4)
        assertEquals(1, completedState.retryCount)
    }

    @Test
    fun queueManager_handlesMissingExternalCloudApi_andGeneratesDownloadableErrorLogFile() = runBlocking {
        val unconfiguredCloudProvider = object : ExternalVideoGenerationProvider {
            override suspend fun inspectAvailableProviders(): List<ExternalVideoProviderDescriptor> = emptyList()
            override suspend fun requestCloudVideoGeneration(
                request: ExternalVideoGenerationRequest
            ): ExternalVideoGenerationResult {
                return ExternalVideoGenerationResult.NotConfigured(
                    providerId = request.providerId,
                    reason = "API NOT CONFIGURED for ${request.providerId}"
                )
            }
        }

        val dummyExecutor = object : MovieCompositionExecutor {
            override suspend fun executeExport(
                request: SupremeExportRequest,
                outputDirectory: File,
                onProgress: (CompositionProgressUpdate) -> Unit
            ): CompositionExecutionResult = CompositionExecutionResult.Failure("SHOULD_NOT_RUN", "Unexpected")
        }

        val manager = SupremeExportQueueManager(
            compositionExecutor = dummyExecutor,
            galleryExporter = fakeGalleryExporter(granted = false),
            outputDirectoryProvider = { outputDir },
            externalVideoProvider = unconfiguredCloudProvider
        ).also { managersToClose.add(it) }

        val job = manager.enqueueExport(
            SupremeExportRequest(
                projectId = "proj-cloud",
                projectTitle = "Cloud Test",
                outputFileName = "cloud_test.mp4",
                resolution = ExportResolution.UHD_4K,
                externalVideoProviderId = "google-veo"
            )
        )

        waitUntilTerminal(manager, job.request.jobId)

        val failed = manager.queueJobs.value.first { it.request.jobId == job.request.jobId }
        assertEquals(SupremeExportStatus.FAILED, failed.status)
        assertEquals("API_NOT_CONFIGURED", failed.errorCode)
        assertEquals(1, manager.errorLogs.value.size)

        val reportText = manager.generateErrorLogReport()
        assertTrue(reportText.contains("API_NOT_CONFIGURED"))
        assertTrue(reportText.contains("Cloud Test"))

        val exportedLogFile = manager.writeErrorLogFile(outputDir)
        assertTrue(exportedLogFile.exists())
        assertTrue(exportedLogFile.readText().contains("google-veo"))
    }

    private suspend fun waitUntilTerminal(manager: SupremeExportQueueManager, jobId: String) {
        withTimeout(5000L) {
            while (true) {
                val state = manager.queueJobs.value.find { it.request.jobId == jobId }
                if (state != null && state.status.isTerminal) break
                delay(25L)
            }
        }
    }
}
