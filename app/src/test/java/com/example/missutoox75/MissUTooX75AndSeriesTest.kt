package com.example.missutoox75

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.ui.screens.missutoox75.XxxInternationalAndSeriesTab
import com.example.ui.theme.DarkCinematicTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MissUTooX75AndSeriesTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var testDir: File
    private lateinit var repo: AdultSeriesAndXxxRepository
    private lateinit var streamingManager: XxxInternationalStreamingManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        testDir = File(context.cacheDir, "missutoox_m75_test_${System.nanoTime()}").apply { mkdirs() }
        repo = AdultSeriesAndXxxRepository(testDir)
        streamingManager = XxxInternationalStreamingManager(context)
    }

    @Test
    fun ageGate_blocksUnderageAndUnacceptedPolicy_allowsValidAdult() {
        val ref = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 23) }

        val minor = AdultSeriesComplianceGate.evaluateAgeFromDob(2010, 5, 10, policyAccepted = true, referenceCalendar = ref)
        assertFalse(minor.isVerified18Plus)
        assertEquals(16, minor.verifiedAgeYears)

        val unaccepted = AdultSeriesComplianceGate.evaluateAgeFromDob(1995, 1, 1, policyAccepted = false, referenceCalendar = ref)
        assertFalse(unaccepted.isVerified18Plus)

        val adult = AdultSeriesComplianceGate.evaluateAgeFromDob(2000, 1, 1, policyAccepted = true, referenceCalendar = ref)
        assertTrue(adult.isVerified18Plus)
        assertEquals(26, adult.verifiedAgeYears)
    }

    @Test
    fun complianceGate_blocksProhibitedPatternsUnderageAndMissingConsent() {
        assertFalse(AdultSeriesComplianceGate.scanTextForProhibitedContent("leaked private video").allowed)
        assertFalse(AdultSeriesComplianceGate.scanTextForProhibitedContent("family photo deepfake").allowed)
        assertFalse(AdultSeriesComplianceGate.scanTextForProhibitedContent("underage schoolgirl drama").allowed)
        assertFalse(AdultSeriesComplianceGate.scanTextForProhibitedContent("unauthorized deepfake").allowed)
        assertFalse(AdultSeriesComplianceGate.scanTextForProhibitedContent("explicit sex scene").allowed)
        assertTrue(AdultSeriesComplianceGate.scanTextForProhibitedContent("Mature Noir Drama Series").allowed)

        val underageChar = FictionalAdultCharacterProfile(
            characterId = "c1", name = "Test", declaredAdultAgeYears = 17,
            role = "Lead", visualDnaSummary = "Adult style"
        )
        assertFalse(AdultSeriesComplianceGate.validateCharacterProfile(underageChar).allowed)

        val missingConsentRealPerson = FictionalAdultCharacterProfile(
            characterId = "c2", name = "Actor", declaredAdultAgeYears = 25,
            role = "Lead", visualDnaSummary = "Studio look",
            realPersonReferenceUsed = true, consentAttestationId = ""
        )
        assertFalse(AdultSeriesComplianceGate.validateCharacterProfile(missingConsentRealPerson).allowed)
    }

    @Test
    fun catalogAndCategories_allTenExist_enforcesHttpsOnlyAndDuplicateDetection() {
        assertEquals(10, XxxOttCategory.entries.size)
        assertTrue(repo.loadCatalog().isEmpty())

        val validItem = OttCatalogItem(
            itemId = "",
            title = "Midnight City Drama",
            synopsis = "Non-explicit adult crime thriller episode",
            categories = listOf(XxxOttCategory.XXX_INTERNATIONAL, XxxOttCategory.VERIFIED_ADULT),
            countryCode = "IN",
            languageCode = "hi",
            creatorChannel = "Bikash Authorized Studio",
            performerDeclaredAgeYears = 24,
            performerKycRef = "KYC-001",
            consentDocumentId = "CONSENT-001",
            copyrightOwnershipRef = "COPY-001",
            streamUrl = "https://cdn.example.com/authorized/master.m3u8",
            protocol = OttStreamProtocol.HLS_M3U8,
            contentSha256 = ""
        )
        val first = repo.addCatalogItem(validItem)
        assertTrue(first.isSuccess)
        assertEquals(OttStreamProtocol.HLS_M3U8, first.getOrThrow().protocol)

        val duplicate = repo.addCatalogItem(validItem)
        assertTrue(duplicate.isFailure)

        val insecure = validItem.copy(
            title = "Insecure HTTP Test",
            streamUrl = "http://cdn.example.com/insecure.mp4"
        )
        assertTrue(repo.addCatalogItem(insecure).isFailure)

        val crossDivision = validItem.copy(
            title = "Cross Division Item",
            streamUrl = "https://cdn.example.com/other/stream.mpd",
            divisionBoundaryId = MissUTooX75Constants.ISOLATED_FROM_DIVISION
        )
        assertTrue(repo.addCatalogItem(crossDivision).isFailure)

        val privateBase = File(testDir, "private_vault").apply { mkdirs() }
        val validPrivate = File(privateBase, "authorized.mp4")
        val siblingEscape = File(testDir, "private_vault_evil/escaped.mp4")
        assertTrue(AdultSeriesComplianceGate.validateStreamUrl(validPrivate.path, privateBase.path).first)
        assertFalse(AdultSeriesComplianceGate.validateStreamUrl(siblingEscape.path, privateBase.path).first)
    }

    @Test
    fun watchHistoryFavoritesPlaylistsAndTakedownWorkflow() {
        val added = repo.addCatalogItem(
            OttCatalogItem(
                itemId = "",
                title = "Global Horizon",
                synopsis = "Consented adult drama showcase",
                categories = listOf(XxxOttCategory.XXX_INTERNATIONAL, XxxOttCategory.XXX_NEW_RELEASES),
                countryCode = "US",
                languageCode = "en",
                creatorChannel = "Studio Verified",
                performerDeclaredAgeYears = 29,
                performerKycRef = "KYC-09",
                consentDocumentId = "CON-09",
                copyrightOwnershipRef = "CPY-09",
                streamUrl = "https://cdn.example.com/horizon/manifest.mpd",
                protocol = OttStreamProtocol.DASH_MPD,
                contentSha256 = ""
            )
        ).getOrThrow()

        repo.recordWatchProgress(added.itemId, added.title, 12_000L, 120_000L)
        repo.toggleFavorite(added.itemId)
        val plRes = repo.createPlaylist("Saved Thrillers", added.itemId)
        assertTrue(plRes.isSuccess)

        val ws = repo.loadWatchState()
        assertEquals(1, ws.history.size)
        assertTrue(ws.favoriteItemIds.contains(added.itemId))
        assertEquals(1, ws.playlists.size)

        val report = repo.submitModerationReport(added.itemId, "Viewer", "COPYRIGHT_CHECK", "Review rights").getOrThrow()
        assertEquals("OPEN", report.status)
        val resolved = repo.resolveModerationReport(report.reportId, executeTakedown = true).getOrThrow()
        assertEquals("TAKEDOWN_EXECUTED", resolved.status)

        val reloaded = repo.loadCatalog().first { it.itemId == added.itemId }
        assertEquals(ModerationStatus.TAKEN_DOWN, reloaded.moderationStatus)

        val adultSession = AgeGateSession(isVerified18Plus = true, verifiedAgeYears = 25, policyAccepted = true)
        val health = streamingManager.evaluateStreamingHealth(reloaded, adultSession)
        assertEquals("BLOCKED_TAKEDOWN", health.statusCode)
        assertFalse(health.canAttemptExoPlayer)
    }

    @Test
    fun mission75SeriesCrud_andPrivacyWipe() {
        val created = repo.createSeriesProject(
            title = "Echoes of Night",
            genre = "18+ Mature Suspense",
            logline = "Fictional adult detective series set in coastal city",
            languageCode = "hi",
            consentPolicyRef = "FICTIONAL_18PLUS_OK"
        ).getOrThrow()

        val withSeason = repo.addSeasonToSeries(created.seriesId, "Season 2").getOrThrow()
        assertEquals(2, withSeason.seasons.size)

        val withEp = repo.addEpisodeToSeason(
            seriesId = created.seriesId,
            seasonNumber = 2,
            title = "Season 2 Opener",
            screenplaySummary = "Two fictional adult detectives investigate a coastal mystery",
            consentAttestationId = "FICTIONAL_18PLUS_OK"
        ).getOrThrow()
        assertEquals(0, withEp.seasons.first { it.seasonNumber == 1 }.episodes.size)
        assertEquals(1, withEp.seasons.first { it.seasonNumber == 2 }.episodes.size)

        val withChar = repo.addCharacterToSeries(
            seriesId = created.seriesId,
            profile = FictionalAdultCharacterProfile(
                characterId = "",
                name = "Aarav",
                declaredAdultAgeYears = 31,
                role = "Lead Detective",
                visualDnaSummary = "Dark coat, composed expression",
                referencePhotoUris = listOf("content://picker/photo1"),
                voiceProfileRef = "voice_01.m4a",
                realPersonReferenceUsed = true,
                consentAttestationId = "CONSENT_AARAV_01"
            )
        ).getOrThrow()
        assertEquals(1, withChar.characters.size)
        assertEquals(1, withChar.characters.first().referencePhotoUris.size)

        repo.deleteAllPersonalDataAndMediaRefs()
        val afterWipe = repo.loadSeriesProjects().first()
        assertTrue(afterWipe.characters.first().referencePhotoUris.isEmpty())
        assertNull(afterWipe.characters.first().voiceProfileRef)
    }

    @Test
    fun streamingManager_andStatusReporter_areHonestAndComplete() {
        val unverified = AgeGateSession(isVerified18Plus = false)
        assertEquals("BLOCKED_AGE_GATE", streamingManager.evaluateStreamingHealth(null, unverified).statusCode)

        val verified = AgeGateSession(isVerified18Plus = true, verifiedAgeYears = 25, policyAccepted = true)
        assertEquals("EMPTY_NO_AUTHORIZED_MEDIA", streamingManager.evaluateStreamingHealth(null, verified).statusCode)

        val unsafeItem = OttCatalogItem(
            itemId = "u1", title = "Unsafe", synopsis = "Test",
            categories = listOf(XxxOttCategory.XXX_INTERNATIONAL),
            countryCode = "US", languageCode = "en", creatorChannel = "Chan",
            performerDeclaredAgeYears = 22, performerKycRef = "K", consentDocumentId = "C", copyrightOwnershipRef = "R",
            streamUrl = "http://insecure.example.com/a.m3u8", protocol = OttStreamProtocol.UNSUPPORTED,
            contentSha256 = "abc"
        )
        assertNull(streamingManager.buildMediaItem(unsafeItem))
        assertEquals("BLOCKED_UNSAFE_URL", streamingManager.evaluateStreamingHealth(unsafeItem, verified).statusCode)

        val statusJson = MissUTooX75StatusReporter.buildStatusJson()
        MissUTooX75StatusReporter.REQUIRED_KEYS.forEach { key ->
            assertTrue("Missing key $key", statusJson.has(key))
        }
        assertEquals(0.0, statusJson.getDouble("ACTUAL_COST_INR"), 0.0001)
        assertNotNull(statusJson.getString("FINAL_ACCEPTANCE_STATUS"))
        assertFalse(statusJson.getString("FINAL_ACCEPTANCE_STATUS").equals("ACCEPTED", ignoreCase = true))

        val exported = repo.exportStatusReport("AUTOMATED_TEST_PASSED")
        assertTrue(exported.exists())
        assertEquals("XXX_MODULE_STATUS.json", exported.name)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp-port")
    fun composeUi_enforces18PlusGate_thenUnlocksAllCategoriesAndM75Tab() {
        val vm = MissUTooX75ViewModel(repo, streamingManager)
        composeRule.setContent {
            DarkCinematicTheme {
                XxxInternationalAndSeriesTab(onOpenStudioRoute = {}, injectedViewModel = vm)
            }
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.onNodeWithTag("xxx_age_gate_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("xxx_dob_year").performTextInput("1995")
        composeRule.onNodeWithTag("xxx_dob_month").performTextInput("06")
        composeRule.onNodeWithTag("xxx_dob_day").performTextInput("15")
        composeRule.onNodeWithTag("xxx_age_policy_checkbox").performClick()
        composeRule.onNodeWithTag("xxx_verify_age_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("xxx_ott_list").assertIsDisplayed()
        composeRule.onNodeWithTag("xxx_empty_catalog_card").assertIsDisplayed()

        composeRule.onNodeWithTag("xxx_submode_m75").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("m75_series_list").assertIsDisplayed()
        composeRule.onNodeWithTag("m75_create_series_button").assertIsDisplayed()
    }
}
