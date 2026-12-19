package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * PHASE 26–28: Verified AI Technology Partner Company record.
 * Strictly stores verified public URLs, discovery timestamp, contact tracking,
 * opt-out state, and server-side backend integration metadata (never raw API keys).
 */
@Entity(tableName = "phase26_partner_companies")
data class PartnerCompanyEntity(
    @PrimaryKey val partnerId: String,
    val companyName: String,
    val category: String, // VIDEO_AI, VOICE_AI, MUSIC_AI, VFX_RENDERING
    val officialWebsiteUrl: String,
    val officialPartnershipPageUrl: String,
    val startupProgramUrl: String,
    val developerProgramUrl: String,
    val officialSubmissionUrl: String,
    val devRelEmail: String, // Blank unless owner enters an officially verified contact email
    val businessDevContact: String,
    val verifiedSourceUrl: String,
    val discoveryDateMs: Long,
    val contactStatus: String, // DISCOVERED, CONTACT_VERIFIED, PROPOSAL_READY, CONTACTED, RESPONSE_RECEIVED, NEGOTIATING, APPROVED, REJECTED, OPTED_OUT
    val dateContactedMs: Long?,
    val lastResponseReceivedMs: Long?,
    val nextFollowUpDateMs: Long?,
    val isOptedOut: Boolean,
    val integrationStatus: String, // NOT_INTEGRATED, API_NOT_CONFIGURED, CONFIGURED_PENDING_VERIFICATION, LIVE_VERIFIED, SUSPENDED
    val backendConfigRef: String, // Safe reference URI only (never raw API key)
    val sponsoredCreditsUsd: Double,
    val usedCreditsUsd: Double,
    val quotaSummary: String,
    val rateLimitSummary: String,
    val apiHealthStatus: String,
    val notes: String,
    val updatedAt: Long
)

/**
 * PHASE 26–27: Company-Specific 10% Revenue-Sharing Partnership Proposal (PROPOSAL ONLY).
 */
@Entity(tableName = "phase26_proposals")
data class PartnershipProposalEntity(
    @PrimaryKey val proposalId: String,
    val partnerId: String,
    val companyName: String,
    val category: String,
    val proposalTitle: String,
    val proposedRevenueSharePercent: Double,
    val requestedBenefitsCsv: String,
    val introductionSection: String,
    val platformVisionSection: String,
    val technicalIntegrationSection: String,
    val mutualBenefitsSection: String,
    val negotiationTermsSection: String,
    val ownerContactName: String,
    val ownerContactEmail: String,
    val fullProposalBody: String,
    val status: String, // DRAFT, READY_TO_SEND, SENT, RESPONSE_RECEIVED, NEGOTIATING, APPROVED, REJECTED
    val pdfFilePath: String?,
    val versionNumber: Int,
    val createdAt: Long,
    val updatedAt: Long
)

/**
 * PHASE 26–27: Editable Digital Partnership Agreement (Clauses A–K) with version history
 * and strict non-binding / verified e-signature boundary.
 */
@Entity(tableName = "phase26_agreements")
data class PartnershipAgreementEntity(
    @PrimaryKey val agreementId: String,
    val partnerId: String,
    val companyName: String,
    val proposalId: String?,
    val versionNumber: Int,
    val revenueSharePercent: Double,
    val clauseAParties: String,
    val clauseBPurpose: String,
    val clauseCRevenueSharing: String,
    val clauseDApiAccess: String,
    val clauseEApiUsage: String,
    val clauseFIntellectualProperty: String,
    val clauseGDataProtection: String,
    val clauseHSecurity: String,
    val clauseIPaymentReporting: String,
    val clauseJTermination: String,
    val clauseKLegalAcceptance: String,
    val partnerRepresentativeName: String,
    val partnerRepresentativeTitle: String,
    val studioSignatoryName: String,
    val studioSignatoryTitle: String,
    val studioSignedAtMs: Long?,
    val partnerSignedAtMs: Long?,
    val eSignatureProviderName: String,
    val eSignatureEnvelopeId: String?,
    val eSignatureVerificationHash: String?,
    val status: String, // DRAFT_NON_BINDING, UNDER_REVIEW, PENDING_OWNER_APPROVAL, PENDING_VERIFIED_ESIGNATURE, SIGNED_VERIFIED, REJECTED, SUPERSEDED
    val isLegallyBindingVerified: Boolean,
    val draftPdfPath: String?,
    val signedArchivePdfPath: String?,
    val negotiationSummary: String,
    val createdAt: Long,
    val updatedAt: Long
)

