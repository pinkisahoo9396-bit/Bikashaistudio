package com.example.ai.security

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.engines.EngineState
import com.example.engines.ProjectFactory
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit & Robolectric test suite for ApiKeySentinelVideoEngine
 * Verifies API key sentinel audits, zero-leak masking, auto-detection, and ProjectFactory contract.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ApiKeySentinelVideoEngineTest {

    private lateinit var context: Application
    private lateinit var sentinelEngine: ApiKeySentinelVideoEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        sentinelEngine = ApiKeySentinelVideoEngine(context, null)
    }

    @Test
    fun testImplementsProjectFactoryInterface() {
        assertTrue("ApiKeySentinelVideoEngine must implement ProjectFactory", sentinelEngine is ProjectFactory)
        assertEquals("Initial state should be IDLE", EngineState.IDLE, sentinelEngine.getStatus())
    }

    @Test
    fun testEngineInitializationLifecycle() {
        sentinelEngine.initializeEngine()
        assertEquals("State should be IDLE after initialization completes", EngineState.IDLE, sentinelEngine.getStatus())
        assertNotNull("Initial security report should be populated", sentinelEngine.securityReportFlow.value)
    }

    @Test
    fun testAuditKeySecurityProducesZeroLeakReport() = runBlocking {
        val report = sentinelEngine.auditKeySecurity()

        assertNotNull("Report must not be null", report)
        assertEquals("Security score should be 100/100", 100, report.securityScore)
        assertEquals("Zero leaked keys must be detected", 0, report.leakedKeysDetected)
        assertTrue("Overall status should indicate protection", report.overallStatus.contains("PROTECTED"))
        assertTrue("Encryption standard must mention Keystore", report.encryptionStandard.contains("Keystore"))

        // Check autonomous engine presence
        val autonomousRecord = report.keys.find { it.isAutonomous }
        assertNotNull("Native autonomous diffusion engine must be registered", autonomousRecord)
        assertEquals("standalone-seedance-original", autonomousRecord?.providerId)
        assertTrue("Autonomous key must be marked secure", autonomousRecord?.isSecure == true)
    }

    @Test
    fun testAutoDetectBestVideoProviderAutonomousFallback() = runBlocking {
        val detected = sentinelEngine.autoDetectBestVideoProvider()

        assertNotNull("Detected provider must not be null", detected)
        assertTrue("Should fallback to autonomous on-device diffusion when no external keys", detected.isAutonomousFallback)
        assertTrue("Provider name must be Seedance or Cinema Diffusion", detected.providerName.contains("Seedance"))
        assertEquals("100% Free Forever (Built-in Studio Diffusion)", detected.pricingDetail)
    }

    @Test
    fun testKeyMaskingEntropySecurity() {
        val longKey = "sk-proj-1234567890abcdef1234567890abcdef"
        val masked = sentinelEngine.maskKey(longKey)

        assertFalse("Masked key must NOT contain plaintext body", masked.contains("1234567890"))
        assertTrue("Masked key must contain high entropy masking asterisks", masked.contains("••••••••"))
        assertTrue("Masked key should preserve brief prefix for debugging", masked.startsWith("sk-"))

        val emptyMasked = sentinelEngine.maskKey("")
        assertEquals("NOT_CONFIGURED", emptyMasked)
    }

    @Test
    fun testProjectFactoryExecuteTaskAuditAndDetection() {
        sentinelEngine.initializeEngine()

        val auditTaskResult = sentinelEngine.executeTask("audit_security")
        assertEquals("Audit task must return COMPLETED", EngineState.COMPLETED, auditTaskResult)
        assertTrue("Execution log should confirm audit completion", sentinelEngine.executionLogs.any { it.contains("Key Security Audit Complete") })

        val detectTaskResult = sentinelEngine.executeTask("auto_detect_provider")
        assertEquals("Detect task must return COMPLETED", EngineState.COMPLETED, detectTaskResult)
        assertTrue("Execution log should state detected engine", sentinelEngine.executionLogs.any { it.contains("Auto-Detected Best Video Engine") })

        val scheduleTaskResult = sentinelEngine.executeTask("direct_generate:Cyberpunk Mumbai Chase")
        assertEquals("Schedule task must return COMPLETED", EngineState.COMPLETED, scheduleTaskResult)
        assertTrue("Execution log should confirm scheduled direct generation", sentinelEngine.executionLogs.any { it.contains("Direct Video Generation Scheduled") })

        assertEquals("Engine status after tasks should be COMPLETED", EngineState.COMPLETED, sentinelEngine.getStatus())
    }

    @Test
    fun testGenerateDirectVideoRejectsBlankPrompt() = runBlocking {
        val result = sentinelEngine.generateDirectVideo(
            prompt = "   ",
            visualStyle = "Noir",
            durationSeconds = 5,
            aspectRatio = "9:16"
        )
        assertTrue("Blank prompt must fail fast", result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        assertFalse("Engine must not remain generating after blank prompt", sentinelEngine.isGenerating.value)
    }
}
