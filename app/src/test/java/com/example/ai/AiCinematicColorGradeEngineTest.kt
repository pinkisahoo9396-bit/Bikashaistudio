package com.example.ai

import android.graphics.Bitmap
import com.example.editor19.ColorGradingAndTransitionProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiCinematicColorGradeEngineTest {

    @Test
    fun parseAnalysisJson_parsesLightingDiagnosisAndGenrePresetsWithClamping() {
        val rawJson = """
            {
              "frameSummary": "Nocturnal street scene with wet asphalt reflecting neon signage and a backlit subject.",
              "lightingDiagnosis": {
                "currentExposureAssessment": "Shadows sit 0.5 EV underexposed while neon highlights remain clean.",
                "dominantColorCast": "Cool sodium-cyan mixed cast around 5100K",
                "keyLightDirection": "Hard 3/4 rim light from rear-left storefront",
                "dynamicRangeNotes": "Strong highlight headroom for contrast push and shadow lift.",
                "lightingRecommendations": [
                  "Add a soft 3200K warm fill from camera-right to separate facial contours.",
                  "Flag overhead street spill to preserve shadow contrast.",
                  "Use a subtle atmospheric haze to bloom practical headlights."
                ]
              },
              "presets": [
                {
                  "presetName": "Monsoon Blade Noir",
                  "filmGenre": "Neo-Noir Thriller",
                  "cinematicInspiration": "Inspired by Roger Deakins rain-soaked cyan and tungsten contrast",
                  "lightingDirection": "Cool 4200K rim backlight paired with warm 3000K motivated key practical.",
                  "lookRationale": "Deepens wet asphalt reflections while preserving amber skin highlights.",
                  "colorPaletteHex": ["#0A1E2B", "#1A5B6B", "#D98A32", "F6DFB0"],
                  "exposure": 0.25,
                  "contrast": 1.32,
                  "highlights": 1.08,
                  "shadows": 0.88,
                  "saturation": 1.12,
                  "temperature": -0.28,
                  "tint": -0.06,
                  "whiteBalanceKelvin": 4800
                },
                {
                  "presetName": "Solaris Golden Dusk",
                  "filmGenre": "Golden Hour Drama",
                  "cinematicInspiration": "Inspired by 35mm Kodak Vision3 500T warm twilight stock",
                  "lightingDirection": "Warm diffused low-angle sun bounce at 3400K with lifted fill.",
                  "lookRationale": "Transforms cool ambient shadows into romantic amber golden-hour warmth.",
                  "colorPaletteHex": ["#2B1B14", "#8C4A27", "#E6A24C", "#FCE6B8"],
                  "exposure": 0.4,
                  "contrast": 1.10,
                  "highlights": 1.15,
                  "shadows": 1.12,
                  "saturation": 1.24,
                  "temperature": 0.48,
                  "tint": 0.05,
                  "whiteBalanceKelvin": 7800
                }
              ]
            }
        """.trimIndent()

        val parsed = GeminiCinematicColorGradeEngine.parseAnalysisJson(
            jsonString = rawJson,
            fallbackGenres = listOf("Neo-Noir Thriller", "Golden Hour Drama")
        )

        assertTrue(parsed.frameSummary.contains("Nocturnal street scene"))
        assertEquals(3, parsed.lightingDiagnosis.lightingRecommendations.size)
        assertEquals(2, parsed.presets.size)

        val noir = parsed.presets[0]
        assertEquals("Monsoon Blade Noir", noir.presetName)
        assertEquals("Neo-Noir Thriller", noir.filmGenre)
        assertEquals(4, noir.colorPaletteHex.size)
        assertEquals("#F6DFB0", noir.colorPaletteHex[3])
        assertEquals(4800, noir.whiteBalanceKelvin)
        assertEquals(COLOR_GRADE_MODEL_NAME, parsed.modelUsed)

        // Verify direct conversion to Phase 19 EditColorGradeEntity & ColorMatrix processing
        val entity = noir.toEditColorGradeEntity(projectId = "proj-01", sceneNumber = 0)
        assertEquals("proj-01", entity.projectId)
        assertEquals("AI_NEO_NOIR_THRILLER", entity.presetCode)
        assertEquals(4800, entity.whiteBalanceKelvin)
        val matrix = ColorGradingAndTransitionProcessor.buildColorMatrix(entity)
        assertEquals(20, matrix.array.size)
    }

    @Test(expected = IllegalStateException::class)
    fun parseAnalysisJson_rejectsEmptyPresetsArray() {
        val rawJson = """
            {
              "frameSummary": "Blank test frame",
              "lightingDiagnosis": {
                "currentExposureAssessment": "Neutral",
                "dominantColorCast": "None",
                "keyLightDirection": "Top",
                "dynamicRangeNotes": "Standard",
                "lightingRecommendations": []
              },
              "presets": []
            }
        """.trimIndent()
        GeminiCinematicColorGradeEngine.parseAnalysisJson(rawJson)
        assertTrue(false)
    }

    @Test
    fun downscaleForVision_capsLongestDimensionAt1024px() {
        val large = Bitmap.createBitmap(2048, 1024, Bitmap.Config.ARGB_8888)
        val scaled = GeminiCinematicColorGradeEngine.downscaleForVision(large, maxDimensionPx = 1024)
        assertEquals(1024, scaled.width)
        assertEquals(512, scaled.height)
    }
}
