package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.EditColorGradeEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "AiColorGradeEngine"
const val COLOR_GRADE_MODEL_NAME = "gemini-3.8-flash"

/**
 * Curated film genre inspirations selectable by the filmmaker for Gemini color grading analysis.
 */
enum class ColorGradeFilmGenre(
    val displayName: String,
    val referenceCue: String
) {
    NEO_NOIR_THRILLER(
        displayName = "Neo-Noir Thriller",
        referenceCue = "High-contrast teal shadows, amber tungsten highlights, moody rain reflections"
    ),
    SCI_FI_ANAMORPHIC(
        displayName = "Sci-Fi Anamorphic",
        referenceCue = "Cool steel cyan midtones, crisp silver highlights, deep theatrical blacks"
    ),
    GOLDEN_HOUR_DRAMA(
        displayName = "Golden Hour Drama",
        referenceCue = "Warm amber sunset highlights, natural rich skin tones, gently lifted shadows"
    ),
    CYBERPUNK_NEON(
        displayName = "Cyberpunk Neon",
        referenceCue = "Electric magenta and cyan nocturnal accents, punchy contrast, vivid practicals"
    ),
    ATMOSPHERIC_HORROR(
        displayName = "Atmospheric Horror",
        referenceCue = "Bleach-bypass desaturation, cold emerald-slate shadows, crushed dark falloff"
    ),
    VINTAGE_KODAK_35MM(
        displayName = "35mm Kodak Film",
        referenceCue = "Classic halation warmth, rich organic midtones, gentle filmic shoulder roll-off"
    ),
    BOLLYWOOD_EPIC(
        displayName = "Grand Theatrical Epic",
        referenceCue = "Lush golden warmth, radiant costume saturation, sculpted theatrical contrast"
    ),
    DOCUMENTARY_NATURAL(
        displayName = "Natural Realism",
        referenceCue = "Balanced neutral white balance, authentic skin rendition, clean dynamic range"
    )
}

data class ColorGradeAnalysisRequest(
    val frameBitmap: Bitmap,
    val targetGenres: List<String> = listOf(
        ColorGradeFilmGenre.NEO_NOIR_THRILLER.displayName,
        ColorGradeFilmGenre.SCI_FI_ANAMORPHIC.displayName,
        ColorGradeFilmGenre.GOLDEN_HOUR_DRAMA.displayName
    ),
    val sceneIntent: String = ""
)

data class FrameLightingDiagnosis(
    val currentExposureAssessment: String,
    val dominantColorCast: String,
    val keyLightDirection: String,
    val dynamicRangeNotes: String,
    val lightingRecommendations: List<String>
)

data class ColorGradeAnalysisResult(
    val frameSummary: String,
    val lightingDiagnosis: FrameLightingDiagnosis,
    val presets: List<SuggestedColorGradePreset>,
    val modelUsed: String = COLOR_GRADE_MODEL_NAME
)

/**
 * Abstraction for the AI Cinematic Color Grade engine powered by Gemini Vision.
 */
interface CinematicColorGradeAnalyzer {
    suspend fun analyzeVideoFrame(
        request: ColorGradeAnalysisRequest
    ): Result<ColorGradeAnalysisResult>
}

/**
 * Production implementation backed by Firebase AI Logic (`Firebase.ai`) using `gemini-3.8-flash`
 * multimodal vision and strict `Schema.obj(...)` structured JSON output.
 */
@Singleton
class GeminiCinematicColorGradeEngine @Inject constructor() : CinematicColorGradeAnalyzer {

    private val lightingDiagnosisSchema = Schema.obj(
        properties = mapOf(
            "currentExposureAssessment" to Schema.string(
                description = "Assessment of the frame's current exposure, midtone density, and highlight/shadow clipping"
            ),
            "dominantColorCast" to Schema.string(
                description = "Detected ambient color cast and approximate Kelvin temperature of the source frame"
            ),
            "keyLightDirection" to Schema.string(
                description = "Detected key, fill, and practical/rim light geometry visible in the frame"
            ),
            "dynamicRangeNotes" to Schema.string(
                description = "Headroom available for contrast shaping and shadow recovery"
            ),
            "lightingRecommendations" to Schema.array(
                items = Schema.string(),
                description = "3 specific, actionable cinematographer lighting or re-lighting adjustments for this frame"
            )
        )
    )

