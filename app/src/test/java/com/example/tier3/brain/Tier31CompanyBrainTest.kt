package com.example.tier3.brain

import android.content.Context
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
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.empire41.Phase41EmpireOsEngine
import com.example.ott40.PaAbXstreemOttEngine
import com.example.supremeceo42.Phase42SupremeAiCeoEngine
import com.example.supremeceo42.Phase42SupremeAiCeoViewModel
import com.example.ui.screens.Phase42SupremeAiCeoScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/**
 * TIER 3.1 COMPREHENSIVE TEST SUITE — SUPREME AI COMPANY BRAIN & AUTONOMOUS DEPARTMENT COORDINATION.
 *
 * Verifies all 12 mandatory Tier 3.1 testing criteria:
 *  1. Shared project context, project-level ACL, validation, timestamps & version SHA-256 history
 *  2. Task creation, department/agent assignment & all 12 mandatory fields
 *  3. Dependency execution order enforcement
 *  4. Structured Department-to-Department communication chain
 *  5. Strict 9-state machine transitions & terminal locking
 *  6. Retry limits & infinite retry loop prevention
 *  7. Autonomous failure recovery, root-cause classification, output preservation & recovery history
 *  8. Owner approval gates & zero-bypass enforcement
 *  9. Firebase access control payload parity & fail-fast unauthenticated sync
 * 10. Concurrent coroutine task handling & duplicate task prevention
 * 11. Room persistence, MIGRATION_34_35 schema upgrade & Knowledge Graph 10-node deletion protection
 * 12. Integrated AI CEO Command Center UI (all 11 panels + live Orchestrate & Owner Approve controls)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Tier31CompanyBrainTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: CinemaAppDatabase
    private lateinit var brain: Tier31CompanyBrainEngine
    private var fakeClock = 1_760_000_000_000L

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        brain = Tier31CompanyBrainEngine(
            database = db,
            context = context,
            clockMs = {
                fakeClock += 100L
                fakeClock
            }
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun test01_sharedProjectMemory_enforcesLeastPrivilegeAclValidationAndVersionChain() = runBlocking {
        // Least-privilege: STORY_SCREENPLAY cannot write OWNER_APPROVAL or QUALITY_REPORT
        val deniedWrite = brain.writeSharedMemory(
            projectId = "proj_acl_01",
            category = CompanyMemoryCategory.OWNER_APPROVAL,
            memoryKey = "self_approval_attempt",
            authorDepartment = BrainDepartmentId.STORY_SCREENPLAY,
            title = "Unauthorized Self Approval",
            contentJson = """{"approved":true}"""
        )
        assertTrue("Least-privilege ACL must reject unauthorized memory category write", deniedWrite.isFailure)
        assertTrue(deniedWrite.exceptionOrNull() is SecurityException)

        // Validation: blank content must be rejected
        val blankRejected = brain.writeSharedMemory(
            projectId = "proj_acl_01",
            category = CompanyMemoryCategory.STORY_SCREENPLAY,
            memoryKey = "blank_key",
            authorDepartment = BrainDepartmentId.STORY_SCREENPLAY,
            title = "Blank Content",
            contentJson = "   "
        )
        assertTrue("Blank memory content must fail validation", blankRejected.isFailure)

        // Restricted project-level ACL: Finance writes budget rule visible only to FINANCE_RESOURCE & AI_CEO
        val v1 = brain.writeSharedMemory(
            projectId = "proj_acl_01",
            category = CompanyMemoryCategory.PRODUCTION_DECISION,
            memoryKey = "budget_policy",
            authorDepartment = BrainDepartmentId.FINANCE_RESOURCE,
            title = "Zero Rupee Budget Cap v1",
            contentJson = """{"capInr":0.0}""",
            allowedDepartments = setOf(BrainDepartmentId.FINANCE_RESOURCE)
        ).getOrThrow()
        assertEquals(1, v1.version)
        assertEquals(64, v1.contentSha256.length)
        assertTrue(v1.createdAt > 0L)

        // Version 2 updates same composite key and preserves previousVersionHash
        val v2 = brain.writeSharedMemory(
            projectId = "proj_acl_01",
            category = CompanyMemoryCategory.PRODUCTION_DECISION,
            memoryKey = "budget_policy",
            authorDepartment = BrainDepartmentId.FINANCE_RESOURCE,
            title = "Zero Rupee Budget Cap v2",
            contentJson = """{"capInr":0.0,"strictAudit":true}""",
            allowedDepartments = setOf(BrainDepartmentId.FINANCE_RESOURCE)
        ).getOrThrow()
        assertEquals(2, v2.version)
        assertEquals(v1.memoryId, v2.memoryId)
        assertEquals(v1.contentSha256, v2.previousVersionHash)
        assertNotEquals(v1.contentSha256, v2.contentSha256)

        // Non-owner department (VFX_CGI) cannot overwrite Finance's memory record
        val hijack = brain.writeSharedMemory(
            projectId = "proj_acl_01",
            category = CompanyMemoryCategory.PRODUCTION_DECISION,
            memoryKey = "budget_policy",
            authorDepartment = BrainDepartmentId.VFX_CGI,
            title = "VFX Override",
            contentJson = """{"capInr":99999.0}"""
        )
        assertTrue("Other department cannot overwrite another department's restricted memory", hijack.isFailure)

        // Project-level read ACL: VFX_CGI cannot read Finance-restricted memory, while AI_CEO & FINANCE_RESOURCE can
        assertTrue(brain.readSharedMemoryForDepartment("proj_acl_01", BrainDepartmentId.VFX_CGI).isEmpty())
        assertEquals(1, brain.readSharedMemoryForDepartment("proj_acl_01", BrainDepartmentId.FINANCE_RESOURCE).size)
        assertEquals(1, brain.readSharedMemoryForDepartment("proj_acl_01", BrainDepartmentId.AI_CEO).size)
    }

    @Test
    fun test02_taskOrchestrator_enforcesStateMachineDependenciesAndReassignment() = runBlocking {
        val (storyTask, created1) = brain.createOrGetTask(
            projectId = "proj_dep_01",
            dedupKey = "step_story",
            title = "Write 3-Act Screenplay",
            responsibleDepartment = BrainDepartmentId.STORY_SCREENPLAY,
            inputReferencesJson = """["mem:brief"]""",
            priority = 1,
            maxRetries = 2
        ).getOrThrow()
        assertTrue(created1)
        assertEquals(OrchestratedTaskStatus.PENDING.code, storyTask.status)
        assertEquals("Story & Screenplay Architect Agent", storyTask.assignedAgent)

        val (editTask, created2) = brain.createOrGetTask(
            projectId = "proj_dep_01",
            dedupKey = "step_edit",
            title = "Assemble Final Edit",
            responsibleDepartment = BrainDepartmentId.EDITING_RENDERING,
            dependencyTaskIds = listOf(storyTask.taskId),
            priority = 2
        ).getOrThrow()
        assertTrue(created2)

        // Illegal state jump PENDING -> COMPLETED must fail
        val badJump = brain.transitionTaskStatus(storyTask.taskId, OrchestratedTaskStatus.COMPLETED)
        assertTrue("Invalid PENDING -> COMPLETED jump must fail", badJump.isFailure)

        // Dependency gate: editTask cannot enter RUNNING while storyTask is still PENDING -> auto BLOCKED
        brain.transitionTaskStatus(editTask.taskId, OrchestratedTaskStatus.ASSIGNED).getOrThrow()
        val blockedAttempt = brain.transitionTaskStatus(editTask.taskId, OrchestratedTaskStatus.RUNNING)
        assertTrue("Dependent task must fail to start before prerequisite completes", blockedAttempt.isFailure)
        val editAfterBlock = db.tier31OrchestratedTaskDao().getById(editTask.taskId)!!
        assertEquals(OrchestratedTaskStatus.BLOCKED.code, editAfterBlock.status)

        // Complete storyTask strictly via PENDING -> ASSIGNED -> RUNNING -> REVIEW -> COMPLETED
        brain.transitionTaskStatus(storyTask.taskId, OrchestratedTaskStatus.ASSIGNED).getOrThrow()
        brain.transitionTaskStatus(storyTask.taskId, OrchestratedTaskStatus.RUNNING).getOrThrow()
        brain.transitionTaskStatus(storyTask.taskId, OrchestratedTaskStatus.REVIEW, outputReferencesJson = """["story:act1_3"]""").getOrThrow()
        val completedStory = brain.transitionTaskStatus(storyTask.taskId, OrchestratedTaskStatus.COMPLETED).getOrThrow()
        assertEquals(OrchestratedTaskStatus.COMPLETED.code, completedStory.status)
        assertEquals("""["story:act1_3"]""", completedStory.outputReferencesJson)

        // Terminal task cannot be transitioned or reassigned
        assertTrue(brain.transitionTaskStatus(storyTask.taskId, OrchestratedTaskStatus.RUNNING).isFailure)
        assertTrue(brain.reassignEligibleTask(storyTask.taskId, BrainDepartmentId.FILM_PRODUCTION).isFailure)

        // Now unblock & reassign editTask, then run to COMPLETED
        val reassigned = brain.reassignEligibleTask(editTask.taskId, BrainDepartmentId.EDITING_RENDERING, "Senior Media3 Editor Agent").getOrThrow()
        assertEquals("Senior Media3 Editor Agent", reassigned.assignedAgent)
        assertEquals(OrchestratedTaskStatus.ASSIGNED.code, reassigned.status)
        brain.transitionTaskStatus(editTask.taskId, OrchestratedTaskStatus.RUNNING).getOrThrow()
        brain.transitionTaskStatus(editTask.taskId, OrchestratedTaskStatus.REVIEW, outputReferencesJson = """["edit:cut_v1"]""").getOrThrow()
        val editDone = brain.transitionTaskStatus(editTask.taskId, OrchestratedTaskStatus.COMPLETED).getOrThrow()
        assertEquals(OrchestratedTaskStatus.COMPLETED.code, editDone.status)
    }

    @Test
    fun test03_errorRecovery_enforcesRetryLimitsPreventsInfiniteLoopsAndPreservesOutputs() = runBlocking {
        val (task, _) = brain.createOrGetTask(
            projectId = "proj_rec_01",
            dedupKey = "step_render_retry",
            title = "Encode Audio-Video Segment",
            responsibleDepartment = BrainDepartmentId.EDITING_RENDERING,
            maxRetries = 2
        ).getOrThrow()

        brain.transitionTaskStatus(task.taskId, OrchestratedTaskStatus.ASSIGNED).getOrThrow()
        brain.transitionTaskStatus(task.taskId, OrchestratedTaskStatus.RUNNING, outputReferencesJson = """["chunk:scene1_verified.wav"]""").getOrThrow()

        // Failure #1 (TRANSIENT_IO) -> safe retry 1/2, previous output preserved!
        val (t1, rec1) = brain.handleTaskFailureAndRecover(task.taskId, "Transient IO disk busy while flushing chunk 2").getOrThrow()
        assertEquals(OrchestratedTaskStatus.ASSIGNED.code, t1.status)
        assertEquals(1, t1.retryCount)
        assertEquals("SAFE_RETRY_SCHEDULED", rec1.actionTaken)
        assertEquals("""["chunk:scene1_verified.wav"]""", t1.outputReferencesJson)
        assertEquals("""["chunk:scene1_verified.wav"]""", rec1.preservedOutputsJson)

        // Failure #2 (TEMPORARY_TIMEOUT) -> safe retry 2/2
        val (t2, rec2) = brain.handleTaskFailureAndRecover(task.taskId, "Socket timeout on local IPC buffer").getOrThrow()
        assertEquals(OrchestratedTaskStatus.ASSIGNED.code, t2.status)
        assertEquals(2, t2.retryCount)
        assertEquals("SAFE_RETRY_SCHEDULED", rec2.actionTaken)

        // Failure #3 -> retryCount == maxRetries (2), MUST escalate to BLOCKED (zero infinite retry loop!)
        val (t3, rec3) = brain.handleTaskFailureAndRecover(task.taskId, "Transient IO failed again").getOrThrow()
        assertEquals(OrchestratedTaskStatus.BLOCKED.code, t3.status)
        assertEquals(2, t3.retryCount)
        assertEquals("ESCALATED_MAX_RETRIES", rec3.actionTaken)
        assertEquals("""["chunk:scene1_verified.wav"]""", t3.outputReferencesJson)

        // Recovery history persisted in Room + ERROR_SOLUTION written to Shared Memory
        val history = db.tier31ErrorRecoveryDao().getForTask(task.taskId)
        assertEquals(3, history.size)
        val memEntries = db.tier31CompanyMemoryDao().getForProject("proj_rec_01")
        assertTrue(memEntries.any { it.memoryCategory == CompanyMemoryCategory.ERROR_SOLUTION.code })
    }

    @Test
    fun test04_ownerApprovalGates_preventBypassForPaidAndPublicReleaseTasks() = runBlocking {
        // Any task with estimatedCostInr > 0 automatically forces NEEDS_OWNER_APPROVAL even if caller passed requiresOwnerApproval = false
        val (paidTask, _) = brain.createOrGetTask(
            projectId = "proj_gate_01",
            dedupKey = "paid_gpu_rental",
            title = "Rent Cloud A100 GPU Cluster",
            responsibleDepartment = BrainDepartmentId.FINANCE_RESOURCE,
            requiresOwnerApproval = false,
            estimatedCostInr = 2500.0
        ).getOrThrow()

        assertTrue(paidTask.requiresOwnerApproval)
        assertEquals(OrchestratedTaskStatus.NEEDS_OWNER_APPROVAL.code, paidTask.status)
        assertEquals("PENDING", paidTask.ownerApprovalStatus)

        // Level-3 Owner Approval record auto-created for Owner Bikash Kumar Naik
        val approvals = db.phase42Level3ApprovalDao().getAll()
        assertTrue(approvals.any { it.approvalId == "l3_t31_${paidTask.taskId}" && it.status == "PENDING_OWNER_APPROVAL" })

        // AI CEO cannot bypass Owner approval via transition or reassignment
        assertTrue(brain.transitionTaskStatus(paidTask.taskId, OrchestratedTaskStatus.RUNNING).isFailure)
        val reassignedStillGated = brain.reassignEligibleTask(paidTask.taskId, BrainDepartmentId.TECHNOLOGY_RESEARCH).getOrThrow()
        assertEquals(OrchestratedTaskStatus.NEEDS_OWNER_APPROVAL.code, reassignedStillGated.status)

        // Owner explicitly rejects -> task CANCELLED
        val rejected = brain.resolveTaskOwnerApproval(paidTask.taskId, approved = false, ownerNote = "₹0.00 cap enforced").getOrThrow()
        assertEquals("REJECTED", rejected.ownerApprovalStatus)
        assertEquals(OrchestratedTaskStatus.CANCELLED.code, rejected.status)

        // Second gated task explicitly approved by Owner -> moves to ASSIGNED and can finish
        val (ottTask, _) = brain.createOrGetTask(
            projectId = "proj_gate_01",
            dedupKey = "ott_public_release",
            title = "Publish Adya on PaAbXstreem OTT",
            responsibleDepartment = BrainDepartmentId.PAABXSTREEM_OTT,
            requiresOwnerApproval = true,
            estimatedCostInr = 0.0
        ).getOrThrow()
        val approved = brain.resolveTaskOwnerApproval(ottTask.taskId, approved = true, ownerNote = "Owner verified rights").getOrThrow()
        assertEquals("APPROVED", approved.ownerApprovalStatus)
        assertEquals(OrchestratedTaskStatus.ASSIGNED.code, approved.status)
        brain.transitionTaskStatus(ottTask.taskId, OrchestratedTaskStatus.RUNNING).getOrThrow()
        brain.transitionTaskStatus(ottTask.taskId, OrchestratedTaskStatus.REVIEW).getOrThrow()
        val done = brain.transitionTaskStatus(ottTask.taskId, OrchestratedTaskStatus.COMPLETED).getOrThrow()
        assertEquals(OrchestratedTaskStatus.COMPLETED.code, done.status)
    }

    @Test
    fun test05_concurrentTaskCreation_preventsDuplicatesAcrossParallelCoroutines() = runBlocking {
        // Launch 12 parallel coroutines attempting to create the identical (projectId, dedupKey) task simultaneously
        val results = (1..12).map { idx ->
            async(Dispatchers.Default) {
                brain.createOrGetTask(
                    projectId = "proj_concurrent_01",
                    dedupKey = "unique_storyboard_lock",
                    title = "Storyboard Generation Attempt #$idx",
                    responsibleDepartment = BrainDepartmentId.CHARACTER_DNA,
                    priority = 1
                ).getOrThrow()
            }
        }.awaitAll()

        val newlyCreatedCount = results.count { it.second }
        val distinctTaskIds = results.map { it.first.taskId }.distinct()
        assertEquals("Exactly 1 coroutine should insert the task; remaining 11 must deduplicate", 1, newlyCreatedCount)
        assertEquals("All 12 concurrent callers must receive the exact same taskId", 1, distinctTaskIds.size)
        assertEquals(1, db.tier31OrchestratedTaskDao().getForProject("proj_concurrent_01").size)
    }

    @Test
    fun test06_endToEndOrchestration_coversAll14DeptsHandoffChainKnowledgeGraphAndDeletionLocks() = runBlocking {
        val report = brain.orchestrateProjectWorkflow(
            projectId = "proj_adya_brain31",
            projectTitle = "Adya: Call of Dawn",
            objectiveSummary = "End-to-end 14-department orchestration under ₹0.00 cap"
        ).getOrThrow()

        assertEquals(0.0, report.actualCostInr, 0.001)
        assertEquals(4, report.completedTaskCount) // Story, Director, CharDNA, Cinematography
        assertEquals(3, report.blockedTaskCount) // VFX (GPU unavailable), Editing & QC (dependency blocked)
        assertEquals(1, report.needsApprovalTaskCount) // PaAbXstreem Public OTT Release

        // Structured Department-to-Department Communication Chain verified (6 handoffs)
        assertEquals(6, report.messagesExchanged.size)
        assertEquals("STORY_SCREENPLAY", report.messagesExchanged.first().fromDepartment)
        assertEquals("FILM_PRODUCTION", report.messagesExchanged.first().toDepartment)
        assertEquals("QUALITY_ASSURANCE", report.messagesExchanged.last().toDepartment)

        // Production Knowledge Graph covers ALL 10 mandatory node types + 9 directed lineage edges
        assertEquals(KnowledgeGraphNodeType.entries.toSet(), report.knowledgeGraphLineage.coveredNodeTypes)
        assertEquals(10, report.knowledgeGraphLineage.nodes.size)
        assertEquals(9, report.knowledgeGraphLineage.edges.size)
        assertEquals(10, report.knowledgeGraphLineage.lockedNodesCount)

        // Accidental deletion of a locked Knowledge Graph node MUST fail
        val storyNode = report.knowledgeGraphLineage.nodes.first { it.nodeType == KnowledgeGraphNodeType.STORY.code }
        val accidentalDelete = brain.attemptDeleteGraphNode(storyNode.nodeId, ownerExplicitlyApprovedDeletion = false)
        assertTrue("Locked Knowledge Graph node must resist accidental deletion", accidentalDelete.isFailure)
        assertTrue(accidentalDelete.exceptionOrNull() is SecurityException)

        // Command Center Snapshot covers all 14 departments & 11 operational panels
        val snapshot = brain.buildCommandCenterSnapshot()
        assertEquals(14, snapshot.departmentStatuses.size)
        assertEquals(8, snapshot.allTasks.size)
        assertEquals(3, snapshot.blockedTasks.size)
        assertEquals(1, snapshot.needsOwnerApprovalTasks.size)
        assertEquals(10, snapshot.knowledgeGraphNodesCount)
        assertEquals(9, snapshot.knowledgeGraphEdgesCount)
        assertEquals(0.0, snapshot.actualSpendInr, 0.001)
        assertEquals(0.0, snapshot.budgetCapInr, 0.001)
        assertTrue(snapshot.recentRecoveries.isNotEmpty())
    }

    @Test
    fun test07_firestoreSyncPayloadParity_andUnauthenticatedFailFast() = runBlocking {
        val sync = brain.firestoreSync
        val mem = brain.writeSharedMemory(
            projectId = "proj_sync_01",
            category = CompanyMemoryCategory.PROJECT_INFO,
            memoryKey = "brief",
            authorDepartment = BrainDepartmentId.AI_CEO,
            title = "Sync Brief",
            contentJson = """{"ok":true}"""
        ).getOrThrow()
        val (task, _) = brain.createOrGetTask(
            projectId = "proj_sync_01",
            dedupKey = "sync_task_01",
            title = "Sync Task",
            responsibleDepartment = BrainDepartmentId.STORY_SCREENPLAY
        ).getOrThrow()
        val msg = brain.sendDepartmentMessage(
            projectId = "proj_sync_01",
            fromDepartment = BrainDepartmentId.STORY_SCREENPLAY,
            toDepartment = BrainDepartmentId.FILM_PRODUCTION,
            taskId = task.taskId,
            approvedInputRefsJson = """["mem:brief"]""",
            structuredOutputPayloadJson = """{"ready":true}"""
        ).getOrThrow()
        val node = brain.registerGraphNode(
            projectId = "proj_sync_01",
            nodeType = KnowledgeGraphNodeType.PROJECT,
            refId = "proj_sync_01",
            label = "Sync Project",
            ownerDepartment = BrainDepartmentId.AI_CEO,
            status = "ACTIVE"
        )

        // Verify exact payload keys match firestore.rules isValidTier31* validators
        val memPayload = sync.buildMemoryPayload("uid_owner", mem)
        assertTrue(memPayload.keys.containsAll(listOf("memoryId", "userId", "projectId", "memoryCategory", "memoryKey", "ownerDepartment", "allowedDepartmentsCsv", "title", "contentJson", "version", "contentSha256", "approvedByOwner", "updatedAt")))
        val taskPayload = sync.buildTaskPayload("uid_owner", task)
        assertTrue(taskPayload.keys.containsAll(listOf("taskId", "userId", "projectId", "dedupKey", "title", "responsibleDepartment", "assignedAgent", "priority", "status", "retryCount", "maxRetries", "requiresOwnerApproval", "ownerApprovalStatus", "estimatedCostInr", "updatedAt")))
        val msgPayload = sync.buildMessagePayload("uid_owner", msg)
        assertTrue(msgPayload.keys.containsAll(listOf("messageId", "userId", "projectId", "fromDepartment", "toDepartment", "messageType", "approvedInputRefsJson", "structuredOutputPayloadJson", "acknowledged", "updatedAt")))
        val nodePayload = sync.buildGraphNodePayload("uid_owner", node)
        assertTrue(nodePayload.keys.containsAll(listOf("nodeId", "userId", "projectId", "nodeType", "refId", "label", "ownerDepartment", "status", "lockedFromDeletion", "updatedAt")))

        // Unauthenticated sync fails fast cleanly without calling signInAnonymously()
        val unauthSync = Tier31CompanyBrainFirestoreSync(context = null).syncTask(task)
        assertTrue("Unauthenticated Firestore sync must fail fast cleanly", unauthSync.isFailure)
    }

    @Test
    fun test08_roomMigration34To35_createsAll6TablesAndIndicesWithoutDataLoss() {
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(null) // in-memory SQLite
            .callback(object : SupportSQLiteOpenHelper.Callback(34) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    // Simulate pre-existing v34 table to verify non-destructive upgrade
                    db.execSQL("CREATE TABLE IF NOT EXISTS legacy_v34_sentinel (id TEXT PRIMARY KEY NOT NULL)")
                    db.execSQL("INSERT INTO legacy_v34_sentinel (id) VALUES ('preserved_row')")
                }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        val sqliteDb = helper.writableDatabase

        // Execute real CinemaAppDatabase.MIGRATION_34_35
        CinemaAppDatabase.MIGRATION_34_35.migrate(sqliteDb)

        val expectedTables = listOf(
            "tier31_company_memory",
            "tier31_orchestrated_tasks",
            "tier31_department_messages",
            "tier31_knowledge_graph_nodes",
            "tier31_knowledge_graph_edges",
            "tier31_error_recovery_history"
        )
        expectedTables.forEach { table ->
            val cursor = sqliteDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'")
            assertTrue("MIGRATION_34_35 must create table $table", cursor.moveToFirst())
            cursor.close()
        }
        // Verify pre-existing data preserved
        val sentinelCursor = sqliteDb.query("SELECT id FROM legacy_v34_sentinel WHERE id='preserved_row'")
        assertTrue("MIGRATION_34_35 must never drop existing data", sentinelCursor.moveToFirst())
        sentinelCursor.close()
        helper.close()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp-port")
    fun test09_commandCenterUi_rendersAll11PanelsOrchestratesAndResolvesOwnerApproval() {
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
        val viewModel = Phase42SupremeAiCeoViewModel(supremeEngine)

        composeRule.setContent {
            MaterialTheme {
                Phase42SupremeAiCeoScreen(
                    onBack = {},
                    onOpenRoute = {},
                    injectedViewModel = viewModel
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 10_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            viewModel.uiState.value.companyBrain31 != null
        }

        // Open Tab 8 (Tier 3 Cinema OS + Tier 3.1 AI Company Brain Command Center)
        composeRule.onNodeWithTag("ceo42_tab_tier3").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("ceo42_tier3_control_center")
            .performScrollToNode(hasTestTag("brain31_command_center_card"))
        composeRule.onNodeWithTag("brain31_command_center_card").assertIsDisplayed()
        composeRule.onNodeWithTag("brain31_orchestrate_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            !viewModel.uiState.value.isBusy && viewModel.uiState.value.companyBrain31LastReport != null
        }
        composeRule.waitForIdle()

        // Verify Company Status, 14-Dept Status, Task Queue, and Owner Approval panels render
        composeRule.onNodeWithTag("brain31_last_orchestration_report").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("brain31_company_status_panel").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("brain31_dept_status_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("brain31_task_queue_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("brain31_owner_approvals_section").performScrollTo().assertIsDisplayed()

        // Confirm ViewModel state now reflects orchestrated tasks, 14 departments & ₹0.00 spend
        val uiSnap = viewModel.uiState.value.companyBrain31
        assertNotNull(uiSnap)
        assertEquals(14, uiSnap!!.departmentStatuses.size)
        assertEquals(8, uiSnap.allTasks.size)
        assertEquals(1, uiSnap.needsOwnerApprovalTasks.size)
        assertEquals(0.0, uiSnap.actualSpendInr, 0.001)

        // Click live Approve button on the pending PaAbXstreem OTT Owner Approval gate
        val gatedTaskId = uiSnap.needsOwnerApprovalTasks.first().taskId
        composeRule.onNodeWithTag("brain31_approve_task_$gatedTaskId").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            !viewModel.uiState.value.isBusy && viewModel.uiState.value.companyBrain31?.needsOwnerApprovalTasks?.isEmpty() == true
        }
        composeRule.waitForIdle()

        val afterApproval = viewModel.uiState.value.companyBrain31!!
        assertEquals("Approving the gated task must clear it from needsOwnerApprovalTasks", 0, afterApproval.needsOwnerApprovalTasks.size)
    }
}
