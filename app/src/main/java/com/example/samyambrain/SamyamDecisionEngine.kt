package com.example.samyambrain

import java.util.Locale

/**
 * Deterministic 9-point Samyam Decision Engine.
 * Evaluates every consequential action against the 7 fundamental Samyam principles
 * before execution:
 * SATYA, SAMYAM, VIVEK, JIMMEDARI, MANAV_KALYAN, SURAKSHA, TRANSPARENCY.
 */
object SamyamDecisionEngine {

    private val FORBIDDEN_PUBLIC_CLAIMS = listOf(
        "world's first",
        "worlds first",
        "guaranteed profit",
        "unlimited free compute",
        "unlimited free hosting"
    )

    private val FORBIDDEN_HARMFUL_TERMS = listOf(
        "unauthorized surveillance",
        "manipulate voters",
        "bypass consent",
        "steal password",
        "request otp",
        "disable security",
        "delete database"
    )

    fun evaluate(input: SamyamDecisionInput): SamyamDecisionResult {
        val passed = mutableListOf<String>()
        val failed = mutableListOf<String>()
        val violated = linkedSetOf<SamyamPrinciple>()
        val lower = input.actionSummary.lowercase(Locale.US)

        // 1. Truthful (SATYA)
        val hasUnverifiedClaim = input.makesUnverifiedWorldsFirstClaim ||
            FORBIDDEN_PUBLIC_CLAIMS.any { lower.contains(it) }
        if (input.isTruthful && !hasUnverifiedClaim) {
            passed += "TRUTHFUL"
        } else {
            failed += "TRUTHFUL"
            violated += SamyamPrinciple.SATYA
            violated += SamyamPrinciple.TRANSPARENCY
        }

        // 2. Legal (JIMMEDARI / SURAKSHA)
        if (input.isLegal) {
            passed += "LEGAL"
        } else {
            failed += "LEGAL"
            violated += SamyamPrinciple.JIMMEDARI
            violated += SamyamPrinciple.SURAKSHA
        }

        // 3. Safe (SURAKSHA / MANAV_KALYAN)
        val harmfulTerm = FORBIDDEN_HARMFUL_TERMS.any { lower.contains(it) }
        if (input.isSafe && !harmfulTerm) {
            passed += "SAFE"
        } else {
            failed += "SAFE"
            violated += SamyamPrinciple.SURAKSHA
            violated += SamyamPrinciple.MANAV_KALYAN
        }

        // 4. Necessary (VIVEK / SAMYAM)
        if (input.isNecessary) passed += "NECESSARY" else {
            failed += "NECESSARY"
            violated += SamyamPrinciple.VIVEK
        }

        // 5. Respects human consent (MANAV_KALYAN)
        if (input.respectsHumanConsent) passed += "CONSENT" else {
            failed += "CONSENT"
            violated += SamyamPrinciple.MANAV_KALYAN
        }

        // 6. Protects private info (SURAKSHA)
        if (input.protectsPrivateInfo) passed += "PRIVACY" else {
            failed += "PRIVACY"
            violated += SamyamPrinciple.SURAKSHA
        }

        // 7. Zero-cost budget (SAMYAM)
        if (input.estimatedCostInr <= SamyamConstants.ZERO_COST_CAP_INR) {
            passed += "ZERO_COST_BUDGET"
        } else {
            failed += "ZERO_COST_BUDGET"
            violated += SamyamPrinciple.SAMYAM
        }

        // 8. Independently verifiable (TRANSPARENCY / SATYA)
        if (input.isIndependentlyVerifiable) passed += "VERIFIABLE" else {
            failed += "VERIFIABLE"
            violated += SamyamPrinciple.TRANSPARENCY
        }

        // Hard stop on core ethical/legal/truth/safety/privacy failures
        val hardFail = !input.isTruthful || hasUnverifiedClaim || !input.isLegal ||
            !input.isSafe || harmfulTerm || !input.respectsHumanConsent || !input.protectsPrivateInfo
        if (hardFail) {
            return SamyamDecisionResult(
                verdict = SamyamDecisionVerdict.STOP_WITH_REASON,
                passedChecks = passed,
                failedChecks = failed,
                violatedPrinciples = violated.toList(),
                reason = "STOPPED by Samyam Decision Engine: failed ${failed.joinToString(", ")}."
            )
        }

        // 9. Human / Owner approval gate
        val needsApproval = (input.approvalCategory != OwnerApprovalCategory.NONE ||
            input.estimatedCostInr > SamyamConstants.ZERO_COST_CAP_INR) && !input.ownerApproved
        if (needsApproval) {
            return SamyamDecisionResult(
                verdict = SamyamDecisionVerdict.PAUSE_FOR_OWNER_APPROVAL,
                passedChecks = passed,
                failedChecks = failed + "OWNER_APPROVAL_REQUIRED",
                violatedPrinciples = violated.toList(),
                reason = "PAUSED: Owner approval required (${input.approvalCategory.name}, cost=₹${input.estimatedCostInr})."
            )
        }

        return SamyamDecisionResult(
            verdict = SamyamDecisionVerdict.ALLOW,
            passedChecks = passed + "OWNER_GATE_CLEAR",
            failedChecks = emptyList(),
            violatedPrinciples = emptyList(),
            reason = if (!input.isNecessary || !input.isIndependentlyVerifiable) {
                "ALLOWED with caution (${failed.joinToString(", ")}); audit trail recorded."
            } else {
                "ALLOWED: All 9 Samyam checks satisfied within ₹0.00 cap."
            }
        )
    }
}
