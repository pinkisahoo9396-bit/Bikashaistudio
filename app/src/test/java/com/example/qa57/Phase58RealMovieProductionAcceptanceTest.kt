package com.example.qa57

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.audio24.AudioGenerationOutcome
import com.example.audio24.AudioLanguage
import com.example.audio24.AudioProviderStatus
import com.example.audio24.HttpsSecureAudioBackendGateway
import com.example.audio24.Phase24AudioProviderManager
import com.example.audio24.Tier2KokoroTtsAdapter
import com.example.audio24.Tier2MuseTalkLipSyncAdapter
import com.example.audio24.VoiceCharacterArchetype
import com.example.audio24.VoiceEmotion
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CharacterDnaEntity
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.MovieProjectEntity
import com.example.data.local.ScreenplaySceneEntity
import com.example.data.local.StoryIntelligenceEntity
import com.example.data.local.StoryboardShotEntity
import com.example.empire41.Phase41EmpireOsEngine
import com.example.media.export17.AndroidGalleryMediaStoreExporter
import com.example.media.export17.CompositionExecutionResult
import com.example.media.export17.CompositionProgressUpdate
import com.example.media.export17.GalleryExporter
import com.example.media.export17.GallerySaveResult
import com.example.media.export17.MovieCompositionExecutor
import com.example.media.export17.StoragePermissionStatus
import com.example.media.export17.SupremeExportRequest
import com.example.moviehouse23.AutonomousProductionManager
import com.example.moviehouse23.MasterMovieStep
import com.example.ott40.PaAbXstreemOttEngine
import com.example.supremeceo42.Phase42SupremeAiCeoEngine
import com.example.supremeceo42.Phase42SupremeAiCeoViewModel
import com.example.tier2.Tier2CloudJobRecord
import com.example.tier2.Tier2CloudWorkerClient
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

