package com.example.director

import com.example.data.local.ProductionTaskEntity

/**
 * Module 10: Autonomous Error Recovery.
 *
 * Classifies task errors safely without exposing credentials, respects rate limits, enforces
 * configured retry caps, preserves previously completed artifacts, and reports unresolved failures.
 */
class AutonomousErrorRecoveryEngine {

    private val secretPatterns = listOf(
        Regex("AIza[0-9A-Za-z\\-_]{10,}"),
        Regex("sk-[0-9A-Za-z\\-_]{10,}"),
        Regex("Bearer\\s+[0-9A-Za-z.\\-_]+", RegexOption.IGNORE_CASE),
        Regex("api[_-]?key\\s*[:=]\\s*\\S+", RegexOption.IGNORE_CASE)
    )

    fun sanitizeErrorMessage(raw: String?): String {
        val nonNull = raw?.takeIf { it.isNotBlank() } ?: return "Operation failed with no diagnostic detail."
        var sanitized = nonNull
        secretPatterns.forEach { regex ->
            sanitized = sanitized.replace(regex, "[REDACTED_CREDENTIAL]")
        }
        return sanitized.take(300)
    }

    fun classifyError(errorMessage: String?, providerBlockedReason: String? = null): FailureCategory {
        val text = (providerBlockedReason ?: errorMessage ?: "").lowercase()
        return when {
            text.contains("cancel") -> FailureCategory.CANCELLED
            text.contains("429") || text.contains("rate limit") || text.contains("quota") -> FailureCategory.RATE_LIMITED
            text.contains("timeout") || text.contains("timed out") || text.contains("network") || text.contains("unavailable") -> FailureCategory.TRANSIENT_NETWORK
            text.contains("api key") || text.contains("unconfigured") || text.contains("credential") || text.contains("401") || text.contains("403") -> FailureCategory.MISSING_CREDENTIALS
            text.contains("unsupported") || text.contains("does not support") -> FailureCategory.UNSUPPORTED_PROVIDER
            text.contains("locked") -> FailureCategory.LOCKED_ASSET_CONFLICT
            text.contains("mediacodec") || text.contains("codec") || text.contains("muxer") -> FailureCategory.RENDER_CODEC_UNAVAILABLE
            text.contains("blocked") || text.contains("missing") -> FailureCategory.VALIDATION_BLOCKED
            else -> FailureCategory.UNKNOWN
        }
    }

    fun assessRecovery(
        task: ProductionTaskEntity,
        rawError: String?,
        completedTasksCount: Int,
        nowMs: Long = System.currentTimeMillis()
    ): ErrorRecoveryAssessment {
        val safeMsg = sanitizeErrorMessage(rawError)
        val category = classifyError(safeMsg)

        val retryEligibleByCategory = when (category) {
            FailureCategory.TRANSIENT_NETWORK,
            FailureCategory.RATE_LIMITED,
            FailureCategory.UNKNOWN -> true
            FailureCategory.MISSING_CREDENTIALS,
            FailureCategory.UNSUPPORTED_PROVIDER,
            FailureCategory.LOCKED_ASSET_CONFLICT,
            FailureCategory.RENDER_CODEC_UNAVAILABLE,
            FailureCategory.VALIDATION_BLOCKED,
            FailureCategory.CANCELLED -> false
        }

        val withinRetryBudget = task.retryCount < task.maxRetries
        val rateLimitWaitMs = if (category == FailureCategory.RATE_LIMITED) {
            val remaining = (task.rateLimitResetAtMs - nowMs).coerceAtLeast(5_000L)
            remaining.coerceAtMost(60_000L)
        } else {
            val backoffMultiplier = 1L shl task.retryCount.coerceAtMost(4)
            1_000L * backoffMultiplier
        }

        val shouldRetry = retryEligibleByCategory && withinRetryBudget
        val guidance = when (category) {
            FailureCategory.MISSING_CREDENTIALS -> "Configure a verified backend endpoint or Firebase AI Logic authentication before retrying."
            FailureCategory.UNSUPPORTED_PROVIDER -> "Approve switching to a compatible provider or adjust resolution/duration."
            FailureCategory.LOCKED_ASSET_CONFLICT -> "Unlock the protected creative asset in Approvals & Locks before regenerating."
            FailureCategory.RENDER_CODEC_UNAVAILABLE -> "Device hardware video encoder unavailable for selected preset; use a supported codec or test on hardware device."
            FailureCategory.RATE_LIMITED -> if (shouldRetry) "Provider rate limit reached. Scheduled automatic cooldown retry." else "Max retries exhausted under rate limit. Pause and resume later."
            FailureCategory.TRANSIENT_NETWORK -> if (shouldRetry) "Transient error captured. Eligible for bounded retry." else "Max retries (${task.maxRetries}) exhausted; manual review required."
            FailureCategory.VALIDATION_BLOCKED -> "Resolve prerequisite missing data or QC blockers before continuing."
            FailureCategory.CANCELLED -> "Task cancelled by user."
            FailureCategory.UNKNOWN -> if (shouldRetry) "Retry attempt ${task.retryCount + 1}/${task.maxRetries} permitted." else "Max retries (${task.maxRetries}) reached; unresolved failure logged."
        }

        return ErrorRecoveryAssessment(
            taskId = task.taskId,
            category = category,
            safeErrorMessage = safeMsg,
            shouldRetry = shouldRetry,
            nextRetryDelayMs = rateLimitWaitMs,
            preservedCompletedTasksCount = completedTasksCount,
            resolutionGuidance = guidance
        )
    }
}
