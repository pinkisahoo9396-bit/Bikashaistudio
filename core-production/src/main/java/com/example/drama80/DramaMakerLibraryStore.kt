package com.example.drama80

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Pure-Kotlin JSON persistence store for Drama Maker Studio.
 * Stores projects safely inside `baseDir` (e.g., `context.filesDir/drama_maker_studio`)
 * so Room Database v40 and Modules 1–69 remain completely untouched.
 */
class DramaMakerLibraryStore(private val baseDir: File) {

    private val projectsDir = File(baseDir, "series").apply { mkdirs() }
    private val exportsDir = File(baseDir, "exports").apply { mkdirs() }

    private fun safeId(raw: String): String =
        raw.replace(Regex("[^A-Za-z0-9_-]"), "_").take(64).ifBlank { "series_default" }

    private fun confinedFile(dir: File, name: String): File {
        val target = File(dir, name).canonicalFile
        val root = dir.canonicalFile
        require(target.path.startsWith(root.path + File.separator)) {
            "Path escapes confined Drama Maker directory."
        }
        return target
    }

    fun saveSeries(series: DramaSeriesProject): File {
        val id = safeId(series.id)
        val out = confinedFile(projectsDir, "$id.json")
        val tmp = confinedFile(projectsDir, "$id.json.tmp")
        val payload = encodeSeries(series.copy(id = id, updatedAtMs = System.currentTimeMillis()))
        tmp.writeText(payload.toString(2), Charsets.UTF_8)
        if (!tmp.renameTo(out)) {
            out.writeText(payload.toString(2), Charsets.UTF_8)
            tmp.delete()
        }
        return out
    }

    fun loadAllSeries(): List<DramaSeriesProject> {
        val files = projectsDir.listFiles { f -> f.isFile && f.extension == "json" } ?: return emptyList()
        return files.mapNotNull { file ->
            runCatching { decodeSeries(JSONObject(file.readText(Charsets.UTF_8))) }.getOrNull()
        }.sortedByDescending { it.updatedAtMs }
    }

    fun deleteSeries(seriesId: String): Boolean {
        val file = confinedFile(projectsDir, "${safeId(seriesId)}.json")
        return if (file.exists()) file.delete() else false
    }

    fun saveExport(fileName: String, content: String): File {
        val cleanName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").take(80).ifBlank { "drama_export.txt" }
        val target = confinedFile(exportsDir, cleanName)
        target.writeText(content, Charsets.UTF_8)
        return target
    }

    fun listExports(): List<File> =
        (exportsDir.listFiles { f -> f.isFile } ?: emptyArray())
            .sortedByDescending { it.lastModified() }

