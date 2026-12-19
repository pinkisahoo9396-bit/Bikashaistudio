package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.example.data.firestore.FirestoreScriptDraft
import com.example.data.firestore.ScriptActStructure
import com.example.data.firestore.ScriptSceneBeat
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

class ScriptDraftRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun saveDraft_authenticatedOwner_createsAndPersistsStructuredScreenplayDraft() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val repository = ScriptDraftRepository(firestore, auth)
        val draftId = "draft_${UUID.randomUUID().toString().replace("-", "").take(10)}"

        val draft = sampleDraft(draftId = draftId, title = "KASHI QUANTUM PARADOX")
        val saveResult = withTimeout(DEFAULT_TIMEOUT_MS) { repository.saveDraft(draft) }
        assertTrue("Expected saveDraft success: ${saveResult.exceptionOrNull()}", saveResult.isSuccess)

        val saved = saveResult.getOrThrow()
        assertEquals(aliceUid, saved.userId)
        assertEquals(draftId, saved.draftId)
        assertEquals("Draft", saved.status)
        assertEquals(2L, saved.actsCount)

        val fetched = withTimeout(DEFAULT_TIMEOUT_MS) { repository.getDraftById(draftId).getOrThrow() }
        assertNotNull(fetched)
        assertEquals("KASHI QUANTUM PARADOX", fetched?.title)
        assertEquals(2, fetched?.acts?.size)
        assertEquals("EXT. DASHASHWAMEDH GHAT - DAWN", fetched?.acts?.first()?.scenes?.first()?.slugline)
    }

    @Test
    fun saveDraft_updateExistingDraft_preservesCreatedAtAndUpdatesStatus() = runBlocking {
        signInTestUser(ALICE_EMAIL)
        val repository = ScriptDraftRepository(firestore, auth)
        val draftId = "draft_${UUID.randomUUID().toString().replace("-", "").take(10)}"

        val initial = sampleDraft(draftId = draftId, title = "NEON MONSOON DRAFT 1")
        withTimeout(DEFAULT_TIMEOUT_MS) { repository.saveDraft(initial).getOrThrow() }

        val updated = initial.copy(
            title = "NEON MONSOON: LOCKED OUTLINE",
            status = "Refined"
        )
        val updateResult = withTimeout(DEFAULT_TIMEOUT_MS) { repository.saveDraft(updated) }
        assertTrue("Expected draft update success: ${updateResult.exceptionOrNull()}", updateResult.isSuccess)

        val statusResult = withTimeout(DEFAULT_TIMEOUT_MS) { repository.updateDraftStatus(draftId, "Sent to Studio") }
        assertTrue("Expected updateDraftStatus success", statusResult.isSuccess)

        val fetched = withTimeout(DEFAULT_TIMEOUT_MS) { repository.getDraftById(draftId).getOrThrow() }
        assertEquals("NEON MONSOON: LOCKED OUTLINE", fetched?.title)
        assertEquals("Sent to Studio", fetched?.status)
    }

    @Test
    fun observeDrafts_authenticatedOwner_emitsRealtimeUpdates() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val repository = ScriptDraftRepository(firestore, auth)
        val draftId = "draft_${UUID.randomUUID().toString().replace("-", "").take(10)}"

        withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.saveDraft(sampleDraft(draftId = draftId, title = "SOLARIS ACT STRUCTURE")).getOrThrow()
        }

        val emitted = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeDrafts(aliceUid).first { list ->
                list.any { it.draftId == draftId }
            }
        }
        assertEquals("SOLARIS ACT STRUCTURE", emitted.first { it.draftId == draftId }.title)
    }

    @Test
    fun deleteDraft_authenticatedOwner_removesDraftDocument() = runBlocking {
        signInTestUser(ALICE_EMAIL)
        val repository = ScriptDraftRepository(firestore, auth)
        val draftId = "draft_${UUID.randomUUID().toString().replace("-", "").take(10)}"

        withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.saveDraft(sampleDraft(draftId = draftId, title = "TEMP OUTLINE")).getOrThrow()
        }

        val deleteResult = withTimeout(DEFAULT_TIMEOUT_MS) { repository.deleteDraft(draftId) }
        assertTrue("Expected deleteDraft success", deleteResult.isSuccess)

        val fetched = withTimeout(DEFAULT_TIMEOUT_MS) { repository.getDraftById(draftId).getOrThrow() }
        assertNull(fetched)
    }

    @Test
    fun autoSaveScriptContent_createsNewDraftAndPartialUpdatesScriptBody() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val repository = ScriptDraftRepository(firestore, auth)

        val initialBody = """
            INT. VARANASI OBSERVATORY - NIGHT

            Rain lashes the domed skylight.

                    DR. AARAV
                The chronometer just reversed polarity.
        """.trimIndent()

        val createResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.autoSaveScriptContent(
                draftId = null,
                title = "CHRONOMETER NIGHT",
                scriptBody = initialBody,
                projectId = "proj-mayaavi-01"
            )
        }
        assertTrue("Expected autoSave create success: ${createResult.exceptionOrNull()}", createResult.isSuccess)
        val created = createResult.getOrThrow()
        assertEquals(aliceUid, created.userId)
        assertEquals("CHRONOMETER NIGHT", created.title)
        assertEquals(initialBody, created.scriptBody)
        assertTrue("Expected extracted scene beat from slugline", created.acts.isNotEmpty())

        val updatedBody = "$initialBody\n\nCUT TO:\n\nEXT. DASHASHWAMEDH GHAT - DAWN\n\nGolden fog rises."
        val updateResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.autoSaveScriptContent(
                draftId = created.resolvedId(),
                title = "CHRONOMETER NIGHT: REV 2",
                scriptBody = updatedBody,
                projectId = "proj-mayaavi-01"
            )
        }
        assertTrue("Expected autoSave partial update success: ${updateResult.exceptionOrNull()}", updateResult.isSuccess)

        val fetched = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.getDraftById(created.resolvedId()).getOrThrow()
        }
        assertNotNull(fetched)
        assertEquals("CHRONOMETER NIGHT: REV 2", fetched?.title)
        assertEquals(updatedBody, fetched?.scriptBody)
        assertEquals(created.acts.size, fetched?.acts?.size)
    }

    @Test
    fun crossUserRead_bobCannotReadAliceDraft_failsWithPermissionDenied() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val aliceRepo = ScriptDraftRepository(firestore, auth)
        val draftId = "draft_${UUID.randomUUID().toString().replace("-", "").take(10)}"

        withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.saveDraft(sampleDraft(draftId = draftId, title = "SECRET DRAFT")).getOrThrow()
        }

        signInTestUser(BOB_EMAIL)
        try {
            withTimeout(DEFAULT_TIMEOUT_MS) {
                firestore.collection("users")
                    .document(aliceUid)
                    .collection("script_drafts")
                    .document(draftId)
                    .get()
                    .await()
            }
            fail("Expected PERMISSION_DENIED when Bob reads Alice's script draft")
        } catch (ex: Exception) {
            val firestoreEx = ex.unwrapFirestoreException()
            assertNotNull("Expected FirebaseFirestoreException, got $ex", firestoreEx)
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreEx?.code)
        }
    }

    @Test
    fun observeDrafts_unauthenticatedUser_failsAndDirectFirestoreQueryDenied() = runBlocking {
        auth.signOut()
        val repository = ScriptDraftRepository(firestore, auth)

        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                repository.observeDrafts("alice_unauth_uid").first()
            }
            fail("Expected observeDrafts to fail when unauthenticated")
        } catch (_: IllegalStateException) {
            // Expected auth guard
        } catch (ex: Exception) {
            assertNotNull(ex)
        }

        try {
            withTimeout(DEFAULT_TIMEOUT_MS) {
                firestore.collection("users")
                    .document("alice_unauth_uid")
                    .collection("script_drafts")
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

    private fun sampleDraft(draftId: String, title: String): FirestoreScriptDraft {
        return FirestoreScriptDraft(
            id = draftId,
            draftId = draftId,
            projectId = "proj-mayaavi-01",
            title = title,
            prompt = "A physicist uncovers an ancient temporal portal beneath Varanasi.",
            genre = "Science Fiction",
            visualStyle = "Hollywood Nolan IMAX 70mm",
            language = "Hindi + English",
            logline = "When time fractures beneath the sacred ghats, one physicist races to seal the rift.",
            theme = "Memory vs Destiny",
            targetDurationMinutes = 135L,
            characterRoster = listOf("DR. AARAV", "INSPECTOR KAVYA"),
            acts = listOf(
                ScriptActStructure(
                    actNumber = 1,
                    actTitle = "ACT I: THE RIFT",
                    summary = "Initial anomaly detection along the Ganges.",
                    scenes = listOf(
                        ScriptSceneBeat(
                            sceneNumber = 1,
                            slugline = "EXT. DASHASHWAMEDH GHAT - DAWN",
                            summary = "Gravitational sensors spike as bells toll.",
                            characters = listOf("DR. AARAV"),
                            cameraNote = "IMAX wide anamorphic push-in",
                            audioCue = "Low brass sub-bass",
                            estimatedDurationSec = 75
                        )
                    )
                ),
                ScriptActStructure(
                    actNumber = 2,
                    actTitle = "ACT II: ENTANGLEMENT",
                    summary = "Investigating the subterranean clockwork chamber.",
                    scenes = listOf(
                        ScriptSceneBeat(
                            sceneNumber = 2,
                            slugline = "INT. UNDERGROUND VAULT - NIGHT",
                            summary = "Aarav and Kavya decode inscribed equations.",
                            characters = listOf("DR. AARAV", "INSPECTOR KAVYA"),
                            cameraNote = "Slow circular 360 dolly",
                            audioCue = "Chronometer ticking",
                            estimatedDurationSec = 110
                        )
                    )
                )
            ),
            status = "Draft"
        )
    }

    private companion object {
        const val ALICE_EMAIL = "director.alice.script@test.com"
        const val BOB_EMAIL = "editor.bob.script@test.com"
        const val DEFAULT_TIMEOUT_MS = 5000L
        const val FLOW_TIMEOUT_MS = 3000L
    }
}
