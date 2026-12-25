package com.example.ai.providers

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.data.models.AiModelProvider
import com.example.data.models.GenerationMediaType
import com.example.data.models.GenerationMode
import com.example.data.models.ImageGenerationRequest
import com.example.data.models.ProviderConnectionStatus
import com.example.data.models.ProviderGenerationResult
import com.example.data.models.VideoGenerationRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URI
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.random.Random

/**
 * Verified metadata extracted from a genuinely generated AI MP4 file.
 */
data class VerifiedAiVideoArtifact(
    val file: File,
    val uri: String,
    val sha256: String,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val hasAudio: Boolean,
    val eventId: String,
    val endpointBaseUrl: String
)

/**
 * Parsed result from a Gradio `/gradio_api/call/<fn>/<event_id>` SSE response.
 */
sealed class GradioSseParseResult {
    data class Complete(val videoUrl: String, val rawDataJson: String) : GradioSseParseResult()
    data class Error(val message: String) : GradioSseParseResult()
    data class Incomplete(val lastEvent: String?) : GradioSseParseResult()
}

/**
 * LtxZeroGpuVideoAdapter
 *
 * Free-tier, no-API-key real generative AI Text-to-Video adapter backed by the
 * official public Hugging Face ZeroGPU Gradio API (`Lightricks/ltx-video-distilled`).
 *
 * Verified live against `POST /gradio_api/call/text_to_video` (INR 0.00).
 * Honest constraints:
 * - Output is a short silent H.264 MP4 clip (no audio track).
 * - Public ZeroGPU quota may return HTTP 429/503 or SSE errors when busy; errors are
 *   surfaced directly and never replaced with fake/canvas placeholder videos.
 */
