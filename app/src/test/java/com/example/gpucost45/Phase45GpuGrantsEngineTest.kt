package com.example.gpucost45

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CinemaAppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase45GpuGrantsEngineTest {

    private lateinit var db: CinemaAppDatabase
    private lateinit var engine: Phase45GpuGrantsEngine

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        engine = Phase45GpuGrantsEngine(db = db, context = null)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun seeds9OfficialProgramsAsFoundWithZeroCostFirstLockedAndOfficialEmail() = runBlocking {
        val control = engine.ensureInitialized()
        val opps = db.phase45GpuOpportunityDao().getAll()

        assertEquals(9, opps.size)
        assertTrue(opps.all { it.honestStatus == GpuHonestStatus.FOUND.name })
        assertTrue(opps.all { it.verifiedApprovedCreditUsd == 0.0 })
        assertEquals("partnership.bikashaistudio@gmail.com", control.officialContactEmail)
        assertTrue(control.zeroCostFirstEnforced)
        assertTrue(control.paidGpuActivationLocked)
        assertEquals(0, control.verifiedFreeGpuConnectedCount)
        assertEquals(0.0, control.verifiedApprovedCreditsUsd, 0.001)
    }

    @Test
    fun eligibilityCheckEvaluatesTruthfulProfileWithoutFabrication() = runBlocking {
        engine.ensureInitialized()
        // Unregistered individual with MVP & email, no public website yet
        val res = engine.runAutomaticEligibilityCheck(
            CompanyEligibilityProfile(
                hasWorkingMvp = true,
                hasPublicWebsite = false,
                isRegisteredLegalEntity = false
            )
        )
        assertTrue(res.isSuccess)
        val opps = db.phase45GpuOpportunityDao().getAll().associateBy { it.programCode }
        assertEquals(GpuHonestStatus.ELIGIBLE.name, opps["GOOGLE_COLAB_FREE"]?.honestStatus)
        assertEquals(GpuHonestStatus.ELIGIBLE.name, opps["MICROSOFT_FOUNDERS_HUB"]?.honestStatus)
        // Cloud startup tiers requiring public website + registered legal entity stay FOUND (not falsely ELIGIBLE)
        assertEquals(GpuHonestStatus.FOUND.name, opps["GCP_STARTUP_CREDITS"]?.honestStatus)
        assertEquals(GpuHonestStatus.FOUND.name, opps["AWS_ACTIVATE_FOUNDERS"]?.honestStatus)
    }

    @Test
    fun prepareApplicationPackageUsesOfficialEmailAndZeroFabricatedClaims() = runBlocking {
        engine.ensureInitialized()
        val draftRes = engine.prepareApplicationPackage("opp45_ms_founders", "CREDIT_APPLICATION")
        assertTrue(draftRes.isSuccess)
        val draft = draftRes.getOrThrow()

        assertEquals("partnership.bikashaistudio@gmail.com", draft.officialContactEmail)
        assertFalse(draft.containsFabricatedClaims)
        assertTrue(draft.bodyContent.contains("Verified Revenue: INR 0.00"))
        assertEquals(GpuHonestStatus.APPLICATION_PREPARED.name, draft.status)
        assertEquals(
            GpuHonestStatus.APPLICATION_PREPARED.name,
            db.phase45GpuOpportunityDao().getById("opp45_ms_founders")?.honestStatus
        )
    }

    @Test
    fun blocksTemporaryColabNotebookFor24x7StreamingAndBlocksPaidGpuWithoutOwnerApproval() = runBlocking {
        engine.ensureInitialized()

        // 1. Colab Free for 24/7 permanent streaming server MUST BE BLOCKED
        val colab24x7 = engine.scheduleComputeWorkload(
            title = "Permanent 24/7 PaAbXstreem Server",
            workloadType = "STREAMING_24X7_SERVER",
            opportunityId = "opp45_colab_free",
            estimatedGpuHours = 24.0,
            estimatedCostInr = 0.0
        ).getOrThrow()
        assertEquals("BLOCKED_POLICY_NO_24X7_NOTEBOOK", colab24x7.status)
        assertTrue(colab24x7.isTemporaryNotebookTarget)
        assertTrue(engine.recoverFailedOrBlockedJob(colab24x7.jobId).isFailure)

        // 2. Paid GPU workload while paidGpuActivationLocked == true MUST BE BLOCKED
        val paidBlocked = engine.scheduleComputeWorkload(
            title = "Paid A100 Cluster Burst",
            workloadType = "FILM_RENDERING",
            opportunityId = "opp45_gcp_startup",
            estimatedGpuHours = 4.0,
            estimatedCostInr = 12000.0
        ).getOrThrow()
        assertEquals("BLOCKED_PAID_REQUIRES_OWNER", paidBlocked.status)

        // 3. Legitimate zero-cost batch workload queues safely with auto-shutdown enabled
        val validBatch = engine.scheduleComputeWorkload(
            title = "AI Serial Micro-Drama Batch Render",
            workloadType = "AI_SERIAL_PRODUCTION",
            opportunityId = "opp45_colab_free",
            estimatedGpuHours = 1.5,
            estimatedCostInr = 0.0
        ).getOrThrow()
        assertEquals("QUEUED_ZERO_COST", validBatch.status)
        assertTrue(validBatch.autoShutdownEnabled)
    }

    @Test
    fun emergencyStopBlocksEligibilityDraftsAndScheduling() = runBlocking {
        engine.ensureInitialized()
        val stopped = engine.setEmergencyStop(true)
        assertTrue(stopped.emergencyStopActive)
        assertTrue(stopped.paidGpuActivationLocked)

        assertTrue(engine.runAutomaticEligibilityCheck().isFailure)
        assertTrue(engine.prepareApplicationPackage("opp45_colab_free").isFailure)
        assertTrue(
            engine.scheduleComputeWorkload("Test", "QUALITY_CONTROL", "opp45_colab_free", 1.0).isFailure
        )
    }
}
