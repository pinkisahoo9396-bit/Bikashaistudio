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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.auth.findActivity
import com.example.data.firestore.FirestoreCharacterDnaProfile
import com.example.data.local.ScreenplaySceneEntity
import com.example.data.models.CharacterDnaProfile
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.CinemaStudioViewModel.CharacterDnaUiState
import com.example.ui.components.CharacterDnaEditorDialog
import com.example.ui.components.CharacterDnaVisualProfileCard
import com.example.ui.theme.AdyaElectricRed
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianCore
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

enum class CharacterDnaFilterMode(val label: String, val testTag: String) {
    ALL("All Cast", "character_dna_filter_all"),
    LOCKED("Locked for Scenes", "character_dna_filter_locked"),
    CURRENT_PROJECT("Active Project", "character_dna_filter_project")
}

/**
 * Character DNA Visual Profile Studio backed by Cloud Firestore (`/users/{userId}/character_dna_profiles`).
 *
 * Enables filmmakers to create, lock, edit, synthesize, and sync visual character profiles
 * so facial features, wardrobe, lighting, and deterministic seeds remain consistent across
 * every generated scene in the cinema studio.
 */
@Composable
fun CharacterDnaStudioScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val uiState by viewModel.characterDnaUiState.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val activeProjectId by viewModel.currentProjectId.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isCharacterDnaGenerating.collectAsStateWithLifecycle()
    val isSaving by viewModel.isCharacterDnaSaving.collectAsStateWithLifecycle()
    val statusMessage by viewModel.characterDnaStatusMessage.collectAsStateWithLifecycle()
    val firestoreError by viewModel.characterDnaFirestoreError.collectAsStateWithLifecycle()
    val generationError by viewModel.characterDnaGenerationError.collectAsStateWithLifecycle()
    val localProjectCharacters by viewModel.enrichedProjectCharacters.collectAsStateWithLifecycle()
    val projectScenes by viewModel.currentScreenplayScenes.collectAsStateWithLifecycle()
    val phase22Feedback by viewModel.phase22Feedback.collectAsStateWithLifecycle()
    val phase22Error by viewModel.phase22Error.collectAsStateWithLifecycle()
    val authStatusMessage by viewModel.googleSignInStatusMessage.collectAsStateWithLifecycle()
    val authErrorMessage by viewModel.googleSignInError.collectAsStateWithLifecycle()

    var localCopiedMessage by remember { mutableStateOf<String?>(null) }

    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    CharacterDnaScreenContent(
        uiState = uiState,
        isSignedIn = currentUser != null,
        userDisplayLabel = currentUser?.email ?: currentUser?.displayName,
        activeProjectId = activeProjectId,
        activeProjectTitle = activeProject.title,
        isGenerating = isGenerating,
        isSaving = isSaving,
        statusMessage = localCopiedMessage ?: phase22Feedback ?: statusMessage ?: authStatusMessage,
        errorMessage = phase22Error ?: firestoreError ?: generationError ?: authErrorMessage,
        localProjectCharacters = localProjectCharacters,
        projectScenes = projectScenes,
        onGenerateLocalProjectCharacter = { name, concept ->
            localCopiedMessage = null
            viewModel.generateLocalProjectCharacterWithGemini(name, concept)
        },
        onLinkCharacterToScene = { charName, sceneNum ->
            localCopiedMessage = null
            viewModel.linkCharacterToScreenplayScene(charName, sceneNum)
        },
        onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
        onGoogleSignIn = {
            context.findActivity()?.let { activity ->
                viewModel.signInWithGoogle(activity)
            }
        },
        onSaveProfile = { profile ->
            localCopiedMessage = null
            viewModel.saveFirestoreCharacterDna(profile)
        },
        onToggleLock = { profileId, locked ->
            localCopiedMessage = null
            viewModel.toggleCharacterDnaIdentityLock(profileId, locked)
        },
        onDeleteProfile = { profileId ->
            localCopiedMessage = null
            viewModel.deleteFirestoreCharacterDna(profileId)
        },
        onSeedStarters = {
            localCopiedMessage = null
            viewModel.seedStarterCharacterDnaProfiles()
        },
        onSynthesizeWithAi = { name, concept ->
            localCopiedMessage = null
            viewModel.generateCharacterDna(name = name, concept = concept, referenceBitmap = null)
        },
        onApplyToScene = { profile ->
            localCopiedMessage = null
            viewModel.applyCharacterDnaToSceneStudio(profile, openImageStudio = true)
        },
        onCopyAnchor = { anchorText ->
            clipboard.setText(AnnotatedString(anchorText))
            localCopiedMessage = "Copied Character DNA consistency prompt anchor to clipboard."
        },
        onDismissFeedback = {
            localCopiedMessage = null
            viewModel.clearCharacterDnaFeedback()
            viewModel.clearPhase22Messages()
            viewModel.clearGoogleAuthFeedback()
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterDnaScreenContent(
    uiState: CharacterDnaUiState,
    isSignedIn: Boolean,
    userDisplayLabel: String?,
    activeProjectId: String,
    activeProjectTitle: String,
    isGenerating: Boolean,
    isSaving: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    onBack: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onSaveProfile: (FirestoreCharacterDnaProfile) -> Unit,
    onToggleLock: (profileId: String, locked: Boolean) -> Unit,
    onDeleteProfile: (profileId: String) -> Unit,
    onSeedStarters: () -> Unit,
    onSynthesizeWithAi: (name: String, concept: String) -> Unit,
    onApplyToScene: (FirestoreCharacterDnaProfile) -> Unit,
    onCopyAnchor: (String) -> Unit,
    onDismissFeedback: () -> Unit,
    modifier: Modifier = Modifier,
    localProjectCharacters: List<CharacterDnaProfile> = emptyList(),
    projectScenes: List<ScreenplaySceneEntity> = emptyList(),
    onGenerateLocalProjectCharacter: (name: String, concept: String) -> Unit = { _, _ -> },
    onLinkCharacterToScene: (characterName: String, sceneNumber: Int) -> Unit = { _, _ -> }
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(CharacterDnaFilterMode.ALL) }
    var quickPrompt by remember { mutableStateOf("") }
    var localCharName by remember { mutableStateOf("") }
    var localCharConcept by remember { mutableStateOf("") }
    var expandCombinedAnchor by remember { mutableStateOf(false) }

    var showEditorDialog by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<FirestoreCharacterDnaProfile?>(null) }
    var profilePendingDelete by remember { mutableStateOf<FirestoreCharacterDnaProfile?>(null) }

    val allProfiles = (uiState as? CharacterDnaUiState.Ready)?.profiles.orEmpty()
    val lockedProfiles = remember(allProfiles) { allProfiles.filter { it.identityLocked } }
    val filteredProfiles = remember(allProfiles, searchQuery, filterMode, activeProjectId) {
        allProfiles.filter { profile ->
            val matchesFilter = when (filterMode) {
                CharacterDnaFilterMode.ALL -> true
                CharacterDnaFilterMode.LOCKED -> profile.identityLocked
                CharacterDnaFilterMode.CURRENT_PROJECT ->
                    profile.projectId.isBlank() || profile.projectId == activeProjectId
            }
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                profile.name.contains(q, ignoreCase = true) ||
                profile.role.contains(q, ignoreCase = true) ||
                profile.facialFeatures.contains(q, ignoreCase = true) ||
                profile.signatureWardrobe.contains(q, ignoreCase = true) ||
                profile.styleTags.any { it.contains(q, ignoreCase = true) }
            matchesFilter && matchesQuery
        }
    }

    val combinedAnchorBlock = remember(lockedProfiles) {
        lockedProfiles.joinToString("\n") { it.compiledPromptAnchor() }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("character_dna_studio_screen"),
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
                                text = stringResource(R.string.character_dna_title),
                                color = TextPrimary,
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                color = NeonEmerald.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "CLOUD DNA",
                                    color = NeonEmerald,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = userDisplayLabel?.let { "$activeProjectTitle • $it" }
                                ?: stringResource(R.string.character_dna_subtitle),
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
                        modifier = Modifier.testTag("character_dna_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Studio Dashboard",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    if (isSignedIn && uiState !is CharacterDnaUiState.Unauthenticated) {
                        IconButton(
                            onClick = {
                                editingProfile = null
                                showEditorDialog = true
                            },
                            modifier = Modifier.testTag("character_dna_topbar_add_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = stringResource(R.string.character_dna_new_profile),
                                tint = CinemaGold
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBlack)
            )
        },
        floatingActionButton = {
            if (isSignedIn && uiState !is CharacterDnaUiState.Unauthenticated) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingProfile = null
                        showEditorDialog = true
                    },
                    containerColor = CinemaGold,
                    contentColor = StudioBackground,
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = {
                        Text(
                            text = stringResource(R.string.character_dna_new_profile),
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                    },
                    modifier = Modifier.testTag("character_dna_fab_new")
                )
            }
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
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .testTag("character_dna_list"),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Status / Error Feedback Banner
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
                                .testTag("character_dna_feedback_banner")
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

                if (!isSignedIn || uiState is CharacterDnaUiState.Unauthenticated) {
                    item(key = "auth_gate") {
                        CharacterDnaAuthGateCard(onGoogleSignIn = onGoogleSignIn)
                    }
                } else {
                    // 1. Cross-Scene Consistency Control Card
                    item(key = "consistency_summary") {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = ObsidianCore),
                            border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("character_dna_consistency_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0xFF151926), ObsidianBlack)
                                        )
                                    )
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Fingerprint,
                                            contentDescription = null,
                                            tint = CinemaGold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "CROSS-SCENE VISUAL CONSISTENCY ENGINE",
                                            color = CinemaGold,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 0.8.sp
                                        )
                                    }

                                    if (isSaving) {
                                        CircularProgressIndicator(
                                            color = CinemaGold,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = "Store structured facial geometry, wardrobe, lighting, and deterministic seeds in Cloud Firestore. Locked profiles are automatically injected into generated scenes.",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    DnaMetricBadge(
                                        label = "LOCKED FOR SCENES",
                                        value = "${lockedProfiles.size}",
                                        accent = NeonEmerald,
                                        modifier = Modifier.weight(1f)
                                    )
                                    DnaMetricBadge(
                                        label = "FIRESTORE PROFILES",
                                        value = "${allProfiles.size}",
                                        accent = CyberCyan,
                                        modifier = Modifier.weight(1f)
                                    )
                                    DnaMetricBadge(
                                        label = "SCENE INJECTIONS",
                                        value = "${allProfiles.sumOf { it.sceneUsageCount }}",
                                        accent = CinemaGold,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                if (lockedProfiles.isNotEmpty()) {
                                    Surface(
                                        color = StudioBackground,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.4f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 40.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable { expandCombinedAnchor = !expandCombinedAnchor },
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "ACTIVE CAST SCENE PROMPT ANCHOR (${lockedProfiles.size})",
                                                    color = NeonEmerald,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Black
                                                )
                                                Icon(
                                                    imageVector = if (expandCombinedAnchor) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                    contentDescription = "Toggle combined scene anchor",
                                                    tint = NeonEmerald,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }

                                            if (expandCombinedAnchor) {
                                                Text(
                                                    text = combinedAnchorBlock,
                                                    color = TextSecondary,
                                                    fontSize = 10.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    lineHeight = 14.sp
                                                )
                                                OutlinedButton(
                                                    onClick = { onCopyAnchor(combinedAnchorBlock) },
                                                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.6f)),
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier
                                                        .defaultMinSize(minHeight = 48.dp)
                                                        .testTag("character_dna_copy_all_anchors_btn")
                                                ) {
                                                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Copy Full Cast Anchor Block", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Quick Gemini AI Synthesizer Card
                    item(key = "ai_synthesizer") {
                        Surface(
                            color = StudioSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CharcoalBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("character_dna_ai_synth_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "AI CHARACTER DNA SYNTHESIZER (AUTO-SYNC TO FIRESTORE)",
                                    color = CyberCyan,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.6.sp
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = quickPrompt,
                                        onValueChange = { quickPrompt = it },
                                        placeholder = {
                                            Text("e.g. Maya - 28yo cyber-forensics hacker in Neo-Mumbai", fontSize = 11.sp)
                                        },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = CyberCyan,
                                            unfocusedBorderColor = CharcoalBorder,
                                            focusedTextColor = TextPrimary,
                                            unfocusedTextColor = TextPrimary
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("character_dna_ai_prompt_input")
                                    )
                                    Button(
                                        onClick = {
                                            val concept = quickPrompt.trim()
                                            if (concept.isNotBlank()) {
                                                val derivedName = concept.split("-", ",").firstOrNull()?.trim()
                                                    ?.ifBlank { "Protagonist" } ?: "Protagonist"
                                                onSynthesizeWithAi(derivedName, concept)
                                                quickPrompt = ""
                                            }
                                        },
                                        enabled = !isGenerating && quickPrompt.isNotBlank(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CyberCyan,
                                            contentColor = StudioBackground,
                                            disabledContainerColor = StudioSurfaceVariant,
                                            disabledContentColor = TextMuted
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("character_dna_ai_synth_btn")
                                    ) {
                                        if (isGenerating) {
                                            CircularProgressIndicator(
                                                color = StudioBackground,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        } else {
                                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Synthesize", fontSize = 11.sp, fontWeight = FontWeight.Black)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. Search & Filter Bar
                    item(key = "search_filter_bar") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                leadingIcon = {
                                    Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                                },
                                placeholder = { Text("Search cast by name, role, wardrobe, or style tag...", fontSize = 11.sp) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CinemaGold,
                                    unfocusedBorderColor = CharcoalBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("character_dna_search_input")
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CharacterDnaFilterMode.entries.forEach { mode ->
                                    val selected = filterMode == mode
                                    Surface(
                                        color = if (selected) CinemaGold.copy(alpha = 0.2f) else StudioSurfaceVariant,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, if (selected) CinemaGold else CharcoalBorder),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { filterMode = mode }
                                            .testTag(mode.testTag)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = mode.label,
                                                color = if (selected) CinemaGold else TextSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. Firestore Visual Profiles List / State Views
                    when (uiState) {
                        is CharacterDnaUiState.Loading -> {
                            item(key = "loading_profiles") {
                                Surface(
                                    color = ObsidianBlack,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, CharcoalBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("character_dna_loading")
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
                                            text = "Syncing Character DNA visual profiles from Cloud Firestore...",
                                            color = TextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }

                        is CharacterDnaUiState.Error -> {
                            item(key = "error_profiles") {
                                Surface(
                                    color = AdyaElectricRed.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, AdyaElectricRed),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("character_dna_error")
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

                        is CharacterDnaUiState.Ready -> {
                            if (filteredProfiles.isEmpty()) {
                                item(key = "empty_profiles") {
                                    Surface(
                                        color = StudioSurface,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, CharcoalBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("character_dna_empty")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(22.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Face,
                                                contentDescription = null,
                                                tint = CinemaGold,
                                                modifier = Modifier.size(38.dp)
                                            )
                                            Text(
                                                text = if (allProfiles.isEmpty()) {
                                                    "No Character DNA Visual Profiles Yet"
                                                } else {
                                                    "No Matching Profiles for Filter"
                                                },
                                                color = TextPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = if (allProfiles.isEmpty()) {
                                                    "Create your first Firestore character visual profile or load 3 production-ready starter cast members to maintain visual consistency across generated scenes."
                                                } else {
                                                    "Try clearing your search query or switching back to All Cast."
                                                },
                                                color = TextSecondary,
                                                fontSize = 12.sp,
                                                lineHeight = 17.sp
                                            )
                                            if (allProfiles.isEmpty()) {
                                                Button(
                                                    onClick = onSeedStarters,
                                                    enabled = !isSaving,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = CinemaGold,
                                                        contentColor = StudioBackground
                                                    ),
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(48.dp)
                                                        .testTag("character_dna_seed_btn")
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.character_dna_seed_starters),
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Black
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                items(
                                    items = filteredProfiles,
                                    key = { it.resolvedId().ifBlank { it.name } }
                                ) { profile ->
                                    CharacterDnaVisualProfileCard(
                                        profile = profile,
                                        onToggleLock = { nextLocked ->
                                            onToggleLock(profile.resolvedId(), nextLocked)
                                        },
                                        onApplyToScene = { onApplyToScene(profile) },
                                        onCopyAnchor = onCopyAnchor,
                                        onEdit = {
                                            editingProfile = profile
                                            showEditorDialog = true
                                        },
                                        onDelete = { profilePendingDelete = profile }
                                    )
                                }
                            }
                        }

                        CharacterDnaUiState.Unauthenticated -> Unit
                    }
                }

                // Phase 22: Project Character Intelligence (Local Room + Gemini — always available with or without Cloud Sign-In)
                item(key = "phase22_project_characters") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ObsidianCore),
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("project_character_intelligence_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ENGINE 05: PROJECT CHARACTER INTELLIGENCE (ROOM)",
                                    color = CyberCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "${localProjectCharacters.size} saved",
                                    color = CinemaGold,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedTextField(
                                value = localCharName,
                                onValueChange = { localCharName = it },
                                label = { Text("Character Name (e.g. Inspector Arjun)", fontSize = 10.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("local_character_name_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CyberCyan,
                                    unfocusedBorderColor = CharcoalBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                            OutlinedTextField(
                                value = localCharConcept,
                                onValueChange = { localCharConcept = it },
                                label = { Text("Role, Personality & Story Arc Concept", fontSize = 10.sp) },
                                minLines = 2,
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth().testTag("local_character_concept_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CyberCyan,
                                    unfocusedBorderColor = CharcoalBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                            Button(
                                onClick = {
                                    onGenerateLocalProjectCharacter(localCharName, localCharConcept)
                                    localCharName = ""
                                    localCharConcept = ""
                                },
                                enabled = !isGenerating && localCharName.isNotBlank() && localCharConcept.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("generate_local_character_button")
                            ) {
                                if (isGenerating) {
                                    CircularProgressIndicator(color = StudioBackground, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Generating Character Profile...", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("GENERATE STRUCTURED CHARACTER (GEMINI)", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                }
                            }

                            if (localProjectCharacters.isEmpty()) {
                                Text(
                                    text = "No Room character profiles saved for this project yet. Generate one above or run Auto-Prepare Film from Story Intelligence.",
                                    color = TextSecondary,
                                    fontSize = 10.sp
                                )
                            } else {
                                localProjectCharacters.forEach { profile ->
                                    Surface(
                                        color = StudioSurfaceVariant,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, CharcoalBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("local_character_card_${profile.name}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${profile.name.uppercase()} • ${profile.ageDescription}",
                                                    color = CinemaGold,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Black
                                                )
                                                if (profile.connectedSceneNumbers.isNotEmpty()) {
                                                    Text(
                                                        text = "Scenes: ${profile.connectedSceneNumbers.joinToString(", ") { "S$it" }}",
                                                        color = NeonEmerald,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "Appearance: ${profile.facialAppearance} | Hair: ${profile.hairstyle} | Wardrobe: ${profile.clothing}",
                                                color = TextPrimary,
                                                fontSize = 10.sp
                                            )
                                            Text(
                                                text = "Personality: ${profile.personality}",
                                                color = TextSecondary,
                                                fontSize = 10.sp
                                            )
                                            if (profile.speakingStyle.isNotBlank() || profile.voiceDescription.isNotBlank()) {
                                                Text(
                                                    text = "Speaking Style: ${profile.speakingStyle.ifBlank { profile.voiceDescription }}",
                                                    color = CyberCyan,
                                                    fontSize = 10.sp
                                                )
                                            }
                                            if (profile.relationships.isNotBlank()) {
                                                Text(
                                                    text = "Relationships: ${profile.relationships}",
                                                    color = TextSecondary,
                                                    fontSize = 10.sp
                                                )
                                            }
                                            if (profile.backstory.isNotBlank()) {
                                                Text(
                                                    text = "Backstory: ${profile.backstory}",
                                                    color = TextMuted,
                                                    fontSize = 10.sp
                                                )
                                            }
                                            if (projectScenes.isNotEmpty()) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("Link Scene:", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                    projectScenes.forEach { sc ->
                                                        val isLinked = sc.sceneNumber in profile.connectedSceneNumbers
                                                        Surface(
                                                            color = if (isLinked) NeonEmerald.copy(alpha = 0.22f) else StudioSurface,
                                                            shape = RoundedCornerShape(6.dp),
                                                            border = BorderStroke(1.dp, if (isLinked) NeonEmerald else CharcoalBorder),
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .clickable { onLinkCharacterToScene(profile.name, sc.sceneNumber) }
                                                        ) {
                                                            Text(
                                                                text = if (isLinked) "S${sc.sceneNumber} ✓" else "+ S${sc.sceneNumber}",
                                                                color = if (isLinked) NeonEmerald else TextPrimary,
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                            )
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
            }
        }
    }

    if (showEditorDialog) {
        CharacterDnaEditorDialog(
            initialProfile = editingProfile,
            activeProjectId = activeProjectId,
            onDismiss = {
                showEditorDialog = false
                editingProfile = null
            },
            onSave = { saved ->
                onSaveProfile(saved)
                showEditorDialog = false
                editingProfile = null
            }
        )
    }

    profilePendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { profilePendingDelete = null },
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
                    text = "DELETE CHARACTER DNA",
                    color = AdyaElectricRed,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black
                )
            },
            text = {
                Text(
                    text = "Delete \"${target.name}\" from Cloud Firestore? Future generated scenes will no longer inherit this character's visual identity anchor.",
                    color = TextPrimary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProfile(target.resolvedId())
                        profilePendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdyaElectricRed),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("character_dna_confirm_delete_btn")
                ) {
                    Text("Delete", color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { profilePendingDelete = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            modifier = Modifier.testTag("character_dna_delete_dialog")
        )
    }
}

@Composable
private fun CharacterDnaAuthGateCard(onGoogleSignIn: () -> Unit) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("character_dna_auth_gate")
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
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
                text = stringResource(R.string.character_dna_auth_title),
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.character_dna_auth_subtitle),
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
                    .testTag("character_dna_google_signin_btn")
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

@Composable
private fun DnaMetricBadge(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = StudioSurfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.5.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                color = accent,
                fontSize = 16.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black
            )
            Text(
                text = label,
                color = TextMuted,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
