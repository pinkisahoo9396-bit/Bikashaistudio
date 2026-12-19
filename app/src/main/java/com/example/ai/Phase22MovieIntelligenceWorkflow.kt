package com.example.ai

import android.content.Context
import com.example.ai.providers.AndroidNetworkConnectivityChecker
import com.example.ai.providers.NetworkConnectivityChecker
import com.example.data.local.CharacterDnaEntity
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.CreativeAssetApprovalEntity
import com.example.data.local.EngineProjectStateEntity
import com.example.data.local.SceneShotSelectionEntity
import com.example.data.local.ScreenplaySceneEntity
import com.example.data.local.StoryIntelligenceEntity
import com.example.data.local.StoryboardShotEntity
import com.example.data.local.SupremeCharacterProfileEntity
import com.example.data.local.WorldBuildingCodec
import com.example.data.models.AiStoryIntelligence
import com.example.data.models.CharacterDnaProfile
import com.example.data.models.HindiDialogueResult
import com.example.data.models.SceneDialogue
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
import java.util.UUID

/**
 * Typed outcome wrapper for all Phase 22 Gemini-powered movie intelligence operations.
 * Guarantees explicit failure categorization (network, quota 429, auth/App Check 401/403,
 * API_NOT_CONFIGURED, parse error) and never returns fabricated AI data.
 */
sealed class Phase22Outcome<out T> {
    data class Success<T>(val data: T, val message: String) : Phase22Outcome<T>()
    data class Failure(val failure: GeminiFailureInfo) : Phase22Outcome<Nothing>()
}

/**
 * Unified gateway interface for Phase 22 Movie Intelligence engines.
 * Production uses [FirebaseAiLogicPhase22Gateway] (reusing the single verified [CinemaGeminiAiService]).
 * JVM unit tests inject deterministic fakes while clearly distinguishing mocked tests from live runs.
 */
interface Phase22GeminiGateway {
    fun isFirebaseConfigured(): Boolean

    suspend fun generateOriginalConcept(
        genre: String,
        language: String,
        visualStyle: String,
        seedPrompt: String
    ): Result<OriginalMovieConcept>

    suspend fun generateStory(
        projectId: String,
        movieTitle: String,
        genre: String,
        language: String,
        durationMinutes: Int,
        storyConcept: String,
        targetAudience: String,
        visualStyle: String
    ): Result<AiStoryIntelligence>

    suspend fun generateSceneBreakdown(
        movieTitle: String,
        genre: String,
        language: String,
        storyArc: String,
        sceneCount: Int
    ): Result<List<SceneBreakdownItem>>

    suspend fun generateScreenplayScene(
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
    ): Result<ScreenplayScene>

    suspend fun generateDialogue(
        characterName: String,
        sceneContext: String,
        emotion: String,
        targetLanguage: String,
        characterPersonalityAndStyle: String
    ): Result<HindiDialogueResult>

    suspend fun reviseDialogue(
        existingDialogue: HindiDialogueResult,
        revisionInstruction: String,
        targetLanguage: String,
        characterPersonalityAndStyle: String
    ): Result<HindiDialogueResult>

    suspend fun generateWorldBuilding(
        projectContext: WorldBuildingProjectContext
    ): Result<WorldBuildingBible>

    suspend fun generateCharacterProfile(
        projectId: String,
        name: String,
        conceptOrRole: String
    ): Result<CharacterDnaProfile>

    suspend fun analyzeApprovedSceneForDirection(
        scene: ScreenplayScene,
        movieTitle: String,
        genre: String,
        visualStyle: String,
        worldContextSummary: String
    ): Result<DirectorSceneAnalysisProposal>
}

/**
 * Production Phase 22 gateway delegating exclusively to the existing verified
 * [CinemaGeminiAiService] backed by Firebase AI Logic (`Firebase.ai` / `gemini-3.8-flash`).
 * Creates zero duplicate Gemini clients and requires zero third-party API keys.
 */
class FirebaseAiLogicPhase22Gateway(
    private val context: Context,
    private val geminiAiService: CinemaGeminiAiService,
    private val firebaseAppProvider: () -> FirebaseApp? = {
        runCatching { FirebaseApp.getApps(context).firstOrNull() }.getOrNull()
    }
) : Phase22GeminiGateway {

    override fun isFirebaseConfigured(): Boolean = runCatching {
        firebaseAppProvider() != null
    }.getOrDefault(false)

    override suspend fun generateOriginalConcept(
        genre: String,
        language: String,
        visualStyle: String,
        seedPrompt: String
    ): Result<OriginalMovieConcept> = geminiAiService.generateOriginalMovieConcept(
        genre = genre,
        language = language,
        visualStyle = visualStyle,
        seedPrompt = seedPrompt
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
    ): Result<AiStoryIntelligence> = geminiAiService.generateStory(
        projectId = projectId,
        movieTitle = movieTitle,
        genre = genre,
        language = language,
        durationMinutes = durationMinutes,
        storyConcept = storyConcept,
        targetAudience = targetAudience,
        visualStyle = visualStyle
    )

    override suspend fun generateSceneBreakdown(
        movieTitle: String,
        genre: String,
        language: String,
        storyArc: String,
        sceneCount: Int
    ): Result<List<SceneBreakdownItem>> = geminiAiService.generateSceneBreakdown(
        movieTitle = movieTitle,
        genre = genre,
        language = language,
        storyArc = storyArc,
        sceneCount = sceneCount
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
    ): Result<ScreenplayScene> = geminiAiService.generateScreenplayScene(
        projectId = projectId,
        sceneNumber = sceneNumber,
        scenePremise = scenePremise,
        movieTitle = movieTitle,
        genre = genre,
        language = language,
        existingCharacters = existingCharacters,
        worldContextSummary = worldContextSummary,
        previousSceneSummary = previousSceneSummary,
        characterProfilesContext = characterProfilesContext
    )

    override suspend fun generateDialogue(
        characterName: String,
        sceneContext: String,
        emotion: String,
        targetLanguage: String,
        characterPersonalityAndStyle: String
    ): Result<HindiDialogueResult> = geminiAiService.generateHindiCinematicDialogue(
        characterName = characterName,
        sceneContext = sceneContext,
        emotion = emotion,
        targetLanguage = targetLanguage,
        characterPersonalityAndStyle = characterPersonalityAndStyle
    )

    override suspend fun reviseDialogue(
        existingDialogue: HindiDialogueResult,
        revisionInstruction: String,
        targetLanguage: String,
        characterPersonalityAndStyle: String
    ): Result<HindiDialogueResult> = geminiAiService.reviseCinematicDialogue(
        existingDialogue = existingDialogue,
        revisionInstruction = revisionInstruction,
        targetLanguage = targetLanguage,
        characterPersonalityAndStyle = characterPersonalityAndStyle
    )

    override suspend fun generateWorldBuilding(
        projectContext: WorldBuildingProjectContext
    ): Result<WorldBuildingBible> = geminiAiService.generateWorldBuildingLore(
        projectContext = projectContext
    )

    override suspend fun generateCharacterProfile(
        projectId: String,
        name: String,
        conceptOrRole: String
    ): Result<CharacterDnaProfile> = geminiAiService.generateCharacterDna(
        projectId = projectId,
        name = name,
        conceptOrRole = conceptOrRole,
        referenceBitmap = null
    )

    override suspend fun analyzeApprovedSceneForDirection(
        scene: ScreenplayScene,
        movieTitle: String,
        genre: String,
        visualStyle: String,
        worldContextSummary: String
    ): Result<DirectorSceneAnalysisProposal> = geminiAiService.analyzeApprovedSceneForDirection(
        scene = scene,
        movieTitle = movieTitle,
        genre = genre,
        visualStyle = visualStyle,
        worldContextSummary = worldContextSummary
    )
}

