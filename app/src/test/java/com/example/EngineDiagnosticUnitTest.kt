package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ai.providers.GenerationProviderRegistry
import com.example.data.local.CinemaAppDatabase
import com.example.diagnostic.EngineAuditStatus
import com.example.diagnostic.EngineDiagnosticManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric unit tests verifying the 20-Engine Diagnostic Report Module.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EngineDiagnosticUnitTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var providerRegistry: GenerationProviderRegistry
    private lateinit var diagnosticManager: EngineDiagnosticManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = CinemaAppDatabase.getDatabase(context)
        providerRegistry = GenerationProviderRegistry(database.providerConfigDao())
        diagnosticManager = EngineDiagnosticManager(context, database, providerRegistry)
    }

    @Test
    fun testAll20RequiredCinematicEnginesAudited() = runBlocking {
        val report = diagnosticManager.runFullDiagnostic("proj-mayaavi-01")

        assertEquals(20, report.totalEngines)
        assertEquals(20, report.engineItems.size)

        // Verify engines 1 to 20 exist in sequential order
        val engineNumbers = report.engineItems.map { it.engineNumber }
        assertEquals((1..20).toList(), engineNumbers)

        val expectedNames = listOf(
            "Supreme Director AI",
            "Story Intelligence AI",
            "Screenplay AI",
            "Dialogue AI",
            "Character DNA Engine",
            "Character Consistency AI",
            "World Building Engine",
            "Scene Generator",
            "Storyboard Engine",
            "Cinematography Engine",
            "AI Image Generator",
            "AI Video Generator",
            "Voice Generator",
            "Lip Sync Engine",
            "Music Composer",
            "Sound Design",
            "VFX Engine",
            "Continuity Engine",
            "Automatic Film Editor",
            "Cinema Rendering Engine"
        )

        val actualNames = report.engineItems.map { it.name }
        assertEquals(expectedNames, actualNames)
    }

    @Test
    fun testMissingFeaturesExplicitlyMarkedAsNotImplemented() = runBlocking {
        val report = diagnosticManager.runFullDiagnostic("proj-mayaavi-01")

        val allMissingFeatures = report.engineItems.flatMap { it.missingFeatures }
        assertTrue("Expected non-empty missing features list", allMissingFeatures.isNotEmpty())

        // Ensure every flagged missing feature clearly notes 'NOT IMPLEMENTED' or 'API NOT CONFIGURED'
        allMissingFeatures.forEach { feature ->
            val isProperlyFlagged = feature.startsWith("NOT IMPLEMENTED") || feature.startsWith("API NOT CONFIGURED")
            assertTrue("Feature '$feature' must be explicitly marked as 'NOT IMPLEMENTED' or 'API NOT CONFIGURED'", isProperlyFlagged)
        }
    }

    @Test
    fun testEngineStatusesAndHealthCalculation() = runBlocking {
        val report = diagnosticManager.runFullDiagnostic("proj-mayaavi-01")

        assertTrue(report.completeCount > 0)
        assertEquals(20, report.completeCount + report.partiallyImplementedCount + report.uiOnlyCount + report.apiNotConfiguredCount + report.notImplementedCount + report.failedTestCount)
        assertTrue("Health percent must be between 50 and 100", report.overallHealthPercent in 50..100)
    }

    @Test
    fun testSubsystemStatusesIntegrity() = runBlocking {
        val report = diagnosticManager.runFullDiagnostic("proj-mayaavi-01")

        report.engineItems.forEach { item ->
            assertFalse(item.uiStatus.isBlank())
            assertFalse(item.backendStatus.isBlank())
            assertFalse(item.apiStatus.isBlank())
            assertFalse(item.dataStorageStatus.isBlank())
            assertFalse(item.testStatus.isBlank())
            assertTrue(item.implementedFeatures.isNotEmpty())
        }
    }
}
