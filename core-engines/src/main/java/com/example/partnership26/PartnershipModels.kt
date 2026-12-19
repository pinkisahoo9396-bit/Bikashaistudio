package com.example.partnership26

import com.example.data.local.PartnerCompanyEntity

const val DRAFT_NON_BINDING_WATERMARK = "DRAFT – NON-BINDING – SUBJECT TO MUTUAL APPROVAL"
const val DEFAULT_PROPOSED_REVENUE_SHARE_PERCENT = 10.0

enum class PartnerCategory(val displayName: String) {
    VIDEO_AI("Video AI"),
    VOICE_AI("Voice & Speech AI"),
    MUSIC_AI("Music AI"),
    VFX_RENDERING("VFX & Rendering");

    companion object {
        fun fromStored(value: String): PartnerCategory =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: VIDEO_AI
    }
}

enum class PartnerContactStatus(val displayLabel: String) {
    DISCOVERED("DISCOVERED"),
    CONTACT_VERIFIED("CONTACT VERIFIED"),
    PROPOSAL_READY("PROPOSAL READY"),
    CONTACTED("CONTACTED"),
    RESPONSE_RECEIVED("RESPONSE RECEIVED"),
    NEGOTIATING("NEGOTIATING"),
    APPROVED("APPROVED"),
    REJECTED("REJECTED"),
    OPTED_OUT("OPTED OUT / UNSUBSCRIBED");

    companion object {
        fun fromStored(value: String): PartnerContactStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: DISCOVERED
    }
}

enum class ProposalStatus(val displayLabel: String) {
    DRAFT("DRAFT"),
    READY_TO_SEND("READY TO SEND"),
    SENT("SENT"),
    RESPONSE_RECEIVED("RESPONSE RECEIVED"),
    NEGOTIATING("NEGOTIATING"),
    APPROVED("APPROVED"),
    REJECTED("REJECTED");

    companion object {
        fun fromStored(value: String): ProposalStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: DRAFT
    }
}

enum class AgreementStatus(val displayLabel: String) {
    DRAFT_NON_BINDING("DRAFT – NON-BINDING"),
    UNDER_REVIEW("UNDER REVIEW"),
    PENDING_OWNER_APPROVAL("PENDING OWNER APPROVAL"),
    PENDING_VERIFIED_ESIGNATURE("PENDING VERIFIED E-SIGNATURE"),
    SIGNED_VERIFIED("SIGNED & VERIFIED"),
    REJECTED("REJECTED"),
    SUPERSEDED("SUPERSEDED");

    companion object {
        fun fromStored(value: String): AgreementStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: DRAFT_NON_BINDING
    }
}

enum class EmailDeliveryStatus(val displayLabel: String) {
    DRAFT("DRAFT"),
    PENDING_OWNER_APPROVAL("OWNER APPROVAL REQUIRED"),
    SENDING("SENDING"),
    SENT_CONFIRMED("SENT (CONFIRMED)"),
    FAILED("FAILED"),
    EMAIL_NOT_CONFIGURED("EMAIL NOT CONFIGURED"),
    BLOCKED_SAFETY_STOP("BLOCKED BY SAFETY CONTROL"),
    BLOCKED_OPT_OUT("BLOCKED (OPTED OUT)"),
    RECEIVED("RECEIVED");

    companion object {
        fun fromStored(value: String): EmailDeliveryStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: DRAFT
    }
}

enum class PartnerIntegrationStatus(val displayLabel: String) {
    NOT_INTEGRATED("NOT INTEGRATED"),
    API_NOT_CONFIGURED("API NOT CONFIGURED"),
    CONFIGURED_PENDING_VERIFICATION("CONFIGURED (UNVERIFIED)"),
    LIVE_VERIFIED("LIVE VERIFIED"),
    SUSPENDED("SUSPENDED");

    companion object {
        fun fromStored(value: String): PartnerIntegrationStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: API_NOT_CONFIGURED
    }
}

