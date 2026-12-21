package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.layout.width
import com.example.supremeceo42.AllInOneOrchestratorReport
import com.example.supremeceo42.AutonomousCompanyOsSnapshot
import com.example.supremeceo42.CompanyOsPillarRow
import com.example.supremeceo42.Mission69CanonicalStatus
import java.util.Locale

/**
 * Live 13-Pillar Autonomous AI Company OS Health Matrix card rendered inside the existing
 * Supreme AI CEO Dashboard (Mission 69 & Global tab). Reads directly from Room v40 snapshots
 * and enforces honest status labels with ZERO_COST_CAP visibility.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutonomousCompanyOsHealthCard(
    snapshot: AutonomousCompanyOsSnapshot?,
    isBusy: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    allInOneStatus: AllInOneOrchestratorReport? = null,
    onRunAllInOne: () -> Unit = {}
) {
    var expanded by rememberSaveable { mutableStateOf(true) }

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("company_os_health_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { expanded = !expanded }
                    .testTag("company_os_toggle_header")
            ) {
                Icon(
                    imageVector = Icons.Default.AccountTree,
                    contentDescription = "Autonomous AI Company OS 13 Pillars",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI कंपनी OS • ${snapshot?.totalPillars ?: 13} लाइव पिलर्स",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Room v${snapshot?.roomDatabaseVersion ?: 40} • ${snapshot?.budgetCapMode ?: "ZERO_COST_CAP"} • OTT आइसोलेशन सुरक्षित",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = !isBusy,
                    modifier = Modifier.testTag("company_os_refresh_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh 13-pillar Company OS health matrix",
                        modifier = Modifier.size(20.dp)
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse pillars" else "Expand pillars",
                    modifier = Modifier.size(22.dp)
                )
            }

            if (snapshot != null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompanyOsSummaryChip(
                        label = "LIVE",
                        value = "${snapshot.liveVerifiedCount}",
                        container = MaterialTheme.colorScheme.tertiaryContainer,
                        content = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    CompanyOsSummaryChip(
                        label = "AUTO TEST",
                        value = "${snapshot.automatedPassedCount}",
                        container = MaterialTheme.colorScheme.secondaryContainer,
                        content = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    CompanyOsSummaryChip(
                        label = "BLOCKED/SETUP",
                        value = "${snapshot.blockedOrSetupCount}",
                        container = MaterialTheme.colorScheme.errorContainer,
                        content = MaterialTheme.colorScheme.onErrorContainer
                    )
                    CompanyOsSummaryChip(
                        label = "खर्च कैप",
                        value = "₹${String.format(Locale.US, "%.2f", snapshot.actualCostInr)}",
                        container = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    CompanyOsSummaryChip(
                        label = "मालिक गेट",
                        value = "${snapshot.ownerPendingApprovals}",
                        container = MaterialTheme.colorScheme.surfaceContainerHighest,
                        content = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Platform isolation and zero cost guard",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = snapshot.summaryHindi,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("owner_autonomous_brain_panel")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "मालिक नियंत्रण केंद्र • ऑल-इन-वन AI सिस्टम (₹0.00)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (allInOneStatus != null) {
                        Text(
                            text = allInOneStatus.summaryHindi.ifBlank {
                                "अंतिम चक्र: ${allInOneStatus.completedCount}/${allInOneStatus.totalTasks} कार्य सफल • खर्च ₹0.00"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "खाते: मालिक=${allInOneStatus.ownerAccountStatus} • पार्टनरशिप=${allInOneStatus.partnershipAccountStatus}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "APK: ${allInOneStatus.apkBuildStatus} • डिवाइस टेस्ट: ${allInOneStatus.androidTestStatus} • सुरक्षा: ${allInOneStatus.securityStatus}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (allInOneStatus.githubCiStatusHindi.isNotBlank()) {
                            Text(
                                text = allInOneStatus.githubCiStatusHindi,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (allInOneStatus.blockersHindi.isNotBlank()) {
                            Text(
                                text = "रुकावटें: ${allInOneStatus.blockersHindi}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (allInOneStatus.ownerActionsRequiredHindi.isNotBlank()) {
                            Text(
                                text = "मालिक के कार्य: ${allInOneStatus.ownerActionsRequiredHindi}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    } else {
                        Text(
                            text = "AI हर 6 घंटे में अपने आप 14 सुरक्षित जाँचें चलाता है। अभी चलाने के लिए नीचे टैप करें।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = onRunAllInOne,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("run_all_in_one_autonomous_btn"),
                        colors = ButtonDefaults.filledTonalButtonColors()
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Run all autonomous AI studio tasks",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isBusy) "AI सिस्टम काम कर रहा है…" else "पूरा AI सिस्टम अभी चलाएं (₹0.00)",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider()
                    val pillars = snapshot?.pillars.orEmpty()
                    if (pillars.isEmpty()) {
                        Text(
                            text = "Company OS स्वास्थ्य डेटा लोड हो रहा है…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        pillars.forEach { pillar ->
                            CompanyOsPillarItemRow(pillar = pillar)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompanyOsPillarItemRow(pillar: CompanyOsPillarRow) {
    val (bg, fg) = when (pillar.status) {
        Mission69CanonicalStatus.LIVE_VERIFIED ->
            MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        Mission69CanonicalStatus.AUTOMATED_TEST_PASSED,
        Mission69CanonicalStatus.IMPLEMENTED,
        Mission69CanonicalStatus.CONFIGURED ->
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        Mission69CanonicalStatus.OWNER_SETUP_REQUIRED,
        Mission69CanonicalStatus.BLOCKED,
        Mission69CanonicalStatus.FAILED ->
            MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        Mission69CanonicalStatus.NOT_STARTED ->
            MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurfaceVariant
    }

    val statusIcon = if (pillar.status == Mission69CanonicalStatus.LIVE_VERIFIED ||
        pillar.status == Mission69CanonicalStatus.AUTOMATED_TEST_PASSED
    ) {
        Icons.Default.CheckCircle
    } else {
        Icons.Default.Warning
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("company_os_pillar_${pillar.pillarNumber}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = statusIcon,
                contentDescription = pillar.status.label,
                tint = fg,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pillar.titleHindi,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = pillar.metricSummary,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = pillar.detailHindi,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Surface(shape = RoundedCornerShape(6.dp), color = bg) {
                    Text(
                        text = pillar.status.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = fg,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompanyOsSummaryChip(
    label: String,
    value: String,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = container
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = content
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = content
            )
        }
    }
}
