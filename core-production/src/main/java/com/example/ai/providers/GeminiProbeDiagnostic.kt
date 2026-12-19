package com.example.ai.providers

import android.content.Context
import com.example.util.AppCheckDiagnostics
import com.example.util.AppRuntimeConfig
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.auth.FirebaseAuth
import java.io.IOException
import java.io.PrintWriter
import java.io.StringWriter
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Classifies Gemini Firebase AI Logic connection test failures so developers can immediately
 * isolate Network vs. App Check vs. Firebase Auth/Project Config vs. SDK runtime issues.
 */
enum class GeminiDiagnosticCategory(
    val label: String,
    val guidance: String
) {
    SUCCESS(
        label = "CONNECTED / READY",
        guidance = "Live authenticated Firebase AI Logic request succeeded."
    ),
    NETWORK(
        label = "NETWORK / CONNECTIVITY",
        guidance = "Device cannot reach Firebase / Gemini endpoints (offline, DNS resolution failure, TLS handshake error, or request timeout)."
    ),
    APP_CHECK(
        label = "FIREBASE APP CHECK",
        guidance = "App Check attestation was rejected (HTTP 403 / invalid or unregistered debug token / missing App Check provider)."
    ),
    FIREBASE_AUTH_CONFIG(
        label = "FIREBASE AUTH / CONFIG",
        guidance = "Firebase project/app configuration, model availability (404), API enablement, quota/billing, or authentication check failed."
    ),
    UNKNOWN(
        label = "SDK / RUNTIME ERROR",
        guidance = "Unexpected exception thrown by Firebase AI Logic SDK. Inspect the exact stack trace below."
    )
}

/**
 * Safe, non-secret runtime environment checks collected alongside a Gemini live probe.
 */
data class GeminiEnvironmentSnapshot(
    val firebaseInitialized: Boolean,
    val firebaseProjectId: String,
    val packageName: String,
    val isDeviceOnline: Boolean,
    val isDebugBuild: Boolean,
    val appCheckConfigured: Boolean,
    val appCheckProviderInstalled: Boolean,
    val appCheckMode: String,
    val appCheckDebugTokenInIntent: Boolean?,
    val appCheckDebugSecretStored: Boolean? = null,
    val appCheckTokenStatus: String = "NOT_CHECKED",
    val appCheckInitError: String?,
    val firebaseUserSignedIn: Boolean
)

/**
 * Complete diagnostic capture for a Test Gemini execution, including categorized root cause,
 * environment pre-flight state, cause chain, and exact full stack trace.
 */
data class GeminiProbeDiagnosticReport(
    val modelName: String,
    val providerName: String,
    val timestampEpochMs: Long,
    val latencyMs: Long,
    val succeeded: Boolean,
    val category: GeminiDiagnosticCategory,
    val summaryMessage: String,
    val responseSnippet: String? = null,
    val exceptionClass: String? = null,
    val errorMessage: String? = null,
    val rootCauseChain: List<String> = emptyList(),
    val fullStackTrace: String? = null,
    val environment: GeminiEnvironmentSnapshot
) {
    fun toShareableReport(): String = buildString {
        val timeText = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date(timestampEpochMs))
        appendLine("=== BIKASH AI STUDIO — GEMINI DIAGNOSTIC REPORT ===")
        appendLine("Timestamp : $timeText")
        appendLine("Provider  : $providerName")
        appendLine("Model     : $modelName")
        appendLine("Result    : ${if (succeeded) "SUCCESS" else "FAILED"} (${category.label})")
        appendLine("Latency   : ${latencyMs}ms")
        appendLine("Summary   : $summaryMessage")
        if (!responseSnippet.isNullOrBlank()) {
            appendLine("Reply     : $responseSnippet")
        }
        appendLine()
        appendLine("--- Environment Checks ---")
        appendLine("Package         : ${environment.packageName}")
        appendLine("Build Variant   : ${if (environment.isDebugBuild) "DEBUG" else "RELEASE"}")
        appendLine("Network Online  : ${environment.isDeviceOnline}")
        appendLine("FirebaseApp Init: ${environment.firebaseInitialized} (project=${environment.firebaseProjectId})")
        appendLine("Firebase Auth   : ${if (environment.firebaseUserSignedIn) "Signed In" else "Signed Out"}")
        appendLine("App Check Init  : configured=${environment.appCheckConfigured}, installed=${environment.appCheckProviderInstalled}, mode=${environment.appCheckMode}")
        if (environment.appCheckDebugTokenInIntent != null) {
            appendLine("App Check Intent: FIREBASE_APPCHECK_DEBUG_TOKEN extra present=${environment.appCheckDebugTokenInIntent}")
        }
        if (environment.appCheckDebugSecretStored != null) {
            appendLine("App Check Prefs : debug secret stored=${environment.appCheckDebugSecretStored}")
        }
        appendLine("App Check Token : ${environment.appCheckTokenStatus}")
        if (!environment.appCheckInitError.isNullOrBlank()) {
            appendLine("App Check Error : ${environment.appCheckInitError}")
        }
        if (!exceptionClass.isNullOrBlank() || !errorMessage.isNullOrBlank()) {
            appendLine()
            appendLine("--- Exception Details ---")
            appendLine("Exception : ${exceptionClass ?: "N/A"}")
            appendLine("Message   : ${errorMessage ?: "N/A"}")
            if (rootCauseChain.isNotEmpty()) {
                appendLine("Causes    :")
                rootCauseChain.forEachIndexed { idx, line ->
                    appendLine("  [${idx + 1}] $line")
                }
            }
        }
        if (!fullStackTrace.isNullOrBlank()) {
            appendLine()
            appendLine("--- Exact Stack Trace ---")
            appendLine(fullStackTrace)
        }
    }
}

