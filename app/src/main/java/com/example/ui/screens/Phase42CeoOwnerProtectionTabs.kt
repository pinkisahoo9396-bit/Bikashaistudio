package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import com.example.supremeceo42.CeoAutonomyLevel
import com.example.supremeceo42.Level3OwnerTrigger
import com.example.supremeceo42.Phase42SupremeAiCeoViewModel
import com.example.supremeceo42.Phase42SupremeCeoUiState
import java.util.Locale

@Composable
fun Ceo42AutonomyLevelsTab(
    uiState: Phase42SupremeCeoUiState,
    viewModel: Phase42SupremeAiCeoViewModel
) {
    val state = uiState.ceoState
    var budgetLimitInput by rememberSaveable(state.monthlySpendingLimitInr) {
        mutableStateOf(String.format(Locale.US, "%.0f", state.monthlySpendingLimitInr))
    }
    var customTaskTitle by rememberSaveable { mutableStateOf("") }
    var customTaskCost by rememberSaveable { mutableStateOf("0") }
    var selectedLevelIndex by rememberSaveable { mutableStateOf(0) }
    var workFilter by rememberSaveable { mutableStateOf("ALL") }

    val filteredWorks = uiState.workItems.filter { item ->
        when (workFilter) {
            "COMPLETED" -> item.workStatus == "COMPLETED"
            "PENDING" -> item.workStatus == "PENDING" || item.workStatus == "IN_PROGRESS"
            "BLOCKED" -> item.workStatus == "BLOCKED" || item.workStatus == "OWNER_APPROVAL_REQUIRED"
            else -> true
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("ceo42_autonomy_list")
    ) {
        item {
            val sched = uiState.autonomousScheduler
            val schedEnabled = sched?.ownerInAppAutonomyGranted == true
            val cadence = sched?.cadenceHours ?: 12L
            val incPaAb = sched?.includePaAbXstreem ?: true
            val incMutx = sched?.includeMissUTooX ?: true

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("ceo42_autonomous_scheduler_card")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AI CEO ऑटो-प्रोडक्शन शेड्यूलर (Time-to-Time)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "सीरियल • वेब सीरीज़ • फिल्म • माइक्रो-ड्रामा स्वतः बनेंगे (₹0.00)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = schedEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.configureAutonomousContentScheduler(
                                    enabled = enabled,
                                    cadenceHours = cadence,
                                    includePaAbXstreem = incPaAb,
                                    includeMissUTooX = incMutx
                                )
                            },
                            modifier = Modifier.testTag("ceo42_autonomous_scheduler_toggle")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(6L to "हर 6 घंटे", 12L to "हर 12 घंटे", 24L to "रोज़ाना 24h").forEach { (hrs, label) ->
                            FilterChip(
                                selected = cadence == hrs,
                                onClick = {
                                    viewModel.configureAutonomousContentScheduler(
                                        enabled = schedEnabled,
                                        cadenceHours = hrs,
                                        includePaAbXstreem = incPaAb,
                                        includeMissUTooX = incMutx
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("ceo42_cadence_${hrs}h")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = incPaAb,
                            onClick = {
                                viewModel.configureAutonomousContentScheduler(
                                    enabled = schedEnabled,
                                    cadenceHours = cadence,
                                    includePaAbXstreem = !incPaAb,
                                    includeMissUTooX = incMutx
                                )
                            },
                            label = { Text("PaAbXstreem OTT") },
                            modifier = Modifier.testTag("ceo42_auto_include_paab")
                        )
                        FilterChip(
                            selected = incMutx,
                            onClick = {
                                viewModel.configureAutonomousContentScheduler(
                                    enabled = schedEnabled,
                                    cadenceHours = cadence,
                                    includePaAbXstreem = incPaAb,
                                    includeMissUTooX = !incMutx
                                )
                            },
                            label = { Text("MISS U TOO X (18+)") },
                            modifier = Modifier.testTag("ceo42_auto_include_mutx")
                        )
                    }

                    if (sched != null) {
                        Text(
                            text = sched.briefingHindi,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "अगला स्लॉट: ${sched.nextSlot.labelHindi} | पूर्ण चक्र: ${sched.totalAutonomousRunsCompleted} | बजट: ₹0.00",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (!sched.lastProducedTitle.isNullOrBlank()) {
                            Text(
                                text = "अंतिम ऑटो-निर्मित: ${sched.lastProducedTitle} (${sched.lastProducedDivision})",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    Button(
                        onClick = { viewModel.runAutonomousScheduledContentNow() },
                        enabled = !uiState.isBusy && !state.emergencyStopAllActive && !state.operationsPaused,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ceo42_run_autonomous_slot_btn")
                    ) {
                        Text("अभी अगला ऑटो-स्लॉट चलाएँ (Run Auto Slot ₹0.00)")
                    }

                    Text(
                        text = "सुरक्षा नियम: इन-ऐप कंटेंट निर्णय स्वतः चल सकते हैं, लेकिन ₹0.00 बजट, 18+ कानूनी अनुपालन, और बाहरी Cloud GPU / Android डिवाइस / CDN सेटअप (OWNER_SETUP_REQUIRED) कभी बायपास नहीं होते।",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "3-स्तरीय AI स्वतंत्रता नियंत्रण (3 Autonomy Levels)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(CeoAutonomyLevel.LEVEL_1_FULL_ROUTINE.titleHindi, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                            Text(CeoAutonomyLevel.LEVEL_1_FULL_ROUTINE.summaryHindi, style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(
                            checked = state.level1RoutineAutonomyEnabled,
                            onCheckedChange = { viewModel.updateOwnerControls(level1Enabled = it) },
                            modifier = Modifier.testTag("ceo42_switch_level1")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(CeoAutonomyLevel.LEVEL_2_LIMITED_BUSINESS.titleHindi, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                            Text(CeoAutonomyLevel.LEVEL_2_LIMITED_BUSINESS.summaryHindi, style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(
                            checked = state.level2LimitedBusinessEnabled,
                            onCheckedChange = { viewModel.updateOwnerControls(level2Enabled = it) },
                            modifier = Modifier.testTag("ceo42_switch_level2")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = budgetLimitInput,
                            onValueChange = { budgetLimitInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("मासिक खर्च सीमा (INR)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ceo42_monthly_limit_input")
                        )
                        Button(
                            onClick = {
                                val parsed = budgetLimitInput.toDoubleOrNull() ?: 0.0
                                viewModel.updateOwnerControls(monthlySpendingLimitInr = parsed)
                            },
                            modifier = Modifier.testTag("ceo42_save_limit_button")
                        ) {
                            Text("सीमा सेव करें")
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "AI CEO को कार्य सौंपें / नियम परीक्षण करें",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = customTaskTitle,
                        onValueChange = { customTaskTitle = it },
                        label = { Text("कार्य का नाम (जैसे नई फिल्म योजना या बजट खर्च)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ceo42_task_title_input")
                    )
                    OutlinedTextField(
                        value = customTaskCost,
                        onValueChange = { customTaskCost = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("अनुमानित लागत (INR)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ceo42_task_cost_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CeoAutonomyLevel.entries.forEachIndexed { idx, lvl ->
                            FilterChip(
                                selected = selectedLevelIndex == idx,
                                onClick = { selectedLevelIndex = idx },
                                label = { Text("L${idx + 1}") },
                                modifier = Modifier.testTag("ceo42_select_level_${idx + 1}")
                            )
                        }
                    }
                    Button(
                        onClick = {
                            val chosenLevel = CeoAutonomyLevel.entries[selectedLevelIndex]
                            viewModel.submitAutonomousTask(
                                title = customTaskTitle,
                                hindiExplanation = "मालिक/AI CEO द्वारा निर्देशित कार्य (${chosenLevel.titleHindi})।",
                                departmentName = "Supreme AI CEO",
                                level = chosenLevel,
                                estimatedCostInr = customTaskCost.toDoubleOrNull() ?: 0.0,
                                triggerIfLevel3 = if (chosenLevel == CeoAutonomyLevel.LEVEL_3_OWNER_APPROVAL) {
                                    Level3OwnerTrigger.UNBUDGETED_SPENDING
                                } else null
                            )
                            customTaskTitle = ""
                            customTaskCost = "0"
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ceo42_submit_task_button")
                    ) {
                        Icon(Icons.Default.AddTask, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("कार्य चलाएँ / सुरक्षा जाँचें")
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("ALL" to "सभी", "COMPLETED" to "पूरे", "PENDING" to "बाकी", "BLOCKED" to "रुके/मंजूरी").forEach { (key, label) ->
                    FilterChip(
                        selected = workFilter == key,
                        onClick = { workFilter = key },
                        label = { Text(label) },
                        modifier = Modifier.testTag("ceo42_work_filter_$key")
                    )
                }
            }
        }

        items(filteredWorks, key = { it.workId }) { work ->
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
                        Text(
                            text = work.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Ceo42HonestStatusChip(work.honestVerificationTag)
                    }
                    Text(text = work.hindiExplanation, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "${work.departmentName} • ${work.workStatus} • लागत: INR ${String.format(Locale.US, "%.2f", work.estimatedCostInr)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun Ceo42OwnerProtectionTab(
    uiState: Phase42SupremeCeoUiState,
    viewModel: Phase42SupremeAiCeoViewModel
) {
    val state = uiState.ceoState
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("ceo42_protection_list")
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                        Text(
                            text = "सरल हिंदी मालिक सुरक्षा नियंत्रण केंद्र",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("AI संचालन अस्थायी रोकें (Pause)", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onErrorContainer)
                            Text("चालू करने पर AI नए स्वचालित कार्य रोक देगा।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        Switch(
                            checked = state.operationsPaused,
                            onCheckedChange = { viewModel.updateOwnerControls(operationsPaused = it) },
                            modifier = Modifier.testTag("ceo42_switch_pause")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("आपातकालीन पूर्ण रोक (Emergency Stop All)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                            Text("तुरंत सभी AI और Empire OS ऑटोनॉमस गतिविधियाँ बंद करें।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        Switch(
                            checked = state.emergencyStopAllActive,
                            onCheckedChange = { viewModel.updateOwnerControls(emergencyStopAll = it) },
                            modifier = Modifier.testTag("ceo42_switch_emergency_stop")
                        )
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Lock, contentDescription = null)
                        Text(
                            text = "10 अनिवार्य लेवल-3 सुरक्षा ताले (Mandatory Owner Locks)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "नीचे किसी भी संवेदनशील कार्य को टेस्ट करने पर AI उसे स्वतः रोककर आपकी मंजूरी के लिए भेजेगा:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(Level3OwnerTrigger.entries, key = { it.code }) { trigger ->
                            OutlinedButton(
                                onClick = {
                                    viewModel.submitAutonomousTask(
                                        title = "Request: ${trigger.titleEnglish}",
                                        hindiExplanation = trigger.hindiExplanation,
                                        departmentName = "Owner Protection Gate",
                                        level = CeoAutonomyLevel.LEVEL_3_OWNER_APPROVAL,
                                        estimatedCostInr = if (trigger == Level3OwnerTrigger.UNBUDGETED_SPENDING) 25000.0 else 0.0,
                                        triggerIfLevel3 = trigger
                                    )
                                },
                                modifier = Modifier.testTag("ceo42_trigger_l3_${trigger.code}")
                            ) {
                                Text(trigger.titleEnglish)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "मालिक स्वीकृति कतार (${uiState.level3Approvals.size} कुल | ${uiState.pendingLevel3Count} लंबित)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        if (uiState.level3Approvals.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Text(
                        text = "अभी कोई लंबित लेवल-3 स्वीकृति अनुरोध नहीं है। ऊपर किसी भी सुरक्षा ताले का परीक्षण करें।",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(uiState.level3Approvals, key = { it.approvalId }) { approval ->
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
                            Text(
                                text = approval.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Ceo42HonestStatusChip(approval.status)
                        }
                        Text(text = approval.hindiSimpleExplanation, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "जोखिम: ${approval.riskLevel} • ट्रिगर: ${approval.triggerType}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (approval.status == "PENDING_OWNER_APPROVAL") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.resolveLevel3Approval(approval.approvalId, approved = true) },
                                    modifier = Modifier.weight(1f).testTag("ceo42_approve_${approval.approvalId}")
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("मंजूर करें")
                                }
                                OutlinedButton(
                                    onClick = { viewModel.resolveLevel3Approval(approval.approvalId, approved = false) },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.weight(1f).testTag("ceo42_reject_${approval.approvalId}")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("अस्वीकार करें")
                                }
                            }
                        } else if (!approval.ownerDecisionNote.isNullOrBlank()) {
                            Text(
                                text = "मालिक निर्णय: ${approval.ownerDecisionNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "अपरिवर्तनीय ऑडिट लॉग (Immutable Audit Trail: ${uiState.auditLogs.size})",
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${log.actor} • ${log.category}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Ceo42HonestStatusChip(log.severity)
                    }
                    Text(text = log.summaryHindi, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = log.summaryEnglish,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
