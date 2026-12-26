package com.example.media.nextgen

import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.test.core.app.ApplicationProvider
import com.example.media.export17.GalleryExporter
import com.example.media.export17.GalleryReopenResult
import com.example.media.export17.GallerySaveResult
import com.example.media.export17.StoragePermissionStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NextGenAvSyncAndMasteringEngineTest {

    private val engine = NextGenAvSyncAndMasteringEngine()

    @Test
    fun analyzeAvSync_detectsEarlyDelayedDriftAndInSync() {
        val early = engine.analyzeAvSync(
            videoStartMs = 20.0,
            audioStartMs = 0.0,
            videoDurationMs = 24_500.0,
            audioDurationMs = 24_500.0,
            windows = listOf(AvSyncWindowSample("beginning", 20.0, 0.0))
        )
        assertEquals(AvSyncClassification.AUDIO_EARLY, early.classification)
        assertEquals(20.0, early.recommendedAudioShiftMs, 0.01)

        val delayed = engine.analyzeAvSync(
            videoStartMs = 0.0,
            audioStartMs = 30.0,
            videoDurationMs = 24_000.0,
            audioDurationMs = 24_000.0,
            windows = listOf(AvSyncWindowSample("beginning", 0.0, 30.0))
        )
        assertEquals(AvSyncClassification.AUDIO_DELAYED, delayed.classification)
        assertEquals(-30.0, delayed.recommendedAudioShiftMs, 0.01)

        val drift = engine.analyzeAvSync(
            videoStartMs = 0.0,
            audioStartMs = 0.0,
            videoDurationMs = 24_000.0,
            audioDurationMs = 24_120.0,
            windows = listOf(
                AvSyncWindowSample("beginning", 0.0, 0.0),
                AvSyncWindowSample("middle", 12_000.0, 60.0),
                AvSyncWindowSample("end", 24_000.0, 120.0)
            )
        )
        assertEquals(AvSyncClassification.DURATION_DRIFT_DETECTED, drift.classification)
        assertFalse(drift.withinOneFrameAtTargetFps)

        val inSync = engine.analyzeAvSync(
            videoStartMs = 0.0,
            audioStartMs = 0.0,
            videoDurationMs = 24_000.0,
            audioDurationMs = 24_000.0,
            windows = listOf(
                AvSyncWindowSample("beginning", 0.0, 0.0),
                AvSyncWindowSample("middle", 11_958.3, 11_968.0),
                AvSyncWindowSample("end", 23_958.3, 23_957.3)
            )
        )
        assertEquals(AvSyncClassification.IN_SYNC, inSync.classification)
        assertTrue(inSync.withinOneFrameAtTargetFps)
    }

    @Test
    fun applySampleAccurateSyncCorrection_preservesExactDurationAndShiftsCleanly() {
        val sampleRate = 48_000
        val channels = 1
        // 100ms pulse starting at sample 0
        val input = FloatArray(4_800) { if (it in 0..99) 0.5f else 0f }
        // Delay audio by +20ms while keeping exact 100ms duration
        val corrected = engine.applySampleAccurateSyncCorrection(input, sampleRate, channels, 20.0, 100.0)
        assertEquals(4_800, corrected.size)
        // First 960 samples (20ms) should now be silence
        assertTrue(corrected.take(960).all { it == 0f })
        // Pulse should now start at sample 960
        assertEquals(0.5f, corrected[960], 0.0001f)
    }

    @Test
    fun masterPcmAudio_normalizesLoudnessPreventsClippingAndAppliesSmoothFades() {
        val rate = 48_000
        val channels = 2
        val frames = rate // 1 second stereo
        val loudClipped = FloatArray(frames * channels)
        for (f in 0 until frames) {
            val s = (1.35 * sin(2.0 * PI * 440.0 * f / rate)).toFloat()
            loudClipped[f * 2] = s
            loudClipped[f * 2 + 1] = s
        }
        val profile = NextGenAudioMasteringProfile(
            targetLufs = -16.0,
            truePeakCeilingDbtp = -1.5,
            fadeInMs = 50L,
            fadeOutMs = 100L,
            sampleRateHz = rate,
            channels = channels
        )
        val result = engine.masterPcmAudio(loudClipped, profile)
        assertTrue("Source test signal must contain clipping", result.beforeMetrics.clippedSampleCount > 0)
        assertEquals("Limiter must eliminate all clipping", 0, result.afterMetrics.clippedSampleCount)
        assertTrue(
            "Peak must obey -1.5 dBTP ceiling (${result.afterMetrics.peakDbfs})",
            result.afterMetrics.peakDbfs <= -1.4
        )
        assertEquals("Fade-in start must be silent", 0f, abs(result.samples.first()), 0.001f)
        assertEquals("Fade-out end must be silent", 0f, abs(result.samples.last()), 0.001f)
    }

    @Test
    fun computeBalancedStemGains_ducksBgmDuringDialogue() {
        val profile = NextGenAudioMasteringProfile(dialogueGain = 1.0f, bgmBaseGain = 0.45f, bgmDuckedGain = 0.16f)
        val active = engine.computeBalancedStemGains(profile, dialogueActive = true)
        val idle = engine.computeBalancedStemGains(profile, dialogueActive = false)
        assertTrue(active.duckingActive)
        assertTrue(active.bgmGain < idle.bgmGain)
        assertEquals(0.16f, active.bgmGain, 0.001f)
        assertEquals(0.45f, idle.bgmGain, 0.001f)
    }

    @Test
    fun auditVideoFrameTimestamps_flagsDroppedAndNonMonotonicFrames() {
        val smooth24 = (0 until 48).map { it * (1000.0 / 24.0) }
        val smoothAudit = engine.auditVideoFrameTimestamps(smooth24, 24.0)
        assertTrue(smoothAudit.isSmoothCfr)
        assertEquals(0, smoothAudit.droppedFrameGapCount)
        assertEquals(0, smoothAudit.nonMonotonicPtsCount)

        val stuttered = smooth24.toMutableList().apply {
            removeAt(12)
            removeAt(12)
            this[20] = this[19] - 5.0
        }
        val badAudit = engine.auditVideoFrameTimestamps(stuttered, 24.0)
        assertFalse(badAudit.isSmoothCfr)
        assertTrue(badAudit.droppedFrameGapCount >= 2)
        assertEquals(1, badAudit.nonMonotonicPtsCount)
    }

    @Test
    fun buildFfmpegMasteringCommand_includesCinemaMasteringFlags() {
        val cmd = engine.buildFfmpegMasteringCommand(
            inputPath = "in.mp4",
            outputPath = "out.mp4",
            targetDurationSec = 24.0,
            audioLanguageIso639_2 = LipSyncLanguage.ODIA.iso639_2
        ).joinToString(" ")
        assertTrue(cmd.contains("setsar=1"))
        assertTrue(cmd.contains("bt709"))
        assertTrue(cmd.contains("loudnorm=I=-16.0:TP=-1.5:LRA=11.0"))
        assertTrue(cmd.contains("-c:s mov_text"))
        assertTrue(cmd.contains("-movflags +faststart"))
        assertTrue(cmd.contains("language=ori"))
    }

    @Test
    fun evaluateLipSyncCapability_neverFakesSuccessForHindiEnglishOrOdia() {
        listOf(LipSyncLanguage.HINDI, LipSyncLanguage.ENGLISH, LipSyncLanguage.ODIA).forEach { lang ->
            val unconfigured = engine.evaluateLipSyncCapability(
                LipSyncJobRequest(
                    characterId = "adya",
                    language = lang,
                    dialogueAuthorized = true,
                    videoPathOrUri = "file:///tmp/v.mp4",
                    audioPathOrUri = "file:///tmp/a.wav",
                    detectedSpeechSegments = 4,
                    remoteWorkerConfigured = false,
                    gpuAvailable = false
                )
            )
            assertEquals(LipSyncHonestStatus.CONFIGURATION_REQUIRED, unconfigured.status)
            assertFalse(unconfigured.neuralSyncExecuted)
            assertTrue(unconfigured.fakeSuccessPrevented)

            val noGpu = engine.evaluateLipSyncCapability(
                LipSyncJobRequest(
                    characterId = "adya",
                    language = lang,
                    dialogueAuthorized = true,
                    videoPathOrUri = "file:///tmp/v.mp4",
                    audioPathOrUri = "file:///tmp/a.wav",
                    detectedSpeechSegments = 4,
                    remoteWorkerConfigured = true,
                    gpuAvailable = false
                )
            )
            assertEquals(LipSyncHonestStatus.GPU_UNAVAILABLE, noGpu.status)
            assertFalse(noGpu.neuralSyncExecuted)
        }

        val noConsent = engine.evaluateLipSyncCapability(
            LipSyncJobRequest("adya", LipSyncLanguage.HINDI, false, "v.mp4", "a.wav", 2, true, true, "out.mp4")
        )
        assertEquals(LipSyncHonestStatus.CONSENT_REQUIRED, noConsent.status)
    }

    @Test
    fun detectResources_enforcesZeroCostCapAndBillingDisabled() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val snap = NextGenHardwareResourceOptimizer.detectResources(ctx, remoteFreeGpuAvailable = false)
        assertTrue(snap.cpuCores >= 1)
        assertEquals(0.0, snap.zeroCostCapInr, 0.0001)
        assertFalse(snap.billingEnabled)
        assertFalse(snap.remoteFreeGpuAvailable)
    }

    @Test
    fun evaluateAutomatedQc_marksLiveDevicePendingWithoutPhysicalEvidence() {
        val sync = engine.analyzeAvSync(
            0.0, 0.0, 24_000.0, 24_000.0,
            listOf(
                AvSyncWindowSample("beginning", 0.0, 0.0),
                AvSyncWindowSample("middle", 12_000.0, 12_005.0),
                AvSyncWindowSample("end", 24_000.0, 23_999.0)
            )
        )
        val audio = PcmAudioMetrics(
            sampleCount = 48_000, durationMs = 24_000.0, peakLinear = 0.6f,
            peakDbfs = -4.38, rmsDbfs = -15.3, estimatedLufs = -16.0,
            clippedSampleCount = 0, silenceWindowCount = 0
        )
        val video = engine.auditVideoFrameTimestamps((0 until 576).map { it * (1000.0 / 24.0) }, 24.0)
        val qc = engine.evaluateAutomatedQc(
            assetId = "adya_odisha_film_nextgen_mastered",
            syncAnalysis = sync,
            audioMetrics = audio,
            videoAudit = video,
            fullDecodeErrorCount = 0,
            subtitlesPreserved = true,
            independentExportVerifiedOnDevice = false,
            realDevicePlaybackAndSeekVerified = false
        )
        assertEquals(NextGenQcVerdict.LIVE_DEVICE_PENDING, qc.verdict)
        assertFalse(qc.liveDeviceVerified)
        assertEquals(qc.automatedChecksTotal, qc.automatedChecksPassed)
        assertTrue(qc.blockingIssues.isEmpty())
    }

    @OptIn(UnstableApi::class)
    @Test
    fun media3Bridge_tracksTransportControlsAndVerifiesExportedMp4() = runBlocking {
        val sync = engine.analyzeAvSync(0.0, -20.0, 24_000.0, 24_000.0, emptyList())
        assertEquals(20.0, sync.recommendedAudioShiftMs, 0.01)
        val processor = NextGenAvMedia3Bridge.buildAudioProcessor(sync, dialogueActive = true, isBgmTrack = false)
        assertTrue(processor != null)

        var tracker = PlaybackQcTracker()
        tracker = NextGenAvMedia3Bridge.updatePlaybackTracker(tracker, "STATE_READY (duration=24000ms)")
        tracker = NextGenAvMedia3Bridge.updatePlaybackTracker(tracker, "PLAYING (pos=0ms)")
        tracker = NextGenAvMedia3Bridge.updatePlaybackTracker(tracker, "PAUSED (pos=5000ms)")
        tracker = NextGenAvMedia3Bridge.updatePlaybackTracker(tracker, "SEEK (pos=12000ms)")
        assertTrue(tracker.allCoreTransportControlsVerified)

        val tmpFile = File.createTempFile("nextgen_mastered_", ".mp4").apply {
            writeBytes(byteArrayOf(0, 0, 0, 16) + "ftypisom".toByteArray() + byteArrayOf(0, 0, 0, 0))
            deleteOnExit()
        }
        val expectedSha = NextGenAvMedia3Bridge.sha256Of(tmpFile)
        val fakeExporter = object : GalleryExporter {
            override fun checkStoragePermissionStatus() = StoragePermissionStatus(
                36, true, false, true, "Scoped", "OK"
            )
            override suspend fun saveMp4ToGallery(sourceMp4File: File, displayName: String) =
                GallerySaveResult.Saved("content://media/external/video/media/9001", displayName, "Movies/BikashAIStudio/$displayName")
            override suspend fun reopenAndVerifyExportedMp4(contentUri: String, expectedSha256: String?) =
                GalleryReopenResult.Verified(
                    contentUri = contentUri,
                    byteSize = tmpFile.length(),
                    sha256Hex = expectedSha256.orEmpty(),
                    hasFtypAndMoov = true,
                    detail = "OK"
                )
        }
        val res = NextGenAvMedia3Bridge.exportAndIndependentlyVerify(tmpFile, "adya_odisha_nextgen.mp4", fakeExporter)
        assertTrue(res.exported)
        assertTrue(res.independentlyReopened)
        assertEquals(expectedSha, res.sha256Hex)
    }
}
