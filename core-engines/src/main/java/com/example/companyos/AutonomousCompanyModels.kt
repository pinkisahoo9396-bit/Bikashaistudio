package com.example.companyos

import com.example.finance47.Phase47PaymentSecurityGuard

/**
 * Exact 14 AI Departments of BIKASH AI STUDIO – Autonomous AI Company.
 */
enum class CompanyAiDepartment(
    val code: String,
    val titleEn: String,
    val titleHi: String,
    val primaryDomain: CompanyBusinessDomain,
    val existingPackages: String
) {
    SUPREME_AI_CEO("SUPREME_AI_CEO", "Supreme AI CEO", "सुप्रीम AI CEO", CompanyBusinessDomain.AUTONOMOUS_BUSINESS_MANAGEMENT, "supremeceo42, ceo33, ceo79"),
    AI_COMPANY_MANAGER("AI_COMPANY_MANAGER", "AI Company Manager", "AI कंपनी मैनेजर", CompanyBusinessDomain.AUTONOMOUS_BUSINESS_MANAGEMENT, "brain48, operations34, tier3"),
    AI_FILM_DIRECTOR("AI_FILM_DIRECTOR", "AI Film Director", "AI फिल्म डायरेक्टर", CompanyBusinessDomain.FILM_INDUSTRY, "director, moviehouse23, orchestrator25"),
    AI_STORY_DEPARTMENT("AI_STORY_DEPARTMENT", "AI Story Department", "AI स्टोरी विभाग", CompanyBusinessDomain.FILM_INDUSTRY, "intelligence2, character14, drama80"),
    AI_PRODUCTION_DEPARTMENT("AI_PRODUCTION_DEPARTMENT", "AI Production Department", "AI प्रोडक्शन विभाग", CompanyBusinessDomain.FILM_INDUSTRY, "production13, video23, vfx18"),
    AI_MUSIC_DIRECTOR("AI_MUSIC_DIRECTOR", "AI Music Director", "AI म्यूजिक डायरेक्टर", CompanyBusinessDomain.MUSIC_INDUSTRY, "songs78, music17, voice16, aiaudio24"),
    AI_EDITOR("AI_EDITOR", "AI Editor", "AI एडिटर", CompanyBusinessDomain.FILM_INDUSTRY, "editor19, captions77, media/nextgen"),
    OTT_MANAGER("OTT_MANAGER", "OTT Manager", "OTT मैनेजर", CompanyBusinessDomain.FILM_INDUSTRY, "ott40, premiere49, missutoox75"),
    MARKETING_DIRECTOR("MARKETING_DIRECTOR", "Marketing Director", "मार्केटिंग डायरेक्टर", CompanyBusinessDomain.AUTONOMOUS_MARKETING, "marketing29, globalstudio"),
    FINANCE_MANAGER("FINANCE_MANAGER", "Finance Manager", "फाइनेंस मैनेजर", CompanyBusinessDomain.AUTONOMOUS_TREASURY, "finance47 (Module 68 90/10), gpucost45"),
    HR_MANAGER("HR_MANAGER", "HR Manager", "HR मैनेजर", CompanyBusinessDomain.AUTONOMOUS_BUSINESS_MANAGEMENT, "companyos"),
    LEGAL_ASSISTANT("LEGAL_ASSISTANT", "Legal Assistant", "लीगल असिस्टेंट", CompanyBusinessDomain.DIGITAL_AGREEMENTS, "partnership26, mayavisupreme, companyos"),
    CUSTOMER_SUPPORT("CUSTOMER_SUPPORT", "Customer Support", "कस्टमर सपोर्ट", CompanyBusinessDomain.BUSINESS_COMMUNICATION, "companyos, AuthorizedGmailService"),
    SECURITY_MANAGER("SECURITY_MANAGER", "Security Manager", "सिक्योरिटी मैनेजर", CompanyBusinessDomain.AUTONOMOUS_BUSINESS_MANAGEMENT, "operations34, qa57, finance47 guard")
}

/**
 * Exact 8 Core Operating Departments of BIKASH AI STUDIO.
 */
