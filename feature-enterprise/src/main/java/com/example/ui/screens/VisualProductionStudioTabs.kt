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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.*
import com.example.data.models.GenerationMode
import com.example.production13.*
import com.example.ui.theme.*

@Composable
fun VisualStudioComposeTab(
    projectId: String,
    capabilities: List<ProviderVisualCapabilities>,
    presets: List<VisualStylePresetEntity>,
    profiles: List<SupremeCharacterProfileEntity>,
    continuityInspection: VisualContinuityInspection?,
    onSubmitProduction: (VisualProductionRequest) -> Unit
) {
    var selectedMode by remember { mutableStateOf(GenerationMode.TEXT_TO_IMAGE) }
    var selectedProviderId by remember { mutableStateOf("gemini-image-services") }
    var promptText by remember { mutableStateOf("Epic rain-soaked night street confrontation outside ancient sandstone archway") }
    var negativePrompt by remember { mutableStateOf("") }
    var selectedCharacterId by remember { mutableStateOf<String?>(null) }
    var envRefUri by remember { mutableStateOf("") }
    var sceneRefUri by remember { mutableStateOf("") }
    var selectedPresetId by remember { mutableStateOf<String?>(presets.firstOrNull()?.presetId) }
    var selectedShot by remember { mutableStateOf(CameraShotType.WIDE) }
    var selectedMovement by remember { mutableStateOf(CameraMovementType.DOLLY_IN) }
    var selectedLighting by remember { mutableStateOf(LightingPresetType.GOLDEN_HOUR) }
    var selectedAspectRatio by remember { mutableStateOf("16:9") }
    var selectedResolution by remember { mutableStateOf(ProductionResolutionOption.RES_1080P) }
    var userConfirmedPaid by remember { mutableStateOf(false) }

    val filteredProviders = remember(capabilities, selectedMode) {
        capabilities.filter { selectedMode in it.supportedModes }.ifEmpty { capabilities }
    }
    val activeProvider = capabilities.find { it.providerId == selectedProviderId } ?: filteredProviders.firstOrNull()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Generation Mode & Provider Honesty Card
        VpSectionCard(title = "Generation Mode & Provider Capabilities", icon = Icons.Default.Hub) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    GenerationMode.TEXT_TO_IMAGE to "Text-to-Image",
                    GenerationMode.IMAGE_TO_IMAGE to "Image-to-Image",
                    GenerationMode.TEXT_TO_VIDEO to "Text-to-Video",
                    GenerationMode.IMAGE_TO_VIDEO to "Image-to-Video"
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = selectedMode == mode,
                        onClick = {
                            selectedMode = mode
                            val match = capabilities.firstOrNull { mode in it.supportedModes }
                            if (match != null) selectedProviderId = match.providerId
                        },
                        label = { Text(label, fontSize = 11.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                filteredProviders.forEach { cap ->
                    FilterChip(
                        selected = selectedProviderId == cap.providerId,
                        onClick = { selectedProviderId = cap.providerId },
                        label = { Text("${cap.providerName} [${cap.verifiedStatus.name}]", fontSize = 10.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }

            if (activeProvider != null) {
                Surface(
                    color = StudioBackground.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Honest Resolution Cap: ${activeProvider.maxNativeResolutionLabel}",
                            color = CinemaGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Refs Supported: ${activeProvider.supportsReferenceImages} • Pricing: ${activeProvider.pricingNotice}",
                            color = CyberCyan,
                            fontSize = 10.sp
                        )
                        Text(
                            text = activeProvider.limitationNote,
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        // Prompt & References Card
        VpSectionCard(title = "Prompt & References", icon = Icons.Default.Edit) {
            OutlinedTextField(
                value = promptText,
                onValueChange = { promptText = it },
                label = { Text("Scene Visual Prompt", fontSize = 11.sp) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vp_prompt_input"),
                minLines = 2
            )
            OutlinedTextField(
                value = negativePrompt,
                onValueChange = { negativePrompt = it },
                label = { Text("Negative Directives (Optional)", fontSize = 11.sp) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            if (profiles.isNotEmpty()) {
                Text("Bind Character DNA:", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedCharacterId == null,
                        onClick = { selectedCharacterId = null },
                        label = { Text("None", fontSize = 10.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                    profiles.forEach { prof ->
                        FilterChip(
                            selected = selectedCharacterId == prof.characterId,
                            onClick = { selectedCharacterId = prof.characterId },
                            label = { Text("${prof.characterName} (${prof.approvalStatus})", fontSize = 10.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
            }
            OutlinedTextField(
                value = envRefUri,
                onValueChange = { envRefUri = it },
                label = { Text("Environment Reference URI (Optional)", fontSize = 11.sp) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = sceneRefUri,
                onValueChange = { sceneRefUri = it },
                label = { Text("Scene Reference URI (Optional)", fontSize = 11.sp) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }

        // Cinematography Controls (12 Shots, 10 Movements, 8 Lighting, Ratio, Resolution)
        VpSectionCard(title = "Cinematography, Framing & Honest Resolution", icon = Icons.Default.Videocam) {
            Text("Camera Shot (12 Options):", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CameraShotType.entries.forEach { shot ->
                    FilterChip(
                        selected = selectedShot == shot,
                        onClick = { selectedShot = shot },
                        label = { Text(shot.label, fontSize = 10.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }

            Text("Camera Movement (10 Options):", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CameraMovementType.entries.forEach { move ->
                    FilterChip(
                        selected = selectedMovement == move,
                        onClick = { selectedMovement = move },
                        label = { Text(move.label, fontSize = 10.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }

            Text("Lighting Style (8 Options):", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LightingPresetType.entries.forEach { light ->
                    FilterChip(
                        selected = selectedLighting == light,
                        onClick = { selectedLighting = light },
                        label = { Text(light.label, fontSize = 10.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }

            Text("Aspect Ratio & Output Resolution:", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("16:9", "9:16", "1:1", "4:3", "2.39:1").forEach { ratio ->
                    FilterChip(
                        selected = selectedAspectRatio == ratio,
                        onClick = { selectedAspectRatio = ratio },
                        label = { Text(ratio, fontSize = 10.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ProductionResolutionOption.entries.forEach { resOpt ->
                    FilterChip(
                        selected = selectedResolution == resOpt,
                        onClick = { selectedResolution = resOpt },
                        label = { Text(resOpt.id, fontSize = 10.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = userConfirmedPaid,
                    onCheckedChange = { userConfirmedPaid = it },
                    modifier = Modifier.testTag("vp_paid_confirm_checkbox")
                )
                Text(
                    text = "Approve provider execution & quota/credit billing notice",
                    color = TextPrimary,
                    fontSize = 11.sp
                )
            }

            Button(
                onClick = {
                    onSubmitProduction(
                        VisualProductionRequest(
                            projectId = projectId,
                            sceneNumber = 1,
                            mode = selectedMode,
                            providerId = selectedProviderId,
                            prompt = promptText,
                            negativePrompt = negativePrompt.takeIf { it.isNotBlank() },
                            characterId = selectedCharacterId,
                            environmentReferenceUri = envRefUri.takeIf { it.isNotBlank() },
                            sceneReferenceUri = sceneRefUri.takeIf { it.isNotBlank() },
                            stylePresetId = selectedPresetId ?: presets.firstOrNull()?.presetId,
                            cameraShot = selectedShot,
                            cameraMovement = selectedMovement,
                            lighting = selectedLighting,
                            aspectRatio = selectedAspectRatio,
                            requestedResolution = selectedResolution,
                            userConfirmedPaidOperation = userConfirmedPaid,
                            userConfirmedWithoutCharacterRefs = true
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("vp_generate_button")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Execute Honest Visual Production", color = StudioBackground, fontWeight = FontWeight.Bold)
            }
        }

        if (continuityInspection != null) {
            VpSectionCard(title = "Scene Continuity Guard (Scene ${continuityInspection.sceneNumber})", icon = Icons.Default.VerifiedUser) {
                Text(
                    text = "Checked: ${continuityInspection.checkedDimensions.joinToString(", ")}",
                    color = TextSecondary,
                    fontSize = 10.sp
                )
                if (continuityInspection.warnings.isEmpty()) {
                    Text("No critical continuity conflicts detected.", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                } else {
                    continuityInspection.warnings.forEach { w ->
                        Text("• $w", color = AdyaNeonOrange, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun VisualStylesLibraryTab(
    presets: List<VisualStylePresetEntity>,
    onSaveCustomPreset: (String, String, String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Custom") }
    var description by remember { mutableStateOf("") }
    var lighting by remember { mutableStateOf("Motivated tungsten practical lighting") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VpSectionCard(title = "Create Reusable Custom Style Preset", icon = Icons.Default.AddCircle) {
            Text(
                text = "Custom styles cannot imitate living artists or reproduce copyrighted footage.",
                color = TextMuted,
                fontSize = 10.sp
            )
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Preset Name", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = lighting, onValueChange = { lighting = it }, label = { Text("Lighting Directive", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    onSaveCustomPreset(name, category, description, lighting, "Filmic neutral", "35mm anamorphic", "plastic skin")
                    name = ""
                    description = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Save Custom Style Preset", color = StudioBackground, fontWeight = FontWeight.Bold)
            }
        }

        VpSectionCard(title = "Cinema Visual Style Library (${presets.size})", icon = Icons.Default.Palette) {
            presets.forEach { preset ->
                Surface(
                    color = StudioBackground.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "${preset.name} [${preset.category}]${if (preset.isCustom) " • Custom" else ""}",
                            color = CinemaGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(preset.description, color = TextPrimary, fontSize = 11.sp)
                        Text("Lighting: ${preset.lightingDirective}", color = TextSecondary, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun VisualRealismAndEnhanceTab(
    versions: List<VisualAssetVersionEntity>,
    realismReport: VisualRealismReport?,
    onAnalyzeVersion: (VisualAssetVersionEntity) -> Unit,
    onApplyEnhancement: (VisualAssetVersionEntity, EnhancementOperation, ProductionResolutionOption, String) -> Unit
) {
    val latest = versions.firstOrNull()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VpSectionCard(title = "Realism Intelligence (11 Pixel Heuristics)", icon = Icons.Default.Analytics) {
            if (latest == null) {
                Text("Generate or enhance a visual asset first to inspect pixel realism and improvement cues.", color = TextSecondary, fontSize = 11.sp)
            } else {
                Button(
                    onClick = { onAnalyzeVersion(latest) },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Run 11-Dimension Realism Inspection on v${latest.versionNumber}", color = StudioBackground, fontWeight = FontWeight.Bold)
                }
            }

            if (realismReport != null) {
                Text(realismReport.disclaimer, color = AdyaNeonOrange, fontSize = 10.sp)
                realismReport.dimensions.forEach { dim ->
                    Surface(
                        color = StudioBackground.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(dim.dimension, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(dim.measuredMetricText, color = CyberCyan, fontSize = 10.sp)
                            }
                            Text(dim.heuristicObservation, color = TextSecondary, fontSize = 10.sp)
                            Text("Tip: ${dim.suggestion}", color = NeonEmerald, fontSize = 10.sp)
                        }
                    }
                }
            }
        }

        if (latest != null) {
            VpSectionCard(title = "Non-Destructive Enhancement Pipeline (v${latest.versionNumber})", icon = Icons.Default.Tune) {
                Text("Original URI is always preserved untouched. Cloud video GPU tasks honestly report unconfigured status.", color = TextMuted, fontSize = 10.sp)
                EnhancementOperation.entries.forEach { op ->
                    OutlinedButton(
                        onClick = { onApplyEnhancement(latest, op, ProductionResolutionOption.RES_2K, "16:9") },
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(
                            text = "${op.label}${if (!op.supportsLocalExecution) " [Cloud Backend Required]" else ""}",
                            color = if (op.supportsLocalExecution) TextPrimary else AdyaNeonOrange,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VisualVersionsAndQcTab(
    versions: List<VisualAssetVersionEntity>,
    qcReports: List<VisualQualityControlEntity>,
    onApprove: (String) -> Unit,
    onReject: (String, String) -> Unit,
    onRestore: (String, Boolean) -> Unit,
    onInspectQc: (VisualAssetVersionEntity) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VpSectionCard(title = "Asset Version Control (${versions.size})", icon = Icons.Default.History) {
            if (versions.isEmpty()) {
                Text("No asset versions recorded for this project yet.", color = TextSecondary, fontSize = 11.sp)
            }
            versions.forEach { ver ->
                Surface(
                    color = StudioBackground.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (ver.approvalStatus == "APPROVED") NeonEmerald else StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${ver.assetId} • v${ver.versionNumber} [${ver.approvalStatus}]",
                            color = CinemaGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Output: ${ver.outputResolutionLabel} | Native=${ver.isNativeResolution} | Upscaled=${ver.isUpscaled}",
                            color = CyberCyan,
                            fontSize = 10.sp
                        )
                        Text("Ops: ${ver.enhancementOperationsJson}", color = TextSecondary, fontSize = 10.sp)
                        Text("Notes: ${ver.regenerationNotes}", color = TextMuted, fontSize = 10.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { onApprove(ver.versionId) },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Approve", color = StudioBackground, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onReject(ver.versionId, "Director review rejection") },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Reject", color = KineRed, fontSize = 10.sp)
                            }
                            OutlinedButton(
                                onClick = { onRestore(ver.versionId, false) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Restore", color = TextPrimary, fontSize = 10.sp)
                            }
                            OutlinedButton(
                                onClick = { onInspectQc(ver) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("QC", color = CyberCyan, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }

        VpSectionCard(title = "Visual Quality Control Reports (${qcReports.size})", icon = Icons.Default.Verified) {
            qcReports.forEach { qc ->
                val accent = when (qc.overallStatus) {
                    "READY" -> NeonEmerald
                    "WARNING" -> AdyaNeonOrange
                    else -> KineRed
                }
                Surface(
                    color = StudioBackground.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "QC ${qc.overallStatus} • ${qc.actualWidth}x${qc.actualHeight} (${qc.aspectRatioActual})",
                            color = accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Playable/Decodable: ${qc.isPlayableOrDecodable} | File Exists: ${qc.fileExists}", color = TextPrimary, fontSize = 10.sp)
                        qc.checksJson.lines().take(5).forEach { line ->
                            Text("• $line", color = TextSecondary, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VisualClipPlannerTab(
    capabilities: List<ProviderVisualCapabilities>,
    clipPlan: MultiSceneClipPlan?,
    onPlanClips: (String, Int) -> Unit
) {
    var providerId by remember { mutableStateOf("google-veo") }
    var durationInput by remember { mutableStateOf("45") }

    VpSectionCard(title = "Multi-Scene Long-Form Clip Planner", icon = Icons.Default.Timeline) {
        Text(
            text = "Splits longer scenes strictly into clip durations supported by the chosen provider before timeline assembly.",
            color = TextSecondary,
            fontSize = 10.sp
        )
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            capabilities.forEach { cap ->
                FilterChip(
                    selected = providerId == cap.providerId,
                    onClick = { providerId = cap.providerId },
                    label = { Text(cap.providerName, fontSize = 10.sp) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
            }
        }
        OutlinedTextField(
            value = durationInput,
            onValueChange = { durationInput = it.filter { ch -> ch.isDigit() } },
            label = { Text("Requested Total Sequence Duration (Seconds)", fontSize = 11.sp) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Button(
            onClick = { onPlanClips(providerId, durationInput.toIntOrNull()?.coerceIn(5, 3600) ?: 45) },
            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
        ) {
            Text("Generate Honest Clip Split Plan", color = StudioBackground, fontWeight = FontWeight.Bold)
        }

        if (clipPlan != null) {
            Text(clipPlan.warningMessage, color = AdyaNeonOrange, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            clipPlan.clips.forEach { item ->
                Text(
                    text = "Clip #${item.clipIndex} (Scene ${item.sceneNumber}, ${item.durationSeconds}s) — ${item.promptSummary}",
                    color = TextPrimary,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun VpSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(icon, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(18.dp))
                    Text(title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                content()
            }
        )
    }
}
