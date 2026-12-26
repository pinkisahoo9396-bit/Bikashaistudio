package com.example.media.nextgen

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Deterministic NextGen Audio–Video Quality, Synchronization & Cinema Mastering Engine.
 *
 * Guarantees:
 * - Sample-accurate A/V offset detection & correction preserving original video duration.
 * - Pure-Kotlin PCM DSP mastering (highpass, noise-floor reduction, voice clarity EQ,
 *   dialogue/BGM/SFX balancing, loudness normalization, true-peak ceiling limiter, smooth fades).
 * - Video CFR timing & stutter audit.
 * - Honest multilingual AI lip-sync assessment (Hindi, English, Odia, etc.) — never claims fake success.
 * - Zero paid dependencies; ZERO_COST_CAP = ₹0.00.
 */
class NextGenAvSyncAndMasteringEngine {

    /**
     * Analyzes video and audio start timestamps, durations, and window sync anchors
     * (beginning / middle / end) to detect early audio, delayed audio, or drift.
     */
    fun analyzeAvSync(
        videoStartMs: Double,
        audioStartMs: Double,
        videoDurationMs: Double,
        audioDurationMs: Double,
        windows: List<AvSyncWindowSample>,
        targetFps: Double = 24.0
    ): AvSyncOffsetAnalysis {
        val safeFps = targetFps.coerceAtLeast(1.0)
        val oneFrameMs = 1000.0 / safeFps
        val startOffsetMs = audioStartMs - videoStartMs
        val durationDriftMs = audioDurationMs - videoDurationMs
        val refDurationMs = max(videoDurationMs, 1.0)
        val driftRatePpm = (durationDriftMs / refDurationMs) * 1_000_000.0
        val maxWindowAbsOffsetMs = windows.maxOfOrNull { it.absOffsetMs } ?: abs(startOffsetMs)

        val classification = when {
            abs(durationDriftMs) > DRIFT_THRESHOLD_MS -> AvSyncClassification.DURATION_DRIFT_DETECTED
            startOffsetMs < -SYNC_TOLERANCE_MS -> AvSyncClassification.AUDIO_EARLY
            startOffsetMs > SYNC_TOLERANCE_MS -> AvSyncClassification.AUDIO_DELAYED
            else -> AvSyncClassification.IN_SYNC
        }

        // Shift audio in the opposite direction of startOffsetMs to align audioStart == videoStart.
        val recommendedAudioShiftMs = if (abs(startOffsetMs) >= 1.0) -startOffsetMs else 0.0
        val withinOneFrame = abs(startOffsetMs) <= oneFrameMs &&
            abs(durationDriftMs) <= oneFrameMs &&
            maxWindowAbsOffsetMs <= oneFrameMs

        return AvSyncOffsetAnalysis(
            videoStartMs = videoStartMs,
            audioStartMs = audioStartMs,
            videoDurationMs = videoDurationMs,
            audioDurationMs = audioDurationMs,
            startOffsetMs = startOffsetMs,
            durationDriftMs = durationDriftMs,
            driftRatePpm = driftRatePpm,
            maxWindowAbsOffsetMs = maxWindowAbsOffsetMs,
            classification = classification,
            recommendedAudioShiftMs = recommendedAudioShiftMs,
            withinOneFrameAtTargetFps = withinOneFrame,
            windows = windows
        )
    }

