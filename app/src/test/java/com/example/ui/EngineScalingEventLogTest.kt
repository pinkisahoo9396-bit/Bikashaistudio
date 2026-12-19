package com.example.ui

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.engines.EngineController
import com.example.engines.EngineScalingManager
import com.example.engines.EngineState
import com.example.engines.EngineTelemetry
import com.example.engines.RenderQueuePriority
import com.example.engines.SystemLoadSnapshot
import com.example.engines.SystemResourceProbe
import com.example.ui.theme.DarkCinematicTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class EngineScalingEventLogTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var application: Application
    private lateinit var telemetry: EngineTelemetry
    private lateinit var controller: EngineController
    private lateinit var telemetryViewModel: EngineTelemetryViewModel
    private lateinit var scalingManager: EngineScalingManager

    private val baselineLoad = SystemLoadSnapshot(
        cpuLoadFraction = 0.30,
        heapUtilizationFraction = 0.40,
        availableMemoryMb = 620.0,
        totalMemoryBudgetMb = 1024.0,
        availableCpuCores = 8,
        activeEngineCount = 2,
        pendingRenderJobCount = 0
    )

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        telemetry = EngineTelemetry()
        controller = EngineController(telemetryLogger = telemetry)
        telemetryViewModel = EngineTelemetryViewModel(application)
        telemetryViewModel.attachEngineController(controller)
        scalingManager = EngineScalingManager(
            registry = controller.registry,
            telemetryLogger = telemetry,
            resourceProbe = SystemResourceProbe { active, pending ->
                baselineLoad.copy(activeEngineCount = active, pendingRenderJobCount = pending)
            }
        )
    }

    @Test
    fun engineScalingEventLog_rendersLivePriorityShiftsAndResourceDeltas() {
        composeTestRule.setContent {
            DarkCinematicTheme {
                scalingManager.EngineScalingEventLog(telemetryViewModel = telemetryViewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("engine_scaling_event_log").assertIsDisplayed()
        composeTestRule.onNodeWithTag("engine_scaling_event_log_header").assertIsDisplayed()
        composeTestRule.onNodeWithTag("engine_scaling_current_priority_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("engine_scaling_resource_strip").assertIsDisplayed()

        // Trigger a live priority shift to CRITICAL_4K_EXPORT via the UI control pill
        composeTestRule.onNodeWithTag("scaling_priority_pill_critical_4k_export")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals(
            RenderQueuePriority.CRITICAL_4K_EXPORT,
            scalingManager.scalingSnapshot.value.renderQueuePriority
        )
        assertTrue(
            "TelemetryViewModel should capture the priority shift event",
            telemetryViewModel.scalingEvents.value.any { it.isPriorityShift }
        )

        // Scroll newest event card (index 2: after header & filters) to top so expanded details are visible
        composeTestRule.onNodeWithTag("engine_scaling_event_log_list")
            .performScrollToIndex(2)
        composeTestRule.onNodeWithTag("scaling_event_card_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("scaling_event_card_0").performClick()
        composeTestRule.waitForIdle()

        val latestEvent = telemetryViewModel.scalingEvents.value.first()
        composeTestRule.onNodeWithTag("scaling_event_details_${latestEvent.eventId}")
            .assertIsDisplayed()
    }

    @Test
    fun engineScalingEventLog_integratesEngineTelemetryViewModelLogsAndFilters() {
        // Record real execution telemetry for Engine 18 (Cinema Rendering AI)
        telemetry.logExecutionMetric(
            engineNumber = 18,
            engineName = "Cinema Rendering AI",
            taskName = "encode_4k_master_pass",
            executionTimeMs = 640L,
            memoryUsedMb = 215.4,
            memoryDeltaMb = 18.2,
            state = EngineState.COMPLETED
        )
        scalingManager.setRenderQueuePriority(RenderQueuePriority.CRITICAL_4K_EXPORT, pendingRenderJobCount = 2)
        telemetryViewModel.attachScalingManager(scalingManager)
        telemetryViewModel.refreshScalingAndTelemetryLogs()

        composeTestRule.setContent {
            DarkCinematicTheme {
                scalingManager.EngineScalingEventLog(telemetryViewModel = telemetryViewModel)
            }
        }
        composeTestRule.waitForIdle()

        // Filter to Priority Shifts only
        composeTestRule.onNodeWithTag("engine_scaling_event_log_list")
            .performScrollToIndex(1)
        composeTestRule.onNodeWithTag("scaling_log_filter_priority_shifts")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("engine_scaling_event_log_list")
            .performScrollToIndex(2)
        composeTestRule.onNodeWithTag("scaling_event_card_0").assertIsDisplayed()

        // Expand top priority shift event and verify correlated telemetry log from EngineTelemetryViewModel
        composeTestRule.onNodeWithTag("scaling_event_card_0").performClick()
        composeTestRule.waitForIdle()

        assertTrue(
            "Correlated telemetry log for Engine 18 should be visible",
            composeTestRule.onAllNodesWithText("encode_4k_master_pass", substring = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        )

        // Switch filter to Telemetry Logs to inspect raw EngineTelemetryViewModel entries
        composeTestRule.onNodeWithTag("engine_scaling_event_log_list")
            .performScrollToIndex(1)
        composeTestRule.onNodeWithTag("scaling_log_filter_telemetry")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("engine_scaling_event_log_list")
            .performScrollToNode(hasTestTag("scaling_telemetry_log_row_0"))
        composeTestRule.onNodeWithTag("scaling_telemetry_log_row_0").assertIsDisplayed()
        composeTestRule.onNodeWithText("encode_4k_master_pass", substring = true).assertIsDisplayed()
    }
}
