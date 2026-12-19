package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.tier3.selfdev.RealityStatus
import com.example.tier3.selfdev.SupremeRealityDashboardSnapshot
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Module31To42RealityDashboardPanel(
    snapshot: SupremeRealityDashboardSnapshot?,
    isBusy: Boolean,
    onRunCycleNow: () -> Unit,
    onScheduleWorkManager: () -> Unit,
    onRefreshReality: () -> Unit,
    onOpenTier2GpuConfig: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("m42_reality_dashboard_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("m42_header_card"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Module 31–42 • Supreme AI Reality & Self-Development OS",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "ईमानदार रियल-टाइम कंपनी डैशबोर्ड — हर संख्या, रिपेयर, GPU, Android मीडिया और OTT स्थिति वास्तविक प्रमाण के साथ (बजट कैप: ₹0.00)।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onRunCycleNow,
                            enabled = !isBusy,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("m42_run_cycle_button")
                        ) {
                            Text("Run M41 Cycle")
                        }
                        OutlinedButton(
                            onClick = onScheduleWorkManager,
                            enabled = !isBusy,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("m42_schedule_workmanager_button")
                        ) {
                            Text("Schedule 12h WorkManager")
                        }
                        OutlinedButton(
                            onClick = onRefreshReality,
                            enabled = !isBusy,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("m42_refresh_reality_button")
                        ) {
                            Text("Refresh Reality")
                        }
                    }
                }
            }
        }

        if (snapshot == null) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("m42_loading_card"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Loading Supreme AI Reality Snapshot...", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Tap 'Refresh Reality' or 'Run M41 Cycle' if initialization is still running.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            return@LazyColumn
        }

        // 1. System Health & Honest Weighted Completion
        item {
            RealitySectionCard(
                tag = "m42_sec_1_health",
                title = "1. System Health & Honest Reality Score (${String.format(Locale.US, "%.1f", snapshot.completionPercent)}%)",
                status = snapshot.systemHealthStatus
            ) {
                LinearProgressIndicator(
                    progress = { (snapshot.completionPercent.toFloat() / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(snapshot.systemHealthSummary, style = MaterialTheme.typography.bodySmall)
                snapshot.completionFormulaBreakdown.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${row.area} (${row.percentContribution.toInt()}%)",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.weight(1f)
                        )
                        RealityStatusBadge(row.status)
                    }
                }
            }
        }

        // 2. Autonomous Self-Development Activity (M41 WorkManager Cycle)
        item {
            RealitySectionCard(
                tag = "m42_sec_2_cycle",
                title = "2. Autonomous Self-Development Activity (M41 Cycle #${snapshot.latestCycleNumber})",
                status = if (snapshot.latestCycleNumber > 0) RealityStatus.AUTOMATED_TEST_PASSED else RealityStatus.PLANNED
            ) {
                Text(
                    "Stage: ${snapshot.cycleStageReached.label} • Trigger: ${snapshot.cycleTriggerSource} • WorkManager 12h Scheduled: ${snapshot.workManagerPeriodicScheduled}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(snapshot.cycleSummaryHindi, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }

        // 3. Discovered Problems (M31)
        item {
            RealitySectionCard(
                tag = "m42_sec_3_problems",
                title = "3. Discovered Problems & Priorities (${snapshot.discoveredProblems.size})",
                status = RealityStatus.DISCOVERED
            ) {
                snapshot.discoveredProblems.forEach { task ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "[P${task.priorityScore}] ${task.title}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            RealityStatusBadge(task.status)
                        }
                        Text(
                            "Agent: ${task.assignedAgentTitle} • Retries ${task.retryCount}/${task.maxRetries} • ${task.evidence}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 4. Automatic Repairs (M32 Regression & Rollback)
        item {
            RealitySectionCard(
                tag = "m42_sec_4_repairs",
                title = "4. Automatic Repairs, Regression Gate & Rollback (${snapshot.automaticRepairs.size})",
                status = if (snapshot.automaticRepairs.any { it.verdictStatus == RealityStatus.AUTOMATED_TEST_PASSED }) RealityStatus.AUTOMATED_TEST_PASSED else RealityStatus.PLANNED
            ) {
                if (snapshot.automaticRepairs.isEmpty()) {
                    Text("No problem-solving runs recorded yet. Tap 'Run M41 Cycle' to execute safe reversible checks.", style = MaterialTheme.typography.bodySmall)
                } else {
                    snapshot.automaticRepairs.take(6).forEach { rep ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${rep.title} (${rep.completedStepsCount}/${rep.totalSteps} steps, ${rep.beforeMetric} -> ${rep.afterMetric}, rollback=${rep.rolledBack})",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.weight(1f)
                            )
                            RealityStatusBadge(rep.verdictStatus)
                        }
                    }
                }
            }
        }

        // 5. New Features, 18 Improvement Domains & M34 Tech Radar
        item {
            RealitySectionCard(
                tag = "m42_sec_5_improvements",
                title = "5. 18-Domain Improvement Matrix (M33) & Tech Radar (M34)",
                status = RealityStatus.IMPLEMENTED
            ) {
                Text(
                    "Strict Honesty Rule: Code/workflow edits never claim pretrained model weight learning.",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary
                )
                snapshot.improvementRecords18.take(5).forEach { imp ->
                    Text(
                        "• ${imp.domain.title} [${imp.layer.code} | weightTraining=${imp.claimsModelWeightLearning}]: ${imp.beforeValue.toInt()} -> ${imp.afterValue.toInt()}",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Text("Tech Discoveries (M34):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                snapshot.techDiscoveries.take(5).forEach { tech ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${tech.name} (${tech.license}, ₹${tech.costInr.toInt()})",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.weight(1f)
                        )
                        RealityStatusBadge(tech.status)
                    }
                }
            }
        }

        // 6. Test Results
        item {
            RealitySectionCard(
                tag = "m42_sec_6_tests",
                title = "6. Software & Automated Test Results",
                status = snapshot.automatedTestsStatus
            ) {
                Text(snapshot.automatedTestsSummary, style = MaterialTheme.typography.bodySmall)
            }
        }

        // 7. Pending Improvements & 13 SWE Agents (M36)
        item {
            RealitySectionCard(
                tag = "m42_sec_7_swe_agents",
                title = "7. Pending Improvements (${snapshot.pendingImprovementsCount}) & 13 SWE Agents (M36)",
                status = RealityStatus.CONFIGURED
            ) {
                snapshot.sweAgents13.forEach { agent ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${agent.role.number}. ${agent.role.title} (Done: ${agent.tasksCompleted}, Lock: ${agent.lockedModuleScope ?: "NONE"})",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.weight(1f)
                        )
                        RealityStatusBadge(agent.status)
                    }
                }
            }
        }

        // 8. GPU & Cloud Status
        item {
            RealitySectionCard(
                tag = "m42_sec_8_gpu_cloud",
                title = "8. GPU & Cloud Worker Readiness",
                status = snapshot.gpuDeploymentStatus
            ) {
                Text(snapshot.gpuAndCloudDetail, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("FLUX/Image: ${snapshot.actualGpuInferenceStatus.label}", style = MaterialTheme.typography.labelSmall)
                    Text("Video: ${snapshot.realVideoGenerationStatus.label}", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = onOpenTier2GpuConfig,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("m42_open_gpu_setup_button")
                ) {
                    Text("Configure TIER2_WORKER_URL & Token")
                }
            }
        }

        // 9. Android Device Acceptance
        item {
            RealitySectionCard(
                tag = "m42_sec_9_android_media",
                title = "9. Android Device Media, ExoPlayer & Gallery Reopen",
                status = snapshot.androidMediaEncodingStatus
            ) {
                Text(snapshot.androidAcceptanceDetail, style = MaterialTheme.typography.bodySmall)
                Text(
                    "Encoding=${snapshot.androidMediaEncodingStatus.label} • ExoPlayer=${snapshot.exoPlayerPlaybackStatus.label} • GalleryReopen=${snapshot.galleryExportReopenStatus.label}",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        // 10. OTT Readiness
        item {
            RealitySectionCard(
                tag = "m42_sec_10_ott",
                title = "10. OTT Live Streaming & Division Isolation",
                status = snapshot.ottLiveStreamingStatus
            ) {
                Text(snapshot.ottReadinessDetail, style = MaterialTheme.typography.bodySmall)
            }
        }

        // 11. Security Status
        item {
            RealitySectionCard(
                tag = "m42_sec_11_security",
                title = "11. Security, Privilege Guard & Secret Hygiene",
                status = snapshot.securityStatus
            ) {
                Text(snapshot.securityDetail, style = MaterialTheme.typography.bodySmall)
            }
        }

        // 12. Actual Costs & Resource Telemetry (M35)
        item {
            val res = snapshot.resourceTelemetry
            RealitySectionCard(
                tag = "m42_sec_12_costs_resources",
                title = "12. Actual Costs (₹${String.format(Locale.US, "%.2f", snapshot.actualCostsInr)} / ₹${String.format(Locale.US, "%.2f", snapshot.budgetCapInr)}) & Resources",
                status = res.status
            ) {
                Text(
                    "CPU=${res.cpuCores} cores • Heap=${res.jvmHeapUsedMb}/${res.jvmHeapMaxMb} MB • Storage Free=${res.internalStorageFreeMb} MB • Online=${res.networkOnline}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(res.fallbackRecommendation, style = MaterialTheme.typography.labelSmall)
            }
        }

        // 13. Owner Actions Required (M40 Hindi Guidance)
        item {
            RealitySectionCard(
                tag = "m42_sec_13_owner_actions",
                title = "13. Owner Actions Required (M40 Minimal-Intervention Guide)",
                status = RealityStatus.OWNER_SETUP_REQUIRED
            ) {
                snapshot.ownerActionsRequired.forEach { action ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(action.titleHindi, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            RealityStatusBadge(action.status)
                        }
                        Text("Missing: ${action.missingEnvVarsOrSecrets.joinToString()}", style = MaterialTheme.typography.labelSmall)
                        action.hindiInstructions.take(3).forEach { step ->
                            Text("• $step", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RealitySectionCard(
    tag: String,
    title: String,
    status: RealityStatus,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                RealityStatusBadge(status)
            }
            content()
        }
    }
}

@Composable
private fun RealityStatusBadge(status: RealityStatus) {
    val bg = when (status) {
        RealityStatus.LIVE_VERIFIED -> MaterialTheme.colorScheme.primaryContainer
        RealityStatus.AUTOMATED_TEST_PASSED, RealityStatus.IMPLEMENTED, RealityStatus.CONFIGURED -> MaterialTheme.colorScheme.secondaryContainer
        RealityStatus.FAILED -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val fg = when (status) {
        RealityStatus.LIVE_VERIFIED -> MaterialTheme.colorScheme.onPrimaryContainer
        RealityStatus.AUTOMATED_TEST_PASSED, RealityStatus.IMPLEMENTED, RealityStatus.CONFIGURED -> MaterialTheme.colorScheme.onSecondaryContainer
        RealityStatus.FAILED -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onTertiaryContainer
    }
    Surface(color = bg, shape = RoundedCornerShape(6.dp)) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
