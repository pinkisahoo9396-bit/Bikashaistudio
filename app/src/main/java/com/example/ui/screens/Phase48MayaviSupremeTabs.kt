package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.brain48.Phase48CompanyBrainUiState
import com.example.brain48.Phase48CompanyBrainViewModel
import com.example.mayavisupreme.MayaviAutonomyMode
import com.example.mayavisupreme.MayaviDigitalAgreementType
import com.example.mayavisupreme.MayaviUnifiedCommand
import com.example.ui.theme.*

/**
 * Tab 5: MAYAVI SUPREME INTELLIGENCE — 3 Autonomy Modes, 13 Unified Commands,
 * 20 Hollywood + Bollywood Super Crew Departments & Shared Production Memory.
 */
fun LazyListScope.mayaviSuperCrewTab(
    state: Phase48CompanyBrainUiState,
    onOpenRoute: (String) -> Unit,
    viewModel: Phase48CompanyBrainViewModel
) {
    item {
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.65f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("mayavi_autonomy_card")
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("MAYAVI SUPREME INTELLIGENCE • AUTONOMY CONTROL", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Upgraded Unified Central Brain (Zero Duplicate AI CEO) • Default Budget: ₹${state.mayaviControl.defaultMonthlyBudgetCapInr.toInt()} • Paid GPU Hard-Locked: ${state.mayaviControl.paidGpuHardLocked}",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MayaviAutonomyMode.entries.toList()) { mode ->
                        val selected = state.mayaviControl.autonomyMode == mode.name
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.setMayaviAutonomyMode(mode) },
                            label = { Text(mode.displayName, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("mayavi_mode_${mode.name}")
                        )
                    }
                }
                Text(state.mayaviControl.lastUnifiedReport, color = CyberCyan, fontSize = 11.sp)
            }
        }
    }

    item {
        Text("13 UNIFIED SUPREME INTELLIGENCE COMMANDS", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }

    items(MayaviUnifiedCommand.entries.toList(), key = { it.name }) { cmd ->
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, StudioCardBorder),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(cmd.displayTitle, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    Text(cmd.description, color = TextMuted, fontSize = 10.sp)
                }
                Button(
                    onClick = { viewModel.runMayaviUnifiedCommand(cmd) },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("mayavi_cmd_${cmd.name}")
                ) {
                    Text("RUN", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }
    }

    if (state.superCrewTasks.isNotEmpty()) {
        item {
            Text("ACTIVE SUPER CREW TASK GRAPH & QC REVISION LOOP (${state.superCrewTasks.size})", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        items(state.superCrewTasks.take(8), key = { it.taskId }) { task ->
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, if (task.revisionCount > 0) CyberCyan else StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${task.departmentCode} • ${task.status} • Rev=${task.revisionCount}", color = CyberCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(task.title, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("${task.honestOutputStatus}: ${task.outputArtifactNote}", color = TextSecondary, fontSize = 11.sp)
                    OutlinedButton(
                        onClick = {
                            viewModel.requestSuperCrewRevision(
                                taskId = task.taskId,
                                requestingDeptCode = "DEPT_SC_17_QC_CONTINUITY",
                                note = "QC Continuity requested lighting & frame polish before export"
                            )
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("mayavi_rev_${task.taskId}")
                    ) {
                        Text("QC Request Revision", color = CinemaGold, fontSize = 11.sp)
                    }
                }
            }
        }
    }

    item {
        Text("20 HOLLYWOOD + BOLLYWOOD SUPER CREW DEPARTMENTS (${state.superCrewDepartments.size})", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }

    items(state.superCrewDepartments, key = { it.departmentCode }) { dept ->
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth().testTag("mayavi_crew_${dept.departmentCode}")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("#${dept.crewNumber} ${dept.displayName} • ${dept.honestCapabilityStatus}", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("Engine: ${dept.mappedExistingEngine}", color = TextPrimary, fontSize = 11.sp)
                    Text("${dept.mandateSummary} • Done=${dept.completedTasksCount} Rev=${dept.revisionRequestsCount}", color = TextMuted, fontSize = 10.sp)
                }
                OutlinedButton(
                    onClick = { onOpenRoute(dept.mappedExistingRoute) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("mayavi_open_dept_${dept.crewNumber}")
                ) {
                    Text("Open", color = CyberCyan, fontSize = 11.sp)
                }
            }
        }
    }

    item {
        Text("SHARED COMPANY & PRODUCTION MEMORY (${state.sharedMemory.size})", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
    items(state.sharedMemory.take(8), key = { it.memoryId }) { mem ->
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${mem.scopeType} • v${mem.version} • ${mem.authorDepartmentCode}", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(mem.title, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(mem.contentSummary, color = TextSecondary, fontSize = 11.sp)
            }
        }
    }
}

/**
 * Tab 6: MY FAMILY – MY CINEMA – MY LEGACY (3 Modes + Consent & Rights Guard)
 * + Firebase-Connected Zero-Cost GPU Orchestration Queue.
 */
fun LazyListScope.mayaviLegacyAndGpuTab(
    state: Phase48CompanyBrainUiState,
    onOpenRoute: (String) -> Unit,
    viewModel: Phase48CompanyBrainViewModel
) {
    item {
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("mayavi_legacy_header")
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("MY FAMILY – MY CINEMA – MY LEGACY", color = CinemaGold, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Personal Cinema (own photos/camera), Family Cinema (consented family cast), and Licensed Movie Cover (strictly requires verified copyright/adaptation rights + mandatory original creator/actor/music credits — credits alone do NOT grant copyright permission).",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            viewModel.createLegacyCinemaProject(
                                title = "Owner Personal Cinema Reel",
                                cinemaMode = "PERSONAL_CINEMA",
                                captureSourceMode = "GALLERY_PHOTO_PICKER",
                                participantsCsv = "Bikash Kumar Naik (Self)",
                                allParticipantsConsented = true,
                                copyrightRightsVerified = true,
                                originalCreatorCredits = "BIKASH AI STUDIO (Original IP)",
                                originalActorCredits = "Bikash Kumar Naik",
                                originalMusicCredits = "BIKASH MUSIC ENGINE",
                                creditsOnlyDisclaimerAccepted = true
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("mayavi_create_personal_btn")
                    ) {
                        Text("+ Personal", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = { onOpenRoute("legal_mayavi_studio") },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("mayavi_open_fullbody_cam_btn")
                    ) {
                        Text("Full-Body Cam", color = CyberCyan, fontSize = 11.sp)
                    }
                }
            }
        }
    }

    items(state.legacyCinemaProjects, key = { it.legacyProjectId }) { proj ->
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, if (proj.copyrightRightsVerified && proj.allParticipantsConsented) NeonEmerald.copy(alpha = 0.5f) else KineRed.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("${proj.cinemaMode} • ${proj.captureSourceMode} • ${proj.honestRenderStatus}", color = CyberCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(proj.title, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                Text("Cast: ${proj.participantsCsv} | Consent=${proj.allParticipantsConsented} | Rights=${proj.copyrightRightsVerified}", color = TextSecondary, fontSize = 11.sp)
                Text("Credits: ${proj.originalCreatorCredits} • ${proj.originalActorCredits} • ${proj.originalMusicCredits}", color = TextMuted, fontSize = 10.sp)
            }
        }
    }

    item {
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("mayavi_gpu_header")
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("FIREBASE-CONNECTED ZERO-COST GPU ORCHESTRATION QUEUE", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Honest Architecture: Firebase provides Auth, Firestore state & job queue orchestration — Firebase is NOT the GPU itself. External free/grant GPU adapters execute compute under ₹0 cap; paid GPU is hard-locked.",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewModel.enqueueZeroCostGpuJob("STORYBOARD_IMAGE", "KAGGLE_FREE_GPU", isPaid = false, estInr = 0.0) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("mayavi_enqueue_free_gpu_btn")
                    ) {
                        Text("+ Queue Free GPU", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = { viewModel.enqueueZeroCostGpuJob("SCENE_VIDEO_GEN", "PAID_GPU_LOCKED", isPaid = true, estInr = 2500.0) },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("mayavi_test_paid_gpu_lock_btn")
                    ) {
                        Text("Test Paid Lock", color = KineRed, fontSize = 11.sp)
                    }
                }
            }
        }
    }

    items(state.gpuJobs, key = { it.jobId }) { job ->
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${job.jobCode} • ${job.queueStatus} • ${job.providerAdapterCode}", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("${job.workloadType} • Est ₹${job.estimatedCostInr.toInt()} • Retries ${job.retryCount}/${job.maxRetries}", color = TextPrimary, fontSize = 11.sp)
                    Text("${job.honestStatus}${job.lastErrorNote?.let { " | $it" } ?: ""}", color = TextMuted, fontSize = 10.sp)
                }
                OutlinedButton(
                    onClick = { viewModel.recoverGpuJob(job.jobId) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("mayavi_gpu_retry_${job.jobId}")
                ) {
                    Text("Retry", color = CyberCyan, fontSize = 11.sp)
                }
            }
        }
    }
}

