package com.example.ai

import android.util.Log
import com.example.data.firestore.ScriptActStructure
import com.example.data.firestore.ScriptSceneBeat
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "ScriptToCinemaAi"
const val SCRIPT_TO_CINEMA_MODEL_NAME = "gemini-3.8-flash"

/**
 * Request payload for generating a multi-act screenplay structure from a user prompt.
 */
data class ScriptStructurePromptRequest(
    val prompt: String,
    val genre: String = "Science Fiction",
    val visualStyle: String = "Hollywood Nolan IMAX 70mm",
    val language: String = "Hindi + English",
    val targetActs: Int = 3,
    val targetDurationMinutes: Int = 120
)

/**
 * Structured screenplay blueprint returned by Gemini before persistence as a Firestore draft.
 */
data class GeneratedScreenplayStructure(
    val title: String,
    val logline: String,
    val theme: String,
    val characterRoster: List<String>,
    val acts: List<ScriptActStructure>,
    val modelUsed: String = SCRIPT_TO_CINEMA_MODEL_NAME
)

/**
 * Request payload for transforming raw film script text into a structured scene breakdown,
 * character descriptions, and visual shot list for the editor via Gemini.
 */
data class ScriptBreakdownRequest(
    val scriptText: String,
    val visualStyle: String = "Hollywood Nolan IMAX 70mm",
    val genre: String = "Science Fiction",
    val aspectRatio: String = "2.39:1 Anamorphic"
)

data class GeneratedSceneBreakdownItem(
    val sceneNumber: Int,
    val slugline: String,
    val intExt: String,
    val location: String,
    val timeOfDay: String,
    val summary: String,
    val emotionalTone: String,
    val lightingMood: String,
    val propsAndVfx: List<String>,
    val characters: List<String>,
    val estimatedDurationSec: Int
)

data class GeneratedCharacterDescription(
    val name: String,
    val role: String,
    val ageAppearance: String,
    val visualAppearance: String,
    val wardrobe: String,
    val personalityAndArc: String,
    val voiceAndDelivery: String,
    val scenesAppearing: List<Int>
)

data class GeneratedVisualShotItem(
    val shotCode: String,
    val sceneNumber: Int,
    val shotNumber: Int,
    val shotSize: String,
    val cameraAngle: String,
    val cameraMovement: String,
    val lensSpec: String,
    val visualComposition: String,
    val lightingDirection: String,
    val audioAndFoley: String,
    val editTransition: String,
    val durationSec: Int
)

data class GeneratedCinemaBreakdown(
    val scriptTitle: String,
    val logline: String,
    val visualTreatment: String,
    val scenes: List<GeneratedSceneBreakdownItem>,
    val characters: List<GeneratedCharacterDescription>,
    val shotList: List<GeneratedVisualShotItem>,
    val modelUsed: String = SCRIPT_TO_CINEMA_MODEL_NAME
)

/**
 * Abstraction for Gemini-powered Script-to-Cinema screenplay structure & script breakdown generation.
 */
interface ScriptToCinemaGenerator {
    suspend fun generateScreenplayStructure(
        request: ScriptStructurePromptRequest
    ): Result<GeneratedScreenplayStructure>

    suspend fun analyzeScriptToCinema(
        request: ScriptBreakdownRequest
    ): Result<GeneratedCinemaBreakdown>
}

/**
 * Production implementation backed by Firebase AI Logic (`Firebase.ai`) using `gemini-3.8-flash`
 * and strict JSON Schema (`Schema.obj(...)`) structured output.
 */
@Singleton
class GeminiScriptToCinemaService @Inject constructor() : ScriptToCinemaGenerator {

    private val sceneBeatSchema = Schema.obj(
        properties = mapOf(
            "sceneNumber" to Schema.integer(description = "Sequential 1-based scene number across the film"),
            "slugline" to Schema.string(description = "Standard screenplay slugline in uppercase, e.g. EXT. NEO-KASHI GHAT - NIGHT"),
            "summary" to Schema.string(description = "Dramatic beat summary, visual blocking, and key character conflict"),
            "characters" to Schema.array(
                items = Schema.string(),
                description = "Characters appearing in this scene"
            ),
            "cameraNote" to Schema.string(description = "Shot framing, lens choice, and camera movement cue"),
            "audioCue" to Schema.string(description = "Dialogue tone, foley, or score cue"),
            "estimatedDurationSec" to Schema.integer(description = "Estimated runtime of scene in seconds")
        )
    )

