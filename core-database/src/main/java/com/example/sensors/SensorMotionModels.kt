package com.example.sensors

import com.example.data.models.SensorMotionData
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Operating mode for the Sensor Motion Engine.
 */
enum class SensorMotionMode(val label: String, val badge: String) {
    LIVE_SENSOR_RECORDING("Hardware Sensor Rig", "LIVE IMU"),
    HANDHELD_SIMULATION("Handheld Cinema Sim", "SIMULATION")
}

/**
 * Production-grade handheld & cinema rig motion presets for procedural simulation.
 */
enum class HandheldMotionPreset(
    val label: String,
    val subtitle: String,
    val defaultIntensity: Float,
    val defaultFrequencyHz: Float,
    val defaultDamping: Float,
    val defaultDutchBiasDeg: Float
) {
    DOCUMENTARY_HANDHELD(
        label = "Documentary Handheld",
        subtitle = "Organic shoulder-rig micro-sway & natural operator weight",
        defaultIntensity = 0.42f,
        defaultFrequencyHz = 1.25f,
        defaultDamping = 0.55f,
        defaultDutchBiasDeg = 1.5f
    ),
    STEADICAM_FLOAT(
        label = "Steadicam Float",
        subtitle = "Weightless low-frequency corridor glide with damped horizon",
        defaultIntensity = 0.22f,
        defaultFrequencyHz = 0.65f,
        defaultDamping = 0.85f,
        defaultDutchBiasDeg = 0.0f
    ),
    BOURNE_ACTION(
        label = "Action Chase Shake",
        subtitle = "High-energy kinetic pursuit tremor & rapid framing shifts",
        defaultIntensity = 0.82f,
        defaultFrequencyHz = 2.65f,
        defaultDamping = 0.25f,
        defaultDutchBiasDeg = 4.5f
    ),
    ANAMORPHIC_BREATHING(
        label = "Intimate Breathing",
        subtitle = "Subtle close-up chest-breath cadence for emotional dialogue",
        defaultIntensity = 0.16f,
        defaultFrequencyHz = 0.42f,
        defaultDamping = 0.90f,
        defaultDutchBiasDeg = 0.0f
    ),
    CRANE_SWEEP(
        label = "Crane / Jib Arc",
        subtitle = "Sweeping dramatic pitch descent & wide orbital pan",
        defaultIntensity = 0.50f,
        defaultFrequencyHz = 0.55f,
        defaultDamping = 0.78f,
        defaultDutchBiasDeg = 0.5f
    ),
    WHIP_PAN_SURGE(
        label = "Whip Pan & Impact",
        subtitle = "Sharp lateral yaw accents for high-tempo transitions",
        defaultIntensity = 0.76f,
        defaultFrequencyHz = 2.15f,
        defaultDamping = 0.35f,
        defaultDutchBiasDeg = 3.0f
    )
}

/**
 * Hardware sensor availability reported honestly by Android's SensorManager.
 */
data class SensorHardwareCapabilities(
    val hasAccelerometer: Boolean = false,
    val hasGyroscope: Boolean = false,
    val hasRotationVector: Boolean = false
) {
    val hasAnyMotionSensor: Boolean
        get() = hasAccelerometer || hasGyroscope || hasRotationVector

    fun summaryLabel(): String {
        val present = buildList {
            if (hasRotationVector) add("Rotation Vector")
            if (hasGyroscope) add("Gyroscope")
            if (hasAccelerometer) add("Accelerometer")
        }
        return if (present.isEmpty()) {
            "No hardware IMU sensors detected — Handheld Simulation available"
        } else {
            present.joinToString(" • ")
        }
    }
}

/**
 * Single timestamped 3-axis camera motion sample captured from hardware sensors or simulated pass.
 */
data class SensorMotionKeyframe(
    val timestampMs: Long,
    val pitchDeg: Float,
    val rollDeg: Float,
    val yawDeg: Float,
    val accelMagnitude: Float = 9.81f,
    val cue: String = "Locked"
)

/**
 * Persisted Sensor Motion Engine configuration saved into the active project's state.
 */
