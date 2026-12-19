package com.example.ui

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.model.EngineStatus
import com.example.ui.components.EngineStatusDashboard
import com.example.ui.components.evaluateHealthAlert
import com.example.ui.theme.DarkCinematicTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class EngineStatusDashboardTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var application: Application
    private lateinit var viewModel: EngineStatusViewModel

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        viewModel = EngineStatusViewModel(application)
        runBlocking {
            viewModel.auditDirect("proj-mayaavi-01")
        }
    }

    @Test
    fun engineStatusDashboard_displaysSystemHealthMatrixAndAll20IndependentEngines() {
        composeTestRule.setContent {
            DarkCinematicTheme {
                EngineStatusDashboard(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        val summary = viewModel.statusSummary.value
        assertNotNull(summary)
        assertEquals(20, summary!!.totalEngines)

        composeTestRule.onNodeWithTag("engine_status_dashboard").assertIsDisplayed()
        composeTestRule.onNodeWithTag("engine_status_health_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("engine_status_health_gauge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("engine_status_matrix").assertIsDisplayed()

        // Verify matrix covers engine 1 through engine 20
        composeTestRule.onNodeWithTag("engine_matrix_tile_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("engine_matrix_tile_20").assertIsDisplayed()

        // Scroll to first and last engine cards
        composeTestRule.onNodeWithTag("engine_status_grid")
            .performScrollToNode(hasTestTag("engine_status_card_1"))
        composeTestRule.onNodeWithTag("engine_status_card_1").assertIsDisplayed()

        composeTestRule.onNodeWithTag("engine_status_grid")
            .performScrollToNode(hasTestTag("engine_status_card_20"))
        composeTestRule.onNodeWithTag("engine_status_card_20").assertIsDisplayed()
    }

    @Test
    fun engineStatusDashboard_filtersByStatusSearchAndExpandsLiveExecutionDiagnostics() {
        var openedEngineNumber: Int? = null

        viewModel.updateEngineExecution(
            engineNumber = 1,
            isRunning = true,
            progress = 0.72f,
            log = "Synthesizing 3-act directorial pacing telemetry"
        )

        composeTestRule.setContent {
            DarkCinematicTheme {
                EngineStatusDashboard(
                    viewModel = viewModel,
                    onOpenEngine = { openedEngineNumber = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        val firstCompleteEngine = viewModel.engineStates.value.first { it.status == EngineStatus.COMPLETE }

        // Filter by COMPLETE status via ViewModel-backed filter chip
        composeTestRule.onNodeWithTag("engine_status_grid")
            .performScrollToNode(hasTestTag("engine_status_filter_complete"))
        composeTestRule.onNodeWithTag("engine_status_filter_complete").performClick()
        composeTestRule.waitForIdle()
        assertEquals(EngineStatus.COMPLETE, viewModel.selectedStatusFilter.value)

        composeTestRule.onNodeWithTag("engine_status_grid")
            .performScrollToNode(hasTestTag("engine_status_card_${firstCompleteEngine.engineNumber}"))
        composeTestRule.onNodeWithTag("engine_status_card_${firstCompleteEngine.engineNumber}")
            .assertIsDisplayed()

        // Clear status filter via All chip before searching Engine 01
        composeTestRule.onNodeWithTag("engine_status_grid")
            .performScrollToNode(hasTestTag("engine_status_filter_all"))
        composeTestRule.onNodeWithTag("engine_status_filter_all").performClick()
        composeTestRule.waitForIdle()
        assertEquals(null, viewModel.selectedStatusFilter.value)

        // Search for Engine 01 (Supreme Director)
        composeTestRule.onNodeWithTag("engine_status_search_input")
            .performTextInput("Supreme Director")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("engine_status_grid")
            .performScrollToNode(hasTestTag("engine_status_card_1"))
        composeTestRule.onNodeWithTag("engine_status_card_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("engine_runtime_banner_1", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText(
            "Synthesizing 3-act directorial pacing telemetry",
            substring = true,
            useUnmergedTree = true
        ).assertExists()

        // Expand Engine 01 diagnostics and trigger Open Engine callback
        composeTestRule.onNodeWithTag("engine_status_card_1").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, viewModel.expandedEngineNumber.value)
        composeTestRule.onNodeWithTag("engine_expanded_details_1", useUnmergedTree = true).assertExists()

        composeTestRule.onNodeWithTag("engine_status_grid")
            .performScrollToNode(hasTestTag("engine_status_open_btn_1"))
        composeTestRule.onNodeWithTag("engine_status_open_btn_1").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, openedEngineNumber)

        // Verify non-matching search shows empty state & reset restores all 20 engines
        composeTestRule.onNodeWithTag("engine_status_grid")
            .performScrollToNode(hasTestTag("engine_status_clear_search_btn"))
        composeTestRule.onNodeWithTag("engine_status_clear_search_btn").performClick()
        composeTestRule.onNodeWithTag("engine_status_search_input")
            .performTextInput("nonexistent_engine_xyz")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("engine_status_grid")
            .performScrollToNode(hasTestTag("engine_status_reset_filters_btn"))
        composeTestRule.onNodeWithTag("engine_status_empty_state").assertIsDisplayed()

        composeTestRule.onNodeWithTag("engine_status_reset_filters_btn").performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.getFilteredEngineStates().size == 20)
    }

    @Test
    fun engineStatusDashboard_queriesAndDisplaysLatencyAndUptimeTelemetryMetrics() {
        val telemetry = com.example.engines.EngineTelemetry()
        val controller = com.example.engines.EngineController(telemetryLogger = telemetry)

        controller.initializeEngine(1)
        val engine1 = controller.getEngine(1) as com.example.engines.StandardCinemaEngine
        val initEpoch = engine1.initializedAtEpochMs

        telemetry.logExecutionMetric(
            engineNumber = 1,
            engineName = "Supreme Director AI",
            taskName = "compose_director_pass",
            executionTimeMs = 42L,
            memoryUsedMb = 62.5,
            memoryDeltaMb = 1.5,
            state = com.example.engines.EngineState.COMPLETED
        )

        viewModel.attachEngineController(controller)
        runBlocking {
            viewModel.auditDirect("proj-mayaavi-01")
        }
        viewModel.refreshTelemetryMetrics(nowEpochMs = initEpoch + 125_000L)

        composeTestRule.setContent {
            DarkCinematicTheme {
                EngineStatusDashboard(
                    viewModel = viewModel,
                    engineController = controller
                )
            }
        }
        composeTestRule.waitForIdle()

        // Re-apply deterministic uptime clock after initial attach recomposition
        viewModel.refreshTelemetryMetrics(nowEpochMs = initEpoch + 125_000L)
        composeTestRule.waitForIdle()

        // System-level telemetry rollup in health banner
        composeTestRule.onNodeWithTag("engine_status_telemetry_summary").assertIsDisplayed()
        composeTestRule.onNodeWithTag("engine_status_avg_latency_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("engine_status_uptime_summary_pill").assertIsDisplayed()
        composeTestRule.onNodeWithText("42.0 ms", substring = true, useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("1/20 Active", substring = true, useUnmergedTree = true).assertExists()

        // Scroll to Engine 01 card and verify latency & uptime metrics are displayed
        composeTestRule.onNodeWithTag("engine_status_grid")
            .performScrollToNode(hasTestTag("engine_status_card_1"))
        composeTestRule.onNodeWithTag("engine_status_card_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("engine_telemetry_row_1", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("engine_latency_metric_1", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("engine_uptime_metric_1", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("42 ms", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("2m 05s", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("100.0% avail", useUnmergedTree = true).assertExists()

        // Probe all 20 engines and verify Engine 20 updates from Standby to active telemetry
        runBlocking {
            viewModel.probeEngineTelemetryDirect(nowEpochMs = System.currentTimeMillis() + 12_000L)
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("engine_status_grid")
            .performScrollToNode(hasTestTag("engine_status_card_20"))
        composeTestRule.onNodeWithTag("engine_status_card_20").assertIsDisplayed()
        composeTestRule.onNodeWithTag("engine_latency_metric_20", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("engine_uptime_metric_20", useUnmergedTree = true).assertExists()
        assertEquals(20, viewModel.statusSummary.value?.activeUptimeEngines)
    }

    @Test
    fun engineStatusDashboard_expandsDetailedLogsPanelShowingLast10EntriesFromTelemetryViewModel() {
        val telemetry = com.example.engines.EngineTelemetry()
        val controller = com.example.engines.EngineController(telemetryLogger = telemetry)
        val telemetryViewModel = EngineTelemetryViewModel(application)

        // Log 13 distinct real telemetry entries on Engine 1 to verify strict 10-entry cap
        for (idx in 1..13) {
            telemetry.logExecutionMetric(
                engineNumber = 1,
                engineName = "Supreme Director AI",
                taskName = "cinematic_take_$idx",
                executionTimeMs = 20L + idx,
                memoryUsedMb = 64.0,
                memoryDeltaMb = 0.5,
                state = com.example.engines.EngineState.COMPLETED
            )
        }

        viewModel.attachEngineController(controller)
        telemetryViewModel.attachEngineController(controller)
        runBlocking {
            viewModel.auditDirect("proj-mayaavi-01")
        }

        composeTestRule.setContent {
            DarkCinematicTheme {
                EngineStatusDashboard(
                    viewModel = viewModel,
                    telemetryViewModel = telemetryViewModel,
                    engineController = controller
                )
            }
        }
        composeTestRule.waitForIdle()

        // Narrow to Engine 01 and open its 'Detailed Logs' expansion panel
        composeTestRule.onNodeWithTag("engine_status_search_input")
            .performTextInput("Supreme Director")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("engine_status_grid")
            .performScrollToNode(hasTestTag("engine_status_card_1"))
        composeTestRule.onNodeWithTag("engine_detailed_logs_toggle_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("engine_detailed_logs_toggle_1").performClick()
        composeTestRule.waitForIdle()

        assertTrue(telemetryViewModel.isDetailedLogsExpanded(1))
        composeTestRule.onNodeWithTag("engine_detailed_logs_panel_1", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("engine_detailed_log_entry_1_0", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("engine_detailed_log_entry_1_9", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("engine_detailed_log_entry_1_10", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("cinematic_take_13", substring = true, useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("cinematic_take_4", substring = true, useUnmergedTree = true).assertExists()
    }

    @Test
    fun engineStatusDashboard_healthAlertIndicatorTransitionsGreenToRedOnLatencyAndUptimeBreaches() {
        val telemetry = com.example.engines.EngineTelemetry()
        val controller = com.example.engines.EngineController(telemetryLogger = telemetry)
        val telemetryViewModel = EngineTelemetryViewModel(application)

        // Start healthy: Engine 1 within SLA (100% uptime, 120ms <= 500ms)
        controller.initializeEngine(1)
        telemetry.logExecutionMetric(
            engineNumber = 1,
            engineName = "Supreme Director AI",
            taskName = "nominal_director_pass",
            executionTimeMs = 120L,
            memoryUsedMb = 60.0,
            memoryDeltaMb = 1.0,
            state = com.example.engines.EngineState.COMPLETED
        )

        viewModel.attachEngineController(controller)
        telemetryViewModel.attachEngineController(controller)
        runBlocking {
            viewModel.auditDirect("proj-mayaavi-01")
        }

        // Verify exact boundary evaluation (99.9% & 500ms => GREEN; 99.8% or 501ms => RED)
        val baseEngine = viewModel.getEngineState(1)!!
        val boundaryHealthy = baseEngine.copy(uptimePercent = 99.9, latencyMs = 500L).evaluateHealthAlert()
        assertEquals(false, boundaryHealthy.isAlert)
        assertEquals(com.example.ui.theme.NeonEmerald, boundaryHealthy.indicatorColor)

        val latencyBreach = baseEngine.copy(uptimePercent = 100.0, latencyMs = 501L).evaluateHealthAlert()
        assertEquals(true, latencyBreach.isAlert)
        assertEquals(true, latencyBreach.isLatencyBreached)
        assertEquals(com.example.ui.theme.CrimsonRed, latencyBreach.indicatorColor)

        val uptimeBreach = baseEngine.copy(uptimePercent = 99.8, latencyMs = 120L).evaluateHealthAlert()
        assertEquals(true, uptimeBreach.isAlert)
        assertEquals(true, uptimeBreach.isUptimeBreached)
        assertEquals(com.example.ui.theme.CrimsonRed, uptimeBreach.indicatorColor)

        composeTestRule.setContent {
            DarkCinematicTheme {
                EngineStatusDashboard(
                    viewModel = viewModel,
                    telemetryViewModel = telemetryViewModel,
                    engineController = controller
                )
            }
        }
        composeTestRule.waitForIdle()

        // Initially GREEN healthy at system banner & Engine 01
        composeTestRule.onNodeWithTag("engine_status_system_health_alert").assertIsDisplayed()
        composeTestRule.onNodeWithText("All engines within SLA", substring = true, useUnmergedTree = true).assertExists()

        composeTestRule.onNodeWithTag("engine_status_grid")
            .performScrollToNode(hasTestTag("engine_status_card_1"))
        composeTestRule.onNodeWithTag("engine_health_alert_indicator_1", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Nominal (≥ 99.9% uptime • ≤ 500ms latency)", useUnmergedTree = true)
            .assertExists()

        // Breach 1: Engine 1 latency exceeds 500ms (640ms) -> indicator shifts to RED ALERT
        telemetry.logExecutionMetric(
            engineNumber = 1,
            engineName = "Supreme Director AI",
            taskName = "heavy_scene_pass",
            executionTimeMs = 640L,
            memoryUsedMb = 68.0,
            memoryDeltaMb = 2.0,
            state = com.example.engines.EngineState.COMPLETED
        )
        // Breach 2: Engine 2 uptime drops below 99.9% (1 success + 1 error = 50.0%)
        controller.initializeEngine(2)
        telemetry.logExecutionMetric(
            engineNumber = 2,
            engineName = "Story Intelligence AI",
            taskName = "story_pass_1",
            executionTimeMs = 90L,
            memoryUsedMb = 62.0,
            memoryDeltaMb = 1.0,
            state = com.example.engines.EngineState.COMPLETED
        )
        telemetry.logExecutionMetric(
            engineNumber = 2,
            engineName = "Story Intelligence AI",
            taskName = "story_pass_2",
            executionTimeMs = 95L,
            memoryUsedMb = 64.0,
            memoryDeltaMb = 1.0,
            state = com.example.engines.EngineState.ERROR("Upstream fault")
        )
        viewModel.refreshTelemetryMetrics()
        composeTestRule.waitForIdle()

        // Verify Engine 1 switched to RED latency alert
        composeTestRule.onNodeWithText("Latency 640 ms exceeds 500ms threshold", useUnmergedTree = true)
            .assertExists()

        // Verify Engine 2 switched to RED uptime alert
        composeTestRule.onNodeWithTag("engine_status_grid")
            .performScrollToNode(hasTestTag("engine_status_card_2"))
        composeTestRule.onNodeWithTag("engine_health_alert_indicator_2", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Uptime 50.0% below 99.9% threshold", useUnmergedTree = true)
            .assertExists()

        // Scroll back to header and verify system alert reports RED ALERT (2)
        composeTestRule.onNodeWithTag("engine_status_grid")
            .performScrollToNode(hasTestTag("engine_status_health_banner"))
        composeTestRule.onNodeWithText("ALERT (2)", useUnmergedTree = true).assertExists()
    }
}
