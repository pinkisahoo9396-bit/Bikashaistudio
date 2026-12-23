package com.example.ui.screens.movietransform73

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.movietransform73.MovieTransformationUiState
import com.example.movietransform73.MovieTransformationViewModel
import com.example.movietransform73.QaCheckStatus
import com.example.ui.components.export17.Media3MoviePreviewPlayer
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MovieTransformRenderAndVfxTab(
    state: MovieTransformationUiState,
    viewModel: MovieTransformationViewModel,
    onOpenStudioRoute: (String) -> Unit
) {
    val project = state.activeProject
    val vfx = project.vfxConfig
    val render = project.latestRender
    val media = project.mediaInfo

    val previewPath = if (state.previewModifiedMode && render != null) {
        render.outputFilePath
    } else {
        media?.originalCopyPath
    }
    val previewTitle = if (state.previewModifiedMode && render != null) {
        "Modified Render • ${if (render.syntheticMediaLabeled) "AI-Modified" else ""}"
    } else {
        "Original • ${media?.fileName ?: "None"}"
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("m73_render_vfx_list")
    ) {
        item(key = "m73_preview_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Original vs Modified Preview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !state.previewModifiedMode,
                            onClick = { viewModel.setPreviewModifiedMode(false) },
                            label = { Text("Original") },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("m73_preview_orig_chip")
                        )
                        FilterChip(
                            selected = state.previewModifiedMode,
                            onClick = { viewModel.setPreviewModifiedMode(true) },
                            enabled = render != null,
                            label = { Text("Modified MP4") },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("m73_preview_mod_chip")
                        )
                    }
                    Media3MoviePreviewPlayer(
                        mp4PathOrUri = previewPath,
                        movieTitle = previewTitle
                    )
                }
            }
        }

        item(key = "m74_nl_director_card") {
            var nlText by remember { mutableStateOf("") }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Natural Language Director (Gemini)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = nlText,
                        onValueChange = { nlText = it },
                        label = { Text("Describe edits (e.g. Replace hero, keep acting, add Hindi lip-sync)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("m74_nl_prompt_input")
                    )
                    Button(
                        onClick = { viewModel.applyNaturalLanguageInstruction(nlText) },
                        enabled = nlText.isNotBlank() && !state.isParsingCommand,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("m74_nl_apply_btn")
                    ) {
                        Text(if (state.isParsingCommand) "Parsing Direction..." else "Apply Natural Language Edit")
                    }
                    state.lastNaturalLanguageSummary?.let { summary ->
                        Text(summary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        item(key = "m73_vfx_controls") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("VFX, Replacement & Color Grade", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    SwitchRow("Face replacement (Colab T4 GPU)", vfx.enableFaceReplacement) { v ->
                        viewModel.updateVfxConfig { it.copy(enableFaceReplacement = v) }
                    }
                    SwitchRow("Full-body transformation (Colab T4 GPU)", vfx.enableFullBodyReplacement) { v ->
                        viewModel.updateVfxConfig { it.copy(enableFullBodyReplacement = v) }
                    }
                    SwitchRow("Costume & hair restyle (Colab T4 GPU)", vfx.enableCostumeChange) { v ->
                        viewModel.updateVfxConfig { it.copy(enableCostumeChange = v, enableHairStyleChange = v) }
                    }
                    SwitchRow("Background replacement (Colab T4 GPU)", vfx.enableBackgroundReplacement) { v ->
                        viewModel.updateVfxConfig { it.copy(enableBackgroundReplacement = v) }
                    }
                    SwitchRow("Lip-sync alignment (Colab T4 GPU)", vfx.enableLipSyncAlignment) { v ->
                        viewModel.updateVfxConfig { it.copy(enableLipSyncAlignment = v) }
                    }
                    if (vfx.enableBackgroundReplacement) {
                        OutlinedTextField(
                            value = vfx.backgroundPrompt,
                            onValueChange = { p -> viewModel.updateVfxConfig { it.copy(backgroundPrompt = p) } },
                            label = { Text("Background Scene Prompt") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("On-Device Media3 Color & Trim", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    SliderRow(
                        label = String.format(Locale.US, "Exposure: %+.2f", vfx.exposureDelta),
                        value = vfx.exposureDelta,
                        valueRange = -1f..1f
                    ) { v -> viewModel.updateVfxConfig { it.copy(exposureDelta = v) } }
                    SliderRow(
                        label = String.format(Locale.US, "Contrast: %.2fx", vfx.contrastMultiplier),
                        value = vfx.contrastMultiplier,
                        valueRange = 0.6f..1.6f
                    ) { v -> viewModel.updateVfxConfig { it.copy(contrastMultiplier = v) } }
                    SliderRow(
                        label = String.format(Locale.US, "Saturation: %.2fx", vfx.saturationMultiplier),
                        value = vfx.saturationMultiplier,
                        valueRange = 0f..1.8f
                    ) { v -> viewModel.updateVfxConfig { it.copy(saturationMultiplier = v) } }
                    SliderRow(
                        label = String.format(Locale.US, "Warmth: %+.2f", vfx.warmthShift),
                        value = vfx.warmthShift,
                        valueRange = -0.5f..0.5f
                    ) { v -> viewModel.updateVfxConfig { it.copy(warmthShift = v) } }
                }
            }
        }

        item(key = "m73_render_actions") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Final Render & Gallery Export", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Button(
                        onClick = { viewModel.renderModifiedMovie() },
                        enabled = media != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("m73_render_mp4_btn")
                    ) {
                        Icon(Icons.Default.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Render Modified MP4 (Media3)")
                    }
                    OutlinedButton(
                        onClick = { viewModel.exportLatestRenderToGallery() },
                        enabled = render != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("m73_export_gallery_btn")
                    ) {
                        Icon(Icons.Default.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Export to Android Gallery (Movies/BikashAIStudio)")
                    }
                    if (render != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Render Verification Report", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                Text("Mode: ${render.renderMode}", style = MaterialTheme.typography.labelSmall)
                                Text("MP4 Size: ${render.fileSizeBytes / 1024} KB • SHA-256: ${render.sha256.take(16)}…", style = MaterialTheme.typography.labelSmall)
                                Text("Codecs: ${render.videoCodec} / ${render.audioCodec}", style = MaterialTheme.typography.labelSmall)
                                Text("Synthetic Media Label: ${if (render.syntheticMediaLabeled) "ENABLED" else "OFF"}", style = MaterialTheme.typography.labelSmall)
                                if (render.galleryExportUri != null) {
                                    Text("Gallery URI: ${render.galleryExportUri}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                if (render.pendingGpuTasks.isNotEmpty()) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    Text(
                                        "Cloud GPU Tasks (run notebooks/Mission73_MovieTransformation_ZeroCost_T4.ipynb):",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    render.pendingGpuTasks.forEach { task ->
                                        Text("• $task", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "m74_gpu_queue_card") {
            val gpu = state.gpuPlan
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Autonomous GPU Queue & VRAM Manager", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (gpu != null) {
                        Text(
                            "Target: ${gpu.targetTier} • Peak VRAM: ${gpu.peakEstimatedVramGb} GB • Est. T4 Time: ${gpu.totalEstimatedMinutesT4} min • Paid Billing: OFF",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            gpu.recommendedAction,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { viewModel.exportColabGpuBundle() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("m74_export_gpu_bundle_btn")
                    ) {
                        Text("Export Colab/Kaggle Job Bundle (.zip)")
                    }
                    state.exportedGpuBundlePath?.let { path ->
                        Text("Bundle saved: $path", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        if (state.qaItems.isNotEmpty()) {
            item(key = "m74_qa_matrix_card") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val passed = state.qaItems.count { it.status == QaCheckStatus.PASS }
                        Text("14-Point QA Matrix ($passed/14 Verified)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        state.qaItems.forEach { item ->
                            Text(
                                text = "${item.number}. [${item.status.name}] ${item.name} — ${item.evidence}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.status == QaCheckStatus.PASS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item(key = "m73_handoffs") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Connected Studio Modules", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onOpenStudioRoute("CHARACTER_DNA") }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Character DNA") }
                        OutlinedButton(onClick = { onOpenStudioRoute("VOICE_LIPSYNC") }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Voice/Lip-Sync") }
                        OutlinedButton(onClick = { onOpenStudioRoute("VFX_ROOM") }, modifier = Modifier.heightIn(min = 48.dp)) { Text("VFX Room") }
                        OutlinedButton(onClick = { onOpenStudioRoute("AUDIO_ENGINE") }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Audio Studio") }
                        OutlinedButton(onClick = { onOpenStudioRoute("AI_COLOR_GRADE") }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Color Grade") }
                        OutlinedButton(onClick = { onOpenStudioRoute("FILM_EDITOR") }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Film Editor") }
                    }
                }
            }
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Slider(value = value, onValueChange = onValueChange, valueRange = valueRange)
    }
}