/**
 * PHASE 58.2 — REAL MOVIE PRODUCTION ACCEPTANCE TEST & AI CEO BLOCKER CONTROL CENTER VERIFICATION.
 *
 * Verifies all 11 movie production stages honestly against the mandatory 8-category classification
 * (IMPLEMENTED, UNIT_TESTED, EMULATOR_VERIFIED, PHYSICAL_DEVICE_VERIFIED, LIVE_PROVIDER_VERIFIED,
 * OWNER_SETUP_REQUIRED, BLOCKED, NOT_IMPLEMENTED) and verifies the integrated AI CEO Blocker
 * Control Center governance fields, auto-prioritization, transparent completion formula, and UI.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase58RealMovieProductionAcceptanceTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var tier2Repo: Tier2FirestoreJobQueueRepository
    private var viewModelStore: ViewModelStore? = null

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        File(context.filesDir, "qa57_isolated_test_videos").deleteRecursively()
        File(context.filesDir, "movie_house_23_projects").deleteRecursively()
        File(context.filesDir, "tier2_cloud_jobs_store.json").delete()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        tier2Repo = Tier2FirestoreJobQueueRepository(context)
        tier2Repo.saveWorkerEndpoint("")
        tier2Repo.saveBearerToken(null)
    }

    @After
    fun tearDown() {
        viewModelStore?.clear()
        viewModelStore = null
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        database.close()
    }

    @Test
    fun realMovieProductionAcceptance_verifiesAll11StagesEndToEnd_andEnforcesStrict8CategoryHonesty() = runBlocking {
        val projectId = "phase58_acceptance_movie_01"

        // STAGE 1: Story & Screenplay Generation & Room Persistence
        database.movieProjectDao().insertOrUpdate(
            MovieProjectEntity(
                projectId = projectId,
                title = "Adya: Call of Dawn",
                genre = "Cinematic Sci-Fi Drama",
                language = "Hindi",
                durationMinutes = 2,
                visualStyle = "IMAX Warm Golden Hour",
                videoQuality = "1080p",
                status = "IN_PRODUCTION",
                scenesCount = 1,
                completionPercent = 45,
                lastEdited = "2026-12-09",
                synopsis = "A coastal solar architect restores an ancient temple beacon before monsoon dawn."
            )
        )
        database.storyIntelligenceDao().insertOrUpdate(
            StoryIntelligenceEntity(
                projectId = projectId,
                movieTitle = "Adya: Call of Dawn",
                genre = "Cinematic Sci-Fi Drama",
                language = "Hindi",
                durationMinutes = 2,
                storyConcept = "Solar architect awakens temple lighthouse.",
                targetAudience = "Global Family Cinema",
                visualStyle = "IMAX Warm Golden Hour",
                logline = "Before the first monsoon surge, Adya must align the sun temple optics.",
                synopsis = "Adya unites village artisans and solar optics to save the coast.",
                completeStory = "Act 1 Dawn Arrival. Act 2 Mirror Alignment. Act 3 Radiant Beacon.",
                beginning = "Adya reaches Konark cliff at pre-dawn.",
                middle = "Storm clouds threaten mirror calibration.",
                climax = "Solar beam pierces the storm horizon.",
                ending = "Coastline boats navigate safely home."
            )
        )
        database.screenplayDao().insertScene(
            ScreenplaySceneEntity(
                projectId = projectId,
                sceneNumber = 1,
                id = "sc_01",
                sceneTitle = "Dawn at the Sun Cliff",
                intExt = "EXT",
                location = "Konark Coastal Cliff",
                timeOfDay = "DAWN",
                characterNamesJson = """["Adya"]""",
                actionDescription = "Adya calibrates the brass solar mirror as golden light breaks.",
                dialoguesJson = """[{"character":"Adya","line":"सूर्य की पहली किरण रास्ता दिखाएगी।"}]""",
                emotionalDirection = "Determined and serene",
                sceneTransition = "CUT TO"
            )
        )
        assertNotNull(database.movieProjectDao().getProjectById(projectId))
        assertEquals("Adya: Call of Dawn", database.storyIntelligenceDao().getStory(projectId)?.movieTitle)
        assertEquals(1, database.screenplayDao().getScenesDirect(projectId).size)

        // STAGE 2: Character DNA Persistence & Continuity Lock
        database.characterDnaDao().insertCharacter(
            CharacterDnaEntity(
                projectId = projectId,
                characterId = "char_adya_01",
                name = "Adya",
                ageDescription = "Late 20s",
                facialAppearance = "Warm expressive eyes, focused gaze",
                hairstyle = "Braided dark hair",
                clothing = "Indigo handloom jacket with brass compass clasp",
                bodyAppearance = "Athletic posture",
                personality = "Courageous, empathetic engineer",
                voiceDescription = "Clear warm alto Hindi/Odia",
                referenceImageUri = null,
                consistencyDisclaimer = "Character DNA persisted in Room SQLite; cloud visual lock requires Tier 2 FLUX worker."
            )
        )
        val characters = database.characterDnaDao().getCharactersDirect(projectId)
        assertEquals(1, characters.size)
        assertEquals("char_adya_01", characters.first().characterId)
        assertTrue(characters.first().clothing.contains("handloom"))

        // STAGE 3: Scene & Storyboard Consistency
        database.storyboardDao().insertShot(
            StoryboardShotEntity(
                projectId = projectId,
                sceneNumber = 1,
                shotNumber = 1,
                id = "shot_01_01",
                visualDescription = "Wide tracking shot of Adya adjusting brass optics overlooking ocean.",
                characterPositioning = "Rule-of-thirds left facing sunrise",
                cameraAngle = "Low heroic wide",
                cameraMovement = "Slow dolly push-in",
                lighting = "Golden hour rim light",
                environment = "Coastal stone cliff with mist",
                imageGenerationPrompt = "Cinematic 35mm film still, Adya in indigo handloom jacket at coastal cliff dawn",
                videoGenerationPrompt = "Slow dolly push-in, mist drifting over stone cliff at sunrise"
            )
        )
        val shots = database.storyboardDao().getShotsDirect(projectId)
        assertEquals(1, shots.size)
        assertEquals(1, shots.first().sceneNumber)

        val movieMemory = AutonomousProductionManager(context).createCompleteCinematicMovie(
            conceptPrompt = "Adya: Call of Dawn",
            projectId = projectId
        )
        assertEquals(10, movieMemory.continuityReport.checks.size)
        assertEquals(0, movieMemory.continuityReport.blockingDefectCount)

        // STAGE 4: Media Generation Provider Integration (SSRF/HTTPS guard + Honest OWNER_SETUP_REQUIRED)
        assertTrue(tier2Repo.saveWorkerEndpoint("http://insecure.example.com").isFailure)
        assertTrue(tier2Repo.saveWorkerEndpoint("https://127.0.0.1:7860").isFailure)
        assertTrue(tier2Repo.saveWorkerEndpoint("https://169.254.169.254").isFailure)
        assertFalse(tier2Repo.loadConfig().isEndpointConfigured)
        assertEquals(0.0, tier2Repo.loadConfig().budgetCapInr, 0.001)

        // STAGE 5: Voice & Dialogue Generation (Real WAV RIFF/WAVE validation + Honest Odia Kokoro disclosure)
        val musicStep = movieMemory.stepExecutions.first { it.step == MasterMovieStep.MUSIC_AND_SFX }
        val wavFile = File(musicStep.outputFilePath!!)
        assertTrue(wavFile.exists())
        assertEquals(264_644L, wavFile.length())
        assertTrue(Tier2CloudWorkerClient.validateDownloadedBytes(wavFile.readBytes(), Tier2TaskType.VOICE).valid)

        val audioGw = HttpsSecureAudioBackendGateway(context)
        val kokoro = Phase24AudioProviderManager.createDefault(context, audioGw)
            .getAdapter(Tier2KokoroTtsAdapter.PROVIDER_ID)!!
        val odiaOutcome = kokoro.submitVoiceSynthesis(
            gateway = audioGw,
            text = "ନମସ୍କାର",
            language = AudioLanguage.ODIA,
            emotion = VoiceEmotion.SERIOUS,
            archetype = VoiceCharacterArchetype.HERO,
            voiceId = "",
            speakingSpeed = 1.0f,
            pitch = 1.0f,
            idempotencyKey = "p58_odia_01",
            userApprovedPaid = true
        )
        assertTrue(odiaOutcome is AudioGenerationOutcome.Failed)
        assertEquals(AudioProviderStatus.NOT_SUPPORTED, (odiaOutcome as AudioGenerationOutcome.Failed).status)

        // STAGE 6: Lip-Sync Integration (MuseTalk Consent Guard Strictly Enforced)
        val museTalkOutcome = Tier2MuseTalkLipSyncAdapter().submitConsentedMuseTalkJob(
            gateway = audioGw,
            sceneNumber = 1,
            characterName = "Adya",
            characterImageRef = "adya.png",
            voiceAudioRef = "adya.wav",
            isRealPersonLikeness = true,
            likenessConsentVerified = false,
            voiceConsentVerified = false,
            consentReferenceId = "",
            idempotencyKey = "p58_mt_01"
        )
        assertTrue(museTalkOutcome is AudioGenerationOutcome.Failed)
        assertTrue((museTalkOutcome as AudioGenerationOutcome.Failed).message.contains("CONSENT_REQUIRED"))

        // STAGES 7, 8, 9, 10: MP4 Rendering, H.264/AAC Validation, ExoPlayer Playback & Scoped Gallery
        // 7A. Default headless JVM run MUST honestly be BLOCKED and NEVER fabricate dummy MP4s
        val headlessQa = Phase57QaMediaPipelineVerifier(context).runReal30SecondQaVerification()
        assertEquals(Phase57HonestStatus.BLOCKED, headlessQa.mp4GenerationStatus)
        assertEquals(Phase57HonestStatus.BLOCKED, headlessQa.exoPlayerPlaybackStatus)
        assertEquals(Phase57HonestStatus.BLOCKED, headlessQa.galleryExportStatus)
        assertFalse(headlessQa.dummyMp4Fabricated)
        assertNull(headlessQa.actualFilePath)

        // 7B. Container/Codec Validator + ExoPlayer + Scoped Gallery contract harness (valid vs corrupt)
        val validHarness = Phase57QaMediaPipelineVerifier(
            context = context,
            compositionExecutor = object : MovieCompositionExecutor {
                override suspend fun executeExport(
                    request: SupremeExportRequest,
                    outputDirectory: File,
                    onProgress: (CompositionProgressUpdate) -> Unit
                ): CompositionExecutionResult {
                    outputDirectory.mkdirs()
                    val mp4 = File(outputDirectory, request.outputFileName)
                    val validBytes = ByteArray(1024).apply {
                        this[3] = 24
                        "ftypisom".toByteArray().copyInto(this, 4)
                        "moov".toByteArray().copyInto(this, 32)
                        "avc1".toByteArray().copyInto(this, 64)
                        "mp4a".toByteArray().copyInto(this, 96)
                    }
                    mp4.writeBytes(validBytes)
                    return CompositionExecutionResult.Success(mp4, mp4.length(), 30_000L, "Phase58-Harness")
                }
            },
            exoPlayerVerifier = object : QaExoPlayerPlaybackVerifier {
                override suspend fun verifyPlayback(mp4File: File, expectedMinDurationSec: Double) =
                    QaExoPlayerVerificationResult(
                        status = Phase57HonestStatus.PASS,
                        openedInExoPlayer = true,
                        playedStartToEnd = true,
                        audioTrackActive = true,
                        pauseResumeSeekSupported = true,
                        reportedDurationSeconds = 30.0,
                        fatalError = null,
                        detail = "Harness verified 30.0s playback."
                    )
            },
            galleryExporter = object : GalleryExporter {
                override fun checkStoragePermissionStatus() = StoragePermissionStatus(
                    sdkInt = 34,
                    usesScopedMediaStore = true,
                    isLegacyPermissionRequired = false,
                    isGranted = true,
                    statusTitle = "Scoped MediaStore Ready",
                    statusDetail = "Zero runtime storage permissions."
                )

                override suspend fun saveMp4ToGallery(sourceMp4File: File, displayName: String) =
                    GallerySaveResult.Saved(
                        contentUri = "content://media/external/video/media/58001",
                        displayName = displayName,
                        relativeLocation = "Movies/BikashAIStudio/$displayName"
                    )
            }
        ).runReal30SecondQaVerification()

        assertEquals(Phase57HonestStatus.PASS, validHarness.mp4GenerationStatus)
        assertTrue(validHarness.h264VideoStreamVerified)
        assertTrue(validHarness.aacAudioStreamVerified)
        assertTrue(validHarness.validIsoBmffContainer)
        assertEquals(Phase57HonestStatus.PASS, validHarness.exoPlayerPlaybackStatus)
        assertEquals(Phase57HonestStatus.PASS, validHarness.galleryExportStatus)
        assertEquals("Movies/BikashAIStudio", validHarness.galleryDestinationFolder)

        val scopedExporterApi34 = AndroidGalleryMediaStoreExporter(context, sdkIntProvider = { 34 })
        assertTrue(scopedExporterApi34.checkStoragePermissionStatus().usesScopedMediaStore)
        assertFalse(scopedExporterApi34.checkStoragePermissionStatus().isLegacyPermissionRequired)

        // STAGE 11: Firebase Synchronization Contract Parity & Zero Anonymous Auth
        val sampleJob = Tier2CloudJobRecord(
            jobId = "p58_job_01",
            projectId = projectId,
            userId = "local_placeholder",
            taskType = Tier2TaskType.IMAGE,
            modelId = "flux_1_schnell",
            promptSummary = "Adya dawn coastal cliff",
            status = Tier2JobStatus.QUEUED,
            estimatedCostInr = 0.0,
            actualCostInr = 0.0
        )
        val firestorePayload = tier2Repo.buildFirestoreJobPayload("owner_uid_123", projectId, sampleJob)
        assertEquals("owner_uid_123", firestorePayload["userId"])
        assertEquals("TIER_2_CLOUD_GPU", firestorePayload["tier"])
        assertEquals(0.0, firestorePayload["actualCostInr"])
        assertTrue(tier2Repo.syncJobToFirestore(sampleJob).isFailure)
    }

    @Test
    fun aiCeoBlockerControlCenter_prioritizesBlockers_populatesAll9GovernanceFields_andCalculatesTransparentCompletion() {
        val engine = Phase58BlockerControlCenterEngine(context)
        val snapshot = engine.buildSnapshot()

        // Zero-cost governance cap
        assertEquals(0.0, snapshot.budgetLimitInr, 0.001)
        assertEquals(0.0, snapshot.actualCostInr, 0.001)
        assertTrue(snapshot.generatedAtIso.endsWith("Z"))
        assertTrue(snapshot.runtimeEnvironment.contains("HEADLESS_JVM_ROBOLECTRIC"))

        // All 6 blockers must populate ALL 9 required governance fields
        assertEquals(6, snapshot.blockers.size)
        assertEquals((1..6).toList(), snapshot.blockers.map { it.priorityRank })
        snapshot.blockers.forEach { b ->
            assertTrue(b.blockerName.isNotBlank())
            assertTrue(b.responsibleDepartment.isNotBlank())
            assertTrue(b.technicalCause.isNotBlank())
            assertTrue(b.requiredOwnerAction.isNotBlank())
            assertTrue(b.estimatedResourceRequirement.isNotBlank())
            assertTrue(b.zeroCostAlternative.isNotBlank())
            assertNotNull(b.currentStatus)
            assertTrue(b.lastVerificationTimestampIso.endsWith("Z"))
            assertTrue(b.evidenceLink.isNotBlank())
        }

        // Auto-prioritization: active blockers (BLOCKED/OWNER_SETUP_REQUIRED/PENDING) ranked strictly before PASS
        val firstResolvedIndex = snapshot.blockers.indexOfFirst {
            it.currentStatus == Phase57HonestStatus.PASS || it.currentStatus == Phase57HonestStatus.LIVE_VERIFIED
        }
        assertTrue(firstResolvedIndex > 0)
        assertTrue(
            snapshot.blockers.take(firstResolvedIndex).all {
                it.currentStatus != Phase57HonestStatus.PASS && it.currentStatus != Phase57HonestStatus.LIVE_VERIFIED
            }
        )

        // Next legal ₹0.00 action plan covers every active blocker
        assertEquals(snapshot.activeBlockerCount, snapshot.nextZeroCostActionPlan.size)
        assertTrue(snapshot.nextZeroCostActionPlan.all { it.contains("₹0.00") })

        // All 11 Real Movie Production Acceptance stages present with strict 8-category labels
        assertEquals(11, snapshot.movieAcceptanceMatrix.size)
        assertEquals((1..11).toList(), snapshot.movieAcceptanceMatrix.map { it.stageNumber })
        assertTrue(snapshot.movieAcceptanceMatrix.none {
            it.category == Phase58AcceptanceCategory.PHYSICAL_DEVICE_VERIFIED ||
                it.category == Phase58AcceptanceCategory.LIVE_PROVIDER_VERIFIED
        })

        // Verify transparent completion formula: Σ(stage_weight) / 11 × 100
        val expectedPct = (snapshot.movieAcceptanceMatrix.sumOf { it.category.completionWeight } / 11.0) * 100.0
        assertEquals(expectedPct, snapshot.overallCompletionPercent, 0.001)
        assertEquals(44.545, snapshot.overallCompletionPercent, 0.05)
        assertTrue(snapshot.completionFormulaExplanation.contains("Formula:"))
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp-port")
    fun supremeAiCeoScreen_blockerControlCenterTab_rendersAndRefreshesOnPhone() {
        val vm = buildSupremeCeoViewModel()
        composeRule.setContent {
            DarkCinematicTheme {
                Phase42SupremeAiCeoScreen(
                    onBack = {},
                    onOpenRoute = {},
                    injectedViewModel = vm
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("ceo42_tab_blockers").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("ceo42_blocker_control_center").assertIsDisplayed()
        composeRule.onNodeWithTag("ceo42_blocker_hero_card").assertIsDisplayed()
        composeRule.onNodeWithTag("ceo42_zero_cost_action_plan").assertIsDisplayed()
        composeRule.onNodeWithTag("ceo42_refresh_blockers_button").assertIsDisplayed().performClick()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            !vm.uiState.value.isBusy && vm.uiState.value.blockerControlCenter != null
        }
        val refreshed = vm.uiState.value.blockerControlCenter!!
        assertEquals(6, refreshed.blockers.size)
        assertEquals(11, refreshed.movieAcceptanceMatrix.size)
        assertEquals(0.0, refreshed.actualCostInr, 0.001)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h720dp-land")
    fun supremeAiCeoScreen_blockerControlCenterTab_rendersWithNavRailOnTabletLandscape() {
        val vm = buildSupremeCeoViewModel()
        composeRule.setContent {
            DarkCinematicTheme {
                Phase42SupremeAiCeoScreen(
                    onBack = {},
                    onOpenRoute = {},
                    injectedViewModel = vm
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("ceo42_tablet_nav_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("ceo42_tab_blockers").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("ceo42_blocker_control_center").assertIsDisplayed()
        composeRule.onNodeWithTag("ceo42_blocker_hero_card").assertIsDisplayed()
    }

    private fun buildSupremeCeoViewModel(): Phase42SupremeAiCeoViewModel {
        val ceo = CeoOrchestrationEngine(database = database)
        val ott = PaAbXstreemOttEngine(database = database, ceoEngine = ceo, context = context)
        val empire = Phase41EmpireOsEngine(database = database, ceoEngine = ceo, ottEngine = ott, context = context)
        val engine = Phase42SupremeAiCeoEngine(
            database = database,
            ceoEngine = ceo,
            ottEngine = ott,
            empireEngine = empire,
            context = context
        )
        runBlocking { engine.ensureInitialized() }
        val store = ViewModelStore()
        viewModelStore = store
        return ViewModelProvider(
            store,
            Phase42SupremeAiCeoViewModel.Factory(engine = engine)
        )[Phase42SupremeAiCeoViewModel::class.java]
    }
}