enum class FollowUpStatus(val displayLabel: String) {
    SCHEDULED("SCHEDULED"),
    PAUSED("PAUSED"),
    SENT_CONFIRMED("SENT (CONFIRMED)"),
    STOPPED_REPLIED("STOPPED (PARTNER REPLIED)"),
    STOPPED_REJECTED("STOPPED (REJECTED)"),
    STOPPED_OPT_OUT("STOPPED (OPTED OUT)"),
    STOPPED_OWNER("STOPPED BY OWNER"),
    FAILED_NOT_CONFIGURED("NOT SENT (EMAIL NOT CONFIGURED)");

    companion object {
        fun fromStored(value: String): FollowUpStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SCHEDULED
    }
}

/**
 * Phase 27 Section D: Three Human Approval Operating Modes.
 */
enum class PartnershipOperatingMode(
    val displayTitle: String,
    val description: String
) {
    MANUAL(
        "MODE 1 – MANUAL APPROVAL",
        "AI drafts proposals, agreements & replies; owner explicitly reviews and approves every outgoing email."
    ),
    SUPERVISED(
        "MODE 2 – SUPERVISED AUTONOMY",
        "AI handles verified routine informational replies (Categories 1–3) within daily caps; owner approves meetings, pricing, revenue sharing & legal terms."
    ),
    AUTONOMOUS_ROUTINE(
        "MODE 3 – AUTONOMOUS ROUTINE",
        "AI sends pre-authorized proposals, +5/+7 business-day follow-ups & routine replies; financial commitments, legal changes, signatures & payments ALWAYS require owner approval."
    );

    companion object {
        fun fromStored(value: String): PartnershipOperatingMode =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: MANUAL
    }
}

/**
 * Phase 27 Section E: All 8 Incoming Reply Categories.
 * Categories 1–3: routine informational replies (auto-reply eligible in Supervised/Autonomous modes).
 * Categories 4–8: ALWAYS require explicit owner approval; Categories 7 & 8 NEVER auto-accepted.
 */
enum class IncomingReplyCategory(
    val categoryNumber: Int,
    val displayLabel: String,
    val isAutoReplyPermittedInSupervisedOrAuto: Boolean,
    val alwaysRequiresOwnerApproval: Boolean
) {
    GENERAL_INTRO(1, "1. General Introduction", true, false),
    PLATFORM_INFO(2, "2. Platform Information Request", true, false),
    API_DOCS(3, "3. API Documentation / Technical Specs", true, false),
    MEETING_REQUEST(4, "4. Meeting / Call Scheduling", false, true),
    API_PRICING(5, "5. API Pricing / Grant Credits", false, true),
    REVENUE_NEGOTIATION(6, "6. Revenue-Sharing Negotiation", false, true),
    LEGAL_CHANGES(7, "7. Legal Agreement Redlines / Changes", false, true),
    CONTRACT_ACCEPTANCE(8, "8. Contract Acceptance / Signing", false, true);

    companion object {
        fun fromStored(value: String?): IncomingReplyCategory? =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
    }
}

enum class ReplySentiment(val displayLabel: String) {
    POSITIVE("POSITIVE"),
    NEUTRAL("NEUTRAL"),
    CONDITIONAL("CONDITIONAL"),
    NEGATIVE("NEGATIVE / DECLINE");

    companion object {
        fun fromStored(value: String?): ReplySentiment? =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
    }
}

/**
 * Combined KPI metrics for Phase 26 Section 1 & Phase 27 Section H dashboards.
 */
data class PartnershipDashboardMetrics(
    val companiesDiscovered: Int = 0,
    val verifiedContacts: Int = 0,
    val totalProposals: Int = 0,
    val draftAgreements: Int = 0,
    val proposalsReadyToSend: Int = 0,
    val sentProposals: Int = 0,
    val companiesContacted: Int = 0,
    val responsesReceived: Int = 0,
    val automaticRepliesSent: Int = 0,
    val ownerApprovalRequired: Int = 0,
    val negotiationsInProgress: Int = 0,
    val agreementsPending: Int = 0,
    val agreementsSignedVerified: Int = 0,
    val approvedPartnerships: Int = 0,
    val rejectedProposals: Int = 0,
    val sponsoredApiCreditsUsd: Double = 0.0,
    val activeProviderIntegrations: Int = 0
)

/**
 * Phase 28 World-Class Global Production Architecture Pillar Audit Model (Pillars A–L).
 */
