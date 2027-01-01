package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.auth.findActivity
import com.example.data.firestore.FirestoreScriptDraft
import com.example.data.firestore.PROJECT_GENRE_OPTIONS
import com.example.data.firestore.PROJECT_VISUAL_STYLE_OPTIONS
import com.example.data.firestore.SCRIPT_ACT_FORMAT_PRESETS
import com.example.data.firestore.SCRIPT_DRAFT_STATUS_OPTIONS
import com.example.data.firestore.ScriptActStructure
import com.example.data.firestore.ScriptSceneBeat
import com.example.ai.GeneratedCinemaBreakdown
import com.example.ai.GeneratedSceneBreakdownItem
import com.example.ai.GeneratedVisualShotItem
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.CinemaStudioViewModel.ScriptBreakdownUiState
import com.example.ui.CinemaStudioViewModel.ScriptGenerationState
import com.example.ui.CinemaStudioViewModel.ScriptToCinemaUiState
import com.example.ui.components.CinemaBreakdownResultsCard
import com.example.ui.components.FilmScriptBreakdownInputCard
import com.example.ui.components.ScriptAutoSaveState
import com.example.ui.components.ScriptToCinemaEditorComponent
import kotlinx.coroutines.launch
import com.example.ui.theme.AdyaElectricRed
import com.example.ui.theme.AdyaNeonOrange
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianCore
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioCardBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt
import androidx.compose.material.icons.automirrored.filled.Send

private val SCRIPT_LANGUAGE_OPTIONS = listOf(
    "Hindi + English",
    "English (Hollywood)",
    "Hindi Theatrical",
    "Odia + Hindi"
)

private val SCRIPT_STARTER_PROMPTS = listOf(
    "Sci-Fi Mysticism" to "A quantum archivist beneath the Varanasi ghats discovers a submerged brass timepiece that rewrites 24 hours of human memory each midnight.",
    "Cyber Noir" to "In rain-drenched Neo-Mumbai 2099, an ex-forensic sound engineer tracks an AI syndicate stealing deceased composers' unreleased symphonies.",
    "Action Odyssey" to "Two estranged siblings piloting a damaged orbital tugboat must sling-shot around a collapsing magnetar to rescue a stranded colony."
)

/**
 * Script-to-Cinema Module backed by Firebase AI Logic (`gemini-3.8-flash`) and Cloud Firestore
 * (`/users/{userId}/script_drafts`).
 */
