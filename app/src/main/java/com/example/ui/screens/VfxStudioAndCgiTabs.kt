package com.example.ui.screens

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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.*
import com.example.vfx18.*
import java.io.File

@Composable
fun VfxStudioAndSpecialFxTab(
    snapshot: VfxControlRoomSnapshot,
    callbacks: VfxControlRoomCallbacks
) {
    val presets = remember(snapshot.selectedEffectCategory) {
        VfxCatalog.byCategory(snapshot.selectedEffectCategory)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .testTag("vfx_tab0_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "SUPREME VFX CONTROL ROOM • SCENE #${snapshot.selectedSceneNumber}",
                        color = CinemaGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VfxStatTile("FX Assets", "${snapshot.vfxAssets.size}", CyberCyan, Modifier.weight(1f))
                        VfxStatTile("Layers", "${snapshot.compositeLayers.size}", NeonEmerald, Modifier.weight(1f))
                        VfxStatTile("Timeline", "${snapshot.timelineItems.size}", CinemaGold, Modifier.weight(1f))
                        VfxStatTile("Renders", "${snapshot.renderJobs.size}", AdyaNeonOrange, Modifier.weight(1f))
                    }
                    Text(
                        text = "Original footage & Character DNA references remain preserved non-destructively in base layers.",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }

        item {
            Text(
                text = "CINEMATIC SPECIAL EFFECTS GENERATOR (30 PRESETS)",
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VfxEffectCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = snapshot.selectedEffectCategory == cat,
                        onClick = { callbacks.onSelectEffectCategory(cat) },
                        label = { Text("${cat.displayName} (${VfxCatalog.byCategory(cat).size})", fontSize = 11.sp) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("vfx_cat_${cat.name.lowercase()}")
                    )
                }
            }
        }

        items(presets, key = { it.code }) { preset ->
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vfx_preset_card_${preset.code}")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(preset.title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(preset.description, color = TextSecondary, fontSize = 11.sp)
                        Text(
                            text = "Vector: ${preset.defaultDirection} • Blend: ${preset.defaultBlendMode}",
                            color = CyberCyan,
                            fontSize = 10.sp
                        )
                    }
                    Button(
                        onClick = {
                            callbacks.onGenerateSpecialEffect(snapshot.selectedSceneNumber, preset)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("vfx_generate_${preset.code}")
                    ) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Apply FX", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "SCENE #${snapshot.selectedSceneNumber} ACTIVE EFFECTS MANAGER",
                        color = CyberCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (snapshot.timelineItems.isEmpty()) {
                        Text(
                            text = "No VFX applied to Scene #${snapshot.selectedSceneNumber} yet. Tap Apply FX above or analyze with AI VFX Director.",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    } else {
                        snapshot.timelineItems.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "L${item.layerIndex}: ${item.effectTitle}",
                                    color = TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${item.startTimeMs}ms – ${item.endTimeMs}ms",
                                    color = NeonEmerald,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VfxCgiAndLibraryTab(
    snapshot: VfxControlRoomSnapshot,
    callbacks: VfxControlRoomCallbacks
) {
    var selectedCgiType by remember { mutableStateOf(CgiAssetType.VEHICLE) }
    var cgiTitle by remember { mutableStateOf("Cyber Armored Interceptor") }
    var cgiLighting by remember { mutableStateOf("Cool Cyan Rim + Warm Sodium Key") }
    var cgiFormat by remember { mutableStateOf("PNG_RGBA_TURNTABLE") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            callbacks.onImportCustomAsset(snapshot.selectedSceneNumber, uri)
        }
    }

    val filteredAssets = remember(snapshot.vfxAssets, snapshot.libraryFilterCategory, snapshot.librarySearchQuery) {
        snapshot.vfxAssets.filter { asset ->
            val catMatch = snapshot.libraryFilterCategory == VfxLibraryCategory.ALL ||
                asset.libraryCategory.equals(snapshot.libraryFilterCategory.code, ignoreCase = true)
            val q = snapshot.librarySearchQuery.trim()
            val qMatch = q.isBlank() ||
                asset.title.contains(q, ignoreCase = true) ||
                asset.description.contains(q, ignoreCase = true) ||
                asset.libraryCategory.contains(q, ignoreCase = true)
            catMatch && qMatch
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .testTag("vfx_tab1_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth().testTag("vfx_cgi_workspace_card")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("CGI & 3D ASSET WORKSPACE (8 CATEGORIES)", color = CinemaGold, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    Text(
                        text = "Honest Pipeline Notice: On-device engine creates 2.5D lighting/normal composite cards (PNG_RGBA_TURNTABLE). External .GLB/.OBJ/.FBX/.BLEND mesh compilation requires configuring Blender 3D Worker backend.",
                        color = CyberCyan,
                        fontSize = 10.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CgiAssetType.entries.forEach { t ->
                            FilterChip(
                                selected = selectedCgiType == t,
                                onClick = { selectedCgiType = t },
                                label = { Text(t.displayName, fontSize = 11.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = cgiTitle,
                        onValueChange = { cgiTitle = it },
                        label = { Text("CGI Asset Title") },
                        modifier = Modifier.fillMaxWidth().testTag("cgi_title_input")
                    )
                    OutlinedTextField(
                        value = cgiLighting,
                        onValueChange = { cgiLighting = it },
                        label = { Text("Lighting & Shadow Rig Directive") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("PNG_RGBA_TURNTABLE", "GLB", "OBJ").forEach { fmt ->
                            FilterChip(
                                selected = cgiFormat == fmt,
                                onClick = { cgiFormat = fmt },
                                label = { Text(fmt, fontSize = 11.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    Button(
                        onClick = {
                            callbacks.onCreateCgiAsset(
                                snapshot.selectedSceneNumber,
                                selectedCgiType,
                                cgiTitle,
                                cgiLighting,
                                cgiFormat
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("create_cgi_asset_btn")
                    ) {
                        Icon(Icons.Default.ViewInAr, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create CGI Asset", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("VFX ASSET LIBRARY (${filteredAssets.size})", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("vfx_import_custom_btn")
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Import Custom Overlay", color = CyberCyan, fontSize = 11.sp)
                        }
                    }

                    OutlinedTextField(
                        value = snapshot.librarySearchQuery,
                        onValueChange = callbacks.onSearchLibrary,
                        label = { Text("Search VFX Library...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth().testTag("vfx_library_search_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VfxLibraryCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = snapshot.libraryFilterCategory == cat,
                                onClick = { callbacks.onFilterLibrary(cat) },
                                label = { Text(cat.label, fontSize = 11.sp) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("vfx_lib_cat_${cat.code.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        items(filteredAssets, key = { it.assetId }) { asset ->
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth().testTag("vfx_library_card_${asset.assetId}")
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (asset.previewThumbnailPath.isNotBlank() && File(asset.previewThumbnailPath).exists()) {
                        AsyncImage(
                            model = File(asset.previewThumbnailPath),
                            contentDescription = asset.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(StudioSurfaceVariant)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(asset.title, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("${asset.libraryCategory} • ${asset.format}", color = CyberCyan, fontSize = 10.sp)
                        Text(asset.description, color = TextSecondary, fontSize = 10.sp, maxLines = 2)
                    }
                    IconButton(
                        onClick = { callbacks.onToggleFavorite(asset.assetId) },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("vfx_fav_${asset.assetId}")
                    ) {
                        Icon(
                            imageVector = if (asset.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Toggle Favorite",
                            tint = if (asset.isFavorite) AdyaElectricRed else TextMuted
                        )
                    }
                    FilledTonalButton(
                        onClick = { callbacks.onReuseLibraryAsset(snapshot.selectedSceneNumber, asset) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("vfx_reuse_${asset.assetId}")
                    ) {
                        Text("Add", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun VfxStatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        color = StudioSurfaceVariant,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, color = color, fontSize = 14.sp, fontWeight = FontWeight.Black)
            Text(label, color = TextSecondary, fontSize = 9.sp)
        }
    }
}
