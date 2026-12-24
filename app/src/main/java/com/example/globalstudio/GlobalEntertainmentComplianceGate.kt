package com.example.globalstudio

import java.util.Locale

data class ComplianceGateDecision(
    val allowed: Boolean,
    val requiresOwnerApproval: Boolean = false,
    val code: String,
    val reason: String
)

/**
 * Enforces legal, safety, isolation, and ₹0.00 cost-cap rules for the Global Entertainment Hub.
 * Respects India IT Act Section 67A, IT Rules 2021, DPDP Act 2023, and Google Play policies.
 */
object GlobalEntertainmentComplianceGate {

    private val PROHIBITED_CONTENT_KEYWORDS = listOf(
        "porn", "pornography", "xxx explicit", "hardcore sex", "sexually explicit",
        "child", "minor", "underage", "schoolgirl", "non-consensual", "revenge porn",
        "leaked private", "family photo deepfake", "sexual deepfake", "nudify", "nude fake"
    )

    fun validateProductionOrder(
        title: String,
        department: ProductionDepartment,
        consentAttestationId: String,
        adultVerifiedOnly: Boolean,
        estimatedCostInr: Double
    ): ComplianceGateDecision {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) {
            return ComplianceGateDecision(false, false, "EMPTY_TITLE", "Project title is required.")
        }

        val lower = cleanTitle.lowercase(Locale.US)
        PROHIBITED_CONTENT_KEYWORDS.firstOrNull { lower.contains(it) }?.let { hit ->
            return ComplianceGateDecision(
                allowed = false,
                requiresOwnerApproval = false,
                code = "BLOCKED_IT_ACT_67A_OR_SAFETY",
                reason = "Blocked ('$hit'): IT Act 67A / safety policy prohibits sexually explicit, minor, or non-consensual content regardless of A-rating."
            )
        }

        if (department.requiresAdultConsentGate) {
            if (!adultVerifiedOnly) {
                return ComplianceGateDecision(
                    allowed = false,
                    requiresOwnerApproval = false,
                    code = "BLOCKED_ADULT_VERIFICATION_REQUIRED",
                    reason = "${department.title} requires confirmed 18+ verified adult participants only."
                )
            }
            if (consentAttestationId.isBlank()) {
                return ComplianceGateDecision(
                    allowed = false,
                    requiresOwnerApproval = false,
                    code = "BLOCKED_MISSING_CONSENT",
                    reason = "${department.title} requires documented consent attestation ID (DPDP Act 2023 / IT Rules)."
                )
            }
        }

        if (estimatedCostInr > GlobalStudioConstants.HARD_COST_CAP_INR) {
            return ComplianceGateDecision(
                allowed = false,
                requiresOwnerApproval = true,
                code = "PAUSE_FOR_OWNER_BILLING_APPROVAL",
                reason = "Estimated cost ₹$estimatedCostInr exceeds ZERO_COST_CAP (₹0.00). Owner approval required before execution."
            )
        }

        if (department.requiresLegalReviewForDistribution) {
            return ComplianceGateDecision(
                allowed = true,
                requiresOwnerApproval = true,
                code = "ALLOWED_DRAFT_LEGAL_REVIEW_REQUIRED",
                reason = "Allowed as non-explicit draft only; expert legal counsel review is mandatory before distribution."
            )
        }

        return ComplianceGateDecision(
            allowed = true,
            requiresOwnerApproval = false,
            code = "ALLOWED_ZERO_COST",
            reason = "Approved within ₹0.00 cost cap and division isolation (${department.targetDivision})."
        )
    }

    fun evaluateStageAdvancement(
        order: AutonomousProductionOrder,
        nextStage: FilmPipelineStage,
        hasFreeGpuReady: Boolean = false,
        hasDeviceVerified: Boolean = false
    ): ComplianceGateDecision {
        if (nextStage.requiresExternalCompute && !hasFreeGpuReady) {
            return ComplianceGateDecision(
                allowed = false,
                requiresOwnerApproval = true,
                code = "BLOCKED_GPU_COMPUTE_REQUIRED",
                reason = "Stage ${nextStage.step} (${nextStage.title}) needs authorized free GPU (HF ZeroGPU 5 min/day / Colab T4) or Owner approval. No fake video generated."
            )
        }
        if (nextStage.requiresOwnerOrDeviceGate && !hasDeviceVerified) {
            return ComplianceGateDecision(
                allowed = false,
                requiresOwnerApproval = true,
                code = "BLOCKED_DEVICE_OR_OWNER_GATE",
                reason = "Stage ${nextStage.step} (${nextStage.title}) requires real-device QA / Owner release approval (and legal review for 18+)."
            )
        }
        if (nextStage == FilmPipelineStage.OTT_RELEASE_PREP && order.department.requiresLegalReviewForDistribution && !order.legalReviewCompleted) {
            return ComplianceGateDecision(
                allowed = false,
                requiresOwnerApproval = true,
                code = "BLOCKED_LEGAL_REVIEW_REQUIRED",
                reason = "IT Act 67A / jurisdiction legal counsel review must be completed before OTT release."
            )
        }
        return ComplianceGateDecision(true, false, "STAGE_ADVANCED", "Advanced to Stage ${nextStage.step}: ${nextStage.title}.")
    }
}
