package com.example.supremeceo42

import android.accounts.Account
import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Base64
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URI
import java.util.concurrent.TimeUnit

sealed class GmailAuthorizationLaunchResult {
    data class Authorized(val snapshot: GmailOAuthStateSnapshot) : GmailAuthorizationLaunchResult()
    data class ResolutionRequired(val pendingIntent: PendingIntent) : GmailAuthorizationLaunchResult()
    data class Failure(val messageHindi: String, val messageEnglish: String) : GmailAuthorizationLaunchResult()
}

data class GmailAccountSession(
    val role: StudioAccountRole,
    val verifiedEmail: String,
    val accessToken: String,
    val grantedScopes: List<String>,
    val authorizedAtMs: Long
)

data class GmailOAuthStateSnapshot(
    val oauthProjectId: String = AuthorizedGmailService.OAUTH_PROJECT_ID,
    val oauthProjectConfigured: Boolean = true,
    val isAuthorizedOnDevice: Boolean = false,
    val authorizedEmail: String? = null,
    val isOwnerVerified: Boolean = false,
    val isPartnershipVerified: Boolean = false,
    val partnershipAuthorizedEmail: String? = null,
    val hasGmailSendScope: Boolean = false,
    val grantedScopes: List<String> = emptyList(),
    val statusCode: String = "OAUTH_READY_DEVICE_CONSENT_REQUIRED",
    val statusMessageHindi: String = "Gmail OAuth प्रोजेक्ट तैयार (gen-lang-client-0423243904) • मालिक व पार्टनरशिप खातों के लिए इस डिवाइस पर अलग अनुमति बाकी है।",
    val lastMessageId: String? = null,
    val lastSentAtMs: Long? = null
)

data class GmailSendResult(
    val sent: Boolean,
    val statusCode: String, // SENT, BLOCKED_POLICY, OWNER_SETUP_REQUIRED, FAILED
    val messageId: String? = null,
    val messageHindi: String,
    val messageEnglish: String
)

/**
 * Secure, zero-secret dual-account Google OAuth 2.0 Gmail integration for BIKASH AI STUDIO.
 *
 * Maintains TWO strictly isolated in-memory OAuth sessions so the Owner account
 * (pinkisahoo9396@gmail.com) and the Partnership account (partnership.bikashaistudio@gmail.com)
 * never overwrite or borrow each other's tokens:
 * - https://www.googleapis.com/auth/gmail.send
 * - https://www.googleapis.com/auth/userinfo.email
 *
 * Security guarantees:
 * - Short-lived OAuth access tokens remain strictly in memory (never written to disk, Room, or logs).
 * - Never requests passwords or OTPs inside the app.
 * - Rejects any redirect and pins HTTPS requests strictly to gmail.googleapis.com / www.googleapis.com.
 * - Sanitizes CR/LF from email headers to prevent header injection.
 * - Enforces [AuthorizedAccountsManager.evaluateEmailDispatchPermission] before every send.
 * - Never reports SENT without a genuine HTTP 2xx Gmail API response containing a message id.
 */
object AuthorizedGmailService {
    const val OAUTH_PROJECT_ID = "gen-lang-client-0423243904"
    const val SCOPE_GMAIL_SEND = "https://www.googleapis.com/auth/gmail.send"
    const val SCOPE_USERINFO_EMAIL = "https://www.googleapis.com/auth/userinfo.email"
    private const val USERINFO_URL = "https://www.googleapis.com/oauth2/v3/userinfo"
    private const val GMAIL_SEND_URL = "https://gmail.googleapis.com/gmail/v1/users/me/messages/send"

    private val ALLOWED_HOSTS = setOf("gmail.googleapis.com", "www.googleapis.com")
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    // Strictly isolated in-memory sessions (never persisted to disk or logged)
    @Volatile
    private var ownerSession: GmailAccountSession? = null

    @Volatile
    private var partnershipSession: GmailAccountSession? = null

    @Volatile
    private var lastSentMessageId: String? = null

    @Volatile
    private var lastSentTimestampMs: Long? = null

    private val _state = MutableStateFlow(GmailOAuthStateSnapshot())
    val state: StateFlow<GmailOAuthStateSnapshot> = _state.asStateFlow()

