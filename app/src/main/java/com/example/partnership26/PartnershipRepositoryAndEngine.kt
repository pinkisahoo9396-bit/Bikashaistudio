package com.example.partnership26

import android.content.Context
import com.example.data.local.CinemaAppDatabase
import com.example.data.local.PartnerCompanyEntity
import com.example.data.local.PartnershipAgentConfigEntity
import com.example.data.local.PartnershipAgreementEntity
import com.example.data.local.PartnershipAuditLogEntity
import com.example.data.local.PartnershipEmailMessageEntity
import com.example.data.local.PartnershipFollowUpEntity
import com.example.data.local.PartnershipProposalEntity
import com.example.engines.CinematicEngineRegistry
import java.util.Calendar
import java.util.Locale
import java.util.UUID

data class PartnershipActionResult(
    val success: Boolean,
    val message: String,
    val referenceId: String? = null,
    val filePath: String? = null
)

data class ReplyClassificationOutcome(
    val category: IncomingReplyCategory,
    val sentiment: ReplySentiment,
    val recommendedReply: String,
    val negotiationStrategy: String,
    val requiresOwnerApproval: Boolean,
    val autoReplyEligible: Boolean
)

/**
 * PHASE 26–28 Unified Partnership Repository, Autonomous Business Development Agent,
 * Digital Agreement Engine, Negotiation Intelligence & Phase 28 Architecture Auditor.
 */
