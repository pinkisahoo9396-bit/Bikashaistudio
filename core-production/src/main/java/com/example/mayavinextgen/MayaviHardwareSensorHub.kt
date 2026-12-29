package com.example.mayavinextgen

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Display
import android.view.Surface
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import kotlin.math.sqrt

/**
 * Real zero-permission Android hardware sensor & foreground Anti-Theft Motion Alert hub.
 *
 * Uses [DisplayManager] (`getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0`)
 * for correct axis remapping across API 24–37+ without holding an Activity reference.
 *
 * Strictly transparent & Play-Policy safe:
 * - User-armed foreground motion alert only (zero covert recording, zero background stalking).
 * - Honestly marks missing sensors as unavailable on emulators or budget devices.
 */
class MayaviHardwareSensorHub(
    context: Context,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) : SensorEventListener {

    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val displayManager = appContext.getSystemService(DisplayManager::class.java)

    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyroscope = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val rotationVector = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val magnetometer = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    private val lightSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)
    private val proximitySensor = sensorManager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)
    private val gravitySensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)

    private val _capabilities = MutableStateFlow(
        SensorSuiteCapabilities(
            hasAccelerometer = accelerometer != null,
            hasGyroscope = gyroscope != null,
            hasRotationVector = rotationVector != null,
            hasMagnetometer = magnetometer != null,
            hasLightSensor = lightSensor != null,
            hasProximitySensor = proximitySensor != null,
            hasGravitySensor = gravitySensor != null
        )
    )
    val capabilities: StateFlow<SensorSuiteCapabilities> = _capabilities.asStateFlow()

    private val _telemetry = MutableStateFlow(LiveSensorTelemetry())
    val telemetry: StateFlow<LiveSensorTelemetry> = _telemetry.asStateFlow()

    private val _guardState = MutableStateFlow(GuardBaseline())
    val guardState: StateFlow<GuardBaseline> = _guardState.asStateFlow()

    private val _alertLog = MutableStateFlow<List<TamperAlertEvent>>(emptyList())
    val alertLog: StateFlow<List<TamperAlertEvent>> = _alertLog.asStateFlow()

    private val _activeAlertBanner = MutableStateFlow<TamperAlertEvent?>(null)
    val activeAlertBanner: StateFlow<TamperAlertEvent?> = _activeAlertBanner.asStateFlow()

    private var hasGravityReading = false
    private var gravX = 0f
    private var gravY = 0f
    private var gravZ = 0f
    private var lastWaveformMs = 0L

    private val rotMatrix = FloatArray(9)
    private val remappedMatrix = FloatArray(9)
    private val orientation = FloatArray(3)

    companion object {
        private const val MAX_WAVEFORM_SAMPLES = 40
        private const val WAVEFORM_INTERVAL_MS = 80L
        private const val MAX_ALERT_HISTORY = 25
    }

    fun start() {
        val sm = sensorManager ?: return
        listOfNotNull(
            accelerometer,
            gyroscope,
            rotationVector,
            magnetometer,
            lightSensor,
            proximitySensor,
            gravitySensor
        ).forEach { sensor ->
            sm.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
        }
        _telemetry.value = _telemetry.value.copy(
            isListening = true,
            displayRotationDegrees = currentDisplayRotationDegrees()
        )
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
        _telemetry.value = _telemetry.value.copy(isListening = false)
    }

    fun armTheftGuard(sensitivity: GuardSensitivity) {
        if (!_telemetry.value.isListening) {
            start()
        }
        val current = _telemetry.value
        _guardState.value = GuardBaseline(
            armed = true,
            sensitivity = sensitivity,
            baselinePitchDeg = current.pitchDeg,
            baselineRollDeg = current.rollDeg,
            baselineProximityNear = current.isProximityNear,
            lastAlertEpochMs = 0L
        )
        _activeAlertBanner.value = null
    }

    fun setGuardSensitivity(sensitivity: GuardSensitivity) {
        _guardState.value = _guardState.value.copy(sensitivity = sensitivity)
    }

    fun disarmTheftGuard() {
        _guardState.value = _guardState.value.copy(armed = false)
        _activeAlertBanner.value = null
    }

    fun dismissAlertBanner() {
        _activeAlertBanner.value = null
    }

    fun clearAlerts() {
        _alertLog.value = emptyList()
        _activeAlertBanner.value = null
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        val now = clockMs()
        val displayRot = currentDisplayRotation()
        val displayDeg = rotationToDegrees(displayRot)
        val current = _telemetry.value

        val updated = when (event.sensor.type) {
            Sensor.TYPE_GRAVITY -> {
                gravX = event.values[0]
                gravY = event.values[1]
                gravZ = event.values[2]
                hasGravityReading = true
                current
            }
            Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val mag = sqrt(x * x + y * y + z * z)
                val delta = MotionAndTheftGuardEvaluator.computeLinearDeltaMs2(
                    x = x,
                    y = y,
                    z = z,
                    gravityX = gravX,
                    gravityY = gravY,
                    gravityZ = gravZ,
                    hasGravitySensor = hasGravityReading
                )
                val nextWave = if (now - lastWaveformMs >= WAVEFORM_INTERVAL_MS) {
                    lastWaveformMs = now
                    (current.waveformHistory + delta.coerceAtMost(12f)).takeLast(MAX_WAVEFORM_SAMPLES)
                } else {
                    current.waveformHistory
                }
                current.copy(
                    accelX = x,
                    accelY = y,
                    accelZ = z,
                    accelMagnitudeMs2 = mag,
                    linearMotionDeltaMs2 = delta,
                    displayRotationDegrees = displayDeg,
                    waveformHistory = nextWave,
                    lastSampleEpochMs = now
                )
            }
            Sensor.TYPE_GYROSCOPE -> {
                val gx = event.values[0]
                val gy = event.values[1]
                val gz = event.values[2]
                val speed = sqrt(gx * gx + gy * gy + gz * gz)
                current.copy(
                    gyroAngularSpeedRadS = speed,
                    displayRotationDegrees = displayDeg,
                    lastSampleEpochMs = now
                )
            }
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                val (axisX, axisY) = remapAxesForRotation(displayRot)
                SensorManager.remapCoordinateSystem(rotMatrix, axisX, axisY, remappedMatrix)
                SensorManager.getOrientation(remappedMatrix, orientation)
                current.copy(
                    yawDeg = Math.toDegrees(orientation[0].toDouble()).toFloat(),
                    pitchDeg = Math.toDegrees(orientation[1].toDouble()).toFloat(),
                    rollDeg = Math.toDegrees(orientation[2].toDouble()).toFloat(),
                    displayRotationDegrees = displayDeg,
                    lastSampleEpochMs = now
                )
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                val mx = event.values[0]
                val my = event.values[1]
                val mz = event.values[2]
                val totalUt = sqrt(mx * mx + my * my + mz * mz)
                val heading = MotionAndTheftGuardEvaluator.computeCompassHeadingDeg(mx, my)
                current.copy(
                    magneticFieldUt = totalUt,
                    compassHeadingDeg = heading,
                    lastSampleEpochMs = now
                )
            }
            Sensor.TYPE_LIGHT -> {
                val lux = event.values[0].coerceAtLeast(0f)
                current.copy(
                    ambientLux = lux,
                    lightClass = MotionAndTheftGuardEvaluator.classifyAmbientLight(lux),
                    lastSampleEpochMs = now
                )
            }
            Sensor.TYPE_PROXIMITY -> {
                val maxRange = event.sensor.maximumRange.coerceAtLeast(0.1f)
                val isNear = event.values[0] < minOf(5f, maxRange)
                current.copy(
                    isProximityNear = isNear,
                    lastSampleEpochMs = now
                )
            }
            else -> current
        }

        _telemetry.value = updated

        if (_guardState.value.armed) {
            val alert = MotionAndTheftGuardEvaluator.evaluate(
                baseline = _guardState.value,
                telemetry = updated,
                nowMs = now,
                eventIdProvider = { "talert_${UUID.randomUUID().toString().take(8)}" }
            )
            if (alert != null) {
                _guardState.value = _guardState.value.copy(lastAlertEpochMs = now)
                _activeAlertBanner.value = alert
                _alertLog.value = (listOf(alert) + _alertLog.value).take(MAX_ALERT_HISTORY)
                triggerSafeHapticPulse()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun currentDisplayRotation(): Int =
        displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0

    private fun currentDisplayRotationDegrees(): Int = rotationToDegrees(currentDisplayRotation())

    private fun rotationToDegrees(rotation: Int): Int = when (rotation) {
        Surface.ROTATION_90 -> 90
        Surface.ROTATION_180 -> 180
        Surface.ROTATION_270 -> 270
        else -> 0
    }

    private fun remapAxesForRotation(rotation: Int): Pair<Int, Int> = when (rotation) {
        Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
        Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
        Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
        else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
    }

    private fun triggerSafeHapticPulse() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(
                        VibrationEffect.createWaveform(longArrayOf(0L, 180L, 80L, 220L), -1)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(250L)
                }
            }
        }
    }
}
