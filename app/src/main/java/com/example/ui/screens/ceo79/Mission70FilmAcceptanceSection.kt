package com.example.ui.screens.ceo79

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.media.export17.AndroidGalleryMediaStoreExporter
import com.example.media.export17.GalleryExporter
import com.example.media.export17.GalleryReopenResult
import com.example.media.export17.GallerySaveResult
import com.example.ui.components.export17.Media3MoviePreviewPlayer
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

data class Mission70FilmState(
    val localFilePath: String? = null,
    val fileSizeBytes: Long = 0L,
    val sha256Hex: String? = null,
    val shaMatched: Boolean = false,
    val galleryExported: Boolean = false,
    val galleryUri: String? = null,
    val galleryReopenVerified: Boolean = false,
    val lastPlaybackEvent: String? = null,
    val statusMessage: String = "Tap Import to verify Adya: Dawn Over Odisha (4.42 MB, ₹0.00)."
) {
    val isReadyForPlayback: Boolean
        get() = !localFilePath.isNullOrBlank() && fileSizeBytes > 0L && shaMatched
}

/**
 * Reuses existing Media3MoviePreviewPlayer & AndroidGalleryMediaStoreExporter
 * for Mission 70's bundled short film with zero schema changes and zero duplicate modules.
 */
object Mission70FilmAcceptanceHelper {
    const val ASSET_PATH = "mission70/adya_dawn_over_odisha_m70_ai_film.mp4"
    const val FILE_NAME = "adya_dawn_over_odisha_m70_ai_film.mp4"
    const val EXPECTED_SIZE_BYTES = 4639663L
    const val EXPECTED_SHA256 = "dabd7a331843fc643abcdfe7232bae5721299df20a312ec3070582488e484f54"

    fun targetFile(context: Context): File = File(File(context.filesDir, "mission70").apply { mkdirs() }, FILE_NAME)

