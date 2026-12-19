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
import com.example.data.local.AudioCompositionAssetEntity
import com.example.music17.*
import com.example.ui.theme.*

@Composable
fun MssMusicComposerAndBgmTab(
    projectId: String,
    sceneNumber: Int,
    workspace: MusicSoundWorkspaceSnapshot,
    playingPath: String?,
    onGenerateMusic: (MusicGenerationRequest, String?) -> Unit,
    onGenerateBgm: (BgmThemePreset, Float, Int) -> Unit,
    onApproveAsset: (String) -> Unit,
    onTogglePreview: (String) -> Unit,
    onAddToTimeline: (Phase17AudioTrack, AudioCompositionAssetEntity) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(MusicCategoryPreset.HERO_INTRO) }
    var promptText by remember { mutableStateOf("Hero emerges through monsoon harbor storm with noble brass and bansuri motif.") }
    var instrumentsText by remember { mutableStateOf(selectedCategory.defaultInstruments) }
    var tempoBpm by remember { mutableIntStateOf(selectedCategory.baseTempoBpm) }
    var durationSec by remember { mutableIntStateOf(8) }
    var intensity by remember { mutableFloatStateOf(0.8f) }
    var selectedProvider by remember { mutableStateOf("local-dsp-synth") }
    var bgmTheme by remember { mutableStateOf(BgmThemePreset.HERO_THEME) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Module 1: Supreme AI Music Composer
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Module 1: Supreme AI Music Composer", color = CinemaGold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("14 Categories • Tempo/Instruments • Hindi/English/Odia • Original Royalty-Free DSP vs Cloud APIs", color = TextSecondary, fontSize = 11.sp)

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MusicCategoryPreset.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = {
                                selectedCategory = cat
                                instrumentsText = cat.defaultInstruments
                                tempoBpm = cat.baseTempoBpm
                            },
                            label = { Text(cat.label, fontSize = 11.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    label = { Text("Musical Score Prompt / Scene Mood") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                OutlinedTextField(
                    value = instrumentsText,
                    onValueChange = { instrumentsText = it },
                    label = { Text("Instruments & Cultural Influence (${workspace.activeLanguage})") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Tempo: $tempoBpm BPM", color = TextPrimary, fontSize = 12.sp)
                    Text("Intensity: ${(intensity * 100).toInt()}% • ${durationSec}s", color = CyberCyan, fontSize = 12.sp)
                }
                Slider(value = intensity, onValueChange = { intensity = it }, valueRange = 0.2f..1.0f)

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("local-dsp-synth", "suno-music", "udio-music").forEach { prov ->
                        FilterChip(
                            selected = selectedProvider == prov,
                            onClick = { selectedProvider = prov },
                            label = { Text(if (prov == "local-dsp-synth") "Local DSP Synth (Free)" else "$prov (Cloud)", fontSize = 11.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        onGenerateMusic(
                            MusicGenerationRequest(
                                projectId = projectId,
                                sceneNumber = sceneNumber,
                                title = "${selectedCategory.label} Score",
                                promptDescription = promptText,
                                category = selectedCategory,
                                durationSeconds = durationSec,
                                instruments = instrumentsText,
                                tempoBpm = tempoBpm,
                                intensityLevel = intensity,
                                language = workspace.activeLanguage,
                                providerId = selectedProvider,
                                paidApproved = workspace.paidGenerationApproved
                            ),
                            null
                        )
                    },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("mss_generate_music_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = StudioBackground)
                ) {
                    Icon(Icons.Default.MusicNote, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Compose Original Score", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Module 2: Cinematic BGM Themes
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Module 2: Cinematic Background Music Engine", color = NeonEmerald, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BgmThemePreset.entries.forEach { t ->
                        FilterChip(
                            selected = bgmTheme == t,
                            onClick = { bgmTheme = t },
                            label = { Text(t.label, fontSize = 11.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
                Button(
                    onClick = { onGenerateBgm(bgmTheme, intensity, 8) },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("mss_generate_bgm_btn")
                ) {
                    Text("Generate & Save ${bgmTheme.label} for Scene $sceneNumber")
                }
            }
        }

        // Recent Composed Music & BGM Cards with Preview / Regen / Approve / Timeline
        val scores = workspace.assets.filter { it.category == "GENERATED_MUSIC" || it.category == "BGM_SCORE" }
        if (scores.isNotEmpty()) {
            Surface(
                color = StudioSurfaceVariant,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Generated Scores & Versions (${scores.size})", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    scores.take(6).forEach { asset ->
                        MssAudioAssetQuickRow(
                            asset = asset,
                            isPlaying = playingPath == asset.filePath && playingPath != null,
                            onPlayToggle = { asset.filePath?.let(onTogglePreview) },
                            onApprove = { onApproveAsset(asset.assetId) },
                            onRegenerate = {
                                onGenerateMusic(
                                    MusicGenerationRequest(
                                        projectId = projectId,
                                        sceneNumber = asset.sceneNumber,
                                        title = asset.title,
                                        promptDescription = asset.promptOrDescription,
                                        category = selectedCategory,
                                        durationSeconds = (asset.durationMs / 1000L).toInt().coerceIn(2, 30),
                                        instruments = asset.instruments,
                                        tempoBpm = asset.tempoBpm.coerceAtLeast(60),
                                        intensityLevel = asset.intensityLevel,
                                        language = asset.language,
                                        providerId = "local-dsp-synth"
                                    ),
                                    asset.assetId
                                )
                            },
                            onAddToTimeline = { onAddToTimeline(Phase17AudioTrack.BACKGROUND_MUSIC, asset) }
                        )
                    }
                }
            }
        }

        // Module 10: Music Transition Intelligence
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Module 10: Music Transition Intelligence", color = CinemaGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                if (workspace.transitionRecommendations.isEmpty()) {
                    Text("Add Screenplay scenes to compute cross-scene fade, escalation, climax & silence transitions.", color = TextMuted, fontSize = 11.sp)
                } else {
                    workspace.transitionRecommendations.forEach { rec ->
                        Text(
                            "Scene ${rec.fromSceneNumber} → ${rec.toSceneNumber}: ${rec.transitionType.label} (${rec.suggestedLeadInMs}ms)",
                            color = CyberCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(rec.rationale, color = TextSecondary, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun MssSfxEnvironmentActionTab(
    sceneNumber: Int,
    workspace: MusicSoundWorkspaceSnapshot,
    playingPath: String?,
    onGenerateSfx: (SfxTypePreset, Float) -> Unit,
    onGenerateEnv: (EnvironmentAmbiencePreset, Float) -> Unit,
    onGenerateActionCue: (ActionSoundPreset, Long, Float) -> Unit,
    onSaveCharacterAudioIdentity: (String, String, String, Float) -> Unit,
    onTogglePreview: (String) -> Unit,
    onAddToTimeline: (Phase17AudioTrack, AudioCompositionAssetEntity) -> Unit
) {
    var selectedSfx by remember { mutableStateOf(SfxTypePreset.FOOTSTEPS) }
    var selectedEnv by remember { mutableStateOf(EnvironmentAmbiencePreset.STORM) }
    var selectedAction by remember { mutableStateOf(ActionSoundPreset.FIGHT_CHOREOGRAPHY) }
    var actionOffsetMs by remember { mutableStateOf("1200") }
    var intensity by remember { mutableFloatStateOf(0.85f) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Module 3: 17 Sound Effects Studio
        Surface(color = StudioSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, StudioCardBorder)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Module 3: Advanced Sound Effects Studio (17 Categories)", color = AdyaNeonOrange, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SfxTypePreset.entries.forEach { sfx ->
                        FilterChip(
                            selected = selectedSfx == sfx,
                            onClick = { selectedSfx = sfx },
                            label = { Text(sfx.label, fontSize = 11.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
                Button(
                    onClick = { onGenerateSfx(selectedSfx, intensity) },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("mss_generate_sfx_btn")
                ) {
                    Text("Synthesize ${selectedSfx.label} (${selectedSfx.defaultDurationMs}ms WAV)")
                }
            }
        }

        // Module 4: 13 Environmental Ambience Presets
        Surface(color = StudioSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, StudioCardBorder)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Module 4: Cinematic Environmental Audio (13 Presets)", color = CyberCyan, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EnvironmentAmbiencePreset.entries.forEach { env ->
                        FilterChip(
                            selected = selectedEnv == env,
                            onClick = { selectedEnv = env },
                            label = { Text(env.label, fontSize = 11.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
                Button(
                    onClick = { onGenerateEnv(selectedEnv, 0.65f) },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("mss_generate_env_btn")
                ) {
                    Text("Create ${selectedEnv.label} Bed for Scene $sceneNumber")
                }
            }
        }

        // Module 5: 9 Action Sound Design Presets
        Surface(color = StudioSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, StudioCardBorder)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Module 5: Action Sound Design Timeline Placement", color = CinemaGold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ActionSoundPreset.entries.forEach { act ->
                        FilterChip(
                            selected = selectedAction == act,
                            onClick = { selectedAction = act },
                            label = { Text(act.label, fontSize = 11.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = actionOffsetMs,
                    onValueChange = { actionOffsetMs = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Timeline Offset (ms)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Button(
                    onClick = { onGenerateActionCue(selectedAction, actionOffsetMs.toLongOrNull() ?: 0L, intensity) },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Generate & Place Action FX on Timeline")
                }
            }
        }

        // Module 6: Character Audio Identity
        Surface(color = StudioSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, StudioCardBorder)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Module 6: Character Audio Identity & Motifs", color = NeonEmerald, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                if (workspace.characters.isEmpty()) {
                    Text("Create characters in Character DNA Studio to bind Hero/Heroine/Villain themes & entrance SFX.", color = TextMuted, fontSize = 11.sp)
                } else {
                    workspace.characters.forEach { ch ->
                        val identity = workspace.characterAudioIdentities.find { it.characterId == ch.characterId }
                        Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${ch.characterName} (${ch.role})", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text(
                                        identity?.motifSignature ?: "No audio identity motif linked yet",
                                        color = if (identity != null) CyberCyan else TextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                                Button(
                                    onClick = {
                                        onSaveCharacterAudioIdentity(
                                            ch.characterId,
                                            "${ch.characterName} ${ch.role} Signature Motif",
                                            "Horns, Strings & Dhol",
                                            0.82f
                                        )
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(if (identity == null) "Bind Motif" else "Refresh", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        val fxAssets = workspace.assets.filter { it.category in setOf("SFX", "ENVIRONMENTAL_AUDIO", "ACTION_SFX", "FOLEY") }
        if (fxAssets.isNotEmpty()) {
            Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(12.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Generated SFX & Ambience Stems (${fxAssets.size})", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    fxAssets.take(6).forEach { asset ->
                        MssAudioAssetQuickRow(
                            asset = asset,
                            isPlaying = playingPath == asset.filePath && playingPath != null,
                            onPlayToggle = { asset.filePath?.let(onTogglePreview) },
                            onApprove = null,
                            onRegenerate = null,
                            onAddToTimeline = {
                                val track = when (asset.category) {
                                    "ENVIRONMENTAL_AUDIO" -> Phase17AudioTrack.ENVIRONMENTAL_AMBIENCE
                                    "FOLEY" -> Phase17AudioTrack.FOLEY
                                    else -> Phase17AudioTrack.SOUND_EFFECTS
                                }
                                onAddToTimeline(track, asset)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MssAudioAssetQuickRow(
    asset: AudioCompositionAssetEntity,
    isPlaying: Boolean,
    onPlayToggle: () -> Unit,
    onApprove: (() -> Unit)?,
    onRegenerate: (() -> Unit)?,
    onAddToTimeline: () -> Unit
) {
    Surface(
        color = StudioBackground,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (asset.isApproved) NeonEmerald.copy(alpha = 0.5f) else StudioCardBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${asset.title} (v${asset.versionNumber})", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(asset.providerStatus, color = CyberCyan, fontSize = 10.sp)
            }
            Text("${asset.durationMs}ms • ${asset.format} • License: ${asset.licenseType}", color = TextMuted, fontSize = 10.sp)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = onPlayToggle, enabled = asset.filePath != null, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                    Icon(if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = "Preview Audio", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isPlaying) "Stop" else "Preview", fontSize = 11.sp)
                }
                OutlinedButton(onClick = onAddToTimeline, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                    Text("+ Timeline", fontSize = 11.sp)
                }
                if (onRegenerate != null) {
                    OutlinedButton(onClick = onRegenerate, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                        Text("Regen v${asset.versionNumber + 1}", fontSize = 11.sp)
                    }
                }
                if (onApprove != null && !asset.isApproved) {
                    Button(onClick = onApprove, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                        Text("Approve", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
