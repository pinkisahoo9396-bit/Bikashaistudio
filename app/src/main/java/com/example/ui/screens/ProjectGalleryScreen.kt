package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.models.ProjectTemplateCatalog
import com.example.data.models.ProjectTemplatePreset
import com.example.data.repository.ProjectGalleryItem
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.CinemaStudioViewModel.ProjectGalleryUiState
import com.example.ui.components.FeaturedContinueEditingCard
import com.example.ui.components.ProjectGalleryThumbnailCard
import com.example.ui.components.ResumeWorkflowBottomSheet
import com.example.ui.components.TemplateGalleryCompactStrip
import com.example.ui.components.TemplateInitializationSheet
import com.example.ui.theme.AdyaElectricRed
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonEmerald

private enum class GallerySortOption(val label: String) {
    RECENT("Recent"),
    PROGRESS("Progress"),
    TITLE("A–Z")
}

/**
 * Room-backed Project Gallery Screen.
 * Observes [CinemaStudioViewModel.projectGalleryUiState] via [collectAsStateWithLifecycle],
 * displays thumbnail previews for every local Room cinematic project, and lets users
 * select and resume their editing workflow directly in the editor or studio workspace.
 */
@Composable
fun ProjectGalleryScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.projectGalleryUiState.collectAsStateWithLifecycle()
    val activeProjectId by viewModel.currentProjectId.collectAsStateWithLifecycle()

    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    ProjectGalleryContent(
        uiState = uiState,
        activeProjectId = activeProjectId,
        onBack = { viewModel.navigateTo(AppScreen.DASHBOARD) },
        onResumeProject = { projectId, destination ->
            viewModel.resumeProjectWorkflow(projectId, destination)
        },
        onCreateProject = { title, genre, language, synopsis ->
            viewModel.createMovieProject(
                title = title,
                genre = genre,
                language = language,
                durationMinutes = 90,
                visualStyle = "Anamorphic 70mm Cinema",
                videoQuality = "4K UHD Master",
                synopsis = synopsis
            )
        },
        onDeleteProject = { projectId ->
            viewModel.deleteGalleryProject(projectId)
        },
        onOpenTemplateGallery = {
            viewModel.navigateTo(AppScreen.TEMPLATE_GALLERY)
        },
        onInitializeFromTemplate = { preset, customTitle, customLanguage, customSynopsis, destination ->
            viewModel.createProjectFromTemplate(
                preset = preset,
                customTitle = customTitle,
                customLanguage = customLanguage,
                customSynopsis = customSynopsis,
                launchDestination = destination
            )
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectGalleryContent(
    uiState: ProjectGalleryUiState,
    activeProjectId: String,
    onBack: () -> Unit,
    onResumeProject: (projectId: String, destination: AppScreen) -> Unit,
    onCreateProject: (title: String, genre: String, language: String, synopsis: String) -> Unit,
    onDeleteProject: (projectId: String) -> Unit,
    onOpenTemplateGallery: () -> Unit = {},
    onInitializeFromTemplate: (
        preset: ProjectTemplatePreset,
        customTitle: String,
        customLanguage: String,
        customSynopsis: String,
        destination: AppScreen
    ) -> Unit = { _, _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    var searchQuery by remember { mutableStateOf("") }
    var selectedGenre by remember { mutableStateOf("All") }
    var sortOption by remember { mutableStateOf(GallerySortOption.RECENT) }
    var selectedProjectForSheet by remember { mutableStateOf<ProjectGalleryItem?>(null) }
    var projectPendingDelete by remember { mutableStateOf<ProjectGalleryItem?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedTemplatePreset by remember { mutableStateOf<ProjectTemplatePreset?>(null) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("project_gallery_screen"),
        containerColor = colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.project_gallery_title),
                                color = colorScheme.onSurface,
                                fontWeight = FontWeight.Black,
                                fontSize = 17.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                color = NeonEmerald.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = stringResource(R.string.project_gallery_badge_room),
                                    color = NeonEmerald,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.project_gallery_subtitle),
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("project_gallery_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.project_gallery_back_desc),
                            tint = colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("project_gallery_topbar_new_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.project_gallery_new_project),
                            color = colorScheme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colorScheme.surface)
            )
        },
        floatingActionButton = {
            if (uiState is ProjectGalleryUiState.Ready && uiState.projects.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showCreateDialog = true },
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary,
                    modifier = Modifier.testTag("project_gallery_new_fab")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.project_gallery_new_project)
                    )
                }
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(colorScheme.background)
        ) {
            val columnCount = when {
                maxWidth >= 900.dp -> 3
                maxWidth >= 600.dp -> 2
                else -> 1
            }

            when (uiState) {
                is ProjectGalleryUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("project_gallery_loading"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = colorScheme.primary)
                            Text(
                                text = "Loading Room cinematic projects…",
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                is ProjectGalleryUiState.Ready -> {
                    val allProjects = uiState.projects
                    val genres = remember(allProjects) {
                        listOf("All") + allProjects.map { it.genre }.distinct().sorted()
                    }

                    val filteredProjects = remember(allProjects, searchQuery, selectedGenre, sortOption) {
                        val matching = allProjects.filter { item ->
                            val matchesGenre = selectedGenre == "All" || item.genre.equals(selectedGenre, ignoreCase = true)
                            val matchesQuery = searchQuery.isBlank() ||
                                item.title.contains(searchQuery, ignoreCase = true) ||
                                item.genre.contains(searchQuery, ignoreCase = true) ||
                                item.director.contains(searchQuery, ignoreCase = true) ||
                                item.synopsis.contains(searchQuery, ignoreCase = true) ||
                                item.activeColorGradePreset.contains(searchQuery, ignoreCase = true)
                            matchesGenre && matchesQuery
                        }
                        when (sortOption) {
                            GallerySortOption.RECENT -> matching.sortedByDescending { it.lastUpdatedEpochMs }
                            GallerySortOption.PROGRESS -> matching.sortedByDescending { it.completionPercent }
                            GallerySortOption.TITLE -> matching.sortedBy { it.title.lowercase() }
                        }
                    }

                    val featuredProject = remember(allProjects, activeProjectId) {
                        allProjects.firstOrNull { it.projectId == activeProjectId } ?: allProjects.firstOrNull()
                    }
                    val showFeatured = featuredProject != null && searchQuery.isBlank() && selectedGenre == "All"

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columnCount),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("project_gallery_grid"),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Compact Studio Archive KPI Strip
                        item(key = "archive_kpi", span = { GridItemSpan(maxLineSpan) }) {
                            GalleryKpiBar(
                                totalProjects = allProjects.size,
                                scriptedCount = allProjects.count { it.hasScript },
                                totalFrames = allProjects.sumOf { it.generatedAssetsCount }
                            )
                        }

                        // Pre-Defined Cinematic Project Templates Quick-Start Strip
                        item(key = "template_gallery_strip", span = { GridItemSpan(maxLineSpan) }) {
                            TemplateGalleryCompactStrip(
                                presets = ProjectTemplateCatalog.presets,
                                onSelectPreset = { preset -> selectedTemplatePreset = preset },
                                onBrowseAllTemplates = onOpenTemplateGallery
                            )
                        }

                        if (allProjects.isEmpty()) {
                            item(key = "empty_gallery", span = { GridItemSpan(maxLineSpan) }) {
                                ProjectGalleryEmptyState(onCreateProject = { showCreateDialog = true })
                            }
                        } else {
                            // Featured "Continue Editing" Hero Slate
                            if (showFeatured && featuredProject != null) {
                                item(key = "featured_slate", span = { GridItemSpan(maxLineSpan) }) {
                                    FeaturedContinueEditingCard(
                                        project = featuredProject,
                                        isActive = featuredProject.projectId == activeProjectId,
                                        onResumeEditing = {
                                            onResumeProject(featuredProject.projectId, AppScreen.EDITOR)
                                        },
                                        onResumeWorkspace = { destination ->
                                            onResumeProject(featuredProject.projectId, destination)
                                        },
                                        onChooseWorkspace = {
                                            selectedProjectForSheet = featuredProject
                                        }
                                    )
                                }
                            }

                            // Search, Genre Filter & Sort Bar
                            item(key = "gallery_controls", span = { GridItemSpan(maxLineSpan) }) {
                                GalleryControlsSection(
                                    searchQuery = searchQuery,
                                    onSearchQueryChange = { searchQuery = it },
                                    genres = genres,
                                    selectedGenre = selectedGenre,
                                    onSelectGenre = { selectedGenre = it },
                                    sortOption = sortOption,
                                    onSelectSort = { sortOption = it },
                                    resultCount = filteredProjects.size
                                )
                            }

                            if (filteredProjects.isEmpty()) {
                                item(key = "no_matches", span = { GridItemSpan(maxLineSpan) }) {
                                    Surface(
                                        color = colorScheme.surface,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, colorScheme.outline),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("project_gallery_no_matches")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.project_gallery_no_matches_title),
                                                color = colorScheme.onSurface,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = stringResource(R.string.project_gallery_no_matches_tip),
                                                color = colorScheme.onSurfaceVariant,
                                                fontSize = 12.sp
                                            )
                                            TextButton(
                                                onClick = {
                                                    searchQuery = ""
                                                    selectedGenre = "All"
                                                },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("project_gallery_reset_filters_btn")
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.project_gallery_reset_filters),
                                                    color = colorScheme.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                items(
                                    items = filteredProjects,
                                    key = { it.projectId }
                                ) { project ->
                                    ProjectGalleryThumbnailCard(
                                        project = project,
                                        isActive = project.projectId == activeProjectId,
                                        onSelectProject = { selectedProjectForSheet = project },
                                        onResumeEditing = {
                                            onResumeProject(project.projectId, AppScreen.EDITOR)
                                        },
                                        onDeleteProject = { projectPendingDelete = project }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Resume Editing Workflow Modal Sheet
    selectedProjectForSheet?.let { selected ->
        ResumeWorkflowBottomSheet(
            project = selected,
            onDismiss = { selectedProjectForSheet = null },
            onResumeInWorkspace = { destination ->
                selectedProjectForSheet = null
                onResumeProject(selected.projectId, destination)
            }
        )
    }

    // Template Preset Initialization Modal Sheet
    selectedTemplatePreset?.let { preset ->
        TemplateInitializationSheet(
            preset = preset,
            onDismiss = { selectedTemplatePreset = null },
            onConfirmInitialize = { customTitle, customLanguage, customSynopsis, destination ->
                selectedTemplatePreset = null
                onInitializeFromTemplate(preset, customTitle, customLanguage, customSynopsis, destination)
            }
        )
    }

    // Create New Project Dialog
    if (showCreateDialog) {
        CreateGalleryProjectDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { title, genre, language, synopsis ->
                onCreateProject(title, genre, language, synopsis)
                showCreateDialog = false
            }
        )
    }

    // Delete Confirmation Dialog
    projectPendingDelete?.let { proj ->
        AlertDialog(
            onDismissRequest = { projectPendingDelete = null },
            containerColor = colorScheme.surface,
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
                    text = stringResource(R.string.project_gallery_delete_title),
                    color = AdyaElectricRed,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black
                )
            },
            text = {
                Text(
                    text = "Permanently remove \"${proj.title}\" and its saved Room production data (script, sensor motion, and color grades)?",
                    color = colorScheme.onSurface,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProject(proj.projectId)
                        projectPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdyaElectricRed),
                    modifier = Modifier.testTag("project_gallery_confirm_delete_btn")
                ) {
                    Text("Delete", color = colorScheme.onError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { projectPendingDelete = null }) {
                    Text("Cancel", color = colorScheme.onSurfaceVariant)
                }
            },
            modifier = Modifier.testTag("project_gallery_delete_dialog")
        )
    }
}

@Composable
private fun GalleryKpiBar(
    totalProjects: Int,
    scriptedCount: Int,
    totalFrames: Int
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("project_gallery_kpi_bar"),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        GalleryKpiCard(
            label = "PROJECTS",
            value = totalProjects.toString(),
            accent = colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
        GalleryKpiCard(
            label = "SCRIPTS",
            value = scriptedCount.toString(),
            accent = CyberCyan,
            modifier = Modifier.weight(1f)
        )
        GalleryKpiCard(
            label = "PREVIEW FRAMES",
            value = totalFrames.toString(),
            accent = NeonEmerald,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun GalleryKpiCard(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                color = colorScheme.onSurfaceVariant,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            )
            Text(
                text = value,
                color = accent,
                fontSize = 18.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
private fun GalleryControlsSection(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    genres: List<String>,
    selectedGenre: String,
    onSelectGenre: (String) -> Unit,
    sortOption: GallerySortOption,
    onSelectSort: (GallerySortOption) -> Unit,
    resultCount: Int
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ROOM PROJECT ARCHIVE ($resultCount)",
                color = colorScheme.onSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.8.sp
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GallerySortOption.entries.forEach { option ->
                    val selected = option == sortOption
                    Surface(
                        color = if (selected) colorScheme.primary.copy(alpha = 0.18f) else colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(
                            1.dp,
                            if (selected) colorScheme.primary else colorScheme.outline
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onSelectSort(option) }
                            .testTag("project_gallery_sort_${option.name.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = option.label,
                                color = if (selected) colorScheme.primary else colorScheme.onSurfaceVariant,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                Text(
                    text = stringResource(R.string.project_gallery_search_placeholder),
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear search",
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colorScheme.primary,
                unfocusedBorderColor = colorScheme.outline,
                focusedTextColor = colorScheme.onSurface,
                unfocusedTextColor = colorScheme.onSurface,
                cursorColor = colorScheme.primary
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("project_gallery_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            genres.forEach { genre ->
                val selected = genre == selectedGenre
                Surface(
                    color = if (selected) colorScheme.primary else colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        if (selected) colorScheme.primary else colorScheme.outline
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectGenre(genre) }
                        .testTag("project_gallery_genre_${genre.lowercase().replace(" ", "_")}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = genre,
                            color = if (selected) colorScheme.onPrimary else colorScheme.onSurface,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectGalleryEmptyState(onCreateProject: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("project_gallery_empty_state")
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(colorScheme.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoLibrary,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = stringResource(R.string.project_gallery_empty_title),
                color = colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = stringResource(R.string.project_gallery_empty_tip),
                color = colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onCreateProject,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("project_gallery_empty_create_btn")
            ) {
                Icon(Icons.Default.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.project_gallery_new_project),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
private fun CreateGalleryProjectDialog(
    onDismiss: () -> Unit,
    onCreate: (title: String, genre: String, language: String, synopsis: String) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var title by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("Sci-Fi Noir") }
    var language by remember { mutableStateOf("English") }
    var synopsis by remember { mutableStateOf("") }
    val presetGenres = listOf("Sci-Fi Noir", "Action Thriller", "Historical Drama", "Cyberpunk", "Horror")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colorScheme.surface,
        title = {
            Text(
                text = "NEW ROOM CINEMATIC PROJECT",
                color = colorScheme.primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Film Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_gallery_project_title_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presetGenres.forEach { g ->
                        val selected = genre == g
                        Surface(
                            color = if (selected) colorScheme.primary else colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { genre = g }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = g,
                                    color = if (selected) colorScheme.onPrimary else colorScheme.onSurface,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = language,
                    onValueChange = { language = it },
                    label = { Text("Language") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = synopsis,
                    onValueChange = { synopsis = it },
                    label = { Text("Synopsis / Premise") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_gallery_project_synopsis_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onCreate(title.trim(), genre, language.ifBlank { "English" }, synopsis.trim())
                    }
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("create_gallery_project_confirm_btn")
            ) {
                Text("Create Project", fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colorScheme.onSurfaceVariant)
            }
        },
        modifier = Modifier.testTag("create_gallery_project_dialog")
    )
}