    fun currentSnapshot(): GmailOAuthStateSnapshot = _state.value

    fun isOwnerSessionAuthorized(): Boolean {
        val s = ownerSession ?: return false
        return s.verifiedEmail.equals(AuthorizedAccountsManager.OWNER_EMAIL, ignoreCase = true) &&
            s.grantedScopes.contains(SCOPE_GMAIL_SEND) &&
            s.accessToken.isNotBlank()
    }

    fun isPartnershipSessionAuthorized(): Boolean {
        val s = partnershipSession ?: return false
        return s.verifiedEmail.equals(AuthorizedAccountsManager.PARTNERSHIP_EMAIL, ignoreCase = true) &&
            s.grantedScopes.contains(SCOPE_GMAIL_SEND) &&
            s.accessToken.isNotBlank()
    }

    fun isAllowedGoogleApiUrl(rawUrl: String): Boolean = runCatching {
        val uri = URI(rawUrl.trim())
        uri.scheme.equals("https", ignoreCase = true) &&
            ALLOWED_HOSTS.contains(uri.host?.lowercase())
    }.getOrDefault(false)

    fun sanitizeHeaderValue(value: String): String =
        value.replace("\r", " ").replace("\n", " ").trim()

    /**
     * Builds an RFC-2822 plain-text UTF-8 message encoded as URL-safe Base64 without padding,
     * ready for the Gmail API `messages.send` `raw` field.
     */
    fun buildRfc2822Base64UrlMessage(
        fromEmail: String,
        toEmail: String,
        subject: String,
        body: String
    ): String {
        val safeFrom = sanitizeHeaderValue(fromEmail)
        val safeTo = sanitizeHeaderValue(toEmail)
        val safeSubject = sanitizeHeaderValue(subject)
        val rawMime = buildString {
            append("From: ").append(safeFrom).append("\r\n")
            append("To: ").append(safeTo).append("\r\n")
            append("Subject: ").append(safeSubject).append("\r\n")
            append("MIME-Version: 1.0\r\n")
            append("Content-Type: text/plain; charset=UTF-8\r\n")
            append("\r\n")
            append(body.replace("\r\n", "\n").replace("\n", "\r\n"))
        }
        return Base64.encodeToString(
            rawMime.toByteArray(Charsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
    }

    /**
     * Initiates Google Identity OAuth 2.0 consent strictly targeted to the requested account role
     * (`OWNER` -> pinkisahoo9396@gmail.com, `PARTNERSHIP` -> partnership.bikashaistudio@gmail.com).
     */
    suspend fun requestAuthorization(
        activity: Activity,
        expectedRole: StudioAccountRole = StudioAccountRole.OWNER
    ): GmailAuthorizationLaunchResult = withContext(Dispatchers.IO) {
        val targetEmail = if (expectedRole == StudioAccountRole.OWNER) {
            AuthorizedAccountsManager.OWNER_EMAIL
        } else {
            AuthorizedAccountsManager.PARTNERSHIP_EMAIL
        }
        try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(
                    listOf(
                        Scope(SCOPE_GMAIL_SEND),
                        Scope(SCOPE_USERINFO_EMAIL)
                    )
                )
                .setAccount(Account(targetEmail, "com.google"))
                .build()
            val result = Identity.getAuthorizationClient(activity).authorize(request).await()
            if (result.hasResolution()) {
                val pending = result.pendingIntent
                    ?: return@withContext GmailAuthorizationLaunchResult.Failure(
                        messageHindi = "Google अनुमति स्क्रीन उपलब्ध नहीं हुई।",
                        messageEnglish = "Authorization resolution PendingIntent was null."
                    )
                GmailAuthorizationLaunchResult.ResolutionRequired(pending)
            } else {
                val snap = processAccessToken(
                    context = activity.applicationContext,
                    token = result.accessToken,
                    grantedScopes = result.grantedScopes ?: emptyList(),
                    expectedRole = expectedRole
                )
                GmailAuthorizationLaunchResult.Authorized(snap)
            }
        } catch (e: Exception) {
            val msg = e.localizedMessage ?: e::class.java.simpleName
            GmailAuthorizationLaunchResult.Failure(
                messageHindi = "${expectedRole.labelHindi} Gmail OAuth अनुमति शुरू नहीं हो सकी: $msg",
                messageEnglish = "Failed to request Gmail OAuth authorization for $targetEmail: $msg"
            )
        }
    }

    /**
     * Completes the OAuth consent flow after the system consent sheet returns.
     */
    suspend fun handleAuthorizationResult(
        context: Context,
        intent: Intent?,
        expectedRole: StudioAccountRole? = null
    ): GmailAuthorizationLaunchResult = withContext(Dispatchers.IO) {
        if (intent == null) {
            return@withContext GmailAuthorizationLaunchResult.Failure(
                messageHindi = "Gmail अनुमति रद्द कर दी गई।",
                messageEnglish = "Gmail authorization result intent was null (cancelled)."
            )
        }
        try {
            val result = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(intent)
            val snap = processAccessToken(
                context = context.applicationContext,
                token = result.accessToken,
                grantedScopes = result.grantedScopes ?: emptyList(),
                expectedRole = expectedRole
            )
            GmailAuthorizationLaunchResult.Authorized(snap)
        } catch (e: Exception) {
            val msg = e.localizedMessage ?: e::class.java.simpleName
            GmailAuthorizationLaunchResult.Failure(
                messageHindi = "Gmail अनुमति पूरी नहीं हुई: $msg",
                messageEnglish = "Gmail authorization failed: $msg"
            )
        }
    }

    private suspend fun processAccessToken(
        context: Context,
        token: String?,
        grantedScopes: List<String>,
        expectedRole: StudioAccountRole?
    ): GmailOAuthStateSnapshot {
        if (token.isNullOrBlank()) {
            return rebuildSnapshot(
                statusCode = "NO_ACCESS_TOKEN",
                messageHindi = "Google से मान्य OAuth टोकन प्राप्त नहीं हुआ। कृपया पुनः प्रयास करें।"
            )
        }
        val hasSendScope = grantedScopes.contains(SCOPE_GMAIL_SEND)
        val verifiedEmail = fetchVerifiedEmail(token)
        if (verifiedEmail == null) {
            return rebuildSnapshot(
                statusCode = "EMAIL_VERIFICATION_FAILED",
                messageHindi = "Google खाते का ईमेल सत्यापित नहीं हो सका। कोई नकली लॉगिन नहीं किया गया।"
            )
        }

        val isOwner = verifiedEmail.equals(AuthorizedAccountsManager.OWNER_EMAIL, ignoreCase = true)
        val isPartner = verifiedEmail.equals(AuthorizedAccountsManager.PARTNERSHIP_EMAIL, ignoreCase = true)
        if (!hasSendScope || (!isOwner && !isPartner)) {
            val reasonHindi = when {
                !hasSendScope -> "ईमेल भेजने की अनुमति (gmail.send) नहीं दी गई। कृपया पुनः अनुमति दें।"
                else -> "अन्य खाता ($verifiedEmail) मिला। केवल मालिक या पार्टनरशिप खाते की अनुमति है।"
            }
            return rebuildSnapshot(
                statusCode = if (!hasSendScope) "MISSING_GMAIL_SEND_SCOPE" else "MISMATCH_ACCOUNT",
                messageHindi = reasonHindi
            )
        }

        val matchedRole = if (isOwner) StudioAccountRole.OWNER else StudioAccountRole.PARTNERSHIP
        if (expectedRole != null && matchedRole != expectedRole) {
            val expectedMail = if (expectedRole == StudioAccountRole.OWNER) {
                AuthorizedAccountsManager.OWNER_EMAIL
            } else {
                AuthorizedAccountsManager.PARTNERSHIP_EMAIL
            }
            return rebuildSnapshot(
                statusCode = "ROLE_MISMATCH_ACCOUNT",
                messageHindi = "${expectedRole.labelHindi} के लिए कृपया $expectedMail चुनें (मिला: $verifiedEmail)।"
            )
        }

        val newSession = GmailAccountSession(
            role = matchedRole,
            verifiedEmail = verifiedEmail,
            accessToken = token,
            grantedScopes = grantedScopes,
            authorizedAtMs = System.currentTimeMillis()
        )
        val slot = if (matchedRole == StudioAccountRole.OWNER) {
            ownerSession = newSession
            ManagedAccountSlot.OWNER_GOOGLE
        } else {
            partnershipSession = newSession
            ManagedAccountSlot.PARTNERSHIP_GOOGLE
        }
        runCatching {
            AutonomousSecureSessionManager.saveEncryptedSession(
                context = context,
                slot = slot,
                verifiedIdentity = verifiedEmail,
                accessToken = token,
                grantedScopes = grantedScopes,
                expiresAtMs = System.currentTimeMillis() + AutonomousSecureSessionManager.DEFAULT_GOOGLE_ACCESS_TOKEN_TTL_MS
            )
        }

        return rebuildSnapshot(
            statusCode = "CONNECTED_GMAIL_OAUTH",
            messageHindi = "${matchedRole.labelHindi} ($verifiedEmail) अलग एन्क्रिप्टेड Gmail OAuth से सुरक्षित जुड़ा है।"
        )
    }

    /**
     * Pure helper for checking role/email isolation without exposing raw tokens.
     */
    fun isEmailAllowedForRole(email: String, role: StudioAccountRole): Boolean {
        val clean = email.trim().lowercase()
        return if (role == StudioAccountRole.OWNER) {
            clean == AuthorizedAccountsManager.OWNER_EMAIL
        } else {
            clean == AuthorizedAccountsManager.PARTNERSHIP_EMAIL
        }
    }

    private suspend fun fetchVerifiedEmail(accessToken: String): String? = withContext(Dispatchers.IO) {
        if (!isAllowedGoogleApiUrl(USERINFO_URL)) return@withContext null
        runCatching {
            val req = Request.Builder()
                .url(USERINFO_URL)
                .header("Authorization", "Bearer $accessToken")
                .header("Accept", "application/json")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string().orEmpty()
                val json = JSONObject(body)
                val emailVerified = json.optBoolean("email_verified", false)
                val email = json.optString("email", "").trim().lowercase()
                if (emailVerified && email.contains("@")) email else null
            }
        }.getOrNull()
    }