data class SensorMotionProjectConfig(
    val sceneNumber: Int = 1,
    val mode: SensorMotionMode = SensorMotionMode.LIVE_SENSOR_RECORDING,
    val preset: HandheldMotionPreset = HandheldMotionPreset.DOCUMENTARY_HANDHELD,
    val intensity: Float = HandheldMotionPreset.DOCUMENTARY_HANDHELD.defaultIntensity,
    val frequencyHz: Float = HandheldMotionPreset.DOCUMENTARY_HANDHELD.defaultFrequencyHz,
    val stabilizationDamping: Float = HandheldMotionPreset.DOCUMENTARY_HANDHELD.defaultDamping,
    val dutchRollBiasDeg: Float = HandheldMotionPreset.DOCUMENTARY_HANDHELD.defaultDutchBiasDeg,
    val lockHorizon: Boolean = true,
    val targetFps: Int = 24,
    val recordedDurationMs: Long = 0L,
    val recordedKeyframes: List<SensorMotionKeyframe> = emptyList(),
    val cameraDirectiveSummary: String = "",
    val savedAtEpochMs: Long = 0L
) {
    fun resolvedDirective(): String =
        cameraDirectiveSummary.ifBlank { SensorMotionConfigCodec.compileCameraDirective(this) }
}

/**
 * Deterministic procedural synthesizer for realistic handheld cinema camera motion.
 * Uses layered non-harmonic trigonometric curves so motion feels organic and reproducible.
 */
object HandheldMotionSynthesizer {

    fun sample(
        preset: HandheldMotionPreset,
        intensity: Float,
        frequencyHz: Float,
        stabilizationDamping: Float,
        dutchRollBiasDeg: Float,
        lockHorizon: Boolean,
        elapsedSec: Float
    ): SensorMotionData {
        val clampedIntensity = intensity.coerceIn(0f, 1f)
        val clampedFreq = frequencyHz.coerceIn(0.2f, 4.0f)
        val dampingFactor = (1f - stabilizationDamping.coerceIn(0f, 0.95f) * 0.72f)
        val omega = (2.0 * Math.PI * clampedFreq).toFloat()

        val pitchScale = when (preset) {
            HandheldMotionPreset.CRANE_SWEEP -> 26f
            HandheldMotionPreset.BOURNE_ACTION -> 16f
            HandheldMotionPreset.ANAMORPHIC_BREATHING -> 7f
            HandheldMotionPreset.STEADICAM_FLOAT -> 9f
            HandheldMotionPreset.WHIP_PAN_SURGE -> 11f
            HandheldMotionPreset.DOCUMENTARY_HANDHELD -> 12f
        }
        val rollScale = when (preset) {
            HandheldMotionPreset.BOURNE_ACTION -> 14f
            HandheldMotionPreset.WHIP_PAN_SURGE -> 11f
            HandheldMotionPreset.DOCUMENTARY_HANDHELD -> 8.5f
            HandheldMotionPreset.STEADICAM_FLOAT -> 4.5f
            HandheldMotionPreset.CRANE_SWEEP -> 5.5f
            HandheldMotionPreset.ANAMORPHIC_BREATHING -> 3.5f
        }
        val yawScale = when (preset) {
            HandheldMotionPreset.WHIP_PAN_SURGE -> 34f
            HandheldMotionPreset.CRANE_SWEEP -> 28f
            HandheldMotionPreset.BOURNE_ACTION -> 22f
            HandheldMotionPreset.STEADICAM_FLOAT -> 16f
            HandheldMotionPreset.DOCUMENTARY_HANDHELD -> 14f
            HandheldMotionPreset.ANAMORPHIC_BREATHING -> 6f
        }

        val rawPitch = (
            0.62f * sin(omega * elapsedSec) +
                0.28f * sin(omega * 1.73f * elapsedSec + 0.9f) +
                0.10f * cos(omega * 2.89f * elapsedSec + 2.1f)
            ) * pitchScale * clampedIntensity * dampingFactor

        val rawRollWave = (
            0.55f * cos(omega * 0.87f * elapsedSec + 0.4f) +
                0.32f * sin(omega * 2.11f * elapsedSec + 1.4f) +
                0.13f * sin(omega * 3.31f * elapsedSec)
            ) * rollScale * clampedIntensity * dampingFactor

        val rollDampMultiplier = if (lockHorizon) 0.28f else 1.0f
        val roll = (rawRollWave * rollDampMultiplier + dutchRollBiasDeg).coerceIn(-45f, 45f)

        val yaw = (
            0.70f * sin(omega * 0.54f * elapsedSec + 0.3f) +
                0.30f * cos(omega * 1.41f * elapsedSec + 1.8f)
            ) * yawScale * clampedIntensity * dampingFactor

        val pitch = rawPitch.coerceIn(-45f, 45f)
        val accelMag = 9.81f + sqrt(pitch * pitch + roll * roll) * 0.14f
        val cue = when {
            abs(yaw) > 18f -> "${preset.label} • Sweep Pan"
            abs(pitch) > 14f -> "${preset.label} • Vertical Arc"
            clampedIntensity > 0.7f -> "${preset.label} • Kinetic Handheld"
            else -> "${preset.label} • Sim Active"
        }

        return SensorMotionData(
            pitch = pitch,
            roll = roll,
            yaw = yaw.coerceIn(-60f, 60f),
            tiltMagnitude = accelMag,
            activeMotionMode = cue,
            isStabilized = lockHorizon || stabilizationDamping >= 0.6f
        )
    }

