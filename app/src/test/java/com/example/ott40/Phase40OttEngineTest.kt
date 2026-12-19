package com.example.ott40

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.marketing29.MarketingRevenueEngine
import com.example.tier2.Tier2CloudWorkerClient
import com.example.tier2.Tier2FirestoreJobQueueRepository
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.ByteBuffer

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase40OttEngineTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var ceoEngine: CeoOrchestrationEngine
    private lateinit var marketingEngine: MarketingRevenueEngine
    private lateinit var engine: PaAbXstreemOttEngine
    private var fakeNowMs: Long = 1_770_000_000_000L

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        marketingEngine = MarketingRevenueEngine(database, clockMs = { fakeNowMs })
        ceoEngine = CeoOrchestrationEngine(
            database = database,
            marketingEngine = marketingEngine,
            firestoreSync = null,
            clockMs = { fakeNowMs }
        )
        engine = PaAbXstreemOttEngine(
            database = database,
            ceoEngine = ceoEngine,
            marketingEngine = marketingEngine,
            context = null,
            clockMs = { fakeNowMs }
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `PaAbXstreem initialization seeds 14 languages 9 honest infra layers starter catalog Asia Kolkata timezone and paused payments`() = runBlocking {
        engine.ensureInitialized()

        assertEquals(14, PaAbXstreemCatalog.INITIAL_14_LANGUAGES.size)
        assertEquals(17, PaAbXstreemCatalog.COORDINATED_17_PRODUCTION_DEPARTMENTS.size)
        assertEquals(10, OttContentFormat.entries.size)
        assertEquals(8, OttMonetizationModel.entries.size)

        val infra = engine.fetchStreamingInfrastructureStatus()
        assertTrue("Expected >= 8 streaming infrastructure layers", infra.size >= 8)
        assertTrue(infra.any { it.readinessStatus == "LOCAL_MEDIA3_READY" && !it.externalConfigRequired })
        val externalLayers = infra.filter { it.readinessStatus != "LOCAL_MEDIA3_READY" }
        assertTrue(externalLayers.size >= 8)
        assertTrue(
            "Every external infra layer must honestly declare externalConfigRequired and EXTERNAL_UNCONFIGURED health",
            externalLayers.all { it.externalConfigRequired && it.healthStatus == "EXTERNAL_UNCONFIGURED" }
        )

        val movies = engine.fetchCatalogMovies()
        val series = engine.fetchCatalogSeries()
        val calendar = engine.fetchReleaseCalendar()
        assertTrue(movies.isNotEmpty())
        assertTrue(series.isNotEmpty())
        assertTrue(calendar.isNotEmpty())

        val gov = database.phase40OttGovernanceDao().getConfig()
        assertNotNull(gov)
        assertEquals("Asia/Kolkata", gov!!.defaultTimezone)
        assertEquals(OttReleaseMode.SUPERVISED_AI.code, gov.releaseMode)
        assertTrue(gov.paymentsPaused)
        assertFalse(gov.emergencyStopActive)
    }

    @Test
    fun `Autonomous Feature Film creation links to BIKASH AI CEO Film Premiere Calendar and blocks Stage 7 without verified assets and rights`() = runBlocking {
        val created = engine.createAutonomousFeatureOrStandaloneProduction(
            title = "Kalinga Odyssey",
            concept = "An original futuristic coastal epic created inside Bikash AI Studio for PaAbXstreem.",
            format = OttContentFormat.FEATURE_FILM,
            styleCategory = "BOLLYWOOD",
            genre = "Sci-Fi Action",
            primaryLanguageCode = "hi",
            durationMinutes = 140
        )
        assertTrue(created.success)
        val movie = created.data!!
        assertNotNull(movie.linkedProductionId)
        assertEquals(1, movie.premiereStageIndex)
        assertFalse(movie.liveStreamAvailable)

        val filmCal = database.phase40OttReleaseCalendarDao().getById("cal_film_${movie.movieId}")
        assertNotNull(filmCal)
        assertEquals("FILM_PREMIERE_CALENDAR", filmCal!!.calendarType)
        assertEquals("Asia/Kolkata", filmCal.timezoneId)

        // Advance stages 2 -> 6 (Announcement through Premiere Countdown)
        for (expectedStage in 2..6) {
            val adv = engine.advanceFilmPremiereStage(movie.movieId)
            assertTrue("Expected stage $expectedStage to succeed", adv.success)
            assertEquals(expectedStage, adv.data!!.premiereStageIndex)
        }

        // Stage 7 (Global Premiere) MUST be strictly blocked without verified video master, audio sync, and rights sign-off
        val blockedPremiere = engine.advanceFilmPremiereStage(movie.movieId)
        assertFalse(blockedPremiere.success)
        assertTrue(blockedPremiere.requiresOwnerApproval)
        assertEquals(6, blockedPremiere.data!!.premiereStageIndex)
        assertTrue(blockedPremiere.message.contains("Blocked", ignoreCase = true))
    }

    @Test
    fun `Micro Drama 10m default and Daily Serial Asia Kolkata reschedule propagate holiday delay and emergency updates to episodes`() = runBlocking {
        val microRes = engine.createMicroDramaOrSerial(
            title = "Neon Rickshaw 10",
            premise = "Fast-paced 10-minute thriller micro drama.",
            seriesFormat = OttContentFormat.MICRO_DRAMA,
            genre = "Thriller",
            primaryLanguageCode = "hi"
        )
        assertTrue(microRes.success)
        assertEquals(10, microRes.data!!.defaultEpisodeMinutes)
        assertEquals("Asia/Kolkata", microRes.data!!.releaseTimezone)

        val serialRes = engine.createMicroDramaOrSerial(
            title = "Surya Gharana",
            premise = "Original family saga daily serial.",
            seriesFormat = OttContentFormat.DAILY_SERIAL,
            genre = "Family Drama",
            primaryLanguageCode = "or",
            episodeDurationMinutes = 22,
            plannedEpisodesCount = 60,
            dailyReleaseTimeLocal = "20:30",
            releaseTimezone = "Asia/Kolkata"
        )
        assertTrue(serialRes.success)
        val serial = serialRes.data!!
        val episodes = database.phase40OttEpisodeDao().getForSeries(serial.seriesId)
        assertEquals(3, episodes.size)
        assertTrue(episodes.all { it.characterConsistencyAnchor.contains("LOCKED") && it.cliffhangerHook.isNotBlank() })

        val ep1 = episodes.first()
        val calId = "cal_${ep1.episodeId}"
        val originalEpoch = ep1.scheduledReleaseEpochMs

        val rescheduled = engine.rescheduleCalendarItem(
            calendarId = calId,
            newTimeLocal = "21:15",
            newTimezone = "Asia/Kolkata",
            delayDays = 2,
            holidayAdjusted = true,
            emergencyReschedule = true,
            reason = "Diwali Holiday Special Emergency Shift"
        )
        assertTrue(rescheduled.success)
        assertEquals("EMERGENCY_RESCHEDULED", rescheduled.data!!.status)
        assertTrue(rescheduled.data!!.holidayAdjusted)

        val updatedEp1 = database.phase40OttEpisodeDao().getById(ep1.episodeId)!!
        assertEquals("DELAYED", updatedEp1.productionStatus)
        assertEquals(originalEpoch + 2L * 86_400_000L, updatedEp1.scheduledReleaseEpochMs)
        assertEquals("Diwali Holiday Special Emergency Shift", updatedEp1.delayReason)
    }

    @Test
    fun `Global Multi-Language Engine supports custom modular language adapter and strictly refuses completion without verified assets and QC`() = runBlocking {
        engine.ensureInitialized()
        val firstMovie = engine.fetchCatalogMovies().first()
        val initialLangs = database.phase40OttLanguageVersionDao().getForContent(firstMovie.movieId)
        assertEquals(14, initialLangs.size)

        val adapterRes = engine.registerCustomLanguageAdapter(
            code = "de",
            name = "German",
            nativeLabel = "Deutsch",
            defaultRegionsCsv = "DE,AT,CH",
            attachToContentId = firstMovie.movieId
        )
        assertTrue(adapterRes.success)
        val afterAdapter = database.phase40OttLanguageVersionDao().getForContent(firstMovie.movieId)
        assertEquals(15, afterAdapter.size)
        val deVersion = afterAdapter.first { it.languageCode == "de" }

        // Missing audio & subtitles MUST fail and stay PENDING_ASSETS even if qcPassed=true
        val missingAssets = engine.updateLanguageVersionVerification(
            langVersionId = deVersion.langVersionId,
            audioAssetExists = false,
            subtitleAssetExists = false,
            qcPassed = true
        )
        assertFalse(missingAssets.success)
        assertEquals("PENDING_ASSETS", missingAssets.data!!.completionStatus)

        // Subtitles exist + QC failed MUST stay PENDING_ASSETS
        val failedQc = engine.updateLanguageVersionVerification(
            langVersionId = deVersion.langVersionId,
            audioAssetExists = true,
            subtitleAssetExists = true,
            qcPassed = false
        )
        assertFalse(failedQc.success)
        assertEquals("PENDING_ASSETS", failedQc.data!!.completionStatus)

        // Real audio + real subtitles + QC passed -> COMPLETED_VERIFIED
        val verified = engine.updateLanguageVersionVerification(
            langVersionId = deVersion.langVersionId,
            audioAssetExists = true,
            subtitleAssetExists = true,
            qcPassed = true,
            lipSyncVerified = true
        )
        assertTrue(verified.success)
        assertEquals("COMPLETED_VERIFIED", verified.data!!.completionStatus)
        assertEquals("VERIFIED", verified.data!!.lipSyncStatus)
    }

    @Test
    fun `Room MIGRATION_24_25 creates all 15 Phase 40 OTT tables non-destructively while preserving v24 data`() {
        val dbName = "phase40_migration_test.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(24) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS phase39_sentinel (id INTEGER PRIMARY KEY, marker TEXT NOT NULL)")
                        db.execSQL("INSERT INTO phase39_sentinel (id, marker) VALUES (1, 'preserved_v24')")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val rawDb = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_24_25.migrate(rawDb)

        val expectedTables = listOf(
            "phase40_ott_movies",
            "phase40_ott_series",
            "phase40_ott_seasons",
            "phase40_ott_episodes",
            "phase40_ott_languages",
            "phase40_ott_release_calendar",
            "phase40_ott_subscriptions",
            "phase40_ott_watchlists",
            "phase40_ott_viewing_history",
            "phase40_ott_streaming_assets",
            "phase40_ott_content_rights",
            "phase40_ott_moderation_records",
            "phase40_ott_analytics",
            "phase40_ott_governance_state",
            "phase40_ott_audit_logs"
        )
        for (table in expectedTables) {
            rawDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'").use { cursor ->
                assertTrue("Expected table $table after MIGRATION_24_25", cursor.moveToFirst())
            }
        }
        rawDb.query("SELECT marker FROM phase39_sentinel WHERE id = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("preserved_v24", cursor.getString(0))
        }
        rawDb.close()
        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `packageStreamingManifestViaBackend enforces rights, mints playback token, and keeps CDN and DRM honestly unconfigured`() = runBlocking<Unit> {
        engine.ensureInitialized()
        val movie = database.phase40OttMovieDao().getAll().first()

        // Create a valid minimal ISO-BMFF MP4 (ftyp + moov >= 512 bytes) on disk and link it via GeneratedAssetDao
        val mp4File = File(context.filesDir, "ott_test_master_${System.nanoTime()}.mp4")
        val buf = ByteBuffer.allocate(600)
        buf.putInt(24)
        buf.put("ftypisom".toByteArray())
        buf.position(24)
        buf.putInt(576)
        buf.put("moov".toByteArray())
        mp4File.writeBytes(buf.array())

        try {
            val repo = Tier2FirestoreJobQueueRepository(context)
            repo.saveWorkerEndpoint("")
            repo.saveBearerToken("")
            val unconfiguredClient = Tier2CloudWorkerClient(context, repo)

            // 1. Must block when copyright/rights are unverified
            val rightsBlocked = engine.packageStreamingManifestViaBackend(movie.movieId, unconfiguredClient)
            assertFalse(rightsBlocked.success)
            assertEquals("BLOCKED_RIGHTS_UNVERIFIED", rightsBlocked.data?.honestStatus)

            // Verify rights & link production asset
            val linkedProdId = "proj_ott_pkg_01"
            database.phase40OttMovieDao().upsert(movie.copy(linkedProductionId = linkedProdId, rightsVerified = true))
            engine.verifyContentRightsAndModeration(movie.movieId, true, true, true, "UA_13")
            database.generatedAssetDao().insertAsset(
                com.example.data.local.GeneratedAssetEntity(
                    assetId = "asset_ott_mp4_01",
                    projectId = linkedProdId,
                    sceneId = null,
                    sceneNumber = null,
                    shotNumber = null,
                    title = "OTT Master MP4",
                    mediaType = "FINAL_MOVIE_MP4",
                    assetUri = mp4File.absolutePath,
                    thumbnailUri = null,
                    providerName = "Media3MovieComposer",
                    prompt = "OTT Master",
                    aspectRatio = "16:9",
                    resolution = "1280x720",
                    durationSeconds = 4,
                    createdAt = fakeNowMs,
                    isApproved = true,
                    fileSizeBytes = mp4File.length()
                )
            )

            // 2. With rights verified + unconfigured worker -> OWNER_SETUP_REQUIRED
            val setupRequired = engine.packageStreamingManifestViaBackend(movie.movieId, unconfiguredClient)
            assertFalse(setupRequired.success)
            assertEquals("OWNER_SETUP_REQUIRED", setupRequired.data?.honestStatus)

            // 3. Configure HTTPS endpoint + bearer token with local OkHttp interceptor
            repo.saveWorkerEndpoint("https://bikash-tier2.hf.space")
            repo.saveBearerToken("bikash_tier2_ott_token_secret_001")
            val okHttp = OkHttpClient.Builder()
                .addInterceptor { chain ->
                    val req = chain.request()
                    val jsonBody = when (req.url.encodedPath) {
                        "/v1/ott/package-hls" -> JSONObject()
                            .put("content_id", movie.movieId)
                            .put("packaged", true)
                            .put("hls_manifest_url", "/v1/ott/manifests/${movie.movieId}/stream.m3u8")
                            .put("dash_manifest_url", "/v1/ott/manifests/${movie.movieId}/manifest.mpd")
                            .put("honest_status", "HLS_DASH_PACKAGED")
                            .put("message", "Packaged verified MP4 into real HLS + DASH manifests.")
                            .toString()
                        "/v1/ott/playback-token" -> JSONObject()
                            .put("content_id", movie.movieId)
                            .put("user_id", "owner_bikash")
                            .put("expires_at", 1_900_000_000L)
                            .put("playback_token", "payload.sig123")
                            .put("honest_status", "TOKEN_ISSUED")
                            .put("message", "Issued HMAC-SHA256 OTT playback token valid for 3600s.")
                            .toString()
                        else -> "{}"
                    }
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(jsonBody.toResponseBody("application/json".toMediaType()))
                        .build()
                }
                .build()
            val liveClient = Tier2CloudWorkerClient(context, repo, okHttp)
            val packaged = engine.packageStreamingManifestViaBackend(movie.movieId, liveClient)
            assertTrue(packaged.success)
            assertEquals("payload.sig123", packaged.data?.playbackToken)

            val layers = database.phase40OttStreamingAssetDao().getAll().associateBy { it.componentLayer }
            assertEquals("BACKEND_HLS_PACKAGED", layers["ABR_HLS_DASH"]?.readinessStatus)
            assertEquals("BACKEND_TOKEN_ISSUED", layers["PLAYBACK_AUTH"]?.readinessStatus)
            assertEquals("EXTERNAL_UNCONFIGURED", layers["CDN_DELIVERY"]?.healthStatus)
            assertEquals("EXTERNAL_UNCONFIGURED", layers["DRM_WIDEVINE"]?.healthStatus)
            assertNull(layers["NON_EXISTENT"])
            repo.saveWorkerEndpoint("")
            repo.saveBearerToken("")
        } finally {
            mp4File.delete()
        }
    }
}
