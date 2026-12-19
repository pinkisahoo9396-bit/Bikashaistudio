package com.example.engines

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AlertingSystemTest {

    private lateinit var telemetry: EngineTelemetry
    private lateinit var alertingSystem: AlertingSystem

    @Before
    fun setUp() {
        telemetry = EngineTelemetry()
        alertingSystem = AlertingSystem(
            telemetryLogger = telemetry,
            initialThresholds = EngineAlertThresholds(
                memoryThresholdMb = 128.0,
                criticalMemoryThresholdMb = 256.0,
                latencyThresholdMs = 50L,
                criticalLatencyThresholdMs = 200L
            )
        )
    }

    @Test
    fun testMemoryThresholdBreachTriggersUiStateAndNotification() {
        val dispatched = mutableListOf<EnginePerformanceAlert>()
        alertingSystem.setNotificationDispatcher { dispatched.add(it) }

        // Below threshold: no alert
        telemetry.logExecutionMetric(
            engineNumber = 8,
            engineName = "Image Generation Diffusion AI",
            taskName = "draft_frame",
            executionTimeMs = 20L,
            memoryUsedMb = 96.5,
            state = EngineState.COMPLETED
        )
        assertEquals(0, alertingSystem.uiState.value.activeAlerts.size)
        assertNull(alertingSystem.uiState.value.latestBannerAlert)

        // Above critical memory threshold: CRITICAL alert + notification
        telemetry.logExecutionMetric(
            engineNumber = 9,
            engineName = "Video Generation AI",
            taskName = "upscale_4k_sequence",
            executionTimeMs = 30L,
            memoryUsedMb = 310.25,
            state = EngineState.COMPLETED
        )

        val state = alertingSystem.uiState.value
        assertEquals(1, state.activeAlerts.size)
        assertEquals(1, state.unacknowledgedCount)
        assertEquals(1, state.criticalCount)
        assertTrue(9 in state.breachedEngineNumbers)
        assertNotNull(state.latestBannerAlert)
        assertEquals(AlertMetricType.MEMORY, state.latestBannerAlert?.metricType)
        assertEquals(AlertSeverity.CRITICAL, state.latestBannerAlert?.severity)
        assertEquals(1, dispatched.size)
    }

    @Test
    fun testLatencyThresholdBreachTriggersWarningAndCriticalAlerts() {
        telemetry.logExecutionMetric(
            engineNumber = 14,
            engineName = "VFX & CGI Particle AI",
            taskName = "particle_pass",
            executionTimeMs = 120L,
            memoryUsedMb = 64.0,
            state = EngineState.COMPLETED
        )

        var state = alertingSystem.uiState.value
        assertEquals(1, state.activeAlerts.size)
        assertEquals(AlertMetricType.LATENCY, state.activeAlerts.first().metricType)
        assertEquals(AlertSeverity.WARNING, state.activeAlerts.first().severity)
        assertEquals(1, state.warningCount)

        // Critical latency breach on Engine #18
        telemetry.logExecutionMetric(
            engineNumber = 18,
            engineName = "Cinema Rendering AI",
            taskName = "encode_master_mp4",
            executionTimeMs = 450L,
            memoryUsedMb = 80.0,
            state = EngineState.COMPLETED
        )

        state = alertingSystem.uiState.value
        assertEquals(2, state.activeAlerts.size)
        assertEquals(1, state.criticalCount)
        assertEquals(1, state.warningCount)
        assertTrue(18 in state.breachedEngineNumbers)
    }

    @Test
    fun testThresholdUpdateReEvaluatesBufferedTelemetryAndAcknowledgeDismissFlow() {
        // Log nominal under initial limits (128MB, 50ms)
        telemetry.logExecutionMetric(
            engineNumber = 3,
            engineName = "Screenplay AI",
            taskName = "dialogue_pass",
            executionTimeMs = 35L,
            memoryUsedMb = 80.0,
            state = EngineState.COMPLETED
        )
        assertEquals(0, alertingSystem.uiState.value.activeAlerts.size)

        // Tighten thresholds -> existing Engine #3 metric now exceeds latency 20ms & memory 40MB
        alertingSystem.updateThresholds(
            memoryThresholdMb = 40.0,
            latencyThresholdMs = 20L,
            criticalMemoryThresholdMb = 100.0,
            criticalLatencyThresholdMs = 100L
        )

        var state = alertingSystem.uiState.value
        assertEquals(2, state.activeAlerts.size)
        assertEquals(2, state.unacknowledgedCount)

        // Acknowledge first alert, then acknowledge all
        val firstId = state.activeAlerts.first().id
        alertingSystem.acknowledgeAlert(firstId)
        assertEquals(1, alertingSystem.uiState.value.unacknowledgedCount)

        alertingSystem.acknowledgeAllAlerts()
        state = alertingSystem.uiState.value
        assertEquals(0, state.unacknowledgedCount)
        assertNull(state.latestBannerAlert)
        assertTrue(state.breachedEngineNumbers.isEmpty())

        alertingSystem.clearAlerts()
        assertEquals(0, alertingSystem.uiState.value.activeAlerts.size)
    }
}
