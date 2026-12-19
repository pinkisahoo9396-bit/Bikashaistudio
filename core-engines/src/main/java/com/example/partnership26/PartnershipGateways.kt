package com.example.partnership26

import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URI
import java.util.Locale
import java.util.concurrent.TimeUnit

object PartnershipSecurityValidator {

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+\\-]{1,64}@[A-Za-z0-9.\\-]{1,253}\\.[A-Za-z]{2,24}$")
    private val SECRET_PATTERNS = listOf(
        Regex("AIza[0-9A-Za-z_\\-]{20,}"),
        Regex("sk-[A-Za-z0-9_\\-]{20,}"),
        Regex("ghp_[A-Za-z0-9]{20,}"),
        Regex("ya29\\.[A-Za-z0-9_\\-]{20,}")
    )

    fun validateHttpsUrl(rawUrl: String, allowBlank: Boolean = false): Result<String> {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return if (allowBlank) Result.success("") else Result.failure(IllegalArgumentException("HTTPS URL is required."))
        }
        val parsed = runCatching { URI(trimmed) }.getOrNull()
            ?: return Result.failure(IllegalArgumentException("Malformed URL."))
        val scheme = parsed.scheme?.lowercase(Locale.ROOT)
        if (scheme != "https") {
            return Result.failure(IllegalArgumentException("Only secure HTTPS URLs are permitted."))
        }
        if (!parsed.userInfo.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("Credentials in URLs are strictly prohibited."))
        }
        val host = parsed.host?.lowercase(Locale.ROOT)?.trim('.')
            ?: return Result.failure(IllegalArgumentException("URL host is missing."))
        if (isDisallowedInternalHost(host)) {
            return Result.failure(IllegalArgumentException("Localhost, private network, and cloud metadata endpoints are blocked."))
        }
        return Result.success(trimmed.trimEnd('/'))
    }

    fun isDisallowedInternalHost(host: String): Boolean {
        val h = host.lowercase(Locale.ROOT).trim('[', ']')
        if (h == "localhost" || h.endsWith(".localhost") || h.endsWith(".local") || h.endsWith(".internal")) return true
        if (h == "127.0.0.1" || h == "0.0.0.0" || h == "::1" || h.startsWith("fe80:") || h.startsWith("fc") || h.startsWith("fd")) return true
        if (h.startsWith("127.") || h.startsWith("10.") || h.startsWith("169.254.") || h.startsWith("192.168.")) return true
        val match172 = Regex("^172\\.(\\d+)\\..*").matchEntire(h)
        if (match172 != null) {
            val second = match172.groupValues[1].toIntOrNull() ?: 0
            if (second in 16..31) return true
        }
        return false
    }

    fun validateEmailAddress(rawEmail: String, allowBlank: Boolean = false): Result<String> {
        val trimmed = rawEmail.trim()
        if (trimmed.isEmpty()) {
            return if (allowBlank) Result.success("") else Result.failure(IllegalArgumentException("Valid business email address is required."))
        }
        if (trimmed.contains('\r') || trimmed.contains('\n')) {
            return Result.failure(IllegalArgumentException("Email header injection characters are blocked."))
        }
        if (!EMAIL_REGEX.matches(trimmed)) {
            return Result.failure(IllegalArgumentException("Invalid email format: $trimmed"))
        }
        return Result.success(trimmed)
    }

    fun containsExposedSecret(text: String): Boolean =
        SECRET_PATTERNS.any { it.containsMatchIn(text) }

    fun validateSafeBrowserIntentUri(rawUrl: String): Uri? {
        val valid = validateHttpsUrl(rawUrl, allowBlank = false).getOrNull() ?: return null
        return Uri.parse(valid)
    }
}

data class OutboundEmailPayload(
    val backendBaseUrl: String,
    val fromEmail: String,
    val toEmail: String,
    val subject: String,
    val body: String,
    val attachmentPdfPath: String?,
    val partnerId: String,
    val proposalId: String?
)

sealed class EmailSendResult {
    data class SentConfirmed(
        val providerMessageId: String,
        val sentAtMs: Long,
        val providerName: String
    ) : EmailSendResult()

    data class NotConfigured(val reason: String) : EmailSendResult()
    data class Failed(val errorMessage: String) : EmailSendResult()
}

data class RemoteIncomingEmail(
    val providerMessageId: String,
    val fromEmail: String,
    val subject: String,
    val body: String,
    val receivedAtMs: Long
)

sealed class InboxSyncResult {
    data class Synced(val messages: List<RemoteIncomingEmail>) : InboxSyncResult()
    data class NotConfigured(val reason: String) : InboxSyncResult()
    data class Failed(val errorMessage: String) : InboxSyncResult()
}

