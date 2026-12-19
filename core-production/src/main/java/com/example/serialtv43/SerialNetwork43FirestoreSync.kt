package com.example.serialtv43

import android.content.Context
import android.util.Log
import com.example.data.local.Phase43DailyEpgSlotEntity
import com.example.data.local.Phase43SerialNetworkControlEntity
import com.example.data.local.Phase43SerialShowEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Zero-trust Cloud Firestore sync for Phase 43 PaAbXstreem Global Serial Television Network.
 * Always resolves named DB via R.string.firestore_database_id and scopes under /users/{uid}/.
 */
class SerialNetwork43FirestoreSync(private val context: Context?) {

    private fun resolveDbAndUid(): Pair<FirebaseFirestore, String>? {
        val ctx = context ?: return null
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (uid.isNullOrBlank()) return null
        val dbId = runCatching { com.example.util.AppRuntimeConfig.resolveFirestoreDatabaseId(ctx) }.getOrNull()
        if (dbId.isNullOrBlank()) return null
        val db = runCatching { FirebaseFirestore.getInstance(dbId) }.getOrNull() ?: return null
        return db to uid
    }

    suspend fun syncSerialShow(show: Phase43SerialShowEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "serialId" to show.serialId,
                "title" to show.title.take(120),
                "genre" to show.genre,
                "primaryLanguageCode" to show.primaryLanguageCode,
                "targetEpisodeCount" to show.targetEpisodeCount.coerceIn(1, 1000),
                "episodesCreatedCount" to show.episodesCreatedCount.coerceAtLeast(0),
                "verifiedBufferCount" to show.verifiedBufferCount.coerceAtLeast(0),
                "isOriginalOrLicensed" to show.isOriginalOrLicensed,
                "isOwnerApprovedBackup" to show.isOwnerApprovedBackup,
                "operationalStatus" to show.operationalStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("serial_network_shows").document(show.serialId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncSerialShow deferred (local Room preserved): ${e.message}")
        }
    }

    suspend fun syncEpgSlot(slot: Phase43DailyEpgSlotEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "slotId" to slot.slotId,
                "broadcastDateIst" to slot.broadcastDateIst,
                "slotIndex" to slot.slotIndex.coerceIn(0, 143),
                "timezoneId" to slot.timezoneId,
                "startTimeIst" to slot.startTimeIst,
                "endTimeIst" to slot.endTimeIst,
                "serialId" to slot.serialId,
                "episodeNumber" to slot.episodeNumber.coerceIn(1, 1000),
                "slotStatus" to slot.slotStatus,
                "isBackupSubstituted" to slot.isBackupSubstituted,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("serial_network_schedule").document(slot.slotId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncEpgSlot deferred (local Room preserved): ${e.message}")
        }
    }

    suspend fun syncControl(control: Phase43SerialNetworkControlEntity) {
        val (db, uid) = resolveDbAndUid() ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "configId" to control.configId,
                "ownerName" to control.ownerName,
                "defaultTimezone" to control.defaultTimezone,
                "fullAutonomousModeEnabled" to control.fullAutonomousModeEnabled,
                "publishingPaused" to control.publishingPaused,
                "emergencyStopActive" to control.emergencyStopActive,
                "monthlyExpenseLimitInr" to control.monthlyExpenseLimitInr.coerceAtLeast(0.0),
                "verifiedRevenueInr" to control.verifiedRevenueInr.coerceAtLeast(0.0),
                "currentLiveSlotIndex" to control.currentLiveSlotIndex.coerceIn(0, 143),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("serial_network_control").document(control.configId)
                .set(payload, SetOptions.merge()).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "syncControl deferred (local Room preserved): ${e.message}")
        }
    }

    companion object {
        private const val TAG = "SerialNetwork43Sync"
    }
}
