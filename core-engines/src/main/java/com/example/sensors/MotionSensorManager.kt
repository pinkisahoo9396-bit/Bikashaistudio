package com.example.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.example.data.models.SensorMotionData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Real-time Android IMU hardware sensor controller for the Cinema Studio Sensor Motion Engine.
 *
 * Uses Android's [SensorManager] (`TYPE_ROTATION_VECTOR`, `TYPE_GYROSCOPE`, `TYPE_ACCELEROMETER`)
 * to stream calibrated 3-axis orientation telemetry, support zero-point taring, and record
 * timestamped camera movement keyframes for scene production.
 */
class MotionSensorManager(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyroscope = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val rotationVector = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    private val _hardwareCapabilities = MutableStateFlow(
        SensorHardwareCapabilities(
            hasAccelerometer = accelerometer != null,
            hasGyroscope = gyroscope != null,
            hasRotationVector = rotationVector != null
        )
    )
    val hardwareCapabilities: StateFlow<SensorHardwareCapabilities> = _hardwareCapabilities.asStateFlow()

    private val _sensorData = MutableStateFlow(SensorMotionData())
    val sensorData: StateFlow<SensorMotionData> = _sensorData.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordedTake = MutableStateFlow<List<SensorMotionKeyframe>>(emptyList())
    val recordedTake: StateFlow<List<SensorMotionKeyframe>> = _recordedTake.asStateFlow()

    private val _recordingDurationMs = MutableStateFlow(0L)
    val recordingDurationMs: StateFlow<Long> = _recordingDurationMs.asStateFlow()

    private var lastShakeTime: Long = 0L
    private var lastGyroTimestampNs: Long = 0L
    private var rawPitchDeg: Float = 0f
    private var rawRollDeg: Float = 0f
    private var rawYawDeg: Float = 0f
    private var zeroPitchOffset: Float = 0f
    private var zeroRollOffset: Float = 0f
    private var zeroYawOffset: Float = 0f
    private var hasRotationVectorReading: Boolean = false

    private var recordingStartMs: Long = 0L
    private var lastRecordedSampleMs: Long = 0L
    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)

    companion object {
        private const val MIN_SAMPLE_INTERVAL_MS = 50L // 20 Hz capture rate
        private const val MAX_RECORDED_KEYFRAMES = 240 // 12 seconds @ 20 Hz
    }

    fun startListening() {
        rotationVector?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        accelerometer?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        gyroscope?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    fun stopListening() {
        sensorManager?.unregisterListener(this)
    }

    /**
     * Sets the current physical device orientation as the 0° / 0° / 0° reference origin.
     */
    fun calibrateZeroPoint() {
        zeroPitchOffset = rawPitchDeg
        zeroRollOffset = rawRollDeg
        zeroYawOffset = rawYawDeg
        _sensorData.value = _sensorData.value.copy(
            pitch = 0f,
            roll = 0f,
            yaw = 0f,
            activeMotionMode = "Zero-Point Calibrated (Locked)",
            isStabilized = true
        )
    }

    /**
     * Begins capturing live hardware sensor keyframes into [recordedTake].
     */
    fun startRecording() {
        recordingStartMs = System.currentTimeMillis()
        lastRecordedSampleMs = 0L
        _recordedTake.value = emptyList()
        _recordingDurationMs.value = 0L
        _isRecording.value = true

        // Capture initial t=0 anchor frame from current sensor reading
        val current = _sensorData.value
        appendKeyframe(
            elapsedMs = 0L,
            pitch = current.pitch,
            roll = current.roll,
            yaw = current.yaw,
            magnitude = current.tiltMagnitude,
            cue = current.activeMotionMode
        )
    }

    /**
     * Stops active recording and returns the captured keyframes.
     */
    fun stopRecording(): List<SensorMotionKeyframe> {
        if (_isRecording.value) {
            val elapsed = (System.currentTimeMillis() - recordingStartMs).coerceAtLeast(0L)
            val current = _sensorData.value
            if (_recordedTake.value.size < MAX_RECORDED_KEYFRAMES &&
                (_recordedTake.value.lastOrNull()?.timestampMs ?: -1L) < elapsed
            ) {
                appendKeyframe(
                    elapsedMs = elapsed,
                    pitch = current.pitch,
                    roll = current.roll,
                    yaw = current.yaw,
                    magnitude = current.tiltMagnitude,
                    cue = current.activeMotionMode
                )
            }
            _recordingDurationMs.value = elapsed.coerceAtLeast(_recordingDurationMs.value)
            _isRecording.value = false
        }
        return _recordedTake.value
    }

    fun clearRecordedTake() {
        _isRecording.value = false
        _recordedTake.value = emptyList()
        _recordingDurationMs.value = 0L
    }

    /**
     * Allows injecting a pre-recorded or simulated take (e.g., when loading saved project state
     * or capturing a handheld simulation pass).
     */
    fun replaceRecordedTake(frames: List<SensorMotionKeyframe>, durationMs: Long) {
        _isRecording.value = false
        _recordedTake.value = frames
        _recordingDurationMs.value = durationMs.coerceAtLeast(
            frames.lastOrNull()?.timestampMs ?: 0L
        )
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return

        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientationAngles)
                rawYawDeg = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
                rawPitchDeg = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()
                rawRollDeg = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()
                hasRotationVectorReading = true

                val pitch = (rawPitchDeg - zeroPitchOffset).coerceIn(-60f, 60f)
                val roll = (rawRollDeg - zeroRollOffset).coerceIn(-60f, 60f)
                val yaw = normalizeAngleDeg(rawYawDeg - zeroYawOffset).coerceIn(-90f, 90f)
                val current = _sensorData.value
                val mode = classifyMotionCue(pitch, roll, yaw, current.tiltMagnitude)

                val updated = current.copy(
                    pitch = pitch,
                    roll = roll,
                    yaw = yaw,
                    activeMotionMode = mode,
                    isStabilized = (System.currentTimeMillis() - lastShakeTime > 800L)
                )
                _sensorData.value = updated
                captureSampleIfRecording(updated)
            }

            Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val magnitude = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
                val current = _sensorData.value

                if (magnitude > 15f) {
                    lastShakeTime = System.currentTimeMillis()
                }

                val pitch: Float
                val roll: Float
                if (!hasRotationVectorReading) {
                    rawPitchDeg = y * 4.5f
                    rawRollDeg = x * 4.5f
                    pitch = (rawPitchDeg - zeroPitchOffset).coerceIn(-60f, 60f)
                    roll = (rawRollDeg - zeroRollOffset).coerceIn(-60f, 60f)
                } else {
                    pitch = current.pitch
                    roll = current.roll
                }

                val mode = classifyMotionCue(pitch, roll, current.yaw, magnitude)
                val updated = current.copy(
                    pitch = pitch,
                    roll = roll,
                    tiltMagnitude = magnitude,
                    activeMotionMode = mode,
                    isStabilized = (System.currentTimeMillis() - lastShakeTime > 800L)
                )
                _sensorData.value = updated
                captureSampleIfRecording(updated)
            }

            Sensor.TYPE_GYROSCOPE -> {
                val gyroX = event.values[0]
                val gyroY = event.values[1]
                val gyroZ = event.values[2]
                if (!hasRotationVectorReading && lastGyroTimestampNs != 0L) {
                    val dtSec = ((event.timestamp - lastGyroTimestampNs) / 1_000_000_000.0f)
                        .coerceIn(0f, 0.2f)
                    rawYawDeg = normalizeAngleDeg(rawYawDeg + Math.toDegrees((gyroZ * dtSec).toDouble()).toFloat())
                }
                lastGyroTimestampNs = event.timestamp

                val current = _sensorData.value
                val nextYaw = if (!hasRotationVectorReading) {
                    normalizeAngleDeg(rawYawDeg - zeroYawOffset).coerceIn(-90f, 90f)
                } else {
                    current.yaw
                }
                val nextMode = if (abs(gyroX) > 1.5f || abs(gyroY) > 1.5f || abs(gyroZ) > 1.5f) {
                    "Ultra Dynamic Smooth Pan"
                } else {
                    current.activeMotionMode
                }
                val updated = current.copy(yaw = nextYaw, activeMotionMode = nextMode)
                _sensorData.value = updated
                captureSampleIfRecording(updated)
            }
        }
    }

    private fun captureSampleIfRecording(data: SensorMotionData) {
        if (!_isRecording.value) return
        val now = System.currentTimeMillis()
        if (now - lastRecordedSampleMs < MIN_SAMPLE_INTERVAL_MS) return
        val elapsed = (now - recordingStartMs).coerceAtLeast(0L)
        appendKeyframe(
            elapsedMs = elapsed,
            pitch = data.pitch,
            roll = data.roll,
            yaw = data.yaw,
            magnitude = data.tiltMagnitude,
            cue = data.activeMotionMode
        )
        lastRecordedSampleMs = now
        _recordingDurationMs.value = elapsed
        if (_recordedTake.value.size >= MAX_RECORDED_KEYFRAMES) {
            _isRecording.value = false
        }
    }

    private fun appendKeyframe(
        elapsedMs: Long,
        pitch: Float,
        roll: Float,
        yaw: Float,
        magnitude: Float,
        cue: String
    ) {
        _recordedTake.value = _recordedTake.value + SensorMotionKeyframe(
            timestampMs = elapsedMs,
            pitchDeg = pitch,
            rollDeg = roll,
            yawDeg = yaw,
            accelMagnitude = magnitude,
            cue = cue
        )
    }

    private fun classifyMotionCue(
        pitch: Float,
        roll: Float,
        yaw: Float,
        magnitude: Float
    ): String = when {
        magnitude > 15f -> "Auto-Stabilize Shake Motion"
        abs(yaw) > 30f && yaw > 0f -> "Orbital Pan Right (Gyro)"
        abs(yaw) > 30f && yaw < 0f -> "Orbital Pan Left (Gyro)"
        abs(roll) > 25f && roll > 0f -> "Cinematic Roll Left (Sensor Active)"
        abs(roll) > 25f && roll < 0f -> "Cinematic Roll Right (Sensor Active)"
        abs(pitch) > 25f && pitch > 0f -> "Dolly Tilt Up"
        abs(pitch) > 25f && pitch < 0f -> "Dolly Tilt Down"
        else -> "Direct Sensor Motion Tracking (Locked)"
    }

    private fun normalizeAngleDeg(angle: Float): Float {
        var a = angle % 360f
        if (a > 180f) a -= 360f
        if (a < -180f) a += 360f
        return a
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
