package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.Phase25DirectorSuggestionEntity
import com.example.data.local.Phase25StepStateEntity
import com.example.orchestrator25.LeadCharacterBrief
import com.example.orchestrator25.MovieProductionLanguage
import com.example.orchestrator25.OrchestratorStepStatus
import com.example.orchestrator25.Phase25OrchestratorViewModel
import com.example.orchestrator25.Phase25UiState
import com.example.orchestrator25.ProductionCapabilityDomain
import com.example.orchestrator25.Tier1ThirtySecondTestReport
import com.example.ui.components.export17.Media3MoviePreviewPlayer
import com.example.ui.theme.AdyaElectricRed
import com.example.ui.theme.AdyaQuantumPurple
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianCore
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import androidx.compose.material.icons.automirrored.filled.OpenInNew

private val MovieGenres = listOf(
    "Action Thriller", "Sci-Fi Epic", "Mythological Drama", "Emotional Family", "Crime Noir", "Historical"
)
private val VisualStyles = listOf(
    "Cinematic 35mm Anamorphic", "IMAX Epic Realism", "Neo-Noir Cyberpunk", "Golden Hour Realism", "3D Stylized Cinema"
)
private val QualityPresets = listOf(
    "1080p Full HD (24fps)", "4K UHD Master (24fps)", "1080p Smooth (30fps)", "720p Draft Preview (24fps)"
)
private val DurationOptions = listOf(5, 10, 15, 30, 60, 90, 120)

/**
 * Tab 0: One-Click Movie Production Control Center (Create New Movie).
 */
