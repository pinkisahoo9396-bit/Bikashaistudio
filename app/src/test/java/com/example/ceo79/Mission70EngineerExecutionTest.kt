package com.example.ceo79

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], manifest = Config.NONE)
class Mission70EngineerExecutionTest {

    @Test
    fun executeAll24EngineersIndividually_andGenerateHonestMission70Matrix() {
        val proofDir = File(System.getProperty("user.dir"), "../proof").canonicalFile.apply { mkdirs() }
        val artifactsDir = File(proofDir, "mission70_artifacts").apply { mkdirs() }
        val coord = SupremeCeo24Coordinator(File(artifactsDir, "plans"))
        val m69SrtFile = File(System.getProperty("user.dir"), "src/main/assets/mission69/adya_first_dawn_m69_genuine.srt")
        val m69Srt = if (m69SrtFile.exists()) m69SrtFile.readText(Charsets.UTF_8) else ""

        // Phase 1: Execute every single engineer 1..24 individually
        val traces = coord.executeAll24Engineers(
            objective = "Mission 70: Adya Dawn Over Odisha — genuine short cinematic production package",
            sampleSrtText = m69Srt,
            outputDir = artifactsDir
        )
        assertEquals("All 24 engineering roles must be evaluated", 24, traces.size)
        assertTrue("Every engineer must initialize", traces.all { it.initialized })
        assertTrue("Every engineer must receive a task", traces.all { it.taskAssigned })
        assertTrue("Every engineer must create a checkpoint", traces.all { it.checkpointCreated })
        assertTrue("Zero engineers may claim LIVE_VERIFIED without live device", traces.none { it.finalStatus == CeoTaskStatus.LIVE_VERIFIED })
        assertTrue("Zero cost cap enforced across all 24 engineers", traces.all { it.costInr == 0.0 })

        // Verify Engineer 9 generated a real WAV score
        val eng9 = traces.first { it.roleNumber == 9 }
        assertEquals(CeoTaskStatus.AUTOMATED_TEST_PASSED, eng9.finalStatus)
        assertNotNull(eng9.artifactSha256)
        assertTrue(File(eng9.artifactPath!!).length() > 100_000L)

        // Verify Engineer 22 produced real VTT & QC pass
        val eng22 = traces.first { it.roleNumber == 22 }
        assertEquals(CeoTaskStatus.AUTOMATED_TEST_PASSED, eng22.finalStatus)

        // Verify real failure recovery on invalid input
        val rejected = coord.executeEngineer(SpecializedEngineerRole.CHIEF_AI_ARCHITECT, " ", "", artifactsDir)
        assertFalse(rejected.inputValidated)
        assertTrue(rejected.errorDetected)
        assertTrue(rejected.failureRecovered)
        assertTrue(rejected.checkpointCreated)

        // Emit real MISSION_70_ENGINEER_EXECUTION_MATRIX.json
        val matrix = JSONObject().apply {
            put("mission", "MISSION 70 - Supreme AI CEO 24-Engineer Execution Verification")
            put("runner", "Robolectric SDK 36 (NOT physical device or Android Emulator)")
            put("zero_cost_cap_inr", 0.0)
            put("actual_cost_inr", 0.0)
            put("total_engineers", traces.size)
            put("automated_test_passed_count", traces.count { it.finalStatus == CeoTaskStatus.AUTOMATED_TEST_PASSED })
            put("configured_count", traces.count { it.finalStatus == CeoTaskStatus.CONFIGURED })
            put("owner_setup_required_count", traces.count { it.finalStatus == CeoTaskStatus.OWNER_SETUP_REQUIRED })
            put("blocked_count", traces.count { it.finalStatus == CeoTaskStatus.BLOCKED })
            put("not_started_count", traces.count { it.finalStatus == CeoTaskStatus.NOT_STARTED })
            put("failed_count", traces.count { it.finalStatus == CeoTaskStatus.FAILED })
            put("live_verified_count", 0)
            put("invalid_input_recovery_verified", true)
            put("engineers", JSONArray().apply {
                traces.forEach { t ->
                    put(JSONObject().apply {
                        put("roleNumber", t.roleNumber)
                        put("roleTitle", t.roleTitle)
                        put("department", t.department)
                        put("initialized", t.initialized)
                        put("taskAssigned", t.taskAssigned)
                        put("inputValidated", t.inputValidated)
                        put("executed", t.executed)
                        put("outputGenerated", t.outputGenerated)
                        put("errorDetected", t.errorDetected)
                        put("checkpointCreated", t.checkpointCreated)
                        put("failureRecovered", t.failureRecovered)
                        put("status", t.finalStatus.name)
                        put("outputSummary", t.outputSummary)
                        put("artifactPath", t.artifactPath ?: JSONObject.NULL)
                        put("artifactSha256", t.artifactSha256 ?: JSONObject.NULL)
                        put("blocker", t.blocker ?: JSONObject.NULL)
                        put("costInr", t.costInr)
                    })
                }
            })
        }
        File(proofDir, "MISSION_70_ENGINEER_EXECUTION_MATRIX.json").writeText(matrix.toString(2), Charsets.UTF_8)
    }
}
