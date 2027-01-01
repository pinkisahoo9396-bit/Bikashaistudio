package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.*
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*

private enum class StudioTab(val title: String, val icon: ImageVector) {
    DIRECTOR("Auto Director & Storyboard", Icons.Default.MovieCreation),
    CHARACTER_LOCK("Photo-to-Character Lock", Icons.Default.Face),
    CLOTH_WARDROBE("Cloth Selector", Icons.Default.Checkroom),
    BACKGROUND_CHANGER("Background Changer", Icons.Default.Landscape),
    LIGHTING_ENGINE("Lighting Engine", Icons.Default.LightMode),
    DEEP_FAKE("Full Body Deep Fake", Icons.Default.AccessibilityNew),
    VOICE_AND_MUSIC("Voice Clone & Music", Icons.Default.Audiotrack),
    SENSOR_CAMERA("6-DoF Sensor Motion", Icons.Default.Sensors)
}

@Composable
fun WorldClassAiStudioScreen(viewModel: CinemaStudioViewModel) {
    val activeStyle by viewModel.activeFilmStyle.collectAsState()
    val storyboardShots by viewModel.storyboardShots.collectAsState()
    val lockedCharacters by viewModel.lockedCharacters.collectAsState()
    val backgrounds by viewModel.backgroundEnvironments.collectAsState()
    val wardrobes by viewModel.wardrobeCatalog.collectAsState()
    val voiceProfiles by viewModel.voiceCloneProfiles.collectAsState()
    val musicScore by viewModel.musicScore.collectAsState()
    val deepFakeState by viewModel.deepFakeState.collectAsState()
    val sensorData by viewModel.sensorData.collectAsState()
    val activeLighting by viewModel.activeLightingStyle.collectAsState()
    val availableLightingStyles by viewModel.availableLightingStyles.collectAsState()

    var selectedTab by remember { mutableStateOf(StudioTab.DIRECTOR) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground)
            .testTag("world_class_ai_studio_screen")
    ) {
        // Master Hero Header
        StudioHeaderBanner(
            activeStyle = activeStyle,
            sensorData = sensorData,
            onOneClickDirect = {
                viewModel.runWorldClassOneClickFullMovieDirector(
                    scriptTitle = "MAYAAVI: THE ULTIMATE MASTERPIECE",
                    style = activeStyle
                )
            }
        )

        // Studio Workspace Tab Bar
        StudioTabBar(
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it }
        )

        // Content Area based on Tab
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when (selectedTab) {
                StudioTab.DIRECTOR -> DirectorAndStoryboardTab(
                    viewModel = viewModel,
                    activeStyle = activeStyle,
                    storyboardShots = storyboardShots
                )
                StudioTab.CHARACTER_LOCK -> CharacterConsistencyLockTab(
                    viewModel = viewModel,
                    lockedCharacters = lockedCharacters
                )
                StudioTab.CLOTH_WARDROBE -> ClothSelectorTab(
                    viewModel = viewModel,
                    wardrobes = wardrobes,
                    lockedCharacters = lockedCharacters
                )
                StudioTab.BACKGROUND_CHANGER -> BackgroundChangerTab(
                    viewModel = viewModel,
                    backgrounds = backgrounds
                )
                StudioTab.LIGHTING_ENGINE -> LightingEngineStudioTab(
                    viewModel = viewModel,
                    activeLighting = activeLighting,
                    availableStyles = availableLightingStyles
                )
                StudioTab.DEEP_FAKE -> DeepFakeStudioTab(
                    viewModel = viewModel,
                    deepFakeState = deepFakeState,
                    lockedCharacters = lockedCharacters
                )
                StudioTab.VOICE_AND_MUSIC -> VoiceCloneAndMusicTab(
                    viewModel = viewModel,
                    voiceProfiles = voiceProfiles,
                    musicScore = musicScore
                )
                StudioTab.SENSOR_CAMERA -> SensorMotionCameraTab(
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
private fun StudioHeaderBanner(
    activeStyle: FilmStylePreset,
    sensorData: SensorMotionData,
    onOneClickDirect: () -> Unit
) {
    Surface(
        color = StudioSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "MAYAAVI ALL-ROUNDER AI STUDIO",
                            color = CinemaGold,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = NeonEmerald.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "EDUCATED REALISTIC BRAIN",
                                color = NeonEmerald,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "Total Automatic Film Detect • 6-DoF Sensor Motion • 100% Character Consistency",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                }

                // Master One-Click Direct Button
                Button(
                    onClick = onOneClickDirect,
                    colors = ButtonDefaults.buttonColors(containerColor = AdyaElectricRed),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("one_click_direct_full_movie_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Direct Movie",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "1-Click Direct Movie",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Real-time telemetry status chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TelemetryChip(
                    label = "Style",
                    value = activeStyle.title.take(18) + "...",
                    accentColor = AdyaCyberCyan
                )
                TelemetryChip(
                    label = "Sensor Mode",
                    value = sensorData.activeMotionMode.take(16),
                    accentColor = NeonEmerald
                )
                TelemetryChip(
                    label = "Full Movie Lock",
                    value = "100% Guaranteed",
                    accentColor = CinemaGold
                )
                TelemetryChip(
                    label = "Audio Stems",
                    value = "4-Track Active",
                    accentColor = RoyalPurple
                )
            }
        }
    }
}

@Composable
private fun TelemetryChip(label: String, value: String, accentColor: Color) {
    Surface(
        color = StudioSurfaceVariant,
        shape = RoundedCornerShape(4.dp),
        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
            brush = Brush.horizontalGradient(listOf(accentColor.copy(alpha = 0.5f), accentColor))
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$label: ",
                color = TextSecondary,
                fontSize = 8.sp
            )
            Text(
                text = value,
                color = accentColor,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun StudioTabBar(
    selectedTab: StudioTab,
    onTabSelected: (StudioTab) -> Unit
) {
    Surface(
        color = StudioSurfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudioTab.values().forEach { tab ->
                val isSelected = selectedTab == tab
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onTabSelected(tab) }
                        .testTag("tab_${tab.name.lowercase()}"),
                    color = if (isSelected) CinemaGold else StudioSurface,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.title,
                            tint = if (isSelected) Color.Black else TextSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = tab.title,
                            color = if (isSelected) Color.Black else TextPrimary,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// TAB 1: AUTO DIRECTOR & STORYBOARD GENERATOR
// ==========================================

@Composable
private fun DirectorAndStoryboardTab(
    viewModel: CinemaStudioViewModel,
    activeStyle: FilmStylePreset,
    storyboardShots: List<StoryboardShot>
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1-Click Hollywood / Bollywood Preset Selector
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(10.dp),
                border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                    brush = Brush.horizontalGradient(listOf(CinemaGold, AdyaElectricRed))
                )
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
                        Text(
                            text = "1-CLICK HOLLYWOOD & BOLLYWOOD STYLES",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "Auto-Pacing & Grading",
                            color = CinemaGold,
                            fontSize = 9.sp
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilmStylePreset.values().forEach { style ->
                            val isChosen = activeStyle == style
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewModel.applyOneClickFilmStyle(style) }
                                    .testTag("style_preset_${style.name.lowercase()}"),
                                color = if (isChosen) AdyaElectricRed.copy(alpha = 0.25f) else StudioSurfaceVariant,
                                border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                                    brush = Brush.horizontalGradient(
                                        if (isChosen) listOf(AdyaElectricRed, CinemaGold)
                                        else listOf(StudioCardBorder, StudioCardBorder)
                                    )
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = style.title,
                                        color = if (isChosen) CinemaGold else TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                    Text(
                                        text = "Aspect: ${style.aspectRatio}",
                                        color = AdyaCyberCyan,
                                        fontSize = 8.sp
                                    )
                                    Text(
                                        text = style.colorGrading,
                                        color = TextSecondary,
                                        fontSize = 8.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Storyboard Shots Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "VISUAL STORYBOARD SHOT LIST (${storyboardShots.size} SHOTS)",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )

                Button(
                    onClick = {
                        viewModel.generateFullMovieStoryboard(
                            scriptPrompt = "Re-Direct Cinema",
                            style = activeStyle
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("regenerate_storyboard_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Regenerate",
                        tint = CinemaGold,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Regenerate Storyboard", color = CinemaGold, fontSize = 9.sp)
                }
            }
        }

        // Storyboard Shot Cards
        items(storyboardShots) { shot ->
            StoryboardShotCard(shot = shot)
        }
    }
}

@Composable
private fun StoryboardShotCard(shot: StoryboardShot) {
    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        shape = RoundedCornerShape(8.dp),
        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
            brush = Brush.horizontalGradient(listOf(StudioCardBorder, StudioSurfaceVariant))
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = AdyaElectricRed,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "SCENE ${shot.sceneNumber} • SHOT ${shot.shotNumber}",
                            color = Color.White,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = shot.title,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }

                Surface(
                    color = NeonEmerald.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = shot.consistencyVerification,
                        color = NeonEmerald,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }

            // Shot type & camera movement
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(6.dp)) {
                        Text("Lens & Composition", color = TextSecondary, fontSize = 7.sp)
                        Text(shot.shotType, color = AdyaCyberCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(6.dp)) {
                        Text("Camera Movement", color = TextSecondary, fontSize = 7.sp)
                        Text(shot.cameraMotion, color = CinemaGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Dialogue script
            Surface(
                color = StudioBackground,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Text("Dialogue Script (Voice Clone Synced):", color = TextSecondary, fontSize = 8.sp)
                    Text(
                        text = shot.dialogueScript,
                        color = TextPrimary,
                        fontSize = 10.sp,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                    )
                }
            }

            // Meta tags (Character, Wardrobe, Background)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ShotTag(label = "Character", value = shot.characterLocked, color = CinemaGold)
                ShotTag(label = "Wardrobe", value = shot.wardrobe, color = RoyalPurple)
                ShotTag(label = "Environment", value = shot.background, color = AdyaCyberCyan)
            }
        }
    }
}

@Composable
private fun ShotTag(label: String, value: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.15f),
        shape = RoundedCornerShape(4.dp)
    ) {
        Text(
            text = "$label: $value",
            color = color,
            fontSize = 7.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        )
    }
}

