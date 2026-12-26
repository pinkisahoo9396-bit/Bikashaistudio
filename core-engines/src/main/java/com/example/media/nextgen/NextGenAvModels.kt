package com.example.media.nextgen

/**
 * Core immutable data models for the Bikash AI Studio NextGen Audio–Video
 * Quality and Synchronization Engine. Pure Kotlin models with zero Room schema impact.
 */
enum class AvSyncClassification {
    IN_SYNC,
    AUDIO_EARLY,
    AUDIO_DELAYED,
    DURATION_DRIFT_DETECTED
}

data class AvSyncWindowSample(
    val label: String,
    val videoTimestampMs: Double,
    val audioTimestampMs: Double
) {
    val offsetMs: Double get() = audioTimestampMs - videoTimestampMs
    val absOffsetMs: Double get() = kotlin.math.abs(offsetMs)
}

data class AvSyncOffsetAnalysis(
    val videoStartMs: Double,
    val audioStartMs: Double,
    val videoDurationMs: Double,
    val audioDurationMs: Double,
    val startOffsetMs: Double,
    val durationDriftMs: Double,
    val driftRatePpm: Double,
    val maxWindowAbsOffsetMs: Double,
    val classification: AvSyncClassification,
    val recommendedAudioShiftMs: Double,
    val withinOneFrameAtTargetFps: Boolean,
    val windows: List<AvSyncWindowSample>
)

data class NextGenAudioMasteringProfile(
    val profileId: String = "cinema-mobile-ebur128",
    val targetLufs: Double = -16.0,
    val truePeakCeilingDbtp: Double = -1.5,
    val targetLraLu: Double = 11.0,
    val highpassCutoffHz: Double = 80.0,
    val noiseReductionStrength: Float = 0.25f,
    val voiceClarityBoostDb: Double = 1.5,
    val voiceClarityFreqHz: Double = 3200.0,
    val dialogueGain: Float = 1.0f,
    val bgmBaseGain: Float = 0.42f,
    val bgmDuckedGain: Float = 0.18f,
    val sfxGain: Float = 0.72f,
    val fadeInMs: Long = 80L,
    val fadeOutMs: Long = 300L,
    val sampleRateHz: Int = 48_000,
    val channels: Int = 2,
    val aacBitrateKbps: Int = 192
) {
    val truePeakLinearCeiling: Float
        get() = Math.pow(10.0, truePeakCeilingDbtp / 20.0).toFloat()
}

data class StemBalanceGains(
    val dialogueGain: Float,
    val bgmGain: Float,
    val sfxGain: Float,
    val duckingActive: Boolean
)

data class PcmAudioMetrics(
    val sampleCount: Int,
    val durationMs: Double,
    val peakLinear: Float,
    val peakDbfs: Double,
    val rmsDbfs: Double,
    val estimatedLufs: Double,
    val clippedSampleCount: Int,
    val silenceWindowCount: Int
)

data class PcmMasteringResult(
    val samples: FloatArray,
    val beforeMetrics: PcmAudioMetrics,
    val afterMetrics: PcmAudioMetrics,
    val appliedGainDb: Double,
    val limiterEngagedCount: Int
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PcmMasteringResult) return false
        return samples.contentEquals(other.samples) &&
            beforeMetrics == other.beforeMetrics &&
            afterMetrics == other.afterMetrics &&
            appliedGainDb == other.appliedGainDb &&
            limiterEngagedCount == other.limiterEngagedCount
    }

    override fun hashCode(): Int {
        var result = samples.contentHashCode()
        result = 31 * result + beforeMetrics.hashCode()
        result = 31 * result + afterMetrics.hashCode()
        result = 31 * result + appliedGainDb.hashCode()
        result = 31 * result + limiterEngagedCount
        return result
    }
}

