package com.example.ui.screens

import java.util.Locale
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.EngineModule
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*

@Composable
fun SupremeCinemaEnginesScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val engines by viewModel.supremeEngines.collectAsState()
    val engineStates by viewModel.engineStates.collectAsState()
    val selectedEngineNumber by viewModel.selectedEngineNumber.collectAsState()

    val currentEngine = remember(engines, selectedEngineNumber) {
        engines.find { it.engineNumber == selectedEngineNumber } ?: engines.first()
    }
    val persistedState = remember(engineStates, selectedEngineNumber) {
        engineStates.find { it.engineNumber == selectedEngineNumber }
    }

    var engineInputText by remember(selectedEngineNumber) {
        mutableStateOf(
            persistedState?.inputPrompt?.takeIf { it.isNotBlank() }
                ?: getDefaultInputForEngine(selectedEngineNumber)
        )
    }
    var executionOutput by remember(selectedEngineNumber) {
        mutableStateOf(
            persistedState?.outputLog?.takeIf { it.isNotBlank() }
                ?: "No persisted output for Engine #${String.format(Locale.US, "%02d", selectedEngineNumber)} yet. Open the dedicated workspace to run with verified providers."
        )
    }
    var statusBadge by remember(selectedEngineNumber) {
        mutableStateOf(persistedState?.status?.takeIf { it.isNotBlank() } ?: "READY")
    }

    EngineScreen(
        engine = currentEngine,
        allEngines = engines,
        onBackClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
        onSelectEngine = { viewModel.selectEngine(it) },
        modifier = modifier
    ) {
        // Domain-Specific Interactive Engineering Control Panel
        item {
            DomainSpecificEngineControls(
                engineNumber = currentEngine.engineNumber,
                onParameterPreset = { preset ->
                    engineInputText = preset
                }
            )
        }

                // Interactive Engine Workspace
                item {
                    Surface(
                        color = StudioSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StudioCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (persistedState != null) NeonEmerald else CinemaGold)
                                    )
                                    Text(
                                        text = "ENGINE WORKSPACE & ROUTING",
                                        color = TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp
                                    )
                                }

                                Surface(
                                    color = StudioSurfaceVariant,
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    val configured = remember { viewModel.isGeminiAiConfigured() }
                                    Text(
                                        text = if (configured) "Provider: Firebase AI Logic" else "API NOT CONFIGURED",
                                        color = if (configured) NeonCyan else AdyaNeonOrange,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = engineInputText,
                                onValueChange = { engineInputText = it },
                                label = { Text("Direct Engine Parameters / Scene Prompt", fontSize = 10.sp) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("engine_input_field"),
                                minLines = 3,
                                maxLines = 5,
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, color = TextPrimary),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CinemaGold,
                                    unfocusedBorderColor = StudioCardBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val savedLog = "[ENGINE ${String.format(Locale.US, "%02d", currentEngine.engineNumber)}: ${currentEngine.title}]\n" +
                                            "Saved Parameters to Room DB: \"${engineInputText.trim().take(120)}\"\n" +
                                            "Opening dedicated engine studio workspace."
                                        executionOutput = savedLog
                                        statusBadge = "SAVED"
                                        viewModel.saveEngineState(
                                            engineNumber = currentEngine.engineNumber,
                                            prompt = engineInputText,
                                            outputLog = savedLog,
                                            progress = 0f,
                                            status = "Saved"
                                        )
                                        viewModel.navigateToEngine(currentEngine.engineNumber)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("run_engine_btn")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = "Open engine workspace", tint = StudioBackground, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Open Engine Studio",
                                        color = StudioBackground,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        viewModel.navigateTo(AppScreen.EDITOR)
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, StudioCardBorder),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Open in Editor", color = TextPrimary, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                // Output / Generated Result Console
                item {
                    Surface(
                        color = StudioSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StudioCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "PERSISTED ENGINE STATE LOG",
                                    color = TextMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp
                                )

                                val isBlocked = statusBadge.contains("BLOCKED", ignoreCase = true) ||
                                    statusBadge.contains("NOT CONFIGURED", ignoreCase = true)
                                val badgeColor = if (isBlocked) AdyaNeonOrange else NeonEmerald
                                Surface(
                                    color = badgeColor.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = statusBadge.uppercase(),
                                        color = badgeColor,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Surface(
                                color = StudioBackground,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, StudioCardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = executionOutput,
                                    color = NeonCyan,
                                    fontSize = 10.sp,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    lineHeight = 14.sp,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
    }
}

@Composable
private fun DomainSpecificEngineControls(
    engineNumber: Int,
    onParameterPreset: (String) -> Unit
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SPECIALIZED STUDIO CONTROLS & PRESETS",
                    color = CinemaGold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "Pro Engine Module",
                        color = TextSecondary,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            when (engineNumber) {
                1 -> { // AI DIRECTOR
                    var directorStyle by remember { mutableStateOf("Christopher Nolan (IMAX Realism)") }
                    var tensionIndex by remember { mutableFloatStateOf(0.85f) }
                    val styles = listOf("Christopher Nolan (IMAX Realism)", "S.S. Rajamouli (Epic Scale)", "Denis Villeneuve (Sci-Fi Ambience)", "Sanjay Leela Bhansali (Grandeur)")

                    Text("Directorial Signature:", color = TextSecondary, fontSize = 9.sp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        styles.forEach { s ->
                            val isSel = s == directorStyle
                            Surface(
                                color = if (isSel) CinemaGold else StudioSurfaceVariant,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable {
                                    directorStyle = s
                                    onParameterPreset("Directorial Signature: $s | Dramatic Tension: ${(tensionIndex * 100).toInt()}% | 6-DoF Sensor Blocking")
                                }
                            ) {
                                Text(
                                    text = s,
                                    color = if (isSel) StudioBackground else TextPrimary,
                                    fontSize = 9.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Dramatic Tension Curve:", color = TextSecondary, fontSize = 9.sp)
                        Text("${(tensionIndex * 100).toInt()}% Intensity", color = CinemaGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = tensionIndex,
                        onValueChange = {
                            tensionIndex = it
                            onParameterPreset("Directorial Signature: $directorStyle | Dramatic Tension: ${(it * 100).toInt()}% | Autonomous 6-DoF Sensor Blocking")
                        },
                        colors = SliderDefaults.colors(thumbColor = CinemaGold, activeTrackColor = CinemaGold)
                    )
                }
                3, 4 -> { // SCREENPLAY & DIALOGUE
                    var dialect by remember { mutableStateOf("Hindi (North Vernacular)") }
                    val dialects = listOf("Hindi (North Vernacular)", "English (Hollywood Cinema)", "Odia (Native Dialect)", "Dual Hindi+Odia Regional")
                    Text("Dialogue Vernacular & Script Register:", color = TextSecondary, fontSize = 9.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        dialects.forEach { d ->
                            val isSel = d == dialect
                            Surface(
                                color = if (isSel) NeonCyan else StudioSurfaceVariant,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable {
                                    dialect = d
                                    onParameterPreset("Vernacular: $d | Action Beats: Industry Standard Sluglines | Subtext Layering: High")
                                }
                            ) {
                                Text(
                                    text = d,
                                    color = if (isSel) StudioBackground else TextPrimary,
                                    fontSize = 9.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
                5, 6 -> { // CHARACTER DNA & CONSISTENCY
                    var facialPoints by remember { mutableIntStateOf(512) }
                    var identityDriftTolerance by remember { mutableStateOf("< 0.001mm (Zero Drift)") }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Facial Biometric Topology: $facialPoints Points", color = TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("Tolerance: $identityDriftTolerance across all cuts", color = NeonCyan, fontSize = 9.sp)
                        }
                        Surface(
                            color = NeonEmerald.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text("IDENTITY LOCKED", color = NeonEmerald, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { onParameterPreset("Character DNA: Bikash Kumar Naik | 512-Point Facial Topology | Zero Drift Across 16 Scenes") },
                            colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                            modifier = Modifier.weight(1f).height(32.dp),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("Lock Face Mesh", color = TextPrimary, fontSize = 9.sp)
                        }
                        Button(
                            onClick = { onParameterPreset("Costume Binding: Tactical Leather Armor + Weathered Cloth | Continuous Across Day/Night Shifts") },
                            colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                            modifier = Modifier.weight(1f).height(32.dp),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("Lock Wardrobe", color = TextPrimary, fontSize = 9.sp)
                        }
                    }
                }
                9, 10 -> { // STORYBOARD & CINEMATOGRAPHY
                    var shotType by remember { mutableStateOf("Extreme Low Angle 70mm") }
                    var lensChoice by remember { mutableStateOf("35mm Anamorphic T1.5") }
                    val shots = listOf("Extreme Low Angle 70mm", "Steadicam Tracking Orbit", "Over-the-Shoulder Two-Shot", "1000fps Slow-Mo Impact", "Drone High Vista")
                    val lenses = listOf("18mm Ultra-Wide", "35mm Anamorphic T1.5", "50mm Prime Master", "85mm Portrait T1.3")

                    Text("Cinematic Camera Shot:", color = TextSecondary, fontSize = 9.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        shots.forEach { s ->
                            val isSel = s == shotType
                            Surface(
                                color = if (isSel) CinemaGold else StudioSurfaceVariant,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable {
                                    shotType = s
                                    onParameterPreset("Camera: $s | Lens: $lensChoice | Lighting: 3-Point Anamorphic Flare")
                                }
                            ) {
                                Text(
                                    text = s,
                                    color = if (isSel) StudioBackground else TextPrimary,
                                    fontSize = 9.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Text("Prime Cinema Lens:", color = TextSecondary, fontSize = 9.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        lenses.forEach { l ->
                            val isSel = l == lensChoice
                            Surface(
                                color = if (isSel) NeonCyan else StudioSurfaceVariant,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable {
                                    lensChoice = l
                                    onParameterPreset("Camera: $shotType | Lens: $l | Lighting: 3-Point Anamorphic Flare")
                                }
                            ) {
                                Text(
                                    text = l,
                                    color = if (isSel) StudioBackground else TextPrimary,
                                    fontSize = 9.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
                13, 14 -> { // VOICE & LIP SYNC
                    var voiceActor by remember { mutableStateOf("Bikash Kumar Naik (AI Clone)") }
                    val voices = listOf("Bikash Kumar Naik (AI Clone)", "Hindi Narrative Deep Bass", "Odia Epic Storyteller", "English Cinematic Hero")
                    Text("Voice Actor Neural Profile:", color = TextSecondary, fontSize = 9.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        voices.forEach { v ->
                            val isSel = v == voiceActor
                            Surface(
                                color = if (isSel) CinemaGold else StudioSurfaceVariant,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable {
                                    voiceActor = v
                                    onParameterPreset("Voice: $v | Viseme Sync: Frame-Accurate 24fps | Breath Modeling: Enabled")
                                }
                            ) {
                                Text(
                                    text = v,
                                    color = if (isSel) StudioBackground else TextPrimary,
                                    fontSize = 9.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
                15, 16 -> { // MUSIC & SOUND DESIGN
                    var bgmLevel by remember { mutableFloatStateOf(0.85f) }
                    var dialogueLevel by remember { mutableFloatStateOf(1.0f) }
                    var foleyLevel by remember { mutableFloatStateOf(0.70f) }

                    Text("4-Stem Audio Mixing Board (Dolby Atmos 7.1):", color = TextSecondary, fontSize = 9.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("BGM: ${(bgmLevel * 100).toInt()}%", color = TextMuted, fontSize = 8.sp)
                            Slider(
                                value = bgmLevel,
                                onValueChange = { bgmLevel = it; onParameterPreset("BGM: ${(it * 100).toInt()}% | Dialogue: ${(dialogueLevel * 100).toInt()}% | Foley: ${(foleyLevel * 100).toInt()}% | Dolby 7.1") },
                                colors = SliderDefaults.colors(thumbColor = CinemaGold, activeTrackColor = CinemaGold)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dialogue: ${(dialogueLevel * 100).toInt()}%", color = TextMuted, fontSize = 8.sp)
                            Slider(
                                value = dialogueLevel,
                                onValueChange = { dialogueLevel = it; onParameterPreset("BGM: ${(bgmLevel * 100).toInt()}% | Dialogue: ${(it * 100).toInt()}% | Foley: ${(foleyLevel * 100).toInt()}% | Dolby 7.1") },
                                colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Foley: ${(foleyLevel * 100).toInt()}%", color = TextMuted, fontSize = 8.sp)
                            Slider(
                                value = foleyLevel,
                                onValueChange = { foleyLevel = it; onParameterPreset("BGM: ${(bgmLevel * 100).toInt()}% | Dialogue: ${(dialogueLevel * 100).toInt()}% | Foley: ${(it * 100).toInt()}% | Dolby 7.1") },
                                colors = SliderDefaults.colors(thumbColor = NeonEmerald, activeTrackColor = NeonEmerald)
                            )
                        }
                    }
                }
                17 -> { // VFX ENGINE
                    val vfxPresets = listOf("Anamorphic Blue Optical Streaks", "Volumetric Atmospheric Rain", "Zero-G Ember Particles", "Cyberpunk Holographic HUD")
                    Text("VFX Shader Composite Preset:", color = TextSecondary, fontSize = 9.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        vfxPresets.forEach { vfx ->
                            Surface(
                                color = StudioSurfaceVariant,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable {
                                    onParameterPreset("VFX Shader: $vfx | Ray-Traced Bounce: On | Render Precision: 10-Bit Float")
                                }
                            ) {
                                Text(
                                    text = vfx,
                                    color = TextPrimary,
                                    fontSize = 9.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
                20 -> { // RENDERING
                    val targets = listOf("4K UHD AV1 (Master Cinema)", "1080p ProRes 422 HQ", "CBFC Censor Master Package")
                    Text("Master Render Container:", color = TextSecondary, fontSize = 9.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        targets.forEach { t ->
                            Surface(
                                color = CinemaGold.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, CinemaGold),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable {
                                    onParameterPreset("Master Container: $t | Bitrate: 45 Mbps | Rec.2020 Color Space")
                                }
                            ) {
                                Text(
                                    text = t,
                                    color = CinemaGold,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = { onParameterPreset("Optimized preset for Engine #${engineNumber}: Ultra-Quality Hollywood Spec") },
                            colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                            modifier = Modifier.weight(1f).height(32.dp),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("Load Hollywood Preset", color = TextPrimary, fontSize = 9.sp)
                        }
                        Button(
                            onClick = { onParameterPreset("Bollywood Grand Style: Vivid Dynamic Lighting & High-Emotion Score") },
                            colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                            modifier = Modifier.weight(1f).height(32.dp),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("Load Bollywood Preset", color = TextPrimary, fontSize = 9.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EngineHeroCard(engine: EngineModule) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(CinemaGold.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = String.format(Locale.US, "%02d", engine.engineNumber),
                            color = CinemaGold,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Column {
                        Text(
                            text = "ENGINE ${String.format(Locale.US, "%02d", engine.engineNumber)}: ${engine.title.uppercase()}",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = engine.subtitle,
                            color = NeonCyan,
                            fontSize = 10.sp
                        )
                    }
                }

                Surface(
                    color = NeonEmerald.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = engine.statusText,
                        color = NeonEmerald,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = engine.description,
                color = TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )

            // Capabilities Tags
            Text("Key Engineering Capabilities:", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                engine.keyCapabilities.forEach { cap ->
                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, StudioCardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(10.dp))
                            Text(text = cap, color = TextPrimary, fontSize = 9.sp)
                        }
                    }
                }
            }
        }
    }
}

private fun getDefaultInputForEngine(engineNumber: Int): String {
    return when (engineNumber) {
        1 -> "Autonomous scene blocking: High-tension face-off between Hero and Villain in dystopian rain."
        2 -> "Premise: An all-rounder director discovers his camera sensors can manipulate temporal reality."
        3 -> "Scene 1: EXT. NEO-DELHI - NIGHT. Continuous downpour over glowing neon holographic billboards."
        4 -> "\"जब वक्त बदलता है, तो इतिहास भी झुक कर सलाम करता है!\" (Hindi with English subtitles)"
        5 -> "Character: Bikash Kumar Naik. 512-point facial topology, tall athletic build, royal cinematic aura."
        6 -> "Lock face and costume physics across Scene 1 to Scene 14 with 0% geometric drift."
        7 -> "Location: Himalayan Void Cavern. Stalactites, luminescent blue moss, sub-zero volumetric mist."
        8 -> "Beat breakdown: Discovery (Beat 1) -> Rising Suspense (Beat 2) -> Climax Confrontation (Beat 3)."
        9 -> "Generate 4 visual storyboard frames with 16:9 widescreen anamorphic composition vectors."
        10 -> "Camera: Extreme Low Angle 70mm IMAX + 6-DoF sensor tilt up + Steadicam tracking orbit."
        11 -> "8K photorealistic keyframe still: Anamorphic lens flare, copper armor, volumetric rain droplets."
        12 -> "Synthesize 8-second 60fps cinema clip via Google Veo / Seedance video cluster."
        13 -> "Voice clone: Bikash Kumar Naik neural voiceover. Tone: Commanding, resonant, epic."
        14 -> "Phoneme-viseme alignment for 24fps lip synchronization with 99.8% geometric precision."
        15 -> "Hans Zimmer style 4-stem score: Deep brass, orchestral violins, 808 sub-bass, 138 BPM."
        16 -> "Foley soundscape: Heavy raindrops on carbon armor, distant thunder, metallic blade unsheathing."
        17 -> "VFX composite: Volumetric laser fire, anamorphic horizontal streaks, interactive smoke bounce."
        18 -> "Continuity check: Verify wound on left shoulder and sword scabbard consistency across cut #4."
        19 -> "Automatic assembly: Cut video clips to 138 BPM music beats with J-cut dialogue audio overlap."
        20 -> "Master export: 4K UHD 60fps AV1 10-bit HDR with CBFC Censor Certificate package."
        else -> "Standard cinematic engine input parameter."
    }
}
