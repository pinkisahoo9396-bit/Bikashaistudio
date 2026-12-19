package com.example.empire41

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
import com.example.evolve36.SelfEvolvingIntelligenceEngine
import com.example.marketing29.MarketingRevenueEngine
import com.example.ott40.PaAbXstreemOttEngine
import com.example.ui.screens.Phase41EmpireOsScreen
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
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
class Phase41EmpireOsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var viewModelStore: ViewModelStore
    private lateinit var viewModel: Phase41EmpireOsViewModel

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val marketing = MarketingRevenueEngine(database)
        val ceoEngine = CeoOrchestrationEngine(database = database, marketingEngine = marketing, firestoreSync = null)
        val ottEngine = PaAbXstreemOttEngine(database = database, ceoEngine = ceoEngine, marketingEngine = marketing, context = null)
        val evolveEngine = SelfEvolvingIntelligenceEngine(database = database, ceoEngine = ceoEngine, context = null)
        val empireEngine = Phase41EmpireOsEngine(
            database = database,
            ceoEngine = ceoEngine,
            ottEngine = ottEngine,
            marketingEngine = marketing,
            evolveEngine = evolveEngine,
            context = null
        )
        runBlocking { empireEngine.ensureInitialized() }
        viewModelStore = ViewModelStore()
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return Phase41EmpireOsViewModel(
                    context = context,
                    database = database,
                    marketingEngine = marketing,
                    ceoEngine = ceoEngine,
                    ottEngine = ottEngine,
                    evolveEngine = evolveEngine,
                    engine = empireEngine
                ) as T
            }
        }
        viewModel = ViewModelProvider(viewModelStore, factory)[Phase41EmpireOsViewModel::class.java]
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
    fun `Phone layout renders Empire HQ hero doctrine and runs 10-step autonomous daily operations cycle`() {
        composeRule.setContent {
            MaterialTheme {
                Phase41EmpireOsScreen(
                    onBack = {},
                    injectedViewModel = viewModel
                )
            }
        }
        composeRule.waitForIdle()
        waitUntilIdle {
            composeRule.onAllNodesWithTag("empire41_phone_tab_row").fetchSemanticsNodes().isNotEmpty() &&
                viewModel.uiState.value.subCeos.size == 8
        }
        composeRule.onNodeWithTag("empire41_phone_tab_row").assertIsDisplayed()
        composeRule.onNodeWithTag("empire41_hero_doctrine_card").assertIsDisplayed()

        // Navigate to 10-Step Daily Loop tab and run cycle
        composeRule.onNodeWithTag("empire41_tab_2").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("empire41_daily_loop_tab").performScrollToNode(hasTestTag("empire41_run_daily_cycle_button"))
        composeRule.onNodeWithTag("empire41_run_daily_cycle_button").performClick()
        waitUntilIdle {
            viewModel.uiState.value.dailyCycles.isNotEmpty() &&
                viewModel.uiState.value.dailySteps.size == 10
        }
        assertEquals(10, viewModel.uiState.value.dailySteps.size)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h720dp-land")
    fun `Tablet layout renders NavigationRail Backend Infra matrix and Owner Final Authority unified report`() {
        composeRule.setContent {
            MaterialTheme {
                Phase41EmpireOsScreen(
                    onBack = {},
                    injectedViewModel = viewModel
                )
            }
        }
        composeRule.waitForIdle()
        waitUntilIdle {
            composeRule.onAllNodesWithTag("empire41_tablet_nav_rail").fetchSemanticsNodes().isNotEmpty() &&
                viewModel.uiState.value.infraPillars.size == 7
        }
        composeRule.onNodeWithTag("empire41_tablet_nav_rail").assertIsDisplayed()

        // Backend & Infra Readiness tab
        composeRule.onNodeWithTag("empire41_rail_tab_3").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("empire41_infra_tab").assertIsDisplayed()

        // Owner Authority tab -> Generate Unified Report
        composeRule.onNodeWithTag("empire41_rail_tab_4").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("empire41_owner_tab").performScrollToNode(hasTestTag("empire41_generate_report_button"))
        composeRule.onNodeWithTag("empire41_generate_report_button").performClick()
        waitUntilIdle {
            viewModel.uiState.value.governance?.lastUnifiedBusinessReport?.contains("0/7 external production pillars live") == true
        }
        val report = viewModel.uiState.value.governance!!.lastUnifiedBusinessReport
        assertTrue(report.contains("INR 0.00"))
        assertTrue(report.contains("Bikash Kumar Naik"))
    }
}