data class NextGenVideoTimingProfile(
    val targetWidth: Int = 1280,
    val targetHeight: Int = 720,
    val targetFps: Double = 24.0,
    val pixelFormat: String = "yuv420p",
    val h264Profile: String = "high",
    val h264Level: String = "3.1",
    val crf: Int = 18,
    val normalizeSquareSar: Boolean = true,
    val colorStandardBt709: Boolean = true,
    val preserveSubtitlesMovText: Boolean = true,
    val enableFastStart: Boolean = true
)

data class VideoTimingAudit(
    val totalFrames: Int,
    val expectedFps: Double,
    val measuredAvgFps: Double,
    val expectedFrameDurationMs: Double,
    val minDeltaMs: Double,
    val maxDeltaMs: Double,
    val nonMonotonicPtsCount: Int,
    val droppedFrameGapCount: Int,
    val duplicateFrameCount: Int,
    val stutterGapIndices: List<Int>,
    val isSmoothCfr: Boolean
)

enum class LipSyncLanguage(val iso639_2: String, val iso639_1: String, val displayName: String) {
    HINDI("hin", "hi", "Hindi"),
    ENGLISH("eng", "en", "English"),
    ODIA("ori", "or", "Odia"),
    BENGALI("ben", "bn", "Bengali"),
    TAMIL("tam", "ta", "Tamil"),
    TELUGU("tel", "te", "Telugu"),
    MARATHI("mar", "mr", "Marathi"),
    GUJARATI("guj", "gu", "Gujarati"),
    KANNADA("kan", "kn", "Kannada"),
    MALAYALAM("mal", "ml", "Malayalam"),
    PUNJABI("pan", "pa", "Punjabi"),
    OTHER("und", "und", "Other")
}

enum class LipSyncHonestStatus {
    READY_VERIFIED,
    CONFIGURATION_REQUIRED,
    GPU_UNAVAILABLE,
    CONSENT_REQUIRED,
    BLOCKED
}

data class LipSyncJobRequest(
    val characterId: String,
    val language: LipSyncLanguage,
    val dialogueAuthorized: Boolean,
    val videoPathOrUri: String,
    val audioPathOrUri: String,
    val detectedSpeechSegments: Int,
    val remoteWorkerConfigured: Boolean,
    val gpuAvailable: Boolean,
    val verifiedOutputPath: String? = null
)

data class LipSyncJobAssessment(
    val characterId: String,
    val language: LipSyncLanguage,
    val status: LipSyncHonestStatus,
    val neuralSyncExecuted: Boolean,
    val fakeSuccessPrevented: Boolean,
    val reason: String
)

enum class ComputeTier {
    ON_DEVICE_LITE_DSP,
    ON_DEVICE_MEDIA3_HARDWARE,
    REMOTE_FREE_GPU_WORKER
}

data class ComputeResourceSnapshot(
    val cpuCores: Int,
    val maxHeapMb: Long,
    val availableHeapMb: Long,
    val freeStorageMb: Long,
    val h264HardwareEncoderAvailable: Boolean,
    val aacHardwareEncoderAvailable: Boolean,
    val remoteFreeGpuAvailable: Boolean,
    val recommendedTier: ComputeTier,
    val zeroCostCapInr: Double = 0.0,
    val billingEnabled: Boolean = false,
    val summary: String
)

enum class NextGenQcVerdict {
    PASSED_AUTOMATED,
    WARNING,
    FAILED,
    LIVE_DEVICE_PENDING
}

data class NextGenQcCheckItem(
    val name: String,
    val passed: Boolean,
    val measuredValue: String,
    val threshold: String,
    val note: String
)

data class NextGenAvQcReport(
    val assetId: String,
    val verdict: NextGenQcVerdict,
    val automatedChecksPassed: Int,
    val automatedChecksTotal: Int,
    val liveDeviceVerified: Boolean,
    val checks: List<NextGenQcCheckItem>,
    val blockingIssues: List<String>,
    val warnings: List<String>
)
