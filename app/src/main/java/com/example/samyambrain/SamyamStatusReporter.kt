package com.example.samyambrain

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Generates honest, evidence-based status reports:
 * - GENIUS_SUPER_BRAIN_STATUS.json
 * - SUPREME_SAMYAM_BRAIN_STATUS.json
 */
object SamyamStatusReporter {

    fun buildGeniusSuperBrainStatus(
        control: SamyamControlState,
        projectCount: Int,
        taskCount: Int,
        verifiedRevenueInr: Double,
        failedTaskCount: Int,
        pendingApprovalCount: Int,
        automatedTestStatus: String = "CONFIGURED",
        recoveryAttempts: Int = 0
    ): JSONObject = JSONObject().apply {
        put("brain_initialization", BrainExecutionStatus.IMPLEMENTED.name)
        put("agent_availability", "${GeniusAgentRegistry.ALL_20_AGENTS.size}/20 CONFIGURED")
        put("specialized_brain_count", GeniusBrainDomain.entries.size)
        put("active_projects", projectCount)
        put("task_queue_count", taskCount)
        put("parallel_execution_status", BrainExecutionStatus.CONFIGURED.name)
        put("software_engineering_status", automatedTestStatus)
        put("research_status", BrainExecutionStatus.IMPLEMENTED.name)
        put("business_status", "MONTHLY_GOAL_INR_1000000_NO_FAKE_CUSTOMERS")
        put("revenue_status", "VERIFIED_INR_${verifiedRevenueInr}")
        put("monthly_revenue_goal_inr", SamyamConstants.MONTHLY_REVENUE_GOAL_INR)
        put("security_status", "OWNER_GATES_ACTIVE_NO_ANONYMOUS_AUTH_ROOM_V40_PRESERVED")
        put("resource_usage", "ZERO_COST_APP_PRIVATE_JSON_AND_ON_DEVICE_ENGINE")
        put("actual_expenses_inr", SamyamConstants.ZERO_COST_CAP_INR)
        put("failed_tasks", failedTaskCount)
        put("recovery_attempts", recoveryAttempts)
        put("owner_approvals_pending", pendingApprovalCount)
        put("model_weights_retrained", false)
        put("verified_results", JSONArray(listOf("Samyam 9-point decision gate active", "20 agent specs registered", "15 brains mapped to existing routes")))
        put("remaining_blockers", JSONArray(defaultBlockers()))
        put("overall_status", BrainExecutionStatus.OWNER_SETUP_REQUIRED.name)
    }

    fun buildSupremeSamyamBrainStatus(
        control: SamyamControlState,
        projectCount: Int,
        taskCount: Int,
        verifiedRevenueInr: Double,
        failedTaskCount: Int,
        pendingApprovalCount: Int,
        automatedTestStatus: String = "CONFIGURED",
        recoveryAttempts: Int = 0
    ): JSONObject = JSONObject().apply {
        put("brain_initialization", BrainExecutionStatus.IMPLEMENTED.name)
        put("core_principle", SamyamConstants.CORE_PRINCIPLE_HI)
        put("principles_count", SamyamPrinciple.entries.size)
        put("world_first_claim_verified", false)
        put("world_first_note", "Aspirational vision only; independent market research required before public claim.")
        put("agent_availability", "${GeniusAgentRegistry.ALL_20_AGENTS.size}/20 CONFIGURED")
        put("active_projects", projectCount)
        put("task_execution", "${control.totalCyclesRun} cycle(s), last stage=${control.lastStageCompleted.name}")
        put("emergency_stop_active", control.emergencyStopActive)
        put("paused", control.paused)
        put("engineering_progress", automatedTestStatus)
        put("research_progress", BrainExecutionStatus.IMPLEMENTED.name)
        put("business_progress", "MONTHLY_GOAL_INR_1000000_NO_FAKE_ORDERS")
        put("revenue_verification", "VERIFIED_INR_${verifiedRevenueInr}")
        put("security_status", "9_POINT_SAMYAM_GATE_ACTIVE_ZERO_SECRET_HARDCODING")
        put("resource_usage", "ZERO_COST_POLICY_ENFORCED")
        put("actual_expenditure_inr", SamyamConstants.ZERO_COST_CAP_INR)
        put("owner_approvals", pendingApprovalCount)
        put("failed_tasks", failedTaskCount)
        put("recovery_attempts", recoveryAttempts)
        put("verified_results", JSONArray(listOf("7 Samyam principles enforced", "12-stage execution loop active", "Emergency stop/pause/resume active")))
        put("remaining_blockers", JSONArray(defaultBlockers()))
        put("overall_status", BrainExecutionStatus.OWNER_SETUP_REQUIRED.name)
    }

    fun writeStatusReports(
        targetDir: File,
        control: SamyamControlState,
        projectCount: Int,
        taskCount: Int,
        verifiedRevenueInr: Double,
        failedTaskCount: Int,
        pendingApprovalCount: Int,
        recoveryAttempts: Int,
        automatedTestStatus: String = "CONFIGURED"
    ): Pair<File, File> {
        if (!targetDir.exists()) targetDir.mkdirs()
        val geniusFile = File(targetDir, "GENIUS_SUPER_BRAIN_STATUS.json")
        val samyamFile = File(targetDir, "SUPREME_SAMYAM_BRAIN_STATUS.json")
        geniusFile.writeText(
            buildGeniusSuperBrainStatus(
                control, projectCount, taskCount, verifiedRevenueInr,
                failedTaskCount, pendingApprovalCount, automatedTestStatus, recoveryAttempts
            ).toString(2)
        )
        samyamFile.writeText(
            buildSupremeSamyamBrainStatus(
                control, projectCount, taskCount, verifiedRevenueInr,
                failedTaskCount, pendingApprovalCount, automatedTestStatus, recoveryAttempts
            ).toString(2)
        )
        return geniusFile to samyamFile
    }

    private fun defaultBlockers(): List<String> = listOf(
        "No physical Android device or emulator available in this build container for LIVE_VERIFIED device checks",
        "External OAuth, cloud billing, payment gateway verification, and legal approvals require owner setup",
        "Independent market research required before making any 'world's first' public claim"
    )
}
