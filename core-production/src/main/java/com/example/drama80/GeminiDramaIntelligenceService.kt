package com.example.drama80

import android.util.Log
import com.example.ai.providers.GeminiModelFallbackPolicy
import com.example.util.CinemaFirebaseInitializer
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "DramaMakerGeminiAI"

sealed class DramaAiResult<out T> {
    data class Success<T>(val data: T, val modelUsed: String) : DramaAiResult<T>()
    data class Unavailable(val reason: String) : DramaAiResult<Nothing>()
    data class Error(val message: String) : DramaAiResult<Nothing>()
}

/**
 * Zero-key Firebase AI Logic service powering original drama episode writing
 * and cliffhanger enhancement inside BIKASH AI STUDIO.
 *
 * Strictly honest: never returns hardcoded mock text disguised as Gemini output.
 */
class GeminiDramaIntelligenceService {

    private fun createStructuredModel(modelName: String, schema: Schema, maxTokens: Int = 8192): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig {
                    thinkingLevel = GeminiModelFallbackPolicy.thinkingLevelFor(modelName)
                }
            }
        )

    private suspend fun executeStructured(
        prompt: String,
        schema: Schema,
        maxTokens: Int = 8192
    ): Pair<String, String> {
        var activeModel = GeminiModelFallbackPolicy.PRIMARY_MODEL
        var lastError: Throwable? = null
        for (attempt in 1..2) {
            val timeoutMs = if (attempt == 1) {
                GeminiModelFallbackPolicy.PRIMARY_TIMEOUT_MS
            } else {
                GeminiModelFallbackPolicy.FALLBACK_TIMEOUT_MS
            }
            try {
                val model = createStructuredModel(activeModel, schema, maxTokens)
                val response = withTimeout(timeoutMs) { model.generateContent(prompt) }
                val text = response.text.orEmpty().trim()
                if (text.isBlank()) throw IllegalStateException("Gemini ($activeModel) returned empty text.")
                return text to activeModel
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                lastError = e
                val fb = GeminiModelFallbackPolicy.fallbackModelFor(activeModel)
                if (attempt == 1 && fb != null) {
                    Log.w(TAG, "$activeModel timed out; falling back to $fb")
                    activeModel = fb
                    continue
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                val fb = GeminiModelFallbackPolicy.fallbackModelFor(activeModel)
                if (attempt == 1 && fb != null && GeminiModelFallbackPolicy.isModelFallbackEligible(e)) {
                    Log.w(TAG, "Transient failure on $activeModel; falling back to $fb")
                    activeModel = fb
                    continue
                }
                throw e
            }
        }
        throw lastError ?: IllegalStateException("Firebase AI Logic request failed.")
    }

    private fun episodeSchema(): Schema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Original gripping episode title"),
            "synopsis" to Schema.string(description = "2-3 sentence dramatic synopsis"),
            "cliffhangerHook" to Schema.string(description = "Unresolved closing twist or hook"),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "actLabel" to Schema.string(description = "COLD OPEN, ACT I, ACT II, ACT III, or CLIFFHANGER TAG"),
                        "slugline" to Schema.string(description = "INT./EXT. LOCATION - TIME"),
                        "summary" to Schema.string(description = "Action and emotional shift"),
                        "conflictNote" to Schema.string(description = "What clashes in this scene"),
                        "cameraFraming" to Schema.string(description = "Concise camera shot progression"),
                        "lightingMood" to Schema.string(description = "Cinematic lighting description"),
                        "emotionIntensity" to Schema.double(description = "Tension score between 0.2 and 1.0"),
                        "isCliffhangerBeat" to Schema.boolean(description = "True only on final unresolved hook scene"),
                        "dialogueLines" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "speaker" to Schema.string(),
                                    "emotion" to Schema.string(),
                                    "text" to Schema.string(description = "Natural dramatic dialogue in target language"),
                                    "cameraCue" to Schema.string(description = "ECU, CU, MS, WS, or OTS"),
                                    "durationSec" to Schema.integer(description = "Estimated spoken seconds (2-10)")
                                )
                            )
                        )
                    )
                )
            )
        )
    )

    private fun cliffhangerSchema(): Schema = Schema.obj(
        properties = mapOf(
            "cliffhangerHook" to Schema.string(description = "Sharpened unexpected closing twist"),
            "finalBeatSummary" to Schema.string(description = "Visual action in the last 10 seconds"),
            "dialogueLines" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "speaker" to Schema.string(),
                        "emotion" to Schema.string(),
                        "text" to Schema.string(),
                        "cameraCue" to Schema.string(),
                        "durationSec" to Schema.integer()
                    )
                )
            )
        )
    )

    suspend fun generateEpisode(
        series: DramaSeriesProject,
        episodeNumber: Int,
        cliffhangerStyle: CliffhangerStyle,
        episodePrompt: String
    ): DramaAiResult<DramaEpisode> = withContext(Dispatchers.IO) {
        if (!CinemaFirebaseInitializer.isDefaultFirebaseAppInitialized()) {
            return@withContext DramaAiResult.Unavailable(
                "Firebase AI Logic is not initialized or device is offline. Use Draft Local Blueprint for instant offline structure."
            )
        }
        val castDesc = series.characters.joinToString("\n") {
            "- ${it.name} (${it.role.displayName}): wants ${it.motivation}; secret: ${it.secret.ifBlank { "hidden past" }}"
        }
        val prompt = """
            You are a master television & web-series showrunner writing ORIGINAL drama.
            Series Title: ${series.title}
            Logline: ${series.logline}
            Genre: ${series.genre.displayName} | Tone: ${series.tone.displayName}
            Language for ALL dialogue: ${series.language.displayName}
            Format: ${series.format.displayName} (${series.format.targetScenes} scenes target)
            Episode Number: $episodeNumber
            Episode Concept: ${episodePrompt.ifBlank { series.logline }}
            Closing Cliffhanger Style: ${cliffhangerStyle.displayName}

            Cast:
            $castDesc

            Rules:
            - Write emotionally resonant, original, non-cliché scenes and crisp speakable dialogue.
            - Escalate tension smoothly across acts and peak on the final scene with isCliffhangerBeat = true.
            - Keep each scene concise with 2-4 dialogue lines. Return valid JSON matching the schema.
        """.trimIndent()

        runCatching {
            val (rawJson, modelUsed) = executeStructured(prompt, episodeSchema())
            val obj = JSONObject(rawJson)
            val scenesArr = obj.optJSONArray("scenes") ?: JSONArray()
            val scenes = (0 until scenesArr.length()).map { idx ->
                val s = scenesArr.getJSONObject(idx)
                val dlArr = s.optJSONArray("dialogueLines") ?: JSONArray()
                val lines = (0 until dlArr.length()).map { j ->
                    val d = dlArr.getJSONObject(j)
                    DramaDialogueLine(
                        speaker = d.optString("speaker", series.characters.firstOrNull()?.name ?: "LEAD"),
                        emotion = d.optString("emotion", "Intense"),
                        text = d.optString("text", "..."),
                        cameraCue = d.optString("cameraCue", "CU"),
                        durationSec = d.optInt("durationSec", 4).coerceIn(2, 12)
                    )
                }
                DramaSceneBeat(
                    sceneNumber = idx + 1,
                    actLabel = s.optString("actLabel", "ACT ${idx + 1}"),
                    slugline = s.optString("slugline", "INT. HOUSE — NIGHT"),
                    summary = s.optString("summary", ""),
                    conflictNote = s.optString("conflictNote", ""),
                    cameraFraming = s.optString("cameraFraming", "MS → CU"),
                    lightingMood = s.optString("lightingMood", "Moody practical light"),
                    emotionIntensity = s.optDouble("emotionIntensity", 0.5).toFloat().coerceIn(0.2f, 1.0f),
                    isCliffhangerBeat = s.optBoolean("isCliffhangerBeat", idx == scenesArr.length() - 1),
                    dialogueLines = lines
                )
            }
            if (scenes.isEmpty()) throw IllegalStateException("Gemini returned zero drama scenes.")
            DramaAiResult.Success(
                data = DramaEpisode(
                    episodeNumber = episodeNumber,
                    title = obj.optString("title", "Episode $episodeNumber").ifBlank { "Episode $episodeNumber" },
                    synopsis = obj.optString("synopsis", series.logline),
                    cliffhangerStyle = cliffhangerStyle,
                    cliffhangerHook = obj.optString("cliffhangerHook", cliffhangerStyle.hookTemplate),
                    scenes = scenes,
                    generatedBySource = "GEMINI:$modelUsed"
                ),
                modelUsed = modelUsed
            )
        }.getOrElse { e ->
            if (e is CancellationException) throw e
            Log.e(TAG, "Drama episode generation failed", e)
            DramaAiResult.Error(e.message ?: "Firebase AI Logic drama generation failed.")
        }
    }

    suspend fun enhanceCliffhanger(
        series: DramaSeriesProject,
        episode: DramaEpisode,
        newStyle: CliffhangerStyle
    ): DramaAiResult<DramaEpisode> = withContext(Dispatchers.IO) {
        if (!CinemaFirebaseInitializer.isDefaultFirebaseAppInitialized()) {
            return@withContext DramaAiResult.Unavailable(
                "Firebase AI Logic is unavailable offline. Edit the closing beat directly or connect to generate a twist."
            )
        }
        val lastScene = episode.scenes.lastOrNull()
            ?: return@withContext DramaAiResult.Error("Episode has no scenes to enhance.")

        val prompt = """
            Upgrade ONLY the closing cliffhanger beat of this drama episode.
            Series: ${series.title} (${series.genre.displayName}, ${series.tone.displayName})
            Language: ${series.language.displayName}
            Episode ${episode.episodeNumber}: ${episode.title}
            Target Cliffhanger Style: ${newStyle.displayName}
            Current Final Scene Summary: ${lastScene.summary}
            Cast Names: ${series.characters.joinToString { it.name }}
            Deliver a surprising, earned hook and 2-3 punchy closing dialogue lines in ${series.language.displayName}.
        """.trimIndent()

        runCatching {
            val (rawJson, modelUsed) = executeStructured(prompt, cliffhangerSchema(), maxTokens = 2048)
            val obj = JSONObject(rawJson)
            val dlArr = obj.optJSONArray("dialogueLines") ?: JSONArray()
            val upgradedLines = (0 until dlArr.length()).map { j ->
                val d = dlArr.getJSONObject(j)
                DramaDialogueLine(
                    speaker = d.optString("speaker", lastScene.dialogueLines.firstOrNull()?.speaker ?: "LEAD"),
                    emotion = d.optString("emotion", "Shocked"),
                    text = d.optString("text", "..."),
                    cameraCue = d.optString("cameraCue", "ECU"),
                    durationSec = d.optInt("durationSec", 4).coerceIn(2, 10)
                )
            }
            val hook = obj.optString("cliffhangerHook", newStyle.hookTemplate)
            val upgradedLast = lastScene.copy(
                summary = obj.optString("finalBeatSummary", lastScene.summary),
                emotionIntensity = 0.96f,
                isCliffhangerBeat = true,
                dialogueLines = if (upgradedLines.isNotEmpty()) upgradedLines else lastScene.dialogueLines
            )
            val updated = episode.copy(
                cliffhangerStyle = newStyle,
                cliffhangerHook = hook,
                scenes = episode.scenes.dropLast(1) + upgradedLast,
                generatedBySource = "GEMINI:$modelUsed"
            )
            DramaAiResult.Success(updated, modelUsed)
        }.getOrElse { e ->
            if (e is CancellationException) throw e
            DramaAiResult.Error(e.message ?: "Cliffhanger enhancement failed.")
        }
    }
}
