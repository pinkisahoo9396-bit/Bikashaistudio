package com.example.ai.providers

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import com.example.data.models.*
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.io.FileOutputStream

private const val TAG = "GeminiImageProvider"

class GeminiImageProviderAdapter : GenerationProviderAdapter {

    override val provider: AiModelProvider = AiModelProvider(
        id = "gemini-image-services",
        name = "Gemini Image Services",
        engineModel = "gemini-nano-banana-2.1",
        category = GenerationMediaType.IMAGE,
        status = ProviderConnectionStatus.CONNECTED,
        statusDetail = "Authorized via Firebase AI Logic & App Check. Real-time neural image synthesis active.",
        supportedModes = listOf(
            GenerationMode.TEXT_TO_IMAGE,
            GenerationMode.IMAGE_TO_IMAGE
        ),
        supportedAspectRatios = listOf("16:9", "9:16", "1:1", "4:3", "21:9"),
        supportedResolutions = listOf(
            "1K (1024x1024)",
            "2K (2048x1152)",
            "4K (When Supported by Model)"
        ),
        pricingPerUnit = "Firebase AI Logic Tier / Billing Quota Applies",
        configInstructions = "Connected through Firebase AI Logic & App Check. Requests are authenticated server-side without client API keys.",
        isApiKeyConfigured = true,
        documentationUrl = "https://firebase.google.com/docs/ai-logic/generate-images"
    )

    override suspend fun generateImage(
        context: Context,
        request: ImageGenerationRequest,
        customApiKey: String?
    ): ProviderGenerationResult = withContext(Dispatchers.IO) {
        try {
            val firebaseReady = try {
                FirebaseApp.getApps(context).isNotEmpty()
            } catch (_: Throwable) {
                false
            }
            if (!firebaseReady) {
                return@withContext ProviderGenerationResult.Error(
                    errorMessage = "Firebase AI Logic is not initialized in this runtime environment.",
                    isRetryable = false,
                    setupInstructions = "Ensure FirebaseApp is configured via google-services.json and App Check."
                )
            }

            val mappedAspectRatio = when (request.aspectRatio) {
                "9:16" -> AspectRatio.PORTRAIT_9x16
                "1:1" -> AspectRatio.SQUARE_1x1
                "4:3" -> AspectRatio.LANDSCAPE_4x3
                "3:4" -> AspectRatio.PORTRAIT_3x4
                "21:9", "2.39:1" -> AspectRatio.LANDSCAPE_21x9
                else -> AspectRatio.LANDSCAPE_16x9
            }
            val mappedImageSize = when {
                request.resolution.contains("4K", ignoreCase = true) -> ImageSize.SIZE_4K
                request.resolution.contains("2K", ignoreCase = true) -> ImageSize.SIZE_2K
                else -> ImageSize.SIZE_1K
            }

            val fullPrompt = buildString {
                append(request.prompt)
                if (!request.characterName.isNullOrBlank()) {
                    append("\nCharacter Lead: ${request.characterName}")
                }
                if (!request.characterVisualSummary.isNullOrBlank()) {
                    append("\nCharacter Biometric & Wardrobe Details: ${request.characterVisualSummary}")
                }
                append("\nVisual Style: ${request.visualStyle}")
                append("\nLighting & Camera Framing: ${request.lightingAndCamera}")
                append("\nAspect Ratio: ${request.aspectRatio} | Requested Size: ${request.resolution}")
                if (!request.negativePrompt.isNullOrBlank()) {
                    append("\nAvoid / Negative Directives: ${request.negativePrompt}")
                }
            }

            Log.i(TAG, "Requesting Gemini Image synthesis (model=gemini-nano-banana-2.1, ratio=${request.aspectRatio}, size=${request.resolution})")

            val config = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(mappedAspectRatio)
                    .setImageSize(mappedImageSize)
                    .build()
            }
            val model = Firebase.ai.generativeModel(
                modelName = "gemini-nano-banana-2.1",
                generationConfig = config
            )

            val promptContent = content {
                val refUri = request.referenceImageUri
                if (!refUri.isNullOrBlank()) {
                    decodeLocalReferenceBitmap(context, refUri)?.let { refBmp ->
                        image(refBmp)
                    }
                }
                text(fullPrompt)
            }

            val startMs = System.currentTimeMillis()
            val response = withTimeout(60_000L) {
                model.generateContent(promptContent)
            }
            val elapsedMs = System.currentTimeMillis() - startMs

            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()

            val generatedBitmap = imagePart?.image
                ?: run {
                    com.example.ai.ApiUsageTracker.getInstance().trackRequest(
                        serviceName = com.example.ai.ApiUsageTracker.SERVICE_IMAGEN,
                        engineNumber = 11,
                        operation = "generateImage(${request.resolution})",
                        durationMs = elapsedMs,
                        isSuccess = false,
                        costOverride = 0.0,
                        errorMessage = "Gemini Image Services returned no image output."
                    )
                    return@withContext ProviderGenerationResult.Error(
                        errorMessage = "Gemini Image Services returned no image output for this request.",
                        isRetryable = true,
                        setupInstructions = "Verify Firebase Blaze billing tier, quota limits, and App Check token validity."
                    )
                }

            val actualWidth = generatedBitmap.width
            val actualHeight = generatedBitmap.height

            val assetsDir = File(context.filesDir, "adya_generated_assets").apply { mkdirs() }
            val assetFile = File(
                assetsDir,
                "img_${System.currentTimeMillis()}_${request.aspectRatio.replace(":", "x")}_${actualWidth}x${actualHeight}.png"
            )

            FileOutputStream(assetFile).use { out ->
                generatedBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }

            val fileUri = Uri.fromFile(assetFile).toString()
            val isNative4K = actualWidth >= 3840 || actualHeight >= 2160
            Log.i(TAG, "Image saved to $fileUri (${actualWidth}x${actualHeight}, native4k=$isNative4K)")

            com.example.ai.ApiUsageTracker.getInstance().trackRequest(
                serviceName = com.example.ai.ApiUsageTracker.SERVICE_IMAGEN,
                engineNumber = 11,
                operation = "generateImage(${request.aspectRatio}, ${actualWidth}x${actualHeight})",
                durationMs = elapsedMs,
                isSuccess = true,
                promptTokens = response.usageMetadata?.promptTokenCount ?: 0,
                completionTokens = response.usageMetadata?.candidatesTokenCount ?: 0
            )

            ProviderGenerationResult.Success(
                assetUri = fileUri,
                thumbnailUri = fileUri,
                details = "Native Gemini Image (${actualWidth}x${actualHeight}, 4K-native=$isNative4K, ratio=${request.aspectRatio}, style=${request.visualStyle})."
            )
        } catch (e: TimeoutCancellationException) {
            com.example.ai.ApiUsageTracker.getInstance().trackRequest(
                serviceName = com.example.ai.ApiUsageTracker.SERVICE_IMAGEN,
                engineNumber = 11,
                operation = "generateImage",
                durationMs = 60_000L,
                isSuccess = false,
                costOverride = 0.0,
                errorMessage = "Timeout after 60s"
            )
            ProviderGenerationResult.Error(
                errorMessage = "Gemini Image generation timed out after 60 seconds.",
                isRetryable = true
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini Image Generation failed", e)
            com.example.ai.ApiUsageTracker.getInstance().trackRequest(
                serviceName = com.example.ai.ApiUsageTracker.SERVICE_IMAGEN,
                engineNumber = 11,
                operation = "generateImage",
                durationMs = 0L,
                isSuccess = false,
                costOverride = 0.0,
                errorMessage = e.localizedMessage
            )
            ProviderGenerationResult.Error(
                errorMessage = e.localizedMessage ?: "Gemini Image generation failed.",
                isRetryable = true,
                setupInstructions = "Check Firebase AI Logic Blaze plan, App Check status, and network connectivity."
            )
        }
    }

