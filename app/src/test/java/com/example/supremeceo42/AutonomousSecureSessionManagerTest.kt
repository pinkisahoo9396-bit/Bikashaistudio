package com.example.supremeceo42

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AutonomousSecureSessionManagerTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        AutonomousSecureSessionManager.revokeSession(context, null)
    }

    @After
    fun tearDown() {
        AutonomousSecureSessionManager.revokeSession(context, null)
    }

    @Test
    fun gitHubUrlAllowlistAcceptsOnlyOfficialHttpsHosts() {
        assertTrue(AutonomousSecureSessionManager.isAllowedGitHubUrl("https://github.com/login/device/code"))
        assertTrue(AutonomousSecureSessionManager.isAllowedGitHubUrl("https://api.github.com/user"))
        assertFalse(AutonomousSecureSessionManager.isAllowedGitHubUrl("http://api.github.com/user"))
        assertFalse(AutonomousSecureSessionManager.isAllowedGitHubUrl("https://github.com.evil.example/login/device/code"))
        assertFalse(AutonomousSecureSessionManager.isAllowedGitHubUrl("https://evil.example/user"))
    }

    @Test
    fun encryptedVaultIsolatesOwnerPartnershipAndGitHubSessions() {
        val now = 1_700_000_000_000L
        val future = now + 60L * 60L * 1000L

        assertTrue(
            AutonomousSecureSessionManager.saveEncryptedSession(
                context = context,
                slot = ManagedAccountSlot.OWNER_GOOGLE,
                verifiedIdentity = AuthorizedAccountsManager.OWNER_EMAIL,
                accessToken = "test-owner-token-123",
                grantedScopes = listOf(AuthorizedGmailService.SCOPE_GMAIL_SEND),
                expiresAtMs = future,
                nowMs = now
            )
        )
        assertTrue(
            AutonomousSecureSessionManager.saveEncryptedSession(
                context = context,
                slot = ManagedAccountSlot.PARTNERSHIP_GOOGLE,
                verifiedIdentity = AuthorizedAccountsManager.PARTNERSHIP_EMAIL,
                accessToken = "test-partner-token-456",
                grantedScopes = listOf(AuthorizedGmailService.SCOPE_GMAIL_SEND),
                expiresAtMs = future,
                nowMs = now
            )
        )
        // Cross-role identity mismatch must be rejected
        assertFalse(
            AutonomousSecureSessionManager.saveEncryptedSession(
                context = context,
                slot = ManagedAccountSlot.PARTNERSHIP_GOOGLE,
                verifiedIdentity = AuthorizedAccountsManager.OWNER_EMAIL,
                accessToken = "should-be-rejected",
                grantedScopes = emptyList(),
                expiresAtMs = future,
                nowMs = now
            )
        )
        assertTrue(
            AutonomousSecureSessionManager.saveEncryptedSession(
                context = context,
                slot = ManagedAccountSlot.GITHUB_OAUTH,
                verifiedIdentity = AuthorizedGitHubCiMonitor.GITHUB_OWNER,
                accessToken = "test-github-token-789",
                grantedScopes = listOf("repo", "workflow"),
                expiresAtMs = 0L,
                nowMs = now
            )
        )

        assertEquals(
            "test-owner-token-123",
            AutonomousSecureSessionManager.getValidAccessToken(context, ManagedAccountSlot.OWNER_GOOGLE, now)
        )
        assertEquals(
            "test-partner-token-456",
            AutonomousSecureSessionManager.getValidAccessToken(context, ManagedAccountSlot.PARTNERSHIP_GOOGLE, now)
        )
        assertEquals(
            "test-github-token-789",
            AutonomousSecureSessionManager.getValidAccessToken(context, ManagedAccountSlot.GITHUB_OAUTH, now)
        )

        // Revoking Partnership must leave Owner and GitHub intact
        AutonomousSecureSessionManager.revokeSession(context, ManagedAccountSlot.PARTNERSHIP_GOOGLE)
        assertNull(
            AutonomousSecureSessionManager.getValidAccessToken(context, ManagedAccountSlot.PARTNERSHIP_GOOGLE, now)
        )
        assertNotNull(
            AutonomousSecureSessionManager.getValidAccessToken(context, ManagedAccountSlot.OWNER_GOOGLE, now)
        )
        assertNotNull(
            AutonomousSecureSessionManager.getValidAccessToken(context, ManagedAccountSlot.GITHUB_OAUTH, now)
        )
    }

    @Test
    fun expirationMonitorDetectsExpiringSoonAndWipesExpiredSessions() {
        val now = 1_700_000_000_000L
        val ttl = 30L * 60L * 1000L
        val expiresAt = now + ttl

        assertTrue(
            AutonomousSecureSessionManager.saveEncryptedSession(
                context = context,
                slot = ManagedAccountSlot.OWNER_GOOGLE,
                verifiedIdentity = AuthorizedAccountsManager.OWNER_EMAIL,
                accessToken = "short-lived-token",
                grantedScopes = listOf(AuthorizedGmailService.SCOPE_GMAIL_SEND),
                expiresAtMs = expiresAt,
                nowMs = now
            )
        )

        assertEquals(
            ManagedSessionState.ACTIVE,
            AutonomousSecureSessionManager.evaluateSessionHealth(context, ManagedAccountSlot.OWNER_GOOGLE, now).state
        )
        assertEquals(
            ManagedSessionState.EXPIRING_SOON,
            AutonomousSecureSessionManager.evaluateSessionHealth(
                context,
                ManagedAccountSlot.OWNER_GOOGLE,
                expiresAt - 2L * 60L * 1000L
            ).state
        )
        assertEquals(
            ManagedSessionState.EXPIRED_REAUTH_REQUIRED,
            AutonomousSecureSessionManager.evaluateSessionHealth(
                context,
                ManagedAccountSlot.OWNER_GOOGLE,
                expiresAt + 1_000L
            ).state
        )

        val wiped = AutonomousSecureSessionManager.clearExpiredSessions(context, expiresAt + 1_000L)
        assertEquals(1, wiped)
        assertNull(
            AutonomousSecureSessionManager.getValidAccessToken(
                context,
                ManagedAccountSlot.OWNER_GOOGLE,
                expiresAt + 1_000L
            )
        )
    }

    @Test
    fun gitHubDeviceFlowRequiresClientIdWithoutFakeLogin() = runTest {
        val start = AutonomousSecureSessionManager.startGitHubDeviceFlow(clientId = "")
        assertFalse(start.started)
        assertEquals("OWNER_SETUP_REQUIRED", start.statusCode)

        val poll = AutonomousSecureSessionManager.pollGitHubDeviceToken(
            context = context,
            clientId = "",
            deviceCode = ""
        )
        assertFalse(poll.authorized)
        assertEquals("OWNER_SETUP_REQUIRED", poll.statusCode)
    }

    @Test
    fun gmailServiceRestoresActiveVaultSessionAndWipesExpiredSession() {
        val now = System.currentTimeMillis()
        val future = now + 30L * 60L * 1000L
        val past = now - 5_000L

        assertTrue(
            AutonomousSecureSessionManager.saveEncryptedSession(
                context = context,
                slot = ManagedAccountSlot.OWNER_GOOGLE,
                verifiedIdentity = AuthorizedAccountsManager.OWNER_EMAIL,
                accessToken = "owner-active-restore-token",
                grantedScopes = listOf(AuthorizedGmailService.SCOPE_GMAIL_SEND, AuthorizedGmailService.SCOPE_USERINFO_EMAIL),
                expiresAtMs = future,
                nowMs = now
            )
        )
        assertTrue(
            AutonomousSecureSessionManager.saveEncryptedSession(
                context = context,
                slot = ManagedAccountSlot.PARTNERSHIP_GOOGLE,
                verifiedIdentity = AuthorizedAccountsManager.PARTNERSHIP_EMAIL,
                accessToken = "partner-expired-token",
                grantedScopes = listOf(AuthorizedGmailService.SCOPE_GMAIL_SEND),
                expiresAtMs = past,
                nowMs = now - 60_000L
            )
        )

        // Clear memory only so we verify restoration strictly from encrypted storage
        AuthorizedGmailService.disconnectSession(role = null, context = null)
        assertFalse(AuthorizedGmailService.isOwnerSessionAuthorized())
        assertFalse(AuthorizedGmailService.isPartnershipSessionAuthorized())

        val restored = AuthorizedGmailService.restoreActiveSessionsFromVault(context, nowMs = now)
        assertTrue(restored.isOwnerVerified)
        assertFalse(restored.isPartnershipVerified)
        assertEquals(AuthorizedAccountsManager.OWNER_EMAIL, restored.authorizedEmail)
        assertNull(AutonomousSecureSessionManager.getValidAccessToken(context, ManagedAccountSlot.PARTNERSHIP_GOOGLE, now))

        // Advance past Owner expiry -> must wipe vault AND clear in-memory session
        val afterExpiry = AuthorizedGmailService.restoreActiveSessionsFromVault(context, nowMs = future + 1_000L)
        assertFalse(afterExpiry.isOwnerVerified)
        assertFalse(AuthorizedGmailService.isOwnerSessionAuthorized())
        assertEquals("SESSION_EXPIRED_REAUTH_REQUIRED", afterExpiry.statusCode)
    }

    @Test
    fun gitHubCiMonitorUsesBearerTokenWhenAuthorizedAndPublicOtherwise() = runTest {
        var seenAuthHeader: String? = null
        val mockClient = okhttp3.OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                if (req.url.encodedPath.endsWith("/actions/runs")) {
                    seenAuthHeader = req.header("Authorization")
                    okhttp3.Response.Builder()
                        .request(req)
                        .protocol(okhttp3.Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(
                            """{"workflow_runs":[{"id":1,"name":"CI","head_branch":"main","status":"completed","conclusion":"success","html_url":"https://github.com/pinkisahoo9396-bit/Bikashaistudio","updated_at":"2026-12-23T10:00:00Z"}]}"""
                                .toResponseBody("application/json".toMediaType())
                        )
                        .build()
                } else {
                    okhttp3.Response.Builder()
                        .request(req)
                        .protocol(okhttp3.Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(
                            """[{"name":"main"}]""".toResponseBody("application/json".toMediaType())
                        )
                        .build()
                }
            }
            .build()

        val pub = AuthorizedGitHubCiMonitor.inspectRepository(client = mockClient, accessToken = null)
        assertEquals("CONNECTED_PUBLIC", pub.connectionStatus)
        assertNull(seenAuthHeader)
        assertEquals(1, pub.branchCount)
        assertEquals(1, pub.recentRuns.size)

        val auth = AuthorizedGitHubCiMonitor.inspectRepository(client = mockClient, accessToken = "gh-test-token-value")
        assertEquals("CONNECTED_AUTHORIZED", auth.connectionStatus)
        assertEquals("Bearer gh-test-token-value", seenAuthHeader)
        assertEquals(0, auth.failedRunsCount)
    }
}
