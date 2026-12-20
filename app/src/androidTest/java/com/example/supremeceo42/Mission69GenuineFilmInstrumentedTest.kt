package com.example.supremeceo42

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.media.export17.AndroidGalleryMediaStoreExporter
import com.example.media.export17.GalleryReopenResult
import com.example.media.export17.GallerySaveResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

/**
 * Genuine on-device Android instrumentation acceptance test for Mission 69.
 * Executes ONLY on a real Android device or emulator (e.g., Firebase Test Lab Spark free quota).
 * Zero mock players, zero simulated MediaStore exporters.
 */
@RunWith(AndroidJUnit4::class)
class Mission69GenuineFilmInstrumentedTest {

    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val targetContext: Context get() = instrumentation.targetContext

    private fun extractAndVerifyAssetMp4(destName: String = Mission69GenuineFilmImporter.FILM_FILE_NAME): File {
        val outDir = File(targetContext.cacheDir, "mission69_instrumented_verify").apply { mkdirs() }
        val outFile = File(outDir, destName)
        targetContext.assets.open(Mission69GenuineFilmImporter.ASSET_RELATIVE_PATH).use { input ->
            FileOutputStream(outFile).use { output ->
                input.copyTo(output)
                output.flush()
            }
        }
        assertTrue("Extracted Mission 69 MP4 must exist", outFile.exists())
        assertEquals(
            "Mission 69 MP4 byte size must match verified source asset",
            Mission69GenuineFilmImporter.EXPECTED_SIZE_BYTES,
            outFile.length()
        )
        val actualSha = sha256Hex(outFile)
        assertEquals(
            "Mission 69 MP4 SHA-256 must match verified source asset",
            Mission69GenuineFilmImporter.EXPECTED_SHA256,
            actualSha
        )
        return outFile
    }

    private fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read < 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    @Test
    fun test01_mp4AssetExistsAndMatchesExactSizeAndSha256() {
        val mp4 = extractAndVerifyAssetMp4("m69_asset_check.mp4")
        assertTrue("Asset MP4 must be non-empty", mp4.length() > 0L)
        assertEquals(Mission69GenuineFilmImporter.EXPECTED_SIZE_BYTES, mp4.length())
        assertEquals(Mission69GenuineFilmImporter.EXPECTED_SHA256, sha256Hex(mp4))
    }

