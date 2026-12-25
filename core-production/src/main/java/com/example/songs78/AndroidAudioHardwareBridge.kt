package com.example.songs78

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "AdyaAudioHardware"

/**
 * Android hardware bridge for real WAV playback (MediaPlayer), consent-based microphone
 * vocal capture (AudioRecord), and zero-permission MediaStore audio export (API 29+).
 */
class AndroidAudioHardwareBridge {

    private var mediaPlayer: MediaPlayer? = null
    private var audioRecord: AudioRecord? = null
    private val isRecordingFlag = AtomicBoolean(false)

    fun playWavFile(
        file: File,
        onPrepared: (durationMs: Int) -> Unit = {},
        onCompletion: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        stopPlayback()
        if (!file.exists() || file.length() <= 44L) {
            onError("Audio file missing or invalid.")
            return
        }
        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnPreparedListener { mp ->
                    onPrepared(mp.duration)
                    mp.start()
                }
                setOnCompletionListener {
                    onCompletion()
                }
                setOnErrorListener { _, what, extra ->
                    onError("MediaPlayer error ($what/$extra)")
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Playback failed", e)
            onError(e.message ?: "Playback failed")
        }
    }

    fun pausePlayback() {
        runCatching {
            if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause()
        }
    }

    fun resumePlayback() {
        runCatching {
            mediaPlayer?.start()
        }
    }

    fun stopPlayback() {
        runCatching {
            mediaPlayer?.stop()
        }
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    fun getCurrentPositionMs(): Int = runCatching { mediaPlayer?.currentPosition ?: 0 }.getOrDefault(0)
    fun getDurationMs(): Int = runCatching { mediaPlayer?.duration ?: 0 }.getOrDefault(0)
    fun isPlaying(): Boolean = runCatching { mediaPlayer?.isPlaying == true }.getOrDefault(false)

    /**
     * Captures a genuine consent-gated mono 16-bit 44.1kHz PCM microphone vocal take.
     * Caller MUST hold runtime RECORD_AUDIO permission and explicit user consent flag.
     */
    @SuppressLint("MissingPermission")
    suspend fun recordVocalTake(
        sampleRate: Int = AudioDspSynthesisEngine.DEFAULT_SAMPLE_RATE,
        maxSeconds: Int = 15,
        onError: (String) -> Unit = {}
    ): FloatArray? = withContext(Dispatchers.IO) {
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) {
            onError("Microphone AudioRecord not supported at ${sampleRate}Hz.")
            return@withContext null
        }
        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )
        } catch (e: Exception) {
            onError(e.message ?: "Could not initialize microphone recorder.")
            return@withContext null
        }
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            onError("Microphone AudioRecord failed to initialize.")
            return@withContext null
        }

        audioRecord = recorder
        isRecordingFlag.set(true)
        val maxSamples = sampleRate * maxSeconds
        val captured = ArrayList<Short>(minOf(maxSamples, sampleRate * 4))
        val chunk = ShortArray(minBuf / 2)

        try {
            recorder.startRecording()
            while (isRecordingFlag.get() && captured.size < maxSamples) {
                val read = recorder.read(chunk, 0, chunk.size)
                if (read > 0) {
                    val allowed = minOf(read, maxSamples - captured.size)
                    for (i in 0 until allowed) captured.add(chunk[i])
                } else if (read < 0) {
                    break
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Mic recording error", e)
            onError(e.message ?: "Recording error")
        } finally {
            isRecordingFlag.set(false)
            runCatching { recorder.stop() }
            runCatching { recorder.release() }
            audioRecord = null
        }

        if (captured.isEmpty()) return@withContext null
        FloatArray(captured.size) { i -> captured[i] / 32768f }
    }

    fun stopRecording() {
        isRecordingFlag.set(false)
    }

    /**
     * Exports a verified WAV file to the Android Music collection via zero-permission Scoped MediaStore
     * (Android 10+ / API 29+). Returns the content URI on success.
     */
    fun exportWavToMediaStore(context: Context, sourceWav: File, displayTitle: String): Result<Uri> =
        runCatching {
            require(sourceWav.exists() && sourceWav.length() > 44L) { "Source WAV file missing." }
            val safeName = displayTitle.replace(Regex("[^a-zA-Z0-9_\\- ]"), "_").trim().ifBlank { "adya_song" }
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, "$safeName.wav")
                put(MediaStore.Audio.Media.MIME_TYPE, "audio/wav")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/ADYA_AI_Songs")
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("MediaStore failed to create entry.")
            resolver.openOutputStream(uri)?.use { out ->
                sourceWav.inputStream().use { input -> input.copyTo(out) }
            } ?: throw IllegalStateException("MediaStore output stream unavailable.")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Audio.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        }

    fun release() {
        stopRecording()
        stopPlayback()
    }
}
