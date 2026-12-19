package com.example.ui.components

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.ObsidianCore
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.video23.HttpsSecureVideoBackendGateway
import java.io.File

/**
 * Real Android Media3 ExoPlayer preview component for verified Phase 23 generated MP4 clips.
 * Never fakes video playback: if the local file is missing or fails MP4 ftyp header validation,
 * an honest diagnostic placeholder is rendered instead.
 */
@OptIn(UnstableApi::class)
@Composable
fun Phase23Media3VideoPlayer(
    filePath: String?,
    title: String,
    modifier: Modifier = Modifier,
    enableNativePlayerInTests: Boolean = true
) {
    val context = LocalContext.current
    val verifiedFile = remember(filePath) {
        filePath?.takeIf { it.isNotBlank() }?.let { path ->
            val file = File(path)
            if (file.exists() && file.length() >= 12L) {
                val header = runCatching {
                    file.inputStream().use { input ->
                        val buf = ByteArray(12)
                        val read = input.read(buf)
                        if (read == 12) buf else ByteArray(0)
                    }
                }.getOrDefault(ByteArray(0))
                if (HttpsSecureVideoBackendGateway.isValidMp4Container(header)) file else null
            } else {
                null
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianCore)
            .border(1.dp, CharcoalBorder, RoundedCornerShape(12.dp))
            .testTag("phase23_video_player_box"),
        contentAlignment = Alignment.Center
    ) {
        if (verifiedFile == null) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.BrokenImage,
                    contentDescription = "No verified MP4 available",
                    tint = TextSecondary,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = if (filePath.isNullOrBlank()) {
                        "Select a generated clip to preview"
                    } else {
                        "Local MP4 file missing or failed container verification"
                    },
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Real Media3 ExoPlayer activates only for verified provider-generated MP4 clips.",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else if (!enableNativePlayerInTests) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayCircle,
                    contentDescription = "Verified MP4 Ready",
                    tint = CinemaGold,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Verified MP4 ready (${verifiedFile.length()} bytes)",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
        } else {
            val exoPlayer = remember(verifiedFile.absolutePath) {
                runCatching {
                    ExoPlayer.Builder(context).build().apply {
                        setMediaItem(MediaItem.fromUri(Uri.fromFile(verifiedFile)))
                        prepare()
                        playWhenReady = false
                    }
                }.getOrNull()
            }

            DisposableEffect(exoPlayer) {
                onDispose {
                    runCatching { exoPlayer?.release() }
                }
            }

            if (exoPlayer != null) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = true
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    update = { view ->
                        view.player = exoPlayer
                    }
                )
            } else {
                Text(
                    text = "Media3 ExoPlayer unavailable in this runtime environment.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}
