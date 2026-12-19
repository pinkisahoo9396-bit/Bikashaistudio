package com.example.premiere49

import android.content.Context
import android.util.Log
import com.example.data.local.Phase49MoviePremierePlanEntity
import com.example.data.local.Phase49PremiereAuditLogEntity
import com.example.data.local.Phase49PremiereControlEntity
import com.example.data.local.Phase49TerritoryReleaseEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Zero-trust Cloud Firestore sync for Phase 49 Global Premiere & Worldwide Promotion Engine.
 * Resolves named DB via R.string.firestore_database_id and scopes strictly under /users/{uid}/.
 */
class Premiere49FirestoreSync(private val context: Context?) {

    private fun resolveDbAndUid(): Pair<FirebaseFirestore, String>? {
        val ctx = context ?: return null
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (uid.isNullOrBlank()) return null
        val dbId = runCatching { com.example.util.AppRuntimeConfig.resolveFirestoreDatabaseId(ctx) }.getOrNull()
        if (dbId.isNullOrBlank()) return null
        val db = runCatching { FirebaseFirestore.getInstance(dbId) }.getOrNull() ?: return null
        return db to uid
    }

    suspend fun syncPremierePlan(plan: Phase49MoviePremierePlanEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "premiereId" to plan.premiereId,
                "contentId" to plan.contentId,
                "movieTitle" to plan.movieTitle.take(120),
                "currentPipelineStageIndex" to plan.currentPipelineStageIndex.coerceIn(1, 11),
                "rightsVerified" to plan.rightsVerified,
                "manifestAndPlaybackVerified" to (plan.transcodingHlsDashVerified && plan.storageAndCdnConfigured && plan.playbackVerified),
                "liveVerified" to plan.liveVerified,
                "honestStatus" to plan.honestStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("global_premiere_plans").document(plan.premiereId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncPremierePlan deferred (Room preserved): ${e.message}")
        }
    }

    suspend fun syncTerritory(territory: Phase49TerritoryReleaseEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "territoryId" to territory.territoryId,
                "territoryCode" to territory.territoryCode,
                "timezoneId" to territory.timezoneId,
                "regionalAgeRating" to territory.regionalAgeRating,
                "rightsVerified" to territory.rightsVerified,
                "distributionAllowed" to (territory.rightsVerified && territory.distributionAllowed),
                "honestStatus" to territory.honestStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("global_territory_releases").document(territory.territoryId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncTerritory deferred (Room preserved): ${e.message}")
        }
    }

    suspend fun syncControl(control: Phase49PremiereControlEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "configId" to control.configId,
                "ownerName" to control.ownerName,
                "defaultTimezone" to control.defaultTimezone,
                "emergencyReleaseSuspensionActive" to control.emergencyReleaseSuspensionActive,
                "verifiedActualPremiereRevenueInr" to control.verifiedActualPremiereRevenueInr.coerceAtLeast(0.0),
                "projectedPremiereRevenueInr" to control.projectedPremiereRevenueInr.coerceAtLeast(0.0),
                "totalOneClickPremiereRuns" to control.totalOneClickPremiereRuns.coerceAtLeast(0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("global_premiere_control").document(control.configId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncControl deferred (Room preserved): ${e.message}")
        }
    }

    suspend fun syncAuditLog(log: Phase49PremiereAuditLogEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "auditId" to log.auditId,
                "actor" to log.actor.take(60),
                "category" to log.category,
                "summary" to log.summary.take(1000),
                "severity" to log.severity,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("global_premiere_audit_logs").document(log.auditId)
                .set(payload).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncAuditLog deferred (Room preserved): ${e.message}")
        }
    }

    companion object {
        private const val TAG = "Premiere49Sync"
    }
}
