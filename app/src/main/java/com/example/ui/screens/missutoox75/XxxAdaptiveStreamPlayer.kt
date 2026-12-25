package com.example.ui.screens.missutoox75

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.missutoox75.OttCatalogItem
import com.example.missutoox75.StreamingHealthCheck
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Adaptive Media3 / ExoPlayer streaming player supporting HTTPS HLS (.m3u8), DASH (.mpd),
 * and MP4 playback with subtitle track selection, retry recovery, and safe lifecycle release.
 */
@Composable
fun XxxAdaptiveStreamPlayer(
    item: OttCatalogItem,
    mediaItem: MediaItem?,
    health: StreamingHealthCheck?,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onProgressSampled: (Long, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var retryToken by remember(item.itemId) { mutableStateOf(0) }
    var isSeeking by remember(item.itemId, mediaItem) { mutableStateOf(false) }
    var isPlaying by remember(item.itemId, mediaItem, retryToken) { mutableStateOf(false) }
    var playbackError by remember(item.itemId, mediaItem, retryToken) { mutableStateOf<String?>(null) }
    var positionMs by remember(item.itemId, mediaItem) { mutableLongStateOf(0L) }
    var durationMs by remember(item.itemId, mediaItem) { mutableLongStateOf(item.durationSeconds.coerceAtLeast(0) * 1000L) }
    var subtitlesEnabled by remember(item.itemId) { mutableStateOf(true) }

    val canPlay = health?.canAttemptExoPlayer == true && mediaItem != null

    val exoPlayer: ExoPlayer? = remember(context, mediaItem, canPlay, retryToken) {
        if (!canPlay) null
        else try {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(mediaItem)
                prepare()
            }
        } catch (t: Throwable) {
            playbackError = "ExoPlayer unavailable: ${t.localizedMessage ?: t::class.java.simpleName}"
            null
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                val rawDur = runCatching { exoPlayer?.duration ?: C.TIME_UNSET }.getOrDefault(C.TIME_UNSET)
                if (rawDur != C.TIME_UNSET && rawDur > 0L) durationMs = rawDur
                if (state == Player.STATE_ENDED) {
                    isPlaying = false
                    onProgressSampled(durationMs, durationMs)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isPlaying = false
                playbackError = "Stream error (${error.errorCodeName}): check HTTPS URL or network."
            }
        }
        exoPlayer?.addListener(listener)
        onDispose {
            val cur = runCatching { exoPlayer?.currentPosition ?: 0L }.getOrDefault(0L)
            if (cur > 0L) onProgressSampled(cur, durationMs)
            exoPlayer?.removeListener(listener)
            exoPlayer?.release()
        }
    }

    LaunchedEffect(exoPlayer, subtitlesEnabled) {
        exoPlayer?.let { player ->
            player.trackSelectionParameters = player.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitlesEnabled)
                .build()
        }
    }

    LaunchedEffect(exoPlayer, isPlaying, isSeeking) {
        while (exoPlayer != null && isPlaying) {
            if (!isSeeking) {
                positionMs = runCatching { exoPlayer.currentPosition.coerceAtLeast(0L) }.getOrDefault(positionMs)
            }
            delay(500L)
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("xxx_adaptive_player_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.protocol.name} • ${item.countryCode} • ${item.languageCode.uppercase(Locale.US)} • ${item.creatorChannel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("xxx_player_favorite_button")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                        tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                contentAlignment = Alignment.Center
            ) {
                if (exoPlayer != null && playbackError == null) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = false
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                player = exoPlayer
                            }
                        },
                        update = { view -> view.player = exoPlayer },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = "Playback readiness status",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = playbackError ?: health?.message ?: "Awaiting device ExoPlayer playback.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (playbackError != null) {
                            Button(
                                onClick = { retryToken += 1 },
                                modifier = Modifier.testTag("xxx_player_retry_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Retry stream", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Retry Stream")
                            }
                        }
                    }
                }
            }

            if (durationMs > 0L) {
                Slider(
                    value = positionMs.coerceIn(0L, durationMs).toFloat(),
                    enabled = exoPlayer != null && playbackError == null,
                    onValueChange = { target ->
                        isSeeking = true
                        positionMs = target.toLong().coerceIn(0L, durationMs)
                    },
                    onValueChangeFinished = {
                        isSeeking = false
                        exoPlayer?.seekTo(positionMs)
                    },
                    valueRange = 0f..durationMs.toFloat(),
                    modifier = Modifier.testTag("xxx_player_seek_slider")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            val next = (positionMs - 10_000L).coerceAtLeast(0L)
                            positionMs = next
                            exoPlayer?.seekTo(next)
                        },
                        enabled = exoPlayer != null && playbackError == null,
                        modifier = Modifier.testTag("xxx_player_replay_10")
                    ) {
                        Icon(Icons.Default.Replay10, contentDescription = "Seek back 10 seconds")
                    }
                    IconButton(
                        onClick = {
                            val player = exoPlayer ?: return@IconButton
                            if (player.isPlaying) {
                                player.pause()
                                onProgressSampled(player.currentPosition, durationMs)
                            } else {
                                if (player.playbackState == Player.STATE_ENDED) {
                                    player.seekTo(0L)
                                    positionMs = 0L
                                }
                                player.play()
                            }
                        },
                        enabled = exoPlayer != null && playbackError == null,
                        modifier = Modifier.testTag("xxx_player_play_pause")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause playback" else "Play stream"
                        )
                    }
                    IconButton(
                        onClick = {
                            val max = if (durationMs > 0L) durationMs else Long.MAX_VALUE
                            val next = (positionMs + 10_000L).coerceAtMost(max)
                            positionMs = next
                            exoPlayer?.seekTo(next)
                        },
                        enabled = exoPlayer != null && playbackError == null,
                        modifier = Modifier.testTag("xxx_player_forward_10")
                    ) {
                        Icon(Icons.Default.Forward10, contentDescription = "Seek forward 10 seconds")
                    }
                }

                FilterChip(
                    selected = subtitlesEnabled,
                    enabled = exoPlayer != null,
                    onClick = {
                        subtitlesEnabled = !subtitlesEnabled
                    },
                    label = { Text("CC (${item.subtitles.size})") },
                    leadingIcon = {
                        Icon(Icons.Default.ClosedCaption, contentDescription = "Toggle subtitles", modifier = Modifier.size(18.dp))
                    },
                    modifier = Modifier.testTag("xxx_player_cc_toggle")
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "KYC: ${item.performerKycRef} • Consent: ${item.consentDocumentId} • Copyright: ${item.copyrightOwnershipRef}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(8.dp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
