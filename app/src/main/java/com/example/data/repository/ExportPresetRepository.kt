package com.example.data.repository

import com.example.data.firestore.CinematicAspectRatio
import com.example.data.firestore.ExportCodec
import com.example.data.firestore.ExportFrameRate
import com.example.data.firestore.ExportResolution
import com.example.data.firestore.FirestoreExportPreset
import com.example.data.firestore.OperationType
import com.example.data.firestore.computeExportDimensions
import com.example.data.firestore.handleFirestoreError
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Cloud Firestore repository for managing user-scoped cinema export presets under:
 * `users/{userId}/export_presets/{presetId}`
 *
 * Enforces Google Sign-In authentication before issuing any Firestore queries or mutations
 * and aligns all payloads and field invariants with `firestore.rules`.
 */
@Singleton
class ExportPresetRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {

    fun currentUserIdOrNull(): String? = auth.currentUser?.uid

    private fun requireAuthenticatedUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Google Sign-In required to access cinema export presets.")
    }

    private fun presetsCollection(userId: String) =
        firestore.collection("users")
            .document(userId)
            .collection("export_presets")

    /**
     * Streams real-time export presets for the authenticated owner [userId].
     * Closes with an [IllegalStateException] if invoked while unauthenticated or mismatched.
     */
    fun observePresets(userId: String): Flow<List<FirestoreExportPreset>> = callbackFlow {
        val colPath = "users/$userId/export_presets"
        if (auth.currentUser?.uid != userId) {
            val authErr = IllegalStateException("Google Sign-In required to observe export presets.")
            close(authErr)
            return@callbackFlow
        }

        val registration = presetsCollection(userId)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, colPath)
                    close(error)
                    return@addSnapshotListener
                }
                val presets = snapshot?.toObjects(FirestoreExportPreset::class.java).orEmpty()
                trySend(presets)
            }

        awaitClose {
            registration.remove()
        }
    }

    /**
     * Fetches a single export preset document belonging to the signed-in user.
     */
    suspend fun getPresetById(presetId: String): Result<FirestoreExportPreset?> {
        val sanitizedId = sanitizeId(presetId)
        val uid = try {
            requireAuthenticatedUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docPath = "users/$uid/export_presets/$sanitizedId"
        return try {
            val snap = presetsCollection(uid).document(sanitizedId).get().await()
            val preset = snap.toObject(FirestoreExportPreset::class.java)
            Result.success(preset)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.READ, docPath)
            Result.failure(e)
        }
    }

    /**
     * Lists all export presets for the currently authenticated user once.
     */
    suspend fun listPresets(): Result<List<FirestoreExportPreset>> {
        val uid = try {
            requireAuthenticatedUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val colPath = "users/$uid/export_presets"
        return try {
            val snapshot = presetsCollection(uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .get()
                .await()
            Result.success(snapshot.toObjects(FirestoreExportPreset::class.java))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, colPath)
            Result.failure(e)
        }
    }

    /**
     * Creates or updates a cinema export preset in Firestore.
     *
     * Note: [FirestoreExportPreset.id] is annotated with `@DocumentId`, so `"id"` is never
     * written into the serialized payload. Existing documents are updated via `.update(...)`
     * to preserve immutable `createdAt`, `userId`, and `presetId` fields enforced by `firestore.rules`.
     */
    suspend fun savePreset(preset: FirestoreExportPreset): Result<FirestoreExportPreset> {
        val uid = try {
            requireAuthenticatedUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        val resolvedId = sanitizeId(
            preset.presetId.ifBlank { preset.id }.ifBlank {
                "preset_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            }
        )
        val docPath = "users/$uid/export_presets/$resolvedId"
        val docRef = presetsCollection(uid).document(resolvedId)

        val resolvedResolution = ExportResolution.fromKey(preset.resolution)
        val resolvedFps = ExportFrameRate.fromFps(preset.frameRate)
        val resolvedAspect = CinematicAspectRatio.fromKey(preset.aspectRatio)
        val (computedW, computedH) = computeExportDimensions(resolvedResolution, resolvedAspect)
        val resolvedCodec = ExportCodec.fromId(preset.codec)
        val normalizedName = preset.name.trim().ifBlank {
            "${resolvedResolution.key} ${resolvedAspect.label} ${resolvedFps.fps}p"
        }.take(80)
        val clampedBitrate = preset.bitrateMbps.coerceIn(4, 150)

        return try {
            val exists = docRef.get().await().exists()
            if (exists) {
                val updatePayload = hashMapOf<String, Any>(
                    "name" to normalizedName,
                    "resolution" to resolvedResolution.key,
                    "frameRate" to resolvedFps.fps,
                    "aspectRatio" to resolvedAspect.ratioKey,
                    "width" to computedW,
                    "height" to computedH,
                    "bitrateMbps" to clampedBitrate,
                    "codec" to resolvedCodec.id,
                    "colorProfile" to preset.colorProfile.take(60),
                    "includeSubtitles" to preset.includeSubtitles,
                    "includeTitleCard" to preset.includeTitleCard,
                    "isDefault" to preset.isDefault,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "presetId" to resolvedId,
                    "name" to normalizedName,
                    "resolution" to resolvedResolution.key,
                    "frameRate" to resolvedFps.fps,
                    "aspectRatio" to resolvedAspect.ratioKey,
                    "width" to computedW,
                    "height" to computedH,
                    "bitrateMbps" to clampedBitrate,
                    "codec" to resolvedCodec.id,
                    "colorProfile" to preset.colorProfile.take(60),
                    "includeSubtitles" to preset.includeSubtitles,
                    "includeTitleCard" to preset.includeTitleCard,
                    "isDefault" to preset.isDefault,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }

            if (preset.isDefault) {
                clearOtherDefaults(uid = uid, activePresetId = resolvedId)
            }

            val saved = preset.copy(
                id = resolvedId,
                userId = uid,
                presetId = resolvedId,
                name = normalizedName,
                resolution = resolvedResolution.key,
                frameRate = resolvedFps.fps,
                aspectRatio = resolvedAspect.ratioKey,
                width = computedW,
                height = computedH,
                bitrateMbps = clampedBitrate,
                codec = resolvedCodec.id
            )
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Atomically marks [presetId] as the default export preset and clears previous defaults.
     */
    suspend fun setDefaultPreset(presetId: String): Result<Unit> {
        val uid = try {
            requireAuthenticatedUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val sanitizedId = sanitizeId(presetId)
        val colPath = "users/$uid/export_presets"
        return try {
            val currentDefaults = presetsCollection(uid)
                .whereEqualTo("isDefault", true)
                .get()
                .await()
            val batch = firestore.batch()
            for (doc in currentDefaults.documents) {
                if (doc.id != sanitizedId) {
                    batch.update(
                        doc.reference,
                        mapOf(
                            "isDefault" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.update(
                presetsCollection(uid).document(sanitizedId),
                mapOf(
                    "isDefault" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.BATCH, colPath)
            Result.failure(e)
        }
    }

    /**
     * Deletes an export preset document owned by the signed-in user.
     */
    suspend fun deletePreset(presetId: String): Result<Unit> {
        val uid = try {
            requireAuthenticatedUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val sanitizedId = sanitizeId(presetId)
        val docPath = "users/$uid/export_presets/$sanitizedId"
        return try {
            presetsCollection(uid).document(sanitizedId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Seeds three curated theatrical and OTT export presets if the user explicitly requests starters.
     */
    suspend fun seedStarterPresets(): Result<Int> {
        val uid = try {
            requireAuthenticatedUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        val starters = listOf(
            FirestoreExportPreset(
                id = "preset_4k_scope_24p",
                userId = uid,
                presetId = "preset_4k_scope_24p",
                name = "4K Anamorphic Theatrical",
                resolution = ExportResolution.UHD_4K.key,
                frameRate = ExportFrameRate.FPS_24.fps,
                aspectRatio = CinematicAspectRatio.SCOPE_239.ratioKey,
                width = 3840,
                height = 1606,
                bitrateMbps = 45,
                codec = ExportCodec.H265_HEVC.id,
                colorProfile = "ACEScg 10-bit Rec.2020",
                includeSubtitles = true,
                includeTitleCard = true,
                isDefault = true
            ),
            FirestoreExportPreset(
                id = "preset_1080p_widescreen_30p",
                userId = uid,
                presetId = "preset_1080p_widescreen_30p",
                name = "1080p OTT Streaming Master",
                resolution = ExportResolution.FULL_HD_1080P.key,
                frameRate = ExportFrameRate.FPS_30.fps,
                aspectRatio = CinematicAspectRatio.WIDESCREEN_16_9.ratioKey,
                width = 1920,
                height = 1080,
                bitrateMbps = 15,
                codec = ExportCodec.H264_AVC.id,
                colorProfile = "Rec.709 Studio Standard",
                includeSubtitles = true,
                includeTitleCard = true,
                isDefault = false
            ),
            FirestoreExportPreset(
                id = "preset_4k_imax_60p",
                userId = uid,
                presetId = "preset_4k_imax_60p",
                name = "4K IMAX HFR Action Master",
                resolution = ExportResolution.UHD_4K.key,
                frameRate = ExportFrameRate.FPS_60.fps,
                aspectRatio = CinematicAspectRatio.IMAX_190.ratioKey,
                width = 3840,
                height = 2022,
                bitrateMbps = 65,
                codec = ExportCodec.AV1_10BIT.id,
                colorProfile = "Dolby Vision 10-bit HDR",
                includeSubtitles = false,
                includeTitleCard = true,
                isDefault = false
            )
        )

        var savedCount = 0
        for (starter in starters) {
            val res = savePreset(starter)
            if (res.isFailure) {
                return Result.failure(res.exceptionOrNull() ?: IllegalStateException("Failed seeding starter presets"))
            }
            savedCount++
        }
        return Result.success(savedCount)
    }

    private suspend fun clearOtherDefaults(uid: String, activePresetId: String) {
        val currentDefaults = presetsCollection(uid)
            .whereEqualTo("isDefault", true)
            .get()
            .await()
        if (currentDefaults.isEmpty) return

        val batch = firestore.batch()
        var updates = 0
        for (doc in currentDefaults.documents) {
            if (doc.id != activePresetId) {
                batch.update(
                    doc.reference,
                    mapOf(
                        "isDefault" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                updates++
            }
        }
        if (updates > 0) {
            batch.commit().await()
        }
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return if (cleaned.isEmpty()) {
            "preset_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        } else {
            cleaned.take(120)
        }
    }
}
