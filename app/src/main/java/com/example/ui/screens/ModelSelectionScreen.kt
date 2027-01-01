package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.models.AiModelProvider
import com.example.data.models.GenerationMediaType
import com.example.data.models.ProviderConnectionStatus
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelSelectionScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    var providers by remember { mutableStateOf(viewModel.providerRegistry.getAllProviders()) }
    LaunchedEffect(Unit) {
        providers = viewModel.providerRegistry.getDynamicProviders()
    }
    val selectedImageId by viewModel.providerRegistry.selectedImageProviderId.collectAsStateWithLifecycle()
    val selectedVideoId by viewModel.providerRegistry.selectedVideoProviderId.collectAsStateWithLifecycle()

    var filterCategory by remember { mutableStateOf<GenerationMediaType?>(null) } // null = All

    val filteredProviders = remember(filterCategory, providers) {
        if (filterCategory == null) providers else providers.filter { it.category == filterCategory }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(NeonCyan)
                            )
                            Text(
                                text = "AI MODEL SELECTION HUB",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                        Text(
                            text = "Multi-Model Architecture • Authorized Google Veo, Seedance & Gemini",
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
                actions = {
                    IconButton(onClick = { viewModel.navigateTo(AppScreen.PROVIDER_CONFIGURATION) }) {
                        Icon(Icons.Default.Settings, contentDescription = "Provider Configuration", tint = CinemaGold)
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Category Filter Chips
            Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filterCategory == null,
                    onClick = { filterCategory = null },
                    label = { Text("All Models (${providers.size})", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CinemaGold,
                        selectedLabelColor = StudioBackground,
                        containerColor = StudioCardBackground,
                        labelColor = TextSecondary
                    )
                )

                FilterChip(
                    selected = filterCategory == GenerationMediaType.IMAGE,
                    onClick = { filterCategory = GenerationMediaType.IMAGE },
                    label = { Text("Image Engines", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CinemaGold,
                        selectedLabelColor = StudioBackground,
                        containerColor = StudioCardBackground,
                        labelColor = TextSecondary
                    )
                )

                FilterChip(
                    selected = filterCategory == GenerationMediaType.VIDEO,
                    onClick = { filterCategory = GenerationMediaType.VIDEO },
                    label = { Text("Video Engines", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonCyan,
                        selectedLabelColor = StudioBackground,
                        containerColor = StudioCardBackground,
                        labelColor = TextSecondary
                    )
                )
            }

            // Providers List
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                items(filteredProviders) { provider ->
                    val isActive = if (provider.category == GenerationMediaType.IMAGE) {
                        provider.id == selectedImageId
                    } else {
                        provider.id == selectedVideoId
                    }

                    ModelProviderCard(
                        provider = provider,
                        isActive = isActive,
                        onSelectActive = {
                            if (provider.category == GenerationMediaType.IMAGE) {
                                viewModel.selectImageProvider(provider.id)
                            } else {
                                viewModel.selectVideoProvider(provider.id)
                            }
                        },
                        onConfigure = {
                            viewModel.navigateTo(AppScreen.PROVIDER_CONFIGURATION)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ModelProviderCard(
    provider: AiModelProvider,
    isActive: Boolean,
    onSelectActive: () -> Unit,
    onConfigure: () -> Unit
) {
    val statusColor = when (provider.status) {
        ProviderConnectionStatus.CONNECTED -> NeonEmerald
        ProviderConnectionStatus.AUTH_REQUIRED -> CinemaGold
        ProviderConnectionStatus.PENDING_CONFIGURATION -> NeonCyan
        ProviderConnectionStatus.QUOTA_EXCEEDED -> CrimsonRed
        ProviderConnectionStatus.MAINTENANCE -> TextMuted
    }

    val categoryColor = if (provider.category == GenerationMediaType.IMAGE) CinemaGold else NeonCyan

    Surface(
        color = StudioCardBackground,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (isActive) categoryColor else StudioCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        if (provider.category == GenerationMediaType.IMAGE) Icons.Default.Image else Icons.Default.MovieCreation,
                        contentDescription = null,
                        tint = categoryColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(provider.name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("Model: ${provider.engineModel}", color = TextSecondary, fontSize = 10.sp)
                    }
                }

                Surface(
                    color = statusColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(0.5.dp, statusColor)
                ) {
                    Text(
                        text = provider.status.name,
                        color = statusColor,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // Status Detail
            Text(
                text = provider.statusDetail,
                color = TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )

            // Capabilities Tags
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(color = StudioBackground, shape = RoundedCornerShape(4.dp)) {
                    Text(
                        text = "Ratios: ${provider.supportedAspectRatios.joinToString(", ")}",
                        color = TextMuted,
                        fontSize = 9.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Surface(color = StudioBackground, shape = RoundedCornerShape(4.dp)) {
                    Text(
                        text = "Pricing: ${provider.pricingPerUnit}",
                        color = CinemaGold,
                        fontSize = 9.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            HorizontalDivider(color = StudioCardBorder, thickness = 0.5.dp)

            // Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onConfigure,
                    border = BorderStroke(0.5.dp, StudioCardBorder),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(12.dp), tint = TextSecondary)
                    Spacer(Modifier.width(4.dp))
                    Text("Configure", color = TextSecondary, fontSize = 10.sp)
                }

                if (isActive) {
                    Surface(
                        color = categoryColor.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, categoryColor)
                    ) {
                        Text(
                            text = "CURRENT ACTIVE",
                            color = categoryColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    Button(
                        onClick = onSelectActive,
                        colors = ButtonDefaults.buttonColors(containerColor = categoryColor),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Set as Active", color = StudioBackground, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
