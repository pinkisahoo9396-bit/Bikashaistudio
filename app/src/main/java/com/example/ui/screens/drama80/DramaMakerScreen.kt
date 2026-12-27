package com.example.ui.screens.drama80

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.drama80.CliffhangerStyle
import com.example.drama80.DramaAiResult
import com.example.drama80.DramaCharacter
import com.example.drama80.DramaFormat
import com.example.drama80.DramaGenre
import com.example.drama80.DramaLanguage
import com.example.drama80.DramaMakerEngine
import com.example.drama80.DramaMakerLibraryStore
import com.example.drama80.DramaSceneBeat
import com.example.drama80.DramaSeriesProject
import com.example.drama80.DramaTone
import com.example.drama80.GeminiDramaIntelligenceService
import com.example.ui.theme.AdyaElectricRed
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianCore
import com.example.ui.theme.StudioCardBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceVariant
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private val DRAMA_TABS = listOf("Create", "Episodes", "Cast", "Script", "Vault")

/**
 * Drama Maker Studio — Multi-episode drama creator, tension-arc designer,
 * cast bible, live TTS table-read, screenplay/SRT exporter, and director shot list.
 * Persists safely outside Room v40. ZERO_COST_CAP = ₹0.00.
 */
@Composable
fun DramaMakerScreen(
    onBack: () -> Unit,
    onOpenStoryboard: () -> Unit = {},
    onOpenVideoStudio: () -> Unit = {},
    onOpenSongsStudio: () -> Unit = {},
    onOpenFilmEditor: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { DramaMakerLibraryStore(File(context.filesDir, "drama_maker_studio")) }
    val aiService = remember { GeminiDramaIntelligenceService() }

    var ttsReady by remember { mutableStateOf(false) }
    var speakingTag by remember { mutableStateOf<String?>(null) }
    val tts = remember(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status -> ttsReady = (status == TextToSpeech.SUCCESS) }
        instance
    }
    DisposableEffect(tts) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    var savedSeries by remember { mutableStateOf<List<DramaSeriesProject>>(emptyList()) }
    var activeSeries by remember { mutableStateOf(DramaMakerEngine.defaultSeriesProject()) }
    var selectedEpisodeIndex by remember { mutableIntStateOf(0) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var isBusy by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf("Ready • On-device Blueprint + Firebase AI Logic (₹0.00)") }

    // Create tab controls
    var titleInput by remember { mutableStateOf(activeSeries.title) }
    var loglineInput by remember { mutableStateOf(activeSeries.logline) }
    var episodePrompt by remember { mutableStateOf("") }
    var selectedCliffStyle by remember { mutableStateOf(CliffhangerStyle.SHOCK_REVEAL) }

    // UI dialogs & expansion
    var expandedSceneId by remember { mutableStateOf<String?>(null) }
    var editingCharacter by remember { mutableStateOf<DramaCharacter?>(null) }
    var showAddCharacter by remember { mutableStateOf(false) }
    var editingScene by remember { mutableStateOf<DramaSceneBeat?>(null) }
    var scriptViewMode by remember { mutableIntStateOf(0) } // 0=Screenplay, 1=SRT, 2=Shot List

    var savedExports by remember { mutableStateOf<List<File>>(emptyList()) }

    LaunchedEffect(store) {
        val loaded = withContext(Dispatchers.IO) { store.loadAllSeries() }
        savedExports = withContext(Dispatchers.IO) { store.listExports() }
        if (loaded.isNotEmpty()) {
            savedSeries = loaded
            activeSeries = loaded.first()
            titleInput = activeSeries.title
            loglineInput = activeSeries.logline
            expandedSceneId = activeSeries.episodes.firstOrNull()?.scenes?.firstOrNull()?.id
        } else {
            withContext(Dispatchers.IO) { store.saveSeries(activeSeries) }
            savedSeries = listOf(activeSeries)
            expandedSceneId = activeSeries.episodes.firstOrNull()?.scenes?.firstOrNull()?.id
        }
    }

    fun persistSeries(updated: DramaSeriesProject) {
        activeSeries = updated
        scope.launch {
            withContext(Dispatchers.IO) { store.saveSeries(updated) }
            savedSeries = withContext(Dispatchers.IO) { store.loadAllSeries() }
        }
    }

    fun speakText(tag: String, text: String, pitch: Float = 1.0f, rate: Float = 0.96f) {
        if (!ttsReady) {
            statusBanner = "Android TextToSpeech is still warming up on this device."
            return
        }
        if (speakingTag == tag) {
            tts.stop()
            speakingTag = null
            return
        }
        val locale = Locale.forLanguageTag(activeSeries.language.bcp47Tag)
        val langResult = tts.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.setLanguage(Locale.ENGLISH)
        }
        tts.setPitch(pitch.coerceIn(0.65f, 1.4f))
        tts.setSpeechRate(rate.coerceIn(0.75f, 1.25f))
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, tag)
        speakingTag = tag
    }

    val currentEpisode = activeSeries.episodes.getOrNull(selectedEpisodeIndex) ?: activeSeries.episodes.firstOrNull()
    val currentAudit = remember(currentEpisode) { currentEpisode?.let { DramaMakerEngine.analyzeEpisodeTension(it) } }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(ObsidianCore, DeepCharcoal, DeepCharcoal))
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .navigationBarsPadding()
    ) {
        val contentMaxWidth = if (maxWidth > 840.dp) 840.dp else maxWidth
        Column(
            modifier = Modifier
                .widthIn(max = contentMaxWidth)
                .fillMaxSize()
                .align(Alignment.TopCenter)
        ) {
            // Top Studio Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("drama_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Icon(
                    imageVector = Icons.Default.TheaterComedy,
                    contentDescription = "Drama Maker",
                    tint = CinemaGold,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("DRAMA MAKER STUDIO", color = CinemaGold, fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    Text("${activeSeries.title} • ${activeSeries.episodes.size} Ep • ₹0.00", color = TextSecondary, fontSize = 10.sp)
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = NeonEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.45f))
                ) {
                    Text("ZERO COST", color = NeonEmerald, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }

            // Status strip
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                shape = RoundedCornerShape(10.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioCardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = CinemaGold)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(statusBanner, color = TextSecondary, fontSize = 11.sp, modifier = Modifier.weight(1f))
                    if (speakingTag != null) {
                        IconButton(onClick = { tts.stop(); speakingTag = null }) {
                            Icon(Icons.Default.Stop, contentDescription = "Stop playback", tint = AdyaElectricRed)
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // 5-Tab Bar
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = ObsidianCore,
                contentColor = CinemaGold,
                indicator = { tabPositions ->
                    if (selectedTab < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = CinemaGold
                        )
                    }
                }
            ) {
                DRAMA_TABS.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        modifier = Modifier.testTag("drama_tab_${label.lowercase(Locale.ROOT)}"),
                        text = {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = if (selectedTab == idx) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (selectedTab == idx) CinemaGold else TextSecondary
                            )
                        }
                    )
                }
            }

            // Active Tab Content
            AnimatedContent(targetState = selectedTab, label = "drama_tab_transition", modifier = Modifier.weight(1f)) { tab ->
                when (tab) {
                    0 -> CreateTab(
                        titleInput = titleInput,
                        onTitleChange = { titleInput = it },
                        loglineInput = loglineInput,
                        onLoglineChange = { loglineInput = it },
                        episodePrompt = episodePrompt,
                        onEpisodePromptChange = { episodePrompt = it },
                        series = activeSeries,
                        selectedCliffStyle = selectedCliffStyle,
                        onSelectCliffStyle = { selectedCliffStyle = it },
                        isBusy = isBusy,
                        onUpdateSeries = { persistSeries(it) },
                        onDraftLocalBlueprint = {
                            val nextEpNum = (activeSeries.episodes.maxOfOrNull { it.episodeNumber } ?: 0) + 1
                            val updatedSeries = activeSeries.copy(
                                title = titleInput.trim().ifBlank { activeSeries.title },
                                logline = loglineInput.trim().ifBlank { activeSeries.logline }
                            )
                            val ep = DramaMakerEngine.buildStructuredEpisodeScaffold(
                                seriesTitle = updatedSeries.title,
                                logline = episodePrompt.trim().ifBlank { updatedSeries.logline },
                                genre = updatedSeries.genre,
                                tone = updatedSeries.tone,
                                language = updatedSeries.language,
                                format = updatedSeries.format,
                                cliffhangerStyle = selectedCliffStyle,
                                episodeNumber = nextEpNum,
                                characters = updatedSeries.characters
                            )
                            val withEp = updatedSeries.copy(episodes = updatedSeries.episodes + ep)
                            persistSeries(withEp)
                            selectedEpisodeIndex = withEp.episodes.lastIndex
                            expandedSceneId = ep.scenes.firstOrNull()?.id
                            selectedTab = 1
                            statusBanner = "Drafted Episode $nextEpNum local blueprint (${ep.scenes.size} scenes, ₹0.00)."
                        },
                        onGenerateWithGemini = {
                            if (isBusy) return@CreateTab
                            isBusy = true
                            val nextEpNum = (activeSeries.episodes.maxOfOrNull { it.episodeNumber } ?: 0) + 1
                            val updatedSeries = activeSeries.copy(
                                title = titleInput.trim().ifBlank { activeSeries.title },
                                logline = loglineInput.trim().ifBlank { activeSeries.logline }
                            )
                            statusBanner = "Writing Episode $nextEpNum via Firebase AI Logic..."
                            scope.launch {
                                val res = aiService.generateEpisode(updatedSeries, nextEpNum, selectedCliffStyle, episodePrompt.trim())
                                isBusy = false
                                when (res) {
                                    is DramaAiResult.Success -> {
                                        val withEp = updatedSeries.copy(episodes = updatedSeries.episodes + res.data)
                                        persistSeries(withEp)
                                        selectedEpisodeIndex = withEp.episodes.lastIndex
                                        expandedSceneId = res.data.scenes.firstOrNull()?.id
                                        selectedTab = 1
                                        statusBanner = "Generated Episode $nextEpNum via ${res.modelUsed}!"
                                    }
                                    is DramaAiResult.Unavailable -> statusBanner = res.reason
                                    is DramaAiResult.Error -> statusBanner = "AI generation error: ${res.message}"
                                }
                            }
                        }
                    )

                    1 -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                activeSeries.episodes.forEachIndexed { idx, ep ->
                                    FilterChip(
                                        selected = idx == selectedEpisodeIndex,
                                        onClick = { selectedEpisodeIndex = idx },
                                        label = { Text("Ep ${ep.episodeNumber}: ${ep.title.take(14)}", fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = CinemaGold.copy(alpha = 0.22f),
                                            selectedLabelColor = CinemaGold
                                        )
                                    )
                                }
                            }
                        }
                        if (currentEpisode != null && currentAudit != null) {
                            item { DramaTensionArcCanvas(audit = currentAudit) }
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = StudioSurface),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, StudioCardBorder)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "EPISODE ${currentEpisode.episodeNumber}: ${currentEpisode.title}",
                                            color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Black
                                        )
                                        Text(text = currentEpisode.synopsis, color = TextSecondary, fontSize = 12.sp)
                                        Text(
                                            text = "Hook (${currentEpisode.cliffhangerStyle.displayName}): ${currentEpisode.cliffhangerHook}",
                                            color = AdyaElectricRed, fontSize = 11.sp, fontWeight = FontWeight.SemiBold
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    val fullRead = currentEpisode.scenes.joinToString(". ") { sc ->
                                                        sc.dialogueLines.joinToString(". ") { "${it.speaker}: ${it.text}" }
                                                    }
                                                    speakText("ep_${currentEpisode.id}", fullRead)
                                                },
                                                modifier = Modifier.testTag("drama_episode_table_read_btn")
                                            ) {
                                                Icon(
                                                    if (speakingTag == "ep_${currentEpisode.id}") Icons.Default.Stop else Icons.Default.PlayArrow,
                                                    contentDescription = "Full table read",
                                                    modifier = Modifier.size(16.dp), tint = CinemaGold
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(if (speakingTag == "ep_${currentEpisode.id}") "Stop" else "Read All", fontSize = 11.sp)
                                            }
                                            OutlinedButton(
                                                enabled = !isBusy,
                                                onClick = {
                                                    isBusy = true
                                                    statusBanner = "Upgrading Episode ${currentEpisode.episodeNumber} cliffhanger via Firebase AI Logic..."
                                                    scope.launch {
                                                        val r = aiService.enhanceCliffhanger(activeSeries, currentEpisode, selectedCliffStyle)
                                                        isBusy = false
                                                        when (r) {
                                                            is DramaAiResult.Success -> {
                                                                val eps = activeSeries.episodes.toMutableList()
                                                                eps[selectedEpisodeIndex] = r.data
                                                                persistSeries(activeSeries.copy(episodes = eps))
                                                                statusBanner = "Cliffhanger upgraded via ${r.modelUsed}!"
                                                            }
                                                            is DramaAiResult.Unavailable -> statusBanner = r.reason
                                                            is DramaAiResult.Error -> statusBanner = r.message
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.testTag("drama_upgrade_cliffhanger_btn")
                                            ) {
                                                Icon(Icons.Default.Bolt, contentDescription = "Upgrade cliffhanger", modifier = Modifier.size(16.dp), tint = AdyaElectricRed)
                                                Spacer(Modifier.width(4.dp))
                                                Text("Twist AI", fontSize = 11.sp)
                                            }
                                            if (activeSeries.episodes.size > 1) {
                                                IconButton(
                                                    onClick = {
                                                        val removedTitle = currentEpisode.title
                                                        val updatedEps = activeSeries.episodes.filterIndexed { i, _ -> i != selectedEpisodeIndex }
                                                        persistSeries(activeSeries.copy(episodes = updatedEps))
                                                        selectedEpisodeIndex = selectedEpisodeIndex.coerceIn(0, updatedEps.lastIndex)
                                                        statusBanner = "Deleted episode \"$removedTitle\"."
                                                    },
                                                    modifier = Modifier.testTag("drama_delete_episode_btn")
                                                ) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Delete episode", tint = AdyaElectricRed)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            items(currentEpisode.scenes, key = { it.id }) { scene ->
                                val sceneIndex = currentEpisode.scenes.indexOfFirst { it.id == scene.id }
                                DramaSceneBeatCard(
                                    scene = scene,
                                    expanded = expandedSceneId == scene.id,
                                    isSpeaking = speakingTag == "sc_${scene.id}",
                                    canMoveUp = sceneIndex > 0,
                                    canMoveDown = sceneIndex in 0 until currentEpisode.scenes.lastIndex,
                                    onToggleExpand = { expandedSceneId = if (expandedSceneId == scene.id) null else scene.id },
                                    onSpeakScene = {
                                        val txt = scene.dialogueLines.joinToString(". ") { "${it.speaker}: ${it.text}" }
                                            .ifBlank { scene.summary }
                                        val firstSpeaker = scene.dialogueLines.firstOrNull()?.speaker
                                        val voice = activeSeries.characters.firstOrNull { it.name.equals(firstSpeaker, true) }
                                        speakText("sc_${scene.id}", txt, voice?.voicePitch ?: 1.0f, voice?.voiceRate ?: 0.96f)
                                    },
                                    onMoveUp = {
                                        val reordered = DramaMakerEngine.moveScene(currentEpisode, sceneIndex, -1)
                                        val eps = activeSeries.episodes.toMutableList()
                                        eps[selectedEpisodeIndex] = reordered
                                        persistSeries(activeSeries.copy(episodes = eps))
                                        statusBanner = "Moved Scene ${scene.sceneNumber} earlier."
                                    },
                                    onMoveDown = {
                                        val reordered = DramaMakerEngine.moveScene(currentEpisode, sceneIndex, +1)
                                        val eps = activeSeries.episodes.toMutableList()
                                        eps[selectedEpisodeIndex] = reordered
                                        persistSeries(activeSeries.copy(episodes = eps))
                                        statusBanner = "Moved Scene ${scene.sceneNumber} later."
                                    },
                                    onToggleCliffhanger = {
                                        val toggled = DramaMakerEngine.toggleCliffhangerScene(currentEpisode, scene.id)
                                        val eps = activeSeries.episodes.toMutableList()
                                        eps[selectedEpisodeIndex] = toggled
                                        persistSeries(activeSeries.copy(episodes = eps))
                                        statusBanner = if (!scene.isCliffhangerBeat) "Marked Scene ${scene.sceneNumber} as cliffhanger." else "Cleared cliffhanger flag."
                                    },
                                    onEditScene = { editingScene = scene },
                                    onDeleteScene = {
                                        val remaining = currentEpisode.scenes.filterNot { it.id == scene.id }
                                            .mapIndexed { i, b -> b.copy(sceneNumber = i + 1) }
                                        val eps = activeSeries.episodes.toMutableList()
                                        eps[selectedEpisodeIndex] = currentEpisode.copy(scenes = remaining)
                                        persistSeries(activeSeries.copy(episodes = eps))
                                        statusBanner = "Removed scene and re-numbered arc."
                                    }
                                )
                            }
                            item {
                                OutlinedButton(
                                    onClick = {
                                        val speaker = activeSeries.characters.firstOrNull()?.name ?: "LEAD"
                                        val updatedEp = DramaMakerEngine.addBlankScene(currentEpisode, speaker)
                                        val eps = activeSeries.episodes.toMutableList()
                                        eps[selectedEpisodeIndex] = updatedEp
                                        persistSeries(activeSeries.copy(episodes = eps))
                                        expandedSceneId = updatedEp.scenes.lastOrNull()?.id
                                        statusBanner = "Added Scene ${updatedEp.scenes.size} to Episode ${updatedEp.episodeNumber}."
                                    },
                                    border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("drama_add_scene_btn")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add Scene Beat", color = CinemaGold, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    2 -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Button(
                                onClick = { showAddCharacter = true },
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = ObsidianCore),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("drama_add_character_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Drama Character", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        items(activeSeries.characters, key = { it.id }) { character ->
                            val count = currentAudit?.characterLineCounts?.entries
                                ?.firstOrNull { it.key.equals(character.name, ignoreCase = true) }?.value ?: 0
                            DramaCharacterCard(
                                character = character,
                                lineCount = count,
                                onSpeakSample = {
                                    speakText(
                                        "char_${character.id}",
                                        character.signatureLine.ifBlank { character.motivation },
                                        character.voicePitch,
                                        character.voiceRate
                                    )
                                },
                                onEdit = { editingCharacter = character },
                                onDelete = {
                                    persistSeries(activeSeries.copy(characters = activeSeries.characters.filterNot { it.id == character.id }))
                                    statusBanner = "Removed ${character.name} from cast bible."
                                }
                            )
                        }
                    }

                    3 -> {
                        val screenplay = remember(activeSeries, currentEpisode) {
                            currentEpisode?.let { DramaMakerEngine.formatStandardScreenplay(activeSeries, it) }.orEmpty()
                        }
                        val srt = remember(currentEpisode) {
                            currentEpisode?.let { DramaMakerEngine.formatDramaSrt(it) }.orEmpty()
                        }
                        val shotList = remember(currentEpisode) {
                            currentEpisode?.let { DramaMakerEngine.formatDirectorShotList(it) }.orEmpty()
                        }
                        val exportText = when (scriptViewMode) {
                            0 -> screenplay
                            1 -> srt
                            else -> shotList.joinToString("\n") { "${it.shotCode} [${it.framing}] ${it.subject} (${it.durationSec}s) — ${it.note}" }
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Screenplay", "SRT Track", "Shot List").forEachIndexed { idx, lbl ->
                                        FilterChip(
                                            selected = scriptViewMode == idx,
                                            onClick = { scriptViewMode = idx },
                                            label = { Text(lbl, fontSize = 11.sp) },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CinemaGold.copy(alpha = 0.22f))
                                        )
                                    }
                                }
                            }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("Drama Export", exportText))
                                            statusBanner = "Copied ${if (scriptViewMode == 1) "SRT subtitles" else "drama script"} to clipboard!"
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = ObsidianCore),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("drama_copy_export_btn")
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Copy", fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val send = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, exportText)
                                            }
                                            context.startActivity(Intent.createChooser(send, "Share Drama Script"))
                                        },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("drama_share_export_btn")
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Share")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val epNum = currentEpisode?.episodeNumber ?: 1
                                            val ext = when (scriptViewMode) {
                                                0 -> "fountain"
                                                1 -> "srt"
                                                else -> "shots.txt"
                                            }
                                            val safeTitle = activeSeries.title.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "drama" }
                                            val fileName = "${safeTitle}_ep${epNum}.$ext"
                                            scope.launch {
                                                val file = withContext(Dispatchers.IO) { store.saveExport(fileName, exportText) }
                                                savedExports = withContext(Dispatchers.IO) { store.listExports() }
                                                statusBanner = "Saved ${file.name} (${file.length()} bytes)."
                                            }
                                        },
                                        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.65f)),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("drama_save_export_btn")
                                    ) {
                                        Icon(Icons.Default.Save, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Save", color = NeonEmerald)
                                    }
                                }
                            }
                            if (savedExports.isNotEmpty()) {
                                item {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = StudioSurface,
                                        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.35f))
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("SAVED EXPORTS (${savedExports.size})", color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                            savedExports.take(4).forEach { file ->
                                                Text("• ${file.name} (${file.length()} B)", color = TextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                            }
                                        }
                                    }
                                }
                            }
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StudioHandoffChip("Storyboard", Icons.Default.PhotoLibrary, onOpenStoryboard)
                                    StudioHandoffChip("Video AI", Icons.Default.MovieCreation, onOpenVideoStudio)
                                    StudioHandoffChip("Songs AI", Icons.Default.MusicNote, onOpenSongsStudio)
                                    StudioHandoffChip("Film Editor", Icons.Default.MovieFilter, onOpenFilmEditor)
                                }
                            }
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = ObsidianCore,
                                    border = BorderStroke(1.dp, StudioCardBorder)
                                ) {
                                    Text(
                                        text = exportText.ifBlank { "Draft an episode in Create to inspect script, SRT, and shot list." },
                                        color = TextPrimary,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        lineHeight = 16.sp,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Button(
                                onClick = {
                                    val fresh = DramaMakerEngine.defaultSeriesProject(
                                        title = "New Drama #${savedSeries.size + 1}",
                                        genre = activeSeries.genre,
                                        tone = activeSeries.tone,
                                        language = activeSeries.language
                                    )
                                    persistSeries(fresh)
                                    titleInput = fresh.title
                                    loglineInput = fresh.logline
                                    selectedEpisodeIndex = 0
                                    selectedTab = 0
                                    statusBanner = "Created new drama series project."
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = ObsidianCore),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("drama_new_series_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("New Drama Series", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        items(savedSeries, key = { it.id }) { proj ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (proj.id == activeSeries.id) StudioSurfaceVariant else StudioSurface
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (proj.id == activeSeries.id) CinemaGold else StudioCardBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(proj.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${proj.genre.displayName} • ${proj.language.displayName} • ${proj.episodes.size} Ep • ${proj.characters.size} Cast",
                                            color = TextSecondary, fontSize = 11.sp
                                        )
                                    }
                                    OutlinedButton(onClick = {
                                        activeSeries = proj
                                        titleInput = proj.title
                                        loglineInput = proj.logline
                                        selectedEpisodeIndex = 0
                                        selectedTab = 1
                                        statusBanner = "Loaded \"${proj.title}\"."
                                    }) { Text("Open", fontSize = 11.sp) }
                                    if (savedSeries.size > 1) {
                                        IconButton(onClick = {
                                            scope.launch {
                                                withContext(Dispatchers.IO) { store.deleteSeries(proj.id) }
                                                val rest = withContext(Dispatchers.IO) { store.loadAllSeries() }
                                                savedSeries = rest
                                                if (activeSeries.id == proj.id && rest.isNotEmpty()) {
                                                    activeSeries = rest.first()
                                                    titleInput = activeSeries.title
                                                    loglineInput = activeSeries.logline
                                                    selectedEpisodeIndex = 0
                                                }
                                            }
                                        }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete series", tint = AdyaElectricRed)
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

    if (showAddCharacter || editingCharacter != null) {
        DramaCharacterDialog(
            initial = editingCharacter,
            onDismiss = { showAddCharacter = false; editingCharacter = null },
            onSave = { saved ->
                val list = activeSeries.characters.toMutableList()
                val idx = list.indexOfFirst { it.id == saved.id }
                if (idx >= 0) list[idx] = saved else list += saved
                persistSeries(activeSeries.copy(characters = list))
                showAddCharacter = false
                editingCharacter = null
                statusBanner = "Saved character ${saved.name}."
            }
        )
    }

    if (editingScene != null && currentEpisode != null) {
        DramaSceneEditDialog(
            scene = editingScene!!,
            speakerNames = activeSeries.characters.map { it.name },
            onDismiss = { editingScene = null },
            onSave = { updatedScene ->
                val scenes = currentEpisode.scenes.map { if (it.id == updatedScene.id) updatedScene else it }
                val eps = activeSeries.episodes.toMutableList()
                eps[selectedEpisodeIndex] = currentEpisode.copy(scenes = scenes)
                persistSeries(activeSeries.copy(episodes = eps))
                editingScene = null
                statusBanner = "Saved Scene ${updatedScene.sceneNumber}."
            }
        )
    }
}

@Composable
private fun CreateTab(
    titleInput: String,
    onTitleChange: (String) -> Unit,
    loglineInput: String,
    onLoglineChange: (String) -> Unit,
    episodePrompt: String,
    onEpisodePromptChange: (String) -> Unit,
    series: DramaSeriesProject,
    selectedCliffStyle: CliffhangerStyle,
    onSelectCliffStyle: (CliffhangerStyle) -> Unit,
    isBusy: Boolean,
    onUpdateSeries: (DramaSeriesProject) -> Unit,
    onDraftLocalBlueprint: () -> Unit,
    onGenerateWithGemini: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("SERIES CONCEPT", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                    OutlinedTextField(
                        value = titleInput, onValueChange = onTitleChange,
                        label = { Text("Drama Series Title") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("drama_title_input"),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CinemaGold, focusedLabelColor = CinemaGold)
                    )
                    OutlinedTextField(
                        value = loglineInput, onValueChange = onLoglineChange,
                        label = { Text("Central Conflict / Logline") }, maxLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("drama_logline_input"),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CinemaGold, focusedLabelColor = CinemaGold)
                    )
                    OutlinedTextField(
                        value = episodePrompt, onValueChange = onEpisodePromptChange,
                        label = { Text("Next Episode Twist or Focus (optional)") }, maxLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("drama_episode_prompt_input"),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, focusedLabelColor = CyberCyan)
                    )
                }
            }
        }

        item { ChipSelectorRow("GENRE", DramaGenre.entries, series.genre, { it.displayName }) { onUpdateSeries(series.copy(genre = it)) } }
        item { ChipSelectorRow("TONE", DramaTone.entries, series.tone, { it.displayName }) { onUpdateSeries(series.copy(tone = it)) } }
        item { ChipSelectorRow("LANGUAGE", DramaLanguage.entries, series.language, { it.displayName }) { onUpdateSeries(series.copy(language = it)) } }
        item { ChipSelectorRow("FORMAT", DramaFormat.entries, series.format, { it.displayName }) { onUpdateSeries(series.copy(format = it)) } }
        item { ChipSelectorRow("CLIFFHANGER ENDING", CliffhangerStyle.entries, selectedCliffStyle, { it.displayName }, onSelectCliffStyle) }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onGenerateWithGemini,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = ObsidianCore),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("drama_generate_ai_btn")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Generate Episode with Gemini AI", fontWeight = FontWeight.Black, fontSize = 13.sp)
                }
                OutlinedButton(
                    onClick = onDraftLocalBlueprint,
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("drama_draft_local_btn")
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Draft Instant Offline Blueprint (₹0.00)", color = CyberCyan, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun <T> ChipSelectorRow(
    heading: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(heading, color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { opt ->
                val active = opt == selected
                FilterChip(
                    selected = active,
                    onClick = { onSelect(opt) },
                    label = { Text(labelOf(opt), fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CinemaGold.copy(alpha = 0.22f),
                        selectedLabelColor = CinemaGold
                    )
                )
            }
        }
    }
}

@Composable
private fun StudioHandoffChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    OutlinedButton(onClick = onClick) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(16.dp), tint = CinemaGold)
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 11.sp)
    }
}
