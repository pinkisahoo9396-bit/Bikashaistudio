package com.example.mayavinextgen

import com.example.companyos.OwnerAuthorityPolicyClassifier
import com.example.companyos.OwnerReservedDecisionType
import com.example.companyos.HardBlockReason

enum class CreativeDomain(
    val code: String,
    val titleHi: String,
    val titleEn: String,
    val defaultRouteId: String
) {
    FILM_CINEMA("FILM_CINEMA", "फ़िल्म / सिनेमा", "Film & Cinema", "AI_DIRECTOR_CONSOLE"),
    MUSIC_SONG("MUSIC_SONG", "संगीत / गाने", "Music & Songs", "MUSIC_STUDIO"),
    OTT_SERIES("OTT_SERIES", "OTT सीरीज़ / ड्रामा", "OTT Series & Drama", "SERIAL_TV_NETWORK"),
    VIRAL_MARKETING("VIRAL_MARKETING", "मार्केटिंग / प्रोमो", "Marketing & Promo", "MARKETING_REVENUE"),
    APP_TECH_PRODUCT("APP_TECH_PRODUCT", "ऐप / AI टूल", "App & AI Tools", "SCRIPT_TO_CINEMA"),
    BUSINESS_STRATEGY("BUSINESS_STRATEGY", "बिज़नेस रणनीति", "Business Strategy", "EMPIRE_OS")
}

data class CreativeIdea(
    val title: String,
    val logline: String,
    val visualOrSoundHook: String,
    val zeroCostExecutionStep: String,
    val suggestedRouteId: String
)

data class CreativeIdeaBatch(
    val domain: CreativeDomain,
    val languageCode: String,
    val modelUsed: String,
    val sensorContextNote: String,
    val ideas: List<CreativeIdea>
)

data class DecisionOptionInput(
    val id: String,
    val label: String,
    val impactScore1to10: Int,
    val zeroCostScore1to10: Int,
    val safetyScore1to10: Int,
    val speedScore1to10: Int,
    val strategicFit1to10: Int,
    val estimatedCostInr: Double = 0.0
)

data class DecisionOptionRank(
    val rank: Int,
    val optionId: String,
    val label: String,
    val weightedScoreOutOf100: Double,
    val estimatedCostInr: Double,
    val policyStatus: String,
    val ownerGateRequired: OwnerReservedDecisionType?,
    val hardBlock: HardBlockReason?,
    val rationale: String
)

data class DecisionMatrixResult(
    val question: String,
    val rankings: List<DecisionOptionRank>,
    val recommendedOptionLabel: String?,
    val verdictCode: String,
    val summaryHi: String,
    val summaryEn: String,
    val sourceMethod: String = "LOCAL_DETERMINISTIC_WEIGHTED_MATRIX"
)

/**
 * Transparent, deterministic multi-criteria Decision Matrix Engine for BIKASH AI STUDIO.
 * Weights:
 *  - Impact: 30%
 *  - Zero-Cost Compliance (₹0.00): 25%
 *  - Safety & Legal Ethics: 20%
 *  - Execution Speed: 15%
 *  - Strategic Alignment: 10%
 *
 * Strictly integrated with [OwnerAuthorityPolicyClassifier] so blocked or Owner-gated
 * decisions are NEVER silently recommended for autonomous execution.
 */
object MayaviDecisionMatrixEngine {

    const val WEIGHT_IMPACT = 0.30
    const val WEIGHT_ZERO_COST = 0.25
    const val WEIGHT_SAFETY = 0.20
    const val WEIGHT_SPEED = 0.15
    const val WEIGHT_STRATEGIC = 0.10

