package com.example.captions77

import android.util.Log
import com.example.ai.providers.GeminiModelFallbackPolicy
import com.example.util.CinemaFirebaseInitializer
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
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
import java.io.File

private const val TAG = "MultilingualCaptionAI"
private const val MAX_INLINE_AUDIO_BYTES = 18 * 1024 * 1024L

/**
 * Genuine Firebase AI Logic service for Module 77:
 * - Multimodal audio transcription & speaker/timestamp caption generation
 * - 9+ language subtitle translation preserving meaning, names, and timing
 * - Platform-specific social media caption, hashtag, keyword & ad copy generator
 * - Honest performance optimization (never fabricates analytics or revenue!)
 *
 * Uses zero-key Firebase AI Logic + App Check (gemini-4-hydrogen LOW -> gemini-3.5-flash-lite MINIMAL).
 * ZERO_COST_CAP = ₹0.00.
 */
class GeminiMultilingualCaptionService {

    private fun createStructuredModel(
        modelName: String,
        schema: Schema,
        maxTokens: Int = 8192
    ): GenerativeModel = Firebase.ai.generativeModel(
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

    private suspend fun executeWithFallback(
        schema: Schema,
        maxTokens: Int = 8192,
        block: suspend (GenerativeModel) -> String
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
                val raw = withTimeout(timeoutMs) { block(model) }
                if (raw.isBlank()) {
                    throw IllegalStateException("Gemini ($activeModel) returned an empty response.")
                }
                return raw to activeModel
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                lastError = e
                val fallback = GeminiModelFallbackPolicy.fallbackModelFor(activeModel)
                if (attempt == 1 && fallback != null) {
                    Log.w(TAG, "Primary model $activeModel timed out; falling back to $fallback")
                    activeModel = fallback
                    continue
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                val fallback = GeminiModelFallbackPolicy.fallbackModelFor(activeModel)
                if (attempt == 1 && fallback != null && GeminiModelFallbackPolicy.isModelFallbackEligible(e)) {
                    Log.w(TAG, "Transient failure on $activeModel; falling back to $fallback")
                    activeModel = fallback
                    continue
                }
                throw e
            }
        }
        throw lastError ?: IllegalStateException("Firebase AI Logic request failed.")
    }