    /**
     * Generates a deterministic keyframe take (default 4 seconds @ 20 Hz = 80 keyframes)
     * from the current handheld simulation configuration so it can be stored in project state.
     */
    fun generateSimulatedTake(
        preset: HandheldMotionPreset,
        intensity: Float,
        frequencyHz: Float,
        stabilizationDamping: Float,
        dutchRollBiasDeg: Float,
        lockHorizon: Boolean,
        durationMs: Long = 4000L,
        stepMs: Long = 50L
    ): List<SensorMotionKeyframe> {
        val frames = mutableListOf<SensorMotionKeyframe>()
        var t = 0L
        while (t <= durationMs) {
            val s = sample(
                preset = preset,
                intensity = intensity,
                frequencyHz = frequencyHz,
                stabilizationDamping = stabilizationDamping,
                dutchRollBiasDeg = dutchRollBiasDeg,
                lockHorizon = lockHorizon,
                elapsedSec = t / 1000f
            )
            frames.add(
                SensorMotionKeyframe(
                    timestampMs = t,
                    pitchDeg = s.pitch,
                    rollDeg = s.roll,
                    yawDeg = s.yaw,
                    accelMagnitude = s.tiltMagnitude,
                    cue = s.activeMotionMode
                )
            )
            t += stepMs
        }
        return frames
    }
}

/**
 * JSON codec and camera directive compiler for persisting SensorMotionProjectConfig
 * inside EngineProjectStateEntity.parametersJson (Room + Firestore).
 */
object SensorMotionConfigCodec {

    private const val MAX_PERSISTED_KEYFRAMES = 96

    fun compileCameraDirective(config: SensorMotionProjectConfig): String {
        val intensityPct = (config.intensity * 100f).roundToInt()
        val dampingPct = (config.stabilizationDamping * 100f).roundToInt()
        val horizonTag = if (config.lockHorizon) "Horizon Locked" else "Free Roll"
        val dutchTag = if (abs(config.dutchRollBiasDeg) >= 0.5f) {
            ", Dutch Bias ${"%+.1f".format(config.dutchRollBiasDeg)}°"
        } else {
            ""
        }

        return when (config.mode) {
            SensorMotionMode.LIVE_SENSOR_RECORDING -> {
                if (config.recordedKeyframes.isNotEmpty()) {
                    val peakPitch = config.recordedKeyframes.maxOf { abs(it.pitchDeg) }
                    val peakRoll = config.recordedKeyframes.maxOf { abs(it.rollDeg) }
                    val peakYaw = config.recordedKeyframes.maxOf { abs(it.yawDeg) }
                    val secs = (config.recordedDurationMs.coerceAtLeast(100L)) / 1000f
                    "Recorded 6-DoF Sensor Camera Take for Scene #${config.sceneNumber} " +
                        "(${"%.1f".format(secs)}s, ${config.recordedKeyframes.size} keyframes, " +
                        "Peak Pitch ${"%.1f".format(peakPitch)}°, Roll ${"%.1f".format(peakRoll)}°, " +
                        "Yaw ${"%.1f".format(peakYaw)}°, $horizonTag, Damping $dampingPct%$dutchTag) @ ${config.targetFps}fps"
                } else {
                    "Live 6-DoF Sensor Camera Rig for Scene #${config.sceneNumber} " +
                        "($horizonTag, Damping $dampingPct%$dutchTag) @ ${config.targetFps}fps"
                }
            }
            SensorMotionMode.HANDHELD_SIMULATION -> {
                val takeInfo = if (config.recordedKeyframes.isNotEmpty()) {
                    ", Captured ${config.recordedKeyframes.size}kf (${"%.1f".format(config.recordedDurationMs / 1000f)}s)"
                } else {
                    ""
                }
                "Simulated ${config.preset.label} Camera Motion for Scene #${config.sceneNumber} " +
                    "(Intensity $intensityPct%, ${"%.2f".format(config.frequencyHz)}Hz, " +
                    "$horizonTag, Damping $dampingPct%$dutchTag$takeInfo) @ ${config.targetFps}fps"
            }
        }
    }

