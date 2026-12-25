package com.example.ui.screens.songs78

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.core.content.ContextCompat
import com.example.songs78.*
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val SONGS_STUDIO_TABS = listOf(
    "Compose",
    "Studio & Mix",
    "Vocal Studio",
    "Agents & Models",
    "Video & Release",
    "Library & Queue"
)

/**
 * Module 78: ADYA Supreme AI Songs Studio & Music Intelligence Engine.
 * Independently engineered music production platform integrated directly into BIKASH AI STUDIO.
 * ZERO_COST_CAP = ₹0.00. Preserves Modules 1–69, Room v40, Firebase & PaAbXstreem.
 */
@Composable
fun AdyaSongsStudioScreen(
    onBack: () -> Unit,
    onOpenCinemaVideoStudio: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val geminiService = remember { GeminiSongsIntelligenceService() }
    val store = remember(context) { AdyaMusicLibraryAndQueueStore(File(context.filesDir, "ai_songs_studio")) }
    val hardware = remember { AndroidAudioHardwareBridge() }

    DisposableEffect(Unit) {
        onDispose { hardware.release() }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var isBusy by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf("Ready — On-device 44.1kHz PCM DSP + Firebase AI Logic (₹0.00)") }

    // Compose Controls
    var songTitle by remember { mutableStateOf("Adya Morning Dawn") }
    var conceptPrompt by remember { mutableStateOf("An uplifting cinematic sunrise song celebrating courage, hope, and music") }
    var customLyrics by remember { mutableStateOf("") }
    var selectedGenre by remember { mutableStateOf(MusicGenre.BOLLYWOOD) }
    var selectedMood by remember { mutableStateOf(SongMood.UPLIFTING) }
    var selectedLanguage by remember { mutableStateOf(SongLanguage.HINDI) }
    var selectedVocalStyle by remember { mutableStateOf(VocalStyle.FEMALE_SYNTH_GUIDE) }
    var selectedMode by remember { mutableStateOf(SongPipelineMode.FULL_SONG_COMPOSITION) }
    var bpmSlider by remember { mutableFloatStateOf(MusicGenre.BOLLYWOOD.defaultBpm.toFloat()) }
    var barsCount by remember { mutableIntStateOf(16) }

    // Active Song & Real DSP Audio State
    var currentSong by remember { mutableStateOf<SongComposition?>(null) }
    var currentPcm by remember { mutableStateOf<StereoPcmBuffer?>(null) }
    var waveformPeaks by remember { mutableStateOf<List<Float>>(emptyList()) }
    var wavVerification by remember { mutableStateOf<WavAudioVerification?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var srtPreview by remember { mutableStateOf("") }
    var vttPreview by remember { mutableStateOf("") }
    var videoCueSheet by remember { mutableStateOf<MusicVideoCueSheet?>(null) }
    var releasePackage by remember { mutableStateOf<PaAbXstreemReleasePackage?>(null) }
    var releasePath by remember { mutableStateOf<String?>(null) }

    // Vocal Studio (consent-gated mic capture)
    var voiceConsentGranted by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var recordedVocal by remember { mutableStateOf<FloatArray?>(null) }
    var vocalHarmonyGain by remember { mutableFloatStateOf(0.25f) }
    var vocalEchoMix by remember { mutableFloatStateOf(0.16f) }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            isRecording = true
            statusBanner = "Recording microphone vocal take (max 15s)..."
            scope.launch {
                val data = hardware.recordVocalTake(maxSeconds = 15) { err -> statusBanner = err }
                isRecording = false
                if (data != null) {
                    recordedVocal = data
                    statusBanner = "Captured ${"%.1f".format(data.size / 44100.0)}s real vocal take!"
                }
            }
        } else {
            statusBanner = "Microphone permission denied. Vocal capture requires RECORD_AUDIO."
        }
    }

    // Library & Queue
    var savedSongs by remember { mutableStateOf(store.listSavedSongSummaries()) }
    var checkpoints by remember { mutableStateOf(store.loadCheckpoints()) }

    fun renderAndPersistSong(song: SongComposition, customPcm: StereoPcmBuffer? = null) {
        scope.launch {
            isBusy = true
            try {
                val job = MusicGenerationJob(
                    title = song.title,
                    prompt = conceptPrompt,
                    genre = song.genre,
                    language = song.language,
                    pipelineMode = song.pipelineMode,
                    status = MusicJobStatus.RUNNING,
                    progressPercent = 25,
                    currentStage = "Synthesizing multitrack PCM audio",
                    checkpointStep = 1,
                    songId = song.id
                )
                withContext(Dispatchers.IO) { store.saveCheckpoint(job) }

                data class RenderedArtifacts(
                    val buf: StereoPcmBuffer,
                    val wav: File,
                    val midi: File,
                    val srt: File,
                    val vtt: String,
                    val ver: WavAudioVerification
                )
                val rendered = withContext(Dispatchers.Default) {
                    val buf = customPcm ?: AudioDspSynthesisEngine.renderSongToPcm(song)
                    val wf = File(store.audioDir, "${song.id}.wav")
                    val mf = File(store.midiDir, "${song.id}.mid")
                    val sf = File(store.subtitlesDir, "${song.id}.srt")
                    val vf = File(store.subtitlesDir, "${song.id}.vtt")
                    AudioDspSynthesisEngine.writeWav16BitStereo(buf, wf)
                    AudioDspSynthesisEngine.writeStandardMidiFile(song, mf)
                    val srt = AudioDspSynthesisEngine.exportLyricsAsSrt(song)
                    val vtt = AudioDspSynthesisEngine.exportLyricsAsVtt(song)
                    sf.writeText(srt, Charsets.UTF_8)
                    vf.writeText(vtt, Charsets.UTF_8)
                    val ver = AudioDspSynthesisEngine.verifyWavFile(wf)
                    RenderedArtifacts(buf, wf, mf, sf, vtt, ver)
                }

                val bufTyped = rendered.buf
                val wavTyped = rendered.wav
                val midiTyped = rendered.midi
                val srtTyped = rendered.srt
                val verTyped = rendered.ver
                val updated = song.copy(
                    durationMs = verTyped.durationMs,
                    wavFilePath = wavTyped.absolutePath,
                    midiFilePath = midiTyped.absolutePath,
                    srtFilePath = srtTyped.absolutePath,
                    userConsentForVoice = voiceConsentGranted
                )
                withContext(Dispatchers.IO) {
                    store.saveSongProject(updated)
                    store.saveCheckpoint(
                        job.copy(
                            status = MusicJobStatus.COMPLETED,
                            progressPercent = 100,
                            currentStage = "Verified WAV + MIDI + SRT exported",
                            checkpointStep = 3
                        )
                    )
                }
                currentSong = updated
                currentPcm = bufTyped
                waveformPeaks = extractWaveformPeaks(bufTyped)
                wavVerification = verTyped
                srtPreview = AudioDspSynthesisEngine.exportLyricsAsSrt(updated)
                vttPreview = rendered.vtt
                videoCueSheet = geminiService.buildDeterministicVideoCueSheet(updated)
                savedSongs = withContext(Dispatchers.IO) { store.listSavedSongSummaries() }
                checkpoints = withContext(Dispatchers.IO) { store.loadCheckpoints() }
                statusBanner = "Rendered real ${"%.1f".format(verTyped.durationMs / 1000.0)}s WAV (${verTyped.sampleRateHz}Hz, ${verTyped.fileSizeBytes / 1024}KB) & MIDI!"
            } catch (e: Exception) {
                statusBanner = "Render error: ${e.message}"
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
            .testTag("adya_songs_studio_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Studio Header
            Surface(
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("songs_studio_back_btn")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CinemaGold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ADYA AI SONGS STUDIO", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Black)
                            Text("Independent Music Intelligence Engine • 12 Agents", color = TextSecondary, fontSize = 10.sp)
                        }
                        StudioBadgePill("₹0.00 CAP", NeonEmerald)
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StudioBadgePill("44.1kHz PCM DSP", CyberCyan)
                        StudioBadgePill("19 GENRES", CinemaGold)
                        StudioBadgePill("9+ LANGUAGES", CinemaGold)
                        StudioBadgePill("NO FAKE SINGING", KineRed)
                    }
                }
            }

            // Tab Strip
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = StudioSurface,
                contentColor = CinemaGold,
                edgePadding = 8.dp
            ) {
                SONGS_STUDIO_TABS.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                label,
                                fontSize = 11.sp,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == idx) CinemaGold else TextSecondary
                            )
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("songs_tab_$idx")
                    )
                }
            }

            // Status Banner
            Surface(color = StudioSurfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = CinemaGold, modifier = Modifier.size(16.dp))
                    } else {
                        Icon(Icons.Default.GraphicEq, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                    }
                    Text(statusBanner, color = TextPrimary, fontSize = 11.sp, maxLines = 2)
                }
            }

            // Body Content
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> { // COMPOSE
                        item {
                            OutlinedTextField(
                                value = songTitle,
                                onValueChange = { songTitle = it },
                                label = { Text("Song Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("song_title_input")
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = conceptPrompt,
                                onValueChange = { conceptPrompt = it },
                                label = { Text("Concept / Prompt (Text-to-Music)") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth().testTag("song_prompt_input")
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = customLyrics,
                                onValueChange = { customLyrics = it },
                                label = { Text("Custom Lyrics (optional — Lyrics-to-Song)") },
                                minLines = 2,
                                maxLines = 5,
                                modifier = Modifier.fillMaxWidth().testTag("song_lyrics_input")
                            )
                        }
                        item {
                            Text("Pipeline Mode", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SongPipelineMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = selectedMode == mode,
                                        onClick = { selectedMode = mode },
                                        label = { Text(mode.displayName, fontSize = 10.sp) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }
                            }
                        }
                        item {
                            Text("Genre (19 Styles)", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MusicGenre.entries.forEach { g ->
                                    FilterChip(
                                        selected = selectedGenre == g,
                                        onClick = {
                                            selectedGenre = g
                                            bpmSlider = g.defaultBpm.toFloat()
                                        },
                                        label = { Text(g.displayName, fontSize = 10.sp) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }
                            }
                        }
                        item {
                            Text("Language (${selectedLanguage.nativeLabel})", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SongLanguage.entries.forEach { lang ->
                                    FilterChip(
                                        selected = selectedLanguage == lang,
                                        onClick = { selectedLanguage = lang },
                                        label = { Text("${lang.displayName} (${lang.nativeLabel})", fontSize = 10.sp) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }
                            }
                        }
                        item {
                            Text("Mood", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SongMood.entries.forEach { mood ->
                                    FilterChip(
                                        selected = selectedMood == mood,
                                        onClick = { selectedMood = mood },
                                        label = { Text(mood.displayName, fontSize = 10.sp) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }
                            }
                        }
                        item {
                            Text("Vocal Guide Style (Synthetic Guide — NOT Fake Human Singing)", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                VocalStyle.entries.forEach { vs ->
                                    FilterChip(
                                        selected = selectedVocalStyle == vs,
                                        onClick = { selectedVocalStyle = vs },
                                        label = { Text(vs.displayName, fontSize = 10.sp) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }
                            }
                        }
                        item {
                            Column {
                                Text("Tempo: ${bpmSlider.toInt()} BPM  •  Length: $barsCount bars", color = TextSecondary, fontSize = 11.sp)
                                Slider(
                                    value = bpmSlider,
                                    onValueChange = { bpmSlider = it },
                                    valueRange = 58f..180f,
                                    colors = SliderDefaults.colors(thumbColor = CinemaGold, activeTrackColor = CinemaGold)
                                )
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    enabled = !isBusy,
                                    onClick = {
                                        scope.launch {
                                            isBusy = true
                                            statusBanner = "Calling Firebase AI Logic (Gemini) for original lyrics & blueprint..."
                                            when (val res = geminiService.generateOriginalSongBlueprint(
                                                conceptPrompt, selectedGenre, selectedMood, selectedLanguage,
                                                selectedVocalStyle, selectedMode, customLyrics, barsCount
                                            )) {
                                                is MusicAiResult.Success -> {
                                                    songTitle = res.data.title
                                                    statusBanner = "Gemini (${res.modelUsed}) generated lyrics! Rendering real WAV..."
                                                    isBusy = false
                                                    renderAndPersistSong(res.data)
                                                }
                                                is MusicAiResult.Unavailable -> {
                                                    statusBanner = res.reason
                                                    isBusy = false
                                                }
                                                is MusicAiResult.Error -> {
                                                    statusBanner = "AI error: ${res.message}"
                                                    isBusy = false
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("generate_gemini_song_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = StudioBackground)
                                ) {
                                    Text("AI Lyrics + Render", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    enabled = !isBusy,
                                    onClick = {
                                        val song = AudioDspSynthesisEngine.composeProceduralArrangement(
                                            title = songTitle,
                                            genre = selectedGenre,
                                            mood = selectedMood,
                                            language = selectedLanguage,
                                            vocalStyle = selectedVocalStyle,
                                            customLyrics = customLyrics,
                                            bpmOverride = bpmSlider.toInt(),
                                            totalBars = barsCount
                                        ).copy(pipelineMode = selectedMode)
                                        renderAndPersistSong(song)
                                    },
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("render_dsp_song_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground)
                                ) {
                                    Text("Render Real WAV", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        currentSong?.let { song ->
                            item {
                                Text("Sections & Synchronized Lyrics (${song.lyricsSource})", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            items(song.sections) { sec ->
                                SongSectionLyricsCard(sec, isRtl = song.language.isRtl)
                            }
                        }
                    }

                    1 -> { // STUDIO & MIX
                        item { RealWaveformCanvas(waveformPeaks) }
                        wavVerification?.let { ver ->
                            item { WavVerificationCard(ver) }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    enabled = wavVerification != null,
                                    onClick = {
                                        val wav = wavVerification?.filePath?.let { File(it) } ?: return@Button
                                        if (isPlaying) {
                                            hardware.pausePlayback()
                                            isPlaying = false
                                        } else {
                                            hardware.playWavFile(
                                                wav,
                                                onPrepared = { isPlaying = true },
                                                onCompletion = { isPlaying = false },
                                                onError = { statusBanner = it; isPlaying = false }
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("play_wav_btn")
                                ) {
                                    Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Play/Pause")
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isPlaying) "Pause" else "Play WAV", fontSize = 11.sp)
                                }
                                OutlinedButton(
                                    enabled = isPlaying,
                                    onClick = { hardware.stopPlayback(); isPlaying = false },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Default.Stop, contentDescription = "Stop")
                                }
                                OutlinedButton(
                                    enabled = wavVerification != null,
                                    onClick = {
                                        val song = currentSong ?: return@OutlinedButton
                                        val wav = wavVerification?.filePath?.let { File(it) } ?: return@OutlinedButton
                                        hardware.exportWavToMediaStore(context, wav, song.title)
                                            .onSuccess { uri -> statusBanner = "Exported to Music Gallery: $uri" }
                                            .onFailure { statusBanner = "Export failed: ${it.message}" }
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("export_mediastore_btn")
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = "Export")
                                    Text("Export", fontSize = 11.sp)
                                }
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                OutlinedButton(
                                    enabled = currentSong != null && currentPcm != null && !isBusy,
                                    onClick = {
                                        val song = currentSong ?: return@OutlinedButton
                                        val base = currentPcm ?: return@OutlinedButton
                                        val extSong = AudioDspSynthesisEngine.composeProceduralArrangement(
                                            title = song.title, genre = song.genre, mood = song.mood,
                                            language = song.language, vocalStyle = song.vocalStyle,
                                            bpmOverride = song.bpm, totalBars = 8, seed = 99
                                        )
                                        val extPcm = AudioDspSynthesisEngine.renderSongToPcm(extSong)
                                        val joined = AudioDspSynthesisEngine.extendAudioWithCrossfade(base, extPcm)
                                        renderAndPersistSong(song.copy(totalBars = song.totalBars + 8), joined)
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) { Text("Extend +8 Bars", fontSize = 11.sp) }
                                OutlinedButton(
                                    enabled = currentSong != null && currentPcm != null && !isBusy,
                                    onClick = {
                                        val song = currentSong ?: return@OutlinedButton
                                        val base = currentPcm ?: return@OutlinedButton
                                        val chorus = song.sections.getOrNull(1) ?: return@OutlinedButton
                                        val altSong = AudioDspSynthesisEngine.composeProceduralArrangement(
                                            title = song.title, genre = song.genre, mood = SongMood.EPIC,
                                            language = song.language, vocalStyle = song.vocalStyle,
                                            bpmOverride = song.bpm, totalBars = 4, seed = 777
                                        )
                                        val altPcm = AudioDspSynthesisEngine.renderSongToPcm(altSong)
                                        val replaced = AudioDspSynthesisEngine.replaceAudioSection(base, altPcm, chorus.startMs, chorus.endMs)
                                        renderAndPersistSong(song, replaced)
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) { Text("Replace Chorus", fontSize = 11.sp) }
                                OutlinedButton(
                                    enabled = currentPcm != null && !isBusy,
                                    onClick = {
                                        val base = currentPcm ?: return@OutlinedButton
                                        val split = AudioDspSynthesisEngine.separateVocalsMidSide(base)
                                        val sideFile = File(store.audioDir, "${currentSong?.id ?: "track"}_instrumental_side.wav")
                                        val centerFile = File(store.audioDir, "${currentSong?.id ?: "track"}_center_vocal_est.wav")
                                        AudioDspSynthesisEngine.writeWav16BitStereo(split.sideInstrumentalEstimate, sideFile)
                                        AudioDspSynthesisEngine.writeWav16BitStereo(split.centerVocalEstimate, centerFile)
                                        statusBanner = "Mid/Side DSP stems saved: instrumental & center estimate WAV."
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) { Text("Split Stems (DSP)", fontSize = 11.sp) }
                            }
                        }
                        currentSong?.let { song ->
                            item {
                                Text("Multitrack Mixer (Change levels & re-render)", color = CinemaGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            items(song.mixSettings) { mix ->
                                TrackMixerRow(
                                    mix = mix,
                                    onGainChange = { newGain ->
                                        currentSong = song.copy(mixSettings = song.mixSettings.map { if (it.instrument == mix.instrument) it.copy(gain = newGain) else it })
                                    },
                                    onToggleMute = {
                                        currentSong = song.copy(mixSettings = song.mixSettings.map { if (it.instrument == mix.instrument) it.copy(muted = !it.muted) else it })
                                    },
                                    onToggleSolo = {
                                        currentSong = song.copy(mixSettings = song.mixSettings.map { if (it.instrument == mix.instrument) it.copy(solo = !it.solo) else it })
                                    }
                                )
                            }
                            item {
                                Button(
                                    enabled = !isBusy,
                                    onClick = { renderAndPersistSong(song) },
                                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                                ) { Text("Apply Mix & Re-Master WAV", fontWeight = FontWeight.Bold) }
                            }
                        }
                    }

                    2 -> { // VOCAL STUDIO
                        item {
                            Surface(
                                color = StudioSurface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, KineRed.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("HONEST AI VOCAL & CONSENT GATE", color = KineRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        "On-device DSP synthesizes an instrumental track plus optional formant guide melody. Human-like neural AI singing (ACE-Step / YuE / DiffSinger) requires a free authorized external GPU runtime. Never claims fake singing.",
                                        color = TextSecondary, fontSize = 11.sp
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = voiceConsentGranted,
                                            onCheckedChange = { voiceConsentGranted = it },
                                            modifier = Modifier.testTag("vocal_consent_checkbox")
                                        )
                                        Text("I give explicit consent to record/process my own voice.", color = TextPrimary, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                        item {
                            Text("Harmony Doubling: ${(vocalHarmonyGain * 100).toInt()}% • Echo: ${(vocalEchoMix * 100).toInt()}%", color = TextSecondary, fontSize = 11.sp)
                            Slider(value = vocalHarmonyGain, onValueChange = { vocalHarmonyGain = it }, valueRange = 0f..0.7f)
                            Slider(value = vocalEchoMix, onValueChange = { vocalEchoMix = it }, valueRange = 0f..0.5f)
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    enabled = voiceConsentGranted && !isBusy,
                                    onClick = {
                                        if (isRecording) {
                                            hardware.stopRecording()
                                        } else {
                                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                            if (granted) {
                                                isRecording = true
                                                scope.launch {
                                                    val data = hardware.recordVocalTake(maxSeconds = 15) { err -> statusBanner = err }
                                                    isRecording = false
                                                    if (data != null) {
                                                        recordedVocal = data
                                                        statusBanner = "Captured ${"%.1f".format(data.size / 44100.0)}s real vocal!"
                                                    }
                                                }
                                            } else {
                                                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("record_vocal_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = if (isRecording) KineRed else CinemaGold, contentColor = StudioBackground)
                                ) {
                                    Text(if (isRecording) "Stop Recording" else "Record Mic Vocal", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    enabled = recordedVocal != null && currentPcm != null && currentSong != null && !isBusy,
                                    onClick = {
                                        val voc = recordedVocal ?: return@Button
                                        val bed = currentPcm ?: return@Button
                                        val song = currentSong ?: return@Button
                                        val mixed = AudioDspSynthesisEngine.mixRecordedVocalIntoMix(
                                            bed, voc, harmonyGain = vocalHarmonyGain, echoMix = vocalEchoMix
                                        )
                                        val mastered = AudioDspSynthesisEngine.applyMasteringChain(mixed)
                                        renderAndPersistSong(song, mastered)
                                    },
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                ) { Text("Mix Vocal into Song", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }

                    3 -> { // AGENTS & MODELS
                        item {
                            Text("12 Autonomous Music Agents", color = CinemaGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        val reports = currentSong?.agentsReports ?: MusicAgentRole.entries.map {
                            AgentStepReport(it, "STANDBY", it.responsibility)
                        }
                        items(reports) { AgentReportCard(it) }
                        item {
                            Spacer(Modifier.height(6.dp))
                            Text("Audited Open-Source Model Registry (ZERO_COST_CAP = ₹0.00)", color = CyberCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        items(OpenSourceMusicModelRegistry.models) { OpenSourceModelAuditCard(it) }
                    }

                    4 -> { // VIDEO & RELEASE
                        item {
                            HonestDistributionCard(releasePackage, releasePath)
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    enabled = currentSong != null,
                                    onClick = {
                                        val song = currentSong ?: return@Button
                                        val (pkg, file) = store.exportPaAbXstreemReleasePackage(song, wavVerification)
                                        releasePackage = pkg
                                        releasePath = file.absolutePath
                                        statusBanner = "PaAbXstreem unsigned release JSON exported!"
                                    },
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("prepare_release_btn")
                                ) { Text("Prepare Release", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                OutlinedButton(
                                    onClick = onOpenCinemaVideoStudio,
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("open_cinema_video_btn")
                                ) { Text("Cinema Video Studio", fontSize = 11.sp) }
                            }
                        }
                        videoCueSheet?.let { sheet ->
                            item {
                                Text("Music Video Cue Sheet (${sheet.mp4RenderStatus})", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            items(sheet.shots) { shot ->
                                Surface(
                                    color = StudioSurfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, StudioCardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text("Shot #${shot.shotNumber} • ${shot.startMs / 1000}s–${shot.endMs / 1000}s • ${shot.cameraMovement}", color = CyberCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Text(shot.sceneDescription, color = TextPrimary, fontSize = 11.sp)
                                        Text("Lip-sync: ${shot.lipSyncLyricLine}", color = TextMuted, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                        if (srtPreview.isNotBlank()) {
                            item {
                                Surface(
                                    color = StudioSurfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text("Synchronized Lyric SRT", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            TextButton(
                                                onClick = {
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                    cm.setPrimaryClip(ClipData.newPlainText("SRT", srtPreview))
                                                    statusBanner = "SRT copied to clipboard!"
                                                },
                                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                            ) { Text("Copy SRT", fontSize = 11.sp) }
                                        }
                                        Text(srtPreview, color = TextSecondary, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }

                    5 -> { // LIBRARY & QUEUE
                        item {
                            Text("Saved Songs & Albums (${savedSongs.size})", color = CinemaGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        if (savedSongs.isEmpty()) {
                            item {
                                Text("No saved songs yet. Render a song from Compose to save WAV, MIDI, and SRT.", color = TextMuted, fontSize = 11.sp)
                            }
                        } else {
                            items(savedSongs) { item ->
                                Surface(
                                    color = StudioSurfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, StudioCardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text("${item.title} (${item.albumTitle})", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text("${item.genre} • ${item.language} • ${item.bpm} BPM • ${item.keyName} • ${"%.1f".format(item.durationMs / 1000.0)}s", color = CyberCyan, fontSize = 10.sp)
                                        Text("WAV: ${if (item.wavFilePath != null) "Ready" else "Missing"} | MIDI: ${if (item.midiFilePath != null) "Ready" else "Missing"} | SRT: ${if (item.srtFilePath != null) "Ready" else "Missing"}", color = NeonEmerald, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                        item {
                            Spacer(Modifier.height(6.dp))
                            Text("Production Checkpoints (${checkpoints.size})", color = CyberCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        items(checkpoints) { cp ->
                            Surface(
                                color = StudioSurfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(10.dp)) {
                                    Text("${cp.title} — ${cp.status} (${cp.progressPercent}%)", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${cp.currentStage} • ${cp.pipelineMode.displayName}", color = TextMuted, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
