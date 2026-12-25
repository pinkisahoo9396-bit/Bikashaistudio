package com.example.workstation

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.StatFs
import kotlin.math.max

enum class ExecutionProfileTier(val displayName: String, val maxRecommendedModelB: String, val maxParallelJobs: Int) {
    LOW_MEMORY_SAFE("Safe Economy (≤4 GB RAM)", "≤1.5B INT4", 1),
    BALANCED_MOBILE("Balanced Mobile (4–8 GB RAM)", "≤3B INT4", 1),
    HIGH_END_FLAGSHIP("Flagship Workstation (8–16 GB RAM)", "≤7B INT4", 2),
    EXTREME_PRO_DEVICE("Extreme Pro Workstation (>16 GB Physical RAM)", "≤14B–32B INT4 (thermal-gated)", 3)
}

data class HardwareWorkstationSnapshot(
    val androidSdk: Int,
    val androidRelease: String,
    val deviceModel: String,
    val supportedAbis: List<String>,
    val cpuCores: Int,
    val totalPhysicalRamBytes: Long,
    val availableRamBytes: Long,
    val isLowMemory: Boolean,
    val totalStorageBytes: Long,
    val availableStorageBytes: Long,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val thermalStatusName: String,
    val isThermalThrottling: Boolean,
    val openGlEsVersion: String,
    val vulkanSupported: Boolean,
    val npuDetectionNote: String,
    val selectedTier: ExecutionProfileTier,
    val safeToRunHeavyLocalTask: Boolean,
    val virtualRamWarning: String
)

/**
 * Genuine runtime hardware-adaptive profiler for BIKASH AI STUDIO – Android Supreme AI Workstation.
 *
 * Reads ONLY real Android OS telemetry (`ActivityManager.MemoryInfo`, `StatFs`, `BatteryManager`,
 * `PowerManager` thermal status, `PackageManager` Vulkan/OpenGL features).
 * NEVER assumes 256 GB RAM exists; warns explicitly that marketing "RAM Plus / Virtual RAM"
 * is flash-backed swap, not true physical LPDDR memory.
 */
object AndroidWorkstationProfiler {

    fun captureSnapshot(context: Context): HardwareWorkstationSnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)

        val stat = runCatching { StatFs(context.filesDir.absolutePath) }.getOrNull()
        val totalStorage = stat?.totalBytes ?: 0L
        val availStorage = stat?.availableBytes ?: 0L

        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val thermalInt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { pm?.currentThermalStatus ?: PowerManager.THERMAL_STATUS_NONE }.getOrDefault(PowerManager.THERMAL_STATUS_NONE)
        } else {
            PowerManager.THERMAL_STATUS_NONE
        }
        val thermalName = when (thermalInt) {
            PowerManager.THERMAL_STATUS_NONE -> "NONE"
            PowerManager.THERMAL_STATUS_LIGHT -> "LIGHT"
            PowerManager.THERMAL_STATUS_MODERATE -> "MODERATE"
            PowerManager.THERMAL_STATUS_SEVERE -> "SEVERE"
            PowerManager.THERMAL_STATUS_CRITICAL -> "CRITICAL"
            PowerManager.THERMAL_STATUS_EMERGENCY -> "EMERGENCY"
            PowerManager.THERMAL_STATUS_SHUTDOWN -> "SHUTDOWN"
            else -> "UNKNOWN"
        }
        val throttling = thermalInt >= PowerManager.THERMAL_STATUS_SEVERE

        val cfgInfo = am?.deviceConfigurationInfo
        val glesVer = cfgInfo?.glEsVersion ?: "Unknown"
        val vulkan = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                context.packageManager.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL)
            } else {
                false
            }
        }.getOrDefault(false)

        val tier = classifyExecutionTier(memInfo.totalMem)
        val safeHeavy = !memInfo.lowMemory &&
            !throttling &&
            (batteryPct < 0 || batteryPct >= 20 || charging) &&
            availStorage >= 1_000_000_000L

        return HardwareWorkstationSnapshot(
            androidSdk = Build.VERSION.SDK_INT,
            androidRelease = Build.VERSION.RELEASE ?: "Unknown",
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            supportedAbis = Build.SUPPORTED_ABIS?.toList() ?: emptyList(),
            cpuCores = max(1, Runtime.getRuntime().availableProcessors()),
            totalPhysicalRamBytes = memInfo.totalMem,
            availableRamBytes = memInfo.availMem,
            isLowMemory = memInfo.lowMemory,
            totalStorageBytes = totalStorage,
            availableStorageBytes = availStorage,
            batteryPercent = batteryPct,
            isCharging = charging,
            thermalStatusName = thermalName,
            isThermalThrottling = throttling,
            openGlEsVersion = glesVer,
            vulkanSupported = vulkan,
            npuDetectionNote = "Android NNAPI/Vendor NPU runtime detection requires device-side LiteRT/QNN/Hexagon delegate probe; CPU fallback active safely.",
            selectedTier = tier,
            safeToRunHeavyLocalTask = safeHeavy,
            virtualRamWarning = "Reported RAM uses ActivityManager.MemoryInfo.totalMem (real kernel-visible RAM). OEM 'Virtual RAM / RAM Plus' is flash swap and must NOT be counted as physical LPDDR RAM."
        )
    }

    fun classifyExecutionTier(totalPhysicalRamBytes: Long): ExecutionProfileTier {
        val gb = totalPhysicalRamBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
        return when {
            gb > 16.0 -> ExecutionProfileTier.EXTREME_PRO_DEVICE
            gb > 8.0 -> ExecutionProfileTier.HIGH_END_FLAGSHIP
            gb > 4.0 -> ExecutionProfileTier.BALANCED_MOBILE
            else -> ExecutionProfileTier.LOW_MEMORY_SAFE
        }
    }
}
