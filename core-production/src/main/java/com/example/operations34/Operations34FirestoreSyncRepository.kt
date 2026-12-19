package com.example.operations34

import android.content.Context
import com.example.data.local.BikashVisionModelRecordEntity
import com.example.data.local.DepartmentExecutionRunEntity
import com.example.data.local.PaymentGatewayIntegrationEntity
import com.example.data.local.SocialOAuthIntegrationEntity
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.tasks.await

/**
 * Phase 34 Firestore Sync Repository.
 * Always targets the named database (R.string.firestore_database_id),
 * requires real authenticated user UID (never signInAnonymously),
 * and enforces zero raw tokens/secrets in synced documents.
 */
class Operations34FirestoreSyncRepository(
    private val context: Context
) {
    private fun getFirestoreOrNull(): FirebaseFirestore? = runCatching {
        if (FirebaseApp.getApps(context).isEmpty()) return null
        val dbId = com.example.util.AppRuntimeConfig.resolveFirestoreDatabaseId(context)
        if (dbId.isNotBlank()) Firebase.firestore(dbId) else null
    }.getOrNull()

    private fun currentUserIdOrNull(): String? = runCatching {
        if (FirebaseApp.getApps(context).isEmpty()) return null
        val user = FirebaseAuth.getInstance().currentUser
        if (user != null && !user.isAnonymous) user.uid else null
    }.getOrNull()

    fun isCloudConnected(): Boolean = getFirestoreOrNull() != null && currentUserIdOrNull() != null

    suspend fun syncSocialIntegration(item: SocialOAuthIntegrationEntity): Result<Unit> {
        val db = getFirestoreOrNull() ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val uid = currentUserIdOrNull() ?: return Result.failure(IllegalStateException("Owner sign-in required"))
        return runCatching {
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "platformId" to item.platformId,
                "displayName" to item.displayName,
                "connectionStatus" to item.connectionStatus,
                "accountHandle" to item.accountHandle.take(160),
                "grantedScopesCsv" to item.grantedScopesCsv.take(500),
                "ownerApprovalRequiredBeforePublish" to true,
                "hasRawTokenOrSecret" to false
            )
            val docRef = db.collection("users").document(uid)
                .collection("social_integrations").document(item.platformId)
            com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
                .upsertPreservingCreatedAt(docRef, payload, includeUpdatedAt = true)
            Unit
        }
    }

    suspend fun syncPaymentGateway(item: PaymentGatewayIntegrationEntity): Result<Unit> {
        val db = getFirestoreOrNull() ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val uid = currentUserIdOrNull() ?: return Result.failure(IllegalStateException("Owner sign-in required"))
        return runCatching {
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "gatewayId" to item.gatewayId,
                "displayName" to item.displayName,
                "connectionStatus" to item.connectionStatus,
                "liveBillingEnabledByOwner" to item.liveBillingEnabledByOwner,
                "duplicatePaymentProtectionEnabled" to true,
                "hasRawTokenOrSecret" to false
            )
            val docRef = db.collection("users").document(uid)
                .collection("payment_gateways").document(item.gatewayId)
            com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
                .upsertPreservingCreatedAt(docRef, payload, includeUpdatedAt = true)
            Unit
        }
    }

    suspend fun syncExecutionRun(run: DepartmentExecutionRunEntity): Result<Unit> {
        val db = getFirestoreOrNull() ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val uid = currentUserIdOrNull() ?: return Result.failure(IllegalStateException("Owner sign-in required"))
        return runCatching {
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "runId" to run.runId,
                "departmentId" to run.departmentId,
                "actionTitle" to run.actionTitle.take(200),
                "executionType" to run.executionType,
                "status" to run.status,
                "retryCount" to run.retryCount,
                "resultSummary" to run.resultSummary.take(4000)
            )
            val docRef = db.collection("users").document(uid)
                .collection("execution_runs").document(run.runId)
            com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
                .upsertPreservingCreatedAt(docRef, payload, includeUpdatedAt = true)
            Unit
        }
    }

    suspend fun syncVisionModelRecord(record: BikashVisionModelRecordEntity): Result<Unit> {
        val db = getFirestoreOrNull() ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val uid = currentUserIdOrNull() ?: return Result.failure(IllegalStateException("Owner sign-in required"))
        return runCatching {
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "recordId" to record.recordId,
                "category" to record.category,
                "title" to record.title.take(160),
                "readinessStatus" to record.readinessStatus,
                "isProprietaryModelTrained" to false,
                "isProprietaryModelDeployed" to false
            )
            val docRef = db.collection("users").document(uid)
                .collection("vision_model_records").document(record.recordId)
            com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
                .upsertPreservingCreatedAt(docRef, payload, includeUpdatedAt = true)
            Unit
        }
    }
}
