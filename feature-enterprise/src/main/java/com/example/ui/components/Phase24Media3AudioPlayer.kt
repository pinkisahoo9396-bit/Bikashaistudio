package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.audio24.AudioContainerValidator
import com.example.ui.theme.*
import java.io.File

/**
 * Real Media3 ExoPlayer audio preview bar for verified on-disk audio files.
 * Never simulates or fakes playback when a file is missing or fails binary header validation.
 */
@Composable
fun Phase24Media3AudioPlayer(
    audioFilePath: String,
    label: String,
    onClose: () -> Unit,
    enableNativePlayer: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val inspected = remember(audioFilePath) {
        AudioContainerValidator.inspectFile(File(audioFilePath))
    }

    var isPlaying by remember(audioFilePath) { mutableStateOf(false) }

    val exoPlayer = remember(audioFilePath, inspected.isValidAudioContainer, enableNativePlayer) {
        if (enableNativePlayer && inspected.isValidAudioContainer) {
            runCatching {
                ExoPlayer.Builder(context).build().apply {
                    setMediaItem(MediaItem.fromUri(Uri.fromFile(File(audioFilePath))))
                    prepare()
                }
            }.getOrNull()
        } else {
            null
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }
        exoPlayer?.addListener(listener)
        onDispose {
            exoPlayer?.removeListener(listener)
            runCatching { exoPlayer?.release() }
        }
    }

    Surface(
        color = StudioSurfaceVariant,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            1.dp,
            if (inspected.isValidAudioContainer) CyberCyan.copy(alpha = 0.6f) else CrimsonRed.copy(alpha = 0.7f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("phase24_audio_player_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (inspected.isValidAudioContainer) Icons.Default.GraphicEq else Icons.Default.ErrorOutline,
                contentDescription = "Audio playback status",
                tint = if (inspected.isValidAudioContainer) CyberCyan else CrimsonRed,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (inspected.isValidAudioContainer) {
                        "${inspected.formatLabel} • ${inspected.durationMs}ms • ${inspected.fileSizeBytes} bytes"
                    } else {
                        inspected.detail
                    },
                    color = if (inspected.isValidAudioContainer) TextSecondary else CrimsonRed,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (inspected.isValidAudioContainer) {
                IconButton(
                    onClick = {
                        val p = exoPlayer ?: return@IconButton
                        if (p.isPlaying) {
                            p.pause()
                        } else {
                            if (p.playbackState == Player.STATE_ENDED) p.seekTo(0L)
                            p.play()
                        }
                    },
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("phase24_audio_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause audio preview" else "Play audio preview",
                        tint = CinemaGold
                    )
                }
                IconButton(
                    onClick = {
                        exoPlayer?.pause()
                        exoPlayer?.seekTo(0L)
                        isPlaying = false
                    },
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("phase24_audio_stop_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Stop,
                        contentDescription = "Stop audio preview",
                        tint = TextSecondary
                    )
                }
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("phase24_audio_close_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close audio player",
                    tint = TextSecondary
                )
            }
        }
    }
}
