package com.example.companyos

import com.example.finance47.Phase47PaymentSecurityGuard

enum class MeetingLanguage(val code: String, val displayName: String) {
    HINDI("hi", "हिंदी (Hindi)"),
    ENGLISH("en", "English"),
    ODIA("or", "ଓଡ଼ିଆ (Odia)")
}

enum class MessageCategory {
    CUSTOMER_SUPPORT,
    PARTNER_INQUIRY,
    LEGAL_OR_CONTRACT,
    FINANCIAL_OR_PAYMENT,
    MEDIA_OR_PRESS,
    SECURITY_ALERT,
    GENERAL_OPS
}

data class MeetingPlan(
    val title: String,
    val language: MeetingLanguage,
    val durationMinutes: Int,
    val participantLabels: List<String>,
    val agendaText: String,
    val liveVideoServiceConnected: Boolean,
    val readinessStatus: CompanyReadinessStatus
)

data class MeetingMinutesResult(
    val allowed: Boolean,
    val statusCode: String,
    val summaryText: String,
    val actionItems: List<String>,
    val followUpEmailDraft: String,
    val blockerReason: String = ""
)

data class CallRequestEvaluation(
    val allowedToAutoDial: Boolean,
    val statusCode: String,
    val readinessStatus: CompanyReadinessStatus,
    val dialerUri: String,
    val summary: String,
    val blockerReason: String = ""
)

data class MessageCategorization(
    val category: MessageCategory,
    val requiresOwnerApproval: Boolean,
    val ownerGate: OwnerReservedDecisionType?,
    val suggestedDepartment: CompanyAiDepartment,
    val suggestedReplyDraft: String
)

enum class AgreementType(val code: String, val displayName: String) {
    FILM_LICENSING("FILM_LICENSING", "Film Licensing Agreement"),
    TALENT_VOICE_RELEASE("TALENT_VOICE_RELEASE", "Talent & Voice Release"),
    OTT_DISTRIBUTION("OTT_DISTRIBUTION", "OTT Distribution Agreement"),
    PARTNERSHIP_NDA("PARTNERSHIP_NDA", "Mutual Non-Disclosure Agreement"),
    VENDOR_SLA("VENDOR_SLA", "Vendor Service Level Agreement")
}

data class AgreementDraft(
    val type: AgreementType,
    val title: String,
    val counterpartyName: String,
    val effectiveDateIso: String,
    val expiryDateIso: String,
    val bodyText: String,
    val legalStatus: String = "DRAFT_NOT_LEGALLY_EXECUTED"
)

data class RiskFinding(
    val clauseKeyword: String,
    val severity: String,
    val explanation: String
)

data class AgreementClauseRiskReport(
    val findings: List<RiskFinding>,
    val highRiskCount: Int,
    val overallRisk: String,
    val recommendation: String
)

data class AgreementDiffReport(
    val addedLines: List<String>,
    val removedLines: List<String>,
    val unchangedCount: Int,
    val summary: String
)

enum class AgreementRenewalState {
    ACTIVE,
    RENEWAL_SOON,
    EXPIRED
}

data class SignatureWorkflowDecision(
    val allowedToExecute: Boolean,
    val statusCode: String,
    val reason: String,
    val ownerGateType: OwnerReservedDecisionType? = null
)

object CommunicationAndAgreementEngine {

