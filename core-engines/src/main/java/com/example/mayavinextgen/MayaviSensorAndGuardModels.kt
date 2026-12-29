package com.example.mayavinextgen

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * Hardware availability snapshot for zero-permission Android sensors.
 * Honestly marks absent sensors on emulators or budget devices as false.
 */
data class SensorSuiteCapabilities(
    val hasAccelerometer: Boolean = false,
    val hasGyroscope: Boolean = false,
    val hasRotationVector: Boolean = false,
    val hasMagnetometer: Boolean = false,
    val hasLightSensor: Boolean = false,
    val hasProximitySensor: Boolean = false,
    val hasGravitySensor: Boolean = false
) {
    val availableCount: Int
        get() = listOf(
            hasAccelerometer,
            hasGyroscope,
            hasRotationVector,
            hasMagnetometer,
            hasLightSensor,
            hasProximitySensor,
            hasGravitySensor
        ).count { it }

    val totalSupported: Int get() = 7
}

enum class AmbientLightClass(val labelHi: String, val labelEn: String) {
    UNKNOWN("डेटा नहीं", "No Data"),
    DARK_NIGHT("अंधेरा / नाइट", "Dark / Night"),
    INDOOR_DIM("कम रोशनी", "Indoor Dim"),
    STUDIO_NORMAL("स्टूडियो / सामान्य", "Studio Normal"),
    BRIGHT_OUTDOOR("तेज़ रोशनी / आउटडोर", "Bright Outdoor")
}

data class LiveSensorTelemetry(
    val isListening: Boolean = false,
    val accelX: Float = 0f,
    val accelY: Float = 0f,
    val accelZ: Float = 0f,
    val accelMagnitudeMs2: Float = 0f,
    val linearMotionDeltaMs2: Float = 0f,
    val gyroAngularSpeedRadS: Float = 0f,
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val yawDeg: Float = 0f,
    val magneticFieldUt: Float = 0f,
    val compassHeadingDeg: Float? = null,
    val ambientLux: Float? = null,
    val lightClass: AmbientLightClass = AmbientLightClass.UNKNOWN,
    val isProximityNear: Boolean? = null,
    val displayRotationDegrees: Int = 0,
    val waveformHistory: List<Float> = emptyList(),
    val lastSampleEpochMs: Long = 0L
) {
    val motionStateLabelEn: String
        get() = when {
            !isListening -> "Standby"
            linearMotionDeltaMs2 >= 5.5f -> "Strong Impact / Shake"
            linearMotionDeltaMs2 >= 2.2f -> "Active Movement"
            linearMotionDeltaMs2 >= 0.7f -> "Subtle Shift"
            else -> "Stationary"
        }

    fun compactContextSummary(): String {
        val luxPart = ambientLux?.let { "${it.toInt()} lux (${lightClass.labelEn})" } ?: "Light N/A"
        val compassPart = compassHeadingDeg?.let { "${it.toInt()}°" } ?: "Compass N/A"
        val proxPart = when (isProximityNear) {
            true -> "Near/Covered"
            false -> "Clear"
            null -> "Proximity N/A"
        }
        return "Motion=${motionStateLabelEn} (Δ=${"%.2f".format(linearMotionDeltaMs2)} m/s²), Tilt=P:${"%.1f".format(pitchDeg)}°/R:${"%.1f".format(rollDeg)}°, Compass=$compassPart, Light=$luxPart, Proximity=$proxPart"
    }
}

enum class GuardSensitivity(
    val labelHi: String,
    val labelEn: String,
    val linearAccelThresholdMs2: Float,
    val gyroThresholdRadS: Float,
    val tiltDeltaThresholdDeg: Float
) {
    HIGH("उच्च", "High", 1.6f, 0.8f, 12f),
    BALANCED("संतुलित", "Balanced", 3.0f, 1.5f, 22f),
    LOW("कम", "Low", 5.5f, 2.8f, 38f)
}

enum class TamperTriggerType(val code: String, val labelHi: String, val labelEn: String) {
    MOVEMENT_PICKUP("MOVEMENT_PICKUP", "अचानक हरकत / उठाया गया", "Sudden Movement / Pickup"),
    SHAKE_IMPACT("SHAKE_IMPACT", "झटका / इम्पैक्ट", "Shake / Impact"),
    ROTATION_TILT("ROTATION_TILT", "कोण बदलाव / घुमाव", "Tilt / Rotation Shift"),
    PROXIMITY_UNCOVERED("PROXIMITY_UNCOVERED", "कवर / प्रॉक्सिमिटी हटाई गई", "Proximity Uncovered")
}

data class TamperAlertEvent(
    val eventId: String,
    val timestampMs: Long,
    val triggerType: TamperTriggerType,
    val measuredValue: Float,
    val threshold: Float,
    val messageHi: String,
    val messageEn: String
)

data class GuardBaseline(
    val armed: Boolean = false,
    val sensitivity: GuardSensitivity = GuardSensitivity.BALANCED,
    val baselinePitchDeg: Float = 0f,
    val baselineRollDeg: Float = 0f,
    val baselineProximityNear: Boolean? = null,
    val lastAlertEpochMs: Long = 0L
)

/**
 * Pure, deterministic foreground Anti-Theft / Motion Alert evaluator.
 * Strictly user-armed, zero covert recording, zero background tracking.
 */
object MotionAndTheftGuardEvaluator {

