package com.example.serialtv43

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import kotlinx.coroutines.runBlocking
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
class Phase43SerialNetworkEngineTest {

    private lateinit var database: CinemaAppDatabase
    private lateinit var ceoEngine: CeoOrchestrationEngine
    private lateinit var engine: Phase43SerialNetworkEngine

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        database = Room.inMemoryDatabaseBuilder(ctx, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        ceoEngine = CeoOrchestrationEngine(database = database)
        engine = Phase43SerialNetworkEngine(
            database = database,
            ceoEngine = ceoEngine,
            context = null
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun serialCreationAndThousandEpisodeManagementAcrossTenSeasons() = runBlocking {
        engine.ensureInitialized()

        val created = engine.createAutonomousSerial(
            title = "Bharat Ki Nayi Kahani",
            titleHindi = "भारत की नई कहानी",
            universePremise = "A village family builds an independent cinematic AI movement over 10 seasons.",
            genre = SerialGenre.ORIGINAL_ENTERTAINMENT,
            primaryLanguageCode = "hi",
            targetEpisodeCount = 1000,
            defaultEpisodeMinutes = 10
        )
        assertTrue(created.success)
        val serial = created.data!!
        assertEquals(1000, serial.targetEpisodeCount)
        assertEquals(10, serial.totalSeasonsPlanned)
        assertTrue(serial.isOriginalOrLicensed)

        // Continuity Bible & 14 languages must be initialized automatically
        val continuity = database.phase43SerialContinuityDao().getBySerialId(serial.serialId)
        assertNotNull(continuity)
        val langs = database.phase43SerialLanguageVersionDao().getForSerial(serial.serialId)
        assertEquals(14, langs.size)
        assertTrue(langs.none { it.readyForBroadcast })

        // Scale to 1,000 indexed episodes across 10 seasons cleanly
        val scaled = engine.registerThousandEpisodeArcMilestones(serial.serialId, 1000)
        assertTrue(scaled.success)
        assertEquals(1000, scaled.data)
        assertEquals(1000, database.phase43SerialEpisodeDao().countForSerial(serial.serialId))

        val ep1000 = database.phase43SerialEpisodeDao().getBySerialAndNumber(serial.serialId, 1000)
        assertNotNull(ep1000)
        assertEquals(10, ep1000!!.seasonNumber)

        // Attempting to generate Episode 1,001 is strictly blocked
        val overflow = engine.generateNextEpisodeWithContinuityCheck(
            serialId = serial.serialId,
            episodeTitle = "Episode 1001",
            proposedPlotBeat = "Extra episode beyond 1000 limit."
        )
        assertFalse(overflow.success)
    }

    @Test
    fun continuityGuardBlocksContradictionsAndAllowsValidSequels() = runBlocking {
        engine.ensureInitialized()
        val serialId = "ser43_01"

        // Contradictory plot without creative override MUST be blocked
        val blocked = engine.generateNextEpisodeWithContinuityCheck(
            serialId = serialId,
            episodeTitle = "Broken Sequel",
            proposedPlotBeat = "We contradict the timeline and erase character DNA."
        )
        assertFalse(blocked.success)
        val continuityAfterBlock = database.phase43SerialContinuityDao().getBySerialId(serialId)!!
        assertEquals(1, continuityAfterBlock.contradictionsBlockedCount)

        // Valid sequel (including shorter 6-minute episode support) succeeds and updates Continuity Bible
        val allowed = engine.generateNextEpisodeWithContinuityCheck(
            serialId = serialId,
            episodeTitle = "Episode 2: The First Breakthrough",
            proposedPlotBeat = "Lead expands the village studio while protecting family trust.",
            durationMinutes = 6
        )
        assertTrue(allowed.success)
        assertEquals(2, allowed.data!!.episodeNumber)
        assertEquals(6, allowed.data!!.durationMinutes)
        assertFalse(allowed.data!!.passesAllSevenChecks())

        val continuityAfterValid = database.phase43SerialContinuityDao().getBySerialId(serialId)!!
        assertEquals(2, continuityAfterValid.lastVerifiedEpisodeNumber)
    }

    @Test
    fun sevenPointQcAndAssetGateRejectsIncompleteEpisodesAndApprovesVerifiedOnes() = runBlocking {
        engine.ensureInitialized()
        val generated = engine.generateNextEpisodeWithContinuityCheck(
            serialId = "ser43_02",
            episodeTitle = "Episode 2: Orbit Anomaly",
            proposedPlotBeat = "Crew decodes the ancient broadcast beacon.",
            durationMinutes = 10
        )
        assertTrue(generated.success)
        val epId = generated.data!!.episodeId

        // Missing streaming asset & audio -> MUST fail QC
        val failedQc = engine.runSevenPointEpisodeVerification(
            episodeId = epId,
            videoCompleted = true,
            audioVerified = false,
            dialogueSynced = true,
            subtitlesVerified = true,
            characterConsistencyPassed = true,
            storyContinuityPassed = true,
            technicalPlaybackVerified = true,
            streamingAssetRef = null
        )
        assertFalse(failedQc.success)
        assertEquals("QC_FAILED", failedQc.data!!.broadcastStatus)
        assertFalse(failedQc.data!!.passesAllSevenChecks())

        // All 7 checks + valid asset -> BUFFER_VERIFIED
        val passedQc = engine.runSevenPointEpisodeVerification(
            episodeId = epId,
            videoCompleted = true,
            audioVerified = true,
            dialogueSynced = true,
            subtitlesVerified = true,
            characterConsistencyPassed = true,
            storyContinuityPassed = true,
            technicalPlaybackVerified = true,
            streamingAssetRef = "local://paabxstreem/verified/ser43_02/$epId.mp4"
        )
        assertTrue(passedQc.success)
        assertEquals("BUFFER_VERIFIED", passedQc.data!!.broadcastStatus)
        assertTrue(passedQc.data!!.passesAllSevenChecks())
    }

    @Test
    fun autonomousIst24HourSchedulerBuilds144UniqueSlotsWithSafeBackupFallbackAndSequentialPlayback() = runBlocking {
        engine.ensureInitialized()
        val dateIst = "2026-12-06"
        val res = engine.generateDailyIstSchedule(broadcastDateIst = dateIst, totalSlots = 144)
        assertTrue(res.success)
        val slots = res.data!!
        assertEquals(144, slots.size)

        // Verify zero duplicate slot indexes and exact IST 06:00 start
        assertEquals(144, slots.map { it.slotIndex }.toSet().size)
        assertEquals("Asia/Kolkata", slots[0].timezoneId)
        assertEquals("06:00", slots[0].startTimeIst)
        assertEquals("06:10", slots[0].endTimeIst)
        assertEquals("06:10", slots[1].startTimeIst)
        assertEquals("06:20", slots[1].endTimeIst)
        assertEquals("05:50", slots[143].startTimeIst)
        assertEquals("06:00", slots[143].endTimeIst)

        // Serial 6 (slotIndex 5) has unverified Ep #1 -> MUST automatically substitute Owner-Approved Backup Program
        val slot6 = slots[5]
        assertTrue(slot6.isBackupSubstituted)
        assertEquals("BACKUP_FALLBACK_ACTIVE", slot6.slotStatus)

        // Sequential auto-advance playback moves LIVE_NOW from slot 0 -> slot 1
        val advanced = engine.advanceToNextScheduledProgram(broadcastDateIst = dateIst)
        assertTrue(advanced.success)
        assertEquals(1, advanced.data!!.slotIndex)
        assertEquals("06:10", advanced.data!!.startTimeIst)
        assertEquals("LIVE_NOW", advanced.data!!.slotStatus)

        val updatedCtrl = database.phase43SerialNetworkControlDao().getControl()!!
        assertEquals(1, updatedCtrl.currentLiveSlotIndex)
    }

    @Test
    fun multilingualGateAndSelfRecoveryAndOwnerEmergencyStopWorkHonestyFirst() = runBlocking {
        engine.ensureInitialized()

        // Multilingual asset gate refuses readyForBroadcast=true if any check is missing
        val versionId = "ser43_01_or"
        val partialLang = engine.verifyLanguageVersion(
            versionId = versionId,
            audioVerified = true,
            subtitleVerified = true,
            videoVerified = false,
            qcPassed = true
        )
        assertFalse(partialLang.success)
        assertFalse(partialLang.data!!.readyForBroadcast)

        val fullLang = engine.verifyLanguageVersion(
            versionId = versionId,
            audioVerified = true,
            subtitleVerified = true,
            videoVerified = true,
            qcPassed = true
        )
        assertTrue(fullLang.success)
        assertTrue(fullLang.data!!.readyForBroadcast)

        // Trigger QC_FAILED on ser43_06 Ep #1, then verify Self-Recovery detects and queues retry
        val qcFail = engine.runSevenPointEpisodeVerification(
            episodeId = "ser43_06_ep_0001",
            videoCompleted = false,
            audioVerified = false,
            dialogueSynced = false,
            subtitlesVerified = false,
            characterConsistencyPassed = true,
            storyContinuityPassed = true,
            technicalPlaybackVerified = false,
            streamingAssetRef = null
        )
        assertFalse(qcFail.success)
        assertEquals("QC_FAILED", qcFail.data!!.broadcastStatus)

        val recovery = engine.inspectQueuesAndRecoverFailedEpisodes()
        assertTrue(recovery.success)
        val recoveredEp = database.phase43SerialEpisodeDao().getBySerialAndNumber("ser43_06", 1)!!
        assertEquals("RESCHEDULED", recoveredEp.broadcastStatus)
        assertEquals(1, recoveredEp.retryCount)

        // Owner Pause Publishing blocks daily scheduling
        engine.updateOwnerControls(publishingPaused = true)
        val pausedSched = engine.generateDailyIstSchedule(broadcastDateIst = "2026-12-07", totalSlots = 12)
        assertFalse(pausedSched.success)

        // Owner Emergency Stop blocks serial creation and playback advance
        engine.updateOwnerControls(publishingPaused = false, emergencyStopActive = true, monthlyExpenseLimitInr = 25000.0)
        val blockedCreate = engine.createAutonomousSerial(
            title = "Blocked Show",
            titleHindi = "रोका गया शो",
            universePremise = "Should be blocked while emergency stop is active.",
            genre = SerialGenre.FAMILY_DRAMA
        )
        assertFalse(blockedCreate.success)
        assertEquals(25000.0, database.phase43SerialNetworkControlDao().getControl()!!.monthlyExpenseLimitInr, 0.01)
    }

    @Test
    fun roomMigration27To28CreatesAllSevenTablesAndThreeUniqueIndexes() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbName = "test_mig_27_28_${System.nanoTime()}.db"
        val factory = FrameworkSQLiteOpenHelperFactory()
        val helper = factory.create(
            SupportSQLiteOpenHelper.Configuration.builder(ctx)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(27) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        // Simulate pre-v28 database
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        try {
            val db = helper.writableDatabase
            CinemaAppDatabase.MIGRATION_27_28.migrate(db)

            val expectedTables = listOf(
                "phase43_serial_shows",
                "phase43_serial_continuity",
                "phase43_serial_episodes",
                "phase43_daily_epg_slots",
                "phase43_serial_language_versions",
                "phase43_serial_network_control",
                "phase43_serial_audit_logs"
            )
            val createdTables = mutableSetOf<String>()
            db.query("SELECT name FROM sqlite_master WHERE type='table'").use { c ->
                while (c.moveToNext()) createdTables += c.getString(0)
            }
            expectedTables.forEach { table ->
                assertTrue("Missing Phase 43 table $table", table in createdTables)
            }

            val expectedIndexes = listOf(
                "index_phase43_serial_episodes_serialId_episodeNumber",
                "index_phase43_daily_epg_slots_broadcastDateIst_slotIndex",
                "index_phase43_serial_language_versions_serialId_languageCode"
            )
            val createdIndexes = mutableSetOf<String>()
            db.query("SELECT name FROM sqlite_master WHERE type='index'").use { c ->
                while (c.moveToNext()) createdIndexes += c.getString(0)
            }
            expectedIndexes.forEach { idx ->
                assertTrue("Missing Phase 43 unique index $idx", idx in createdIndexes)
            }
        } finally {
            helper.close()
            ctx.deleteDatabase(dbName)
        }
    }
}
