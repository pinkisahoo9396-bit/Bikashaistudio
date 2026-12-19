package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Phase 34: Official OAuth 2.0 Social Media Integration record.
 * Security invariant: Raw OAuth access/refresh tokens are NEVER stored on device;
 * only non-secret backend vault reference IDs, scopes, and verified status metadata live here.
 */
@Entity(tableName = "phase34_social_integrations")
data class SocialOAuthIntegrationEntity(
    @PrimaryKey val platformId: String, // youtube, facebook, instagram, tiktok, x_twitter, linkedin
    val displayName: String,
    val officialOAuthAuthorizeUrl: String,
    val officialApiDocsUrl: String,
    val requiredScopesCsv: String,
    val grantedScopesCsv: String,
    val backendOAuthBaseUrl: String,
    val backendTokenVaultRef: String?, // Non-secret opaque server reference; NEVER a raw token
    val pkceStateNonce: String?,
    val connectionStatus: String, // NOT_CONNECTED, OAUTH_INITIATED, VERIFIED_CONNECTED, TOKEN_EXPIRED, REVOKED
    val accountHandle: String,
    val ownerApprovalRequiredBeforePublish: Boolean,
    val analyticsLastSyncedAtMs: Long?,
    val verifiedFollowersCount: Long,
    val verifiedViewsCount: Long,
    val verifiedPostsCount: Int,
    val lastVerifiedAtMs: Long?,
    val lastErrorSummary: String?,
    val updatedAt: Long
)

/**
 * Phase 34: Payment & Billing Gateway Integration record (Razorpay, Stripe, Google Play Billing).
 * Security invariant: Secret API keys, webhook signing secrets, and raw card numbers are NEVER stored here.
 */
@Entity(tableName = "phase34_payment_gateways")
data class PaymentGatewayIntegrationEntity(
    @PrimaryKey val gatewayId: String, // razorpay, stripe, google_play_billing
    val displayName: String,
    val supportedCurrenciesCsv: String,
    val backendVerifyEndpointUrl: String,
    val webhookAlgorithm: String, // HMAC-SHA256 / PLAY_DEVELOPER_API_SERVER
    val connectionStatus: String, // NOT_CONFIGURED, SANDBOX_CONFIGURED, LIVE_VERIFIED, DISABLED
    val liveBillingEnabledByOwner: Boolean,
    val liveBillingApprovalId: String?,
    val duplicatePaymentProtectionEnabled: Boolean,
    val activeSubscriptionsCount: Int,
    val verifiedTransactionsCount: Int,
    val verifiedRefundsCount: Int,
    val lastWebhookVerifiedAtMs: Long?,
    val lastErrorSummary: String?,
    val updatedAt: Long
)

/**
 * Phase 34: Centralized AI Department Execution Run log.
 * Explicitly separates REAL_LOCAL_ENGINE, REAL_BACKEND_VERIFIED, and SIMULATED_DRY_RUN executions.
 */
@Entity(tableName = "phase34_execution_runs")
data class DepartmentExecutionRunEntity(
    @PrimaryKey val runId: String,
    val departmentId: String, // dept_ai_ceo or dept_ai_cto .. dept_ai_quality_assurance
    val departmentName: String,
    val linkedTaskId: String?,
    val actionTitle: String,
    val executionType: String, // REAL_LOCAL_ENGINE, REAL_BACKEND_VERIFIED, SIMULATED_DRY_RUN
    val status: String, // QUEUED, RUNNING, SUCCEEDED, RETRYING, FAILED, BLOCKED_AWAITING_OWNER
    val retryCount: Int,
    val maxRetries: Int,
    val durationMs: Long,
    val resultSummary: String,
    val errorSummary: String?,
    val requiresOwnerApproval: Boolean,
    val approvalId: String?,
    val createdAt: Long,
    val updatedAt: Long
)

/**
 * Phase 34: BIKASH VISION VIDEO MODEL Technical Research, GPU Infrastructure & Roadmap Ledger.
 * Honesty invariant: Never falsely claims a proprietary model is trained or deployed.
 */
@Entity(tableName = "phase34_vision_model_records")
data class BikashVisionModelRecordEntity(
    @PrimaryKey val recordId: String,
    val category: String, // OPEN_WEIGHT_EVALUATION, GPU_CLUSTER_MONITOR, DATASET_LICENSE, TRAINING_EXPERIMENT, EVALUATION_BENCHMARK, INFERENCE_API_ARCHITECTURE
    val title: String,
    val technicalSpecSummary: String,
    val readinessStatus: String, // RESEARCH_DOCUMENTED, OPEN_WEIGHT_BENCHMARKED, REQUIRES_PAID_GPU, LICENSE_PENDING, ARCHITECTURE_READY
    val licenseOrComplianceNote: String,
    val gpuClusterEndpointUrl: String,
    val metricScoreLabel: String,
    val isProprietaryModelTrained: Boolean,
    val isProprietaryModelDeployed: Boolean,
    val updatedAt: Long
)