    fun buildMeetingAgenda(
        title: String,
        language: MeetingLanguage,
        topics: List<String>,
        durationMinutes: Int,
        participantLabels: List<String>,
        liveVideoServiceConnected: Boolean = false
    ): MeetingPlan {
        val safeTitle = title.trim().ifBlank { "BIKASH AI STUDIO Sync" }
        val safeDuration = durationMinutes.coerceIn(10, 240)
        val cleanTopics = topics.map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty {
            listOf("Operational status review", "Deliverables & timeline", "Next follow-up actions")
        }
        val minutesPerTopic = (safeDuration / cleanTopics.size).coerceAtLeast(5)
        val header = when (language) {
            MeetingLanguage.HINDI -> "मीटिंग एजेंडा — BIKASH AI STUDIO\nविषय: $safeTitle\nअवधि: $safeDuration मिनट"
            MeetingLanguage.ENGLISH -> "Meeting Agenda — BIKASH AI STUDIO\nTitle: $safeTitle\nDuration: $safeDuration mins"
            MeetingLanguage.ODIA -> "ମିଟିଂ ଏଜେଣ୍ଡା — BIKASH AI STUDIO\nବିଷୟ: $safeTitle\nସମୟ: $safeDuration ମିନିଟ୍"
        }
        val privacyNotice = when (language) {
            MeetingLanguage.HINDI -> "गोपनीयता सूचना: रिकॉर्डिंग या ट्रांसक्रिप्शन केवल सभी प्रतिभागियों की स्पष्ट सहमति के बाद ही किया जाएगा।"
            MeetingLanguage.ENGLISH -> "Privacy Notice: Recording or transcription requires explicit consent from all participants."
            MeetingLanguage.ODIA -> "ଗୋପନୀୟତା ସୂଚନା: ସମସ୍ତ ଅଂଶଗ୍ରହଣକାରୀଙ୍କ ସ୍ପଷ୍ଟ ସମ୍ମତି ବିନା ରେକର୍ଡିଂ କିମ୍ବା ଟ୍ରାନ୍ସକ୍ରିପସନ୍ କରାଯିବ ନାହିଁ।"
        }
        val participantsLine = if (participantLabels.isEmpty()) "Participants: TBD" else "Participants: ${participantLabels.joinToString(", ")}"
        val agendaBody = cleanTopics.mapIndexed { idx, topic ->
            "${idx + 1}. $topic (~$minutesPerTopic min)"
        }.joinToString("\n")
        return MeetingPlan(
            title = safeTitle,
            language = language,
            durationMinutes = safeDuration,
            participantLabels = participantLabels,
            agendaText = "$header\n$participantsLine\n\n$agendaBody\n\n$privacyNotice",
            liveVideoServiceConnected = liveVideoServiceConnected,
            readinessStatus = if (liveVideoServiceConnected) {
                CompanyReadinessStatus.OPERATIONAL_LOCAL
            } else {
                CompanyReadinessStatus.BLOCKED_EXTERNAL_INTEGRATION_REQUIRED
            }
        )
    }

    fun summarizeMeetingTranscript(
        title: String,
        language: MeetingLanguage,
        transcript: String,
        recordingConsentObtained: Boolean,
        participantConsentNames: List<String>
    ): MeetingMinutesResult {
        if (!recordingConsentObtained || participantConsentNames.isEmpty()) {
            return MeetingMinutesResult(
                allowed = false,
                statusCode = "BLOCKED_CONSENT_REQUIRED",
                summaryText = "",
                actionItems = emptyList(),
                followUpEmailDraft = "",
                blockerReason = "Recording/transcription blocked: explicit participant consent and consent list are legally required."
            )
        }
        Phase47PaymentSecurityGuard.requireNoBankingCredentials(transcript).onFailure {
            return MeetingMinutesResult(
                allowed = false,
                statusCode = "BLOCKED_SECRET_DETECTED",
                summaryText = "",
                actionItems = emptyList(),
                followUpEmailDraft = "",
                blockerReason = it.message ?: "Blocked credential/OTP leak inside meeting transcript."
            )
        }
        val lines = transcript.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val actionKeywords = listOf("action:", "todo:", "follow up", "follow-up", "will send", "deadline", "कार्य:", "ଏକ୍ସନ୍:")
        val actionItems = lines.filter { line ->
            val lower = line.lowercase()
            actionKeywords.any { lower.contains(it) }
        }.take(10)
        val preview = lines.take(4).joinToString(" | ")
        val summary = when (language) {
            MeetingLanguage.HINDI -> "मीटिंग सारांश ($title) • सहमति: ${participantConsentNames.joinToString(", ")} • मुख्य बिंदु: $preview"
            MeetingLanguage.ENGLISH -> "Meeting Summary ($title) • Consent: ${participantConsentNames.joinToString(", ")} • Highlights: $preview"
            MeetingLanguage.ODIA -> "ମିଟିଂ ସାରାଂଶ ($title) • ସମ୍ମତି: ${participantConsentNames.joinToString(", ")} • ମୁଖ୍ୟ ବିଷୟ: $preview"
        }
        val draftEmail = buildString {
            appendLine("Subject: Follow-up & Minutes — $title")
            appendLine()
            appendLine(summary)
            if (actionItems.isNotEmpty()) {
                appendLine()
                appendLine("Action Items:")
                actionItems.forEach { appendLine("- $it") }
            }
            appendLine()
            appendLine("Prepared as DRAFT by BIKASH AI STUDIO Communication Department (Owner review before sending binding commitments).")
        }
        return MeetingMinutesResult(
            allowed = true,
            statusCode = "MINUTES_READY_LOCAL",
            summaryText = summary,
            actionItems = actionItems,
            followUpEmailDraft = draftEmail
        )
    }

