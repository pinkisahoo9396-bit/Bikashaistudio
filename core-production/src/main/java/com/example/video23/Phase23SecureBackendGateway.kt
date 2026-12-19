package com.example.video23

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.util.ArrayDeque
import java.util.concurrent.TimeUnit

private const val TAG = "Phase23SecureBackend"

data class BackendHttpResponse(
    val httpCode: Int,
    val body: String,
    val latencyMs: Long = 0L,
    val transportError: String? = null,
    val isTimedOut: Boolean = false
)

data class VerifiedDownloadedVideo(
    val file: File,
    val fileSizeBytes: Long
)

/**
 * Security boundary between the Android client and the trusted video generation backend.
 *
 * Security Invariants:
 * - Zero third-party API secrets exist in the Android client, APK, BuildConfig, or logs.
 * - All requests require HTTPS and validated public hosts (rejecting loopback, private RFC1918,
 *   link-local metadata IPs, and placeholder domains).
 * - Authenticated via Firebase Auth ID token + Firebase App Check token when configured.
 * - Client-side sliding-window rate limiter prevents accidental request bursts or runaway paid calls.
 */
interface SecureVideoBackendGateway {
    fun currentConfig(): SecureBackendConfiguration
    fun updateConfig(config: SecureBackendConfiguration)
    fun isBackendConfigured(): Boolean
    fun validateBackendUrl(url: String): String?
    fun checkRateLimit(): Boolean
    suspend fun getProviderHealth(providerId: String): BackendHttpResponse
    suspend fun submitProviderJob(
        providerId: String,
        modelId: String,
        officialEndpointPath: String,
        providerPayload: JSONObject,
        extraHeaders: Map<String, String> = emptyMap(),
        idempotencyKey: String,
        userApprovedPaid: Boolean
    ): BackendHttpResponse

    suspend fun pollProviderJob(
        providerId: String,
        modelId: String,
        providerJobId: String,
        officialPollPath: String,
        extraHeaders: Map<String, String> = emptyMap()
    ): BackendHttpResponse

    suspend fun cancelProviderJob(
        providerId: String,
        providerJobId: String,
        officialCancelPath: String,
        extraHeaders: Map<String, String> = emptyMap()
    ): BackendHttpResponse

    suspend fun downloadVerifiedMp4(
        remoteVideoUrl: String,
        projectId: String,
        assetId: String
    ): Result<VerifiedDownloadedVideo>
}

interface ClientAuthTokenProvider {
    suspend fun fetchFirebaseIdToken(): String?
    suspend fun fetchAppCheckToken(): String?
    fun isUserSignedIn(): Boolean
}

class FirebaseClientAuthTokenProvider(
    private val context: Context,
    private val firebaseAppProvider: () -> FirebaseApp? = {
        runCatching { FirebaseApp.getApps(context).firstOrNull() }.getOrNull()
    }
) : ClientAuthTokenProvider {

    override fun isUserSignedIn(): Boolean {
        val app = firebaseAppProvider() ?: return false
        return runCatching { FirebaseAuth.getInstance(app).currentUser != null }.getOrDefault(false)
    }

    override suspend fun fetchFirebaseIdToken(): String? {
        val app = firebaseAppProvider() ?: return null
        return runCatching {
            val user = FirebaseAuth.getInstance(app).currentUser ?: return null
            user.getIdToken(false).await().token
        }.getOrNull()
    }

    override suspend fun fetchAppCheckToken(): String? {
        val app = firebaseAppProvider() ?: return null
        return runCatching {
            FirebaseAppCheck.getInstance(app).getAppCheckToken(false).await().token
        }.getOrNull()
    }
}

/**
 * Production OkHttp3 implementation of [SecureVideoBackendGateway].
 * Uses strict HTTPS + SSRF checks, Firebase Auth + App Check headers, sliding-window rate limiting,
 * and MP4 ISO-BMFF `ftyp` verification on downloaded clips.
 */
