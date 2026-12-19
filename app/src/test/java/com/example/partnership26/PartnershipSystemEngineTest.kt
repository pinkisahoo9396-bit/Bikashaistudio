package com.example.partnership26

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.example.data.local.CinemaAppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PartnershipSystemEngineTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private var fixedClockMs: Long = 0L

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.DECEMBER, 7, 10, 0, 0) // Monday Dec 7, 2026
            set(Calendar.MILLISECOND, 0)
        }
        fixedClockMs = cal.timeInMillis

        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        PartnershipFollowUpWorker.testEngineOverride = null
        database.close()
    }

    private fun createEngine(
        emailGateway: PartnershipEmailGateway = HttpsPartnershipEmailGateway(),
        eSignGateway: PartnershipESignatureGateway = HttpsPartnershipESignatureGateway()
    ): PartnershipRepositoryAndEngine = PartnershipRepositoryAndEngine(
        context = context,
        database = database,
        pdfGenerator = PartnershipPdfGenerator(context),
        emailGateway = emailGateway,
        eSignatureGateway = eSignGateway,
        clockMs = { fixedClockMs }
    )

    private inner class FakeSuccessEmailGateway(
        val inboxMessages: MutableList<RemoteIncomingEmail> = mutableListOf()
    ) : PartnershipEmailGateway {
        val sentPayloads = mutableListOf<OutboundEmailPayload>()

        override suspend fun sendEmail(payload: OutboundEmailPayload): EmailSendResult {
            sentPayloads += payload
            return EmailSendResult.SentConfirmed(
                providerMessageId = "gmail_msg_${sentPayloads.size}",
                sentAtMs = fixedClockMs,
                providerName = "Gmail API Test Gateway"
            )
        }

        override suspend fun syncInbox(backendBaseUrl: String, authorizedBusinessEmail: String): InboxSyncResult =
            InboxSyncResult.Synced(inboxMessages.toList())
    }

    private class FakeVerifiedESignGateway(private val completed: Boolean = true) : PartnershipESignatureGateway {
        override suspend fun submitForVerifiedSignature(payload: ESignatureRequestPayload): ESignatureResult =
            ESignatureResult.EnvelopeCreated(
                providerName = "DocuSign Test Gateway",
                envelopeId = "env_verified_${payload.versionNumber}",
                verificationHash = "sha256_9f86d081884c7d659a2feaa0c55ad015",
                isCompletedAndLegallyVerified = completed
            )
    }

    @Test
    fun `1 Room MIGRATION_18_19 creates all 7 partnership tables non-destructively while preserving Phase 25 rows`() {
        val dbName = "migration_18_19_verify_${System.nanoTime()}.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()
        if (dbFile.exists()) dbFile.delete()

        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(18) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS phase25_movie_productions (productionId TEXT NOT NULL PRIMARY KEY, movieTitle TEXT NOT NULL)")
                    db.execSQL("INSERT INTO phase25_movie_productions VALUES ('p25_keep', 'Agni Path')")
                }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val sqliteDb = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_18_19.migrate(sqliteDb)

        sqliteDb.query("SELECT movieTitle FROM phase25_movie_productions WHERE productionId = 'p25_keep'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Agni Path", c.getString(0))
        }

        val expectedTables = listOf(
            "phase26_partner_companies", "phase26_proposals", "phase26_agreements",
            "phase26_email_messages", "phase26_follow_ups", "phase26_agent_config", "phase26_audit_logs"
        )
        for (table in expectedTables) {
            sqliteDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name=?", arrayOf(table)).use { c ->
                assertTrue("Expected table $table to exist after MIGRATION_18_19", c.moveToFirst())
            }
        }
        helper.close()
        SQLiteDatabase.deleteDatabase(dbFile)
    }

    @Test
    fun `2 Verified 10-company partner discovery covers all 4 categories with HTTPS URLs and zero invented emails`() = runBlocking {
        val engine = createEngine()
        engine.ensureInitialized()

        val partners = database.partnerCompanyDao().getAllPartners()
        assertEquals(10, partners.size)
        assertEquals(
            setOf(PartnerCategory.VIDEO_AI, PartnerCategory.VOICE_AI, PartnerCategory.MUSIC_AI, PartnerCategory.VFX_RENDERING),
            partners.map { PartnerCategory.fromStored(it.category) }.toSet()
        )
        partners.forEach { partner ->
            assertTrue(partner.officialWebsiteUrl.startsWith("https://"))
            assertTrue(partner.officialPartnershipPageUrl.startsWith("https://"))
            assertTrue(partner.officialSubmissionUrl.startsWith("https://"))
            assertTrue("Seeded partner must NEVER invent an email: ${partner.companyName}", partner.devRelEmail.isBlank())
            assertEquals(PartnerIntegrationStatus.API_NOT_CONFIGURED.name, partner.integrationStatus)
            assertTrue(partner.discoveryDateMs > 0L)
        }
    }

    @Test
    fun `3 Proposal generator and real PDF exporter create valid PDF files on disk`() = runBlocking {
        val engine = createEngine()
        engine.ensureInitialized()
        val googleVeo = database.partnerCompanyDao().getAllPartners().first { it.partnerId == "partner_google_veo_cloud" }

        val genResult = engine.generateProposalForPartner(googleVeo.partnerId, 10.0, "Bikash Founder", "partnerships@bikashaistudio.example")
        assertTrue(genResult.success)
        val proposalId = requireNotNull(genResult.referenceId)

        val proposal = requireNotNull(database.partnershipProposalDao().getProposalById(proposalId))
        assertEquals(10.0, proposal.proposedRevenueSharePercent, 0.001)
        assertTrue(proposal.fullProposalBody.contains(DRAFT_NON_BINDING_WATERMARK))
        assertTrue(proposal.fullProposalBody.contains("Hindi, English, and Odia"))

        val pdfResult = engine.exportProposalPdf(proposalId)
        assertTrue(pdfResult.message, pdfResult.success)
        val pdfFile = File(requireNotNull(pdfResult.filePath))
        assertTrue(pdfFile.exists() && pdfFile.length() > 500L)
        val bytes = pdfFile.readBytes()
        assertEquals("%PDF-", String(bytes.copyOfRange(0, 5), Charsets.US_ASCII))
        assertTrue(String(bytes.copyOfRange((bytes.size - 64).coerceAtLeast(0), bytes.size), Charsets.US_ASCII).contains("%%EOF"))

        val summaryResult = engine.exportNegotiationSummaryPdf(googleVeo.partnerId)
        assertTrue(summaryResult.message, summaryResult.success)
        assertTrue(File(requireNotNull(summaryResult.filePath)).exists())
    }

    @Test
    fun `4 Digital Agreement Clauses A-K versioning draft PDF and strict legal e-signature guard`() = runBlocking {
        val unconfiguredEngine = createEngine()
        unconfiguredEngine.ensureInitialized()
        val runway = database.partnerCompanyDao().getAllPartners().first { it.partnerId == "partner_runway" }

        val v1Res = unconfiguredEngine.createOrBumpAgreementForPartner(runway.partnerId, revenueSharePercent = 10.0, studioSignatoryName = "Bikash Founder", partnerRepName = "Runway Partnerships")
        assertTrue(v1Res.success)
        val v1Id = requireNotNull(v1Res.referenceId)
        val v1 = requireNotNull(database.partnershipAgreementDao().getAgreementById(v1Id))
        assertEquals(1, v1.versionNumber)
        assertFalse(v1.isLegallyBindingVerified)
        assertTrue(v1.clauseKLegalAcceptance.contains(DRAFT_NON_BINDING_WATERMARK))

        val v2Res = unconfiguredEngine.createOrBumpAgreementForPartner(runway.partnerId, revenueSharePercent = 12.0, studioSignatoryName = "Bikash Founder", partnerRepName = "Runway Partnerships")
        assertTrue(v2Res.success)
        val v2Id = requireNotNull(v2Res.referenceId)
        assertEquals(AgreementStatus.SUPERSEDED.name, database.partnershipAgreementDao().getAgreementById(v1Id)?.status)

        val editRes = unconfiguredEngine.updateEditableAgreement(v2Id, 10.0, v1.clauseCRevenueSharing, v1.clauseDApiAccess, v1.clauseIPaymentReporting, v1.clauseJTermination, "Typed Name Only", "Typed Partner", "Edited")
        assertTrue(editRes.success)
        assertFalse(database.partnershipAgreementDao().getAgreementById(v2Id)!!.isLegallyBindingVerified)

        val pdfRes = unconfiguredEngine.exportAgreementPdf(v2Id)
        assertTrue(pdfRes.message, pdfRes.success)
        assertTrue(File(requireNotNull(pdfRes.filePath)).exists())

        assertFalse(unconfiguredEngine.submitAgreementForVerifiedESignature(v2Id, false, "legal@runway.example").success)
        val unconf = unconfiguredEngine.submitAgreementForVerifiedESignature(v2Id, true, "legal@runway.example")
        assertFalse(unconf.success)
        assertTrue(unconf.message.contains("NOT CONFIGURED"))
        assertFalse(database.partnershipAgreementDao().getAgreementById(v2Id)!!.isLegallyBindingVerified)

        val verifiedEngine = createEngine(eSignGateway = FakeVerifiedESignGateway(completed = true))
        val signedRes = verifiedEngine.submitAgreementForVerifiedESignature(v2Id, true, "legal@runway.example")
        assertTrue(signedRes.message, signedRes.success)
        val signedAgreement = requireNotNull(database.partnershipAgreementDao().getAgreementById(v2Id))
        assertTrue(signedAgreement.isLegallyBindingVerified)
        assertEquals(AgreementStatus.SIGNED_VERIFIED.name, signedAgreement.status)
        assertNotNull(signedAgreement.signedArchivePdfPath)
        assertTrue(File(signedAgreement.signedArchivePdfPath!!).exists())

        assertFalse(verifiedEngine.updateEditableAgreement(v2Id, 15.0, "X", "X", "X", "X", "A", "B", "Tamper").success)
    }

    @Test
    fun `5 Security validator blocks HTTP SSRF loopback private metadata IPs CRLF injection and raw API secrets`() {
        assertTrue(PartnershipSecurityValidator.validateHttpsUrl("https://api.bikashaistudio.example/v1").isSuccess)
        assertTrue(PartnershipSecurityValidator.validateHttpsUrl("http://api.bikashaistudio.example").isFailure)
        assertTrue(PartnershipSecurityValidator.validateHttpsUrl("https://localhost:8443/hook").isFailure)
        assertTrue(PartnershipSecurityValidator.validateHttpsUrl("https://127.0.0.1/admin").isFailure)
        assertTrue(PartnershipSecurityValidator.validateHttpsUrl("https://169.254.169.254/latest/meta-data").isFailure)
        assertTrue(PartnershipSecurityValidator.validateHttpsUrl("https://10.0.0.5/internal").isFailure)
        assertTrue(PartnershipSecurityValidator.validateHttpsUrl("https://192.168.1.10/api").isFailure)
        assertTrue(PartnershipSecurityValidator.validateHttpsUrl("https://172.16.0.1/api").isFailure)
        assertTrue(PartnershipSecurityValidator.validateHttpsUrl("https://user:pass@api.example.com").isFailure)

        assertTrue(PartnershipSecurityValidator.validateEmailAddress("partnerships@bikash.studio").isSuccess)
        assertTrue(PartnershipSecurityValidator.validateEmailAddress("bad\r\nBcc:evil@x.com").isFailure)
        assertTrue(PartnershipSecurityValidator.containsExposedSecret("key=AIzaSyDummySecretKey1234567890abcd"))
        assertTrue(PartnershipSecurityValidator.containsExposedSecret("token sk-proj-1234567890abcdefghijklmno"))
        assertFalse(PartnershipSecurityValidator.containsExposedSecret("backend://providers/partner_google_veo_cloud"))
    }

    @Test
    fun `6 Pre-campaign 5-point auth honest EMAIL_NOT_CONFIGURED confirmed send anti-spam cap and opt-out block`() = runBlocking {
        val realEngine = createEngine()
        realEngine.ensureInitialized()
        val eleven = database.partnerCompanyDao().getAllPartners().first { it.partnerId == "partner_elevenlabs" }

        assertFalse(realEngine.draftOrSendProposalEmail(eleven.partnerId, null, "partners@elevenlabs.example", "Proposal", "Body", null, true).success)

        assertTrue(realEngine.saveBackendAndCampaignAuthorization("owner@bikash.studio", "", "", 2, 2, true, true, true, true, true).success)
        val notConf = realEngine.draftOrSendProposalEmail(eleven.partnerId, null, "partners@elevenlabs.example", "Proposal", "Body", null, true)
        assertFalse(notConf.success)
        assertTrue(notConf.message.contains("EMAIL NOT CONFIGURED"))

        val fakeGateway = FakeSuccessEmailGateway()
        val connectedEngine = createEngine(emailGateway = fakeGateway)
        connectedEngine.saveBackendAndCampaignAuthorization("owner@bikash.studio", "https://partnerships.bikashaistudio.example", "", 2, 2, true, true, true, true, true)

        assertFalse(connectedEngine.draftOrSendProposalEmail(eleven.partnerId, null, "partners@elevenlabs.example", "Manual", "Body", null, false).success)
        assertEquals(0, fakeGateway.sentPayloads.size)

        val propRes = connectedEngine.generateProposalForPartner(eleven.partnerId)
        val send1 = connectedEngine.draftOrSendProposalEmail(eleven.partnerId, propRes.referenceId, "partners@elevenlabs.example", "Proposal", "Non-binding 10% share.", null, true)
        assertTrue(send1.message, send1.success)
        assertEquals(2, database.partnershipFollowUpDao().getFollowUpsForPartner(eleven.partnerId).size)

        assertTrue(connectedEngine.draftOrSendProposalEmail("partner_luma_ai", null, "partners@luma.example", "Proposal", "Body", null, true).success)
        val capBlocked = connectedEngine.draftOrSendProposalEmail("partner_suno", null, "partners@suno.example", "Cap", "Body", null, true)
        assertFalse(capBlocked.success)
        assertTrue(capBlocked.message.contains("Anti-spam cap reached"))

        connectedEngine.updatePartnerContacts(eleven.partnerId, eleven.officialWebsiteUrl, eleven.officialPartnershipPageUrl, eleven.officialSubmissionUrl, "partners@elevenlabs.example", "DevRel", true, "Opted out")
        val optOutBlocked = connectedEngine.draftOrSendProposalEmail(eleven.partnerId, null, "partners@elevenlabs.example", "Blocked", "Body", null, true)
        assertFalse(optOutBlocked.success)
        assertTrue(optOutBlocked.message.contains("opted out"))
        assertTrue(database.partnershipFollowUpDao().getFollowUpsForPartner(eleven.partnerId).all { it.status == FollowUpStatus.STOPPED_OPT_OUT.name })
    }

    @Test
    fun `7 All 8 incoming reply categories enforce routine auto-reply vs mandatory legal and financial owner approval`() = runBlocking {
        val fakeGateway = FakeSuccessEmailGateway()
        val engine = createEngine(emailGateway = fakeGateway)
        engine.ensureInitialized()
        engine.updateOperatingMode(PartnershipOperatingMode.SUPERVISED)
        engine.saveBackendAndCampaignAuthorization("owner@bikash.studio", "https://partnerships.bikashaistudio.example", "", 20, 20, true, true, true, true, true)

        assertEquals(IncomingReplyCategory.GENERAL_INTRO, engine.classifyIncomingReply("Runway", "Hello", "Thanks for reaching out!").category)
        assertEquals(IncomingReplyCategory.PLATFORM_INFO, engine.classifyIncomingReply("Runway", "Overview", "Tell us more about your cinema engine.").category)
        assertEquals(IncomingReplyCategory.API_DOCS, engine.classifyIncomingReply("Runway", "SDK", "Here is our API documentation and webhook spec.").category)
        assertEquals(IncomingReplyCategory.MEETING_REQUEST, engine.classifyIncomingReply("Runway", "Call", "Can we schedule a meeting on Google Meet?").category)
        assertEquals(IncomingReplyCategory.API_PRICING, engine.classifyIncomingReply("Runway", "Credits", "Enterprise pricing rate card and grant discount.").category)
        assertEquals(IncomingReplyCategory.REVENUE_NEGOTIATION, engine.classifyIncomingReply("Runway", "Commercial", "Negotiate the 10% revenue share payout.").category)
        assertEquals(IncomingReplyCategory.LEGAL_CHANGES, engine.classifyIncomingReply("Runway", "Redlines", "Legal counsel requests indemnity clause changes.").category)
        assertEquals(IncomingReplyCategory.CONTRACT_ACCEPTANCE, engine.classifyIncomingReply("Runway", "Sign", "Send via DocuSign to execute agreement.").category)

        assertTrue(engine.processIncomingPartnerReply("partner_runway", "devrel@runway.example", "Overview", "Interested! Tell us more about your cinema engine.").success)
        assertEquals(1, fakeGateway.sentPayloads.size)

        val legalRes = engine.processIncomingPartnerReply("partner_runway", "legal@runway.example", "Clause Revisions", "Legal counsel requires an amendment to the liability clause.")
        assertTrue(legalRes.success)
        assertTrue(legalRes.message.contains("OWNER APPROVAL"))
        assertEquals(1, fakeGateway.sentPayloads.size)

        assertTrue(engine.approveAndSendPendingReply(requireNotNull(legalRes.referenceId), "Our founder and counsel will review your clause revisions.").success)
        assertEquals(2, fakeGateway.sentPayloads.size)
    }

    @Test
    fun `8 Business-day follow-up scheduling WorkManager worker and Emergency Pause Stop Revoke controls`() = runBlocking {
        val fakeGateway = FakeSuccessEmailGateway()
        val engine = createEngine(emailGateway = fakeGateway)
        engine.ensureInitialized()
        engine.updateOperatingMode(PartnershipOperatingMode.AUTONOMOUS_ROUTINE)
        engine.saveBackendAndCampaignAuthorization("owner@bikash.studio", "https://partnerships.bikashaistudio.example", "", 10, 10, true, true, true, true, true)

        val plus5 = engine.addBusinessDays(fixedClockMs, 5)
        val calPlus5 = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = plus5 }
        assertEquals(Calendar.MONDAY, calPlus5.get(Calendar.DAY_OF_WEEK))
        assertEquals(14, calPlus5.get(Calendar.DAY_OF_MONTH))

        val udio = database.partnerCompanyDao().getAllPartners().first { it.partnerId == "partner_udio" }
        engine.updatePartnerContacts(udio.partnerId, udio.officialWebsiteUrl, udio.officialPartnershipPageUrl, udio.officialSubmissionUrl, "partners@udio.example", "Partnerships", false, "")

        assertTrue(engine.draftOrSendProposalEmail(udio.partnerId, null, "partners@udio.example", "Initial Proposal", "Non-binding 10% share.", null, true).success)
        assertEquals(1, fakeGateway.sentPayloads.size)

        // Advance clock by 6 business days -> follow-up #1 (+5 bd) is due, follow-up #2 (+12 bd) is NOT yet due!
        fixedClockMs = engine.addBusinessDays(fixedClockMs, 6)
        PartnershipFollowUpWorker.testEngineOverride = engine
        val worker = TestListenableWorkerBuilder<PartnershipFollowUpWorker>(context).build()
        assertEquals(ListenableWorker.Result.success(), worker.doWork())
        assertEquals("WorkManager must dispatch due follow-up #1 only", 2, fakeGateway.sentPayloads.size)

        engine.setAgentPaused(true)
        assertFalse(engine.draftOrSendProposalEmail(udio.partnerId, null, "partners@udio.example", "Paused", "Blocked", null, true).success)

        engine.emergencyStopAllEmails(true)
        assertTrue(database.partnershipFollowUpDao().getFollowUpsForPartner(udio.partnerId).any { it.status == FollowUpStatus.STOPPED_OWNER.name })

        engine.revokeEmailAccess()
        val revokedCfg = requireNotNull(database.partnershipAgentConfigDao().getConfig())
        assertTrue(revokedCfg.isEmailAccessRevoked)
        assertEquals("REVOKED", revokedCfg.gmailOAuthStatus)
        assertTrue(revokedCfg.trustedEmailBackendUrl.isBlank())
    }

    @Test
    fun `9 Admin decisions API Partner Integration honesty guard and Phase 28 12-pillar Global Architecture Audit`() = runBlocking {
        val engine = createEngine()
        val config = engine.ensureInitialized()
        val blender = database.partnerCompanyDao().getAllPartners().first { it.partnerId == "partner_blender_ecosystem" }
        val propId = requireNotNull(engine.generateProposalForPartner(blender.partnerId).referenceId)

        val secretBlocked = engine.updatePartnerApiIntegration(blender.partnerId, PartnerIntegrationStatus.CONFIGURED_PENDING_VERIFICATION, "AIzaSyExposedRawKey1234567890abcdef", 1000.0, 0.0, "1000 renders", "10/min", "OK")
        assertFalse(secretBlocked.success)
        assertTrue(secretBlocked.message.contains("Security block"))

        assertFalse(engine.updatePartnerApiIntegration(blender.partnerId, PartnerIntegrationStatus.LIVE_VERIFIED, "backend://providers/partner_blender_ecosystem", 5000.0, 0.0, "5000 credits", "60/min", "HEALTHY").success)

        assertTrue(engine.adminDecideProposal(propId, approve = true, updatedRevenueSharePercent = 10.0).success)
        assertTrue(engine.updatePartnerApiIntegration(blender.partnerId, PartnerIntegrationStatus.LIVE_VERIFIED, "backend://providers/partner_blender_ecosystem", 5000.0, 250.0, "5000 GPU hrs", "60/min", "HEALTHY").success)

        val partners = database.partnerCompanyDao().getAllPartners()
        val metrics = engine.computeDashboardMetrics(partners, database.partnershipProposalDao().getAllProposals(), database.partnershipAgreementDao().getAllAgreements(), database.partnershipEmailMessageDao().getAllMessages())
        assertEquals(10, metrics.companiesDiscovered)
        assertEquals(1, metrics.approvedPartnerships)
        assertEquals(1, metrics.activeProviderIntegrations)
        assertEquals(5000.0, metrics.sponsoredApiCreditsUsd, 0.01)

        val report = engine.buildPhase28ArchitectureReport(partners, config)
        assertEquals(12, report.pillars.size)
        assertEquals(listOf("A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L"), report.pillars.map { it.code })
        assertEquals(20, report.totalModularEngines)
        assertEquals(ArchitectureReadinessTier.API_NOT_CONFIGURED, report.pillars.first { it.code == "G" }.readinessTier)
    }
}