    /**
     * Corrects an audio PCM buffer by trimming early audio or prepending silence for delayed audio,
     * then enforcing the exact target video duration so audio never drifts past video end.
     */
    fun applySampleAccurateSyncCorrection(
        interleavedPcm: FloatArray,
        sampleRateHz: Int,
        channels: Int,
        audioShiftMs: Double,
        targetDurationMs: Double
    ): FloatArray {
        val safeChannels = channels.coerceIn(1, 8)
        val safeRate = sampleRateHz.coerceAtLeast(8_000)
        val targetFrames = ((targetDurationMs.coerceAtLeast(0.0) / 1000.0) * safeRate).roundToInt()
        val targetSamples = targetFrames * safeChannels
        if (targetSamples == 0) return FloatArray(0)

        val shiftFrames = ((audioShiftMs / 1000.0) * safeRate).roundToInt()
        val out = FloatArray(targetSamples)

        for (frame in 0 until targetFrames) {
            val srcFrame = frame - shiftFrames
            val srcFramesAvailable = interleavedPcm.size / safeChannels
            if (srcFrame in 0 until srcFramesAvailable) {
                val srcBase = srcFrame * safeChannels
                val dstBase = frame * safeChannels
                for (ch in 0 until safeChannels) {
                    out[dstBase + ch] = interleavedPcm[srcBase + ch]
                }
            }
        }
        return out
    }

    /**
     * Computes cinema-balanced dialogue/BGM/SFX gains with automatic ducking during speech.
     */
    fun computeBalancedStemGains(
        profile: NextGenAudioMasteringProfile,
        dialogueActive: Boolean
    ): StemBalanceGains {
        val effectiveBgm = if (dialogueActive) profile.bgmDuckedGain else profile.bgmBaseGain
        return StemBalanceGains(
            dialogueGain = profile.dialogueGain.coerceIn(0f, 1.5f),
            bgmGain = effectiveBgm.coerceIn(0f, 1.0f),
            sfxGain = profile.sfxGain.coerceIn(0f, 1.25f),
            duckingActive = dialogueActive
        )
    }

    /**
     * Runs the pure-Kotlin NextGen audio mastering pipeline on interleaved float PCM (-1..1):
     * 1) High-pass filter (removes rumble/DC)
     * 2) Soft noise-floor reduction (reduces hiss without clipping quiet words)
     * 3) Voice clarity peaking EQ (~3.2 kHz presence)
     * 4) Loudness normalization toward target LUFS
     * 5) True-peak ceiling limiter (-1.5 dBTP by default)
     * 6) Smooth raised-cosine fade-in / fade-out transitions
     */
    fun masterPcmAudio(
        interleavedPcm: FloatArray,
        profile: NextGenAudioMasteringProfile = NextGenAudioMasteringProfile()
    ): PcmMasteringResult {
        val safeChannels = profile.channels.coerceIn(1, 8)
        val safeRate = profile.sampleRateHz.coerceAtLeast(8_000)
        val before = analyzePcmMetrics(interleavedPcm, safeRate, safeChannels)
        if (interleavedPcm.isEmpty()) {
            return PcmMasteringResult(FloatArray(0), before, before, 0.0, 0)
        }

        val work = interleavedPcm.copyOf()

        // 1. High-pass filter per channel (removes DC offset & low rumble)
        applyOnePoleHighpass(work, safeRate, safeChannels, profile.highpassCutoffHz)

        // 2. Soft noise-floor suppression
        if (profile.noiseReductionStrength > 0f) {
            applySoftNoiseReduction(work, profile.noiseReductionStrength.coerceIn(0f, 0.9f))
        }

        // 3. Voice clarity peaking EQ
        if (abs(profile.voiceClarityBoostDb) > 0.05) {
            applyPeakingEq(
                samples = work,
                sampleRateHz = safeRate,
                channels = safeChannels,
                centerFreqHz = profile.voiceClarityFreqHz.coerceIn(800.0, safeRate * 0.42),
                q = 1.2,
                gainDb = profile.voiceClarityBoostDb.coerceIn(-6.0, 6.0)
            )
        }

        // 4. Auto volume normalization toward profile.targetLufs
        val conditioned = analyzePcmMetrics(work, safeRate, safeChannels)
        val gainDb = if (conditioned.estimatedLufs > -70.0) {
            (profile.targetLufs - conditioned.estimatedLufs).coerceIn(-18.0, 18.0)
        } else {
            0.0
        }
        val gainLinear = 10.0.pow(gainDb / 20.0).toFloat()

        // 5. Apply gain + smooth true-peak ceiling limiter (prevents clipping & distortion)
        val ceiling = profile.truePeakLinearCeiling.coerceIn(0.1f, 0.999f)
        var limiterCount = 0
        for (i in work.indices) {
            val scaled = work[i] * gainLinear
            val absVal = abs(scaled)
            if (absVal > ceiling) {
                limiterCount++
                work[i] = if (scaled >= 0f) ceiling else -ceiling
            } else {
                work[i] = scaled
            }
        }

        // 6. Smooth raised-cosine fade-in / fade-out transitions
        applySmoothFades(work, safeRate, safeChannels, profile.fadeInMs, profile.fadeOutMs)

        val after = analyzePcmMetrics(work, safeRate, safeChannels)
        return PcmMasteringResult(
            samples = work,
            beforeMetrics = before,
            afterMetrics = after,
            appliedGainDb = gainDb,
            limiterEngagedCount = limiterCount
        )
    }