    fun sha256Of(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    suspend fun importAndVerify(context: Context): Mission70FilmState = withContext(Dispatchers.IO) {
        val out = targetFile(context)
        val tmp = File(out.parentFile, "$FILE_NAME.tmp")
        runCatching {
            context.assets.open(ASSET_PATH).use { input ->
                tmp.outputStream().use { output -> input.copyTo(output) }
            }
            if (out.exists()) out.delete()
            if (!tmp.renameTo(out)) {
                tmp.copyTo(out, overwrite = true)
                tmp.delete()
            }
            val size = out.length()
            val sha = sha256Of(out)
            val ok = size == EXPECTED_SIZE_BYTES && sha.equals(EXPECTED_SHA256, ignoreCase = true)
            Mission70FilmState(
                localFilePath = if (ok) out.absolutePath else null,
                fileSizeBytes = size,
                sha256Hex = sha,
                shaMatched = ok,
                statusMessage = if (ok) {
                    "Verified MP4 ($size B, SHA-256 matched). Ready for Media3 playback."
                } else {
                    "Verification failed: size=$size B, sha=${sha.take(16)}..."
                }
            )
        }.getOrElse { err ->
            tmp.delete()
            Mission70FilmState(statusMessage = "Import failed: ${err.message ?: err::class.java.simpleName}")
        }
    }

    suspend fun exportAndReopenVerify(
        current: Mission70FilmState,
        exporter: GalleryExporter
    ): Mission70FilmState = withContext(Dispatchers.IO) {
        val path = current.localFilePath ?: return@withContext current.copy(statusMessage = "Import & verify MP4 first.")
        val file = File(path)
        if (!file.exists()) return@withContext current.copy(statusMessage = "Local MP4 missing; re-import first.")

        when (val save = exporter.saveMp4ToGallery(file, FILE_NAME)) {
            is GallerySaveResult.Saved -> {
                val reopen = exporter.reopenAndVerifyExportedMp4(save.contentUri, EXPECTED_SHA256)
                when (reopen) {
                    is GalleryReopenResult.Verified -> current.copy(
                        galleryExported = true,
                        galleryUri = save.contentUri,
                        galleryReopenVerified = true,
                        statusMessage = "Exported to ${save.relativeLocation} & independently reopened (SHA-256 OK)."
                    )
                    is GalleryReopenResult.Blocked -> current.copy(
                        galleryExported = true,
                        galleryUri = save.contentUri,
                        galleryReopenVerified = false,
                        statusMessage = "Exported to ${save.relativeLocation}; reopen check blocked: ${reopen.reason}"
                    )
                    is GalleryReopenResult.Failed -> current.copy(
                        galleryExported = true,
                        galleryUri = save.contentUri,
                        galleryReopenVerified = false,
                        statusMessage = "Exported, but reopen check failed: ${reopen.reason}"
                    )
                }
            }
            is GallerySaveResult.PermissionRequired -> current.copy(statusMessage = save.message)
            is GallerySaveResult.Failed -> current.copy(statusMessage = "Gallery export failed: ${save.message}")
        }
    }
}

@Composable
fun Mission70FilmAcceptanceCard(
    modifier: Modifier = Modifier,
    initialState: Mission70FilmState = Mission70FilmState(),
    exporterProvider: (Context) -> GalleryExporter = { AndroidGalleryMediaStoreExporter(it) }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exporter = remember(context) { exporterProvider(context) }
    var filmState by remember { mutableStateOf(initialState) }
    var isBusy by remember { mutableStateOf(false) }

    val legacyPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch {
                isBusy = true
                filmState = Mission70FilmAcceptanceHelper.exportAndReopenVerify(filmState, exporter)
                isBusy = false
            }
        }
    }

    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth().testTag("m70_film_acceptance_card")
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Movie, contentDescription = "Mission 70 Short Film", tint = CinemaGold, modifier = Modifier.size(22.dp))
                Column(Modifier.weight(1f)) {
                    Text("MISSION 70 SHORT FILM PLAYER", color = CinemaGold, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    Text("Adya: Dawn Over Odisha (24s • 720p H.264/AAC • Hindi+English SRT)", color = TextPrimary, fontSize = 10.sp)
                }
            }
            Text(
                "4 AI-generated keyframes with Ken Burns motion + 25.2s pure-Kotlin stereo DSP score. Neural diffusion video & TTS/lip-sync remain BLOCKED (₹0.00 cap).",
                color = TextSecondary,
                fontSize = 10.sp
            )
            Text(filmState.statusMessage, color = if (filmState.shaMatched) NeonEmerald else CyberCyan, fontSize = 10.sp)

            Button(
                enabled = !isBusy,
                onClick = {
                    scope.launch {
                        isBusy = true
                        filmState = Mission70FilmAcceptanceHelper.importAndVerify(context)
                        isBusy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground),
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("m70_import_film_btn")
            ) {
                Icon(Icons.Default.Download, contentDescription = "Import Mission 70 MP4", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (filmState.shaMatched) "Re-verify Mission 70 MP4 (SHA-256)" else "Import & Verify Mission 70 MP4", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            Media3MoviePreviewPlayer(
                mp4PathOrUri = filmState.localFilePath,
                movieTitle = "Adya: Dawn Over Odisha (Mission 70 • 24.0s)",
                onPlaybackEvent = { ev -> filmState = filmState.copy(lastPlaybackEvent = ev) }
            )

            OutlinedButton(
                enabled = !isBusy && filmState.isReadyForPlayback,
                onClick = {
                    val perm = exporter.checkStoragePermissionStatus()
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && !perm.isGranted) {
                        legacyPermLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    } else {
                        scope.launch {
                            isBusy = true
                            filmState = Mission70FilmAcceptanceHelper.exportAndReopenVerify(filmState, exporter)
                            isBusy = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("m70_export_gallery_btn")
            ) {
                Icon(Icons.Default.SaveAlt, contentDescription = "Export Mission 70 MP4 to Gallery", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (filmState.galleryReopenVerified) "Re-export & Reopen Verified" else "Export to Gallery & Verify Reopen",
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                "15 Production Depts • Adult 18+ Hard-Block Active • Marketing OAuth Guard Active",
                color = NeonEmerald,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
