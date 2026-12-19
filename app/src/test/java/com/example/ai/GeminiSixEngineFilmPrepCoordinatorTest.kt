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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GeminiSixEngineFilmPrepCoordinatorTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase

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

    @Test
    fun allSixGeminiEnginesPrepareFullFilmBlueprintAndPersistToRoom() = runBlocking {
        val callOrder = mutableListOf<String>()
        val gateway = FakeSixEngineGateway(callOrder = callOrder)
        val online = object : NetworkConnectivityChecker {
            override fun isNetworkAvailable(): Boolean = true
        }
        val coordinator = GeminiSixEngineFilmPrepCoordinator(
            context = context,
            database = database,
            gateway = gateway,
            connectivityChecker = online
        )

        val projectId = "proj-six-engine-01"
        val result = coordinator.prepareFilmFromStory(
            GeminiFilmPrepRequest(
                projectId = projectId,
                movieTitle = "MONSOON SIGNAL",
                genre = "Sci-Fi Thriller",
                language = "Hindi",
                durationMinutes = 120,
                storyConcept = "A radio archivist in flooded Mumbai hears a broadcast from 24 hours in the future.",
                targetAudience = "Pan-India Sci-Fi",
                visualStyle = "IMAX Neo-Noir",
                sceneCount = 2,
                maxCharacters = 2
            )
        )

        assertTrue(result.isAllSixCompleted)
        assertEquals(6, result.completedCount)
        assertEquals(1.0f, result.progress, 0.001f)
        assertNull(result.errorMessage)
        assertNotNull(result.summaryMessage)
        assertTrue(result.steps.all { it.status == PrepStepStatus.COMPLETED })

        // Verify strict 6-engine execution chain order
        assertEquals(
            listOf(
                "STORY",
                "CAST_EXTRACT",
                "CHAR_DNA:Aarav",
                "CHAR_DNA:Meera",
                "WORLD",
                "BREAKDOWN",
                "SCREENPLAY:1",
                "SCREENPLAY:2",
                "DIALOGUE",
                "DIRECTOR_BLUEPRINT",
                "PRODUCTION_PLAN"
            ),
            callOrder
        )

        // Verify Room persistence across all creative tables and all 6 engine states
        assertEquals("MONSOON SIGNAL", database.storyIntelligenceDao().getStory(projectId)?.movieTitle)
        assertEquals(2, database.characterDnaDao().getCharactersDirect(projectId).size)
        assertEquals("Flooded Mumbai 2046", database.worldBuildingDao().getByProjectId(projectId)?.worldName)
        assertEquals(2, database.screenplayDao().getScenesDirect(projectId).size)

        val persistedEngineNumbers = listOf(1, 2, 3, 4, 5, 7)
        persistedEngineNumbers.forEach { engineNum ->
            val engineRow = database.engineProjectDao().getEngineStateDirect(projectId, engineNum)
            assertNotNull("Engine #$engineNum state must be persisted", engineRow)
            assertEquals("Completed", engineRow?.status)
        }
    }

    @Test
    fun unconfiguredFirebaseBlocksAllSixEnginesHonestlyWithoutFabricatingRoomData() = runBlocking {
        val realGateway = FirebaseAiLogicFilmPrepGateway(context)
        val online = object : NetworkConnectivityChecker {
            override fun isNetworkAvailable(): Boolean = true
        }
        val coordinator = GeminiSixEngineFilmPrepCoordinator(
            context = context,
            database = database,
            gateway = realGateway,
            connectivityChecker = online
        )

        val projectId = "proj-unconfigured-01"
        val result = coordinator.prepareFilmFromStory(
            GeminiFilmPrepRequest(
                projectId = projectId,
                movieTitle = "TEST FILM",
                genre = "Drama",
                language = "Hindi",
                durationMinutes = 90,
                storyConcept = "A simple dramatic story idea.",
                targetAudience = "General",
                visualStyle = "Naturalistic"
            )
        )

        assertFalse(result.isAllSixCompleted)
        assertEquals(0, result.completedCount)
        assertTrue(result.steps.all { it.status == PrepStepStatus.API_NOT_CONFIGURED })
        assertTrue(result.errorMessage.orEmpty().contains("API NOT CONFIGURED"))
        assertNull(database.storyIntelligenceDao().getStory(projectId))
        assertTrue(database.characterDnaDao().getCharactersDirect(projectId).isEmpty())
        assertNull(database.worldBuildingDao().getByProjectId(projectId))
        assertTrue(database.screenplayDao().getScenesDirect(projectId).isEmpty())
    }

    @Test
    fun offlineDeviceStopsCleanlyAndMidPipelineFailurePreservesEarlierSavedSteps() = runBlocking {
        // 1. Offline check
        val offlineCoordinator = GeminiSixEngineFilmPrepCoordinator(
            context = context,
            database = database,
            gateway = FakeSixEngineGateway(mutableListOf()),
            connectivityChecker = object : NetworkConnectivityChecker {
                override fun isNetworkAvailable(): Boolean = false
            }
        )
        val offlineResult = offlineCoordinator.prepareFilmFromStory(
            GeminiFilmPrepRequest(
                projectId = "proj-offline-01",
                movieTitle = "OFFLINE TEST",
                genre = "Drama",
                language = "Hindi",
                durationMinutes = 90,
                storyConcept = "Offline story concept.",
                targetAudience = "General",
                visualStyle = "Naturalistic"
            )
        )
        assertEquals(0, offlineResult.completedCount)
        assertTrue(offlineResult.errorMessage.orEmpty().contains("offline", ignoreCase = true))

        // 2. Mid-pipeline failure at World Building preserves Story + Characters already persisted
        val failingWorldGateway = FakeSixEngineGateway(mutableListOf(), failAtWorld = true)
        val partialCoordinator = GeminiSixEngineFilmPrepCoordinator(
            context = context,
            database = database,
            gateway = failingWorldGateway,
            connectivityChecker = object : NetworkConnectivityChecker {
                override fun isNetworkAvailable(): Boolean = true
            }
        )
        val partialProjectId = "proj-partial-01"
        val partialResult = partialCoordinator.prepareFilmFromStory(
            GeminiFilmPrepRequest(
                projectId = partialProjectId,
                movieTitle = "PARTIAL SAVE",
                genre = "Thriller",
                language = "Hindi",
                durationMinutes = 110,
                storyConcept = "Story that fails during world building.",
                targetAudience = "General",
                visualStyle = "Noir"
            )
        )
        assertEquals(2, partialResult.completedCount)
        assertEquals(
            PrepStepStatus.COMPLETED,
            partialResult.steps.first { it.engine == GeminiFilmPrepEngine.STORY_INTELLIGENCE }.status
        )
        assertEquals(
            PrepStepStatus.COMPLETED,
            partialResult.steps.first { it.engine == GeminiFilmPrepEngine.CHARACTER_INTELLIGENCE }.status
        )
        assertEquals(
            PrepStepStatus.FAILED,
            partialResult.steps.first { it.engine == GeminiFilmPrepEngine.WORLD_BUILDING }.status
        )
        assertNotNull(database.storyIntelligenceDao().getStory(partialProjectId))
        assertEquals(2, database.characterDnaDao().getCharactersDirect(partialProjectId).size)
        assertNull(database.worldBuildingDao().getByProjectId(partialProjectId))
    }

    private class FakeSixEngineGateway(
        private val callOrder: MutableList<String>,
        private val failAtWorld: Boolean = false
    ) : GeminiFilmPrepGateway {

        override fun isFirebaseConfigured(): Boolean = true

        override suspend fun generateStory(request: GeminiFilmPrepRequest): Result<AiStoryIntelligence> {
            callOrder.add("STORY")
            return Result.success(
                AiStoryIntelligence(
                    projectId = request.projectId,
                    movieTitle = request.movieTitle,
                    genre = request.genre,
                    language = request.language,
                    durationMinutes = request.durationMinutes,
                    storyConcept = request.storyConcept,
                    targetAudience = request.targetAudience,
                    visualStyle = request.visualStyle,
                    logline = "A radio archivist intercepts tomorrow's distress call.",
                    synopsis = "Aarav and Meera race across flooded Mumbai to prevent a blackout.",
                    completeStory = "Act 1 discovery, Act 2 pursuit, Act 3 tower broadcast.",
                    beginning = "Act I setup",
                    middle = "Act II escalation",
                    climax = "Act III climax",
                    ending = "Dawn breaks over the coast."
                )
            )
        }

        override suspend fun extractMainCast(
            request: GeminiFilmPrepRequest,
            story: AiStoryIntelligence
        ): Result<List<ExtractedCastRole>> {
            callOrder.add("CAST_EXTRACT")
            return Result.success(
                listOf(
                    ExtractedCastRole("Aarav", "Obsessive radio archivist"),
                    ExtractedCastRole("Meera", "Coastal emergency engineer")
                )
            )
        }

        override suspend fun generateCharacterDna(
            projectId: String,
            role: ExtractedCastRole
        ): Result<CharacterDnaProfile> {
            callOrder.add("CHAR_DNA:${role.name}")
            return Result.success(
                CharacterDnaProfile(
                    characterId = "char-${role.name.lowercase()}",
                    projectId = projectId,
                    name = role.name,
                    ageDescription = "30",
                    facialAppearance = "Expressive eyes",
                    hairstyle = "Short dark hair",
                    clothing = "Rainproof utility jacket",
                    bodyAppearance = "Athletic",
                    personality = role.roleSummary,
                    voiceDescription = "Warm clear voice",
                    referenceImageUri = null
                )
            )
        }

        override suspend fun generateWorldBuilding(
            projectContext: WorldBuildingProjectContext
        ): Result<WorldBuildingBible> {
            callOrder.add("WORLD")
            if (failAtWorld) {
                return Result.failure(IllegalStateException("Simulated Gemini 503 during World Building"))
            }
            return Result.success(
                WorldBuildingBible(
                    projectId = projectContext.projectId,
                    worldName = "Flooded Mumbai 2046",
                    eraAndGeography = "2046 monsoon megacity",
                    architectureAndSetDesign = "Elevated sea-wall towers",
                    lightingAndAtmosphere = "Amber tungsten and teal rain",
                    culturalAndWorldRules = listOf("Analog radio survives solar storms"),
                    keyLocations = listOf("Tower B Broadcast Room", "Marine Drive Sea Wall"),
                    signaturePropsAndTextures = listOf("Brass oscilloscope"),
                    cameraAndColorNotes = "35mm anamorphic wet reflections",
                    importantLocations = listOf("Tower B Broadcast Room", "Marine Drive Sea Wall"),
                    visualConsistencyInstructions = "Teal shadows, amber practicals"
                )
            )
        }

        override suspend fun generateSceneBreakdown(
            request: GeminiFilmPrepRequest,
            story: AiStoryIntelligence
        ): Result<List<SceneBreakdownItem>> {
            callOrder.add("BREAKDOWN")
            return Result.success(
                listOf(
                    SceneBreakdownItem(1, "INT. TOWER B - NIGHT", "Aarav hears tomorrow's signal.", listOf("Aarav"), "Tense", 45, "HIGH"),
                    SceneBreakdownItem(2, "EXT. SEA WALL - NIGHT", "Meera arrives during the surge.", listOf("Aarav", "Meera"), "Urgent", 50, "HIGH")
                )
            )
        }

        override suspend fun generateScreenplayScene(
            request: GeminiFilmPrepRequest,
            sceneNumber: Int,
            scenePremise: String,
            characterNames: List<String>
        ): Result<ScreenplayScene> {
            callOrder.add("SCREENPLAY:$sceneNumber")
            return Result.success(
                ScreenplayScene(
                    id = "sc-$sceneNumber",
                    projectId = request.projectId,
                    sceneNumber = sceneNumber,
                    sceneTitle = "SCENE $sceneNumber",
                    intExt = "INT.",
                    location = "TOWER B",
                    timeOfDay = "NIGHT",
                    characterNames = characterNames,
                    actionDescription = scenePremise,
                    dialogues = listOf(
                        SceneDialogue("Aarav", "यह सिग्नल कल की तारीख का है।", "(whispered)", "Hindi", "Shocked")
                    ),
                    emotionalDirection = "Escalating suspense",
                    sceneTransition = "CUT TO:"
                )
            )
        }

        override suspend fun generateDialogue(
            characterName: String,
            sceneContext: String,
            emotion: String,
            targetLanguage: String
        ): Result<HindiDialogueResult> {
            callOrder.add("DIALOGUE")
            return Result.success(
                HindiDialogueResult(
                    characterName = characterName,
                    dialogueHindiDevanagari = "अगर हमने आज यह सिग्नल नहीं रोका, तो कल कोई नहीं बचेगा।",
                    dialogueHinglish = "Agar humne aaj yeh signal nahi roka, toh kal koi nahi bachega.",
                    dialogueEnglishSub = "If we don't stop this signal tonight, no one survives tomorrow.",
                    dialogueOdia = "ଯଦି ଆମେ ଆଜି ଏହି ସିଗନାଲ୍ ରୋକିବା ନାହିଁ, କାଲି କେହି ବଞ୍ଚିବେ ନାହିଁ।",
                    emotionalExpressions = "Urgent, eyes locked on waveform",
                    deliveryInstructions = "Low breathy urgency",
                    sceneContext = sceneContext
                )
            )
        }

        override suspend fun generateDirectorBlueprint(
            request: GeminiFilmPrepRequest,
            story: AiStoryIntelligence,
            worldBible: WorldBuildingBible,
            characters: List<CharacterDnaProfile>,
            scenes: List<ScreenplayScene>,
            dialogue: HindiDialogueResult
        ): Result<AiFilmDirectorBlueprint> {
            callOrder.add("DIRECTOR_BLUEPRINT")
            return Result.success(
                AiFilmDirectorBlueprint(
                    movieTitle = story.movieTitle,
                    directorialVision = "Intimate claustrophobic thriller inside monumental monsoon scale.",
                    pacingAndActStrategy = "Slow-burn opening escalating into real-time countdown.",
                    visualAndCameraLanguage = "35mm anamorphic handheld pushes with sodium-vapor highlights.",
                    audioAndPerformanceDirection = "Sub-bass rain bed with dry close-mic Hindi dialogue.",
                    sceneDirections = listOf("S1: Start tight on oscilloscope before widening to rain glass."),
                    readinessChecklist = listOf("Story, Characters, World, Screenplay & Dialogue locked; cloud video optional.")
                )
            )
        }

        override suspend fun generateProductionPlan(
            request: GeminiFilmPrepRequest,
            sceneCount: Int
        ): Result<AiProductionPlanSummary> {
            callOrder.add("PRODUCTION_PLAN")
            return Result.success(
                AiProductionPlanSummary(
                    movieTitle = request.movieTitle,
                    executiveOverview = "Ready for storyboard and local timeline assembly.",
                    recommendedProviders = mapOf("TEXT" to "Gemini 3.8 Flash (Firebase AI Logic)"),
                    productionPhases = listOf("Pre-Production Complete", "Storyboard & Local Edit Ready"),
                    riskAndContinuityNotes = listOf("Keep Character DNA profiles locked across shots.")
                )
            )
        }
    }
}
