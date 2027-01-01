package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.example.audio24.*
import com.example.ui.theme.*
import java.io.File

@Composable
fun Phase24VoiceStudioTab(
    state: Phase24UiState,
    viewModel: Phase24AudioViewModel
) {
    var pendingImportDialogueId by remember { mutableStateOf<String?>(null) }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val targetId = pendingImportDialogueId
        pendingImportDialogueId = null
        if (uri != null && targetId != null) {
            viewModel.importAudioForDialogue(targetId, uri)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
            .testTag("phase24_voice_list"),
        contentPadding = PaddingValues(bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Hindi / English / Odia Language & Character Voice Profile Builder
        item {
            Phase24SectionCard(
                title = "HINDI AI VOICE STUDIO & CHARACTER PROFILES",
                subtitle = "Create, approve, and reuse consistent character voices across scenes (Hindi, English, Odia)."
            ) {
                Text("Language Selection", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AudioLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = state.selectedLanguage == lang,
                            onClick = { viewModel.selectLanguage(lang) },
                            label = { Text("${lang.displayName} (${lang.nativeLabel})", fontSize = 11.sp) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("phase24_lang_${lang.name.lowercase()}")
                        )
                    }
                }

                Text("Character Voice Archetype", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VoiceCharacterArchetype.entries.forEach { arch ->
                        FilterChip(
                            selected = state.selectedArchetype == arch,
                            onClick = { viewModel.selectArchetype(arch) },
                            label = { Text(arch.displayName, fontSize = 11.sp) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("phase24_archetype_${arch.name.lowercase()}")
                        )
                    }
                }

                Text("Voice Emotion Controls", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VoiceEmotion.entries.forEach { emo ->
                        FilterChip(
                            selected = state.selectedEmotion == emo,
                            onClick = { viewModel.selectEmotion(emo) },
                            label = { Text(emo.displayName, fontSize = 11.sp) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("phase24_emotion_${emo.name.lowercase()}")
                        )
                    }
                }

                OutlinedTextField(
                    value = state.characterNameDraft,
                    onValueChange = viewModel::updateCharacterNameDraft,
                    label = { Text("Character Name (e.g. Vikram, Meera, Kaal)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase24_character_name_input")
                )

                OutlinedTextField(
                    value = state.timbreDraft,
                    onValueChange = viewModel::updateTimbreDraft,
                    label = { Text("Vocal Timbre & Cadence Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pitch: ${"%.2f".format(state.pitchDraft)}x", color = TextSecondary, fontSize = 11.sp)
                        Slider(
                            value = state.pitchDraft,
                            onValueChange = viewModel::updatePitchDraft,
                            valueRange = 0.5f..1.8f
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Speed: ${"%.2f".format(state.speedDraft)}x", color = TextSecondary, fontSize = 11.sp)
                        Slider(
                            value = state.speedDraft,
                            onValueChange = viewModel::updateSpeedDraft,
                            valueRange = 0.5f..1.8f
                        )
                    }
                }

                Button(
                    onClick = { viewModel.saveCharacterVoiceProfile() },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("phase24_save_voice_profile_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, tint = DeepCharcoal, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Character Voice Profile", color = DeepCharcoal, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 2. Saved Voice Profiles + Approval + Version History + Cloning Consent Guard
        item {
            Phase24SectionCard(
                title = "CHARACTER VOICE CONSISTENCY (${state.voiceProfiles.size})",
                subtitle = "Approved profiles are automatically locked to character dialogues across scenes."
            ) {
                if (state.voiceProfiles.isEmpty()) {
                    Text(
                        text = "No voice profiles saved yet. Create Hero, Heroine, Villain, or Supporting profiles above.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                } else {
                    state.voiceProfiles.forEach { profile ->
                        val versions = state.voiceProfileVersions.filter { it.profileId == profile.profileId }
                        val isSelected = state.selectedProfileId == profile.profileId
                        Surface(
                            color = if (isSelected) CharcoalElevated else StudioSurfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (isSelected) CinemaGold else StudioCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${profile.characterName} • ${profile.archetype} (v${profile.currentVersion})",
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = "${profile.language} • ${profile.defaultEmotion} • Pitch ${"%.2f".format(profile.pitch)}x • Speed ${"%.2f".format(profile.speakingSpeed)}x",
                                            color = CyberCyan,
                                            fontSize = 11.sp
                                        )
                                    }
                                    AssistChip(
                                        onClick = { viewModel.selectVoiceProfile(profile.profileId) },
                                        label = {
                                            Text(
                                                if (profile.isApproved) "APPROVED" else if (isSelected) "SELECTED" else "SELECT",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }

                                Text(
                                    text = "Cloning: ${if (profile.voiceCloningConsentGranted) "Consent verified (${profile.voiceCloningOwnerName})" else "Disabled (requires authorized provider + owner consent)"}",
                                    color = if (profile.voiceCloningConsentGranted) NeonEmerald else TextSecondary,
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "Version history: ${versions.size} snapshot(s)",
                                    color = TextSecondary,
                                    fontSize = 10.sp
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (!profile.isApproved) {
                                        OutlinedButton(
                                            onClick = { viewModel.approveVoiceProfile(profile.profileId) },
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("phase24_approve_profile_${profile.characterId}")
                                        ) {
                                            Text("Approve Profile", color = NeonEmerald, fontSize = 11.sp)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.openVoiceCloningConsentDialog(profile.profileId) },
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("phase24_cloning_gate_${profile.characterId}")
                                    ) {
                                        Text("Voice Cloning Consent", color = CinemaGold, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Dialogue Editor & Character-to-Dialogue Mapping
        item {
            val activeProfile = state.voiceProfiles.firstOrNull { it.profileId == state.selectedProfileId }
            Phase24SectionCard(
                title = "SCENE ${state.selectedSceneNumber} DIALOGUE EDITOR",
                subtitle = activeProfile?.let {
                    "Mapped to ${it.characterName} (${it.language} • v${it.currentVersion})"
                } ?: "Select or create a character profile above to map dialogue."
            ) {
                OutlinedTextField(
                    value = state.dialogueTextDraft,
                    onValueChange = viewModel::updateDialogueTextDraft,
                    label = { Text("Dialogue Text (${state.selectedLanguage.displayName})") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase24_dialogue_text_input")
                )
                OutlinedTextField(
                    value = state.dialogueDeliveryDraft,
                    onValueChange = viewModel::updateDialogueDeliveryDraft,
                    label = { Text("Acting & Delivery Notes (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { viewModel.saveDialogueLine() },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("phase24_add_dialogue_button")
                ) {
                    Icon(Icons.Default.AddComment, contentDescription = null, tint = DeepCharcoal, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Map Dialogue to Scene ${state.selectedSceneNumber}", color = DeepCharcoal, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 4. Persisted Dialogue Lines with Honest Playback, Import, Cloud Paid Request, and Real-Audio-Only Export
        items(state.dialogueMappings, key = { it.mappingId }) { line ->
            val lineAudioPath = line.audioFilePath
            val hasVerifiedAudio = !lineAudioPath.isNullOrBlank() && File(lineAudioPath).exists()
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
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "S${line.sceneNumber} #${line.speakingOrder} • ${line.characterName} (v${line.voiceProfileVersion})",
                            color = CinemaGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${line.language} • ${line.emotion} • ${line.audioStatus}",
                            color = if (hasVerifiedAudio) NeonEmerald else TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(line.dialogueText, color = TextPrimary, fontSize = 13.sp)
                    Text(
                        text = "Delivery: ${line.deliveryNotes} • ${line.durationMs}ms",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.synthesizeLocalTtsForDialogue(line.mappingId) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Local TTS", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                pendingImportDialogueId = line.mappingId
                                audioPicker.launch(arrayOf("audio/*"))
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Import Audio", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.requestPaidCloudJob(
                                    jobType = Phase24AudioJobType.VOICE_SYNTHESIS,
                                    providerId = OpenAiTtsProxyAdapter.PROVIDER_ID,
                                    targetEntityId = line.mappingId
                                )
                            },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("phase24_cloud_tts_${line.mappingId}")
                        ) {
                            Icon(Icons.Default.Cloud, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Cloud TTS", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.addItemToAudioTimeline(
                                    trackType = AudioTrackType.DIALOGUE,
                                    title = "${line.characterName}: ${line.dialogueText.take(24)}",
                                    sourceAudioPath = line.audioFilePath,
                                    linkedEntityId = line.mappingId,
                                    startOffsetMs = line.startOffsetMs,
                                    durationMs = line.durationMs
                                )
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("+ Timeline", fontSize = 11.sp)
                        }
                        if (hasVerifiedAudio) {
                            Button(
                                onClick = { viewModel.previewAudioFile(line.audioFilePath, "${line.characterName} (${line.language})") },
                                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = DeepCharcoal, modifier = Modifier.size(16.dp))
                                Text("Play", color = DeepCharcoal, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { viewModel.exportDialogueAudio(line.mappingId) },
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, tint = DeepCharcoal, modifier = Modifier.size(16.dp))
                                Text("Export", color = DeepCharcoal, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Phase24MusicComposerTab(
    state: Phase24UiState,
    viewModel: Phase24AudioViewModel
) {
    var pendingMusicPlanId by remember { mutableStateOf<String?>(null) }
    val musicPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val planId = pendingMusicPlanId
        pendingMusicPlanId = null
        if (uri != null && planId != null) {
            viewModel.importLicensedMusicForPlan(planId, uri)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
            .testTag("phase24_music_list"),
        contentPadding = PaddingValues(bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Phase24SectionCard(
                title = "AI MUSIC COMPOSER — SCENE ${state.selectedSceneNumber}",
                subtitle = "Plan scene background music across 8 cinematic categories. Actual cloud music generation runs only via a configured authorized provider."
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CinematicMusicCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = state.selectedMusicCategory == cat,
                            onClick = { viewModel.selectMusicCategory(cat) },
                            label = { Text(cat.displayName, fontSize = 11.sp) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("phase24_music_cat_${cat.name.lowercase()}")
                        )
                    }
                }
                Text(
                    text = "Instrumentation: ${state.selectedMusicCategory.instrumentationHint} (${state.musicTempoBpmDraft} BPM)",
                    color = CyberCyan,
                    fontSize = 11.sp
                )
                OutlinedTextField(
                    value = state.musicTitleDraft,
                    onValueChange = viewModel::updateMusicTitleDraft,
                    label = { Text("Music Cue Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("phase24_music_title_input")
                )
                OutlinedTextField(
                    value = state.musicPromptDraft,
                    onValueChange = viewModel::updateMusicPromptDraft,
                    label = { Text("Scene Mood & Orchestration Direction") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Duration: ${state.musicDurationSecDraft}s • Intensity: ${(state.musicIntensityDraft * 100).toInt()}%", color = TextSecondary, fontSize = 11.sp)
                Slider(
                    value = state.musicDurationSecDraft.toFloat(),
                    onValueChange = { viewModel.updateMusicDurationDraft(it.toInt()) },
                    valueRange = 10f..180f
                )
                Slider(
                    value = state.musicIntensityDraft,
                    onValueChange = viewModel::updateMusicIntensityDraft,
                    valueRange = 0.1f..1.0f
                )
                Button(
                    onClick = { viewModel.saveMusicPlan() },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("phase24_save_music_plan_button")
                ) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = DeepCharcoal, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Scene Music Plan", color = DeepCharcoal, fontWeight = FontWeight.Bold)
                }
            }
        }

        items(state.musicPlans, key = { it.planId }) { plan ->
            val planAudioPath = plan.audioFilePath
            val hasRealAudio = !planAudioPath.isNullOrBlank() && File(planAudioPath).exists()
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("S${plan.sceneNumber} • ${plan.title}", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(plan.status, color = if (hasRealAudio) NeonEmerald else CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("${plan.category} • ${plan.durationSeconds}s • Intensity ${(plan.intensity * 100).toInt()}% • ${plan.tempoBpm} BPM", color = CyberCyan, fontSize = 11.sp)
                    Text(plan.moodPrompt, color = TextSecondary, fontSize = 11.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                pendingMusicPlanId = plan.planId
                                musicPicker.launch(arrayOf("audio/*"))
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Import Licensed Music", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.requestPaidCloudJob(
                                    jobType = Phase24AudioJobType.MUSIC_GENERATION,
                                    providerId = AuthorizedMusicProxyAdapter.PROVIDER_ID,
                                    targetEntityId = plan.planId
                                )
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Generate (Authorized API)", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.addItemToAudioTimeline(
                                    trackType = AudioTrackType.BACKGROUND_MUSIC,
                                    title = plan.title,
                                    sourceAudioPath = plan.audioFilePath,
                                    linkedEntityId = plan.planId,
                                    durationMs = plan.durationSeconds * 1000L
                                )
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("+ Music Track", fontSize = 11.sp)
                        }
                        if (hasRealAudio) {
                            Button(
                                onClick = { viewModel.previewAudioFile(plan.audioFilePath, plan.title) },
                                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Play", color = DeepCharcoal, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        // Character Theme & Recurring Musical Motifs
        item {
            Phase24SectionCard(
                title = "CHARACTER THEMES & RECURRING MUSICAL MOTIFS (${state.characterMotifs.size})",
                subtitle = "Assign signature lead instruments and keys that recur across character appearances."
            ) {
                OutlinedTextField(
                    value = state.motifCharacterNameDraft,
                    onValueChange = viewModel::updateMotifCharacterDraft,
                    label = { Text("Character Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.motifThemeTitleDraft,
                    onValueChange = viewModel::updateMotifThemeDraft,
                    label = { Text("Theme / Motif Title (e.g. Vikram's Resolve)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.motifInstrumentDraft,
                        onValueChange = viewModel::updateMotifInstrumentDraft,
                        label = { Text("Lead Instrument") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = state.motifKeySignatureDraft,
                        onValueChange = viewModel::updateMotifKeyDraft,
                        label = { Text("Key") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }
                OutlinedTextField(
                    value = state.motifScenesCsvDraft,
                    onValueChange = viewModel::updateMotifScenesDraft,
                    label = { Text("Recurring Scenes (e.g. 1, 4, 8)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { viewModel.saveCharacterMotif() },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("phase24_save_motif_button")
                ) {
                    Text("Save Character Musical Motif", color = DeepCharcoal, fontWeight = FontWeight.Bold)
                }

                state.characterMotifs.forEach { motif ->
                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${motif.characterName} — ${motif.themeTitle}", color = CinemaGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("${motif.category} • ${motif.leadInstrument} • Key: ${motif.keySignature} • Scenes: ${motif.recurringScenesCsv}", color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Phase24SoundDesignTab(
    state: Phase24UiState,
    viewModel: Phase24AudioViewModel
) {
    var pendingSfxCueId by remember { mutableStateOf<String?>(null) }
    val sfxPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val cueId = pendingSfxCueId
        pendingSfxCueId = null
        if (uri != null && cueId != null) {
            viewModel.importLicensedAudioForCue(cueId, uri)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
            .testTag("phase24_sfx_list"),
        contentPadding = PaddingValues(bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Phase24SectionCard(
                title = "CINEMATIC SOUND DESIGN & AMBIENCE",
                subtitle = "Plan sound effects and scene ambience across 10 categories, and import licensed audio assets. Never generates fake audio files."
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SoundEffectCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = state.selectedSfxCategory == cat,
                            onClick = { viewModel.selectSfxCategory(cat) },
                            label = { Text(cat.displayName, fontSize = 11.sp) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("phase24_sfx_cat_${cat.name.lowercase()}")
                        )
                    }
                }
                OutlinedTextField(
                    value = state.sfxTitleDraft,
                    onValueChange = viewModel::updateSfxTitleDraft,
                    label = { Text("Sound Cue Title (e.g. Heavy Monsoon Rain, Heavy Footsteps)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("phase24_sfx_title_input")
                )
                OutlinedTextField(
                    value = state.sfxLicenseDraft,
                    onValueChange = viewModel::updateSfxLicenseDraft,
                    label = { Text("License / Source Attribution (for imported assets)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Scene Ambience Layer (Ambient Track)", color = TextPrimary, fontSize = 12.sp)
                    Switch(
                        checked = state.sfxIsAmbienceDraft,
                        onCheckedChange = viewModel::updateSfxIsAmbienceDraft
                    )
                }
                Text("Start Placement: ${state.sfxStartMsDraft}ms • Volume: ${(state.sfxVolumeDraft * 100).toInt()}%", color = TextSecondary, fontSize = 11.sp)
                Slider(
                    value = state.sfxStartMsDraft.toFloat(),
                    onValueChange = { viewModel.updateSfxStartMsDraft(it.toLong()) },
                    valueRange = 0f..60_000f
                )
                Slider(
                    value = state.sfxVolumeDraft,
                    onValueChange = viewModel::updateSfxVolumeDraft,
                    valueRange = 0f..1.5f
                )
                Button(
                    onClick = { viewModel.saveSoundCue() },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("phase24_save_sfx_button")
                ) {
                    Icon(Icons.Default.SurroundSound, contentDescription = null, tint = DeepCharcoal, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Sound Cue to Scene ${state.selectedSceneNumber}", color = DeepCharcoal, fontWeight = FontWeight.Bold)
                }
            }
        }

        items(state.soundCues, key = { it.cueId }) { cue ->
            val cueAudioPath = cue.importedAudioPath
            val hasRealAudio = !cueAudioPath.isNullOrBlank() && File(cueAudioPath).exists()
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = "S${cue.sceneNumber} • ${cue.title} (${cue.category})",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = if (hasRealAudio) "VERIFIED ${cue.verifiedAudioFormat}" else "NO AUDIO FILE",
                            color = if (hasRealAudio) NeonEmerald else TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "${if (cue.isAmbience) "Ambience" else "SFX"} • Start ${cue.placementStartMs}ms • Vol ${(cue.volume * 100).toInt()}%${if (cue.isMuted) " [MUTED]" else ""}",
                        color = CyberCyan,
                        fontSize = 11.sp
                    )
                    if (cue.licenseAttribution.isNotBlank()) {
                        Text("License: ${cue.licenseAttribution}", color = TextSecondary, fontSize = 10.sp)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                pendingSfxCueId = cue.cueId
                                sfxPicker.launch(arrayOf("audio/*"))
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Import Licensed Audio", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.updateSoundCueVolumeOrMute(
                                    cueId = cue.cueId,
                                    placementStartMs = cue.placementStartMs,
                                    volume = cue.volume,
                                    isMuted = !cue.isMuted
                                )
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(if (cue.isMuted) "Unmute" else "Mute", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.addItemToAudioTimeline(
                                    trackType = if (cue.isAmbience) AudioTrackType.AMBIENT_SOUND else AudioTrackType.SOUND_EFFECTS,
                                    title = cue.title,
                                    sourceAudioPath = cue.importedAudioPath,
                                    linkedEntityId = cue.cueId,
                                    startOffsetMs = cue.placementStartMs,
                                    durationMs = cue.durationMs
                                )
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("+ Timeline", fontSize = 11.sp)
                        }
                        if (hasRealAudio) {
                            Button(
                                onClick = { viewModel.previewAudioFile(cue.importedAudioPath, cue.title) },
                                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Play", color = DeepCharcoal, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Phase24SectionCard(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = CinemaGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp
                )
                Text(
                    text = subtitle,
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
            content()
        }
    }
}