@Composable
internal fun Phase25ControlCenterTab(
    uiState: Phase25UiState,
    viewModel: Phase25OrchestratorViewModel,
    onStartAndInspectWorkflow: () -> Unit,
    onOpenWorkflowTab: () -> Unit,
    onOpenCharacterStudio: () -> Unit,
    onOpenVideoStudio: () -> Unit,
    onOpenAudioStudio: () -> Unit,
    onOpenFilmEditor: () -> Unit
) {
    var activePhotoRole by remember { mutableStateOf("HERO") }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.attachCharacterReferenceUri(activePhotoRole, uri.toString())
        }
    }

    val galleryFallbackPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importApprovedGalleryImages(uris)
        }
    }

    val localContext = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("phase25_control_center_tab"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Phase25SectionCard(
                title = "Tier 1 — Free On-Device One-Click Cinema",
                subtitle = "Zero-cost movie production using Gemini free quota, Gemini TTS + Android TTS fallback, local DSP WAV mixing, Ken Burns / Media3 H.264 MP4 & Gallery export."
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = uiState.freeOnDeviceMode,
                        onClick = { viewModel.toggleFreeOnDeviceMode(!uiState.freeOnDeviceMode) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("phase25_free_on_device_mode_chip"),
                        label = {
                            Text(
                                if (uiState.freeOnDeviceMode) "Free On-Device Mode: ON ($0.00)"
                                else "Enable Tier 1 Free On-Device Mode ($0.00)"
                            )
                        },
                        colors = phase25ChipColors()
                    )
                }

                Button(
                    onClick = { viewModel.runOneClick30SecondTestMovie() },
                    enabled = !uiState.isBusy && !uiState.isRunning30sTestMovie,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("phase25_one_click_30s_test_movie_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonEmerald,
                        contentColor = ObsidianCore
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Create Real 30-Second Test Movie",
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.isRunning30sTestMovie) {
                            "PRODUCING 30-SECOND TEST MOVIE..."
                        } else {
                            "CREATE REAL 30-SECOND TEST MOVIE"
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                    )
                }

                OutlinedButton(
                    onClick = {
                        galleryFallbackPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !uiState.isBusy && !uiState.isRunning30sTestMovie,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("phase25_select_gallery_images_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CyberCyan)
                ) {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = "Select Approved Gallery Images for Tier 1 Fallback",
                        tint = CyberCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.approvedGalleryImagesCount > 0) {
                            "Select Approved Gallery Images (Fallback) • ${uiState.approvedGalleryImagesCount} Ready"
                        } else {
                            "Select Approved Gallery Images (Fallback)"
                        },
                        color = CyberCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (!uiState.galleryImportStatusMessage.isNullOrBlank()) {
                    Text(
                        text = uiState.galleryImportStatusMessage,
                        color = NeonEmerald,
                        fontSize = 11.sp
                    )
                }

                val deviceCaps = uiState.deviceCapabilities
                if (deviceCaps != null || uiState.deviceCapabilitiesSummary.isNotBlank()) {
                    Surface(
                        color = CharcoalElevated,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CharcoalBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("phase25_device_capabilities_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Real-Device Encoder, Storage & Firebase Diagnostics",
                                color = CyberCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (deviceCaps != null) {
                                DiagnosticLine("Device Model", deviceCaps.deviceModel)
                                DiagnosticLine("Android OS", deviceCaps.androidOsVersion)
                                DiagnosticLine(
                                    "H.264 Hardware Encoder",
                                    deviceCaps.h264HardwareEncoderName ?: "Unavailable"
                                )
                                DiagnosticLine(
                                    "H.264 Software Encoder",
                                    deviceCaps.h264SoftwareEncoderName ?: "Unavailable"
                                )
                                DiagnosticLine(
                                    "AAC Audio Encoder",
                                    deviceCaps.aacEncoderName ?: "Unavailable"
                                )
                                DiagnosticLine(
                                    "Firebase Connection",
                                    if (deviceCaps.firebaseAppInitialized) {
                                        "Connected (${deviceCaps.firebaseProjectId ?: "default"})"
                                    } else {
                                        "Not Initialized"
                                    }
                                )
                                DiagnosticLine(
                                    "Firebase App Check",
                                    if (deviceCaps.appCheckProviderInstalled) {
                                        "Installed (${deviceCaps.appCheckMode})"
                                    } else {
                                        "Pending (${deviceCaps.appCheckError ?: deviceCaps.appCheckMode})"
                                    }
                                )
                                DiagnosticLine("Image Provider", deviceCaps.imageProviderStatus)
                                DiagnosticLine("Available Storage", deviceCaps.availableStorageLabel)
                            } else {
                                Text(
                                    text = uiState.deviceCapabilitiesSummary,
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                val testReport = uiState.thirtySecondTestReport
                if (testReport != null) {
                    Tier1TestMovieVerificationPanel(
                        report = testReport,
                        onOpenInGallery = { uriString ->
                            runCatching {
                                val resolvedUri = if (uriString.startsWith("content://", ignoreCase = true)) {
                                    Uri.parse(uriString)
                                } else {
                                    val file = com.example.orchestrator25.RealDeviceMp4Verifier.resolveLocalFile(uriString)
                                    androidx.core.content.FileProvider.getUriForFile(
                                        localContext,
                                        "${localContext.packageName}.fileprovider",
                                        file
                                    )
                                }
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(resolvedUri, "video/mp4")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                localContext.startActivity(intent)
                            }
                        }
                    )
                }
            }
        }

        item {
            Phase25SectionCard(
                title = "Create New Movie Production",
                subtitle = "Configure story, language, cast DNA, style & cinematic quality to launch the 20-step master pipeline."
            ) {
                OutlinedTextField(
                    value = uiState.movieTitle,
                    onValueChange = viewModel::updateMovieTitle,
                    label = { Text("Movie Title *") },
                    placeholder = { Text("e.g. Agnipath: Shadows of Bhubaneswar") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase25_movie_title_input"),
                    colors = phase25TextFieldColors()
                )

                Text("Language (Hindi • English • Odia)", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MovieProductionLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = uiState.language == lang,
                            onClick = { viewModel.updateLanguage(lang) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("phase25_lang_${lang.name.lowercase(Locale.ROOT)}"),
                            label = { Text(lang.displayName) },
                            colors = phase25ChipColors()
                        )
                    }
                }

                Text("Genre", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MovieGenres.forEach { genre ->
                        FilterChip(
                            selected = uiState.genre == genre,
                            onClick = { viewModel.updateGenre(genre) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            label = { Text(genre) },
                            colors = phase25ChipColors()
                        )
                    }
                }

                Text("Target Duration (Minutes)", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DurationOptions.forEach { mins ->
                        FilterChip(
                            selected = uiState.targetDurationMinutes == mins,
                            onClick = { viewModel.updateTargetDuration(mins) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            label = { Text("${mins}m") },
                            colors = phase25ChipColors()
                        )
                    }
                }

                OutlinedTextField(
                    value = uiState.storyConcept,
                    onValueChange = viewModel::updateStoryConcept,
                    label = { Text("Story Concept / Logline *") },
                    placeholder = { Text("Describe the central conflict, emotional arc, and setting...") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase25_story_concept_input"),
                    colors = phase25TextFieldColors()
                )
            }
        }

        item {
            Phase25SectionCard(
                title = "Lead Cast DNA & Character Reference Images",
                subtitle = "Hero, Heroine & Villain profiles sync into Character DNA Studio & Consistency Hub. Zero-permission Photo Picker."
            ) {
                LeadCharacterEditorBlock(
                    roleLabel = "Hero Profile",
                    roleKey = "HERO",
                    brief = uiState.hero,
                    onUpdate = viewModel::updateHero,
                    onPickReferenceImage = {
                        activePhotoRole = "HERO"
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
                LeadCharacterEditorBlock(
                    roleLabel = "Heroine Profile",
                    roleKey = "HEROINE",
                    brief = uiState.heroine,
                    onUpdate = viewModel::updateHeroine,
                    onPickReferenceImage = {
                        activePhotoRole = "HEROINE"
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
                LeadCharacterEditorBlock(
                    roleLabel = "Villain Profile",
                    roleKey = "VILLAIN",
                    brief = uiState.villain,
                    onUpdate = viewModel::updateVillain,
                    onPickReferenceImage = {
                        activePhotoRole = "VILLAIN"
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
                Surface(
                    color = CharcoalElevated,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "Consistency Transparency: Reference portraits, costume locks & scene mappings are persisted locally. Perfect face identity lock is never claimed unless verified by an active image/video generation provider.",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }

        item {
            Phase25SectionCard(
                title = "Visual Style & Cinematic Quality Settings",
                subtitle = "Controls camera aesthetic, target render profile, and provider cost disclosure."
            ) {
                Text("Visual Style", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VisualStyles.forEach { style ->
                        FilterChip(
                            selected = uiState.visualStyle == style,
                            onClick = { viewModel.updateVisualStyle(style) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            label = { Text(style) },
                            colors = phase25ChipColors()
                        )
                    }
                }

                Text("Cinematic Quality", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QualityPresets.forEach { quality ->
                        FilterChip(
                            selected = uiState.cinematicQuality == quality,
                            onClick = { viewModel.updateCinematicQuality(quality) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            label = { Text(quality) },
                            colors = phase25ChipColors()
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase25_cost_estimate_card"),
                    color = CharcoalElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Estimated Production Cost (Verified Pricing Only)",
                            color = NeonGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = uiState.verifiedEstimateUsd?.let {
                                String.format(Locale.US, "$%.2f USD (verified provider quote)", it)
                            } ?: "Not Available — API NOT CONFIGURED",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = uiState.verifiedEstimateNote,
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                Button(
                    onClick = onStartAndInspectWorkflow,
                    enabled = !uiState.isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("phase25_start_movie_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonGold,
                        contentColor = ObsidianCore
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayCircleFilled,
                        contentDescription = "Start full movie production",
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.isBusy) "ORCHESTRATING PIPELINE..." else "START MOVIE PRODUCTION",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                }

                if (uiState.activeJob != null) {
                    OutlinedButton(
                        onClick = onOpenWorkflowTab,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("phase25_view_workflow_button"),
                        border = BorderStroke(1.dp, CyberCyan)
                    ) {
                        Text(
                            text = "Inspect 20-Step Production Workflow (${uiState.completedStepsCount}/20)",
                            color = CyberCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item {
            Phase25SectionCard(
                title = "Integrated Cinema Studio Engines",
                subtitle = "Jump directly to Character DNA, Video Studio, Phase 24 Audio Studio, or Phase 19 Film Editor."
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenCharacterStudio,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, CharcoalBorder)
                    ) {
                        Text("Character DNA", color = TextPrimary, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onOpenVideoStudio,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, CharcoalBorder)
                    ) {
                        Text("Video Studio", color = TextPrimary, fontSize = 12.sp)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenAudioStudio,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, CharcoalBorder)
                    ) {
                        Text("Audio Studio", color = TextPrimary, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onOpenFilmEditor,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, CharcoalBorder)
                    ) {
                        Text("Film Editor", color = TextPrimary, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun Tier1TestMovieVerificationPanel(
    report: Tier1ThirtySecondTestReport,
    onOpenInGallery: (String) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("phase25_tier1_verification_panel"),
        color = CharcoalElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            1.dp,
            if (report.mp4ExistsAndVerified) NeonEmerald.copy(alpha = 0.65f) else NeonAmber.copy(alpha = 0.65f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "30s Test Film Verification (${report.passedChecksCount}/${report.totalChecksCount}) — ${report.movieTitle}",
                color = if (report.mp4ExistsAndVerified) NeonEmerald else NeonGold,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )

            report.deviceCapabilities?.let { caps ->
                Text(
                    text = "Device Codecs & Firebase: ${caps.summaryLine()}",
                    color = CyberCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Tier1CheckRow("1. Story & Screenplay", report.storyGenerated && report.screenplayGenerated, report.storyDetail)
            Tier1CheckRow("2. Storyboard Plan", report.storyboardGenerated, report.storyboardDetail)
            Tier1CheckRow("3. Images (${report.imageSourceLabel})", report.imagesReady, report.imagesDetail)
            Tier1CheckRow("4. Speech Audio (${report.voiceProviderUsed})", report.voiceAudioCreated, report.voiceDetail)
            Tier1CheckRow("5. Music, SFX & Master DSP WAV", report.musicAndSfxVerified, report.musicSfxDetail)
            Tier1CheckRow("6. Video Render (${report.videoRenderMode})", report.videoRenderCompleted, report.renderDetail)
            val mp4Summary = when {
                !report.mp4ExistsAndVerified -> "Not created (no dummy MP4 fabricated)"
                report.mp4Verification != null -> report.mp4Verification.inspectionDetail
                else -> "${report.mp4FilePath} (${report.mp4FileSizeBytes} bytes)"
            }
            Tier1CheckRow(
                "7. Verified H.264/AAC MP4 & A/V Sync",
                report.mp4ExistsAndVerified && (report.mp4Verification?.containerValid != false),
                mp4Summary
            )
            Tier1CheckRow("8. Android Gallery Export", report.galleryExported, report.galleryDetail)

            if (report.blockers.isNotEmpty()) {
                Surface(
                    color = AdyaElectricRed.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, AdyaElectricRed.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Exact Blockers Detected",
                            color = AdyaElectricRed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        report.blockers.forEach { blocker ->
                            Text(
                                text = "• $blocker",
                                color = TextPrimary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            if (report.mp4ExistsAndVerified && !report.mp4FilePath.isNullOrBlank()) {
                Media3MoviePreviewPlayer(
                    mp4PathOrUri = report.mp4FilePath,
                    movieTitle = report.movieTitle
                )
            }

            val galleryUri = report.galleryContentUri
            if (report.galleryExported && !galleryUri.isNullOrBlank()) {
                OutlinedButton(
                    onClick = { onOpenInGallery(galleryUri) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("phase25_open_in_gallery_button"),
                    border = BorderStroke(1.dp, CyberCyan)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Open rendered MP4 in Android Gallery",
                        tint = CyberCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "OPEN MP4 IN ANDROID GALLERY",
                        color = CyberCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun DiagnosticLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "$label:",
            color = TextMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(end = 6.dp)
        )
        Text(
            text = value,
            color = TextPrimary,
            fontSize = 10.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun Tier1CheckRow(label: String, passed: Boolean, detail: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (passed) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
            contentDescription = if (passed) "$label passed" else "$label blocked",
            tint = if (passed) NeonEmerald else NeonAmber,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = detail,
                color = TextSecondary,
                fontSize = 11.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LeadCharacterEditorBlock(
    roleLabel: String,
    roleKey: String,
    brief: LeadCharacterBrief,
    onUpdate: ((LeadCharacterBrief) -> LeadCharacterBrief) -> Unit,
    onPickReferenceImage: () -> Unit
) {
    Surface(
        color = CharcoalElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, CharcoalBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = roleLabel,
                    color = CinemaGold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(
                    onClick = onPickReferenceImage,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("phase25_pick_ref_${roleKey.lowercase(Locale.ROOT)}"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    border = BorderStroke(1.dp, CyberCyan)
                ) {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = "Pick $roleLabel reference image",
                        modifier = Modifier.size(16.dp),
                        tint = CyberCyan
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (brief.referenceImageUri.isNullOrBlank()) "Ref Photo" else "Photo Linked",
                        color = CyberCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            OutlinedTextField(
                value = brief.name,
                onValueChange = { v -> onUpdate { it.copy(name = v) } },
                label = { Text("$roleLabel Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("phase25_${roleKey.lowercase(Locale.ROOT)}_name_input"),
                colors = phase25TextFieldColors()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = brief.appearance,
                    onValueChange = { v -> onUpdate { it.copy(appearance = v) } },
                    label = { Text("Appearance") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = phase25TextFieldColors()
                )
                OutlinedTextField(
                    value = brief.costume,
                    onValueChange = { v -> onUpdate { it.copy(costume = v) } },
                    label = { Text("Costume Lock") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = phase25TextFieldColors()
                )
            }
        }
    }
}

/**
 * Tab 1: Master 20-Step Production Workflow Timeline.
 */
@Composable
internal fun Phase25MasterWorkflowTab(
    uiState: Phase25UiState,
    onApproveCheckpoint: (Int) -> Unit,
    onRetryStep: (Int) -> Unit,
    onRequestCostApproval: (Int) -> Unit,
    onOpenControlTab: () -> Unit
) {
    if (uiState.steps.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .testTag("phase25_workflow_empty"),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.MovieFilter,
                contentDescription = null,
                tint = NeonGold,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "No Active 20-Step Production Yet",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Create a movie project in Control Center and tap START MOVIE PRODUCTION to track all 20 engines.",
                color = TextSecondary,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onOpenControlTab,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = ObsidianCore)
            ) {
                Text("Go to Control Center", fontWeight = FontWeight.Bold)
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("phase25_workflow_list"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(uiState.steps, key = { it.stepRecordId }) { step ->
            Phase25StepCard(
                step = step,
                onApproveCheckpoint = { onApproveCheckpoint(step.stepNumber) },
                onRetryStep = { onRetryStep(step.stepNumber) },
                onRequestCostApproval = { onRequestCostApproval(step.stepNumber) }
            )
        }
    }
}

@Composable
private fun Phase25StepCard(
    step: Phase25StepStateEntity,
    onApproveCheckpoint: () -> Unit,
    onRetryStep: () -> Unit,
    onRequestCostApproval: () -> Unit
) {
    val status = OrchestratorStepStatus.fromStored(step.status)
    val isPaidCapability = step.capabilityDomain in setOf(
        ProductionCapabilityDomain.IMAGE_GENERATION.name,
        ProductionCapabilityDomain.VIDEO_GENERATION.name,
        ProductionCapabilityDomain.VOICE_SYNTHESIS.name,
        ProductionCapabilityDomain.LIP_SYNC.name,
        ProductionCapabilityDomain.MUSIC_COMPOSITION.name,
        ProductionCapabilityDomain.SOUND_DESIGN.name,
        ProductionCapabilityDomain.VFX_PROCESSING.name
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("phase25_step_card_${step.stepNumber}"),
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, statusAccentColor(status).copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "STEP ${step.stepNumber.toString().padStart(2, '0')} • ${step.title}",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                Phase25StatusBadge(
                    status = status,
                    modifier = Modifier.testTag("phase25_step_status_${step.stepNumber}")
                )
            }

            Text(
                text = "Engine #${step.engineNumber} • Provider: ${step.providerId} • Deps: ${step.dependenciesCsv.ifBlank { "None" }}",
                color = TextMuted,
                fontSize = 11.sp
            )

            LinearProgressIndicator(
                progress = { (step.progressPercent.coerceIn(0, 100)) / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = statusAccentColor(status),
                trackColor = CharcoalElevated
            )

            Text(
                text = step.outputSummary,
                color = TextSecondary,
                fontSize = 12.sp
            )

            val stepError = step.errorMessage
            if (!stepError.isNullOrBlank()) {
                Surface(
                    color = AdyaElectricRed.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, AdyaElectricRed.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = stepError,
                        color = TextPrimary,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (status == OrchestratorStepStatus.WAITING_FOR_APPROVAL) {
                    Button(
                        onClick = onApproveCheckpoint,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("phase25_approve_step_${step.stepNumber}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AdyaQuantumPurple,
                            contentColor = TextPrimary
                        )
                    ) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Approve Checkpoint", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (status == OrchestratorStepStatus.FAILED || status == OrchestratorStepStatus.API_NOT_CONFIGURED) {
                    OutlinedButton(
                        onClick = onRetryStep,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("phase25_retry_step_${step.stepNumber}"),
                        border = BorderStroke(1.dp, CyberCyan)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = CyberCyan)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Retry (${step.retryCount}/${step.maxRetries})", color = CyberCyan, fontSize = 12.sp)
                    }
                }

                if (isPaidCapability) {
                    OutlinedButton(
                        onClick = onRequestCostApproval,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("phase25_cost_approval_step_${step.stepNumber}"),
                        border = BorderStroke(1.dp, NeonAmber)
                    ) {
                        Icon(Icons.Default.AttachMoney, contentDescription = null, modifier = Modifier.size(16.dp), tint = NeonAmber)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Cost Gate", color = NeonAmber, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

/**
 * Tab 2: AI Film Director (Editable Suggestions + Explicit Approval).
 */
@Composable
internal fun Phase25AiDirectorTab(
    uiState: Phase25UiState,
    onSaveSuggestion: (String, String, String, Int, String, String, String, String) -> Unit,
    onApproveSuggestion: (String) -> Unit,
    onApproveDirectorStep: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("phase25_ai_director_tab"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Phase25SectionCard(
                title = "AI Film Director • Editable Scene Plans",
                subtitle = "Every camera angle, shot duration, visual recommendation, continuity note & transition is editable. Approved story, screenplay, and character assets are never replaced without your explicit approval."
            ) {
                val step9 = uiState.steps.firstOrNull { it.stepNumber == 9 }
                if (step9 != null && OrchestratorStepStatus.fromStored(step9.status) == OrchestratorStepStatus.WAITING_FOR_APPROVAL) {
                    Button(
                        onClick = onApproveDirectorStep,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("phase25_director_approve_all_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = ObsidianCore)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Approve Cinematography & AI Director Checkpoint", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (uiState.directorSuggestions.isEmpty()) {
            item {
                Surface(
                    color = ObsidianBlack,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CharcoalBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "AI Director suggestions appear once the approved screenplay reaches Step 9 (Cinematography Planning).",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(uiState.directorSuggestions, key = { it.suggestionId }) { suggestion ->
                EditableDirectorSuggestionCard(
                    suggestion = suggestion,
                    onSave = onSaveSuggestion,
                    onApprove = { onApproveSuggestion(suggestion.suggestionId) }
                )
            }
        }
    }
}

@Composable
private fun EditableDirectorSuggestionCard(
    suggestion: Phase25DirectorSuggestionEntity,
    onSave: (String, String, String, Int, String, String, String, String) -> Unit,
    onApprove: () -> Unit
) {
    var objective by remember(suggestion.suggestionId, suggestion.updatedAt) { mutableStateOf(suggestion.sceneObjective) }
    var cameras by remember(suggestion.suggestionId, suggestion.updatedAt) { mutableStateOf(suggestion.cameraAngles) }
    var durationStr by remember(suggestion.suggestionId, suggestion.updatedAt) { mutableStateOf(suggestion.shotDurationSeconds.toString()) }
    var style by remember(suggestion.suggestionId, suggestion.updatedAt) { mutableStateOf(suggestion.visualStyleRecommendation) }
    var continuity by remember(suggestion.suggestionId, suggestion.updatedAt) { mutableStateOf(suggestion.characterContinuityNotes) }
    var transition by remember(suggestion.suggestionId, suggestion.updatedAt) { mutableStateOf(suggestion.transitionSuggestion) }
    var instructions by remember(suggestion.suggestionId, suggestion.updatedAt) { mutableStateOf(suggestion.productionInstructions) }

    val isApproved = suggestion.approvalStatus == "APPROVED"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("phase25_director_card_${suggestion.sceneNumber}"),
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (isApproved) NeonEmerald else AdyaQuantumPurple.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Scene ${suggestion.sceneNumber} Direction (${suggestion.aiSource})",
                    color = NeonGold,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Phase25StatusBadge(
                    status = if (isApproved) OrchestratorStepStatus.COMPLETED else OrchestratorStepStatus.WAITING_FOR_APPROVAL
                )
            }

            OutlinedTextField(
                value = objective,
                onValueChange = { objective = it },
                label = { Text("Scene Objective") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("phase25_director_objective_${suggestion.sceneNumber}"),
                colors = phase25TextFieldColors()
            )
            OutlinedTextField(
                value = cameras,
                onValueChange = { cameras = it },
                label = { Text("Camera Angles & Movement") },
                modifier = Modifier.fillMaxWidth(),
                colors = phase25TextFieldColors()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = durationStr,
                    onValueChange = { durationStr = it.filter(Char::isDigit) },
                    label = { Text("Shot Sec") },
                    singleLine = true,
                    modifier = Modifier.weight(0.35f),
                    colors = phase25TextFieldColors()
                )
                OutlinedTextField(
                    value = transition,
                    onValueChange = { transition = it },
                    label = { Text("Scene Transition") },
                    singleLine = true,
                    modifier = Modifier.weight(0.65f),
                    colors = phase25TextFieldColors()
                )
            }
            OutlinedTextField(
                value = style,
                onValueChange = { style = it },
                label = { Text("Visual Style Recommendation") },
                modifier = Modifier.fillMaxWidth(),
                colors = phase25TextFieldColors()
            )
            OutlinedTextField(
                value = continuity,
                onValueChange = { continuity = it },
                label = { Text("Character Continuity Notes") },
                modifier = Modifier.fillMaxWidth(),
                colors = phase25TextFieldColors()
            )
            OutlinedTextField(
                value = instructions,
                onValueChange = { instructions = it },
                label = { Text("Production Instructions") },
                modifier = Modifier.fillMaxWidth(),
                colors = phase25TextFieldColors()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onSave(
                            suggestion.suggestionId,
                            objective,
                            cameras,
                            durationStr.toIntOrNull() ?: suggestion.shotDurationSeconds,
                            style,
                            continuity,
                            transition,
                            instructions
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("phase25_director_save_${suggestion.sceneNumber}"),
                    border = BorderStroke(1.dp, CyberCyan)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp), tint = CyberCyan)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Edits", color = CyberCyan, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onApprove,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("phase25_director_approve_${suggestion.sceneNumber}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isApproved) NeonEmerald else NeonGold,
                        contentColor = ObsidianCore
                    )
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isApproved) "Approved" else "Approve Plan", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun phase25ChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = NeonGold,
    selectedLabelColor = ObsidianCore,
    containerColor = CharcoalElevated,
    labelColor = TextPrimary
)