    const val ALERT_COOLDOWN_MS = 2_500L
    const val STANDARD_GRAVITY_MS2 = 9.80665f

    fun classifyAmbientLight(lux: Float?): AmbientLightClass = when {
        lux == null || lux < 0f -> AmbientLightClass.UNKNOWN
        lux < 10f -> AmbientLightClass.DARK_NIGHT
        lux < 120f -> AmbientLightClass.INDOOR_DIM
        lux < 1_500f -> AmbientLightClass.STUDIO_NORMAL
        else -> AmbientLightClass.BRIGHT_OUTDOOR
    }

    fun computeLinearDeltaMs2(
        x: Float,
        y: Float,
        z: Float,
        gravityX: Float = 0f,
        gravityY: Float = 0f,
        gravityZ: Float = 0f,
        hasGravitySensor: Boolean = false
    ): Float {
        return if (hasGravitySensor) {
            val lx = x - gravityX
            val ly = y - gravityY
            val lz = z - gravityZ
            sqrt(lx * lx + ly * ly + lz * lz)
        } else {
            val mag = sqrt(x * x + y * y + z * z)
            abs(mag - STANDARD_GRAVITY_MS2)
        }
    }

    fun computeCompassHeadingDeg(magX: Float, magY: Float): Float {
        val deg = Math.toDegrees(atan2(magY.toDouble(), magX.toDouble())).toFloat()
        return (deg + 360f) % 360f
    }

    fun evaluate(
        baseline: GuardBaseline,
        telemetry: LiveSensorTelemetry,
        nowMs: Long,
        eventIdProvider: () -> String
    ): TamperAlertEvent? {
        if (!baseline.armed) return null
        if (baseline.lastAlertEpochMs > 0L && nowMs - baseline.lastAlertEpochMs < ALERT_COOLDOWN_MS) {
            return null
        }

        val sens = baseline.sensitivity
        val pitchShift = abs(telemetry.pitchDeg - baseline.baselinePitchDeg)
        val rollShift = abs(telemetry.rollDeg - baseline.baselineRollDeg)
        val maxTiltShift = maxOf(pitchShift, rollShift)

        // 1. Shake / strong impact takes highest priority
        if (telemetry.linearMotionDeltaMs2 >= sens.linearAccelThresholdMs2 * 2.0f) {
            return TamperAlertEvent(
                eventId = eventIdProvider(),
                timestampMs = nowMs,
                triggerType = TamperTriggerType.SHAKE_IMPACT,
                measuredValue = telemetry.linearMotionDeltaMs2,
                threshold = sens.linearAccelThresholdMs2 * 2.0f,
                messageHi = "चेतावनी: डिवाइस में तेज़ झटका (${"%.1f".format(telemetry.linearMotionDeltaMs2)} m/s²) मिला!",
                messageEn = "Alert: Strong impact/shake detected (${"%.1f".format(telemetry.linearMotionDeltaMs2)} m/s²)."
            )
        }

        // 2. Sudden movement / pickup
        if (telemetry.linearMotionDeltaMs2 >= sens.linearAccelThresholdMs2) {
            return TamperAlertEvent(
                eventId = eventIdProvider(),
                timestampMs = nowMs,
                triggerType = TamperTriggerType.MOVEMENT_PICKUP,
                measuredValue = telemetry.linearMotionDeltaMs2,
                threshold = sens.linearAccelThresholdMs2,
                messageHi = "चेतावनी: डिवाइस हिलाया या उठाया गया (${"%.1f".format(telemetry.linearMotionDeltaMs2)} m/s²)।",
                messageEn = "Alert: Device moved or picked up (${"%.1f".format(telemetry.linearMotionDeltaMs2)} m/s²)."
            )
        }

        // 3. Proximity uncovered (was covered/face-down or in pocket, now uncovered)
        if (baseline.baselineProximityNear == true && telemetry.isProximityNear == false) {
            return TamperAlertEvent(
                eventId = eventIdProvider(),
                timestampMs = nowMs,
                triggerType = TamperTriggerType.PROXIMITY_UNCOVERED,
                measuredValue = 1f,
                threshold = 1f,
                messageHi = "चेतावनी: डिवाइस का प्रॉक्सिमिटी कवर/जेब से बाहर निकाला गया।",
                messageEn = "Alert: Device uncovered from proximity/pocket."
            )
        }

        // 4. Rotation or significant tilt shift
        if (telemetry.gyroAngularSpeedRadS >= sens.gyroThresholdRadS || maxTiltShift >= sens.tiltDeltaThresholdDeg) {
            val measured = if (telemetry.gyroAngularSpeedRadS >= sens.gyroThresholdRadS) {
                telemetry.gyroAngularSpeedRadS
            } else {
                maxTiltShift
            }
            val limit = if (telemetry.gyroAngularSpeedRadS >= sens.gyroThresholdRadS) {
                sens.gyroThresholdRadS
            } else {
                sens.tiltDeltaThresholdDeg
            }
            return TamperAlertEvent(
                eventId = eventIdProvider(),
                timestampMs = nowMs,
                triggerType = TamperTriggerType.ROTATION_TILT,
                measuredValue = measured,
                threshold = limit,
                messageHi = "चेतावनी: डिवाइस का कोण या झुकाव बदला (${"%.1f".format(measured)})।",
                messageEn = "Alert: Device orientation shifted (${"%.1f".format(measured)})."
            )
        }

        return null
    }
}
