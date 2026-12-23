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
 * Gemini-powered structured JSON movie transformation planner using Firebase AI Logic
 * (`Firebase.ai` — no API key required).
 *
 * Uses `gemini-4-hydrogen` (`ThinkingLevel.LOW`) as primary with automatic split-timeout
 * failover (`25_000L` primary -> `35_000L` fallback) to `gemini-3.5-flash-lite`
 * (`ThinkingLevel.MINIMAL`) strictly on transient errors (timeouts, 429, 503, 504).
 * Surfaces authentic errors — never returns hardcoded mock plans.
 */
class MovieTransformationPlanner {

    companion object {
        private const val TAG = "MovieTransformPlanner"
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

    private val scenePlanSchema = Schema.obj(
        properties = mapOf(
            "sceneNumber" to Schema.integer(description = "1-based scene number"),
            "characterDirective" to Schema.string(description = "Identity/appearance/continuity instructions for assigned characters"),
            "costumeAndHairDirective" to Schema.string(description = "Clothing, hairstyle, and continuity rules"),
            "lightingAndColorNote" to Schema.string(description = "Lighting compatibility and color grade adjustments"),
            "vfxAndMotionNote" to Schema.string(description = "Motion tracking, camera match, and VFX layers"),
            "audioLipSyncNote" to Schema.string(description = "Hindi/English/Odia voice track and lip-sync cues"),
            "recommendedGpuModel" to Schema.string(description = "Open-source zero-cost Colab/Kaggle model pipeline"),
            "estimatedGpuMinutes" to Schema.integer(description = "Estimated T4 GPU processing minutes for this scene")
        )
    )

    private val planSchema = Schema.obj(
        properties = mapOf(
            "projectSummary" to Schema.string(description = "Concise production plan summary"),
            "continuityStrategy" to Schema.string(description = "Cross-scene facial, body, clothing, and lighting continuity plan"),
            "gpuBatchStrategy" to Schema.string(description = "Zero-cost Colab/Kaggle scene-splitting and resume-checkpoint plan"),
            "safetyAuditNote" to Schema.string(description = "Confirmation of consent, adult-only, and synthetic media labeling rules"),
            "scenePlans" to Schema.array(items = scenePlanSchema, description = "Ordered transformation plans per scene")
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = planSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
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

    suspend fun generateTransformationPlan(
        project: TransformationProject,
        onStreamChunk: (String) -> Unit = {}
    ): Result<TransformationAiPlan> {
        val safety = MovieTransformationSafetyGate.evaluate(project)
        if (!safety.isAllowed) {
            return Result.failure(
                IllegalStateException("Safety gate blocked AI planning: ${safety.blockers.first()}")
            )
        }

        val prompt = buildPrompt(project)
        return try {
            val (modelName, rawJson) = runWithFallback { model, name ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onStreamChunk(buffer.toString())
                    }
                }
                name to buffer.toString()
            }

            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("Firebase AI returned an empty transformation plan."))
            }

            Result.success(parsePlanJson(rawJson, modelName))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI transformation plan timed out", e)
            Result.failure(IllegalStateException("AI transformation plan timed out. Check network and retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI transformation planning failed", e)
            Result.failure(e)
        }
    }

    internal fun buildPrompt(project: TransformationProject): String = buildString {
        val media = project.mediaInfo
        appendLine("You are the Adya Supreme Movie Transformation Director.")
        appendLine("Generate a precise, zero-cost, open-source GPU transformation plan (INR 0.00 cap).")
        appendLine("Enforce strict ethical compliance: consented adult subjects only, mandatory synthetic media labeling.")
        appendLine("Project Title: ${project.title}")
        if (media != null) {
            appendLine("Source Media: ${media.fileName} | ${media.width}x${media.height} | ${media.durationMs}ms | Video=${media.videoCodec} | Audio=${media.audioCodec}")
        }
        appendLine("Detected Scenes (${project.scenes.size}):")
        project.scenes.forEach { s ->
            appendLine("- Scene ${s.sceneNumber}: ${s.startMs}ms..${s.endMs}ms (${s.lightingSummary}, method=${s.detectionMethod})")
        }
        appendLine("Character Assignments:")
        project.characters.filter { it.referencePhotos.isNotEmpty() || it.appearanceNotes.isNotBlank() }.forEach { c ->
            appendLine(
                "- ${c.role.displayName} '${c.name}': scope=${c.replacementScope.label}, refs=${c.referencePhotos.size}, " +
                    "costume='${c.costumePrompt}', hair='${c.hairStylePrompt}', " +
                    "continuity(face=${c.continuityRules.preserveFacialConsistency},body=${c.continuityRules.preserveBodyAppearance}," +
                    "cloth=${c.continuityRules.preserveClothingContinuity},light=${c.continuityRules.preserveLightingCompatibility})"
            )
        }
        appendLine("Motion Clips: ${project.motionClips.size} | Voice Tracks: ${project.voiceTracks.size} (${project.voiceTracks.joinToString { it.language.displayName }})")
        appendLine("VFX Toggles: face=${project.vfxConfig.enableFaceReplacement}, fullBody=${project.vfxConfig.enableFullBodyReplacement}, costume=${project.vfxConfig.enableCostumeChange}, hair=${project.vfxConfig.enableHairStyleChange}, bg=${project.vfxConfig.enableBackgroundReplacement}, lipSync=${project.vfxConfig.enableLipSyncAlignment}")
        appendLine("Recommend open-source Colab/Kaggle T4 models such as LivePortrait, InsightFace/InSwapper (consented only), ControlNet, MimicMotion, Wan2.1, and FFmpeg assembly.")
    }

    internal fun parsePlanJson(rawJson: String, modelUsed: String): TransformationAiPlan {
        val obj = JSONObject(rawJson)
        val sceneArray = obj.optJSONArray("scenePlans")
        val scenePlans = buildList {
            if (sceneArray != null) {
                for (i in 0 until sceneArray.length()) {
                    val s = sceneArray.optJSONObject(i) ?: continue
                    add(
                        TransformationScenePlan(
                            sceneNumber = s.optInt("sceneNumber", i + 1),
                            characterDirective = s.optString("characterDirective"),
                            costumeAndHairDirective = s.optString("costumeAndHairDirective"),
                            lightingAndColorNote = s.optString("lightingAndColorNote"),
                            vfxAndMotionNote = s.optString("vfxAndMotionNote"),
                            audioLipSyncNote = s.optString("audioLipSyncNote"),
                            recommendedGpuModel = s.optString("recommendedGpuModel"),
                            estimatedGpuMinutes = s.optInt("estimatedGpuMinutes", 5).coerceAtLeast(1)
                        )
                    )
                }
            }
        }
        return TransformationAiPlan(
            modelUsed = modelUsed,
            projectSummary = obj.optString("projectSummary"),
            continuityStrategy = obj.optString("continuityStrategy"),
            gpuBatchStrategy = obj.optString("gpuBatchStrategy"),
            safetyAuditNote = obj.optString("safetyAuditNote"),
            scenePlans = scenePlans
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
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary model transient failure; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel, FALLBACK_MODEL) }
    }
}
