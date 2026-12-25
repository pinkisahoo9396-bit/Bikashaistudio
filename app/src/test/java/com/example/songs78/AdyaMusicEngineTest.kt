package com.example.songs78

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], manifest = Config.NONE)
class AdyaMusicEngineTest {

    @Test
    fun realDspSongSynthesis_wavVerification_midi_srt_andProofExport() {
        val lyrics = """
            सुबह की पहली किरण जगी, दिल में नया सवेरा है
            हर धड़कन में संगीत बसे, हर सपना अब मेरा है
            रोशनी की इन लहरों संग, हम गाएँ जीत का गीत
            ADYA के इस सुर ताल में, हर मन बनेगा मीत
        """.trimIndent()

        val song = AudioDspSynthesisEngine.composeProceduralArrangement(
            title = "Adya Morning Dawn",
            genre = MusicGenre.BOLLYWOOD,
            mood = SongMood.UPLIFTING,
            language = SongLanguage.HINDI,
            vocalStyle = VocalStyle.FEMALE_SYNTH_GUIDE,
            customLyrics = lyrics,
            bpmOverride = 104,
            totalBars = 8,
            seed = 2026
        )

        assertEquals(12, song.agentsReports.size)
        assertTrue(song.noteEvents.isNotEmpty())
        assertEquals("SYNTH_GUIDE_MELODY_ONLY_NOT_NEURAL_HUMAN_SINGING", song.vocalSynthesisHonestStatus)

        val pcm = AudioDspSynthesisEngine.renderSongToPcm(song, sampleRate = 44100)
        assertTrue("PCM frame count must be > 44100", pcm.frameCount > 44100)

        // Write real verified proof artifacts under workspace/proof/songs/
        val proofDir = File(System.getProperty("user.dir"), "../proof/songs").canonicalFile.apply { mkdirs() }
        val wavFile = AudioDspSynthesisEngine.writeWav16BitStereo(pcm, File(proofDir, "adya_morning_dawn_dsp_real.wav"))
        val midiFile = AudioDspSynthesisEngine.writeStandardMidiFile(song, File(proofDir, "adya_morning_dawn_dsp_real.mid"))
        val srtText = AudioDspSynthesisEngine.exportLyricsAsSrt(song)
        val vttText = AudioDspSynthesisEngine.exportLyricsAsVtt(song)
        File(proofDir, "adya_morning_dawn_dsp_real.srt").writeText(srtText, Charsets.UTF_8)
        File(proofDir, "adya_morning_dawn_dsp_real.vtt").writeText(vttText, Charsets.UTF_8)

        // Real WAV binary verification
        val ver = AudioDspSynthesisEngine.verifyWavFile(wavFile)
        assertTrue("RIFF/WAVE header must be valid", ver.headerValid)
        assertEquals("PCM_S16LE", ver.codec)
        assertEquals(44100, ver.sampleRateHz)
        assertEquals(2, ver.channels)
        assertEquals(16, ver.bitDepth)
        assertTrue("Audio must be non-silent", ver.isNonSilent)
        assertTrue("Duration must be > 15s", ver.durationMs > 15_000L)
        assertEquals("Mastered audio must have 0 clipped samples", 0L, ver.clippedSamples)
        assertEquals(64, ver.sha256.length)

        // Verify round-trip read matches frame count
        val reloaded = AudioDspSynthesisEngine.readWav16BitStereo(wavFile)
        assertEquals(ver.frameCount.toInt(), reloaded.frameCount)

        // Verify SMF Format-1 MIDI magic bytes
        val midiBytes = midiFile.readBytes()
        assertEquals("MThd", String(midiBytes, 0, 4, Charsets.US_ASCII))
        assertTrue(midiBytes.size > 100)

        // Verify SRT / VTT content retains Hindi Devanagari UTF-8
        assertTrue(srtText.contains("-->"))
        assertTrue(srtText.contains("सुबह की पहली किरण"))
        assertTrue(vttText.startsWith("WEBVTT"))

        // Emit machine-readable stats so proof JSON builder copies EXACT real numbers
        val metrics = """
            {
              "wavFile": "${wavFile.name}",
              "wavBytes": ${ver.fileSizeBytes},
              "wavSha256": "${ver.sha256}",
              "codec": "${ver.codec}",
              "sampleRateHz": ${ver.sampleRateHz},
              "channels": ${ver.channels},
              "bitDepth": ${ver.bitDepth},
              "frameCount": ${ver.frameCount},
              "durationMs": ${ver.durationMs},
              "peakDbfs": ${"%.3f".format(ver.peakDbfs)},
              "rmsDbfs": ${"%.3f".format(ver.rmsDbfs)},
              "dcOffset": ${"%.6f".format(ver.dcOffset)},
              "clippedSamples": ${ver.clippedSamples},
              "isNonSilent": ${ver.isNonSilent},
              "midiBytes": ${midiBytes.size},
              "noteEventCount": ${song.noteEvents.size},
              "bpm": ${song.bpm},
              "keyName": "${song.keyName}"
            }
        """.trimIndent()
        File(proofDir, "dsp_acceptance_metrics.json").writeText(metrics, Charsets.UTF_8)
    }

