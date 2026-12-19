package com.example.media.export17

import android.app.Application
import android.os.Build
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CinemaAppDatabase
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

/**
 * PHASE 17.1 – EXPORT ENGINE VALIDATION SUITE (JVM / Robolectric)
 *
 * Validates MP4 ISO-BMFF container integrity checks, 720p/1080p/4K presets,
 * real PCM Hindi dialogue & BGM audio synchronization (including >170ms positive offsets),
 * Room export history persistence + project isolation + gallery URI restoration,
 * Scoped Storage vs legacy API 28 storage permissions, and honest failure handling.
 */
@OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SupremeExportValidationTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var app: Application
    private lateinit var db: CinemaAppDatabase
    private lateinit var outputDir: File
    private val managers = mutableListOf<SupremeExportQueueManager>()

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(app, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        outputDir = tempFolder.newFolder("phase17_1_validation")
    }

    @After
    fun tearDown() {
        managers.forEach { it.shutdown() }
        managers.clear()
        db.close()
    }

    private fun buildIsoBmffMp4(includeMoov: Boolean): ByteArray {
        val ftyp = byteArrayOf(
            0x00, 0x00, 0x00, 0x18,
            'f'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(), 'p'.code.toByte(),
            'm'.code.toByte(), 'p'.code.toByte(), '4'.code.toByte(), '2'.code.toByte(),
            0x00, 0x00, 0x00, 0x00,
            'm'.code.toByte(), 'p'.code.toByte(), '4'.code.toByte(), '2'.code.toByte(),
            'i'.code.toByte(), 's'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte()
        )
        val mdat = byteArrayOf(
            0x00, 0x00, 0x00, 0x10,
            'm'.code.toByte(), 'd'.code.toByte(), 'a'.code.toByte(), 't'.code.toByte(),
            0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07, 0x08
        )
        val moov = byteArrayOf(
            0x00, 0x00, 0x00, 0x10,
            'm'.code.toByte(), 'o'.code.toByte(), 'o'.code.toByte(), 'v'.code.toByte(),
            0x00, 0x00, 0x00, 0x08,
            'm'.code.toByte(), 'v'.code.toByte(), 'h'.code.toByte(), 'd'.code.toByte()
        )
        return if (includeMoov) ftyp + mdat + moov else ftyp + mdat
    }

    @Test
    fun mp4IntegrityCheck_rejectsTruncatedFtypWithoutMoov_andAcceptsFinalizedContainer() {
        val truncatedMp4 = File(outputDir, "truncated_no_moov.mp4").apply {
            writeBytes(buildIsoBmffMp4(includeMoov = false))
        }
        val err = Media3MovieComposer.verifyGeneratedMp4File(truncatedMp4)
        assertNotNull("Truncated MP4 without moov must be rejected", err)
        assertTrue(err!!.contains("moov"))

        val validMp4 = File(outputDir, "valid_finalized.mp4").apply {
            writeBytes(buildIsoBmffMp4(includeMoov = true))
        }
        assertNull("Valid ftyp+mdat+moov container should pass", Media3MovieComposer.verifyGeneratedMp4File(validMp4))
    }

    @Test
    fun audioSyncProcessor_positive500msOffsetEmitsContinuousLeadingSilenceBeforeHindiSpeech() {
        // 48kHz stereo 16-bit PCM -> 192,000 bytes/sec -> +500ms = 96,000 bytes of leading silence
        // (exceeds 32,768 chunk size to prove zero silence-interleaving bug!)
        val processor = SyncedGainAudioProcessor(gain = 1.0f, syncOffsetMs = 500L)
        val format = AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT)
        processor.configure(format)
        processor.flush()

        val sampleCount = 200
        val speechInput = ByteBuffer.allocate(sampleCount * 2).order(ByteOrder.nativeOrder())
        repeat(sampleCount) { speechInput.putShort(12_000) }
        speechInput.flip()

        val collected = ByteArrayOutputStream()
        var guard = 0
        while (speechInput.hasRemaining() && guard < 16) {
            processor.queueInput(speechInput)
            val out = processor.getOutput()
            val bytes = ByteArray(out.remaining())
            out.get(bytes)
            collected.write(bytes)
            guard++
        }

        val allBytes = collected.toByteArray()
        val expectedSilenceBytes = 96_000
        val expectedTotalBytes = expectedSilenceBytes + sampleCount * 2
        assertEquals(expectedTotalBytes, allBytes.size)

        // First 96,000 bytes MUST be pure silence (0x00)
        for (i in 0 until expectedSilenceBytes) {
            assertEquals("Expected silence at byte $i", 0.toByte(), allBytes[i])
        }
        // Remaining bytes MUST be continuous uncorrupted speech samples (12,000)
        val speechBuf = ByteBuffer.wrap(allBytes, expectedSilenceBytes, sampleCount * 2)
            .order(ByteOrder.nativeOrder())
        repeat(sampleCount) { idx ->
            assertEquals("Expected intact speech sample at index $idx", 12_000.toShort(), speechBuf.short)
        }
    }

    @Test
    fun audioSyncProcessor_negativeOffsetTrimsLeadingFrames_andAppliesBgmDuckingGain() {
        // 10kHz mono 16-bit PCM -> 20,000 bytes/sec -> -100ms = skip 1,000 frames (2,000 bytes)
        val bgmGain = SyncedGainAudioProcessor.computeEffectiveBgmGain(
            AudioSyncConfig(volume = 0.8f, autoDucking = true, enabled = true),
            hasHindiDialogue = true
        )
        val processor = SyncedGainAudioProcessor(gain = bgmGain, syncOffsetMs = -100L)
        processor.configure(AudioProcessor.AudioFormat(10_000, 1, C.ENCODING_PCM_16BIT))
        processor.flush()

        // Feed 1,200 mono samples (2,400 bytes) -> first 1,000 skipped, last 200 scaled by bgmGain (0.36)
        val input = ByteBuffer.allocate(1_200 * 2).order(ByteOrder.nativeOrder())
        repeat(1_200) { input.putShort(10_000) }
        input.flip()

        processor.queueInput(input)
        val out = processor.getOutput()
        assertEquals(200 * 2, out.remaining())
        val firstSample = out.short.toInt()
        assertEquals((10_000 * bgmGain).roundToInt(), firstSample)
    }

    @Test
    fun media3MovieComposer_honestlyFailsWhenSceneVideoClipsDoNotExist() = runBlocking {
        val composer = Media3MovieComposer(context = app, database = null)
        val result = composer.executeExport(
            request = SupremeExportRequest(
                projectId = "p-missing",
                projectTitle = "Missing Clips Test",
                outputFileName = "missing_clips.mp4",
                resolution = ExportResolution.FHD_1080P,
                sceneClips = listOf(
                    SceneVideoClip(
                        sceneNumber = 1,
                        title = "Nonexistent Scene",
                        sourceUriOrPath = File(outputDir, "does_not_exist.mp4").absolutePath
                    )
                )
            ),
            outputDirectory = outputDir,
            onProgress = {}
        )
        assertTrue(result is CompositionExecutionResult.Failure)
        assertEquals("SCENE_CLIP_UNREACHABLE", (result as CompositionExecutionResult.Failure).errorCode)
    }

    @Test
    fun roomExportHistoryPersistence_persistsGalleryUriAndEnforcesProjectIsolationAcrossRestart() = runBlocking {
        val persistence = RoomExportHistoryPersistence(db.movieExportRecordDao())
        val validMp4 = File(outputDir, "persisted_1080p.mp4").apply {
            writeBytes(buildIsoBmffMp4(includeMoov = true))
        }

        val executor = object : MovieCompositionExecutor {
            override suspend fun executeExport(
                request: SupremeExportRequest,
                outputDirectory: File,
                onProgress: (CompositionProgressUpdate) -> Unit
            ): CompositionExecutionResult = CompositionExecutionResult.Success(
                outputFile = validMp4,
                fileSizeBytes = validMp4.length(),
                durationMs = 9_000L,
                engineUsed = "Media3 Transformer (1080p)"
            )
        }

        val galleryExporter = object : GalleryExporter {
            override fun checkStoragePermissionStatus() = StoragePermissionStatus(
                sdkInt = 34,
                usesScopedMediaStore = true,
                isLegacyPermissionRequired = false,
                isGranted = true,
                statusTitle = "Scoped MediaStore Ready",
                statusDetail = "API 34"
            )

            override suspend fun saveMp4ToGallery(sourceMp4File: File, displayName: String) =
                GallerySaveResult.Saved(
                    contentUri = "content://media/external/video/media/777",
                    displayName = displayName,
                    relativeLocation = "Movies/BikashAIStudio/$displayName"
                )
        }

        val manager1 = SupremeExportQueueManager(
            compositionExecutor = executor,
            galleryExporter = galleryExporter,
            outputDirectoryProvider = { outputDir },
            historyPersistence = persistence,
            mp4Validator = { Media3MovieComposer.verifyGeneratedMp4File(it) }
        ).also { managers.add(it) }

        val job = manager1.enqueueExport(
            SupremeExportRequest(
                projectId = "project-alpha",
                projectTitle = "Alpha Cut",
                outputFileName = "Alpha_1080p.mp4",
                resolution = ExportResolution.FHD_1080P,
                autoSaveToGallery = false
            )
        )

        withTimeout(3000L) {
            while (manager1.queueJobs.value.firstOrNull()?.status != SupremeExportStatus.COMPLETED) {
                delay(20L)
            }
        }

        // Now save to Gallery on demand and ensure Room stores the galleryUri
        val saveRes = manager1.saveExportToGallery(job.request.jobId)
        assertTrue(saveRes is GallerySaveResult.Saved)

        // Simulate app restart with a fresh SupremeExportQueueManager reading from Room
        val manager2 = SupremeExportQueueManager(
            compositionExecutor = executor,
            galleryExporter = galleryExporter,
            outputDirectoryProvider = { outputDir },
            historyPersistence = persistence,
            mp4Validator = { Media3MovieComposer.verifyGeneratedMp4File(it) }
        ).also { managers.add(it) }

        manager2.loadHistoryForProject("project-alpha")
        assertEquals(1, manager2.exportHistory.value.size)
        val restored = manager2.exportHistory.value.first()
        assertEquals("COMPLETED", restored.status)
        assertTrue(restored.verifiedRealMp4)
        assertEquals("content://media/external/video/media/777", restored.galleryUri)

        // Switching to a different project MUST clear Project Alpha's history (strict project isolation)
        manager2.loadHistoryForProject("project-beta")
        assertTrue(
            "Project Beta should not display Project Alpha's exports",
            manager2.exportHistory.value.isEmpty()
        )
    }

    @Test
    fun storagePermissionsAndGalleryExporter_enforcesScopedStorageOnApi34_andLegacyPermissionOnApi28() = runBlocking {
        val validMp4 = File(outputDir, "gallery_test.mp4").apply {
            writeBytes(buildIsoBmffMp4(includeMoov = true))
        }

        // Android 14 (API 34): Zero runtime storage permissions required via Scoped MediaStore
        val scopedExporter = AndroidGalleryMediaStoreExporter(app, sdkIntProvider = { Build.VERSION_CODES.UPSIDE_DOWN_CAKE })
        val api34Status = scopedExporter.checkStoragePermissionStatus()
        assertTrue(api34Status.usesScopedMediaStore)
        assertFalse(api34Status.isLegacyPermissionRequired)
        assertTrue(api34Status.isGranted)

        // Android 9 (API 28): Requires WRITE_EXTERNAL_STORAGE when not granted
        val legacyExporter = AndroidGalleryMediaStoreExporter(app, sdkIntProvider = { Build.VERSION_CODES.P })
        val api28Status = legacyExporter.checkStoragePermissionStatus()
        assertFalse(api28Status.usesScopedMediaStore)
        assertTrue(api28Status.isLegacyPermissionRequired)
        assertFalse(api28Status.isGranted)

        val permBlockedResult = legacyExporter.saveMp4ToGallery(validMp4, "Legacy_Movie.mp4")
        assertTrue(permBlockedResult is GallerySaveResult.PermissionRequired)

        // Missing file always fails honestly
        val missingFileResult = scopedExporter.saveMp4ToGallery(File(outputDir, "nope.mp4"), "Nope.mp4")
        assertTrue(missingFileResult is GallerySaveResult.Failed)
        assertEquals("MP4_FILE_MISSING_OR_EMPTY", (missingFileResult as GallerySaveResult.Failed).errorCode)
    }
}
