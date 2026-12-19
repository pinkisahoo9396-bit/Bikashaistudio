package com.example.orchestrator25

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.example.ai.DirectorSceneAnalysisProposal
import com.example.ai.DirectorShotPlanItem
import com.example.ai.OriginalMovieConcept
import com.example.ai.Phase22GeminiGateway
import com.example.ai.Phase22MovieIntelligenceWorkflow
import com.example.ai.SceneBreakdownItem
import com.example.ai.WorldBuildingBible
import com.example.ai.WorldBuildingProjectContext
import com.example.ai.providers.NetworkConnectivityChecker
import com.example.audio24.HttpsSecureAudioBackendGateway
import com.example.audio24.Phase24AudioProviderManager
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.FilmEditVersionEntity
import com.example.data.models.AiStoryIntelligence
import com.example.data.models.CharacterDnaProfile
import com.example.data.models.HindiDialogueResult
import com.example.data.models.SceneDialogue
import com.example.data.models.ScreenplayScene
import com.example.video23.GoogleVeoVideoAdapter
import com.example.video23.HttpsSecureVideoBackendGateway
import com.example.video23.SecureBackendConfiguration
import com.example.video23.VideoProviderManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * JVM Unit & Integration Test Suite for Phase 25 Supreme One-Click Movie Production Orchestrator.
 *
 * NOTE: Uses an explicit deterministic [FakePhase22GeminiGateway] to verify orchestration logic,
 * dependency ordering, Room persistence, WorkManager execution, cost gates, and honest
 * API_NOT_CONFIGURED handling. Passing JVM unit tests do NOT prove live cloud AI generation.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase25OrchestratorEngineTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var fakeGateway: FakePhase22GeminiGateway
    private lateinit var router: Phase25ProviderRouter
    private lateinit var phase22Workflow: Phase22MovieIntelligenceWorkflow
    private lateinit var orchestrator: Phase25MovieOrchestrator

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        fakeGateway = FakePhase22GeminiGateway()
        val videoGateway = HttpsSecureVideoBackendGateway(context, SecureBackendConfiguration())
        val audioGateway = HttpsSecureAudioBackendGateway(context, SecureBackendConfiguration())
        router = Phase25ProviderRouter(
            context = context,
            geminiGateway = fakeGateway,
            videoProviderManager = VideoProviderManager(backendGateway = videoGateway),
            videoBackendGateway = videoGateway,
            audioProviderManager = Phase24AudioProviderManager.createDefault(context, audioGateway),
            audioBackendGateway = audioGateway
        )
        router.configureTrustedBackendUrl("")
        phase22Workflow = Phase22MovieIntelligenceWorkflow(
            context = context,
            database = database,
            gateway = fakeGateway,
            connectivityChecker = object : NetworkConnectivityChecker {
                override fun isNetworkAvailable(): Boolean = true
            }
        )
        orchestrator = Phase25MovieOrchestrator(
            context = context,
            database = database,
            providerRouter = router,
            phase22Workflow = phase22Workflow
        )
    }

    @After
    fun tearDown() {
        Phase25ProductionWorker.testOrchestratorOverride = null
        router.configureTrustedBackendUrl("")
        database.close()
    }

    @Test
    fun migration17To18_createsAllPhase25TablesNonDestructively() {
        val dbName = "phase25_migration_test_${System.nanoTime()}.db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(17) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS legacy_sentinel (id TEXT PRIMARY KEY NOT NULL)")
                        db.execSQL("INSERT INTO legacy_sentinel (id) VALUES ('preserved_v17_row')")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val sqliteDb = helper.writableDatabase
        try {
            CinemaAppDatabase.MIGRATION_17_18.migrate(sqliteDb)

            val expectedTables = listOf(
                "phase25_production_jobs",
                "phase25_step_states",
                "phase25_scene_matrix",
                "phase25_task_history",
                "phase25_cost_approvals",
                "phase25_director_suggestions"
            )
            for (table in expectedTables) {
                sqliteDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'").use { cursor ->
                    assertTrue("Expected migrated table $table to exist", cursor.moveToFirst())
                }
            }
            sqliteDb.query("SELECT id FROM legacy_sentinel WHERE id='preserved_v17_row'").use { cursor ->
                assertTrue("Expected legacy v17 row to survive migration", cursor.moveToFirst())
            }
        } finally {
            sqliteDb.close()
            helper.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun createJob_preventsDuplicateActiveJobsAndSeedsLeadCharactersAndValidatesUris() = runBlocking {
        // 1. Unsafe URI rejected
        val unsafeResult = orchestrator.createMovieProductionJob(
            sampleBlueprint().copy(
                hero = LeadCharacterBrief(
                    role = "HERO",
                    name = "Arjun",
                    referenceImageUri = "file:///etc/passwd"
                )
            )
        )
        assertTrue("Unsafe file:// URI must be rejected", unsafeResult is CreateMovieJobResult.ValidationError)

        // 2. Valid Photo Picker content:// URI accepted
        val validBlueprint = sampleBlueprint().copy(
            hero = LeadCharacterBrief(
                role = "HERO",
                name = "Arjun Rathore",
                appearance = "Athletic, sharp jawline, intense eyes",
                costume = "Weathered navy tactical jacket",
                referenceImageUri = "content://media/picker/0/com.android.providers.media.photopicker/media/42"
            ),
            heroine = LeadCharacterBrief(
                role = "HEROINE",
                name = "Meera Sen",
                appearance = "Expressive, warm presence",
                costume = "Crimson silk kurta with silver shawl"
            ),
            villain = LeadCharacterBrief(
                role = "VILLAIN",
                name = "Vikramaditya",
                appearance = "Cold stare, silver streak in hair",
                costume = "Charcoal Nehru coat"
            )
        )
        val created = orchestrator.createMovieProductionJob(validBlueprint)
        assertTrue(created is CreateMovieJobResult.Created)
        val job = (created as CreateMovieJobResult.Created).job

        // 3. Duplicate active submission prevented
        val duplicate = orchestrator.createMovieProductionJob(validBlueprint)
        assertTrue(duplicate is CreateMovieJobResult.DuplicateActiveJob)
        assertEquals(job.jobId, (duplicate as CreateMovieJobResult.DuplicateActiveJob).existingJob.jobId)
        assertEquals(1, database.phase25ProductionJobDao().observeAllJobs().first().size)

        // 4. All 20 steps initialized with strict dependency topology
        val steps = database.phase25StepStateDao().getStepsForJob(job.jobId)
        assertEquals(20, steps.size)
        assertEquals(OrchestratorStepStatus.READY.name, steps.first { it.stepNumber == 1 }.status)
        assertEquals(OrchestratorStepStatus.NOT_STARTED.name, steps.first { it.stepNumber == 20 }.status)

        // 5. Lead cast synced into Character DNA & Phase 24 Voice Profiles
        val characters = database.characterDnaDao().getCharactersDirect(job.projectId)
        assertTrue("Expected Hero/Heroine/Villain in CharacterDnaDao", characters.size >= 3)
        val voices = database.phase24VoiceProfileDao().getProfiles(job.projectId)
        assertTrue("Expected Hero/Heroine/Villain voice profiles synced", voices.size >= 3)
    }

    @Test
    fun workflow_enforces20StepDependencyOrderAndReportsApiNotConfiguredHonestly() = runBlocking {
        val created = orchestrator.createMovieProductionJob(sampleBlueprint()) as CreateMovieJobResult.Created
        val jobId = created.job.jobId

        // Pass 1: Step 1 runs via Gemini text gateway and pauses at WAITING_FOR_APPROVAL
        orchestrator.runOrchestrationPass(jobId)
        var steps = database.phase25StepStateDao().getStepsForJob(jobId)
        assertEquals(OrchestratorStepStatus.WAITING_FOR_APPROVAL.name, steps.first { it.stepNumber == 1 }.status)
        assertEquals(OrchestratorStepStatus.NOT_STARTED.name, steps.first { it.stepNumber == 2 }.status)

        // Approve Step 1 -> Step 2 runs and pauses at WAITING_FOR_APPROVAL
        assertTrue(orchestrator.approveStepCheckpoint(jobId, 1).isSuccess)
        orchestrator.runOrchestrationPass(jobId)
        steps = database.phase25StepStateDao().getStepsForJob(jobId)
        assertEquals(OrchestratorStepStatus.COMPLETED.name, steps.first { it.stepNumber == 1 }.status)
        assertEquals(OrchestratorStepStatus.WAITING_FOR_APPROVAL.name, steps.first { it.stepNumber == 2 }.status)

        // Approve Step 2 -> Steps 3 & 4 run; Step 4 pauses at WAITING_FOR_APPROVAL
        assertTrue(orchestrator.approveStepCheckpoint(jobId, 2).isSuccess)
        orchestrator.runOrchestrationPass(jobId)
        steps = database.phase25StepStateDao().getStepsForJob(jobId)
        assertEquals(OrchestratorStepStatus.COMPLETED.name, steps.first { it.stepNumber == 3 }.status)
        assertEquals(OrchestratorStepStatus.WAITING_FOR_APPROVAL.name, steps.first { it.stepNumber == 4 }.status)

        // Approve Step 4 -> Steps 5, 6, 7, 8, 9 run; Step 9 (AI Director) pauses at WAITING_FOR_APPROVAL
        assertTrue(orchestrator.approveStepCheckpoint(jobId, 4).isSuccess)
        orchestrator.runOrchestrationPass(jobId)
        steps = database.phase25StepStateDao().getStepsForJob(jobId)
        assertEquals(OrchestratorStepStatus.COMPLETED.name, steps.first { it.stepNumber == 5 }.status)
        assertEquals(OrchestratorStepStatus.COMPLETED.name, steps.first { it.stepNumber == 6 }.status)
        assertEquals(OrchestratorStepStatus.COMPLETED.name, steps.first { it.stepNumber == 7 }.status)
        assertEquals(OrchestratorStepStatus.COMPLETED.name, steps.first { it.stepNumber == 8 }.status)
        assertEquals(OrchestratorStepStatus.WAITING_FOR_APPROVAL.name, steps.first { it.stepNumber == 9 }.status)

        val scenes = database.phase25SceneMatrixDao().getScenesForJob(jobId)
        assertTrue("Expected scene matrix entries populated by Step 7", scenes.isNotEmpty())
        val suggestions = database.phase25DirectorSuggestionDao().getSuggestionsForJob(jobId)
        assertTrue("Expected editable AI Director suggestions populated by Step 9", suggestions.isNotEmpty())

        // Approve Step 9 -> Paid external steps (10, 12, 14) MUST honestly report API_NOT_CONFIGURED
        assertTrue(orchestrator.approveStepCheckpoint(jobId, 9).isSuccess)
        orchestrator.runOrchestrationPass(jobId)
        steps = database.phase25StepStateDao().getStepsForJob(jobId)
        assertEquals(OrchestratorStepStatus.COMPLETED.name, steps.first { it.stepNumber == 9 }.status)
        assertEquals(OrchestratorStepStatus.API_NOT_CONFIGURED.name, steps.first { it.stepNumber == 10 }.status)
        assertEquals(OrchestratorStepStatus.API_NOT_CONFIGURED.name, steps.first { it.stepNumber == 12 }.status)
        assertEquals(OrchestratorStepStatus.API_NOT_CONFIGURED.name, steps.first { it.stepNumber == 14 }.status)
        // Downstream steps 11, 13, 19, 20 must be BLOCKED — NEVER falsely COMPLETED
        assertEquals(OrchestratorStepStatus.BLOCKED.name, steps.first { it.stepNumber == 11 }.status)
        assertEquals(OrchestratorStepStatus.BLOCKED.name, steps.first { it.stepNumber == 19 }.status)
        assertEquals(OrchestratorStepStatus.BLOCKED.name, steps.first { it.stepNumber == 20 }.status)
    }

    @Test
    fun pauseResumeRetryCancelAndAppRestartRecovery_neverMarkUnfinishedTasksCompleted() = runBlocking {
        val created = orchestrator.createMovieProductionJob(sampleBlueprint()) as CreateMovieJobResult.Created
        val jobId = created.job.jobId

        // Simulate app crash while Step 1 was actively RUNNING
        val step1 = database.phase25StepStateDao().getStep(jobId, 1)!!
        database.phase25StepStateDao().upsertStep(step1.copy(status = OrchestratorStepStatus.RUNNING.name))
        database.phase25ProductionJobDao().upsertJob(
            created.job.copy(overallStatus = OrchestratorStepStatus.RUNNING.name)
        )

        val recovery = orchestrator.recoverUnfinishedJobsAfterRestart()
        assertEquals(1, recovery.recoveredJobsCount)
        assertEquals(1, recovery.resetRunningStepsCount)
        val recoveredStep1 = database.phase25StepStateDao().getStep(jobId, 1)!!
        assertEquals(OrchestratorStepStatus.READY.name, recoveredStep1.status)
        assertFalse(recoveredStep1.status == OrchestratorStepStatus.COMPLETED.name)

        // Pause -> Resume -> Retry eligible failed step -> Cancel safely
        val paused = orchestrator.pauseJob(jobId)!!
        assertTrue(paused.isPaused)
        val resumed = orchestrator.resumeJob(jobId, executeImmediately = false)!!
        assertFalse(resumed.isPaused)

        // Retrying a downstream step (Step 10) whose dependencies are incomplete must be rejected
        val step10 = database.phase25StepStateDao().getStep(jobId, 10)!!
        database.phase25StepStateDao().upsertStep(
            step10.copy(status = OrchestratorStepStatus.FAILED.name, errorMessage = "Transient timeout")
        )
        assertTrue(orchestrator.retryStep(jobId, 10).isFailure)

        // Retrying an eligible step (Step 1, no unmet dependencies) while paused resets to READY and increments retryCount
        orchestrator.pauseJob(jobId)
        val step1Failed = database.phase25StepStateDao().getStep(jobId, 1)!!
        database.phase25StepStateDao().upsertStep(
            step1Failed.copy(status = OrchestratorStepStatus.FAILED.name, errorMessage = "Transient timeout")
        )
        val retried = orchestrator.retryStep(jobId, 1)
        assertTrue(retried.isSuccess)
        assertEquals(1, retried.getOrThrow().retryCount)
        assertEquals(OrchestratorStepStatus.READY.name, retried.getOrThrow().status)

        val cancelled = orchestrator.cancelJob(jobId)!!
        assertTrue(cancelled.isCancelled)
        assertEquals(OrchestratorStepStatus.BLOCKED.name, cancelled.overallStatus)
    }

    @Test
    fun aiDirector_editableSuggestionsAndCostApprovalGateAndProviderSecurity() = runBlocking {
        // Provider Router security checks
        assertTrue(router.configureTrustedBackendUrl("http://insecure.example.com").isFailure)
        assertTrue(router.configureTrustedBackendUrl("https://trusted.cinema.example").isSuccess)
        router.configureTrustedBackendUrl("")

        val routes = router.evaluateAllProviders()
        val textRoute = routes.first { it.capabilityDomain == ProductionCapabilityDomain.GEMINI_TEXT }
        val videoRoute = routes.first { it.capabilityDomain == ProductionCapabilityDomain.VIDEO_GENERATION }
        assertEquals(OrchestratorStepStatus.READY, textRoute.status)
        assertEquals(OrchestratorStepStatus.API_NOT_CONFIGURED, videoRoute.status)
        assertTrue(
            "Must explicitly state Google AI Pro does not include third-party API access",
            videoRoute.detailMessage.contains("Google AI Pro", ignoreCase = true)
        )

        // Advance job to Step 9 so AI Director suggestions are created
        val created = orchestrator.createMovieProductionJob(sampleBlueprint()) as CreateMovieJobResult.Created
        val jobId = created.job.jobId
        orchestrator.runOrchestrationPass(jobId)
        orchestrator.approveStepCheckpoint(jobId, 1)
        orchestrator.runOrchestrationPass(jobId)
        orchestrator.approveStepCheckpoint(jobId, 2)
        orchestrator.runOrchestrationPass(jobId)
        orchestrator.approveStepCheckpoint(jobId, 4)
        orchestrator.runOrchestrationPass(jobId)

        val suggestion = database.phase25DirectorSuggestionDao().getSuggestionsForJob(jobId).first()
        val editResult = orchestrator.updateEditableDirectorSuggestion(
            suggestionId = suggestion.suggestionId,
            sceneObjective = "Edited Tense Showdown Objective",
            cameraAngles = "Low-angle tracking dolly -> Handheld tight close-up",
            shotDurationSeconds = 18,
            visualStyleRecommendation = "Anamorphic rain-slick neon",
            characterContinuityNotes = "Keep Arjun's navy tactical jacket drenched",
            transitionSuggestion = "Smash Cut to Black",
            productionInstructions = "Hold 2 seconds of silence before dialogue."
        )
        assertTrue(editResult.isSuccess)
        assertEquals("Edited Tense Showdown Objective", editResult.getOrThrow().sceneObjective)
        assertEquals(18, editResult.getOrThrow().shotDurationSeconds)

        val approvedDir = orchestrator.approveDirectorSuggestion(suggestion.suggestionId)
        assertTrue(approvedDir.isSuccess)
        assertEquals("APPROVED", approvedDir.getOrThrow().approvalStatus)

        // Cost Approval: Request -> Cancel safely -> Request again -> Explicit Approve
        val proposal1 = orchestrator.requestPaidCostApproval(
            jobId = jobId,
            stepNumber = 11,
            providerId = GoogleVeoVideoAdapter.PROVIDER_ID,
            operationName = "Video Generation"
        )
        assertNull("Must not invent pricing when provider pricing is unverified", proposal1.verifiedEstimatedCostUsd)
        assertTrue(orchestrator.cancelCostProposal(proposal1.approvalId).isSuccess)
        assertEquals(
            "CANCELLED",
            database.phase25CostApprovalDao().getApprovalById(proposal1.approvalId)!!.decision
        )

        val proposal2 = orchestrator.requestPaidCostApproval(
            jobId = jobId,
            stepNumber = 11,
            providerId = GoogleVeoVideoAdapter.PROVIDER_ID,
            operationName = "Video Generation"
        )
        assertTrue(orchestrator.approveCostProposal(proposal2.approvalId, 25.0).isSuccess)
        val savedApproval = database.phase25CostApprovalDao().getApprovalById(proposal2.approvalId)!!
        assertEquals("APPROVED", savedApproval.decision)
        assertEquals(25.0, savedApproval.approvedBudgetUsd!!, 0.001)
    }

    @Test
    fun truthfulProductionReport_preservesApprovedPhase19EditsAndNeverFakesMp4() = runBlocking {
        val blueprint = sampleBlueprint()
        val created = orchestrator.createMovieProductionJob(blueprint) as CreateMovieJobResult.Created
        val jobId = created.job.jobId

        // Insert a pre-existing approved Phase 19 FilmEditVersion to confirm preservation
        database.filmEditVersionDao().upsert(
            FilmEditVersionEntity(
                versionId = "approved_cut_v1",
                projectId = created.job.projectId,
                versionType = "FINAL_CUT",
                versionNumber = 1,
                label = "Director's Approved Cut v1",
                actionType = "SNAPSHOT",
                timelineSnapshotJson = "[]",
                clipCount = 2,
                totalDurationMs = 42_000L,
                isApproved = true,
                isLocked = true
            )
        )

        val report = orchestrator.generateProductionReport(jobId)
        assertNotNull(report)
        assertFalse("Incomplete production must NEVER claim complete movie", report!!.isCompleteMovieAvailable)
        assertNull("Must NEVER return a fabricated MP4 path", report.finalMp4Location)
        assertFalse(report.isVerifiedRealMp4OnDisk)
        assertNull("Must NEVER invent total actual cost", report.totalActualCostUsd)

        val vault = orchestrator.buildAssetVaultSummary(created.job.projectId)
        assertEquals(1, vault.preservedApprovedEditVersionsCount)
    }

    @Test
    fun workManagerWorker_runsOrchestrationAndReturnsSuccess() = runBlocking {
        val created = orchestrator.createMovieProductionJob(sampleBlueprint()) as CreateMovieJobResult.Created
        val jobId = created.job.jobId
        Phase25ProductionWorker.testOrchestratorOverride = orchestrator

        val worker = TestListenableWorkerBuilder<Phase25ProductionWorker>(context)
            .setInputData(workDataOf(Phase25ProductionWorker.KEY_JOB_ID to jobId))
            .build()

        val result = worker.doWork()
        assertTrue(result is ListenableWorker.Result.Success)

        val step1 = database.phase25StepStateDao().getStep(jobId, 1)!!
        assertEquals(OrchestratorStepStatus.WAITING_FOR_APPROVAL.name, step1.status)
    }

    private fun sampleBlueprint(): MovieProductionBlueprint = MovieProductionBlueprint(
        projectId = "proj_p25_test",
        movieTitle = "Agnipath: Shadows of Kalinga",
        genre = "Action Thriller",
        language = MovieProductionLanguage.ODIA,
        targetDurationMinutes = 15,
        storyConcept = "A retired coastal ranger uncovers a smuggling ring threatening a historic temple town.",
        visualStyle = "Cinematic 35mm Anamorphic",
        cinematicQuality = "1080p Full HD (24fps)"
    )
}

