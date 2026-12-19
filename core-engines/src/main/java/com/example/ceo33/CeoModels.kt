package com.example.ceo33

import com.example.data.local.AiCompanyDepartmentEntity

enum class CeoOperatingMode(val displayName: String, val summary: String) {
    MANUAL("MANUAL", "Owner approves every significant action before execution."),
    SUPERVISED("SUPERVISED", "AI executes permitted routine tasks; sensitive actions require owner approval."),
    AUTONOMOUS("AUTONOMOUS", "AI continuously runs permitted routine tasks within strict budget, rate, and policy caps.");

    companion object {
        fun fromStored(raw: String): CeoOperatingMode =
            entries.firstOrNull { it.name == raw } ?: SUPERVISED
    }
}

enum class AiDepartmentId(
    val id: String,
    val code: String,
    val departmentName: String,
    val assignedAgentName: String,
    val missionSummary: String,
    val implementationMaturity: String
) {
    AI_CTO(
        id = "dept_ai_cto",
        code = "A",
        departmentName = "AI CTO",
        assignedAgentName = "CTO Architecture Agent",
        missionSummary = "Technical architecture oversight, 20-engine health diagnostics, and infrastructure roadmap.",
        implementationMaturity = "IMPLEMENTED_LOCAL"
    ),
    AI_SOFTWARE_DEV(
        id = "dept_ai_software_dev",
        code = "B",
        departmentName = "AI Software Development",
        assignedAgentName = "Software Engineering Agent",
        missionSummary = "Bug analysis, controlled code improvement proposals, isolated branch plans, and test reports.",
        implementationMaturity = "IMPLEMENTED_LOCAL"
    ),
    AI_VIDEO_RESEARCH(
        id = "dept_ai_video_research",
        code = "C",
        departmentName = "AI Video Generation Research",
        assignedAgentName = "Bikash Vision Model Research Agent",
        missionSummary = "Independent BIKASH VISION VIDEO MODEL architecture planning, dataset governance, and GPU training roadmap.",
        implementationMaturity = "REQUIRES_PAID_INFRASTRUCTURE"
    ),
    AI_CINEMA_PRODUCTION(
        id = "dept_ai_cinema_production",
        code = "D",
        departmentName = "AI Cinema Production",
        assignedAgentName = "Cinema Pipeline Coordinator",
        missionSummary = "Coordinates the 20-engine One-Click Movie Production Orchestrator (Hindi, English, Odia).",
        implementationMaturity = "HYBRID_CLOUD_READY"
    ),
    AI_MARKETING(
        id = "dept_ai_marketing",
        code = "E",
        departmentName = "AI Marketing",
        assignedAgentName = "Global Marketing Agent",
        missionSummary = "Promotional creatives, campaign scheduling, platform compliance, and ROAS analytics (Phase 29).",
        implementationMaturity = "REQUIRES_EXTERNAL_CREDENTIALS"
    ),
    AI_SALES(
        id = "dept_ai_sales",
        code = "F",
        departmentName = "AI Sales",
        assignedAgentName = "Customer Acquisition Agent",
        missionSummary = "Consent-based CRM lead capture, product demo scheduling, and conversion optimization.",
        implementationMaturity = "IMPLEMENTED_LOCAL"
    ),
    AI_GLOBAL_PARTNERSHIPS(
        id = "dept_ai_global_partnerships",
        code = "G",
        departmentName = "AI Global Partnerships",
        assignedAgentName = "Global Partnership Agent",
        missionSummary = "Verified partner discovery, 10% revenue-share proposals, agreements, and replies (Phases 26–27).",
        implementationMaturity = "REQUIRES_EXTERNAL_CREDENTIALS"
    ),
    AI_FINANCE(
        id = "dept_ai_finance",
        code = "H",
        departmentName = "AI Finance",
        assignedAgentName = "Finance & Billing Agent",
        missionSummary = "Verified revenue reports, operating/API/ad expense tracking, budgets, and P&L forecasts.",
        implementationMaturity = "IMPLEMENTED_LOCAL"
    ),
    AI_CUSTOMER_SUPPORT(
        id = "dept_ai_customer_support",
        code = "I",
        departmentName = "AI Customer Support",
        assignedAgentName = "Customer Support Agent",
        missionSummary = "Customer troubleshooting workflows, help guides, and support ticket resolution tracking.",
        implementationMaturity = "IMPLEMENTED_LOCAL"
    ),
    AI_CYBERSECURITY(
        id = "dept_ai_cybersecurity",
        code = "J",
        departmentName = "AI Cybersecurity",
        assignedAgentName = "Security Sentinel Agent",
        missionSummary = "Permission boundaries, audit logs, privilege escalation blocks, and Firestore rules enforcement.",
        implementationMaturity = "IMPLEMENTED_LOCAL"
    ),
    AI_PRODUCT_RESEARCH(
        id = "dept_ai_product_research",
        code = "K",
        departmentName = "AI Product Research",
        assignedAgentName = "Product Intelligence Agent",
        missionSummary = "Global market intelligence, international pricing research, and feature roadmap prioritization.",
        implementationMaturity = "IMPLEMENTED_LOCAL"
    ),
    AI_QUALITY_ASSURANCE(
        id = "dept_ai_quality_assurance",
        code = "L",
        departmentName = "AI Quality Assurance",
        assignedAgentName = "Quality Assurance Agent",
        missionSummary = "Regression test health tracking, Cinema QC validation, and release readiness verification.",
        implementationMaturity = "IMPLEMENTED_LOCAL"
    );

    companion object {
        fun fromId(id: String): AiDepartmentId =
            entries.firstOrNull { it.id == id } ?: AI_CTO
    }
}

