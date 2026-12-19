package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.engines.EngineController
import com.example.engines.EngineState
import com.example.engines.EngineTelemetry
import com.example.ui.EngineLogSeverity
import com.example.ui.EngineTelemetryViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric unit tests verifying EngineTelemetryViewModel retrieves the last 10
 * real execution, metric, and lifecycle log entries per engine.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EngineTelemetryViewModelTest {

    private lateinit var application: Application
    private lateinit var viewModel: EngineTelemetryViewModel

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        viewModel = EngineTelemetryViewModel(application)
    }

    @Test
    fun getLastLogsForEngine_capsAt10MostRecentEntriesAndIsolatesEngines() {
        val telemetry = EngineTelemetry()
        val controller = EngineController(telemetryLogger = telemetry)
        viewModel.attachEngineController(controller)

        // Log 15 metric entries for Engine 1 with distinct sequential messages
        for (i in 1..15) {
            telemetry.logExecutionMetric(
                engineNumber = 1,
                engineName = "Supreme Director AI",
                taskName = "director_pass_$i",
                executionTimeMs = (10L + i),
                memoryUsedMb = 60.0 + i,
                memoryDeltaMb = 0.5,
                state = if (i == 15) EngineState.ERROR("Scene pacing warning") else EngineState.COMPLETED
            )
        }
        // Log 1 lifecycle event for Engine 5
        telemetry.logLifecycleEvent(
            engineNumber = 5,
            engineName = "World Building & Location AI",
            state = EngineState.IDLE,
            message = "World biome cache initialized"
        )

        viewModel.refreshAllEngineLogs()

        val engine1Logs = viewModel.engineLogsMap.value[1].orEmpty()
        assertEquals("Should cap detailed logs at exactly 10 entries", 10, engine1Logs.size)
        assertTrue(
            "Most recent entry (#15) should appear first",
            engine1Logs.first().message.contains("director_pass_15")
        )
        assertEquals(EngineLogSeverity.ERROR, engine1Logs.first().severity)
        assertTrue(
            "Entry #6 should be the 10th most recent entry",
            engine1Logs.last().message.contains("director_pass_6")
        )
        assertFalse(
            "Older entry #1 beyond last 10 should be trimmed",
            engine1Logs.any { it.message.contains("director_pass_1'") }
        )

        val engine5Logs = viewModel.engineLogsMap.value[5].orEmpty()
        assertEquals(1, engine5Logs.size)
        assertEquals(EngineLogSeverity.LIFECYCLE, engine5Logs.first().severity)
        assertTrue(engine5Logs.first().message.contains("World biome cache initialized"))

        // Untouched engine has 0 log entries
        assertTrue(viewModel.engineLogsMap.value[20].orEmpty().isEmpty())
    }

    @Test
    fun getLastLogsForEngine_includesBaseEngineExecutionLogsAndTogglesExpansion() {
        val telemetry = EngineTelemetry()
        val controller = EngineController(telemetryLogger = telemetry)
        viewModel.attachEngineController(controller)

        controller.initializeEngine(3)
        controller.executeEngineTask(3, "breakdown_act_one")

        assertFalse(viewModel.isDetailedLogsExpanded(3))
        viewModel.toggleDetailedLogs(3)
        assertTrue(viewModel.isDetailedLogsExpanded(3))

        val logs = viewModel.engineLogsMap.value[3].orEmpty()
        assertTrue("Expected real execution & telemetry logs for Engine 3", logs.isNotEmpty())
        assertTrue("Should not exceed 10 log entries", logs.size <= 10)
        assertTrue(
            "Should include task execution message",
            logs.any { it.message.contains("breakdown_act_one") }
        )

        viewModel.toggleDetailedLogs(3)
        assertFalse(viewModel.isDetailedLogsExpanded(3))
    }
}
