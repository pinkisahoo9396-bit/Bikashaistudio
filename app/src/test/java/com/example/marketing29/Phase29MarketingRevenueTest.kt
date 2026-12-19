package com.example.marketing29

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase29MarketingRevenueTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private var fixedClockMs: Long = 1_765_000_000_000L

    private class FakeSuccessPlatformGateway : MarketingPlatformGateway {
        override suspend fun publishCampaign(
            backendUrl: String,
            platformId: String,
            campaignTitle: String,
            creativeHeadline: String,
            creativeCopy: String,
            plannedBudgetUsd: Double
        ): PlatformPublishResult = PlatformPublishResult(
            confirmed = true,
            statusCode = "PUBLISHED_CONFIRMED",
            externalPostId = "ext_${platformId}_999",
            message = "Confirmed published via fake gateway."
        )
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `seeds all 8 platforms as NOT_CONNECTED and all 9 monetization models A through I`() = runBlocking {
        val engine = MarketingRevenueEngine(database, clockMs = { fixedClockMs })
        engine.ensureInitialized()

        val platforms = database.marketingPlatformAccountDao().getAll()
        assertEquals(8, platforms.size)
        assertTrue(platforms.all { it.authorizationStatus == PlatformAuthStatus.NOT_CONNECTED.name })
        assertTrue(
            platforms.map { it.platformId }.containsAll(
                listOf("youtube", "facebook", "instagram", "tiktok", "x_twitter", "linkedin", "google_ads", "meta_ads")
            )
        )

        val plans = database.monetizationPlanDao().getAll()
        assertEquals(9, plans.size)
        assertEquals(listOf("A", "B", "C", "D", "E", "F", "G", "H", "I"), plans.map { it.modelCode })
        assertTrue(plans.count { it.priceInr > 0.0 && it.priceUsd > 0.0 && it.priceEur > 0.0 } >= 6)
    }

    @Test
    fun `honest OAuth and publish guard refuses unconnected platforms and never fakes published state`() = runBlocking {
        val engine = MarketingRevenueEngine(database, clockMs = { fixedClockMs })
        engine.ensureInitialized()

        // Unconfirmed OAuth attempt must keep YouTube NOT_CONNECTED
        val unconfirmed = engine.recordVerifiedPlatformOAuth("youtube", "@bikashaistudio", serverOAuthConfirmed = false)
        assertFalse(unconfirmed.success)
        assertEquals(PlatformAuthStatus.NOT_CONNECTED.name, database.marketingPlatformAccountDao().getById("youtube")?.authorizationStatus)

        // Create organic Hindi campaign and attempt publish without OAuth
        val created = engine.createAiAdCampaign(
            title = "BIKASH AI STUDIO Launch",
            platformId = "youtube",
            adFormat = AdCreativeFormat.CINEMATIC_PROMO_VIDEO,
            language = "Hindi",
            targetCountry = "IN",
            targetCurrency = "INR",
            audienceSegment = CustomerSegment.INDIE_FILMMAKER,
            plannedBudgetUsd = 0.0
        )
        assertTrue(created.success)
        val camp = created.data!!
        assertTrue(camp.creativeHeadline.contains("BIKASH AI STUDIO") || camp.creativeCopy.contains("BIKASH AI STUDIO"))

        val publishBlocked = engine.publishScheduledCampaign(camp.campaignId)
        assertFalse(publishBlocked.success)
        assertTrue(publishBlocked.message.contains("NOT CONNECTED"))
        assertEquals(null, database.marketingCampaignDao().getById(camp.campaignId)!!.publishedExternalPostId)
    }

    @Test
    fun `owner approval gate enforces ad spend limits excess discounts and monthly budget caps`() = runBlocking {
        val engine = MarketingRevenueEngine(
            database = database,
            platformGateway = FakeSuccessPlatformGateway(),
            clockMs = { fixedClockMs }
        )
        engine.ensureInitialized()
        engine.updateOwnerPolicy(
            monthlyAdBudgetLimitUsd = 200.0,
            spendingAlertThresholdPercent = 80,
            maxAutoDiscountPercent = 10.0,
            trustedMarketingBackendUrl = "https://marketing.bikashaistudio.example/api"
        )
        assertTrue(engine.recordVerifiedPlatformOAuth("google_ads", "@bikashads", serverOAuthConfirmed = true).success)

        // Campaign with paid spend + 25% discount (> 10% limit) + $250 budget (> $200 monthly cap)
        val created = engine.createAiAdCampaign(
            title = "Global Pro Launch",
            platformId = "google_ads",
            adFormat = AdCreativeFormat.LAUNCH_CAMPAIGN,
            language = "English",
            targetCountry = "US",
            targetCurrency = "USD",
            audienceSegment = CustomerSegment.STUDIO_AGENCY,
            plannedBudgetUsd = 250.0,
            discountPercentOffered = 25.0
        )
        assertTrue(created.success)
        assertTrue(created.requiresOwnerApproval)
        val camp = created.data!!
        assertEquals(CampaignStatus.PENDING_OWNER_APPROVAL.name, camp.status)

        // Cannot publish before Owner approval
        assertFalse(engine.publishScheduledCampaign(camp.campaignId).success)

        // Approving without budget override must fail because $250 > $200 cap
        assertFalse(engine.approveCampaignByOwner(camp.campaignId, allowBudgetOverride = false).success)

        // Approving with explicit Owner budget override approves the campaign,
        // and raising the Owner's monthly budget cap unlocks confirmed publishing.
        val approved = engine.approveCampaignByOwner(camp.campaignId, allowBudgetOverride = true)
        assertTrue(approved.success)
        assertEquals(CampaignStatus.SCHEDULED.name, approved.data?.status)

        // Publishing still blocks while monthly cap ($200) < campaign budget ($250)
        assertFalse(engine.publishScheduledCampaign(camp.campaignId).success)

        // Owner explicitly raises monthly budget cap to $300 -> publishing succeeds
        assertTrue(engine.updateOwnerPolicy(monthlyAdBudgetLimitUsd = 300.0).success)
        val published = engine.publishScheduledCampaign(camp.campaignId)
        assertTrue(published.success)
        assertEquals(CampaignStatus.PUBLISHED_CONFIRMED.name, published.data?.status)
        assertEquals("ext_google_ads_999", published.data?.publishedExternalPostId)
    }

    @Test
    fun `consent CRM requires explicit consent and blocks outreach after opt out`() = runBlocking {
        val engine = MarketingRevenueEngine(database, clockMs = { fixedClockMs })
        engine.ensureInitialized()

        val noConsent = engine.captureCustomerLead(
            fullName = "Unconsented Lead",
            contactChannel = "lead@example.com",
            companyOrRole = "Creator",
            segment = CustomerSegment.CREATOR_PRO,
            country = "IN",
            preferredLanguage = "Hindi",
            sourcePlatformId = "instagram",
            consentGranted = false
        )
        assertTrue(noConsent.success)
        // Marketing follow-up must be strictly blocked when explicit consent was not granted
        val blockedNoConsent = engine.sendPermittedLeadFollowUp(noConsent.data!!.leadId)
        assertFalse(blockedNoConsent.success)
        assertTrue(blockedNoConsent.message.contains("consent", ignoreCase = true))

        val consented = engine.captureCustomerLead(
            fullName = "Aarav Films",
            contactChannel = "aarav@films.example",
            companyOrRole = "Film Director",
            segment = CustomerSegment.INDIE_FILMMAKER,
            country = "IN",
            preferredLanguage = "Odia",
            sourcePlatformId = "youtube",
            consentGranted = true
        )
        assertTrue(consented.success)
        val leadId = consented.data!!.leadId

        val followUp1 = engine.sendPermittedLeadFollowUp(leadId)
        assertTrue(followUp1.success)
        assertEquals(1, followUp1.data?.followUpCount)

        // Opt out and confirm further outreach is strictly blocked
        assertTrue(engine.optOutLead(leadId).success)
        val blockedFollowUp = engine.sendPermittedLeadFollowUp(leadId)
        assertFalse(blockedFollowUp.success)
        assertTrue(blockedFollowUp.message.contains("opted out", ignoreCase = true))
    }

    @Test
    fun `HMAC webhook verification validates signatures blocks forged expired and raw card data and computes verified metrics`() = runBlocking {
        val engine = MarketingRevenueEngine(database, clockMs = { fixedClockMs })
        engine.ensureInitialized()
        engine.updateOwnerPolicy(monthlyAdBudgetLimitUsd = 100.0, spendingAlertThresholdPercent = 80)

        val secret = "test_webhook_signing_secret_29"
        val nowSec = fixedClockMs / 1000L
        val payload = """{"event":"payment.succeeded","tx":"tx_live_001","amount_usd":100.0}"""
        val validSig = PaymentWebhookVerifier.computeHmacSha256Hex(payload, nowSec, secret)

        // 1. Forged signature rejected
        val forged = engine.processVerifiedPaymentWebhook(
            rawPayloadJson = payload,
            timestampSeconds = nowSec,
            signatureHex = "0".repeat(64),
            webhookSecret = secret,
            externalTransactionId = "tx_forged",
            monetizationModelCode = "B",
            platformId = "youtube",
            customerLabel = "Studio A",
            grossAmountUsd = 100.0,
            taxAmountUsd = 18.0,
            currency = "USD",
            paymentProvider = "Stripe",
            isRecurringMonthly = true,
            isNewCustomer = true
        )
        assertFalse(forged.success)

        // 2. Expired timestamp (> 300s old) rejected (replay protection)
        val expiredSec = nowSec - 600L
        val expiredSig = PaymentWebhookVerifier.computeHmacSha256Hex(payload, expiredSec, secret)
        val expired = engine.processVerifiedPaymentWebhook(
            rawPayloadJson = payload,
            timestampSeconds = expiredSec,
            signatureHex = expiredSig,
            webhookSecret = secret,
            externalTransactionId = "tx_expired",
            monetizationModelCode = "B",
            platformId = "youtube",
            customerLabel = "Studio A",
            grossAmountUsd = 100.0,
            taxAmountUsd = 18.0,
            currency = "USD",
            paymentProvider = "Stripe",
            isRecurringMonthly = true,
            isNewCustomer = true
        )
        assertFalse(expired.success)

        // 3. Raw payment card PAN strictly rejected
        val rawCardPayload = """{"card":"4242424242424242","cvv":"123"}"""
        val rawCardSig = PaymentWebhookVerifier.computeHmacSha256Hex(rawCardPayload, nowSec, secret)
        val rawCardResult = engine.processVerifiedPaymentWebhook(
            rawPayloadJson = rawCardPayload,
            timestampSeconds = nowSec,
            signatureHex = rawCardSig,
            webhookSecret = secret,
            externalTransactionId = "tx_card",
            monetizationModelCode = "B",
            platformId = "youtube",
            customerLabel = "Unsafe Payload",
            grossAmountUsd = 50.0,
            taxAmountUsd = 0.0,
            currency = "USD",
            paymentProvider = "Stripe",
            isRecurringMonthly = false,
            isNewCustomer = true
        )
        assertFalse(rawCardResult.success)

        // 4. Valid HMAC webhook succeeds & issues invoice
        val verified = engine.processVerifiedPaymentWebhook(
            rawPayloadJson = payload,
            timestampSeconds = nowSec,
            signatureHex = validSig,
            webhookSecret = secret,
            externalTransactionId = "tx_live_001",
            monetizationModelCode = "B",
            platformId = "youtube",
            customerLabel = "Kalinga Cinema Studio",
            grossAmountUsd = 100.0,
            taxAmountUsd = 18.0,
            currency = "USD",
            paymentProvider = "Stripe",
            isRecurringMonthly = true,
            isNewCustomer = true
        )
        assertTrue(verified.success)
        assertNotNull(verified.data?.invoiceNumber)
        assertTrue(verified.data!!.invoiceNumber.startsWith("INV-BAS-"))

        // Idempotency check on duplicate webhook delivery
        val duplicate = engine.processVerifiedPaymentWebhook(
            rawPayloadJson = payload,
            timestampSeconds = nowSec,
            signatureHex = validSig,
            webhookSecret = secret,
            externalTransactionId = "tx_live_001",
            monetizationModelCode = "B",
            platformId = "youtube",
            customerLabel = "Kalinga Cinema Studio",
            grossAmountUsd = 100.0,
            taxAmountUsd = 18.0,
            currency = "USD",
            paymentProvider = "Stripe",
            isRecurringMonthly = true,
            isNewCustomer = true
        )
        assertTrue(duplicate.success)
        assertEquals(1, database.verifiedRevenueRecordDao().getAll().size)

        // Record verified ad spend ($85 -> triggers 80% spending alert on $100 cap) + refund ($10)
        assertTrue(engine.recordVerifiedRefundOrExpense("EXPENSE_ADS", "youtube", 85.0, "YouTube Promo", "ad_exp_1").success)
        assertTrue(engine.recordVerifiedRefundOrExpense("REFUND", "youtube", 10.0, "Partial Refund", "ref_1").success)

        val metrics = engine.computeVerifiedMetrics()
        assertEquals(100.0, metrics.verifiedTotalRevenueUsd, 0.001)
        assertEquals(100.0, metrics.verifiedMrrUsd, 0.001)
        assertEquals(10.0, metrics.verifiedRefundsUsd, 0.001)
        assertEquals(85.0, metrics.verifiedAdExpensesUsd, 0.001)
        assertEquals(5.0, metrics.verifiedNetRevenueUsd, 0.001) // 100 - 10 - 85
        assertTrue(metrics.isBudgetAlertTriggered)
        assertTrue((metrics.verifiedRoas ?: 0.0) > 1.0)
        assertEquals(85.0, metrics.verifiedCustomerAcquisitionCostUsd ?: 0.0, 0.001)
    }

    @Test
    fun `Room MIGRATION_19_20 creates all 14 Phase 29 and 33 tables non-destructively`() {
        val dbName = "migration_19_20_test.db"
        context.deleteDatabase(dbName)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(19) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS legacy_probe (id TEXT PRIMARY KEY NOT NULL)")
                        db.execSQL("INSERT INTO legacy_probe (id) VALUES ('preserved_row')")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val writable = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_19_20.migrate(writable)

        // Verify legacy data preserved
        writable.query("SELECT id FROM legacy_probe").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("preserved_row", cursor.getString(0))
        }

        // Verify key Phase 29 & Phase 33 tables exist
        val expectedTables = listOf(
            "phase29_platform_accounts",
            "phase29_campaigns",
            "phase29_leads",
            "phase29_monetization_plans",
            "phase29_revenue_records",
            "phase29_owner_policy",
            "phase29_audit_logs",
            "phase33_departments",
            "phase33_tasks",
            "phase33_approvals",
            "phase33_agent_messages",
            "phase33_software_improvements",
            "phase33_company_config",
            "phase33_audit_logs"
        )
        expectedTables.forEach { table ->
            writable.query("SELECT name FROM sqlite_master WHERE type='table' AND name=?", arrayOf(table)).use { c ->
                assertTrue("Expected table $table to exist after MIGRATION_19_20", c.moveToFirst())
            }
        }
        helper.close()
        context.deleteDatabase(dbName)
    }
}
