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
class GlobalCinemaDramaEngineTest {

    @Test
    fun catalogsCover9KDramaGenres10Formats7LanguagesAnd14Agents() {
        assertEquals(9, KoreanDramaGenre.entries.size)
        assertEquals(10, GlobalProductionFormat.entries.size)
        assertEquals(7, GlobalLanguage.entries.size)
        assertEquals(14, GlobalCinemaAgentRole.entries.size)
    }

    @Test
    fun createsOriginalKDramaAndBlocksExplicitAndPersistsAtomically() {
        val bp = GlobalCinemaDramaEngine.createProjectBlueprint(
            title = "Moonlight Across Seoul",
            format = GlobalProductionFormat.KOREAN_DRAMA,
            kDramaGenre = KoreanDramaGenre.FANTASY,
            primaryLanguage = GlobalLanguage.KOREAN,
            aspectRatioOverride = "16:9",
            seasonNumber = 1,
            totalEpisodes = 16
        ).getOrThrow()
        assertEquals("16:9", bp.aspectRatio)
        assertEquals(16, bp.totalEpisodes)
        assertEquals(4, bp.episodesPreview.size)
        assertEquals(7, bp.subtitleLanguages.size)
        assertTrue(bp.originalityAttestation.contains("NO_EXISTING_SHOW"))

        val blocked = GlobalCinemaDramaEngine.createProjectBlueprint(
            title = "Explicit porn thriller",
            format = GlobalProductionFormat.KOREAN_DRAMA
        )
        assertFalse(blocked.isSuccess)

        val dir = createTempDirectory("global_cinema_store").toFile()
        try {
            val store = GlobalCinemaDramaStore(dir)
            store.save(bp)
            val loaded = store.loadAll()
            assertEquals(1, loaded.size)
            assertEquals("Moonlight Across Seoul", loaded.first().title)
            assertEquals(KoreanDramaGenre.FANTASY, loaded.first().kDramaGenre)
            assertTrue(store.delete(bp.projectId).isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }
}
