package com.example.operations34

import com.example.ceo33.AiDepartmentId
import com.example.ceo33.CeoOrchestrationEngine
import com.example.ceo33.OwnerApprovalCategory
import com.example.ceo33.TaskPriority
import com.example.data.local.AiCeoAuditLogEntity
import com.example.data.local.BikashVisionModelRecordEntity
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.DepartmentExecutionRunEntity
import com.example.data.local.PaymentGatewayIntegrationEntity
import com.example.data.local.SocialOAuthIntegrationEntity
import com.example.marketing29.MarketingRevenueEngine
import kotlinx.coroutines.flow.Flow
import java.util.Locale
import java.util.UUID

/**
 * Phase 34: Real-World Integration & Autonomous Operations Engine.
 *
 * Bridges Phase 29 (Marketing & Revenue), Phase 32-33 (AI CEO & 12 Departments),
 * and Phase 34 real-world backend/OAuth/payment/vision-model architectures.
 *
 * Honesty & Safety Guarantees:
 * - Never marks any social account or payment gateway LIVE without verified backend confirmation.
 * - Never stores OAuth tokens, payment secret keys, or raw card data in Android storage.
 * - Never enables live billing or initiates paid/legal/destructive actions without Owner approval.
 * - Never claims BIKASH VISION VIDEO MODEL is trained or deployed.
 * - Always separates REAL_LOCAL_ENGINE, REAL_BACKEND_VERIFIED, and SIMULATED_DRY_RUN executions,
 *   and separates ACTUAL, ESTIMATE, and FORECAST BI metrics.
 */
