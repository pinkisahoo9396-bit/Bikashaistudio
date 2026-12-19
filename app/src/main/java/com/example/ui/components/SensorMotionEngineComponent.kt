package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.models.SensorMotionData
import com.example.sensors.HandheldMotionPreset
import com.example.sensors.HandheldMotionSynthesizer
import com.example.sensors.SensorHardwareCapabilities
import com.example.sensors.SensorMotionConfigCodec
import com.example.sensors.SensorMotionKeyframe
import com.example.sensors.SensorMotionMode
import com.example.sensors.SensorMotionProjectConfig
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.AdyaElectricRed
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianCore
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

/**
 * ViewModel-connected Sensor Motion Engine panel that automatically hydrates from and persists
 * to the active project's state (Room local cache + Cloud Firestore Engine 10 sync).
 */
@Composable
fun ProjectSensorMotionEngineCard(
    viewModel: CinemaStudioViewModel,
    selectedSceneNumber: Int? = null,
    modifier: Modifier = Modifier
) {
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val sensorData by viewModel.sensorData.collectAsStateWithLifecycle()
    val hardwareCaps by viewModel.sensorHardwareCapabilities.collectAsStateWithLifecycle()
    val isRecording by viewModel.isSensorMotionRecording.collectAsStateWithLifecycle()
    val recordedTake by viewModel.recordedSensorKeyframes.collectAsStateWithLifecycle()
    val recordingDurationMs by viewModel.sensorRecordingDurationMs.collectAsStateWithLifecycle()
    val savedConfig by viewModel.projectSensorMotionConfig.collectAsStateWithLifecycle()
    val saveMessage by viewModel.sensorMotionSaveMessage.collectAsStateWithLifecycle()

    val effectiveConfig = remember(savedConfig, selectedSceneNumber) {
        if (selectedSceneNumber != null) {
            savedConfig.copy(sceneNumber = selectedSceneNumber)
        } else {
            savedConfig
        }
    }

    SensorMotionEngineComponent(
        projectTitle = activeProject.title,
        sceneNumber = effectiveConfig.sceneNumber,
        liveSensorData = sensorData,
        hardwareCapabilities = hardwareCaps,
        isRecording = isRecording,
        recordedKeyframes = recordedTake.ifEmpty { effectiveConfig.recordedKeyframes },
        recordingDurationMs = if (recordedTake.isNotEmpty()) recordingDurationMs else effectiveConfig.recordedDurationMs,
        savedConfig = effectiveConfig,
        saveStatusMessage = saveMessage,
        onCalibrateZero = { viewModel.calibrateSensorMotionZero() },
        onStartRecording = { viewModel.startSensorMotionRecording() },
        onStopRecording = { viewModel.stopSensorMotionRecording() },
        onClearTake = { viewModel.clearSensorMotionRecording() },
        onCaptureSimulatedTake = { frames, durationMs ->
            viewModel.replaceSensorMotionTake(frames, durationMs)
        },
        onSaveConfig = { config -> viewModel.saveSensorMotionConfigToProject(config) },
        onApplyToVideoStudio = { config -> viewModel.applySensorMotionToVideoStudio(config) },
        onDismissSaveMessage = { viewModel.clearSensorMotionSaveMessage() },
        modifier = modifier
    )
}