    private val actSchema = Schema.obj(
        properties = mapOf(
            "actNumber" to Schema.integer(description = "Act index starting at 1"),
            "actTitle" to Schema.string(description = "Dramatic act heading, e.g. ACT I: THE FRACTURE"),
            "summary" to Schema.string(description = "Narrative arc and turning point of this act"),
            "scenes" to Schema.array(
                items = sceneBeatSchema,
                description = "Ordered scene beats belonging to this act (2 to 4 scenes per act)"
            )
        )
    )

    private val screenplayStructureSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Evocative uppercase feature film title"),
            "logline" to Schema.string(description = "One-sentence high-stakes theatrical logline"),
            "theme" to Schema.string(description = "Central philosophical or emotional theme"),
            "characterRoster" to Schema.array(
                items = Schema.string(),
                description = "Primary cast names with brief role tags"
            ),
            "acts" to Schema.array(
                items = actSchema,
                description = "Complete multi-act screenplay breakdown matching requested act count"
            )
        )
    )

    private val breakdownSceneSchema = Schema.obj(
        properties = mapOf(
            "sceneNumber" to Schema.integer(description = "1-based sequential scene number"),
            "slugline" to Schema.string(description = "Uppercase screenplay slugline, e.g. INT. OBSERVATORY - NIGHT"),
            "intExt" to Schema.string(description = "INT., EXT., or INT./EXT."),
            "location" to Schema.string(description = "Primary set or filming location"),
            "timeOfDay" to Schema.string(description = "DAY, NIGHT, DAWN, DUSK, or CONTINUOUS"),
            "summary" to Schema.string(description = "Concise dramatic action and blocking breakdown"),
            "emotionalTone" to Schema.string(description = "Emotional mood and tension beat"),
            "lightingMood" to Schema.string(description = "Cinematography lighting setup and color palette"),
            "propsAndVfx" to Schema.array(
                items = Schema.string(),
                description = "Key physical props, practical effects, or VFX elements"
            ),
            "characters" to Schema.array(
                items = Schema.string(),
                description = "Character names present in this scene"
            ),
            "estimatedDurationSec" to Schema.integer(description = "Estimated scene duration in seconds")
        )
    )

    private val breakdownCharacterSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Character full name in uppercase"),
            "role" to Schema.string(description = "Narrative role such as Protagonist, Antagonist, or Mentor"),
            "ageAppearance" to Schema.string(description = "Age range and physical bearing"),
            "visualAppearance" to Schema.string(description = "Distinctive facial geometry, eyes, hair, and build for visual continuity"),
            "wardrobe" to Schema.string(description = "Signature costume, fabrics, and color cues"),
            "personalityAndArc" to Schema.string(description = "Core motivation, flaw, and dramatic arc across the script"),
            "voiceAndDelivery" to Schema.string(description = "Vocal timbre, cadence, and dialogue delivery direction"),
            "scenesAppearing" to Schema.array(
                items = Schema.integer(),
                description = "Scene numbers where this character appears"
            )
        )
    )

    private val breakdownShotSchema = Schema.obj(
        properties = mapOf(
            "shotCode" to Schema.string(description = "Editor shot code such as SC1-A, SC1-B, SC2-A"),
            "sceneNumber" to Schema.integer(description = "Parent scene number"),
            "shotNumber" to Schema.integer(description = "1-based shot index within the scene"),
            "shotSize" to Schema.string(description = "Framing size: Extreme Wide, Wide, Medium, Close-Up, Extreme Close-Up, Over-the-Shoulder"),
            "cameraAngle" to Schema.string(description = "Eye-Level, Low Angle, High Angle, Dutch Tilt, or Bird's Eye"),
            "cameraMovement" to Schema.string(description = "Dolly Push-In, Steadicam Tracking, Handheld, Crane Reveal, Whip Pan, or Static Lock-Off"),
            "lensSpec" to Schema.string(description = "Focal length and aperture, e.g. 35mm Anamorphic T1.5"),
            "visualComposition" to Schema.string(description = "Exact foreground/background framing and subject blocking for the editor"),
            "lightingDirection" to Schema.string(description = "Key/fill/rim light direction and Kelvin color temperature"),
            "audioAndFoley" to Schema.string(description = "Sound design, ambience, or dialogue sync cue"),
            "editTransition" to Schema.string(description = "CUT TO, J-CUT, L-CUT, MATCH CUT, or DISSOLVE"),
            "durationSec" to Schema.integer(description = "Target editorial clip duration in seconds (2 to 20)")
        )
    )

    private val cinemaBreakdownSchema = Schema.obj(
        properties = mapOf(
            "scriptTitle" to Schema.string(description = "Detected or synthesized uppercase title of the film script"),
            "logline" to Schema.string(description = "One-sentence production logline summarizing the script"),
            "visualTreatment" to Schema.string(description = "Overall director of photography visual look and color treatment"),
            "scenes" to Schema.array(
                items = breakdownSceneSchema,
                description = "Complete ordered scene breakdown extracted from the film script"
            ),
            "characters" to Schema.array(
                items = breakdownCharacterSchema,
                description = "Detailed visual and narrative descriptions for every principal character in the script"
            ),
            "shotList" to Schema.array(
                items = breakdownShotSchema,
                description = "Editor-ready visual shot list covering every scene (2 to 4 shots per scene)"
            )
        )
    )

    private val screenplayGenerationConfig by lazy {
        generationConfig {
            responseMimeType = "application/json"
            responseSchema = screenplayStructureSchema
        }
    }

    private val breakdownGenerationConfig by lazy {
        generationConfig {
            responseMimeType = "application/json"
            responseSchema = cinemaBreakdownSchema
        }
    }

    override suspend fun generateScreenplayStructure(
        request: ScriptStructurePromptRequest
    ): Result<GeneratedScreenplayStructure> = withContext(Dispatchers.IO) {
        val trimmedPrompt = request.prompt.trim()
        if (trimmedPrompt.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a story concept or prompt before generating."))
        }

        val targetActs = request.targetActs.coerceIn(2, 5)
        val targetDuration = request.targetDurationMinutes.coerceIn(15, 300)

        val instructionPrompt = """
            You are an Academy Award-winning Hollywood and Indian Cinema Master Screenwriter.
            Transform the user's film concept into a production-ready $targetActs-Act Screenplay Structure.

            Production Parameters:
            - User Concept / Prompt: $trimmedPrompt
            - Genre: ${request.genre}
            - Visual Treatment: ${request.visualStyle}
            - Dialogue Language: ${request.language}
            - Target Feature Runtime: $targetDuration minutes
            - Structure Requirement: Exactly $targetActs dramatic acts, each containing 2 to 4 vivid, filmable scene beats with authentic INT./EXT. sluglines, camera direction, and sound cues.
        """.trimIndent()

        try {
            val responseText = withTimeout(60_000L) {
                val (response, _) = com.example.ai.providers.GeminiResilientExecutor.generateTextWithFallback(
                    prompt = instructionPrompt,
                    primaryModel = SCRIPT_TO_CINEMA_MODEL_NAME,
                    generationConfig = screenplayGenerationConfig
                )
                response.text?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("Gemini returned an empty screenplay structure.")
            }
            Result.success(parseStructureJson(responseText, request))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Screenplay structure generation timed out", e)
            Result.failure(Exception("Screenplay generation timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed generating screenplay structure via Firebase AI Logic", e)
            Result.failure(e)
        }
    }

    override suspend fun analyzeScriptToCinema(
        request: ScriptBreakdownRequest
    ): Result<GeneratedCinemaBreakdown> = withContext(Dispatchers.IO) {
        val trimmedScript = request.scriptText.trim()
        if (trimmedScript.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("Please enter or paste your film script before generating a breakdown.")
            )
        }

        val instructionPrompt = """
            You are an Academy Award-winning Film Director, Director of Photography, and Supervising Editor.
            Analyze the following film script and generate a complete, production-ready Script-to-Cinema package:
            1. Scene Breakdown: Extract every scene with accurate INT./EXT. sluglines, location, time of day, dramatic action summary, emotional tone, lighting mood, props/VFX, cast present, and estimated duration.
            2. Character Descriptions: Provide rich visual appearance, signature wardrobe, age/bearing, personality arc, and voice/delivery notes for every speaking or featured character so the art department and visual generators maintain consistency.
            3. Visual Shot List for the Editor: Design a crisp, editable visual shot list (2 to 4 cinematic shots per scene) with shot codes (SC1-A, SC1-B...), shot sizes, angles, camera movements, lens specs, visual composition, lighting direction, foley/audio cues, edit transitions, and clip durations in seconds.

            Production Specs:
            - Genre: ${request.genre}
            - Visual Style: ${request.visualStyle}
            - Aspect Ratio: ${request.aspectRatio}

            FILM SCRIPT INPUT:
            $trimmedScript
        """.trimIndent()

        try {
            val responseText = withTimeout(60_000L) {
                val (response, _) = com.example.ai.providers.GeminiResilientExecutor.generateTextWithFallback(
                    prompt = instructionPrompt,
                    primaryModel = SCRIPT_TO_CINEMA_MODEL_NAME,
                    generationConfig = breakdownGenerationConfig
                )
                response.text?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("Gemini returned an empty script breakdown.")
            }
            Result.success(parseCinemaBreakdownJson(responseText, request))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Script-to-Cinema breakdown timed out", e)
            Result.failure(Exception("Script breakdown timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed generating Script-to-Cinema breakdown via Firebase AI Logic", e)
            Result.failure(e)
        }
    }

    companion object {
        /**
         * Parses Gemini's raw JSON response (guaranteed valid JSON by `responseSchema`) directly
         * without regex stripping.
         */
        fun parseStructureJson(
            jsonString: String,
            request: ScriptStructurePromptRequest
        ): GeneratedScreenplayStructure {
            val root = JSONObject(jsonString)

            val title = root.optString("title").trim()
                .ifBlank { "UNTITLED ${request.genre.uppercase()} SCRIPT" }
                .take(200)
            val logline = root.optString("logline").trim()
                .ifBlank { request.prompt.trim().take(240) }
                .take(1200)
            val theme = root.optString("theme").trim().take(600)

            val rosterList = mutableListOf<String>()
            val rosterArr = root.optJSONArray("characterRoster")
            if (rosterArr != null) {
                for (i in 0 until rosterArr.length()) {
                    val entry = rosterArr.optString(i).trim()
                    if (entry.isNotEmpty() && rosterList.size < 30) {
                        rosterList.add(entry.take(80))
                    }
                }
            }

            val actsList = mutableListOf<ScriptActStructure>()
            val actsArr = root.optJSONArray("acts")
            var runningSceneNum = 1
            if (actsArr != null) {
                for (i in 0 until actsArr.length()) {
                    val actObj = actsArr.optJSONObject(i) ?: continue
                    val actNum = actObj.optInt("actNumber", i + 1).coerceIn(1, 10)
                    val actTitle = actObj.optString("actTitle").trim()
                        .ifBlank { "ACT $actNum" }
                        .take(160)
                    val actSummary = actObj.optString("summary").trim().take(1500)

                    val scenesList = mutableListOf<ScriptSceneBeat>()
                    val scenesArr = actObj.optJSONArray("scenes")
                    if (scenesArr != null) {
                        for (j in 0 until scenesArr.length()) {
                            val sceneObj = scenesArr.optJSONObject(j) ?: continue
                            val sceneNumber = sceneObj.optInt("sceneNumber", runningSceneNum).coerceAtLeast(1)
                            runningSceneNum = maxOf(runningSceneNum + 1, sceneNumber + 1)

                            val sceneChars = mutableListOf<String>()
                            val charArr = sceneObj.optJSONArray("characters")
                            if (charArr != null) {
                                for (k in 0 until charArr.length()) {
                                    val cName = charArr.optString(k).trim()
                                    if (cName.isNotEmpty() && sceneChars.size < 15) {
                                        sceneChars.add(cName.take(80))
                                    }
                                }
                            }

                            scenesList.add(
                                ScriptSceneBeat(
                                    sceneNumber = sceneNumber,
                                    slugline = sceneObj.optString("slugline").trim()
                                        .ifBlank { "INT. STUDIO STAGE - NIGHT" }
                                        .take(200),
                                    summary = sceneObj.optString("summary").trim().take(1500),
                                    characters = sceneChars,
                                    cameraNote = sceneObj.optString("cameraNote").trim().take(240),
                                    audioCue = sceneObj.optString("audioCue").trim().take(240),
                                    estimatedDurationSec = sceneObj.optInt("estimatedDurationSec", 60)
                                        .coerceIn(5, 3600)
                                )
                            )
                        }
                    }

                    if (scenesList.isEmpty()) {
                        scenesList.add(
                            ScriptSceneBeat(
                                sceneNumber = runningSceneNum++,
                                slugline = "EXT. OPENING HORIZON - DAWN",
                                summary = actSummary.ifBlank { request.prompt.take(240) },
                                characters = rosterList.take(2),
                                cameraNote = "Wide anamorphic establishing pan",
                                audioCue = "Atmospheric score swell",
                                estimatedDurationSec = 60
                            )
                        )
                    }

                    actsList.add(
                        ScriptActStructure(
                            actNumber = actNum,
                            actTitle = actTitle,
                            summary = actSummary,
                            scenes = scenesList
                        )
                    )
                }
            }

            if (actsList.isEmpty()) {
                throw IllegalStateException("Screenplay structure JSON contained no valid acts.")
            }

            return GeneratedScreenplayStructure(
                title = title,
                logline = logline,
                theme = theme,
                characterRoster = rosterList,
                acts = actsList,
                modelUsed = SCRIPT_TO_CINEMA_MODEL_NAME
            )
        }

        /**
         * Parses Gemini's raw structured JSON response for Script-to-Cinema Scene Breakdown,
         * Character Descriptions, and Visual Shot List directly without regex stripping.
         */
        fun parseCinemaBreakdownJson(
            jsonString: String,
            request: ScriptBreakdownRequest
        ): GeneratedCinemaBreakdown {
            val root = JSONObject(jsonString)

            val scriptTitle = root.optString("scriptTitle").trim()
                .ifBlank { "UNTITLED ${request.genre.uppercase()} PRODUCTION" }
                .take(180)
            val logline = root.optString("logline").trim()
                .ifBlank { request.scriptText.trim().lineSequence().firstOrNull().orEmpty().take(240) }
                .take(1000)
            val visualTreatment = root.optString("visualTreatment").trim()
                .ifBlank { "${request.visualStyle} • ${request.aspectRatio}" }
                .take(800)

            val scenes = mutableListOf<GeneratedSceneBreakdownItem>()
            val scenesArr = root.optJSONArray("scenes")
            if (scenesArr != null) {
                for (i in 0 until scenesArr.length()) {
                    val obj = scenesArr.optJSONObject(i) ?: continue
                    val sceneNum = obj.optInt("sceneNumber", i + 1).coerceAtLeast(1)
                    val slugline = obj.optString("slugline").trim()
                        .ifBlank { "INT. STAGE $sceneNum - NIGHT" }
                        .take(200)
                    scenes.add(
                        GeneratedSceneBreakdownItem(
                            sceneNumber = sceneNum,
                            slugline = slugline,
                            intExt = obj.optString("intExt").trim().ifBlank { "INT." }.take(20),
                            location = obj.optString("location").trim().ifBlank { slugline }.take(120),
                            timeOfDay = obj.optString("timeOfDay").trim().ifBlank { "NIGHT" }.take(40),
                            summary = obj.optString("summary").trim().take(1200),
                            emotionalTone = obj.optString("emotionalTone").trim().ifBlank { "Cinematic Tension" }.take(120),
                            lightingMood = obj.optString("lightingMood").trim().ifBlank { "High-contrast practical key light" }.take(200),
                            propsAndVfx = readStringArray(obj, "propsAndVfx", 12, 80),
                            characters = readStringArray(obj, "characters", 12, 80),
                            estimatedDurationSec = obj.optInt("estimatedDurationSec", 45).coerceIn(5, 1800)
                        )
                    )
                }
            }

            val characters = mutableListOf<GeneratedCharacterDescription>()
            val charsArr = root.optJSONArray("characters")
            if (charsArr != null) {
                for (i in 0 until charsArr.length()) {
                    val obj = charsArr.optJSONObject(i) ?: continue
                    val name = obj.optString("name").trim()
                    if (name.isBlank()) continue
                    val sceneNums = mutableListOf<Int>()
                    val scArr = obj.optJSONArray("scenesAppearing")
                    if (scArr != null) {
                        for (k in 0 until scArr.length()) {
                            val num = scArr.optInt(k, -1)
                            if (num > 0) sceneNums.add(num)
                        }
                    }
                    characters.add(
                        GeneratedCharacterDescription(
                            name = name.take(100),
                            role = obj.optString("role").trim().ifBlank { "Principal Cast" }.take(80),
                            ageAppearance = obj.optString("ageAppearance").trim().take(120),
                            visualAppearance = obj.optString("visualAppearance").trim().take(600),
                            wardrobe = obj.optString("wardrobe").trim().take(400),
                            personalityAndArc = obj.optString("personalityAndArc").trim().take(600),
                            voiceAndDelivery = obj.optString("voiceAndDelivery").trim().take(300),
                            scenesAppearing = sceneNums.distinct().sorted()
                        )
                    )
                }
            }

            val shotList = mutableListOf<GeneratedVisualShotItem>()
            val shotsArr = root.optJSONArray("shotList")
            if (shotsArr != null) {
                for (i in 0 until shotsArr.length()) {
                    val obj = shotsArr.optJSONObject(i) ?: continue
                    val sceneNum = obj.optInt("sceneNumber", 1).coerceAtLeast(1)
                    val shotNum = obj.optInt("shotNumber", i + 1).coerceAtLeast(1)
                    val defaultLetter = ('A' + ((shotNum - 1) % 26))
                    val code = obj.optString("shotCode").trim()
                        .ifBlank { "SC$sceneNum-$defaultLetter" }
                        .take(24)
                    shotList.add(
                        GeneratedVisualShotItem(
                            shotCode = code,
                            sceneNumber = sceneNum,
                            shotNumber = shotNum,
                            shotSize = obj.optString("shotSize").trim().ifBlank { "Medium Shot" }.take(60),
                            cameraAngle = obj.optString("cameraAngle").trim().ifBlank { "Eye-Level" }.take(60),
                            cameraMovement = obj.optString("cameraMovement").trim().ifBlank { "Steadicam Push-In" }.take(120),
                            lensSpec = obj.optString("lensSpec").trim().ifBlank { "35mm Anamorphic T1.5" }.take(80),
                            visualComposition = obj.optString("visualComposition").trim().take(600),
                            lightingDirection = obj.optString("lightingDirection").trim().take(300),
                            audioAndFoley = obj.optString("audioAndFoley").trim().take(300),
                            editTransition = obj.optString("editTransition").trim().ifBlank { "CUT TO:" }.take(40),
                            durationSec = obj.optInt("durationSec", 6).coerceIn(2, 60)
                        )
                    )
                }
            }

            if (scenes.isEmpty() && shotList.isEmpty()) {
                throw IllegalStateException("Gemini script breakdown returned no scenes or shots.")
            }

            return GeneratedCinemaBreakdown(
                scriptTitle = scriptTitle,
                logline = logline,
                visualTreatment = visualTreatment,
                scenes = scenes,
                characters = characters,
                shotList = shotList,
                modelUsed = SCRIPT_TO_CINEMA_MODEL_NAME
            )
        }

        private fun readStringArray(
            parent: JSONObject,
            key: String,
            maxItems: Int,
            maxLength: Int
        ): List<String> {
            val arr = parent.optJSONArray(key) ?: return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    val value = arr.optString(i).trim()
                    if (value.isNotEmpty() && size < maxItems) {
                        add(value.take(maxLength))
                    }
                }
            }
        }
    }
}
