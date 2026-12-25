package com.example.ui.components.export17

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueuePlayNext
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.media.export17.ExportErrorLogEntry
import com.example.media.export17.ExportHistoryEntry
import com.example.media.export17.ExternalVideoProviderDescriptor
import com.example.media.export17.ExternalVideoProviderStatus
import com.example.media.export17.SupremeExportStatus
import com.example.media.export17.SupremeRenderJobState
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StudioSurfaceVariant
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Rendering Queue Management & Live Progress Indicator Card.
 * Supports cancel active/queued jobs, retry failed/cancelled jobs, reorder queued jobs,
 * preview completed MP4s, and save verified MP4s to Android Gallery.
 */
@Composable
fun RenderQueueManagerCard(
    queueJobs: List<SupremeRenderJobState>,
    onCancelJob: (String) -> Unit,
    onRetryJob: (String) -> Unit,
    onMoveJobUp: (String) -> Unit,
    onRemoveJob: (String) -> Unit,
    onPreviewJob: (SupremeRenderJobState) -> Unit,
    onSaveToGallery: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(1.dp, CharcoalBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("render_queue_manager_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.QueuePlayNext, contentDescription = null, tint = NeonGold, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "RENDERING QUEUE (${queueJobs.size})",
                        color = NeonGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                    )
                }
                val activeCount = queueJobs.count { it.status.isActive || it.status == SupremeExportStatus.QUEUED }
                Surface(
                    color = if (activeCount > 0) CyberCyan.copy(alpha = 0.16f) else StudioSurfaceVariant,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = if (activeCount > 0) "$activeCount ACTIVE" else "IDLE",
                        color = if (activeCount > 0) CyberCyan else TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            if (queueJobs.isEmpty()) {
                Text(
                    text = "No export jobs queued yet. Configure resolution, scene clips, and Hindi/BGM audio sync in Export Studio, then tap 'Enqueue Movie Export'.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    queueJobs.forEach { job ->
                        RenderQueueJobRow(
                            job = job,
                            onCancel = { onCancelJob(job.request.jobId) },
                            onRetry = { onRetryJob(job.request.jobId) },
                            onMoveUp = { onMoveJobUp(job.request.jobId) },
                            onRemove = { onRemoveJob(job.request.jobId) },
                            onPreview = { onPreviewJob(job) },
                            onSaveToGallery = { onSaveToGallery(job.request.jobId) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RenderQueueJobRow(
    job: SupremeRenderJobState,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onMoveUp: () -> Unit,
    onRemove: () -> Unit,
    onPreview: () -> Unit,
    onSaveToGallery: () -> Unit
) {
    val accent = when (job.status) {
        SupremeExportStatus.COMPLETED -> NeonEmerald
        SupremeExportStatus.FAILED -> CrimsonRed
        SupremeExportStatus.CANCELLED -> NeonAmber
        SupremeExportStatus.QUEUED -> TextSecondary
        else -> NeonGold
    }

    Surface(
        color = StudioSurfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("queue_job_item_${job.request.jobId}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = job.request.outputFileName,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${job.request.resolution.shortLabel} • ${job.request.fps}fps • ${job.request.sceneClips.size} clip(s)",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                }

                Surface(
                    color = accent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = job.status.name,
                        color = accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = job.stageMessage,
                color = TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )

            if (job.status.isActive) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Real Render Progress", color = TextSecondary, fontSize = 10.sp)
                    Text(
                        text = "${job.progressPercent}%",
                        color = NeonGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { (job.progressPercent.coerceIn(0, 100)) / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = NeonGold,
                    trackColor = ObsidianBlack
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (job.status == SupremeExportStatus.QUEUED || job.status.isActive) {
                    OutlinedButton(
                        onClick = onCancel,
                        border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("queue_cancel_button_${job.request.jobId}")
                    ) {
                        Icon(Icons.Default.Cancel, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("CANCEL", color = CrimsonRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (job.status == SupremeExportStatus.QUEUED) {
                    IconButton(
                        onClick = onMoveUp,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = "Prioritize queued job", tint = NeonGold)
                    }
                }

                if (job.status == SupremeExportStatus.FAILED || job.status == SupremeExportStatus.CANCELLED) {
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = Color.Black),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("queue_retry_button_${job.request.jobId}")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("RETRY", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (job.status == SupremeExportStatus.COMPLETED && job.verifiedRealMp4) {
                    Button(
                        onClick = onPreview,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = Color.Black),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("queue_preview_button_${job.request.jobId}")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PREVIEW", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onSaveToGallery,
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("queue_save_gallery_button_${job.request.jobId}")
                    ) {
                        Icon(Icons.Default.SaveAlt, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (job.gallerySaved) "IN GALLERY" else "GALLERY",
                            color = CyberCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (job.status.isTerminal) {
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Remove from queue", tint = TextSecondary)
                    }
                }
            }
        }
    }
}

/**
 * Persisted Export History Card showing verified completed MP4 files and past failed/cancelled attempts.
 */
@Composable
fun ExportHistoryCard(
    historyEntries: List<ExportHistoryEntry>,
    onPreviewEntry: (ExportHistoryEntry) -> Unit,
    onSaveEntryToGallery: (ExportHistoryEntry) -> Unit,
    onShareEntry: (ExportHistoryEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFormatter = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.US) }

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(1.dp, CharcoalBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("export_history_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.History, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "EXPORT HISTORY (${historyEntries.size})",
                    color = CyberCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp
                )
            }
            Spacer(Modifier.height(10.dp))

            if (historyEntries.isEmpty()) {
                Text(
                    text = "No export history recorded for this project yet.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    historyEntries.take(15).forEach { entry ->
                        val isVerified = entry.verifiedRealMp4 && entry.status == SupremeExportStatus.COMPLETED.name
                        Surface(
                            color = StudioSurfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (isVerified) NeonEmerald.copy(alpha = 0.45f) else CharcoalBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.outputFileName,
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = entry.status,
                                        color = if (isVerified) NeonEmerald else CrimsonRed,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "%s • %d FPS • %.2f MB • %s",
                                        entry.resolutionLabel,
                                        entry.fps,
                                        entry.fileSizeBytes / (1024.0 * 1024.0),
                                        dateFormatter.format(Date(entry.createdAtMs))
                                    ),
                                    color = TextSecondary,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                val entryError = entry.errorMessage
                                if (!entryError.isNullOrBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = entryError,
                                        color = NeonAmber,
                                        fontSize = 10.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isVerified && !entry.outputFilePath.isNullOrBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { onPreviewEntry(entry) },
                                            border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.6f)),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("PREVIEW", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = { onSaveEntryToGallery(entry) },
                                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Icon(Icons.Default.SaveAlt, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("GALLERY", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                        IconButton(
                                            onClick = { onShareEntry(entry) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = "Share MP4", tint = NeonGold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Download & Export Error Logs Card with SAF `.log` download, FileProvider Share, Copy, and Clear.
 */
@Composable
fun ExportErrorLogsCard(
    errorLogs: List<ExportErrorLogEntry>,
    onDownloadLogFile: () -> Unit,
    onShareLogFile: () -> Unit,
    onCopyLogs: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(1.dp, if (errorLogs.isNotEmpty()) CrimsonRed.copy(alpha = 0.55f) else CharcoalBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("export_error_logs_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.BugReport,
                        contentDescription = null,
                        tint = if (errorLogs.isNotEmpty()) CrimsonRed else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "EXPORT ERROR LOGS (${errorLogs.size})",
                        color = if (errorLogs.isNotEmpty()) CrimsonRed else TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                    )
                }
                if (errorLogs.isNotEmpty()) {
                    IconButton(
                        onClick = onClearLogs,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("clear_error_logs_button")
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear error logs", tint = TextSecondary)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            if (errorLogs.isEmpty()) {
                Text(
                    text = "No rendering or export failures recorded. Any encoder, audio sync, or gallery error will appear here with full diagnostics.",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    errorLogs.take(10).forEach { log ->
                        Surface(
                            color = StudioSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${log.errorCode} • ${log.stage}",
                                        color = CrimsonRed,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = timeFormat.format(Date(log.timestampMs)),
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(log.message, color = TextPrimary, fontSize = 11.sp)
                                val techDetails = log.technicalDetails
                                if (!techDetails.isNullOrBlank()) {
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = techDetails,
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onDownloadLogFile,
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("download_error_log_button")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("DOWNLOAD .LOG", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onShareLogFile,
                    border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_error_log_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = NeonGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("SHARE LOG", color = NeonGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                IconButton(
                    onClick = onCopyLogs,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("copy_error_log_button")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy error logs", tint = TextPrimary)
                }
            }
        }
    }
}

/**
 * Honest External Video Generation Provider Integration Card.
 */
@Composable
fun ExternalVideoProviderBannerCard(
    providers: List<ExternalVideoProviderDescriptor>,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(1.dp, CharcoalBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("external_video_provider_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CloudQueue, contentDescription = null, tint = NeonGold, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "EXTERNAL VIDEO GENERATION PROVIDERS",
                    color = NeonGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Local MP4 export runs on-device via Media3 Transformer & MediaCodec. External cloud video APIs require valid credentials and HTTPS endpoints (never simulated).",
                color = TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
            Spacer(Modifier.height(10.dp))

            if (providers.isEmpty()) {
                Text("Inspecting provider registry...", color = TextSecondary, fontSize = 11.sp)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    providers.forEach { provider ->
                        val isReady = provider.status == ExternalVideoProviderStatus.READY
                        Surface(
                            color = StudioSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = provider.displayName,
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = provider.statusDetail,
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = if (isReady) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                    contentDescription = provider.status.name,
                                    tint = if (isReady) NeonEmerald else NeonAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
