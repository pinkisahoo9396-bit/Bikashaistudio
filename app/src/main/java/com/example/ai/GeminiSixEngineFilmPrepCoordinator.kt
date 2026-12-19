package com.example.ai

import android.content.Context
import com.example.ai.providers.AndroidNetworkConnectivityChecker
import com.example.ai.providers.NetworkConnectivityChecker
import com.example.data.local.CharacterDnaEntity
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.EngineProjectStateEntity
import com.example.data.local.ScreenplaySceneEntity
import com.example.data.local.StoryIntelligenceEntity
import com.example.data.local.WorldBuildingCodec
import com.example.data.models.AiStoryIntelligence
import com.example.data.models.CharacterDnaProfile
import com.example.data.models.HindiDialogueResult
import com.example.data.models.ScreenplayScene
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * The 6 core narrative & pre-production engines wired directly to Gemini via Firebase AI Logic
 * so a filmmaker can enter only a story idea and let the app prepare the entire film blueprint.
 */
enum class GeminiFilmPrepEngine(
    val engineNumber: Int,
    val displayName: String,
    val roleSummary: String
) {
    STORY_INTELLIGENCE(2, "Story Intelligence", "Logline, synopsis, 3-act arc, climax & ending"),
    CHARACTER_INTELLIGENCE(5, "Character Intelligence", "Cast extraction & locked Character DNA profiles"),
    WORLD_BUILDING(7, "World Building", "Locations, era, lighting, rules & visual bible"),
    SCREENPLAY_GENERATOR(3, "Screenplay Generator", "Structured industry-format opening scenes"),
    DIALOGUE_GENERATOR(4, "Dialogue Generator", "Multilingual Hindi / Hinglish / English / Odia dialogues"),
    AI_FILM_DIRECTOR(1, "AI Film Director", "Directorial vision, camera grammar & pre-production plan")
}

enum class PrepStepStatus(val label: String) {
    PENDING("PENDING"),
    RUNNING("RUNNING"),
    COMPLETED("COMPLETED"),
    FAILED("FAILED"),
    API_NOT_CONFIGURED("API NOT CONFIGURED")
}

data class GeminiFilmPrepStepState(
    val engine: GeminiFilmPrepEngine,
    val status: PrepStepStatus = PrepStepStatus.PENDING,
    val detail: String = "Waiting in pipeline"
)

data class GeminiFilmPrepRequest(
    val projectId: String,
    val movieTitle: String,
    val genre: String,
    val language: String,
    val durationMinutes: Int,
    val storyConcept: String,
    val targetAudience: String,
    val visualStyle: String,
    val sceneCount: Int = 2,
    val maxCharacters: Int = 2
)

data class GeminiSixEnginePrepState(
    val isRunning: Boolean = false,
    val activeEngine: GeminiFilmPrepEngine? = null,
    val progress: Float = 0f,
    val steps: List<GeminiFilmPrepStepState> = GeminiFilmPrepEngine.entries.map {
        GeminiFilmPrepStepState(engine = it)
    },
    val story: AiStoryIntelligence? = null,
    val characters: List<CharacterDnaProfile> = emptyList(),
    val worldBible: WorldBuildingBible? = null,
    val scenes: List<ScreenplayScene> = emptyList(),
    val featuredDialogue: HindiDialogueResult? = null,
    val directorBlueprint: AiFilmDirectorBlueprint? = null,
    val productionPlan: AiProductionPlanSummary? = null,
    val summaryMessage: String? = null,
    val errorMessage: String? = null
) {
    val completedCount: Int
        get() = steps.count { it.status == PrepStepStatus.COMPLETED }

    val isAllSixCompleted: Boolean
        get() = completedCount == GeminiFilmPrepEngine.entries.size
}

/**
 * Abstraction over Gemini Firebase AI Logic operations for all 6 film-preparation engines.
 * Production uses [FirebaseAiLogicFilmPrepGateway]; JVM unit tests may inject deterministic fakes.
 */
interface GeminiFilmPrepGateway {
    fun isFirebaseConfigured(): Boolean

    suspend fun generateStory(request: GeminiFilmPrepRequest): Result<AiStoryIntelligence>

