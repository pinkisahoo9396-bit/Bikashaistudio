package com.example.engines

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.ui.screens.EngineTelemetryDashboardScreen
import com.example.ui.theme.DarkCinematicTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EngineTelemetryDashboardScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var telemetryLogger: DefaultEngineTelemetryLogger
    private lateinit var engineController: EngineController

    @Before
    fun setUp() {
        telemetryLogger = DefaultEngineTelemetryLogger()
        engineController = EngineController(telemetryLogger = telemetryLogger)
    }

    @Test
    fun emptyStateShownInitiallyAndTransitionsToLiveChartsWhenPipelineExecutes() {
        composeTestRule.setContent {
            DarkCinematicTheme {
                EngineTelemetryDashboardScreen(engineController = engineController)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("engine_telemetry_dashboard_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("kpi_monitored_engines").assertIsDisplayed()
        composeTestRule.onNodeWithText("0/20").assertIsDisplayed()

        composeTestRule.onNodeWithTag("telemetry_lazy_column")
            .performScrollToNode(hasTestTag("telemetry_empty_state"))
        composeTestRule.onNodeWithTag("telemetry_empty_state").assertIsDisplayed()

        // Run pipeline directly via EngineController and verify real-time StateFlow chart updates
        engineController.initializeEngine()
        engineController.startPipeline("ui_telemetry_check")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("telemetry_lazy_column")
            .performScrollToNode(hasTestTag("memory_telemetry_chart_canvas"))
        composeTestRule.onNodeWithTag("memory_telemetry_chart_canvas").assertIsDisplayed()

        composeTestRule.onNodeWithTag("telemetry_lazy_column")
            .performScrollToNode(hasTestTag("execution_time_chart_canvas"))
        composeTestRule.onNodeWithTag("execution_time_chart_canvas").assertIsDisplayed()

        composeTestRule.onNodeWithTag("telemetry_lazy_column")
            .performScrollToNode(hasTestTag("kpi_monitored_engines"))
        composeTestRule.onNodeWithText("20/20").assertIsDisplayed()
    }

    @Test
    fun chartFiltersAndClearButtonToggleChartsAndTelemetryState() {
        engineController.initializeEngine()
        engineController.startPipeline("filter_test_sweep")

        composeTestRule.setContent {
            DarkCinematicTheme {
                EngineTelemetryDashboardScreen(engineController = engineController)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("telemetry_lazy_column")
            .performScrollToNode(hasTestTag("memory_telemetry_chart_card"))
        composeTestRule.onNodeWithTag("memory_telemetry_chart_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("telemetry_lazy_column")
            .performScrollToNode(hasTestTag("execution_time_chart_card"))
        composeTestRule.onNodeWithTag("execution_time_chart_card").assertIsDisplayed()

        // Switch to Memory Only
        composeTestRule.onNodeWithTag("telemetry_lazy_column")
            .performScrollToNode(hasTestTag("chart_filter_memory_only"))
        composeTestRule.onNodeWithTag("chart_filter_memory_only").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("telemetry_lazy_column")
            .performScrollToNode(hasTestTag("memory_telemetry_chart_card"))
        composeTestRule.onNodeWithTag("memory_telemetry_chart_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("execution_time_chart_card").assertDoesNotExist()

        // Switch to Execution Time Only
        composeTestRule.onNodeWithTag("telemetry_lazy_column")
            .performScrollToNode(hasTestTag("chart_filter_execution_only"))
        composeTestRule.onNodeWithTag("chart_filter_execution_only").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("telemetry_lazy_column")
            .performScrollToNode(hasTestTag("execution_time_chart_card"))
        composeTestRule.onNodeWithTag("execution_time_chart_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("memory_telemetry_chart_card").assertDoesNotExist()

        // Clear telemetry returns to empty state
        composeTestRule.onNodeWithTag("telemetry_clear_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("telemetry_lazy_column")
            .performScrollToNode(hasTestTag("telemetry_empty_state"))
        composeTestRule.onNodeWithTag("telemetry_empty_state").assertIsDisplayed()
        composeTestRule.onNodeWithTag("telemetry_lazy_column")
            .performScrollToNode(hasTestTag("kpi_monitored_engines"))
        composeTestRule.onNodeWithText("0/20").assertIsDisplayed()
    }

    @Test
    fun thresholdBreachDisplaysVisualNotificationBannerAndAlertFeedWithAcknowledge() {
        composeTestRule.setContent {
            DarkCinematicTheme {
                EngineTelemetryDashboardScreen(engineController = engineController)
            }
        }
        composeTestRule.waitForIdle()

        // Lower latency threshold via AlertingSystem and log a metric exceeding both thresholds
        engineController.alertingSystem.updateThresholds(
            memoryThresholdMb = 25.0,
            latencyThresholdMs = 40L,
            criticalMemoryThresholdMb = 100.0,
            criticalLatencyThresholdMs = 150L
        )
        telemetryLogger.logExecutionMetric(
            engineNumber = 9,
            engineName = "Video Generation AI",
            taskName = "high_res_motion_pass",
            executionTimeMs = 220L,
            memoryUsedMb = 140.0,
            state = EngineState.COMPLETED
        )
        composeTestRule.waitForIdle()

        // Verify live visual alert banner renders and can be acknowledged
        composeTestRule.onNodeWithTag("telemetry_lazy_column")
            .performScrollToNode(hasTestTag("telemetry_alert_banner"))
        composeTestRule.onNodeWithTag("telemetry_alert_banner").assertIsDisplayed()

        composeTestRule.onNodeWithTag("telemetry_lazy_column")
            .performScrollToNode(hasTestTag("alert_item_9_latency"))
        composeTestRule.onNodeWithTag("alert_item_9_latency").assertIsDisplayed()

        composeTestRule.onNodeWithTag("telemetry_lazy_column")
            .performScrollToNode(hasTestTag("alerts_ack_all_button"))
        composeTestRule.onNodeWithTag("alerts_ack_all_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("telemetry_alert_banner").assertDoesNotExist()
    }
}
