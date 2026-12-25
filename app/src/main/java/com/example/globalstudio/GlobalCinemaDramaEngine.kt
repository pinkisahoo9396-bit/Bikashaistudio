package com.example.globalstudio

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * ADYA Supreme Global Cinema & Drama Engine domain models & blueprint generator.
 * Supports original Korean Dramas (9 genres), OTT Episode planning (9:16 & 16:9),
 * World-Class Movie Maker specs, 7+ global languages, and 14 autonomous agent roles.
 *
 * Strictly additive: zero Room DB v40 changes, zero fake rendered MP4s, zero copying
 * of existing Korean dramas or real celebrity/actor likenesses.
 */
enum class KoreanDramaGenre(val label: String, val labelHi: String) {
    ROMANTIC("Romantic", "रोमांटिक"),
    FAMILY("Family", "पारिवारिक"),
    HISTORICAL("Historical", "ऐतिहासिक"),
    FANTASY("Fantasy", "फैंटेसी"),
    MYSTERY("Mystery", "रहस्य"),
    THRILLER("Thriller", "थ्रिलर"),
    COMEDY("Comedy", "कॉमेडी"),
    ACTION("Action", "एक्शन"),
    EMOTIONAL("Emotional", "भावनात्मक")
}

enum class GlobalProductionFormat(val label: String, val defaultAspectRatio: String, val defaultEpisodeSeconds: Int) {
    FEATURE_FILM("Feature Film", "16:9", 5400),
    WEB_SERIES("Web Series", "16:9", 2400),
    KOREAN_DRAMA("Korean Drama", "16:9", 3600),
    TV_SERIAL("TV Serial", "16:9", 1320),
    OTT_EPISODE("OTT Episode", "16:9", 1800),
    MICRO_DRAMA("Micro Drama", "9:16", 90),
    VERTICAL_9_16("Vertical 9:16", "9:16", 75),
    HORIZONTAL_16_9("Horizontal 16:9", "16:9", 900),
    DOCUMENTARY("Documentary", "16:9", 2700),
    ANIMATION("Animation", "16:9", 1200)
}

enum class GlobalLanguage(val code: String, val displayName: String) {
    KOREAN("ko", "Korean"),
    HINDI("hi", "Hindi"),
    ENGLISH("en", "English"),
    ODIA("or", "Odia"),
    JAPANESE("ja", "Japanese"),
    CHINESE("zh", "Chinese"),
    SPANISH("es", "Spanish")
}

enum class GlobalCinemaAgentRole(val title: String, val scope: String) {
    AI_EXECUTIVE_PRODUCER("AI Executive Producer", "Budget ₹0.00 guard, slate & Owner gates"),
    AI_SCREENWRITER("AI Screenwriter", "Original story arcs, dialogues & cliffhangers"),
    AI_KOREAN_DRAMA_DIRECTOR("AI Korean Drama Director", "Original K-Drama pacing & emotional beats"),
    AI_MOVIE_DIRECTOR("AI Movie Director", "Feature film scene blocking & arc continuity"),
    AI_EPISODE_DIRECTOR("AI Episode Director", "Episode 1 → Final continuity & season arcs"),
    AI_CHARACTER_DESIGNER("AI Character Designer", "Original fictional DNA (no real actor likeness)"),
    AI_CINEMATOGRAPHER("AI Cinematographer", "9:16 & 16:9 framing, lighting & camera moves"),
    AI_MOTION_CAPTURE_ENGINEER("AI Motion Capture Engineer", "CameraX pose, facial & body motion pipeline"),
    AI_VOICE_DIRECTOR("AI Voice Director", "Multilingual TTS/voice & lip-sync cues"),
    AI_VIDEO_EDITOR("AI Video Editor", "Media3 / FFmpeg timeline, cuts & MP4 render"),
    AI_VFX_ARTIST("AI VFX Artist", "Compositing & visual effects queue (free GPU)"),
    AI_MUSIC_DIRECTOR("AI Music Director", "Original background score & sound design cues"),
    AI_QA_MANAGER("AI Quality Assurance Manager", "Duration, resolution, audio, SHA-256 & playback"),
    AI_OTT_DISTRIBUTION_MANAGER("AI OTT Distribution Manager", "PaAbXstreem metadata, subs & rights checks")
}

data class EpisodeProductionBlueprint(
    val episodeNumber: Int,
    val seasonNumber: Int,
    val title: String,
    val aspectRatio: String,
    val durationSeconds: Int,
    val cliffhangerBeat: String,
    val continuityNote: String,
    val videoStatus: HonestCapabilityStatus = HonestCapabilityStatus.FREE_GPU_REQUIRED,
    val voiceStatus: HonestCapabilityStatus = HonestCapabilityStatus.FREE_GPU_REQUIRED
)