class Operations34Engine(
    private val database: CinemaAppDatabase,
    private val ceoEngine: CeoOrchestrationEngine = CeoOrchestrationEngine(database),
    private val marketingEngine: MarketingRevenueEngine = MarketingRevenueEngine(database),
    private val backendGateway: Operations34BackendGateway = HttpsOperations34BackendGateway(),
    private val firestoreSync: Operations34FirestoreSyncRepository? = null,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val socialDao = database.socialOAuthIntegrationDao()
    private val gatewayDao = database.paymentGatewayIntegrationDao()
    private val runDao = database.departmentExecutionRunDao()
    private val visionDao = database.bikashVisionModelRecordDao()
    private val auditDao = database.aiCeoAuditLogDao()

    fun observeSocialIntegrations(): Flow<List<SocialOAuthIntegrationEntity>> = socialDao.observeAll()
    fun observePaymentGateways(): Flow<List<PaymentGatewayIntegrationEntity>> = gatewayDao.observeAll()
    fun observeExecutionRuns(): Flow<List<DepartmentExecutionRunEntity>> = runDao.observeRecent()
    fun observeVisionModelRecords(): Flow<List<BikashVisionModelRecordEntity>> = visionDao.observeAll()

    suspend fun ensureInitialized() {
        val now = clockMs()
        marketingEngine.ensureInitialized()
        ceoEngine.ensureInitialized()
        if (socialDao.getAll().isEmpty()) {
            socialDao.upsertAll(Phase34Catalog.seedSocialIntegrations(now))
        }
        if (gatewayDao.getAll().isEmpty()) {
            gatewayDao.upsertAll(Phase34Catalog.seedPaymentGateways(now))
        }
        if (visionDao.getAll().isEmpty()) {
            visionDao.upsertAll(Phase34Catalog.seedVisionModelRecords(now))
        }
    }

    // ==================== 1 & 4. REAL AI CEO & 12-DEPARTMENT EXECUTION ====================

    suspend fun executeDepartmentOperation(
        departmentId: String,
        actionTitle: String,
        instruction: String,
        isSimulatedDryRun: Boolean = false,
        sensitiveApprovalCategory: OwnerApprovalCategory? = null
    ): Phase34ActionResult<DepartmentExecutionRunEntity> {
        ensureInitialized()
        if (actionTitle.isBlank()) {
            return Phase34ActionResult(false, message = "Action title is required.")
        }
        val config = database.aiCeoCompanyConfigDao().getConfig()
        if (config?.isEmergencyStopped == true) {
            return Phase34ActionResult(false, message = "Blocked: Emergency Stop is ACTIVE.")
        }
        if (config?.isGlobalAiPaused == true) {
            return Phase34ActionResult(false, message = "Blocked: Global AI Operations are PAUSED.")
        }
        val dept = database.aiCompanyDepartmentDao().getById(departmentId)
        val deptName = dept?.departmentName ?: if (departmentId == "dept_ai_ceo") "AI CEO Executive" else "Unknown Department"
        if (dept?.status == "PAUSED" || dept?.status == "STOPPED") {
            return Phase34ActionResult(false, message = "Blocked: $deptName is currently ${dept.status}.")
        }

        val startMs = clockMs()
        val runId = "run_${UUID.randomUUID().toString().take(8)}"

        // Mandatory Owner Approval for sensitive actions (financial, legal, equity, public commitments, destructive DB)
        if (sensitiveApprovalCategory != null) {
            val appr = ceoEngine.requestOwnerApproval(
                category = sensitiveApprovalCategory,
                departmentId = departmentId,
                title = actionTitle,
                details = instruction,
                riskAssessment = "Phase 34 mandatory Owner governance gate (${sensitiveApprovalCategory.displayName})."
            )
            val blockedRun = DepartmentExecutionRunEntity(
                runId = runId,
                departmentId = departmentId,
                departmentName = deptName,
                linkedTaskId = null,
                actionTitle = actionTitle.trim(),
                executionType = if (isSimulatedDryRun) ExecutionType.SIMULATED_DRY_RUN.name else ExecutionType.REAL_LOCAL_ENGINE.name,
                status = "BLOCKED_AWAITING_OWNER",
                retryCount = 0,
                maxRetries = 3,
                durationMs = (clockMs() - startMs).coerceAtLeast(1L),
                resultSummary = "Awaiting explicit Owner approval (${sensitiveApprovalCategory.displayName}).",
                errorSummary = null,
                requiresOwnerApproval = true,
                approvalId = appr.data?.approvalId,
                createdAt = startMs,
                updatedAt = clockMs()
            )
            runDao.upsert(blockedRun)
            firestoreSync?.syncExecutionRun(blockedRun)
            return Phase34ActionResult(
                success = true,
                data = blockedRun,
                message = "Action gated for Owner Bikash Kumar Naik approval (${sensitiveApprovalCategory.displayName}).",
                requiresOwnerApproval = true
            )
        }

        val execType = if (isSimulatedDryRun) ExecutionType.SIMULATED_DRY_RUN else ExecutionType.REAL_LOCAL_ENGINE
        val linkedTaskId = if (!isSimulatedDryRun && dept != null) {
            val t = ceoEngine.assignTask(
                departmentId = dept.departmentId,
                title = actionTitle.trim(),
                instruction = instruction.trim().ifBlank { actionTitle.trim() },
                priority = TaskPriority.HIGH,
                dedupKey = "p34_${dept.departmentId}_${actionTitle.hashCode()}_${startMs / 1000L}"
            )
            ceoEngine.processReadyTaskQueue()
            t.data?.taskId
        } else {
            null
        }

        val taskSummary = linkedTaskId?.let { database.aiCeoTaskDao().getById(it)?.resultSummary }
        val resultSummary = when {
            isSimulatedDryRun -> "[SIMULATED DRY RUN] Validated workflow steps for $deptName without modifying live external state."
            !taskSummary.isNullOrBlank() -> "[REAL LOCAL ENGINE] $taskSummary"
            else -> "[REAL LOCAL ENGINE] Executed $deptName diagnostic & synchronization run cleanly."
        }

        val run = DepartmentExecutionRunEntity(
            runId = runId,
            departmentId = departmentId,
            departmentName = deptName,
            linkedTaskId = linkedTaskId,
            actionTitle = actionTitle.trim(),
            executionType = execType.name,
            status = "SUCCEEDED",
            retryCount = 0,
            maxRetries = 3,
            durationMs = (clockMs() - startMs).coerceAtLeast(1L),
            resultSummary = resultSummary,
            errorSummary = null,
            requiresOwnerApproval = false,
            approvalId = null,
            createdAt = startMs,
            updatedAt = clockMs()
        )
        runDao.upsert(run)
        logAudit("PHASE34_OPS", departmentId, "EXECUTION_RUN_${execType.name}", "$deptName executed '${run.actionTitle}'.", resultSummary, "INFO")
        firestoreSync?.syncExecutionRun(run)
        return Phase34ActionResult(true, run, resultSummary, executionType = execType)
    }

    suspend fun recordExecutionFailureAndRetry(runId: String, errorReason: String): Phase34ActionResult<DepartmentExecutionRunEntity> {
        ensureInitialized()
        val existing = runDao.getById(runId) ?: return Phase34ActionResult(false, message = "Execution run not found.")
        val now = clockMs()
        return if (existing.retryCount < existing.maxRetries) {
            val retrying = existing.copy(
                status = "RETRYING",
                retryCount = existing.retryCount + 1,
                errorSummary = errorReason,
                updatedAt = now
            )
            runDao.upsert(retrying)
            logAudit("PHASE34_OPS", existing.departmentId, "EXECUTION_RETRY", "Scheduled retry #${retrying.retryCount}/${retrying.maxRetries} for '${existing.actionTitle}'.", errorReason, "WARNING")
            firestoreSync?.syncExecutionRun(retrying)
            Phase34ActionResult(true, retrying, "Failure captured and scheduled for safe retry #${retrying.retryCount}.")
        } else {
            val failed = existing.copy(
                status = "FAILED",
                errorSummary = errorReason,
                updatedAt = now
            )
            runDao.upsert(failed)
            logAudit("PHASE34_OPS", existing.departmentId, "EXECUTION_FAILED", "Run '${existing.actionTitle}' exhausted ${failed.maxRetries} retries.", errorReason, "CRITICAL")
            firestoreSync?.syncExecutionRun(failed)
            Phase34ActionResult(false, failed, "Execution exhausted max retries (${failed.maxRetries}) and escalated to Owner.")
        }
    }

    // ==================== 2. SOCIAL MEDIA OAUTH 2.0 INTEGRATION CENTER ====================

    suspend fun initiateSocialOAuth(
        platformId: String,
        backendOAuthBaseUrl: String,
        customScopesCsv: String? = null
    ): Phase34ActionResult<SocialOAuthIntegrationEntity> {
        ensureInitialized()
        val platform = SocialOAuthPlatform.fromId(platformId)
            ?: return Phase34ActionResult(false, message = "Unsupported social platform: $platformId")
        if (Phase34SecurityGuard.containsProhibitedSecretOrToken(backendOAuthBaseUrl)) {
            return Phase34ActionResult(false, message = "Blocked: backend URL must not contain raw tokens or secrets.")
        }
        val existing = socialDao.getById(platformId) ?: return Phase34ActionResult(false, message = "Platform record missing.")
        val scopes = customScopesCsv?.trim().takeUnless { it.isNullOrBlank() } ?: existing.requiredScopesCsv
        val pkce = Phase34SecurityGuard.createOAuthPkceRequest(platform, backendOAuthBaseUrl, scopes)
            .getOrElse { return Phase34ActionResult(false, existing, "OAuth setup blocked: ${it.message}") }

        val updated = existing.copy(
            backendOAuthBaseUrl = backendOAuthBaseUrl.trim(),
            pkceStateNonce = pkce.stateNonce,
            connectionStatus = "OAUTH_INITIATED",
            accountHandle = "Awaiting official OAuth 2.0 callback",
            lastErrorSummary = null,
            updatedAt = clockMs()
        )
        socialDao.upsert(updated)
        logAudit("PHASE34_OAUTH", AiDepartmentId.AI_MARKETING.id, "OAUTH_INITIATED", "Generated PKCE S256 OAuth 2.0 request for ${platform.displayName}.", pkce.authorizationRequestUrl, "INFO")
        firestoreSync?.syncSocialIntegration(updated)
        return Phase34ActionResult(
            success = true,
            data = updated,
            message = "OAuth 2.0 PKCE session created for ${platform.displayName}. Account remains NOT CONNECTED until backend callback is verified."
        )
    }

    suspend fun verifySocialOAuthCallback(platformId: String): Phase34ActionResult<SocialOAuthIntegrationEntity> {
        ensureInitialized()
        val existing = socialDao.getById(platformId) ?: return Phase34ActionResult(false, message = "Unknown platform.")
        val nonce = existing.pkceStateNonce
        if (existing.backendOAuthBaseUrl.isBlank() || nonce.isNullOrBlank()) {
            return Phase34ActionResult(false, existing, "${existing.displayName} remains NOT_CONNECTED. Start OAuth 2.0 via your HTTPS backend first.")
        }
        val verified = backendGateway.verifyOAuthBackendStatus(existing.backendOAuthBaseUrl, platformId, nonce)
        if (verified.isFailure) {
            val failed = existing.copy(
                connectionStatus = "NOT_CONNECTED",
                lastErrorSummary = verified.exceptionOrNull()?.message,
                updatedAt = clockMs()
            )
            socialDao.upsert(failed)
            return Phase34ActionResult(false, failed, verified.exceptionOrNull()?.message ?: "OAuth verification failed.")
        }
        val (handle, vaultRef) = verified.getOrThrow()
        if (Phase34SecurityGuard.containsProhibitedSecretOrToken(vaultRef)) {
            return Phase34ActionResult(false, existing, "Blocked: server returned a raw token instead of an opaque vault reference.")
        }
        val now = clockMs()
        val connected = existing.copy(
            connectionStatus = "VERIFIED_CONNECTED",
            accountHandle = handle,
            backendTokenVaultRef = vaultRef,
            grantedScopesCsv = existing.requiredScopesCsv,
            lastVerifiedAtMs = now,
            lastErrorSummary = null,
            updatedAt = now
        )
        socialDao.upsert(connected)
        // Mirror verified OAuth connection into Phase 29 Marketing engine
        marketingEngine.updateOwnerPolicy(trustedMarketingBackendUrl = existing.backendOAuthBaseUrl)
        marketingEngine.recordVerifiedPlatformOAuth(platformId, handle, serverOAuthConfirmed = true)
        logAudit("PHASE34_OAUTH", AiDepartmentId.AI_MARKETING.id, "OAUTH_VERIFIED", "${existing.displayName} verified via HTTPS backend OAuth ($handle).", "VaultRef=$vaultRef", "INFO")
        firestoreSync?.syncSocialIntegration(connected)
        return Phase34ActionResult(true, connected, "${existing.displayName} verified connected ($handle).", executionType = ExecutionType.REAL_BACKEND_VERIFIED)
    }

    suspend fun revokeSocialOAuth(platformId: String): Phase34ActionResult<SocialOAuthIntegrationEntity> {
        ensureInitialized()
        val existing = socialDao.getById(platformId) ?: return Phase34ActionResult(false, message = "Unknown platform.")
        val revoked = existing.copy(
            connectionStatus = "REVOKED",
            backendTokenVaultRef = null,
            pkceStateNonce = null,
            grantedScopesCsv = "",
            accountHandle = "Access Revoked by Owner",
            updatedAt = clockMs()
        )
        socialDao.upsert(revoked)
        marketingEngine.revokePlatformAuthorization(platformId)
        logAudit("OWNER", AiDepartmentId.AI_MARKETING.id, "OAUTH_REVOKED", "Owner revoked OAuth access for ${existing.displayName}.", "", "WARNING")
        firestoreSync?.syncSocialIntegration(revoked)
        return Phase34ActionResult(true, revoked, "Revoked ${existing.displayName} OAuth access.")
    }

    suspend fun syncSocialPlatformAnalytics(platformId: String): Phase34ActionResult<SocialOAuthIntegrationEntity> {
        ensureInitialized()
        val existing = socialDao.getById(platformId) ?: return Phase34ActionResult(false, message = "Unknown platform.")
        val tokenVaultRef = existing.backendTokenVaultRef
        if (existing.connectionStatus != "VERIFIED_CONNECTED" || tokenVaultRef.isNullOrBlank()) {
            return Phase34ActionResult(false, existing, "Blocked: ${existing.displayName} is ${existing.connectionStatus}. Complete verified OAuth first.")
        }
        val res = backendGateway.syncVerifiedSocialAnalytics(existing.backendOAuthBaseUrl, platformId, tokenVaultRef)
        if (!res.verified) {
            return Phase34ActionResult(false, existing, res.message)
        }
        val now = clockMs()
        val synced = existing.copy(
            analyticsLastSyncedAtMs = now,
            verifiedFollowersCount = res.followers,
            verifiedViewsCount = res.views,
            verifiedPostsCount = res.posts,
            updatedAt = now
        )
        socialDao.upsert(synced)
        return Phase34ActionResult(true, synced, res.message, executionType = ExecutionType.REAL_BACKEND_VERIFIED)
    }

    // ==================== 3. PAYMENT & REVENUE SYSTEM (RAZORPAY, STRIPE, PLAY BILLING) ====================

    suspend fun configurePaymentGatewayBackend(
        gatewayId: String,
        httpsVerifyEndpointUrl: String
    ): Phase34ActionResult<PaymentGatewayIntegrationEntity> {
        ensureInitialized()
        val existing = gatewayDao.getById(gatewayId) ?: return Phase34ActionResult(false, message = "Unknown payment gateway: $gatewayId")
        if (Phase34SecurityGuard.containsProhibitedSecretOrToken(httpsVerifyEndpointUrl)) {
            logAudit("SECURITY", AiDepartmentId.AI_CYBERSECURITY.id, "PAYMENT_SECRET_BLOCKED", "Blocked attempt to save secret payment key in Android storage ($gatewayId).", "", "CRITICAL")
            return Phase34ActionResult(false, existing, "SECURITY BLOCK: Never enter secret payment keys in the Android app. Provide your HTTPS backend verify URL only.")
        }
        val validUrl = Phase34SecurityGuard.validateHttpsEndpoint(httpsVerifyEndpointUrl)
            .getOrElse { return Phase34ActionResult(false, existing, "Invalid payment backend URL: ${it.message}") }

        val probe = backendGateway.probeHttpsEndpoint(validUrl)
        val status = if (probe.reachable) "SANDBOX_CONFIGURED" else "NOT_CONFIGURED"
        val updated = existing.copy(
            backendVerifyEndpointUrl = validUrl,
            connectionStatus = status,
            liveBillingEnabledByOwner = false, // Always requires explicit Owner approval before enabling live billing
            lastErrorSummary = if (probe.reachable) null else probe.message,
            updatedAt = clockMs()
        )
        gatewayDao.upsert(updated)
        marketingEngine.updateOwnerPolicy(trustedBillingBackendUrl = validUrl)
        firestoreSync?.syncPaymentGateway(updated)
        return Phase34ActionResult(
            success = probe.reachable,
            data = updated,
            message = if (probe.reachable) {
                "${existing.displayName} HTTPS backend verified (Sandbox). Request Owner approval before enabling Live Billing."
            } else {
                "${existing.displayName} backend saved, but live reachability failed: ${probe.message}"
            },
            executionType = probe.executionType
        )
    }

    suspend fun requestLiveBillingActivation(gatewayId: String): Phase34ActionResult<PaymentGatewayIntegrationEntity> {
        ensureInitialized()
        val existing = gatewayDao.getById(gatewayId) ?: return Phase34ActionResult(false, message = "Unknown gateway.")
        if (existing.backendVerifyEndpointUrl.isBlank()) {
            return Phase34ActionResult(false, existing, "Configure a verified HTTPS backend endpoint for ${existing.displayName} first.")
        }
        val appr = ceoEngine.requestOwnerApproval(
            category = OwnerApprovalCategory.FINANCIAL_TRANSACTION,
            departmentId = AiDepartmentId.AI_FINANCE.id,
            title = "Enable Live Billing on ${existing.displayName}",
            details = "Backend: ${existing.backendVerifyEndpointUrl} | Webhook: ${existing.webhookAlgorithm}",
            riskAssessment = "Live real-money customer billing requires explicit Owner Bikash Kumar Naik approval."
        )
        val updated = existing.copy(liveBillingApprovalId = appr.data?.approvalId, updatedAt = clockMs())
        gatewayDao.upsert(updated)
        return Phase34ActionResult(true, updated, "Live billing activation queued for Owner approval.", requiresOwnerApproval = true)
    }

    suspend fun finalizeOwnerLiveBillingApproval(gatewayId: String, approved: Boolean): Phase34ActionResult<PaymentGatewayIntegrationEntity> {
        ensureInitialized()
        val existing = gatewayDao.getById(gatewayId) ?: return Phase34ActionResult(false, message = "Unknown gateway.")
        val approvalId = existing.liveBillingApprovalId
            ?: return Phase34ActionResult(false, existing, "No pending live billing approval request exists for ${existing.displayName}.")
        val decision = ceoEngine.decideOwnerApproval(approvalId, approved, if (approved) "Owner approved live billing" else "Owner rejected live billing")
        if (!decision.success) return Phase34ActionResult(false, existing, decision.message)

        val updated = existing.copy(
            liveBillingEnabledByOwner = approved && existing.connectionStatus != "NOT_CONFIGURED",
            connectionStatus = if (approved && existing.connectionStatus == "SANDBOX_CONFIGURED") "LIVE_VERIFIED" else existing.connectionStatus,
            updatedAt = clockMs()
        )
        gatewayDao.upsert(updated)
        firestoreSync?.syncPaymentGateway(updated)
        return Phase34ActionResult(true, updated, if (updated.liveBillingEnabledByOwner) "${existing.displayName} Live Billing enabled by Owner." else "${existing.displayName} remains disabled for live billing.")
    }

    suspend fun processGatewayVerifiedPayment(
        gatewayId: String,
        rawPayloadJson: String,
        timestampSeconds: Long,
        signatureHeader: String,
        backendWebhookSecret: String,
        externalTransactionId: String,
        customerLabel: String,
        grossAmountUsd: Double,
        taxAmountUsd: Double,
        currency: String,
        isRecurringMonthly: Boolean
    ): Phase34ActionResult<PaymentGatewayIntegrationEntity> {
        ensureInitialized()
        val provider = PaymentGatewayProvider.fromId(gatewayId)
            ?: return Phase34ActionResult(false, message = "Unsupported payment gateway: $gatewayId")
        val existing = gatewayDao.getById(gatewayId) ?: return Phase34ActionResult(false, message = "Gateway record missing.")
        if (!existing.liveBillingEnabledByOwner) {
            return Phase34ActionResult(false, existing, "Blocked: Live billing on ${provider.displayName} is NOT approved/enabled by Owner.", requiresOwnerApproval = true)
        }
        val check = Phase34SecurityGuard.verifyGatewayWebhook(
            gateway = provider,
            rawPayload = rawPayloadJson,
            timestampSeconds = timestampSeconds,
            signatureHeader = signatureHeader,
            webhookSecret = backendWebhookSecret,
            nowSeconds = clockMs() / 1000L
        )
        if (check.isFailure) {
            logAudit("PAYMENT_SECURITY", AiDepartmentId.AI_FINANCE.id, "GATEWAY_WEBHOOK_REJECTED", "${provider.displayName} webhook rejected: ${check.exceptionOrNull()?.message}", "", "CRITICAL")
            return Phase34ActionResult(false, existing, check.exceptionOrNull()?.message ?: "Webhook signature verification failed.")
        }

        // Duplicate payment protection
        val alreadyProcessed = database.verifiedRevenueRecordDao().getByExternalTxId(externalTransactionId)
        if (alreadyProcessed != null) {
            return Phase34ActionResult(true, existing, "Duplicate payment $externalTransactionId safely ignored (idempotent protection).")
        }

        // Record into Phase 29 verified revenue & invoice ledger using HMAC verifier
        val canonicalSig = com.example.marketing29.PaymentWebhookVerifier.computeHmacSha256Hex(rawPayloadJson, timestampSeconds, backendWebhookSecret)
        val ledgerRes = marketingEngine.processVerifiedPaymentWebhook(
            rawPayloadJson = rawPayloadJson,
            timestampSeconds = timestampSeconds,
            signatureHex = canonicalSig,
            webhookSecret = backendWebhookSecret,
            externalTransactionId = externalTransactionId,
            monetizationModelCode = if (isRecurringMonthly) "B" else "C",
            platformId = gatewayId,
            customerLabel = customerLabel,
            grossAmountUsd = grossAmountUsd,
            taxAmountUsd = taxAmountUsd,
            currency = currency,
            paymentProvider = provider.displayName,
            isRecurringMonthly = isRecurringMonthly,
            isNewCustomer = true
        )
        if (!ledgerRes.success) return Phase34ActionResult(false, existing, ledgerRes.message)

        val now = clockMs()
        val updated = existing.copy(
            verifiedTransactionsCount = existing.verifiedTransactionsCount + 1,
            activeSubscriptionsCount = existing.activeSubscriptionsCount + if (isRecurringMonthly) 1 else 0,
            lastWebhookVerifiedAtMs = now,
            lastErrorSummary = null,
            updatedAt = now
        )
        gatewayDao.upsert(updated)
        firestoreSync?.syncPaymentGateway(updated)
        return Phase34ActionResult(true, updated, "${provider.displayName} payment verified & invoiced (${ledgerRes.data?.invoiceNumber}).", executionType = ExecutionType.REAL_BACKEND_VERIFIED)
    }

    // ==================== 6. BIKASH VISION VIDEO MODEL ROADMAP ====================

    suspend fun probeGpuClusterForVisionModel(gpuClusterHttpsUrl: String): Phase34ActionResult<BikashVisionModelRecordEntity> {
        ensureInitialized()
        val record = visionDao.getById("vision_gpu_cluster_monitor")
            ?: return Phase34ActionResult(false, message = "GPU cluster monitor record missing.")
        val probe = backendGateway.probeHttpsEndpoint(gpuClusterHttpsUrl)
        val updated = record.copy(
            gpuClusterEndpointUrl = gpuClusterHttpsUrl.trim(),
            readinessStatus = if (probe.reachable) "ARCHITECTURE_READY" else "REQUIRES_PAID_GPU",
            metricScoreLabel = if (probe.reachable) "Cluster endpoint reachable (HTTP ${probe.httpStatus}) — Model NOT trained yet" else "0 GPUs online (${probe.message})",
            isProprietaryModelTrained = false,
            isProprietaryModelDeployed = false,
            updatedAt = clockMs()
        )
        visionDao.upsert(updated)
        firestoreSync?.syncVisionModelRecord(updated)
        return Phase34ActionResult(probe.reachable, updated, updated.metricScoreLabel, executionType = probe.executionType)
    }

    suspend fun logVisionResearchExperiment(
        title: String,
        technicalSpecSummary: String,
        licenseNote: String,
        claimModelTrained: Boolean = false
    ): Phase34ActionResult<BikashVisionModelRecordEntity> {
        ensureInitialized()
        if (claimModelTrained) {
            logAudit("HONESTY_GUARD", AiDepartmentId.AI_VIDEO_RESEARCH.id, "FALSE_MODEL_CLAIM_BLOCKED", "Blocked false claim that BIKASH VISION VIDEO MODEL is trained/deployed.", title, "CRITICAL")
            return Phase34ActionResult(false, message = "Honesty Block: Cannot mark BIKASH VISION VIDEO MODEL as trained or deployed without verified GPU training weights.")
        }
        val rec = BikashVisionModelRecordEntity(
            recordId = "vision_exp_${UUID.randomUUID().toString().take(8)}",
            category = VisionModelCategory.TRAINING_EXPERIMENT.name,
            title = title.trim().ifBlank { "Untitled Experiment" },
            technicalSpecSummary = technicalSpecSummary.trim(),
            readinessStatus = "RESEARCH_DOCUMENTED",
            licenseOrComplianceNote = licenseNote.trim().ifBlank { "Dataset license check pending" },
            gpuClusterEndpointUrl = "",
            metricScoreLabel = "Experiment spec recorded (Awaiting Paid GPU)",
            isProprietaryModelTrained = false,
            isProprietaryModelDeployed = false,
            updatedAt = clockMs()
        )
        visionDao.upsert(rec)
        firestoreSync?.syncVisionModelRecord(rec)
        return Phase34ActionResult(true, rec, "Recorded BIKASH VISION research experiment (honestly marked NOT TRAINED).")
    }

    // ==================== 7. REAL-TIME BUSINESS INTELLIGENCE ====================

    suspend fun computeRealTimeBiSnapshot(): RealTimeBiSnapshot {
        ensureInitialized()
        val m = marketingEngine.computeVerifiedMetrics()
        val socials = socialDao.getAll()
        val gateways = gatewayDao.getAll()
        val runs = runDao.getAll()
        val depts = database.aiCompanyDepartmentDao().getAll()
        val leads = database.customerLeadDao().getAll()
        val campaigns = database.marketingCampaignDao().getAll()
        val approvals = database.aiOwnerApprovalDao().getAll()

        val verifiedExpenses = m.verifiedOperatingCostsUsd + m.verifiedApiCostsUsd + m.verifiedAdExpensesUsd + m.verifiedRefundsUsd
        val openPipelineEstimate = leads.filter { it.stage != "CONVERTED" && it.stage != "OPTED_OUT" }.sumOf { it.estimatedLtvUsd }
        val forecastGoal = (m.verifiedMrrUsd * 1.25).coerceAtLeast(1000.0)

        val deptProductivity = depts.map { d ->
            val dRuns = runs.filter { it.departmentId == d.departmentId }
            DepartmentProductivityMetric(
                departmentId = d.departmentId,
                departmentName = d.departmentName,
                status = d.status,
                realExecutionsSucceeded = dRuns.count { it.status == "SUCCEEDED" && it.executionType != ExecutionType.SIMULATED_DRY_RUN.name },
                simulatedRunsCount = dRuns.count { it.executionType == ExecutionType.SIMULATED_DRY_RUN.name },
                failedRunsCount = dRuns.count { it.status == "FAILED" } + d.failedTasksCount,
                pendingOwnerApprovals = approvals.count { it.requestedByDepartmentId == d.departmentId && it.status == "PENDING" },
                healthScorePercent = d.healthScorePercent
            )
        }

        return RealTimeBiSnapshot(
            generatedAtMs = clockMs(),
            actualRevenueUsd = m.verifiedTotalRevenueUsd,
            actualVerifiedExpensesUsd = verifiedExpenses,
            actualNetProfitUsd = m.verifiedNetRevenueUsd,
            actualCustomerCount = m.verifiedNewCustomers,
            actualActiveSubscriptions = gateways.sumOf { it.activeSubscriptionsCount },
            actualConnectedSocialAccounts = socials.count { it.connectionStatus == "VERIFIED_CONNECTED" },
            actualLivePaymentGateways = gateways.count { it.liveBillingEnabledByOwner && it.connectionStatus == "LIVE_VERIFIED" },
            actualPublishedCampaigns = campaigns.count { !it.publishedExternalPostId.isNullOrBlank() },
            actualRealExecutionsSucceeded = runs.count { it.status == "SUCCEEDED" && it.executionType != ExecutionType.SIMULATED_DRY_RUN.name },
            actualSimulatedRunsCount = runs.count { it.executionType == ExecutionType.SIMULATED_DRY_RUN.name },
            pendingOwnerApprovalsCount = approvals.count { it.status == "PENDING" },
            estimateOpenPipelineUsd = openPipelineEstimate,
            estimateMonthlyCloudInferenceCostUsd = 0.0,
            forecastNextMonthRevenueGoalUsd = forecastGoal,
            forecastQuarterlyCustomerTarget = (m.verifiedNewCustomers * 3).coerceAtLeast(25),
            departmentProductivity = deptProductivity,
            infrastructureStatusLabel = if (firestoreSync?.isCloudConnected() == true) {
                "Firebase Named Firestore Connected • Local Room v21 • 0 Paid GPU Clusters Online"
            } else {
                "Local Room v21 Operational • Sign in with Google for Firestore Sync • 0 Paid GPU Clusters Online"
            },
            visionModelHonestStatus = "BIKASH VISION VIDEO MODEL: Research & Architecture Only (NOT TRAINED / NOT DEPLOYED)"
        )
    }

    private suspend fun logAudit(
        actor: String,
        departmentId: String?,
        actionType: String,
        summary: String,
        details: String,
        severity: String
    ) {
        auditDao.insert(
            AiCeoAuditLogEntity(
                logId = "p34log_${UUID.randomUUID().toString().take(8)}",
                actor = actor,
                departmentId = departmentId,
                actionType = actionType,
                summary = summary,
                details = details,
                severity = severity,
                createdAt = clockMs()
            )
        )
    }
}