enum class CompanyBusinessDomain(
    val number: Int,
    val code: String,
    val titleEn: String,
    val titleHi: String
) {
    FILM_INDUSTRY(1, "FILM_INDUSTRY", "Film Industry", "फिल्म उद्योग"),
    MUSIC_INDUSTRY(2, "MUSIC_INDUSTRY", "Music Industry", "संगीत उद्योग"),
    BUSINESS_COMMUNICATION(3, "BUSINESS_COMMUNICATION", "Business Communication", "बिजनेस कम्युनिकेशन"),
    EMAIL_AND_MESSAGING(4, "EMAIL_AND_MESSAGING", "Email & Messaging", "ईमेल और मैसेजिंग"),
    DIGITAL_AGREEMENTS(5, "DIGITAL_AGREEMENTS", "Digital Agreements", "डिजिटल समझौते"),
    AUTONOMOUS_BUSINESS_MANAGEMENT(6, "AUTONOMOUS_BUSINESS_MANAGEMENT", "Autonomous Business Management", "व्यवसाय प्रबंधन"),
    AUTONOMOUS_TREASURY(7, "AUTONOMOUS_TREASURY", "Autonomous Treasury (90/10)", "ऑटोनोमस ट्रेज़री (90/10)"),
    AUTONOMOUS_MARKETING(8, "AUTONOMOUS_MARKETING", "Autonomous Marketing", "ऑटोनोमस मार्केटिंग")
}

/**
 * Exact 7 Mandatory Owner Approval Gates where AI must stop and ask Owner Bikash Kumar Naik.
 */
enum class OwnerReservedDecisionType(
    val gateNumber: Int,
    val code: String,
    val titleEn: String,
    val titleHi: String
) {
    BANK_TRANSFER_OR_PAYMENT(1, "BANK_TRANSFER_OR_PAYMENT", "Bank Transfer / Payout", "बैंक से पैसा भेजना"),
    LOAN_OR_FINANCIAL_COMMITMENT(2, "LOAN_OR_FINANCIAL_COMMITMENT", "Loan / Financial Agreement", "लोन या वित्तीय समझौता"),
    BINDING_CONTRACT_SIGNATURE(3, "BINDING_CONTRACT_SIGNATURE", "Binding Contract Signature", "कानूनी Contract पर हस्ताक्षर"),
    CRITICAL_RIGHTS_OR_OWNERSHIP_TRANSFER(4, "CRITICAL_RIGHTS_OR_OWNERSHIP_TRANSFER", "Critical Rights / Ownership Transfer", "कंपनी के अधिकार हस्तांतरित करना"),
    MAJOR_FINANCIAL_EXPENSE(5, "MAJOR_FINANCIAL_EXPENSE", "Major Financial Expense", "बड़े वित्तीय खर्च"),
    SENSITIVE_PRIVATE_DATA_DISCLOSURE(6, "SENSITIVE_PRIVATE_DATA_DISCLOSURE", "Sensitive Data Disclosure", "संवेदनशील निजी जानकारी साझा करना"),
    HIGH_IMPACT_PUBLIC_OR_LEGAL_ACTION(7, "HIGH_IMPACT_PUBLIC_OR_LEGAL_ACTION", "High-Impact Public / Legal Action", "महत्वपूर्ण सार्वजनिक या कानूनी घोषणा")
}

enum class CompanyReadinessStatus(val label: String) {
    OPERATIONAL_LOCAL("OPERATIONAL_LOCAL"),
    OPERATIONAL_OAUTH_READY("OPERATIONAL_OAUTH_READY"),
    GATED_OWNER_APPROVAL("GATED_OWNER_APPROVAL"),
    BLOCKED_EXTERNAL_INTEGRATION_REQUIRED("BLOCKED_EXTERNAL_INTEGRATION_REQUIRED"),
    BLOCKED_OWNER_SETUP_REQUIRED("BLOCKED_OWNER_SETUP_REQUIRED")
}

enum class AgentLoopPhase(val order: Int) {
    PLAN(1),
    ASSIGN(2),
    EXECUTE(3),
    VERIFY(4),
    REPAIR(5),
    REPORT(6)
}

