package com.example.supremeceo42

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AuthorizedAutonomousOpsTest {

    @Test
    fun ownerEmailReportsAreStrictlyScopedToOwnerAccount() {
        val blockedUnconnected = AuthorizedAccountsManager.evaluateEmailDispatchPermission(
            senderRole = StudioAccountRole.OWNER,
            recipientEmail = AuthorizedAccountsManager.OWNER_EMAIL,
            subject = "Daily Progress Report",
            body = "Build green, ₹0.00 spent",
            ownerOAuthConnected = false
        )
        assertFalse(blockedUnconnected.allowed)

        val blockedThirdParty = AuthorizedAccountsManager.evaluateEmailDispatchPermission(
            senderRole = StudioAccountRole.OWNER,
            recipientEmail = "someone@example.com",
            subject = "Daily Progress Report",
            body = "Internal status",
            ownerOAuthConnected = true
        )
        assertFalse(blockedThirdParty.allowed)
        assertTrue(blockedThirdParty.requiresOwnerApproval)

        val allowedOwnerReport = AuthorizedAccountsManager.evaluateEmailDispatchPermission(
            senderRole = StudioAccountRole.OWNER,
            recipientEmail = AuthorizedAccountsManager.OWNER_EMAIL,
            subject = "Daily Progress Report",
            body = "Build green, ₹0.00 spent",
            ownerOAuthConnected = true
        )
        assertTrue(allowedOwnerReport.allowed)
        assertEquals(AuthorizedAccountsManager.OWNER_EMAIL, allowedOwnerReport.senderAccount)
    }

    @Test
    fun partnershipEmailBlocksBindingContractsAndFinancialCommitmentsWithoutOwnerApproval() {
        val blockedContract = AuthorizedAccountsManager.evaluateEmailDispatchPermission(
            senderRole = StudioAccountRole.PARTNERSHIP,
            recipientEmail = "biz@partner.example",
            subject = "Production Agreement and Payment Terms",
            body = "Please sign this legally binding contract with equity terms.",
            partnershipOAuthConnected = true,
            ownerApproved = false
        )
        assertFalse(blockedContract.allowed)
        assertTrue(blockedContract.requiresOwnerApproval)

        val allowedApprovedContract = AuthorizedAccountsManager.evaluateEmailDispatchPermission(
            senderRole = StudioAccountRole.PARTNERSHIP,
            recipientEmail = "biz@partner.example",
            subject = "Production Agreement",
            body = "Approved contract.",
            isExplicitlyBindingOrFinancial = true,
            partnershipOAuthConnected = true,
            ownerApproved = true
        )
        assertTrue(allowedApprovedContract.allowed)

        val allowedIntro = AuthorizedAccountsManager.evaluateEmailDispatchPermission(
            senderRole = StudioAccountRole.PARTNERSHIP,
            recipientEmail = "devrel@partner.example",
            subject = "Bikash AI Studio Collaboration Intro",
            body = "Would love to explore free developer credits.",
            partnershipOAuthConnected = true,
            ownerApproved = false
        )
        assertTrue(allowedIntro.allowed)
        assertEquals(AuthorizedAccountsManager.PARTNERSHIP_EMAIL, allowedIntro.senderAccount)
    }

    @Test
    fun githubCiMonitorRejectsArbitraryHostsAndParsesWorkflowRuns() {
        assertTrue(
            AuthorizedGitHubCiMonitor.isAllowedGitHubApiUrl(
                "https://api.github.com/repos/pinkisahoo9396-bit/Bikashaistudio/actions/runs?per_page=10"
            )
        )
        assertFalse(
            AuthorizedGitHubCiMonitor.isAllowedGitHubApiUrl(
                "https://evil.example.com/repos/pinkisahoo9396-bit/Bikashaistudio/actions/runs"
            )
        )
        assertFalse(
            AuthorizedGitHubCiMonitor.isAllowedGitHubApiUrl(
                "http://api.github.com/repos/pinkisahoo9396-bit/Bikashaistudio/actions/runs"
            )
        )

        val sample = """
            {
              "workflow_runs": [
                {
                  "id": 12345,
                  "name": "Zero-Cost Mission 69",
                  "head_branch": "main",
                  "status": "completed",
                  "conclusion": "failure",
                  "html_url": "https://github.com/pinkisahoo9396-bit/Bikashaistudio/actions/runs/12345",
                  "updated_at": "2026-12-20T10:00:00Z"
                }
              ]
            }
        """.trimIndent()
        val parsed = AuthorizedGitHubCiMonitor.parseWorkflowRunsJson(sample)
        assertEquals(1, parsed.size)
        assertEquals("Zero-Cost Mission 69", parsed[0].name)
        assertEquals("failure", parsed[0].conclusion)
    }
}
