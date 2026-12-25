package com.example.ui.screens.captions77

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.captions77.*
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val CAPTION_TABS = listOf("Captions", "Translate", "Social", "QC & Analytics")

/**
 * Module 77: Supreme Multilingual Caption & AI Performance Engine.
 * Supports real MediaExtractor/MediaMuxer audio extraction, Firebase AI Logic transcription
 * & 9+ language translation (incl. Arabic RTL), deterministic SRT/VTT/TTML/ASS export,
 * automated QC, social copy generation, checkpoints, and strictly honest analytics.
 */
@Composable
fun MultilingualCaptionEngineScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val aiService = remember { GeminiMultilingualCaptionService() }
    val rootDir = remember(context) { File(context.filesDir, "multilingual_captions").apply { mkdirs() } }
    val exportsDir = remember(rootDir) { File(rootDir, "exports").apply { mkdirs() } }
    val checkpointsDir = remember(rootDir) { File(rootDir, "checkpoints").apply { mkdirs() } }

    var selectedTab by remember { mutableIntStateOf(0) }
    var isBusy by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf("Ready — Load Mission 69 SRT or pick any video (Photo Picker, zero storage permission)") }

    var sourceTrack by remember { mutableStateOf<SubtitleTrack?>(null) }
    var translatedTracks by remember { mutableStateOf<Map<String, SubtitleTrack>>(emptyMap()) }
    var selectedTargetLang by remember { mutableStateOf(CaptionLanguage.ENGLISH) }
    var selectedExportFormat by remember { mutableStateOf(SubtitleExportFormat.VTT) }
    var qcReport by remember { mutableStateOf<SubtitleQcReport?>(null) }
    var socialBundles by remember { mutableStateOf<List<SocialCaptionBundle>>(emptyList()) }
    var movieTitle by remember { mutableStateOf("Adya First Dawn (Mission 69)") }
    var checkpoints by remember { mutableStateOf(SubtitleFormatAndQcEngine.loadCheckpoints(checkpointsDir)) }

    val snapshots = remember { GeminiMultilingualCaptionService.defaultDisconnectedSnapshots() }
    val optimizationReport = remember(translatedTracks) {
        aiService.buildHonestOptimizationReport(
            snapshots = snapshots,
            preparedLanguages = listOfNotNull(sourceTrack?.languageCode) + translatedTracks.keys.toList()
        )
    }

    fun copyToClipboard(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        statusBanner = "$label copied to clipboard."
    }

    fun persistCheckpoint(status: CaptionJobStatus, files: List<String>, err: String? = null) {
        val cp = CaptionCheckpoint(
            jobId = "m77_${System.currentTimeMillis() / 60000L}",
            projectId = movieTitle.take(24),
            status = status,
            sourceLanguage = sourceTrack?.languageCode ?: "und",
            completedLanguages = listOfNotNull(sourceTrack?.languageCode) + translatedTracks.keys.toList(),
            exportedFiles = files,
            lastError = err,
            costInr = 0.0
        )
        SubtitleFormatAndQcEngine.saveCheckpoint(checkpointsDir, cp)
        checkpoints = SubtitleFormatAndQcEngine.loadCheckpoints(checkpointsDir)
    }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isBusy = true
            statusBanner = "Copying video & extracting real audio stream via MediaExtractor..."
            try {
                val res = withContext(Dispatchers.IO) {
                    val tempVideo = File(rootDir, "picked_input.mp4")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        tempVideo.outputStream().use { out -> input.copyTo(out) }
                    }
                    val outAudio = File(rootDir, "extracted_audio.m4a")
                    SubtitleFormatAndQcEngine.extractAudioTrackFromVideo(tempVideo, outAudio)
                }
                if (!res.success || res.outputFilePath == null) {
                    statusBanner = res.message
                    isBusy = false
                    return@launch
                }
                statusBanner = "${res.message} Running Firebase AI Logic transcription..."
                aiService.transcribeAudioToSubtitles(
                    audioFile = File(res.outputFilePath!!),
                    mimeType = res.mimeType ?: "audio/mp4",
                    trackTitle = movieTitle
                ).onSuccess { track ->
                    sourceTrack = track
                    qcReport = SubtitleFormatAndQcEngine.runQualityControl(track)
                    statusBanner = "Transcribed ${track.cues.size} cues (${track.languageName})!"
                    persistCheckpoint(CaptionJobStatus.COMPLETED, emptyList())
                }.onFailure { err ->
                    statusBanner = err.message ?: "Transcription failed."
                    persistCheckpoint(CaptionJobStatus.FAILED, emptyList(), err.message)
                }
            } catch (e: Exception) {
                statusBanner = "Video import failed: ${e.message}"
            } finally {
                isBusy = false
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .safeDrawingPadding()
            .testTag("multilingual_caption_engine_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("captions_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CinemaGold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("MULTILINGUAL CAPTIONS & AI", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Black)
                        Text("Module 77 • SRT/VTT/TTML/ASS • 9 Languages • ₹0.00", color = TextSecondary, fontSize = 10.sp)
                    }
                    Surface(
                        color = NeonEmerald.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f))
                    ) {
                        Text("₹0.00", color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
            }

            ScrollableTabRow(selectedTabIndex = selectedTab, containerColor = StudioSurface, contentColor = CinemaGold, edgePadding = 8.dp) {
                CAPTION_TABS.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label, fontSize = 11.sp, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("captions_tab_$idx")
                    )
                }
            }

            Surface(color = StudioSurfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    if (isBusy) CircularProgressIndicator(strokeWidth = 2.dp, color = CinemaGold, modifier = Modifier.size(16.dp))
                    else Icon(Icons.Default.Subtitles, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                    Text(statusBanner, color = TextPrimary, fontSize = 11.sp, maxLines = 2)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (selectedTab) {
                    0 -> { // CAPTIONS
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    enabled = !isBusy,
                                    onClick = {
                                        scope.launch {
                                            try {
                                                val raw = withContext(Dispatchers.IO) {
                                                    context.assets.open("mission69/adya_first_dawn_m69_genuine.srt").bufferedReader().use { it.readText() }
                                                }
                                                val cues = SubtitleFormatAndQcEngine.parseSrt(raw, "hi")
                                                val track = SubtitleTrack("m69-hi-en", "Adya First Dawn (Mission 69)", "hi", "Hindi+English", cues, "Bundled Mission 69 SRT")
                                                sourceTrack = track
                                                qcReport = SubtitleFormatAndQcEngine.runQualityControl(track)
                                                statusBanner = "Loaded Mission 69 SRT (${cues.size} cues, real Hindi+English)."
                                                persistCheckpoint(CaptionJobStatus.CHECKPOINTED, emptyList())
                                            } catch (e: Exception) {
                                                statusBanner = "Failed to load Mission 69 SRT: ${e.message}"
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("load_m69_srt_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground)
                                ) { Text("Load Mission 69 SRT", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                OutlinedButton(
                                    enabled = !isBusy,
                                    onClick = {
                                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                    },
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("pick_video_caption_btn")
                                ) { Text("Pick Video", fontSize = 11.sp) }
                            }
                        }
                        item {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SubtitleExportFormat.entries.forEach { fmt ->
                                    FilterChip(
                                        selected = selectedExportFormat == fmt,
                                        onClick = { selectedExportFormat = fmt },
                                        label = { Text(fmt.label, fontSize = 10.sp) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    enabled = sourceTrack != null,
                                    onClick = {
                                        val tr = sourceTrack ?: return@Button
                                        val file = SubtitleFormatAndQcEngine.exportSubtitleFile(exportsDir, "mission69", tr, selectedExportFormat)
                                        persistCheckpoint(CaptionJobStatus.COMPLETED, listOf(file.absolutePath))
                                        statusBanner = "Exported ${file.name} (${file.length()} bytes)."
                                    },
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("export_subtitle_btn")
                                ) { Text("Export ${selectedExportFormat.extension.uppercase()}", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                OutlinedButton(
                                    enabled = sourceTrack != null,
                                    onClick = {
                                        val tr = sourceTrack ?: return@OutlinedButton
                                        copyToClipboard("Subtitles", SubtitleFormatAndQcEngine.formatByType(tr, selectedExportFormat))
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) { Text("Copy", fontSize = 11.sp) }
                            }
                        }
                        sourceTrack?.let { tr ->
                            item { Text("${tr.title} — ${tr.cues.size} cues (${tr.sourceMethod})", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            items(tr.cues) { cue -> CaptionCueCard(cue, tr.isRtl) }
                        }
                    }

                    1 -> { // TRANSLATE
                        item {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CaptionLanguage.entries.forEach { lang ->
                                    FilterChip(
                                        selected = selectedTargetLang == lang,
                                        onClick = { selectedTargetLang = lang },
                                        label = { Text("${lang.displayName} (${lang.nativeName})", fontSize = 10.sp) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }
                            }
                        }
                        item {
                            Button(
                                enabled = sourceTrack != null && !isBusy,
                                onClick = {
                                    val src = sourceTrack ?: return@Button
                                    scope.launch {
                                        isBusy = true
                                        statusBanner = "Translating into ${selectedTargetLang.displayName} via Firebase AI Logic..."
                                        aiService.translateSubtitleTrack(src, selectedTargetLang)
                                            .onSuccess { tr ->
                                                translatedTracks = translatedTracks + (selectedTargetLang.code to tr)
                                                qcReport = SubtitleFormatAndQcEngine.runQualityControl(tr, src)
                                                val f = SubtitleFormatAndQcEngine.exportSubtitleFile(exportsDir, "mission69", tr, selectedExportFormat)
                                                persistCheckpoint(CaptionJobStatus.COMPLETED, listOf(f.absolutePath))
                                                statusBanner = "Translated ${tr.cues.size} cues to ${selectedTargetLang.displayName}!"
                                            }
                                            .onFailure { err ->
                                                statusBanner = err.message ?: "Translation failed."
                                            }
                                        isBusy = false
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("translate_subtitles_btn")
                            ) { Text("Translate to ${selectedTargetLang.displayName}", fontWeight = FontWeight.Bold) }
                        }
                        translatedTracks[selectedTargetLang.code]?.let { tr ->
                            item { Text("${tr.languageName} Preview (${if (tr.isRtl) "RTL" else "LTR"})", color = CinemaGold, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                            items(tr.cues) { cue -> CaptionCueCard(cue, tr.isRtl) }
                        }
                    }

                    2 -> { // SOCIAL
                        item {
                            OutlinedTextField(
                                value = movieTitle,
                                onValueChange = { movieTitle = it },
                                label = { Text("Film / Song Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        item {
                            Button(
                                enabled = !isBusy,
                                onClick = {
                                    val synopsis = sourceTrack?.cues?.joinToString(" ") { it.text }
                                        ?: "Bikash AI Studio original cinema release — stories from India, cinema for the world."
                                    scope.launch {
                                        isBusy = true
                                        statusBanner = "Generating platform captions in ${selectedTargetLang.displayName}..."
                                        aiService.generateSocialCaptions(movieTitle, synopsis, selectedTargetLang)
                                            .onSuccess { list ->
                                                socialBundles = list
                                                statusBanner = "Generated ${list.size} platform caption bundles!"
                                            }
                                            .onFailure { statusBanner = it.message ?: "Caption generation failed." }
                                        isBusy = false
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("generate_social_btn")
                            ) { Text("Generate Social Captions (YT/IG/FB/TT/X)", fontWeight = FontWeight.Bold) }
                        }
                        items(socialBundles) { b -> SocialCaptionCard(b) { copyToClipboard(b.platform.displayName, it) } }
                    }

                    3 -> { // QC & ANALYTICS
                        qcReport?.let { item { QcReportCard(it) } }
                        item {
                            Surface(color = StudioSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("OPTIMIZATION STATUS: ${optimizationReport.status}", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("Live Verified Analytics: ${optimizationReport.hasLiveVerifiedAnalytics} | Spend: ₹0.00", color = NeonEmerald, fontSize = 11.sp)
                                    optimizationReport.captionRecommendations.forEach { Text("• $it", color = TextSecondary, fontSize = 10.sp) }
                                }
                            }
                        }
                        items(snapshots) { HonestAnalyticsRow(it) }
                        item { Text("Checkpoints (${checkpoints.size})", color = CinemaGold, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        items(checkpoints) { cp ->
                            Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(10.dp)) {
                                    Text("${cp.projectId} • ${cp.status.label} • ₹${"%.2f".format(cp.costInr)}", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    Text("Langs: ${cp.completedLanguages.joinToString(", ")}", color = TextMuted, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
