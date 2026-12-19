package com.example.data.firestore

import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

/**
 * Zero-trust Firestore upsert helper that preserves immutable `createdAt` fields on updates.
 *
 * `firestore.rules` strictly enforces `incoming().createdAt == existing().createdAt` and
 * `data.createdAt <= request.time` on `allow update`. Calling `.set(payload)` with
 * `"createdAt" to FieldValue.serverTimestamp()` on an existing document overwrites `createdAt`
 * with the new server time and triggers `PERMISSION_DENIED`.
 *
 * This helper:
 * - On create (`!exists`): writes [payload] plus `createdAt = FieldValue.serverTimestamp()`
 *   (and `updatedAt = FieldValue.serverTimestamp()` when [includeUpdatedAt] is true).
 * - On update (`exists`): omits `createdAt` and merges via [SetOptions.merge] so Firestore
 *   preserves `existing().createdAt` identically while updating mutable fields and `updatedAt`.
 *
 * Never weakens security rules or bypasses authentication.
 */
object FirestoreImmutableCreatedAtUpsert {

    /**
     * Pure helper (JVM-testable without live Firestore) that builds the rules-compliant
     * create or update payload for collections with immutable `createdAt`.
     */
    fun buildUpsertPayload(
        basePayload: Map<String, Any>,
        documentExists: Boolean,
        includeUpdatedAt: Boolean = true,
        serverTimestampValue: Any = FieldValue.serverTimestamp()
    ): Map<String, Any> {
        val cleaned = basePayload.toMutableMap()
        if (documentExists) {
            cleaned.remove("createdAt")
        } else {
            cleaned["createdAt"] = serverTimestampValue
        }
        if (includeUpdatedAt) {
            cleaned["updatedAt"] = serverTimestampValue
        }
        return cleaned
    }

    /**
     * Performs an existence-aware upsert on [docRef] preserving immutable `createdAt` on updates.
     */
    suspend fun upsertPreservingCreatedAt(
        docRef: DocumentReference,
        basePayload: Map<String, Any>,
        includeUpdatedAt: Boolean = true
    ) {
        val exists = docRef.get().await().exists()
        val payload = buildUpsertPayload(
            basePayload = basePayload,
            documentExists = exists,
            includeUpdatedAt = includeUpdatedAt
        )
        if (exists) {
            docRef.set(payload, SetOptions.merge()).await()
        } else {
            docRef.set(payload).await()
        }
    }
}
