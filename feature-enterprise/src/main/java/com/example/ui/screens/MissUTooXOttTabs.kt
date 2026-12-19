package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.FilterChip
import com.example.missutoox.MissUTooXDivisionSnapshot
import com.example.ott40.OttContentFormat
import com.example.supremeceo42.MissUTooXTakedownReason
import java.util.Locale

@Composable
fun MissUTooXOverviewAndDepartmentsTab(
    snapshot: MissUTooXDivisionSnapshot,
    isBusy: Boolean,
    onRunAiCeoCycle: () -> Unit,
    onToggleEmergencyStop: (Boolean) -> Unit,
    onOpenStudioRoute: (String) -> Unit
) {
    val control = snapshot.control
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("mutx_overview_list"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "MISS U TOO X AI CEO — Independent OTT Division",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = control.lastBriefingHindi,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Boundary: ${control.divisionBoundaryId} | Age Gate: ${control.ageGateMinimumYears}+ | Explicit Pornography Blocked: ${control.explicitPornographyHardBlocked} | Budget Cap: ₹${String.format(Locale.US, "%.2f", control.monthlyBudgetCapInr)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onRunAiCeoCycle,
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("mutx_run_ceo_cycle_button")
                        ) {
                            Text("Run 13-Dept AI CEO Cycle")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Stop", style = MaterialTheme.typography.labelMedium)
                            Switch(
                                checked = control.emergencyStopActive,
                                onCheckedChange = onToggleEmergencyStop,
                                modifier = Modifier.testTag("mutx_emergency_stop_switch")
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Honest Readiness Breakdown (Completed / Pending / Blocked / Unconfigured)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text("COMPLETED (${snapshot.readiness.completed.size}): ${snapshot.readiness.completed.firstOrNull().orEmpty()}", style = MaterialTheme.typography.bodySmall)
                    Text("PENDING (${snapshot.readiness.pending.size}): ${snapshot.readiness.pending.firstOrNull().orEmpty()}", style = MaterialTheme.typography.bodySmall)
                    Text("BLOCKED (${snapshot.readiness.blocked.size}): ${snapshot.readiness.blocked.firstOrNull() ?: "None"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    Text("UNCONFIGURED (${snapshot.readiness.unconfigured.size}): ${snapshot.readiness.unconfigured.joinToString(" • ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                }
            }
        }

        item {
            Text(
                text = "All 13 MISS U TOO X Departments (Reusing BIKASH AI STUDIO Engines)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        items(snapshot.departments, key = { it.code }) { dept ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${dept.number}. ${dept.titleEnglish} (${dept.titleHindi})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = dept.responsibility,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { onOpenStudioRoute(dept.reusedStudioEngineRoute) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("mutx_dept_open_${dept.number}")
                    ) {
                        Text("Open")
                    }
                }
            }
        }
    }
}

@Composable
fun MissUTooXStudioTransferAndLibraryTab(
    snapshot: MissUTooXDivisionSnapshot,
    isBusy: Boolean,
    onTransfer: (String, String, String, OttContentFormat, String, Int, String, Boolean, String, Boolean, String) -> Unit,
    onOwnerDecision: (String, Boolean) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("Midnight Monsoon Noir (18+)") }
    var concept by rememberSaveable { mutableStateOf("A prestige 18+ psychological thriller set in coastal Mumbai with verified adult performers.") }
    var genre by rememberSaveable { mutableStateOf("18+ Mature Crime Thriller") }
    var performerName by rememberSaveable { mutableStateOf("Aarav Sen (Verified Adult Performer)") }
    var performerAge by rememberSaveable { mutableStateOf("26") }
    var idRef by rememberSaveable { mutableStateOf("KYC-ADULT-2026-001") }
    var copyrightRef by rememberSaveable { mutableStateOf("BIKASH-CR-2026-MUTX01") }
    var scheduledIso by rememberSaveable { mutableStateOf("2026-12-25T18:30:00Z") }
    var consentSigned by rememberSaveable { mutableStateOf(true) }
    var copyrightVerified by rememberSaveable { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("mutx_library_list"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "BIKASH AI STUDIO → MISS U TOO X Production Transfer",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("18+ Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("mutx_input_title")
                    )
                    OutlinedTextField(
                        value = concept,
                        onValueChange = { concept = it },
                        label = { Text("Story / Mature Drama Concept (Non-Explicit)") },
                        modifier = Modifier.fillMaxWidth().testTag("mutx_input_concept")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = performerName,
                            onValueChange = { performerName = it },
                            label = { Text("Lead Performer") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = performerAge,
                            onValueChange = { performerAge = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Age (18+)") },
                            singleLine = true,
                            modifier = Modifier.weight(0.5f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = idRef,
                            onValueChange = { idRef = it },
                            label = { Text("Age ID Ref") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = copyrightRef,
                            onValueChange = { copyrightRef = it },
                            label = { Text("Copyright Ref") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = consentSigned, onCheckedChange = { consentSigned = it })
                        Text("Informed Consent Signed", style = MaterialTheme.typography.bodySmall)
                        Checkbox(checked = copyrightVerified, onCheckedChange = { copyrightVerified = it })
                        Text("Copyright Cleared", style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        onClick = {
                            onTransfer(
                                title, concept, genre, OttContentFormat.WEB_SERIES,
                                performerName, performerAge.toIntOrNull() ?: 0,
                                idRef, consentSigned, copyrightRef, copyrightVerified, scheduledIso
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("mutx_transfer_button")
                    ) {
                        Text("Produce via Studio & Transfer to MISS U TOO X (₹0.00)")
                    }
                }
            }
        }

        item {
            Text(
                text = "Isolated MISS U TOO X Library (${snapshot.contentLibrary.size} titles)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        items(snapshot.contentLibrary, key = { it.contentId }) { item ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("mutx_content_card_${item.contentId}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Status: ${item.releaseStatus} | Studio Project: ${item.sourceStudioProjectId}", style = MaterialTheme.typography.bodySmall)
                    Text("QC: ${String.format(Locale.US, "%.0f%%", item.qcScorePercent)} | Rating: ${item.maturityRating}", style = MaterialTheme.typography.labelSmall)
                    Text("Subtitles: ${item.subtitleLanguagesCsv} | Authorized Dubs: ${item.authorizedDubbingLanguagesCsv}", style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onOwnerDecision(item.contentId, true) },
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("mutx_owner_approve_${item.contentId}")
                        ) { Text("Owner Approve") }
                        OutlinedButton(
                            onClick = { onOwnerDecision(item.contentId, false) },
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Hold / Reject") }
                    }
                }
            }
        }
    }
}

@Composable
fun MissUTooXComplianceTab(
    snapshot: MissUTooXDivisionSnapshot,
    isBusy: Boolean = false,
    onSubmitTakedownReport: (contentId: String, reporterIdentifier: String, reason: MissUTooXTakedownReason, details: String) -> Unit = { _, _, _, _ -> },
    onResolveTakedownReport: (reportId: String, executeTakedown: Boolean) -> Unit = { _, _ -> },
    onCheckGeoRegionAccess: (contentId: String, regionCode: String) -> Unit = { _, _ -> }
) {
    var reportContentId by rememberSaveable { mutableStateOf(snapshot.contentLibrary.firstOrNull()?.contentId ?: "") }
    var reporterId by rememberSaveable { mutableStateOf("viewer_compliance_desk") }
    var selectedReasonCode by rememberSaveable { mutableStateOf(MissUTooXTakedownReason.NON_CONSENSUAL_LIKENESS.code) }
    var reportDetails by rememberSaveable { mutableStateOf("Request immediate safety audit and likeness verification.") }
    var geoRegionInput by rememberSaveable { mutableStateOf("IN") }

    val selectedReason = MissUTooXTakedownReason.entries.firstOrNull { it.code == selectedReasonCode }
        ?: MissUTooXTakedownReason.NON_CONSENSUAL_LIKENESS
    val targetContentId = reportContentId.ifBlank { snapshot.contentLibrary.firstOrNull()?.contentId ?: "" }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("mutx_compliance_list"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("18+ Performer Age, Informed Consent & Play Compliance Guard", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Mandatory 18+ age verification, signed informed consent SHA-256, copyright clearance, non-explicit mature cinema moderation, geo-blocking, and immediate takedown quarantine are enforced before any release.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        items(snapshot.complianceRecords, key = { it.complianceId }) { rec ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("${rec.performerName} (Age ${rec.performerAgeYears}) — ${rec.moderationVerdict}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text("ID Ref: ${rec.idVerificationReference} | Consent SHA-256: ${rec.consentDocumentSha256.take(16)}...", style = MaterialTheme.typography.bodySmall)
                    Text("Copyright: ${rec.copyrightClearanceRef} (Verified=${rec.copyrightVerified}) | ${rec.regionalComplianceSummary}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // M24: Geo-Region Access Verification
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("mutx_geo_check_card")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("M24: Geo-Blocking & Regional Legal Verification", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = targetContentId,
                        onValueChange = { reportContentId = it },
                        label = { Text("Content ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("mutx_takedown_content_input")
                    )
                    OutlinedTextField(
                        value = geoRegionInput,
                        onValueChange = { geoRegionInput = it.uppercase(Locale.US) },
                        label = { Text("Viewer ISO Region Code (e.g., IN, US, KP)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("mutx_geo_region_input")
                    )
                    OutlinedButton(
                        onClick = { onCheckGeoRegionAccess(targetContentId, geoRegionInput) },
                        enabled = !isBusy && targetContentId.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("mutx_check_geo_button")
                    ) {
                        Text("Verify Regional Streaming Access")
                    }
                }
            }
        }

        // M24: Content Reporting & Immediate Takedown Quarantine
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("mutx_takedown_card")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("M24: Abuse Reporting & Immediate Quarantine Takedown", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = reporterId,
                        onValueChange = { reporterId = it },
                        label = { Text("Reporter / Compliance Desk ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("mutx_reporter_input")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(MissUTooXTakedownReason.entries, key = { it.code }) { reason ->
                            FilterChip(
                                selected = selectedReason == reason,
                                onClick = { selectedReasonCode = reason.code },
                                label = { Text(reason.label, maxLines = 1) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("mutx_reason_${reason.code}")
                            )
                        }
                    }
                    OutlinedTextField(
                        value = reportDetails,
                        onValueChange = { reportDetails = it },
                        label = { Text("Report Details") },
                        modifier = Modifier.fillMaxWidth().testTag("mutx_takedown_details_input")
                    )
                    Button(
                        onClick = {
                            onSubmitTakedownReport(targetContentId, reporterId, selectedReason, reportDetails)
                        },
                        enabled = !isBusy && targetContentId.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("mutx_submit_takedown_button")
                    ) {
                        Text("Submit Abuse Report & Quarantine Content")
                    }
                }
            }
        }

        if (snapshot.takedownReports.isNotEmpty()) {
            item {
                Text("Takedown & Quarantine Queue (${snapshot.takedownReports.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items(snapshot.takedownReports, key = { it.reportId }) { rep ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("mutx_takedown_report_${rep.reportId}")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${rep.reasonCategory} — ${rep.status}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text("Content: ${rep.contentId} | Reporter: ${rep.reporterIdentifier}", style = MaterialTheme.typography.bodySmall)
                        Text(rep.details, style = MaterialTheme.typography.bodySmall)
                        if (rep.status == "OPEN_CONTENT_QUARANTINED") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onResolveTakedownReport(rep.reportId, true) },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("mutx_execute_takedown_${rep.reportId}")
                                ) {
                                    Text("Execute Takedown")
                                }
                                OutlinedButton(
                                    onClick = { onResolveTakedownReport(rep.reportId, false) },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("mutx_dismiss_takedown_${rep.reportId}")
                                ) {
                                    Text("Dismiss Safe")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MissUTooXSchedulerAndStreamingTab(
    snapshot: MissUTooXDivisionSnapshot,
    onOwnerDecision: (String, Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("mutx_scheduler_list"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("OTT Streaming & Automatic Release Scheduler", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Streaming CDN Status: ${snapshot.control.streamingCdnStatus}", style = MaterialTheme.typography.bodySmall)
                    Text("Adaptive Bitrate Contract: HLS/DASH 720p/1080p/4K (Local Media3 Ready; Public CDN Owner Setup Required)", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        items(snapshot.releaseSchedules, key = { it.scheduleId }) { sched ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(sched.premiereTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Premiere UTC: ${sched.scheduledUtcIso} | Status: ${sched.schedulerStatus}", style = MaterialTheme.typography.bodySmall)
                    Text("Regions: ${sched.targetRegionsCsv} | Owner Approved: ${sched.ownerApproved}", style = MaterialTheme.typography.labelSmall)
                    if (!sched.ownerApproved) {
                        Button(
                            onClick = { onOwnerDecision(sched.contentId, true) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Grant Owner Premiere Approval") }
                    }
                }
            }
        }
    }
}

@Composable
fun MissUTooXSubscribersAndRevenueTab(
    snapshot: MissUTooXDivisionSnapshot,
    isBusy: Boolean,
    onRegisterSubscriber: (String, Int, String, String) -> Unit
) {
    var userName by rememberSaveable { mutableStateOf("Rohan Verma") }
    var userAge by rememberSaveable { mutableStateOf("24") }
    var region by rememberSaveable { mutableStateOf("IN") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("mutx_revenue_list"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Independent 18+ User & Subscription Ledger", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Billing Gateway: ${snapshot.control.billingGatewayStatus} | Verified Revenue: ₹${String.format(Locale.US, "%.2f", snapshot.control.verifiedActualRevenueInr)} | Expenses: ₹${String.format(Locale.US, "%.2f", snapshot.control.verifiedActualExpensesInr)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = userName,
                            onValueChange = { userName = it },
                            label = { Text("Subscriber Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("mutx_sub_name_input")
                        )
                        OutlinedTextField(
                            value = userAge,
                            onValueChange = { userAge = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Age") },
                            singleLine = true,
                            modifier = Modifier.weight(0.45f).testTag("mutx_sub_age_input")
                        )
                    }
                    Button(
                        onClick = { onRegisterSubscriber(userName, userAge.toIntOrNull() ?: 0, "FREE_MATURE_PREVIEW", region) },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("mutx_register_sub_button")
                    ) { Text("Register 18+ Verified Member (Isolated Account)") }
                }
            }
        }
        items(snapshot.subscribers, key = { it.accountId }) { sub ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${sub.displayName} (${sub.verifiedAgeYears} yrs, ${sub.regionCode})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text("Plan: ${sub.planCode} | Status: ${sub.subscriptionStatus}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Text("Division Audit Trail (${snapshot.recentAudits.size} entries)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        items(snapshot.recentAudits.take(15), key = { it.auditId }) { audit ->
            Text(
                text = "[${audit.severity}] ${audit.departmentCode} (${audit.actor}): ${audit.summary}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
