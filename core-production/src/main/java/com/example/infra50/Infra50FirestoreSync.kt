package com.example.infra50

import android.content.Context
import android.util.Log
import com.example.data.local.Phase50InfraAuditLogEntity
import com.example.data.local.Phase50InfraControlEntity
import com.example.data.local.Phase50ResourceIntelEntity
import com.example.data.local.Phase50TechModuleEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Zero-trust Cloud Firestore sync for Phase 50 Global Infrastructure & Resource Acquisition Engine.
 * Resolves named DB via R.string.firestore_database_id (never default DB, never anonymous auth).
 * Note (Section 15): Firebase is used strictly for auth, metadata, and control state —
 * NEVER as a replacement for cinema master video storage, transcoding, or global CDN delivery.
 */
class Infra50FirestoreSync(private val context: Context?) {

    private fun resolveDbAndUid(): Pair<FirebaseFirestore, String>? {
        val ctx = context ?: return null
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (uid.isNullOrBlank()) return null
        val dbId = runCatching { com.example.util.AppRuntimeConfig.resolveFirestoreDatabaseId(ctx) }.getOrNull()
        if (dbId.isNullOrBlank()) return null
        val db = runCatching { FirebaseFirestore.getInstance(dbId) }.getOrNull() ?: return null
        return db to uid
    }

    suspend fun syncResourceIntel(item: Phase50ResourceIntelEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "resourceId" to item.resourceId,
                "providerCode" to item.providerCode,
                "categoryCode" to item.categoryCode,
                "providerName" to item.providerName.take(80),
                "isLimitedTrial" to item.isLimitedTrial,
                "claimedPermanentFree" to false,
                "accountConnectionStatus" to item.accountConnectionStatus,
                "honestStatus" to item.honestStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("global_infra_resources").document(item.resourceId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncResourceIntel deferred (Room preserved): ${e.message}")
        }
    }

    suspend fun syncTechModule(module: Phase50TechModuleEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "moduleId" to module.moduleId,
                "moduleCode" to module.moduleCode,
                "displayName" to module.displayName.take(80),
                "cleanRoomOriginal" to module.cleanRoomOriginal,
                "unitTested" to module.unitTested,
                "honestStatus" to module.honestStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("global_infra_tech_modules").document(module.moduleId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncTechModule deferred (Room preserved): ${e.message}")
        }
    }

    suspend fun syncControl(control: Phase50InfraControlEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "configId" to control.configId,
                "ownerName" to control.ownerName.take(80),
                "zeroCostFirstEnforced" to control.zeroCostFirstEnforced,
                "globalMonthlyInfraLimitInr" to control.globalMonthlyInfraLimitInr.coerceAtLeast(0.0),
                "verifiedActualInfraSpendInr" to control.verifiedActualInfraSpendInr.coerceAtLeast(0.0),
                "emergencyShutdownActive" to control.emergencyShutdownActive,
                "hasBankingSecretsStored" to false,
                "totalOneClickInfraRuns" to control.totalOneClickInfraRuns.coerceAtLeast(0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("global_infra_control").document(control.configId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncControl deferred (Room preserved): ${e.message}")
        }
    }

    suspend fun syncAuditLog(log: Phase50InfraAuditLogEntity) {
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
                .collection("global_infra_audit_logs").document(log.auditId)
                .set(payload).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncAuditLog deferred (Room preserved): ${e.message}")
        }
    }

    companion object {
        private const val TAG = "Infra50Sync"
    }
}
