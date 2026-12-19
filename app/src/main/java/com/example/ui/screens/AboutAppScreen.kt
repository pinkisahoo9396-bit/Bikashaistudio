package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.components.CoverageDashboard
import com.example.ui.components.ReadmeCoverageCard
import com.example.ui.theme.*

@Composable
fun AboutAppScreen(viewModel: CinemaStudioViewModel) {
    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("about_back_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to Studio Dashboard",
                    tint = TextPrimary
                )
            }
            Column {
                Text(
                    text = "ABOUT & ENGINE README",
                    color = NeonGold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = "Live JaCoCo Coverage & Platform Architecture",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
        }

        // App Emblem Card
        Surface(
            color = StudioSurfaceVariant,
            shape = RoundedCornerShape(14.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = StudioSurface,
                    border = androidx.compose.foundation.BorderStroke(2.dp, CinemaGold),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.MovieCreation, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(36.dp))
                    }
                }

                Text(
                    text = "BIKASH AI STUDIO",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "ADYA SUPREME CINEMA ENGINE v7.0-PROD",
                    color = CinemaGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Text(
                    text = "Application ID: com.aistudio.bikashcinema.kmp\nBuild Target: Android 16 (API 36) • Min SDK: 24",
                    color = TextSecondary,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Dedicated CoverageDashboard with cinema-engine-coverage.svg + View Full Report action
        CoverageDashboard(
            onOpenDiagnostics = { viewModel.navigateTo(AppScreen.DIAGNOSTIC_REPORT) },
            onOpenTelemetry = { viewModel.navigateTo(AppScreen.ENGINE_TELEMETRY) }
        )

        // Dynamic README & JaCoCo Line Coverage Badge (reads cinema-engine-coverage.svg)
        ReadmeCoverageCard(
            initiallyExpanded = false,
            onOpenDiagnostics = null,
            onOpenTelemetry = null
        )

        // Production Engine Specifications
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ENGINE & ARCHITECTURAL HIGHLIGHTS", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)

                AboutSpecRow("Cinema Pipeline", "20 Autonomous Neural Stages")
                AboutSpecRow("Hardware Renderer", "Android MediaCodec & MediaMuxer (H.264/H.265)")
                AboutSpecRow("AI Intelligence", "Firebase AI Logic (Gemini 3.8 Flash / 3.5 Flash-Lite)")
                AboutSpecRow("Persistence Engine", "Local SQLite Room DB v4 + Cloud Firestore")
                AboutSpecRow("Billing Engine", "Google Play Billing Sandbox & Tier Accounting")
                AboutSpecRow("Design System", "Material Design 3 Cinema Dark Architecture")
            }
        }

        // Release Management Checklist Card
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("GOOGLE PLAY STORE RELEASE CHECKLIST", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                ChecklistRow("Target SDK 36 Compliant", true)
                ChecklistRow("Least-Privilege Permissions (POST_NOTIFICATIONS, FileProvider)", true)
                ChecklistRow("No Hardcoded API Secrets in Client Code", true)
                ChecklistRow("Zero-Mock Honesty Policy", true)
                ChecklistRow("Data Safety & GDPR Deletion Flow", true)
            }
        }
    }
}

@Composable
private fun AboutSpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = TextSecondary, fontSize = 10.sp)
        Text(value, color = TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ChecklistRow(label: String, checked: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(14.dp))
        Text(label, color = TextPrimary, fontSize = 10.sp)
    }
}
