package com.example.globalstudio

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Original Micro-Drama & Serialized Entertainment Blueprint Engine.
 * Supports:
 * 1. Audio Serial Drama (2–5 min episodic cliffhanger audio series)
 * 2. Vertical 9:16 Short Video Drama (60–90s high-hook short video episodes)
 * 3. Hybrid Audio + Vertical Video Serial
 *
 * Original architecture only — zero fake rendered audio/MP4s, zero trademark copying.
 */
enum class MicroDramaFormatType(
    val label: String,
    val aspectRatio: String,
    val defaultEpisodeSeconds: Int,
    val productionNote: String
) {
    AUDIO_SERIAL_DRAMA(
        "Audio Serial Drama",
        "AUDIO_ONLY",
        180,
        "2–5 min hook + cliffhanger audio episodes. Voice via Owner mic / Kokoro-82M / Piper TTS."
    ),
    VERTICAL_SHORT_DRAMA(
        "Vertical 9:16 Short Drama",
        "9:16",
        75,
        "60–90s fast-cut vertical drama with 3-sec hook, subtitles & cliffhanger. Needs GPU/CameraX."
    ),
    HYBRID_AUDIO_VISUAL_DRAMA(
        "Hybrid Audio + Vertical Drama",
        "AUDIO + 9:16",
        120,
        "Single story bible produces both episodic audio series and 9:16 short video drama cuts."
    )
}

data class MicroDramaEpisodePlan(
    val episodeNumber: Int,
    val title: String,
    val openingHook: String,
    val cliffhangerEnding: String,
    val durationSeconds: Int,
    val aspectRatio: String,
    val voiceStatus: HonestCapabilityStatus = HonestCapabilityStatus.FREE_GPU_REQUIRED,
    val videoStatus: HonestCapabilityStatus = HonestCapabilityStatus.FREE_GPU_REQUIRED
)

data class MicroDramaSeriesBlueprint(
    val seriesId: String,
    val title: String,
    val genre: String,
    val format: MicroDramaFormatType,
    val primaryLanguage: String,
    val totalPlannedEpisodes: Int,
    val monetizationModel: String,
    val episodesPreview: List<MicroDramaEpisodePlan>,
    val complianceStatus: String = "SAFE_NON_EXPLICIT_BLUEPRINT",
    val createdAtMs: Long = System.currentTimeMillis()
)

object MicroDramaBlueprintGenerator {

    fun generateSeriesBlueprint(
        title: String,
        genre: String,
        format: MicroDramaFormatType,
        primaryLanguage: String = "hi",
        totalEpisodes: Int = 20
    ): Result<MicroDramaSeriesBlueprint> {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Series title is required."))
        }
        val gate = GlobalEntertainmentComplianceGate.validateProductionOrder(
            title = cleanTitle,
            department = ProductionDepartment.MICRO_DRAMA_STUDIO,
            consentAttestationId = "",
            adultVerifiedOnly = false,
            estimatedCostInr = 0.0
        )
        if (!gate.allowed) {
            return Result.failure(IllegalArgumentException(gate.reason))
        }
        val cappedTotal = totalEpisodes.coerceIn(1, 100)
        val previewCount = cappedTotal.coerceAtMost(5)
        val lang = primaryLanguage.trim().ifBlank { "hi" }
        val cleanGenre = genre.trim().ifBlank { "Mystery Thriller" }

        val previewEpisodes = (1..previewCount).map { ep ->
            MicroDramaEpisodePlan(
                episodeNumber = ep,
                title = "$cleanTitle — Ep $ep",
                openingHook = when (lang) {
                    "or" -> "Episode $ep ର ପ୍ରଥମ 3 ସେକେଣ୍ଡରେ ବଡ଼ ରହସ୍ୟ ଉନ୍ମୋଚନ ହୁଏ।"
                    "en" -> "First 3s hook: a sudden twist flips the core $cleanGenre stakes in Ep $ep."
                    else -> "पहले 3 सेकंड का हुक: Ep $ep में $cleanGenre कहानी का सबसे बड़ा मोड़ खुलता है।"
                },
                cliffhangerEnding = when (lang) {
                    "or" -> "ଶେଷ ମୁହୂର୍ତ୍ତରେ ଅଜଣା କଲ୍ / ସତ୍ୟ ସାମ୍ନାକୁ ଆସେ — ପରବର୍ତ୍ତୀ Episode ଦେଖନ୍ତୁ!"
                    "en" -> "Cliffhanger beat: unexpected reveal freezes right before the answer — watch Ep ${ep + 1}."
                    else -> "क्लिफहैंगर अंत: ठीक जवाब से पहले नया राज़ खुलता है — अगला एपिसोड Ep ${ep + 1}!"
                },
                durationSeconds = format.defaultEpisodeSeconds,
                aspectRatio = format.aspectRatio,
                voiceStatus = HonestCapabilityStatus.FREE_GPU_REQUIRED,
                videoStatus = if (format == MicroDramaFormatType.AUDIO_SERIAL_DRAMA) {
                    HonestCapabilityStatus.CONFIGURED_ROUTE
                } else {
                    HonestCapabilityStatus.FREE_GPU_REQUIRED
                }
            )
        }

