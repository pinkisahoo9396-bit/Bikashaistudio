package com.example.globalstudio

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class ResourceSelectionDecision(
    val allowed: Boolean,
    val selectedResource: FreeResourceEntry?,
    val reason: String
)

/**
 * Autonomous resource selector, chunked-job checkpoint engine, fallback switcher,
 * and honest SELF_RESOURCEFUL_AI_STATUS.json reporter.
 */
object SelfResourcefulAiEngine {

    /** Strict ₹0.00 guard: blocks any paid or card-required resource unless Owner explicitly allows. */
    fun evaluateSelection(
        requested: FreeResourceEntry,
        ownerApprovedCard: Boolean = false
    ): ResourceSelectionDecision {
        if (requested.requiresPaymentCard && !ownerApprovedCard) {
            val fallback = SelfResourcefulResourceCatalog.byId(requested.fallbackResourceId)
            return if (fallback != null && !fallback.requiresPaymentCard) {
                ResourceSelectionDecision(
                    allowed = false,
                    selectedResource = fallback,
                    reason = "${requested.name} requires a payment card (blocked by ₹0.00 cap). Safe free alternative: ${fallback.name}."
                )
            } else {
                ResourceSelectionDecision(
                    allowed = false,
                    selectedResource = null,
                    reason = "${requested.name} requires a payment card and no card-free fallback exists."
                )
            }
        }
        return ResourceSelectionDecision(
            allowed = true,
            selectedResource = requested,
            reason = "${requested.name} allowed under ₹0.00 cap (${requested.accessStatus.label})."
        )
    }

    fun nextChunkStep(job: ResourceJobCheckpoint): ResourceJobCheckpoint {
        if (job.status == CheckpointJobStatus.COMPLETED || job.status == CheckpointJobStatus.BLOCKED_NO_FREE_RESOURCE) {
            return job
        }
        val nextCompleted = (job.completedChunks + 1).coerceAtMost(job.totalChunks)
        val done = nextCompleted >= job.totalChunks
        return job.copy(
            completedChunks = nextCompleted,
            status = if (done) CheckpointJobStatus.COMPLETED else CheckpointJobStatus.CHECKPOINT_SAVED,
            lastError = null,
            updatedAtMs = System.currentTimeMillis()
        )
    }

    fun failAndSwitchFallback(job: ResourceJobCheckpoint, errorReason: String): ResourceJobCheckpoint {
        val current = SelfResourcefulResourceCatalog.byId(job.resourceId)
        val fallback = SelfResourcefulResourceCatalog.byId(current?.fallbackResourceId)
        val attempts = job.recoveryAttempts + 1
        return if (fallback != null && !fallback.requiresPaymentCard) {
            job.copy(
                resourceId = fallback.id,
                status = CheckpointJobStatus.SWITCHED_TO_FALLBACK,
                lastError = "${errorReason.trim()} → Switched to ${fallback.name}",
                recoveryAttempts = attempts,
                updatedAtMs = System.currentTimeMillis()
            )
        } else {
            job.copy(
                status = CheckpointJobStatus.BLOCKED_NO_FREE_RESOURCE,
                lastError = "${errorReason.trim()} (No verified card-free fallback remaining)",
                recoveryAttempts = attempts,
                updatedAtMs = System.currentTimeMillis()
            )
        }
    }

