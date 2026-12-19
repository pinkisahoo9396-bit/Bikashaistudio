package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.MovieProject
import com.example.data.repository.SyncState
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*

/**
 * ProjectThumbnail Composable
 *
 * Professional Dark Cinematic 16:9 thumbnail card displaying recent movie projects
 * fetched and synchronized with Firebase Firestore.
 */
@Composable
fun ProjectThumbnail(
    project: MovieProject,
    onOpenProject: () -> Unit,
    onEditTimeline: () -> Unit,
    onQuickDirect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gradientColors = remember(project.id) {
        when {
            project.genre.contains("Sci-Fi", ignoreCase = true) -> listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364))
            project.genre.contains("Cyber", ignoreCase = true) -> listOf(Color(0xFF1A0B2E), Color(0xFF3B185F), Color(0xFF16213E))
            project.genre.contains("Historical", ignoreCase = true) || project.genre.contains("Drama", ignoreCase = true) -> listOf(Color(0xFF2E1C0C), Color(0xFF4A2810), Color(0xFF8D5B18))
            project.genre.contains("Horror", ignoreCase = true) -> listOf(Color(0xFF140303), Color(0xFF2C0B0B), Color(0xFF0A0A0A))
            else -> listOf(Color(0xFF111726), Color(0xFF1C2A4A), Color(0xFF0D1B2A))
        }
    }

    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = modifier
            .width(250.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenProject)
            .testTag("project_thumbnail_${project.id}")
    ) {
        Column {
            // Visual Cinematic Thumbnail Header (16:9 Cinema Aspect)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .background(Brush.verticalGradient(gradientColors))
            ) {
                // Subtle Grid / Cinematic Sprocket Perforations Effect
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.08f),
                        start = Offset(0f, size.height * 0.12f),
                        end = Offset(size.width, size.height * 0.12f),
                        strokeWidth = 1f
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.08f),
                        start = Offset(0f, size.height * 0.88f),
                        end = Offset(size.width, size.height * 0.88f),
                        strokeWidth = 1f
                    )
                }

                // Top Badges: Genre & Quality
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = CinemaGold.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = project.genre.uppercase(),
                            color = CinemaGold,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Surface(
                        color = StudioBackground.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = project.videoQuality,
                            color = NeonCyan,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }

                // Center Playhead Icon
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(StudioBackground.copy(alpha = 0.65f))
                            .border(1.dp, CinemaGold.copy(alpha = 0.7f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Preview Project",
                            tint = CinemaGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Bottom Overlay: Duration & Scenes
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(StudioBackground.copy(alpha = 0.7f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${project.durationMinutes} Min Cinema Cut",
                        color = TextPrimary,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${project.scenesCount} Scenes",
                        color = TextSecondary,
                        fontSize = 8.sp
                    )
                }
            }

            // Project Details Body
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = project.title,
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = project.synopsis,
                    color = TextSecondary,
                    fontSize = 9.sp,
                    maxLines = 2,
                    lineHeight = 12.sp,
                    overflow = TextOverflow.Ellipsis
                )

                // Progress Bar & Percentage
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = project.status,
                            color = TextMuted,
                            fontSize = 8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${project.completionPercent}%",
                            color = NeonEmerald,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    LinearProgressIndicator(
                        progress = { project.completionPercent / 100f },
                        color = NeonEmerald,
                        trackColor = StudioSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                    )
                }

                // Director & Quick Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Dir: ${project.director}",
                        color = TextSecondary,
                        fontSize = 8.sp,
                        maxLines = 1
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Button(
                            onClick = onQuickDirect,
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold.copy(alpha = 0.2f)),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.height(24.dp)
                        ) {
                            Text("Direct", color = CinemaGold, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = onEditTimeline,
                            colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.height(24.dp)
                        ) {
                            Icon(Icons.Default.MovieFilter, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(10.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Editor", color = TextPrimary, fontSize = 8.sp)
                        }
                    }
                }
            }
        }
    }
}

/**
 * RecentProjectsSection Composable
 *
 * Integrated section that queries and displays real-time Firestore movie projects
 * inside the StudioDashboard UI.
 */
@Composable
fun RecentProjectsSection(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    val movieProjects by viewModel.movieProjects.collectAsState()
    val syncState by viewModel.syncState.collectAsState()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.VideoLibrary,
                    contentDescription = null,
                    tint = CinemaGold,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "CINEMATIC PROJECTS & THUMBNAILS (${movieProjects.size})",
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )

                // Firestore sync status tag
                Surface(
                    color = when (syncState) {
                        is SyncState.Synced -> NeonEmerald.copy(alpha = 0.15f)
                        is SyncState.Syncing -> CinemaGold.copy(alpha = 0.15f)
                        else -> CyberCyan.copy(alpha = 0.15f)
                    },
                    shape = RoundedCornerShape(3.dp)
                ) {
                    Text(
                        text = when (syncState) {
                            is SyncState.Synced -> "FIRESTORE"
                            is SyncState.Syncing -> "SYNCING"
                            else -> "CLOUD SYNC"
                        },
                        color = when (syncState) {
                            is SyncState.Synced -> NeonEmerald
                            is SyncState.Syncing -> CinemaGold
                            else -> CyberCyan
                        },
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = { viewModel.navigateTo(AppScreen.PROJECT_GALLERY) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("recent_projects_open_gallery_btn")
                ) {
                    Text(
                        text = "Gallery",
                        color = NeonEmerald,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(
                    onClick = { viewModel.navigateTo(AppScreen.PROJECT_DASHBOARD) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Dashboard",
                        color = CyberCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TextButton(
                    onClick = { viewModel.navigateTo(AppScreen.MY_PROJECTS) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Vault →",
                        color = CinemaGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (movieProjects.isEmpty()) {
            Surface(
                color = StudioSurfaceVariant,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().height(80.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Loading recent projects from Cloud Firestore...",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                }
            }
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("recent_projects_carousel")
            ) {
                items(movieProjects, key = { it.id }) { project ->
                    ProjectThumbnail(
                        project = project,
                        onOpenProject = {
                            viewModel.setProject(project.id)
                            viewModel.navigateTo(AppScreen.COMMAND_CENTER)
                        },
                        onEditTimeline = {
                            viewModel.setProject(project.id)
                            viewModel.navigateTo(AppScreen.EDITOR)
                        },
                        onQuickDirect = {
                            viewModel.setProject(project.id)
                            viewModel.navigateTo(AppScreen.ONE_CLICK_STUDIO)
                        }
                    )
                }
            }
        }
    }
}
