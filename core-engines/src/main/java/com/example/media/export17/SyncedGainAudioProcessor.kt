package com.example.media.export17

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.roundToInt

/**
 * Real Media3 PCM AudioProcessor that synchronizes Hindi dialogue and Background Music (BGM)
 * tracks by applying:
 * 1. Sample-accurate leading silence (positive [syncOffsetMs]) or leading trim (negative [syncOffsetMs]).
 *    All leading silence is emitted strictly BEFORE any audio samples are consumed, ensuring
 *    offsets > 170ms (e.g. +500ms, +2000ms) never interleave silence mid-speech.
 * 2. Linear amplitude gain scaling ([gain]) with safe 16-bit PCM clipping protection.
 *
 * Works across mono and multi-channel 16-bit PCM streams on all Android Media3 Transformer pipelines.
 */
@UnstableApi
class SyncedGainAudioProcessor(
    private val gain: Float = 1.0f,
    private val syncOffsetMs: Long = 0L
) : BaseAudioProcessor() {

    private var bytesPerFrame: Int = 0
    private var remainingSilenceBytesToEmit: Long = 0L
    private var remainingInputBytesToSkip: Long = 0L

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        bytesPerFrame = inputAudioFormat.channelCount * 2
        resetOffsetCounters(inputAudioFormat.sampleRate)
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return

        // 1. Emit ALL leading silence BEFORE consuming any audio samples (for positive syncOffsetMs).
        //    Leaving inputBuffer untouched guarantees Media3 invokes queueInput again until drained.
        if (remainingSilenceBytesToEmit > 0L) {
            val rawChunk = minOf(remainingSilenceBytesToEmit, MAX_SILENCE_CHUNK_BYTES.toLong()).toInt()
            val alignedSilence = if (bytesPerFrame > 0) {
                (rawChunk / bytesPerFrame) * bytesPerFrame
            } else {
                rawChunk
            }
            if (alignedSilence > 0) {
                val outputBuffer = replaceOutputBuffer(alignedSilence)
                repeat(alignedSilence) {
                    outputBuffer.put(0.toByte())
                }
                remainingSilenceBytesToEmit -= alignedSilence
                outputBuffer.flip()
                return
            } else {
                remainingSilenceBytesToEmit = 0L
            }
        }

        // 2. Trim leading audio samples (for negative syncOffsetMs).
        if (remainingInputBytesToSkip > 0L) {
            val available = inputBuffer.remaining().toLong()
            val toSkip = minOf(available, remainingInputBytesToSkip).toInt()
            val alignedSkip = if (bytesPerFrame > 0) (toSkip / bytesPerFrame) * bytesPerFrame else toSkip
            if (alignedSkip > 0) {
                inputBuffer.position(inputBuffer.position() + alignedSkip)
                remainingInputBytesToSkip -= alignedSkip
            } else if (available < bytesPerFrame) {
                // Skip remaining sub-frame bytes safely
                inputBuffer.position(inputBuffer.limit())
                remainingInputBytesToSkip = 0L
            }
            if (!inputBuffer.hasRemaining()) return
        }

        // 3. Scale 16-bit PCM samples by gain with clamping.
        val inputBytes = inputBuffer.remaining()
        val outputBuffer = replaceOutputBuffer(inputBytes)
        val clampedGain = gain.coerceIn(0f, 2.0f)
        while (inputBuffer.remaining() >= 2) {
            val sample = inputBuffer.short.toInt()
            val scaled = (sample * clampedGain)
                .roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
            outputBuffer.putShort(scaled)
        }
        while (inputBuffer.hasRemaining()) {
            outputBuffer.put(inputBuffer.get())
        }

        outputBuffer.flip()
    }

    override fun onFlush() {
        val sampleRate = inputAudioFormat.sampleRate
        if (sampleRate > 0 && bytesPerFrame > 0) {
            resetOffsetCounters(sampleRate)
        }
    }

    override fun onReset() {
        bytesPerFrame = 0
        remainingSilenceBytesToEmit = 0L
        remainingInputBytesToSkip = 0L
    }

    private fun resetOffsetCounters(sampleRateHz: Int) {
        val offsetFrames = computeOffsetFrames(sampleRateHz, syncOffsetMs)
        val offsetBytes = offsetFrames * bytesPerFrame.toLong()
        if (offsetBytes > 0L) {
            remainingSilenceBytesToEmit = offsetBytes
            remainingInputBytesToSkip = 0L
        } else if (offsetBytes < 0L) {
            remainingSilenceBytesToEmit = 0L
            remainingInputBytesToSkip = -offsetBytes
        } else {
            remainingSilenceBytesToEmit = 0L
            remainingInputBytesToSkip = 0L
        }
    }

    companion object {
        private const val MAX_SILENCE_CHUNK_BYTES = 32_768

        fun computeOffsetFrames(sampleRateHz: Int, offsetMs: Long): Long {
            if (sampleRateHz <= 0 || offsetMs == 0L) return 0L
            return (sampleRateHz.toLong() * offsetMs) / 1000L
        }

        fun computeEffectiveBgmGain(bgmConfig: AudioSyncConfig, hasHindiDialogue: Boolean): Float {
            val base = bgmConfig.volume.coerceIn(0f, 1.5f)
            return if (hasHindiDialogue && bgmConfig.autoDucking) {
                (base * 0.45f).coerceIn(0.05f, 1.0f)
            } else {
                base
            }
        }
    }
}
