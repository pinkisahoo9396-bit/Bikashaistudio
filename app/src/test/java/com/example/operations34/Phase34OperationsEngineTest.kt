package com.example.operations34

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import com.example.ceo33.AiDepartmentId
import com.example.ceo33.CeoOrchestrationEngine
import com.example.ceo33.OwnerApprovalCategory
import com.example.data.local.CinemaAppDatabase
import com.example.marketing29.MarketingRevenueEngine
import com.example.marketing29.PaymentWebhookVerifier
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
class Phase34OperationsEngineTest {

    private lateinit var context: Context
    private lateinit var database: CinemaAppDatabase
    private lateinit var ceoEngine: CeoOrchestrationEngine
    private lateinit var marketingEngine: MarketingRevenueEngine
    private lateinit var fakeGateway: FakeOperations34Gateway
    private lateinit var engine: Operations34Engine
    private var fakeNowMs: Long = 1_760_000_000_000L

    private class FakeOperations34Gateway(
        var reachable: Boolean = true,
        var oauthSucceeds: Boolean = true,
        var returnRawTokenAttack: Boolean = false
    ) : Operations34BackendGateway {
        override suspend fun probeHttpsEndpoint(endpointUrl: String): BackendProbeResult =
            if (reachable) {
                BackendProbeResult(true, 200, ExecutionType.REAL_BACKEND_VERIFIED, "Mock HTTPS 200 OK")
            } else {
                BackendProbeResult(false, 503, ExecutionType.REAL_LOCAL_ENGINE, "Mock HTTPS 503")
            }

        override suspend fun verifyOAuthBackendStatus(
            backendBaseUrl: String,
            platformId: String,
            stateNonce: String
        ): Result<Pair<String, String>> = when {
            !oauthSucceeds -> Result.failure(IllegalStateException("Backend OAuth callback not completed"))
            returnRawTokenAttack -> Result.success("@bikash_official" to "ya29.a0AfH6SMC_raw_token_should_be_blocked_123456")
            else -> Result.success("@bikash_studio_$platformId" to "vault_ref_${platformId}_99")
        }

        override suspend fun syncVerifiedSocialAnalytics(
            backendBaseUrl: String,
            platformId: String,
            vaultRef: String
        ): SocialAnalyticsSyncResult =
            SocialAnalyticsSyncResult(true, followers = 12_500L, views = 480_000L, posts = 42, message = "Verified analytics synced")
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CinemaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        marketingEngine = MarketingRevenueEngine(database, clockMs = { fakeNowMs })
        ceoEngine = CeoOrchestrationEngine(database = database, marketingEngine = marketingEngine, firestoreSync = null, clockMs = { fakeNowMs })
        fakeGateway = FakeOperations34Gateway()
        engine = Operations34Engine(
            database = database,
            ceoEngine = ceoEngine,
            marketingEngine = marketingEngine,
            backendGateway = fakeGateway,
            firestoreSync = null,
            clockMs = { fakeNowMs }
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `Room MIGRATION_20_21 creates all four Phase 34 tables non destructively`() {
        val dbName = "test_migration_20_21_${System.nanoTime()}.db"
        context.deleteDatabase(dbName)
        val callback = object : SupportSQLiteOpenHelper.Callback(20) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS legacy_sentinel (id TEXT PRIMARY KEY NOT NULL, note TEXT NOT NULL)")
                db.execSQL("INSERT INTO legacy_sentinel (id, note) VALUES ('keep_me', 'Phase 1-33 preserved')")
            }
            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(callback)
                .build()
        )
        val sqLiteDb = helper.writableDatabase
        CinemaAppDatabase.MIGRATION_20_21.migrate(sqLiteDb)

        val expectedTables = listOf(
            "phase34_social_integrations",
            "phase34_payment_gateways",
            "phase34_execution_runs",
            "phase34_vision_model_records"
        )
        for (table in expectedTables) {
            val cursor = sqLiteDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'")
            assertTrue("Expected migrated table $table to exist", cursor.moveToFirst())
            cursor.close()
        }
        val legacyCursor = sqLiteDb.query("SELECT note FROM legacy_sentinel WHERE id='keep_me'")
        assertTrue(legacyCursor.moveToFirst())
        assertEquals("Phase 1-33 preserved", legacyCursor.getString(0))
        legacyCursor.close()
        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `department operations distinguish real vs simulated runs handle retries and enforce owner governance gates`() = runBlocking {
        engine.ensureInitialized()

        // 1. Real Local Engine execution
        val realRun = engine.executeDepartmentOperation(
            departmentId = AiDepartmentId.AI_CTO.id,
            actionTitle = "Verify 20-Engine Integrity",
            instruction = "Check all 20 cinema engine registries",
            isSimulatedDryRun = false
        )
        assertTrue(realRun.success)
        assertEquals(ExecutionType.REAL_LOCAL_ENGINE.name, realRun.data?.executionType)
        assertEquals("SUCCEEDED", realRun.data?.status)

        // 2. Simulated Dry Run execution
        val simRun = engine.executeDepartmentOperation(
            departmentId = AiDepartmentId.AI_MARKETING.id,
            actionTitle = "Dry-Run Launch Preview",
            instruction = "Simulate campaign scheduling",
            isSimulatedDryRun = true
        )
        assertTrue(simRun.success)
        assertEquals(ExecutionType.SIMULATED_DRY_RUN.name, simRun.data?.executionType)

        // 3. Failure & Retry recovery up to maxRetries = 3, then FAILED escalation
        val rId = realRun.data!!.runId
        assertEquals("RETRYING", engine.recordExecutionFailureAndRetry(rId, "Transient 502").data?.status)
        assertEquals("RETRYING", engine.recordExecutionFailureAndRetry(rId, "Transient 503").data?.status)
        assertEquals("RETRYING", engine.recordExecutionFailureAndRetry(rId, "Transient 504").data?.status)
        val exhausted = engine.recordExecutionFailureAndRetry(rId, "Permanent outage")
        assertFalse(exhausted.success)
        assertEquals("FAILED", exhausted.data?.status)

        // 4. Sensitive Governance Gates (Public Commitment & Destructive DB Op) require Owner Approval
        val pubCommit = engine.executeDepartmentOperation(
            departmentId = AiDepartmentId.AI_GLOBAL_PARTNERSHIPS.id,
            actionTitle = "Publish Revenue-Share Press Release",
            instruction = "Commit to public terms",
            sensitiveApprovalCategory = OwnerApprovalCategory.PUBLIC_COMMITMENT_COMMUNICATION
        )
        assertTrue(pubCommit.requiresOwnerApproval)
        assertEquals("BLOCKED_AWAITING_OWNER", pubCommit.data?.status)

        val destrDb = engine.executeDepartmentOperation(
            departmentId = AiDepartmentId.AI_CTO.id,
            actionTitle = "Purge Archived Cache Table",
            instruction = "Drop legacy records",
            sensitiveApprovalCategory = OwnerApprovalCategory.DESTRUCTIVE_DATABASE_OPERATION
        )
        assertTrue(destrDb.requiresOwnerApproval)
        assertEquals("BLOCKED_AWAITING_OWNER", destrDb.data?.status)

        // 5. Emergency Stop blocks all operations
        ceoEngine.triggerEmergencyStop(true)
        val blockedByEStop = engine.executeDepartmentOperation(
            departmentId = AiDepartmentId.AI_QUALITY_ASSURANCE.id,
            actionTitle = "QA Smoke",
            instruction = "Run smoke"
        )
        assertFalse(blockedByEStop.success)
        assertTrue(blockedByEStop.message.contains("Emergency Stop"))
    }

    @Test
    fun `social media OAuth 2_0 center enforces PKCE HTTPS zero raw tokens and verified backend status`() = runBlocking {
        engine.ensureInitialized()
        val seeded = database.socialOAuthIntegrationDao().getAll()
        assertEquals(6, seeded.size)
        assertTrue(seeded.all { it.connectionStatus == "NOT_CONNECTED" && it.ownerApprovalRequiredBeforePublish })

        // Reject raw token inside URL & insecure HTTP URL
        val rawTokenAttempt = engine.initiateSocialOAuth("youtube", "https://api.bikashai.example/?token=ya29.a0AfH6SMC_raw_token_should_be_blocked_123456")
        assertFalse(rawTokenAttempt.success)

        val httpAttempt = engine.initiateSocialOAuth("youtube", "http://insecure.example.com")
        assertFalse(httpAttempt.success)

        // Valid HTTPS PKCE initiation keeps status OAUTH_INITIATED (not fake connected)
        val initRes = engine.initiateSocialOAuth("youtube", "https://api.bikashai.example")
        assertTrue(initRes.success)
        assertEquals("OAUTH_INITIATED", initRes.data?.connectionStatus)
        assertNotNull(initRes.data?.pkceStateNonce)

        // Block raw token returned by compromised server
        fakeGateway.returnRawTokenAttack = true
        val blockedToken = engine.verifySocialOAuthCallback("youtube")
        assertFalse(blockedToken.success)
        fakeGateway.returnRawTokenAttack = false

        // Verified callback succeeds & unlocks verified analytics sync
        val verified = engine.verifySocialOAuthCallback("youtube")
        assertTrue(verified.success)
        assertEquals("VERIFIED_CONNECTED", verified.data?.connectionStatus)
        assertEquals(ExecutionType.REAL_BACKEND_VERIFIED, verified.executionType)

        val synced = engine.syncSocialPlatformAnalytics("youtube")
        assertTrue(synced.success)
        assertEquals(12_500L, synced.data?.verifiedFollowersCount)

        // Owner revocation clears vault ref and revokes access
        val revoked = engine.revokeSocialOAuth("youtube")
        assertTrue(revoked.success)
        assertEquals("REVOKED", revoked.data?.connectionStatus)
    }

    @Test
    fun `payment gateways block secret keys require owner live approval verify HMAC webhooks and prevent duplicates`() = runBlocking {
        engine.ensureInitialized()
        val seeded = database.paymentGatewayIntegrationDao().getAll()
        assertEquals(3, seeded.size)
        assertTrue(seeded.all { it.connectionStatus == "NOT_CONFIGURED" && !it.liveBillingEnabledByOwner && it.duplicatePaymentProtectionEnabled })

        // Block Razorpay / Stripe / Webhook secret keys in Android UI input
        assertFalse(engine.configurePaymentGatewayBackend("razorpay", "https://api.bikashai.example?key=rzp_live_1234567890abcd").success)
        assertFalse(engine.configurePaymentGatewayBackend("stripe", "whsec_1234567890abcdef").success)

        // Configure verified HTTPS backend -> SANDBOX_CONFIGURED, live billing still locked
        val cfg = engine.configurePaymentGatewayBackend("razorpay", "https://api.bikashai.example/billing/razorpay")
        assertTrue(cfg.success)
        assertEquals("SANDBOX_CONFIGURED", cfg.data?.connectionStatus)
        assertFalse(cfg.data!!.liveBillingEnabledByOwner)

        val payload = """{"event":"payment.captured","order_id":"ord_101","amount":29900}"""
        val secret = "test_backend_webhook_secret_only"
        val tsSec = fakeNowMs / 1000L
        val validRazorpaySig = Phase34SecurityGuard.computeRazorpayHmacHex(payload, secret)

        // Attempt to process payment BEFORE Owner approves live billing -> blocked
        val beforeApproval = engine.processGatewayVerifiedPayment(
            gatewayId = "razorpay",
            rawPayloadJson = payload,
            timestampSeconds = tsSec,
            signatureHeader = validRazorpaySig,
            backendWebhookSecret = secret,
            externalTransactionId = "rzp_tx_1001",
            customerLabel = "Aarav Studio",
            grossAmountUsd = 299.0,
            taxAmountUsd = 0.0,
            currency = "USD",
            isRecurringMonthly = true
        )
        assertFalse(beforeApproval.success)
        assertTrue(beforeApproval.requiresOwnerApproval)

        // Request & Approve Live Billing as Owner
        val reqLive = engine.requestLiveBillingActivation("razorpay")
        assertTrue(reqLive.success && reqLive.requiresOwnerApproval)
        val approvedLive = engine.finalizeOwnerLiveBillingApproval("razorpay", approved = true)
        assertTrue(approvedLive.success)
        assertTrue(approvedLive.data!!.liveBillingEnabledByOwner)
        assertEquals("LIVE_VERIFIED", approvedLive.data!!.connectionStatus)

        // Invalid signature rejected
        val forged = engine.processGatewayVerifiedPayment(
            gatewayId = "razorpay",
            rawPayloadJson = payload,
            timestampSeconds = tsSec,
            signatureHeader = "deadbeef_forged_signature",
            backendWebhookSecret = secret,
            externalTransactionId = "rzp_tx_forged",
            customerLabel = "Attacker",
            grossAmountUsd = 999.0,
            taxAmountUsd = 0.0,
            currency = "USD",
            isRecurringMonthly = false
        )
        assertFalse(forged.success)

        // Valid Razorpay HMAC-SHA256 webhook verified & invoiced
        val okPay = engine.processGatewayVerifiedPayment(
            gatewayId = "razorpay",
            rawPayloadJson = payload,
            timestampSeconds = tsSec,
            signatureHeader = validRazorpaySig,
            backendWebhookSecret = secret,
            externalTransactionId = "rzp_tx_1001",
            customerLabel = "Aarav Studio",
            grossAmountUsd = 299.0,
            taxAmountUsd = 0.0,
            currency = "USD",
            isRecurringMonthly = true
        )
        assertTrue(okPay.success)
        assertEquals(1, okPay.data?.verifiedTransactionsCount)
        assertEquals(1, okPay.data?.activeSubscriptionsCount)

        // Duplicate payment idempotency guard ignores second delivery
        val dupPay = engine.processGatewayVerifiedPayment(
            gatewayId = "razorpay",
            rawPayloadJson = payload,
            timestampSeconds = tsSec,
            signatureHeader = validRazorpaySig,
            backendWebhookSecret = secret,
            externalTransactionId = "rzp_tx_1001",
            customerLabel = "Aarav Studio",
            grossAmountUsd = 299.0,
            taxAmountUsd = 0.0,
            currency = "USD",
            isRecurringMonthly = true
        )
        assertTrue(dupPay.success)
        assertTrue(dupPay.message.contains("Duplicate", ignoreCase = true))
        assertEquals(1, database.paymentGatewayIntegrationDao().getById("razorpay")?.verifiedTransactionsCount)

        // Stripe HMAC verifier sanity check
        val stripeSig = PaymentWebhookVerifier.computeHmacSha256Hex(payload, tsSec, secret)
        assertTrue(
            Phase34SecurityGuard.verifyGatewayWebhook(
                PaymentGatewayProvider.STRIPE, payload, tsSec, stripeSig, secret, tsSec
            ).isSuccess
        )
    }

    @Test
    fun `Bikash Vision model roadmap enforces honesty guard and Real Time BI strictly separates ACTUAL ESTIMATE and FORECAST`() = runBlocking {
        engine.ensureInitialized()
        val visionRecords = database.bikashVisionModelRecordDao().getAll()
        assertEquals(6, visionRecords.size)
        assertTrue(visionRecords.all { !it.isProprietaryModelTrained && !it.isProprietaryModelDeployed })

        // Honesty guard blocks claiming proprietary model is trained
        val falseClaim = engine.logVisionResearchExperiment(
            title = "Fake Trained Model Claim",
            technicalSpecSummary = "Invalid claim",
            licenseNote = "None",
            claimModelTrained = true
        )
        assertFalse(falseClaim.success)
        assertTrue(falseClaim.message.contains("Honesty Block"))

        // Honest experiment logging succeeds with trained=false & deployed=false
        val honestExp = engine.logVisionResearchExperiment(
            title = "DiT Temporal Attention Ablation",
            technicalSpecSummary = "24fps motion consistency study",
            licenseNote = "Apache-2.0 baseline",
            claimModelTrained = false
        )
        assertTrue(honestExp.success)
        assertFalse(honestExp.data!!.isProprietaryModelTrained)
        assertFalse(honestExp.data!!.isProprietaryModelDeployed)

        // GPU cluster probe updates status honestly without claiming model trained
        val gpuProbe = engine.probeGpuClusterForVisionModel("https://gpu.bikashai.example/health")
        assertTrue(gpuProbe.success)
        assertFalse(gpuProbe.data!!.isProprietaryModelTrained)

        // Compute Real-Time BI snapshot and verify ACTUAL vs ESTIMATE vs FORECAST separation
        val bi = engine.computeRealTimeBiSnapshot()
        assertEquals(0.0, bi.actualRevenueUsd, 0.001)
        assertTrue(bi.forecastNextMonthRevenueGoalUsd >= 1000.0)
        assertEquals(12, bi.departmentProductivity.size)
        assertTrue(bi.visionModelHonestStatus.contains("NOT TRAINED"))
    }
}
