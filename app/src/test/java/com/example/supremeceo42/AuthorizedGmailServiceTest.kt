package com.example.supremeceo42

import android.util.Base64
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AuthorizedGmailServiceTest {

    @After
    fun tearDown() {
        AuthorizedGmailService.disconnectSession()
    }

    @Test
    fun googleApiAllowlistAcceptsOnlyOfficialHttpsHosts() {
        assertTrue(AuthorizedGmailService.isAllowedGoogleApiUrl("https://gmail.googleapis.com/gmail/v1/users/me/messages/send"))
        assertTrue(AuthorizedGmailService.isAllowedGoogleApiUrl("https://www.googleapis.com/oauth2/v3/userinfo"))
        assertFalse(AuthorizedGmailService.isAllowedGoogleApiUrl("http://gmail.googleapis.com/gmail/v1/users/me/messages/send"))
        assertFalse(AuthorizedGmailService.isAllowedGoogleApiUrl("https://evil.example.com/gmail/v1/users/me/messages/send"))
        assertFalse(AuthorizedGmailService.isAllowedGoogleApiUrl("https://gmail.googleapis.com.evil.example/send"))
    }

    @Test
    fun buildRfc2822MessageStripsHeaderInjectionAndEncodesUrlSafeBase64() {
        val encoded = AuthorizedGmailService.buildRfc2822Base64UrlMessage(
            fromEmail = "pinkisahoo9396@gmail.com\r\nBcc: evil@example.com",
            toEmail = "pinkisahoo9396@gmail.com\nCc: attacker@example.com",
            subject = "Report\r\nX-Injected: true",
            body = "Line 1\nLine 2"
        )
        assertFalse(encoded.contains("+"))
        assertFalse(encoded.contains("/"))
        assertFalse(encoded.contains("="))

        val decoded = String(
            Base64.decode(encoded, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING),
            Charsets.UTF_8
        )
        val headerSection = decoded.substringBefore("\r\n\r\n")
        assertFalse(headerSection.contains("\r\nBcc:"))
        assertFalse(headerSection.contains("\r\nCc:"))
        assertFalse(headerSection.contains("\r\nX-Injected:"))
        assertTrue(headerSection.contains("From: pinkisahoo9396@gmail.com  Bcc: evil@example.com"))
        assertTrue(decoded.endsWith("Line 1\r\nLine 2"))
    }

    @Test
    fun unauthorizedSendNeverReportsFakeSent() = runTest {
        AuthorizedGmailService.disconnectSession()
        val ownerRes = AuthorizedGmailService.sendOwnerProgressReport(report = null)
        assertFalse(ownerRes.sent)
        assertEquals("OWNER_SETUP_REQUIRED", ownerRes.statusCode)

        val partnerRes = AuthorizedGmailService.sendPartnershipEmailWithGuard(
            recipientEmail = "partner@example.com",
            subject = "Collaboration Intro",
            body = "Exploring zero-cost developer credits."
        )
        assertFalse(partnerRes.sent)
        assertEquals("OWNER_SETUP_REQUIRED", partnerRes.statusCode)
    }

    @Test
    fun disconnectClearsStateCleanly() {
        val snap = AuthorizedGmailService.disconnectSession()
        assertFalse(snap.isAuthorizedOnDevice)
        assertFalse(snap.isOwnerVerified)
        assertFalse(snap.isPartnershipVerified)
        assertEquals("DISCONNECTED_BY_OWNER", snap.statusCode)
        assertEquals(AuthorizedGmailService.OAUTH_PROJECT_ID, snap.oauthProjectId)
    }

    @Test
    fun dualAccountRoleIsolationStrictlySeparatesOwnerAndPartnershipEmails() {
        assertTrue(
            AuthorizedGmailService.isEmailAllowedForRole(
                AuthorizedAccountsManager.OWNER_EMAIL,
                StudioAccountRole.OWNER
            )
        )
        assertTrue(
            AuthorizedGmailService.isEmailAllowedForRole(
                "  PINKISAHOO9396@GMAIL.COM ",
                StudioAccountRole.OWNER
            )
        )
        assertFalse(
            AuthorizedGmailService.isEmailAllowedForRole(
                AuthorizedAccountsManager.PARTNERSHIP_EMAIL,
                StudioAccountRole.OWNER
            )
        )

        assertTrue(
            AuthorizedGmailService.isEmailAllowedForRole(
                AuthorizedAccountsManager.PARTNERSHIP_EMAIL,
                StudioAccountRole.PARTNERSHIP
            )
        )
        assertFalse(
            AuthorizedGmailService.isEmailAllowedForRole(
                AuthorizedAccountsManager.OWNER_EMAIL,
                StudioAccountRole.PARTNERSHIP
            )
        )
        assertFalse(
            AuthorizedGmailService.isEmailAllowedForRole(
                "stranger@example.com",
                StudioAccountRole.PARTNERSHIP
            )
        )
    }

    @Test
    fun perRoleSessionsDefaultUnauthorizedAndDisconnectIndependently() {
        assertFalse(AuthorizedGmailService.isOwnerSessionAuthorized())
        assertFalse(AuthorizedGmailService.isPartnershipSessionAuthorized())

        val ownerSnap = AuthorizedGmailService.disconnectSession(StudioAccountRole.OWNER)
        assertFalse(ownerSnap.isOwnerVerified)
        assertEquals("DISCONNECTED_BY_OWNER", ownerSnap.statusCode)

        val partnerSnap = AuthorizedGmailService.disconnectSession(StudioAccountRole.PARTNERSHIP)
        assertFalse(partnerSnap.isPartnershipVerified)
        assertEquals(null, partnerSnap.partnershipAuthorizedEmail)
        assertEquals("DISCONNECTED_BY_OWNER", partnerSnap.statusCode)
    }

    @Test
    fun partnershipBindingMessageIsBlockedWithoutExplicitOwnerApproval() = runTest {
        val blocked = AuthorizedGmailService.sendPartnershipEmailWithGuard(
            recipientEmail = "studio@partner.example",
            subject = "Signed Contract Agreement",
            body = "Please accept this legally binding contract and invoice commitment.",
            isExplicitlyBindingOrFinancial = true,
            ownerApproved = false
        )
        assertFalse(blocked.sent)
        assertEquals("BLOCKED_POLICY", blocked.statusCode)
    }
}
