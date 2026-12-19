package com.example.ui.screens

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.providers.LiveProviderStatus
import com.example.ai.providers.ManagedProviderEntry
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*

@Composable
fun AiModelsHubScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) {
        viewModel.refreshProviderControlCenter()
    }

    val liveCatalog by viewModel.providerControlCatalog.collectAsState()
    val feedback by viewModel.providerControlFeedback.collectAsState()
    val connectedCount = remember(liveCatalog) { liveCatalog.count { it.status == LiveProviderStatus.CONNECTED } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .testTag("ai_models_hub_screen")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                            Column(modifier = Modifier.weight(1f)) {
                                Surface(
                                    color = NeonCyan.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "LIVE PROVIDER STATUS • $connectedCount/${liveCatalog.size} CONNECTED",
                                        color = NeonCyan,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "AI MODEL INTEGRATION HUB",
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }

                            Button(
                                onClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                                colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceVariant),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Dashboard", color = TextPrimary, fontSize = 11.sp)
                            }
                        }

                        Text(
                            text = "Real-time provider health across Gemini 3.8 Story/Dialogue, Gemini & Enterprise Image, Veo/Seedance/Runway/Luma Video, Google Cloud TTS/ElevenLabs Voice, Wav2Lip/Sync Labs Lip-Sync, and Music/SFX engines.",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )

                        Button(
                            onClick = { viewModel.navigateTo(AppScreen.PROVIDER_CONFIGURATION) },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("open_provider_control_center")
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "OPEN CONTROL CENTER & CONFIGURE KEYS",
                                color = StudioBackground,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        if (!feedback.isNullOrBlank()) {
                            Text(
                                text = feedback.orEmpty(),
                                color = CinemaGold,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }

            items(liveCatalog, key = { it.providerId }) { provider ->
                LiveHubProviderCard(
                    provider = provider,
                    onTest = { viewModel.testLiveProviderConnection(provider.providerId) }
                )
            }
        }
    }
}

@Composable
private fun LiveHubProviderCard(
    provider: ManagedProviderEntry,
    onTest: () -> Unit
) {
    val badgeColor = when (provider.status) {
        LiveProviderStatus.CONNECTED -> NeonEmerald
        LiveProviderStatus.NOT_TESTED -> CyberCyan
        LiveProviderStatus.NOT_CONFIGURED -> NeonAmber
        LiveProviderStatus.TESTING -> NeonCyan
        LiveProviderStatus.FAILED -> KineRed
        LiveProviderStatus.UNAVAILABLE -> TextMuted
    }

    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, StudioCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_provider_card_${provider.providerId}")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(badgeColor)
                    )
                    Column {
                        Text(
                            text = provider.name,
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${provider.category.code}: ${provider.category.displayName} • ${provider.engineModel}",
                            color = NeonCyan,
                            fontSize = 9.sp
                        )
                    }
                }

                Surface(
                    color = badgeColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = provider.status.label,
                        color = badgeColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = provider.statusMessage,
                color = TextSecondary,
                fontSize = 10.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = StudioSurfaceVariant, shape = RoundedCornerShape(4.dp)) {
                    Text(
                        text = provider.maskedCredential,
                        color = CinemaGold,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }

                OutlinedButton(
                    onClick = onTest,
                    border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                ) {
                    Text("Live Test", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