/**
 * Stateless, reusable Sensor Motion Engine UI component.
 *
 * Allows directors to:
 * 1. Record real-time 6-DoF camera movements using Android hardware IMU sensors (Gyroscope,
 *    Accelerometer, Rotation Vector) with zero-point calibration and live horizon monitor.
 * 2. Simulate handheld cinematic camera rigs (Documentary, Steadicam, Action Chase, Intimate
 *    Breathing, Crane Arc, Whip Pan) with tunable intensity, pace frequency, horizon damping,
 *    and Dutch roll bias — clearly labeled as Simulation Mode.
 * 3. Save the resulting motion configuration and keyframe curves directly into the active project state.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SensorMotionEngineComponent(
    projectTitle: String,
    sceneNumber: Int,
    liveSensorData: SensorMotionData,
    hardwareCapabilities: SensorHardwareCapabilities,
    isRecording: Boolean,
    recordedKeyframes: List<SensorMotionKeyframe>,
    recordingDurationMs: Long,
    savedConfig: SensorMotionProjectConfig,
    saveStatusMessage: String?,
    onCalibrateZero: () -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onClearTake: () -> Unit,
    onCaptureSimulatedTake: (List<SensorMotionKeyframe>, Long) -> Unit,
    onSaveConfig: (SensorMotionProjectConfig) -> Unit,
    onApplyToVideoStudio: (SensorMotionProjectConfig) -> Unit,
    onDismissSaveMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by remember(savedConfig.savedAtEpochMs) { mutableStateOf(savedConfig.mode) }
    var preset by remember(savedConfig.savedAtEpochMs) { mutableStateOf(savedConfig.preset) }
    var intensity by remember(savedConfig.savedAtEpochMs) { mutableFloatStateOf(savedConfig.intensity) }
    var frequencyHz by remember(savedConfig.savedAtEpochMs) { mutableFloatStateOf(savedConfig.frequencyHz) }
    var damping by remember(savedConfig.savedAtEpochMs) { mutableFloatStateOf(savedConfig.stabilizationDamping) }
    var dutchBiasDeg by remember(savedConfig.savedAtEpochMs) { mutableFloatStateOf(savedConfig.dutchRollBiasDeg) }
    var lockHorizon by remember(savedConfig.savedAtEpochMs) { mutableStateOf(savedConfig.lockHorizon) }
    var targetFps by remember(savedConfig.savedAtEpochMs) { mutableIntStateOf(savedConfig.targetFps) }

    // Handheld simulator playback clock (runs only when user toggles preview on in Simulation mode)
    var isSimPreviewPlaying by remember { mutableStateOf(false) }
    var simElapsedSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(mode, isSimPreviewPlaying) {
        if (mode == SensorMotionMode.HANDHELD_SIMULATION && isSimPreviewPlaying) {
            while (isActive) {
                delay(50L)
                simElapsedSec += 0.05f
            }
        }
    }

    val simulatedTelemetry = remember(
        preset, intensity, frequencyHz, damping, dutchBiasDeg, lockHorizon, simElapsedSec
    ) {
        HandheldMotionSynthesizer.sample(
            preset = preset,
            intensity = intensity,
            frequencyHz = frequencyHz,
            stabilizationDamping = damping,
            dutchRollBiasDeg = dutchBiasDeg,
            lockHorizon = lockHorizon,
            elapsedSec = simElapsedSec
        )
    }

    val activeTelemetry = if (mode == SensorMotionMode.HANDHELD_SIMULATION) {
        simulatedTelemetry
    } else {
        liveSensorData
    }

    val workingConfig = remember(
        sceneNumber, mode, preset, intensity, frequencyHz, damping, dutchBiasDeg,
        lockHorizon, targetFps, recordingDurationMs, recordedKeyframes
    ) {
        val draft = SensorMotionProjectConfig(
            sceneNumber = sceneNumber,
            mode = mode,
            preset = preset,
            intensity = intensity,
            frequencyHz = frequencyHz,
            stabilizationDamping = damping,
            dutchRollBiasDeg = dutchBiasDeg,
            lockHorizon = lockHorizon,
            targetFps = targetFps,
            recordedDurationMs = recordingDurationMs,
            recordedKeyframes = recordedKeyframes
        )
        draft.copy(cameraDirectiveSummary = SensorMotionConfigCodec.compileCameraDirective(draft))
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianCore),
        border = BorderStroke(
            width = 1.2.dp,
            color = if (mode == SensorMotionMode.HANDHELD_SIMULATION) {
                CinemaGold.copy(alpha = 0.6f)
            } else {
                NeonEmerald.copy(alpha = 0.6f)
            }
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("sensor_motion_engine_component")
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF141925), ObsidianBlack))
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Sensors,
                        contentDescription = stringResource(R.string.sensor_motion_engine_title),
                        tint = if (mode == SensorMotionMode.HANDHELD_SIMULATION) CinemaGold else NeonEmerald,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.sensor_motion_engine_title),
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "$projectTitle • Scene #$sceneNumber",
                            color = TextSecondary,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val badgeColor = if (mode == SensorMotionMode.HANDHELD_SIMULATION) CinemaGold else NeonEmerald
                Surface(
                    color = badgeColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.6f)),
                    modifier = Modifier.testTag("sensor_motion_mode_badge")
                ) {
                    Text(
                        text = mode.badge,
                        color = badgeColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Mode Segmented Switcher (Live Hardware Sensor vs Handheld Cinema Simulation)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModeTogglePill(
                    title = stringResource(R.string.sensor_motion_mode_live),
                    selected = mode == SensorMotionMode.LIVE_SENSOR_RECORDING,
                    accent = NeonEmerald,
                    testTag = "sensor_motion_tab_live",
                    onClick = {
                        isSimPreviewPlaying = false
                        mode = SensorMotionMode.LIVE_SENSOR_RECORDING
                    },
                    modifier = Modifier.weight(1f)
                )
                ModeTogglePill(
                    title = stringResource(R.string.sensor_motion_mode_sim),
                    selected = mode == SensorMotionMode.HANDHELD_SIMULATION,
                    accent = CinemaGold,
                    testTag = "sensor_motion_tab_sim",
                    onClick = {
                        if (isRecording) onStopRecording()
                        mode = SensorMotionMode.HANDHELD_SIMULATION
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // Save Confirmation Banner
            if (!saveStatusMessage.isNullOrBlank()) {
                Surface(
                    color = NeonEmerald.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sensor_motion_status_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(16.dp))
                            Text(saveStatusMessage, color = TextPrimary, fontSize = 11.sp)
                        }
                        IconButton(
                            onClick = onDismissSaveMessage,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss status", tint = TextSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Live 6-DoF Director's Viewfinder Canvas
            SensorMotionViewfinderMonitor(
                telemetry = activeTelemetry,
                mode = mode,
                isRecording = isRecording,
                isSimPlaying = isSimPreviewPlaying,
                recordingDurationMs = recordingDurationMs,
                targetFps = targetFps,
                sceneNumber = sceneNumber
            )

            // Mode-Specific Controls
            if (mode == SensorMotionMode.LIVE_SENSOR_RECORDING) {
                LiveSensorControlsSection(
                    hardwareCapabilities = hardwareCapabilities,
                    isRecording = isRecording,
                    hasTake = recordedKeyframes.isNotEmpty(),
                    onCalibrateZero = onCalibrateZero,
                    onStartRecording = onStartRecording,
                    onStopRecording = onStopRecording,
                    onClearTake = onClearTake
                )
            } else {
                HandheldSimulationControlsSection(
                    selectedPreset = preset,
                    intensity = intensity,
                    frequencyHz = frequencyHz,
                    damping = damping,
                    dutchBiasDeg = dutchBiasDeg,
                    isSimPlaying = isSimPreviewPlaying,
                    onSelectPreset = { next ->
                        preset = next
                        intensity = next.defaultIntensity
                        frequencyHz = next.defaultFrequencyHz
                        damping = next.defaultDamping
                        dutchBiasDeg = next.defaultDutchBiasDeg
                    },
                    onIntensityChange = { intensity = it },
                    onFrequencyChange = { frequencyHz = it },
                    onDampingChange = { damping = it },
                    onDutchBiasChange = { dutchBiasDeg = it },
                    onTogglePreview = { isSimPreviewPlaying = !isSimPreviewPlaying },
                    onCaptureSimulatedTake = {
                        val frames = HandheldMotionSynthesizer.generateSimulatedTake(
                            preset = preset,
                            intensity = intensity,
                            frequencyHz = frequencyHz,
                            stabilizationDamping = damping,
                            dutchRollBiasDeg = dutchBiasDeg,
                            lockHorizon = lockHorizon,
                            durationMs = 4000L
                        )
                        onCaptureSimulatedTake(frames, 4000L)
                    }
                )
            }

            // Shared Stabilization, Horizon Lock & Frame Rate Row
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.8.dp, CharcoalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Horizon Stabilization Lock", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("Suppress roll tilt for Steadicam-grade cinema framing", color = TextSecondary, fontSize = 9.sp)
                        }
                        val lockAccent = if (lockHorizon) NeonEmerald else NeonAmber
                        Surface(
                            color = lockAccent.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, lockAccent.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { lockHorizon = !lockHorizon }
                                .testTag("sensor_motion_horizon_lock_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (lockHorizon) Icons.Default.Lock else Icons.Default.LockOpen,
                                    contentDescription = if (lockHorizon) "Horizon Locked" else "Horizon Free",
                                    tint = lockAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (lockHorizon) "LOCKED" else "FREE",
                                    color = lockAccent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("CAPTURE FPS:", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        listOf(24, 30, 60).forEach { fps ->
                            val selected = targetFps == fps
                            Surface(
                                color = if (selected) CyberCyan.copy(alpha = 0.2f) else StudioSurfaceVariant,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, if (selected) CyberCyan else CharcoalBorder),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { targetFps = fps }
                                    .testTag("sensor_motion_fps_$fps")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "${fps}fps",
                                        color = if (selected) CyberCyan else TextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = if (selected) FontWeight.Black else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Keyframe Curve Visualizer
            SensorMotionCurveGraph(
                keyframes = recordedKeyframes,
                durationMs = recordingDurationMs
            )

            // Compiled Directive Preview
            Surface(
                color = StudioBackground,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sensor_motion_directive_box")
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.sensor_motion_directive_label),
                        color = CinemaGold,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.7.sp
                    )
                    Text(
                        text = workingConfig.resolvedDirective(),
                        color = TextPrimary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 14.sp
                    )
                }
            }

            HorizontalDivider(color = CharcoalBorder)

            // Persist to Project State + Handoff CTAs
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onSaveConfig(workingConfig) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CinemaGold,
                        contentColor = StudioBackground
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("sensor_motion_save_project_btn")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.sensor_motion_save_project),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                OutlinedButton(
                    onClick = { onApplyToVideoStudio(workingConfig) },
                    border = BorderStroke(1.dp, CyberCyan),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("sensor_motion_send_video_btn")
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.sensor_motion_send_video),
                        color = CyberCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeTogglePill(
    title: String,
    selected: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) accent.copy(alpha = 0.2f) else StudioSurfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) accent else CharcoalBorder),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = title,
                color = if (selected) accent else TextSecondary,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Black else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveSensorControlsSection(
    hardwareCapabilities: SensorHardwareCapabilities,
    isRecording: Boolean,
    hasTake: Boolean,
    onCalibrateZero: () -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onClearTake: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Real Hardware Sensor Availability Indicator
        Surface(
            color = StudioSurfaceVariant,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(0.6.dp, CharcoalBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sensor_motion_hardware_status")
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "HARDWARE IMU STATUS",
                    color = TextMuted,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = hardwareCapabilities.summaryLabel(),
                    color = if (hardwareCapabilities.hasAnyMotionSensor) NeonEmerald else NeonAmber,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Record / Stop / Calibrate / Clear Controls
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!isRecording) {
                Button(
                    onClick = onStartRecording,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdyaElectricRed,
                        contentColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("sensor_motion_record_btn")
                ) {
                    Icon(Icons.Default.FiberManualRecord, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(stringResource(R.string.sensor_motion_start_rec), fontSize = 11.sp, fontWeight = FontWeight.Black)
                }
            } else {
                Button(
                    onClick = onStopRecording,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CinemaGold,
                        contentColor = StudioBackground
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("sensor_motion_stop_btn")
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(stringResource(R.string.sensor_motion_stop_rec), fontSize = 11.sp, fontWeight = FontWeight.Black)
                }
            }

            OutlinedButton(
                onClick = onCalibrateZero,
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("sensor_motion_calibrate_btn")
            ) {
                Icon(Icons.Default.CenterFocusStrong, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text(stringResource(R.string.sensor_motion_calibrate_zero), color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            if (hasTake && !isRecording) {
                OutlinedButton(
                    onClick = onClearTake,
                    border = BorderStroke(1.dp, CharcoalBorder),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("sensor_motion_clear_btn")
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.sensor_motion_clear_take), color = TextSecondary, fontSize = 10.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HandheldSimulationControlsSection(
    selectedPreset: HandheldMotionPreset,
    intensity: Float,
    frequencyHz: Float,
    damping: Float,
    dutchBiasDeg: Float,
    isSimPlaying: Boolean,
    onSelectPreset: (HandheldMotionPreset) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onFrequencyChange: (Float) -> Unit,
    onDampingChange: (Float) -> Unit,
    onDutchBiasChange: (Float) -> Unit,
    onTogglePreview: () -> Unit,
    onCaptureSimulatedTake: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "HANDHELD CINEMA RIG PRESETS (SIMULATION MODE)",
            color = CinemaGold,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.6.sp
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HandheldMotionPreset.entries.forEach { option ->
                val active = option == selectedPreset
                Surface(
                    color = if (active) CinemaGold.copy(alpha = 0.22f) else StudioSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (active) CinemaGold else CharcoalBorder),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectPreset(option) }
                        .testTag("sensor_motion_preset_${option.name.lowercase()}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = option.label,
                            color = if (active) CinemaGold else TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.Black else FontWeight.Medium
                        )
                    }
                }
            }
        }

        Text(
            text = selectedPreset.subtitle,
            color = TextSecondary,
            fontSize = 10.sp
        )

        // Preview & Capture Simulated Take Row
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onTogglePreview,
                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("sensor_motion_sim_preview_btn")
            ) {
                Icon(
                    imageVector = if (isSimPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = CinemaGold,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (isSimPlaying) "Pause Sim Preview" else "Live Sim Preview",
                    color = CinemaGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = onCaptureSimulatedTake,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberCyan,
                    contentColor = StudioBackground
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("sensor_motion_capture_sim_btn")
            ) {
                Icon(Icons.Default.MovieCreation, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text(stringResource(R.string.sensor_motion_capture_sim), fontSize = 11.sp, fontWeight = FontWeight.Black)
            }
        }

        // Precision Sliders
        MotionParamSlider(
            label = "Shake Intensity",
            valueText = "${(intensity * 100f).roundToInt()}%",
            value = intensity,
            range = 0f..1f,
            accent = CinemaGold,
            onValueChange = onIntensityChange
        )
        MotionParamSlider(
            label = "Operator Pace Frequency",
            valueText = "${"%.2f".format(frequencyHz)} Hz",
            value = frequencyHz,
            range = 0.2f..4.0f,
            accent = CyberCyan,
            onValueChange = onFrequencyChange
        )
        MotionParamSlider(
            label = "Horizon Stabilization Damping",
            valueText = "${(damping * 100f).roundToInt()}%",
            value = damping,
            range = 0f..0.95f,
            accent = NeonEmerald,
            onValueChange = onDampingChange
        )
        MotionParamSlider(
            label = "Dutch Roll Angle Bias",
            valueText = "${"%+.1f".format(dutchBiasDeg)}°",
            value = dutchBiasDeg,
            range = -15f..15f,
            accent = NeonAmber,
            onValueChange = onDutchBiasChange
        )
    }
}

@Composable
private fun MotionParamSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            Text(valueText, color = accent, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = StudioSurfaceVariant
            )
        )
    }
}
