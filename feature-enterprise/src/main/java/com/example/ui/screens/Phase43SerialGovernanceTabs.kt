package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.serialtv43.Phase43SerialNetworkCatalog
import com.example.serialtv43.Phase43SerialNetworkUiState
import com.example.serialtv43.Phase43SerialNetworkViewModel
import java.util.Locale

@Composable
fun Serial43GlobalLanguagesTab(
    uiState: Phase43SerialNetworkUiState,
    viewModel: Phase43SerialNetworkViewModel
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("ser43_languages_list")
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "14+ वैश्विक व भारतीय भाषा सीरियल प्रोडक्शन",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "नियम: किसी भी भाषा संस्करण को तब तक READY नहीं माना जाता जब तक उसका ऑडियो, सबटाइटल, वीडियो और QC चारों सत्यापित न हो जाएँ। (तैयार: ${uiState.readyLanguagesCount}/${uiState.languageVersions.size})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        items(uiState.languageVersions, key = { it.versionId }) { lang ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${lang.nativeLabel} (${lang.languageName}) • ${lang.regionalSlotTimeIst}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Serial43StatusChip(if (lang.readyForBroadcast) "READY" else "PENDING ASSETS")
                    }
                    Text(
                        text = "अनुवाद: ${lang.translationStatus} • डबिंग: ${lang.dubbingStatus} • लिप-सिंक: ${lang.lipSyncStatus} • सबटाइटल: ${lang.subtitleStatus}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!lang.readyForBroadcast) {
                        OutlinedButton(
                            onClick = { viewModel.verifyLanguageVersionAllChecks(lang.versionId) },
                            modifier = Modifier.testTag("ser43_verify_lang_${lang.versionId}")
                        ) {
                            Text("ऑडियो + सबटाइटल + वीडियो + QC सत्यापित करें")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Serial43StreamingAndRevenueTab(
    uiState: Phase43SerialNetworkUiState
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("ser43_streaming_list")
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "10-स्तरीय स्ट्रीमिंग इंफ्रास्ट्रक्चर स्वास्थ्य जाँच (Honest Readiness)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        text = "क्लाउड वीडियो स्टोरेज, ट्रांसकोडिंग, HLS/DASH और CDN अभी NOT CONNECTED हैं। बिना वास्तविक सर्वर व एसेट के AI 24×7 लाइव स्ट्रीमिंग का झूठा दावा नहीं करता।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        items(Phase43SerialNetworkCatalog.ALL_10_STREAMING_INFRA_LAYERS, key = { it.number }) { layer ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${layer.number}. ${layer.nameHindi}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Serial43StatusChip(layer.honestStatusTag)
                    }
                    Text(layer.nameEnglish, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(layer.hindiExplanation, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "6 वैश्विक रेवेन्यू व ग्रोथ मॉडल (सत्यापित आय: INR ${String.format(Locale.US, "%.2f", uiState.control.verifiedRevenueInr)})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "बिजनेस संपर्क: ${uiState.control.businessContactEmail} • सभी वास्तविक भुगतान व विज्ञापन खर्च मालिक की सीमा और अधिकृत इंटीग्रेशन से ही चलेंगे।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        items(Phase43SerialNetworkCatalog.ALL_6_MONETIZATION_MODELS, key = { it.code }) { model ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(model.titleHindi, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Serial43StatusChip(model.honestStatusTag)
                    }
                    Text(model.hindiNote, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun Serial43OwnerControlTab(
    uiState: Phase43SerialNetworkUiState,
    viewModel: Phase43SerialNetworkViewModel
) {
    val ctrl = uiState.control
    var expenseLimitInput by rememberSaveable(ctrl.monthlyExpenseLimitInr) {
        mutableStateOf(String.format(Locale.US, "%.0f", ctrl.monthlyExpenseLimitInr))
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("ser43_owner_list")
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "मालिक नियंत्रण केंद्र (${ctrl.ownerName})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("पूर्ण स्वायत्त मोड (Full Autonomous Mode)", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onErrorContainer)
                            Text("AI CEO खुद सीरियल योजना, EPG और QC संचालित करेगा।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        Switch(
                            checked = ctrl.fullAutonomousModeEnabled,
                            onCheckedChange = { viewModel.updateOwnerControls(fullAutonomousMode = it) },
                            modifier = Modifier.testTag("ser43_switch_autonomous")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("पब्लिशिंग रोकें (Pause Publishing)", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onErrorContainer)
                            Text("नए एपिसोड प्रसारण व शेड्यूल को अस्थायी रोकें।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        Switch(
                            checked = ctrl.publishingPaused,
                            onCheckedChange = { viewModel.updateOwnerControls(publishingPaused = it) },
                            modifier = Modifier.testTag("ser43_switch_pause_publish")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("आपातकालीन रोक (Emergency Stop)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                            Text("सभी सीरियल निर्माण व प्रसारण तुरंत बंद करें।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        Switch(
                            checked = ctrl.emergencyStopActive,
                            onCheckedChange = { viewModel.updateOwnerControls(emergencyStop = it) },
                            modifier = Modifier.testTag("ser43_switch_emergency_stop")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = expenseLimitInput,
                            onValueChange = { expenseLimitInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("मासिक खर्च सीमा (INR)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ser43_expense_limit_input")
                        )
                        Button(
                            onClick = { viewModel.updateOwnerControls(monthlyLimitInr = expenseLimitInput.toDoubleOrNull() ?: 0.0) },
                            modifier = Modifier.testTag("ser43_save_expense_limit_btn")
                        ) {
                            Text("सेव")
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("सरल हिंदी दैनिक रिपोर्ट (Daily Owner Report)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = ctrl.lastDailyReportHindi,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.testTag("ser43_daily_report_text")
                    )
                }
            }
        }

        item {
            Text(
                text = "अपरिवर्तनीय ऑडिट लॉग (Audit Trail: ${uiState.auditLogs.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        items(uiState.auditLogs.take(25), key = { it.auditId }) { log ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${log.actor} • ${log.category}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Serial43StatusChip(log.severity)
                    }
                    Text(log.summaryHindi, style = MaterialTheme.typography.bodySmall)
                    Text(log.summaryEnglish, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
