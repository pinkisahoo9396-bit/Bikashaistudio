package com.example.ui.screens

import android.content.Context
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
import com.example.data.models.CharacterDnaProfile
import com.example.data.models.GenerationJobStatus
import com.example.data.models.GenerationMediaType
import com.example.data.models.ProviderConnectionStatus
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiImageStudioScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val currentProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val characters by viewModel.currentCharacterDnaList.collectAsStateWithLifecycle()
    val selectedChar by viewModel.selectedCharacterForGeneration.collectAsStateWithLifecycle()
    val activeJobs by viewModel.activeJobs.collectAsStateWithLifecycle()
    val history by viewModel.generationHistory.collectAsStateWithLifecycle()
    val recentAssets by viewModel.projectAssets.collectAsStateWithLifecycle()
    val studioMsg by viewModel.studioActionMessage.collectAsStateWithLifecycle()
    val pendingHandoff by viewModel.pendingImageHandoff.collectAsStateWithLifecycle()

    var imageProviders by remember { mutableStateOf(viewModel.providerRegistry.getImageProviders()) }
    LaunchedEffect(Unit) {
        imageProviders = viewModel.providerRegistry.getDynamicProviders()
            .filter { it.category == GenerationMediaType.IMAGE }
    }
    val selectedProviderId by viewModel.providerRegistry.selectedImageProviderId.collectAsStateWithLifecycle()

    var promptText by remember {
        mutableStateOf("Cinematic hero close-up in torrential rain, amber neon reflections, anamorphic lens flare, photorealistic 8K, cinematic depth of field.")
    }
    var negativePrompt by remember { mutableStateOf("blurry, low quality, cartoon, extra limbs, distorted face, oversaturated") }
    var selectedAspectRatio by remember { mutableStateOf("16:9") }
    var selectedResolution by remember { mutableStateOf("1K") }
    var selectedStyle by remember { mutableStateOf("Hollywood Nolan IMAX 70mm") }
    var selectedCamera by remember { mutableStateOf("Low-Angle 24mm Anamorphic, Chiaroscuro 8:1") }
    var customReferenceUri by remember { mutableStateOf<String?>(null) }
    var targetSceneNumber by remember { mutableStateOf<Int?>(null) }
    var targetShotNumber by remember { mutableStateOf<Int?>(null) }
    var handoffBanner by remember { mutableStateOf<String?>(null) }
    var showCharacterPicker by remember { mutableStateOf(false) }
    var latestGeneratedUri by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(pendingHandoff) {
        val h = viewModel.consumeImageHandoff()
        if (h != null) {
            promptText = h.prompt
            h.negativePrompt?.let { negativePrompt = it }
            h.lightingAndCamera?.let { selectedCamera = it }
            h.visualStyle?.let { selectedStyle = it }
            h.aspectRatio?.let { selectedAspectRatio = it }
            h.referenceImageUri?.let { customReferenceUri = it }
            targetSceneNumber = h.sceneNumber
            targetShotNumber = h.shotNumber
            handoffBanner = "Loaded brief from ${h.sourceLabel}"
        }
    }

    // Android zero-permission Photo Picker for scene/character reference images
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            customReferenceUri = uri.toString()
            Toast.makeText(context, "Reference image loaded", Toast.LENGTH_SHORT).show()
        }
    }

    // Monitor for newly completed image job
    val latestCompletedImageJob = history.firstOrNull { it.mediaType == "IMAGE" && it.status == GenerationJobStatus.COMPLETED.name }
    val latestFailedImageJob = history.firstOrNull { it.mediaType == "IMAGE" && it.status == GenerationJobStatus.FAILED.name }
    LaunchedEffect(latestCompletedImageJob?.outputAssetUri) {
        if (latestCompletedImageJob?.outputAssetUri != null) {
            latestGeneratedUri = latestCompletedImageJob.outputAssetUri
        }
    }

    val activeImageJob = activeJobs.firstOrNull { it.mediaType == "IMAGE" }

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
                                text = "ENGINE 11: AI IMAGE STUDIO",
                                color = CinemaGold,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                        Text(
                            text = "Project: ${currentProject.title} • Gemini Nano Banana 2.1",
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
            .testTag("image_studio_screen")
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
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
                        TextButton(onClick = { handoffBanner = null }) { Text("OK", fontSize = 10.sp) }
                    }
                }
            }

            studioMsg?.let { msg ->
                Surface(
                    color = NeonEmerald.copy(alpha = 0.15f),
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
                        TextButton(onClick = { viewModel.clearStudioActionMessage() }) { Text("OK", fontSize = 10.sp) }
                    }
                }
            }

            // 1. Provider & Pipeline Banner
            val activeProv = imageProviders.find { it.id == selectedProviderId }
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
                            text = "ACTIVE IMAGE PROVIDER • ${activeProv?.status?.name ?: "READY"}",
                            color = if (activeProv?.status == ProviderConnectionStatus.CONNECTED) NeonEmerald else CinemaGold,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = activeProv?.name ?: "Gemini Image Services",
                            color = NeonCyan,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Model: ${activeProv?.engineModel ?: "gemini-nano-banana-2.1"} • ${activeProv?.pricingPerUnit ?: "Metered"}",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }

                    Button(
                        onClick = { viewModel.navigateTo(AppScreen.MODEL_SELECTION) },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioBackground),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Switch Model", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Failed Image Job Error Card with Retry & Provider Configuration
            if (activeImageJob == null && latestFailedImageJob != null && (latestGeneratedUri == null || (latestFailedImageJob.submittedTimestamp > (latestCompletedImageJob?.submittedTimestamp ?: 0L)))) {
                Surface(
                    color = KineRed.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, KineRed.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("image_error_banner")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("IMAGE GENERATION ERROR (${latestFailedImageJob.providerName})", color = KineRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(latestFailedImageJob.errorMessage ?: "Image generation failed.", color = TextPrimary, fontSize = 11.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.retryJob(latestFailedImageJob.jobId) },
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text("Retry Job", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                            OutlinedButton(
                                onClick = { viewModel.navigateTo(AppScreen.PROVIDER_CONFIGURATION) },
                                border = BorderStroke(1.dp, CyberCyan),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text("Provider Config", color = CyberCyan, fontSize = 10.sp) }
                        }
                    }
                }
            }

            // 2. Image Preview & Action Canvas
            Surface(
                color = StudioCardBackground,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (activeImageJob != null) CinemaGold else StudioCardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (activeImageJob != null) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(color = CinemaGold)
                            Text(
                                text = "Synthesizing Neural Frame... (${activeImageJob.progressPercent}%)",
                                color = CinemaGold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Provider: ${activeImageJob.providerName} • Multi-pass diffusion",
                                color = TextMuted,
                                fontSize = 10.sp
                            )
                            OutlinedButton(
                                onClick = { viewModel.cancelJob(activeImageJob.jobId) },
                                border = BorderStroke(1.dp, CrimsonRed),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonRed)
                            ) {
                                Text("Cancel Job", fontSize = 11.sp)
                            }
                        }
                    } else if (latestGeneratedUri != null) {
                        AsyncImage(
                            model = latestGeneratedUri,
                            contentDescription = "Generated Cinematic Still",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )

                        // Top Overlay Tag
                        Surface(
                            color = StudioBackground.copy(alpha = 0.8f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "RENDERED MASTER • $selectedAspectRatio • $selectedResolution",
                                color = CinemaGold,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        // Bottom Action Overlay Strip
                        Surface(
                            color = StudioBackground.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            latestGeneratedUri?.let { uri ->
                                                clipboardManager.setText(AnnotatedString(uri))
                                                Toast.makeText(context, "Asset URI copied to clipboard", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        border = BorderStroke(0.5.dp, StudioCardBorder)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(12.dp), tint = TextSecondary)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Copy", color = TextSecondary, fontSize = 10.sp)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val uri = latestGeneratedUri
                                            if (uri != null) {
                                                viewModel.saveAssetToProjectTimeline(
                                                    assetUri = uri,
                                                    title = "Image Still${targetSceneNumber?.let { " S$it" } ?: ""}",
                                                    mediaType = "IMAGE",
                                                    durationSeconds = 4,
                                                    sceneNumber = targetSceneNumber
                                                )
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        border = BorderStroke(0.5.dp, NeonEmerald)
                                    ) {
                                        Icon(Icons.Default.BookmarkAdded, contentDescription = null, modifier = Modifier.size(12.dp), tint = NeonEmerald)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Save & Timeline", color = NeonEmerald, fontSize = 10.sp)
                                    }
                                }

                                Button(
                                    onClick = {
                                        viewModel.openVideoStudioWithHandoff(
                                            prompt = promptText,
                                            firstFrameUri = latestGeneratedUri,
                                            aspectRatio = selectedAspectRatio,
                                            lightingAndAtmosphere = selectedCamera,
                                            sceneNumber = targetSceneNumber,
                                            shotNumber = targetShotNumber,
                                            sourceLabel = "Engine 11 Image Studio"
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("image_animate_video_btn")
                                ) {
                                    Icon(Icons.Default.MovieCreation, contentDescription = null, modifier = Modifier.size(14.dp), tint = StudioBackground)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Animate in Video Studio", color = StudioBackground, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(44.dp), tint = TextMuted)
                            Text("Ready to Synthesize Cinematic Still", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("Enter prompt below and tap 'Synthesize AI Image'", color = TextMuted, fontSize = 11.sp)
                        }
                    }
                }
            }

            // 3. Prompt Editor
            Surface(
                color = StudioCardBackground,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "CINEMATIC PROMPT",
                        color = CinemaGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    OutlinedTextField(
                        value = promptText,
                        onValueChange = { promptText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CinemaGold,
                            unfocusedBorderColor = StudioCardBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        placeholder = { Text("Describe the scene, lighting, atmosphere, lens...", color = TextMuted) }
                    )

                    Text(
                        text = "NEGATIVE PROMPT (OPTIONAL)",
                        color = TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = negativePrompt,
                        onValueChange = { negativePrompt = it },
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

            // 4. Character DNA Consistency Reference
            Surface(
                color = StudioCardBackground,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Fingerprint, contentDescription = null, tint = RoyalPurple, modifier = Modifier.size(16.dp))
                            Text(
                                text = "ATTACH CHARACTER DNA",
                                color = RoyalPurple,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (selectedChar != null) {
                            TextButton(onClick = { viewModel.selectCharacterForGeneration(null) }) {
                                Text("Clear", color = CrimsonRed, fontSize = 11.sp)
                            }
                        }
                    }

                    if (selectedChar != null) {
                        Surface(
                            color = StudioBackground,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(0.5.dp, RoyalPurple)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (selectedChar?.referenceImageUri != null) {
                                    AsyncImage(
                                        model = selectedChar?.referenceImageUri,
                                        contentDescription = "Character Thumbnail",
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(6.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(RoyalPurple.copy(alpha = 0.3f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Person, contentDescription = null, tint = RoyalPurple)
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(selectedChar?.name ?: "", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${selectedChar?.facialAppearance} • ${selectedChar?.clothing}",
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { showCharacterPicker = true },
                                colors = ButtonDefaults.buttonColors(containerColor = StudioBackground),
                                border = BorderStroke(1.dp, RoyalPurple.copy(alpha = 0.6f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(14.dp), tint = RoyalPurple)
                                Spacer(Modifier.width(6.dp))
                                Text("Select Project Character", color = RoyalPurple, fontSize = 11.sp)
                            }

                            Button(
                                onClick = {
                                    photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = StudioBackground),
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(14.dp), tint = NeonCyan)
                                Spacer(Modifier.width(6.dp))
                                Text("Upload Photo", color = NeonCyan, fontSize = 11.sp)
                            }
                        }
                    }

                    // Disclaimer requirement
                    Text(
                        text = "Notice: Neural facial consistency relies on selected provider model latent checkpoints. Full consistency requires matching seed diffusion.",
                        color = TextMuted,
                        fontSize = 9.sp,
                        lineHeight = 12.sp
                    )
                }
            }

            // 5. Cinematic Aspect Ratio & Quality Chips
            Surface(
                color = StudioCardBackground,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ASPECT RATIO", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("16:9", "9:16", "1:1", "4:3").forEach { ratio ->
                            val isSelected = selectedAspectRatio == ratio
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedAspectRatio = ratio },
                                label = { Text(ratio, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CinemaGold,
                                    selectedLabelColor = StudioBackground,
                                    containerColor = StudioBackground,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }

                    Text("RESOLUTION & QUALITY", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("1K", "2K", "4K UHD").forEach { res ->
                            val isSelected = selectedResolution == res
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedResolution = res },
                                label = { Text(res, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan,
                                    selectedLabelColor = StudioBackground,
                                    containerColor = StudioBackground,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }

            // 6. Visual Style & Camera Presets
            Surface(
                color = StudioCardBackground,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("CINEMATIC VISUAL STYLE", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val styles = listOf(
                            "Hollywood Nolan IMAX 70mm",
                            "Cyberpunk Neo-Noir Kashi",
                            "Bollywood SLB Royal Opus",
                            "South Indian Mass Action",
                            "Film Noir Chiaroscuro",
                            "Golden Hour Anamorphic"
                        )
                        items(styles) { style ->
                            val isSelected = selectedStyle == style
                            Surface(
                                color = if (isSelected) CinemaGold.copy(alpha = 0.2f) else StudioBackground,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, if (isSelected) CinemaGold else StudioCardBorder),
                                modifier = Modifier.clickable { selectedStyle = style }
                            ) {
                                Text(
                                    text = style,
                                    color = if (isSelected) CinemaGold else TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text("LIGHTING & CAMERA FRAMING", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val cameras = listOf(
                            "Low-Angle 24mm Anamorphic, Chiaroscuro 8:1",
                            "35mm Prime Hero Shot, Volumetric Fog",
                            "85mm Portrait Close-Up, Bokeh f/1.4",
                            "High-Angle Wide Panoramic 16mm",
                            "Dutch Tilt Action Dynamic Framing"
                        )
                        items(cameras) { cam ->
                            val isSelected = selectedCamera == cam
                            Surface(
                                color = if (isSelected) NeonEmerald.copy(alpha = 0.2f) else StudioBackground,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, if (isSelected) NeonEmerald else StudioCardBorder),
                                modifier = Modifier.clickable { selectedCamera = cam }
                            ) {
                                Text(
                                    text = cam,
                                    color = if (isSelected) NeonEmerald else TextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 7. Primary Action Button: Synthesize AI Image
            Button(
                onClick = {
                    if (promptText.isBlank()) {
                        Toast.makeText(context, "Please enter a prompt", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val jobId = viewModel.submitImageJob(
                        prompt = promptText,
                        negativePrompt = negativePrompt,
                        character = selectedChar,
                        referenceImageUri = customReferenceUri,
                        aspectRatio = selectedAspectRatio,
                        resolution = selectedResolution,
                        visualStyle = selectedStyle,
                        lightingAndCamera = selectedCamera,
                        sceneId = targetSceneNumber?.let { "scene-$it" },
                        sceneNumber = targetSceneNumber,
                        shotNumber = targetShotNumber
                    )
                    Toast.makeText(context, "Image generation job submitted: $jobId", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("synthesize_image_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                shape = RoundedCornerShape(10.dp),
                enabled = activeImageJob == null
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = StudioBackground)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (activeImageJob != null) "GENERATION IN PROGRESS..." else "SYNTHESIZE AI IMAGE",
                    color = StudioBackground,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            // 8. Recent Project Images Strip
            val recentImages = recentAssets.filter { it.mediaType == "IMAGE" }
            if (recentImages.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "RECENT GENERATED STILLS (${recentImages.size})",
                        color = TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(recentImages) { asset ->
                            Surface(
                                color = StudioCardBackground,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, StudioCardBorder),
                                modifier = Modifier
                                    .size(width = 120.dp, height = 80.dp)
                                    .clickable { latestGeneratedUri = asset.assetUri }
                            ) {
                                AsyncImage(
                                    model = asset.thumbnailUri ?: asset.assetUri,
                                    contentDescription = asset.title,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog for picking a Character from the project Character DNA Registry
    if (showCharacterPicker) {
        AlertDialog(
            onDismissRequest = { showCharacterPicker = false },
            title = {
                Text("Select Project Character DNA", color = CinemaGold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (characters.isEmpty()) {
                        Text("No characters found in project database. Create one in Character DNA Studio first.", color = TextMuted, fontSize = 12.sp)
                    } else {
                        characters.forEach { charDna ->
                            val profile = CharacterDnaProfile(
                                characterId = charDna.characterId,
                                projectId = charDna.projectId,
                                name = charDna.name,
                                ageDescription = charDna.ageDescription,
                                facialAppearance = charDna.facialAppearance,
                                hairstyle = charDna.hairstyle,
                                clothing = charDna.clothing,
                                bodyAppearance = charDna.bodyAppearance,
                                personality = charDna.personality,
                                voiceDescription = charDna.voiceDescription,
                                referenceImageUri = charDna.referenceImageUri
                            )
                            Surface(
                                color = StudioCardBackground,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(0.5.dp, StudioCardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.selectCharacterForGeneration(profile)
                                        showCharacterPicker = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = RoyalPurple)
                                    Column {
                                        Text(profile.name, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text(profile.facialAppearance, color = TextSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCharacterPicker = false }) {
                    Text("Close", color = CinemaGold)
                }
            },
            containerColor = StudioCardBackground
        )
    }
}
