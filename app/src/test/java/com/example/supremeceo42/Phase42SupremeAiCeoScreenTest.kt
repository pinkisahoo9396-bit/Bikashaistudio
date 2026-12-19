package com.example.supremeceo42

import android.content.Context
import android.os.Looper
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.empire41.Phase41EmpireOsEngine
import com.example.ott40.PaAbXstreemOttEngine
import com.example.ui.screens.Phase42SupremeAiCeoScreen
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
class Phase42SupremeAiCeoScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var database: CinemaAppDatabase
    private lateinit var viewModelStore: ViewModelStore
    private lateinit var viewModel: Phase42SupremeAiCeoViewModel

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val ceo = CeoOrchestrationEngine(database = database)
        val ott = PaAbXstreemOttEngine(database = database, ceoEngine = ceo, context = null)
        val empire = Phase41EmpireOsEngine(database = database, ceoEngine = ceo, ottEngine = ott, context = null)
        val engine = Phase42SupremeAiCeoEngine(database = database, ceoEngine = ceo, ottEngine = ott, empireEngine = empire, context = null)
        runBlocking { engine.ensureInitialized() }
        viewModelStore = ViewModelStore()
        val factory = Phase42SupremeAiCeoViewModel.Factory(engine = engine)
        viewModel = ViewModelProvider(viewModelStore, factory)[Phase42SupremeAiCeoViewModel::class.java]
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        database.close()
    }

    private fun waitUntilIdle(timeoutMillis: Long = 10_000L, condition: () -> Boolean) {
        composeRule.waitUntil(timeoutMillis) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            condition()
        }
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-port")
    fun phoneLayout_rendersHindiHomeRunsAutonomousCycleAndSwitchesTabs() {
        composeRule.setContent {
            MaterialTheme {
                Phase42SupremeAiCeoScreen(
                    onBack = {},
                    onOpenRoute = {},
                    injectedViewModel = viewModel
                )
            }
        }
        composeRule.waitForIdle()
        waitUntilIdle { viewModel.uiState.value.selfMonitors.size == 11 }

        composeRule.onNodeWithTag("ceo42_phone_tab_row").assertIsDisplayed()
        composeRule.onNodeWithTag("ceo42_run_autonomous_cycle_button").performClick()

        waitUntilIdle {
            !viewModel.uiState.value.isBusy &&
                viewModel.uiState.value.ceoState.totalAutonomousCyclesRun >= 1
        }
        assertTrue(viewModel.uiState.value.ceoState.lastDailyReportHindi.contains("INR 0.00"))

        // Switch to 16 Departments & OTT tab
        composeRule.onNodeWithTag("ceo42_tab_depts").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ceo42_depts_list").assertIsDisplayed()

        // Switch to Owner Protection tab & verify Emergency Stop switch
        composeRule.onNodeWithTag("ceo42_tab_protection").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ceo42_switch_emergency_stop").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w1024dp-h720dp-land")
    fun tabletLayout_rendersNavigationRailSelfMonitorAndLevel3ApprovalFlow() {
        composeRule.setContent {
            MaterialTheme {
                Phase42SupremeAiCeoScreen(
                    onBack = {},
                    onOpenRoute = {},
                    injectedViewModel = viewModel
                )
            }
        }
        composeRule.waitForIdle()
        waitUntilIdle { viewModel.uiState.value.selfMonitors.size == 11 }

        composeRule.onNodeWithTag("ceo42_tablet_nav_rail").assertIsDisplayed()

        // Run 11-pillar self-monitoring on Monitor tab
        composeRule.onNodeWithTag("ceo42_tab_monitor").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ceo42_run_self_monitor_button").performClick()
        waitUntilIdle {
            !viewModel.uiState.value.isBusy &&
                viewModel.uiState.value.auditLogs.any { it.category == "MONITORING" }
        }

        // Trigger a Level-3 Owner Approval lock on Owner Protection tab
        composeRule.onNodeWithTag("ceo42_tab_protection").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ceo42_trigger_l3_UNBUDGETED_SPENDING").performClick()
        waitUntilIdle {
            !viewModel.uiState.value.isBusy &&
                viewModel.uiState.value.pendingLevel3Count >= 1
        }
        assertTrue(viewModel.uiState.value.level3Approvals.any { it.triggerType == "UNBUDGETED_SPENDING" })
    }
}