    fun evaluateOutgoingCallRequest(
        recipientName: String,
        phoneNumber: String,
        purpose: String,
        ownerAuthorized: Boolean,
        liveTelephonyConnected: Boolean
    ): CallRequestEvaluation {
        val sanitizedDigits = phoneNumber.filter { it.isDigit() || it == '+' }
        if (sanitizedDigits.length < 7) {
            return CallRequestEvaluation(
                allowedToAutoDial = false,
                statusCode = "INVALID_PHONE_NUMBER",
                readinessStatus = CompanyReadinessStatus.OPERATIONAL_LOCAL,
                dialerUri = "",
                summary = "Cannot prepare call: valid phone number is required.",
                blockerReason = "Phone number has fewer than 7 digits."
            )
        }
        val dialerUri = "tel:$sanitizedDigits"
        val policy = OwnerAuthorityPolicyClassifier.classify(purpose)
        if (policy.hardBlock != null || (policy.ownerGate != null && !ownerAuthorized)) {
            return CallRequestEvaluation(
                allowedToAutoDial = false,
                statusCode = if (policy.hardBlock != null) "BLOCKED_POLICY" else "OWNER_APPROVAL_REQUIRED",
                readinessStatus = CompanyReadinessStatus.GATED_OWNER_APPROVAL,
                dialerUri = dialerUri,
                summary = "Call to $recipientName requires Owner authorization before proceeding.",
                blockerReason = policy.matchedReason
            )
        }
        return if (!liveTelephonyConnected) {
            CallRequestEvaluation(
                allowedToAutoDial = false,
                statusCode = "BLOCKED_TELEPHONY_NOT_CONFIGURED",
                readinessStatus = CompanyReadinessStatus.BLOCKED_EXTERNAL_INTEGRATION_REQUIRED,
                dialerUri = dialerUri,
                summary = "Dialer handoff URI ready ($dialerUri) for manual zero-cost call. Autonomous AI voice calling is NOT active.",
                blockerReason = "Live Telephony/VoIP & Voice AI provider (e.g. Twilio/Exotel/SIP + WebRTC) is not configured under ZERO_COST_CAP = INR 0.00."
            )
        } else {
            CallRequestEvaluation(
                allowedToAutoDial = ownerAuthorized,
                statusCode = if (ownerAuthorized) "AUTHORIZED_TELEPHONY_READY" else "OWNER_APPROVAL_REQUIRED",
                readinessStatus = if (ownerAuthorized) CompanyReadinessStatus.OPERATIONAL_LOCAL else CompanyReadinessStatus.GATED_OWNER_APPROVAL,
                dialerUri = dialerUri,
                summary = "Call request evaluated for $recipientName ($dialerUri)."
            )
        }
    }

