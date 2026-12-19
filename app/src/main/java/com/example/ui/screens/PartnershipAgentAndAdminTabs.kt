package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.partnership26.IncomingReplyCategory
import com.example.partnership26.PartnerIntegrationStatus
import com.example.partnership26.PartnershipUiState
import com.example.partnership26.PartnershipViewModel
import com.example.ui.theme.AdyaElectricRed
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import com.example.ui.theme.ObsidianCore
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
internal fun PartnershipEmailAndAgentTab(
    uiState: PartnershipUiState,
    viewModel: PartnershipViewModel
) {
    val cfg = uiState.agentConfig
    val selected = uiState.selectedPartner
    val latestProposal = uiState.proposals.firstOrNull { it.partnerId == selected?.partnerId }

    var bizEmail by remember(cfg?.authorizedBusinessEmail) { mutableStateOf(cfg?.authorizedBusinessEmail.orEmpty()) }
    var emailBackendUrl by remember(cfg?.trustedEmailBackendUrl) { mutableStateOf(cfg?.trustedEmailBackendUrl.orEmpty()) }
    var eSignBackendUrl by remember(cfg?.trustedESignatureBackendUrl) { mutableStateOf(cfg?.trustedESignatureBackendUrl.orEmpty()) }
    var maxPerDay by remember(cfg?.maxEmailsPerDay) { mutableStateOf((cfg?.maxEmailsPerDay ?: 10).toString()) }
    var auth1 by remember(cfg?.campaignAuthEmailAccount) { mutableStateOf(cfg?.campaignAuthEmailAccount ?: false) }
    var auth2 by remember(cfg?.campaignAuthRecipientList) { mutableStateOf(cfg?.campaignAuthRecipientList ?: false) }
    var auth3 by remember(cfg?.campaignAuthProposalContent) { mutableStateOf(cfg?.campaignAuthProposalContent ?: false) }
    var auth4 by remember(cfg?.campaignAuthRevenueTerms) { mutableStateOf(cfg?.campaignAuthRevenueTerms ?: false) }
    var auth5 by remember(cfg?.campaignAuthSendingLimits) { mutableStateOf(cfg?.campaignAuthSendingLimits ?: false) }

    var recipientEmail by remember(selected?.partnerId, selected?.devRelEmail) { mutableStateOf(selected?.devRelEmail.orEmpty()) }
    var emailSubject by remember(latestProposal?.proposalId) { mutableStateOf(latestProposal?.proposalTitle ?: "BIKASH AI STUDIO Partnership Proposal") }
    var emailBody by remember(latestProposal?.proposalId) { mutableStateOf(latestProposal?.fullProposalBody ?: "Non-binding 10% revenue-sharing AI technology partnership proposal.") }
    var ownerConfirmsSend by remember(selected?.partnerId) { mutableStateOf(false) }

    var replySender by remember(selected?.partnerId) { mutableStateOf(selected?.devRelEmail.orEmpty().ifBlank { "partnerships@company.example" }) }
    var replySubject by remember { mutableStateOf("Re: Partnership Terms & Legal Clause Review") }
    var replyBody by remember { mutableStateOf("Thank you for sharing your 10% revenue share proposal. Our legal counsel would like to review clause revisions and discuss startup API credits.") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("partnership_email_agent_tab"),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "oauth_and_5point_auth") {
            PartnershipSectionCard(
                title = "Secure Gmail OAuth 2.0 Backend & 5-Point Campaign Authorization",
                subtitle = "Zero client-side secrets. All OAuth tokens remain on your trusted HTTPS backend. Status: ${cfg?.gmailOAuthStatus ?: "NOT_CONNECTED"}."
            ) {
                OutlinedTextField(value = bizEmail, onValueChange = { bizEmail = it }, label = { Text("Authorized Business Email Account") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = partnershipTextFieldColors())
                OutlinedTextField(value = emailBackendUrl, onValueChange = { emailBackendUrl = it }, label = { Text("Trusted HTTPS Email OAuth Backend URL") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = partnershipTextFieldColors())
                OutlinedTextField(value = eSignBackendUrl, onValueChange = { eSignBackendUrl = it }, label = { Text("Trusted HTTPS Verified E-Signature Backend URL") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = partnershipTextFieldColors())
                OutlinedTextField(value = maxPerDay, onValueChange = { maxPerDay = it }, label = { Text("Anti-Spam Daily Sending Limit (1–50)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = partnershipTextFieldColors())

                Text("5-Point Pre-Campaign Owner Authorization Gate:", color = NeonGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                AuthCheckRow("1. Business email account verified", auth1) { auth1 = it }
                AuthCheckRow("2. Official recipient list verified (zero invented emails)", auth2) { auth2 = it }
                AuthCheckRow("3. Proposal content reviewed & approved", auth3) { auth3 = it }
                AuthCheckRow("4. 10% revenue-sharing terms marked PROPOSAL ONLY", auth4) { auth4 = it }
                AuthCheckRow("5. Daily anti-spam sending limits approved", auth5) { auth5 = it }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val cap = maxPerDay.toIntOrNull() ?: 10
                            viewModel.saveBackendAndCampaignAuth(bizEmail, emailBackendUrl, eSignBackendUrl, cap, cap, auth1, auth2, auth3, auth4, auth5)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("save_campaign_auth_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = ObsidianCore)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Auth", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { viewModel.syncInboxNow() },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("sync_inbox_button"),
                        border = BorderStroke(1.dp, CyberCyan)
                    ) {
                        Icon(Icons.Default.Sync, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sync Inbox", color = CyberCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        if (selected != null) {
            item(key = "outbound_email_composer") {
                PartnershipSectionCard(
                    title = "Email & Proposal Submission Center • ${selected.companyName}",
                    subtitle = "Honestly reports EMAIL NOT CONFIGURED if no HTTPS OAuth backend is connected. Never fabricates delivery."
                ) {
                    OutlinedTextField(value = recipientEmail, onValueChange = { recipientEmail = it }, label = { Text("Verified Recipient Email") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = partnershipTextFieldColors())
                    OutlinedTextField(value = emailSubject, onValueChange = { emailSubject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = partnershipTextFieldColors())
                    OutlinedTextField(value = emailBody, onValueChange = { emailBody = it }, label = { Text("Proposal Email Body") }, minLines = 3, modifier = Modifier.fillMaxWidth(), colors = partnershipTextFieldColors())
                    AuthCheckRow("Owner confirms sending this email to ${selected.companyName}", ownerConfirmsSend) { ownerConfirmsSend = it }
                    Button(
                        onClick = {
                            viewModel.sendPartnerEmail(selected.partnerId, latestProposal?.proposalId, recipientEmail, emailSubject, emailBody, latestProposal?.pdfFilePath, ownerConfirmsSend)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("send_partner_email_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = ObsidianCore)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Send via Authorized Backend", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            item(key = "incoming_reply_classifier_card") {
                PartnershipSectionCard(
                    title = "Incoming Reply Classifier (8 Categories) & Negotiation Intelligence",
                    subtitle = "Categories 1–3: routine auto-reply eligible. Categories 4–8 (Meetings, Pricing, Revenue Share, Legal Redlines, Contract Acceptance): MANDATORY Owner Approval."
                ) {
                    OutlinedTextField(value = replySender, onValueChange = { replySender = it }, label = { Text("Partner Reply Sender Email") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = partnershipTextFieldColors())
                    OutlinedTextField(value = replySubject, onValueChange = { replySubject = it }, label = { Text("Partner Reply Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = partnershipTextFieldColors())
                    OutlinedTextField(value = replyBody, onValueChange = { replyBody = it }, label = { Text("Partner Reply Body (Logged from Official Email)") }, minLines = 3, modifier = Modifier.fillMaxWidth(), colors = partnershipTextFieldColors())
                    Button(
                        onClick = { viewModel.logAndClassifyIncomingReply(selected.partnerId, replySender, replySubject, replyBody) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("classify_incoming_reply_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = ObsidianCore)
                    ) {
                        Icon(Icons.Default.MarkEmailRead, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Classify Reply & Generate Negotiation Strategy", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        if (uiState.messages.isNotEmpty()) {
            item(key = "message_ledger_card") {
                PartnershipSectionCard(title = "Communication Ledger & Pending Owner Approvals (${uiState.messages.size})") {
                    uiState.messages.take(12).forEach { msg ->
                        val cat = IncomingReplyCategory.fromStored(msg.replyCategory)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = CharcoalElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (msg.requiresOwnerApproval && !msg.ownerApproved) NeonAmber else CharcoalBorder)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("[${msg.direction}] ${msg.companyName}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    PartnershipStatusPill(msg.deliveryStatus, if (msg.requiresOwnerApproval && !msg.ownerApproved) NeonAmber else CyberCyan)
                                }
                                Text(msg.subject, color = TextSecondary, fontSize = 11.sp)
                                if (cat != null) {
                                    Text("Category: ${cat.displayLabel} | Sentiment: ${msg.sentiment ?: "NEUTRAL"}", color = NeonGold, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                }
                                if (!msg.aiNegotiationStrategy.isNullOrBlank()) {
                                    Text("AI Strategy: ${msg.aiNegotiationStrategy}", color = TextMuted, fontSize = 10.sp)
                                }
                                val recommendedReply = msg.aiRecommendedReply
                                if (msg.requiresOwnerApproval && !msg.ownerApproved && !recommendedReply.isNullOrBlank()) {
                                    Button(
                                        onClick = { viewModel.approveAndSendPendingReply(msg.messageId, recommendedReply) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("approve_pending_reply_${msg.messageId}"),
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonAmber, contentColor = ObsidianCore)
                                    ) {
                                        Text("Owner Approve & Send Reply", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (uiState.followUps.isNotEmpty()) {
            item(key = "follow_up_schedule_card") {
                PartnershipSectionCard(title = "Autonomous Follow-Up Schedule (+5 & +7 Business Days)") {
                    uiState.followUps.take(10).forEach { fu ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${fu.companyName} • Follow-Up #${fu.sequenceNumber}", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            PartnershipStatusPill(fu.status, if (fu.status.startsWith("STOPPED")) NeonAmber else CyberCyan)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PartnershipApiAndAdminTab(
    uiState: PartnershipUiState,
    viewModel: PartnershipViewModel
) {
    val selected = uiState.selectedPartner
    var selectedStatus by remember(selected?.partnerId, selected?.integrationStatus) {
        mutableStateOf(PartnerIntegrationStatus.fromStored(selected?.integrationStatus ?: PartnerIntegrationStatus.API_NOT_CONFIGURED.name))
    }
    var backendRef by remember(selected?.partnerId, selected?.backendConfigRef) { mutableStateOf(selected?.backendConfigRef.orEmpty()) }
    var sponsoredUsd by remember(selected?.partnerId, selected?.sponsoredCreditsUsd) { mutableStateOf((selected?.sponsoredCreditsUsd ?: 0.0).toString()) }
    var usedUsd by remember(selected?.partnerId, selected?.usedCreditsUsd) { mutableStateOf((selected?.usedCreditsUsd ?: 0.0).toString()) }
    var quotaSummary by remember(selected?.partnerId, selected?.quotaSummary) { mutableStateOf(selected?.quotaSummary.orEmpty()) }
    var rateLimits by remember(selected?.partnerId, selected?.rateLimitSummary) { mutableStateOf(selected?.rateLimitSummary.orEmpty()) }
    var apiHealth by remember(selected?.partnerId, selected?.apiHealthStatus) { mutableStateOf(selected?.apiHealthStatus.orEmpty()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("partnership_admin_tab"),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (selected != null) {
            item(key = "api_partner_integration_manager") {
                PartnershipSectionCard(
                    title = "API Partner Integration Manager • ${selected.companyName}",
                    subtitle = "Server-side backend reference ONLY — raw API keys are blocked. LIVE VERIFIED requires Admin approval."
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PartnerIntegrationStatus.entries.forEach { st ->
                            FilterChip(
                                selected = selectedStatus == st,
                                onClick = { selectedStatus = st },
                                modifier = Modifier.heightIn(min = 48.dp),
                                label = { Text(st.displayLabel, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonGold, selectedLabelColor = ObsidianCore, containerColor = CharcoalElevated, labelColor = TextPrimary)
                            )
                        }
                    }
                    OutlinedTextField(value = backendRef, onValueChange = { backendRef = it }, label = { Text("Server-Side Backend Config Reference (NOT raw API key)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = partnershipTextFieldColors())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = sponsoredUsd, onValueChange = { sponsoredUsd = it }, label = { Text("Sponsored Credits ($)") }, singleLine = true, modifier = Modifier.weight(1f), colors = partnershipTextFieldColors())
                        OutlinedTextField(value = usedUsd, onValueChange = { usedUsd = it }, label = { Text("Used Credits ($)") }, singleLine = true, modifier = Modifier.weight(1f), colors = partnershipTextFieldColors())
                    }
                    OutlinedTextField(value = quotaSummary, onValueChange = { quotaSummary = it }, label = { Text("Usage Quotas") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = partnershipTextFieldColors())
                    OutlinedTextField(value = rateLimits, onValueChange = { rateLimits = it }, label = { Text("Rate Limits") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = partnershipTextFieldColors())
                    OutlinedTextField(value = apiHealth, onValueChange = { apiHealth = it }, label = { Text("API Health Status") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = partnershipTextFieldColors())
                    Button(
                        onClick = {
                            viewModel.updatePartnerApiIntegration(selected.partnerId, selectedStatus, backendRef, sponsoredUsd.toDoubleOrNull() ?: 0.0, usedUsd.toDoubleOrNull() ?: 0.0, quotaSummary, rateLimits, apiHealth)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("save_partner_integration_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = ObsidianCore)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Partner API Configuration", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        item(key = "admin_control_center") {
            PartnershipSectionCard(
                title = "Admin Control Center • Proposal Decisions (${uiState.proposals.size})",
                subtitle = "Approve or reject proposals, update status, and halt follow-ups on rejected items."
            ) {
                if (uiState.proposals.isEmpty()) {
                    Text("No proposals created yet. Generate a proposal in the Partners & Proposals tab.", color = TextSecondary, fontSize = 12.sp)
                } else {
                    uiState.proposals.forEach { prop ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = CharcoalElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CharcoalBorder)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${prop.companyName} (v${prop.versionNumber})", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    PartnershipStatusPill(prop.status, NeonGold)
                                }
                                Text("Proposed Share: ${prop.proposedRevenueSharePercent}%", color = TextSecondary, fontSize = 11.sp)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { viewModel.adminDecideProposal(prop.proposalId, approve = true) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("admin_approve_proposal_${prop.proposalId}"),
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = ObsidianCore)
                                    ) {
                                        Text("Approve", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.adminDecideProposal(prop.proposalId, approve = false) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("admin_reject_proposal_${prop.proposalId}"),
                                        border = BorderStroke(1.dp, AdyaElectricRed)
                                    ) {
                                        Text("Reject", color = AdyaElectricRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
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
internal fun PartnershipAuditLogTab(uiState: PartnershipUiState) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("partnership_audit_tab"),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "audit_header") {
            PartnershipSectionCard(
                title = "Immutable Partnership & Agent Activity Audit Log (${uiState.auditLogs.size})",
                subtitle = "Every partner discovery, proposal, PDF export, safety block, reply classification & owner decision."
            ) {
                Text("All autonomous actions are recorded with actor, severity, and timestamp.", color = TextSecondary, fontSize = 11.sp)
            }
        }
        items(uiState.auditLogs.size, key = { idx -> uiState.auditLogs[idx].logId }) { idx ->
            val log = uiState.auditLogs[idx]
            val color = when (log.severity) {
                "SECURITY_BLOCK" -> AdyaElectricRed
                "APPROVAL_REQUIRED" -> NeonAmber
                "WARNING" -> NeonGold
                else -> CyberCyan
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = CharcoalElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${log.actor} • ${log.actionType}", color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        PartnershipStatusPill(log.severity, color)
                    }
                    Text(log.summary, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    if (log.details.isNotBlank()) {
                        Text(log.details, color = TextMuted, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthCheckRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, color = TextPrimary, fontSize = 11.sp)
    }
}
