package com.example.media.export17

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.ui.components.export17.AudioAndBgmSyncCard
import com.example.ui.components.export17.ExportErrorLogsCard
import com.example.ui.components.export17.ExportHistoryCard
import com.example.ui.components.export17.Media3MoviePreviewPlayer
import com.example.ui.components.export17.MultiSceneMergerCard
import com.example.ui.components.export17.RenderQueueManagerCard
import com.example.ui.components.export17.ResolutionTierSelectorCard
import com.example.ui.components.export17.StoragePermissionAndGalleryCard
import com.example.ui.theme.DarkCinematicTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class SupremeExportComponentsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun resolutionSelector_switchesBetween720p_1080p_and4K() {
        var selected by mutableStateOf(ExportResolution.FHD_1080P)
        var fps by mutableStateOf(24)

        composeTestRule.setContent {
            DarkCinematicTheme {
                ResolutionTierSelectorCard(
                    selectedResolution = selected,
                    selectedFps = fps,
                    onSelectResolution = { selected = it },
                    onSelectFps = { fps = it }
                )
            }
        }

        composeTestRule.onNodeWithTag("resolution_option_720p").assertIsDisplayed().performClick()
        assertEquals(ExportResolution.HD_720P, selected)

        composeTestRule.onNodeWithTag("resolution_option_4k").assertIsDisplayed().performClick()
        assertEquals(ExportResolution.UHD_4K, selected)

        composeTestRule.onNodeWithTag("fps_option_60").performClick()
        assertEquals(60, fps)
    }

    @Test
    fun audioAndBgmSyncCard_updatesHindiDialogueAndBgmOffsets() {
        var hindiOffset = 0L
        var bgmOffset = 0L

        composeTestRule.setContent {
            DarkCinematicTheme {
                var hindi by remember {
                    mutableStateOf(
                        AudioSyncConfig(
                            trackUriOrPath = "content://audio/hindi.wav",
                            trackLabel = "Hindi_Scene1.wav",
                            languageCode = "hi-IN",
                            syncOffsetMs = 0L
                        )
                    )
                }
                var bgm by remember {
                    mutableStateOf(
                        AudioSyncConfig(
                            trackUriOrPath = "content://audio/bgm.mp3",
                            trackLabel = "Dramatic_Score.mp3",
                            languageCode = "und",
                            syncOffsetMs = 0L
                        )
                    )
                }
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    AudioAndBgmSyncCard(
                        hindiDialogue = hindi,
                        bgmSync = bgm,
                        onPickHindiDialogue = {},
                        onClearHindiDialogue = {},
                        onHindiEnabledChange = { hindi = hindi.copy(enabled = it) },
                        onHindiVolumeChange = { hindi = hindi.copy(volume = it) },
                        onHindiOffsetChange = {
                            hindiOffset = it
                            hindi = hindi.copy(syncOffsetMs = it)
                        },
                        onPickBgm = {},
                        onClearBgm = {},
                        onBgmEnabledChange = { bgm = bgm.copy(enabled = it) },
                        onBgmVolumeChange = { bgm = bgm.copy(volume = it) },
                        onBgmOffsetChange = {
                            bgmOffset = it
                            bgm = bgm.copy(syncOffsetMs = it)
                        },
                        onBgmDuckingChange = { bgm = bgm.copy(autoDucking = it) }
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Hindi Dialogue Audio (hi-IN)").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hindi_offset_+250ms").performScrollTo().performClick()
        assertEquals(250L, hindiOffset)

        composeTestRule.onNodeWithTag("bgm_offset_-250ms").performScrollTo().performClick()
        assertEquals(-250L, bgmOffset)
    }

    @Test
    fun storagePermissionCard_showsPermissionCtaWhenLegacyPermissionMissing() {
        var permissionRequested = false

        composeTestRule.setContent {
            DarkCinematicTheme {
                StoragePermissionAndGalleryCard(
                    permissionStatus = StoragePermissionStatus(
                        sdkInt = 28,
                        usesScopedMediaStore = false,
                        isLegacyPermissionRequired = true,
                        isGranted = false,
                        statusTitle = "Storage Write Permission Required",
                        statusDetail = "Grant WRITE_EXTERNAL_STORAGE to save MP4 to Gallery."
                    ),
                    autoSaveToGallery = true,
                    galleryStatusMessage = null,
                    onAutoSaveChange = {},
                    onRequestStoragePermission = { permissionRequested = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("request_storage_permission_button").assertIsDisplayed().performClick()
        assertTrue(permissionRequested)
    }

    @Test
    fun queueHistoryAndErrorLogsCards_wireCancelRetryDownloadAndPreview() {
        var cancelledId: String? = null
        var retriedId: String? = null
        var downloadedLogs = false

        val activeJob = SupremeRenderJobState(
            request = SupremeExportRequest(
                jobId = "job-active",
                projectId = "p1",
                projectTitle = "Film A",
                outputFileName = "FilmA_1080p.mp4",
                resolution = ExportResolution.FHD_1080P
            ),
            status = SupremeExportStatus.ENCODING_MP4,
            progressPercent = 48,
            stageMessage = "Encoding 1080p MP4 (48%)"
        )
        val failedJob = SupremeRenderJobState(
            request = SupremeExportRequest(
                jobId = "job-failed",
                projectId = "p1",
                projectTitle = "Film B",
                outputFileName = "FilmB_4K.mp4",
                resolution = ExportResolution.UHD_4K
            ),
            status = SupremeExportStatus.FAILED,
            errorCode = "ENCODER_UNSUPPORTED",
            errorMessage = "4K encoder unavailable on test device"
        )
        val history = listOf(
            ExportHistoryEntry(
                exportId = "hist-1",
                projectId = "p1",
                projectTitle = "Film A",
                outputFileName = "FilmA_720p.mp4",
                outputFilePath = "/tmp/FilmA_720p.mp4",
                resolutionLabel = "720p HD",
                fps = 24,
                status = "COMPLETED",
                fileSizeBytes = 2_097_152L,
                verifiedRealMp4 = true,
                durationMs = 8_000L,
                createdAtMs = System.currentTimeMillis()
            )
        )
        val logs = listOf(
            ExportErrorLogEntry(
                jobId = "job-failed",
                projectTitle = "Film B",
                resolutionLabel = "4K Ultra HD",
                stage = "ENCODING_MP4",
                errorCode = "ENCODER_UNSUPPORTED",
                message = "4K encoder unavailable on test device"
            )
        )

        composeTestRule.setContent {
            DarkCinematicTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Media3MoviePreviewPlayer(
                        mp4PathOrUri = null,
                        movieTitle = "Final Movie Preview"
                    )
                    MultiSceneMergerCard(
                        sceneClips = listOf(
                            SceneVideoClip(sceneNumber = 1, title = "Intro.mp4", sourceUriOrPath = "content://s1")
                        ),
                        projectSceneCount = 3,
                        onAddSceneClipClick = {},
                        onMoveClipUp = {},
                        onRemoveClip = {}
                    )
                    RenderQueueManagerCard(
                        queueJobs = listOf(activeJob, failedJob),
                        onCancelJob = { cancelledId = it },
                        onRetryJob = { retriedId = it },
                        onMoveJobUp = {},
                        onRemoveJob = {},
                        onPreviewJob = {},
                        onSaveToGallery = {}
                    )
                    ExportHistoryCard(
                        historyEntries = history,
                        onPreviewEntry = {},
                        onSaveEntryToGallery = {},
                        onShareEntry = {}
                    )
                    ExportErrorLogsCard(
                        errorLogs = logs,
                        onDownloadLogFile = { downloadedLogs = true },
                        onShareLogFile = {},
                        onCopyLogs = {},
                        onClearLogs = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("final_movie_preview_player_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("queue_cancel_button_job-active").performScrollTo().performClick()
        assertEquals("job-active", cancelledId)

        composeTestRule.onNodeWithTag("queue_retry_button_job-failed").performScrollTo().performClick()
        assertEquals("job-failed", retriedId)

        composeTestRule.onNodeWithTag("download_error_log_button").performScrollTo().performClick()
        assertTrue(downloadedLogs)
    }
}
