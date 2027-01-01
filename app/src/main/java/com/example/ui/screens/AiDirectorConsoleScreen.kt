package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.DirectorSceneAnalysisProposal
import com.example.ai.agents.AgentRole
import com.example.ai.agents.ProductionPlan
import com.example.ai.agents.QualityControlStatus
import com.example.data.local.ScreenplaySceneEntity
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun AiDirectorConsoleScreen(viewModel: CinemaStudioViewModel) {
    val coroutineScope = rememberCoroutineScope()
    val coordinator = viewModel.multiAgentCoordinator
    val activePlan by coordinator.activePlan.collectAsState()
    val agentLogs by coordinator.agentLogs.collectAsState()
    val scriptDoctorReport by coordinator.scriptDoctorReport.collectAsState()
    val qcReport by coordinator.qualityControlReport.collectAsState()
    val screenplayScenes by viewModel.currentScreenplayScenes.collectAsState()
    val approvedSceneNumbers by viewModel.approvedScreenplayScenes.collectAsState()
    val pendingDirectorProposal by viewModel.pendingDirectorProposal.collectAsState()
    val isPhase22Busy by viewModel.isPhase22Busy.collectAsState()
    val phase22Feedback by viewModel.phase22Feedback.collectAsState()
    val phase22Error by viewModel.phase22Error.collectAsState()

    var selectedTab by remember { mutableStateOf(0) } // 0: Director Plan, 1: 18 Agents, 2: Script Doctor, 3: Quality Control
    var isPlanning by remember { mutableStateOf(false) }

    // Formulation Form state
    var title by remember { mutableStateOf("MAYAAVI: SUPREME RECKONING") }
    var genre by remember { mutableStateOf("Cyber-Mythology Sci-Fi") }
    var concept by remember { mutableStateOf("An ancient warrior awakens in 2099 to defend Earth using futuristic sensor motion technology.") }
    var language by remember { mutableStateOf("Hindi + Multi-Lang Dub") }
    var duration by remember { mutableIntStateOf(120) }
    var visualStyle by remember { mutableStateOf("Hollywood Nolan IMAX 70mm") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Header
        Surface(
            color = StudioSurfaceVariant,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = StudioSurface,
                        border = BorderStroke(1.5.dp, CinemaGold),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(24.dp))
                        }
                    }
                    Column {
                        Text("SUPREME AI FILM DIRECTOR", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Black)
                        Text("18-Agent Autonomous Production Intelligence", color = CinemaGold, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Button(
                    onClick = {
                        coroutineScope.launch {
                            isPlanning = true
                            coordinator.formulateProductionPlan(
                                projectId = viewModel.currentProjectId.value,
                                movieTitle = title,
                                genre = genre,
                                concept = concept,
                                language = language,
                                durationMinutes = duration,
                                targetAudience = "Global Cinematic & IMAX Enthusiasts",
                                visualStyle = visualStyle,
                                preferredProvider = "Standalone Native Seedance Engine",
                                outputQuality = "4K UHD Master"
                            )
                            isPlanning = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                    shape = RoundedCornerShape(8.dp),
                    enabled = !isPlanning,
                    modifier = Modifier.height(36.dp).testTag("formulate_plan_button")
                ) {
                    if (isPlanning) {
                        CircularProgressIndicator(color = StudioBackground, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.MovieFilter, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Formulate Plan", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Phase 10 Persistent DAG & Quality Control Upgrade Banner
        OutlinedButton(
            onClick = { viewModel.navigateTo(AppScreen.PRODUCTION_CONTROL_CENTER) },
            border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("open_phase10_control_center_from_director")
        ) {
            Icon(Icons.Default.PrecisionManufacturing, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("Open Autonomous Director Control Center (Persistent DAG & Locks)", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }

        OutlinedButton(
            onClick = { viewModel.navigateTo(AppScreen.CREATIVE_CONTROL_ROOM) },
            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("open_phase11_creative_control_room_from_director")
        ) {
            Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("Open Director's Creative Control Room (Cinema Intelligence 2.0)", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }

        // Navigation Tabs
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = StudioSurface,
            contentColor = CinemaGold,
            modifier = Modifier.clip(RoundedCornerShape(8.dp))
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }) {
                Text("Director Plan", modifier = Modifier.padding(10.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }) {
                Text("18 Cinema Agents", modifier = Modifier.padding(10.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }) {
                Text("Script Doctor", modifier = Modifier.padding(10.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }) {
                Text("Quality Control", modifier = Modifier.padding(10.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Body Content
        when (selectedTab) {
            0 -> DirectorPlanTab(
                plan = activePlan,
                scenes = screenplayScenes,
                approvedSceneNumbers = approvedSceneNumbers,
                pendingProposal = pendingDirectorProposal,
                isAnalyzing = isPhase22Busy,
                feedbackMessage = phase22Feedback,
                errorMessage = phase22Error,
                onAnalyzeApprovedScene = { sceneNum -> viewModel.analyzeApprovedSceneWithAiDirector(sceneNum) },
                onApproveAndApplyProposal = { viewModel.approveAndApplyAiDirectorProposal() },
                onRejectProposal = { viewModel.rejectAiDirectorProposal() },
                onOpenScreenplay = { viewModel.navigateTo(AppScreen.SCREENPLAY_EDITOR) },
                onOpenOneClick = { viewModel.navigateTo(AppScreen.ONE_CLICK_STUDIO) }
            )
            1 -> AgentsStatusTab(agentLogs)
            2 -> ScriptDoctorTab(scriptDoctorReport, onRunAudit = {
                coroutineScope.launch { coordinator.auditScreenplayQuality(viewModel.currentProjectId.value) }
            })
            3 -> QualityControlTab(qcReport, onRunAudit = {
                coroutineScope.launch { coordinator.performQualityControlAudit(viewModel.currentProjectId.value) }
            })
        }
    }
}

@Composable
private fun DirectorPlanTab(
    plan: ProductionPlan?,
    scenes: List<ScreenplaySceneEntity>,
    approvedSceneNumbers: Set<Int>,
    pendingProposal: DirectorSceneAnalysisProposal?,
    isAnalyzing: Boolean,
    feedbackMessage: String?,
    errorMessage: String?,
    onAnalyzeApprovedScene: (Int) -> Unit,
    onApproveAndApplyProposal: () -> Unit,
    onRejectProposal: () -> Unit,
    onOpenScreenplay: () -> Unit,
    onOpenOneClick: () -> Unit
) {
    val approvedScenes = remember(scenes, approvedSceneNumbers) {
        scenes.filter { it.sceneNumber in approvedSceneNumbers }
    }
    var selectedSceneNumber by remember(approvedScenes) {
        mutableIntStateOf(approvedScenes.firstOrNull()?.sceneNumber ?: scenes.firstOrNull()?.sceneNumber ?: 1)
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Phase 22: Gemini AI Film Director — Approved Scene Analysis & Approval Gate
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().testTag("director_gemini_scene_analysis_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "GEMINI AI FILM DIRECTOR — SCENE SHOT PLANNER",
                        color = CinemaGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                    Surface(
                        color = NeonEmerald.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "${approvedScenes.size} APPROVED SCENES",
                            color = NeonEmerald,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = "Analyze an approved screenplay scene with Gemini to suggest camera angles, shot types, lighting, atmosphere, scene direction, and a cinematic shot plan. Changes apply ONLY after your approval.",
                    color = TextSecondary,
                    fontSize = 10.sp,
                    lineHeight = 15.sp
                )

                if (approvedScenes.isEmpty()) {
                    OutlinedButton(
                        onClick = onOpenScreenplay,
                        border = BorderStroke(1.dp, CinemaGold),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Approve a Scene in Screenplay Editor First →", color = CinemaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        approvedScenes.take(5).forEach { sc ->
                            val isSel = sc.sceneNumber == selectedSceneNumber
                            Surface(
                                color = if (isSel) CinemaGold else StudioSurfaceVariant,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { selectedSceneNumber = sc.sceneNumber }
                            ) {
                                Text(
                                    text = "S${sc.sceneNumber}: ${sc.sceneTitle.take(12)}",
                                    color = if (isSel) StudioBackground else TextPrimary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { onAnalyzeApprovedScene(selectedSceneNumber) },
                        enabled = !isAnalyzing,
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("director_analyze_scene_button")
                    ) {
                        if (isAnalyzing) {
                            CircularProgressIndicator(color = StudioBackground, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Analyzing Scene $selectedSceneNumber via Gemini...", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ANALYZE APPROVED SCENE $selectedSceneNumber (GEMINI)", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }

                feedbackMessage?.let { msg ->
                    Text(msg, color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
                errorMessage?.let { err ->
                    Text(err, color = CrimsonRed, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }

                // Pending Proposal Review & Explicit Approval Controls
                pendingProposal?.let { proposal ->
                    Surface(
                        color = StudioSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (proposal.isApprovedAndApplied) NeonEmerald else CyberCyan),
                        modifier = Modifier.fillMaxWidth().testTag("director_pending_proposal_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (proposal.isApprovedAndApplied) {
                                    "APPLIED SHOT PLAN — SCENE ${proposal.sceneNumber}: ${proposal.sceneTitle}"
                                } else {
                                    "PENDING APPROVAL — SCENE ${proposal.sceneNumber}: ${proposal.sceneTitle}"
                                },
                                color = if (proposal.isApprovedAndApplied) NeonEmerald else CyberCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text("Camera Angles: ${proposal.suggestedCameraAngles.joinToString(" • ")}", color = TextPrimary, fontSize = 10.sp)
                            Text("Shot Types: ${proposal.suggestedShotTypes.joinToString(" • ")}", color = TextPrimary, fontSize = 10.sp)
                            Text("Lighting: ${proposal.lightingDirection}", color = TextSecondary, fontSize = 10.sp)
                            Text("Atmosphere: ${proposal.atmosphereAndColorTone}", color = TextSecondary, fontSize = 10.sp)
                            Text("Scene Direction: ${proposal.sceneDirectionNotes}", color = TextPrimary, fontSize = 10.sp)

                            Text(
                                text = "CINEMATIC SHOT PLAN (${proposal.cinematicShotPlan.size} SHOTS)",
                                color = CinemaGold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            proposal.cinematicShotPlan.forEach { shot ->
                                Text(
                                    text = "Shot ${shot.shotNumber} [${shot.shotType} | ${shot.cameraAngle} | ${shot.cameraMovement}]: ${shot.visualDescription} (Lighting: ${shot.lighting})",
                                    color = TextSecondary,
                                    fontSize = 10.sp,
                                    lineHeight = 14.sp
                                )
                            }

                            if (!proposal.isApprovedAndApplied) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = onApproveAndApplyProposal,
                                        enabled = !isAnalyzing,
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("director_approve_proposal_button")
                                    ) {
                                        Text("Approve & Apply", color = StudioBackground, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                    }
                                    OutlinedButton(
                                        onClick = onRejectProposal,
                                        enabled = !isAnalyzing,
                                        border = BorderStroke(1.dp, CrimsonRed),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("director_reject_proposal_button")
                                    ) {
                                        Text("Discard", color = CrimsonRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (plan == null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.MovieCreation, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(32.dp))
                    Text("No Multi-Agent Master Plan Formulated Yet", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("Tap 'Formulate Plan' above for the 18-agent production overview.", color = TextSecondary, fontSize = 10.sp)
                }
            }
        } else {
            // Logline & Synopsis
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("LOGLINE", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(plan.logline, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    HorizontalDivider(color = StudioCardBorder, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))
                    Text("SYNOPSIS", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(plan.synopsis, color = TextSecondary, fontSize = 11.sp, lineHeight = 16.sp)
                }
            }

            // Workload & Estimator Card
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("PRODUCTION WORKLOAD ESTIMATE", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Surface(color = NeonEmerald.copy(alpha = 0.15f), shape = RoundedCornerShape(4.dp)) {
                            Text("~${plan.estimatedWorkload.estimatedProcessingMinutes} MIN PROCESS", color = NeonEmerald, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WorkloadBadge("Scenes", "${plan.estimatedWorkload.sceneCount}", Modifier.weight(1f))
                        WorkloadBadge("Keyframes", "${plan.estimatedWorkload.keyframeImagesCount}", Modifier.weight(1f))
                        WorkloadBadge("Videos", "${plan.estimatedWorkload.videoGenerationsCount}", Modifier.weight(1f))
                        WorkloadBadge("Credits", "${plan.estimatedWorkload.estimatedCreditCost}", Modifier.weight(1f))
                    }
                }
            }

            // Scene Breakdown List
            Text("SCENE BREAKDOWN PLAN (${plan.sceneBreakdown.size} SCENES)", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            plan.sceneBreakdown.forEach { scene ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = StudioSurface),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.5.dp, StudioCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("SCENE #${scene.sceneNumber}: ${scene.title.uppercase()}", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("${scene.estimatedSeconds}s", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Text("Location: ${scene.locationName} • Dramatic Goal: ${scene.dramaticGoal}", color = TextSecondary, fontSize = 10.sp)
                    }
                }
            }

            Button(
                onClick = onOpenOneClick,
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().height(42.dp).testTag("director_launch_one_click")
            ) {
                Icon(Icons.Default.AutoAwesomeMotion, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Launch in 1-Click Movie Production", color = StudioBackground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AgentsStatusTab(logs: List<com.example.ai.agents.AgentExecutionLog>) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("18 COORDINATED MULTI-AGENT CINEMA SWARM", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)

        AgentRole.values().forEach { role ->
            val latestLog = logs.find { it.agentRole == role }
            val statusColor = when (latestLog?.status) {
                "PASSED" -> NeonEmerald
                "RUNNING" -> CinemaGold
                "FAILED" -> CrimsonRed
                else -> CyberCyan
            }

            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(0.5.dp, StudioCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(role.title, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(latestLog?.outputSummary ?: role.responsibility, color = TextSecondary, fontSize = 9.sp)
                    }
                    Surface(
                        color = statusColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(0.5.dp, statusColor)
                    ) {
                        Text(
                            text = latestLog?.status ?: "READY",
                            color = statusColor,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScriptDoctorTab(report: com.example.ai.agents.ScriptDoctorReport?, onRunAudit: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("AI SCRIPT DOCTOR & DRAMATIC POLISH", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Button(onClick = onRunAudit, colors = ButtonDefaults.buttonColors(containerColor = CinemaGold), modifier = Modifier.height(32.dp)) {
                Text("Audit Screenplay", color = StudioBackground, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (report == null) {
            Text("Tap 'Audit Screenplay' to analyze narrative pacing, dialogue sharpness, and climax strength.", color = TextSecondary, fontSize = 11.sp)
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkloadBadge("Pacing", "${report.overallPacingScore}%", Modifier.weight(1f))
                WorkloadBadge("Emotional", "${report.emotionalImpactScore}%", Modifier.weight(1f))
                WorkloadBadge("Dialogue", "${report.dialogueSharpnessScore}%", Modifier.weight(1f))
            }

            Card(colors = CardDefaults.cardColors(containerColor = StudioSurface), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Pacing Critique:", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(report.storyPacingCritique, color = TextPrimary, fontSize = 11.sp)
                    Text("Character Motivation:", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(report.characterMotivationCritique, color = TextPrimary, fontSize = 11.sp)
                    Text("Climax Strength:", color = CinemaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(report.climaxStrengthAssessment, color = TextPrimary, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun QualityControlTab(report: com.example.ai.agents.QualityControlReport?, onRunAudit: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("PRE-RENDER QUALITY CONTROL ENGINE", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Button(onClick = onRunAudit, colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald), modifier = Modifier.height(32.dp)) {
                Text("Run QC Check", color = StudioBackground, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (report == null) {
            Text("Tap 'Run QC Check' to perform delivery verification before final 4K cinema master export.", color = TextSecondary, fontSize = 11.sp)
        } else {
            val statusColor = when (report.status) {
                QualityControlStatus.READY -> NeonEmerald
                QualityControlStatus.WARNING -> CinemaGold
                QualityControlStatus.BLOCKED -> CrimsonRed
            }

            Surface(
                color = statusColor.copy(alpha = 0.15f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, statusColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("QC STATUS: ${report.status.name}", color = statusColor, fontSize = 13.sp, fontWeight = FontWeight.Black)
                    Text("Readiness: ${report.readinessScorePercent}%", color = statusColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }

            report.passedVerifications.forEach { pass ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(14.dp))
                    Text(pass, color = TextPrimary, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun WorkloadBadge(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = StudioSurfaceVariant,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.5.dp, StudioCardBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = TextSecondary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            Text(value, color = CinemaGold, fontSize = 13.sp, fontWeight = FontWeight.Black)
        }
    }
}
