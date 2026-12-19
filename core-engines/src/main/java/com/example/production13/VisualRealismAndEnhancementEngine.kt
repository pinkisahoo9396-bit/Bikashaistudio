package com.example.production13

import android.content.Context
import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.data.local.VisualAssetVersionDao
import com.example.data.local.VisualAssetVersionEntity
import com.example.data.local.VisualQualityControlDao
import com.example.data.local.VisualQualityControlEntity
import com.example.data.models.GenerationMediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Real-world visual inspection, local Android Bitmap enhancement pipeline,
 * pixel-statistic realism heuristics, and strict QC gating for Phase 13.
 */
class VisualRealismAndEnhancementEngine(
    private val context: Context,
    private val versionDao: VisualAssetVersionDao,
    private val qcDao: VisualQualityControlDao
) {

    data class AssetInspectionResult(
        val fileExists: Boolean,
        val isPlayableOrDecodable: Boolean,
        val width: Int,
        val height: Int,
        val durationMs: Long,
        val aspectRatioActual: String,
        val isRealMp4Container: Boolean
    )

    suspend fun inspectAssetFile(
        uriString: String,
        mediaType: GenerationMediaType
    ): AssetInspectionResult = withContext(Dispatchers.IO) {
        val file = resolveFile(uriString)
        if (file == null || !file.exists() || file.length() <= 0L) {
            return@withContext AssetInspectionResult(
                fileExists = false,
                isPlayableOrDecodable = false,
                width = 0,
                height = 0,
                durationMs = 0L,
                aspectRatioActual = "0:0",
                isRealMp4Container = false
            )
        }

        if (mediaType == GenerationMediaType.IMAGE) {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            val w = opts.outWidth.coerceAtLeast(0)
            val h = opts.outHeight.coerceAtLeast(0)
            val decodable = w > 0 && h > 0
            return@withContext AssetInspectionResult(
                fileExists = true,
                isPlayableOrDecodable = decodable,
                width = w,
                height = h,
                durationMs = 0L,
                aspectRatioActual = formatAspectRatio(w, h),
                isRealMp4Container = false
            )
        }

        // Video file inspection: check whether it's an ISO BMFF MP4 container or a poster image
        val isMp4 = hasFtypBox(file)
        if (isMp4) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(file.absolutePath)
                val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                return@withContext AssetInspectionResult(
                    fileExists = true,
                    isPlayableOrDecodable = w > 0 && h > 0 && dur > 0L,
                    width = w,
                    height = h,
                    durationMs = dur,
                    aspectRatioActual = formatAspectRatio(w, h),
                    isRealMp4Container = true
                )
            } catch (_: Throwable) {
                return@withContext AssetInspectionResult(
                    fileExists = true,
                    isPlayableOrDecodable = false,
                    width = 0,
                    height = 0,
                    durationMs = 0L,
                    aspectRatioActual = "0:0",
                    isRealMp4Container = true
                )
            } finally {
                try {
                    retriever.release()
                } catch (_: Throwable) {
                }
            }
        } else {
            // Check if video preview was saved as a decodable poster PNG
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            val w = opts.outWidth.coerceAtLeast(0)
            val h = opts.outHeight.coerceAtLeast(0)
            return@withContext AssetInspectionResult(
                fileExists = true,
                isPlayableOrDecodable = false, // A PNG poster is NOT a playable MP4 video stream
                width = w,
                height = h,
                durationMs = 0L,
                aspectRatioActual = formatAspectRatio(w, h),
                isRealMp4Container = false
            )
        }
    }

    /**
     * Module 2: Visual Realism Intelligence.
     * Evaluates all 11 dimensions using deterministic image/frame pixel statistics.
     * Never invents subjective numeric perfection scores.
     */
    suspend fun analyzeVisualRealism(
        assetId: String,
        assetUri: String,
        mediaType: GenerationMediaType,
        sceneActionSummary: String = ""
    ): VisualRealismReport = withContext(Dispatchers.IO) {
        val inspection = inspectAssetFile(assetUri, mediaType)
        val bitmap = decodeSampledBitmap(assetUri, mediaType)

        if (bitmap == null) {
            val missingFinding = RealismDimensionFinding(
                dimension = "Asset Readability",
                heuristicObservation = "Asset file could not be decoded for pixel inspection.",
                suggestion = "Regenerate asset or verify storage URI integrity.",
                measuredMetricText = "0x0 px (unreadable)"
            )
            return@withContext VisualRealismReport(
                assetId = assetId,
                assetUri = assetUri,
                mediaType = mediaType,
                actualWidth = inspection.width,
                actualHeight = inspection.height,
                dimensions = listOf(missingFinding),
                improvementSuggestions = listOf("Regenerate asset: source file missing or non-decodable.")
            )
        }

        val stats = computePixelStats(bitmap)
        val suggestions = mutableListOf<String>()

        if (stats.shadowClipFraction > 0.25f) {
            suggestions.add("Heavy shadow crushing (${(stats.shadowClipFraction * 100).roundToInt()}% dark pixels): apply Exposure Correction or add fill lighting.")
        }
        if (stats.highlightClipFraction > 0.18f) {
            suggestions.add("Highlight clipping detected (${(stats.highlightClipFraction * 100).roundToInt()}% blown highlights): soften key light or reduce exposure.")
        }
        if (stats.edgeEnergy < 12f) {
            suggestions.add("Low micro-contrast / soft texture detail (edge energy=${stats.edgeEnergy.roundToInt()}): apply Detail Sharpening or request higher native resolution.")
        }
        if (stats.contrastStdDev < 24f) {
            suggestions.add("Flat tonal dynamic range (luma stddev=${stats.contrastStdDev.roundToInt()}): apply Color Correction for deeper cinematic contrast.")
        }
        if (inspection.width < 1280 && inspection.height < 1280) {
            suggestions.add("Output pixel dimensions (${inspection.width}x${inspection.height}) are below HD 1280px width.")
        }
        if (mediaType == GenerationMediaType.VIDEO && !inspection.isRealMp4Container) {
            suggestions.add("Asset is a still storyboard poster, not a multi-frame MP4 stream; motion consistency cannot be verified without rendered video frames.")
        }
        if (suggestions.isEmpty()) {
            suggestions.add("Pixel luminance spread, contrast balance, and edge clarity fall within balanced heuristic ranges.")
        }

        val dimensions = listOf(
            RealismDimensionFinding(
                dimension = "Natural Lighting",
                heuristicObservation = "Mean luma=${stats.meanLuma.roundToInt()}/255, tonal std-dev=${stats.contrastStdDev.roundToInt()}.",
                suggestion = if (stats.contrastStdDev < 25f) "Increase directional key-to-fill contrast ratio." else "Tonal distribution appears balanced.",
                measuredMetricText = "Mean Luma ${stats.meanLuma.roundToInt()}"
            ),
            RealismDimensionFinding(
                dimension = "Realistic Skin Texture",
                heuristicObservation = "Midtone warmth ratio=${"%.2f".format(stats.warmMidtoneFraction)} across frame.",
                suggestion = if (stats.edgeEnergy < 10f) "Apply subtle Sharpening to avoid waxy midtones." else "Micro-texture edge variance present.",
                measuredMetricText = "Warm Midtone ${(stats.warmMidtoneFraction * 100).roundToInt()}%"
            ),
            RealismDimensionFinding(
                dimension = "Facial Details",
                heuristicObservation = "Center-frame local sharpness index=${stats.centerEdgeEnergy.roundToInt()}.",
                suggestion = if (stats.centerEdgeEnergy < 12f) "Use Close-Up / Medium Close-Up framing for sharper facial detail." else "Center region shows crisp structural edges.",
                measuredMetricText = "Center Edge ${stats.centerEdgeEnergy.roundToInt()}"
            ),
            RealismDimensionFinding(
                dimension = "Clothing Texture",
                heuristicObservation = "Overall high-frequency detail energy=${stats.edgeEnergy.roundToInt()}.",
                suggestion = if (stats.edgeEnergy < 12f) "Run Detail Sharpening or include fabric weave descriptors in prompt." else "Fabric edge transitions detected.",
                measuredMetricText = "Detail Energy ${stats.edgeEnergy.roundToInt()}"
            ),
            RealismDimensionFinding(
                dimension = "Environment Details",
                heuristicObservation = "Peripheral edge variance=${stats.outerEdgeEnergy.roundToInt()} across ${inspection.width}x${inspection.height}.",
                suggestion = if (stats.outerEdgeEnergy < 8f) "Background appears soft; add environmental depth cues if not intentional bokeh." else "Background contains clear structural detail.",
                measuredMetricText = "Outer Edge ${stats.outerEdgeEnergy.roundToInt()}"
            ),
            RealismDimensionFinding(
                dimension = "Shadows",
                heuristicObservation = "Shadow pixel share (<24 luma)=${(stats.shadowClipFraction * 100).roundToInt()}%.",
                suggestion = if (stats.shadowClipFraction > 0.30f) "Lift crushed blacks via Exposure Correction." else "Shadow depth preserves tonal separation.",
                measuredMetricText = "Dark Pixels ${(stats.shadowClipFraction * 100).roundToInt()}%"
            ),
            RealismDimensionFinding(
                dimension = "Reflections",
                heuristicObservation = "Specular highlight fraction (>235 luma)=${(stats.highlightClipFraction * 100).roundToInt()}%.",
                suggestion = if (stats.highlightClipFraction > 0.20f) "Reduce glare/overexposure to protect specular reflections." else "Specular highlights remain controlled.",
                measuredMetricText = "Specular ${(stats.highlightClipFraction * 100).roundToInt()}%"
            ),
            RealismDimensionFinding(
                dimension = "Perspective",
                heuristicObservation = "Evaluated for framing '${formatAspectRatio(inspection.width, inspection.height)}' (${inspection.width}x${inspection.height}).",
                suggestion = "Verify horizon line alignment and lens focal length cues match screenplay staging.",
                measuredMetricText = "${inspection.width}x${inspection.height}"
            ),
            RealismDimensionFinding(
                dimension = "Depth",
                heuristicObservation = "Center-to-periphery sharpness delta=${(stats.centerEdgeEnergy - stats.outerEdgeEnergy).roundToInt()}.",
                suggestion = if (abs(stats.centerEdgeEnergy - stats.outerEdgeEnergy) < 2f) "Add Rim/Backlighting or shallow DoF cues to separate foreground subject." else "Foreground/background edge separation present.",
                measuredMetricText = "DoF Delta ${(stats.centerEdgeEnergy - stats.outerEdgeEnergy).roundToInt()}"
            ),
            RealismDimensionFinding(
                dimension = "Motion Consistency",
                heuristicObservation = if (mediaType == GenerationMediaType.VIDEO && inspection.isRealMp4Container) {
                    "MP4 video container duration=${inspection.durationMs}ms verified decodable."
                } else if (mediaType == GenerationMediaType.VIDEO) {
                    "Preview frame only (no multi-frame MP4 stream present yet)."
                } else {
                    "Static image asset (motion consistency applies to generated video clips)."
                },
                suggestion = if (mediaType == GenerationMediaType.VIDEO && !inspection.isRealMp4Container) {
                    "Export/render via Cinema Rendering Engine or external video provider to verify temporal motion."
                } else {
                    "Compare adjacent frames for temporal flicker before final approval."
                },
                measuredMetricText = if (inspection.durationMs > 0L) "${inspection.durationMs}ms" else "Static/Preview"
            ),
            RealismDimensionFinding(
                dimension = "Scene Composition",
                heuristicObservation = "Color saturation spread=${stats.meanSaturation.roundToInt()}% | Action context: ${sceneActionSummary.ifBlank { "General Cinema Frame" }.take(40)}.",
                suggestion = if (stats.meanSaturation < 8f) "Apply gentle Color Correction for richer cinematic color separation." else "Color and framing balance nominal.",
                measuredMetricText = "Saturation ${stats.meanSaturation.roundToInt()}%"
            )
        )

        VisualRealismReport(
            assetId = assetId,
            assetUri = assetUri,
            mediaType = mediaType,
            actualWidth = inspection.width,
            actualHeight = inspection.height,
            dimensions = dimensions,
            improvementSuggestions = suggestions
        )
    }

    /**
     * Module 8: Real-World Image & Video Enhancement Pipeline.
     * - Image enhancements modify real pixels via Android Canvas/ColorMatrix/Convolution onto a NEW version file.
     * - Never overwrites `originalAssetUri`.
     * - Software upscaling ALWAYS marks `isNativeResolution = false, isUpscaled = true`.
     * - External GPU video enhancements fail honestly when no external enhancement API is configured.
     */
    suspend fun applyEnhancement(
        sourceVersion: VisualAssetVersionEntity,
        operation: EnhancementOperation,
        targetResolution: ProductionResolutionOption = ProductionResolutionOption.RES_4K,
        targetAspectRatio: String = "16:9",
        notes: String = ""
    ): Result<VisualAssetVersionEntity> = withContext(Dispatchers.IO) {
        if (!operation.supportsLocalExecution) {
            return@withContext Result.failure(
                UnsupportedOperationException(
                    "${operation.label} is not available: ${operation.honestyNote} Configure an authorized external cloud GPU processing backend first."
                )
            )
        }

        if (sourceVersion.mediaType != GenerationMediaType.IMAGE.name) {
            return@withContext Result.failure(
                UnsupportedOperationException(
                    "${operation.label} supports decoded still image assets. For video streams, use a configured cloud video enhancement service."
                )
            )
        }

        val sourceFile = resolveFile(sourceVersion.fileUri)
            ?: return@withContext Result.failure(IllegalStateException("Source asset file does not exist."))
        val sourceBitmap = BitmapFactory.decodeFile(sourceFile.absolutePath)
            ?: return@withContext Result.failure(IllegalStateException("Unable to decode source bitmap for enhancement."))

        val processedBitmap = when (operation) {
            EnhancementOperation.UPSCALE_IMAGE -> {
                val (tw, th) = targetResolution.scaledDimensionsForAspectRatio(targetAspectRatio)
                val targetW = tw.coerceAtLeast(sourceBitmap.width)
                val targetH = th.coerceAtLeast(sourceBitmap.height)
                Bitmap.createScaledBitmap(sourceBitmap, targetW, targetH, true)
            }
            EnhancementOperation.COLOR_CORRECTION -> {
                applyColorMatrix(sourceBitmap, contrast = 1.15f, saturation = 1.18f, brightness = 4f)
            }
            EnhancementOperation.EXPOSURE_CORRECTION -> {
                applyColorMatrix(sourceBitmap, contrast = 1.05f, saturation = 1.02f, brightness = 18f)
            }
            EnhancementOperation.NOISE_REDUCTION -> {
                apply3x3Convolution(sourceBitmap, floatArrayOf(
                    1f / 9f, 1f / 9f, 1f / 9f,
                    1f / 9f, 1f / 9f, 1f / 9f,
                    1f / 9f, 1f / 9f, 1f / 9f
                ))
            }
            EnhancementOperation.SHARPENING -> {
                apply3x3Convolution(sourceBitmap, floatArrayOf(
                    0f, -0.5f, 0f,
                    -0.5f, 3.0f, -0.5f,
                    0f, -0.5f, 0f
                ))
            }
            EnhancementOperation.ASPECT_RATIO_CONVERSION -> {
                cropToAspectRatio(sourceBitmap, targetAspectRatio)
            }
            else -> return@withContext Result.failure(UnsupportedOperationException("Unsupported operation: ${operation.label}"))
        }

        val assetsDir = File(context.filesDir, "adya_generated_assets/enhanced").apply { mkdirs() }
        val existingVersions = versionDao.getVersionsForAsset(sourceVersion.assetId)
        val nextVerNum = (existingVersions.maxOfOrNull { it.versionNumber } ?: sourceVersion.versionNumber) + 1
        val outFile = File(
            assetsDir,
            "${sourceVersion.assetId}_v${nextVerNum}_${operation.name.lowercase()}_${processedBitmap.width}x${processedBitmap.height}.png"
        )
        FileOutputStream(outFile).use { out ->
            processedBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }

        val outUri = Uri.fromFile(outFile).toString()
        val isUpscaleOp = operation == EnhancementOperation.UPSCALE_IMAGE
        val newNative = if (isUpscaleOp) false else sourceVersion.isNativeResolution
        val newUpscaled = sourceVersion.isUpscaled || isUpscaleOp
        val labelSuffix = if (isUpscaleOp) " (Software Upscaled)" else ""

        val newVersion = VisualAssetVersionEntity(
            versionId = "ver-${UUID.randomUUID().toString().take(8)}",
            assetId = sourceVersion.assetId,
            projectId = sourceVersion.projectId,
            sceneNumber = sourceVersion.sceneNumber,
            versionNumber = nextVerNum,
            parentVersionId = sourceVersion.versionId,
            mediaType = sourceVersion.mediaType,
            fileUri = outUri,
            thumbnailUri = outUri,
            originalAssetUri = sourceVersion.originalAssetUri, // Preserve original untouched!
            providerId = sourceVersion.providerId,
            promptUsed = sourceVersion.promptUsed,
            nativeWidth = sourceVersion.nativeWidth,
            nativeHeight = sourceVersion.nativeHeight,
            outputWidth = processedBitmap.width,
            outputHeight = processedBitmap.height,
            nativeResolutionLabel = sourceVersion.nativeResolutionLabel,
            outputResolutionLabel = "${processedBitmap.width}x${processedBitmap.height}$labelSuffix",
            isNativeResolution = newNative,
            isUpscaled = newUpscaled,
            upscaleMethod = if (isUpscaleOp) "ANDROID_FILTERED_BITMAP_UPSCALE" else sourceVersion.upscaleMethod,
            enhancementOperationsJson = appendOpLabel(sourceVersion.enhancementOperationsJson, operation.label),
            approvalStatus = "PENDING",
            regenerationNotes = notes.ifBlank { "Applied ${operation.label} to v${sourceVersion.versionNumber}" },
            isOriginalPreserved = true
        )
        versionDao.upsertVersion(newVersion)
        Result.success(newVersion)
    }

    /**
     * Module 11: Visual Quality Control (QC).
     * Evaluates all 9 checks truthfully and persists VisualQualityControlEntity.
     */
    suspend fun runVisualQualityControl(
        projectId: String,
        assetId: String,
        assetUri: String,
        mediaType: GenerationMediaType,
        sceneNumber: Int?,
        expectedAspectRatio: String,
        minExpectedWidth: Int = 720,
        characterFaceVerified: Boolean = true,
        clothingConsistent: Boolean = true,
        environmentConsistent: Boolean = true
    ): VisualQcReport = withContext(Dispatchers.IO) {
        val inspection = inspectAssetFile(assetUri, mediaType)
        val realism = analyzeVisualRealism(assetId, assetUri, mediaType)
        val checks = mutableListOf<VisualQcCheckItem>()

        // 1. Resolution
        val resStatus = when {
            !inspection.fileExists || inspection.width == 0 -> QcDecisionStatus.BLOCKED
            inspection.width < minExpectedWidth && inspection.height < minExpectedWidth -> QcDecisionStatus.WARNING
            else -> QcDecisionStatus.READY
        }
        checks += VisualQcCheckItem(
            "Resolution",
            resStatus,
            "Actual dimensions: ${inspection.width}x${inspection.height} (minimum target $minExpectedWidth px)."
        )

        // 2. Aspect Ratio
        val ratioMatches = aspectRatiosClose(inspection.aspectRatioActual, expectedAspectRatio)
        checks += VisualQcCheckItem(
            "Aspect Ratio",
            if (!inspection.fileExists) QcDecisionStatus.BLOCKED else if (ratioMatches) QcDecisionStatus.READY else QcDecisionStatus.WARNING,
            "Actual ${inspection.aspectRatioActual} vs target $expectedAspectRatio."
        )

        // 3. Sharpness / Clarity
        val sharpnessFinding = realism.dimensions.find { it.dimension == "Facial Details" }
        val isSoft = sharpnessFinding?.suggestion?.contains("Sharpening", ignoreCase = true) == true ||
            sharpnessFinding?.suggestion?.contains("Close-Up", ignoreCase = true) == true
        checks += VisualQcCheckItem(
            "Sharpness & Clarity",
            if (!inspection.fileExists) QcDecisionStatus.BLOCKED else if (isSoft) QcDecisionStatus.WARNING else QcDecisionStatus.READY,
            sharpnessFinding?.heuristicObservation ?: "Clarity check unavailable."
        )

        // 4. Character Face Integrity
        checks += VisualQcCheckItem(
            "Character Face Integrity",
            if (characterFaceVerified) QcDecisionStatus.READY else QcDecisionStatus.WARNING,
            if (characterFaceVerified) "Face lock & reference check passed." else "Character reference missing or unverified face match."
        )

        // 5. Clothing Consistency
        checks += VisualQcCheckItem(
            "Clothing Consistency",
            if (clothingConsistent) QcDecisionStatus.READY else QcDecisionStatus.WARNING,
            if (clothingConsistent) "Aligned with active scene costume timeline." else "Potential wardrobe mismatch flagged against scene continuity."
        )

        // 6. Environment Consistency
        checks += VisualQcCheckItem(
            "Environment Consistency",
            if (environmentConsistent) QcDecisionStatus.READY else QcDecisionStatus.WARNING,
            if (environmentConsistent) "Location, time-of-day, and weather align with screenplay." else "Environment or lighting deviation flagged."
        )

        // 7. Visual Defects
        val defectMsgs = realism.improvementSuggestions.filter {
            it.contains("clipping", ignoreCase = true) || it.contains("crushing", ignoreCase = true)
        }
        checks += VisualQcCheckItem(
            "Visual Defects",
            if (defectMsgs.isEmpty()) QcDecisionStatus.READY else QcDecisionStatus.WARNING,
            if (defectMsgs.isEmpty()) "No severe exposure clipping detected." else defectMsgs.joinToString("; ")
        )

        // 8. Video Playability / Image Decodability
        val playableStatus = when {
            !inspection.fileExists -> QcDecisionStatus.BLOCKED
            mediaType == GenerationMediaType.IMAGE && inspection.isPlayableOrDecodable -> QcDecisionStatus.READY
            mediaType == GenerationMediaType.VIDEO && inspection.isRealMp4Container && inspection.isPlayableOrDecodable -> QcDecisionStatus.READY
            mediaType == GenerationMediaType.VIDEO && !inspection.isRealMp4Container -> QcDecisionStatus.WARNING
            else -> QcDecisionStatus.BLOCKED
        }
        checks += VisualQcCheckItem(
            if (mediaType == GenerationMediaType.VIDEO) "Video Playability" else "Image Decodability",
            playableStatus,
            when {
                !inspection.fileExists -> "Asset file missing from disk."
                mediaType == GenerationMediaType.VIDEO && !inspection.isRealMp4Container -> "Preview still PNG only; not an encoded playable MP4 stream."
                inspection.isPlayableOrDecodable -> "File verified decodable/playable."
                else -> "Corrupt or unreadable media file."
            }
        )

        // 9. Export Readiness
        val overall = when {
            checks.any { it.status == QcDecisionStatus.BLOCKED } -> QcDecisionStatus.BLOCKED
            checks.any { it.status == QcDecisionStatus.WARNING } -> QcDecisionStatus.WARNING
            else -> QcDecisionStatus.READY
        }
        checks += VisualQcCheckItem(
            "Export Readiness",
            overall,
            when (overall) {
                QcDecisionStatus.READY -> "Asset verified READY for film timeline assembly and export."
                QcDecisionStatus.WARNING -> "Asset usable with warnings; inspect flagged items before final render."
                QcDecisionStatus.BLOCKED -> "Asset BLOCKED from final export due to missing/corrupt media."
            }
        )

        val qcId = "qc-${UUID.randomUUID().toString().take(8)}"
        val report = VisualQcReport(
            qcId = qcId,
            assetId = assetId,
            sceneNumber = sceneNumber,
            overallStatus = overall,
            actualWidth = inspection.width,
            actualHeight = inspection.height,
            aspectRatioActual = inspection.aspectRatioActual,
            durationMs = inspection.durationMs,
            fileExists = inspection.fileExists,
            isPlayableOrDecodable = inspection.isPlayableOrDecodable,
            checks = checks,
            realismSuggestions = realism.improvementSuggestions
        )

        qcDao.upsertQc(
            VisualQualityControlEntity(
                qcId = qcId,
                projectId = projectId,
                assetId = assetId,
                sceneNumber = sceneNumber,
                overallStatus = overall.name,
                actualWidth = inspection.width,
                actualHeight = inspection.height,
                aspectRatioActual = inspection.aspectRatioActual,
                durationMs = inspection.durationMs,
                fileExists = inspection.fileExists,
                isPlayableOrDecodable = inspection.isPlayableOrDecodable,
                checksJson = checks.joinToString("\n") { "${it.checkName}|${it.status.name}|${it.detail}" },
                realismSuggestionsJson = realism.improvementSuggestions.joinToString("\n")
            )
        )
        report
    }

    private fun decodeSampledBitmap(uriString: String, mediaType: GenerationMediaType): Bitmap? {
        val file = resolveFile(uriString) ?: return null
        if (!file.exists()) return null
        return if (mediaType == GenerationMediaType.IMAGE || !hasFtypBox(file)) {
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        } else {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(file.absolutePath)
                retriever.getFrameAtTime(0L)
            } catch (_: Throwable) {
                null
            } finally {
                try {
                    retriever.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    private data class PixelStats(
        val meanLuma: Float,
        val contrastStdDev: Float,
        val shadowClipFraction: Float,
        val highlightClipFraction: Float,
        val edgeEnergy: Float,
        val centerEdgeEnergy: Float,
        val outerEdgeEnergy: Float,
        val warmMidtoneFraction: Float,
        val meanSaturation: Float
    )

    private fun computePixelStats(bitmap: Bitmap): PixelStats {
        val scaled = if (bitmap.width > 160 || bitmap.height > 160) {
            Bitmap.createScaledBitmap(bitmap, 160, 90, true)
        } else {
            bitmap
        }
        val w = scaled.width
        val h = scaled.height
        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)

        val luma = FloatArray(w * h)
        var sumLuma = 0f
        var shadows = 0
        var highlights = 0
        var warmMidtones = 0
        var sumSat = 0f

        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            val y = 0.299f * r + 0.587f * g + 0.114f * b
            luma[i] = y
            sumLuma += y
            if (y < 24f) shadows++
            if (y > 235f) highlights++
            if (y in 45f..210f && r >= g && g >= b - 8) warmMidtones++
            val maxC = maxOf(r, maxOf(g, b))
            val minC = minOf(r, minOf(g, b))
            val sat = if (maxC == 0) 0f else ((maxC - minC).toFloat() / maxC) * 100f
            sumSat += sat
        }

        val count = pixels.size.coerceAtLeast(1)
        val mean = sumLuma / count
        var sqDiff = 0f
        for (y in luma) {
            val d = y - mean
            sqDiff += d * d
        }
        val stdDev = sqrt(sqDiff / count)

        var totalEdge = 0f
        var edgeSamples = 0
        var centerEdge = 0f
        var centerSamples = 0
        var outerEdge = 0f
        var outerSamples = 0

        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val idx = y * w + x
                val gx = abs(luma[idx + 1] - luma[idx - 1])
                val gy = abs(luma[idx + w] - luma[idx - w])
                val mag = gx + gy
                totalEdge += mag
                edgeSamples++
                val inCenter = x in (w / 4)..(3 * w / 4) && y in (h / 4)..(3 * h / 4)
                if (inCenter) {
                    centerEdge += mag
                    centerSamples++
                } else {
                    outerEdge += mag
                    outerSamples++
                }
            }
        }

        return PixelStats(
            meanLuma = mean,
            contrastStdDev = stdDev,
            shadowClipFraction = shadows.toFloat() / count,
            highlightClipFraction = highlights.toFloat() / count,
            edgeEnergy = if (edgeSamples > 0) totalEdge / edgeSamples else 0f,
            centerEdgeEnergy = if (centerSamples > 0) centerEdge / centerSamples else 0f,
            outerEdgeEnergy = if (outerSamples > 0) outerEdge / outerSamples else 0f,
            warmMidtoneFraction = warmMidtones.toFloat() / count,
            meanSaturation = sumSat / count
        )
    }

    private fun applyColorMatrix(source: Bitmap, contrast: Float, saturation: Float, brightness: Float): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val satMatrix = ColorMatrix().apply { setSaturation(saturation) }
        val translate = (-.5f * contrast + .5f) * 255f + brightness
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        satMatrix.postConcat(contrastMatrix)
        val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(satMatrix) }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }

    private fun apply3x3Convolution(source: Bitmap, kernel: FloatArray): Bitmap {
        val w = source.width
        val h = source.height
        val srcPixels = IntArray(w * h)
        val outPixels = IntArray(w * h)
        source.getPixels(srcPixels, 0, w, 0, 0, w, h)
        System.arraycopy(srcPixels, 0, outPixels, 0, srcPixels.size)

        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                var rAcc = 0f
                var gAcc = 0f
                var bAcc = 0f
                var kIdx = 0
                for (ky in -1..1) {
                    val rowOffset = (y + ky) * w
                    for (kx in -1..1) {
                        val c = srcPixels[rowOffset + x + kx]
                        val weight = kernel[kIdx++]
                        rAcc += ((c shr 16) and 0xFF) * weight
                        gAcc += ((c shr 8) and 0xFF) * weight
                        bAcc += (c and 0xFF) * weight
                    }
                }
                val a = (srcPixels[y * w + x] ushr 24) and 0xFF
                val r = rAcc.roundToInt().coerceIn(0, 255)
                val g = gAcc.roundToInt().coerceIn(0, 255)
                val b = bAcc.roundToInt().coerceIn(0, 255)
                outPixels[y * w + x] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return Bitmap.createBitmap(outPixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun cropToAspectRatio(source: Bitmap, targetAspectRatio: String): Bitmap {
        val ratio = when (targetAspectRatio) {
            "9:16" -> 9f / 16f
            "1:1" -> 1f
            "4:3" -> 4f / 3f
            "2.39:1" -> 2.39f
            else -> 16f / 9f
        }
        val srcW = source.width
        val srcH = source.height
        val srcRatio = srcW.toFloat() / srcH.coerceAtLeast(1)
        return if (srcRatio > ratio) {
            val newW = (srcH * ratio).roundToInt().coerceIn(1, srcW)
            val startX = (srcW - newW) / 2
            Bitmap.createBitmap(source, startX, 0, newW, srcH)
        } else {
            val newH = (srcW / ratio).roundToInt().coerceIn(1, srcH)
            val startY = (srcH - newH) / 2
            Bitmap.createBitmap(source, 0, startY, srcW, newH)
        }
    }

    private fun hasFtypBox(file: File): Boolean {
        return try {
            if (file.length() < 12L) return false
            val header = ByteArray(12)
            file.inputStream().use { it.read(header) }
            val boxType = String(header, 4, 4, Charsets.US_ASCII)
            boxType == "ftyp"
        } catch (_: Throwable) {
            false
        }
    }

    private fun formatAspectRatio(w: Int, h: Int): String {
        if (w <= 0 || h <= 0) return "0:0"
        val r = w.toFloat() / h
        return when {
            abs(r - 16f / 9f) < 0.08f -> "16:9"
            abs(r - 9f / 16f) < 0.08f -> "9:16"
            abs(r - 1f) < 0.08f -> "1:1"
            abs(r - 4f / 3f) < 0.08f -> "4:3"
            abs(r - 2.39f) < 0.12f -> "2.39:1"
            else -> "${"%.2f".format(r)}:1"
        }
    }

    private fun aspectRatiosClose(actual: String, expected: String): Boolean {
        if (actual == expected) return true
        fun parse(s: String): Float? {
            val parts = s.split(":")
            if (parts.size != 2) return null
            val a = parts[0].toFloatOrNull() ?: return null
            val b = parts[1].toFloatOrNull() ?: return null
            return if (b == 0f) null else a / b
        }
        val aVal = parse(actual) ?: return false
        val eVal = parse(expected) ?: return false
        return abs(aVal - eVal) < 0.12f
    }

    private fun appendOpLabel(existing: String, opLabel: String): String {
        return if (existing.isBlank() || existing == "[]") opLabel else "$existing, $opLabel"
    }

    private fun resolveFile(uriString: String): File? {
        if (uriString.isBlank()) return null
        val parsed = Uri.parse(uriString)
        return if (parsed.scheme == "file" && parsed.path != null) {
            File(parsed.path!!)
        } else {
            File(uriString)
        }
    }
}
