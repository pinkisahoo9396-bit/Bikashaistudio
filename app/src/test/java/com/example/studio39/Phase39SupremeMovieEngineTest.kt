package com.example.studio39

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.evolve36.SelfEvolvingIntelligenceEngine
import com.example.marketing29.MarketingRevenueEngine
import com.example.mayavi38.Mayavi38DigitalIntelEngine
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
class Phase39SupremeMovieEngineTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var ceoEngine: CeoOrchestrationEngine
    private lateinit var engine: Phase39SupremeMovieEngine
    private var fakeNowMs: Long = 1_768_000_000_000L

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val marketing = MarketingRevenueEngine(database, clockMs = { fakeNowMs })
        ceoEngine = CeoOrchestrationEngine(database = database, marketingEngine = marketing, firestoreSync = null, clockMs = { fakeNowMs })
        val evolveEngine = SelfEvolvingIntelligenceEngine(database = database, ceoEngine = ceoEngine, context = null, clockMs = { fakeNowMs })
        val intelEngine = Mayavi38DigitalIntelEngine(database = database, ceoEngine = ceoEngine, evolveEngine = evolveEngine, context = null, clockMs = { fakeNowMs })
        engine = Phase39SupremeMovieEngine(
            database = database,
            ceoEngine = ceoEngine,
            evolveEngine = evolveEngine,
            intelEngine = intelEngine,
            context = null,
            clockMs = { fakeNowMs }
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `All 8 Cinema Divisions 44 specialist roles 15 Studio Modules and 10 Video Pipeline stages seed accurately`() = runBlocking {
        engine.ensureInitialized()

        val roles = database.phase39StudioDepartmentDao().getAll()
        assertEquals(44, roles.size)
        val divisionsPresent = roles.map { it.divisionCode }.toSet()
        assertEquals(CinemaDivision.entries.map { it.code }.toSet(), divisionsPresent)

        val modules = Phase39Catalog.buildUnified15StudioModules()
        assertEquals(15, modules.size)

        val videoStages = database.phase39VideoPipelineStageDao().getAll()
        assertEquals(10, videoStages.size)
        assertTrue(videoStages.any { it.operationalReadiness == "EXTERNAL_GPU_OR_API_REQUIRED" })
        assertTrue(videoStages.any { it.operationalReadiness == "LOCAL_SOFTWARE_READY" })
    }

    @Test
    fun `One-Click Movie Production creates complete Hollywood-Bollywood blueprint 9-attribute Character DNA and 3 QC-gated scenes`() = runBlocking {
        val rejectedBlank = engine.launchOneClickMovieProduction(
            Phase39MovieRequest(
                movieTitle = "Short",
                movieIdea = "Hi",
                genre = "Drama",
                language = "Hindi",
                targetDurationMinutes = 90,
                visualStyle = "2.39:1",
                targetAudience = "Family",
                characterReferencesSummary = "",
                preferredQuality = "4K"
            )
        )
        assertFalse(rejectedBlank.success)

        val launched = engine.launchOneClickMovieProduction(
            Phase39MovieRequest(
                movieTitle = "Agni Konark",
                movieIdea = "A fearless space archaeologist protects an ancient solar relic in a grand Bollywood-Hollywood epic.",
                genre = "Sci-Fi Action Musical",
                language = "Hindi",
                targetDurationMinutes = 135,
                visualStyle = "IMAX Anamorphic",
                targetAudience = "Global Theatrical",
                characterReferencesSummary = "Pending portrait uploads",
                preferredQuality = "4K 24fps Dolby Atmos",
                studioStyle = "BOLLYWOOD_HOLLYWOOD_HYBRID",
                operatingMode = StudioOperatingMode.SUPERVISED
            )
        )
        assertTrue(launched.success)
        val prod = launched.data!!
        assertEquals(15, prod.totalStagesCount)
        assertEquals(6, prod.currentStageIndex)
        assertFalse(prod.liveExternalVideoGenerated)
        assertFalse(prod.realMp4Exported)
        assertNotNull(prod.linkedCeoTaskId)
        assertTrue(prod.storySynopsis.contains("Agni Konark", ignoreCase = true) || prod.storySynopsis.contains("solar relic", ignoreCase = true))

        val characters = database.phase39CharacterContinuityDao().getByProduction(prod.productionId)
        assertEquals(3, characters.size)
        assertTrue(characters.all { it.isIdentityLocked && it.facialFeatures.isNotBlank() && it.characterRelationships.isNotBlank() })

        val scenes = database.phase39SceneQcReviewDao().getByProduction(prod.productionId)
        assertEquals(3, scenes.size)
        assertTrue(scenes.all { !it.qcExecuted && it.approvalStatus == "PENDING_QC" })
    }

    @Test
    fun `Character Consistency Engine tracks all 9 attributes detects continuity drift and requests AI CEO correction`() = runBlocking {
        val prod = engine.launchOneClickMovieProduction(
            Phase39MovieRequest(
                movieTitle = "Midnight Express Mumbai",
                movieIdea = "A detective races across overnight trains to prevent a high-tech heist.",
                genre = "Thriller",
                language = "Hindi",
                targetDurationMinutes = 110,
                visualStyle = "Noir 2.39:1",
                targetAudience = "General",
                characterReferencesSummary = "Pending upload",
                preferredQuality = "4K"
            )
        ).data!!

        val hero = database.phase39CharacterContinuityDao().getByProduction(prod.productionId).first()
        val driftAudit = engine.auditCharacterContinuity(
            characterRecordId = hero.characterRecordId,
            updatedFaceRef = "PENDING_UPLOAD",
            sceneClothingNote = "Wrong costume mismatch in Scene 2"
        )
        assertFalse(driftAudit.success)
        assertTrue((driftAudit.data?.continuityErrorsCount ?: 0) >= 2)
        assertTrue(driftAudit.data!!.correctionRequested)

        val resolvedAudit = engine.auditCharacterContinuity(
            characterRecordId = hero.characterRecordId,
            updatedFaceRef = "Verified Front + Side + 3/4 Portrait Pack",
            sceneClothingNote = "Signature noir trench coat matched to Act I"
        )
        assertTrue(resolvedAudit.success)
        assertEquals(0, resolvedAudit.data?.continuityErrorsCount)
        assertTrue(resolvedAudit.data!!.referenceConditioningSupported)
        assertFalse(resolvedAudit.data!!.correctionRequested)
    }

    @Test
    fun `8-Point Scene Quality Control blocks unverified approval proposes revisions on defects and approves only after 8 of 8 pass`() = runBlocking {
        val prod = engine.launchOneClickMovieProduction(
            Phase39MovieRequest(
                movieTitle = "Monsoon Symphony",
                movieIdea = "Two rival classical musicians unite during a historic rain festival in Odisha.",
                genre = "Musical Drama",
                language = "Odia",
                targetDurationMinutes = 125,
                visualStyle = "Golden Hour Anamorphic",
                targetAudience = "Global Family",
                characterReferencesSummary = "Verified Hero & Heroine Portraits",
                preferredQuality = "4K"
            )
        ).data!!

        val scene1 = database.phase39SceneQcReviewDao().getByProduction(prod.productionId).first()

        // 1. Approval without actual QC check MUST be blocked
        val unverifiedApprove = engine.approveSceneAfterQc(scene1.qcReviewId)
        assertFalse(unverifiedApprove.success)
        assertTrue(unverifiedApprove.message.contains("without running an actual 8-point Quality Control", ignoreCase = true))

        // 2. QC with defects generates revision proposal and still blocks approval
        val failedQc = engine.runSceneQualityControl(
            qcReviewId = scene1.qcReviewId,
            checklist = SceneQcChecklistInput(dialogueSyncPassed = false, lightingConsistencyPassed = false)
        )
        assertFalse(failedQc.success)
        assertEquals(75, failedQc.data?.qcScorePercent)
        assertEquals("REVISION_REQUESTED", failedQc.data?.approvalStatus)
        assertTrue(failedQc.data!!.revisionProposal.contains("Dialogue Synchronization"))

        val stillBlocked = engine.approveSceneAfterQc(scene1.qcReviewId)
        assertFalse(stillBlocked.success)

        // 3. Re-running QC with 8/8 passing enables formal approval
        val passedQc = engine.runSceneQualityControl(scene1.qcReviewId, SceneQcChecklistInput())
        assertTrue(passedQc.success)
        assertEquals(100, passedQc.data?.qcScorePercent)

        val approved = engine.approveSceneAfterQc(scene1.qcReviewId)
        assertTrue(approved.success)
        assertEquals("APPROVED", approved.data?.approvalStatus)
    }

    @Test
    fun `Room MIGRATION_23_24 creates all 6 Phase 39 tables non-destructively while preserving v23 data`() {
        val dbName = "phase39_migration_test.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(23) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS phase38_sentinel (id INTEGER PRIMARY KEY, marker TEXT NOT NULL)")
                        db.execSQL("INSERT INTO phase38_sentinel (id, marker) VALUES (1, 'preserved_v23')")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val rawDb = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_23_24.migrate(rawDb)

        val expectedTables = listOf(
            "phase39_studio_departments",
            "phase39_movie_productions",
            "phase39_character_continuity",
            "phase39_scene_qc_reviews",
            "phase39_video_pipeline_stages",
            "phase39_owner_authority_actions"
        )
        for (table in expectedTables) {
            rawDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'").use { cursor ->
                assertTrue("Expected table $table after MIGRATION_23_24", cursor.moveToFirst())
            }
        }
        rawDb.query("SELECT marker FROM phase38_sentinel WHERE id = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("preserved_v23", cursor.getString(0))
        }
        rawDb.close()
        helper.close()
        context.deleteDatabase(dbName)
    }
}
