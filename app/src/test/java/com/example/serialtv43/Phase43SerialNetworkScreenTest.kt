package com.example.serialtv43

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.ui.screens.Phase43SerialNetworkScreen
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase43SerialNetworkScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var database: CinemaAppDatabase
    private lateinit var engine: Phase43SerialNetworkEngine
    private lateinit var viewModelStore: ViewModelStore
    private lateinit var viewModel: Phase43SerialNetworkViewModel

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        database = Room.inMemoryDatabaseBuilder(ctx, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val ceoEngine = CeoOrchestrationEngine(database = database)
        engine = Phase43SerialNetworkEngine(
            database = database,
            ceoEngine = ceoEngine,
            context = null
        )
        runBlocking { engine.ensureInitialized() }
        viewModelStore = ViewModelStore()
        viewModel = ViewModelProvider(
            viewModelStore,
            Phase43SerialNetworkViewModel.Factory(engine = engine)
        )[Phase43SerialNetworkViewModel::class.java]
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        database.close()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-port")
    fun phoneLayoutRendersEpgTabsAndAdvancesScheduleAndOpensOwnerControls() {
        composeRule.setContent {
            MaterialTheme {
                Phase43SerialNetworkScreen(
                    onBack = {},
                    injectedViewModel = viewModel
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            viewModel.uiState.value.dailyEpgSlots.isNotEmpty() && !viewModel.uiState.value.isBusy
        }

        composeRule.onNodeWithTag("ser43_phone_tab_row").assertIsDisplayed()
        composeRule.onNodeWithTag("ser43_live_now_title").assertIsDisplayed()
        composeRule.onNodeWithTag("ser43_next_program_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            viewModel.uiState.value.control.currentLiveSlotIndex == 1 && !viewModel.uiState.value.isBusy
        }
        assertTrue(viewModel.uiState.value.control.currentLiveSlotIndex == 1)

        // Navigate to Streaming & Revenue tab
        composeRule.onNodeWithTag("ser43_tab_streaming").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("ser43_streaming_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("ser43_streaming_list").assertIsDisplayed()

        // Navigate to Owner Control tab and verify Emergency Stop switch
        composeRule.onNodeWithTag("ser43_tab_owner").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("ser43_switch_emergency_stop").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("ser43_switch_emergency_stop").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w1024dp-h720dp-land")
    fun tabletLayoutDisplaysNavigationRailAndSerialsAndLanguagesTabs() {
        composeRule.setContent {
            MaterialTheme {
                Phase43SerialNetworkScreen(
                    onBack = {},
                    injectedViewModel = viewModel
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            viewModel.uiState.value.shows.isNotEmpty() && !viewModel.uiState.value.isBusy
        }

        composeRule.onNodeWithTag("ser43_tablet_nav_rail").assertIsDisplayed()

        // Open 1,000-Episode Serials tab
        composeRule.onNodeWithTag("ser43_tab_serials").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("ser43_serials_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("ser43_serials_list").assertIsDisplayed()

        // Open 14+ Languages tab
        composeRule.onNodeWithTag("ser43_tab_langs").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("ser43_languages_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("ser43_languages_list").assertIsDisplayed()
    }
}
