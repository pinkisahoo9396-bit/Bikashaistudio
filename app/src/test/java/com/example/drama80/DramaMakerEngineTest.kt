package com.example.drama80

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], manifest = Config.NONE)
class DramaMakerEngineTest {

    @Test
    fun defaultSeriesProject_buildsValidCastAndEpisodeScaffold() {
        val series = DramaMakerEngine.defaultSeriesProject(
            title = "Monsoon Letters",
            genre = DramaGenre.ODIA_HERITAGE,
            tone = DramaTone.HEARTFELT,
            language = DramaLanguage.ODIA,
            format = DramaFormat.MINI_EPISODE
        )
        assertEquals("Monsoon Letters", series.title)
        assertEquals(3, series.characters.size)
        assertEquals(1, series.episodes.size)
        val ep = series.episodes.first()
        assertEquals(DramaFormat.MINI_EPISODE.targetScenes, ep.scenes.size)
        assertTrue(ep.scenes.last().isCliffhangerBeat)
        assertEquals("LOCAL_BLUEPRINT", ep.generatedBySource)
    }

    @Test
    fun buildStructuredEpisodeScaffold_supportsVerticalShortAndWebSeries() {
        val shortEp = DramaMakerEngine.buildStructuredEpisodeScaffold(
            seriesTitle = "Midnight Echo",
            logline = "A voicemail from tomorrow.",
            genre = DramaGenre.ROMANTIC_THRILLER,
            tone = DramaTone.SUSPENSEFUL,
            language = DramaLanguage.HINDI,
            format = DramaFormat.VERTICAL_SHORT,
            cliffhangerStyle = CliffhangerStyle.UNANSWERED_CALL,
            episodeNumber = 2,
            characters = DramaMakerEngine.defaultCastFor(DramaGenre.ROMANTIC_THRILLER, DramaLanguage.HINDI)
        )
        assertEquals(3, shortEp.scenes.size)
        assertEquals(2, shortEp.episodeNumber)
        assertTrue(shortEp.scenes.last().isCliffhangerBeat)
        assertTrue(shortEp.estimatedRuntimeSec > 0)
    }

    @Test
    fun analyzeEpisodeTension_scoresEscalatingArcHighly() {
        val ep = DramaMakerEngine.buildStructuredEpisodeScaffold(
            seriesTitle = "Iron Courtyard",
            logline = "Two brothers fight over one ledger.",
            genre = DramaGenre.FAMILY_SAGA,
            tone = DramaTone.HIGH_TENSION,
            language = DramaLanguage.ENGLISH,
            format = DramaFormat.TV_SERIAL,
            cliffhangerStyle = CliffhangerStyle.BETRAYAL_TWIST,
            episodeNumber = 1,
            characters = DramaMakerEngine.defaultCastFor(DramaGenre.FAMILY_SAGA, DramaLanguage.ENGLISH)
        )
        val audit = DramaMakerEngine.analyzeEpisodeTension(ep)
        assertEquals(5, audit.totalScenes)
        assertTrue(audit.hasCliffhangerEnding)
        assertTrue(audit.peakTension >= 0.90f)
        assertTrue(audit.characterLineCounts.size >= 2)
        assertTrue(audit.readinessScore >= 90)
        assertTrue(audit.tensionCurve.last() >= audit.tensionCurve.first())
    }

    @Test
    fun formatStandardScreenplay_containsHeadersSluglinesAndCliffhanger() {
        val series = DramaMakerEngine.defaultSeriesProject(
            title = "Quiet Harbor",
            genre = DramaGenre.CRIME_NOIR,
            language = DramaLanguage.HINGLISH
        )
        val script = DramaMakerEngine.formatStandardScreenplay(series, series.episodes.first())
        assertTrue(script.contains("TITLE: QUIET HARBOR"))
        assertTrue(script.contains("EPISODE 1:"))
        assertTrue(script.contains("CLIFFHANGER"))
        assertTrue(script.contains("END OF EPISODE 1"))
    }

    @Test
    fun formatDramaSrt_producesMonotonicTimestamps() {
        val ep = DramaMakerEngine.defaultSeriesProject().episodes.first()
        val srt = DramaMakerEngine.formatDramaSrt(ep)
        assertTrue(srt.contains("00:00:02,000 -->"))
        val cueLines = srt.lines().filter { it.contains(" --> ") }
        assertTrue(cueLines.size >= ep.scenes.sumOf { it.dialogueLines.size })
        assertEquals("00:01:05,250", DramaMakerEngine.formatSrtTime(65_250L))
    }