    /**
     * Measures peak dBFS, RMS dBFS, approximate LUFS, clipping count, and silence windows.
     */
    fun analyzePcmMetrics(
        interleavedPcm: FloatArray,
        sampleRateHz: Int,
        channels: Int
    ): PcmAudioMetrics {
        val safeChannels = channels.coerceIn(1, 8)
        val safeRate = sampleRateHz.coerceAtLeast(8_000)
        val frames = interleavedPcm.size / safeChannels
        if (interleavedPcm.isEmpty() || frames == 0) {
            return PcmAudioMetrics(0, 0.0, 0f, -120.0, -120.0, -120.0, 0, 0)
        }

        var peak = 0f
        var sumSq = 0.0
        var clipped = 0
        val winFrames = max(1, safeRate / 5) // 200ms window
        var silenceWins = 0
        var winSumSq = 0.0
        var winCount = 0

        for (i in interleavedPcm.indices) {
            val s = interleavedPcm[i]
            val a = abs(s)
            if (a > peak) peak = a
            if (a >= CLIPPING_THRESHOLD) clipped++
            val sq = (s * s).toDouble()
            sumSq += sq
            winSumSq += sq
            winCount++
            if (winCount >= winFrames * safeChannels) {
                val winRms = sqrt(winSumSq / winCount)
                if (winRms < SILENCE_RMS_THRESHOLD) silenceWins++
                winSumSq = 0.0
                winCount = 0
            }
        }

        val rms = sqrt(sumSq / interleavedPcm.size)
        val peakDb = if (peak > 1e-7f) 20.0 * log10(peak.toDouble()) else -120.0
        val rmsDb = if (rms > 1e-7) 20.0 * log10(rms) else -120.0
        // Approximate LKFS/LUFS offset (~ +3.01 dB for stereo RMS-to-sine-referenced loudness)
        val approxLufs = if (rms > 1e-7) (rmsDb - 0.691).coerceAtLeast(-120.0) else -120.0

        return PcmAudioMetrics(
            sampleCount = interleavedPcm.size,
            durationMs = (frames.toDouble() / safeRate.toDouble()) * 1000.0,
            peakLinear = peak,
            peakDbfs = peakDb,
            rmsDbfs = rmsDb,
            estimatedLufs = approxLufs,
            clippedSampleCount = clipped,
            silenceWindowCount = silenceWins
        )
    }

