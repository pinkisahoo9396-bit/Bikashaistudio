package com.example.ott40

import android.content.Context
import android.util.Log
import com.example.data.local.Phase40OttAuditLogEntity
import com.example.data.local.Phase40OttContentRightsEntity
import com.example.data.local.Phase40OttMovieEntity
import com.example.data.local.Phase40OttReleaseCalendarEntity
import com.example.data.local.Phase40OttSeriesEntity
import com.example.data.local.Phase40OttWatchlistEntity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Zero-Trust Cloud Firestore synchronizer for Phase 40 PAABXSTREEM OTT collections.
 *
 * Security Invariants:
 * - Always resolves the named database via R.string.firestore_database_id (never default DB).
 * - Never self-authenticates or falls back to anonymous auth; skips sync cleanly when signed out.
 * - Uses FieldValue.serverTimestamp() for createdAt/updatedAt and matches firestore.rules 1:1.
 */
class PaAbXstreemFirestoreSync(
    private val context: Context?
) {
    private fun authenticatedUid(): String? =
        runCatching { FirebaseAuth.getInstance().currentUser?.uid }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }

    private fun namedFirestore(): FirebaseFirestore? {
        val ctx = context ?: return null
        val dbId = runCatching { com.example.util.AppRuntimeConfig.resolveFirestoreDatabaseId(ctx) }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: return null
        return runCatching { FirebaseFirestore.getInstance(dbId) }.getOrNull()
    }

    suspend fun syncMovie(movie: Phase40OttMovieEntity): Result<Unit> {
        val uid = authenticatedUid() ?: return Result.success(Unit)
        val db = namedFirestore() ?: return Result.success(Unit)
        return try {
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "movieId" to movie.movieId,
                "title" to movie.title.take(140),
                "formatType" to movie.formatType,
                "styleCategory" to movie.styleCategory,
                "genre" to movie.genre.take(60),
                "primaryLanguageCode" to movie.primaryLanguageCode.take(16),
                "ageRating" to movie.ageRating,
                "premiereStageIndex" to movie.premiereStageIndex.coerceIn(1, 10),
                "productionStatus" to movie.productionStatus,
                "monetizationModel" to movie.monetizationModel,
                "rightsVerified" to movie.rightsVerified,
                "liveStreamAvailable" to false
            )
            val docRef = db.collection("users").document(uid)
                .collection("ott_movies").document(movie.movieId)
            com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
                .upsertPreservingCreatedAt(docRef, payload, includeUpdatedAt = true)
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w("PaAbXstreemSync", "ott_movies sync skipped/failed: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun syncSeries(series: Phase40OttSeriesEntity): Result<Unit> {
        val uid = authenticatedUid() ?: return Result.success(Unit)
        val db = namedFirestore() ?: return Result.success(Unit)
        return try {
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "seriesId" to series.seriesId,
                "title" to series.title.take(140),
                "seriesFormat" to series.seriesFormat,
                "genre" to series.genre.take(60),
                "primaryLanguageCode" to series.primaryLanguageCode.take(16),
                "defaultEpisodeMinutes" to series.defaultEpisodeMinutes.coerceIn(1, 240),
                "plannedEpisodesCount" to series.plannedEpisodesCount.coerceIn(1, 1000),
                "releaseTimezone" to series.releaseTimezone.take(60),
                "dailyReleaseTimeLocal" to series.dailyReleaseTimeLocal.take(16),
                "productionStatus" to series.productionStatus
            )
            val docRef = db.collection("users").document(uid)
                .collection("ott_series").document(series.seriesId)
            com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
                .upsertPreservingCreatedAt(docRef, payload, includeUpdatedAt = true)
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w("PaAbXstreemSync", "ott_series sync skipped/failed: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun syncCalendar(entry: Phase40OttReleaseCalendarEntity): Result<Unit> {
        val uid = authenticatedUid() ?: return Result.success(Unit)
        val db = namedFirestore() ?: return Result.success(Unit)
        return try {
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "calendarId" to entry.calendarId,
                "calendarType" to entry.calendarType,
                "contentId" to entry.contentId,
                "contentTitle" to entry.contentTitle.take(140),
                "timezoneId" to entry.timezoneId.take(60),
                "status" to entry.status,
                "releaseMode" to entry.releaseMode,
                "ownerApproved" to entry.ownerApproved
            )
            val docRef = db.collection("users").document(uid)
                .collection("ott_release_calendar").document(entry.calendarId)
            com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
                .upsertPreservingCreatedAt(docRef, payload, includeUpdatedAt = true)
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w("PaAbXstreemSync", "ott_release_calendar sync skipped/failed: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun syncContentRights(rights: Phase40OttContentRightsEntity): Result<Unit> {
        val uid = authenticatedUid() ?: return Result.success(Unit)
        val db = namedFirestore() ?: return Result.success(Unit)
        return try {
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "rightsId" to rights.rightsId,
                "contentId" to rights.contentId,
                "rightsHolderName" to rights.rightsHolderName.take(120),
                "originalContentDeclared" to rights.originalContentDeclared,
                "copyrightVerified" to rights.copyrightVerified,
                "ageRating" to rights.ageRating,
                "allowedRegionsCsv" to rights.allowedRegionsCsv.take(200),
                "ownerSignedOff" to rights.ownerSignedOff,
                "status" to rights.status
            )
            val docRef = db.collection("users").document(uid)
                .collection("ott_content_rights").document(rights.rightsId)
            com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
                .upsertPreservingCreatedAt(docRef, payload, includeUpdatedAt = true)
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w("PaAbXstreemSync", "ott_content_rights sync skipped/failed: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun syncWatchlist(item: Phase40OttWatchlistEntity, removed: Boolean = false): Result<Unit> {
        val uid = authenticatedUid() ?: return Result.success(Unit)
        val db = namedFirestore() ?: return Result.success(Unit)
        return try {
            val ref = db.collection("users").document(uid)
                .collection("ott_watchlists").document(item.watchlistId)
            if (removed) {
                ref.delete().await()
            } else {
                val payload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "watchlistId" to item.watchlistId,
                    "contentId" to item.contentId,
                    "contentType" to item.contentType,
                    "contentTitle" to item.contentTitle.take(140),
                    "notifyNewEpisodes" to item.notifyNewEpisodes
                )
                com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
                    .upsertPreservingCreatedAt(ref, payload, includeUpdatedAt = true)
            }
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w("PaAbXstreemSync", "ott_watchlists sync skipped/failed: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun syncAuditLog(log: Phase40OttAuditLogEntity): Result<Unit> {
        val uid = authenticatedUid() ?: return Result.success(Unit)
        val db = namedFirestore() ?: return Result.success(Unit)
        return try {
            val payload = hashMapOf(
                "userId" to uid,
                "auditId" to log.auditId,
                "actor" to log.actor.take(80),
                "actionCategory" to log.actionCategory,
                "summary" to log.summary.take(1000),
                "severity" to log.severity,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("ott_audit_logs").document(log.auditId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w("PaAbXstreemSync", "ott_audit_logs sync skipped/failed: ${e.message}")
            Result.failure(e)
        }
    }
}
