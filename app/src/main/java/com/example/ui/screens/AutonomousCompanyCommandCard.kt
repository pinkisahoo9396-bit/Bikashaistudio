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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.companyos.AgreementType
import com.example.companyos.AutonomousAdPolicyGuard
import com.example.companyos.AutonomousCompanyOrchestrator
import com.example.companyos.CommunicationAndAgreementEngine
import com.example.companyos.Company18Department
import com.example.companyos.CompanyAiDepartment
import com.example.companyos.CompanyReadinessStatus
import com.example.companyos.MeetingLanguage
import com.example.companyos.OwnerReservedDecisionType
import com.example.supremeceo42.AllInOneAutonomousOrchestratorWorker
import com.example.util.CinemaFirebaseInitializer

/**
 * Interactive Autonomous AI Company command surface showing the 14 AI Departments,
 * 7 Mandatory Owner Approval Gates, multilingual (HI/EN/OR) meeting agenda generator,
 * NDA draft + clause risk scan, and zero-cost native Android handoffs.
 *
 * Strictly honest: never claims live telephony, video conferencing, e-Signature, banking,
 * social auto-publishing, or GPU workers are operational when unconfigured (LIVE_VERIFIED = 0).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutonomousCompanyCommandCard(
    gmailOAuthConnected: Boolean,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    var selectedLanguage by rememberSaveable { mutableStateOf(MeetingLanguage.HINDI) }
    var previewTitle by rememberSaveable { mutableStateOf("") }
    var previewBody by rememberSaveable { mutableStateOf("") }
    var lastHandoffNotice by rememberSaveable { mutableStateOf("") }

    val departmentStatuses = remember(gmailOAuthConnected) {
        CompanyAiDepartment.entries.map { dept ->
            dept to honestDepartmentReadiness(dept, gmailOAuthConnected)
        }
    }

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("autonomous_ai_company_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { expanded = !expanded }
                    .testTag("autonomous_company_toggle")
            ) {
                Icon(
                    imageVector = Icons.Default.Business,
                    contentDescription = "Autonomous AI Company 14 departments",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Autonomous AI Company • 14 विभाग",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "8 विभाग • 7 मालिक गेट • ₹0.00 कैप • LIVE_VERIFIED = 0",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse 14 AI departments" else "Expand 14 AI departments",
                    modifier = Modifier.size(22.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HorizontalDivider()
                    Text(
                        text = "14 AI विभाग (ईमानदार स्थिति)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    departmentStatuses.forEach { (dept, statusPair) ->
                        val (status, detail) = statusPair
                        DepartmentRowItem(
                            department = dept,
                            status = status,
                            detail = detail
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = "7 mandatory owner approval gates",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "7 अनिवार्य मालिक अनुमोदन गेट (Owner Bikash Kumar Naik)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    OwnerReservedDecisionType.entries.forEach { gate ->
                        Text(
                            text = "${gate.gateNumber}. ${gate.titleHi} (${gate.titleEn})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MeetingLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = selectedLanguage == lang,
                        onClick = { selectedLanguage = lang },
                        label = { Text(lang.displayName, maxLines = 1) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("company_lang_${lang.code}")
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilledTonalButton(
                    onClick = {
                        val plan = CommunicationAndAgreementEngine.buildMeetingAgenda(
                            title = "Studio Ops & Partner Review",
                            language = selectedLanguage,
                            topics = listOf("Production status", "90/10 Treasury", "Compliance"),
                            durationMinutes = 30,
                            participantLabels = listOf("Owner Bikash Kumar Naik", "Partner"),
                            liveVideoServiceConnected = false
                        )
                        previewTitle = "मीटिंग एजेंडा • ${plan.readinessStatus.label}"
                        previewBody = plan.agendaText
                        lastHandoffNotice = "लाइव वीडियो मीटिंग API अभी जुड़ा नहीं है; एजेंडा स्थानीय रूप से तैयार है।"
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("company_generate_agenda_btn")
                ) {
                    Text("मीटिंग एजेंडा", maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        val draft = CommunicationAndAgreementEngine.draftAgreement(
                            type = AgreementType.PARTNERSHIP_NDA,
                            counterpartyName = "Prospective Studio Partner",
                            effectiveDateIso = "2026-12-28",
                            expiryDateIso = "2027-12-27",
                            territory = "India & Global OTT",
                            feeOrRevShareNote = "TBD — Owner approval required"
                        )
                        val risk = CommunicationAndAgreementEngine.analyzeAgreementRisks(draft.bodyText)
                        previewTitle = "NDA ड्राफ्ट • जोखिम: ${risk.overallRisk} (हस्ताक्षर नहीं)"
                        previewBody = "${draft.bodyText}\nRisk Check: ${risk.recommendation}"
                        lastHandoffNotice = "e-Signature प्रदाता (DocuSign/Adobe/Aadhaar eSign) अभी जुड़ा नहीं है; नकली हस्ताक्षर प्रतिबंधित हैं।"
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("company_draft_agreement_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = "Draft NDA and scan legal risks",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("NDA ड्राफ्ट", maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        val subject = previewTitle.ifBlank { "BIKASH AI STUDIO — Inquiry Follow-up (DRAFT)" }
                        val body = previewBody.ifBlank {
                            "Draft prepared by BIKASH AI STUDIO Customer Support desk. Owner review required before binding commitments."
                        }
                        val intent = AutonomousCompanyOrchestrator.createSafeEmailDraftIntent(
                            toEmail = "",
                            subject = subject,
                            body = body
                        )
                        val launched = runCatching { ctx.startActivity(intent) }.isSuccess
                        lastHandoffNotice = if (launched) {
                            "डिवाइस ईमेल ऐप में सुरक्षित ड्राफ्ट खोला गया (ऑटो-सेंड बंद)।"
                        } else {
                            "कोई ईमेल ऐप उपलब्ध नहीं मिला। Gmail OAuth स्थिति: ${if (gmailOAuthConnected) "जुड़ा" else "सहमति बाकी"}।"
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("company_email_draft_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Email,
                        contentDescription = "Open safe email draft handoff",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("ईमेल ड्राफ्ट", maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        val intent = AutonomousCompanyOrchestrator.createSafeDialerIntent("")
                        val launched = runCatching { ctx.startActivity(intent) }.isSuccess
                        lastHandoffNotice = if (launched) {
                            "मैन्युअल डायलर खोला गया। लाइव AI वॉइस कॉलिंग/VoIP अभी सक्रिय नहीं है (₹0.00 कैप)।"
                        } else {
                            "इस डिवाइस पर डायलर उपलब्ध नहीं है। लाइव Telephony प्रदाता जुड़ा नहीं है।"
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("company_dialer_handoff_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = "Open manual phone dialer handoff",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("डायलर", maxLines = 1)
                }
            }

            if (previewBody.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("company_preview_output")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Gavel,
                                contentDescription = "Draft preview requires owner verification",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = previewTitle,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = previewBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 8,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (lastHandoffNotice.isNotBlank()) {
                Text(
                    text = lastHandoffNotice,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        val fbReady = CinemaFirebaseInitializer.isDefaultFirebaseAppInitialized()
                        val m69Present = runCatching {
                            ctx.assets.open("mission69/adya_first_dawn_m69_genuine_ai_film.mp4").use { true }
                        }.getOrDefault(false)
                        val camOk = ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                        val micOk = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        val notifOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                        } else {
                            true
                        }
                        val wmScheduled = AllInOneAutonomousOrchestratorWorker.schedule(ctx)
                        val snap = AutonomousAdPolicyGuard.buildFirstLaunchActivationSnapshot(
                            firebaseInitialized = fbReady,
                            gmailOAuthConnected = gmailOAuthConnected,
                            mission69AssetPresent = m69Present,
                            workManagerScheduled = wmScheduled,
                            cameraPermissionGranted = camOk,
                            micPermissionGranted = micOk,
                            notificationsPermissionGranted = notifOk
                        )
                        previewTitle = "18-विभाग Activation जाँच • WorkManager=${if (wmScheduled) "ON (6h)" else "N/A"}"
                        previewBody = buildString {
                            appendLine("Departments: ${Company18Department.entries.size} | Room v${snap.roomVersionPreserved} | ₹0.00 कैप | LIVE_VERIFIED=0")
                            snap.checks.forEach { c ->
                                appendLine("• ${c.titleHi}: ${c.status.label}")
                            }
                            append(snap.backgroundHonestyNote)
                        }
                        lastHandoffNotice = "24/7 गारंटी नहीं: Android WorkManager केवल बैटरी-अनुकूल होने पर चलता है।"
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("company_18_activation_btn")
                ) {
                    Text("18-विभाग Activation व WorkManager", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun DepartmentRowItem(
    department: CompanyAiDepartment,
    status: CompanyReadinessStatus,
    detail: String
) {
    val (bg, fg) = when (status) {
        CompanyReadinessStatus.OPERATIONAL_LOCAL,
        CompanyReadinessStatus.OPERATIONAL_OAUTH_READY ->
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        CompanyReadinessStatus.GATED_OWNER_APPROVAL ->
            MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        CompanyReadinessStatus.BLOCKED_EXTERNAL_INTEGRATION_REQUIRED,
        CompanyReadinessStatus.BLOCKED_OWNER_SETUP_REQUIRED ->
            MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("company_dept_${department.code.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${department.titleHi} • ${department.titleEn}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(shape = RoundedCornerShape(6.dp), color = bg) {
                Text(
                    text = status.label.replace("BLOCKED_", "").replace("_REQUIRED", ""),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = fg,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

private fun honestDepartmentReadiness(
    department: CompanyAiDepartment,
    gmailOAuthConnected: Boolean
): Pair<CompanyReadinessStatus, String> = when (department) {
    CompanyAiDepartment.SUPREME_AI_CEO ->
        CompanyReadinessStatus.OPERATIONAL_LOCAL to "6-stage loop, audits & Owner gate escalation"
    CompanyAiDepartment.AI_COMPANY_MANAGER ->
        CompanyReadinessStatus.OPERATIONAL_LOCAL to "Task routing, daily checklists & reporting"
    CompanyAiDepartment.AI_FILM_DIRECTOR ->
        CompanyReadinessStatus.OPERATIONAL_LOCAL to "Shot planning local; live GPU worker pending"
    CompanyAiDepartment.AI_STORY_DEPARTMENT ->
        CompanyReadinessStatus.OPERATIONAL_LOCAL to "Story, screenplay & Character DNA ready"
    CompanyAiDepartment.AI_PRODUCTION_DEPARTMENT ->
        CompanyReadinessStatus.BLOCKED_OWNER_SETUP_REQUIRED to "Remote GPU worker token unset (₹0.00 cap)"
    CompanyAiDepartment.AI_MUSIC_DIRECTOR ->
        CompanyReadinessStatus.BLOCKED_OWNER_SETUP_REQUIRED to "Live vocal/music GPU worker pending"
    CompanyAiDepartment.AI_EDITOR ->
        CompanyReadinessStatus.OPERATIONAL_LOCAL to "FFmpeg/Media3 ready; device playback pending"
    CompanyAiDepartment.OTT_MANAGER ->
        CompanyReadinessStatus.OPERATIONAL_LOCAL to "PaAbXstreem & MISS U TOO X strictly isolated"
    CompanyAiDepartment.MARKETING_DIRECTOR ->
        CompanyReadinessStatus.BLOCKED_EXTERNAL_INTEGRATION_REQUIRED to "Social publishing OAuth not configured"
    CompanyAiDepartment.FINANCE_MANAGER ->
        CompanyReadinessStatus.OPERATIONAL_LOCAL to "90/10 Treasury local; real bank API disabled"
    CompanyAiDepartment.HR_MANAGER ->
        CompanyReadinessStatus.OPERATIONAL_LOCAL to "Checklists ready; payroll integration absent"
    CompanyAiDepartment.LEGAL_ASSISTANT ->
        CompanyReadinessStatus.BLOCKED_EXTERNAL_INTEGRATION_REQUIRED to "e-Signature provider not connected"
    CompanyAiDepartment.CUSTOMER_SUPPORT ->
        if (gmailOAuthConnected) {
            CompanyReadinessStatus.OPERATIONAL_OAUTH_READY to "Gmail OAuth ready; binding replies gated"
        } else {
            CompanyReadinessStatus.BLOCKED_OWNER_SETUP_REQUIRED to "On-device Gmail OAuth consent pending"
        }
    CompanyAiDepartment.SECURITY_MANAGER ->
        CompanyReadinessStatus.OPERATIONAL_LOCAL to "OTP/PIN, forgery & consent guards active"
}
