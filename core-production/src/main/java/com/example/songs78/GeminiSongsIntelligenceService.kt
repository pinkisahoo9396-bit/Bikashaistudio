package com.example.songs78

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

private const val TAG = "AdyaMusicGeminiAI"

sealed class MusicAiResult<out T> {
    data class Success<T>(val data: T, val modelUsed: String) : MusicAiResult<T>()
    data class Unavailable(val reason: String) : MusicAiResult<Nothing>()
    data class Error(val message: String) : MusicAiResult<Nothing>()
}

/**
 * Genuine Firebase AI Logic service for ADYA Supreme AI Songs Studio & Music Intelligence Engine.
 * Uses zero-key App Check protected Firebase AI Logic (gemini-4-hydrogen LOW -> gemini-3.5-flash-lite MINIMAL).
 *
 * Honesty guarantee: Gemini creates ORIGINAL lyrics, structured chords, melody cues,
 * 12-agent production plans, and music video storyboards. Audio waveforms are rendered by
 * [AudioDspSynthesisEngine] (or an authorized external free GPU model when connected).
 * NEVER fabricates neural human singing claims. ZERO_COST_CAP = ₹0.00.
 */
class GeminiSongsIntelligenceService {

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
                if (text.isBlank()) throw IllegalStateException("Gemini ($activeModel) returned empty output.")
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