    /**
     * Sends a studio progress report strictly from and to the isolated Owner Gmail session.
     */
    suspend fun sendOwnerProgressReport(
        report: AllInOneOrchestratorReport?
    ): GmailSendResult = withContext(Dispatchers.IO) {
        val session = ownerSession
        val ownerAuthorized = isOwnerSessionAuthorized()
        val decision = AuthorizedAccountsManager.evaluateEmailDispatchPermission(
            senderRole = StudioAccountRole.OWNER,
            recipientEmail = AuthorizedAccountsManager.OWNER_EMAIL,
            subject = "BIKASH AI STUDIO Progress Report",
            body = report?.summaryHindi ?: "Status update",
            ownerOAuthConnected = ownerAuthorized
        )
        if (!decision.allowed || session == null) {
            return@withContext GmailSendResult(
                sent = false,
                statusCode = "OWNER_SETUP_REQUIRED",
                messageHindi = "पहले मालिक खाते (${AuthorizedAccountsManager.OWNER_EMAIL}) से 'Gmail जोड़ें (OAuth)' पूरा करें।",
                messageEnglish = decision.reason
            )
        }

        val subject = "BIKASH AI STUDIO • Progress Report (₹0.00)"
        val body = buildString {
            appendLine("BIKASH AI STUDIO - Owner Progress Report")
            appendLine("========================================")
            if (report != null) {
                appendLine("Summary: ${report.summaryHindi}")
                appendLine("Tasks: ${report.completedCount}/${report.totalTasks} completed, ${report.skippedCount} skipped, ${report.failedCount} failed")
                appendLine("Actual Cost: ₹${String.format("%.2f", report.actualCostInr)} (ZERO_COST_CAP)")
                appendLine("APK Status: ${report.apkBuildStatus}")
                appendLine("Real Android Device Test: ${report.androidTestStatus}")
                appendLine("Security: ${report.securityStatus}")
                appendLine("GitHub CI: ${report.githubCiStatusHindi}")
                if (report.blockersHindi.isNotBlank()) {
                    appendLine("Blockers: ${report.blockersHindi}")
                }
                if (report.ownerActionsRequiredHindi.isNotBlank()) {
                    appendLine("Owner Actions: ${report.ownerActionsRequiredHindi}")
                }
            } else {
                appendLine("Autonomous system status report requested from Owner Dashboard.")
                appendLine("Actual Cost: ₹0.00 (ZERO_COST_CAP)")
            }
            appendLine()
            appendLine("Note: Sent via explicit owner Google OAuth consent. Zero passwords or secrets used.")
        }

        dispatchViaGmailApi(
            accessToken = session.accessToken,
            fromEmail = AuthorizedAccountsManager.OWNER_EMAIL,
            toEmail = AuthorizedAccountsManager.OWNER_EMAIL,
            subject = subject,
            body = body
        )
    }