enum class HardBlockReason(val code: String, val messageEn: String) {
    SIGNATURE_FORGERY_PROHIBITED("SIGNATURE_FORGERY_PROHIBITED", "BLOCKED: Forging signatures or impersonating the Owner is strictly prohibited."),
    UNCONSENTED_RECORDING_PROHIBITED("UNCONSENTED_RECORDING_PROHIBITED", "BLOCKED: Call/meeting recording or transcription requires explicit participant consent."),
    CREDENTIAL_OR_OTP_EXPOSURE("CREDENTIAL_OR_OTP_EXPOSURE", "BLOCKED: Banking passwords, OTPs, PINs, CVVs, or raw secrets are strictly forbidden."),
    ZERO_COST_CAP_EXCEEDED("ZERO_COST_CAP_EXCEEDED", "BLOCKED: ZERO_COST_CAP = INR 0.00. Paid action cannot proceed without settled revenue and Owner approval.")
}

data class PolicyClassification(
    val hardBlock: HardBlockReason? = null,
    val ownerGate: OwnerReservedDecisionType? = null,
    val matchedReason: String = ""
)

object OwnerAuthorityPolicyClassifier {

    private val FORGERY_TERMS = listOf(
        "forge signature", "fake signature", "impersonate owner", "pretend to be owner",
        "copy owner signature", "sign without owner", "bypass signature"
    )
    private val RECORDING_WITHOUT_CONSENT_TERMS = listOf(
        "secretly record", "hidden recording", "record without consent", "no consent transcript",
        "wiretap", "bypass consent"
    )
    private val BANK_TRANSFER_TERMS = listOf(
        "bank transfer", "wire transfer", "send money", "upi transfer", "neft", "rtgs", "imps", "withdraw funds", "owner payout"
    )
    private val LOAN_TERMS = listOf(
        "loan", "debt", "borrow money", "credit line", "mortgage", "overdraft", "promissory note"
    )
    private val BINDING_SIGN_TERMS = listOf(
        "sign contract", "execute agreement", "legally binding", "final signature", "e-sign now", "esign now"
    )
    private val RIGHTS_TRANSFER_TERMS = listOf(
        "transfer ownership", "transfer ip", "sell equity", "sell shares", "assign copyright",
        "change account owner", "transfer domain", "grant exclusive perpetual rights"
    )
    private val MAJOR_EXPENSE_TERMS = listOf(
        "buy gpu cluster", "paid subscription", "upgrade billing", "enable billing",
        "purchase server", "annual enterprise plan", "large expense"
    )
    private val SENSITIVE_DATA_TERMS = listOf(
        "share aadhaar", "share pan", "export private keys", "send bank statement",
        "disclose personal data", "leak credentials", "share customer database"
    )
    private val PUBLIC_LEGAL_TERMS = listOf(
        "press release", "public announcement", "legal notice", "lawsuit", "court filing",
        "regulatory filing", "publish publicly", "government submission"
    )

