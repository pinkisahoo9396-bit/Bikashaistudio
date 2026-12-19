package com.example

import android.graphics.Bitmap
import com.example.media.render.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

/**
 * Unit tests verifying Video Export and MediaCodec rendering models,
 * timeline frame generation, and export state contracts.
 */
class VideoExportUnitTest {

    @Test
    fun testRenderExportOptionsDefaults() {
        val options = RenderExportOptions()
        assertEquals(1280, options.width)
        assertEquals(720, options.height)
        assertEquals(24, options.fps)
        assertEquals(6_000_000, options.bitRate)
        assertEquals(1, options.iFrameIntervalSeconds)
        assertTrue(options.includeTitleCard)
        assertTrue(options.includeCensorCard)
        assertTrue(options.includeSubtitles)
        assertTrue(options.includeCredits)
    }

    @Test
    fun testCustomRenderExportOptions() {
        val options = RenderExportOptions(
            width = 1920,
            height = 1080,
            fps = 30,
            bitRate = 10_000_000,
            includeCensorCard = false,
            includeCredits = false
        )
        assertEquals(1920, options.width)
        assertEquals(1080, options.height)
        assertEquals(30, options.fps)
        assertEquals(10_000_000, options.bitRate)
        assertFalse(options.includeCensorCard)
        assertFalse(options.includeCredits)
        assertTrue(options.includeTitleCard)
        assertTrue(options.includeSubtitles)
        assertEquals("1080p Cinema (1920x1080)", options.resolutionLabel)
    }

    @Test
    fun testResolutionLabelVariants() {
        val options4k = RenderExportOptions(width = 3840, height = 2160)
        assertEquals("4K UHD Master (3840x2160)", options4k.resolutionLabel)

        val options720p = RenderExportOptions(width = 1280, height = 720)
        assertEquals("720p HD (1280x720)", options720p.resolutionLabel)
    }

    @Test
    fun testRenderFrameContract() {
        val frame = RenderFrame(
            bitmap = null,
            title = "Scene 1: EXT. NEO-DELHI - NIGHT",
            dialogueText = "जब वक्त बदलता है, तो इतिहास भी झुक कर सलाम करता है!",
            durationFrames = 48
        )
        assertNull(frame.bitmap)
        assertEquals("Scene 1: EXT. NEO-DELHI - NIGHT", frame.title)
        assertEquals("जब वक्त बदलता है, तो इतिहास भी झुक कर सलाम करता है!", frame.dialogueText)
        assertEquals(48, frame.durationFrames)
    }

    @Test
    fun testRenderProgressCalculation() {
        val progress = RenderProgress(
            currentFrame = 120,
            totalFrames = 240,
            progressPercent = 50,
            currentStage = "Encoding Scene 2 frames...",
            currentFps = 48.5f,
            elapsedMs = 2500L,
            estimatedRemainingMs = 2500L
        )
        assertEquals(120, progress.currentFrame)
        assertEquals(240, progress.totalFrames)
        assertEquals(50, progress.progressPercent)
        assertEquals("Encoding Scene 2 frames...", progress.currentStage)
        assertEquals(48.5f, progress.currentFps, 0.001f)
        assertEquals(2500L, progress.estimatedRemainingMs)
    }

    @Test
    fun testExportStateTransitions() {
        val idleState: ExportState = ExportState.Idle
        val preparingState: ExportState = ExportState.Preparing("Assembling timeline...")
        val renderingState: ExportState = ExportState.Rendering(
            RenderProgress(
                currentFrame = 10,
                totalFrames = 100,
                progressPercent = 10,
                currentStage = "Encoding",
                currentFps = 30f,
                elapsedMs = 500L,
                estimatedRemainingMs = 4500L
            )
        )
        val dummyFile = File("/tmp/test_master.mp4")
        val completedState: ExportState = ExportState.Completed(
            outputFile = dummyFile,
            outputUri = "file:///tmp/test_master.mp4",
            fileSizeBytes = 15_420_000L,
            durationSeconds = 10.0f,
            resolution = "1920x1080",
            fps = 24
        )
        val errorState: ExportState = ExportState.Error("MediaCodec hardware initialization failed")

        assertTrue(idleState is ExportState.Idle)
        assertTrue(preparingState is ExportState.Preparing)
        assertEquals("Assembling timeline...", (preparingState as ExportState.Preparing).stageMessage)
        assertTrue(renderingState is ExportState.Rendering)
        assertTrue(completedState is ExportState.Completed)
        assertEquals(dummyFile, (completedState as ExportState.Completed).outputFile)
        assertEquals(24, completedState.fps)
        assertTrue(errorState is ExportState.Error)
        assertEquals("MediaCodec hardware initialization failed", (errorState as ExportState.Error).errorMessage)
    }

    @Test
    fun testCompositionAssetInput() {
        val input = CompositionAssetInput(
            filePath = "/storage/emulated/0/DCIM/clip_01.jpg",
            durationFrames = 72,
            title = "Keyframe 1: Neo-Delhi",
            subtitleText = "Welcome to the future."
        )
        assertEquals("/storage/emulated/0/DCIM/clip_01.jpg", input.filePath)
        assertEquals(72, input.durationFrames)
        assertEquals("Keyframe 1: Neo-Delhi", input.title)
        assertEquals("Welcome to the future.", input.subtitleText)
    }
}
