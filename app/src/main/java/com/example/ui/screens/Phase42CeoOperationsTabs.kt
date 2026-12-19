package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.supremeceo42.Phase42SupremeCeoCatalog
import com.example.supremeceo42.Phase42SupremeCeoUiState

@Composable
fun Ceo42DepartmentsAndOttTab(
    onOpenRoute: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("ceo42_depts_list")
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "16 पूर्ण AI फिल्म निर्माण विभाग (Full AI Filmmaking Industry)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "कहानी, निर्देशन, Character DNA, अभिनय, कैमरा, VFX, एडिटिंग, 8-पॉइंट QC और PaAbXstreem वितरण — हर विभाग की ईमानदार स्थिति के साथ।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        items(Phase42SupremeCeoCatalog.ALL_16_FILMMAKING_DEPARTMENTS, key = { it.number }) { dept ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${dept.number}. ${dept.nameHindi}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = dept.nameEnglish,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Ceo42HonestStatusChip(dept.honestStatusTag)
                    }
                    Text(text = dept.hindiNote, style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(
                        onClick = { onOpenRoute(dept.linkedRouteKey) },
                        modifier = Modifier.testTag("ceo42_dept_open_${dept.number}")
                    ) {
                        Text("विभाग खोलें")
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "11 स्वचालित बिजनेस ग्रोथ कार्यधाराएँ (Autonomous Business Growth)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "कोई झूठी आय गारंटी नहीं — सत्यापित वास्तविक आय: INR 0.00। मार्केटिंग व पार्टनरशिप अनुबंध मालिक की मंजूरी से ही लाइव होंगे।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Button(
                        onClick = { onOpenRoute("TREASURY_M68") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("ceo42_open_finance_growth_btn")
                    ) {
                        Text("Treasury M68 & Finance CEO खोलें")
                    }
                }
            }
        }

        items(Phase42SupremeCeoCatalog.ALL_11_BUSINESS_GROWTH_WORKSTREAMS, key = { it.code }) { stream ->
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = stream.nameHindi, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(text = stream.nameEnglish, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Ceo42HonestStatusChip(stream.honestStatusTag)
                    }
                    Text(text = stream.hindiSummary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun Ceo42SelfMonitorAndSnapshotsTab(
    uiState: Phase42SupremeCeoUiState,
    onRunMonitor: () -> Unit,
    onCreateSnapshot: (String, String) -> Unit,
    onRestoreSnapshot: (String) -> Unit
) {
    var snapshotTag by rememberSaveable { mutableStateOf("") }
    var snapshotDesc by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("ceo42_monitor_list")
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "11-स्तंभ निरंतर ऑटो-मॉनिटरिंग व सेफ़ रिकवरी",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "AI CEO ऐप, बैकएंड, प्रोडक्शन कतार, वीडियो, स्ट्रीमिंग, स्टोरेज, सुरक्षा, लागत, आय, दर्शक अनुभव और ग्रोथ की लगातार जाँच करता है।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Button(
                        onClick = onRunMonitor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ceo42_run_self_monitor_button")
                    ) {
                        Icon(Icons.Default.HealthAndSafety, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("सिस्टम जाँच और सेफ़ रिकवरी चलाएँ")
                    }
                }
            }
        }

        items(uiState.selfMonitors, key = { it.monitorCode }) { monitor ->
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = monitor.hindiTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(text = monitor.displayTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Ceo42HonestStatusChip(monitor.honestStatusTag)
                    }
                    Text(text = monitor.hindiOwnerGuidance, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "जाँच: ${monitor.diagnosticSummary}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "रिकवरी: ${monitor.lastRecoveryAction} (${monitor.healthLevel})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "सुरक्षित वर्ज़न बैकअप व 1-टैप रिस्टोर (Safe Rollback)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "किसी भी बड़े सिस्टम बदलाव से पहले सुरक्षित बैकअप सहेजें — समस्या आने पर 1 टैप में पिछला वर्ज़न वापस लाएँ।",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = snapshotTag,
                        onValueChange = { snapshotTag = it },
                        label = { Text("वर्ज़न नाम (जैसे v42.1-safe)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ceo42_snapshot_tag_input")
                    )
                    OutlinedTextField(
                        value = snapshotDesc,
                        onValueChange = { snapshotDesc = it },
                        label = { Text("हिंदी विवरण") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ceo42_snapshot_desc_input")
                    )
                    Button(
                        onClick = {
                            onCreateSnapshot(snapshotTag, snapshotDesc)
                            snapshotTag = ""
                            snapshotDesc = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ceo42_create_snapshot_button")
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("सुरक्षित वर्ज़न बैकअप सहेजें")
                    }
                }
            }
        }

        items(uiState.stableSnapshots, key = { it.snapshotId }) { snap ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (snap.isCurrentActive) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = snap.versionTag,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Ceo42HonestStatusChip(if (snap.isCurrentActive) "ACTIVE VERSION" else "BACKUP READY")
                    }
                    Text(text = snap.descriptionHindi, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "बजट सीमा: INR ${snap.savedMonthlyLimitInr} | L1: ${snap.savedLevel1Enabled} | L2: ${snap.savedLevel2Enabled}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!snap.isCurrentActive) {
                        OutlinedButton(
                            onClick = { onRestoreSnapshot(snap.snapshotId) },
                            modifier = Modifier.testTag("ceo42_restore_${snap.snapshotId}")
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("इस वर्ज़न पर वापस जाएँ (Restore)")
                        }
                    }
                }
            }
        }
    }
}
