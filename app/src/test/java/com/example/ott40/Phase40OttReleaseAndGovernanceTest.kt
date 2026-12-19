package com.example.ott40

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.CeoOrchestrationEngine
import com.example.data.local.CinemaAppDatabase
import com.example.marketing29.MarketingPlatformId
import com.example.marketing29.MarketingRevenueEngine
import kotlinx.coroutines.flow.first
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
class Phase40OttReleaseAndGovernanceTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var ceoEngine: CeoOrchestrationEngine
    private lateinit var marketingEngine: MarketingRevenueEngine
    private lateinit var engine: PaAbXstreemOttEngine
    private var fakeNowMs: Long = 1_771_000_000_000L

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
    fun `Release Manager blocks unfinished episodes blocks copyright risk enforces SUPERVISED_AI Owner gate and allows APPROVED_AUTONOMOUS local release`() = runBlocking {
        val serial = engine.createMicroDramaOrSerial(
            title = "Echoes of Mahanadi",
            premise = "Original river mystery micro drama.",
            seriesFormat = OttContentFormat.MICRO_DRAMA,
            genre = "Mystery",
            primaryLanguageCode = "or"
        ).data!!
        val ep1 = database.phase40OttEpisodeDao().getForSeries(serial.seriesId).first()

        // 1. Unfinished / unverified episode MUST be blocked
        val blockedUnfinished = engine.evaluateAndPublishEpisode(ep1.episodeId)
        assertFalse(blockedUnfinished.success)
        assertTrue(blockedUnfinished.message.contains("Blocked", ignoreCase = true))

        // 2. Unauthorized copyright MUST be flagged BLOCKED_COPYRIGHT_RISK and still block release
        val copyrightFlag = engine.verifyContentRightsAndModeration(
            contentId = serial.seriesId,
            copyrightVerified = false,
            musicAndVoiceLicensesVerified = false,
            ownerSignedOff = false
        )
        assertFalse(copyrightFlag.success)
        assertEquals("BLOCKED_COPYRIGHT_RISK", copyrightFlag.data!!.status)

        // 3. Pass Technical QA + Verify Original Rights + Owner Sign-Off
        val qaPass = engine.markEpisodeTechnicalQaForLocalVerification(
            episodeId = ep1.episodeId,
            videoVerified = true,
            audioVerified = true,
            subtitlesVerified = true,
            qcPassed = true
        )
        assertTrue(qaPass.success)

        val rightsOk = engine.verifyContentRightsAndModeration(
            contentId = serial.seriesId,
            copyrightVerified = true,
            musicAndVoiceLicensesVerified = true,
            ownerSignedOff = true,
            ageRating = "UA_13"
        )
        assertTrue(rightsOk.success)
        assertEquals("VERIFIED_ORIGINAL", rightsOk.data!!.status)

        // 4. Default SUPERVISED_AI mode queues Owner approval instead of auto-publishing
        val supervisedAttempt = engine.evaluateAndPublishEpisode(ep1.episodeId, ownerApprovedOverride = false)
        assertFalse(supervisedAttempt.success)
        assertTrue(supervisedAttempt.requiresOwnerApproval)

        // 5. Switching to APPROVED_AUTONOMOUS permits local catalog release after QA + Rights pass
        engine.setReleaseMode(OttReleaseMode.APPROVED_AUTONOMOUS)
        val autoReleased = engine.evaluateAndPublishEpisode(ep1.episodeId, ownerApprovedOverride = false)
        assertTrue(autoReleased.success)
        assertEquals("PUBLISHED_LOCAL_CATALOG", autoReleased.data!!.productionStatus)
    }

    @Test
    fun `Owner kill switches Emergency Stop Pause Publishing and Pause Advertising immediately block OTT operations`() = runBlocking {
        val serial = engine.createMicroDramaOrSerial(
            title = "Storm of Kashi",
            premise = "Original historical drama.",
            seriesFormat = OttContentFormat.WEB_SERIES,
            genre = "Historical",
            primaryLanguageCode = "hi"
        ).data!!
        val ep1 = database.phase40OttEpisodeDao().getForSeries(serial.seriesId).first()

        // Pause Publishing blocks release evaluation
        engine.updateOwnerControlSwitches(pausePublishing = true)
        val pausedPub = engine.evaluateAndPublishEpisode(ep1.episodeId, ownerApprovedOverride = true)
        assertFalse(pausedPub.success)
        assertTrue(pausedPub.message.contains("Pause Publishing", ignoreCase = true))

        // Pause Advertising blocks marketing campaign creation
        engine.updateOwnerControlSwitches(pauseAdvertising = true)
        val pausedAds = engine.createOttMarketingCampaignDraft(
            contentTitle = serial.title,
            platform = MarketingPlatformId.YOUTUBE,
            proposedBudgetUsd = 50.0,
            campaignHook = "Trailer Launch"
        )
        assertFalse(pausedAds.success)
        assertTrue(pausedAds.message.contains("Pause Advertising", ignoreCase = true))

        // Emergency Stop halts new productions and payment requests
        engine.updateOwnerControlSwitches(emergencyStop = true)
        val blockedProd = engine.createAutonomousFeatureOrStandaloneProduction(
            title = "Halted Film",
            concept = "Should be blocked by Emergency Stop.",
            format = OttContentFormat.FEATURE_FILM,
            styleCategory = "ORIGINAL",
            genre = "Drama",
            primaryLanguageCode = "en"
        )
        assertFalse(blockedProd.success)
        assertTrue(blockedProd.message.contains("Emergency Stop", ignoreCase = true))
    }

    @Test
    fun `Privacy Recommendation Engine builds 6 shelves and user data deletion erases viewing history watchlist and local analytics`() = runBlocking {
        engine.ensureInitialized()
        val movie = engine.fetchCatalogMovies().first()

        engine.setPrivacyConsent(analyticsConsentGranted = true, personalizedRecsEnabled = true)
        engine.toggleWatchlist(movie.movieId, "MOVIE", movie.title, movie.primaryLanguageCode)
        engine.recordViewingSession(
            contentId = movie.movieId,
            contentType = "MOVIE",
            contentTitle = movie.title,
            genre = movie.genre,
            languageCode = movie.primaryLanguageCode,
            watchedSeconds = 1800,
            totalSeconds = 3600
        )

        val shelves = engine.buildRecommendationShelves(
            movies = engine.fetchCatalogMovies(),
            series = engine.fetchCatalogSeries(),
            history = database.phase40OttViewingHistoryDao().getAll(),
            gov = database.phase40OttGovernanceDao().getConfig()
        )
        assertEquals(6, shelves.size)
        assertTrue(database.phase40OttWatchlistDao().observeAll().first().isNotEmpty())
        assertTrue(database.phase40OttViewingHistoryDao().getAll().isNotEmpty())
        assertTrue(database.phase40OttAnalyticsDao().getAll().any { it.dataProvenance == "LOCAL_APP_EVENT" })

        val deleted = engine.deletePersonalRecommendationAndViewingData()
        assertTrue(deleted.success)
        assertTrue(database.phase40OttWatchlistDao().observeAll().first().isEmpty())
        assertTrue(database.phase40OttViewingHistoryDao().getAll().isEmpty())
        assertTrue(database.phase40OttAnalyticsDao().getAll().none { it.dataProvenance == "LOCAL_APP_EVENT" })
        assertFalse(database.phase40OttGovernanceDao().getConfig()!!.privacyAnalyticsConsentGranted)
    }

    @Test
    fun `Payment gateway activation requires Owner approval marketing spend over cap locks for approval and daily report is honest`() = runBlocking {
        engine.ensureInitialized()

        // 1. Payment gateway activation queues Owner approval while keeping billing disabled
        val payRes = engine.requestPaymentGatewayActivation("razorpay", "PENDING_MERCHANT_KYC")
        assertTrue(payRes.success)
        assertTrue(payRes.requiresOwnerApproval)
        assertNotNull(payRes.data)
        assertTrue(payRes.message.contains("DISABLED", ignoreCase = true))

        // 2. Marketing spend ($600) above default Owner cap ($250) locks for Owner approval
        val overCapAd = engine.createOttMarketingCampaignDraft(
            contentTitle = "Konark Horizon",
            platform = MarketingPlatformId.INSTAGRAM,
            proposedBudgetUsd = 600.0,
            campaignHook = "Global OTT Premiere Campaign"
        )
        assertTrue(overCapAd.success)
        assertTrue(overCapAd.requiresOwnerApproval)
        assertTrue(overCapAd.message.contains("Owner approval", ignoreCase = true))

        // 3. Daily OTT AI CEO business report reports INR 0.00, NOT CONNECTED external infra, and Owner name
        val reportRes = engine.generateDailyOttBusinessReport()
        assertTrue(reportRes.success)
        val reportText = reportRes.data!!
        assertTrue(reportText.contains("INR 0.00"))
        assertTrue(reportText.contains("NOT CONNECTED"))
        assertTrue(reportText.contains("Bikash Kumar Naik"))
        assertTrue(database.phase40OttAuditLogDao().getAll().isNotEmpty())
    }
}
