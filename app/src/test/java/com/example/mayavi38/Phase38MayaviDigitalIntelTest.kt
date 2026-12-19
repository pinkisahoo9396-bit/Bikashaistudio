package com.example.mayavi38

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
import kotlinx.coroutines.flow.first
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
class Phase38MayaviDigitalIntelTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var ceoEngine: CeoOrchestrationEngine
    private lateinit var evolveEngine: SelfEvolvingIntelligenceEngine
    private lateinit var engine: Mayavi38DigitalIntelEngine
    private var fakeNowMs: Long = 1_767_000_000_000L

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val marketing = MarketingRevenueEngine(database, clockMs = { fakeNowMs })
        ceoEngine = CeoOrchestrationEngine(
            database = database,
            marketingEngine = marketing,
            firestoreSync = null,
            clockMs = { fakeNowMs }
        )
        evolveEngine = SelfEvolvingIntelligenceEngine(
            database = database,
            ceoEngine = ceoEngine,
            context = null,
            clockMs = { fakeNowMs }
        )
        engine = Mayavi38DigitalIntelEngine(
            database = database,
            ceoEngine = ceoEngine,
            evolveEngine = evolveEngine,
            context = null,
            clockMs = { fakeNowMs }
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `Global AI Radar 11 Capability Domains 10 Open Models across 7 Categories and 6 Proprietary Labs seed honestly`() = runBlocking {
        engine.ensureInitialized()

        val techProfiles = database.phase38AiTechProfileDao().getAll()
        assertEquals(11, techProfiles.size)
        assertTrue(techProfiles.all { it.officialPublicDocUrl.startsWith("https://") })

        val benchmarks = database.phase38CapabilityBenchmarkDao().getAll()
        assertEquals(11, benchmarks.size)
        assertTrue(benchmarks.all { it.bikashReadinessScore in 0..100 && it.evidenceSourceUrl.startsWith("https://") })

        val openModels = database.phase38OpenModelDao().getAll()
        assertEquals(10, openModels.size)
        val categoriesPresent = openModels.map { it.categoryCode }.toSet()
        assertEquals(OpenModelCategory.entries.map { it.code }.toSet(), categoriesPresent)

        val labs = database.phase38ProprietaryLabDao().getAll()
        assertEquals(6, labs.size)
        assertTrue(labs.all { !it.isModelTrained && !it.isModelDeployed })
        val neuralLabs = labs.filter { it.labId != "lab_06_agent_framework" }
        assertEquals(5, neuralLabs.size)
        assertTrue(neuralLabs.all { it.honestyStatusBanner.contains("NOT TRAINED", ignoreCase = true) })

        val addedWatch = engine.addPublicTechnologyWatch(
            organizationName = "Public Research Consortium",
            technologyName = "Open Temporal Consistency Paper",
            category = "EMERGING_RESEARCH",
            officialPublicDocUrl = "https://arxiv.org/abs/2501.00001",
            publicCapabilitiesSummary = "Clean-room study of published temporal attention equations."
        )
        assertTrue(addedWatch.success)
        assertEquals(12, database.phase38AiTechProfileDao().getAll().size)
    }

    @Test
    fun `8-Step Clean-Room Innovation Engine links to BIKASH AI CEO and Dev Lab and requires Owner Approval at Step 8`() = runBlocking {
        val launched = engine.launchCleanRoomInnovationProject(
            capabilityDomainCode = "STORYBOARD_GENERATION",
            title = "Independent Visual Storyboard Shot Graph",
            publicDocReferenceUrl = "https://huggingface.co/docs/diffusers",
            functionalRequirements = "Build original camera angle & shot continuity specification from public references."
        )
        assertTrue(launched.success)
        val created = launched.data!!
        assertEquals(2, created.completedStepsCount)
        assertTrue(created.respectsPatentsAndLicenses)
        assertFalse(created.copiesProprietaryCode)
        assertFalse(created.bypassesSubscriptionsOrKeys)
        assertFalse(created.dynamicCodeLoadingUsed)
        assertNotNull(created.ceoTaskId)
        assertNotNull(created.evolveProposalId)

        var current = created
        for (step in 3..7) {
            val res = engine.advanceCleanRoomProjectStep(created.projectId)
            assertTrue(res.success)
            current = res.data!!
            assertEquals(step, current.completedStepsCount)
            assertEquals("IN_PROGRESS", current.status)
            assertFalse(res.requiresOwnerApproval)
        }

        val finalStep = engine.advanceCleanRoomProjectStep(created.projectId)
        assertTrue(finalStep.success)
        assertTrue(finalStep.requiresOwnerApproval)
        assertEquals(8, finalStep.data?.completedStepsCount)
        assertEquals("AWAITING_OWNER_APPROVAL", finalStep.data?.status)
        assertNotNull(finalStep.data?.ownerApprovalId)

        val approvals = ceoEngine.observeApprovals().first()
        assertTrue(approvals.any { it.approvalId == finalStep.data?.ownerApprovalId && it.status == "PENDING" })
    }

    @Test
    fun `Bikash Proprietary Lab honesty guard blocks false trained claim and Self-Evolution cycle queues Owner approval`() = runBlocking {
        engine.ensureInitialized()

        val blockedClaim = engine.logProprietaryLabExperiment(
            labId = "lab_01_bvm",
            benchmarkNote = "Attempting premature claim",
            attemptClaimTrained = true
        )
        assertFalse(blockedClaim.success)
        assertTrue(blockedClaim.message.contains("Honesty Guard", ignoreCase = true))

        val honestLog = engine.logProprietaryLabExperiment(
            labId = "lab_01_bvm",
            benchmarkNote = "Evaluated Apache-2.0 Mochi-1 & Wan2.1 dataset schema on public spec.",
            attemptClaimTrained = false
        )
        assertTrue(honestLog.success)
        assertEquals(1, honestLog.data?.experimentsLoggedCount)
        assertFalse(honestLog.data!!.isModelTrained)
        assertFalse(honestLog.data!!.isModelDeployed)

        val evo = engine.runSelfEvolutionResearchCycle("VIDEO_GENERATION")
        assertTrue(evo.success)
        assertTrue(evo.requiresOwnerApproval)
        assertNotNull(evo.data?.linkedCeoTaskId)
        assertNotNull(evo.data?.linkedApprovalId)
        assertTrue(evo.data!!.requiresOwnerApprovalForProd)
        assertEquals(1, database.phase38EvolutionCycleDao().observeRecent().first().size)
    }

    @Test
    fun `Room MIGRATION_22_23 creates all 7 Phase 38 tables non-destructively while preserving existing data`() {
        val dbName = "phase38_migration_test.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(22) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS legacy_sentinel (id INTEGER PRIMARY KEY, marker TEXT NOT NULL)")
                        db.execSQL("INSERT INTO legacy_sentinel (id, marker) VALUES (1, 'preserved_v22')")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val rawDb = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_22_23.migrate(rawDb)

        val expectedTables = listOf(
            "phase38_ai_tech_profiles",
            "phase38_capability_benchmarks",
            "phase38_clean_room_projects",
            "phase38_ethical_security_findings",
            "phase38_open_models",
            "phase38_proprietary_labs",
            "phase38_evolution_cycles"
        )
        for (table in expectedTables) {
            rawDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'").use { cursor ->
                assertTrue("Expected table $table after MIGRATION_22_23", cursor.moveToFirst())
            }
        }
        rawDb.query("SELECT marker FROM legacy_sentinel WHERE id = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("preserved_v22", cursor.getString(0))
        }
        rawDb.close()
        helper.close()
        context.deleteDatabase(dbName)
    }
}
