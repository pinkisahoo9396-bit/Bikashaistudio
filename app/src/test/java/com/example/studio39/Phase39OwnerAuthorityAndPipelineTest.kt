package com.example.studio39

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.evolve36.SelfEvolvingIntelligenceEngine
import com.example.marketing29.MarketingRevenueEngine
import com.example.mayavi38.Mayavi38DigitalIntelEngine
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
class Phase39OwnerAuthorityAndPipelineTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var ceoEngine: CeoOrchestrationEngine
    private lateinit var engine: Phase39SupremeMovieEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val marketing = MarketingRevenueEngine(database)
        ceoEngine = CeoOrchestrationEngine(database = database, marketingEngine = marketing, firestoreSync = null)
        val evolveEngine = SelfEvolvingIntelligenceEngine(database = database, ceoEngine = ceoEngine, context = null)
        val intelEngine = Mayavi38DigitalIntelEngine(database = database, ceoEngine = ceoEngine, evolveEngine = evolveEngine, context = null)
        engine = Phase39SupremeMovieEngine(
            database = database,
            ceoEngine = ceoEngine,
            evolveEngine = evolveEngine,
            intelEngine = intelEngine,
            context = null
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `All 8 Mandatory Owner Authority Gates block execution until explicit Bikash Kumar Naik approval`() = runBlocking {
        assertEquals(8, OwnerAuthorityGate39.entries.size)

        for (gate in OwnerAuthorityGate39.entries) {
            val queued = engine.requestOwnerAuthorityAction(
                gate = gate,
                actionTitle = "Test ${gate.displayName}",
                impactSummary = gate.defaultImpact,
                estimatedCostLabel = "$500 / High Impact"
            )
            assertTrue(queued.success)
            assertTrue(queued.requiresOwnerApproval)
            val action = queued.data!!
            assertEquals("PENDING_OWNER_APPROVAL", action.status)
            assertNotNull(action.linkedCeoApprovalId)

            val blockedExec = engine.attemptExecuteGatedAction(action.actionId)
            assertFalse("Expected gate ${gate.code} to block unapproved execution", blockedExec.success)
            assertTrue(blockedExec.requiresOwnerApproval)

            val approved = engine.decideOwnerAuthorityAction(action.actionId, approved = true)
            assertTrue(approved.success)
            assertEquals("APPROVED_BY_OWNER", approved.data?.status)

            val executed = engine.attemptExecuteGatedAction(action.actionId)
            assertTrue(executed.success)
            assertTrue(executed.data!!.executedAfterApproval)
        }
    }

    @Test
    fun `Self-Operating Modes and Honesty Guard block simulated video or MP4 export without verified GPU or API backend`() = runBlocking {
        val prod = engine.launchOneClickMovieProduction(
            Phase39MovieRequest(
                movieTitle = "Bharat Odyssey",
                movieIdea = "An epic futuristic odyssey across Indian heritage wonders.",
                genre = "Sci-Fi Adventure",
                language = "Hindi",
                targetDurationMinutes = 140,
                visualStyle = "IMAX",
                targetAudience = "Global",
                characterReferencesSummary = "Verified portraits",
                preferredQuality = "4K",
                operatingMode = StudioOperatingMode.MANUAL
            )
        ).data!!

        // Switch through all 3 modes cleanly
        assertEquals("SUPERVISED", engine.setOperatingMode(prod.productionId, StudioOperatingMode.SUPERVISED).data?.operatingMode)
        assertEquals("AUTONOMOUS", engine.setOperatingMode(prod.productionId, StudioOperatingMode.AUTONOMOUS).data?.operatingMode)

        // Advance locally through Stages 3..6 (Story -> Character DNA -> Costume/Location -> Storyboard)
        for (expectedStage in 3..6) {
            val res = engine.advanceProductionStage(prod.productionId, hasVerifiedExternalGpuOrApi = false)
            assertTrue("Expected local pre-production stage $expectedStage to succeed", res.success)
            assertEquals(expectedStage, res.data?.currentStageIndex)
        }

        // Stage 7 (Cinematic Video Generation) MUST block when no verified external GPU/API backend is connected
        val blockedStage7 = engine.advanceProductionStage(prod.productionId, hasVerifiedExternalGpuOrApi = false)
        assertFalse(blockedStage7.success)
        assertEquals("AWAITING_EXTERNAL_GPU_OR_API", blockedStage7.data?.status)
        assertFalse(blockedStage7.data!!.liveExternalVideoGenerated)
        assertFalse(blockedStage7.data!!.realMp4Exported)
    }

    @Test
    fun `Self-Evolving Studio triggers clean-room research Dev Lab proposal and preserves NOT TRAINED honesty on neural roadmap`() = runBlocking {
        val upgraded = engine.triggerSelfEvolvingStudioUpgrade("VIDEO_GENERATION")
        assertTrue(upgraded.success)
        assertTrue(upgraded.requiresOwnerApproval)
        assertNotNull(upgraded.data)

        val proposals = database.selfEvolvingFeatureProposalDao().getAll()
        assertTrue(proposals.isNotEmpty())
        assertTrue(proposals.all { it.requiresOwnerApproval })

        val labs = database.phase38ProprietaryLabDao().getAll()
        assertEquals(6, labs.size)
        assertTrue(labs.all { !it.isModelTrained && !it.isModelDeployed })
        assertTrue(ceoEngine.observeApprovals().first().isNotEmpty())
    }
}
