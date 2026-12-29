package com.example.mayavinextgen

import android.util.Log
import com.example.ai.providers.GeminiModelFallbackPolicy
import com.example.companyos.OwnerAuthorityPolicyClassifier
import com.example.finance47.Phase47PaymentSecurityGuard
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

private const val TAG = "MayaviNextGenAI"

sealed class MayaviAiResult<out T> {
    data class Success<T>(val data: T, val modelUsed: String) : MayaviAiResult<T>()
    data class BlockedByPolicy(val reason: String) : MayaviAiResult<Nothing>()
    data class Unavailable(val reason: String) : MayaviAiResult<Nothing>()
    data class Error(val message: String) : MayaviAiResult<Nothing>()
}

/**
 * Real Firebase AI Logic (Gemini) service for the Mayavi All-Rounder Creative Idea Maker
 * and strategic decision trade-off analysis.
 *
 * Strictly honest:
 * - Zero API keys hardcoded.
 * - Uses [GeminiModelFallbackPolicy] matching the rest of BIKASH AI STUDIO.
 * - Never returns fake/mock strings disguised as Gemini output.
 * - Blocks OTP/PIN/CVV leaks and enforces Owner Approval Gates before running prompts.
 */
class GeminiMayaviIdeaAndDecisionService {

    private val allowedStudioRoutes = setOf(
        "AI_DIRECTOR_CONSOLE",
        "CINEMATOGRAPHY",
        "STORYBOARD",
        "VFX_ROOM",
        "MUSIC_STUDIO",
        "SCRIPT_TO_CINEMA",
        "SERIAL_TV_NETWORK",
        "PHASE25_MOVIE_ORCHESTRATOR",
        "MOVIE_TRANSFORMATION_STUDIO",
        "GLOBAL_PREMIERE",
        "MARKETING_REVENUE",
        "TREASURY_M68",
        "EMPIRE_OS",
        "PAABXSTREEM_OTT",
        "GLOBAL_PARTNERSHIPS"
    )

    private fun createStructuredModel(modelName: String, schema: Schema, maxTokens: Int = 4096): GenerativeModel =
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