/**
 * Phase 22 Movie Intelligence Workflow coordinator connecting the verified Firebase AI Logic
 * Gemini service to the real end-to-end movie creation pipeline:
 *
 * 1. Story Intelligence (Hindi / English / Odia original concepts, loglines, synopsis, 3-act arcs & approval).
 * 2. Screenplay Generator (approved-story conversion with scene-to-scene & world continuity, individual editing/regeneration, scene approval).
 * 3. Dialogue Generator (character-grounded Hindi / English / Odia dialogue & interactive revision).
 * 4. World Building (locations, environment, geography, culture, history persisted in Room & injected across scenes).
 * 5. Character Intelligence (structured age, appearance, personality, speaking style, relationships, backstory persisted in Room & linked to scenes).
 * 6. AI Film Director (analyzes approved scenes for camera angles, shot types, lighting, atmosphere, direction & shot plans; applies ONLY after user approval).
 */
class Phase22MovieIntelligenceWorkflow(
    private val context: Context,
    private val database: CinemaAppDatabase,
    private val gateway: Phase22GeminiGateway,
    private val connectivityChecker: NetworkConnectivityChecker = AndroidNetworkConnectivityChecker(context)
) {
    private val _pendingDirectorProposal = MutableStateFlow<DirectorSceneAnalysisProposal?>(null)
    val pendingDirectorProposal: StateFlow<DirectorSceneAnalysisProposal?> = _pendingDirectorProposal.asStateFlow()

    // =========================================================================
    // TASK 1 – STORY INTELLIGENCE
    // =========================================================================

    suspend fun brainstormOriginalConcept(
        genre: String,
        language: String,
        visualStyle: String,
        seedPrompt: String = ""
    ): Phase22Outcome<OriginalMovieConcept> = withContext(Dispatchers.IO) {
        val guard = preflightGeminiCheck()
        if (guard != null) return@withContext Phase22Outcome.Failure(guard)

        val normalizedLang = normalizeSupportedLanguage(language)
        runGeminiCall {
            gateway.generateOriginalConcept(
                genre = genre.ifBlank { "Cinematic Drama" },
                language = normalizedLang,
                visualStyle = visualStyle.ifBlank { "Cinematic Realism" },
                seedPrompt = seedPrompt.trim()
            )
        }.let { outcome ->
            when (outcome) {
                is Phase22Outcome.Success -> Phase22Outcome.Success(
                    data = outcome.data,
                    message = "Original $normalizedLang movie concept '${outcome.data.title}' generated by Gemini."
                )
                is Phase22Outcome.Failure -> outcome
            }
        }
    }

    suspend fun generateAndSaveStory(
        projectId: String,
        movieTitle: String,
        genre: String,
        language: String,
        durationMinutes: Int,
        storyConcept: String,
        targetAudience: String,
        visualStyle: String
    ): Phase22Outcome<AiStoryIntelligence> = withContext(Dispatchers.IO) {
        val cleanConcept = storyConcept.trim()
        if (cleanConcept.isEmpty()) {
            return@withContext validationFailure("Please enter a story concept or premise first.")
        }
        val guard = preflightGeminiCheck()
        if (guard != null) return@withContext Phase22Outcome.Failure(guard)

        val normalizedLang = normalizeSupportedLanguage(language)
        val outcome = runGeminiCall {
            gateway.generateStory(
                projectId = projectId,
                movieTitle = movieTitle.trim().ifBlank { "Untitled Film" },
                genre = genre.ifBlank { "Cinematic Drama" },
                language = normalizedLang,
                durationMinutes = durationMinutes.coerceIn(2, 180),
                storyConcept = cleanConcept,
                targetAudience = targetAudience.ifBlank { "General Theatrical" },
                visualStyle = visualStyle.ifBlank { "Cinematic Realism" }
            )
        }

        if (outcome is Phase22Outcome.Success) {
            val story = outcome.data
            database.storyIntelligenceDao().insertOrUpdate(
                StoryIntelligenceEntity(
                    projectId = projectId,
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
            // Fresh story requires explicit filmmaker approval before converting to screenplay
            setStoryApproved(projectId, approved = false)
            recordEngineState(
                projectId = projectId,
                engineNumber = 2,
                engineTitle = "Story Intelligence",
                prompt = cleanConcept,
                outputLog = "Title: ${story.movieTitle} ($normalizedLang)\nLogline: ${story.logline}",
                status = "Completed"
            )
            return@withContext Phase22Outcome.Success(
                data = story,
                message = "Saved $normalizedLang story '${story.movieTitle}' to project. Approve the story to unlock Screenplay conversion."
            )
        }
        outcome
    }

    suspend fun setStoryApproved(projectId: String, approved: Boolean) = withContext(Dispatchers.IO) {
        val status = if (approved) APPROVAL_APPROVED else APPROVAL_DRAFT
        database.creativeApprovalDao().upsertApproval(
            CreativeAssetApprovalEntity(
                projectId = projectId,
                assetCategory = CATEGORY_STORY,
                assetKey = KEY_PRIMARY_STORY,
                approvalStatus = status,
                isLocked = approved,
                notes = if (approved) "Approved by filmmaker for screenplay conversion" else "Draft story pending approval",
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun isStoryApproved(projectId: String): Boolean = withContext(Dispatchers.IO) {
        database.creativeApprovalDao()
            .getApproval(projectId, CATEGORY_STORY, KEY_PRIMARY_STORY)
            ?.approvalStatus == APPROVAL_APPROVED
    }

    // =========================================================================
    // TASK 2 – SCREENPLAY GENERATOR (APPROVED STORY -> CONTINUOUS SCENES)
    // =========================================================================

    suspend fun convertApprovedStoryToScreenplay(
        projectId: String,
        sceneCount: Int = 3
    ): Phase22Outcome<List<ScreenplayScene>> = withContext(Dispatchers.IO) {
        val storyEntity = database.storyIntelligenceDao().getStory(projectId)
            ?: return@withContext validationFailure(
                "No saved story found for this project. Generate and save a story in Story Intelligence first."
            )

        if (!isStoryApproved(projectId)) {
            return@withContext validationFailure(
                "Story approval required: Approve '${storyEntity.movieTitle}' in Story Intelligence before converting it into a screenplay."
            )
        }

        val guard = preflightGeminiCheck()
        if (guard != null) return@withContext Phase22Outcome.Failure(guard)

        val safeCount = sceneCount.coerceIn(1, 6)
        val breakdownOutcome = runGeminiCall {
            gateway.generateSceneBreakdown(
                movieTitle = storyEntity.movieTitle,
                genre = storyEntity.genre,
                language = storyEntity.language,
                storyArc = buildString {
                    appendLine("Logline: ${storyEntity.logline}")
                    appendLine("Beginning: ${storyEntity.beginning}")
                    appendLine("Middle: ${storyEntity.middle}")
                    appendLine("Climax: ${storyEntity.climax}")
                    appendLine("Ending: ${storyEntity.ending}")
                    appendLine("Complete Story: ${storyEntity.completeStory}")
                },
                sceneCount = safeCount
            )
        }

        val breakdown = when (breakdownOutcome) {
            is Phase22Outcome.Success -> breakdownOutcome.data
            is Phase22Outcome.Failure -> return@withContext breakdownOutcome
        }

        val worldSummary = buildConsistentWorldContextSummary(projectId)
        val profiles = loadProjectCharacterProfiles(projectId)
        val existingCharNames = profiles.map { it.name }
        val characterContext = buildCharacterContextSummary(profiles)

        val generatedScenes = mutableListOf<ScreenplayScene>()
        var previousSummary = ""

        for ((index, beat) in breakdown.take(safeCount).withIndex()) {
            val sceneNum = index + 1
            val sceneCharacters = (beat.characters + existingCharNames).distinct()
            val premise = buildString {
                append("${beat.slugline} — ${beat.summary}")
                if (beat.mood.isNotBlank()) append(" [Mood: ${beat.mood}]")
            }
            val sceneOutcome = runGeminiCall {
                gateway.generateScreenplayScene(
                    projectId = projectId,
                    sceneNumber = sceneNum,
                    scenePremise = premise,
                    movieTitle = storyEntity.movieTitle,
                    genre = storyEntity.genre,
                    language = storyEntity.language,
                    existingCharacters = sceneCharacters,
                    worldContextSummary = worldSummary,
                    previousSceneSummary = previousSummary,
                    characterProfilesContext = characterContext
                )
            }

            when (sceneOutcome) {
                is Phase22Outcome.Failure -> return@withContext sceneOutcome
                is Phase22Outcome.Success -> {
                    val scene = sceneOutcome.data.copy(projectId = projectId, sceneNumber = sceneNum)
                    persistScreenplayScene(scene)
                    setSceneApproved(projectId, sceneNum, approved = false)
                    generatedScenes.add(scene)
                    previousSummary = "Scene $sceneNum (${scene.intExt} ${scene.location} - ${scene.timeOfDay}): ${scene.sceneTitle}. ${scene.actionDescription.take(220)}"
                }
            }
        }

        recordEngineState(
            projectId = projectId,
            engineNumber = 3,
            engineTitle = "Screenplay Generator",
            prompt = "Convert approved story '${storyEntity.movieTitle}' into ${generatedScenes.size} continuous scenes",
            outputLog = generatedScenes.joinToString("\n") {
                "S${it.sceneNumber}: ${it.intExt} ${it.location} - ${it.timeOfDay} (${it.sceneTitle})"
            },
            status = "Completed"
        )

        Phase22Outcome.Success(
            data = generatedScenes,
            message = "Generated ${generatedScenes.size} continuous screenplay scenes from approved story '${storyEntity.movieTitle}'."
        )
    }

    suspend fun regenerateIndividualScene(
        projectId: String,
        sceneNumber: Int,
        customInstruction: String = ""
    ): Phase22Outcome<ScreenplayScene> = withContext(Dispatchers.IO) {
        val guard = preflightGeminiCheck()
        if (guard != null) return@withContext Phase22Outcome.Failure(guard)

        val storyEntity = database.storyIntelligenceDao().getStory(projectId)
        val allScenes = database.screenplayDao().getScenesDirect(projectId).map { entityToScreenplayScene(it) }
        val existingScene = allScenes.firstOrNull { it.sceneNumber == sceneNumber }
        val previousScene = allScenes.lastOrNull { it.sceneNumber < sceneNumber }

        val movieTitle = storyEntity?.movieTitle ?: "Untitled Film"
        val genre = storyEntity?.genre ?: "Cinematic Drama"
        val language = storyEntity?.language ?: "Hindi"
        val worldSummary = buildConsistentWorldContextSummary(projectId)
        val profiles = loadProjectCharacterProfiles(projectId)
        val characterContext = buildCharacterContextSummary(profiles)
        val charNames = ((existingScene?.characterNames ?: emptyList()) + profiles.map { it.name }).distinct()

        val previousSummary = previousScene?.let {
            "Scene ${it.sceneNumber} (${it.intExt} ${it.location} - ${it.timeOfDay}): ${it.sceneTitle}. ${it.actionDescription.take(220)}"
        }.orEmpty()

        val premise = buildString {
            if (existingScene != null) {
                append("Regenerate Scene $sceneNumber (${existingScene.intExt} ${existingScene.location} - ${existingScene.timeOfDay}, '${existingScene.sceneTitle}'): ${existingScene.actionDescription.take(200)}")
            } else {
                append("Write Scene $sceneNumber for '$movieTitle'")
            }
            if (customInstruction.isNotBlank()) {
                append(" | Filmmaker revision instruction: ${customInstruction.trim()}")
            }
        }

        val outcome = runGeminiCall {
            gateway.generateScreenplayScene(
                projectId = projectId,
                sceneNumber = sceneNumber,
                scenePremise = premise,
                movieTitle = movieTitle,
                genre = genre,
                language = language,
                existingCharacters = charNames,
                worldContextSummary = worldSummary,
                previousSceneSummary = previousSummary,
                characterProfilesContext = characterContext
            )
        }

        if (outcome is Phase22Outcome.Success) {
            val updated = outcome.data.copy(
                id = existingScene?.id ?: outcome.data.id,
                projectId = projectId,
                sceneNumber = sceneNumber
            )
            persistScreenplayScene(updated)
            // Regenerated scene needs fresh approval before AI Film Director applies changes
            setSceneApproved(projectId, sceneNumber, approved = false)
            recordEngineState(
                projectId = projectId,
                engineNumber = 3,
                engineTitle = "Screenplay Generator",
                prompt = "Regenerate Scene $sceneNumber: ${customInstruction.ifBlank { updated.sceneTitle }}",
                outputLog = "Updated S$sceneNumber: ${updated.intExt} ${updated.location} - ${updated.timeOfDay}",
                status = "Completed"
            )
            return@withContext Phase22Outcome.Success(
                data = updated,
                message = "Scene $sceneNumber regenerated with full story & world continuity."
            )
        }
        outcome
    }

    suspend fun updateEditedScene(scene: ScreenplayScene) = withContext(Dispatchers.IO) {
        persistScreenplayScene(scene)
    }

    suspend fun setSceneApproved(projectId: String, sceneNumber: Int, approved: Boolean) =
        withContext(Dispatchers.IO) {
            database.creativeApprovalDao().upsertApproval(
                CreativeAssetApprovalEntity(
                    projectId = projectId,
                    assetCategory = CATEGORY_SCREENPLAY_SCENE,
                    assetKey = sceneApprovalKey(sceneNumber),
                    approvalStatus = if (approved) APPROVAL_APPROVED else APPROVAL_DRAFT,
                    isLocked = approved,
                    notes = if (approved) "Approved for AI Film Director shot analysis" else "Draft scene",
                    updatedAt = System.currentTimeMillis()
                )
            )
        }

    suspend fun getApprovedSceneNumbers(projectId: String): Set<Int> = withContext(Dispatchers.IO) {
        database.creativeApprovalDao()
            .getForProject(projectId)
            .filter { it.assetCategory == CATEGORY_SCREENPLAY_SCENE && it.approvalStatus == APPROVAL_APPROVED }
            .mapNotNull { it.assetKey.removePrefix("SCENE_").toIntOrNull() }
            .toSet()
    }

    // =========================================================================
    // TASK 3 – DIALOGUE GENERATOR (CHARACTER VOICE + HINDI/ENGLISH/ODIA + REVISION)
    // =========================================================================

    suspend fun generateCharacterDialogue(
        projectId: String,
        characterName: String,
        sceneContext: String,
        emotion: String,
        targetLanguage: String
    ): Phase22Outcome<HindiDialogueResult> = withContext(Dispatchers.IO) {
        val cleanName = characterName.trim()
        val cleanContext = sceneContext.trim()
        if (cleanName.isEmpty() || cleanContext.isEmpty()) {
            return@withContext validationFailure("Character name and scene context are required to generate dialogue.")
        }
        val guard = preflightGeminiCheck()
        if (guard != null) return@withContext Phase22Outcome.Failure(guard)

        val normalizedLang = normalizeSupportedLanguage(targetLanguage)
        val characterVoiceBrief = resolveCharacterVoiceBrief(projectId, cleanName)

        val outcome = runGeminiCall {
            gateway.generateDialogue(
                characterName = cleanName,
                sceneContext = cleanContext,
                emotion = emotion.ifBlank { "Dramatic" },
                targetLanguage = normalizedLang,
                characterPersonalityAndStyle = characterVoiceBrief
            )
        }

        if (outcome is Phase22Outcome.Success) {
            recordEngineState(
                projectId = projectId,
                engineNumber = 4,
                engineTitle = "Dialogue Generator",
                prompt = "$cleanName ($normalizedLang | $emotion): ${cleanContext.take(180)}",
                outputLog = "HI: ${outcome.data.dialogueHindiDevanagari}\nEN: ${outcome.data.dialogueEnglishSub}\nOD: ${outcome.data.dialogueOdia}",
                status = "Completed"
            )
            return@withContext Phase22Outcome.Success(
                data = outcome.data,
                message = "Generated $normalizedLang dialogue for $cleanName preserving character voice."
            )
        }
        outcome
    }

    suspend fun reviseCurrentDialogue(
        projectId: String,
        existingDialogue: HindiDialogueResult,
        revisionInstruction: String,
        targetLanguage: String
    ): Phase22Outcome<HindiDialogueResult> = withContext(Dispatchers.IO) {
        val cleanRevision = revisionInstruction.trim()
        if (cleanRevision.isEmpty()) {
            return@withContext validationFailure("Enter a revision instruction (e.g. 'make it sharper and more restrained').")
        }
        val guard = preflightGeminiCheck()
        if (guard != null) return@withContext Phase22Outcome.Failure(guard)

        val normalizedLang = normalizeSupportedLanguage(targetLanguage)
        val characterVoiceBrief = resolveCharacterVoiceBrief(projectId, existingDialogue.characterName)

        val outcome = runGeminiCall {
            gateway.reviseDialogue(
                existingDialogue = existingDialogue,
                revisionInstruction = cleanRevision,
                targetLanguage = normalizedLang,
                characterPersonalityAndStyle = characterVoiceBrief
            )
        }

        if (outcome is Phase22Outcome.Success) {
            recordEngineState(
                projectId = projectId,
                engineNumber = 4,
                engineTitle = "Dialogue Generator",
                prompt = "Revise ${existingDialogue.characterName} ($normalizedLang): $cleanRevision",
                outputLog = "Revised HI: ${outcome.data.dialogueHindiDevanagari}\nRevised EN: ${outcome.data.dialogueEnglishSub}\nRevised OD: ${outcome.data.dialogueOdia}",
                status = "Completed"
            )
            return@withContext Phase22Outcome.Success(
                data = outcome.data,
                message = "Revised $normalizedLang dialogue for ${existingDialogue.characterName}."
            )
        }
        outcome
    }

    // =========================================================================
    // TASK 4 – WORLD BUILDING (ROOM PERSISTENCE + CROSS-SCENE CONSISTENCY)
    // =========================================================================

    suspend fun generateAndSaveWorldBuilding(
        projectId: String,
        locationPrompt: String,
        atmosphere: String = "Naturalistic"
    ): Phase22Outcome<WorldBuildingBible> = withContext(Dispatchers.IO) {
        val cleanPrompt = locationPrompt.trim()
        if (cleanPrompt.isEmpty()) {
            return@withContext validationFailure("Enter a location or world setting prompt first.")
        }
        val guard = preflightGeminiCheck()
        if (guard != null) return@withContext Phase22Outcome.Failure(guard)

        val story = database.storyIntelligenceDao().getStory(projectId)
        val characters = loadProjectCharacterProfiles(projectId)
        val scenes = database.screenplayDao().getScenesDirect(projectId)

        val worldContext = WorldBuildingProjectContext(
            projectId = projectId,
            movieTitle = story?.movieTitle ?: "Untitled Film",
            genre = story?.genre ?: "Cinematic Drama",
            language = story?.language ?: "Hindi",
            visualStyle = story?.visualStyle ?: "Cinematic Realism",
            logline = story?.logline.orEmpty(),
            synopsis = story?.synopsis.orEmpty(),
            storyArcSummary = if (story != null) "${story.beginning} -> ${story.middle} -> ${story.climax}" else "",
            characters = characters.map { "${it.name} (${it.ageDescription}): ${it.personality}" },
            sceneSummaries = scenes.map { "S${it.sceneNumber} ${it.intExt} ${it.location} - ${it.timeOfDay}: ${it.sceneTitle}" },
            locationPrompt = cleanPrompt,
            atmosphere = atmosphere.ifBlank { "Naturalistic" }
        )

        val outcome = runGeminiCall { gateway.generateWorldBuilding(worldContext) }
        if (outcome is Phase22Outcome.Success) {
            val bible = outcome.data.copy(projectId = projectId)
            val existing = database.worldBuildingDao().getByProjectId(projectId)
            database.worldBuildingDao().upsert(
                WorldBuildingCodec.toEntity(
                    bible = bible,
                    status = "Completed",
                    existingCreatedAt = existing?.createdAt
                )
            )
            recordEngineState(
                projectId = projectId,
                engineNumber = 7,
                engineTitle = "World Building",
                prompt = cleanPrompt,
                outputLog = "World: ${bible.worldName} | Locations: ${bible.importantLocations.size}",
                status = "Completed"
            )
            return@withContext Phase22Outcome.Success(
                data = bible,
                message = "World Bible '${bible.worldName}' saved to Room and linked across scenes."
            )
        }
        outcome
    }

    suspend fun getSavedWorldBuilding(projectId: String): WorldBuildingBible? = withContext(Dispatchers.IO) {
        database.worldBuildingDao().getByProjectId(projectId)?.let { WorldBuildingCodec.toBible(it) }
    }

    suspend fun buildConsistentWorldContextSummary(projectId: String): String = withContext(Dispatchers.IO) {
        val bible = getSavedWorldBuilding(projectId) ?: return@withContext ""
        buildString {
            append("World '${bible.worldName}'")
            val geo = bible.geographyAndClimate.ifBlank { bible.eraAndGeography }
            if (geo.isNotBlank()) append(" | Geography: $geo")
            if (bible.historicalBackground.isNotBlank()) append(" | History: ${bible.historicalBackground.take(180)}")
            if (bible.culturalDetails.isNotBlank()) append(" | Culture: ${bible.culturalDetails.take(180)}")
            val locs = bible.importantLocations.ifEmpty { bible.keyLocations }
            if (locs.isNotEmpty()) append(" | Key Locations: ${locs.take(5).joinToString(", ")}")
            if (bible.lightingAndAtmosphere.isNotBlank()) append(" | Atmosphere: ${bible.lightingAndAtmosphere.take(160)}")
            if (bible.visualConsistencyInstructions.isNotBlank()) append(" | Continuity: ${bible.visualConsistencyInstructions.take(180)}")
        }
    }

    // =========================================================================
    // TASK 5 – CHARACTER INTELLIGENCE (FULL PROFILE + SCENE LINKS IN ROOM)
    // =========================================================================

    suspend fun generateAndPersistCharacterProfile(
        projectId: String,
        name: String,
        conceptOrRole: String
    ): Phase22Outcome<CharacterDnaProfile> = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        val cleanConcept = conceptOrRole.trim()
        if (cleanName.isEmpty() || cleanConcept.isEmpty()) {
            return@withContext validationFailure("Character name and role/concept are required.")
        }
        val guard = preflightGeminiCheck()
        if (guard != null) return@withContext Phase22Outcome.Failure(guard)

        val outcome = runGeminiCall {
            gateway.generateCharacterProfile(
                projectId = projectId,
                name = cleanName,
                conceptOrRole = cleanConcept
            )
        }

        if (outcome is Phase22Outcome.Success) {
            val profile = outcome.data.copy(projectId = projectId)
            persistCharacterProfileToRoom(profile, roleHint = cleanConcept)
            recordEngineState(
                projectId = projectId,
                engineNumber = 5,
                engineTitle = "Character Intelligence",
                prompt = "$cleanName — $cleanConcept",
                outputLog = "${profile.name} (${profile.ageDescription}): ${profile.personality} | Backstory: ${profile.backstory.take(140)}",
                status = "Completed"
            )
            return@withContext Phase22Outcome.Success(
                data = profile,
                message = "Saved structured character profile for '${profile.name}' to Room."
            )
        }
        outcome
    }

    suspend fun saveManualCharacterProfile(
        profile: CharacterDnaProfile,
        roleHint: String = "Cast Character"
    ): CharacterDnaProfile = withContext(Dispatchers.IO) {
        persistCharacterProfileToRoom(profile, roleHint = roleHint)
        profile
    }

    suspend fun loadProjectCharacterProfiles(projectId: String): List<CharacterDnaProfile> =
        withContext(Dispatchers.IO) {
            val dnaList = database.characterDnaDao().getCharactersDirect(projectId)
            val supremeById = database.supremeCharacterProfileDao().getProfiles(projectId)
                .associateBy { it.characterId }
            val scenes = database.screenplayDao().getScenesDirect(projectId)
                .map { entityToScreenplayScene(it) }

            val mergedById = linkedMapOf<String, CharacterDnaProfile>()

            for (entity in dnaList) {
                val supreme = supremeById[entity.characterId]
                val linkedScenes = scenes.filter { scene ->
                    scene.characterNames.any { it.equals(entity.name, ignoreCase = true) }
                }.map { it.sceneNumber }.sorted()

                mergedById[entity.characterId] = CharacterDnaProfile(
                    characterId = entity.characterId,
                    projectId = entity.projectId,
                    name = entity.name,
                    ageDescription = entity.ageDescription.ifBlank { supreme?.ageAppearance.orEmpty() },
                    facialAppearance = entity.facialAppearance.ifBlank { supreme?.faceDescription.orEmpty() },
                    hairstyle = entity.hairstyle.ifBlank { supreme?.hairStyle.orEmpty() },
                    clothing = entity.clothing.ifBlank { supreme?.clothing.orEmpty() },
                    bodyAppearance = entity.bodyAppearance.ifBlank { supreme?.bodyProportions.orEmpty() },
                    personality = entity.personality.ifBlank { supreme?.personality.orEmpty() },
                    voiceDescription = entity.voiceDescription.ifBlank { supreme?.voiceDescription.orEmpty() },
                    referenceImageUri = entity.referenceImageUri,
                    consistencyDisclaimer = entity.consistencyDisclaimer,
                    relationships = supreme?.relationshipsSummary.orEmpty(),
                    backstory = supreme?.biography.orEmpty(),
                    speakingStyle = supreme?.dialogueStyle.orEmpty(),
                    connectedSceneNumbers = linkedScenes
                )
            }

            // Include any profiles stored only in SupremeCharacterProfileEntity
            for (supreme in supremeById.values) {
                if (supreme.characterId !in mergedById) {
                    val linkedScenes = scenes.filter { scene ->
                        scene.characterNames.any { it.equals(supreme.characterName, ignoreCase = true) }
                    }.map { it.sceneNumber }.sorted()

                    mergedById[supreme.characterId] = CharacterDnaProfile(
                        characterId = supreme.characterId,
                        projectId = supreme.projectId,
                        name = supreme.characterName,
                        ageDescription = supreme.ageAppearance,
                        facialAppearance = supreme.faceDescription,
                        hairstyle = supreme.hairStyle,
                        clothing = supreme.clothing,
                        bodyAppearance = supreme.bodyProportions,
                        personality = supreme.personality,
                        voiceDescription = supreme.voiceDescription,
                        relationships = supreme.relationshipsSummary,
                        backstory = supreme.biography,
                        speakingStyle = supreme.dialogueStyle,
                        connectedSceneNumbers = linkedScenes
                    )
                }
            }

            mergedById.values.sortedBy { it.name.lowercase() }
        }

    suspend fun linkCharacterToScene(
        projectId: String,
        characterName: String,
        sceneNumber: Int
    ): Phase22Outcome<ScreenplayScene> = withContext(Dispatchers.IO) {
        val cleanName = characterName.trim()
        val scenes = database.screenplayDao().getScenesDirect(projectId)
        val targetEntity = scenes.firstOrNull { it.sceneNumber == sceneNumber }
            ?: return@withContext validationFailure("Scene $sceneNumber was not found in this project.")

        val scene = entityToScreenplayScene(targetEntity)
        val updatedChars = if (scene.characterNames.any { it.equals(cleanName, ignoreCase = true) }) {
            scene.characterNames
        } else {
            scene.characterNames + cleanName
        }
        val updatedScene = scene.copy(characterNames = updatedChars)
        persistScreenplayScene(updatedScene)

        Phase22Outcome.Success(
            data = updatedScene,
            message = "Linked character '$cleanName' to Scene $sceneNumber (${updatedScene.sceneTitle})."
        )
    }

    // =========================================================================
    // TASK 6 – AI FILM DIRECTOR (ANALYZE APPROVED SCENE + EXPLICIT APPROVAL GATE)
    // =========================================================================

    /**
     * Analyzes an APPROVED screenplay scene via Gemini and stages a pending
     * [DirectorSceneAnalysisProposal]. Does NOT mutate Room storyboard or screenplay tables
     * until the filmmaker explicitly calls [approveAndApplyDirectorProposal].
     */
    suspend fun analyzeApprovedSceneForDirection(
        projectId: String,
        sceneNumber: Int
    ): Phase22Outcome<DirectorSceneAnalysisProposal> = withContext(Dispatchers.IO) {
        val sceneEntity = database.screenplayDao().getScenesDirect(projectId)
            .firstOrNull { it.sceneNumber == sceneNumber }
            ?: return@withContext validationFailure("Scene $sceneNumber does not exist in this project.")

        val approvedScenes = getApprovedSceneNumbers(projectId)
        if (sceneNumber !in approvedScenes) {
            return@withContext validationFailure(
                "Scene approval required: Approve Scene $sceneNumber in Screenplay Editor before running AI Film Director analysis."
            )
        }

        val guard = preflightGeminiCheck()
        if (guard != null) return@withContext Phase22Outcome.Failure(guard)

        val scene = entityToScreenplayScene(sceneEntity)
        val story = database.storyIntelligenceDao().getStory(projectId)
        val worldSummary = buildConsistentWorldContextSummary(projectId)

        val outcome = runGeminiCall {
            gateway.analyzeApprovedSceneForDirection(
                scene = scene,
                movieTitle = story?.movieTitle ?: "Untitled Film",
                genre = story?.genre ?: "Cinematic Drama",
                visualStyle = story?.visualStyle ?: "Cinematic Realism",
                worldContextSummary = worldSummary
            )
        }

        if (outcome is Phase22Outcome.Success) {
            val pending = outcome.data.copy(
                projectId = projectId,
                sceneNumber = sceneNumber,
                sceneTitle = scene.sceneTitle,
                isApprovedAndApplied = false
            )
            _pendingDirectorProposal.value = pending
            return@withContext Phase22Outcome.Success(
                data = pending,
                message = "AI Film Director analyzed approved Scene $sceneNumber (${pending.cinematicShotPlan.size} shots). Review and approve before applying changes."
            )
        }
        outcome
    }

    /**
     * Applies the staged [DirectorSceneAnalysisProposal] to Room ONLY after explicit user approval.
     * Persists storyboard shots, shot selections, scene emotional/camera direction notes, and approval record.
     */
    suspend fun approveAndApplyDirectorProposal(): Phase22Outcome<DirectorSceneAnalysisProposal> =
        withContext(Dispatchers.IO) {
            val proposal = _pendingDirectorProposal.value
                ?: return@withContext validationFailure("No pending AI Film Director proposal to approve.")

            val sceneEntity = database.screenplayDao().getScenesDirect(proposal.projectId)
                .firstOrNull { it.sceneNumber == proposal.sceneNumber }
                ?: return@withContext validationFailure("Scene ${proposal.sceneNumber} no longer exists in this project.")

            val scene = entityToScreenplayScene(sceneEntity)
            val now = System.currentTimeMillis()

            // 1. Persist cinematic shot plan to StoryboardDao
            val storyboardEntities = proposal.cinematicShotPlan.map { shot ->
                StoryboardShotEntity(
                    projectId = proposal.projectId,
                    sceneNumber = proposal.sceneNumber,
                    shotNumber = shot.shotNumber,
                    id = "dir_${proposal.projectId}_s${proposal.sceneNumber}_sh${shot.shotNumber}",
                    visualDescription = "${shot.shotType}: ${shot.visualDescription}",
                    characterPositioning = shot.directorNote,
                    cameraAngle = shot.cameraAngle,
                    cameraMovement = shot.cameraMovement,
                    lighting = shot.lighting,
                    environment = "${scene.intExt} ${scene.location} - ${scene.timeOfDay} | ${proposal.atmosphereAndColorTone}",
                    imageGenerationPrompt = "",
                    videoGenerationPrompt = "",
                    updatedAt = now
                )
            }
            database.storyboardDao().insertAll(storyboardEntities)

            // 2. Persist structured shot selections for Phase 10 Director Console continuity
            val shotSelectionEntities = proposal.cinematicShotPlan.map { shot ->
                SceneShotSelectionEntity(
                    projectId = proposal.projectId,
                    sceneNumber = proposal.sceneNumber,
                    shotNumber = shot.shotNumber,
                    shotType = shot.shotType,
                    lensSpec = shot.cameraAngle,
                    cameraMovement = shot.cameraMovement,
                    lightingNotes = shot.lighting,
                    dramaticJustification = shot.directorNote,
                    pacingSeconds = 5,
                    emotionalBeat = scene.emotionalDirection,
                    visualContinuityNote = proposal.atmosphereAndColorTone,
                    isApproved = true,
                    isLocked = true,
                    updatedAt = now
                )
            }
            database.sceneShotSelectionDao().upsertAll(shotSelectionEntities)

            // 3. Append approved directorial notes onto the screenplay scene
            val appliedDirectionNote = buildString {
                if (scene.emotionalDirection.isNotBlank()) {
                    append(scene.emotionalDirection.substringBefore(" | [Director Approved]").trim())
                    append(" | ")
                }
                append("[Director Approved] ")
                append(proposal.sceneDirectionNotes.take(260))
                append(" | Lighting: ${proposal.lightingDirection.take(120)}")
                append(" | Atmosphere: ${proposal.atmosphereAndColorTone.take(120)}")
            }
            persistScreenplayScene(scene.copy(emotionalDirection = appliedDirectionNote))

            // 4. Record explicit filmmaker approval in Room
            database.creativeApprovalDao().upsertApproval(
                CreativeAssetApprovalEntity(
                    projectId = proposal.projectId,
                    assetCategory = CATEGORY_DIRECTOR_PLAN,
                    assetKey = sceneApprovalKey(proposal.sceneNumber),
                    approvalStatus = APPROVAL_APPROVED,
                    isLocked = true,
                    notes = "Approved ${proposal.cinematicShotPlan.size}-shot cinematic plan for Scene ${proposal.sceneNumber}",
                    updatedAt = now
                )
            )

            // 5. Record Engine #1 execution state
            recordEngineState(
                projectId = proposal.projectId,
                engineNumber = 1,
                engineTitle = "AI Film Director",
                prompt = "Approved Scene ${proposal.sceneNumber} (${proposal.sceneTitle})",
                outputLog = "Applied ${proposal.cinematicShotPlan.size} shots | Angles: ${proposal.suggestedCameraAngles.joinToString(", ")} | Lighting: ${proposal.lightingDirection}",
                status = "Completed"
            )

            val applied = proposal.copy(isApprovedAndApplied = true)
            _pendingDirectorProposal.value = applied
            Phase22Outcome.Success(
                data = applied,
                message = "Approved & applied ${applied.cinematicShotPlan.size} cinematic shots and lighting/direction notes to Scene ${applied.sceneNumber}."
            )
        }

    /**
     * Discards the pending director proposal without writing anything to Room.
     */
    fun rejectDirectorProposal() {
        _pendingDirectorProposal.value = null
    }

    // =========================================================================
    // INTERNAL HELPERS & FAILURE CLASSIFICATION (TASK 7)
    // =========================================================================

    private fun preflightGeminiCheck(): GeminiFailureInfo? {
        if (!gateway.isFirebaseConfigured()) {
            return GeminiFailureInfo(
                category = GeminiFailureCategory.API_NOT_CONFIGURED,
                userMessage = "API NOT CONFIGURED: Firebase AI Logic (Gemini) is not initialized in this environment. No simulated AI output was created.",
                technicalDetail = "FirebaseApp.getApps(context) is empty."
            )
        }
        if (!connectivityChecker.isNetworkAvailable()) {
            return GeminiFailureInfo(
                category = GeminiFailureCategory.NETWORK,
                userMessage = "Device is offline. Connect to the internet to run Gemini AI intelligence, or continue editing locally.",
                technicalDetail = "NetworkConnectivityChecker reported no active network."
            )
        }
        return null
    }

    private suspend fun <T> runGeminiCall(block: suspend () -> Result<T>): Phase22Outcome<T> {
        return try {
            val result = block()
            result.fold(
                onSuccess = { Phase22Outcome.Success(it, "Completed via Gemini Firebase AI Logic.") },
                onFailure = { err -> Phase22Outcome.Failure(CinemaGeminiAiService.classifyGeminiFailure(err)) }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Phase22Outcome.Failure(CinemaGeminiAiService.classifyGeminiFailure(e))
        }
    }

    private fun validationFailure(message: String): Phase22Outcome.Failure =
        Phase22Outcome.Failure(
            GeminiFailureInfo(
                category = GeminiFailureCategory.UNKNOWN,
                userMessage = message,
                technicalDetail = message
            )
        )

    private suspend fun resolveCharacterVoiceBrief(projectId: String, characterName: String): String {
        val match = loadProjectCharacterProfiles(projectId)
            .firstOrNull { it.name.equals(characterName, ignoreCase = true) }
            ?: return ""
        return buildString {
            append("Age: ${match.ageDescription}")
            if (match.personality.isNotBlank()) append(" | Personality: ${match.personality}")
            if (match.speakingStyle.isNotBlank()) append(" | Speaking Style: ${match.speakingStyle}")
            if (match.voiceDescription.isNotBlank()) append(" | Voice: ${match.voiceDescription}")
            if (match.relationships.isNotBlank()) append(" | Relationships: ${match.relationships}")
            if (match.backstory.isNotBlank()) append(" | Backstory: ${match.backstory.take(180)}")
        }
    }

    private fun buildCharacterContextSummary(profiles: List<CharacterDnaProfile>): String {
        if (profiles.isEmpty()) return ""
        return profiles.take(6).joinToString(" ; ") { p ->
            buildString {
                append("${p.name} (${p.ageDescription}): ${p.personality}")
                if (p.speakingStyle.isNotBlank()) append(", speaks: ${p.speakingStyle}")
                if (p.relationships.isNotBlank()) append(", relations: ${p.relationships}")
            }
        }
    }

    private suspend fun persistCharacterProfileToRoom(profile: CharacterDnaProfile, roleHint: String) {
        val now = System.currentTimeMillis()
        database.characterDnaDao().insertCharacter(
            CharacterDnaEntity(
                projectId = profile.projectId,
                characterId = profile.characterId,
                name = profile.name,
                ageDescription = profile.ageDescription,
                facialAppearance = profile.facialAppearance,
                hairstyle = profile.hairstyle,
                clothing = profile.clothing,
                bodyAppearance = profile.bodyAppearance,
                personality = profile.personality,
                voiceDescription = profile.voiceDescription,
                referenceImageUri = profile.referenceImageUri,
                consistencyDisclaimer = profile.consistencyDisclaimer,
                updatedAt = now
            )
        )
        val existingSupreme = database.supremeCharacterProfileDao().getProfile(profile.projectId, profile.characterId)
        database.supremeCharacterProfileDao().upsertProfile(
            SupremeCharacterProfileEntity(
                projectId = profile.projectId,
                characterId = profile.characterId,
                characterName = profile.name,
                role = existingSupreme?.role?.ifBlank { roleHint } ?: roleHint,
                biography = profile.backstory.ifBlank { existingSupreme?.biography.orEmpty() },
                ageAppearance = profile.ageDescription,
                faceDescription = profile.facialAppearance,
                hairStyle = profile.hairstyle,
                hairColor = existingSupreme?.hairColor.orEmpty(),
                eyeDescription = existingSupreme?.eyeDescription.orEmpty(),
                skinAppearance = existingSupreme?.skinAppearance.orEmpty(),
                bodyProportions = profile.bodyAppearance,
                clothing = profile.clothing,
                accessories = existingSupreme?.accessories.orEmpty(),
                distinctiveFeatures = existingSupreme?.distinctiveFeatures.orEmpty(),
                personality = profile.personality,
                emotionalCharacteristics = existingSupreme?.emotionalCharacteristics.orEmpty(),
                voiceDescription = profile.voiceDescription,
                dialogueStyle = profile.speakingStyle.ifBlank { existingSupreme?.dialogueStyle.orEmpty() },
                relationshipsSummary = profile.relationships.ifBlank { existingSupreme?.relationshipsSummary.orEmpty() },
                profileVersion = (existingSupreme?.profileVersion ?: 0) + 1,
                approvalStatus = existingSupreme?.approvalStatus ?: "DRAFT",
                updatedAt = now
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
                id = scene.id.ifBlank { UUID.randomUUID().toString() },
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

    private fun entityToScreenplayScene(entity: ScreenplaySceneEntity): ScreenplayScene {
        val chars = runCatching {
            val arr = JSONArray(entity.characterNamesJson)
            (0 until arr.length()).mapNotNull { idx -> arr.optString(idx).trim().takeIf { it.isNotEmpty() } }
        }.getOrDefault(emptyList())

        val dialogues = runCatching {
            val arr = JSONArray(entity.dialoguesJson)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                SceneDialogue(
                    character = obj.optString("character", "CHARACTER"),
                    dialogueText = obj.optString("dialogueText", ""),
                    deliveryInstruction = obj.optString("deliveryInstruction", ""),
                    language = obj.optString("language", "Hindi"),
                    emotionalExpression = obj.optString("emotionalExpression", "")
                )
            }
        }.getOrDefault(emptyList())

        return ScreenplayScene(
            id = entity.id,
            projectId = entity.projectId,
            sceneNumber = entity.sceneNumber,
            sceneTitle = entity.sceneTitle,
            intExt = entity.intExt,
            location = entity.location,
            timeOfDay = entity.timeOfDay,
            characterNames = chars,
            actionDescription = entity.actionDescription,
            dialogues = dialogues,
            emotionalDirection = entity.emotionalDirection,
            sceneTransition = entity.sceneTransition
        )
    }

    private suspend fun recordEngineState(
        projectId: String,
        engineNumber: Int,
        engineTitle: String,
        prompt: String,
        outputLog: String,
        status: String
    ) {
        val existing = database.engineProjectDao().getEngineStateDirect(projectId, engineNumber)
        database.engineProjectDao().insertOrUpdate(
            EngineProjectStateEntity(
                projectId = projectId,
                engineNumber = engineNumber,
                engineTitle = engineTitle,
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

    companion object {
        const val CATEGORY_STORY = "STORY"
        const val KEY_PRIMARY_STORY = "PRIMARY_STORY"
        const val CATEGORY_SCREENPLAY_SCENE = "SCREENPLAY_SCENE"
        const val CATEGORY_DIRECTOR_PLAN = "DIRECTOR_SHOT_PLAN"
        const val APPROVAL_APPROVED = "APPROVED"
        const val APPROVAL_DRAFT = "DRAFT"

        fun sceneApprovalKey(sceneNumber: Int): String = "SCENE_$sceneNumber"

        fun normalizeSupportedLanguage(input: String): String {
            val trimmed = input.trim()
            return when {
                trimmed.contains("Odia", ignoreCase = true) || trimmed.contains("Oriya", ignoreCase = true) -> "Odia"
                trimmed.contains("Hinglish", ignoreCase = true) -> "Hinglish"
                trimmed.contains("Hindi", ignoreCase = true) -> "Hindi"
                trimmed.contains("English", ignoreCase = true) -> "English"
                trimmed.isBlank() -> "Hindi"
                else -> trimmed
            }
        }
    }
}
