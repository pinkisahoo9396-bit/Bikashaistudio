package com.example.data.firestore

import android.util.Log
import androidx.annotation.Keep
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    READ("read"),
    GET("get"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    WRITE("write"),
    BATCH("batch")
}

/**
 * Structured Firestore error handler per production guidelines.
 */
fun handleFirestoreError(
    exception: Exception,
    operationType: OperationType,
    path: String
) {
    val causes = generateSequence<Throwable>(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception
    val firestoreException = rootError as? FirebaseFirestoreException
    val errorCode = firestoreException?.code?.name ?: "UNKNOWN"

    val currentUser = try {
        Firebase.auth.currentUser
    } catch (_: Exception) {
        null
    }
    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val structuredLog = JSONObject().apply {
        put("status", "error")
        put("errorCode", errorCode)
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }
    Log.e("FirestoreError", "Firestore Error: ${structuredLog.toString()}", exception)
}

/**
 * Firestore data model for engine project state persistence under:
 * /users/{userId}/projects/{projectId}/engine_states/{engineNumber}
 */
@IgnoreExtraProperties
data class FirestoreEngineState(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val engineNumber: Int = 1,
    val engineTitle: String = "",
    val status: String = "Idle",
    val inputPrompt: String = "",
    val outputLog: String = "",
    val parametersJson: String = "{}",
    val progress: Double = 0.0,
    val executionCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Firestore data model for movie project definitions under:
 * /users/{userId}/projects/{projectId}
 */
@IgnoreExtraProperties
data class FirestoreMovieProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val title: String = "",
    val genre: String = "Science Fiction",
    val visualStyle: String = "Hollywood Nolan IMAX 70mm",
    val synopsis: String = "",
    val videoQuality: String = "4K UHD Master",
    val status: String = "Active Production",
    val durationMinutes: Long = 120L,
    val completionPercent: Long = 50L,
    val scenesCount: Long = 24L,
    val director: String = "Bikash Kumar Naik",
    val language: String = "Hindi + Multi-Lang",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedId(): String = projectId.ifBlank { id }

    fun formattedLastEdited(nowMillis: Long = System.currentTimeMillis()): String {
        val updatedMillis = updatedAt?.toDate()?.time ?: return "Synced from Cloud"
        val diffMs = (nowMillis - updatedMillis).coerceAtLeast(0L)
        val minutes = diffMs / 60_000L
        val hours = diffMs / 3_600_000L
        val days = diffMs / 86_400_000L
        return when {
            minutes < 1L -> "Just now"
            minutes < 60L -> "${minutes}m ago"
            hours < 24L -> "${hours}h ago"
            days < 7L -> "${days}d ago"
            else -> "${days / 7L}w ago"
        }
    }

    fun toMovieProject(nowMillis: Long = System.currentTimeMillis()): com.example.data.models.MovieProject {
        val resolved = resolvedId()
        return com.example.data.models.MovieProject(
            id = resolved,
            title = title.ifBlank { "Untitled Cinematic Project" },
            genre = genre.ifBlank { "Science Fiction" },
            language = language.ifBlank { "Hindi + Multi-Lang" },
            durationMinutes = durationMinutes.toInt().coerceIn(1, 600),
            visualStyle = visualStyle.ifBlank { "Hollywood Nolan IMAX 70mm" },
            videoQuality = videoQuality.ifBlank { "4K UHD Master" },
            status = status.ifBlank { "Active Production" },
            scenesCount = scenesCount.toInt().coerceIn(0, 500),
            completionPercent = completionPercent.toInt().coerceIn(0, 100),
            lastEdited = formattedLastEdited(nowMillis),
            synopsis = synopsis,
            director = director.ifBlank { "Bikash Kumar Naik" }
        )
    }
}

val PROJECT_GENRE_OPTIONS = listOf(
    "Science Fiction",
    "Action Thriller",
    "Cyberpunk Thriller",
    "Historical Period Drama",
    "Horror Thriller",
    "Romantic Drama"
)

val PROJECT_STATUS_OPTIONS = listOf(
    "Pre-Production",
    "Screenplay Locked",
    "Storyboarding",
    "Active Production",
    "Post-VFX Master"
)

val PROJECT_QUALITY_OPTIONS = listOf(
    "4K UHD Master",
    "4K 60fps HDR",
    "1080p Cinema Master"
)

val PROJECT_VISUAL_STYLE_OPTIONS = listOf(
    "Hollywood Nolan IMAX 70mm",
    "Cyber Neon High-Contrast",
    "Bollywood SLB Royal Opus",
    "Noir Film Classic",
    "Dolby Vision Epic Sci-Fi"
)

/**
 * Individual scene beat inside a Gemini-generated screenplay act structure.
 */
@Keep
@IgnoreExtraProperties
data class ScriptSceneBeat(
    val sceneNumber: Int = 1,
    val slugline: String = "",
    val summary: String = "",
    val characters: List<String> = emptyList(),
    val cameraNote: String = "",
    val audioCue: String = "",
    val estimatedDurationSec: Int = 45
) {
    fun toFirestoreMap(): Map<String, Any> = hashMapOf(
        "sceneNumber" to sceneNumber.coerceIn(1, 500),
        "slugline" to slugline.trim().ifBlank { "INT. STUDIO STAGE - NIGHT" }.take(200),
        "summary" to summary.trim().take(1500),
        "characters" to characters.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(15),
        "cameraNote" to cameraNote.trim().take(240),
        "audioCue" to audioCue.trim().take(240),
        "estimatedDurationSec" to estimatedDurationSec.coerceIn(5, 3600)
    )
}

/**
 * Act-level grouping inside a generated screenplay structure draft.
 */
@Keep
@IgnoreExtraProperties
data class ScriptActStructure(
    val actNumber: Int = 1,
    val actTitle: String = "",
    val summary: String = "",
    val scenes: List<ScriptSceneBeat> = emptyList()
) {
    fun toFirestoreMap(): Map<String, Any> = hashMapOf(
        "actNumber" to actNumber.coerceIn(1, 10),
        "actTitle" to actTitle.trim().ifBlank { "ACT $actNumber" }.take(160),
        "summary" to summary.trim().take(1500),
        "scenes" to scenes.take(25).map { it.toFirestoreMap() }
    )
}

/**
 * Firestore document model for Script-to-Cinema screenplay structure drafts under:
 * /users/{userId}/script_drafts/{draftId}
 */
@Keep
@IgnoreExtraProperties
data class FirestoreScriptDraft(
    @DocumentId val id: String = "",
    val userId: String = "",
    val draftId: String = "",
    val projectId: String = "",
    val title: String = "",
    val prompt: String = "",
    val genre: String = "Science Fiction",
    val visualStyle: String = "Hollywood Nolan IMAX 70mm",
    val language: String = "Hindi + English",
    val logline: String = "",
    val theme: String = "",
    val targetDurationMinutes: Long = 120L,
    val actsCount: Long = 3L,
    val scenesCount: Long = 3L,
    val characterRoster: List<String> = emptyList(),
    val acts: List<ScriptActStructure> = emptyList(),
    val scriptBody: String = "",
    val status: String = "Draft",
    val modelUsed: String = "gemini-3.8-flash",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedId(): String = draftId.ifBlank { id }

    fun totalSceneBeats(): Int = acts.sumOf { it.scenes.size }.coerceAtLeast(scenesCount.toInt())

    fun formattedUpdatedAt(nowMillis: Long = System.currentTimeMillis()): String {
        val updatedMillis = updatedAt?.toDate()?.time ?: return "Saved to Cloud"
        val diffMs = (nowMillis - updatedMillis).coerceAtLeast(0L)
        val minutes = diffMs / 60_000L
        val hours = diffMs / 3_600_000L
        val days = diffMs / 86_400_000L
        return when {
            minutes < 1L -> "Just now"
            minutes < 60L -> "${minutes}m ago"
            hours < 24L -> "${hours}h ago"
            days < 7L -> "${days}d ago"
            else -> "${days / 7L}w ago"
        }
    }
}

val SCRIPT_DRAFT_STATUS_OPTIONS = listOf("Draft", "Refined", "Sent to Studio")
val SCRIPT_ACT_FORMAT_PRESETS = listOf(3, 4, 5)

/**
 * Firestore document model for Character DNA visual profiles under:
 * /users/{userId}/character_dna_profiles/{profileId}
 *
 * Stores structured visual geometry, wardrobe, lighting, seed, and canonical scene prompt anchors
 * to enforce cross-scene character consistency across storyboards, image synthesis, and video scenes.
 */
@Keep
@IgnoreExtraProperties
data class FirestoreCharacterDnaProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "",
    val projectId: String = "",
    val name: String = "",
    val role: String = "Lead Protagonist",
    val ageAppearance: String = "",
    val facialFeatures: String = "",
    val eyeDetails: String = "",
    val hairStyle: String = "",
    val skinTone: String = "",
    val buildAndHeight: String = "",
    val signatureWardrobe: String = "",
    val accessories: String = "",
    val lightingStyle: String = "Anamorphic Rim Lighting",
    val colorPalette: String = "Obsidian Charcoal & Cinema Gold",
    val personality: String = "",
    val voiceTimbre: String = "",
    val consistencySeed: Long = 104729L,
    val identityLocked: Boolean = true,
    val scenePromptAnchor: String = "",
    val styleTags: List<String> = emptyList(),
    val referenceImageUri: String? = null,
    val sceneUsageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedId(): String = profileId.ifBlank { id }

    /**
     * Compiles a concise, deterministic cross-scene visual identity prompt block
     * suitable for injection into storyboard, image, and video scene prompts.
     */
    fun compiledPromptAnchor(): String {
        if (scenePromptAnchor.isNotBlank()) return scenePromptAnchor
        return buildCanonicalScenePromptAnchor(
            name = name,
            ageAppearance = ageAppearance,
            facialFeatures = facialFeatures,
            eyeDetails = eyeDetails,
            hairStyle = hairStyle,
            skinTone = skinTone,
            buildAndHeight = buildAndHeight,
            signatureWardrobe = signatureWardrobe,
            accessories = accessories,
            lightingStyle = lightingStyle,
            colorPalette = colorPalette,
            consistencySeed = consistencySeed
        )
    }

    fun toLocalCharacterDnaProfile(fallbackProjectId: String = "proj-mayaavi-01"): com.example.data.models.CharacterDnaProfile {
        return com.example.data.models.CharacterDnaProfile(
            characterId = resolvedId(),
            projectId = projectId.ifBlank { fallbackProjectId },
            name = name.ifBlank { "Unnamed Character" },
            ageDescription = ageAppearance.ifBlank { role },
            facialAppearance = listOf(facialFeatures, eyeDetails, skinTone)
                .filter { it.isNotBlank() }
                .joinToString("; "),
            hairstyle = hairStyle.ifBlank { "Signature cinematic hairstyle" },
            clothing = listOf(signatureWardrobe, accessories)
                .filter { it.isNotBlank() }
                .joinToString("; "),
            bodyAppearance = buildAndHeight.ifBlank { "Athletic cinema presence" },
            personality = personality.ifBlank { role },
            voiceDescription = voiceTimbre.ifBlank { "Rich cinematic voice" },
            referenceImageUri = referenceImageUri
        )
    }

    fun formattedUpdatedAt(nowMillis: Long = System.currentTimeMillis()): String {
        val updatedMillis = updatedAt?.toDate()?.time ?: return "Synced to Cloud"
        val diffMs = (nowMillis - updatedMillis).coerceAtLeast(0L)
        val minutes = diffMs / 60_000L
        val hours = diffMs / 3_600_000L
        val days = diffMs / 86_400_000L
        return when {
            minutes < 1L -> "Just now"
            minutes < 60L -> "${minutes}m ago"
            hours < 24L -> "${hours}h ago"
            days < 7L -> "${days}d ago"
            else -> "${days / 7L}w ago"
        }
    }
}

