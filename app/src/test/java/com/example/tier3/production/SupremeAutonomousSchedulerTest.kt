package com.example.tier3.production

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.empire41.Phase41EmpireOsEngine
import com.example.ott40.PaAbXstreemOttEngine
import com.example.supremeceo42.Phase42SupremeAiCeoEngine
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SupremeAutonomousSchedulerTest {

    private lateinit var context: Context
    private lateinit var db: CinemaAppDatabase
    private lateinit var supremeCeoEngine: Phase42SupremeAiCeoEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(SupremeAutonomousSchedulerEngine.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        db = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val ceo33 = CeoOrchestrationEngine(database = db)
        val ott = PaAbXstreemOttEngine(database = db, ceoEngine = ceo33, context = context)
        val empire = Phase41EmpireOsEngine(database = db, ceoEngine = ceo33, ottEngine = ott, context = context)
        supremeCeoEngine = Phase42SupremeAiCeoEngine(
            database = db,
            ceoEngine = ceo33,
            ottEngine = ott,
            empireEngine = empire,
            context = context
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun test01_configureOwnerAutonomy_persistsCadence_andPreservesExternalOwnerSetupHonesty() = runTest {
        supremeCeoEngine.ensureInitialized()
        val res = supremeCeoEngine.configureAutonomousContentScheduler(
            enabled = true,
            cadenceHours = 6L,
            includePaAbXstreem = true,
            includeMissUTooX = true
        )
        assertTrue(res.success)
        val snap = requireNotNull(res.data)
        assertTrue(snap.ownerInAppAutonomyGranted)
        assertEquals(6L, snap.cadenceHours)
        assertEquals(0.0, snap.hardBudgetCapInr, 0.001)
        assertEquals(0.0, snap.actualCostInr, 0.001)
        assertEquals("IMPLEMENTED", snap.inAppGrantStatusLabel)
        assertEquals(AutonomousContentSlot.DAILY_SERIAL, snap.nextSlot)
        assertTrue(snap.externalOwnerSetupStillRequired.any { it.contains("ZeroGPU") && it.contains("OWNER_SETUP_REQUIRED") })
        assertTrue(snap.externalOwnerSetupStillRequired.any { it.contains("CDN") && it.contains("OWNER_SETUP_REQUIRED") })

        val mutxControl = db.missUTooXDao().getControl()
        assertEquals("APPROVED_AUTONOMOUS", mutxControl?.autonomyMode)
    }

    @Test
    fun test02_executeScheduledCycles_rotatesSerialWebSeriesFilmMicroDramaAndMissUTooX_atZeroCost() = runTest {
        supremeCeoEngine.ensureInitialized()
        supremeCeoEngine.configureAutonomousContentScheduler(
            enabled = true,
            cadenceHours = 12L,
            includePaAbXstreem = true,
            includeMissUTooX = true
        )

        val executedSlots = mutableListOf<AutonomousContentSlot>()
        repeat(5) {
            val run = supremeCeoEngine.runAutonomousScheduledContentNow()
            assertTrue("Cycle ${it + 1} should succeed: ${run.messageEnglish}", run.success)
            val data = requireNotNull(run.data)
            assertTrue(data.executed)
            assertEquals(0.0, data.actualCostInr, 0.001)
            assertNotNull(data.titleProduced)
            assertNotNull(data.projectId)
            executedSlots += data.slotExecuted
        }

        assertEquals(
            listOf(
                AutonomousContentSlot.DAILY_SERIAL,
                AutonomousContentSlot.WEB_SERIES,
                AutonomousContentSlot.FEATURE_FILM,
                AutonomousContentSlot.MICRO_DRAMA,
                AutonomousContentSlot.MATURE_18PLUS_SERIES
            ),
            executedSlots
        )

        // Verify isolated MISS U TOO X received the compliant 18+ series without weakening compliance
        val mutxItems = db.missUTooXDao().getAllContentItems()
        assertEquals(1, mutxItems.size)
        assertTrue(mutxItems.first().ageVerificationPassed)
        assertTrue(mutxItems.first().informedConsentPassed)
        assertTrue(mutxItems.first().copyrightVerified)
        assertTrue(mutxItems.first().moderationPassed)
        assertFalse(mutxItems.first().ownerApprovedForPublish)

        val finalSnap = supremeCeoEngine.inspectAutonomousSchedulerSnapshot()
        assertEquals(5, finalSnap.totalAutonomousRunsCompleted)
        assertEquals(AutonomousContentSlot.DAILY_SERIAL, finalSnap.nextSlot)
    }

    @Test
    fun test03_emergencyStop_immediatelyBlocksAutonomousScheduledProduction() = runTest {
        supremeCeoEngine.ensureInitialized()
        supremeCeoEngine.configureAutonomousContentScheduler(enabled = true, cadenceHours = 6L)

        // Trigger Owner Emergency Stop
        val state = requireNotNull(db.phase42SupremeCeoStateDao().getState())
        db.phase42SupremeCeoStateDao().upsert(state.copy(emergencyStopAllActive = true))

        val blockedRun = supremeCeoEngine.runAutonomousScheduledContentNow()
        assertFalse(blockedRun.success)
        val data = requireNotNull(blockedRun.data)
        assertFalse(data.executed)
        assertTrue(data.snapshot.emergencyStopBlocked)
        assertEquals("BLOCKED", data.snapshot.inAppGrantStatusLabel)
        assertEquals(0.0, data.actualCostInr, 0.001)
    }
}