    suspend fun extractMainCast(
        request: GeminiFilmPrepRequest,
        story: AiStoryIntelligence
    ): Result<List<ExtractedCastRole>>

    suspend fun generateCharacterDna(
        projectId: String,
        role: ExtractedCastRole
    ): Result<CharacterDnaProfile>

    suspend fun generateWorldBuilding(
        projectContext: WorldBuildingProjectContext
    ): Result<WorldBuildingBible>

    suspend fun generateSceneBreakdown(
        request: GeminiFilmPrepRequest,
        story: AiStoryIntelligence
    ): Result<List<SceneBreakdownItem>>

    suspend fun generateScreenplayScene(
        request: GeminiFilmPrepRequest,
        sceneNumber: Int,
        scenePremise: String,
        characterNames: List<String>
    ): Result<ScreenplayScene>

    suspend fun generateDialogue(
        characterName: String,
        sceneContext: String,
        emotion: String,
        targetLanguage: String
    ): Result<HindiDialogueResult>

    suspend fun generateDirectorBlueprint(
        request: GeminiFilmPrepRequest,
        story: AiStoryIntelligence,
        worldBible: WorldBuildingBible,
        characters: List<CharacterDnaProfile>,
        scenes: List<ScreenplayScene>,
        dialogue: HindiDialogueResult
    ): Result<AiFilmDirectorBlueprint>

    suspend fun generateProductionPlan(
        request: GeminiFilmPrepRequest,
        sceneCount: Int
    ): Result<AiProductionPlanSummary>
}

/**
 * Real production gateway executing all 6 film-preparation engines exclusively through
 * Firebase AI Logic (Gemini Developer API, `gemini-3.8-flash`) with zero third-party API keys.
 */
class FirebaseAiLogicFilmPrepGateway(
    private val context: Context,
    private val geminiAiService: CinemaGeminiAiService = CinemaGeminiAiService(),
    private val firebaseAppProvider: () -> FirebaseApp? = {
        try {
            FirebaseApp.getApps(context).firstOrNull()
        } catch (_: Throwable) {
            null
        }
    }
) : GeminiFilmPrepGateway {

    override fun isFirebaseConfigured(): Boolean {
        return try {
            firebaseAppProvider() != null
        } catch (_: Throwable) {
            false
        }
    }

    override suspend fun generateStory(request: GeminiFilmPrepRequest): Result<AiStoryIntelligence> =
        geminiAiService.generateStory(
            projectId = request.projectId,
            movieTitle = request.movieTitle,
            genre = request.genre,
            language = request.language,
            durationMinutes = request.durationMinutes,
            storyConcept = request.storyConcept,
            targetAudience = request.targetAudience,
            visualStyle = request.visualStyle
        )

    override suspend fun extractMainCast(
        request: GeminiFilmPrepRequest,
        story: AiStoryIntelligence
    ): Result<List<ExtractedCastRole>> = geminiAiService.extractMainCastFromStory(
        movieTitle = story.movieTitle,
        genre = story.genre,
        language = story.language,
        storySynopsis = story.synopsis,
        storyArc = story.completeStory,
        maxCharacters = request.maxCharacters
    )

    override suspend fun generateCharacterDna(
        projectId: String,
        role: ExtractedCastRole
    ): Result<CharacterDnaProfile> = geminiAiService.generateCharacterDna(
        projectId = projectId,
        name = role.name,
        conceptOrRole = role.roleSummary,
        referenceBitmap = null
    )

    override suspend fun generateWorldBuilding(
        projectContext: WorldBuildingProjectContext
    ): Result<WorldBuildingBible> = geminiAiService.generateWorldBuildingLore(
        projectContext = projectContext
    )

    override suspend fun generateSceneBreakdown(
        request: GeminiFilmPrepRequest,
        story: AiStoryIntelligence
    ): Result<List<SceneBreakdownItem>> = geminiAiService.generateSceneBreakdown(
        movieTitle = story.movieTitle,
        genre = story.genre,
        language = story.language,
        storyArc = story.completeStory,
        sceneCount = request.sceneCount
    )

    override suspend fun generateScreenplayScene(
        request: GeminiFilmPrepRequest,
        sceneNumber: Int,
        scenePremise: String,
        characterNames: List<String>
    ): Result<ScreenplayScene> = geminiAiService.generateScreenplayScene(
        projectId = request.projectId,
        sceneNumber = sceneNumber,
        scenePremise = scenePremise,
        movieTitle = request.movieTitle,
        genre = request.genre,
        language = request.language,
        existingCharacters = characterNames
    )

    override suspend fun generateDialogue(
        characterName: String,
        sceneContext: String,
        emotion: String,
        targetLanguage: String
    ): Result<HindiDialogueResult> = geminiAiService.generateHindiCinematicDialogue(
        characterName = characterName,
        sceneContext = sceneContext,
        emotion = emotion,
        targetLanguage = targetLanguage
    )

    override suspend fun generateDirectorBlueprint(
        request: GeminiFilmPrepRequest,
        story: AiStoryIntelligence,
        worldBible: WorldBuildingBible,
        characters: List<CharacterDnaProfile>,
        scenes: List<ScreenplayScene>,
        dialogue: HindiDialogueResult
    ): Result<AiFilmDirectorBlueprint> = geminiAiService.generateFilmDirectorBlueprint(
        movieTitle = story.movieTitle,
        genre = story.genre,
        language = story.language,
        visualStyle = story.visualStyle,
        storyLogline = story.logline,
        worldName = worldBible.worldName,
        worldVisualNotes = worldBible.visualConsistencyInstructions,
        characterSummaries = characters.map { "${it.name}: ${it.personality} | ${it.clothing}" },
        sceneSummaries = scenes.map { "S${it.sceneNumber} ${it.intExt} ${it.location} - ${it.timeOfDay}: ${it.sceneTitle}" },
        sampleDialogueLine = "${dialogue.characterName}: ${dialogue.dialogueHindiDevanagari.ifBlank { dialogue.dialogueEnglishSub }}"
    )

    override suspend fun generateProductionPlan(
        request: GeminiFilmPrepRequest,
        sceneCount: Int
    ): Result<AiProductionPlanSummary> = geminiAiService.generateProductionPlan(
        movieTitle = request.movieTitle,
        genre = request.genre,
        language = request.language,
        durationMinutes = request.durationMinutes,
        sceneCount = sceneCount
    )
}

