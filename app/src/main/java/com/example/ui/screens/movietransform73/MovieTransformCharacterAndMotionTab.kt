package com.example.ui.screens.movietransform73

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.movietransform73.CharacterRole
import com.example.movietransform73.DialogueLanguage
import com.example.movietransform73.MovieTransformationUiState
import com.example.movietransform73.MovieTransformationViewModel
import com.example.movietransform73.ReferencePhotoAngle
import com.example.movietransform73.TransformationScope
import com.example.movietransform73.VoiceEmotion
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MovieTransformCharacterTab(
    state: MovieTransformationUiState,
    viewModel: MovieTransformationViewModel
) {
    val selectedRole = state.selectedRole
    val profile = state.activeProject.characters.firstOrNull { it.role == selectedRole }
        ?: state.activeProject.characters.first()
    var selectedAngle by remember { mutableStateOf(ReferencePhotoAngle.FRONT_FACE) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.addReferencePhoto(uri, selectedRole, selectedAngle)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("m73_character_list")
    ) {
        item(key = "m73_role_picker") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Independent Role Replacement",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CharacterRole.entries.forEach { role ->
                            FilterChip(
                                selected = role == selectedRole,
                                onClick = { viewModel.selectRole(role) },
                                label = { Text(role.displayName) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("m73_role_${role.name.lowercase()}")
                            )
                        }
                    }
                    OutlinedTextField(
                        value = profile.name,
                        onValueChange = { v -> viewModel.updateCharacterProfile(selectedRole) { it.copy(name = v) } },
                        label = { Text("${selectedRole.displayName} Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = profile.costumePrompt,
                        onValueChange = { v -> viewModel.updateCharacterProfile(selectedRole) { it.copy(costumePrompt = v) } },
                        label = { Text("Costume & Clothing Continuity") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = profile.hairStylePrompt,
                        onValueChange = { v -> viewModel.updateCharacterProfile(selectedRole) { it.copy(hairStylePrompt = v) } },
                        label = { Text("Hairstyle & Appearance Notes") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Transformation Scope", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TransformationScope.entries.forEach { scope ->
                            FilterChip(
                                selected = profile.replacementScope == scope,
                                onClick = {
                                    viewModel.updateCharacterProfile(selectedRole) { it.copy(replacementScope = scope) }
                                },
                                label = { Text(scope.label) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }
        }

        item(key = "m73_photo_engine") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Photo-to-Character Engine (${profile.referencePhotos.size} refs)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ReferencePhotoAngle.entries.forEach { angle ->
                            FilterChip(
                                selected = selectedAngle == angle,
                                onClick = { selectedAngle = angle },
                                label = { Text(angle.label) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    Button(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("m73_add_ref_photo_btn")
                    ) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Add ${selectedAngle.label} Photo (Gallery Picker)")
                    }
                    OutlinedTextField(
                        value = profile.subjectConsentName,
                        onValueChange = { v ->
                            viewModel.updateCharacterProfile(selectedRole) { it.copy(subjectConsentName = v) }
                        },
                        label = { Text("Authorized Subject Name (Required for Refs)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ConsentCheckboxRow(
                        checked = profile.identityConsentAttested,
                        text = "Written/explicit likeness consent obtained for this character.",
                        tag = "m73_char_consent_cb",
                        onToggle = { v -> viewModel.updateCharacterProfile(selectedRole) { it.copy(identityConsentAttested = v) } }
                    )
                    ConsentCheckboxRow(
                        checked = profile.subjectIsConfirmedAdult,
                        text = "Confirmed adult (18+). No minor identity manipulation.",
                        tag = "m73_char_adult_cb",
                        onToggle = { v -> viewModel.updateCharacterProfile(selectedRole) { it.copy(subjectIsConfirmedAdult = v) } }
                    )
                }
            }
        }

        items(profile.referencePhotos, key = { it.photoId }) { ref ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(10.dp)
                ) {
                    AsyncImage(
                        model = File(ref.uriOrPath),
                        contentDescription = "${ref.angle.label} reference for ${profile.name}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ref.angle.label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        Text(ref.displayName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { viewModel.removeReferencePhoto(selectedRole, ref.photoId) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Remove reference photo")
                    }
                }
            }
        }

        item(key = "m73_continuity_card") {
            val rules = profile.continuityRules
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Continuity Locks", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    SwitchRow("Facial consistency", rules.preserveFacialConsistency) { v ->
                        viewModel.updateCharacterProfile(selectedRole) { it.copy(continuityRules = it.continuityRules.copy(preserveFacialConsistency = v)) }
                    }
                    SwitchRow("Body appearance & proportions", rules.preserveBodyAppearance) { v ->
                        viewModel.updateCharacterProfile(selectedRole) {
                            it.copy(continuityRules = it.continuityRules.copy(preserveBodyAppearance = v, preserveCharacterProportions = v))
                        }
                    }
                    SwitchRow("Clothing & scene continuity", rules.preserveClothingContinuity) { v ->
                        viewModel.updateCharacterProfile(selectedRole) {
                            it.copy(continuityRules = it.continuityRules.copy(preserveClothingContinuity = v, preserveSceneContinuity = v))
                        }
                    }
                    SwitchRow("Lighting compatibility", rules.preserveLightingCompatibility) { v ->
                        viewModel.updateCharacterProfile(selectedRole) { it.copy(continuityRules = it.continuityRules.copy(preserveLightingCompatibility = v)) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MovieTransformMotionVoiceTab(
    state: MovieTransformationUiState,
    viewModel: MovieTransformationViewModel
) {
    val context = LocalContext.current
    val selectedRole = state.selectedRole
    var pendingCaptureFile by remember { mutableStateOf<File?>(null) }

    var voiceTitle by remember { mutableStateOf("") }
    var dialogueText by remember { mutableStateOf("") }
    var speakerName by remember { mutableStateOf("") }
    var voiceConsent by remember { mutableStateOf(false) }
    var selectedEmotion by remember { mutableStateOf(VoiceEmotion.NEUTRAL) }

    val motionVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.addMotionClipFromGallery(uri, selectedRole)
    }

    val cameraCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val file = pendingCaptureFile
        pendingCaptureFile = null
        if (file != null && file.exists() && file.length() > 0L) {
            viewModel.registerCameraMotionCapture(file, selectedRole)
        }
    }

    fun launchSystemCamera() {
        val outFile = viewModel.createCameraMotionOutputFile()
        pendingCaptureFile = outFile
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val intent = Intent(MediaStore.ACTION_VIDEO_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_OUTPUT, uri)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        cameraCaptureLauncher.launch(intent)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchSystemCamera()
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.startVoiceRecording()
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("m73_motion_voice_list")
    ) {
        item(key = "m73_motion_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Camera Motion Capture (${state.activeProject.motionClips.size} clips)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Record acting motion via CameraX live preview or system HD video capture for ${selectedRole.displayName}. Motion clips feed LivePortrait / MimicMotion in Colab T4.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CameraXActingCapturePanel(
                        analyzedFrameCount = state.cameraXFrameCount,
                        onFrameAnalyzed = { viewModel.incrementCameraXFrameCount() }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                                    PackageManager.PERMISSION_GRANTED
                                if (hasCam) launchSystemCamera() else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("m73_camera_capture_btn")
                        ) {
                            Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Record Motion")
                        }
                        OutlinedButton(
                            onClick = {
                                motionVideoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("m73_pick_motion_video_btn")
                        ) {
                            Icon(Icons.Default.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pick Clip")
                        }
                    }
                    state.activeProject.motionClips.forEach { clip ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${clip.label} • ${clip.durationMs / 1000}s • ~${clip.keyframeCountEstimate} frames (${clip.captureSource})",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        item(key = "m73_voice_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Voice & Speech Engine (${state.activeProject.voiceTracks.size} tracks)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        DialogueLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = state.activeVoiceLanguage == lang,
                                onClick = { viewModel.setActiveVoiceLanguage(lang) },
                                label = { Text(lang.displayName) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("m73_lang_${lang.name.lowercase()}")
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        VoiceEmotion.entries.forEach { emo ->
                            FilterChip(
                                selected = selectedEmotion == emo,
                                onClick = { selectedEmotion = emo },
                                label = { Text(emo.label) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = voiceTitle,
                        onValueChange = { voiceTitle = it },
                        label = { Text("Voice Track Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = dialogueText,
                        onValueChange = { dialogueText = it },
                        label = { Text("Dialogue Text (Hindi / English / Odia)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = speakerName,
                        onValueChange = { speakerName = it },
                        label = { Text("Authorized Speaker Name (Consent Required)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ConsentCheckboxRow(
                        checked = voiceConsent,
                        text = "Explicit consent obtained for voice recording/cloning.",
                        tag = "m73_voice_consent_cb",
                        onToggle = { voiceConsent = it }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (state.isRecordingVoice) {
                                    viewModel.stopVoiceRecordingAndSave(
                                        title = voiceTitle,
                                        dialogueText = dialogueText,
                                        emotion = selectedEmotion,
                                        consentAttested = voiceConsent,
                                        speakerName = speakerName,
                                        targetRole = selectedRole
                                    )
                                } else {
                                    val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                                        PackageManager.PERMISSION_GRANTED
                                    if (hasMic) viewModel.startVoiceRecording()
                                    else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("m73_record_voice_btn")
                        ) {
                            Icon(
                                if (state.isRecordingVoice) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (state.isRecordingVoice) "Stop & Save" else "Record Voice")
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.addScriptedVoiceTrack(
                                    title = voiceTitle,
                                    dialogueText = dialogueText,
                                    emotion = selectedEmotion,
                                    consentAttested = voiceConsent,
                                    speakerName = speakerName,
                                    targetRole = selectedRole
                                )
                            },
                            enabled = dialogueText.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("m73_save_dialogue_spec_btn")
                        ) {
                            Text("Save Script Track")
                        }
                    }
                    state.activeProject.voiceTracks.forEach { track ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    "${track.title} • ${track.language.displayName} • ${track.emotion.label}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (track.audioFilePath.isNotBlank()) "Recorded AAC (${track.durationMs / 1000}s) • Consent=${track.voiceConsentAttested}"
                                    else "Scripted dialogue spec • Consent=${track.voiceConsentAttested}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "m74_privacy_delete_card") {
            var confirmDelete by remember { mutableStateOf(false) }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Biometric & Voice Privacy Controls", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Permanently wipe uploaded character photos, recorded voice clips, and motion takes for this project. Your preserved original movie file stays untouched.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("m74_delete_biometric_btn")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Delete Uploaded Refs, Voice & Motion Data")
                    }
                }
            }
            if (confirmDelete) {
                AlertDialog(
                    onDismissRequest = { confirmDelete = false },
                    title = { Text("Delete Personal Data?") },
                    text = { Text("All reference photos, voice recordings, and motion clips for this project will be permanently deleted. Your original movie will remain safe.") },
                    confirmButton = {
                        TextButton(onClick = {
                            confirmDelete = false
                            viewModel.deleteBiometricAndVoiceData()
                        }) { Text("Delete Permanently") }
                    },
                    dismissButton = {
                        TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
                    }
                )
            }
        }
    }
}

@Composable
internal fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
