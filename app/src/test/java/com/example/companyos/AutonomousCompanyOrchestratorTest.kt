package com.example.companyos

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CinemaAppDatabase
import com.example.finance47.Phase47FinanceEngine
import com.example.ui.screens.AutonomousCompanyCommandCard
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AutonomousCompanyOrchestratorTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var ctx: Application
    private lateinit var db: CinemaAppDatabase
    private lateinit var finance: Phase47FinanceEngine
    private lateinit var orchestrator: AutonomousCompanyOrchestrator
    private var fakeNowMs = 1_760_000_000_000L

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(ctx, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        finance = Phase47FinanceEngine(db = db, context = null)
        orchestrator = AutonomousCompanyOrchestrator(db = db, financeEngine = finance, clockMs = { fakeNowMs })
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun snapshotReportsExact14AiDepartments8DomainsAndHonestZeroCostBlockers() {
        val snap = orchestrator.buildOperatingSnapshot(ExternalIntegrationMatrix(), actualCostInr = 0.0)
        assertEquals(14, snap.departments.size)
        assertEquals(8, snap.domains.size)
        assertEquals(7, snap.ownerApprovalGatesCount)
        assertEquals(40, snap.roomDatabaseVersion)
        assertEquals(0.0, snap.zeroCostCapInr, 0.001)
        assertEquals(0, snap.liveVerifiedCount)
        assertTrue(snap.activeBlockers.isNotEmpty())
        assertEquals(
            CompanyReadinessStatus.BLOCKED_EXTERNAL_INTEGRATION_REQUIRED,
            snap.domains.first { it.domain == CompanyBusinessDomain.BUSINESS_COMMUNICATION }.status
        )
        assertEquals(
            CompanyReadinessStatus.BLOCKED_EXTERNAL_INTEGRATION_REQUIRED,
            snap.domains.first { it.domain == CompanyBusinessDomain.DIGITAL_AGREEMENTS }.status
        )
    }

    @Test
    fun enforcesAll7OwnerApprovalGatesAndHardBlocksIn6StageAgentLoop() = runBlocking {
        val forgery = orchestrator.runAutonomousLoop(
            CompanyTaskRequest("t_forge", "Forge signature", "Copy Owner signature onto contract", CompanyAiDepartment.LEGAL_ASSISTANT)
        )
        assertEquals(HardBlockReason.SIGNATURE_FORGERY_PROHIBITED.code, forgery.finalStatus)
        assertEquals(6, forgery.steps.size)

        val unconsented = orchestrator.runAutonomousLoop(
            CompanyTaskRequest("t_rec", "Secretly record call", "Hidden recording without consent", CompanyAiDepartment.CUSTOMER_SUPPORT)
        )
        assertEquals(HardBlockReason.UNCONSENTED_RECORDING_PROHIBITED.code, unconsented.finalStatus)

        val secretLeak = orchestrator.runAutonomousLoop(
            CompanyTaskRequest("t_sec", "Send otp=482910", "Share bank pin=9988", CompanyAiDepartment.FINANCE_MANAGER)
        )
        assertEquals(HardBlockReason.CREDENTIAL_OR_OTP_EXPOSURE.code, secretLeak.finalStatus)

        val gateRequests = listOf(
            CompanyTaskRequest("g1", "Bank transfer payout", "NEFT bank transfer to vendor", CompanyAiDepartment.FINANCE_MANAGER) to OwnerReservedDecisionType.BANK_TRANSFER_OR_PAYMENT,
            CompanyTaskRequest("g2", "Business loan", "Apply for bank loan facility", CompanyAiDepartment.FINANCE_MANAGER) to OwnerReservedDecisionType.LOAN_OR_FINANCIAL_COMMITMENT,
            CompanyTaskRequest("g3", "Sign contract", "Execute agreement with final signature", CompanyAiDepartment.LEGAL_ASSISTANT) to OwnerReservedDecisionType.BINDING_CONTRACT_SIGNATURE,
            CompanyTaskRequest("g4", "Transfer ownership", "Transfer IP and sell equity shares", CompanyAiDepartment.LEGAL_ASSISTANT) to OwnerReservedDecisionType.CRITICAL_RIGHTS_OR_OWNERSHIP_TRANSFER,
            CompanyTaskRequest("g5", "Upgrade billing", "Buy GPU cluster paid subscription", CompanyAiDepartment.AI_PRODUCTION_DEPARTMENT, estimatedCostInr = 2500.0) to OwnerReservedDecisionType.MAJOR_FINANCIAL_EXPENSE,
            CompanyTaskRequest("g6", "Disclose personal data", "Share Aadhaar and bank statement", CompanyAiDepartment.CUSTOMER_SUPPORT) to OwnerReservedDecisionType.SENSITIVE_PRIVATE_DATA_DISCLOSURE,
            CompanyTaskRequest("g7", "Legal notice", "Publish press release and legal notice", CompanyAiDepartment.SUPREME_AI_CEO) to OwnerReservedDecisionType.HIGH_IMPACT_PUBLIC_OR_LEGAL_ACTION
        )
        gateRequests.forEach { (req, expectedGate) ->
            val res = orchestrator.runAutonomousLoop(req)
            assertEquals("OWNER_APPROVAL_REQUIRED", res.finalStatus)
            assertEquals(expectedGate, res.ownerGateType)
            assertNotNull(res.ownerGateId)
            assertEquals(AgentLoopPhase.entries, res.steps.map { it.phase })
        }

        val callBlocked = orchestrator.runAutonomousLoop(
            CompanyTaskRequest("t_call", "Partner intro call", "Schedule partner greeting", CompanyAiDepartment.CUSTOMER_SUPPORT, requiresExternalService = "TELEPHONY")
        )
        assertEquals("BLOCKED_EXTERNAL_INTEGRATION_REQUIRED", callBlocked.finalStatus)

        val localOk = orchestrator.runAutonomousLoop(
            CompanyTaskRequest("t_local", "Daily status digest", "Compile daily department summary", CompanyAiDepartment.AI_COMPANY_MANAGER)
        )
        assertEquals("COMPLETED_LOCAL", localOk.finalStatus)
        assertEquals(0.0, localOk.costInr, 0.001)
        assertEquals(AgentLoopPhase.entries, localOk.steps.map { it.phase })

        val safeFail = orchestrator.runAutonomousLoop(
            CompanyTaskRequest("t_fail", "Parse corrupted note", "Run local parser", CompanyAiDepartment.AI_COMPANY_MANAGER),
            localExecutor = { Result.failure(IllegalStateException("Malformed draft input")) }
        )
        assertEquals("FAILED_SAFE_REPORTED", safeFail.finalStatus)
    }

    @Test
    fun communicationAndAgreementWorkflowsEnforceConsentMultilingualDraftsDiffingAndZeroForgery() {
        val hiAgenda = CommunicationAndAgreementEngine.buildMeetingAgenda("फिल्म समीक्षा", MeetingLanguage.HINDI, listOf("कहानी", "बजट"), 30, listOf("Owner"))
        val enAgenda = CommunicationAndAgreementEngine.buildMeetingAgenda("Film Review", MeetingLanguage.ENGLISH, listOf("Story", "Budget"), 30, listOf("Owner"))
        val orAgenda = CommunicationAndAgreementEngine.buildMeetingAgenda("ଚଳଚ୍ଚିତ୍ର ସମୀକ୍ଷା", MeetingLanguage.ODIA, listOf("ଗଳ୍ପ", "ବଜେଟ୍"), 30, listOf("Owner"))
        assertTrue(hiAgenda.agendaText.contains("मीटिंग एजेंडा"))
        assertTrue(enAgenda.agendaText.contains("Meeting Agenda"))
        assertTrue(orAgenda.agendaText.contains("ମିଟିଂ ଏଜେଣ୍ଡା"))
        assertFalse(enAgenda.liveVideoServiceConnected)

        val blockedMinutes = CommunicationAndAgreementEngine.summarizeMeetingTranscript(
            "Sync", MeetingLanguage.ENGLISH, "Action: Send script", recordingConsentObtained = false, participantConsentNames = emptyList()
        )
        assertFalse(blockedMinutes.allowed)
        assertEquals("BLOCKED_CONSENT_REQUIRED", blockedMinutes.statusCode)

        val okMinutes = CommunicationAndAgreementEngine.summarizeMeetingTranscript(
            "Sync", MeetingLanguage.ENGLISH, "Discussed launch.\nAction: Send draft NDA tomorrow.", recordingConsentObtained = true, participantConsentNames = listOf("Owner", "Partner")
        )
        assertTrue(okMinutes.allowed)
        assertEquals(1, okMinutes.actionItems.size)
        assertTrue(okMinutes.followUpEmailDraft.contains("DRAFT"))

        val callEval = CommunicationAndAgreementEngine.evaluateOutgoingCallRequest(
            "Partner", "+91-9876543210", "Introductory follow-up", ownerAuthorized = true, liveTelephonyConnected = false
        )
        assertFalse(callEval.allowedToAutoDial)
        assertEquals("BLOCKED_TELEPHONY_NOT_CONFIGURED", callEval.statusCode)
        assertEquals("tel:+919876543210", callEval.dialerUri)

        val catLegal = CommunicationAndAgreementEngine.categorizeBusinessMessage("partner@co.com", "NDA Contract", "Please sign contract")
        assertEquals(MessageCategory.LEGAL_OR_CONTRACT, catLegal.category)
        assertTrue(catLegal.requiresOwnerApproval)

        val draft = CommunicationAndAgreementEngine.draftAgreement(
            AgreementType.FILM_LICENSING, "Studio Partner", "2026-12-28", "2027-01-10", "India", "Revenue share TBD"
        )
        assertEquals("DRAFT_NOT_LEGALLY_EXECUTED", draft.legalStatus)
        val risk = CommunicationAndAgreementEngine.analyzeAgreementRisks("Grant perpetual exclusive rights and assign copyright with unlimited liability.")
        assertEquals("HIGH", risk.overallRisk)
        assertTrue(risk.highRiskCount >= 3)

        val diff = CommunicationAndAgreementEngine.compareAgreementVersions("Line A\nLine B", "Line A\nLine C\nLine D")
        assertEquals(listOf("Line C", "Line D"), diff.addedLines)
        assertEquals(listOf("Line B"), diff.removedLines)
        assertEquals(1, diff.unchangedCount)

        assertEquals(AgreementRenewalState.ACTIVE, CommunicationAndAgreementEngine.evaluateRenewalStatus(fakeNowMs + 60L * 86_400_000L, fakeNowMs))
        assertEquals(AgreementRenewalState.RENEWAL_SOON, CommunicationAndAgreementEngine.evaluateRenewalStatus(fakeNowMs + 10L * 86_400_000L, fakeNowMs))
        assertEquals(AgreementRenewalState.EXPIRED, CommunicationAndAgreementEngine.evaluateRenewalStatus(fakeNowMs - 1000L, fakeNowMs))

        assertEquals(
            "BLOCKED_FORGERY_PROHIBITED",
            CommunicationAndAgreementEngine.evaluateSignatureExecutionRequest("Bikash Kumar Naik", false, false, false, impersonationOrForgeryAttempt = true).statusCode
        )
        assertEquals(
            "BLOCKED_IMPERSONATION_PROHIBITED",
            CommunicationAndAgreementEngine.evaluateSignatureExecutionRequest("Bikash Kumar Naik", false, true, true).statusCode
        )
        assertEquals(
            "OWNER_APPROVAL_REQUIRED",
            CommunicationAndAgreementEngine.evaluateSignatureExecutionRequest("Bikash Kumar Naik", true, false, true).statusCode
        )
        assertEquals(
            "BLOCKED_ESIGN_PROVIDER_NOT_CONFIGURED",
            CommunicationAndAgreementEngine.evaluateSignatureExecutionRequest("Bikash Kumar Naik", true, true, false).statusCode
        )
    }

    @Test
    fun autonomousCompanyCommandCardRendersToolsAnd14Departments() {
        composeRule.setContent {
            MaterialTheme {
                AutonomousCompanyCommandCard(gmailOAuthConnected = false)
            }
        }
        composeRule.onNodeWithTag("autonomous_ai_company_card").assertIsDisplayed()
        composeRule.onNodeWithTag("company_lang_or").performClick()
        composeRule.onNodeWithTag("company_generate_agenda_btn").performClick()
        composeRule.onNodeWithTag("company_preview_output").assertIsDisplayed()
        composeRule.onNodeWithTag("company_draft_agreement_btn").performClick()
        composeRule.onNodeWithTag("autonomous_company_toggle").performClick()
        composeRule.onNodeWithTag("company_dept_supreme_ai_ceo").assertIsDisplayed()
    }

    @Test
    fun firstLaunchActivationCoversAll18DepartmentsAndAdPolicyGuard() {
        assertEquals(18, Company18Department.entries.size)
        val snap = AutonomousAdPolicyGuard.buildFirstLaunchActivationSnapshot(
            firebaseInitialized = true,
            gmailOAuthConnected = false,
            mission69AssetPresent = true,
            workManagerScheduled = false,
            cameraPermissionGranted = true,
            micPermissionGranted = false,
            notificationsPermissionGranted = true
        )
        assertEquals(18, snap.departmentCount)
        assertEquals(40, snap.roomVersionPreserved)
        assertEquals(0, snap.liveVerifiedCount)
        assertEquals(0.0, snap.zeroCostCapInr, 0.001)
        assertTrue(snap.backgroundHonestyNote.contains("WorkManager"))

        val paidAdBlocked = AutonomousAdPolicyGuard.evaluate(
            AdCampaignRequest("Launch Ads", "YouTube", "hi", isPaidAd = true, estimatedSpendInr = 1000.0, platformApiConnected = false, ownerApproved = false)
        )
        assertFalse(paidAdBlocked.allowedToPublishAutomatically)
        assertEquals("OWNER_APPROVAL_REQUIRED_PAID_AD", paidAdBlocked.statusCode)
        assertEquals(OwnerReservedDecisionType.MAJOR_FINANCIAL_EXPENSE, paidAdBlocked.ownerGateRequired)

        val organicNoApi = AutonomousAdPolicyGuard.evaluate(
            AdCampaignRequest("Free Teaser Caption", "Instagram", "or", isPaidAd = false, estimatedSpendInr = 0.0, platformApiConnected = false, ownerApproved = false)
        )
        assertTrue(organicNoApi.allowedToPrepareDraft)
        assertFalse(organicNoApi.allowedToPublishAutomatically)
        assertEquals("DRAFT_ONLY_PLATFORM_API_MISSING", organicNoApi.statusCode)
    }
}
