package com.example.globalstudio

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Thread-safe app-private JSON store for Global Entertainment Hub production orders.
 * Never modifies or resets Room DB v40 or existing Modules 1–69.
 */
class GlobalEntertainmentRepository(
    private val baseDir: File
) {
    constructor(context: Context) : this(File(context.filesDir, GlobalStudioConstants.STORE_DIR_NAME))

    private val lock = Any()
    private val ordersFile get() = File(baseDir, "production_orders.json")

    private fun ensureDir() {
        if (!baseDir.exists()) baseDir.mkdirs()
    }

    fun loadOrders(): List<AutonomousProductionOrder> = synchronized(lock) {
        if (!ordersFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(ordersFile.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val dept = runCatching { ProductionDepartment.valueOf(o.optString("department")) }.getOrNull()
                    ?: return@mapNotNull null
                val stage = runCatching { FilmPipelineStage.valueOf(o.optString("currentStage")) }
                    .getOrDefault(FilmPipelineStage.CONCEPT_STORY)
                val langsArr = o.optJSONArray("targetLanguages") ?: JSONArray()
                val langs = (0 until langsArr.length()).mapNotNull { langsArr.optString(it).takeIf(String::isNotBlank) }
                AutonomousProductionOrder(
                    orderId = o.optString("orderId"),
                    title = o.optString("title"),
                    department = dept,
                    primaryLanguage = o.optString("primaryLanguage", "hi"),
                    targetLanguages = langs.ifEmpty { listOf("hi", "en", "or") },
                    currentStage = stage,
                    targetDivision = o.optString("targetDivision", dept.targetDivision),
                    consentAttestationId = o.optString("consentAttestationId"),
                    adultVerifiedOnly = o.optBoolean("adultVerifiedOnly", false),
                    legalReviewCompleted = o.optBoolean("legalReviewCompleted", false),
                    estimatedCostInr = o.optDouble("estimatedCostInr", 0.0),
                    blockedReason = o.optString("blockedReason").takeIf { it.isNotBlank() && it != "null" },
                    createdAtMs = o.optLong("createdAtMs", 0L),
                    updatedAtMs = o.optLong("updatedAtMs", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun createProductionOrder(
        title: String,
        department: ProductionDepartment,
        primaryLanguage: String = "hi",
        consentAttestationId: String = "",
        adultVerifiedOnly: Boolean = false,
        estimatedCostInr: Double = 0.0
    ): Result<AutonomousProductionOrder> = synchronized(lock) {
        val gate = GlobalEntertainmentComplianceGate.validateProductionOrder(
            title = title,
            department = department,
            consentAttestationId = consentAttestationId,
            adultVerifiedOnly = adultVerifiedOnly,
            estimatedCostInr = estimatedCostInr
        )
        if (!gate.allowed) {
            return Result.failure(IllegalArgumentException(gate.reason))
        }
        val now = System.currentTimeMillis()
        val order = AutonomousProductionOrder(
            orderId = "ge_${UUID.randomUUID().toString().take(8)}",
            title = title.trim(),
            department = department,
            primaryLanguage = primaryLanguage.trim().ifBlank { "hi" },
            targetLanguages = listOf("hi", "en", "or"),
            currentStage = FilmPipelineStage.CONCEPT_STORY,
            targetDivision = department.targetDivision,
            consentAttestationId = consentAttestationId.trim(),
            adultVerifiedOnly = adultVerifiedOnly,
            legalReviewCompleted = false,
            estimatedCostInr = estimatedCostInr,
            blockedReason = if (gate.requiresOwnerApproval) gate.reason else null,
            createdAtMs = now,
            updatedAtMs = now
        )
        saveOrders(loadOrders() + order)
        Result.success(order)
    }

    fun advanceOrderStage(
        orderId: String,
        hasFreeGpuReady: Boolean = false,
        hasDeviceVerified: Boolean = false
    ): Result<AutonomousProductionOrder> = synchronized(lock) {
        val all = loadOrders()
        val target = all.firstOrNull { it.orderId == orderId }
            ?: return Result.failure(IllegalArgumentException("Order not found: $orderId"))
        val stages = FilmPipelineStage.entries
        val nextIdx = (stages.indexOf(target.currentStage) + 1)
        if (nextIdx >= stages.size) {
            return Result.failure(IllegalStateException("Already at final Stage 14 (OTT Release Preparation)."))
        }
        val nextStage = stages[nextIdx]
        val gate = GlobalEntertainmentComplianceGate.evaluateStageAdvancement(
            order = target,
            nextStage = nextStage,
            hasFreeGpuReady = hasFreeGpuReady,
            hasDeviceVerified = hasDeviceVerified
        )
        if (!gate.allowed) {
            val flagged = target.copy(blockedReason = gate.reason, updatedAtMs = System.currentTimeMillis())
            saveOrders(all.map { if (it.orderId == orderId) flagged else it })
            return Result.failure(IllegalStateException(gate.reason))
        }
        val updated = target.copy(
            currentStage = nextStage,
            blockedReason = null,
            updatedAtMs = System.currentTimeMillis()
        )
        saveOrders(all.map { if (it.orderId == orderId) updated else it })
        Result.success(updated)
    }

    fun deleteOrder(orderId: String): Boolean = synchronized(lock) {
        val all = loadOrders()
        val remaining = all.filterNot { it.orderId == orderId }
        if (remaining.size == all.size) return false
        saveOrders(remaining)
        true
    }

    private fun saveOrders(orders: List<AutonomousProductionOrder>) {
        ensureDir()
        val arr = JSONArray()
        orders.forEach { o ->
            arr.put(JSONObject().apply {
                put("orderId", o.orderId)
                put("title", o.title)
                put("department", o.department.name)
                put("primaryLanguage", o.primaryLanguage)
                put("targetLanguages", JSONArray(o.targetLanguages))
                put("currentStage", o.currentStage.name)
                put("targetDivision", o.targetDivision)
                put("consentAttestationId", o.consentAttestationId)
                put("adultVerifiedOnly", o.adultVerifiedOnly)
                put("legalReviewCompleted", o.legalReviewCompleted)
                put("estimatedCostInr", o.estimatedCostInr)
                if (o.blockedReason != null) put("blockedReason", o.blockedReason)
                put("createdAtMs", o.createdAtMs)
                put("updatedAtMs", o.updatedAtMs)
            })
        }
        val tmp = File(baseDir, "${ordersFile.name}.tmp")
        tmp.writeText(arr.toString(2))
        if (!tmp.renameTo(ordersFile)) {
            ordersFile.writeText(arr.toString(2))
            tmp.delete()
        }
    }
}
