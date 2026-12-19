package com.example

import com.example.data.local.EngineProjectStateEntity
import com.example.data.models.SUPREME_20_ENGINES
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@RunWith(JUnit4::class)
class EnginePersistenceUnitTest {

    @Test
    fun testAll20EnginesDefined() {
        assertEquals("There must be exactly 20 Supreme Cinema Engines defined", 20, SUPREME_20_ENGINES.size)
        val engineNumbers = SUPREME_20_ENGINES.map { it.engineNumber }.sorted()
        assertEquals((1..20).toList(), engineNumbers)
    }

    @Test
    fun testEngineProjectStateEntityCreation() {
        val state = EngineProjectStateEntity(
            projectId = "proj-mayaavi-01",
            engineNumber = 1,
            engineTitle = "AI Director",
            status = "Ready",
            inputPrompt = "Direct an anamorphic opening sequence",
            outputLog = "Sequence generated at 4K resolution",
            parametersJson = "{\"lighting\": \"chiaroscuro\"}",
            progress = 1.0f,
            executionCount = 3,
            lastUpdatedTimestamp = 1700000000L,
            isSyncedToFirestore = true
        )

        assertEquals("proj-mayaavi-01", state.projectId)
        assertEquals(1, state.engineNumber)
        assertEquals("AI Director", state.engineTitle)
        assertEquals("Ready", state.status)
        assertEquals(3, state.executionCount)
        assertTrue(state.isSyncedToFirestore)
    }

    @Test
    fun testDefaultSyncStateIsUnsynced() {
        val state = EngineProjectStateEntity(
            projectId = "proj-test-offline",
            engineNumber = 12,
            engineTitle = "AI Video Generator"
        )

        assertFalse(state.isSyncedToFirestore)
        assertEquals("Idle", state.status)
        assertEquals(0, state.executionCount)
    }

    @Test
    fun testFirestoreMovieProjectDefaults() {
        val firestoreProject = com.example.data.firestore.FirestoreMovieProject(
            id = "proj-mayaavi-01",
            userId = "user_test",
            projectId = "proj-mayaavi-01",
            title = "MAYAAVI 2049",
            genre = "Cyberpunk Neo-Noir Sci-Fi",
            visualStyle = "Blade Runner 2049 Deakins Anamorphic",
            synopsis = "A memory architect uncovers an anomalous neural sequence.",
            videoQuality = "8K VistaVision Raw",
            status = "Post-Production Master",
            durationMinutes = 142L,
            completionPercent = 88L,
            scenesCount = 42L,
            director = "Bikash Kumar Naik",
            language = "Hindi / English IMAX Dub"
        )

        assertEquals("MAYAAVI 2049", firestoreProject.title)
        assertEquals(142L, firestoreProject.durationMinutes)
        assertEquals(88L, firestoreProject.completionPercent)
        assertEquals("Bikash Kumar Naik", firestoreProject.director)
        assertEquals("8K VistaVision Raw", firestoreProject.videoQuality)
    }

    @Test
    fun testMovieProjectToFirestoreConversion() {
        val domainProject = com.example.data.models.MovieProject(
            id = "proj-kalki-chronicles",
            title = "KALKI CHRONICLES: CHAPTER I",
            genre = "Mythological Cyber Sci-Fi",
            language = "Pan-India Multi-Lingual",
            durationMinutes = 158,
            visualStyle = "Dune IMAX Arri Alexa 65",
            videoQuality = "4K UHD Master",
            status = "Principal Photography",
            scenesCount = 54,
            completionPercent = 65,
            lastEdited = "2 hours ago",
            synopsis = "A futuristic cinematic re-telling set across 2828 AD Neo-Kashi.",
            director = "Bikash Cinema Lab"
        )

        val firestoreProject = com.example.data.firestore.FirestoreMovieProject(
            id = domainProject.id,
            userId = "test_user_id",
            projectId = domainProject.id,
            title = domainProject.title,
            genre = domainProject.genre,
            visualStyle = domainProject.visualStyle,
            synopsis = domainProject.synopsis,
            videoQuality = domainProject.videoQuality,
            status = domainProject.status,
            durationMinutes = domainProject.durationMinutes.toLong(),
            completionPercent = domainProject.completionPercent.toLong(),
            scenesCount = domainProject.scenesCount.toLong(),
            director = domainProject.director,
            language = domainProject.language
        )

        assertEquals(domainProject.title, firestoreProject.title)
        assertEquals(domainProject.durationMinutes.toLong(), firestoreProject.durationMinutes)
        assertEquals(domainProject.completionPercent.toLong(), firestoreProject.completionPercent)
        assertEquals(domainProject.scenesCount.toLong(), firestoreProject.scenesCount)
    }
}

