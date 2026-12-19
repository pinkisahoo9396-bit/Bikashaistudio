package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.data.models.ProjectTemplateCatalog
import com.example.data.models.ProjectTemplatePreset
import com.example.data.models.TemplateEngineConfigMapper
import com.example.data.models.TemplateEngineConfiguration
import com.example.engines.CinematicEngineType
import com.example.sensors.HandheldMotionPreset
import com.example.ui.components.TemplateGallery
import com.example.ui.theme.DarkCinematicTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class TemplateGalleryComponentTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun templateEngineConfigMapper_mapsEveryPredefinedPresetToAllTwentyEnginesAndTypes() {
        val configs = TemplateEngineConfigMapper.presetConfigurations
        assertEquals(ProjectTemplateCatalog.presets.size, configs.size)

        ProjectTemplateCatalog.presets.forEach { preset ->
            val mapped = configs[preset.id]
            assertNotNull("Expected mapped config for ${preset.id}", mapped)
            assertEquals("All 20 engines must be mapped for ${preset.id}", 20, mapped!!.configuredEngineCount)
            assertEquals(CinematicEngineType.entries.size, mapped.engineConfigsByType.size)
            assertEquals(preset.colorGradeLutName, mapped.colorGradeConfig.lutName)
            assertEquals(preset.motionPreset, mapped.sensorMotionConfig.preset)
            assertEquals(preset.targetFps, mapped.sensorMotionConfig.targetFps)
        }

        val actionConfig = TemplateEngineConfigMapper.resolveForPresetId("tpl_action_sequence")!!
        val dramaConfig = TemplateEngineConfigMapper.resolveForPresetId("tpl_drama_scene")!!
        val pilotConfig = TemplateEngineConfigMapper.resolveForPresetId("tpl_tv_serial_pilot")!!

        assertEquals("48", actionConfig.configForEngine(10)?.parameters?.get("fps"))
        assertEquals("90deg", actionConfig.configForEngine(10)?.parameters?.get("shutterAngle"))
        assertEquals(HandheldMotionPreset.BOURNE_ACTION, actionConfig.sensorMotionConfig.preset)

        assertEquals("24", dramaConfig.configForEngine(10)?.parameters?.get("fps"))
        assertEquals("180deg", dramaConfig.configForEngine(10)?.parameters?.get("shutterAngle"))
        assertEquals(HandheldMotionPreset.ANAMORPHIC_BREATHING, dramaConfig.sensorMotionConfig.preset)

        assertEquals("Cold Open + 4 Acts", pilotConfig.configForEngine(2)?.parameters?.get("actStructure"))
        assertEquals(HandheldMotionPreset.STEADICAM_FLOAT, pilotConfig.sensorMotionConfig.preset)
    }

    @Test
    fun templateGallery_quickInitEmitsMappedEngineConfigurationForSelectedPreset() {
        var quickInitPreset: ProjectTemplatePreset? = null
        var quickInitConfig: TemplateEngineConfiguration? = null

        composeTestRule.setContent {
            DarkCinematicTheme {
                TemplateGallery(
                    presets = ProjectTemplateCatalog.presets,
                    presetConfigurations = TemplateEngineConfigMapper.presetConfigurations,
                    onQuickInitialize = { preset, config ->
                        quickInitPreset = preset
                        quickInitConfig = config
                    },
                    onInitializeTemplate = { _, _, _, _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("template_card_tpl_action_sequence").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("20 ENGINES", substring = true).onFirst().assertIsDisplayed()
        composeTestRule.onNodeWithTag("template_quick_init_btn_tpl_action_sequence").performClick()
        composeTestRule.waitForIdle()

        assertEquals("tpl_action_sequence", quickInitPreset?.id)
        assertNotNull(quickInitConfig)
        assertEquals(20, quickInitConfig!!.configuredEngineCount)
        assertEquals("Teal & Amber Blockbuster", quickInitConfig!!.colorGradeConfig.lutName)
        assertEquals(48, quickInitConfig!!.sensorMotionConfig.targetFps)
        assertTrue(
            quickInitConfig!!.configForEngine(10)?.parameters?.get("shutterAngle") == "90deg"
        )
    }

    @Test
    fun templateGallery_categoryFilterAndCustomizeSheetDisplaysMappedParameters() {
        composeTestRule.setContent {
            DarkCinematicTheme {
                TemplateGallery(
                    presets = ProjectTemplateCatalog.presets,
                    presetConfigurations = TemplateEngineConfigMapper.presetConfigurations,
                    onQuickInitialize = { _, _ -> },
                    onInitializeTemplate = { _, _, _, _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("template_category_drama_character").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("template_gallery_grid")
            .performScrollToNode(hasTestTag("template_card_tpl_drama_scene"))
        composeTestRule.onNodeWithTag("template_use_btn_tpl_drama_scene").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("template_init_title_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("template_engine_default_10").performScrollTo().assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Kodak 2383 Warm Tungsten", substring = true).onFirst().assertExists()
    }
}