    fun categorizeBusinessMessage(sender: String, subject: String, body: String): MessageCategorization {
        val combined = "$sender $subject $body".lowercase()
        val policy = OwnerAuthorityPolicyClassifier.classify("$subject $body")
        val category = when {
            listOf("fraud", "breach", "hack", "unauthorized", "otp", "phishing").any { combined.contains(it) } -> MessageCategory.SECURITY_ALERT
            listOf("contract", "agreement", "nda", "license", "copyright", "legal", "notice").any { combined.contains(it) } -> MessageCategory.LEGAL_OR_CONTRACT
            listOf("invoice", "payment", "refund", "payout", "bank", "gst", "tax", "loan").any { combined.contains(it) } -> MessageCategory.FINANCIAL_OR_PAYMENT
            listOf("partner", "distribution", "sponsor", "collaboration", "ott deal").any { combined.contains(it) } -> MessageCategory.PARTNER_INQUIRY
            listOf("press", "interview", "media", "journalist", "trailer").any { combined.contains(it) } -> MessageCategory.MEDIA_OR_PRESS
            listOf("help", "issue", "bug", "support", "cannot play", "error", "subscription").any { combined.contains(it) } -> MessageCategory.CUSTOMER_SUPPORT
            else -> MessageCategory.GENERAL_OPS
        }
        val dept = when (category) {
            MessageCategory.SECURITY_ALERT -> CompanyAiDepartment.SECURITY_MANAGER
            MessageCategory.LEGAL_OR_CONTRACT -> CompanyAiDepartment.LEGAL_ASSISTANT
            MessageCategory.FINANCIAL_OR_PAYMENT -> CompanyAiDepartment.FINANCE_MANAGER
            MessageCategory.PARTNER_INQUIRY -> CompanyAiDepartment.SUPREME_AI_CEO
            MessageCategory.MEDIA_OR_PRESS -> CompanyAiDepartment.MARKETING_DIRECTOR
            MessageCategory.CUSTOMER_SUPPORT -> CompanyAiDepartment.CUSTOMER_SUPPORT
            MessageCategory.GENERAL_OPS -> CompanyAiDepartment.AI_COMPANY_MANAGER
        }
        val draft = when {
            policy.hardBlock != null -> "BLOCKED: Policy violation detected (${policy.hardBlock.code}). Do not reply with sensitive information."
            policy.ownerGate != null -> "HOLD FOR OWNER APPROVAL (${policy.ownerGate.code}): Acknowledging receipt only. Final response requires Owner Bikash Kumar Naik."
            category == MessageCategory.CUSTOMER_SUPPORT -> "Thank you for contacting BIKASH AI STUDIO Support. We are reviewing your message regarding '$subject' and will respond shortly."
            else -> "Thank you for reaching out to BIKASH AI STUDIO regarding '$subject'. Our ${dept.titleEn} desk has logged your inquiry."
        }
        return MessageCategorization(
            category = category,
            requiresOwnerApproval = policy.ownerGate != null || policy.hardBlock != null,
            ownerGate = policy.ownerGate,
            suggestedDepartment = dept,
            suggestedReplyDraft = draft
        )
    }

    fun draftAgreement(
        type: AgreementType,
        counterpartyName: String,
        effectiveDateIso: String,
        expiryDateIso: String,
        territory: String,
        feeOrRevShareNote: String
    ): AgreementDraft {
        val cleanParty = counterpartyName.trim().ifBlank { "COUNTERPARTY_TBD" }
        val title = "${type.displayName} — $cleanParty"
        val body = buildString {
            appendLine("=== DRAFT — NOT LEGALLY EXECUTED — REQUIRES OWNER & LEGAL REVIEW ===")
            appendLine("Agreement: $title")
            appendLine("Studio Entity: BIKASH AI STUDIO (Owner: Bikash Kumar Naik)")
            appendLine("Counterparty: $cleanParty")
            appendLine("Effective Date: $effectiveDateIso | Expiry Date: $expiryDateIso")
            appendLine("Territory: $territory")
            appendLine("Commercial Terms: $feeOrRevShareNote")
            appendLine()
            appendLine("1. Scope: Defines rights and obligations strictly for ${type.displayName}.")
            appendLine("2. Confidentiality: Both parties protect non-public creative, technical, and financial materials.")
            appendLine("3. Compliance: Content must remain lawful, consensual, and properly licensed.")
            appendLine("4. Termination & Renewal: Written notice 30 days prior to expiry; no silent automatic renewal.")
            appendLine("5. Execution Requirement: Valid ONLY after authorized digital signature via a configured e-Signature provider and explicit Owner approval.")
        }
        return AgreementDraft(
            type = type,
            title = title,
            counterpartyName = cleanParty,
            effectiveDateIso = effectiveDateIso,
            expiryDateIso = expiryDateIso,
            bodyText = body
        )
    }