    override suspend fun generateVideo(
        context: Context,
        request: VideoGenerationRequest,
        customApiKey: String?
    ): ProviderGenerationResult {
        return ProviderGenerationResult.Error(
            errorMessage = "Gemini Image Services only supports image generation. Please select Google Veo, Seedance, or Runway for video generation.",
            isRetryable = false
        )
    }

    override suspend fun pollJobStatus(
        jobId: String,
        customApiKey: String?
    ): ProviderGenerationResult {
        return ProviderGenerationResult.Error("Gemini Image generation is synchronous.", isRetryable = false)
    }

    private fun decodeLocalReferenceBitmap(context: Context, uriString: String): Bitmap? {
        return try {
            val uri = Uri.parse(uriString)
            val raw = when (uri.scheme) {
                "file" -> android.graphics.BitmapFactory.decodeFile(uri.path)
                "content" -> context.contentResolver.openInputStream(uri)?.use {
                    android.graphics.BitmapFactory.decodeStream(it)
                }
                else -> {
                    val f = File(uriString)
                    if (f.exists()) android.graphics.BitmapFactory.decodeFile(f.absolutePath) else null
                }
            }
            raw?.let {
                if (it.width > 1024 || it.height > 1024) {
                    val scale = 1024f / maxOf(it.width, it.height)
                    Bitmap.createScaledBitmap(it, (it.width * scale).toInt().coerceAtLeast(1), (it.height * scale).toInt().coerceAtLeast(1), true)
                } else {
                    it
                }
            }
        } catch (_: Throwable) {
            null
        }
    }
}
