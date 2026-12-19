package com.example.ceo33

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.TestListenableWorkerBuilder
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
class Phase33AiCeoCommandTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var marketingEngine: MarketingRevenueEngine
    private lateinit var ceoEngine: CeoOrchestrationEngine
    private var fixedClockMs: Long = 1_765_100_000_000L

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        marketingEngine = MarketingRevenueEngine(database, clockMs = { fixedClockMs })
        ceoEngine = CeoOrchestrationEngine(
            database = database,
            marketingEngine = marketingEngine,
            firestoreSync = null,
            clockMs = { fixedClockMs }
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `initializes all 12 AI departments A through L locked to ROUTINE_OPERATIONS_ONLY and 10 vision goals`() = runBlocking {
        ceoEngine.ensureInitialized()

        val depts = database.aiCompanyDepartmentDao().getAll()
        assertEquals(12, depts.size)
        assertEquals(listOf("A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L"), depts.map { it.code })
        assertTrue(depts.all { it.permissionBoundary == "ROUTINE_OPERATIONS_ONLY" })
        assertEquals(10, Phase33Catalog.tenStrategicGoals.size)
        assertTrue(Phase33Catalog.tenStrategicGoals.any { it.title.contains("BIKASH VISION VIDEO MODEL") })
    }

    @Test
    fun `natural language command interpreter routes owner commands to appropriate departments and executes queue`() = runBlocking {
        ceoEngine.ensureInitialized()

        val cmd1 = ceoEngine.executeOwnerNaturalLanguageCommand("Start marketing campaign for this week")
        assertTrue(cmd1.success)
        assertTrue(cmd1.routedDepartments.contains(AiDepartmentId.AI_MARKETING))
        assertTrue(cmd1.routedDepartments.contains(AiDepartmentId.AI_SALES))
        assertEquals(2, cmd1.createdTaskIds.size)

        val cmd2 = ceoEngine.executeOwnerNaturalLanguageCommand("Check our independent video engine progress")
        assertTrue(cmd2.success)
        assertTrue(cmd2.routedDepartments.contains(AiDepartmentId.AI_VIDEO_RESEARCH))

        val cmd3 = ceoEngine.executeOwnerNaturalLanguageCommand("Prepare partnership proposals for AI companies")
        assertTrue(cmd3.success)
        assertTrue(cmd3.routedDepartments.contains(AiDepartmentId.AI_GLOBAL_PARTNERSHIPS))

        val cmd4 = ceoEngine.executeOwnerNaturalLanguageCommand("Analyze this month's revenue and expenses")
        assertTrue(cmd4.success)
        assertTrue(cmd4.routedDepartments.contains(AiDepartmentId.AI_FINANCE))

        val cmd5 = ceoEngine.executeOwnerNaturalLanguageCommand("Inspect app bugs and prepare an update")
        assertTrue(cmd5.success)
        assertTrue(cmd5.routedDepartments.contains(AiDepartmentId.AI_SOFTWARE_DEV))

        val cmd6 = ceoEngine.executeOwnerNaturalLanguageCommand("Generate today's company performance report")
        assertTrue(cmd6.success)
        assertTrue(cmd6.routedDepartments.contains(AiDepartmentId.AI_CTO))

        // In default SUPERVISED mode, all 8 routed routine tasks (including dependent child tasks) auto-complete
        val allTasks = database.aiCeoTaskDao().getAll()
        assertEquals(8, allTasks.size)
        assertEquals(8, allTasks.count { it.status == "COMPLETED" })
        assertTrue(database.aiAgentMessageDao().getRecent().isNotEmpty())

        // In MANUAL mode, every command waits in AWAITING_OWNER_APPROVAL until Owner approves it
        assertTrue(ceoEngine.setOperatingMode(CeoOperatingMode.MANUAL).success)
        val manualCmd = ceoEngine.executeOwnerNaturalLanguageCommand("Prepare Q3 global expansion strategy brief")
        assertTrue(manualCmd.success)
        val manualTask = database.aiCeoTaskDao().getAll().first { it.taskId == manualCmd.createdTaskIds.first() }
        assertEquals("AWAITING_OWNER_APPROVAL", manualTask.status)
        assertNotNull(manualTask.approvalId)
        assertEquals(0, ceoEngine.processReadyTaskQueue()) // Cannot run before Owner approves

        // Owner approves -> task transitions to QUEUED -> executes cleanly
        assertTrue(ceoEngine.decideOwnerApproval(manualTask.approvalId!!, approved = true, decisionNote = "Proceed").success)
        assertEquals(1, ceoEngine.processReadyTaskQueue())
        assertEquals(9, database.aiCeoTaskDao().getAll().count { it.status == "COMPLETED" })
    }

    @Test
    fun `task deduplication dependency unlocking and safe failure retry escalation work reliably`() = runBlocking {
        ceoEngine.ensureInitialized()

        // Duplicate prevention via dedupKey
        val first = ceoEngine.assignTask(
            departmentId = AiDepartmentId.AI_CTO.id,
            title = "Architecture Audit",
            instruction = "Audit all engines",
            priority = TaskPriority.HIGH,
            dedupKey = "unique_audit_key"
        )
        assertTrue(first.success)
        val duplicate = ceoEngine.assignTask(
            departmentId = AiDepartmentId.AI_CTO.id,
            title = "Architecture Audit Duplicate",
            instruction = "Audit all engines again",
            priority = TaskPriority.HIGH,
            dedupKey = "unique_audit_key"
        )
        assertFalse(duplicate.success)
        assertTrue(duplicate.message.contains("Duplicate", ignoreCase = true))

        // Dependent task stays WAITING_DEPENDENCY until prerequisite completes
        val child = ceoEngine.assignTask(
            departmentId = AiDepartmentId.AI_QUALITY_ASSURANCE.id,
            title = "Post-Audit QA Verification",
            instruction = "Verify after audit",
            priority = TaskPriority.NORMAL,
            dedupKey = "qa_child_task",
            dependsOnTaskId = first.data!!.taskId
        )
        assertTrue(child.success)
        assertEquals("WAITING_DEPENDENCY", child.data?.status)

        // Safe retry & escalation on repeated failures
        val fail1 = ceoEngine.recordTaskFailureAndRecover(first.data!!.taskId, "Transient network timeout")
        assertTrue(fail1.success)
        assertEquals("RETRYING", fail1.data?.status)
        assertEquals(1, fail1.data?.retryCount)

        val fail2 = ceoEngine.recordTaskFailureAndRecover(first.data!!.taskId, "Second transient failure")
        assertTrue(fail2.success)
        assertEquals("RETRYING", fail2.data?.status)

        val fail3 = ceoEngine.recordTaskFailureAndRecover(first.data!!.taskId, "Third transient failure")
        assertTrue(fail3.success)
        assertEquals("RETRYING", fail3.data?.status)
        assertEquals(3, fail3.data?.retryCount)

        val fail4 = ceoEngine.recordTaskFailureAndRecover(first.data!!.taskId, "Exhausted retries")
        assertFalse(fail4.success)
        assertEquals("FAILED", fail4.data?.status)
    }

    @Test
    fun `all 8 owner approval categories queue pending decisions and block privilege self escalation`() = runBlocking {
        ceoEngine.ensureInitialized()

        // All 10 governance approval categories exist (8 from Phase 33 + 2 added in Phase 34)
        assertEquals(10, OwnerApprovalCategory.entries.size)

        val approvalReq = ceoEngine.requestOwnerApproval(
            category = OwnerApprovalCategory.SHARE_ISSUANCE,
            departmentId = AiDepartmentId.AI_FINANCE.id,
            title = "Authorize Seed Equity Term Sheet",
            details = "Strictly requires Owner Bikash Kumar Naik sign-off",
            riskAssessment = "Corporate ownership impact",
            estimatedFinancialImpactUsd = 50000.0
        )
        assertTrue(approvalReq.success)
        assertTrue(approvalReq.requiresOwnerApproval)
        assertEquals("PENDING", approvalReq.data?.status)

        // Decide approval -> APPROVED, second decision must be blocked
        val decided = ceoEngine.decideOwnerApproval(approvalReq.data!!.approvalId, approved = true, decisionNote = "Owner verified")
        assertTrue(decided.success)
        assertEquals("APPROVED", decided.data?.status)
        assertEquals("Bikash Kumar Naik", decided.data?.decidedBy)

        val reDecide = ceoEngine.decideOwnerApproval(approvalReq.data!!.approvalId, approved = false)
        assertFalse(reDecide.success)

        // Anti-privilege-escalation guard
        val escalation = ceoEngine.attemptAgentPrivilegeSelfEscalation(
            departmentId = AiDepartmentId.AI_MARKETING.id,
            requestedPrivilege = "UNLIMITED_AD_SPEND"
        )
        assertFalse(escalation.success)
        val logs = database.aiCeoAuditLogDao().getRecent()
        assertTrue(logs.any { it.actionType == "PRIVILEGE_ESCALATION_BLOCKED" && it.severity == "CRITICAL" })
    }

    @Test
    fun `Phase 32 software self improvement creates isolated branch and waits for owner approval before deployment`() = runBlocking {
        ceoEngine.ensureInitialized()

        val proposal = ceoEngine.createSoftwareImprovementProposal(
            targetModule = "AudioLipSyncEngine",
            detectedIssueSummary = "High buffer latency on 48kHz stereo export",
            proposedFixSummary = "Switch to chunked PCM ring buffer",
            automatedTestStatus = "PASSED_LOCAL"
        )
        assertTrue(proposal.success)
        assertTrue(proposal.requiresOwnerApproval)
        val item = proposal.data!!
        assertTrue(item.isolatedBranchName.startsWith("feature/ai-ceo-"))
        assertFalse(item.ownerApprovedForProduction)
        assertNotNull(item.approvalId)

        // Owner approves -> unlocks production deployment readiness
        val approved = ceoEngine.decideOwnerApproval(item.approvalId!!, approved = true, decisionNote = "Ship to staging")
        assertTrue(approved.success)
        val updatedProposal = database.aiSoftwareImprovementDao().getAll().first { it.proposalId == item.proposalId }
        assertTrue(updatedProposal.ownerApprovedForProduction)
        assertEquals("APPROVED_READY_TO_DEPLOY", updatedProposal.status)
    }

    @Test
    fun `emergency stop global pause department pause operating modes and BI provenance separation work end to end`() = runBlocking {
        ceoEngine.ensureInitialized()

        // Operating modes
        assertTrue(ceoEngine.setOperatingMode(CeoOperatingMode.MANUAL).success)
        assertEquals("MANUAL", database.aiCeoCompanyConfigDao().getConfig()?.operatingMode)
        assertTrue(ceoEngine.setOperatingMode(CeoOperatingMode.AUTONOMOUS).success)

        // Department pause
        val pausedDept = ceoEngine.toggleDepartmentPause(AiDepartmentId.AI_MARKETING.id)
        assertTrue(pausedDept.success)
        assertEquals("PAUSED", pausedDept.data?.status)

        // Global pause blocks natural language commands
        assertTrue(ceoEngine.setGlobalAiPaused(true).success)
        val blockedByPause = ceoEngine.executeOwnerNaturalLanguageCommand("Start marketing campaign")
        assertFalse(blockedByPause.success)

        // Emergency stop pauses all departments and stops marketing campaigns
        assertTrue(ceoEngine.triggerEmergencyStop(true).success)
        assertTrue(database.aiCompanyDepartmentDao().getAll().all { it.status == "STOPPED" })
        assertTrue(database.marketingOwnerPolicyDao().getPolicy()?.campaignsStopped == true)

        // Reset emergency stop restores departments
        assertTrue(ceoEngine.triggerEmergencyStop(false).success)
        assertTrue(database.aiCompanyDepartmentDao().getAll().all { it.status == "ACTIVE" })

        // BI Report separates VERIFIED_ACTUAL, ESTIMATE, and FORECAST
        val report = ceoEngine.generateExecutiveBiReport("MONTHLY")
        assertEquals("MONTHLY", report.periodType)
        assertEquals(0.0, report.verifiedRevenueUsd, 0.001)
        assertTrue(report.executiveSummary.contains("[VERIFIED ACTUAL]"))
        assertTrue(report.executiveSummary.contains("[ESTIMATE]"))
        assertTrue(report.executiveSummary.contains("[FORECAST]"))
    }

    @Test
    fun `WorkManager CeoTaskOrchestratorWorker executes safely and returns success`() = runBlocking {
        val worker = TestListenableWorkerBuilder<CeoTaskOrchestratorWorker>(context).build()
        val result = worker.doWork()
        assertEquals(androidx.work.ListenableWorker.Result.success(), result)
    }
}
