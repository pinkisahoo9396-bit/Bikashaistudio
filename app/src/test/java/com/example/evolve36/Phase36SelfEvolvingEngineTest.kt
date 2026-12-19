package com.example.evolve36

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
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
class Phase36SelfEvolvingEngineTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var ceoEngine: CeoOrchestrationEngine
    private lateinit var engine: SelfEvolvingIntelligenceEngine
    private var fakeNowMs: Long = 1_766_000_000_000L

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val marketing = MarketingRevenueEngine(database, clockMs = { fakeNowMs })
        ceoEngine = CeoOrchestrationEngine(database = database, marketingEngine = marketing, firestoreSync = null, clockMs = { fakeNowMs })
        engine = SelfEvolvingIntelligenceEngine(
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
    fun `12-dimension Self-Audit and 10-domain Technology Radar seed honestly with bounded intelligence note`() = runBlocking {
        engine.ensureInitialized()

        val radar = database.selfEvolvingTechRadarDao().getAll()
        assertEquals(10, radar.size)
        assertTrue(radar.all { it.officialSourceReference.isNotBlank() && it.qualityScore in 1..10 })

        val audit = engine.runComprehensiveSelfAudit(verifiedTestsPassed = 530, verifiedTestsFailed = 0)
        assertTrue(audit.success)
        assertEquals(12, audit.data?.dimensionsAuditedCount)
        assertEquals(0, audit.data?.criticalFindingsCount)
        assertTrue(audit.data!!.honestyBoundaryNote.contains("does NOT claim unlimited autonomy", ignoreCase = true))

        val failedAudit = engine.runComprehensiveSelfAudit(verifiedTestsPassed = 528, verifiedTestsFailed = 2)
        assertTrue(failedAudit.success)
        assertTrue((failedAudit.data?.criticalFindingsCount ?: 0) >= 1)
    }

    @Test
    fun `12-stage Upgrade Pipeline enforces failed-test block mandatory Owner approval staged release and Rollback Center`() = runBlocking {
        val created = engine.createFeatureProposal(
            title = "Odia Subtitle Timing Engine",
            description = "Adds syllable-aware Odia SRT timing alignment.",
            businessPurpose = "Improves Odia cinema subtitle readability.",
            technicalDesign = "Pure Kotlin SRT parser behind feature flag ff_odia_srt.",
            dependenciesCsv = "Room v22, Coroutines",
            securityAssessment = "Zero external calls, zero secrets, zero DCL.",
            testPlan = "Unit test + Compose preview.",
            rollbackPlan = "Disable feature flag ff_odia_srt."
        )
        assertTrue(created.success)
        val prop = created.data!!
        assertEquals(DevPermissionLevel.LEVEL_2_SUPERVISED.name, prop.permissionLevel)
        assertEquals(UpgradePipelineStage.CREATE_PROPOSAL.name, prop.pipelineStage)
        assertTrue(prop.requiresOwnerApproval)
        assertFalse(prop.featureFlagEnabled)

        assertEquals(UpgradePipelineStage.GENERATE_CODE.name, engine.advanceUpgradePipelineStage(prop.featureId).data?.pipelineStage)
        assertEquals(UpgradePipelineStage.CREATE_TESTS.name, engine.advanceUpgradePipelineStage(prop.featureId).data?.pipelineStage)
        assertEquals(UpgradePipelineStage.ISOLATED_BUILD.name, engine.advanceUpgradePipelineStage(prop.featureId).data?.pipelineStage)
        assertEquals(UpgradePipelineStage.SECURITY_REVIEW.name, engine.advanceUpgradePipelineStage(prop.featureId).data?.pipelineStage)
        assertEquals(UpgradePipelineStage.REGRESSION_TEST.name, engine.advanceUpgradePipelineStage(prop.featureId).data?.pipelineStage)

        val blockedFail = engine.advanceUpgradePipelineStage(prop.featureId, regressionTestsAllPassed = false)
        assertFalse(blockedFail.success)
        assertTrue(blockedFail.message.contains("never hidden", ignoreCase = true))

        val atOwnerGate = engine.advanceUpgradePipelineStage(prop.featureId, regressionTestsAllPassed = true)
        assertTrue(atOwnerGate.success)
        assertTrue(atOwnerGate.requiresOwnerApproval)
        assertEquals(UpgradePipelineStage.OWNER_APPROVAL.name, atOwnerGate.data?.pipelineStage)
        assertNotNull(atOwnerGate.data?.ownerApprovalId)

        val beforeOwner = engine.advanceUpgradePipelineStage(prop.featureId, regressionTestsAllPassed = true)
        assertFalse(beforeOwner.success)
        assertTrue(beforeOwner.requiresOwnerApproval)

        val approved = engine.approveProposalByOwner(prop.featureId, approved = true)
        assertTrue(approved.success)
        assertEquals(UpgradePipelineStage.BACKUP.name, approved.data?.pipelineStage)
        assertNotNull(approved.data?.backupSnapshotRef)

        val staged = engine.advanceUpgradePipelineStage(prop.featureId)
        assertTrue(staged.success)
        assertEquals(UpgradePipelineStage.STAGED_RELEASE.name, staged.data?.pipelineStage)
        assertTrue(staged.data!!.featureFlagEnabled)

        val monitoring = engine.advanceUpgradePipelineStage(prop.featureId)
        assertTrue(monitoring.success)
        assertEquals(UpgradePipelineStage.HEALTH_MONITORING.name, monitoring.data?.pipelineStage)

        val rolledBack = engine.rollbackRelease(prop.featureId, "Latency regression observed")
        assertTrue(rolledBack.success)
        assertEquals(UpgradePipelineStage.ROLLED_BACK.name, rolledBack.data?.pipelineStage)
        assertFalse(rolledBack.data!!.featureFlagEnabled)
    }

    @Test
    fun `Sensitive core changes auto-classify as Level-3 and 7-step Self-Repair never hides failed isolated tests`() = runBlocking {
        val sensitive = engine.createFeatureProposal(
            title = "Update Payment & Firestore Rules Validator",
            description = "Adds extra Razorpay payment audit field to firestore.rules",
            businessPurpose = "Strengthen billing checks",
            technicalDesign = "Rules + Kotlin check",
            dependenciesCsv = "Firestore",
            securityAssessment = "",
            testPlan = "Firestore emulator rules suite",
            rollbackPlan = "Revert firestore.rules commit"
        )
        assertTrue(sensitive.success)
        assertEquals(DevPermissionLevel.LEVEL_3_OWNER_APPROVAL.name, sensitive.data?.permissionLevel)
        assertTrue(sensitive.data!!.securityAssessment.contains("LEVEL-3", ignoreCase = true))

        val failedRepair = engine.executeSevenStepSelfRepair(
            targetArea = OptimizationTargetArea.MEMORY,
            capturedError = "OOM during 8K frame decode",
            rootCause = "Unbounded bitmap array",
            proposedFix = "Downscale preview buffer",
            beforeMetric = "Peak 512MB",
            afterMetric = "N/A",
            isolatedTestsPassed = false
        )
        assertFalse(failedRepair.success)
        assertEquals("FAILED_ISOLATED", failedRepair.data?.isolatedTestResult)
        assertEquals(4, failedRepair.data?.repairStepIndex)

        val passedRepair = engine.executeSevenStepSelfRepair(
            targetArea = OptimizationTargetArea.MEMORY,
            capturedError = "OOM during 4K frame decode",
            rootCause = "Unbounded bitmap cache",
            proposedFix = "Bounded 64MB LRU cache",
            beforeMetric = "Peak 420MB",
            afterMetric = "Peak 190MB",
            isolatedTestsPassed = true
        )
        assertTrue(passedRepair.success)
        assertTrue(passedRepair.requiresOwnerApproval)
        assertEquals("PASSED_ISOLATED", passedRepair.data?.isolatedTestResult)
        assertEquals(7, passedRepair.data?.repairStepIndex)
        assertNotNull(passedRepair.data?.ownerApprovalId)
    }

    @Test
    fun `All 7 AI CEO natural-language software evolution commands execute cleanly`() = runBlocking {
        val commands = listOf(
            "Analyze the entire BIKASH AI STUDIO application.",
            "Find missing cinema production capabilities.",
            "Research the latest video generation technologies.",
            "Develop a new character consistency feature.",
            "Optimize the video rendering engine.",
            "Run a complete software health audit.",
            "Prepare the next software upgrade."
        )
        for (cmd in commands) {
            val res = engine.executeDevelopmentCommand(cmd)
            assertTrue("Expected command '$cmd' to succeed, got: ${res.message}", res.success)
        }
        assertTrue(database.selfEvolvingAuditReportDao().observeRecent().first().size >= 2)
        assertTrue(database.selfEvolvingFeatureProposalDao().getAll().size >= 2)
    }
}