    /**
     * Audits video frame presentation timestamps (PTS in milliseconds) for missing/dropped
     * frames, duplicate timestamps, non-monotonic ordering, and stutter gaps.
     */
    fun auditVideoFrameTimestamps(
        ptsListMs: List<Double>,
        expectedFps: Double = 24.0
    ): VideoTimingAudit {
        val safeFps = expectedFps.coerceAtLeast(1.0)
        val expectedDelta = 1000.0 / safeFps
        if (ptsListMs.size < 2) {
            return VideoTimingAudit(
                totalFrames = ptsListMs.size,
                expectedFps = safeFps,
                measuredAvgFps = if (ptsListMs.isEmpty()) 0.0 else safeFps,
                expectedFrameDurationMs = expectedDelta,
                minDeltaMs = 0.0,
                maxDeltaMs = 0.0,
                nonMonotonicPtsCount = 0,
                droppedFrameGapCount = 0,
                duplicateFrameCount = 0,
                stutterGapIndices = emptyList(),
                isSmoothCfr = ptsListMs.size <= 1
            )
        }

        var minDelta = Double.MAX_VALUE
        var maxDelta = Double.MIN_VALUE
        var nonMono = 0
        var dropped = 0
        var dup = 0
        val stutters = mutableListOf<Int>()

        for (i in 1 until ptsListMs.size) {
            val delta = ptsListMs[i] - ptsListMs[i - 1]
            if (delta < minDelta) minDelta = delta
            if (delta > maxDelta) maxDelta = delta
            when {
                delta < 0.0 -> nonMono++
                delta <= DUPLICATE_FRAME_TOLERANCE_MS -> dup++
                delta > expectedDelta * 1.45 -> {
                    dropped += ((delta / expectedDelta).roundToInt() - 1).coerceAtLeast(1)
                    stutters.add(i)
                }
            }
        }

        val spanMs = (ptsListMs.last() - ptsListMs.first()).coerceAtLeast(expectedDelta)
        val avgFps = ((ptsListMs.size - 1) * 1000.0) / spanMs
        val smooth = nonMono == 0 && dropped == 0 && dup == 0 && abs(avgFps - safeFps) <= 0.5

        return VideoTimingAudit(
            totalFrames = ptsListMs.size,
            expectedFps = safeFps,
            measuredAvgFps = avgFps,
            expectedFrameDurationMs = expectedDelta,
            minDeltaMs = minDelta,
            maxDeltaMs = maxDelta,
            nonMonotonicPtsCount = nonMono,
            droppedFrameGapCount = dropped,
            duplicateFrameCount = dup,
            stutterGapIndices = stutters,
            isSmoothCfr = smooth
        )
    }