// ==========================================
// TAB 2: PHOTO-TO-CHARACTER CONSISTENCY LOCK
// ==========================================

@Composable
private fun CharacterConsistencyLockTab(
    viewModel: CinemaStudioViewModel,
    lockedCharacters: List<CharacterConsistencyLock>
) {
    var selectedRole by remember { mutableStateOf(CharacterRole.HERO) }
    var actorNameInput by remember { mutableStateOf("Bikash Kumar Naik") }
    var selectedPhotoPreset by remember { mutableStateOf("Bikash_Master_Photo_HQ.jpg") }

    val photoPresets = listOf(
        "Bikash_Master_Photo_HQ.jpg",
        "Priya_Lead_Photo_HQ.jpg",
        "Vikram_Antagonist_Photo_HQ.jpg",
        "Raghav_Senior_Photo.jpg",
        "Custom_User_Gallery_Photo.png"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Photo Ingestion & Consistency Lock Box
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(10.dp),
                border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                    brush = Brush.horizontalGradient(listOf(CinemaGold, AdyaCyberCyan))
                )
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PHOTO-TO-CHARACTER CONSISTENCY LOCK",
                            color = CinemaGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                        Surface(
                            color = NeonEmerald.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "512-VECTOR BIOMETRIC",
                                color = NeonEmerald,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = "Choose or upload a reference photo to lock facial topology, eye shape, and bone structure across 100% of the movie's scenes and angles without identity drift.",
                        color = TextSecondary,
                        fontSize = 9.sp
                    )

                    // Photo Preset Selection
                    Text("Select Photo Reference Source:", color = TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        photoPresets.forEach { photo ->
                            val isSelected = selectedPhotoPreset == photo
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { selectedPhotoPreset = photo }
                                    .testTag("photo_preset_${photo.take(8).lowercase()}"),
                                color = if (isSelected) CinemaGold else StudioSurfaceVariant,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoCamera,
                                        contentDescription = "Photo",
                                        tint = if (isSelected) Color.Black else TextSecondary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = photo.replace(".jpg", "").replace(".png", ""),
                                        color = if (isSelected) Color.Black else TextPrimary,
                                        fontSize = 9.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }

                    // Actor Name Input
                    OutlinedTextField(
                        value = actorNameInput,
                        onValueChange = { actorNameInput = it },
                        label = { Text("Character / Actor Name", fontSize = 9.sp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("character_name_input"),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CinemaGold,
                            unfocusedBorderColor = StudioCardBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )

                    // Big Lock Button
                    Button(
                        onClick = {
                            viewModel.lockCharacterPhoto(
                                role = selectedRole,
                                photoSource = selectedPhotoPreset,
                                customName = actorNameInput
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lock_character_full_movie_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Lock",
                            tint = Color.Black,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Lock Character Identity Across Full Movie (100% Guaranteed)",
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        // Active Locked Characters List
        item {
            Text(
                text = "ACTIVE LOCKED CHARACTERS (${lockedCharacters.size})",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
        }

        items(lockedCharacters) { char ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(8.dp),
                border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                    brush = Brush.horizontalGradient(
                        if (char.isLockedAcrossFullMovie) listOf(NeonEmerald, CinemaGold)
                        else listOf(StudioCardBorder, StudioCardBorder)
                    )
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = char.characterName,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = if (char.isLockedAcrossFullMovie) NeonEmerald.copy(alpha = 0.2f) else StudioSurfaceVariant,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = if (char.isLockedAcrossFullMovie) "100% FULL MOVIE LOCKED" else "UNLOCKED",
                                    color = if (char.isLockedAcrossFullMovie) NeonEmerald else TextSecondary,
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = "Role: ${char.role.roleName} • Source: ${char.photoSource}",
                            color = AdyaCyberCyan,
                            fontSize = 8.sp
                        )
                        Text(
                            text = "Biometric: ${char.facialTopologyPoints} facial points • Rigging: ${char.anatomicalSkeletonPoints} joints",
                            color = TextSecondary,
                            fontSize = 8.sp
                        )
                        Text(
                            text = "Wardrobe: ${char.currentWardrobe}",
                            color = CinemaGold,
                            fontSize = 8.sp
                        )
                    }

                    // Toggle Lock Switch
                    IconButton(
                        onClick = { viewModel.toggleCharacterFullMovieLock(char.id) },
                        modifier = Modifier.testTag("toggle_lock_${char.id}")
                    ) {
                        Icon(
                            imageVector = if (char.isLockedAcrossFullMovie) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = "Toggle Lock",
                            tint = if (char.isLockedAcrossFullMovie) NeonEmerald else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// TAB 3: CLOTH & WARDROBE SELECTOR
// ==========================================

@Composable
private fun ClothSelectorTab(
    viewModel: CinemaStudioViewModel,
    wardrobes: List<WardrobeItem>,
    lockedCharacters: List<CharacterConsistencyLock>
) {
    var targetRole by remember { mutableStateOf(CharacterRole.HERO) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "DYNAMIC FABRIC & COSTUME SELECTOR",
                        color = CinemaGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "Equip authentic wardrobe with dynamic real-time fabric physics simulation (silk drape micro-pleats, structured wool, and ballistic kevlar).",
                        color = TextSecondary,
                        fontSize = 9.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(CharacterRole.HERO, CharacterRole.HEROINE, CharacterRole.VILLAIN).forEach { role ->
                            val isSelected = targetRole == role
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { targetRole = role }
                                    .testTag("wardrobe_target_${role.name.lowercase()}"),
                                color = if (isSelected) AdyaElectricRed else StudioSurfaceVariant,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = role.roleName.take(12),
                                    color = if (isSelected) Color.White else TextPrimary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        items(wardrobes) { wardrobe ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(8.dp),
                border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                    brush = Brush.horizontalGradient(listOf(StudioCardBorder, StudioSurfaceVariant))
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = wardrobe.name,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = RoyalPurple.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = wardrobe.category,
                                    color = RoyalPurple,
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = "Physics: ${wardrobe.fabricSimulation}",
                            color = CinemaGold,
                            fontSize = 8.sp
                        )
                        Text(
                            text = wardrobe.description,
                            color = TextSecondary,
                            fontSize = 8.sp
                        )
                    }

                    Button(
                        onClick = { viewModel.selectWardrobe(targetRole, wardrobe) },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("equip_wardrobe_${wardrobe.id}")
                    ) {
                        Text("Equip", color = CinemaGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ==========================================
// TAB 4: BACKGROUND CHANGER (NEURAL SETS)
// ==========================================

@Composable
private fun BackgroundChangerTab(
    viewModel: CinemaStudioViewModel,
    backgrounds: List<BackgroundEnvironment>
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "1-CLICK NEURAL BACKGROUND CHANGER",
                        color = AdyaCyberCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "Instantly swap background environments with ray-traced lighting bounce cast onto actors' skin and wardrobe. Apply across all movie scenes in one click.",
                        color = TextSecondary,
                        fontSize = 9.sp
                    )
                }
            }
        }

        items(backgrounds) { bg ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(8.dp),
                border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                    brush = Brush.horizontalGradient(listOf(StudioCardBorder, AdyaCyberCyan.copy(alpha = 0.3f)))
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = bg.name,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                        Surface(
                            color = AdyaCyberCyan.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = bg.category,
                                color = AdyaCyberCyan,
                                fontSize = 7.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = "Lighting: ${bg.lightingEnvironment}",
                        color = CinemaGold,
                        fontSize = 8.sp
                    )
                    Text(
                        text = bg.description,
                        color = TextSecondary,
                        fontSize = 8.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = { viewModel.selectBackgroundEnvironment(sceneIndex = -1, bgId = bg.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = AdyaCyberCyan),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("apply_bg_${bg.id}")
                        ) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = "Apply", tint = Color.Black, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Apply to Full Movie", color = Color.Black, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// TAB 5: FULL BODY DEEP FAKE STUDIO
// ==========================================

@Composable
private fun DeepFakeStudioTab(
    viewModel: CinemaStudioViewModel,
    deepFakeState: DeepFakeStudioState,
    lockedCharacters: List<CharacterConsistencyLock>
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            shape = RoundedCornerShape(10.dp),
            border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                brush = Brush.horizontalGradient(listOf(RoyalPurple, CinemaGold))
            )
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "FULL BODY DEEP FAKE & ANATOMICAL RIGGING",
                    color = RoyalPurple,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
                Text(
                    text = "33-Point skeletal motion retargeting with micro-expression muscle alignment and realistic subsurface scattering.",
                    color = TextSecondary,
                    fontSize = 9.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    TelemetryChip("Skeleton", "33-Point Rig", RoyalPurple)
                    TelemetryChip("Skin Fidelity", "${deepFakeState.skinPoreFidelityPercent}% Realistic", NeonEmerald)
                    TelemetryChip("Micro-Expressions", "Active", CinemaGold)
                }
            }
        }

        // Toggles
        DeepFakeToggleRow(
            title = "33-Point Anatomical Skeletal Retargeting",
            description = "Maps real actor walk, fight gestures & posture onto avatar seamlessly",
            enabled = deepFakeState.anatomicalRetargetingActive,
            onToggle = { viewModel.toggleDeepFakeFeature("anatomical") },
            tag = "toggle_anatomical"
        )

        DeepFakeToggleRow(
            title = "Micro-Expression Muscle Tracking",
            description = "Eyebrow furrow, pupil dilation, cheek tension, and speech micro-nuance",
            enabled = deepFakeState.microExpressionSync,
            onToggle = { viewModel.toggleDeepFakeFeature("microExpression") },
            tag = "toggle_micro_expression"
        )

        DeepFakeToggleRow(
            title = "Neck & Hairline Seamless Blending",
            description = "Zero-seam collarbone and hair integration eliminating all uncanny artifacts",
            enabled = deepFakeState.neckHairlineBlending,
            onToggle = { viewModel.toggleDeepFakeFeature("neckBlending") },
            tag = "toggle_neck_blending"
        )

        DeepFakeToggleRow(
            title = "Subsurface Skin Scattering & Translucency",
            description = "Simulates authentic light penetration through skin tissue for natural cinema look",
            enabled = deepFakeState.subsurfaceScattering,
            onToggle = { viewModel.toggleDeepFakeFeature("subsurface") },
            tag = "toggle_subsurface"
        )
    }
}

@Composable
private fun DeepFakeToggleRow(
    title: String,
    description: String,
    enabled: Boolean,
    onToggle: () -> Unit,
    tag: String
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(description, color = TextSecondary, fontSize = 8.sp)
            }
            Switch(
                checked = enabled,
                onCheckedChange = { onToggle() },
                modifier = Modifier.testTag(tag),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = NeonEmerald,
                    uncheckedThumbColor = TextMuted,
                    uncheckedTrackColor = StudioSurfaceVariant
                )
            )
        }
    }
}

// ==========================================
// TAB 6: VOICE CLONE & MUSIC ENGINE
// ==========================================

@Composable
private fun VoiceCloneAndMusicTab(
    viewModel: CinemaStudioViewModel,
    voiceProfiles: List<VoiceCloneProfile>,
    musicScore: MusicScoreState
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Voice Clone Section
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(10.dp),
                border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                    brush = Brush.horizontalGradient(listOf(AdyaQuantumPurple, CinemaGold))
                )
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "VOICEOVER & BIKASH KUMAR NAIK VOICE CLONE",
                        color = AdyaQuantumPurple,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "Neural voice clone with emotional inflection and 99.8% phoneme-to-viseme lip-sync accuracy across Hindi, Odia, English, and South Indian languages.",
                        color = TextSecondary,
                        fontSize = 9.sp
                    )
                }
            }
        }

        items(voiceProfiles) { profile ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = profile.speakerName,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                        Surface(
                            color = NeonEmerald.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = profile.lipSyncFidelity,
                                color = NeonEmerald,
                                fontSize = 7.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text("Tone: ${profile.emotionalInflection} • Languages: ${profile.language}", color = AdyaCyberCyan, fontSize = 8.sp)
                    Text("Sample: ${profile.sampleDialogue}", color = TextSecondary, fontSize = 9.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                }
            }
        }

        // Generative BGM Score Engine
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(10.dp),
                border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                    brush = Brush.horizontalGradient(listOf(CinemaGold, AdyaElectricRed))
                )
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "ADAPTIVE FILM SCORE & STEM MIXER",
                                color = CinemaGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "${musicScore.currentStyleTitle} (${musicScore.tempoBpm} BPM)",
                                color = TextSecondary,
                                fontSize = 9.sp
                            )
                        }

                        Button(
                            onClick = { viewModel.toggleMusicPreview() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (musicScore.isPlayingPreview) NeonEmerald else AdyaElectricRed
                            ),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("toggle_music_preview_btn")
                        ) {
                            Icon(
                                imageVector = if (musicScore.isPlayingPreview) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (musicScore.isPlayingPreview) "Playing" else "Preview Score",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // 4 Audio Stems
                    StemVolumeSlider(
                        label = "Stem 1: Dialogue & Voice Clone",
                        volume = musicScore.dialogueVolume,
                        color = TrackVoiceColor,
                        onVolumeChange = { viewModel.updateMusicStem("dialogue", it) },
                        tag = "stem_dialogue"
                    )
                    StemVolumeSlider(
                        label = "Stem 2: Hans Zimmer Orchestral Strings & Brass",
                        volume = musicScore.orchestraVolume,
                        color = AdyaCyberCyan,
                        onVolumeChange = { viewModel.updateMusicStem("orchestra", it) },
                        tag = "stem_orchestra"
                    )
                    StemVolumeSlider(
                        label = "Stem 3: Indian Bansuri & Sitar Melody",
                        volume = musicScore.ethnicMelodyVolume,
                        color = CinemaGold,
                        onVolumeChange = { viewModel.updateMusicStem("ethnic", it) },
                        tag = "stem_ethnic"
                    )
                    StemVolumeSlider(
                        label = "Stem 4: 808 Sub-Bass & Heavy War Drums",
                        volume = musicScore.bassPercussionVolume,
                        color = AdyaElectricRed,
                        onVolumeChange = { viewModel.updateMusicStem("bass", it) },
                        tag = "stem_bass"
                    )
                }
            }
        }
    }
}

