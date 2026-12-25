package com.example.ui.screens.songs78

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.songs78.*
import com.example.ui.theme.*
import kotlin.math.abs

@Composable
fun StudioBadgePill(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Text(
            text = label,
            color = accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun RealWaveformCanvas(
    peaks: List<Float>,
    modifier: Modifier = Modifier
) {
    val barColor = CinemaGold
    val centerColor = CyberCyan.copy(alpha = 0.35f)
    Surface(
        color = StudioSurfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = modifier.fillMaxWidth().height(92.dp)
    ) {
        if (peaks.isEmpty()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text(
                    "Render real PCM audio to inspect waveform",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                val midY = size.height / 2f
                drawLine(centerColor, Offset(0f, midY), Offset(size.width, midY), strokeWidth = 1f)
                val step = size.width / peaks.size.coerceAtLeast(1)
                peaks.forEachIndexed { idx, p ->
                    val amp = abs(p).coerceIn(0.03f, 1f) * (size.height * 0.46f)
                    val x = idx * step + step / 2f
                    drawLine(
                        color = barColor,
                        start = Offset(x, midY - amp),
                        end = Offset(x, midY + amp),
                        strokeWidth = (step * 0.58f).coerceIn(1.5f, 6f)
                    )
                }
            }
        }
    }
}

@Composable
fun WavVerificationCard(verification: WavAudioVerification) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (verification.headerValid && verification.isNonSilent) NeonEmerald.copy(alpha = 0.6f) else KineRed),
        modifier = Modifier.fillMaxWidth().testTag("wav_verification_card")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = if (verification.headerValid) Icons.Default.Verified else Icons.Default.ErrorOutline,
                        contentDescription = "WAV Verification",
                        tint = if (verification.headerValid) NeonEmerald else KineRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("REAL WAV INTEGRITY REPORT", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                StudioBadgePill(
                    label = if (verification.headerValid && verification.isNonSilent) "VERIFIED PCM" else "CHECK FAILED",
                    accent = if (verification.headerValid && verification.isNonSilent) NeonEmerald else KineRed
                )
            }
            Text(
                "Codec: ${verification.codec} | ${verification.sampleRateHz} Hz | ${verification.channels} ch | ${verification.bitDepth}-bit",
                color = CyberCyan, fontSize = 11.sp
            )
            Text(
                "Duration: ${"%.2f".format(verification.durationMs / 1000.0)}s | Size: ${verification.fileSizeBytes / 1024} KB | Clipped: ${verification.clippedSamples}",
                color = TextSecondary, fontSize = 11.sp
            )
            Text(
                "Peak: ${"%.1f".format(verification.peakDbfs)} dBFS | RMS: ${"%.1f".format(verification.rmsDbfs)} dBFS | Non-silent: ${verification.isNonSilent}",
                color = TextSecondary, fontSize = 11.sp
            )
            Text(
                "SHA-256: ${verification.sha256.take(32)}...",
                color = TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
fun SongSectionLyricsCard(section: SongSection, isRtl: Boolean) {
    val dir = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    Surface(
        color = StudioSurfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(section.label, color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(
                    "${"%.1f".format(section.startMs / 1000.0)}s – ${"%.1f".format(section.endMs / 1000.0)}s",
                    color = TextMuted, fontSize = 10.sp
                )
            }
            if (section.chords.isNotEmpty()) {
                Text("Chords: ${section.chords.joinToString("  •  ")}", color = CyberCyan, fontSize = 10.sp)
            }
            CompositionLocalProvider(LocalLayoutDirection provides dir) {
                Text(section.lyrics, color = TextPrimary, fontSize = 12.sp, lineHeight = 18.sp)
            }
        }
    }
}

@Composable
fun TrackMixerRow(
    mix: TrackMixSettings,
    onGainChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onToggleSolo: () -> Unit
) {
    Surface(
        color = StudioSurfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        mix.instrument.displayName,
                        color = if (mix.muted) TextMuted else TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text("Gain: ${(mix.gain * 100).toInt()}% | Pan: ${"%.2f".format(mix.pan)}", color = TextMuted, fontSize = 10.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(
                        selected = mix.muted,
                        onClick = onToggleMute,
                        label = { Text("M", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    )
                    FilterChip(
                        selected = mix.solo,
                        onClick = onToggleSolo,
                        label = { Text("S", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    )
                }
            }
            Slider(
                value = mix.gain,
                onValueChange = onGainChange,
                valueRange = 0f..1.25f,
                colors = SliderDefaults.colors(thumbColor = CinemaGold, activeTrackColor = CinemaGold)
            )
        }
    }
}

@Composable
fun OpenSourceModelAuditCard(spec: OpenSourceMusicModelSpec) {
    val badgeColor = when {
        spec.runtimeStatus == "READY_ON_DEVICE" -> NeonEmerald
        !spec.commerciallyUsable -> KineRed
        else -> CinemaGold
    }
    Surface(
        color = StudioSurfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(spec.name, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                StudioBadgePill(if (spec.commerciallyUsable) "COMMERCIAL OK" else "NC ONLY", badgeColor)
            }
            Text(spec.task, color = TextSecondary, fontSize = 11.sp)
            Text("License: ${spec.license} | VRAM: ${spec.minVramGb} GB | ${spec.costTier}", color = CyberCyan, fontSize = 10.sp)
            Text("Status: ${spec.runtimeStatus} — ${spec.notes}", color = TextMuted, fontSize = 10.sp)
        }
    }
}

@Composable
fun AgentReportCard(report: AgentStepReport) {
    Surface(
        color = StudioSurfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(report.role.title, color = CinemaGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(report.status.take(26), color = CyberCyan, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(report.role.responsibility, color = TextMuted, fontSize = 10.sp)
            Text(report.outputSummary, color = TextPrimary, fontSize = 11.sp)
        }
    }
}

@Composable
fun HonestDistributionCard(pkg: PaAbXstreemReleasePackage?, manifestPath: String?) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("PAABXSTREEM GLOBAL RELEASE MANIFEST", color = CyberCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            if (pkg == null) {
                Text(
                    "No release package prepared yet. Tap 'Prepare PaAbXstreem Release' to export real unsigned JSON metadata.",
                    color = TextSecondary, fontSize = 11.sp
                )
            } else {
                Text("${pkg.title} — ${pkg.albumTitle} (${pkg.genre}, ${pkg.language})", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("BPM: ${pkg.bpm} | Key: ${pkg.keyName} | Duration: ${"%.2f".format(pkg.durationMs / 1000.0)}s", color = TextSecondary, fontSize = 11.sp)
                Text("ISRC: ${pkg.isrcStatus}", color = CinemaGold, fontSize = 10.sp)
                Text("Status: ${pkg.distributionStatus}", color = TextMuted, fontSize = 10.sp)
                Text("Verified Streams: ${pkg.verifiedStreams} | Verified Royalties: ₹${"%.2f".format(pkg.verifiedRoyaltiesInr)} | Cost: ₹0.00", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                if (!manifestPath.isNullOrBlank()) {
                    Text("Saved: $manifestPath", color = TextMuted, fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

fun extractWaveformPeaks(buffer: StereoPcmBuffer, buckets: Int = 72): List<Float> {
    val n = buffer.frameCount
    if (n <= 0 || buckets <= 0) return emptyList()
    val size = (n / buckets).coerceAtLeast(1)
    return (0 until buckets).map { b ->
        val start = b * size
        val end = minOf(n, start + size)
        var peak = 0f
        var i = start
        while (i < end) {
            val v = maxOf(abs(buffer.left[i]), abs(buffer.right[i]))
            if (v > peak) peak = v
            i += maxOf(1, (end - start) / 24)
        }
        peak
    }
}
