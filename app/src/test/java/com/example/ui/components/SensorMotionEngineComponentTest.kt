package com.example.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.models.SensorMotionData
import com.example.sensors.HandheldMotionPreset
import com.example.sensors.HandheldMotionSynthesizer
import com.example.sensors.SensorHardwareCapabilities
import com.example.sensors.SensorMotionConfigCodec
import com.example.sensors.SensorMotionKeyframe
import com.example.sensors.SensorMotionMode
import com.example.sensors.SensorMotionProjectConfig
import com.example.ui.theme.DarkCinematicTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class SensorMotionEngineComponentTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun codecAndSynthesizer_roundTripPreservesConfigAndDownsamplesKeyframes() {
        val longTake = HandheldMotionSynthesizer.generateSimulatedTake(
            preset = HandheldMotionPreset.BOURNE_ACTION,
            intensity = 0.85f,
            frequencyHz = 2.4f,
            stabilizationDamping = 0.30f,
            dutchRollBiasDeg = 4.0f,
            lockHorizon = false,
            durationMs = 8000L,
            stepMs = 40L
        )
        assertTrue("Expected > 100 generated keyframes", longTake.size > 100)

        val original = SensorMotionProjectConfig(
            sceneNumber = 7,
            mode = SensorMotionMode.HANDHELD_SIMULATION,
            preset = HandheldMotionPreset.BOURNE_ACTION,
            intensity = 0.85f,
            frequencyHz = 2.4f,
            stabilizationDamping = 0.30f,
            dutchRollBiasDeg = 4.0f,
            lockHorizon = false,
            targetFps = 60,
            recordedDurationMs = 8000L,
            recordedKeyframes = longTake,
            savedAtEpochMs = 1760000000000L
        )

        val json = SensorMotionConfigCodec.toJson(original, """{"cameraBody":"ARRI Alexa 65"}""")
        assertTrue("Should preserve unrelated project parameters", json.contains("ARRI Alexa 65"))

        val restored = SensorMotionConfigCodec.fromJson(json)
        assertNotNull(restored)
        assertEquals(7, restored?.sceneNumber)
        assertEquals(SensorMotionMode.HANDHELD_SIMULATION, restored?.mode)
        assertEquals(HandheldMotionPreset.BOURNE_ACTION, restored?.preset)
        assertEquals(60, restored?.targetFps)
        assertEquals(false, restored?.lockHorizon)
        assertTrue("Downsampled keyframes must fit compact limit", (restored?.recordedKeyframes?.size ?: 0) <= 96)
        assertTrue(restored?.cameraDirectiveSummary.orEmpty().contains("Action Chase Shake"))
    }

    @Test
    fun liveSensorMode_recordsCameraMovementCalibratesAndSavesToProjectState() {
        var isRecordingState by mutableStateOf(false)
        var capturedFrames by mutableStateOf<List<SensorMotionKeyframe>>(emptyList())
        var durationState by mutableLongStateOf(0L)
        var calibrated = false
        var savedConfig: SensorMotionProjectConfig? = null

        val sampleFrames = listOf(
            SensorMotionKeyframe(0L, 0f, 0f, 0f, 9.81f, "Locked"),
            SensorMotionKeyframe(1200L, 14.5f, -5.2f, 22.0f, 10.6f, "Dolly Tilt Up"),
            SensorMotionKeyframe(2500L, 6.0f, 2.0f, -18.4f, 10.1f, "Orbital Pan Left")
        )

        composeTestRule.setContent {
            DarkCinematicTheme {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    SensorMotionEngineComponent(
                        projectTitle = "MAYAAVI: ULTRA",
                        sceneNumber = 3,
                        liveSensorData = SensorMotionData(
                            pitch = 14.5f,
                            roll = -5.2f,
                            yaw = 22.0f,
                            tiltMagnitude = 10.6f,
                            activeMotionMode = "Dolly Tilt Up",
                            isStabilized = true
                        ),
                        hardwareCapabilities = SensorHardwareCapabilities(
                            hasAccelerometer = true,
                            hasGyroscope = true,
                            hasRotationVector = true
                        ),
                        isRecording = isRecordingState,
                        recordedKeyframes = capturedFrames,
                        recordingDurationMs = durationState,
                        savedConfig = SensorMotionProjectConfig(sceneNumber = 3),
                        saveStatusMessage = null,
                        onCalibrateZero = { calibrated = true },
                        onStartRecording = { isRecordingState = true },
                        onStopRecording = {
                            isRecordingState = false
                            capturedFrames = sampleFrames
                            durationState = 2500L
                        },
                        onClearTake = {
                            capturedFrames = emptyList()
                            durationState = 0L
                        },
                        onCaptureSimulatedTake = { frames, dur ->
                            capturedFrames = frames
                            durationState = dur
                        },
                        onSaveConfig = { savedConfig = it },
                        onApplyToVideoStudio = {},
                        onDismissSaveMessage = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("sensor_motion_viewfinder").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sensor_motion_hardware_status").assertIsDisplayed()

        // Calibrate zero point
        composeTestRule.onNodeWithTag("sensor_motion_calibrate_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue("Expected zero calibration callback", calibrated)

        // Start & stop hardware sensor recording
        composeTestRule.onNodeWithTag("sensor_motion_record_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sensor_motion_stop_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Save recorded motion take into project state
        composeTestRule.onNodeWithTag("sensor_motion_save_project_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertNotNull("Expected saved SensorMotionProjectConfig", savedConfig)
        assertEquals(3, savedConfig?.sceneNumber)
        assertEquals(SensorMotionMode.LIVE_SENSOR_RECORDING, savedConfig?.mode)
        assertEquals(3, savedConfig?.recordedKeyframes?.size)
        assertEquals(2500L, savedConfig?.recordedDurationMs)
        assertTrue(savedConfig?.cameraDirectiveSummary.orEmpty().contains("Recorded 6-DoF Sensor Camera Take"))
    }

    @Test
    fun handheldSimulationMode_selectsPresetCapturesTakeAndSavesToProjectState() {
        var capturedFrames by mutableStateOf<List<SensorMotionKeyframe>>(emptyList())
        var durationState by mutableLongStateOf(0L)
        var savedConfig: SensorMotionProjectConfig? = null

        composeTestRule.setContent {
            DarkCinematicTheme {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    SensorMotionEngineComponent(
                        projectTitle = "NEON MONSOON",
                        sceneNumber = 5,
                        liveSensorData = SensorMotionData(),
                        hardwareCapabilities = SensorHardwareCapabilities(),
                        isRecording = false,
                        recordedKeyframes = capturedFrames,
                        recordingDurationMs = durationState,
                        savedConfig = SensorMotionProjectConfig(sceneNumber = 5),
                        saveStatusMessage = null,
                        onCalibrateZero = {},
                        onStartRecording = {},
                        onStopRecording = {},
                        onClearTake = {},
                        onCaptureSimulatedTake = { frames, dur ->
                            capturedFrames = frames
                            durationState = dur
                        },
                        onSaveConfig = { savedConfig = it },
                        onApplyToVideoStudio = {},
                        onDismissSaveMessage = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Switch to Handheld Cinema Simulation mode
        composeTestRule.onNodeWithTag("sensor_motion_tab_sim").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Select Action Chase Shake preset
        composeTestRule.onNodeWithTag("sensor_motion_preset_bourne_action").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Capture deterministic 4s simulated handheld take
        composeTestRule.onNodeWithTag("sensor_motion_capture_sim_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue("Expected simulated take keyframes", capturedFrames.size >= 40)

        // Toggle Horizon Lock to FREE and pick 60fps
        composeTestRule.onNodeWithTag("sensor_motion_horizon_lock_toggle").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("sensor_motion_fps_60").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Persist configuration to project state
        composeTestRule.onNodeWithTag("sensor_motion_save_project_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertNotNull("Expected saved simulation config", savedConfig)
        assertEquals(5, savedConfig?.sceneNumber)
        assertEquals(SensorMotionMode.HANDHELD_SIMULATION, savedConfig?.mode)
        assertEquals(HandheldMotionPreset.BOURNE_ACTION, savedConfig?.preset)
        assertEquals(false, savedConfig?.lockHorizon)
        assertEquals(60, savedConfig?.targetFps)
        assertEquals(4000L, savedConfig?.recordedDurationMs)
        assertTrue(savedConfig?.cameraDirectiveSummary.orEmpty().contains("Action Chase Shake"))
    }
}