/**
 * Tab 7: 10-Type Digital Agreements, Official Gmail OAuth Status (partnership.bikashaistudio@gmail.com),
 * Local PDF Draft Export, E-Signature Guard & Max-5% Equity Owner/Legal/CA Lock.
 */
fun LazyListScope.mayaviAgreementsTab(
    state: Phase48CompanyBrainUiState,
    onOpenRoute: (String) -> Unit,
    viewModel: Phase48CompanyBrainViewModel
) {
    item {
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.65f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("mayavi_agreements_header")
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("GLOBAL PARTNERSHIP & 10-TYPE DIGITAL AGREEMENT ENGINE", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Official Email: partnership.bikashaistudio@gmail.com • Gmail OAuth: PENDING_OAUTH_CONNECTION (never asks password/OTP, never marks SENT without real Gmail API) • E-Signature: PENDING_ESIGNATURE_PROVIDER • Equity Proposal capped at <=5% (Owner written approval + Legal/CA review required).",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            viewModel.prepareDigitalAgreementDraft(
                                partnerName = "Global AI Cloud Partner",
                                partnerEmail = "",
                                type = MayaviDigitalAgreementType.TECH_PARTNERSHIP,
                                equityPct = 0.0
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("mayavi_new_agreement_btn")
                    ) {
                        Text("+ Draft Agreement", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = { onOpenRoute("global_partnership_center") },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("mayavi_open_partners26_btn")
                    ) {
                        Text("Partner Desk", color = CyberCyan, fontSize = 11.sp)
                    }
                }
            }
        }
    }

    items(state.digitalAgreements, key = { it.agreementId }) { agr ->
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = BorderStroke(1.dp, if (agr.includesEquityProposal) KineRed.copy(alpha = 0.6f) else StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${agr.agreementCode} • ${agr.agreementType}", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                Text("${agr.partnerName} | Sender: ${agr.officialSenderEmail}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("Gmail: ${agr.gmailOAuthStatus} (${agr.emailDeliveryStatus}) | eSign: ${agr.eSignatureProviderStatus}", color = CyberCyan, fontSize = 10.sp)
                if (agr.includesEquityProposal) {
                    Text(
                        "EQUITY PROPOSAL: ${agr.proposedEquityPercent}% (Max 5%) • Legal/CA=${agr.legalAndCaReviewCompleted} • OwnerWritten=${agr.ownerWrittenApprovalGranted}",
                        color = KineRed,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(agr.termsSummary, color = TextSecondary, fontSize = 11.sp)
                agr.pdfDraftPath?.let { path ->
                    Text("Local PDF Draft Ready: $path", color = NeonEmerald, fontSize = 10.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { viewModel.generateAgreementPdfDraft(agr.agreementId) },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("mayavi_pdf_${agr.agreementId}")
                    ) {
                        Text("PDF Draft", color = NeonEmerald, fontSize = 10.sp)
                    }
                    OutlinedButton(
                        onClick = { viewModel.attemptOfficialGmailSend(agr.agreementId) },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("mayavi_gmail_${agr.agreementId}")
                    ) {
                        Text("Gmail OAuth", color = CyberCyan, fontSize = 10.sp)
                    }
                    OutlinedButton(
                        onClick = { viewModel.attemptFinalizeESignature(agr.agreementId) },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("mayavi_esign_${agr.agreementId}")
                    ) {
                        Text("e-Sign Gate", color = CinemaGold, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}