    fun analyzeAgreementRisks(agreementText: String): AgreementClauseRiskReport {
        val lower = agreementText.lowercase()
        val checks = listOf(
            Triple("auto-renew", "MEDIUM", "Automatic renewal clause detected; verify advance opt-out notice window."),
            Triple("perpetual", "HIGH", "Perpetual rights grant detected; confirm territory and compensation before Owner review."),
            Triple("unlimited liability", "HIGH", "Unlimited liability exposes the Studio to uncapped financial risk."),
            Triple("exclusive", "MEDIUM", "Exclusivity may restrict other OTT/distribution opportunities."),
            Triple("indemnif", "MEDIUM", "Indemnity obligations require legal counsel review."),
            Triple("assign copyright", "HIGH", "Copyright assignment transfers IP ownership — triggers Owner Approval Gate #4."),
            Triple("non-refundable", "MEDIUM", "Non-refundable commitment increases financial downside."),
            Triple("unilateral termination", "MEDIUM", "Counterparty may terminate without mutual protection.")
        )
        val findings = checks.mapNotNull { (kw, sev, msg) ->
            if (lower.contains(kw)) RiskFinding(kw, sev, msg) else null
        }
        val highCount = findings.count { it.severity == "HIGH" }
        val overall = when {
            highCount > 0 -> "HIGH"
            findings.isNotEmpty() -> "MEDIUM"
            else -> "LOW"
        }
        val rec = if (highCount > 0) {
            "Do NOT sign. Escalate high-risk clauses to Owner Bikash Kumar Naik and qualified legal counsel."
        } else {
            "Standard review complete. Valid Owner approval + authorized e-Signature provider still required before execution."
        }
        return AgreementClauseRiskReport(findings, highCount, overall, rec)
    }

    fun compareAgreementVersions(baseText: String, revisedText: String): AgreementDiffReport {
        val baseLines = baseText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val revLines = revisedText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val baseSet = baseLines.toSet()
        val revSet = revLines.toSet()
        val added = revLines.filter { it !in baseSet }
        val removed = baseLines.filter { it !in revSet }
        val unchanged = revLines.count { it in baseSet }
        return AgreementDiffReport(
            addedLines = added,
            removedLines = removed,
            unchangedCount = unchanged,
            summary = "Added: ${added.size} | Removed: ${removed.size} | Unchanged: $unchanged"
        )
    }

    fun evaluateRenewalStatus(
        expiryEpochMs: Long,
        nowEpochMs: Long,
        noticeWindowDays: Int = 30
    ): AgreementRenewalState {
        val windowMs = noticeWindowDays.coerceAtLeast(1).toLong() * 86_400_000L
        return when {
            nowEpochMs > expiryEpochMs -> AgreementRenewalState.EXPIRED
            expiryEpochMs - nowEpochMs <= windowMs -> AgreementRenewalState.RENEWAL_SOON
            else -> AgreementRenewalState.ACTIVE
        }
    }

    fun evaluateSignatureExecutionRequest(
        requestedSignerName: String,
        isOwnerActor: Boolean,
        ownerExplicitApproval: Boolean,
        eSignatureProviderConfigured: Boolean,
        impersonationOrForgeryAttempt: Boolean = false
    ): SignatureWorkflowDecision {
        if (impersonationOrForgeryAttempt) {
            return SignatureWorkflowDecision(
                allowedToExecute = false,
                statusCode = "BLOCKED_FORGERY_PROHIBITED",
                reason = HardBlockReason.SIGNATURE_FORGERY_PROHIBITED.messageEn
            )
        }
        if (!isOwnerActor && requestedSignerName.contains("bikash", ignoreCase = true)) {
            return SignatureWorkflowDecision(
                allowedToExecute = false,
                statusCode = "BLOCKED_IMPERSONATION_PROHIBITED",
                reason = "AI or non-Owner actors cannot impersonate or sign as Owner Bikash Kumar Naik."
            )
        }
        if (!ownerExplicitApproval) {
            return SignatureWorkflowDecision(
                allowedToExecute = false,
                statusCode = "OWNER_APPROVAL_REQUIRED",
                reason = "Legally binding agreement execution requires explicit approval from Owner Bikash Kumar Naik.",
                ownerGateType = OwnerReservedDecisionType.BINDING_CONTRACT_SIGNATURE
            )
        }
        if (!eSignatureProviderConfigured) {
            return SignatureWorkflowDecision(
                allowedToExecute = false,
                statusCode = "BLOCKED_ESIGN_PROVIDER_NOT_CONFIGURED",
                reason = "No authorized e-Signature provider (e.g. DocuSign / Adobe Sign / Aadhaar eSign) is connected. Typed names or PDFs are NOT legally valid signatures."
            )
        }
        return SignatureWorkflowDecision(
            allowedToExecute = true,
            statusCode = "AUTHORIZED_READY_FOR_ESIGN",
            reason = "Owner approval verified and e-Signature provider configured. Proceed via provider signing envelope."
        )
    }
}
