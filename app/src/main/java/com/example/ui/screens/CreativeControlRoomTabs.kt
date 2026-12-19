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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CinematicPromptTemplateEntity
import com.example.data.local.SceneRevisionHistoryEntity
import com.example.data.local.ScreenplaySceneEntity
import com.example.intelligence2.*
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*

@Composable
internal fun DirectorAndStory2Tab(
    viewModel: CinemaStudioViewModel,
    storyReport: StoryIntelligence2Report?,
    directorRecs: List<DirectorSceneRecommendation>,
    isBusy: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = { viewModel.runDirectorAndStory2Analysis() },
            enabled = !isBusy,
            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("p11_run_story_director_btn")
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = StudioBackground)
            Spacer(Modifier.width(8.dp))
            Text("Run Story Intelligence 2.0 & Scene Reasoning", color = StudioBackground, fontWeight = FontWeight.Black)
        }

        if (storyReport != null) {
            SectionCard(title = "STORY INTELLIGENCE 2.0 (${storyReport.analysisSource})") {
                Text("Movie: ${storyReport.movieTitle}", color = CinemaGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("Plot Hook: ${storyReport.originalPlotHook}", color = TextPrimary, fontSize = 11.sp)
                Text("Opening Audit: ${storyReport.openingSequenceAudit}", color = TextSecondary, fontSize = 11.sp)
                Text("Character Arcs: ${storyReport.characterArcsAnalysis}", color = TextSecondary, fontSize = 11.sp)
                Text("Suspense & Climax: ${storyReport.climaxConstructionNotes}", color = TextSecondary, fontSize = 11.sp)
                Text("Ending Resonance: ${storyReport.endingResonanceNotes}", color = TextSecondary, fontSize = 11.sp)
                Text("Pacing: ${storyReport.pacingMetricsSummary}", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)

                if (storyReport.detectedPlotHoles.isNotEmpty()) {
                    Text("Plot-Hole Alerts (${storyReport.detectedPlotHoles.size})", color = AdyaElectricRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    storyReport.detectedPlotHoles.forEach { hole ->
                        Text("• $hole", color = AdyaElectricRed, fontSize = 10.sp)
                    }
                }

                Text("Non-Destructive Creative Suggestions", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                storyReport.suggestions.forEach { sug ->
                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(sug.title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                StatusPill(sug.status)
                            }
                            Text(sug.proposedStoryBeat, color = TextSecondary, fontSize = 10.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { viewModel.respondToCreativeDecision(sug.suggestionId, "STORY_2_0", sug.title, "ACCEPTED", false) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) { Text("Accept", fontSize = 10.sp, color = NeonEmerald) }
                                OutlinedButton(
                                    onClick = { viewModel.respondToCreativeDecision(sug.suggestionId, "STORY_2_0", sug.title, "REJECTED", false) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) { Text("Reject", fontSize = 10.sp, color = AdyaElectricRed) }
                                OutlinedButton(
                                    onClick = { viewModel.respondToCreativeDecision(sug.suggestionId, "STORY_2_0", sug.title, "LOCKED", sug.status != "LOCKED") },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) { Text(if (sug.status == "LOCKED") "Unlock" else "Lock", fontSize = 10.sp, color = CinemaGold) }
                            }
                        }
                    }
                }
            }
        }

        SectionCard(title = "SCENE-LEVEL DIRECTOR RECOMMENDATIONS (${directorRecs.size})") {
            if (directorRecs.isEmpty()) {
                Text("Add scenes in Screenplay Studio to generate scene-by-scene Director Reasoning.", color = TextSecondary, fontSize = 11.sp)
            } else {
                directorRecs.forEach { rec ->
                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("S${rec.sceneNumber}: ${rec.sceneTitle} [${rec.structuralActRole}]", color = CinemaGold, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                StatusPill(rec.decisionStatus)
                            }
                            Text("Tension: ${rec.narrativeTensionScore}/10 • ${rec.analysisSource}", color = CyberCyan, fontSize = 10.sp)
                            Text("Objective: ${rec.sceneObjective}", color = TextPrimary, fontSize = 10.sp)
                            Text("Visual Note: ${rec.visualStorytellingNotes}", color = TextSecondary, fontSize = 10.sp)
                            Text("Director Advice: ${rec.directorAdvice}", color = TextSecondary, fontSize = 10.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { viewModel.respondToCreativeDecision("dir_scene_${rec.sceneNumber}", "DIRECTOR_SCENE", "Scene ${rec.sceneNumber}", "ACCEPTED", false) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) { Text("Accept", fontSize = 10.sp, color = NeonEmerald) }
                                OutlinedButton(
                                    onClick = { viewModel.respondToCreativeDecision("dir_scene_${rec.sceneNumber}", "DIRECTOR_SCENE", "Scene ${rec.sceneNumber}", "REJECTED", false) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) { Text("Reject", fontSize = 10.sp, color = AdyaElectricRed) }
                                OutlinedButton(
                                    onClick = {
                                        val isCurrentlyLocked = rec.decisionStatus == "LOCKED"
                                        viewModel.respondToCreativeDecision(
                                            "dir_scene_${rec.sceneNumber}",
                                            "DIRECTOR_SCENE",
                                            "Scene ${rec.sceneNumber}",
                                            if (isCurrentlyLocked) "UNLOCKED" else "LOCKED",
                                            !isCurrentlyLocked
                                        )
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) { Text(if (rec.decisionStatus == "LOCKED") "Unlock" else "Lock", fontSize = 10.sp, color = CinemaGold) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ShotAndPerformanceTab(
    viewModel: CinemaStudioViewModel,
    scenes: List<ScreenplaySceneEntity>,
    shots: List<HollywoodShotRecommendation>,
    performances: List<CharacterPerformanceDirection>
) {
    var editingShot by remember { mutableStateOf<HollywoodShotRecommendation?>(null) }
    var selectedScene by remember { mutableIntStateOf(scenes.firstOrNull()?.sceneNumber ?: 1) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CinematographyOpticalRigPanel(
            viewModel = viewModel,
            scenes = scenes,
            shots = shots,
            performances = performances,
            visualStyle = "Hollywood Nolan IMAX 70mm",
            isBusy = viewModel.isPhase11Busy.collectAsState().value,
            showDetailsSections = false
        )
        if (scenes.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                scenes.forEach { sc ->
                    FilterChip(
                        selected = selectedScene == sc.sceneNumber,
                        onClick = {
                            selectedScene = sc.sceneNumber
                            viewModel.loadCharacterPerformanceForScene(sc.sceneNumber)
                        },
                        label = { Text("Scene #${sc.sceneNumber}", fontSize = 11.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
        }

        SectionCard(title = "HOLLYWOOD SHOT INTELLIGENCE (${shots.size} SHOTS)") {
            if (shots.isEmpty()) {
                Text("No screenplay scenes present to plan shots.", color = TextSecondary, fontSize = 11.sp)
            } else {
                shots.forEach { shot ->
                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("S${shot.sceneNumber} Shot #${shot.shotNumber}: ${shot.cameraMovementStyle.label}", color = CinemaGold, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                StatusPill(if (shot.isLocked) "LOCKED" else shot.status)
                            }
                            Text("Lens: ${shot.lensCharacteristics} • ${shot.recommendedFps}fps • ${shot.depthOfField}", color = CyberCyan, fontSize = 10.sp)
                            Text("Angle & Dist: ${shot.cameraAngle} (${shot.cameraDistance})", color = TextSecondary, fontSize = 10.sp)
                            Text("Lighting: ${shot.lightingDirection}", color = TextSecondary, fontSize = 10.sp)
                            Text("Focus: ${shot.focusTransition} • ${shot.compositionRule}", color = TextSecondary, fontSize = 10.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { editingShot = shot },
                                    enabled = !shot.isLocked,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) { Text("Edit Shot", fontSize = 10.sp) }
                                OutlinedButton(
                                    onClick = { viewModel.respondToCreativeDecision(shot.shotId, "SHOT_SPEC", shot.shotId, "ACCEPTED", false) },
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
                            }
                        }
                    }
                }
            }
        }

        SectionCard(title = "CHARACTER PERFORMANCE DIRECTION (Scene #$selectedScene)") {
            performances.forEach { perf ->
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${perf.characterName} — ${perf.emotionalState}", color = CinemaGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("Facial Cue: ${perf.facialExpressionCue}", color = TextPrimary, fontSize = 10.sp)
                        Text("Body Blocking: ${perf.bodyLanguageBlocking}", color = TextSecondary, fontSize = 10.sp)
                        Text("Voice Cue: ${perf.voiceDirectionCue}", color = TextSecondary, fontSize = 10.sp)
                        Text("Reaction: ${perf.reactionCue}", color = CyberCyan, fontSize = 10.sp)
                        Text(perf.consistencyDisclosure, color = KineOrange, fontSize = 9.sp)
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
            title = { Text("Edit Shot S${shot.sceneNumber}.${shot.shotNumber}") },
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
                            fps = fpsText.toIntOrNull() ?: 24,
                            note = note
                        )
                        editingShot = null
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("Save Shot") }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingShot = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("Cancel") }
            }
        )
    }
}

@Composable
internal fun RegenerationAndVersionsTab(
    viewModel: CinemaStudioViewModel,
    scenes: List<ScreenplaySceneEntity>,
    pendingProposal: SceneRegenerationProposal?,
    revisionHistory: List<SceneRevisionHistoryEntity>,
    isBusy: Boolean
) {
    var selectedScene by remember { mutableIntStateOf(scenes.firstOrNull()?.sceneNumber ?: 1) }
    var selectedGoal by remember { mutableStateOf(SceneImprovementGoal.BETTER_CINEMATOGRAPHY) }
    var compareTarget by remember { mutableStateOf<SceneRevisionHistoryEntity?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard(title = "INTELLIGENT SCENE REGENERATION (APPROVAL REQUIRED)") {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                scenes.forEach { sc ->
                    FilterChip(
                        selected = selectedScene == sc.sceneNumber,
                        onClick = { selectedScene = sc.sceneNumber },
                        label = { Text("Scene #${sc.sceneNumber}", fontSize = 11.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SceneImprovementGoal.values().forEach { goal ->
                    FilterChip(
                        selected = selectedGoal == goal,
                        onClick = { selectedGoal = goal },
                        label = { Text(goal.label, fontSize = 10.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
            Button(
                onClick = { viewModel.proposeSceneImprovement(selectedScene, selectedGoal) },
                enabled = !isBusy && scenes.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("p11_propose_regen_btn")
            ) {
                Text("Analyze & Propose Scene #$selectedScene Improvement", color = StudioBackground, fontWeight = FontWeight.Black)
            }
        }

        pendingProposal?.let { prop ->
            SectionCard(title = "PENDING DIFF PREVIEW — Scene #${prop.sceneNumber} (v${prop.versionNumber})") {
                Text("Preserved Character DNA: ${prop.preservedCharacterRefs.joinToString()}", color = CyberCyan, fontSize = 10.sp)
                Text("Preserved Location: ${prop.preservedLocationRef}", color = CyberCyan, fontSize = 10.sp)
                Text("BEFORE Action: ${prop.previousAction}", color = TextSecondary, fontSize = 10.sp)
                Text("PROPOSED Action: ${prop.proposedAction}", color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                Text("PROPOSED Prompt: ${prop.proposedPrompt}", color = CinemaGold, fontSize = 10.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.approveAndApplySceneRevision(prop.revisionId) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("p11_approve_regen_btn")
                    ) { Text("Approve & Apply", color = StudioBackground, fontWeight = FontWeight.Black) }
                    OutlinedButton(
                        onClick = { viewModel.rejectSceneRevision(prop.revisionId) },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                    ) { Text("Reject", color = AdyaElectricRed) }
                }
            }
        }

        SectionCard(title = "SCENE VERSION SNAPSHOTS (${revisionHistory.size})") {
            if (revisionHistory.isEmpty()) {
                Text("No revision snapshots yet. Propose an improvement above to compare versions safely.", color = TextSecondary, fontSize = 11.sp)
            } else {
                revisionHistory.forEach { rev ->
                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Scene #${rev.sceneNumber} v${rev.versionNumber} (${rev.improvementGoal})", color = CinemaGold, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                StatusPill(rev.status)
                            }
                            Text(rev.proposedAction.take(140), color = TextPrimary, fontSize = 10.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { compareTarget = rev },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) { Text("Compare Versions", fontSize = 10.sp) }
                                OutlinedButton(
                                    onClick = { viewModel.restoreSceneRevision(rev.revisionId, restoreToPreviousBaseline = false) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) { Text("Restore v${rev.versionNumber}", fontSize = 10.sp, color = CyberCyan) }
                            }
                        }
                    }
                }
            }
        }
    }

    compareTarget?.let { rev ->
        AlertDialog(
            onDismissRequest = { compareTarget = null },
            title = { Text("Compare Scene #${rev.sceneNumber} v${rev.versionNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Previous Baseline Action:", color = TextSecondary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Text(rev.previousActionSnapshot, fontSize = 10.sp)
                    Text("Proposed / Applied v${rev.versionNumber} Action:", color = NeonEmerald, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Text(rev.proposedAction, fontSize = 10.sp)
                    Text("Prompt Change:", color = CinemaGold, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Text(rev.proposedPrompt, fontSize = 10.sp)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.restoreSceneRevision(rev.revisionId, restoreToPreviousBaseline = true)
                        compareTarget = null
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("Restore Pre-Change Baseline") }
            },
            dismissButton = {
                TextButton(
                    onClick = { compareTarget = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("Close") }
            }
        )
    }
}

@Composable
internal fun MultilingualPromptStudioTab(
    viewModel: CinemaStudioViewModel,
    scenes: List<ScreenplaySceneEntity>,
    savedPrompts: List<CinematicPromptTemplateEntity>,
    isBusy: Boolean
) {
    val clipboard = LocalClipboardManager.current
    var selectedScene by remember { mutableIntStateOf(scenes.firstOrNull()?.sceneNumber ?: 1) }
    var selectedCategory by remember { mutableStateOf(PromptCategory.IMAGE_GENERATION) }
    var selectedLanguage by remember { mutableStateOf(PromptLanguage.ENGLISH) }
    var selectedProvider by remember { mutableStateOf("gemini-image-services") }
    var editingPrompt by remember { mutableStateOf<CinematicPromptTemplateEntity?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard(title = "CENTRALIZED PROMPT STUDIO (EN / HI / ODIA)") {
            Text("Prompt Category", color = TextSecondary, fontSize = 10.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PromptCategory.values().forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label, fontSize = 10.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
            Text("Language & Provider Target", color = TextSecondary, fontSize = 10.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PromptLanguage.values().forEach { lang ->
                    FilterChip(
                        selected = selectedLanguage == lang,
                        onClick = { selectedLanguage = lang },
                        label = { Text(lang.displayName, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
                listOf("gemini-image-services", "google-veo", "standalone-seedance-original").forEach { pid ->
                    FilterChip(
                        selected = selectedProvider == pid,
                        onClick = { selectedProvider = pid },
                        label = { Text(pid, fontSize = 10.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
            Button(
                onClick = { viewModel.generateMultilingualPrompt(selectedScene, selectedCategory, selectedLanguage, selectedProvider) },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("p11_generate_prompt_btn")
            ) { Text("Generate & Save Prompt Template", color = StudioBackground, fontWeight = FontWeight.Black) }
        }

        SectionCard(title = "SAVED PROMPT TEMPLATES (${savedPrompts.size})") {
            savedPrompts.forEach { prm ->
                Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(prm.title, color = CinemaGold, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Text(prm.capabilityNotes, color = CyberCyan, fontSize = 9.sp)
                        Text(prm.promptBody, color = TextPrimary, fontSize = 10.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { clipboard.setText(AnnotatedString(prm.promptBody)) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text("Copy", fontSize = 10.sp) }
                            OutlinedButton(
                                onClick = { editingPrompt = prm },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text("Edit", fontSize = 10.sp) }
                            OutlinedButton(
                                onClick = { viewModel.deleteSavedPrompt(prm.promptId) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text("Delete", fontSize = 10.sp, color = AdyaElectricRed) }
                        }
                    }
                }
            }
        }
    }

    editingPrompt?.let { prm ->
        var body by remember { mutableStateOf(prm.promptBody) }
        AlertDialog(
            onDismissRequest = { editingPrompt = null },
            title = { Text("Edit Prompt") },
            text = { OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Prompt Body") }) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateSavedPromptBody(prm, body)
                        editingPrompt = null
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingPrompt = null }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Cancel") }
            }
        )
    }
}

@Composable
internal fun QualityOptimizerAndContinuityTab(
    viewModel: CinemaStudioViewModel,
    qualityReport: CinematicQualityAnalysisReport?,
    optimizationReport: ProductionOptimizationReport?,
    continuityFindings: List<ContinuityTrackingFinding>
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { viewModel.runQualityAndMovieReview(null) },
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
            ) { Text("Quality Audit", color = StudioBackground, fontWeight = FontWeight.Black, fontSize = 11.sp) }
            Button(
                onClick = { viewModel.runProductionOptimization() },
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
            ) { Text("Optimize Plan", color = StudioBackground, fontWeight = FontWeight.Black, fontSize = 11.sp) }
        }

        qualityReport?.let { qc ->
            SectionCard(title = "CINEMATIC QUALITY ANALYZER (${qc.overallMeasurableScore}/100 Measurable)") {
                qc.dimensions.forEach { d ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(d.dimensionName, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = d.numericScoreOutOf100?.let { "$it/100" } ?: d.evaluationBasis,
                            color = if (d.numericScoreOutOf100 != null) NeonEmerald else KineOrange,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(d.summary, color = TextSecondary, fontSize = 10.sp)
                }
            }
        }

        optimizationReport?.let { opt ->
            SectionCard(title = "PRODUCTION OPTIMIZER (APPROVAL REQUIRED)") {
                Text("Recommended Scene Batch Order: ${opt.recommendedSceneOrder.joinToString(" -> ")}", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Reusable Characters: ${opt.reusableCharacters.joinToString()}", color = TextPrimary, fontSize = 10.sp)
                Text("Reusable Locations: ${opt.reusableLocations.joinToString().ifBlank { "None" }}", color = TextSecondary, fontSize = 10.sp)
                Text("Duplicate Assets Detected: ${opt.duplicateAssetsDetected}", color = CinemaGold, fontSize = 10.sp)
                Text("Provider Compatibility: ${opt.preferredProviderCompatibilityNote}", color = TextSecondary, fontSize = 10.sp)
                Text("Configured Pricing: ${opt.configuredPricingSummary}", color = TextSecondary, fontSize = 10.sp)
            }
        }

        SectionCard(title = "12-DIMENSION CONTINUITY TRACKING (${continuityFindings.size})") {
            continuityFindings.forEach { f ->
                Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${f.dimension.label} (S${f.fromSceneNumber}->S${f.toSceneNumber})", color = CinemaGold, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            StatusPill("${f.severity} | ${f.userDecision}")
                        }
                        Text(f.description, color = TextPrimary, fontSize = 10.sp)
                        Text("Fix: ${f.recommendedFix}", color = TextSecondary, fontSize = 10.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.resolveContinuityWarning(f, "APPROVED") },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text("Approve Continuity", fontSize = 10.sp, color = NeonEmerald) }
                            OutlinedButton(
                                onClick = { viewModel.resolveContinuityWarning(f, "DISMISSED") },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text("Dismiss", fontSize = 10.sp, color = TextSecondary) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CollaborationAndMovieReviewTab(
    viewModel: CinemaStudioViewModel,
    agents: List<CollaborativeAgentResult>,
    movieReview: AdvancedMovieReviewReport?
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { viewModel.coordinate16AiAgents() },
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
            ) { Text("Sync 16 Agents", color = StudioBackground, fontWeight = FontWeight.Black, fontSize = 11.sp) }
            Button(
                onClick = { viewModel.runQualityAndMovieReview(null) },
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
            ) { Text("Movie Review 2.0", color = StudioBackground, fontWeight = FontWeight.Black, fontSize = 11.sp) }
        }

        movieReview?.let { rev ->
            SectionCard(title = "ADVANCED MOVIE REVIEW (${rev.status})") {
                Text(rev.reviewScopeDisclosure, color = if (rev.hasVerifiedRenderedMp4) NeonEmerald else KineOrange, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("Story Coherence: ${rev.storyCoherence}", color = TextPrimary, fontSize = 10.sp)
                Text("Character Development: ${rev.characterDevelopment}", color = TextSecondary, fontSize = 10.sp)
                Text("Transitions: ${rev.sceneTransitions}", color = TextSecondary, fontSize = 10.sp)
                Text("Visual Consistency: ${rev.visualConsistency}", color = TextSecondary, fontSize = 10.sp)
                Text("Audio Balance: ${rev.audioBalance}", color = TextSecondary, fontSize = 10.sp)
                Text("Climax & Ending: ${rev.climax} | ${rev.ending}", color = TextSecondary, fontSize = 10.sp)
                Text("Verdict: ${rev.directorVerdict}", color = CinemaGold, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
        }

        SectionCard(title = "MULTI-MODEL 16-SPECIALIST COLLABORATION") {
            agents.forEach { ag ->
                Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(ag.role.roleTitle, color = CinemaGold, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            StatusPill(ag.backing.name)
                        }
                        Text(ag.backing.label, color = CyberCyan, fontSize = 9.sp)
                        Text(ag.outputSummary, color = TextPrimary, fontSize = 10.sp)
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
        color = StudioSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = {
            Text(title, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Black)
            content()
        })
    }
}

@Composable
private fun StatusPill(label: String) {
    val color = when {
        label.contains("LOCKED") || label.contains("ACCEPTED") || label.contains("APPROVED") || label.contains("LIVE") || label.contains("APPLIED") -> NeonEmerald
        label.contains("NOT_CONFIGURED") || label.contains("CRITICAL") || label.contains("REJECTED") -> AdyaElectricRed
        else -> CinemaGold
    }
    Surface(color = color.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
        Text(
            text = label,
            color = color,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
