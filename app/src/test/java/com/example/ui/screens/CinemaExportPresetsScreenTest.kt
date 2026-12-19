package com.example.ui.screens

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import com.example.data.firestore.CinematicAspectRatio
import com.example.data.firestore.ExportCodec
import com.example.data.firestore.ExportFrameRate
import com.example.data.firestore.ExportResolution
import com.example.data.firestore.FirestoreExportPreset
import com.example.data.firestore.computeExportDimensions
import com.example.ui.CinemaStudioViewModel.ExportPresetsUiState
import com.example.ui.theme.DarkCinematicTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CinemaExportPresetsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun exportPresets_unauthenticated_showsAuthGateAndTogglesResolutionFpsAspectRatio() {
        var signInClicked = false

        composeTestRule.setContent {
            DarkCinematicTheme {
                CinemaExportPresetsContent(
                    uiState = ExportPresetsUiState.Unauthenticated,
                    isSignedIn = false,
                    userDisplayLabel = null,
                    activePreset = null,
                    isSaving = false,
                    statusMessage = null,
                    errorMessage = null,
                    onBack = {},
                    onNavigateToRender = {},
                    onGoogleSignIn = { signInClicked = true },
                    onSavePreset = { _, _ -> },
                    onApplyPreset = {},
                    onSetDefaultPreset = {},
                    onDeletePreset = {},
                    onSeedStarterPresets = {},
                    onDismissFeedback = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Default preview starts at 4K + 2.39:1 (3840 x 1606) + 24 FPS
        composeTestRule.onNodeWithTag("preview_computed_dimensions")
            .assertIsDisplayed()
            .assertTextContains("3840 × 1606 • 24 FPS")

        // Toggle 1080p, 60 FPS, and 16:9 Widescreen
        composeTestRule.onNodeWithTag("resolution_toggle_1080p").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("fps_toggle_60").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("aspect_ratio_16_9").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Scroll back to top of LazyColumn so Director Monitor Preview item is composed
        composeTestRule.onNodeWithTag("export_presets_list").performScrollToIndex(0)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preview_computed_dimensions")
            .assertIsDisplayed()
            .assertTextContains("1920 × 1080 • 60 FPS")

        // Scroll to Auth Gate Card and verify Sign-In CTA works
        composeTestRule.onNodeWithTag("export_presets_list")
            .performScrollToNode(hasTestTag("export_presets_auth_gate_card"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("export_presets_auth_gate_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("export_presets_google_signin_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(signInClicked)
    }

    @Test
    fun exportPresets_signedIn_savePresetCapturesToggled4kAndAspectRatio() {
        var savedPreset: FirestoreExportPreset? = null

        composeTestRule.setContent {
            DarkCinematicTheme {
                CinemaExportPresetsContent(
                    uiState = ExportPresetsUiState.Ready(emptyList()),
                    isSignedIn = true,
                    userDisplayLabel = "director@bikash.studio",
                    activePreset = null,
                    isSaving = false,
                    statusMessage = null,
                    errorMessage = null,
                    onBack = {},
                    onNavigateToRender = {},
                    onGoogleSignIn = {},
                    onSavePreset = { preset, onSaved ->
                        savedPreset = preset
                        onSaved(preset.copy(presetId = "preset_saved_01"))
                    },
                    onApplyPreset = {},
                    onSetDefaultPreset = {},
                    onDeletePreset = {},
                    onSeedStarterPresets = {},
                    onDismissFeedback = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("resolution_toggle_4k").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("fps_toggle_30").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("aspect_ratio_1_85_1").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("preset_name_input").performScrollTo()
            .performTextReplacement("Theatrical Flat 4K 30p")
        composeTestRule.onNodeWithTag("save_preset_firestore_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPreset)
        assertEquals("Theatrical Flat 4K 30p", savedPreset?.name)
        assertEquals("4K", savedPreset?.resolution)
        assertEquals(30, savedPreset?.frameRate)
        assertEquals("1.85:1", savedPreset?.aspectRatio)
        assertEquals(3840, savedPreset?.width)
        assertEquals(2076, savedPreset?.height)
    }

    @Test
    fun exportPresets_readyState_displaysSavedPresetsAndTriggersApplyAndDelete() {
        val samplePreset = FirestoreExportPreset(
            id = "preset_imax_01",
            userId = "uid_1",
            presetId = "preset_imax_01",
            name = "IMAX Master 4K",
            resolution = ExportResolution.UHD_4K.key,
            frameRate = ExportFrameRate.FPS_24.fps,
            aspectRatio = CinematicAspectRatio.IMAX_190.ratioKey,
            width = 3840,
            height = 2022,
            bitrateMbps = 55,
            codec = ExportCodec.H265_HEVC.id,
            isDefault = true
        )
        var appliedId: String? = null
        var deletedId: String? = null

        composeTestRule.setContent {
            DarkCinematicTheme {
                CinemaExportPresetsContent(
                    uiState = ExportPresetsUiState.Ready(listOf(samplePreset)),
                    isSignedIn = true,
                    userDisplayLabel = "director@bikash.studio",
                    activePreset = null,
                    isSaving = false,
                    statusMessage = null,
                    errorMessage = null,
                    onBack = {},
                    onNavigateToRender = {},
                    onGoogleSignIn = {},
                    onSavePreset = { _, _ -> },
                    onApplyPreset = { appliedId = it.presetId },
                    onSetDefaultPreset = {},
                    onDeletePreset = { deletedId = it },
                    onSeedStarterPresets = {},
                    onDismissFeedback = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("export_presets_list")
            .performScrollToNode(hasTestTag("saved_preset_card_preset_imax_01"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preset_apply_btn_preset_imax_01").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("preset_delete_btn_preset_imax_01").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals("preset_imax_01", appliedId)
        assertEquals("preset_imax_01", deletedId)
    }

    @Test
    fun computeExportDimensions_computesEvenAlignedDimensionsAndRenderOptions() {
        assertEquals(3840 to 1606, computeExportDimensions(ExportResolution.UHD_4K, CinematicAspectRatio.SCOPE_239))
        assertEquals(1920 to 1080, computeExportDimensions(ExportResolution.FULL_HD_1080P, CinematicAspectRatio.WIDESCREEN_16_9))
        assertEquals(1080 to 1920, computeExportDimensions(ExportResolution.FULL_HD_1080P, CinematicAspectRatio.VERTICAL_9_16))
        assertEquals(2160 to 3840, computeExportDimensions(ExportResolution.UHD_4K, CinematicAspectRatio.VERTICAL_9_16))

        val preset = FirestoreExportPreset(
            presetId = "test_opt",
            name = "Test Render Options",
            resolution = "4K",
            frameRate = 60,
            aspectRatio = "2.39:1",
            width = 3840,
            height = 1606,
            bitrateMbps = 50,
            codec = ExportCodec.H264_AVC.id
        )
        val renderOptions = preset.toRenderExportOptions()
        assertEquals(3840, renderOptions.width)
        assertEquals(1606, renderOptions.height)
        assertEquals(60, renderOptions.fps)
        assertEquals(50_000_000, renderOptions.bitRate)
        assertEquals("video/avc", renderOptions.videoCodecMime)
    }
}
