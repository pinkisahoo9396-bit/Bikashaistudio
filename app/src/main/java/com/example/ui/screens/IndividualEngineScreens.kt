package com.example.ui.screens

import java.util.Locale
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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

/**
 * Individual Engine Screen Composables (Engines 01 - 20)
 *
 * Each engine screen implements the unified EngineScreen template with a standard top bar,
 * back navigation, operational hero card, specialized controls, and synthesis telemetry.
 */

// ENGINE 01: AI DIRECTOR
@Composable
fun Engine01DirectorScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    IndividualEngineScreenDispatcher(viewModel = viewModel, engineNumber = 1, modifier = modifier)
}

// ENGINE 02: STORY INTELLIGENCE
@Composable
fun Engine02StoryScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    StoryGeneratorScreen(viewModel = viewModel, modifier = modifier)
}

// ENGINE 03: SCREENPLAY GENERATOR
@Composable
fun Engine03ScreenplayScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    ScreenplayEditorScreen(viewModel = viewModel, modifier = modifier)
}

// ENGINE 04: DIALOGUE GENERATOR
@Composable
fun Engine04DialogueScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    DialogueStudioScreen(viewModel = viewModel, modifier = modifier)
}

// ENGINE 05: CHARACTER DNA
@Composable
fun Engine05CharacterDnaScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    CharacterDnaStudioScreen(viewModel = viewModel, modifier = modifier)
}

// ENGINE 06: CHARACTER CONSISTENCY
@Composable
fun Engine06CharacterConsistencyScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    IndividualEngineScreenDispatcher(viewModel = viewModel, engineNumber = 6, modifier = modifier)
}