interface PartnershipEmailGateway {
    suspend fun sendEmail(payload: OutboundEmailPayload): EmailSendResult
    suspend fun syncInbox(backendBaseUrl: String, authorizedBusinessEmail: String): InboxSyncResult
}

class HttpsPartnershipEmailGateway(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()
) : PartnershipEmailGateway {

    override suspend fun sendEmail(payload: OutboundEmailPayload): EmailSendResult = withContext(Dispatchers.IO) {
        val validUrl = PartnershipSecurityValidator.validateHttpsUrl(payload.backendBaseUrl, allowBlank = false)
            .getOrElse {
                return@withContext EmailSendResult.NotConfigured(
                    "EMAIL NOT CONFIGURED: Configure a trusted HTTPS Gmail OAuth 2.0 backend proxy before sending live emails."
                )
            }
        PartnershipSecurityValidator.validateEmailAddress(payload.fromEmail, allowBlank = false)
            .getOrElse { return@withContext EmailSendResult.Failed("Invalid authorized sender email: ${it.message}") }
        PartnershipSecurityValidator.validateEmailAddress(payload.toEmail, allowBlank = false)
            .getOrElse { return@withContext EmailSendResult.Failed("Invalid recipient email: ${it.message}") }

        if (PartnershipSecurityValidator.containsExposedSecret(payload.body) ||
            PartnershipSecurityValidator.containsExposedSecret(payload.subject)
        ) {
            return@withContext EmailSendResult.Failed("Security block: Detected API key or credential token inside email content.")
        }

        val idToken = fetchFirebaseIdTokenOrNull()
            ?: return@withContext EmailSendResult.NotConfigured(
                "Sign in with your authorized Firebase Google account to authenticate with the HTTPS email backend."
            )

        val json = JSONObject().apply {
            put("from", payload.fromEmail)
            put("to", payload.toEmail)
            put("subject", payload.subject)
            put("body", payload.body)
            put("partnerId", payload.partnerId)
            if (!payload.proposalId.isNullOrBlank()) put("proposalId", payload.proposalId)
            val pdfFile = payload.attachmentPdfPath?.let { File(it) }
            if (pdfFile != null && pdfFile.exists() && pdfFile.isFile) {
                put("attachmentFileName", pdfFile.name)
                put("attachmentSizeBytes", pdfFile.length())
            }
        }

        val request = Request.Builder()
            .url("$validUrl/v1/partnerships/email/send")
            .addHeader("Authorization", "Bearer $idToken")
            .addHeader("Content-Type", "application/json")
            .post(json.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        runCatching {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext EmailSendResult.Failed(
                        "Email backend rejected request (HTTP ${response.code}): ${rawBody.take(180)}"
                    )
                }
                val parsed = JSONObject(rawBody)
                val messageId = parsed.optString("messageId").trim()
                if (messageId.isEmpty()) {
                    return@withContext EmailSendResult.Failed(
                        "Email backend did not return a verified provider Message-ID; delivery cannot be confirmed."
                    )
                }
                EmailSendResult.SentConfirmed(
                    providerMessageId = messageId,
                    sentAtMs = parsed.optLong("sentAtMs", System.currentTimeMillis()),
                    providerName = parsed.optString("provider", "Gmail API (HTTPS Backend)")
                )
            }
        }.getOrElse { err ->
            EmailSendResult.Failed("Email backend connection error: ${err.message ?: "Network unreachable"}")
        }
    }

    override suspend fun syncInbox(backendBaseUrl: String, authorizedBusinessEmail: String): InboxSyncResult =
        withContext(Dispatchers.IO) {
            val validUrl = PartnershipSecurityValidator.validateHttpsUrl(backendBaseUrl, allowBlank = false)
                .getOrElse {
                    return@withContext InboxSyncResult.NotConfigured(
                        "INBOX SYNC NOT CONFIGURED: Configure an HTTPS Gmail OAuth 2.0 backend to monitor live partner replies."
                    )
                }
            val idToken = fetchFirebaseIdTokenOrNull()
                ?: return@withContext InboxSyncResult.NotConfigured(
                    "Sign in with your authorized Firebase account to sync the partnership inbox."
                )

            val request = Request.Builder()
                .url("$validUrl/v1/partnerships/email/inbox?account=${Uri.encode(authorizedBusinessEmail)}")
                .addHeader("Authorization", "Bearer $idToken")
                .get()
                .build()

            runCatching {
                httpClient.newCall(request).execute().use { response ->
                    val rawBody = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext InboxSyncResult.Failed("Inbox sync failed (HTTP ${response.code}).")
                    }
                    val root = JSONObject(rawBody)
                    val arr = root.optJSONArray("messages") ?: JSONArray()
                    val items = buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val mid = obj.optString("messageId").trim()
                            val from = obj.optString("from").trim()
                            if (mid.isNotEmpty() && from.isNotEmpty()) {
                                add(
                                    RemoteIncomingEmail(
                                        providerMessageId = mid,
                                        fromEmail = from,
                                        subject = obj.optString("subject", "(No Subject)"),
                                        body = obj.optString("body", ""),
                                        receivedAtMs = obj.optLong("receivedAtMs", System.currentTimeMillis())
                                    )
                                )
                            }
                        }
                    }
                    InboxSyncResult.Synced(items)
                }
            }.getOrElse { err ->
                InboxSyncResult.Failed("Inbox sync error: ${err.message ?: "Network error"}")
            }
        }

    private suspend fun fetchFirebaseIdTokenOrNull(): String? = runCatching {
        FirebaseAuth.getInstance().currentUser?.getIdToken(false)?.await()?.token
    }.getOrNull()
}

