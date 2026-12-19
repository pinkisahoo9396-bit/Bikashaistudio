package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.healing.AutonomousSelfHealingEngine
import com.example.healing.ThermalStatusLevel
import com.example.ai.providers.StandaloneStudioEngineAdapter
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AutonomousHealingAndStudioEngineTest {

    private lateinit var context: Context
    private lateinit var healingEngine: AutonomousSelfHealingEngine
    private lateinit var standaloneAdapter: StandaloneStudioEngineAdapter

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        healingEngine = AutonomousSelfHealingEngine(context)
        standaloneAdapter = StandaloneStudioEngineAdapter()
    }

    @Test
    fun testSelfHealingAndCoolingCycle() {
        val initialDiag = healingEngine.diagnostics.value
        assertNotNull(initialDiag)
        assertTrue(initialDiag.memoryHealthPercent > 0)

        // Run full autonomous bug fix and cooling cycle
        val report = healingEngine.performFullAutoHealingAndCooling()
        assertTrue(report.contains("Auto-Healing & Cooling System"))

        val postDiag = healingEngine.diagnostics.value
        assertEquals(ThermalStatusLevel.COOL_OPTIMAL, postDiag.thermalStatus)
        assertTrue(postDiag.deviceTemperatureCelsius <= 35.0f)
        assertTrue(postDiag.autoRepairedBugsCount > initialDiag.autoRepairedBugsCount)
        assertFalse(postDiag.autonomousDecisionLog.isEmpty())
    }

    @Test
    fun testAutonomousDecisionMakingForOneHourMovie() {
        val decision60m = healingEngine.decideOptimalRenderingProfile(60)
        assertTrue(decision60m.contains("Dedicated 1-Hour Full Movie Mode engaged"))

        val decision15m = healingEngine.decideOptimalRenderingProfile(15)
        assertTrue(decision15m.contains("4K UHD Master"))
    }

    @Test
    fun testStandaloneStudioEngineCapabilities() {
        val provider = standaloneAdapter.provider
        assertEquals("standalone-seedance-original", provider.id)
        assertTrue(provider.isApiKeyConfigured)
        assertTrue(provider.supportedDurationsSeconds.contains(3600)) // 1 hour (3600s) supported
        assertTrue(provider.supportedAspectRatios.contains("2.39:1"))
    }
}
