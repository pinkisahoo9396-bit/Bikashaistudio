package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ScreenplaySceneEntity
import com.example.intelligence2.CharacterPerformanceDirection
import com.example.intelligence2.HollywoodCameraMovement
import com.example.intelligence2.HollywoodShotRecommendation
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.components.ProjectSensorMotionEngineCard
import com.example.ui.theme.*

/**
 * ENGINE 10: CINEMATOGRAPHY ENGINE STUDIO SCREEN
 *
 * Full-stack optical & camera rig controller:
 * - Cinema Camera Body (ARRI Alexa 65, RED V-Raptor, Sony Venice 2, IMAX 70mm)
 * - Focal Length (18mm-85mm), Aperture T-Stop, Frame Rate (24-120fps), Color Temp Kelvin, Contrast Ratio
 * - Live Gemini 3.8 AI Director of Photography Shot Breakdown (respecting locked shots)
 * - Editable & lockable Hollywood Shot Intelligence cards + Character Performance Cues
 * - Direct handoff into Engine 11 (AI Image Studio) and Engine 12 (AI Video Studio)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CinematographyStudioScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler { viewModel.navigateTo(AppScreen.DASHBOARD) }

    LaunchedEffect(Unit) {
        viewModel.refreshCreativeControlRoom(1)
    }

    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val scenes by viewModel.screenplayScenes.collectAsStateWithLifecycle()
    val shots by viewModel.phase11HollywoodShots.collectAsStateWithLifecycle()
    val performances by viewModel.phase11CharacterPerformances.collectAsStateWithLifecycle()
    val isBusy by viewModel.isPhase11Busy.collectAsStateWithLifecycle()
    val feedback by viewModel.phase11ActionFeedback.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(CinemaGold)
                            )
                            Text(
                                text = "ENGINE 10: CINEMATOGRAPHY STUDIO",
                                color = CinemaGold,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }
                        Text(
                            text = "${project.title} • Camera Optics, Kelvin & Blocking",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.openCreativeControlRoom(1) },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = "Open Control Room", tint = CyberCyan)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = StudioBackground)
            )
        },
        containerColor = StudioBackground,
        modifier = modifier
            .fillMaxSize()
            .testTag("cinematography_studio_screen")
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isBusy) {
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = CinemaGold) }
            }
            feedback?.let { msg ->
                item {
                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(msg, color = TextPrimary, fontSize = 11.sp, modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = { viewModel.clearPhase11Feedback() },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = TextMuted)
                            }
                        }
                    }
                }
            }

            item {
                CinematographyOpticalRigPanel(
                    viewModel = viewModel,
                    scenes = scenes,
                    shots = shots,
                    performances = performances,
                    visualStyle = project.visualStyle,
                    isBusy = isBusy
                )
            }
        }
    }
}

@Composable
fun CinematographyOpticalRigPanel(
    viewModel: CinemaStudioViewModel,
    scenes: List<ScreenplaySceneEntity>,
    shots: List<HollywoodShotRecommendation>,
    performances: List<CharacterPerformanceDirection>,
    visualStyle: String,
    isBusy: Boolean,
    showDetailsSections: Boolean = true
) {
    var selectedScene by remember(scenes) { mutableIntStateOf(scenes.firstOrNull()?.sceneNumber ?: 1) }
    var cameraBody by remember { mutableStateOf("ARRI Alexa 65") }
    var focalLengthMm by remember { mutableIntStateOf(35) }
    var aperture by remember { mutableStateOf("T1.5") }
    var targetFps by remember { mutableIntStateOf(24) }
    var kelvinTemp by remember { mutableIntStateOf(4500) }
    var lightingRatio by remember { mutableStateOf("4:1 Dramatic") }
    var editingShot by remember { mutableStateOf<HollywoodShotRecommendation?>(null) }

    val opticsSpecString = "$cameraBody • ${focalLengthMm}mm Prime $aperture • ${kelvinTemp}K • $lightingRatio @ ${targetFps}fps"
    val sceneShots = remember(shots, selectedScene) {
        val filtered = shots.filter { it.sceneNumber == selectedScene }
        filtered.ifEmpty { shots }
    }
    val activeScene = scenes.find { it.sceneNumber == selectedScene }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Scene Pills
        val sceneNums = remember(scenes, shots) {
            (scenes.map { it.sceneNumber } + shots.map { it.sceneNumber } + listOf(1)).distinct().sorted()
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            sceneNums.forEach { sc ->
                FilterChip(
                    selected = selectedScene == sc,
                    onClick = {
                        selectedScene = sc
                        viewModel.loadCharacterPerformanceForScene(sc)
                    },
                    label = { Text("Scene #$sc", fontSize = 11.sp) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
            }
        }

        // Camera Rig & Optical Suite Card
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("OPTICAL RIG & LIGHTING PACKAGE", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)

                Text("CAMERA BODY", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ARRI Alexa 65", "RED V-Raptor 8K", "Sony Venice 2", "IMAX 70mm Film").forEach { body ->
                        FilterChip(
                            selected = cameraBody == body,
                            onClick = { cameraBody = body },
                            label = { Text(body, fontSize = 10.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }

                Text("ANAMORPHIC LENS & APERTURE", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(18, 24, 35, 50, 85).forEach { mm ->
                        FilterChip(
                            selected = focalLengthMm == mm,
                            onClick = { focalLengthMm = mm },
                            label = { Text("${mm}mm", fontSize = 10.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                    listOf("T1.4", "T1.5", "T2.8", "T4.0").forEach { ap ->
                        FilterChip(
                            selected = aperture == ap,
                            onClick = { aperture = ap },
                            label = { Text(ap, fontSize = 10.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }

                Text("FPS, KELVIN TEMPERATURE & LIGHTING RATIO", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(24, 48, 60, 120).forEach { fps ->
                        FilterChip(
                            selected = targetFps == fps,
                            onClick = { targetFps = fps },
                            label = { Text("${fps}fps", fontSize = 10.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                    listOf(3200, 4500, 5600, 7200).forEach { k ->
                        FilterChip(
                            selected = kelvinTemp == k,
                            onClick = { kelvinTemp = k },
                            label = { Text("${k}K", fontSize = 10.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                    listOf("2:1 Soft", "4:1 Dramatic", "8:1 Chiaroscuro").forEach { r ->
                        FilterChip(
                            selected = lightingRatio == r,
                            onClick = { lightingRatio = r },
                            label = { Text(r, fontSize = 10.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }

                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Active Rig: $opticsSpecString",
                        color = CyberCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Button(
                    onClick = {
                        viewModel.runAiCinematographyPlan(
                            sceneNumber = selectedScene,
                            cameraBody = cameraBody,
                            focalLengthMm = focalLengthMm,
                            aperture = aperture,
                            kelvinTemp = kelvinTemp,
                            targetFps = targetFps,
                            lightingRatio = lightingRatio,
                            visualStyle = visualStyle
                        )
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("cinema_ai_plan_btn")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Plan Scene #$selectedScene Optics with Gemini 3.8", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val prompt = activeScene?.let {
                                "${it.intExt} ${it.location} (${it.timeOfDay}), ${it.actionDescription}. Look: $visualStyle. Optics: $opticsSpecString"
                            } ?: "Cinematic hero still frame, $visualStyle, $opticsSpecString"
                            viewModel.openImageStudioWithHandoff(
                                prompt = prompt,
                                lightingAndCamera = opticsSpecString,
                                visualStyle = visualStyle,
                                sceneNumber = selectedScene,
                                sourceLabel = "Engine 10 Cinematography"
                            )
                        },
                        border = BorderStroke(1.dp, CinemaGold),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("cinema_apply_image_btn")
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Apply -> Image Studio", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            val prompt = activeScene?.let {
                                "${it.intExt} ${it.location}, ${it.actionDescription}. Camera Rig: $opticsSpecString"
                            } ?: "24fps cinema shot captured with $opticsSpecString"
                            viewModel.openVideoStudioWithHandoff(
                                prompt = prompt,
                                cameraMovement = sceneShots.firstOrNull()?.cameraMovementStyle?.label ?: "Slow creeping push-in on 3-axis gimbal",
                                lightingAndAtmosphere = "${kelvinTemp}K lighting, $lightingRatio contrast",
                                sceneNumber = selectedScene,
                                sourceLabel = "Engine 10 Cinematography"
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = StudioBackground),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("cinema_apply_video_btn")
                    ) {
                        Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Apply -> Video Studio", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Sensor Motion Engine (Live Hardware IMU Recording & Handheld Cinema Simulation)
        ProjectSensorMotionEngineCard(
            viewModel = viewModel,
            selectedSceneNumber = selectedScene
        )

        if (showDetailsSections) {
        // Shot Breakdown List
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("HOLLYWOOD SHOT INTELLIGENCE (${sceneShots.size} SHOTS)", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                if (sceneShots.isEmpty()) {
                    Text("No screenplay scenes found yet. Create scenes in Screenplay Engine or tap Plan Scene Optics above.", color = TextSecondary, fontSize = 11.sp)
                } else {
                    sceneShots.forEach { shot ->
                        Surface(
                            color = StudioSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "S${shot.sceneNumber} Shot #${shot.shotNumber}: ${shot.cameraMovementStyle.label}",
                                        color = CinemaGold,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        if (shot.isLocked) "LOCKED" else shot.status,
                                        color = if (shot.isLocked) CinemaGold else CyberCyan,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text("Lens: ${shot.lensCharacteristics} • ${shot.recommendedFps}fps • ${shot.depthOfField}", color = CyberCyan, fontSize = 10.sp)
                                Text("Angle: ${shot.cameraAngle} (${shot.cameraDistance})", color = TextSecondary, fontSize = 10.sp)
                                Text("Lighting: ${shot.lightingDirection}", color = TextSecondary, fontSize = 10.sp)
                                Text("Note: ${shot.cinematicMotionNote}", color = TextPrimary, fontSize = 10.sp)

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    OutlinedButton(
                                        onClick = { editingShot = shot },
                                        enabled = !shot.isLocked,
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) { Text("Edit", fontSize = 10.sp) }
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.respondToCreativeDecision(shot.shotId, "SHOT_SPEC", shot.shotId, "ACCEPTED", false)
                                        },
                                        enabled = !shot.isLocked,
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) { Text("Accept", fontSize = 10.sp, color = NeonEmerald) }
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.respondToCreativeDecision(
                                                shot.shotId,
                                                "SHOT_SPEC",
                                                shot.shotId,
                                                if (shot.isLocked) "UNLOCKED" else "LOCKED",
                                                !shot.isLocked
                                            )
                                        },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) { Text(if (shot.isLocked) "Unlock" else "Lock", fontSize = 10.sp, color = CinemaGold) }
                                    Button(
                                        onClick = {
                                            viewModel.openVideoStudioWithHandoff(
                                                prompt = "${shot.shotSize} - ${shot.cinematicMotionNote}. Lens: ${shot.lensCharacteristics}. Lighting: ${shot.lightingDirection}",
                                                cameraMovement = shot.cameraMovementStyle.label,
                                                lightingAndAtmosphere = shot.lightingDirection,
                                                sceneNumber = shot.sceneNumber,
                                                shotNumber = shot.shotNumber,
                                                sourceLabel = "S${shot.sceneNumber} Shot ${shot.shotNumber}"
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = StudioBackground),
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) { Text("Shoot Video", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Character Performance Direction Card
        if (performances.isNotEmpty()) {
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("CHARACTER PERFORMANCE DIRECTION (Scene #$selectedScene)", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    performances.forEach { perf ->
                        Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${perf.characterName} — ${perf.emotionalState}", color = CinemaGold, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                Text("Facial Cue: ${perf.facialExpressionCue}", color = TextPrimary, fontSize = 10.sp)
                                Text("Body Blocking: ${perf.bodyLanguageBlocking}", color = TextSecondary, fontSize = 10.sp)
                                Text("Reaction: ${perf.reactionCue}", color = CyberCyan, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
        }
    }

    editingShot?.let { shot ->
        var selectedMovement by remember { mutableStateOf(shot.cameraMovementStyle) }
        var angle by remember { mutableStateOf(shot.cameraAngle) }
        var lens by remember { mutableStateOf(shot.lensCharacteristics) }
        var lighting by remember { mutableStateOf(shot.lightingDirection) }
        var fpsText by remember { mutableStateOf(shot.recommendedFps.toString()) }
        var note by remember { mutableStateOf(shot.cinematicMotionNote) }

        AlertDialog(
            onDismissRequest = { editingShot = null },
            containerColor = StudioSurface,
            title = { Text("Edit Shot S${shot.sceneNumber}.${shot.shotNumber}", color = CinemaGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HollywoodCameraMovement.values().forEach { mv ->
                            FilterChip(
                                selected = selectedMovement == mv,
                                onClick = { selectedMovement = mv },
                                label = { Text(mv.name, fontSize = 9.sp) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }
                    OutlinedTextField(value = angle, onValueChange = { angle = it }, label = { Text("Angle") }, singleLine = true)
                    OutlinedTextField(value = lens, onValueChange = { lens = it }, label = { Text("Lens") }, singleLine = true)
                    OutlinedTextField(value = lighting, onValueChange = { lighting = it }, label = { Text("Lighting") }, singleLine = true)
                    OutlinedTextField(value = fpsText, onValueChange = { fpsText = it.filter { c -> c.isDigit() } }, label = { Text("FPS") }, singleLine = true)
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Direction Note") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateHollywoodShot(
                            shotId = shot.shotId,
                            movement = selectedMovement,
                            angle = angle,
                            lens = lens,
                            lighting = lighting,
                            fps = fpsText.toIntOrNull() ?: shot.recommendedFps,
                            note = note
                        )
                        editingShot = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground)
                ) { Text("Save Spec", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { editingShot = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}
