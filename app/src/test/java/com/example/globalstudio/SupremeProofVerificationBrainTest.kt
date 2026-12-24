package com.example.globalstudio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.io.path.createTempDirectory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SupremeProofVerificationBrainTest {

    @Test
    fun liveVerifiedRequiresAllSixMandatoryGates() {
        val missingRealExec = VerificationGates(
            actualImplementation = VerificationGateStatus.PASS,
            requiredTests = VerificationGateStatus.PASS,
            realExecution = VerificationGateStatus.NOT_AVAILABLE_IN_ENV,
            evidence = VerificationGateStatus.AVAILABLE,
            securityCheck = VerificationGateStatus.PASS,
            costPolicy = VerificationGateStatus.PASS
        )
        assertEquals(FinalAcceptanceStatus.CODE_AND_UNIT_VERIFIED_ONLY, missingRealExec.evaluateFinalStatus())
        assertTrue(missingRealExec.missingMandatoryBlockers().contains("REAL_EXECUTION=NOT_AVAILABLE_IN_ENV"))

        val failedTest = missingRealExec.copy(requiredTests = VerificationGateStatus.FAIL)
        assertEquals(FinalAcceptanceStatus.FAILED, failedTest.evaluateFinalStatus())

        val allPass = VerificationGates(
            actualImplementation = VerificationGateStatus.PASS,
            requiredTests = VerificationGateStatus.PASS,
            realExecution = VerificationGateStatus.CONFIRMED,
            evidence = VerificationGateStatus.AVAILABLE,
            securityCheck = VerificationGateStatus.PASS,
            costPolicy = VerificationGateStatus.PASS
        )
        assertEquals(FinalAcceptanceStatus.LIVE_VERIFIED, allPass.evaluateFinalStatus())
        assertTrue(allPass.missingMandatoryBlockers().isEmpty())
    }

    @Test
    fun sha256HelperAndJsonBuilderMatchExpectedValues() {
        val dir = createTempDirectory("proof_brain_test").toFile()
        try {
            val sample = dir.resolve("sample.txt").apply { writeText("bikash-proof") }
            val h1 = SupremeProofVerificationBrain.sha256OfFile(sample)
            val h2 = SupremeProofVerificationBrain.sha256OfFile(sample)
            assertEquals(64, h1.length)
            assertTrue(SupremeProofVerificationBrain.verifyIndependentChecksumMatch(h1, h2))
            assertFalse(SupremeProofVerificationBrain.verifyIndependentChecksumMatch(h1, "0".repeat(64)))

            val report = SupremeProofVerificationBrain.buildVerifiedResultsJson(
                tasks = listOf(
                    ProofTaskRecord(
                        taskId = "T1",
                        description = "Unit test verification",
                        implementationStatus = "PASS",
                        testExecutionStatus = "PASS",
                        verificationEnvironment = "JVM_ROBOLECTRIC",
                        timestampIso = "2026-12-24T00:55:00-08:00",
                        evidenceFiles = listOf("proof/tests/globalstudio_samyam_test.log"),
                        sha256Checksums = mapOf("sample.txt" to h1),
                        actualCostInr = 0.0,
                        errors = emptyList(),
                        remainingBlockers = listOf("No physical device"),
                        gates = VerificationGates(
                            VerificationGateStatus.PASS,
                            VerificationGateStatus.PASS,
                            VerificationGateStatus.NOT_AVAILABLE_IN_ENV,
                            VerificationGateStatus.AVAILABLE,
                            VerificationGateStatus.PASS,
                            VerificationGateStatus.PASS
                        )
                    )
                ),
                generatedAtIso = "2026-12-24T00:55:00-08:00"
            )
            assertEquals(0, report.getInt("live_verified_count"))
            assertEquals(1, report.getInt("total_tasks"))
            assertEquals(10, report.getJSONArray("proof_directories").length())
        } finally {
            dir.deleteRecursively()
        }
    }
}
