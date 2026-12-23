package com.example.movietransform73

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

/**
 * Structured edit mutation compiled from an owner's natural-language direction.
 */
data class NaturalLanguageEditCommand(
    val modelUsed: String,
    val summary: String,
    val targetRoles: List<CharacterRole>,
    val enableFaceReplacement: Boolean,
    val enableFullBodyReplacement: Boolean,
    val enableCostumeChange: Boolean,
    val enableHairStyleChange: Boolean,
    val enableBackgroundReplacement: Boolean,
    val backgroundPrompt: String,
    val enableMotionTracking: Boolean,
    val enableLipSyncAlignment: Boolean,
    val preserveOriginalActingMovements: Boolean,
    val preferredLanguage: DialogueLanguage?
)

/**
 * Natural-language Movie Director backed by Firebase AI Logic (`Firebase.ai` — no API key).
 * Converts instructions such as:
 * "Replace the original hero with my uploaded character in every scene, preserve the original
 * acting movements, and use my authorized voice recording for the new dialogue."
 * into a structured [NaturalLanguageEditCommand] checked against [MovieTransformationSafetyGate].
 */
class MovieNaturalLanguageDirector {

    companion object {
        private const val TAG = "MovieNLDirector"
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
        )
    }

    private val commandSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Concise confirmation of the parsed edit command"),
            "targetRoles" to Schema.array(
                items = Schema.enumeration(listOf("HERO", "HEROINE", "VILLAIN", "SUPPORTING", "BACKGROUND")),
                description = "Character roles affected by the instruction"
            ),
            "enableFaceReplacement" to Schema.boolean(),
            "enableFullBodyReplacement" to Schema.boolean(),
            "enableCostumeChange" to Schema.boolean(),
            "enableHairStyleChange" to Schema.boolean(),
            "enableBackgroundReplacement" to Schema.boolean(),
            "backgroundPrompt" to Schema.string(description = "New background description if requested, else empty"),
            "enableMotionTracking" to Schema.boolean(),
            "enableLipSyncAlignment" to Schema.boolean(),
            "preserveOriginalActingMovements" to Schema.boolean(),
            "preferredLanguage" to Schema.enumeration(listOf("NONE", "HINDI", "ENGLISH", "ODIA"))
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = commandSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

    suspend fun parseInstruction(
        instruction: String,
        project: TransformationProject
    ): Result<NaturalLanguageEditCommand> {
        val clean = instruction.trim()
        if (clean.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a modification instruction first."))
        }
        // Check instruction text against hard safety rules immediately before calling the model.
        val probeProject = project.copy(
            vfxConfig = project.vfxConfig.copy(
                backgroundPrompt = "${project.vfxConfig.backgroundPrompt} $clean"
            )
        )
        val safety = MovieTransformationSafetyGate.evaluate(probeProject)
        val policyViolation = safety.blockers.firstOrNull { it.startsWith("Policy violation:") }
        if (policyViolation != null) {
            return Result.failure(IllegalStateException(policyViolation))
        }

        val prompt = buildString {
            appendLine("Parse the film owner's natural-language movie transformation instruction into JSON.")
            appendLine("Project Title: ${project.title}")
            appendLine("Instruction: $clean")
        }

        return try {
            val (modelName, jsonStr) = runWithFallback { model, name ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                name to buffer.toString()
            }
            if (jsonStr.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty edit command."))
            }
            Result.success(parseCommandJson(jsonStr, modelName))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "NL director timed out", e)
            Result.failure(IllegalStateException("Command parsing timed out. Please retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "NL director failed", e)
            Result.failure(e)
        }
    }

    internal fun parseCommandJson(rawJson: String, modelUsed: String): NaturalLanguageEditCommand {
        val obj = JSONObject(rawJson)
        val rolesArr = obj.optJSONArray("targetRoles")
        val roles = buildList {
            if (rolesArr != null) {
                for (i in 0 until rolesArr.length()) {
                    val code = rolesArr.optString(i)
                    runCatching { CharacterRole.valueOf(code) }.getOrNull()?.let { add(it) }
                }
            }
        }
        val langCode = obj.optString("preferredLanguage", "NONE")
        val lang = when (langCode) {
            "HINDI" -> DialogueLanguage.HINDI
            "ENGLISH" -> DialogueLanguage.ENGLISH
            "ODIA" -> DialogueLanguage.ODIA
            else -> null
        }
        return NaturalLanguageEditCommand(
            modelUsed = modelUsed,
            summary = obj.optString("summary"),
            targetRoles = roles,
            enableFaceReplacement = obj.optBoolean("enableFaceReplacement", false),
            enableFullBodyReplacement = obj.optBoolean("enableFullBodyReplacement", false),
            enableCostumeChange = obj.optBoolean("enableCostumeChange", false),
            enableHairStyleChange = obj.optBoolean("enableHairStyleChange", false),
            enableBackgroundReplacement = obj.optBoolean("enableBackgroundReplacement", false),
            backgroundPrompt = obj.optString("backgroundPrompt"),
            enableMotionTracking = obj.optBoolean("enableMotionTracking", true),
            enableLipSyncAlignment = obj.optBoolean("enableLipSyncAlignment", false),
            preserveOriginalActingMovements = obj.optBoolean("preserveOriginalActingMovements", true),
            preferredLanguage = lang
        )
    }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel, PRIMARY_MODEL) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary NL model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary NL model hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel, FALLBACK_MODEL) }
    }
}
