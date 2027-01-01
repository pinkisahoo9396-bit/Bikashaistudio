package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.HindiDialogueResult
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*

/**
 * 3. HINDI DIALOGUE ENGINE SCREEN
 *
 * Professional Cinematic Dialogue Generator supporting:
 * - Hindi (Devanagari script)
 * - Hinglish (Romanized dialogue for delivery)
 * - Odia (Authentic Odia script translation)
 * - English Subtitles
 * Includes character-specific dialogue, emotional expressions, delivery instructions, and scene context.
 */
@Composable
fun DialogueStudioScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val clipboardManager = LocalClipboardManager.current
    val dialogueResult by viewModel.activeHindiDialogue.collectAsState()
    val isGenerating by viewModel.isDialogueGenerating.collectAsState()
    val generationError by viewModel.dialogueGenerationError.collectAsState()
    val activeCharacters by viewModel.enrichedProjectCharacters.collectAsState()
    val phase22Feedback by viewModel.phase22Feedback.collectAsState()

    var characterName by remember { mutableStateOf("VIKRAM") }
    var sceneContext by remember {
        mutableStateOf("Vikram discovers the anomalous neural timeline inside Neo-Kashi central node, confronting Maya who is shielding the syndicate's core secrets.")
    }
    var emotion by remember { mutableStateOf("Intense Betrayal & Cold Determination") }
    var targetLanguage by remember { mutableStateOf("Hindi") }
    var revisionInstruction by remember { mutableStateOf("") }

    val matchedCharacter = remember(activeCharacters, characterName) {
        activeCharacters.firstOrNull { it.name.equals(characterName.trim(), ignoreCase = true) }
    }

    val emotionsList = listOf(
        "Intense Betrayal & Cold Determination",
        "Quiet Heartbreak & Whispered Regret",
        "Thunderous Defiance & Heroic Punch",
        "Calculating Cynicism & Dark Wit",
        "Panicked Urgency & Impending Doom"
    )
    val languages = listOf("Hindi", "Hinglish", "Odia", "English")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .testTag("dialogue_studio_screen")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Banner
            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(CinemaGold)
                                )
                                Text(
                                    text = "ENGINE 04: HINDI DIALOGUE STUDIO",
                                    color = CinemaGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            }

                            Surface(
                                color = CinemaGold.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "MULTI-LINGUAL AI",
                                    color = CinemaGold,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = "Cinematic Hindi, Odia & English Dialogue Writer",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Craft impactful, authentic character lines with actor delivery notes, breath pacing, facial micro-cues, and tri-lingual synchronization.",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // Input Form Card
            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "CHARACTER & SCENE CONTEXT",
                            color = TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )

                        // Quick Character Selector from Project DNA
                        if (activeCharacters.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Select Project Character", color = TextSecondary, fontSize = 9.sp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    activeCharacters.forEach { charEntity ->
                                        val isSel = charEntity.name.equals(characterName, ignoreCase = true)
                                        Surface(
                                            color = if (isSel) CinemaGold else StudioSurfaceVariant,
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable {
                                                characterName = charEntity.name
                                            }
                                        ) {
                                            Text(
                                                text = charEntity.name.uppercase(),
                                                color = if (isSel) StudioBackground else TextPrimary,
                                                fontSize = 9.sp,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Character Name Input
                        OutlinedTextField(
                            value = characterName,
                            onValueChange = { characterName = it },
                            label = { Text("Character Name", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("dialogue_character_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CinemaGold,
                                unfocusedBorderColor = StudioCardBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )

                        // Character Personality & Speaking Style Grounding Indicator
                        matchedCharacter?.let { profile ->
                            Surface(
                                color = NeonEmerald.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "VOICE LOCKED FROM CHARACTER INTELLIGENCE: ${profile.name.uppercase()}",
                                        color = NeonEmerald,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Personality: ${profile.personality.ifBlank { "Defined" }}",
                                        color = TextPrimary,
                                        fontSize = 10.sp
                                    )
                                    val styleText = profile.speakingStyle.ifBlank { profile.voiceDescription }
                                    if (styleText.isNotBlank()) {
                                        Text(
                                            text = "Speaking Style: $styleText",
                                            color = TextSecondary,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Scene Context & Subtext
                        OutlinedTextField(
                            value = sceneContext,
                            onValueChange = { sceneContext = it },
                            label = { Text("Scene Dramatic Context & Conflict", fontSize = 11.sp) },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth().testTag("dialogue_context_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CinemaGold,
                                unfocusedBorderColor = StudioCardBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )

                        // Emotional Direction Selection
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Emotional Delivery Intention", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                emotionsList.forEach { em ->
                                    val isSel = em == emotion
                                    Surface(
                                        color = if (isSel) CinemaGold else StudioSurfaceVariant,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { emotion = em }
                                    ) {
                                        Text(
                                            text = em,
                                            color = if (isSel) StudioBackground else TextPrimary,
                                            fontSize = 9.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Language Preference
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Language Focus:", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            languages.forEach { lang ->
                                val isSel = lang == targetLanguage
                                Surface(
                                    color = if (isSel) CyberCyan.copy(alpha = 0.25f) else StudioSurfaceVariant,
                                    shape = RoundedCornerShape(4.dp),
                                    border = if (isSel) BorderStroke(1.dp, CyberCyan) else null,
                                    modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable { targetLanguage = lang }
                                ) {
                                    Text(
                                        text = lang,
                                        color = if (isSel) CyberCyan else TextPrimary,
                                        fontSize = 9.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        // Generate Button
                        Button(
                            onClick = {
                                viewModel.generateHindiDialogue(
                                    characterName = characterName,
                                    sceneContext = sceneContext,
                                    emotion = emotion,
                                    targetLanguage = targetLanguage
                                )
                            },
                            enabled = !isGenerating && characterName.isNotBlank() && sceneContext.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("generate_dialogue_button")
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(color = StudioBackground, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Writing Natural Dialogue via Firebase AI Logic...", color = StudioBackground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("GENERATE CINEMATIC DIALOGUE", color = StudioBackground, fontSize = 12.sp, fontWeight = FontWeight.Black)
                            }
                        }

                        // Error Banner
                        generationError?.let { err ->
                            Surface(
                                color = KineRed.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, KineRed.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = KineRed, modifier = Modifier.size(16.dp))
                                    Text(text = err, color = TextPrimary, fontSize = 10.sp, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Results Display Card
            val result = dialogueResult
            if (result != null) {
                item {
                    Surface(
                        color = StudioSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Surface(
                                        color = CinemaGold.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = result.characterName.uppercase(),
                                            color = CinemaGold,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = "MASTER CINEMATIC DELIVERY",
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        val fullText = """
                                            CHARACTER: ${result.characterName}
                                            HINDI: ${result.dialogueHindiDevanagari}
                                            HINGLISH: ${result.dialogueHinglish}
                                            ODIA: ${result.dialogueOdia}
                                            ENGLISH SUB: ${result.dialogueEnglishSub}
                                            DELIVERY: ${result.deliveryInstructions}
                                            EXPRESSIONS: ${result.emotionalExpressions}
                                        """.trimIndent()
                                        clipboardManager.setText(AnnotatedString(fullText))
                                    },
                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy Dialogue", tint = CinemaGold, modifier = Modifier.size(16.dp))
                                }
                            }

                            // Hindi Devanagari Box
                            Surface(
                                color = StudioSurfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("HINDI (DEVANAGARI)", color = CinemaGold, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = result.dialogueHindiDevanagari,
                                        color = TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 22.sp
                                    )
                                }
                            }

                            // Hinglish Delivery Box
                            Surface(
                                color = StudioSurfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("ACTOR DELIVERY INFLECTION (HINGLISH)", color = CyberCyan, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = result.dialogueHinglish,
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                        lineHeight = 17.sp
                                    )
                                }
                            }

                            // Odia Translation Box
                            Surface(
                                color = StudioSurfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("ODIA CINEMATIC TRANSLATION (ଓଡ଼ିଆ)", color = NeonEmerald, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = result.dialogueOdia,
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp
                                    )
                                }
                            }

                            // English Subtitle
                            Surface(
                                color = StudioSurfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("ENGLISH SUBTITLE & SUBTEXT", color = TextSecondary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "\"${result.dialogueEnglishSub}\"",
                                        color = TextPrimary,
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                            }

                            // Delivery Instructions & Facial Expressions
                            Surface(
                                color = StudioBackground,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, StudioCardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.Mic, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(14.dp))
                                        Text("Delivery Instructions:", color = CinemaGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        text = result.deliveryInstructions,
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        lineHeight = 14.sp
                                    )

                                    Spacer(modifier = Modifier.height(2.dp))

                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.Face, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(14.dp))
                                        Text("Facial Micro-Expressions & Body Cue:", color = CyberCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        text = result.emotionalExpressions,
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        lineHeight = 14.sp
                                    )
                                }
                            }

                            // Phase 22 Interactive Dialogue Revision Panel
                            Surface(
                                color = StudioSurfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "REVISE DIALOGUE (PRESERVING CHARACTER VOICE)",
                                        color = CyberCyan,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    OutlinedTextField(
                                        value = revisionInstruction,
                                        onValueChange = { revisionInstruction = it },
                                        label = { Text("Revision note (e.g. shorter, sharper, more emotional in $targetLanguage)", fontSize = 10.sp) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("dialogue_revision_input"),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = CyberCyan,
                                            unfocusedBorderColor = StudioCardBorder,
                                            focusedTextColor = TextPrimary,
                                            unfocusedTextColor = TextPrimary
                                        )
                                    )
                                    Button(
                                        onClick = {
                                            viewModel.reviseActiveDialogue(
                                                revisionInstruction = revisionInstruction,
                                                targetLanguage = targetLanguage
                                            )
                                        },
                                        enabled = !isGenerating && revisionInstruction.isNotBlank(),
                                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("revise_dialogue_button")
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "REVISE DIALOGUE VIA GEMINI ($targetLanguage)",
                                            color = StudioBackground,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                    phase22Feedback?.let { msg ->
                                        Text(msg, color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
