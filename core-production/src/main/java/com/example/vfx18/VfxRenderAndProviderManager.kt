package com.example.vfx18

import android.content.Context
import com.example.data.local.*
import com.example.editor.EditorTrackType
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * Manages:
 * - Compositing Layers (Add, Z-order, Opacity, Pos/Scale/Rotation, Mask, Chroma Key, Color Correction)
 *   while strictly keeping Motion Tracking & Rotoscoping gated unless external service configured
 * - VFX Provider Integration & Connection Tests (honest HTTPS checks, no credentials in code)
 * - VFX Render Manager (Queue, Progress, Cancellation, Retry Failed, History, Output Preview, Export)
 * - VFX Quality Control (8 automated checks including Phase 17 audio/video timeline sync & pixel QC)
 * - Workspace Snapshot loader + Security Audit / Credit tracking hooks
 */
class VfxRenderAndProviderManager(
    private val context: Context,
    private val database: CinemaAppDatabase,
    private val localService: LocalVfxCompositorAndRenderService,
    private val directorEngine: VfxDirectorAndConsistencyEngine
) {
    private val layerDao get() = database.vfxCompositeLayerDao()
    private val renderDao get() = database.vfxRenderJobDao()
    private val qcDao get() = database.vfxQcReportDao()
    private val providerDao get() = database.vfxProviderStatusDao()

    private val activeRenderCoroutines = ConcurrentHashMap<String, Job>()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    // ─── COMPOSITING LAYER CONTROLS ──────────────────────────────────────────

    suspend fun addCompositingLayer(
        projectId: String,
        sceneNumber: Int,
        layerName: String,
        layerRole: String,
        assetId: String? = null,
        sourcePath: String = "",
        chromaKeyEnabled: Boolean = false
    ): VfxCompositeLayerEntity = withContext(Dispatchers.IO) {
        val current = layerDao.getForScene(projectId, sceneNumber)
        val nextZ = (current.maxOfOrNull { it.zOrder } ?: -1) + 1
        val layer = VfxCompositeLayerEntity(
            projectId = projectId,
            sceneNumber = sceneNumber,
            layerName = layerName.ifBlank { "$layerRole Layer #$nextZ" },
            layerRole = layerRole,
            assetId = assetId,
            sourcePath = sourcePath,
            zOrder = nextZ,
            opacity = if (layerRole == "ORIGINAL_VIDEO") 1.0f else 0.85f,
            blendMode = if (layerRole == "VFX_OVERLAY") "ADD_SCREEN" else "NORMAL",
            chromaKeyEnabled = chromaKeyEnabled,
            motionTrackingEnabled = false,
            rotoscopingEnabled = false
        )
        layerDao.upsert(layer)
        layer
    }

    suspend fun updateCompositingLayer(
        layerId: String,
        opacity: Float? = null,
        offsetXNorm: Float? = null,
        offsetYNorm: Float? = null,
        scale: Float? = null,
        rotationDeg: Float? = null,
        zOrder: Int? = null,
        blendMode: String? = null,
        maskShape: String? = null,
        maskFeather: Float? = null,
        chromaKeyEnabled: Boolean? = null,
        chromaKeyColorHex: String? = null,
        chromaKeyTolerance: Float? = null,
        exposureAdjust: Float? = null,
        contrastAdjust: Float? = null,
        saturationAdjust: Float? = null,
        tempAdjust: Float? = null,
        isVisible: Boolean? = null,
        requestMotionTracking: Boolean = false,
        requestRotoscoping: Boolean = false
    ): Result<VfxCompositeLayerEntity> = withContext(Dispatchers.IO) {
        if (requestMotionTracking && !isBackendToolConfigured("ffmpeg-compositor")) {
            return@withContext Result.failure(
                UnsupportedOperationException("Motion Tracking is disabled: no computer-vision tracking library or external backend worker is configured.")
            )
        }
        if (requestRotoscoping && !isBackendToolConfigured("cloud-render-farm")) {
            return@withContext Result.failure(
                UnsupportedOperationException("Rotoscoping is disabled: automated neural rotoscoping requires an external segmentation backend service.")
            )
        }
        val layer = layerDao.getById(layerId)
            ?: return@withContext Result.failure(IllegalArgumentException("Compositing layer '$layerId' not found."))

        val updated = layer.copy(
            opacity = (opacity ?: layer.opacity).coerceIn(0f, 1f),
            offsetXNorm = (offsetXNorm ?: layer.offsetXNorm).coerceIn(-1f, 1f),
            offsetYNorm = (offsetYNorm ?: layer.offsetYNorm).coerceIn(-1f, 1f),
            scale = (scale ?: layer.scale).coerceIn(0.2f, 3.0f),
            rotationDeg = rotationDeg ?: layer.rotationDeg,
            zOrder = zOrder ?: layer.zOrder,
            blendMode = blendMode ?: layer.blendMode,
            maskShape = maskShape ?: layer.maskShape,
            maskFeather = (maskFeather ?: layer.maskFeather).coerceIn(0.05f, 0.9f),
            chromaKeyEnabled = chromaKeyEnabled ?: layer.chromaKeyEnabled,
            chromaKeyColorHex = chromaKeyColorHex ?: layer.chromaKeyColorHex,
            chromaKeyTolerance = (chromaKeyTolerance ?: layer.chromaKeyTolerance).coerceIn(0.05f, 0.8f),
            exposureAdjust = (exposureAdjust ?: layer.exposureAdjust).coerceIn(-1f, 1f),
            contrastAdjust = (contrastAdjust ?: layer.contrastAdjust).coerceIn(0.5f, 2f),
            saturationAdjust = (saturationAdjust ?: layer.saturationAdjust).coerceIn(0f, 2f),
            tempAdjust = (tempAdjust ?: layer.tempAdjust).coerceIn(-1f, 1f),
            isVisible = isVisible ?: layer.isVisible,
            motionTrackingEnabled = false,
            rotoscopingEnabled = false,
            updatedAt = System.currentTimeMillis()
        )
        layerDao.upsert(updated)
        Result.success(updated)
    }

    suspend fun swapLayerZOrder(layerId: String, delta: Int) = withContext(Dispatchers.IO) {
        val target = layerDao.getById(layerId) ?: return@withContext
        val layers = layerDao.getForScene(target.projectId, target.sceneNumber).toMutableList()
        val idx = layers.indexOfFirst { it.layerId == layerId }
        val newIdx = (idx + delta).coerceIn(0, (layers.size - 1).coerceAtLeast(0))
        if (idx >= 0 && newIdx != idx) {
            val moved = layers.removeAt(idx)
            layers.add(newIdx, moved)
            layerDao.upsertAll(layers.mapIndexed { i, item -> item.copy(zOrder = i) })
        }
    }

    suspend fun renderLiveCompositePreview(
        projectId: String,
        sceneNumber: Int,
        timeMs: Long
    ): Result<File> = withContext(Dispatchers.IO) {
        val layers = layerDao.getForScene(projectId, sceneNumber)
        val items = database.vfxTimelineItemDao().getForScene(projectId, sceneNumber)
        localService.renderCompositePng(
            layers = layers,
            timelineItems = items,
            outputFileName = "preview_${projectId.take(8)}_s$sceneNumber",
            timeMs = timeMs,
            width = 960,
            height = 540
        )
    }

    // ─── VFX PROVIDER ADAPTER REGISTRY ───────────────────────────────────────

    suspend fun refreshAndGetProviders(): List<VfxProviderStatusEntity> = withContext(Dispatchers.IO) {
        val configs = database.providerConfigDao().getAllConfigs().associateBy { it.providerId }
        val existing = providerDao.getAll().associateBy { it.providerId }
        val avcReady = localService.isAvcEncoderAvailable()

        val list = listOf(
            VfxProviderStatusEntity(
                providerId = "local-android-compositor",
                displayName = "Adya On-Device Canvas & MediaCodec VFX",
                providerType = "LOCAL_COMPOSITOR",
                capabilitiesJson = "30 Special FX Overlays, Layer Blending, Chroma Key, ColorMatrix, Masking, PNG Composite" +
                    if (avcReady) ", H.264 MP4 Multi-Frame Sequence" else "",
                status = "CONNECTED",
                configDetail = if (avcReady) "On-device Canvas + MediaCodec video/avc Ready" else "Canvas PNG Ready (video/avc unavailable on host)",
                lastTestedAt = existing["local-android-compositor"]?.lastTestedAt,
                lastTestResult = existing["local-android-compositor"]?.lastTestResult ?: "Verified built-in on-device engine",
                requiresBackendCredentials = false
            ),
            buildCloudProvider("gemini-image-services", "AI Image VFX Relighting (Backend Proxy)", "AI_IMAGE", "VFX plate & lighting matte image synthesis", configs, existing),
            buildCloudProvider("veo-vfx", "AI Video VFX Synthesis (Veo Proxy)", "AI_VIDEO_VFX", "Text/image-to-video neural pyro & atmospheric clips", configs, existing),
            buildCloudProvider("runway-gen-vfx", "AI Video Inpaint & VFX (Runway Proxy)", "AI_VIDEO_VFX", "Video-to-video stylization & object removal", configs, existing),
            buildCloudProvider("blender-3d-worker", "3D Engine / Blender Cycles Worker", "BLENDER_3D", ".GLB/.FBX/.BLEND CGI mesh animation & raytraced shadows", configs, existing),
            buildCloudProvider("ffmpeg-compositor", "FFmpeg Cloud Compositing & Tracking", "FFMPEG_COMPOSITOR", "Optical-flow motion tracking & ProRes filter graphs", configs, existing),
            buildCloudProvider("cloud-render-farm", "Cloud 4K VFX Render & Rotoscope Farm", "CLOUD_RENDER", "4K EXR multi-pass & neural rotoscoping", configs, existing)
        )
        providerDao.upsertAll(list)
        list
    }

    suspend fun testVfxProviderConnection(providerId: String): VfxProviderStatusEntity = withContext(Dispatchers.IO) {
        if (providerId == "local-android-compositor") {
            val avc = localService.isAvcEncoderAvailable()
            val updated = VfxProviderStatusEntity(
                providerId = providerId,
                displayName = "Adya On-Device Canvas & MediaCodec VFX",
                providerType = "LOCAL_COMPOSITOR",
                capabilitiesJson = "30 Special FX, Chroma Key, Mask, ColorMatrix, PNG Composite" + if (avc) ", H.264 MP4" else "",
                status = "CONNECTED",
                configDetail = "Local Canvas Verified | AVC Encoder=$avc",
                lastTestedAt = System.currentTimeMillis(),
                lastTestResult = "PASSED: On-device compositor healthy.",
                requiresBackendCredentials = false
            )
            providerDao.upsert(updated)
            logProviderSecurityAudit(providerId, "SUCCESS", updated.lastTestResult)
            return@withContext updated
        }

        val cfg = database.providerConfigDao().getConfig(providerId)
        val hasProxy = cfg != null && cfg.isEnabled && cfg.endpointUrl.startsWith("https://", true)
        if (!hasProxy || cfg == null) {
            val notCfg = VfxProviderStatusEntity(
                providerId = providerId,
                displayName = providerId,
                providerType = "CLOUD_RENDER",
                capabilitiesJson = "Requires secure HTTPS backend proxy",
                status = "NOT_CONFIGURED",
                configDetail = "API Not Configured — Credentials must reside on secure HTTPS backend.",
                lastTestedAt = System.currentTimeMillis(),
                lastTestResult = "NOT_CONFIGURED: No enabled HTTPS backend endpoint saved.",
                requiresBackendCredentials = true
            )
            providerDao.upsert(notCfg)
            logProviderSecurityAudit(providerId, "BLOCKED", notCfg.lastTestResult)
            return@withContext notCfg
        }

        // Perform real non-mock HTTP HEAD/GET check against user-supplied HTTPS backend proxy
        var resultStatus: String
        var resultMsg: String
        try {
            val sensitiveHeaders = cfg.retrieveSensitiveHeaders(context)
            val req = Request.Builder()
                .url(cfg.endpointUrl)
                .get()
                .apply {
                    sensitiveHeaders.forEach { (headerName, headerValue) ->
                        addHeader(headerName, headerValue)
                    }
                }
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    resultStatus = "CONNECTED"
                    resultMsg = "HTTPS proxy responded HTTP ${resp.code}."
                } else {
                    resultStatus = "FAILED"
                    resultMsg = "HTTPS endpoint returned HTTP ${resp.code}."
                }
            }
        } catch (t: Throwable) {
            resultStatus = "FAILED"
            resultMsg = t.message ?: "Network connection to HTTPS proxy failed."
        }

        val updated = VfxProviderStatusEntity(
            providerId = providerId,
            displayName = providerId,
            providerType = "CLOUD_RENDER",
            capabilitiesJson = "External HTTPS backend worker",
            status = resultStatus,
            configDetail = cfg.endpointUrl,
            lastTestedAt = System.currentTimeMillis(),
            lastTestResult = resultMsg,
            requiresBackendCredentials = true
        )
        providerDao.upsert(updated)
        logProviderSecurityAudit(providerId, resultStatus, resultMsg)
        updated
    }

    // ─── RENDER QUEUE MANAGER (PROGRESS, CANCEL, RETRY, EXPORT) ──────────────

    suspend fun enqueueAndExecuteRenderJob(
        projectId: String,
        sceneNumber: Int,
        jobTitle: String,
        providerId: String,
        capability: VfxRenderFormatCapability,
        scope: CoroutineScope,
        onFinished: suspend (VfxRenderJobEntity) -> Unit = {}
    ): VfxRenderJobEntity {
        val jobId = "vfxjob-${UUID.randomUUID().toString().take(8)}"
        val initial = VfxRenderJobEntity(
            jobId = jobId,
            projectId = projectId,
            sceneNumber = sceneNumber,
            jobTitle = jobTitle.ifBlank { "Scene #$sceneNumber VFX Render (${capability.format})" },
            providerId = providerId,
            targetResolution = capability.resolution,
            targetFps = capability.fps,
            executionMode = if (providerId == "local-android-compositor" && capability.isLocallySupported) {
                "LOCAL_ANDROID_COMPOSITOR"
            } else {
                "CLOUD_RENDER_UNCONFIGURED"
            },
            progressPercent = 0,
            status = "QUEUED",
            outputFormat = capability.format
        )
        renderDao.upsert(initial)

        val runningJob = scope.launch(Dispatchers.IO) {
            try {
                // Verify honesty gate for cloud / unsupported formats
                if (providerId != "local-android-compositor" || capability.format == "CLOUD_RENDER") {
                    val cfg = database.providerConfigDao().getConfig(providerId)
                    val configured = cfg != null && cfg.isEnabled && cfg.endpointUrl.startsWith("https://", true)
                    if (!configured) {
                        val failed = initial.copy(
                            status = "FAILED",
                            progressPercent = 0,
                            errorMessage = "API Not Configured: '$providerId' (${capability.resolution} ${capability.format}) requires a verified external HTTPS backend worker.",
                            updatedAt = System.currentTimeMillis()
                        )
                        renderDao.upsert(failed)
                        onFinished(failed)
                        return@launch
                    }
                }

                renderDao.upsert(initial.copy(status = "PROCESSING", progressPercent = 15, updatedAt = System.currentTimeMillis()))
                ensureActive()

                val layers = layerDao.getForScene(projectId, sceneNumber)
                val timeline = database.vfxTimelineItemDao().getForScene(projectId, sceneNumber)
                val dims = capability.resolution.split("x").mapNotNull { it.toIntOrNull() }
                val w = dims.getOrNull(0) ?: 1280
                val h = dims.getOrNull(1) ?: 720
                val baseName = "vfx_render_s${sceneNumber}_${jobId.takeLast(6)}"

                val renderRes = if (capability.format == "MP4_AVC") {
                    localService.renderCompositeMp4IfSupported(
                        layers = layers,
                        timelineItems = timeline,
                        outputFileName = baseName,
                        width = w,
                        height = h,
                        fps = capability.fps,
                        durationMs = 1500L,
                        onProgress = { pct ->
                            renderDao.upsert(
                                initial.copy(status = "PROCESSING", progressPercent = pct, updatedAt = System.currentTimeMillis())
                            )
                        }
                    )
                } else {
                    renderDao.upsert(initial.copy(status = "PROCESSING", progressPercent = 65, updatedAt = System.currentTimeMillis()))
                    localService.renderCompositePng(
                        layers = layers,
                        timelineItems = timeline,
                        outputFileName = baseName,
                        timeMs = timeline.firstOrNull()?.let { it.startTimeMs + it.durationMs / 2 } ?: 1000L,
                        width = w,
                        height = h
                    )
                }

                ensureActive()

                val completed = renderRes.fold(
                    onSuccess = { outFile ->
                        database.assetCatalogDao().upsert(
                            AssetCatalogMetadataEntity(
                                assetId = "render-$jobId",
                                projectId = projectId,
                                userId = "local-studio-user",
                                assetCategory = "VFX_ASSET",
                                displayName = initial.jobTitle,
                                fileUri = outFile.absolutePath,
                                fileSizeBytes = outFile.length(),
                                versionNumber = 1,
                                versionHistorySummary = "Rendered ${capability.resolution} ${capability.format}"
                            )
                        )
                        initial.copy(
                            status = "COMPLETED",
                            progressPercent = 100,
                            outputFilePath = outFile.absolutePath,
                            fileSizeBytes = outFile.length(),
                            updatedAt = System.currentTimeMillis()
                        )
                    },
                    onFailure = { err ->
                        initial.copy(
                            status = "FAILED",
                            progressPercent = 40,
                            errorMessage = err.message ?: "Local VFX render failed.",
                            updatedAt = System.currentTimeMillis()
                        )
                    }
                )
                renderDao.upsert(completed)
                onFinished(completed)
            } catch (_: CancellationException) {
                val cancelled = initial.copy(
                    status = "CANCELLED",
                    errorMessage = "Cancelled by user.",
                    updatedAt = System.currentTimeMillis()
                )
                renderDao.upsert(cancelled)
                onFinished(cancelled)
            } finally {
                activeRenderCoroutines.remove(jobId)
            }
        }
        activeRenderCoroutines[jobId] = runningJob
        return initial
    }

    suspend fun cancelRenderJob(jobId: String): VfxRenderJobEntity? = withContext(Dispatchers.IO) {
        activeRenderCoroutines.remove(jobId)?.cancel()
        val existing = renderDao.getById(jobId) ?: return@withContext null
        val cancelled = existing.copy(
            status = "CANCELLED",
            errorMessage = "Cancelled cleanly from Render Queue.",
            updatedAt = System.currentTimeMillis()
        )
        renderDao.upsert(cancelled)
        cancelled
    }

    suspend fun retryRenderJob(
        jobId: String,
        scope: CoroutineScope,
        switchToLocalPngFallback: Boolean = false,
        onFinished: suspend (VfxRenderJobEntity) -> Unit = {}
    ): Result<VfxRenderJobEntity> {
        val old = renderDao.getById(jobId)
            ?: return Result.failure(IllegalArgumentException("Render job '$jobId' not found."))
        val cap = if (switchToLocalPngFallback) {
            localService.getSupportedCapabilities().first { it.format == "PNG_COMPOSITE" }
        } else {
            localService.getSupportedCapabilities().find {
                it.resolution == old.targetResolution && it.format == old.outputFormat
            } ?: localService.getSupportedCapabilities().first()
        }
        val retried = enqueueAndExecuteRenderJob(
            projectId = old.projectId,
            sceneNumber = old.sceneNumber,
            jobTitle = "${old.jobTitle} (Retry)",
            providerId = if (switchToLocalPngFallback) "local-android-compositor" else old.providerId,
            capability = cap,
            scope = scope,
            onFinished = onFinished
        )
        return Result.success(retried)
    }

    // ─── QUALITY CONTROL (8 CHECKS) ──────────────────────────────────────────

    suspend fun runQualityControlAudit(projectId: String, sceneNumber: Int): VfxQcReportEntity =
        withContext(Dispatchers.IO) {
            val layers = layerDao.getForScene(projectId, sceneNumber)
            val timeline = database.vfxTimelineItemDao().getForScene(projectId, sceneNumber)
            val recs = database.sceneVfxRecommendationDao().getForScene(projectId, sceneNumber)
            val jobs = renderDao.getForProject(projectId).filter { it.sceneNumber == sceneNumber }
            val audioClips = database.audioTimelineClipDao().getClipsForScene(projectId, sceneNumber)
            val videoClips = database.editorTimelineDao().getClipsForProject(projectId)
                .filter { it.sceneNumber == sceneNumber && it.trackType == EditorTrackType.MAIN_VIDEO }

            val previewFile = renderLiveCompositePreview(projectId, sceneNumber, timeline.firstOrNull()?.startTimeMs ?: 1000L).getOrNull()
            val firstOverlayFile = timeline.firstOrNull()?.filePath?.takeIf { it.isNotBlank() }?.let { File(it) }
            val pixelMetrics = localService.analyzeCompositedQualityPixels(previewFile, firstOverlayFile)

            val checks = mutableListOf<VfxQcCheckItem>()
            val warnings = mutableListOf<String>()
            val fixes = mutableListOf<String>()

            // 1. Missing effects check
            val missingFiles = timeline.count { it.filePath.isBlank() || !File(it.filePath).exists() }
            val unappliedApproved = recs.count { it.status == "APPROVED" && timeline.none { tl -> tl.effectCode == it.recommendedEffectCode } }
            val c1Pass = timeline.isNotEmpty() && missingFiles == 0 && unappliedApproved == 0
            checks += VfxQcCheckItem("MISSING_EFFECTS", "Missing Effects & Assets", c1Pass,
                if (c1Pass) "All ${timeline.size} timeline VFX files verified on disk." else "Timeline count=${timeline.size}, missing files=$missingFiles, unapplied approved recs=$unappliedApproved")
            if (!c1Pass) {
                warnings += "Missing or unapplied VFX assets in Scene #$sceneNumber."
                fixes += "Generate and attach at least one Special Effect or approve AI VFX Director cues."
            }

            // 2. Effect placement bounds
            val outOfBounds = layers.count { abs(it.offsetXNorm) > 0.9f || abs(it.offsetYNorm) > 0.9f } +
                timeline.count { it.endTimeMs <= it.startTimeMs }
            val c2Pass = outOfBounds == 0
            checks += VfxQcCheckItem("PLACEMENT", "Effect Placement & Bounds", c2Pass,
                if (c2Pass) "All ${layers.size} compositing layers inside safe frame coordinates." else "$outOfBounds layer/timeline placement anomalies.")
            if (!c2Pass) warnings += "VFX layer placed near or outside safe framing boundary."

            // 3. Flickering / micro-duration jumps
            val flickerRisk = timeline.count { it.durationMs < 250L }
            val c3Pass = flickerRisk == 0
            checks += VfxQcCheckItem("FLICKER", "Flickering & Micro-Cut Stability", c3Pass,
                if (c3Pass) "No sub-250ms flash/flicker intervals detected." else "$flickerRisk short <250ms cuts may strobe/flicker.")
            if (!c3Pass) warnings += "Short <250ms VFX bursts detected; extend duration or smooth keyframe ramp."

            // 4. Visible layer boundary check
            val c4Pass = !pixelMetrics.clippingBoundaryWarning
            checks += VfxQcCheckItem("BOUNDARIES", "Visible Layer Boundary & Matte", c4Pass,
                if (c4Pass) "Alpha edges blend smoothly into base plate." else "High-contrast matte edge gradient detected — enable Radial Vignette feather.")
            if (!c4Pass) fixes += "Enable Radial Vignette mask feather on hard-edged overlays."

            // 5. Color mismatch check
            val c5Pass = pixelMetrics.colorMismatchDelta < 95f
            checks += VfxQcCheckItem("COLOR_MATCH", "Scene Color Palette Match", c5Pass,
                "Base vs VFX warmth delta = ${pixelMetrics.colorMismatchDelta.toInt()} (threshold <95).")
            if (!c5Pass) {
                warnings += "Color temperature gap detected between overlay and scene composite."
                fixes += "Adjust Color Correction Temp/Saturation sliders inside Compositing Workspace."
            }

            // 6. Frame consistency / blank check
            val c6Pass = pixelMetrics.compositeExists && !pixelMetrics.blankFrameDetected
            checks += VfxQcCheckItem("FRAME_CONSISTENCY", "Composited Frame Integrity", c6Pass,
                if (c6Pass) "Composited preview ${pixelMetrics.width}x${pixelMetrics.height} mean luma=${pixelMetrics.meanLuma.toInt()}." else "Blank or unreadable composite frame.")

            // 7. Rendering errors check
            val failedJobs = jobs.filter { it.status == "FAILED" }
            val c7Pass = failedJobs.isEmpty()
            checks += VfxQcCheckItem("RENDER_ERRORS", "Render Pipeline Health", c7Pass,
                if (c7Pass) "Zero failed render jobs for Scene #$sceneNumber." else "${failedJobs.size} failed render job(s): ${failedJobs.first().errorMessage.take(60)}")
            if (!c7Pass) fixes += "Retry failed jobs using On-Device Canvas PNG/AVC or configure HTTPS Cloud Render."

            // 8. Audio-Video & VFX synchronization check
            val maxVfxEnd = timeline.maxOfOrNull { it.endTimeMs } ?: 0L
            val maxAudioEnd = audioClips.maxOfOrNull { it.startOffsetMs + it.durationMs } ?: 0L
            val maxVideoEnd = videoClips.maxOfOrNull { it.startOffsetMs + it.durationMs } ?: 0L
            val audioDesync = maxAudioEnd > 0L && maxVfxEnd > maxAudioEnd + 6000L
            val c8Pass = !audioDesync
            checks += VfxQcCheckItem("AV_VFX_SYNC", "Audio-Video-VFX Sync", c8Pass,
                "VFX end=${maxVfxEnd}ms | Audio end=${maxAudioEnd}ms | MainVideo=${maxVideoEnd}ms")
            if (!c8Pass) {
                warnings += "VFX timeline extends >6s past Phase 17 Audio cues."
                fixes += "Trim VFX timeline duration or add trailing ambient audio in Music & Sound Studio."
            }

            val passedCount = checks.count { it.passed }
            val overallStatus = when {
                !c6Pass || failedJobs.isNotEmpty() && jobs.none { it.status == "COMPLETED" } -> "BLOCKED"
                passedCount == checks.size -> "READY"
                else -> "WARNING"
            }

            val checksJson = JSONArray().apply {
                checks.forEach { c ->
                    put(JSONObject().apply {
                        put("code", c.code); put("title", c.title); put("passed", c.passed); put("detail", c.detail)
                    })
                }
            }.toString()

            val report = VfxQcReportEntity(
                projectId = projectId,
                sceneNumber = sceneNumber,
                overallStatus = overallStatus,
                checksJson = checksJson,
                warningsJson = JSONArray(warnings).toString(),
                recommendationsJson = JSONArray(fixes).toString(),
                summary = "Scene #$sceneNumber VFX QC: $overallStatus ($passedCount/${checks.size} checks passed)"
            )
            qcDao.upsert(report)
            report
        }

    // ─── SNAPSHOT BUILDER ────────────────────────────────────────────────────

    suspend fun loadControlRoomSnapshot(
        projectId: String,
        selectedSceneNumber: Int,
        activeSection: VfxWorkspaceSection = VfxWorkspaceSection.VFX_STUDIO,
        effectCategory: VfxEffectCategory = VfxEffectCategory.ENVIRONMENT,
        libraryFilter: VfxLibraryCategory = VfxLibraryCategory.ALL,
        searchQuery: String = "",
        paidApproved: Boolean = false,
        previewTimeMs: Long = 1200L
    ): VfxControlRoomSnapshot = withContext(Dispatchers.IO) {
        val project = database.movieProjectDao().getProjectById(projectId)
        val scenes = database.screenplayDao().getScenesDirect(projectId).map { it.sceneNumber }.distinct().sorted()
            .ifEmpty { listOf(1) }
        val activeScene = if (selectedSceneNumber in scenes) selectedSceneNumber else scenes.first()

        val assets = database.vfxAssetDao().getForProject(projectId)
        val cgiAssets = database.cgi3dAssetDao().getForProject(projectId)
        val layers = layerDao.getForScene(projectId, activeScene)
        val timelineItems = database.vfxTimelineItemDao().getForScene(projectId, activeScene)
        val versions = database.vfxTimelineVersionDao().getForScene(projectId, activeScene)
        val recommendations = database.sceneVfxRecommendationDao().getForScene(projectId, activeScene)
        val renderJobs = renderDao.getForProject(projectId)
        val qcReport = qcDao.getLatestForScene(projectId, activeScene)
        val providers = refreshAndGetProviders()
        val consistency = directorEngine.auditCharacterAndEnvironmentConsistency(projectId, activeScene)
        val previewPath = if (layers.isNotEmpty() || timelineItems.isNotEmpty()) {
            renderLiveCompositePreview(projectId, activeScene, previewTimeMs).getOrNull()?.absolutePath
        } else null

        val activeVersions = versions.filter { !it.isUndone }
        val undoneVersions = versions.filter { it.isUndone }

        VfxControlRoomSnapshot(
            projectId = projectId,
            projectTitle = project?.title ?: "Untitled Cinema Project",
            selectedSceneNumber = activeScene,
            availableScenes = scenes,
            paidGenerationApproved = paidApproved,
            activeSection = activeSection,
            selectedEffectCategory = effectCategory,
            libraryFilterCategory = libraryFilter,
            librarySearchQuery = searchQuery,
            vfxAssets = assets,
            cgiAssets = cgiAssets,
            compositeLayers = layers,
            timelineItems = timelineItems,
            timelineVersions = versions,
            canUndoTimeline = activeVersions.size >= 2,
            canRedoTimeline = undoneVersions.isNotEmpty(),
            sceneRecommendations = recommendations,
            renderJobs = renderJobs,
            latestQcReport = qcReport,
            providers = providers,
            consistencyAudit = consistency,
            supportedRenderCapabilities = localService.getSupportedCapabilities(),
            compositorPreviewPath = previewPath,
            motionTrackingSupported = isBackendToolConfigured("ffmpeg-compositor"),
            rotoscopingSupported = isBackendToolConfigured("cloud-render-farm"),
            previewTimeMs = previewTimeMs
        )
    }

    private suspend fun isBackendToolConfigured(providerId: String): Boolean {
        val cfgDao = database.providerConfigDao()
        val cfg = cfgDao.getConfig(providerId) ?: return false
        return cfg.isEnabled && cfg.endpointUrl.startsWith("https://", true) &&
            com.example.util.ProviderSecretVault.hasConfiguredSecret(context, cfgDao, providerId, cfg)
    }

    private fun buildCloudProvider(
        id: String,
        name: String,
        type: String,
        caps: String,
        configs: Map<String, ProviderConfigEntity>,
        existing: Map<String, VfxProviderStatusEntity>
    ): VfxProviderStatusEntity {
        val cfg = configs[id]
        val hasHttps = cfg != null && cfg.isEnabled && cfg.endpointUrl.startsWith("https://", true)
        val prev = existing[id]
        return VfxProviderStatusEntity(
            providerId = id,
            displayName = name,
            providerType = type,
            capabilitiesJson = caps,
            status = if (hasHttps) (prev?.status ?: "CONNECTED") else "NOT_CONFIGURED",
            configDetail = if (hasHttps) cfg!!.endpointUrl else "API Not Configured — Backend HTTPS endpoint required.",
            lastTestedAt = prev?.lastTestedAt,
            lastTestResult = prev?.lastTestResult ?: if (hasHttps) "HTTPS Proxy configured; tap Test." else "Not Configured",
            requiresBackendCredentials = true
        )
    }

    private suspend fun logProviderSecurityAudit(providerId: String, outcome: String, detail: String) {
        database.securityAuditLogDao().insert(
            SecurityAuditLogEntity(
                logId = "audit-vfx-${UUID.randomUUID().toString().take(8)}",
                userId = "local-studio-user",
                actorRole = "DIRECTOR",
                action = "VFX_PROVIDER_TEST:$providerId",
                targetResource = providerId,
                sanitizedDetail = detail.take(180),
                outcome = outcome
            )
        )
    }
}
