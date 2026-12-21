package com.example.media.render

import android.content.Context
import android.graphics.*
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.util.Log
import com.example.data.local.*
import com.example.data.models.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import kotlin.coroutines.coroutineContext

private const val TAG = "VideoExportService"

/**
 * Item specification for combining local image/video assets into an MP4 sequence.
 */
data class MediaAssetInput(
    val filePath: String,
    val durationMs: Long = 2000L,
    val title: String = ""
)

/**
 * Progress update emitted during hardware MediaCodec sequence encoding.
 */
data class VideoExportProgress(
    val currentFrame: Int,
    val totalFrames: Int,
    val progressPercent: Int,
    val stageMessage: String
)

class VideoExportService(
    private val context: Context,
    private val database: CinemaAppDatabase? = null,
    private val renderer: CinemaMediaCodecRenderer = CinemaMediaCodecRenderer()
) {
    companion object {
        private const val SEQUENCE_MIME_TYPE = MediaFormat.MIMETYPE_VIDEO_AVC
        private const val SEQUENCE_TIMEOUT_USEC = 10_000L
        private const val DEFAULT_SEQUENCE_WIDTH = 1280
        private const val DEFAULT_SEQUENCE_HEIGHT = 720
        private const val DEFAULT_SEQUENCE_FPS = 30
        private const val DEFAULT_SEQUENCE_BIT_RATE = 6_000_000
        private const val SEQUENCE_I_FRAME_INTERVAL = 1
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var activeRenderJob: Job? = null

    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

    fun startExport(
        projectId: String,
        options: RenderExportOptions = RenderExportOptions()
    ) {
        val db = database
        if (db == null) {
            _exportState.value = ExportState.Error("Room database not attached to VideoExportService for project export.")
            return
        }
        activeRenderJob?.cancel()
        activeRenderJob = scope.launch {
            try {
                _exportState.value = ExportState.Preparing("Assembling project sequences and assets...")

                // 1. Gather project metadata, scenes, storyboard shots, and generated assets
                val projectDao = db.movieProjectDao()
                val sceneDao = db.screenplayDao()
                val storyboardDao = db.storyboardDao()
                val assetDao = db.generatedAssetDao()

                val project = projectDao.getProjectById(projectId)
                val scenes = sceneDao.getScenesDirect(projectId)

                val filmTitle = project?.title ?: "MAYAAVI: THE ULTRA CINEMA"
                val director = project?.director ?: "Bikash Kumar Naik"

                _exportState.value = ExportState.Preparing("Synthesizing cinematic sequence frames...")

                val renderFrames = mutableListOf<RenderFrame>()

                // A. Hollywood Studio Opening Card
                if (options.includeTitleCard) {
                    val titleBitmap = createStudioTitleCard(
                        width = options.width,
                        height = options.height,
                        filmTitle = filmTitle,
                        director = director,
                        studioName = "BIKASH AI STUDIO • ADYA CINEMA"
                    )
                    renderFrames.add(RenderFrame(titleBitmap, title = "Opening Title Card", durationFrames = options.fps * 2))
                }

                // B. Censor Certificate Card
                if (options.includeCensorCard) {
                    val censorBitmap = createCensorCertificateCard(
                        width = options.width,
                        height = options.height,
                        filmTitle = filmTitle,
                        rating = "UA 16+",
                        applicant = director
                    )
                    renderFrames.add(RenderFrame(censorBitmap, title = "Censor Certificate Card", durationFrames = options.fps * 2))
                }

                // C. Project Storyboard & Screenplay Scenes
                val scenesToRender = if (scenes.isNotEmpty()) scenes else createDefaultScenesSequence(projectId)
                val allShots = storyboardDao.getShotsDirect(projectId)
                for ((idx, scene) in scenesToRender.withIndex()) {
                    val sceneNumber = idx + 1
                    val sceneShots = allShots.filter { it.sceneNumber == sceneNumber }

                    val sceneBitmap = createSceneFrame(
                        width = options.width,
                        height = options.height,
                        sceneNumber = sceneNumber,
                        sceneTitle = scene.sceneTitle,
                        intExt = scene.intExt,
                        location = scene.location,
                        timeOfDay = scene.timeOfDay,
                        action = scene.actionDescription,
                        dialogueText = if (options.includeSubtitles) extractDialogueSubtitle(scene.dialoguesJson) else ""
                    )

                    renderFrames.add(
                        RenderFrame(
                            bitmap = sceneBitmap,
                            title = "Scene $sceneNumber: ${scene.sceneTitle}",
                            dialogueText = extractDialogueSubtitle(scene.dialoguesJson),
                            durationFrames = options.fps * 3 // 3 seconds per scene
                        )
                    )
                }

                // D. End Credits Card
                if (options.includeCredits) {
                    val creditsBitmap = createEndCreditsCard(
                        width = options.width,
                        height = options.height,
                        filmTitle = filmTitle,
                        director = director
                    )
                    renderFrames.add(RenderFrame(creditsBitmap, title = "Closing Master Credits", durationFrames = options.fps * 2))
                }

                // 2. Prepare output MP4 file destination
                val moviesDir = File(context.filesDir, "rendered_movies").apply { mkdirs() }
                val timestamp = System.currentTimeMillis()
                val outputFile = File(moviesDir, "MASTER_${filmTitle.replace("[^a-zA-Z0-9]".toRegex(), "_")}_${timestamp}.mp4")

                _exportState.value = ExportState.Preparing("Initializing hardware MediaCodec encoder...")

                // 3. Execute MediaCodec + MediaMuxer encoding
                val result = renderer.encodeSequenceToMp4(
                    frames = renderFrames,
                    outputFile = outputFile,
                    options = options,
                    onProgress = { progress ->
                        _exportState.value = ExportState.Rendering(progress)
                    }
                )

                if (result.isSuccess) {
                    val finalFile = result.getOrThrow()
                    val fileSizeBytes = finalFile.length()
                    val totalFrames = renderFrames.sumOf { it.durationFrames }
                    val durationSeconds = totalFrames.toFloat() / options.fps

                    // Register in Generated Assets Vault
                    val assetId = "asset-export-$timestamp"
                    val generatedAsset = GeneratedAssetEntity(
                        assetId = assetId,
                        projectId = projectId,
                        sceneId = null,
                        sceneNumber = null,
                        shotNumber = null,
                        title = "Master Film Export • $filmTitle (${options.resolutionLabel})",
                        mediaType = GenerationMediaType.VIDEO.name,
                        assetUri = Uri.fromFile(finalFile).toString(),
                        thumbnailUri = Uri.fromFile(finalFile).toString(),
                        providerName = "Adya MediaCodec Hardware Engine",
                        prompt = "Master timeline sequence assembly. Total duration: ${String.format("%.1f", durationSeconds)}s",
                        aspectRatio = if (options.width > options.height) "16:9" else "9:16",
                        resolution = options.resolutionLabel,
                        durationSeconds = durationSeconds.toInt(),
                        createdAt = timestamp,
                        isApproved = true,
                        fileSizeBytes = fileSizeBytes
                    )
                    assetDao.insertAsset(generatedAsset)

                    _exportState.value = ExportState.Completed(
                        outputFile = finalFile,
                        outputUri = Uri.fromFile(finalFile).toString(),
                        fileSizeBytes = fileSizeBytes,
                        durationSeconds = durationSeconds,
                        resolution = options.resolutionLabel,
                        fps = options.fps
                    )
                } else {
                    val err = result.exceptionOrNull()?.localizedMessage ?: "Video export encoding failed."
                    _exportState.value = ExportState.Error(err)
                }
            } catch (e: CancellationException) {
                _exportState.value = ExportState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Video export failed", e)
                _exportState.value = ExportState.Error(e.localizedMessage ?: "Export failed.")
            }
        }
    }

    fun cancelExport() {
        activeRenderJob?.cancel()
        _exportState.value = ExportState.Idle
    }

    fun resetState() {
        _exportState.value = ExportState.Idle
    }

    /**
     * Composes a sequence of assets (images and/or video keyframe stills) specified
     * by file paths and frame durations into a single MP4 file using MediaCodec and MediaMuxer.
     *
     * @param assetInputs List of asset file paths with their respective frame durations
     * @param outputFileName Optional custom output file name (defaults to auto-generated master MP4)
     * @param options Target resolution, frame rate, and bitrate settings
     * @param onComplete Callback invoked with the Result of the exported MP4 File
     */
    fun exportCompositionSequence(
        assetInputs: List<CompositionAssetInput>,
        outputFileName: String? = null,
        options: RenderExportOptions = RenderExportOptions(),
        onComplete: (Result<File>) -> Unit = {}
    ) {
        activeRenderJob?.cancel()
        activeRenderJob = scope.launch {
            try {
                if (assetInputs.isEmpty()) {
                    val err = "Cannot export: asset input sequence is empty."
                    _exportState.value = ExportState.Error(err)
                    onComplete(Result.failure(IllegalArgumentException(err)))
                    return@launch
                }

                _exportState.value = ExportState.Preparing("Loading and decoding ${assetInputs.size} sequence asset(s)...")

                val renderFrames = mutableListOf<RenderFrame>()

                for ((idx, input) in assetInputs.withIndex()) {
                    if (!isActive) throw CancellationException("Export was cancelled.")

                    val file = File(input.filePath)
                    val bitmap = if (file.exists() && file.isFile) {
                        try {
                            // Decode file into bitmap with target scale
                            val opts = BitmapFactory.Options().apply {
                                inPreferredConfig = Bitmap.Config.ARGB_8888
                            }
                            val raw = BitmapFactory.decodeFile(file.absolutePath, opts)
                            if (raw != null) {
                                if (raw.width == options.width && raw.height == options.height) {
                                    raw
                                } else {
                                    Bitmap.createScaledBitmap(raw, options.width, options.height, true)
                                }
                            } else {
                                createProceduralAssetCard(options.width, options.height, input.title.ifBlank { "Asset ${idx + 1}" }, file.name, input.subtitleText)
                            }
                        } catch (e: Throwable) {
                            Log.w(TAG, "Failed to decode image from ${file.absolutePath}: ${e.message}")
                            createProceduralAssetCard(options.width, options.height, input.title.ifBlank { "Asset ${idx + 1}" }, file.name, input.subtitleText)
                        }
                    } else {
                        // Procedural fallback card for missing or virtual assets
                        createProceduralAssetCard(options.width, options.height, input.title.ifBlank { "Sequence ${idx + 1}" }, input.filePath, input.subtitleText)
                    }

                    renderFrames.add(
                        RenderFrame(
                            bitmap = bitmap,
                            title = input.title.ifBlank { "Clip ${idx + 1}" },
                            dialogueText = input.subtitleText,
                            durationFrames = input.durationFrames.coerceAtLeast(1)
                        )
                    )
                }

                val moviesDir = File(context.filesDir, "rendered_movies").apply { mkdirs() }
                val timestamp = System.currentTimeMillis()
                val safeName = outputFileName ?: "SEQUENCE_${timestamp}.mp4"
                val outputFile = File(moviesDir, if (safeName.endsWith(".mp4")) safeName else "$safeName.mp4")

                _exportState.value = ExportState.Preparing("Encoding asset sequence via MediaCodec...")

                val result = renderer.encodeSequenceToMp4(
                    frames = renderFrames,
                    outputFile = outputFile,
                    options = options,
                    onProgress = { progress ->
                        _exportState.value = ExportState.Rendering(progress)
                    }
                )

                if (result.isSuccess) {
                    val finalFile = result.getOrThrow()
                    val totalFrames = renderFrames.sumOf { it.durationFrames }
                    val durationSeconds = totalFrames.toFloat() / options.fps

                    _exportState.value = ExportState.Completed(
                        outputFile = finalFile,
                        outputUri = Uri.fromFile(finalFile).toString(),
                        fileSizeBytes = finalFile.length(),
                        durationSeconds = durationSeconds,
                        resolution = options.resolutionLabel,
                        fps = options.fps
                    )
                    onComplete(Result.success(finalFile))
                } else {
                    val errorMsg = result.exceptionOrNull()?.localizedMessage ?: "Asset sequence encoding failed."
                    _exportState.value = ExportState.Error(errorMsg)
                    onComplete(Result.failure(Exception(errorMsg)))
                }
            } catch (e: CancellationException) {
                _exportState.value = ExportState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Asset sequence export failed", e)
                _exportState.value = ExportState.Error(e.localizedMessage ?: "Export failed.")
                onComplete(Result.failure(e))
            }
        }
    }

    private fun createProceduralAssetCard(width: Int, height: Int, title: String, path: String, subtitle: String): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Draw deep cinematic gradient background (#121212 foundation)
        val gradient = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            intArrayOf(Color.parseColor("#0F0F0F"), Color.parseColor("#1C1C1C"), Color.parseColor("#141414")),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), Paint().apply { shader = gradient })

        // Border outline
        canvas.drawRect(
            16f, 16f, width - 16f, height - 16f,
            Paint().apply {
                color = Color.parseColor("#FFD700")
                style = Paint.Style.STROKE
                strokeWidth = 3f
                alpha = 90
            }
        )

        // Title text
        val titlePaint = Paint().apply {
            color = Color.parseColor("#F8FAFC")
            textSize = width * 0.04f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText(title, width / 2f, height * 0.42f, titlePaint)

        // Subtitle / Asset path text
        val subPaint = Paint().apply {
            color = Color.parseColor("#00E5FF")
            textSize = width * 0.022f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val displayPath = if (path.length > 50) "..." + path.takeLast(47) else path
        canvas.drawText(displayPath, width / 2f, height * 0.52f, subPaint)

        if (subtitle.isNotBlank()) {
            val dialoguePaint = Paint().apply {
                color = Color.parseColor("#FFD700")
                textSize = width * 0.025f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
            }
            canvas.drawText("\"$subtitle\"", width / 2f, height * 0.68f, dialoguePaint)
        }

        return bitmap
    }

    private fun createStudioTitleCard(width: Int, height: Int, filmTitle: String, director: String, studioName: String): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Draw deep cinematic gradient background (#121212 foundation)
        val gradient = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            intArrayOf(Color.parseColor("#0A0A0A"), Color.parseColor("#151515"), Color.parseColor("#1C150A"), Color.parseColor("#0D0D0D")),
            floatArrayOf(0f, 0.4f, 0.8f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), Paint().apply { shader = gradient })

        // Optical gold flare border
        val borderPaint = Paint().apply {
            color = Color.parseColor("#FFD700")
            alpha = 100
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRect(30f, 30f, (width - 30).toFloat(), (height - 30).toFloat(), borderPaint)

        // Studio name
        val studioPaint = Paint().apply {
            color = Color.parseColor("#94A3B8")
            textSize = 22f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.2f
        }
        canvas.drawText(studioName.uppercase(), width / 2f, height * 0.32f, studioPaint)

        // Film Title
        val titlePaint = Paint().apply {
            color = Color.parseColor("#FFD700")
            textSize = 52f
            isAntiAlias = true
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.15f
        }
        canvas.drawText(filmTitle.uppercase(), width / 2f, height * 0.50f, titlePaint)

        // Director
        val dirPaint = Paint().apply {
            color = Color.parseColor("#F8FAFC")
            textSize = 26f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("A FILM BY $director", width / 2f, height * 0.65f, dirPaint)

        // Subtitle PaAbStream
        val subPaint = Paint().apply {
            color = Color.parseColor("#00E5FF")
            textSize = 18f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("PAABSTREAM 4K CINEMA PRESENTATION", width / 2f, height * 0.78f, subPaint)

        return bitmap
    }

    private fun createCensorCertificateCard(width: Int, height: Int, filmTitle: String, rating: String, applicant: String): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Deep blue-tinted parchment canvas
        canvas.drawColor(Color.parseColor("#080D1A"))

        val borderPaint = Paint().apply {
            color = Color.parseColor("#00E5FF")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRect(24f, 24f, (width - 24).toFloat(), (height - 24).toFloat(), borderPaint)

        val headerPaint = Paint().apply {
            color = Color.parseColor("#00E5FF")
            textSize = 30f
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText("CENTRAL BOARD OF FILM CERTIFICATION", width / 2f, 90f, headerPaint)

        val certPaint = Paint().apply {
            color = Color.parseColor("#FFD700")
            textSize = 48f
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText("CERTIFICATE: $rating", width / 2f, height * 0.40f, certPaint)

        val detailPaint = Paint().apply {
            color = Color.WHITE
            textSize = 24f
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText("FILM: $filmTitle", width / 2f, height * 0.55f, detailPaint)
        canvas.drawText("APPLICANT / DIRECTOR: $applicant", width / 2f, height * 0.68f, detailPaint)

        val authPaint = Paint().apply {
            color = Color.parseColor("#10B981")
            textSize = 20f
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText("DIGITALLY SIGNED & VERIFIED BY ADYA AI CINEMA ENGINE", width / 2f, height * 0.82f, authPaint)

        return bitmap
    }

    private fun createSceneFrame(
        width: Int,
        height: Int,
        sceneNumber: Int,
        sceneTitle: String,
        intExt: String,
        location: String,
        timeOfDay: String,
        action: String,
        dialogueText: String
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Dark cinematic background
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(Color.parseColor("#0F141C"), Color.parseColor("#1A202C"), Color.parseColor("#0F141C")),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Anamorphic 2.39:1 letterbox bars (top & bottom)
        val letterboxHeight = height * 0.12f
        val letterboxPaint = Paint().apply { color = Color.BLACK }
        canvas.drawRect(0f, 0f, width.toFloat(), letterboxHeight, letterboxPaint)
        canvas.drawRect(0f, height - letterboxHeight, width.toFloat(), height.toFloat(), letterboxPaint)

        // Top Slugline Header inside letterbox
        val slugPaint = Paint().apply {
            color = Color.parseColor("#FFD700")
            textSize = 20f
            isFakeBoldText = true
            isAntiAlias = true
        }
        canvas.drawText("SCENE $sceneNumber: $intExt $location - $timeOfDay", 36f, letterboxHeight * 0.70f, slugPaint)

        // Center Scene Graphic Box
        val sceneBoxPaint = Paint().apply {
            color = Color.parseColor("#FFD700")
            alpha = 40
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRect(36f, letterboxHeight + 20f, (width - 36).toFloat(), (height - letterboxHeight - 110f), sceneBoxPaint)

        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 36f
            isFakeBoldText = true
            isAntiAlias = true
        }
        canvas.drawText(sceneTitle.uppercase(), 60f, letterboxHeight + 80f, titlePaint)

        val actionPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 22f
            isAntiAlias = true
        }
        val lines = wrapText(action, 70)
        var lineY = letterboxHeight + 130f
        for (line in lines.take(3)) {
            canvas.drawText(line, 60f, lineY, actionPaint)
            lineY += 32f
        }

        // Subtitle Lower Third Burn-in
        if (dialogueText.isNotBlank()) {
            val subBgPaint = Paint().apply {
                color = Color.BLACK
                alpha = 210
            }
            canvas.drawRect(0f, height - letterboxHeight - 80f, width.toFloat(), height - letterboxHeight, subBgPaint)

            val subPaint = Paint().apply {
                color = Color.parseColor("#FFD700")
                textSize = 26f
                isAntiAlias = true
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
            }
            canvas.drawText(dialogueText, width / 2f, height - letterboxHeight - 32f, subPaint)
        }

        return bitmap
    }

    private fun createEndCreditsCard(width: Int, height: Int, filmTitle: String, director: String): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        canvas.drawColor(Color.parseColor("#0A0A0A"))

        val titlePaint = Paint().apply {
            color = Color.parseColor("#FFD700")
            textSize = 44f
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText(filmTitle.uppercase(), width / 2f, height * 0.35f, titlePaint)

        val crPaint = Paint().apply {
            color = Color.WHITE
            textSize = 24f
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText("EXECUTIVE DIRECTOR & AI ARCHITECT: $director", width / 2f, height * 0.52f, crPaint)
        canvas.drawText("PRODUCTION ENGINE: ADYA SUPREME CINEMA ENGINE 2026", width / 2f, height * 0.62f, crPaint)

        val outroPaint = Paint().apply {
            color = Color.parseColor("#00E5FF")
            textSize = 20f
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText("WORLDWIDE DISTRIBUTION VIA PAABSTREAM CLOUD", width / 2f, height * 0.78f, outroPaint)

        return bitmap
    }

    private fun extractDialogueSubtitle(dialoguesJson: String): String {
        return try {
            val array = org.json.JSONArray(dialoguesJson)
            if (array.length() > 0) {
                val obj = array.getJSONObject(0)
                val character = obj.optString("character", "LEAD")
                val text = obj.optString("dialogueText", "")
                if (text.isNotBlank()) "$character: \"$text\"" else ""
            } else ""
        } catch (e: Exception) {
            ""
        }
    }

    private fun wrapText(text: String, maxCharsPerLine: Int): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var currentLine = StringBuilder()

        for (word in words) {
            if (currentLine.length + word.length + 1 > maxCharsPerLine) {
                lines.add(currentLine.toString())
                currentLine = StringBuilder(word)
            } else {
                if (currentLine.isNotEmpty()) currentLine.append(" ")
                currentLine.append(word)
            }
        }
        if (currentLine.isNotEmpty()) {
            lines.add(currentLine.toString())
        }
        return lines
    }

    private fun createDefaultScenesSequence(projectId: String): List<ScreenplaySceneEntity> {
        return listOf(
            ScreenplaySceneEntity(
                projectId = projectId,
                sceneNumber = 1,
                id = "scene-1",
                sceneTitle = "THE INCITING AWAKENING",
                intExt = "INT.",
                location = "NEO-KASHI UNDERGROUND VAULT",
                timeOfDay = "NIGHT",
                characterNamesJson = "[\"VIKRAM\"]",
                actionDescription = "Atmospheric volumetric amber rain cascades through the quantum dampener core. Vikram activates the sequence console.",
                dialoguesJson = "[{\"character\":\"VIKRAM\",\"dialogueText\":\"The anomaly is stabilizing. We initiate now.\"}]",
                emotionalDirection = "Steely determination",
                sceneTransition = "SMASH CUT TO:"
            ),
            ScreenplaySceneEntity(
                projectId = projectId,
                sceneNumber = 2,
                id = "scene-2",
                sceneTitle = "CONFRONTATION AT THE COUNCIL",
                intExt = "EXT.",
                location = "CITADEL HIGHWAY SUMMIT",
                timeOfDay = "DAWN",
                characterNamesJson = "[\"VIKRAM\",\"MAYA\"]",
                actionDescription = "Overhead transport cruisers streak past holographic towers. Maya holds the neural encryption key.",
                dialoguesJson = "[{\"character\":\"MAYA\",\"dialogueText\":\"You cannot rewrite the entire timeline alone.\"}]",
                emotionalDirection = "Desperate confrontation",
                sceneTransition = "SMASH CUT TO:"
            ),
            ScreenplaySceneEntity(
                projectId = projectId,
                sceneNumber = 3,
                id = "scene-3",
                sceneTitle = "THE FINAL ASCENSION",
                intExt = "INT.",
                location = "CELESTIAL CHRONO CORE",
                timeOfDay = "NIGHT",
                characterNamesJson = "[\"VIKRAM\"]",
                actionDescription = "Golden light erupts from the temporal matrix, shattering the holographic veil across Neo-Kashi.",
                dialoguesJson = "[{\"character\":\"VIKRAM\",\"dialogueText\":\"We don't follow history. We bend it.\"}]",
                emotionalDirection = "Peak triumphant payoff",
                sceneTransition = "FADE OUT."
            )
        )
    }

    /**
     * Combines a list of local image/video asset inputs into a single hardware-encoded H.264 MP4 file.
     * Consolidated from the legacy `com.example.service.VideoExportService`.
     */
    suspend fun exportSequence(
        assetInputs: List<MediaAssetInput>,
        outputFile: File,
        width: Int = DEFAULT_SEQUENCE_WIDTH,
        height: Int = DEFAULT_SEQUENCE_HEIGHT,
        fps: Int = DEFAULT_SEQUENCE_FPS,
        bitRate: Int = DEFAULT_SEQUENCE_BIT_RATE,
        allowPlaceholderFallback: Boolean = true,
        onProgress: (VideoExportProgress) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        if (assetInputs.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Asset inputs list cannot be empty."))
        }

        outputFile.parentFile?.mkdirs()
        if (outputFile.exists()) {
            outputFile.delete()
        }

        val frameDurationUs = 1_000_000L / fps
        val totalFrames = assetInputs.sumOf { input ->
            (input.durationMs * fps / 1000).toInt().coerceAtLeast(1)
        }

        try {
            encodeAssetsViaMediaCodec(
                assetInputs = assetInputs,
                outputFile = outputFile,
                width = width,
                height = height,
                fps = fps,
                bitRate = bitRate,
                totalFrames = totalFrames,
                frameDurationUs = frameDurationUs,
                allowPlaceholderFallback = allowPlaceholderFallback,
                onProgress = onProgress
            )
            Result.success(outputFile)
        } catch (e: CancellationException) {
            if (outputFile.exists()) outputFile.delete()
            throw e
        } catch (e: Throwable) {
            if (outputFile.exists()) outputFile.delete()
            val detail = e.message?.takeIf { it.isNotBlank() } ?: e::class.java.simpleName
            Log.e(TAG, "Hardware/Software MediaCodec video export failed: $detail", e)
            Result.failure(
                IllegalStateException(
                    "MP4 video export failed ($detail). Original assets and project data remain preserved; please retry on a device with video/avc encoder support.",
                    e
                )
            )
        }
    }

    suspend fun exportSequence(
        filePaths: List<String>,
        durationsMs: List<Long>,
        outputFile: File,
        width: Int = DEFAULT_SEQUENCE_WIDTH,
        height: Int = DEFAULT_SEQUENCE_HEIGHT,
        fps: Int = DEFAULT_SEQUENCE_FPS,
        bitRate: Int = DEFAULT_SEQUENCE_BIT_RATE,
        allowPlaceholderFallback: Boolean = true,
        onProgress: (VideoExportProgress) -> Unit = {}
    ): Result<File> {
        val inputs = filePaths.mapIndexed { index, path ->
            MediaAssetInput(
                filePath = path,
                durationMs = durationsMs.getOrElse(index) { 2000L },
                title = File(path).nameWithoutExtension
            )
        }
        return exportSequence(
            assetInputs = inputs,
            outputFile = outputFile,
            width = width,
            height = height,
            fps = fps,
            bitRate = bitRate,
            allowPlaceholderFallback = allowPlaceholderFallback,
            onProgress = onProgress
        )
    }

    private data class SelectedAvcEncoder(
        val codecName: String?,
        val colorFormat: Int,
        val isPlanarI420: Boolean,
        val isSoftware: Boolean
    )

    private fun findOrderedSupportedAvcEncoders(): List<SelectedAvcEncoder> {
        return try {
            val allCodecs = android.media.MediaCodecList(android.media.MediaCodecList.ALL_CODECS).codecInfos
            val avcEncoders = allCodecs.filter { info ->
                info.isEncoder && info.supportedTypes.any { it.equals(SEQUENCE_MIME_TYPE, ignoreCase = true) }
            }
            // Prefer hardware encoders first, then genuinely available software encoders (c2.android.avc.encoder / OMX.google.h264.encoder)
            val ordered = avcEncoders.sortedBy { info ->
                val isSw = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    runCatching { info.isSoftwareOnly }.getOrDefault(isSoftwareAvcName(info.name))
                } else {
                    isSoftwareAvcName(info.name)
                }
                if (isSw) 1 else 0
            }
            val candidates = mutableListOf<SelectedAvcEncoder>()
            for (info in ordered) {
                val isSw = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    runCatching { info.isSoftwareOnly }.getOrDefault(isSoftwareAvcName(info.name))
                } else {
                    isSoftwareAvcName(info.name)
                }
                val caps = runCatching { info.getCapabilitiesForType(SEQUENCE_MIME_TYPE) }.getOrNull() ?: continue
                val formats = caps.colorFormats.toSet()
                when {
                    MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar in formats ->
                        candidates.add(SelectedAvcEncoder(info.name, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar, isPlanarI420 = false, isSoftware = isSw))
                    MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar in formats ->
                        candidates.add(SelectedAvcEncoder(info.name, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar, isPlanarI420 = true, isSoftware = isSw))
                    MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible in formats ->
                        candidates.add(SelectedAvcEncoder(info.name, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible, isPlanarI420 = false, isSoftware = isSw))
                }
            }
            candidates
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun isSoftwareAvcName(codecName: String): Boolean {
        val lower = codecName.lowercase()
        return lower.startsWith("omx.google.") ||
            lower.startsWith("c2.android.") ||
            lower.contains(".sw.") ||
            lower.contains("software")
    }

    private suspend fun encodeAssetsViaMediaCodec(
        assetInputs: List<MediaAssetInput>,
        outputFile: File,
        width: Int,
        height: Int,
        fps: Int,
        bitRate: Int,
        totalFrames: Int,
        frameDurationUs: Long,
        allowPlaceholderFallback: Boolean,
        onProgress: (VideoExportProgress) -> Unit
    ) {
        val candidates = findOrderedSupportedAvcEncoders()
        if (candidates.isEmpty()) {
            throw IllegalStateException(
                "No supported H.264 (video/avc) hardware or software encoder detected in MediaCodecList. Dummy MP4 creation is prohibited."
            )
        }

        val softwareAvailable = candidates.any { it.isSoftware }
        val encoderErrors = mutableListOf<String>()
        var activeCodec: MediaCodec? = null
        var selectedEncoder: SelectedAvcEncoder? = null

        for (candidate in candidates) {
            var attemptCodec: MediaCodec? = null
            try {
                val format = MediaFormat.createVideoFormat(SEQUENCE_MIME_TYPE, width, height).apply {
                    setInteger(MediaFormat.KEY_COLOR_FORMAT, candidate.colorFormat)
                    setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
                    setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                    setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, SEQUENCE_I_FRAME_INTERVAL)
                }
                attemptCodec = if (candidate.codecName != null) {
                    MediaCodec.createByCodecName(candidate.codecName)
                } else {
                    MediaCodec.createEncoderByType(SEQUENCE_MIME_TYPE)
                }
                attemptCodec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                attemptCodec.start()
                activeCodec = attemptCodec
                selectedEncoder = candidate
                break
            } catch (e: Throwable) {
                runCatching { attemptCodec?.release() }
                val kind = if (candidate.isSoftware) "SW" else "HW"
                encoderErrors.add("$kind ${candidate.codecName ?: "default"}: ${e.message ?: e::class.java.simpleName}")
                Log.w(TAG, "H.264 $kind encoder ${candidate.codecName} failed init, checking fallback...", e)
            }
        }

        val codec = activeCodec ?: throw IllegalStateException(
            "All detected H.264 encoders failed to initialize (software fallback detected=$softwareAvailable): ${encoderErrors.joinToString("; ")}"
        )
        val chosenEncoder = selectedEncoder!!

        val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false
        var wroteSample = false

        val bufferInfo = MediaCodec.BufferInfo()
        var currentFrameIndex = 0

        try {
            for ((itemIndex, assetInput) in assetInputs.withIndex()) {
                if (!coroutineContext.isActive) throw CancellationException("Export was cancelled.")

                val framesForItem = (assetInput.durationMs * fps / 1000).toInt().coerceAtLeast(1)
                val baseBitmap = loadSequenceAssetBitmap(
                    filePath = assetInput.filePath,
                    width = width,
                    height = height,
                    label = assetInput.title.ifBlank { "Clip ${itemIndex + 1}" },
                    allowPlaceholderFallback = allowPlaceholderFallback
                )
                val totalKeyframeSteps = minOf(framesForItem, 24).coerceAtLeast(1)
                var cachedStep = -1
                var currentYuv = ByteArray(0)

                for (f in 0 until framesForItem) {
                    if (!coroutineContext.isActive) throw CancellationException("Export was cancelled.")

                    val step = if (framesForItem <= 1) 0 else ((f * (totalKeyframeSteps - 1)) / (framesForItem - 1))
                    if (step != cachedStep) {
                        val t = if (totalKeyframeSteps <= 1) 0f else step.toFloat() / (totalKeyframeSteps - 1).toFloat()
                        val motionFrame = createSequenceKenBurnsFrame(baseBitmap, width, height, t, panRight = (itemIndex % 2 == 0))
                        currentYuv = if (chosenEncoder.isPlanarI420) {
                            convertSequenceBitmapToYuv420Planar(motionFrame, width, height)
                        } else {
                            convertSequenceBitmapToYuv420(motionFrame, width, height)
                        }
                        if (motionFrame !== baseBitmap) motionFrame.recycle()
                        cachedStep = step
                    }

                    val ptsUs = currentFrameIndex * frameDurationUs
                    var inputFed = false
                    while (!inputFed && coroutineContext.isActive) {
                        val inputBufferId = codec.dequeueInputBuffer(SEQUENCE_TIMEOUT_USEC)
                        if (inputBufferId >= 0) {
                            val inputBuffer = codec.getInputBuffer(inputBufferId)
                            inputBuffer?.clear()
                            val bytesToWrite = minOf(currentYuv.size, inputBuffer?.remaining() ?: currentYuv.size)
                            inputBuffer?.put(currentYuv, 0, bytesToWrite)
                            codec.queueInputBuffer(inputBufferId, 0, bytesToWrite, ptsUs, 0)
                            inputFed = true
                        }
                        drainSequenceEncoder(codec, muxer, bufferInfo, muxerStarted, trackIndex) { started, track, didWrite ->
                            muxerStarted = started
                            trackIndex = track
                            if (didWrite) wroteSample = true
                        }
                    }

                    currentFrameIndex++
                    val progressPercent = ((currentFrameIndex.toFloat() / totalFrames) * 100).toInt().coerceIn(0, 99)
                    onProgress(
                        VideoExportProgress(
                            currentFrame = currentFrameIndex,
                            totalFrames = totalFrames,
                            progressPercent = progressPercent,
                            stageMessage = "Encoding ${fps}fps H.264 Motion: ${assetInput.title.ifBlank { "Asset ${itemIndex + 1}" }} (Frame $currentFrameIndex/$totalFrames)"
                        )
                    )
                }
            }

            var eosFed = false
            while (!eosFed && coroutineContext.isActive) {
                val inputBufferId = codec.dequeueInputBuffer(SEQUENCE_TIMEOUT_USEC)
                if (inputBufferId >= 0) {
                    val ptsUs = currentFrameIndex * frameDurationUs
                    codec.queueInputBuffer(inputBufferId, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    eosFed = true
                }
                drainSequenceEncoder(codec, muxer, bufferInfo, muxerStarted, trackIndex) { started, track, didWrite ->
                    muxerStarted = started
                    trackIndex = track
                    if (didWrite) wroteSample = true
                }
            }

            var eosReached = false
            var tryAgainRetries = 0
            while (!eosReached && tryAgainRetries < 50 && coroutineContext.isActive) {
                val outIndex = codec.dequeueOutputBuffer(bufferInfo, SEQUENCE_TIMEOUT_USEC)
                if (outIndex >= 0) {
                    tryAgainRetries = 0
                    val encodedData = codec.getOutputBuffer(outIndex)
                    if (encodedData != null && bufferInfo.size > 0 && muxerStarted && trackIndex >= 0 &&
                        (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                    ) {
                        encodedData.position(bufferInfo.offset)
                        encodedData.limit(bufferInfo.offset + bufferInfo.size)
                        muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                        wroteSample = true
                    }
                    codec.releaseOutputBuffer(outIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        eosReached = true
                    }
                } else if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    tryAgainRetries = 0
                    if (!muxerStarted) {
                        trackIndex = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                } else if (outIndex == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    tryAgainRetries++
                }
            }

            if (!muxerStarted) {
                throw IllegalStateException("H.264 encoder (${chosenEncoder.codecName ?: "default"}) produced no output video track.")
            }

            onProgress(
                VideoExportProgress(
                    currentFrame = totalFrames,
                    totalFrames = totalFrames,
                    progressPercent = 100,
                    stageMessage = "Export Complete: ${outputFile.name}"
                )
            )
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
            runCatching { if (muxerStarted && wroteSample) muxer.stop() }
            runCatching { muxer.release() }
        }
    }

    private fun drainSequenceEncoder(
        codec: MediaCodec,
        muxer: MediaMuxer,
        bufferInfo: MediaCodec.BufferInfo,
        muxerStarted: Boolean,
        currentTrackIndex: Int,
        onMuxerConfigured: (Boolean, Int, Boolean) -> Unit
    ) {
        var isStarted = muxerStarted
        var trackIdx = currentTrackIndex
        var wroteSample = false

        while (true) {
            val outputBufferId = codec.dequeueOutputBuffer(bufferInfo, 0L)
            if (outputBufferId == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                if (!isStarted) {
                    trackIdx = muxer.addTrack(codec.outputFormat)
                    muxer.start()
                    isStarted = true
                    onMuxerConfigured(isStarted, trackIdx, wroteSample)
                }
            } else if (outputBufferId >= 0) {
                val encodedData = codec.getOutputBuffer(outputBufferId)
                if (encodedData != null && bufferInfo.size > 0 && isStarted && trackIdx >= 0 &&
                    (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                ) {
                    encodedData.position(bufferInfo.offset)
                    encodedData.limit(bufferInfo.offset + bufferInfo.size)
                    muxer.writeSampleData(trackIdx, encodedData, bufferInfo)
                    wroteSample = true
                }
                codec.releaseOutputBuffer(outputBufferId, false)
                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                    break
                }
            } else {
                break
            }
        }
        if (wroteSample) {
            onMuxerConfigured(isStarted, trackIdx, true)
        }
    }

    private fun loadSequenceAssetBitmap(
        filePath: String,
        width: Int,
        height: Int,
        label: String,
        allowPlaceholderFallback: Boolean
    ): Bitmap {
        val resolvedPath = if (filePath.startsWith("file://", ignoreCase = true)) {
            android.net.Uri.parse(filePath).path ?: filePath
        } else {
            filePath
        }
        val file = File(resolvedPath)
        if (file.exists() && file.isFile) {
            val isVideo = file.extension.lowercase() in listOf("mp4", "mkv", "mov", "webm", "3gp")
            if (isVideo) {
                try {
                    val retriever = MediaMetadataRetriever()
                    retriever.setDataSource(file.absolutePath)
                    val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    retriever.release()
                    if (frame != null) {
                        return if (frame.width == width && frame.height == height) frame
                        else Bitmap.createScaledBitmap(frame, width, height, true)
                    }
                } catch (e: Throwable) {
                    Log.w(TAG, "Failed to retrieve frame from video $filePath: ${e.message}")
                }
            } else {
                try {
                    val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
                    val decoded = BitmapFactory.decodeFile(file.absolutePath, opts)
                    if (decoded != null) {
                        return if (decoded.width == width && decoded.height == height) decoded
                        else Bitmap.createScaledBitmap(decoded, width, height, true)
                    }
                } catch (e: Throwable) {
                    Log.w(TAG, "Failed to decode image $filePath: ${e.message}")
                }
            }
        }
        if (!allowPlaceholderFallback) {
            throw IllegalStateException("Cannot decode approved image '$resolvedPath' — silent placeholder card fallback is disabled.")
        }
        return createSequenceFallbackCard(width, height, label, file.name)
    }

    private fun convertSequenceBitmapToYuv420(bitmap: Bitmap, width: Int, height: Int): ByteArray {
        val argb = IntArray(width * height)
        bitmap.getPixels(argb, 0, width, 0, 0, width, height)
        val yuv = ByteArray(width * height * 3 / 2)
        var yIndex = 0
        var uvIndex = width * height
        for (j in 0 until height) {
            for (i in 0 until width) {
                val color = argb[j * width + i]
                val r = (color shr 16) and 0xFF
                val g = (color shr 8) and 0xFF
                val b = color and 0xFF
                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yuv[yIndex++] = y.coerceIn(0, 255).toByte()
                if (j % 2 == 0 && i % 2 == 0) {
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    yuv[uvIndex++] = u.coerceIn(0, 255).toByte()
                    yuv[uvIndex++] = v.coerceIn(0, 255).toByte()
                }
            }
        }
        return yuv
    }

    private fun convertSequenceBitmapToYuv420Planar(bitmap: Bitmap, width: Int, height: Int): ByteArray {
        val argb = IntArray(width * height)
        bitmap.getPixels(argb, 0, width, 0, 0, width, height)
        val frameSize = width * height
        val chromaSize = frameSize / 4
        val yuv = ByteArray(frameSize + chromaSize * 2)
        var yIndex = 0
        var uIndex = frameSize
        var vIndex = frameSize + chromaSize
        for (j in 0 until height) {
            for (i in 0 until width) {
                val color = argb[j * width + i]
                val r = (color shr 16) and 0xFF
                val g = (color shr 8) and 0xFF
                val b = color and 0xFF
                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yuv[yIndex++] = y.coerceIn(0, 255).toByte()
                if (j % 2 == 0 && i % 2 == 0) {
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    yuv[uIndex++] = u.coerceIn(0, 255).toByte()
                    yuv[vIndex++] = v.coerceIn(0, 255).toByte()
                }
            }
        }
        return yuv
    }

    private fun createSequenceKenBurnsFrame(
        source: Bitmap,
        width: Int,
        height: Int,
        progress: Float,
        panRight: Boolean
    ): Bitmap {
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val zoom = 1.0f + 0.12f * progress
        val cropW = (source.width / zoom).toInt().coerceIn(1, source.width)
        val cropH = (source.height / zoom).toInt().coerceIn(1, source.height)
        val slackX = (source.width - cropW).coerceAtLeast(0)
        val slackY = (source.height - cropH).coerceAtLeast(0)
        val left = if (panRight) (slackX * progress).toInt() else (slackX * (1f - progress)).toInt()
        val top = (slackY * 0.5f * progress).toInt()
        val srcRect = Rect(left, top, (left + cropW).coerceAtMost(source.width), (top + cropH).coerceAtMost(source.height))
        val dstRect = Rect(0, 0, width, height)
        canvas.drawBitmap(source, srcRect, dstRect, null)
        return out
    }

    private fun createSequenceFallbackCard(width: Int, height: Int, title: String, subtitle: String): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.parseColor("#121212"))
        val borderPaint = Paint().apply {
            color = Color.parseColor("#FFD700")
            style = Paint.Style.STROKE
            strokeWidth = 4f
            alpha = 180
        }
        canvas.drawRect(20f, 20f, width - 20f, height - 20f, borderPaint)
        val titlePaint = Paint().apply {
            color = Color.parseColor("#F8FAFC")
            textSize = width * 0.045f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText(title, width / 2f, height * 0.45f, titlePaint)
        val subPaint = Paint().apply {
            color = Color.parseColor("#00E5FF")
            textSize = width * 0.025f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText(subtitle, width / 2f, height * 0.58f, subPaint)
        return bitmap
    }
}
