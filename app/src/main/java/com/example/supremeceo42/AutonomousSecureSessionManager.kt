package com.example.supremeceo42

import android.content.Context
import com.example.security.EncryptedSecretManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.util.concurrent.TimeUnit

enum class ManagedAccountSlot(
    val storageKey: String,
    val expectedIdentity: String,
    val labelHindi: String
) {
    OWNER_GOOGLE(
        storageKey = "oauth_session_owner_google",
        expectedIdentity = AuthorizedAccountsManager.OWNER_EMAIL,
        labelHindi = "मालिक Google खाता"
    ),
    PARTNERSHIP_GOOGLE(
        storageKey = "oauth_session_partnership_google",
        expectedIdentity = AuthorizedAccountsManager.PARTNERSHIP_EMAIL,
        labelHindi = "पार्टनरशिप Google खाता"
    ),
    GITHUB_OAUTH(
        storageKey = "oauth_session_github",
        expectedIdentity = AuthorizedGitHubCiMonitor.GITHUB_OWNER,
        labelHindi = "GitHub खाता"
    )
}

enum class ManagedSessionState {
    OWNER_SETUP_REQUIRED,
    ACTIVE,
    EXPIRING_SOON,
    EXPIRED_REAUTH_REQUIRED,
    REVOKED_BY_OWNER
}

/**
 * Redacted, UI-safe status snapshot for an encrypted OAuth account session.
 * Raw access/refresh tokens are NEVER included in this model or any log output.
 */
data class SessionHealthSnapshot(
    val slot: ManagedAccountSlot,
    val state: ManagedSessionState,
    val verifiedIdentity: String? = null,
    val grantedScopes: List<String> = emptyList(),
    val authorizedAtMs: Long = 0L,
    val expiresAtMs: Long = 0L,
    val encryptedVaultActive: Boolean = true,
    val hasRefreshCapability: Boolean = false,
    val detailHindi: String
)

data class GitHubDeviceCodeResult(
    val started: Boolean,
    val statusCode: String, // DEVICE_CODE_READY, OWNER_SETUP_REQUIRED, FAILED
    val userCode: String? = null,
    val verificationUri: String? = null,
    val deviceCode: String? = null,
    val intervalSeconds: Int = 5,
    val expiresInSeconds: Int = 900,
    val messageHindi: String
)

data class GitHubTokenPollResult(
    val authorized: Boolean,
    val statusCode: String, // AUTHORIZED, AUTHORIZATION_PENDING, SLOW_DOWN, EXPIRED_TOKEN, ACCESS_DENIED, ROLE_MISMATCH_ACCOUNT, OWNER_SETUP_REQUIRED, FAILED
    val verifiedLogin: String? = null,
    val messageHindi: String
)

/**
 * Hardware/Keystore-backed AES-256-GCM OAuth Session & Expiration Manager for BIKASH AI STUDIO.
 *
 * Manages three strictly isolated account slots:
 * - [ManagedAccountSlot.OWNER_GOOGLE] (`pinkisahoo9396@gmail.com`)
 * - [ManagedAccountSlot.PARTNERSHIP_GOOGLE] (`partnership.bikashaistudio@gmail.com`)
 * - [ManagedAccountSlot.GITHUB_OAUTH] (`pinkisahoo9396-bit`)
 *
 * Security guarantees:
 * - Delegates encryption exclusively to [EncryptedSecretManager] (AndroidKeyStore AES-256-GCM,
 *   12-byte ephemeral IV, 128-bit authentication tag, zeroized plaintext byte arrays).
 * - Never requests passwords or OTPs inside the app; never bypasses MFA or account security.
 * - Pins outbound OAuth HTTPS requests strictly to `github.com` and `api.github.com` with redirects disabled.
 * - Automatically detects and wipes expired encrypted sessions so stale credentials never linger.
 * - Never hardcodes OAuth client secrets; GitHub Device Flow requires a registered public client ID.
 */
object AutonomousSecureSessionManager {
    const val GITHUB_DEVICE_CODE_URL = "https://github.com/login/device/code"
    const val GITHUB_TOKEN_URL = "https://github.com/login/oauth/access_token"
    const val GITHUB_USER_URL = "https://api.github.com/user"

    const val DEFAULT_GOOGLE_ACCESS_TOKEN_TTL_MS = 55L * 60L * 1000L // Conservative 55 min TTL
    const val EXPIRING_SOON_WINDOW_MS = 10L * 60L * 1000L // 10 min warning window
    const val DEFAULT_GITHUB_SCOPES = "repo read:org workflow"

