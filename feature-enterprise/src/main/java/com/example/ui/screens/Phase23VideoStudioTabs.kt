package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.VideoAssetVaultEntity
import com.example.ui.components.Phase23Media3VideoPlayer
import com.example.ui.theme.*
import com.example.video23.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun Phase23StudioCreatorTab(
    state: Phase23UiState,
    viewModel: Phase23VideoViewModel
) {
    val adapters = viewModel.providerManager.allAdapters()
    val selectedAdapter = viewModel.providerManager.getAdapter(state.selectedProviderId)
    val selectedModel = viewModel.providerManager.getModel(state.selectedProviderId, state.selectedModelId)

    // Google Play Policy Compliant zero-permission Android Photo Picker
    val startingImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.updateStartingImageUri(uri.toString())
    }
    val sceneImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.updateSceneImageUri(uri.toString())
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("phase23_studio_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // 1. Provider & Model Selector
        item {
            SectionCard(title = "1. Authorized Video Provider & Model") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(adapters, key = { it.providerId }) { adapter ->
                        val selected = adapter.providerId == state.selectedProviderId
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectProvider(adapter.providerId) },
                            label = { Text(adapter.displayName, fontSize = 12.sp) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("phase23_provider_chip_${adapter.providerId}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaGold,
                                selectedLabelColor = ObsidianCore,
                                containerColor = CharcoalElevated,
                                labelColor = TextPrimary
                            )
                        )
                    }
                }
                if (selectedAdapter != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(selectedAdapter.models, key = { it.modelId }) { model ->
                            val selected = model.modelId == state.selectedModelId
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.selectModel(model.modelId) },
                                label = { Text(model.displayName, fontSize = 11.sp) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("phase23_model_chip_${model.modelId}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyberCyan,
                                    selectedLabelColor = ObsidianCore,
                                    containerColor = CharcoalElevated,
                                    labelColor = TextPrimary
                                )
                            )
                        }
                    }
                    selectedModel?.let { m ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${m.officialEndpointSummary} • ${m.capabilitiesNote}",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // 2. Generation Mode Toggle (Text-to-Video / Image-to-Video / Scene-to-Video)
        item {
            SectionCard(title = "2. Generation Mode") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VideoGenerationKind.entries.forEach { kind ->
                        val supported = selectedModel?.supportedKinds?.contains(kind) != false
                        FilterChip(
                            selected = state.generationKind == kind,
                            enabled = supported,
                            onClick = { viewModel.selectGenerationKind(kind) },
                            label = { Text(kind.displayLabel, fontSize = 11.sp, maxLines = 1) },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("phase23_mode_${kind.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaGold,
                                selectedLabelColor = ObsidianCore,
                                containerColor = CharcoalElevated,
                                labelColor = TextPrimary
                            )
                        )
                    }
                }
            }
        }

        // 3. Prompt & Image-to-Video Directives
        item {
            SectionCard(title = "3. Cinematic Prompt & Reference Inputs") {
                OutlinedTextField(
                    value = state.sceneDescription,
                    onValueChange = viewModel::updateSceneDescription,
                    label = { Text("Scene Description (Optional)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase23_scene_description_input"),
                    maxLines = 2
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.detailedPrompt,
                    onValueChange = viewModel::updateDetailedPrompt,
                    label = { Text("Detailed Cinematic Prompt") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase23_prompt_input"),
                    minLines = 3,
                    maxLines = 5
                )
                Spacer(modifier = Modifier.height(6.dp))
                val quickPrompts = listOf(
                    "K-Drama Rain" to "Warm Seoul alleyway in light rain, two original characters under one umbrella, gentle dolly push-in, soft bokeh neon reflections, 24fps.",
                    "Action Thriller" to "High-speed midnight rooftop pursuit through misty skyline, steadycam tracking shot, dramatic rim lighting, rain spray, 24fps.",
                    "Sci-Fi Vista" to "Wide orbital shot approaching a bioluminescent ocean planet at dawn, smooth slow zoom, anamorphic lens flare, realistic atmospheric scatter.",
                    "Vertical Hook" to "Close-up dramatic reaction shot as a letter drops onto a wooden desk, warm lamp light, crisp focus pull, vertical 9:16 composition."
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(quickPrompts, key = { it.first }) { (label, prompt) ->
                        FilterChip(
                            selected = state.detailedPrompt == prompt,
                            onClick = { viewModel.updateDetailedPrompt(prompt) },
                            label = { Text(label, fontSize = 11.sp) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("phase23_preset_${label.lowercase().replace(" ", "_").replace("-", "_")}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaGold,
                                selectedLabelColor = ObsidianCore,
                                containerColor = CharcoalElevated,
                                labelColor = TextPrimary
                            )
                        )
                    }
                }

                if (state.generationKind == VideoGenerationKind.IMAGE_TO_VIDEO) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                startingImagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("phase23_pick_starting_image_button")
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (state.startingImageUri.isNullOrBlank()) "Starting Image" else "Starting Image Set",
                                fontSize = 11.sp
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                sceneImagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("phase23_pick_scene_image_button")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (state.sceneImageUri.isNullOrBlank()) "Scene Reference" else "Scene Ref Set",
                                fontSize = 11.sp
                            )
                        }
                    }
                    if (!state.startingImageUri.isNullOrBlank() || !state.sceneImageUri.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!state.startingImageUri.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = { viewModel.updateStartingImageUri("") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("phase23_clear_starting_image_btn")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear starting image", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Clear Start Img", fontSize = 11.sp)
                                }
                            }
                            if (!state.sceneImageUri.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = { viewModel.updateSceneImageUri("") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("phase23_clear_scene_image_btn")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear scene reference", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Clear Scene Ref", fontSize = 11.sp)
                                }
                            }
                        }
                        if (!state.startingImageUri.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Original starting image preserved: ${state.startingImageUri}",
                                color = NeonEmerald,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.motionPrompt,
                        onValueChange = viewModel::updateMotionPrompt,
                        label = { Text("Motion Prompt") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("phase23_motion_prompt_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.subjectMovement,
                            onValueChange = viewModel::updateSubjectMovement,
                            label = { Text("Subject Movement") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.environmentalMovement,
                            onValueChange = viewModel::updateEnvironmentalMovement,
                            label = { Text("Environment Motion") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.visualStyle,
                        onValueChange = viewModel::updateVisualStyle,
                        label = { Text("Visual Style") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = state.lighting,
                        onValueChange = viewModel::updateLighting,
                        label = { Text("Lighting") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                if (selectedModel?.supportsNegativePrompt == true) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.negativePrompt,
                        onValueChange = viewModel::updateNegativePrompt,
                        label = { Text("Negative Prompt (Supported by ${selectedModel.displayName})") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("phase23_negative_prompt_input"),
                        singleLine = true
                    )
                }
            }
        }

        // 4. Technical Parameters (Aspect Ratio, Duration, Resolution, Motion Intensity)
        item {
            SectionCard(title = "4. Video Output Parameters (Model-Verified Only)") {
                if (selectedModel != null) {
                    Text("Aspect Ratio", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(selectedModel.supportedAspectRatios) { ratio ->
                            FilterChip(
                                selected = state.aspectRatio == ratio,
                                onClick = { viewModel.updateAspectRatio(ratio) },
                                label = { Text(ratio, fontSize = 12.sp) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("phase23_aspect_${ratio.replace(":", "x")}")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Duration", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(selectedModel.supportedDurationsSeconds) { secs ->
                            FilterChip(
                                selected = state.durationSeconds == secs,
                                onClick = { viewModel.updateDuration(secs) },
                                label = { Text("${secs}s", fontSize = 12.sp) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("phase23_duration_${secs}s")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Resolution (No Unverified 4K Claims)", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(selectedModel.supportedResolutions) { res ->
                            FilterChip(
                                selected = state.resolution == res,
                                onClick = { viewModel.updateResolution(res) },
                                label = { Text(res, fontSize = 12.sp) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("phase23_res_${res.lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Motion Intensity", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MotionIntensity.entries) { intensity ->
                            FilterChip(
                                selected = state.motionIntensity == intensity,
                                onClick = { viewModel.updateMotionIntensity(intensity) },
                                label = { Text(intensity.displayLabel, fontSize = 11.sp) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("phase23_motion_${intensity.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // 5. Full 18-Control Cinematic Camera System (Task 6)
        item {
            SectionCard(title = "5. Cinematic Camera System (18 Controls)") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CinematicCameraControl.entries, key = { it.name }) { control ->
                        val supported = selectedModel?.let { control.isSupportedBy(it) } ?: true
                        val selected = control in state.selectedCameraControls
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.toggleCameraControl(control) },
                            label = {
                                Text(
                                    text = if (supported) control.displayName else "${control.displayName} (N/A)",
                                    fontSize = 11.sp
                                )
                            },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("phase23_camera_${control.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyberCyan,
                                selectedLabelColor = ObsidianCore,
                                containerColor = if (supported) CharcoalElevated else ObsidianCore,
                                labelColor = if (supported) TextPrimary else TextMuted
                            )
                        )
                    }
                }
            }
        }

        // 6. Character DNA Consistency Manager (Task 5)
        item {
            SectionCard(title = "6. Character DNA Reference Manager (${state.selectedCharacterIds.size} selected)") {
                Text(
                    text = viewModel.providerManager.getCharacterConsistencyDisclosure(state.selectedProviderId),
                    color = NeonAmber,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (state.availableCharacters.isEmpty()) {
                    Text(
                        text = "No Character DNA profiles found for project '${state.projectId}'. Create characters in Character DNA Hub to attach approved references.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.availableCharacters, key = { it.characterId }) { ref ->
                            val selected = ref.characterId in state.selectedCharacterIds
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.toggleCharacterSelection(ref.characterId) },
                                label = {
                                    Text(
                                        text = "${ref.characterName}${if (ref.isApproved) " ✓" else ""}",
                                        fontSize = 12.sp
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("phase23_char_chip_${ref.characterId}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonEmerald,
                                    selectedLabelColor = ObsidianCore,
                                    containerColor = CharcoalElevated,
                                    labelColor = TextPrimary
                                )
                            )
                        }
                    }
                }
            }
        }

        // Validation Errors + Primary Generate Action
        item {
            if (state.validationErrors.isNotEmpty()) {
                Surface(
                    color = CrimsonRed.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CrimsonRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase23_validation_errors_box")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        state.validationErrors.forEach { err ->
                            Text("• $err", color = TextPrimary, fontSize = 12.sp)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Button(
                onClick = viewModel::requestGenerateVideo,
                enabled = !state.isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = ObsidianCore),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("phase23_generate_video_button")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (state.isSubmitting) "Submitting..." else "Review Cost & Generate Video",
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
fun Phase23ScenePipelineTab(
    state: Phase23UiState,
    viewModel: Phase23VideoViewModel,
    onOpenTimeline: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            SectionCard(title = "Scene-to-Video Production Pipeline") {
                Text(
                    text = "Approved Story -> Screenplay -> Storyboard -> Scene Prompt -> Character Refs -> Real Video Generation -> Review -> Film Timeline",
                    color = CyberCyan,
                    fontSize = 11.sp
                )
            }
        }
        if (state.scenePipeline.isEmpty()) {
            item {
                SectionCard(title = "No Screenplay Scenes Found") {
                    Text(
                        text = "Create scenes in Story & Screenplay Studio for project '${state.projectId}' to populate the Scene-to-Video pipeline.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            items(state.scenePipeline, key = { it.sceneId }) { item ->
                SectionCard(title = item.heading) {
                    Text(
                        text = item.sceneDescription.ifBlank { "No scene action description yet." },
                        color = TextPrimary,
                        fontSize = 12.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Storyboard shots: ${item.storyboardShotsCount} • Characters: ${item.mappedCharacters.size} • Clips: ${item.clipsCount} • Latest Job: ${item.latestJobStatus?.displayLabel ?: "None"}",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    if (item.approvedClipId != null) {
                        Text(
                            text = "Approved Clip Locked (${item.approvedClipId})${if (item.isAddedToTimeline) " • On Timeline" else ""}",
                            color = NeonEmerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.loadSceneIntoStudio(item) },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = ObsidianCore),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("phase23_load_scene_${item.sceneNumber}")
                        ) {
                            Text("Generate Scene Clip", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        if (item.isAddedToTimeline) {
                            OutlinedButton(
                                onClick = onOpenTimeline,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Timeline", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Phase23JobQueueTab(
    state: Phase23UiState,
    viewModel: Phase23VideoViewModel
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Persistent Video Job Queue (${state.jobs.size})",
                    color = CinemaGold,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(
                    onClick = viewModel::resumePendingJobs,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("phase23_resume_pending_jobs_button")
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Resume Pending", fontSize = 12.sp)
                }
            }
        }
        if (state.jobs.isEmpty()) {
            item {
                SectionCard(title = "No Video Jobs Yet") {
                    Text(
                        text = "Submitted Text-to-Video, Image-to-Video, and Scene-to-Video jobs persist here across app restarts with honest provider statuses.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            items(state.jobs, key = { it.jobId }) { job ->
                val status = runCatching { VideoJobStatus.valueOf(job.status) }.getOrDefault(VideoJobStatus.UNKNOWN)
                SectionCard(title = "${job.providerId} / ${job.modelId} • ${status.displayLabel}") {
                    Text(
                        text = "Local ID: ${job.jobId} • Provider Job ID: ${job.providerJobId ?: "Not assigned"}",
                        color = CyberCyan,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "Mode: ${job.generationKind} • ${job.durationSeconds}s • ${job.resolution} • ${job.aspectRatio} • Retries: ${job.retryCount}",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    if (job.queuePosition != null || job.progressPercent != null) {
                        val metrics = buildList {
                            job.queuePosition?.let { add("Queue #$it") }
                            job.progressPercent?.let { add("Provider Progress: $it%") }
                        }.joinToString(" • ")
                        Text(text = metrics, color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    } else {
                        Text(
                            text = "Progress/Queue Position: Not reported by provider",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                    Text(text = job.statusMessage, color = TextPrimary, fontSize = 12.sp)
                    if (!job.errorMessage.isNullOrBlank()) {
                        Text(text = "Error: ${job.errorMessage}", color = CrimsonRed, fontSize = 11.sp)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (status.isActive) {
                            OutlinedButton(
                                onClick = { viewModel.pollJob(job.jobId) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("phase23_poll_job_${job.jobId}")
                            ) {
                                Text("Poll Status", fontSize = 11.sp)
                            }
                            OutlinedButton(
                                onClick = { viewModel.cancelJob(job.jobId) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("phase23_cancel_job_${job.jobId}")
                            ) {
                                Text("Cancel", fontSize = 11.sp, color = CrimsonRed)
                            }
                        } else if (status == VideoJobStatus.FAILED || status == VideoJobStatus.CANCELLED) {
                            Button(
                                onClick = { viewModel.retryJob(job.jobId) },
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = ObsidianCore),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("phase23_retry_job_${job.jobId}")
                            ) {
                                Text("Retry Job", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Phase23AssetVaultTab(
    state: Phase23UiState,
    viewModel: Phase23VideoViewModel,
    enableNativePlayerInTests: Boolean,
    onOpenTimeline: () -> Unit,
    onRequestRename: (VideoAssetVaultEntity) -> Unit,
    onRequestDelete: (VideoAssetVaultEntity) -> Unit
) {
    val selectedAsset = state.assets.firstOrNull { it.assetId == state.selectedPreviewAssetId }
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            SectionCard(title = "Real Media3 Video Preview") {
                Phase23Media3VideoPlayer(
                    filePath = selectedAsset?.filePath,
                    title = selectedAsset?.title ?: "No Clip Selected",
                    enableNativePlayerInTests = enableNativePlayerInTests
                )
                if (selectedAsset != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${selectedAsset.title} (v${selectedAsset.versionNumber})",
                        color = CinemaGold,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${selectedAsset.providerId} / ${selectedAsset.modelId} • ${selectedAsset.durationSeconds}s • ${selectedAsset.resolution} • ${selectedAsset.aspectRatio} • ${selectedAsset.fileSizeBytes} bytes",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "Generated: ${dateFmt.format(Date(selectedAsset.createdAt))} • Status: ${selectedAsset.approvalStatus}${selectedAsset.sceneNumber?.let { " • Scene $it" } ?: ""}",
                        color = CyberCyan,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            Button(
                                onClick = { viewModel.approveClip(selectedAsset.assetId) },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = ObsidianCore),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("phase23_approve_clip_button")
                            ) {
                                Text("Approve", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = { viewModel.rejectClip(selectedAsset.assetId) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Reject", fontSize = 11.sp, color = NeonAmber)
                            }
                        }
                        item {
                            Button(
                                onClick = { viewModel.addClipToTimeline(selectedAsset.assetId) },
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = ObsidianCore),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("phase23_add_to_timeline_button")
                            ) {
                                Text(
                                    if (selectedAsset.isAddedToTimeline) "On Timeline ✓" else "Add to Timeline",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = { viewModel.exportClipToGallery(selectedAsset) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Download MP4", fontSize = 11.sp)
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = { onRequestRename(selectedAsset) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Rename", fontSize = 11.sp)
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = { viewModel.prepareRegenerateFromAsset(selectedAsset) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Regenerate", fontSize = 11.sp)
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = { onRequestDelete(selectedAsset) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("phase23_delete_clip_button")
                            ) {
                                Text("Delete", fontSize = 11.sp, color = CrimsonRed)
                            }
                        }
                    }
                    if (selectedAsset.isAddedToTimeline) {
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(
                            onClick = onOpenTimeline,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Open Film Timeline Editor →", color = CyberCyan, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        if (state.versionHistoryForSelectedAsset.size > 1) {
            item {
                SectionCard(title = "Scene Version History (${state.versionHistoryForSelectedAsset.size})") {
                    state.versionHistoryForSelectedAsset.forEach { ver ->
                        Text(
                            text = "v${ver.versionNumber}: ${ver.title} • ${ver.approvalStatus} (${ver.providerId})",
                            color = if (ver.assetId == selectedAsset?.assetId) CinemaGold else TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        if (state.assets.isEmpty()) {
            item {
                SectionCard(title = "Video Asset Vault (Empty)") {
                    Text(
                        text = "No verified MP4 clips stored yet. Only genuine downloaded MP4 clips from real providers are saved here.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            items(state.assets, key = { it.assetId }) { asset ->
                val isSelected = asset.assetId == state.selectedPreviewAssetId
                Surface(
                    onClick = { viewModel.selectPreviewAsset(asset.assetId) },
                    color = if (isSelected) CharcoalElevated else ObsidianBlack,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (isSelected) CinemaGold else CharcoalBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase23_asset_card_${asset.assetId}")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(asset.title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "v${asset.versionNumber} • ${asset.providerId} • ${asset.resolution} • ${asset.durationSeconds}s • ${asset.approvalStatus}",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Phase23BackendSecurityTab(
    state: Phase23UiState,
    viewModel: Phase23VideoViewModel
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("phase23_security_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            SectionCard(title = "Zero-Secrets-in-APK Security Boundary") {
                Text(
                    text = "Third-party video provider API keys (Google Veo, Seedance, Runway, Luma) are NEVER hardcoded, bundled in APK, or persisted on the client. All calls route through your authenticated HTTPS backend proxy.",
                    color = NeonEmerald,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = state.backendUrlDraft,
                    onValueChange = viewModel::updateBackendUrlDraft,
                    label = { Text("Trusted HTTPS Backend Proxy URL") },
                    placeholder = { Text("https://video-proxy.yourstudio.domain") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase23_backend_url_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Require Firebase Auth ID Token", color = TextPrimary, fontSize = 12.sp)
                    Switch(
                        checked = state.backendConfig.requireFirebaseAuth,
                        onCheckedChange = viewModel::toggleRequireFirebaseAuth,
                        modifier = Modifier.testTag("phase23_require_auth_switch")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Attach Firebase App Check Token", color = TextPrimary, fontSize = 12.sp)
                    Switch(
                        checked = state.backendConfig.requireAppCheck,
                        onCheckedChange = viewModel::toggleRequireAppCheck,
                        modifier = Modifier.testTag("phase23_require_appcheck_switch")
                    )
                }
                Text(
                    text = "Client Rate Limit Guard: ${state.backendConfig.maxRequestsPerMinute} requests/minute • SSRF / HTTP / Loopback blocked.",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = viewModel::saveBackendUrlDraft,
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = ObsidianCore),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("phase23_save_backend_url_button")
                ) {
                    Text("Save & Probe Video Providers", fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            SectionCard(title = "Live Video Provider Availability") {
                if (state.isCheckingProviders) {
                    LinearProgressIndicator(
                        color = CinemaGold,
                        trackColor = CharcoalElevated,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                state.providerStatuses.forEach { report ->
                    val badgeColor = when (report.status) {
                        VideoProviderStatus.READY -> NeonEmerald
                        VideoProviderStatus.API_NOT_CONFIGURED -> NeonAmber
                        VideoProviderStatus.AUTHENTICATION_REQUIRED -> CyberCyan
                        VideoProviderStatus.QUOTA_EXCEEDED, VideoProviderStatus.FAILED -> CrimsonRed
                        else -> TextSecondary
                    }
                    Surface(
                        color = CharcoalElevated,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .testTag("phase23_status_row_${report.providerId}")
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(report.providerName, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(report.status.displayLabel, color = badgeColor, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            }
                            Text(report.officialEndpointSummary, color = CyberCyan, fontSize = 10.sp)
                            Text(report.detailMessage, color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = ObsidianBlack,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CharcoalBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Text(
                text = title,
                color = CinemaGold,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}
