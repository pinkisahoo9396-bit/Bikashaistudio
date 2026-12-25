package com.example.ui.components

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Shared playable MP4 video preview component.
 * Renders an extracted MediaMetadataRetriever poster frame at rest and switches to
 * native VideoView playback on Play click, with Play/Pause toggle and error fallback.
 */
@Composable
fun CinemaVideoPlayerBox(
    videoUriString: String,
    modifier: Modifier = Modifier,
    badgeLabel: String = "MP4 PREVIEW",
    autoPlay: Boolean = false
) {
    val context = LocalContext.current
    val trimmedUri = remember(videoUriString) { videoUriString.trim() }
    val uriSafetyError = remember(trimmedUri) {
        when {
            trimmedUri.isBlank() -> "Video URI is empty."
            trimmedUri.startsWith("http://", ignoreCase = true) ||
                trimmedUri.startsWith("javascript:", ignoreCase = true) ||
                trimmedUri.startsWith("data:", ignoreCase = true) ->
                "Cleartext or unsafe video URI blocked. Use https://, local file, or content:// URI."
            else -> null
        }
    }
    var isPlaying by remember(trimmedUri) { mutableStateOf(autoPlay && uriSafetyError == null) }
    var playbackError by remember(trimmedUri) { mutableStateOf<String?>(uriSafetyError) }
    var posterBitmap by remember(trimmedUri) { mutableStateOf<Bitmap?>(null) }
    var durationMs by remember(trimmedUri) { mutableLongStateOf(0L) }
    var videoViewRef by remember(trimmedUri) { mutableStateOf<VideoView?>(null) }

    DisposableEffect(trimmedUri) {
        onDispose {
            runCatching { videoViewRef?.stopPlayback() }
            videoViewRef = null
        }
    }

    LaunchedEffect(trimmedUri, uriSafetyError) {
        playbackError = uriSafetyError
        posterBitmap = null
        durationMs = 0L
        if (uriSafetyError != null) {
            isPlaying = false
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                val parsed = Uri.parse(trimmedUri)
                val path = parsed.path
                when {
                    !path.isNullOrBlank() && File(path).exists() -> retriever.setDataSource(path)
                    trimmedUri.startsWith("content://", ignoreCase = true) -> retriever.setDataSource(context, parsed)
                    trimmedUri.startsWith("https://", ignoreCase = true) ->
                        retriever.setDataSource(trimmedUri, emptyMap())
                    else -> retriever.setDataSource(trimmedUri)
                }
                val durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                durationMs = durStr?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                posterBitmap = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } catch (_: Throwable) {
                // Poster frame extraction is best-effort; VideoView handles playback errors explicitly.
            } finally {
                runCatching { retriever.release() }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(listOf(CharcoalElevated, StudioBackground)))
            .testTag("cinema_video_player_box"),
        contentAlignment = Alignment.Center
    ) {
        if (isPlaying && playbackError == null && uriSafetyError == null) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setVideoURI(Uri.parse(trimmedUri))
                        setOnPreparedListener { mp ->
                            mp.isLooping = true
                            start()
                        }
                        setOnCompletionListener {
                            isPlaying = false
                        }
                        setOnErrorListener { _, what, extra ->
                            playbackError = "Playback error ($what/$extra)"
                            isPlaying = false
                            true
                        }
                        videoViewRef = this
                    }
                },
                update = { view ->
                    if (isPlaying && !view.isPlaying) {
                        runCatching { view.start() }
                    } else if (!isPlaying && view.isPlaying) {
                        runCatching { view.pause() }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val bmp = posterBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Video poster frame",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = File(Uri.parse(trimmedUri).path ?: trimmedUri).name.ifBlank { "Video Clip" },
                        color = TextPrimary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Top-left status badge
        Surface(
            color = StudioBackground.copy(alpha = 0.85f),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(0.5.dp, NeonCyan.copy(alpha = 0.5f)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        ) {
            val durLabel = if (durationMs > 0L) " • ${(durationMs / 1000f).let { "%.1fs".format(it) }}" else ""
            Text(
                text = "$badgeLabel$durLabel",
                color = NeonCyan,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        // Play / Pause button
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(StudioBackground.copy(alpha = 0.72f))
                .border(1.5.dp, if (isPlaying) CinemaGold else if (uriSafetyError != null) KineRed else NeonCyan, CircleShape)
                .clickable(enabled = uriSafetyError == null) {
                    playbackError = null
                    isPlaying = !isPlaying
                    if (!isPlaying) {
                        runCatching { videoViewRef?.pause() }
                    }
                }
                .testTag("cinema_video_play_toggle"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "Pause Video" else "Play Video",
                tint = if (isPlaying) CinemaGold else if (uriSafetyError != null) KineRed else NeonCyan,
                modifier = Modifier.size(30.dp)
            )
        }

        playbackError?.let { err ->
            Surface(
                color = KineRed.copy(alpha = 0.92f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                ) {
                    Text(
                        text = err,
                        color = TextPrimary,
                        fontSize = 10.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (uriSafetyError == null) {
                        IconButton(
                            onClick = {
                                playbackError = null
                                isPlaying = true
                            },
                            modifier = Modifier.testTag("cinema_video_retry_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Retry playback",
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
