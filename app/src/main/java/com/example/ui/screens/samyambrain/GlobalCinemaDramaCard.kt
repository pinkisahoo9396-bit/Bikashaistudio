package com.example.ui.screens.samyambrain

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.globalstudio.GlobalCinemaAgentRole
import com.example.globalstudio.GlobalCinemaDramaEngine
import com.example.globalstudio.GlobalCinemaDramaStore
import com.example.globalstudio.GlobalCinemaProjectBlueprint
import com.example.globalstudio.GlobalLanguage
import com.example.globalstudio.GlobalProductionFormat
import com.example.globalstudio.KoreanDramaGenre

@Composable
fun GlobalCinemaDramaCard(
    onQueueToPipeline: (GlobalCinemaProjectBlueprint) -> Unit,
    onNotify: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val store = remember(context) { GlobalCinemaDramaStore(context.applicationContext) }
    var projects by remember { mutableStateOf(store.loadAll()) }
    var title by remember { mutableStateOf("") }
    var selectedFormat by remember { mutableStateOf(GlobalProductionFormat.KOREAN_DRAMA) }
    var selectedGenre by remember { mutableStateOf(KoreanDramaGenre.ROMANTIC) }
    var selectedLang by remember { mutableStateOf(GlobalLanguage.KOREAN) }
    var selectedAspect by remember { mutableStateOf("16:9") }
    var selectedEpisodes by remember { mutableIntStateOf(16) }
    var showAgents by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag("global_cinema_drama_card")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Global Cinema & K-Drama Engine (Original Only)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Mission 69 Android Playback & Export stays Priority #1. Zero existing-show copying, zero real actor likeness, ₹0.00 cap. Actual MP4/voice needs free GPU or recording.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(GlobalProductionFormat.entries) { fmt ->
                    FilterChip(
                        selected = selectedFormat == fmt,
                        onClick = {
                            selectedFormat = fmt
                            selectedAspect = fmt.defaultAspectRatio
                        },
                        label = { Text(fmt.label, maxLines = 1) }
                    )
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(KoreanDramaGenre.entries) { g ->
                    FilterChip(
                        selected = selectedGenre == g,
                        onClick = { selectedGenre = g },
                        label = { Text(g.label, maxLines = 1) }
                    )
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(GlobalLanguage.entries) { lang ->
                    FilterChip(
                        selected = selectedLang == lang,
                        onClick = { selectedLang = lang },
                        label = { Text(lang.displayName, maxLines = 1) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("16:9", "9:16").forEach { ratio ->
                    FilterChip(selected = selectedAspect == ratio, onClick = { selectedAspect = ratio }, label = { Text(ratio) })
                }
                listOf(8, 16, 24).forEach { count ->
                    FilterChip(selected = selectedEpisodes == count, onClick = { selectedEpisodes = count }, label = { Text("$count eps") })
                }
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Original Drama / Film Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("global_cinema_title_input")
            )
            Button(
                onClick = {
                    GlobalCinemaDramaEngine.createProjectBlueprint(
                        title = title,
                        format = selectedFormat,
                        kDramaGenre = selectedGenre,
                        primaryLanguage = selectedLang,
                        aspectRatioOverride = selectedAspect,
                        totalEpisodes = selectedEpisodes
                    ).onSuccess { bp ->
                        projects = store.save(bp)
                        title = ""
                        onNotify("Created '${bp.title}' (${bp.format.label}, ${bp.aspectRatio}, ${bp.totalEpisodes} eps).", false)
                    }.onFailure { err ->
                        onNotify(err.message ?: "Blocked by safety/compliance gate.", true)
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("global_cinema_create_btn")
            ) { Text("Create Original Season Blueprint (₹0.00)") }

            projects.reversed().forEach { p ->
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${p.title} • ${p.format.label} (${p.kDramaGenre?.label ?: "Global"})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "${p.primaryLanguage.displayName} • ${p.aspectRatio} • S${p.seasonNumber} (${p.totalEpisodes} eps) • Subs: ${p.subtitleLanguages.joinToString(",")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                projects = store.delete(p.projectId)
                                onNotify("Removed '${p.title}'.", false)
                            }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete project", modifier = Modifier.size(20.dp))
                            }
                        }
                        p.episodesPreview.firstOrNull()?.let { ep1 ->
                            Text("Ep 1: ${ep1.cliffhangerBeat}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { onQueueToPipeline(p) }) { Text("Queue Pipeline") }
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("14 Autonomous Production Agents", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                IconButton(onClick = { showAgents = !showAgents }) {
                    Icon(
                        if (showAgents) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (showAgents) "Hide agents" else "Show agents"
                    )
                }
            }
            if (showAgents) {
                GlobalCinemaAgentRole.entries.forEach { role ->
                    Text("• ${role.title} — ${role.scope}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
