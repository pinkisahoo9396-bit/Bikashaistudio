package com.example.mayavisupreme

import android.content.Context
import android.util.Log
import com.example.data.local.MayaviDigitalAgreementEntity
import com.example.data.local.MayaviGpuOrchestrationJobEntity
import com.example.data.local.MayaviSharedMemoryEntity
import com.example.data.local.MayaviSupremeControlEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Zero-trust Cloud Firestore sync for MAYAVI SUPREME INTELLIGENCE.
 * Uses named Firestore database via R.string.firestore_database_id (never default DB, never anonymous auth).
 */
class MayaviSupremeFirestoreSync(private val context: Context?) {

    private fun resolveDbAndUid(): Pair<FirebaseFirestore, String>? {
        val ctx = context ?: return null
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (uid.isNullOrBlank()) return null
        val dbId = runCatching { com.example.util.AppRuntimeConfig.resolveFirestoreDatabaseId(ctx) }.getOrNull()
        if (dbId.isNullOrBlank()) return null
        val db = runCatching { FirebaseFirestore.getInstance(dbId) }.getOrNull() ?: return null
        return db to uid
    }

    suspend fun syncControl(control: MayaviSupremeControlEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "configId" to control.configId,
                "ownerName" to control.ownerName.take(80),
                "officialPartnershipEmail" to control.officialPartnershipEmail.take(120),
                "autonomyMode" to control.autonomyMode,
                "defaultMonthlyBudgetCapInr" to control.defaultMonthlyBudgetCapInr.coerceAtLeast(0.0),
                "paidGpuHardLocked" to control.paidGpuHardLocked,
                "autoEquityTransferBlocked" to true,
                "emergencyStopActive" to control.emergencyStopActive,
                "totalUnifiedCommandsRun" to control.totalUnifiedCommandsRun.coerceAtLeast(0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("mayavi_supreme_control").document(control.configId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncControl deferred (Room preserved): ${e.message}")
        }
    }

    suspend fun syncSharedMemory(memory: MayaviSharedMemoryEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "memoryId" to memory.memoryId,
                "scopeType" to memory.scopeType,
                "memoryKey" to memory.memoryKey.take(120),
                "authorDepartmentCode" to memory.authorDepartmentCode.take(60),
                "title" to memory.title.take(160),
                "contentSummary" to memory.contentSummary.take(1000),
                "honestStatus" to memory.honestStatus,
                "version" to memory.version.coerceAtLeast(1),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("mayavi_supercrew_memory").document(memory.memoryId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncSharedMemory deferred (Room preserved): ${e.message}")
        }
    }

    suspend fun syncGpuJob(job: MayaviGpuOrchestrationJobEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "jobId" to job.jobId,
                "jobCode" to job.jobCode.take(80),
                "workloadType" to job.workloadType,
                "providerAdapterCode" to job.providerAdapterCode,
                "queueStatus" to job.queueStatus,
                "retryCount" to job.retryCount.coerceIn(0, 10),
                "isPaidProvider" to job.isPaidProvider,
                "estimatedCostInr" to job.estimatedCostInr.coerceAtLeast(0.0),
                "ownerPaidApprovalGranted" to job.ownerPaidApprovalGranted,
                "outputArtifactVerified" to job.outputArtifactVerified,
                "honestStatus" to job.honestStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("mayavi_gpu_jobs").document(job.jobId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncGpuJob deferred (Room preserved): ${e.message}")
        }
    }

    suspend fun syncDigitalAgreement(agreement: MayaviDigitalAgreementEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "agreementId" to agreement.agreementId,
                "agreementCode" to agreement.agreementCode.take(80),
                "partnerName" to agreement.partnerName.take(120),
                "agreementType" to agreement.agreementType,
                "officialSenderEmail" to agreement.officialSenderEmail.take(120),
                "gmailOAuthStatus" to agreement.gmailOAuthStatus,
                "emailDeliveryStatus" to agreement.emailDeliveryStatus,
                "eSignatureProviderStatus" to agreement.eSignatureProviderStatus,
                "eSignatureWorkflowStatus" to agreement.eSignatureWorkflowStatus,
                "includesEquityProposal" to agreement.includesEquityProposal,
                "proposedEquityPercent" to agreement.proposedEquityPercent.coerceIn(0.0, 5.0),
                "legalAndCaReviewCompleted" to agreement.legalAndCaReviewCompleted,
                "ownerWrittenApprovalGranted" to agreement.ownerWrittenApprovalGranted,
                "claimsUnlimitedFreeAccess" to false,
                "honestStatus" to agreement.honestStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("mayavi_digital_agreements").document(agreement.agreementId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncDigitalAgreement deferred (Room preserved): ${e.message}")
        }
    }

    companion object {
        private const val TAG = "MayaviSupremeSync"
    }
}
