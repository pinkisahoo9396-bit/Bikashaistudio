package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.firestore.CHARACTER_DNA_LIGHTING_OPTIONS
import com.example.data.firestore.CHARACTER_DNA_ROLE_OPTIONS
import com.example.data.firestore.CHARACTER_DNA_STYLE_TAG_OPTIONS
import com.example.data.firestore.FirestoreCharacterDnaProfile
import com.example.data.firestore.buildCanonicalScenePromptAnchor
import com.example.data.repository.CharacterDnaRepository
import com.example.ui.theme.AdyaElectricRed
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianCore
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioCardBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.random.Random

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharacterDnaVisualProfileCard(
    profile: FirestoreCharacterDnaProfile,
    onToggleLock: (Boolean) -> Unit,
    onApplyToScene: () -> Unit,
    onCopyAnchor: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profileId = profile.resolvedId()
    val lockAccent = if (profile.identityLocked) NeonEmerald else TextSecondary
    val anchor = remember(profile) { profile.compiledPromptAnchor() }

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianCore),
        border = BorderStroke(
            width = if (profile.identityLocked) 1.5.dp else 1.dp,
            color = if (profile.identityLocked) NeonEmerald.copy(alpha = 0.6f) else StudioCardBorder
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("character_dna_card_$profileId")
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF141822), ObsidianBlack)
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Identity Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioSurfaceVariant)
                            .border(
                                1.5.dp,
                                if (profile.identityLocked) NeonEmerald else CinemaGold,
                                RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!profile.referenceImageUri.isNullOrBlank()) {
                            AsyncImage(
                                model = profile.referenceImageUri,
                                contentDescription = "${profile.name} visual reference",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Face,
                                contentDescription = profile.name,
                                tint = if (profile.identityLocked) NeonEmerald else CinemaGold,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = profile.name.uppercase(),
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = CinemaGold.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(0.5.dp, CinemaGold.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = profile.role.ifBlank { "Cast" },
                                    color = CinemaGold,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "SEED #${profile.consistencySeed}",
                                color = CyberCyan,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (profile.ageAppearance.isNotBlank()) {
                            Text(
                                text = profile.ageAppearance,
                                color = TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Lock / Unlock chip (min 48dp touch height)
                Surface(
                    color = lockAccent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, lockAccent.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onToggleLock(!profile.identityLocked) }
                        .testTag("character_dna_lock_toggle_$profileId")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (profile.identityLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = if (profile.identityLocked) "Unlock Character DNA" else "Lock Character DNA",
                            tint = lockAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (profile.identityLocked) "LOCKED" else "OPEN",
                            color = lockAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            // Visual Consistency Breakdown Blocks
            TraitSectionBox(
                title = "FACIAL GEOMETRY, EYES & HAIR",
                accent = CyberCyan,
                primaryText = profile.facialFeatures,
                secondaryLines = listOfNotNull(
                    profile.eyeDetails.takeIf { it.isNotBlank() }?.let { "Eyes: $it" },
                    profile.hairStyle.takeIf { it.isNotBlank() }?.let { "Hair: $it" },
                    profile.skinTone.takeIf { it.isNotBlank() }?.let { "Complexion: $it" }
                )
            )

            TraitSectionBox(
                title = "SIGNATURE WARDROBE, PROPS & BUILD",
                accent = NeonAmber,
                primaryText = profile.signatureWardrobe,
                secondaryLines = listOfNotNull(
                    profile.accessories.takeIf { it.isNotBlank() }?.let { "Accessories: $it" },
                    profile.buildAndHeight.takeIf { it.isNotBlank() }?.let { "Build: $it" }
                )
            )

            // Lighting & Palette + Voice row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.5.dp, CharcoalBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text("LIGHTING & PALETTE", color = CinemaGold, fontSize = 8.sp, fontWeight = FontWeight.Black)
                        Text(
                            text = profile.lightingStyle.ifBlank { "Anamorphic Rim Lighting" },
                            color = TextPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (profile.colorPalette.isNotBlank()) {
                            Text(
                                text = profile.colorPalette,
                                color = TextSecondary,
                                fontSize = 9.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Surface(
                    color = StudioSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.5.dp, CharcoalBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text("VOICE & PSYCHOLOGY", color = NeonEmerald, fontSize = 8.sp, fontWeight = FontWeight.Black)
                        Text(
                            text = profile.voiceTimbre.ifBlank { "Cinematic vocal profile" },
                            color = TextPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (profile.personality.isNotBlank()) {
                            Text(
                                text = profile.personality,
                                color = TextSecondary,
                                fontSize = 9.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Style Tags
            if (profile.styleTags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    profile.styleTags.forEach { tag ->
                        Surface(
                            color = CyberCyan.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(0.5.dp, CyberCyan.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = tag,
                                color = CyberCyan,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Compiled Cross-Scene Prompt Anchor Box
            Surface(
                color = StudioBackground,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fingerprint,
                                contentDescription = null,
                                tint = CinemaGold,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = stringResource(R.string.character_dna_anchor_title),
                                color = CinemaGold,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Text(
                            text = "${profile.sceneUsageCount} SCENES • ${profile.formattedUpdatedAt()}",
                            color = TextMuted,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Text(
                        text = anchor,
                        color = TextSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 14.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = CharcoalBorder)

            // Action Row (all >= 48dp touch height)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onApplyToScene,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CinemaGold,
                        contentColor = StudioBackground
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("character_dna_use_in_scene_$profileId")
                ) {
                    Icon(Icons.Default.MovieCreation, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Use in Scene", fontSize = 11.sp, fontWeight = FontWeight.Black)
                }

                OutlinedButton(
                    onClick = { onCopyAnchor(anchor) },
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("character_dna_copy_anchor_$profileId")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(stringResource(R.string.character_dna_copy_anchor), color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("character_dna_edit_$profileId")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Character DNA", tint = TextPrimary)
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("character_dna_delete_$profileId")
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Character DNA", tint = AdyaElectricRed)
                }
            }
        }
    }
}

@Composable
private fun TraitSectionBox(
    title: String,
    accent: Color,
    primaryText: String,
    secondaryLines: List<String>
) {
    Surface(
        color = StudioSurfaceVariant,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.5.dp, CharcoalBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(text = title, color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black)
            Text(
                text = primaryText.ifBlank { "Not specified" },
                color = TextPrimary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
            secondaryLines.forEach { line ->
                Text(text = line, color = TextSecondary, fontSize = 10.sp, lineHeight = 14.sp)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharacterDnaEditorDialog(
    initialProfile: FirestoreCharacterDnaProfile?,
    activeProjectId: String,
    onDismiss: () -> Unit,
    onSave: (FirestoreCharacterDnaProfile) -> Unit
) {
    val isEditing = initialProfile != null
    var name by remember(initialProfile) { mutableStateOf(initialProfile?.name.orEmpty()) }
    var role by remember(initialProfile) { mutableStateOf(initialProfile?.role ?: CHARACTER_DNA_ROLE_OPTIONS.first()) }
    var ageAppearance by remember(initialProfile) { mutableStateOf(initialProfile?.ageAppearance.orEmpty()) }
    var facialFeatures by remember(initialProfile) { mutableStateOf(initialProfile?.facialFeatures.orEmpty()) }
    var eyeDetails by remember(initialProfile) { mutableStateOf(initialProfile?.eyeDetails.orEmpty()) }
    var hairStyle by remember(initialProfile) { mutableStateOf(initialProfile?.hairStyle.orEmpty()) }
    var skinTone by remember(initialProfile) { mutableStateOf(initialProfile?.skinTone.orEmpty()) }
    var buildAndHeight by remember(initialProfile) { mutableStateOf(initialProfile?.buildAndHeight.orEmpty()) }
    var signatureWardrobe by remember(initialProfile) { mutableStateOf(initialProfile?.signatureWardrobe.orEmpty()) }
    var accessories by remember(initialProfile) { mutableStateOf(initialProfile?.accessories.orEmpty()) }
    var lightingStyle by remember(initialProfile) {
        mutableStateOf(initialProfile?.lightingStyle ?: CHARACTER_DNA_LIGHTING_OPTIONS.first())
    }
    var colorPalette by remember(initialProfile) {
        mutableStateOf(initialProfile?.colorPalette ?: "Obsidian Charcoal & Cinema Gold")
    }
    var personality by remember(initialProfile) { mutableStateOf(initialProfile?.personality.orEmpty()) }
    var voiceTimbre by remember(initialProfile) { mutableStateOf(initialProfile?.voiceTimbre.orEmpty()) }
    var consistencySeed by remember(initialProfile) {
        mutableLongStateOf(
            initialProfile?.consistencySeed?.takeIf { it > 0L }
                ?: Random.nextLong(100_000L, 999_999L)
        )
    }
    var identityLocked by remember(initialProfile) { mutableStateOf(initialProfile?.identityLocked ?: true) }
    var selectedTags by remember(initialProfile) {
        mutableStateOf(
            initialProfile?.styleTags?.ifEmpty { listOf("Photorealistic", "Face Lock") }
                ?: listOf("Photorealistic", "Face Lock", "Wardrobe Lock")
        )
    }
    var referenceImageUri by remember(initialProfile) {
        mutableStateOf(initialProfile?.referenceImageUri)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            referenceImageUri = uri.toString()
        }
    }

    val liveAnchorPreview = remember(
        name, ageAppearance, facialFeatures, eyeDetails, hairStyle, skinTone,
        buildAndHeight, signatureWardrobe, accessories, lightingStyle, colorPalette, consistencySeed
    ) {
        buildCanonicalScenePromptAnchor(
            name = name,
            ageAppearance = ageAppearance,
            facialFeatures = facialFeatures,
            eyeDetails = eyeDetails,
            hairStyle = hairStyle,
            skinTone = skinTone,
            buildAndHeight = buildAndHeight,
            signatureWardrobe = signatureWardrobe,
            accessories = accessories,
            lightingStyle = lightingStyle,
            colorPalette = colorPalette,
            consistencySeed = consistencySeed
        )
    }

    val canSave = name.isNotBlank() && facialFeatures.isNotBlank() && signatureWardrobe.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        containerColor = StudioSurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Fingerprint, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(20.dp))
                Text(
                    text = if (isEditing) "EDIT CHARACTER DNA PROFILE" else "NEW CHARACTER VISUAL DNA",
                    color = CinemaGold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Zero-permission Photo Picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioSurfaceVariant)
                            .border(1.dp, CinemaGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!referenceImageUri.isNullOrBlank()) {
                            AsyncImage(
                                model = referenceImageUri,
                                contentDescription = "Character reference photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Default.AddAPhoto, contentDescription = "Add reference photo", tint = TextSecondary, modifier = Modifier.size(24.dp))
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Pick Reference Photo", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Text("Zero-permission Android Photo Picker", color = TextMuted, fontSize = 9.sp)
                    }
                }

                DnaField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Character Name *",
                    placeholder = "e.g., DR. AARAV SHARMA",
                    testTag = "character_dna_input_name"
                )

                // Role Chips
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("STORY ROLE", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CHARACTER_DNA_ROLE_OPTIONS.forEach { option ->
                            val selected = role == option
                            Surface(
                                color = if (selected) CinemaGold.copy(alpha = 0.2f) else StudioSurfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (selected) CinemaGold else CharcoalBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { role = option }
                            ) {
                                Text(
                                    text = option,
                                    color = if (selected) CinemaGold else TextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                DnaField(
                    value = ageAppearance,
                    onValueChange = { ageAppearance = it },
                    label = "Age & Demeanor",
                    placeholder = "e.g., 34yo composed physicist"
                )

                DnaField(
                    value = facialFeatures,
                    onValueChange = { facialFeatures = it },
                    label = "Facial Geometry & Marks *",
                    placeholder = "Jawline, scars, eyebrows, facial hair...",
                    minLines = 2,
                    testTag = "character_dna_input_facial"
                )

                DnaField(
                    value = eyeDetails,
                    onValueChange = { eyeDetails = it },
                    label = "Eye Color & Expression",
                    placeholder = "e.g., Warm dark amber eyes, focused gaze"
                )

                DnaField(
                    value = hairStyle,
                    onValueChange = { hairStyle = it },
                    label = "Hairstyle & Texture",
                    placeholder = "e.g., Textured dark wavy hair, silver temples"
                )

                DnaField(
                    value = skinTone,
                    onValueChange = { skinTone = it },
                    label = "Skin Tone & Complexion",
                    placeholder = "e.g., Warm wheatish bronze under tungsten light"
                )

                DnaField(
                    value = buildAndHeight,
                    onValueChange = { buildAndHeight = it },
                    label = "Build, Height & Posture",
                    placeholder = "e.g., 6'0 athletic build, poised stance"
                )

                DnaField(
                    value = signatureWardrobe,
                    onValueChange = { signatureWardrobe = it },
                    label = "Signature Wardrobe (Cross-Scene) *",
                    placeholder = "e.g., Charcoal Nehru field jacket over slate weave",
                    minLines = 2,
                    testTag = "character_dna_input_wardrobe"
                )

                DnaField(
                    value = accessories,
                    onValueChange = { accessories = it },
                    label = "Signature Props & Accessories",
                    placeholder = "e.g., Brass pocket chronometer, titanium watch"
                )

                // Lighting selector
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("CINEMATOGRAPHY LIGHTING", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CHARACTER_DNA_LIGHTING_OPTIONS.forEach { option ->
                            val selected = lightingStyle == option
                            Surface(
                                color = if (selected) CyberCyan.copy(alpha = 0.2f) else StudioSurfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (selected) CyberCyan else CharcoalBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { lightingStyle = option }
                            ) {
                                Text(
                                    text = option,
                                    color = if (selected) CyberCyan else TextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                DnaField(
                    value = colorPalette,
                    onValueChange = { colorPalette = it },
                    label = "Color Palette",
                    placeholder = "e.g., Obsidian charcoal, antique brass, deep cyan"
                )

                DnaField(
                    value = personality,
                    onValueChange = { personality = it },
                    label = "Personality & Drives",
                    placeholder = "Analytical, stoic, protective"
                )

                DnaField(
                    value = voiceTimbre,
                    onValueChange = { voiceTimbre = it },
                    label = "Voice Timbre",
                    placeholder = "Deep baritone, calm cadence"
                )

                // Consistency Seed + Lock Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("CONSISTENCY SEED", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "#$consistencySeed",
                            color = CyberCyan,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black
                        )
                    }
                    OutlinedButton(
                        onClick = { consistencySeed = Random.nextLong(100_000L, 999_999L) },
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Casino, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Seed", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Lock for Cross-Scene Consistency", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("Auto-inject into generated scenes & storyboards", color = TextSecondary, fontSize = 10.sp)
                    }
                    val toggleAccent = if (identityLocked) NeonEmerald else TextSecondary
                    Surface(
                        color = toggleAccent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, toggleAccent.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { identityLocked = !identityLocked }
                            .testTag("character_dna_dialog_lock_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (identityLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = if (identityLocked) "Identity Locked" else "Identity Unlocked",
                                tint = toggleAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (identityLocked) "LOCKED" else "OPEN",
                                color = toggleAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                // Style Tags Multi-Select
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("CONSISTENCY STYLE TAGS (MAX 12)", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CHARACTER_DNA_STYLE_TAG_OPTIONS.forEach { tag ->
                            val active = tag in selectedTags
                            Surface(
                                color = if (active) NeonEmerald.copy(alpha = 0.2f) else StudioSurfaceVariant,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, if (active) NeonEmerald else CharcoalBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        selectedTags = if (active) {
                                            selectedTags - tag
                                        } else if (selectedTags.size < 12) {
                                            selectedTags + tag
                                        } else {
                                            selectedTags
                                        }
                                    }
                            ) {
                                Text(
                                    text = if (active) "✓ $tag" else "+ $tag",
                                    color = if (active) NeonEmerald else TextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                // Live Anchor Preview
                Surface(
                    color = StudioBackground,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(13.dp))
                            Text("LIVE PROMPT ANCHOR PREVIEW", color = CinemaGold, fontSize = 8.sp, fontWeight = FontWeight.Black)
                        }
                        Text(
                            text = liveAnchorPreview,
                            color = TextSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 14.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val savedProfile = (initialProfile ?: FirestoreCharacterDnaProfile(
                        projectId = activeProjectId
                    )).copy(
                        projectId = initialProfile?.projectId?.ifBlank { activeProjectId } ?: activeProjectId,
                        name = name.trim(),
                        role = role,
                        ageAppearance = ageAppearance.trim(),
                        facialFeatures = facialFeatures.trim(),
                        eyeDetails = eyeDetails.trim(),
                        hairStyle = hairStyle.trim(),
                        skinTone = skinTone.trim(),
                        buildAndHeight = buildAndHeight.trim(),
                        signatureWardrobe = signatureWardrobe.trim(),
                        accessories = accessories.trim(),
                        lightingStyle = lightingStyle,
                        colorPalette = colorPalette.trim(),
                        personality = personality.trim(),
                        voiceTimbre = voiceTimbre.trim(),
                        consistencySeed = consistencySeed.takeIf { it > 0L }
                            ?: CharacterDnaRepository.generateDeterministicSeed(name),
                        identityLocked = identityLocked,
                        scenePromptAnchor = liveAnchorPreview,
                        styleTags = selectedTags,
                        referenceImageUri = referenceImageUri
                    )
                    onSave(savedProfile)
                },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CinemaGold,
                    contentColor = StudioBackground,
                    disabledContainerColor = StudioSurfaceVariant,
                    disabledContentColor = TextMuted
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("character_dna_save_dialog_btn")
            ) {
                Text(
                    text = if (isEditing) "Update in Firestore" else "Save to Firestore",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Cancel", color = TextSecondary, fontSize = 11.sp)
            }
        },
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .widthIn(max = 540.dp)
            .testTag("character_dna_editor_dialog")
    )
}

@Composable
private fun DnaField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    minLines: Int = 1,
    testTag: String? = null
) {
    val fieldModifier = if (testTag != null) {
        Modifier.fillMaxWidth().testTag(testTag)
    } else {
        Modifier.fillMaxWidth()
    }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 10.sp) },
        placeholder = { Text(placeholder, color = TextMuted, fontSize = 10.sp) },
        singleLine = minLines == 1,
        minLines = minLines,
        maxLines = if (minLines == 1) 1 else 4,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CinemaGold,
            unfocusedBorderColor = CharcoalBorder,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            focusedLabelColor = CinemaGold,
            unfocusedLabelColor = TextSecondary
        ),
        shape = RoundedCornerShape(8.dp),
        modifier = fieldModifier
    )
}
