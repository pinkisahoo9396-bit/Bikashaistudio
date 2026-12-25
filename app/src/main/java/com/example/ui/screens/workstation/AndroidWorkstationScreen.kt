package com.example.ui.screens.workstation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.workstation.AndroidWorkstationProfiler
import java.util.Locale

/**
 * Android Supreme AI Workstation live telemetry dashboard.
 * Reads ONLY real Android OS hardware telemetry (ActivityManager RAM, StatFs storage,
 * BatteryManager, PowerManager thermal status, OpenGL ES, Vulkan). Never assumes 256 GB RAM.
 */
@Composable
fun AndroidWorkstationScreen(
    onBack: () -> Unit,
    onOpenSongsStudio: () -> Unit = {},
    onOpenCaptionsStudio: () -> Unit = {},
    onOpenVideoStudio: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var snapshot by remember { mutableStateOf(AndroidWorkstationProfiler.captureSnapshot(context)) }

    fun bytesToGb(b: Long): String = String.format(Locale.US, "%.2f GB", b.toDouble() / (1024.0 * 1024.0 * 1024.0))

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .safeDrawingPadding()
            .testTag("android_workstation_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(color = StudioSurface, border = BorderStroke(1.dp, StudioCardBorder), modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("workstation_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CinemaGold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ANDROID AI WORKSTATION", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Black)
                        Text("Hardware-Adaptive Offline-First Engine • ₹0.00", color = TextSecondary, fontSize = 10.sp)
                    }
                    IconButton(
                        onClick = { snapshot = AndroidWorkstationProfiler.captureSnapshot(context) },
                        modifier = Modifier.testTag("workstation_refresh_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh telemetry", tint = CyberCyan)
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    val accent = if (snapshot.safeToRunHeavyLocalTask) NeonEmerald else CinemaGold
                    Surface(
                        color = StudioSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("EXECUTION PROFILE: ${snapshot.selectedTier.displayName}", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("Recommended Local Model: ${snapshot.selectedTier.maxRecommendedModelB} • Max Parallel Heavy Jobs: ${snapshot.selectedTier.maxParallelJobs}", color = TextPrimary, fontSize = 11.sp)
                            Text("Safe for Heavy Local Task: ${snapshot.safeToRunHeavyLocalTask} | Thermal: ${snapshot.thermalStatusName}", color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                }

                item {
                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StudioCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("REAL HARDWARE TELEMETRY", color = CinemaGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("Device: ${snapshot.deviceModel} (Android ${snapshot.androidRelease}, SDK ${snapshot.androidSdk})", color = TextPrimary, fontSize = 11.sp)
                            Text("ABIs: ${snapshot.supportedAbis.joinToString(", ")} • CPU Cores: ${snapshot.cpuCores}", color = CyberCyan, fontSize = 11.sp)
                            Text("Physical RAM: ${bytesToGb(snapshot.totalPhysicalRamBytes)} total | ${bytesToGb(snapshot.availableRamBytes)} free | LowMem: ${snapshot.isLowMemory}", color = TextPrimary, fontSize = 11.sp)
                            Text("Storage: ${bytesToGb(snapshot.totalStorageBytes)} total | ${bytesToGb(snapshot.availableStorageBytes)} free", color = TextSecondary, fontSize = 11.sp)
                            Text("Battery: ${if (snapshot.batteryPercent >= 0) "${snapshot.batteryPercent}%" else "Unknown"} | Charging: ${snapshot.isCharging}", color = TextSecondary, fontSize = 11.sp)
                            Text("Graphics: OpenGL ES ${snapshot.openGlEsVersion} | Vulkan: ${snapshot.vulkanSupported}", color = TextSecondary, fontSize = 11.sp)
                            Text(snapshot.npuDetectionNote, color = TextMuted, fontSize = 10.sp)
                        }
                    }
                }

                item {
                    Surface(
                        color = KineRed.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, KineRed.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            snapshot.virtualRamWarning,
                            color = TextSecondary,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                item {
                    Text("QUICK LAUNCH STUDIOS", color = CyberCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onOpenSongsStudio,
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("ws_open_songs_btn")
                        ) { Text("Open ADYA AI Songs Studio (44.1kHz DSP)", fontWeight = FontWeight.Bold) }
                        Button(
                            onClick = onOpenCaptionsStudio,
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("ws_open_captions_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = StudioBackground)
                        ) { Text("Open Multilingual Captions & AI (Module 77)", fontWeight = FontWeight.Bold) }
                        OutlinedButton(
                            onClick = onOpenVideoStudio,
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("ws_open_video_btn")
                        ) { Text("Open Cinema / Video Studio (Mission 69)") }
                    }
                }
            }
        }
    }
}