/**
 * PHASE 26–27: Outbound & Inbound Partnership Email Ledger with 8-Category Reply Classifier
 * and Owner Approval Gate.
 */
@Entity(tableName = "phase26_email_messages")
data class PartnershipEmailMessageEntity(
    @PrimaryKey val messageId: String,
    val partnerId: String,
    val companyName: String,
    val proposalId: String?,
    val direction: String, // OUTBOUND, INBOUND
    val senderAddress: String,
    val recipientAddress: String,
    val subject: String,
    val body: String,
    val attachmentPdfPath: String?,
    val providerMessageId: String?, // Verified Gmail/backend Message-ID only
    val deliveryStatus: String, // DRAFT, PENDING_OWNER_APPROVAL, SENDING, SENT_CONFIRMED, FAILED, EMAIL_NOT_CONFIGURED, BLOCKED_SAFETY_STOP, BLOCKED_OPT_OUT, RECEIVED
    val replyCategory: String?, // GENERAL_INTRO..CONTRACT_ACCEPTANCE
    val sentiment: String?, // POSITIVE, NEUTRAL, CONDITIONAL, NEGATIVE
    val aiRecommendedReply: String?,
    val aiNegotiationStrategy: String?,
    val requiresOwnerApproval: Boolean,
    val ownerApproved: Boolean,
    val autoReplyEligible: Boolean,
    val errorDetail: String?,
    val createdAt: Long,
    val sentOrReceivedAtMs: Long?
)

/**
 * PHASE 27: Autonomous Follow-Up Schedule (+5 business days 1st, +7 business days 2nd).
 */
@Entity(tableName = "phase26_follow_ups")
data class PartnershipFollowUpEntity(
    @PrimaryKey val followUpId: String,
    val partnerId: String,
    val companyName: String,
    val proposalId: String?,
    val sequenceNumber: Int, // 1 (+5 business days) or 2 (+7 business days)
    val scheduledAtMs: Long,
    val status: String, // SCHEDULED, PAUSED, SENT_CONFIRMED, STOPPED_REPLIED, STOPPED_REJECTED, STOPPED_OPT_OUT, STOPPED_OWNER, FAILED_NOT_CONFIGURED
    val subject: String,
    val body: String,
    val stopReason: String?,
    val updatedAt: Long
)

/**
 * PHASE 27: Singleton Agent Operating Mode, 5-Point Pre-Campaign Owner Authorization,
 * Anti-Spam Cap, Emergency Safety Switches, and Trusted HTTPS Backend Endpoints.
 */
@Entity(tableName = "phase26_agent_config")
data class PartnershipAgentConfigEntity(
    @PrimaryKey val configId: String = "singleton_agent_config",
    val operatingMode: String, // MANUAL, SUPERVISED, AUTONOMOUS_ROUTINE
    val isAgentPaused: Boolean,
    val isAllEmailsStopped: Boolean,
    val isEmailAccessRevoked: Boolean,
    val reviewBeforeSendingEnabled: Boolean,
    val authorizedBusinessEmail: String,
    val gmailOAuthStatus: String, // NOT_CONNECTED, OAUTH_BACKEND_CONFIGURED, REVOKED
    val trustedEmailBackendUrl: String,
    val trustedESignatureBackendUrl: String,
    val maxEmailsPerDay: Int,
    val maxEmailsPerCampaign: Int,
    val emailsSentToday: Int,
    val lastResetEpochDay: Long,
    val campaignAuthEmailAccount: Boolean,
    val campaignAuthRecipientList: Boolean,
    val campaignAuthProposalContent: Boolean,
    val campaignAuthRevenueTerms: Boolean,
    val campaignAuthSendingLimits: Boolean,
    val ownerAuthorizedAtMs: Long?,
    val updatedAt: Long
)

/**
 * PHASE 26–28: Immutable Partnership & Agent Activity Audit Log.
 */
@Entity(tableName = "phase26_audit_logs")
data class PartnershipAuditLogEntity(
    @PrimaryKey val logId: String,
    val partnerId: String?,
    val actor: String, // OWNER, AUTONOMOUS_AGENT, EMAIL_GATEWAY, ESIGN_GATEWAY, SYSTEM_SECURITY
    val actionType: String,
    val summary: String,
    val details: String,
    val severity: String, // INFO, WARNING, APPROVAL_REQUIRED, SECURITY_BLOCK
    val createdAt: Long
)
