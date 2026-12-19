package com.example.empire41

import android.content.Context
import android.util.Log
import com.example.data.local.Phase41EmpireDailyCycleEntity
import com.example.data.local.Phase41EmpireGovernanceEntity
import com.example.data.local.Phase41EmpireOwnerGateEntity
import com.example.data.local.Phase41EmpireSubCeoEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Zero-trust Cloud Firestore synchronization for Phase 41 Empire OS.
 * Always targets the named database via R.string.firestore_database_id (never default)
 * and scopes all documents under /users/{uid}/empire_* collections.
 */
class EmpireOsFirestoreSync(private val context: Context?) {

    private fun resolveDbAndUid(): Pair<FirebaseFirestore, String>? {
        val ctx = context ?: return null
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (uid.isNullOrBlank()) return null
        val dbId = runCatching { com.example.util.AppRuntimeConfig.resolveFirestoreDatabaseId(ctx) }.getOrNull()
        if (dbId.isNullOrBlank()) return null
        val db = runCatching { FirebaseFirestore.getInstance(dbId) }.getOrNull() ?: return null
        return db to uid
    }

    suspend fun syncSubCeo(entity: Phase41EmpireSubCeoEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "subCeoCode" to entity.subCeoCode,
                "displayTitle" to entity.displayTitle,
                "operationalStatus" to entity.operationalStatus,
                "delegatedTasksCount" to entity.delegatedTasksCount,
                "lastDirectiveSummary" to entity.lastDirectiveSummary.take(400),
                "requiresExternalBackendForLive" to entity.requiresExternalBackendForLive,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("empire_sub_ceos").document(entity.subCeoCode)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncSubCeo deferred (local Room preserved): ${e.message}")
        }
    }

    suspend fun syncDailyCycle(entity: Phase41EmpireDailyCycleEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "cycleId" to entity.cycleId,
                "cycleTitle" to entity.cycleTitle.take(180),
                "contentFormatCode" to entity.contentFormatCode,
                "primaryLanguageCode" to entity.primaryLanguageCode,
                "stepsCompletedLocal" to entity.stepsCompletedLocal.coerceIn(0, 10),
                "stepsBlockedOwnerOrExternal" to entity.stepsBlockedOwnerOrExternal.coerceIn(0, 10),
                "overallStatus" to entity.overallStatus,
                "executiveSummary" to entity.executiveSummary.take(600)
            )
            val docRef = db.collection("users").document(uid)
                .collection("empire_daily_cycles").document(entity.cycleId)
            com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
                .upsertPreservingCreatedAt(docRef, payload, includeUpdatedAt = true)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncDailyCycle deferred (local Room preserved): ${e.message}")
        }
    }

    suspend fun syncOwnerGate(entity: Phase41EmpireOwnerGateEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "gateId" to entity.gateId,
                "authorityDomain" to entity.authorityDomain,
                "requestedBySubCeoCode" to entity.requestedBySubCeoCode,
                "title" to entity.title.take(180),
                "justification" to entity.justification.take(500),
                "estimatedFinancialImpactUsd" to entity.estimatedFinancialImpactUsd.coerceAtLeast(0.0),
                "status" to entity.status
            )
            val docRef = db.collection("users").document(uid)
                .collection("empire_owner_gates").document(entity.gateId)
            com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
                .upsertPreservingCreatedAt(docRef, payload, includeUpdatedAt = false)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncOwnerGate deferred (local Room preserved): ${e.message}")
        }
    }

    suspend fun syncGovernance(entity: Phase41EmpireGovernanceEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "configId" to entity.configId,
                "ownerName" to entity.ownerName,
                "empireMode" to entity.empireMode,
                "empireEmergencyStop" to entity.empireEmergencyStop,
                "autonomousLoopPaused" to entity.autonomousLoopPaused,
                "externalActionsLocked" to entity.externalActionsLocked,
                "financialSpendingLocked" to entity.financialSpendingLocked,
                "dailyAutoBudgetCapUsd" to entity.dailyAutoBudgetCapUsd.coerceAtLeast(0.0),
                "totalCyclesExecuted" to entity.totalCyclesExecuted.coerceAtLeast(0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("empire_governance").document(entity.configId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncGovernance deferred (local Room preserved): ${e.message}")
        }
    }

    companion object {
        private const val TAG = "EmpireOsFirestoreSync"
    }
}
