package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.media.nextgen.NextGenAvMedia3Bridge
import com.example.media.nextgen.PlaybackQcTracker
import com.example.supremeceo42.Mission69GenuineFilmImporter
import com.example.supremeceo42.Mission69GenuineFilmState
import com.example.ui.components.export17.Media3MoviePreviewPlayer
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Mission69GenuineFilmPlayerCard(
    filmState: Mission69GenuineFilmState?,
    isBusy: Boolean,
    onImportBundledFilm: () -> Unit,
    onImportFromSafUri: (Uri) -> Unit = {},
    onDownloadRemoteFilm: (String) -> Unit,
    onExportToGallery: () -> Unit,
    onPlaybackEvent: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var remoteUrlText by remember { mutableStateOf("") }
    var showRemoteImport by remember { mutableStateOf(false) }
    var playbackQc by remember { mutableStateOf(PlaybackQcTracker()) }

    val safDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onImportFromSafUri(uri)
        }
    }

    val legacyPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onExportToGallery()
        }
    }

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("m69_genuine_film_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Movie,
                    contentDescription = "Genuine Mission 69 AI Film",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "असली AI फिल्म प्लेयर व गैलरी एक्सपोर्ट",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = Mission69GenuineFilmImporter.FILM_FILE_NAME,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (filmState?.isReadyForPlayback == true) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                ) {
                    Text(
                        text = when {
                            filmState?.galleryExported == true -> "GALLERY_SAVED"
                            filmState?.isReadyForPlayback == true -> "SHA256_OK"
                            else -> "READY_IMPORT"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (filmState?.isReadyForPlayback == true) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilmMetaChip("साइज", "2.96 MB")
                        FilmMetaChip("अवधि", "24.52s")
                        FilmMetaChip("कोडेक", "H.264 / AAC")
                        FilmMetaChip("720p", "24 fps")
                        FilmMetaChip(
                            "Room v40",
                            if (filmState?.roomRegistered == true) "REGISTERED" else "PENDING"
                        )
                        FilmMetaChip(
                            "Gallery",
                            if (filmState?.galleryExported == true) "SAVED" else "NOT_EXPORTED"
                        )
                    }
                    Text(
                        text = "SHA-256: ${(filmState?.sha256Hex ?: Mission69GenuineFilmImporter.EXPECTED_SHA256).take(24)}...",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = filmState?.statusMessageHindi
                            ?: "असली AI MP4 इम्पोर्ट करने के लिए नीचे बटन दबाएँ (₹0.00 कैप)।",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    filmState?.lastPlaybackEvent?.takeIf { it.isNotBlank() }?.let { eventText ->
                        Text(
                            text = "ExoPlayer: $eventText",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    filmState?.galleryRelativeLocation?.takeIf { it.isNotBlank() }?.let { loc ->
                        Text(
                            text = "गैलरी पथ: $loc",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "नोट: अभी वॉइस ट्रैक espeak-ng फ़ॉलबैक है और भौतिक डिवाइस प्लेबैक सत्यापन लंबित है।",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onImportBundledFilm,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("m69_import_genuine_film_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = "Import and verify genuine AI MP4",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (filmState?.isReadyForPlayback == true) "पुनः सत्यापित करें" else "इम्पोर्ट व Room सेव",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = { showRemoteImport = !showRemoteImport },
                    enabled = !isBusy,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("m69_toggle_remote_import_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudDownload,
                        contentDescription = "Toggle secure HTTPS remote MP4 import",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    safDocumentLauncher.launch(arrayOf("video/mp4", "video/*"))
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("m69_import_saf_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.FolderOpen,
                    contentDescription = "Import AI Film from phone using Android Storage Access Framework",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Import AI Film — SAF से डाउनलोड MP4 चुनें",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (showRemoteImport) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = remoteUrlText,
                        onValueChange = { remoteUrlText = it },
                        label = { Text("Secure HTTPS MP4 URL (SHA-256 सत्यापित)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("m69_remote_url_input")
                    )
                    OutlinedButton(
                        onClick = { onDownloadRemoteFilm(remoteUrlText) },
                        enabled = !isBusy && remoteUrlText.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("m69_download_remote_btn")
                    ) {
                        Text("HTTPS से डाउनलोड व सत्यापित करें")
                    }
                }
            }

            // Real Media3 ExoPlayer with Play, Pause, Resume, Replay, -5s/+5s Skip & Seek Bar
            Media3MoviePreviewPlayer(
                mp4PathOrUri = filmState?.localFilePath,
                movieTitle = "Adya: First Dawn (Mission 69 • 24.52s)",
                onPlaybackEvent = { ev ->
                    playbackQc = NextGenAvMedia3Bridge.updatePlaybackTracker(playbackQc, ev)
                    onPlaybackEvent(ev)
                }
            )

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("m69_nextgen_av_status_box")
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "NextGen A/V Sync Engine • मूल M69 MP4 सुरक्षित (Unmodified)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Transport: ${if (playbackQc.allCoreTransportControlsVerified) "PLAY/PAUSE/SEEK OK" else "DEVICE_PLAYBACK_PENDING"} • Lip-Sync: CONFIGURATION_REQUIRED",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = {
                    val needsLegacyPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                        filmState?.storagePermissionStatus?.isGranted == false
                    if (needsLegacyPermission) {
                        legacyPermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    } else {
                        onExportToGallery()
                    }
                },
                enabled = !isBusy && filmState?.isReadyForPlayback == true,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("m69_export_gallery_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.SaveAlt,
                    contentDescription = "Export MP4 to Android Gallery",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (filmState?.galleryExported == true) {
                        "गैलरी में पुनः एक्सपोर्ट करें (Movies/BikashAIStudio)"
                    } else {
                        "Android Gallery में एक्सपोर्ट करें (Movies/BikashAIStudio)"
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FilmMetaChip(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            Text(
                text = label.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