@Composable
private fun StemVolumeSlider(
    label: String,
    volume: Float,
    color: Color,
    onVolumeChange: (Float) -> Unit,
    tag: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = TextPrimary, fontSize = 8.sp)
            Text("${(volume * 100).toInt()}%", color = color, fontSize = 8.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = volume,
            onValueChange = onVolumeChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(tag),
            colors = SliderDefaults.colors(
                thumbColor = color,
                activeTrackColor = color,
                inactiveTrackColor = StudioSurfaceVariant
            )
        )
    }
}

// ==========================================
// TAB 7: 6-DOF SENSOR MOTION CAMERA LINK
// ==========================================

@Composable
private fun SensorMotionCameraTab(
    viewModel: CinemaStudioViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        com.example.ui.components.ProjectSensorMotionEngineCard(
            viewModel = viewModel
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Sensor Motion Director Capabilities:", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                Text("• Tilt phone forward/back: Dolly Tilt Up & Down with optical focus shift.", color = TextSecondary, fontSize = 8.sp)
                Text("• Tilt phone left/right: Cinematic Dutch Roll and Whip Pan transitions.", color = TextSecondary, fontSize = 8.sp)
                Text("• Gyroscope rotation: Smooth 360-degree drone orbit around actors.", color = TextSecondary, fontSize = 8.sp)
                Text("• Handheld Simulation Mode: Deterministic shoulder-rig, Steadicam & chase curves.", color = TextSecondary, fontSize = 8.sp)
            }
        }
    }
}

