package com.example.gpucost45

import android.content.Context
import android.util.Log
import com.example.data.local.Phase45GpuOpportunityEntity
import com.example.data.local.Phase45ZeroCostControlEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Zero-trust Cloud Firestore sync for Phase 45 Free GPU Discovery & Cloud Grants Engine.
 * Resolves named DB via R.string.firestore_database_id and scopes strictly under /users/{uid}/.
 */
class GpuGrants45FirestoreSync(private val context: Context?) {

    private fun resolveDbAndUid(): Pair<FirebaseFirestore, String>? {
        val ctx = context ?: return null
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (uid.isNullOrBlank()) return null
        val dbId = runCatching { com.example.util.AppRuntimeConfig.resolveFirestoreDatabaseId(ctx) }.getOrNull()
        if (dbId.isNullOrBlank()) return null
        val db = runCatching { FirebaseFirestore.getInstance(dbId) }.getOrNull() ?: return null
        return db to uid
    }

    suspend fun syncOpportunity(op: Phase45GpuOpportunityEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "opportunityId" to op.opportunityId,
                "programCode" to op.programCode,
                "providerName" to op.providerName.take(80),
                "zeroCostTier" to op.zeroCostTier.coerceIn(1, 5),
                "honestStatus" to op.honestStatus,
                "isEligibilityVerified" to op.isEligibilityVerified,
                "verifiedApprovedCreditUsd" to op.verifiedApprovedCreditUsd.coerceAtLeast(0.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("gpu_grant_opportunities").document(op.opportunityId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncOpportunity deferred (Room preserved): ${e.message}")
        }
    }

    suspend fun syncControl(control: Phase45ZeroCostControlEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "configId" to control.configId,
                "ownerName" to control.ownerName,
                "officialContactEmail" to control.officialContactEmail,
                "zeroCostFirstEnforced" to control.zeroCostFirstEnforced,
                "paidGpuActivationLocked" to control.paidGpuActivationLocked,
                "emergencyStopActive" to control.emergencyStopActive,
                "verifiedApprovedCreditsUsd" to control.verifiedApprovedCreditsUsd.coerceAtLeast(0.0),
                "verifiedMonthlyInfraCostInr" to control.verifiedMonthlyInfraCostInr.coerceAtLeast(0.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("gpu_cost_control").document(control.configId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncControl deferred (Room preserved): ${e.message}")
        }
    }

    companion object {
        private const val TAG = "GpuGrants45Sync"
    }
}