    private suspend fun executeStructured(prompt: String, schema: Schema): Pair<String, String> {
        var activeModel = GeminiModelFallbackPolicy.PRIMARY_MODEL
        var lastError: Throwable? = null
        for (attempt in 1..2) {
            val timeoutMs = if (attempt == 1) {
                GeminiModelFallbackPolicy.PRIMARY_TIMEOUT_MS
            } else {
                GeminiModelFallbackPolicy.FALLBACK_TIMEOUT_MS
            }
            try {
                val model = createStructuredModel(activeModel, schema)
                val response = withTimeout(timeoutMs) { model.generateContent(prompt) }
                val text = response.text.orEmpty().trim()
                if (text.isBlank()) throw IllegalStateException("Gemini ($activeModel) returned empty output.")
                return text to activeModel
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                lastError = e
                val fallback = GeminiModelFallbackPolicy.fallbackModelFor(activeModel)
                if (attempt == 1 && fallback != null) {
                    Log.w(TAG, "$activeModel timed out; falling back to $fallback")
                    activeModel = fallback
                    continue
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                lastError = e
                val fallback = GeminiModelFallbackPolicy.fallbackModelFor(activeModel)
                if (attempt == 1 && fallback != null) {
                    Log.w(TAG, "$activeModel failed (${e.message}); falling back to $fallback")
                    activeModel = fallback
                    continue
                }
                break
            }
        }
        throw lastError ?: IllegalStateException("Firebase AI Logic unavailable.")
    }

    suspend fun generateCreativeIdeas(
        domain: CreativeDomain,
        promptText: String,
        languageCode: String,
        sensorContextSummary: String
    ): MayaviAiResult<CreativeIdeaBatch> = withContext(Dispatchers.IO) {
        val cleanPrompt = promptText.trim()
        if (cleanPrompt.isBlank()) {
            return@withContext MayaviAiResult.Error("कृपया आइडिया विषय लिखें / Please enter an idea topic.")
        }
        if (Phase47PaymentSecurityGuard.containsProhibitedBankingOrPaymentSecret(cleanPrompt)) {
            return@withContext MayaviAiResult.BlockedByPolicy("BLOCKED: Credentials, OTPs, PINs, or payment secrets are prohibited.")
        }
        val policy = OwnerAuthorityPolicyClassifier.classify(cleanPrompt)
        if (policy.hardBlock != null) {
            return@withContext MayaviAiResult.BlockedByPolicy(policy.matchedReason)
        }
        if (!CinemaFirebaseInitializer.isDefaultFirebaseAppInitialized()) {
            return@withContext MayaviAiResult.Unavailable("Firebase AI Logic इस एनवायरनमेंट में उपलब्ध नहीं है (ऑफ़लाइन या अनकन्फ़िगर्ड)।")
        }

        val languageLabel = when (languageCode.lowercase()) {
            "hi" -> "Hindi (Devanagari script)"
            "or" -> "Odia (Odia script)"
            else -> "English"
        }

        val schema = Schema.obj(
            properties = mapOf(
                "ideas" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "title" to Schema.string(),
                            "logline" to Schema.string(),
                            "visualOrSoundHook" to Schema.string(),
                            "zeroCostExecutionStep" to Schema.string(),
                            "suggestedRouteId" to Schema.string()
                        )
                    )
                )
            )
        )

        val fullPrompt = buildString {
            appendLine("You are the Creative Idea Maker & All-Rounder AI Director for BIKASH AI STUDIO.")
            appendLine("Strict rules: ZERO_COST_CAP = ₹0.00. Never invent fake revenue, fake live hardware, or claim 'world's first' without proof.")
            appendLine("Domain: ${domain.titleEn} | Output Language: $languageLabel")
            appendLine("Device Sensor Context (optional creative inspiration): $sensorContextSummary")
            appendLine("User Creative Brief: $cleanPrompt")
            appendLine("Return exactly 3 original, realistic, high-impact concepts in JSON matching the schema.")
            appendLine("Choose suggestedRouteId ONLY from: ${allowedStudioRoutes.joinToString(", ")}.")
        }

        try {
            val (jsonText, modelUsed) = executeStructured(fullPrompt, schema)
            val arr = JSONObject(jsonText).optJSONArray("ideas") ?: JSONArray()
            val ideas = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val rawRoute = obj.optString("suggestedRouteId").trim().uppercase()
                    val safeRoute = if (rawRoute in allowedStudioRoutes) rawRoute else domain.defaultRouteId
                    val title = obj.optString("title").trim()
                    if (title.isNotEmpty()) {
                        add(
                            CreativeIdea(
                                title = title,
                                logline = obj.optString("logline").trim(),
                                visualOrSoundHook = obj.optString("visualOrSoundHook").trim(),
                                zeroCostExecutionStep = obj.optString("zeroCostExecutionStep").trim(),
                                suggestedRouteId = safeRoute
                            )
                        )
                    }
                }
            }
            if (ideas.isEmpty()) {
                MayaviAiResult.Error("Gemini returned no structured ideas. Please try refining your prompt.")
            } else {
                MayaviAiResult.Success(
                    data = CreativeIdeaBatch(
                        domain = domain,
                        languageCode = languageCode,
                        modelUsed = modelUsed,
                        sensorContextNote = sensorContextSummary,
                        ideas = ideas
                    ),
                    modelUsed = modelUsed
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            MayaviAiResult.Error("Firebase AI Logic error: ${e.message ?: "Request failed"}")
        }
    }

    suspend fun explainDecisionWithGemini(
        matrixResult: DecisionMatrixResult,
        languageCode: String
    ): MayaviAiResult<String> = withContext(Dispatchers.IO) {
        if (matrixResult.rankings.isEmpty()) {
            return@withContext MayaviAiResult.Error("Add options before requesting AI reasoning.")
        }
        val combinedText = "${matrixResult.question} ${matrixResult.rankings.joinToString(" ") { it.label }}"
        if (Phase47PaymentSecurityGuard.containsProhibitedBankingOrPaymentSecret(combinedText)) {
            return@withContext MayaviAiResult.BlockedByPolicy("BLOCKED: Prohibited secret detected in decision prompt.")
        }
        if (!CinemaFirebaseInitializer.isDefaultFirebaseAppInitialized()) {
            return@withContext MayaviAiResult.Unavailable("Firebase AI Logic unavailable. Local weighted matrix score above remains valid.")
        }

        val languageLabel = when (languageCode.lowercase()) {
            "hi" -> "Hindi"
            "or" -> "Odia"
            else -> "English"
        }
        val schema = Schema.obj(
            properties = mapOf(
                "analysis" to Schema.string()
            )
        )
        val prompt = buildString {
            appendLine("You are the Strategic Decision Analyst for BIKASH AI STUDIO (Owner: Bikash Kumar Naik, ZERO_COST_CAP = ₹0.00).")
            appendLine("Give a concise, honest trade-off summary in $languageLabel (max 5 sentences). Never bypass Owner approval gates.")
            appendLine("Question: ${matrixResult.question}")
            appendLine("Verdict Code: ${matrixResult.verdictCode}")
            matrixResult.rankings.forEach {
                appendLine("#${it.rank} ${it.label}: ${"%.1f".format(it.weightedScoreOutOf100)}/100, cost=INR ${"%.2f".format(it.estimatedCostInr)}, status=${it.policyStatus}")
            }
        }
        try {
            val (jsonText, modelUsed) = executeStructured(prompt, schema)
            val analysis = JSONObject(jsonText).optString("analysis").trim()
            if (analysis.isBlank()) {
                MayaviAiResult.Error("Gemini returned empty analysis.")
            } else {
                MayaviAiResult.Success(analysis, modelUsed)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            MayaviAiResult.Error("AI analysis failed: ${e.message ?: "Unknown error"}")
        }
    }
}
