package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*

@Composable
fun OnboardingScreen(viewModel: CinemaStudioViewModel) {
    var currentPage by remember { mutableStateOf(0) }
    val pages = listOf(
        OnboardingPageData(
            title = "BIKASH AI STUDIO",
            subtitle = "ADYA SUPREME CINEMA ENGINE",
            description = "Welcome to the world's most advanced autonomous Hollywood & Bollywood film production suite on Android.",
            icon = Icons.Default.MovieCreation,
            accentColor = KineRed
        ),
        OnboardingPageData(
            title = "20-STAGE NEURAL PIPELINE",
            subtitle = "From Script to Master 8K",
            description = "Seamlessly bridge Story, Character DNA, Multimodal Diffusion, Hindi Lip Sync, VFX, and Hardware Cinema Rendering.",
            icon = Icons.Default.Hub,
            accentColor = CinemaGold
        ),
        OnboardingPageData(
            title = "ENTERPRISE CLOUD PERSISTENCE",
            subtitle = "Local Room DB + Cloud Firestore",
            description = "Zero-latency offline work backed by Google Credential Manager synchronization and zero-trust cloud data isolation.",
            icon = Icons.Default.CloudSync,
            accentColor = CyberCyan
        ),
        OnboardingPageData(
            title = "PRODUCTION LAUNCH READY",
            subtitle = "Tier Subscriptions & AI Credits",
            description = "Manage Free, Creator, Pro, and Studio tiers with transparent credit accounting and real-time API telemetry.",
            icon = Icons.Default.Verified,
            accentColor = NeonEmerald
        )
    )

    val currentData = pages[currentPage]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top skip bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PHASE 7 PRODUCTION",
                color = CinemaGold,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            TextButton(
                onClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                modifier = Modifier.testTag("onboarding_skip_button")
            ) {
                Text("Skip", color = TextSecondary, fontSize = 13.sp)
            }
        }

        // Center card content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                color = StudioSurfaceVariant,
                shape = CircleShape,
                border = androidx.compose.foundation.BorderStroke(2.dp, currentData.accentColor),
                modifier = Modifier.size(110.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = currentData.icon,
                        contentDescription = currentData.title,
                        tint = currentData.accentColor,
                        modifier = Modifier.size(54.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = currentData.title,
                color = TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = currentData.subtitle,
                color = currentData.accentColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                letterSpacing = 0.5.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = currentData.description,
                color = TextSecondary,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // Bottom Controls
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Page Indicators
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pages.indices.forEach { index ->
                    Box(
                        modifier = Modifier
                            .width(if (index == currentPage) 24.dp else 8.dp)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (index == currentPage) CinemaGold else StudioCardBorder)
                    )
                }
            }

            // Action Button
            Button(
                onClick = {
                    if (currentPage < pages.lastIndex) {
                        currentPage++
                    } else {
                        viewModel.navigateTo(AppScreen.DASHBOARD)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("onboarding_next_button")
            ) {
                Text(
                    text = if (currentPage == pages.lastIndex) "Enter Studio Workspace" else "Next Step",
                    color = StudioBackground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private data class OnboardingPageData(
    val title: String,
    val subtitle: String,
    val description: String,
    val icon: ImageVector,
    val accentColor: androidx.compose.ui.graphics.Color
)