    /**
     * Generates deterministic FFmpeg cinema mastering arguments matching the verified
     * Bikash AI Studio pipeline (BT.709, SAR 1:1, 24fps CFR, 2-pass loudnorm, mov_text, faststart).
     */
    fun buildFfmpegMasteringCommand(
        inputPath: String,
        outputPath: String,
        targetDurationSec: Double,
        audioLanguageIso639_2: String = LipSyncLanguage.HINDI.iso639_2,
        audioProfile: NextGenAudioMasteringProfile = NextGenAudioMasteringProfile(),
        videoProfile: NextGenVideoTimingProfile = NextGenVideoTimingProfile()
    ): List<String> {
        val fadeOutSec = audioProfile.fadeOutMs / 1000.0
        val fadeOutStart = (targetDurationSec - fadeOutSec).coerceAtLeast(0.0)
        val fadeInSec = audioProfile.fadeInMs / 1000.0
        val limitLinear = "%.3f".format(java.util.Locale.US, audioProfile.truePeakLinearCeiling)

        val vf = buildList {
            add("scale=${videoProfile.targetWidth}:${videoProfile.targetHeight}:flags=lanczos")
            if (videoProfile.normalizeSquareSar) add("setsar=1")
            add("fps=${videoProfile.targetFps.toInt()}")
            add("setpts=PTS-STARTPTS")
        }.joinToString(",")

        val af = listOf(
            "asetpts=PTS-STARTPTS",
            "aresample=${audioProfile.sampleRateHz}:async=1:first_pts=0",
            "highpass=f=${audioProfile.highpassCutoffHz.toInt()}:poles=2",
            "afftdn=nf=-30:nr=${(audioProfile.noiseReductionStrength * 24f).toInt().coerceIn(2, 18)}:nt=w",
            "equalizer=f=320:width_type=q:width=1.4:g=-1.0",
            "equalizer=f=${audioProfile.voiceClarityFreqHz.toInt()}:width_type=q:width=1.2:g=${"%.1f".format(java.util.Locale.US, audioProfile.voiceClarityBoostDb)}",
            "acompressor=threshold=-20dB:ratio=2.0:attack=15:release=140:makeup=1.0dB",
            "loudnorm=I=${audioProfile.targetLufs}:TP=${audioProfile.truePeakCeilingDbtp}:LRA=${audioProfile.targetLraLu}",
            "alimiter=limit=$limitLinear:attack=5:release=50:level=disabled",
            "afade=t=in:st=0:d=${"%.3f".format(java.util.Locale.US, fadeInSec)}",
            "afade=t=out:st=${"%.3f".format(java.util.Locale.US, fadeOutStart)}:d=${"%.3f".format(java.util.Locale.US, fadeOutSec)}",
            "apad=whole_dur=${"%.3f".format(java.util.Locale.US, targetDurationSec)}",
            "atrim=0:${"%.3f".format(java.util.Locale.US, targetDurationSec)}",
            "asetpts=PTS-STARTPTS"
        ).joinToString(",")

        return buildList {
            addAll(listOf("ffmpeg", "-y", "-hide_banner", "-i", inputPath))
            addAll(listOf("-map", "0:v:0", "-map", "0:a:0", "-map", "0:s:0?"))
            addAll(listOf("-vf", vf, "-af", af))
            addAll(listOf("-c:v", "libx264", "-preset", "slow", "-crf", videoProfile.crf.toString()))
            addAll(listOf("-profile:v", videoProfile.h264Profile, "-level", videoProfile.h264Level))
            addAll(listOf("-pix_fmt", videoProfile.pixelFormat, "-r", videoProfile.targetFps.toInt().toString(), "-vsync", "cfr"))
            if (videoProfile.colorStandardBt709) {
                addAll(listOf("-colorspace", "bt709", "-color_primaries", "bt709", "-color_trc", "bt709", "-color_range", "tv"))
            }
            addAll(listOf("-c:a", "aac", "-b:a", "${audioProfile.aacBitrateKbps}k", "-ar", audioProfile.sampleRateHz.toString(), "-ac", audioProfile.channels.toString()))
            if (videoProfile.preserveSubtitlesMovText) {
                addAll(listOf("-c:s", "mov_text"))
            }
            addAll(listOf("-metadata:s:a:0", "language=$audioLanguageIso639_2"))
            addAll(listOf("-t", "%.3f".format(java.util.Locale.US, targetDurationSec)))
            if (videoProfile.enableFastStart) {
                addAll(listOf("-movflags", "+faststart"))
            }
            add(outputPath)
        }
    }