data class GlobalCinemaProjectBlueprint(
    val projectId: String,
    val title: String,
    val format: GlobalProductionFormat,
    val kDramaGenre: KoreanDramaGenre?,
    val primaryLanguage: GlobalLanguage,
    val subtitleLanguages: List<String>,
    val aspectRatio: String,
    val seasonNumber: Int,
    val totalEpisodes: Int,
    val episodesPreview: List<EpisodeProductionBlueprint>,
    val originalityAttestation: String = "ORIGINAL_CONCEPT_NO_EXISTING_SHOW_OR_REAL_ACTOR_LIKENESS",
    val targetDivision: String = GlobalStudioConstants.DIVISION_PAABXSTREEM,
    val estimatedCostInr: Double = 0.0,
    val releaseGateStatus: String = "RIGHTS_LEGAL_AND_OWNER_APPROVAL_REQUIRED",
    val createdAtMs: Long = System.currentTimeMillis()
)

object GlobalCinemaDramaEngine {

    fun createProjectBlueprint(
        title: String,
        format: GlobalProductionFormat,
        kDramaGenre: KoreanDramaGenre? = null,
        primaryLanguage: GlobalLanguage = GlobalLanguage.KOREAN,
        aspectRatioOverride: String? = null,
        seasonNumber: Int = 1,
        totalEpisodes: Int = 8
    ): Result<GlobalCinemaProjectBlueprint> {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Project title is required."))
        }
        val dept = when (format) {
            GlobalProductionFormat.FEATURE_FILM, GlobalProductionFormat.HORIZONTAL_16_9 -> ProductionDepartment.CINEMA_STUDIO
            GlobalProductionFormat.TV_SERIAL -> ProductionDepartment.SERIAL_STUDIO
            GlobalProductionFormat.MICRO_DRAMA, GlobalProductionFormat.VERTICAL_9_16 -> ProductionDepartment.MICRO_DRAMA_STUDIO
            GlobalProductionFormat.WEB_SERIES -> ProductionDepartment.WEB_SERIES_STUDIO
            GlobalProductionFormat.DOCUMENTARY -> ProductionDepartment.DOCUMENTARY_STUDIO
            GlobalProductionFormat.ANIMATION -> ProductionDepartment.ANIMATION_STUDIO
            GlobalProductionFormat.KOREAN_DRAMA -> ProductionDepartment.INTERNATIONAL_STUDIO
            GlobalProductionFormat.OTT_EPISODE -> ProductionDepartment.OTT_STUDIO
        }
        val gate = GlobalEntertainmentComplianceGate.validateProductionOrder(
            title = cleanTitle,
            department = dept,
            consentAttestationId = "",
            adultVerifiedOnly = false,
            estimatedCostInr = 0.0
        )
        if (!gate.allowed) {
            return Result.failure(IllegalArgumentException(gate.reason))
        }

        val finalEpisodes = totalEpisodes.coerceIn(1, 100)
        val previewLimit = finalEpisodes.coerceAtMost(4)
        val aspect = aspectRatioOverride?.takeIf { it == "9:16" || it == "16:9" } ?: format.defaultAspectRatio
        val genreLabel = kDramaGenre?.label ?: format.label
        val subLangs = GlobalLanguage.entries.map { it.code }

        val preview = (1..previewLimit).map { ep ->
            val isFinal = ep == finalEpisodes
            EpisodeProductionBlueprint(
                episodeNumber = ep,
                seasonNumber = seasonNumber.coerceAtLeast(1),
                title = "$cleanTitle S${seasonNumber.coerceAtLeast(1)}E$ep",
                aspectRatio = aspect,
                durationSeconds = format.defaultEpisodeSeconds,
                cliffhangerBeat = if (isFinal) {
                    "Season finale resolution with optional Season ${seasonNumber + 1} hook ($genreLabel)."
                } else {
                    "End-of-episode $ep $genreLabel twist setting up Episode ${ep + 1}."
                },
                continuityNote = "Original character DNA & props carry over from Ep ${(ep - 1).coerceAtLeast(1)} → Ep $ep."
            )
        }

        return Result.success(
            GlobalCinemaProjectBlueprint(
                projectId = "gc_${UUID.randomUUID().toString().take(8)}",
                title = cleanTitle,
                format = format,
                kDramaGenre = if (format == GlobalProductionFormat.KOREAN_DRAMA) (kDramaGenre ?: KoreanDramaGenre.ROMANTIC) else kDramaGenre,
                primaryLanguage = primaryLanguage,
                subtitleLanguages = subLangs,
                aspectRatio = aspect,
                seasonNumber = seasonNumber.coerceAtLeast(1),
                totalEpisodes = finalEpisodes,
                episodesPreview = preview
            )
        )
    }
}

