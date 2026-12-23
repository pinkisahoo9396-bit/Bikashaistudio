package com.example.ui.screens.missutoox75

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.example.missutoox75.AdultSeriesProject
import com.example.missutoox75.XxxOttCategory

@Composable
fun AddAuthorizedCatalogDialog(
    onDismiss: () -> Unit,
    onSubmit: (
        title: String,
        synopsis: String,
        categories: List<XxxOttCategory>,
        countryCode: String,
        languageCode: String,
        creatorChannel: String,
        performerAge: Int,
        kycRef: String,
        consentId: String,
        copyrightRef: String,
        streamUrl: String
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var synopsis by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("IN") }
    var language by remember { mutableStateOf("hi") }
    var creator by remember { mutableStateOf("") }
    var performerAge by remember { mutableStateOf("21") }
    var kycRef by remember { mutableStateOf("") }
    var consentId by remember { mutableStateOf("") }
    var copyrightRef by remember { mutableStateOf("") }
    var streamUrl by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Verified 18+ Media Metadata") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "HTTPS (.m3u8/.mpd/.mp4) only. Performer age >= 18, KYC, Consent & Copyright refs are mandatory.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("xxx_add_title_input"))
                OutlinedTextField(synopsis, { synopsis = it }, label = { Text("Synopsis (non-explicit)") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(country, { country = it }, label = { Text("Country") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(language, { language = it }, label = { Text("Language") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(performerAge, { performerAge = it.filter(Char::isDigit) }, label = { Text("Age 18+") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(creator, { creator = it }, label = { Text("Creator Channel") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(kycRef, { kycRef = it }, label = { Text("Performer KYC Ref") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(consentId, { consentId = it }, label = { Text("Consent Document ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(copyrightRef, { copyrightRef = it }, label = { Text("Copyright Ownership Ref") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(streamUrl, { streamUrl = it }, label = { Text("HTTPS Stream URL (.m3u8/.mpd/.mp4)") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("xxx_add_url_input"))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        title, synopsis,
                        listOf(XxxOttCategory.XXX_INTERNATIONAL, XxxOttCategory.VERIFIED_ADULT),
                        country, language, creator,
                        performerAge.toIntOrNull() ?: 0,
                        kycRef, consentId, copyrightRef, streamUrl
                    )
                    onDismiss()
                },
                modifier = Modifier.testTag("xxx_add_confirm_button")
            ) { Text("Verify & Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ReportContentDialog(
    defaultItemId: String,
    onDismiss: () -> Unit,
    onSubmit: (itemId: String, reasonCode: String, details: String) -> Unit
) {
    var itemId by remember { mutableStateOf(defaultItemId) }
    var reason by remember { mutableStateOf("COPYRIGHT_OR_CONSENT_REVIEW") }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report / Takedown Request") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(itemId, { itemId = it }, label = { Text("Content Item ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(reason, { reason = it }, label = { Text("Reason Code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(details, { details = it }, label = { Text("Details") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(itemId, reason, details)
                    onDismiss()
                },
                modifier = Modifier.testTag("xxx_report_confirm_button")
            ) { Text("Submit Report") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ConfirmDeleteCatalogDialog(
    itemTitle: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Remove Catalog Item?") },
        text = { Text("Remove '$itemTitle' from the isolated XXX International catalog metadata? This does not delete any external CDN media.") },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                modifier = Modifier.testTag("xxx_delete_confirm_button")
            ) { Text("Remove") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun CreateSeriesDialog(
    onDismiss: () -> Unit,
    onCreate: (title: String, genre: String, logline: String, lang: String, consentRef: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("18+ Mature Noir Drama") }
    var logline by remember { mutableStateOf("") }
    var lang by remember { mutableStateOf("hi") }
    var consentRef by remember { mutableStateOf("FICTIONAL_ADULT_18PLUS_POLICY") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New M75 Adult Series (18+ Fictional)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Series Title") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("m75_series_title_input"))
                OutlinedTextField(genre, { genre = it }, label = { Text("Genre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(logline, { logline = it }, label = { Text("Story Logline (non-explicit)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(lang, { lang = it }, label = { Text("Language Code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(consentRef, { consentRef = it }, label = { Text("Consent / Policy Ref") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(title, genre, logline, lang, consentRef)
                    onDismiss()
                },
                modifier = Modifier.testTag("m75_series_confirm_button")
            ) { Text("Create Series") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AddEpisodeDialog(
    series: AdultSeriesProject,
    onDismiss: () -> Unit,
    onSave: (seasonNumber: Int, title: String, screenplaySummary: String) -> Unit
) {
    val seasons = series.seasons.ifEmpty { emptyList() }
    var selectedSeason by remember { mutableIntStateOf(seasons.lastOrNull()?.seasonNumber ?: 1) }
    var epTitle by remember { mutableStateOf("") }
    var epSummary by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Episode — ${series.title}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (seasons.size > 1) {
                    Text("Select Season", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(seasons, key = { it.seasonNumber }) { s ->
                            FilterChip(
                                selected = selectedSeason == s.seasonNumber,
                                onClick = { selectedSeason = s.seasonNumber },
                                label = { Text("S${s.seasonNumber}") },
                                modifier = Modifier.testTag("m75_ep_season_${s.seasonNumber}")
                            )
                        }
                    }
                }
                OutlinedTextField(
                    epTitle, { epTitle = it },
                    label = { Text("Episode Title (Season $selectedSeason)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("m75_ep_title_input")
                )
                OutlinedTextField(
                    epSummary, { epSummary = it },
                    label = { Text("Screenplay Summary (non-explicit)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(selectedSeason, epTitle, epSummary)
                    onDismiss()
                },
                modifier = Modifier.testTag("m75_ep_confirm_button")
            ) { Text("Save Episode") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AddCharacterDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, age: Int, role: String, dna: String, consentId: String, realPersonRef: Boolean, refUri: String) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("26") }
    var role by remember { mutableStateOf("Lead Fictional Adult") }
    var dna by remember { mutableStateOf("") }
    var consentId by remember { mutableStateOf("") }
    var realPersonRef by remember { mutableStateOf(false) }
    var refUri by remember { mutableStateOf("") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            refUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Fictional Adult Character (18+)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(name, { name = it }, label = { Text("Character Name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("m75_char_name_input"))
                OutlinedTextField(age, { age = it.filter(Char::isDigit) }, label = { Text("Declared Adult Age (>= 18)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(role, { role = it }, label = { Text("Role") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(dna, { dna = it }, label = { Text("Visual DNA / Continuity Notes") }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = realPersonRef, onCheckedChange = { realPersonRef = it })
                    Text("Uses real-person ref/voice (requires consent ID)", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(consentId, { consentId = it }, label = { Text("Consent Attestation ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("m75_pick_photo_button")
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = "Pick non-explicit reference photo", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(if (refUri.isBlank()) "Pick Reference Photo (Zero-Permission)" else "Change Selected Photo")
                }
                OutlinedTextField(refUri, { refUri = it }, label = { Text("Non-explicit Photo Ref URI (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onAdd(name, age.toIntOrNull() ?: 0, role, dna, consentId, realPersonRef, refUri)
                    onDismiss()
                },
                modifier = Modifier.testTag("m75_char_confirm_button")
            ) { Text("Add Character") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
