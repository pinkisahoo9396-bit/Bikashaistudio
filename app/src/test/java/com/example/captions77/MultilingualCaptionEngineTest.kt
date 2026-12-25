package com.example.captions77

import com.example.workstation.AndroidWorkstationProfiler
import com.example.workstation.ExecutionProfileTier
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], manifest = Config.NONE)
class MultilingualCaptionEngineTest {

    @Test
    fun parseRealMission69Srt_exportFormats_qc_andProofMetrics() {
        val m69Srt = File(System.getProperty("user.dir"), "src/main/assets/mission69/adya_first_dawn_m69_genuine.srt")
        assertTrue("Mission 69 SRT must exist", m69Srt.exists())
        val raw = m69Srt.readText(Charsets.UTF_8)

        val cues = SubtitleFormatAndQcEngine.parseSrt(raw, "hi")
        assertEquals(4, cues.size)
        assertEquals(150L, cues.first().startMs)
        assertEquals(24350L, cues.last().endMs)
        assertTrue(cues.first().text.contains("हर बड़ी कहानी"))

        val track = SubtitleTrack("m69-bilingual", "Adya First Dawn (Mission 69)", "hi", "Hindi+English", cues, "Bundled Mission 69 SRT")
        val vtt = SubtitleFormatAndQcEngine.formatWebVtt(cues, "hi")
        val ttml = SubtitleFormatAndQcEngine.formatTtml(cues, "hi")
        val ass = SubtitleFormatAndQcEngine.formatAss(cues, track.title)
        assertTrue(vtt.startsWith("WEBVTT"))
        assertTrue(ttml.contains("xmlns=\"http://www.w3.org/ns/ttml\""))
        assertTrue(ass.contains("[Events]"))

        // Export real format conversions for proof inspection
        val outDir = File(System.getProperty("user.dir"), "../proof/captions").canonicalFile.apply { mkdirs() }
        SubtitleFormatAndQcEngine.exportSubtitleFile(outDir, "mission69_bilingual", track, SubtitleExportFormat.VTT)
        SubtitleFormatAndQcEngine.exportSubtitleFile(outDir, "mission69_bilingual", track, SubtitleExportFormat.TTML)
        SubtitleFormatAndQcEngine.exportSubtitleFile(outDir, "mission69_bilingual", track, SubtitleExportFormat.ASS)

        val qc = SubtitleFormatAndQcEngine.runQualityControl(track)
        assertTrue("UTF-8 encoding must be valid", qc.encodingValid)
        assertTrue("Timing must be valid with no overlaps", qc.timingValid)
        assertEquals(4, qc.totalCues)
        assertEquals(0, qc.errorCount)
        assertTrue("Mission 69 bilingual SRT QC should pass", qc.passed)

        val metricsJson = """
            {
              "sourceSrt": "adya_first_dawn_m69_genuine.srt",
              "totalCues": ${qc.totalCues},
              "errorCount": ${qc.errorCount},
              "warningCount": ${qc.warningCount},
              "maxCps": ${"%.2f".format(qc.maxCharsPerSecond)},
              "avgCps": ${"%.2f".format(qc.averageCharsPerSecond)},
              "totalDurationMs": ${qc.totalDurationMs},
              "encodingValid": ${qc.encodingValid},
              "timingValid": ${qc.timingValid},
              "passed": ${qc.passed}
            }
        """.trimIndent()
        File(outDir, "m69_qc_metrics.json").writeText(metricsJson, Charsets.UTF_8)
    }

    @Test
    fun qcDetectsErrors_andCheckpointsRoundTrip_andAnalyticsAreHonest() {
        val src = SubtitleTrack(
            "src", "Test", "en", "English",
            listOf(SubtitleCue(1, 0L, 2000L, "Hello world.", speaker = "Adya")),
            "test"
        )
        val bad = SubtitleTrack(
            "bad", "Bad", "ar", "Arabic",
            listOf(
                SubtitleCue(1, 1000L, 1200L, "نص\uFFFD طويل جداً جداً جداً جداً جداً", speaker = "Other"),
                SubtitleCue(2, 1100L, 900L, "")
            ),
            "test", isRtl = true
        )
        val qc = SubtitleFormatAndQcEngine.runQualityControl(bad, src)
        assertFalse(qc.encodingValid)
        assertFalse(qc.timingValid)
        assertFalse(qc.parityMatchesSource)
        assertTrue(qc.errorCount >= 3)
        assertTrue(qc.issues.any { it.code == "SPEAKER_MISMATCH" })
        assertTrue(qc.issues.any { it.code == "CUE_COUNT_MISMATCH" })

        val tempDir = Files.createTempDirectory("m77_cp").toFile()
        try {
            val cp = CaptionCheckpoint("job1", "m69", CaptionJobStatus.CHECKPOINTED, "hi", listOf("hi"), listOf("a.vtt"), costInr = 0.0)
            SubtitleFormatAndQcEngine.saveCheckpoint(tempDir, cp)
            val loaded = SubtitleFormatAndQcEngine.loadCheckpoints(tempDir)
            assertEquals(1, loaded.size)
            assertEquals("m69", loaded.first().projectId)
            assertEquals(0.0, loaded.first().costInr, 0.0)
        } finally {
            tempDir.deleteRecursively()
        }

        val snaps = GeminiMultilingualCaptionService.defaultDisconnectedSnapshots()
        assertEquals(SocialPlatform.entries.size, snaps.size)
        assertTrue(snaps.all { it.connectionStatus == "NOT_CONNECTED" && it.views == 0L && it.verifiedRevenueInr == 0.0 })
        val opt = GeminiMultilingualCaptionService().buildHonestOptimizationReport(snaps, listOf("hi", "en"))
        assertEquals("AWAITING_AUTHORIZED_ANALYTICS_APIS", opt.status)
        assertFalse(opt.hasLiveVerifiedAnalytics)
        assertEquals(0.0, opt.costInr, 0.0)

        // Verify hardware-adaptive RAM tiering (including 256 GB extreme device vs 4 GB entry device)
        val gb = 1024L * 1024L * 1024L
        assertEquals(ExecutionProfileTier.LOW_MEMORY_SAFE, AndroidWorkstationProfiler.classifyExecutionTier(4L * gb))
        assertEquals(ExecutionProfileTier.BALANCED_MOBILE, AndroidWorkstationProfiler.classifyExecutionTier(8L * gb))
        assertEquals(ExecutionProfileTier.HIGH_END_FLAGSHIP, AndroidWorkstationProfiler.classifyExecutionTier(12L * gb))
        assertEquals(ExecutionProfileTier.EXTREME_PRO_DEVICE, AndroidWorkstationProfiler.classifyExecutionTier(256L * gb))
    }
}