/** Atomic app-private JSON store for Global Cinema & K-Drama blueprints (zero Room v40 edits). */
class GlobalCinemaDramaStore(private val baseDir: File) {
    constructor(context: Context) : this(File(context.filesDir, GlobalStudioConstants.STORE_DIR_NAME))

    private val lock = Any()
    private val file get() = File(baseDir, "global_cinema_projects.json")

    fun loadAll(): List<GlobalCinemaProjectBlueprint> = synchronized(lock) {
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val fmt = runCatching { GlobalProductionFormat.valueOf(o.optString("format")) }
                    .getOrDefault(GlobalProductionFormat.KOREAN_DRAMA)
                val genre = o.optString("kDramaGenre").takeIf { it.isNotBlank() && it != "null" }
                    ?.let { runCatching { KoreanDramaGenre.valueOf(it) }.getOrNull() }
                val lang = runCatching { GlobalLanguage.valueOf(o.optString("primaryLanguage")) }
                    .getOrDefault(GlobalLanguage.KOREAN)
                val subsArr = o.optJSONArray("subtitleLanguages") ?: JSONArray()
                val subs = (0 until subsArr.length()).mapNotNull { subsArr.optString(it).takeIf(String::isNotBlank) }
                val epsArr = o.optJSONArray("episodesPreview") ?: JSONArray()
                val eps = (0 until epsArr.length()).mapNotNull { j ->
                    val e = epsArr.optJSONObject(j) ?: return@mapNotNull null
                    EpisodeProductionBlueprint(
                        episodeNumber = e.optInt("episodeNumber", j + 1),
                        seasonNumber = e.optInt("seasonNumber", 1),
                        title = e.optString("title"),
                        aspectRatio = e.optString("aspectRatio", fmt.defaultAspectRatio),
                        durationSeconds = e.optInt("durationSeconds", fmt.defaultEpisodeSeconds),
                        cliffhangerBeat = e.optString("cliffhangerBeat"),
                        continuityNote = e.optString("continuityNote")
                    )
                }
                GlobalCinemaProjectBlueprint(
                    projectId = o.optString("projectId"),
                    title = o.optString("title"),
                    format = fmt,
                    kDramaGenre = genre,
                    primaryLanguage = lang,
                    subtitleLanguages = subs.ifEmpty { GlobalLanguage.entries.map { it.code } },
                    aspectRatio = o.optString("aspectRatio", fmt.defaultAspectRatio),
                    seasonNumber = o.optInt("seasonNumber", 1),
                    totalEpisodes = o.optInt("totalEpisodes", 8),
                    episodesPreview = eps,
                    originalityAttestation = o.optString("originalityAttestation"),
                    targetDivision = o.optString("targetDivision", GlobalStudioConstants.DIVISION_PAABXSTREEM),
                    estimatedCostInr = o.optDouble("estimatedCostInr", 0.0),
                    releaseGateStatus = o.optString("releaseGateStatus"),
                    createdAtMs = o.optLong("createdAtMs", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun save(project: GlobalCinemaProjectBlueprint): List<GlobalCinemaProjectBlueprint> = synchronized(lock) {
        val updated = loadAll() + project
        writeAll(updated)
        updated
    }

    fun delete(projectId: String): List<GlobalCinemaProjectBlueprint> = synchronized(lock) {
        val updated = loadAll().filterNot { it.projectId == projectId }
        writeAll(updated)
        updated
    }

    private fun writeAll(list: List<GlobalCinemaProjectBlueprint>) {
        if (!baseDir.exists()) baseDir.mkdirs()
        val arr = JSONArray()
        list.forEach { p ->
            val epsArr = JSONArray()
            p.episodesPreview.forEach { e ->
                epsArr.put(JSONObject().apply {
                    put("episodeNumber", e.episodeNumber)
                    put("seasonNumber", e.seasonNumber)
                    put("title", e.title)
                    put("aspectRatio", e.aspectRatio)
                    put("durationSeconds", e.durationSeconds)
                    put("cliffhangerBeat", e.cliffhangerBeat)
                    put("continuityNote", e.continuityNote)
                })
            }
            arr.put(JSONObject().apply {
                put("projectId", p.projectId)
                put("title", p.title)
                put("format", p.format.name)
                if (p.kDramaGenre != null) put("kDramaGenre", p.kDramaGenre.name)
                put("primaryLanguage", p.primaryLanguage.name)
                put("subtitleLanguages", JSONArray(p.subtitleLanguages))
                put("aspectRatio", p.aspectRatio)
                put("seasonNumber", p.seasonNumber)
                put("totalEpisodes", p.totalEpisodes)
                put("episodesPreview", epsArr)
                put("originalityAttestation", p.originalityAttestation)
                put("targetDivision", p.targetDivision)
                put("estimatedCostInr", p.estimatedCostInr)
                put("releaseGateStatus", p.releaseGateStatus)
                put("createdAtMs", p.createdAtMs)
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
