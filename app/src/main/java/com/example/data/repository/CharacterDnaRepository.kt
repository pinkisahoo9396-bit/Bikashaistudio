package com.example.data.repository

import com.example.data.firestore.FirestoreCharacterDnaProfile
import com.example.data.firestore.OperationType
import com.example.data.firestore.buildCanonicalScenePromptAnchor
import com.example.data.firestore.handleFirestoreError
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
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
import kotlin.math.abs

/**
 * Cloud Firestore repository for Character DNA visual profiles under:
 * `users/{userId}/character_dna_profiles/{profileId}`
 *
 * Enforces Google Sign-In ownership checks, strict schema bounds matching `firestore.rules`,
 * server timestamps (`ESTIMATE` behavior on reads), immutable `userId`/`profileId`/`createdAt`,
 * and cross-scene consistency prompt anchor compilation.
 */
@Singleton
class CharacterDnaRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {

    fun currentUserIdOrNull(): String? = auth.currentUser?.uid

    private fun requireAuthenticatedUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException(
                "Google Sign-In required to save or sync Character DNA visual profiles in Cloud Firestore."
            )
    }

    private fun profilesCollection(userId: String) =
        firestore.collection("users")
            .document(userId)
            .collection("character_dna_profiles")

    /**
     * Observes real-time Character DNA visual profiles ordered by `updatedAt DESC` for [userId].
     */
    fun observeProfiles(
        userId: String,
        limitCount: Long = 50L
    ): Flow<List<FirestoreCharacterDnaProfile>> = callbackFlow {
        val colPath = "users/$userId/character_dna_profiles"
        if (auth.currentUser?.uid != userId) {
            close(IllegalStateException("Google Sign-In required to observe Character DNA profiles."))
            return@callbackFlow
        }

        val registration = profilesCollection(userId)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(limitCount.coerceIn(1L, 100L))
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(error, OperationType.LIST, colPath)
                    }
                    close(error)
                    return@addSnapshotListener
                }
                val profiles = snapshot?.toObjects(
                    FirestoreCharacterDnaProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).orEmpty()
                trySend(profiles)
            }

        awaitClose {
            registration.remove()
        }
    }

    /**
     * Fetches a single Character DNA profile by document ID.
     */
    suspend fun getProfileById(profileId: String): Result<FirestoreCharacterDnaProfile?> {
        val uid = try {
            requireAuthenticatedUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val sanitizedId = sanitizeId(profileId)
        val docPath = "users/$uid/character_dna_profiles/$sanitizedId"
        return try {
            val snap = profilesCollection(uid).document(sanitizedId).get().await()
            Result.success(
                snap.toObject(
                    FirestoreCharacterDnaProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    /**
     * Creates or updates a Character DNA visual profile in Cloud Firestore.
     * Automatically compiles `scenePromptAnchor` and clamps all fields to `firestore.rules` bounds.
     * Keeps `userId`, `profileId`, and `createdAt` immutable on updates.
     */
    suspend fun saveProfile(profile: FirestoreCharacterDnaProfile): Result<FirestoreCharacterDnaProfile> {
        val uid = try {
            requireAuthenticatedUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        val resolvedId = sanitizeId(
            profile.profileId.ifBlank { profile.id }.ifBlank {
                "dna_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            }
        )
        val docPath = "users/$uid/character_dna_profiles/$resolvedId"
        val docRef = profilesCollection(uid).document(resolvedId)

        val normalizedName = profile.name.trim().ifBlank { "UNTITLED CHARACTER" }.take(120)
        val normalizedProjectId = profile.projectId.trim().take(128)
        val normalizedRole = profile.role.trim().ifBlank { "Lead Protagonist" }.take(100)
        val normalizedAge = profile.ageAppearance.trim().take(160)
        val normalizedFacial = profile.facialFeatures.trim()
            .ifBlank { "Expressive symmetrical facial geometry, photorealistic skin micro-texture" }
            .take(1000)
        val normalizedEyes = profile.eyeDetails.trim().take(240)
        val normalizedHair = profile.hairStyle.trim().take(300)
        val normalizedSkin = profile.skinTone.trim().take(160)
        val normalizedBuild = profile.buildAndHeight.trim().take(240)
        val normalizedWardrobe = profile.signatureWardrobe.trim()
            .ifBlank { "Tailored dark cinema silhouette wardrobe" }
            .take(1000)
        val normalizedAccessories = profile.accessories.trim().take(400)
        val normalizedLighting = profile.lightingStyle.trim().ifBlank { "Anamorphic Rim Lighting" }.take(240)
        val normalizedPalette = profile.colorPalette.trim().ifBlank { "Obsidian Charcoal & Cinema Gold" }.take(240)
        val normalizedPersonality = profile.personality.trim().take(600)
        val normalizedVoice = profile.voiceTimbre.trim().take(300)
        val normalizedSeed = if (profile.consistencySeed in 1L..Int.MAX_VALUE.toLong()) {
            profile.consistencySeed
        } else {
            generateDeterministicSeed(normalizedName)
        }
        val normalizedTags = profile.styleTags
            .map { it.trim().take(40) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(12)
        val normalizedRefUri = profile.referenceImageUri?.trim()?.takeIf { it.isNotBlank() }?.take(1000)
        val normalizedUsageCount = profile.sceneUsageCount.coerceIn(0L, 10_000L)
        val compiledAnchor = profile.scenePromptAnchor.trim().ifBlank {
            buildCanonicalScenePromptAnchor(
                name = normalizedName,
                ageAppearance = normalizedAge,
                facialFeatures = normalizedFacial,
                eyeDetails = normalizedEyes,
                hairStyle = normalizedHair,
                skinTone = normalizedSkin,
                buildAndHeight = normalizedBuild,
                signatureWardrobe = normalizedWardrobe,
                accessories = normalizedAccessories,
                lightingStyle = normalizedLighting,
                colorPalette = normalizedPalette,
                consistencySeed = normalizedSeed
            )
        }.take(2000)

        return try {
            val exists = docRef.get().await().exists()
            if (exists) {
                val updatePayload = mutableMapOf<String, Any?>(
                    "projectId" to normalizedProjectId,
                    "name" to normalizedName,
                    "role" to normalizedRole,
                    "ageAppearance" to normalizedAge,
                    "facialFeatures" to normalizedFacial,
                    "eyeDetails" to normalizedEyes,
                    "hairStyle" to normalizedHair,
                    "skinTone" to normalizedSkin,
                    "buildAndHeight" to normalizedBuild,
                    "signatureWardrobe" to normalizedWardrobe,
                    "accessories" to normalizedAccessories,
                    "lightingStyle" to normalizedLighting,
                    "colorPalette" to normalizedPalette,
                    "personality" to normalizedPersonality,
                    "voiceTimbre" to normalizedVoice,
                    "consistencySeed" to normalizedSeed,
                    "identityLocked" to profile.identityLocked,
                    "scenePromptAnchor" to compiledAnchor,
                    "styleTags" to normalizedTags,
                    "referenceImageUri" to normalizedRefUri,
                    "sceneUsageCount" to normalizedUsageCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }.mapValues { it.value!! }
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "profileId" to resolvedId,
                    "projectId" to normalizedProjectId,
                    "name" to normalizedName,
                    "role" to normalizedRole,
                    "ageAppearance" to normalizedAge,
                    "facialFeatures" to normalizedFacial,
                    "eyeDetails" to normalizedEyes,
                    "hairStyle" to normalizedHair,
                    "skinTone" to normalizedSkin,
                    "buildAndHeight" to normalizedBuild,
                    "signatureWardrobe" to normalizedWardrobe,
                    "accessories" to normalizedAccessories,
                    "lightingStyle" to normalizedLighting,
                    "colorPalette" to normalizedPalette,
                    "personality" to normalizedPersonality,
                    "voiceTimbre" to normalizedVoice,
                    "consistencySeed" to normalizedSeed,
                    "identityLocked" to profile.identityLocked,
                    "scenePromptAnchor" to compiledAnchor,
                    "styleTags" to normalizedTags,
                    "referenceImageUri" to normalizedRefUri,
                    "sceneUsageCount" to normalizedUsageCount,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }.mapValues { it.value!! }
                docRef.set(createPayload).await()
            }

            val saved = profile.copy(
                id = resolvedId,
                userId = uid,
                profileId = resolvedId,
                projectId = normalizedProjectId,
                name = normalizedName,
                role = normalizedRole,
                ageAppearance = normalizedAge,
                facialFeatures = normalizedFacial,
                eyeDetails = normalizedEyes,
                hairStyle = normalizedHair,
                skinTone = normalizedSkin,
                buildAndHeight = normalizedBuild,
                signatureWardrobe = normalizedWardrobe,
                accessories = normalizedAccessories,
                lightingStyle = normalizedLighting,
                colorPalette = normalizedPalette,
                personality = normalizedPersonality,
                voiceTimbre = normalizedVoice,
                consistencySeed = normalizedSeed,
                scenePromptAnchor = compiledAnchor,
                styleTags = normalizedTags,
                referenceImageUri = normalizedRefUri,
                sceneUsageCount = normalizedUsageCount
            )
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Toggles whether a Character DNA profile is locked for automatic cross-scene visual injection.
     */
    suspend fun toggleIdentityLock(profileId: String, locked: Boolean): Result<Unit> {
        val uid = try {
            requireAuthenticatedUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val sanitizedId = sanitizeId(profileId)
        val docPath = "users/$uid/character_dna_profiles/$sanitizedId"
        return try {
            profilesCollection(uid).document(sanitizedId).update(
                mapOf(
                    "identityLocked" to locked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Records that a Character DNA profile was applied to a newly generated scene.
     */
    suspend fun incrementSceneUsage(profileId: String): Result<Unit> {
        val uid = try {
            requireAuthenticatedUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val sanitizedId = sanitizeId(profileId)
        val docPath = "users/$uid/character_dna_profiles/$sanitizedId"
        return try {
            profilesCollection(uid).document(sanitizedId).update(
                mapOf(
                    "sceneUsageCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Deletes a Character DNA profile document owned by the signed-in user.
     */
    suspend fun deleteProfile(profileId: String): Result<Unit> {
        val uid = try {
            requireAuthenticatedUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val sanitizedId = sanitizeId(profileId)
        val docPath = "users/$uid/character_dna_profiles/$sanitizedId"
        return try {
            profilesCollection(uid).document(sanitizedId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Seeds 3 production-ready cinematic Character DNA visual profiles if the user's registry is empty.
     */
    suspend fun seedStarterProfiles(projectId: String): Result<List<FirestoreCharacterDnaProfile>> {
        val starters = listOf(
            FirestoreCharacterDnaProfile(
                profileId = "dna_starter_aarav",
                projectId = projectId,
                name = "DR. AARAV SHARMA",
                role = "Lead Protagonist",
                ageAppearance = "34 years old, composed quantum archivist",
                facialFeatures = "Sharp chiseled jawline, faint diagonal scar above left eyebrow, neatly trimmed stubble",
                eyeDetails = "Warm dark amber eyes with focused analytical gaze",
                hairStyle = "Short textured dark wavy hair with subtle silver strands at temples",
                skinTone = "Warm wheatish bronze complexion under moody tungsten key light",
                buildAndHeight = "6'0 lean athletic frame, disciplined upright posture",
                signatureWardrobe = "Obsidian charcoal Nehru-collar weatherproof field jacket over slate merino weave",
                accessories = "Antique brass astrolabe pocket chronometer, matte titanium chronograph",
                lightingStyle = "Anamorphic Rim Lighting",
                colorPalette = "Obsidian charcoal, antique brass gold, deep cyan",
                personality = "Analytical, quietly relentless, fiercely loyal under crisis",
                voiceTimbre = "Resonant baritone with measured Hindi-English cadence",
                consistencySeed = 748291L,
                identityLocked = true,
                styleTags = listOf("IMAX 70mm", "Photorealistic", "Face Lock", "Sci-Fi Noir")
            ),
            FirestoreCharacterDnaProfile(
                profileId = "dna_starter_meera",
                projectId = projectId,
                name = "INSPECTOR MEERA SEN",
                role = "Co-Lead",
                ageAppearance = "31 years old, sharp cyber-forensics investigator",
                facialFeatures = "High cheekbones, expressive dark brows, confident resolute expression",
                eyeDetails = "Piercing espresso-brown eyes catching neon reflections",
                hairStyle = "Sleek shoulder-length jet-black hair tied in a low tactical knot",
                skinTone = "Radiant warm olive-brown skin with subtle rain sheen",
                buildAndHeight = "5'8 agile athletic build, poised investigator stance",
                signatureWardrobe = "Structured midnight-navy trench coat over carbon turtleneck and tactical belt",
                accessories = "Holographic slate earpiece, silver heirloom ring on right index finger",
                lightingStyle = "Cyber Neon High-Contrast",
                colorPalette = "Midnight navy, cyber cyan, warm tungsten highlights",
                personality = "Sharp-witted, courageous, skeptical of authority yet deeply empathetic",
                voiceTimbre = "Crisp alto with commanding emotional clarity",
                consistencySeed = 519304L,
                identityLocked = true,
                styleTags = listOf("Photorealistic", "Face Lock", "Wardrobe Lock", "Action Tactical")
            ),
            FirestoreCharacterDnaProfile(
                profileId = "dna_starter_vikram",
                projectId = projectId,
                name = "COMMANDER VIKRAMADITYA",
                role = "Antagonist",
                ageAppearance = "48 years old, imposing syndicate strategist",
                facialFeatures = "Weathered aristocratic features, silver-streaked beard, steely gaze",
                eyeDetails = "Cold obsidian eyes framed by deep laugh-turned-battle lines",
                hairStyle = "Slicked-back salt-and-pepper hair with crisp temple fade",
                skinTone = "Sun-bronzed complexion with dramatic chiaroscuro shadow falloff",
                buildAndHeight = "6'2 broad commanding frame, deliberate slow stride",
                signatureWardrobe = "Hand-tailored crimson-lined obsidian bandhgala overcoat with brushed gunmetal clasps",
                accessories = "Monogrammed obsidian signet ring, smoked titanium spectacles",
                lightingStyle = "Chiaroscuro Film Noir",
                colorPalette = "Deep obsidian, crimson velvet, brushed steel",
                personality = "Calculating, theatrical, believes order demands sacrifice",
                voiceTimbre = "Velvet bass with intimidating calm resonance",
                consistencySeed = 903417L,
                identityLocked = false,
                styleTags = listOf("IMAX 70mm", "Wardrobe Lock", "Dolby Vision")
            )
        )

        val savedList = mutableListOf<FirestoreCharacterDnaProfile>()
        for (starter in starters) {
            val res = saveProfile(starter)
            if (res.isFailure) return Result.failure(res.exceptionOrNull()!!)
            savedList.add(res.getOrThrow())
        }
        return Result.success(savedList)
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return if (cleaned.isEmpty()) {
            "dna_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        } else {
            cleaned.take(120)
        }
    }

    companion object {
        fun generateDeterministicSeed(seedSource: String): Long {
            val hash = abs(seedSource.trim().uppercase().hashCode().toLong())
            return ((hash % 899_999L) + 100_000L)
        }
    }
}
