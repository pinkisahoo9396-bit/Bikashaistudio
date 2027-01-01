package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ecosystem.MasterAssetCategory
import com.example.ecosystem.MasterAssetItem
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.components.CinemaVideoPlayerBox
import com.example.ui.theme.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeneratedAssetsGalleryScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    LaunchedEffect(Unit) {
        viewModel.refreshMasterControlEcosystem()
    }

    val context = LocalContext.current
    val currentProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val allMasterAssets by viewModel.masterAssets.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<MasterAssetCategory?>(null) }
    var onlyCurrentProject by remember { mutableStateOf(false) }
    var previewAsset by remember { mutableStateOf<MasterAssetItem?>(null) }
    var assetToDelete by remember { mutableStateOf<MasterAssetItem?>(null) }
    var assetToRename by remember { mutableStateOf<MasterAssetItem?>(null) }
    var renameText by remember { mutableStateOf("") }

    val filteredAssets = remember(allMasterAssets, searchQuery, selectedCategory, onlyCurrentProject, currentProject.id) {
        allMasterAssets.filter { asset ->
            val matchProj = !onlyCurrentProject || asset.projectId == currentProject.id
            val matchCat = selectedCategory == null || asset.category == selectedCategory
            val matchQuery = searchQuery.isBlank() ||
                asset.title.contains(searchQuery, ignoreCase = true) ||
                asset.category.label.contains(searchQuery, ignoreCase = true) ||
                asset.providerName.contains(searchQuery, ignoreCase = true)
            matchProj && matchCat && matchQuery
        }
    }

    val totalBytes = remember(filteredAssets) { filteredAssets.sumOf { it.fileSizeBytes } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(CinemaGold))
                            Text(
                                text = "MASTER ASSET LIBRARY (13 CATEGORIES)",
                                color = CinemaGold,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "${filteredAssets.size} Assets • ${formatAssetSize(totalBytes)} total",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(AppScreen.DASHBOARD) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = StudioBackground)
            )
        },
        containerColor = StudioBackground,
        modifier = modifier.fillMaxSize()
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search assets by title, category, or provider...", fontSize = 11.sp, color = TextMuted) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CinemaGold) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.testTag("asset_library_clear_search_btn")
                        ) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search", tint = TextSecondary)
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("asset_library_search_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CinemaGold,
                    unfocusedBorderColor = StudioCardBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = onlyCurrentProject,
                    onClick = { onlyCurrentProject = !onlyCurrentProject },
                    label = { Text("Active Project Only", fontSize = 10.sp) }
                )
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("All (${allMasterAssets.size})", fontSize = 10.sp) }
                )
                MasterAssetCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label, fontSize = 10.sp) }
                    )
                }
            }

            if (filteredAssets.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = TextMuted, modifier = Modifier.size(48.dp))
                        Text("No matching assets found", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("Generate media, add character DNA refs, or import timeline clips.", color = TextMuted, fontSize = 11.sp)
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 156.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredAssets, key = { it.assetId }) { asset ->
                        AssetCard(
                            asset = asset,
                            onClick = { previewAsset = asset }
                        )
                    }
                }
            }
        }
    }

    if (previewAsset != null) {
        val asset = previewAsset!!
        val isVideoAsset = asset.uri.endsWith(".mp4", ignoreCase = true) ||
            asset.category.label.contains("video", ignoreCase = true) ||
            asset.category.label.contains("film", ignoreCase = true)
        AlertDialog(
            onDismissRequest = { previewAsset = null },
            containerColor = StudioCardBackground,
            title = { Text(asset.title, color = CinemaGold, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isVideoAsset) {
                        CinemaVideoPlayerBox(
                            videoUriString = asset.uri,
                            badgeLabel = "MP4 • ${asset.resolution.ifBlank { "HD" }} • ${formatAssetSize(asset.fileSizeBytes)}",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .testTag("asset_preview_video_player")
                        )
                    } else {
                        Surface(
                            color = StudioBackground,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().height(160.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Image,
                                    contentDescription = null,
                                    tint = TextMuted,
                                    modifier = Modifier.size(40.dp)
                                )
                                AsyncImage(
                                    model = asset.thumbnailUri ?: asset.uri,
                                    contentDescription = asset.title,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                    Text("Category: ${asset.category.label}", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("Project: ${asset.projectId} • Version: ${asset.versionSummary}", color = TextSecondary, fontSize = 10.sp)
                    Text("Provider: ${asset.providerName} • Size: ${formatAssetSize(asset.fileSizeBytes)}", color = TextMuted, fontSize = 10.sp)
                    if (isVideoAsset) {
                        Button(
                            onClick = {
                                viewModel.exportLocalMp4ToSharedMovies(asset.uri, asset.title)
                                Toast.makeText(context, "Exporting MP4 to Movies…", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("asset_preview_export_mp4_btn")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export MP4 to Gallery", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                renameText = asset.title
                                assetToRename = asset
                                previewAsset = null
                            },
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("asset_preview_rename_btn")
                        ) {
                            Text("Rename", color = CinemaGold, fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                assetToDelete = asset
                                previewAsset = null
                            },
                            border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("asset_preview_delete_btn")
                        ) {
                            Text("Delete", color = CrimsonRed, fontSize = 11.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { previewAsset = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("asset_preview_close_btn")
                ) {
                    Text("Close", color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (assetToRename != null) {
        val asset = assetToRename!!
        AlertDialog(
            onDismissRequest = { assetToRename = null },
            containerColor = StudioCardBackground,
            title = { Text("Rename Asset", color = CinemaGold, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("New Title", color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth().testTag("asset_rename_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.renameMasterAsset(asset, renameText)
                        assetToRename = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Save Name", color = StudioBackground, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { assetToRename = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    if (assetToDelete != null) {
        val asset = assetToDelete!!
        AlertDialog(
            onDismissRequest = { assetToDelete = null },
            containerColor = StudioCardBackground,
            title = { Text("Confirm Delete Asset", color = CrimsonRed, fontWeight = FontWeight.Bold) },
            text = { Text("Permanently remove '${asset.title}' from the Master Asset Library?", color = TextSecondary, fontSize = 12.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteMasterAssetConfirmed(asset)
                        assetToDelete = null
                        Toast.makeText(context, "Asset deleted", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Delete", color = TextPrimary)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { assetToDelete = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun AssetCard(
    asset: MasterAssetItem,
    onClick: () -> Unit
) {
    Surface(
        color = StudioCardBackground,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (asset.isApproved) NeonEmerald else StudioCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("asset_card_${asset.assetId}")
    ) {
        Column {
            val isVideoAsset = asset.uri.endsWith(".mp4", ignoreCase = true) ||
                asset.category.label.contains("video", ignoreCase = true) ||
                asset.category.label.contains("film", ignoreCase = true)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .background(StudioBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isVideoAsset) Icons.Default.Movie else Icons.Default.Image,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(30.dp)
                )
                AsyncImage(
                    model = asset.thumbnailUri ?: asset.uri,
                    contentDescription = asset.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                if (isVideoAsset) {
                    Icon(
                        imageVector = Icons.Default.PlayCircle,
                        contentDescription = "Video preview",
                        tint = NeonCyan,
                        modifier = Modifier.size(28.dp).align(Alignment.Center)
                    )
                }
                Surface(
                    color = StudioBackground.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(bottomEnd = 6.dp),
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Text(
                        text = asset.category.label,
                        color = CyberCyan,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = asset.title,
                    color = TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${formatAssetSize(asset.fileSizeBytes)} • ${asset.versionSummary}",
                    color = TextMuted,
                    fontSize = 9.sp,
                    maxLines = 1
                )
            }
        }
    }
}

private fun formatAssetSize(bytes: Long): String {
    val kb = bytes / 1024.0
    return if (kb >= 1024.0) {
        String.format(Locale.US, "%.2f MB", kb / 1024.0)
    } else {
        "${bytes / 1024} KB"
    }
}