/**
 * Coordinates all 6 Gemini-powered engines (Story Intelligence, Character Intelligence,
 * World Building, Screenplay Generator, Dialogue Generator, AI Film Director) from a single
 * user story concept, persisting every completed artifact to Room without fabricating outputs
 * on offline/unconfigured/error states.
 */
class GeminiSixEngineFilmPrepCoordinator(
    private val context: Context,
    private val database: CinemaAppDatabase,
    private val gateway: GeminiFilmPrepGateway = FirebaseAiLogicFilmPrepGateway(context),
    private val connectivityChecker: NetworkConnectivityChecker = AndroidNetworkConnectivityChecker(context)
) {
    private val _state = MutableStateFlow(GeminiSixEnginePrepState())
    val state: StateFlow<GeminiSixEnginePrepState> = _state.asStateFlow()

    fun reset() {
        _state.value = GeminiSixEnginePrepState()
    }

    suspend fun prepareFilmFromStory(request: GeminiFilmPrepRequest): GeminiSixEnginePrepState =
        withContext(Dispatchers.IO) {
            val cleanConcept = request.storyConcept.trim()
            if (cleanConcept.isEmpty()) {
                val errState = GeminiSixEnginePrepState(
                    isRunning = false,
                    errorMessage = "Please write a story idea or premise before running the 6-engine Gemini pipeline."
                )
                _state.value = errState
                return@withContext errState
            }

            if (!gateway.isFirebaseConfigured()) {
                val unconfiguredSteps = GeminiFilmPrepEngine.entries.map {
                    GeminiFilmPrepStepState(
                        engine = it,
                        status = PrepStepStatus.API_NOT_CONFIGURED,
                        detail = "Firebase AI Logic not initialized in this runtime."
                    )
                }
                val blocked = GeminiSixEnginePrepState(
                    isRunning = false,
                    steps = unconfiguredSteps,
                    errorMessage = "API NOT CONFIGURED: Firebase AI Logic (Gemini) is unavailable in this environment. No fabricated film data was generated."
                )
                _state.value = blocked
                return@withContext blocked
            }

            if (!connectivityChecker.isNetworkAvailable()) {
                val offlineSteps = GeminiFilmPrepEngine.entries.map {
                    GeminiFilmPrepStepState(
                        engine = it,
                        status = PrepStepStatus.FAILED,
                        detail = "Device is offline; local editors remain available."
                    )
                }
                val offline = GeminiSixEnginePrepState(
                    isRunning = false,
                    steps = offlineSteps,
                    errorMessage = "Device is offline. Connect to the internet for live Gemini 6-engine preparation, or edit locally in No-Key Development Mode."
                )
                _state.value = offline
                return@withContext offline
            }

            val cleanRequest = request.copy(
                movieTitle = request.movieTitle.trim().ifBlank { "UNTITLED CINEMA PROJECT" },
                storyConcept = cleanConcept,
                sceneCount = request.sceneCount.coerceIn(1, 4),
                maxCharacters = request.maxCharacters.coerceIn(1, 3)
            )

            _state.value = GeminiSixEnginePrepState(isRunning = true)

            try {
                // ---------------------------------------------------------
                // 1. STORY INTELLIGENCE (Engine #2)
                // ---------------------------------------------------------
                markStep(GeminiFilmPrepEngine.STORY_INTELLIGENCE, PrepStepStatus.RUNNING, "Generating story architecture via Gemini 3.8 Flash...")
                val story = gateway.generateStory(cleanRequest).getOrElse { err ->
                    return@withContext failAt(GeminiFilmPrepEngine.STORY_INTELLIGENCE, err)
                }
                persistStory(story)
                persistEngineState(
                    projectId = cleanRequest.projectId,
                    engine = GeminiFilmPrepEngine.STORY_INTELLIGENCE,
                    prompt = cleanRequest.storyConcept,
                    outputLog = "Logline: ${story.logline}",
                    status = "Completed"
                )
                _state.value = _state.value.copy(story = story)
                markStep(GeminiFilmPrepEngine.STORY_INTELLIGENCE, PrepStepStatus.COMPLETED, "Saved 3-act story & logline to Room.")

                // ---------------------------------------------------------
                // 2. CHARACTER INTELLIGENCE (Engine #5)
                // ---------------------------------------------------------
                markStep(GeminiFilmPrepEngine.CHARACTER_INTELLIGENCE, PrepStepStatus.RUNNING, "Extracting main cast & building Character DNA profiles...")
                val castRoles = gateway.extractMainCast(cleanRequest, story).getOrElse { err ->
                    return@withContext failAt(GeminiFilmPrepEngine.CHARACTER_INTELLIGENCE, err)
                }
                val characterProfiles = mutableListOf<CharacterDnaProfile>()
                for (role in castRoles) {
                    val dna = gateway.generateCharacterDna(cleanRequest.projectId, role).getOrElse { err ->
                        return@withContext failAt(GeminiFilmPrepEngine.CHARACTER_INTELLIGENCE, err)
                    }
                    persistCharacterDna(dna)
                    characterProfiles.add(dna)
                }
                persistEngineState(
                    projectId = cleanRequest.projectId,
                    engine = GeminiFilmPrepEngine.CHARACTER_INTELLIGENCE,
                    prompt = "Cast extraction for ${story.movieTitle}",
                    outputLog = "Created ${characterProfiles.size} Character DNA profiles: ${characterProfiles.joinToString { it.name }}",
                    status = "Completed"
                )
                _state.value = _state.value.copy(characters = characterProfiles)
                markStep(
                    GeminiFilmPrepEngine.CHARACTER_INTELLIGENCE,
                    PrepStepStatus.COMPLETED,
                    "Built ${characterProfiles.size} Character DNA profiles (${characterProfiles.joinToString { it.name }})."
                )

                // ---------------------------------------------------------
                // 3. WORLD BUILDING (Engine #7)
                // ---------------------------------------------------------
                markStep(GeminiFilmPrepEngine.WORLD_BUILDING, PrepStepStatus.RUNNING, "Building World Bible grounded in story & cast...")
                val worldContext = WorldBuildingProjectContext(
                    projectId = cleanRequest.projectId,
                    movieTitle = story.movieTitle,
                    genre = story.genre,
                    language = story.language,
                    visualStyle = story.visualStyle,
                    locationPrompt = "Primary cinematic world and key locations for ${story.movieTitle}: ${story.logline}",
                    atmosphere = cleanRequest.visualStyle,
                    logline = story.logline,
                    synopsis = story.synopsis,
                    storyArcSummary = "${story.beginning} -> ${story.middle} -> ${story.climax}",
                    characters = characterProfiles.map { "${it.name} (${it.ageDescription}): ${it.personality}" }
                )
                val worldBible = gateway.generateWorldBuilding(worldContext).getOrElse { err ->
                    return@withContext failAt(GeminiFilmPrepEngine.WORLD_BUILDING, err)
                }
                database.worldBuildingDao().upsert(WorldBuildingCodec.toEntity(worldBible, status = "Completed"))
                persistEngineState(
                    projectId = cleanRequest.projectId,
                    engine = GeminiFilmPrepEngine.WORLD_BUILDING,
                    prompt = worldContext.locationPrompt,
                    outputLog = "World: ${worldBible.worldName} | Locations: ${worldBible.importantLocations.size}",
                    status = "Completed"
                )
                _state.value = _state.value.copy(worldBible = worldBible)
                markStep(GeminiFilmPrepEngine.WORLD_BUILDING, PrepStepStatus.COMPLETED, "World Bible '${worldBible.worldName}' saved to Room.")

                // ---------------------------------------------------------
                // 4. SCREENPLAY GENERATOR (Engine #3)
                // ---------------------------------------------------------
                markStep(GeminiFilmPrepEngine.SCREENPLAY_GENERATOR, PrepStepStatus.RUNNING, "Breaking story into scenes & formatting screenplay...")
                val breakdown = gateway.generateSceneBreakdown(cleanRequest, story).getOrElse { err ->
                    return@withContext failAt(GeminiFilmPrepEngine.SCREENPLAY_GENERATOR, err)
                }
                val charNames = characterProfiles.map { it.name }
                val generatedScenes = mutableListOf<ScreenplayScene>()
                for (item in breakdown.take(cleanRequest.sceneCount)) {
                    val premise = "${item.slugline} — ${item.summary} (World: ${worldBible.worldName}, Mood: ${item.mood})"
                    val scene = gateway.generateScreenplayScene(
                        request = cleanRequest,
                        sceneNumber = item.sceneNumber,
                        scenePremise = premise,
                        characterNames = charNames
                    ).getOrElse { err ->
                        return@withContext failAt(GeminiFilmPrepEngine.SCREENPLAY_GENERATOR, err)
                    }
                    persistScreenplayScene(scene)
                    generatedScenes.add(scene)
                }
                persistEngineState(
                    projectId = cleanRequest.projectId,
                    engine = GeminiFilmPrepEngine.SCREENPLAY_GENERATOR,
                    prompt = "Opening ${generatedScenes.size} scenes for ${story.movieTitle}",
                    outputLog = generatedScenes.joinToString("\n") { "S${it.sceneNumber}: ${it.intExt} ${it.location} - ${it.timeOfDay}" },
                    status = "Completed"
                )
                _state.value = _state.value.copy(scenes = generatedScenes)
                markStep(
                    GeminiFilmPrepEngine.SCREENPLAY_GENERATOR,
                    PrepStepStatus.COMPLETED,
                    "Saved ${generatedScenes.size} formatted screenplay scenes to Room."
                )

                // ---------------------------------------------------------
                // 5. DIALOGUE GENERATOR (Engine #4)
                // ---------------------------------------------------------
                markStep(GeminiFilmPrepEngine.DIALOGUE_GENERATOR, PrepStepStatus.RUNNING, "Writing multilingual cinematic dialogue (${cleanRequest.language})...")
                val leadCharacter = characterProfiles.firstOrNull()?.name ?: "PROTAGONIST"
                val firstScene = generatedScenes.firstOrNull()
                val dialogueContext = if (firstScene != null) {
                    "Scene ${firstScene.sceneNumber} (${firstScene.intExt} ${firstScene.location} - ${firstScene.timeOfDay}): ${firstScene.actionDescription}"
                } else {
                    story.logline
                }
                val dialogue = gateway.generateDialogue(
                    characterName = leadCharacter,
                    sceneContext = dialogueContext,
                    emotion = firstScene?.emotionalDirection?.ifBlank { "Intense & Dramatic" } ?: "Intense & Dramatic",
                    targetLanguage = cleanRequest.language
                ).getOrElse { err ->
                    return@withContext failAt(GeminiFilmPrepEngine.DIALOGUE_GENERATOR, err)
                }
                persistEngineState(
                    projectId = cleanRequest.projectId,
                    engine = GeminiFilmPrepEngine.DIALOGUE_GENERATOR,
                    prompt = "$leadCharacter (${cleanRequest.language}) in ${firstScene?.sceneTitle ?: story.movieTitle}",
                    outputLog = "HI: ${dialogue.dialogueHindiDevanagari}\nEN: ${dialogue.dialogueEnglishSub}",
                    status = "Completed"
                )
                _state.value = _state.value.copy(featuredDialogue = dialogue)
                markStep(
                    GeminiFilmPrepEngine.DIALOGUE_GENERATOR,
                    PrepStepStatus.COMPLETED,
                    "Generated ${cleanRequest.language} / Hinglish / English / Odia dialogue for $leadCharacter."
                )

                // ---------------------------------------------------------
                // 6. AI FILM DIRECTOR (Engine #1)
                // ---------------------------------------------------------
                markStep(GeminiFilmPrepEngine.AI_FILM_DIRECTOR, PrepStepStatus.RUNNING, "Synthesizing AI Film Director vision & production blueprint...")
                val blueprint = gateway.generateDirectorBlueprint(
                    request = cleanRequest,
                    story = story,
                    worldBible = worldBible,
                    characters = characterProfiles,
                    scenes = generatedScenes,
                    dialogue = dialogue
                ).getOrElse { err ->
                    return@withContext failAt(GeminiFilmPrepEngine.AI_FILM_DIRECTOR, err)
                }
                val productionPlan = gateway.generateProductionPlan(
                    request = cleanRequest,
                    sceneCount = generatedScenes.size
                ).getOrNull()

                persistEngineState(
                    projectId = cleanRequest.projectId,
                    engine = GeminiFilmPrepEngine.AI_FILM_DIRECTOR,
                    prompt = "Master film pre-production direction for ${story.movieTitle}",
                    outputLog = "Vision: ${blueprint.directorialVision}\nCamera: ${blueprint.visualAndCameraLanguage}",
                    status = "Completed"
                )
                _state.value = _state.value.copy(
                    directorBlueprint = blueprint,
                    productionPlan = productionPlan
                )
                markStep(
                    GeminiFilmPrepEngine.AI_FILM_DIRECTOR,
                    PrepStepStatus.COMPLETED,
                    "Director vision, scene notes & pre-production checklist ready."
                )

                val finished = _state.value.copy(
                    isRunning = false,
                    activeEngine = null,
                    progress = 1.0f,
                    summaryMessage = "All 6 Gemini engines prepared '${story.movieTitle}' (${characterProfiles.size} characters, World Bible '${worldBible.worldName}', ${generatedScenes.size} screenplay scenes, multilingual dialogue & Director Blueprint). Cloud video rendering remains optional.",
                    errorMessage = null
                )
                _state.value = finished
                finished
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val active = _state.value.activeEngine ?: GeminiFilmPrepEngine.STORY_INTELLIGENCE
                failAt(active, e)
            }
        }

    private suspend fun persistStory(story: AiStoryIntelligence) {
        database.storyIntelligenceDao().insertOrUpdate(
            StoryIntelligenceEntity(
                projectId = story.projectId,
                movieTitle = story.movieTitle,
                genre = story.genre,
                language = story.language,
                durationMinutes = story.durationMinutes,
                storyConcept = story.storyConcept,
                targetAudience = story.targetAudience,
                visualStyle = story.visualStyle,
                logline = story.logline,
                synopsis = story.synopsis,
                completeStory = story.completeStory,
                beginning = story.beginning,
                middle = story.middle,
                climax = story.climax,
                ending = story.ending,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    private suspend fun persistCharacterDna(character: CharacterDnaProfile) {
        database.characterDnaDao().insertCharacter(
            CharacterDnaEntity(
                projectId = character.projectId,
                characterId = character.characterId,
                name = character.name,
                ageDescription = character.ageDescription,
                facialAppearance = character.facialAppearance,
                hairstyle = character.hairstyle,
                clothing = character.clothing,
                bodyAppearance = character.bodyAppearance,
                personality = character.personality,
                voiceDescription = character.voiceDescription,
                referenceImageUri = character.referenceImageUri,
                consistencyDisclaimer = character.consistencyDisclaimer,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    private suspend fun persistScreenplayScene(scene: ScreenplayScene) {
        val charJson = JSONArray(scene.characterNames).toString()
        val dialoguesJsonArray = JSONArray()
        for (d in scene.dialogues) {
            dialoguesJsonArray.put(
                JSONObject().apply {
                    put("character", d.character)
                    put("dialogueText", d.dialogueText)
                    put("deliveryInstruction", d.deliveryInstruction)
                    put("language", d.language)
                    put("emotionalExpression", d.emotionalExpression)
                }
            )
        }
        database.screenplayDao().insertScene(
            ScreenplaySceneEntity(
                projectId = scene.projectId,
                sceneNumber = scene.sceneNumber,
                id = scene.id,
                sceneTitle = scene.sceneTitle,
                intExt = scene.intExt,
                location = scene.location,
                timeOfDay = scene.timeOfDay,
                characterNamesJson = charJson,
                actionDescription = scene.actionDescription,
                dialoguesJson = dialoguesJsonArray.toString(),
                emotionalDirection = scene.emotionalDirection,
                sceneTransition = scene.sceneTransition,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    private suspend fun persistEngineState(
        projectId: String,
        engine: GeminiFilmPrepEngine,
        prompt: String,
        outputLog: String,
        status: String
    ) {
        val existing = database.engineProjectDao().getEngineStateDirect(projectId, engine.engineNumber)
        database.engineProjectDao().insertOrUpdate(
            EngineProjectStateEntity(
                projectId = projectId,
                engineNumber = engine.engineNumber,
                engineTitle = engine.displayName,
                status = status,
                inputPrompt = prompt.take(500),
                outputLog = outputLog.take(1500),
                progress = if (status == "Completed") 1.0f else 0.0f,
                executionCount = (existing?.executionCount ?: 0) + 1,
                lastUpdatedTimestamp = System.currentTimeMillis(),
                isSyncedToFirestore = false
            )
        )
    }

    private fun markStep(engine: GeminiFilmPrepEngine, status: PrepStepStatus, detail: String) {
        val updatedSteps = _state.value.steps.map { step ->
            if (step.engine == engine) step.copy(status = status, detail = detail) else step
        }
        val completed = updatedSteps.count { it.status == PrepStepStatus.COMPLETED }
        _state.value = _state.value.copy(
            activeEngine = if (status == PrepStepStatus.RUNNING) engine else _state.value.activeEngine,
            steps = updatedSteps,
            progress = completed.toFloat() / GeminiFilmPrepEngine.entries.size.toFloat()
        )
    }

    private fun failAt(engine: GeminiFilmPrepEngine, err: Throwable): GeminiSixEnginePrepState {
        val reason = err.localizedMessage?.takeIf { it.isNotBlank() } ?: "Gemini call failed at ${engine.displayName}."
        val updatedSteps = _state.value.steps.map { step ->
            if (step.engine == engine) {
                step.copy(status = PrepStepStatus.FAILED, detail = reason)
            } else {
                step
            }
        }
        val completed = updatedSteps.count { it.status == PrepStepStatus.COMPLETED }
        val failed = _state.value.copy(
            isRunning = false,
            activeEngine = null,
            steps = updatedSteps,
            progress = completed.toFloat() / GeminiFilmPrepEngine.entries.size.toFloat(),
            errorMessage = "${engine.displayName} failed: $reason ($completed/6 engines completed & saved)."
        )
        _state.value = failed
        return failed
    }
}
