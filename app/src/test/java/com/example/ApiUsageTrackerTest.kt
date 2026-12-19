package com.example

import com.example.ai.ApiUsageTracker
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Unit tests verifying ApiUsageTracker request tracking, latency measurement,
 * cost calculation, and service/engine aggregations.
 */
class ApiUsageTrackerTest {

    private lateinit var tracker: ApiUsageTracker

    @Before
    fun setUp() {
        tracker = ApiUsageTracker.getInstance()
        tracker.resetStats()
    }

    @Test
    fun testInitialTrackerStateIsEmpty() {
        val summary = tracker.getSummary()
        assertEquals(0, summary.totalRequests)
        assertEquals(0, summary.successfulRequests)
        assertEquals(0, summary.failedRequests)
        assertEquals(0L, summary.totalLatencyMs)
        assertEquals(0.0, summary.totalCostUsd, 0.000001)
        assertTrue(tracker.getRecentLogs().isEmpty())
    }

    @Test
    fun testTrackGeminiRequestWithTokensAndCost() {
        val entry = tracker.trackRequest(
            serviceName = ApiUsageTracker.SERVICE_GEMINI,
            engineNumber = 2,
            engineName = "Story Intelligence AI",
            operation = "generateStory",
            durationMs = 240,
            isSuccess = true,
            promptTokens = 1000,
            completionTokens = 2000
        )

        assertNotNull(entry.id)
        assertEquals(240, entry.durationMs)
        assertTrue(entry.isSuccess)
        assertEquals(1000, entry.promptTokens)
        assertEquals(2000, entry.completionTokens)
        assertTrue("Estimated cost should be > 0", entry.estimatedCostUsd > 0.0)

        val summary = tracker.getSummary()
        assertEquals(1, summary.totalRequests)
        assertEquals(1, summary.successfulRequests)
        assertEquals(0, summary.failedRequests)
        assertEquals(100.0, summary.successRatePercent, 0.01)
        assertEquals(240L, summary.totalLatencyMs)
        assertEquals(240L, summary.avgLatencyMs)
        assertEquals(3000L, summary.totalPromptTokens + summary.totalCompletionTokens)

        val geminiStats = tracker.getStatsForService(ApiUsageTracker.SERVICE_GEMINI)
        assertNotNull(geminiStats)
        assertEquals(1, geminiStats?.totalRequests)
        assertEquals(1, geminiStats?.successCount)
        assertEquals(240L, geminiStats?.avgLatencyMs)

        val engine2Stats = tracker.getStatsForEngine(2)
        assertNotNull(engine2Stats)
        assertEquals(1, engine2Stats?.requestCount)
        assertEquals("SUCCESS", engine2Stats?.lastStatus)
    }

    @Test
    fun testTrackFailedRequestAndErrorRate() {
        // Track 1 success and 1 failure
        tracker.trackRequest(
            serviceName = ApiUsageTracker.SERVICE_GEMINI,
            engineNumber = 3,
            operation = "draftScreenplay",
            durationMs = 150,
            isSuccess = true
        )
        tracker.trackRequest(
            serviceName = ApiUsageTracker.SERVICE_GOOGLE_VEO,
            engineNumber = 12,
            operation = "synthesizeVideo",
            durationMs = 80,
            isSuccess = false,
            errorMessage = "API key required"
        )

        val summary = tracker.getSummary()
        assertEquals(2, summary.totalRequests)
        assertEquals(1, summary.successfulRequests)
        assertEquals(1, summary.failedRequests)
        assertEquals(50.0, summary.successRatePercent, 0.01)
        assertEquals(230L, summary.totalLatencyMs)
        assertEquals(115L, summary.avgLatencyMs)

        val veoStats = tracker.getStatsForService(ApiUsageTracker.SERVICE_GOOGLE_VEO)
        assertNotNull(veoStats)
        assertEquals(1, veoStats?.failedCount)
        assertEquals(0, veoStats?.successCount)
    }

    @Test
    fun testMeasureAndTrackSuspendingFunction() = runBlocking {
        val result = tracker.measureAndTrack(
            serviceName = ApiUsageTracker.SERVICE_GEMINI,
            engineNumber = 4,
            operation = "generateDialogue",
            promptTokens = 500,
            completionTokens = 800
        ) {
            kotlinx.coroutines.delay(50)
            "DIALOGUE_RESULT_OK"
        }

        assertTrue(result.isSuccess)
        assertEquals("DIALOGUE_RESULT_OK", result.getOrNull())

        val summary = tracker.getSummary()
        assertEquals(1, summary.totalRequests)
        assertTrue("Latency should be at least 40ms", summary.totalLatencyMs >= 40L)
    }

    @Test
    fun testCostCalculationModels() {
        val geminiCost = tracker.calculateEstimatedCost(
            serviceName = ApiUsageTracker.SERVICE_GEMINI,
            promptTokens = 1000,
            completionTokens = 1000
        )
        assertTrue(geminiCost > 0.0)

        val imageCost = tracker.calculateEstimatedCost(
            serviceName = ApiUsageTracker.SERVICE_IMAGEN
        )
        assertEquals(0.020, imageCost, 0.0001)

        val videoCost = tracker.calculateEstimatedCost(
            serviceName = ApiUsageTracker.SERVICE_GOOGLE_VEO,
            videoSeconds = 5
        )
        assertEquals(0.250, videoCost, 0.0001)

        val localRenderCost = tracker.calculateEstimatedCost(
            serviceName = ApiUsageTracker.SERVICE_MEDIACODEC
        )
        assertEquals(0.0, localRenderCost, 0.000001)
    }

    @Test
    fun testExportReportText() {
        tracker.trackRequest(
            serviceName = ApiUsageTracker.SERVICE_GEMINI,
            engineNumber = 2,
            operation = "generateStory",
            durationMs = 200,
            isSuccess = true,
            promptTokens = 1000,
            completionTokens = 2000
        )

        val report = tracker.exportReportText()
        assertNotNull(report)
        assertTrue(report.contains("API USAGE & COST TELEMETRY REPORT"))
        assertTrue(report.contains("Total Requests: 1"))
        assertTrue(report.contains("Gemini AI Logic"))
        assertTrue(report.contains("Engine 2 [Story Intelligence AI]"))
    }

    @Test
    fun testResetStats() {
        tracker.trackRequest(
            serviceName = ApiUsageTracker.SERVICE_GEMINI,
            engineNumber = 1,
            operation = "test",
            durationMs = 100,
            isSuccess = true
        )
        assertEquals(1, tracker.getSummary().totalRequests)

        tracker.resetStats()
        val summary = tracker.getSummary()
        assertEquals(0, summary.totalRequests)
        assertEquals(0.0, summary.totalCostUsd, 0.000001)
        assertTrue(tracker.getRecentLogs().isEmpty())
    }
}