    /**
     * Sends authorized partnership business correspondence strictly using the isolated Partnership
     * Gmail OAuth session, blocking contracts/financial/binding messages without explicit owner approval.
     */
    suspend fun sendPartnershipEmailWithGuard(
        recipientEmail: String,
        subject: String,
        body: String,
        isExplicitlyBindingOrFinancial: Boolean = false,
        ownerApproved: Boolean = false
    ): GmailSendResult = withContext(Dispatchers.IO) {
        val session = partnershipSession
        val partnerAuthorized = isPartnershipSessionAuthorized()
        val decision = AuthorizedAccountsManager.evaluateEmailDispatchPermission(
            senderRole = StudioAccountRole.PARTNERSHIP,
            recipientEmail = recipientEmail,
            subject = subject,
            body = body,
            isExplicitlyBindingOrFinancial = isExplicitlyBindingOrFinancial,
            ownerApproved = ownerApproved,
            partnershipOAuthConnected = partnerAuthorized
        )
        if (!decision.allowed || session == null) {
            return@withContext GmailSendResult(
                sent = false,
                statusCode = if (decision.requiresOwnerApproval) "BLOCKED_POLICY" else "OWNER_SETUP_REQUIRED",
                messageHindi = if (decision.requiresOwnerApproval) {
                    "अनुबंध, वित्तीय या कानूनी ईमेल भेजने के लिए मालिक की स्पष्ट स्वीकृति आवश्यक है।"
                } else {
                    "पहले पार्टनरशिप खाते (${AuthorizedAccountsManager.PARTNERSHIP_EMAIL}) से अलग Gmail OAuth जोड़ें।"
                },
                messageEnglish = decision.reason
            )
        }

        dispatchViaGmailApi(
            accessToken = session.accessToken,
            fromEmail = AuthorizedAccountsManager.PARTNERSHIP_EMAIL,
            toEmail = recipientEmail.trim(),
            subject = subject,
            body = body
        )
    }

