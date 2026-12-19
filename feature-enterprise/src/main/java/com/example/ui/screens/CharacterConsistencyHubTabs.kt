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
import com.example.character14.*
import com.example.data.local.*
import com.example.ui.theme.*
import java.util.UUID

@Composable
fun CharacterDashboardAndAuditTab(
    summary: CharacterDashboardSummary?,
    auditResult: CharacterConsistencyAuditResult?,
    onRunAudit: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ChSectionCard(title = "Character Consistency Dashboard", icon = Icons.Default.Dashboard) {
            if (summary == null) {
                Text("Loading project character consistency metrics...", color = TextSecondary, fontSize = 11.sp)
            } else {
                Text(
                    text = "Characters: ${summary.totalCharacters} • Locked: ${summary.lockedCharacters} • Approved: ${summary.approvedCharacters}",
                    color = CinemaGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Refs: ${summary.totalReferenceImages} (${summary.approvedReferenceImages} approved) • Costumes: ${summary.activeCostumeCount} • Scene Mappings: ${summary.mappedSceneLinksCount}",
                    color = CyberCyan,
                    fontSize = 11.sp
                )
                if (summary.charactersMissingReferences.isNotEmpty()) {
                    Text(
                        text = "Missing References: ${summary.charactersMissingReferences.joinToString(", ")}",
                        color = AdyaNeonOrange,
                        fontSize = 11.sp
                    )
                }
                summary.recentCharacterUpdates.forEach { upd ->
                    Text("• $upd", color = TextSecondary, fontSize = 10.sp)
                }
            }
            Button(
                onClick = onRunAudit,
                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("ch14_run_audit_button")
            ) {
                Text("Run Multi-Scene Consistency Audit", color = StudioBackground, fontWeight = FontWeight.Bold)
            }
        }

        if (auditResult != null) {
            ChSectionCard(title = "Consistency Audit Report (${auditResult.warnings.size} Warnings)", icon = Icons.Default.VerifiedUser) {
                Text(auditResult.disclaimer, color = AdyaNeonOrange, fontSize = 10.sp)
                Text(auditResult.pixelSimilarityNote, color = CyberCyan, fontSize = 10.sp)
                auditResult.passedChecks.forEach { pass ->
                    Text("✓ $pass", color = NeonEmerald, fontSize = 10.sp)
                }
                auditResult.warnings.forEach { w ->
                    Surface(
                        color = StudioBackground.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (w.severity == "CRITICAL") KineRed else AdyaNeonOrange),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "[${w.severity}] Scene ${w.sceneNumber} • ${w.characterName} (${w.category})",
                                color = if (w.severity == "CRITICAL") KineRed else AdyaNeonOrange,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(w.description, color = TextPrimary, fontSize = 10.sp)
                            Text("Action: ${w.recommendation}", color = TextSecondary, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CharacterDnaAndLocksTab(
    projectId: String,
    selectedProfile: SupremeCharacterProfileEntity?,
    onSaveProfile: (SupremeCharacterProfileEntity, Boolean) -> Unit,
    onUpdateLocks: (String, CharacterLockStateUpdate, Boolean?) -> Unit
) {
    var name by remember(selectedProfile?.characterId) { mutableStateOf(selectedProfile?.characterName ?: "") }
    var role by remember(selectedProfile?.characterId) { mutableStateOf(selectedProfile?.role ?: "Lead Protagonist") }
    var face by remember(selectedProfile?.characterId) { mutableStateOf(selectedProfile?.faceDescription ?: "") }
    var hair by remember(selectedProfile?.characterId) { mutableStateOf(selectedProfile?.hairStyle ?: "") }
    var clothing by remember(selectedProfile?.characterId) { mutableStateOf(selectedProfile?.clothing ?: "") }
    var distinctive by remember(selectedProfile?.characterId) { mutableStateOf(selectedProfile?.distinctiveFeatures ?: "") }
    var unlockOverride by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ChSectionCard(title = "Character DNA Editor", icon = Icons.Default.Person) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Character Name", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth().testTag("ch14_name_input"))
            OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Role", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = face, onValueChange = { face = it }, label = { Text("Face Description", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = hair, onValueChange = { hair = it }, label = { Text("Hair Style", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = clothing, onValueChange = { clothing = it }, label = { Text("Default Clothing", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = distinctive, onValueChange = { distinctive = it }, label = { Text("Distinctive Marks/Scars", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = unlockOverride, onCheckedChange = { unlockOverride = it })
                Text("Explicitly override locked fields for this save", color = TextSecondary, fontSize = 10.sp)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val base = selectedProfile ?: SupremeCharacterProfileEntity(
                            projectId = projectId,
                            characterId = "char-${UUID.randomUUID().toString().take(8)}",
                            characterName = name,
                            role = role,
                            biography = "",
                            ageAppearance = "28-32",
                            faceDescription = face,
                            hairStyle = hair,
                            hairColor = "Dark Brown",
                            eyeDescription = "Dark hazel eyes",
                            skinAppearance = "Natural skin texture",
                            bodyProportions = "Athletic medium height",
                            clothing = clothing,
                            accessories = "",
                            distinctiveFeatures = distinctive,
                            personality = "Resilient",
                            emotionalCharacteristics = "Composed",
                            voiceDescription = "Warm baritone",
                            dialogueStyle = "Crisp cinematic phrasing",
                            relationshipsSummary = ""
                        )
                        onSaveProfile(
                            base.copy(
                                characterName = name,
                                role = role,
                                faceDescription = face,
                                hairStyle = hair,
                                clothing = clothing,
                                distinctiveFeatures = distinctive
                            ),
                            unlockOverride
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("ch14_save_profile_btn")
                ) {
                    Text("Save Character DNA", color = StudioBackground, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }

                OutlinedButton(
                    onClick = {
                        onSaveProfile(
                            SupremeCharacterProfileEntity(
                                projectId = projectId,
                                characterId = "char-${UUID.randomUUID().toString().take(8)}",
                                characterName = name.ifBlank { "New Lead Character" },
                                role = role,
                                biography = "Created in Character DNA Hub",
                                ageAppearance = "30",
                                faceDescription = face.ifBlank { "Sharp jawline, expressive brow" },
                                hairStyle = hair.ifBlank { "Short textured hair" },
                                hairColor = "Black",
                                eyeDescription = "Deep brown eyes",
                                skinAppearance = "Natural detailed skin",
                                bodyProportions = "Athletic build",
                                clothing = clothing.ifBlank { "Dark tactical coat" },
                                accessories = "",
                                distinctiveFeatures = distinctive,
                                personality = "Focused",
                                emotionalCharacteristics = "Determined",
                                voiceDescription = "Clear dramatic voice",
                                dialogueStyle = "Measured delivery",
                                relationshipsSummary = ""
                            ),
                            true
                        )
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("New Char", color = CyberCyan, fontSize = 11.sp)
                }
            }
        }

        if (selectedProfile != null) {
            ChSectionCard(title = "Character Lock & Approval (${selectedProfile.approvalStatus})", icon = Icons.Default.Lock) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedProfile.isFaceLocked,
                        onClick = { onUpdateLocks(selectedProfile.characterId, CharacterLockStateUpdate(lockFace = !selectedProfile.isFaceLocked), null) },
                        label = { Text("Face Lock", fontSize = 10.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                    FilterChip(
                        selected = selectedProfile.isHairLocked,
                        onClick = { onUpdateLocks(selectedProfile.characterId, CharacterLockStateUpdate(lockHair = !selectedProfile.isHairLocked), null) },
                        label = { Text("Hair Lock", fontSize = 10.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                    FilterChip(
                        selected = selectedProfile.isClothingLocked,
                        onClick = { onUpdateLocks(selectedProfile.characterId, CharacterLockStateUpdate(lockClothing = !selectedProfile.isClothingLocked), null) },
                        label = { Text("Clothing Lock", fontSize = 10.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                    FilterChip(
                        selected = selectedProfile.isDistinctiveLocked,
                        onClick = { onUpdateLocks(selectedProfile.characterId, CharacterLockStateUpdate(lockDistinctive = !selectedProfile.isDistinctiveLocked), null) },
                        label = { Text("Features Lock", fontSize = 10.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
                Button(
                    onClick = { onUpdateLocks(selectedProfile.characterId, CharacterLockStateUpdate(lockFace = true, lockHair = true, lockClothing = true), true) },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Approve & Lock Character Appearance", color = StudioBackground, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun CharacterRefsAndCostumesTab(
    selectedCharacterId: String,
    references: List<CharacterReferenceAssetEntity>,
    costumes: List<CharacterCostumeTimelineEntity>,
    onAddReference: (String, ReferenceAngleType, String) -> Unit,
    onDeleteReference: (String, Boolean) -> Unit,
    onSaveCostume: (String, String, String, Int, Int, String) -> Unit
) {
    var selectedAngle by remember { mutableStateOf(ReferenceAngleType.FRONT_FACE) }
    var refUri by remember { mutableStateOf("") }
    var costumeName by remember { mutableStateOf("") }
    var costumeDesc by remember { mutableStateOf("") }
    var sceneStart by remember { mutableStateOf("1") }
    var sceneEnd by remember { mutableStateOf("3") }
    var justification by remember { mutableStateOf("Planned screenplay costume shift") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ChSectionCard(title = "Multi-Angle Reference Vault (${references.size})", icon = Icons.Default.PhotoLibrary) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ReferenceAngleType.entries.forEach { angle ->
                    FilterChip(
                        selected = selectedAngle == angle,
                        onClick = { selectedAngle = angle },
                        label = { Text(angle.label, fontSize = 10.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
            OutlinedTextField(value = refUri, onValueChange = { refUri = it }, label = { Text("Reference Image File URI", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    if (selectedCharacterId.isNotBlank() && refUri.isNotBlank()) {
                        onAddReference(selectedCharacterId, selectedAngle, refUri)
                        refUri = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Register Approved Reference", color = StudioBackground, fontWeight = FontWeight.Bold)
            }
            references.forEach { ref ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${ref.angleType} v${ref.versionNumber} [Approved=${ref.isApproved}, Locked=${ref.isLocked}]", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text(ref.imageUri.take(45), color = TextMuted, fontSize = 9.sp)
                    }
                    OutlinedButton(onClick = { onDeleteReference(ref.referenceId, false) }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                        Text("Del", color = KineRed, fontSize = 10.sp)
                    }
                }
            }
        }

        ChSectionCard(title = "Costume & Appearance Timeline (${costumes.size})", icon = Icons.Default.Checkroom) {
            OutlinedTextField(value = costumeName, onValueChange = { costumeName = it }, label = { Text("Costume Name", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = costumeDesc, onValueChange = { costumeDesc = it }, label = { Text("Costume Details", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = sceneStart, onValueChange = { sceneStart = it.filter(Char::isDigit) }, label = { Text("Start Scene", fontSize = 10.sp) }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = sceneEnd, onValueChange = { sceneEnd = it.filter(Char::isDigit) }, label = { Text("End Scene", fontSize = 10.sp) }, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = justification, onValueChange = { justification = it }, label = { Text("Change Justification", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    if (selectedCharacterId.isNotBlank() && costumeName.isNotBlank()) {
                        onSaveCostume(selectedCharacterId, costumeName, costumeDesc, sceneStart.toIntOrNull() ?: 1, sceneEnd.toIntOrNull() ?: 3, justification)
                        costumeName = ""
                        costumeDesc = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Assign Planned Costume Range", color = StudioBackground, fontWeight = FontWeight.Bold)
            }
            costumes.forEach { c ->
                Text("• Scenes ${c.sceneStart}-${c.sceneEnd}: ${c.costumeName} — ${c.costumeDescription}", color = TextPrimary, fontSize = 10.sp)
            }
        }
    }
}

@Composable
fun CharacterMemoryAndVoiceTab(
    projectId: String,
    selectedCharacterId: String,
    memories: List<CharacterSceneMemoryEntity>,
    voices: List<CharacterVoiceDnaEntity>,
    onRecordMemory: (String, Int, String, String, String, EmotionalPerformanceState, String, String, String) -> Unit,
    onSaveVoice: (CharacterVoiceDnaEntity) -> Unit
) {
    var sceneNum by remember { mutableStateOf("1") }
    var location by remember { mutableStateOf("Old Courtyard") }
    var clothing by remember { mutableStateOf("Tailored Charcoal Trench Coat") }
    var emotion by remember { mutableStateOf(EmotionalPerformanceState.DETERMINED) }
    var injuries by remember { mutableStateOf("None") }
    var props by remember { mutableStateOf("Brass Lantern") }

    var voiceDesc by remember(voices) { mutableStateOf(voices.firstOrNull()?.voiceDescription ?: "Deep calm baritone") }
    var language by remember(voices) { mutableStateOf(voices.firstOrNull()?.language ?: "Hindi / English") }
    var cloningConsent by remember(voices) { mutableStateOf(voices.firstOrNull()?.voiceCloningConsentGranted ?: false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ChSectionCard(title = "Scene Memory & Emotional State (${memories.size})", icon = Icons.Default.Psychology) {
            OutlinedTextField(value = sceneNum, onValueChange = { sceneNum = it.filter(Char::isDigit) }, label = { Text("Scene Number", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = clothing, onValueChange = { clothing = it }, label = { Text("Clothing in Scene", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = injuries, onValueChange = { injuries = it }, label = { Text("Injuries / Physical State", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = props, onValueChange = { props = it }, label = { Text("Props", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EmotionalPerformanceState.entries.forEach { state ->
                    FilterChip(
                        selected = emotion == state,
                        onClick = { emotion = state },
                        label = { Text(state.label, fontSize = 10.sp) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
            Button(
                onClick = {
                    if (selectedCharacterId.isNotBlank()) {
                        onRecordMemory(selectedCharacterId, sceneNum.toIntOrNull() ?: 1, location, clothing, "Normal", emotion, props, injuries, "")
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Record Scene Continuity Memory", color = StudioBackground, fontWeight = FontWeight.Bold)
            }
            memories.forEach { mem ->
                Text("Scene ${mem.sceneNumber} [${mem.emotionalState}]: ${mem.location} • ${mem.clothing} • Injuries: ${mem.injuries}", color = TextPrimary, fontSize = 10.sp)
            }
        }

        ChSectionCard(title = "Character Voice DNA & Consent Gate", icon = Icons.Default.RecordVoiceOver) {
            OutlinedTextField(value = voiceDesc, onValueChange = { voiceDesc = it }, label = { Text("Voice Description", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = language, onValueChange = { language = it }, label = { Text("Language & Accent", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = cloningConsent, onCheckedChange = { cloningConsent = it })
                Text("Explicit speaker voice-cloning consent documented", color = TextSecondary, fontSize = 10.sp)
            }
            Button(
                onClick = {
                    if (selectedCharacterId.isNotBlank()) {
                        onSaveVoice(
                            CharacterVoiceDnaEntity(
                                projectId = projectId,
                                characterId = selectedCharacterId,
                                voiceId = "voice-$selectedCharacterId",
                                voiceDescription = voiceDesc,
                                language = language,
                                accent = "Neutral Cinematic",
                                pitch = 1.0f,
                                speakingSpeed = 1.0f,
                                emotionalDelivery = emotion.label,
                                authorizedProviderId = "android-tts-local",
                                voiceCloningConsentGranted = cloningConsent
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Save Voice DNA (android-tts-local)", color = StudioBackground, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun CharacterVersionControlTab(
    versions: List<CharacterVersionHistoryEntity>,
    onRestoreVersion: (String) -> Unit
) {
    ChSectionCard(title = "Character Version History (${versions.size})", icon = Icons.Default.History) {
        if (versions.isEmpty()) {
            Text("No character version snapshots recorded yet.", color = TextSecondary, fontSize = 11.sp)
        }
        versions.forEach { v ->
            Surface(
                color = StudioBackground.copy(alpha = 0.6f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("v${v.versionNumber} [${v.changeType}] • ${v.approvalStatus}", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(v.notes, color = TextPrimary, fontSize = 10.sp)
                    }
                    OutlinedButton(onClick = { onRestoreVersion(v.versionId) }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                        Text("Restore", color = CyberCyan, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChSectionCard(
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
                    Icon(icon, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(18.dp))
                    Text(title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                content()
            }
        )
    }
}
