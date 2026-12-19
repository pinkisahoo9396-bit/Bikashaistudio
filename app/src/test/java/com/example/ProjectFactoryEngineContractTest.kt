package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.AsyncCinematicEngine
import com.example.engine.BaseCinematicEngine
import com.example.engine.EngineState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProjectFactoryEngineContractTest {

    private lateinit var context: Context
    private lateinit var sampleEngine: SampleEngine

    class SampleEngine : BaseCinematicEngine(
        engineNumber = 1,
        engineName = "AI Movie Director"
    ) {
        var isBooted: Boolean = false
        var failBoot: Boolean = false
        var failTask: Boolean = false

        override suspend fun onInitialize(context: Context) {
            if (failBoot) {
                throw IllegalStateException("Neural memory allocation failed")
            }
            isBooted = true
        }

        override suspend fun onExecuteTask(
            task: String,
            updateProgress: (progress: Int, status: String) -> Unit
        ): String {
            if (failTask) {
                throw RuntimeException("Task '$task' pipeline execution failed")
            }
            updateProgress(50, "Generating scene blocks...")
            updateProgress(100, "Done")
            return "Director finished task: $task"
        }
    }

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        sampleEngine = SampleEngine()
    }

    @Test
    fun testInitialStatusIsUninitialized() {
        assertEquals(EngineState.Uninitialized, sampleEngine.getStatus())
    }

    @Test
    fun testExecuteTaskBeforeInitializationReturnsError() = runBlocking {
        val resultState = sampleEngine.executeTask("generate_scene_breakdown")
        assertTrue(resultState is EngineState.Error)
        val error = resultState as EngineState.Error
        assertEquals("ERR_NOT_READY", error.errorCode)
        assertTrue(error.errorMessage.contains("Uninitialized"))
    }

    @Test
    fun testInitializeEngineTransitionsToReady() = runBlocking {
        val initResult = sampleEngine.initializeEngine(context)
        assertTrue(initResult.isSuccess)
        assertTrue(sampleEngine.isBooted)

        val status = sampleEngine.getStatus()
        assertTrue(status is EngineState.Ready)
        val ready = status as EngineState.Ready
        assertTrue(ready.message.contains("ready for production"))
    }

    @Test
    fun testInitializeEngineFailureTransitionsToError() = runBlocking {
        sampleEngine.failBoot = true
        val initResult = sampleEngine.initializeEngine(context)
        assertTrue(initResult.isFailure)

        val status = sampleEngine.getStatus()
        assertTrue(status is EngineState.Error)
        val error = status as EngineState.Error
        assertEquals("ERR_INIT_FAILED", error.errorCode)
        assertTrue(error.errorMessage.contains("Neural memory allocation failed"))
    }

    @Test
    fun testExecuteTaskSuccessTransitionsToCompleted() = runBlocking {
        sampleEngine.initializeEngine(context)
        val resultState = sampleEngine.executeTask("direct_climax_sequence")

        assertTrue(resultState is EngineState.Completed)
        val completed = resultState as EngineState.Completed
        assertEquals("direct_climax_sequence", completed.taskName)
        assertEquals("Director finished task: direct_climax_sequence", completed.resultSummary)
        assertEquals(sampleEngine.getStatus(), completed)
    }

    @Test
    fun testExecuteTaskFailureTransitionsToError() = runBlocking {
        sampleEngine.initializeEngine(context)
        sampleEngine.failTask = true

        val resultState = sampleEngine.executeTask("render_faulty_cut")
        assertTrue(resultState is EngineState.Error)
        val error = resultState as EngineState.Error
        assertEquals("ERR_TASK_FAILED", error.errorCode)
        assertTrue(error.errorMessage.contains("failed"))
        assertEquals(sampleEngine.getStatus(), error)
    }

    @Test
    fun testReleaseTransitionsToDisposed() {
        sampleEngine.release()
        assertEquals(EngineState.Disposed, sampleEngine.getStatus())
    }
}