    private fun songCompositionSchema(): Schema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Original song title"),
            "bpm" to Schema.integer(description = "Recommended tempo in BPM (58-180)"),
            "keyName" to Schema.string(description = "Key signature e.g. D Major or A Minor"),
            "coverArtPrompt" to Schema.string(description = "Rich cover art prompt without text overlay"),
            "sections" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "label" to Schema.string(description = "Intro, Verse 1, Chorus, Bridge, Final Chorus, Outro"),
                        "lyrics" to Schema.string(description = "Original singable lyrics in the requested language"),
                        "chords" to Schema.array(items = Schema.string())
                    )
                )
            ),
            "agents" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "roleName" to Schema.string(),
                        "summary" to Schema.string()
                    )
                )
            )
        )
    )

    suspend fun generateOriginalSongBlueprint(
        conceptPrompt: String,
        genre: MusicGenre,
        mood: SongMood,
        language: SongLanguage,
        vocalStyle: VocalStyle,
        pipelineMode: SongPipelineMode,
        customLyrics: String = "",
        totalBars: Int = 16
    ): MusicAiResult<SongComposition> = withContext(Dispatchers.IO) {
        if (!CinemaFirebaseInitializer.isDefaultFirebaseAppInitialized()) {
            return@withContext MusicAiResult.Unavailable(
                "API_NOT_CONFIGURED: Firebase AI Logic is not initialized in this runtime. Launch on Android Emulator/device with App Check to run Gemini."
            )
        }
        try {
            val prompt = buildString {
                appendLine("You are the ADYA Supreme AI Music Intelligence Engine (12 specialized music agents).")
                appendLine("Create a 100% original, family-friendly, culturally authentic song composition.")
                appendLine("Do NOT copy any copyrighted song lyrics or Suno AI branding.")
                appendLine("Pipeline mode: ${pipelineMode.displayName}")
                appendLine("Genre: ${genre.displayName} | Mood: ${mood.displayName} | Language: ${language.displayName} (${language.nativeLabel})")
                appendLine("Vocal plan: ${vocalStyle.displayName}")
                appendLine("Target bars: $totalBars | Suggested BPM: ${genre.defaultBpm}")
                appendLine("User concept/theme: ${conceptPrompt.ifBlank { "A hopeful dawn celebration of music and dreams" }}")
                if (customLyrics.isNotBlank()) {
                    appendLine("Incorporate/polish these user lyrics preserving intent:\n$customLyrics")
                }
                appendLine("Provide 4 sections (Intro & Verse 1, Chorus, Bridge & Instrumental, Final Chorus & Outro) with original lyrics in ${language.displayName}, matching chords, a cover art prompt, and concise notes from the autonomous music agents (Music Director, Lyricist, Composer, Melody Generator, Vocal Synthesizer, Singer, Instrumentalist, Sound Engineer, Mixing Engineer, Mastering Engineer, Music Video Director, Distribution Manager).")
            }

            val (raw, modelUsed) = executeStructured(prompt, songCompositionSchema(), maxTokens = 8192)
            val json = JSONObject(raw)
            val title = json.optString("title").ifBlank { "ADYA ${genre.displayName} Original" }
            val bpm = json.optInt("bpm", genre.defaultBpm).coerceIn(58, 180)
            val sectionsJson = json.optJSONArray("sections") ?: JSONArray()
            val combinedLyrics = buildString {
                for (i in 0 until sectionsJson.length()) {
                    val obj = sectionsJson.optJSONObject(i) ?: continue
                    val lyr = obj.optString("lyrics").trim()
                    if (lyr.isNotBlank()) appendLine(lyr)
                }
            }.trim()

            // Pair Gemini's genuine lyrics & structure with real playable DSP note arrangement
            val base = AudioDspSynthesisEngine.composeProceduralArrangement(
                title = title,
                genre = genre,
                mood = mood,
                language = language,
                vocalStyle = vocalStyle,
                customLyrics = combinedLyrics,
                bpmOverride = bpm,
                totalBars = totalBars
            )

            val beatMs = 60_000.0 / bpm
            val barsPerSection = (totalBars / maxOf(1, sectionsJson.length())).coerceAtLeast(1)
            val parsedSections = if (sectionsJson.length() > 0) {
                (0 until sectionsJson.length()).mapNotNull { i ->
                    val o = sectionsJson.optJSONObject(i) ?: return@mapNotNull null
                    val chordsArr = o.optJSONArray("chords") ?: JSONArray()
                    val chords = (0 until chordsArr.length()).map { c -> chordsArr.optString(c) }.filter { it.isNotBlank() }
                    val startMs = (i * barsPerSection * 4 * beatMs).toLong()
                    val endMs = (if (i == sectionsJson.length() - 1) totalBars else (i + 1) * barsPerSection) * 4 * beatMs
                    SongSection(
                        label = o.optString("label", "Section ${i + 1}"),
                        lyrics = o.optString("lyrics").trim(),
                        startMs = startMs,
                        endMs = endMs.toLong(),
                        chords = chords
                    )
                }
            } else {
                base.sections
            }

            val agentsJson = json.optJSONArray("agents") ?: JSONArray()
            val agentReports = if (agentsJson.length() > 0) {
                MusicAgentRole.entries.mapIndexed { idx, role ->
                    val summary = agentsJson.optJSONObject(idx)?.optString("summary")
                        ?.takeIf { it.isNotBlank() }
                        ?: "${role.title}: planned for $title (${genre.displayName})."
                    AgentStepReport(
                        role = role,
                        status = "GEMINI_PLANNED_$modelUsed",
                        outputSummary = summary
                    )
                }
            } else {
                base.agentsReports
            }

            MusicAiResult.Success(
                data = base.copy(
                    title = title,
                    keyName = json.optString("keyName", base.keyName).ifBlank { base.keyName },
                    pipelineMode = pipelineMode,
                    sections = parsedSections,
                    agentsReports = agentReports,
                    lyricsSource = "FIREBASE_AI_LOGIC_$modelUsed",
                    coverArtPrompt = json.optString("coverArtPrompt", base.coverArtPrompt)
                ),
                modelUsed = modelUsed
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Song blueprint generation failed", e)
            MusicAiResult.Error(e.message ?: "Firebase AI Logic song generation failed.")
        }
    }

    private fun musicVideoSchema(): Schema = Schema.obj(
        properties = mapOf(
            "shots" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "shotNumber" to Schema.integer(),
                        "sceneDescription" to Schema.string(),
                        "characterAction" to Schema.string(),
                        "lipSyncLyricLine" to Schema.string(),
                        "cameraMovement" to Schema.string()
                    )
                )
            )
        )
    )

    suspend fun generateMusicVideoCueSheet(song: SongComposition): MusicAiResult<MusicVideoCueSheet> =
        withContext(Dispatchers.IO) {
            if (!CinemaFirebaseInitializer.isDefaultFirebaseAppInitialized()) {
                return@withContext MusicAiResult.Unavailable(
                    "API_NOT_CONFIGURED: Firebase AI Logic not initialized. Using deterministic section storyboard instead."
                )
            }
            try {
                val prompt = buildString {
                    appendLine("You are the ADYA AI Music Video Director connected to ADYA Supreme Cinema Engine.")
                    appendLine("Create a shot-by-shot music video cue sheet with lip-sync lines for:")
                    appendLine("Title: ${song.title} | Genre: ${song.genre.displayName} | Mood: ${song.mood.displayName} | Language: ${song.language.displayName}")
                    song.sections.forEachIndexed { idx, s ->
                        appendLine("Section ${idx + 1} (${s.label}, ${s.startMs}-${s.endMs}ms): ${s.lyrics.replace("\n", " / ")}")
                    }
                    appendLine("Return 1-2 cinematic shots per section with original characters, camera movement, and exact lip-sync lyric lines.")
                }
                val (raw, modelUsed) = executeStructured(prompt, musicVideoSchema(), maxTokens = 4096)
                val arr = JSONObject(raw).optJSONArray("shots") ?: JSONArray()
                val perShotMs = maxOf(1500L, song.durationMs / maxOf(1, arr.length()))
                val shots = (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    MusicVideoShot(
                        shotNumber = o.optInt("shotNumber", i + 1),
                        startMs = i * perShotMs,
                        endMs = minOf(song.durationMs, (i + 1) * perShotMs),
                        sceneDescription = o.optString("sceneDescription"),
                        characterAction = o.optString("characterAction"),
                        lipSyncLyricLine = o.optString("lipSyncLyricLine"),
                        cameraMovement = o.optString("cameraMovement")
                    )
                }
                MusicAiResult.Success(
                    MusicVideoCueSheet(
                        songId = song.id,
                        songTitle = song.title,
                        language = song.language,
                        shots = shots
                    ),
                    modelUsed
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Music video cue sheet failed", e)
                MusicAiResult.Error(e.message ?: "Music video cue sheet generation failed.")
            }
        }

    fun buildDeterministicVideoCueSheet(song: SongComposition): MusicVideoCueSheet {
        val shots = song.sections.mapIndexed { i, sec ->
            MusicVideoShot(
                shotNumber = i + 1,
                startMs = sec.startMs,
                endMs = sec.endMs,
                sceneDescription = "${song.mood.displayName} ${song.genre.displayName} stage/landscape visual for ${sec.label}.",
                characterAction = "Lead performer matches ${song.bpm} BPM cadence.",
                lipSyncLyricLine = sec.lyrics.lines().firstOrNull().orEmpty(),
                cameraMovement = when (i % 3) {
                    0 -> "Slow dolly-in wide establishing shot"
                    1 -> "Dynamic gimbal tracking medium close-up"
                    else -> "Crane pull-back golden hour silhouette"
                }
            )
        }
        return MusicVideoCueSheet(songId = song.id, songTitle = song.title, language = song.language, shots = shots)
    }
}
