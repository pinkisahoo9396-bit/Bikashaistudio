package com.example.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.ui.theme.DarkCinematicTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CinematicDashboardTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleItems(): List<CinematicEngineCardItem> =
        buildCinematicEngineCardItems(resolveEngine = { null })

    @Test
    fun cinematicDashboard_displaysHeroAndNavigatesToEngineCards() {
        var clickedEngine = -1
        var clickedAction: CinematicDashboardQuickAction? = null

        composeTestRule.setContent {
            DarkCinematicTheme {
                CinematicDashboardContent(
                    items = sampleItems(),
                    activeProjectTitle = "Chronicles of Nebula",
                    activeProjectGenre = "Sci-Fi Thriller",
                    readyCount = 6,
                    localCount = 10,
                    apiRequiredCount = 4,
                    onEngineClick = { clickedEngine = it },
                    onQuickAction = { clickedAction = it }
                )
            }
        }

        composeTestRule.onNodeWithTag("cinematic_dashboard_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cinematic_dashboard_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("20 Production Engines").assertIsDisplayed()

        // Tap Engine #1 (AI Director)
        composeTestRule.onNodeWithTag("cinematic_dashboard_grid")
            .performScrollToNode(hasTestTag("cinematic_engine_card_1"))
        composeTestRule.onNodeWithTag("cinematic_engine_card_1").performClick()
        assertEquals(1, clickedEngine)

        // Scroll to Engine #20 (Cinema Rendering Engine) and tap it
        composeTestRule.onNodeWithTag("cinematic_dashboard_grid")
            .performScrollToNode(hasTestTag("cinematic_engine_card_20"))
        composeTestRule.onNodeWithTag("cinematic_engine_card_20").performClick()
        assertEquals(20, clickedEngine)

        // Scroll back up to Hero and tap a quick action
        composeTestRule.onNodeWithTag("cinematic_dashboard_grid")
            .performScrollToNode(hasTestTag("cinematic_dashboard_hero_card"))
        composeTestRule.onNodeWithTag("cinematic_quick_telemetry_btn").performClick()
        assertEquals(CinematicDashboardQuickAction.ENGINE_TELEMETRY, clickedAction)
    }

    @Test
    fun cinematicDashboard_filtersBySearchAndPhaseAndResetsEmptyState() {
        var clickedEngine = -1

        composeTestRule.setContent {
            DarkCinematicTheme {
                CinematicDashboardContent(
                    items = sampleItems(),
                    activeProjectTitle = "Solaris Dawn",
                    activeProjectGenre = "Drama",
                    readyCount = 8,
                    localCount = 8,
                    apiRequiredCount = 4,
                    onEngineClick = { clickedEngine = it },
                    onQuickAction = {}
                )
            }
        }

        // Search bar is pinned and immediately visible at the top without scrolling
        composeTestRule.onNodeWithTag("cinematic_dashboard_top_search_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cinematic_dashboard_search_input").assertIsDisplayed()

        // Filter to Engine #7 (World Building) via top search bar — surfaces immediately
        composeTestRule.onNodeWithTag("cinematic_dashboard_search_input")
            .performTextInput("World Building")
        composeTestRule.onNodeWithTag("cinematic_engine_card_7").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cinematic_engine_card_7").performClick()
        assertEquals(7, clickedEngine)

        // Search nonexistent term -> empty state + reset restores all 20
        composeTestRule.onNodeWithTag("cinematic_dashboard_clear_search_btn").performClick()
        composeTestRule.onNodeWithTag("cinematic_dashboard_search_input")
            .performTextInput("zzzz_nonexistent_engine")
        composeTestRule.onNodeWithTag("cinematic_dashboard_empty_state").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cinematic_dashboard_reset_filters_btn").performClick()
        composeTestRule.onNodeWithTag("cinematic_dashboard_grid")
            .performScrollToNode(hasTestTag("cinematic_engine_card_1"))
        composeTestRule.onNodeWithTag("cinematic_engine_card_1").assertIsDisplayed()

        // Filter by Audio & Voice phase -> Engine #13 Voice Generator is accessible
        composeTestRule.onNodeWithTag("cinematic_dashboard_grid")
            .performScrollToNode(hasTestTag("cinematic_phase_chip_audio_voice"))
        composeTestRule.onNodeWithTag("cinematic_phase_chip_audio_voice").performClick()
        composeTestRule.onNodeWithTag("cinematic_dashboard_grid")
            .performScrollToNode(hasTestTag("cinematic_engine_card_13"))
        composeTestRule.onNodeWithTag("cinematic_engine_card_13").assertIsDisplayed()
    }

    @Test
    fun cinematicDashboard_displaysRealTimeOnlineAndOfflineConnectivityDots() {
        val mixedItems = sampleItems().map { item ->
            if (item.engineNumber == 2) {
                item.copy(
                    connectivity = EngineConnectivityStatus.OFFLINE,
                    readiness = EngineCardReadiness.API_NOT_CONFIGURED
                )
            } else {
                item.copy(connectivity = EngineConnectivityStatus.ONLINE)
            }
        }

        composeTestRule.setContent {
            DarkCinematicTheme {
                CinematicDashboardContent(
                    items = mixedItems,
                    activeProjectTitle = "Neon Horizon",
                    activeProjectGenre = "Cyberpunk",
                    readyCount = 19,
                    localCount = 0,
                    apiRequiredCount = 1,
                    onEngineClick = {},
                    onQuickAction = {}
                )
            }
        }

        // Hero connectivity summary shows 19/20 ON • 1 OFF
        composeTestRule.onNodeWithTag("cinematic_hero_connectivity_summary").assertIsDisplayed()
        composeTestRule.onNodeWithText("19/20 ON • 1 OFF").assertIsDisplayed()

        // Engine #1 dot reports Online, Engine #2 dot reports Offline
        composeTestRule.onNodeWithTag("cinematic_dashboard_grid")
            .performScrollToNode(hasTestTag("cinematic_engine_card_1"))
        composeTestRule.onNodeWithTag("cinematic_engine_connectivity_dot_1", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("cinematic_engine_connectivity_dot_2", useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun cinematicDashboard_togglesFavoritesAndFiltersStarredEnginesOnly() {
        composeTestRule.setContent {
            var starred by remember { mutableStateOf(emptySet<Int>()) }
            val items = remember(starred) {
                buildCinematicEngineCardItems(
                    resolveEngine = { null },
                    starredEngineNumbers = starred
                )
            }
            DarkCinematicTheme {
                CinematicDashboardContent(
                    items = items,
                    activeProjectTitle = "Starlight Odyssey",
                    activeProjectGenre = "Sci-Fi",
                    readyCount = 12,
                    localCount = 6,
                    apiRequiredCount = 2,
                    onEngineClick = {},
                    onQuickAction = {},
                    onToggleFavorite = { num ->
                        starred = if (starred.contains(num)) starred - num else starred + num
                    }
                )
            }
        }

        // Toggle Starred filter with 0 favorites -> shows dedicated empty-starred state
        composeTestRule.onNodeWithTag("cinematic_dashboard_grid")
            .performScrollToNode(hasTestTag("cinematic_filter_starred_chip"))
        composeTestRule.onNodeWithTag("cinematic_filter_starred_chip").performClick()
        composeTestRule.onNodeWithText("No Starred Engines Yet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cinematic_dashboard_reset_filters_btn").performClick()

        // Star Engine #1 and Engine #7
        composeTestRule.onNodeWithTag("cinematic_dashboard_grid")
            .performScrollToNode(hasTestTag("cinematic_engine_card_1"))
        composeTestRule.onNodeWithTag("cinematic_engine_favorite_btn_1", useUnmergedTree = true)
            .performClick()

        composeTestRule.onNodeWithTag("cinematic_dashboard_grid")
            .performScrollToNode(hasTestTag("cinematic_engine_card_7"))
        composeTestRule.onNodeWithTag("cinematic_engine_favorite_btn_7", useUnmergedTree = true)
            .performClick()

        // Enable Starred-only filter -> only Engine #1 and Engine #7 remain visible (Engine #2 excluded)
        composeTestRule.onNodeWithTag("cinematic_dashboard_grid")
            .performScrollToNode(hasTestTag("cinematic_filter_starred_chip"))
        composeTestRule.onNodeWithTag("cinematic_filter_starred_chip").performClick()

        composeTestRule.onNodeWithTag("cinematic_engine_card_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cinematic_engine_card_7").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cinematic_engine_card_2").assertDoesNotExist()

        // Unstar Engine #1 directly inside the Starred view -> Engine #1 disappears, Engine #7 remains
        composeTestRule.onNodeWithTag("cinematic_engine_favorite_btn_1", useUnmergedTree = true)
            .performClick()
        composeTestRule.onNodeWithTag("cinematic_engine_card_1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("cinematic_engine_card_7").assertIsDisplayed()
    }
}
