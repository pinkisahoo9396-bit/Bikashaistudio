package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qa57.Phase57HonestStatus
import com.example.qa57.Phase58AcceptanceCategory
import com.example.qa57.Phase58BlockerControlSnapshot
import com.example.qa57.Phase58BlockerRecord
import com.example.qa57.Phase58MovieAcceptanceItem
import com.example.tier3.setup.LiveGpuInferenceVerificationResult
import com.example.tier3.setup.OwnerSetupAssistantSnapshot
import java.util.Locale

/**
 * PHASE 58.2 — AI CEO BLOCKER CONTROL CENTER TAB
 * Integrated directly into the existing Supreme AI CEO dashboard (Phase42SupremeAiCeoScreen).
 * Displays all prioritized blockers with all 9 mandatory governance fields,
 * the AI CEO's auto-prioritized legal ₹0.00 action plan, and the honest 11-stage movie acceptance matrix.
 */
@Composable
fun Ceo42BlockerControlCenterTab(
    snapshot: Phase58BlockerControlSnapshot?,
    isBusy: Boolean,
    onRefreshBlockers: () -> Unit,
    ownerSetup311: OwnerSetupAssistantSnapshot? = null,
    ownerSetup311LastInference: LiveGpuInferenceVerificationResult? = null,
    onAutoPrepareSetup311: () -> Unit = {},
    onProbeFreeGpu311: () -> Unit = {},
    onVerifyRealInference311: () -> Unit = {},
    onOpenTier2GpuConfig: () -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ceo42_blocker_control_center"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ceo42_blocker_hero_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ReportProblem,
                            contentDescription = "AI CEO Blocker Control Center",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "AI CEO Blocker Control Center (Phase 58.2)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (snapshot != null) {
                        val pctText = String.format(Locale.US, "%.1f%%", snapshot.overallCompletionPercent)
                        Text(
                            text = "Honest Verified Completion: $pctText • Active Blockers: ${snapshot.activeBlockerCount} • Resolved: ${snapshot.resolvedCount} • Budget: ₹${String.format(Locale.US, "%.2f", snapshot.actualCostInr)} / ₹${String.format(Locale.US, "%.2f", snapshot.budgetLimitInr)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        LinearProgressIndicator(
                            progress = { (snapshot.overallCompletionPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = snapshot.completionFormulaExplanation,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Environment: ${snapshot.runtimeEnvironment} • Verified UTC: ${snapshot.generatedAtIso}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = onRefreshBlockers,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("ceo42_refresh_blockers_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Re-verify all blockers",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Re-Verify Blockers & Refresh ₹0.00 Action Plan")
                    }
                }
            }
        }

        if (snapshot != null && snapshot.nextZeroCostActionPlan.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ceo42_zero_cost_action_plan"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.RocketLaunch,
                                contentDescription = "Next Legal Zero-Cost Action Plan",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "AI CEO Auto-Prioritized Next Legal ₹0.00 Action Plan",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        snapshot.nextZeroCostActionPlan.forEach { step ->
                            Text(
                                text = "• $step",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }

        item(key = "tier311_owner_setup_assistant") {
            Ceo42OwnerSetup311Panel(
                snapshot = ownerSetup311,
                lastInferenceResult = ownerSetup311LastInference,
                isBusy = isBusy,
                onAutoPrepareSafeSetup = onAutoPrepareSetup311,
                onProbeFreeGpuWorker = onProbeFreeGpu311,
                onVerifyRealInference = onVerifyRealInference311,
                onOpenTier2GpuConfig = onOpenTier2GpuConfig
            )
        }

        if (snapshot != null) {
            item {
                Text(
                    text = "Prioritized Blockers & Governance Registry (${snapshot.blockers.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items(snapshot.blockers, key = { it.id }) { blocker ->
                BlockerGovernanceCard(blocker)
            }

            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Real Movie Production Acceptance Matrix (11 Stages)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items(snapshot.movieAcceptanceMatrix, key = { "stage_${it.stageNumber}" }) { stage ->
                MovieAcceptanceStageCard(stage)
            }
        }
    }
}

@Composable
private fun BlockerGovernanceCard(blocker: Phase58BlockerRecord) {
    val badgeColor = when (blocker.currentStatus) {
        Phase57HonestStatus.PASS, Phase57HonestStatus.LIVE_VERIFIED -> MaterialTheme.colorScheme.primaryContainer
        Phase57HonestStatus.FAIL -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val badgeTextColor = when (blocker.currentStatus) {
        Phase57HonestStatus.PASS, Phase57HonestStatus.LIVE_VERIFIED -> MaterialTheme.colorScheme.onPrimaryContainer
        Phase57HonestStatus.FAIL -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onTertiaryContainer
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ceo42_blocker_card_${blocker.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "P${blocker.priorityRank} • ${blocker.blockerName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(color = badgeColor, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = blocker.currentStatus.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeTextColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Text("Department: ${blocker.responsibleDepartment}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text("Technical Cause: ${blocker.technicalCause}", style = MaterialTheme.typography.bodySmall)
            Text("Required Owner Action: ${blocker.requiredOwnerAction}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            Text("Resource Requirement: ${blocker.estimatedResourceRequirement}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Zero-Cost Alternative: ${blocker.zeroCostAlternative}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Evidence: ${blocker.evidenceLink} • Verified: ${blocker.lastVerificationTimestampIso}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MovieAcceptanceStageCard(stage: Phase58MovieAcceptanceItem) {
    val isLive = stage.category == Phase58AcceptanceCategory.LIVE_PROVIDER_VERIFIED ||
        stage.category == Phase58AcceptanceCategory.PHYSICAL_DEVICE_VERIFIED
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ceo42_acceptance_stage_${stage.stageNumber}"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isLive) Icons.Default.Verified else Icons.Default.CheckCircle,
                        contentDescription = stage.featureName,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${stage.stageNumber}. ${stage.featureName}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = stage.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text("Evidence: ${stage.verifiedEvidence}", style = MaterialTheme.typography.bodySmall)
            Text("Next: ${stage.blockerOrNextStep}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