@Composable
private fun LightingEngineStudioTab(
    viewModel: CinemaStudioViewModel,
    activeLighting: LightingStyle,
    availableStyles: List<LightingStyle>
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp)
            .testTag("lighting_engine_studio_tab"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Hero Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(activeLighting.accentColorHex).copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(activeLighting.accentColorHex).copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LightMode,
                                    contentDescription = null,
                                    tint = Color(activeLighting.accentColorHex),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "LIGHTING CINEMATIC ENGINE",
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    letterSpacing = 0.5.sp
                                )
                                Text(
                                    text = "Multi-Pass Ray-Tracing & Spectral Scene Synthesis",
                                    color = TextSecondary,
                                    fontSize = 9.sp
                                )
                            }
                        }

                        Surface(
                            color = NeonEmerald.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(0.5.dp, NeonEmerald.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "${activeLighting.rayTracedBounces} Bounces Active",
                                color = NeonEmerald,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = "Direct the lighting mood of your movie. Presets dynamically calculate key-to-fill ratios, volumetric atmosphere fog, spectral kelvin temperature, and cast ray-traced shadows across actors and 3D scenes during the AI scene synthesis phase.",
                        color = TextSecondary,
                        fontSize = 9.5.sp,
                        lineHeight = 13.sp
                    )

                    // Active Style Highlight Banner
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(activeLighting.accentColorHex).copy(alpha = 0.4f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(activeLighting.accentColorHex).copy(alpha = 0.3f),
                                            StudioSurfaceVariant,
                                            StudioSurface
                                        )
                                    )
                                )
                                .padding(10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Active Style: ${activeLighting.name}",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "${activeLighting.colorTemperatureKelvin}K",
                                        color = Color(activeLighting.accentColorHex),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    text = "${activeLighting.category} • Fill Ratio ${activeLighting.fillRatio} • Key Angle ${activeLighting.keyLightAngleDegrees}°",
                                    color = TextSecondary,
                                    fontSize = 9.sp
                                )
                                Text(
                                    text = activeLighting.cinematicDescription,
                                    color = TextPrimary,
                                    fontSize = 9.5.sp,
                                    lineHeight = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // 1-Click Lighting Presets
        item {
            Text(
                text = "CINEMATIC LIGHTING STYLES (CLICK TO SELECT):",
                color = TextMuted,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.5.sp
            )
        }

        items(availableStyles) { style ->
            val isSelected = style.id == activeLighting.id
            val accent = Color(style.accentColorHex)

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) StudioSurfaceVariant else StudioSurface
                ),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 0.5.dp,
                    color = if (isSelected) accent else StudioCardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.selectLightingStyle(style) }
                    .testTag("studio_lighting_style_${style.id}")
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Text(
                                text = style.name,
                                color = if (isSelected) TextPrimary else TextSecondary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = accent.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "${style.colorTemperatureKelvin}K",
                                    color = accent,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                            if (isSelected) {
                                Surface(
                                    color = AdyaNeonOrange,
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "SELECTED",
                                        color = Color.White,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = style.cinematicDescription,
                        color = TextSecondary,
                        fontSize = 9.5.sp,
                        lineHeight = 13.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = StudioBackground,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "Volumetric: ${(style.volumetricDensity * 100).toInt()}%",
                                color = TextMuted,
                                fontSize = 8.5.sp,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            color = StudioBackground,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "Rim Light: ${(style.rimLightIntensity * 100).toInt()}%",
                                color = TextMuted,
                                fontSize = 8.5.sp,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            color = StudioBackground,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "Key Angle: ${style.keyLightAngleDegrees}°",
                                color = TextMuted,
                                fontSize = 8.5.sp,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // Live Parameters Slider Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.5.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "LIVE SCENE SYNTHESIS PARAMETERS:",
                        color = TextMuted,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.5.sp
                    )

                    // Volumetric Slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Volumetric Atmosphere Fog Density",
                                color = TextSecondary,
                                fontSize = 9.5.sp
                            )
                            Text(
                                text = "${(activeLighting.volumetricDensity * 100).toInt()}%",
                                color = Color(activeLighting.accentColorHex),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = activeLighting.volumetricDensity,
                            onValueChange = { viewModel.updateLightingVolumetric(it) },
                            valueRange = 0.0f..1.0f,
                            modifier = Modifier.fillMaxWidth().height(26.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = Color(activeLighting.accentColorHex),
                                activeTrackColor = Color(activeLighting.accentColorHex)
                            )
                        )
                    }

                    // Kelvin Slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Color Temperature (Kelvin Spectrum)",
                                color = TextSecondary,
                                fontSize = 9.5.sp
                            )
                            Text(
                                text = "${activeLighting.colorTemperatureKelvin}K",
                                color = Color(activeLighting.accentColorHex),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = activeLighting.colorTemperatureKelvin.toFloat(),
                            onValueChange = { viewModel.updateLightingKelvin(it.toInt()) },
                            valueRange = 1800f..10000f,
                            modifier = Modifier.fillMaxWidth().height(26.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = Color(activeLighting.accentColorHex),
                                activeTrackColor = Color(activeLighting.accentColorHex)
                            )
                        )
                    }

                    Button(
                        onClick = { viewModel.selectLightingStyle(activeLighting) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .testTag("studio_apply_lighting_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = AdyaNeonOrange),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Apply ${activeLighting.name} to Scene Synthesis",
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
