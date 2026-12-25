package com.example.globalstudio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.io.path.createTempDirectory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MicroDramaFormatsTest {

    @Test
    fun generatesAudioAndVerticalShortDramaBlueprintsAndBlocksExplicit() {
        val audioBp = MicroDramaBlueprintGenerator.generateSeriesBlueprint(
            title = "Raat Ka Rahasya",
            genre = "Suspense",
            format = MicroDramaFormatType.AUDIO_SERIAL_DRAMA,
            primaryLanguage = "hi",
            totalEpisodes = 40
        ).getOrThrow()
        assertEquals("AUDIO_ONLY", audioBp.format.aspectRatio)
        assertEquals(180, audioBp.format.defaultEpisodeSeconds)
        assertEquals(5, audioBp.episodesPreview.size)
        assertEquals(40, audioBp.totalPlannedEpisodes)

        val verticalBp = MicroDramaBlueprintGenerator.generateSeriesBlueprint(
            title = "Dil Ki Baazi",
            genre = "Family Drama",
            format = MicroDramaFormatType.VERTICAL_SHORT_DRAMA,
            primaryLanguage = "hi",
            totalEpisodes = 60
        ).getOrThrow()
        assertEquals("9:16", verticalBp.format.aspectRatio)
        assertEquals(75, verticalBp.format.defaultEpisodeSeconds)

        val blocked = MicroDramaBlueprintGenerator.generateSeriesBlueprint(
            title = "Explicit porn drama",
            genre = "Adult",
            format = MicroDramaFormatType.VERTICAL_SHORT_DRAMA
        )
        assertFalse(blocked.isSuccess)
    }

    @Test
    fun blueprintStorePersistsAcrossReloads() {
        val dir = createTempDirectory("micro_drama_store").toFile()
        try {
            val store = MicroDramaBlueprintStore(dir)
            val bp = MicroDramaBlueprintGenerator.generateSeriesBlueprint(
                title = "Maya Nagari",
                genre = "Mystery",
                format = MicroDramaFormatType.HYBRID_AUDIO_VISUAL_DRAMA,
                primaryLanguage = "or",
                totalEpisodes = 30
            ).getOrThrow()
            store.saveBlueprint(bp)
            val reloaded = store.loadAll()
            assertEquals(1, reloaded.size)
            assertEquals("Maya Nagari", reloaded.first().title)
            assertEquals(MicroDramaFormatType.HYBRID_AUDIO_VISUAL_DRAMA, reloaded.first().format)
            assertTrue(reloaded.first().episodesPreview.first().openingHook.contains("Episode 1"))
            val afterDelete = store.deleteBlueprint(bp.seriesId)
            assertTrue(afterDelete.isEmpty())
            assertTrue(store.loadAll().isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }
}