fun buildCanonicalScenePromptAnchor(
    name: String,
    ageAppearance: String,
    facialFeatures: String,
    eyeDetails: String,
    hairStyle: String,
    skinTone: String,
    buildAndHeight: String,
    signatureWardrobe: String,
    accessories: String,
    lightingStyle: String,
    colorPalette: String,
    consistencySeed: Long
): String {
    val cleanName = name.trim().ifBlank { "CHARACTER" }.uppercase()
    val segments = buildList {
        if (ageAppearance.isNotBlank()) add(ageAppearance.trim())
        if (facialFeatures.isNotBlank()) add("face: ${facialFeatures.trim()}")
        if (eyeDetails.isNotBlank()) add("eyes: ${eyeDetails.trim()}")
        if (hairStyle.isNotBlank()) add("hair: ${hairStyle.trim()}")
        if (skinTone.isNotBlank()) add("skin: ${skinTone.trim()}")
        if (buildAndHeight.isNotBlank()) add("build: ${buildAndHeight.trim()}")
        if (signatureWardrobe.isNotBlank()) add("wardrobe: ${signatureWardrobe.trim()}")
        if (accessories.isNotBlank()) add("props: ${accessories.trim()}")
        if (lightingStyle.isNotBlank()) add("lighting: ${lightingStyle.trim()}")
        if (colorPalette.isNotBlank()) add("palette: ${colorPalette.trim()}")
    }
    val body = segments.joinToString(", ").ifBlank { "Consistent cinematic character identity" }
    return "[DNA $cleanName | Seed #${consistencySeed.coerceIn(1L, Int.MAX_VALUE.toLong())}] $body".take(2000)
}

val CHARACTER_DNA_ROLE_OPTIONS = listOf(
    "Lead Protagonist",
    "Antagonist",
    "Co-Lead",
    "Mentor",
    "Supporting Cast",
    "Cameo / Ensemble"
)

val CHARACTER_DNA_LIGHTING_OPTIONS = listOf(
    "Anamorphic Rim Lighting",
    "Chiaroscuro Film Noir",
    "Golden Hour Volumetric",
    "Cyber Neon High-Contrast",
    "Soft 65mm Natural Key"
)

val CHARACTER_DNA_STYLE_TAG_OPTIONS = listOf(
    "IMAX 70mm",
    "Photorealistic",
    "Face Lock",
    "Wardrobe Lock",
    "Sci-Fi Noir",
    "Royal Period",
    "Action Tactical",
    "Dolby Vision"
)



