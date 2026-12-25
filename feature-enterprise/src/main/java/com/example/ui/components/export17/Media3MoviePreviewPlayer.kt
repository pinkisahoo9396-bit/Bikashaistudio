package com.example.ui.components.export17

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Forward5
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Replay5
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianCore
import com.example.ui.theme.StudioSurfaceVariant
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

/**
 * Embedded Final Movie Preview Player powered by Android Media3 ExoPlayer.
 * Only plays verified non-empty MP4 files and releases hardware codecs safely via DisposableEffect.
 * Supports Play, Pause, Resume, Replay, -5s/+5s Skip, and interactive Seek bar.
 */
@Composable
fun Media3MoviePreviewPlayer(
    mp4PathOrUri: String?,
    movieTitle: String,
    modifier: Modifier = Modifier,
    onPlaybackEvent: ((String) -> Unit)? = null
) {
    val context = LocalContext.current

    val verifiedFile = remember(mp4PathOrUri) {
        if (mp4PathOrUri.isNullOrBlank()) null
        else if (mp4PathOrUri.startsWith("content://", ignoreCase = true)) null
        else File(mp4PathOrUri).takeIf { it.exists() && it.length() > 0L }
    }
    val resolvedUri: Uri? = remember(mp4PathOrUri, verifiedFile) {
        when {
            mp4PathOrUri.isNullOrBlank() -> null
            mp4PathOrUri.startsWith("content://", ignoreCase = true) -> Uri.parse(mp4PathOrUri)
            verifiedFile != null -> Uri.fromFile(verifiedFile)
            else -> null
        }
    }

    var retryToken by remember(resolvedUri) { mutableStateOf(0) }
    var isSeeking by remember(resolvedUri) { mutableStateOf(false) }
    var isPlaying by remember(resolvedUri, retryToken) { mutableStateOf(false) }
    var playbackState by remember(resolvedUri, retryToken) { mutableStateOf(Player.STATE_IDLE) }
    var playbackVerifiedReady by remember(resolvedUri, retryToken) { mutableStateOf(false) }
    var playbackError by remember(resolvedUri, retryToken) { mutableStateOf<String?>(null) }
    var currentPositionMs by remember(resolvedUri, retryToken) { mutableLongStateOf(0L) }
    var totalDurationMs by remember(resolvedUri, retryToken) { mutableLongStateOf(0L) }

    val exoPlayer: ExoPlayer? = remember(context, resolvedUri, retryToken) {
        if (resolvedUri == null) null
        else try {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(resolvedUri))
                prepare()
            }
        } catch (t: Throwable) {
            playbackError = "Media3 ExoPlayer unavailable in this runtime: ${t.localizedMessage ?: t::class.java.simpleName}"
            null
        }
    }

    DisposableEffect(exoPlayer) {
        isPlaying = false
        currentPositionMs = 0L
        totalDurationMs = 0L
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                playbackState = state
                val rawDur = runCatching { exoPlayer?.duration ?: C.TIME_UNSET }.getOrDefault(C.TIME_UNSET)
                if (rawDur != C.TIME_UNSET && rawDur > 0L) {
                    totalDurationMs = rawDur
                }
                if (state == Player.STATE_READY) {
                    playbackVerifiedReady = true
                    onPlaybackEvent?.invoke("STATE_READY (duration=${totalDurationMs}ms)")
                } else if (state == Player.STATE_ENDED) {
                    isPlaying = false
                    currentPositionMs = totalDurationMs
                    onPlaybackEvent?.invoke("STATE_ENDED (played_to_end)")
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (playing) {
                    playbackVerifiedReady = true
                    val pos = runCatching { exoPlayer?.currentPosition ?: 0L }.getOrDefault(0L)
                    onPlaybackEvent?.invoke("PLAYING (pos=${pos}ms)")
                } else if (playbackState == Player.STATE_READY) {
                    currentPositionMs = runCatching { exoPlayer?.currentPosition ?: 0L }.getOrDefault(0L).coerceAtLeast(0L)
                    onPlaybackEvent?.invoke("PAUSED (pos=${currentPositionMs}ms)")
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val msg = "Playback error (${error.errorCodeName}): ${error.localizedMessage ?: "Unsupported codec"}"
                playbackError = msg
                isPlaying = false
                playbackVerifiedReady = false
                onPlaybackEvent?.invoke("ERROR: $msg")
            }
        }
        exoPlayer?.addListener(listener)
        onDispose {
            try {
                exoPlayer?.removeListener(listener)
                exoPlayer?.release()
            } catch (_: Exception) {
                // Ignore cleanup exceptions on headless/test environments
            }
        }
    }

    // Smoothly poll current playback position while player exists and is ready/playing
    LaunchedEffect(exoPlayer, isPlaying, playbackState, isSeeking) {
        while (exoPlayer != null && (isPlaying || playbackState == Player.STATE_READY)) {
            if (!isSeeking) {
                runCatching {
                    val rawDur = exoPlayer.duration
                    if (rawDur != C.TIME_UNSET && rawDur > 0L) {
                        totalDurationMs = rawDur
                    }
                    currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                }
            }
            if (!isPlaying) break
            delay(250L)
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(1.dp, if (resolvedUri != null) NeonGold.copy(alpha = 0.45f) else CharcoalBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("final_movie_preview_player_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Movie,
                        contentDescription = "Final Movie Preview",
                        tint = NeonGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "FINAL MOVIE PREVIEW PLAYER",
                            color = NeonGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = movieTitle,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    color = if (resolvedUri != null) NeonEmerald.copy(alpha = 0.16f) else StudioSurfaceVariant,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, if (resolvedUri != null) NeonEmerald.copy(alpha = 0.5f) else CharcoalBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (resolvedUri != null) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = if (resolvedUri != null) NeonEmerald else TextSecondary,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        val badgeText = when {
                            resolvedUri == null -> "NO VERIFIED MP4"
                            playbackError != null -> "PLAYBACK ERROR"
                            isPlaying -> "PLAYING (VERIFIED)"
                            playbackVerifiedReady -> "EXOPLAYER READY"
                            playbackState == Player.STATE_BUFFERING -> "LOADING MP4..."
                            else -> "MEDIA3 EXOPLAYER"
                        }
                        Text(
                            text = badgeText,
                            color = if (resolvedUri != null && playbackError == null) NeonEmerald else TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(ObsidianCore, DeepCharcoal)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                when {
                    exoPlayer != null && playbackError == null -> {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    player = exoPlayer
                                    useController = true
                                    layoutParams = FrameLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                }
                            },
                            update = { view ->
                                if (view.player !== exoPlayer) {
                                    view.player = exoPlayer
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("media3_exoplayer_view")
                        )
                    }
                    playbackError != null -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = "Playback warning",
                                tint = NeonAmber,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = playbackError ?: "Unable to initialize preview playback.",
                                color = TextPrimary,
                                fontSize = 12.sp
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { retryToken += 1 },
                                border = BorderStroke(1.dp, NeonAmber),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("preview_retry_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Replay,
                                    contentDescription = "Retry playback",
                                    tint = NeonAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("RETRY PLAYBACK", color = NeonAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    else -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Awaiting rendered MP4",
                                tint = TextSecondary,
                                modifier = Modifier.size(38.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Complete an MP4 export or pick a verified export from History to preview.",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            if (verifiedFile != null) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "Verified Size: %.2f MB",
                            verifiedFile.length() / (1024.0 * 1024.0)
                        ),
                        color = CyberCyan,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = verifiedFile.name,
                        color = TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }

            if (exoPlayer != null) {
                Spacer(Modifier.height(10.dp))
                val effectiveDurationMs = totalDurationMs.coerceAtLeast(1L)
                val sliderFraction = (currentPositionMs.toFloat() / effectiveDurationMs.toFloat()).coerceIn(0f, 1f)
                val isResumable = !isPlaying && currentPositionMs > 0L && playbackState != Player.STATE_ENDED

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatPlaybackTime(currentPositionMs),
                        color = CyberCyan,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.testTag("preview_position_text")
                    )
                    Text(
                        text = if (totalDurationMs > 0L) formatPlaybackTime(totalDurationMs) else "--:--",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.testTag("preview_duration_text")
                    )
                }

                Slider(
                    value = if (totalDurationMs > 0L) sliderFraction else 0f,
                    enabled = totalDurationMs > 0L && playbackError == null,
                    onValueChange = { fraction ->
                        isSeeking = true
                        val targetMs = (fraction * effectiveDurationMs).toLong().coerceIn(0L, effectiveDurationMs)
                        currentPositionMs = targetMs
                    },
                    onValueChangeFinished = {
                        isSeeking = false
                        runCatching {
                            exoPlayer.seekTo(currentPositionMs)
                            onPlaybackEvent?.invoke("SEEK (pos=${currentPositionMs}ms)")
                        }
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = NeonGold,
                        activeTrackColor = NeonGold,
                        inactiveTrackColor = CharcoalBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preview_seek_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val target = (exoPlayer.currentPosition - 5_000L).coerceAtLeast(0L)
                            exoPlayer.seekTo(target)
                            currentPositionMs = target
                            onPlaybackEvent?.invoke("SEEK_BACK_5S (pos=${target}ms)")
                        },
                        enabled = playbackError == null && totalDurationMs > 0L,
                        modifier = Modifier.testTag("preview_seek_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Replay5,
                            contentDescription = "Seek back 5 seconds",
                            tint = CyberCyan
                        )
                    }

                    Button(
                        onClick = {
                            if (exoPlayer.isPlaying) {
                                exoPlayer.pause()
                                currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                            } else {
                                if (exoPlayer.playbackState == Player.STATE_ENDED) {
                                    exoPlayer.seekTo(0L)
                                    currentPositionMs = 0L
                                }
                                exoPlayer.play()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonGold,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("preview_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = when {
                                isPlaying -> "Pause preview"
                                isResumable -> "Resume preview"
                                else -> "Play preview"
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when {
                                isPlaying -> "PAUSE"
                                isResumable -> "RESUME"
                                else -> "PLAY PREVIEW"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }

                    IconButton(
                        onClick = {
                            val maxPos = if (totalDurationMs > 0L) totalDurationMs else Long.MAX_VALUE
                            val target = (exoPlayer.currentPosition + 5_000L).coerceAtMost(maxPos)
                            exoPlayer.seekTo(target)
                            currentPositionMs = target
                            onPlaybackEvent?.invoke("SEEK_FORWARD_5S (pos=${target}ms)")
                        },
                        enabled = playbackError == null && totalDurationMs > 0L,
                        modifier = Modifier.testTag("preview_seek_forward_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Forward5,
                            contentDescription = "Seek forward 5 seconds",
                            tint = CyberCyan
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            exoPlayer.seekTo(0L)
                            currentPositionMs = 0L
                            exoPlayer.play()
                            onPlaybackEvent?.invoke("REPLAY (pos=0ms)")
                        },
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("preview_replay_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Replay,
                            contentDescription = "Replay from start",
                            tint = CyberCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("REPLAY", color = CyberCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun formatPlaybackTime(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L)) / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}
