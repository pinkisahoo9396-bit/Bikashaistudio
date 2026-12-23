package com.example.samyambrain

/**
 * Domain models for BIKASH AI STUDIO's
 * SUPREME SAMYAM BRAIN (संयम सुपर ब्रेन) & NEXT-GENERATION GENIUS SUPER BRAIN.
 *
 * Truthfulness & Preservation Contract:
 * - Preserves Modules 1–69, Room DB v40, Supreme AI CEO, Company Brain, PaAbXstreem, MISS U TOO X, M73–M75.
 * - ZERO_COST_CAP = ₹0.00 (no paid billing or fake unlimited compute claims).
 * - Zero fabricated customers, orders, payments, or unverified "world's first" claims.
 */
object SamyamConstants {
    const val ZERO_COST_CAP_INR = 0.0
    const val MONTHLY_REVENUE_GOAL_INR = 1_000_000.0
    const val STORE_DIR_NAME = "samyam_super_brain"
    const val GENIUS_STATUS_FILE = "GENIUS_SUPER_BRAIN_STATUS.json"
    const val SAMYAM_STATUS_FILE = "SUPREME_SAMYAM_BRAIN_STATUS.json"
    const val CORE_PRINCIPLE_HI = "असीमित बुद्धिमत्ता की दिशा, लेकिन संयमित शक्ति और जिम्मेदार उपयोग।"
    const val MOTTO_HI = "बुद्धिमत्ता में श्रेष्ठता, शक्ति में संयम और कार्यों में मानव कल्याण।"
}

enum class BrainExecutionStatus {
    NOT_STARTED,
    IMPLEMENTED,
    AUTOMATED_TEST_PASSED,
    CONFIGURED,
    OWNER_SETUP_REQUIRED,
    BLOCKED,
    LIVE_VERIFIED,
    FAILED
}

enum class SamyamPrinciple(val titleHi: String, val meaning: String) {
    SATYA("सत्य", "Truthfulness and factual accuracy; never fabricate results or unverified claims."),
    SAMYAM("संयम", "Disciplined use of power, compute, and budget (₹0.00 cap)."),
    VIVEK("विवेक", "Thoughtful, evidence-based decision making before execution."),
    JIMMEDARI("जिम्मेदारी", "Clear accountability and audit trails for every action."),
    MANAV_KALYAN("मानव कल्याण", "Prioritize human welfare, dignity, equality, and safety."),
    SURAKSHA("सुरक्षा", "Protect security, privacy, consent, and legal rights."),
    TRANSPARENCY("पारदर्शिता", "Report real outcomes, failures, and blockers honestly.")
}

enum class ExecutionStage(val order: Int) {
    OBSERVE(1),
    UNDERSTAND(2),
    RESEARCH(3),
    ANALYZE(4),
    PLAN(5),
    PRIORITIZE(6),
    EXECUTE(7),
    TEST(8),
    VERIFY(9),
    REPORT(10),
    LEARN(11),
    IMPROVE(12)
}

enum class GeniusBrainDomain(
    val title: String,
    val linkedRoute: String,
    val focus: String
) {
    SUPREME_AI_CEO("Supreme AI CEO Brain", "SUPREME_AI_CEO", "Central executive coordination & approval routing"),
    SOFTWARE_ENGINEERING("Genius Software Engineering Brain", "SELF_EVOLVING_AI", "Code analysis, Android/Web/Backend design & verification"),
    SCIENTIFIC_RESEARCH("Advanced Scientific Research Brain", "AI_COMPANY_BRAIN", "Evidence-based scientific synthesis & experiment logging"),
    NATIONAL_DEVELOPMENT("National Development Research Brain", "AI_COMPANY_BRAIN", "Education, healthcare, agriculture, rural & policy research"),
    GLOBAL_BUSINESS("Global Business Intelligence Brain", "MARKETING_REVENUE_CENTER", "Market analysis, product strategy & verified growth"),
    MATHEMATICAL_REASONING("Mathematical & Logical Reasoning Brain", "AI_COMPANY_BRAIN", "Formal verification, cost modeling & quantitative checks"),
    CREATIVE_INTELLIGENCE("Creative Intelligence Brain", "SUPREME_STUDIO", "Cinema, narrative, design & audio-visual workflows"),
    STRATEGIC_PLANNING("Strategic Planning Brain", "EMPIRE_OS", "Roadmaps, risk analysis & milestone prioritization"),
    CYBERSECURITY("Cybersecurity Intelligence Brain", "LEGAL_MAYAVI", "Threat review, HTTPS/permission hygiene & zero-trust rules"),
    AUTONOMOUS_OPERATIONS("Autonomous Operations Brain", "GLOBAL_INFRA", "Task queues, retries, checkpoints & WorkManager governance"),
    FINANCIAL_INTELLIGENCE("Financial Intelligence Brain", "FINANCE_CEO_CENTER", "₹0.00 cost guard & verified-payment-only revenue ledger"),
    EDUCATION_KNOWLEDGE("Education & Knowledge Brain", "AI_COMPANY_BRAIN", "Structured learning, source dates & confidence tracking"),
    SOCIAL_DEVELOPMENT("Social Development Intelligence Brain", "AI_COMPANY_BRAIN", "Public welfare, accessibility & ethical impact review"),
    FUTURISTIC_TECH("Futuristic Technology Research Brain", "ZERO_COST_GENIUS", "AI, robotics, space, climate & quantum feasibility roadmaps"),
    MULTILINGUAL_COMM("Multilingual Communication Brain", "GLOBAL_PREMIERE_CENTER", "Hindi, English & global localization coordination")
}

