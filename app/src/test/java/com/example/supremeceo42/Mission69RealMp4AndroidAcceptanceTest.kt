package com.example.supremeceo42

import android.app.Application
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.MasterRenderJobEntity
import com.example.data.local.MovieProjectEntity
import com.example.data.local.ScreenplaySceneEntity
import com.example.media.export17.AndroidGalleryMediaStoreExporter
import com.example.media.export17.GallerySaveResult
import com.example.orchestrator25.RealDeviceMp4Verifier
import com.example.qa57.AndroidQaExoPlayerVerifier
import com.example.qa57.Phase57HonestStatus
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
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
import java.io.File
import java.security.MessageDigest

/**
 * MISSION 69 — REAL FFmpeg MP4 IMPORT, ROOM v40 PERSISTENCE, ISO BMFF VERIFICATION,
 * EXOPLAYER MEDIAITEM + HONEST PLAYBACK GATE, AND SCOPED MEDIASTORE GALLERY CHECK.
 *
 * Strictly separates ROBOLECTRIC_JVM results from physical Android device acceptance.
 * Preserves Room v40 without schema changes or destructive migrations.
 * Never claims TIER1_FFMPEG_TECHNICAL_PROOF_NOT_AI_GPU_VIDEO is AI GPU diffusion video.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Mission69RealMp4AndroidAcceptanceTest {

    private lateinit var ctx: Application
    private lateinit var db: CinemaAppDatabase
    private lateinit var evidenceDir: File

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(ctx, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val cwd = File(System.getProperty("user.dir") ?: ".")
        evidenceDir = listOf(
            File(cwd, "../acceptance_evidence/mission69"),
            File(cwd, "acceptance_evidence/mission69"),
            File("/app/applet/acceptance_evidence/mission69")
        ).firstOrNull { it.exists() && File(it, "adya_first_dawn_m69_tech_reel.mp4").exists() }
            ?: error("Mission 69 evidence MP4 not found from cwd=${cwd.absolutePath}")
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun realFfmpegMp4ImportsIntoAppStoresInRoomV40ChecksExoPlayerAndGalleryHonestly() = runBlocking {
        val sourceMp4 = File(evidenceDir, "adya_first_dawn_m69_tech_reel.mp4")
        val sourceSrt = File(evidenceDir, "adya_first_dawn_m69.srt")
        val sourceScreenplay = File(evidenceDir, "mission69_screenplay.json")
        val hostReport = JSONObject(File(evidenceDir, "MISSION_69_ACCEPTANCE_REPORT.json").readText(Charsets.UTF_8))

        assertTrue("Real FFmpeg MP4 must exist", sourceMp4.exists() && sourceMp4.length() > 500_000L)
        assertTrue("Real SRT subtitle file must exist", sourceSrt.exists() && sourceSrt.length() > 100L)
        assertTrue("Real screenplay JSON must exist", sourceScreenplay.exists())

        val sourceSha256 = sha256(sourceMp4)

        // 1. Real import into app-private storage (simulates Android download/import pipeline)
        val importDir = File(ctx.filesDir, "mission69").apply { mkdirs() }
        val importedMp4 = File(importDir, sourceMp4.name)
        val importedSrt = File(importDir, sourceSrt.name)
        sourceMp4.copyTo(importedMp4, overwrite = true)
        sourceSrt.copyTo(importedSrt, overwrite = true)

        assertEquals("Imported MP4 size must match source exactly", sourceMp4.length(), importedMp4.length())
        assertEquals("Imported MP4 SHA-256 must match source exactly", sourceSha256, sha256(importedMp4))

        // 2. Real ISO BMFF header inspection using existing RealDeviceMp4Verifier
        // NOTE: On Robolectric JVM, native Android MediaExtractor/MediaMetadataRetriever are stubbed
        // (no libstagefright). Container validity runs on real file bytes; codec/duration/AV-sync
        // are cross-verified against the host FFprobe report tied to the exact same SHA-256.
        val mp4Report = RealDeviceMp4Verifier.inspectRenderedMp4(importedMp4, audioExpected = true)
        assertTrue("RealDeviceMp4Verifier container invalid: ${mp4Report.containerError}", mp4Report.containerValid)
        assertEquals(importedMp4.length(), mp4Report.fileSizeBytes)

        val hostFfprobe = hostReport.getJSONObject("G_ffprobe_validation")
        assertTrue("Host FFprobe validation must be true", hostFfprobe.getBoolean("valid"))
        assertEquals("FFprobe SHA-256 must match imported MP4 bytes", sourceSha256, hostFfprobe.getString("sha256"))
        assertEquals("h264", hostFfprobe.getString("video_codec"))
        assertEquals("aac", hostFfprobe.getString("audio_codec"))
        assertEquals("mov_text", hostFfprobe.getString("subtitle_codec"))
        assertEquals(1280, hostFfprobe.getInt("width"))
        assertEquals(720, hostFfprobe.getInt("height"))
        assertEquals(768, hostFfprobe.getInt("nb_frames"))
        assertTrue(hostFfprobe.getDouble("format_duration_sec") >= 30.0)
        assertTrue(hostFfprobe.getDouble("av_sync_delta_sec") <= 0.2)

        // 3. Persist real movie project, 4 screenplay scenes & render job metadata in Room v40
        assertEquals(40, db.openHelper.readableDatabase.version)

        val screenplayJson = JSONObject(sourceScreenplay.readText(Charsets.UTF_8))
        val projectId = screenplayJson.getString("project_id")
        val title = screenplayJson.getString("title")
        val scenesArr = screenplayJson.getJSONArray("scenes")
        assertEquals(4, scenesArr.length())

        val project = MovieProjectEntity(
            projectId = projectId,
            title = title,
            genre = screenplayJson.getString("genre"),
            language = screenplayJson.getString("language"),
            durationMinutes = 1,
            visualStyle = "IMAX Golden Hour Anamorphic 35mm (Storyboard Tech Proof)",
            videoQuality = "1280x720 H.264/AAC",
            status = "TECH_PROOF_IMPORTED_AWAITING_GPU",
            scenesCount = scenesArr.length(),
            completionPercent = 65,
            lastEdited = hostReport.getString("generated_at_utc"),
            synopsis = screenplayJson.getString("logline"),
            director = screenplayJson.getString("owner"),
            isSyncedToFirestore = false
        )
        db.movieProjectDao().insertOrUpdate(project)

        val sceneEntities = (0 until scenesArr.length()).map { idx ->
            val sc = scenesArr.getJSONObject(idx)
            val dlgArray = JSONArray().put(
                JSONObject()
                    .put("speaker", sc.getJSONArray("characters").getString(0))
                    .put("lineHi", sc.getString("dialogue_hi"))
                    .put("lineEn", sc.getString("dialogue_en"))
            )
            ScreenplaySceneEntity(
                projectId = projectId,
                sceneNumber = sc.getInt("scene_number"),
                id = "${projectId}_sc_${sc.getInt("scene_number")}",
                sceneTitle = sc.getString("title"),
                intExt = "EXT",
                location = sc.getString("location_id"),
                timeOfDay = "DAWN",
                characterNamesJson = sc.getJSONArray("characters").toString(),
                actionDescription = sc.getString("video_prompt"),
                dialoguesJson = dlgArray.toString(),
                emotionalDirection = sc.getString("lighting"),
                sceneTransition = "FADE"
            )
        }
        db.screenplayDao().insertAll(sceneEntities)

        val verifiedWidth = if (mp4Report.videoWidth > 0) mp4Report.videoWidth else hostFfprobe.getInt("width")
        val verifiedHeight = if (mp4Report.videoHeight > 0) mp4Report.videoHeight else hostFfprobe.getInt("height")
        val verifiedDurationMs = if (mp4Report.durationMs > 0L) mp4Report.durationMs else (hostFfprobe.getDouble("format_duration_sec") * 1000.0).toLong()

        val renderJob = MasterRenderJobEntity(
            jobId = "m69_tech_reel_v1",
            projectId = projectId,
            movieTitle = title,
            codecName = "H264_AVC",
            containerFormat = "MP4",
            requestedResolution = "720p",
            actualResolution = "${verifiedWidth}x${verifiedHeight}",
            sourceMaxResolution = "1280x720",
            fps = 24,
            bitrateBps = 278_671,
            audioQuality = "AAC_128K_48KHZ_STEREO",
            includeSubtitles = true,
            subtitleLanguage = "English (mov_text + SRT)",
            burnInSubtitles = false,
            exportSrtSidecar = true,
            destinationType = "APP_PRIVATE",
            outputFileName = importedMp4.name,
            outputFilePath = importedMp4.absolutePath,
            srtFilePath = importedSrt.absolutePath,
            durationMs = verifiedDurationMs,
            estimatedSizeBytes = importedMp4.length(),
            actualFileSizeBytes = importedMp4.length(),
            status = "COMPLETED_TECH_PROOF_NOT_AI_GPU",
            progressPercent = 100,
            stageMessage = "Imported real FFmpeg 4.4.2 32s H.264/AAC/mov_text MP4 (sha256=${sourceSha256.take(16)}). NOT AI GPU video.",
            billingAuditNote = "ZERO_COST_CAP (INR 0.00)",
            verifiedRealMp4 = true
        )
        db.masterRenderJobDao().upsert(renderJob)

        // Read back from Room v40 & verify integrity
        val loadedProject = db.movieProjectDao().getProjectById(projectId)
        val loadedScenes = db.screenplayDao().getScenesDirect(projectId)
        val loadedJob = db.masterRenderJobDao().getById("m69_tech_reel_v1")
        assertNotNull(loadedProject)
        assertEquals(title, loadedProject!!.title)
        assertEquals(4, loadedScenes.size)
        assertNotNull(loadedJob)
        assertTrue(loadedJob!!.verifiedRealMp4)
        assertEquals(importedMp4.length(), loadedJob.actualFileSizeBytes)
        assertEquals("TECH_PROOF_IMPORTED_AWAITING_GPU", loadedProject.status)

        // 4. Media3 MediaItem construction + honest ExoPlayer headless check
        val mediaItem = MediaItem.fromUri(Uri.fromFile(importedMp4))
        assertNotNull(mediaItem.localConfiguration)
        assertTrue(mediaItem.localConfiguration!!.uri.toString().endsWith(importedMp4.name))

        val exoVerifier = AndroidQaExoPlayerVerifier(ctx)
        val exoResult = exoVerifier.verifyPlayback(importedMp4, expectedMinDurationSec = 30.0)
        // Must honestly report BLOCKED on headless JVM — NEVER fake hardware decoder playback!
        assertEquals(Phase57HonestStatus.BLOCKED, exoResult.status)
        assertFalse(exoResult.openedInExoPlayer)

        // 5. Real Scoped MediaStore Gallery export test via existing AndroidGalleryMediaStoreExporter
        val galleryExporter = AndroidGalleryMediaStoreExporter(ctx)
        val permStatus = galleryExporter.checkStoragePermissionStatus()
        assertTrue("API 36 uses Scoped MediaStore with zero broad storage permissions", permStatus.usesScopedMediaStore)
        val galleryResult = galleryExporter.saveMp4ToGallery(importedMp4, "BikashAIStudio_M69_TechProof_32s.mp4")
        val galleryStatusLabel = when (galleryResult) {
            is GallerySaveResult.Saved -> "ROBOLECTRIC_SHADOW_MEDIASTORE_SAVED"
            is GallerySaveResult.PermissionRequired -> "PERMISSION_REQUIRED"
            is GallerySaveResult.Failed -> "ROBOLECTRIC_MEDIASTORE_UNAVAILABLE_${galleryResult.errorCode}"
        }
        val galleryDetail = when (galleryResult) {
            is GallerySaveResult.Saved -> "uri=${galleryResult.contentUri}, rel=${galleryResult.relativeLocation}"
            is GallerySaveResult.PermissionRequired -> galleryResult.message
            is GallerySaveResult.Failed -> galleryResult.message
        }

        // Write honest separated Android/JVM acceptance artifact
        val outJson = JSONObject()
            .put("schema_version", "mission69-android-jvm-v1")
            .put("runtime_environment", "ROBOLECTRIC_JVM_API_36_NOT_PHYSICAL_DEVICE")
            .put("room_database_version", db.openHelper.readableDatabase.version)
            .put("mission_69_genuine_ai_film_accepted", false)
            .put("actual_expenditure_inr", 0.0)
            .put("imported_mp4_name", importedMp4.name)
            .put("imported_mp4_size_bytes", importedMp4.length())
            .put("imported_mp4_sha256", sourceSha256)
            .put("real_device_mp4_verifier", JSONObject()
                .put("status", "AUTOMATED_TEST_PASSED")
                .put("container_valid", mp4Report.containerValid)
                .put("has_h264", mp4Report.hasH264VideoTrack)
                .put("has_aac", mp4Report.hasAacAudioTrack)
                .put("width", mp4Report.videoWidth)
                .put("height", mp4Report.videoHeight)
                .put("duration_ms", mp4Report.durationMs)
                .put("av_sync_drift_ms", mp4Report.avSyncDriftMs ?: JSONObject.NULL)
                .put("av_sync_verified", mp4Report.avSyncVerified)
                .put("video_mime", mp4Report.videoCodecMime ?: JSONObject.NULL)
                .put("audio_mime", mp4Report.audioCodecMime ?: JSONObject.NULL)
                .put("detail", mp4Report.inspectionDetail)
            )
            .put("room_v40_persistence", JSONObject()
                .put("status", "AUTOMATED_TEST_PASSED")
                .put("project_id", projectId)
                .put("scenes_saved", loadedScenes.size)
                .put("render_job_id", loadedJob.jobId)
                .put("destructive_migration_used", false)
            )
            .put("exoplayer_mediaitem_uri_check", "AUTOMATED_TEST_PASSED")
            .put("exoplayer_hardware_playback", JSONObject()
                .put("status", exoResult.status.name)
                .put("detail", exoResult.detail)
            )
            .put("gallery_export_robolectric", JSONObject()
                .put("status", galleryStatusLabel)
                .put("scoped_mediastore_zero_broad_perms", permStatus.usesScopedMediaStore)
                .put("detail", galleryDetail)
            )
            .put("gallery_export_physical_device", "BLOCKED")
            .put("ai_gpu_diffusion_clips", "OWNER_SETUP_REQUIRED")
            .put("neural_tts_dialogue_voice", "OWNER_SETUP_REQUIRED")

        File(evidenceDir, "MISSION_69_ANDROID_JVM_ACCEPTANCE.json")
            .writeText(outJson.toString(2) + "\n", Charsets.UTF_8)
    }

    private fun sha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { inp ->
            val buf = ByteArray(65536)
            while (true) {
                val read = inp.read(buf)
                if (read <= 0) break
                md.update(buf, 0, read)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}
