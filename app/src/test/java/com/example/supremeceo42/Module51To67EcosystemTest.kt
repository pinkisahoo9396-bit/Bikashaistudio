package com.example.supremeceo42

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.os.Looper
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.empire41.Phase41EmpireOsEngine
import com.example.ott40.PaAbXstreemOttEngine
import com.example.tier3.selfdev.RealityStatus
import com.example.ui.screens.Phase42SupremeAiCeoScreen
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
class Module51To67EcosystemTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var ceoEngine: Phase42SupremeAiCeoEngine
    private lateinit var viewModel: Phase42SupremeAiCeoViewModel

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val ceo33 = CeoOrchestrationEngine(database)
        val ott = PaAbXstreemOttEngine(database, ceo33, context = context)
        val empire = Phase41EmpireOsEngine(database, ceo33, ott, context = context)
        ceoEngine = Phase42SupremeAiCeoEngine(
            database = database,
            ceoEngine = ceo33,
            ottEngine = ott,
            empireEngine = empire,
            context = context
        )
        runBlocking { ceoEngine.ensureInitialized() }
        viewModel = Phase42SupremeAiCeoViewModel(ceoEngine)
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun test01_roomMigration38To39_createsAll7Module51To67Tables(): Unit {
        val dbName = "m51_67_migration_test.db"
        context.deleteDatabase(dbName)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(38) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `phase42_supreme_ceo_state` (`configId` TEXT NOT NULL PRIMARY KEY)")
                    }
                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val v38Db = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_38_39.migrate(v38Db)
        v38Db.close()

        val raw = SQLiteDatabase.openDatabase(context.getDatabasePath(dbName).absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        val tables = mutableSetOf<String>()
        raw.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { cursor ->
            while (cursor.moveToNext()) tables += cursor.getString(0)
        }
        raw.close()
        context.deleteDatabase(dbName)

        assertTrue(tables.contains("m51_cinema_brain_ledgers"))
        assertTrue(tables.contains("m52_movie_pipeline_runs"))
        assertTrue(tables.contains("m54_song_productions"))
        assertTrue(tables.contains("m58_localization_packages"))
        assertTrue(tables.contains("m62_qc16_reports"))
        assertTrue(tables.contains("m64_release_acceptances"))
        assertTrue(tables.contains("p66_zero_bug_audits"))
    }

    @Test
    fun test02_m51CinemaBrainAndM53MeasuredQuality(): Unit = runBlocking {
        val res = ceoEngine.module51To55ProductionEngines.synchronizeSupremeCinemaBrain(
            projectId = "proj_m51_test",
            title = "Konark Dawn",
            storySummary = "Ancient solar prism awakens future dawn.",
            characterNames = listOf("Aarav", "Meera"),
            locations = listOf("Konark Gate"),
            directorInstructions = "Anamorphic warm golden hour",
            sceneLocations = listOf(1 to "Konark Gate", 2 to ""),
            characterCostumesByScene = listOf(
                Triple(1, "Aarav", "Saffron Coat"),
                Triple(2, "Aarav", "Dark Suit")
            )
        )
        assertTrue(res.isSuccess)
        val ledger = res.getOrThrow()
        assertEquals(20, ledger.syncedFacetsCount)
        assertTrue(ledger.continuityIssues.size >= 2)
        assertTrue(ledger.continuityIssues.all { it.autoResolved })
        assertNotNull(database.module51To67Dao().getLatestCinemaLedger())

        val unmeasured = ceoEngine.module51To55ProductionEngines.evaluateHollywoodBollywoodQuality(
            styleFamily = M53CinemaStyleFamily.HOLLYWOOD,
            genre = M53GenreCatalog.SCIENCE_FICTION,
            multiCameraAnglesPlanned = 4,
            continuityScorePercent = 94,
            measuredResolution = null,
            measuredBitrateKbps = null,
            playbackVerified = false
        )
        assertFalse(unmeasured.hollywoodLevelClaimPermitted)
        assertEquals(19, M53GenreCatalog.entries.size)

        val measured = ceoEngine.module51To55ProductionEngines.evaluateHollywoodBollywoodQuality(
            styleFamily = M53CinemaStyleFamily.BOLLYWOOD,
            genre = M53GenreCatalog.MYTHOLOGY,
            multiCameraAnglesPlanned = 4,
            continuityScorePercent = 94,
            measuredResolution = "1920x1080",
            measuredBitrateKbps = 4500,
            playbackVerified = true
        )
        assertTrue(measured.hollywoodLevelClaimPermitted)
        assertEquals(RealityStatus.LIVE_VERIFIED, measured.status)
    }

    @Test
    fun test03_m52AndM61CharacterToMovie_blocksUnconsentedPhotoAndForbidsFakeCompletedMovie(): Unit = runBlocking {
        // 1. Unconsented likeness photo must be strictly blocked
        val blockedReq = CharacterToMovieRequest(
            title = "Blocked Likeness",
            characterPhotos = listOf(
                CharacterReferencePhotoInput(
                    characterName = "Ravi",
                    photoUri = "content://picker/ravi.jpg",
                    consentConfirmed = false,
                    rightsConfirmed = false
                )
            )
        )
        val blockedRes = ceoEngine.module51To67CommandEngine.executeOneClick25StepCharacterMoviePipeline(blockedReq)
        assertTrue(blockedRes.isFailure)

        // 2. Consented request executes 25-step pipeline + 18 languages, but refuses completedMovieClaimPermitted without real MP4 + ExoPlayer
        val validReq = CharacterToMovieRequest(
            title = "Adya Dawn",
            storyConcept = "A guardian restores solar harmony.",
            category = EntertainmentContentCategory.SCIENCE_FICTION,
            primaryLanguageCode = "hi",
            characterPhotos = listOf(
                CharacterReferencePhotoInput(
                    characterName = "Aarav",
                    photoUri = "content://picker/aarav.jpg",
                    consentConfirmed = true,
                    rightsConfirmed = true
                )
            )
        )
        val res = ceoEngine.module51To67CommandEngine.executeOneClick25StepCharacterMoviePipeline(validReq)
        assertTrue(res.isSuccess)
        val run = res.getOrThrow()
        assertFalse(run.realVideoRendered)
        assertFalse(run.completedMovieClaimPermitted)
        assertTrue(run.releaseState != M64ReleaseState.MOVIE_RENDERED)
        assertTrue(run.releaseState != M64ReleaseState.LIVE_RELEASE_VERIFIED)
        assertEquals(18, database.module51To67Dao().getLocalizationsForProject(run.projectId).size)
        assertEquals(18, M58SupportedLanguage18.entries.size)
        assertEquals(25, M52MoviePipelineStep25.entries.size)
    }

    @Test
    fun test04_m54SongProductionAndVoiceCloningConsentGuard(): Unit = runBlocking {
        // Unauthorized voice cloning must be rejected
        val voiceBlocked = ceoEngine.module51To55ProductionEngines.produceOriginalSongAndMusic(
            title = "Cloned Song",
            languageCode = "hi",
            songType = M54SongGenreType.ROMANTIC,
            themeConcept = "Rain",
            cloningRealPersonVoice = true,
            voiceOwnerConsentSigned = false
        )
        assertTrue(voiceBlocked.isFailure)
        assertTrue(voiceBlocked.exceptionOrNull()?.message?.contains("VOICE_AUTH_BLOCKED") == true)

        // Authorized original song produces real mastered PCM WAV > 44 bytes with SHA-256
        val songOk = ceoEngine.module51To55ProductionEngines.produceOriginalSongAndMusic(
            title = "Konark Dawn Anthem",
            languageCode = "or",
            songType = M54SongGenreType.THEME_SONG,
            themeConcept = "Sunrise over sea",
            durationMs = 2_500L
        )
        assertTrue(songOk.isSuccess)
        val result = songOk.getOrThrow()
        assertEquals(6, result.completedWorkflows.size)
        assertTrue(result.commercialLicenseVerified)
        assertNotNull(result.audioWavPath)
        val wavFile = File(result.audioWavPath!!)
        assertTrue(wavFile.exists() && wavFile.length() > 44L)
        assertEquals(64, result.audioSha256?.length)
        assertEquals(RealityStatus.OWNER_SETUP_REQUIRED, result.musicVideoStatus)
    }

    @Test
    fun test05_m55VideoStudioM56TheatricalM60BusinessAndM63Resources(): Unit = runBlocking {
        // M55: Never substitutes static image when GPU is unconfigured; supports all 14 modes
        assertEquals(14, M55VideoGenMode14.entries.size)
        val videoOutcome = ceoEngine.module51To55ProductionEngines.requestVideoGeneration(M55VideoStudioControls())
        assertFalse(videoOutcome.realVideoGenerated)
        assertTrue(videoOutcome.substitutedStaticImageDenied)
        assertEquals(RealityStatus.OWNER_SETUP_REQUIRED, videoOutcome.status)

        // M56: Theatrical release claim forbidden without distributor agreement & verified screening
        val theatre = ceoEngine.module56To66DistributionAndQaEngines.evaluateTheatricalReadiness(
            productionOrderId = "ord_1",
            filmTitle = "Adya Dawn",
            digitalMasterReady = true,
            distributorAgreementSigned = false,
            verifiedScreeningConfirmed = false
        )
        assertTrue(theatre.dcpSpecChecklistReady)
        assertFalse(theatre.theatricalReleaseClaimPermitted)
        assertEquals(RealityStatus.OWNER_SETUP_REQUIRED, theatre.status)

        // M60 & M63: ₹0.00 default cap + VRAM shortage optimizes & forbids unlimited free claims
        val biz = ceoEngine.module56To66DistributionAndQaEngines.computeBusinessIntelligenceSnapshot()
        assertEquals(0.0, biz.defaultSpendingCapInr, 0.001)
        val estimate = ceoEngine.module51To55ProductionEngines.estimateProductionResourcesBeforeAccepting(
            workloadTitle = "Big Feature",
            sceneCount = 10,
            durationMinutes = 90,
            availableVramMb = 0,
            availableStorageMb = 100L
        )
        assertFalse(estimate.capacitySufficient)
        assertTrue(estimate.freeUnlimitedClaimForbidden)
        assertEquals(RealityStatus.OWNER_SETUP_REQUIRED, estimate.status)
    }

    @Test
    fun test06_m62Qc16M64ReleaseGateAndPart66ZeroBugProgram(): Unit = runBlocking {
        // Failing QC creates M31 repair tasks and locks release
        val qcFail = ceoEngine.module56To66DistributionAndQaEngines.run16PointQualityControl(
            projectId = "proj_qc_fail",
            characterConsistencyOk = true,
            sceneContinuityOk = true,
            visualDefectsCleared = false,
            audioQualityOk = true,
            dialogueSyncOk = true,
            lipSyncOk = false,
            frameCorruptionCleared = true,
            blackFramesCleared = true,
            noMissingScenes = true,
            subtitleSyncOk = true,
            noRenderErrors = true,
            videoCodecValid = false,
            audioCodecValid = true,
            resolutionValid = true,
            playbackCompatible = false,
            exportIntegrityValid = true
        )
        assertFalse(qcFail.releasePermitted)
        assertEquals(12, qcFail.passedCount)
        assertTrue(qcFail.autoRepairTasksCreated >= 4)

        // M64 must stay strictly below LIVE_RELEASE_VERIFIED if any of the 12 checks fail
        assertEquals(11, M64ReleaseState.entries.size)
        val gatePartial = ceoEngine.module56To66DistributionAndQaEngines.evaluateReleaseAcceptanceGate(
            projectId = "proj_rel",
            filmTitle = "Adya Dawn",
            storyReady = true,
            screenplayReady = true,
            productionReady = true,
            videoInProgress = false,
            scenesRendered = true,
            movieFileExists = true,
            videoIntegrityPasses = true,
            audioSynchronized = true,
            subtitlesValidated = true,
            characterContinuityPasses = true,
            copyrightCleared = true,
            ratingsAssigned = true,
            playbackTestsPass = true,
            distributionMasterReady = true,
            distributionAuthorizationExists = false,
            releaseDestinationConfigured = false
        )
        assertEquals(M64ReleaseState.DISTRIBUTION_READY, gatePartial.currentState)
        assertFalse(gatePartial.readyForLiveRelease)

        // All 12 pass -> LIVE_RELEASE_VERIFIED
        val gateLive = ceoEngine.module56To66DistributionAndQaEngines.evaluateReleaseAcceptanceGate(
            projectId = "proj_rel_live",
            filmTitle = "Adya Dawn",
            storyReady = true,
            screenplayReady = true,
            productionReady = true,
            videoInProgress = false,
            scenesRendered = true,
            movieFileExists = true,
            videoIntegrityPasses = true,
            audioSynchronized = true,
            subtitlesValidated = true,
            characterContinuityPasses = true,
            copyrightCleared = true,
            ratingsAssigned = true,
            playbackTestsPass = true,
            distributionMasterReady = true,
            distributionAuthorizationExists = true,
            releaseDestinationConfigured = true
        )
        assertEquals(M64ReleaseState.LIVE_RELEASE_VERIFIED, gateLive.currentState)
        assertTrue(gateLive.readyForLiveRelease)

        // Part 66: On headless JVM (gpuWorkerLiveVerified=false, realDeviceHardwareVerified=false), must NOT claim live bug-free certification
        val bugReport = ceoEngine.module56To66DistributionAndQaEngines.runZeroCriticalBugAudit()
        assertEquals(13, bugReport.totalDimensions)
        assertFalse(bugReport.zeroKnownCriticalBugsCertified)
        assertTrue(bugReport.repairTasksCreatedCount >= 1)
    }

    @Test
    fun test07_m65CommandCenterUiTab_renders24PanelsAndExecutesActions(): Unit {
        composeRule.setContent {
            MaterialTheme {
                Phase42SupremeAiCeoScreen(
                    onBack = {},
                    onOpenRoute = {},
                    injectedViewModel = viewModel
                )
            }
        }
        composeRule.waitForIdle()
        waitUntilIdle { viewModel.uiState.value.entertainmentCommandCenter51To67 != null }

        composeRule.onNodeWithTag("ceo42_tab_command_center_51_67").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("m65_cmd_header_card").assertIsDisplayed()
        composeRule.onNodeWithTag("m65_cmd_run_movie_button").performClick()
        waitUntilIdle {
            !viewModel.uiState.value.isBusy &&
                viewModel.uiState.value.entertainmentCommandCenter51To67?.latestMovieRun != null
        }

        composeRule.onNodeWithTag("m65_cmd_run_zero_bug_button").performClick()
        waitUntilIdle {
            !viewModel.uiState.value.isBusy &&
                viewModel.uiState.value.entertainmentCommandCenter51To67?.zeroBugReport != null
        }

        val listNode = composeRule.onNodeWithTag("m65_command_center_list")
        listNode.performScrollToNode(hasTestTag("m65_tile_1"))
        composeRule.onNodeWithTag("m65_tile_1").assertIsDisplayed()
        listNode.performScrollToNode(hasTestTag("m65_tile_24"))
        composeRule.onNodeWithTag("m65_tile_24").assertIsDisplayed()
    }

    private fun waitUntilIdle(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 10_000L
        while (!condition() && System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.waitForIdle()
            Thread.sleep(25)
        }
        assertTrue("Condition timed out in Module51To67EcosystemTest", condition())
    }
}
