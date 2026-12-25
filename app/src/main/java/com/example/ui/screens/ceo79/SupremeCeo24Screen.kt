package com.example.ui.screens.ceo79

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ceo79.*
import com.example.supremeceo42.AllInOneAutonomousOrchestratorWorker
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val CEO24_TABS = listOf("CEO Plan", "24 Engineers", "22-Step Pipeline", "13 Formats")

@Composable
fun SupremeCeo24Screen(
    onBack: () -> Unit,
    onOpenSongsStudio: () -> Unit = {},
    onOpenCaptionsStudio: () -> Unit = {},
    onOpenWorkstation: () -> Unit = {},
    onOpenVideoStudio: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val coordinator = remember(context) { SupremeCeo24Coordinator(File(context.filesDir, "supreme_ceo79")) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var objective by remember { mutableStateOf("Produce an original multilingual sunrise short film & song with zero-cost safeguards") }
    var selectedFormat by remember { mutableStateOf(ContentProductionFormat.MOVIE) }
    var isBusy by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Ready — 24 AI Engineers coordinated under ZERO_COST_CAP = ₹0.00") }
    var activePlan by remember { mutableStateOf(coordinator.createDeterministicPlan(objective, selectedFormat)) }
    var executionTraces by remember { mutableStateOf<List<EngineerExecutionTrace>>(emptyList()) }
    var savedCount by remember { mutableIntStateOf(coordinator.listSavedPlanCount()) }

    fun statusColor(status: CeoTaskStatus) = when (status) {
        CeoTaskStatus.AUTOMATED_TEST_PASSED, CeoTaskStatus.LIVE_VERIFIED -> NeonEmerald
        CeoTaskStatus.CONFIGURED, CeoTaskStatus.IMPLEMENTED -> CyberCyan
        CeoTaskStatus.BLOCKED, CeoTaskStatus.FAILED -> KineRed
        else -> CinemaGold
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .safeDrawingPadding()
            .testTag("supreme_ceo_24_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(color = StudioSurface, border = BorderStroke(1.dp, StudioCardBorder), modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("ceo24_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CinemaGold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("SUPREME AI CEO • 24 ENGINEERS", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Black)
                        Text("Autonomous Coordinator • 22 Stages • 13 Formats • ₹0.00", color = TextSecondary, fontSize = 10.sp)
                    }
                    Text("Plans: $savedCount", color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 8.dp))
                }
            }

            ScrollableTabRow(selectedTabIndex = selectedTab, containerColor = StudioSurface, contentColor = CinemaGold, edgePadding = 8.dp) {
                CEO24_TABS.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label, fontSize = 11.sp, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ceo24_tab_$idx")
                    )
                }
            }

            Surface(color = StudioSurfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    if (isBusy) CircularProgressIndicator(strokeWidth = 2.dp, color = CinemaGold, modifier = Modifier.size(16.dp))
                    else Icon(Icons.Default.Hub, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                    Text(statusText, color = TextPrimary, fontSize = 11.sp, maxLines = 2)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        item {
                            OutlinedTextField(
                                value = objective,
                                onValueChange = { objective = it },
                                label = { Text("Owner Creative Objective") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth().testTag("ceo24_objective_input")
                            )
                        }
                        item {
                            Button(
                                enabled = !isBusy,
                                onClick = {
                                    scope.launch {
                                        isBusy = true
                                        statusText = "Executing all 24 engineers (Mission 70 real local checks + honest blockers)..."
                                        val traces = withContext(Dispatchers.Default) {
                                            coordinator.executeAll24Engineers(objective)
                                        }
                                        executionTraces = traces
                                        val passed = traces.count { it.finalStatus == CeoTaskStatus.AUTOMATED_TEST_PASSED }
                                        val blocked = traces.count { it.finalStatus == CeoTaskStatus.BLOCKED || it.finalStatus == CeoTaskStatus.OWNER_SETUP_REQUIRED }
                                        statusText = "Executed 24 engineers: $passed passed locally, $blocked honestly blocked/owner setup, ₹0.00 cost."
                                        savedCount = withContext(Dispatchers.IO) { coordinator.listSavedPlanCount() }
                                        isBusy = false
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("ceo24_run_all_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = StudioBackground)
                            ) { Text("Run All 24 Engineers (Real Checks + Score WAV)", fontSize = 11.sp, fontWeight = FontWeight.Black) }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    enabled = !isBusy,
                                    onClick = {
                                        scope.launch {
                                            val plan = coordinator.createDeterministicPlan(objective, selectedFormat)
                                            withContext(Dispatchers.IO) { coordinator.savePlanCheckpoint(plan) }
                                            activePlan = plan
                                            savedCount = withContext(Dispatchers.IO) { coordinator.listSavedPlanCount() }
                                            statusText = "Created & checkpointed 24-engineer plan (${selectedFormat.displayName})."
                                        }
                                    },
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("ceo24_dispatch_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = StudioBackground)
                                ) { Text("Save Plan", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                OutlinedButton(
                                    enabled = !isBusy,
                                    onClick = {
                                        scope.launch {
                                            isBusy = true
                                            coordinator.generatePlanWithGemini(objective, selectedFormat)
                                                .onSuccess { plan ->
                                                    withContext(Dispatchers.IO) { coordinator.savePlanCheckpoint(plan) }
                                                    activePlan = plan
                                                    savedCount = withContext(Dispatchers.IO) { coordinator.listSavedPlanCount() }
                                                    statusText = "Gemini CEO plan saved (${plan.sourceMethod})."
                                                }
                                                .onFailure { statusText = it.message ?: "Gemini unavailable." }
                                            isBusy = false
                                        }
                                    },
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("ceo24_gemini_btn")
                                ) { Text("AI Plan (Gemini)", fontSize = 11.sp) }
                            }
                        }
                        item {
                            Text("ACTIVE STUDIO QUICK LAUNCH", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = onOpenSongsStudio, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Songs AI", fontSize = 11.sp) }
                                OutlinedButton(onClick = onOpenCaptionsStudio, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Captions AI", fontSize = 11.sp) }
                                OutlinedButton(onClick = onOpenWorkstation, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Workstation", fontSize = 11.sp) }
                                OutlinedButton(onClick = onOpenVideoStudio, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Video Studio", fontSize = 11.sp) }
                            }
                        }
                        item {
                            val passed = if (executionTraces.isNotEmpty()) executionTraces.count { it.finalStatus == CeoTaskStatus.AUTOMATED_TEST_PASSED } else activePlan.tasks.count { it.status == CeoTaskStatus.AUTOMATED_TEST_PASSED }
                            val blocked = if (executionTraces.isNotEmpty()) executionTraces.count { it.finalStatus == CeoTaskStatus.BLOCKED || it.finalStatus == CeoTaskStatus.OWNER_SETUP_REQUIRED } else activePlan.tasks.count { it.status == CeoTaskStatus.BLOCKED || it.status == CeoTaskStatus.OWNER_SETUP_REQUIRED }
                            Surface(color = StudioSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, StudioCardBorder), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("HONEST STATUS SUMMARY", color = CinemaGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("Automated Test Passed: $passed / 24 | Blocked or Owner Setup: $blocked / 24", color = TextPrimary, fontSize = 11.sp)
                                    Text("Execution Runs Verified: ${executionTraces.size} | Cost: ₹0.00 | Live Device Verified: 0", color = NeonEmerald, fontSize = 11.sp)
                                }
                            }
                        }
                        item {
                            Surface(color = StudioSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("24x7 AUTONOMOUS QUEUE (WORKMANAGER)", color = CyberCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("Reuses existing AllInOneAutonomousOrchestratorWorker (battery-aware 6h loop). Stops if phone is off or OS restricts background execution.", color = TextSecondary, fontSize = 10.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = {
                                                val ok = AllInOneAutonomousOrchestratorWorker.schedule(context)
                                                statusText = if (ok) "6h battery-aware WorkManager loop scheduled (₹0.00)." else "WorkManager unavailable in this runtime."
                                            },
                                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("ceo24_schedule_6h_btn")
                                        ) { Text("Schedule 6h", fontSize = 11.sp) }
                                        OutlinedButton(
                                            onClick = {
                                                val ok = AllInOneAutonomousOrchestratorWorker.enqueueImmediate(context)
                                                statusText = if (ok) "Immediate safe queue pass enqueued via WorkManager." else "WorkManager enqueue unavailable in this runtime."
                                            },
                                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("ceo24_enqueue_now_btn")
                                        ) { Text("Run Safe Pass", fontSize = 11.sp) }
                                    }
                                }
                            }
                        }
                        item {
                            Mission70FilmAcceptanceCard()
                        }
                    }

                    1 -> {
                        if (executionTraces.isNotEmpty()) {
                            items(executionTraces) { tr ->
                                val c = statusColor(tr.finalStatus)
                                Surface(
                                    color = StudioSurfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, c.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${tr.roleNumber}. ${tr.roleTitle}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            Text(tr.finalStatus.name, color = c, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Text("Init:${tr.initialized} Val:${tr.inputValidated} Exec:${tr.executed} CP:${tr.checkpointCreated} Rec:${tr.failureRecovered}", color = CyberCyan, fontSize = 9.sp)
                                        Text(tr.outputSummary, color = TextSecondary, fontSize = 10.sp)
                                        if (!tr.artifactSha256.isNullOrBlank()) {
                                            Text("SHA-256: ${tr.artifactSha256!!.take(24)}...", color = TextMuted, fontSize = 9.sp)
                                        }
                                    }
                                }
                            }
                        } else {
                            items(activePlan.tasks) { t ->
                                val c = statusColor(t.status)
                                Surface(
                                    color = StudioSurfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, c.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${t.engineer.number}. ${t.engineer.title}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            Text(t.status.name, color = c, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Text("Dept: ${t.engineer.department} • Cost: ₹0.00", color = CyberCyan, fontSize = 10.sp)
                                        Text(t.notes, color = TextSecondary, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        items(activePlan.pipelineStages) { st ->
                            val c = statusColor(st.status)
                            Surface(
                                color = StudioSurfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, c.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${st.stepNumber}. ${st.name}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text(st.status.name, color = c, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text("Owner: ${st.assignedRole.title}", color = CinemaGold, fontSize = 10.sp)
                                    Text(st.evidenceOrBlocker, color = TextSecondary, fontSize = 10.sp)
                                }
                            }
                        }
                    }

                    3 -> {
                        items(ContentProductionFormat.entries) { fmt ->
                            val selected = fmt == selectedFormat
                            Surface(
                                color = if (selected) CinemaGold.copy(alpha = 0.14f) else StudioSurfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) CinemaGold else StudioCardBorder),
                                onClick = {
                                    selectedFormat = fmt
                                    activePlan = coordinator.createDeterministicPlan(objective, fmt)
                                    statusText = "Switched active production format to ${fmt.displayName} (${fmt.defaultAspect})."
                                },
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                            ) {
                                Row(
                                    Modifier.padding(12.dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(fmt.displayName, color = if (selected) CinemaGold else TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("Aspect: ${fmt.defaultAspect}", color = CyberCyan, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
