package com.example.data.repository

import com.example.data.firestore.FirestoreMovieProject
import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.data.models.DEFAULT_MOVIE_PROJECTS
import com.google.firebase.auth.FirebaseAuth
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
 * Cloud Firestore repository for managing user-scoped recent cinematic projects under:
 * `users/{userId}/projects/{projectId}`
 *
 * Enforces Google Sign-In authentication before issuing any Firestore queries or mutations
 * and aligns all payloads and immutable-field invariants with `firestore.rules`.
 */
@Singleton
class ProjectRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {

    fun currentUserIdOrNull(): String? = auth.currentUser?.uid

    private fun requireAuthenticatedUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Google Sign-In required to access Cloud Firestore projects.")
    }

    private fun projectsCollection(userId: String) =
        firestore.collection("users")
            .document(userId)
            .collection("projects")

    /**
     * Streams real-time recent cinematic projects ordered by `updatedAt DESC` for [userId].
     * Closes immediately if called while unauthenticated or mismatched.
     */
    fun observeRecentProjects(
        userId: String,
        limitCount: Long = 25L
    ): Flow<List<FirestoreMovieProject>> = callbackFlow {
        val colPath = "users/$userId/projects"
        if (auth.currentUser?.uid != userId) {
            close(IllegalStateException("Google Sign-In required to observe cinematic projects."))
            return@callbackFlow
        }

        val registration = projectsCollection(userId)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(limitCount.coerceIn(1L, 50L))
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, colPath)
                    close(error)
                    return@addSnapshotListener
                }
                val projects = snapshot?.toObjects(FirestoreMovieProject::class.java).orEmpty()
                trySend(projects)
            }

        awaitClose {
            registration.remove()
        }
    }

    /**
     * Fetches recent cinematic projects once for the authenticated owner.
     */
    suspend fun listRecentProjects(limitCount: Long = 25L): Result<List<FirestoreMovieProject>> {
        val uid = try {
            requireAuthenticatedUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val colPath = "users/$uid/projects"
        return try {
            val snapshot = projectsCollection(uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(limitCount.coerceIn(1L, 50L))
                .get()
                .await()
            Result.success(snapshot.toObjects(FirestoreMovieProject::class.java))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, colPath)
            Result.failure(e)
        }
    }

    /**
     * Fetches a single cinematic project owned by the authenticated user.
     */
    suspend fun getProjectById(projectId: String): Result<FirestoreMovieProject?> {
        val sanitizedId = sanitizeId(projectId)
        val uid = try {
            requireAuthenticatedUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docPath = "users/$uid/projects/$sanitizedId"
        return try {
            val snap = projectsCollection(uid).document(sanitizedId).get().await()
            Result.success(snap.toObject(FirestoreMovieProject::class.java))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    /**
     * Creates a new project or updates an existing project in Cloud Firestore while preserving
     * immutable `userId`, `projectId`, and `createdAt` fields.
     */
    suspend fun saveProject(project: FirestoreMovieProject): Result<FirestoreMovieProject> {
        val uid = try {
            requireAuthenticatedUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        val resolvedId = sanitizeId(
            project.projectId.ifBlank { project.id }.ifBlank {
                "proj_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            }
        )
        val docPath = "users/$uid/projects/$resolvedId"
        val docRef = projectsCollection(uid).document(resolvedId)

        val normalizedTitle = project.title.trim().ifBlank { "Untitled Cinematic Project" }.take(200)
        val normalizedGenre = project.genre.trim().ifBlank { "Science Fiction" }.take(100)
        val normalizedStyle = project.visualStyle.trim().ifBlank { "Hollywood Nolan IMAX 70mm" }.take(100)
        val normalizedSynopsis = project.synopsis.trim().take(5000)
        val normalizedQuality = project.videoQuality.trim().ifBlank { "4K UHD Master" }.take(100)
        val normalizedStatus = project.status.trim().ifBlank { "Pre-Production" }.take(100)
        val clampedDuration = project.durationMinutes.coerceIn(1L, 600L)
        val clampedCompletion = project.completionPercent.coerceIn(0L, 100L)
        val clampedScenes = project.scenesCount.coerceIn(0L, 500L)
        val normalizedDirector = project.director.trim().ifBlank { "Bikash Kumar Naik" }.take(100)
        val normalizedLanguage = project.language.trim().ifBlank { "Hindi + Multi-Lang" }.take(100)

        return try {
            val exists = docRef.get().await().exists()
            if (exists) {
                val updatePayload = hashMapOf<String, Any>(
                    "title" to normalizedTitle,
                    "genre" to normalizedGenre,
                    "visualStyle" to normalizedStyle,
                    "synopsis" to normalizedSynopsis,
                    "videoQuality" to normalizedQuality,
                    "status" to normalizedStatus,
                    "durationMinutes" to clampedDuration,
                    "completionPercent" to clampedCompletion,
                    "scenesCount" to clampedScenes,
                    "director" to normalizedDirector,
                    "language" to normalizedLanguage,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "projectId" to resolvedId,
                    "title" to normalizedTitle,
                    "genre" to normalizedGenre,
                    "visualStyle" to normalizedStyle,
                    "synopsis" to normalizedSynopsis,
                    "videoQuality" to normalizedQuality,
                    "status" to normalizedStatus,
                    "durationMinutes" to clampedDuration,
                    "completionPercent" to clampedCompletion,
                    "scenesCount" to clampedScenes,
                    "director" to normalizedDirector,
                    "language" to normalizedLanguage,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }

            val saved = project.copy(
                id = resolvedId,
                userId = uid,
                projectId = resolvedId,
                title = normalizedTitle,
                genre = normalizedGenre,
                visualStyle = normalizedStyle,
                synopsis = normalizedSynopsis,
                videoQuality = normalizedQuality,
                status = normalizedStatus,
                durationMinutes = clampedDuration,
                completionPercent = clampedCompletion,
                scenesCount = clampedScenes,
                director = normalizedDirector,
                language = normalizedLanguage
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
     * Marks a project as recently opened by updating its server-side `updatedAt` timestamp
     * so it surfaces at the top of the recent projects feed when continuing edits.
     */
    suspend fun touchProjectActivity(projectId: String): Result<Unit> {
        val uid = try {
            requireAuthenticatedUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val sanitizedId = sanitizeId(projectId)
        val docPath = "users/$uid/projects/$sanitizedId"
        return try {
            projectsCollection(uid).document(sanitizedId)
                .update("updatedAt", FieldValue.serverTimestamp())
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Deletes a user-owned project document from Cloud Firestore.
     */
    suspend fun deleteProject(projectId: String): Result<Unit> {
        val uid = try {
            requireAuthenticatedUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val sanitizedId = sanitizeId(projectId)
        val docPath = "users/$uid/projects/$sanitizedId"
        return try {
            projectsCollection(uid).document(sanitizedId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Seeds the studio starter film projects into Cloud Firestore when triggered by an authenticated user.
     */
    suspend fun seedStarterProjects(): Result<Int> {
        val uid = try {
            requireAuthenticatedUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        var count = 0
        for (template in DEFAULT_MOVIE_PROJECTS) {
            val dto = FirestoreMovieProject(
                id = template.id,
                userId = uid,
                projectId = template.id,
                title = template.title,
                genre = template.genre,
                visualStyle = template.visualStyle,
                synopsis = template.synopsis,
                videoQuality = template.videoQuality,
                status = template.status,
                durationMinutes = template.durationMinutes.toLong(),
                completionPercent = template.completionPercent.toLong(),
                scenesCount = template.scenesCount.toLong(),
                director = template.director,
                language = template.language
            )
            val res = saveProject(dto)
            if (res.isFailure) {
                return Result.failure(res.exceptionOrNull() ?: IllegalStateException("Failed seeding starter projects"))
            }
            count++
        }
        return Result.success(count)
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return if (cleaned.isEmpty()) {
            "proj_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        } else {
            cleaned.take(120)
        }
    }
}