enum class OwnerApprovalCategory(val displayName: String, val defaultRiskLevel: String) {
    FINANCIAL_TRANSACTION("Financial Transaction / Fund Transfer", "CRITICAL"),
    AD_SPEND_ABOVE_LIMIT("Advertising Spend Beyond Approved Limit", "HIGH"),
    SHARE_ISSUANCE("Company Share Issuance", "CRITICAL"),
    LEGAL_AGREEMENT("Legal Agreement", "CRITICAL"),
    CONTRACT_ACCEPTANCE("Contract Acceptance / Signing", "CRITICAL"),
    PRODUCTION_DEPLOYMENT("Production App / Code Deployment", "HIGH"),
    OWNERSHIP_CHANGE("Company Ownership Change", "CRITICAL"),
    SENSITIVE_PERMISSION("Sensitive Account / OAuth Permission", "HIGH"),
    PUBLIC_COMMITMENT_COMMUNICATION("Public Legal / Financial Communication", "HIGH"),
    DESTRUCTIVE_DATABASE_OPERATION("Destructive Database Operation", "CRITICAL");

    companion object {
        fun fromStored(raw: String): OwnerApprovalCategory =
            entries.firstOrNull { it.name == raw } ?: SENSITIVE_PERMISSION
    }
}

enum class TaskPriority(val rank: Int) {
    CRITICAL(4),
    HIGH(3),
    NORMAL(2),
    LOW(1);

