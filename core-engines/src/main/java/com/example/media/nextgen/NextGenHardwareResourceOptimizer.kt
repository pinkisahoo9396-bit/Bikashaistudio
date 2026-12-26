package com.example.media.nextgen

import android.content.Context
import android.media.MediaCodecList
import android.media.MediaFormat
import android.os.StatFs
import java.io.File

/**
 * Honest hardware, storage, codec, and zero-cost compute resource detector.
 * Enforces ZERO_COST_CAP = ₹0.00 and billingEnabled = false; never fabricates GPU availability.
 */
object NextGenHardwareResourceOptimizer {

    const val ZERO_COST_CAP_INR = 0.0
    const val BILLING_ENABLED = false

    fun detectResources(
        context: Context? = null,
        remoteFreeGpuAvailable: Boolean = false
    ): ComputeResourceSnapshot {
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val runtime = Runtime.getRuntime()
        val maxHeapMb = runtime.maxMemory() / (1024L * 1024L)
        val usedHeapMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L)
        val availableHeapMb = (maxHeapMb - usedHeapMb).coerceAtLeast(0L)
        val freeStorageMb = readFreeStorageMb(context)
        val h264Ready = isEncoderAvailable(MediaFormat.MIMETYPE_VIDEO_AVC)
        val aacReady = isEncoderAvailable(MediaFormat.MIMETYPE_AUDIO_AAC)

        val tier = when {
            remoteFreeGpuAvailable -> ComputeTier.REMOTE_FREE_GPU_WORKER
            h264Ready && aacReady && availableHeapMb >= 128L -> ComputeTier.ON_DEVICE_MEDIA3_HARDWARE
            else -> ComputeTier.ON_DEVICE_LITE_DSP
        }

        val summary = buildString {
            append("$cores CPU cores, ${availableHeapMb}MB/${maxHeapMb}MB heap free, ")
            append("${freeStorageMb}MB storage free | ")
            append("H.264=${if (h264Ready) "OK" else "UNAVAILABLE"}, AAC=${if (aacReady) "OK" else "UNAVAILABLE"} | ")
            append("GPU=${if (remoteFreeGpuAvailable) "FREE_REMOTE" else "UNAVAILABLE"} | ")
            append("₹0.00 cap (billingEnabled=false)")
        }

        return ComputeResourceSnapshot(
            cpuCores = cores,
            maxHeapMb = maxHeapMb,
            availableHeapMb = availableHeapMb,
            freeStorageMb = freeStorageMb,
            h264HardwareEncoderAvailable = h264Ready,
            aacHardwareEncoderAvailable = aacReady,
            remoteFreeGpuAvailable = remoteFreeGpuAvailable,
            recommendedTier = tier,
            zeroCostCapInr = ZERO_COST_CAP_INR,
            billingEnabled = BILLING_ENABLED,
            summary = summary
        )
    }

    private fun readFreeStorageMb(context: Context?): Long = runCatching {
        val dir: File = context?.filesDir ?: File(System.getProperty("java.io.tmpdir") ?: ".")
        val stat = StatFs(dir.absolutePath)
        stat.availableBytes / (1024L * 1024L)
    }.getOrDefault(0L)

    private fun isEncoderAvailable(mimeType: String): Boolean = runCatching {
        val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
        list.codecInfos.any { info ->
            info.isEncoder && info.supportedTypes.any { it.equals(mimeType, ignoreCase = true) }
        }
    }.getOrDefault(false)
}
