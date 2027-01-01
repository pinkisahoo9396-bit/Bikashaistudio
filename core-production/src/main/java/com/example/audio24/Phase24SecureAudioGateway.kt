package com.example.audio24

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.example.video23.BackendHttpResponse
import com.example.video23.ClientAuthTokenProvider
import com.example.video23.FirebaseClientAuthTokenProvider
import com.example.video23.HttpsSecureVideoBackendGateway
import com.example.video23.SecureBackendConfiguration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.ArrayDeque
import java.util.UUID
import java.util.concurrent.TimeUnit

private const val TAG = "Phase24SecureAudioGw"

data class VerifiedImportedAudio(
    val localFile: File,
    val formatLabel: String,
    val fileSizeBytes: Long,
    val durationMs: Long
)

data class AudioExportOutcome(
    val success: Boolean,
    val exportedPathOrUri: String?,
    val displayLocation: String?,
    val fileSizeBytes: Long,
    val message: String
)

/**
 * Zero-secrets HTTPS security boundary for Phase 24 cloud voice, music, and lip-sync providers.
 *
 * Security Invariants:
 * - Zero third-party API keys in APK, BuildConfig, Room, or logs.
 * - Strict HTTPS + public host validation (blocks HTTP, loopback, RFC1918, link-local metadata, placeholders).
 * - Strips forbidden secret headers (`Authorization`, `X-API-Key`, `xi-api-key`, `X-Goog-Api-Key`).
 * - Requires explicit `userApprovedPaid == true` before any paid cloud submission.
 * - Verifies binary audio headers (WAV/MP3/M4A/OGG/FLAC) and MP4 (`ftyp`) before accepting downloaded/imported media.
 */
interface SecureAudioBackendGateway {
    fun currentConfig(): SecureBackendConfiguration
    fun updateConfig(config: SecureBackendConfiguration)
    fun isBackendConfigured(): Boolean
    fun validateBackendUrl(url: String): String?
    fun checkRateLimit(): Boolean
    suspend fun getAudioProviderHealth(providerId: String): BackendHttpResponse
    suspend fun submitAudioJob(
        providerId: String,
        jobType: Phase24AudioJobType,
        officialEndpointPath: String,
        payload: JSONObject,
        extraHeaders: Map<String, String> = emptyMap(),
        idempotencyKey: String,
        userApprovedPaid: Boolean
    ): BackendHttpResponse

    suspend fun pollAudioJob(
        providerId: String,
        providerJobId: String,
        officialPollPath: String,
        extraHeaders: Map<String, String> = emptyMap()
    ): BackendHttpResponse

    suspend fun downloadVerifiedAudio(
        remoteAudioUrl: String,
        projectId: String,
        assetId: String,
        preferredExtension: String = "wav"
    ): Result<VerifiedImportedAudio>

    suspend fun downloadVerifiedLipSyncMp4(
        remoteVideoUrl: String,
        projectId: String,
        sessionId: String
    ): Result<File>

    suspend fun importLicensedAudioFromUri(
        sourceUri: Uri,
        projectId: String,
        labelPrefix: String
    ): Result<VerifiedImportedAudio>

    suspend fun exportVerifiedAudioToDeviceMusic(
        sourceAudioFile: File,
        displayName: String
    ): AudioExportOutcome
}