        val monetization = if (format == MicroDramaFormatType.AUDIO_SERIAL_DRAMA) {
            "First 5 episodes free → Coin/Subscription unlock (Owner payment gateway required)"
        } else {
            "First 3 vertical reels free → OTT Membership / Legal Ad unlock (Owner setup required)"
        }

        return Result.success(
            MicroDramaSeriesBlueprint(
                seriesId = "md_${UUID.randomUUID().toString().take(8)}",
                title = cleanTitle,
                genre = cleanGenre,
                format = format,
                primaryLanguage = lang,
                totalPlannedEpisodes = cappedTotal,
                monetizationModel = monetization,
                episodesPreview = previewEpisodes
            )
        )
    }
}

/** App-private JSON store for Micro Drama series blueprints (zero Room DB v40 edits). */
class MicroDramaBlueprintStore(
    private val baseDir: File
) {
    constructor(context: Context) : this(File(context.filesDir, GlobalStudioConstants.STORE_DIR_NAME))

    private val lock = Any()
    private val file get() = File(baseDir, "micro_drama_blueprints.json")

    fun loadAll(): List<MicroDramaSeriesBlueprint> = synchronized(lock) {
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val fmt = runCatching { MicroDramaFormatType.valueOf(o.optString("format")) }
                    .getOrDefault(MicroDramaFormatType.VERTICAL_SHORT_DRAMA)
                val epsArr = o.optJSONArray("episodesPreview") ?: JSONArray()
                val eps = (0 until epsArr.length()).mapNotNull { j ->
                    val e = epsArr.optJSONObject(j) ?: return@mapNotNull null
                    MicroDramaEpisodePlan(
                        episodeNumber = e.optInt("episodeNumber", j + 1),
                        title = e.optString("title"),
                        openingHook = e.optString("openingHook"),
                        cliffhangerEnding = e.optString("cliffhangerEnding"),
                        durationSeconds = e.optInt("durationSeconds", fmt.defaultEpisodeSeconds),
                        aspectRatio = e.optString("aspectRatio", fmt.aspectRatio)
                    )
                }
                MicroDramaSeriesBlueprint(
                    seriesId = o.optString("seriesId"),
                    title = o.optString("title"),
                    genre = o.optString("genre"),
                    format = fmt,
                    primaryLanguage = o.optString("primaryLanguage", "hi"),
                    totalPlannedEpisodes = o.optInt("totalPlannedEpisodes", 20),
                    monetizationModel = o.optString("monetizationModel"),
                    episodesPreview = eps,
                    complianceStatus = o.optString("complianceStatus", "SAFE_NON_EXPLICIT_BLUEPRINT"),
                    createdAtMs = o.optLong("createdAtMs", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveBlueprint(bp: MicroDramaSeriesBlueprint): List<MicroDramaSeriesBlueprint> = synchronized(lock) {
        val updated = loadAll() + bp
        saveAll(updated)
        updated
    }

    fun deleteBlueprint(seriesId: String): List<MicroDramaSeriesBlueprint> = synchronized(lock) {
        val updated = loadAll().filterNot { it.seriesId == seriesId }
        saveAll(updated)
        updated
    }

    private fun saveAll(updated: List<MicroDramaSeriesBlueprint>) {
        if (!baseDir.exists()) baseDir.mkdirs()
        val arr = JSONArray()
        updated.forEach { s ->
            val epsArr = JSONArray()
            s.episodesPreview.forEach { e ->
                epsArr.put(JSONObject().apply {
                    put("episodeNumber", e.episodeNumber)
                    put("title", e.title)
                    put("openingHook", e.openingHook)
                    put("cliffhangerEnding", e.cliffhangerEnding)
                    put("durationSeconds", e.durationSeconds)
                    put("aspectRatio", e.aspectRatio)
                })
            }
            arr.put(JSONObject().apply {
                put("seriesId", s.seriesId)
                put("title", s.title)
                put("genre", s.genre)
                put("format", s.format.name)
                put("primaryLanguage", s.primaryLanguage)
                put("totalPlannedEpisodes", s.totalPlannedEpisodes)
                put("monetizationModel", s.monetizationModel)
                put("episodesPreview", epsArr)
                put("complianceStatus", s.complianceStatus)
                put("createdAtMs", s.createdAtMs)
            })
        }
        val tmp = File(baseDir, "${file.name}.tmp")
        tmp.writeText(arr.toString(2))
        if (!tmp.renameTo(file)) {
            file.writeText(arr.toString(2))
            tmp.delete()
        }
    }
}