// ENGINE 07: WORLD BUILDING (Gemini 3.8 Flash + Room Persistence)
@Composable
fun Engine07WorldBuildingScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val engines by viewModel.supremeEngines.collectAsState()
    val engineStates by viewModel.engineStates.collectAsState()
    val worldState by viewModel.worldBuildingUiState.collectAsState()
    val persistedWorldBible by viewModel.activeWorldBuildingBible.collectAsState()
    val currentProjectId by viewModel.currentProjectId.collectAsState()

    val currentEngine = remember(engines) {
        engines.find { it.engineNumber == 7 } ?: engines.first()
    }
    val persistedState = remember(engineStates) {
        engineStates.find { it.engineNumber == 7 }
    }

    var worldPrompt by remember {
        mutableStateOf(
            persistedWorldBible?.sourcePrompt?.takeIf { it.isNotBlank() }
                ?: persistedState?.inputPrompt?.takeIf { it.isNotBlank() }
                ?: "Location: Himalayan Void Cavern. Stalactites, luminescent blue moss, sub-zero volumetric mist."
        )
    }
    var selectedAtmosphere by remember {
        mutableStateOf(persistedWorldBible?.atmosphere?.takeIf { it.isNotBlank() } ?: "Naturalistic Cinema")
    }
    val atmospheres = listOf(
        "Naturalistic Cinema",
        "Cyberpunk Neon Rain",
        "Golden Hour Epic",
        "Mythological Mist",
        "Dystopian Noir"
    )

    LaunchedEffect(currentProjectId) {
        viewModel.refreshWorldBuildingForCurrentProject(currentProjectId)
    }

    LaunchedEffect(persistedWorldBible?.sourcePrompt, persistedState?.inputPrompt) {
        val saved = persistedWorldBible?.sourcePrompt?.takeIf { it.isNotBlank() }
            ?: persistedState?.inputPrompt
        if (!saved.isNullOrBlank() && worldState !is CinemaStudioViewModel.WorldBuildingUiState.Generating) {
            worldPrompt = saved
        }
    }

    val isGenerating = worldState is CinemaStudioViewModel.WorldBuildingUiState.Generating
    val geminiConfigured = remember { viewModel.isGeminiAiConfigured() }

    EngineScreen(
        engine = currentEngine,
        allEngines = engines,
        onBackClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
        onSelectEngine = { viewModel.navigateToEngine(it) },
        modifier = modifier
    ) {
        // Provider status banner
        item {
            val isBlocked = worldState is CinemaStudioViewModel.WorldBuildingUiState.Blocked || !geminiConfigured
            val bannerColor = if (isBlocked) AdyaNeonOrange else NeonEmerald
            val statusLabel = when (val st = worldState) {
                is CinemaStudioViewModel.WorldBuildingUiState.Blocked -> st.statusCode
                is CinemaStudioViewModel.WorldBuildingUiState.Generating -> "SYNTHESIZING VIA GEMINI 3.8 FLASH..."
                is CinemaStudioViewModel.WorldBuildingUiState.Ready -> "GEMINI 3.8 FLASH • SAVED TO ROOM DB"
                CinemaStudioViewModel.WorldBuildingUiState.Idle ->
                    if (geminiConfigured) "GEMINI 3.8 FLASH READY • ROOM PERSISTENCE ACTIVE" else "API NOT CONFIGURED"
            }
            Surface(
                color = bannerColor.copy(alpha = 0.12f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("engine_07_provider_status_banner")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isBlocked) Icons.Default.Warning else Icons.Default.Public,
                        contentDescription = "World Building provider status",
                        tint = bannerColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = statusLabel,
                            color = bannerColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        if (worldState is CinemaStudioViewModel.WorldBuildingUiState.Blocked) {
                            Text(
                                text = (worldState as CinemaStudioViewModel.WorldBuildingUiState.Blocked).reason,
                                color = TextSecondary,
                                fontSize = 10.sp,
                                lineHeight = 14.sp
                            )
                        } else if (!geminiConfigured) {
                            Text(
                                text = "Firebase AI Logic is unavailable. Real generation is blocked; no simulated results will be fabricated.",
                                color = TextSecondary,
                                fontSize = 10.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
            }
        }

        // Atmosphere selector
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
                    Text(
                        text = "ATMOSPHERE & LIGHTING MOOD",
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        atmospheres.forEach { mood ->
                            val selected = selectedAtmosphere == mood
                            Surface(
                                color = if (selected) CinemaGold.copy(alpha = 0.2f) else StudioSurfaceVariant,
                                border = BorderStroke(1.dp, if (selected) CinemaGold else StudioCardBorder),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { selectedAtmosphere = mood }
                            ) {
                                Text(
                                    text = mood,
                                    color = if (selected) CinemaGold else TextPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Prompt input & live Gemini 3.8 Flash generation trigger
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
                        Text(
                            text = "WORLD ARCHITECTURE PROMPT",
                            color = TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                        Surface(
                            color = StudioSurfaceVariant,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            val persistenceLabel = when {
                                persistedState?.isSyncedToFirestore == true -> "Room + Firestore Synced"
                                persistedState != null -> "Saved in Room DB"
                                else -> "Not Saved Yet"
                            }
                            Text(
                                text = persistenceLabel,
                                color = if (persistedState != null) NeonEmerald else TextMuted,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = worldPrompt,
                        onValueChange = { worldPrompt = it },
                        label = { Text("Describe world, era, terrain, architecture & lighting", fontSize = 10.sp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("engine_7_input_field"),
                        minLines = 3,
                        maxLines = 6,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, color = TextPrimary),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CinemaGold,
                            unfocusedBorderColor = StudioCardBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )

                    if (isGenerating) {
                        LinearProgressIndicator(
                            color = CinemaGold,
                            trackColor = StudioSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.generateWorldBuildingForCurrentProject(
                                    locationPrompt = worldPrompt,
                                    atmosphere = selectedAtmosphere
                                )
                            },
                            enabled = !isGenerating && worldPrompt.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("run_engine_7_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "Generate World Bible with Gemini 3.8 Flash",
                                tint = StudioBackground,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isGenerating) "Generating with Gemini 3.8 Flash..." else "Generate World Bible",
                                color = StudioBackground,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Persisted World Building output (Room-backed)
        item {
            val displayLog = when (val st = worldState) {
                is CinemaStudioViewModel.WorldBuildingUiState.Ready -> st.bible.toFormattedLog()
                is CinemaStudioViewModel.WorldBuildingUiState.Blocked -> st.reason
                else -> persistedWorldBible?.toFormattedLog()
                    ?: persistedState?.outputLog?.takeIf { it.isNotBlank() }
                    ?: "No World Building bible saved for this project yet. Tap 'Generate World Bible' to synthesize with Gemini 3.8 Flash using your current project's story & characters and persist to Room."
            }
            val badgeText = when (val st = worldState) {
                is CinemaStudioViewModel.WorldBuildingUiState.Ready -> "SAVED TO ROOM"
                is CinemaStudioViewModel.WorldBuildingUiState.Blocked -> st.statusCode
                is CinemaStudioViewModel.WorldBuildingUiState.Generating -> "RUNNING"
                CinemaStudioViewModel.WorldBuildingUiState.Idle ->
                    if (persistedWorldBible != null) "SAVED TO ROOM" else (persistedState?.status?.uppercase() ?: "READY")
            }
            val badgeColor = when {
                badgeText.contains("BLOCKED") || badgeText.contains("NOT CONFIGURED") -> AdyaNeonOrange
                badgeText.contains("COMPLETED") || badgeText.contains("SAVED") -> NeonEmerald
                else -> CinemaGold
            }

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
                            text = "WORLD BUILDING BIBLE (ROOM PERSISTED)",
                            color = TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                        Surface(
                            color = badgeColor.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = badgeText,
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
                            text = displayLog,
                            color = if (badgeColor == AdyaNeonOrange) AdyaNeonOrange else NeonCyan,
                            fontSize = 11.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            lineHeight = 16.sp,
                            modifier = Modifier
                                .padding(10.dp)
                                .testTag("engine_7_output_log")
                        )
                    }
                }
            }
        }
    }
}

// ENGINE 08: SCENE GENERATOR
@Composable
fun Engine08SceneGeneratorScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    IndividualEngineScreenDispatcher(viewModel = viewModel, engineNumber = 8, modifier = modifier)
}

// ENGINE 09: STORYBOARD GENERATOR
@Composable
fun Engine09StoryboardScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    StoryboardStudioScreen(viewModel = viewModel, modifier = modifier)
}

// ENGINE 10: CINEMATOGRAPHY ENGINE
@Composable
fun Engine10CinematographyScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    CinematographyStudioScreen(viewModel = viewModel, modifier = modifier)
}

// ENGINE 11: AI IMAGE GENERATOR
@Composable
fun Engine11ImageGeneratorScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    AiImageStudioScreen(viewModel = viewModel, modifier = modifier)
}

// ENGINE 12: AI VIDEO GENERATOR
@Composable
fun Engine12VideoGeneratorScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    AiVideoStudioScreen(viewModel = viewModel, modifier = modifier)
}

// ENGINE 13: VOICE GENERATOR
@Composable
fun Engine13VoiceGeneratorScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    IndividualEngineScreenDispatcher(viewModel = viewModel, engineNumber = 13, modifier = modifier)
}