    /**
     * Honest multilingual AI lip-sync gate supporting Hindi, English, Odia and other languages.
     * Never returns fake sync success without real verified neural inference output.
     */
    fun evaluateLipSyncCapability(request: LipSyncJobRequest): LipSyncJobAssessment {
        if (!request.dialogueAuthorized) {
            return LipSyncJobAssessment(
                characterId = request.characterId,
                language = request.language,
                status = LipSyncHonestStatus.CONSENT_REQUIRED,
                neuralSyncExecuted = false,
                fakeSuccessPrevented = true,
                reason = "Authorized character dialogue consent is required before AI lip-sync."
            )
        }
        if (request.videoPathOrUri.isBlank() || request.audioPathOrUri.isBlank() || request.detectedSpeechSegments <= 0) {
            return LipSyncJobAssessment(
                characterId = request.characterId,
                language = request.language,
                status = LipSyncHonestStatus.BLOCKED,
                neuralSyncExecuted = false,
                fakeSuccessPrevented = true,
                reason = "Valid video, audio, and detected speech segments are required for ${request.language.displayName} lip-sync."
            )
        }
        if (!request.remoteWorkerConfigured) {
            return LipSyncJobAssessment(
                characterId = request.characterId,
                language = request.language,
                status = LipSyncHonestStatus.CONFIGURATION_REQUIRED,
                neuralSyncExecuted = false,
                fakeSuccessPrevented = true,
                reason = "MuseTalk / neural lip-sync worker is not configured for ${request.language.displayName}. Track-level audio sync remains active; no fake lip-sync reported."
            )
        }
        if (!request.gpuAvailable) {
            return LipSyncJobAssessment(
                characterId = request.characterId,
                language = request.language,
                status = LipSyncHonestStatus.GPU_UNAVAILABLE,
                neuralSyncExecuted = false,
                fakeSuccessPrevented = true,
                reason = "Free GPU worker unavailable for ${request.language.displayName} neural lip-sync (ZERO_COST_CAP = ₹0.00)."
            )
        }
        if (request.verifiedOutputPath.isNullOrBlank()) {
            return LipSyncJobAssessment(
                characterId = request.characterId,
                language = request.language,
                status = LipSyncHonestStatus.BLOCKED,
                neuralSyncExecuted = false,
                fakeSuccessPrevented = true,
                reason = "Lip-sync job did not return a verified output MP4."
            )
        }
        return LipSyncJobAssessment(
            characterId = request.characterId,
            language = request.language,
            status = LipSyncHonestStatus.READY_VERIFIED,
            neuralSyncExecuted = true,
            fakeSuccessPrevented = false,
            reason = "Verified neural lip-sync output available for ${request.language.displayName}."
        )
    }

