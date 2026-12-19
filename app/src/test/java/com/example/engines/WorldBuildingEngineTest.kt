package com.example.engines

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.ai.CinemaGeminiAiService
import com.example.ai.FirebaseWorldBuildingAiProvider
import com.example.ai.GeminiCinematicColorGradeEngine
import com.example.ai.GeminiScriptToCinemaService
import com.example.ai.WorldBuildingAiProvider
import com.example.ai.WorldBuildingApiNotConfiguredException
import com.example.ai.WorldBuildingBible
import com.example.ai.WorldBuildingProjectContext
import com.example.data.local.CharacterDnaEntity
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.MovieProjectEntity
import com.example.data.local.ScreenplaySceneEntity
import com.example.data.local.StoryIntelligenceEntity
import com.example.data.repository.CharacterDnaRepository
import com.example.data.repository.ExportPresetRepository
import com.example.data.repository.ProjectRepository
import com.example.data.repository.ScriptDraftRepository
import com.example.data.repository.WorldBuildingRepository
import com.example.security.EncryptedSecretManager
import com.example.ui.CinemaStudioViewModel
import com.example.testing.FirebaseTestIsolation
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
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
import java.io.IOException

/**
 * Dedicated unit and Room persistence test suite for Supreme World Building Engine 07.
 *
 * IMPORTANT DISTINCTION:
 * - Tests prefixed with `mockedProvider_` use deterministic in-memory [WorldBuildingAiProvider]
 *   doubles to verify ViewModel orchestration, error classification, and Room persistence
 *   WITHOUT invoking live Gemini network endpoints.
 * - Tests prefixed with `realFirebaseProvider_` verify the production [FirebaseWorldBuildingAiProvider]
 *   configuration gate (`gemini-3.8-flash`) and honest `API NOT CONFIGURED` failure reporting
 *   when FirebaseApp is absent; they do NOT constitute live authenticated Gemini API verification.
 * - Tests prefixed with `room` verify real Room SQLite DAO/Repository/Migration/recreation persistence.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WorldBuildingEngineTest {

    private lateinit var app: Application
    private lateinit var context: Context
    private lateinit var inMemoryDb: CinemaAppDatabase
    private lateinit var repository: WorldBuildingRepository
    private val tempDbNames = mutableListOf<String>()

    @OptIn(ExperimentalCoroutinesApi::class)
    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        app = ApplicationProvider.getApplicationContext()
        context = app
        FirebaseTestIsolation.clearAllFirebaseApps(context)
        inMemoryDb = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = WorldBuildingRepository(
            worldBuildingDao = inMemoryDb.worldBuildingDao(),
            movieProjectDao = inMemoryDb.movieProjectDao(),
            storyIntelligenceDao = inMemoryDb.storyIntelligenceDao(),
            characterDnaDao = inMemoryDb.characterDnaDao(),
            screenplayDao = inMemoryDb.screenplayDao(),
            engineProjectDao = inMemoryDb.engineProjectDao()
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @After
    fun tearDown() {
        inMemoryDb.close()
        tempDbNames.forEach { dbName ->
            context.deleteDatabase(dbName)
        }
        tempDbNames.clear()
        FirebaseTestIsolation.clearAllFirebaseApps(context)
        Dispatchers.resetMain()
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private fun ensureTestFirebaseApp(): FirebaseApp {
        return FirebaseTestIsolation.initIsolatedDefaultFirebaseApp(
            context = context,
            applicationId = "1:1234567890:android:worldbuildingtest",
            projectId = "world-building-unit-test"
        )
    }

    private fun createViewModel(): CinemaStudioViewModel {
        val firebaseApp = ensureTestFirebaseApp()
        val firestore = FirebaseFirestore.getInstance(firebaseApp)
        val auth = FirebaseAuth.getInstance(firebaseApp)
        return CinemaStudioViewModel(
            application = app,
            engineController = EngineController(),
            exportPresetRepository = ExportPresetRepository(firestore, auth),
            projectRepository = ProjectRepository(firestore, auth),
            scriptDraftRepository = ScriptDraftRepository(firestore, auth),
            characterDnaRepository = CharacterDnaRepository(firestore, auth),
            scriptToCinemaGenerator = GeminiScriptToCinemaService(),
            cinematicColorGradeAnalyzer = GeminiCinematicColorGradeEngine(),
            encryptedSecretManager = EncryptedSecretManager.getInstance(app)
        )
    }

    private suspend fun seedProjectStoryCharactersAndScenes(
        db: CinemaAppDatabase,
        projectId: String,
        title: String,
        characterName: String,
        sceneLocation: String
    ) {
        db.movieProjectDao().insertOrUpdate(
            MovieProjectEntity(
                projectId = projectId,
                title = title,
                genre = "Neo-Noir Sci-Fi",
                language = "English",
                durationMinutes = 118,
                visualStyle = "Anamorphic Rain Noir",
                videoQuality = "4K UHD Master",
                status = "In Production",
                scenesCount = 12,
                completionPercent = 35,
                lastEdited = "Just now",
                synopsis = "A forensic cartographer uncovers a submerged archive beneath monsoon-drenched Kolkata."
            )
        )
        db.storyIntelligenceDao().insertOrUpdate(
            StoryIntelligenceEntity(
                projectId = projectId,
                movieTitle = title,
                genre = "Neo-Noir Sci-Fi",
                language = "English",
                durationMinutes = 118,
                storyConcept = "Submerged memory vaults under a tidal metropolis",
                targetAudience = "Global theatrical sci-fi audience",
                visualStyle = "Anamorphic Rain Noir",
                logline = "When tidal surges expose a pre-partition archive, $characterName must decode its map before the syndicate floods the city.",
                synopsis = "Across three monsoon nights, $characterName navigates flooded transit tunnels and brass-lit observatories.",
                completeStory = "Full three-act thriller spanning flooded tram depots, sky-bridges, and sunken vaults.",
                beginning = "$characterName discovers an encrypted brass astrolabe at the flooded depot.",
                middle = "Syndicate enforcers seal the upper levees while $characterName deciphers the tide clock.",
                climax = "Confrontation inside the pressurized Glass Cistern during the king tide.",
                ending = "The archive surfaces at dawn, revealing the city's true founders."
            )
        )
        db.characterDnaDao().insertCharacter(
            CharacterDnaEntity(
                projectId = projectId,
                characterId = "char-$projectId-1",
                name = characterName,
                ageDescription = "Early 30s",
                facialAppearance = "Sharp gaze, rain-beaded cheekbones, scar near left brow",
                hairstyle = "Tied-back dark hair",
                clothing = "Waxed slate trench coat with brass compass lanyard",
                bodyAppearance = "Agile, weathered posture",
                personality = "Methodical, stubbornly idealistic, allergic to authority",
                voiceDescription = "Low, measured baritone",
                referenceImageUri = null,
                consistencyDisclaimer = "Character identity lock active"
            )
        )
        db.screenplayDao().insertScene(
            ScreenplaySceneEntity(
                projectId = projectId,
                sceneNumber = 1,
                id = "scene-$projectId-1",
                sceneTitle = "The Flooded Concourse",
                intExt = "EXT.",
                location = sceneLocation,
                timeOfDay = "NIGHT",
                characterNamesJson = "[\"$characterName\"]",
                actionDescription = "Knee-deep monsoon water reflects amber sodium lamps as $characterName pries open the bronze hatch.",
                dialoguesJson = "[]",
                emotionalDirection = "Quiet dread escalating into determination",
                sceneTransition = "CUT TO:"
            )
        )
    }

    private fun sampleCompleteWorldBible(
        projectId: String,
        worldName: String = "Tidal Calcutta 2084",
        sourcePrompt: String = "Flooded monsoon metropolis with elevated brass tramways"
    ): WorldBuildingBible = WorldBuildingBible(
        projectId = projectId,
        worldName = worldName,
        eraAndGeography = "Late 21st-century Bengal delta; perennial monsoon humidity and rising brackish canals.",
        architectureAndSetDesign = "Colonial red-brick arcades reinforced with riveted titanium floodgates and suspended glass catwalks.",
        lightingAndAtmosphere = "Sodium-amber street fog cutting through cyan holographic tide beacons and constant sheet rain.",
        culturalAndWorldRules = listOf(
            "High-tide bells govern all commercial transit curfews.",
            "Unregistered underwater salvage carries exile to the outer levees."
        ),
        keyLocations = listOf(
            "Howrah Sky-Depot — rusted steel trusses converted into a vertical bazaar",
            "The Glass Cistern — pressurized subterranean memory vault beneath Hooghly silt"
        ),
        signaturePropsAndTextures = listOf(
            "Oxidized brass tide-keys",
            "Wet basalt cobbles with oil-sheen puddles"
        ),
        cameraAndColorNotes = "35mm anamorphic T2.0; teal-slate shadows (#0E1C26) vs sodium-amber highlights (#E69A38).",
        worldOverview = "A stratified monsoon megacity built vertically over drowned colonial foundations where tide tables dictate power.",
        locationAndEnvironmentDescriptions = "Lower wards sit waist-deep in brackish canal water linked by rope ferries, while upper wards gleam under pressurized glass domes.",
        geographyAndClimate = "Alluvial river delta experiencing nine-month monsoons, 94% humidity, and bi-weekly king tides.",
        historicalBackground = "After the 2051 Delta Surge submerged the old port, municipal guilds erected colossal levee rings and sealed the state archives underwater.",
        culturalDetails = "Citizens trade waterproof paper ledgers, celebrate Tide-Turn Vigils with floating lanterns, and revere flood-engineers as civic elders.",
        importantLocations = listOf(
            "Howrah Sky-Depot — rusted steel trusses converted into a vertical bazaar",
            "The Glass Cistern — pressurized subterranean memory vault beneath Hooghly silt",
            "Levee Gate Nine — armored checkpoint dividing the dry spires from the canal wards"
        ),
        characterWorldRelationships = listOf(
            "Aara Sen — exiled former municipal hydrographer whose brass compass unlocks the submerged levee conduits."
        ),
        visualConsistencyInstructions = "Lock 2.39:1 anamorphic framing, persistent rain-sheen specular highlights, teal-slate shadows (#0E1C26) and warm sodium practicals (#E69A38); avoid dry desert dust or clean chrome.",
        sceneSpecificWorldDetails = listOf(
            "Scene 1 (The Flooded Concourse): Ankle-to-knee turbid water rippling under flickering 2200K sodium lamps, echoing foghorns, and barnacle-crusted bronze floor hatches."
        ),
        sourcePrompt = sourcePrompt,
        atmosphere = "Neo-Noir Rain",
        genre = "Neo-Noir Sci-Fi",
        modelId = "gemini-3.8-flash",
        generatedAtEpochMs = 1_700_000_000_000L
    )

    // -------------------------------------------------------------------------
    // 1. Mocked-Provider Unit Tests: generateWorldBuildingForCurrentProject()
    // -------------------------------------------------------------------------

    @Test
    fun mockedProvider_generateWorldBuildingForCurrentProject_injectsProjectStoryAndCharactersAndPersistsAllNineDomains(): Unit = runBlocking {
        val vm = createViewModel()
        val projectId = "proj-wb-success-${System.nanoTime()}"
        val appDb = CinemaAppDatabase.getDatabase(app)
        seedProjectStoryCharactersAndScenes(
            db = appDb,
            projectId = projectId,
            title = "MONSOON ARCHIVE",
            characterName = "Aara Sen",
            sceneLocation = "SUNKEN TRAM DEPOT"
        )
        vm.setProject(projectId)

        var capturedContext: WorldBuildingProjectContext? = null
        val expectedBible = sampleCompleteWorldBible(projectId = projectId)

        vm.worldBuildingAiProvider = object : WorldBuildingAiProvider {
            override val modelId: String = "gemini-3.8-flash"
            override fun isConfigured(): Boolean = true
            override suspend fun generateWorldBuilding(
                context: WorldBuildingProjectContext
            ): Result<WorldBuildingBible> {
                capturedContext = context
                return Result.success(expectedBible)
            }
        }

        val job = vm.generateWorldBuildingForCurrentProject(
            locationPrompt = "Flooded monsoon metropolis with elevated brass tramways",
            atmosphere = "Neo-Noir Rain",
            genre = "Neo-Noir Sci-Fi"
        )
        job.join()

        // Verify real project story, characters, and scenes were forwarded to the AI provider
        val sent = capturedContext
        assertNotNull("Provider must receive assembled project context", sent)
        assertEquals(projectId, sent!!.projectId)
        assertEquals("MONSOON ARCHIVE", sent.movieTitle)
        assertTrue("Logline must be passed from Room story", sent.logline.contains("Aara Sen"))
        assertTrue("Synopsis must be passed from Room story", sent.synopsis.contains("monsoon nights"))
        assertTrue("Story arc summary must be populated", sent.storyArcSummary.contains("Glass Cistern"))
        assertTrue("Character DNA must be injected", sent.characters.any { it.contains("Aara Sen") && it.contains("trench coat") })
        assertTrue("Screenplay scene details must be injected", sent.sceneSummaries.any { it.contains("SUNKEN TRAM DEPOT") })

        // Verify ViewModel UI state transitioned to Ready with all 9 World Building domains
        val uiState = vm.worldBuildingUiState.value
        assertTrue("Expected WorldBuildingUiState.Ready, got $uiState", uiState is CinemaStudioViewModel.WorldBuildingUiState.Ready)
        val readyBible = (uiState as CinemaStudioViewModel.WorldBuildingUiState.Ready).bible
        assertEquals("Tidal Calcutta 2084", readyBible.worldName)
        assertTrue(readyBible.worldOverview.contains("stratified monsoon megacity"))
        assertTrue(readyBible.locationAndEnvironmentDescriptions.contains("brackish canal water"))
        assertTrue(readyBible.geographyAndClimate.contains("nine-month monsoons"))
        assertTrue(readyBible.historicalBackground.contains("2051 Delta Surge"))
        assertTrue(readyBible.culturalDetails.contains("Tide-Turn Vigils"))
        assertEquals(3, readyBible.importantLocations.size)
        assertEquals(1, readyBible.characterWorldRelationships.size)
        assertTrue(readyBible.visualConsistencyInstructions.contains("2.39:1 anamorphic"))
        assertEquals(1, readyBible.sceneSpecificWorldDetails.size)

        // Verify Room database persistence in project_world_building AND engine_project_states
        val persisted = vm.worldBuildingRepository.getWorldBuilding(projectId)
        assertNotNull("World Building must be persisted to Room", persisted)
        assertEquals(readyBible.worldOverview, persisted!!.worldOverview)
        assertEquals(readyBible.historicalBackground, persisted.historicalBackground)
        assertEquals(readyBible.importantLocations, persisted.importantLocations)
        assertEquals(readyBible.characterWorldRelationships, persisted.characterWorldRelationships)
        assertEquals(readyBible.visualConsistencyInstructions, persisted.visualConsistencyInstructions)
        assertEquals(readyBible.sceneSpecificWorldDetails, persisted.sceneSpecificWorldDetails)

        val engineState = appDb.engineProjectDao().getEngineStateDirect(projectId, 7)
        assertNotNull("Engine 07 mirror state must be stored in engine_project_states", engineState)
        assertEquals("Completed", engineState!!.status)
        assertTrue(engineState.outputLog.contains("World Overview", ignoreCase = true))
        assertTrue(engineState.outputLog.contains("Scene-Specific World Details", ignoreCase = true))

        // Cleanup test project rows from shared singleton DB
        vm.worldBuildingRepository.deleteWorldBuilding(projectId)
        appDb.movieProjectDao().deleteProject(projectId)
    }

    @Test
    fun mockedProvider_apiNotConfigured_blocksCleanlyWithoutFabricatingOrSavingWorld(): Unit = runBlocking {
        val vm = createViewModel()
        val projectId = "proj-wb-unconfigured-${System.nanoTime()}"
        vm.setProject(projectId)

        var generateInvoked = false
        vm.worldBuildingAiProvider = object : WorldBuildingAiProvider {
            override val modelId: String = "gemini-3.8-flash"
            override fun isConfigured(): Boolean = false
            override suspend fun generateWorldBuilding(
                context: WorldBuildingProjectContext
            ): Result<WorldBuildingBible> {
                generateInvoked = true
                return Result.failure(WorldBuildingApiNotConfiguredException())
            }
        }

        vm.generateWorldBuildingForCurrentProject(
            locationPrompt = "Orbital shipyard above Saturn",
            atmosphere = "Cold Hard Sci-Fi"
        ).join()

        assertFalse("Unconfigured provider must short-circuit before calling generateWorldBuilding", generateInvoked)
        val uiState = vm.worldBuildingUiState.value
        assertTrue("Expected Blocked state, got $uiState", uiState is CinemaStudioViewModel.WorldBuildingUiState.Blocked)
        val blocked = uiState as CinemaStudioViewModel.WorldBuildingUiState.Blocked
        assertEquals("API NOT CONFIGURED", blocked.statusCode)
        assertTrue(blocked.reason.contains("API NOT CONFIGURED"))
        assertNull(
            "No fabricated world lore may be saved to Room when API is unconfigured",
            vm.worldBuildingRepository.getWorldBuilding(projectId)
        )
    }

    @Test
    fun mockedProvider_networkFailure_reportsNetworkErrorAndDoesNotFabricateOrSaveWorld(): Unit = runBlocking {
        val vm = createViewModel()
        val projectId = "proj-wb-network-${System.nanoTime()}"
        vm.setProject(projectId)

        vm.worldBuildingAiProvider = object : WorldBuildingAiProvider {
            override val modelId: String = "gemini-3.8-flash"
            override fun isConfigured(): Boolean = true
            override suspend fun generateWorldBuilding(
                context: WorldBuildingProjectContext
            ): Result<WorldBuildingBible> = Result.failure(
                IOException("Unable to resolve host generativelanguage.googleapis.com: No address associated with hostname")
            )
        }

        vm.generateWorldBuildingForCurrentProject(
            locationPrompt = "High-altitude Tibetan radio monastery",
            atmosphere = "Crisp Golden Hour"
        ).join()

        val uiState = vm.worldBuildingUiState.value
        assertTrue("Expected Blocked state on network failure, got $uiState", uiState is CinemaStudioViewModel.WorldBuildingUiState.Blocked)
        val blocked = uiState as CinemaStudioViewModel.WorldBuildingUiState.Blocked
        assertEquals("NETWORK ERROR", blocked.statusCode)
        assertTrue(blocked.reason.contains("Unable to resolve host"))
        assertNull(
            "Network failure must not persist fabricated world lore",
            vm.worldBuildingRepository.getWorldBuilding(projectId)
        )
    }

    // -------------------------------------------------------------------------
    // 2. Real Provider Configuration Readiness Check (NOT a live network test)
    // -------------------------------------------------------------------------

    @Test
    fun realFirebaseProvider_withoutInitializedFirebaseApp_reportsApiNotConfiguredWithoutFakeOutput(): Unit = runBlocking {
        // Clear any Robolectric FirebaseApp instances to verify real unconfigured behavior
        FirebaseApp.getApps(context).toList().forEach { it.delete() }

        val realProvider = FirebaseWorldBuildingAiProvider(
            appContext = context,
            geminiAiService = CinemaGeminiAiService()
        )
        assertEquals("gemini-3.8-flash", realProvider.modelId)
        assertFalse("Real provider must report unconfigured when FirebaseApp is absent", realProvider.isConfigured())

        val result = realProvider.generateWorldBuilding(
            WorldBuildingProjectContext(
                projectId = "proj-real-check",
                movieTitle = "Test Film",
                locationPrompt = "Rain-soaked harbor"
            )
        )
        assertTrue("Real provider must fail cleanly rather than fabricating lore", result.isFailure)
        val exception = result.exceptionOrNull()
        assertTrue(
            "Expected WorldBuildingApiNotConfiguredException, got $exception",
            exception is WorldBuildingApiNotConfiguredException
        )
        assertTrue(exception!!.message.orEmpty().contains("API NOT CONFIGURED"))
    }

    // -------------------------------------------------------------------------
    // 3. Gemini Prompt Assembly & Structured JSON Parsing Unit Test
    // -------------------------------------------------------------------------

    @Test
    fun geminiService_buildPromptAndParseStructuredJson_populatesAllNineWorldBuildingDomains() {
        val service = CinemaGeminiAiService()
        val projectContext = WorldBuildingProjectContext(
            projectId = "proj-parser-1",
            movieTitle = "THE IRON LOTUS",
            genre = "Historical Thriller",
            language = "Hindi",
            visualStyle = "35mm Desaturated Chiaroscuro",
            logline = "A railway telegrapher intercepts a coded coup order.",
            synopsis = "Set across nocturnal junction stations during winter fog.",
            storyArcSummary = "Act I: Intercept. Act II: Pursuit. Climax: Bridge showdown.",
            characters = listOf("Dev Malhotra — Telegrapher; Wardrobe: Wool greatcoat"),
            sceneSummaries = listOf("Scene 1 (Junction Platform): EXT. RAIL YARD NIGHT — Steam locomotive stalls in fog"),
            locationPrompt = "1946 colonial railway junction wrapped in coal smoke",
            atmosphere = "Dense Winter Fog"
        )

        val prompt = service.buildWorldBuildingPrompt(projectContext)
        assertTrue(prompt.contains("THE IRON LOTUS"))
        assertTrue(prompt.contains("Dev Malhotra"))
        assertTrue(prompt.contains("Junction Platform"))
        assertTrue(prompt.contains("1946 colonial railway junction"))

        val schema = service.buildWorldBuildingResponseSchema()
        assertNotNull("Structured JSON response schema must be built", schema)

        val rawJson = """
            {
              "worldName": "Mughalsarai Fog Corridor 1946",
              "worldOverview": "An industrial rail artery where coal smoke hides shifting political loyalties.",
              "locationAndEnvironmentDescriptions": "Soot-blackened cast-iron canopies overlook labyrinthine shunting yards and damp brick signal boxes.",
              "geographyAndClimate": "Indo-Gangetic plain in January; freezing nocturnal fog reducing visibility to fifteen paces.",
              "historicalBackground": "Built as a strategic imperial freight junction, the yard now hosts clandestine independence couriers.",
              "culturalDetails": "Station porters communicate rail delays through rhythmic brass bell codes understood only by locals.",
              "architectureAndSetDesign": "Victorian iron trusses fused with lime-plastered waiting halls and oil-stained ballast.",
              "lightingAndAtmosphere": "Warm tungsten lantern pools piercing icy blue steam plumes.",
              "importantLocations": [
                "Signal Box Four — elevated timber tower with manual levers",
                "Coal Bunker Tunnel — echoing vaulted passage beneath Track 7"
              ],
              "culturalAndWorldRules": [
                "No civilian may cross the freight bridge after the 23:00 whistle."
              ],
              "characterWorldRelationships": [
                "Dev Malhotra — knows every acoustic dead zone in the telegraph shed where eavesdroppers cannot hear."
              ],
              "signaturePropsAndTextures": [
                "Brass Morse key polished smooth by use",
                "Soot-grimed wool overcoats"
              ],
              "visualConsistencyInstructions": "Maintain 35mm grain, desaturated slate-cyan shadows, warm 2400K lantern practicals, and continuous low-lying locomotive steam.",
              "sceneSpecificWorldDetails": [
                "Scene 1 (Junction Platform): Thick coal steam curls around iron pillars as the stalled engine hisses over icy rails."
              ],
              "cameraAndColorNotes": "40mm spherical prime, low backlight through steam."
            }
        """.trimIndent()

        val parsed = service.parseWorldBuildingJson(org.json.JSONObject(rawJson), projectContext, "gemini-3.8-flash")
        assertEquals("proj-parser-1", parsed.projectId)
        assertEquals("Mughalsarai Fog Corridor 1946", parsed.worldName)
        assertTrue(parsed.worldOverview.contains("industrial rail artery"))
        assertTrue(parsed.locationAndEnvironmentDescriptions.contains("cast-iron canopies"))
        assertTrue(parsed.geographyAndClimate.contains("Indo-Gangetic plain"))
        assertTrue(parsed.historicalBackground.contains("imperial freight junction"))
        assertTrue(parsed.culturalDetails.contains("brass bell codes"))
        assertEquals(2, parsed.importantLocations.size)
        assertEquals(1, parsed.characterWorldRelationships.size)
        assertTrue(parsed.visualConsistencyInstructions.contains("35mm grain"))
        assertEquals(1, parsed.sceneSpecificWorldDetails.size)
        assertEquals("gemini-3.8-flash", parsed.modelId)
    }

    // -------------------------------------------------------------------------
    // 4. Room Database Persistence Tests: Save, Retrieve, Update, Delete
    // -------------------------------------------------------------------------

    @Test
    fun roomDaoAndRepository_saveRetrieveUpdateAndDelete_roundTripsAllNineWorldDomains(): Unit = runBlocking {
        val projectId = "proj-crud-1"
        val initial = sampleCompleteWorldBible(projectId = projectId)

        // Save
        val savedEntity = repository.saveWorldBuilding(initial, status = "Completed")
        assertEquals(projectId, savedEntity.projectId)
        assertEquals("Completed", savedEntity.status)

        // Retrieve (suspend + Flow)
        val retrieved = repository.getWorldBuilding(projectId)
        assertNotNull(retrieved)
        assertEquals(initial.worldName, retrieved!!.worldName)
        assertEquals(initial.worldOverview, retrieved.worldOverview)
        assertEquals(initial.locationAndEnvironmentDescriptions, retrieved.locationAndEnvironmentDescriptions)
        assertEquals(initial.geographyAndClimate, retrieved.geographyAndClimate)
        assertEquals(initial.historicalBackground, retrieved.historicalBackground)
        assertEquals(initial.culturalDetails, retrieved.culturalDetails)
        assertEquals(initial.importantLocations, retrieved.importantLocations)
        assertEquals(initial.characterWorldRelationships, retrieved.characterWorldRelationships)
        assertEquals(initial.visualConsistencyInstructions, retrieved.visualConsistencyInstructions)
        assertEquals(initial.sceneSpecificWorldDetails, retrieved.sceneSpecificWorldDetails)

        val observed = repository.observeWorldBuilding(projectId).first()
        assertEquals(initial.worldName, observed?.worldName)

        // Update
        val revised = retrieved.copy(
            worldName = "Tidal Calcutta 2084 — Director's Cut",
            historicalBackground = "Revised timeline: The 2051 Surge flooded three districts and spawned the Hydrographers' Guild.",
            importantLocations = retrieved.importantLocations + "Salt Observatory — beacon dome atop the outer dike"
        )
        val updatedEntity = repository.updateWorldBuilding(revised, status = "Completed")
        assertEquals(savedEntity.createdAt, updatedEntity.createdAt)
        assertTrue("updatedAt must advance on update", updatedEntity.updatedAt > savedEntity.updatedAt)

        val afterUpdate = repository.getWorldBuilding(projectId)
        assertEquals("Tidal Calcutta 2084 — Director's Cut", afterUpdate?.worldName)
        assertEquals(4, afterUpdate?.importantLocations?.size)
        assertTrue(afterUpdate!!.historicalBackground.contains("Hydrographers' Guild"))

        // Delete
        val deleted = repository.deleteWorldBuilding(projectId)
        assertTrue("deleteWorldBuilding must return true when row existed", deleted)
        assertNull("Deleted project world must no longer exist in Room", repository.getWorldBuilding(projectId))
        assertFalse("Deleting non-existent project world returns false", repository.deleteWorldBuilding(projectId))
    }

    // -------------------------------------------------------------------------
    // 5. Room Project Isolation Test
    // -------------------------------------------------------------------------

    @Test
    fun roomRepository_projectIsolation_keepsSeparateProjectsWorldsIndependent(): Unit = runBlocking {
        val alphaId = "proj-iso-alpha"
        val betaId = "proj-iso-beta"

        val alphaWorld = sampleCompleteWorldBible(
            projectId = alphaId,
            worldName = "Solaris Canyon Outpost",
            sourcePrompt = "Red desert canyon mining settlement"
        ).copy(
            geographyAndClimate = "Arid canyon mesa with 48C noon heat and sub-zero nights.",
            importantLocations = listOf("Canyon Core Shaft", "Helios Water Tower")
        )
        val betaWorld = sampleCompleteWorldBible(
            projectId = betaId,
            worldName = "Boreal Ice Citadel",
            sourcePrompt = "Sub-arctic glacier listening post"
        ).copy(
            geographyAndClimate = "Perpetual polar twilight over shifting sea-ice shelves.",
            importantLocations = listOf("Acoustic Ice Spire", "Sub-Glacial Dock")
        )

        repository.saveWorldBuilding(alphaWorld)
        repository.saveWorldBuilding(betaWorld)

        val all = repository.getAllWorldBuildings()
        assertEquals(2, all.size)

        // Verify distinct retrieval
        assertEquals("Solaris Canyon Outpost", repository.getWorldBuilding(alphaId)?.worldName)
        assertEquals("Boreal Ice Citadel", repository.getWorldBuilding(betaId)?.worldName)

        // Update Alpha and verify Beta is completely untouched
        repository.updateWorldBuilding(alphaWorld.copy(worldName = "Solaris Canyon Revised"))
        assertEquals("Solaris Canyon Revised", repository.getWorldBuilding(alphaId)?.worldName)
        assertEquals("Boreal Ice Citadel", repository.getWorldBuilding(betaId)?.worldName)
        assertEquals(listOf("Acoustic Ice Spire", "Sub-Glacial Dock"), repository.getWorldBuilding(betaId)?.importantLocations)

        // Delete Alpha and verify Beta remains intact
        assertTrue(repository.deleteWorldBuilding(alphaId))
        assertNull(repository.getWorldBuilding(alphaId))
        val remainingBeta = repository.getWorldBuilding(betaId)
        assertNotNull(remainingBeta)
        assertEquals("Boreal Ice Citadel", remainingBeta!!.worldName)
    }

    // -------------------------------------------------------------------------
    // 6. Persistence After App / Database Recreation Test
    // -------------------------------------------------------------------------

    @Test
    fun roomPersistence_survivesDatabaseCloseAndRecreation_andFreshViewModelHydration(): Unit = runBlocking {
        val dbName = "world_building_recreation_${System.nanoTime()}.db"
        tempDbNames.add(dbName)
        val projectId = "proj-restart-persist"
        val originalBible = sampleCompleteWorldBible(
            projectId = projectId,
            worldName = "Aether Port Alexandria"
        )

        // Session 1: Create file-backed Room DB, seed project + save world building, then close DB
        val session1Db = Room.databaseBuilder(context, CinemaAppDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        try {
            val repo1 = WorldBuildingRepository(
                worldBuildingDao = session1Db.worldBuildingDao(),
                movieProjectDao = session1Db.movieProjectDao(),
                storyIntelligenceDao = session1Db.storyIntelligenceDao(),
                characterDnaDao = session1Db.characterDnaDao(),
                screenplayDao = session1Db.screenplayDao(),
                engineProjectDao = session1Db.engineProjectDao()
            )
            seedProjectStoryCharactersAndScenes(
                db = session1Db,
                projectId = projectId,
                title = "HARBOR OF LIGHT",
                characterName = "Nadia Karim",
                sceneLocation = "LIGHTHOUSE PIER"
            )
            repo1.saveWorldBuilding(originalBible, status = "Completed")
        } finally {
            session1Db.close()
        }

        // Session 2 (Simulated App Restart): Reopen the same SQLite DB from disk with a fresh Repository
        val session2Db = Room.databaseBuilder(context, CinemaAppDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        try {
            val repo2 = WorldBuildingRepository(
                worldBuildingDao = session2Db.worldBuildingDao(),
                movieProjectDao = session2Db.movieProjectDao(),
                storyIntelligenceDao = session2Db.storyIntelligenceDao(),
                characterDnaDao = session2Db.characterDnaDao(),
                screenplayDao = session2Db.screenplayDao(),
                engineProjectDao = session2Db.engineProjectDao()
            )
            val restored = repo2.getWorldBuilding(projectId)
            assertNotNull("World Building must survive DB close and app restart", restored)
            assertEquals("Aether Port Alexandria", restored!!.worldName)
            assertEquals(originalBible.worldOverview, restored.worldOverview)
            assertEquals(originalBible.locationAndEnvironmentDescriptions, restored.locationAndEnvironmentDescriptions)
            assertEquals(originalBible.geographyAndClimate, restored.geographyAndClimate)
            assertEquals(originalBible.historicalBackground, restored.historicalBackground)
            assertEquals(originalBible.culturalDetails, restored.culturalDetails)
            assertEquals(originalBible.importantLocations, restored.importantLocations)
            assertEquals(originalBible.characterWorldRelationships, restored.characterWorldRelationships)
            assertEquals(originalBible.visualConsistencyInstructions, restored.visualConsistencyInstructions)
            assertEquals(originalBible.sceneSpecificWorldDetails, restored.sceneSpecificWorldDetails)

            // Also verify mirrored Engine 07 state survived restart
            val restoredEngineState = session2Db.engineProjectDao().getEngineStateDirect(projectId, 7)
            assertNotNull(restoredEngineState)
            assertEquals("Completed", restoredEngineState!!.status)
        } finally {
            session2Db.close()
        }

        // Also verify fresh ViewModel recreation hydrates saved world from the singleton Room DB
        val vmProjectId = "proj-vm-restart-${System.nanoTime()}"
        val vm1 = createViewModel()
        vm1.setProject(vmProjectId)
        vm1.updateWorldBuildingForCurrentProject(
            sampleCompleteWorldBible(projectId = vmProjectId, worldName = "Persisted Across VM Recreation")
        ).join()

        val vm2 = createViewModel()
        vm2.refreshWorldBuildingForCurrentProject(vmProjectId).join()
        val restoredState = vm2.worldBuildingUiState.value
        assertTrue("Fresh ViewModel must hydrate Ready state from Room", restoredState is CinemaStudioViewModel.WorldBuildingUiState.Ready)
        assertEquals(
            "Persisted Across VM Recreation",
            (restoredState as CinemaStudioViewModel.WorldBuildingUiState.Ready).bible.worldName
        )

        // Cleanup singleton test row
        vm2.worldBuildingRepository.deleteWorldBuilding(vmProjectId)
    }

    // -------------------------------------------------------------------------
    // 7. Non-Destructive Room Migration 14 -> 15 Verification
    // -------------------------------------------------------------------------

    @Test
    fun roomMigration14To15_createsProjectWorldBuildingTableAndPreservesExistingProjects() {
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(null) // in-memory SQLite DB
            .callback(object : SupportSQLiteOpenHelper.Callback(14) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    // Simulate pre-existing v14 movie_projects table with user project data
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS movie_projects (
                            id TEXT NOT NULL PRIMARY KEY,
                            title TEXT NOT NULL,
                            synopsis TEXT NOT NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        "INSERT INTO movie_projects (id, title, synopsis) VALUES ('existing-proj-1', 'Existing Film', 'Preserved across migration')"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        val openHelper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        try {
            val db = openHelper.writableDatabase
            CinemaAppDatabase.MIGRATION_14_15.migrate(db)

            // Verify project_world_building table exists
            db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='project_world_building'").use { cursor ->
                assertTrue("project_world_building table must exist after MIGRATION_14_15", cursor.moveToFirst())
            }

            // Verify existing project data remained untouched
            db.query("SELECT title FROM movie_projects WHERE id='existing-proj-1'").use { cursor ->
                assertTrue("Existing movie_projects row must be preserved", cursor.moveToFirst())
                assertEquals("Existing Film", cursor.getString(0))
            }

            // Verify inserting a full World Building row works against the migrated schema
            db.execSQL(
                """
                INSERT INTO project_world_building (
                    projectId, worldName, worldOverview, locationAndEnvironmentDescriptions,
                    geographyAndClimate, historicalBackground, culturalDetails,
                    architectureAndSetDesign, lightingAndAtmosphere, importantLocationsJson,
                    culturalAndWorldRulesJson, characterWorldRelationshipsJson,
                    signaturePropsAndTexturesJson, visualConsistencyInstructions,
                    sceneSpecificWorldDetailsJson, cameraAndColorNotes, sourcePrompt,
                    atmosphere, genre, modelId, status, createdAt, updatedAt
                ) VALUES (
                    'existing-proj-1', 'Migrated World', 'Overview', 'Environment',
                    'Climate', 'History', 'Culture', 'Architecture', 'Lighting',
                    '["Loc 1"]', '["Rule 1"]', '["Char -> World"]', '["Prop 1"]',
                    'Visual lock', '["Scene 1 detail"]', 'Camera notes', 'Prompt',
                    'Atmospheric', 'Sci-Fi', 'gemini-3.8-flash', 'Completed', 1000, 2000
                )
                """.trimIndent()
            )

            db.query("SELECT worldName, modelId FROM project_world_building WHERE projectId='existing-proj-1'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Migrated World", cursor.getString(0))
                assertEquals("gemini-3.8-flash", cursor.getString(1))
            }
        } finally {
            openHelper.close()
        }
    }
}