    fun toJson(config: SensorMotionProjectConfig, existingParametersJson: String = "{}"): String {
        val root = runCatching {
            if (existingParametersJson.isBlank()) JSONObject() else JSONObject(existingParametersJson)
        }.getOrElse { JSONObject() }

        val compactedKeyframes = downsampleKeyframes(config.recordedKeyframes, MAX_PERSISTED_KEYFRAMES)
        val motionObj = JSONObject().apply {
            put("sceneNumber", config.sceneNumber)
            put("mode", config.mode.name)
            put("preset", config.preset.name)
            put("intensity", config.intensity.toDouble())
            put("frequencyHz", config.frequencyHz.toDouble())
            put("stabilizationDamping", config.stabilizationDamping.toDouble())
            put("dutchRollBiasDeg", config.dutchRollBiasDeg.toDouble())
            put("lockHorizon", config.lockHorizon)
            put("targetFps", config.targetFps)
            put("recordedDurationMs", config.recordedDurationMs)
            put("cameraDirectiveSummary", config.resolvedDirective())
            put("savedAtEpochMs", config.savedAtEpochMs)

            val arr = JSONArray()
            compactedKeyframes.forEach { kf ->
                arr.put(
                    JSONObject().apply {
                        put("t", kf.timestampMs)
                        put("p", (kf.pitchDeg * 10f).roundToInt() / 10.0)
                        put("r", (kf.rollDeg * 10f).roundToInt() / 10.0)
                        put("y", (kf.yawDeg * 10f).roundToInt() / 10.0)
                        put("m", (kf.accelMagnitude * 100f).roundToInt() / 100.0)
                        put("c", kf.cue.take(40))
                    }
                )
            }
            put("keyframes", arr)
        }

        root.put("sensorMotionEngine", motionObj)
        return root.toString()
    }

    fun fromJson(parametersJson: String?): SensorMotionProjectConfig? {
        if (parametersJson.isNullOrBlank()) return null
        return runCatching {
            val root = JSONObject(parametersJson)
            val obj = root.optJSONObject("sensorMotionEngine") ?: return null
            val mode = runCatching { SensorMotionMode.valueOf(obj.optString("mode")) }
                .getOrDefault(SensorMotionMode.LIVE_SENSOR_RECORDING)
            val preset = runCatching { HandheldMotionPreset.valueOf(obj.optString("preset")) }
                .getOrDefault(HandheldMotionPreset.DOCUMENTARY_HANDHELD)
            val framesArr = obj.optJSONArray("keyframes")
            val frames = buildList {
                if (framesArr != null) {
                    for (i in 0 until framesArr.length()) {
                        val item = framesArr.optJSONObject(i) ?: continue
                        add(
                            SensorMotionKeyframe(
                                timestampMs = item.optLong("t", 0L),
                                pitchDeg = item.optDouble("p", 0.0).toFloat(),
                                rollDeg = item.optDouble("r", 0.0).toFloat(),
                                yawDeg = item.optDouble("y", 0.0).toFloat(),
                                accelMagnitude = item.optDouble("m", 9.81).toFloat(),
                                cue = item.optString("c", "Locked")
                            )
                        )
                    }
                }
            }
            SensorMotionProjectConfig(
                sceneNumber = obj.optInt("sceneNumber", 1).coerceAtLeast(1),
                mode = mode,
                preset = preset,
                intensity = obj.optDouble("intensity", preset.defaultIntensity.toDouble()).toFloat().coerceIn(0f, 1f),
                frequencyHz = obj.optDouble("frequencyHz", preset.defaultFrequencyHz.toDouble()).toFloat().coerceIn(0.2f, 4.0f),
                stabilizationDamping = obj.optDouble("stabilizationDamping", preset.defaultDamping.toDouble()).toFloat().coerceIn(0f, 1f),
                dutchRollBiasDeg = obj.optDouble("dutchRollBiasDeg", preset.defaultDutchBiasDeg.toDouble()).toFloat().coerceIn(-15f, 15f),
                lockHorizon = obj.optBoolean("lockHorizon", true),
                targetFps = obj.optInt("targetFps", 24),
                recordedDurationMs = obj.optLong("recordedDurationMs", 0L).coerceAtLeast(0L),
                recordedKeyframes = frames,
                cameraDirectiveSummary = obj.optString("cameraDirectiveSummary", ""),
                savedAtEpochMs = obj.optLong("savedAtEpochMs", 0L)
            )
        }.getOrNull()
    }

    private fun downsampleKeyframes(
        input: List<SensorMotionKeyframe>,
        maxCount: Int
    ): List<SensorMotionKeyframe> {
        if (input.size <= maxCount) return input
        val step = (input.size - 1).toFloat() / (maxCount - 1).toFloat()
        return List(maxCount) { i ->
            val idx = (i * step).roundToInt().coerceIn(0, input.lastIndex)
            input[idx]
        }
    }
}