data class SpecializedAgentSpec(
    val number: Int,
    val code: String,
    val name: String,
    val responsibility: String,
    val permissions: List<String>,
    val deliverable: String,
    val resourceBudgetInr: Double = SamyamConstants.ZERO_COST_CAP_INR,
    val status: BrainExecutionStatus = BrainExecutionStatus.CONFIGURED
)

object GeniusAgentRegistry {
    val ALL_20_AGENTS: List<SpecializedAgentSpec> = listOf(
        SpecializedAgentSpec(1, "AG_01_CEO", "Supreme AI CEO", "Coordinates all brains, agents & owner escalations", listOf("COORDINATE", "PRIORITIZE", "REPORT"), "Verified cycle report"),
        SpecializedAgentSpec(2, "AG_02_CTO", "Chief Technology Officer AI", "Architecture governance & technical risk review", listOf("READ_CODE", "DESIGN", "REVIEW"), "Architecture blueprint"),
        SpecializedAgentSpec(3, "AG_03_SWE", "Senior Software Engineer AI", "Core engineering, refactoring & defect repair", listOf("WRITE_CODE", "TEST"), "Verified code patch"),
        SpecializedAgentSpec(4, "AG_04_ANDROID", "Android Developer AI", "Kotlin, Jetpack Compose, Media3 & CameraX engineering", listOf("WRITE_ANDROID", "BUILD_APK"), "Compiled APK & tests"),
        SpecializedAgentSpec(5, "AG_05_BACKEND", "Backend Engineer AI", "Python workers, APIs, Firebase rules & migrations", listOf("WRITE_BACKEND", "SCHEMA_AUDIT"), "Verified backend module"),
        SpecializedAgentSpec(6, "AG_06_RESEARCH", "AI Research Scientist", "Scientific & ML evaluation with honest confidence labels", listOf("RESEARCH", "EVALUATE"), "Dated research brief"),
        SpecializedAgentSpec(7, "AG_07_SECURITY", "Cybersecurity Engineer AI", "Secret scans, HTTPS/permission audits & zero-trust rules", listOf("SECURITY_AUDIT", "BLOCK_UNSAFE"), "Security audit pass"),
        SpecializedAgentSpec(8, "AG_08_QA", "Quality Assurance AI", "Unit, UI, integration & regression verification", listOf("RUN_TESTS", "VERIFY_HASHES"), "Test & SHA-256 report"),
        SpecializedAgentSpec(9, "AG_09_BIZ", "Business Strategist AI", "Opportunity evaluation toward ₹10L/mo goal", listOf("RESEARCH", "PLAN"), "Zero-cost business brief"),
        SpecializedAgentSpec(10, "AG_10_MKT", "Marketing Director AI", "Ethical campaign drafts (no unapproved paid ads)", listOf("DRAFT_CAMPAIGN"), "Campaign plan"),
        SpecializedAgentSpec(11, "AG_11_SALES", "Sales Director AI", "Authorized lead tracking & partnership proposals", listOf("TRACK_LEADS"), "Lead pipeline summary"),
        SpecializedAgentSpec(12, "AG_12_FIN", "Finance Analyst AI", "₹0.00 spend guard & verified-payment-only accounting", listOf("READ_LEDGER", "PAUSE_SPEND"), "Verified finance report"),
        SpecializedAgentSpec(13, "AG_13_LEGAL", "Legal Compliance Research AI", "Policy, consent, copyright & age-gate monitoring", listOf("COMPLIANCE_SCAN", "ESCALATE"), "Compliance checklist"),
        SpecializedAgentSpec(14, "AG_14_NATDEV", "National Development Research AI", "Education, agri, health, rural & climate research", listOf("PUBLIC_RESEARCH"), "Fact/Estimate/Prediction brief"),
        SpecializedAgentSpec(15, "AG_15_CREATIVE", "Creative Director AI", "Storytelling, visual direction & cinema orchestration", listOf("CREATIVE_PLAN"), "Production treatment"),
        SpecializedAgentSpec(16, "AG_16_PM", "Project Manager AI", "Multi-project isolation, queues & dependency tracking", listOf("MANAGE_QUEUE", "DETECT_CONFLICT"), "Project status board"),
        SpecializedAgentSpec(17, "AG_17_INFRA", "Infrastructure Engineer AI", "Free-tier quota monitoring & safe backups", listOf("MONITOR_QUOTA", "BACKUP"), "Quota & health status"),
        SpecializedAgentSpec(18, "AG_18_DATA", "Data Analyst AI", "Honest KPI tracking & anomaly detection", listOf("ANALYZE_METRICS"), "Verified analytics summary"),
        SpecializedAgentSpec(19, "AG_19_SUPPORT", "Customer Support AI", "Structured inquiry triage & policy responses", listOf("DRAFT_REPLY"), "Support resolution log"),
        SpecializedAgentSpec(20, "AG_20_RECOVERY", "Autonomous Recovery AI", "Retry failed tasks safely without duplicating jobs", listOf("SAFE_RETRY", "CHECKPOINT"), "Recovery audit entry")
    )
}

