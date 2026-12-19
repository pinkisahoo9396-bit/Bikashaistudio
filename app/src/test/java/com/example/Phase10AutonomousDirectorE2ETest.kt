package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.CinemaGeminiAiService
import com.example.ai.agents.QualityControlStatus
import com.example.ai.providers.GenerationProviderRegistry
import com.example.data.local.*
import com.example.director.*
import com.example.editor.AutomaticFilmAssemblyEngine
import com.example.editor.ContinuityAuditManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase10AutonomousDirectorE2ETest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var providerRegistry: GenerationProviderRegistry
    private lateinit var providerRouter: IntelligentProviderRouter
    private lateinit var errorRecovery: AutonomousErrorRecoveryEngine
    private lateinit var shotDirector: IntelligentShotDirector
    private lateinit var worldSupervisor: CharacterWorldSupervisor
    private lateinit var sceneDirector: AutonomousSceneDirector
    private lateinit var qcAndDoctor: ProductionQualityControlAndScriptDoctor
    private lateinit var orchestrator: AutonomousProductionOrchestrator

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        val geminiService = CinemaGeminiAiService()
        providerRegistry = GenerationProviderRegistry(database.providerConfigDao())
        providerRouter = IntelligentProviderRouter(context, providerRegistry, database.providerConfigDao())
        errorRecovery = AutonomousErrorRecoveryEngine()
        shotDirector = IntelligentShotDirector(database.sceneShotSelectionDao())
        val continuity = ContinuityAuditManager(database)
        worldSupervisor = CharacterWorldSupervisor(database, continuity)
        sceneDirector = AutonomousSceneDirector(
            context = context,
            database = database,
            geminiService = geminiService,
            shotDirector = shotDirector,
            characterWorldSupervisor = worldSupervisor,
            providerRouter = providerRouter,
            errorRecovery = errorRecovery
        )
        qcAndDoctor = ProductionQualityControlAndScriptDoctor(
            context = context,
            database = database,
            geminiService = geminiService,
            continuityAuditManager = continuity,
            providerRouter = providerRouter
        )
        val autoAssembly = AutomaticFilmAssemblyEngine(context, database)
        orchestrator = AutonomousProductionOrchestrator(
            context = context,
            database = database,
            geminiService = geminiService,
            providerRouter = providerRouter,
            shotDirector = shotDirector,
            characterWorldSupervisor = worldSupervisor,
            sceneDirector = sceneDirector,
            qcAndDoctor = qcAndDoctor,
            errorRecovery = errorRecovery,
            continuityAuditManager = continuity,
            autoAssemblyEngine = autoAssembly
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun e2e_projectCreation_editablePlan_andCreativeLockProtection() = runBlocking {
        val pid = "e2e-proj-plan"
        val planResult = orchestrator.formulateEditableProductionPlan(
            DirectorRequest(
                projectId = pid,
                movieTitle = "NEON HORIZON",
                storyConcept = "A sound engineer discovers hidden frequencies inside an orbital relay.",
                genre = "Sci-Fi Thriller",
                language = "English",
                targetDurationMinutes = 40,
                characters = listOf(
                    DirectorCharacterInput(
                        name = "ARIA",
                        roleType = "PROTAGONIST",
                        referenceImageUri = "content://media/picker/aria_ref.jpg"
                    )
                ),
                preferredVideoProviderId = "google-veo",
                outputQuality = "1080p Cinema Master"
            )
        )

        assertTrue(planResult.isSuccess)
        val plan = planResult.getOrThrow()
        assertEquals("PENDING_APPROVAL", plan.status)
        assertTrue(plan.scenes.size >= 2)
        assertNotNull(plan.workloadEstimate.estimatedCostUsd)

        // Edit scene before locking
        val editedScenes = plan.scenes.map {
            if (it.sceneNumber == 1) it.copy(title = "SILENT SIGNAL") else it
        }
        val editResult = orchestrator.updatePlanScenes(pid, editedScenes)
        assertTrue(editResult.isSuccess)
        assertEquals("SILENT SIGNAL", orchestrator.loadPlan(pid)?.scenes?.first()?.title)

        // Approve & Lock Plan
        val lockResult = orchestrator.approveProductionPlan(pid, lockPlan = true)
        assertTrue(lockResult.isSuccess)
        assertTrue(lockResult.getOrThrow().isLocked)

        // Locked plan cannot be overwritten
        val overwriteAttempt = orchestrator.formulateEditableProductionPlan(
            DirectorRequest(
                projectId = pid,
                movieTitle = "OVERWRITE ATTEMPT",
                storyConcept = "Should fail cleanly",
                genre = "Comedy",
                language = "English",
                targetDurationMinutes = 30
            )
        )
        assertTrue(overwriteAttempt.isFailure)

        // Unlocking restores editability cleanly
        val unlockResult = orchestrator.unlockProductionPlan(pid)
        assertTrue(unlockResult.isSuccess)
        assertFalse(unlockResult.getOrThrow().isLocked)
    }

    @Test
    fun e2e_dagDependencyOrder_duplicatePrevention_andPauseResumeCancel() = runBlocking {
        val pid = "e2e-proj-dag"
        orchestrator.formulateEditableProductionPlan(
            DirectorRequest(
                projectId = pid,
                movieTitle = "DAG TEST FILM",
                storyConcept = "Two explorers map an ancient subterranean aqueduct.",
                genre = "Adventure",
                language = "English",
                targetDurationMinutes = 40
            )
        ).getOrThrow()

        val tasksFirst = orchestrator.buildProductionTaskGraph(pid, requireReviewCheckpoints = true)
        assertEquals(ProductionTaskType.values().size, tasksFirst.size)

        // Duplicate graph build must not create duplicate rows
        val tasksSecond = orchestrator.buildProductionTaskGraph(pid, requireReviewCheckpoints = true)
        assertEquals(tasksFirst.size, tasksSecond.size)
        assertEquals(21, database.productionTaskDao().getTasksForProject(pid).size)

        // Stage 1 runs first; Stage 2 cannot run out of order
        val firstExecuted = orchestrator.executeNextSatisfiedTask(pid)
        assertNotNull(firstExecuted)
        assertEquals(1, firstExecuted!!.stageOrder)
        assertEquals(ProductionTaskStatus.COMPLETED.name, firstExecuted.status)

        // Stage 2 executes next
        val secondExecuted = orchestrator.executeNextSatisfiedTask(pid)
        assertNotNull(secondExecuted)
        assertEquals(2, secondExecuted!!.stageOrder)
        assertEquals(ProductionTaskStatus.COMPLETED.name, secondExecuted.status)

        // Stage 3 has checkpointRequired = true -> must pause cleanly at WAITING_APPROVAL
        val thirdCheckpoint = orchestrator.executeNextSatisfiedTask(pid)
        assertNotNull(thirdCheckpoint)
        assertEquals(3, thirdCheckpoint!!.stageOrder)
        assertEquals(ProductionTaskStatus.WAITING_APPROVAL.name, thirdCheckpoint.status)

        // Pause & Resume preserve completed tasks
        orchestrator.pauseProduction(pid)
        val snapPaused = orchestrator.refreshSnapshot(pid)
        assertTrue(snapPaused.isPaused)
        assertEquals(2, snapPaused.completedTasksCount)

        // Cancel stops remaining tasks while preserving Stage 1 & 2 COMPLETED records
        orchestrator.cancelProduction(pid)
        val afterCancel = database.productionTaskDao().getTasksForProject(pid)
        assertEquals(2, afterCancel.count { it.status == ProductionTaskStatus.COMPLETED.name })
        assertTrue(afterCancel.any { it.status == ProductionTaskStatus.CANCELLED.name })
    }

    @Test
    fun e2e_providerRouting_neverSwitchesSilently_andRequiresConsent() = runBlocking {
        val unapprovedRoute = providerRouter.evaluateRouting(
            IntelligentProviderRouter.TaskRequirements(
                taskCategory = "VIDEO",
                requestedProviderId = "google-veo",
                userApprovedSwitchFromTo = null
            )
        )
        assertFalse(unapprovedRoute.isAllowedToExecute)
        assertEquals(VerifiedProviderStatus.UNCONFIGURED, unapprovedRoute.verifiedStatus)
        assertTrue(unapprovedRoute.requiresUserConsentForSwitch)
        assertEquals("standalone-seedance-original", unapprovedRoute.suggestedFallbackProviderId)

        // Only after explicit consent does routing switch
        val approvedRoute = providerRouter.evaluateRouting(
            IntelligentProviderRouter.TaskRequirements(
                taskCategory = "VIDEO",
                requestedProviderId = "google-veo",
                userApprovedSwitchFromTo = "google-veo" to "standalone-seedance-original"
            )
        )
        assertTrue(approvedRoute.isAllowedToExecute)
        assertEquals("standalone-seedance-original", approvedRoute.activeProviderId)
    }

    @Test
    fun e2e_sceneDirector13Ops_shotDirector10Types_andWorldSupervisor() = runBlocking {
        val pid = "e2e-proj-scene"
        database.screenplayDao().insertScene(
            ScreenplaySceneEntity(
                projectId = pid,
                sceneNumber = 1,
                id = "sc-1",
                sceneTitle = "THE OBSERVATORY",
                intExt = "INT.",
                location = "HIGHLAND OBSERVATORY",
                timeOfDay = "NIGHT",
                characterNamesJson = "[\"KAVYA\", \"DEV\"]",
                actionDescription = "Kavya inspects the sensor console as Dev bursts through the rain-slicked doorway holding an encrypted key.",
                dialoguesJson = "[{\"character\":\"KAVYA\",\"dialogueText\":\"The array just locked onto something below.\"}]",
                emotionalDirection = "Intense resolve",
                sceneTransition = "CUT TO:"
            )
        )
        database.characterDnaDao().insertCharacter(
            CharacterDnaEntity(
                projectId = pid,
                characterId = "char-1",
                name = "KAVYA",
                ageDescription = "30",
                facialAppearance = "Sharp jawline, amber eyes",
                hairstyle = "Tied-back dark hair",
                clothing = "", // intentionally blank to trigger warning
                bodyAppearance = "Athletic",
                personality = "Analytical",
                voiceDescription = "Warm alto cadence",
                referenceImageUri = null, // intentionally missing to trigger warning
                consistencyDisclaimer = "AI prompt conditioning only."
            )
        )

        // Module 5: World Supervisor checks warnings + identity preservation disclaimer
        val worldAudit = worldSupervisor.inspectSceneReadiness(pid, 1, "google-veo")
        assertTrue(worldAudit.warnings.any { it.domain == "CLOTHING" })
        assertTrue(worldAudit.warnings.any { it.domain == "CHARACTER_REFERENCE" })
        assertTrue(worldAudit.identityPreservationDisclaimer.contains("cannot guarantee 100%"))

        // Module 4: Shot Director supports all 10 ShotTypes and protects locked shots
        val sceneEntity = database.screenplayDao().getScenesDirect(pid).first()
        val recommended = shotDirector.recommendShotsForScene(pid, sceneEntity)
        assertTrue(recommended.size >= 4)

        // Verify enum contains all 10 required industry shot types and can update shot #1
        assertEquals(10, ShotType.values().size)
        ShotType.values().forEach { shotType ->
            val upd = shotDirector.updateShotSelection(pid, 1, 1, shotType)
            assertTrue("Expected shot update to succeed for $shotType", upd.isSuccess)
            assertEquals(shotType.name, upd.getOrThrow().shotType)
        }

        // Lock Shot #1 and verify edit rejection
        shotDirector.setShotLocked(pid, 1, 1, true)
        val lockedEditAttempt = shotDirector.updateShotSelection(pid, 1, 1, ShotType.POV)
        assertTrue(lockedEditAttempt.isFailure)

        // Module 3: 13 independent scene operations + failure/retry + approval gate
        val ops = sceneDirector.initializeScenePipeline(pid, 1)
        assertEquals(13, ops.size)

        val analysis = sceneDirector.executeSceneOperation(pid, 1, SceneOperationType.SCREENPLAY_ANALYSIS)
        assertEquals("COMPLETED", analysis.status)

        val videoReq = sceneDirector.executeSceneOperation(
            projectId = pid,
            sceneNumber = 1,
            operation = SceneOperationType.VIDEO_GENERATION_REQUEST,
            preferredVideoProviderId = "google-veo"
        )
        assertEquals("FAILED", videoReq.status)
        assertNotNull(videoReq.errorMessage)

        // Scene Approval refuses to pass while an operation has FAILED
        val blockedApproval = sceneDirector.executeSceneOperation(pid, 1, SceneOperationType.SCENE_APPROVAL)
        assertEquals("FAILED", blockedApproval.status)

        // Retrying VIDEO_GENERATION_REQUEST with user-approved local adapter recovers
        val retried = sceneDirector.executeSceneOperation(
            projectId = pid,
            sceneNumber = 1,
            operation = SceneOperationType.VIDEO_GENERATION_REQUEST,
            preferredVideoProviderId = "google-veo",
            approvedSwitchFromTo = "google-veo" to "standalone-seedance-original"
        )
        assertNotEquals("FAILED", retried.status)

        val explicitApproved = sceneDirector.approveScene(pid, 1)
        assertTrue(explicitApproved.isApproved)
        assertEquals("COMPLETED", explicitApproved.status)

        // Locking scene protects it from rejection; unlocking allows explicit rejection
        sceneDirector.setSceneLocked(pid, 1, true)
        assertTrue(sceneDirector.rejectScene(pid, 1).isFailure)
        sceneDirector.setSceneLocked(pid, 1, false)
        val rejectedScene = sceneDirector.rejectScene(pid, 1, "Tighten lighting cues")
        assertTrue(rejectedScene.isSuccess)
        assertFalse(rejectedScene.getOrThrow().isApproved)
        assertEquals("FAILED", rejectedScene.getOrThrow().status)
    }

    @Test
    fun e2e_errorRecovery_redactsCredentials_andEnforcesMaxRetries() {
        val raw = "HTTP 401 Unauthorized using AIzaSyTestSecretKey9988776655 and sk-proj-abc1234567890 Bearer my.jwt.token"
        val sanitized = errorRecovery.sanitizeErrorMessage(raw)
        assertFalse(sanitized.contains("AIzaSyTestSecret"))
        assertFalse(sanitized.contains("sk-proj-"))
        assertFalse(sanitized.contains("my.jwt.token"))
        assertTrue(sanitized.contains("[REDACTED_CREDENTIAL]"))

        val exhaustedTask = ProductionTaskEntity(
            taskId = "t1",
            projectId = "p1",
            stageOrder = 9,
            taskType = ProductionTaskType.IMAGE_GENERATION.name,
            title = "Generate Images",
            status = ProductionTaskStatus.FAILED.name,
            retryCount = 2,
            maxRetries = 2
        )
        val exhaustedAssessment = errorRecovery.assessRecovery(
            task = exhaustedTask,
            rawError = "HTTP 429 rate limit exceeded",
            completedTasksCount = 8
        )
        assertFalse(exhaustedAssessment.shouldRetry)
        assertEquals(FailureCategory.RATE_LIMITED, exhaustedAssessment.category)
        assertEquals(8, exhaustedAssessment.preservedCompletedTasksCount)
    }

    @Test
    fun e2e_sampleMovie_scriptDoctor_qualityControl_andFinalReport(): Unit = runBlocking {
        val pid = "e2e-proj-final"
        orchestrator.formulateEditableProductionPlan(
            DirectorRequest(
                projectId = pid,
                movieTitle = "TINY CINEMA TEST",
                storyConcept = "A courier races across rainy rooftops to deliver an analog film reel.",
                genre = "Action",
                language = "English",
                targetDurationMinutes = 30
            )
        ).getOrThrow()

        database.screenplayDao().insertScene(
            ScreenplaySceneEntity(
                projectId = pid,
                sceneNumber = 1,
                id = "s-final-1",
                sceneTitle = "ROOFTOP LEAP",
                intExt = "EXT.",
                location = "CITY ROOFTOPS",
                timeOfDay = "NIGHT",
                characterNamesJson = "[\"RHEA\"]",
                actionDescription = "Short action.",
                dialoguesJson = "[]",
                emotionalDirection = "Urgency",
                sceneTransition = "CUT TO:"
            )
        )

        // Create a dummy text file pretending to be .mp4 in exports/ — QC & Report MUST NOT mark it playable
        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val dummyMp4 = File(exportsDir, "fake_dummy.mp4").apply {
            writeText("ADYA_VEO_24FPS_CONTAINER_STREAM")
        }

        // Script Doctor critiques real DB state & never auto-overwrites
        val doctor = orchestrator.runScriptDoctorReview(pid)
        assertTrue(doctor.suggestions.isNotEmpty())
        val firstSuggestion = doctor.suggestions.first()
        val beforeAction = database.screenplayDao().getScenesDirect(pid).first().actionDescription

        // Lock Screenplay domain -> Script Doctor apply must refuse cleanly
        orchestrator.setCreativeApproval(pid, CreativeDomain.SCREENPLAY, approved = true, locked = true)
        val blockedApply = orchestrator.applyScriptDoctorSuggestion(pid, firstSuggestion.suggestionId)
        assertTrue(blockedApply.isFailure)
        assertEquals(beforeAction, database.screenplayDao().getScenesDirect(pid).first().actionDescription)

        // Quality Control & Final Report verify missing media / JVM codec blocker honestly
        val qc = orchestrator.runQualityControlAudit(pid)
        assertEquals(QualityControlStatus.BLOCKED, qc.overallStatus)
        assertFalse(qc.canExportPlayableMp4)

        val finalReport = orchestrator.generateFinalProductionReport(pid)
        assertEquals("TINY CINEMA TEST", finalReport.movieTitle)
        assertEquals(QualityControlStatus.BLOCKED, finalReport.overallQcStatus)
        assertTrue(finalReport.renderingReport.contains("0 verified MP4 container"))
        assertTrue(finalReport.finalExportInfo.contains("NO PLAYABLE MP4 EXPORTED YET"))

        dummyMp4.delete()
        Unit
    }
}
