package com.example.movietransform73

import android.content.ContentValues
import android.content.Context
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.MovieProductionDataEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Thread-safe local persistence, Room DB v40 metadata sync, audio recording,
 * and zero-permission scoped MediaStore Gallery exporter for Mission 73.
 *
 * Preserves Room DB schema v40 without bumping database version or resetting tables.
 */
class MovieTransformationRepository(
    private val context: Context,
    private val analyzer: MovieIntelligenceAnalyzer = MovieIntelligenceAnalyzer()
) {
    companion object {
        private const val TAG = "MovieTransformRepo"
        private const val STORE_DIR = "movie_transformation_studio"
        private const val PROJECTS_FILE = "projects.json"
        private const val VOICE_DIR = "voice_tracks"
        private const val REFS_DIR = "character_refs"
        private const val MOCAP_DIR = "motion_clips"
    }

    private val lock = Any()
    private var mediaRecorder: MediaRecorder? = null
    private var activeRecordingFile: File? = null
    private var recordingStartMs: Long = 0L

    private val storeDir: File
        get() = File(context.filesDir, STORE_DIR).apply { mkdirs() }

    private val projectsFile: File
        get() = File(storeDir, PROJECTS_FILE)

    suspend fun loadProjects(): List<TransformationProject> = withContext(Dispatchers.IO) {
        synchronized(lock) {
            if (!projectsFile.exists()) return@withContext emptyList()
            runCatching {
                val raw = projectsFile.readText()
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        arr.optJSONObject(i)?.let { add(decodeProject(it)) }
                    }
                }
            }.getOrElse {
                Log.e(TAG, "Failed to decode projects.json", it)
                emptyList()
            }
        }
    }

    suspend fun saveProject(project: TransformationProject): TransformationProject = withContext(Dispatchers.IO) {
        val syncedTimestamp = syncProjectMetadataToRoomV40(project)
        val updated = project.copy(
            roomV40SyncedAtMs = syncedTimestamp,
            updatedAtMs = System.currentTimeMillis()
        )
        synchronized(lock) {
            val current = if (projectsFile.exists()) {
                runCatching { JSONArray(projectsFile.readText()) }.getOrElse { JSONArray() }
            } else {
                JSONArray()
            }
            val next = JSONArray()
            next.put(encodeProject(updated))
            for (i in 0 until current.length()) {
                val obj = current.optJSONObject(i) ?: continue
                if (obj.optString("projectId") != updated.projectId) {
                    next.put(obj)
                }
            }
            projectsFile.writeText(next.toString(2))
        }
        updated
    }

    /**
     * Persists lightweight project metadata into the existing Room DB v40 `movie_production_data`
     * table without modifying schemas or bumping DB version.
     */
    private suspend fun syncProjectMetadataToRoomV40(project: TransformationProject): Long {
        return runCatching {
            val dao = CinemaAppDatabase.getDatabase(context).movieProductionDataDao()
            val summaryJson = JSONObject().apply {
                put("module", "MISSION_73_MOVIE_TRANSFORMATION_STUDIO")
                put("projectId", project.projectId)
                put("title", project.title)
                put("sourceFileName", project.mediaInfo?.fileName.orEmpty())
                put("sourceSha256", project.mediaInfo?.sha256.orEmpty())
                put("durationMs", project.mediaInfo?.durationMs ?: 0L)
                put("sceneCount", project.scenes.size)
                put("refPhotoCount", project.characters.sumOf { it.referencePhotos.size })
                put("motionClipCount", project.motionClips.size)
                put("voiceTrackCount", project.voiceTracks.size)
                put("latestRenderSha256", project.latestRender?.sha256.orEmpty())
                put("galleryExportUri", project.latestRender?.galleryExportUri.orEmpty())
            }.toString()

            val existing = dao.getByProjectId(project.projectId)
            val now = System.currentTimeMillis()
            val entity = existing?.copy(
                projectTitle = project.title,
                scriptBreakdownJson = summaryJson,
                updatedAt = now
            ) ?: MovieProductionDataEntity(
                projectId = project.projectId,
                projectTitle = project.title,
                scriptTitle = "Movie Transformation: ${project.title}",
                scriptBreakdownJson = summaryJson,
                updatedAt = now
            )
            dao.upsert(entity)
            now
        }.getOrElse {
            Log.w(TAG, "Room v40 metadata sync deferred: ${it.message}")
            0L
        }
    }

    suspend fun copyReferencePhoto(uri: Uri, projectId: String, role: CharacterRole, angle: ReferencePhotoAngle): Result<ReferencePhoto> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeDir = File(storeDir, "$REFS_DIR/$projectId").apply { mkdirs() }
                val fileName = "${role.name.lowercase()}_${angle.name.lowercase()}_${System.currentTimeMillis()}.jpg"
                require(MovieTransformationSafetyGate.isSafeFileName(fileName)) { "Unsafe reference filename." }
                val dest = File(safeDir, fileName)
                context.contentResolver.openInputStream(uri)?.use { inp ->
                    dest.outputStream().use { out -> inp.copyTo(out) }
                } ?: error("Cannot read selected photo.")
                require(dest.exists() && dest.length() > 0L) { "Copied reference photo is empty." }
                ReferencePhoto(
                    angle = angle,
                    uriOrPath = dest.absolutePath,
                    displayName = fileName
                )
            }
        }

    fun createMotionCaptureOutputFile(projectId: String): File {
        val dir = File(storeDir, "$MOCAP_DIR/$projectId").apply { mkdirs() }
        return File(dir, "mocap_${System.currentTimeMillis()}.mp4")
    }

    suspend fun copyMotionVideo(uri: Uri, projectId: String, label: String, targetCharacterId: String?): Result<MotionCaptureClip> =
        withContext(Dispatchers.IO) {
            runCatching {
                val dest = createMotionCaptureOutputFile(projectId)
                context.contentResolver.openInputStream(uri)?.use { inp ->
                    dest.outputStream().use { out -> inp.copyTo(out) }
                } ?: error("Cannot read motion capture video.")
                val info = analyzer.inspectLocalFile(dest, uri.toString(), dest.name)
                MotionCaptureClip(
                    label = label.ifBlank { "Motion Clip" },
                    sourceUriOrPath = dest.absolutePath,
                    captureSource = "GALLERY_VIDEO",
                    durationMs = info.durationMs,
                    targetCharacterId = targetCharacterId,
                    keyframeCountEstimate = ((info.durationMs / 1000L) * 24L).toInt().coerceAtLeast(1)
                )
            }
        }

    fun startVoiceRecording(projectId: String): Result<File> = runCatching {
        stopActiveRecorderSafely()
        val dir = File(storeDir, "$VOICE_DIR/$projectId").apply { mkdirs() }
        val file = File(dir, "voice_${System.currentTimeMillis()}.m4a")
        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        recorder.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioSamplingRate(44100)
            setAudioEncodingBitRate(128_000)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        mediaRecorder = recorder
        activeRecordingFile = file
        recordingStartMs = System.currentTimeMillis()
        file
    }

    fun stopVoiceRecording(): Result<Pair<File, Long>> = runCatching {
        val file = activeRecordingFile ?: error("No active voice recording.")
        val durationMs = (System.currentTimeMillis() - recordingStartMs).coerceAtLeast(0L)
        val recorder = mediaRecorder
        mediaRecorder = null
        activeRecordingFile = null
        try {
            recorder?.stop()
        } finally {
            runCatching { recorder?.release() }
        }
        require(file.exists() && file.length() > 0L) { "Recorded voice clip is empty." }
        file to durationMs
    }

    fun stopActiveRecorderSafely() {
        val rec = mediaRecorder
        mediaRecorder = null
        activeRecordingFile = null
        if (rec != null) {
            runCatching { rec.stop() }
            runCatching { rec.release() }
        }
    }

    /**
     * Scoped MediaStore Gallery export (zero broad storage permissions required on API 29+).
     */
    suspend fun exportMp4ToGallery(
        sourceFile: File,
        movieTitle: String,
        outputFileName: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(sourceFile.exists() && sourceFile.length() > 0L) { "Rendered MP4 does not exist." }
            val safeName = outputFileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                .let { if (it.endsWith(".mp4", ignoreCase = true)) it else "$it.mp4" }
            require(MovieTransformationSafetyGate.isSafeFileName(safeName)) { "Unsafe export filename." }

            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, safeName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.TITLE, movieTitle.ifBlank { "Bikash AI Studio Transformed Movie" })
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/BikashAIStudio")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }
            val uri = resolver.insert(collection, values)
                ?: error("MediaStore failed to allocate gallery entry.")
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { inp -> inp.copyTo(out) }
            } ?: error("Failed to open gallery output stream.")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val done = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
            }
            uri.toString()
        }
    }

    /**
     * Privacy control (Mission 74 Phase 12): permanently deletes all uploaded reference photos,
     * recorded voice tracks, and captured motion clips for the given project without touching
     * the owner's preserved original movie file or unrelated projects.
     */
    suspend fun deleteBiometricAndVoiceData(projectId: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            var deletedFiles = 0
            listOf(REFS_DIR, VOICE_DIR, MOCAP_DIR).forEach { sub ->
                val dir = File(storeDir, "$sub/$projectId")
                if (dir.exists()) {
                    dir.walkBottomUp().forEach { f ->
                        if (f.isFile && f.delete()) deletedFiles++
                    }
                    dir.deleteRecursively()
                }
            }
            deletedFiles
        }
    }

    internal fun encodeProject(p: TransformationProject): JSONObject = JSONObject().apply {
        put("projectId", p.projectId)
        put("title", p.title)
        put("roomV40SyncedAtMs", p.roomV40SyncedAtMs)
        put("updatedAtMs", p.updatedAtMs)
        p.mediaInfo?.let { m ->
            put("mediaInfo", JSONObject().apply {
                put("sourceUri", m.sourceUri)
                put("originalCopyPath", m.originalCopyPath)
                put("fileName", m.fileName)
                put("mimeType", m.mimeType)
                put("fileSizeBytes", m.fileSizeBytes)
                put("sha256", m.sha256)
                put("durationMs", m.durationMs)
                put("width", m.width)
                put("height", m.height)
                put("rotationDegrees", m.rotationDegrees)
                put("bitrateBps", m.bitrateBps)
                put("videoCodec", m.videoCodec)
                put("audioCodec", m.audioCodec)
                put("audioSampleRateHz", m.audioSampleRateHz)
                put("audioChannelCount", m.audioChannelCount)
                put("hasVideoTrack", m.hasVideoTrack)
                put("hasAudioTrack", m.hasAudioTrack)
                put("importedAtMs", m.importedAtMs)
            })
        }
        put("scenes", JSONArray().apply {
            p.scenes.forEach { s ->
                put(JSONObject().apply {
                    put("sceneId", s.sceneId)
                    put("sceneNumber", s.sceneNumber)
                    put("title", s.title)
                    put("startMs", s.startMs)
                    put("endMs", s.endMs)
                    put("confidenceScore", s.confidenceScore.toDouble())
                    put("detectionMethod", s.detectionMethod)
                    put("lightingSummary", s.lightingSummary)
                    put("averageLuminance", s.averageLuminance.toDouble())
                    put("notes", s.notes)
                })
            }
        })
        put("characters", JSONArray().apply {
            p.characters.forEach { c ->
                put(JSONObject().apply {
                    put("characterId", c.characterId)
                    put("name", c.name)
                    put("role", c.role.name)
                    put("replacementScope", c.replacementScope.name)
                    put("appearanceNotes", c.appearanceNotes)
                    put("costumePrompt", c.costumePrompt)
                    put("hairStylePrompt", c.hairStylePrompt)
                    put("identityConsentAttested", c.identityConsentAttested)
                    put("subjectIsConfirmedAdult", c.subjectIsConfirmedAdult)
                    put("subjectConsentName", c.subjectConsentName)
                    put("referencePhotos", JSONArray().apply {
                        c.referencePhotos.forEach { ref ->
                            put(JSONObject().apply {
                                put("photoId", ref.photoId)
                                put("angle", ref.angle.name)
                                put("uriOrPath", ref.uriOrPath)
                                put("displayName", ref.displayName)
                                put("addedAtMs", ref.addedAtMs)
                            })
                        }
                    })
                    put("continuityRules", JSONObject().apply {
                        put("preserveFacialConsistency", c.continuityRules.preserveFacialConsistency)
                        put("preserveBodyAppearance", c.continuityRules.preserveBodyAppearance)
                        put("preserveClothingContinuity", c.continuityRules.preserveClothingContinuity)
                        put("preserveSceneContinuity", c.continuityRules.preserveSceneContinuity)
                        put("preserveLightingCompatibility", c.continuityRules.preserveLightingCompatibility)
                        put("preserveCharacterProportions", c.continuityRules.preserveCharacterProportions)
                        put("allowFullBodyTransformation", c.continuityRules.allowFullBodyTransformation)
                    })
                })
            }
        })
        put("motionClips", JSONArray().apply {
            p.motionClips.forEach { mc ->
                put(JSONObject().apply {
                    put("clipId", mc.clipId)
                    put("label", mc.label)
                    put("sourceUriOrPath", mc.sourceUriOrPath)
                    put("captureSource", mc.captureSource)
                    put("durationMs", mc.durationMs)
                    put("targetCharacterId", mc.targetCharacterId ?: "")
                    put("keyframeCountEstimate", mc.keyframeCountEstimate)
                    put("recordedAtMs", mc.recordedAtMs)
                })
            }
        })
        put("voiceTracks", JSONArray().apply {
            p.voiceTracks.forEach { vt ->
                put(JSONObject().apply {
                    put("trackId", vt.trackId)
                    put("title", vt.title)
                    put("language", vt.language.name)
                    put("emotion", vt.emotion.name)
                    put("dialogueText", vt.dialogueText)
                    put("audioFilePath", vt.audioFilePath)
                    put("durationMs", vt.durationMs)
                    put("targetCharacterId", vt.targetCharacterId ?: "")
                    put("voiceConsentAttested", vt.voiceConsentAttested)
                    put("speakerConsentName", vt.speakerConsentName)
                    put("createdAtMs", vt.createdAtMs)
                })
            }
        })
        put("vfxConfig", JSONObject().apply {
            val v = p.vfxConfig
            put("enableFaceReplacement", v.enableFaceReplacement)
            put("enableFullBodyReplacement", v.enableFullBodyReplacement)
            put("enableCostumeChange", v.enableCostumeChange)
            put("enableHairStyleChange", v.enableHairStyleChange)
            put("enableBackgroundReplacement", v.enableBackgroundReplacement)
            put("enableLightingMatch", v.enableLightingMatch)
            put("enableColorGrade", v.enableColorGrade)
            put("enableMotionTracking", v.enableMotionTracking)
            put("enableLipSyncAlignment", v.enableLipSyncAlignment)
            put("enableCinematicPostProcess", v.enableCinematicPostProcess)
            put("exposureDelta", v.exposureDelta.toDouble())
            put("contrastMultiplier", v.contrastMultiplier.toDouble())
            put("saturationMultiplier", v.saturationMultiplier.toDouble())
            put("warmthShift", v.warmthShift.toDouble())
            put("selectedTrimStartMs", v.selectedTrimStartMs)
            put("selectedTrimEndMs", v.selectedTrimEndMs)
            put("musicMixLabel", v.musicMixLabel)
            put("backgroundPrompt", v.backgroundPrompt)
        })
        put("rightsAttestation", JSONObject().apply {
            val r = p.rightsAttestation
            put("ownsOrLicensedSourceMovie", r.ownsOrLicensedSourceMovie)
            put("rightsholderName", r.rightsholderName)
            put("noDeceptiveImpersonationConfirmed", r.noDeceptiveImpersonationConfirmed)
            put("noSexualDeepfakeConfirmed", r.noSexualDeepfakeConfirmed)
            put("noMinorIdentityManipulationConfirmed", r.noMinorIdentityManipulationConfirmed)
            put("syntheticMediaLabelEnabled", r.syntheticMediaLabelEnabled)
            put("attestedAtMs", r.attestedAtMs)
        })
    }

    internal fun decodeProject(o: JSONObject): TransformationProject {
        val mObj = o.optJSONObject("mediaInfo")
        val media = mObj?.let {
            MovieMediaInfo(
                sourceUri = it.optString("sourceUri"),
                originalCopyPath = it.optString("originalCopyPath"),
                fileName = it.optString("fileName"),
                mimeType = it.optString("mimeType", "video/mp4"),
                fileSizeBytes = it.optLong("fileSizeBytes"),
                sha256 = it.optString("sha256"),
                durationMs = it.optLong("durationMs"),
                width = it.optInt("width"),
                height = it.optInt("height"),
                rotationDegrees = it.optInt("rotationDegrees"),
                bitrateBps = it.optLong("bitrateBps"),
                videoCodec = it.optString("videoCodec"),
                audioCodec = it.optString("audioCodec"),
                audioSampleRateHz = it.optInt("audioSampleRateHz"),
                audioChannelCount = it.optInt("audioChannelCount"),
                hasVideoTrack = it.optBoolean("hasVideoTrack"),
                hasAudioTrack = it.optBoolean("hasAudioTrack"),
                importedAtMs = it.optLong("importedAtMs")
            )
        }
        val scenes = buildList {
            val arr = o.optJSONArray("scenes") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val s = arr.optJSONObject(i) ?: continue
                add(
                    DetectedScene(
                        sceneId = s.optString("sceneId"),
                        sceneNumber = s.optInt("sceneNumber", i + 1),
                        title = s.optString("title", "Scene ${i + 1}"),
                        startMs = s.optLong("startMs"),
                        endMs = s.optLong("endMs"),
                        confidenceScore = s.optDouble("confidenceScore", 0.5).toFloat(),
                        detectionMethod = s.optString("detectionMethod"),
                        lightingSummary = s.optString("lightingSummary"),
                        averageLuminance = s.optDouble("averageLuminance", 0.5).toFloat(),
                        notes = s.optString("notes")
                    )
                )
            }
        }
        val characters = buildList {
            val arr = o.optJSONArray("characters") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val c = arr.optJSONObject(i) ?: continue
                val role = runCatching { CharacterRole.valueOf(c.optString("role")) }.getOrDefault(CharacterRole.HERO)
                val scope = runCatching { TransformationScope.valueOf(c.optString("replacementScope")) }
                    .getOrDefault(TransformationScope.FACE_ONLY)
                val refs = buildList {
                    val rArr = c.optJSONArray("referencePhotos") ?: JSONArray()
                    for (j in 0 until rArr.length()) {
                        val r = rArr.optJSONObject(j) ?: continue
                        val angle = runCatching { ReferencePhotoAngle.valueOf(r.optString("angle")) }
                            .getOrDefault(ReferencePhotoAngle.FRONT_FACE)
                        add(
                            ReferencePhoto(
                                photoId = r.optString("photoId"),
                                angle = angle,
                                uriOrPath = r.optString("uriOrPath"),
                                displayName = r.optString("displayName"),
                                addedAtMs = r.optLong("addedAtMs")
                            )
                        )
                    }
                }
                val cr = c.optJSONObject("continuityRules")
                add(
                    CharacterReferenceProfile(
                        characterId = c.optString("characterId"),
                        name = c.optString("name", role.displayName),
                        role = role,
                        replacementScope = scope,
                        referencePhotos = refs,
                        appearanceNotes = c.optString("appearanceNotes"),
                        costumePrompt = c.optString("costumePrompt"),
                        hairStylePrompt = c.optString("hairStylePrompt"),
                        identityConsentAttested = c.optBoolean("identityConsentAttested"),
                        subjectIsConfirmedAdult = c.optBoolean("subjectIsConfirmedAdult"),
                        subjectConsentName = c.optString("subjectConsentName"),
                        continuityRules = if (cr != null) {
                            CharacterContinuityRules(
                                preserveFacialConsistency = cr.optBoolean("preserveFacialConsistency", true),
                                preserveBodyAppearance = cr.optBoolean("preserveBodyAppearance", true),
                                preserveClothingContinuity = cr.optBoolean("preserveClothingContinuity", true),
                                preserveSceneContinuity = cr.optBoolean("preserveSceneContinuity", true),
                                preserveLightingCompatibility = cr.optBoolean("preserveLightingCompatibility", true),
                                preserveCharacterProportions = cr.optBoolean("preserveCharacterProportions", true),
                                allowFullBodyTransformation = cr.optBoolean("allowFullBodyTransformation", false)
                            )
                        } else CharacterContinuityRules()
                    )
                )
            }
        }.ifEmpty { TransformationProject.defaultRoleSlots() }

        val motionClips = buildList {
            val arr = o.optJSONArray("motionClips") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val mc = arr.optJSONObject(i) ?: continue
                add(
                    MotionCaptureClip(
                        clipId = mc.optString("clipId"),
                        label = mc.optString("label"),
                        sourceUriOrPath = mc.optString("sourceUriOrPath"),
                        captureSource = mc.optString("captureSource", "GALLERY_VIDEO"),
                        durationMs = mc.optLong("durationMs"),
                        targetCharacterId = mc.optString("targetCharacterId").ifBlank { null },
                        keyframeCountEstimate = mc.optInt("keyframeCountEstimate"),
                        recordedAtMs = mc.optLong("recordedAtMs")
                    )
                )
            }
        }
        val voiceTracks = buildList {
            val arr = o.optJSONArray("voiceTracks") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val vt = arr.optJSONObject(i) ?: continue
                val lang = runCatching { DialogueLanguage.valueOf(vt.optString("language")) }
                    .getOrDefault(DialogueLanguage.HINDI)
                val emotion = runCatching { VoiceEmotion.valueOf(vt.optString("emotion")) }
                    .getOrDefault(VoiceEmotion.NEUTRAL)
                add(
                    VoiceTrackSpec(
                        trackId = vt.optString("trackId"),
                        title = vt.optString("title"),
                        language = lang,
                        emotion = emotion,
                        dialogueText = vt.optString("dialogueText"),
                        audioFilePath = vt.optString("audioFilePath"),
                        durationMs = vt.optLong("durationMs"),
                        targetCharacterId = vt.optString("targetCharacterId").ifBlank { null },
                        voiceConsentAttested = vt.optBoolean("voiceConsentAttested"),
                        speakerConsentName = vt.optString("speakerConsentName"),
                        createdAtMs = vt.optLong("createdAtMs")
                    )
                )
            }
        }
        val vObj = o.optJSONObject("vfxConfig")
        val vfx = if (vObj != null) {
            VfxLayerConfig(
                enableFaceReplacement = vObj.optBoolean("enableFaceReplacement"),
                enableFullBodyReplacement = vObj.optBoolean("enableFullBodyReplacement"),
                enableCostumeChange = vObj.optBoolean("enableCostumeChange"),
                enableHairStyleChange = vObj.optBoolean("enableHairStyleChange"),
                enableBackgroundReplacement = vObj.optBoolean("enableBackgroundReplacement"),
                enableLightingMatch = vObj.optBoolean("enableLightingMatch", true),
                enableColorGrade = vObj.optBoolean("enableColorGrade", true),
                enableMotionTracking = vObj.optBoolean("enableMotionTracking", true),
                enableLipSyncAlignment = vObj.optBoolean("enableLipSyncAlignment"),
                enableCinematicPostProcess = vObj.optBoolean("enableCinematicPostProcess", true),
                exposureDelta = vObj.optDouble("exposureDelta", 0.0).toFloat(),
                contrastMultiplier = vObj.optDouble("contrastMultiplier", 1.08).toFloat(),
                saturationMultiplier = vObj.optDouble("saturationMultiplier", 1.05).toFloat(),
                warmthShift = vObj.optDouble("warmthShift", 0.04).toFloat(),
                selectedTrimStartMs = vObj.optLong("selectedTrimStartMs"),
                selectedTrimEndMs = vObj.optLong("selectedTrimEndMs"),
                musicMixLabel = vObj.optString("musicMixLabel", "Original Audio"),
                backgroundPrompt = vObj.optString("backgroundPrompt")
            )
        } else VfxLayerConfig()

        val rObj = o.optJSONObject("rightsAttestation")
        val rights = if (rObj != null) {
            RightsAndConsentAttestation(
                ownsOrLicensedSourceMovie = rObj.optBoolean("ownsOrLicensedSourceMovie"),
                rightsholderName = rObj.optString("rightsholderName"),
                noDeceptiveImpersonationConfirmed = rObj.optBoolean("noDeceptiveImpersonationConfirmed"),
                noSexualDeepfakeConfirmed = rObj.optBoolean("noSexualDeepfakeConfirmed"),
                noMinorIdentityManipulationConfirmed = rObj.optBoolean("noMinorIdentityManipulationConfirmed"),
                syntheticMediaLabelEnabled = rObj.optBoolean("syntheticMediaLabelEnabled", true),
                attestedAtMs = rObj.optLong("attestedAtMs")
            )
        } else RightsAndConsentAttestation()

        return TransformationProject(
            projectId = o.optString("projectId"),
            title = o.optString("title", "Untitled Transformation Project"),
            mediaInfo = media,
            scenes = scenes,
            characters = characters,
            motionClips = motionClips,
            voiceTracks = voiceTracks,
            vfxConfig = vfx,
            rightsAttestation = rights,
            roomV40SyncedAtMs = o.optLong("roomV40SyncedAtMs"),
            updatedAtMs = o.optLong("updatedAtMs")
        )
    }
}
