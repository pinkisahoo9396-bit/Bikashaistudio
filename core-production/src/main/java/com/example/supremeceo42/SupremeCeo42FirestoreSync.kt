package com.example.supremeceo42

import android.content.Context
import android.util.Log
import com.example.data.local.Phase42CeoAuditLogEntity
import com.example.data.local.Phase42Level3ApprovalEntity
import com.example.data.local.Phase42SupremeCeoStateEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Zero-trust Cloud Firestore sync for Phase 42 Supreme Autonomous AI CEO.
 * Always resolves named DB via R.string.firestore_database_id and scopes under /users/{uid}/.
 */
class SupremeCeo42FirestoreSync(private val context: Context?) {

    private fun resolveDbAndUid(): Pair<FirebaseFirestore, String>? {
        val ctx = context ?: return null
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (uid.isNullOrBlank()) return null
        val dbId = runCatching { com.example.util.AppRuntimeConfig.resolveFirestoreDatabaseId(ctx) }.getOrNull()
        if (dbId.isNullOrBlank()) return null
        val db = runCatching { FirebaseFirestore.getInstance(dbId) }.getOrNull() ?: return null
        return db to uid
    }

    suspend fun syncState(state: Phase42SupremeCeoStateEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "configId" to state.configId,
                "ownerName" to state.ownerName,
                "level1RoutineAutonomyEnabled" to state.level1RoutineAutonomyEnabled,
                "level2LimitedBusinessEnabled" to state.level2LimitedBusinessEnabled,
                "monthlySpendingLimitInr" to state.monthlySpendingLimitInr.coerceAtLeast(0.0),
                "verifiedActualExpensesInr" to state.verifiedActualExpensesInr.coerceAtLeast(0.0),
                "verifiedActualRevenueInr" to state.verifiedActualRevenueInr.coerceAtLeast(0.0),
                "operationsPaused" to state.operationsPaused,
                "emergencyStopAllActive" to state.emergencyStopAllActive,
                "currentStableVersionTag" to state.currentStableVersionTag.take(60),
                "totalAutonomousCyclesRun" to state.totalAutonomousCyclesRun.coerceAtLeast(0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("supreme_ceo_state").document(state.configId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncState deferred (local Room preserved): ${e.message}")
        }
    }

    suspend fun syncApproval(approval: Phase42Level3ApprovalEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "approvalId" to approval.approvalId,
                "triggerType" to approval.triggerType,
                "title" to approval.title.take(180),
                "hindiSimpleExplanation" to approval.hindiSimpleExplanation.take(500),
                "riskLevel" to approval.riskLevel,
                "estimatedCostInr" to approval.estimatedCostInr.coerceAtLeast(0.0),
                "status" to approval.status
            )
            val docRef = db.collection("users").document(uid)
                .collection("supreme_ceo_approvals").document(approval.approvalId)
            com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
                .upsertPreservingCreatedAt(docRef, payload, includeUpdatedAt = false)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncApproval deferred (local Room preserved): ${e.message}")
        }
    }

    suspend fun syncAuditLog(log: Phase42CeoAuditLogEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "auditId" to log.auditId,
                "actor" to log.actor,
                "category" to log.category,
                "summaryEnglish" to log.summaryEnglish.take(500),
                "summaryHindi" to log.summaryHindi.take(500),
                "severity" to log.severity,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("supreme_ceo_audit_logs").document(log.auditId)
                .set(payload).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncAuditLog deferred (local Room preserved): ${e.message}")
        }
    }

    companion object {
        private const val TAG = "SupremeCeo42Sync"
    }
}
