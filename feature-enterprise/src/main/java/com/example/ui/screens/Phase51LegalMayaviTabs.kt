package com.example.ui.screens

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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mayavi51.Phase51LegalMayaviUiState
import com.example.mayavi51.Phase51LegalMayaviViewModel
import com.example.ui.theme.*

@Composable
fun LegalAndPlayComplianceTab(
    state: Phase51LegalMayaviUiState,
    viewModel: Phase51LegalMayaviViewModel
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("phase51_legal_tab_list")
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, CinemaGold),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "SUPREME AI LEGAL INTELLIGENCE (RESEARCH SUPPORT ONLY)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = CinemaGold
                    )
                    Text(
                        text = "Covers 11 Indian & International legal domains via 5 specialized AI Legal Agents. NEVER impersonates a licensed advocate, court, or judge. High-risk decisions require human advocate review & Owner Bikash Kumar Naik approval.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        Button(
                            onClick = { viewModel.queryLegal("copyright film transformation rights") },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("phase51_legal_query_copyright_btn")
                        ) { Text("Copyright Brief") }
                        OutlinedButton(
                            onClick = { viewModel.queryLegal("google play ai disclosure policy") },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("phase51_legal_query_play_btn")
                        ) { Text("Google Play AI") }
                        OutlinedButton(
                            onClick = { viewModel.queryLegal("google 10% revenue share $350,000 terms") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Google Terms") }
                        OutlinedButton(
                            onClick = { viewModel.queryLegal("dpdp privacy likeness consent") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("DPDP Privacy") }
                    }
                    if (state.latestLegalAnswer.isNotBlank()) {
                        Surface(
                            color = StudioBackground,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().testTag("phase51_legal_answer_box")
                        ) {
                            Text(
                                text = state.latestLegalAnswer,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "11 LEGAL & REGULATORY DOMAINS (8-PART STRUCTURED KNOWLEDGE)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = CyberCyan
            )
        }

        items(state.legalTopics, key = { it.legalId }) { topic ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(topic.lawOrPolicyTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = CinemaGold)
                    Text("${topic.assignedAgentName} • ${topic.applicableJurisdiction}", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                    Text(topic.simpleLanguageExplanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    Text("Source: ${topic.officialSourceUrl}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text("Risks: ${topic.potentialRisks}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    Text(
                        text = if (topic.professionalLegalReviewRequired) "Professional Advocate Review: REQUIRED" else "Professional Advocate Review: Routine Policy Check",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (topic.professionalLegalReviewRequired) CinemaGold else NeonEmerald
                    )
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "11 GOOGLE PLAY COMPLIANCE & SAFETY CONTROLS",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = NeonEmerald,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { viewModel.submitSafetyReport() },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("phase51_report_abuse_btn")
                ) {
                    Icon(Icons.Default.Flag, contentDescription = "Report Abuse or Copyright", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Report Abuse")
                }
            }
        }

        items(state.playCompliance, key = { it.complianceId }) { policy ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(policy.policyTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Phase51StatusPill(policy.status)
                    }
                    Text(policy.requirementSummary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text("Control: ${policy.implementedControlSummary}", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                }
            }
        }
    }
}

@Composable
fun CharacterGalleryAndFullBodyCamTab(
    state: Phase51LegalMayaviUiState,
    viewModel: Phase51LegalMayaviViewModel,
    cameraPermissionGranted: Boolean,
    cameraStatusNote: String,
    onRequestCameraPermission: () -> Unit,
    onLaunchPhotoPicker: () -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("phase51_character_tab_list")
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, CyberCyan),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "BIKASH SUPREME AI FULL-BODY CAMERA",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = CyberCyan
                    )
                    Text(
                        text = "Guided multi-angle capture (Front, Side, 5-Angle, Face, Pose Skeleton, Clothing, Lighting, Background Removal -> Reusable Character DNA). Zero sensitive personal attributes inferred.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        text = cameraStatusNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (cameraPermissionGranted) NeonEmerald else CinemaGold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onRequestCameraPermission,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("phase51_request_camera_btn")
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = "Request Camera Permission", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (cameraPermissionGranted) "Cam Ready" else "Camera Perm")
                        }
                        OutlinedButton(
                            onClick = onLaunchPhotoPicker,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("phase51_photo_picker_btn")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = "Zero-Permission Photo Picker", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Photo Picker")
                        }
                    }
                    Button(
                        onClick = {
                            viewModel.recordFullBodyCapture(
                                subjectLabel = "Studio Actor Full-Body",
                                sourceType = if (cameraPermissionGranted) "ANDROID_DEVICE_CAMERA" else "ZERO_PERMISSION_PHOTO_PICKER"
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = StudioBackground),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("phase51_fullbody_capture_btn")
                    ) {
                        Icon(Icons.Default.AccessibilityNew, contentDescription = "Capture 5-Angle Full-Body DNA")
                        Spacer(Modifier.width(8.dp))
                        Text("CAPTURE 5-ANGLE FULL-BODY CHARACTER DNA (CONSENT VERIFIED)", fontWeight = FontWeight.Bold)
                    }
                    if (state.captures.isNotEmpty()) {
                        Text(
                            text = "Captured Sessions: ${state.captures.size} • Latest: ${state.captures.first().subjectLabel} (${state.captures.first().framingDistanceGuidance})",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonEmerald
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "SUPREME DEEPFAKE & CHARACTER DNA GALLERY (CONSENT LOCKED)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = CinemaGold
            )
        }

        items(state.characters, key = { it.characterId }) { ch ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(
                    1.dp,
                    if (ch.isRealPersonLikeness && !ch.likenessConsentVerified) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(ch.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = CinemaGold, modifier = Modifier.weight(1f))
                        Phase51StatusPill(ch.honestStatus)
                    }
                    Text("Source: ${ch.sourceType} • Refs: ${ch.referenceImagesCount} • Full-Body: ${if (ch.hasFullBodyReferences) "YES" else "NO"}", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                    Text("DNA: ${ch.facialStructureSpec} | ${ch.bodyProportionsSpec}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = if (ch.isRealPersonLikeness && !ch.likenessConsentVerified) {
                            "LIKENESS LOCKED: Signed Consent Required (${ch.consentRecordRef})"
                        } else {
                            "Consent/Rights: ${ch.consentRecordRef} • Zero Sensitive Attributes Inferred"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (ch.isRealPersonLikeness && !ch.likenessConsentVerified) MaterialTheme.colorScheme.error else NeonEmerald
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.replaceCharacterInPilot(ch.characterCode) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("phase51_replace_char_${ch.characterCode}")
                        ) {
                            Text("1-Click Replace")
                        }
                        OutlinedButton(
                            onClick = { viewModel.revokeAndDeleteCharacter(ch.characterId) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("phase51_delete_char_${ch.characterId}")
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = "Revoke and Delete Character Data", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Revoke")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CostumeEnvironmentAndSoundTab(
    state: Phase51LegalMayaviUiState,
    viewModel: Phase51LegalMayaviViewModel
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("phase51_vfx_sound_tab_list")
    ) {
        item {
            Text(
                text = "AI COSTUME DESIGNER & ENVIRONMENT TRANSFORMATION PRESETS",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = CinemaGold
            )
        }

        items(state.presets, key = { it.presetId }) { preset ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(preset.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = CyberCyan, modifier = Modifier.weight(1f))
                        Phase51StatusPill(preset.honestStatus)
                    }
                    Text("${preset.presetType} • ${preset.categoryTag} • Mode: ${preset.scopeMode}", style = MaterialTheme.typography.labelSmall, color = CinemaGold)
                    Text(preset.visualContinuitySpec, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    Button(
                        onClick = { viewModel.applyPresetToPilot(preset.presetCode) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("phase51_apply_preset_${preset.presetCode}")
                    ) {
                        Text("Apply to 30s Pilot (Reversible)")
                    }
                }
            }
        }

        item {
            Text(
                text = "STORY, MUSIC, VOICE & MULTILINGUAL DUBBING (LICENSE & CONSENT LOCKED)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = NeonEmerald
            )
        }

        items(state.soundTransforms, key = { it.soundTransformId }) { snd ->
            val licensedAndConsented = snd.musicLicenseVerified && snd.voiceConsentVerified
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, if (licensedAndConsented) NeonEmerald else MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(snd.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Phase51StatusPill(snd.honestStatus)
                    }
                    Text("Type: ${snd.transformType} • Lang: ${snd.languageCode} • Mood: ${snd.emotionalToneTag}", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                    Text("Music License: ${snd.musicLicenseRecord}", style = MaterialTheme.typography.labelSmall, color = if (snd.musicLicenseVerified) NeonEmerald else MaterialTheme.colorScheme.error)
                    Text("Voice Consent: ${snd.voiceConsentRecord}", style = MaterialTheme.typography.labelSmall, color = if (snd.voiceConsentVerified) NeonEmerald else MaterialTheme.colorScheme.error)
                    Button(
                        onClick = { viewModel.applySoundTransform(snd.soundTransformId) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("phase51_apply_sound_${snd.soundTransformId}")
                    ) {
                        Text(if (licensedAndConsented) "Apply Verified Audio & Lip-Sync" else "Test Rights/Consent Guard")
                    }
                }
            }
        }
    }
}

@Composable
fun GooglePartnershipAndAiModelsTab(
    state: Phase51LegalMayaviUiState,
    viewModel: Phase51LegalMayaviViewModel
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("phase51_google_models_tab_list")
    ) {
        item {
            Text(
                text = "BIKASH GOOGLE GLOBAL PARTNERSHIP AGENT (HONEST TERMS)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = CinemaGold
            )
        }

        items(state.googlePartnerships, key = { it.partnershipId }) { gp ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, if (gp.includesProposed10PercentShare) CinemaGold else CyberCyan),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(gp.programTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = CinemaGold, modifier = Modifier.weight(1f))
                        Phase51StatusPill(gp.honestStatus)
                    }
                    Text(gp.creditOrBenefitCapNote, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = NeonEmerald)
                    Text("Eligibility: ${gp.eligibilitySummary}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    Text("Official URL: ${gp.officialSourceUrl}", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                    if (gp.includesProposed10PercentShare) {
                        Text(
                            text = "STRICT HONESTY: PROPOSAL ONLY — NOT an existing Google agreement; Owner Bikash Kumar Naik approval required before any commercial submission.",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Button(
                        onClick = { viewModel.prepareGoogleProposal(gp.programCode) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("phase51_google_prop_${gp.programCode}")
                    ) {
                        Text("Prepare Truthful Proposal (Owner Review)")
                    }
                }
            }
        }

        item {
            Text(
                text = "12 MODULAR AI MODEL & GPU INFRASTRUCTURE PROVIDERS",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = CyberCyan
            )
        }

        items(state.aiModelProviders, key = { it.providerId }) { mod ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(mod.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Phase51StatusPill(mod.honestStatus)
                    }
                    Text("Candidates & Licenses: ${mod.candidateModelsAndLicenses}", style = MaterialTheme.typography.bodySmall, color = CyberCyan)
                    Text("GPU/Compute: ${mod.gpuRequirementNote}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
        }
    }
}

@Composable
fun SafetyAndOwnerControlTab(
    state: Phase51LegalMayaviUiState,
    viewModel: Phase51LegalMayaviViewModel
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("phase51_safety_owner_tab_list")
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, if (state.control.emergencyShutdownActive) MaterialTheme.colorScheme.error else CinemaGold),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("PHASE 51 EMERGENCY SHUTDOWN", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = CinemaGold)
                            Text("Immediately halts all Mayavi transformations, Full-Body captures, and audio edits.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = state.control.emergencyShutdownActive,
                            onCheckedChange = { viewModel.toggleEmergencyShutdown(it) },
                            modifier = Modifier.testTag("phase51_emergency_shutdown_switch")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Phase51MetricBadge("Abuse Reports: ${state.control.totalAbuseReportsLogged}", CinemaGold)
                        Phase51MetricBadge("Data Deletions: ${state.control.totalDataDeletionsCompleted}", CyberCyan)
                    }
                    OutlinedButton(
                        onClick = { viewModel.testAntiAbuseGuard() },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("phase51_safety_guard_btn")
                    ) {
                        Icon(Icons.Default.GppGood, contentDescription = "Verify Anti-NCII and Copyright Guard")
                        Spacer(Modifier.width(8.dp))
                        Text("Verify Anti-NCII / Copyright-Concealment Blocker")
                    }
                }
            }
        }

        item {
            Text(
                text = "OWNER APPROVAL GATES (${state.approvalGates.size})",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = CinemaGold
            )
        }

        items(state.approvalGates, key = { it.gateId }) { gate ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(gate.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Phase51StatusPill(gate.status)
                    }
                    Text(gate.hindiExplanation, style = MaterialTheme.typography.bodySmall, color = CyberCyan)
                    if (gate.status == "OWNER_APPROVAL_REQUIRED") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.resolveGate(gate.gateId, true) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Approve") }
                            OutlinedButton(
                                onClick = { viewModel.resolveGate(gate.gateId, false) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Reject") }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "IMMUTABLE LEGAL & MAYAVI AUDIT LOG (${state.auditLogs.size})",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = CyberCyan
            )
        }

        items(state.auditLogs.take(20), key = { it.auditId }) { log ->
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${log.actor} • ${log.category} • ${log.severity}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (log.severity == "CRITICAL") MaterialTheme.colorScheme.error else CinemaGold)
                    Text(log.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