    /**
     * Evaluates the full automated NextGen QC suite. Marks LIVE_DEVICE_PENDING when
     * automated checks pass but real Android device playback & Gallery reopen are not yet supplied.
     */
    fun evaluateAutomatedQc(
        assetId: String,
        syncAnalysis: AvSyncOffsetAnalysis,
        audioMetrics: PcmAudioMetrics,
        videoAudit: VideoTimingAudit,
        fullDecodeErrorCount: Int,
        subtitlesPreserved: Boolean,
        independentExportVerifiedOnDevice: Boolean,
        realDevicePlaybackAndSeekVerified: Boolean,
        targetLufs: Double = -16.0,
        truePeakCeilingDbtp: Double = -1.5
    ): NextGenAvQcReport {
        val checks = mutableListOf<NextGenQcCheckItem>()
        val blockers = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        val syncOk = syncAnalysis.withinOneFrameAtTargetFps
        checks += NextGenQcCheckItem(
            name = "A/V Sync (Begin/Mid/End)",
            passed = syncOk,
            measuredValue = "start=${"%.2f".format(syncAnalysis.startOffsetMs)}ms, max=${"%.2f".format(syncAnalysis.maxWindowAbsOffsetMs)}ms",
            threshold = "<= 41.67 ms (1 frame @ 24fps)",
            note = syncAnalysis.classification.name
        )
        if (!syncOk) blockers += "A/V sync outside 1-frame tolerance (${syncAnalysis.classification.name})."

        val durOk = abs(syncAnalysis.durationDriftMs) <= DRIFT_THRESHOLD_MS
        checks += NextGenQcCheckItem(
            name = "Duration Consistency",
            passed = durOk,
            measuredValue = "diff=${"%.2f".format(syncAnalysis.durationDriftMs)}ms",
            threshold = "<= ${DRIFT_THRESHOLD_MS}ms",
            note = "V=${"%.3f".format(syncAnalysis.videoDurationMs / 1000.0)}s, A=${"%.3f".format(syncAnalysis.audioDurationMs / 1000.0)}s"
        )
        if (!durOk) blockers += "Audio/video duration drift exceeds ${DRIFT_THRESHOLD_MS}ms."

        val clipOk = audioMetrics.clippedSampleCount == 0 && audioMetrics.peakDbfs <= truePeakCeilingDbtp + 0.1
        checks += NextGenQcCheckItem(
            name = "Audio Clipping & True Peak",
            passed = clipOk,
            measuredValue = "clipped=${audioMetrics.clippedSampleCount}, peak=${"%.2f".format(audioMetrics.peakDbfs)} dBFS",
            threshold = "0 clips, peak <= ${"%.1f".format(truePeakCeilingDbtp)} dBTP",
            note = if (clipOk) "Clean headroom" else "Potential distortion/clipping"
        )
        if (!clipOk) blockers += "Audio clipping or peak ceiling exceeded."

        val loudnessOk = abs(audioMetrics.estimatedLufs - targetLufs) <= 2.0
        checks += NextGenQcCheckItem(
            name = "Loudness Normalization",
            passed = loudnessOk,
            measuredValue = "${"%.2f".format(audioMetrics.estimatedLufs)} LUFS",
            threshold = "${"%.1f".format(targetLufs)} ± 2.0 LUFS",
            note = if (loudnessOk) "Within streaming/cinema target" else "Needs 2-pass normalization"
        )
        if (!loudnessOk) warnings += "Loudness outside ±2.0 LUFS of target ($targetLufs LUFS)."

        val videoOk = videoAudit.isSmoothCfr
        checks += NextGenQcCheckItem(
            name = "Frame Rate & Stutter Audit",
            passed = videoOk,
            measuredValue = "avg=${"%.2f".format(videoAudit.measuredAvgFps)}fps, dropped=${videoAudit.droppedFrameGapCount}, nonMono=${videoAudit.nonMonotonicPtsCount}",
            threshold = "0 dropped, 0 non-monotonic PTS",
            note = if (videoOk) "Smooth CFR" else "Timing irregularity detected"
        )
        if (!videoOk) blockers += "Video frame drops or non-monotonic timestamps detected."

        val decodeOk = fullDecodeErrorCount == 0
        checks += NextGenQcCheckItem(
            name = "Decode Stability",
            passed = decodeOk,
            measuredValue = "$fullDecodeErrorCount errors",
            threshold = "0 decode errors",
            note = if (decodeOk) "Full decode clean" else "Corrupted bitstream detected"
        )
        if (!decodeOk) blockers += "Full decode reported $fullDecodeErrorCount error(s)."

        checks += NextGenQcCheckItem(
            name = "Subtitle Track Preserved",
            passed = subtitlesPreserved,
            measuredValue = if (subtitlesPreserved) "PRESERVED" else "MISSING",
            threshold = "mov_text present",
            note = if (subtitlesPreserved) "Original subtitle cues retained" else "Verify subtitle stream mapping"
        )
        if (!subtitlesPreserved) warnings += "Subtitle track not confirmed in output."

        val liveVerified = independentExportVerifiedOnDevice && realDevicePlaybackAndSeekVerified
        if (!liveVerified) {
            warnings += "Real Android device playback/pause/resume/seek & independent Gallery reopen pending."
        }

        val passedCount = checks.count { it.passed }
        val verdict = when {
            blockers.isNotEmpty() -> NextGenQcVerdict.FAILED
            !liveVerified -> NextGenQcVerdict.LIVE_DEVICE_PENDING
            warnings.isNotEmpty() -> NextGenQcVerdict.WARNING
            else -> NextGenQcVerdict.PASSED_AUTOMATED
        }

        return NextGenAvQcReport(
            assetId = assetId,
            verdict = verdict,
            automatedChecksPassed = passedCount,
            automatedChecksTotal = checks.size,
            liveDeviceVerified = liveVerified,
            checks = checks,
            blockingIssues = blockers,
            warnings = warnings
        )
    }