    private val ALLOWED_GITHUB_HOSTS = setOf("github.com", "api.github.com")

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    private val _healthSnapshots = MutableStateFlow<Map<ManagedAccountSlot, SessionHealthSnapshot>>(
        ManagedAccountSlot.entries.associateWith { slot ->
            SessionHealthSnapshot(
                slot = slot,
                state = ManagedSessionState.OWNER_SETUP_REQUIRED,
                detailHindi = "${slot.labelHindi} (${slot.expectedIdentity}) के लिए एक बार आधिकारिक OAuth अनुमति बाकी है।"
            )
        }
    )
    val healthSnapshots: StateFlow<Map<ManagedAccountSlot, SessionHealthSnapshot>> =
        _healthSnapshots.asStateFlow()

    fun isAllowedGitHubUrl(rawUrl: String): Boolean = runCatching {
        val uri = URI(rawUrl.trim())
        uri.scheme.equals("https", ignoreCase = true) &&
            ALLOWED_GITHUB_HOSTS.contains(uri.host?.lowercase())
    }.getOrDefault(false)

    fun isIdentityAllowedForSlot(slot: ManagedAccountSlot, identity: String): Boolean {
        val clean = identity.trim().lowercase()
        return clean.isNotEmpty() && clean == slot.expectedIdentity.trim().lowercase()
    }

    /**
     * Encrypts and stores an authorized OAuth session strictly inside [EncryptedSecretManager]
     * only after verifying the identity matches the target [ManagedAccountSlot].
     */
    fun saveEncryptedSession(
        context: Context,
        slot: ManagedAccountSlot,
        verifiedIdentity: String,
        accessToken: String,
        grantedScopes: List<String>,
        expiresAtMs: Long,
        refreshToken: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        val cleanIdentity = verifiedIdentity.trim()
        val cleanToken = accessToken.trim()
        if (cleanToken.isEmpty() || !isIdentityAllowedForSlot(slot, cleanIdentity)) {
            return false
        }
        val scopesArr = JSONArray()
        grantedScopes.distinct().forEach { scopesArr.put(it) }
        val payload = JSONObject()
            .put("identity", cleanIdentity)
            .put("accessToken", cleanToken)
            .put("scopes", scopesArr)
            .put("authorizedAtMs", nowMs)
            .put("expiresAtMs", expiresAtMs)
            .apply {
                if (!refreshToken.isNullOrBlank()) {
                    put("refreshToken", refreshToken.trim())
                }
            }
            .toString()

        val stored = EncryptedSecretManager.getInstance(context).saveSecret(slot.storageKey, payload)
        if (stored) {
            refreshHealthMap(context, nowMs)
        }
        return stored
    }

    /**
     * Reads the decrypted access token strictly for immediate authenticated API use.
     * Automatically wipes expired sessions and returns null if expired/missing/mismatched.
     */
    fun getValidAccessToken(
        context: Context,
        slot: ManagedAccountSlot,
        nowMs: Long = System.currentTimeMillis()
    ): String? {
        val vault = EncryptedSecretManager.getInstance(context)
        val raw = vault.getSecret(slot.storageKey) ?: return null
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: run {
            vault.removeSecret(slot.storageKey)
            return null
        }
        val identity = json.optString("identity", "")
        val token = json.optString("accessToken", "")
        val expiresAtMs = json.optLong("expiresAtMs", 0L)
        if (!isIdentityAllowedForSlot(slot, identity) || token.isBlank()) {
            vault.removeSecret(slot.storageKey)
            refreshHealthMap(context, nowMs)
            return null
        }
        if (expiresAtMs in 1L..nowMs) {
            vault.removeSecret(slot.storageKey)
            updateSnapshot(
                slot,
                SessionHealthSnapshot(
                    slot = slot,
                    state = ManagedSessionState.EXPIRED_REAUTH_REQUIRED,
                    verifiedIdentity = identity,
                    authorizedAtMs = json.optLong("authorizedAtMs", 0L),
                    expiresAtMs = expiresAtMs,
                    detailHindi = "${slot.labelHindi} सत्र की समय-सीमा समाप्त हुई; कृपया आधिकारिक OAuth से पुनः सत्यापित करें।"
                )
            )
            return null
        }
        return token
    }

