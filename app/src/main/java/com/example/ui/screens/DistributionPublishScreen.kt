package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.media.render.ExportState
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*
import java.io.File

/**
 * Phase 20 — Master Distribution, Release Package & Local Share Hub.
 * Connects directly to the active project's real metadata, Censor Certificate, and rendered MP4
 * output; builds a verifiable JSON Release Package in `filesDir/exports/` and shares assets via
 * Android's system Share Sheet (`FileProvider`) with honest disclosure for unconfigured 3P OAuth APIs.
 */
@Composable
fun DistributionPublishScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    val context = LocalContext.current
    val isOwnerMode by viewModel.isOwnerMode.collectAsState()
    val activeProject by viewModel.activeProject.collectAsState()
    val certificate by viewModel.censorCertificate.collectAsState()
    val exportState by viewModel.videoExportState.collectAsState()
    val phase19Workspace by viewModel.phase19Workspace.collectAsState()
    val latestReleasePackage by viewModel.latestPhase20ReleasePackage.collectAsState()
    val releaseFeedback by viewModel.phase20ReleaseFeedback.collectAsState()

    val latestRenderedPath = remember(exportState, phase19Workspace.renderJobs) {
        val fromPhase19 = phase19Workspace.renderJobs
            .firstOrNull { it.status == "COMPLETED" && it.outputFilePath.isNotBlank() }
            ?.outputFilePath
        val fromExport = (exportState as? ExportState.Completed)?.outputFile?.absolutePath
        fromPhase19 ?: fromExport
    }
    val verifiedVideoFile = remember(latestRenderedPath) {
        latestRenderedPath
            ?.removePrefix("file://")
            ?.let { File(it) }
            ?.takeIf { it.exists() && it.isFile && it.length() > 0L }
    }

    var seoTitle by remember(activeProject.id) {
        mutableStateOf("${activeProject.title} | Directed by ${activeProject.director}")
    }
    var seoHashtags by remember(activeProject.id) {
        mutableStateOf("#BikashAiStudio #${activeProject.genre.replace(" ", "")} #${activeProject.language}Cinema #4KMaster")
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .padding(14.dp)
            .verticalScroll(rememberScrollState())
            .testTag("distribution_publish_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Phase 20 Header with Back Button
        Surface(
            color = StudioSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dist_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Dashboard",
                            tint = TextPrimary
                        )
                    }
                    Column {
                        Text(
                            text = "PHASE 20 • RELEASE & DISTRIBUTION",
                            color = CinemaGold,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Project: ${activeProject.title} • Rating: ${certificate.rating.code}",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                }
                OutlinedButton(
                    onClick = { viewModel.navigateTo(AppScreen.CENSOR) },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("dist_open_censor_btn")
                ) {
                    Text("Censor Card", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Verified Master Asset Status Card
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, if (verifiedVideoFile != null) NeonEmerald else AdyaNeonOrange),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (verifiedVideoFile != null) Icons.Default.Verified else Icons.Default.MovieFilter,
                            contentDescription = "Master Video Status",
                            tint = if (verifiedVideoFile != null) NeonEmerald else AdyaNeonOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "MASTER MP4 VERIFICATION",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        color = (if (verifiedVideoFile != null) NeonEmerald else AdyaNeonOrange).copy(alpha = 0.2f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = if (verifiedVideoFile != null) "MP4 READY" else "RENDER REQUIRED",
                            color = if (verifiedVideoFile != null) NeonEmerald else AdyaNeonOrange,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                if (verifiedVideoFile != null) {
                    Text(
                        text = "Verified File: ${verifiedVideoFile.name} (${verifiedVideoFile.length() / 1024} KB)",
                        color = NeonEmerald,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Text(
                        text = "No finalized H.264 MP4 rendered for '${activeProject.title}' yet. Render in Post-Production Studio first, or build a metadata-only Release Manifest below.",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                    OutlinedButton(
                        onClick = { viewModel.navigateTo(AppScreen.POST_PRODUCTION_STUDIO) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("dist_go_post_prod_btn")
                    ) {
                        Icon(Icons.Default.MovieFilter, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Phase 19 Post-Production Renderer", color = CyberCyan, fontSize = 11.sp)
                    }
                }
            }
        }

        // Mode Switcher Banner
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                brush = Brush.horizontalGradient(if (isOwnerMode) listOf(CinemaGold, KineRed) else listOf(CyberCyan, RoyalPurple))
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isOwnerMode) "STUDIO MASTER DISTRIBUTION MODE" else "CREATOR RELEASE PACKAGE MODE",
                            color = if (isOwnerMode) CinemaGold else CyberCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = if (isOwnerMode) "Multi-Platform Metadata + 30-Day Premiere Schedule" else "Community Streaming Package & Share Sheet",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }

                    Switch(
                        checked = isOwnerMode,
                        onCheckedChange = { viewModel.toggleOwnerMode() },
                        modifier = Modifier.testTag("owner_mode_switch")
                    )
                }
                Text(
                    text = "Direct YouTube / Instagram / PaAbStream OAuth upload APIs are not configured on device. Packages export locally to filesDir/exports and share safely through Android's system Share Sheet.",
                    color = TextMuted,
                    fontSize = 9.sp
                )
            }
        }

        // Editable Release SEO Metadata & Campaign Card
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Publish, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "RELEASE METADATA & SEO MANIFEST",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                OutlinedTextField(
                    value = seoTitle,
                    onValueChange = { seoTitle = it },
                    label = { Text("Release Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dist_seo_title_input")
                )

                OutlinedTextField(
                    value = seoHashtags,
                    onValueChange = { seoHashtags = it },
                    label = { Text("Tags & Keywords") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dist_seo_tags_input")
                )

                Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Premiere Campaign Schedule (30-Day Rollout)", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        CampaignMilestoneRow("Day 01", "Glimpse Reveal (30s)", "Planned", NeonEmerald)
                        CampaignMilestoneRow("Day 14", "Official Teaser (60s)", "Planned", CinemaGold)
                        CampaignMilestoneRow("Day 25", "Grand Official Trailer (2m 30s)", "Planned", CyberCyan)
                        CampaignMilestoneRow("Day 30", "Full Movie Release (${certificate.rating.code})", "Premiere Gate", KineRed)
                    }
                }

                Button(
                    onClick = {
                        viewModel.generatePhase20ReleasePackage(
                            renderedVideoPath = latestRenderedPath,
                            seoTitle = seoTitle.trim().ifBlank { activeProject.title },
                            seoHashtags = seoHashtags.trim(),
                            distributionTarget = if (isOwnerMode) "Multi-Platform Share Package" else "PaAbStream Community Package"
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("upload_to_any_platform_button")
                ) {
                    Icon(Icons.Default.Inventory2, contentDescription = null, tint = StudioBackground)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("BUILD PHASE 20 RELEASE PACKAGE", color = StudioBackground, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                releaseFeedback?.let { feedback ->
                    Surface(
                        color = CyberCyan.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(0.5.dp, CyberCyan.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().testTag("phase20_release_feedback")
                    ) {
                        Text(
                            text = feedback,
                            color = TextPrimary,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Real Android FileProvider Share Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val manifestFile = latestReleasePackage?.manifestFile
                            if (manifestFile != null && manifestFile.exists()) {
                                shareLocalFile(context, manifestFile, "application/json", "Share Release Manifest")
                            } else {
                                Toast.makeText(context, "Build the Release Package first.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = latestReleasePackage != null,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("share_release_manifest_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share JSON", color = CyberCyan, fontSize = 11.sp)
                    }

                    Button(
                        onClick = {
                            if (verifiedVideoFile != null) {
                                shareLocalFile(context, verifiedVideoFile, "video/mp4", "Share Master Movie MP4")
                            } else {
                                Toast.makeText(context, "Render an MP4 in Post-Production Studio first.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = verifiedVideoFile != null,
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("upload_paabstream_button")
                    ) {
                        Icon(Icons.Default.VideoFile, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share MP4", color = StudioBackground, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

private fun shareLocalFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
    }.onFailure { err ->
        Toast.makeText(context, "Unable to open share sheet: ${err.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun CampaignMilestoneRow(
    day: String,
    title: String,
    statusText: String,
    statusColor: Color
) {
    Surface(
        color = StudioBackground.copy(alpha = 0.65f),
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Surface(
                    color = Color.Black.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = day,
                        color = CinemaGold,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Surface(
                color = statusColor.copy(alpha = 0.2f),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    text = statusText,
                    color = statusColor,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}
