package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.CharacterProfile
import com.example.data.models.CharacterRole
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*

@Composable
fun CharacterSwapScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val characters by viewModel.characters.collectAsState()
    var selectedRole by remember { mutableStateOf<CharacterRole>(CharacterRole.HERO) }
    var showEditDialog by remember { mutableStateOf(false) }

    val activeProfile = characters.find { it.role == selectedRole } ?: characters.first()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Banner
        item {
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(12.dp),
                border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(brush = Brush.horizontalGradient(listOf(RoyalPurple, KineRed, CinemaGold))),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Face, contentDescription = null, tint = RoyalPurple, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "15+ CHARACTER DEEP FAKE & BODY SWAP",
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(color = RoyalPurple.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                            Text(
                                text = "20 Roles Available",
                                color = RoyalPurple,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Replace Hero, Heroine, Villain, Parents, Siblings, Uncles, Friends & Kids with your photo, video, or Bikash Voice Clone in every scene.",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                }
            }
        }

        // Selected Character Spotlight & Wardrobe / Voice Config
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(brush = Brush.verticalGradient(listOf(CinemaGold, StudioCardBorder))),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = activeProfile.role.roleName,
                                color = CinemaGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Current Actor: ${activeProfile.customName}",
                                color = TextPrimary,
                                fontSize = 12.sp
                            )
                        }

                        Button(
                            onClick = { showEditDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("edit_character_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp), tint = CinemaGold)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Swap / Edit", fontSize = 11.sp, color = TextPrimary)
                        }
                    }

                    // Body alignment parameters
                    Text("Auto Anatomical & Gesture Alignment (100% Fit):", color = TextSecondary, fontSize = 10.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Full Body", "Face & Nose", "Mouth/Tongue", "Hands/Legs", "Expressions", "Voice Sync").forEach { part ->
                            Surface(
                                color = StudioSurfaceVariant,
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(12.dp))
                                    Text(part, fontSize = 7.sp, color = TextPrimary, maxLines = 1)
                                }
                            }
                        }
                    }

                    // Wardrobe & Voice Info
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = StudioSurfaceVariant,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("Wardrobe / Dress:", color = TextSecondary, fontSize = 9.sp)
                                Text(activeProfile.wardrobe, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Surface(
                            color = StudioSurfaceVariant,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("Voice Synthesizer:", color = TextSecondary, fontSize = 9.sp)
                                Text(activeProfile.voiceType, color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }

                    // Action buttons
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier.weight(1f).testTag("select_wardrobe_character_button")
                        ) {
                            Icon(Icons.Default.Checkroom, contentDescription = null, modifier = Modifier.size(14.dp), tint = CyberCyan)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Wardrobe & Voice", fontSize = 10.sp)
                        }

                        Button(
                            onClick = {
                                viewModel.startAiCinemaGeneration("Deep Fake Swap: Replacing ${activeProfile.role.roleName} with ${activeProfile.customName} in all scenes", 5)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = KineRed),
                            modifier = Modifier.weight(1f).testTag("apply_swap_all_scenes_button")
                        ) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Fit in All Scenes", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Full 20 Character Roles Grid
        item {
            Text(
                text = "SELECT CHARACTER ROLE TO SWAP (15+ ROLES)",
                color = CinemaGold,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        // 20 Roles list categorized
        items(characters) { profile ->
            val isSelected = profile.role == selectedRole
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { selectedRole = profile.role }
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) CinemaGold else StudioCardBorder,
                        shape = RoundedCornerShape(8.dp)
                    ),
                color = if (isSelected) StudioSurfaceVariant else StudioSurface
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(if (profile.isReplaced) KineRed else StudioSurfaceVariant, CircleShape)
                                .border(1.dp, if (isSelected) CinemaGold else Color.Transparent, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (profile.isReplaced) Icons.Default.Check else Icons.Default.Person,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = profile.role.roleName,
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    color = Color.Black.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(3.dp)
                                ) {
                                    Text(
                                        text = profile.role.category,
                                        color = TextSecondary,
                                        fontSize = 8.sp,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${profile.customName} • ${profile.wardrobe}",
                                color = if (profile.isReplaced) CinemaGold else TextSecondary,
                                fontSize = 10.sp
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (profile.isReplaced) {
                            Surface(color = NeonEmerald.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                                Text(
                                    text = "AI Fitted",
                                    color = NeonEmerald,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else {
                            Text("Swap", color = TextSecondary, fontSize = 11.sp)
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        CharacterSwapModal(
            profile = activeProfile,
            onDismiss = { showEditDialog = false },
            onSave = { name, dress, voice, lang ->
                viewModel.updateCharacter(activeProfile.role, name, dress, voice, lang)
                showEditDialog = false
                Toast.makeText(context, "${activeProfile.role.roleName} updated with $name!", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
private fun CharacterSwapModal(
    profile: CharacterProfile,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(profile.customName) }
    var selectedWardrobe by remember { mutableStateOf(profile.wardrobe) }
    var selectedVoice by remember { mutableStateOf(profile.voiceType) }
    var selectedLanguage by remember { mutableStateOf(profile.language) }

    val wardrobes = listOf(
        "Cinematic Tuxedo Suit",
        "Royal Silk Saree",
        "Sherwani Royal Kurta",
        "Tactical Combat Armor",
        "Casual Shirt & Jeans",
        "Traditional Dhoti Kurta"
    )

    val voices = listOf(
        "Bikash Kumar Naik Voice Clone (AI)",
        "Bollywood Hero Tone",
        "Hollywood Deep Dub",
        "Traditional Indian Classical",
        "Youth Energetic Voice"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Customize ${profile.role.roleName}", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Actor / Your Name") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = CinemaGold
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("character_name_input")
                )

                Text("Auto Wardrobe Switcher:", color = TextSecondary, fontSize = 11.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(wardrobes) { w ->
                        FilterChip(
                            selected = selectedWardrobe == w,
                            onClick = { selectedWardrobe = w },
                            label = { Text(w, fontSize = 10.sp) }
                        )
                    }
                }

                Text("Voice Synchronizer:", color = TextSecondary, fontSize = 11.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(voices) { v ->
                        FilterChip(
                            selected = selectedVoice == v,
                            onClick = { selectedVoice = v },
                            label = { Text(v, fontSize = 10.sp) }
                        )
                    }
                }

                Text(
                    text = "✓ Full body mesh, expressions, smile, hand-leg gestures will match automatically.",
                    color = NeonEmerald,
                    fontSize = 9.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, selectedWardrobe, selectedVoice, selectedLanguage) },
                colors = ButtonDefaults.buttonColors(containerColor = KineRed),
                modifier = Modifier.testTag("save_character_swap_button")
            ) {
                Text("Confirm Swap")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextMuted) }
        }
    )
}
