package com.example.data.repository

import com.example.data.firestore.FirestoreScriptDraft
import com.example.data.firestore.OperationType
import com.example.data.firestore.SCRIPT_DRAFT_STATUS_OPTIONS
import com.example.data.firestore.ScriptActStructure
import com.example.data.firestore.ScriptSceneBeat
import com.example.data.firestore.handleFirestoreError
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Cloud Firestore repository for Script-to-Cinema screenplay structure drafts under:
 * `users/{userId}/script_drafts/{draftId}`
 *
 * Enforces Google Sign-In ownership checks, native Map/List serialization, server timestamps,
 * and immutable identity/creation fields matching `firestore.rules`.
 */
@Singleton
class ScriptDraftRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {

    fun currentUserIdOrNull(): String? = auth.currentUser?.uid

    private fun requireAuthenticatedUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Google Sign-In required to save or access screenplay drafts in Cloud Firestore.")
    }

    private fun draftsCollection(userId: String) =
        firestore.collection("users")
            .document(userId)
            .collection("script_drafts")

    /**
     * Observes real-time screenplay structure drafts ordered by `updatedAt DESC` for [userId].
     */
    fun observeDrafts(
        userId: String,
        limitCount: Long = 25L
    ): Flow<List<FirestoreScriptDraft>> = callbackFlow {
        val colPath = "users/$userId/script_drafts"
        if (auth.currentUser?.uid != userId) {
            close(IllegalStateException("Google Sign-In required to observe screenplay drafts."))
            return@callbackFlow
        }

        val registration = draftsCollection(userId)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(limitCount.coerceIn(1L, 50L))
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, colPath)
                    close(error)
                    return@addSnapshotListener
                }
                val drafts = snapshot?.toObjects(
                    FirestoreScriptDraft::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).orEmpty()
                trySend(drafts)
            }

        awaitClose {
            registration.remove()
        }
    }

    /**
     * Fetches a single screenplay draft document by ID.
     */
    suspend fun getDraftById(draftId: String): Result<FirestoreScriptDraft?> {
        val sanitizedId = sanitizeId(draftId)
        val uid = try {
            requireAuthenticatedUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docPath = "users/$uid/script_drafts/$sanitizedId"
        return try {
            val snap = draftsCollection(uid).document(sanitizedId).get().await()
            Result.success(
                snap.toObject(
                    FirestoreScriptDraft::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    /**
     * Saves a generated screenplay structure as a draft document in Cloud Firestore
     * (or updates an existing draft while keeping `userId`, `draftId`, and `createdAt` immutable).
     */
    suspend fun saveDraft(draft: FirestoreScriptDraft): Result<FirestoreScriptDraft> {
        val uid = try {
            requireAuthenticatedUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        val resolvedId = sanitizeId(
            draft.draftId.ifBlank { draft.id }.ifBlank {
                "draft_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            }
        )
        val docPath = "users/$uid/script_drafts/$resolvedId"
        val docRef = draftsCollection(uid).document(resolvedId)

        val normalizedTitle = draft.title.trim().ifBlank { "UNTITLED SCREENPLAY DRAFT" }.take(200)
        val normalizedPrompt = draft.prompt.trim().ifBlank { normalizedTitle }.take(4000)
        val normalizedGenre = draft.genre.trim().ifBlank { "Science Fiction" }.take(100)
        val normalizedVisualStyle = draft.visualStyle.trim().ifBlank { "Hollywood Nolan IMAX 70mm" }.take(100)
        val normalizedLanguage = draft.language.trim().ifBlank { "Hindi + English" }.take(80)
        val normalizedLogline = draft.logline.trim().ifBlank { normalizedPrompt.take(240) }.take(1200)
        val normalizedTheme = draft.theme.trim().take(600)
        val normalizedProjectId = draft.projectId.trim().take(128)
        val normalizedStatus = if (draft.status in SCRIPT_DRAFT_STATUS_OPTIONS) draft.status else "Draft"
        val normalizedModel = draft.modelUsed.trim().ifBlank { "gemini-3.8-flash" }.take(80)
        val normalizedRoster = draft.characterRoster
            .map { it.trim().take(80) }
            .filter { it.isNotEmpty() }
            .take(30)

        val normalizedActs = normalizeActs(draft.acts, normalizedLogline, normalizedRoster)
        val normalizedScriptBody = draft.scriptBody.take(MAX_SCRIPT_BODY_CHARS)
        val totalScenes = normalizedActs.sumOf { it.scenes.size }.coerceIn(1, 100)
        val clampedDuration = draft.targetDurationMinutes.coerceIn(1L, 300L)
        val actsCount = normalizedActs.size.toLong().coerceIn(1L, 10L)

        val actsMaps = normalizedActs.map { it.toFirestoreMap() }

        return try {
            val exists = docRef.get().await().exists()
            if (exists) {
                val updatePayload = hashMapOf<String, Any>(
                    "projectId" to normalizedProjectId,
                    "title" to normalizedTitle,
                    "prompt" to normalizedPrompt,
                    "genre" to normalizedGenre,
                    "visualStyle" to normalizedVisualStyle,
                    "language" to normalizedLanguage,
                    "logline" to normalizedLogline,
                    "theme" to normalizedTheme,
                    "targetDurationMinutes" to clampedDuration,
                    "actsCount" to actsCount,
                    "scenesCount" to totalScenes.toLong(),
                    "characterRoster" to normalizedRoster,
                    "acts" to actsMaps,
                    "scriptBody" to normalizedScriptBody,
                    "status" to normalizedStatus,
                    "modelUsed" to normalizedModel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "draftId" to resolvedId,
                    "projectId" to normalizedProjectId,
                    "title" to normalizedTitle,
                    "prompt" to normalizedPrompt,
                    "genre" to normalizedGenre,
                    "visualStyle" to normalizedVisualStyle,
                    "language" to normalizedLanguage,
                    "logline" to normalizedLogline,
                    "theme" to normalizedTheme,
                    "targetDurationMinutes" to clampedDuration,
                    "actsCount" to actsCount,
                    "scenesCount" to totalScenes.toLong(),
                    "characterRoster" to normalizedRoster,
                    "acts" to actsMaps,
                    "scriptBody" to normalizedScriptBody,
                    "status" to normalizedStatus,
                    "modelUsed" to normalizedModel,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }

            val saved = draft.copy(
                id = resolvedId,
                userId = uid,
                draftId = resolvedId,
                projectId = normalizedProjectId,
                title = normalizedTitle,
                prompt = normalizedPrompt,
                genre = normalizedGenre,
                visualStyle = normalizedVisualStyle,
                language = normalizedLanguage,
                logline = normalizedLogline,
                theme = normalizedTheme,
                targetDurationMinutes = clampedDuration,
                actsCount = actsCount,
                scenesCount = totalScenes.toLong(),
                characterRoster = normalizedRoster,
                acts = normalizedActs,
                scriptBody = normalizedScriptBody,
                status = normalizedStatus,
                modelUsed = normalizedModel
            )
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Auto-saves formatted film script text from the Script-to-Cinema editor into Cloud Firestore.
     * - If the draft already exists, performs a lightweight partial update on `title`, `scriptBody`,
     *   and `updatedAt` so existing AI-generated act structures and immutable `createdAt` remain intact.
     * - If the draft is brand-new, derives initial scene beats from Fountain/Hollywood sluglines and
     *   creates a validated FirestoreScriptDraft document.
     */
    suspend fun autoSaveScriptContent(
        draftId: String?,
        title: String,
        scriptBody: String,
        projectId: String = "",
        genre: String = "Science Fiction",
        visualStyle: String = "Hollywood Nolan IMAX 70mm",
        language: String = "Hindi + English"
    ): Result<FirestoreScriptDraft> {
        val uid = try {
            requireAuthenticatedUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        val normalizedTitle = title.trim().ifBlank { "UNTITLED FILM SCRIPT" }.take(200)
        val normalizedBody = scriptBody.take(MAX_SCRIPT_BODY_CHARS)
        val resolvedId = sanitizeId(
            draftId?.takeIf { it.isNotBlank() }
                ?: "draft_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        )
        val docPath = "users/$uid/script_drafts/$resolvedId"
        val docRef = draftsCollection(uid).document(resolvedId)

        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                val updatePayload = hashMapOf<String, Any>(
                    "title" to normalizedTitle,
                    "scriptBody" to normalizedBody,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
                val existing = snap.toObject(
                    FirestoreScriptDraft::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                val updated = (existing ?: FirestoreScriptDraft(
                    id = resolvedId,
                    userId = uid,
                    draftId = resolvedId,
                    projectId = projectId.trim().take(128)
                )).copy(
                    id = resolvedId,
                    userId = uid,
                    draftId = resolvedId,
                    title = normalizedTitle,
                    scriptBody = normalizedBody
                )
                Result.success(updated)
            } else {
                val extracted = extractBasicStructureFromScriptText(normalizedTitle, normalizedBody)
                val newDraft = FirestoreScriptDraft(
                    id = resolvedId,
                    userId = uid,
                    draftId = resolvedId,
                    projectId = projectId.trim().take(128),
                    title = normalizedTitle,
                    prompt = normalizedBody.trim().ifBlank { normalizedTitle }.take(4000),
                    genre = genre.trim().ifBlank { "Science Fiction" }.take(100),
                    visualStyle = visualStyle.trim().ifBlank { "Hollywood Nolan IMAX 70mm" }.take(100),
                    language = language.trim().ifBlank { "Hindi + English" }.take(80),
                    logline = extracted.logline,
                    theme = "Writer's Direct Screenplay",
                    targetDurationMinutes = extracted.estimatedMinutes.coerceIn(1L, 300L),
                    actsCount = 1L,
                    scenesCount = extracted.scenes.size.toLong().coerceIn(1L, 100L),
                    characterRoster = extracted.characters,
                    acts = listOf(
                        ScriptActStructure(
                            actNumber = 1,
                            actTitle = "ACT I: SCRIPT DRAFT",
                            summary = extracted.logline.take(500),
                            scenes = extracted.scenes
                        )
                    ),
                    scriptBody = normalizedBody,
                    status = "Draft",
                    modelUsed = "script-editor-autosave"
                )
                saveDraft(newDraft)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private data class ExtractedScriptMetadata(
        val logline: String,
        val characters: List<String>,
        val scenes: List<ScriptSceneBeat>,
        val estimatedMinutes: Long
    )

    private fun extractBasicStructureFromScriptText(title: String, body: String): ExtractedScriptMetadata {
        val lines = body.lines()
        val slugRegex = Regex("^(INT\\./EXT\\.|EXT\\./INT\\.|INT\\.|EXT\\.|I/E\\.)\\s+.+", RegexOption.IGNORE_CASE)
        val charRegex = Regex("^[A-Z][A-Z0-9 .'-]{1,28}(\\s*\\([^)]+\\))?$")
        val transitions = setOf("CUT TO:", "FADE IN:", "FADE OUT.", "FADE OUT:", "DISSOLVE TO:", "SMASH CUT TO:")

        val characters = linkedSetOf<String>()
        val scenes = mutableListOf<ScriptSceneBeat>()
        var currentSlug: String? = null
        val currentSummaryLines = mutableListOf<String>()

        fun flushScene() {
            val slug = currentSlug ?: return
            val summaryText = currentSummaryLines.joinToString(" ").trim()
                .ifBlank { "Scene scripted inside $slug" }
                .take(480)
            scenes.add(
                ScriptSceneBeat(
                    sceneNumber = scenes.size + 1,
                    slugline = slug.uppercase().take(200),
                    summary = summaryText,
                    characters = characters.take(6),
                    cameraNote = "Scripted framing",
                    audioCue = "Direct dialogue & ambience",
                    estimatedDurationSec = 60
                )
            )
            currentSummaryLines.clear()
        }

        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) continue
            when {
                slugRegex.matches(trimmed) -> {
                    flushScene()
                    currentSlug = trimmed
                }
                trimmed.uppercase() in transitions -> Unit
                charRegex.matches(trimmed) && !trimmed.endsWith(":") && !trimmed.startsWith("ACT ") -> {
                    val cleanName = trimmed.substringBefore("(").trim().take(60)
                    if (cleanName.length >= 2) characters.add(cleanName)
                }
                else -> {
                    if (currentSummaryLines.size < 3) {
                        currentSummaryLines.add(trimmed.replace(Regex("[*_]"), ""))
                    }
                }
            }
        }
        flushScene()

        val words = body.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        val estimatedMinutes = (words / 160L).coerceAtLeast(1L)
        val logline = lines.firstOrNull { it.trim().isNotBlank() && !slugRegex.matches(it.trim()) }
            ?.trim()
            ?.replace(Regex("[*_]"), "")
            ?.take(240)
            ?.ifBlank { title }
            ?: title

        val finalScenes = scenes.take(25).ifEmpty {
            listOf(
                ScriptSceneBeat(
                    sceneNumber = 1,
                    slugline = "INT. STUDIO STAGE - NIGHT",
                    summary = logline.take(480),
                    characters = characters.take(4),
                    cameraNote = "Scripted opening shot",
                    audioCue = "Ambient dialogue bed",
                    estimatedDurationSec = 60
                )
            )
        }
        return ExtractedScriptMetadata(
            logline = logline.ifBlank { title }.take(1200),
            characters = characters.take(30).toList(),
            scenes = finalScenes,
            estimatedMinutes = estimatedMinutes
        )
    }

    /**
     * Updates the lifecycle status of a saved draft (`Draft`, `Refined`, `Sent to Studio`).
     */
    suspend fun updateDraftStatus(draftId: String, status: String): Result<Unit> {
        val uid = try {
            requireAuthenticatedUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val normalizedStatus = if (status in SCRIPT_DRAFT_STATUS_OPTIONS) status else "Draft"
        val sanitizedId = sanitizeId(draftId)
        val docPath = "users/$uid/script_drafts/$sanitizedId"
        return try {
            draftsCollection(uid).document(sanitizedId).update(
                mapOf(
                    "status" to normalizedStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Deletes a screenplay draft document owned by the signed-in user.
     */
    suspend fun deleteDraft(draftId: String): Result<Unit> {
        val uid = try {
            requireAuthenticatedUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val sanitizedId = sanitizeId(draftId)
        val docPath = "users/$uid/script_drafts/$sanitizedId"
        return try {
            draftsCollection(uid).document(sanitizedId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun normalizeActs(
        acts: List<ScriptActStructure>,
        fallbackSummary: String,
        roster: List<String>
    ): List<ScriptActStructure> {
        val boundedActs = acts.take(10)
        if (boundedActs.isEmpty()) {
            return listOf(
                ScriptActStructure(
                    actNumber = 1,
                    actTitle = "ACT I: OPENING",
                    summary = fallbackSummary.take(500),
                    scenes = listOf(
                        ScriptSceneBeat(
                            sceneNumber = 1,
                            slugline = "INT. STUDIO STAGE - NIGHT",
                            summary = fallbackSummary.take(500),
                            characters = roster.take(2),
                            cameraNote = "Wide establishing anamorphic shot",
                            audioCue = "Ambient score",
                            estimatedDurationSec = 60
                        )
                    )
                )
            )
        }
        return boundedActs.mapIndexed { idx, act ->
            val scenes = act.scenes.take(25).ifEmpty {
                listOf(
                    ScriptSceneBeat(
                        sceneNumber = idx + 1,
                        slugline = "EXT. LOCATION - DAY",
                        summary = act.summary.ifBlank { fallbackSummary }.take(500),
                        characters = roster.take(2),
                        cameraNote = "Medium tracking shot",
                        audioCue = "Dialogue ambient bed",
                        estimatedDurationSec = 60
                    )
                )
            }
            act.copy(
                actNumber = act.actNumber.coerceIn(1, 10),
                actTitle = act.actTitle.trim().ifBlank { "ACT ${idx + 1}" }.take(160),
                summary = act.summary.trim().take(1500),
                scenes = scenes
            )
        }
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return if (cleaned.isEmpty()) {
            "draft_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        } else {
            cleaned.take(120)
        }
    }

    companion object {
        const val MAX_SCRIPT_BODY_CHARS = 100_000
    }
}
