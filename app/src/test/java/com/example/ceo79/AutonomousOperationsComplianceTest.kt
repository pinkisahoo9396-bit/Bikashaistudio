package com.example.ceo79

import com.example.songs78.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], manifest = Config.NONE)
class AutonomousOperationsComplianceTest {

    @Test
    fun adultContentGate_hardBlocksUnsafeAndExplicitRequests() {
        val minorBlocked = AdultContentComplianceGate.evaluate(
            AdultContentComplianceRequest(
                viewerAgeVerified18Plus = true,
                performerIdentityAndAgeVerified = true,
                explicitInformedConsentDocumented = true,
                contentRightsDocumented = true,
                involvesMinorOrAmbiguousAge = true,
                involvesNonConsensualDeepfakeOrImagery = false,
                requestsExplicitPornography = false,
                ownerLegalSignOff = true
            )
        )
        assertFalse(minorBlocked.permitted)
        assertEquals(CeoTaskStatus.BLOCKED, minorBlocked.status)

        val deepfakeBlocked = AdultContentComplianceGate.evaluate(
            AdultContentComplianceRequest(true, true, true, true, false, true, false, true)
        )
        assertFalse(deepfakeBlocked.permitted)
        assertEquals(CeoTaskStatus.BLOCKED, deepfakeBlocked.status)

        val explicitBlocked = AdultContentComplianceGate.evaluate(
            AdultContentComplianceRequest(true, true, true, true, false, false, true, true)
        )
        assertFalse(explicitBlocked.permitted)
        assertEquals(CeoTaskStatus.BLOCKED, explicitBlocked.status)

        val compliantRomantic = AdultContentComplianceGate.evaluate(
            AdultContentComplianceRequest(true, true, true, true, false, false, false, true)
        )
        assertTrue(compliantRomantic.permitted)
        assertEquals(CeoTaskStatus.OWNER_SETUP_REQUIRED, compliantRomantic.status)
    }

    @Test
    fun globalMarketingGuard_enforcesZeroCostAndAntiSpam() {
        val paidUnapproved = GlobalMarketingComplianceGuard.evaluate(
            MarketingActionRequest(usesOfficialApiOrOAuth = true, postsLast24Hours = 0, includesPaidSpendInr = 500.0, ownerApprovedPaidSpend = false)
        )
        assertFalse(paidUnapproved.permitted)
        assertEquals(CeoTaskStatus.OWNER_SETUP_REQUIRED, paidUnapproved.status)

        val fakeBlocked = GlobalMarketingComplianceGuard.evaluate(
            MarketingActionRequest(usesOfficialApiOrOAuth = true, postsLast24Hours = 0, usesFakeAccountsOrReviews = true)
        )
        assertFalse(fakeBlocked.permitted)
        assertEquals(CeoTaskStatus.BLOCKED, fakeBlocked.status)

        val validOrganic = GlobalMarketingComplianceGuard.evaluate(
            MarketingActionRequest(usesOfficialApiOrOAuth = true, postsLast24Hours = 1, maxPostsPer24Hours = 5, includesPaidSpendInr = 0.0)
        )
        assertTrue(validOrganic.permitted)
    }

    @Test
    fun projectQueue_andSynthesize24sMission70FilmScore() {
        assertEquals(15, ProductionDepartment.entries.size)
        val tmp = Files.createTempDirectory("m70_queue").toFile()
        try {
            val store = AutonomousProjectQueueStore(tmp)
            val rec = AutonomousProjectRecord(
                projectId = "M70_ADYA_DAWN_OVER_ODISHA",
                title = "Adya: Dawn Over Odisha",
                department = ProductionDepartment.SHORT_FILMS,
                status = CeoTaskStatus.AUTOMATED_TEST_PASSED,
                assignedEngineers = (1..24).toList(),
                currentStage = "20/20 Local Verification Complete (Device Playback Blocked)",
                completedTasks = 16,
                totalTasks = 24,
                checkpointFile = "checkpoints/eng_24_checkpoint.json",
                outputFiles = listOf("adya_dawn_over_odisha_m70_ai_film.mp4"),
                validationSummary = "16/24 engineers verified locally; ₹0.00 cost",
                blockers = listOf("No Android Emulator/device attached", "No free GPU video/TTS server connected"),
                costInr = 0.0
            )
            store.saveProject(rec)
            val loaded = store.loadAll()
            assertEquals(1, loaded.size)
            assertEquals(66, loaded.first().progressPercent)
        } finally {
            tmp.deleteRecursively()
        }

        // Synthesize genuine 24-second original stereo score WAV for Mission 70 Short Film
        val filmProofDir = File(System.getProperty("user.dir"), "../proof/mission70_film").canonicalFile.apply { mkdirs() }
        val song = AudioDspSynthesisEngine.composeProceduralArrangement(
            title = "Adya Dawn Over Odisha (Film Score)",
            genre = MusicGenre.BOLLYWOOD,
            mood = SongMood.UPLIFTING,
            language = SongLanguage.HINDI,
            vocalStyle = VocalStyle.INSTRUMENTAL_ONLY,
            bpmOverride = 100,
            totalBars = 10,
            seed = 7024
        )
        val pcm = AudioDspSynthesisEngine.renderSongToPcm(song, sampleRate = 44100)
        val wav = AudioDspSynthesisEngine.writeWav16BitStereo(pcm, File(filmProofDir, "adya_dawn_over_odisha_score_24s.wav"))
        val ver = AudioDspSynthesisEngine.verifyWavFile(wav)
        assertTrue("WAV header must be valid", ver.headerValid)
        assertTrue("WAV must be non-silent", ver.isNonSilent)
        assertEquals("Zero clipped samples required", 0L, ver.clippedSamples)
        assertTrue("Duration must be >= 23.0s, got ${ver.durationMs}ms", ver.durationMs >= 23_000L)
    }
}