data class ESignatureRequestPayload(
    val backendBaseUrl: String,
    val agreementId: String,
    val versionNumber: Int,
    val companyName: String,
    val studioSignatoryName: String,
    val studioSignatoryEmail: String,
    val partnerRepresentativeName: String,
    val partnerRepresentativeEmail: String,
    val draftPdfPath: String
)

sealed class ESignatureResult {
    data class EnvelopeCreated(
        val providerName: String,
        val envelopeId: String,
        val verificationHash: String,
        val isCompletedAndLegallyVerified: Boolean
    ) : ESignatureResult()

    data class NotConfigured(val reason: String) : ESignatureResult()
    data class Failed(val errorMessage: String) : ESignatureResult()
}

interface PartnershipESignatureGateway {
    suspend fun submitForVerifiedSignature(payload: ESignatureRequestPayload): ESignatureResult
}

class HttpsPartnershipESignatureGateway(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()
) : PartnershipESignatureGateway {

    override suspend fun submitForVerifiedSignature(payload: ESignatureRequestPayload): ESignatureResult =
        withContext(Dispatchers.IO) {
            val validUrl = PartnershipSecurityValidator.validateHttpsUrl(payload.backendBaseUrl, allowBlank = false)
                .getOrElse {
                    return@withContext ESignatureResult.NotConfigured(
                        "E-SIGNATURE PROVIDER NOT CONFIGURED: Configure an authorized electronic-signature backend (e.g. DocuSign / Adobe Sign / Dropbox Sign). Typed names or unsigned PDFs are NEVER treated as legally verified signatures."
                    )
                }
            val idToken = runCatching {
                FirebaseAuth.getInstance().currentUser?.getIdToken(false)?.await()?.token
            }.getOrNull()
                ?: return@withContext ESignatureResult.NotConfigured(
                    "Sign in with your authorized Firebase account before submitting an agreement for e-signature."
                )

            val json = JSONObject().apply {
                put("agreementId", payload.agreementId)
                put("versionNumber", payload.versionNumber)
                put("companyName", payload.companyName)
                put("studioSignatoryName", payload.studioSignatoryName)
                put("studioSignatoryEmail", payload.studioSignatoryEmail)
                put("partnerRepresentativeName", payload.partnerRepresentativeName)
                put("partnerRepresentativeEmail", payload.partnerRepresentativeEmail)
            }

            val request = Request.Builder()
                .url("$validUrl/v1/partnerships/esignature/envelopes")
                .addHeader("Authorization", "Bearer $idToken")
                .addHeader("Content-Type", "application/json")
                .post(json.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            runCatching {
                httpClient.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext ESignatureResult.Failed("E-signature backend rejected request (HTTP ${response.code}).")
                    }
                    val parsed = JSONObject(raw)
                    val envelopeId = parsed.optString("envelopeId").trim()
                    val verificationHash = parsed.optString("verificationHash").trim()
                    if (envelopeId.isEmpty() || verificationHash.isEmpty()) {
                        return@withContext ESignatureResult.Failed("E-signature provider did not return a verified envelope ID & hash.")
                    }
                    ESignatureResult.EnvelopeCreated(
                        providerName = parsed.optString("providerName", "Verified E-Signature Provider"),
                        envelopeId = envelopeId,
                        verificationHash = verificationHash,
                        isCompletedAndLegallyVerified = parsed.optBoolean("completed", false)
                    )
                }
            }.getOrElse { err ->
                ESignatureResult.Failed("E-signature backend connection error: ${err.message ?: "Network unreachable"}")
            }
        }
}