    fun buildStatusJson(
        jobs: List<ResourceJobCheckpoint>,
        verifiedRevenueInr: Double = 0.0,
        actualExpensesInr: Double = 0.0,
        apkBuildStatus: String = "DEBUG_APK_CONFIGURED_SEE_MISSION72_MANIFEST",
        filmProductionStatus: String = "MISSION_69_ASSET_EMBEDDED_ACCEPTANCE_PENDING",
        ottReadiness: String = "PAABXSTREEM_LOCAL_UI_READY_EXTERNAL_HTTPS_PENDING"
    ): JSONObject {
        val resourcesArr = JSONArray()
        SelfResourcefulResourceCatalog.ALL_RESOURCES.forEach { r ->
            resourcesArr.put(JSONObject().apply {
                put("id", r.id)
                put("name", r.name)
                put("category", r.category.name)
                put("quota", r.quotaSummary)
                put("limitations", r.limitations)
                put("access_status", r.accessStatus.name)
                put("requires_payment_card", r.requiresPaymentCard)
                put("verified_live_access", r.verifiedLiveAccess)
                put("fallback_id", r.fallbackResourceId ?: JSONObject.NULL)
                put("documentation_url", r.documentationUrl)
            })
        }
        val activeJobs = jobs.count {
            it.status == CheckpointJobStatus.QUEUED ||
                it.status == CheckpointJobStatus.RUNNING ||
                it.status == CheckpointJobStatus.CHECKPOINT_SAVED ||
                it.status == CheckpointJobStatus.SWITCHED_TO_FALLBACK
        }
        val completedJobs = jobs.count { it.status == CheckpointJobStatus.COMPLETED }
        val failedJobs = jobs.count { it.status == CheckpointJobStatus.BLOCKED_NO_FREE_RESOURCE }
        val totalRecovery = jobs.sumOf { it.recoveryAttempts }
        val verifiedLocalCount = SelfResourcefulResourceCatalog.ALL_RESOURCES.count { it.verifiedLiveAccess }

        return JSONObject().apply {
            put("mission", "SUPREME_AUTONOMOUS_SELF_RESOURCEFUL_AI_SYSTEM")
            put("zero_cost_cap_inr", SelfResourceConstants.ZERO_COST_CAP_INR)
            put("no_paid_billing", true)
            put("no_unauthorized_access", true)
            put("available_free_resources_count", SelfResourcefulResourceCatalog.ALL_RESOURCES.size)
            put("available_free_resources", resourcesArr)
            put("verified_resource_access_count", verifiedLocalCount)
            put("verified_resource_access_note", "Only on-device Media3/FFmpeg/local storage verified in-app; external cloud accounts require Owner auth.")
            put("active_jobs", activeJobs)
            put("completed_tasks", completedJobs)
            put("failed_tasks", failedJobs)
            put("recovery_attempts", totalRecovery)
            put("gpu_availability", "NO_DEDICATED_GPU_FREE_TIER_ONLY_HF_5MIN_KAGGLE_30H_COLAB_BEST_EFFORT")
            put("storage_availability", "LOCAL_DEVICE_READY_FIREBASE_SPARK_5GB_US_ONLY_R2_CARD_BLOCKED")
            put("apk_build_status", apkBuildStatus)
            put("film_production_status", filmProductionStatus)
            put("mission_69_accepted", false)
            put("ott_readiness", ottReadiness)
            put("actual_revenue_inr", verifiedRevenueInr)
            put("actual_expenses_inr", actualExpensesInr)
            put("owner_setup_requirements", JSONArray(listOf(
                "Sign in to Hugging Face / Kaggle / Colab if using external free GPU jobs",
                "Verify Mission 69 MP4 playback & Gallery export in AI Studio Streaming Emulator or Android device",
                "Authorize Firebase Test Lab Spark runs if cloud device matrix testing is desired",
                "Provide authorized HTTPS streaming URLs, KYC/consent docs, and legal review before OTT/18+ distribution",
                "Approve explicitly before adding any payment card (e.g., Cloudflare R2) or paid tier"
            )))
            put("remaining_blockers", JSONArray(listOf(
                "No physical Android device or ADB emulator bridge available inside build container",
                "Unlimited global OTT streaming & unlimited AI video GPU are not possible at ₹0.00",
                "Expert legal review required under India IT Act 67A before any 18+/uncut commercial release",
                "Zero verified paying OTT customers yet (₹10,00,000/month is a goal, not guaranteed revenue)"
            )))
        }
    }
}

