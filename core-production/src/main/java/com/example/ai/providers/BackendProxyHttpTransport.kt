package com.example.ai.providers

import android.content.Context
import android.util.Base64
import com.example.data.models.ProviderGenerationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

enum class HttpConnectivityState {
    CONNECTED,
    NOT_CONFIGURED,
    FAILED,
    UNAVAILABLE
}

data class ConnectivityProbeResult(
    val state: HttpConnectivityState,
    val httpCode: Int? = null,
    val latencyMs: Long = 0L,
    val message: String,
    val discoveredCapabilities: List<String> = emptyList()
)

/**
 * BackendProxyHttpTransport
 *
 * Real OkHttp3 transport layer for authorized third-party AI provider HTTPS backend proxies.
 * Zero mock delays, zero fake byte containers, zero hardcoded endpoints or credentials.
 */
object BackendProxyHttpTransport {

    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    @Volatile
    private var sharedClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    fun defaultClient(): OkHttpClient = sharedClient

    /**
     * Allows unit/Robolectric tests to inject an OkHttpClient configured with an Interceptor
     * or custom timeouts while keeping zero production behavior altered.
     */
    fun overrideClientForTesting(client: OkHttpClient?) {
        sharedClient = client ?: OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    fun isValidHttpsEndpoint(url: String?): Boolean {
        val clean = url?.trim().orEmpty()
        if (!clean.startsWith("https://", ignoreCase = true) || clean.length <= "https://".length) {
            return false
        }
        val parsed = runCatching { java.net.URI(clean) }.getOrNull() ?: return false
        val host = parsed.host?.lowercase()?.trim() ?: return false
        if (host.isBlank() || isBlockedOrPrivateHost(host)) {
            return false
        }
        return true
    }

    fun isBlockedOrPrivateHost(rawHost: String): Boolean {
        val host = rawHost.lowercase().trim().removePrefix("[").removeSuffix("]")
        if (host.isBlank()) return true
        if (
            host == "localhost" ||
            host == "0.0.0.0" ||
            host == "::1" ||
            host == "instance-data" ||
            host == "metadata.google.internal" ||
            host == "metadata.internal" ||
            host == "metadata.azure.internal" ||
            host == "metadata.aws.internal" ||
            host.endsWith(".local")
        ) {
            return true
        }
        if (host.contains("example.com") || host.contains("example.org") || host.contains("your-") || host.contains("placeholder")) {
            return true
        }
        // Block IPv4 loopback (127.0.0.0/8), link-local/cloud metadata (169.254.0.0/16), RFC1918 private ranges
        if (host.startsWith("127.") || host.startsWith("10.") || host.startsWith("169.254.") || host.startsWith("192.168.")) {
            return true
        }
        if (host.startsWith("172.")) {
            val secondOctet = host.split('.').getOrNull(1)?.toIntOrNull()
            if (secondOctet != null && secondOctet in 16..31) return true
        }
        // Block IPv6 link-local (fe80::) and unique-local (fc00::/fd00::)
        if (host.startsWith("fe80:") || host.startsWith("fc") || host.startsWith("fd")) {
            return true
        }
        return false
    }

    private fun isSameHttpsOrigin(baseEndpointUrl: String, targetUrl: String): Boolean {
        val baseUri = runCatching { java.net.URI(baseEndpointUrl.trim()) }.getOrNull() ?: return false
        val targetUri = runCatching { java.net.URI(targetUrl.trim()) }.getOrNull() ?: return false
        val baseHost = baseUri.host?.lowercase() ?: return false
        val targetHost = targetUri.host?.lowercase() ?: return false
        val basePort = if (baseUri.port == -1) 443 else baseUri.port
        val targetPort = if (targetUri.port == -1) 443 else targetUri.port
        return baseUri.scheme.equals("https", ignoreCase = true) &&
            targetUri.scheme.equals("https", ignoreCase = true) &&
            baseHost == targetHost &&
            basePort == targetPort
    }

    private fun resolveSafeOutputFile(
        context: Context,
        outputSubdir: String,
        filePrefix: String,
        fileExtension: String
    ): File? {
        val safeSubdir = outputSubdir.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "provider_assets" }
        val safePrefix = filePrefix.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "asset" }
        val safeExt = fileExtension.replace(Regex("[^a-zA-Z0-9]"), "").ifBlank { "bin" }
        val baseRoot = context.filesDir.canonicalFile
        val dir = File(baseRoot, safeSubdir).apply { mkdirs() }.canonicalFile
        val candidate = File(dir, "${safePrefix}_${System.currentTimeMillis()}.$safeExt").canonicalFile
        return if (candidate.path.startsWith(baseRoot.path + File.separator)) candidate else null
    }

    suspend fun testConnection(
        endpointUrl: String?,
        bearerToken: String?,
        extraHeaders: Map<String, String> = emptyMap(),
        client: OkHttpClient = defaultClient()
    ): ConnectivityProbeResult = withContext(Dispatchers.IO) {
        val cleanUrl = endpointUrl?.trim().orEmpty()
        if (!isValidHttpsEndpoint(cleanUrl)) {
            return@withContext ConnectivityProbeResult(
                state = HttpConnectivityState.NOT_CONFIGURED,
                message = "NOT_CONFIGURED: Valid HTTPS backend proxy URL (https://...) is required."
            )
        }
        val cleanToken = bearerToken?.trim().orEmpty()
        if (cleanToken.isBlank()) {
            return@withContext ConnectivityProbeResult(
                state = HttpConnectivityState.NOT_CONFIGURED,
                message = "NOT_CONFIGURED: Encrypted API key / bearer token is not set."
            )
        }

        val startMs = System.currentTimeMillis()
        try {
            val req = Request.Builder()
                .url(cleanUrl)
                .get()
                .addHeader("Authorization", "Bearer $cleanToken")
                .addHeader("Accept", "application/json")
                .apply {
                    extraHeaders.forEach { (k, v) -> addHeader(k, v) }
                }
                .build()

            client.newCall(req).execute().use { response ->
                val elapsed = System.currentTimeMillis() - startMs
                val rawBody = response.body?.string().orEmpty().take(1024)
                val caps = extractCapabilitiesFromJson(rawBody)

                when {
                    response.isSuccessful -> ConnectivityProbeResult(
                        state = HttpConnectivityState.CONNECTED,
                        httpCode = response.code,
                        latencyMs = elapsed,
                        message = "Connected to HTTPS proxy (HTTP ${response.code}, ${elapsed}ms).",
                        discoveredCapabilities = caps
                    )
                    response.code == 401 || response.code == 403 -> ConnectivityProbeResult(
                        state = HttpConnectivityState.FAILED,
                        httpCode = response.code,
                        latencyMs = elapsed,
                        message = "Authentication rejected by backend proxy (HTTP ${response.code}). Verify API token."
                    )
                    response.code == 404 || response.code == 502 || response.code == 503 -> ConnectivityProbeResult(
                        state = HttpConnectivityState.UNAVAILABLE,
                        httpCode = response.code,
                        latencyMs = elapsed,
                        message = "Backend endpoint unavailable (HTTP ${response.code})."
                    )
                    else -> ConnectivityProbeResult(
                        state = HttpConnectivityState.FAILED,
                        httpCode = response.code,
                        latencyMs = elapsed,
                        message = "Backend probe failed with HTTP ${response.code}."
                    )
                }
            }
        } catch (t: SocketTimeoutException) {
            ConnectivityProbeResult(
                state = HttpConnectivityState.UNAVAILABLE,
                latencyMs = System.currentTimeMillis() - startMs,
                message = "Connection timed out while reaching backend proxy: ${t.localizedMessage ?: "timeout"}"
            )
        } catch (t: IOException) {
            ConnectivityProbeResult(
                state = HttpConnectivityState.UNAVAILABLE,
                latencyMs = System.currentTimeMillis() - startMs,
                message = "Network unreachable or TLS handshake failed: ${t.localizedMessage ?: t.javaClass.simpleName}"
            )
        } catch (t: Exception) {
            ConnectivityProbeResult(
                state = HttpConnectivityState.FAILED,
                latencyMs = System.currentTimeMillis() - startMs,
                message = "Connection test error: ${t.localizedMessage ?: t.javaClass.simpleName}"
            )
        }
    }

    /**
     * Submits a media/voice/music/lip-sync generation JSON payload to an authorized HTTPS backend proxy.
     * Supports:
     * - Synchronous remote asset URL (`assetUrl` / `videoUrl` / `imageUrl` / `audioUrl`) downloaded to disk
     * - Synchronous base64 binary payload (`audioBase64` / `imageBase64` / `videoBase64` / `dataBase64`)
     * - Asynchronous remote job handle (`jobId` / `job_id` / `id`, optionally `pollUrl`)
     */
    suspend fun submitMediaGeneration(
        context: Context,
        providerName: String,
        endpointUrl: String?,
        bearerToken: String?,
        payload: JSONObject,
        outputSubdir: String,
        filePrefix: String,
        fileExtension: String,
        durationSeconds: Int? = null,
        client: OkHttpClient = defaultClient()
    ): ProviderGenerationResult = withContext(Dispatchers.IO) {
        val cleanUrl = endpointUrl?.trim().orEmpty()
        val cleanToken = bearerToken?.trim().orEmpty()
        if (!isValidHttpsEndpoint(cleanUrl) || cleanToken.isBlank()) {
            return@withContext ProviderGenerationResult.Error(
                errorMessage = "$providerName requires both an authorized HTTPS backend proxy endpoint and encrypted API credentials.",
                isRetryable = false,
                setupInstructions = "Open Provider Control Center to enter an HTTPS proxy URL and encrypted API key."
            )
        }

        try {
            val body = payload.toString().toRequestBody(JSON_MEDIA_TYPE)
            val request = Request.Builder()
                .url(cleanUrl)
                .post(body)
                .addHeader("Authorization", "Bearer $cleanToken")
                .addHeader("Content-Type", "application/json")
                .addHeader("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val detail = extractErrorMessage(raw)
                    return@withContext ProviderGenerationResult.Error(
                        errorMessage = "$providerName backend returned HTTP ${response.code}: $detail",
                        isRetryable = response.code in setOf(408, 429, 500, 502, 503, 504),
                        setupInstructions = if (response.code == 401 || response.code == 403) {
                            "Check encrypted API key and bearer token permissions for $providerName."
                        } else null
                    )
                }

                if (raw.isBlank()) {
                    return@withContext ProviderGenerationResult.Error(
                        errorMessage = "$providerName returned an empty response body.",
                        isRetryable = true
                    )
                }

                parseGenerationResponseJson(
                    context = context,
                    providerName = providerName,
                    baseEndpointUrl = cleanUrl,
                    bearerToken = cleanToken,
                    rawJson = raw,
                    outputSubdir = outputSubdir,
                    filePrefix = filePrefix,
                    fileExtension = fileExtension,
                    durationSeconds = durationSeconds,
                    client = client
                )
            }
        } catch (t: SocketTimeoutException) {
            ProviderGenerationResult.Error(
                errorMessage = "$providerName request timed out: ${t.localizedMessage ?: "socket timeout"}",
                isRetryable = true
            )
        } catch (t: IOException) {
            ProviderGenerationResult.Error(
                errorMessage = "$providerName network error: ${t.localizedMessage ?: t.javaClass.simpleName}",
                isRetryable = true
            )
        } catch (t: Exception) {
            ProviderGenerationResult.Error(
                errorMessage = "$providerName error: ${t.localizedMessage ?: t.javaClass.simpleName}",
                isRetryable = false
            )
        }
    }

    suspend fun pollAsyncJob(
        context: Context?,
        providerName: String,
        endpointUrl: String?,
        jobId: String,
        bearerToken: String?,
        outputSubdir: String = "adya_generated_assets",
        filePrefix: String = "asset",
        fileExtension: String = "mp4",
        client: OkHttpClient = defaultClient()
    ): ProviderGenerationResult = withContext(Dispatchers.IO) {
        val cleanUrl = endpointUrl?.trim().orEmpty()
        val cleanToken = bearerToken?.trim().orEmpty()
        if (!isValidHttpsEndpoint(cleanUrl) || cleanToken.isBlank()) {
            return@withContext ProviderGenerationResult.Error(
                errorMessage = "Cannot poll $providerName job '$jobId': HTTPS endpoint or API credentials missing.",
                isRetryable = false
            )
        }

        val targetPollUrl = if (cleanUrl.contains(jobId)) {
            cleanUrl
        } else {
            val base = cleanUrl.trimEnd('/')
            "$base/jobs/$jobId"
        }

        try {
            val req = Request.Builder()
                .url(targetPollUrl)
                .get()
                .addHeader("Authorization", "Bearer $cleanToken")
                .addHeader("Accept", "application/json")
                .build()

            client.newCall(req).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val detail = extractErrorMessage(raw)
                    return@withContext ProviderGenerationResult.Error(
                        errorMessage = "$providerName status poll HTTP ${response.code}: $detail",
                        isRetryable = response.code in setOf(408, 429, 500, 502, 503, 504)
                    )
                }
                if (context == null) {
                    val obj = JSONObject(raw)
                    val st = obj.optString("status").uppercase()
                    val remoteUri = firstNonBlank(
                        obj.optString("assetUrl"),
                        obj.optString("videoUrl"),
                        obj.optString("imageUrl"),
                        obj.optString("audioUrl"),
                        obj.optString("url")
                    )
                    return@withContext when {
                        st in setOf("COMPLETED", "SUCCEEDED", "DONE") && !remoteUri.isNullOrBlank() ->
                            ProviderGenerationResult.Success(
                                assetUri = remoteUri,
                                details = "$providerName async job $jobId completed."
                            )
                        st in setOf("FAILED", "ERROR", "CANCELLED") ->
                            ProviderGenerationResult.Error(
                                errorMessage = obj.optString("error").ifBlank { "Remote job $jobId $st" },
                                isRetryable = true
                            )
                        else -> ProviderGenerationResult.AsyncQueued(
                            remoteJobId = jobId,
                            message = obj.optString("message").ifBlank { "Remote status: ${st.ifBlank { "PROCESSING" }}" }
                        )
                    }
                }
                parseGenerationResponseJson(
                    context = context,
                    providerName = providerName,
                    baseEndpointUrl = cleanUrl,
                    bearerToken = cleanToken,
                    rawJson = raw,
                    outputSubdir = outputSubdir,
                    filePrefix = filePrefix,
                    fileExtension = fileExtension,
                    durationSeconds = null,
                    client = client
                )
            }
        } catch (t: Exception) {
            ProviderGenerationResult.Error(
                errorMessage = "Poll failed for $providerName job $jobId: ${t.localizedMessage ?: t.javaClass.simpleName}",
                isRetryable = true
            )
        }
    }

    private fun parseGenerationResponseJson(
        context: Context,
        providerName: String,
        baseEndpointUrl: String,
        bearerToken: String,
        rawJson: String,
        outputSubdir: String,
        filePrefix: String,
        fileExtension: String,
        durationSeconds: Int?,
        client: OkHttpClient
    ): ProviderGenerationResult {
        val obj = runCatching { JSONObject(rawJson) }.getOrNull()
            ?: return ProviderGenerationResult.Error(
                errorMessage = "$providerName returned invalid JSON response.",
                isRetryable = false
            )

        val status = obj.optString("status").uppercase()
        if (status in setOf("FAILED", "ERROR", "REJECTED", "CANCELLED")) {
            val err = firstNonBlank(obj.optString("error"), obj.optString("message")) ?: "Backend job $status"
            return ProviderGenerationResult.Error(errorMessage = "$providerName failed: $err", isRetryable = true)
        }

        val assetUrl = firstNonBlank(
            obj.optString("assetUrl"),
            obj.optString("videoUrl"),
            obj.optString("imageUrl"),
            obj.optString("audioUrl"),
            obj.optString("outputUrl"),
            obj.optString("url")
        )
        val thumbUrl = firstNonBlank(obj.optString("thumbnailUrl"), obj.optString("posterUrl"))
        val base64Payload = firstNonBlank(
            obj.optString("audioBase64"),
            obj.optString("imageBase64"),
            obj.optString("videoBase64"),
            obj.optString("dataBase64")
        )

        if (!base64Payload.isNullOrBlank()) {
            val decoded = Base64.decode(base64Payload, Base64.DEFAULT)
            if (decoded.isEmpty()) {
                return ProviderGenerationResult.Error("$providerName returned empty base64 payload.", isRetryable = true)
            }
            val outFile = resolveSafeOutputFile(context, outputSubdir, filePrefix, fileExtension)
                ?: return ProviderGenerationResult.Error("$providerName blocked unsafe output file path.", isRetryable = false)
            FileOutputStream(outFile).use { it.write(decoded) }
            val fileUri = "file://${outFile.absolutePath}"
            return ProviderGenerationResult.Success(
                assetUri = fileUri,
                thumbnailUri = thumbUrl ?: fileUri,
                durationSeconds = durationSeconds ?: obj.optInt("durationSeconds", 0).takeIf { it > 0 },
                details = obj.optString("details").ifBlank { "Generated via $providerName (${outFile.length()} bytes)" }
            )
        }

        if (!assetUrl.isNullOrBlank()) {
            val downloadedFile = downloadBinaryToFile(
                assetUrl = assetUrl,
                baseEndpointUrl = baseEndpointUrl,
                bearerToken = bearerToken,
                context = context,
                outputSubdir = outputSubdir,
                filePrefix = filePrefix,
                fileExtension = fileExtension,
                client = client
            ) ?: return ProviderGenerationResult.Error(
                errorMessage = "$providerName succeeded remotely, but downloading output asset from '$assetUrl' failed, was blocked (HTTPS/SSRF), or produced 0 bytes.",
                isRetryable = true
            )
            val localThumb = thumbUrl?.let { tUrl ->
                downloadBinaryToFile(tUrl, baseEndpointUrl, bearerToken, context, outputSubdir, "${filePrefix}_thumb", "png", client)
                    ?.let { "file://${it.absolutePath}" }
            }
            val fileUri = "file://${downloadedFile.absolutePath}"
            return ProviderGenerationResult.Success(
                assetUri = fileUri,
                thumbnailUri = localThumb ?: fileUri,
                durationSeconds = durationSeconds ?: obj.optInt("durationSeconds", 0).takeIf { it > 0 },
                details = obj.optString("details").ifBlank { "Downloaded verified asset from $providerName (${downloadedFile.length()} bytes)" }
            )
        }

        val remoteJobId = firstNonBlank(obj.optString("jobId"), obj.optString("job_id"), obj.optString("id"))
        if (!remoteJobId.isNullOrBlank()) {
            return ProviderGenerationResult.AsyncQueued(
                remoteJobId = remoteJobId,
                estimatedDurationSeconds = obj.optInt("estimatedSeconds", 15).coerceAtLeast(1),
                message = obj.optString("message").ifBlank { "Queued at $providerName ($baseEndpointUrl)" }
            )
        }

        return ProviderGenerationResult.Error(
            errorMessage = "$providerName response contained neither an asset URL, base64 payload, nor async jobId.",
            isRetryable = false
        )
    }

    private fun downloadBinaryToFile(
        assetUrl: String,
        baseEndpointUrl: String,
        bearerToken: String,
        context: Context,
        outputSubdir: String,
        filePrefix: String,
        fileExtension: String,
        client: OkHttpClient
    ): File? {
        if (!isValidHttpsEndpoint(assetUrl)) {
            return null
        }
        val file = resolveSafeOutputFile(context, outputSubdir, filePrefix, fileExtension) ?: return null
        return try {
            val req = Request.Builder()
                .url(assetUrl)
                .get()
                .apply {
                    // Only attach Bearer credentials to exact same-origin HTTPS backend host (prevents cross-origin token leakage)
                    if (bearerToken.isNotBlank() && isSameHttpsOrigin(baseEndpointUrl, assetUrl)) {
                        addHeader("Authorization", "Bearer $bearerToken")
                    }
                }
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val bytes = resp.body?.bytes() ?: return null
                if (bytes.isEmpty()) return null
                FileOutputStream(file).use { it.write(bytes) }
                file
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun extractCapabilitiesFromJson(raw: String): List<String> {
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyList()
        val arr = obj.optJSONArray("capabilities") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { idx -> arr.optString(idx).takeIf { it.isNotBlank() } }
    }

    private fun extractErrorMessage(raw: String): String {
        val obj = runCatching { JSONObject(raw) }.getOrNull()
        val msg = obj?.let {
            firstNonBlank(it.optString("error"), it.optString("message"), it.optString("detail"))
        }
        return msg ?: raw.take(180).ifBlank { "No response detail" }
    }

    private fun firstNonBlank(vararg values: String?): String? =
        values.firstOrNull { !it.isNullOrBlank() && !it.equals("null", ignoreCase = true) }?.trim()
}
