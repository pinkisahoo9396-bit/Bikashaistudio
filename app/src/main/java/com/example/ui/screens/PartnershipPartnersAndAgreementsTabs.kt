package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.partnership26.AgreementStatus
import com.example.partnership26.DRAFT_NON_BINDING_WATERMARK
import com.example.partnership26.PartnerCategory
import com.example.partnership26.PartnerContactStatus
import com.example.partnership26.PartnershipSecurityValidator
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
internal fun PartnershipPartnersAndProposalsTab(
    uiState: PartnershipUiState,
    viewModel: PartnershipViewModel
) {
    val context = LocalContext.current
    val selected = uiState.selectedPartner

    var devEmail by remember(selected?.partnerId, selected?.devRelEmail) { mutableStateOf(selected?.devRelEmail.orEmpty()) }
    var bizContact by remember(selected?.partnerId, selected?.businessDevContact) { mutableStateOf(selected?.businessDevContact.orEmpty()) }
    var notes by remember(selected?.partnerId, selected?.notes) { mutableStateOf(selected?.notes.orEmpty()) }
    var optedOut by remember(selected?.partnerId, selected?.isOptedOut) { mutableStateOf(selected?.isOptedOut ?: false) }
    var revenueShareText by remember(selected?.partnerId) { mutableStateOf("10.0") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("partnership_partners_tab"),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "partner_category_filter") {
            PartnershipSectionCard(
                title = "Verified AI Partner Discovery Directory (${uiState.partners.size} Companies)",
                subtitle = "Official public websites, startup/developer programs & submission portals. Zero invented email addresses."
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.selectedCategoryFilter == null,
                        onClick = { viewModel.setCategoryFilter(null) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        label = { Text("All (${uiState.partners.size})", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonGold, selectedLabelColor = ObsidianCore, containerColor = CharcoalElevated, labelColor = TextPrimary)
                    )
                    PartnerCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = uiState.selectedCategoryFilter == cat,
                            onClick = { viewModel.setCategoryFilter(cat) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            label = { Text(cat.displayName, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CyberCyan, selectedLabelColor = ObsidianCore, containerColor = CharcoalElevated, labelColor = TextPrimary)
                        )
                    }
                }

                uiState.filteredPartners.forEach { partner ->
                    val isSelected = partner.partnerId == selected?.partnerId
                    Surface(
                        onClick = { viewModel.selectPartner(partner.partnerId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("partner_select_${partner.partnerId}"),
                        color = if (isSelected) NeonGold.copy(alpha = 0.14f) else CharcoalElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (isSelected) NeonGold else CharcoalBorder)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(partner.companyName, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                PartnershipStatusPill(PartnerContactStatus.fromStored(partner.contactStatus).displayLabel, if (partner.isOptedOut) AdyaElectricRed else CyberCyan)
                            }
                            Text("Portal: ${partner.officialPartnershipPageUrl}", color = TextSecondary, fontSize = 11.sp)
                            Text(
                                text = if (partner.devRelEmail.isBlank()) "Verified Email: Not entered yet (use official portal or enter confirmed contact)" else "Verified Email: ${partner.devRelEmail}",
                                color = if (partner.devRelEmail.isBlank()) NeonAmber else NeonEmerald,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }

        if (selected != null) {
            item(key = "partner_contact_center") {
                PartnershipSectionCard(
                    title = "Company Contact Center • ${selected.companyName}",
                    subtitle = "Store verified partner contacts, open official HTTPS portals, or mark opt-out / unsubscribe."
                ) {
                    Text("Website: ${selected.officialWebsiteUrl}", color = TextSecondary, fontSize = 11.sp)
                    Text("Startup Program: ${selected.startupProgramUrl}", color = TextSecondary, fontSize = 11.sp)
                    Text("Developer Docs: ${selected.developerProgramUrl}", color = TextSecondary, fontSize = 11.sp)

                    OutlinedTextField(
                        value = devEmail,
                        onValueChange = { devEmail = it },
                        label = { Text("Verified Partner / DevRel Email (leave blank if unconfirmed)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("partner_email_input"),
                        colors = partnershipTextFieldColors()
                    )
                    OutlinedTextField(
                        value = bizContact,
                        onValueChange = { bizContact = it },
                        label = { Text("Business Dev / Representative Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = partnershipTextFieldColors()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Partnership Notes") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        colors = partnershipTextFieldColors()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Opted-Out / Do Not Contact", color = if (optedOut) AdyaElectricRed else TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Switch(
                            checked = optedOut,
                            onCheckedChange = { optedOut = it },
                            modifier = Modifier.testTag("partner_opt_out_switch")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.updatePartnerContacts(
                                    selected.partnerId,
                                    selected.officialWebsiteUrl,
                                    selected.officialPartnershipPageUrl,
                                    selected.officialSubmissionUrl,
                                    devEmail,
                                    bizContact,
                                    optedOut,
                                    notes
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("partner_save_contacts_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = ObsidianCore)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save Contacts", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val uri = PartnershipSecurityValidator.validateSafeBrowserIntentUri(selected.officialSubmissionUrl)
                                if (uri != null) {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("partner_open_submission_button"),
                            border = BorderStroke(1.dp, CyberCyan)
                        ) {
                            Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Official Portal", color = CyberCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item(key = "proposal_generator_card") {
                val partnerProposals = uiState.proposals.filter { it.partnerId == selected.partnerId }
                PartnershipSectionCard(
                    title = "10% Revenue-Sharing Proposal Generator • ${selected.companyName}",
                    subtitle = "Generates personalized non-binding proposal PDFs requesting sponsored API credits, developer access & technical support."
                ) {
                    OutlinedTextField(
                        value = revenueShareText,
                        onValueChange = { revenueShareText = it },
                        label = { Text("Proposed Revenue Share % (Default 10.0% — Proposal Only)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = partnershipTextFieldColors()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val pct = revenueShareText.toDoubleOrNull() ?: 10.0
                                viewModel.generateProposal(selected.partnerId, pct, "BIKASH AI STUDIO Founder", uiState.agentConfig?.authorizedBusinessEmail.orEmpty())
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("generate_proposal_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = ObsidianCore)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Generate Proposal", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { viewModel.exportNegotiationSummaryPdf(selected.partnerId) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("export_negotiation_summary_pdf_button"),
                            border = BorderStroke(1.dp, NeonGold)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = NeonGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Summary PDF", color = NeonGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    partnerProposals.forEach { prop ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("proposal_card_${prop.proposalId}"),
                            color = CharcoalElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CharcoalBorder)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("v${prop.versionNumber} • ${prop.proposalTitle}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    PartnershipStatusPill(prop.status, NeonGold)
                                }
                                Text(prop.negotiationTermsSection, color = TextMuted, fontSize = 10.sp)
                                if (!prop.pdfFilePath.isNullOrBlank()) {
                                    Text("PDF Ready: ${prop.pdfFilePath}", color = NeonEmerald, fontSize = 10.sp)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { viewModel.exportProposalPdf(prop.proposalId) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("export_proposal_pdf_button"),
                                        border = BorderStroke(1.dp, CyberCyan)
                                    ) {
                                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Export PDF", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.createAgreementDraft(selected.partnerId, prop.proposalId, prop.proposedRevenueSharePercent, prop.ownerContactName, selected.businessDevContact)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("create_agreement_from_proposal_button"),
                                        border = BorderStroke(1.dp, NeonGold)
                                    ) {
                                        Icon(Icons.Default.Description, contentDescription = null, tint = NeonGold, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Draft Agreement", color = NeonGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
internal fun PartnershipDigitalAgreementsTab(
    uiState: PartnershipUiState,
    viewModel: PartnershipViewModel
) {
    val selected = uiState.selectedPartner
    val partnerAgreements = remember(uiState.agreements, selected?.partnerId) {
        uiState.agreements.filter { it.partnerId == selected?.partnerId }
    }
    val activeAgreement = partnerAgreements.firstOrNull()

    var studioSignatory by remember(activeAgreement?.agreementId) { mutableStateOf(activeAgreement?.studioSignatoryName.orEmpty().ifBlank { "BIKASH AI STUDIO Founder" }) }
    var partnerRep by remember(activeAgreement?.agreementId) { mutableStateOf(activeAgreement?.partnerRepresentativeName.orEmpty().ifBlank { selected?.businessDevContact.orEmpty() }) }
    var partnerEmail by remember(activeAgreement?.agreementId, selected?.devRelEmail) { mutableStateOf(selected?.devRelEmail.orEmpty()) }
    var sharePercent by remember(activeAgreement?.agreementId) { mutableStateOf(activeAgreement?.revenueSharePercent?.toString() ?: "10.0") }
    var clauseC by remember(activeAgreement?.agreementId) { mutableStateOf(activeAgreement?.clauseCRevenueSharing.orEmpty()) }
    var clauseD by remember(activeAgreement?.agreementId) { mutableStateOf(activeAgreement?.clauseDApiAccess.orEmpty()) }
    var clauseI by remember(activeAgreement?.agreementId) { mutableStateOf(activeAgreement?.clauseIPaymentReporting.orEmpty()) }
    var clauseJ by remember(activeAgreement?.agreementId) { mutableStateOf(activeAgreement?.clauseJTermination.orEmpty()) }
    var summary by remember(activeAgreement?.agreementId) { mutableStateOf(activeAgreement?.negotiationSummary.orEmpty()) }
    var ownerAuthorizesESign by remember(activeAgreement?.agreementId) { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("partnership_agreements_tab"),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "agreement_header_card") {
            PartnershipSectionCard(
                title = "Digital Partnership Agreement Builder (Clauses A–K)",
                subtitle = "$DRAFT_NON_BINDING_WATERMARK • Full version history & verified e-signature boundary."
            ) {
                Text("Selected Partner: ${selected?.companyName ?: "None"}", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                if (selected != null) {
                    Button(
                        onClick = {
                            viewModel.createAgreementDraft(selected.partnerId, null, sharePercent.toDoubleOrNull() ?: 10.0, studioSignatory, partnerRep)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("create_new_agreement_version_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = ObsidianCore)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create New Draft Agreement Version (Clauses A–K)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        if (activeAgreement != null) {
            item(key = "active_agreement_editor") {
                PartnershipSectionCard(
                    title = "Agreement v${activeAgreement.versionNumber} • ${activeAgreement.companyName}",
                    subtitle = "Status: ${AgreementStatus.fromStored(activeAgreement.status).displayLabel} | Legally Verified: ${activeAgreement.isLegallyBindingVerified}"
                ) {
                    Surface(
                        color = (if (activeAgreement.isLegallyBindingVerified) NeonEmerald else NeonAmber).copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (activeAgreement.isLegallyBindingVerified) NeonEmerald else NeonAmber),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (activeAgreement.isLegallyBindingVerified) {
                                "SIGNED & VERIFIED via ${activeAgreement.eSignatureProviderName} (Envelope: ${activeAgreement.eSignatureEnvelopeId})"
                            } else {
                                "$DRAFT_NON_BINDING_WATERMARK — Typed names or unsigned PDFs are NEVER treated as legally verified signatures."
                            },
                            color = if (activeAgreement.isLegallyBindingVerified) NeonEmerald else NeonAmber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    Text("A. Parties: ${activeAgreement.clauseAParties}", color = TextSecondary, fontSize = 11.sp)
                    Text("B. Purpose: ${activeAgreement.clauseBPurpose}", color = TextSecondary, fontSize = 11.sp)
                    Text("E. API Usage: ${activeAgreement.clauseEApiUsage}", color = TextSecondary, fontSize = 11.sp)
                    Text("F. Intellectual Property: ${activeAgreement.clauseFIntellectualProperty}", color = TextSecondary, fontSize = 11.sp)
                    Text("G. Data Protection: ${activeAgreement.clauseGDataProtection}", color = TextSecondary, fontSize = 11.sp)
                    Text("H. Security: ${activeAgreement.clauseHSecurity}", color = CyberCyan, fontSize = 11.sp)
                    Text("K. Legal Acceptance: ${activeAgreement.clauseKLegalAcceptance}", color = NeonAmber, fontSize = 11.sp)

                    OutlinedTextField(
                        value = sharePercent,
                        onValueChange = { sharePercent = it },
                        label = { Text("Proposed Revenue Share % (Editable Draft)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = partnershipTextFieldColors()
                    )
                    OutlinedTextField(
                        value = clauseC,
                        onValueChange = { clauseC = it },
                        label = { Text("Clause C – Revenue Sharing (Editable)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        colors = partnershipTextFieldColors()
                    )
                    OutlinedTextField(
                        value = clauseD,
                        onValueChange = { clauseD = it },
                        label = { Text("Clause D – API Access & Sponsorship (Editable)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        colors = partnershipTextFieldColors()
                    )
                    OutlinedTextField(
                        value = clauseI,
                        onValueChange = { clauseI = it },
                        label = { Text("Clause I – Payment & Reporting (Editable)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        colors = partnershipTextFieldColors()
                    )
                    OutlinedTextField(
                        value = clauseJ,
                        onValueChange = { clauseJ = it },
                        label = { Text("Clause J – Termination (Editable)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        colors = partnershipTextFieldColors()
                    )
                    OutlinedTextField(
                        value = studioSignatory,
                        onValueChange = { studioSignatory = it },
                        label = { Text("BIKASH AI STUDIO Signatory Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("agreement_studio_signatory_input"),
                        colors = partnershipTextFieldColors()
                    )
                    OutlinedTextField(
                        value = partnerRep,
                        onValueChange = { partnerRep = it },
                        label = { Text("Partner Representative Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("agreement_partner_rep_input"),
                        colors = partnershipTextFieldColors()
                    )
                    OutlinedTextField(
                        value = partnerEmail,
                        onValueChange = { partnerEmail = it },
                        label = { Text("Partner Authorized Signatory Email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = partnershipTextFieldColors()
                    )
                    OutlinedTextField(
                        value = summary,
                        onValueChange = { summary = it },
                        label = { Text("Negotiation Summary Notes") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        colors = partnershipTextFieldColors()
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                viewModel.updateEditableAgreement(
                                    activeAgreement.agreementId,
                                    sharePercent.toDoubleOrNull() ?: 10.0,
                                    clauseC, clauseD, clauseI, clauseJ, studioSignatory, partnerRep, summary
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("save_agreement_draft_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = ObsidianCore)
                        ) {
                            Text("Save Draft", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { viewModel.exportAgreementPdf(activeAgreement.agreementId) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("export_agreement_pdf_button"),
                            border = BorderStroke(1.dp, CyberCyan)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export PDF", color = CyberCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = ownerAuthorizesESign,
                            onCheckedChange = { ownerAuthorizesESign = it },
                            modifier = Modifier.testTag("agreement_owner_esign_checkbox")
                        )
                        Text(
                            text = "Owner explicitly authorizes submitting Agreement v${activeAgreement.versionNumber} to an authorized verified e-signature provider.",
                            color = TextPrimary,
                            fontSize = 11.sp
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.submitForVerifiedESignature(activeAgreement.agreementId, ownerAuthorizesESign, partnerEmail)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("submit_verified_esign_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = ObsidianCore)
                    ) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Submit for Verified E-Signature", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        if (partnerAgreements.size > 1) {
            item(key = "agreement_version_history") {
                PartnershipSectionCard(title = "Agreement Version History (${partnerAgreements.size} Versions)") {
                    partnerAgreements.forEach { ver ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("v${ver.versionNumber} • ${ver.revenueSharePercent}% share", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            PartnershipStatusPill(ver.status, if (ver.isLegallyBindingVerified) NeonEmerald else TextSecondary)
                        }
                    }
                }
            }
        }
    }
}
