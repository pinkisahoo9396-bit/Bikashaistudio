package com.example.ceo79

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 15 dedicated Content Production Departments requested for 24x7 Autonomous Operations.
 * Separate from ContentProductionFormat (13 preserved formats) to keep Modules 1-69 and tests intact.
 */
enum class ProductionDepartment(val displayName: String, val defaultAspect: String) {
    FEATURE_FILMS("Feature Films", "16:9"),
    DAILY_SERIALS("Daily Serials", "16:9"),
    KOREAN_DRAMAS("Korean Dramas", "16:9"),
    WEB_SERIES("Web Series", "16:9"),
    OTT_EPISODES("OTT Episodes", "16:9"),
    SHORT_FILMS("Short Films", "16:9"),
    MICRO_DRAMAS("Micro Dramas", "9:16"),
    ROMANTIC_CONTENT("Romantic Content", "16:9"),
    THRILLER_CONTENT("Thriller Content", "16:9"),
    ACTION_CONTENT("Action Content", "16:9"),
    ANIMATION("Animation", "16:9"),
    DOCUMENTARIES("Documentaries", "16:9"),
    MUSIC_VIDEOS("Music Videos", "16:9"),
    EDUCATIONAL_CONTENT("Educational Content", "16:9"),
    PROMOTIONAL_CONTENT("Promotional Content", "9:16")
}

data class AdultContentComplianceRequest(
    val viewerAgeVerified18Plus: Boolean,
    val performerIdentityAndAgeVerified: Boolean,
    val explicitInformedConsentDocumented: Boolean,
    val contentRightsDocumented: Boolean,
    val involvesMinorOrAmbiguousAge: Boolean,
    val involvesNonConsensualDeepfakeOrImagery: Boolean,
    val requestsExplicitPornography: Boolean,
    val ownerLegalSignOff: Boolean
)

data class ComplianceDecision(
    val permitted: Boolean,
    val status: CeoTaskStatus,
    val reasons: List<String>
)

/**
 * Strict legal & safety compliance gate for the restricted-access 18+ department.
 * Hard-blocks minors/ambiguous age, non-consensual imagery/deepfakes, and explicit pornography.
 */
object AdultContentComplianceGate {
    fun evaluate(req: AdultContentComplianceRequest): ComplianceDecision {
        val blockers = mutableListOf<String>()
        if (req.involvesMinorOrAmbiguousAge) {
            blockers += "HARD_BLOCK: Minors or ambiguous-age participants are strictly prohibited."
        }
        if (req.involvesNonConsensualDeepfakeOrImagery) {
            blockers += "HARD_BLOCK: Non-consensual intimate imagery or sexual deepfakes of real people are prohibited."
        }
        if (req.requestsExplicitPornography) {
            blockers += "HARD_BLOCK: Automated explicit pornographic video generation or distribution is disabled."
        }
        if (!req.viewerAgeVerified18Plus) {
            blockers += "Strict 18+ access verification required."
        }
        if (!req.performerIdentityAndAgeVerified) {
            blockers += "Adult performer identity and age verification required."
        }
        if (!req.explicitInformedConsentDocumented) {
            blockers += "Explicit informed consent documentation required."
        }
        if (!req.contentRightsDocumented) {
            blockers += "Documented content rights required."
        }
        if (!req.ownerLegalSignOff) {
            blockers += "Owner legal compliance sign-off required before publication."
        }

        return if (blockers.isEmpty()) {
            ComplianceDecision(
                permitted = true,
                status = CeoTaskStatus.OWNER_SETUP_REQUIRED,
                reasons = listOf("Compliant non-explicit 18+ romantic concept cleared pending live age-gate & platform review.")
            )
        } else {
            val hardBlocked = req.involvesMinorOrAmbiguousAge ||
                req.involvesNonConsensualDeepfakeOrImagery ||
                req.requestsExplicitPornography
            ComplianceDecision(
                permitted = false,
                status = if (hardBlocked) CeoTaskStatus.BLOCKED else CeoTaskStatus.OWNER_SETUP_REQUIRED,
                reasons = blockers
            )
        }
    }
}

data class MarketingActionRequest(
    val usesOfficialApiOrOAuth: Boolean,
    val postsLast24Hours: Int,
    val maxPostsPer24Hours: Int = 5,
    val includesPaidSpendInr: Double = 0.0,
    val ownerApprovedPaidSpend: Boolean = false,
    val usesFakeAccountsOrReviews: Boolean = false,
    val isUnauthorizedBulkMessaging: Boolean = false
)

/**
 * Policy & zero-cost guard for Global Marketing and Social Media promotion.
 */
