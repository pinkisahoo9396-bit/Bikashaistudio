package com.example.songs78

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Pure-Kotlin file-based library, queue, checkpoint/resume, and PaAbXstreem release store
 * for ADYA Supreme AI Songs Studio.
 *
 * Intentionally stores all state under `baseDir` (e.g. `context.filesDir/ai_songs_studio/`)
 * so Room Database v40 schema, migrations, and Modules 1–69 remain 100% untouched.
 */
class AdyaMusicLibraryAndQueueStore(private val baseDir: File) {

    val projectsDir = File(baseDir, "projects").apply { mkdirs() }
    val audioDir = File(baseDir, "audio").apply { mkdirs() }
    val midiDir = File(baseDir, "midi").apply { mkdirs() }
    val subtitlesDir = File(baseDir, "subtitles").apply { mkdirs() }
    val releasesDir = File(baseDir, "releases").apply { mkdirs() }
    val checkpointsDir = File(baseDir, "checkpoints").apply { mkdirs() }
    val queueFile = File(baseDir, "queue/generation_queue.json").apply { parentFile?.mkdirs() }

    fun saveSongProject(song: SongComposition): File {
        val out = File(projectsDir, "${song.id}.json")
        val json = JSONObject().apply {
            put("id", song.id)
            put("title", song.title)
            put("albumTitle", song.albumTitle)
            put("artistCredit", song.artistCredit)
            put("genre", song.genre.name)
            put("mood", song.mood.name)
            put("language", song.language.name)
            put("vocalStyle", song.vocalStyle.name)
            put("pipelineMode", song.pipelineMode.name)
            put("bpm", song.bpm)
            put("keyRootMidi", song.keyRootMidi)
            put("keyName", song.keyName)
            put("totalBars", song.totalBars)
            put("durationMs", song.durationMs)
            put("audioSourceLabel", song.audioSourceLabel)
            put("vocalSynthesisHonestStatus", song.vocalSynthesisHonestStatus)
            put("lyricsSource", song.lyricsSource)
            put("userConsentForVoice", song.userConsentForVoice)
            put("createdAtMs", song.createdAtMs)
            put("wavFilePath", song.wavFilePath ?: "")
            put("midiFilePath", song.midiFilePath ?: "")
            put("srtFilePath", song.srtFilePath ?: "")
            put("coverArtPrompt", song.coverArtPrompt)
            put("sections", JSONArray().apply {
                song.sections.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("label", s.label)
                        put("lyrics", s.lyrics)
                        put("startMs", s.startMs)
                        put("endMs", s.endMs)
                        put("chords", JSONArray(s.chords))
                    })
                }
            })
            put("noteCount", song.noteEvents.size)
        }
        out.writeText(json.toString(2), Charsets.UTF_8)
        return out
    }

    fun listSavedSongSummaries(): List<SavedSongSummary> {
        val files = projectsDir.listFiles { f -> f.extension == "json" } ?: return emptyList()
        return files.mapNotNull { file ->
            runCatching {
                val j = JSONObject(file.readText(Charsets.UTF_8))
                SavedSongSummary(
                    id = j.getString("id"),
                    title = j.getString("title"),
                    albumTitle = j.optString("albumTitle", "Singles"),
                    genre = j.optString("genre", "BOLLYWOOD"),
                    language = j.optString("language", "HINDI"),
                    bpm = j.optInt("bpm", 96),
                    keyName = j.optString("keyName", "C Major"),
                    durationMs = j.optLong("durationMs", 0L),
                    wavFilePath = j.optString("wavFilePath").takeIf { it.isNotBlank() },
                    midiFilePath = j.optString("midiFilePath").takeIf { it.isNotBlank() },
                    srtFilePath = j.optString("srtFilePath").takeIf { it.isNotBlank() },
                    lyricsSource = j.optString("lyricsSource", "LOCAL"),
                    createdAtMs = j.optLong("createdAtMs", 0L)
                )
            }.getOrNull()
        }.sortedByDescending { it.createdAtMs }
    }

    fun saveCheckpoint(job: MusicGenerationJob): File {
        val out = File(checkpointsDir, "${job.id}.json")
        val json = JSONObject().apply {
            put("id", job.id)
            put("title", job.title)
            put("prompt", job.prompt)
            put("genre", job.genre.name)
            put("language", job.language.name)
            put("pipelineMode", job.pipelineMode.name)
            put("status", job.status.name)
            put("progressPercent", job.progressPercent)
            put("currentStage", job.currentStage)
            put("checkpointStep", job.checkpointStep)
            put("songId", job.songId ?: "")
            put("errorMessage", job.errorMessage ?: "")
            put("updatedAtMs", job.updatedAtMs)
        }
        out.writeText(json.toString(2), Charsets.UTF_8)
        upsertQueueJob(job)
        return out
    }

    fun loadCheckpoints(): List<MusicGenerationJob> {
        val files = checkpointsDir.listFiles { f -> f.extension == "json" } ?: return emptyList()
        return files.mapNotNull { parseJobFile(it) }.sortedByDescending { it.updatedAtMs }
    }

    private fun upsertQueueJob(job: MusicGenerationJob) {
        val existing = loadQueue().toMutableList()
        val idx = existing.indexOfFirst { it.id == job.id }
        if (idx >= 0) existing[idx] = job else existing.add(0, job)
        val arr = JSONArray()
        existing.take(50).forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("prompt", item.prompt)
                put("genre", item.genre.name)
                put("language", item.language.name)
                put("pipelineMode", item.pipelineMode.name)
                put("status", item.status.name)
                put("progressPercent", item.progressPercent)
                put("currentStage", item.currentStage)
                put("checkpointStep", item.checkpointStep)
                put("songId", item.songId ?: "")
                put("errorMessage", item.errorMessage ?: "")
                put("updatedAtMs", item.updatedAtMs)
            })
        }
        queueFile.writeText(arr.toString(2), Charsets.UTF_8)
    }

    fun loadQueue(): List<MusicGenerationJob> {
        if (!queueFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(queueFile.readText(Charsets.UTF_8))
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                MusicGenerationJob(
                    id = o.getString("id"),
                    title = o.optString("title"),
                    prompt = o.optString("prompt"),
                    genre = runCatching { MusicGenre.valueOf(o.getString("genre")) }.getOrDefault(MusicGenre.BOLLYWOOD),
                    language = runCatching { SongLanguage.valueOf(o.getString("language")) }.getOrDefault(SongLanguage.HINDI),
                    pipelineMode = runCatching { SongPipelineMode.valueOf(o.getString("pipelineMode")) }.getOrDefault(SongPipelineMode.FULL_SONG_COMPOSITION),
                    status = runCatching { MusicJobStatus.valueOf(o.getString("status")) }.getOrDefault(MusicJobStatus.QUEUED),
                    progressPercent = o.optInt("progressPercent", 0),
                    currentStage = o.optString("currentStage"),
                    checkpointStep = o.optInt("checkpointStep", 0),
                    songId = o.optString("songId").takeIf { it.isNotBlank() },
                    errorMessage = o.optString("errorMessage").takeIf { it.isNotBlank() },
                    updatedAtMs = o.optLong("updatedAtMs", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun parseJobFile(file: File): MusicGenerationJob? = runCatching {
        val o = JSONObject(file.readText(Charsets.UTF_8))
        MusicGenerationJob(
            id = o.getString("id"),
            title = o.optString("title"),
            prompt = o.optString("prompt"),
            genre = runCatching { MusicGenre.valueOf(o.getString("genre")) }.getOrDefault(MusicGenre.BOLLYWOOD),
            language = runCatching { SongLanguage.valueOf(o.getString("language")) }.getOrDefault(SongLanguage.HINDI),
            pipelineMode = runCatching { SongPipelineMode.valueOf(o.getString("pipelineMode")) }.getOrDefault(SongPipelineMode.FULL_SONG_COMPOSITION),
            status = runCatching { MusicJobStatus.valueOf(o.getString("status")) }.getOrDefault(MusicJobStatus.CHECKPOINTED),
            progressPercent = o.optInt("progressPercent", 0),
            currentStage = o.optString("currentStage"),
            checkpointStep = o.optInt("checkpointStep", 0),
            songId = o.optString("songId").takeIf { it.isNotBlank() },
            errorMessage = o.optString("errorMessage").takeIf { it.isNotBlank() },
            updatedAtMs = o.optLong("updatedAtMs", 0L)
        )
    }.getOrNull()

    fun exportPaAbXstreemReleasePackage(
        song: SongComposition,
        wavVerification: WavAudioVerification?
    ): Pair<PaAbXstreemReleasePackage, File> {
        val pkg = PaAbXstreemReleasePackage(
            songId = song.id,
            title = song.title,
            albumTitle = song.albumTitle,
            artistCredit = song.artistCredit,
            genre = song.genre.displayName,
            language = song.language.displayName,
            bpm = song.bpm,
            keyName = song.keyName,
            durationMs = wavVerification?.durationMs ?: song.durationMs,
            coverArtPrompt = song.coverArtPrompt
        )
        val out = File(releasesDir, "${song.id}_paabxstreem_release.json")
        val json = JSONObject().apply {
            put("songId", pkg.songId)
            put("title", pkg.title)
            put("albumTitle", pkg.albumTitle)
            put("artistCredit", pkg.artistCredit)
            put("genre", pkg.genre)
            put("language", pkg.language)
            put("bpm", pkg.bpm)
            put("keyName", pkg.keyName)
            put("durationMs", pkg.durationMs)
            put("isrcStatus", pkg.isrcStatus)
            put("distributionStatus", pkg.distributionStatus)
            put("verifiedStreams", 0)
            put("verifiedRoyaltiesInr", 0.0)
            put("actualCostInr", 0.0)
            put("commercialLicenseClear", pkg.commercialLicenseClear)
            put("coverArtPrompt", pkg.coverArtPrompt)
            put("audioSha256", wavVerification?.sha256 ?: "NOT_RENDERED")
            put("vocalSourceHonesty", song.vocalSynthesisHonestStatus)
            put("createdAtMs", pkg.createdAtMs)
        }
        out.writeText(json.toString(2), Charsets.UTF_8)
        return pkg to out
    }
}

data class SavedSongSummary(
    val id: String,
    val title: String,
    val albumTitle: String,
    val genre: String,
    val language: String,
    val bpm: Int,
    val keyName: String,
    val durationMs: Long,
    val wavFilePath: String?,
    val midiFilePath: String?,
    val srtFilePath: String?,
    val lyricsSource: String,
    val createdAtMs: Long
)
