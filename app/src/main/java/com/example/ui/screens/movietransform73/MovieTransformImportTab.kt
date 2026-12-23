package com.example.ui.screens.movietransform73

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.movietransform73.AiPlanUiState
import com.example.movietransform73.MovieTransformationUiState
import com.example.movietransform73.MovieTransformationViewModel
import com.example.ui.components.export17.Media3MoviePreviewPlayer
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MovieTransformImportTab(
    state: MovieTransformationUiState,
    viewModel: MovieTransformationViewModel
) {
    val project = state.activeProject
    val media = project.mediaInfo

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.importMovie(uri)
    }

    val safVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importMovie(uri)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("m73_import_list")
    ) {
        item(key = "m73_import_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "1. Movie Import (Original Preserved)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Zero-permission Photo Picker & SAF. Supports MP4, MOV, MKV, WebM. Original video is stored unmodified inside app-private storage with Room DB v40 metadata sync.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = project.title,
                        onValueChange = { viewModel.updateProjectTitle(it) },
                        label = { Text("Project Title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("m73_project_title_input")
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                videoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("m73_pick_video_btn")
                        ) {
                            Icon(Icons.Default.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Gallery Picker")
                        }
                        OutlinedButton(
                            onClick = { safVideoLauncher.launch(arrayOf("video/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("m73_saf_video_btn")
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("SAF Browse")
                        }
                    }
                    if (media != null) {
                        HorizontalDivider()
                        Text(
                            text = "Imported: ${media.fileName}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MetaChip("Resolution", if (media.width > 0) "${media.width}x${media.height}" else "MP4")
                            MetaChip("Duration", String.format(Locale.US, "%.1fs", media.durationMs / 1000.0))
                            MetaChip("Size", String.format(Locale.US, "%.2f MB", media.fileSizeBytes / (1024.0 * 1024.0)))
                            MetaChip("Video", media.videoCodec)
                            MetaChip("Audio", if (media.hasAudioTrack) media.audioCodec else "None")
                            MetaChip("SHA-256", "${media.sha256.take(12)}…")
                        }
                        Media3MoviePreviewPlayer(
                            mp4PathOrUri = media.originalCopyPath,
                            movieTitle = "Original • ${media.fileName}"
                        )
                    }
                }
            }
        }

        item(key = "m73_rights_card") {
            val rights = project.rightsAttestation
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(
                    1.dp,
                    if (state.safetyResult.isAllowed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "2. Rights, Consent & Safety Attestation",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = rights.rightsholderName,
                        onValueChange = { name ->
                            viewModel.updateRightsAttestation { it.copy(rightsholderName = name) }
                        },
                        label = { Text("Owner / Rightsholder Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("m73_rightsholder_input")
                    )
                    ConsentCheckboxRow(
                        checked = rights.ownsOrLicensedSourceMovie,
                        text = "I own or hold a valid license to edit/transform this source movie.",
                        tag = "m73_rights_owned_cb",
                        onToggle = { v -> viewModel.updateRightsAttestation { it.copy(ownsOrLicensedSourceMovie = v) } }
                    )
                    ConsentCheckboxRow(
                        checked = rights.noDeceptiveImpersonationConfirmed,
                        text = "No deceptive impersonation, fraud, or unauthorized likeness swap.",
                        tag = "m73_rights_impersonation_cb",
                        onToggle = { v -> viewModel.updateRightsAttestation { it.copy(noDeceptiveImpersonationConfirmed = v) } }
                    )
                    ConsentCheckboxRow(
                        checked = rights.noSexualDeepfakeConfirmed,
                        text = "No sexually explicit or non-consensual deepfake content.",
                        tag = "m73_rights_deepfake_cb",
                        onToggle = { v -> viewModel.updateRightsAttestation { it.copy(noSexualDeepfakeConfirmed = v) } }
                    )
                    ConsentCheckboxRow(
                        checked = rights.noMinorIdentityManipulationConfirmed,
                        text = "Zero minor/child identity or voice manipulation (18+ adults only).",
                        tag = "m73_rights_minor_cb",
                        onToggle = { v -> viewModel.updateRightsAttestation { it.copy(noMinorIdentityManipulationConfirmed = v) } }
                    )
                    ConsentCheckboxRow(
                        checked = rights.syntheticMediaLabelEnabled,
                        text = "Keep mandatory 'AI-Modified / Synthetic Media' label enabled.",
                        tag = "m73_rights_label_cb",
                        onToggle = { v -> viewModel.updateRightsAttestation { it.copy(syntheticMediaLabelEnabled = v) } }
                    )
                }
            }
        }

        item(key = "m73_analyze_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "3. Automatic Movie Analysis & Gemini Plan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { viewModel.analyzeImportedMovie() },
                            enabled = media != null,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("m73_analyze_btn")
                        ) {
                            Icon(Icons.Default.Analytics, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Analyze Movie")
                        }
                        OutlinedButton(
                            onClick = { viewModel.generateAiTransformationPlan() },
                            enabled = media != null,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("m73_ai_plan_btn")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("AI Plan")
                        }
                    }
                    OutlinedButton(
                        onClick = { viewModel.extractOriginalAudio() },
                        enabled = media != null && media.hasAudioTrack,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("m74_extract_audio_btn")
                    ) {
                        Text(
                            if (state.extractedAudioPath != null) "Re-Extract Original Audio (.m4a Ready)"
                            else "Extract Original Audio Track (.m4a)"
                        )
                    }
                    if (state.faceReport != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Character Intelligence: ${state.faceReport.totalFacesDetected} face obs • ~${state.faceReport.uniqueTrackEstimate} track(s)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = state.faceReport.note,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    when (val aiState = state.aiPlanState) {
                        AiPlanUiState.Idle -> Unit
                        AiPlanUiState.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Planning via Firebase AI Logic (Gemini)...", style = MaterialTheme.typography.bodySmall)
                        }
                        is AiPlanUiState.Streaming -> Text(
                            text = "Streaming structured JSON (${aiState.partialText.length} chars)...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        is AiPlanUiState.Error -> Text(
                            text = aiState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        is AiPlanUiState.Success -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Plan Ready • ${aiState.plan.modelUsed}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(aiState.plan.projectSummary, style = MaterialTheme.typography.bodySmall)
                                    Text("Continuity: ${aiState.plan.continuityStrategy}", style = MaterialTheme.typography.bodySmall)
                                    Text("GPU Batch: ${aiState.plan.gpuBatchStrategy}", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "Safety Audit: ${aiState.plan.safetyAuditNote}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (project.scenes.isNotEmpty()) {
            item(key = "m73_scenes_header") {
                Text(
                    text = "Detected Scene Timeline (${project.scenes.size} scenes)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items(project.scenes, key = { it.sceneId }) { scene ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(scene.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "%.1fs – %.1fs (%.1fs)",
                                    scene.startMs / 1000.0,
                                    scene.endMs / 1000.0,
                                    scene.durationMs / 1000.0
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${scene.lightingSummary} • ${scene.detectionMethod} • ${(scene.confidenceScore * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MetaChip(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            Text(
                text = label.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
internal fun ConsentCheckboxRow(
    checked: Boolean,
    text: String,
    tag: String,
    onToggle: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onToggle,
            modifier = Modifier.testTag(tag)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f)
        )
    }
}