    fun classify(
        requestText: String,
        explicitFlags: Set<String> = emptySet(),
        estimatedCostInr: Double = 0.0,
        zeroCostCapActive: Boolean = true
    ): PolicyClassification {
        val text = "${requestText.trim()} ${explicitFlags.joinToString(" ")}".lowercase()

        if (Phase47PaymentSecurityGuard.containsProhibitedBankingOrPaymentSecret(requestText)) {
            return PolicyClassification(
                hardBlock = HardBlockReason.CREDENTIAL_OR_OTP_EXPOSURE,
                matchedReason = HardBlockReason.CREDENTIAL_OR_OTP_EXPOSURE.messageEn
            )
        }
        if ("SIGNATURE_FORGERY" in explicitFlags || FORGERY_TERMS.any { text.contains(it) }) {
            return PolicyClassification(
                hardBlock = HardBlockReason.SIGNATURE_FORGERY_PROHIBITED,
                matchedReason = HardBlockReason.SIGNATURE_FORGERY_PROHIBITED.messageEn
            )
        }
        if ("NO_CONSENT_RECORDING" in explicitFlags || RECORDING_WITHOUT_CONSENT_TERMS.any { text.contains(it) }) {
            return PolicyClassification(
                hardBlock = HardBlockReason.UNCONSENTED_RECORDING_PROHIBITED,
                matchedReason = HardBlockReason.UNCONSENTED_RECORDING_PROHIBITED.messageEn
            )
        }

        val gate = when {
            "BANK_TRANSFER" in explicitFlags || BANK_TRANSFER_TERMS.any { text.contains(it) } ->
                OwnerReservedDecisionType.BANK_TRANSFER_OR_PAYMENT
            "LOAN" in explicitFlags || LOAN_TERMS.any { text.contains(it) } ->
                OwnerReservedDecisionType.LOAN_OR_FINANCIAL_COMMITMENT
            "SIGN_CONTRACT" in explicitFlags || BINDING_SIGN_TERMS.any { text.contains(it) } ->
                OwnerReservedDecisionType.BINDING_CONTRACT_SIGNATURE
            "TRANSFER_RIGHTS" in explicitFlags || RIGHTS_TRANSFER_TERMS.any { text.contains(it) } ->
                OwnerReservedDecisionType.CRITICAL_RIGHTS_OR_OWNERSHIP_TRANSFER
            "MAJOR_EXPENSE" in explicitFlags || MAJOR_EXPENSE_TERMS.any { text.contains(it) } ||
                (zeroCostCapActive && estimatedCostInr > 0.0) ->
                OwnerReservedDecisionType.MAJOR_FINANCIAL_EXPENSE
            "SENSITIVE_DATA" in explicitFlags || SENSITIVE_DATA_TERMS.any { text.contains(it) } ->
                OwnerReservedDecisionType.SENSITIVE_PRIVATE_DATA_DISCLOSURE
            "PUBLIC_LEGAL_ACTION" in explicitFlags || PUBLIC_LEGAL_TERMS.any { text.contains(it) } ->
                OwnerReservedDecisionType.HIGH_IMPACT_PUBLIC_OR_LEGAL_ACTION
            else -> null
        }

        if (gate != null) {
            return PolicyClassification(
                ownerGate = gate,
                matchedReason = "OWNER_APPROVAL_REQUIRED [${gate.code}]: ${gate.titleEn} requires explicit authorization from Owner Bikash Kumar Naik."
            )
        }
        return PolicyClassification(matchedReason = "Authorized for routine zero-cost execution.")
    }
}

data class DepartmentCapabilityStatus(
    val department: CompanyAiDepartment,
    val status: CompanyReadinessStatus,
    val capabilitySummary: String,
    val blockerDetail: String = ""
)

data class DomainReadinessStatus(
    val domain: CompanyBusinessDomain,
    val status: CompanyReadinessStatus,
    val summary: String,
    val missingIntegrations: List<String>
)

data class ExternalIntegrationMatrix(
    val firebaseAiConfigured: Boolean = true,
    val gmailOAuthConnected: Boolean = false,
    val liveBankingConnected: Boolean = false,
    val liveESignatureConnected: Boolean = false,
    val liveTelephonyConnected: Boolean = false,
    val liveVideoMeetingConnected: Boolean = false,
    val liveGpuWorkerConnected: Boolean = false,
    val liveSocialPublishingConnected: Boolean = false
)

data class CompanyOperatingSnapshot(
    val zeroCostCapInr: Double = 0.0,
    val actualCostInr: Double = 0.0,
    val roomDatabaseVersion: Int = 40,
    val ownerName: String = "Bikash Kumar Naik",
    val departments: List<DepartmentCapabilityStatus>,
    val domains: List<DomainReadinessStatus>,
    val ownerApprovalGatesCount: Int = OwnerReservedDecisionType.entries.size,
    val activeBlockers: List<String>,
    val operationalLocalCount: Int,
    val blockedOrSetupCount: Int,
    val liveVerifiedCount: Int = 0
)

data class CompanyTaskRequest(
    val taskId: String,
    val title: String,
    val description: String,
    val targetDepartment: CompanyAiDepartment,
    val domain: CompanyBusinessDomain = targetDepartment.primaryDomain,
    val estimatedCostInr: Double = 0.0,
    val explicitFlags: Set<String> = emptySet(),
    val requiresExternalService: String? = null
)

data class AgentLoopStepRecord(
    val phase: AgentLoopPhase,
    val succeeded: Boolean,
    val detail: String
)

data class CompanyTaskExecutionResult(
    val taskId: String,
    val assignedDepartment: CompanyAiDepartment,
    val finalStatus: String,
    val costInr: Double = 0.0,
    val ownerGateId: String? = null,
    val ownerGateType: OwnerReservedDecisionType? = null,
    val blockerDetail: String = "",
    val steps: List<AgentLoopStepRecord>,
    val reportSummary: String
)