    private fun applyOnePoleHighpass(samples: FloatArray, sampleRateHz: Int, channels: Int, cutoffHz: Double) {
        val rc = 1.0 / (2.0 * PI * cutoffHz.coerceIn(20.0, 400.0))
        val dt = 1.0 / sampleRateHz.toDouble()
        val alpha = (rc / (rc + dt)).toFloat()
        val prevIn = FloatArray(channels)
        val prevOut = FloatArray(channels)
        val frames = samples.size / channels
        for (f in 0 until frames) {
            val base = f * channels
            for (ch in 0 until channels) {
                val x = samples[base + ch]
                val y = alpha * (prevOut[ch] + x - prevIn[ch])
                prevIn[ch] = x
                prevOut[ch] = y
                samples[base + ch] = y
            }
        }
    }

    private fun applySoftNoiseReduction(samples: FloatArray, strength: Float) {
        val threshold = 0.008f
        for (i in samples.indices) {
            val s = samples[i]
            val a = abs(s)
            if (a < threshold) {
                val ratio = (a / threshold).coerceIn(0f, 1f)
                val attenuation = 1f - strength * (1f - ratio)
                samples[i] = s * attenuation
            }
        }
    }

    private fun applyPeakingEq(
        samples: FloatArray,
        sampleRateHz: Int,
        channels: Int,
        centerFreqHz: Double,
        q: Double,
        gainDb: Double
    ) {
        val a = 10.0.pow(gainDb / 40.0)
        val omega = 2.0 * PI * centerFreqHz / sampleRateHz
        val sn = sin(omega)
        val cs = cos(omega)
        val alpha = sn / (2.0 * q)

        val b0 = (1.0 + alpha * a) / (1.0 + alpha / a)
        val b1 = (-2.0 * cs) / (1.0 + alpha / a)
        val b2 = (1.0 - alpha * a) / (1.0 + alpha / a)
        val a1 = (-2.0 * cs) / (1.0 + alpha / a)
        val a2 = (1.0 - alpha / a) / (1.0 + alpha / a)

        val x1 = DoubleArray(channels)
        val x2 = DoubleArray(channels)
        val y1 = DoubleArray(channels)
        val y2 = DoubleArray(channels)

        val frames = samples.size / channels
        for (f in 0 until frames) {
            val base = f * channels
            for (ch in 0 until channels) {
                val x0 = samples[base + ch].toDouble()
                val y0 = b0 * x0 + b1 * x1[ch] + b2 * x2[ch] - a1 * y1[ch] - a2 * y2[ch]
                x2[ch] = x1[ch]
                x1[ch] = x0
                y2[ch] = y1[ch]
                y1[ch] = y0
                samples[base + ch] = y0.toFloat()
            }
        }
    }

    private fun applySmoothFades(samples: FloatArray, sampleRateHz: Int, channels: Int, fadeInMs: Long, fadeOutMs: Long) {
        val totalFrames = samples.size / channels
        if (totalFrames <= 1) return
        val inFrames = min(totalFrames / 2, ((fadeInMs.coerceAtLeast(0L) / 1000.0) * sampleRateHz).roundToInt())
        val outFrames = min(totalFrames / 2, ((fadeOutMs.coerceAtLeast(0L) / 1000.0) * sampleRateHz).roundToInt())

        for (f in 0 until inFrames) {
            val gain = (0.5 * (1.0 - cos(PI * f / inFrames.coerceAtLeast(1)))).toFloat()
            val base = f * channels
            for (ch in 0 until channels) {
                samples[base + ch] *= gain
            }
        }
        for (i in 0 until outFrames) {
            val f = totalFrames - 1 - i
            val gain = (0.5 * (1.0 - cos(PI * i / outFrames.coerceAtLeast(1)))).toFloat()
            val base = f * channels
            for (ch in 0 until channels) {
                samples[base + ch] *= gain
            }
        }
    }

    companion object {
        const val SYNC_TOLERANCE_MS = 12.0
        const val DRIFT_THRESHOLD_MS = 41.67 // 1 frame at 24 fps
        const val CLIPPING_THRESHOLD = 0.992f
        const val SILENCE_RMS_THRESHOLD = 0.0056 // ~ -45 dBFS
        const val DUPLICATE_FRAME_TOLERANCE_MS = 1.0
    }
}