    private fun encodeSeries(series: DramaSeriesProject): JSONObject = JSONObject().apply {
        put("id", series.id)
        put("title", series.title)
        put("logline", series.logline)
        put("genre", series.genre.name)
        put("tone", series.tone.name)
        put("language", series.language.name)
        put("format", series.format.name)
        put("targetEpisodes", series.targetEpisodes)
        put("createdAtMs", series.createdAtMs)
        put("updatedAtMs", series.updatedAtMs)
        put("characters", JSONArray().apply {
            series.characters.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("role", c.role.name)
                    put("motivation", c.motivation)
                    put("secret", c.secret)
                    put("signatureLine", c.signatureLine)
                    put("voicePitch", c.voicePitch.toDouble())
                    put("voiceRate", c.voiceRate.toDouble())
                })
            }
        })
        put("episodes", JSONArray().apply {
            series.episodes.forEach { ep ->
                put(JSONObject().apply {
                    put("id", ep.id)
                    put("episodeNumber", ep.episodeNumber)
                    put("title", ep.title)
                    put("synopsis", ep.synopsis)
                    put("cliffhangerStyle", ep.cliffhangerStyle.name)
                    put("cliffhangerHook", ep.cliffhangerHook)
                    put("generatedBySource", ep.generatedBySource)
                    put("createdAtMs", ep.createdAtMs)
                    put("scenes", JSONArray().apply {
                        ep.scenes.forEach { sc ->
                            put(JSONObject().apply {
                                put("id", sc.id)
                                put("sceneNumber", sc.sceneNumber)
                                put("actLabel", sc.actLabel)
                                put("slugline", sc.slugline)
                                put("summary", sc.summary)
                                put("conflictNote", sc.conflictNote)
                                put("cameraFraming", sc.cameraFraming)
                                put("lightingMood", sc.lightingMood)
                                put("emotionIntensity", sc.emotionIntensity.toDouble())
                                put("isCliffhangerBeat", sc.isCliffhangerBeat)
                                put("dialogueLines", JSONArray().apply {
                                    sc.dialogueLines.forEach { d ->
                                        put(JSONObject().apply {
                                            put("id", d.id)
                                            put("speaker", d.speaker)
                                            put("emotion", d.emotion)
                                            put("text", d.text)
                                            put("cameraCue", d.cameraCue)
                                            put("durationSec", d.durationSec)
                                        })
                                    }
                                })
                            })
                        }
                    })
                })
            }
        })
    }

    private fun decodeSeries(j: JSONObject): DramaSeriesProject {
        val charsArr = j.optJSONArray("characters") ?: JSONArray()
        val characters = (0 until charsArr.length()).map { i ->
            val c = charsArr.getJSONObject(i)
            DramaCharacter(
                id = c.optString("id"),
                name = c.optString("name", "Character"),
                role = runCatching { CharacterRole.valueOf(c.optString("role")) }.getOrDefault(CharacterRole.PROTAGONIST),
                motivation = c.optString("motivation", ""),
                secret = c.optString("secret", ""),
                signatureLine = c.optString("signatureLine", ""),
                voicePitch = c.optDouble("voicePitch", 1.0).toFloat(),
                voiceRate = c.optDouble("voiceRate", 0.96).toFloat()
            )
        }
        val epsArr = j.optJSONArray("episodes") ?: JSONArray()
        val episodes = (0 until epsArr.length()).map { i ->
            val ep = epsArr.getJSONObject(i)
            val scArr = ep.optJSONArray("scenes") ?: JSONArray()
            val scenes = (0 until scArr.length()).map { k ->
                val s = scArr.getJSONObject(k)
                val dlArr = s.optJSONArray("dialogueLines") ?: JSONArray()
                val lines = (0 until dlArr.length()).map { m ->
                    val d = dlArr.getJSONObject(m)
                    DramaDialogueLine(
                        id = d.optString("id"),
                        speaker = d.optString("speaker", "LEAD"),
                        emotion = d.optString("emotion", "Measured"),
                        text = d.optString("text", ""),
                        cameraCue = d.optString("cameraCue", "CU"),
                        durationSec = d.optInt("durationSec", 4)
                    )
                }
                DramaSceneBeat(
                    id = s.optString("id"),
                    sceneNumber = s.optInt("sceneNumber", k + 1),
                    actLabel = s.optString("actLabel", "ACT"),
                    slugline = s.optString("slugline", "INT. ROOM — NIGHT"),
                    summary = s.optString("summary", ""),
                    conflictNote = s.optString("conflictNote", ""),
                    cameraFraming = s.optString("cameraFraming", "MS"),
                    lightingMood = s.optString("lightingMood", "Practical"),
                    emotionIntensity = s.optDouble("emotionIntensity", 0.5).toFloat().coerceIn(0f, 1f),
                    isCliffhangerBeat = s.optBoolean("isCliffhangerBeat", false),
                    dialogueLines = lines
                )
            }
            DramaEpisode(
                id = ep.optString("id"),
                episodeNumber = ep.optInt("episodeNumber", i + 1),
                title = ep.optString("title", "Episode ${i + 1}"),
                synopsis = ep.optString("synopsis", ""),
                cliffhangerStyle = runCatching {
                    CliffhangerStyle.valueOf(ep.optString("cliffhangerStyle"))
                }.getOrDefault(CliffhangerStyle.SHOCK_REVEAL),
                cliffhangerHook = ep.optString("cliffhangerHook", ""),
                scenes = scenes,
                generatedBySource = ep.optString("generatedBySource", "LOCAL_BLUEPRINT"),
                createdAtMs = ep.optLong("createdAtMs", System.currentTimeMillis())
            )
        }
        return DramaSeriesProject(
            id = j.optString("id"),
            title = j.optString("title", "Untitled Drama"),
            logline = j.optString("logline", ""),
            genre = runCatching { DramaGenre.valueOf(j.optString("genre")) }.getOrDefault(DramaGenre.FAMILY_SAGA),
            tone = runCatching { DramaTone.valueOf(j.optString("tone")) }.getOrDefault(DramaTone.HEARTFELT),
            language = runCatching { DramaLanguage.valueOf(j.optString("language")) }.getOrDefault(DramaLanguage.HINDI),
            format = runCatching { DramaFormat.valueOf(j.optString("format")) }.getOrDefault(DramaFormat.MINI_EPISODE),
            targetEpisodes = j.optInt("targetEpisodes", 8),
            characters = characters,
            episodes = episodes,
            createdAtMs = j.optLong("createdAtMs", System.currentTimeMillis()),
            updatedAtMs = j.optLong("updatedAtMs", System.currentTimeMillis())
        )
    }
}
