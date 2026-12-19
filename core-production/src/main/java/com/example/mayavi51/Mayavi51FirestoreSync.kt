package com.example.mayavi51

import android.content.Context
import android.util.Log
import com.example.data.local.Phase51AuditLogEntity
import com.example.data.local.Phase51CharacterDnaEntity
import com.example.data.local.Phase51LegalKnowledgeEntity
import com.example.data.local.Phase51LegalMayaviControlEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Zero-trust Cloud Firestore sync for Phase 51 Supreme Legal Intelligence & Mayavi Creative Transformation Studio.
 * Always resolves named database via R.string.firestore_database_id (never default DB, never anonymous auth).
 */
class Mayavi51FirestoreSync(private val context: Context?) {

    private fun resolveDbAndUid(): Pair<FirebaseFirestore, String>? {
        val ctx = context ?: return null
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (uid.isNullOrBlank()) return null
        val dbId = runCatching { com.example.util.AppRuntimeConfig.resolveFirestoreDatabaseId(ctx) }.getOrNull()
        if (dbId.isNullOrBlank()) return null
        val db = runCatching { FirebaseFirestore.getInstance(dbId) }.getOrNull() ?: return null
        return db to uid
    }

    suspend fun syncLegalKnowledge(item: Phase51LegalKnowledgeEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "legalId" to item.legalId,
                "topicCode" to item.topicCode,
                "domainCategory" to item.domainCategory,
                "assignedAgentName" to item.assignedAgentName.take(80),
                "professionalLegalReviewRequired" to item.professionalLegalReviewRequired,
                "impersonatesLicensedLawyerOrCourt" to false,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("mayavi51_legal_compliance").document(item.legalId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncLegalKnowledge deferred (Room preserved): ${e.message}")
        }
    }

    suspend fun syncCharacterDna(character: Phase51CharacterDnaEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "characterId" to character.characterId,
                "characterCode" to character.characterCode,
                "displayName" to character.displayName.take(80),
                "sourceType" to character.sourceType,
                "isRealPersonLikeness" to character.isRealPersonLikeness,
                "likenessConsentVerified" to character.likenessConsentVerified,
                "sensitiveAttributesInferred" to false,
                "revokedOrDeleted" to character.revokedOrDeleted,
                "honestStatus" to character.honestStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("mayavi51_character_dna").document(character.characterId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncCharacterDna deferred (Room preserved): ${e.message}")
        }
    }

    suspend fun syncControl(control: Phase51LegalMayaviControlEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "configId" to control.configId,
                "ownerName" to control.ownerName.take(80),
                "aiDisclosureEnforced" to control.aiDisclosureEnforced,
                "likenessConsentEnforced" to control.likenessConsentEnforced,
                "copyrightRightsEnforced" to control.copyrightRightsEnforced,
                "emergencyShutdownActive" to control.emergencyShutdownActive,
                "claimsExistingGoogle10PercentDeal" to false,
                "totalMasterTransformRuns" to control.totalMasterTransformRuns.coerceAtLeast(0),
                "totalAbuseReportsLogged" to control.totalAbuseReportsLogged.coerceAtLeast(0),
                "totalDataDeletionsCompleted" to control.totalDataDeletionsCompleted.coerceAtLeast(0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("mayavi51_control").document(control.configId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncControl deferred (Room preserved): ${e.message}")
        }
    }

    suspend fun syncAuditLog(log: Phase51AuditLogEntity) {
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
                .collection("mayavi51_audit_logs").document(log.auditId)
                .set(payload).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncAuditLog deferred (Room preserved): ${e.message}")
        }
    }

    companion object {
        private const val TAG = "Mayavi51Sync"
    }
}