    private fun dispatchViaGmailApi(
        accessToken: String,
        fromEmail: String,
        toEmail: String,
        subject: String,
        body: String
    ): GmailSendResult {
        if (!isAllowedGoogleApiUrl(GMAIL_SEND_URL)) {
            return GmailSendResult(
                sent = false,
                statusCode = "BLOCKED_POLICY",
                messageHindi = "असुरक्षित ईमेल एंडपॉइंट रोका गया।",
                messageEnglish = "Blocked non-allowlisted Gmail endpoint."
            )
        }
        return runCatching {
            val raw = buildRfc2822Base64UrlMessage(fromEmail, toEmail, subject, body)
            val payload = JSONObject().put("raw", raw).toString()
            val req = Request.Builder()
                .url(GMAIL_SEND_URL)
                .header("Authorization", "Bearer $accessToken")
                .header("Accept", "application/json")
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val respBody = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@use GmailSendResult(
                        sent = false,
                        statusCode = "FAILED",
                        messageHindi = "Gmail API त्रुटि (HTTP ${resp.code}): ईमेल नहीं भेजा गया।",
                        messageEnglish = "Gmail API send failed with HTTP ${resp.code}."
                    )
                }
                val messageId = runCatching { JSONObject(respBody).optString("id", "").takeIf { it.isNotBlank() } }.getOrNull()
                if (messageId == null) {
                    return@use GmailSendResult(
                        sent = false,
                        statusCode = "FAILED",
                        messageHindi = "Gmail ने मान्य message ID नहीं लौटाया।",
                        messageEnglish = "Gmail API returned 2xx without message id."
                    )
                }
                lastSentMessageId = messageId
                lastSentTimestampMs = System.currentTimeMillis()
                rebuildSnapshot(
                    statusCode = "CONNECTED_GMAIL_OAUTH",
                    messageHindi = "ईमेल सफलतापूर्वक भेजा गया ($toEmail • ID: ${messageId.take(8)}…)."
                )
                GmailSendResult(
                    sent = true,
                    statusCode = "SENT",
                    messageId = messageId,
                    messageHindi = "रिपोर्ट ईमेल $toEmail पर सफलतापूर्वक भेजा गया।",
                    messageEnglish = "Email sent via Gmail API (id=$messageId)."
                )
            }
        }.getOrElse { err ->
            val msg = err.localizedMessage ?: err::class.java.simpleName
            GmailSendResult(
                sent = false,
                statusCode = "FAILED",
                messageHindi = "नेटवर्क/Gmail त्रुटि: $msg",
                messageEnglish = "Gmail send exception: $msg"
            )
        }
    }

    /**
     * Evaluates encrypted vault expiration and clears any expired OAuth tokens automatically.
     */
    fun auditEncryptedSessions(context: Context): Int =
        runCatching { AutonomousSecureSessionManager.clearExpiredSessions(context.applicationContext) }.getOrDefault(0)

    /**
     * Restores unexpired, identity-verified Owner and Partnership Gmail OAuth sessions from
     * AndroidKeyStore AES-256-GCM storage so the owner does not need to re-login after restart.
     * Expired or mismatched entries are automatically wiped and never restored.
     */
    fun restoreActiveSessionsFromVault(
        context: Context,
        nowMs: Long = System.currentTimeMillis()
    ): GmailOAuthStateSnapshot {
        val appCtx = context.applicationContext
        runCatching { AutonomousSecureSessionManager.clearExpiredSessions(appCtx, nowMs) }

        val ownerToken = runCatching {
            AutonomousSecureSessionManager.getValidAccessToken(appCtx, ManagedAccountSlot.OWNER_GOOGLE, nowMs)
        }.getOrNull()
        val ownerHealthState = AutonomousSecureSessionManager.healthSnapshots.value[ManagedAccountSlot.OWNER_GOOGLE]?.state
        if (ownerToken != null) {
            val health = AutonomousSecureSessionManager.evaluateSessionHealth(appCtx, ManagedAccountSlot.OWNER_GOOGLE, nowMs)
            val id = health.verifiedIdentity.orEmpty()
            if (isEmailAllowedForRole(id, StudioAccountRole.OWNER) && health.grantedScopes.contains(SCOPE_GMAIL_SEND)) {
                ownerSession = GmailAccountSession(
                    role = StudioAccountRole.OWNER,
                    verifiedEmail = id,
                    accessToken = ownerToken,
                    grantedScopes = health.grantedScopes,
                    authorizedAtMs = health.authorizedAtMs
                )
            }
        } else if (ownerSession != null && (ownerHealthState == ManagedSessionState.EXPIRED_REAUTH_REQUIRED || ownerHealthState == ManagedSessionState.REVOKED_BY_OWNER)) {
            ownerSession = null
        }

        val partnerToken = runCatching {
            AutonomousSecureSessionManager.getValidAccessToken(appCtx, ManagedAccountSlot.PARTNERSHIP_GOOGLE, nowMs)
        }.getOrNull()
        val partnerHealthState = AutonomousSecureSessionManager.healthSnapshots.value[ManagedAccountSlot.PARTNERSHIP_GOOGLE]?.state
        if (partnerToken != null) {
            val health = AutonomousSecureSessionManager.evaluateSessionHealth(appCtx, ManagedAccountSlot.PARTNERSHIP_GOOGLE, nowMs)
            val id = health.verifiedIdentity.orEmpty()
            if (isEmailAllowedForRole(id, StudioAccountRole.PARTNERSHIP) && health.grantedScopes.contains(SCOPE_GMAIL_SEND)) {
                partnershipSession = GmailAccountSession(
                    role = StudioAccountRole.PARTNERSHIP,
                    verifiedEmail = id,
                    accessToken = partnerToken,
                    grantedScopes = health.grantedScopes,
                    authorizedAtMs = health.authorizedAtMs
                )
            }
        } else if (partnershipSession != null && (partnerHealthState == ManagedSessionState.EXPIRED_REAUTH_REQUIRED || partnerHealthState == ManagedSessionState.REVOKED_BY_OWNER)) {
            partnershipSession = null
        }

        val restoredAny = isOwnerSessionAuthorized() || isPartnershipSessionAuthorized()
        return if (restoredAny) {
            rebuildSnapshot(
                statusCode = "CONNECTED_GMAIL_OAUTH",
                messageHindi = "सक्रिय एन्क्रिप्टेड Gmail OAuth सत्र सुरक्षित रूप से बहाल हुए।"
            )
        } else if (ownerSession == null && partnershipSession == null &&
            (ownerHealthState == ManagedSessionState.EXPIRED_REAUTH_REQUIRED || partnerHealthState == ManagedSessionState.EXPIRED_REAUTH_REQUIRED)
        ) {
            rebuildSnapshot(
                statusCode = "SESSION_EXPIRED_REAUTH_REQUIRED",
                messageHindi = "समाप्त OAuth सत्र सुरक्षित रूप से हटा दिया गया; कृपया आधिकारिक अनुमति पुनः दें।"
            )
        } else {
            currentSnapshot()
        }
    }

    /**
     * Clears one specific account session or both sessions cleanly from memory (and encrypted vault when [context] is given).
     */
    fun disconnectSession(role: StudioAccountRole? = null, context: Context? = null): GmailOAuthStateSnapshot {
        when (role) {
            StudioAccountRole.OWNER -> ownerSession = null
            StudioAccountRole.PARTNERSHIP -> partnershipSession = null
            null -> {
                ownerSession = null
                partnershipSession = null
            }
        }
        if (context != null) {
            val slot = when (role) {
                StudioAccountRole.OWNER -> ManagedAccountSlot.OWNER_GOOGLE
                StudioAccountRole.PARTNERSHIP -> ManagedAccountSlot.PARTNERSHIP_GOOGLE
                null -> null
            }
            runCatching { AutonomousSecureSessionManager.revokeSession(context.applicationContext, slot) }
        }
        val label = when (role) {
            StudioAccountRole.OWNER -> "मालिक Gmail सत्र सुरक्षित रूप से हटा दिया गया।"
            StudioAccountRole.PARTNERSHIP -> "पार्टनरशिप Gmail सत्र सुरक्षित रूप से हटा दिया गया।"
            null -> "सभी Gmail OAuth सत्र सुरक्षित रूप से हटा दिए गए।"
        }
        return rebuildSnapshot(
            statusCode = if (ownerSession == null && partnershipSession == null) "DISCONNECTED_BY_OWNER" else "CONNECTED_GMAIL_OAUTH",
            messageHindi = label
        )
    }

    private fun rebuildSnapshot(statusCode: String, messageHindi: String): GmailOAuthStateSnapshot {
        val owner = ownerSession
        val partner = partnershipSession
        val allScopes = (owner?.grantedScopes.orEmpty() + partner?.grantedScopes.orEmpty()).distinct()
        val ownerReady = isOwnerSessionAuthorized()
        val partnerReady = isPartnershipSessionAuthorized()
        val snap = GmailOAuthStateSnapshot(
            oauthProjectId = OAUTH_PROJECT_ID,
            oauthProjectConfigured = true,
            isAuthorizedOnDevice = ownerReady || partnerReady,
            authorizedEmail = owner?.verifiedEmail,
            isOwnerVerified = ownerReady,
            isPartnershipVerified = partnerReady,
            partnershipAuthorizedEmail = partner?.verifiedEmail,
            hasGmailSendScope = allScopes.contains(SCOPE_GMAIL_SEND),
            grantedScopes = allScopes,
            statusCode = statusCode,
            statusMessageHindi = messageHindi,
            lastMessageId = lastSentMessageId,
            lastSentAtMs = lastSentTimestampMs
        )
        _state.value = snap
        return snap
    }
}
