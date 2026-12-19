package com.example.ai.providers

import android.content.Context
import android.graphics.*
import android.net.Uri
import android.util.Log
import com.example.data.models.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private const val TAG = "StandaloneStudioEngine"

/**
 * StandaloneStudioEngineAdapter
 *
 * Offline Local Storyboard Preview Slate Generator (Non-AI Canvas Fallback).
 * Clearly labeled as a local placeholder preview card generator—NOT an AI image
 * or video diffusion model. Preserves offline storyboard previewing and timeline
 * assembly when cloud AI image/video providers are not configured.
 */
class StandaloneStudioEngineAdapter : GenerationProviderAdapter {

    override val provider: AiModelProvider = AiModelProvider(
        id = "standalone-seedance-original",
        name = "Seedance Offline Storyboard Slate (Local Canvas — Not AI Diffusion)",
        engineModel = "local-canvas-slate-preview",
        category = GenerationMediaType.VIDEO,
        status = ProviderConnectionStatus.CONNECTED,
        statusDetail = "Offline Canvas preview card only (not real AI diffusion). Configure Gemini Image or an authorized external Video API for real AI visuals.",
        supportedModes = listOf(
            GenerationMode.TEXT_TO_IMAGE,
            GenerationMode.TEXT_TO_VIDEO,
            GenerationMode.IMAGE_TO_VIDEO
        ),
        supportedAspectRatios = listOf("16:9", "2.39:1", "9:16", "4:3"),
        supportedResolutions = listOf("720p Local Slate", "1080p Local Export"),
        supportedDurationsSeconds = listOf(5, 10, 15, 30, 60, 3600), // Timeline slate duration metadata only
        pricingPerUnit = "Free (Offline Canvas Slate — No AI Quota)",
        configInstructions = "Offline preview card fallback only. Does not generate neural AI images or MP4 video; use Gemini Image Services or configured cloud video providers for real AI generation.",
        isApiKeyConfigured = true,
        documentationUrl = ""
    )

    override suspend fun generateImage(
        context: Context,
        request: ImageGenerationRequest,
        customApiKey: String?
    ): ProviderGenerationResult = withContext(Dispatchers.IO) {
        try {
            val assetsDir = File(context.filesDir, "adya_generated_assets").apply { mkdirs() }
            val stillFile = File(assetsDir, "local_slate_still_${System.currentTimeMillis()}.png")

            val bitmap = createOfflinePreviewSlate(
                title = "OFFLINE STORYBOARD SLATE (${request.aspectRatio})",
                prompt = request.prompt,
                aspectRatio = request.aspectRatio,
                visualStyle = request.visualStyle
            )

            FileOutputStream(stillFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }

            val uri = Uri.fromFile(stillFile).toString()
            ProviderGenerationResult.Success(
                assetUri = uri,
                thumbnailUri = uri,
                details = "Offline Canvas preview slate (${bitmap.width}x${bitmap.height}). Not AI-generated imagery."
            )
        } catch (e: Exception) {
            ProviderGenerationResult.Error(e.localizedMessage ?: "Offline slate render failed.")
        }
    }

    override suspend fun generateVideo(
        context: Context,
        request: VideoGenerationRequest,
        customApiKey: String?
    ): ProviderGenerationResult = withContext(Dispatchers.IO) {
        try {
            Log.i(TAG, "Creating offline storyboard poster slate (not AI video): ${request.prompt}")

            val assetsDir = File(context.filesDir, "adya_generated_assets").apply { mkdirs() }
            val videoPoster = File(assetsDir, "local_slate_motion_${System.currentTimeMillis()}_poster.png")

            val bitmap = createOfflinePreviewSlate(
                title = "OFFLINE MOTION SLATE (NOT AI VIDEO)",
                prompt = request.prompt,
                aspectRatio = request.aspectRatio,
                visualStyle = request.lightingAndAtmosphere
            )

            FileOutputStream(videoPoster).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }

            val uri = Uri.fromFile(videoPoster).toString()
            ProviderGenerationResult.Success(
                assetUri = uri,
                thumbnailUri = uri,
                durationSeconds = request.durationSeconds,
                details = "Offline preview poster PNG (${bitmap.width}x${bitmap.height}, ${request.aspectRatio}, target ${request.durationSeconds}s). No AI video generated; configure a live video provider or assemble via Cinema Rendering Engine."
            )
        } catch (e: Exception) {
            ProviderGenerationResult.Error(e.localizedMessage ?: "Offline slate generation failed.")
        }
    }

    override suspend fun pollJobStatus(jobId: String, customApiKey: String?): ProviderGenerationResult {
        return ProviderGenerationResult.Error(
            errorMessage = "API_NOT_CONFIGURED: Offline storyboard slate is synchronous and has no remote cloud video job '$jobId'.",
            isRetryable = false
        )
    }

    private fun createOfflinePreviewSlate(
        title: String,
        prompt: String,
        aspectRatio: String,
        visualStyle: String
    ): Bitmap {
        val width = if (aspectRatio == "9:16") 720 else 1280
        val height = if (aspectRatio == "9:16") 1280 else 720

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val gradient = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            intArrayOf(
                Color.parseColor("#08020f"),
                Color.parseColor("#1f0b24"),
                Color.parseColor("#420c29"),
                Color.parseColor("#050008")
            ),
            floatArrayOf(0f, 0.3f, 0.7f, 1f),
            Shader.TileMode.CLAMP
        )
        val bgPaint = Paint().apply { shader = gradient }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val framePaint = Paint().apply {
            color = Color.parseColor("#FFD700")
            alpha = 140
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        canvas.drawRect(20f, 20f, (width - 20).toFloat(), (height - 20).toFloat(), framePaint)

        val titlePaint = Paint().apply {
            color = Color.parseColor("#FFD700")
            textSize = 24f
            isAntiAlias = true
            isFakeBoldText = true
        }
        canvas.drawText(title, 40f, 65f, titlePaint)

        val subPaint = Paint().apply {
            color = Color.parseColor("#00FF66")
            textSize = 15f
            isAntiAlias = true
            isFakeBoldText = true
        }
        canvas.drawText("LOCAL ON-DEVICE PREVIEW (${width}x${height}) • NO EXTERNAL CLOUD", 40f, 95f, subPaint)

        // Prompt
        val promptPaint = Paint().apply {
            color = Color.WHITE
            textSize = 19f
            isAntiAlias = true
        }
        val displayPrompt = if (prompt.length > 75) prompt.take(75) + "..." else prompt
        canvas.drawText("SCENE PROMPT: $displayPrompt", 40f, (height - 95).toFloat(), promptPaint)

        // Lighting & Atmosphere
        val stylePaint = Paint().apply {
            color = Color.parseColor("#00F0FF")
            textSize = 15f
            isAntiAlias = true
        }
        canvas.drawText("STYLE & LIGHTING: ${visualStyle.take(60)}", 40f, (height - 55).toFloat(), stylePaint)

        return bitmap
    }
}