    private val presetSchema = Schema.obj(
        properties = mapOf(
            "presetName" to Schema.string(description = "Evocative DI colorist preset name, e.g. Neon Monsoon Teal"),
            "filmGenre" to Schema.string(description = "Primary film genre inspiration for this look"),
            "cinematicInspiration" to Schema.string(description = "Cinematography/film-stock inspiration note"),
            "lightingDirection" to Schema.string(description = "Professional key/fill/rim lighting & practical setup matching this color grade"),
            "lookRationale" to Schema.string(description = "Why these exact tonal and color shifts elevate the analyzed video frame"),
            "colorPaletteHex" to Schema.array(
                items = Schema.string(),
                description = "4 hex color swatches (#RRGGBB) representing shadows, midtones, highlights, and accent tone"
            ),
            "exposure" to Schema.double(description = "Exposure EV offset between -1.2 and +1.2"),
            "contrast" to Schema.double(description = "Contrast multiplier between 0.70 and 1.65 (1.0 is neutral)"),
            "highlights" to Schema.double(description = "Highlights gain between 0.65 and 1.35 (1.0 is neutral)"),
            "shadows" to Schema.double(description = "Shadows lift between 0.65 and 1.35 (1.0 is neutral)"),
            "saturation" to Schema.double(description = "Color saturation multiplier between 0.25 and 1.65 (1.0 is neutral)"),
            "temperature" to Schema.double(description = "Warm/cool temperature shift between -0.75 (cool cyan) and +0.75 (warm amber)"),
            "tint" to Schema.double(description = "Green/magenta tint shift between -0.45 (emerald green) and +0.45 (magenta)"),
            "whiteBalanceKelvin" to Schema.integer(description = "Target white balance color temperature in Kelvin between 2800 and 9000 (6500 neutral)")
        )
    )

    private val colorGradeAnalysisSchema = Schema.obj(
        properties = mapOf(
            "frameSummary" to Schema.string(description = "Concise visual description of subject, environment, and atmosphere in the video frame"),
            "lightingDiagnosis" to lightingDiagnosisSchema,
            "presets" to Schema.array(
                items = presetSchema,
                description = "3 to 4 distinct, production-ready cinematic lighting and color grading presets tailored to the frame and requested film genres"
            )
        )
    )

    private val visionGradeConfig by lazy {
        generationConfig {
            responseMimeType = "application/json"
            responseSchema = colorGradeAnalysisSchema
        }
    }