/**
 * Deterministic JVM test fake for [Phase22GeminiGateway] used strictly inside unit/UI tests.
 */
internal class FakePhase22GeminiGateway(
    private val configured: Boolean = true
) : Phase22GeminiGateway {
    override fun isFirebaseConfigured(): Boolean = configured

    override suspend fun generateOriginalConcept(
        genre: String,
        language: String,
        visualStyle: String,
        seedPrompt: String
    ): Result<OriginalMovieConcept> = Result.success(
        OriginalMovieConcept(
            title = "Test Concept",
            genre = genre,
            language = language,
            logline = "Test logline",
            premise = seedPrompt
        )
    )

    override suspend fun generateStory(
        projectId: String,
        movieTitle: String,
        genre: String,
        language: String,
        durationMinutes: Int,
        storyConcept: String,
        targetAudience: String,
        visualStyle: String
    ): Result<AiStoryIntelligence> = Result.success(
        AiStoryIntelligence(
            projectId = projectId,
            movieTitle = movieTitle,
            genre = genre,
            language = language,
            durationMinutes = durationMinutes,
            storyConcept = storyConcept,
            targetAudience = targetAudience,
            visualStyle = visualStyle,
            logline = storyConcept,
            synopsis = "Full synopsis for $movieTitle in $language.",
            completeStory = "Full $language story arc for $movieTitle.",
            beginning = "Act 1 Setup",
            middle = "Act 2 Confrontation",
            climax = "Act 3 Climax",
            ending = "Act 3 Resolution"
        )
    )

    override suspend fun generateSceneBreakdown(
        movieTitle: String,
        genre: String,
        language: String,
        storyArc: String,
        sceneCount: Int
    ): Result<List<SceneBreakdownItem>> = Result.success(
        listOf(
            SceneBreakdownItem(
                sceneNumber = 1,
                slugline = "EXT. PARADIP DOCKS - NIGHT",
                summary = "Arjun confronts the smugglers in pouring monsoon rain.",
                characters = listOf("Arjun Rathore", "Vikramaditya"),
                mood = "Tension",
                estimatedDurationSec = 90,
                visualComplexity = "High"
            ),
            SceneBreakdownItem(
                sceneNumber = 2,
                slugline = "EXT. OLD TEMPLE COURTYARD - DAWN",
                summary = "Meera hands Arjun the ledger that exposes the syndicate.",
                characters = listOf("Arjun Rathore", "Meera Sen"),
                mood = "Resolve",
                estimatedDurationSec = 75,
                visualComplexity = "Medium"
            )
        )
    )

    override suspend fun generateScreenplayScene(
        projectId: String,
        sceneNumber: Int,
        scenePremise: String,
        movieTitle: String,
        genre: String,
        language: String,
        existingCharacters: List<String>,
        worldContextSummary: String,
        previousSceneSummary: String,
        characterProfilesContext: String
    ): Result<ScreenplayScene> = Result.success(
        ScreenplayScene(
            id = "sc_${projectId}_$sceneNumber",
            projectId = projectId,
            sceneNumber = sceneNumber,
            sceneTitle = if (sceneNumber == 1) "Harbor Ambush" else "Temple Courtyard Pact",
            intExt = "EXT.",
            location = if (sceneNumber == 1) "PARADIP DOCKS" else "TEMPLE COURTYARD",
            timeOfDay = if (sceneNumber == 1) "NIGHT" else "DAWN",
            characterNames = existingCharacters.ifEmpty { listOf("Arjun Rathore") },
            actionDescription = scenePremise,
            dialogues = listOf(
                SceneDialogue(
                    character = existingCharacters.firstOrNull() ?: "Arjun Rathore",
                    dialogueText = "This coast belongs to the people, not your syndicate.",
                    deliveryInstruction = "Steady, resonant baritone",
                    language = language,
                    emotionalExpression = "Determined"
                )
            ),
            emotionalDirection = "Rising suspense",
            sceneTransition = "CUT TO:"
        )
    )

    override suspend fun generateDialogue(
        characterName: String,
        sceneContext: String,
        emotion: String,
        targetLanguage: String,
        characterPersonalityAndStyle: String
    ): Result<HindiDialogueResult> = Result.success(
        HindiDialogueResult(
            characterName = characterName,
            sceneContext = sceneContext,
            dialogueHindiDevanagari = "सत्य को तूफ़ान भी नहीं मिटा सकता।",
            dialogueHinglish = "Satya ko toofan bhi nahi mita sakta.",
            dialogueOdia = "ସତ୍ୟକୁ ଝଡ଼ ମଧ୍ୟ ଲିଭାଇ ପାରିବ ନାହିଁ।",
            dialogueEnglishSub = "Not even a storm can erase the truth.",
            deliveryInstructions = "Steady, resonant baritone",
            emotionalExpressions = emotion
        )
    )

    override suspend fun reviseDialogue(
        existingDialogue: HindiDialogueResult,
        revisionInstruction: String,
        targetLanguage: String,
        characterPersonalityAndStyle: String
    ): Result<HindiDialogueResult> = Result.success(existingDialogue)

    override suspend fun generateWorldBuilding(
        projectContext: WorldBuildingProjectContext
    ): Result<WorldBuildingBible> = Result.success(
        WorldBuildingBible(
            projectId = projectContext.projectId,
            worldName = "Coastal Kalinga",
            eraAndGeography = "Rain-swept coastal harbor and ancient sandstone heritage town.",
            architectureAndSetDesign = "Kalinga temple stonework meets industrial maritime cranes",
            lightingAndAtmosphere = "Sodium vapor mist with deep monsoon blues",
            culturalAndWorldRules = listOf("Maintain wet specular reflections across all night exteriors"),
            keyLocations = listOf("Paradip Docks", "Ancient Sandstone Courtyard"),
            signaturePropsAndTextures = listOf("Brass lantern", "Weathered shipping manifest"),
            cameraAndColorNotes = "35mm anamorphic, cool cyan rain vs warm amber practicals"
        )
    )

    override suspend fun generateCharacterProfile(
        projectId: String,
        name: String,
        conceptOrRole: String
    ): Result<CharacterDnaProfile> = Result.success(
        CharacterDnaProfile(
            characterId = "char_${name.lowercase().replace(" ", "_")}",
            projectId = projectId,
            name = name,
            ageDescription = "Early 30s",
            facialAppearance = "Sharp jawline, intense watchful eyes",
            hairstyle = "Wind-swept dark hair",
            clothing = "Weathered navy tactical jacket",
            bodyAppearance = "Athletic build",
            personality = "Resolute, principled",
            voiceDescription = "Steady resonant baritone"
        )
    )

    override suspend fun analyzeApprovedSceneForDirection(
        scene: ScreenplayScene,
        movieTitle: String,
        genre: String,
        visualStyle: String,
        worldContextSummary: String
    ): Result<DirectorSceneAnalysisProposal> = Result.success(
        DirectorSceneAnalysisProposal(
            projectId = scene.projectId,
            sceneNumber = scene.sceneNumber,
            sceneTitle = scene.sceneTitle,
            suggestedCameraAngles = listOf("Low Angle", "Over-The-Shoulder"),
            suggestedShotTypes = listOf("Wide Establishing", "Dramatic Close-Up"),
            lightingDirection = "High-contrast cyan moonlight with warm key",
            atmosphereAndColorTone = "Teal & Gold anamorphic mist",
            sceneDirectionNotes = "Build tension slowly before cutting tight on Arjun's eyes.",
            cinematicShotPlan = listOf(
                DirectorShotPlanItem(
                    shotNumber = 1,
                    shotType = "Wide Establishing",
                    cameraAngle = "Eye Level",
                    cameraMovement = "Slow Dolly In",
                    lighting = "Moonlit Rain",
                    visualDescription = "Harbor skyline under monsoon clouds",
                    directorNote = "Hold 4 seconds for scale"
                ),
                DirectorShotPlanItem(
                    shotNumber = 2,
                    shotType = "Close-Up",
                    cameraAngle = "Low Angle",
                    cameraMovement = "Locked",
                    lighting = "Warm Rim Key",
                    visualDescription = "Arjun grips the manifest",
                    directorNote = "Capture eye resolve"
                )
            )
        )
    )
}