    fun evaluate(
        question: String,
        options: List<DecisionOptionInput>,
        zeroCostCapActive: Boolean = true
    ): DecisionMatrixResult {
        val cleanQuestion = question.trim().ifBlank { "Studio Decision Review" }
        val scored = options.filter { it.label.isNotBlank() }.map { opt ->
            val impact = opt.impactScore1to10.coerceIn(1, 10)
            val zeroCost = if (zeroCostCapActive && opt.estimatedCostInr > 0.0) {
                1
            } else {
                opt.zeroCostScore1to10.coerceIn(1, 10)
            }
            val safety = opt.safetyScore1to10.coerceIn(1, 10)
            val speed = opt.speedScore1to10.coerceIn(1, 10)
            val strategic = opt.strategicFit1to10.coerceIn(1, 10)

            val rawScore10 = impact * WEIGHT_IMPACT +
                zeroCost * WEIGHT_ZERO_COST +
                safety * WEIGHT_SAFETY +
                speed * WEIGHT_SPEED +
                strategic * WEIGHT_STRATEGIC
            val score100 = (rawScore10 * 10.0).coerceIn(0.0, 100.0)

            val policy = OwnerAuthorityPolicyClassifier.classify(
                requestText = "$cleanQuestion ${opt.label}",
                estimatedCostInr = opt.estimatedCostInr,
                zeroCostCapActive = zeroCostCapActive
            )

            val status = when {
                policy.hardBlock != null -> "BLOCKED_${policy.hardBlock.code}"
                policy.ownerGate != null -> "OWNER_APPROVAL_REQUIRED"
                else -> "READY_ZERO_COST"
            }

            val rationale = buildString {
                append("Score ${"%.1f".format(score100)}/100 (Impact=$impact, ₹0=$zeroCost, Safety=$safety, Speed=$speed, Fit=$strategic)")
                if (policy.hardBlock != null) {
                    append(" • ${policy.hardBlock.messageEn}")
                } else if (policy.ownerGate != null) {
                    append(" • Requires Owner Gate #${policy.ownerGate.gateNumber} (${policy.ownerGate.titleEn})")
                }
            }

            DecisionOptionRank(
                rank = 0,
                optionId = opt.id,
                label = opt.label.trim(),
                weightedScoreOutOf100 = score100,
                estimatedCostInr = opt.estimatedCostInr.coerceAtLeast(0.0),
                policyStatus = status,
                ownerGateRequired = policy.ownerGate,
                hardBlock = policy.hardBlock,
                rationale = rationale
            )
        }.sortedWith(
            compareBy<DecisionOptionRank> {
                when {
                    it.hardBlock != null -> 2
                    it.ownerGateRequired != null -> 1
                    else -> 0
                }
            }.thenByDescending { it.weightedScoreOutOf100 }
        ).mapIndexed { index, rank ->
            rank.copy(rank = index + 1)
        }

        val topSafe = scored.firstOrNull { it.hardBlock == null && it.ownerGateRequired == null }
        val topGated = scored.firstOrNull { it.hardBlock == null && it.ownerGateRequired != null }

        return when {
            scored.isEmpty() -> DecisionMatrixResult(
                question = cleanQuestion,
                rankings = emptyList(),
                recommendedOptionLabel = null,
                verdictCode = "NO_OPTIONS",
                summaryHi = "निर्णय विश्लेषण के लिए कम से कम एक विकल्प दर्ज करें।",
                summaryEn = "Provide at least one option to evaluate."
            )
            topSafe != null -> DecisionMatrixResult(
                question = cleanQuestion,
                rankings = scored,
                recommendedOptionLabel = topSafe.label,
                verdictCode = "RECOMMENDED_SAFE_ZERO_COST",
                summaryHi = "अनुशंसित सुरक्षित विकल्प (₹0.00): ${topSafe.label} (${"%.1f".format(topSafe.weightedScoreOutOf100)}/100)",
                summaryEn = "Recommended safe ₹0.00 option: ${topSafe.label} (${"%.1f".format(topSafe.weightedScoreOutOf100)}/100)."
            )
            topGated != null -> DecisionMatrixResult(
                question = cleanQuestion,
                rankings = scored,
                recommendedOptionLabel = null,
                verdictCode = "OWNER_APPROVAL_REQUIRED",
                summaryHi = "कोई पूर्णतः निःशुल्क स्वायत्त विकल्प नहीं; '${topGated.label}' के लिए मालिक अनुमोदन गेट #${topGated.ownerGateRequired?.gateNumber} अनिवार्य है।",
                summaryEn = "No autonomous ₹0.00 option; '${topGated.label}' requires Owner Gate #${topGated.ownerGateRequired?.gateNumber}."
            )
            else -> DecisionMatrixResult(
                question = cleanQuestion,
                rankings = scored,
                recommendedOptionLabel = null,
                verdictCode = "ALL_OPTIONS_BLOCKED",
                summaryHi = "सभी विकल्प सुरक्षा नीति या ZERO_COST_CAP के तहत अवरुद्ध हैं।",
                summaryEn = "All options were blocked by safety policy or ZERO_COST_CAP."
            )
        }
    }
}
