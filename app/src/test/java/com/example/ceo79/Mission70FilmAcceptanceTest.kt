package com.example.ceo79

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.media.export17.GalleryExporter
import com.example.media.export17.GalleryReopenResult
import com.example.media.export17.GallerySaveResult
import com.example.media.export17.StoragePermissionStatus
import com.example.ui.screens.ceo79.Mission70FilmAcceptanceCard
import com.example.ui.screens.ceo79.Mission70FilmAcceptanceHelper
import com.example.ui.screens.ceo79.Mission70FilmState
import com.example.ui.theme.DarkCinematicTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Mission70FilmAcceptanceTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun importVerifyAndExportReopen_matchesExactMission70Sha256_andResumesFromCheckpoint() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val state = runBlocking { Mission70FilmAcceptanceHelper.importAndVerify(ctx) }
        assertTrue("Mission 70 MP4 must pass size & SHA-256 verification", state.isReadyForPlayback)
        assertEquals(Mission70FilmAcceptanceHelper.EXPECTED_SIZE_BYTES, state.fileSizeBytes)
        assertEquals(Mission70FilmAcceptanceHelper.EXPECTED_SHA256, state.sha256Hex)
        assertEquals(4, state.subtitleCuesVerified)
        assertTrue("Bundled bilingual SRT must pass QC", state.subtitleQcPassed)

        val fakeExporter = object : GalleryExporter {
            override fun checkStoragePermissionStatus() = StoragePermissionStatus(
                sdkInt = 36,
                usesScopedMediaStore = true,
                isLegacyPermissionRequired = false,
                isGranted = true,
                statusTitle = "Scoped MediaStore Ready",
                statusDetail = "Zero permission"
            )

            override suspend fun saveMp4ToGallery(sourceMp4File: File, displayName: String) =
                GallerySaveResult.Saved(
                    contentUri = "content://media/external/video/media/7001",
                    displayName = displayName,
                    relativeLocation = "Movies/BikashAIStudio/$displayName"
                )

            override suspend fun reopenAndVerifyExportedMp4(contentUri: String, expectedSha256: String?) =
                GalleryReopenResult.Verified(
                    contentUri = contentUri,
                    byteSize = Mission70FilmAcceptanceHelper.EXPECTED_SIZE_BYTES,
                    sha256Hex = expectedSha256.orEmpty(),
                    hasFtypAndMoov = true,
                    detail = "Robolectric shadow reopen verified"
                )
        }

        val exported = runBlocking { Mission70FilmAcceptanceHelper.exportAndReopenVerify(state, fakeExporter, ctx) }
        assertTrue(exported.galleryExported)
        assertTrue(exported.galleryReopenVerified)
        assertEquals("content://media/external/video/media/7001", exported.galleryUri)

        // Simulate app restart / crash recovery
        val resumed = runBlocking { Mission70FilmAcceptanceHelper.inspectPersistedState(ctx) }
        assertTrue(resumed.isReadyForPlayback)
        assertTrue(resumed.galleryExported)
        assertTrue(resumed.galleryReopenVerified)
        assertEquals("content://media/external/video/media/7001", resumed.galleryUri)
        assertEquals(4, resumed.subtitleCuesVerified)
    }

    @Test
    fun inspectPersistedState_rejectsTamperedLocalMp4() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val target = Mission70FilmAcceptanceHelper.targetFile(ctx)
        target.writeText("tampered-not-an-mp4", Charsets.UTF_8)
        val state = runBlocking { Mission70FilmAcceptanceHelper.inspectPersistedState(ctx) }
        assertFalse("Tampered MP4 must never pass integrity check", state.isReadyForPlayback)
        assertFalse(state.shaMatched)
        assertNull(state.localFilePath)
    }

    @Test
    fun filmAcceptanceCard_rendersImportAndExportControls() {
        composeRule.setContent {
            DarkCinematicTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Mission70FilmAcceptanceCard(
                        initialState = Mission70FilmState(
                            statusMessage = "Ready to verify Mission 70 MP4"
                        ),
                        autoInspectOnLaunch = false
                    )
                }
            }
        }
        composeRule.onNodeWithTag("m70_film_acceptance_card").assertIsDisplayed()
        composeRule.onNodeWithTag("m70_import_film_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("m70_export_gallery_btn").performScrollTo().assertIsDisplayed()
    }
}