// ENGINE 14: LIP SYNC ENGINE
@Composable
fun Engine14LipSyncScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    VoiceLipSyncControlRoomScreen(viewModel = viewModel, initialTab = 4, modifier = modifier)
}

// ENGINE 15: MUSIC COMPOSER
@Composable
fun Engine15MusicComposerScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    MusicSoundStudioScreen(viewModel = viewModel, initialTab = 0, modifier = modifier)
}

// ENGINE 16: SOUND DESIGN
@Composable
fun Engine16SoundDesignScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    MusicSoundStudioScreen(viewModel = viewModel, initialTab = 1, modifier = modifier)
}

// ENGINE 17: VFX ENGINE
@Composable
fun Engine17VfxEngineScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    VfxControlRoomScreen(viewModel = viewModel, initialTab = 0, modifier = modifier)
}

// ENGINE 18: CONTINUITY ENGINE
@Composable
fun Engine18ContinuityScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    IndividualEngineScreenDispatcher(viewModel = viewModel, engineNumber = 18, modifier = modifier)
}

// ENGINE 19: AUTOMATIC FILM EDITOR
@Composable
fun Engine19FilmEditorScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    PostProductionStudioScreen(viewModel = viewModel, initialTab = 0, modifier = modifier)
}

// ENGINE 20: CINEMA RENDERING ENGINE
@Composable
fun Engine20CinemaRenderingScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    PostProductionStudioScreen(viewModel = viewModel, initialTab = 6, modifier = modifier)
}

