package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.tier2.AutonomousCinemaQaReport
import com.example.tier2.OneClickShortFilmVerificationReport
import com.example.tier2.Tier2CloudGpuProviderProfile
import com.example.tier2.Tier2CloudJobRecord
import com.example.tier2.Tier2ControlCenterSnapshot
import com.example.tier2.Tier2ModelStatusCard
import com.example.tier2.Tier2TaskType
import com.example.tier2.Tier2TruthLabel
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Ceo42Tier2ControlCenterTab(
    snapshot: Tier2ControlCenterSnapshot?,
    qaReport: AutonomousCinemaQaReport? = null,
    shortFilmReport: OneClickShortFilmVerificationReport? = null,
    isBusy: Boolean,
    onProbeHealth: () -> Unit,
    onSaveConfig: (workerUrl: String, bearerToken: String, preferredProviderId: String) -> Unit,
    onGenerateSecureToken: () -> Unit = {},
    onSyncFirestore: () -> Unit = {},
    onRunAutonomousQa: () -> Unit = {},
    onRunShortFilmTest: () -> Unit = {},
    onEnqueueSafeJob: (Tier2TaskType, String, String) -> Unit,
    onPauseJob: (String) -> Unit,
    onRetryJob: (String) -> Unit
) {
    if (snapshot == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
                .testTag("tier2_control_center_loading"),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Tier 2 Open-Source Cloud AI Worker initializing...",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onProbeHealth,
                modifier = Modifier.testTag("tier2_probe_health_button")
            ) {
                Text("Refresh Tier 2 Status")
            }
        }
        return
    }

    var workerUrlInput by rememberSaveable(snapshot.workerConfig.workerBaseUrl) {
        mutableStateOf(snapshot.workerConfig.workerBaseUrl)
    }
    var bearerTokenInput by rememberSaveable { mutableStateOf("") }
    var selectedProviderId by rememberSaveable(snapshot.workerConfig.preferredProviderId) {
        mutableStateOf(snapshot.workerConfig.preferredProviderId)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("tier2_control_center_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Primary Cloud Worker & Zero-Cost Telemetry Card
        item(key = "tier2_worker_status") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tier2_worker_status_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Memory,
                                contentDescription = "Tier 2 Cloud GPU Worker",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Tier 2 Cloud AI Control Center",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Tier2TruthBadge(snapshot.health.workerStatusLabel)
                    }

                    Text(
                        text = snapshot.health.detailMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider()

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Tier2MetricPill("Deployment", snapshot.deploymentStage.label)
                        Tier2MetricPill("GPU", if (snapshot.health.gpuAvailable) "ONLINE (${snapshot.health.gpuName})" else "GPU_UNAVAILABLE")
                        Tier2MetricPill("VRAM", "${snapshot.health.vramFreeMb}/${snapshot.health.vramTotalMb} MB")
                        Tier2MetricPill(
                            "Storage",
                            String.format(Locale.US, "%.1f / %d MB", snapshot.storageUsedMb, snapshot.storageLimitMb)
                        )
                        Tier2MetricPill(
                            "Actual Cost",
                            String.format(Locale.US, "₹%.2f (Cap ₹%.2f)", snapshot.actualCostInr, snapshot.budgetCapInr)
                        )
                    }

                    Text(
                        text = "Free Quota: ${snapshot.health.freeQuotaSummary}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onProbeHealth,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("tier2_probe_health_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Probe Tier 2 Worker Health", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Probe Health")
                        }
                        OutlinedButton(
                            onClick = {
                                onEnqueueSafeJob(
                                    Tier2TaskType.IMAGE,
                                    "flux_1_schnell",
                                    "Cinematic establishing shot of ancient Odisha temple at sunrise"
                                )
                            },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("tier2_enqueue_test_job_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Queue Safe Tier 2 Job", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Queue Free Job (₹0)")
                        }
                    }
                }
            }
        }

        // 2. HTTPS Worker Configuration (Zero Hardcoded Secrets in APK)
        item(key = "tier2_endpoint_config") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tier2_config_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = "HTTPS & Encrypted Vault", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Authorized HTTPS Worker & Encrypted Vault",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    OutlinedTextField(
                        value = workerUrlInput,
                        onValueChange = { workerUrlInput = it },
                        label = { Text("Tier 2 Worker HTTPS URL (e.g. https://your-space.hf.space)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tier2_worker_url_input")
                    )
                    OutlinedTextField(
                        value = bearerTokenInput,
                        onValueChange = { bearerTokenInput = it },
                        label = {
                            Text(
                                if (snapshot.workerConfig.hasBearerTokenConfigured) {
                                    "Server Bearer Token (Configured in Encrypted Vault — leave blank to keep)"
                                } else {
                                    "Server Bearer Token (min 16 chars, stored in Encrypted Vault)"
                                }
                            )
                        },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tier2_bearer_token_input")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onSaveConfig(workerUrlInput, bearerTokenInput, selectedProviderId)
                                bearerTokenInput = ""
                            },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("tier2_save_config_button")
                        ) {
                            Text("Save HTTPS Worker Config")
                        }
                        OutlinedButton(
                            onClick = onGenerateSecureToken,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("tier2_generate_token_button")
                        ) {
                            Text("Generate 256-bit Vault Token")
                        }
                    }
                }
            }
        }

        // 2A. 10-Pillar Autonomous QA & 12-Stage One-Click Short-Film Verification Controls
        item(key = "tier2_autonomous_qa_and_shortfilm") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tier2_autonomous_verification_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Autonomous 10-Pillar QA & 12-Stage Short-Film Verification (₹0.00)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onRunAutonomousQa,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("tier2_run_10pillar_qa_button")
                        ) {
                            Text("Run 10-Pillar QA")
                        }
                        OutlinedButton(
                            onClick = onRunShortFilmTest,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("tier2_run_shortfilm_test_button")
                        ) {
                            Text("Run 12-Stage Short-Film Test")
                        }
                    }

                    qaReport?.let { report ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tier2_qa_report_card"),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "10-Pillar QA • ${report.executionEnvironmentLabel}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Tested: ${report.passedOrTestedCount} • Live: ${report.liveVerifiedCount} • Setup Req: ${report.ownerSetupRequiredCount} • Blocked: ${report.blockedCount} • Cost: ₹0.00",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                report.pillars.forEach { p ->
                                    Text(
                                        text = "${p.pillarNumber}. ${p.pillarName} [${p.status.label} | ${p.environmentScope}]",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    shortFilmReport?.let { sf ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tier2_shortfilm_report_card"),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "12-Stage Short-Film Test • ${sf.overallStatus.label} (${sf.totalExecutionMs}ms)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "GPU: ${sf.gpuModelUsed} • Verified Local Artifacts: ${sf.verifiedRealArtifacts.size} • Cost: ₹0.00",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                sf.stages.forEach { st ->
                                    val hashTag = st.outputSha256?.let { " • sha256:${it.take(10)}…" }.orEmpty()
                                    Text(
                                        text = "${st.stageNumber}. ${st.stageName} [${st.status.label}]$hashTag",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2B. Firebase Job Status & Real Output Verification Cards (Tier 2.1)
        item(key = "tier2_firebase_and_verification") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tier2_firebase_queue_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Firebase Job Queue Status",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                Text(
                                    text = snapshot.firebaseQueueStatus.statusLabel.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = snapshot.firebaseQueueStatus.detailMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Tier2MetricPill("Google Auth", if (snapshot.firebaseQueueStatus.googleSignInActive) "Signed In" else "Sign-In Required")
                            Tier2MetricPill("Synced", snapshot.firebaseQueueStatus.syncedJobsCount.toString())
                            Tier2MetricPill("Local Queue", snapshot.firebaseQueueStatus.localPendingSyncCount.toString())
                        }
                        OutlinedButton(
                            onClick = onSyncFirestore,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("tier2_sync_firestore_button")
                        ) {
                            Text("Sync Queue to Firestore")
                        }
                    }
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tier2_real_output_verification_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Real Output Verification (Zero Fake Media)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                Text(
                                    text = snapshot.realOutputVerification.overallStage.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = snapshot.realOutputVerification.lastVerifiedSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Tier2MetricPill("Images", snapshot.realOutputVerification.verifiedImageCount.toString())
                            Tier2MetricPill("Videos", snapshot.realOutputVerification.verifiedVideoCount.toString())
                            Tier2MetricPill("Voice WAV", snapshot.realOutputVerification.verifiedVoiceCount.toString())
                            Tier2MetricPill("Lip-Sync", snapshot.realOutputVerification.verifiedLipSyncCount.toString())
                        }
                    }
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tier2_owner_deployment_auth_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Owner Deployment Authorization (₹0.00 Free-First)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "1. Persistent Free Option A: Deploy tier2-cloud-worker/deploy/hf_zerogpu_app.py to Hugging Face Spaces ZeroGPU (Gradio SDK, 48GB VRAM, 5m/day free).\n" +
                                "2. Persistent Free Option B: Run 'modal deploy tier2-cloud-worker/deploy/modal_asgi_app.py' on Modal Starter ($30/mo free credits, L4 24GB, scales to zero).\n" +
                                "3. Keep TIER2_WORKER_AUTH_TOKENS strictly in Space/Modal Secrets — never in APK, GitHub, or source code.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 3. Open-Source Model Status Matrix (FLUX.1-schnell, LTX-Video/Wan 2.1, Kokoro TTS, MuseTalk)
        item(key = "tier2_models_header") {
            Text(
                text = "Open-Source AI Model Adapters (Apache-2.0 / MIT)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        items(
            items = listOf(
                snapshot.imageModelStatus,
                snapshot.videoModelStatus,
                snapshot.voiceModelStatus,
                snapshot.lipSyncModelStatus
            ),
            key = { it.adapterId }
        ) { model ->
            Tier2ModelStatusCardView(model)
        }

        // 4. Job Queue Telemetry & Controls
        item(key = "tier2_queue_summary") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tier2_queue_metrics_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CloudQueue, contentDescription = "Tier 2 Job Queue", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Firebase & Local Persistent Job Queue",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Tier2MetricPill("Queue Length", snapshot.queueLength.toString())
                        Tier2MetricPill("Running", snapshot.runningJobs.toString())
                        Tier2MetricPill("Completed", snapshot.completedJobs.toString())
                        Tier2MetricPill("Failed", snapshot.failedJobs.toString())
                        Tier2MetricPill("GPU Unavail", snapshot.gpuUnavailableJobs.toString())
                    }
                    if (snapshot.jobs.isEmpty()) {
                        Text(
                            text = "No Tier 2 jobs queued yet. Jobs sync to users/{uid}/projects/{projectId}/generation_jobs when signed in.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        items(items = snapshot.jobs.take(8), key = { it.jobId }) { job ->
            Tier2JobCardView(
                job = job,
                onPause = { onPauseJob(job.jobId) },
                onRetry = { onRetryJob(job.jobId) }
            )
        }

        // 5. 5 Independent Free-First Cloud GPU Provider Adapters
        item(key = "tier2_providers_header") {
            Text(
                text = "5 Free-First Cloud GPU Provider Adapters (Zero Quota Bypass)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("tier2_providers_section")
            )
        }
        items(items = snapshot.cloudGpuProviders, key = { it.providerId }) { provider ->
            Tier2CloudProviderCardView(
                provider = provider,
                selected = selectedProviderId == provider.providerId,
                onSelect = { selectedProviderId = provider.providerId }
            )
        }

        // 6. 11-Stage Hybrid Tier 1 + Tier 2 One-Click Pipeline
        item(key = "tier2_hybrid_pipeline") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tier2_hybrid_11_stage_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "11-Stage Hybrid Tier 1 + Tier 2 One-Click Movie Pipeline",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    snapshot.hybridPipelineStages.forEach { step ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${step.stage.order}. ${step.stage.label} → ${step.selectedTier}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Fallback: ${step.fallbackStrategy}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Tier2TruthBadge(step.truthStatus)
                        }
                        if (step.stage.order < 11) HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun Tier2ModelStatusCardView(model: Tier2ModelStatusCard) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tier2_model_card_${model.taskType.wireValue.lowercase()}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${model.taskType.displayLabel}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Tier2TruthBadge(model.truthStatus)
            }
            Text(
                text = "${model.modelName} • Min VRAM: ${model.minVramMb}MB",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = model.detailMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            model.fallbackNote?.let { fb ->
                Text(
                    text = "Safe Fallback: $fb",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
private fun Tier2JobCardView(
    job: Tier2CloudJobRecord,
    onPause: () -> Unit,
    onRetry: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tier2_job_card_${job.jobId}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${job.taskType.wireValue} • ${job.modelId}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = job.status.label,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = job.promptSummary,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            job.errorMessage?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            job.fallbackRecommendation?.let { fb ->
                Text(
                    text = "Recommended Fallback: $fb",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onPause,
                    modifier = Modifier.testTag("tier2_pause_job_${job.jobId}")
                ) {
                    Icon(Icons.Default.Pause, contentDescription = "Pause Job", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pause")
                }
                OutlinedButton(
                    onClick = onRetry,
                    modifier = Modifier.testTag("tier2_retry_job_${job.jobId}")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Retry Job", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Retry")
                }
            }
        }
    }
}

@Composable
private fun Tier2CloudProviderCardView(
    provider: Tier2CloudGpuProviderProfile,
    selected: Boolean,
    onSelect: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tier2_provider_${provider.providerId}"),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = provider.providerName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Tier2TruthBadge(provider.truthStatus)
            }
            Text("GPU Tier: ${provider.gpuHardwareTier}", style = MaterialTheme.typography.labelMedium)
            Text(
                text = if (provider.persistentHttpsEndpoint) {
                    "Endpoint: Persistent HTTPS • ${provider.deploymentMethod}"
                } else {
                    "Endpoint: TEMPORARY SESSION ONLY (No Permanent HTTPS Endpoint) • ${provider.deploymentMethod}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (provider.persistentHttpsEndpoint) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
            Text("Free Quota: ${provider.freeQuotaSummary}", style = MaterialTheme.typography.bodySmall)
            Text(
                text = "Limits: ${provider.runtimeLimits}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Policy: ${provider.licenseAndTosNotes}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AssistChip(
                onClick = onSelect,
                label = { Text(if (selected) "Selected Default Provider" else "Select Provider") }
            )
        }
    }
}

@Composable
private fun Tier2MetricPill(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = "$label: $value",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun Tier2TruthBadge(status: Tier2TruthLabel) {
    val bg = when (status) {
        Tier2TruthLabel.LIVE_VERIFIED, Tier2TruthLabel.TESTED, Tier2TruthLabel.CONFIGURED ->
            MaterialTheme.colorScheme.primaryContainer
        Tier2TruthLabel.BLOCKED -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val fg = when (status) {
        Tier2TruthLabel.LIVE_VERIFIED, Tier2TruthLabel.TESTED, Tier2TruthLabel.CONFIGURED ->
            MaterialTheme.colorScheme.onPrimaryContainer
        Tier2TruthLabel.BLOCKED -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSecondaryContainer
    }
    Surface(shape = RoundedCornerShape(8.dp), color = bg) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