class LtxZeroGpuVideoAdapter(
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val client: OkHttpClient = defaultStreamingClient()
) : GenerationProviderAdapter {

    override val provider: AiModelProvider = AiModelProvider(
        id = PROVIDER_ID,
        name = "LTX-Video ZeroGPU (Free Real AI)",
        engineModel = "lightricks-ltx-video-distilled",
        category = GenerationMediaType.VIDEO,
        status = ProviderConnectionStatus.CONNECTED,
        statusDetail = "Live official Hugging Face ZeroGPU Gradio API (INR 0.00, no API key required). Produces silent 1-5s H.264 MP4 clips.",
        supportedModes = listOf(GenerationMode.TEXT_TO_VIDEO),
        supportedAspectRatios = listOf("16:9", "9:16", "1:1"),
        supportedResolutions = listOf("704x512", "512x704", "512x512"),
        supportedDurationsSeconds = listOf(1, 2, 3, 4, 5),
        pricingPerUnit = "Free (Hugging Face ZeroGPU • ₹0.00)",
        configInstructions = "No API key required for public ZeroGPU quota. Optional Hugging Face read token can be supplied via backend/secrets to raise personal quota.",
        isApiKeyConfigured = true,
        documentationUrl = "https://huggingface.co/spaces/Lightricks/ltx-video-distilled"
    )

    override suspend fun generateImage(
        context: Context,
        request: ImageGenerationRequest,
        customApiKey: String?
    ): ProviderGenerationResult = ProviderGenerationResult.Error(
        errorMessage = "LTX-Video ZeroGPU supports Text-to-Video only, not still image generation.",
        isRetryable = false
    )

    override suspend fun generateVideo(
        context: Context,
        request: VideoGenerationRequest,
        customApiKey: String?
    ): ProviderGenerationResult {
        val result = generateRealAiVideo(
            context = context,
            prompt = buildEnhancedPrompt(request),
            aspectRatio = request.aspectRatio,
            durationSeconds = request.durationSeconds,
            optionalBearerToken = customApiKey,
            onProgress = { _, _ -> }
        )
        return result.fold(
            onSuccess = { artifact ->
                val durSec = ((artifact.durationMs + 500L) / 1000L).toInt().coerceAtLeast(1)
                val resLabel = if (artifact.width > 0 && artifact.height > 0) {
                    "${artifact.width}x${artifact.height}"
                } else {
                    resolveDimensions(request.aspectRatio).let { (w, h) -> "${w}x${h}" }
                }
                val audioNote = if (artifact.hasAudio) "audio present" else "silent AI clip (no audio track)"
                ProviderGenerationResult.Success(
                    assetUri = artifact.uri,
                    thumbnailUri = artifact.uri,
                    durationSeconds = durSec,
                    details = "Real AI H.264 MP4 via LTX-Video ZeroGPU ($resLabel, ${artifact.sizeBytes} bytes, $audioNote, SHA-256 ${artifact.sha256.take(12)}...)."
                )
            },
            onFailure = { err ->
                val msg = err.message ?: "LTX-Video ZeroGPU generation failed."
                val retryable = err is IOException || msg.contains("429") || msg.contains("503") || msg.contains("busy", ignoreCase = true)
                ProviderGenerationResult.Error(
                    errorMessage = msg,
                    isRetryable = retryable
                )
            }
        )
    }

    override suspend fun pollJobStatus(
        jobId: String,
        customApiKey: String?
    ): ProviderGenerationResult = ProviderGenerationResult.Error(
        errorMessage = "LTX-Video ZeroGPU streams job completion synchronously over SSE; no separate polling job '$jobId' is required.",
        isRetryable = false
    )

    /**
     * Submits a real Text-to-Video request to Hugging Face ZeroGPU Gradio API, streams SSE
     * until completion, validates the downloaded MP4 binary, and persists it under app storage.
     */
    suspend fun generateRealAiVideo(
        context: Context,
        prompt: String,
        negativePrompt: String = DEFAULT_NEGATIVE_PROMPT,
        aspectRatio: String = "16:9",
        durationSeconds: Int = 2,
        seed: Int? = null,
        optionalBearerToken: String? = null,
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): Result<VerifiedAiVideoArtifact> = withContext(Dispatchers.IO) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Prompt cannot be blank."))
        }
        val cleanBase = baseUrl.trim().trimEnd('/')
        if (!BackendProxyHttpTransport.isValidHttpsEndpoint(cleanBase) || !isAllowedHfEndpoint(cleanBase)) {
            return@withContext Result.failure(
                IllegalArgumentException("Blocked untrusted LTX-Video endpoint URL: $cleanBase")
            )
        }

        val (width, height) = resolveDimensions(aspectRatio)
        val safeDuration = durationSeconds.coerceIn(1, 5)
        val chosenSeed = seed ?: Random.nextInt(1, 999_999)

        try {
            onProgress(0.10f, "Submitting prompt to LTX-Video ZeroGPU (${width}x${height}, ${safeDuration}s)...")
            val payload = buildTextToVideoPayload(
                prompt = cleanPrompt,
                negativePrompt = negativePrompt,
                width = width,
                height = height,
                durationSeconds = safeDuration,
                seed = chosenSeed
            )

            val postUrl = "$cleanBase/gradio_api/call/text_to_video"
            val postReq = Request.Builder()
                .url(postUrl)
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .addHeader("Content-Type", "application/json")
                .addHeader("Accept", "application/json")
                .apply {
                    if (!optionalBearerToken.isNullOrBlank()) {
                        addHeader("Authorization", "Bearer ${optionalBearerToken.trim()}")
                    }
                }
                .build()

            val eventId = client.newCall(postReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val hint = when (resp.code) {
                        429 -> "ZeroGPU free quota temporarily busy (HTTP 429). Retry shortly."
                        503 -> "LTX-Video ZeroGPU Space temporarily unavailable (HTTP 503)."
                        401, 403 -> "Space rejected request (HTTP ${resp.code})."
                        else -> "LTX-Video POST failed (HTTP ${resp.code}): ${body.take(180)}"
                    }
                    return@withContext Result.failure(IOException(hint))
                }
                runCatching { JSONObject(body).optString("event_id").trim() }.getOrNull().orEmpty()
            }

            if (eventId.isBlank() || !SAFE_EVENT_ID_REGEX.matches(eventId)) {
                return@withContext Result.failure(IOException("Invalid or missing event_id from LTX-Video ZeroGPU."))
            }

            onProgress(0.30f, "Queued on ZeroGPU ($eventId). Waiting for AI video stream...")
            val sseUrl = "$cleanBase/gradio_api/call/text_to_video/$eventId"
            val sseReq = Request.Builder()
                .url(sseUrl)
                .get()
                .addHeader("Accept", "text/event-stream")
                .apply {
                    if (!optionalBearerToken.isNullOrBlank()) {
                        addHeader("Authorization", "Bearer ${optionalBearerToken.trim()}")
                    }
                }
                .build()

            val sseBody = client.newCall(sseReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IOException("LTX-Video SSE stream failed (HTTP ${resp.code}).")
                    )
                }
                val stream = resp.body?.byteStream()
                    ?: return@withContext Result.failure(IOException("Empty SSE response stream."))
                readBoundedSseStream(stream, MAX_SSE_BYTES)
            }

            when (val parsed = parseGradioSseOutput(sseBody, cleanBase)) {
                is GradioSseParseResult.Error -> {
                    return@withContext Result.failure(IOException("ZeroGPU generation error: ${parsed.message}"))
                }
                is GradioSseParseResult.Incomplete -> {
                    return@withContext Result.failure(
                        IOException("ZeroGPU stream ended before completion (last event: ${parsed.lastEvent ?: "none"}).")
                    )
                }
                is GradioSseParseResult.Complete -> {
                    if (!BackendProxyHttpTransport.isValidHttpsEndpoint(parsed.videoUrl) || !isAllowedHfEndpoint(parsed.videoUrl)) {
                        return@withContext Result.failure(
                            SecurityException("Blocked untrusted video download URL: ${parsed.videoUrl}")
                        )
                    }
                    onProgress(0.75f, "Downloading real AI MP4 from ZeroGPU...")

                    val outDir = File(context.filesDir, "adya_real_ai_videos").apply { mkdirs() }
                    val outFile = File(outDir, "ltx_zerogpu_${System.currentTimeMillis()}.mp4")
                    val dlReq = Request.Builder()
                        .url(parsed.videoUrl)
                        .get()
                        .apply {
                            if (!optionalBearerToken.isNullOrBlank() && isSameOrigin(cleanBase, parsed.videoUrl)) {
                                addHeader("Authorization", "Bearer ${optionalBearerToken.trim()}")
                            }
                        }
                        .build()

                    val totalBytes = client.newCall(dlReq).execute().use { dlResp ->
                        if (!dlResp.isSuccessful) {
                            return@withContext Result.failure(
                                IOException("Failed to download AI MP4 (HTTP ${dlResp.code}).")
                            )
                        }
                        val source = dlResp.body?.byteStream()
                            ?: return@withContext Result.failure(IOException("Empty MP4 download stream."))
                        copyWithLimit(source, outFile, MAX_VIDEO_BYTES)
                    }

                    if (!isLikelyValidMp4(outFile)) {
                        outFile.delete()
                        return@withContext Result.failure(
                            IOException("Downloaded file failed MP4 header integrity check (${totalBytes} bytes).")
                        )
                    }

                    onProgress(0.92f, "Verifying MP4 integrity & metadata...")
                    val sha256 = computeSha256(outFile)
                    val meta = probeMp4Metadata(outFile)

                    onProgress(1.0f, "Real AI MP4 verified (${meta.width}x${meta.height}, ${totalBytes / 1024} KB)!")
                    Result.success(
                        VerifiedAiVideoArtifact(
                            file = outFile,
                            uri = Uri.fromFile(outFile).toString(),
                            sha256 = sha256,
                            sizeBytes = totalBytes,
                            width = meta.width,
                            height = meta.height,
                            durationMs = meta.durationMs,
                            hasAudio = meta.hasAudio,
                            eventId = eventId,
                            endpointBaseUrl = cleanBase
                        )
                    )
                }
            }
        } catch (t: SocketTimeoutException) {
            Result.failure(IOException("ZeroGPU timed out waiting for AI video: ${t.localizedMessage ?: "timeout"}", t))
        } catch (t: kotlinx.coroutines.CancellationException) {
            throw t
        } catch (t: IOException) {
            Result.failure(t)
        } catch (t: Exception) {
            Result.failure(IOException("LTX-Video error: ${t.localizedMessage ?: t.javaClass.simpleName}", t))
        }
    }

    private fun buildEnhancedPrompt(request: VideoGenerationRequest): String {
        val parts = mutableListOf<String>()
        if (request.prompt.isNotBlank()) parts += request.prompt.trim()
        if (request.cameraMovement.isNotBlank()) parts += request.cameraMovement.trim()
        if (request.lightingAndAtmosphere.isNotBlank()) parts += request.lightingAndAtmosphere.trim()
        return parts.joinToString(", ")
    }

    private data class LocalMp4Meta(val width: Int, val height: Int, val durationMs: Long, val hasAudio: Boolean)

    private fun probeMp4Metadata(file: File): LocalMp4Meta {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)?.equals("yes", ignoreCase = true) == true
            LocalMp4Meta(width, height, durationMs, hasAudio)
        } catch (_: Throwable) {
            LocalMp4Meta(0, 0, 0L, false)
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun readBoundedSseStream(stream: java.io.InputStream, maxBytes: Int): String {
        val sb = StringBuilder()
        stream.bufferedReader(Charsets.UTF_8).use { reader ->
            var total = 0
            while (true) {
                val line = reader.readLine() ?: break
                total += line.length + 1
                if (total > maxBytes) {
                    throw IOException("SSE response exceeded safety limit ($maxBytes bytes).")
                }
                sb.append(line).append('\n')
                if (line.startsWith("data:") && (sb.contains("event: complete") || sb.contains("event: error"))) {
                    break
                }
            }
        }
        return sb.toString()
    }

    private fun copyWithLimit(source: java.io.InputStream, dest: File, maxBytes: Long): Long {
        var total = 0L
        val buffer = ByteArray(16 * 1024)
        FileOutputStream(dest).use { out ->
            while (true) {
                val read = source.read(buffer)
                if (read == -1) break
                total += read
                if (total > maxBytes) {
                    dest.delete()
                    throw IOException("Downloaded MP4 exceeded size cap ($maxBytes bytes).")
                }
                out.write(buffer, 0, read)
            }
        }
        return total
    }

    private fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read == -1) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun isSameOrigin(a: String, b: String): Boolean {
        val ua = runCatching { URI(a) }.getOrNull() ?: return false
        val ub = runCatching { URI(b) }.getOrNull() ?: return false
        return ua.scheme.equals(ub.scheme, ignoreCase = true) &&
            ua.host.equals(ub.host, ignoreCase = true) &&
            (if (ua.port == -1) 443 else ua.port) == (if (ub.port == -1) 443 else ub.port)
    }

    companion object {
        const val PROVIDER_ID = "ltx-video-zerogpu-free"
        const val DEFAULT_BASE_URL = "https://lightricks-ltx-video-distilled.hf.space"
        const val DEFAULT_NEGATIVE_PROMPT = "worst quality, inconsistent motion, blurry, jittery, distorted"
        private const val MAX_SSE_BYTES = 512 * 1024
        private const val MAX_VIDEO_BYTES = 64L * 1024L * 1024L
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val SAFE_EVENT_ID_REGEX = Regex("^[a-zA-Z0-9_-]{6,128}$")

        fun defaultStreamingClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(180, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()

        fun resolveDimensions(aspectRatio: String): Pair<Int, Int> = when (aspectRatio.trim()) {
            "9:16" -> 512 to 704
            "1:1" -> 512 to 512
            else -> 704 to 512
        }

        fun isAllowedHfEndpoint(url: String): Boolean {
            val host = runCatching { URI(url.trim()).host?.lowercase() }.getOrNull() ?: return false
            return host == "lightricks-ltx-video-distilled.hf.space" ||
                host == "deeprat-ltx-video-zerogpu-optimized.hf.space" ||
                host.endsWith(".hf.space")
        }

        fun buildTextToVideoPayload(
            prompt: String,
            negativePrompt: String = DEFAULT_NEGATIVE_PROMPT,
            width: Int = 704,
            height: Int = 512,
            durationSeconds: Int = 2,
            seed: Int = 42,
            randomizeSeed: Boolean = true
        ): JSONObject {
            val data = JSONArray().apply {
                put(prompt.trim())
                put(negativePrompt.trim())
                put(JSONObject.NULL) // input_image_filepath
                put(JSONObject.NULL) // input_video_filepath
                put(height)
                put(width)
                put("text-to-video")
                put(durationSeconds.coerceIn(1, 5))
                put(9) // ui_frames_to_use
                put(seed)
                put(randomizeSeed)
                put(1) // ui_guidance_scale
                put(true) // improve_texture_flag
            }
            return JSONObject().put("data", data)
        }

        fun parseGradioSseOutput(sseBody: String, endpointBaseUrl: String): GradioSseParseResult {
            var currentEvent: String? = null
            var lastEvent: String? = null
            val cleanBase = endpointBaseUrl.trim().trimEnd('/')

            for (rawLine in sseBody.lineSequence()) {
                val line = rawLine.trim()
                if (line.isEmpty()) continue
                if (line.startsWith("event:")) {
                    currentEvent = line.removePrefix("event:").trim()
                    lastEvent = currentEvent
                    continue
                }
                if (line.startsWith("data:")) {
                    val data = line.removePrefix("data:").trim()
                    when (currentEvent) {
                        "error" -> {
                            return GradioSseParseResult.Error(data.ifBlank { "Gradio returned an error event." })
                        }
                        "complete" -> {
                            val arr = runCatching { JSONArray(data) }.getOrNull()
                                ?: return GradioSseParseResult.Error("Malformed JSON in SSE complete event.")
                            val firstObj = arr.optJSONObject(0)
                            val videoObj = firstObj?.optJSONObject("video") ?: firstObj
                            val directUrl = videoObj?.optString("url")?.trim().orEmpty()
                            val path = videoObj?.optString("path")?.trim().orEmpty()
                            val resolvedUrl = when {
                                directUrl.startsWith("https://", ignoreCase = true) -> directUrl
                                path.isNotBlank() -> "$cleanBase/gradio_api/file=$path"
                                else -> ""
                            }
                            return if (resolvedUrl.isNotBlank()) {
                                GradioSseParseResult.Complete(resolvedUrl, data)
                            } else {
                                GradioSseParseResult.Error("SSE complete event did not contain a valid video URL.")
                            }
                        }
                    }
                }
            }
            return GradioSseParseResult.Incomplete(lastEvent)
        }

        fun isLikelyValidMp4(file: File): Boolean {
            if (!file.exists() || !file.isFile || file.length() < 1024L) return false
            return try {
                val header = ByteArray(12)
                val read = file.inputStream().use { it.read(header) }
                if (read < 8) return false
                // ISO BMFF MP4 box signature 'ftyp' at byte offset 4..7
                header[4] == 'f'.code.toByte() &&
                    header[5] == 't'.code.toByte() &&
                    header[6] == 'y'.code.toByte() &&
                    header[7] == 'p'.code.toByte()
            } catch (_: Throwable) {
                false
            }
        }
    }
}
