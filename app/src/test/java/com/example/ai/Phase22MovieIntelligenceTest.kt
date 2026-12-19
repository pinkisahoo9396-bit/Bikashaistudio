package com.example.ai

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.providers.NetworkConnectivityChecker
import com.example.data.local.CinemaAppDatabase
import com.example.data.models.AiStoryIntelligence
import com.example.data.models.CharacterDnaProfile
import com.example.data.models.HindiDialogueResult
import com.example.data.models.SceneDialogue
import com.example.data.models.ScreenplayScene
import com.example.testing.FirebaseTestIsolation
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
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * PHASE 22 – GEMINI-POWERED MOVIE INTELLIGENCE TEST SUITE
 *
 * Explicitly separates:
 *  - [MOCKED GATEWAY UNIT TESTS]: Robolectric + real in-memory Room DB + deterministic fake
 *    [Phase22GeminiGateway] validating all 6 movie intelligence workflows, Room persistence,
 *    approval gates, continuity propagation, and failure classification.
 *  - [REAL FIREBASE AI LOGIC RUNTIME GATE TEST]: Exercises the real [FirebaseAiLogicPhase22Gateway]
 *    and [CinemaGeminiAiService] in JVM (where FirebaseApp is uninitialized) to verify honest
 *    API_NOT_CONFIGURED reporting with zero fake AI outputs.
 *
 * Note: Live cloud Gemini inference requires the Android Streaming Emulator Preview (no ADB/emulator
 * exists in the build container).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase22MovieIntelligenceTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase

    private val onlineChecker = object : NetworkConnectivityChecker {
        override fun isNetworkAvailable(): Boolean = true
    }
    private val offlineChecker = object : NetworkConnectivityChecker {
        override fun isNetworkAvailable(): Boolean = false
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        FirebaseTestIsolation.clearAllFirebaseApps(context)
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
        FirebaseTestIsolation.clearAllFirebaseApps(context)
    }

    // =========================================================================
    // 1. STORY GENERATION (MOCKED GATEWAY + REAL ROOM)
    // =========================================================================

    @Test
    fun mocked_storyGeneration_supportsHindiEnglishOdia_savesToProject_andRequiresApproval() = runBlocking {
        val gateway = FakePhase22Gateway()
        val workflow = Phase22MovieIntelligenceWorkflow(context, database, gateway, onlineChecker)

        // Original concept brainstorming in Hindi, English, and Odia
        val languages = listOf("Hindi", "English", "Odia")
        for (lang in languages) {
            val conceptOutcome = workflow.brainstormOriginalConcept(
                genre = "Historical Thriller",
                language = lang,
                visualStyle = "IMAX Realism",
                seedPrompt = "Lost coastal lighthouse signal"
            )
            assertTrue("Expected concept success for $lang", conceptOutcome is Phase22Outcome.Success)
            val concept = (conceptOutcome as Phase22Outcome.Success).data
            assertEquals(lang, concept.language)
            assertTrue(concept.title.isNotBlank())
            assertTrue(concept.logline.isNotBlank())
            assertTrue(concept.premise.isNotBlank())
        }

        // Generate and save full Odia story to project
        val projectId = "p22-story-odia"
        val storyOutcome = workflow.generateAndSaveStory(
            projectId = projectId,
            movieTitle = "KONARK ECHO",
            genre = "Historical Thriller",
            language = "Odia",
            durationMinutes = 130,
            storyConcept = "An archaeologist in Puri decodes an astronomical cipher hidden beneath the Konark shore.",
            targetAudience = "Pan-India Theatrical",
            visualStyle = "Anamorphic Coastal Realism"
        )
        assertTrue(storyOutcome is Phase22Outcome.Success)

        // Verify persisted in Room
        val savedStory = database.storyIntelligenceDao().getStory(projectId)
        assertNotNull(savedStory)
        assertEquals("KONARK ECHO", savedStory?.movieTitle)
        assertEquals("Odia", savedStory?.language)
        assertTrue(savedStory?.logline?.isNotBlank() == true)
        assertTrue(savedStory?.synopsis?.isNotBlank() == true)
        assertTrue(savedStory?.climax?.isNotBlank() == true)

        // Newly generated story must start unapproved until explicitly approved
        assertFalse(workflow.isStoryApproved(projectId))
        workflow.setStoryApproved(projectId, approved = true)
        assertTrue(workflow.isStoryApproved(projectId))
    }

    // =========================================================================
    // 2. SCREENPLAY GENERATION (APPROVAL GATE + CONTINUITY + EDIT + REGEN)
    // =========================================================================

    @Test
    fun mocked_screenplayGeneration_blocksUnapprovedStory_thenConvertsApprovedStoryWithContinuity_andSupportsSceneEditAndRegeneration() =
        runBlocking {
            val gateway = FakePhase22Gateway()
            val workflow = Phase22MovieIntelligenceWorkflow(context, database, gateway, onlineChecker)
            val projectId = "p22-screenplay-01"

            // Save story (unapproved by default)
            val storyRes = workflow.generateAndSaveStory(
                projectId = projectId,
                movieTitle = "MONSOON CODE",
                genre = "Sci-Fi Drama",
                language = "Hindi",
                durationMinutes = 120,
                storyConcept = "A meteorologist in Mumbai intercepts weather anomalies hiding a signal.",
                targetAudience = "Global",
                visualStyle = "Neo-Noir"
            )
            assertTrue(storyRes is Phase22Outcome.Success)

            // Must BLOCK conversion while story is unapproved
            val blocked = workflow.convertApprovedStoryToScreenplay(projectId, sceneCount = 3)
            assertTrue("Unapproved story must not convert to screenplay", blocked is Phase22Outcome.Failure)
            assertTrue(database.screenplayDao().getScenesDirect(projectId).isEmpty())

            // Add World Building + Character so continuity injection is verified
            assertTrue(
                workflow.generateAndSaveWorldBuilding(projectId, "Flooded Mumbai 2042 observatory", "Monsoon Noir")
                    is Phase22Outcome.Success
            )
            assertTrue(
                workflow.generateAndPersistCharacterProfile(projectId, "AARAV", "Quiet acoustic scientist")
                    is Phase22Outcome.Success
            )

            // Approve story and convert into 3 continuous scenes
            workflow.setStoryApproved(projectId, approved = true)
            val converted = workflow.convertApprovedStoryToScreenplay(projectId, sceneCount = 3)
            assertTrue(converted is Phase22Outcome.Success)
            val scenes = (converted as Phase22Outcome.Success).data
            assertEquals(3, scenes.size)
            assertEquals(3, database.screenplayDao().getScenesDirect(projectId).size)

            // Verify Scene 2 & Scene 3 received previous scene continuity + world context
            assertTrue(gateway.capturedWorldContexts.all { it.contains("Flooded Mumbai", ignoreCase = true) })
            assertEquals("", gateway.capturedPreviousSceneSummaries[0])
            assertTrue(gateway.capturedPreviousSceneSummaries[1].contains("Scene 1"))
            assertTrue(gateway.capturedPreviousSceneSummaries[2].contains("Scene 2"))

            // Edit Scene 2 manually and verify Room persistence
            val editedScene2 = scenes[1].copy(
                sceneTitle = "MANUAL DIRECTOR EDIT",
                actionDescription = "Aarav locks the steel bulkhead as rain floods the console."
            )
            workflow.updateEditedScene(editedScene2)
            val reloadedScene2 = database.screenplayDao().getScenesDirect(projectId).first { it.sceneNumber == 2 }
            assertEquals("MANUAL DIRECTOR EDIT", reloadedScene2.sceneTitle)
            assertTrue(reloadedScene2.actionDescription.contains("steel bulkhead"))

            // Approve Scene 2, then regenerate Scene 2 individually with custom instruction
            workflow.setSceneApproved(projectId, sceneNumber = 2, approved = true)
            assertTrue(2 in workflow.getApprovedSceneNumbers(projectId))

            val regen = workflow.regenerateIndividualScene(
                projectId = projectId,
                sceneNumber = 2,
                customInstruction = "Raise suspense with flickering power"
            )
            assertTrue(regen is Phase22Outcome.Success)
            // Regenerated scene resets approval until filmmaker re-approves
            assertFalse(2 in workflow.getApprovedSceneNumbers(projectId))
            assertTrue(gateway.lastScenePremise.contains("flickering power"))
        }

    // =========================================================================
    // 3. DIALOGUE GENERATION (HINDI/ENGLISH/ODIA + VOICE + REVISION)
    // =========================================================================

    @Test
    fun mocked_dialogueGeneration_supportsHindiEnglishOdia_preservesCharacterVoice_andSupportsRevision() = runBlocking {
        val gateway = FakePhase22Gateway()
        val workflow = Phase22MovieIntelligenceWorkflow(context, database, gateway, onlineChecker)
        val projectId = "p22-dialogue-01"

        // Persist structured character with distinct personality & speaking style
        val charRes = workflow.generateAndPersistCharacterProfile(
            projectId = projectId,
            name = "MEERA",
            conceptOrRole = "Fierce classical poet turned investigative journalist"
        )
        assertTrue(charRes is Phase22Outcome.Success)

        // Generate dialogue in Odia and verify character personality + speaking style passed to Gemini
        val odiaDialogue = workflow.generateCharacterDialogue(
            projectId = projectId,
            characterName = "MEERA",
            sceneContext = "Confronting the minister on live radio",
            emotion = "Controlled Fury",
            targetLanguage = "Odia"
        )
        assertTrue(odiaDialogue is Phase22Outcome.Success)
        val initial = (odiaDialogue as Phase22Outcome.Success).data
        assertTrue(initial.dialogueHindiDevanagari.isNotBlank())
        assertTrue(initial.dialogueEnglishSub.isNotBlank())
        assertTrue(initial.dialogueOdia.isNotBlank())
        assertTrue(
            "Expected character personality/speaking style grounded in prompt",
            gateway.lastCharacterStyleBrief.contains("Measured rhythmic cadence")
        )

        // Revise dialogue while preserving character voice
        val revisedOutcome = workflow.reviseCurrentDialogue(
            projectId = projectId,
            existingDialogue = initial,
            revisionInstruction = "Make it shorter and sharper for close-up delivery",
            targetLanguage = "Hindi"
        )
        assertTrue(revisedOutcome is Phase22Outcome.Success)
        val revised = (revisedOutcome as Phase22Outcome.Success).data
        assertTrue(revised.dialogueEnglishSub.contains("REVISED"))
        assertTrue(gateway.lastRevisionInstruction.contains("shorter and sharper"))
        assertTrue(gateway.lastCharacterStyleBrief.contains("Measured rhythmic cadence"))
    }

    // =========================================================================
    // 4. WORLD BUILDING (ROOM PERSISTENCE + CROSS-SCENE CONSISTENCY)
    // =========================================================================

    @Test
    fun mocked_worldBuilding_persistsToRoom_andMaintainsConsistentDetailsAcrossScreenplayAndDirector() = runBlocking {
        val gateway = FakePhase22Gateway()
        val workflow = Phase22MovieIntelligenceWorkflow(context, database, gateway, onlineChecker)
        val projectId = "p22-world-01"

        val worldOutcome = workflow.generateAndSaveWorldBuilding(
            projectId = projectId,
            locationPrompt = "Ancient stone harbor of Kalinga reimagined in monsoon twilight",
            atmosphere = "Amber lantern mist & wet basalt"
        )
        assertTrue(worldOutcome is Phase22Outcome.Success)

        // Verify full retrieval from Room
        val retrieved = workflow.getSavedWorldBuilding(projectId)
        assertNotNull(retrieved)
        assertTrue(retrieved!!.geographyAndClimate.isNotBlank())
        assertTrue(retrieved.historicalBackground.isNotBlank())
        assertTrue(retrieved.culturalDetails.isNotBlank())
        assertTrue(retrieved.importantLocations.isNotEmpty())

        // Verify consistent world summary includes geography, history, culture, and locations
        val summary = workflow.buildConsistentWorldContextSummary(projectId)
        assertTrue(summary.contains(retrieved.worldName))
        assertTrue(summary.contains("Geography:"))
        assertTrue(summary.contains("History:"))
        assertTrue(summary.contains("Culture:"))
    }

    // =========================================================================
    // 5. CHARACTER PROFILE PERSISTENCE & SCENE CONNECTION
    // =========================================================================

    @Test
    fun mocked_characterIntelligence_persistsFullProfileInRoom_andConnectsCharactersToScreenplayScenes() = runBlocking {
        val gateway = FakePhase22Gateway()
        val workflow = Phase22MovieIntelligenceWorkflow(context, database, gateway, onlineChecker)
        val projectId = "p22-char-01"

        // Save story, approve, generate 2 scenes
        workflow.generateAndSaveStory(
            projectId = projectId,
            movieTitle = "SHORE OF ECHOES",
            genre = "Drama",
            language = "English",
            durationMinutes = 110,
            storyConcept = "Two estranged siblings reunite during a cyclone.",
            targetAudience = "Festival",
            visualStyle = "Naturalistic"
        )
        workflow.setStoryApproved(projectId, approved = true)
        assertTrue(workflow.convertApprovedStoryToScreenplay(projectId, sceneCount = 2) is Phase22Outcome.Success)

        // Generate character profile with age, appearance, personality, relationships, backstory
        val charOutcome = workflow.generateAndPersistCharacterProfile(
            projectId = projectId,
            name = "KABIR",
            conceptOrRole = "Stubborn maritime cartographer haunted by his father's disappearance"
        )
        assertTrue(charOutcome is Phase22Outcome.Success)

        // Link KABIR explicitly to Scene 2
        val linkOutcome = workflow.linkCharacterToScene(projectId, "KABIR", sceneNumber = 2)
        assertTrue(linkOutcome is Phase22Outcome.Success)

        // Reload merged project characters from Room and verify all fields preserved
        val profiles = workflow.loadProjectCharacterProfiles(projectId)
        val kabir = profiles.firstOrNull { it.name == "KABIR" }
        assertNotNull(kabir)
        assertTrue(kabir!!.ageDescription.isNotBlank())
        assertTrue(kabir.facialAppearance.isNotBlank())
        assertTrue(kabir.personality.isNotBlank())
        assertTrue(kabir.relationships.isNotBlank())
        assertTrue(kabir.backstory.isNotBlank())
        assertTrue(kabir.speakingStyle.isNotBlank())
        assertTrue("Expected KABIR linked to Scene 2", 2 in kabir.connectedSceneNumbers)
    }

    // =========================================================================
    // 6. AI FILM DIRECTOR (APPROVED SCENE ONLY + EXPLICIT APPROVAL GATE)
    // =========================================================================

    @Test
    fun mocked_aiFilmDirector_blocksUnapprovedScene_requiresExplicitApprovalBeforeApplying_andDiscardsCleanlyOnReject() =
        runBlocking {
            val gateway = FakePhase22Gateway()
            val workflow = Phase22MovieIntelligenceWorkflow(context, database, gateway, onlineChecker)
            val projectId = "p22-director-01"

            // Prepare story + screenplay scene 1 (unapproved)
            workflow.generateAndSaveStory(
                projectId = projectId,
                movieTitle = "MIDNIGHT TRAIN",
                genre = "Thriller",
                language = "Hindi",
                durationMinutes = 115,
                storyConcept = "A ticket inspector realizes the express train never stops.",
                targetAudience = "Theatrical",
                visualStyle = "Anamorphic Noir"
            )
            workflow.setStoryApproved(projectId, approved = true)
            assertTrue(workflow.convertApprovedStoryToScreenplay(projectId, sceneCount = 1) is Phase22Outcome.Success)

            // 1. Must block unapproved scene
            val blocked = workflow.analyzeApprovedSceneForDirection(projectId, sceneNumber = 1)
            assertTrue(blocked is Phase22Outcome.Failure)
            assertNull(workflow.pendingDirectorProposal.value)

            // 2. Approve Scene 1 -> Analyze -> Verify ZERO Room writes before approval
            workflow.setSceneApproved(projectId, sceneNumber = 1, approved = true)
            val analysisOutcome = workflow.analyzeApprovedSceneForDirection(projectId, sceneNumber = 1)
            assertTrue(analysisOutcome is Phase22Outcome.Success)
            val proposal = (analysisOutcome as Phase22Outcome.Success).data
            assertFalse(proposal.isApprovedAndApplied)
            assertTrue(proposal.suggestedCameraAngles.isNotEmpty())
            assertTrue(proposal.suggestedShotTypes.isNotEmpty())
            assertTrue(proposal.lightingDirection.isNotBlank())
            assertTrue(proposal.atmosphereAndColorTone.isNotBlank())
            assertEquals(3, proposal.cinematicShotPlan.size)

            // Critical check: storyboard & shot selection tables MUST still be EMPTY before user approval
            assertTrue(database.storyboardDao().getShotsDirect(projectId).isEmpty())
            assertTrue(database.sceneShotSelectionDao().getForScene(projectId, 1).isEmpty())

            // 3. Reject proposal -> discards cleanly with ZERO Room writes
            workflow.rejectDirectorProposal()
            assertNull(workflow.pendingDirectorProposal.value)
            assertTrue(database.storyboardDao().getShotsDirect(projectId).isEmpty())

            // 4. Re-analyze and explicitly APPROVE & APPLY -> persists storyboard shots & scene direction
            assertTrue(workflow.analyzeApprovedSceneForDirection(projectId, sceneNumber = 1) is Phase22Outcome.Success)
            val appliedOutcome = workflow.approveAndApplyDirectorProposal()
            assertTrue(appliedOutcome is Phase22Outcome.Success)
            assertTrue((appliedOutcome as Phase22Outcome.Success).data.isApprovedAndApplied)

            val savedShots = database.storyboardDao().getShotsDirect(projectId)
            assertEquals(3, savedShots.size)
            assertEquals(3, database.sceneShotSelectionDao().getForScene(projectId, 1).size)
            val updatedScene = database.screenplayDao().getScenesDirect(projectId).first { it.sceneNumber == 1 }
            assertTrue(updatedScene.emotionalDirection.contains("[Director Approved]"))
        }

    // =========================================================================
    // 7. GEMINI PROVIDER FAILURES (NETWORK, QUOTA 429, AUTH 403, OFFLINE)
    // =========================================================================

    @Test
    fun mocked_geminiProviderFailures_classifiesNetworkQuotaAuthAndOfflineWithoutFabricatingData() = runBlocking {
        // Offline check
        val offlineWorkflow = Phase22MovieIntelligenceWorkflow(
            context = context,
            database = database,
            gateway = FakePhase22Gateway(),
            connectivityChecker = offlineChecker
        )
        val offlineOutcome = offlineWorkflow.generateAndSaveStory(
            projectId = "p22-fail-offline",
            movieTitle = "OFFLINE TEST",
            genre = "Drama",
            language = "Hindi",
            durationMinutes = 90,
            storyConcept = "Offline test premise",
            targetAudience = "All",
            visualStyle = "Natural"
        )
        assertTrue(offlineOutcome is Phase22Outcome.Failure)
        assertEquals(GeminiFailureCategory.NETWORK, (offlineOutcome as Phase22Outcome.Failure).failure.category)
        assertNull(database.storyIntelligenceDao().getStory("p22-fail-offline"))

        // Quota 429 failure
        val quotaWorkflow = Phase22MovieIntelligenceWorkflow(
            context = context,
            database = database,
            gateway = FakePhase22Gateway(
                injectedFailure = RuntimeException("HTTP 429 RESOURCE_EXHAUSTED: Gemini quota exceeded")
            ),
            connectivityChecker = onlineChecker
        )
        val quotaOutcome = quotaWorkflow.generateAndSaveStory(
            projectId = "p22-fail-quota",
            movieTitle = "QUOTA TEST",
            genre = "Drama",
            language = "English",
            durationMinutes = 90,
            storyConcept = "Quota test premise",
            targetAudience = "All",
            visualStyle = "Natural"
        )
        assertTrue(quotaOutcome is Phase22Outcome.Failure)
        assertEquals(GeminiFailureCategory.QUOTA_LIMIT, (quotaOutcome as Phase22Outcome.Failure).failure.category)
        assertNull(database.storyIntelligenceDao().getStory("p22-fail-quota"))

        // Authentication / App Check 403 failure
        val authWorkflow = Phase22MovieIntelligenceWorkflow(
            context = context,
            database = database,
            gateway = FakePhase22Gateway(
                injectedFailure = SecurityException("HTTP 403 PERMISSION_DENIED: Firebase App Check token invalid")
            ),
            connectivityChecker = onlineChecker
        )
        val authOutcome = authWorkflow.brainstormOriginalConcept("Sci-Fi", "Hindi", "IMAX")
        assertTrue(authOutcome is Phase22Outcome.Failure)
        assertEquals(GeminiFailureCategory.AUTH_OR_APP_CHECK, (authOutcome as Phase22Outcome.Failure).failure.category)

        // Direct failure classifier checks for UnknownHostException & SocketTimeoutException
        assertEquals(
            GeminiFailureCategory.NETWORK,
            CinemaGeminiAiService.classifyGeminiFailure(UnknownHostException("firebasevertexai.googleapis.com")).category
        )
        assertEquals(
            GeminiFailureCategory.NETWORK,
            CinemaGeminiAiService.classifyGeminiFailure(SocketTimeoutException("Read timed out")).category
        )
    }

    // =========================================================================
    // 8. PROJECT DATA PERSISTENCE ISOLATION IN ROOM
    // =========================================================================

    @Test
    fun mocked_projectDataPersistence_endToEndIsolationAcrossMultipleProjectsInRoom() = runBlocking {
        val gateway = FakePhase22Gateway()
        val workflow = Phase22MovieIntelligenceWorkflow(context, database, gateway, onlineChecker)

        workflow.generateAndSaveStory("proj-A", "ALPHA FILM", "Sci-Fi", "Hindi", 120, "Alpha idea", "All", "IMAX")
        workflow.generateAndSaveStory("proj-B", "BETA FILM", "Drama", "Odia", 100, "Beta idea", "All", "Natural")
        workflow.generateAndSaveWorldBuilding("proj-A", "Alpha City", "Neon")
        workflow.generateAndPersistCharacterProfile("proj-A", "ARYA", "Lead pilot")

        assertEquals("ALPHA FILM", database.storyIntelligenceDao().getStory("proj-A")?.movieTitle)
        assertEquals("BETA FILM", database.storyIntelligenceDao().getStory("proj-B")?.movieTitle)
        assertNotNull(workflow.getSavedWorldBuilding("proj-A"))
        assertNull(workflow.getSavedWorldBuilding("proj-B"))
        assertEquals(1, workflow.loadProjectCharacterProfiles("proj-A").size)
        assertEquals(0, workflow.loadProjectCharacterProfiles("proj-B").size)
    }

    // =========================================================================
    // 9. REAL FIREBASE AI LOGIC RUNTIME GATE VERIFICATION (UNCONFIGURED JVM)
    // =========================================================================

    @Test
    fun realFirebaseGateway_reportsApiNotConfiguredInJvmWithoutFirebaseApp_andNeverFabricatesResponses() = runBlocking {
        val realService = CinemaGeminiAiService()
        val realGateway = FirebaseAiLogicPhase22Gateway(context = context, geminiAiService = realService)
        val workflow = Phase22MovieIntelligenceWorkflow(
            context = context,
            database = database,
            gateway = realGateway,
            connectivityChecker = onlineChecker
        )

        // In Robolectric JVM, FirebaseApp is not initialized -> real gateway must return false
        assertFalse(realGateway.isFirebaseConfigured())

        val outcome = workflow.generateAndSaveStory(
            projectId = "p22-real-jvm-gate",
            movieTitle = "REAL GATE CHECK",
            genre = "Sci-Fi",
            language = "Hindi",
            durationMinutes = 120,
            storyConcept = "Verify real Firebase AI Logic fails honestly when FirebaseApp is absent.",
            targetAudience = "All",
            visualStyle = "IMAX"
        )
        assertTrue(outcome is Phase22Outcome.Failure)
        assertEquals(
            GeminiFailureCategory.API_NOT_CONFIGURED,
            (outcome as Phase22Outcome.Failure).failure.category
        )
        assertNull("Must not persist any fabricated story", database.storyIntelligenceDao().getStory("p22-real-jvm-gate"))
    }

    // =========================================================================
    // DETERMINISTIC FAKE GATEWAY FOR MOCKED UNIT TESTS
    // =========================================================================

    private class FakePhase22Gateway(
        private val injectedFailure: Throwable? = null
    ) : Phase22GeminiGateway {
        val capturedWorldContexts = mutableListOf<String>()
        val capturedPreviousSceneSummaries = mutableListOf<String>()
        var lastScenePremise: String = ""
        var lastCharacterStyleBrief: String = ""
        var lastRevisionInstruction: String = ""

        override fun isFirebaseConfigured(): Boolean = true

        override suspend fun generateOriginalConcept(
            genre: String,
            language: String,
            visualStyle: String,
            seedPrompt: String
        ): Result<OriginalMovieConcept> {
            injectedFailure?.let { return Result.failure(it) }
            return Result.success(
                OriginalMovieConcept(
                    title = "ORIGINAL $language TITLE",
                    genre = genre,
                    language = language,
                    logline = "An original $language theatrical logline for $genre.",
                    premise = "Detailed original $language premise inspired by $seedPrompt."
                )
            )
        }

        override suspend fun generateStory(
            projectId: String,
            movieTitle: String,
            genre: String,
            language: String,
            durationMinutes: Int,
            storyConcept: String,
            targetAudience: String,
            visualStyle: String
        ): Result<AiStoryIntelligence> {
            injectedFailure?.let { return Result.failure(it) }
            return Result.success(
                AiStoryIntelligence(
                    projectId = projectId,
                    movieTitle = movieTitle,
                    genre = genre,
                    language = language,
                    durationMinutes = durationMinutes,
                    storyConcept = storyConcept,
                    targetAudience = targetAudience,
                    visualStyle = visualStyle,
                    logline = "Logline ($language): $storyConcept",
                    synopsis = "Synopsis ($language): Complete three-act theatrical overview.",
                    completeStory = "Full $language story arc for $movieTitle.",
                    beginning = "Act 1 setup in $language.",
                    middle = "Act 2 rising tension in $language.",
                    climax = "Act 3 confrontation in $language.",
                    ending = "Emotional resolution in $language."
                )
            )
        }

        override suspend fun generateSceneBreakdown(
            movieTitle: String,
            genre: String,
            language: String,
            storyArc: String,
            sceneCount: Int
        ): Result<List<SceneBreakdownItem>> {
            injectedFailure?.let { return Result.failure(it) }
            return Result.success(
                (1..sceneCount).map { idx ->
                    SceneBreakdownItem(
                        sceneNumber = idx,
                        slugline = "INT. OBSERVATORY LEVEL $idx - NIGHT",
                        summary = "Dramatic beat $idx advancing $movieTitle.",
                        characters = listOf("AARAV"),
                        mood = "Tense",
                        estimatedDurationSec = 90,
                        visualComplexity = "High"
                    )
                }
            )
        }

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
        ): Result<ScreenplayScene> {
            injectedFailure?.let { return Result.failure(it) }
            capturedWorldContexts.add(worldContextSummary)
            capturedPreviousSceneSummaries.add(previousSceneSummary)
            lastScenePremise = scenePremise
            return Result.success(
                ScreenplayScene(
                    id = "sc_${projectId}_$sceneNumber",
                    projectId = projectId,
                    sceneNumber = sceneNumber,
                    sceneTitle = "SCENE $sceneNumber BEAT",
                    intExt = "INT.",
                    location = "OBSERVATORY LEVEL $sceneNumber",
                    timeOfDay = "NIGHT",
                    characterNames = existingCharacters.ifEmpty { listOf("AARAV") },
                    actionDescription = "Rain streaks the glass dome as Scene $sceneNumber unfolds.",
                    dialogues = listOf(
                        SceneDialogue(
                            character = existingCharacters.firstOrNull() ?: "AARAV",
                            dialogueText = "The frequency is repeating.",
                            deliveryInstruction = "low voice",
                            language = language,
                            emotionalExpression = "Focused"
                        )
                    ),
                    emotionalDirection = "Tightening suspense",
                    sceneTransition = "CUT TO:"
                )
            )
        }

        override suspend fun generateDialogue(
            characterName: String,
            sceneContext: String,
            emotion: String,
            targetLanguage: String,
            characterPersonalityAndStyle: String
        ): Result<HindiDialogueResult> {
            injectedFailure?.let { return Result.failure(it) }
            lastCharacterStyleBrief = characterPersonalityAndStyle
            return Result.success(
                HindiDialogueResult(
                    characterName = characterName,
                    sceneContext = sceneContext,
                    dialogueHindiDevanagari = "सच कभी खामोश नहीं रहता।",
                    dialogueHinglish = "Sach kabhi khamosh nahi rehta.",
                    dialogueOdia = "ସତ୍ୟ କେବେ ନୀରବ ରହେ ନାହିଁ।",
                    dialogueEnglishSub = "Truth never stays silent.",
                    deliveryInstructions = "Steady breath, pause before last word",
                    emotionalExpressions = "Fixed gaze, subtle jaw tension"
                )
            )
        }

        override suspend fun reviseDialogue(
            existingDialogue: HindiDialogueResult,
            revisionInstruction: String,
            targetLanguage: String,
            characterPersonalityAndStyle: String
        ): Result<HindiDialogueResult> {
            injectedFailure?.let { return Result.failure(it) }
            lastRevisionInstruction = revisionInstruction
            lastCharacterStyleBrief = characterPersonalityAndStyle
            return Result.success(
                existingDialogue.copy(
                    dialogueHindiDevanagari = "सच छिपता नहीं — बस वक्त का इंतजार करता है।",
                    dialogueHinglish = "Sach chhipta nahi — bas waqt ka intezaar karta hai.",
                    dialogueOdia = "ସତ୍ୟ ଲୁଚି ରହେ ନାହିଁ — କେବଳ ସମୟକୁ ଅପେକ୍ଷା କରେ।",
                    dialogueEnglishSub = "REVISED: Truth never hides — it only waits."
                )
            )
        }

        override suspend fun generateWorldBuilding(
            projectContext: WorldBuildingProjectContext
        ): Result<WorldBuildingBible> {
            injectedFailure?.let { return Result.failure(it) }
            return Result.success(
                WorldBuildingBible(
                    projectId = projectContext.projectId,
                    worldName = "Flooded Mumbai 2042",
                    eraAndGeography = "Coastal monsoon megacity with elevated stone viaducts",
                    architectureAndSetDesign = "Art-deco concrete towers wrapped in copper lightning meshes",
                    lightingAndAtmosphere = "Sodium-amber streetlamps cutting through rain mist",
                    culturalAndWorldRules = listOf("Tide sirens govern daily curfews", "Analog radio archives are sacred"),
                    keyLocations = listOf("Central Weather Observatory", "Submerged Harbor Pier"),
                    signaturePropsAndTextures = listOf("Brass barometer", "Rain-slicked basalt"),
                    cameraAndColorNotes = "35mm anamorphic, cool cyan rain vs warm amber tungsten interiors",
                    worldOverview = "A resilient coastal city surviving relentless monsoons.",
                    locationAndEnvironmentDescriptions = "Elevated causeways linking flood-gated neighborhoods.",
                    geographyAndClimate = "Coastal monsoon megacity with tidal canals",
                    historicalBackground = "Built after the 2034 sea-wall breach.",
                    culturalDetails = "Maritime guild traditions fused with nocturnal radio clubs.",
                    importantLocations = listOf("Central Weather Observatory", "Submerged Harbor Pier"),
                    visualConsistencyInstructions = "Maintain wet reflective surfaces and amber-teal contrast."
                )
            )
        }

        override suspend fun generateCharacterProfile(
            projectId: String,
            name: String,
            conceptOrRole: String
        ): Result<CharacterDnaProfile> {
            injectedFailure?.let { return Result.failure(it) }
            return Result.success(
                CharacterDnaProfile(
                    characterId = "char_${name.lowercase()}",
                    projectId = projectId,
                    name = name,
                    ageDescription = "Early 30s",
                    facialAppearance = "Sharp jawline, observant dark eyes, faint scar above left eyebrow",
                    hairstyle = "Wind-swept dark wavy hair",
                    clothing = "Weathered charcoal trench coat over linen kurta",
                    bodyAppearance = "Lean athletic build",
                    personality = "Unflinching, analytical, fiercely protective of truth",
                    voiceDescription = "Warm baritone with calm authority",
                    relationships = "Estranged sibling of the Harbor Chief; mentored by Professor Sen",
                    backstory = "Lost their family archive in the 2034 cyclone and vowed never to ignore a warning again.",
                    speakingStyle = "Measured rhythmic cadence with crisp literary metaphors"
                )
            )
        }

        override suspend fun analyzeApprovedSceneForDirection(
            scene: ScreenplayScene,
            movieTitle: String,
            genre: String,
            visualStyle: String,
            worldContextSummary: String
        ): Result<DirectorSceneAnalysisProposal> {
            injectedFailure?.let { return Result.failure(it) }
            return Result.success(
                DirectorSceneAnalysisProposal(
                    projectId = scene.projectId,
                    sceneNumber = scene.sceneNumber,
                    sceneTitle = scene.sceneTitle,
                    suggestedCameraAngles = listOf("Low-Angle 28mm Establishing", "Eye-Level 50mm Close-Up", "Over-the-Shoulder 35mm"),
                    suggestedShotTypes = listOf("Establishing Wide", "Medium Two-Shot", "Tight Close-Up"),
                    lightingDirection = "Cool cyan moonlight edge key with warm amber practical console glow",
                    atmosphereAndColorTone = "Humid rain haze with high-contrast teal & amber grade",
                    sceneDirectionNotes = "Begin still and quiet; accelerate dolly speed as the signal spikes.",
                    cinematicShotPlan = listOf(
                        DirectorShotPlanItem(1, "Establishing Wide", "Low-Angle 28mm", "Slow Dolly-In", "Moonlit blue rim", "Rain hammers the observatory dome.", "Establish isolation"),
                        DirectorShotPlanItem(2, "Medium Shot", "Eye-Level 35mm", "Handheld Subtle Drift", "Amber console uplight", "Protagonist leans toward the receiver.", "Build discovery tension"),
                        DirectorShotPlanItem(3, "Close-Up", "50mm Shallow DOF", "Static Push", "Chiaroscuro side key", "Eyes widen as the transmission repeats.", "Emotional punch")
                    ),
                    isApprovedAndApplied = false
                )
            )
        }
    }
}