class PartnershipRepositoryAndEngine(
    private val context: Context,
    private val database: CinemaAppDatabase,
    private val pdfGenerator: PartnershipPdfGenerator = PartnershipPdfGenerator(context),
    private val emailGateway: PartnershipEmailGateway = HttpsPartnershipEmailGateway(),
    private val eSignatureGateway: PartnershipESignatureGateway = HttpsPartnershipESignatureGateway(),
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val partnerDao = database.partnerCompanyDao()
    private val proposalDao = database.partnershipProposalDao()
    private val agreementDao = database.partnershipAgreementDao()
    private val emailDao = database.partnershipEmailMessageDao()
    private val followUpDao = database.partnershipFollowUpDao()
    private val configDao = database.partnershipAgentConfigDao()
    private val auditDao = database.partnershipAuditLogDao()

    // ---- 1. Verified Discovery & Initialization ----

    suspend fun ensureInitialized(): PartnershipAgentConfigEntity {
        val now = clockMs()
        if (partnerDao.getAllPartners().isEmpty()) {
            val seeded = VerifiedPartnerCatalog.seedPartners(now)
            partnerDao.insertPartnersIfAbsent(seeded)
            logAudit(
                partnerId = null,
                actor = "AUTONOMOUS_AGENT",
                actionType = "PARTNER_DISCOVERY_SEEDED",
                summary = "Seeded ${seeded.size} verified AI technology partners across Video, Voice, Music & VFX.",
                details = "All entries use verified public official websites/program URLs with zero invented email addresses.",
                severity = "INFO"
            )
        }
        configDao.getConfig()?.let { return it }

        val defaultConfig = PartnershipAgentConfigEntity(
            operatingMode = PartnershipOperatingMode.MANUAL.name,
            isAgentPaused = false,
            isAllEmailsStopped = false,
            isEmailAccessRevoked = false,
            reviewBeforeSendingEnabled = true,
            authorizedBusinessEmail = "",
            gmailOAuthStatus = "NOT_CONNECTED",
            trustedEmailBackendUrl = "",
            trustedESignatureBackendUrl = "",
            maxEmailsPerDay = 10,
            maxEmailsPerCampaign = 10,
            emailsSentToday = 0,
            lastResetEpochDay = now / 86_400_000L,
            campaignAuthEmailAccount = false,
            campaignAuthRecipientList = false,
            campaignAuthProposalContent = false,
            campaignAuthRevenueTerms = false,
            campaignAuthSendingLimits = false,
            ownerAuthorizedAtMs = null,
            updatedAt = now
        )
        configDao.upsertConfig(defaultConfig)
        return defaultConfig
    }

    suspend fun addVerifiedPartner(
        companyName: String,
        category: PartnerCategory,
        officialWebsiteUrl: String,
        officialPartnershipPageUrl: String,
        submissionUrl: String,
        devRelEmail: String = "",
        businessDevContact: String = "",
        notes: String = ""
    ): PartnershipActionResult {
        val cleanName = companyName.trim()
        if (cleanName.length < 2) {
            return PartnershipActionResult(false, "Company name must be at least 2 characters.")
        }
        val validWebsite = PartnershipSecurityValidator.validateHttpsUrl(officialWebsiteUrl)
            .getOrElse { return PartnershipActionResult(false, "Official website: ${it.message}") }
        val validPartnerPage = PartnershipSecurityValidator.validateHttpsUrl(officialPartnershipPageUrl.ifBlank { validWebsite })
            .getOrElse { return PartnershipActionResult(false, "Partnership page: ${it.message}") }
        val validSubmission = PartnershipSecurityValidator.validateHttpsUrl(submissionUrl.ifBlank { validPartnerPage })
            .getOrElse { return PartnershipActionResult(false, "Submission URL: ${it.message}") }
        val validEmail = PartnershipSecurityValidator.validateEmailAddress(devRelEmail, allowBlank = true)
            .getOrElse { return PartnershipActionResult(false, "Developer relations email: ${it.message}") }

        val now = clockMs()
        val id = "partner_${cleanName.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_")}_${now % 10000}"
        val status = if (validEmail.isNotBlank()) PartnerContactStatus.CONTACT_VERIFIED.name else PartnerContactStatus.DISCOVERED.name
        val entity = PartnerCompanyEntity(
            partnerId = id,
            companyName = cleanName,
            category = category.name,
            officialWebsiteUrl = validWebsite,
            officialPartnershipPageUrl = validPartnerPage,
            startupProgramUrl = validPartnerPage,
            developerProgramUrl = validWebsite,
            officialSubmissionUrl = validSubmission,
            devRelEmail = validEmail,
            businessDevContact = businessDevContact.trim(),
            verifiedSourceUrl = validPartnerPage,
            discoveryDateMs = now,
            contactStatus = status,
            dateContactedMs = null,
            lastResponseReceivedMs = null,
            nextFollowUpDateMs = null,
            isOptedOut = false,
            integrationStatus = PartnerIntegrationStatus.API_NOT_CONFIGURED.name,
            backendConfigRef = "backend://providers/$id",
            sponsoredCreditsUsd = 0.0,
            usedCreditsUsd = 0.0,
            quotaSummary = "Pending official partner onboarding",
            rateLimitSummary = "Subject to official partner API terms",
            apiHealthStatus = "UNCONFIGURED",
            notes = notes.trim(),
            updatedAt = now
        )
        partnerDao.upsertPartner(entity)
        logAudit(id, "OWNER", "PARTNER_ADDED", "Added verified partner $cleanName (${category.displayName}).", "Official source: $validPartnerPage", "INFO")
        return PartnershipActionResult(true, "Added verified partner: $cleanName", referenceId = id)
    }

    suspend fun updatePartnerContacts(
        partnerId: String,
        officialWebsiteUrl: String,
        officialPartnershipPageUrl: String,
        officialSubmissionUrl: String,
        devRelEmail: String,
        businessDevContact: String,
        isOptedOut: Boolean,
        notes: String
    ): PartnershipActionResult {
        val partner = partnerDao.getPartnerById(partnerId)
            ?: return PartnershipActionResult(false, "Partner not found.")
        val validWebsite = PartnershipSecurityValidator.validateHttpsUrl(officialWebsiteUrl)
            .getOrElse { return PartnershipActionResult(false, "Official website: ${it.message}") }
        val validPartnerPage = PartnershipSecurityValidator.validateHttpsUrl(officialPartnershipPageUrl)
            .getOrElse { return PartnershipActionResult(false, "Partnership page: ${it.message}") }
        val validSubmission = PartnershipSecurityValidator.validateHttpsUrl(officialSubmissionUrl)
            .getOrElse { return PartnershipActionResult(false, "Submission URL: ${it.message}") }
        val validEmail = PartnershipSecurityValidator.validateEmailAddress(devRelEmail, allowBlank = true)
            .getOrElse { return PartnershipActionResult(false, "Developer email: ${it.message}") }

        val now = clockMs()
        val nextStatus = when {
            isOptedOut -> PartnerContactStatus.OPTED_OUT.name
            partner.contactStatus == PartnerContactStatus.DISCOVERED.name && validEmail.isNotBlank() ->
                PartnerContactStatus.CONTACT_VERIFIED.name
            else -> partner.contactStatus
        }

        partnerDao.upsertPartner(
            partner.copy(
                officialWebsiteUrl = validWebsite,
                officialPartnershipPageUrl = validPartnerPage,
                officialSubmissionUrl = validSubmission,
                devRelEmail = validEmail,
                businessDevContact = businessDevContact.trim(),
                isOptedOut = isOptedOut,
                contactStatus = nextStatus,
                notes = notes.trim(),
                updatedAt = now
            )
        )

        if (isOptedOut) {
            stopPartnerFollowUps(partnerId, FollowUpStatus.STOPPED_OPT_OUT, "Partner marked opted-out / unsubscribed.")
        }

        logAudit(
            partnerId = partnerId,
            actor = "OWNER",
            actionType = if (isOptedOut) "PARTNER_OPTED_OUT" else "PARTNER_CONTACTS_UPDATED",
            summary = "Updated verified contacts for ${partner.companyName}.",
            details = "Opt-out=$isOptedOut, EmailPresent=${validEmail.isNotBlank()}",
            severity = if (isOptedOut) "WARNING" else "INFO"
        )
        return PartnershipActionResult(true, "Saved verified contact details for ${partner.companyName}.", partnerId)
    }

    // ---- 2. Company-Specific 10% Revenue-Sharing Proposal Generator ----

    suspend fun generateProposalForPartner(
        partnerId: String,
        revenueSharePercent: Double = DEFAULT_PROPOSED_REVENUE_SHARE_PERCENT,
        ownerContactName: String = "BIKASH AI STUDIO Partnership Desk",
        ownerContactEmail: String = "",
        customBenefits: List<String> = VerifiedPartnerCatalog.DEFAULT_REQUESTED_BENEFITS
    ): PartnershipActionResult {
        val partner = partnerDao.getPartnerById(partnerId)
            ?: return PartnershipActionResult(false, "Partner not found.")
        val clampedShare = revenueSharePercent.coerceIn(1.0, 50.0)
        val now = clockMs()
        val existingVersions = proposalDao.getProposalsForPartner(partnerId)
        val nextVersion = (existingVersions.maxOfOrNull { it.versionNumber } ?: 0) + 1
        val category = PartnerCategory.fromStored(partner.category)
        val shareStr = String.format(Locale.US, "%.1f", clampedShare)

        val intro = "BIKASH AI STUDIO is building ADYA SUPREME CINEMA ENGINE, a next-generation Android & cloud AI cinema production platform supporting Hindi, English, and Odia filmmakers across a modular 20-engine story-to-cinema pipeline."
        val vision = "Our vision is to empower independent directors, regional studios, and global creators with a unified, legally compliant workflow from Story Intelligence, Screenplay, Character DNA, Storyboarding, and Multi-Provider AI Video/Voice/Music/VFX generation through final 4K cinema mastering."
        val techReq = when (category) {
            PartnerCategory.VIDEO_AI ->
                "Authorized production API access to ${partner.companyName} video generation models via our secure HTTPS server-side backend proxy (zero client-side keys), supporting scene-by-scene shot generation, character continuity references, async job polling, and commercial output licensing."
            PartnerCategory.VOICE_AI ->
                "Authorized production API access to ${partner.companyName} multilingual speech synthesis for Hindi, English, and Odia cinematic dialogues, emotion pacing, lip-sync timing alignment, and commercial film licensing via our secure backend."
            PartnerCategory.MUSIC_AI ->
                "Authorized commercial API access to ${partner.companyName} original soundtrack and score composition aligned with scene moods, dialogue ducking, and commercial distribution rights."
            PartnerCategory.VFX_RENDERING ->
                "Authorized cloud GPU rendering and VFX pipeline collaboration with ${partner.companyName} for batch compositing, color grading, and 4K cinema mastering."
        }
        val mutualBenefits = "In exchange for sponsored API credits, startup/developer access, and technical collaboration, BIKASH AI STUDIO proposes $shareStr% revenue sharing of mutually agreed eligible net revenue attributable to ${partner.companyName}'s integrated services, co-branded ecosystem showcase across Indian & global creators, and structured production feedback."
        val terms = "PROPOSAL ONLY – NON-BINDING: This $shareStr% revenue-sharing proposal is negotiable and does not become active or binding unless both ${partner.companyName} and BIKASH AI STUDIO negotiate, approve, and execute a separate written Digital Partnership Agreement via authorized signatories."

        val benefitsCsv = customBenefits.joinToString(", ")
        val fullBody = buildString {
            appendLine(DRAFT_NON_BINDING_WATERMARK)
            appendLine()
            appendLine("PROPOSAL TO: ${partner.companyName} (${category.displayName})")
            appendLine("FROM: BIKASH AI STUDIO – ADYA SUPREME CINEMA ENGINE")
            appendLine()
            appendLine("1. Introduction: $intro")
            appendLine("2. Project Vision: $vision")
            appendLine("3. Proposed Revenue Share (PROPOSAL ONLY): $shareStr% negotiable revenue share.")
            appendLine("4. Requested Support: $benefitsCsv.")
            appendLine("5. Technical Integration Requirements: $techReq")
            appendLine("6. Mutual Business Benefits: $mutualBenefits")
            appendLine("7. Negotiation Terms: $terms")
        }

        val proposalId = "prop_${partnerId}_v${nextVersion}_${now % 10000}"
        val proposal = PartnershipProposalEntity(
            proposalId = proposalId,
            partnerId = partnerId,
            companyName = partner.companyName,
            category = partner.category,
            proposalTitle = "${partner.companyName} – $shareStr% Revenue-Share & API Sponsorship Proposal",
            proposedRevenueSharePercent = clampedShare,
            requestedBenefitsCsv = benefitsCsv,
            introductionSection = intro,
            platformVisionSection = vision,
            technicalIntegrationSection = techReq,
            mutualBenefitsSection = mutualBenefits,
            negotiationTermsSection = terms,
            ownerContactName = ownerContactName.trim(),
            ownerContactEmail = ownerContactEmail.trim(),
            fullProposalBody = fullBody,
            status = ProposalStatus.READY_TO_SEND.name,
            pdfFilePath = null,
            versionNumber = nextVersion,
            createdAt = now,
            updatedAt = now
        )
        proposalDao.upsertProposal(proposal)

        if (partner.contactStatus == PartnerContactStatus.DISCOVERED.name ||
            partner.contactStatus == PartnerContactStatus.CONTACT_VERIFIED.name
        ) {
            partnerDao.upsertPartner(partner.copy(contactStatus = PartnerContactStatus.PROPOSAL_READY.name, updatedAt = now))
        }

        logAudit(partnerId, "AUTONOMOUS_AGENT", "PROPOSAL_GENERATED", "Generated v$nextVersion partnership proposal for ${partner.companyName} ($shareStr% proposed share).", "Marked DRAFT/READY_TO_SEND; no partner acceptance implied.", "INFO")
        return PartnershipActionResult(true, "Generated proposal v$nextVersion for ${partner.companyName}.", referenceId = proposalId)
    }

    suspend fun exportProposalPdf(proposalId: String): PartnershipActionResult {
        val proposal = proposalDao.getProposalById(proposalId)
            ?: return PartnershipActionResult(false, "Proposal not found.")
        val result = pdfGenerator.generateProposalPdf(proposal)
        val pdfPath = result.filePath
        if (!result.success || pdfPath == null) {
            return PartnershipActionResult(false, result.errorMessage ?: "Failed to generate proposal PDF.")
        }
        proposalDao.upsertProposal(proposal.copy(pdfFilePath = pdfPath, updatedAt = clockMs()))
        logAudit(proposal.partnerId, "OWNER", "PROPOSAL_PDF_GENERATED", "Generated Proposal PDF for ${proposal.companyName} (${result.pageCount} page(s), ${result.fileSizeBytes} bytes).", pdfPath, "INFO")
        return PartnershipActionResult(true, "Proposal PDF generated (${result.pageCount} page(s), ${result.fileSizeBytes} bytes).", proposalId, pdfPath)
    }

    // ---- 3. Editable Digital Partnership Agreement Builder (Clauses A–K) & Versioning ----

    suspend fun createOrBumpAgreementForPartner(
        partnerId: String,
        proposalId: String? = null,
        revenueSharePercent: Double = DEFAULT_PROPOSED_REVENUE_SHARE_PERCENT,
        studioSignatoryName: String = "",
        studioSignatoryTitle: String = "Founder & Authorized Signatory",
        partnerRepName: String = "",
        partnerRepTitle: String = "Authorized Partner Representative"
    ): PartnershipActionResult {
        val partner = partnerDao.getPartnerById(partnerId)
            ?: return PartnershipActionResult(false, "Partner not found.")
        val clampedShare = revenueSharePercent.coerceIn(1.0, 50.0)
        val now = clockMs()
        val previous = agreementDao.getAgreementsForPartner(partnerId)
        val nextVersion = (previous.maxOfOrNull { it.versionNumber } ?: 0) + 1

        previous.filter { !it.isLegallyBindingVerified && it.status == AgreementStatus.DRAFT_NON_BINDING.name }
            .forEach { old ->
                agreementDao.upsertAgreement(old.copy(status = AgreementStatus.SUPERSEDED.name, updatedAt = now))
            }

        val shareStr = String.format(Locale.US, "%.1f", clampedShare)
        val agreementId = "agr_${partnerId}_v${nextVersion}_${now % 10000}"
        val agreement = PartnershipAgreementEntity(
            agreementId = agreementId,
            partnerId = partnerId,
            companyName = partner.companyName,
            proposalId = proposalId,
            versionNumber = nextVersion,
            revenueSharePercent = clampedShare,
            clauseAParties = "This non-binding draft Digital Partnership Agreement is prepared between BIKASH AI STUDIO (operator of ADYA SUPREME CINEMA ENGINE) and ${partner.companyName} (\"Participating Technology Provider\").",
            clauseBPurpose = "To establish an official AI technology integration of ${partner.companyName}'s authorized APIs into the BIKASH AI STUDIO 20-engine movie production platform.",
            clauseCRevenueSharing = "PROPOSED REVENUE SHARING: BIKASH AI STUDIO proposes $shareStr% of mutually agreed eligible net revenue attributable to ${partner.companyName}'s integrated services, strictly subject to a separately negotiated calculation formula, reporting period, payment schedule, and signed written approval by both parties.",
            clauseDApiAccess = "BIKASH AI STUDIO requests sponsored API credits, free or discounted developer API access, startup partnership support, testing credits, and authorized production API endpoints as mutually agreed in writing.",
            clauseEApiUsage = "All API access must strictly comply with ${partner.companyName}'s official terms of service, rate limits, licensing rules, content safety guidelines, and commercial usage policies.",
            clauseFIntellectualProperty = "Each party retains full and exclusive ownership of its pre-existing intellectual property, AI models, trademarks, software, and proprietary technology. No IP transfer is implied.",
            clauseGDataProtection = "Both parties shall protect confidential business information, customer data, API credentials, and personal data in compliance with applicable data protection laws.",
            clauseHSecurity = "API keys, OAuth tokens, and partner credentials must NEVER be stored or exposed in Android source code, APK files, public repositories, or client-side configuration. All partner API calls must execute through authenticated HTTPS backend services.",
            clauseIPaymentReporting = "Exact revenue calculations, payment schedules, periodic reporting, audit rights, and tax responsibilities shall take effect ONLY after mutual written negotiation and execution of the final Schedule.",
            clauseJTermination = "Either party may terminate under mutually agreed notice periods, cure windows, credential revocation obligations, and post-termination settlement terms.",
            clauseKLegalAcceptance = "$DRAFT_NON_BINDING_WATERMARK. This agreement becomes legally binding ONLY after authorized representatives of both BIKASH AI STUDIO and ${partner.companyName} sign it through a legally verified electronic signature workflow and all legal conditions are satisfied.",
            partnerRepresentativeName = partnerRepName.trim(),
            partnerRepresentativeTitle = partnerRepTitle.trim(),
            studioSignatoryName = studioSignatoryName.trim(),
            studioSignatoryTitle = studioSignatoryTitle.trim(),
            studioSignedAtMs = null,
            partnerSignedAtMs = null,
            eSignatureProviderName = "Not Configured",
            eSignatureEnvelopeId = null,
            eSignatureVerificationHash = null,
            status = AgreementStatus.DRAFT_NON_BINDING.name,
            isLegallyBindingVerified = false,
            draftPdfPath = null,
            signedArchivePdfPath = null,
            negotiationSummary = "Draft v$nextVersion prepared with $shareStr% proposed revenue share. Unsigned and non-binding.",
            createdAt = now,
            updatedAt = now
        )
        agreementDao.upsertAgreement(agreement)
        logAudit(partnerId, "OWNER", "AGREEMENT_DRAFT_CREATED", "Created Draft Agreement v$nextVersion for ${partner.companyName} ($DRAFT_NON_BINDING_WATERMARK).", "Revenue share proposal=$shareStr%; legallyBindingVerified=false.", "INFO")
        return PartnershipActionResult(true, "Created Draft Agreement v$nextVersion (Non-Binding).", referenceId = agreementId)
    }

    suspend fun updateEditableAgreement(
        agreementId: String,
        revenueSharePercent: Double,
        clauseCRevenueSharing: String,
        clauseDApiAccess: String,
        clauseIPaymentReporting: String,
        clauseJTermination: String,
        studioSignatoryName: String,
        partnerRepName: String,
        negotiationSummary: String
    ): PartnershipActionResult {
        val current = agreementDao.getAgreementById(agreementId)
            ?: return PartnershipActionResult(false, "Agreement not found.")
        if (current.isLegallyBindingVerified) {
            return PartnershipActionResult(false, "Verified signed agreements are immutable. Create a new version to amend terms.")
        }
        val now = clockMs()
        agreementDao.upsertAgreement(
            current.copy(
                revenueSharePercent = revenueSharePercent.coerceIn(1.0, 50.0),
                clauseCRevenueSharing = clauseCRevenueSharing.trim().ifBlank { current.clauseCRevenueSharing },
                clauseDApiAccess = clauseDApiAccess.trim().ifBlank { current.clauseDApiAccess },
                clauseIPaymentReporting = clauseIPaymentReporting.trim().ifBlank { current.clauseIPaymentReporting },
                clauseJTermination = clauseJTermination.trim().ifBlank { current.clauseJTermination },
                studioSignatoryName = studioSignatoryName.trim(),
                partnerRepresentativeName = partnerRepName.trim(),
                negotiationSummary = negotiationSummary.trim(),
                isLegallyBindingVerified = false,
                status = AgreementStatus.DRAFT_NON_BINDING.name,
                updatedAt = now
            )
        )
        logAudit(current.partnerId, "OWNER", "AGREEMENT_EDITED", "Updated Draft Agreement v${current.versionNumber} for ${current.companyName}.", "Remains DRAFT – NON-BINDING until verified e-signature completion.", "INFO")
        return PartnershipActionResult(true, "Saved Draft Agreement v${current.versionNumber} (Non-Binding).", agreementId)
    }

    suspend fun exportAgreementPdf(agreementId: String): PartnershipActionResult {
        val agreement = agreementDao.getAgreementById(agreementId)
            ?: return PartnershipActionResult(false, "Agreement not found.")
        val result = pdfGenerator.generateAgreementPdf(agreement, asSignedArchive = agreement.isLegallyBindingVerified)
        if (!result.success || result.filePath == null) {
            return PartnershipActionResult(false, result.errorMessage ?: "Failed to generate agreement PDF.")
        }
        val updated = if (agreement.isLegallyBindingVerified) {
            agreement.copy(signedArchivePdfPath = result.filePath, updatedAt = clockMs())
        } else {
            agreement.copy(draftPdfPath = result.filePath, updatedAt = clockMs())
        }
        val agreementPdfPath = result.filePath ?: ""
        agreementDao.upsertAgreement(updated)
        logAudit(agreement.partnerId, "OWNER", "AGREEMENT_PDF_GENERATED", "Generated Agreement v${agreement.versionNumber} PDF (${result.pageCount} page(s), ${result.fileSizeBytes} bytes).", agreementPdfPath, "INFO")
        return PartnershipActionResult(true, "Agreement PDF generated (${result.pageCount} page(s)).", agreementId, result.filePath)
    }

    suspend fun exportNegotiationSummaryPdf(partnerId: String): PartnershipActionResult {
        val partner = partnerDao.getPartnerById(partnerId)
            ?: return PartnershipActionResult(false, "Partner not found.")
        val result = pdfGenerator.generateNegotiationSummaryPdf(
            partner,
            proposalDao.getProposalsForPartner(partnerId),
            agreementDao.getAgreementsForPartner(partnerId),
            emailDao.getMessagesForPartner(partnerId)
        )
        if (!result.success || result.filePath == null) {
            return PartnershipActionResult(false, result.errorMessage ?: "Failed to generate negotiation summary PDF.")
        }
        return PartnershipActionResult(true, "Negotiation Summary PDF generated (${result.pageCount} page(s)).", partnerId, result.filePath)
    }

    suspend fun submitAgreementForVerifiedESignature(
        agreementId: String,
        ownerExplicitlyAuthorized: Boolean,
        partnerRepresentativeEmail: String
    ): PartnershipActionResult {
        val agreement = agreementDao.getAgreementById(agreementId)
            ?: return PartnershipActionResult(false, "Agreement not found.")
        if (!ownerExplicitlyAuthorized) {
            logAudit(agreement.partnerId, "SYSTEM_SECURITY", "ESIGN_BLOCKED_NO_OWNER_AUTH", "Blocked signature submission for ${agreement.companyName}: explicit owner authorization required.", "Autonomous agents may NEVER sign contracts automatically.", "SECURITY_BLOCK")
            return PartnershipActionResult(false, "Explicit owner authorization is required before initiating any digital signature workflow.")
        }
        if (agreement.studioSignatoryName.isBlank() || agreement.partnerRepresentativeName.isBlank()) {
            return PartnershipActionResult(false, "Enter both BIKASH AI STUDIO authorized signatory and Partner representative names first.")
        }
        val validPartnerEmail = PartnershipSecurityValidator.validateEmailAddress(partnerRepresentativeEmail, allowBlank = false)
            .getOrElse { return PartnershipActionResult(false, "Partner signatory email: ${it.message}") }

        val config = ensureInitialized()
        val pdfPath = agreement.draftPdfPath ?: exportAgreementPdf(agreementId).filePath
            ?: return PartnershipActionResult(false, "Could not generate draft PDF prior to e-signature submission.")

        val now = clockMs()
        val result = eSignatureGateway.submitForVerifiedSignature(
            ESignatureRequestPayload(
                backendBaseUrl = config.trustedESignatureBackendUrl,
                agreementId = agreement.agreementId,
                versionNumber = agreement.versionNumber,
                companyName = agreement.companyName,
                studioSignatoryName = agreement.studioSignatoryName,
                studioSignatoryEmail = config.authorizedBusinessEmail,
                partnerRepresentativeName = agreement.partnerRepresentativeName,
                partnerRepresentativeEmail = validPartnerEmail,
                draftPdfPath = pdfPath
            )
        )

        return when (result) {
            is ESignatureResult.NotConfigured -> {
                agreementDao.upsertAgreement(
                    agreement.copy(
                        status = AgreementStatus.PENDING_VERIFIED_ESIGNATURE.name,
                        isLegallyBindingVerified = false,
                        eSignatureProviderName = "Not Configured",
                        updatedAt = now
                    )
                )
                logAudit(agreement.partnerId, "ESIGN_GATEWAY", "ESIGN_PROVIDER_NOT_CONFIGURED", "E-signature not configured for ${agreement.companyName} v${agreement.versionNumber}.", result.reason, "WARNING")
                PartnershipActionResult(false, result.reason, agreementId)
            }
            is ESignatureResult.Failed -> {
                logAudit(agreement.partnerId, "ESIGN_GATEWAY", "ESIGN_SUBMISSION_FAILED", "E-signature request failed for ${agreement.companyName}.", result.errorMessage, "WARNING")
                PartnershipActionResult(false, result.errorMessage, agreementId)
            }
            is ESignatureResult.EnvelopeCreated -> {
                agreementDao.upsertAgreement(
                    agreement.copy(
                        eSignatureProviderName = result.providerName,
                        eSignatureEnvelopeId = result.envelopeId,
                        eSignatureVerificationHash = result.verificationHash,
                        studioSignedAtMs = now,
                        partnerSignedAtMs = if (result.isCompletedAndLegallyVerified) now else null,
                        isLegallyBindingVerified = result.isCompletedAndLegallyVerified,
                        status = if (result.isCompletedAndLegallyVerified) AgreementStatus.SIGNED_VERIFIED.name else AgreementStatus.PENDING_VERIFIED_ESIGNATURE.name,
                        updatedAt = now
                    )
                )
                if (result.isCompletedAndLegallyVerified) {
                    exportAgreementPdf(agreementId)
                }
                logAudit(
                    agreement.partnerId,
                    "ESIGN_GATEWAY",
                    if (result.isCompletedAndLegallyVerified) "AGREEMENT_SIGNED_VERIFIED" else "ESIGN_ENVELOPE_CREATED",
                    "Verified e-signature envelope ${result.envelopeId} via ${result.providerName}.",
                    "Completed=${result.isCompletedAndLegallyVerified}",
                    "INFO"
                )
                PartnershipActionResult(
                    true,
                    if (result.isCompletedAndLegallyVerified) {
                        "Agreement v${agreement.versionNumber} legally signed & archived (Envelope: ${result.envelopeId})."
                    } else {
                        "E-signature envelope ${result.envelopeId} sent via ${result.providerName}. Awaiting verified partner signature."
                    },
                    result.envelopeId
                )
            }
        }
    }

    // ---- 4. Human Approval Modes, Pre-Campaign 5-Point Authorization & Emergency Controls ----

    suspend fun updateOperatingMode(mode: PartnershipOperatingMode): PartnershipActionResult {
        val cfg = ensureInitialized()
        configDao.upsertConfig(cfg.copy(operatingMode = mode.name, reviewBeforeSendingEnabled = mode == PartnershipOperatingMode.MANUAL, updatedAt = clockMs()))
        logAudit(null, "OWNER", "OPERATING_MODE_CHANGED", "Switched Partnership Agent to ${mode.displayTitle}.", mode.description, "INFO")
        return PartnershipActionResult(true, "Operating mode set to ${mode.displayTitle}.")
    }

    suspend fun setAgentPaused(paused: Boolean): PartnershipActionResult {
        val cfg = ensureInitialized()
        configDao.upsertConfig(cfg.copy(isAgentPaused = paused, updatedAt = clockMs()))
        logAudit(null, "OWNER", if (paused) "AGENT_PAUSED" else "AGENT_RESUMED", if (paused) "Owner PAUSED the Autonomous Partnership Agent." else "Owner RESUMED the Partnership Agent.", "All autonomous email & follow-up dispatches respect pause state immediately.", if (paused) "WARNING" else "INFO")
        return PartnershipActionResult(true, if (paused) "Autonomous Agent PAUSED." else "Partnership Agent RESUMED.")
    }

    suspend fun emergencyStopAllEmails(stopped: Boolean): PartnershipActionResult {
        val cfg = ensureInitialized()
        configDao.upsertConfig(cfg.copy(isAllEmailsStopped = stopped, isAgentPaused = if (stopped) true else cfg.isAgentPaused, updatedAt = clockMs()))
        if (stopped) {
            val pausedList = followUpDao.getAllFollowUps().filter { it.status == FollowUpStatus.SCHEDULED.name }.map {
                it.copy(status = FollowUpStatus.STOPPED_OWNER.name, stopReason = "Owner triggered STOP ALL EMAILS.", updatedAt = clockMs())
            }
            if (pausedList.isNotEmpty()) followUpDao.upsertFollowUps(pausedList)
        }
        logAudit(null, "OWNER", if (stopped) "EMERGENCY_STOP_ALL_EMAILS" else "EMAIL_SENDING_REENABLED", if (stopped) "EMERGENCY STOP: All outgoing partnership emails and follow-ups halted." else "Owner cleared emergency email stop.", "isAllEmailsStopped=$stopped", if (stopped) "SECURITY_BLOCK" else "INFO")
        return PartnershipActionResult(true, if (stopped) "ALL OUTGOING EMAILS STOPPED." else "Emergency email stop cleared.")
    }

    suspend fun revokeEmailAccess(): PartnershipActionResult {
        val cfg = ensureInitialized()
        configDao.upsertConfig(
            cfg.copy(
                isEmailAccessRevoked = true,
                isAllEmailsStopped = true,
                isAgentPaused = true,
                gmailOAuthStatus = "REVOKED",
                trustedEmailBackendUrl = "",
                campaignAuthEmailAccount = false,
                updatedAt = clockMs()
            )
        )
        logAudit(null, "OWNER", "EMAIL_ACCESS_REVOKED", "Owner REVOKED business email & OAuth backend access.", "Cleared backend email endpoint, halted all outgoing emails, and paused agent.", "SECURITY_BLOCK")
        return PartnershipActionResult(true, "Email access REVOKED. OAuth backend disconnected and all outgoing emails halted.")
    }

    suspend fun saveBackendAndCampaignAuthorization(
        authorizedBusinessEmail: String,
        trustedEmailBackendUrl: String,
        trustedESignatureBackendUrl: String,
        maxEmailsPerDay: Int,
        maxEmailsPerCampaign: Int,
        authEmailAccount: Boolean,
        authRecipientList: Boolean,
        authProposalContent: Boolean,
        authRevenueTerms: Boolean,
        authSendingLimits: Boolean
    ): PartnershipActionResult {
        val validBizEmail = PartnershipSecurityValidator.validateEmailAddress(authorizedBusinessEmail, allowBlank = true)
            .getOrElse { return PartnershipActionResult(false, "Business email: ${it.message}") }
        val validEmailBackend = PartnershipSecurityValidator.validateHttpsUrl(trustedEmailBackendUrl, allowBlank = true)
            .getOrElse { return PartnershipActionResult(false, "Email backend URL: ${it.message}") }
        val validESignBackend = PartnershipSecurityValidator.validateHttpsUrl(trustedESignatureBackendUrl, allowBlank = true)
            .getOrElse { return PartnershipActionResult(false, "E-Signature backend URL: ${it.message}") }

        val cfg = ensureInitialized()
        val now = clockMs()
        val allFiveAuthorized = authEmailAccount && authRecipientList && authProposalContent && authRevenueTerms && authSendingLimits
        val oauthStatus = if (validEmailBackend.isNotBlank() && validBizEmail.isNotBlank()) "OAUTH_BACKEND_CONFIGURED" else "NOT_CONNECTED"

        configDao.upsertConfig(
            cfg.copy(
                authorizedBusinessEmail = validBizEmail,
                trustedEmailBackendUrl = validEmailBackend,
                trustedESignatureBackendUrl = validESignBackend,
                gmailOAuthStatus = oauthStatus,
                isEmailAccessRevoked = if (validEmailBackend.isNotBlank()) false else cfg.isEmailAccessRevoked,
                maxEmailsPerDay = maxEmailsPerDay.coerceIn(1, 50),
                maxEmailsPerCampaign = maxEmailsPerCampaign.coerceIn(1, 50),
                campaignAuthEmailAccount = authEmailAccount,
                campaignAuthRecipientList = authRecipientList,
                campaignAuthProposalContent = authProposalContent,
                campaignAuthRevenueTerms = authRevenueTerms,
                campaignAuthSendingLimits = authSendingLimits,
                ownerAuthorizedAtMs = if (allFiveAuthorized) now else null,
                updatedAt = now
            )
        )
        logAudit(null, "OWNER", "CAMPAIGN_CONFIG_UPDATED", "Updated email/e-sign backend & 5-point campaign authorization (All 5 authorized=$allFiveAuthorized).", "OAuthStatus=$oauthStatus", "INFO")
        return PartnershipActionResult(true, "Saved secure backend & campaign authorization settings.")
    }

    fun isPreCampaignFullyAuthorized(config: PartnershipAgentConfigEntity): Boolean =
        config.campaignAuthEmailAccount &&
            config.campaignAuthRecipientList &&
            config.campaignAuthProposalContent &&
            config.campaignAuthRevenueTerms &&
            config.campaignAuthSendingLimits

    // ---- 5. Email Sending Agent ----

    suspend fun draftOrSendProposalEmail(
        partnerId: String,
        proposalId: String?,
        recipientEmail: String,
        subject: String,
        body: String,
        attachPdfPath: String?,
        explicitOwnerConfirmation: Boolean,
        isAutoReply: Boolean = false
    ): PartnershipActionResult {
        val partner = partnerDao.getPartnerById(partnerId)
            ?: return PartnershipActionResult(false, "Partner not found.")
        val config = ensureInitialized()
        val now = clockMs()

        if (partner.isOptedOut || partner.contactStatus == PartnerContactStatus.OPTED_OUT.name) {
            return recordBlockedOutboundEmail(partner, proposalId, config.authorizedBusinessEmail, recipientEmail, subject, body, attachPdfPath, EmailDeliveryStatus.BLOCKED_OPT_OUT, "Blocked: ${partner.companyName} has opted out / unsubscribed from outreach.")
        }
        if (config.isEmailAccessRevoked || config.isAllEmailsStopped || config.isAgentPaused) {
            val reason = when {
                config.isEmailAccessRevoked -> "Blocked: Email access has been REVOKED by the owner."
                config.isAllEmailsStopped -> "Blocked: STOP ALL EMAILS safety switch is active."
                else -> "Blocked: Partnership Agent is currently PAUSED."
            }
            return recordBlockedOutboundEmail(partner, proposalId, config.authorizedBusinessEmail, recipientEmail, subject, body, attachPdfPath, EmailDeliveryStatus.BLOCKED_SAFETY_STOP, reason)
        }
        val validRecipient = PartnershipSecurityValidator.validateEmailAddress(recipientEmail, allowBlank = false)
            .getOrElse { return PartnershipActionResult(false, "Recipient email: ${it.message}") }
        if (PartnershipSecurityValidator.containsExposedSecret(body) || PartnershipSecurityValidator.containsExposedSecret(subject)) {
            return PartnershipActionResult(false, "Security block: Potential API key/secret detected inside email body.")
        }
        if (!isPreCampaignFullyAuthorized(config)) {
            return recordBlockedOutboundEmail(partner, proposalId, config.authorizedBusinessEmail, validRecipient, subject, body, attachPdfPath, EmailDeliveryStatus.PENDING_OWNER_APPROVAL, "Before sending any campaign, owner must authorize all 5 items: Business email account, recipient list, proposal content, revenue-sharing terms, and max sending limits.")
        }
        val mode = PartnershipOperatingMode.fromStored(config.operatingMode)
        if ((mode == PartnershipOperatingMode.MANUAL || config.reviewBeforeSendingEnabled) && !explicitOwnerConfirmation) {
            return recordBlockedOutboundEmail(partner, proposalId, config.authorizedBusinessEmail, validRecipient, subject, body, attachPdfPath, EmailDeliveryStatus.PENDING_OWNER_APPROVAL, "Queued for explicit owner review & approval (${mode.displayTitle}).")
        }
        val todayEpochDay = now / 86_400_000L
        val currentSentToday = if (config.lastResetEpochDay == todayEpochDay) config.emailsSentToday else 0
        if (currentSentToday >= config.maxEmailsPerDay) {
            return recordBlockedOutboundEmail(partner, proposalId, config.authorizedBusinessEmail, validRecipient, subject, body, attachPdfPath, EmailDeliveryStatus.BLOCKED_SAFETY_STOP, "Anti-spam cap reached: $currentSentToday/${config.maxEmailsPerDay} emails sent today.")
        }

        val sendResult = emailGateway.sendEmail(
            OutboundEmailPayload(
                backendBaseUrl = config.trustedEmailBackendUrl,
                fromEmail = config.authorizedBusinessEmail,
                toEmail = validRecipient,
                subject = subject.trim(),
                body = body.trim(),
                attachmentPdfPath = attachPdfPath,
                partnerId = partnerId,
                proposalId = proposalId
            )
        )

        val messageId = "msg_out_${now}_${UUID.randomUUID().toString().take(6)}"
        return when (sendResult) {
            is EmailSendResult.NotConfigured -> {
                emailDao.upsertMessage(
                    PartnershipEmailMessageEntity(
                        messageId, partnerId, partner.companyName, proposalId, "OUTBOUND",
                        config.authorizedBusinessEmail, validRecipient, subject.trim(), body.trim(), attachPdfPath,
                        null, EmailDeliveryStatus.EMAIL_NOT_CONFIGURED.name, null, null, null, null,
                        false, explicitOwnerConfirmation, false, sendResult.reason, now, null
                    )
                )
                logAudit(partnerId, "EMAIL_GATEWAY", "EMAIL_NOT_CONFIGURED", "Email to ${partner.companyName} not sent: Email OAuth backend not configured.", sendResult.reason, "WARNING")
                PartnershipActionResult(false, sendResult.reason, messageId)
            }
            is EmailSendResult.Failed -> {
                emailDao.upsertMessage(
                    PartnershipEmailMessageEntity(
                        messageId, partnerId, partner.companyName, proposalId, "OUTBOUND",
                        config.authorizedBusinessEmail, validRecipient, subject.trim(), body.trim(), attachPdfPath,
                        null, EmailDeliveryStatus.FAILED.name, null, null, null, null,
                        false, explicitOwnerConfirmation, false, sendResult.errorMessage, now, null
                    )
                )
                PartnershipActionResult(false, sendResult.errorMessage, messageId)
            }
            is EmailSendResult.SentConfirmed -> {
                emailDao.upsertMessage(
                    PartnershipEmailMessageEntity(
                        messageId, partnerId, partner.companyName, proposalId, "OUTBOUND",
                        config.authorizedBusinessEmail, validRecipient, subject.trim(), body.trim(), attachPdfPath,
                        sendResult.providerMessageId, EmailDeliveryStatus.SENT_CONFIRMED.name, null, null, null, null,
                        false, explicitOwnerConfirmation, isAutoReply, null, now, sendResult.sentAtMs
                    )
                )
                configDao.upsertConfig(config.copy(emailsSentToday = currentSentToday + 1, lastResetEpochDay = todayEpochDay, updatedAt = now))
                val firstFollowUpMs = addBusinessDays(sendResult.sentAtMs, 5)
                val secondFollowUpMs = addBusinessDays(firstFollowUpMs, 7)
                partnerDao.upsertPartner(partner.copy(contactStatus = PartnerContactStatus.CONTACTED.name, dateContactedMs = sendResult.sentAtMs, nextFollowUpDateMs = firstFollowUpMs, updatedAt = now))
                if (!proposalId.isNullOrBlank()) {
                    proposalDao.getProposalById(proposalId)?.let { prop ->
                        proposalDao.upsertProposal(prop.copy(status = ProposalStatus.SENT.name, updatedAt = now))
                    }
                }
                scheduleDefaultFollowUps(partner, proposalId, firstFollowUpMs, secondFollowUpMs)
                logAudit(partnerId, "EMAIL_GATEWAY", "EMAIL_SENT_CONFIRMED", "Confirmed delivery to ${partner.companyName} (Message-ID: ${sendResult.providerMessageId}).", "Provider=${sendResult.providerName}; scheduled +5 and +7 business-day follow-ups.", "INFO")
                PartnershipActionResult(true, "Email sent & confirmed via ${sendResult.providerName} (ID: ${sendResult.providerMessageId}). Follow-ups scheduled (+5 & +7 business days).", sendResult.providerMessageId)
            }
        }
    }

    private suspend fun recordBlockedOutboundEmail(
        partner: PartnerCompanyEntity,
        proposalId: String?,
        from: String,
        to: String,
        subject: String,
        body: String,
        attachPdfPath: String?,
        status: EmailDeliveryStatus,
        reason: String
    ): PartnershipActionResult {
        val now = clockMs()
        val msgId = "msg_blk_${now}_${UUID.randomUUID().toString().take(6)}"
        emailDao.upsertMessage(
            PartnershipEmailMessageEntity(
                msgId, partner.partnerId, partner.companyName, proposalId, "OUTBOUND",
                from, to, subject.trim(), body.trim(), attachPdfPath, null, status.name,
                null, null, null, null, status == EmailDeliveryStatus.PENDING_OWNER_APPROVAL,
                false, false, reason, now, null
            )
        )
        logAudit(partner.partnerId, "SYSTEM_SECURITY", status.name, "Outbound email to ${partner.companyName}: ${status.displayLabel}.", reason, "SECURITY_BLOCK")
        return PartnershipActionResult(false, reason, msgId)
    }

    // ---- 6. Incoming Reply Classifier (All 8 Categories) & Negotiation Intelligence ----

    fun classifyIncomingReply(companyName: String, subject: String, body: String): ReplyClassificationOutcome {
        val lower = "${subject.lowercase(Locale.ROOT)} ${body.lowercase(Locale.ROOT)}"

        val category = when {
            lower.containsAny("sign", "signed", "countersign", "docusign", "accept the contract", "execute agreement", "final agreement", "binding") ->
                IncomingReplyCategory.CONTRACT_ACCEPTANCE
            lower.containsAny("clause", "redline", "indemnity", "liability", "legal counsel", "amendment", "governing law", "termination clause", "intellectual property", "nda") ->
                IncomingReplyCategory.LEGAL_CHANGES
            lower.containsAny("revenue share", "10%", "percent", "royalty", "commission", "net revenue", "equity", "payment terms", "counteroffer", "payout") ->
                IncomingReplyCategory.REVENUE_NEGOTIATION
            lower.containsAny("pricing", "rate card", "per minute", "per token", "credits", "grant", "discount", "quota", "tier", "enterprise plan", "cost") ->
                IncomingReplyCategory.API_PRICING
            lower.containsAny("meeting", "schedule a call", "calendar", "zoom", "google meet", "intro call", "demo call", "availability") ->
                IncomingReplyCategory.MEETING_REQUEST
            lower.containsAny("api doc", "documentation", "endpoint", "sdk", "webhook", "architecture", "technical spec", "rate limit", "integration") ->
                IncomingReplyCategory.API_DOCS
            lower.containsAny("tell us more", "platform", "how many users", "movie", "cinema engine", "roadmap", "deck", "overview") ->
                IncomingReplyCategory.PLATFORM_INFO
            else ->
                IncomingReplyCategory.GENERAL_INTRO
        }

        val sentiment = when {
            lower.containsAny("unsubscribe", "opt out", "stop emailing", "not interested", "decline", "reject", "no longer", "cannot proceed") ->
                ReplySentiment.NEGATIVE
            lower.containsAny("interested", "excited", "love to", "approved", "happy to", "sounds great", "grant", "let's connect", "welcome") ->
                ReplySentiment.POSITIVE
            lower.containsAny("however", "subject to", "if you", "minimum", "depends", "provided that", "negotiate", "revise") ->
                ReplySentiment.CONDITIONAL
            else ->
                ReplySentiment.NEUTRAL
        }

        val isAutoEligible = category.isAutoReplyPermittedInSupervisedOrAuto &&
            !category.alwaysRequiresOwnerApproval &&
            sentiment != ReplySentiment.NEGATIVE

        return ReplyClassificationOutcome(
            category = category,
            sentiment = sentiment,
            recommendedReply = buildContextAwareReplyDraft(companyName, category, sentiment),
            negotiationStrategy = buildNegotiationIntelligence(companyName, category, sentiment, lower),
            requiresOwnerApproval = !isAutoEligible,
            autoReplyEligible = isAutoEligible
        )
    }

    private fun buildNegotiationIntelligence(companyName: String, category: IncomingReplyCategory, sentiment: ReplySentiment, lowerText: String): String {
        val topics = mutableListOf<String>()
        if (lowerText.containsAny("credit", "grant", "sponsor")) topics += "Sponsored Credits / Startup Grant"
        if (lowerText.containsAny("discount", "pricing", "tier")) topics += "Discounted Startup API Pricing"
        if (lowerText.containsAny("revenue", "10%", "share")) topics += "10% Revenue-Share Negotiation"
        if (lowerText.containsAny("quota", "rate limit")) topics += "Usage Quotas & Rate Limits"
        if (lowerText.containsAny("license", "commercial")) topics += "Commercial Film Licensing"
        val topicLabel = if (topics.isEmpty()) category.displayLabel else topics.joinToString(", ")

        return buildString {
            append("Focus Areas: $topicLabel | Sentiment: ${sentiment.displayLabel}. ")
            when (category) {
                IncomingReplyCategory.CONTRACT_ACCEPTANCE ->
                    append("CRITICAL LEGAL GATE: Never accept or sign automatically. Require explicit owner review and verified e-signature provider execution.")
                IncomingReplyCategory.LEGAL_CHANGES ->
                    append("LEGAL ESCALATION: Route all redlines/clauses to owner & legal counsel. Do NOT approve or counter-propose binding terms autonomously.")
                IncomingReplyCategory.REVENUE_NEGOTIATION ->
                    append("NEGOTIATION ADVISOR: Anchor around 10% eligible net revenue attributable to $companyName's integrated module in exchange for sponsored API credits and commercial usage rights. Owner approval mandatory before replying.")
                IncomingReplyCategory.API_PRICING ->
                    append("PRICING ADVISOR: Request official written rate card & startup grant tier; compare against 10% revenue-share proposal. Never quote unverified pricing.")
                IncomingReplyCategory.MEETING_REQUEST ->
                    append("CALENDAR GATE: Confirm owner availability before sharing meeting slots; prepare 20-engine platform demo brief.")
                IncomingReplyCategory.API_DOCS, IncomingReplyCategory.PLATFORM_INFO, IncomingReplyCategory.GENERAL_INTRO ->
                    append("ROUTINE RESPONSE: Safe to share verified BIKASH AI STUDIO overview (20 modular engines, Hindi/English/Odia workflow, server-side secure API architecture).")
            }
        }
    }

    private fun buildContextAwareReplyDraft(companyName: String, category: IncomingReplyCategory, sentiment: ReplySentiment): String {
        if (sentiment == ReplySentiment.NEGATIVE) {
            return "Thank you for your response. We respect $companyName's decision and have immediately halted all automated follow-ups."
        }
        return when (category) {
            IncomingReplyCategory.GENERAL_INTRO ->
                "Hello $companyName Team,\n\nThank you for connecting with BIKASH AI STUDIO. We are building ADYA SUPREME CINEMA ENGINE, a modular 20-engine Android & cloud AI filmmaking studio supporting Hindi, English, and Odia creators.\n\nBest regards,\nBIKASH AI STUDIO"
            IncomingReplyCategory.PLATFORM_INFO ->
                "Hello $companyName Team,\n\nADYA SUPREME CINEMA ENGINE unifies 20 modular cinema engines with strict server-side API credential security. We have proposed a negotiable 10% revenue-sharing partnership in exchange for sponsored startup/developer API credits.\n\nBest regards,\nBIKASH AI STUDIO"
            IncomingReplyCategory.API_DOCS ->
                "Hello $companyName Team,\n\nAll partner API calls from ADYA SUPREME CINEMA ENGINE execute through our authenticated HTTPS server-side backend (zero client-side keys), respecting official rate limits and licensing terms. We would appreciate your official developer onboarding documentation.\n\nBest regards,\nBIKASH AI STUDIO"
            IncomingReplyCategory.MEETING_REQUEST ->
                "[OWNER CALENDAR APPROVAL REQUIRED]\nHello $companyName Team,\n\nThank you for proposing a meeting. Once our founder confirms calendar availability, we will share convenient time slots.\n\nBest regards,\nBIKASH AI STUDIO"
            IncomingReplyCategory.API_PRICING ->
                "[OWNER REVIEW REQUIRED]\nHello $companyName Team,\n\nThank you for sharing API pricing/grant details. BIKASH AI STUDIO proposes a negotiable 10% revenue share of eligible net revenue in exchange for sponsored startup credits, subject to a mutually signed agreement.\n\nBest regards,\nBIKASH AI STUDIO"
            IncomingReplyCategory.REVENUE_NEGOTIATION ->
                "[OWNER APPROVAL MANDATORY – FINANCIAL TERMS]\nHello $companyName Team,\n\nThank you for your feedback on commercial terms. Our founder will review your revenue-sharing proposal directly and respond formally.\n\nBest regards,\nBIKASH AI STUDIO"
            IncomingReplyCategory.LEGAL_CHANGES ->
                "[OWNER & LEGAL REVIEW MANDATORY – DO NOT AUTO-SEND]\nHello $companyName Legal Team,\n\nWe have escalated all requested agreement revisions to our authorized leadership. No terms are accepted until mutually approved and executed in writing.\n\nBest regards,\nBIKASH AI STUDIO"
            IncomingReplyCategory.CONTRACT_ACCEPTANCE ->
                "[EXPLICIT OWNER AUTHORIZATION & VERIFIED E-SIGNATURE REQUIRED]\nHello $companyName Team,\n\nOur authorized signatory is reviewing the final agreement and will coordinate signing exclusively through a verified electronic signature provider.\n\nBest regards,\nBIKASH AI STUDIO"
        }
    }

    suspend fun processIncomingPartnerReply(
        partnerId: String,
        senderEmail: String,
        subject: String,
        body: String,
        providerMessageId: String? = null
    ): PartnershipActionResult {
        val partner = partnerDao.getPartnerById(partnerId)
            ?: return PartnershipActionResult(false, "Partner not found.")
        val config = ensureInitialized()
        val now = clockMs()
        val classification = classifyIncomingReply(partner.companyName, subject, body)
        val isOptOutRequest = body.lowercase(Locale.ROOT).containsAny("unsubscribe", "opt out", "remove us", "stop emailing", "do not contact")

        val inboundId = "msg_in_${now}_${UUID.randomUUID().toString().take(6)}"
        emailDao.upsertMessage(
            PartnershipEmailMessageEntity(
                inboundId, partnerId, partner.companyName, null, "INBOUND",
                senderEmail.trim(), config.authorizedBusinessEmail, subject.trim(), body.trim(),
                null, providerMessageId, EmailDeliveryStatus.RECEIVED.name,
                classification.category.name, classification.sentiment.name,
                classification.recommendedReply, classification.negotiationStrategy,
                classification.requiresOwnerApproval, false, classification.autoReplyEligible,
                null, now, now
            )
        )

        stopPartnerFollowUps(
            partnerId,
            if (isOptOutRequest) FollowUpStatus.STOPPED_OPT_OUT else FollowUpStatus.STOPPED_REPLIED,
            if (isOptOutRequest) "Partner requested opt-out/unsubscribe." else "Partner replied (${classification.category.displayLabel})."
        )

        val nextContactStatus = when {
            isOptOutRequest -> PartnerContactStatus.OPTED_OUT.name
            classification.sentiment == ReplySentiment.NEGATIVE -> PartnerContactStatus.REJECTED.name
            classification.category in setOf(IncomingReplyCategory.REVENUE_NEGOTIATION, IncomingReplyCategory.LEGAL_CHANGES, IncomingReplyCategory.API_PRICING) ->
                PartnerContactStatus.NEGOTIATING.name
            else -> PartnerContactStatus.RESPONSE_RECEIVED.name
        }
        partnerDao.upsertPartner(partner.copy(contactStatus = nextContactStatus, isOptedOut = partner.isOptedOut || isOptOutRequest, lastResponseReceivedMs = now, nextFollowUpDateMs = null, updatedAt = now))

        logAudit(partnerId, "AUTONOMOUS_AGENT", "INCOMING_REPLY_CLASSIFIED", "Classified reply from ${partner.companyName}: ${classification.category.displayLabel} (${classification.sentiment.displayLabel}).", "AutoReplyEligible=${classification.autoReplyEligible}, RequiresOwnerApproval=${classification.requiresOwnerApproval}", if (classification.requiresOwnerApproval) "APPROVAL_REQUIRED" else "INFO")

        val mode = PartnershipOperatingMode.fromStored(config.operatingMode)
        val canAutoSendRoutine = classification.autoReplyEligible &&
            !isOptOutRequest &&
            !config.isAgentPaused &&
            !config.isAllEmailsStopped &&
            !config.isEmailAccessRevoked &&
            (mode == PartnershipOperatingMode.SUPERVISED || mode == PartnershipOperatingMode.AUTONOMOUS_ROUTINE)

        if (canAutoSendRoutine && isPreCampaignFullyAuthorized(config)) {
            val autoResult = draftOrSendProposalEmail(partnerId, null, senderEmail, "Re: $subject", classification.recommendedReply, null, explicitOwnerConfirmation = true, isAutoReply = true)
            return PartnershipActionResult(true, "Reply classified (${classification.category.displayLabel}). Routine auto-reply status: ${autoResult.message}", inboundId)
        }

        return PartnershipActionResult(
            true,
            if (classification.requiresOwnerApproval) "Reply classified as ${classification.category.displayLabel}. Escalated for mandatory OWNER APPROVAL."
            else "Reply classified as ${classification.category.displayLabel}. Draft reply ready for owner review.",
            inboundId
        )
    }

    suspend fun approveAndSendPendingReply(inboundMessageId: String, editedReplyBody: String): PartnershipActionResult {
        val inbound = emailDao.getMessageById(inboundMessageId)
            ?: return PartnershipActionResult(false, "Incoming message not found.")
        emailDao.upsertMessage(inbound.copy(ownerApproved = true, requiresOwnerApproval = false, aiRecommendedReply = editedReplyBody))
        logAudit(inbound.partnerId, "OWNER", "OWNER_APPROVED_REPLY", "Owner approved response to ${inbound.companyName} (${inbound.replyCategory ?: "GENERAL"}).", "Forwarding to secure email gateway.", "INFO")
        return draftOrSendProposalEmail(
            inbound.partnerId,
            inbound.proposalId,
            inbound.senderAddress,
            if (inbound.subject.startsWith("Re:", ignoreCase = true)) inbound.subject else "Re: ${inbound.subject}",
            editedReplyBody,
            null,
            explicitOwnerConfirmation = true
        )
    }

    suspend fun syncLiveInboxFromBackend(): PartnershipActionResult {
        val config = ensureInitialized()
        if (config.isEmailAccessRevoked) {
            return PartnershipActionResult(false, "Email access is REVOKED. Re-authorize an HTTPS email backend to sync inbox.")
        }
        return when (val synced = emailGateway.syncInbox(config.trustedEmailBackendUrl, config.authorizedBusinessEmail)) {
            is InboxSyncResult.NotConfigured -> PartnershipActionResult(false, synced.reason)
            is InboxSyncResult.Failed -> PartnershipActionResult(false, synced.errorMessage)
            is InboxSyncResult.Synced -> {
                var processed = 0
                val partners = partnerDao.getAllPartners()
                for (remote in synced.messages) {
                    val matched = partners.firstOrNull {
                        it.devRelEmail.equals(remote.fromEmail, ignoreCase = true) ||
                            remote.fromEmail.contains(it.companyName.substringBefore(" ").lowercase(Locale.ROOT), ignoreCase = true)
                    } ?: continue
                    processIncomingPartnerReply(matched.partnerId, remote.fromEmail, remote.subject, remote.body, remote.providerMessageId)
                    processed++
                }
                PartnershipActionResult(true, "Inbox synced from backend: $processed partner reply(ies) processed.")
            }
        }
    }

    // ---- 7. Follow-Up Scheduling (+5 & +7 Business Days) ----

    fun addBusinessDays(startEpochMs: Long, businessDays: Int): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = startEpochMs }
        var remaining = businessDays.coerceAtLeast(0)
        while (remaining > 0) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            if (dow != Calendar.SATURDAY && dow != Calendar.SUNDAY) remaining -= 1
        }
        return cal.timeInMillis
    }

    suspend fun scheduleDefaultFollowUps(partner: PartnerCompanyEntity, proposalId: String?, firstFollowUpMs: Long, secondFollowUpMs: Long) {
        val now = clockMs()
        followUpDao.upsertFollowUps(
            listOf(
                PartnershipFollowUpEntity(
                    "fu_${partner.partnerId}_1_${now % 10000}", partner.partnerId, partner.companyName, proposalId, 1, firstFollowUpMs,
                    FollowUpStatus.SCHEDULED.name,
                    "Follow-Up: BIKASH AI STUDIO × ${partner.companyName} Partnership Proposal",
                    "Hello ${partner.companyName} Team,\n\nFollowing up kindly on our non-binding AI technology partnership proposal for ADYA SUPREME CINEMA ENGINE (10% negotiable revenue share in exchange for startup/developer API credits). Please let us know if you prefer not to receive follow-ups.\n\nBest regards,\nBIKASH AI STUDIO",
                    null, now
                ),
                PartnershipFollowUpEntity(
                    "fu_${partner.partnerId}_2_${now % 10000}", partner.partnerId, partner.companyName, proposalId, 2, secondFollowUpMs,
                    FollowUpStatus.SCHEDULED.name,
                    "Second Follow-Up: BIKASH AI STUDIO × ${partner.companyName} Developer Partnership",
                    "Hello ${partner.companyName} Team,\n\nSharing one final gentle reminder regarding our AI cinema platform partnership inquiry. We will not send further automated reminders after this message.\n\nBest regards,\nBIKASH AI STUDIO",
                    null, now
                )
            )
        )
    }

    suspend fun stopPartnerFollowUps(partnerId: String, status: FollowUpStatus, reason: String) {
        val now = clockMs()
        val toStop = followUpDao.getFollowUpsForPartner(partnerId)
            .filter { it.status == FollowUpStatus.SCHEDULED.name || it.status == FollowUpStatus.PAUSED.name }
            .map { it.copy(status = status.name, stopReason = reason, updatedAt = now) }
        if (toStop.isNotEmpty()) followUpDao.upsertFollowUps(toStop)
    }

    suspend fun executeDueFollowUps(): Int {
        val config = ensureInitialized()
        if (config.isAgentPaused || config.isAllEmailsStopped || config.isEmailAccessRevoked) return 0
        if (PartnershipOperatingMode.fromStored(config.operatingMode) == PartnershipOperatingMode.MANUAL) return 0
        if (!isPreCampaignFullyAuthorized(config)) return 0

        val now = clockMs()
        var sentCount = 0
        for (fu in followUpDao.getDueScheduledFollowUps(now)) {
            val partner = partnerDao.getPartnerById(fu.partnerId) ?: continue
            if (partner.isOptedOut || partner.contactStatus in setOf(
                    PartnerContactStatus.RESPONSE_RECEIVED.name, PartnerContactStatus.NEGOTIATING.name,
                    PartnerContactStatus.APPROVED.name, PartnerContactStatus.REJECTED.name, PartnerContactStatus.OPTED_OUT.name
                )
            ) {
                followUpDao.upsertFollowUp(fu.copy(status = FollowUpStatus.STOPPED_REPLIED.name, stopReason = "Auto-stopped due to partner status: ${partner.contactStatus}", updatedAt = now))
                continue
            }
            if (partner.devRelEmail.isBlank()) {
                followUpDao.upsertFollowUp(fu.copy(status = FollowUpStatus.FAILED_NOT_CONFIGURED.name, stopReason = "No verified partner email configured.", updatedAt = now))
                continue
            }
            val res = draftOrSendProposalEmail(partner.partnerId, fu.proposalId, partner.devRelEmail, fu.subject, fu.body, null, explicitOwnerConfirmation = true)
            val newStatus = if (res.success) FollowUpStatus.SENT_CONFIRMED.name else FollowUpStatus.FAILED_NOT_CONFIGURED.name
            followUpDao.upsertFollowUp(fu.copy(status = newStatus, stopReason = if (res.success) null else res.message, updatedAt = now))
            if (res.success) sentCount++
        }
        return sentCount
    }

    // ---- 8. Admin Control Center & API Partner Integration Manager ----

    suspend fun adminDecideProposal(proposalId: String, approve: Boolean, updatedRevenueSharePercent: Double? = null): PartnershipActionResult {
        val proposal = proposalDao.getProposalById(proposalId) ?: return PartnershipActionResult(false, "Proposal not found.")
        val partner = partnerDao.getPartnerById(proposal.partnerId) ?: return PartnershipActionResult(false, "Partner not found.")
        val now = clockMs()
        val nextShare = (updatedRevenueSharePercent ?: proposal.proposedRevenueSharePercent).coerceIn(1.0, 50.0)
        proposalDao.upsertProposal(proposal.copy(proposedRevenueSharePercent = nextShare, status = if (approve) ProposalStatus.APPROVED.name else ProposalStatus.REJECTED.name, updatedAt = now))
        partnerDao.upsertPartner(partner.copy(contactStatus = if (approve) PartnerContactStatus.APPROVED.name else PartnerContactStatus.REJECTED.name, updatedAt = now))
        if (!approve) stopPartnerFollowUps(partner.partnerId, FollowUpStatus.STOPPED_REJECTED, "Proposal marked REJECTED by Admin.")
        logAudit(partner.partnerId, "OWNER", if (approve) "ADMIN_PROPOSAL_APPROVED" else "ADMIN_PROPOSAL_REJECTED", "Admin ${if (approve) "APPROVED" else "REJECTED"} proposal for ${partner.companyName} (Share: $nextShare%).", if (approve) "Provider remains API_NOT_CONFIGURED until backend credentials are verified." else "Follow-ups stopped.", "INFO")
        return PartnershipActionResult(true, "Proposal for ${partner.companyName} marked ${if (approve) "APPROVED" else "REJECTED"}.", proposalId)
    }

    suspend fun updatePartnerApiIntegration(
        partnerId: String,
        integrationStatus: PartnerIntegrationStatus,
        backendConfigRef: String,
        sponsoredCreditsUsd: Double,
        usedCreditsUsd: Double,
        quotaSummary: String,
        rateLimitSummary: String,
        apiHealthStatus: String
    ): PartnershipActionResult {
        val partner = partnerDao.getPartnerById(partnerId) ?: return PartnershipActionResult(false, "Partner not found.")
        if (PartnershipSecurityValidator.containsExposedSecret(backendConfigRef)) {
            logAudit(partnerId, "SYSTEM_SECURITY", "SECRET_BLOCKED_IN_PARTNER_CONFIG", "Blocked raw API key in partner config reference for ${partner.companyName}.", "Store credentials only in server-side secret storage.", "SECURITY_BLOCK")
            return PartnershipActionResult(false, "Security block: Do not enter raw API keys in Android. Store secrets on the backend and enter only a backend reference ID.")
        }
        if (integrationStatus == PartnerIntegrationStatus.LIVE_VERIFIED && (partner.contactStatus != PartnerContactStatus.APPROVED.name || backendConfigRef.isBlank())) {
            return PartnershipActionResult(false, "Cannot mark LIVE VERIFIED until the partnership is APPROVED and a verified server-side backend configuration reference is linked.")
        }
        val now = clockMs()
        partnerDao.upsertPartner(
            partner.copy(
                integrationStatus = integrationStatus.name,
                backendConfigRef = backendConfigRef.trim(),
                sponsoredCreditsUsd = sponsoredCreditsUsd.coerceAtLeast(0.0),
                usedCreditsUsd = usedCreditsUsd.coerceAtLeast(0.0),
                quotaSummary = quotaSummary.trim(),
                rateLimitSummary = rateLimitSummary.trim(),
                apiHealthStatus = apiHealthStatus.trim().ifBlank { "UNCONFIGURED" },
                updatedAt = now
            )
        )
        logAudit(partnerId, "OWNER", "PARTNER_INTEGRATION_UPDATED", "Updated API integration for ${partner.companyName}: ${integrationStatus.displayLabel}.", "SponsoredCredits=$sponsoredCreditsUsd USD, Health=$apiHealthStatus", "INFO")
        return PartnershipActionResult(true, "Saved API integration state for ${partner.companyName}.", partnerId)
    }

    // ---- 9. Dashboard KPIs & Phase 28 Global Production Architecture 12-Pillar Audit ----

    fun computeDashboardMetrics(
        partners: List<PartnerCompanyEntity>,
        proposals: List<PartnershipProposalEntity>,
        agreements: List<PartnershipAgreementEntity>,
        messages: List<PartnershipEmailMessageEntity>
    ): PartnershipDashboardMetrics = PartnershipDashboardMetrics(
        companiesDiscovered = partners.size,
        verifiedContacts = partners.count { it.devRelEmail.isNotBlank() || it.officialSubmissionUrl.isNotBlank() },
        totalProposals = proposals.size,
        draftAgreements = agreements.count { !it.isLegallyBindingVerified && it.status != AgreementStatus.SUPERSEDED.name },
        proposalsReadyToSend = proposals.count { it.status == ProposalStatus.READY_TO_SEND.name },
        sentProposals = proposals.count { it.status == ProposalStatus.SENT.name },
        companiesContacted = partners.count { it.dateContactedMs != null },
        responsesReceived = messages.count { it.direction == "INBOUND" },
        automaticRepliesSent = messages.count { it.direction == "OUTBOUND" && it.deliveryStatus == EmailDeliveryStatus.SENT_CONFIRMED.name && it.autoReplyEligible },
        ownerApprovalRequired = messages.count { it.requiresOwnerApproval && !it.ownerApproved } + agreements.count { it.status == AgreementStatus.PENDING_OWNER_APPROVAL.name },
        negotiationsInProgress = partners.count { it.contactStatus == PartnerContactStatus.NEGOTIATING.name },
        agreementsPending = agreements.count { it.status in setOf(AgreementStatus.DRAFT_NON_BINDING.name, AgreementStatus.UNDER_REVIEW.name, AgreementStatus.PENDING_VERIFIED_ESIGNATURE.name) },
        agreementsSignedVerified = agreements.count { it.isLegallyBindingVerified && it.status == AgreementStatus.SIGNED_VERIFIED.name },
        approvedPartnerships = partners.count { it.contactStatus == PartnerContactStatus.APPROVED.name },
        rejectedProposals = proposals.count { it.status == ProposalStatus.REJECTED.name },
        sponsoredApiCreditsUsd = partners.sumOf { it.sponsoredCreditsUsd },
        activeProviderIntegrations = partners.count { it.integrationStatus == PartnerIntegrationStatus.LIVE_VERIFIED.name }
    )

    fun buildPhase28ArchitectureReport(
        partners: List<PartnerCompanyEntity>,
        config: PartnershipAgentConfigEntity?
    ): Phase28GlobalArchitectureReport {
        val emailConfigured = !config?.trustedEmailBackendUrl.isNullOrBlank() && config?.gmailOAuthStatus == "OAUTH_BACKEND_CONFIGURED"
        val livePartnerCount = partners.count { it.integrationStatus == PartnerIntegrationStatus.LIVE_VERIFIED.name }

        val pillars = listOf(
            Phase28ArchitecturePillar("A", "Premium Cinema Studio Dashboard", ArchitectureReadinessTier.LOCAL_FUNCTIONAL, "Material 3 Cinematic Dashboard, Adaptive Phone/Tablet Navigation, Project Vault, Engine Telemetry.", "Fully functional locally in Jetpack Compose; supports Hindi, English, and Odia workflows.", false),
            Phase28ArchitecturePillar("B", "20+ Modular Cinema Engines", ArchitectureReadinessTier.LOCAL_FUNCTIONAL, "20 independent Hilt-bound Cinema Engines (${CinematicEngineRegistry::class.simpleName}) covering Story to Rendering.", "Engine contracts, registry, scaling, telemetry, and Room persistence verified locally; cloud steps need partner APIs.", false),
            Phase28ArchitecturePillar("C", "Multi-Provider AI Adapter Architecture", if (livePartnerCount > 0) ArchitectureReadinessTier.CONFIGURED_PENDING_VERIFICATION else ArchitectureReadinessTier.API_NOT_CONFIGURED, "Firebase AI Logic Gemini text gateway + Phase 23 Video (Veo, Seedance, Runway, Luma) & Phase 24 Audio adapters.", "Third-party video/voice/music providers honestly marked API NOT CONFIGURED until live credentials pass verification.", true),
            Phase28ArchitecturePillar("D", "Full Movie Production Orchestrator", ArchitectureReadinessTier.LOCAL_FUNCTIONAL, "Phase 25 20-step DAG Orchestrator, Room v19 state, WorkManager worker, Pause/Resume/Retry, Restart Recovery.", "DAG orchestration, AI Director editing, and cost gates work end-to-end; Steps 10–16 need partner APIs.", true),
            Phase28ArchitecturePillar("E", "Professional Video & Audio Editor", ArchitectureReadinessTier.LOCAL_FUNCTIONAL, "Phase 19 Film Editor, Phase 24 Supreme Audio Studio, Media3 ExoPlayer & Transformer composition pipeline.", "Multi-track timeline editing, auto-save, and Media3 composition run on-device; never fabricates empty MP4 outputs.", false),
            Phase28ArchitecturePillar("F", "Global Partnership Management Center", ArchitectureReadinessTier.LOCAL_FUNCTIONAL, "Verified 10-company directory, 10% Proposal Generator, Clauses A–K Agreement Builder, real PDF exporter, Admin Console.", "Proposal & Draft Agreement PDF generation, versioning, and negotiation tracking work locally; e-signatures need an external provider.", false),
            Phase28ArchitecturePillar("G", "Secure Gmail OAuth & Autonomous Agent", if (emailConfigured) ArchitectureReadinessTier.CONFIGURED_PENDING_VERIFICATION else ArchitectureReadinessTier.API_NOT_CONFIGURED, "HTTPS Gmail OAuth 2.0 backend gateway, 3 Operating Modes, 5-Point Campaign Auth, 8-Category Reply Classifier, +5/+7 Follow-Ups, Stop/Revoke.", if (emailConfigured) "HTTPS email backend URL configured; verify live OAuth delivery before enabling autonomous modes." else "EMAIL NOT CONFIGURED: Requires a deployed HTTPS backend holding Gmail OAuth 2.0 tokens server-side (never in APK).", true),
            Phase28ArchitecturePillar("H", "User Account & Project Management", ArchitectureReadinessTier.LOCAL_FUNCTIONAL, "Firebase Auth Google Sign-In (Credential Manager), Zero-Trust Firestore Rules (19/19 emulator tests), Room v19 persistence.", "Auth flows and Firestore security rules verified against local Firebase Emulators.", false),
            Phase28ArchitecturePillar("I", "Cloud Rendering & Export Architecture", ArchitectureReadinessTier.API_NOT_CONFIGURED, "On-device Media3 MP4 export verifier + Cloud GPU Render Partner integration slots (Blender / Cloud Batch).", "On-device Media3 verification is active; distributed cloud GPU rendering requires an authorized cloud rendering backend.", true),
            Phase28ArchitecturePillar("J", "Cost, Quota & API Usage Management", ArchitectureReadinessTier.LOCAL_FUNCTIONAL, "Phase 25 explicit Cost Approval dialog, Credit Ledger, Partner Sponsored Credit/Quota/Rate-Limit Tracker.", "Zero invented pricing; paid cloud APIs never execute automatically without explicit owner budget approval.", false),
            Phase28ArchitecturePillar("K", "Error Recovery & Background Job System", ArchitectureReadinessTier.LOCAL_FUNCTIONAL, "Jetpack WorkManager (Phase 25 Production Worker + Phase 27 Partnership Follow-Up Worker), restart recovery, immutable audit logs.", "Background tasks run strictly off the Android main thread and survive process restarts cleanly.", false),
            Phase28ArchitecturePillar("L", "Automated Testing & Production Monitoring", ArchitectureReadinessTier.LOCAL_FUNCTIONAL, "500+ Robolectric, Room Migration, WorkManager, Security, Compose Phone/Tablet UI, and Firebase Emulator Rules tests.", "Automated tests verify architecture, persistence, PDF generation, and safety gates; they do NOT prove live third-party credentials work.", false)
        )

        return Phase28GlobalArchitectureReport(
            generatedAtMs = clockMs(),
            supportedLanguages = listOf("Hindi (हिन्दी)", "English", "Odia (ଓଡ଼ିଆ)"),
            totalModularEngines = 20,
            localFunctionalCount = pillars.count { it.readinessTier == ArchitectureReadinessTier.LOCAL_FUNCTIONAL },
            apiNotConfiguredCount = pillars.count { it.readinessTier == ArchitectureReadinessTier.API_NOT_CONFIGURED },
            pillars = pillars
        )
    }

    private suspend fun logAudit(partnerId: String?, actor: String, actionType: String, summary: String, details: String, severity: String) {
        val now = clockMs()
        auditDao.insertLog(PartnershipAuditLogEntity("audit_${now}_${UUID.randomUUID().toString().take(6)}", partnerId, actor, actionType, summary, details, severity, now))
    }

    private fun String.containsAny(vararg needles: String): Boolean = needles.any { this.contains(it, ignoreCase = true) }
}