    @Test
    fun dspOperations_separation_extension_sectionReplace_noiseGate_andMastering() {
        val songA = AudioDspSynthesisEngine.composeProceduralArrangement(
            title = "Test A", genre = MusicGenre.K_POP, mood = SongMood.ENERGETIC,
            language = SongLanguage.KOREAN, vocalStyle = VocalStyle.DUET_GUIDE, totalBars = 4, seed = 1
        )
        val songB = AudioDspSynthesisEngine.composeProceduralArrangement(
            title = "Test B", genre = MusicGenre.K_POP, mood = SongMood.EPIC,
            language = SongLanguage.KOREAN, vocalStyle = VocalStyle.DUET_GUIDE, totalBars = 4, seed = 2
        )
        val bufA = AudioDspSynthesisEngine.renderSongToPcm(songA, sampleRate = 22050)
        val bufB = AudioDspSynthesisEngine.renderSongToPcm(songB, sampleRate = 22050)

        // Mid/Side vocal separation
        val sep = AudioDspSynthesisEngine.separateVocalsMidSide(bufA)
        assertEquals(bufA.frameCount, sep.centerVocalEstimate.frameCount)
        assertEquals(bufA.frameCount, sep.sideInstrumentalEstimate.frameCount)

        // Audio extension
        val ext = AudioDspSynthesisEngine.extendAudioWithCrossfade(bufA, bufB, crossfadeMs = 200)
        assertTrue("Extended audio must be longer than base", ext.frameCount > bufA.frameCount)

        // Section replacement preserves total length
        val rep = AudioDspSynthesisEngine.replaceAudioSection(bufA, bufB, 1000L, 2500L, crossfadeMs = 100)
        assertEquals(bufA.frameCount, rep.frameCount)

        // Noise gate + DC offset removal
        val noisy = StereoPcmBuffer(
            22050,
            FloatArray(bufA.frameCount) { bufA.left[it] + 0.12f },
            FloatArray(bufA.frameCount) { bufA.right[it] - 0.10f }
        )
        val cleaned = AudioDspSynthesisEngine.applyNoiseReductionAndHighPass(noisy)
        val meanAfter = cleaned.left.average()
        assertTrue("DC offset must be strongly reduced", kotlin.math.abs(meanAfter) < 0.02)
    }

    @Test
    fun libraryQueueCheckpoints_andLicenseAudit_andHonestGeminiFallback() {
        val tempDir = Files.createTempDirectory("adya_music_test").toFile()
        try {
            val store = AdyaMusicLibraryAndQueueStore(tempDir)
            val song = AudioDspSynthesisEngine.composeProceduralArrangement(
                title = "Odia Devotional", genre = MusicGenre.BHAJAN, mood = SongMood.DEVOTIONAL,
                language = SongLanguage.ODIA, vocalStyle = VocalStyle.DEVOTIONAL_CHANT, totalBars = 4
            )
            store.saveSongProject(song)
            assertEquals(1, store.listSavedSongSummaries().size)

            val job = MusicGenerationJob(
                title = song.title, prompt = "Devotional dawn", genre = song.genre,
                language = song.language, pipelineMode = SongPipelineMode.FULL_SONG_COMPOSITION,
                status = MusicJobStatus.CHECKPOINTED, progressPercent = 50, checkpointStep = 2, songId = song.id
            )
            store.saveCheckpoint(job)
            assertEquals(1, store.loadCheckpoints().size)
            assertEquals(50, store.loadQueue().first().progressPercent)

            val (pkg, manifestFile) = store.exportPaAbXstreemReleasePackage(song, null)
            assertTrue(manifestFile.exists())
            assertEquals(0L, pkg.verifiedStreams)
            assertEquals(0.0, pkg.verifiedRoyaltiesInr, 0.0)

            // Open-source license audit catches MusicGen CC-BY-NC-4.0
            val musicGen = OpenSourceMusicModelRegistry.models.first { it.id == "musicgen_meta" }
            assertFalse("MusicGen CC-BY-NC-4.0 weights must be flagged non-commercial", musicGen.commerciallyUsable)
            val aceStep = OpenSourceMusicModelRegistry.models.first { it.id == "ace_step_v1" }
            assertTrue("ACE-Step Apache-2.0 must be commercial OK", aceStep.commerciallyUsable)

            // Honest Gemini fallback when Firebase is uninitialized in JVM unit test
            val aiRes = runBlocking {
                GeminiSongsIntelligenceService().generateOriginalSongBlueprint(
                    "Hope", MusicGenre.ENGLISH_POP, SongMood.UPLIFTING,
                    SongLanguage.ENGLISH, VocalStyle.FEMALE_SYNTH_GUIDE,
                    SongPipelineMode.TEXT_TO_MUSIC, totalBars = 4
                )
            }
            assertTrue(aiRes is MusicAiResult.Unavailable)
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
