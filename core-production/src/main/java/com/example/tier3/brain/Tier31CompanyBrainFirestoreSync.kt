package com.example.tier3.brain

import android.content.Context
import android.util.Log
import com.example.data.local.Tier31CompanyMemoryEntity
import com.example.data.local.Tier31DepartmentMessageEntity
import com.example.data.local.Tier31KnowledgeGraphNodeEntity
import com.example.data.local.Tier31OrchestratedTaskEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * TIER 3.1 — ZERO-TRUST CLOUD FIRESTORE SYNC FOR SHARED COMPANY BRAIN.
 * - Always uses named database from R.string.firestore_database_id (NEVER default).
 * - Never calls signInAnonymously(); fails fast cleanly if unauthenticated.
 * - Strict payload parity with firestore.rules under /users/{userId}/projects/{projectId}/...
 */
class Tier31CompanyBrainFirestoreSync(private val context: Context?) {

    private fun resolveDbAndUid(): Pair<FirebaseFirestore, String>? {
        val ctx = context ?: return null
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (uid.isNullOrBlank()) return null
        val dbId = runCatching { com.example.util.AppRuntimeConfig.resolveFirestoreDatabaseId(ctx) }.getOrNull()
        if (dbId.isNullOrBlank()) return null
        val db = runCatching { FirebaseFirestore.getInstance(dbId) }.getOrNull() ?: return null
        return db to uid
    }

    fun buildMemoryPayload(uid: String, entry: Tier31CompanyMemoryEntity): Map<String, Any> = mapOf(
        "memoryId" to entry.memoryId,
        "userId" to uid,
        "projectId" to entry.projectId,
        "memoryCategory" to entry.memoryCategory,
        "memoryKey" to entry.memoryKey.take(120),
        "ownerDepartment" to entry.ownerDepartment,
        "allowedDepartmentsCsv" to entry.allowedDepartmentsCsv.take(300),
        "title" to entry.title.take(160),
        "contentJson" to entry.contentJson.take(4000),
        "version" to entry.version.coerceAtLeast(1),
        "contentSha256" to entry.contentSha256.take(64),
        "approvedByOwner" to entry.approvedByOwner,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun buildTaskPayload(uid: String, task: Tier31OrchestratedTaskEntity): Map<String, Any> = buildMap {
        put("taskId", task.taskId)
        put("userId", uid)
        put("projectId", task.projectId)
        put("dedupKey", task.dedupKey.take(120))
        put("title", task.title.take(160))
        put("responsibleDepartment", task.responsibleDepartment)
        put("assignedAgent", task.assignedAgent.take(120))
        put("priority", task.priority.coerceIn(1, 5))
        put("status", task.status)
        put("retryCount", task.retryCount.coerceAtLeast(0))
        put("maxRetries", task.maxRetries.coerceIn(0, 5))
        put("requiresOwnerApproval", task.requiresOwnerApproval)
        put("ownerApprovalStatus", task.ownerApprovalStatus)
        put("estimatedCostInr", task.estimatedCostInr.coerceAtLeast(0.0))
        task.lastErrorMessage?.takeIf { it.isNotBlank() }?.let { put("lastErrorMessage", it.take(500)) }
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun normalizeMessageType(rawType: String): String {
        val upper = rawType.trim().uppercase()
        return when {
            upper in ALLOWED_FIRESTORE_MESSAGE_TYPES -> upper
            upper == "STAGE_HANDOFF" || upper == "COMPLETION_REPORT" -> "HANDOFF"
            upper == "REVIEW_REQUEST" -> "QC_FEEDBACK"
            else -> "HANDOFF"
        }
    }

    fun buildMessagePayload(uid: String, msg: Tier31DepartmentMessageEntity): Map<String, Any> = mapOf(
        "messageId" to msg.messageId,
        "userId" to uid,
        "projectId" to msg.projectId,
        "fromDepartment" to msg.fromDepartment,
        "toDepartment" to msg.toDepartment,
        "messageType" to normalizeMessageType(msg.messageType),
        "approvedInputRefsJson" to msg.approvedInputRefsJson.take(2000),
        "structuredOutputPayloadJson" to msg.structuredOutputPayloadJson.take(4000).ifBlank { "{}" },
        "acknowledged" to msg.acknowledged,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun buildGraphNodePayload(uid: String, node: Tier31KnowledgeGraphNodeEntity): Map<String, Any> = mapOf(
        "nodeId" to node.nodeId,
        "userId" to uid,
        "projectId" to node.projectId,
        "nodeType" to node.nodeType,
        "refId" to node.refId.take(120),
        "label" to node.label.take(160),
        "ownerDepartment" to node.ownerDepartment,
        "status" to node.status.take(48),
        "lockedFromDeletion" to node.lockedFromDeletion,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    suspend fun syncMemory(entry: Tier31CompanyMemoryEntity): Result<Unit> {
        val (db, uid) = resolveDbAndUid()
            ?: return Result.failure(IllegalStateException("Google Sign-In required for Firestore sync."))
        return try {
            db.collection("users").document(uid)
                .collection("projects").document(entry.projectId)
                .collection("company_brain_memory").document(entry.memoryId)
                .set(buildMemoryPayload(uid, entry), SetOptions.merge()).await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncMemory deferred (Room preserved): ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun syncTask(task: Tier31OrchestratedTaskEntity): Result<Unit> {
        val (db, uid) = resolveDbAndUid()
            ?: return Result.failure(IllegalStateException("Google Sign-In required for Firestore sync."))
        return try {
            db.collection("users").document(uid)
                .collection("projects").document(task.projectId)
                .collection("company_brain_tasks").document(task.taskId)
                .set(buildTaskPayload(uid, task), SetOptions.merge()).await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncTask deferred (Room preserved): ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun syncMessage(msg: Tier31DepartmentMessageEntity): Result<Unit> {
        val (db, uid) = resolveDbAndUid()
            ?: return Result.failure(IllegalStateException("Google Sign-In required for Firestore sync."))
        return try {
            db.collection("users").document(uid)
                .collection("projects").document(msg.projectId)
                .collection("company_brain_messages").document(msg.messageId)
                .set(buildMessagePayload(uid, msg), SetOptions.merge()).await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncMessage deferred (Room preserved): ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun syncGraphNode(node: Tier31KnowledgeGraphNodeEntity): Result<Unit> {
        val (db, uid) = resolveDbAndUid()
            ?: return Result.failure(IllegalStateException("Google Sign-In required for Firestore sync."))
        return try {
            db.collection("users").document(uid)
                .collection("projects").document(node.projectId)
                .collection("company_brain_graph").document(node.nodeId)
                .set(buildGraphNodePayload(uid, node), SetOptions.merge()).await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncGraphNode deferred (Room preserved): ${e.message}")
            Result.failure(e)
        }
    }

    companion object {
        private const val TAG = "Tier31BrainSync"
        val ALLOWED_FIRESTORE_MESSAGE_TYPES = setOf(
            "HANDOFF",
            "DIRECTIVE",
            "QC_FEEDBACK",
            "APPROVAL_ESCALATION"
        )
    }
}