    /**
     * Evaluates encrypted session health for [slot] without returning raw tokens.
     */
    fun evaluateSessionHealth(
        context: Context,
        slot: ManagedAccountSlot,
        nowMs: Long = System.currentTimeMillis()
    ): SessionHealthSnapshot {
        val vault = EncryptedSecretManager.getInstance(context)
        val raw = vault.getSecret(slot.storageKey)
            ?: return SessionHealthSnapshot(
                slot = slot,
                state = ManagedSessionState.OWNER_SETUP_REQUIRED,
                detailHindi = "${slot.labelHindi} (${slot.expectedIdentity}) के लिए एक बार आधिकारिक OAuth अनुमति बाकी है।"
            )

        val json = runCatching { JSONObject(raw) }.getOrNull()
            ?: return SessionHealthSnapshot(
                slot = slot,
                state = ManagedSessionState.EXPIRED_REAUTH_REQUIRED,
                detailHindi = "${slot.labelHindi} एन्क्रिप्टेड सत्र पढ़ा नहीं जा सका; पुनः अनुमति दें।"
            )

        val identity = json.optString("identity", "")
        val authorizedAtMs = json.optLong("authorizedAtMs", 0L)
        val expiresAtMs = json.optLong("expiresAtMs", 0L)
        val hasRefresh = json.optString("refreshToken", "").isNotBlank()
        val scopesArr = json.optJSONArray("scopes") ?: JSONArray()
        val scopes = buildList {
            for (i in 0 until scopesArr.length()) {
                val s = scopesArr.optString(i).trim()
                if (s.isNotEmpty()) add(s)
            }
        }

        if (!isIdentityAllowedForSlot(slot, identity)) {
            vault.removeSecret(slot.storageKey)
            return SessionHealthSnapshot(
                slot = slot,
                state = ManagedSessionState.REVOKED_BY_OWNER,
                detailHindi = "${slot.labelHindi} में असंगत खाता मिला और सुरक्षित रूप से हटा दिया गया।"
            )
        }

        val state = when {
            expiresAtMs > 0L && nowMs >= expiresAtMs -> ManagedSessionState.EXPIRED_REAUTH_REQUIRED
            expiresAtMs > 0L && (expiresAtMs - nowMs) <= EXPIRING_SOON_WINDOW_MS -> ManagedSessionState.EXPIRING_SOON
            else -> ManagedSessionState.ACTIVE
        }
        val detail = when (state) {
            ManagedSessionState.ACTIVE -> "${slot.labelHindi} ($identity) AES-256-GCM वॉल्ट में सक्रिय और सुरक्षित है।"
            ManagedSessionState.EXPIRING_SOON -> "${slot.labelHindi} सत्र जल्द समाप्त होगा; पुनः सत्यापन की तैयारी रखें।"
            ManagedSessionState.EXPIRED_REAUTH_REQUIRED -> "${slot.labelHindi} सत्र समाप्त हुआ; कृपया आधिकारिक OAuth से पुनः लॉगिन करें।"
            else -> "${slot.labelHindi} अनुमति आवश्यक है।"
        }
        return SessionHealthSnapshot(
            slot = slot,
            state = state,
            verifiedIdentity = identity,
            grantedScopes = scopes,
            authorizedAtMs = authorizedAtMs,
            expiresAtMs = expiresAtMs,
            encryptedVaultActive = true,
            hasRefreshCapability = hasRefresh,
            detailHindi = detail
        )
    }

    /**
     * Automatically wipes any expired encrypted sessions so stale credentials never linger.
     * Returns the count of expired slots removed.
     */
    fun clearExpiredSessions(
        context: Context,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        val vault = EncryptedSecretManager.getInstance(context)
        var cleared = 0
        for (slot in ManagedAccountSlot.entries) {
            val snap = evaluateSessionHealth(context, slot, nowMs)
            if (snap.state == ManagedSessionState.EXPIRED_REAUTH_REQUIRED && vault.removeSecret(slot.storageKey)) {
                cleared++
            }
            updateSnapshot(slot, snap)
        }
        return cleared
    }

    /**
     * Revokes a single isolated account slot (or all slots when [slot] is null) from encrypted storage.
     */
    fun revokeSession(
        context: Context,
        slot: ManagedAccountSlot? = null
    ): Map<ManagedAccountSlot, SessionHealthSnapshot> {
        val vault = EncryptedSecretManager.getInstance(context)
        val targets = if (slot == null) ManagedAccountSlot.entries else listOf(slot)
        for (target in targets) {
            vault.removeSecret(target.storageKey)
            updateSnapshot(
                target,
                SessionHealthSnapshot(
                    slot = target,
                    state = ManagedSessionState.REVOKED_BY_OWNER,
                    detailHindi = "${target.labelHindi} एन्क्रिप्टेड सत्र मालिक द्वारा सुरक्षित रूप से हटा दिया गया।"
                )
            )
        }
        return _healthSnapshots.value
    }

