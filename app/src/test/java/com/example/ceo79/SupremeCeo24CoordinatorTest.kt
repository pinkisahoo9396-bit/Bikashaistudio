package com.example.ceo79

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], manifest = Config.NONE)
class SupremeCeo24CoordinatorTest {

    @Test
    fun all24Engineers_22Stages_13Formats_checkpoint_andHonestZeroCost() {
        val dir = Files.createTempDirectory("ceo79_test").toFile()
        try {
            val coord = SupremeCeo24Coordinator(dir)
            assertEquals(24, SpecializedEngineerRole.entries.size)
            assertEquals(13, ContentProductionFormat.entries.size)

            val plan = coord.createDeterministicPlan("Build original Korean drama pilot", ContentProductionFormat.KOREAN_DRAMA)
            assertEquals(24, plan.tasks.size)
            assertEquals(22, plan.pipelineStages.size)
            assertEquals(0.0, plan.actualCostInr, 0.0)
            assertTrue("Never mark GPU video gen live verified", plan.pipelineStages.none { it.status == CeoTaskStatus.LIVE_VERIFIED })

            val saved = coord.savePlanCheckpoint(plan)
            assertTrue(saved.exists() && saved.length() > 100L)
            assertEquals(1, coord.listSavedPlanCount())

            val geminiRes = runBlocking { coord.generatePlanWithGemini("Pilot", ContentProductionFormat.MOVIE) }
            assertTrue("Gemini must fail honestly when uninitialized", geminiRes.isFailure)
        } finally {
            dir.deleteRecursively()
        }
    }
}