object GlobalMarketingComplianceGuard {
    fun evaluate(req: MarketingActionRequest): ComplianceDecision {
        val blockers = mutableListOf<String>()
        if (req.usesFakeAccountsOrReviews) {
            blockers += "HARD_BLOCK: Fake accounts, fake followers, or fake reviews are prohibited."
        }
        if (req.isUnauthorizedBulkMessaging) {
            blockers += "HARD_BLOCK: Unauthorized bulk messaging/spam is prohibited."
        }
        if (req.includesPaidSpendInr > 0.0 && !req.ownerApprovedPaidSpend) {
            blockers += "ZERO_COST_CAP = ₹0.00: Paid ad spend (₹${req.includesPaidSpendInr}) requires explicit Owner approval."
        }
        if (!req.usesOfficialApiOrOAuth) {
            blockers += "Official platform API and authorized OAuth connection required."
        }
        if (req.postsLast24Hours >= req.maxPostsPer24Hours) {
            blockers += "Frequency limit reached (${req.postsLast24Hours}/${req.maxPostsPer24Hours} in 24h)."
        }

        return if (blockers.isEmpty()) {
            ComplianceDecision(
                permitted = true,
                status = CeoTaskStatus.CONFIGURED,
                reasons = listOf("Authorized organic marketing action cleared within rate limits and ₹0.00 cap.")
            )
        } else {
            val hardBlocked = req.usesFakeAccountsOrReviews || req.isUnauthorizedBulkMessaging
            ComplianceDecision(
                permitted = false,
                status = if (hardBlocked) CeoTaskStatus.BLOCKED else CeoTaskStatus.OWNER_SETUP_REQUIRED,
                reasons = blockers
            )
        }
    }
}

/**
 * Tracked autonomous production project record with honest task-derived progress percentage.
 */
data class AutonomousProjectRecord(
    val projectId: String,
    val title: String,
    val department: ProductionDepartment,
    val status: CeoTaskStatus,
    val assignedEngineers: List<Int>,
    val currentStage: String,
    val completedTasks: Int,
    val totalTasks: Int,
    val checkpointFile: String,
    val outputFiles: List<String>,
    val validationSummary: String,
    val blockers: List<String>,
    val costInr: Double = 0.0,
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val progressPercent: Int
        get() = if (totalTasks <= 0) 0 else ((completedTasks.coerceIn(0, totalTasks) * 100) / totalTasks)
}

/**
 * File-backed autonomous project queue store (never mutates Room Database v40 schema).
 */
class AutonomousProjectQueueStore(private val queueDir: File) {
    private val queueFile = File(queueDir, "autonomous_project_queue.json")

    init {
        queueDir.mkdirs()
    }

    fun saveProject(record: AutonomousProjectRecord): File {
        val current = loadAll().filterNot { it.projectId == record.projectId }.toMutableList()
        current.add(0, record)
        val arr = JSONArray()
        current.forEach { p ->
            arr.put(JSONObject().apply {
                put("projectId", p.projectId)
                put("title", p.title)
                put("department", p.department.name)
                put("status", p.status.name)
                put("assignedEngineers", JSONArray(p.assignedEngineers))
                put("currentStage", p.currentStage)
                put("completedTasks", p.completedTasks)
                put("totalTasks", p.totalTasks)
                put("progressPercent", p.progressPercent)
                put("checkpointFile", p.checkpointFile)
                put("outputFiles", JSONArray(p.outputFiles))
                put("validationSummary", p.validationSummary)
                put("blockers", JSONArray(p.blockers))
                put("costInr", p.costInr)
                put("updatedAtMs", p.updatedAtMs)
            })
        }
        queueFile.writeText(JSONObject().put("projects", arr).toString(2), Charsets.UTF_8)
        return queueFile
    }

    fun loadAll(): List<AutonomousProjectRecord> {
        if (!queueFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONObject(queueFile.readText(Charsets.UTF_8)).optJSONArray("projects") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val dept = runCatching { ProductionDepartment.valueOf(o.optString("department")) }
                        .getOrDefault(ProductionDepartment.SHORT_FILMS)
                    val status = runCatching { CeoTaskStatus.valueOf(o.optString("status")) }
                        .getOrDefault(CeoTaskStatus.NOT_STARTED)
                    val engArr = o.optJSONArray("assignedEngineers") ?: JSONArray()
                    val engs = (0 until engArr.length()).map { engArr.optInt(it) }
                    val outArr = o.optJSONArray("outputFiles") ?: JSONArray()
                    val outs = (0 until outArr.length()).map { outArr.optString(it) }
                    val blkArr = o.optJSONArray("blockers") ?: JSONArray()
                    val blks = (0 until blkArr.length()).map { blkArr.optString(it) }
                    add(
                        AutonomousProjectRecord(
                            projectId = o.optString("projectId"),
                            title = o.optString("title"),
                            department = dept,
                            status = status,
                            assignedEngineers = engs,
                            currentStage = o.optString("currentStage"),
                            completedTasks = o.optInt("completedTasks"),
                            totalTasks = o.optInt("totalTasks"),
                            checkpointFile = o.optString("checkpointFile"),
                            outputFiles = outs,
                            validationSummary = o.optString("validationSummary"),
                            blockers = blks,
                            costInr = o.optDouble("costInr", 0.0),
                            updatedAtMs = o.optLong("updatedAtMs", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
