package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import com.example.ai.ColorGradeAnalysisResult
import com.example.ai.FrameLightingDiagnosis
import com.example.ai.SuggestedColorGradePreset
import com.example.data.local.EditColorGradeEntity
import com.example.ui.CinemaStudioViewModel.AiColorGradeUiState
import com.example.ui.theme.DarkCinematicTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class AiCinematicColorGradeScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createSampleFrame(): Bitmap =
        Bitmap.createBitmap(160, 90, Bitmap.Config.ARGB_8888).apply {
            eraseColor(AndroidColor.rgb(38, 62, 88))
        }

    private fun createSampleGrade(): EditColorGradeEntity = EditColorGradeEntity(
        gradeId = "grade-test-s0",
        projectId = "proj-test",
        sceneNumber = 0,
        presetCode = "NATURAL_PREVIEW",
        lutName = "Neutral Monitor"
    )

    @Test
    fun colorGradeScreen_triggersPhotoPickerAndSubmitsFrameWithGenresAndIntent() {
        var pickMediaClicked = false
        var capturedGenres: List<String> = emptyList()
        var capturedIntent = ""

        composeTestRule.setContent {
            DarkCinematicTheme {
                AiCinematicColorGradeContent(
                    uiState = AiColorGradeUiState.Idle,
                    activeGrade = createSampleGrade(),
                    projectTitle = "MAYAAVI",
                    statusMessage = null,
                    frameBitmap = createSampleFrame(),
                    sourceLabel = "scene_01_rain.mp4",
                    isVideo = true,
                    videoDurationMs = 15_000L,
                    frameTimestampMs = 2_000L,
                    frameLoadError = null,
                    hasStudioAsset = true,
                    onBack = {},
                    onPickMedia = { pickMediaClicked = true },
                    onLoadStudioAsset = {},
                    onScrubVideoTimestamp = {},
                    onAnalyzeFrame = { genres, intent ->
                        capturedGenres = genres
                        capturedIntent = intent
                    },
                    onSelectPreset = {},
                    onUpdateGrade = {},
                    onApplyGradeToProject = {},
                    onOpenPostProduction = {},
                    onDismissFeedback = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("color_grade_monitor_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("color_grade_pick_media_btn")
            .performScrollTo()
            .performClick()
        assertTrue(pickMediaClicked)

        composeTestRule.onNodeWithTag("ai_color_grade_list")
            .performScrollToNode(hasTestTag("color_grade_controls_card"))
        composeTestRule.onNodeWithTag("color_grade_genre_CYBERPUNK_NEON")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("color_grade_intent_input")
            .performScrollTo()
            .performTextReplacement("Rain-slicked midnight thriller")
        composeTestRule.onNodeWithTag("color_grade_analyze_btn")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        assertTrue(capturedGenres.contains("Cyberpunk Neon"))
        assertEquals("Rain-slicked midnight thriller", capturedIntent)
    }

    @Test
    fun colorGradeScreen_displaysGeminiDiagnosisSelectsPresetAndAppliesToProject() {
        val preset1 = SuggestedColorGradePreset(
            presetId = "ai_preset_1_monsoon_noir",
            presetName = "Monsoon Blade Noir",
            filmGenre = "Neo-Noir Thriller",
            cinematicInspiration = "Inspired by Roger Deakins nocturnal rain palettes",
            lightingDirection = "Cool 4200K backlight with warm tungsten practical key.",
            lookRationale = "Sculpts wet shadows and isolates amber skin tones.",
            colorPaletteHex = listOf("#0A1E2B", "#1A5B6B", "#D98A32", "#F6DFB0"),
            exposure = 0.2f,
            contrast = 1.3f,
            highlights = 1.05f,
            shadows = 0.9f,
            saturation = 1.1f,
            temperature = -0.25f,
            tint = -0.04f,
            whiteBalanceKelvin = 4900
        )
        val preset2 = SuggestedColorGradePreset(
            presetId = "ai_preset_2_golden_dusk",
            presetName = "Solaris Golden Dusk",
            filmGenre = "Golden Hour Drama",
            cinematicInspiration = "Inspired by 35mm Kodak Vision3 twilight film",
            lightingDirection = "Soft warm 3400K key bounce from low horizon.",
            lookRationale = "Adds nostalgic golden warmth and lifted midtones.",
            colorPaletteHex = listOf("#2B1B14", "#8C4A27", "#E6A24C", "#FCE6B8"),
            exposure = 0.35f,
            contrast = 1.12f,
            highlights = 1.14f,
            shadows = 1.1f,
            saturation = 1.22f,
            temperature = 0.45f,
            tint = 0.05f,
            whiteBalanceKelvin = 7700
        )
        val analysis = ColorGradeAnalysisResult(
            frameSummary = "Wide rain-soaked alley with neon reflections.",
            lightingDiagnosis = FrameLightingDiagnosis(
                currentExposureAssessment = "Slightly dark midtones (-0.3 EV)",
                dominantColorCast = "Cool cyan ambient ~5200K",
                keyLightDirection = "Backlit store sign from upper left",
                dynamicRangeNotes = "Clean highlight rolloff",
                lightingRecommendations = listOf("Add warm 3200K side fill on subject.")
            ),
            presets = listOf(preset1, preset2)
        )

        var selectedPresetName: String? = null
        var appliedToProject = false

        composeTestRule.setContent {
            DarkCinematicTheme {
                AiCinematicColorGradeContent(
                    uiState = AiColorGradeUiState.Success(
                        analysis = analysis,
                        selectedPresetId = preset1.presetId
                    ),
                    activeGrade = preset1.toEditColorGradeEntity("proj-test", 0),
                    projectTitle = "MAYAAVI",
                    statusMessage = "Gemini Vision analyzed frame & generated 2 genre-inspired color presets.",
                    frameBitmap = createSampleFrame(),
                    sourceLabel = "scene_01_rain.mp4",
                    isVideo = false,
                    videoDurationMs = 0L,
                    frameTimestampMs = 0L,
                    frameLoadError = null,
                    hasStudioAsset = false,
                    onBack = {},
                    onPickMedia = {},
                    onLoadStudioAsset = {},
                    onScrubVideoTimestamp = {},
                    onAnalyzeFrame = { _, _ -> },
                    onSelectPreset = { selectedPresetName = it.presetName },
                    onUpdateGrade = {},
                    onApplyGradeToProject = { appliedToProject = true },
                    onOpenPostProduction = {},
                    onDismissFeedback = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Toggle Original/Graded compare chip on live monitor
        composeTestRule.onNodeWithTag("color_grade_compare_toggle")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithText("Original Frame").assertIsDisplayed()

        // Scroll to Gemini Lighting Diagnosis
        composeTestRule.onNodeWithTag("ai_color_grade_list")
            .performScrollToNode(hasTestTag("color_grade_diagnosis_card"))
        composeTestRule.onNodeWithTag("color_grade_diagnosis_card").assertIsDisplayed()

        // Select second genre preset
        composeTestRule.onNodeWithTag("ai_color_grade_list")
            .performScrollToNode(hasTestTag("color_grade_preset_card_ai_preset_2_golden_dusk"))
        composeTestRule.onNodeWithTag("color_grade_preset_card_ai_preset_2_golden_dusk")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals("Solaris Golden Dusk", selectedPresetName)

        // Apply color grade to film project
        composeTestRule.onNodeWithTag("ai_color_grade_list")
            .performScrollToNode(hasTestTag("color_grade_finetune_card"))
        composeTestRule.onNodeWithTag("color_grade_apply_project_btn")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertTrue(appliedToProject)
    }
}
