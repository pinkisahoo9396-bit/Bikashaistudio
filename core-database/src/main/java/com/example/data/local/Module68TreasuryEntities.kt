package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Module 68: Owner Financial Mandate, Reserve Policy, & Zero-Cost -> Revenue-Based Budget Control.
 * Default state strictly preserves INR 0.00 spend cap until verified payment account + verified revenue exist.
 */
@Entity(tableName = "phase68_treasury_mandates")
data class M68TreasuryMandateEntity(
    @PrimaryKey val mandateId: String = "m68_mandate_primary",
    val budgetMode: String = "ZERO_COST_CAP", // ZERO_COST_CAP, REVENUE_BASED_ACTIVE
    val mandateActive: Boolean = false,
    val emergencySpendingSuspended: Boolean = false,
    val ownerVerifiedPaymentAccountConfigured: Boolean = false,
    val verifiedPaymentAccountLabel: String = "NOT_CONFIGURED",
    val paymentProviderAutoAuthSupported: Boolean = false,
    val maxSingleTransactionInr: Double = 0.0,
    val dailySpendingLimitInr: Double = 0.0,
    val monthlySpendingLimitInr: Double = 0.0,
    val taxReservePercent: Double = 18.0,
    val refundReservePercent: Double = 5.0,
    val emergencyReservePercent: Double = 15.0,
    val minEmergencyReserveFloorInr: Double = 0.0,
    val approvedCategoriesCsv: String = "GPU_COMPUTING,CLOUD_SERVERS,AI_MODEL_APIS,SOFTWARE_LICENSES,STORAGE_BACKUP,CDN_SERVICES,VIDEO_TRANSCODING,SECURITY_SERVICES,DEVELOPMENT_TOOLS,TESTING_INFRASTRUCTURE,PRODUCTION_EQUIPMENT,BUSINESS_OPERATIONS",
    val approvedMerchantsCsv: String = "huggingface_pro,cloudflare_r2,google_cloud_india,aws_india,digitalocean,razorpay_payouts",
    val revokedAtEpochMs: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Module 68: Autonomous Business Procurement & Vendor Comparison Ledger.
 */
@Entity(
    tableName = "phase68_procurement_orders",
    indices = [
        Index(value = ["idempotencyKey"], unique = true),
        Index(value = ["executionStatus"]),
        Index(value = ["categoryCode"])
    ]
)
data class M68ProcurementOrderEntity(
    @PrimaryKey val procurementId: String,
    val idempotencyKey: String,
    val title: String,
    val categoryCode: String,
    val selectedVendorId: String,
    val selectedVendorName: String,
    val vendorComparisonJson: String,
    val unitPriceInr: Double,
    val quantity: Int,
    val totalAmountInr: Double,
    val expectedValueScore: Double,
    val isDuplicateServiceSuspected: Boolean = false,
    val suspiciousFlagged: Boolean = false,
    val suspiciousReason: String = "",
    val invoiceRef: String = "",
    val invoiceVerified: Boolean = false,
    val paymentProviderId: String = "",
    val paymentConfirmationRef: String = "",
    val refundStatus: String = "NONE", // NONE, REQUESTED, REFUNDED
    val refundAmountInr: Double = 0.0,
    val executionStatus: String, // EVALUATED, EXECUTED_AUTONOMOUSLY, OWNER_APPROVAL_REQUIRED, BLOCKED_POLICY_VIOLATION, BLOCKED_INSUFFICIENT_FUNDS, EMERGENCY_SUSPENDED
    val governanceDecisionReason: String,
    val ownerGateId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val executedAt: Long? = null
)

/**
 * Module 68: 10-Area Strategic Business Expansion Evaluation & Measured ROI Record.
 */
@Entity(
    tableName = "phase68_expansion_proposals",
    indices = [
        Index(value = ["areaCode"], unique = true),
        Index(value = ["decisionStatus"])
    ]
)
data class M68ExpansionProposalEntity(
    @PrimaryKey val proposalId: String,
    val areaCode: String,
    val title: String,
    val rationale: String,
    val proposedInvestmentInr: Double,
    val necessityScore: Int,
    val affordabilityPassed: Boolean,
    val expectedBenefitSummary: String,
    val estimatedAnnualReturnInr: Double,
    val measuredActualRevenueInr: Double = 0.0,
    val measuredActualRoiPercent: Double? = null,
    val riskLevel: String, // LOW, MEDIUM, HIGH
    val lawfulness18PlusVerified: Boolean = true,
    val decisionStatus: String, // RECOMMENDED_WITHIN_SURPLUS, DEFERRED_INSUFFICIENT_FUNDS, OWNER_APPROVAL_REQUIRED, APPROVED, REJECTED
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Module 68: Immutable Autonomous Treasury & Governance Audit Trail.
 */
@Entity(
    tableName = "phase68_treasury_audit_logs",
    indices = [Index(value = ["createdAt"])]
)
data class M68TreasuryAuditEntity(
    @PrimaryKey val auditId: String,
    val actor: String,
    val eventCategory: String, // REVENUE_RECONCILED, BUDGET_RESERVE, PROCUREMENT, EXPANSION, GOVERNANCE_BLOCK, MANDATE_CHANGE, FINANCIAL_REPORT
    val amountInr: Double,
    val summary: String,
    val severity: String, // INFO, WARNING, CRITICAL
    val createdAt: Long = System.currentTimeMillis()
)