/**
 * Policy for automatic secondary model fallback (`gemini-4-hydrogen` / `gemini-3.8-flash` -> `gemini-3.5-flash-lite`).
 * Fallback is ONLY permitted for transient timeout / quota (429) / availability (404/503/504) errors
 * and NEVER bypasses App Check, auth (401/403), invalid requests (400), or offline failures.
 */
object GeminiModelFallbackPolicy {
    const val PRIMARY_MODEL = "gemini-4-hydrogen"
    const val SECONDARY_FREE_MODEL = "gemini-3.5-flash-lite"
    const val PRIMARY_TIMEOUT_MS = 25_000L
    const val FALLBACK_TIMEOUT_MS = 35_000L

    fun thinkingLevelFor(modelName: String): ThinkingLevel =
        if (modelName.contains("flash-lite", ignoreCase = true)) {
            ThinkingLevel.MINIMAL
        } else {
            // gemini-4-hydrogen and gemini-3.8-flash reject MINIMAL with HTTP 400; LOW minimizes latency safely.
            ThinkingLevel.LOW
        }

    fun fallbackModelFor(requestedModel: String): String? =
        if (requestedModel == PRIMARY_MODEL || requestedModel == "gemini-3.8-flash") {
            SECONDARY_FREE_MODEL
        } else {
            null
        }

    fun isModelFallbackEligible(throwable: Throwable): Boolean {
        if (throwable is TimeoutCancellationException ||
            throwable is RequestTimeoutException ||
            throwable is QuotaExceededException
        ) {
            return true
        }
        val text = buildString {
            var current: Throwable? = throwable
            var guard = 0
            while (current != null && guard < 8) {
                append(current.javaClass.name)
                append(' ')
                append(current.localizedMessage.orEmpty())
                append(' ')
                current = current.cause?.takeIf { it !== current }
                guard++
            }
        }.lowercase(Locale.US)

        val isAppCheckOrAuthOrBadRequest = text.contains("app check") ||
            text.contains("appcheck") ||
            text.contains("attestation") ||
            text.contains("403") ||
            text.contains("401") ||
            text.contains("400") ||
            text.contains("permission_denied") ||
            text.contains("unauthenticated")
        if (isAppCheckOrAuthOrBadRequest) return false

        return text.contains("404") ||
            text.contains("not_found") ||
            text.contains("not found") ||
            text.contains("is not supported") ||
            text.contains("429") ||
            text.contains("quota") ||
            text.contains("resource_exhausted") ||
            text.contains("resource exhausted") ||
            text.contains("rate limit") ||
            text.contains("too many requests") ||
            text.contains("503") ||
            text.contains("504") ||
            text.contains("unavailable") ||
            text.contains("overloaded") ||
            text.contains("high demand") ||
            text.contains("deadline exceeded") ||
            text.contains("model_not_found")
    }
}

/**
 * Low-latency streaming health probe for Firebase AI Logic (`Firebase.ai`).
 * Uses explicit `thinkingConfig` + `generateContentStream` and returns as soon as the
 * first non-blank token arrives, cutting probe latency to Time-to-First-Token (TTFT).
 */
object GeminiFastProbeRunner {
    const val PROBE_TIMEOUT_MS = 25_000L

