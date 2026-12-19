package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.ai.CinemaGeminiAiService
import com.example.ai.providers.GenerationProviderRegistry
import com.example.data.local.*
import com.example.director.CreativeDomain
import com.example.director.IntelligentProviderRouter
import com.example.editor.EditorTimelineClip
import com.example.editor.EditorTrackType
import com.example.intelligence2.*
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
class Phase11CinemaIntelligenceE2ETest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var providerRouter: IntelligentProviderRouter
    private lateinit var storyDirectorEngine: StoryAndDirectorIntelligenceEngine
    private lateinit var cinematographyEngine: CinematographyAndPerformanceEngine
    private lateinit var regenContinuityEngine: SceneRegenerationAndContinuityEngine

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        val geminiService = CinemaGeminiAiService()
        val registry = GenerationProviderRegistry(database.providerConfigDao())
        providerRouter = IntelligentProviderRouter(context, registry, database.providerConfigDao())

        storyDirectorEngine = StoryAndDirectorIntelligenceEngine(
            context = context,
            database = database,
            geminiService = geminiService,
            providerRouter = providerRouter
        )
        cinematographyEngine = CinematographyAndPerformanceEngine(
            database = database,
            providerRouter = providerRouter
        )
        regenContinuityEngine = SceneRegenerationAndContinuityEngine(
            context = context,
            database = database,
            geminiService = geminiService,
            providerRouter = providerRouter
        )
    }

    @After
    fun tearDown() {
        database.close()
        File(context.filesDir, "exports").deleteRecursively()
    }

    private suspend fun seedSampleProject(pid: String) {
        database.movieProjectDao().insertOrUpdate(
            MovieProjectEntity(
                projectId = pid,
                title = "ORBITAL ECHO",
                genre = "Sci-Fi Thriller",
                language = "English",
                durationMinutes = 35,
                visualStyle = "Anamorphic IMAX",
                videoQuality = "4K Master",
                status = "IN_PRODUCTION",
                scenesCount = 2,
                completionPercent = 25,
                lastEdited = "Just now",
                synopsis = "An acoustic analyst uncovers an orbital blackout plot."
            )
        )
        database.storyIntelligenceDao().insertOrUpdate(
            StoryIntelligenceEntity(
                projectId = pid,
                movieTitle = "ORBITAL ECHO",
                genre = "Sci-Fi Thriller",
                language = "English",
                durationMinutes = 35,
                storyConcept = "Acoustic encryption inside a relay station",
                targetAudience = "Adult Sci-Fi",
                visualStyle = "Anamorphic IMAX",
                logline = "One technician hears the truth before the sky goes dark.",
                synopsis = "Two-scene thriller escalation.",
                completeStory = "Beginning -> Midpoint -> Climax -> Resolution",
                beginning = "Relay alert triggers at midnight.",
                middle = "Signal trace points to commander.",
                climax = "Power cut override inside core bay.",
                ending = "Transmission breaks free across orbit."
            )
        )
        database.characterDnaDao().insertAll(
            listOf(
                CharacterDnaEntity(
                    projectId = pid,
                    characterId = "char-aara",
                    name = "AARA",
                    ageDescription = "29",
                    facialAppearance = "Focused sharp eyes, light scar on left brow",
                    hairstyle = "Braided dark ponytail",
                    clothing = "Olive flight jacket",
                    bodyAppearance = "Athletic agile build",
                    personality = "Analytical and brave",
                    voiceDescription = "Crisp steady alto",
                    referenceImageUri = "content://portraits/aara.png",
                    consistencyDisclaimer = "Prompt reference only"
                ),
                CharacterDnaEntity(
                    projectId = pid,
                    characterId = "char-vikram",
                    name = "VIKRAM",
                    ageDescription = "42",
                    facialAppearance = "Weathered jaw",
                    hairstyle = "",
                    clothing = "Command uniform",
                    bodyAppearance = "Broad shoulders",
                    personality = "Secretive",
                    voiceDescription = "Deep baritone",
                    referenceImageUri = null,
                    consistencyDisclaimer = "No image ref"
                )
            )
        )
        database.screenplayDao().insertAll(
            listOf(
                ScreenplaySceneEntity(
                    projectId = pid,
                    sceneNumber = 1,
                    id = "$pid-s1",
                    sceneTitle = "Midnight Relay",
                    intExt = "INT.",
                    location = "RELAY CONTROL BAY",
                    timeOfDay = "NIGHT",
                    characterNamesJson = "[\"AARA\", \"VIKRAM\"]",
                    actionDescription = "AARA inspects the encrypted console holding a glowing key with a bandage on her wrist during rain.",
                    dialoguesJson = "[{\"character\":\"AARA\",\"line\":\"This carrier wave is inverted.\"}]",
                    emotionalDirection = "Quiet dread turning urgent",
                    sceneTransition = "CUT"
                ),
                ScreenplaySceneEntity(
                    projectId = pid,
                    sceneNumber = 2,
                    id = "$pid-s2",
                    sceneTitle = "Solar Lockout",
                    intExt = "INT.",
                    location = "RELAY CONTROL BAY",
                    timeOfDay = "DAY",
                    characterNamesJson = "[\"AARA\"]",
                    actionDescription = "AARA races across the steel catwalk toward the manual core switch.",
                    dialoguesJson = "[]",
                    emotionalDirection = "Explosive climax resolve",
                    sceneTransition = "CUT"
                )
            )
        )
        database.storyboardDao().insertShot(
            StoryboardShotEntity(
                projectId = pid,
                sceneNumber = 1,
                shotNumber = 1,
                id = "$pid-sh1",
                visualDescription = "AARA at encrypted relay console",
                characterPositioning = "Center frame",
                cameraAngle = "Low Angle",
                cameraMovement = "Slow Dolly In",
                lighting = "Cool cyan console glow",
                environment = "Relay Control Bay",
                imageGenerationPrompt = "Original Scene 1 Prompt",
                videoGenerationPrompt = "Original Video Prompt"
            )
        )
    }

    @Test
    fun test1_and_2_directorReasoning_and_storyIntelligence2_nonDestructive() = runBlocking {
        val pid = "p11-story-dir"
        seedSampleProject(pid)

        val recs = storyDirectorEngine.generateDirectorSceneRecommendations(pid)
        assertEquals(2, recs.size)
        assertEquals("OPENING_HOOK", recs[0].structuralActRole)
        assertEquals("CLIMAX_PEAK", recs[1].structuralActRole)

        val storyReport = storyDirectorEngine.analyzeStoryIntelligence2(pid)
        assertEquals("ORBITAL ECHO", storyReport.movieTitle)
        assertTrue(storyReport.suggestions.size >= 3)
        assertTrue(storyReport.pacingMetricsSummary.contains("2 scenes"))

        // Decision lock prevents overwrite without unlock
        val locked = storyDirectorEngine.recordCreativeDecision(
            projectId = pid,
            decisionId = "story_open_hook",
            domainCategory = "STORY_2_0",
            targetKey = "Opening Hook",
            status = "LOCKED",
            locked = true
        )
        assertTrue(locked.isLocked)

        val lockedResult = runCatching {
            storyDirectorEngine.recordCreativeDecision(
                projectId = pid,
                decisionId = "story_open_hook",
                domainCategory = "STORY_2_0",
                targetKey = "Opening Hook",
                status = "REJECTED",
                locked = false
            )
        }
        assertTrue("Locked creative decision must reject modification", lockedResult.isFailure)
    }

    @Test
    fun test3_and_4_hollywoodShotIntelligence_editableAndLocked_and_characterPerformance() = runBlocking {
        val pid = "p11-shots-perf"
        seedSampleProject(pid)

        val shots = cinematographyEngine.generateHollywoodShotIntelligence(pid)
        assertEquals(8, shots.size) // 4 shots per scene * 2 scenes
        assertEquals(10, HollywoodCameraMovement.values().size)

        val targetShot = shots.first()
        val editRes = cinematographyEngine.updateEditableShotRecommendation(
            projectId = pid,
            shotId = targetShot.shotId,
            movement = HollywoodCameraMovement.SLOW_MOTION,
            angle = "Dutch Low Angle 15deg",
            lens = "50mm Anamorphic T1.4",
            lighting = "Volumetric Cyan Backlight",
            fps = 120,
            note = "Slow-motion dramatic reveal"
        )
        assertTrue(editRes.isSuccess)

        val updatedShots = cinematographyEngine.generateHollywoodShotIntelligence(pid)
        val edited = updatedShots.first { it.shotId == targetShot.shotId }
        assertEquals(HollywoodCameraMovement.SLOW_MOTION, edited.cameraMovementStyle)
        assertEquals(120, edited.recommendedFps)
        assertEquals("EDITED", edited.status)

        // Lock shot and assert further edits are blocked
        storyDirectorEngine.recordCreativeDecision(
            projectId = pid,
            decisionId = targetShot.shotId,
            domainCategory = "SHOT_SPEC",
            targetKey = targetShot.shotId,
            status = "LOCKED",
            locked = true
        )
        val blockedEdit = cinematographyEngine.updateEditableShotRecommendation(
            projectId = pid,
            shotId = targetShot.shotId,
            movement = HollywoodCameraMovement.DRONE,
            angle = "High",
            lens = "18mm",
            lighting = "Flat",
            fps = 24,
            note = "Should fail"
        )
        assertTrue(blockedEdit.isFailure)

        // Character performance honors reference vs missing reference disclaimer honestly
        val perf = cinematographyEngine.generateCharacterPerformanceDirections(pid, 1, "google-veo")
        assertEquals(2, perf.size)
        val aara = perf.first { it.characterName == "AARA" }
        val vikram = perf.first { it.characterName == "VIKRAM" }
        assertTrue(aara.usesReferenceImage)
        assertFalse(vikram.usesReferenceImage)
        assertTrue(aara.consistencyDisclosure.contains("CANNOT guarantee 100%", ignoreCase = true))
        assertTrue(vikram.consistencyDisclosure.contains("WITHOUT a bound reference image", ignoreCase = true))
    }

    @Test
    fun test5_sceneRegeneration_lockGuard_apply_and_versionRestore() = runBlocking {
        val pid = "p11-regen"
        seedSampleProject(pid)

        val propRes = regenContinuityEngine.proposeSceneImprovement(
            projectId = pid,
            sceneNumber = 1,
            goal = SceneImprovementGoal.BETTER_CINEMATOGRAPHY
        )
        assertTrue(propRes.isSuccess)
        val prop = propRes.getOrThrow()
        assertTrue(prop.requiresApprovalBeforeCost)
        assertEquals(1, prop.versionNumber)

        // Scene in DB must remain unchanged until explicit user approval
        val beforeApply = database.screenplayDao().getScenesDirect(pid).first { it.sceneNumber == 1 }
        assertEquals(prop.previousAction, beforeApply.actionDescription)

        // Lock Master Screenplay -> approval/apply must be blocked
        database.creativeApprovalDao().upsertApproval(
            CreativeAssetApprovalEntity(
                projectId = pid,
                assetCategory = CreativeDomain.SCREENPLAY.name,
                assetKey = "master",
                approvalStatus = "LOCKED",
                isLocked = true
            )
        )
        val blockedApply = regenContinuityEngine.approveAndApplySceneRevision(pid, prop.revisionId)
        assertTrue("Locked Screenplay must block revision apply", blockedApply.isFailure)

        // Unlock -> approve & apply succeeds
        database.creativeApprovalDao().upsertApproval(
            CreativeAssetApprovalEntity(
                projectId = pid,
                assetCategory = CreativeDomain.SCREENPLAY.name,
                assetKey = "master",
                approvalStatus = "APPROVED",
                isLocked = false
            )
        )
        val applied = regenContinuityEngine.approveAndApplySceneRevision(pid, prop.revisionId)
        assertTrue(applied.isSuccess)
        val afterApply = database.screenplayDao().getScenesDirect(pid).first { it.sceneNumber == 1 }
        assertEquals(prop.proposedAction, afterApply.actionDescription)

        // Restore back to pre-change baseline preserves lossless version audit
        val restored = regenContinuityEngine.restoreSceneRevision(pid, prop.revisionId, restoreToPreviousBaseline = true)
        assertTrue(restored.isSuccess)
        val afterRestore = database.screenplayDao().getScenesDirect(pid).first { it.sceneNumber == 1 }
        assertEquals(prop.previousAction, afterRestore.actionDescription)
        val history = database.sceneRevisionHistoryDao().getForScene(pid, 1)
        assertEquals(2, history.size)
        assertEquals("RESTORED", history.first().status)
    }

    @Test
    fun test6_honest16AgentCollaboration_flagsUnconfiguredBackends() = runBlocking {
        val pid = "p11-agents"
        seedSampleProject(pid)

        val agents = storyDirectorEngine.coordinateAll16Specialists(pid)
        assertEquals(16, agents.size)
        assertEquals(16, agents.map { it.role }.distinct().size)

        val voiceAgent = agents.first { it.role == CollaborationAgentRole.VOICE_DIRECTOR }
        val musicAgent = agents.first { it.role == CollaborationAgentRole.MUSIC_DIRECTOR }
        val videoAgent = agents.first { it.role == CollaborationAgentRole.VIDEO_PRODUCTION_SPECIALIST }
        assertEquals(AgentExecutionBacking.NOT_CONFIGURED, voiceAgent.backing)
        assertEquals(AgentExecutionBacking.NOT_CONFIGURED, musicAgent.backing)
        assertEquals(AgentExecutionBacking.NOT_CONFIGURED, videoAgent.backing)
    }

    @Test
    fun test7_and_8_qualityAnalyzerSeparatesMeasurableVsUnavailable_and_optimizerNoSilentSwitch() = runBlocking {
        val pid = "p11-qc-opt"
        seedSampleProject(pid)

        // Seed duplicate assets to verify duplicate detection
        database.generatedAssetDao().insertAsset(
            GeneratedAssetEntity(
                assetId = "dup1",
                projectId = pid,
                sceneId = "$pid-s1",
                sceneNumber = 1,
                shotNumber = 1,
                title = "Shot 1 v1",
                mediaType = "IMAGE",
                assetUri = "/tmp/same.png",
                thumbnailUri = null,
                providerName = "Gemini",
                prompt = "AARA in relay control bay",
                aspectRatio = "16:9",
                resolution = "1080p",
                durationSeconds = null,
                createdAt = 100L
            )
        )
        database.generatedAssetDao().insertAsset(
            GeneratedAssetEntity(
                assetId = "dup2",
                projectId = pid,
                sceneId = "$pid-s1",
                sceneNumber = 1,
                shotNumber = 2,
                title = "Shot 1 dup",
                mediaType = "IMAGE",
                assetUri = "/tmp/same.png",
                thumbnailUri = null,
                providerName = "Gemini",
                prompt = "AARA in relay control bay",
                aspectRatio = "16:9",
                resolution = "1080p",
                durationSeconds = null,
                createdAt = 200L
            )
        )

        val qc = regenContinuityEngine.analyzeCinematicQuality(pid)
        assertEquals(10, qc.dimensions.size)
        val exportDim = qc.dimensions.first { it.dimensionName == "Export Output Quality" }
        val dialogueDim = qc.dimensions.first { it.dimensionName == "Dialogue Naturalness" }
        assertNull("Without valid ftyp MP4, Export score must be null", exportDim.numericScoreOutOf100)
        assertEquals("UNAVAILABLE", exportDim.evaluationBasis)
        assertFalse("Dialogue quality is subjective", dialogueDim.isMeasurable)
        assertNull(dialogueDim.numericScoreOutOf100)

        val opt = regenContinuityEngine.optimizeProductionPlan(pid)
        assertTrue(opt.reusableLocations.contains("RELAY CONTROL BAY"))
        assertEquals(1, opt.duplicateAssetsDetected)
        assertTrue(opt.requiresUserApprovalToApply)
        assertTrue(opt.preferredProviderCompatibilityNote.contains("No silent switching", ignoreCase = true) ||
            opt.preferredProviderCompatibilityNote.contains("google-veo"))
    }

    @Test
    fun test9_and_10_continuity12DimensionsPersistence_and_multilingualPromptStudio() = runBlocking {
        val pid = "p11-cont-prm"
        seedSampleProject(pid)

        val findings = regenContinuityEngine.analyze12DimensionContinuity(pid)
        val coveredDimensions = findings.map { it.dimension }.toSet()
        assertEquals(12, ContinuityDimension.values().size)
        assertEquals(12, coveredDimensions.size)

        // Hard CUT shifting NIGHT -> DAY on same location must trigger CRITICAL TIME_OF_DAY finding
        val timeCritical = findings.first { it.dimension == ContinuityDimension.TIME_OF_DAY }
        assertEquals("CRITICAL", timeCritical.severity)
        assertEquals("PENDING", timeCritical.userDecision)

        // Persist user dismissal -> survives re-analysis
        regenContinuityEngine.resolveContinuityFinding(pid, timeCritical, "DISMISSED", "Intentional jump cut")
        val afterResolve = regenContinuityEngine.analyze12DimensionContinuity(pid)
        val persisted = afterResolve.first { it.warningKey == timeCritical.warningKey }
        assertEquals("DISMISSED", persisted.userDecision)

        // Prompt Studio in English, Hindi, Odia
        assertEquals(12, PromptCategory.values().size)
        val en = cinematographyEngine.generatePromptPackage(pid, 1, PromptCategory.IMAGE_GENERATION, PromptLanguage.ENGLISH, "gemini-image-services")
        val hi = cinematographyEngine.generatePromptPackage(pid, 1, PromptCategory.TEXT_TO_VIDEO, PromptLanguage.HINDI, "google-veo")
        val or = cinematographyEngine.generatePromptPackage(pid, 1, PromptCategory.MUSIC_GENERATION, PromptLanguage.ODIA, "suno-unconfigured")
        assertTrue(en.promptBody.contains("RELAY CONTROL BAY"))
        assertTrue(hi.promptBody.contains("स्थान:"))
        assertTrue(or.promptBody.contains("ସ୍ଥାନ:"))

        val saved = database.cinematicPromptStudioDao().getForProject(pid)
        assertEquals(3, saved.size)
    }

    @Test
    fun test12_movieReviewHonestAboutMissingMp4_vs_validMp4() = runBlocking {
        val pid = "p11-review"
        seedSampleProject(pid)

        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        exportsDir.listFiles()?.forEach { it.delete() }

        val reviewNoMp4 = storyDirectorEngine.generateAdvancedMovieReview(pid)
        assertFalse(reviewNoMp4.hasVerifiedRenderedMp4)
        assertTrue(reviewNoMp4.reviewScopeDisclosure.contains("NO VERIFIED RENDERED MP4", ignoreCase = true))
        assertTrue(reviewNoMp4.visualConsistency.contains("NOT EVALUATED ON VIDEO", ignoreCase = true))

        // Write a tiny fake 20-byte invalid .mp4 -> still must NOT count as valid MP4!
        File(exportsDir, "tiny_invalid.mp4").writeText("not-an-mp4")
        val reviewInvalidMp4 = storyDirectorEngine.generateAdvancedMovieReview(pid)
        assertFalse(reviewInvalidMp4.hasVerifiedRenderedMp4)

        // Write valid >=64 byte MP4 ftyp header + clip on timeline
        val validHeader = ByteArray(128).apply {
            "ftypisom".toByteArray(Charsets.ISO_8859_1).copyInto(this, destinationOffset = 4)
        }
        File(exportsDir, "master_cut.mp4").writeBytes(validHeader)
        database.editorTimelineDao().insertClip(
            EditorTimelineClip(
                projectId = pid,
                trackType = EditorTrackType.MAIN_VIDEO,
                title = "Scene 1",
                filePath = "/tmp/s1.mp4",
                startOffsetMs = 0L,
                durationMs = 5000L
            )
        )
        val reviewWithMp4 = storyDirectorEngine.generateAdvancedMovieReview(pid)
        assertTrue(reviewWithMp4.hasVerifiedRenderedMp4)
        assertTrue(reviewWithMp4.reviewScopeDisclosure.contains("master_cut.mp4"))
    }

    @Test
    fun testMigration5to6_preservesExistingV5RowsAndCreatesPhase11Tables() {
        val dbName = "migration_5_to_6_test.db"
        context.deleteDatabase(dbName)

        // Manually construct a v5 database with existing v5 row
        val openHelper = FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(5) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `movie_projects` (`projectId` TEXT NOT NULL, `title` TEXT NOT NULL, `genre` TEXT NOT NULL, `language` TEXT NOT NULL, `durationMinutes` INTEGER NOT NULL, `visualStyle` TEXT NOT NULL, `synopsis` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`projectId`))")
                        db.execSQL("INSERT INTO `movie_projects` VALUES ('v5-proj', 'OLD V5 FILM', 'Drama', 'Hindi', 90, '35mm', 'Preserved story', 12345)")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        val v5Db = openHelper.writableDatabase
        CinemaAppDatabase.MIGRATION_5_6.migrate(v5Db)

        // Verify v5 row preserved
        v5Db.query("SELECT title FROM movie_projects WHERE projectId = 'v5-proj'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("OLD V5 FILM", c.getString(0))
        }

        // Verify all 4 Phase 11 tables exist & accept writes
        v5Db.execSQL("INSERT INTO `phase11_scene_revisions` VALUES ('r1','v5-proj',1,1,'REALISM','a','e','p','a2','e2','p2','PROPOSED','LOCAL',1)")
        v5Db.execSQL("INSERT INTO `phase11_prompt_studio` VALUES ('pr1','v5-proj',1,'IMAGE','Odia','gemini-image-services','ok','Title','Body',1,1)")
        v5Db.execSQL("INSERT INTO `phase11_continuity_resolutions` VALUES ('v5-proj','w1',1,'CLOTHING','APPROVED','ok',1)")
        v5Db.execSQL("INSERT INTO `phase11_creative_decisions` VALUES ('v5-proj','d1','STORY_2_0','Hook','ACCEPTED','{}',0,1)")

        v5Db.query("SELECT COUNT(*) FROM phase11_prompt_studio").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(1, c.getInt(0))
        }
        v5Db.close()
        context.deleteDatabase(dbName)
    }
}