    companion object {
        fun fromStored(raw: String): TaskPriority =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

data class StrategicCompanyGoal(
    val number: Int,
    val title: String,
    val hindiSummary: String,
    val statusCategory: String, // IMPLEMENTED, HYBRID_PENDING_BACKEND, REQUIRES_EXTERNAL_AUTH, REQUIRES_PAID_INFRASTRUCTURE
    val honestStatusDetail: String
)

data class ExecutiveBiReport(
    val periodType: String, // DAILY, MONTHLY
    val generatedAtMs: Long,
    val verifiedRevenueUsd: Double,
    val verifiedExpensesUsd: Double,
    val verifiedNetProfitLossUsd: Double,
    val estimatedPipelineValueUsd: Double,
    val forecastMonthlyTargetUsd: Double,
    val totalLeads: Int,
    val convertedCustomers: Int,
    val activeMarketingCampaigns: Int,
    val connectedSocialPlatforms: Int,
    val partnershipProposalsCount: Int,
    val activeMovieProductionsCount: Int,
    val tasksCompletedCount: Int,
    val tasksFailedCount: Int,
    val pendingApprovalsCount: Int,
    val technicalHealthScorePercent: Int,
    val executiveSummary: String
)

data class CommandInterpretationResult(
    val success: Boolean,
    val originalCommand: String,
    val routedDepartments: List<AiDepartmentId>,
    val createdTaskIds: List<String>,
    val summary: String
)

object Phase33Catalog {
    fun seedDepartments(nowMs: Long): List<AiCompanyDepartmentEntity> =
        AiDepartmentId.entries.map { dept ->
            AiCompanyDepartmentEntity(
                departmentId = dept.id,
                code = dept.code,
                departmentName = dept.departmentName,
                assignedAgentName = dept.assignedAgentName,
                missionSummary = dept.missionSummary,
                status = "ACTIVE",
                permissionBoundary = "ROUTINE_OPERATIONS_ONLY",
                implementationMaturity = dept.implementationMaturity,
                activeTasksCount = 0,
                completedTasksCount = 0,
                failedTasksCount = 0,
                healthScorePercent = 96,
                lastErrorSummary = null,
                updatedAt = nowMs
            )
        }

    val tenStrategicGoals = listOf(
        StrategicCompanyGoal(1, "Own AI Video Software", "अपना वीडियो बनाने वाला सॉफ्टवेयर (ADYA Cinema Engine)", "IMPLEMENTED", "Local Kotlin/Compose 20-engine studio, timeline editor, audio/VFX suites & export pipeline implemented."),
        StrategicCompanyGoal(2, "Own AI Video Model — BIKASH VISION VIDEO MODEL", "अपना स्वतंत्र AI वीडियो मॉडल विकास रोडमैप", "REQUIRES_PAID_INFRASTRUCTURE", "Research tracker & architecture specs built; training a custom video foundation model requires dedicated multi-GPU cloud compute & licensed datasets."),
        StrategicCompanyGoal(3, "Own Cinema Engine", "कहानी से पूरी फिल्म बनाने की तकनीक (Phase 25 Orchestrator)", "IMPLEMENTED", "20-step resumable One-Click Movie Production Orchestrator with Hindi, English & Odia support."),
        StrategicCompanyGoal(4, "AI CEO Command Center", "पूरा बिजनेस संभालने वाला केंद्रीय AI CEO (Phase 33)", "IMPLEMENTED", "12-department orchestration, natural-language command routing, WorkManager scheduler & Owner Approval Center."),
        StrategicCompanyGoal(5, "Autonomous Global Marketing", "अपने उत्पादों का वैश्विक प्रचार (Phase 29)", "REQUIRES_EXTERNAL_AUTH", "8-platform ad generator, scheduler, budget guards & CRM ready; live posting requires OAuth backend credentials."),
        StrategicCompanyGoal(6, "Revenue Generation Engine", "Subscription व Enterprise Services से सत्यापित कमाई", "REQUIRES_EXTERNAL_AUTH", "9 monetization models (A–I), HMAC webhook verifier & ledger ready; live checkout requires Stripe/Razorpay/Play Billing backend."),
        StrategicCompanyGoal(7, "Global Technology Partnerships", "दुनिया की AI कंपनियों के साथ 10% साझेदारी प्रस्ताव (Phases 26–27)", "REQUIRES_EXTERNAL_AUTH", "10 verified partners, Clauses A–K PDF builder & autonomous follow-up engine ready; live email requires Gmail OAuth backend."),
        StrategicCompanyGoal(8, "Firebase Secure Infrastructure", "सुरक्षित Firebase Auth, Firestore, Rules व App Check", "IMPLEMENTED", "Zero-trust owner-scoped Firestore rules across all studio + 8 AI CEO collections verified on emulator."),
        StrategicCompanyGoal(9, "Independent AI Technology", "बाहरी Commercial Video API पर अनिवार्य निर्भरता घटाना", "REQUIRES_PAID_INFRASTRUCTURE", "Modular provider abstraction & local fallbacks built; independent generative weights require dedicated training infrastructure."),
        StrategicCompanyGoal(10, "Global Market Expansion", "अंतरराष्ट्रीय ग्राहकों, मुद्राओं और भाषाओं तक पहुँच", "IMPLEMENTED", "Multi-country, multi-currency (INR/USD/EUR/GBP/AED/JPY) and Hindi/English/Odia localization architecture built.")
    )
}
