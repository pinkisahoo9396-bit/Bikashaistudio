package com.example.ui.screens.samyambrain

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.globalstudio.MicroDramaBlueprintGenerator
import com.example.globalstudio.MicroDramaBlueprintStore
import com.example.globalstudio.MicroDramaFormatType

@Composable
fun MicroDramaStudioCard(
    onNotify: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val store = remember(context) { MicroDramaBlueprintStore(context.applicationContext) }
    var blueprints by remember { mutableStateOf(store.loadAll()) }
    var title by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("Mystery Thriller") }
    var selectedFormat by remember { mutableStateOf(MicroDramaFormatType.VERTICAL_SHORT_DRAMA) }
    var selectedLang by remember { mutableStateOf("hi") }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag("micro_drama_studio_card")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Audio Serial & Vertical 9:16 Micro-Drama Studio",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Original episodic blueprints (2–5 min audio serials & 60–90s vertical 9:16 dramas). Actual neural voice/video requires free GPU or recording.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(MicroDramaFormatType.entries) { fmt ->
                    FilterChip(
                        selected = selectedFormat == fmt,
                        onClick = { selectedFormat = fmt },
                        label = { Text(fmt.label, maxLines = 1) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("hi", "en", "or").forEach { lang ->
                    FilterChip(
                        selected = selectedLang == lang,
                        onClick = { selectedLang = lang },
                        label = { Text(lang.uppercase()) }
                    )
                }
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Series Title (non-explicit)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("micro_drama_title_input")
            )
            OutlinedTextField(
                value = genre,
                onValueChange = { genre = it },
                label = { Text("Genre") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    MicroDramaBlueprintGenerator.generateSeriesBlueprint(
                        title = title,
                        genre = genre,
                        format = selectedFormat,
                        primaryLanguage = selectedLang,
                        totalEpisodes = 30
                    ).onSuccess { bp ->
                        blueprints = store.saveBlueprint(bp)
                        title = ""
                        onNotify("Saved '${bp.title}' (${bp.format.label}, ${bp.totalPlannedEpisodes} eps plan).", false)
                    }.onFailure { err ->
                        onNotify(err.message ?: "Blocked by compliance gate.", true)
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("micro_drama_create_btn")
            ) {
                Text("Generate Micro-Drama Blueprint (₹0.00)")
            }
            blueprints.takeLast(2).reversed().forEach { bp ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "${bp.title} • ${bp.format.aspectRatio} • ${bp.primaryLanguage.uppercase()} (${bp.totalPlannedEpisodes} eps)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        bp.episodesPreview.firstOrNull()?.let { ep1 ->
                            Text(ep1.openingHook, style = MaterialTheme.typography.labelSmall)
                            Text(ep1.cliffhangerEnding, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
