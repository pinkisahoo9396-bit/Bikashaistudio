package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.example.data.firestore.FirestoreMovieProject
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.UUID

class ProjectRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun saveProject_authenticatedOwner_createsAndPersistsRecentProject() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val repository = ProjectRepository(firestore, auth)
        val projectId = "proj_${UUID.randomUUID().toString().replace("-", "").take(10)}"

        val draft = FirestoreMovieProject(
            id = projectId,
            projectId = projectId,
            title = "QUANTUM KASHI 2099",
            genre = "Science Fiction",
            visualStyle = "Hollywood Nolan IMAX 70mm",
            synopsis = "A cosmic sci-fi thriller shot across dimensions.",
            videoQuality = "4K UHD Master",
            status = "Active Production",
            durationMinutes = 142L,
            completionPercent = 45L,
            scenesCount = 32L,
            director = "Bikash Kumar Naik",
            language = "Hindi + English"
        )

        val saveResult = withTimeout(DEFAULT_TIMEOUT_MS) { repository.saveProject(draft) }
        assertTrue("Expected saveProject success: ${saveResult.exceptionOrNull()}", saveResult.isSuccess)

        val saved = saveResult.getOrThrow()
        assertEquals(aliceUid, saved.userId)
        assertEquals(projectId, saved.projectId)

        val fetched = withTimeout(DEFAULT_TIMEOUT_MS) { repository.getProjectById(projectId).getOrThrow() }
        assertNotNull(fetched)
        assertEquals("QUANTUM KASHI 2099", fetched?.title)
        assertEquals(45L, fetched?.completionPercent)
    }

    @Test
    fun saveProject_updateExistingProject_preservesCreatedAtAndUpdatesCompletion() = runBlocking {
        signInTestUser(ALICE_EMAIL)
        val repository = ProjectRepository(firestore, auth)
        val projectId = "proj_${UUID.randomUUID().toString().replace("-", "").take(10)}"

        val initial = FirestoreMovieProject(
            projectId = projectId,
            title = "NEON MONSOON",
            genre = "Cyberpunk Thriller",
            status = "Pre-Production",
            completionPercent = 15L,
            scenesCount = 12L,
            durationMinutes = 110L
        )
        withTimeout(DEFAULT_TIMEOUT_MS) { repository.saveProject(initial).getOrThrow() }

        val updated = initial.copy(
            status = "Post-VFX Master",
            completionPercent = 90L,
            scenesCount = 28L
        )
        val updateResult = withTimeout(DEFAULT_TIMEOUT_MS) { repository.saveProject(updated) }
        assertTrue("Expected update success: ${updateResult.exceptionOrNull()}", updateResult.isSuccess)

        val touchResult = withTimeout(DEFAULT_TIMEOUT_MS) { repository.touchProjectActivity(projectId) }
        assertTrue("Expected touchProjectActivity success", touchResult.isSuccess)

        val fetched = withTimeout(DEFAULT_TIMEOUT_MS) { repository.getProjectById(projectId).getOrThrow() }
        assertEquals("Post-VFX Master", fetched?.status)
        assertEquals(90L, fetched?.completionPercent)
        assertEquals(28L, fetched?.scenesCount)
    }

    @Test
    fun observeRecentProjects_authenticatedOwner_emitsRealtimeUpdates() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val repository = ProjectRepository(firestore, auth)
        val projectId = "proj_${UUID.randomUUID().toString().replace("-", "").take(10)}"

        withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.saveProject(
                FirestoreMovieProject(
                    projectId = projectId,
                    title = "SOLARIS CHRONICLES",
                    genre = "Science Fiction",
                    status = "Storyboarding",
                    completionPercent = 60L,
                    scenesCount = 20L
                )
            ).getOrThrow()
        }

        val emitted = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeRecentProjects(aliceUid).first { list ->
                list.any { it.projectId == projectId }
            }
        }
        assertEquals("SOLARIS CHRONICLES", emitted.first { it.projectId == projectId }.title)
    }

    @Test
    fun deleteProject_authenticatedOwner_removesDocumentFromFirestore() = runBlocking {
        signInTestUser(ALICE_EMAIL)
        val repository = ProjectRepository(firestore, auth)
        val projectId = "proj_${UUID.randomUUID().toString().replace("-", "").take(10)}"

        withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.saveProject(
                FirestoreMovieProject(
                    projectId = projectId,
                    title = "TEMPORARY CUT",
                    status = "Pre-Production"
                )
            ).getOrThrow()
        }

        val deleteResult = withTimeout(DEFAULT_TIMEOUT_MS) { repository.deleteProject(projectId) }
        assertTrue("Expected deleteProject success", deleteResult.isSuccess)

        val fetched = withTimeout(DEFAULT_TIMEOUT_MS) { repository.getProjectById(projectId).getOrThrow() }
        assertNull(fetched)
    }

    @Test
    fun crossUserRead_bobCannotReadAliceProject_failsWithPermissionDenied() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val aliceRepo = ProjectRepository(firestore, auth)
        val projectId = "proj_${UUID.randomUUID().toString().replace("-", "").take(10)}"

        withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.saveProject(
                FirestoreMovieProject(
                    projectId = projectId,
                    title = "ALICE CONFIDENTIAL SCRIPT"
                )
            ).getOrThrow()
        }

        signInTestUser(BOB_EMAIL)
        try {
            withTimeout(DEFAULT_TIMEOUT_MS) {
                firestore.collection("users")
                    .document(aliceUid)
                    .collection("projects")
                    .document(projectId)
                    .get()
                    .await()
            }
            fail("Expected PERMISSION_DENIED when Bob reads Alice's project")
        } catch (ex: Exception) {
            val firestoreEx = ex.unwrapFirestoreException()
            assertNotNull("Expected FirebaseFirestoreException, got $ex", firestoreEx)
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreEx?.code)
        }
    }

    @Test
    fun observeRecentProjects_unauthenticatedUser_failsAndDirectFirestoreQueryDenied() = runBlocking {
        auth.signOut()
        val repository = ProjectRepository(firestore, auth)

        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                repository.observeRecentProjects("alice_fake_uid").first()
            }
            fail("Expected observeRecentProjects to fail while unauthenticated")
        } catch (_: IllegalStateException) {
            // Expected auth guard
        } catch (ex: Exception) {
            assertNotNull(ex)
        }

        try {
            withTimeout(DEFAULT_TIMEOUT_MS) {
                firestore.collection("users")
                    .document("alice_fake_uid")
                    .collection("projects")
                    .get()
                    .await()
            }
            fail("Expected PERMISSION_DENIED for unauthenticated direct Firestore query")
        } catch (ex: Exception) {
            val firestoreEx = ex.unwrapFirestoreException()
            assertNotNull("Expected FirebaseFirestoreException, got $ex", firestoreEx)
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreEx?.code)
        }
    }

    private companion object {
        const val ALICE_EMAIL = "director.alice.proj@test.com"
        const val BOB_EMAIL = "editor.bob.proj@test.com"
        const val DEFAULT_TIMEOUT_MS = 5000L
        const val FLOW_TIMEOUT_MS = 3000L
    }
}
