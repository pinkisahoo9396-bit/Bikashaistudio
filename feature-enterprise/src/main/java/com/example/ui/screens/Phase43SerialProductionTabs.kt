package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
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
import com.example.serialtv43.Phase43SerialNetworkUiState
import com.example.serialtv43.Phase43SerialNetworkViewModel
import com.example.serialtv43.SerialGenre
import com.example.serialtv43.SerialProductionStage

@Composable
fun Serial43ShowsAndContinuityTab(
    uiState: Phase43SerialNetworkUiState,
    viewModel: Phase43SerialNetworkViewModel
) {
    var titleInput by rememberSaveable { mutableStateOf("") }
    var premiseInput by rememberSaveable { mutableStateOf("") }
    var selectedGenreIdx by rememberSaveable { mutableStateOf(0) }
    var selectedLang by rememberSaveable { mutableStateOf("hi") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("ser43_serials_list")
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "नया 1,000-एपिसोड AI सीरियल बनाएँ (Autonomous Serial Creator)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("सीरियल का नाम (जैसे Bharat Ki Nayi Kahani)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ser43_new_serial_title_input")
                    )
                    OutlinedTextField(
                        value = premiseInput,
                        onValueChange = { premiseInput = it },
                        label = { Text("मुख्य कहानी विचार / Story Universe") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ser43_new_serial_premise_input")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SerialGenre.entries.take(6).indices.toList(), key = { it }) { idx ->
                            val g = SerialGenre.entries[idx]
                            FilterChip(
                                selected = selectedGenreIdx == idx,
                                onClick = { selectedGenreIdx = idx },
                                label = { Text(g.displayHindi) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("hi" to "हिन्दी", "en" to "EN", "or" to "ଓଡ଼ିଆ", "ta" to "தமிழ்").forEach { (c, lbl) ->
                            FilterChip(
                                selected = selectedLang == c,
                                onClick = { selectedLang = c },
                                label = { Text(lbl) }
                            )
                        }
                    }
                    Button(
                        onClick = {
                            viewModel.createOriginalSerial(
                                title = titleInput,
                                titleHindi = titleInput,
                                premise = premiseInput,
                                genre = SerialGenre.entries[selectedGenreIdx],
                                languageCode = selectedLang
                            )
                            titleInput = ""
                            premiseInput = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ser43_create_serial_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("1,000-एपिसोड सीरियल लॉन्च करें")
                    }
                }
            }
        }

        items(uiState.shows, key = { it.serialId }) { show ->
            val continuity = uiState.continuities.firstOrNull { it.serialId == show.serialId }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "${show.title} (${show.titleHindi})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${show.genre} • ${show.episodesCreatedCount}/${show.targetEpisodeCount} एपिसोड • बफ़र: ${show.verifiedBufferCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Serial43StatusChip(if (show.isOwnerApprovedBackup) "BACKUP READY" else show.categoryShelf)
                    }
                    Text(text = show.universePremise, style = MaterialTheme.typography.bodySmall)
                    if (continuity != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "कंटिन्यूटी बाइबल (Character DNA & Timeline • रोके गए विरोधाभास: ${continuity.contradictionsBlockedCount})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("DNA: ${continuity.characterDnaSummary}", style = MaterialTheme.typography.labelSmall)
                                Text("परिवार/रिश्ते: ${continuity.familyTrees} | रहस्य: ${continuity.unresolvedMysteries}", style = MaterialTheme.typography.labelSmall)
                                Text("पिछला एपिसोड: ${continuity.previousEpisodeSummary}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    if (!show.isOwnerApprovedBackup) {
                        OutlinedButton(
                            onClick = {
                                val nextEp = show.episodesCreatedCount + 1
                                viewModel.generateNextEpisode(
                                    serialId = show.serialId,
                                    title = "Episode $nextEp: New Twist",
                                    plotBeat = "Continues Season ${(nextEp - 1) / 100 + 1} storyline while honoring Character DNA.",
                                    durationMinutes = show.defaultEpisodeMinutes
                                )
                            },
                            modifier = Modifier.testTag("ser43_gen_ep_${show.serialId}")
                        ) {
                            Text("अगला 10-मिनट एपिसोड बनाएँ (Continuity Check)")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Serial43ProductionQueueTab(
    uiState: Phase43SerialNetworkUiState,
    viewModel: Phase43SerialNetworkViewModel
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("ser43_queue_list")
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "12-चरण स्वचालित प्रोडक्शन पाइपलाइन और 7-पॉइंट QC",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SerialProductionStage.entries, key = { it.orderIndex }) { stage ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "${stage.orderIndex}. ${stage.labelHindi}",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Button(
                        onClick = { viewModel.inspectQueuesAndRecover() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ser43_inspect_recover_button")
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("ऑटो-रिपेयर और प्रोडक्शन कतार जाँचें")
                    }
                }
            }
        }

        items(uiState.recentEpisodes, key = { it.episodeId }) { ep ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "S${ep.seasonNumber}E${ep.episodeNumber} • ${ep.episodeTitle} (${ep.durationMinutes}m)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Serial43StatusChip(ep.broadcastStatus)
                    }
                    Text(
                        text = "चरण: ${ep.currentStageCode} • 7-पॉइंट पास: ${if (ep.passesAllSevenChecks()) "हाँ (VERIFIED)" else "नहीं (LOCKED)"} • रीट्राई: ${ep.retryCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(text = ep.scriptSummary, style = MaterialTheme.typography.bodySmall)
                    ep.failureReason?.let { reason ->
                        Text(text = "कारण: $reason", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                    if (!ep.passesAllSevenChecks()) {
                        OutlinedButton(
                            onClick = { viewModel.verifyEpisodeForBuffer(ep.episodeId, ep.serialId) },
                            modifier = Modifier.testTag("ser43_verify_ep_${ep.episodeId}")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("7-पॉइंट QC व बफ़र सत्यापित करें")
                        }
                    }
                }
            }
        }
    }
}
