package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.model.ProductionWorkflowStep
import com.example.model.WorkflowStepStatus
import com.example.ui.ProductionViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric unit tests verifying ProductionViewModel and 20-Stage workflow orchestration tracking.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProductionViewModelTest {

    private lateinit var application: Application
    private lateinit var viewModel: ProductionViewModel

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        viewModel = ProductionViewModel(application)
    }

    @Test
    fun testInitialWorkflowStepsContainAll20Stages() {
        val steps = viewModel.workflowSteps.value
        assertEquals("Production workflow should have exactly 20 steps", 20, steps.size)
        assertEquals(1, steps.first().stepNumber)
        assertEquals(20, steps.last().stepNumber)
        assertEquals("Create Movie Project", steps.first().title)
        assertEquals("Render and Export Final MP4", steps.last().title)

        // All steps start as PENDING
        assertTrue(steps.all { it.status == WorkflowStepStatus.PENDING })
        assertEquals(0, viewModel.overallProgress.value)
        assertFalse(viewModel.isExecuting.value)
    }

    @Test
    fun testFilterStepsByStatus() {
        // Manually update step 1 to COMPLETED and step 2 to IN_PROGRESS
        viewModel.updateStepStatus(1, WorkflowStepStatus.COMPLETED, "Director's Vision Formulated")
        viewModel.updateStepStatus(2, WorkflowStepStatus.IN_PROGRESS, "Configuring Metadata...")
        viewModel.updateStepStatus(12, WorkflowStepStatus.BLOCKED_API_REQUIRED, "Veo API key required")

        // Test Filter ALL
        viewModel.setStatusFilter(null)
        assertEquals(20, viewModel.getFilteredSteps().size)

        // Test Filter COMPLETED
        viewModel.setStatusFilter(WorkflowStepStatus.COMPLETED)
        val completed = viewModel.getFilteredSteps()
        assertEquals(1, completed.size)
        assertEquals(1, completed.first().stepNumber)

        // Test Filter IN_PROGRESS
        viewModel.setStatusFilter(WorkflowStepStatus.IN_PROGRESS)
        val inProgress = viewModel.getFilteredSteps()
        assertEquals(1, inProgress.size)
        assertEquals(2, inProgress.first().stepNumber)

        // Test Filter FAILED / BLOCKED
        viewModel.setStatusFilter(WorkflowStepStatus.FAILED)
        val failed = viewModel.getFilteredSteps()
        assertEquals(1, failed.size)
        assertEquals(12, failed.first().stepNumber)

        // Test Filter PENDING
        viewModel.setStatusFilter(WorkflowStepStatus.PENDING)
        val pending = viewModel.getFilteredSteps()
        assertEquals(17, pending.size)
    }

    @Test
    fun testSearchQueryFilter() {
        viewModel.setStatusFilter(null)

        // Search by engine name
        viewModel.setSearchQuery("Cinematography")
        val cinemaSteps = viewModel.getFilteredSteps()
        assertEquals(1, cinemaSteps.size)
        assertEquals(9, cinemaSteps.first().stepNumber) // Generate Cinematography Instructions
        assertEquals("Cinematography Engine", cinemaSteps.first().engineName)

        // Search by step title
        viewModel.setSearchQuery("VFX")
        val vfxSteps = viewModel.getFilteredSteps()
        assertEquals(1, vfxSteps.size)
        assertEquals(17, vfxSteps.first().stepNumber)

        // Reset query
        viewModel.setSearchQuery("")
        assertEquals(20, viewModel.getFilteredSteps().size)
    }

    @Test
    fun testSceneApprovalGatekeeper() {
        // Initial state has scene 1 approved
        assertTrue(viewModel.isSceneApproved(1))
        assertFalse(viewModel.isSceneApproved(2))

        // Approve scene 2
        viewModel.approveScene(2)
        assertTrue(viewModel.isSceneApproved(2))
        assertEquals(setOf(1, 2), viewModel.approvedScenes.value)

        // Reject scene 1
        viewModel.rejectScene(1)
        assertFalse(viewModel.isSceneApproved(1))
        assertEquals(setOf(2), viewModel.approvedScenes.value)
    }

    @Test
    fun testStepDetailSelection() {
        assertNull(viewModel.selectedStepDetail.value)

        val step5 = viewModel.workflowSteps.value.find { it.stepNumber == 5 }
        assertNotNull(step5)

        viewModel.selectStepDetail(step5)
        assertEquals(5, viewModel.selectedStepDetail.value?.stepNumber)
        assertEquals("Create Character DNA", viewModel.selectedStepDetail.value?.title)

        viewModel.selectStepDetail(null)
        assertNull(viewModel.selectedStepDetail.value)
    }

    @Test
    fun testResetPipelineRestoresInitialState() {
        viewModel.updateStepStatus(1, WorkflowStepStatus.COMPLETED, "Done")
        viewModel.updateStepStatus(2, WorkflowStepStatus.COMPLETED, "Done")

        viewModel.resetPipeline()

        assertEquals(0, viewModel.overallProgress.value)
        assertFalse(viewModel.isExecuting.value)
        assertTrue(viewModel.workflowSteps.value.all { it.status == WorkflowStepStatus.PENDING })
    }

    @Test
    fun testDirectPipelineExecutionSucceeds() = runBlocking {
        val result = viewModel.executePipelineDirect("proj-mayaavi-01")

        assertTrue("Direct pipeline execution should succeed", result.isSuccess)
        val bundle = result.getOrNull()
        assertNotNull("Hand-off bundle should not be null", bundle)
        assertEquals("MAYAAVI: THE ULTRA CINEMA", bundle?.movieTitle)

        // Check overall progress is 100%
        assertEquals(100, viewModel.overallProgress.value)
        assertFalse(viewModel.isExecuting.value)

        // Check steps completed count
        val completedCount = viewModel.completedStepsCount
        val blockedCount = viewModel.failedOrBlockedStepsCount
        assertEquals(20, completedCount + blockedCount)
    }
}