    @Test
    fun test02_exoPlayerFullPlaybackAudioControlsSeekAndCompletion() {
        val mp4 = extractAndVerifyAssetMp4("m69_playback_check.mp4")
        val readyLatch = CountDownLatch(1)
        val endedLatch = CountDownLatch(1)
        val playbackError = AtomicReference<PlaybackException?>(null)
        val playerRef = AtomicReference<ExoPlayer?>(null)
        val durationMs = AtomicLong(0L)
        val hasVideoTrack = AtomicReference(false)
        val hasAudioTrack = AtomicReference(false)
        val widthPx = AtomicLong(0L)
        val heightPx = AtomicLong(0L)

        try {
            instrumentation.runOnMainSync {
                val player = ExoPlayer.Builder(targetContext).build()
                playerRef.set(player)
                player.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_READY) {
                            durationMs.set(player.duration)
                            hasVideoTrack.set(player.videoFormat != null)
                            hasAudioTrack.set(player.audioFormat != null)
                            widthPx.set(player.videoFormat?.width?.toLong() ?: 0L)
                            heightPx.set(player.videoFormat?.height?.toLong() ?: 0L)
                            readyLatch.countDown()
                        } else if (playbackState == Player.STATE_ENDED) {
                            endedLatch.countDown()
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        playbackError.set(error)
                        readyLatch.countDown()
                        endedLatch.countDown()
                    }
                })
                player.setMediaItem(MediaItem.fromUri(Uri.fromFile(mp4)))
                player.prepare()
                player.play()
            }

            assertTrue("ExoPlayer must reach STATE_READY within 15s", readyLatch.await(15, TimeUnit.SECONDS))
            assertNull("Unexpected ExoPlayer error: ${playbackError.get()?.message}", playbackError.get())
            assertTrue("Duration must be > 20s (actual=${durationMs.get()}ms)", durationMs.get() in 20_000L..30_000L)
            assertTrue("Video track must be decoded", hasVideoTrack.get() == true)
            assertTrue("Audio track must be decoded", hasAudioTrack.get() == true)
            assertEquals("Expected 1280px width", 1280L, widthPx.get())
            assertEquals("Expected 720px height", 720L, heightPx.get())

            // Play check: allow 1.5s of real playback
            Thread.sleep(1500L)
            val posAfterPlay = AtomicLong(0L)
            instrumentation.runOnMainSync {
                posAfterPlay.set(playerRef.get()!!.currentPosition)
            }
            assertTrue("Position must advance during play (actual=${posAfterPlay.get()}ms)", posAfterPlay.get() > 250L)

            // Pause check
            val posAtPause = AtomicLong(0L)
            instrumentation.runOnMainSync {
                val p = playerRef.get()!!
                p.pause()
                posAtPause.set(p.currentPosition)
            }
            Thread.sleep(800L)
            val posWhilePaused = AtomicLong(0L)
            instrumentation.runOnMainSync {
                posWhilePaused.set(playerRef.get()!!.currentPosition)
            }
            assertTrue(
                "Position must stay stable while paused (atPause=${posAtPause.get()}, later=${posWhilePaused.get()})",
                kotlin.math.abs(posWhilePaused.get() - posAtPause.get()) < 300L
            )

            // Resume check
            instrumentation.runOnMainSync {
                playerRef.get()!!.play()
            }
            Thread.sleep(1200L)
            val posAfterResume = AtomicLong(0L)
            instrumentation.runOnMainSync {
                posAfterResume.set(playerRef.get()!!.currentPosition)
            }
            assertTrue(
                "Position must advance after resume (pause=${posAtPause.get()}, resume=${posAfterResume.get()})",
                posAfterResume.get() > posAtPause.get() + 200L
            )

            // Seek check: seek near end (~23.5s) and verify completion (STATE_ENDED)
            val seekTargetMs = (durationMs.get() - 1_000L).coerceAtLeast(1_000L)
            val posAfterSeek = AtomicLong(0L)
            instrumentation.runOnMainSync {
                val p = playerRef.get()!!
                p.seekTo(seekTargetMs)
                posAfterSeek.set(p.currentPosition)
                p.play()
            }
            assertTrue(
                "Seek must move position near target (target=${seekTargetMs}ms, actual=${posAfterSeek.get()}ms)",
                posAfterSeek.get() >= seekTargetMs - 1_500L
            )
            assertTrue("Playback must reach STATE_ENDED completion within 10s", endedLatch.await(10, TimeUnit.SECONDS))
            assertNull("Unexpected ExoPlayer completion error: ${playbackError.get()?.message}", playbackError.get())
        } finally {
            instrumentation.runOnMainSync {
                playerRef.get()?.release()
            }
        }
    }

    @Test
    fun test03_mediaStoreGalleryExportReopenAndIndependentPlayback() {
        val mp4 = extractAndVerifyAssetMp4("m69_gallery_export_check.mp4")
        val exporter = AndroidGalleryMediaStoreExporter(targetContext)
        val perm = exporter.checkStoragePermissionStatus()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            assertTrue("Android 10+ Scoped MediaStore must require zero broad permissions", perm.usesScopedMediaStore && perm.isGranted)
        }

        val uniqueName = "adya_first_dawn_m69_it_${System.currentTimeMillis()}.mp4"
        val saveResult = runBlocking {
            exporter.saveMp4ToGallery(mp4, uniqueName)
        }
        assertTrue("Expected GallerySaveResult.Saved, got $saveResult", saveResult is GallerySaveResult.Saved)
        val saved = saveResult as GallerySaveResult.Saved
        assertTrue("Exported URI must be non-blank", saved.contentUri.isNotBlank())

        // Verify exported file exists and matches SHA-256 via independent reopen
        val reopenResult = runBlocking {
            exporter.reopenAndVerifyExportedMp4(saved.contentUri, Mission69GenuineFilmImporter.EXPECTED_SHA256)
        }
        assertTrue("Expected GalleryReopenResult.Verified, got $reopenResult", reopenResult is GalleryReopenResult.Verified)
        val verified = reopenResult as GalleryReopenResult.Verified
        assertEquals(Mission69GenuineFilmImporter.EXPECTED_SIZE_BYTES, verified.byteSize)
        assertEquals(Mission69GenuineFilmImporter.EXPECTED_SHA256, verified.sha256Hex)

        // Verify MediaStore row size if content:// URI
        val exportedUri = Uri.parse(saved.contentUri)
        if (exportedUri.scheme == "content") {
            targetContext.contentResolver.query(
                exportedUri,
                arrayOf(MediaStore.Video.Media.SIZE, MediaStore.Video.Media.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                assertTrue("MediaStore entry must exist for exported video", cursor.moveToFirst())
                val reportedSize = cursor.getLong(0)
                assertEquals(
                    "MediaStore SIZE must match source MP4 byte length",
                    Mission69GenuineFilmImporter.EXPECTED_SIZE_BYTES,
                    reportedSize
                )
            } ?: error("ContentResolver query returned null for $exportedUri")
        }

        // Open exported MediaStore URI in a brand-new independent ExoPlayer instance
        val readyLatch = CountDownLatch(1)
        val playbackError = AtomicReference<PlaybackException?>(null)
        val independentPlayerRef = AtomicReference<ExoPlayer?>(null)
        val hasVideo = AtomicReference(false)
        val hasAudio = AtomicReference(false)
        try {
            instrumentation.runOnMainSync {
                val player = ExoPlayer.Builder(targetContext).build()
                independentPlayerRef.set(player)
                player.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_READY) {
                            hasVideo.set(player.videoFormat != null)
                            hasAudio.set(player.audioFormat != null)
                            readyLatch.countDown()
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        playbackError.set(error)
                        readyLatch.countDown()
                    }
                })
                player.setMediaItem(MediaItem.fromUri(exportedUri))
                player.prepare()
                player.play()
            }
            assertTrue("Independent ExoPlayer must open exported Gallery URI within 15s", readyLatch.await(15, TimeUnit.SECONDS))
            assertNull("Independent replay error: ${playbackError.get()?.message}", playbackError.get())
            assertTrue("Exported video must expose video track", hasVideo.get() == true)
            assertTrue("Exported video must expose audio track", hasAudio.get() == true)
            Thread.sleep(1000L)
            val replayPos = AtomicLong(0L)
            instrumentation.runOnMainSync {
                replayPos.set(independentPlayerRef.get()!!.currentPosition)
            }
            assertNotNull(replayPos.get())
            assertTrue("Independent replay must advance position (actual=${replayPos.get()}ms)", replayPos.get() > 150L)
        } finally {
            instrumentation.runOnMainSync {
                independentPlayerRef.get()?.release()
            }
            // Best-effort cleanup of test Gallery entry to avoid leaving junk on shared cloud devices
            runCatching {
                if (exportedUri.scheme == "content") {
                    targetContext.contentResolver.delete(exportedUri, null, null)
                }
            }
        }
    }
}
