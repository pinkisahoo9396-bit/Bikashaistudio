package com.example.moviehouse23

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.empire41.Phase41EmpireOsEngine
import com.example.media.export17.CompositionExecutionResult
import com.example.media.export17.CompositionProgressUpdate
import com.example.media.export17.GalleryExporter
import com.example.media.export17.GallerySaveResult
import com.example.media.export17.MovieCompositionExecutor
import com.example.media.export17.StoragePermissionStatus
import com.example.media.export17.SupremeExportRequest
import com.example.ott40.PaAbXstreemOttEngine
import com.example.supremeceo42.Phase42SupremeAiCeoEngine
import com.example.supremeceo42.Phase42SupremeAiCeoViewModel
import com.example.tier2.Tier2CloudWorkerClient
import com.example.tier2.Tier2DeploymentStage
import com.example.tier2.Tier2FirestoreJobQueueRepository
import com.example.tier2.Tier2JobStatus
import com.example.tier2.Tier2TaskType
import com.example.ui.screens.Phase42SupremeAiCeoScreen
import com.example.ui.theme.DarkCinematicTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MovieHouse23ProductionEngineTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var manager: AutonomousProductionManager
    private var testDb: CinemaAppDatabase? = null
    private var testViewModelStore: ViewModelStore? = null

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        File(context.filesDir, "movie_house_23_projects").deleteRecursively()
        File(context.filesDir, "movie_house_23_history.json").delete()
        File(context.filesDir, "tier2_cloud_jobs_store.json").delete()
        manager = AutonomousProductionManager(context)
    }

    @After
    fun tearDown() {
        testViewModelStore?.clear()
        testViewModelStore = null
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        testDb?.close()
        testDb = null
    }

    @Test
    fun oneClickMasterCommand_executesAll19Steps_coordinatesAll27Departments_producesRealWavAndSrt_andNeverFabricatesMp4() {
        val memory = manager.createCompleteCinematicMovie(
            conceptPrompt = "अड्या: सूर्योदय की पुकार (Adya: Call of Dawn)",
            projectId = "adya_master_01"
        )

        // PART 2: All 27 Specialist Production Department Agents synchronized on shared memory
        assertEquals(27, ProductionDepartmentId.entries.size)
        assertEquals(27, memory.departmentAssignments.size)

        // PART 3: All 19 Master Command Steps executed in exact dependency order
        assertEquals(19, memory.stepExecutions.size)
        assertEquals((1..19).toList(), memory.stepExecutions.map { it.step.stepNumber })

        // Verify genuine 3.0s 44.1kHz PCM16 WAV (264,644 bytes) synthesized & RIFF/WAVE validated at Step 10
        val musicStep = memory.stepExecutions.first { it.step == MasterMovieStep.MUSIC_AND_SFX }
        assertEquals(Tier2DeploymentStage.TESTED, musicStep.status)
        assertEquals(264_644L, musicStep.outputSizeBytes)
        assertEquals(64, musicStep.outputSha256?.length)
        val wavFile = File(musicStep.outputFilePath!!)
        assertTrue(wavFile.exists())
        assertTrue(Tier2CloudWorkerClient.validateDownloadedBytes(wavFile.readBytes(), Tier2TaskType.VOICE).valid)

        // Verify genuine bilingual Hindi+English SRT subtitle artifact at Step 16
        val srtStep = memory.stepExecutions.first { it.step == MasterMovieStep.SUBTITLES_GENERATION }
        assertEquals(Tier2DeploymentStage.TESTED, srtStep.status)
        val srtText = File(srtStep.outputFilePath!!).readText(Charsets.UTF_8)
        assertTrue(srtText.contains("00:00:00,000 --> 00:00:10,000"))
        assertTrue(srtText.contains("सूर्य की पहली किरण"))

        // PART 8: Cloud GPU tasks (7, 8, 9, 11) queued transparently under ₹0.00 cap without fake outputs
        assertEquals(4, memory.queuedCloudJobIds.size)
        assertEquals(Tier2DeploymentStage.OWNER_SETUP_REQUIRED, memory.stepExecutions.first { it.step == MasterMovieStep.APPROVED_CHARACTER_IMAGES }.status)
        assertEquals(Tier2DeploymentStage.OWNER_SETUP_REQUIRED, memory.stepExecutions.first { it.step == MasterMovieStep.VIDEO_SCENES }.status)
        assertEquals(Tier2DeploymentStage.OWNER_SETUP_REQUIRED, memory.stepExecutions.first { it.step == MasterMovieStep.VOICE_AND_LIP_SYNC }.status)

        // Steps 17 & 18: Headless JVM honestly reports BLOCKED and NEVER fabricates a dummy MP4
        val renderStep = memory.stepExecutions.first { it.step == MasterMovieStep.FINAL_MOVIE_RENDER }
        val verifyMp4Step = memory.stepExecutions.first { it.step == MasterMovieStep.VERIFY_EXPORTED_MP4 }
        assertEquals(Tier2DeploymentStage.BLOCKED, renderStep.status)
        assertEquals(Tier2DeploymentStage.BLOCKED, verifyMp4Step.status)
        assertNull(verifyMp4Step.outputFilePath)

        // PART 5: 10-Dimension World-Class Continuity Audit verified before render
        assertEquals(10, memory.continuityReport.checks.size)
        assertEquals(0, memory.continuityReport.blockingDefectCount)
        assertTrue(memory.continuityReport.passedCount >= 9)

        // PART 9: Final Movie Quality Report strictly truthful with ₹0.00 actual cost
        val qr = memory.qualityReport
        assertEquals(0, qr.actualGeneratedImageCount)
        assertEquals(0, qr.actualGeneratedVideoCount)
        assertNull(qr.actualMp4FileLocation)
        assertEquals(0L, qr.mp4FileSizeBytes)
        assertEquals(0.0, qr.actualProductionCostInr, 0.001)
        assertTrue(qr.remainingDefects.isNotEmpty())
        assertTrue(memory.ownerApprovalGates.any { it.actionType == OwnerApprovalActionType.PUBLIC_PUBLISHING })
        assertEquals(1, manager.loadProductionHistory().size)
    }

    @Test
    fun oneClickMasterCommand_resumesInterruptedProjectWithoutDuplicateGeneration_andRetriesFailedJob() {
        val firstRun = manager.createCompleteCinematicMovie(projectId = "resume_proj_01")
        assertFalse(firstRun.stepExecutions.first { it.step == MasterMovieStep.ORIGINAL_STORY }.resumedFromPreviousRun)

        // Simulate one recoverable FAILED cloud job in the repository
        val repo = Tier2FirestoreJobQueueRepository(context)
        val videoJobId = firstRun.queuedCloudJobIds.first { it.contains("_step8_") }
        val existing = repo.getJobLocal(videoJobId)!!
        repo.upsertJobLocal(existing.copy(status = Tier2JobStatus.FAILED, errorMessage = "Transient timeout"))

        val secondRun = manager.createCompleteCinematicMovie(projectId = "resume_proj_01", resumeExisting = true)

        // Local completed artifacts must be resumed without duplicate regeneration
        assertTrue(secondRun.stepExecutions.first { it.step == MasterMovieStep.ORIGINAL_STORY }.resumedFromPreviousRun)
        assertTrue(secondRun.stepExecutions.first { it.step == MasterMovieStep.MUSIC_AND_SFX }.resumedFromPreviousRun)

        // Deterministic queue IDs prevent duplicate jobs; failed recoverable job auto-transitions to RETRYING
        assertEquals(firstRun.queuedCloudJobIds.toSet(), secondRun.queuedCloudJobIds.toSet())
        assertEquals(Tier2JobStatus.RETRYING, repo.getJobLocal(videoJobId)!!.status)
    }

    @Test
    fun ownerControl_persistsAll3OperatingModes_andEnforcesAll6MandatoryApprovalLocks() {
        OwnerOperatingMode.entries.forEach { mode ->
            manager.setOperatingMode(mode)
            assertEquals(mode, manager.getOperatingMode())
        }
        assertEquals(6, OwnerApprovalActionType.entries.size)
        OwnerApprovalActionType.entries.forEach { action ->
            val gate = manager.evaluateOwnerApprovalRequired(action, "Test $action")
            assertFalse(gate.approvedByOwner)
            assertEquals("OWNER_APPROVAL_REQUIRED", gate.status)
        }
    }

    @Test
    fun autonomousTestingDepartment_auditsAll15TracksAtoO_andNeverClaimsPhysicalDeviceOnJvm() {
        val project = manager.createCompleteCinematicMovie(projectId = "qa_proj_01")
        val qa = AutonomousTestingDepartment23(context).runAll15Tracks(project)

        assertEquals(15, qa.tracks.size)
        assertEquals(('A'..'O').map { it.toString() }, qa.tracks.map { it.trackCode })
        assertFalse(qa.physicalDeviceTested)
        assertEquals(0, qa.failedCount)
        assertEquals(0, qa.liveVerifiedCount)
        assertEquals(0.0, qa.actualCostInr, 0.001)
        assertTrue(qa.activeRuntimeEnvironment.contains("HEADLESS_JVM_ROBOLECTRIC"))

        // Track C (Desktop Browser) must truthfully be BLOCKED (native Android APK)
        assertEquals(Tier2DeploymentStage.BLOCKED, qa.tracks.first { it.trackCode == "C" }.status)
        // Track L (MP4 Export) & M (Gallery Playback) must truthfully be BLOCKED on headless JVM
        assertEquals(Tier2DeploymentStage.BLOCKED, qa.tracks.first { it.trackCode == "L" }.status)
        assertEquals(Tier2DeploymentStage.BLOCKED, qa.tracks.first { it.trackCode == "M" }.status)
        // Track O (Security & Privacy) must be TESTED
        assertEquals(Tier2DeploymentStage.TESTED, qa.tracks.first { it.trackCode == "O" }.status)
        assertTrue(qa.verifiedFixesLedger.size >= 2)
    }

    @Test
    fun supremeAiCeoScreen_movieHouse23Tab_triggersMasterOneClickMovieAnd15TrackQaOnPhone() {
        val db = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        testDb = db
        val ceoEngine = CeoOrchestrationEngine(database = db)
        val ottEngine = PaAbXstreemOttEngine(database = db, ceoEngine = ceoEngine, context = context)
        val empireEngine = Phase41EmpireOsEngine(database = db, ceoEngine = ceoEngine, ottEngine = ottEngine, context = context)
        val supremeEngine = Phase42SupremeAiCeoEngine(
            database = db,
            ceoEngine = ceoEngine,
            ottEngine = ottEngine,
            empireEngine = empireEngine,
            context = context
        )
        runBlocking { supremeEngine.ensureInitialized() }
        val store = ViewModelStore()
        testViewModelStore = store
        val viewModel = ViewModelProvider(
            store,
            Phase42SupremeAiCeoViewModel.Factory(engine = supremeEngine)
        )[Phase42SupremeAiCeoViewModel::class.java]

        composeRule.setContent {
            DarkCinematicTheme {
                Phase42SupremeAiCeoScreen(
                    onBack = {},
                    onOpenRoute = {},
                    injectedViewModel = viewModel
                )
            }
        }

        composeRule.onNodeWithTag("ceo42_tab_moviehouse23").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mh23_master_command_card").assertIsDisplayed()
        composeRule.onNodeWithTag("mh23_create_complete_movie_button").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 12_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            viewModel.uiState.value.movieHouse23Project != null && !viewModel.uiState.value.isBusy
        }
        assertNotNull(viewModel.uiState.value.movieHouse23Project)
        assertEquals(27, viewModel.uiState.value.movieHouse23Project!!.departmentAssignments.size)

        composeRule.onNodeWithTag("mh23_run_15track_qa_button").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            viewModel.uiState.value.movieHouse23QaReport != null && !viewModel.uiState.value.isBusy
        }
        assertEquals(15, viewModel.uiState.value.movieHouse23QaReport!!.tracks.size)

        composeRule.onNodeWithTag("mh23_root_list").performScrollToKey("mh23_owner_modes")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mh23_mode_OWNER_APPROVED_AUTONOMOUS_MODE").performClick()
        composeRule.waitForIdle()
        assertEquals(OwnerOperatingMode.OWNER_APPROVED_AUTONOMOUS_MODE, viewModel.uiState.value.movieHouse23Mode)
    }

    @Test
    fun suspendingPipeline_withRealCompositionAndOttEngine_verifiesMp4SavesToGalleryAndRegistersOttDraft() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        testDb = db
        val ceoEngine = CeoOrchestrationEngine(database = db)
        val ottEngine = PaAbXstreemOttEngine(database = db, ceoEngine = ceoEngine, context = context)
        ottEngine.ensureInitialized()

        val testComposer = object : MovieCompositionExecutor {
            override suspend fun executeExport(
                request: SupremeExportRequest,
                outputDirectory: File,
                onProgress: (CompositionProgressUpdate) -> Unit
            ): CompositionExecutionResult {
                outputDirectory.mkdirs()
                val mp4 = File(outputDirectory, request.outputFileName)
                val validIsoMp4Bytes = ByteArray(1024).apply {
                    // Box 1 (offset 0, size 24): ftyp + isom
                    this[3] = 24
                    this[4] = 'f'.code.toByte()
                    this[5] = 't'.code.toByte()
                    this[6] = 'y'.code.toByte()
                    this[7] = 'p'.code.toByte()
                    this[8] = 'i'.code.toByte()
                    this[9] = 's'.code.toByte()
                    this[10] = 'o'.code.toByte()
                    this[11] = 'm'.code.toByte()
                    // Box 2 (offset 24, size 1000 = 0x000003E8): finalized moov atom
                    this[24] = 0x00
                    this[25] = 0x00
                    this[26] = 0x03
                    this[27] = 0xE8.toByte()
                    this[28] = 'm'.code.toByte()
                    this[29] = 'o'.code.toByte()
                    this[30] = 'o'.code.toByte()
                    this[31] = 'v'.code.toByte()
                }
                mp4.writeBytes(validIsoMp4Bytes)
                return CompositionExecutionResult.Success(
                    outputFile = mp4,
                    fileSizeBytes = mp4.length(),
                    durationMs = 30_000L,
                    engineUsed = "Media3MovieComposer-TestHarness"
                )
            }
        }
        val testGallery = object : GalleryExporter {
            override fun checkStoragePermissionStatus() = StoragePermissionStatus(
                sdkInt = 34,
                usesScopedMediaStore = true,
                isLegacyPermissionRequired = false,
                isGranted = true,
                statusTitle = "Scoped MediaStore Ready",
                statusDetail = "Test"
            )

            override suspend fun saveMp4ToGallery(sourceMp4File: File, displayName: String): GallerySaveResult =
                GallerySaveResult.Saved(
                    contentUri = "content://media/external/video/media/99",
                    displayName = displayName,
                    relativeLocation = "Movies/BikashAIStudio/$displayName"
                )
        }

        val fullManager = AutonomousProductionManager(
            context = context,
            compositionExecutor = testComposer,
            galleryExporter = testGallery
        )
        val memory = fullManager.createCompleteCinematicMovieSuspend(
            conceptPrompt = "Adya Dawn Test Feature",
            projectId = "adya_render_e2e",
            ottEngine = ottEngine
        )

        assertEquals(Tier2DeploymentStage.LIVE_VERIFIED, memory.stepExecutions.first { it.step == MasterMovieStep.FINAL_MOVIE_RENDER }.status)
        assertEquals(Tier2DeploymentStage.LIVE_VERIFIED, memory.stepExecutions.first { it.step == MasterMovieStep.VERIFY_EXPORTED_MP4 }.status)
        assertNotNull(memory.qualityReport.actualMp4FileLocation)
        assertEquals(1024L, memory.qualityReport.mp4FileSizeBytes)
        assertTrue(memory.qualityReport.playbackVerification.contains("Movies/BikashAIStudio"))
        assertTrue(ottEngine.fetchCatalogMovies().any { it.title.contains("Adya Dawn Test Feature") })
    }

    @Test
    fun ownerApprovalResolutionAndTempStorageCleanup_persistsApprovalsAndPreservesCompletedArtifacts() {
        val initial = manager.createCompleteCinematicMovie(projectId = "approval_clean_01")
        assertEquals(Tier2DeploymentStage.OWNER_SETUP_REQUIRED, initial.stepExecutions.first { it.step == MasterMovieStep.AUTHORIZED_OTT_RELEASE_PREP }.status)

        // Create temporary scratch files alongside completed movie files
        val projectDir = File(context.filesDir, "movie_house_23_projects/approval_clean_01")
        val tmpFile = File(projectDir, "render_scratch.tmp").apply { writeText("temp") }
        assertTrue(tmpFile.exists())

        val cleanup = manager.cleanupTemporaryStorage()
        assertFalse(tmpFile.exists())
        assertTrue(cleanup.deletedFilesCount >= 1)
        assertTrue(cleanup.preservedArtifactsCount >= 10)

        // Explicitly approve both OTT gates as Owner
        initial.ownerApprovalGates.forEach { gate ->
            manager.resolveOwnerApprovalGate(initial.projectId, gate.gateId, approved = true)
        }
        val refreshed = manager.createCompleteCinematicMovie(projectId = "approval_clean_01", resumeExisting = true)
        assertTrue(refreshed.ownerApprovalGates.all { it.approvedByOwner && it.status == "APPROVED" })
        assertEquals(Tier2DeploymentStage.CONFIGURED, refreshed.stepExecutions.first { it.step == MasterMovieStep.AUTHORIZED_OTT_RELEASE_PREP }.status)
    }

    @Test
    fun phase23_tempCleanupProtectsMp4WithTmpPrefix_andCleansRenderedMoviesAndCacheScratch() {
        val projectDir = File(context.filesDir, "movie_house_23_projects/p23_cleanup").apply { mkdirs() }
        val renderedMoviesDir = File(context.filesDir, "rendered_movies").apply { mkdirs() }
        val cacheTmpDir = File(context.cacheDir, "movie_house_23_tmp").apply { mkdirs() }

        val protectedMp4 = File(renderedMoviesDir, "tmp_completed_movie.mp4").apply { writeBytes(ByteArray(256) { 1 }) }
        val protectedWav = File(projectDir, "tmp_master_audio.wav").apply { writeBytes(ByteArray(128) { 2 }) }
        val scratchTmp = File(projectDir, "frame_chunk.tmp").apply { writeText("scratch") }
        val scratchPart = File(renderedMoviesDir, "mux_partial.part").apply { writeText("partial") }
        val scratchCache = File(cacheTmpDir, "decode_buffer.cache").apply { writeText("cache") }

        val report = manager.cleanupTemporaryStorage()

        // Completed media must NEVER be deleted even if prefixed with tmp_
        assertTrue(protectedMp4.exists())
        assertTrue(protectedWav.exists())
        // Scratch temp files across all 3 roots must be deleted
        assertFalse(scratchTmp.exists())
        assertFalse(scratchPart.exists())
        assertFalse(scratchCache.exists())
        assertTrue(report.deletedFilesCount >= 3)
        assertTrue(report.preservedArtifactsCount >= 2)
    }

    @Test
    fun phase23_ownerApprovalGate_rejectsBlankGateId_andWritesImmutableAuditLog() {
        val (invalidOk, invalidMsg) = manager.resolveOwnerApprovalGate("p23_audit_01", "   ", approved = true)
        assertFalse(invalidOk)
        assertTrue(invalidMsg.contains("Invalid approval gateId"))

        val (ok, _) = manager.resolveOwnerApprovalGate("p23_audit_01", "gate23_public_publishing_p23_audit_01", approved = true)
        assertTrue(ok)
        val auditFile = File(context.filesDir, "movie_house_23_projects/p23_audit_01/approval_audit_log.json")
        assertTrue(auditFile.exists())
        val auditText = auditFile.readText(Charsets.UTF_8)
        assertTrue(auditText.contains("OWNER_BIKASH_NAIK"))
        assertTrue(auditText.contains("gate23_public_publishing_p23_audit_01"))
        assertTrue(auditText.contains("APPROVED"))
    }

    @Test
    fun phase23_corruptMp4FromComposer_marksStep18BlockedAndNeverClaimsLiveVerified() = runBlocking {
        val corruptComposer = object : MovieCompositionExecutor {
            override suspend fun executeExport(
                request: SupremeExportRequest,
                outputDirectory: File,
                onProgress: (CompositionProgressUpdate) -> Unit
            ): CompositionExecutionResult {
                outputDirectory.mkdirs()
                val corruptMp4 = File(outputDirectory, request.outputFileName)
                corruptMp4.writeText("NOT_AN_ISO_BMFF_MP4_CONTAINER")
                return CompositionExecutionResult.Success(
                    outputFile = corruptMp4,
                    fileSizeBytes = corruptMp4.length(),
                    durationMs = 5_000L,
                    engineUsed = "CorruptTestHarness"
                )
            }
        }
        val strictManager = AutonomousProductionManager(
            context = context,
            compositionExecutor = corruptComposer
        )
        val memory = strictManager.createCompleteCinematicMovieSuspend(
            conceptPrompt = "Corrupt Container Guard Test",
            projectId = "p23_corrupt_mp4"
        )
        val verifyStep = memory.stepExecutions.first { it.step == MasterMovieStep.VERIFY_EXPORTED_MP4 }
        assertEquals(Tier2DeploymentStage.BLOCKED, verifyStep.status)
        assertNull(verifyStep.outputFilePath)
        assertNull(memory.qualityReport.actualMp4FileLocation)
    }

    @Test
    fun phase23_scopedGalleryExporter_api29ZeroPermissionReady_api28ChecksLegacy_andRejectsMissingMp4() = runBlocking {
        val exporterApi34 = com.example.media.export17.AndroidGalleryMediaStoreExporter(context, sdkIntProvider = { 34 })
        val status34 = exporterApi34.checkStoragePermissionStatus()
        assertTrue(status34.usesScopedMediaStore)
        assertFalse(status34.isLegacyPermissionRequired)
        assertTrue(status34.isGranted)

        val exporterApi28 = com.example.media.export17.AndroidGalleryMediaStoreExporter(context, sdkIntProvider = { 28 })
        val status28 = exporterApi28.checkStoragePermissionStatus()
        assertFalse(status28.usesScopedMediaStore)
        assertTrue(status28.isLegacyPermissionRequired)

        val missingResult = exporterApi34.saveMp4ToGallery(File(context.cacheDir, "does_not_exist.mp4"), "Adya Master")
        assertTrue(missingResult is GallerySaveResult.Failed)
        assertEquals("MP4_FILE_MISSING_OR_EMPTY", (missingResult as GallerySaveResult.Failed).errorCode)
    }
}