class HttpsSecureVideoBackendGateway(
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
) : SecureVideoBackendGateway {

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
            return "Trusted backend proxy URL is not configured."
        }
        val parsed = clean.toHttpUrlOrNull()
            ?: return "Backend URL is not a valid URL."
        if (!parsed.isHttps) {
            return "Backend URL must use HTTPS."
        }
        val host = parsed.host.lowercase()
        if (host.contains("example.com") || host.contains("example.org") || host.contains("your-") || host.contains("placeholder")) {
            return "Backend URL cannot use a placeholder domain."
        }
        if (!allowLoopbackForLocalTest) {
            if (host == "localhost" || host == "127.0.0.1" || host == "::1" || host == "0.0.0.0") {
                return "Loopback host is blocked for production backend security."
            }
            if (isBlockedPrivateOrMetadataHost(host)) {
                return "Private network or cloud metadata host is blocked."
            }
        }
        return null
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

    override suspend fun getProviderHealth(providerId: String): BackendHttpResponse = withContext(Dispatchers.IO) {
        val urlErr = validateBackendUrl(config.backendBaseUrl)
        if (urlErr != null) {
            return@withContext BackendHttpResponse(httpCode = 0, body = "", transportError = urlErr)
        }
        val authHeaders = buildAuthHeaders() ?: return@withContext BackendHttpResponse(
            httpCode = 401,
            body = """{"error":"Firebase authentication is required before contacting the video backend."}"""
        )
        val url = "${config.backendBaseUrl.trimEnd('/')}/v1/video/providers/${sanitizePathSegment(providerId)}/status"
        executeRequest(
            Request.Builder()
                .url(url)
                .get()
                .applyHeaders(authHeaders)
                .build()
        )
    }

    override suspend fun submitProviderJob(
        providerId: String,
        modelId: String,
        officialEndpointPath: String,
        providerPayload: JSONObject,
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
                body = """{"error":"Paid generation requires explicit user cost approval."}"""
            )
        }
        if (!checkRateLimit()) {
            return@withContext BackendHttpResponse(
                httpCode = 429,
                body = """{"error":"Client rate limit exceeded (${config.maxRequestsPerMinute}/min). Please wait before submitting another job."}"""
            )
        }
        val authHeaders = buildAuthHeaders() ?: return@withContext BackendHttpResponse(
            httpCode = 401,
            body = """{"error":"Firebase authentication is required to submit video generation jobs."}"""
        )

        val envelope = JSONObject().apply {
            put("providerId", providerId)
            put("modelId", modelId)
            put("officialEndpointPath", officialEndpointPath)
            put("idempotencyKey", idempotencyKey)
            put("userApprovedPaid", userApprovedPaid)
            put("providerPayload", providerPayload)
        }
        val safeExtraHeaders = filterSafeNonSecretHeaders(extraHeaders)
        val url = "${config.backendBaseUrl.trimEnd('/')}/v1/video/providers/${sanitizePathSegment(providerId)}/submit"
        executeRequest(
            Request.Builder()
                .url(url)
                .post(envelope.toString().toRequestBody(JSON_MEDIA_TYPE))
                .applyHeaders(authHeaders)
                .applyHeaders(safeExtraHeaders)
                .addHeader("X-Idempotency-Key", idempotencyKey)
                .build()
        )
    }

    override suspend fun pollProviderJob(
        providerId: String,
        modelId: String,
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
            body = """{"error":"Firebase authentication is required to poll video jobs."}"""
        )
        val envelope = JSONObject().apply {
            put("providerId", providerId)
            put("modelId", modelId)
            put("providerJobId", providerJobId)
            put("officialPollPath", officialPollPath)
        }
        val url = "${config.backendBaseUrl.trimEnd('/')}/v1/video/providers/${sanitizePathSegment(providerId)}/poll"
        executeRequest(
            Request.Builder()
                .url(url)
                .post(envelope.toString().toRequestBody(JSON_MEDIA_TYPE))
                .applyHeaders(authHeaders)
                .applyHeaders(filterSafeNonSecretHeaders(extraHeaders))
                .build()
        )
    }

    override suspend fun cancelProviderJob(
        providerId: String,
        providerJobId: String,
        officialCancelPath: String,
        extraHeaders: Map<String, String>
    ): BackendHttpResponse = withContext(Dispatchers.IO) {
        val urlErr = validateBackendUrl(config.backendBaseUrl)
        if (urlErr != null) {
            return@withContext BackendHttpResponse(httpCode = 0, body = "", transportError = urlErr)
        }
        val authHeaders = buildAuthHeaders() ?: return@withContext BackendHttpResponse(
            httpCode = 401,
            body = """{"error":"Firebase authentication is required to cancel video jobs."}"""
        )
        val envelope = JSONObject().apply {
            put("providerId", providerId)
            put("providerJobId", providerJobId)
            put("officialCancelPath", officialCancelPath)
        }
        val url = "${config.backendBaseUrl.trimEnd('/')}/v1/video/providers/${sanitizePathSegment(providerId)}/cancel"
        executeRequest(
            Request.Builder()
                .url(url)
                .post(envelope.toString().toRequestBody(JSON_MEDIA_TYPE))
                .applyHeaders(authHeaders)
                .applyHeaders(filterSafeNonSecretHeaders(extraHeaders))
                .build()
        )
    }

    override suspend fun downloadVerifiedMp4(
        remoteVideoUrl: String,
        projectId: String,
        assetId: String
    ): Result<VerifiedDownloadedVideo> = withContext(Dispatchers.IO) {
        val urlErr = validateBackendUrl(remoteVideoUrl)
        if (urlErr != null) {
            return@withContext Result.failure(IllegalArgumentException("Rejected unsafe video download URL: $urlErr"))
        }
        val safeProject = sanitizePathSegment(projectId)
        val safeAsset = sanitizePathSegment(assetId)
        try {
            val request = Request.Builder()
                .url(remoteVideoUrl.trim())
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IOException("Video download failed with HTTP ${response.code}.")
                    )
                }
                val bytes = response.body?.bytes()
                    ?: return@withContext Result.failure(IOException("Video download returned empty body."))
                if (!isValidMp4Container(bytes)) {
                    return@withContext Result.failure(
                        IllegalStateException("Downloaded payload failed MP4 container integrity verification (missing ftyp box).")
                    )
                }
                val baseDir = File(context.filesDir, "phase23_video_vault/$safeProject").apply { mkdirs() }
                val target = File(baseDir, "${safeAsset}.mp4").canonicalFile
                val canonicalBase = baseDir.canonicalFile.path + File.separator
                if (!target.path.startsWith(canonicalBase)) {
                    return@withContext Result.failure(SecurityException("Resolved asset path escaped project vault directory."))
                }
                FileOutputStream(target).use { it.write(bytes) }
                Result.success(VerifiedDownloadedVideo(file = target, fileSizeBytes = target.length()))
            }
        } catch (t: Exception) {
            Log.e(TAG, "Failed downloading verified MP4 for asset $safeAsset", t)
            Result.failure(t)
        }
    }

    private suspend fun buildAuthHeaders(): Map<String, String>? {
        val headers = linkedMapOf("Accept" to "application/json")
        if (config.requireFirebaseAuth) {
            val idToken = tokenProvider.fetchFirebaseIdToken()
            if (idToken.isNullOrBlank()) {
                return null
            }
            headers["Authorization"] = "Bearer $idToken"
        }
        if (config.requireAppCheck) {
            val appCheckToken = tokenProvider.fetchAppCheckToken()
            if (!appCheckToken.isNullOrBlank()) {
                headers["X-Firebase-AppCheck"] = appCheckToken
            }
        }
        return headers
    }

    private fun executeRequest(request: Request): BackendHttpResponse {
        val start = clockMs()
        return try {
            httpClient.newCall(request).execute().use { response ->
                val elapsed = (clockMs() - start).coerceAtLeast(0L)
                val body = response.body?.string().orEmpty()
                BackendHttpResponse(
                    httpCode = response.code,
                    body = body,
                    latencyMs = elapsed
                )
            }
        } catch (e: SocketTimeoutException) {
            BackendHttpResponse(
                httpCode = 408,
                body = "",
                latencyMs = (clockMs() - start).coerceAtLeast(0L),
                transportError = "Request timed out while contacting trusted video backend.",
                isTimedOut = true
            )
        } catch (e: IOException) {
            BackendHttpResponse(
                httpCode = 0,
                body = "",
                latencyMs = (clockMs() - start).coerceAtLeast(0L),
                transportError = "Network error contacting trusted video backend: ${e.localizedMessage ?: e.javaClass.simpleName}"
            )
        } catch (e: Exception) {
            BackendHttpResponse(
                httpCode = 0,
                body = "",
                latencyMs = (clockMs() - start).coerceAtLeast(0L),
                transportError = "Unexpected transport error: ${e.localizedMessage ?: e.javaClass.simpleName}"
            )
        }
    }

    private fun Request.Builder.applyHeaders(headers: Map<String, String>): Request.Builder {
        headers.forEach { (k, v) -> addHeader(k, v) }
        return this
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val FORBIDDEN_SECRET_HEADERS = setOf("authorization", "x-goog-api-key", "x-api-key", "api-key")

        fun filterSafeNonSecretHeaders(headers: Map<String, String>): Map<String, String> {
            return headers.filterKeys { key -> key.lowercase() !in FORBIDDEN_SECRET_HEADERS }
        }

        fun sanitizePathSegment(raw: String): String {
            val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            return cleaned.ifBlank { "default" }.take(64)
        }

        /**
         * Verifies a real ISO Base Media File Format (MP4/MOV) `ftyp` header box so fake or HTML
         * error payloads are never accepted as valid video files.
         */
        fun isValidMp4Container(bytes: ByteArray): Boolean {
            if (bytes.size < 12) return false
            return bytes[4] == 'f'.code.toByte() &&
                bytes[5] == 't'.code.toByte() &&
                bytes[6] == 'y'.code.toByte() &&
                bytes[7] == 'p'.code.toByte()
        }

        fun isBlockedPrivateOrMetadataHost(host: String): Boolean {
            val h = host.lowercase()
            if (h == "169.254.169.254" || h == "metadata.google.internal" || h.endsWith(".internal") || h.endsWith(".local")) {
                return true
            }
            val numericIpv4 = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$").matches(h)
            if (numericIpv4) {
                return runCatching {
                    val addr = InetAddress.getByName(h)
                    addr.isLoopbackAddress || addr.isSiteLocalAddress || addr.isLinkLocalAddress || addr.isAnyLocalAddress
                }.getOrDefault(true)
            }
            return false
        }
    }
}