    private fun subtitleTrackSchema(): Schema = Schema.obj(
        properties = mapOf(
            "detectedLanguageCode" to Schema.string(description = "ISO-639-1 code such as hi, en, or, ko, ja, zh, es, fr, ar"),
            "detectedLanguageName" to Schema.string(),
            "cues" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "index" to Schema.integer(),
                        "startMs" to Schema.integer(),
                        "endMs" to Schema.integer(),
                        "speaker" to Schema.string(),
                        "text" to Schema.string()
                    )
                )
            )
        )
    )

    suspend fun transcribeAudioToSubtitles(
        audioFile: File,
        mimeType: String,
        trackTitle: String,
        hintLanguage: String = "Auto-detect"
    ): Result<SubtitleTrack> = withContext(Dispatchers.IO) {
        if (!CinemaFirebaseInitializer.isDefaultFirebaseAppInitialized()) {
            return@withContext Result.failure(
                IllegalStateException("API NOT CONFIGURED: Default FirebaseApp is not initialized. Launch on an authorized Android device with App Check.")
            )
        }
        if (!audioFile.exists() || audioFile.length() == 0L) {
            return@withContext Result.failure(IllegalArgumentException("Audio file is missing or empty."))
        }
        if (audioFile.length() > MAX_INLINE_AUDIO_BYTES) {
            return@withContext Result.failure(
                IllegalArgumentException("Audio file (${audioFile.length() / (1024 * 1024)}MB) exceeds 18MB inline multimodal limit. Trim clip first.")
            )
        }
        try {
            val bytes = audioFile.readBytes()
            val promptContent = content {
                inlineData(bytes, mimeType.ifBlank { "audio/mp4" })
                text(
                    """
                    Transcribe this spoken audio accurately into synchronized subtitle cues.
                    Language hint: $hintLanguage.
                    Detect spoken language, add proper punctuation, identify speakers (Speaker 1, Speaker 2, etc.) when distinct voices appear, and generate realistic millisecond timestamps (startMs < endMs, no overlaps).
                    Keep each cue concise (<= 2 lines, <= 21 chars/sec). Do not invent dialogue that is not spoken.
                    """.trimIndent()
                )
            }
            val (rawJson, modelUsed) = executeWithFallback(subtitleTrackSchema(), maxTokens = 8192) { model ->
                val sb = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    chunk.text?.let { sb.append(it) }
                }
                sb.toString().trim()
            }
            val json = JSONObject(rawJson)
            val langCode = json.optString("detectedLanguageCode", "und").ifBlank { "und" }
            val langName = json.optString("detectedLanguageName", langCode).ifBlank { langCode }
            val cuesArr = json.optJSONArray("cues") ?: JSONArray()
            val cues = (0 until cuesArr.length()).map { i ->
                val obj = cuesArr.getJSONObject(i)
                SubtitleCue(
                    index = obj.optInt("index", i + 1),
                    startMs = obj.optLong("startMs", 0L).coerceAtLeast(0L),
                    endMs = obj.optLong("endMs", 1000L).coerceAtLeast(1L),
                    speaker = obj.optString("speaker", ""),
                    text = obj.optString("text", "").trim(),
                    languageCode = langCode
                )
            }.filter { it.text.isNotBlank() }
            if (cues.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("No speech dialogue was transcribed from audio."))
            }
            Result.success(
                SubtitleTrack(
                    trackId = "cap-${System.currentTimeMillis()}-$langCode",
                    title = trackTitle,
                    languageCode = langCode,
                    languageName = langName,
                    cues = cues,
                    sourceMethod = "Firebase AI Logic Audio Transcription ($modelUsed)"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Audio transcription failed", e)
            Result.failure(e)
        }
    }

    suspend fun translateSubtitleTrack(
        sourceTrack: SubtitleTrack,
        targetLanguage: CaptionLanguage
    ): Result<SubtitleTrack> = withContext(Dispatchers.IO) {
        if (!CinemaFirebaseInitializer.isDefaultFirebaseAppInitialized()) {
            return@withContext Result.failure(
                IllegalStateException("API NOT CONFIGURED: Firebase AI Logic is not initialized in this runtime.")
            )
        }
        if (sourceTrack.cues.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Source subtitle track has no cues to translate."))
        }
        try {
            val cuesPayload = JSONArray()
            sourceTrack.cues.forEach { cue ->
                cuesPayload.put(
                    JSONObject().apply {
                        put("index", cue.index)
                        put("startMs", cue.startMs)
                        put("endMs", cue.endMs)
                        put("speaker", cue.speaker)
                        put("text", cue.text)
                    }
                )
            }
            val prompt = """
                Translate the following subtitle cues from ${sourceTrack.languageName} (${sourceTrack.languageCode})
                into natural, localized ${targetLanguage.displayName} (${targetLanguage.nativeName}, code: ${targetLanguage.code}).
                RULES:
                1. Preserve the EXACT cue count (${sourceTrack.cues.size}), index, startMs, endMs, and speaker values.
                2. Preserve proper nouns (like Bikash AI Studio, Adya, PaAbXstreem) accurately.
                3. Keep phrasing natural for subtitle reading speed (concise, idiomatic, accurate punctuation).
                4. Return ONLY structured JSON matching the schema.

                Source cues JSON:
                $cuesPayload
            """.trimIndent()

            val (rawJson, modelUsed) = executeWithFallback(subtitleTrackSchema(), maxTokens = 8192) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { sb.append(it) }
                }
                sb.toString().trim()
            }
            val json = JSONObject(rawJson)
            val arr = json.optJSONArray("cues") ?: JSONArray()
            if (arr.length() == 0) {
                return@withContext Result.failure(IllegalStateException("Gemini returned empty translated cues for ${targetLanguage.displayName}."))
            }
            val translated = (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val fallbackCue = sourceTrack.cues.getOrNull(i)
                SubtitleCue(
                    index = fallbackCue?.index ?: obj.optInt("index", i + 1),
                    startMs = fallbackCue?.startMs ?: obj.optLong("startMs", 0L),
                    endMs = fallbackCue?.endMs ?: obj.optLong("endMs", 1000L),
                    speaker = fallbackCue?.speaker ?: obj.optString("speaker", ""),
                    text = obj.optString("text", "").trim(),
                    languageCode = targetLanguage.code
                )
            }
            Result.success(
                SubtitleTrack(
                    trackId = "tr-${sourceTrack.trackId}-${targetLanguage.code}",
                    title = "${sourceTrack.title} (${targetLanguage.displayName})",
                    languageCode = targetLanguage.code,
                    languageName = targetLanguage.displayName,
                    cues = translated,
                    sourceMethod = "Firebase AI Logic Translation ($modelUsed)",
                    isRtl = targetLanguage.isRtl
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Subtitle translation failed for ${targetLanguage.code}", e)
            Result.failure(e)
        }
    }

    suspend fun generateSocialCaptions(
        movieTitle: String,
        transcriptOrSynopsis: String,
        targetLanguage: CaptionLanguage,
        platforms: List<SocialPlatform> = SocialPlatform.entries
    ): Result<List<SocialCaptionBundle>> = withContext(Dispatchers.IO) {
        if (!CinemaFirebaseInitializer.isDefaultFirebaseAppInitialized()) {
            return@withContext Result.failure(
                IllegalStateException("API NOT CONFIGURED: Firebase AI Logic is not initialized in this runtime.")
            )
        }
        val cleanTitle = movieTitle.trim()
        val cleanBody = transcriptOrSynopsis.trim()
        if (cleanTitle.isBlank() || cleanBody.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Movie title and content/transcript are required."))
        }
        val schema = Schema.obj(
            properties = mapOf(
                "bundles" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "platform" to Schema.string(description = "YOUTUBE, INSTAGRAM, FACEBOOK, TIKTOK, or X"),
                            "title" to Schema.string(),
                            "caption" to Schema.string(),
                            "description" to Schema.string(),
                            "hashtags" to Schema.array(items = Schema.string()),
                            "keywords" to Schema.array(items = Schema.string()),
                            "promotionalAdCopy" to Schema.string()
                        )
                    )
                )
            )
        )
        val platformList = platforms.joinToString(", ") { "${it.name} (max ${it.maxCaptionChars} chars)" }
        val prompt = """
            Generate localized, policy-compliant organic social media marketing captions in ${targetLanguage.displayName} (${targetLanguage.nativeName})
            for the following cinema release.
            Film Title: $cleanTitle
            Transcript / Synopsis: $cleanBody
            Platforms: $platformList
            COMPLIANCE RULES:
            - Strictly family-friendly/general audience advertising copy (exclude any explicit/adult content).
            - No fake claims of awards, download counts, reviews, or revenue.
            - Keep X captions strictly <= 280 characters.
            - Return valid structured JSON matching the schema.
        """.trimIndent()
        try {
            val (rawJson, modelUsed) = executeWithFallback(schema, maxTokens = 8192) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { sb.append(it) }
                }
                sb.toString().trim()
            }
            val arr = JSONObject(rawJson).optJSONArray("bundles") ?: JSONArray()
            val bundles = (0 until arr.length()).mapNotNull { i ->
                val obj = arr.getJSONObject(i)
                val platformName = obj.optString("platform").uppercase()
                val platform = SocialPlatform.entries.firstOrNull { it.name == platformName } ?: return@mapNotNull null
                val rawCaption = obj.optString("caption", "").trim()
                val clampedCaption = if (platform == SocialPlatform.X && rawCaption.length > 280) {
                    rawCaption.take(277) + "..."
                } else rawCaption
                val tagsArr = obj.optJSONArray("hashtags") ?: JSONArray()
                val kwArr = obj.optJSONArray("keywords") ?: JSONArray()
                SocialCaptionBundle(
                    platform = platform,
                    languageCode = targetLanguage.code,
                    title = obj.optString("title", cleanTitle).trim(),
                    caption = clampedCaption,
                    description = obj.optString("description", "").trim(),
                    hashtags = (0 until tagsArr.length()).map { tagsArr.getString(it).trim() }.filter { it.isNotBlank() },
                    keywords = (0 until kwArr.length()).map { kwArr.getString(it).trim() }.filter { it.isNotBlank() },
                    promotionalAdCopy = obj.optString("promotionalAdCopy", "").trim(),
                    generatedByModel = modelUsed
                )
            }
            if (bundles.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("Gemini returned zero social caption bundles."))
            }
            Result.success(bundles)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Social caption generation failed", e)
            Result.failure(e)
        }
    }

    /**
     * Produces honest performance insights strictly from verified connected analytics snapshots.
     * Never invents views, watch time, downloads, conversion rates, or revenue.
     */
    fun buildHonestOptimizationReport(
        snapshots: List<PlatformAnalyticsSnapshot>,
        preparedLanguages: List<String>
    ): PerformanceOptimizationReport {
        val connected = snapshots.filter { it.accountAuthorized && it.connectionStatus == "CONNECTED" }
        if (connected.isEmpty()) {
            return PerformanceOptimizationReport(
                status = "AWAITING_AUTHORIZED_ANALYTICS_APIS",
                hasLiveVerifiedAnalytics = false,
                successfulLanguages = emptyList(),
                captionRecommendations = listOf(
                    "Connect YouTube Data/Analytics API (OAuth 2.0) to unlock real watch-time & retention optimization.",
                    "Keep bilingual/localized SRT + VTT subtitles ready (${preparedLanguages.joinToString(", ")}) before premiere upload."
                ),
                titleAndThumbnailRecommendations = listOf(
                    "Run real A/B title & thumbnail tests only after YouTube Studio / Meta Insights OAuth is authorized.",
                    "Use concise <= 60-character localized titles for mobile discovery."
                ),
                scheduleRecommendations = listOf(
                    "Zero paid campaigns active (ZERO_COST_CAP = ₹0.00). Publish max 1 organic post/platform/day with >= 18h spacing.",
                    "No fake engagement, bots, or fabricated download claims permitted."
                ),
                costInr = 0.0
            )
        }
        val rankedByRetention = connected
            .sortedByDescending { it.audienceRetentionPercent ?: 0.0 }
        val topPlatform = rankedByRetention.first()
        return PerformanceOptimizationReport(
            status = "ANALYZED_LIVE_AUTHORIZED_DATA",
            hasLiveVerifiedAnalytics = true,
            successfulLanguages = preparedLanguages,
            captionRecommendations = listOf(
                "Top verified platform by retention: ${topPlatform.platform.displayName} (${topPlatform.views} views, ${topPlatform.watchTimeMinutes} min watch time)."
            ),
            titleAndThumbnailRecommendations = listOf(
                "Prioritize localized hook testing on ${topPlatform.platform.displayName} where CTR is ${topPlatform.clickThroughRatePercent ?: 0.0}%."
            ),
            scheduleRecommendations = listOf(
                "Maintain organic cadence respecting platform rate limits and owner spend approval (current spend ₹${connected.sumOf { it.adSpendInr }})."
            ),
            costInr = connected.sumOf { it.adSpendInr }
        )
    }

    companion object {
        fun defaultDisconnectedSnapshots(): List<PlatformAnalyticsSnapshot> =
            SocialPlatform.entries.map { platform ->
                PlatformAnalyticsSnapshot(
                    platform = platform,
                    connectionStatus = "NOT_CONNECTED",
                    accountAuthorized = false,
                    blockerReason = when (platform) {
                        SocialPlatform.YOUTUBE -> "YouTube Analytics API OAuth 2.0 not authorized."
                        SocialPlatform.INSTAGRAM -> "Meta Graph API Insights OAuth 2.0 not authorized."
                        SocialPlatform.FACEBOOK -> "Meta Graph API Insights OAuth 2.0 not authorized."
                        SocialPlatform.TIKTOK -> "TikTok Display/Research API OAuth 2.0 not authorized."
                        SocialPlatform.X -> "X API v2 Analytics OAuth 2.0 not authorized."
                    }
                )
            }
    }
}
