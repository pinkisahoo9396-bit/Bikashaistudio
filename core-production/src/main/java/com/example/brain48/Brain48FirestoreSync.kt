package com.example.brain48

import android.content.Context
import android.util.Log
import com.example.data.local.Phase48BrainControlEntity
import com.example.data.local.Phase48BrainDepartmentEntity
import com.example.data.local.Phase48SoftwareUpgradeEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Zero-trust Cloud Firestore sync for Phase 48 One-Click Supreme Autonomous AI Company Brain.
 */
class Brain48FirestoreSync(private val context: Context?) {

    private fun resolveDbAndUid(): Pair<FirebaseFirestore, String>? {
        val ctx = context ?: return null
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (uid.isNullOrBlank()) return null
        val dbId = runCatching { com.example.util.AppRuntimeConfig.resolveFirestoreDatabaseId(ctx) }.getOrNull()
        if (dbId.isNullOrBlank()) return null
        val db = runCatching { FirebaseFirestore.getInstance(dbId) }.getOrNull() ?: return null
        return db to uid
    }

    suspend fun syncDepartment(dept: Phase48BrainDepartmentEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "deptCode" to dept.deptCode,
                "displayName" to dept.displayName.take(80),
                "permissionLevel" to dept.permissionLevel,
                "monthlyBudgetLimitInr" to dept.monthlyBudgetLimitInr.coerceAtLeast(0.0),
                "honestStatus" to dept.honestStatus,
                "healthPercent" to dept.healthPercent.coerceIn(0, 100),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("brain_departments").document(dept.deptCode)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncDepartment deferred (Room preserved): ${e.message}")
        }
    }

    suspend fun syncSoftwareUpgrade(upgrade: Phase48SoftwareUpgradeEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "upgradeId" to upgrade.upgradeId,
                "title" to upgrade.title.take(160),
                "permissionLevel" to upgrade.permissionLevel,
                "stageCode" to upgrade.stageCode,
                "securityAuditPassed" to upgrade.securityAuditPassed,
                "dynamicCodeLoadingUsed" to false,
                "requiresOwnerApprovalForProd" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("brain_upgrades").document(upgrade.upgradeId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncSoftwareUpgrade deferred (Room preserved): ${e.message}")
        }
    }

    suspend fun syncControl(control: Phase48BrainControlEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "configId" to control.configId,
                "ownerName" to control.ownerName,
                "level1AutonomousEnabled" to control.level1AutonomousEnabled,
                "level2ControlledExecutionEnabled" to control.level2ControlledExecutionEnabled,
                "level3OwnerApprovalEnforced" to true,
                "emergencyStopActive" to control.emergencyStopActive,
                "companyHealthScorePercent" to control.companyHealthScorePercent.coerceIn(0, 100),
                "totalOneClickRuns" to control.totalOneClickRuns.coerceAtLeast(0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("brain_control").document(control.configId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncControl deferred (Room preserved): ${e.message}")
        }
    }

    companion object {
        private const val TAG = "Brain48Sync"
    }
}
