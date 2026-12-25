package com.example.ui.screens.captions77

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.captions77.*
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun CaptionCueCard(cue: SubtitleCue, isRtl: Boolean) {
    val dir = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    Surface(
        color = StudioSurfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "#${cue.index}" + if (cue.speaker.isNotBlank()) " • ${cue.speaker}" else "",
                    color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold
                )
                Text(
                    "${SubtitleFormatAndQcEngine.formatTimestampSrt(cue.startMs)} → ${SubtitleFormatAndQcEngine.formatTimestampSrt(cue.endMs)}",
                    color = CyberCyan, fontSize = 9.sp
                )
            }
            CompositionLocalProvider(LocalLayoutDirection provides dir) {
                Text(cue.text, color = TextPrimary, fontSize = 12.sp, lineHeight = 18.sp)
            }
            Text(
                String.format(Locale.US, "Duration: %.2fs  •  Speed: %.1f CPS", cue.durationMs / 1000.0, cue.charsPerSecond),
                color = if (cue.charsPerSecond > SubtitleFormatAndQcEngine.MAX_RECOMMENDED_CPS) KineRed else TextMuted,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
fun QcReportCard(report: SubtitleQcReport) {
    val accent = if (report.passed) NeonEmerald else KineRed
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        if (report.passed) Icons.Default.Verified else Icons.Default.Warning,
                        contentDescription = "QC Status",
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("SUBTITLE QC REPORT (${report.languageCode.uppercase()})", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Text(if (report.passed) "PASSED" else "ISSUES", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Black)
            }
            Text(
                "Cues: ${report.totalCues} | Errors: ${report.errorCount} | Warnings: ${report.warningCount} | Parity: ${report.parityMatchesSource}",
                color = TextSecondary, fontSize = 11.sp
            )
            Text(
                String.format(Locale.US, "Avg CPS: %.1f | Max CPS: %.1f | UTF-8: %s | Timing: %s", report.averageCharsPerSecond, report.maxCharsPerSecond, report.encodingValid, report.timingValid),
                color = CyberCyan, fontSize = 11.sp
            )
            report.issues.take(6).forEach { issue ->
                val c = when (issue.severity) {
                    QcSeverity.ERROR -> KineRed
                    QcSeverity.WARNING -> CinemaGold
                    QcSeverity.INFO -> TextMuted
                }
                Text("• [${issue.severity.label}] ${issue.code}: ${issue.message}", color = c, fontSize = 10.sp)
            }
        }
    }
}

@Composable
fun SocialCaptionCard(bundle: SocialCaptionBundle, onCopy: (String) -> Unit) {
    val limitColor = if (bundle.withinPlatformLimit) NeonEmerald else KineRed
    Surface(
        color = StudioSurfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${bundle.platform.displayName} (${bundle.languageCode.uppercase()})", color = CinemaGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("${bundle.characterCount}/${bundle.platform.maxCaptionChars}", color = limitColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Text(bundle.title, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(bundle.caption, color = TextSecondary, fontSize = 11.sp)
            if (bundle.hashtags.isNotEmpty()) {
                Text(bundle.hashtags.joinToString(" "), color = CyberCyan, fontSize = 10.sp)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(
                    onClick = { onCopy("${bundle.title}\n\n${bundle.caption}\n\n${bundle.hashtags.joinToString(" ")}") },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy caption", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy", fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
fun HonestAnalyticsRow(snapshot: PlatformAnalyticsSnapshot) {
    Surface(
        color = StudioSurfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(snapshot.platform.displayName, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(
                    snapshot.connectionStatus,
                    color = if (snapshot.accountAuthorized) NeonEmerald else CinemaGold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                "Views: ${snapshot.views} | Watch: ${snapshot.watchTimeMinutes}m | Shares: ${snapshot.shares} | Downloads: ${snapshot.genuineDownloads} | Rev: ₹${"%.2f".format(snapshot.verifiedRevenueInr)}",
                color = TextSecondary, fontSize = 10.sp
            )
            Text(snapshot.blockerReason, color = TextMuted, fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