    override suspend fun analyzeVideoFrame(
        request: ColorGradeAnalysisRequest
    ): Result<ColorGradeAnalysisResult> = withContext(Dispatchers.IO) {
        val selectedGenres = request.targetGenres
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .ifEmpty {
                listOf(
                    ColorGradeFilmGenre.NEO_NOIR_THRILLER.displayName,
                    ColorGradeFilmGenre.SCI_FI_ANAMORPHIC.displayName,
                    ColorGradeFilmGenre.GOLDEN_HOUR_DRAMA.displayName
                )
            }

        val scaledFrame = downscaleForVision(request.frameBitmap, maxDimensionPx = 1024)
        val intentBlock = request.sceneIntent.trim().takeIf { it.isNotBlank() }
            ?.let { "- Director's Mood / Scene Intent: $it" }
            ?: "- Director's Mood / Scene Intent: Elevate theatrical depth, skin tone separation, and cinematic atmosphere."

        val promptText = """
            You are a Senior Hollywood DI Colorist (DaVinci Resolve Master) and Director of Photography.
            Carefully inspect the attached video frame and provide:
            1. A technical lighting diagnosis (exposure, color cast, key/fill light geometry, dynamic range, and 3 actionable lighting adjustments).
            2. ${selectedGenres.size.coerceIn(3, 4)} distinct professional lighting and color grading presets tailored specifically to this video frame and inspired by these film genres:
               ${selectedGenres.joinToString(", ")}.
            $intentBlock

            Numerical Parameter Rules (these drive a real-time ColorMatrix pipeline on the user's frame):
            - exposure: -1.2 to +1.2 (0.0 neutral)
            - contrast: 0.70 to 1.65 (1.0 neutral)
            - highlights: 0.65 to 1.35 (1.0 neutral)
            - shadows: 0.65 to 1.35 (1.0 neutral)
            - saturation: 0.25 to 1.65 (1.0 neutral)
            - temperature: -0.75 (cool blue/teal) to +0.75 (warm gold/amber)
            - tint: -0.45 (green/cyan) to +0.45 (magenta)
            - whiteBalanceKelvin: 2800 to 9000 (6500 neutral)
            Ensure each preset has meaningfully distinct color/tonal values so switching presets visibly transforms the video frame.
        """.trimIndent()

        try {
            val responseText = withTimeout(60_000L) {
                val (response, _) = com.example.ai.providers.GeminiResilientExecutor.generateContentWithFallback(
                    content = content {
                        image(scaledFrame)
                        text(promptText)
                    },
                    primaryModel = COLOR_GRADE_MODEL_NAME,
                    generationConfig = visionGradeConfig
                )
                response.text?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("Gemini returned an empty color grade analysis.")
            }
            Result.success(parseAnalysisJson(responseText, selectedGenres))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Video frame color grade analysis timed out", e)
            Result.failure(Exception("Color grade analysis timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed analyzing video frame with Firebase AI Logic", e)
            Result.failure(e)
        } finally {
            if (scaledFrame !== request.frameBitmap && !scaledFrame.isRecycled) {
                scaledFrame.recycle()
            }
        }
    }

    companion object {
        /**
         * Downscales bitmaps larger than [maxDimensionPx] so inline Gemini multimodal payloads
         * remain compact and fast while preserving color/lighting fidelity.
         */
        fun downscaleForVision(source: Bitmap, maxDimensionPx: Int = 1024): Bitmap {
            val longest = max(source.width, source.height)
            if (longest <= maxDimensionPx || longest <= 0) return source
            val scale = maxDimensionPx.toFloat() / longest.toFloat()
            val targetW = (source.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (source.height * scale).roundToInt().coerceAtLeast(1)
            return Bitmap.createScaledBitmap(source, targetW, targetH, true)
        }

        /**
         * Parses Gemini's raw JSON response (guaranteed valid JSON by `responseSchema`) directly
         * without regex or markdown fence stripping.
         */
        fun parseAnalysisJson(
            jsonString: String,
            fallbackGenres: List<String> = listOf(ColorGradeFilmGenre.NEO_NOIR_THRILLER.displayName)
        ): ColorGradeAnalysisResult {
            val root = JSONObject(jsonString)

            val frameSummary = root.optString("frameSummary").trim()
                .ifBlank { "Analyzed video frame ready for cinematic color grading." }
                .take(800)

            val diagObj = root.optJSONObject("lightingDiagnosis")
            val recommendations = buildList {
                val recArr = diagObj?.optJSONArray("lightingRecommendations")
                if (recArr != null) {
                    for (i in 0 until recArr.length()) {
                        val tip = recArr.optString(i).trim()
                        if (tip.isNotEmpty() && size < 6) {
                            add(tip.take(260))
                        }
                    }
                }
            }
            val diagnosis = FrameLightingDiagnosis(
                currentExposureAssessment = diagObj?.optString("currentExposureAssessment")?.trim()
                    .orEmpty().ifBlank { "Balanced midtone exposure" }.take(300),
                dominantColorCast = diagObj?.optString("dominantColorCast")?.trim()
                    .orEmpty().ifBlank { "Neutral ambient lighting (~6500K)" }.take(240),
                keyLightDirection = diagObj?.optString("keyLightDirection")?.trim()
                    .orEmpty().ifBlank { "Soft directional key light" }.take(240),
                dynamicRangeNotes = diagObj?.optString("dynamicRangeNotes")?.trim()
                    .orEmpty().ifBlank { "Clean tonal separation across shadows and highlights" }.take(300),
                lightingRecommendations = recommendations
            )

            val presets = mutableListOf<SuggestedColorGradePreset>()
            val presetsArr = root.optJSONArray("presets")
            if (presetsArr != null) {
                for (i in 0 until presetsArr.length()) {
                    val obj = presetsArr.optJSONObject(i) ?: continue
                    val fallbackGenre = fallbackGenres.getOrElse(i % fallbackGenres.size.coerceAtLeast(1)) {
                        ColorGradeFilmGenre.NEO_NOIR_THRILLER.displayName
                    }
                    val presetName = obj.optString("presetName").trim()
                        .ifBlank { "$fallbackGenre Look ${i + 1}" }
                        .take(100)
                    val filmGenre = obj.optString("filmGenre").trim()
                        .ifBlank { fallbackGenre }
                        .take(80)

                    val hexSwatches = buildList {
                        val hexArr = obj.optJSONArray("colorPaletteHex")
                        if (hexArr != null) {
                            for (k in 0 until hexArr.length()) {
                                val rawHex = hexArr.optString(k).trim()
                                val normalizedHex = if (rawHex.startsWith("#")) rawHex else "#$rawHex"
                                if (normalizedHex.matches(Regex("^#[0-9A-Fa-f]{6}$")) && size < 5) {
                                    add(normalizedHex.uppercase())
                                }
                            }
                        }
                    }.ifEmpty { listOf("#102030", "#2A5C6B", "#D89A3C", "#F2DFB6") }

                    val presetId = "ai_preset_${i + 1}_${
                        presetName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                    }".take(48)

                    presets.add(
                        SuggestedColorGradePreset(
                            presetId = presetId,
                            presetName = presetName,
                            filmGenre = filmGenre,
                            cinematicInspiration = obj.optString("cinematicInspiration").trim()
                                .ifBlank { "Inspired by $filmGenre theatrical DI pipelines" }
                                .take(240),
                            lightingDirection = obj.optString("lightingDirection").trim()
                                .ifBlank { "Shape key-to-fill contrast ratio with motivated practical accent." }
                                .take(360),
                            lookRationale = obj.optString("lookRationale").trim()
                                .ifBlank { "Balances contrast, warmth, and shadow density for $filmGenre tone." }
                                .take(400),
                            colorPaletteHex = hexSwatches,
                            exposure = obj.optDouble("exposure", 0.0).toFloat().coerceIn(-2.0f, 2.0f),
                            contrast = obj.optDouble("contrast", 1.15).toFloat().coerceIn(0.5f, 2.0f),
                            highlights = obj.optDouble("highlights", 1.0).toFloat().coerceIn(0.5f, 1.5f),
                            shadows = obj.optDouble("shadows", 1.0).toFloat().coerceIn(0.5f, 1.5f),
                            saturation = obj.optDouble("saturation", 1.05).toFloat().coerceIn(0.0f, 2.0f),
                            temperature = obj.optDouble("temperature", 0.0).toFloat().coerceIn(-1.0f, 1.0f),
                            tint = obj.optDouble("tint", 0.0).toFloat().coerceIn(-1.0f, 1.0f),
                            whiteBalanceKelvin = obj.optInt("whiteBalanceKelvin", 6500).coerceIn(2500, 9500)
                        )
                    )
                }
            }

            if (presets.isEmpty()) {
                throw IllegalStateException("Gemini color grade analysis returned no presets.")
            }

            return ColorGradeAnalysisResult(
                frameSummary = frameSummary,
                lightingDiagnosis = diagnosis,
                presets = presets,
                modelUsed = COLOR_GRADE_MODEL_NAME
            )
        }
    }
}
