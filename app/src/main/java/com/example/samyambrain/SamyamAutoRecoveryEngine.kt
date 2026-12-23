package com.example.samyambrain

/**
 * Automatic Stalled-Work Recovery Engine for Supreme Samyam Brain.
 *
 * Scans eligible queued tasks and automatically retries recoverable FAILED tasks
 * within bounded maxRetries and ₹0.00 cost cap.
 *
 * Hard Safety Rules:
 * - Honors Emergency Stop and Pause immediately (never bypasses Owner controls).
 * - Never auto-retries tasks awaiting Owner Approval (Level-3, billing, OAuth, legal, DB ops).
 * - Marks tasks exceeding maxRetries honestly as BLOCKED (never fakes completion).
 * - Leaves stale external Room IN_PROGRESS items untouched (only logs recovery recommendations).
 */
data class AutoRecoveryReport(
    val executed: Boolean,
    val blockedByOwnerControl: Boolean,
    val recoveredTaskIds: List<String> = emptyList(),
    val blockedMaxRetriesIds: List<String> = emptyList(),
    val skippedOwnerApprovalIds: List<String> = emptyList(),
    val staleTaskAgeThresholdMs: Long = DEFAULT_STALE_MS,
    val actualCostInr: Double = SamyamConstants.ZERO_COST_CAP_INR,
    val summaryHindi: String
) {
    companion object {
        const val DEFAULT_STALE_MS = 2L * 60L * 60L * 1000L
    }
}

object SamyamAutoRecoveryEngine {

    fun runAutoRecoverySweep(
        repository: SamyamAndGeniusRepository,
        nowMs: Long = System.currentTimeMillis(),
        staleThresholdMs: Long = AutoRecoveryReport.DEFAULT_STALE_MS
    ): AutoRecoveryReport {
        val control = repository.loadControlState()
        if (control.emergencyStopActive || control.paused) {
            val reason = if (control.emergencyStopActive) "Emergency Stop सक्रिय है" else "सिस्टम Pause है"
            repository.appendAudit(
                actor = "AG_20_RECOVERY",
                action = "AUTO_RECOVERY_SKIPPED",
                verdict = "PAUSE_FOR_OWNER_APPROVAL",
                detail = reason
            )
            return AutoRecoveryReport(
                executed = false,
                blockedByOwnerControl = true,
                summaryHindi = "स्वचालित रिकवरी रुकी: $reason।"
            )
        }

        val tasks = repository.loadTasks()
        val recovered = mutableListOf<String>()
        val blockedMax = mutableListOf<String>()
        val skippedOwner = mutableListOf<String>()

        tasks.forEach { task ->
            if (task.requiresOwnerApproval || task.status == BrainExecutionStatus.OWNER_SETUP_REQUIRED) {
                skippedOwner += task.taskId
                return@forEach
            }

            val isFailed = task.status == BrainExecutionStatus.FAILED
            val isStaleConfigured = task.status == BrainExecutionStatus.CONFIGURED &&
                task.updatedAtMs > 0L && (nowMs - task.updatedAtMs) >= staleThresholdMs

            if (!isFailed && !isStaleConfigured) return@forEach

            if (task.retryCount < task.maxRetries) {
                val res = repository.retryFailedTask(task.taskId)
                if (res.isSuccess) {
                    recovered += task.taskId
                }
            } else {
                repository.updateTaskStatus(
                    taskId = task.taskId,
                    newStatus = BrainExecutionStatus.BLOCKED,
                    detail = "Auto-recovery stopped: reached maxRetries (${task.maxRetries}). Owner review needed."
                )
                blockedMax += task.taskId
            }
        }

        val summaryHindi = when {
            recovered.isEmpty() && blockedMax.isEmpty() && skippedOwner.isEmpty() ->
                "कोई रुका हुआ कार्य नहीं मिला। सिस्टम सामान्य है (खर्च ₹0.00)।"
            else ->
                "ऑटो-रिकवरी पूर्ण: ${recovered.size} कार्य दोबारा शुरू हुए, ${blockedMax.size} अधिकतम प्रयास के बाद BLOCKED, ${skippedOwner.size} मालिक अनुमोदन हेतु प्रतीक्षारत (₹0.00)।"
        }

        repository.appendAudit(
            actor = "AG_20_RECOVERY",
            action = "AUTO_RECOVERY_SWEEP",
            verdict = "ALLOW",
            detail = "recovered=${recovered.size}, blockedMax=${blockedMax.size}, skippedOwner=${skippedOwner.size}"
        )

        return AutoRecoveryReport(
            executed = true,
            blockedByOwnerControl = false,
            recoveredTaskIds = recovered,
            blockedMaxRetriesIds = blockedMax,
            skippedOwnerApprovalIds = skippedOwner,
            summaryHindi = summaryHindi
        )
    }
}
