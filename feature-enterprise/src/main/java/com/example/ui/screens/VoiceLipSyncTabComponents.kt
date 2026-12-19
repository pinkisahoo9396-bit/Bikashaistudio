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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.*
import com.example.director.VerifiedProviderStatus
import com.example.ui.theme.*
import com.example.voice16.*

@Composable
fun VlsSectionCard(
    title: String,
    icon: ImageVector,
    badge: String? = null,
    badgeColor: Color = CyberCyan,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(icon, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(18.dp))
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                badge?.let {
                    Surface(
                        color = badgeColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = it,
                            color = badgeColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            content()
        }
    }
}

@Composable
fun vlsFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = CinemaGold,
    unfocusedBorderColor = StudioCardBorder,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = CinemaGold,
    unfocusedLabelColor = TextMuted
)

@Composable
fun VlsDialogueDirectorTab(
    projectId: String,
    sceneNumber: Int,
    workspace: VoiceLipSyncWorkspaceSnapshot,
    multilingualPreview: DialogueMultilingualAdaptationResult?,
    onGenerateDialogue: (DialogueGenerationRequest) -> Unit,
    onEditOrApproveLine: (lineId: String, newText: String, approve: Boolean) -> Unit,
    onRegenerateLine: (lineId: String, emotion: ActingEmotion) -> Unit,
    onPreviewAdaptation: (lineId: String, targetLanguage: String) -> Unit,
    onApplyAdaptation: (lineId: String, targetLanguage: String, text: String, approved: Boolean) -> Unit
) {
    var situation by remember { mutableStateOf("Hero and heroine confront an urgent choice at the harbor before the storm breaks.") }
    var genre by remember { mutableStateOf("Action Drama") }
    var language by remember { mutableStateOf("Hindi") }
    var deliveryStyle by remember { mutableStateOf("Natural Cinematic") }
    var selectedEmotion by remember { mutableStateOf(ActingEmotion.DETERMINATION) }
    var adaptTargetLang by remember { mutableStateOf("Odia") }
    var adaptApproved by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VlsSectionCard(
            title = "Module 1: Supreme AI Dialogue Director",
            icon = Icons.Default.RecordVoiceOver,
            badge = "Hindi • English • Odia"
        ) {
            OutlinedTextField(
                value = situation,
                onValueChange = { situation = it },
                label = { Text("Scene Situation & Subtext") },
                minLines = 2,
                colors = vlsFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("vls_scene_situation_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = genre,
                    onValueChange = { genre = it },
                    label = { Text("Genre") },
                    singleLine = true,
                    colors = vlsFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = deliveryStyle,
                    onValueChange = { deliveryStyle = it },
                    label = { Text("Delivery Style") },
                    singleLine = true,
                    colors = vlsFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Hindi", "English", "Odia").forEach { lang ->
                    FilterChip(
                        selected = language == lang,
                        onClick = { language = lang },
                        label = { Text(lang, fontSize = 11.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ActingEmotion.entries.take(6).forEach { em ->
                    FilterChip(
                        selected = selectedEmotion == em,
                        onClick = { selectedEmotion = em },
                        label = { Text(em.label, fontSize = 10.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
            Button(
                onClick = {
                    onGenerateDialogue(
                        DialogueGenerationRequest(
                            projectId = projectId,
                            sceneNumber = sceneNumber,
                            sceneSituation = situation,
                            genre = genre,
                            language = language,
                            deliveryStyle = deliveryStyle,
                            emotion = selectedEmotion,
                            characterIds = workspace.characters.map { it.characterId }
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground),
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("vls_generate_dialogue_btn")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Generate Multi-Character Scene Dialogue", fontWeight = FontWeight.Bold)
            }
        }

        val sceneLines = workspace.dialogueLines.filter { it.sceneNumber == sceneNumber }
        VlsSectionCard(
            title = "Scene #$sceneNumber Dialogue Script & Approval (${sceneLines.size})",
            icon = Icons.Default.Forum
        ) {
            if (sceneLines.isEmpty()) {
                Text(
                    "No dialogue lines in Scene #$sceneNumber yet. Ensure Character profiles exist, then generate.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
            sceneLines.forEach { line ->
                var editText by remember(line.lineId, line.versionNumber) { mutableStateOf(line.primaryText) }
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "#${line.speakingOrder} ${line.characterName} (${line.language}) • v${line.versionNumber}",
                                color = CinemaGold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                line.approvalStatus,
                                color = if (line.approvalStatus == "APPROVED") NeonEmerald else TextMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            "Listening: ${line.listeningCharacterName} | Timing: ${line.startTimeMs}–${line.endTimeMs}ms | Audio: ${line.audioStatus}",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                        OutlinedTextField(
                            value = editText,
                            onValueChange = { editText = it },
                            colors = vlsFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onEditOrApproveLine(line.lineId, editText, false) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text("Save Edit", fontSize = 11.sp) }
                            Button(
                                onClick = { onEditOrApproveLine(line.lineId, editText, true) },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = StudioBackground),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text("Approve", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            OutlinedButton(
                                onClick = { onRegenerateLine(line.lineId, selectedEmotion) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text("Regenerate", fontSize = 11.sp) }
                            OutlinedButton(
                                onClick = { onPreviewAdaptation(line.lineId, adaptTargetLang) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text("Adapt -> $adaptTargetLang", fontSize = 11.sp) }
                        }
                    }
                }
            }
        }

        // Module 11: Multilingual Adaptation Preview
        VlsSectionCard(
            title = "Module 11: Multilingual Translation vs Cultural Adaptation",
            icon = Icons.Default.Translate
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Hindi", "English", "Odia").forEach { lang ->
                    FilterChip(
                        selected = adaptTargetLang == lang,
                        onClick = { adaptTargetLang = lang },
                        label = { Text("Target: $lang", fontSize = 11.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
            if (multilingualPreview == null) {
                Text(
                    "Tap 'Adapt -> $adaptTargetLang' on any line above to inspect Literal Translation vs Cultural Adaptation before replacing.",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            } else {
                Text("Source: ${multilingualPreview.sourceLanguage} -> ${multilingualPreview.targetLanguage} (${multilingualPreview.aiSource})", color = CyberCyan, fontSize = 11.sp)
                Text("Literal Translation: ${multilingualPreview.literalTranslation}", color = TextSecondary, fontSize = 11.sp)
                Text("Cultural Adaptation: ${multilingualPreview.culturalAdaptation}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = adaptApproved,
                        onCheckedChange = { adaptApproved = it },
                        modifier = Modifier.testTag("vls_adapt_approve_checkbox")
                    )
                    Text("Approve replacing original dialogue line (preserves prior version)", color = TextSecondary, fontSize = 11.sp)
                }
                Button(
                    onClick = {
                        onApplyAdaptation(
                            multilingualPreview.lineId,
                            multilingualPreview.targetLanguage,
                            multilingualPreview.culturalAdaptation,
                            adaptApproved
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = StudioBackground),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("vls_apply_adaptation_btn")
                ) {
                    Text("Apply Approved Language Adaptation", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun VlsVoiceDnaAndConsentTab(
    projectId: String,
    workspace: VoiceLipSyncWorkspaceSnapshot,
    onSaveVoiceProfile: (
        characterId: String, voiceId: String, language: String, accent: String,
        pitch: Float, speed: Float, tone: String, texture: String, range: String,
        pronunciation: String, providerId: String
    ) -> Unit,
    onGrantConsent: (charId: String, ownerName: String, granted: Boolean, sampleUri: String, providerId: String) -> Unit,
    onRevokeConsent: (consentId: String) -> Unit
) {
    val firstCharId = workspace.characters.firstOrNull()?.characterId ?: "char-hero"
    var selectedCharId by remember(workspace.characters) { mutableStateOf(firstCharId) }
    var voiceId by remember { mutableStateOf("voice-hero-hi") }
    var language by remember { mutableStateOf("Hindi") }
    var accent by remember { mutableStateOf("Coastal Mumbai Hindi") }
    var tone by remember { mutableStateOf("Warm Authoritative Baritone") }
    var texture by remember { mutableStateOf("Crisp with subtle gravel") }
    var range by remember { mutableStateOf("Calm empathy to fierce resolve") }
    var pronunciation by remember { mutableStateOf("Clear crisp retroflex consonants") }
    var pitch by remember { mutableFloatStateOf(0.96f) }
    var speed by remember { mutableFloatStateOf(1.0f) }
    var selectedProvider by remember { mutableStateOf("android-tts-local") }

    var ownerName by remember { mutableStateOf("") }
    var permissionGranted by remember { mutableStateOf(false) }
    var sampleUri by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VlsSectionCard(
            title = "Configured Speech & Lip-Sync Provider Capabilities",
            icon = Icons.Default.CloudQueue
        ) {
            workspace.providerCapabilities.forEach { cap ->
                val statusColor = when (cap.status) {
                    VerifiedProviderStatus.LOCAL_ON_DEVICE, VerifiedProviderStatus.VERIFIED_READY -> NeonEmerald
                    VerifiedProviderStatus.UNCONFIGURED, VerifiedProviderStatus.CLIENT_KEY_ONLY_UNVERIFIED -> CinemaGold
                    else -> KineRed
                }
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(cap.displayName, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(cap.status.label, color = statusColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Text("Languages: ${cap.supportedLanguages.joinToString()}", color = TextSecondary, fontSize = 10.sp)
                        Text(
                            "Pitch=${cap.supportsPitchControl} • Speed=${cap.supportsSpeedControl} • Dedicated Emotion Param=${cap.supportsDedicatedEmotionParam}",
                            color = CyberCyan,
                            fontSize = 10.sp
                        )
                        Text(cap.honestyNote, color = TextMuted, fontSize = 10.sp)
                    }
                }
            }
        }

        VlsSectionCard(
            title = "Module 2: Character Voice DNA Profile",
            icon = Icons.Default.GraphicEq
        ) {
            if (workspace.characters.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    workspace.characters.forEach { ch ->
                        FilterChip(
                            selected = selectedCharId == ch.characterId,
                            onClick = { selectedCharId = ch.characterId },
                            label = { Text(ch.characterName, fontSize = 11.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = voiceId, onValueChange = { voiceId = it }, label = { Text("Voice ID") }, colors = vlsFieldColors(), modifier = Modifier.weight(1f))
                OutlinedTextField(value = language, onValueChange = { language = it }, label = { Text("Language") }, colors = vlsFieldColors(), modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = accent, onValueChange = { accent = it }, label = { Text("Accent") }, colors = vlsFieldColors(), modifier = Modifier.weight(1f))
                OutlinedTextField(value = tone, onValueChange = { tone = it }, label = { Text("Tone") }, colors = vlsFieldColors(), modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = texture, onValueChange = { texture = it }, label = { Text("Voice Texture") }, colors = vlsFieldColors(), modifier = Modifier.weight(1f))
                OutlinedTextField(value = range, onValueChange = { range = it }, label = { Text("Emotional Range") }, colors = vlsFieldColors(), modifier = Modifier.weight(1f))
            }
            OutlinedTextField(
                value = pronunciation,
                onValueChange = { pronunciation = it },
                label = { Text("Pronunciation Preferences") },
                colors = vlsFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Text("Pitch: ${"%.2f".format(pitch)}x | Speaking Speed: ${"%.2f".format(speed)}x", color = TextSecondary, fontSize = 11.sp)
            Slider(value = pitch, onValueChange = { pitch = it }, valueRange = 0.65f..1.45f)
            Slider(value = speed, onValueChange = { speed = it }, valueRange = 0.65f..1.45f)

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("android-tts-local", "elevenlabs-tts", "openai-tts").forEach { pid ->
                    FilterChip(
                        selected = selectedProvider == pid,
                        onClick = { selectedProvider = pid },
                        label = { Text(pid, fontSize = 10.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
            Button(
                onClick = {
                    onSaveVoiceProfile(selectedCharId, voiceId, language, accent, pitch, speed, tone, texture, range, pronunciation, selectedProvider)
                },
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground),
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("vls_save_voice_dna_btn")
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Save Character Voice DNA", fontWeight = FontWeight.Bold)
            }
        }

        // Module 5: Voice Cloning With Explicit Consent
        VlsSectionCard(
            title = "Module 5: Authorized Voice Cloning & Consent Vault",
            icon = Icons.Default.VerifiedUser,
            badge = "No Impersonation",
            badgeColor = NeonEmerald
        ) {
            Text(
                "Only authorized audio samples with explicit owner permission are permitted. Reference images are strictly blocked from voice cloning.",
                color = TextSecondary,
                fontSize = 11.sp
            )
            OutlinedTextField(
                value = ownerName,
                onValueChange = { ownerName = it },
                label = { Text("Voice Owner Legal/Speaker Name") },
                colors = vlsFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("vls_consent_owner_input")
            )
            OutlinedTextField(
                value = sampleUri,
                onValueChange = { sampleUri = it },
                label = { Text("Authorized Audio Sample Path (.wav/.mp3 — images rejected)") },
                colors = vlsFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("vls_consent_sample_input")
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = permissionGranted,
                    onCheckedChange = { permissionGranted = it },
                    modifier = Modifier.testTag("vls_consent_permission_checkbox")
                )
                Text("Voice owner granted explicit permission for this project", color = TextPrimary, fontSize = 11.sp)
            }
            Button(
                onClick = { onGrantConsent(selectedCharId, ownerName, permissionGranted, sampleUri, "elevenlabs-tts") },
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = StudioBackground),
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("vls_register_consent_btn")
            ) {
                Text("Register Authorized Consent & Audio Sample", fontWeight = FontWeight.Bold)
            }
            workspace.voiceConsents.forEach { c ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${c.voiceOwnerName} -> ${c.characterId} (${c.authorizedSampleUri.substringAfterLast('/')})", color = TextSecondary, fontSize = 11.sp, modifier = Modifier.weight(1f))
                    TextButton(
                        onClick = { onRevokeConsent(c.consentId) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) { Text("Revoke & Delete", color = KineRed, fontSize = 11.sp) }
                }
            }
        }
    }
}
