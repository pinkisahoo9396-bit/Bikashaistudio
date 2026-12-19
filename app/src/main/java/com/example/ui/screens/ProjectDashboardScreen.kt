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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewTimeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import com.example.data.firestore.FirestoreMovieProject
import com.example.data.firestore.PROJECT_GENRE_OPTIONS
import com.example.data.firestore.PROJECT_QUALITY_OPTIONS
import com.example.data.firestore.PROJECT_STATUS_OPTIONS
import com.example.data.firestore.PROJECT_VISUAL_STYLE_OPTIONS
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.CinemaStudioViewModel.ProjectDashboardUiState
import com.example.ui.theme.AdyaElectricRed
import com.example.ui.theme.AdyaNeonOrange
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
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

/**
 * Project Dashboard Screen backed by Cloud Firestore (`/users/{userId}/projects`).
 *
 * Displays recent cinematic projects ordered by last modification time, with full options
 * to create a new production, continue editing an existing project in the Film Editor / Timeline /
 * Story / Screenplay studios, update metadata, or delete a project.
 */
@Composable
fun ProjectDashboardScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.projectDashboardUiState.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val activeProjectId by viewModel.currentProjectId.collectAsState()
    val isSaving by viewModel.isSavingProject.collectAsState()
    val statusMessage by viewModel.projectDashboardStatusMessage.collectAsState()
    val errorMessage by viewModel.projectDashboardErrorMessage.collectAsState()
    val authStatusMessage by viewModel.googleSignInStatusMessage.collectAsState()
    val authErrorMessage by viewModel.googleSignInError.collectAsState()

    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    ProjectDashboardContent(
        uiState = uiState,
        isSignedIn = currentUser != null,
        userDisplayLabel = currentUser?.email ?: currentUser?.displayName,
        activeProjectId = activeProjectId,
        isSaving = isSaving,
        statusMessage = statusMessage ?: authStatusMessage,
        errorMessage = errorMessage ?: authErrorMessage,
        onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
        onGoogleSignIn = {
            context.findActivity()?.let { activity ->
                viewModel.signInWithGoogle(activity)
            }
        },
        onSaveProject = { draft, openAfterSave ->
            viewModel.saveCloudProject(
                project = draft,
                activateAndNavigateTo = if (openAfterSave) AppScreen.EDITOR else null
            )
        },
        onContinueEditing = { project, targetScreen ->
            viewModel.continueEditingProject(project, targetScreen)
        },
        onDeleteProject = { projectId ->
            viewModel.deleteCloudProject(projectId)
        },
        onSeedStarterProjects = {
            viewModel.seedStarterCloudProjects()
        },
        onDismissFeedback = {
            viewModel.clearProjectDashboardFeedback()
            viewModel.clearGoogleAuthFeedback()
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDashboardContent(
    uiState: ProjectDashboardUiState,
    isSignedIn: Boolean,
    userDisplayLabel: String?,
    activeProjectId: String,
    isSaving: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    onBack: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onSaveProject: (FirestoreMovieProject, Boolean) -> Unit,
    onContinueEditing: (FirestoreMovieProject, AppScreen) -> Unit,
    onDeleteProject: (String) -> Unit,
    onSeedStarterProjects: () -> Unit,
    onDismissFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedStatusFilter by remember { mutableStateOf("All") }
    var showEditorDialog by remember { mutableStateOf(false) }
    var editingProject by remember { mutableStateOf<FirestoreMovieProject?>(null) }
    var projectPendingDelete by remember { mutableStateOf<FirestoreMovieProject?>(null) }

    val statusFilters = remember {
        listOf("All") + PROJECT_STATUS_OPTIONS
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("project_dashboard_screen"),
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
                                text = stringResource(R.string.project_dashboard_title),
                                color = TextPrimary,
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                color = if (isSignedIn) NeonEmerald.copy(alpha = 0.16f) else CinemaGold.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSignedIn) NeonEmerald.copy(alpha = 0.5f) else CinemaGold.copy(alpha = 0.5f)
                                )
                            ) {
                                Text(
                                    text = if (isSignedIn) "FIRESTORE LIVE" else "AUTH REQUIRED",
                                    color = if (isSignedIn) NeonEmerald else CinemaGold,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = userDisplayLabel?.let { "Studio Library • $it" }
                                ?: stringResource(R.string.project_dashboard_subtitle),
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
                        modifier = Modifier.testTag("project_dashboard_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Studio Dashboard",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    if (isSignedIn) {
                        TextButton(
                            onClick = {
                                editingProject = null
                                showEditorDialog = true
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("project_dashboard_topbar_new_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = CinemaGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "New",
                                color = CinemaGold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBlack)
            )
        },
        floatingActionButton = {
            val showFab = isSignedIn && uiState is ProjectDashboardUiState.Ready && uiState.projects.isNotEmpty()
            if (showFab) {
                FloatingActionButton(
                    onClick = {
                        editingProject = null
                        showEditorDialog = true
                    },
                    containerColor = CinemaGold,
                    contentColor = StudioBackground,
                    modifier = Modifier.testTag("project_dashboard_new_fab")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.project_dashboard_new_project)
                    )
                }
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
                    .testTag("project_dashboard_list"),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 92.dp),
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
                                .testTag("project_dashboard_feedback_banner")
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

                when (uiState) {
                    is ProjectDashboardUiState.Unauthenticated -> {
                        item(key = "auth_gate") {
                            ProjectDashboardAuthGateCard(onGoogleSignIn = onGoogleSignIn)
                        }
                    }

                    is ProjectDashboardUiState.Loading -> {
                        item(key = "loading_state") {
                            Surface(
                                color = ObsidianBlack,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, CharcoalBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("project_dashboard_loading")
                            ) {
                                Row(
                                    modifier = Modifier.padding(22.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = CinemaGold,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Fetching Recent Cinematic Projects...",
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Synchronizing with your Cloud Firestore production slate.",
                                            color = TextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    is ProjectDashboardUiState.Error -> {
                        item(key = "error_state") {
                            Surface(
                                color = AdyaElectricRed.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, AdyaElectricRed),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("project_dashboard_error")
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Unable to Load Cloud Projects",
                                        color = AdyaElectricRed,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = uiState.message,
                                        color = TextPrimary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    is ProjectDashboardUiState.Ready -> {
                        val allProjects = uiState.projects
                        val activeTitle = allProjects.firstOrNull {
                            it.resolvedId() == activeProjectId
                        }?.title ?: allProjects.firstOrNull()?.title ?: "None Selected"
                        val avgCompletion = if (allProjects.isEmpty()) 0 else {
                            allProjects.map { it.completionPercent.toInt() }.average().roundToInt()
                        }
                        val totalScenes = allProjects.sumOf { it.scenesCount.toInt() }

                        // Executive Studio Metrics Header
                        item(key = "summary_header") {
                            ProjectDashboardSummaryBanner(
                                projectCount = allProjects.size,
                                activeProjectTitle = activeTitle,
                                avgCompletion = avgCompletion,
                                totalScenes = totalScenes,
                                onCreateNewClick = {
                                    editingProject = null
                                    showEditorDialog = true
                                }
                            )
                        }

                        // Search & Filter Controls
                        item(key = "search_and_filter") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = {
                                        Text(
                                            text = "Search recent projects by title, genre, or synopsis...",
                                            color = TextMuted,
                                            fontSize = 12.sp
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = null,
                                            tint = CinemaGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(
                                                    imageVector = Icons.Default.Clear,
                                                    contentDescription = "Clear search",
                                                    tint = TextSecondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = CinemaGold,
                                        unfocusedBorderColor = CharcoalBorder,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary,
                                        cursorColor = CinemaGold
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("project_dashboard_search_input")
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    statusFilters.forEach { filter ->
                                        val selected = selectedStatusFilter == filter
                                        Surface(
                                            color = if (selected) CinemaGold else StudioSurfaceVariant,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) CinemaGold else CharcoalBorder
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 40.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { selectedStatusFilter = filter }
                                                .testTag("status_filter_${filter.lowercase().replace(" ", "_")}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            ) {
                                                Text(
                                                    text = filter,
                                                    color = if (selected) StudioBackground else TextSecondary,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        val filteredProjects = allProjects.filter { proj ->
                            val matchesStatus = selectedStatusFilter == "All" ||
                                proj.status.contains(selectedStatusFilter, ignoreCase = true)
                            val matchesQuery = searchQuery.isBlank() ||
                                proj.title.contains(searchQuery, ignoreCase = true) ||
                                proj.genre.contains(searchQuery, ignoreCase = true) ||
                                proj.synopsis.contains(searchQuery, ignoreCase = true) ||
                                proj.director.contains(searchQuery, ignoreCase = true)
                            matchesStatus && matchesQuery
                        }

                        if (allProjects.isEmpty()) {
                            item(key = "empty_projects") {
                                ProjectDashboardEmptyStateCard(
                                    isSaving = isSaving,
                                    onCreateNew = {
                                        editingProject = null
                                        showEditorDialog = true
                                    },
                                    onSeedStarterProjects = onSeedStarterProjects
                                )
                            }
                        } else if (filteredProjects.isEmpty()) {
                            item(key = "no_filter_matches") {
                                Surface(
                                    color = StudioSurface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, CharcoalBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("project_dashboard_no_matches")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "No Matching Projects",
                                            color = TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Try clearing your search query or switching the stage filter.",
                                            color = TextSecondary,
                                            fontSize = 12.sp
                                        )
                                        TextButton(onClick = {
                                            searchQuery = ""
                                            selectedStatusFilter = "All"
                                        }) {
                                            Text("Reset Filters", color = CinemaGold, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        } else {
                            items(
                                items = filteredProjects,
                                key = { it.resolvedId().ifBlank { it.title } }
                            ) { project ->
                                val pid = project.resolvedId()
                                RecentCinematicProjectCard(
                                    project = project,
                                    isActive = pid == activeProjectId,
                                    onContinueEditing = { onContinueEditing(project, AppScreen.EDITOR) },
                                    onOpenWorkspace = { target -> onContinueEditing(project, target) },
                                    onEditMetadata = {
                                        editingProject = project
                                        showEditorDialog = true
                                    },
                                    onDelete = { projectPendingDelete = project }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Create / Edit Project Modal Dialog
    if (showEditorDialog) {
        ProjectEditorDialog(
            initialProject = editingProject,
            isSaving = isSaving,
            onDismiss = { showEditorDialog = false },
            onSave = { draft, openEditor ->
                onSaveProject(draft, openEditor)
                showEditorDialog = false
            }
        )
    }

    // Delete Confirmation Dialog
    projectPendingDelete?.let { proj ->
        AlertDialog(
            onDismissRequest = { projectPendingDelete = null },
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
                    text = "DELETE CLOUD PROJECT",
                    color = AdyaElectricRed,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black
                )
            },
            text = {
                Text(
                    text = "Remove \"${proj.title}\" from your Cloud Firestore production slate? This action cannot be undone.",
                    color = TextPrimary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProject(proj.resolvedId())
                        projectPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdyaElectricRed),
                    modifier = Modifier.testTag("confirm_delete_project_dialog_btn")
                ) {
                    Text("Delete", color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { projectPendingDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            modifier = Modifier.testTag("project_delete_confirm_dialog")
        )
    }
}

@Composable
private fun ProjectDashboardAuthGateCard(onGoogleSignIn: () -> Unit) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("project_dashboard_auth_gate")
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
                text = stringResource(R.string.project_dashboard_auth_title),
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.project_dashboard_auth_subtitle),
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
                    .testTag("project_dashboard_google_signin_btn")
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
private fun ProjectDashboardSummaryBanner(
    projectCount: Int,
    activeProjectTitle: String,
    avgCompletion: Int,
    totalScenes: Int,
    onCreateNewClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianCore),
        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("project_dashboard_summary_banner")
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF141824),
                            Color(0xFF1E1712)
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "RECENT CINEMATIC SLATE",
                        color = CinemaGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = "Active: $activeProjectTitle",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onCreateNewClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CinemaGold,
                        contentColor = StudioBackground
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("project_dashboard_new_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "New Project",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DashboardKpiPill("PROJECTS", projectCount.toString(), CinemaGold, Modifier.weight(1f))
                Spacer(modifier = Modifier.width(8.dp))
                DashboardKpiPill("AVG PROGRESS", "$avgCompletion%", NeonEmerald, Modifier.weight(1f))
                Spacer(modifier = Modifier.width(8.dp))
                DashboardKpiPill("SCENES", totalScenes.toString(), CyberCyan, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DashboardKpiPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = StudioSurface.copy(alpha = 0.85f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.5.dp, CharcoalBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                color = TextMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = value,
                color = accent,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
private fun ProjectDashboardEmptyStateCard(
    isSaving: Boolean,
    onCreateNew: () -> Unit,
    onSeedStarterProjects: () -> Unit
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CharcoalBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("project_dashboard_empty_card")
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.FolderSpecial,
                contentDescription = null,
                tint = CinemaGold,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = "No Cinematic Projects in Firestore Yet",
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Start a brand-new AI movie production or populate your cloud slate with studio starter projects.",
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onCreateNew,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CinemaGold,
                    contentColor = StudioBackground
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("empty_state_create_project_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("CREATE NEW PROJECT", fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
            OutlinedButton(
                onClick = onSeedStarterProjects,
                enabled = !isSaving,
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("empty_state_seed_starters_btn")
            ) {
                Text(
                    text = stringResource(R.string.project_dashboard_seed_starters),
                    color = CyberCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecentCinematicProjectCard(
    project: FirestoreMovieProject,
    isActive: Boolean,
    onContinueEditing: () -> Unit,
    onOpenWorkspace: (AppScreen) -> Unit,
    onEditMetadata: () -> Unit,
    onDelete: () -> Unit
) {
    val pid = project.resolvedId()
    val progressFraction = (project.completionPercent.toFloat() / 100f).coerceIn(0f, 1f)
    val lastEditedText = remember(project.updatedAt) { project.formattedLastEdited() }

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(if (isActive) 1.5.dp else 1.dp, if (isActive) CinemaGold else StudioCardBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("project_dashboard_card_$pid")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MovieCreation,
                            contentDescription = null,
                            tint = if (isActive) CinemaGold else CyberCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = project.title,
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isActive) {
                            Surface(
                                color = CinemaGold,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "ACTIVE",
                                    color = StudioBackground,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${project.genre} • ${project.durationMinutes} mins • ${project.scenesCount} scenes • Updated $lastEditedText",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onEditMetadata,
                        modifier = Modifier.testTag("project_edit_btn_$pid")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit project details",
                            tint = CyberCyan
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("project_delete_btn_$pid")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete project",
                            tint = AdyaElectricRed
                        )
                    }
                }
            }

            if (project.synopsis.isNotBlank()) {
                Text(
                    text = project.synopsis,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ProjectMetaChip(project.status, NeonEmerald)
                ProjectMetaChip(project.videoQuality, CinemaGold)
                ProjectMetaChip(project.visualStyle, CyberCyan)
                ProjectMetaChip(project.language, AdyaNeonOrange)
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "PRODUCTION PROGRESS",
                        color = TextMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${project.completionPercent}%",
                        color = NeonEmerald,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                LinearProgressIndicator(
                    progress = { progressFraction },
                    color = NeonEmerald,
                    trackColor = StudioSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }

            HorizontalDivider(color = CharcoalBorder)

            // Primary Continue Editing & Studio Workspace Shortcuts
            Button(
                onClick = onContinueEditing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CinemaGold,
                    contentColor = StudioBackground
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("project_continue_btn_$pid")
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.project_dashboard_continue_editing).uppercase(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WorkspaceQuickButton(
                    label = "Timeline",
                    icon = Icons.Default.ViewTimeline,
                    accent = CyberCyan,
                    onClick = { onOpenWorkspace(AppScreen.TIMELINE_EDITOR) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("project_open_timeline_btn_$pid")
                )
                WorkspaceQuickButton(
                    label = "Story AI",
                    icon = Icons.Default.AutoStories,
                    accent = CinemaGold,
                    onClick = { onOpenWorkspace(AppScreen.STORY_GENERATOR) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("project_open_story_btn_$pid")
                )
                WorkspaceQuickButton(
                    label = "Script",
                    icon = Icons.Default.Description,
                    accent = NeonEmerald,
                    onClick = { onOpenWorkspace(AppScreen.SCREENPLAY_EDITOR) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("project_open_script_btn_$pid")
                )
                WorkspaceQuickButton(
                    label = "Director",
                    icon = Icons.Default.AutoAwesome,
                    accent = AdyaNeonOrange,
                    onClick = { onOpenWorkspace(AppScreen.COMMAND_CENTER) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("project_open_command_btn_$pid")
                )
            }
        }
    }
}

@Composable
private fun ProjectMetaChip(label: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun WorkspaceQuickButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, CharcoalBorder),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                color = TextPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProjectEditorDialog(
    initialProject: FirestoreMovieProject?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (FirestoreMovieProject, Boolean) -> Unit
) {
    val isEditing = initialProject != null
    var title by remember { mutableStateOf(initialProject?.title ?: "") }
    var genre by remember { mutableStateOf(initialProject?.genre ?: PROJECT_GENRE_OPTIONS.first()) }
    var visualStyle by remember { mutableStateOf(initialProject?.visualStyle ?: PROJECT_VISUAL_STYLE_OPTIONS.first()) }
    var videoQuality by remember { mutableStateOf(initialProject?.videoQuality ?: PROJECT_QUALITY_OPTIONS.first()) }
    var status by remember { mutableStateOf(initialProject?.status ?: PROJECT_STATUS_OPTIONS.first()) }
    var language by remember { mutableStateOf(initialProject?.language ?: "Hindi + English") }
    var durationMinutes by remember { mutableIntStateOf((initialProject?.durationMinutes ?: 120L).toInt().coerceIn(5, 300)) }
    var scenesCount by remember { mutableIntStateOf((initialProject?.scenesCount ?: 18L).toInt().coerceIn(1, 200)) }
    var completionPercent by remember { mutableIntStateOf((initialProject?.completionPercent ?: 10L).toInt().coerceIn(0, 100)) }
    var synopsis by remember { mutableStateOf(initialProject?.synopsis ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MovieFilter,
                    contentDescription = null,
                    tint = CinemaGold,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (isEditing) "EDIT PROJECT METADATA" else "CREATE NEW CINEMATIC PROJECT",
                    color = CinemaGold,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 340.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(200) },
                    label = { Text("Film Title *", color = TextSecondary, fontSize = 11.sp) },
                    placeholder = { Text("e.g., ECLIPSE OF KASHI", color = TextMuted, fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CinemaGold,
                        unfocusedBorderColor = CharcoalBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("project_editor_title_input")
                )

                Text("GENRE", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PROJECT_GENRE_OPTIONS.forEach { option ->
                        val selected = genre == option
                        Surface(
                            color = if (selected) CinemaGold.copy(alpha = 0.2f) else StudioSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) CinemaGold else CharcoalBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { genre = option }
                        ) {
                            Text(
                                text = option,
                                color = if (selected) CinemaGold else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Text("PRODUCTION STAGE", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PROJECT_STATUS_OPTIONS.forEach { stage ->
                        val selected = status == stage
                        Surface(
                            color = if (selected) NeonEmerald.copy(alpha = 0.2f) else StudioSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) NeonEmerald else CharcoalBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { status = stage }
                        ) {
                            Text(
                                text = stage,
                                color = if (selected) NeonEmerald else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Text("QUALITY & VISUAL STYLE", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PROJECT_QUALITY_OPTIONS.forEach { q ->
                        val selected = videoQuality == q
                        Surface(
                            color = if (selected) CyberCyan.copy(alpha = 0.18f) else StudioSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) CyberCyan else CharcoalBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { videoQuality = q }
                        ) {
                            Text(
                                text = q,
                                color = if (selected) CyberCyan else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = language,
                    onValueChange = { language = it.take(100) },
                    label = { Text("Language", color = TextSecondary, fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CinemaGold,
                        unfocusedBorderColor = CharcoalBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Column {
                    Text(
                        text = "Runtime: $durationMinutes mins • Scenes: $scenesCount • Progress: $completionPercent%",
                        color = CinemaGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Slider(
                        value = completionPercent.toFloat(),
                        onValueChange = { completionPercent = it.roundToInt().coerceIn(0, 100) },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = CinemaGold,
                            activeTrackColor = CinemaGold,
                            inactiveTrackColor = CharcoalElevated
                        )
                    )
                }

                OutlinedTextField(
                    value = synopsis,
                    onValueChange = { synopsis = it.take(5000) },
                    label = { Text("Logline / Synopsis", color = TextSecondary, fontSize = 11.sp) },
                    placeholder = { Text("Describe the central conflict and visual atmosphere...", color = TextMuted, fontSize = 11.sp) },
                    minLines = 2,
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CinemaGold,
                        unfocusedBorderColor = CharcoalBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("project_editor_synopsis_input")
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = {
                        val draft = (initialProject ?: FirestoreMovieProject()).copy(
                            title = title.trim().ifBlank { "Untitled Cinematic Project" },
                            genre = genre,
                            visualStyle = visualStyle,
                            videoQuality = videoQuality,
                            status = status,
                            language = language.trim().ifBlank { "Hindi + English" },
                            durationMinutes = durationMinutes.toLong(),
                            scenesCount = scenesCount.toLong(),
                            completionPercent = completionPercent.toLong(),
                            synopsis = synopsis.trim()
                        )
                        onSave(draft, false)
                    },
                    enabled = !isSaving && title.isNotBlank(),
                    border = BorderStroke(1.dp, CyberCyan),
                    modifier = Modifier.testTag("project_editor_save_only_btn")
                ) {
                    Text("Save", color = CyberCyan, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        val draft = (initialProject ?: FirestoreMovieProject()).copy(
                            title = title.trim().ifBlank { "Untitled Cinematic Project" },
                            genre = genre,
                            visualStyle = visualStyle,
                            videoQuality = videoQuality,
                            status = status,
                            language = language.trim().ifBlank { "Hindi + English" },
                            durationMinutes = durationMinutes.toLong(),
                            scenesCount = scenesCount.toLong(),
                            completionPercent = completionPercent.toLong(),
                            synopsis = synopsis.trim()
                        )
                        onSave(draft, true)
                    },
                    enabled = !isSaving && title.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CinemaGold,
                        contentColor = StudioBackground
                    ),
                    modifier = Modifier.testTag("project_editor_save_and_open_btn")
                ) {
                    Text(
                        text = if (isEditing) "Update & Open" else "Create & Edit",
                        fontWeight = FontWeight.Black
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
        modifier = Modifier.testTag("project_editor_dialog")
    )
}
