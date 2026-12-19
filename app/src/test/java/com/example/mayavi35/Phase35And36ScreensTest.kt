package com.example.mayavi35

import android.content.Context
import android.os.Looper
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.evolve36.Evolve36ViewModel
import com.example.evolve36.SelfEvolvingIntelligenceEngine
import com.example.marketing29.MarketingRevenueEngine
import com.example.ui.screens.MayaviCinemaEcosystemScreen
import com.example.ui.screens.SelfEvolvingIntelligenceScreen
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
class Phase35And36ScreensTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var ceoEngine: CeoOrchestrationEngine
    private lateinit var viewModelStore: ViewModelStore
    private lateinit var mayaviViewModel: Mayavi35ViewModel
    private lateinit var evolveViewModel: Evolve36ViewModel

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val marketing = MarketingRevenueEngine(database)
        ceoEngine = CeoOrchestrationEngine(database = database, marketingEngine = marketing, firestoreSync = null)
        val mayaviEngine = Mayavi35OrchestratorEngine(database = database, ceoEngine = ceoEngine, context = null)
        val evolveEngine = SelfEvolvingIntelligenceEngine(database = database, ceoEngine = ceoEngine, context = null)
        runBlocking {
            mayaviEngine.ensureInitialized()
            evolveEngine.ensureInitialized()
        }
        viewModelStore = ViewModelStore()
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = when (modelClass) {
                Mayavi35ViewModel::class.java -> Mayavi35ViewModel(context = context, database = database, ceoEngine = ceoEngine, engine = mayaviEngine) as T
                Evolve36ViewModel::class.java -> Evolve36ViewModel(context = context, database = database, ceoEngine = ceoEngine, engine = evolveEngine) as T
                else -> throw IllegalArgumentException("Unknown ViewModel: $modelClass")
            }
        }
        mayaviViewModel = ViewModelProvider(viewModelStore, factory)[Mayavi35ViewModel::class.java]
        evolveViewModel = ViewModelProvider(viewModelStore, factory)[Evolve36ViewModel::class.java]
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        database.close()
    }

    private fun waitUntilIdle(timeoutMillis: Long = 8_000L, condition: () -> Boolean) {
        composeRule.waitUntil(timeoutMillis) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            condition()
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp-port")
    fun `Phase 35 Phone layout renders Mayavi tabs launches 18-stage movie and displays 46 agents and BVM honesty status`() {
        composeRule.setContent {
            MaterialTheme {
                MayaviCinemaEcosystemScreen(
                    onBack = {},
                    injectedViewModel = mayaviViewModel
                )
            }
        }
        composeRule.waitForIdle()
        waitUntilIdle {
            composeRule.onAllNodesWithTag("mayavi35_phone_tab_row").fetchSemanticsNodes().isNotEmpty() &&
                mayaviViewModel.uiState.value.agents.size == 46 &&
                mayaviViewModel.uiState.value.videoSoftwareModules.size == 13
        }
        composeRule.onNodeWithTag("mayavi35_phone_tab_row").assertIsDisplayed()

        composeRule.onNodeWithTag("mayavi35_one_click_tab").performScrollToNode(hasTestTag("mayavi35_launch_movie_button"))
        composeRule.onNodeWithTag("mayavi35_launch_movie_button").performClick()
        waitUntilIdle { mayaviViewModel.uiState.value.sessions.isNotEmpty() }
        assertTrue(mayaviViewModel.uiState.value.sessions.first().totalStagesCount == 18)

        composeRule.onNodeWithTag("mayavi35_tab_1").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mayavi35_agents_tab").assertIsDisplayed()

        composeRule.onNodeWithTag("mayavi35_tab_3").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mayavi35_video_sw_tab").assertIsDisplayed()
        assertTrue(mayaviViewModel.uiState.value.videoSoftwareModules.all { !it.isProprietaryModelTrained && !it.isProprietaryModelDeployed })
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h720dp-land")
    fun `Phase 36 Tablet layout renders NavigationRail runs 12-dimension audit quick command and displays Tech Radar and Repair tabs`() {
        composeRule.setContent {
            MaterialTheme {
                SelfEvolvingIntelligenceScreen(
                    onBack = {},
                    injectedViewModel = evolveViewModel
                )
            }
        }
        composeRule.waitForIdle()
        waitUntilIdle {
            composeRule.onAllNodesWithTag("evolve36_tablet_nav_rail").fetchSemanticsNodes().isNotEmpty() &&
                evolveViewModel.uiState.value.techRadar.size == 10
        }
        composeRule.onNodeWithTag("evolve36_tablet_nav_rail").assertIsDisplayed()

        composeRule.onNodeWithTag("evolve36_command_tab").performScrollToNode(hasTestTag("evolve36_run_audit_button"))
        composeRule.onNodeWithTag("evolve36_run_audit_button").performClick()
        composeRule.onNodeWithTag("evolve36_command_tab").performScrollToNode(hasTestTag("evolve36_quick_cmd_1"))
        composeRule.onNodeWithTag("evolve36_quick_cmd_1").performClick()
        waitUntilIdle { evolveViewModel.uiState.value.proposals.isNotEmpty() }

        composeRule.onNodeWithTag("evolve36_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("evolve36_upgrades_tab").assertIsDisplayed()

        composeRule.onNodeWithTag("evolve36_tab_2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("evolve36_radar_tab").assertIsDisplayed()

        composeRule.onNodeWithTag("evolve36_tab_3").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("evolve36_repair_tab").assertIsDisplayed()
    }
}
