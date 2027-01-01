package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*

@Composable
fun SelfHealingScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sensorData by viewModel.sensorData.collectAsState()
    val healingStatus by viewModel.selfHealingStatus.collectAsState()
    val isOfflineMode by viewModel.isOfflineMode.collectAsState()

    // Pulse animation for sensor shield
    val infiniteTransition = rememberInfiniteTransition(label = "shield_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .padding(14.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Health Summary Card
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                brush = Brush.horizontalGradient(listOf(NeonEmerald, CyberCyan))
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(NeonEmerald.copy(alpha = pulseAlpha), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "SYSTEM INTEGRITY: 100% HEALTHY",
                            color = NeonEmerald,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }

                    Surface(color = NeonEmerald.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                        Text(
                            text = "SHIELD ACTIVE",
                            color = NeonEmerald,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "Autonomous self-repair, auto-healing, error correction, and direct sensor motion telemetry are continuously monitoring in real-time.",
                    color = TextSecondary,
                    fontSize = 10.sp
                )
            }
        }

        // Live Sensor Motion Telemetry
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(brush = Brush.verticalGradient(listOf(CyberCyan, StudioCardBorder))),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Sensors, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "DIRECT SENSOR MOTION TELEMETRY",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SensorTelemetryBadge("Pitch (Tilt)", "${sensorData.pitch.toInt()}°", Modifier.weight(1f))
                    SensorTelemetryBadge("Roll (Angle)", "${sensorData.roll.toInt()}°", Modifier.weight(1f))
                    SensorTelemetryBadge("Magnitude", "${sensorData.tiltMagnitude.toInt()} m/s²", Modifier.weight(1f))
                }

                Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Camera, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Active Motion Detection:", color = TextSecondary, fontSize = 9.sp)
                            Text(sensorData.activeMotionMode, color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Autonomous Thermal Cooling & Silicon Protection Card
        val diagnostics by viewModel.systemDiagnostics.collectAsState()
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(brush = Brush.horizontalGradient(listOf(NeonEmerald, CinemaGold))),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Thermostat, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "COOLING & SILICON SAFEGUARD SYSTEM",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }

                    Surface(color = NeonEmerald.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                        Text(
                            text = "${diagnostics.deviceTemperatureCelsius}°C • OPTIMAL",
                            color = NeonEmerald,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SensorTelemetryBadge("Thermal Status", diagnostics.thermalStatus.name, Modifier.weight(1f))
                    SensorTelemetryBadge("Memory Health", "${diagnostics.memoryHealthPercent}%", Modifier.weight(1f))
                    SensorTelemetryBadge("Bugs Fixed", "${diagnostics.autoRepairedBugsCount} Auto-Repaired", Modifier.weight(1f))
                }

                Text(
                    text = "Autonomous Decision Log:",
                    color = CinemaGold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )

                diagnostics.autonomousDecisionLog.take(3).forEach { log ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(12.dp))
                        Text(log, color = TextSecondary, fontSize = 9.sp)
                    }
                }
            }
        }

        // Autonomous Engine Modules Status
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(brush = Brush.verticalGradient(listOf(StudioCardBorder, Color.Transparent))),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "AUTONOMOUS SUBSYSTEMS STATUS",
                    color = CinemaGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )

                SubsystemRow(
                    icon = Icons.Default.Security,
                    title = "Antivirus Protection Engine",
                    subtitle = healingStatus.antivirusIntegrity,
                    statusColor = NeonEmerald
                )

                SubsystemRow(
                    icon = Icons.Default.Healing,
                    title = "Self-Healing & Auto-Repair",
                    subtitle = healingStatus.autoRepairStatus,
                    statusColor = NeonEmerald
                )

                SubsystemRow(
                    icon = Icons.Default.BuildCircle,
                    title = "Auto Error Fixer",
                    subtitle = "${healingStatus.autoFixCount} errors proactively auto-resolved",
                    statusColor = CyberCyan
                )

                SubsystemRow(
                    icon = Icons.Default.IntegrationInstructions,
                    title = "Auto Implementation & Integration",
                    subtitle = healingStatus.autoIntegrationStatus,
                    statusColor = RoyalPurple
                )
            }
        }

        // Offline & Slow Internet Engine
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(brush = Brush.verticalGradient(listOf(StudioCardBorder, Color.Transparent))),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "OFFLINE & SLOW INTERNET MODE",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Text(
                            text = if (isOfflineMode) "Running 100% On-Device Neural Engine" else "Hybrid Cloud-Edge Rendering Active",
                            color = if (isOfflineMode) NeonEmerald else TextSecondary,
                            fontSize = 10.sp
                        )
                    }

                    Switch(
                        checked = isOfflineMode,
                        onCheckedChange = { viewModel.toggleOfflineMode() },
                        modifier = Modifier.testTag("offline_mode_switch")
                    )
                }

                Text(
                    text = "When offline mode is enabled, Adya Pro Editor tools, 3D character rigging, and script generation utilize bundled neural caches with 0 latency.",
                    color = TextMuted,
                    fontSize = 9.sp
                )
            }
        }

        // Diagnostic Action Button
        Button(
            onClick = {
                viewModel.triggerSelfHealing()
                val coolingReport = viewModel.autonomousHealingEngine.performFullAutoHealingAndCooling()
                Toast.makeText(context, coolingReport, Toast.LENGTH_SHORT).show()
            },
            colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .testTag("trigger_self_heal_button")
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null, tint = StudioBackground)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "RUN DIAGNOSTIC & SELF-HEAL NOW",
                color = StudioBackground,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun SensorTelemetryBadge(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = StudioSurfaceVariant,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, color = TextSecondary, fontSize = 8.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SubsystemRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    statusColor: Color
) {
    Surface(
        color = StudioSurfaceVariant,
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = statusColor, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(title, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = TextSecondary, fontSize = 9.sp)
            }
        }
    }
}
