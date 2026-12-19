package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.ai.CinemaGeminiAiService
import com.example.ai.providers.GenerationJobManager
import com.example.ai.providers.GenerationProviderRegistry
import com.example.automation15.*
import com.example.character14.ReferenceAngleType
import com.example.character14.SupremeCharacterConsistencyEngine
import com.example.data.local.*
import com.example.director.IntelligentProviderRouter
import com.example.director.ProductionQualityControlAndScriptDoctor
import com.example.editor.AutomaticFilmAssemblyEngine
import com.example.editor.ContinuityAuditManager
import com.example.production13.ProductionResolutionOption
import com.example.production13.SupremeVisualProductionManager
import com.example.production13.VisualRealismAndEnhancementEngine
import com.example.ui.screens.S2MStoryAndScreenplayTab
import com.example.ui.screens.S2MWizardAndCostTab
import com.example.ui.screens.S2MQcExportAndHistoryTab
import com.example.ui.theme.DarkCinematicTheme
import com.example.testing.FirebaseTestIsolation
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase15StoryToMovieE2ETest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var geminiService: CinemaGeminiAiService
    private lateinit var providerRegistry: GenerationProviderRegistry
    private lateinit var providerRouter: IntelligentProviderRouter
    private lateinit var characterEngine: SupremeCharacterConsistencyEngine
    private lateinit var visualManager: SupremeVisualProductionManager
    private lateinit var exporter: HonestMovieExporter
    private lateinit var engine: SupremeStoryToMovieEngine

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        FirebaseTestIsolation.initIsolatedDefaultFirebaseApp(
            context = context,
            applicationId = "1:1234567890:android:phase15test",
            projectId = "bikash-ai-studio-test",
            apiKey = "test-init-placeholder-key"
        )
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        geminiService = CinemaGeminiAiService()
        providerRegistry = GenerationProviderRegistry(database.providerConfigDao())
        providerRouter = IntelligentProviderRouter(context, providerRegistry, database.providerConfigDao())
        val jobManager = GenerationJobManager(context, database.generationJobDao(), database.generatedAssetDao(), providerRegistry)
        val continuityManager = ContinuityAuditManager(database)
        characterEngine = SupremeCharacterConsistencyEngine(context, database, providerRegistry, providerRouter)
        val realismEngine = VisualRealismAndEnhancementEngine(context, database.visualAssetVersionDao(), database.visualQualityControlDao())
        visualManager = SupremeVisualProductionManager(
            context = context,
            database = database,
            providerRegistry = providerRegistry,
            providerRouter = providerRouter,
            jobManager = jobManager,
            continuityAuditManager = continuityManager,
            characterEngine = characterEngine,
            realismAndEnhancementEngine = realismEngine
        )
        val autoAssembly = AutomaticFilmAssemblyEngine(context, database)
        val qcAndDoctor = ProductionQualityControlAndScriptDoctor(context, database, geminiService, continuityManager, providerRouter)
        exporter = HonestMovieExporter(context, database, providerRegistry, providerRouter, autoAssembly, qcAndDoctor, characterEngine)
        engine = SupremeStoryToMovieEngine(
            context = context,
            database = database,
            geminiService = geminiService,
            providerRegistry = providerRegistry,
            providerRouter = providerRouter,
            characterEngine = characterEngine,
            visualManager = visualManager,
            exporter = exporter
        )
    }

    @After
    fun tearDown() {
        database.close()
        File(context.filesDir, "phase15_exports").deleteRecursively()
        File(context.filesDir, "adya_generated_assets").deleteRecursively()
        File(context.filesDir, "phase15_test_refs").deleteRecursively()
        FirebaseTestIsolation.clearAllFirebaseApps(context)
    }

    private fun saveTestRefBitmap(fileName: String): String {
        val dir = File(context.filesDir, "phase15_test_refs").apply { mkdirs() }
        val file = File(dir, fileName)
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.DKGRAY)
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return Uri.fromFile(file).toString()
    }

    @Test
    fun testRoomMigration8To9PreservesDataAndCreatesAllPhase15Tables() {
        val dbName = "migration_8_9_test.db"
        context.deleteDatabase(dbName)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(8) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS phase14_character_profiles (projectId TEXT NOT NULL, characterId TEXT NOT NULL, characterName TEXT NOT NULL, role TEXT NOT NULL, biography TEXT NOT NULL, ageAppearance TEXT NOT NULL, faceDescription TEXT NOT NULL, hairStyle TEXT NOT NULL, hairColor TEXT NOT NULL, eyeDescription TEXT NOT NULL, skinAppearance TEXT NOT NULL, bodyProportions TEXT NOT NULL, clothing TEXT NOT NULL, accessories TEXT NOT NULL, distinctiveFeatures TEXT NOT NULL, personality TEXT NOT NULL, emotionalCharacteristics TEXT NOT NULL, voiceDescription TEXT NOT NULL, dialogueStyle TEXT NOT NULL, relationshipsSummary TEXT NOT NULL, isFaceLocked INTEGER NOT NULL, isHairLocked INTEGER NOT NULL, isClothingLocked INTEGER NOT NULL, isAccessoriesLocked INTEGER NOT NULL, isBodyLocked INTEGER NOT NULL, isDistinctiveLocked INTEGER NOT NULL, isVoiceLocked INTEGER NOT NULL, profileVersion INTEGER NOT NULL, approvalStatus TEXT NOT NULL, updatedAt INTEGER NOT NULL, PRIMARY KEY(projectId, characterId))")
                        db.execSQL("INSERT INTO phase14_character_profiles VALUES ('p-keep', 'c1', 'Arjun', 'Lead', '', '30', 'Sharp', '', '', '', '', '', '', '', '', '', '', '', '', '', 1, 0, 0, 0, 0, 0, 0, 1, 'APPROVED', 1)")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        val writable = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_8_9.migrate(writable)

        val charCursor = writable.query("SELECT characterName FROM phase14_character_profiles WHERE projectId = 'p-keep'")
        assertTrue(charCursor.moveToFirst())
        assertEquals("Arjun", charCursor.getString(0))
        charCursor.close()

        listOf(
            "phase15_movie_workflows",
            "phase15_story_versions",
            "phase15_screenplay_versions",
            "phase15_scene_breakdowns",
            "phase15_scene_job_matrix",
            "phase15_audio_cues",
            "phase15_movie_exports"
        ).forEach { table ->
            val c = writable.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'")
            assertTrue("Missing table $table", c.moveToFirst())
            c.close()
        }
        writable.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun testEndToEndStoryToFullMoviePipelineWithHonestProvidersPauseResumeAndExportGuards() = runBlocking {
        val pid = "proj-p15-e2e"
        val refUri = saveTestRefBitmap("hero_front.png")

        // Pre-seed a Phase 14 character profile with approved locked reference
        characterEngine.saveOrUpdateProfile(
            SupremeCharacterProfileEntity(
                projectId = pid,
                characterId = "char-p15-hero",
                characterName = "Aarav",
                role = "Lead",
                biography = "Coast guard rescuer",
                ageAppearance = "32",
                faceDescription = "Weathered jawline, keen amber-brown eyes",
                hairStyle = "Short windblown crop",
                hairColor = "Black",
                eyeDescription = "Warm brown",
                skinAppearance = "Natural bronze",
                bodyProportions = "Athletic",
                clothing = "Yellow storm parka",
                accessories = "Marine compass",
                distinctiveFeatures = "Scar above eyebrow",
                personality = "Courageous",
                emotionalCharacteristics = "Steady under crisis",
                voiceDescription = "Resonant baritone",
                dialogueStyle = "Direct Hindi",
                relationshipsSummary = "Brother to Meera",
                isFaceLocked = true,
                approvalStatus = "APPROVED"
            )
        ).getOrThrow()
        characterEngine.addCharacterReference(pid, "char-p15-hero", ReferenceAngleType.FRONT_FACE, refUri, approveImmediately = true, lockImmediately = true).getOrThrow()

        // 1. Module 1 & 14: One-input wizard + Cost Estimate (paid approval initially false)
        val wizardConfig = MovieCreationWizardConfig(
            projectId = pid,
            movieTitle = "Samudra Ki Aag",
            storyConcept = "A rescue officer braves a cyclone to save trapped fishermen in Odisha.",
            genre = "Action Drama",
            language = MovieLanguage.HINDI,
            targetDurationMinutes = 10,
            visualStyle = "Photorealistic Cinema",
            selectedCharacterIds = listOf("char-p15-hero"),
            referenceImageUris = listOf(refUri),
            preferredImageProviderId = "standalone-seedance-original",
            preferredVideoProviderId = "google-veo",
            targetOutputQuality = ProductionResolutionOption.RES_1080P,
            advanced = AdvancedMovieSettings(
                includeNarration = false,
                paidGenerationApproved = false
            )
        )
        val wf = engine.createOrUpdateWizardProject(wizardConfig)
        assertEquals("Hindi", wf.language)
        val estimate = engine.buildProductionCostEstimate(wizardConfig)
        assertTrue(estimate.isEstimateDisclaimer.contains("ESTIMATE ONLY"))
        assertTrue(estimate.totalScenes >= 2)
        assertTrue(estimate.requiresUserApprovalForPaid)

        // 2. Module 2: Story development + user edit + lock guard
        val storyDraft = engine.developStory(pid).getOrThrow()
        assertFalse(storyDraft.isApproved)
        val approvedStory = engine.updateAndApproveStory(
            pid,
            EditableStoryBlueprint(
                projectId = pid,
                versionNumber = storyDraft.versionNumber,
                logline = "A coast guard veteran risks everything inside a super-cyclone.",
                completeSynopsis = storyDraft.completeSynopsis,
                mainPlot = storyDraft.mainPlot,
                subplots = listOf("Sibling reconciliation"),
                characterArcs = listOf("Aarav overcomes past guilt"),
                openingSequence = storyDraft.openingSequence,
                turningPoints = listOf("Storm surge warning"),
                climax = "Helicopter cliffside rescue at midnight.",
                ending = "Harbor survivors reunite at dawn.",
                aiSource = storyDraft.aiSource,
                isApproved = true,
                isLocked = true
            ),
            approve = true
        ).getOrThrow()
        assertTrue(approvedStory.isLocked)
        assertTrue(engine.developStory(pid).isFailure) // Locked story cannot be silently overwritten

        // 3. Module 3: Complete screenplay + edit & approve
        val spSnap = engine.generateCompleteScreenplay(pid).getOrThrow()
        assertTrue(spSnap.sceneCount >= 2)
        val scenes = database.screenplayDao().getScenesDirect(pid)
        assertEquals(spSnap.sceneCount, scenes.size)
        val approvedSp = engine.updateAndApproveScreenplay(pid, scenes, approve = true).getOrThrow()
        assertTrue(approvedSp.isApproved)

        // 4. Module 4, 5 & 6: Breakdowns, Storyboard, Character & World Prep
        val breakdowns = engine.buildSceneBreakdowns(pid, autoApprove = true).getOrThrow()
        assertEquals(scenes.size, breakdowns.size)
        val shots = engine.generateStoryboardForProject(pid, approveImmediately = true).getOrThrow()
        assertEquals(scenes.size * 2, shots.size)
        val charPrep = engine.prepareCharactersAndWorld(pid, allowProceedWithoutRefs = true)
        assertTrue(charPrep.preparedCharacterNames.contains("Aarav"))
        assertTrue(charPrep.lockedCharacterCount >= 1)
        assertTrue(charPrep.approvedReferenceCount >= 1)

        // 5. Module 9 Gate: Starting production before paid approval is blocked!
        val blockedStart = engine.startAutomatedProduction(pid)
        assertTrue("Expected paid approval gate before running paid video provider", blockedStart.isFailure)

        // Grant explicit paid approval, test pause, resume, and run full 16-step pipeline
        engine.approvePaidGeneration(pid, true)
        val paused = engine.pauseProduction(pid)
        assertEquals("PAUSED", paused?.executionStatus)

        val snapshot = engine.resumeProduction(pid).getOrThrow()

        // 6. Module 7 & 8: Verify 16-step matrix, clip split, & honest API_NOT_CONFIGURED reporting
        assertEquals(scenes.size * 16, snapshot.jobMatrix.size)
        val keyframeJobs = snapshot.jobMatrix.filter { it.stepNumber == ScenePipelineStep.KEYFRAME_IMAGE_GEN.stepNumber }
        assertTrue("Expected standalone image keyframes to succeed", keyframeJobs.all { it.status == "COMPLETED" })

        val videoJobs = snapshot.jobMatrix.filter { it.stepNumber == ScenePipelineStep.VIDEO_CLIP_GEN.stepNumber }
        assertTrue("Unconfigured google-veo must honestly report API_NOT_CONFIGURED", videoJobs.all { it.status == "API_NOT_CONFIGURED" })

        val lipSyncJobs = snapshot.jobMatrix.filter { it.stepNumber == ScenePipelineStep.LIP_SYNC_READINESS.stepNumber }
        assertTrue("Unconfigured lip-sync must honestly report API_NOT_CONFIGURED", lipSyncJobs.all { it.status == "API_NOT_CONFIGURED" })

        assertNotNull(snapshot.durationClipPlan)
        assertEquals(15, snapshot.durationClipPlan?.providerMaxClipSeconds)

        // 7. Module 10 & 11: Audio cues (no unrequested narration) & timeline assembly
        assertTrue(snapshot.audioCues.isNotEmpty())
        assertTrue("Narration should not be generated when includeNarration=false", snapshot.audioCues.none { it.isOptionalNarration })
        val timelineClips = database.editorTimelineDao().getClipsForProject(pid)
        assertTrue(timelineClips.isNotEmpty())

        // 8. Module 12: Final Movie QC returns honest WARNING/READY (not fake 100% READY when video API unconfigured)
        val qc = snapshot.qcReport!!
        assertTrue(qc.warnings.isNotEmpty())
        assertNotEquals(MovieQcStatus.READY, qc.overallStatus)

        // 9. Module 13: Honest MP4 export NEVER fabricates dummy 0x55 MP4 on JVM/headless environment
        val exportResult = exporter.exportMovieHonest(
            pid,
            HonestMovieExportConfig(outputFileName = "SAMUDRA_TEST.mp4", requestedResolution = ProductionResolutionOption.RES_1080P)
        )
        assertFalse("Headless Robolectric must not pretend a fake MP4 is playable", exportResult.isRealPlayableMp4)
        assertTrue(exportResult.exportRecord.exportStatus in listOf("BLOCKED", "FAILED"))

        // 10. Module 15: Project history & reopen seamlessly restores state
        val history = engine.getMovieHistorySummaries()
        assertTrue(history.any { it.workflow.projectId == pid && it.approvedStoryVersion == approvedStory.versionNumber })
        val reopened = engine.reopenMovieProject(pid).getOrThrow()
        assertEquals("Samudra Ki Aag", reopened.workflow?.movieTitle)
        assertTrue(reopened.jobMatrix.isNotEmpty())
    }

    @Test
    fun testOdiaLanguageWithOptionalNarrationAndCancelRetryFlow() = runBlocking {
        val pid = "proj-p15-odia"
        val cfg = MovieCreationWizardConfig(
            projectId = pid,
            movieTitle = "Konark Dawn",
            storyConcept = "A sculptor protects sacred stone carvings before monsoon floods.",
            genre = "Historical",
            language = MovieLanguage.ODIA,
            targetDurationMinutes = 6,
            preferredImageProviderId = "standalone-seedance-original",
            preferredVideoProviderId = "seedance-video",
            advanced = AdvancedMovieSettings(includeNarration = true, paidGenerationApproved = true)
        )
        engine.createOrUpdateWizardProject(cfg)
        engine.developStory(pid).getOrThrow()
        engine.generateCompleteScreenplay(pid).getOrThrow()
        val snapshot = engine.startAutomatedProduction(pid).getOrThrow()

        assertTrue("Optional narration cues must exist when enabled", snapshot.audioCues.any { it.isOptionalNarration && it.language == "Odia" })
        val cancelled = engine.cancelProduction(pid)
        assertEquals("CANCELLED", cancelled?.executionStatus)
        val retried = engine.retryFailedSteps(pid).getOrThrow()
        assertNotEquals("CANCELLED", retried.workflow?.executionStatus)
    }

    @Test
    fun testPhase15ComposeUiTabsRenderAndTriggerWizardStoryAndExport() {
        var wizardSaved = false
        var storyDeveloped = false
        var exportTriggered = false

        val sampleEstimate = ProductionCostEstimate(
            projectId = "proj-ui-15",
            totalScenes = 3,
            totalStoryboardShots = 6,
            estimatedImageGenerations = 6,
            estimatedVideoClipSegments = 6,
            estimatedVoiceCues = 3,
            estimatedAudioCues = 7,
            estimatedCredits = 48,
            estimatedProcessingMinutesRange = "2–6 min",
            paidProviderCallsCount = 6,
            freeLocalStepsCount = 42,
            imageProviderStatus = com.example.director.VerifiedProviderStatus.LOCAL_ON_DEVICE,
            videoProviderStatus = com.example.director.VerifiedProviderStatus.UNCONFIGURED,
            requiresUserApprovalForPaid = true,
            userApprovedPaid = false
        )
        val sampleSnap = StoryToMovieWorkspaceSnapshot(
            costEstimate = sampleEstimate,
            qcReport = FinalMovieQcReport(
                projectId = "proj-ui-15",
                overallStatus = MovieQcStatus.WARNING,
                checks = emptyList(),
                passedChecks = listOf("Screenplay ready"),
                warnings = listOf("Cloud video provider unconfigured"),
                blockingIssues = emptyList(),
                summaryText = "QC WARNING: 1 passed, 1 warning"
            )
        )

        composeTestRule.setContent {
            DarkCinematicTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    S2MWizardAndCostTab(
                        projectId = "proj-ui-15",
                        workspace = sampleSnap,
                        characterProfiles = emptyList(),
                        onSaveWizard = { wizardSaved = true },
                        onApprovePaid = {}
                    )
                    S2MStoryAndScreenplayTab(
                        projectId = "proj-ui-15",
                        workspace = sampleSnap,
                        onDevelopStory = { storyDeveloped = true },
                        onSaveApproveStory = { _, _ -> },
                        onGenerateScreenplay = {},
                        onApproveScreenplay = {}
                    )
                    S2MQcExportAndHistoryTab(
                        workspace = sampleSnap,
                        exportProgress = 0 to "",
                        onRunExport = { exportTriggered = true },
                        onReopenProject = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("One-Input Movie Creation Wizard").assertIsDisplayed()
        composeTestRule.onNodeWithTag("s2m_save_wizard_button").performScrollTo().performClick()
        assertTrue(wizardSaved)

        composeTestRule.onNodeWithTag("s2m_develop_story_button").performScrollTo().performClick()
        assertTrue(storyDeveloped)

        composeTestRule.onNodeWithTag("s2m_export_mp4_button").performScrollTo().performClick()
        assertTrue(exportTriggered)
    }
}