    fun refreshHealthMap(
        context: Context,
        nowMs: Long = System.currentTimeMillis()
    ): Map<ManagedAccountSlot, SessionHealthSnapshot> {
        val updated = ManagedAccountSlot.entries.associateWith { slot ->
            evaluateSessionHealth(context, slot, nowMs)
        }
        _healthSnapshots.value = updated
        return updated
    }

    /**
     * Starts the official GitHub OAuth 2.0 Device Authorization Flow (zero passwords, zero client secrets).
     * Requires a registered GitHub OAuth App public client ID.
     */
    suspend fun startGitHubDeviceFlow(
        clientId: String,
        scope: String = DEFAULT_GITHUB_SCOPES,
        client: OkHttpClient = httpClient
    ): GitHubDeviceCodeResult = withContext(Dispatchers.IO) {
        val cleanClientId = clientId.trim()
        if (cleanClientId.isEmpty()) {
            return@withContext GitHubDeviceCodeResult(
                started = false,
                statusCode = "OWNER_SETUP_REQUIRED",
                messageHindi = "आधिकारिक GitHub OAuth शुरू करने के लिए GitHub OAuth App Public Client ID कॉन्फ़िगर करना आवश्यक है।"
            )
        }
        if (!isAllowedGitHubUrl(GITHUB_DEVICE_CODE_URL)) {
            return@withContext GitHubDeviceCodeResult(
                started = false,
                statusCode = "FAILED",
                messageHindi = "अमान्य GitHub OAuth एंडपॉइंट अस्वीकृत किया गया।"
            )
        }
        runCatching {
            val form = FormBody.Builder()
                .add("client_id", cleanClientId)
                .add("scope", scope)
                .build()
            val req = Request.Builder()
                .url(GITHUB_DEVICE_CODE_URL)
                .header("Accept", "application/json")
                .post(form)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@use GitHubDeviceCodeResult(
                        started = false,
                        statusCode = "FAILED",
                        messageHindi = "GitHub Device OAuth अनुरोध विफल (HTTP ${resp.code})।"
                    )
                }
                val json = JSONObject(resp.body?.string().orEmpty())
                val userCode = json.optString("user_code", "").takeIf { it.isNotBlank() }
                val deviceCode = json.optString("device_code", "").takeIf { it.isNotBlank() }
                val verifyUri = json.optString("verification_uri", "").takeIf {
                    it.startsWith("https://github.com/")
                }
                if (userCode == null || deviceCode == null || verifyUri == null) {
                    return@use GitHubDeviceCodeResult(
                        started = false,
                        statusCode = "FAILED",
                        messageHindi = "GitHub से मान्य Device Flow उत्तर प्राप्त नहीं हुआ।"
                    )
                }
                GitHubDeviceCodeResult(
                    started = true,
                    statusCode = "DEVICE_CODE_READY",
                    userCode = userCode,
                    verificationUri = verifyUri,
                    deviceCode = deviceCode,
                    intervalSeconds = json.optInt("interval", 5).coerceIn(5, 60),
                    expiresInSeconds = json.optInt("expires_in", 900).coerceIn(60, 1800),
                    messageHindi = "कृपया $verifyUri खोलकर कोड $userCode से आधिकारिक GitHub अनुमति पूरी करें।"
                )
            }
        }.getOrElse { err ->
            GitHubDeviceCodeResult(
                started = false,
                statusCode = "FAILED",
                messageHindi = "GitHub OAuth नेटवर्क त्रुटि: ${err::class.java.simpleName}"
            )
        }
    }

    /**
     * Polls the official GitHub Device Flow token endpoint and persists the verified token
     * strictly in [EncryptedSecretManager] only if the GitHub login matches `pinkisahoo9396-bit`.
     */
    suspend fun pollGitHubDeviceToken(
        context: Context,
        clientId: String,
        deviceCode: String,
        client: OkHttpClient = httpClient
    ): GitHubTokenPollResult = withContext(Dispatchers.IO) {
        val cleanClientId = clientId.trim()
        val cleanDeviceCode = deviceCode.trim()
        if (cleanClientId.isEmpty() || cleanDeviceCode.isEmpty()) {
            return@withContext GitHubTokenPollResult(
                authorized = false,
                statusCode = "OWNER_SETUP_REQUIRED",
                messageHindi = "GitHub OAuth Client ID या डिवाइस कोड उपलब्ध नहीं है।"
            )
        }
        if (!isAllowedGitHubUrl(GITHUB_TOKEN_URL) || !isAllowedGitHubUrl(GITHUB_USER_URL)) {
            return@withContext GitHubTokenPollResult(
                authorized = false,
                statusCode = "FAILED",
                messageHindi = "अमान्य GitHub एंडपॉइंट अस्वीकृत किया गया।"
            )
        }
        runCatching {
            val form = FormBody.Builder()
                .add("client_id", cleanClientId)
                .add("device_code", cleanDeviceCode)
                .add("grant_type", "urn:ietf:params:oauth:grant-type:device_code")
                .build()
            val req = Request.Builder()
                .url(GITHUB_TOKEN_URL)
                .header("Accept", "application/json")
                .post(form)
                .build()
            client.newCall(req).execute().use { resp ->
                val json = JSONObject(resp.body?.string().orEmpty())
                val error = json.optString("error", "")
                if (error.isNotBlank()) {
                    return@use when (error) {
                        "authorization_pending" -> GitHubTokenPollResult(
                            false, "AUTHORIZATION_PENDING", messageHindi = "ब्राउज़र में GitHub अनुमति की प्रतीक्षा है…"
                        )
                        "slow_down" -> GitHubTokenPollResult(
                            false, "SLOW_DOWN", messageHindi = "GitHub अनुरोध अंतराल बढ़ाकर पुनः प्रयास होगा।"
                        )
                        "expired_token" -> GitHubTokenPollResult(
                            false, "EXPIRED_TOKEN", messageHindi = "GitHub अनुमति कोड समाप्त हो गया; कृपया नया कोड बनाएँ।"
                        )
                        "access_denied" -> GitHubTokenPollResult(
                            false, "ACCESS_DENIED", messageHindi = "GitHub अनुमति रद्द कर दी गई।"
                        )
                        else -> GitHubTokenPollResult(
                            false, "FAILED", messageHindi = "GitHub OAuth त्रुटि: $error"
                        )
                    }
                }
                val token = json.optString("access_token", "").trim()
                if (token.isEmpty()) {
                    return@use GitHubTokenPollResult(
                        false, "FAILED", messageHindi = "GitHub से मान्य access token नहीं मिला।"
                    )
                }
                val scopeStr = json.optString("scope", "")
                val scopes = scopeStr.split(",", " ").map { it.trim() }.filter { it.isNotEmpty() }
                val expiresInSec = json.optLong("expires_in", 0L)
                val refreshToken = json.optString("refresh_token", "").takeIf { it.isNotBlank() }
                val login = verifyGitHubLogin(token, client)
                if (login == null || !isIdentityAllowedForSlot(ManagedAccountSlot.GITHUB_OAUTH, login)) {
                    return@use GitHubTokenPollResult(
                        authorized = false,
                        statusCode = "ROLE_MISMATCH_ACCOUNT",
                        verifiedLogin = login,
                        messageHindi = "केवल सत्यापित GitHub खाता (${AuthorizedGitHubCiMonitor.GITHUB_OWNER}) की अनुमति है।"
                    )
                }
                val expiresAtMs = if (expiresInSec > 0L) System.currentTimeMillis() + (expiresInSec * 1000L) else 0L
                val saved = saveEncryptedSession(
                    context = context,
                    slot = ManagedAccountSlot.GITHUB_OAUTH,
                    verifiedIdentity = login,
                    accessToken = token,
                    grantedScopes = scopes,
                    expiresAtMs = expiresAtMs,
                    refreshToken = refreshToken
                )
                if (!saved) {
                    GitHubTokenPollResult(false, "FAILED", login, "एन्क्रिप्टेड वॉल्ट में GitHub सत्र सहेजा नहीं जा सका।")
                } else {
                    GitHubTokenPollResult(
                        authorized = true,
                        statusCode = "AUTHORIZED",
                        verifiedLogin = login,
                        messageHindi = "GitHub खाता ($login) AES-256-GCM वॉल्ट में सुरक्षित रूप से जुड़ गया।"
                    )
                }
            }
        }.getOrElse { err ->
            GitHubTokenPollResult(
                authorized = false,
                statusCode = "FAILED",
                messageHindi = "GitHub OAuth त्रुटि: ${err::class.java.simpleName}"
            )
        }
    }

    private fun verifyGitHubLogin(accessToken: String, client: OkHttpClient): String? = runCatching {
        val req = Request.Builder()
            .url(GITHUB_USER_URL)
            .header("Authorization", "Bearer $accessToken")
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val json = JSONObject(resp.body?.string().orEmpty())
            json.optString("login", "").trim().takeIf { it.isNotEmpty() }
        }
    }.getOrNull()

    private fun updateSnapshot(slot: ManagedAccountSlot, snapshot: SessionHealthSnapshot) {
        _healthSnapshots.value = _healthSnapshots.value.toMutableMap().apply {
            put(slot, snapshot)
        }
    }
}
