package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.automation15.*
import com.example.data.local.SupremeCharacterProfileEntity
import com.example.editor.ColorGradingPreset
import com.example.production13.ProductionResolutionOption
import com.example.ui.theme.*
import org.json.JSONArray
import androidx.compose.material.icons.automirrored.filled.VolumeUp

@Composable
fun S2MWizardAndCostTab(
    projectId: String,
    workspace: StoryToMovieWorkspaceSnapshot,
    characterProfiles: List<SupremeCharacterProfileEntity>,
    onSaveWizard: (MovieCreationWizardConfig) -> Unit,
    onApprovePaid: (Boolean) -> Unit
) {
    val existing = workspace.workflow
    var title by remember(existing) { mutableStateOf(existing?.movieTitle ?: "The Golden Monsoon") }
    var concept by remember(existing) { mutableStateOf(existing?.storyConcept ?: "Two estranged siblings reunite to save their coastal town before a super-cyclone strikes.") }
    var genre by remember(existing) { mutableStateOf(existing?.genre ?: "Drama") }
    var selectedLang by remember(existing) { mutableStateOf(existing?.let { MovieLanguage.fromString(it.language) } ?: MovieLanguage.HINDI) }
    var durationMin by remember(existing) { mutableIntStateOf(existing?.targetDurationMinutes ?: 12) }
    var visualStyle by remember(existing) { mutableStateOf(existing?.visualStyle ?: "Photorealistic Cinema") }
    var imageProvider by remember(existing) { mutableStateOf(existing?.preferredImageProviderId ?: "gemini-image-services") }
    var videoProvider by remember(existing) { mutableStateOf(existing?.preferredVideoProviderId ?: "google-veo") }
    var targetQuality by remember(existing) { mutableStateOf(ProductionResolutionOption.RES_1080P) }
    var includeNarration by remember(existing) { mutableStateOf(existing?.includeNarration ?: false) }
    var paidApproved by remember(existing) { mutableStateOf(existing?.paidGenerationApproved ?: false) }
    var showAdvanced by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        S2MSectionCard(title = "One-Input Movie Creation Wizard", icon = Icons.Default.MovieCreation) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Movie Title") },
                modifier = Modifier.fillMaxWidth().testTag("s2m_movie_title_input")
            )
            OutlinedTextField(
                value = concept,
                onValueChange = { concept = it },
                label = { Text("Story Concept / Logline Seed") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("s2m_concept_input")
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = genre,
                    onValueChange = { genre = it },
                    label = { Text("Genre") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = durationMin.toString(),
                    onValueChange = { durationMin = it.toIntOrNull()?.coerceIn(1, 180) ?: durationMin },
                    label = { Text("Target Min") },
                    modifier = Modifier.weight(0.6f)
                )
            }

            Text("Language", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MovieLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = selectedLang == lang,
                        onClick = { selectedLang = lang },
                        label = { Text(lang.displayName, fontSize = 12.sp) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("s2m_lang_${lang.name.lowercase()}")
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("gemini-image-services", "standalone-seedance-original").forEach { pid ->
                    FilterChip(
                        selected = imageProvider == pid,
                        onClick = { imageProvider = pid },
                        label = { Text("Img: $pid", fontSize = 11.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
                listOf("google-veo", "seedance-video").forEach { pid ->
                    FilterChip(
                        selected = videoProvider == pid,
                        onClick = { videoProvider = pid },
                        label = { Text("Vid: $pid", fontSize = 11.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Characters Available: ${characterProfiles.size}", color = CyberCyan, fontSize = 11.sp)
                TextButton(
                    onClick = { showAdvanced = !showAdvanced },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(if (showAdvanced) "Hide Advanced Settings" else "Advanced Settings")
                }
            }

            if (showAdvanced) {
                OutlinedTextField(
                    value = visualStyle,
                    onValueChange = { visualStyle = it },
                    label = { Text("Visual Style Directive") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = includeNarration,
                        onCheckedChange = { includeNarration = it }
                    )
                    Text("Include Optional Voiceover Narration Track", color = TextPrimary, fontSize = 12.sp)
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        ProductionResolutionOption.RES_720P,
                        ProductionResolutionOption.RES_1080P,
                        ProductionResolutionOption.RES_4K
                    ).forEach { q ->
                        FilterChip(
                            selected = targetQuality == q,
                            onClick = { targetQuality = q },
                            label = { Text(q.id, fontSize = 11.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onSaveWizard(
                        MovieCreationWizardConfig(
                            projectId = projectId,
                            movieTitle = title,
                            storyConcept = concept,
                            genre = genre,
                            language = selectedLang,
                            targetDurationMinutes = durationMin,
                            visualStyle = visualStyle,
                            selectedCharacterIds = characterProfiles.map { it.characterId },
                            preferredImageProviderId = imageProvider,
                            preferredVideoProviderId = videoProvider,
                            targetOutputQuality = targetQuality,
                            advanced = AdvancedMovieSettings(
                                includeNarration = includeNarration,
                                paidGenerationApproved = paidApproved
                            )
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("s2m_save_wizard_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Save Wizard & Calculate Cost Estimate")
            }
        }

        workspace.costEstimate?.let { est ->
            S2MSectionCard(title = "Production Cost & Workload Estimate", icon = Icons.Default.Calculate) {
                Text(est.isEstimateDisclaimer, color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "Scenes: ${est.totalScenes} • Shots: ${est.totalStoryboardShots} • Images: ${est.estimatedImageGenerations} • Video Clips: ${est.estimatedVideoClipSegments}",
                    color = TextPrimary,
                    fontSize = 12.sp
                )
                Text(
                    "Voice/Audio Cues: ${est.estimatedVoiceCues}/${est.estimatedAudioCues} • Est. Credits: ${est.estimatedCredits} • Est. Time: ${est.estimatedProcessingMinutesRange}",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
                Text(
                    "Image Provider: ${est.imageProviderStatus.name} | Video Provider: ${est.videoProviderStatus.name}",
                    color = CyberCyan,
                    fontSize = 11.sp
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = paidApproved,
                        onCheckedChange = {
                            paidApproved = it
                            onApprovePaid(it)
                        },
                        modifier = Modifier.testTag("s2m_approve_paid_checkbox")
                    )
                    Text(
                        "I explicitly approve paid AI generation up to est. ${est.estimatedCredits} credits",
                        color = TextPrimary,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
fun S2MStoryAndScreenplayTab(
    projectId: String,
    workspace: StoryToMovieWorkspaceSnapshot,
    onDevelopStory: () -> Unit,
    onSaveApproveStory: (EditableStoryBlueprint, Boolean) -> Unit,
    onGenerateScreenplay: () -> Unit,
    onApproveScreenplay: () -> Unit
) {
    val latestStory = workspace.storyVersions.firstOrNull()
    var logline by remember(latestStory) { mutableStateOf(latestStory?.logline ?: "") }
    var synopsis by remember(latestStory) { mutableStateOf(latestStory?.completeSynopsis ?: "") }
    var climax by remember(latestStory) { mutableStateOf(latestStory?.climax ?: "") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        S2MSectionCard(title = "Automatic Story Development (Module 2)", icon = Icons.Default.AutoStories) {
            Button(
                onClick = onDevelopStory,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("s2m_develop_story_button")
            ) {
                Text("Generate / Draft Story with Story Intelligence AI")
            }

            if (latestStory != null) {
                Text(
                    "Version v${latestStory.versionNumber} • ${latestStory.aiSource} • ${if (latestStory.isApproved) "APPROVED & LOCKED" else "DRAFT"}",
                    color = if (latestStory.isApproved) NeonEmerald else CinemaGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = logline,
                    onValueChange = { logline = it },
                    label = { Text("Logline") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = synopsis,
                    onValueChange = { synopsis = it },
                    label = { Text("Complete Synopsis") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = climax,
                    onValueChange = { climax = it },
                    label = { Text("Climax") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (!latestStory.isLocked) {
                    Button(
                        onClick = {
                            onSaveApproveStory(
                                EditableStoryBlueprint(
                                    projectId = projectId,
                                    versionNumber = latestStory.versionNumber,
                                    logline = logline,
                                    completeSynopsis = synopsis,
                                    mainPlot = latestStory.mainPlot,
                                    subplots = parseJsonList(latestStory.subplotsJson),
                                    characterArcs = parseJsonList(latestStory.characterArcsJson),
                                    openingSequence = latestStory.openingSequence,
                                    turningPoints = parseJsonList(latestStory.turningPointsJson),
                                    climax = climax,
                                    ending = latestStory.ending,
                                    aiSource = latestStory.aiSource,
                                    isApproved = true,
                                    isLocked = true
                                ),
                                true
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("s2m_approve_story_button")
                    ) {
                        Text("Approve & Lock Story Blueprint")
                    }
                }
            }
        }

        S2MSectionCard(title = "Complete Screenplay Generator (Module 3)", icon = Icons.Default.Description) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onGenerateScreenplay,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("s2m_generate_screenplay_button")
                ) {
                    Text("Generate Screenplay")
                }
                OutlinedButton(
                    onClick = onApproveScreenplay,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("s2m_approve_screenplay_button")
                ) {
                    Text("Approve Script")
                }
            }
            Text(
                "Scenes: ${workspace.screenplayScenes.size} • Snapshots: ${workspace.screenplaySnapshots.size}",
                color = CyberCyan,
                fontSize = 11.sp
            )
            workspace.screenplayScenes.forEach { scene ->
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "Scene ${scene.sceneNumber}: ${scene.intExt} ${scene.location} - ${scene.timeOfDay}",
                            color = CinemaGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(scene.actionDescription, color = TextPrimary, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun S2MPrepAndStoryboardTab(
    workspace: StoryToMovieWorkspaceSnapshot,
    onPrepareBreakdownsAndShots: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        S2MSectionCard(title = "Scene Breakdown, Storyboard & Character Prep", icon = Icons.Default.PhotoLibrary) {
            Button(
                onClick = onPrepareBreakdownsAndShots,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("s2m_prepare_breakdowns_button")
            ) {
                Text("Build Breakdowns, Storyboard & Character/World Prep")
            }

            workspace.characterWorldPrep?.let { prep ->
                Text(
                    "Characters Prepared: ${prep.preparedCharacterNames.joinToString(", ")} • Locked: ${prep.lockedCharacterCount} • Approved Refs: ${prep.approvedReferenceCount}",
                    color = CyberCyan,
                    fontSize = 11.sp
                )
                prep.missingReferenceWarnings.forEach { warn ->
                    Text("Warning: $warn", color = CinemaGold, fontSize = 11.sp)
                }
            }

            Text(
                "Breakdowns: ${workspace.breakdowns.size} • Storyboard Shots: ${workspace.storyboardShots.size}",
                color = TextSecondary,
                fontSize = 11.sp
            )

            workspace.breakdowns.forEach { bd ->
                Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Scene ${bd.sceneNumber}: ${bd.sceneHeading} (${bd.plannedDurationSeconds}s)", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        Text(
                            "Need: ${bd.requiredImagesCount} imgs, ${bd.requiredVideoClipsCount} clips, ${bd.requiredVoiceAssetsCount} voice • SFX: ${bd.soundEffectsRequired}",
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
fun S2MProductionAndAudioTab(
    workspace: StoryToMovieWorkspaceSnapshot,
    onStartProduction: () -> Unit,
    onPauseProduction: () -> Unit,
    onCancelProduction: () -> Unit,
    onRetryFailed: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        S2MSectionCard(title = "Autonomous Production Controls (Modules 7 & 9)", icon = Icons.Default.PrecisionManufacturing) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onStartProduction,
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("s2m_start_production_button")
                ) {
                    Text("Start / Resume")
                }
                OutlinedButton(
                    onClick = onPauseProduction,
                    modifier = Modifier.weight(0.7f).defaultMinSize(minHeight = 48.dp).testTag("s2m_pause_production_button")
                ) {
                    Text("Pause")
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onRetryFailed,
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("s2m_retry_failed_button")
                ) {
                    Text("Retry Failed")
                }
                OutlinedButton(
                    onClick = onCancelProduction,
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("s2m_cancel_production_button")
                ) {
                    Text("Cancel")
                }
            }

            val completed = workspace.jobMatrix.count { it.status == "COMPLETED" }
            val apiUnconfigured = workspace.jobMatrix.count { it.status == "API_NOT_CONFIGURED" }
            val failed = workspace.jobMatrix.count { it.status == "FAILED" || it.status == "BLOCKED" }
            Text(
                "16-Step Matrix: $completed/${workspace.jobMatrix.size} completed • $apiUnconfigured unconfigured API • $failed failed/blocked",
                color = CyberCyan,
                fontSize = 11.sp
            )
            workspace.jobMatrix.take(12).forEach { job ->
                Text(
                    "S${job.sceneNumber}.${job.stepNumber} ${job.stepName}: [${job.status}] ${job.details.take(65)}",
                    color = when (job.status) {
                        "COMPLETED" -> NeonEmerald
                        "API_NOT_CONFIGURED" -> CinemaGold
                        "FAILED", "BLOCKED" -> KineRed
                        else -> TextSecondary
                    },
                    fontSize = 10.sp
                )
            }
        }

        workspace.durationClipPlan?.let { plan ->
            S2MSectionCard(title = "Long-Form Duration & Clip Split (Module 8)", icon = Icons.Default.Timer) {
                Text(plan.honestyNote, color = CinemaGold, fontSize = 11.sp)
                Text(
                    "Target: ${plan.targetMovieDurationSeconds}s • Planned Shots: ${plan.plannedStoryboardSeconds}s • Verified Media: ${plan.actualGeneratedMediaSeconds}s",
                    color = TextPrimary,
                    fontSize = 12.sp
                )
            }
        }

        S2MSectionCard(title = "Automatic Audio Production (Module 10)", icon = Icons.AutoMirrored.Filled.VolumeUp) {
            Text(
                "Prepared Cues: ${workspace.audioCues.size}",
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            workspace.audioCues.take(8).forEach { cue ->
                Text(
                    "S${cue.sceneNumber ?: "All"} [${cue.cueType}] (${cue.language}) • ${cue.providerStatus}: ${cue.textOrPrompt.take(50)}",
                    color = if (cue.providerStatus == "API_NOT_CONFIGURED") CinemaGold else TextSecondary,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
fun S2MQcExportAndHistoryTab(
    workspace: StoryToMovieWorkspaceSnapshot,
    exportProgress: Pair<Int, String>,
    onRunExport: (HonestMovieExportConfig) -> Unit,
    onReopenProject: (String) -> Unit
) {
    var fileName by remember { mutableStateOf("ADYA_MASTER_FILM.mp4") }
    var resolution by remember { mutableStateOf(ProductionResolutionOption.RES_1080P) }
    var includeSubtitles by remember { mutableStateOf(true) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        workspace.qcReport?.let { qc ->
            S2MSectionCard(title = "Final Movie Quality Control (Module 12)", icon = Icons.Default.VerifiedUser) {
                Text(
                    "QC Status: ${qc.overallStatus.label}",
                    color = when (qc.overallStatus) {
                        MovieQcStatus.READY -> NeonEmerald
                        MovieQcStatus.WARNING -> CinemaGold
                        MovieQcStatus.BLOCKED -> KineRed
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Text(qc.summaryText, color = TextPrimary, fontSize = 11.sp)
                qc.blockingIssues.forEach { b ->
                    Text("BLOCKER: $b", color = KineRed, fontSize = 11.sp)
                }
                qc.warnings.forEach { w ->
                    Text("WARNING: $w", color = CinemaGold, fontSize = 11.sp)
                }
            }
        }

        S2MSectionCard(title = "Final Honest Movie Export (Module 13)", icon = Icons.Default.HighQuality) {
            OutlinedTextField(
                value = fileName,
                onValueChange = { fileName = it },
                label = { Text("Output MP4 Filename") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    ProductionResolutionOption.RES_720P,
                    ProductionResolutionOption.RES_1080P,
                    ProductionResolutionOption.RES_4K
                ).forEach { r ->
                    FilterChip(
                        selected = resolution == r,
                        onClick = { resolution = r },
                        label = { Text(r.id, fontSize = 11.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = includeSubtitles, onCheckedChange = { includeSubtitles = it })
                Text("Burn-in Subtitles", color = TextPrimary, fontSize = 12.sp)
            }
            if (exportProgress.second.isNotBlank()) {
                Text("Export ${exportProgress.first}%: ${exportProgress.second}", color = CyberCyan, fontSize = 11.sp)
            }
            Button(
                onClick = {
                    onRunExport(
                        HonestMovieExportConfig(
                            outputFileName = fileName,
                            requestedResolution = resolution,
                            fps = workspace.workflow?.fps ?: 24,
                            aspectRatio = workspace.workflow?.aspectRatio ?: "16:9",
                            colorGradingPreset = ColorGradingPreset.HOLLYWOOD_CINEMATIC,
                            includeSubtitles = includeSubtitles
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("s2m_export_mp4_button")
            ) {
                Text("Export Verified Master MP4")
            }

            workspace.exports.forEach { exp ->
                Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "${exp.outputFileName} • ${exp.exportStatus} • ${exp.actualResolution}",
                            color = if (exp.verifiedRealMp4) NeonEmerald else KineRed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        exp.blockerOrFailureReason?.let { Text(it, color = TextSecondary, fontSize = 11.sp) }
                        if (exp.verifiedRealMp4) {
                            Text("Size: ${exp.fileSizeBytes} bytes • Path: ${exp.outputFilePath}", color = CyberCyan, fontSize = 10.sp)
                        }
                    }
                }
            }
        }

        S2MSectionCard(title = "Movie Project History & Reopen (Module 15)", icon = Icons.Default.History) {
            workspace.projectHistory.forEach { item ->
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${item.workflow.movieTitle} (${item.workflow.language})",
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                            Text(
                                "Stage: ${item.workflow.currentStage} • Matrix: ${item.completedMatrixSteps}/${item.totalMatrixSteps}",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        OutlinedButton(
                            onClick = { onReopenProject(item.workflow.projectId) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Reopen")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun S2MSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = CinemaGold)
                Text(text = title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            content()
        }
    }
}

private fun parseJsonList(raw: String): List<String> {
    if (raw.isBlank() || raw == "[]") return emptyList()
    return try {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
    } catch (_: Exception) {
        emptyList()
    }
}