class SelfResourcefulRepository(
    private val baseDir: File
) {
    constructor(context: Context) : this(File(context.filesDir, SelfResourceConstants.STORE_DIR_NAME))

    private val lock = Any()
    private val jobsFile get() = File(baseDir, "job_checkpoints.json")

    private fun ensureDir() {
        if (!baseDir.exists()) baseDir.mkdirs()
    }

    fun loadJobs(): List<ResourceJobCheckpoint> = synchronized(lock) {
        if (!jobsFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(jobsFile.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val status = runCatching { CheckpointJobStatus.valueOf(o.optString("status")) }
                    .getOrDefault(CheckpointJobStatus.QUEUED)
                ResourceJobCheckpoint(
                    jobId = o.optString("jobId"),
                    title = o.optString("title"),
                    resourceId = o.optString("resourceId"),
                    totalChunks = o.optInt("totalChunks", 1).coerceAtLeast(1),
                    completedChunks = o.optInt("completedChunks", 0).coerceAtLeast(0),
                    status = status,
                    lastError = o.optString("lastError").takeIf { it.isNotBlank() && it != "null" },
                    recoveryAttempts = o.optInt("recoveryAttempts", 0).coerceAtLeast(0),
                    updatedAtMs = o.optLong("updatedAtMs", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun createChunkedJob(title: String, resourceId: String, totalChunks: Int): Result<ResourceJobCheckpoint> =
        synchronized(lock) {
            val clean = title.trim()
            if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Job title is required."))
            val resource = SelfResourcefulResourceCatalog.byId(resourceId)
                ?: return Result.failure(IllegalArgumentException("Unknown resource: $resourceId"))
            val decision = SelfResourcefulAiEngine.evaluateSelection(resource)
            val chosen = decision.selectedResource
                ?: return Result.failure(IllegalStateException(decision.reason))
            val job = ResourceJobCheckpoint(
                jobId = "srj_${UUID.randomUUID().toString().take(8)}",
                title = clean,
                resourceId = chosen.id,
                totalChunks = totalChunks.coerceIn(1, 50),
                completedChunks = 0,
                status = if (decision.allowed) CheckpointJobStatus.QUEUED else CheckpointJobStatus.SWITCHED_TO_FALLBACK,
                lastError = if (decision.allowed) null else decision.reason
            )
            saveJobs(loadJobs() + job)
            Result.success(job)
        }

    fun advanceJob(jobId: String): Result<ResourceJobCheckpoint> = synchronized(lock) {
        val all = loadJobs()
        val found = all.firstOrNull { it.jobId == jobId }
            ?: return Result.failure(IllegalArgumentException("Job not found: $jobId"))
        val updated = SelfResourcefulAiEngine.nextChunkStep(found)
        saveJobs(all.map { if (it.jobId == jobId) updated else it })
        Result.success(updated)
    }

    fun recoverWithFallback(jobId: String, errorReason: String): Result<ResourceJobCheckpoint> = synchronized(lock) {
        val all = loadJobs()
        val found = all.firstOrNull { it.jobId == jobId }
            ?: return Result.failure(IllegalArgumentException("Job not found: $jobId"))
        val updated = SelfResourcefulAiEngine.failAndSwitchFallback(found, errorReason)
        saveJobs(all.map { if (it.jobId == jobId) updated else it })
        Result.success(updated)
    }

    fun deleteJob(jobId: String): Boolean = synchronized(lock) {
        val all = loadJobs()
        val remaining = all.filterNot { it.jobId == jobId }
        if (remaining.size == all.size) return false
        saveJobs(remaining)
        true
    }

    fun exportStatusReport(verifiedRevenueInr: Double = 0.0, actualExpensesInr: Double = 0.0): File =
        synchronized(lock) {
            ensureDir()
            val out = File(baseDir, SelfResourceConstants.STATUS_FILE_NAME)
            val tmp = File(baseDir, "${out.name}.tmp")
            val json = SelfResourcefulAiEngine.buildStatusJson(
                jobs = loadJobs(),
                verifiedRevenueInr = verifiedRevenueInr,
                actualExpensesInr = actualExpensesInr
            )
            tmp.writeText(json.toString(2))
            if (!tmp.renameTo(out)) {
                out.writeText(json.toString(2))
                tmp.delete()
            }
            out
        }

    private fun saveJobs(jobs: List<ResourceJobCheckpoint>) {
        ensureDir()
        val arr = JSONArray()
        jobs.forEach { j ->
            arr.put(JSONObject().apply {
                put("jobId", j.jobId)
                put("title", j.title)
                put("resourceId", j.resourceId)
                put("totalChunks", j.totalChunks)
                put("completedChunks", j.completedChunks)
                put("status", j.status.name)
                if (j.lastError != null) put("lastError", j.lastError)
                put("recoveryAttempts", j.recoveryAttempts)
                put("updatedAtMs", j.updatedAtMs)
            })
        }
        val tmp = File(baseDir, "${jobsFile.name}.tmp")
        tmp.writeText(arr.toString(2))
        if (!tmp.renameTo(jobsFile)) {
            jobsFile.writeText(arr.toString(2))
            tmp.delete()
        }
    }
}