enum class ArchitectureReadinessTier(val displayLabel: String) {
    LOCAL_FUNCTIONAL("LOCAL FUNCTIONAL"),
    LIVE_VERIFIED("LIVE VERIFIED"),
    CONFIGURED_PENDING_VERIFICATION("CONFIGURED – UNVERIFIED"),
    API_NOT_CONFIGURED("API / BACKEND NOT CONFIGURED")
}

data class Phase28ArchitecturePillar(
    val code: String,
    val title: String,
    val readinessTier: ArchitectureReadinessTier,
    val implementedComponents: String,
    val honestyDisclosure: String,
    val requiresExternalCredentials: Boolean
)

data class Phase28GlobalArchitectureReport(
    val generatedAtMs: Long,
    val supportedLanguages: List<String>,
    val totalModularEngines: Int,
    val localFunctionalCount: Int,
    val apiNotConfiguredCount: Int,
    val pillars: List<Phase28ArchitecturePillar>
)

/**
 * Verified Official Target Partner Directory (Phases 26 & 27).
 * STRICT RULE: Contains ONLY verified public official website/program URLs.
 * ZERO invented email addresses or fictional personal contacts.
 */
object VerifiedPartnerCatalog {

    val DEFAULT_REQUESTED_BENEFITS: List<String> = listOf(
        "Sponsored API credits",
        "Free or discounted developer API access",
        "Startup or developer partnership support",
        "Access to authorized production API endpoints",
        "Technical integration assistance",
        "Testing and development credits",
        "Special startup partnership pricing"
    )