@Composable
fun ScriptToCinemaScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.scriptToCinemaUiState.collectAsState()
    val generationState by viewModel.scriptGenerationState.collectAsState()
    val activeDraft by viewModel.activeScriptDraft.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val activeProject by viewModel.activeProject.collectAsState()
    val statusMessage by viewModel.scriptToCinemaStatusMessage.collectAsState()
    val errorMessage by viewModel.scriptToCinemaErrorMessage.collectAsState()
    val authStatusMessage by viewModel.googleSignInStatusMessage.collectAsState()
    val authErrorMessage by viewModel.googleSignInError.collectAsState()
    val autoSaveState by viewModel.scriptAutoSaveState.collectAsState()
    val breakdownState by viewModel.scriptBreakdownState.collectAsState()

    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    ScriptToCinemaContent(
        uiState = uiState,
        generationState = generationState,
        activeDraft = activeDraft,
        isSignedIn = currentUser != null,
        userDisplayLabel = currentUser?.email ?: currentUser?.displayName,
        activeProjectTitle = activeProject.title,
        statusMessage = statusMessage ?: authStatusMessage,
        errorMessage = errorMessage ?: authErrorMessage,
        onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
        onGoogleSignIn = {
            context.findActivity()?.let { activity ->
                viewModel.signInWithGoogle(activity)
            }
        },
        onGenerateDraft = { prompt, genre, visualStyle, language, targetActs, targetDuration ->
            viewModel.generateAndSaveScreenplayDraft(
                prompt = prompt,
                genre = genre,
                visualStyle = visualStyle,
                language = language,
                targetActs = targetActs,
                targetDurationMinutes = targetDuration
            )
        },
        onSelectDraft = { draft ->
            viewModel.selectScriptDraft(draft)
        },
        onSaveEditedDraft = { updated ->
            viewModel.saveOrUpdateScriptDraft(updated)
        },
        onUpdateStatus = { draftId, status ->
            viewModel.updateScriptDraftStatus(draftId, status)
        },
        onPromoteToStudio = { draft ->
            viewModel.promoteDraftToStudio(draft, navigateToScreenplay = true)
        },
        onDeleteDraft = { draftId ->
            viewModel.deleteScriptDraft(draftId)
        },
        onDismissFeedback = {
            viewModel.clearScriptToCinemaFeedback()
            viewModel.clearGoogleAuthFeedback()
        },
        autoSaveState = autoSaveState,
        onAutoSaveScript = { draftId, title, scriptBody ->
            viewModel.autoSaveFilmScript(draftId = draftId, title = title, scriptBody = scriptBody)
        },
        onScriptAutoSavePending = {
            viewModel.markScriptAutoSavePending()
        },
        breakdownState = breakdownState,
        onAnalyzeScript = { scriptText, visualStyle, genre, aspectRatio ->
            viewModel.analyzeFilmScriptToCinema(
                scriptText = scriptText,
                visualStyle = visualStyle,
                genre = genre,
                aspectRatio = aspectRatio
            )
        },
        onSendBreakdownToEditor = { breakdown ->
            viewModel.sendCinemaBreakdownToEditor(breakdown, AppScreen.EDITOR)
        },
        onOpenTimelineFromBreakdown = { breakdown ->
            viewModel.sendCinemaBreakdownToEditor(breakdown, AppScreen.TIMELINE_EDITOR)
        },
        onShootVisualShot = { shot, scene ->
            viewModel.sendVisualShotToVideoStudio(shot, scene)
        },
        onDismissBreakdownError = {
            viewModel.clearScriptBreakdownError()
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScriptToCinemaContent(
    uiState: ScriptToCinemaUiState,
    generationState: ScriptGenerationState,
    activeDraft: FirestoreScriptDraft?,
    isSignedIn: Boolean,
    userDisplayLabel: String?,
    activeProjectTitle: String,
    statusMessage: String?,
    errorMessage: String?,
    onBack: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onGenerateDraft: (
        prompt: String,
        genre: String,
        visualStyle: String,
        language: String,
        targetActs: Int,
        targetDurationMinutes: Int
    ) -> Unit,
    onSelectDraft: (FirestoreScriptDraft) -> Unit,
    onSaveEditedDraft: (FirestoreScriptDraft) -> Unit,
    onUpdateStatus: (String, String) -> Unit,
    onPromoteToStudio: (FirestoreScriptDraft) -> Unit,
    onDeleteDraft: (String) -> Unit,
    onDismissFeedback: () -> Unit,
    modifier: Modifier = Modifier,
    autoSaveState: ScriptAutoSaveState = ScriptAutoSaveState.Idle,
    onAutoSaveScript: (draftId: String?, title: String, scriptBody: String) -> Unit = { _, _, _ -> },
    onScriptAutoSavePending: () -> Unit = {},
    breakdownState: ScriptBreakdownUiState = ScriptBreakdownUiState.Idle,
    onAnalyzeScript: (
        scriptText: String,
        visualStyle: String,
        genre: String,
        aspectRatio: String
    ) -> Unit = { _, _, _, _ -> },
    onSendBreakdownToEditor: (GeneratedCinemaBreakdown) -> Unit = {},
    onOpenTimelineFromBreakdown: (GeneratedCinemaBreakdown) -> Unit = {},
    onShootVisualShot: (GeneratedVisualShotItem, GeneratedSceneBreakdownItem?) -> Unit = { _, _ -> },
    onDismissBreakdownError: () -> Unit = {}
) {
    var promptText by remember { mutableStateOf("") }
    var selectedGenre by remember { mutableStateOf(PROJECT_GENRE_OPTIONS.first()) }
    var selectedVisualStyle by remember { mutableStateOf(PROJECT_VISUAL_STYLE_OPTIONS.first()) }
    var selectedLanguage by remember { mutableStateOf(SCRIPT_LANGUAGE_OPTIONS.first()) }
    var targetActs by remember { mutableIntStateOf(3) }
    var targetDurationMinutes by remember { mutableIntStateOf(120) }

    var editingDraft by remember { mutableStateOf<FirestoreScriptDraft?>(null) }
    var draftPendingDelete by remember { mutableStateOf<FirestoreScriptDraft?>(null) }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val hasFeedbackBanner = !statusMessage.isNullOrBlank() || !errorMessage.isNullOrBlank()

    val isGenerating = generationState is ScriptGenerationState.Generating

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("script_to_cinema_screen"),
        containerColor = DeepCharcoal,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.script_to_cinema_title),
                                color = TextPrimary,
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                color = CyberCyan.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "GEMINI AI",
                                    color = CyberCyan,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = userDisplayLabel?.let { "Linked: $activeProjectTitle • $it" }
                                ?: stringResource(R.string.script_to_cinema_subtitle),
                            color = TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("script_to_cinema_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Studio Dashboard",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    if (isSignedIn && uiState !is ScriptToCinemaUiState.Unauthenticated) {
                        IconButton(
                            onClick = {
                                val editorIndex =
                                    (if (hasFeedbackBanner) 1 else 0) +
                                        1 +
                                        (if (breakdownState is ScriptBreakdownUiState.Success) 1 else 0) +
                                        1
                                coroutineScope.launch {
                                    listState.animateScrollToItem(editorIndex)
                                }
                            },
                            modifier = Modifier.testTag("script_to_cinema_jump_editor_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.EditNote,
                                contentDescription = "Jump to Film Script Editor",
                                tint = CyberCyan
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBlack)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(StudioBackground),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .testTag("script_to_cinema_list"),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!statusMessage.isNullOrBlank() || !errorMessage.isNullOrBlank()) {
                    item(key = "feedback_banner") {
                        val isError = !errorMessage.isNullOrBlank()
                        val accent = if (isError) AdyaElectricRed else NeonEmerald
                        Surface(
                            color = accent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("script_to_cinema_feedback_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (isError) Icons.Default.CloudOff else Icons.Default.CloudDone,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = errorMessage ?: statusMessage.orEmpty(),
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                TextButton(
                                    onClick = onDismissFeedback,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Dismiss", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Primary Gemini Film Script Breakdown Input (accessible with or without Google Sign-In)
                item(key = "script_breakdown_input") {
                    FilmScriptBreakdownInputCard(
                        breakdownState = breakdownState,
                        defaultGenre = selectedGenre,
                        defaultVisualStyle = selectedVisualStyle,
                        onAnalyzeScript = onAnalyzeScript,
                        onDismissError = onDismissBreakdownError
                    )
                }

                // Gemini Generated Scene Breakdown, Character Descriptions & Visual Shot List
                if (breakdownState is ScriptBreakdownUiState.Success) {
                    item(key = "script_breakdown_results") {
                        CinemaBreakdownResultsCard(
                            breakdown = breakdownState.breakdown,
                            onSendToFilmEditor = onSendBreakdownToEditor,
                            onOpenTimeline = onOpenTimelineFromBreakdown,
                            onShootVisualShot = onShootVisualShot
                        )
                    }
                }

                if (!isSignedIn || uiState is ScriptToCinemaUiState.Unauthenticated) {
                    item(key = "auth_gate") {
                        ScriptToCinemaAuthGateCard(onGoogleSignIn = onGoogleSignIn)
                    }
                } else {
                    // 1. Prompt Architect Composer Card
                    item(key = "prompt_composer") {
                        ScriptPromptArchitectCard(
                            promptText = promptText,
                            onPromptChange = { promptText = it },
                            selectedGenre = selectedGenre,
                            onGenreSelected = { selectedGenre = it },
                            selectedVisualStyle = selectedVisualStyle,
                            onVisualStyleSelected = { selectedVisualStyle = it },
                            selectedLanguage = selectedLanguage,
                            onLanguageSelected = { selectedLanguage = it },
                            targetActs = targetActs,
                            onActsSelected = { targetActs = it },
                            targetDurationMinutes = targetDurationMinutes,
                            onDurationChanged = { targetDurationMinutes = it },
                            isGenerating = isGenerating,
                            onGenerateClick = {
                                onGenerateDraft(
                                    promptText,
                                    selectedGenre,
                                    selectedVisualStyle,
                                    selectedLanguage,
                                    targetActs,
                                    targetDurationMinutes
                                )
                            }
                        )
                    }

                    // 2. Interactive Film Script Editor (Formatting Toolbar + Live Preview + Firestore Auto-Save)
                    item(key = "script_editor_card") {
                        ScriptToCinemaEditorComponent(
                            activeDraft = activeDraft,
                            autoSaveState = autoSaveState,
                            isSignedIn = isSignedIn,
                            onAutoSaveScript = onAutoSaveScript,
                            onPendingEdit = onScriptAutoSavePending
                        )
                    }

                    // 3. Active Generation Progress Banner
                    if (isGenerating) {
                        item(key = "generating_banner") {
                            Surface(
                                color = ObsidianBlack,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("script_to_cinema_generating_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(18.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = CyberCyan,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = stringResource(R.string.script_to_cinema_generating),
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Structuring ${targetActs}-Act sluglines, camera direction & saving draft to Firestore...",
                                            color = TextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Active Screenplay Structure Inspector
                    if (activeDraft != null) {
                        item(key = "active_draft_viewer_${activeDraft.resolvedId()}") {
                            ActiveScreenplayDraftCard(
                                draft = activeDraft,
                                onEditDraft = { editingDraft = activeDraft },
                                onCycleStatus = { nextStatus ->
                                    onUpdateStatus(activeDraft.resolvedId(), nextStatus)
                                },
                                onPromoteToStudio = { onPromoteToStudio(activeDraft) },
                                onDeleteDraft = { draftPendingDelete = activeDraft }
                            )
                        }
                    }

                    // 4. Saved Cloud Firestore Drafts History
                    when (uiState) {
                        is ScriptToCinemaUiState.Loading -> {
                            item(key = "loading_drafts") {
                                Surface(
                                    color = ObsidianBlack,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, CharcoalBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("script_to_cinema_loading")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(18.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            color = CinemaGold,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Text(
                                            text = "Loading saved screenplay drafts from Cloud Firestore...",
                                            color = TextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }

                        is ScriptToCinemaUiState.Error -> {
                            item(key = "drafts_error") {
                                Surface(
                                    color = AdyaElectricRed.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, AdyaElectricRed),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("script_to_cinema_error")
                                ) {
                                    Text(
                                        text = uiState.message,
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        }

                        is ScriptToCinemaUiState.Ready -> {
                            item(key = "saved_drafts_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "SAVED FIRESTORE SCREENPLAY DRAFTS",
                                        color = CinemaGold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.8.sp
                                    )
                                    Text(
                                        text = "${uiState.drafts.size} DRAFTS",
                                        color = TextMuted,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            if (uiState.drafts.isEmpty()) {
                                item(key = "empty_drafts") {
                                    Surface(
                                        color = StudioSurface,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, CharcoalBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("script_to_cinema_empty_drafts")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(20.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AutoStories,
                                                contentDescription = null,
                                                tint = CinemaGold,
                                                modifier = Modifier.size(32.dp)
                                            )
                                            Text(
                                                text = "No Screenplay Drafts Saved Yet",
                                                color = TextPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Enter a movie concept above or tap a starter pitch chip to generate your first multi-act screenplay draft.",
                                                color = TextSecondary,
                                                fontSize = 12.sp,
                                                lineHeight = 17.sp
                                            )
                                        }
                                    }
                                }
                            } else {
                                items(
                                    items = uiState.drafts,
                                    key = { it.resolvedId().ifBlank { it.title } }
                                ) { draft ->
                                    val isSelected = activeDraft?.resolvedId() == draft.resolvedId()
                                    SavedScriptDraftRowCard(
                                        draft = draft,
                                        isSelected = isSelected,
                                        onSelect = { onSelectDraft(draft) },
                                        onEdit = { editingDraft = draft },
                                        onDelete = { draftPendingDelete = draft }
                                    )
                                }
                            }
                        }

                        ScriptToCinemaUiState.Unauthenticated -> Unit
                    }
                }
            }
        }
    }

    editingDraft?.let { target ->
        EditScriptDraftDialog(
            draft = target,
            onDismiss = { editingDraft = null },
            onSave = { updated ->
                onSaveEditedDraft(updated)
                editingDraft = null
            }
        )
    }

    draftPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { draftPendingDelete = null },
            containerColor = StudioSurface,
            icon = {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = null,
                    tint = AdyaElectricRed,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = "DELETE SCREENPLAY DRAFT",
                    color = AdyaElectricRed,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black
                )
            },
            text = {
                Text(
                    text = "Delete \"${target.title}\" from Cloud Firestore? This removes the saved screenplay outline permanently.",
                    color = TextPrimary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDraft(target.resolvedId())
                        draftPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdyaElectricRed),
                    modifier = Modifier.testTag("script_to_cinema_confirm_delete_btn")
                ) {
                    Text("Delete", color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { draftPendingDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            modifier = Modifier.testTag("script_to_cinema_delete_dialog")
        )
    }
}

@Composable
private fun ScriptToCinemaAuthGateCard(onGoogleSignIn: () -> Unit) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("script_to_cinema_auth_gate")
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(CinemaGold.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Google Sign-In Required",
                    tint = CinemaGold,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = stringResource(R.string.script_to_cinema_auth_title),
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.script_to_cinema_auth_subtitle),
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
            Button(
                onClick = onGoogleSignIn,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CinemaGold,
                    contentColor = StudioBackground
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("script_to_cinema_google_signin_btn")
            ) {
                Text(
                    text = stringResource(R.string.export_presets_sign_in_google),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScriptPromptArchitectCard(
    promptText: String,
    onPromptChange: (String) -> Unit,
    selectedGenre: String,
    onGenreSelected: (String) -> Unit,
    selectedVisualStyle: String,
    onVisualStyleSelected: (String) -> Unit,
    selectedLanguage: String,
    onLanguageSelected: (String) -> Unit,
    targetActs: Int,
    onActsSelected: (Int) -> Unit,
    targetDurationMinutes: Int,
    onDurationChanged: (Int) -> Unit,
    isGenerating: Boolean,
    onGenerateClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianCore),
        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("script_to_cinema_composer_card")
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF141824), ObsidianBlack)
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = CinemaGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "PROMPT-TO-SCREENPLAY ARCHITECT",
                    color = CinemaGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp
                )
            }

            OutlinedTextField(
                value = promptText,
                onValueChange = onPromptChange,
                label = { Text("Film Concept or Story Prompt", fontSize = 11.sp) },
                placeholder = {
                    Text(
                        "Describe your protagonist, world, inciting incident & stakes...",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                },
                minLines = 3,
                maxLines = 6,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CinemaGold,
                    unfocusedBorderColor = CharcoalBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedLabelColor = CinemaGold,
                    unfocusedLabelColor = TextSecondary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("script_to_cinema_prompt_input")
            )

            // Starter pitch quick chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "QUICK STARTER CONCEPTS",
                    color = TextMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SCRIPT_STARTER_PROMPTS.forEach { (label, starter) ->
                        Surface(
                            color = StudioSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, CharcoalBorder),
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onPromptChange(starter) }
                        ) {
                            Text(
                                text = "+ $label",
                                color = CyberCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Act structure & runtime row
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "ACT STRUCTURE & TARGET RUNTIME",
                    color = TextMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SCRIPT_ACT_FORMAT_PRESETS.forEach { count ->
                        val selected = targetActs == count
                        Surface(
                            color = if (selected) CinemaGold else StudioSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) CinemaGold else CharcoalBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onActsSelected(count) }
                                .testTag("script_to_cinema_acts_$count")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$count-Act",
                                    color = if (selected) StudioBackground else TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Target Runtime", color = TextSecondary, fontSize = 11.sp)
                    Text(
                        text = "$targetDurationMinutes mins",
                        color = CyberCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Slider(
                    value = targetDurationMinutes.toFloat(),
                    onValueChange = { onDurationChanged(it.roundToInt().coerceIn(30, 240)) },
                    valueRange = 30f..240f,
                    colors = SliderDefaults.colors(
                        thumbColor = CinemaGold,
                        activeTrackColor = CinemaGold,
                        inactiveTrackColor = StudioSurfaceVariant
                    )
                )
            }

            // Genre selector strip
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "GENRE & VISUAL TREATMENT",
                    color = TextMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PROJECT_GENRE_OPTIONS.forEach { genre ->
                        val selected = selectedGenre == genre
                        Surface(
                            color = if (selected) CyberCyan.copy(alpha = 0.2f) else StudioSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) CyberCyan else CharcoalBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onGenreSelected(genre) }
                        ) {
                            Text(
                                text = genre,
                                color = if (selected) CyberCyan else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PROJECT_VISUAL_STYLE_OPTIONS.forEach { style ->
                        val selected = selectedVisualStyle == style
                        Surface(
                            color = if (selected) NeonEmerald.copy(alpha = 0.18f) else StudioSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) NeonEmerald else CharcoalBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onVisualStyleSelected(style) }
                        ) {
                            Text(
                                text = style,
                                color = if (selected) NeonEmerald else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SCRIPT_LANGUAGE_OPTIONS.forEach { lang ->
                        val selected = selectedLanguage == lang
                        Surface(
                            color = if (selected) CinemaGold.copy(alpha = 0.2f) else StudioSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) CinemaGold else CharcoalBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onLanguageSelected(lang) }
                        ) {
                            Text(
                                text = lang,
                                color = if (selected) CinemaGold else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onGenerateClick,
                enabled = !isGenerating && promptText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CinemaGold,
                    contentColor = StudioBackground,
                    disabledContainerColor = StudioSurfaceVariant,
                    disabledContentColor = TextMuted
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("script_to_cinema_generate_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isGenerating) {
                        stringResource(R.string.script_to_cinema_generating).uppercase()
                    } else {
                        stringResource(R.string.script_to_cinema_generate_button).uppercase()
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveScreenplayDraftCard(
    draft: FirestoreScriptDraft,
    onEditDraft: () -> Unit,
    onCycleStatus: (String) -> Unit,
    onPromoteToStudio: () -> Unit,
    onDeleteDraft: () -> Unit
) {
    val draftId = draft.resolvedId()
    val statusAccent = when (draft.status) {
        "Sent to Studio" -> NeonEmerald
        "Refined" -> CyberCyan
        else -> CinemaGold
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(1.5.dp, statusAccent.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("script_to_cinema_active_draft_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = statusAccent.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, statusAccent.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = draft.status.uppercase(),
                                color = statusAccent,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "${draft.actsCount} ACTS • ${draft.totalSceneBeats()} SCENES",
                            color = TextMuted,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = draft.title,
                        color = TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "${draft.genre} • ${draft.language} • ${draft.targetDurationMinutes} mins • ${draft.modelUsed}",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onEditDraft,
                        modifier = Modifier.testTag("script_to_cinema_edit_draft_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Draft Title & Status",
                            tint = CyberCyan
                        )
                    }
                    IconButton(
                        onClick = onDeleteDraft,
                        modifier = Modifier.testTag("script_to_cinema_delete_active_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete Draft",
                            tint = AdyaElectricRed
                        )
                    }
                }
            }

            // Logline & Theme
            Surface(
                color = StudioSurfaceVariant,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.5.dp, CharcoalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("LOGLINE", color = CinemaGold, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    Text(draft.logline, color = TextPrimary, fontSize = 12.sp, lineHeight = 17.sp)
                    if (draft.theme.isNotBlank()) {
                        Text(
                            text = "Theme: ${draft.theme}",
                            color = CyberCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Character Roster
            if (draft.characterRoster.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Group,
                            contentDescription = null,
                            tint = NeonEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "CAST ROSTER",
                            color = TextMuted,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        draft.characterRoster.forEach { character ->
                            Surface(
                                color = NeonEmerald.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(0.5.dp, NeonEmerald.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = character,
                                    color = NeonEmerald,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Status quick switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SCRIPT_DRAFT_STATUS_OPTIONS.forEach { statusOption ->
                    val selected = draft.status == statusOption
                    Surface(
                        color = if (selected) statusAccent.copy(alpha = 0.22f) else StudioSurfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (selected) statusAccent else CharcoalBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onCycleStatus(statusOption) }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                            Text(
                                text = statusOption,
                                color = if (selected) statusAccent else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = CharcoalBorder)

            // Act Breakdown Cards
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "MULTI-ACT SCREENPLAY BREAKDOWN",
                    color = TextMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                draft.acts.forEachIndexed { index, act ->
                    ActStructureExpandableCard(
                        act = act,
                        initiallyExpanded = index == 0,
                        tagPrefix = "${draftId}_act_${act.actNumber}"
                    )
                }
            }

            Button(
                onClick = onPromoteToStudio,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonEmerald,
                    contentColor = StudioBackground
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("script_to_cinema_promote_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.script_to_cinema_promote_button).uppercase(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
private fun ActStructureExpandableCard(
    act: ScriptActStructure,
    initiallyExpanded: Boolean,
    tagPrefix: String
) {
    var expanded by remember(act.actNumber, act.actTitle) { mutableStateOf(initiallyExpanded) }

    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, CharcoalBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("act_card_$tagPrefix")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = act.actTitle.ifBlank { "ACT ${act.actNumber}" },
                        color = CinemaGold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "${act.scenes.size} Scene Beats",
                        color = TextMuted,
                        fontSize = 10.sp
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse Act" else "Expand Act",
                    tint = TextSecondary
                )
            }

            if (act.summary.isNotBlank()) {
                Text(
                    text = act.summary,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }

            if (expanded) {
                act.scenes.forEach { beat ->
                    SceneBeatItemCard(beat = beat)
                }
            }
        }
    }
}

@Composable
private fun SceneBeatItemCard(beat: ScriptSceneBeat) {
    Surface(
        color = StudioBackground,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.5.dp, StudioCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SC ${beat.sceneNumber} • ${beat.slugline}",
                    color = CyberCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${beat.estimatedDurationSec}s",
                    color = TextMuted,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Text(
                text = beat.summary,
                color = TextPrimary,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )

            if (beat.characters.isNotEmpty()) {
                Text(
                    text = "Cast: ${beat.characters.joinToString(", ")}",
                    color = NeonEmerald,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            if (beat.cameraNote.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = null,
                        tint = AdyaNeonOrange,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = beat.cameraNote,
                        color = AdyaNeonOrange,
                        fontSize = 10.sp
                    )
                }
            }

            if (beat.audioCue.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = beat.audioCue,
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedScriptDraftRowCard(
    draft: FirestoreScriptDraft,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val draftId = draft.resolvedId()
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) CinemaGold else CharcoalBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("script_to_cinema_saved_draft_card_$draftId")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Description,
                    contentDescription = null,
                    tint = if (isSelected) CinemaGold else CyberCyan,
                    modifier = Modifier.size(20.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = draft.title,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${draft.status} • ${draft.actsCount} Acts • ${draft.totalSceneBeats()} Scenes • ${draft.formattedUpdatedAt()}",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Text(
                        text = draft.logline,
                        color = TextMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("script_to_cinema_saved_draft_edit_$draftId")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Saved Draft",
                        tint = CyberCyan
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("script_to_cinema_saved_draft_delete_$draftId")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete Saved Draft",
                        tint = AdyaElectricRed
                    )
                }
            }
        }
    }
}

@Composable
private fun EditScriptDraftDialog(
    draft: FirestoreScriptDraft,
    onDismiss: () -> Unit,
    onSave: (FirestoreScriptDraft) -> Unit
) {
    var title by remember(draft.resolvedId()) { mutableStateOf(draft.title) }
    var logline by remember(draft.resolvedId()) { mutableStateOf(draft.logline) }
    var status by remember(draft.resolvedId()) { mutableStateOf(draft.status) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        icon = {
            Icon(
                imageVector = Icons.Default.MovieCreation,
                contentDescription = null,
                tint = CinemaGold
            )
        },
        title = {
            Text(
                text = "EDIT SCREENPLAY DRAFT",
                color = CinemaGold,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Screenplay Title", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CinemaGold,
                        unfocusedBorderColor = CharcoalBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("script_to_cinema_edit_title_input")
                )
                OutlinedTextField(
                    value = logline,
                    onValueChange = { logline = it },
                    label = { Text("Logline", fontSize = 11.sp) },
                    minLines = 2,
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CinemaGold,
                        unfocusedBorderColor = CharcoalBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SCRIPT_DRAFT_STATUS_OPTIONS.forEach { option ->
                        val selected = status == option
                        Surface(
                            color = if (selected) CinemaGold else StudioSurfaceVariant,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, if (selected) CinemaGold else CharcoalBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { status = option }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = option,
                                    color = if (selected) StudioBackground else TextPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        draft.copy(
                            title = title.trim().ifBlank { draft.title },
                            logline = logline.trim().ifBlank { draft.logline },
                            status = status
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CinemaGold,
                    contentColor = StudioBackground
                ),
                modifier = Modifier.testTag("script_to_cinema_edit_save_btn")
            ) {
                Text("Save Draft", fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
        modifier = Modifier.testTag("script_to_cinema_edit_dialog")
    )
}