    private fun probeConfigFor(modelName: String) = generationConfig {
        temperature = 0f
        maxOutputTokens = 256
        thinkingConfig = thinkingConfig {
            thinkingLevel = GeminiModelFallbackPolicy.thinkingLevelFor(modelName)
        }
    }

    suspend fun probeFirstToken(
        modelName: String,
        timeoutMs: Long = PROBE_TIMEOUT_MS
    ): String = withTimeout(timeoutMs) {
        val model = Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = probeConfigFor(modelName)
        )
        val firstChunk = model.generateContentStream("Reply OK")
            .firstOrNull { !it.text.isNullOrBlank() }
        firstChunk?.text?.trim().orEmpty()
    }
}

/**
 * Shared resilient Firebase AI Logic execution helper used across all cinema AI engines.
 * Uses split-timeout failover (`25s` primary `gemini-4-hydrogen` LOW -> `35s` fallback
 * `gemini-3.5-flash-lite` MINIMAL) ONLY on transient timeout/429/404/503/504 failures.
 * Never swallows `CancellationException` and never bypasses App Check or auth errors.
 */
object GeminiResilientExecutor {

    private fun defaultConfigFor(modelName: String) = generationConfig {
        thinkingConfig = thinkingConfig {
            thinkingLevel = GeminiModelFallbackPolicy.thinkingLevelFor(modelName)
        }
    }

    suspend fun generateTextWithFallback(
        prompt: String,
        primaryModel: String = GeminiModelFallbackPolicy.PRIMARY_MODEL,
        generationConfig: com.google.firebase.ai.type.GenerationConfig? = null
    ): Pair<com.google.firebase.ai.type.GenerateContentResponse, String> {
        val candidates = buildList {
            add(primaryModel)
            GeminiModelFallbackPolicy.fallbackModelFor(primaryModel)?.let { add(it) }
        }
        var lastError: Throwable? = null
        for ((index, candidate) in candidates.withIndex()) {
            val timeoutMs = if (index == 0) {
                GeminiModelFallbackPolicy.PRIMARY_TIMEOUT_MS
            } else {
                GeminiModelFallbackPolicy.FALLBACK_TIMEOUT_MS
            }
            try {
                val model = Firebase.ai.generativeModel(
                    modelName = candidate,
                    generationConfig = generationConfig ?: defaultConfigFor(candidate)
                )
                val response = withTimeout(timeoutMs) { model.generateContent(prompt) }
                return response to candidate
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                lastError = e
                if (index + 1 >= candidates.size) throw e
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                lastError = t
                val canFallback = index + 1 < candidates.size &&
                    GeminiModelFallbackPolicy.isModelFallbackEligible(t)
                if (!canFallback) throw t
            }
        }
        throw lastError ?: IllegalStateException("No Gemini model candidates available.")
    }

    suspend fun generateContentWithFallback(
        content: com.google.firebase.ai.type.Content,
        primaryModel: String = GeminiModelFallbackPolicy.PRIMARY_MODEL,
        generationConfig: com.google.firebase.ai.type.GenerationConfig? = null
    ): Pair<com.google.firebase.ai.type.GenerateContentResponse, String> {
        val candidates = buildList {
            add(primaryModel)
            GeminiModelFallbackPolicy.fallbackModelFor(primaryModel)?.let { add(it) }
        }
        var lastError: Throwable? = null
        for ((index, candidate) in candidates.withIndex()) {
            val timeoutMs = if (index == 0) {
                GeminiModelFallbackPolicy.PRIMARY_TIMEOUT_MS
            } else {
                GeminiModelFallbackPolicy.FALLBACK_TIMEOUT_MS
            }
            try {
                val model = Firebase.ai.generativeModel(
                    modelName = candidate,
                    generationConfig = generationConfig ?: defaultConfigFor(candidate)
                )
                val response = withTimeout(timeoutMs) { model.generateContent(content) }
                return response to candidate
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                lastError = e
                if (index + 1 >= candidates.size) throw e
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                lastError = t
                val canFallback = index + 1 < candidates.size &&
                    GeminiModelFallbackPolicy.isModelFallbackEligible(t)
                if (!canFallback) throw t
            }
        }
        throw lastError ?: IllegalStateException("No Gemini model candidates available.")
    }
}

object GeminiProbeDiagnosticBuilder {

