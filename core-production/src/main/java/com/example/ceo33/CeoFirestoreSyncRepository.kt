package com.example.ceo33

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.data.local.AiCeoCompanyConfigEntity
import com.example.data.local.AiCeoTaskEntity
import com.example.data.local.AiCompanyDepartmentEntity
import com.example.data.local.AiOwnerApprovalEntity
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class FirestoreCeoSyncSummary(
    val isAuthenticated: Boolean = false,
    val syncedUserId: String? = null,
    val syncedCollectionsCount: Int = 0,
    val lastSyncMessage: String = "Sign in with Google to sync AI CEO data to Cloud Firestore."
)

/**
 * Phase 33 Section 7: Cloud Firestore synchronization repository for all 8 AI CEO collections
 * under `/users/{userId}/`:
 * - departments
 * - agents
 * - tasks
 * - task_logs
 * - approvals
 * - business_reports
 * - performance_metrics
 * - company_settings
 *
 * Uses the provisioned named database (`R.string.firestore_database_id`), never parameterless
 * `Firebase.firestore`, never `signInAnonymously()`, and matches `firestore.rules` 1:1.
 */
class CeoFirestoreSyncRepository(
    private val context: Context,
    private val firestoreProvider: () -> FirebaseFirestore? = {
        runCatching {
            val dbId = com.example.util.AppRuntimeConfig.resolveFirestoreDatabaseId(context)
            FirebaseFirestore.getInstance(dbId)
        }.getOrNull()
    },
    private val authProvider: () -> FirebaseAuth? = {
        runCatching { FirebaseAuth.getInstance() }.getOrNull()
    }
) {
    private fun currentUid(): String? = authProvider()?.currentUser?.uid?.takeIf { it.isNotBlank() }

    private fun handleSyncError(e: Exception, collection: String): Result<Unit> {
        Log.e("CeoFirestoreSync", "Firestore write failed on $collection: ${e.message}", e)
        return Result.failure(e)
    }

    suspend fun syncDepartment(dept: AiCompanyDepartmentEntity): Result<Unit> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Google Sign-In required for Firestore sync."))
        val db = firestoreProvider() ?: return Result.failure(IllegalStateException("Firestore instance unavailable."))
        return try {
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "departmentId" to dept.departmentId,
                "code" to dept.code,
                "departmentName" to dept.departmentName.take(120),
                "assignedAgentName" to dept.assignedAgentName.take(120),
                "status" to dept.status,
                "permissionBoundary" to "ROUTINE_OPERATIONS_ONLY",
                "healthScorePercent" to dept.healthScorePercent.coerceIn(0, 100)
            )
            val deptRef = db.collection("users").document(uid)
                .collection("departments").document(dept.departmentId)
            com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
                .upsertPreservingCreatedAt(deptRef, payload, includeUpdatedAt = true)

            val agentId = "agent_${dept.departmentId}"
            val agentPayload = mapOf<String, Any>(
                "userId" to uid,
                "agentId" to agentId,
                "departmentId" to dept.departmentId,
                "agentName" to dept.assignedAgentName.take(120),
                "roleTitle" to dept.missionSummary.take(160),
                "status" to if (dept.status == "PAUSED") "PAUSED" else "READY",
                "canSelfEscalate" to false
            )
            val agentRef = db.collection("users").document(uid)
                .collection("agents").document(agentId)
            com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
                .upsertPreservingCreatedAt(agentRef, agentPayload, includeUpdatedAt = true)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleSyncError(e, "users/$uid/departments/${dept.departmentId}")
        }
    }

    suspend fun syncTask(task: AiCeoTaskEntity): Result<Unit> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Google Sign-In required for Firestore sync."))
        val db = firestoreProvider() ?: return Result.failure(IllegalStateException("Firestore instance unavailable."))
        return try {
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("taskId", task.taskId)
                put("dedupKey", task.dedupKey.take(160))
                put("departmentId", task.departmentId)
                put("title", task.title.take(200))
                put("priority", task.priority)
                put("status", task.status)
                put("retryCount", task.retryCount.coerceIn(0, 10))
                put("requiresOwnerApproval", task.requiresOwnerApproval)
                task.resultSummary?.takeIf { it.isNotBlank() }?.let { put("resultSummary", it.take(4000)) }
            }
            val taskRef = db.collection("users").document(uid)
                .collection("tasks").document(task.taskId)
            com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
                .upsertPreservingCreatedAt(taskRef, payload, includeUpdatedAt = true)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleSyncError(e, "users/$uid/tasks/${task.taskId}")
        }
    }

    suspend fun appendTaskLog(
        logId: String,
        taskId: String,
        departmentId: String,
        action: String,
        summary: String,
        severity: String
    ): Result<Unit> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Google Sign-In required for Firestore sync."))
        val db = firestoreProvider() ?: return Result.failure(IllegalStateException("Firestore instance unavailable."))
        return try {
            val payload = mapOf(
                "userId" to uid,
                "logId" to logId,
                "taskId" to taskId,
                "departmentId" to departmentId,
                "action" to action.take(100),
                "summary" to summary.take(2000),
                "severity" to if (severity in setOf("INFO", "WARNING", "CRITICAL")) severity else "INFO",
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("task_logs").document(logId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleSyncError(e, "users/$uid/task_logs/$logId")
        }
    }

    suspend fun syncApproval(approval: AiOwnerApprovalEntity): Result<Unit> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Google Sign-In required for Firestore sync."))
        val db = firestoreProvider() ?: return Result.failure(IllegalStateException("Firestore instance unavailable."))
        return try {
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("approvalId", approval.approvalId)
                put("category", approval.category)
                put("requestedByDepartmentId", approval.requestedByDepartmentId)
                put("title", approval.title.take(200))
                put("riskLevel", approval.riskLevel)
                put("status", approval.status)
                approval.ownerDecisionNote?.takeIf { it.isNotBlank() }?.let { put("ownerDecisionNote", it.take(1000)) }
            }
            val approvalRef = db.collection("users").document(uid)
                .collection("approvals").document(approval.approvalId)
            com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
                .upsertPreservingCreatedAt(approvalRef, payload, includeUpdatedAt = true)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleSyncError(e, "users/$uid/approvals/${approval.approvalId}")
        }
    }

    suspend fun syncBusinessReport(reportId: String, report: ExecutiveBiReport): Result<Unit> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Google Sign-In required for Firestore sync."))
        val db = firestoreProvider() ?: return Result.failure(IllegalStateException("Firestore instance unavailable."))
        return try {
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "reportId" to reportId,
                "periodType" to report.periodType,
                "dataProvenance" to "VERIFIED_ACTUAL",
                "summary" to report.executiveSummary.take(6000),
                "verifiedRevenueUsd" to report.verifiedRevenueUsd.coerceAtLeast(0.0),
                "operatingExpensesUsd" to report.verifiedExpensesUsd.coerceAtLeast(0.0)
            )
            val reportRef = db.collection("users").document(uid)
                .collection("business_reports").document(reportId)
            com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
                .upsertPreservingCreatedAt(reportRef, payload, includeUpdatedAt = true)

            val metricId = "metric_health_${report.periodType.lowercase()}"
            val metricPayload = mapOf<String, Any>(
                "userId" to uid,
                "metricId" to metricId,
                "departmentId" to "dept_ai_cto",
                "metricKey" to "technical_health_score",
                "metricValue" to report.technicalHealthScorePercent,
                "dataProvenance" to "VERIFIED_ACTUAL"
            )
            val metricRef = db.collection("users").document(uid)
                .collection("performance_metrics").document(metricId)
            com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
                .upsertPreservingCreatedAt(metricRef, metricPayload, includeUpdatedAt = true)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleSyncError(e, "users/$uid/business_reports/$reportId")
        }
    }

    suspend fun syncCompanySettings(
        config: AiCeoCompanyConfigEntity,
        monthlyAdBudgetLimitUsd: Double
    ): Result<Unit> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Google Sign-In required for Firestore sync."))
        val db = firestoreProvider() ?: return Result.failure(IllegalStateException("Firestore instance unavailable."))
        return try {
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "settingId" to "company_settings_primary",
                "ownerName" to config.founderOwnerName.take(120),
                "operatingMode" to config.operatingMode,
                "globalAiPaused" to config.isGlobalAiPaused,
                "emergencyStopped" to config.isEmergencyStopped,
                "monthlyAdBudgetLimitUsd" to monthlyAdBudgetLimitUsd.coerceIn(0.0, 1_000_000.0),
                "maxTasksPerHour" to config.maxTasksPerHour.coerceIn(1, 200)
            )
            val settingsRef = db.collection("users").document(uid)
                .collection("company_settings").document("company_settings_primary")
            com.example.data.firestore.FirestoreImmutableCreatedAtUpsert
                .upsertPreservingCreatedAt(settingsRef, payload, includeUpdatedAt = true)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleSyncError(e, "users/$uid/company_settings/company_settings_primary")
        }
    }

    fun getCurrentSyncStatus(): FirestoreCeoSyncSummary {
        val uid = currentUid()
        return if (uid == null) {
            FirestoreCeoSyncSummary(
                isAuthenticated = false,
                syncedUserId = null,
                syncedCollectionsCount = 0,
                lastSyncMessage = "Not signed in — local Room mode active. Sign in with Google to sync 8 Cloud Firestore collections."
            )
        } else {
            FirestoreCeoSyncSummary(
                isAuthenticated = true,
                syncedUserId = uid,
                syncedCollectionsCount = 8,
                lastSyncMessage = "Google Auth verified ($uid) — ready to sync 8 owner-scoped Firestore collections."
            )
        }
    }
}
