package com.example.tier2

import android.content.Context
import com.example.ai.providers.BackendProxyHttpTransport
import com.example.supremeceo42.OttStreamingPackageResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.net.URI
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class Tier2BinaryValidationResult(
    val valid: Boolean,
    val mimeType: String,
    val sizeBytes: Long,
    val sha256: String,
    val summary: String
)

/**
 * Real HTTPS-only client for the Tier 2 Open-Source Cloud AI Worker.
 * - Enforces HTTPS + SSRF/loopback/private-IP/metadata blocking via BackendProxyHttpTransport.
 * - Enforces same-origin Bearer token confinement (redirects disabled for authenticated requests).
 * - Confines downloaded results strictly inside app-private filesDir/tier2_outputs.
 * - Validates real PNG/JPEG, ISO BMFF MP4 (ftyp), and PCM WAV headers before accepting outputs.
 */
class Tier2CloudWorkerClient(
    private val context: Context,
    private val repository: Tier2FirestoreJobQueueRepository,
    private val httpClient: OkHttpClient = defaultHardenedClient()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val outputsRoot: File = File(context.applicationContext.filesDir, "tier2_outputs").apply { mkdirs() }

    suspend fun probeHealth(): Tier2WorkerHealthSnapshot = withContext(Dispatchers.IO) {
        val config = repository.loadConfig()
        if (!config.isEndpointConfigured) {
            return@withContext Tier2WorkerHealthSnapshot(
                reachable = false,
                authenticated = false,
                workerStatusLabel = Tier2TruthLabel.OWNER_SETUP_REQUIRED,
                gpuAvailable = false,
                gpuName = "NONE",
                vramFreeMb = 0,
                vramTotalMb = 0,
                freeQuotaSummary = "Deploy /tier2-cloud-worker to Hugging Face Spaces ZeroGPU / Kaggle / Colab / Self-Hosted GPU (₹0.00 cap).",
                storageUsedMb = currentLocalStorageUsedMb(),
                storageLimitMb = 1024,
                actualSpentInr = 0.0,
                budgetCapInr = config.budgetCapInr,
                detailMessage = "OWNER_SETUP_REQUIRED: Configure your HTTPS Tier 2 Cloud Worker URL and server Bearer token."
            )
        }

        if (!BackendProxyHttpTransport.isValidHttpsEndpoint(config.workerBaseUrl)) {
            return@withContext Tier2WorkerHealthSnapshot(
                reachable = false,
                authenticated = false,
                workerStatusLabel = Tier2TruthLabel.BLOCKED,
                gpuAvailable = false,
                gpuName = "NONE",
                vramFreeMb = 0,
                vramTotalMb = 0,
                freeQuotaSummary = "Blocked insecure endpoint",
                storageUsedMb = currentLocalStorageUsedMb(),
                storageLimitMb = 1024,
                actualSpentInr = 0.0,
                budgetCapInr = config.budgetCapInr,
                detailMessage = "BLOCKED: Tier 2 Worker URL failed HTTPS/SSRF validation."
            )
        }

        val healthUrl = "${config.workerBaseUrl}/health"
        return@withContext executeWithRetries(maxAttempts = 2) {
            val req = buildAuthorizedRequest(config.workerBaseUrl, healthUrl).get().build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@executeWithRetries Tier2WorkerHealthSnapshot(
                        reachable = false,
                        authenticated = resp.code != 401 && resp.code != 403,
                        workerStatusLabel = if (resp.code == 401 || resp.code == 403) {
                            Tier2TruthLabel.OWNER_SETUP_REQUIRED
                        } else {
                            Tier2TruthLabel.BLOCKED
                        },
                        gpuAvailable = false,
                        gpuName = "NONE",
                        vramFreeMb = 0,
                        vramTotalMb = 0,
                        freeQuotaSummary = "Worker returned HTTP ${resp.code}",
                        storageUsedMb = currentLocalStorageUsedMb(),
                        storageLimitMb = 1024,
                        actualSpentInr = 0.0,
                        budgetCapInr = config.budgetCapInr,
                        detailMessage = "Worker health check failed with HTTP ${resp.code}."
                    )
                }

                val json = JSONObject(body)
                val gpu = json.optJSONObject("gpu")
                val resources = json.optJSONObject("resources")
                val budget = json.optJSONObject("budget")
                val gpuAvailable = gpu?.optBoolean("gpu_available", false) ?: false
                val authConfigured = json.optBoolean("auth_configured", false)

                Tier2WorkerHealthSnapshot(
                    reachable = true,
                    authenticated = authConfigured && config.hasBearerTokenConfigured,
                    workerStatusLabel = if (gpuAvailable) Tier2TruthLabel.CONFIGURED else Tier2TruthLabel.PENDING,
                    gpuAvailable = gpuAvailable,
                    gpuName = gpu?.optString("gpu_name", "NONE") ?: "NONE",
                    vramFreeMb = gpu?.optInt("vram_free_mb", 0) ?: 0,
                    vramTotalMb = gpu?.optInt("vram_total_mb", 0) ?: 0,
                    freeQuotaSummary = if (gpuAvailable) {
                        "GPU Online (${gpu?.optString("gpu_name")}) • Free Tier Active"
                    } else {
                        "Worker reachable (CPU-only host) • GPU_UNAVAILABLE"
                    },
                    storageUsedMb = resources?.optDouble("storage_dir_used_mb", currentLocalStorageUsedMb())
                        ?: currentLocalStorageUsedMb(),
                    storageLimitMb = resources?.optInt("storage_limit_mb", 4096) ?: 4096,
                    actualSpentInr = budget?.optDouble("actual_spent_inr", 0.0) ?: 0.0,
                    budgetCapInr = budget?.optDouble("budget_cap_inr", 0.0) ?: 0.0,
                    detailMessage = gpu?.optString("detail_message", "Tier 2 Worker reachable over HTTPS.")
                        ?: "Tier 2 Worker reachable over HTTPS."
                )
            }
        } ?: Tier2WorkerHealthSnapshot(
            reachable = false,
            authenticated = false,
            workerStatusLabel = Tier2TruthLabel.BLOCKED,
            gpuAvailable = false,
            gpuName = "NONE",
            vramFreeMb = 0,
            vramTotalMb = 0,
            freeQuotaSummary = "Network unreachable or timeout",
            storageUsedMb = currentLocalStorageUsedMb(),
            storageLimitMb = 1024,
            actualSpentInr = 0.0,
            budgetCapInr = config.budgetCapInr,
            detailMessage = "Could not reach Tier 2 HTTPS Worker after retries."
        )
    }

    suspend fun submitJob(
        taskType: Tier2TaskType,
        modelId: String,
        projectId: String,
        promptSummary: String,
        payload: JSONObject,
        estimatedCostInr: Double = 0.0
    ): Result<Tier2CloudJobRecord> = withContext(Dispatchers.IO) {
        val config = repository.loadConfig()
        if (estimatedCostInr > config.budgetCapInr && !config.paidGpuApprovedByOwner) {
            return@withContext Result.failure(
                SecurityException("ZERO_COST_CAP_BLOCKED: Estimated ₹$estimatedCostInr exceeds ₹${config.budgetCapInr} budget cap.")
            )
        }
        if (!config.isEndpointConfigured || !BackendProxyHttpTransport.isValidHttpsEndpoint(config.workerBaseUrl)) {
            val queuedOffline = Tier2CloudJobRecord(
                jobId = "local_t2_${taskType.wireValue.lowercase()}_${System.currentTimeMillis()}",
                projectId = projectId,
                userId = "owner_local",
                taskType = taskType,
                modelId = modelId,
                promptSummary = promptSummary,
                status = Tier2JobStatus.GPU_UNAVAILABLE,
                providerId = config.preferredProviderId,
                fallbackRecommendation = defaultFallbackFor(taskType),
                errorMessage = "OWNER_SETUP_REQUIRED: Tier 2 HTTPS Worker URL not configured. Queued safely without paid spend.",
                estimatedCostInr = 0.0,
                actualCostInr = 0.0
            )
            repository.upsertJobLocal(queuedOffline)
            return@withContext Result.success(queuedOffline)
        }

        val token = repository.loadBearerToken()
        if (token.isNullOrBlank()) {
            return@withContext Result.failure(
                SecurityException("OWNER_SETUP_REQUIRED: Configure your server-side Tier 2 Bearer token in Secure Vault.")
            )
        }

        val pathSegment = when (taskType) {
            Tier2TaskType.IMAGE -> "/v1/generate/image"
            Tier2TaskType.VIDEO -> "/v1/generate/video"
            Tier2TaskType.VOICE -> "/v1/generate/voice"
            Tier2TaskType.LIP_SYNC -> "/v1/generate/lipsync"
        }
        val endpoint = "${config.workerBaseUrl}$pathSegment"
        val bodyJson = JSONObject()
            .put("project_id", projectId)
            .put("model_id", modelId)
            .put("payload", payload)
            .put("estimated_cost_inr", estimatedCostInr)
            .put("execute_now", true)

        return@withContext try {
            val responseJob = executeWithRetries(maxAttempts = 2) {
                val req = buildAuthorizedRequest(config.workerBaseUrl, endpoint)
                    .post(bodyJson.toString().toRequestBody(jsonMediaType))
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Tier 2 Worker HTTP ${resp.code}: ${raw.take(200)}")
                    }
                    parseWorkerJobResponse(JSONObject(raw), promptSummary, config.preferredProviderId)
                }
            } ?: throw IllegalStateException("No response from Tier 2 Worker.")

            repository.upsertJobLocal(responseJob)
            repository.syncJobToFirestore(responseJob)
            Result.success(responseJob)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun pollJobStatus(jobId: String): Result<Tier2CloudJobRecord> = withContext(Dispatchers.IO) {
        val config = repository.loadConfig()
        val existing = repository.getJobLocal(jobId)
        if (!config.isEndpointConfigured || !BackendProxyHttpTransport.isValidHttpsEndpoint(config.workerBaseUrl)) {
            return@withContext existing?.let { Result.success(it) }
                ?: Result.failure(IllegalStateException("Tier 2 Worker URL not configured and job not found locally."))
        }
        val endpoint = "${config.workerBaseUrl}/v1/jobs/$jobId"
        return@withContext try {
            val req = buildAuthorizedRequest(config.workerBaseUrl, endpoint).get().build()
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Poll failed HTTP ${resp.code}"))
                }
                val parsed = parseWorkerJobResponse(
                    JSONObject(raw),
                    existing?.promptSummary.orEmpty(),
                    config.preferredProviderId
                )
                repository.upsertJobLocal(parsed)
                repository.syncJobToFirestore(parsed)
                Result.success(parsed)
            }
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun downloadValidatedResult(
        jobId: String,
        expectedTaskType: Tier2TaskType,
        safeFileName: String
    ): Result<File> = withContext(Dispatchers.IO) {
        val config = repository.loadConfig()
        if (!config.isEndpointConfigured || !BackendProxyHttpTransport.isValidHttpsEndpoint(config.workerBaseUrl)) {
            return@withContext Result.failure(IllegalStateException("Tier 2 HTTPS Worker not configured."))
        }

        val sanitizedName = safeFileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val destFile = File(outputsRoot, sanitizedName).canonicalFile
        val canonicalRoot = outputsRoot.canonicalFile
        if (!destFile.path.startsWith(canonicalRoot.path + File.separator)) {
            return@withContext Result.failure(SecurityException("Path traversal blocked for '$safeFileName'."))
        }

        val endpoint = "${config.workerBaseUrl}/v1/jobs/$jobId/result"
        return@withContext try {
            val req = buildAuthorizedRequest(config.workerBaseUrl, endpoint).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Result download failed HTTP ${resp.code}"))
                }
                val bytes = resp.body?.bytes()
                    ?: return@withContext Result.failure(IllegalStateException("Empty result body."))

                val validation = validateDownloadedBytes(bytes, expectedTaskType)
                if (!validation.valid) {
                    return@withContext Result.failure(IllegalStateException(validation.summary))
                }

                destFile.writeBytes(bytes)
                val existing = repository.getJobLocal(jobId)
                if (existing != null) {
                    repository.upsertJobLocal(
                        existing.copy(
                            status = Tier2JobStatus.COMPLETED,
                            localOutputPath = destFile.absolutePath,
                            outputMimeType = validation.mimeType,
                            outputSizeBytes = validation.sizeBytes,
                            outputSha256 = validation.sha256,
                            validationSummary = validation.summary
                        )
                    )
                }
                Result.success(destFile)
            }
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    /**
     * Module 23: Requests real server-side HLS/DASH packaging from the Tier 2 HTTPS Worker (`/v1/ott/package-hls`).
     * Never fakes live streaming if worker/token/MP4 are unavailable.
     */
    suspend fun requestOttHlsDashPackage(
        contentId: String,
        sourceMp4Path: String?
    ): OttStreamingPackageResponse = withContext(Dispatchers.IO) {
        val config = repository.loadConfig()
        if (!config.isEndpointConfigured || !BackendProxyHttpTransport.isValidHttpsEndpoint(config.workerBaseUrl)) {
            return@withContext OttStreamingPackageResponse(
                contentId = contentId,
                packaged = false,
                hlsManifestUrlOrPath = null,
                dashManifestUrlOrPath = null,
                playbackToken = null,
                honestStatus = Tier2TruthLabel.OWNER_SETUP_REQUIRED.name,
                message = "OWNER_SETUP_REQUIRED: Configure live HTTPS Tier 2 Worker URL before cloud HLS/DASH packaging."
            )
        }
        val token = repository.loadBearerToken()
        if (token.isNullOrBlank()) {
            return@withContext OttStreamingPackageResponse(
                contentId = contentId,
                packaged = false,
                hlsManifestUrlOrPath = null,
                dashManifestUrlOrPath = null,
                playbackToken = null,
                honestStatus = Tier2TruthLabel.OWNER_SETUP_REQUIRED.name,
                message = "OWNER_SETUP_REQUIRED: Configure Bearer token before OTT HLS/DASH packaging."
            )
        }
        if (sourceMp4Path.isNullOrBlank()) {
            return@withContext OttStreamingPackageResponse(
                contentId = contentId,
                packaged = false,
                hlsManifestUrlOrPath = null,
                dashManifestUrlOrPath = null,
                playbackToken = null,
                honestStatus = "MISSING_VERIFIED_MP4",
                message = "Cannot package HLS/DASH: verified source MP4 master is missing."
            )
        }
        val endpoint = "${config.workerBaseUrl}/v1/ott/package-hls"
        val bodyJson = JSONObject()
            .put("content_id", contentId)
            .put("source_mp4_path", sourceMp4Path)
        return@withContext try {
            val req = buildAuthorizedRequest(config.workerBaseUrl, endpoint)
                .post(bodyJson.toString().toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    OttStreamingPackageResponse(
                        contentId = contentId,
                        packaged = false,
                        hlsManifestUrlOrPath = null,
                        dashManifestUrlOrPath = null,
                        playbackToken = null,
                        honestStatus = "HTTP_${resp.code}",
                        message = "OTT HLS/DASH packaging failed HTTP ${resp.code}: ${raw.take(180)}"
                    )
                } else {
                    val json = JSONObject(raw)
                    OttStreamingPackageResponse(
                        contentId = contentId,
                        packaged = json.optBoolean("packaged", false),
                        hlsManifestUrlOrPath = json.optString("hls_manifest_url").takeIf { it.isNotBlank() && it != "null" },
                        dashManifestUrlOrPath = json.optString("dash_manifest_url").takeIf { it.isNotBlank() && it != "null" },
                        playbackToken = null,
                        honestStatus = json.optString("honest_status", "PENDING"),
                        message = json.optString("message", "OTT HLS/DASH response received.")
                    )
                }
            }
        } catch (t: Throwable) {
            OttStreamingPackageResponse(
                contentId = contentId,
                packaged = false,
                hlsManifestUrlOrPath = null,
                dashManifestUrlOrPath = null,
                playbackToken = null,
                honestStatus = Tier2TruthLabel.BLOCKED.name,
                message = "OTT HLS/DASH request failed: ${t.message}"
            )
        }
    }

    /**
     * Module 23: Requests a signed HMAC-SHA256 OTT playback token (`/v1/ott/playback-token`) from the worker.
     */
    suspend fun mintOttPlaybackToken(
        contentId: String,
        userId: String,
        ttlSeconds: Int = 3600
    ): OttStreamingPackageResponse = withContext(Dispatchers.IO) {
        val config = repository.loadConfig()
        val token = repository.loadBearerToken()
        if (!config.isEndpointConfigured || !BackendProxyHttpTransport.isValidHttpsEndpoint(config.workerBaseUrl) || token.isNullOrBlank()) {
            return@withContext OttStreamingPackageResponse(
                contentId = contentId,
                packaged = false,
                hlsManifestUrlOrPath = null,
                dashManifestUrlOrPath = null,
                playbackToken = null,
                honestStatus = Tier2TruthLabel.OWNER_SETUP_REQUIRED.name,
                message = "OWNER_SETUP_REQUIRED: HTTPS worker and Bearer token required for signed playback tokens."
            )
        }
        val endpoint = "${config.workerBaseUrl}/v1/ott/playback-token"
        val bodyJson = JSONObject()
            .put("content_id", contentId)
            .put("user_id", userId)
            .put("ttl_seconds", ttlSeconds.coerceIn(60, 86_400))
        return@withContext try {
            val req = buildAuthorizedRequest(config.workerBaseUrl, endpoint)
                .post(bodyJson.toString().toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    OttStreamingPackageResponse(
                        contentId = contentId,
                        packaged = false,
                        hlsManifestUrlOrPath = null,
                        dashManifestUrlOrPath = null,
                        playbackToken = null,
                        honestStatus = "HTTP_${resp.code}",
                        message = "Playback token request failed HTTP ${resp.code}"
                    )
                } else {
                    val json = JSONObject(raw)
                    OttStreamingPackageResponse(
                        contentId = contentId,
                        packaged = true,
                        hlsManifestUrlOrPath = null,
                        dashManifestUrlOrPath = null,
                        playbackToken = json.optString("playback_token").takeIf { it.isNotBlank() && it != "null" },
                        honestStatus = json.optString("honest_status", "TOKEN_ISSUED"),
                        message = json.optString("message", "Signed OTT playback token issued.")
                    )
                }
            }
        } catch (t: Throwable) {
            OttStreamingPackageResponse(
                contentId = contentId,
                packaged = false,
                hlsManifestUrlOrPath = null,
                dashManifestUrlOrPath = null,
                playbackToken = null,
                honestStatus = Tier2TruthLabel.BLOCKED.name,
                message = "Playback token error: ${t.message}"
            )
        }
    }

    private fun buildAuthorizedRequest(configuredBaseUrl: String, targetUrl: String): Request.Builder {
        val builder = Request.Builder()
            .url(targetUrl)
            .header("Accept", "application/json")
        val token = repository.loadBearerToken()
        if (!token.isNullOrBlank() && isSameOrigin(configuredBaseUrl, targetUrl)) {
            builder.header("Authorization", "Bearer $token")
        }
        return builder
    }

    private fun isSameOrigin(baseUrl: String, targetUrl: String): Boolean {
        return try {
            val a = URI(baseUrl)
            val b = URI(targetUrl)
            a.scheme.equals("https", ignoreCase = true) &&
                b.scheme.equals("https", ignoreCase = true) &&
                a.host.equals(b.host, ignoreCase = true) &&
                effectivePort(a) == effectivePort(b)
        } catch (_: Throwable) {
            false
        }
    }

    private fun effectivePort(uri: URI): Int = if (uri.port != -1) uri.port else 443

    private suspend fun <T> executeWithRetries(maxAttempts: Int, block: () -> T): T? {
        var lastError: Throwable? = null
        repeat(maxAttempts.coerceIn(1, 3)) { attempt ->
            try {
                return block()
            } catch (t: Throwable) {
                lastError = t
                if (attempt + 1 < maxAttempts) {
                    delay(250L * (attempt + 1))
                }
            }
        }
        if (lastError != null) throw lastError!!
        return null
    }

    private fun parseWorkerJobResponse(
        json: JSONObject,
        promptSummary: String,
        defaultProviderId: String
    ): Tier2CloudJobRecord {
        return Tier2CloudJobRecord(
            jobId = json.optString("job_id", "t2_${System.currentTimeMillis()}"),
            projectId = json.optString("project_id", "default_cinema_project"),
            userId = json.optString("user_id", "owner"),
            taskType = Tier2TaskType.fromWire(json.optString("task_type")),
            modelId = json.optString("model_id"),
            promptSummary = promptSummary.ifBlank { json.optString("model_id") },
            status = Tier2JobStatus.fromWire(json.optString("status")),
            providerId = json.optString("provider_id", defaultProviderId),
            attempts = json.optInt("attempts", 1),
            maxAttempts = json.optInt("max_attempts", 3),
            outputMimeType = json.optString("output_mime_type").takeIf { it.isNotBlank() && it != "null" },
            outputSizeBytes = json.optLong("output_size_bytes", 0L),
            outputSha256 = json.optString("output_sha256").takeIf { it.isNotBlank() && it != "null" },
            validationSummary = json.optString("validation_summary").takeIf { it.isNotBlank() && it != "null" },
            fallbackRecommendation = json.optString("fallback_recommendation").takeIf { it.isNotBlank() && it != "null" },
            errorMessage = json.optString("error_message").takeIf { it.isNotBlank() && it != "null" },
            estimatedCostInr = json.optDouble("estimated_cost_inr", 0.0),
            actualCostInr = json.optDouble("actual_cost_inr", 0.0)
        )
    }

    fun currentLocalStorageUsedMb(): Double {
        var bytes = 0L
        outputsRoot.walkTopDown().forEach { f -> if (f.isFile) bytes += f.length() }
        return ((bytes / (1024.0 * 1024.0)) * 100.0).toLong() / 100.0
    }

    companion object {
        fun defaultHardenedClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()

        fun defaultFallbackFor(taskType: Tier2TaskType): String = when (taskType) {
            Tier2TaskType.IMAGE -> "TIER1_GEMINI_OR_GALLERY_FALLBACK"
            Tier2TaskType.VIDEO -> "TIER1_KEN_BURNS_MEDIA3_FALLBACK"
            Tier2TaskType.VOICE -> "TIER1_LOCAL_ANDROID_TTS"
            Tier2TaskType.LIP_SYNC -> "TIER1_VOICEOVER_WITHOUT_FAKE_LIPSYNC"
        }

        fun validateDownloadedBytes(bytes: ByteArray, taskType: Tier2TaskType): Tier2BinaryValidationResult {
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
                .joinToString("") { "%02x".format(it) }
            val size = bytes.size.toLong()
            return when (taskType) {
                Tier2TaskType.IMAGE -> {
                    val isPng = bytes.size >= 24 &&
                        bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
                        bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()
                    val isJpeg = bytes.size >= 64 &&
                        bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()
                    val pngDims = if (isPng) parsePngDimensions(bytes) else null
                    when {
                        isPng -> {
                            val dimPart = pngDims?.let { "${it.first}x${it.second}, " } ?: ""
                            Tier2BinaryValidationResult(true, "image/png", size, digest, "Validated PNG ($dimPart$size bytes)")
                        }
                        isJpeg -> Tier2BinaryValidationResult(true, "image/jpeg", size, digest, "Validated JPEG ($size bytes)")
                        else -> Tier2BinaryValidationResult(false, "application/octet-stream", size, digest, "Rejected: invalid PNG/JPEG header.")
                    }
                }
                Tier2TaskType.VIDEO, Tier2TaskType.LIP_SYNC -> {
                    val hasFtyp = bytes.size >= 512 &&
                        bytes[4] == 'f'.code.toByte() && bytes[5] == 't'.code.toByte() &&
                        bytes[6] == 'y'.code.toByte() && bytes[7] == 'p'.code.toByte()
                    if (hasFtyp) {
                        val dims = parseMp4TkhdDimensions(bytes)
                        val hasAvc = containsAsciiMarker(bytes, "avc1") || containsAsciiMarker(bytes, "avcC")
                        val dimPart = dims?.let { "${it.first}x${it.second}, " } ?: ""
                        val codecPart = if (hasAvc) "H.264/avc1, " else ""
                        Tier2BinaryValidationResult(true, "video/mp4", size, digest, "Validated ISO MP4 ftyp ($codecPart$dimPart$size bytes)")
                    } else {
                        Tier2BinaryValidationResult(false, "video/mp4", size, digest, "Rejected: missing ISO BMFF ftyp box or MP4 < 512 bytes.")
                    }
                }
                Tier2TaskType.VOICE -> {
                    val isWav = bytes.size >= 44 &&
                        bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
                        bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
                        bytes[8] == 'W'.code.toByte() && bytes[9] == 'A'.code.toByte() &&
                        bytes[10] == 'V'.code.toByte() && bytes[11] == 'E'.code.toByte()
                    if (isWav) {
                        Tier2BinaryValidationResult(true, "audio/wav", size, digest, "Validated PCM WAV ($size bytes)")
                    } else {
                        Tier2BinaryValidationResult(false, "audio/wav", size, digest, "Rejected: invalid RIFF/WAVE header.")
                    }
                }
            }
        }

        private fun parsePngDimensions(bytes: ByteArray): Pair<Int, Int>? {
            if (bytes.size < 24) return null
            if (bytes[12] != 'I'.code.toByte() || bytes[13] != 'H'.code.toByte() ||
                bytes[14] != 'D'.code.toByte() || bytes[15] != 'R'.code.toByte()
            ) return null
            val w = ((bytes[16].toInt() and 0xFF) shl 24) or
                ((bytes[17].toInt() and 0xFF) shl 16) or
                ((bytes[18].toInt() and 0xFF) shl 8) or
                (bytes[19].toInt() and 0xFF)
            val h = ((bytes[20].toInt() and 0xFF) shl 24) or
                ((bytes[21].toInt() and 0xFF) shl 16) or
                ((bytes[22].toInt() and 0xFF) shl 8) or
                (bytes[23].toInt() and 0xFF)
            return if (w > 0 && h > 0) w to h else null
        }

        private fun parseMp4TkhdDimensions(bytes: ByteArray): Pair<Int, Int>? {
            val scanLimit = minOf(bytes.size, 256 * 1024)
            var i = 0
            while (i <= scanLimit - 88) {
                if (bytes[i] == 't'.code.toByte() && bytes[i + 1] == 'k'.code.toByte() &&
                    bytes[i + 2] == 'h'.code.toByte() && bytes[i + 3] == 'd'.code.toByte()
                ) {
                    val version = bytes[i + 4].toInt() and 0xFF
                    val offset = if (version == 1) i + 92 else i + 80
                    if (offset + 8 <= scanLimit) {
                        val rawW = ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)
                        val rawH = ((bytes[offset + 4].toInt() and 0xFF) shl 8) or (bytes[offset + 5].toInt() and 0xFF)
                        if (rawW in 64..8192 && rawH in 64..8192) {
                            return rawW to rawH
                        }
                    }
                }
                i++
            }
            return null
        }

        private fun containsAsciiMarker(bytes: ByteArray, marker: String): Boolean {
            val m = marker.toByteArray(Charsets.US_ASCII)
            val limit = minOf(bytes.size, 256 * 1024) - m.size
            for (idx in 0..limit) {
                var match = true
                for (j in m.indices) {
                    if (bytes[idx + j] != m[j]) {
                        match = false
                        break
                    }
                }
                if (match) return true
            }
            return false
        }
    }
}
