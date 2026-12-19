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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ecosystem.UnifiedProductionJob
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenerationQueueScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    LaunchedEffect(Unit) {
        viewModel.refreshMasterControlEcosystem()
    }

    val unifiedJobs by viewModel.unifiedJobs.collectAsState()
    val feedback by viewModel.phase12Feedback.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(NeonCyan))
                            Text(
                                text = "GLOBAL PRODUCTION JOB QUEUE",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "${unifiedJobs.size} Unified Jobs across 11 Studio Categories",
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
                    IconButton(onClick = { viewModel.refreshMasterControlEcosystem() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Queue", tint = CinemaGold)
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
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (feedback != null) {
                Surface(
                    color = CyberCyan.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(feedback!!, color = TextPrimary, fontSize = 11.sp, modifier = Modifier.padding(10.dp))
                }
            }

            if (unifiedJobs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(54.dp))
                        Text("Production Queue is Clear", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("No active or historical jobs recorded yet.", color = TextMuted, fontSize = 12.sp)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(unifiedJobs, key = { it.jobId }) { job ->
                        UnifiedQueueJobCard(
                            job = job,
                            onPause = { viewModel.pauseUnifiedJob(job.jobId) },
                            onResume = { viewModel.resumeUnifiedJob(job.jobId) },
                            onRetry = { viewModel.retryUnifiedJob(job.jobId) },
                            onCancel = { viewModel.cancelUnifiedJob(job.jobId) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UnifiedQueueJobCard(
    job: UnifiedProductionJob,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit
) {
    val accent = when (job.status) {
        "COMPLETED" -> NeonEmerald
        "FAILED", "CANCELLED" -> CrimsonRed
        "PAUSED" -> AdyaNeonOrange
        else -> CyberCyan
    }

    Surface(
        color = StudioCardBackground,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${job.category.label.uppercase()} • ${job.sourceTable}", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    Text(job.title, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Provider: ${job.providerId} • Hash: ${job.payloadHash}", color = TextMuted, fontSize = 9.sp)
                }
                Surface(
                    color = accent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(0.5.dp, accent)
                ) {
                    Text(job.status, color = accent, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                }
            }

            LinearProgressIndicator(
                progress = { job.progressPercent / 100f },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                color = accent,
                trackColor = StudioBackground
            )

            if (!job.errorMessage.isNullOrBlank()) {
                Text(job.errorMessage, color = CrimsonRed, fontSize = 10.sp)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (job.canPause) {
                    OutlinedButton(onClick = onPause, modifier = Modifier.defaultMinSize(minHeight = 40.dp)) {
                        Text("Pause", color = CinemaGold, fontSize = 10.sp)
                    }
                }
                if (job.canResume) {
                    OutlinedButton(onClick = onResume, modifier = Modifier.defaultMinSize(minHeight = 40.dp)) {
                        Text("Resume", color = NeonEmerald, fontSize = 10.sp)
                    }
                }
                if (job.canRetry) {
                    OutlinedButton(onClick = onRetry, modifier = Modifier.defaultMinSize(minHeight = 40.dp)) {
                        Text("Retry", color = CyberCyan, fontSize = 10.sp)
                    }
                }
                if (job.canCancel) {
                    OutlinedButton(onClick = onCancel, border = BorderStroke(0.5.dp, CrimsonRed), modifier = Modifier.defaultMinSize(minHeight = 40.dp)) {
                        Text("Cancel", color = CrimsonRed, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}