    /**
     * Best-effort non-blocking App Check token warm-up when Provider Configuration opens
     * so the attestation token is already cached when the user taps Test Gemini.
     */
    fun warmUpAppCheckAsync(context: Context) {
        runCatching {
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                FirebaseAppCheck.getInstance().getAppCheckToken(false)
            }
        }
    }

    /**
     * Performs a safe, bounded (5s) App Check token exchange check to isolate App Check
     * attestation issues without ever reading, logging, or returning the token string itself.
     */
    suspend fun probeAppCheckTokenStatus(context: Context): String {
        val hasApp = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
        if (!hasApp) return "SKIPPED (FirebaseApp not initialized)"

        return try {
            withTimeoutOrNull(5_000L) {
                suspendCancellableCoroutine { cont ->
                    try {
                        FirebaseAppCheck.getInstance()
                            .getAppCheckToken(false)
                            .addOnSuccessListener { result ->
                                val issued = result?.token?.isNotBlank() == true
                                if (cont.isActive) {
                                    cont.resume(if (issued) "OK (valid token issued)" else "FAILED (empty token)")
                                }
                            }
                            .addOnFailureListener { ex ->
                                val detail = ex.localizedMessage?.takeIf { it.isNotBlank() }
                                    ?: ex.javaClass.simpleName
                                if (cont.isActive) {
                                    cont.resume("FAILED (${ex.javaClass.simpleName}: $detail)")
                                }
                            }
                    } catch (t: Throwable) {
                        val detail = t.localizedMessage?.takeIf { it.isNotBlank() } ?: t.javaClass.simpleName
                        if (cont.isActive) {
                            cont.resume("FAILED (${t.javaClass.simpleName}: $detail)")
                        }
                    }
                }
            } ?: "TIMED_OUT (>5s)"
        } catch (t: Throwable) {
            "FAILED (${t.javaClass.simpleName}: ${t.localizedMessage ?: "unknown"})"
        }
    }

    fun captureEnvironment(
        context: Context,
        isDeviceOnline: Boolean,
        appCheckTokenStatus: String = "NOT_CHECKED"
    ): GeminiEnvironmentSnapshot {
        val firebaseApp = runCatching {
            FirebaseApp.getApps(context).firstOrNull()
        }.getOrNull()
        val appCheck = AppCheckDiagnostics.snapshot()
        val signedIn = runCatching {
            if (firebaseApp != null) FirebaseAuth.getInstance().currentUser != null else false
        }.getOrDefault(false)

        return GeminiEnvironmentSnapshot(
            firebaseInitialized = firebaseApp != null,
            firebaseProjectId = firebaseApp?.options?.projectId?.takeIf { it.isNotBlank() } ?: "UNINITIALIZED",
            packageName = context.packageName,
            isDeviceOnline = isDeviceOnline,
            isDebugBuild = AppRuntimeConfig.isDebug(context),
            appCheckConfigured = appCheck.configureCalled,
            appCheckProviderInstalled = appCheck.providerInstalled,
            appCheckMode = appCheck.providerMode,
            appCheckDebugTokenInIntent = appCheck.debugTokenExtraPresent,
            appCheckDebugSecretStored = appCheck.debugSecretStoredInPrefs,
            appCheckTokenStatus = appCheckTokenStatus,
            appCheckInitError = appCheck.initError,
            firebaseUserSignedIn = signedIn
        )
    }

    fun classifyThrowable(
        throwable: Throwable,
        appCheckTokenStatus: String = ""
    ): GeminiDiagnosticCategory {
        val chain = collectCauseChain(throwable)
        val combinedText = chain.joinToString(" | ") {
            "${it.javaClass.name}: ${it.localizedMessage.orEmpty()}"
        }.lowercase(Locale.US)

        if (combinedText.contains("app check") ||
            combinedText.contains("appcheck") ||
            combinedText.contains("attestation") ||
            combinedText.contains("debug token") ||
            combinedText.contains("placeholder token") ||
            combinedText.contains("firebaseappcheck") ||
            (combinedText.contains("403") && (combinedText.contains("token") || combinedText.contains("app") || combinedText.contains("forbidden")))
        ) {
            return GeminiDiagnosticCategory.APP_CHECK
        }

        if (chain.any {
                it is IOException ||
                    it is UnknownHostException ||
                    it is ConnectException ||
                    it is SocketTimeoutException ||
                    it is TimeoutCancellationException
            } ||
            combinedText.contains("unable to resolve host") ||
            combinedText.contains("no address associated with hostname") ||
            combinedText.contains("network is unreachable") ||
            combinedText.contains("failed to connect") ||
            combinedText.contains("timed out") ||
            combinedText.contains("offline")
        ) {
            return GeminiDiagnosticCategory.NETWORK
        }

        if (appCheckTokenStatus.startsWith("FAILED", ignoreCase = true) &&
            (combinedText.contains("403") || combinedText.contains("400") || combinedText.contains("permission"))
        ) {
            return GeminiDiagnosticCategory.APP_CHECK
        }

        if (combinedText.contains("401") ||
            combinedText.contains("403") ||
            combinedText.contains("404") ||
            combinedText.contains("429") ||
            combinedText.contains("unauthenticated") ||
            combinedText.contains("permission_denied") ||
            combinedText.contains("permission denied") ||
            combinedText.contains("api key") ||
            combinedText.contains("quota") ||
            combinedText.contains("billing") ||
            combinedText.contains("not found") ||
            combinedText.contains("firebaseapp") ||
            combinedText.contains("not enabled") ||
            combinedText.contains("vertex") ||
            combinedText.contains("invalid_argument")
        ) {
            return GeminiDiagnosticCategory.FIREBASE_AUTH_CONFIG
        }

        if (appCheckTokenStatus.startsWith("FAILED", ignoreCase = true)) {
            return GeminiDiagnosticCategory.APP_CHECK
        }

        return GeminiDiagnosticCategory.UNKNOWN
    }

    fun formatStackTrace(throwable: Throwable): String {
        val sw = StringWriter()
        PrintWriter(sw).use { pw ->
            throwable.printStackTrace(pw)
        }
        return sw.toString().trim()
    }

    fun fromThrowable(
        context: Context,
        isDeviceOnline: Boolean,
        modelName: String,
        providerName: String,
        latencyMs: Long,
        throwable: Throwable,
        summaryMessage: String,
        appCheckTokenStatus: String = "NOT_CHECKED"
    ): GeminiProbeDiagnosticReport {
        val chain = collectCauseChain(throwable)
        val causeSummaries = chain.map { t ->
            "${t.javaClass.name}: ${t.localizedMessage ?: t.message ?: "(no message)"}"
        }
        return GeminiProbeDiagnosticReport(
            modelName = modelName,
            providerName = providerName,
            timestampEpochMs = System.currentTimeMillis(),
            latencyMs = latencyMs,
            succeeded = false,
            category = classifyThrowable(throwable, appCheckTokenStatus),
            summaryMessage = summaryMessage,
            exceptionClass = throwable.javaClass.name,
            errorMessage = throwable.localizedMessage ?: throwable.message ?: throwable.javaClass.simpleName,
            rootCauseChain = causeSummaries,
            fullStackTrace = formatStackTrace(throwable),
            environment = captureEnvironment(context, isDeviceOnline, appCheckTokenStatus)
        )
    }

    fun fromSuccess(
        context: Context,
        isDeviceOnline: Boolean,
        modelName: String,
        providerName: String,
        latencyMs: Long,
        responseSnippet: String,
        summaryMessage: String,
        appCheckTokenStatus: String = "OK (verified via live call)"
    ): GeminiProbeDiagnosticReport {
        return GeminiProbeDiagnosticReport(
            modelName = modelName,
            providerName = providerName,
            timestampEpochMs = System.currentTimeMillis(),
            latencyMs = latencyMs,
            succeeded = true,
            category = GeminiDiagnosticCategory.SUCCESS,
            summaryMessage = summaryMessage,
            responseSnippet = responseSnippet,
            environment = captureEnvironment(context, isDeviceOnline, appCheckTokenStatus)
        )
    }

    fun fromPreFlightFailure(
        context: Context,
        isDeviceOnline: Boolean,
        modelName: String,
        providerName: String,
        category: GeminiDiagnosticCategory,
        summaryMessage: String,
        appCheckTokenStatus: String = "NOT_CHECKED"
    ): GeminiProbeDiagnosticReport {
        val syntheticTrace = formatStackTrace(IllegalStateException(summaryMessage))
        return GeminiProbeDiagnosticReport(
            modelName = modelName,
            providerName = providerName,
            timestampEpochMs = System.currentTimeMillis(),
            latencyMs = 0L,
            succeeded = false,
            category = category,
            summaryMessage = summaryMessage,
            exceptionClass = "PreFlightCheckFailure",
            errorMessage = summaryMessage,
            rootCauseChain = listOf("PreFlightCheckFailure: $summaryMessage"),
            fullStackTrace = syntheticTrace,
            environment = captureEnvironment(context, isDeviceOnline, appCheckTokenStatus)
        )
    }

    private fun collectCauseChain(throwable: Throwable): List<Throwable> {
        val result = mutableListOf<Throwable>()
        var current: Throwable? = throwable
        var guard = 0
        while (current != null && guard < 12) {
            result.add(current)
            val next = current.cause
            if (next === current) break
            current = next
            guard++
        }
        return result
    }
}
