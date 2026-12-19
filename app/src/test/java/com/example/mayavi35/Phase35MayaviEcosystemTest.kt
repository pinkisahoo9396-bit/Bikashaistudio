package com.example.mayavi35

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOperatingMode
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.marketing29.MarketingRevenueEngine
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase35MayaviEcosystemTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var ceoEngine: CeoOrchestrationEngine
    private lateinit var engine: Mayavi35OrchestratorEngine
    private var fakeNowMs: Long = 1_765_000_000_000L

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val marketing = MarketingRevenueEngine(database, clockMs = { fakeNowMs })
        ceoEngine = CeoOrchestrationEngine(database = database, marketingEngine = marketing, firestoreSync = null, clockMs = { fakeNowMs })
        engine = Mayavi35OrchestratorEngine(
            database = database,
            ceoEngine = ceoEngine,
            context = null,
            clockMs = { fakeNowMs }
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `Room MIGRATION_21_22 creates all eight Phase 35 and 36 tables non destructively`() {
        val dbName = "test_migration_21_22_${System.nanoTime()}.db"
        context.deleteDatabase(dbName)
        val callback = object : SupportSQLiteOpenHelper.Callback(21) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS legacy_p34_sentinel (id TEXT PRIMARY KEY NOT NULL, note TEXT NOT NULL)")
                db.execSQL("INSERT INTO legacy_p34_sentinel (id, note) VALUES ('keep_p34', 'Phase 1-34 intact')")
            }
            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(callback)
                .build()
        )
        val sqLiteDb = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_21_22.migrate(sqLiteDb)

        val expectedTables = listOf(
            "phase35_cinema_agents",
            "phase35_production_sessions",
            "phase35_stage_runs",
            "phase35_video_software_modules",
            "phase36_audit_reports",
            "phase36_feature_proposals",
            "phase36_tech_radar",
            "phase36_optimization_repairs"
        )
        for (table in expectedTables) {
            val cursor = sqLiteDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'")
            assertTrue("Expected migrated table $table to exist", cursor.moveToFirst())
            cursor.close()
        }

        val sentinel = sqLiteDb.query("SELECT note FROM legacy_p34_sentinel WHERE id='keep_p34'")
        assertTrue(sentinel.moveToFirst())
        assertEquals("Phase 1-34 intact", sentinel.getString(0))
        sentinel.close()

        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `Catalog seeds exactly 46 Cinema AI Agents across Divisions A to F plus 9 Video SW and 4 BVM modules`() = runBlocking {
        engine.ensureInitialized()
        val agents = database.mayaviCinemaAgentDao().getAll()
        assertEquals(46, agents.size)

        val byDivision = agents.groupBy { it.divisionCode }
        assertEquals(7, byDivision["A"]?.size)
        assertEquals(8, byDivision["B"]?.size)
        assertEquals(7, byDivision["C"]?.size)
        assertEquals(8, byDivision["D"]?.size)
        assertEquals(8, byDivision["E"]?.size)
        assertEquals(8, byDivision["F"]?.size)

        val modules = database.mayaviVideoSoftwareModuleDao().getAll()
        val independentSw = modules.filter { it.category == "INDEPENDENT_SOFTWARE" }
        val bvmRoadmap = modules.filter { it.category == "BVM_ROADMAP" }
        assertEquals(9, independentSw.size)
        assertEquals(4, bvmRoadmap.size)
        assertTrue(independentSw.all { !it.requiresCommercialApi })
        assertTrue(modules.all { !it.isProprietaryModelTrained && !it.isProprietaryModelDeployed })
    }

    @Test
    fun `18-stage One-Click Movie pauses honestly at external GPU stage without fabricating media and supports dry-run assembly`() = runBlocking {
        val created = engine.createOneClickMovieProduction(
            title = "KONARK LEGENDS",
            userIdeaPrompt = "An Odia astrophysicist decodes an ancient temple star map in 2040.",
            productionType = MayaviProductionType.BOLLYWOOD_FILM,
            languageCode = "or",
            languageDisplayName = "Odia",
            operatingMode = CeoOperatingMode.SUPERVISED,
            leadCharacterName = "Surya",
            costumeTheme = "Sambalpuri Cyber-Weave Coat",
            requestPaidGpuRender = false
        )
        assertTrue(created.success)
        val session = created.data!!
        assertEquals(18, session.totalStagesCount)
        assertEquals(1, session.completedStagesCount)
        assertTrue(session.characterConsistencyHonestyNote.contains("cannot be claimed", ignoreCase = true))

        val honestAdvance = engine.advanceProductionWorkflow(session.sessionId, allowSimulatedMediaPlaceholders = false)
        assertTrue(honestAdvance.success)
        assertEquals(8, honestAdvance.data?.completedStagesCount)
        assertEquals("REQUIRES_GPU_RENDER", honestAdvance.data?.exportStatus)

        val stageRuns = database.mayaviAgentStageRunDao().getBySession(session.sessionId)
        assertEquals(18, stageRuns.size)
        val stage9 = stageRuns.first { it.stageIndex == 9 }
        assertEquals("REQUIRES_EXTERNAL_COMPUTE", stage9.status)
        assertEquals("REQUIRES_PAID_GPU", stage9.executionProvenance)

        val dryRun = engine.advanceProductionWorkflow(session.sessionId, allowSimulatedMediaPlaceholders = true)
        assertTrue(dryRun.success)
        assertEquals(18, dryRun.data?.completedStagesCount)
        assertEquals("LOCAL_ASSEMBLY_READY", dryRun.data?.exportStatus)
        assertTrue((dryRun.data?.qcScorePercent ?: 0) >= 90)
    }

    @Test
    fun `Agent collaboration revision conflict tracking Paid GPU Owner approval FFmpeg builder and BVM honesty guard work`() = runBlocking {
        val paidSession = engine.createOneClickMovieProduction(
            title = "MAYAAVI HOLLYWOOD",
            userIdeaPrompt = "Interstellar symphony rescues Earth's oceans.",
            productionType = MayaviProductionType.HOLLYWOOD_FILM,
            languageCode = "en",
            languageDisplayName = "English",
            operatingMode = CeoOperatingMode.SUPERVISED,
            requestPaidGpuRender = true
        )
        assertTrue(paidSession.success)
        assertTrue(paidSession.requiresOwnerApproval)
        assertNotNull(paidSession.data?.ownerApprovalId)
        assertEquals("BLOCKED_AWAITING_OWNER", paidSession.data?.exportStatus)

        val stage2Id = "${paidSession.data!!.sessionId}_s2"
        val revRes = engine.requestAgentRevisionAndDetectConflict(
            stageRunId = stage2Id,
            requestingAgentName = "AI Continuity Supervisor",
            revisionReason = "Act II pacing conflicts with 120-minute runtime target",
            conflictDetected = true
        )
        assertTrue(revRes.success)
        assertEquals("NEEDS_REVISION", revRes.data?.status)
        assertEquals(1, revRes.data?.retryCount)
        assertTrue(revRes.data!!.conflictDetected)

        val ffmpegCmd = engine.buildIndependentFfmpegExportCommand(
            videoInputPath = "/studio/cut.mp4",
            audioInputPath = "/studio/master.wav",
            subtitleSrtPath = "/studio/odia.srt",
            outputMp4Path = "/studio/final_4k.mp4",
            resolutionWidth = 3840,
            resolutionHeight = 2160,
            fps = 24
        )
        assertTrue(ffmpegCmd.contains("libx264"))
        assertTrue(ffmpegCmd.contains("scale=3840:2160"))
        assertTrue(ffmpegCmd.contains("subtitles='/studio/odia.srt'"))
        assertTrue(ffmpegCmd.contains("-movflags +faststart"))

        val runs = database.mayaviAgentStageRunDao().getBySession(paidSession.data!!.sessionId)
        val qcItems = engine.evaluateProductionQuality(runs, paidSession.data!!.title)
        assertEquals(10, qcItems.size)

        val bvmModule = database.mayaviVideoSoftwareModuleDao().getAll().first { it.category == "BVM_ROADMAP" }
        val falseClaim = engine.updateBvmModuleBenchmark(bvmModule.moduleId, "Fake trained claim", claimModelTrained = true)
        assertFalse(falseClaim.success)
        assertTrue(falseClaim.message.contains("Honesty Block"))

        val honestUpdate = engine.updateBvmModuleBenchmark(bvmModule.moduleId, "Local spec verified; 0 paid GPUs", claimModelTrained = false)
        assertTrue(honestUpdate.success)
        assertFalse(honestUpdate.data!!.isProprietaryModelTrained)
        assertFalse(honestUpdate.data!!.isProprietaryModelDeployed)

        ceoEngine.triggerEmergencyStop(true)
        val blocked = engine.createOneClickMovieProduction(
            title = "BLOCKED FILM",
            userIdeaPrompt = "Should be halted by E-Stop",
            productionType = MayaviProductionType.SHORT_FILM,
            languageCode = "hi",
            languageDisplayName = "Hindi"
        )
        assertFalse(blocked.success)
        assertTrue(blocked.message.contains("Emergency Stop"))
    }
}