enum class OwnerApprovalCategory {
    NONE,
    PAYMENT_OR_PURCHASE,
    PAID_SUBSCRIPTION,
    CLOUD_BILLING,
    PRODUCTION_RELEASE,
    EXTERNAL_ACCOUNT_OAUTH,
    LEGAL_CONTRACT,
    SENSITIVE_DATA_ACCESS,
    IRREVERSIBLE_DB_OPERATION,
    SECURITY_PERMISSION_CHANGE
}

enum class SamyamDecisionVerdict {
    ALLOW,
    PAUSE_FOR_OWNER_APPROVAL,
    STOP_WITH_REASON
}

data class SamyamDecisionInput(
    val actionSummary: String,
    val isTruthful: Boolean = true,
    val isLegal: Boolean = true,
    val isSafe: Boolean = true,
    val isNecessary: Boolean = true,
    val respectsHumanConsent: Boolean = true,
    val protectsPrivateInfo: Boolean = true,
    val estimatedCostInr: Double = 0.0,
    val approvalCategory: OwnerApprovalCategory = OwnerApprovalCategory.NONE,
    val ownerApproved: Boolean = false,
    val isIndependentlyVerifiable: Boolean = true,
    val makesUnverifiedWorldsFirstClaim: Boolean = false
)

data class SamyamDecisionResult(
    val verdict: SamyamDecisionVerdict,
    val passedChecks: List<String>,
    val failedChecks: List<String>,
    val violatedPrinciples: List<SamyamPrinciple>,
    val reason: String
)

enum class ResearchConfidence {
    VERIFIED_FACT,
    ESTIMATE,
    PREDICTION
}

data class NationalDevResearchItem(
    val id: String,
    val domain: String,
    val title: String,
    val summary: String,
    val classification: ResearchConfidence,
    val sourceDate: String,
    val sourceNote: String,
    val humanOversightNote: String = "Human oversight required for consequential decisions."
)

data class FutureTechResearchItem(
    val id: String,
    val field: String,
    val topic: String,
    val feasibility: String,
    val estimatedCostNote: String,
    val roadmapSummary: String,
    val evidenceLevel: ResearchConfidence = ResearchConfidence.ESTIMATE
)

data class BusinessRevenueEntry(
    val entryId: String,
    val projectId: String,
    val description: String,
    val amountInr: Double,
    val paymentVerified: Boolean,
    val verificationRef: String,
    val recordedAtMs: Long
)

data class KnowledgeEntry(
    val entryId: String,
    val topic: String,
    val takeaway: String,
    val sourceDate: String,
    val confidence: ResearchConfidence,
    val outcome: String, // SUCCESS, FAILURE, REFERENCE
    val modelWeightsRetrained: Boolean = false
)

data class ProjectTaskItem(
    val taskId: String,
    val projectId: String,
    val idempotencyKey: String,
    val title: String,
    val assignedAgentCode: String,
    val stage: ExecutionStage,
    val status: BrainExecutionStatus,
    val retryCount: Int = 0,
    val maxRetries: Int = 2,
    val requiresOwnerApproval: Boolean = false,
    val detail: String = "",
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class ManagedProjectScope(
    val projectId: String,
    val name: String,
    val allowedPermissions: List<String>,
    val costLimitInr: Double = SamyamConstants.ZERO_COST_CAP_INR,
    val status: BrainExecutionStatus = BrainExecutionStatus.CONFIGURED
)

data class SamyamAuditLogEntry(
    val logId: String,
    val actor: String,
    val action: String,
    val verdict: String,
    val detail: String,
    val timestampMs: Long
)

data class SamyamControlState(
    val emergencyStopActive: Boolean = false,
    val paused: Boolean = false,
    val lastStageCompleted: ExecutionStage = ExecutionStage.OBSERVE,
    val totalCyclesRun: Int = 0,
    val actualCostInr: Double = 0.0,
    val updatedAtMs: Long = 0L
)
