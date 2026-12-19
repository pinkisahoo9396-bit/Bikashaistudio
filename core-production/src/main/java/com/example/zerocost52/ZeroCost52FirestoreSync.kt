package com.example.zerocost52

import android.content.Context
import android.util.Log
import com.example.data.local.Phase52AuditLogEntity
import com.example.data.local.Phase52GlobalPartnershipEntity
import com.example.data.local.Phase52ProblemCaseEntity
import com.example.data.local.Phase52ZeroCostGeniusControlEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Zero-trust Cloud Firestore sync for Phase 52: Zero-Cost Supreme Genius.
 * Always resolves the named database via R.string.firestore_database_id (never default DB, never anonymous auth).
 */
class ZeroCost52FirestoreSync(private val context: Context?) {

    private fun resolveDbAndUid(): Pair<FirebaseFirestore, String>? {
        val ctx = context ?: return null
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (uid.isNullOrBlank()) return null
        val dbId = runCatching { com.example.util.AppRuntimeConfig.resolveFirestoreDatabaseId(ctx) }.getOrNull()
        if (dbId.isNullOrBlank()) return null
        val db = runCatching { FirebaseFirestore.getInstance(dbId) }.getOrNull() ?: return null
        return db to uid
    }

    suspend fun syncControl(control: Phase52ZeroCostGeniusControlEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "configId" to control.configId,
                "ownerName" to control.ownerName.take(80),
                "officialBusinessEmail" to control.officialBusinessEmail.take(120),
                "zeroCostFirstEnforced" to control.zeroCostFirstEnforced,
                "paidSubscriptionLocked" to control.paidSubscriptionLocked,
                "gpuRentalLocked" to control.gpuRentalLocked,
                "paymentBypassBlocked" to true,
                "unauthorizedAccountUseBlocked" to true,
                "autoPauseOnQuotaLimitEnabled" to control.autoPauseOnQuotaLimitEnabled,
                "emergencyShutdownActive" to control.emergencyShutdownActive,
                "actualVerifiedCostInr" to control.actualVerifiedCostInr.coerceAtLeast(0.0),
                "estimatedMonthlyCostInr" to control.estimatedMonthlyCostInr.coerceAtLeast(0.0),
                "totalOneClickRuns" to control.totalOneClickRuns.coerceAtLeast(0),
                "totalProblemsSolved" to control.totalProblemsSolved.coerceAtLeast(0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("zerocost52_control").document(control.configId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncControl deferred (Room preserved): ${e.message}")
        }
    }

    suspend fun syncProblemCase(problem: Phase52ProblemCaseEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "problemId" to problem.problemId,
                "problemCode" to problem.problemCode.take(80),
                "title" to problem.title.take(160),
                "departmentCode" to problem.departmentCode.take(60),
                "currentStepIndex" to problem.currentStepIndex.coerceIn(1, 12),
                "failureRootCauseInvestigated" to problem.failureRootCauseInvestigated,
                "deploymentPolicyApproved" to problem.deploymentPolicyApproved,
                "honestStatus" to problem.honestStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("zerocost52_problem_cases").document(problem.problemId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncProblemCase deferred (Room preserved): ${e.message}")
        }
    }

    suspend fun syncPartnership(partner: Phase52GlobalPartnershipEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "partnerId" to partner.partnerId,
                "partnerCode" to partner.partnerCode.take(80),
                "category" to partner.category,
                "organizationName" to partner.organizationName.take(100),
                "senderEmail" to partner.senderEmail.take(120),
                "fabricatedAgreement" to false,
                "unauthorizedContractOrEquityPromised" to false,
                "requiresOwnerApprovalToSign" to true,
                "honestStatus" to partner.honestStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("zerocost52_partnerships").document(partner.partnerId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncPartnership deferred (Room preserved): ${e.message}")
        }
    }

    suspend fun syncAuditLog(log: Phase52AuditLogEntity) {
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
                .collection("zerocost52_audit_logs").document(log.auditId)
                .set(payload).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncAuditLog deferred (Room preserved): ${e.message}")
        }
    }

    companion object {
        private const val TAG = "ZeroCost52Sync"
    }
}
