package com.example.media.render

import android.graphics.Bitmap
import java.io.File

data class RenderExportOptions(
    val width: Int = 1280,
    val height: Int = 720,
    val fps: Int = 24,
    val bitRate: Int = 6_000_000,
    val iFrameIntervalSeconds: Int = 1,
    val includeTitleCard: Boolean = true,
    val includeCensorCard: Boolean = true,
    val includeSubtitles: Boolean = true,
    val includeCredits: Boolean = true,
    val videoCodecMime: String = "video/avc"
) {
    val resolutionLabel: String
        get() = when {
            width >= 3840 -> "4K UHD Master (3840x2160)"
            width >= 1920 -> "1080p Cinema (1920x1080)"
            else -> "720p HD (1280x720)"
        }
}

data class RenderFrame(
    val bitmap: Bitmap? = null,
    val title: String = "",
    val dialogueText: String = "",
    val durationFrames: Int = 24 // 1 second at 24fps
)

/**
 * Composition input item representing a media asset (image or video file path)
 * and its target duration in frames.
 */
data class CompositionAssetInput(
    val filePath: String,
    val durationFrames: Int = 48, // 2 seconds at 24fps by default
    val title: String = "",
    val subtitleText: String = ""
)

data class RenderProgress(
    val currentFrame: Int,
    val totalFrames: Int,
    val progressPercent: Int,
    val currentStage: String,
    val currentFps: Float = 24.0f,
    val elapsedMs: Long = 0L,
    val estimatedRemainingMs: Long = 0L
)

sealed interface ExportState {
    data object Idle : ExportState
    data class Preparing(val stageMessage: String) : ExportState
    data class Rendering(val progress: RenderProgress) : ExportState
    data class Completed(
        val outputFile: File,
        val outputUri: String,
        val fileSizeBytes: Long,
        val durationSeconds: Float,
        val resolution: String,
        val fps: Int
    ) : ExportState
    data class Error(val errorMessage: String, val isRetryable: Boolean = true) : ExportState
}
