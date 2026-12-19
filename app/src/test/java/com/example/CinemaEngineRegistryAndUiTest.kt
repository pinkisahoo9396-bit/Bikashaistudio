package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.example.ecosystem.CinemaEngine
import com.example.ecosystem.CinemaEngineRegistry
import com.example.ecosystem.EngineImplementationStatus
import com.example.ecosystem.RegistryManager
import com.example.ecosystem.Status
import com.example.ui.AppScreen
import com.example.ui.components.CinemaEngineRegistryPanel
import com.example.ui.theme.DarkCinematicTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CinemaEngineRegistryAndUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @After
    fun tearDown() {
        RegistryManager.resetToDefaults()
    }

    @Test
    fun registryContainsAll20Phase12EnginesWithHonestStatuses() {
        val enumEntries = CinemaEngine.entries
        assertEquals(20, enumEntries.size)
        assertEquals((1..20).toList(), enumEntries.map { it.engineNumber })
        assertEquals("Supreme Director AI", CinemaEngine.SUPREME_DIRECTOR_AI.displayName)
        assertEquals("Story Intelligence AI", CinemaEngine.STORY_INTELLIGENCE_AI.displayName)
        assertEquals("Cinema Rendering Engine", CinemaEngine.CINEMA_RENDERING_ENGINE.displayName)

        assertEquals(
            listOf(Status.IMPLEMENTED, Status.UI_ONLY, Status.API_NOT_CONFIGURED, Status.NOT_IMPLEMENTED),
            Status.entries
        )

        // RegistryManager provides and stores statuses for all 20 engines
        assertEquals(20, RegistryManager.getAllStatuses().size)
        assertEquals(Status.IMPLEMENTED, RegistryManager.getStatus(CinemaEngine.SUPREME_DIRECTOR_AI))
        assertEquals(Status.API_NOT_CONFIGURED, RegistryManager.getStatus(CinemaEngine.AI_VIDEO_GENERATOR))
        assertEquals(Status.API_NOT_CONFIGURED, RegistryManager.getStatus(CinemaEngine.LIP_SYNC_ENGINE))
        assertEquals(Status.IMPLEMENTED, CinemaEngine.SUPREME_DIRECTOR_AI.currentStatus)

        // Updating and resetting statuses via RegistryManager
        RegistryManager.setStatus(CinemaEngine.AI_VIDEO_GENERATOR, Status.IMPLEMENTED)
        RegistryManager.updateStatus(CinemaEngine.VFX_ENGINE, Status.UI_ONLY)
        assertEquals(Status.IMPLEMENTED, RegistryManager.getStatus(CinemaEngine.AI_VIDEO_GENERATOR))
        assertEquals(Status.UI_ONLY, RegistryManager.getStatus(CinemaEngine.VFX_ENGINE))
        assertTrue(RegistryManager.getEnginesByStatus(Status.UI_ONLY).contains(CinemaEngine.VFX_ENGINE))

        RegistryManager.resetToDefaults()
        assertEquals(Status.API_NOT_CONFIGURED, RegistryManager.getStatus(CinemaEngine.AI_VIDEO_GENERATOR))
        assertEquals(Status.IMPLEMENTED, RegistryManager.getStatus(CinemaEngine.VFX_ENGINE))

        assertTrue(CinemaEngineRegistry.statuses.containsAll(
            listOf(
                EngineImplementationStatus.IMPLEMENTED,
                EngineImplementationStatus.UI_ONLY,
                EngineImplementationStatus.API_NOT_CONFIGURED,
                EngineImplementationStatus.NOT_IMPLEMENTED
            )
        ))

        val all = CinemaEngineRegistry.getAllEngines()
        assertEquals(20, all.size)
        assertEquals((1..20).toList(), all.map { it.engineNumber })
        assertEquals("Supreme Director AI", CinemaEngineRegistry.getByNumber(1)?.name)
        assertEquals("Cinema Rendering Engine", CinemaEngineRegistry.getByNumber(20)?.name)

        val resolved = CinemaEngineRegistry.evaluateReadiness(
            firebaseReady = true,
            externalVideoReady = false,
            mediaCodecReady = true
        )
        assertEquals(EngineImplementationStatus.IMPLEMENTED, resolved.first { it.engineNumber == 2 }.status)
        assertEquals(EngineImplementationStatus.PARTIALLY_IMPLEMENTED, resolved.first { it.engineNumber == 6 }.status)
        assertEquals(EngineImplementationStatus.API_NOT_CONFIGURED, resolved.first { it.engineNumber == 12 }.status)
        assertEquals(EngineImplementationStatus.API_NOT_CONFIGURED, resolved.first { it.engineNumber == 14 }.status)

        val readinessPct = CinemaEngineRegistry.computeReadinessPercent(resolved)
        assertTrue("Expected readinessPct between 50 and 95, got $readinessPct", readinessPct in 50..95)
    }

    @Test
    fun registryEvaluatesDynamicReadinessAndRuntimeErrors() {
        val resolvedWithErrors = CinemaEngineRegistry.evaluateReadiness(
            firebaseReady = false,
            externalVideoReady = true,
            mediaCodecReady = false,
            runtimeErrors = mapOf(3 to "Empty prompt error")
        )
        assertEquals(EngineImplementationStatus.PARTIALLY_IMPLEMENTED, resolvedWithErrors.first { it.engineNumber == 1 }.status)
        assertEquals(EngineImplementationStatus.FAILED_TEST, resolvedWithErrors.first { it.engineNumber == 3 }.status)
        assertEquals(EngineImplementationStatus.IMPLEMENTED, resolvedWithErrors.first { it.engineNumber == 12 }.status)
        assertEquals(EngineImplementationStatus.PARTIALLY_IMPLEMENTED, resolvedWithErrors.first { it.engineNumber == 20 }.status)
    }

    @Test
    fun uiComponentDisplaysReadinessSummaryFiltersStatusesAndOpensWorkspace() {
        val entries = CinemaEngineRegistry.evaluateReadiness(
            firebaseReady = true,
            externalVideoReady = false,
            mediaCodecReady = true
        )
        var pingedEngine: Int? = null
        var openedScreen: AppScreen? = null

        composeTestRule.setContent {
            DarkCinematicTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    CinemaEngineRegistryPanel(
                        entries = entries,
                        onExecutePing = { pingedEngine = it },
                        onOpenEngineWorkspace = { openedScreen = it }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Summary gauge card is rendered cleanly
        composeTestRule.onNodeWithTag("cinema_registry_summary_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("PHASE 12 • 20-ENGINE SYSTEM READINESS").assertIsDisplayed()

        // Filter to 'API Not Configured' chip
        composeTestRule.onNodeWithTag("cinema_registry_filter_api_not_configured")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("cinema_registry_card_12")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("cinema_registry_status_12", useUnmergedTree = true)
            .assertTextContains("API Not Configured")
        composeTestRule.onNodeWithTag("cinema_registry_card_14")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("cinema_registry_card_2").assertDoesNotExist()

        // Reset to All and filter via search bar for Screenplay AI (#3)
        composeTestRule.onNodeWithTag("cinema_registry_filter_all")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("cinema_registry_search_input")
            .performScrollTo()
            .performTextReplacement("Screenplay")
        composeTestRule.waitForIdle()

        // Expand Engine #3 card and invoke callbacks
        composeTestRule.onNodeWithTag("cinema_registry_card_3")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("cinema_registry_details_3", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("cinema_registry_ping_3")
            .performScrollTo()
            .performClick()
        assertEquals(3, pingedEngine)

        composeTestRule.onNodeWithTag("cinema_registry_open_3")
            .performScrollTo()
            .performClick()
        assertEquals(AppScreen.SCREENPLAY_EDITOR, openedScreen)
    }

    @Test
    fun dashboardWidgetVisualizes20EnginesWithImplementedUiOnlyAndNotImplementedStatuses() {
        val entries = CinemaEngineRegistry.evaluateReadiness(
            firebaseReady = true,
            externalVideoReady = false,
            mediaCodecReady = true
        )
        var openedScreen: AppScreen? = null
        var fullViewOpened = false

        composeTestRule.setContent {
            DarkCinematicTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    com.example.ui.components.CinemaEngineRegistryDashboardWidget(
                        entries = entries,
                        onOpenEngineWorkspace = { openedScreen = it },
                        onOpenFullRegistry = { fullViewOpened = true }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dashboard_cinema_registry_widget").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_registry_progress_bar", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_registry_chip_implemented").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_registry_chip_ui_only").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_registry_chip_not_implemented").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_registry_chip_api_not_configured").performScrollTo().assertIsDisplayed()

        // Tap tile #12 and inspect status details + open workspace
        composeTestRule.onNodeWithTag("dashboard_registry_tile_12")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dashboard_registry_inspector")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("#12 AI Video Generator", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_registry_open_selected_btn")
            .performScrollTo()
            .performClick()
        assertEquals(AppScreen.VIDEO_STUDIO, openedScreen)

        composeTestRule.onNodeWithTag("dashboard_registry_full_btn")
            .performScrollTo()
            .performClick()
        assertTrue(fullViewOpened)
    }

    @Test
    fun packageEngineRegistryDefines20EnginesEngineStatusAndRegistryManagerMap() {
        val engines = com.example.engine.CinemaEngine.entries
        assertEquals(20, engines.size)
        assertEquals((1..20).toList(), engines.map { it.engineNumber })
        assertEquals("Supreme Director AI", com.example.engine.CinemaEngine.SUPREME_DIRECTOR_AI.displayName)
        assertEquals("Story Intelligence AI", com.example.engine.CinemaEngine.STORY_INTELLIGENCE_AI.displayName)
        assertEquals("Cinema Rendering Engine", com.example.engine.CinemaEngine.CINEMA_RENDERING_ENGINE.displayName)

        assertEquals(
            listOf(
                com.example.engine.EngineStatus.IMPLEMENTED,
                com.example.engine.EngineStatus.UI_ONLY,
                com.example.engine.EngineStatus.API_NOT_CONFIGURED,
                com.example.engine.EngineStatus.NOT_IMPLEMENTED
            ),
            com.example.engine.EngineStatus.entries
        )

        val statusMap = com.example.engine.RegistryManager.engineStatuses
        assertEquals(20, statusMap.size)
        assertEquals(
            com.example.engine.EngineStatus.IMPLEMENTED,
            com.example.engine.RegistryManager.getStatus(com.example.engine.CinemaEngine.SUPREME_DIRECTOR_AI)
        )
        assertEquals(
            com.example.engine.EngineStatus.API_NOT_CONFIGURED,
            com.example.engine.RegistryManager.getStatus(com.example.engine.CinemaEngine.AI_VIDEO_GENERATOR)
        )

        com.example.engine.RegistryManager.setStatus(
            com.example.engine.CinemaEngine.AI_VIDEO_GENERATOR,
            com.example.engine.EngineStatus.IMPLEMENTED
        )
        com.example.engine.RegistryManager.setStatus(
            com.example.engine.CinemaEngine.VFX_ENGINE,
            com.example.engine.EngineStatus.UI_ONLY
        )
        assertEquals(
            com.example.engine.EngineStatus.IMPLEMENTED,
            com.example.engine.RegistryManager.getStatus(com.example.engine.CinemaEngine.AI_VIDEO_GENERATOR)
        )
        assertTrue(
            com.example.engine.RegistryManager.getEnginesByStatus(com.example.engine.EngineStatus.UI_ONLY)
                .contains(com.example.engine.CinemaEngine.VFX_ENGINE)
        )

        com.example.engine.RegistryManager.resetDefaults()
        assertEquals(
            com.example.engine.EngineStatus.API_NOT_CONFIGURED,
            com.example.engine.RegistryManager.getStatus(com.example.engine.CinemaEngine.AI_VIDEO_GENERATOR)
        )
    }
}
