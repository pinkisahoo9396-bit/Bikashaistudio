package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.supremeceo42.SupremeOneClickCommandReport
import com.example.supremeceo42.SupremeProductionCategory
import com.example.ui.components.export17.Media3MoviePreviewPlayer

/**
 * Unified Single-Command Cinema Production Console embedded inside Supreme AI CEO.
 * Drives the REAL 20-step Phase 25 Tier 1 Free-First Movie Pipeline and automatically
 * publishes verified rendered MP4s into PaAbXstreem OTT for ExoPlayer playback.
 */
@Composable
fun SupremeOneClickMovieCommandCard(
    isBusy: Boolean,
    lastReport: SupremeOneClickCommandReport?,
    onExecuteCommand: (commandText: String, category: SupremeProductionCategory, language: String) -> Unit,
    onOpenPaAbXstreem: () -> Unit,
    onOpenPhase25Orchestrator: () -> Unit,
    modifier: Modifier = Modifier
) {
    var commandText by rememberSaveable { mutableStateOf("CREATE A COMPLETE CINEMATIC MOVIE") }
    var selectedCategoryCode by rememberSaveable { mutableStateOf(SupremeProductionCategory.CINEMA.code) }
    var selectedLanguage by rememberSaveable { mutableStateOf("Hindi") }

    val selectedCategory = SupremeProductionCategory.entries.firstOrNull { it.code == selectedCategoryCode }
        ?: SupremeProductionCategory.CINEMA
    val languages = listOf("Hindi", "English", "Odia")

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ceo42_supreme_one_click_command_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MovieCreation,
                    contentDescription = "Supreme One-Click Movie Command",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "वन-क्लिक सुप्रीम मूवी कमांड (Free-First $0.00)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "कहानी -> पटकथा -> ऑडियो (WAV) -> MP4 -> PaAbXstreem OTT (केवल सत्यापित आउटपुट)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            OutlinedTextField(
                value = commandText,
                onValueChange = { commandText = it },
                label = { Text("AI CEO कमांड (उदा. CREATE A COMPLETE CINEMATIC MOVIE)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ceo42_movie_command_input")
            )

            Text(
                text = "प्रोडक्शन श्रेणी (${SupremeProductionCategory.entries.size} Google Play सुरक्षित श्रेणियां):",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SupremeProductionCategory.entries, key = { it.code }) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategoryCode = category.code },
                        label = { Text(category.displayNameHindi) },
                        modifier = Modifier.testTag("ceo42_cat_${category.code}")
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(languages, key = { it }) { lang ->
                    FilterChip(
                        selected = selectedLanguage == lang,
                        onClick = { selectedLanguage = lang },
                        label = { Text(lang) },
                        modifier = Modifier.testTag("ceo42_lang_$lang")
                    )
                }
            }

            Button(
                onClick = { onExecuteCommand(commandText, selectedCategory, selectedLanguage) },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("ceo42_execute_one_click_movie_button")
            ) {
                Icon(Icons.Default.PlayCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isBusy) "20-चरण मूवी पाइपलाइन चल रही है..." else "CREATE A COMPLETE CINEMATIC MOVIE")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenPhase25Orchestrator,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("ceo42_open_phase25_button")
                ) {
                    Text("20-Step Studio")
                }
                OutlinedButton(
                    onClick = onOpenPaAbXstreem,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("ceo42_open_paabxstreem_button")
                ) {
                    Icon(Icons.Default.LiveTv, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PaAbXstreem OTT")
                }
            }

            if (lastReport != null) {
                SupremeCommandResultPanel(
                    report = lastReport,
                    onOpenPaAbXstreem = onOpenPaAbXstreem
                )
            }
        }
    }
}

@Composable
private fun SupremeCommandResultPanel(
    report: SupremeOneClickCommandReport,
    onOpenPaAbXstreem: () -> Unit
) {
    val pipe = report.pipelineReport
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ceo42_command_result_panel")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "सत्यापित परिणाम: ${report.movieTitle} (${pipe.passedChecksCount}/9 चरण पास • $0.00)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "कहानी=${okTag(pipe.storyGenerated)} • पटकथा=${okTag(pipe.screenplayGenerated)} • स्टोरीबोर्ड=${okTag(pipe.storyboardGenerated)} • इमेज=${okTag(pipe.imagesReady)}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "वॉइस WAV=${okTag(pipe.voiceAudioCreated)} • संगीत/SFX=${okTag(pipe.musicAndSfxVerified)} • MP4=${okTag(pipe.mp4ExistsAndVerified)} • PaAbXstreem=${okTag(report.publishedToPaAbXstreem)}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "OTT स्थिति: ${report.ottPublishDetail}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (report.blockers.isNotEmpty()) {
                Text(
                    text = "वास्तविक रुकावट (Blocker): ${report.blockers.joinToString(" | ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("ceo42_command_blocker_text")
                )
            }
            if (pipe.mp4ExistsAndVerified && !pipe.mp4FilePath.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Media3MoviePreviewPlayer(
                    mp4PathOrUri = pipe.mp4FilePath,
                    movieTitle = report.movieTitle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ceo42_verified_exoplayer")
                )
                if (report.publishedToPaAbXstreem) {
                    Button(
                        onClick = onOpenPaAbXstreem,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("ceo42_watch_on_paabxstreem_button")
                    ) {
                        Text("PaAbXstreem OTT पर देखें")
                    }
                }
            }
        }
    }
}

private fun okTag(passed: Boolean): String = if (passed) "OK" else "BLOCKED"
