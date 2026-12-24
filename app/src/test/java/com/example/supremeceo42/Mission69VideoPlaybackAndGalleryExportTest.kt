package com.example.supremeceo42

import android.app.Application
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CinemaAppDatabase
import com.example.media.export17.AndroidGalleryMediaStoreExporter
import com.example.media.export17.GalleryExporter
import com.example.media.export17.GalleryReopenResult
import com.example.media.export17.GallerySaveResult
import com.example.media.export17.Media3MovieComposer
import com.example.media.export17.RoomExportHistoryPersistence
import com.example.media.export17.StoragePermissionStatus
import com.example.qa57.AndroidQaExoPlayerVerifier
import com.example.qa57.Phase57HonestStatus
import com.example.ui.screens.AutonomousCompanyOsHealthCard
import com.example.ui.screens.Mission69GenuineFilmPlayerCard
import kotlinx.coroutines.runBlocking
import org.junit.After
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
import java.net.InetAddress

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Mission69VideoPlaybackAndGalleryExportTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var ctx: Application
    private lateinit var db: CinemaAppDatabase

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(ctx, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun bundledGenuineAiMp4ExistsPassesIsoBmffAndMatchesEvidenceSha256() = runBlocking {
        val importer = Mission69GenuineFilmImporter(context = ctx, database = db)
        val result = importer.importBundledGenuineFilm()
        assertTrue("Expected Verified import result, got $result", result is Mission69ImportResult.Verified)

        val verified = result as Mission69ImportResult.Verified
        assertEquals(Mission69GenuineFilmImporter.EXPECTED_SIZE_BYTES, verified.sizeBytes)
        assertEquals(Mission69GenuineFilmImporter.EXPECTED_SHA256, verified.sha256Hex)
        assertTrue(verified.file.exists())
        assertNull(
            "ISO-BMFF ftyp/moov verification must pass",
            Media3MovieComposer.verifyGeneratedMp4File(verified.file)
        )
    }

    @Test
    fun importAndRegisterPersistsMetadataInExistingRoomV40WithoutSchemaReset() = runBlocking {
        val importer = Mission69GenuineFilmImporter(context = ctx, database = db)
        val state = importer.importAndRegisterInRoom()

        assertTrue(state.isReadyForPlayback)
        assertTrue(state.sha256MatchedEvidence)
        assertTrue(state.roomRegistered)
        assertFalse("Headless JVM must never claim physical device verification", state.physicalDeviceVerified)
        assertEquals("HEADLESS_JVM_ROBOLECTRIC", state.runtimeEnvironmentLabel)

        val project = db.movieProjectDao().getProjectById(Mission69GenuineFilmImporter.FILM_PROJECT_ID)
        assertNotNull(project)
        assertEquals("Adya: First Dawn (Mission 69)", project!!.title)

        val exports = db.movieExportRecordDao().getExportsDirect(Mission69GenuineFilmImporter.FILM_PROJECT_ID)
        assertEquals(1, exports.size)
        val exp = exports.first()
        assertEquals(Mission69GenuineFilmImporter.FILM_EXPORT_ID, exp.exportId)
        assertEquals(Mission69GenuineFilmImporter.FILM_FILE_NAME, exp.outputFileName)
        assertEquals(Mission69GenuineFilmImporter.EXPECTED_SIZE_BYTES, exp.fileSizeBytes)
        assertEquals("1280x720", exp.actualResolution)
        assertEquals(24, exp.fps)
        assertTrue(exp.verifiedRealMp4)
        assertEquals("COMPLETED", exp.exportStatus)

        val asset = db.videoAssetVaultDao().getAssetById(Mission69GenuineFilmImporter.FILM_ASSET_ID)
        assertNotNull(asset)
        assertEquals("Wan-AI/Wan2.1-T2V-1.3B-Diffusers", asset!!.modelId)
        assertEquals("google-colab-free-t4", asset.providerId)
        assertEquals(Mission69GenuineFilmImporter.COLAB_RUN_ID, asset.jobId)
        assertEquals(Mission69GenuineFilmImporter.EXPECTED_SIZE_BYTES, asset.fileSizeBytes)
        assertEquals("APPROVED", asset.approvalStatus)
    }

    @Test
    fun secureRemoteHttpsValidatorBlocksInsecureSchemesAndSsrfTargets() {
        val publicResolver: (String) -> Array<InetAddress> = {
            arrayOf(InetAddress.getByName("93.184.216.34"))
        }
        val privateResolver: (String) -> Array<InetAddress> = {
            arrayOf(InetAddress.getByName("192.168.1.10"))
        }
        val loopbackResolver: (String) -> Array<InetAddress> = {
            arrayOf(InetAddress.getByName("127.0.0.1"))
        }

        assertNotNull(Mission69GenuineFilmImporter.validateSecureRemoteHttpsUrl("http://example.com/film.mp4", publicResolver))
        assertNotNull(Mission69GenuineFilmImporter.validateSecureRemoteHttpsUrl("file:///sdcard/film.mp4", publicResolver))
        assertNotNull(Mission69GenuineFilmImporter.validateSecureRemoteHttpsUrl("javascript:alert(1)", publicResolver))
        assertNotNull(Mission69GenuineFilmImporter.validateSecureRemoteHttpsUrl("https://localhost/film.mp4", loopbackResolver))
        assertNotNull(Mission69GenuineFilmImporter.validateSecureRemoteHttpsUrl("https://127.0.0.1/film.mp4", loopbackResolver))
        assertNotNull(Mission69GenuineFilmImporter.validateSecureRemoteHttpsUrl("https://internal.example/film.mp4", privateResolver))
        assertNotNull(Mission69GenuineFilmImporter.validateSecureRemoteHttpsUrl("https://user:pass@example.com/film.mp4", publicResolver))
        assertNotNull(Mission69GenuineFilmImporter.validateSecureRemoteHttpsUrl("https://metadata.google.internal/x", publicResolver))
        assertNull(
            "Valid public HTTPS URL must be allowed",
            Mission69GenuineFilmImporter.validateSecureRemoteHttpsUrl("https://example.com/adya_first_dawn.mp4", publicResolver)
        )
    }

    @Test
    fun mediaStorePermissionPolicyUsesZeroPermissionOnApi29PlusAndLegacyOnApi28() {
        val api36 = AndroidGalleryMediaStoreExporter(ctx, sdkIntProvider = { 36 }).checkStoragePermissionStatus()
        assertTrue(api36.usesScopedMediaStore)
        assertFalse(api36.isLegacyPermissionRequired)
        assertTrue(api36.isGranted)

        val api28 = AndroidGalleryMediaStoreExporter(ctx, sdkIntProvider = { 28 }).checkStoragePermissionStatus()
        assertFalse(api28.usesScopedMediaStore)
        assertTrue(api28.isLegacyPermissionRequired)
    }

    @Test
    fun galleryExportReopensVerifiesSha256AndPersistsUriInRoomV40() {
        runBlocking {
        val exportDir = File(ctx.cacheDir, "m69_gallery_harness_${System.currentTimeMillis()}").apply { mkdirs() }
        val harnessExporter = object : GalleryExporter {
            override fun checkStoragePermissionStatus(): StoragePermissionStatus = StoragePermissionStatus(
                sdkInt = 36,
                usesScopedMediaStore = true,
                isLegacyPermissionRequired = false,
                isGranted = true,
                statusTitle = "Scoped MediaStore Ready (Test Harness)",
                statusDetail = "JVM harness simulating Movies/BikashAIStudio copy + reopen."
            )

            override suspend fun saveMp4ToGallery(sourceMp4File: File, displayName: String): GallerySaveResult {
                val dest = File(exportDir, displayName)
                sourceMp4File.copyTo(dest, overwrite = true)
                return GallerySaveResult.Saved(
                    contentUri = dest.toURI().toString(),
                    displayName = displayName,
                    relativeLocation = "Movies/BikashAIStudio/$displayName"
                )
            }

            override suspend fun reopenAndVerifyExportedMp4(
                contentUri: String,
                expectedSha256: String?
            ): GalleryReopenResult {
                return AndroidGalleryMediaStoreExporter(ctx).reopenAndVerifyExportedMp4(contentUri, expectedSha256)
            }
        }

        val importer = Mission69GenuineFilmImporter(
            context = ctx,
            database = db,
            galleryExporter = harnessExporter
        )

        val imported = importer.importAndRegisterInRoom()
        assertTrue(imported.isReadyForPlayback)

        val exported = importer.exportVerifiedFilmToGallery(imported)
        assertTrue(exported.galleryExported)
        assertTrue("Reopened Gallery MP4 SHA-256 verification must pass", exported.galleryReopenVerified)
        assertEquals("Movies/BikashAIStudio/${Mission69GenuineFilmImporter.FILM_FILE_NAME}", exported.galleryRelativeLocation)

        val roomExport = db.movieExportRecordDao()
            .getExportsDirect(Mission69GenuineFilmImporter.FILM_PROJECT_ID)
            .first()
        val persistedUri = RoomExportHistoryPersistence.extractGalleryUri(roomExport.colorGradingPreset)
        assertEquals(exported.galleryUri, persistedUri)

        exportDir.deleteRecursively()
        }
    }

    @Test
    fun androidExoPlayerVerifierHonestlyReportsBlockedOnHeadlessJvm() = runBlocking {
        val importer = Mission69GenuineFilmImporter(context = ctx, database = db)
        val imported = importer.importBundledGenuineFilm() as Mission69ImportResult.Verified

        val verifier = AndroidQaExoPlayerVerifier(ctx)
        val res = verifier.verifyPlayback(imported.file, expectedMinDurationSec = 24.0)
        assertEquals(Phase57HonestStatus.BLOCKED, res.status)
        assertFalse(res.playedStartToEnd)
    }

    @Test
    @Config(qualifiers = "w800dp-h1200dp")
    fun genuineFilmPlayerCardRendersImportAndGalleryButtons() {
        var importClicked = false
        var exportClicked = false
        val readyState = Mission69GenuineFilmState(
            localFilePath = File(ctx.filesDir, "nonexistent_for_ui_smoke.mp4").absolutePath,
            fileSizeBytes = Mission69GenuineFilmImporter.EXPECTED_SIZE_BYTES,
            sha256Hex = Mission69GenuineFilmImporter.EXPECTED_SHA256,
            sha256MatchedEvidence = true,
            roomRegistered = true,
            galleryExported = false
        )

        composeRule.setContent {
            MaterialTheme {
                Mission69GenuineFilmPlayerCard(
                    filmState = readyState,
                    isBusy = false,
                    onImportBundledFilm = { importClicked = true },
                    onDownloadRemoteFilm = {},
                    onExportToGallery = { exportClicked = true },
                    onPlaybackEvent = {}
                )
            }
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("m69_genuine_film_card").assertIsDisplayed()
        composeRule.onNodeWithTag("m69_import_saf_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("m69_import_genuine_film_btn").performClick()
        composeRule.onNodeWithTag("m69_export_gallery_btn").performClick()
        assertTrue(importClicked)
        assertTrue(exportClicked)
    }

    @Test
    fun safImportVerifiesGenuineMp4RegistersInRoomAndRejectsInvalidScheme() {
        runBlocking {
            val importer = Mission69GenuineFilmImporter(context = ctx, database = db)
            // First get the real genuine MP4 bytes from bundled asset
            val bundled = importer.importBundledGenuineFilm() as Mission69ImportResult.Verified
            val safCopy = File(ctx.cacheDir, "user_downloaded_adya_first_dawn.mp4")
            bundled.file.copyTo(safCopy, overwrite = true)

            val rejected = importer.importFromContentUri(android.net.Uri.parse("http://example.com/fake.mp4"))
            assertTrue(rejected is Mission69ImportResult.Failed)

            val state = importer.importAndRegisterSafUriInRoom(android.net.Uri.fromFile(safCopy))
            assertTrue(state.isReadyForPlayback)
            assertTrue(state.sha256MatchedEvidence)
            assertEquals("SAF_USER_SELECTED_MP4", state.importSource)
            assertTrue(state.roomRegistered)
            assertFalse(state.physicalDeviceVerified)
            assertEquals(Mission69GenuineFilmImporter.EXPECTED_SHA256, state.sha256Hex)

            safCopy.delete()
        }
    }

    @Test
    fun companyOsHealthSnapshotReadsRoomV40AndKeepsDeviceLabBlocked() {
        runBlocking {
            val ceoEngine = com.example.ceo33.CeoOrchestrationEngine(database = db)
            val ottEngine = com.example.ott40.PaAbXstreemOttEngine(database = db, ceoEngine = ceoEngine, context = ctx)
            val empireEngine = com.example.empire41.Phase41EmpireOsEngine(database = db, ceoEngine = ceoEngine, ottEngine = ottEngine, context = ctx)
            val supreme = Phase42SupremeAiCeoEngine(
                database = db,
                ceoEngine = ceoEngine,
                ottEngine = ottEngine,
                empireEngine = empireEngine,
                context = ctx
            )
            val snap = supreme.inspectCompanyOsHealthSnapshot()
            assertEquals(13, snap.totalPillars)
            assertEquals(13, snap.pillars.size)
            assertEquals(40, snap.roomDatabaseVersion)
            assertEquals("ZERO_COST_CAP", snap.budgetCapMode)
            assertEquals(0.0, snap.actualCostInr, 0.001)
            assertTrue(snap.ottIsolationVerified)
            val deviceLab = snap.pillars.first { it.pillarNumber == 4 }
            assertEquals(Mission69CanonicalStatus.BLOCKED, deviceLab.status)
            val evidence = snap.pillars.first { it.pillarNumber == 13 }
            assertEquals(Mission69CanonicalStatus.LIVE_VERIFIED, evidence.status)
        }
    }

    @Test
    @Config(qualifiers = "w800dp-h1200dp")
    fun companyOsHealthCardRendersPillarsAndRefreshAction() {
        var refreshed = false
        val sampleSnapshot = AutonomousCompanyOsSnapshot(
            generatedAtIso = "2026-12-19T19:00:00Z",
            totalPillars = 2,
            pillars = listOf(
                CompanyOsPillarRow(
                    pillarId = "PILLAR_4_UNIFIED_DEVICE_LAB",
                    pillarNumber = 4,
                    titleHindi = "4. यूनिफ़ाइड डिवाइस लैब",
                    titleEnglish = "Autonomous Device Lab",
                    status = Mission69CanonicalStatus.BLOCKED,
                    metricSummary = "BLOCKED • असली फ़ोन अनुपलब्ध",
                    detailHindi = "हेडलेस कंटेनर में असली फ़ोन नहीं है।"
                ),
                CompanyOsPillarRow(
                    pillarId = "PILLAR_13_QUALITY_EVIDENCE",
                    pillarNumber = 13,
                    titleHindi = "13. ग्लोबल क्वालिटी व एविडेंस इंजन",
                    titleEnglish = "Global Quality & Evidence Engine",
                    status = Mission69CanonicalStatus.LIVE_VERIFIED,
                    metricSummary = "SHA-256 सत्यापित",
                    detailHindi = "सभी रिपोर्ट सीक्रेट-मुक्त हैं।"
                )
            ),
            roomDatabaseVersion = 40,
            budgetCapMode = "ZERO_COST_CAP",
            actualCostInr = 0.0,
            ownerPendingApprovals = 3,
            ottIsolationVerified = true,
            genuineFilmReady = true,
            summaryHindi = "टेस्ट सारांश • ₹0.00 कैप",
            summaryEnglish = "Test summary"
        )

        composeRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(
                        androidx.compose.foundation.rememberScrollState()
                    )
                ) {
                    AutonomousCompanyOsHealthCard(
                        snapshot = sampleSnapshot,
                        isBusy = false,
                        onRefresh = { refreshed = true }
                    )
                }
            }
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("company_os_health_card").assertExists()
        composeRule.onNodeWithTag("company_os_pillar_4").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("company_os_pillar_13").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("company_os_refresh_btn").performScrollTo().performClick()
        assertTrue(refreshed)
    }
}