class HttpsSecureAudioBackendGateway(
    private val context: Context,
    initialConfig: SecureBackendConfiguration = SecureBackendConfiguration(),
    private val tokenProvider: ClientAuthTokenProvider = FirebaseClientAuthTokenProvider(context),
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build(),
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val allowLoopbackForLocalTest: Boolean = false
) : SecureAudioBackendGateway {

    @Volatile
    private var config: SecureBackendConfiguration = initialConfig

    private val requestTimestamps = ArrayDeque<Long>()

    override fun currentConfig(): SecureBackendConfiguration = config

    override fun updateConfig(config: SecureBackendConfiguration) {
        this.config = config
    }

    override fun isBackendConfigured(): Boolean = validateBackendUrl(config.backendBaseUrl) == null

    override fun validateBackendUrl(url: String): String? {
        val clean = url.trim()
        if (clean.isEmpty()) {
            return "Trusted audio backend proxy URL is not configured."
        }
        val helper = HttpsSecureVideoBackendGateway(
            context = context,
            initialConfig = config,
            tokenProvider = tokenProvider,
            httpClient = httpClient,
            clockMs = clockMs,
            allowLoopbackForLocalTest = allowLoopbackForLocalTest
        )
        return helper.validateBackendUrl(clean)
    }

    @Synchronized
    override fun checkRateLimit(): Boolean {
        val now = clockMs()
        val windowStart = now - 60_000L
        while (requestTimestamps.isNotEmpty() && requestTimestamps.first() < windowStart) {
            requestTimestamps.removeFirst()
        }
        val limit = config.maxRequestsPerMinute.coerceAtLeast(1)
        if (requestTimestamps.size >= limit) return false
        requestTimestamps.addLast(now)
        return true
    }

    override suspend fun getAudioProviderHealth(providerId: String): BackendHttpResponse =
        withContext(Dispatchers.IO) {
            val urlErr = validateBackendUrl(config.backendBaseUrl)
            if (urlErr != null) {
                return@withContext BackendHttpResponse(httpCode = 0, body = "", transportError = urlErr)
            }
            val authHeaders = buildAuthHeaders() ?: return@withContext BackendHttpResponse(
                httpCode = 401,
                body = """{"error":"Firebase authentication is required before contacting the trusted audio backend."}"""
            )
            val url = "${config.backendBaseUrl.trimEnd('/')}/v1/audio/providers/${sanitizeSegment(providerId)}/status"
            executeRequest(
                Request.Builder()
                    .url(url)
                    .get()
                    .applyHeaders(authHeaders)
                    .build()
            )
        }

    override suspend fun submitAudioJob(
        providerId: String,
        jobType: Phase24AudioJobType,
        officialEndpointPath: String,
        payload: JSONObject,
        extraHeaders: Map<String, String>,
        idempotencyKey: String,
        userApprovedPaid: Boolean
    ): BackendHttpResponse = withContext(Dispatchers.IO) {
        val urlErr = validateBackendUrl(config.backendBaseUrl)
        if (urlErr != null) {
            return@withContext BackendHttpResponse(httpCode = 0, body = "", transportError = urlErr)
        }
        if (!userApprovedPaid) {
            return@withContext BackendHttpResponse(
                httpCode = 400,
                body = """{"error":"Paid cloud audio generation requires explicit user cost approval."}"""
            )
        }
        if (!checkRateLimit()) {
            return@withContext BackendHttpResponse(
                httpCode = 429,
                body = """{"error":"Client rate limit exceeded (${config.maxRequestsPerMinute}/min)."}"""
            )
        }
        val authHeaders = buildAuthHeaders() ?: return@withContext BackendHttpResponse(
            httpCode = 401,
            body = """{"error":"Firebase authentication is required to submit audio jobs."}"""
        )

        val envelope = JSONObject().apply {
            put("providerId", providerId)
            put("jobType", jobType.name)
            put("officialEndpointPath", officialEndpointPath)
            put("idempotencyKey", idempotencyKey)
            put("userApprovedPaid", userApprovedPaid)
            put("payload", payload)
        }
        val url = "${config.backendBaseUrl.trimEnd('/')}/v1/audio/providers/${sanitizeSegment(providerId)}/submit"
        executeRequest(
            Request.Builder()
                .url(url)
                .post(envelope.toString().toRequestBody(JSON_MEDIA_TYPE))
                .applyHeaders(authHeaders)
                .applyHeaders(filterSafeNonSecretHeaders(extraHeaders))
                .addHeader("X-Idempotency-Key", idempotencyKey)
                .build()
        )
    }

    override suspend fun pollAudioJob(
        providerId: String,
        providerJobId: String,
        officialPollPath: String,
        extraHeaders: Map<String, String>
    ): BackendHttpResponse = withContext(Dispatchers.IO) {
        val urlErr = validateBackendUrl(config.backendBaseUrl)
        if (urlErr != null) {
            return@withContext BackendHttpResponse(httpCode = 0, body = "", transportError = urlErr)
        }
        val authHeaders = buildAuthHeaders() ?: return@withContext BackendHttpResponse(
            httpCode = 401,
            body = """{"error":"Firebase authentication is required to poll audio jobs."}"""
        )
        val envelope = JSONObject().apply {
            put("providerId", providerId)
            put("providerJobId", providerJobId)
            put("officialPollPath", officialPollPath)
        }
        val url = "${config.backendBaseUrl.trimEnd('/')}/v1/audio/providers/${sanitizeSegment(providerId)}/poll"
        executeRequest(
            Request.Builder()
                .url(url)
                .post(envelope.toString().toRequestBody(JSON_MEDIA_TYPE))
                .applyHeaders(authHeaders)
                .applyHeaders(filterSafeNonSecretHeaders(extraHeaders))
                .build()
        )
    }

    override suspend fun downloadVerifiedAudio(
        remoteAudioUrl: String,
        projectId: String,
        assetId: String,
        preferredExtension: String
    ): Result<VerifiedImportedAudio> = withContext(Dispatchers.IO) {
        val urlErr = validateBackendUrl(remoteAudioUrl)
        if (urlErr != null) {
            return@withContext Result.failure(IllegalArgumentException("Rejected unsafe audio URL: $urlErr"))
        }
        val safeProject = sanitizeSegment(projectId)
        val safeAsset = sanitizeSegment(assetId)
        try {
            val request = Request.Builder().url(remoteAudioUrl.trim()).get().build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IOException("Audio download failed with HTTP ${response.code}."))
                }
                val bytes = response.body?.bytes()
                    ?: return@withContext Result.failure(IOException("Audio download returned empty response body."))
                val detected = AudioContainerValidator.detectContainerFormat(bytes)
                    ?: return@withContext Result.failure(
                        IllegalStateException("Downloaded audio failed container verification (not valid WAV/MP3/M4A/OGG/FLAC).")
                    )
                val ext = when (detected) {
                    "WAV" -> "wav"
                    "MP3" -> "mp3"
                    "M4A" -> "m4a"
                    "OGG" -> "ogg"
                    "FLAC" -> "flac"
                    else -> preferredExtension.lowercase().takeIf { AudioContainerValidator.isSupportedExtension(it) } ?: "wav"
                }
                val baseDir = File(context.filesDir, "phase24_audio_vault/$safeProject/generated").apply { mkdirs() }
                val target = File(baseDir, "${safeAsset}.$ext").canonicalFile
                val canonicalBase = baseDir.canonicalFile.path + File.separator
                if (!target.path.startsWith(canonicalBase)) {
                    return@withContext Result.failure(SecurityException("Resolved audio path escaped project vault."))
                }
                FileOutputStream(target).use { it.write(bytes) }
                val inspected = AudioContainerValidator.inspectFile(target)
                Result.success(
                    VerifiedImportedAudio(
                        localFile = target,
                        formatLabel = inspected.formatLabel,
                        fileSizeBytes = inspected.fileSizeBytes,
                        durationMs = inspected.durationMs
                    )
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed downloading verified audio $safeAsset", e)
            Result.failure(e)
        }
    }

    override suspend fun downloadVerifiedLipSyncMp4(
        remoteVideoUrl: String,
        projectId: String,
        sessionId: String
    ): Result<File> = withContext(Dispatchers.IO) {
        val urlErr = validateBackendUrl(remoteVideoUrl)
        if (urlErr != null) {
            return@withContext Result.failure(IllegalArgumentException("Rejected unsafe lip-sync video URL: $urlErr"))
        }
        val safeProject = sanitizeSegment(projectId)
        val safeSession = sanitizeSegment(sessionId)
        try {
            val request = Request.Builder().url(remoteVideoUrl.trim()).get().build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IOException("Lip-sync video download failed with HTTP ${response.code}."))
                }
                val bytes = response.body?.bytes()
                    ?: return@withContext Result.failure(IOException("Lip-sync video download returned empty body."))
                if (!HttpsSecureVideoBackendGateway.isValidMp4Container(bytes)) {
                    return@withContext Result.failure(
                        IllegalStateException("Downloaded lip-sync output failed MP4 container verification (missing ftyp box).")
                    )
                }
                val baseDir = File(context.filesDir, "phase24_audio_vault/$safeProject/lipsync").apply { mkdirs() }
                val target = File(baseDir, "${safeSession}.mp4").canonicalFile
                val canonicalBase = baseDir.canonicalFile.path + File.separator
                if (!target.path.startsWith(canonicalBase)) {
                    return@withContext Result.failure(SecurityException("Resolved lip-sync path escaped project vault."))
                }
                FileOutputStream(target).use { it.write(bytes) }
                Result.success(target)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed downloading lip-sync MP4 for $safeSession", e)
            Result.failure(e)
        }
    }

    override suspend fun importLicensedAudioFromUri(
        sourceUri: Uri,
        projectId: String,
        labelPrefix: String
    ): Result<VerifiedImportedAudio> = withContext(Dispatchers.IO) {
        try {
            val bytes = if (sourceUri.scheme == "file") {
                val f = File(sourceUri.path ?: return@withContext Result.failure(IllegalArgumentException("Invalid file URI.")))
                if (!f.exists()) return@withContext Result.failure(IOException("Selected audio file does not exist."))
                if (f.length() > MAX_IMPORT_BYTES) {
                    return@withContext Result.failure(IllegalArgumentException("Audio file exceeds 50 MB import limit."))
                }
                f.readBytes()
            } else {
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    val out = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    var totalRead = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        totalRead += read
                        if (totalRead > MAX_IMPORT_BYTES) {
                            return@withContext Result.failure(IllegalArgumentException("Audio file exceeds 50 MB import limit."))
                        }
                        out.write(buffer, 0, read)
                    }
                    out.toByteArray()
                } ?: return@withContext Result.failure(IOException("Unable to read selected audio URI."))
            }

            val detected = AudioContainerValidator.detectContainerFormat(bytes)
                ?: return@withContext Result.failure(
                    IllegalArgumentException("Selected file is not a valid WAV, MP3, M4A, OGG, or FLAC audio file.")
                )
            val ext = detected.lowercase()
            val safeProject = sanitizeSegment(projectId)
            val safePrefix = sanitizeSegment(labelPrefix)
            val baseDir = File(context.filesDir, "phase24_audio_vault/$safeProject/imported").apply { mkdirs() }
            val fileName = "${safePrefix}_${UUID.randomUUID().toString().take(8)}.$ext"
            val target = File(baseDir, fileName).canonicalFile
            val canonicalBase = baseDir.canonicalFile.path + File.separator
            if (!target.path.startsWith(canonicalBase)) {
                return@withContext Result.failure(SecurityException("Imported audio path escaped project vault."))
            }
            FileOutputStream(target).use { it.write(bytes) }
            val inspected = AudioContainerValidator.inspectFile(target)
            Result.success(
                VerifiedImportedAudio(
                    localFile = target,
                    formatLabel = inspected.formatLabel,
                    fileSizeBytes = inspected.fileSizeBytes,
                    durationMs = inspected.durationMs
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Licensed audio import failed", e)
            Result.failure(e)
        }
    }

    override suspend fun exportVerifiedAudioToDeviceMusic(
        sourceAudioFile: File,
        displayName: String
    ): AudioExportOutcome = withContext(Dispatchers.IO) {
        val inspected = AudioContainerValidator.inspectFile(sourceAudioFile)
        if (!inspected.isValidAudioContainer) {
            return@withContext AudioExportOutcome(
                success = false,
                exportedPathOrUri = null,
                displayLocation = null,
                fileSizeBytes = 0L,
                message = "Export blocked: ${inspected.detail}"
            )
        }

        val ext = inspected.formatLabel.lowercase()
        val mime = when (inspected.formatLabel) {
            "WAV" -> "audio/wav"
            "MP3" -> "audio/mpeg"
            "M4A" -> "audio/mp4"
            "OGG" -> "audio/ogg"
            "FLAC" -> "audio/flac"
            else -> "audio/wav"
        }
        val cleanDisplay = sanitizeSegment(displayName).let {
            if (it.endsWith(".$ext", ignoreCase = true)) it else "$it.$ext"
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val relativePath = "${Environment.DIRECTORY_MUSIC}/BikashAIStudio"
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, cleanDisplay)
                put(MediaStore.Audio.Media.MIME_TYPE, mime)
                put(MediaStore.Audio.Media.RELATIVE_PATH, relativePath)
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val uri = runCatching { resolver.insert(collection, values) }.getOrNull()
            if (uri != null) {
                val written = runCatching {
                    resolver.openOutputStream(uri)?.use { out ->
                        FileInputStream(sourceAudioFile).use { input -> input.copyTo(out) }
                    } ?: error("Null MediaStore output stream")
                    resolver.update(uri, ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }, null, null)
                }
                if (written.isSuccess) {
                    return@withContext AudioExportOutcome(
                        success = true,
                        exportedPathOrUri = uri.toString(),
                        displayLocation = "$relativePath/$cleanDisplay",
                        fileSizeBytes = sourceAudioFile.length(),
                        message = "Exported verified ${inspected.formatLabel} audio to $relativePath/$cleanDisplay."
                    )
                } else {
                    runCatching { resolver.delete(uri, null, null) }
                }
            }
        }

        // App-private scoped export fallback when MediaStore is unavailable (e.g. headless/JVM or older API)
        val exportDir = File(context.filesDir, "phase24_exports").apply { mkdirs() }
        val target = File(exportDir, cleanDisplay)
        sourceAudioFile.copyTo(target, overwrite = true)
        AudioExportOutcome(
            success = true,
            exportedPathOrUri = target.absolutePath,
            displayLocation = "App Vault / phase24_exports/$cleanDisplay",
            fileSizeBytes = target.length(),
            message = "Exported verified ${inspected.formatLabel} audio to ${target.name} (${target.length()} bytes)."
        )
    }

    private suspend fun buildAuthHeaders(): Map<String, String>? {
        val headers = linkedMapOf("Accept" to "application/json")
        if (config.requireFirebaseAuth) {
            val idToken = tokenProvider.fetchFirebaseIdToken()
            if (idToken.isNullOrBlank()) return null
            headers["Authorization"] = "Bearer $idToken"
        }
        if (config.requireAppCheck) {
            val appCheck = tokenProvider.fetchAppCheckToken()
            if (!appCheck.isNullOrBlank()) {
                headers["X-Firebase-AppCheck"] = appCheck
            }
        }
        return headers
    }

    private fun executeRequest(request: Request): BackendHttpResponse {
        val start = clockMs()
        return try {
            httpClient.newCall(request).execute().use { response ->
                BackendHttpResponse(
                    httpCode = response.code,
                    body = response.body?.string().orEmpty(),
                    latencyMs = (clockMs() - start).coerceAtLeast(0L)
                )
            }
        } catch (_: SocketTimeoutException) {
            BackendHttpResponse(
                httpCode = 408,
                body = "",
                latencyMs = (clockMs() - start).coerceAtLeast(0L),
                transportError = "Timed out contacting trusted audio backend.",
                isTimedOut = true
            )
        } catch (e: IOException) {
            BackendHttpResponse(
                httpCode = 0,
                body = "",
                latencyMs = (clockMs() - start).coerceAtLeast(0L),
                transportError = "Network error contacting trusted audio backend: ${e.localizedMessage ?: e.javaClass.simpleName}"
            )
        } catch (e: Exception) {
            BackendHttpResponse(
                httpCode = 0,
                body = "",
                latencyMs = (clockMs() - start).coerceAtLeast(0L),
                transportError = "Unexpected audio backend error: ${e.localizedMessage ?: e.javaClass.simpleName}"
            )
        }
    }

    private fun Request.Builder.applyHeaders(headers: Map<String, String>): Request.Builder {
        headers.forEach { (k, v) -> addHeader(k, v) }
        return this
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private const val MAX_IMPORT_BYTES = 50L * 1024L * 1024L
        private val FORBIDDEN_SECRET_HEADERS = setOf(
            "authorization",
            "x-api-key",
            "xi-api-key",
            "x-goog-api-key",
            "api-key",
            "openai-api-key"
        )

        fun filterSafeNonSecretHeaders(headers: Map<String, String>): Map<String, String> =
            headers.filterKeys { it.lowercase() !in FORBIDDEN_SECRET_HEADERS }

        fun sanitizeSegment(raw: String): String =
            raw.trim().replace(Regex("[^a-zA-Z0-9._\\-]"), "_").ifBlank { "audio" }.take(64)
    }
}