    fun seedPartners(discoveryTimestampMs: Long): List<PartnerCompanyEntity> = listOf(
        // VIDEO AI
        PartnerCompanyEntity(
            partnerId = "partner_google_veo_cloud",
            companyName = "Google Veo / Google Cloud AI",
            category = PartnerCategory.VIDEO_AI.name,
            officialWebsiteUrl = "https://cloud.google.com/vertex-ai",
            officialPartnershipPageUrl = "https://cloud.google.com/partners",
            startupProgramUrl = "https://cloud.google.com/startup",
            developerProgramUrl = "https://ai.google.dev",
            officialSubmissionUrl = "https://cloud.google.com/startup/apply",
            devRelEmail = "",
            businessDevContact = "",
            verifiedSourceUrl = "https://cloud.google.com/startup",
            discoveryDateMs = discoveryTimestampMs,
            contactStatus = PartnerContactStatus.DISCOVERED.name,
            dateContactedMs = null,
            lastResponseReceivedMs = null,
            nextFollowUpDateMs = null,
            isOptedOut = false,
            integrationStatus = PartnerIntegrationStatus.API_NOT_CONFIGURED.name,
            backendConfigRef = "backend://providers/google_veo",
            sponsoredCreditsUsd = 0.0,
            usedCreditsUsd = 0.0,
            quotaSummary = "Pending Google Cloud Startup / Partner approval",
            rateLimitSummary = "Subject to official Vertex AI quotas",
            apiHealthStatus = "UNCONFIGURED",
            notes = "Official Google Cloud for Startups & Vertex AI Veo partner portal. Enter verified representative email only after official confirmation.",
            updatedAt = discoveryTimestampMs
        ),
        PartnerCompanyEntity(
            partnerId = "partner_seedance_bytedance",
            companyName = "Seedance / ByteDance BytePlus",
            category = PartnerCategory.VIDEO_AI.name,
            officialWebsiteUrl = "https://www.byteplus.com",
            officialPartnershipPageUrl = "https://www.byteplus.com/en/partner",
            startupProgramUrl = "https://www.byteplus.com/en/solutions",
            developerProgramUrl = "https://docs.byteplus.com",
            officialSubmissionUrl = "https://www.byteplus.com/en/contact",
            devRelEmail = "",
            businessDevContact = "",
            verifiedSourceUrl = "https://www.byteplus.com/en/partner",
            discoveryDateMs = discoveryTimestampMs,
            contactStatus = PartnerContactStatus.DISCOVERED.name,
            dateContactedMs = null,
            lastResponseReceivedMs = null,
            nextFollowUpDateMs = null,
            isOptedOut = false,
            integrationStatus = PartnerIntegrationStatus.API_NOT_CONFIGURED.name,
            backendConfigRef = "backend://providers/seedance",
            sponsoredCreditsUsd = 0.0,
            usedCreditsUsd = 0.0,
            quotaSummary = "Pending BytePlus / Seedance partner authorization",
            rateLimitSummary = "Subject to official BytePlus ModelArk terms",
            apiHealthStatus = "UNCONFIGURED",
            notes = "Official BytePlus enterprise partner & contact portal for Seedance video models.",
            updatedAt = discoveryTimestampMs
        ),
        PartnerCompanyEntity(
            partnerId = "partner_runway",
            companyName = "Runway",
            category = PartnerCategory.VIDEO_AI.name,
            officialWebsiteUrl = "https://runwayml.com",
            officialPartnershipPageUrl = "https://runwayml.com/enterprise",
            startupProgramUrl = "https://runwayml.com/api",
            developerProgramUrl = "https://docs.dev.runwayml.com",
            officialSubmissionUrl = "https://runwayml.com/contact",
            devRelEmail = "",
            businessDevContact = "",
            verifiedSourceUrl = "https://docs.dev.runwayml.com",
            discoveryDateMs = discoveryTimestampMs,
            contactStatus = PartnerContactStatus.DISCOVERED.name,
            dateContactedMs = null,
            lastResponseReceivedMs = null,
            nextFollowUpDateMs = null,
            isOptedOut = false,
            integrationStatus = PartnerIntegrationStatus.API_NOT_CONFIGURED.name,
            backendConfigRef = "backend://providers/runway",
            sponsoredCreditsUsd = 0.0,
            usedCreditsUsd = 0.0,
            quotaSummary = "Pending Runway API partnership approval",
            rateLimitSummary = "Subject to Runway Developer API tier",
            apiHealthStatus = "UNCONFIGURED",
            notes = "Official Runway API developer documentation and enterprise contact channel.",
            updatedAt = discoveryTimestampMs
        ),
        PartnerCompanyEntity(
            partnerId = "partner_luma_ai",
            companyName = "Luma AI",
            category = PartnerCategory.VIDEO_AI.name,
            officialWebsiteUrl = "https://lumalabs.ai",
            officialPartnershipPageUrl = "https://lumalabs.ai/dream-machine/api",
            startupProgramUrl = "https://lumalabs.ai/dream-machine/api",
            developerProgramUrl = "https://docs.lumalabs.ai",
            officialSubmissionUrl = "https://lumalabs.ai/dream-machine/api",
            devRelEmail = "",
            businessDevContact = "",
            verifiedSourceUrl = "https://docs.lumalabs.ai",
            discoveryDateMs = discoveryTimestampMs,
            contactStatus = PartnerContactStatus.DISCOVERED.name,
            dateContactedMs = null,
            lastResponseReceivedMs = null,
            nextFollowUpDateMs = null,
            isOptedOut = false,
            integrationStatus = PartnerIntegrationStatus.API_NOT_CONFIGURED.name,
            backendConfigRef = "backend://providers/luma_ai",
            sponsoredCreditsUsd = 0.0,
            usedCreditsUsd = 0.0,
            quotaSummary = "Pending Luma Dream Machine API approval",
            rateLimitSummary = "Subject to official Luma API limits",
            apiHealthStatus = "UNCONFIGURED",
            notes = "Official Luma AI Dream Machine API & developer portal.",
            updatedAt = discoveryTimestampMs
        ),

        // VOICE & SPEECH AI
        PartnerCompanyEntity(
            partnerId = "partner_elevenlabs",
            companyName = "ElevenLabs",
            category = PartnerCategory.VOICE_AI.name,
            officialWebsiteUrl = "https://elevenlabs.io",
            officialPartnershipPageUrl = "https://elevenlabs.io/enterprise",
            startupProgramUrl = "https://elevenlabs.io/grants",
            developerProgramUrl = "https://elevenlabs.io/docs",
            officialSubmissionUrl = "https://elevenlabs.io/grants",
            devRelEmail = "",
            businessDevContact = "",
            verifiedSourceUrl = "https://elevenlabs.io/grants",
            discoveryDateMs = discoveryTimestampMs,
            contactStatus = PartnerContactStatus.DISCOVERED.name,
            dateContactedMs = null,
            lastResponseReceivedMs = null,
            nextFollowUpDateMs = null,
            isOptedOut = false,
            integrationStatus = PartnerIntegrationStatus.API_NOT_CONFIGURED.name,
            backendConfigRef = "backend://providers/elevenlabs",
            sponsoredCreditsUsd = 0.0,
            usedCreditsUsd = 0.0,
            quotaSummary = "Pending ElevenLabs Grants / Enterprise approval",
            rateLimitSummary = "Subject to ElevenLabs official character/concurrency quotas",
            apiHealthStatus = "UNCONFIGURED",
            notes = "Official ElevenLabs Grants program for startups and multilingual Hindi/English voice synthesis.",
            updatedAt = discoveryTimestampMs
        ),
        PartnerCompanyEntity(
            partnerId = "partner_google_cloud_tts",
            companyName = "Google Cloud Text-to-Speech",
            category = PartnerCategory.VOICE_AI.name,
            officialWebsiteUrl = "https://cloud.google.com/text-to-speech",
            officialPartnershipPageUrl = "https://cloud.google.com/partners",
            startupProgramUrl = "https://cloud.google.com/startup",
            developerProgramUrl = "https://cloud.google.com/text-to-speech/docs",
            officialSubmissionUrl = "https://cloud.google.com/startup/apply",
            devRelEmail = "",
            businessDevContact = "",
            verifiedSourceUrl = "https://cloud.google.com/text-to-speech/docs",
            discoveryDateMs = discoveryTimestampMs,
            contactStatus = PartnerContactStatus.DISCOVERED.name,
            dateContactedMs = null,
            lastResponseReceivedMs = null,
            nextFollowUpDateMs = null,
            isOptedOut = false,
            integrationStatus = PartnerIntegrationStatus.API_NOT_CONFIGURED.name,
            backendConfigRef = "backend://providers/google_cloud_tts",
            sponsoredCreditsUsd = 0.0,
            usedCreditsUsd = 0.0,
            quotaSummary = "Pending Google Cloud Startup credits",
            rateLimitSummary = "Subject to Google Cloud TTS quotas",
            apiHealthStatus = "UNCONFIGURED",
            notes = "Official Google Cloud TTS supporting Hindi, English, and regional Indian voices.",
            updatedAt = discoveryTimestampMs
        ),

        // MUSIC GENERATION AI
        PartnerCompanyEntity(
            partnerId = "partner_suno",
            companyName = "Suno",
            category = PartnerCategory.MUSIC_AI.name,
            officialWebsiteUrl = "https://suno.com",
            officialPartnershipPageUrl = "https://suno.com/about",
            startupProgramUrl = "https://suno.com/about",
            developerProgramUrl = "https://suno.com",
            officialSubmissionUrl = "https://suno.com/about",
            devRelEmail = "",
            businessDevContact = "",
            verifiedSourceUrl = "https://suno.com/about",
            discoveryDateMs = discoveryTimestampMs,
            contactStatus = PartnerContactStatus.DISCOVERED.name,
            dateContactedMs = null,
            lastResponseReceivedMs = null,
            nextFollowUpDateMs = null,
            isOptedOut = false,
            integrationStatus = PartnerIntegrationStatus.API_NOT_CONFIGURED.name,
            backendConfigRef = "backend://providers/suno",
            sponsoredCreditsUsd = 0.0,
            usedCreditsUsd = 0.0,
            quotaSummary = "No official public API connected; requires direct commercial licensing",
            rateLimitSummary = "Subject to authorized Suno commercial agreement",
            apiHealthStatus = "UNCONFIGURED",
            notes = "Requires direct official commercial licensing agreement; never use unofficial scrapers.",
            updatedAt = discoveryTimestampMs
        ),
        PartnerCompanyEntity(
            partnerId = "partner_udio",
            companyName = "Udio",
            category = PartnerCategory.MUSIC_AI.name,
            officialWebsiteUrl = "https://www.udio.com",
            officialPartnershipPageUrl = "https://www.udio.com/about",
            startupProgramUrl = "https://www.udio.com/about",
            developerProgramUrl = "https://www.udio.com",
            officialSubmissionUrl = "https://www.udio.com/about",
            devRelEmail = "",
            businessDevContact = "",
            verifiedSourceUrl = "https://www.udio.com/about",
            discoveryDateMs = discoveryTimestampMs,
            contactStatus = PartnerContactStatus.DISCOVERED.name,
            dateContactedMs = null,
            lastResponseReceivedMs = null,
            nextFollowUpDateMs = null,
            isOptedOut = false,
            integrationStatus = PartnerIntegrationStatus.API_NOT_CONFIGURED.name,
            backendConfigRef = "backend://providers/udio",
            sponsoredCreditsUsd = 0.0,
            usedCreditsUsd = 0.0,
            quotaSummary = "Requires direct commercial API partnership agreement",
            rateLimitSummary = "Subject to authorized Udio partner terms",
            apiHealthStatus = "UNCONFIGURED",
            notes = "Requires official business development outreach; never use unauthorized endpoints.",
            updatedAt = discoveryTimestampMs
        ),

        // VFX & CLOUD RENDERING
        PartnerCompanyEntity(
            partnerId = "partner_blender_ecosystem",
            companyName = "Blender Ecosystem / Development Fund",
            category = PartnerCategory.VFX_RENDERING.name,
            officialWebsiteUrl = "https://www.blender.org",
            officialPartnershipPageUrl = "https://fund.blender.org",
            startupProgramUrl = "https://www.blender.org/about/license/",
            developerProgramUrl = "https://developer.blender.org",
            officialSubmissionUrl = "https://www.blender.org/about/contact/",
            devRelEmail = "",
            businessDevContact = "",
            verifiedSourceUrl = "https://developer.blender.org",
            discoveryDateMs = discoveryTimestampMs,
            contactStatus = PartnerContactStatus.DISCOVERED.name,
            dateContactedMs = null,
            lastResponseReceivedMs = null,
            nextFollowUpDateMs = null,
            isOptedOut = false,
            integrationStatus = PartnerIntegrationStatus.API_NOT_CONFIGURED.name,
            backendConfigRef = "backend://providers/blender_render_farm",
            sponsoredCreditsUsd = 0.0,
            usedCreditsUsd = 0.0,
            quotaSummary = "Open-source GNU GPL pipeline; requires cloud GPU render worker backend",
            rateLimitSummary = "Governed by cloud GPU worker capacity",
            apiHealthStatus = "UNCONFIGURED",
            notes = "Official Blender open-source 3D/VFX ecosystem; comply strictly with GPL licensing when deploying server-side render workers.",
            updatedAt = discoveryTimestampMs
        ),
        PartnerCompanyEntity(
            partnerId = "partner_cloud_rendering",
            companyName = "Authorized Cloud GPU Rendering Providers",
            category = PartnerCategory.VFX_RENDERING.name,
            officialWebsiteUrl = "https://cloud.google.com/solutions/media-entertainment",
            officialPartnershipPageUrl = "https://cloud.google.com/partners",
            startupProgramUrl = "https://cloud.google.com/startup",
            developerProgramUrl = "https://cloud.google.com/batch/docs",
            officialSubmissionUrl = "https://cloud.google.com/startup/apply",
            devRelEmail = "",
            businessDevContact = "",
            verifiedSourceUrl = "https://cloud.google.com/solutions/media-entertainment",
            discoveryDateMs = discoveryTimestampMs,
            contactStatus = PartnerContactStatus.DISCOVERED.name,
            dateContactedMs = null,
            lastResponseReceivedMs = null,
            nextFollowUpDateMs = null,
            isOptedOut = false,
            integrationStatus = PartnerIntegrationStatus.API_NOT_CONFIGURED.name,
            backendConfigRef = "backend://providers/cloud_gpu_render",
            sponsoredCreditsUsd = 0.0,
            usedCreditsUsd = 0.0,
            quotaSummary = "Pending cloud GPU rendering credits",
            rateLimitSummary = "Subject to cloud batch GPU quotas",
            apiHealthStatus = "UNCONFIGURED",
            notes = "Authorized cloud rendering infrastructure for 4K cinema mastering, compositing, and VFX batch jobs.",
            updatedAt = discoveryTimestampMs
        )
    )
}