/**
 * IndividualEngineScreenDispatcher
 *
 * Implements the reusable EngineScreen template across all 20 individual engine screens,
 * rendering domain-specific interactive controls and neural synthesis workspaces.
 */
@Composable
private fun IndividualEngineScreenDispatcher(
    viewModel: CinemaStudioViewModel,
    engineNumber: Int,
    modifier: Modifier = Modifier
) {
    val engines by viewModel.supremeEngines.collectAsState()
    val engineStates by viewModel.engineStates.collectAsState()

    val currentEngine = remember(engines, engineNumber) {
        engines.find { it.engineNumber == engineNumber } ?: engines.first()
    }

    val persistedState = remember(engineStates, engineNumber) {
        engineStates.find { it.engineNumber == engineNumber }
    }

    var engineInputText by remember(engineNumber) {
        mutableStateOf(persistedState?.inputPrompt?.takeIf { it.isNotBlank() } ?: getDefaultInputForEngine(engineNumber))
    }
    var executionOutput by remember(engineNumber) {
        mutableStateOf(
            persistedState?.outputLog?.takeIf { it.isNotBlank() }
                ?: "No saved run yet for Engine #${String.format(Locale.US, "%02d", engineNumber)}. Save parameters to Room or open its dedicated workspace."
        )
    }
    var statusBadge by remember(engineNumber) {
        mutableStateOf(persistedState?.status?.takeIf { it.isNotBlank() } ?: "Configured")
    }

    // Keep state in sync when Room/Firestore loads or updates
    LaunchedEffect(persistedState) {
        persistedState?.let { state ->
            if (state.inputPrompt.isNotBlank()) {
                engineInputText = state.inputPrompt
            }
            if (state.outputLog.isNotBlank()) {
                executionOutput = state.outputLog
            }
            if (state.status.isNotBlank()) {
                statusBadge = state.status
            }
        }
    }

    EngineScreen(
        engine = currentEngine,
        allEngines = engines,
        onBackClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
        onSelectEngine = { viewModel.navigateToEngine(it) },
        modifier = modifier
    ) {
        // 1. Specialized Domain Controls for this Specific Engine
        item {
            DomainSpecificEngineControls(
                engineNumber = engineNumber,
                onParameterPreset = { preset ->
                    engineInputText = preset
                    viewModel.saveEngineState(
                        engineNumber = engineNumber,
                        prompt = preset,
                        outputLog = executionOutput,
                        progress = 0f,
                        status = "Configured"
                    )
                }
            )
        }

        // 2. Interactive Engine Workspace & Prompt Synthesizer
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
                                    .background(if (persistedState?.isSyncedToFirestore == true) NeonEmerald else CinemaGold)
                            )
                            Text(
                                text = "ENGINE WORKSPACE & PERSISTENCE",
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
                            val badgeText = when {
                                persistedState?.isSyncedToFirestore == true -> "Cloud Synced (Firestore)"
                                persistedState != null -> "Local Cache (Room DB)"
                                else -> "Ready"
                            }
                            val badgeColor = if (persistedState?.isSyncedToFirestore == true) NeonEmerald else CinemaGold
                            Text(
                                text = badgeText,
                                color = badgeColor,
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
                            .testTag("engine_${engineNumber}_input_field"),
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
                                val geminiReady = viewModel.isGeminiAiConfigured()
                                val honestStatus = if (geminiReady) "Saved (Room DB)" else "API NOT CONFIGURED"
                                val honestLog = buildString {
                                    appendLine("[ENGINE ${String.format(Locale.US, "%02d", engineNumber)}: ${currentEngine.title}]")
                                    appendLine("Saved Input: \"${engineInputText.trim().take(120)}\"")
                                    if (geminiReady) {
                                        append("Parameters persisted to Room DB. Open the dedicated studio workspace for live provider execution.")
                                    } else {
                                        append("API NOT CONFIGURED: Live AI provider is unavailable in this environment; parameters saved locally without fabricated output.")
                                    }
                                }
                                executionOutput = honestLog
                                statusBadge = honestStatus
                                viewModel.saveEngineState(
                                    engineNumber = engineNumber,
                                    prompt = engineInputText,
                                    outputLog = honestLog,
                                    progress = if (geminiReady) 1.0f else 0.0f,
                                    status = honestStatus
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("run_engine_${engineNumber}_btn")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = "Save engine parameters", tint = StudioBackground, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Save & Dispatch Engine #${engineNumber}",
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

        // 3. Output Telemetry Log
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
                            text = "ENGINE STATE & PERSISTENCE LOG",
                            color = TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )

                        val isBlocked = statusBadge.contains("NOT CONFIGURED", ignoreCase = true) ||
                            statusBadge.contains("BLOCKED", ignoreCase = true)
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
                        text = "Engine #${String.format(Locale.US, "%02d", engineNumber)}",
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
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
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
                2 -> { // STORY INTELLIGENCE
                    var arcType by remember { mutableStateOf("3-Act Classical Hero Journey") }
                    val arcs = listOf("3-Act Classical Hero Journey", "5-Act Shakespearean Tragedy", "Non-Linear Memento Twist", "Mythological Mahagatha")
                    Text("Narrative Arc Structure:", color = TextSecondary, fontSize = 9.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        arcs.forEach { arc ->
                            val isSel = arc == arcType
                            Surface(
                                color = if (isSel) CinemaGold else StudioSurfaceVariant,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable {
                                    arcType = arc
                                    onParameterPreset("Story Arc: $arc | Inciting Incident at 12% | Midpoint Climax | Stakes: Universal")
                                }
                            ) {
                                Text(
                                    text = arc,
                                    color = if (isSel) StudioBackground else TextPrimary,
                                    fontSize = 9.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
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
                7, 8 -> { // WORLD BUILDING & SCENE GENERATOR
                    var environmentType by remember { mutableStateOf("Dystopian Cyber-Metro") }
                    val envs = listOf("Dystopian Cyber-Metro", "Himalayan Void Caverns", "Imperial Royal Palace", "Interstellar Nebula Station")
                    Text("Environment & World Physics:", color = TextSecondary, fontSize = 9.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        envs.forEach { env ->
                            val isSel = env == environmentType
                            Surface(
                                color = if (isSel) CinemaGold else StudioSurfaceVariant,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable {
                                    environmentType = env
                                    onParameterPreset("Environment: $env | Volumetric Atmosphere: Heavy | Ray-Traced Wet Puddle Reflections")
                                }
                            ) {
                                Text(
                                    text = env,
                                    color = if (isSel) StudioBackground else TextPrimary,
                                    fontSize = 9.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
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
                11, 12 -> { // IMAGE & VIDEO GENERATOR
                    var videoModel by remember { mutableStateOf("Google Veo 4K Cinema Pod") }
                    val models = listOf("Google Veo 4K Cinema Pod", "Seedance High-Speed Cluster", "Runway Gen-3 Alpha", "Sora Pro Photoreal")
                    Text("Target Neural Video Diffusion Cluster:", color = TextSecondary, fontSize = 9.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        models.forEach { m ->
                            val isSel = m == videoModel
                            Surface(
                                color = if (isSel) CinemaGold else StudioSurfaceVariant,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable {
                                    videoModel = m
                                    onParameterPreset("Neural Cluster: $m | Frames: 480 @ 60fps | 10-Bit HDR Rec.2020 | Motion Blur: 180°")
                                }
                            ) {
                                Text(
                                    text = m,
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
                17, 18 -> { // VFX & CONTINUITY
                    val vfxPresets = listOf("Anamorphic Blue Optical Streaks", "Volumetric Atmospheric Rain", "Zero-G Ember Particles", "Cyberpunk Holographic HUD")
                    Text("VFX Shader Composite & Continuity Lock:", color = TextSecondary, fontSize = 9.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        vfxPresets.forEach { vfx ->
                            Surface(
                                color = StudioSurfaceVariant,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable {
                                    onParameterPreset("VFX Shader: $vfx | Script Supervisor Continuity: Passed | Ray-Traced Bounce: On")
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
                19, 20 -> { // FILM EDITOR & CINEMA RENDERING
                    val targets = listOf("4K UHD AV1 (Master Cinema)", "1080p ProRes 422 HQ", "CBFC Censor Master Package")
                    Text("Master Render Container & Timeline Export:", color = TextSecondary, fontSize = 9.sp)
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
