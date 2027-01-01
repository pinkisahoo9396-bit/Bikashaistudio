package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.MovieProject
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*

/**
 * 6. PROJECT MANAGEMENT & VAULT SCREEN
 *
 * Provides complete lifecycle project management:
 * - Create project
 * - Edit project details
 * - Save draft
 * - Load / Activate project across studio engines
 * - Delete project with confirmation dialog
 * - Export screenplay as text (.txt sharing / clipboard)
 */
@Composable
fun MyProjectsScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val projects by viewModel.movieProjects.collectAsState()
    val activeProjectId by viewModel.currentProjectId.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedGenreFilter by remember { mutableStateOf("All Genres") }

    // Dialog States
    var showCreateDialog by remember { mutableStateOf(false) }
    var projectToEdit by remember { mutableStateOf<MovieProject?>(null) }
    var projectToDelete by remember { mutableStateOf<MovieProject?>(null) }
    var exportedScreenplayText by remember { mutableStateOf<String?>(null) }

    // Creation Fields
    var newTitle by remember { mutableStateOf("") }
    var newGenre by remember { mutableStateOf("Science Fiction") }
    var newLanguage by remember { mutableStateOf("Hindi") }
    var newSynopsis by remember { mutableStateOf("") }

    val genres = remember(projects) {
        listOf("All Genres") + projects.map { it.genre }.distinct()
    }

    val filteredProjects = remember(projects, searchQuery, selectedGenreFilter) {
        projects.filter { proj ->
            val matchesGenre = selectedGenreFilter == "All Genres" || proj.genre == selectedGenreFilter
            val matchesQuery = searchQuery.isBlank() ||
                    proj.title.contains(searchQuery, ignoreCase = true) ||
                    proj.synopsis.contains(searchQuery, ignoreCase = true)
            matchesGenre && matchesQuery
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .testTag("my_projects_screen")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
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
                            Column {
                                Surface(
                                    color = CinemaGold.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "STUDIO LIBRARY & ARCHIVES",
                                        color = CinemaGold,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "MY FILM PROJECTS VAULT",
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }

                            Button(
                                onClick = { showCreateDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("create_new_project_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New Movie", color = StudioBackground, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Search Field
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search projects by title or synopsis...", fontSize = 10.sp) },
                            singleLine = true,
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, color = TextPrimary),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CinemaGold,
                                unfocusedBorderColor = StudioCardBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )

                        // Genre Filters
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            genres.forEach { genre ->
                                val isSelected = genre == selectedGenreFilter
                                Surface(
                                    color = if (isSelected) CinemaGold else StudioSurfaceVariant,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { selectedGenreFilter = genre }
                                ) {
                                    Text(
                                        text = genre,
                                        color = if (isSelected) StudioBackground else TextPrimary,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Create Project Inline Card
            if (showCreateDialog) {
                item {
                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "INITIALIZE NEW CINEMATIC PROJECT",
                                    color = CinemaGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                IconButton(
                                    onClick = { showCreateDialog = false },
                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary, modifier = Modifier.size(16.dp))
                                }
                            }

                            OutlinedTextField(
                                value = newTitle,
                                onValueChange = { newTitle = it },
                                label = { Text("Movie Title", fontSize = 10.sp) },
                                modifier = Modifier.fillMaxWidth().testTag("new_project_title_input"),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CinemaGold,
                                    unfocusedBorderColor = StudioCardBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )

                            OutlinedTextField(
                                value = newSynopsis,
                                onValueChange = { newSynopsis = it },
                                label = { Text("Synopsis / Story Premise", fontSize = 10.sp) },
                                modifier = Modifier.fillMaxWidth().testTag("new_project_synopsis_input"),
                                minLines = 2,
                                maxLines = 4,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CinemaGold,
                                    unfocusedBorderColor = StudioCardBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { showCreateDialog = false }) {
                                    Text("Cancel", color = TextSecondary, fontSize = 11.sp)
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Button(
                                    onClick = {
                                        if (newTitle.isNotBlank()) {
                                            viewModel.createMovieProject(
                                                title = newTitle,
                                                genre = newGenre,
                                                language = newLanguage,
                                                durationMinutes = 120,
                                                visualStyle = "Hollywood Nolan IMAX 70mm",
                                                videoQuality = "4K UHD Master",
                                                synopsis = newSynopsis
                                            )
                                            showCreateDialog = false
                                            newTitle = ""
                                            newSynopsis = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("confirm_create_project_btn")
                                ) {
                                    Text("Create Project", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Projects List
            items(filteredProjects, key = { it.id }) { project ->
                ProjectVaultCard(
                    project = project,
                    isActive = project.id == activeProjectId,
                    onLoadProject = {
                        viewModel.setProject(project.id)
                    },
                    onEditProject = {
                        projectToEdit = project
                    },
                    onDeleteProject = {
                        projectToDelete = project
                    },
                    onExportScript = {
                        viewModel.exportScreenplayText(project.id) { script ->
                            exportedScreenplayText = script
                        }
                    },
                    onOpenStory = {
                        viewModel.setProject(project.id)
                        viewModel.navigateTo(AppScreen.STORY_GENERATOR)
                    },
                    onOpenScreenplay = {
                        viewModel.setProject(project.id)
                        viewModel.navigateTo(AppScreen.SCREENPLAY_EDITOR)
                    },
                    onOpenCommandCenter = {
                        viewModel.setProject(project.id)
                        viewModel.navigateTo(AppScreen.COMMAND_CENTER)
                    }
                )
            }
        }

        // Edit Project Dialog
        projectToEdit?.let { proj ->
            var editTitle by remember { mutableStateOf(proj.title) }
            var editSynopsis by remember { mutableStateOf(proj.synopsis) }
            var editGenre by remember { mutableStateOf(proj.genre) }
            var editLanguage by remember { mutableStateOf(proj.language) }
            var editDuration by remember { mutableIntStateOf(proj.durationMinutes) }
            var editStyle by remember { mutableStateOf(proj.visualStyle) }

            AlertDialog(
                onDismissRequest = { projectToEdit = null },
                containerColor = StudioSurface,
                title = {
                    Text("EDIT MOVIE PROJECT", color = CinemaGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 400.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = editTitle,
                            onValueChange = { editTitle = it },
                            label = { Text("Title", fontSize = 10.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editSynopsis,
                            onValueChange = { editSynopsis = it },
                            label = { Text("Synopsis", fontSize = 10.sp) },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = editGenre,
                                onValueChange = { editGenre = it },
                                label = { Text("Genre", fontSize = 10.sp) },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = editLanguage,
                                onValueChange = { editLanguage = it },
                                label = { Text("Language", fontSize = 10.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = editStyle,
                            onValueChange = { editStyle = it },
                            label = { Text("Visual Style", fontSize = 10.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.updateProjectDetails(
                                projectId = proj.id,
                                title = editTitle,
                                synopsis = editSynopsis,
                                genre = editGenre,
                                language = editLanguage,
                                durationMinutes = editDuration,
                                visualStyle = editStyle
                            )
                            projectToEdit = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaGold)
                    ) {
                        Text("Save Changes", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { projectToEdit = null }) {
                        Text("Cancel", color = TextSecondary, fontSize = 11.sp)
                    }
                }
            )
        }

        // Delete Project Confirmation Dialog
        projectToDelete?.let { proj ->
            AlertDialog(
                onDismissRequest = { projectToDelete = null },
                containerColor = StudioSurface,
                icon = {
                    Icon(Icons.Default.DeleteForever, contentDescription = null, tint = KineRed, modifier = Modifier.size(32.dp))
                },
                title = {
                    Text("DELETE PROJECT CONFIRMATION", color = KineRed, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                },
                text = {
                    Text(
                        text = "Are you sure you want to delete '${proj.title}'? This will permanently delete all associated screenplay scenes, character DNA profiles, storyboards, and cloud records.",
                        color = TextPrimary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteProject(proj.id)
                            projectToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = KineRed)
                    ) {
                        Text("Delete Project", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { projectToDelete = null }) {
                        Text("Cancel", color = TextSecondary, fontSize = 11.sp)
                    }
                }
            )
        }

        // Export Screenplay Text Dialog
        exportedScreenplayText?.let { scriptText ->
            AlertDialog(
                onDismissRequest = { exportedScreenplayText = null },
                containerColor = StudioSurface,
                title = {
                    Text("EXPORTED SCREENPLAY SCRIPT", color = CinemaGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 350.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = scriptText,
                            color = TextPrimary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 14.sp
                        )
                    }
                },
                confirmButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(scriptText))
                                exportedScreenplayText = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy Script", color = StudioBackground, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, scriptText)
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Screenplay"))
                                exportedScreenplayText = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share", color = StudioBackground, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { exportedScreenplayText = null }) {
                        Text("Close", color = TextSecondary, fontSize = 11.sp)
                    }
                }
            )
        }
    }
}

@Composable
private fun ProjectVaultCard(
    project: MovieProject,
    isActive: Boolean,
    onLoadProject: () -> Unit,
    onEditProject: () -> Unit,
    onDeleteProject: () -> Unit,
    onExportScript: () -> Unit,
    onOpenStory: () -> Unit,
    onOpenScreenplay: () -> Unit,
    onOpenCommandCenter: () -> Unit
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(if (isActive) 1.5.dp else 1.dp, if (isActive) CinemaGold else StudioCardBorder),
        modifier = Modifier.fillMaxWidth().testTag("project_vault_card_${project.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = project.title,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )

                        if (isActive) {
                            Surface(
                                color = CinemaGold,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "ACTIVE",
                                    color = StudioBackground,
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Surface(
                            color = CinemaGold.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = project.genre,
                                color = CinemaGold,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = "Lang: ${project.language} • ${project.durationMinutes} Mins • ${project.scenesCount} Scenes • ${project.videoQuality}",
                        color = NeonCyan,
                        fontSize = 9.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEditProject, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Project", tint = CinemaGold, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onDeleteProject, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Project", tint = KineRed, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Text(
                text = project.synopsis,
                color = TextSecondary,
                fontSize = 10.sp,
                maxLines = 2
            )

            LinearProgressIndicator(
                progress = { project.completionPercent / 100f },
                color = NeonEmerald,
                trackColor = StudioSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
            )

            // Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!isActive) {
                        Button(
                            onClick = onLoadProject,
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.height(26.dp)
                        ) {
                            Text("Load Project", color = StudioBackground, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Surface(
                            color = NeonEmerald.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "Loaded in Studio",
                                color = NeonEmerald,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onExportScript,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.height(26.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(10.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Script", color = CinemaGold, fontSize = 8.sp)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(
                        onClick = onOpenStory,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.height(26.dp)
                    ) {
                        Text("Story AI", color = CinemaGold, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onOpenScreenplay,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.height(26.dp)
                    ) {
                        Text("Screenplay", color = NeonCyan, fontSize = 8.sp)
                    }

                    Button(
                        onClick = onOpenCommandCenter,
                        colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.height(26.dp)
                    ) {
                        Text("Command", color = TextPrimary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