    @Test
    fun formatDirectorShotList_createsEstablishingAndDialogueShots() {
        val ep = DramaMakerEngine.defaultSeriesProject().episodes.first()
        val shots = DramaMakerEngine.formatDirectorShotList(ep)
        val expectedCount = ep.scenes.size + ep.scenes.sumOf { it.dialogueLines.size }
        assertEquals(expectedCount, shots.size)
        assertEquals("S1A", shots.first().shotCode)
    }

    @Test
    fun libraryStore_savesLoadsDeletesAndSanitizesPathTraversal() {
        val tempDir = Files.createTempDirectory("drama80_test").toFile()
        try {
            val store = DramaMakerLibraryStore(tempDir)
            val original = DramaMakerEngine.defaultSeriesProject(
                title = "Puri Dusk",
                genre = DramaGenre.ODIA_HERITAGE,
                language = DramaLanguage.ODIA
            ).copy(id = "../../evil_id")

            val savedFile = store.saveSeries(original)
            assertTrue(savedFile.canonicalPath.startsWith(tempDir.canonicalPath))

            val loaded = store.loadAllSeries()
            assertEquals(1, loaded.size)
            assertEquals("Puri Dusk", loaded.first().title)
            assertEquals(DramaLanguage.ODIA, loaded.first().language)
            assertEquals(original.characters.size, loaded.first().characters.size)
            assertEquals(original.episodes.size, loaded.first().episodes.size)

            assertTrue(store.deleteSeries(loaded.first().id))
            assertFalse(store.deleteSeries("does_not_exist"))
            assertTrue(store.loadAllSeries().isEmpty())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun addBlankScene_andToggleCliffhanger_updateEpisodeStateCleanly() {
        val ep = DramaMakerEngine.defaultSeriesProject().episodes.first()
        val withNew = DramaMakerEngine.addBlankScene(ep, defaultSpeaker = "Ananya")
        assertEquals(ep.scenes.size + 1, withNew.scenes.size)
        val added = withNew.scenes.last()
        assertEquals(withNew.scenes.size, added.sceneNumber)
        assertEquals("Ananya", added.dialogueLines.first().speaker)
        assertFalse(added.isCliffhangerBeat)

        val toggled = DramaMakerEngine.toggleCliffhangerScene(withNew, added.id)
        assertTrue(toggled.scenes.last().isCliffhangerBeat)
        val toggledBack = DramaMakerEngine.toggleCliffhangerScene(toggled, added.id)
        assertFalse(toggledBack.scenes.last().isCliffhangerBeat)
    }

    @Test
    fun moveScene_reordersAndRenumbersWithBoundaryGuard() {
        val ep = DramaMakerEngine.defaultSeriesProject().episodes.first()
        val firstId = ep.scenes[0].id
        val secondId = ep.scenes[1].id

        // Out-of-bounds move is a safe no-op
        assertEquals(firstId, DramaMakerEngine.moveScene(ep, 0, -1).scenes[0].id)
        assertEquals(ep.scenes.last().id, DramaMakerEngine.moveScene(ep, ep.scenes.lastIndex, +1).scenes.last().id)

        val swapped = DramaMakerEngine.moveScene(ep, 0, +1)
        assertEquals(secondId, swapped.scenes[0].id)
        assertEquals(firstId, swapped.scenes[1].id)
        assertEquals((1..swapped.scenes.size).toList(), swapped.scenes.map { it.sceneNumber })
    }

    @Test
    fun libraryStore_saveExportAndListExportsConfined() {
        val tempDir = Files.createTempDirectory("drama80_export_test").toFile()
        try {
            val store = DramaMakerLibraryStore(tempDir)
            val saved = store.saveExport("../../escape_attempt.fountain", "TITLE: TEST")
            assertTrue(saved.canonicalPath.startsWith(tempDir.canonicalPath))
            assertTrue(saved.exists())
            val listed = store.listExports()
            assertEquals(1, listed.size)
            assertEquals(saved.name, listed.first().name)
            assertEquals("TITLE: TEST", saved.readText(Charsets.UTF_8))
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
