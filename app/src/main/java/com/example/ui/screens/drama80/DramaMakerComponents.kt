package com.example.ui.screens.drama80

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.drama80.CharacterRole
import com.example.drama80.DramaCharacter
import com.example.drama80.DramaDialogueLine
import com.example.drama80.DramaProductionAudit
import com.example.drama80.DramaSceneBeat
import com.example.ui.theme.AdyaElectricRed
import com.example.ui.theme.AdyaQuantumPurple
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianCore
import com.example.ui.theme.StudioCardBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceVariant
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

/**
 * Custom Canvas chart visualizing an episode's dramatic tension curve from Cold Open to Cliffhanger.
 */
@Composable
fun DramaTensionArcCanvas(
    audit: DramaProductionAudit,
    modifier: Modifier = Modifier
) {
    val curve = audit.tensionCurve
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianCore),
        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = "Dramatic tension curve",
                        tint = CinemaGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "DRAMATIC TENSION ARC",
                        color = CinemaGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (audit.readinessScore >= 80) NeonEmerald.copy(alpha = 0.16f) else CinemaGold.copy(alpha = 0.16f),
                    border = BorderStroke(
                        1.dp,
                        if (audit.readinessScore >= 80) NeonEmerald.copy(alpha = 0.6f) else CinemaGold.copy(alpha = 0.5f)
                    )
                ) {
                    Text(
                        text = "SCORE ${audit.readinessScore}/100",
                        color = if (audit.readinessScore >= 80) NeonEmerald else CinemaGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .testTag("drama_tension_arc_canvas")
            ) {
                val padX = 18.dp.toPx()
                val padY = 14.dp.toPx()
                val w = (size.width - padX * 2).coerceAtLeast(1f)
                val h = (size.height - padY * 2).coerceAtLeast(1f)

                listOf(0.25f, 0.5f, 0.75f, 1f).forEach { level ->
                    val y = padY + h * (1f - level)
                    drawLine(
                        color = Color.White.copy(alpha = if (level == 0.75f) 0.18f else 0.08f),
                        start = Offset(padX, y),
                        end = Offset(padX + w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                if (curve.isEmpty()) return@Canvas

                val points = curve.mapIndexed { idx, value ->
                    val x = if (curve.size == 1) padX + w / 2f else padX + w * (idx.toFloat() / (curve.size - 1))
                    val y = padY + h * (1f - value.coerceIn(0f, 1f))
                    Offset(x, y)
                }

                val strokePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 1 until points.size) {
                        val prev = points[i - 1]
                        val curr = points[i]
                        val ctrlX = (prev.x + curr.x) / 2f
                        cubicTo(ctrlX, prev.y, ctrlX, curr.y, curr.x, curr.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(strokePath)
                    lineTo(points.last().x, padY + h)
                    lineTo(points.first().x, padY + h)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(AdyaElectricRed.copy(alpha = 0.28f), CinemaGold.copy(alpha = 0.08f), Color.Transparent),
                        startY = padY,
                        endY = padY + h
                    )
                )

                drawPath(
                    path = strokePath,
                    brush = Brush.horizontalGradient(listOf(CyberCyan, CinemaGold, AdyaElectricRed)),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )

                points.forEachIndexed { idx, pt ->
                    val isPeak = idx == points.lastIndex || curve[idx] == audit.peakTension
                    val nodeColor = if (idx == points.lastIndex) AdyaElectricRed else CinemaGold
                    if (isPeak) {
                        drawCircle(color = nodeColor.copy(alpha = 0.28f), radius = 10.dp.toPx(), center = pt)
                    }
                    drawCircle(color = ObsidianCore, radius = 5.5.dp.toPx(), center = pt)
                    drawCircle(color = nodeColor, radius = 3.8.dp.toPx(), center = pt)
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricPill("Scenes", "${audit.totalScenes}", CyberCyan)
                MetricPill("Lines", "${audit.totalLines}", CinemaGold)
                MetricPill("Words", "${audit.totalWords}", NeonEmerald)
                MetricPill("Runtime", "${audit.estimatedRuntimeSec}s", AdyaQuantumPurple)
                MetricPill("Peak", "${(audit.peakTension * 100).roundToInt()}%", AdyaElectricRed)
            }

            if (audit.characterLineCounts.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                val maxLines = audit.characterLineCounts.values.maxOrNull()?.coerceAtLeast(1) ?: 1
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "DIALOGUE BALANCE",
                        color = TextSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                    audit.characterLineCounts.entries.sortedByDescending { it.value }.take(4).forEach { (speaker, count) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = speaker,
                                color = TextPrimary,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(72.dp)
                            )
                            LinearProgressIndicator(
                                progress = { count.toFloat() / maxLines.toFloat() },
                                color = CinemaGold,
                                trackColor = Color.White.copy(alpha = 0.08f),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            Text(text = "$count", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (audit.pacingNotes.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = audit.pacingNotes.first(),
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Composable
private fun MetricPill(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, color = color, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
        Text(text = label, color = TextSecondary, fontSize = 9.sp)
    }
}

@Composable
fun DramaSceneBeatCard(
    scene: DramaSceneBeat,
    expanded: Boolean,
    isSpeaking: Boolean,
    onToggleExpand: () -> Unit,
    onSpeakScene: () -> Unit,
    onEditScene: () -> Unit,
    onDeleteScene: () -> Unit,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {},
    onToggleCliffhanger: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val accent = if (scene.isCliffhangerBeat) AdyaElectricRed else CinemaGold
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("drama_scene_card_${scene.sceneNumber}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        border = BorderStroke(
            width = if (scene.isCliffhangerBeat) 1.5.dp else 1.dp,
            color = accent.copy(alpha = if (scene.isCliffhangerBeat) 0.7f else 0.25f)
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${scene.sceneNumber}",
                        color = accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = scene.actLabel,
                            color = accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.7.sp
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "• ${(scene.emotionIntensity * 100).roundToInt()}% tension",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                    Text(
                        text = scene.slugline,
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onToggleExpand,
                    modifier = Modifier.testTag("drama_scene_expand_${scene.sceneNumber}")
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse scene" else "Expand scene",
                        tint = TextSecondary
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = scene.summary, color = TextPrimary, fontSize = 12.sp, lineHeight = 17.sp)
                    if (scene.conflictNote.isNotBlank()) {
                        Text(
                            text = "Conflict: ${scene.conflictNote}",
                            color = CyberCyan,
                            fontSize = 11.sp
                        )
                    }
                    Text(
                        text = "Camera: ${scene.cameraFraming}  |  Light: ${scene.lightingMood}",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                    scene.dialogueLines.forEach { line ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = StudioSurfaceVariant,
                            border = BorderStroke(1.dp, StudioCardBorder)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = line.speaker.uppercase(),
                                        color = CinemaGold,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "${line.emotion} • ${line.cameraCue} • ${line.durationSec}s",
                                        color = TextSecondary,
                                        fontSize = 9.sp
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(text = line.text, color = TextPrimary, fontSize = 12.sp, lineHeight = 17.sp)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onSpeakScene,
                            modifier = Modifier.testTag("drama_scene_speak_${scene.sceneNumber}")
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = if (isSpeaking) "Stop reading scene" else "Read scene aloud",
                                modifier = Modifier.size(16.dp),
                                tint = if (isSpeaking) AdyaElectricRed else CinemaGold
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isSpeaking) "Stop" else "Table Read",
                                fontSize = 11.sp,
                                color = if (isSpeaking) AdyaElectricRed else TextPrimary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onMoveUp,
                                enabled = canMoveUp,
                                modifier = Modifier.testTag("drama_scene_up_${scene.sceneNumber}")
                            ) {
                                Icon(
                                    Icons.Default.ArrowUpward,
                                    contentDescription = "Move scene earlier",
                                    tint = if (canMoveUp) TextPrimary else TextSecondary.copy(alpha = 0.3f)
                                )
                            }
                            IconButton(
                                onClick = onMoveDown,
                                enabled = canMoveDown,
                                modifier = Modifier.testTag("drama_scene_down_${scene.sceneNumber}")
                            ) {
                                Icon(
                                    Icons.Default.ArrowDownward,
                                    contentDescription = "Move scene later",
                                    tint = if (canMoveDown) TextPrimary else TextSecondary.copy(alpha = 0.3f)
                                )
                            }
                            IconButton(
                                onClick = onToggleCliffhanger,
                                modifier = Modifier.testTag("drama_scene_cliff_${scene.sceneNumber}")
                            ) {
                                Icon(
                                    Icons.Default.Bolt,
                                    contentDescription = "Toggle cliffhanger beat",
                                    tint = if (scene.isCliffhangerBeat) AdyaElectricRed else TextSecondary
                                )
                            }
                            IconButton(
                                onClick = onEditScene,
                                modifier = Modifier.testTag("drama_scene_edit_${scene.sceneNumber}")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit scene", tint = CyberCyan)
                            }
                            IconButton(
                                onClick = onDeleteScene,
                                modifier = Modifier.testTag("drama_scene_delete_${scene.sceneNumber}")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete scene", tint = AdyaElectricRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DramaCharacterCard(
    character: DramaCharacter,
    lineCount: Int,
    onSpeakSample: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeColor = when (character.role) {
        CharacterRole.PROTAGONIST -> CinemaGold
        CharacterRole.ANTAGONIST -> AdyaElectricRed
        CharacterRole.MENTOR -> NeonEmerald
        CharacterRole.CATALYST -> CyberCyan
        CharacterRole.COMIC_RELIEF -> AdyaQuantumPurple
        CharacterRole.FOIL -> MaterialTheme.colorScheme.secondary
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.TheaterComedy,
                        contentDescription = character.name,
                        tint = badgeColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = character.name,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = badgeColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = character.role.badgeCode,
                            color = badgeColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(text = "$lineCount lines", color = TextSecondary, fontSize = 10.sp)
            }
            Text(text = "Goal: ${character.motivation}", color = TextPrimary, fontSize = 12.sp)
            if (character.secret.isNotBlank()) {
                Text(text = "Secret: ${character.secret}", color = CyberCyan, fontSize = 11.sp)
            }
            if (character.signatureLine.isNotBlank()) {
                Text(
                    text = "\"${character.signatureLine}\"",
                    color = CinemaGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onSpeakSample) {
                    Icon(Icons.Default.RecordVoiceOver, contentDescription = "Voice test", tint = CinemaGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Voice Test", color = CinemaGold, fontSize = 11.sp)
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit character", tint = CyberCyan)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete character", tint = AdyaElectricRed)
                    }
                }
            }
        }
    }
}

@Composable
fun DramaCharacterDialog(
    initial: DramaCharacter?,
    onDismiss: () -> Unit,
    onSave: (DramaCharacter) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var role by remember { mutableStateOf(initial?.role ?: CharacterRole.CATALYST) }
    var motivation by remember { mutableStateOf(initial?.motivation ?: "") }
    var secret by remember { mutableStateOf(initial?.secret ?: "") }
    var sigLine by remember { mutableStateOf(initial?.signatureLine ?: "") }
    var pitch by remember { mutableFloatStateOf(initial?.voicePitch ?: 1.0f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        title = { Text(if (initial == null) "Add Character" else "Edit Character", color = CinemaGold, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CinemaGold, focusedLabelColor = CinemaGold)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CharacterRole.entries.forEach { r ->
                        FilterChip(
                            selected = role == r,
                            onClick = { role = r },
                            label = { Text(r.badgeCode, fontSize = 10.sp) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CinemaGold.copy(alpha = 0.22f))
                        )
                    }
                }
                OutlinedTextField(
                    value = motivation,
                    onValueChange = { motivation = it },
                    label = { Text("Motivation / Want") },
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CinemaGold, focusedLabelColor = CinemaGold)
                )
                OutlinedTextField(
                    value = secret,
                    onValueChange = { secret = it },
                    label = { Text("Hidden Secret") },
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CinemaGold, focusedLabelColor = CinemaGold)
                )
                OutlinedTextField(
                    value = sigLine,
                    onValueChange = { sigLine = it },
                    label = { Text("Signature Line") },
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CinemaGold, focusedLabelColor = CinemaGold)
                )
                Text("Voice Pitch: ${"%.2f".format(pitch)}x", color = TextSecondary, fontSize = 11.sp)
                Slider(
                    value = pitch,
                    onValueChange = { pitch = it },
                    valueRange = 0.7f..1.35f,
                    colors = SliderDefaults.colors(thumbColor = CinemaGold, activeTrackColor = CinemaGold)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val saved = (initial ?: DramaCharacter(name = name, role = role, motivation = motivation)).copy(
                        name = name.trim().ifBlank { "Character" },
                        role = role,
                        motivation = motivation.trim().ifBlank { "Seeks truth under pressure." },
                        secret = secret.trim(),
                        signatureLine = sigLine.trim(),
                        voicePitch = pitch
                    )
                    onSave(saved)
                },
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = ObsidianCore)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
fun DramaSceneEditDialog(
    scene: DramaSceneBeat,
    speakerNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (DramaSceneBeat) -> Unit
) {
    var slugline by remember { mutableStateOf(scene.slugline) }
    var summary by remember { mutableStateOf(scene.summary) }
    var conflictNote by remember { mutableStateOf(scene.conflictNote) }
    var tension by remember { mutableFloatStateOf(scene.emotionIntensity) }
    var newSpeaker by remember { mutableStateOf(speakerNames.firstOrNull() ?: "LEAD") }
    var newDialogue by remember { mutableStateOf("") }
    var lines by remember { mutableStateOf(scene.dialogueLines) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        title = { Text("Edit Scene ${scene.sceneNumber}", color = CinemaGold, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = slugline,
                    onValueChange = { slugline = it },
                    label = { Text("Slugline") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CinemaGold, focusedLabelColor = CinemaGold)
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("Action Summary") },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CinemaGold, focusedLabelColor = CinemaGold)
                )
                OutlinedTextField(
                    value = conflictNote,
                    onValueChange = { conflictNote = it },
                    label = { Text("Conflict Note") },
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CinemaGold, focusedLabelColor = CinemaGold)
                )
                Text("Tension Intensity: ${(tension * 100).roundToInt()}%", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Slider(
                    value = tension,
                    onValueChange = { tension = it },
                    valueRange = 0.15f..1.0f,
                    colors = SliderDefaults.colors(thumbColor = AdyaElectricRed, activeTrackColor = AdyaElectricRed)
                )
                if (speakerNames.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        speakerNames.forEach { spk ->
                            FilterChip(
                                selected = newSpeaker == spk,
                                onClick = { newSpeaker = spk },
                                label = { Text(spk, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CyberCyan.copy(alpha = 0.22f))
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = newDialogue,
                    onValueChange = { newDialogue = it },
                    label = { Text("Add dialogue for $newSpeaker") },
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, focusedLabelColor = CyberCyan)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${lines.size} dialogue lines", color = TextSecondary, fontSize = 11.sp)
                    OutlinedButton(
                        onClick = {
                            if (newDialogue.isNotBlank()) {
                                lines = lines + DramaDialogueLine(
                                    speaker = newSpeaker,
                                    emotion = "Dramatic",
                                    text = newDialogue.trim()
                                )
                                newDialogue = ""
                            }
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add line", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Line", fontSize = 11.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalLines = if (newDialogue.isNotBlank()) {
                        lines + DramaDialogueLine(speaker = newSpeaker, emotion = "Dramatic", text = newDialogue.trim())
                    } else lines
                    onSave(
                        scene.copy(
                            slugline = slugline.trim().ifBlank { scene.slugline },
                            summary = summary.trim(),
                            conflictNote = conflictNote.trim(),
                            emotionIntensity = tension,
                            dialogueLines = finalLines
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = ObsidianCore)
            ) {
                Text("Save Scene", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}
