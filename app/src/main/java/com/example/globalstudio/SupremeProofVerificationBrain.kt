package com.example.globalstudio

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/**
 * Supreme Proof & Verification Brain.
 * Core Principle: NO EVIDENCE = NO SUCCESS CLAIM.
 * A task can receive LIVE_VERIFIED ONLY when all 6 mandatory gates pass.
 */
enum class VerificationGateStatus {
    PASS,
    CONFIRMED,
    AVAILABLE,
    PENDING,
    FAIL,
    NOT_AVAILABLE_IN_ENV
}

enum class FinalAcceptanceStatus {
    LIVE_VERIFIED,
    CODE_AND_UNIT_VERIFIED_ONLY,
    PENDING_EXTERNAL_EVIDENCE,
    FAILED
}

data class VerificationGates(
    val actualImplementation: VerificationGateStatus,
    val requiredTests: VerificationGateStatus,
    val realExecution: VerificationGateStatus,
    val evidence: VerificationGateStatus,
    val securityCheck: VerificationGateStatus,
    val costPolicy: VerificationGateStatus
) {
    fun evaluateFinalStatus(): FinalAcceptanceStatus {
        val anyFail = listOf(
            actualImplementation, requiredTests, realExecution,
            evidence, securityCheck, costPolicy
        ).any { it == VerificationGateStatus.FAIL }
        if (anyFail) return FinalAcceptanceStatus.FAILED

        val allMandatoryLive =
            actualImplementation == VerificationGateStatus.PASS &&
                requiredTests == VerificationGateStatus.PASS &&
                realExecution == VerificationGateStatus.CONFIRMED &&
                evidence == VerificationGateStatus.AVAILABLE &&
                securityCheck == VerificationGateStatus.PASS &&
                costPolicy == VerificationGateStatus.PASS

        if (allMandatoryLive) return FinalAcceptanceStatus.LIVE_VERIFIED

        return if (
            actualImplementation == VerificationGateStatus.PASS &&
            requiredTests == VerificationGateStatus.PASS &&
            securityCheck == VerificationGateStatus.PASS &&
            costPolicy == VerificationGateStatus.PASS
        ) {
            FinalAcceptanceStatus.CODE_AND_UNIT_VERIFIED_ONLY
        } else {
            FinalAcceptanceStatus.PENDING_EXTERNAL_EVIDENCE
        }
    }

    fun missingMandatoryBlockers(): List<String> = buildList {
        if (actualImplementation != VerificationGateStatus.PASS) add("ACTUAL_IMPLEMENTATION=${actualImplementation.name}")
        if (requiredTests != VerificationGateStatus.PASS) add("REQUIRED_TESTS=${requiredTests.name}")
        if (realExecution != VerificationGateStatus.CONFIRMED) add("REAL_EXECUTION=${realExecution.name}")
        if (evidence != VerificationGateStatus.AVAILABLE) add("EVIDENCE=${evidence.name}")
        if (securityCheck != VerificationGateStatus.PASS) add("SECURITY_CHECK=${securityCheck.name}")
        if (costPolicy != VerificationGateStatus.PASS) add("COST_POLICY=${costPolicy.name}")
    }
}

data class ProofTaskRecord(
    val taskId: String,
    val description: String,
    val implementationStatus: String,
    val testExecutionStatus: String,
    val verificationEnvironment: String,
    val timestampIso: String,
    val evidenceFiles: List<String>,
    val sha256Checksums: Map<String, String>,
    val actualCostInr: Double,
    val errors: List<String>,
    val remainingBlockers: List<String>,
    val gates: VerificationGates
) {
    val finalAcceptanceStatus: FinalAcceptanceStatus get() = gates.evaluateFinalStatus()
}

object SupremeProofVerificationBrain {
    val PROOF_SUBDIRECTORIES: List<String> = listOf(
        "builds", "tests", "android", "films", "playback",
        "gallery_exports", "ott_streaming", "security", "business", "cost_reports"
    )

    fun sha256OfFile(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                md.update(buf, 0, read)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    fun verifyIndependentChecksumMatch(sourceSha256: String, independentSha256: String): Boolean =
        sourceSha256.isNotBlank() && sourceSha256.equals(independentSha256, ignoreCase = true)

    fun buildVerifiedResultsJson(tasks: List<ProofTaskRecord>, generatedAtIso: String): JSONObject {
        val arr = JSONArray()
        tasks.forEach { t ->
            val checksumsObj = JSONObject()
            t.sha256Checksums.forEach { (k, v) -> checksumsObj.put(k, v) }
            val gatesObj = JSONObject().apply {
                put("ACTUAL_IMPLEMENTATION", t.gates.actualImplementation.name)
                put("REQUIRED_TESTS", t.gates.requiredTests.name)
                put("REAL_EXECUTION", t.gates.realExecution.name)
                put("EVIDENCE", t.gates.evidence.name)
                put("SECURITY_CHECK", t.gates.securityCheck.name)
                put("COST_POLICY", t.gates.costPolicy.name)
            }
            arr.put(JSONObject().apply {
                put("task_id", t.taskId)
                put("task_description", t.description)
                put("implementation_status", t.implementationStatus)
                put("test_execution_status", t.testExecutionStatus)
                put("verification_environment", t.verificationEnvironment)
                put("timestamp", t.timestampIso)
                put("evidence_files", JSONArray(t.evidenceFiles))
                put("sha256_checksums", checksumsObj)
                put("actual_cost_inr", t.actualCostInr)
                put("errors", JSONArray(t.errors))
                put("remaining_blockers", JSONArray((t.remainingBlockers + t.gates.missingMandatoryBlockers()).distinct()))
                put("gates", gatesObj)
                put("final_acceptance_status", t.finalAcceptanceStatus.name)
            })
        }
        return JSONObject().apply {
            put("mission", "SUPREME_PROOF_AND_VERIFICATION_BRAIN")
            put("core_principle", "NO EVIDENCE = NO SUCCESS CLAIM.")
            put("generated_at", generatedAtIso)
            put("live_verified_count", tasks.count { it.finalAcceptanceStatus == FinalAcceptanceStatus.LIVE_VERIFIED })
            put("total_tasks", tasks.size)
            put("total_actual_cost_inr", tasks.sumOf { it.actualCostInr })
            put("proof_directories", JSONArray(PROOF_SUBDIRECTORIES.map { "proof/$it/" }))
            put("tasks", arr)
        }
    }
}
