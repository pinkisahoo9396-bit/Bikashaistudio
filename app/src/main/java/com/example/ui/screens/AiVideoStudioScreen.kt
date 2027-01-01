package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.models.GenerationJobStatus
import com.example.data.models.GenerationMediaType
import com.example.data.models.ProviderConnectionStatus
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.components.CinemaVideoPlayerBox
import com.example.ui.theme.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiVideoStudioScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val currentProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val activeJobs by viewModel.activeJobs.collectAsStateWithLifecycle()
    val history by viewModel.generationHistory.collectAsStateWithLifecycle()
    val recentAssets by viewModel.projectAssets.collectAsStateWithLifecycle()
    val selectedChar by viewModel.selectedCharacterForGeneration.collectAsStateWithLifecycle()
    val studioMsg by viewModel.studioActionMessage.collectAsStateWithLifecycle()
    val pendingHandoff by viewModel.pendingVideoHandoff.collectAsStateWithLifecycle()
    val isLocalRendering by viewModel.apiKeySentinelEngine.isGenerating.collectAsStateWithLifecycle()
    val localRenderStatus by viewModel.apiKeySentinelEngine.generationStatusMessage.collectAsStateWithLifecycle()
    val localRenderProgress by viewModel.apiKeySentinelEngine.generationProgress.collectAsStateWithLifecycle()
    val isFreeAiGenerating by viewModel.isGeneratingFreeAiVideo.collectAsStateWithLifecycle()
    val freeAiProgress by viewModel.freeAiVideoProgress.collectAsStateWithLifecycle()
    val freeAiStatus by viewModel.freeAiVideoStatusMessage.collectAsStateWithLifecycle()
    val freeAiError by viewModel.freeAiVideoError.collectAsStateWithLifecycle()

    var videoProviders by remember { mutableStateOf(viewModel.providerRegistry.getVideoProviders()) }
    LaunchedEffect(Unit) {
        videoProviders = viewModel.providerRegistry.getDynamicProviders()
            .filter { it.category == GenerationMediaType.VIDEO }
    }
    val selectedProviderId by viewModel.providerRegistry.selectedVideoProviderId.collectAsStateWithLifecycle()

    var selectedModeTab by remember { mutableStateOf(0) } // 0: Text-to-Video, 1: Image-to-Video
    var promptText by remember {
        mutableStateOf("Cinematic push-in camera through rain-soaked Neo-Kashi cyber market, neon amber rim lights, reflections on wet asphalt, 24fps motion blur, high dynamic range.")
    }
    var firstFrameUri by remember { mutableStateOf<String?>(null) }
    var lastFrameUri by remember { mutableStateOf<String?>(null) }
    var selectedCameraMovement by remember { mutableStateOf("Slow creeping push-in on 3-axis gimbal") }
    var motionDescription by remember { mutableStateOf("24fps motion vectors, volumetric atmospheric rain and steam vents") }
    var lightingAndAtmosphere by remember { mutableStateOf("Amber rim light, volumetric steam, anamorphic flares") }
    var selectedDuration by remember { mutableStateOf(5) }
    var selectedAspectRatio by remember { mutableStateOf("16:9") }
    var selectedResolution by remember { mutableStateOf("1080p") }
    var targetSceneNumber by remember { mutableStateOf<Int?>(null) }
    var targetShotNumber by remember { mutableStateOf<Int?>(null) }
    var handoffBanner by remember { mutableStateOf<String?>(null) }
    var latestGeneratedVideoUri by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(pendingHandoff) {
        val h = viewModel.consumeVideoHandoff()
        if (h != null) {
            promptText = h.prompt
            h.firstFrameUri?.let {
                firstFrameUri = it
                selectedModeTab = 1
            }
            h.lastFrameUri?.let { lastFrameUri = it }
            h.cameraMovement?.let { selectedCameraMovement = it }
            h.motionDescription?.let { motionDescription = it }
            h.lightingAndAtmosphere?.let { lightingAndAtmosphere = it }
            h.aspectRatio?.let { selectedAspectRatio = it }
            targetSceneNumber = h.sceneNumber
            targetShotNumber = h.shotNumber
            handoffBanner = "Loaded shot brief from ${h.sourceLabel}"
        }
    }

    val firstFramePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) firstFrameUri = uri.toString()
    }
    val lastFramePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) lastFrameUri = uri.toString()
    }

    // Monitor for newly completed video job or local H.264 render
    val latestCompletedVideoJob = remember(history) {
        history.filter { it.mediaType == "VIDEO" && it.status == GenerationJobStatus.COMPLETED.name }
            .maxByOrNull { it.submittedTimestamp }
    }
    val latestFailedVideoJob = remember(history) {
        history.filter { it.mediaType == "VIDEO" && it.status == GenerationJobStatus.FAILED.name }
            .maxByOrNull { it.submittedTimestamp }
    }
    val latestLocalVideoAsset = recentAssets.firstOrNull { it.mediaType == "VIDEO" }
    var lastAutoSelectedUri by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(latestCompletedVideoJob?.outputAssetUri, latestLocalVideoAsset?.assetUri) {
        val newest = latestCompletedVideoJob?.outputAssetUri ?: latestLocalVideoAsset?.assetUri
        if (newest != null && newest != lastAutoSelectedUri) {
            lastAutoSelectedUri = newest
            latestGeneratedVideoUri = newest
        }
    }

    val activeVideoJob = activeJobs.firstOrNull { it.mediaType == "VIDEO" }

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
                                    .background(NeonCyan)
                            )
                            Text(
                                text = "ENGINE 12: AI VIDEO STUDIO",
                                color = NeonCyan,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                        Text(
                            text = "Project: ${currentProject.title} • Cloud Diffusion & Local H.264 MediaCodec",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(AppScreen.DASHBOARD) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.navigateTo(AppScreen.GENERATED_ASSETS_GALLERY) }) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = "Assets Gallery", tint = CinemaGold)
                    }
                    IconButton(onClick = { viewModel.navigateTo(AppScreen.GENERATION_QUEUE) }) {
                        BadgedBox(
                            badge = {
                                if (activeJobs.isNotEmpty()) {
                                    Badge(containerColor = CrimsonRed) { Text("${activeJobs.size}") }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Schedule, contentDescription = "Queue", tint = NeonCyan)
                        }
                    }
                    IconButton(onClick = { viewModel.navigateTo(AppScreen.PROVIDER_CONFIGURATION) }) {
                        Icon(Icons.Default.Settings, contentDescription = "Provider Settings", tint = TextSecondary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = StudioBackground)
            )
        },
        containerColor = StudioBackground,
        modifier = modifier
            .fillMaxSize()
            .testTag("video_studio_screen")
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                onClick = { viewModel.navigateTo(AppScreen.PHASE23_VIDEO_ENGINE) },
                color = ObsidianBlack,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CinemaGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("open_phase23_real_video_engine_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PHASE 23 • REAL AI VIDEO GENERATION ENGINE",
                            color = CinemaGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp
                        )
                        Text(
                            text = "Veo • Seedance • Runway • Luma • 18 Camera Controls • Persistent Queue & Vault",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.MovieCreation,
                        contentDescription = "Open Phase 23 Real AI Video Engine",
                        tint = CinemaGold
                    )
                }
            }

            handoffBanner?.let { banner ->
                Surface(
                    color = CyberCyan.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(banner, color = CyberCyan, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        TextButton(
                            onClick = { handoffBanner = null },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text("OK", fontSize = 10.sp) }
                    }
                }
            }

            studioMsg?.let { msg ->
                Surface(
                    color = NeonEmerald.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(msg, color = TextPrimary, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        TextButton(
                            onClick = { viewModel.clearStudioActionMessage() },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text("OK", fontSize = 10.sp) }
                    }
                }
            }

            // 1. Generation Mode Tabs (Text-to-Video vs Image-to-Video)
            TabRow(
                selectedTabIndex = selectedModeTab,
                containerColor = StudioCardBackground,
                contentColor = NeonCyan
            ) {
                Tab(
                    selected = selectedModeTab == 0,
                    onClick = { selectedModeTab = 0 },
                    modifier = Modifier.testTag("video_mode_t2v"),
                    text = { Text("TEXT-TO-VIDEO", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                )
                Tab(
                    selected = selectedModeTab == 1,
                    onClick = { selectedModeTab = 1 },
                    modifier = Modifier.testTag("video_mode_i2v"),
                    text = { Text("IMAGE-TO-VIDEO", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                )
            }

            // 2. Active Provider Badge
            val activeVideoProv = videoProviders.find { it.id == selectedProviderId }
            Surface(
                color = StudioCardBackground,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ACTIVE VIDEO ENGINE • ${activeVideoProv?.status?.name ?: "UNCONFIGURED"}",
                            color = if (activeVideoProv?.status == ProviderConnectionStatus.CONNECTED) NeonEmerald else CinemaGold,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = activeVideoProv?.name ?: "Google Veo",
                            color = NeonCyan,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Model: ${activeVideoProv?.engineModel ?: "veo-2-ultra-cinema"} • Pricing: ${activeVideoProv?.pricingPerUnit ?: "Metered"}",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }

                    Button(
                        onClick = { viewModel.navigateTo(AppScreen.MODEL_SELECTION) },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioBackground),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("video_switch_model_btn")
                    ) {
                        Text("Switch Model", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Active Character DNA Consistency Lock Strip
            Surface(
                color = StudioCardBackground,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (selectedChar != null) NeonEmerald.copy(alpha = 0.5f) else StudioCardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("video_character_dna_strip")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Face,
                            contentDescription = "Character DNA Lock",
                            tint = if (selectedChar != null) NeonEmerald else TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = selectedChar?.let { "CHARACTER DNA LOCKED: ${it.name}" } ?: "NO CHARACTER DNA LOCKED",
                                color = if (selectedChar != null) NeonEmerald else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = selectedChar?.let { "${it.ageDescription} • ${it.clothing}" }
                                    ?: "Optional: lock consistent hero face & outfit across shots",
                                color = TextMuted,
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    TextButton(
                        onClick = { viewModel.navigateTo(AppScreen.CHARACTER_CONSISTENCY_HUB) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("video_pick_character_btn")
                    ) {
                        Text(
                            text = if (selectedChar != null) "Change" else "Select",
                            color = CyberCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Failed Video Job Error Banner + Local MediaCodec Fallback + Provider Config
            if (activeVideoJob == null && latestFailedVideoJob != null && (latestGeneratedVideoUri == null || (latestFailedVideoJob.submittedTimestamp > (latestCompletedVideoJob?.submittedTimestamp ?: 0L)))) {
                Surface(
                    color = KineRed.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, KineRed.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("video_error_banner")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("CLOUD VIDEO STATUS (${latestFailedVideoJob.providerName})", color = KineRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(latestFailedVideoJob.errorMessage ?: "Cloud video request failed.", color = TextPrimary, fontSize = 11.sp)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.retryJob(latestFailedVideoJob.jobId) },
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text("Retry Job", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                            OutlinedButton(
                                onClick = { viewModel.navigateTo(AppScreen.PROVIDER_CONFIGURATION) },
                                border = BorderStroke(1.dp, CyberCyan),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text("Configure API", color = CyberCyan, fontSize = 10.sp) }
                            Button(
                                onClick = {
                                    viewModel.renderLocalMediaCodecVideo(
                                        prompt = promptText,
                                        visualStyle = lightingAndAtmosphere,
                                        durationSeconds = selectedDuration,
                                        resolution = selectedResolution,
                                        aspectRatio = selectedAspectRatio,
                                        sceneNumber = targetSceneNumber
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = StudioBackground),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text("Render Local MP4", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }

            if (!freeAiError.isNullOrBlank() && !isFreeAiGenerating) {
                Surface(
                    color = CrimsonRed.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("free_ai_video_error_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = "Real AI Error", tint = CrimsonRed)
                        Text(
                            text = "Real AI Video (ZeroGPU): ${freeAiError ?: ""}",
                            color = TextPrimary,
                            fontSize = 11.sp,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { viewModel.clearFreeAiVideoError() },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text("OK", color = TextPrimary, fontSize = 10.sp) }
                    }
                }
            }

            // 3. Playable Video Player & Preview Canvas
            Surface(
                color = StudioCardBackground,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (activeVideoJob != null || isLocalRendering || isFreeAiGenerating) NeonCyan else StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (activeVideoJob != null || isLocalRendering || isFreeAiGenerating) {
                            val pct = when {
                                isFreeAiGenerating -> (freeAiProgress * 100).toInt()
                                activeVideoJob != null -> activeVideoJob.progressPercent
                                else -> (localRenderProgress * 100).toInt()
                            }
                            val heading = if (isFreeAiGenerating) {
                                "Generating Real AI Video (ZeroGPU)... ($pct%)"
                            } else {
                                "Rendering 24fps Video Stream... ($pct%)"
                            }
                            val msg = when {
                                isFreeAiGenerating -> freeAiStatus
                                activeVideoJob != null -> activeVideoJob.providerName
                                else -> localRenderStatus
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            ) {
                                CircularProgressIndicator(color = NeonCyan)
                                LinearProgressIndicator(
                                    progress = { (pct / 100f).coerceIn(0f, 1f) },
                                    color = NeonCyan,
                                    trackColor = StudioBackground,
                                    modifier = Modifier
                                        .fillMaxWidth(0.75f)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                                Text(
                                    text = heading,
                                    color = NeonCyan,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(text = msg, color = TextMuted, fontSize = 10.sp)
                                if (activeVideoJob != null) {
                                    OutlinedButton(
                                        onClick = { viewModel.cancelJob(activeVideoJob.jobId) },
                                        border = BorderStroke(1.dp, CrimsonRed),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonRed),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("video_cancel_job_btn")
                                    ) { Text("Cancel Job", fontSize = 11.sp) }
                                } else if (isFreeAiGenerating) {
                                    OutlinedButton(
                                        onClick = { viewModel.cancelFreeAiVideoGeneration() },
                                        border = BorderStroke(1.dp, CrimsonRed),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonRed),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("video_cancel_zerogpu_btn")
                                    ) { Text("Cancel AI Request", fontSize = 11.sp) }
                                }
                            }
                        } else if (latestGeneratedVideoUri != null) {
                            val activeClip = recentAssets.firstOrNull { it.assetUri == latestGeneratedVideoUri }
                            val clipBadge = if (activeClip != null) {
                                "MP4 • ${activeClip.durationSeconds ?: selectedDuration}s • ${activeClip.resolution.ifBlank { selectedResolution }}"
                            } else {
                                "MP4 CLIP • ${selectedDuration}s • $selectedResolution"
                            }
                            CinemaVideoPlayerBox(
                                videoUriString = latestGeneratedVideoUri!!,
                                badgeLabel = clipBadge,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.MovieCreation, contentDescription = null, modifier = Modifier.size(44.dp), tint = TextMuted)
                                Text("Ready to Generate 24fps Cinematic Video", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("Configure motion vectors below • Cloud or Local Hardware H.264", color = TextMuted, fontSize = 11.sp)
                            }
                        }
                    }

                    if (latestGeneratedVideoUri != null && activeVideoJob == null && !isLocalRendering && !isFreeAiGenerating) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(StudioBackground.copy(alpha = 0.9f))
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    latestGeneratedVideoUri?.let { uri ->
                                        clipboardManager.setText(AnnotatedString(uri))
                                        Toast.makeText(context, "Video clip path copied", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("video_copy_uri_btn")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp), tint = TextSecondary)
                                Spacer(Modifier.width(4.dp))
                                Text("Copy", color = TextSecondary, fontSize = 10.sp)
                            }

                            Button(
                                onClick = {
                                    latestGeneratedVideoUri?.let { uri ->
                                        viewModel.saveAssetToProjectTimeline(
                                            assetUri = uri,
                                            title = "AI Video${targetSceneNumber?.let { " S$it" } ?: ""}",
                                            mediaType = "VIDEO",
                                            durationSeconds = selectedDuration,
                                            sceneNumber = targetSceneNumber
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("video_save_timeline_btn")
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(14.dp), tint = StudioBackground)
                                Spacer(Modifier.width(4.dp))
                                Text("Save & Timeline", color = StudioBackground, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    latestGeneratedVideoUri?.let { uri ->
                                        viewModel.exportLocalMp4ToSharedMovies(uri, promptText)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("video_download_mp4_btn")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(14.dp), tint = StudioBackground)
                                Spacer(Modifier.width(4.dp))
                                Text("Download MP4", color = StudioBackground, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { viewModel.navigateTo(AppScreen.EDITOR) },
                                border = BorderStroke(1.dp, NeonCyan),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("video_open_editor_btn")
                            ) {
                                Icon(Icons.Default.MovieFilter, contentDescription = null, modifier = Modifier.size(14.dp), tint = NeonCyan)
                                Spacer(Modifier.width(4.dp))
                                Text("Open Editor", color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { viewModel.openVoiceLipSyncControlRoom(initialTab = 4) },
                                border = BorderStroke(1.dp, RoyalPurple),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("video_to_lipsync_btn")
                            ) {
                                Icon(Icons.Default.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(14.dp), tint = RoyalPurple)
                                Spacer(Modifier.width(4.dp))
                                Text("To Lip-Sync", color = RoyalPurple, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 4. Image-to-Video First Frame and Last Frame Inputs (if mode 1)
            if (selectedModeTab == 1) {
                Surface(
                    color = StudioCardBackground,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "IMAGE-TO-VIDEO KEYFRAME INPUTS",
                            color = NeonCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            // First Frame Box
                            Surface(
                                color = StudioBackground,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (firstFrameUri != null) NeonCyan else StudioCardBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(110.dp)
                                    .clickable {
                                        firstFramePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                                    .testTag("video_first_frame_picker")
                            ) {
                                if (firstFrameUri != null) {
                                    Box {
                                        AsyncImage(
                                            model = firstFrameUri,
                                            contentDescription = "First Frame",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                        Text(
                                            "FIRST FRAME",
                                            color = NeonCyan,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .background(StudioBackground.copy(alpha = 0.72f))
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                        IconButton(
                                            onClick = { firstFrameUri = null },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .testTag("video_first_frame_clear_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Clear first frame",
                                                tint = TextPrimary,
                                                modifier = Modifier
                                                    .background(StudioBackground.copy(alpha = 0.75f), CircleShape)
                                                    .padding(2.dp)
                                                    .size(16.dp)
                                            )
                                        }
                                    }
                                } else {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(24.dp))
                                        Spacer(Modifier.height(4.dp))
                                        Text("First Frame (Required)", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Text("Tap to upload", color = TextMuted, fontSize = 8.sp)
                                    }
                                }
                            }

                            // Last Frame Box
                            Surface(
                                color = StudioBackground,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (lastFrameUri != null) CinemaGold else StudioCardBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(110.dp)
                                    .clickable {
                                        lastFramePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                                    .testTag("video_last_frame_picker")
                            ) {
                                if (lastFrameUri != null) {
                                    Box {
                                        AsyncImage(
                                            model = lastFrameUri,
                                            contentDescription = "Last Frame",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                        Text(
                                            "LAST FRAME",
                                            color = CinemaGold,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .background(StudioBackground.copy(alpha = 0.72f))
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                        IconButton(
                                            onClick = { lastFrameUri = null },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .testTag("video_last_frame_clear_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Clear last frame",
                                                tint = TextPrimary,
                                                modifier = Modifier
                                                    .background(StudioBackground.copy(alpha = 0.75f), CircleShape)
                                                    .padding(2.dp)
                                                    .size(16.dp)
                                            )
                                        }
                                    }
                                } else {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(24.dp))
                                        Spacer(Modifier.height(4.dp))
                                        Text("Last Frame (Optional)", color = TextSecondary, fontSize = 10.sp)
                                        Text("Interpolation endpoint", color = TextMuted, fontSize = 8.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Scene Prompt & Motion Editor
            Surface(
                color = StudioCardBackground,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("SCENE PROMPT & PHYSICAL MOTION", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = promptText,
                        onValueChange = { promptText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 100.dp)
                            .testTag("video_prompt_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CinemaGold,
                            unfocusedBorderColor = StudioCardBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        placeholder = { Text("Describe the action, character speed, environment interaction...", color = TextMuted) }
                    )

                    Text("QUICK SCENE PRESETS", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val quickPresets = listOf(
                            "K-Drama Rain" to "Two strangers sharing an umbrella under warm Seoul café lanterns during gentle evening rain, shallow depth of field, soft emotional push-in, 24fps.",
                            "Neo-Kashi Action" to "Cyberpunk hero sprinting across neon-drenched monsoon rooftops in Neo-Kashi, amber reflections, dynamic tracking shot, 24fps motion blur.",
                            "Epic Sunrise" to "Ancient sandstone citadel emerging through golden Himalayan dawn mist, sweeping crane reveal, volumetric god rays, cinematic color grade.",
                            "Vertical Reel 9:16" to "Close-up dramatic reveal of a detective turning toward rain-streaked glass at midnight, moody teal-and-amber lighting, vertical framing."
                        )
                        items(quickPresets) { (label, preset) ->
                            FilterChip(
                                selected = promptText == preset,
                                onClick = {
                                    promptText = preset
                                    if (label.contains("9:16")) selectedAspectRatio = "9:16"
                                },
                                label = { Text(label, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CinemaGold,
                                    selectedLabelColor = StudioBackground,
                                    containerColor = StudioBackground,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }

                    Text("CAMERA MOVEMENT INSTRUCTION", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val moves = listOf(
                            "Slow creeping push-in on 3-axis gimbal",
                            "High-speed tracking shot right-to-left",
                            "Crane up 45-degree overhead reveal",
                            "360-degree orbital hero wrap",
                            "Dutch tilt action dynamic dolly",
                            "Drone low-altitude fly-through"
                        )
                        items(moves) { move ->
                            val isSelected = selectedCameraMovement == move
                            Surface(
                                color = if (isSelected) NeonCyan.copy(alpha = 0.2f) else StudioBackground,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, if (isSelected) NeonCyan else StudioCardBorder),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable { selectedCameraMovement = move }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = move,
                                        color = if (isSelected) NeonCyan else TextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text("MOTION DYNAMICS DESCRIPTION (24FPS VECTORS)", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = motionDescription,
                        onValueChange = { motionDescription = it },
                        modifier = Modifier.fillMaxWidth().testTag("video_motion_input"),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = StudioCardBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )

                    Spacer(Modifier.height(4.dp))
                    Text("ENVIRONMENT & LIGHTING DYNAMICS", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = lightingAndAtmosphere,
                        onValueChange = { lightingAndAtmosphere = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = StudioCardBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                }
            }

            // 6. Video Duration, Aspect Ratio & Resolution
            Surface(
                color = StudioCardBackground,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("CLIP DURATION", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5, 10, 15).forEach { seconds ->
                            val isSelected = selectedDuration == seconds
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedDuration = seconds },
                                label = { Text("${seconds}s Clip", fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan,
                                    selectedLabelColor = StudioBackground,
                                    containerColor = StudioBackground,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }

                    Text("RESOLUTION & ASPECT RATIO", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("1080p Cinema", "4K UHD Master").forEach { res ->
                            val isSelected = selectedResolution == res.substringBefore(" ")
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedResolution = res.substringBefore(" ") },
                                label = { Text(res, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CinemaGold,
                                    selectedLabelColor = StudioBackground,
                                    containerColor = StudioBackground,
                                    labelColor = TextSecondary
                                )
                            )
                        }

                        listOf("16:9", "9:16", "1:1").forEach { ratio ->
                            val isSelected = selectedAspectRatio == ratio
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedAspectRatio = ratio },
                                label = { Text(ratio, fontSize = 11.sp) },
                                modifier = Modifier.testTag("video_aspect_${ratio.replace(":", "x")}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonEmerald,
                                    selectedLabelColor = StudioBackground,
                                    containerColor = StudioBackground,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }

            // 7. Primary Actions: Real Free AI Video (ZeroGPU), Cloud Provider, and Offline Slate MP4
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (promptText.isBlank()) {
                            Toast.makeText(context, "Please enter a scene prompt", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val fullPrompt = listOf(promptText, selectedCameraMovement, lightingAndAtmosphere)
                            .filter { it.isNotBlank() }
                            .joinToString(", ")
                        viewModel.generateFreeLtxAiVideo(
                            prompt = fullPrompt,
                            aspectRatio = selectedAspectRatio,
                            durationSeconds = selectedDuration.coerceIn(1, 5),
                            sceneNumber = targetSceneNumber
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("generate_real_ai_video_free_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                    shape = RoundedCornerShape(10.dp),
                    enabled = activeVideoJob == null && !isLocalRendering && !isFreeAiGenerating
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = StudioBackground)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isFreeAiGenerating) {
                            "GENERATING REAL AI VIDEO..."
                        } else {
                            "GENERATE REAL AI VIDEO (FREE • ZEROGPU)"
                        },
                        color = StudioBackground,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    )
                }

                Text(
                    text = "LTX-Video ZeroGPU (₹0.00, no key): outputs real silent H.264 MP4 (1-5s). Errors are shown honestly without fake fallback.",
                    color = TextMuted,
                    fontSize = 10.sp
                )

                Button(
                    onClick = {
                        if (promptText.isBlank()) {
                            Toast.makeText(context, "Please enter a scene prompt", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (selectedModeTab == 1 && firstFrameUri.isNullOrBlank()) {
                            Toast.makeText(context, "Please select a First Frame image for Image-to-Video", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val jobId = viewModel.submitVideoJob(
                            prompt = promptText,
                            firstFrameUri = if (selectedModeTab == 1) firstFrameUri else null,
                            lastFrameUri = if (selectedModeTab == 1) lastFrameUri else null,
                            character = selectedChar,
                            cameraMovement = selectedCameraMovement,
                            motionDescription = motionDescription,
                            lightingAndAtmosphere = lightingAndAtmosphere,
                            durationSeconds = selectedDuration,
                            aspectRatio = selectedAspectRatio,
                            resolution = selectedResolution,
                            sceneId = targetSceneNumber?.let { "scene-$it" },
                            sceneNumber = targetSceneNumber,
                            shotNumber = targetShotNumber
                        )
                        Toast.makeText(context, "Video rendering job submitted: $jobId", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("render_cloud_video_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                    shape = RoundedCornerShape(10.dp),
                    enabled = activeVideoJob == null && !isLocalRendering && !isFreeAiGenerating
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = null, tint = StudioBackground)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (activeVideoJob != null) "CLOUD JOB RUNNING..." else "GENERATE WITH CLOUD PROVIDER",
                        color = StudioBackground,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (promptText.isBlank()) {
                            Toast.makeText(context, "Please enter a scene prompt", Toast.LENGTH_SHORT).show()
                            return@OutlinedButton
                        }
                        viewModel.renderLocalMediaCodecVideo(
                            prompt = promptText,
                            visualStyle = lightingAndAtmosphere,
                            durationSeconds = selectedDuration,
                            resolution = selectedResolution,
                            aspectRatio = selectedAspectRatio,
                            sceneNumber = targetSceneNumber
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("render_local_mp4_btn"),
                    border = BorderStroke(1.dp, CinemaGold),
                    shape = RoundedCornerShape(10.dp),
                    enabled = activeVideoJob == null && !isLocalRendering && !isFreeAiGenerating
                ) {
                    Icon(Icons.Default.Memory, contentDescription = null, tint = CinemaGold)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "RENDER OFFLINE SLATE MP4 (NON-AI • FREE)",
                        color = CinemaGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 8. Recent Project Video Clips
            val recentVideos = remember(recentAssets) { recentAssets.filter { it.mediaType == "VIDEO" } }
            if (recentVideos.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "RECENT GENERATED CLIPS (${recentVideos.size})",
                        color = TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(items = recentVideos, key = { it.assetId }) { asset ->
                            val isSelected = latestGeneratedVideoUri == asset.assetUri
                            Surface(
                                color = StudioCardBackground,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) NeonCyan else StudioCardBorder),
                                modifier = Modifier
                                    .size(width = 136.dp, height = 88.dp)
                                    .clickable { latestGeneratedVideoUri = asset.assetUri }
                                    .testTag("recent_video_clip_${asset.assetId}")
                            ) {
                                Box {
                                    AsyncImage(
                                        model = asset.thumbnailUri ?: asset.assetUri,
                                        contentDescription = asset.title,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                    Icon(
                                        Icons.Default.PlayCircle,
                                        contentDescription = "Play ${asset.title}",
                                        tint = if (isSelected) CinemaGold else NeonCyan,
                                        modifier = Modifier.size(26.dp).align(Alignment.Center)
                                    )
                                    Surface(
                                        color = StudioBackground.copy(alpha = 0.85f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .align(Alignment.BottomCenter)
                                    ) {
                                        Text(
                                            text = "${asset.durationSeconds ?: selectedDuration}s • ${asset.title}",
                                            color = if (isSelected) NeonCyan else TextPrimary,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
